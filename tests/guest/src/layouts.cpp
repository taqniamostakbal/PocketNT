// The keyboard's layout of the language: names, characters with Shift, Caps Lock and AltGr, accents, and where characters are.
#include <windows.h>
#include <cstdio>
#include <initializer_list>

static void say(const wchar_t *s, int n) {
    for (int i = 0; i < n; i++) printf(s[i] > 32 && s[i] < 127 ? "%c" : "<%04x>", s[i]);
}

static void type(UINT vk, bool shift = false, bool altgr = false, bool caps = false, bool ctrl = false) {
    BYTE k[256] = {};
    if (shift) k[VK_SHIFT] = 0x80;
    if (altgr || ctrl) k[VK_CONTROL] = 0x80;
    if (altgr) k[VK_MENU] = 0x80;
    if (caps) k[VK_CAPITAL] = 1;
    WCHAR b[8] = {};
    int n = ToUnicode(vk, MapVirtualKeyW(vk, MAPVK_VK_TO_VSC), k, b, 8, 0);
    if (n < 0) printf("accent "), n = 1;
    say(b, n);
    printf(" ");
}

int main() {
    WCHAR name[KL_NAMELENGTH] = {};
    GetKeyboardLayoutNameW(name);
    printf("%ls %08x\n", name, (unsigned)(UINT_PTR)GetKeyboardLayout(0));
    printf("the row: ");
    for (UINT scan = 0x10; scan < 0x1C; scan++) type(MapVirtualKeyW(scan, MAPVK_VSC_TO_VK));
    printf("\ndigits: ");
    for (UINT vk = '0'; vk <= '9'; vk++) type(vk), type(vk, true);
    printf("\naltgr: ");
    for (UINT vk : {(UINT)'2', (UINT)'7', (UINT)'E', (UINT)'Q', (UINT)'L'}) type(vk, false, true);
    printf("\ncaps: ");
    for (UINT vk : {(UINT)'2', (UINT)'A', (UINT)'E', (UINT)VK_OEM_1}) type(vk, false, false, true), type(vk, true, false, true);
    printf("\nctrl: ");
    for (UINT vk : {'C', 'Z'}) type(vk, false, false, false, true);
    printf("\naccents: ");
    for (UINT vk = VK_OEM_1; vk <= VK_OEM_102; vk++) {
        BYTE k[256] = {};
        WCHAR b[8] = {};
        if (ToUnicode(vk, 0, k, b, 8, 0) >= 0) continue;
        printf("%02x: ", vk);
        type('E');
        ToUnicode(vk, 0, k, b, 8, 0), type('X');
        ToUnicode(vk, 0, k, b, 8, 0), type(VK_SPACE);
    }
    printf("\nwhere: ");
    for (WCHAR c : {L'a', L'Z', L'@', L'!', L'[', L'\\', L'\r', L' ', L'\x3', L'\xe9', L'\x444'}) printf("%04x ", (USHORT)VkKeyScanW(c));
    printf("\nplain: ");
    for (UINT vk : {(UINT)'A', (UINT)'2', (UINT)VK_OEM_1, (UINT)VK_OEM_5, (UINT)VK_DECIMAL, (UINT)VK_F1}) printf("%08x ", MapVirtualKeyW(vk, MAPVK_VK_TO_CHAR));
    printf("\n");
}
