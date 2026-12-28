// The disk below the drives, whose serial number programs ask for to tell one computer from another.
#include <windows.h>
#include <winioctl.h>

#include <cctype>
#include <cstdio>
#include <cstring>

static void ask(const wchar_t* name, DWORD access, char (&serial)[64]) {
    HANDLE h = CreateFileW(name, access, FILE_SHARE_READ | FILE_SHARE_WRITE, nullptr, OPEN_EXISTING, 0, nullptr);
    printf("%ls: open %d, a disk: %d\n", name, h != INVALID_HANDLE_VALUE, GetFileType(h) == FILE_TYPE_DISK);
    DWORD n = 0;
    STORAGE_PROPERTY_QUERY q{StorageDeviceProperty, PropertyStandardQuery, {}};
    STORAGE_DESCRIPTOR_HEADER head{};
    BOOL ok = DeviceIoControl(h, IOCTL_STORAGE_QUERY_PROPERTY, &q, sizeof q, &head, sizeof head, &n, nullptr);
    alignas(8) char buf[1024] = {};
    ok = ok && head.Size <= sizeof buf && DeviceIoControl(h, IOCTL_STORAGE_QUERY_PROPERTY, &q, sizeof q, buf, head.Size, &n, nullptr);
    auto* d = reinterpret_cast<STORAGE_DEVICE_DESCRIPTOR*>(buf);
    if (ok && d->SerialNumberOffset) strcpy_s(serial, buf + d->SerialNumberOffset);
    bool plain = strlen(serial) == 16;
    for (char* c = serial; *c; ++c) plain &= isalnum(static_cast<unsigned char>(*c)) != 0;
    printf("  described: %d, whole: %d, a serial number: %d\n", ok, n == head.Size, plain);
    DISK_GEOMETRY_EX g{};
    ok = DeviceIoControl(h, IOCTL_DISK_GET_DRIVE_GEOMETRY_EX, nullptr, 0, &g, sizeof g, &n, nullptr);
    GET_LENGTH_INFORMATION l{};
    DeviceIoControl(h, IOCTL_DISK_GET_LENGTH_INFO, nullptr, 0, &l, sizeof l, &n, nullptr);
    printf("  geometry: %d, sectors of %lu, as long as it says: %d\n", ok, g.Geometry.BytesPerSector, l.Length.QuadPart > 0 && g.DiskSize.QuadPart == l.Length.QuadPart);
    STORAGE_DEVICE_NUMBER number{};
    ok = DeviceIoControl(h, IOCTL_STORAGE_GET_DEVICE_NUMBER, nullptr, 0, &number, sizeof number, &n, nullptr);
    printf("  number: %d, disk %lu, a part of it: %d\n", ok, number.DeviceNumber, number.PartitionNumber != 0);
    CloseHandle(h);
}

int main() {
    setvbuf(stdout, nullptr, _IONBF, 0);
    char disk[64] = {}, again[64] = {}, drive[64] = {};
    ask(L"\\\\.\\PhysicalDrive0", 0, disk);
    ask(L"\\\\.\\PHYSICALDRIVE0", GENERIC_READ | GENERIC_WRITE, again);
    ask(L"\\\\.\\C:", 0, drive);
    printf("the same number: %d\n", !strcmp(disk, again) && !strcmp(disk, drive));
    HANDLE h = CreateFileW(L"\\\\.\\PhysicalDrive1", 0, 3, nullptr, OPEN_EXISTING, 0, nullptr);
    printf("another disk: %d, error %lu\n", h != INVALID_HANDLE_VALUE, GetLastError());
}
