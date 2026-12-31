# Kernel services, staged honestly

Goal: real Windows meaning, area by area, with proof at each stage and no fake claims.

## Done in this fork stage

- Firewall stage 1: Start has a Network on/off chip. Off sets POCKETNT_NET=off for the
  session; the kernel refuses every outbound connect except loopback (afd.cpp), so local
  RPC and services keep working. Applies from the next Windows start. Per-program rules
  and inbound rules are later stages; Windows Firewall service itself still does not run.
- Printing stage 1: Start, Print a file, sends a PDF to Android's print service as it is;
  pictures and text go through the printer app. The Windows print spooler still does not
  run, so printing from inside a Windows program is a later stage (spooler service plus
  a driver that hands pages to Android).
- Task Scheduler stage 1: long press a program in Start, open it in 15 minutes or 1 hour.
  Android's alarm launches it even if Start is closed. Windows Task Scheduler service and
  its triggers are later stages.
- Firewall stage 2 (0.2.36): long press a program in Start, Block its network. The kernel reads
  POCKETNT_NET_BLOCK, a comma list of exe names, and refuses that program's outbound TCP connect
  and UDP send (the UDP path bypassed stage 1), refuses inbound accepts from outside loopback,
  and binds its wildcard listens to loopback only. Loopback and other programs keep working.
  Applies from the next Windows start. Inbound rules by port and the Windows Firewall service
  itself are later stages.
- Task Scheduler stage 2 (0.2.36): long press a program in Start, Open every day at this time.
  Android's repeating alarm launches it daily. The Windows Task Scheduler service, its COM
  interface and its triggers are still later stages.
- XtaCache (0.2.36): Settings features gain Faster x64 and 32-bit programs, on by default. It
  sets the XtaCache service to automatic start through POCKETNT_SERVICES, so the translated
  code cache service is ready before the first translated program instead of starting on demand.
  Whether Prism then keeps code between runs still needs proof on a real ARM phone.
- Stable signing: CI signs with one fixed key from repository secrets when present, so
  updates install over the previous fork build. The first stable build still needs one
  uninstall of the old debug-signed build.

## Investigated, with the real blocker

- 32-bit x86 programs: Box86 emulates Linux x86 ELF programs on ARM Linux. It does not run
  Windows PE files. A Box86 route would need Wine built for x86 plus 32-bit libraries plus
  a WoW64 layer, a second system beside PocketNT, heavy on 4 GB phones. The honest route
  is the upstream trial (issue 177): Windows' own translator with the 32-bit DLLs, which
  the Windows 11 Arm image does not ship by default (no SysWOW64). Until that trial proves
  one simple 32-bit program, 32-bit installers keep using Take out the program.
- Store and packaged apps: they need the package platform, identity, state repository,
  activation and XAML with Windows.UI.Composition over an undocumented compositor
  protocol. That is a project of its own (roadmap, Later). Sideloading an MSIX that holds
  a plain Win32 program can be unpacked like an installer; XAML apps cannot run yet.
- AAC: Windows' decoder asks for a license check PocketNT does not have. Route: bridge
  Media Foundation AAC to Android MediaCodec, which decodes AAC in hardware. Needs a
  Media Foundation transform shim in the kernel drivers, tested with a real AAC file.
- Direct3D 9 and 12: today they draw on the processor (WARP); Direct3D 11 draws on the
  GPU through Vulkan. Route: DXVK for 9/10/11 and VKD3D-Proton for 12, both translate to
  Vulkan, which the phone driver already speaks. Needs ARM64 builds of those DLLs placed
  where programs load them, per-program, with Mali and Adreno proof. Anti-cheat drivers
  will still not work.
- Security: file permissions, restricted tokens, integrity levels and app containers are
  kept but not enforced. Programs run with the Android app's rights and nothing more.
  Enforcing ACLs in the kernel file layer is the first stage; app containers also need
  the firewall service. Do not open what you do not trust.
- Kernel services still missing: print spooler, task scheduler service, firewall service,
  WMI (tasklist, some counters), ETW trace events (Resource Monitor), Device Manager tree,
  local users service. Each is a service that must run and answer its RPC interface.

## Order that keeps proof possible

1. Firewall per program, then inbound rules.
2. Print spooler handing pages to Android print.
3. Scheduler triggers beyond one alarm.
4. AAC through MediaCodec.
5. DXVK then VKD3D-Proton on Vulkan, measured per GPU.
6. ACL enforcement, then restricted tokens.
7. 32-bit trial with Windows' translator; Box86 only if a Wine route is ever chosen.
8. Packaged apps and the Store last, as their own project.
