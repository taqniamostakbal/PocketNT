// Run the two roles under one PocketNT host. The system process has no stdout,
// so the user process reports its last checkpoint through a global section.
#include <windows.h>
#include <winternl.h>
#include <stdio.h>

extern "C" NTSTATUS NTAPI NtOpenEvent(HANDLE*, ACCESS_MASK, OBJECT_ATTRIBUTES*);

static volatile LONG* checkpoint;
static bool service;

static void signal_phase(LONG phase) { InterlockedExchange(checkpoint, phase); }
static LONG phase_now() { return InterlockedCompareExchange(checkpoint, 0, 0); }

static void check(bool ok, int line) {
    if (ok) return;
    if (service && checkpoint) signal_phase(-line);
    printf("FAIL line %d error %lu peer %ld\n", line, GetLastError(), checkpoint ? phase_now() : 0);
    ExitProcess(1);
}
#define CHECK(test) check(!!(test), __LINE__)

static volatile LONG* view(HANDLE section) {
    auto p = (volatile LONG*)MapViewOfFile(section, FILE_MAP_WRITE, 0, 0, sizeof(LONG));
    CHECK(p);
    return p;
}

struct Set {
    HANDLE event, mutant, sem, section;
};

// Keep all handles alive until both sides have checked the shared state.
static Set objects(const wchar_t* prefix, bool create, bool absent = false) {
    wchar_t buf[80];
    auto name = [&](const wchar_t* leaf) {
        lstrcpyW(buf, prefix);
        return lstrcatW(buf, leaf);
    };
    Set s;
    if (create) {
        s.event = CreateEventW(nullptr, TRUE, FALSE, name(L"PntEvent"));
        s.mutant = CreateMutexW(nullptr, service, name(L"PntMutex"));
        s.sem = CreateSemaphoreW(nullptr, 0, 2, name(L"PntSemaphore"));
        s.section = CreateFileMappingW(INVALID_HANDLE_VALUE, nullptr, PAGE_READWRITE, 0, 4096, name(L"PntSection"));
    } else {
        s.event = OpenEventW(EVENT_ALL_ACCESS, FALSE, name(L"PntEvent"));
        if (absent) CHECK(!s.event && GetLastError() == ERROR_FILE_NOT_FOUND);
        s.mutant = OpenMutexW(MUTEX_ALL_ACCESS, FALSE, name(L"PntMutex"));
        if (absent) CHECK(!s.mutant && GetLastError() == ERROR_FILE_NOT_FOUND);
        s.sem = OpenSemaphoreW(SEMAPHORE_ALL_ACCESS, FALSE, name(L"PntSemaphore"));
        if (absent) CHECK(!s.sem && GetLastError() == ERROR_FILE_NOT_FOUND);
        s.section = OpenFileMappingW(FILE_MAP_WRITE, FALSE, name(L"PntSection"));
        if (absent) CHECK(!s.section && GetLastError() == ERROR_FILE_NOT_FOUND);
    }
    if (!absent) CHECK(s.event && s.mutant && s.sem && s.section);
    return s;
}

static HANDLE native_event(const wchar_t* path, bool invalid = false) {
    UNICODE_STRING name;
    RtlInitUnicodeString(&name, path);
    OBJECT_ATTRIBUTES attrs;
    InitializeObjectAttributes(&attrs, &name, OBJ_CASE_INSENSITIVE, nullptr, nullptr);
    HANDLE event = nullptr;
    auto status = NtOpenEvent(&event, SYNCHRONIZE, &attrs);
    CHECK(status == (invalid ? (NTSTATUS)0xc000003a : 0));  // STATUS_OBJECT_PATH_NOT_FOUND
    return event;
}

static void await_phase(LONG phase) {
    for (int i = 0; i < 1000; ++i) {
        LONG current = phase_now();
        if (current == phase) return;
        CHECK(current >= 0);
        Sleep(10);
    }
    CHECK(false);
}

