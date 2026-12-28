// Windows laid out from the right (WS_EX_LAYOUTRTL): where their children are, what points and rectangles mean, and drawing.
#include <windows.h>

#include <cstdio>

static LRESULT CALLBACK proc(HWND h, UINT m, WPARAM w, LPARAM l) {
    if (m == WM_LBUTTONDOWN) printf("a press at %d, %d\n", (short)LOWORD(l), (short)HIWORD(l));
    return DefWindowProcW(h, m, w, l);
}

static void show(const char *what, RECT r) { printf("%s: %ld, %ld, %ld, %ld\n", what, r.left, r.top, r.right, r.bottom); }

// Which columns of a 40 pixels wide picture have ink, as the picture in memory has them.
static void columns(const char *what, HDC dc, DWORD *bits) {
    GdiFlush();
    int first = -1, last = -1;
    for (int x = 0; x < 40; ++x)
        for (int y = 0; y < 20; ++y)
            if ((bits[y * 40 + x] & 0xFFFFFF) != 0xFFFFFF) {
                if (first < 0) first = x;
                last = x;
            }
    printf("%s: columns %d to %d\n", what, first, last);
    for (int i = 0; i < 800; ++i) bits[i] = 0xFFFFFF;
}

int main() {
    setvbuf(stdout, nullptr, _IONBF, 0);
    WNDCLASSW wc{};
    wc.lpfnWndProc = proc;
    wc.lpszClassName = L"mirrored";
    wc.hbrBackground = (HBRUSH)(COLOR_WINDOW + 1);
    RegisterClassW(&wc);
    HWND top = CreateWindowExW(WS_EX_LAYOUTRTL, L"mirrored", L"mirrored", WS_POPUP | WS_VISIBLE, 100, 50, 400, 300, nullptr, nullptr, nullptr, nullptr);
    HWND kid = CreateWindowExW(0, L"mirrored", L"", WS_CHILD | WS_VISIBLE | WS_VSCROLL, 10, 20, 100, 60, top, nullptr, nullptr, nullptr);
    RECT r;
    GetWindowRect(kid, &r);
    show("the child, on the screen", r);
    printf("it is mirrored too: %d\n", (GetWindowLongW(kid, GWL_EXSTYLE) & WS_EX_LAYOUTRTL) != 0);
    POINT p{0, 0};
    ClientToScreen(top, &p);
    printf("0, 0 on the screen: %ld, %ld\n", p.x, p.y);
    ScreenToClient(top, &p);
    printf("and back: %ld, %ld\n", p.x, p.y);
    MapWindowPoints(nullptr, top, (POINT *)&r, 2);
    show("the child, in its parent", r);
    RECT q{5, 5, 25, 15};
    MapWindowPoints(kid, top, (POINT *)&q, 2);
    show("a part of it, in its parent", q);
    MoveWindow(kid, 30, 20, 100, 60, TRUE);
    GetWindowRect(kid, &r);
    show("moved by 20", r);
    GetClientRect(kid, &r);
    MapWindowPoints(kid, nullptr, (POINT *)&r, 2);
    printf("its scroll bar is on the %s\n", r.right == 470 ? "left" : "right");
    MoveWindow(top, 100, 50, 500, 300, TRUE);
    GetWindowRect(kid, &r);
    show("after its parent became wider", r);
    HDC dc = GetDC(top);
    printf("layout of its DC: %lu\n", GetLayout(dc));
    HDC mem = CreateCompatibleDC(dc);
    printf("and of one like it: %lu\n", GetLayout(mem));
    BITMAPINFO bi{};
    bi.bmiHeader = {sizeof bi.bmiHeader, 40, -20, 1, 32, BI_RGB, 0, 0, 0, 0, 0};
    DWORD *bits;
    HBITMAP b = CreateDIBSection(nullptr, &bi, 0, (void **)&bits, nullptr, 0), was = (HBITMAP)SelectObject(mem, b);
    for (int i = 0; i < 800; ++i) bits[i] = 0xFFFFFF;
    RECT a{0, 0, 10, 20};
    FillRect(mem, &a, (HBRUSH)GetStockObject(BLACK_BRUSH));
    columns("filled from 0 to 10", mem, bits);
    SetPixel(mem, 3, 3, 0);
    columns("a pixel at 3", mem, bits);
    MoveToEx(mem, 5, 5, nullptr);
    LineTo(mem, 15, 5);
    columns("a line from 5 to 15", mem, bits);
    IntersectClipRect(mem, 0, 0, 4, 20);
    FillRect(mem, &a, (HBRUSH)GetStockObject(BLACK_BRUSH));
    GetClipBox(mem, &r);
    show("clipped to 0 to 4", r);
    columns("filled in that", mem, bits);
    SelectClipRgn(mem, nullptr);
    HRGN part = CreateRectRgn(4, 0, 12, 20), got = CreateRectRgn(0, 0, 0, 0);
    SelectClipRgn(mem, part);
    RECT whole{0, 0, 40, 20};
    FillRect(mem, &whole, (HBRUSH)GetStockObject(BLACK_BRUSH));
    columns("filled within a region from 4 to 12", mem, bits);
    GetClipRgn(mem, got);
    GetRgnBox(got, &r);
    show("the region it has", r);
    SelectClipRgn(mem, nullptr);
    SetViewportOrgEx(mem, 6, 0, nullptr);
    FillRect(mem, &a, (HBRUSH)GetStockObject(BLACK_BRUSH));
    columns("from 0 to 10 with the viewport at 6", mem, bits);
    POINT at{3, 4};
    LPtoDP(mem, &at, 1);
    printf("3, 4 is %ld, %ld on the device", at.x, at.y);
    DPtoLP(mem, &at, 1);
    printf(" and %ld, %ld again\n", at.x, at.y);
    SetViewportOrgEx(mem, 0, 0, nullptr);
    SIZE wide;
    r = {0, 0, 40, 20};
    GetTextExtentPoint32W(mem, L"wide", 4, &wide);
    DrawTextW(mem, L"wide", 4, &r, DT_CALCRECT);
    printf("a text is as wide as it says: %d\n", wide.cx > 0 && r.right - r.left == wide.cx);
    DeleteObject(part);
    DeleteObject(got);
    HDC plain = CreateCompatibleDC(nullptr);
    printf("of one like the screen: %lu\n", GetLayout(plain));
    DWORD *bits2;
    HBITMAP b2 = CreateDIBSection(nullptr, &bi, 0, (void **)&bits2, nullptr, 0), was2 = (HBITMAP)SelectObject(plain, b2);
    for (int i = 0; i < 800; ++i) bits2[i] = 0xFFFFFF;
    FillRect(mem, &a, (HBRUSH)GetStockObject(BLACK_BRUSH));
    BitBlt(plain, 0, 0, 40, 20, mem, 0, 0, SRCCOPY);
    columns("copied to one from the left", plain, bits2);
    SetLayout(plain, LAYOUT_RTL);
    BitBlt(plain, 0, 0, 40, 20, mem, 0, 0, SRCCOPY);
    columns("copied to one from the right", plain, bits2);
    SetLayout(plain, LAYOUT_BITMAPORIENTATIONPRESERVED);
    BitBlt(plain, 0, 0, 40, 20, mem, 0, 0, SRCCOPY);
    columns("copied as it is", plain, bits2);
    SelectObject(plain, was2);
    SelectObject(mem, was);
    DeleteDC(plain);
    DeleteDC(mem);
    ReleaseDC(top, dc);
    SetProcessDefaultLayout(LAYOUT_RTL);
    HWND next = CreateWindowExW(0, L"mirrored", L"", WS_OVERLAPPEDWINDOW, 0, 0, 200, 100, nullptr, nullptr, nullptr, nullptr);
    printf("by the process's layout: %d\n", (GetWindowLongW(next, GWL_EXSTYLE) & WS_EX_LAYOUTRTL) != 0);
    DestroyWindow(next);
    DestroyWindow(top);
}
