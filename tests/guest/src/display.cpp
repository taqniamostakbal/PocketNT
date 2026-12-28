// The display as programs find it: through QueryDisplayConfig and DXGI, whose WaitForVBlank paces browsers and games.
#include <windows.h>
#include <dxgi1_2.h>

#include <cstdio>

static double seconds() {
    LARGE_INTEGER t, f;
    QueryPerformanceCounter(&t);
    QueryPerformanceFrequency(&f);
    return double(t.QuadPart) / f.QuadPart;
}
static const char* yes(bool b) { return b ? "yes" : "no"; }

static void config(int w, int h) {
    UINT32 paths = 0, modes = 0;
    LONG e = GetDisplayConfigBufferSizes(QDC_ONLY_ACTIVE_PATHS, &paths, &modes);
    printf("config: %ld, %u path, %u modes\n", e, paths, modes);
    DISPLAYCONFIG_PATH_INFO p[4] = {};
    DISPLAYCONFIG_MODE_INFO m[8] = {};
    paths = 4, modes = 8;
    e = QueryDisplayConfig(QDC_ONLY_ACTIVE_PATHS, &paths, p, &modes, m, nullptr);
    if (e || paths != 1 || modes != 2) {
        printf("query: %ld, %u paths, %u modes\n", e, paths, modes);
        return;
    }
    auto& s = m[p[0].sourceInfo.modeInfoIdx & 1].sourceMode;
    auto& r = p[0].targetInfo.refreshRate;
    const bool active = p[0].flags & DISPLAYCONFIG_PATH_ACTIVE && p[0].targetInfo.targetAvailable;
    const bool whole = int(s.width) == w && int(s.height) == h && s.position.x == 0 && s.position.y == 0;
    if (active && whole && r.Numerator == 60 && r.Denominator == 1) puts("query: the display in use");
    else printf("active: %s, %u/%u a second, as big as the screen: %s\n", yes(active), r.Numerator, r.Denominator, yes(whole));
}

static void output(int w, int h) {
    IDXGIFactory1* f = nullptr;
    IDXGIAdapter1* a = nullptr;
    IDXGIOutput* o = nullptr;
    CreateDXGIFactory1(__uuidof(IDXGIFactory1), reinterpret_cast<void**>(&f));
    if (!f || f->EnumAdapters1(0, &a) || a->EnumOutputs(0, &o)) {
        printf("the first adapter has no output\n");
        return;
    }
    DXGI_OUTPUT_DESC d;
    o->GetDesc(&d);
    printf("output: %ls, as big as the screen: %s, the primary monitor: %s\n", d.DeviceName,
           yes(d.DesktopCoordinates.right - d.DesktopCoordinates.left == w && d.DesktopCoordinates.bottom - d.DesktopCoordinates.top == h),
           yes(d.Monitor == MonitorFromPoint({}, MONITOR_DEFAULTTOPRIMARY)));
    o->WaitForVBlank();
    double t = seconds();
    HRESULT e = 0;
    for (int i = 0; i < 60; ++i) e |= o->WaitForVBlank();
    t = seconds() - t;
    printf("60 pictures: %lx, a second: %s\n", e, yes(t > 0.95 && t < 1.3));
}

int main() {
    int w = GetSystemMetrics(SM_CXSCREEN), h = GetSystemMetrics(SM_CYSCREEN);
    config(w, h);
    output(w, h);
}
