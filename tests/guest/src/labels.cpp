// Mandatory labels: tokens, processes and threads always have one, a file only if somebody gave it one.
#include <windows.h>

#include <cstdio>

static void look(const char* what, HANDLE h) {
    alignas(8) BYTE b[256];
    DWORD n = 0;
    ACL* acl = nullptr;
    BOOL there = FALSE, usual = FALSE;
    if (!GetKernelObjectSecurity(h, LABEL_SECURITY_INFORMATION, b, sizeof b, &n) || !GetSecurityDescriptorSacl(b, &there, &acl, &usual)) {
        printf("%s: error %lu\n", what, GetLastError());
        return;
    }
    SYSTEM_MANDATORY_LABEL_ACE* ace = nullptr;
    if (!there || !acl || !GetAce(acl, 0, reinterpret_cast<void**>(&ace))) {
        printf("%s: none\n", what);
        return;
    }
    SID* sid = reinterpret_cast<SID*>(&ace->SidStart);
    printf("%s: type %x, a label's SID %d, level at least medium %d\n", what, ace->Header.AceType, sid->IdentifierAuthority.Value[5] == 16,
           sid->SubAuthority[0] >= 0x2000);
}

int main() {
    HANDLE token = nullptr;
    OpenProcessToken(GetCurrentProcess(), TOKEN_ALL_ACCESS, &token);
    look("token", token);
    look("process", GetCurrentProcess());
    look("thread", GetCurrentThread());
    HANDLE same = OpenProcess(PROCESS_ALL_ACCESS, FALSE, GetCurrentProcessId());
    look("opened process", same);
    wchar_t path[MAX_PATH];
    GetModuleFileNameW(nullptr, path, MAX_PATH);
    HANDLE file = CreateFileW(path, READ_CONTROL, FILE_SHARE_READ, nullptr, OPEN_EXISTING, 0, nullptr);
    look("file", file);
}
