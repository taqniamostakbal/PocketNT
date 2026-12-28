// A program started without an administrator's rights: what it is told about itself, and that its children are the same.
#include <windows.h>
#include <winsafer.h>

#include <cstdio>
#include <cwchar>

static void who(const char* name, HANDLE t) {
    TOKEN_ELEVATION e{};
    DWORD n = 0;
    GetTokenInformation(t, TokenElevation, &e, sizeof e, &n);
    alignas(8) BYTE b[2048];
    GetTokenInformation(t, TokenIntegrityLevel, b, sizeof b, &n);
    const DWORD level = *GetSidSubAuthority(reinterpret_cast<TOKEN_MANDATORY_LABEL*>(b)->Label.Sid, 0);
    GetTokenInformation(t, TokenPrivileges, b, sizeof b, &n);
    const DWORD privileges = reinterpret_cast<TOKEN_PRIVILEGES*>(b)->PrivilegeCount;
    SID_IDENTIFIER_AUTHORITY nt = SECURITY_NT_AUTHORITY;
    PSID admins;
    AllocateAndInitializeSid(&nt, 2, SECURITY_BUILTIN_DOMAIN_RID, DOMAIN_ALIAS_RID_ADMINS, 0, 0, 0, 0, 0, 0, &admins);
    HANDLE copy = nullptr;
    DuplicateToken(t, SecurityImpersonation, &copy);
    BOOL member = 9;
    CheckTokenMembership(copy, admins, &member);
    LUID_AND_ATTRIBUTES debug{};
    LookupPrivilegeValueW(nullptr, L"SeDebugPrivilege", &debug.Luid);
    TOKEN_PRIVILEGES want{1, {debug}};
    want.Privileges[0].Attributes = SE_PRIVILEGE_ENABLED;
    SetLastError(0);
    AdjustTokenPrivileges(t, FALSE, &want, 0, nullptr, nullptr);
    const DWORD error = GetLastError();
    printf("%s: elevated %lu, administrator %d, integrity %lx, %s privileges, may debug: %d\n", name, e.TokenIsElevated, member, level,
           privileges > 20 ? "all" : privileges == 1 ? "one of the" : "few", error == 0);
    CloseHandle(copy);
}

static void start(HANDLE t, const wchar_t* what) {
    wchar_t self[MAX_PATH], line[400];
    GetModuleFileNameW(nullptr, self, MAX_PATH);
    swprintf(line, 400, L"\"%ls\" %ls", self, what);
    STARTUPINFOW si{};
    si.cb = sizeof si;
    PROCESS_INFORMATION pi{};
    const BOOL ok = t ? CreateProcessAsUserW(t, nullptr, line, nullptr, nullptr, TRUE, 0, nullptr, nullptr, &si, &pi)
                      : CreateProcessW(nullptr, line, nullptr, nullptr, TRUE, 0, nullptr, nullptr, &si, &pi);
    if (!ok) {
        printf("not started: %lu\n", GetLastError());
        return;
    }
    WaitForSingleObject(pi.hProcess, 20000);
}

int main(int argc, char** argv) {
    setvbuf(stdout, nullptr, _IONBF, 0);
    HANDLE t = nullptr;
    OpenProcessToken(GetCurrentProcess(), TOKEN_ALL_ACCESS, &t);
    if (argc > 1) {
        who(argv[1], t);
        if (argv[1][0] == 'c') start(nullptr, L"grandchild");
        HANDLE f = CreateFileW(L"C:\\t\\limited.tmp", GENERIC_WRITE, 0, nullptr, CREATE_ALWAYS, FILE_FLAG_DELETE_ON_CLOSE, nullptr);
        printf("%s writes a file: %d\n", argv[1], f != INVALID_HANDLE_VALUE);
        return 0;
    }
    who("this program", t);
    HANDLE lua = nullptr, bare = nullptr, safer = nullptr;
    BOOL ok = CreateRestrictedToken(t, LUA_TOKEN, 0, nullptr, 0, nullptr, 0, nullptr, &lua);
    printf("restricted: %d\n", ok);
    who("as for a user", lua);
    start(lua, L"child");
    ok = CreateRestrictedToken(t, DISABLE_MAX_PRIVILEGE, 0, nullptr, 0, nullptr, 0, nullptr, &bare);
    printf("without privileges: %d\n", ok);
    who("bare", bare);
    SAFER_LEVEL_HANDLE l = nullptr;
    ok = SaferCreateLevel(SAFER_SCOPEID_USER, SAFER_LEVELID_NORMALUSER, SAFER_LEVEL_OPEN, &l, nullptr) &&
         SaferComputeTokenFromLevel(l, nullptr, &safer, 0, nullptr);
    printf("a level for normal users: %d\n", ok);
    who("safer", safer);
}
