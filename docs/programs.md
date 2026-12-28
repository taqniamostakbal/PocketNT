# Programs that work

What was tried with PocketNT, and how each program gets there. Nearly every program in the tables has a smoke test that runs on
a Pixel 10 Pro ([scripts/test_apps.sh](../scripts/test_apps.sh)): one with windows has to show them (*its window opens*) and stay without a
fault, one for the console has to do some work of its kind and print the right thing. That is a beginning, and no promise that
everything in a program works. [Tell us](https://github.com/everettjf/PocketNT/issues/new/choose) of what you tried, whether it works or not.

Last tested with PocketNT 0.2.6 and Windows 11 26H2. The website has [the same list to search](https://pocketnt.com/software), made from the tables below.

## With one tap

**PocketNT Store** in the menu and in Start is a landscape page with search and categories. It installs Google Chrome, Visual Studio Code, LibreOffice, VLC, Audacity (x64), MPC-HC (x64), Notepad++, SumatraPDF, Git, PowerShell, Edit and 7-Zip, each from its maker's official site, ARM64 where there is one and x64 through Prism otherwise. A cancelled or interrupted download keeps what arrived and resumes with an HTTP Range request where the server allows it. The app downloads each from its maker's own site and
unpacks it inside Windows ([get.cmd](../app/res/raw/get.cmd)), so a 32-bit installer is no obstacle, and puts it on
the desktop and in Start. Chrome, Visual Studio Code and LibreOffice are always the newest and have no fixed hash; the rest are checked against a known SHA-256. Programs installed this way do not update themselves: install again for a newer one.

## With windows

| Program | Version | What to get |
| --- | --- | --- |
| [7-Zip](https://www.7-zip.org/) | 26.06 | the ARM64 installer |
| [Notepad++](https://notepad-plus-plus.org/) | 8.9.9.1 | the ARM64 zip |
| [PuTTY](https://www.chiark.greenend.org.uk/~sgtatham/putty/) | 0.85 | the ARM64 `putty.exe` or MSI |
| [WinMerge](https://winmerge.org/) | 2.16.60.2 | the ARM64 zip. The installer is an x86 program |
| [SumatraPDF](https://www.sumatrapdfreader.org/) | 3.6.1 | the ARM64 installer or zip |
| [VLC](https://www.videolan.org/) | 3.0.24 | the ARM64 7z, with 7-Zip. The installer is an x86 program |
| [Visual Studio Code](https://code.visualstudio.com/) | 1.151.1 | the ARM64 installer or zip. Its terminal, Git and an extension were tried |
| [Zed](https://zed.dev/) | 1.33.0 | the ARM64 installer. It draws with the GPU |
| [Anki](https://apps.ankiweb.net/) | 26.11 | the ARM64 MSI |
| [Prism Launcher](https://prismlauncher.org/) | 12.0.0 | the ARM64 installer. Its window opens. Minecraft needs an account and is **not tried** |
| [Paint.NET](https://www.getpaint.net/) | 5.2.1 | the portable ARM64 zip. Brings its own .NET |
| [HandBrake](https://handbrake.fr/) | 1.12.0 | the ARM64 zip. Needs [.NET 10](#net) |
| [Firefox](https://www.mozilla.org/firefox/) | 162.0.2 | the ARM64 installer. Before 0.2.5, with *Take out the program*; see [below](#installers). Windows' H.264 decoder does not run in it |
| [LibreOffice](https://www.libreoffice.org/) | 26.8.4 | the ARM64 MSI. Takes about 15 minutes to install. Its test makes a text, a sheet, slides and a drawing, saves them as OpenDocument, Microsoft Office and PDF files, and reads them again |
| [Bandizip](https://www.bandisoft.com/bandizip/) | December 2026 | the ARM64 installer is an x86 program: unpack it with 7-Zip and rename `Bandizip.a64.exe` to `Bandizip.exe` |
| [Everything](https://www.voidtools.com/) | 1.4.1.1032 | the ARM64 zip |
| [KeePassXC](https://keepassxc.org/) | 2.8.0 | the ARM64 zip |
| [DB Browser for SQLite](https://sqlitebrowser.org/) | 3.13.1 | the ARM64 zip |
| [gVim](https://www.vim.org/) | 9.2.1584 | the ARM64 zip. It asks at the first start whether to register itself |
| [mpv](https://mpv.io/) | 0.42.0 | the ARM64 build |
| [OpenTTD](https://www.openttd.org/) | 16.0 | the ARM64 zip |
| [DOSBox-X](https://dosbox-x.com/) | 2026.12.01 | the ARM64 zip. It asks for a folder first |
| [Godot](https://godotengine.org/) | 4.8 | the ARM64 zip. Its project manager was tried |
| [Zen](https://zen-browser.app/) | 1.28b | the ARM64 installer, as for Firefox: see [below](#installers) |
| [PicView](https://picview.org/) | 5.3.1 | the ARM64 zip. Its window opens, **but the picture stays gray** |
| [Google Chrome](https://www.google.com/chrome/) | the newest | *Get programs* in the menu, with one tap, or Chrome's own installer |
| [Helium](https://helium.computer/) | 0.23.4.1 | the ARM64 installer. Before 0.2.5, with *Take out the program*; see [below](#installers) |
| [Microsoft Edge](https://www.microsoft.com/edge) | 158 | comes with Windows. Its own PDF viewer **stays empty**: use SumatraPDF |

## For the console

| Program | What to get | Tested |
| --- | --- | --- |
| [Claude Code](https://code.claude.com/docs) | its installer for PowerShell, or npm | its screen draws and takes keys, up to the sign-in. What comes after needs an account and is **not tried** |
| [Codex](https://developers.openai.com/codex) | its installer for PowerShell, or npm | the same, up to the sign-in; the rest is **not tried**. PocketNT does not enforce the walls that its sandbox builds |
| [Grok Build](https://docs.x.ai/build/overview) | its installer for PowerShell | the same, up to the sign-in; the rest is **not tried** |
| [OpenCode](https://opencode.ai/) 2.6.7 | the ARM64 zip | its screen draws and takes text |
| [Git](https://git-scm.com/) 2.56.1.2 | MinGit, the ARM64 zip | a repository with a commit; a clone over HTTPS |
| [Node.js](https://nodejs.org/) 26.15.1 | the ARM64 zip | a web server that asks itself, a child process, `npm install` with its npm |
| [Python](https://www.python.org/) 3.15.3 | the embeddable ARM64 zip | SQLite, a child process |
| [PowerShell](https://github.com/PowerShell/PowerShell) 7.7.1 | the ARM64 zip | a parallel loop, JSON. Brings its own .NET |
| [Neovim](https://neovim.io/) 0.13.0 | the ARM64 MSI | edits a file with a command and with Lua. Needs [`vcruntime140.dll`](#visual-c-libraries) |
| [OpenJDK](https://openjdk.org/) 25 | the ARM64 zip | starts a program, sees the processor's caches, opens and closes a window |
| [Edit](https://github.com/microsoft/edit) 2.1.0 | the ARM64 zip | its version |
| [ImageMagick](https://imagemagick.org/) 7.1.2-39 | the portable ARM64 7z, with 7-Zip | makes and reads a picture. Needs [`vcomp140.dll`](#visual-c-libraries) |
| [7-Zip](https://www.7-zip.org/) 26.06 | the ARM64 installer | packs and unpacks |

## For x64

Programs for Intel and AMD processors run since 0.2.0, with Prism, the translator that Windows 11 for Arm brings. Take the ARM64
version where there is one: it starts faster and needs less memory.

| Program | What to get | Tried |
| --- | --- | --- |
| [LibreOffice](https://www.libreoffice.org/) 26.8.4 | the x64 MSI. Takes about 17 minutes to install | the same test as for ARM64: texts, sheets, slides, drawings |
| [Audacity](https://www.audacityteam.org/) 4.0.2 | the x64 zip | opens and plays a sound file |
| [Obsidian](https://obsidian.md/) 1.16.2 | the installer, with 7-Zip: `app-64.7z` inside it | opens a vault, notes and the graph |
| [qBittorrent](https://www.qbittorrent.org/) 5.3.2 | the x64 installer, with 7-Zip | its window opens |
| [XnView MP](https://www.xnview.com/en/xnviewmp/) 1.12.4 | the x64 zip | its window opens |
| [MPC-HC](https://github.com/clsid2/mpc-hc) 2.8.7 | the x64 zip | its window opens |
| [FFmpeg](https://ffmpeg.org/) 9.1 | an x64 zip | encodes and decodes H.264 |
| [Notepad++](https://notepad-plus-plus.org/) 8.9.9.1 | the x64 zip | its window opens |
| [7-Zip](https://www.7-zip.org/) 26.06 | the x64 MSI | its window opens; the benchmark reaches 80 % of the ARM64 version |
| [PuTTY](https://www.chiark.greenend.org.uk/~sgtatham/putty/) 0.85 | the x64 `putty.exe` | its window opens |
| [Node.js](https://nodejs.org/) 26.15.1 | the x64 zip | a script |
| [Python](https://www.python.org/) 3.15.3 | the x64 zip | a script |
| [PowerShell](https://github.com/PowerShell/PowerShell) 7.7.1 | the x64 zip | a script |
| [Git](https://git-scm.com/) 2.56.1.2 | MinGit, the x64 zip | a commit |
| [Chocolate Doom](https://www.chocolate-doom.org/) 3.1.1 | the win64 zip, and a game such as [Freedoom](https://freedoom.github.io/) | plays, with sound |
| [RetroArch](https://www.retroarch.com/) 1.22.2 | the x64 7z | its menu opens |
| [ScummVM](https://www.scummvm.org/) 2026.4.0 | the x64 zip | its window opens |
| [Snes9x](https://www.snes9x.com/) 1.63 | the x64 zip | its window opens. **No sound**: it wants XAudio2 |
| [Daggerfall Unity](https://www.dfworkshop.net/) | the x64 zip | reaches its menu, drawn by the GPU |
| [MoreLogin](https://www.morelogin.com/) 2.77.0 | its installer, with 7-Zip | its window opens. We did not log in, so what comes after is **not tried** |
| [Steam](https://store.steampowered.com/about/) | its installer | installs, updates itself and shows its sign-in. We did not sign in, so games are **not tried** |
| [Visual C++ libraries](https://learn.microsoft.com/cpp/windows/latest-supported-vc-redist) | Microsoft's `vc_redist.x64.exe` | installs |
| [WinRust](https://github.com/HuhDept/WinRust) 0.9.0 | its installer | a desktop of its own: taskbar, Start and file manager work. Its file search **does not get installed**: it needs the Task Scheduler |

## For x86 (32-bit)

32-bit programs run since 0.2.5, with Prism too, and so do their installers. A Windows installed by an earlier version gets the
32-bit part of Windows when PocketNT is updated.

| Program | What to get | Tried |
| --- | --- | --- |
| [Firefox](https://www.firefox.com/) 162.0.2 | the 32-bit installer | installs, and opens a web page |
| [7-Zip](https://www.7-zip.org/) 26.06 | the x86 installer | installs, and its window opens |
| [Notepad++](https://notepad-plus-plus.org/) 8.9.9.1 | the x86 installer | installs, and its window opens |
| [WinMerge](https://winmerge.org/) 2.16.60.2 | the x86 installer | installs, and its window opens |
| [VLC](https://www.videolan.org/) 3.0.24 | the win32 installer | installs, and its window opens |
| [SumatraPDF](https://www.sumatrapdfreader.org/) 3.6.1 | the 32-bit installer | installs, and its window opens |
| [PuTTY](https://www.chiark.greenend.org.uk/~sgtatham/putty/) 0.85 | the 32-bit `putty.exe` | its window opens |
| [MPC-HC](https://github.com/clsid2/mpc-hc) 2.8.7 | the x86 zip | its window opens |
| [Python](https://www.python.org/) 3.15.3 | the win32 zip | a script |
| [Visual C++ libraries](https://learn.microsoft.com/cpp/windows/latest-supported-vc-redist) | Microsoft's `vc_redist.x86.exe` | installs |
| [ZeroTier One](https://www.zerotier.com/download/) | its MSI | installs, **but its network** needs a driver and cannot work |

## Reported by users

We have not tried these ourselves: people who use PocketNT told us of them, on GitHub or Discord.

| Program | For | What was reported |
| --- | --- | --- |
| [PPSSPP](https://www.ppsspp.org/) | ARM64 | plays with Direct3D 11 at several times the speed of the console, on an Adreno 610 ([#91](https://github.com/everettjf/PocketNT/issues/91)). Vulkan and OpenGL **do not work** |
| [CPU-Z](https://www.cpuid.com/softwares/cpu-z.html) | ARM64 | opens and runs its benchmark, **but opens slowly** ([#49](https://github.com/everettjf/PocketNT/issues/49)) |
| [Telegram Desktop](https://desktop.telegram.org/) | ARM64, x64, x86 | installs and starts, up to the login, by the author of the fix ([#306](https://github.com/everettjf/PocketNT/pull/306)) |
| [MetaTrader 5](https://www.metatrader5.com/) | x64 | installs and opens; trading was **not tried**, by the author of the fix ([#290](https://github.com/everettjf/PocketNT/pull/290)) |
| [AB Download Manager](https://abdownloadmanager.com/) | not said | downloads files |

More programs and games are next. [Tell us](https://github.com/everettjf/PocketNT/issues/new/choose) of those you tried.

## What to know

### Installers

The installer of a 64-bit program is often a 32-bit program (x86). Since 0.2.5 these run as on a PC. If one does not get to its end, look for:

- an **MSI**, such as LibreOffice's, Neovim's and PuTTY's: open it as usual;
- a **zip or 7z**, often called *portable*: unpack it into `C:\Program Files`, with the folder windows or 7-Zip.

7-Zip also opens many installers. A program that was unpacked has no entry in Start: use *Show more options* → *Send to* →
*Desktop (create shortcut)* on its `.exe`.

As long as the 32-bit part of Windows is not there, PocketNT offers *Take out the program* instead: it unpacks the 64-bit program in the
installer and puts it into Start. That is tested with Firefox, Helium and Notepad++. It cannot take programs out of installers made with
Inno Setup, such as Telegram's, and says so.

### .NET

A program for .NET that does not bring it asks for it. Microsoft's installers are x86 programs, the zip files are not: get the
*Binaries* for *Arm64* of the .NET Desktop Runtime **and** of the .NET Runtime from
[Microsoft](https://dotnet.microsoft.com/download/dotnet), and unpack both into `C:\Program Files\dotnet`. .NET Framework 4.8 comes with
Windows.

### Visual C++ libraries

The installer of Microsoft's Visual C++ libraries for ARM64 is an x86 program too. Most programs bring the files, and
**LibreOffice's MSI installs them for all programs**. Otherwise copy `vcruntime140.dll` from Python's zip to the folder of the program that asks
for it.

ImageMagick also needs a current `vcomp140.dll`: 14.44 works, with the 14.16 that comes with WinMerge it hangs or crashes. A PC with Windows on Arm and
these libraries has it in `C:\Windows\System32`.

## Do not work

| Program | Why |
| --- | --- |
| [Smooth](https://github.com/fursonek/smooth) 0.6.0 | starts, but draws wrongly: it is made with parts of Windows.UI.Composition that come [later](roadmap.md) |
| Games and emulators that need OpenGL 3 or later, such as mGBA and Teeworlds | Windows itself brings OpenGL 1.1, the rest comes with a GPU's Windows driver |
| Settings, the Store and other packaged apps | need Windows' package platform and XAML, which come [later](roadmap.md#later) |
| Remote Desktop Connection | it asks for the password in a window made with XAML |
| Programs with a driver, such as virtual machines and some VPNs | drivers run in Windows' kernel, and there is none |