extern "C" void entry() {
    setvbuf(stdout, nullptr, _IONBF, 0);
    DWORD id;
    CHECK(ProcessIdToSessionId(GetCurrentProcessId(), &id) && id <= 1);
    service = id == 0;
    HANDLE control = CreateFileMappingW(INVALID_HANDLE_VALUE, nullptr, PAGE_READWRITE, 0, 4096, L"Global\\PntControl");
    CHECK(control);
    checkpoint = view(control);
    if (service) {
        await_phase(1);
        objects(L"", false, true);
        objects(L"Local\\", false, true);
        objects(L"ServerOnly", true);
        Set server = objects(L"", true);
        Set local = objects(L"Local\\", false);
        Set global = objects(L"Global\\", false);
        *view(local.section) = 42;
        CHECK(SetEvent(global.event) && ReleaseSemaphore(local.sem, 1, nullptr));
        signal_phase(2);
        await_phase(3);
        CHECK(*view(server.section) == 43);
        CHECK(WaitForSingleObject(server.event, 0) == WAIT_TIMEOUT);
        CHECK(WaitForSingleObject(server.sem, 0) == WAIT_TIMEOUT);
        CHECK(ReleaseMutex(server.mutant));
        signal_phase(4);
        await_phase(5);
        signal_phase(6);
    } else {
        Set user = objects(L"Local\\", true);
        *view(user.section) = 17;
        Set plain = objects(L"", false);
        CHECK(*view(plain.section) == 17);
        signal_phase(1);
        await_phase(2);
        objects(L"ServerOnly", false, true);
        objects(L"Local\\ServerOnly", false, true);
        objects(L"Global\\ServerOnly", false);
        CHECK(!CreateEventW(nullptr, TRUE, FALSE, L"Global\\PntSection") && GetLastError() == ERROR_INVALID_HANDLE);
        CHECK(!CreateFileMappingW(INVALID_HANDLE_VALUE, nullptr, PAGE_READWRITE, 0, 4096, L"Local\\PntEvent")
              && GetLastError() == ERROR_INVALID_HANDLE);
        CHECK(!CreateFileMappingW(INVALID_HANDLE_VALUE, nullptr, PAGE_READWRITE, 0, 4096, L"Local")
              && GetLastError() == ERROR_INVALID_HANDLE);
        Set shared = objects(L"Global\\", false);
        CHECK(*view(shared.section) == 42 && *view(plain.section) == 17);
        *view(shared.section) = 43;
        CHECK(WaitForSingleObject(native_event(L"\\BaseNamedObjects\\PntEvent"), 0) == WAIT_OBJECT_0);
        CHECK(WaitForSingleObject(native_event(L"\\Sessions\\0\\BaseNamedObjects\\PntEvent"), 0) == WAIT_OBJECT_0);
        CHECK(WaitForSingleObject(native_event(L"\\Sessions\\1\\BaseNamedObjects\\gLoBaL\\PntEvent"), 0) == WAIT_OBJECT_0);
        CHECK(WaitForSingleObject(native_event(L"\\Sessions\\1\\BaseNamedObjects\\PntEvent"), 0) == WAIT_TIMEOUT);
        CHECK(WaitForSingleObject(native_event(L"\\BaseNamedObjects\\Session\\1\\PntEvent"), 0) == WAIT_TIMEOUT);
        native_event(L"\\BaseNamedObjects\\Session\\2\\PntEvent", true);
        native_event(L"\\Sessions\\2\\BaseNamedObjects\\PntEvent", true);
        CHECK(WaitForSingleObject(plain.event, 0) == WAIT_TIMEOUT);
        CHECK(WaitForSingleObject(shared.event, 0) == WAIT_OBJECT_0 && ResetEvent(shared.event));
        CHECK(WaitForSingleObject(plain.sem, 0) == WAIT_TIMEOUT);
        CHECK(WaitForSingleObject(shared.sem, 0) == WAIT_OBJECT_0);
        CHECK(WaitForSingleObject(plain.mutant, 0) == WAIT_OBJECT_0 && ReleaseMutex(user.mutant));
        CHECK(WaitForSingleObject(shared.mutant, 0) == WAIT_TIMEOUT);
        signal_phase(3);
        await_phase(4);
        CHECK(WaitForSingleObject(shared.mutant, 1000) == WAIT_OBJECT_0 && ReleaseMutex(shared.mutant));
        signal_phase(5);
        await_phase(6);
        puts("PASS sessions 0/1: Section Event Mutant Semaphore");
    }
    ExitProcess(0);
}
