// Window hooks: which are called, in which order, with what, and what refusing does.
#include <windows.h>

#include <cstdio>

static bool g_quiet;
static HHOOK g_first, g_second, g_ansi, g_proc, g_ret, g_get, g_keys, g_mouse, g_filter;
static int g_refuse = -1, g_calls;

static LRESULT CALLBACK cbt(int code, WPARAM wp, LPARAM lp) {
    if (code == g_refuse) {
        std::printf("refused %d\n", code);
        return 1;
    }
    if (!g_quiet) {
        if (code == HCBT_CREATEWND) {
            auto *cs = reinterpret_cast<CBT_CREATEWNDW *>(lp)->lpcs;
            wchar_t cls[32];
            GetClassNameW(reinterpret_cast<HWND>(wp), cls, 32);
            std::printf("cbt: create %ls '%ls' %dx%d\n", cls, cs->lpszName ? cs->lpszName : L"", cs->cx, cs->cy);
        } else {
            static const char *const names[] = {"movesize", "minmax", "qs", "create", "destroy", "activate", "clickskipped", "keyskipped",
                                                "syscommand", "setfocus"};
            std::printf("cbt: %s\n", code >= 0 && code < 10 ? names[code] : "?");
        }
    }
    return CallNextHookEx(g_second, code, wp, lp);
}
static LRESULT CALLBACK cbt_older(int code, WPARAM wp, LPARAM lp) {
    if (!g_quiet && code == HCBT_CREATEWND) std::printf("the older one, too\n");
    return CallNextHookEx(g_first, code, wp, lp);
}
static LRESULT CALLBACK cbt_ansi(int code, WPARAM wp, LPARAM lp) {
    if (code == HCBT_CREATEWND) {
        auto *cs = reinterpret_cast<CBT_CREATEWNDA *>(lp)->lpcs;
        std::printf("ansi: '%s'\n", cs->lpszName ? cs->lpszName : "");
    }
    return CallNextHookEx(g_ansi, code, wp, lp);
}
static LRESULT CALLBACK before(int code, WPARAM wp, LPARAM lp) {
    auto *m = reinterpret_cast<CWPSTRUCT *>(lp);
    if (m->message == WM_USER + 1) std::printf("before: %lld %lld\n", (long long)m->wParam, (long long)m->lParam);
    return CallNextHookEx(g_proc, code, wp, lp);
}
static LRESULT CALLBACK after(int code, WPARAM wp, LPARAM lp) {
    auto *m = reinterpret_cast<CWPRETSTRUCT *>(lp);
    if (m->message == WM_USER + 1) std::printf("after: result %lld\n", (long long)m->lResult);
    return CallNextHookEx(g_ret, code, wp, lp);
}
static LRESULT CALLBACK got(int code, WPARAM wp, LPARAM lp) {
    auto *m = reinterpret_cast<MSG *>(lp);
    if (m->message == WM_USER + 2) {
        std::printf("got: %lld, %s\n", (long long)m->wParam, wp == PM_REMOVE ? "removed" : "left");
        if (wp == PM_REMOVE) m->wParam = 7;
    }
    return CallNextHookEx(g_get, code, wp, lp);
}
static LRESULT CALLBACK filter(int code, WPARAM wp, LPARAM lp) {
    std::printf("filter: %d\n", code);
    return reinterpret_cast<MSG *>(lp)->message == WM_USER + 3 ? 1 : CallNextHookEx(g_filter, code, wp, lp);
}
static LRESULT CALLBACK proc(HWND w, UINT m, WPARAM wp, LPARAM lp) {
    if (m == WM_USER + 1) return static_cast<LRESULT>(wp + lp);
    if (m == WM_USER + 2) std::printf("window: %lld\n", (long long)wp);
    if (m == WM_NCCREATE && !g_quiet) std::printf("window: nccreate\n");
    return DefWindowProcW(w, m, wp, lp);
}
// The hook of the message loop itself, which DirectUI uses. user32 fills in the real functions.
struct Pump {
    DWORD size;
    BOOL(WINAPI *get)(MSG *, HWND, UINT, UINT, UINT, BOOL);
    BOOL(WINAPI *wait)(UINT, DWORD);
    DWORD(WINAPI *status)(UINT);
    DWORD(WINAPI *wait_objects)(DWORD, const HANDLE *, DWORD, DWORD, DWORD);
};
static Pump g_real;
static BOOL WINAPI pump_get(MSG *m, HWND w, UINT lo, UINT hi, UINT flags, BOOL wait) {
    BOOL r = g_real.get(m, w, lo, hi, flags, wait);
    std::printf("pump: %s %d\n", wait ? "get" : "peek", r);
    return r;
}
static BOOL WINAPI pump_wait(UINT mask, DWORD ms) {
    BOOL r = g_real.wait(mask, ms);
    std::printf("pump: wait %d\n", r);
    return r;
}
static BOOL WINAPI pump_hook(DWORD what, Pump *p) {
    if (what == 0) {
        g_real = *p;
        p->get = pump_get;
        p->wait = pump_wait;
    }
    return TRUE;
}

