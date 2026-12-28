// What a process has read and written, its working set, and the room in the registry: what JavaScript runtimes and
// Windows Installer ask before they go on.
#include <windows.h>
#include <psapi.h>

#include <cstdio>

static void of(const char* who, HANDLE p) {
    IO_COUNTERS io{};
    const BOOL ok = GetProcessIoCounters(p, &io);
    SIZE_T least = 0, most = 0;
    const BOOL set = GetProcessWorkingSetSize(p, &least, &most);
    printf("%s: counters %d, has read: %d; working set %d, sensible: %d\n", who, ok, io.ReadOperationCount > 0, set, least > 0 && most > least);
}

int main() {
    IO_COUNTERS before{}, after{};
    GetProcessIoCounters(GetCurrentProcess(), &before);
    static char block[1 << 16];
    HANDLE f = CreateFileW(L"C:\\t\\usage.tmp", GENERIC_READ | GENERIC_WRITE, 0, nullptr, CREATE_ALWAYS, FILE_FLAG_DELETE_ON_CLOSE, nullptr);
    DWORD n = 0;
    for (int i = 0; i < 16; ++i) WriteFile(f, block, sizeof block, &n, nullptr);
    CloseHandle(f);
    GetProcessIoCounters(GetCurrentProcess(), &after);
    printf("a megabyte more: %d\n", after.WriteTransferCount - before.WriteTransferCount >= 1 << 20);
    of("itself", GetCurrentProcess());

    STARTUPINFOW si{sizeof si};
    PROCESS_INFORMATION pi{};
    wchar_t cmd[] = L"cmd.exe /c pause";
    HANDLE in, keep;
    SECURITY_ATTRIBUTES sa{sizeof sa, nullptr, TRUE};
    CreatePipe(&in, &keep, &sa, 0);
    si.dwFlags = STARTF_USESTDHANDLES;
    si.hStdInput = in;
    si.hStdOutput = si.hStdError = nullptr;
    CreateProcessW(nullptr, cmd, nullptr, nullptr, TRUE, 0, nullptr, nullptr, &si, &pi);
    Sleep(500);
    of("another", pi.hProcess);
    TerminateProcess(pi.hProcess, 0);

    DWORD allowed = 0, used = 0;
    const BOOL ok = GetSystemRegistryQuota(&allowed, &used);
    printf("registry: %d, room for 8 MB: %d\n", ok, allowed > used && allowed - used > 8096 * 1024);
}
