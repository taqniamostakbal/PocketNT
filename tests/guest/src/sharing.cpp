// Who may open, delete and replace a file that is open already, in this process or in another.
#include <windows.h>

#include <cstdio>
#include <initializer_list>

static const wchar_t kFile[] = L"c:\\t\\sharing.txt", kOther[] = L"c:\\t\\sharing2.txt";
static const DWORD R = GENERIC_READ, W = GENERIC_WRITE, SR = FILE_SHARE_READ, SW = FILE_SHARE_WRITE, SD = FILE_SHARE_DELETE;

static HANDLE open(DWORD access, DWORD share, const wchar_t *name = kFile, DWORD how = OPEN_EXISTING) {
    return CreateFileW(name, access, share, nullptr, how, 0, nullptr);
}
static void make(const wchar_t *name) {
    DWORD n;
    HANDLE h = open(W, 0, name, CREATE_ALWAYS);
    WriteFile(h, "0123456789", 10, &n, nullptr);
    CloseHandle(h);
}
static void second(const char *what, DWORD a1, DWORD s1, DWORD a2, DWORD s2) {
    HANDLE a = open(a1, s1), b = open(a2, s2);
    DWORD e = b == INVALID_HANDLE_VALUE ? GetLastError() : 0;
    printf("%s: %lu\n", what, e);
    if (b != INVALID_HANDLE_VALUE) CloseHandle(b);
    CloseHandle(a);
}
static void removal(const char *what) {
    BOOL ok = DeleteFileW(kFile);
    DWORD e = ok ? 0 : GetLastError();
    printf("delete %s: %lu, %s\n", what, e, GetFileAttributesW(kFile) == INVALID_FILE_ATTRIBUTES ? "gone" : "there");
}
static DWORD in_child() {
    wchar_t self[MAX_PATH], line[MAX_PATH + 8];
    GetModuleFileNameW(nullptr, self, MAX_PATH);
    swprintf(line, MAX_PATH + 8, L"\"%ls\" x", self);
    STARTUPINFOW si{sizeof si};
    PROCESS_INFORMATION pi{};
    CreateProcessW(nullptr, line, nullptr, nullptr, FALSE, 0, nullptr, nullptr, &si, &pi);
    WaitForSingleObject(pi.hProcess, INFINITE);
    DWORD code = 0;
    GetExitCodeProcess(pi.hProcess, &code);
    CloseHandle(pi.hThread);
    CloseHandle(pi.hProcess);
    return code;
}

