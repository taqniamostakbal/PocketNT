// A disc image: makes a small one, mounts it, and uses it as a program would.
#include <windows.h>

#include <cstdio>
#include <cstring>
#include <string>
#include <vector>

using Bytes = std::vector<unsigned char>;
constexpr unsigned kSector = 2048;
constexpr wchar_t kImage[] = L"C:\\t\\disc test.iso";

static Bytes iso;

static void put(size_t at, const void *data, size_t n) {
    if (iso.size() < at + n) iso.resize((at + n + kSector - 1) / kSector * kSector);
    memcpy(&iso[at], data, n);
}
static void both(size_t at, unsigned v) {  // low byte first, then high byte first
    unsigned char b[8] = {(unsigned char)v, (unsigned char)(v >> 8), (unsigned char)(v >> 16), (unsigned char)(v >> 24),
                          (unsigned char)(v >> 24), (unsigned char)(v >> 16), (unsigned char)(v >> 8), (unsigned char)v};
    put(at, b, 8);
}
static Bytes name16(const wchar_t *s) {
    Bytes out;
    for (; *s; ++s) out.push_back(*s >> 8), out.push_back(*s & 255);
    return out;
}
static size_t record(size_t at, unsigned sector, unsigned size, int flags, const Bytes &name) {
    const size_t len = (33 + name.size() + 1) & ~size_t{1};
    unsigned char head[33] = {(unsigned char)len};
    head[25] = (unsigned char)flags;
    head[28] = head[31] = 1;
    head[32] = (unsigned char)name.size();
    put(at, head, 33);
    both(at + 2, sector);
    both(at + 10, size);
    put(at + 33, name.data(), name.size());
    return at + len;
}
static void volume(unsigned sector, int type, const char *escape, const Bytes &label, unsigned root, unsigned all) {
    const size_t at = sector * kSector;
    unsigned char head[8] = {(unsigned char)type, 'C', 'D', '0', '0', '1', 1};
    put(at, head, 8);
    put(at + 40, label.data(), label.size());
    both(at + 80, all);
    put(at + 88, escape, strlen(escape));
    unsigned char block[4] = {0, 8, 8, 0};
    put(at + 128, block, 4);
    record(at + 156, root, kSector, 2, Bytes{0});
}
static size_t dots(unsigned sector, unsigned parent) {
    return record(record(sector * kSector, sector, kSector, 2, Bytes{0}), parent, kSector, 2, Bytes{1});
}

static bool to_kernel(const std::wstring &text) {
    HANDLE h = CreateFileW(L"\\\\.\\PntAndroid", GENERIC_READ | GENERIC_WRITE, 3, nullptr, OPEN_EXISTING, 0, nullptr);
    DWORD got;
    const BOOL ok = DeviceIoControl(h, 0x222000, (void *)text.data(), (DWORD)text.size() * 2, nullptr, 0, &got, nullptr);
    const DWORD e = GetLastError();
    CloseHandle(h);
    SetLastError(e);
    return ok;
}
static std::wstring drive() {
    for (wchar_t c = L'D'; c < L'Z'; ++c) {
        std::wstring d = std::wstring(1, c) + L":\\";
        if ((GetLogicalDrives() >> (c - L'A') & 1) && GetDriveTypeW(d.c_str()) == DRIVE_CDROM) return d;
    }
    return L"";
}
static void list(const std::wstring &dir) {
    WIN32_FIND_DATAW f;
    HANDLE h = FindFirstFileW((dir + L"*").c_str(), &f);
    if (h == INVALID_HANDLE_VALUE) return void(printf("no list: %lu\n", GetLastError()));
    do {
        if (f.cFileName[0] == L'.') continue;
        const bool is_dir = f.dwFileAttributes & FILE_ATTRIBUTE_DIRECTORY;
        if (!wcscmp(f.cFileName, L"a program.exe")) printf("  a program.exe\n");
        else printf("  %ls %lu%s\n", f.cFileName, f.nFileSizeLow, is_dir ? " directory" : "");
    } while (FindNextFileW(h, &f));
    FindClose(h);
}

