// Files opened only for what is in them, as installers do for icons: also those for another processor, and several times at
// once. The handle has to be one that this program can use, so for a 32-bit program an address that fits in 32 bits.
#include <windows.h>

#include <cstdio>
#include <cwchar>
#include <initializer_list>

int main() {
    for (const wchar_t* file : {L"C:\\Windows\\System32\\notepad.exe", L"C:\\Windows\\SysWOW64\\cmd.exe"}) {
        for (DWORD how : {LOAD_LIBRARY_AS_DATAFILE, LOAD_LIBRARY_AS_IMAGE_RESOURCE, LOAD_LIBRARY_AS_DATAFILE | LOAD_LIBRARY_AS_IMAGE_RESOURCE}) {
            HMODULE m[3];
            int good = 0, freed = 0;
            for (HMODULE& h : m) {
                h = LoadLibraryExW(file, nullptr, how);
                // The lowest bits say how it was opened.
                const char* at = reinterpret_cast<const char*>(reinterpret_cast<ULONG_PTR>(h) & ~ULONG_PTR{0xFFFF});
                good += h && at[0] == 'M' && at[1] == 'Z' && FindResourceW(h, MAKEINTRESOURCEW(1), reinterpret_cast<LPCWSTR>(RT_VERSION));
            }
            for (HMODULE h : m) freed += h && FreeLibrary(h);
            printf("%ls, 0x%lx: %d opened, %d closed\n", wcsrchr(file, L'\\') + 1, how, good, freed);
        }
    }
}
