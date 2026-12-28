// A drive as a whole: the list of all its files, and the journal of what changed, which programs that search by name ask for.
#include <windows.h>
#include <winioctl.h>

#include <cstdio>
#include <cstring>
#include <cwchar>

static HANDLE drive;
static char buf[1 << 16];

struct Enumeration { ULONGLONG start; LONGLONG low, high; };
struct Reading { LONGLONG start; DWORD reasons, only_closed; ULONGLONG timeout, wait_for, journal; };
struct Record {
    DWORD length;
    WORD major, minor;
    ULONGLONG file, parent;
    LONGLONG usn, time;
    DWORD reason, source, security, attributes;
    WORD bytes, at;
};

static ULONGLONG id_of(const wchar_t* path) {
    HANDLE h = CreateFileW(path, 0, 7, nullptr, OPEN_EXISTING, FILE_FLAG_BACKUP_SEMANTICS, nullptr);
    BY_HANDLE_FILE_INFORMATION i{};
    GetFileInformationByHandle(h, &i);
    CloseHandle(h);
    return ULONGLONG(i.nFileIndexHigh) << 32 | i.nFileIndexLow;
}

static bool is(const Record* r, const wchar_t* name) {
    return r->bytes == wcslen(name) * 2 && !memcmp(reinterpret_cast<const char*>(r) + r->at, name, r->bytes);
}

static void list() {
    const ULONGLONG self = id_of(L"C:\\t\\volume.exe"), dir = id_of(L"C:\\t"), root = id_of(L"C:\\");
    Enumeration e{0, 0, MAXLONGLONG};
    DWORD n = 0;
    ULONGLONG last = 0, files = 0;
    bool sorted = true, right = false, folder = false;
    while (DeviceIoControl(drive, FSCTL_ENUM_USN_DATA, &e, sizeof e, buf, sizeof buf, &n, nullptr) && n > 8) {
        memcpy(&e.start, buf, 8);
        for (DWORD at = 8; at < n;) {
            auto* r = reinterpret_cast<Record*>(buf + at);
            sorted &= r->file >= last;
            last = r->file;
            ++files;
            if (r->file == self && is(r, L"volume.exe")) right = r->parent == dir && r->major == 2 && !(r->attributes & FILE_ATTRIBUTE_DIRECTORY);
            if (r->file == dir && is(r, L"t")) folder = r->parent == root && r->attributes & FILE_ATTRIBUTE_DIRECTORY;
            at += r->length;
        }
    }
    const DWORD end = GetLastError();
    printf("all files: %s, in order: %d, this program: %d, its folder: %d, the end: %lu\n", files > 1000 ? "many" : "too few", sorted, right, folder, end);
}

static HANDLE waiting;
static DWORD WINAPI later(void*) {
    WaitForSingleObject(waiting, 10000);
    Sleep(200);
    CreateDirectoryW(L"C:\\t\\volume later", nullptr);
    return 0;
}

static void changes() {
    USN_JOURNAL_DATA j{};
    DWORD n = 0;
    BOOL ok = DeviceIoControl(drive, FSCTL_QUERY_USN_JOURNAL, nullptr, 0, &j, sizeof j, &n, nullptr);
    printf("journal: %d, has a number: %d\n", ok, j.UsnJournalID != 0);
    HANDLE f = CreateFileW(L"C:\\t\\volume one.txt", GENERIC_WRITE, 0, nullptr, CREATE_ALWAYS, 0, nullptr);
    WriteFile(f, "x", 1, &n, nullptr);
    CloseHandle(f);
    MoveFileW(L"C:\\t\\volume one.txt", L"C:\\t\\volume two.txt");
    DeleteFileW(L"C:\\t\\volume two.txt");
    Reading r{j.NextUsn, 0xFFFFFFFF, 0, 0, 0, j.UsnJournalID};
    ok = DeviceIoControl(drive, FSCTL_READ_USN_JOURNAL, &r, sizeof r, buf, sizeof buf, &n, nullptr);
    printf("read: %d\n", ok);
    for (DWORD at = 8; ok && at < n;) {
        auto* c = reinterpret_cast<Record*>(buf + at);
        if (c->bytes > 12 && !memcmp(buf + at + c->at, L"volume", 12)) printf("  %.*ls: %lx\n", c->bytes / 2, reinterpret_cast<wchar_t*>(buf + at + c->at), c->reason);
        at += c->length;
    }
    memcpy(&r.start, buf, 8);
    waiting = CreateEventW(nullptr, FALSE, FALSE, nullptr);
    HANDLE t = CreateThread(nullptr, 0, later, nullptr, 0, nullptr);
    r.wait_for = 1;
    r.reasons = USN_REASON_FILE_CREATE;
    bool seen = false;
    SetEvent(waiting);
    for (int i = 0; i < 50 && !seen; ++i) {
        ok = DeviceIoControl(drive, FSCTL_READ_USN_JOURNAL, &r, sizeof r, buf, sizeof buf, &n, nullptr);
        if (!ok) break;
        for (DWORD at = 8; at < n; at += reinterpret_cast<Record*>(buf + at)->length) seen |= is(reinterpret_cast<Record*>(buf + at), L"volume later");
        memcpy(&r.start, buf, 8);
    }
    printf("waited for the next: %d, there it is: %d\n", ok, seen);
    WaitForSingleObject(t, INFINITE);
    RemoveDirectoryW(L"C:\\t\\volume later");
    r.journal = 1;
    ok = DeviceIoControl(drive, FSCTL_READ_USN_JOURNAL, &r, sizeof r, buf, sizeof buf, &n, nullptr);
    printf("of another journal: %d error %lu\n", ok, GetLastError());
}

