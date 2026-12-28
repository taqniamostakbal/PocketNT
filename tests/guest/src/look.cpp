// What programs measure and draw with: frames, dialog units, Windows' own icons, HALFTONE stretching, scrolled pictures.
// And a file opened only to append.
#include <windows.h>

#include <cstdio>
#include <cstring>
#include <initializer_list>

#include "frames.hpp"

struct Picture {
    HDC dc;
    HBITMAP bitmap;
    DWORD *pixels;
    Picture(int w, int h) {
        BITMAPINFO info{{sizeof(BITMAPINFOHEADER), w, -h, 1, 32}};
        dc = CreateCompatibleDC(nullptr);
        bitmap = CreateDIBSection(dc, &info, DIB_RGB_COLORS, reinterpret_cast<void **>(&pixels), nullptr, 0);
        SelectObject(dc, bitmap);
    }
};

static int drawn(HICON icon) {
    Picture p(32, 32);
    for (int i = 0; i < 1024; ++i) p.pixels[i] = 0x123456;
    DrawIconEx(p.dc, 0, 0, icon, 32, 32, 0, nullptr, DI_NORMAL);
    GdiFlush();
    int n = 0;
    for (int i = 0; i < 1024; ++i) n += (p.pixels[i] & 0xFFFFFF) != 0x123456;
    return n;
}

// Pixels that an icon without alpha covers, by its mask.
static int covered(HICON icon) {
    ICONINFO i{};
    if (!GetIconInfo(icon, &i)) return 0;
    BITMAP m{};
    GetObjectW(i.hbmMask, sizeof m, &m);
    HDC dc = CreateCompatibleDC(nullptr);
    SelectObject(dc, i.hbmMask);
    int n = 0;
    for (int y = 0; y < m.bmHeight; ++y)
        for (int x = 0; x < m.bmWidth; ++x) n += !GetPixel(dc, x, y);
    DeleteDC(dc);
    return n * 100 / (m.bmWidth * m.bmHeight);
}

static void icons() {
    static const int ids[] = {32512, 32513, 32514, 32515, 32516, 32518};
    for (int id : ids) {
        HICON icon = LoadIconW(nullptr, MAKEINTRESOURCEW(id)), copy = CopyIcon(icon);
        const int n = drawn(icon);
        printf("icon %d: %s, its copy %s\n", id, n > 200 && n <= 1024 ? "drawn" : "not drawn", drawn(copy) == n ? "too" : "differs");
        DestroyIcon(copy);
    }
    HICON old = nullptr;
    UINT id;
    PrivateExtractIconsW(L"C:\\Windows\\System32\\charmap.exe", 0, 32, 32, &old, &id, 1, 0);
    const int part = covered(old), larger = covered((HICON)CopyImage(old, IMAGE_ICON, 40, 40, 0));
    printf("an icon without alpha, copied larger: %s\n", part > 20 && abs(larger - part) < 4 ? "the same shape" : "ANOTHER SHAPE");
    printf("arrow: %s\n", LoadCursorW(nullptr, MAKEINTRESOURCEW(32512)) ? "there" : "missing");
}

static void stretching() {
    Picture from(8, 4), to(4, 2);
    for (int i = 0; i < 32; ++i) from.pixels[i] = i % 2 ? 0x00FF8000 : 0x00000040;
    for (int mode : {COLORONCOLOR, HALFTONE}) {
        SetStretchBltMode(to.dc, mode);
        StretchBlt(to.dc, 0, 0, 4, 2, from.dc, 0, 0, 8, 4, SRCCOPY);
        GdiFlush();
        bool even = true;
        for (int i = 1; i < 8; ++i) even = even && to.pixels[i] == to.pixels[0];
        const DWORD p = to.pixels[0] & 0xFFFFFF;
        if (mode == HALFTONE) printf("halftone: %s, %s\n", even ? "even" : "uneven", p == 0x804020 ? "the average" : "something else");
        else printf("colour on colour: %s, %s\n", even ? "even" : "uneven", p == 0x40 || p == 0xFF8000 ? "one of the pixels" : "something else");
    }
}

// Six rows of pixels, 1 to 6. Who scrolls them hears what is to be drawn anew.
static void scrolling(const char *what, int dy, const RECT *clip) {
    Picture p(4, 6);
    for (int i = 0; i < 24; ++i) p.pixels[i] = i / 4 + 1;
    RECT anew{9, 9, 9, 9};
    HRGN region = CreateRectRgn(0, 0, 0, 0);
    const BOOL ok = ScrollDC(p.dc, 0, dy, clip, clip, region, &anew);
    GdiFlush();
    printf("scrolled %s: %s, rows", what, ok ? "yes" : "no");
    for (int y = 0; y < 6; ++y) printf(" %lu", p.pixels[y * 4] & 0xFFFFFF);
    RECT r{};
    GetRgnBox(region, &r);
    printf(", anew %ld,%ld,%ld,%ld, %s\n", anew.left, anew.top, anew.right, anew.bottom, EqualRect(&r, &anew) ? "the region too" : "ANOTHER REGION");
    DeleteObject(region);
}

static void appending() {
    static const wchar_t name[] = L"c:\\t\\append.txt";
    DeleteFileW(name);
    char b[32]{};
    DWORD n;
    for (const char *s : {"one ", "two ", "three"}) {
        HANDLE h = CreateFileW(name, FILE_APPEND_DATA, 0, nullptr, OPEN_ALWAYS, 0, nullptr);
        WriteFile(h, s, static_cast<DWORD>(strlen(s)), &n, nullptr);
        CloseHandle(h);
    }
    HANDLE h = CreateFileW(name, GENERIC_READ, 0, nullptr, OPEN_EXISTING, FILE_FLAG_DELETE_ON_CLOSE, nullptr);
    ReadFile(h, b, sizeof b - 1, &n, nullptr);
    CloseHandle(h);
    printf("appended: %s\n", b);
}

int main() {
    const LONG units = GetDialogBaseUnits();
    printf("dialog units: %d x %d\n", LOWORD(units), HIWORD(units));
    frames();
    icons();
    stretching();
    const RECT part{0, 1, 4, 5};
    scrolling("down", 1, nullptr);
    scrolling("up", -2, nullptr);
    scrolling("in a part", 1, &part);
    scrolling("all out", 6, nullptr);
    appending();
}
