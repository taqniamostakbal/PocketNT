# Development

## Build

This takes a macOS or Linux computer with the Android NDK, SDK build tools, CMake, Ninja,
[Zig](https://ziglang.org), Python 3 and a JDK.

```bash
git clone https://github.com/everettjf/PocketNT.git && cd PocketNT
```

| Script | Builds |
| --- | --- |
| `./scripts/build_kernel.sh` | the kernel, and its Android programs for graphics, sound and setup |
| `./scripts/build_driver.sh` | the Direct3D driver and the audio library, which are Windows DLLs |
| `./scripts/build_shell.sh` | the desktop's shell, a Windows program |
| `./scripts/build_apk.sh` | the app, with all of the above; run it last |

```bash
adb install -r build-apk/PocketNT.apk
```

A newer APK brings its own shell, graphics driver and audio library along; the Windows files stay.
`POCKETNT_RELEASE=1` makes the APK of a release, which cannot be debugged; `scripts/sign_apk.sh` then signs it with the
releases' key, which only the maintainer has.
`POCKETNT_APP_ID=com.pocketnt.app.test` makes an app that can be installed beside the usual one, with a Windows of its own.

## The root filesystem

To work on PocketNT itself it is quicker to run it from a shell than in the app. The C: drive is then made on the
computer. This needs `wimlib-imagex` and an `.esd` or `.wim` file ([where to get it](windows-image.md)); from an ISO, take
`sources/install.wim`. Set `--lang` to the language of the image, and `--index` to the edition. The driver and the
shell built above go into it.

```bash
python3 scripts/make_rootfs.py --image win11_arm64.esd --lang en-US --out rootfs
```

This takes about 4 GB. With `--small` it takes about 600 MB and has console programs only. With `--edge`
the image's Microsoft Edge goes along, another 750 MB.

```bash
adb shell mkdir -p /data/local/tmp/pnt && adb push build/android/pocketnt build/android/pntgpu build/android/pntsound rootfs /data/local/tmp/pnt/
```

```bash
adb shell "cd /data/local/tmp/pnt && ./pocketnt --root rootfs cmd.exe /c ver"
```

## Device workflow

Everything runs from `/data/local/tmp/pnt` on the device: the `pocketnt`, `pntgpu` and `pntsound`
binaries and the `rootfs` directory made by `scripts/make_rootfs.py`.

```bash
./scripts/build_kernel.sh && adb push build/android/pocketnt build/android/pntgpu build/android/pntsound /data/local/tmp/pnt/
```

The Direct3D driver and the audio library are Windows DLLs, built with zig. `make_rootfs.py` puts them
into the root if they are built; to replace them:

```bash
./scripts/build_driver.sh && adb push build/guest/pntd3d.dll build/guest/pntaudio.dll /data/local/tmp/pnt/rootfs/Windows/System32/
```

So is the shell, `pntshell.exe`, which shows the desktop, Start and the taskbar:

```bash
./scripts/build_shell.sh && adb push build/guest/pntshell.exe /data/local/tmp/pnt/rootfs/Windows/System32/
```

```bash
adb shell "cd /data/local/tmp/pnt && ./pocketnt --root rootfs --log k.log -v notepad.exe"
```

Start `pntshell.exe` in place of `notepad.exe` for the whole desktop. The first start on a new root
makes the user's account and takes some seconds longer. The app needs neither of the two pushes above: an
APK built after them brings the DLLs and the shell along.

GUI programs write `screen.bmp` next to `rootfs` unless `POCKETNT_SCREEN` says otherwise:

```bash
adb pull /data/local/tmp/pnt/screen.bmp && sips -s format png screen.bmp --out screen.png
```

To drive a GUI program from the shell, point `POCKETNT_INPUT` at a file and append lines
to it while the program runs:

```text
m 500 400 1        pointer at (500, 400), left button down
m 500 400 0        left button up
t Hello            characters
k 13 1             Enter down (Windows virtual-key code)
k 13 0             Enter up
w -120             wheel one notch towards the user
p some text        put this on the clipboard
h 120              wheel to the right
z 1600 900         the screen gets this size
d 0                write the list of windows to the log
r<TAB>explorer.exe<TAB>C:\   start a program, with tabs between its arguments
```

`--drive D=/sdcard=Phone` adds a drive, `--iso FILE` puts a disc image into drive E:. In a debug build of the app, a program can be started on the desktop or in a
window of its own:

```bash
adb shell am start -n com.pocketnt.app/.MainActivity --es run notepad.exe
```

To see how the app is on a phone whose GPU does not fit, or when there is a new version, start a debug build with
`--es gpu "no test"` or `--es latest 9.9`.

```bash
adb shell "am start -n com.pocketnt.app/.MainActivity --es own 'C:\\Windows\\regedit.exe'"
```

The app can also take a root made on a computer. Push it as an archive and let the app import it:

```bash
COPYFILE_DISABLE=1 tar -C rootfs -cf rootfs.tar . && adb push rootfs.tar /sdcard/Android/data/com.pocketnt.app/files/
```

```bash
adb shell am start -S -n com.pocketnt.app/.MainActivity --ez import true
```

The desktop takes keys about 14 seconds after its start.

## Logs

`--log FILE` writes the kernel log; `-v` adds detail and `-vv` traces every system call with
its arguments and result. Lines to look for:

- `is not implemented` – a system call with no handler, with its first four arguments.
  win32k calls return 0, others `STATUS_NOT_IMPLEMENTED`.
- `[exception]` – a fault in Windows code, with registers and a frame-pointer backtrace.
- `[process] terminating with` – a process ending on an error status, with the backtrace of
  the call to `NtTerminateProcess` (heap corruption reports end up here).

Environment variables for debugging:

| Variable | Effect |
| --- | --- |
| `POCKETNT_LOGTIME=1` | the time in front of each line, on one clock for all processes |
| `POCKETNT_NTTRACE=errors` or `all` | with `-v`, record NT errors or entry and exit events for [offline analysis](user-boot.md) |
| `POCKETNT_STACK=NtService` | who calls this service (needs `-vv`) |
| `POCKETNT_SLOW=300` | every system call that takes this many milliseconds, and who called it |
| `POCKETNT_COUNT=10` | every that many seconds, which services each process called most, and how long they took |
| `POCKETNT_HRTRACE=a.dll,b.dll` | every failing result these modules' status checks see |
| `POCKETNT_BREAK=a.dll+rva,...` | the registers whenever this code is reached |
| `POCKETNT_BREAKMEM=1` | with `POCKETNT_BREAK`, also the memory around what `x2` points to |
| `POCKETNT_WATCH=x,y` | who draws on this point of the screen |
| `POCKETNT_SCREEN_SIZE=1600x1000` | the size of the screen |
| `POCKETNT_DPI=168` | the DPI of the session, 96 to 480; 96 if not set |
| `POCKETNT_GFLAGS=0x70` | `NtGlobalFlag`; 0x70 turns the heap's checks on |
| `POCKETNT_GPU=0` | no GPU adapter: Direct3D programs get WARP |
| `POCKETNT_LOG_LIMIT=2000000` | with `-v`, no more details once the log has this many bytes; the app sets it |
| `POCKETNT_SHARED_IMAGES=0` | every process reads DLLs into memory of its own |
| `POCKETNT_SOUND=file.wav` | what programs play goes into this file, not to the speaker |
| `POCKETNT_GPU_LOG=1` | `pntgpu` logs every command it is given |
| `POCKETNT_GPU_OLD=1` | `pntgpu` does without what Vulkan 1.1 lacks |
| `POCKETNT_SERVICES=Themes=4,WerSvc=3` | when services start: 2 with Windows, 3 when a program wants them, 4 never |
| `POCKETNT_GPU_MEMORY=imported` | this way of sharing memory with the GPU and no other: `exported`, `plain`, `dmabuf` or `imported` |
| `POCKETNT_GPU_CACHE=FILE` | where the pipelines that the GPU's driver has made are kept; without it `rootfs.pipelines`, beside the root |
| `POCKETNT_GPU_LACKS=null,d24` | the GPU is one without these: `null` descriptors, instance `divisor`, `demote`, 24 bits of depth (`d24`), the block formats 1 to 3 (`bc`), 4 and 5 (`rgtc`), 6 and 7 (`bptc`), typed buffers that begin at any 16 bytes (`align`: only at 64), images it can compress (`compression`), vertex buffers that keep their strides (`strides`: older drivers of Mali mix them up). `zero`: new images are magenta, which shows who counts on zeros |

`--system` runs a program as the system account, as services run.

## Tests

```bash
./scripts/test_device.sh
```

builds and pushes everything, runs each `tests/guest/*.cmd` under `cmd.exe` on the device and
compares the output with the `.expected` file next to it. `--update` records the current output
(check it first); `REPEAT=5` runs each test five times, which finds races; names as arguments run only
those tests. Most are scripts. The programs among them are in `tests/guest/src`:

| Test | What it checks |
| --- | --- |
| `graphics` | Windows with Direct3D (both present models), Direct2D and DirectWrite, and DirectComposition: pixels on the screen, with WARP and with the GPU |
| `gpu` | 41 scenes, drawn with WARP and with the GPU and compared. `gpu.exe SCENE -v` runs one, `gpu.exe -b` measures frame times |
| `direct3d` | Direct3D 12 (30 frames) and Direct3D 9 in a window, by WARP |
| `display` | The display through `QueryDisplayConfig` and DXGI and the pace of `WaitForVBlank` |
| `signed` | Windows' own files are signed: their catalogs, and the database that finds the right one |
| `layouts` | What the keys of 15 keyboard layouts type, with Shift, AltGr, Caps Lock and accents |
| `modes` | Screens of another size: the list, and going there and back through GDI, DirectDraw, Direct3D 9 (32 and 16 bits) and DXGI |
| `clock` | The performance counter and the precise times, against each other and across threads. `clock.exe x` also measures what asking costs |
| `sound` | Playing by WASAPI, waveOut, DirectSound and Media Foundation, and what comes out |
| `forms` | A WinForms and a WPF window, compiled on the device: controls act, pixels are right |
| `msi` | A package made on the device, with a part for 32-bit programs, is installed and removed |
| `changes` | Directory change notifications, file attributes and times |
| `sharing` | Share modes, and files that are mapped, run or deleted while open |
| `profile` | `LoadUserProfile` keeps the person's own profile |
| `answers` | what programs are told about sockets, jobs, processes, memory and window classes, and the counters Task Manager reads; services that share processes |
| `clients` | Services go on when many of their clients end, some of them in the middle of a call |
| `textures` | Textures that two devices of a program share: with handles, numbers, keyed mutexes and fences, with WARP and with the GPU |
| `video` | A Direct3D device for video, and what 11.1 added: part of a view cleared, constants from an offset |
| `textscale` | Text under a world transform that enlarges, as Qt draws it |
| `placement` | `GetWindowPlacement` with a work area smaller than the screen; the least size of a window |
| `pictures` | A picture in the clipboard, given in one format and asked for in another |
| `awake` | What programs ask of the display, and that it ends with the thread, the handle and the process |
| `opening` | Files and links lead to a program that is there; the picture of the desktop is kept, and windows hear of a new one |
| `resources` | Files opened only for their resources, also those for another processor, in 32-bit programs too |
| `threads` | Suspending, inspecting, redirecting and ending threads |
| `firsthand` | A program that hears of every exception first, as Java does, hears of none from Windows' own libraries |
| `layered` | A window with a picture from `UpdateLayeredWindow` shows that picture, whatever is painted into it |
| `messages` | Messages between threads and processes, timeouts, programs that hang |
| `winhooks` | Window hooks, and the hook of the message loop |
| `focus` | The focus and the keys go to a child window of another thread, as WebView2's page is |
| `hotkeys` | Hot keys and the shell hook |
| `clip` | A program keeps the mouse in a part of the screen, until it lets go or another one comes to the front |
| `maximize` | `SC_MAXIMIZE` sent to a hidden window, with and without the maximized style |
| `look` | What windows and controls look like; pictures stretched and scrolled |

```bash
./scripts/test_gpu.sh
```

draws the scenes of `gpu` again as phones with an Xclipse, an Adreno, a Mali or only Vulkan 1.1 have to, by the last three variables above. That
shows that our side of it is right, not that their drivers are.

```bash
./scripts/test_apps.sh
```

starts whole programs and looks for their windows: the desktop, a program and the Command Prompt from Start, Explorer,
Notepad, Registry Editor, Character Map, Task Manager, and the programs of [the list](programs.md). It also has the console
programs of that list do some work, and compares what they print. Programs that are not installed in the root's `Program Files` are
skipped. A fault in any of their processes is a failure too. With names, it runs only those: `test_apps.sh git firefox`.

```bash
./scripts/test_app.sh
```

tests the Android app: that Windows starts, programs in the desktop and in windows of their own, that Edge stays open, a
start without the GPU, and what happens when Windows is killed. It installs a debug build of its own beside the usual
app; Windows has to be installed in that one by hand, once.

```bash
./scripts/bench.sh
```

measures how fast programs are: the same work, built for ARM64, x64 and x86.

All but `test_gpu.sh` run in the Android emulator too, on a Mac with an Apple chip, with an image of 4 KB pages. There are two limits:

- PocketNT cannot use the emulator's GPU, so `gpu` and `graphics` fail. `sound` and `network` can fail for its clock and network.
- Windows reads the processor's cycle counter (`mrs x, pmccntr_el0`), at which the emulator itself ends; phones report a fault
  that the kernel answers. In a root only for the emulator, replace these instructions (`0xD53B9D00` with the
  register in the low five bits) in all DLLs and programs by `mrs x, cntvct_el0` (`0xD53BE040`).

Without a phone, `PNT_DIR=… ./scripts/test_local.sh` runs the guest tests on an ARM64 computer with Linux, but for those of the
GPU, sound and the network. GitHub does that for every pull request, with a Windows that `scripts/get_windows.py` and `pntsetup`
get from Microsoft and install for the run; nothing of it is kept ([build.yml](../.github/workflows/build.yml) has the steps).

`OLD_LINUX=1 ./scripts/test_device.sh` runs the tests without what Linux got after 4.14, as on many phones with Android 10 to 12
(`kernel/src/oldlinux.hpp`).

`OLD_CPU=1 ./scripts/test_device.sh` runs them as on a processor of ARMv8.0, which most budget phones up to the Snapdragon 680
have: the atomic instructions of ARMv8.1 in Windows and in programs are replaced, and the few that are not are made illegal, so that the
kernel does their work (`kernel/src/oldcpu.hpp`). It uses several hundred MB for libraries of its own in `rootfs.images-old-cpu`.

`X64=1 ./scripts/test_device.sh` builds the programs of the tests for x64, so that all they check is also checked through Windows'
translator. What they print is the same.

```bash
./scripts/check_images.py
```

asks whether Microsoft still has the Windows images the app downloads. `scripts/check_programs.py` asks the
makers of the programs in *Get programs* the same, and compares the checksums. GitHub runs both once a week.

## How fast it is

`scripts/bench.sh` on a Pixel 10 Pro with PocketNT 0.2.6, the better of two runs. The same source is built for each kind of processor; x64 and x86 go through Prism.

| Work, in a second | ARM64 | x64 | x86 |
| --- | --- | --- | --- |
| checksums (whole numbers) | 513 MB | 360 MB | 327 MB |
| queens (branches and calls), boards | 38.5 million | 19.2 million | 19.2 million |
| sorting, numbers | 13.8 million | 8.2 million | 5.0 million |
| matrices (floating point), Mflop | 12,056 | 13,789 | 11,763 |
| sines | 162 million | 104 million | 64 million |
| copying memory | 19.1 GB | 18.2 GB | 18.3 GB |
| calls of the system | 1.66 million | 1.59 million | 1.17 million |
| files made, written and deleted | 10,090 | 9,910 | 9,660 |
| programs started | 2.3 | 2.3 | 2.0 |

ARM64 code runs as it is, so its numbers are those of the processor. x64 programs reach half of that where there are many branches, and nearly all of it where the
work is in loops or in Windows. Starting a program is what costs most.

## Rules for this code base

- Clean room: work from public documentation, public structure layouts and observed
  behaviour. Do not copy Microsoft code. Disassembly is for understanding an interface
  while debugging, not a source to transcribe.
- Never commit Windows files. The root is built from the user's own install image.
- No translator of our own: ARM64 code runs as it is, and x64 code with Prism, unmodified, from the user's Windows.
