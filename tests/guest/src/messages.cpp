// Messages between threads: what each way of sending waits for, and what comes back.
#include <windows.h>

#include <cstdio>
#include <cstdlib>

static LRESULT CALLBACK window_proc(HWND w, UINT msg, WPARAM wp, LPARAM lp) {
    if (msg == WM_USER) return static_cast<LRESULT>(wp + lp);
    if (msg == WM_USER + 1) return static_cast<LRESULT>(InSendMessageEx(nullptr));
    if (msg == WM_USER + 2) PostQuitMessage(0);
    if (msg == WM_USER + 3) {
        bool ok = ReplyMessage(11);
        WaitForSingleObject(reinterpret_cast<HANDLE>(wp), 5000);
        printf("replied: %d, now %u\n", ok, static_cast<unsigned>(InSendMessageEx(nullptr)));
        return 12;
    }
    if (msg == WM_USER + 4) {
        SetEvent(reinterpret_cast<HANDLE>(wp));
        Sleep(9000);
    }
    return DefWindowProcW(w, msg, wp, lp);
}

static HWND make() {
    WNDCLASSW c = {};
    c.lpfnWndProc = window_proc;
    c.lpszClassName = L"messages";
    c.hInstance = GetModuleHandleW(nullptr);
    RegisterClassW(&c);
    return CreateWindowW(L"messages", L"", 0, 0, 0, 0, 0, HWND_MESSAGE, nullptr, c.hInstance, nullptr);
}

static HWND g_other;
static DWORD WINAPI other_thread(void* ready) {
    g_other = make();
    SetEvent(ready);
    MSG m;
    while (GetMessageW(&m, nullptr, 0, 0) > 0) DispatchMessageW(&m);
    return 0;
}

static int g_calls;
static void CALLBACK answered(HWND w, UINT msg, ULONG_PTR data, LRESULT result) {
    ++g_calls;
    printf("callback: %s window, message %u, data %u, result %d\n", w == g_other ? "other" : "own", msg - WM_USER,
           static_cast<unsigned>(data), static_cast<int>(result));
}

// Settings that have changed are told to all windows, with a text, by programs that do not wait and may end right after.
static int g_told;
static LRESULT CALLBACK told_proc(HWND w, UINT msg, WPARAM wp, LPARAM lp) {
    if (msg == WM_SETTINGCHANGE && wp >= 700 && wp < 710) {
        printf("told %d: %ls\n", static_cast<int>(wp - 700), lp ? reinterpret_cast<const wchar_t*>(lp) : L"(nothing)");
        ++g_told;
        return 0;
    }
    return DefWindowProcW(w, msg, wp, lp);
}
static void CALLBACK nothing(HWND, UINT, ULONG_PTR, LRESULT) {}

static int tell(HWND to) {
    const SIZE_T size = 0x10000;  // memory that the other program does not have
    void* p = VirtualAlloc(nullptr, size, MEM_COMMIT | MEM_RESERVE, PAGE_READWRITE);
    auto* wide = static_cast<wchar_t*>(p);
    auto* narrow = static_cast<char*>(p) + 0x1000;
    lstrcpyW(wide, L"Environment");
    lstrcpyA(narrow, "Policy");
    const LPARAM w = reinterpret_cast<LPARAM>(wide), n = reinterpret_cast<LPARAM>(narrow);
    SendNotifyMessageW(to, WM_SETTINGCHANGE, 700, w);
    SendNotifyMessageA(to, WM_SETTINGCHANGE, 701, n);
    SendNotifyMessageW(HWND_BROADCAST, WM_SETTINGCHANGE, 702, w);
    SendNotifyMessageA(HWND_BROADCAST, WM_SETTINGCHANGE, 703, n);
    SendMessageCallbackW(to, WM_SETTINGCHANGE, 704, w, nothing, 0);
    SendNotifyMessageW(to, WM_SETTINGCHANGE, 705, 0);
    SetLastError(0);
    const BOOL posted = PostMessageW(to, WM_SETTINGCHANGE, 706, w);
    return posted ? 1 : static_cast<int>(GetLastError());
}

static void listen() {
    WNDCLASSW c = {};
    c.lpfnWndProc = told_proc;
    c.lpszClassName = L"told";
    c.hInstance = GetModuleHandleW(nullptr);
    RegisterClassW(&c);
    HWND w = CreateWindowW(L"told", L"", WS_POPUP, 0, 0, 0, 0, nullptr, nullptr, c.hInstance, nullptr);
    wchar_t self[MAX_PATH], line[MAX_PATH + 40];
    GetModuleFileNameW(nullptr, self, MAX_PATH);
    wsprintfW(line, L"\"%s\" %u", self, static_cast<unsigned>(reinterpret_cast<ULONG_PTR>(w)));
    STARTUPINFOW si = {sizeof si};
    PROCESS_INFORMATION pi = {};
    CreateProcessW(self, line, nullptr, nullptr, FALSE, 0, nullptr, nullptr, &si, &pi);
    WaitForSingleObject(pi.hProcess, 20000);  // it has ended before anything is read
    DWORD code = 0;
    GetExitCodeProcess(pi.hProcess, &code);
    for (int i = 0; i < 50 && g_told < 6; ++i) {
        MSG m;
        while (PeekMessageW(&m, nullptr, 0, 0, PM_REMOVE)) DispatchMessageW(&m);
        Sleep(10);
    }
    printf("told %d times, posted: error %lu\n", g_told, code);
    DestroyWindow(w);
}

