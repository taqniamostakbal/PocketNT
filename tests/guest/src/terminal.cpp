// A pseudoconsole as terminals in editors make it: the console host gets the server's ends of named pipes that nobody has connected
// to yet, and the program in it has its input and output from the console alone. It is no console program itself: consoles are then
// the console host's, as on the desktop.
#define _WIN32_WINNT 0x0A00
#include <windows.h>

#include <cstdio>
#include <initializer_list>
#include <string>

using Create = HRESULT(WINAPI*)(COORD, HANDLE, HANDLE, DWORD, void**);
using Close = void(WINAPI*)(void*);

static HANDLE server(const wchar_t* name) {
    SECURITY_ATTRIBUTES inherit{sizeof inherit, nullptr, TRUE};
    return CreateNamedPipeW(name, PIPE_ACCESS_INBOUND | PIPE_ACCESS_OUTBOUND | FILE_FLAG_FIRST_PIPE_INSTANCE,
                            PIPE_TYPE_BYTE | PIPE_READMODE_BYTE | PIPE_WAIT, 1, 128 * 1024, 128 * 1024, 30000, &inherit);
}

int WINAPI WinMain(HINSTANCE, HINSTANCE, LPSTR, int) {
    freopen("C:\\t\\terminal.txt", "w", stdout);
    HMODULE k = GetModuleHandleW(L"kernel32.dll");
    auto create = reinterpret_cast<Create>(GetProcAddress(k, "CreatePseudoConsole"));
    auto close = reinterpret_cast<Close>(GetProcAddress(k, "ClosePseudoConsole"));
    HANDLE in = server(L"\\\\.\\pipe\\pnt-in"), out = server(L"\\\\.\\pipe\\pnt-out");
    void* console = nullptr;
    printf("made: %lx\n", create({80, 25}, in, out, 0, &console));
    Sleep(500);  // the host reads from what is not connected
    HANDLE to = CreateFileW(L"\\\\.\\pipe\\pnt-in", GENERIC_READ | GENERIC_WRITE, 0, nullptr, OPEN_EXISTING, 0, nullptr);
    HANDLE from = CreateFileW(L"\\\\.\\pipe\\pnt-out", GENERIC_READ | GENERIC_WRITE, 0, nullptr, OPEN_EXISTING, 0, nullptr);
    printf("opened: %d %d\n", to != INVALID_HANDLE_VALUE, from != INVALID_HANDLE_VALUE);
    for (HANDLE h : {in, out}) {
        const BOOL ok = ConnectNamedPipe(h, nullptr);
        printf("connected: %d\n", ok || GetLastError() == ERROR_PIPE_CONNECTED);
    }
    STARTUPINFOEXW si{};
    si.StartupInfo.cb = sizeof si;
    si.StartupInfo.dwFlags = STARTF_USESTDHANDLES;  // none
    SIZE_T size = 0;
    InitializeProcThreadAttributeList(nullptr, 1, 0, &size);
    std::string room(size, '\0');
    si.lpAttributeList = reinterpret_cast<LPPROC_THREAD_ATTRIBUTE_LIST>(room.data());
    InitializeProcThreadAttributeList(si.lpAttributeList, 1, 0, &size);
    UpdateProcThreadAttribute(si.lpAttributeList, 0, PROC_THREAD_ATTRIBUTE_PSEUDOCONSOLE, console, sizeof console, nullptr, nullptr);
    PROCESS_INFORMATION pi{};
    wchar_t line[] = L"cmd.exe /d /q /k prompt #";
    printf("started: %d\n", CreateProcessW(nullptr, line, nullptr, nullptr, FALSE, EXTENDED_STARTUPINFO_PRESENT, nullptr, nullptr,
                                           &si.StartupInfo, &pi));
    std::string all;
    auto wait_for = [&](const char* what) {
        for (int i = 0; i < 1000; ++i) {
            DWORD there = 0, got = 0;
            if (!PeekNamedPipe(from, nullptr, 0, nullptr, &there, nullptr)) return printf("broken: %lu\n", GetLastError()), false;
            if (there) {
                char b[4096];
                ReadFile(from, b, sizeof b, &got, nullptr);
                all.append(b, got);
            }
            if (all.find(what) != all.npos) return true;
            if (!there) Sleep(10);
        }
        for (char& ch : all) if (ch < 32) ch = '^';
        printf("only: %s\n", all.c_str());
        return false;
    };
    printf("prompt: %d\n", wait_for("#"));
    DWORD n;
    WriteFile(to, "set /a 6*7\r", 11, &n, nullptr);
    printf("answer: %d\n", wait_for("42"));
    WriteFile(to, "exit 5\r", 7, &n, nullptr);
    DWORD code = 0;
    WaitForSingleObject(pi.hProcess, 10000);
    GetExitCodeProcess(pi.hProcess, &code);
    printf("ended: %lu\n", code);
    CloseHandle(in);
    CloseHandle(out);
    CloseHandle(from);
    close(console);
    return 0;
}