static void pump() {
    MSG m;
    while (PeekMessageW(&m, nullptr, 0, 0, PM_REMOVE)) DispatchMessageW(&m);
}

int main() {
    WNDCLASSW wc{};
    wc.lpfnWndProc = proc;
    wc.hInstance = GetModuleHandleW(nullptr);
    wc.lpszClassName = L"HookTest";
    RegisterClassW(&wc);
    const DWORD me = GetCurrentThreadId();
    auto make = [&](const wchar_t *title) {
        return CreateWindowExW(0, L"HookTest", title, WS_OVERLAPPEDWINDOW, 10, 10, 300, 200, nullptr, nullptr, wc.hInstance, nullptr);
    };

    g_first = SetWindowsHookExW(WH_CBT, cbt_older, nullptr, me);
    g_second = SetWindowsHookExW(WH_CBT, cbt, nullptr, me);
    HWND w = make(L"One");
    ShowWindow(w, SW_SHOW);
    ShowWindow(w, SW_MAXIMIZE);
    ShowWindow(w, SW_RESTORE);
    g_quiet = true;
    g_refuse = HCBT_CREATEWND;
    std::printf("made: %d\n", make(L"Two") != nullptr);
    g_refuse = HCBT_DESTROYWND;
    std::printf("destroyed: %d\n", DestroyWindow(w) && !IsWindow(w));
    g_refuse = -1;
    UnhookWindowsHookEx(g_second);
    UnhookWindowsHookEx(g_first);
    std::printf("again: %d, error %lu\n", UnhookWindowsHookEx(g_first), GetLastError());

    g_ansi = SetWindowsHookExA(WH_CBT, cbt_ansi, nullptr, me);
    DestroyWindow(make(L"Three"));
    UnhookWindowsHookEx(g_ansi);

    g_proc = SetWindowsHookExW(WH_CALLWNDPROC, before, nullptr, me);
    g_ret = SetWindowsHookExW(WH_CALLWNDPROCRET, after, nullptr, me);
    std::printf("sent: %lld\n", (long long)SendMessageW(w, WM_USER + 1, 2, 3));
    UnhookWindowsHookEx(g_proc);
    UnhookWindowsHookEx(g_ret);
    std::printf("sent: %lld\n", (long long)SendMessageW(w, WM_USER + 1, 4, 5));

    g_get = SetWindowsHookExW(WH_GETMESSAGE, got, nullptr, me);
    PostMessageW(w, WM_USER + 2, 5, 0);
    MSG m;
    PeekMessageW(&m, w, 0, 0, PM_NOREMOVE);
    pump();
    UnhookWindowsHookEx(g_get);

    g_filter = SetWindowsHookExW(WH_MSGFILTER, filter, nullptr, me);
    m = {w, WM_USER + 3};
    std::printf("filtered: %d", CallMsgFilterW(&m, 100));
    m.message = WM_USER + 4;
    std::printf(" %d\n", CallMsgFilterW(&m, 101));
    UnhookWindowsHookEx(g_filter);

    // Hooks of another thread do not concern this one.
    HHOOK other = nullptr;
    HANDLE t = CreateThread(nullptr, 0, [](void *p) WINAPI -> DWORD {
        g_quiet = false;
        *static_cast<HHOOK *>(p) = SetWindowsHookExW(WH_CBT, cbt, nullptr, GetCurrentThreadId());
        return 0;
    }, &other, 0, nullptr);
    WaitForSingleObject(t, INFINITE);
    HWND quiet = make(L"Four");
    std::printf("other thread: %d\n", other != nullptr && quiet != nullptr);
    std::printf("bad: %d, error %lu\n", SetWindowsHookExW(99, cbt, nullptr, me) != nullptr, GetLastError());

    using Register = BOOL(WINAPI *)(BOOL(WINAPI *)(DWORD, Pump *));
    using Unregister = BOOL(WINAPI *)();
    HMODULE user = GetModuleHandleW(L"user32.dll");
    auto hook = reinterpret_cast<Register>(GetProcAddress(user, "RegisterMessagePumpHook"));
    auto unhook = reinterpret_cast<Unregister>(GetProcAddress(user, "UnregisterMessagePumpHook"));
    pump();
    std::printf("pump hook: %d\n", hook(pump_hook));
    PostThreadMessageW(me, WM_USER + 5, 6, 0);
    WaitMessage();
    PeekMessageW(&m, nullptr, WM_USER + 5, WM_USER + 5, PM_NOREMOVE);
    m = {};
    GetMessageW(&m, nullptr, WM_USER + 5, WM_USER + 5);
    std::printf("message %u, %lld\n", m.message - WM_USER, (long long)m.wParam);
    PeekMessageW(&m, nullptr, WM_USER + 5, WM_USER + 5, PM_REMOVE);
    std::printf("unhooked: %d\n", unhook());
    PeekMessageW(&m, nullptr, WM_USER + 5, WM_USER + 5, PM_REMOVE);
}