static void device() {
    DWORD n = 0;
    NTFS_VOLUME_DATA_BUFFER v{};
    BOOL ok = DeviceIoControl(drive, FSCTL_GET_NTFS_VOLUME_DATA, nullptr, 0, &v, sizeof v, &n, nullptr);
    printf("volume data: %d, clusters of %lu\n", ok, v.BytesPerCluster);
    DWORD number[3] = {};
    ok = DeviceIoControl(drive, IOCTL_STORAGE_GET_DEVICE_NUMBER, nullptr, 0, number, sizeof number, &n, nullptr);
    printf("device: %d, type %lu\n", ok, number[0]);
    GET_LENGTH_INFORMATION l{};
    ok = DeviceIoControl(drive, IOCTL_DISK_GET_LENGTH_INFO, nullptr, 0, &l, sizeof l, &n, nullptr);
    ULARGE_INTEGER total{};
    GetDiskFreeSpaceExW(L"C:\\", nullptr, &total, nullptr);
    printf("length: %d, that of the drive: %d\n", ok, l.Length.QuadPart == LONGLONG(total.QuadPart));
}

// The disk below, by which programs know the computer: the same serial number in both ways to ask.
static void disk() {
    HANDLE h = CreateFileW(L"\\\\.\\PhysicalDrive0", GENERIC_READ | GENERIC_WRITE, FILE_SHARE_READ | FILE_SHARE_WRITE, nullptr, OPEN_EXISTING, 0, nullptr);
    printf("disk: %d\n", h != INVALID_HANDLE_VALUE);
    STORAGE_PROPERTY_QUERY q{};
    char serial[21] = {}, other[21] = {};
    DWORD n = 0;
    if (DeviceIoControl(h, IOCTL_STORAGE_QUERY_PROPERTY, &q, sizeof q, buf, sizeof buf, &n, nullptr))
        if (auto* d = reinterpret_cast<STORAGE_DEVICE_DESCRIPTOR*>(buf); d->SerialNumberOffset) lstrcpynA(serial, buf + d->SerialNumberOffset, 21);
    GETVERSIONINPARAMS v{};
    BOOL ok = DeviceIoControl(h, SMART_GET_VERSION, nullptr, 0, &v, sizeof v, &n, nullptr);
    printf("version: %d, %d, disks %d, can %lx\n", ok, v.bVersion, v.bIDEDeviceMap, v.fCapabilities);
    SENDCMDINPARAMS in{};
    in.cBufferSize = 512;
    in.irDriveRegs.bCommandReg = ID_CMD;
    ok = DeviceIoControl(h, SMART_RCV_DRIVE_DATA, &in, sizeof in - 1, buf, sizeof(SENDCMDOUTPARAMS) - 1 + 512, &n, nullptr);
    for (int i = 0; ok && i < 20; ++i) other[i] = buf[16 + 20 + (i ^ 1)];
    for (int i = 19; i >= 0 && other[i] == ' '; --i) other[i] = 0;
    printf("identify: %d, serial numbers: %d letters, the same: %d\n", ok, lstrlenA(serial), !strcmp(serial, other));
    DWORD number[3] = {};
    ok = DeviceIoControl(h, IOCTL_STORAGE_GET_DEVICE_NUMBER, nullptr, 0, number, sizeof number, &n, nullptr);
    printf("number: %d, %lu, part %lu\n", ok, number[1], number[2]);
    CloseHandle(h);
}

int main() {
    setvbuf(stdout, nullptr, _IONBF, 0);
    drive = CreateFileW(L"\\\\.\\C:", GENERIC_READ, FILE_SHARE_READ | FILE_SHARE_WRITE, nullptr, OPEN_EXISTING, 0, nullptr);
    printf("open: %d\n", drive != INVALID_HANDLE_VALUE);
    device();
    disk();
    list();
    changes();
}
