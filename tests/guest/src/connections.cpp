// Who is connected to whom, and which devices there are: what programs ask before they trust a connection or look for hardware.
#include <winsock2.h>
#include <ws2tcpip.h>
#include <mswsock.h>
#include <iphlpapi.h>
#include <windows.h>
#include <setupapi.h>
#include <cfgmgr32.h>
#include <stdio.h>
#include <stdlib.h>

static u_short port_of(const void* a) { return ntohs(static_cast<const sockaddr_in*>(a)->sin_port); }
static u_long host_of(const void* a) { return ntohl(static_cast<const sockaddr_in*>(a)->sin_addr.s_addr); }

static sockaddr_in name(SOCKET s) {
    sockaddr_in a = {};
    int n = sizeof a;
    getsockname(s, (sockaddr*)&a, &n);
    return a;
}

static void table(const char* what, TCP_TABLE_CLASS which, u_short port) {
    DWORD size = 1 << 20;
    auto* t = static_cast<MIB_TCPTABLE_OWNER_PID*>(calloc(1, size));
    DWORD r = GetExtendedTcpTable(t, &size, FALSE, AF_INET, which, 0);
    int listening = 0, connected = 0, others = 0;
    for (DWORD i = 0; !r && i < t->dwNumEntries; ++i) {
        auto& e = t->table[i];
        if (ntohs((u_short)e.dwLocalPort) != port && ntohs((u_short)e.dwRemotePort) != port) continue;
        if (e.dwOwningPid != GetCurrentProcessId()) ++others;
        else if (e.dwState == MIB_TCP_STATE_LISTEN) ++listening;
        else if (e.dwState == MIB_TCP_STATE_ESTAB) ++connected;
    }
    printf("%s: %lu, listening %d, connected %d, of others %d\n", what, r, listening, connected, others);
    free(t);
}

int main() {
    setvbuf(stdout, nullptr, _IONBF, 0);
    WSADATA w;
    WSAStartup(0x202, &w);
    SOCKET l = socket(AF_INET, SOCK_STREAM, 0), s = socket(AF_INET, SOCK_STREAM, 0), c = socket(AF_INET, SOCK_STREAM, 0);
    sockaddr_in a = {};
    a.sin_family = AF_INET;
    a.sin_addr.s_addr = htonl(INADDR_LOOPBACK);
    bind(l, (sockaddr*)&a, sizeof a);
    listen(l, 2);
    a = name(l);

    // AcceptEx puts both addresses behind the data, and GetAcceptExSockaddrs finds them there.
    char room[2 * 64];
    DWORD got = 0;
    OVERLAPPED o = {};
    o.hEvent = CreateEventW(nullptr, TRUE, FALSE, nullptr);
    BOOL at_once = AcceptEx(l, s, room, 0, 64, 64, &got, &o);
    printf("AcceptEx waits: %d\n", !at_once && WSAGetLastError() == ERROR_IO_PENDING);
    connect(c, (sockaddr*)&a, sizeof a);
    BOOL ok = GetOverlappedResult((HANDLE)l, &o, &got, TRUE);
    LPFN_GETACCEPTEXSOCKADDRS find = nullptr;
    GUID id = WSAID_GETACCEPTEXSOCKADDRS;
    DWORD n = 0;
    WSAIoctl(l, SIO_GET_EXTENSION_FUNCTION_POINTER, &id, sizeof id, &find, sizeof find, &n, nullptr, nullptr);
    sockaddr *here = nullptr, *there = nullptr;
    int hn = 0, tn = 0;
    find(room, 0, 64, 64, &here, &hn, &there, &tn);
    const sockaddr_in me = name(c);
    printf("accepted: %d, here %d %d, there %d %d\n", ok, hn, host_of(here) == INADDR_LOOPBACK && port_of(here) == port_of(&a), tn,
           host_of(there) == INADDR_LOOPBACK && port_of(there) == port_of(&me));

    table("all of TCP", TCP_TABLE_OWNER_PID_ALL, port_of(&a));
    table("connections", TCP_TABLE_OWNER_PID_CONNECTIONS, port_of(&a));
    table("listeners", TCP_TABLE_OWNER_PID_LISTENER, port_of(&a));
    closesocket(c), closesocket(s), closesocket(l);
    table("after the end", TCP_TABLE_OWNER_PID_ALL, port_of(&a));

    HANDLE h = nullptr;
    ResetEvent(o.hEvent);
    DWORD r = NotifyAddrChange(&h, &o);
    printf("told of new addresses: %lu, by now %lu\n", r, WaitForSingleObject(o.hEvent, 200));
    BOOL ended = CancelIPChangeNotify(&o);
    printf("no longer: %d, %lu\n", ended, WaitForSingleObject(o.hEvent, 2000));

    ULONG size = 1 << 18;
    auto* all = static_cast<IP_ADAPTER_ADDRESSES*>(calloc(1, size));
    r = GetAdaptersAddresses(AF_UNSPEC, 0, nullptr, all, &size);
    bool right = all->Ipv6IfIndex || all->IfIndex;
    for (auto* i = all; i; i = i->Next) right &= !i->Ipv6IfIndex || i->ZoneIndices[ScopeLevelLink] == i->Ipv6IfIndex;
    printf("adapters: %lu, zones %d\n", r, right);

    ULONG length = 0;
    CONFIGRET e = CM_Get_Device_ID_List_SizeW(&length, nullptr, 0);
    printf("list of devices: %lx, %lu\n", e, length);
    GUID hid = {0x4D1E55B2, 0xF16F, 0x11CF, {0x88, 0xCB, 0x00, 0x11, 0x11, 0x00, 0x00, 0x30}};
    HDEVINFO d = SetupDiGetClassDevsW(&hid, nullptr, nullptr, DIGCF_PRESENT | DIGCF_DEVICEINTERFACE);
    SP_DEVINFO_DATA first = {};
    first.cbSize = sizeof first;
    SetLastError(0);
    BOOL any = d != INVALID_HANDLE_VALUE && SetupDiEnumDeviceInfo(d, 0, &first);
    printf("devices for input: %d, first: %d, %lu\n", d != INVALID_HANDLE_VALUE, any, GetLastError());
    printf("classes of devices end with %lx\n", CM_Enumerate_Classes(0, &id, 0));
    return 0;
}
