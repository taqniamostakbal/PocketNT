// ClipCursor: a game keeps the mouse in its window. It cannot leave, but how far it went is still told, and when another program
// comes to the front it is free again.
#include <windows.h>
#include <cstdio>

static LONG g_by;

static LRESULT CALLBACK proc(HWND w, UINT m, WPARAM wp, LPARAM lp) {
    if (m == WM_INPUT) {
        RAWINPUT r;
        UINT size = sizeof r;
        GetRawInputData(reinterpret_cast<HRAWINPUT>(lp), RID_INPUT, &r, &size, sizeof(RAWINPUTHEADER));
        if (r.header.dwType == RIM_TYPEMOUSE) g_by += r.data.mouse.lLastX;
    }
    return DefWindowProcW(w, m, wp, lp);
}

static void pump() {
    for (int i = 0; i < 20; ++i, Sleep(5))
        for (MSG m; PeekMessageW(&m, nullptr, 0, 0, PM_REMOVE);) DispatchMessageW(&m);
}

static void move(DWORD flags, LONG x, LONG y) {
    INPUT i{};
    i.type = INPUT_MOUSE;
    i.mi.dwFlags = MOUSEEVENTF_MOVE | flags, i.mi.dx = x, i.mi.dy = y;
    SendInput(1, &i, sizeof i);
    pump();
}

static void where(const char* what) {
    POINT p;
    RECT r;
    GetCursorPos(&p);
    GetClipCursor(&r);
    const bool all = !r.left && !r.top && r.right == GetSystemMetrics(SM_CXSCREEN) && r.bottom == GetSystemMetrics(SM_CYSCREEN);
    if (all) printf("%s: at %ld,%ld, free\n", what, p.x, p.y);
    else printf("%s: at %ld,%ld in %ld,%ld %ld,%ld\n", what, p.x, p.y, r.left, r.top, r.right, r.bottom);
}

static HWND window() {
    WNDCLASSW k{};
    k.lpfnWndProc = proc;
    k.lpszClassName = L"clip";
    RegisterClassW(&k);
    HWND w = CreateWindowW(L"clip", L"clip", WS_POPUP | WS_VISIBLE, 0, 0, 300, 300, nullptr, nullptr, nullptr, nullptr);
    SetForegroundWindow(w);
    pump();
    return w;
}

int main(int n, char**) {
    setvbuf(stdout, nullptr, _IONBF, 0);
    HWND w = window();
    if (n > 1) return 0;  // the other program
    SetCursorPos(10, 10);
    where("at first");
    const RECT r{100, 100, 200, 200};
    printf("clip: %d\n", ClipCursor(&r));
    where("brought in");
    RAWINPUTDEVICE d{1, 2, 0, w};
    RegisterRawInputDevices(&d, 1, sizeof d);
    g_by = 0;
    move(0, 500, 500);
    where("moved out");
    printf("told: %ld\n", g_by);
    move(0, -30, 0);
    where("back at once");
    SetCursorPos(5, 5);
    where("put out");
    move(MOUSEEVENTF_ABSOLUTE, 65535, 65535);
    where("sent out");
    ClipCursor(nullptr);
    move(0, 50, 50);
    where("let go");

    ClipCursor(&r);
    wchar_t cmd[MAX_PATH + 8];
    GetModuleFileNameW(nullptr, cmd, MAX_PATH);
    lstrcatW(cmd, L" 2");
    STARTUPINFOW si{};
    si.cb = sizeof si;
    PROCESS_INFORMATION pi;
    if (!CreateProcessW(nullptr, cmd, nullptr, nullptr, FALSE, 0, nullptr, nullptr, &si, &pi)) return printf("not started\n"), 1;
    while (MsgWaitForMultipleObjects(1, &pi.hProcess, FALSE, INFINITE, QS_ALLINPUT) == WAIT_OBJECT_0 + 1) pump();
    where("another program was in front");
}
