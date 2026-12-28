// What a program is told of Windows' version, and of what its own manifest says: the same whoever started it. And other
// things that programs ask when they start.
#include <windows.h>
#include <winternl.h>
#include <stdio.h>

static ULONG rights(HANDLE h) {
    IO_STATUS_BLOCK io;
    ULONG mask = 0;
    NtQueryInformationFile(h, &io, &mask, sizeof mask, static_cast<FILE_INFORMATION_CLASS>(8) /*FileAccessInformation*/);
    return mask;
}

static int heard;
static LRESULT CALLBACK hear(HWND w, UINT m, WPARAM wp, LPARAM lp) {
    if (m != WM_USER) return DefWindowProcW(w, m, wp, lp);
    ++heard;
    return 0;
}

// A directory with many files, whose names are known by heart: is that still so when it changes?
static void crowd() {
    WCHAR name[64];
    CreateDirectoryW(L"crowd", nullptr);
    auto there = [](const WCHAR *n) { return GetFileAttributesW(n) != INVALID_FILE_ATTRIBUTES; };
    auto make = [](const WCHAR *n) { CloseHandle(CreateFileW(n, GENERIC_WRITE, 0, nullptr, CREATE_ALWAYS, 0, nullptr)); };
    int wrong = 0;
    for (int i = 0; i < 700; ++i) {
        swprintf(name, 64, L"crowd\\File%d", i);
        make(name);
        swprintf(name, 64, L"crowd\\FILE%d", i);
        wrong += !there(name);
        swprintf(name, 64, L"crowd\\FILE%d", i + 1);
        wrong += there(name);
    }
    MoveFileW(L"crowd\\file5", L"crowd\\Moved");
    DeleteFileW(L"crowd\\file6");
    wrong += there(L"crowd\\FILE5") + !there(L"crowd\\MOVED") + there(L"crowd\\FILE6");
    // Another process changes it, and then another directory has its name.
    _wsystem(L"del crowd\\file7 & echo x>crowd\\Theirs");
    wrong += there(L"crowd\\FILE7") + !there(L"crowd\\THEIRS");
    MoveFileW(L"crowd", L"crowd2");
    CreateDirectoryW(L"crowd", nullptr);
    make(L"crowd\\New");
    wrong += there(L"crowd\\FILE8") + !there(L"crowd\\NEW") + !there(L"crowd2\\FILE8");
    _wsystem(L"rmdir /s /q crowd crowd2");
    printf("a crowded directory: %d wrong\n", wrong + there(L"crowd") + there(L"crowd2"));
}

// Closing a pipe ends what waits on it before CloseHandle returns: afterwards the memory is the program's again.
static void close_waiting() {
    int late = 0, unended = 0;
    for (int i = 0; i < 300; ++i) {
        HANDLE server = CreateNamedPipeW(L"\\\\.\\pipe\\closes", PIPE_ACCESS_DUPLEX | FILE_FLAG_OVERLAPPED, 0, 4, 4096, 4096, 0, nullptr);
        HANDLE client = CreateFileW(L"\\\\.\\pipe\\closes", GENERIC_READ | GENERIC_WRITE, 0, nullptr, OPEN_EXISTING, FILE_FLAG_OVERLAPPED, nullptr);
        static OVERLAPPED o;
        static char data[16];
        o = {};
        ReadFile(i & 1 ? server : client, data, sizeof data, nullptr, &o);
        CloseHandle(i & 1 ? server : client);
        unended += o.Internal != 0xC0000120;
        memset(&o, 0x55, sizeof o);
        for (int k = 0; k < 20; ++k) SwitchToThread();
        late += o.Internal != ULONG_PTR(0x5555555555555555);
        CloseHandle(i & 1 ? client : server);
    }
    printf("closed while reading: %d not ended, %d written to later\n", unended, late);
}