int main(int argc, char **) {
    if (argc > 1) return open(R, SR | SW | SD) == INVALID_HANDLE_VALUE ? static_cast<int>(GetLastError()) : 0;
    setvbuf(stdout, nullptr, _IONBF, 0);
    make(kFile);
    for (const wchar_t *path : {L"c:\\t\\SHARING.TXT", L"c:\\T\\Sharing.txt", L"c:\\t\\sharing.txt.missing", L"c:\\t\\sharing.missing\\file"}) {
        WIN32_FILE_ATTRIBUTE_DATA data{};
        if (GetFileAttributesExW(path, GetFileExInfoStandard, &data))
            printf("size: %lu\n", data.nFileSizeLow);
        else
            printf("lookup error: %lu\n", GetLastError());
    }
    second("read, both share reading", R, SR, R, SR);
    second("read, the first shares nothing", R, 0, R, SR | SW | SD);
    second("read, the second shares nothing", R, SR, R, 0);
    second("write to one that shares reading", R, SR, W, SR | SW);
    second("read one that is written to, without sharing that", W, SR, R, SR);
    second("read one that is written to", W, SR, R, SR | SW);
    second("attributes of one that shares nothing", R, 0, FILE_READ_ATTRIBUTES, 0);
    second("delete access without sharing it", R, SR | SW, DELETE, SR | SW | SD);

    HANDLE h = open(R, 0);
    printf("in another process: %lu\n", in_child());
    CloseHandle(h);
    printf("in another process, closed: %lu\n", in_child());

    h = open(R, 0);
    HANDLE copy;
    DuplicateHandle(GetCurrentProcess(), h, GetCurrentProcess(), &copy, 0, FALSE, DUPLICATE_SAME_ACCESS);
    CloseHandle(h);
    printf("a duplicate is left: %lu\n", in_child());
    CloseHandle(copy);

    h = open(R, SR);
    OVERLAPPED all{};
    printf("lock all of it: %d\n", LockFileEx(h, LOCKFILE_FAIL_IMMEDIATELY | LOCKFILE_EXCLUSIVE_LOCK, 0, MAXDWORD, MAXDWORD, &all));
    second("read next to the lock", R, SR, R, SR);
    removal("while it is open");
    CloseHandle(h);

    h = open(R, SR | SW | SD);
    HANDLE map = CreateFileMappingW(h, nullptr, PAGE_READONLY, 0, 0, nullptr);
    CloseHandle(h);
    void *view = MapViewOfFile(map, FILE_MAP_READ, 0, 0, 0);
    CloseHandle(map);
    removal("while it is mapped");
    make(kOther);
    BOOL ok = MoveFileExW(kOther, kFile, MOVEFILE_REPLACE_EXISTING);
    printf("replace while it is mapped: %lu\n", ok ? 0 : GetLastError());
    UnmapViewOfFile(view);
    ok = MoveFileExW(kOther, kFile, MOVEFILE_REPLACE_EXISTING);
    printf("replace: %lu\n", ok ? 0 : GetLastError());

    wchar_t self[MAX_PATH];
    GetModuleFileNameW(nullptr, self, MAX_PATH);
    h = open(W, SR | SW | SD, self);
    printf("write to a running program: %lu\n", h == INVALID_HANDLE_VALUE ? GetLastError() : 0);
    printf("delete a running program: %lu\n", DeleteFileW(self) ? 0 : GetLastError());

    h = open(W, SR | SW);
    WriteFile(h, "abc", 3, reinterpret_cast<DWORD *>(&all.Internal), nullptr);
    CloseHandle(h);
    h = open(R | W, SR | SW);
    map = CreateFileMappingW(h, nullptr, PAGE_READWRITE, 0, 0, nullptr);
    char *p = static_cast<char *>(MapViewOfFile(map, FILE_MAP_WRITE, 0, 0, 0));
    p[9] = '!';
    printf("flush a view: %d", FlushViewOfFile(p, 0));
    printf(", private memory: %d\n", FlushViewOfFile(&all, 0));

    char text[11] = {};
    DWORD n;
    ReadFile(h, text, 10, &n, nullptr);
    printf("the file has '%s'\n", text);

    // What is written to a page that has become one to copy stays in this view.
    char *q = static_cast<char *>(MapViewOfFile(map, FILE_MAP_READ, 0, 0, 0));
    DWORD was = 0;
    const BOOL copies = VirtualProtect(q, 1, PAGE_WRITECOPY, &was);
    q[0] = 'X';
    printf("a page to copy: %d, was %lx, this view has '%c', the other '%c'", copies, was, q[0], p[0]);
    UnmapViewOfFile(q);
    text[0] = 0;
    SetFilePointer(h, 0, nullptr, FILE_BEGIN);
    ReadFile(h, text, 1, &n, nullptr);
    printf(", the file '%c'\n", text[0]);
    UnmapViewOfFile(p);
    CloseHandle(map);
    CloseHandle(h);
    removal("at last");

    // Code written into another process: its addresses are not ours.
    wchar_t line[] = L"cmd.exe /c exit";
    STARTUPINFOW si{sizeof si};
    PROCESS_INFORMATION pi{};
    CreateProcessW(nullptr, line, nullptr, nullptr, FALSE, CREATE_SUSPENDED, nullptr, nullptr, &si, &pi);
    void *gone = VirtualAlloc(nullptr, 0x10000, MEM_RESERVE | MEM_COMMIT, PAGE_READWRITE);
    VirtualFree(gone, 0, MEM_RELEASE);
    printf("flush code in a child: %d\n", FlushInstructionCache(pi.hProcess, gone, 64));
    ResumeThread(pi.hThread);
    WaitForSingleObject(pi.hProcess, INFINITE);
}