int main(int argc, char **argv) {
    setvbuf(stdout, nullptr, _IONBF, 0);
    if (argc > 1) return printf("started from the disc: %s\n", argv[1]), 7;
    wchar_t me[MAX_PATH];
    GetModuleFileNameW(nullptr, me, MAX_PATH);
    HANDLE h = CreateFileW(me, GENERIC_READ, 1, nullptr, OPEN_EXISTING, 0, nullptr);
    Bytes program(GetFileSize(h, nullptr));
    DWORD n = 0;
    ReadFile(h, program.data(), (DWORD)program.size(), &n, nullptr);
    CloseHandle(h);

    const char text[] = "hello from a disc\r\n";
    const unsigned program_at = 26, size = (unsigned)program.size();
    const unsigned all = program_at + (size + kSector - 1) / kSector;
    iso.assign(size_t(all) * kSector, 0);
    volume(16, 1, "", Bytes{'T', 'E', 'S', 'T'}, 19, all);
    volume(17, 2, "%/E", name16(L"Test disc"), 20, all);
    unsigned char end[7] = {255, 'C', 'D', '0', '0', '1', 1};
    put(18 * kSector, end, 7);
    record(dots(19, 19), 22, sizeof text - 1, 0, Bytes{'H', 'E', 'L', 'L', 'O', '.', 'T', 'X', 'T', ';', '1'});
    size_t at = record(dots(20, 20), program_at, size, 0, name16(L"a program.exe;1"));
    at = record(at, 22, sizeof text - 1, 0, name16(L"hello there.txt;1"));
    at = record(at, 23, kSector, 0x80, name16(L"two parts.bin;1"));  // goes on in the next record
    at = record(at, 25, 5, 0, name16(L"two parts.bin;1"));
    record(at, 21, kSector, 2, name16(L"A folder"));
    record(dots(21, 20), 22, 5, 0, name16(L"inside.txt;1"));
    put(22 * kSector, text, sizeof text - 1);
    Bytes part(kSector, 'a');
    put(23 * kSector, part.data(), kSector);
    put(25 * kSector, "bbbbb", 5);
    put(size_t(program_at) * kSector, program.data(), size);
    h = CreateFileW(kImage, GENERIC_WRITE, 0, nullptr, CREATE_ALWAYS, 0, nullptr);
    WriteFile(h, iso.data(), (DWORD)iso.size(), &n, nullptr);
    CloseHandle(h);

    to_kernel(L"eject\t");
    printf("before: '%ls'\n", drive().c_str());
    printf("not an image: %d", to_kernel(std::wstring(L"mount\t") + me));
    printf(", error %lu\n", GetLastError());
    printf("mounted: %d\n", to_kernel(std::wstring(L"mount\t") + kImage));
    const std::wstring d = drive();
    if (d.empty()) return printf("no drive\n"), 1;
    wchar_t label[64] = L"", system[64] = L"";
    DWORD serial, longest, flags = 0;
    GetVolumeInformationW(d.c_str(), label, 64, &serial, &longest, &flags, system, 64);
    printf("'%ls' %ls, read-only %d\n", label, system, (flags & FILE_READ_ONLY_VOLUME) != 0);
    ULARGE_INTEGER unused, total, left;
    GetDiskFreeSpaceExW(d.c_str(), &unused, &total, &left);
    printf("size as the image's %d, free %llu\n", total.QuadPart == iso.size(), left.QuadPart);
    list(d);
    list(d + L"A folder\\");

    char buf[4096] = "";
    h = CreateFileW((d + L"HELLO THERE.TXT").c_str(), GENERIC_READ, 1, nullptr, OPEN_EXISTING, 0, nullptr);
    ReadFile(h, buf, 5, &n, nullptr);
    printf("read '%.5s'", buf);
    ReadFile(h, buf, sizeof buf, &n, nullptr);
    printf(", then %lu", n);
    ReadFile(h, buf, sizeof buf, &n, nullptr);
    printf(", then %lu\n", n);
    CloseHandle(h);
    h = CreateFileW((d + L"two parts.bin").c_str(), GENERIC_READ, 1, nullptr, OPEN_EXISTING, 0, nullptr);
    SetFilePointer(h, kSector - 2, nullptr, FILE_BEGIN);
    ReadFile(h, buf, sizeof buf, &n, nullptr);
    printf("across two parts: '%.*s'\n", (int)n, buf);
    HANDLE m = CreateFileMappingW(h, nullptr, PAGE_READONLY, 0, 0, nullptr);
    const char *view = (const char *)MapViewOfFile(m, FILE_MAP_READ, 0, 0, 0);
    printf("mapped: %c%c\n", view ? view[kSector - 1] : '?', view ? view[kSector] : '?');
    if (view) UnmapViewOfFile(view);
    CloseHandle(m);
    CloseHandle(h);

    h = CreateFileW((d + L"new.txt").c_str(), GENERIC_WRITE, 0, nullptr, CREATE_NEW, 0, nullptr);
    printf("a new file: %d, error %lu\n", h != INVALID_HANDLE_VALUE, GetLastError());
    printf("delete: %d", DeleteFileW((d + L"hello there.txt").c_str()));
    printf(", error %lu\n", GetLastError());
    printf("copy: %d", CopyFileW((d + L"hello there.txt").c_str(), L"C:\\t\\disc copy.txt", FALSE));
    h = CreateFileW(L"C:\\t\\disc copy.txt", GENERIC_READ, 1, nullptr, OPEN_EXISTING, 0, nullptr);
    ReadFile(h, buf, sizeof buf, &n, nullptr);
    CloseHandle(h);
    printf(", the same %d\n", n == sizeof text - 1 && !memcmp(buf, text, n));

    STARTUPINFOW si{};
    si.cb = sizeof si;
    PROCESS_INFORMATION pi{};
    std::wstring line = L"\"" + d + L"a program.exe\" argument";
    DWORD code = 0;
    if (CreateProcessW(nullptr, line.data(), nullptr, nullptr, TRUE, 0, nullptr, nullptr, &si, &pi)) {
        WaitForSingleObject(pi.hProcess, 30000);
        GetExitCodeProcess(pi.hProcess, &code);
    } else {
        printf("not started: %lu\n", GetLastError());
    }
    printf("it ended with %lu\n", code);

    // As Explorer's Eject does.
    h = CreateFileW((L"\\\\.\\" + d.substr(0, 2)).c_str(), GENERIC_READ, 3, nullptr, OPEN_EXISTING, 0, nullptr);
    printf("ejected: %d", DeviceIoControl(h, 0x2D4808, nullptr, 0, nullptr, 0, &n, nullptr));
    CloseHandle(h);
    printf(", '%ls'\n", drive().c_str());
    DeleteFileW(kImage);
    DeleteFileW(L"C:\\t\\disc copy.txt");
    return 0;
}
