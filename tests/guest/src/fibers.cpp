// Fibers with stacks that grow as they are used: Windows moves their guard pages on, and at the end the program hears of it.
#include <windows.h>
#include <stdio.h>
#include <string.h>

static void *g_main, *g_other;
static int g_depth;
static DWORD g_code;
static volatile char g_sink;

__declspec(noinline) static int deep(int n) {
    volatile char here[700];
    here[0] = here[699] = static_cast<char>(n);
    const int below = n ? deep(n - 1) : 0;
    g_sink = here[699];
    return below + 1;
}

static void WINAPI used_deeply(void *) {
    for (;;) {
        g_depth = deep(1000);  // 700 KB of the megabyte
        SwitchToFiber(g_main);
    }
}

// The kernel writes to a part of the stack that the program has not been to.
static void WINAPI given_to_kernel(void *) {
    char *far_below = static_cast<char *>(_alloca(16)) - 0x2800;
    SIZE_T got = 0;
    const char text[] = "written by the kernel";
    const BOOL ok = ReadProcessMemory(GetCurrentProcess(), text, far_below, sizeof text, &got);
    printf("by the kernel: %d, %d bytes, the same %d\n", ok, static_cast<int>(got), !memcmp(far_below, text, sizeof text));
    SwitchToFiber(g_main);
}

static LONG WINAPI too_deep(EXCEPTION_POINTERS *e) {
    if (e->ExceptionRecord->ExceptionCode != STATUS_STACK_OVERFLOW) return EXCEPTION_CONTINUE_SEARCH;
    g_code = e->ExceptionRecord->ExceptionCode;
    SwitchToFiber(g_main);  // the fiber is not gone on with
    return EXCEPTION_CONTINUE_SEARCH;
}

static void WINAPI used_up(void *) {
    ULONG room = 0x4000;
    SetThreadStackGuarantee(&room);
    deep(1 << 20);
}

int main() {
    setvbuf(stdout, nullptr, _IONBF, 0);
    g_main = ConvertThreadToFiber(nullptr);
    g_other = CreateFiberEx(0x1000, 0x100000, 0, used_deeply, nullptr);
    SwitchToFiber(g_other);
    printf("used deeply: %d\n", g_depth);
    g_depth = 0;
    SwitchToFiber(g_other);
    printf("and again: %d\n", g_depth);
    DeleteFiber(g_other);

    SwitchToFiber(CreateFiberEx(0x1000, 0x100000, 0, given_to_kernel, nullptr));

    AddVectoredExceptionHandler(1, too_deep);
    SwitchToFiber(CreateFiberEx(0x1000, 0x40000, 0, used_up, nullptr));
    printf("used up: %lx\n", g_code);
    return 0;
}
