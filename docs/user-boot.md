# Windows user-mode boot

The [current boot path](architecture.md) hands control to the Windows loader in
`LdrInitializeThunk`. It starts Microsoft's SCM on demand. One PocketNT host
shares its kernel state between Windows session 0 (services) and session 1
(interactive programs). The host's random IPC identifier is independent of both.

## Session regression test

Build [session.cpp](../tests/guest/src/session.cpp) in an ARM64-targeting
Visual Studio developer shell with the Windows SDK and clang on PATH.

```bat
clang-cl --target=aarch64-pc-windows-msvc /O1 /GS- /MD /D__prefetch=msvc_prefetch /Fobuild/session.obj /Febuild/session.exe tests/guest/src/session.cpp /link /nodefaultlib /entry:entry /subsystem:console kernel32.lib advapi32.lib ntdll.lib ucrt.lib
```

With the matching kernel in a disposable phone test directory, run from a
POSIX shell on the development machine.

```sh
adb push build/session.exe /data/local/tmp/pnt/rootfs/t/session.exe
adb shell 'cd /data/local/tmp/pnt && timeout 45 ./pocketnt --root rootfs -v --log user.log cmd.exe /c C:\\t\\session.exe user'
adb shell 'cd /data/local/tmp/pnt && timeout 45 ./pocketnt --root rootfs --system -v --log system.log cmd.exe /c C:\\t\\session.exe system'
adb shell 'cd /data/local/tmp/pnt && timeout 45 ./pocketnt --root rootfs sc.exe query RpcSs'
adb shell 'cd /data/local/tmp/pnt && timeout 45 ./pocketnt --root rootfs sc.exe query RpcEptMapper'
```

Both probes must print PASS. The first sees session 1 for itself and 0 for
smss and the process hosting RpcSs. The second inherits 0 from the system
command prompt. Both services should report RUNNING. Use the boot log to
match host PID prefixes with guest PIDs and session IDs.

## Named object isolation

The directory handle supplied by CSR determines the default scope. The kernel
resolves directory links before looking up or publishing a name in the shared
object table. This also covers opens relative to a directory handle.

| Win32 name | Session 0 | Session 1 |
| --- | --- | --- |
| `X` or `Local\X` | `\BaseNamedObjects\X` | `\Sessions\1\BaseNamedObjects\X` |
| `Global\X` | `\BaseNamedObjects\X` | `\BaseNamedObjects\X` |

Session 0 and global names intentionally coincide. The native alias
`\Sessions\0\BaseNamedObjects` also points there. `Session\0` and
`Session\1` under either directory resolve through `\Sessions\BNOLINKS`.
Explicit native paths can select another directory. Name separation alone
does not enforce ACLs, restrict transferred handles or isolate native code.

Build [bno.cpp](../tests/guest/src/bno.cpp) using the same developer shell
as the session probe.

```bat
clang-cl --target=aarch64-pc-windows-msvc /O1 /GS- /MD /D__prefetch=msvc_prefetch /Fobuild/bno.obj /Febuild/bno.exe tests/guest/src/bno.cpp /link /nodefaultlib /entry:entry /subsystem:console kernel32.lib ntdll.lib ucrt.lib
```

Start both roles under **one host** so the processes share a kernel object
table. Two independent invocations would each get an empty table. In a
disposable test directory, use a fresh input file for the system launch.

```sh
adb push build/bno.exe /data/local/tmp/pnt/rootfs/t/bno.exe
adb shell 'cd /data/local/tmp/pnt && printf "r\t--system\tC:/t/bno.exe\n" > bno.input && POCKETNT_INPUT=bno.input timeout 32 ./pocketnt --root rootfs --log bno.log -v cmd.exe /c C:/t/bno.exe'
```

Expect `PASS sessions 0/1: Section Event Mutant Semaphore`. Each process
first checks that the other session's private names are absent from its own
default directory. They then exchange a section value, signal and reset an
event, transfer mutex ownership and consume a semaphore count. The test also
checks native aliases, invalid session paths and collisions across types.
If the user process prints a negative peer checkpoint, its magnitude is the
line number of the failing check in the system process.

## Capture the baseline

