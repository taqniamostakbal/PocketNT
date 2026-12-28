// A program that hears of every exception first, as Java does, hears of none when Windows' libraries ask for the exception level.
#include <windows.h>

#include <cstdio>

static int heard;

static LONG CALLBACK first(EXCEPTION_POINTERS* e) {
    if (e->ExceptionRecord->ExceptionCode == EXCEPTION_ILLEGAL_INSTRUCTION) ++heard;
    return EXCEPTION_CONTINUE_SEARCH;
}

int main() {
    setvbuf(stdout, nullptr, _IONBF, 0);
    AddVectoredExceptionHandler(1, first);
    bool there = LoadLibraryW(L"ole32.dll") != nullptr;
    printf("ole32.dll: %d, illegal instructions %d\n", there, heard);
    unsigned long long level = 0, other = 5;
#ifdef __aarch64__
    level = 77;
    __asm__ volatile("mrs %0, CurrentEL" : "=r"(level));
    __asm__ volatile("mrs xzr, CurrentEL\n mov %0, #5" : "=r"(other));  // into no register, and what follows runs
#endif
    printf("CurrentEL: %llu, then %llu, illegal instructions %d\n", level, other, heard);
}
