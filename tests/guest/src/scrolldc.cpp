// ScrollDC in a memory DC, as the console uses it: what moves, and what it says is to be drawn anew.
#include <windows.h>

#include <cstdio>

static HDC dc;
static DWORD* bits;

static void fill() {
    for (int y = 0; y < 8; ++y)
        for (int x = 0; x < 4; ++x) bits[y * 4 + x] = y + 1;
}

static void scroll(const char* what, int dx, int dy, const RECT* area, const RECT* clip) {
    fill();
    RECT u = {-1, -1, -1, -1};
    HRGN rgn = CreateRectRgn(0, 0, 0, 0);
    BOOL ok = ScrollDC(dc, dx, dy, area, clip, rgn, &u);
    GdiFlush();
    RECT b;
    GetRgnBox(rgn, &b);
    printf("%s: %d, rows", what, ok);
    for (int y = 0; y < 8; ++y) printf(" %lu", bits[y * 4]);
    printf(", update %ld,%ld %ld,%ld, region %ld,%ld %ld,%ld\n", u.left, u.top, u.right, u.bottom, b.left, b.top, b.right, b.bottom);
    DeleteObject(rgn);
}

int main() {
    dc = CreateCompatibleDC(nullptr);
    BITMAPINFO bi = {};
    bi.bmiHeader = {sizeof bi.bmiHeader, 4, -8, 1, 32, BI_RGB, 0, 0, 0, 0, 0};
    SelectObject(dc, CreateDIBSection(dc, &bi, DIB_RGB_COLORS, reinterpret_cast<void**>(&bits), nullptr, 0));
    scroll("up", 0, -2, nullptr, nullptr);
    scroll("down", 0, 3, nullptr, nullptr);
    RECT part = {0, 2, 4, 6};
    scroll("a part", 0, -1, &part, &part);
    scroll("far", 0, -20, nullptr, nullptr);
}