Use a real phone and a disposable Windows test root prepared as in
[development](development.md). Use a fresh log name for each run because the
kernel appends. Repeat with a fresh root and an initialized root separately.

```sh
adb shell 'cd /data/local/tmp/pnt && POCKETNT_NTTRACE=errors POCKETNT_LOG_LIMIT=8388608 timeout 60 ./pocketnt --root rootfs --log scm-01.log -v sc.exe query RpcSs'
adb pull /data/local/tmp/pnt/scm-01.log
python3 scripts/nttrace.py scm-01.log
adb shell 'cd /data/local/tmp/pnt && POCKETNT_NTTRACE=all POCKETNT_LOGTIME=1 POCKETNT_LOG_LIMIT=8388608 timeout 60 ./pocketnt --root rootfs --log cmd-01.log -v cmd.exe /c echo PNT_ALL_OK'
adb pull /data/local/tmp/pnt/cmd-01.log
python3 scripts/nttrace.py cmd-01.log --replay
```

Use `--thread PID:TID` to isolate a host PID and guest TID from the report.
The sequence number pairs nested calls within each process. Replay prints
recorded events in file order. It does not execute calls or restore memory,
handles or scheduling. For an executable reproducer, reduce the command to a
guest test under `tests/guest` with explicit inputs and expected results.

* Tracing is off by default. Use `-v` for the log limit to apply. The new
  records omit arguments, but other lines in the same log can contain paths,
  addresses and user data. Keep logs local and review before sharing.
* `errors` captures missing handlers and low 32-bit results with severity bits
  11. Some NT calls return scalars. Confirm the signature before interpreting
  a result as NTSTATUS. The analyzer looks up names in `kernel/src/nt.hpp`.
* `all` includes entry, return and context replacement. Win32k is excluded.
  Nt and Zw aliases using the same service number share the bound Nt name.
  An unmatched entry may be process exit, a truncated log or a pending wait.
  Check the surrounding log and repeat without tracing to assess timing effects.

On an initialized BKQ-N49 test root (`win26300`), the command prompt exited
successfully despite 112 `NtOpenSection` name misses. The SCM query returned
`RUNNING` and the boot log showed lsass, services and svchost. One svchost
call to `NtSerializeBoot` lacked a handler. Use this query to check changes
to that call. These observations are examples, not required event counts.

## Implementation order and exit criteria

1. **Session identity.** The primary token carries membership through
   BootSpec, zygote transfer, duplication and the process table. The process
   snapshots its ID before CSR setup. WOW64 copies the native PEB field.
   ALPC reports the connection port creator's session even during impersonation.
   Changing a token's session after creation is unsupported. The ARM64 probe
   covers both launch modes. A direct WOW64 field check remains to be added.
2. **Object and access boundaries.** The two-session probe covers named
   sections and synchronization objects. Remaining work includes session
   window stations and desktops, allowed and denied access to global sections,
   inherited handle masks, abandoned mutants, semaphore limits,
   port disconnect and timeout. Test SID, integrity and privilege checks
   under impersonation. Guest tokens alone cannot isolate native code
   running in the Android app's address space.
3. **Service startup.** Add an opt-in coordinator with observable milestones
   for SYSTEM hive and selected ControlSet, LSA policy, SCM endpoint, RpcSs,
   user hive and shell. Keep first-run account creation distinct. Give each
   wait a deadline and report the endpoint, owner and last status. Test
   missing pipes and ALPC peer death, restart and persisted HKCU. Only add
   a narrowly scoped shim for a demonstrated missing dependency, with a
   test exercising the real provider too.
4. **Loader and device coverage.** Run guest fixtures for TLS callbacks on
   initial and new threads, SxS manifest selection, delay imports and missing
   DLLs. Assert callback order and failure codes. Check NT device paths for
   storage, network and input against allowed and denied Android operations.
5. **Interactive shell.** Require cmd, PowerShell and an Explorer folder
   window after service startup. Exercise message queues, input, GDI and
   D3D presentation with Vulkan and the CPU fallback. Verify that service
   windows stay off the interactive desktop and logoff leaves services alive.
   Track Windows shell replacement and DWM separately.
