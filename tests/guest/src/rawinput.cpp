// Raw input: registering, the devices, and what the mouse and the keyboard did.
#include <windows.h>

#include <cstdio>

static int g_legacy;

static LRESULT CALLBACK proc(HWND w, UINT m, WPARAM wp, LPARAM lp) {
    if (m == WM_KEYDOWN || m == WM_LBUTTONDOWN || m == WM_MOUSEWHEEL) ++g_legacy;
    if (m == WM_INPUT) {
        RAWINPUT r;
        UINT size = 0, none = GetRawInputData(reinterpret_cast<HRAWINPUT>(lp), RID_INPUT, nullptr, &size, sizeof(RAWINPUTHEADER));
        UINT n = GetRawInputData(reinterpret_cast<HRAWINPUT>(lp), RID_INPUT, &r, &size, sizeof(RAWINPUTHEADER));
        const bool right = !none && n == size && size == r.header.dwSize;
        if (r.header.dwType == RIM_TYPEMOUSE)
            printf("mouse %d: by %ld,%ld buttons %x data %d\n", right, r.data.mouse.lLastX, r.data.mouse.lLastY, r.data.mouse.usButtonFlags,
                   static_cast<SHORT>(r.data.mouse.usButtonData));
        else
            printf("key %d: scan %x flags %x vk %x message %x\n", right, r.data.keyboard.MakeCode, r.data.keyboard.Flags, r.data.keyboard.VKey, r.data.keyboard.Message);
    }
    return DefWindowProcW(w, m, wp, lp);
}

static void pump() {
    for (int i = 0; i < 20; ++i) {
        MSG m;
        while (PeekMessageW(&m, nullptr, 0, 0, PM_REMOVE)) DispatchMessageW(&m);
        Sleep(5);
    }
}

static void mouse(DWORD flags, LONG x, LONG y, DWORD data) {
    INPUT i{};
    i.type = INPUT_MOUSE;
    i.mi.dwFlags = flags, i.mi.dx = x, i.mi.dy = y, i.mi.mouseData = data;
    SendInput(1, &i, sizeof i);
    pump();
}

static void key(WORD vk, DWORD flags) {
    INPUT i{};
    i.type = INPUT_KEYBOARD;
    i.ki.wVk = vk, i.ki.dwFlags = flags;
    SendInput(1, &i, sizeof i);
    pump();
}

int main() {
    WNDCLASSW wc{};
    wc.lpfnWndProc = proc;
    wc.lpszClassName = L"raw";
    RegisterClassW(&wc);
    HWND w = CreateWindowW(L"raw", L"raw", WS_OVERLAPPEDWINDOW | WS_VISIBLE, 0, 0, 400, 300, nullptr, nullptr, nullptr, nullptr);
    SetForegroundWindow(w);
    pump();
    UINT n = 0;
    GetRawInputDeviceList(nullptr, &n, sizeof(RAWINPUTDEVICELIST));
    RAWINPUTDEVICELIST all[8];
    UINT got = GetRawInputDeviceList(all, &n, sizeof(RAWINPUTDEVICELIST));
    printf("%u devices\n", got);
    for (UINT i = 0; i < got; ++i) {
        RID_DEVICE_INFO info{};
        info.cbSize = sizeof info;
        UINT size = sizeof info, name = 0;
        UINT r = GetRawInputDeviceInfoW(all[i].hDevice, RIDI_DEVICEINFO, &info, &size);
        GetRawInputDeviceInfoW(all[i].hDevice, RIDI_DEVICENAME, nullptr, &name);
        printf("type %lu, info %d, a name %d\n", info.dwType, r == sizeof info, name > 10);
    }
    RAWINPUTDEVICE d[2] = {{1, 2, 0, nullptr}, {1, 6, 0, w}};
    printf("registered %d\n", RegisterRawInputDevices(d, 2, sizeof d[0]));
    SetCursorPos(100, 100);
    mouse(MOUSEEVENTF_MOVE, 30, -20, 0);
    mouse(MOUSEEVENTF_MOVE, -500, 0, 0);  // further than the edge
    SetCursorPos(100, 100);
    mouse(MOUSEEVENTF_LEFTDOWN, 0, 0, 0);
    mouse(MOUSEEVENTF_LEFTUP, 0, 0, 0);
    mouse(MOUSEEVENTF_WHEEL, 0, 0, static_cast<DWORD>(-120));
    key('A', 0);
    key('A', KEYEVENTF_KEYUP);
    key(VK_RIGHT, 0);
    key(VK_RIGHT, KEYEVENTF_KEYUP);
    printf("other messages: %d\n", g_legacy);
    g_legacy = 0;
    d[0].dwFlags = d[1].dwFlags = RIDEV_NOLEGACY;
    RegisterRawInputDevices(d, 2, sizeof d[0]);
    key('B', 0);
    key('B', KEYEVENTF_KEYUP);
    printf("other messages: %d\n", g_legacy);
    d[0].dwFlags = d[1].dwFlags = RIDEV_REMOVE;
    d[0].hwndTarget = d[1].hwndTarget = nullptr;
    RegisterRawInputDevices(d, 2, sizeof d[0]);
    key('C', 0);
    key('C', KEYEVENTF_KEYUP);
    printf("other messages: %d\n", g_legacy);
}
