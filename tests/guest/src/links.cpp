// Junctions and symbolic links, and a file put in the place of another.
#include <windows.h>

#include <winioctl.h>

#include <cstdio>
#include <cstring>
#include <initializer_list>

#define ROOT L"C:\\t\\links\\"

static void put(const wchar_t *path, const char *text) {
    HANDLE h = CreateFileW(path, GENERIC_WRITE, 0, nullptr, CREATE_ALWAYS, 0, nullptr);
    DWORD n;
    WriteFile(h, text, static_cast<DWORD>(strlen(text)), &n, nullptr);
    CloseHandle(h);
}
static const char *get(const wchar_t *path) {
    static char text[64];
    HANDLE h = CreateFileW(path, GENERIC_READ, 7, nullptr, OPEN_EXISTING, 0, nullptr);
    if (h == INVALID_HANDLE_VALUE) return "nothing";
    DWORD n = 0;
    ReadFile(h, text, 63, &n, nullptr);
    text[n] = 0;
    CloseHandle(h);
    return text;
}
static HANDLE itself(const wchar_t *path, DWORD access) {
    return CreateFileW(path, access, 7, nullptr, OPEN_EXISTING, FILE_FLAG_OPEN_REPARSE_POINT | FILE_FLAG_BACKUP_SEMANTICS, nullptr);
}

struct Data {
    DWORD tag;
    WORD bytes, zero, at, size, shown_at, shown_size;
    WCHAR text[600];
};

static bool junction(const wchar_t *path, const wchar_t *target) {
    CreateDirectoryW(path, nullptr);
    HANDLE h = itself(path, GENERIC_WRITE);
    Data d{IO_REPARSE_TAG_MOUNT_POINT};
    wsprintfW(d.text, L"\\??\\%s", target);
    d.size = static_cast<WORD>(lstrlenW(d.text) * 2);
    d.shown_at = d.size + 2;
    d.bytes = d.size + 12;
    DWORD n;
    const bool ok = DeviceIoControl(h, FSCTL_SET_REPARSE_POINT, &d, d.bytes + 8, nullptr, 0, &n, nullptr);
    const DWORD why = GetLastError();
    CloseHandle(h);
    SetLastError(ok ? 0 : why);
    return ok;
}

static void show(const wchar_t *path) {
    WIN32_FIND_DATAW f{};
    HANDLE found = FindFirstFileW(path, &f);
    if (found != INVALID_HANDLE_VALUE) FindClose(found);
    printf("%ls: attributes %lx, listed as %lx %lx", path + 11, GetFileAttributesW(path), f.dwFileAttributes, f.dwReserved0);
    HANDLE h = itself(path, 0);
    Data d{};
    DWORD n;
    if (DeviceIoControl(h, FSCTL_GET_REPARSE_POINT, nullptr, 0, &d, sizeof d, &n, nullptr)) {
        const WCHAR *text = d.tag == IO_REPARSE_TAG_SYMLINK ? d.text + 2 : d.text;
        printf(", to %.*ls, relative %lu", d.size / 2, text + d.at / 2, d.tag == IO_REPARSE_TAG_SYMLINK ? *reinterpret_cast<DWORD *>(d.text) : 0);
    } else {
        printf(", no link: %lu", GetLastError());
    }
    CloseHandle(h);
    WCHAR real[300] = L"nowhere";
    h = CreateFileW(path, 0, 7, nullptr, OPEN_EXISTING, FILE_FLAG_BACKUP_SEMANTICS, nullptr);
    if (h != INVALID_HANDLE_VALUE) GetFinalPathNameByHandleW(h, real, 300, 0), CloseHandle(h);
    printf(", ends at %ls\n", real);
}

int main() {
    CreateDirectoryW(L"C:\\t\\links", nullptr);
    CreateDirectoryW(ROOT "real", nullptr);
    CreateDirectoryW(ROOT "real\\Deep", nullptr);
    put(ROOT "real\\a.txt", "in the real one");
    printf("made: %d\n", junction(ROOT "j", ROOT "real"));
    show(ROOT "j");
    printf("read through it: %s\n", get(ROOT "J\\A.TXT"));
    put(ROOT "j\\b.txt", "written through it");
    printf("written: %s\n", get(ROOT "real\\b.txt"));
    show(ROOT "j\\deep");
    bool again = junction(ROOT "real", ROOT "j");
    printf("not empty: %d %lu\n", again, GetLastError());
    BOOL moved = MoveFileW(ROOT "j", ROOT "k");
    printf("renamed: %d, %s\n", moved, get(ROOT "k\\a.txt"));
    printf("to nothing: %d\n", junction(ROOT "gone", ROOT "not there"));
    show(ROOT "gone");
    BOOL a = RemoveDirectoryW(ROOT "k"), b = RemoveDirectoryW(ROOT "gone");
    printf("removed: %d %d\n", a, b);
    printf("what it led to stays: %s\n", get(ROOT "real\\a.txt"));

    a = CreateSymbolicLinkW(ROOT "s.txt", L"real\\a.txt", 2);
    b = CreateSymbolicLinkW(ROOT "d", ROOT "real", 3);
    BOOL c = CreateSymbolicLinkW(ROOT "real\\up", L"..\\real\\Deep", 3);
    printf("symbolic: %d %d %d\n", a, b, c);
    show(ROOT "s.txt");
    show(ROOT "d");
    show(ROOT "d\\up");
    printf("through it: %s\n", get(ROOT "s.txt"));
    a = DeleteFileW(ROOT "s.txt"), b = RemoveDirectoryW(ROOT "real\\up"), c = RemoveDirectoryW(ROOT "d");
    printf("removed: %d %d %d\n", a, b, c);

    put(ROOT "new.txt", "new");
    put(ROOT "old.txt", "old");
    printf("replaced: %d,", ReplaceFileW(ROOT "old.txt", ROOT "new.txt", nullptr, 0, nullptr, nullptr));
    printf(" %s,", get(ROOT "old.txt"));
    printf(" new.txt %s\n", get(ROOT "new.txt"));
    put(ROOT "new.txt", "newer");
    printf("and kept: %d,", ReplaceFileW(ROOT "old.txt", ROOT "new.txt", ROOT "kept.txt", 0, nullptr, nullptr));
    printf(" %s,", get(ROOT "old.txt"));
    printf(" kept.txt %s\n", get(ROOT "kept.txt"));
    WIN32_FIND_STREAM_DATA stream{};
    HANDLE h = FindFirstStreamW(ROOT "old.txt", FindStreamInfoStandard, &stream, 0);
    printf("stream %ls, %lld bytes,", stream.cStreamName, stream.StreamSize.QuadPart);
    a = FindNextStreamW(h, &stream);
    printf(" another: %d %lu\n", a, GetLastError());
    FindClose(h);
    for (const wchar_t *name : {ROOT "old.txt", ROOT "kept.txt", ROOT "real\\a.txt", ROOT "real\\b.txt"}) DeleteFileW(name);
    RemoveDirectoryW(ROOT "real\\Deep");
    a = RemoveDirectoryW(ROOT "real"), b = RemoveDirectoryW(L"C:\\t\\links");
    printf("all gone: %d %d\n", a, b);
}