// A window that destroys itself once more in its WM_DESTROY, as the pages of property sheets do: that call ends it.
static LRESULT CALLBACK again_proc(HWND w, UINT msg, WPARAM wp, LPARAM lp) {
    static int told = 0;
    if (msg == WM_DESTROY && ++told == 1) {
        const BOOL done = DestroyWindow(w);
        printf("destroyed by itself: %d\n", done);
    } else if (msg == WM_DESTROY) {
        printf("told again\n");
    } else if (msg == WM_NCDESTROY) {
        printf("the last message\n");
    }
    return DefWindowProcW(w, msg, wp, lp);
}
static void destroy_again() {
    WNDCLASSW wc{};
    wc.lpfnWndProc = again_proc;
    wc.hInstance = GetModuleHandleW(nullptr);
    wc.lpszClassName = L"pnt again";
    RegisterClassW(&wc);
    HWND parent = CreateWindowW(L"STATIC", L"", WS_OVERLAPPEDWINDOW, 0, 0, 100, 100, nullptr, nullptr, wc.hInstance, nullptr);
    CreateWindowW(wc.lpszClassName, L"", WS_CHILD, 0, 0, 50, 50, parent, nullptr, wc.hInstance, nullptr);
    printf("its parent: %d\n", DestroyWindow(parent));
}

// Threads whose first call to user32 has a window's handle.
static DWORD WINAPI sends(void*) { return static_cast<DWORD>(SendMessageW(g_other, WM_USER, 10, 20)); }
static DWORD WINAPI times_out(void*) {
    DWORD_PTR result = 0;
    SendMessageTimeoutW(g_other, WM_USER, 11, 20, SMTO_NORMAL, 5000, &result);
    return static_cast<DWORD>(result);
}
static DWORD WINAPI looks(void*) { return (GetWindowLongW(g_other, GWL_STYLE) != 0) + 2 * (IsWindow(g_other) != 0); }

static void fresh_threads() {
    printf("fresh threads:");
    static const LPTHREAD_START_ROUTINE all[] = {sends, times_out, looks};
    for (LPTHREAD_START_ROUTINE f : all) {
        HANDLE t = CreateThread(nullptr, 0, f, nullptr, 0, nullptr);
        DWORD code = 0;
        WaitForSingleObject(t, 10000);
        GetExitCodeThread(t, &code);
        printf(" %lu", code);
    }
    printf("\n");
}

int main(int argc, char** argv) {
    if (argc > 1) return tell(reinterpret_cast<HWND>(static_cast<ULONG_PTR>(strtoul(argv[1], nullptr, 10))));
    HWND own = make();
    HANDLE ready = CreateEventW(nullptr, TRUE, FALSE, nullptr);
    HANDLE thread = CreateThread(nullptr, 0, other_thread, ready, 0, nullptr);
    WaitForSingleObject(ready, INFINITE);

    printf("send: %d\n", static_cast<int>(SendMessageW(g_other, WM_USER, 2, 3)));
    printf("sent by another thread: %d\n", static_cast<int>(SendMessageW(g_other, WM_USER + 1, 0, 0)));

    HANDLE go = CreateEventW(nullptr, FALSE, FALSE, nullptr);
    printf("answered early: %d\n", static_cast<int>(SendMessageW(g_other, WM_USER + 3, reinterpret_cast<WPARAM>(go), 0)));
    SetEvent(go);
    printf("and then: %d\n", static_cast<int>(SendMessageW(g_other, WM_USER, 1, 1)));

    SendMessageCallbackW(own, WM_USER, 4, 5, answered, 1);
    printf("own window: %d calls\n", g_calls);
    SendMessageCallbackW(g_other, WM_USER, 6, 7, answered, 2);
    SendMessageCallbackW(g_other, WM_USER + 1, 0, 0, answered, 3);
    Sleep(100);
    printf("before looking for messages: %d calls\n", g_calls);
    for (int i = 0; i < 100 && g_calls < 3; ++i) {
        MSG m;
        while (PeekMessageW(&m, nullptr, 0, 0, PM_REMOVE)) DispatchMessageW(&m);
        Sleep(10);
    }
    printf("after: %d calls\n", g_calls);

    // A thread that does nothing but wait for messages is fine; one that never comes back is hung.
    DWORD_PTR result = 0;
    Sleep(5500);
    printf("idle: %s\n", IsHungAppWindow(g_other) ? "hung" : "not hung");
    // Messages that are sent go before posted ones: wait until it is at work.
    PostMessageW(g_other, WM_USER + 4, reinterpret_cast<WPARAM>(go), 0);
    WaitForSingleObject(go, 5000);
    const ULONGLONG start = GetTickCount64();
    const LRESULT sent = SendMessageTimeoutW(g_other, WM_USER, 1, 1, SMTO_ABORTIFHUNG, 60000, &result);
    const DWORD error = sent ? 0 : GetLastError();
    const ULONGLONG took = GetTickCount64() - start;
    printf("busy: %s, sent %d, error %lu, %s\n", IsHungAppWindow(g_other) ? "hung" : "not hung", static_cast<int>(sent), error,
           took > 4000 && took < 8000 ? "given up in time" : "at the wrong time");
    printf("later: %d", static_cast<int>(SendMessageW(g_other, WM_USER, 2, 2)));
    printf(", %s\n", IsHungAppWindow(g_other) ? "hung" : "not hung");

    fresh_threads();
    PostMessageW(g_other, WM_USER + 2, 0, 0);
    printf("thread ended: %s\n", WaitForSingleObject(thread, 5000) == WAIT_OBJECT_0 ? "yes" : "no");
    destroy_again();
    fflush(stdout);
    listen();
}
