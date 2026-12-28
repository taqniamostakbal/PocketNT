#include <windows.h>
static void pump(int ms) {
    DWORD start=GetTickCount();
    MSG m;
    while (GetTickCount()-start<(DWORD)ms) {
        while(PeekMessageW(&m,0,0,0,PM_REMOVE)) {TranslateMessage(&m);DispatchMessageW(&m);}
        Sleep(10);
    }
}
// Probe the same mouse routing as the frontend. Calling WM_NCHITTEST directly
// omits PocketNT's visual-caption mapping in resolve_mouse().
static int last_down = -100;
static LRESULT CALLBACK observe(HWND w, UINT m, WPARAM wp, LPARAM lp) {
    if (m == WM_NCLBUTTONDOWN || m == WM_LBUTTONDOWN) {
        last_down = m == WM_NCLBUTTONDOWN ? int(wp) : HTCLIENT;
        return 0; // observe the target without destroying the scene
    }
    return DefWindowProcW(w, m, wp, lp);
}
static int hit_centres(HWND w) {
    RECT r;
    POINT c = {0, 0};
    if (!GetWindowRect(w, &r)) return 21;
    if (!ClientToScreen(w, &c)) return 22;
    HDC dc = GetDC(w);
    if (!dc) return 23;
    const int dpi = GetDeviceCaps(dc, LOGPIXELSY);
    ReleaseDC(w, dc);
    const int button = (46 * dpi + 48) / 96;
    const int right = r.right - (c.x - r.left);
    const int y = (r.top + 1 + c.y) / 2;
    struct Point {int x, y, expected;};
    Point pts[] = {
        {right - button / 2, y, HTCLOSE},
        {right - button - button / 2, y, HTMAXBUTTON},
        {right - 2 * button - button / 2, y, HTMINBUTTON},
        {c.x + 80, y, HTCAPTION},
        {c.x + 80, r.top + 1, HTTOP},
        {c.x + 80, c.y + 5, HTCLIENT},
    };
    char line[240];
    for (int i=0; i<6; ++i) {
        const auto& p = pts[i];
        last_down = -100;
        SetCursorPos(p.x, p.y);
        pump(35);
        INPUT input[2] = {};
        input[0].type = input[1].type = INPUT_MOUSE;
        input[0].mi.dwFlags = MOUSEEVENTF_LEFTDOWN;
        input[1].mi.dwFlags = MOUSEEVENTF_LEFTUP;
        if (SendInput(2, input, sizeof(INPUT)) != 2) return 24;
        pump(70);
        const int got = last_down;
        if (got != p.expected) {
            DWORD wrote;
            int n = wsprintfA(line, "hit[%d]: got %d expected %d at %d,%d; rect %d,%d,%d,%d; client %d,%d; dpi %d\n",
                i, got, p.expected, p.x, p.y, r.left, r.top, r.right, r.bottom, c.x, c.y, dpi);
            WriteFile(GetStdHandle(STD_OUTPUT_HANDLE), line, n, &wrote, nullptr);
            return 30 + i;
        }
    }
    return 0;
}
// With -H, check the pointer targets. Otherwise leave each state on screen for capture.
int main() {
    WNDCLASSW c={};
    c.hInstance=GetModuleHandleW(nullptr);
    c.lpfnWndProc=observe;
    c.lpszClassName=L"FrameTest";
    c.hbrBackground=CreateSolidBrush(RGB(248,249,250));
    c.hIcon=LoadIconW(nullptr, MAKEINTRESOURCEW(32512));
    RegisterClassW(&c);
    HWND a=CreateWindowW(c.lpszClassName,L"Documents",WS_VISIBLE|WS_OVERLAPPEDWINDOW,54,43,505,310,0,0,c.hInstance,0);
    c.lpszClassName=L"DarkTest";
    c.hbrBackground=CreateSolidBrush(RGB(25,25,29));
    RegisterClassW(&c);
    HWND b=CreateWindowW(c.lpszClassName,L"Terminal",WS_VISIBLE|WS_OVERLAPPEDWINDOW,216,122,542,320,0,0,c.hInstance,0);
    if (!a || !b) return 20;
    const wchar_t* cmd = GetCommandLineW();
    bool check_hits = false;
    for (; *cmd; ++cmd) if (cmd[0] == L'-' && cmd[1] == L'H') { check_hits = true; break; }
    if (check_hits) return hit_centres(b);
    pump(1800);
    MoveWindow(b,254,151,500,290,TRUE);
    pump(1300);
    ShowWindow(b,SW_MAXIMIZE);
    pump(1200);
    ShowWindow(b,SW_RESTORE);
    pump(900);
    DestroyWindow(b);
    pump(1000);
    return 0;
}
