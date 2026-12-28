// How fast programs run: the same work built for ARM64, x64 and x86, the last two through Windows' own translator.
// scripts/bench.sh builds and runs it. Each line: what, and how much of it is done in a second. The best of five turns.
#include <windows.h>

#include <cmath>
#include <cstdint>
#include <cstdio>
#include <cstdlib>
#include <cstring>

static double now() {
    static LARGE_INTEGER f;
    if (!f.QuadPart) QueryPerformanceFrequency(&f);
    LARGE_INTEGER t;
    QueryPerformanceCounter(&t);
    return double(t.QuadPart) / double(f.QuadPart);
}
static volatile uint64_t g_sink;

template <typename F>
static void measure(const char* what, const char* unit, double amount, F work) {
    work();  // once for the translator and the caches
    double best = 1e9;
    for (int i = 0; i < 5; ++i) {
        const double start = now();
        work();
        const double took = now() - start;
        if (took < best) best = took;
    }
    printf("%-34s %10.1f %s\n", what, amount / best, unit);
}

static uint32_t g_table[256];
static uint32_t crc(const uint8_t* p, size_t n) {
    uint32_t c = ~0u;
    while (n--) c = g_table[(c ^ *p++) & 0xFF] ^ c >> 8;
    return ~c;
}
static int less(const void* a, const void* b) {
    const uint32_t x = *static_cast<const uint32_t*>(a), y = *static_cast<const uint32_t*>(b);
    return x < y ? -1 : x > y;
}
static int queens(int n, unsigned cols, unsigned left, unsigned right) {
    const unsigned all = (1u << n) - 1;
    if (cols == all) return 1;
    int found = 0;
    for (unsigned free = all & ~(cols | left | right); free;) {
        const unsigned bit = free & (0u - free);
        free ^= bit;
        found += queens(n, cols | bit, (left | bit) << 1, (right | bit) >> 1);
    }
    return found;
}
static DWORD WINAPI count(void* p) {
    uint64_t x = reinterpret_cast<uintptr_t>(p) + 1;
    for (int i = 0; i < 100000000; ++i) x = x * 6364136223846793005ull + 1442695040888963407ull;
    g_sink = x;
    return 0;
}

int main() {
    setvbuf(stdout, nullptr, _IONBF, 0);
    for (uint32_t i = 0; i < 256; ++i) {
        uint32_t c = i;
        for (int k = 0; k < 8; ++k) c = c & 1 ? 0xEDB88320u ^ c >> 1 : c >> 1;
        g_table[i] = c;
    }
    constexpr size_t kBytes = 32 << 20;
    auto* a = static_cast<uint8_t*>(malloc(kBytes));
    auto* b = static_cast<uint8_t*>(malloc(kBytes));
    for (size_t i = 0; i < kBytes; ++i) a[i] = uint8_t(i * 7 + (i >> 9));
    measure("checksums (whole numbers)", "MB/s", 8, [&] { g_sink = crc(a, 8 << 20); });
    measure("queens (branches and calls)", "boards/s", 1, [&] { g_sink = queens(11, 0, 0, 0); });
    measure("sorting", "million/s", 1, [&] {
        auto* n = reinterpret_cast<uint32_t*>(b);
        uint32_t x = 1;
        for (int i = 0; i < 1000000; ++i) n[i] = x = x * 1664525u + 1013904223u;
        qsort(n, 1000000, 4, less);
        g_sink = n[5];
    });
    measure("matrices (floating point)", "Mflop/s", 2 * 200.0 * 200 * 200 / 1e6, [&] {
        static double x[200][200], y[200][200], z[200][200];
        for (int i = 0; i < 200; ++i)
            for (int k = 0; k < 200; ++k) x[i][k] = i + k, y[i][k] = i - k, z[i][k] = 0;
        for (int i = 0; i < 200; ++i)
            for (int k = 0; k < 200; ++k)
                for (int j = 0; j < 200; ++j) z[i][j] += x[i][k] * y[k][j];
        g_sink = uint64_t(z[3][5]);
    });
    measure("sines", "million/s", 1, [&] {
        double s = 0;
        for (int i = 0; i < 1000000; ++i) s += sin(i * 0.001);
        g_sink = uint64_t(s * 1000);
    });
    measure("copying memory", "MB/s", 32, [&] { memcpy(b, a, kBytes); });
    SYSTEM_INFO si;
    GetSystemInfo(&si);
    measure("all processors", "billion/s", 0.1 * si.dwNumberOfProcessors, [&] {
        HANDLE t[64];
        const DWORD n = si.dwNumberOfProcessors < 64 ? si.dwNumberOfProcessors : 64;
        for (DWORD i = 0; i < n; ++i) t[i] = CreateThread(nullptr, 0, count, reinterpret_cast<void*>(uintptr_t(i)), 0, nullptr);
        WaitForMultipleObjects(n, t, TRUE, INFINITE);
        for (DWORD i = 0; i < n; ++i) CloseHandle(t[i]);
    });
    HANDLE e = CreateEventW(nullptr, TRUE, FALSE, nullptr);
    measure("calls of the system", "thousand/s", 100, [&] { for (int i = 0; i < 100000; ++i) SetEvent(e); });
    measure("files made, written and deleted", "a second", 200, [&] {
        wchar_t dir[MAX_PATH], name[MAX_PATH];
        GetTempPathW(MAX_PATH, dir);
        for (int i = 0; i < 200; ++i) {
            wsprintfW(name, L"%sspeed%d.tmp", dir, i);
            HANDLE f = CreateFileW(name, GENERIC_WRITE, 0, nullptr, CREATE_ALWAYS, FILE_FLAG_DELETE_ON_CLOSE, nullptr);
            DWORD n;
            WriteFile(f, a, 4096, &n, nullptr);
            CloseHandle(f);
        }
    });
    measure("programs started", "a second", 5, [&] {
        for (int i = 0; i < 5; ++i) {
            STARTUPINFOW s = {sizeof s};
            PROCESS_INFORMATION p;
            wchar_t line[] = L"cmd.exe /c exit";
            if (!CreateProcessW(nullptr, line, nullptr, nullptr, FALSE, 0, nullptr, nullptr, &s, &p)) return;
            WaitForSingleObject(p.hProcess, INFINITE);
            CloseHandle(p.hThread), CloseHandle(p.hProcess);
        }
    });
}
