// ARM64 guest probe. Run with "user" or with --system and "system".
#include <windows.h>
#include <winternl.h>
#include <stdio.h>

extern "C" NTSTATUS NTAPI NtAlpcCreatePort(HANDLE*, OBJECT_ATTRIBUTES*, void*);
extern "C" NTSTATUS NTAPI NtAlpcQueryInformation(HANDLE, ULONG, void*, ULONG, ULONG*);
extern "C" NTSTATUS NTAPI NtAlpcConnectPort(HANDLE*, UNICODE_STRING*, OBJECT_ATTRIBUTES*, void*, ULONG,
                                            PSID, void*, SIZE_T*, void*, void*, LARGE_INTEGER*);

static void require(bool ok, const char* step) {
    if (!ok) {
        printf("FAIL %s\n", step);
        ExitProcess(1);
    }
}

static DWORD token_session(HANDLE token) {
    DWORD id, size;
    require(GetTokenInformation(token, TokenSessionId, &id, sizeof id, &size) && size == sizeof id, "TokenSessionId");
    return id;
}

static void check_process(DWORD pid, DWORD expected) {
    DWORD session;
    require(ProcessIdToSessionId(pid, &session) && session == expected, "ProcessIdToSessionId");
    HANDLE process = OpenProcess(PROCESS_QUERY_LIMITED_INFORMATION, FALSE, pid), token, copy;
    require(process && OpenProcessToken(process, TOKEN_QUERY | TOKEN_DUPLICATE, &token), "OpenProcessToken");
    require(token_session(token) == expected, "process token");
    require(DuplicateToken(token, SecurityImpersonation, &copy) && token_session(copy) == expected, "duplicate token");
    CloseHandle(copy);
    CloseHandle(token);
    CloseHandle(process);
    static BYTE list[1024 * 1024];
    require(NtQuerySystemInformation(SystemProcessInformation, list, sizeof list, nullptr) == 0, "process list");
    auto* row = reinterpret_cast<SYSTEM_PROCESS_INFORMATION*>(list);
    while ((ULONG_PTR)row->UniqueProcessId != pid) {
        require(row->NextEntryOffset != 0, "pid absent");
        row = reinterpret_cast<SYSTEM_PROCESS_INFORMATION*>((BYTE*)row + row->NextEntryOffset);
    }
    require(row->SessionId == expected, "enumerated session");
    printf("pid %lu process, token, duplicate and list agree on %lu\n", pid, expected);
}

extern "C" void entry() {
    setvbuf(stdout, nullptr, _IONBF, 0);
    auto args = GetCommandLineW();
    auto mode = args + lstrlenW(args);
    while (mode > args && mode[-1] != L' ') --mode;
    bool system = !lstrcmpW(mode, L"system");
    require(system || !lstrcmpW(mode, L"user"), "expected user or system");
    DWORD expected = system ? 0 : 1;
    PROCESS_BASIC_INFORMATION info;
    require(NtQueryInformationProcess(GetCurrentProcess(), ProcessBasicInformation, &info, sizeof info, nullptr) == 0,
            "ProcessBasicInformation");
    require(*(DWORD*)((BYTE*)info.PebBaseAddress + 0x2c0) == expected, "PEB");
    HANDLE port;
    require(NtAlpcCreatePort(&port, nullptr, nullptr) == 0, "create ALPC port");
    DWORD owner[2] = {~0u, ~0u}, size = 0;
    require(NtAlpcQueryInformation(port, 12, owner, sizeof owner, &size) == 0 && size == sizeof owner &&
            owner[0] == expected && owner[1] == GetCurrentProcessId(), "ALPC server session and PID");
    CloseHandle(port);
    printf("PEB and ALPC session %lu\n", expected);
    UNICODE_STRING name;
    RtlInitUnicodeString(&name, L"\\SmApiPort");
    require(NtAlpcConnectPort(&port, &name, nullptr, nullptr, 0, nullptr, nullptr, nullptr, nullptr, nullptr, nullptr)
            == 0, "connect to smss");
    require(NtAlpcQueryInformation(port, 12, owner, sizeof owner, &size) == 0 &&
            owner[0] == 0 && owner[1] == 0x20, "smss ALPC server session and PID");
    CloseHandle(port);
    check_process(owner[1], 0);
    check_process(GetCurrentProcessId(), expected);
    if (!system) {
        auto manager = OpenSCManagerW(nullptr, nullptr, SC_MANAGER_CONNECT);
        require(manager, "SCM");
        auto rpc = OpenServiceW(manager, L"RpcSs", SERVICE_QUERY_STATUS);
        SERVICE_STATUS_PROCESS status;
        require(rpc && QueryServiceStatusEx(rpc, SC_STATUS_PROCESS_INFO, (BYTE*)&status, sizeof status, &size) &&
                status.dwCurrentState == SERVICE_RUNNING && status.dwProcessId, "RpcSs running");
        printf("RpcSs ");
        check_process(status.dwProcessId, 0);
        CloseServiceHandle(rpc);
        CloseServiceHandle(manager);
    }
    puts("PASS");
    ExitProcess(0);
}