int main() {
    OSVERSIONINFOEXW v{};
    v.dwOSVersionInfoSize = sizeof v;
    GetVersionExW(reinterpret_cast<OSVERSIONINFOW *>(&v));
    OSVERSIONINFOEXW ten{};
    ten.dwOSVersionInfoSize = sizeof ten;
    ten.dwMajorVersion = 10;
    const DWORDLONG least = VerSetConditionMask(VerSetConditionMask(0, VER_MAJORVERSION, VER_GREATER_EQUAL), VER_MINORVERSION, VER_GREATER_EQUAL);
    printf("Windows %lu.%lu, at least 10: %d\n", v.dwMajorVersion, v.dwMinorVersion, VerifyVersionInfoW(&ten, VER_MAJORVERSION | VER_MINORVERSION, least));
    // The processors, asked for the old way: how many cores, and that they are there once each.
    static SYSTEM_LOGICAL_PROCESSOR_INFORMATION cpus[128];
    DWORD bytes = sizeof cpus, cores = 0;
    ULONG_PTR all = 0;
    const BOOL told = GetLogicalProcessorInformation(cpus, &bytes);
    for (DWORD i = 0; i < bytes / sizeof *cpus; ++i)
        if (cpus[i].Relationship == RelationProcessorCore) all |= cpus[i].ProcessorMask, ++cores;
    printf("processors: %d, all of them %d\n", told, all && static_cast<DWORD>(__builtin_popcountll(all)) == cores && cores == GetActiveProcessorCount(0));
    // A desktop and a window station of one's own.
    HWINSTA station = CreateWindowStationW(nullptr, 0, WINSTA_ALL_ACCESS, nullptr), was = GetProcessWindowStation();
    SetProcessWindowStation(station);
    HDESK desktop = CreateDesktopW(L"another", nullptr, nullptr, 0, GENERIC_ALL, nullptr);
    const bool moved = GetProcessWindowStation() == station;
    SetProcessWindowStation(was);
    WCHAR name[32] = {};
    GetUserObjectInformationW(desktop, UOI_NAME, name, sizeof name, nullptr);
    BYTE sd[256];
    DWORD size = 0;
    SECURITY_INFORMATION what = DACL_SECURITY_INFORMATION;
    printf("desktop %ls, moved %d, security %d", name, moved, GetUserObjectSecurity(station, &what, sd, sizeof sd, &size));
    const BOOL closed = CloseDesktop(desktop);
    printf(", closed %d %d\n", closed, CloseWindowStation(station));
    // One that ended is still there for who has a handle to it.
    STARTUPINFOW si{sizeof si};
    PROCESS_INFORMATION pi{};
    WCHAR line[] = L"cmd.exe /c exit 7";
    CreateProcessW(nullptr, line, nullptr, nullptr, FALSE, 0, nullptr, nullptr, &si, &pi);
    WaitForSingleObject(pi.hProcess, INFINITE);
    HANDLE again = OpenProcess(SYNCHRONIZE | PROCESS_QUERY_LIMITED_INFORMATION, FALSE, pi.dwProcessId);
    DWORD code = 0;
    GetExitCodeProcess(again, &code);
    printf("ended: opened %d, wait %lu, code %lu\n", again != nullptr, WaitForSingleObject(again, 1000), code);

    HANDLE r = nullptr, w = nullptr;
    CreatePipe(&r, &w, nullptr, 0);
    const ULONG in = rights(r), out = rights(w);
    printf("pipe: one end reads %d writes %d, the other %d %d\n", !!(in & FILE_READ_DATA), !!(in & FILE_WRITE_DATA), !!(out & FILE_READ_DATA), !!(out & FILE_WRITE_DATA));
    // What setup programs choose their files by, letter by letter.
    WCHAR arch[32] = {};
    size = sizeof arch;
    RegGetValueW(HKEY_LOCAL_MACHINE, L"SYSTEM\\CurrentControlSet\\Control\\Session Manager\\Environment", L"PROCESSOR_ARCHITECTURE", RRF_RT_REG_SZ, nullptr, arch, &size);
    printf("processor %ls\n", arch);
    // Without a function to call, the message waits until the thread looks for messages.
    WNDCLASSW wc{};
    wc.lpfnWndProc = hear;
    wc.lpszClassName = L"Hears";
    RegisterClassW(&wc);
    HWND window = CreateWindowW(L"Hears", L"", 0, 0, 0, 0, 0, HWND_MESSAGE, nullptr, nullptr, nullptr);
    SendMessageCallbackW(window, WM_USER, 0, 0, nullptr, 0);
    const int before = heard;
    MSG msg;
    PeekMessageW(&msg, nullptr, 0, 0, PM_NOREMOVE);
    printf("message to oneself: heard %d, then %d\n", before, heard);
    // A thread can be interrupted by a call of a function, with its context. Whoever offers it has to do it.
    auto queue = reinterpret_cast<BOOL(WINAPI *)(PAPCFUNC, HANDLE, ULONG_PTR, DWORD)>(GetProcAddress(GetModuleHandleW(L"kernelbase.dll"), "QueueUserAPC2"));
    static ULONG_PTR *given;
    given = nullptr;
    const BOOL offered = queue([](ULONG_PTR data) CALLBACK { given = reinterpret_cast<ULONG_PTR *>(data); }, GetCurrentThread(), 5, 0x10001);
    SleepEx(0, TRUE);
    printf("interrupted by a call: %s\n", !offered ? "not offered" : given ? "done" : "without its data");
    crowd();
    close_waiting();

    struct { DWORD count; struct { GUID id; DWORD type; ULONGLONG tested; } of[8]; } known;
    SIZE_T n = 0;
    if (!QueryActCtxW(0, nullptr, nullptr, 6 /*CompatibilityInformationInActivationContext*/, &known, sizeof known, &n))
        return printf("nothing known: %lu\n", GetLastError()), 1;
    for (DWORD i = 0; i < known.count; ++i) printf("knows %08lx, type %lu\n", known.of[i].id.Data1, known.of[i].type);
}
