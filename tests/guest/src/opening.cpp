// That files open: what Windows would start for a type is in the image, also where the type belongs to a program that is not.
// And the picture of the desktop: it is kept, and windows hear of a new one.
#include <windows.h>
#include <shlwapi.h>

#include <cstdio>
#include <cwchar>
#include <initializer_list>

static bool heard;

static LRESULT CALLBACK proc(HWND w, UINT msg, WPARAM wp, LPARAM lp) {
    if (msg == WM_SETTINGCHANGE && wp == SPI_SETDESKWALLPAPER) heard = true;
    return DefWindowProcW(w, msg, wp, lp);
}

// A program registers a type for this user only: Windows has it beside those of all users, and prefers it.
static void own_type() {
    const wchar_t mine[] = L"Software\\Classes\\.pntown", type[] = L"Software\\Classes\\PntOwn\\shell\\open\\command", text[] = L"PntOwn",
                  command[] = L"C:\\Windows\\System32\\notepad.exe \"%1\"";
    RegSetKeyValueW(HKEY_CURRENT_USER, mine, nullptr, REG_SZ, text, sizeof text);
    RegSetKeyValueW(HKEY_CURRENT_USER, type, nullptr, REG_SZ, command, sizeof command);
    wchar_t seen[MAX_PATH] = L"";
    DWORD n = sizeof seen;
    RegGetValueW(HKEY_CLASSES_ROOT, L".pntown", nullptr, RRF_RT_REG_SZ, nullptr, seen, &n);
    printf("this user's type: %ls, ", *seen ? seen : L"not seen");
    n = MAX_PATH;
    *seen = 0;
    AssocQueryStringW(ASSOCF_NONE, ASSOCSTR_EXECUTABLE, L".pntown", nullptr, seen, &n);
    printf("%s\n", !lstrcmpiW(PathFindFileNameW(seen), L"notepad.exe") ? "opens" : "another program opens it");
    SHDeleteKeyW(HKEY_CURRENT_USER, mine);
    SHDeleteKeyW(HKEY_CURRENT_USER, L"Software\\Classes\\PntOwn");
    HKEY gone;
    printf("deleted: %d\n", RegOpenKeyExW(HKEY_CLASSES_ROOT, L".pntown", 0, KEY_READ, &gone) == ERROR_FILE_NOT_FOUND);
}

int main() {
    for (const wchar_t* type : {L".txt", L".jpg", L".png", L".tif", L".mp4", L".mkv", L".mp3", L".wav", L".pdf", L".html", L".log", L".docx",
                                L"ms-settings", L"mailto", L"https", L"AllProtocols"}) {  // the last one is what a program that opens https gets
        wchar_t program[MAX_PATH] = L"";
        DWORD n = MAX_PATH;
        const HRESULT found = AssocQueryStringW(ASSOCF_NONE, ASSOCSTR_EXECUTABLE, type, L"open", program, &n);
        if (FAILED(found)) AssocQueryStringW(ASSOCF_NONE, ASSOCSTR_EXECUTABLE, type, nullptr, program, &(n = MAX_PATH));
        printf("%ls: %s\n", type, !*program ? "nothing opens it" : GetFileAttributesW(program) == INVALID_FILE_ATTRIBUTES ? "its program is missing" : "opens");
    }
    own_type();

    WNDCLASSW c{};
    c.lpfnWndProc = proc;
    c.lpszClassName = L"opening";
    RegisterClassW(&c);
    CreateWindowW(L"opening", L"", WS_OVERLAPPEDWINDOW, 0, 0, 100, 100, nullptr, nullptr, nullptr, nullptr);
    wchar_t before[MAX_PATH] = L"", now[MAX_PATH] = L"", mine[] = L"C:\\t\\opening.bmp";
    SystemParametersInfoW(SPI_GETDESKWALLPAPER, MAX_PATH, before, 0);
    printf("set: %d\n", SystemParametersInfoW(SPI_SETDESKWALLPAPER, 0, mine, SPIF_UPDATEINIFILE | SPIF_SENDCHANGE));
    MSG m;
    for (DWORD end = GetTickCount() + 2000; !heard && GetTickCount() < end; Sleep(10))
        while (PeekMessageW(&m, nullptr, 0, 0, PM_REMOVE)) DispatchMessageW(&m);
    SystemParametersInfoW(SPI_GETDESKWALLPAPER, MAX_PATH, now, 0);
    printf("kept: %d, heard: %d\n", !wcscmp(now, mine), heard);
    SystemParametersInfoW(SPI_SETDESKWALLPAPER, 0, before, SPIF_UPDATEINIFILE);
    SystemParametersInfoW(SPI_GETDESKWALLPAPER, MAX_PATH, now, 0);
    printf("put back: %d\n", !wcscmp(now, before));
    return 0;
}
