// A window and a child of it that another thread made, as WebView2's page is: who has the focus, and who gets the keys.
#include <windows.h>

#include <cstdio>

static HWND g_top, g_own, g_other;

static const char *name(HWND h) {
    return !h ? "none" : h == g_own ? "its own child" : h == g_other ? "the other thread's" : "the window";
}

static LRESULT CALLBACK proc(HWND h, UINT m, WPARAM wp, LPARAM lp) {
    switch (m) {
        case WM_SETFOCUS: std::printf("  %s: focus\n", name(h)); break;
        case WM_KILLFOCUS: std::printf("  %s: focus lost\n", name(h)); break;
        case WM_CHAR: std::printf("  %s: %c\n", name(h), static_cast<int>(wp)); break;
        case WM_APP:
            SetFocus(h);
            std::printf("  its thread has: %s\n", name(GetFocus()));
            return 0;
    }
    return DefWindowProcW(h, m, wp, lp);
}

static void pump(DWORD ms) {
    MSG m;
    for (ULONGLONG end = GetTickCount64() + ms; GetTickCount64() < end; Sleep(5)) {
        while (PeekMessageW(&m, nullptr, 0, 0, PM_REMOVE)) {
            TranslateMessage(&m);
            DispatchMessageW(&m);
        }
    }
}

static void key(WORD k) {
    INPUT i[2] = {};
    i[0].type = i[1].type = INPUT_KEYBOARD;
    i[0].ki.wVk = i[1].ki.wVk = k;
    i[1].ki.dwFlags = KEYEVENTF_KEYUP;
    SendInput(2, i, sizeof(INPUT));
    pump(500);
}

static DWORD WINAPI other(void *made) {
    g_other = CreateWindowW(L"focus", L"", WS_CHILD | WS_VISIBLE, 0, 50, 100, 50, g_top, nullptr, nullptr, nullptr);
    SetEvent(made);
    MSG m;
    while (GetMessageW(&m, nullptr, 0, 0) > 0) {
        TranslateMessage(&m);
        DispatchMessageW(&m);
    }
    return 0;
}

int main() {
    setvbuf(stdout, nullptr, _IONBF, 0);
    WNDCLASSW c = {};
    c.lpfnWndProc = proc;
    c.lpszClassName = L"focus";
    RegisterClassW(&c);
    g_top = CreateWindowW(L"focus", L"", WS_OVERLAPPEDWINDOW | WS_VISIBLE, 50, 50, 400, 300, nullptr, nullptr, nullptr, nullptr);
    g_own = CreateWindowW(L"focus", L"", WS_CHILD | WS_VISIBLE, 0, 0, 100, 50, g_top, nullptr, nullptr, nullptr);
    HANDLE made = CreateEventW(nullptr, FALSE, FALSE, nullptr);
    CreateThread(nullptr, 0, other, made, 0, nullptr);
    while (MsgWaitForMultipleObjects(1, &made, FALSE, INFINITE, QS_ALLINPUT) != WAIT_OBJECT_0) pump(10);
    SetForegroundWindow(g_top);
    pump(300);

    puts("its own child");
    SetFocus(g_own);
    key('A');
    puts("the other thread takes it");
    PostMessageW(g_other, WM_APP, 0, 0);
    pump(700);
    std::printf("  here: %s\n", name(GetFocus()));
    key('B');
    puts("taken back");
    SetFocus(g_own);
    key('C');
    puts("given to the other thread");
    SetFocus(g_other);
    key('D');
    ExitProcess(0);
}
