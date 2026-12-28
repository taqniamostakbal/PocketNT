// What says whether a window can be closed, for programs that draw their own buttons; and a class's name in ANSI.
#include <windows.h>

#include <cstdio>
#include <initializer_list>

static int g_closed;
static LRESULT CALLBACK proc(HWND w, UINT m, WPARAM wp, LPARAM lp) {
    if (m == WM_CLOSE) return ++g_closed, 0;
    return DefWindowProcW(w, m, wp, lp);
}

static void look(const char* what, HWND w) {
    MENUITEMINFOW i{};
    i.cbSize = sizeof i;
    i.fMask = MIIM_STATE;
    const BOOL there = GetMenuItemInfoW(GetSystemMenu(w, FALSE), SC_CLOSE, FALSE, &i);
    printf("%s: %d, state %x\n", what, there, i.fState);
}

int main() {
    WNDCLASSW c{};
    c.lpfnWndProc = proc;
    c.lpszClassName = L"PntClosing";
    RegisterClassW(&c);
    HWND w = CreateWindowW(c.lpszClassName, L"", WS_OVERLAPPEDWINDOW, 0, 0, 300, 200, nullptr, nullptr, nullptr, nullptr);
    look("made with a system menu", w);
    SetWindowLongW(w, GWL_STYLE, WS_CAPTION | WS_THICKFRAME | WS_MINIMIZEBOX);
    look("without the style", w);
    SendMessageW(w, WM_SYSCOMMAND, SC_CLOSE, 0);
    printf("closed: %d\n", g_closed);
    EnableMenuItem(GetSystemMenu(w, FALSE), SC_CLOSE, MF_BYCOMMAND | MF_GRAYED);
    look("grayed", w);
    HWND p = CreateWindowW(c.lpszClassName, L"", WS_POPUP, 0, 0, 300, 200, nullptr, nullptr, nullptr, nullptr);
    look("made without", p);
    HWND b = CreateWindowW(L"BUTTON", L"", WS_POPUP, 0, 0, 9, 9, nullptr, nullptr, nullptr, nullptr);
    for (HWND h : {w, b, GetDesktopWindow()}) {
        char name[40] = "", part[5] = "";
        const int n = GetClassNameA(h, name, 40), m = GetClassNameA(h, part, 5);
        printf("%d %s, %d %s\n", n, name, m, part);
    }
}
