# Changelog

## 0.2.6

- **Windows in 17 more languages** ([#130](https://github.com/everettjf/PocketNT/issues/130), [#204](https://github.com/everettjf/PocketNT/issues/204)): Arabic, Chinese (Traditional), Czech, Dutch, French, German, Italian, Japanese, Korean, Polish, Portuguese (Brazil),
  Romanian, Russian, Spanish, Thai, Turkish and Ukrainian. Setup proposes the phone's language. The keyboard's layout is that of the language. In Arabic, windows run
  from right to left. We tested German, Japanese and Arabic thoroughly and the others briefly; please tell us what is wrong. The entry for Spanish is by [@juliogiraldo](https://github.com/juliogiraldo) ([#270](https://github.com/everettjf/PocketNT/pull/270)).
- **Claude Code, Codex, Grok Build, OpenCode and Visual Studio Code** install with their own installers and run, as far as one gets without an account; Zed runs too
  ([#271](https://github.com/everettjf/PocketNT/issues/271), [#286](https://github.com/everettjf/PocketNT/issues/286)).
- **Steam** installs, updates itself and shows its sign-in ([#141](https://github.com/everettjf/PocketNT/issues/141), [#86](https://github.com/everettjf/PocketNT/issues/86)). [@BaranBey1331](https://github.com/BaranBey1331) found the same place for
  `AcceptEx`'s addresses ([#339](https://github.com/everettjf/PocketNT/issues/339), [#344](https://github.com/everettjf/PocketNT/pull/344)). We did not sign in, so its games are **not tried**. **Google Chrome's own installer** works.
- **Installers that stopped go on**: .NET 10's SDK ([#253](https://github.com/everettjf/PocketNT/issues/253), [#257](https://github.com/everettjf/PocketNT/issues/257)), Codex, those that ask for the disk's serial number ([#256](https://github.com/everettjf/PocketNT/issues/256)) or for room in the registry, such
  as Office 2016 ([#302](https://github.com/everettjf/PocketNT/issues/302)). Windows' files are signed now for programs that check, such as LINE ([#252](https://github.com/everettjf/PocketNT/issues/252)). PocketNT itself has not run Office.
- **.NET Framework programs for x64 and x86** have their files ([#256](https://github.com/everettjf/PocketNT/issues/256)).
- **Telegram Desktop starts** ([#200](https://github.com/everettjf/PocketNT/issues/200)), by [@asidko](https://github.com/asidko) ([#306](https://github.com/everettjf/PocketNT/pull/306)), and **MetaTrader 5** and other protected programs install and run ([#242](https://github.com/everettjf/PocketNT/issues/242), [#288](https://github.com/everettjf/PocketNT/issues/288)), by [@asidko](https://github.com/asidko) ([#290](https://github.com/everettjf/PocketNT/pull/290)).
- **Anki and other programs with a browser inside** draw with the GPU ([#236](https://github.com/everettjf/PocketNT/issues/236)): Direct3D 11 programs can share textures between their devices, and have fences.
- **White pages with a Mali GPU** ([#148](https://github.com/everettjf/PocketNT/issues/148), [#67](https://github.com/everettjf/PocketNT/issues/67), [#182](https://github.com/everettjf/PocketNT/issues/182)): older drivers get what is drawn in a simpler way, and the check at the start draws a picture and looks at it.
  **The GPU is used where the driver prints a line at its start** ([#291](https://github.com/everettjf/PocketNT/issues/291), [#234](https://github.com/everettjf/PocketNT/issues/234), [#273](https://github.com/everettjf/PocketNT/issues/273)), by [@voersumohaymon-rgb](https://github.com/voersumohaymon-rgb) ([#322](https://github.com/everettjf/PocketNT/pull/322)). We have no phone with a Mali: please tell us.
- **Windows without garbled tiles on the Adreno 610**, by [@BunnHack](https://github.com/BunnHack), who found the cause on such a tablet ([#338](https://github.com/everettjf/PocketNT/pull/338)).
- **PocketNT starts on phones with a Linux before 4.11** ([#287](https://github.com/everettjf/PocketNT/issues/287)), by [@voersumohaymon-rgb](https://github.com/voersumohaymon-rgb) ([#325](https://github.com/everettjf/PocketNT/pull/325)).
- **Links in programs open the browser** ([#230](https://github.com/everettjf/PocketNT/issues/230), [#262](https://github.com/everettjf/PocketNT/issues/262)), as many programs need to log in. By [@voersumohaymon-rgb](https://github.com/voersumohaymon-rgb) ([#327](https://github.com/everettjf/PocketNT/pull/327)).
- **Windows' files in Android's file manager** ([#244](https://github.com/everettjf/PocketNT/issues/244)): the user's folders and drive C:, also while Windows does not run.
- **Older games** can switch the screen to the usual smaller sizes, with 16 or 32 bits, by DirectDraw and Direct3D 9 too ([#250](https://github.com/everettjf/PocketNT/issues/250)). By [@voersumohaymon-rgb](https://github.com/voersumohaymon-rgb) ([#328](https://github.com/everettjf/PocketNT/pull/328)).
- **Display** has a lower resolution for slow phones and for games, by
  [@delusional-png](https://github.com/delusional-png) ([#255](https://github.com/everettjf/PocketNT/pull/255)).
- **A window's X closes it** in Visual Studio Code and other programs that draw their own frame ([#183](https://github.com/everettjf/PocketNT/issues/183)). Floating windows have no wide white border any more, by
  [@JamieJiami](https://github.com/JamieJiami) ([#254](https://github.com/everettjf/PocketNT/pull/254)).
- ***Always use it* is remembered** for text files ([#161](https://github.com/everettjf/PocketNT/issues/161)).
- **The pointer no longer jumps to the middle** of the screen at the left and the upper edge, in games ([#263](https://github.com/everettjf/PocketNT/issues/263)). By [@voersumohaymon-rgb](https://github.com/voersumohaymon-rgb) ([#323](https://github.com/everettjf/PocketNT/pull/323)).
- **The virtual mouse**: two taps away from a pointer that rests open what is under the finger.
- **Typing in programs with web pages in them (WebView2)**, and **text from Android's keyboard that waited in the corner of the screen**: fixed by [@juliogiraldo](https://github.com/juliogiraldo) ([#265](https://github.com/everettjf/PocketNT/pull/265), [#267](https://github.com/everettjf/PocketNT/pull/267)), who also
  made Setup's buttons fit on Samsung's phones ([#269](https://github.com/everettjf/PocketNT/pull/269)), the menu open right after Setup ([#266](https://github.com/everettjf/PocketNT/pull/266)), and shared memory safer ([#268](https://github.com/everettjf/PocketNT/pull/268)).
- **Start stays open** when it is tapped in the first seconds after Windows starts. The desktop's icons, which appear a moment later, closed it.
- **Start's search** finds programs when Android's keyboard adds a space after the word, and with every region.
- **Files are found faster**: opening and closing one takes a fifth to a third less time. By [@felix021](https://github.com/felix021) ([#279](https://github.com/everettjf/PocketNT/pull/279)).
- **x64 programs that change their own code**, as many with a compiler inside do, run at full speed.
- **Memory that programs say they can do without** goes back to Android when it runs short, by [@BaranBey1331](https://github.com/BaranBey1331) ([#334](https://github.com/everettjf/PocketNT/pull/334)), who also made the log clearer about processes that Windows
  must not lose ([#318](https://github.com/everettjf/PocketNT/pull/318)).
- **Services have a session of their own**, as on Windows. By [@JamieJiami](https://github.com/JamieJiami) ([#249](https://github.com/everettjf/PocketNT/pull/249)). Those that programs installed start by themselves.
- **32-bit programs** hand open files to the programs they start. The 32-bit part of Windows can be added from every window ([#251](https://github.com/everettjf/PocketNT/issues/251)).
- Programs that list devices, ask who is at the other end of a connection, wait for the network to change, or ask whether there is one get Windows' answers. `netstat -o`
  works. Before, some asked again and again, and kept a processor busy.
- Fewer broken pictures in games that write to buffers from the GPU, by [@voersumohaymon-rgb](https://github.com/voersumohaymon-rgb) ([#329](https://github.com/everettjf/PocketNT/pull/329)). Programs whose manifest names Windows 10 with a prefix see it, by
  [@akhandagrwl-29](https://github.com/akhandagrwl-29) ([#336](https://github.com/everettjf/PocketNT/pull/336)). The disk has a test, by [@voersumohaymon-rgb](https://github.com/voersumohaymon-rgb) ([#326](https://github.com/everettjf/PocketNT/pull/326)), and so do the counters of programs ([#324](https://github.com/everettjf/PocketNT/pull/324)).
- A step towards OpenGL, which programs cannot use yet: shaders for OpenGL 3.2 are translated, and `pntgl --gl32` draws with one. By [@BaranBey1331](https://github.com/BaranBey1331)
  ([#333](https://github.com/everettjf/PocketNT/pull/333)).
- **The first benchmark**: how fast ARM64, x64 and 32-bit programs run is in the [documentation](docs/development.md#how-fast-it-is).

A Windows that is installed already keeps running. *Install Windows again* brings it what is new among its files: the signatures, the .NET Framework for x64 and the
parts that .NET 10's installer needs.

## 0.2.5

- **32-bit programs (x86) run**, with the translator that comes with Windows, and so do the many installers that are 32-bit programs: tried with
  Firefox, 7-Zip, Notepad++, WinMerge, VLC, SumatraPDF, PuTTY, MPC-HC, Python and Microsoft's Visual C++ libraries
  ([#151](https://github.com/everettjf/PocketNT/issues/151), [#177](https://github.com/everettjf/PocketNT/issues/177)). They have Direct3D on the phone's GPU, sound and the network.
- **Windows' 32-bit part comes with Windows**, and takes 1.1 GB. A Windows that is installed already gets it after the update: by itself if Windows' image is still on
  the phone, else PocketNT asks first, since it downloads about 3.5 GB.
- **Android 10 and 11**: PocketNT no longer needs Android 12. We have no phone with these versions, so please tell us how it goes. The GPU's driver is
  often older there, and what it cannot do is drawn by the processor.
- **Disc images (.iso)**: opening one puts it into drive E:, as on Windows, and *Eject* takes it out. It needs hardly any space: files are read from the image, and
  only what runs as a program is copied first. With code by [@BaranBey1331](https://github.com/BaranBey1331) ([#124](https://github.com/everettjf/PocketNT/issues/124), [#125](https://github.com/everettjf/PocketNT/pull/125)). USB drives for CD and DVD are not supported yet.
- **Unity games no longer freeze after a few frames** ([#202](https://github.com/everettjf/PocketNT/issues/202)), nor other programs that wait until Direct3D takes the next frame. Tried with Daggerfall Unity.
- **Games that turn the view with the mouse** hear how far it went (raw input).
- **Games can keep the mouse inside their window**, with the virtual mouse and with *Mouse and trackpad for Windows only*. By
  [@voersumohaymon-rgb](https://github.com/voersumohaymon-rgb) ([#233](https://github.com/everettjf/PocketNT/pull/233)).
- **Launchers with a picture as their window** no longer turn into a white rectangle ([#229](https://github.com/everettjf/PocketNT/issues/229)). By
  [@voersumohaymon-rgb](https://github.com/voersumohaymon-rgb) ([#232](https://github.com/everettjf/PocketNT/pull/232)).
- **MoreLogin starts**, and so may other programs with Chromium's older sandbox ([#197](https://github.com/everettjf/PocketNT/issues/197)): processes say how trusted they are.
- **The console's text no longer repeats or garbles when it scrolls** in the programs that scroll a picture in memory ([#220](https://github.com/everettjf/PocketNT/issues/220)). With code by [@voersumohaymon-rgb](https://github.com/voersumohaymon-rgb) ([#222](https://github.com/everettjf/PocketNT/pull/222)).
- **Java programs, such as HMCL, no longer end as they start** ([#223](https://github.com/everettjf/PocketNT/issues/223)): Windows' own libraries ask the processor for something
  that Android refuses, and now they get Windows' answer. Java also hears of the processors' caches, and its windows close. Tried with OpenJDK 25. By [@voersumohaymon-rgb](https://github.com/voersumohaymon-rgb) ([#225](https://github.com/everettjf/PocketNT/pull/225)).
- **The desktop can have the shape of a PC's screen**: *Display*, *Shape of the desktop*, 16:9, 16:10 or 4:3 ([#224](https://github.com/everettjf/PocketNT/issues/224)). By
  [@voersumohaymon-rgb](https://github.com/voersumohaymon-rgb) ([#226](https://github.com/everettjf/PocketNT/pull/226)).
- **Task Manager shows how busy the processor is**, in all and for each program ([#13](https://github.com/everettjf/PocketNT/issues/13)), and the sizes of its caches.
- **Programs with web pages in them (WebView2) work**: such as those that log in with one. **Roblox Studio** installs, starts and shows its login; what
  comes after needs an account, and we have not tried it. Programs that ask whether x64 runs here hear that it does.
- **Programs that start with Windows do**, as they asked in the registry (`Run`), unless Task Manager has them turned off, and while Android has room for their
  processes.
- **WinRust, a desktop of its own, installs and runs**: taskbar, Start and file manager. Its file search needs the Task Scheduler, which PocketNT does not have yet.
- **Programs choose how they follow the screen's scale** while they run, as many do. It was refused above 100 %.
- **Run without administrator rights**, in the menu of every program: some refuse to run as an administrator, which the account here is. Programs can
  start others like that too.
- **The handle at the left edge is gone while the taskbar is there**: its button with three lines opens the same menu. Under a program with the whole screen, or
  another taskbar, the handle comes back, at the very edge, clear of the camera, and pale.
- **The pointer of the virtual mouse is larger**: it was hard to see on tablets.
- **Quick taps on text** in Task Manager, the Control Panel and other programs of that kind are no longer lost ([#228](https://github.com/everettjf/PocketNT/issues/228)). By [@voersumohaymon-rgb](https://github.com/voersumohaymon-rgb) ([#231](https://github.com/everettjf/PocketNT/pull/231)).
- **A drive can be opened as a whole**: the list of all its files and the journal of what changed, which quick searches and programs that show what fills a disk ask for.
- Programs that ask Windows for its displays (`QueryDisplayConfig`) get an answer on 26H2 too.
- **.NET programs for any processor have the network** also after the 32-bit part came: their encrypted connections failed.
- Folders list `.` and `..` first. Installers that count on it copied files to where they do not belong.
- **A light theme** for the app, Start and the taskbar: *Display*, *Theme*. It follows Android unless you choose one. By [@asidko](https://github.com/asidko) ([#217](https://github.com/everettjf/PocketNT/pull/217)).
- **The app in 20 more languages** ([#130](https://github.com/everettjf/PocketNT/issues/130)): Bengali, Czech, Dutch, Filipino, French, German, Hindi, Indonesian, Italian, Japanese, Korean, Malay, Polish, Portuguese, Romanian,
  Russian, Thai, Traditional Chinese, Ukrainian and Vietnamese. We do not speak all of them: please tell us what sounds wrong.
- **The app in Turkish** ([#204](https://github.com/everettjf/PocketNT/issues/204)). By [@BaranBey1331](https://github.com/BaranBey1331) ([#205](https://github.com/everettjf/PocketNT/pull/205)).
- **Programs start faster**: the registry compares names without copying them. By [@voersumohaymon-rgb](https://github.com/voersumohaymon-rgb) ([#211](https://github.com/everettjf/PocketNT/pull/211)).
- **Take out the program** brings the whole program, also what is beside its folder `bin`, and opens Squirrel's installers. For those made
  with Inno Setup it says why nothing can be taken out. By [@voersumohaymon-rgb](https://github.com/voersumohaymon-rgb) ([#212](https://github.com/everettjf/PocketNT/pull/212), [#201](https://github.com/everettjf/PocketNT/pull/201)).
- **Installers (.msi) with parts for 32-bit programs**, such as that of Node.js, can go on. By [@voersumohaymon-rgb](https://github.com/voersumohaymon-rgb) ([#218](https://github.com/everettjf/PocketNT/pull/218)).
- **When a DLL is missing, PocketNT says which one**, by [@voersumohaymon-rgb](https://github.com/voersumohaymon-rgb) ([#213](https://github.com/everettjf/PocketNT/pull/213)), and the log names it and the place of an exception, by
  [@BaranBey1331](https://github.com/BaranBey1331) ([#210](https://github.com/everettjf/PocketNT/pull/210)).
- Direct3D 11 programs with very many queries, or with one that is never ended, no longer freeze. By [@voersumohaymon-rgb](https://github.com/voersumohaymon-rgb) ([#203](https://github.com/everettjf/PocketNT/pull/203)).
- The GPU's process keeps the pipelines it made for the next start, and chooses memory faster on Samsung's Xclipse. By [@BaranBey1331](https://github.com/BaranBey1331) ([#216](https://github.com/everettjf/PocketNT/pull/216)).
- First steps for Vulkan and OpenGL, which programs cannot use yet: a Windows program draws a triangle with Vulkan and makes buffers, images and fences,
  and `pntgl` draws one with OpenGL ES. By [@BaranBey1331](https://github.com/BaranBey1331) ([#206](https://github.com/everettjf/PocketNT/pull/206), [#207](https://github.com/everettjf/PocketNT/pull/207), [#185](https://github.com/everettjf/PocketNT/pull/185)).

## 0.2.3

- **Faster on phones without ARMv8.1's atomic instructions**, such as those with a Snapdragon 680 or 685. Windows uses these instructions
  everywhere, and each one was a detour through the kernel. Now PocketNT puts code of its own in their place: taking a lock of Windows is about 40
  times faster in our measurement, which hides the instructions on a Pixel ([#154](https://github.com/everettjf/PocketNT/issues/154)). The first start after the update takes longer.
- **Installers (.msi) that said "Installation directory must be on a local hard drive"** go on ([#189](https://github.com/everettjf/PocketNT/issues/189)). The check was a 32-bit library inside the
  package, also in packages for x64 and ARM64.
- **Icons in Start** are no longer black where they should be transparent, on screens with a scale such as 125 %.
- **Services, and other consoles of Windows' administration**, no longer end when the properties of an entry are closed.
- **White or garbled pages in Edge on phones with a Mali GPU** ([#148](https://github.com/everettjf/PocketNT/issues/148), [#182](https://github.com/everettjf/PocketNT/issues/182)): pictures are now kept without the compression that we
  suspect in older drivers (before r44). We have no such phone and could not try it there: please tell us.
- **Edge has no thick black borders** any more after its window was resized ([#43](https://github.com/everettjf/PocketNT/issues/43)).
- **The desktop's icons no longer lie on top of the windows**, and take their clicks. It happened now and then, when the desktop was started twice.
- x64 programs hear that the processor is x64, as on Windows. Some installers took it for a 32-bit one. By
  [@voersumohaymon-rgb](https://github.com/voersumohaymon-rgb) ([#198](https://github.com/everettjf/PocketNT/pull/198)).
- Fixes for the readers of Windows' image and of discs, by [@voersumohaymon-rgb](https://github.com/voersumohaymon-rgb) ([#193](https://github.com/everettjf/PocketNT/pull/193)), and for the Arabic texts, by
  [@Alihkhawaher](https://github.com/Alihkhawaher) ([#192](https://github.com/everettjf/PocketNT/pull/192)): one of them ended the app when a wrong file was chosen.
- **The virtual mouse's buttons are easier to fold**: a round button with an arrow does it, where there were only small dots. *Mouse buttons* in the menu
  hides them altogether, for those who use only the gestures.
- The handle of the menu keeps clear of a camera at the left edge. By [@felix021](https://github.com/felix021) ([#186](https://github.com/everettjf/PocketNT/pull/186)).
- Direct3D 11 programs that read a buffer from its middle draw right on Adreno GPUs such as the 750. By
  [@felix021](https://github.com/felix021) ([#188](https://github.com/everettjf/PocketNT/pull/188)).
- The log says when a program's process disappeared without a word, instead of giving it an error code only. By
  [@felix021](https://github.com/felix021) ([#187](https://github.com/everettjf/PocketNT/pull/187)).
- A program that crashes leaves in the log where it was, and the log no longer fills with the same line again and again.
- `pntvk --triangle` draws a first triangle with Vulkan, as a test. By [@BaranBey1331](https://github.com/BaranBey1331) ([#164](https://github.com/everettjf/PocketNT/pull/164)).

## 0.2.2

- **Updates in the app**: when there is a new version, PocketNT shows what is new in it, and in those between. *Update* downloads it and opens
  Android's installer, which asks before it installs. *Later* and *Skip this version* are there as before. Google Play Protect may offer to scan
  the new version first.
- **Take out the program works for more installers**: Firefox's, Helium's and Notepad++'s for ARM64 are tested. The message that a 32-bit program
  cannot run offers it, and when there is more than one program inside, the main one is first in the list. In Start it
  has the name the program gives itself, so Helium is no longer *chrome*. By
  [@BaranBey1331](https://github.com/BaranBey1331) ([#171](https://github.com/everettjf/PocketNT/pull/171)).
- **The virtual mouse takes less room**: its buttons are smaller, can be moved, and fold to one small button. Without them the gestures work: a tap
  with two fingers is the right button, two fingers scroll ([#173](https://github.com/everettjf/PocketNT/issues/173)).
- **Mouse and trackpad for Windows only**: a choice in the menu while one is connected. Android then keeps no gestures and no edges of the
  screen for itself. After an idea and code by [@xuzhunzhi](https://github.com/xuzhunzhi) ([#155](https://github.com/everettjf/PocketNT/pull/155)). Tested with a simulated mouse and trackpad; please
  say how your trackpad does.
- **Keep clear of the camera and the gesture bar**: a choice in *Display*, for phones where they cover a part of the desktop ([#176](https://github.com/everettjf/PocketNT/issues/176)).
- **Which GPU draws** is said in *Display*. Task Manager does not list the GPU, also where Windows is drawn with it ([#75](https://github.com/everettjf/PocketNT/issues/75)).
- **System Properties** opens without an error, and programs learn the name of the workgroup ([#176](https://github.com/everettjf/PocketNT/issues/176)).
- **Better Spanish**, by [@juliogiraldo](https://github.com/juliogiraldo) ([#175](https://github.com/everettjf/PocketNT/pull/175)).
- **A first step to Vulkan for Windows programs**, by [@BaranBey1331](https://github.com/BaranBey1331) ([#135](https://github.com/everettjf/PocketNT/pull/135)). Programs do not use it yet.

## 0.2.1

**Windows stays open, and much of what you wrote for PocketNT is in it.**

Android allows all apps together 32 processes of the kind PocketNT uses, and ends Windows when there are more. That was behind most
reports of a "crash".

- **Fewer processes**: 20 where there were 29 with a video playing in Edge, on the Pixel 10 Pro. More of Windows' services share a process, and
  Edge and Chrome are started as on a phone with little memory: services within the browser, no page in waiting, and tabs that share
  processes. Pages of different sites stay apart as before.
- **.NET's libraries are compiled only while there is room.** This work of the first minutes used to run into whatever you opened. It waits
  now, and after a restart it goes on where it was, instead of from the beginning.
- **Less memory**: leaks in the session are gone, by [@BaranBey1331](https://github.com/BaranBey1331).

**New**

- **A virtual mouse**, by [@yuzi0915](https://github.com/yuzi0915): *Mouse* in the menu turns the screen into a trackpad, with a pointer and buttons.
- **Get programs**, by [@Alihkhawaher](https://github.com/Alihkhawaher): Google Chrome, VLC, Notepad++ and 7-Zip with one tap, from their
  makers' own sites. **Windows features** says what Windows does beside running programs; what is off starts no services.
- **The app in Arabic**, by [@Alihkhawaher](https://github.com/Alihkhawaher). Please say so where a text is wrong.
- **Start**, a second icon among Android's apps, by [@juliogiraldo](https://github.com/juliogiraldo): Windows' programs in a list, and each opens in a window
  of its own without the desktop.
- **Pictures in the clipboard**, by [@villager1314](https://github.com/villager1314): copy one in Android and paste it in Windows, and the other way round. Large
  ones are made smaller, to three million pixels. Programs get a picture in the format they ask for, whichever one it was copied in.
- **Programs inside 32-bit installers**, by [@BaranBey1331](https://github.com/BaranBey1331): when you open one, *Take out the program* unpacks the ARM64 or x64 program in it
  and puts it into Start. 7-Zip is fetched when it is not there.
- **Hardware keyboards**: what is typed is for Windows, also after a button of the app was tapped. Shortcuts no longer go to Android's keyboard
  first, and on Android 17 the Windows key, Alt+Tab and others come to Windows, too. The number pad works
  ([#129](https://github.com/everettjf/PocketNT/issues/129)).
- **Trackpads**: two fingers scroll, and apart or together they zoom, as Ctrl with the wheel does ([#110](https://github.com/everettjf/PocketNT/issues/110)).
- **Icons on the desktop** go where you drag them, and are there again the next time. When their pictures are lost, they come back.
- **The app in Spanish**, and **its language can be chosen in it** (from Android 13 on), by [@juliogiraldo](https://github.com/juliogiraldo).
- **An upright desktop**, by [@BaranBey1331](https://github.com/BaranBey1331): *Display* → *Turn the desktop with the phone*.

**Fixed**

- **Edge shows PDF files** ([#112](https://github.com/everettjf/PocketNT/issues/112)). Its viewer keeps blocks of 64 GB of addresses, not memory, for
  itself, and most phones have 512 GB of them. A page's sandbox and PocketNT itself left too little.
- The processor's cycle counter runs at the speed that the cycles of threads and processes are counted in.
- A window gets no smaller than its program allows: Task Manager could be on the taskbar with a window of no size. A program in a window of
  its own no longer changes the size of the desktop behind it. Both by [@juliogiraldo](https://github.com/juliogiraldo).
- Direct3D programs with smoothed edges (MSAA) no longer make a new picture for every frame. Trace sessions are remembered from their start to their
  end, sockets for IPv6 take IPv4 addresses, and files and processes answer a few more questions. By [@BaranBey1331](https://github.com/BaranBey1331).
- Where the address of Windows' shared page is only kept by the system, as may be on Huawei's tablets, PocketNT takes it. Otherwise the log now says what is
  there ([#111](https://github.com/everettjf/PocketNT/issues/111)). Not tried on such a tablet yet.

For developers: readers for ISO 9660 and UDF discs, the first part of USB drives for CD and DVD
([#124](https://github.com/everettjf/PocketNT/issues/124)), and groundwork for Vulkan, both by [@BaranBey1331](https://github.com/BaranBey1331).
Nothing uses them yet.

## 0.2.0

**Programs for Intel and AMD processors (x64) run.**

Until now PocketNT ran ARM64 programs only. Windows 11 for Arm brings a translator for x64 programs, Prism, and PocketNT can
run it now. It is part of the Windows you have already installed: update the app, and start an x64 program like any other.

- **Tried so far**: LibreOffice, Audacity 4, Obsidian, qBittorrent, XnView MP, RetroArch, ScummVM, Chocolate Doom, MPC-HC, FFmpeg, 7-Zip,
  Notepad++, PuTTY, Node.js, Python, Git, and PowerShell 7 with .NET, all in their x64 versions. 7-Zip's benchmark reaches 80 % of
  what its ARM64 version does on the same phone.
- **Direct3D 11 on the phone's GPU, and sound**, work for x64 programs too.
- **Windows' own DLLs stay ARM64 code** in these programs. Only the program's own code is translated.
- An ARM64 program can start an x64 one, and the other way round.
- Where a program has an ARM64 version, that is still the better one: it starts faster.

**Not supported: 32-bit programs (x86).** Many 64-bit programs come in a 32-bit installer. PocketNT says so now when you start one;
take the ZIP, portable or MSI download then.

**More programs**

Ten more ARM64 programs were tried: Everything, KeePassXC, DB Browser for SQLite, gVim, mpv, OpenTTD, DOSBox-X, Godot, PicView and Zen.
[The list](docs/programs.md) says what to get and what does not work. What they and the x64 ones needed helps others too:

- **LibreOffice is tested in depth**, for ARM64 and x64: texts, sheets with formulas and charts, slides and drawings, saved as
  OpenDocument, Microsoft Office and PDF files and read again.
- **The right keys in games**: programs get the true scan codes of keys, and menus show the keys' names.
- Programs that bring their own fonts see them. Chinese text is no longer hair-thin in some programs.
- Programs that draw text from its outlines get them.
- What a program for the console prints is seen when another program started it.
- Videos and pictures with more than 8 bits per color are shown.
- Programs that cannot be moved in memory start.
- Batch files (.cmd, .bat) open from the desktop, and from programs.
- **The screen no longer freezes when a window is closed, minimized or scrolled** at the moment a timer runs out, as in Task Manager ([#105](https://github.com/everettjf/PocketNT/issues/105)).
- File Explorer opens also when it is the first thing you open, right after Windows has started.
- **From the phone**, by [@villager1314](https://github.com/villager1314): the same text can be copied again after Android has cleared its
  clipboard; programs learn at once when the battery's state changes, and which processors are the fast ones; sound plays also on phones that
  refuse the fast path; and correcting a word while it is being composed no longer drops the rest of it.
- The desktop no longer restarts when a program tells all windows of a changed setting, as LibreOffice does at its start.
- Programs with WPF windows no longer end with an error now and then when they are closed.
- Programs learn that Windows' H.264 decoder is not available, instead of trying it in vain. Those with a decoder of their own use that.

This is new, and we have one phone, a Pixel 10 Pro: if you have another, please
[tell us](https://github.com/everettjf/PocketNT/issues/new/choose) which programs and games work and which do not.

## 0.1.9

Files open, and Windows is more stable.

**Files, pictures and videos**, by [@Alihkhawaher](https://github.com/Alihkhawaher)

- **Files open**: a double tap on a video, a song, a picture, a page or a PDF opens it, in VLC, Chrome, Notepad++ or what else is
  installed, and in an Android app when nothing here can. Before, videos gave an error and a picture was sent to a printer that is
  not there. Web addresses open in Edge.
- **A picture viewer**: the folder's pictures one after another, by swiping, with the arrows or the keys; a double tap enlarges.
- **Open with** works, and can remember the program for a type.
- **The screen stays on while a video plays**, as long as PocketNT is in front. *Keep the screen on* in the menu does the same for
  as long as you like.
- **The menu is easier to find**: a button in the taskbar opens it, and the handle at the left edge is larger.
- *Set as desktop background* and *Personalize* change the picture of the desktop.
- What a program registers for the user only, such as file types, is seen. When the desktop's process ends, it comes back by itself.
- The phone's keyboard comes in Start only when its search box is tapped. It covered the menu of the power button.

**Display**, by [@delusional-png](https://github.com/delusional-png)

- **Display** in the menu sets how large Windows shows everything, from 100 to 350 %.
- The picture is sharp where a pixel of Windows is a pixel of the phone, and scrolling follows the finger in finer steps.

**Fixed**

- **A cause of Edge and other large programs closing at random is gone.** When several of their threads started at the same moment,
  they could break a table that all programs share.
- **"The remote procedure call failed" (0x800706BF).** Windows' central service, RPCSS, could crash when a program ended in the
  middle of a call, and everything that needs it failed from then on. A program that was ended could also stop all of Windows.
- **Programs for Intel and AMD processors get a clear message**, instead of "not a valid application". Many installers that have ARM64 in
  their name are such programs themselves; the message says what to do then.
- **Japanese text is no longer boxes**, by [@motookofuji-beep](https://github.com/motookofuji-beep): fonts are found whatever the case of
  their file's name.
- Programs that read performance counters get values, where they crashed or saw nothing. Task Manager shows the processors' speed and
  all processes; its use of the CPU in percent still stays at 0.
- Reading what processes use costs less, by [@BaranBey1331](https://github.com/BaranBey1331).

## 0.1.8

Windows stays open.

**Fixed**

- **Android ends Windows less often.** Android allows all apps together 32 processes of the kind PocketNT uses and ends the oldest
  when there are more, which was Windows itself, often soon after Edge was opened and with plenty of free memory. Windows'
  services share processes now: with Edge open there are 24 where there were 36. Many programs or tabs at once can still
  reach the limit; the message then says what helps.
- **The blue box without text has its text**: Windows' own message "This app can't run on your PC", which comes for
  programs that are not for ARM64. Text that other programs draw in the same way appears too.
- Choosing a file from the trash as the Windows image no longer crashes the app.

**What programs are told**, by [@BaranBey1331](https://github.com/BaranBey1331)

- Sockets have timeouts, linger and error codes as on Windows; jobs know the processor time and the data their
  processes used; more questions about processes, threads, memory and window classes have answers.
- Reports count a missing system call once, however often it was called, so more of the log's important lines fit.

## 0.1.7

- **Windows keeps the user's own folder**, by [@Alihkhawaher](https://github.com/Alihkhawaher). After a program such as Edge had loaded
  the profile, Windows went on with a temporary one: File Explorer said that `C:\Users\TEMP\Desktop` is unavailable, and what
  programs saved could be lost. A Windows that has it is put right at its next start, with what programs have saved in the temporary
  folders.
- **Smoother windows**, by [@BaranBey1331](https://github.com/BaranBey1331): transparent windows are put together about three times as
  fast, and the time that takes counts towards the next picture instead of delaying it.

## 0.1.6

- **The log is a file now**: *Help and feedback* → *Report a problem* saves it in `Download/PocketNT`, to attach to an issue or to share.
  It has the whole logs of the last three starts of Windows with the time of each line, so a crash is still in it after Windows
  was started again.
- For developers: GitHub installs Windows and runs the guest tests for every pull request.

## 0.1.5

More phones reach the desktop, and what users of PocketNT wrote for it.

**Fixed**

- **The desktop appears on phones with older processors**, such as the Snapdragon 680 (SM6225): ARMv8.0, with Cortex-A53, A57,
  A72 or A73. Windows 11 uses instructions that came with ARMv8.1, and they stopped it without a word. PocketNT does their
  work there now, which is slower than on newer phones. We have no such phone: it was tried on a Pixel that does without
  them.
- **When the phone's storage was full once**, Windows forgot every later change to its registry, also after there was space
  again: settings and installed programs did not stay. That no longer happens, and a registry that has it already is mended
  at the next start.

**Google Chrome and video**, by [@Alihkhawaher](https://github.com/Alihkhawaher)

- Google Chrome starts maximized, and on processors before ARMv8.3 JavaScript no longer crashes. Without a GPU it drew one
  picture in two seconds; now a composed frame gives its place in the queue back.
- Video is smoother: programs find the display through DXGI and are told when its next picture begins, and windows are put
  together beside the program that draws.
- VLC shows its picture as it comes: the GPU driver speaks Direct3D 11.1 and has the video interface, which video players ask
  for. It decodes no video yet, so they do that on the processor. VLC's window opens to the size of the video.
- The taskbar goes away while a program fills the whole screen, as a video in full screen does.
- Programs made with Qt, VLC among them, no longer show half-size letters with wide gaps.
- Programs read the performance counter from the processor, without a system call.
- The keyboard has more time to come by itself after a tap on a text field, for slower phones.
- The services for printing and for finding devices on the network start. Windows' printers are not there yet.

**Touch**, by [@delusional-png](https://github.com/delusional-png)

- Three and four fingers do what they do on a Windows touchpad: all windows, the desktop, the next window, a window to one side
  ([list](docs/use.md)). Android's own gestures with three fingers have to be off for that.

**For programs and reports**, by [@BaranBey1331](https://github.com/BaranBey1331)

- Threads keep their names, and more of what .NET, Electron and tools for measuring ask Windows and the processor is answered.
- A report keeps the lines about errors from the middle of a long log.

## 0.1.4

The GPU of more phones. Until now Direct3D 11 was drawn by the GPU only on phones with a PowerVR like the Pixel 10's; on others the
processor drew everything.

- **Adreno** (Snapdragon), by [@yuzi0915](https://github.com/yuzi0915), who tried it on an Adreno 840.
- **Xclipse** (Exynos 2200 and later). [@BaranBey1331](https://github.com/BaranBey1331) and
  [@zmxnpquryet-gif](https://github.com/zmxnpquryet-gif) found out what these drivers need, on an Xclipse 940.
- **Mali**, on new phones and old ones.
- **Phones whose driver has only Vulkan 1.1**, by [@Alihkhawaher](https://github.com/Alihkhawaher), who tried it on a Mali-G76.
- Text is sharp on these phones too, since Windows draws at the DPI of the screen where the GPU can be used.
- If pictures are wrong with the GPU: *Help and feedback* → *Pictures wrong? Draw without the GPU*. Please also report it there.

We have none of these phones. What they need was tried on a Pixel that does without the same things, where all 41 test
scenes look as they should; whether each phone's own driver does its part, only its users can tell. The app checks the
GPU before it uses it, and the processor still draws where the check fails.

## 0.1.3

The current Windows, more programs, sharp text, and less waiting.

**Programs**

- **[A list of programs that work](docs/programs.md)**, with where to get each and how to install it. 19 of them are started or used
  with every version from now on. New are Firefox, Visual Studio Code, LibreOffice, Paint.NET, HandBrake, VLC, SumatraPDF,
  WinMerge, Git, Node.js with npm, Python, PowerShell 7, Neovim, Edit and ImageMagick.
- What they needed:
  - programs that other programs start are told Windows 10 as well, and what their manifests say of Windows versions they know;
  - programs that bring a newer copy of Windows' core messaging library, such as Firefox, start;
  - installers that ask the registry for the processor find `ARM64`, and choose the right files;
  - a program can open another that has just ended, as Git does;
  - sockets sort addresses and say which there are, so that Windows' own HTTP and certificate checks work;
  - window stations and desktops of a program's own;
  - Windows' colour profiles are installed. A Windows that is there already gets them with *Install Windows again*; without them,
    Paint.NET does not start;
  - files can have a second name (hard links); Android does not let apps make them, so there it is a copy.
- Installers take less time in folders with thousands of files.

**Windows**

- **Windows 11 26H2** (build 26300.10251) is what the app installs now, in English or Simplified Chinese. 24H2 is no longer offered
  or tested. One that is installed goes on working, and *Install Windows again* replaces it with 26H2: files in Documents, on the
  desktop and in the other folders of the user stay, programs have to be installed again. If the file of 24H2 is still in
  Download/PocketNT, you can delete it.
- Programs are told the version of the Windows that is installed.

**On the phone**

- **Sharp text.** Windows draws at the DPI of the phone's screen, in the steps it has itself (175 % on a Pixel 10 Pro), and a
  pixel of its is one of the screen. Before, the app enlarged a picture of 96 DPI. Programs that do not
  know about DPI draw at it as well, as far as Windows does it for them; their own pictures and distances stay small.
  Without a GPU that fits, everything stays at 96 DPI, as the processor has to draw every pixel.
- **The keyboard comes by itself in Edge** and other programs that draw their own caret: PocketNT looks for it in the picture
  after a tap. It goes again when the caret does.
- **PowerShell starts in 2 seconds** on a Pixel 10 Pro instead of 9, and other .NET programs start faster too. Windows has the
  libraries of .NET compiled for the phone's processor once after its setup; PocketNT now lets it do that. It
  happens in the background, behind everything else, some minutes after the desktop first came, and takes 220 MB.
- **Less power** while nothing happens, and much less while the desktop is not on the screen.
- **Edge ends when its last window closes**, instead of leaving some forty processes in memory.
- Programs that ask to run behind the others (idle and below normal priority) do.

**Fixed**

- On **Android 12** the app closed by itself when Windows was to start. The build now checks that the app calls
  nothing that Android 12 does not have.
- On phones with **Linux 4.14 to 4.16** (many with Android 12) no program could start, with `status 0xc0000145,
  parameters ffffffffc0000017` in PocketNT's log.
- The app could close by itself when a finger was already down as the desktop appeared (reported on a Xiaomi 14).
- A program, or all of them, could stop for good when a process ended at the wrong moment. A lock that processes share was taken
  and its holder noted in two steps; whoever was killed in between left it locked by nobody.
- A program could now and then hang, and hold up all others, when two of its threads closed the same shared object.
- When a program closed a pipe or socket that it was still reading from, the end of that request could be written into memory
  that was in use for something else by then.
- Programs with a current .NET crashed now and then while it cleaned up memory.
- A program that shows an animation through DirectComposition could stop for good.
- Edge's window could have black sides, and translucent windows had a yellow tint.

**Tests**

- They can run as on a phone with an older Linux (`OLD_LINUX=1 scripts/test_device.sh`), run a program at 200 %, tap into a field
  whose caret the program draws, and see a crash of the program itself.
- Installed and tested on a third Android: version 12, in an emulator.

## 0.1.2

For those who could not install it, and so that what works stays that way.

- **Android 11 and older** said "There was a problem parsing the package" and no more. Now the app can be installed there, and
  says that it needs Android 12. Windows still needs Android 12 or later.
- Installed and tested on a second Android: version 15, in an emulator, without a GPU that PocketNT can use. Windows installs
  and starts, and Edge runs, drawn by the processor.
- The tests now watch the app itself: starting Windows, programs in windows of their own, whether Edge stays open, starting
  without the GPU, and starting again after Windows was killed. Faults of the kernel in any program make them fail.
- The report says more clearly why a GPU does not fit.

## 0.1.1

For other phones than the one PocketNT was made on: it says what is wrong, and helps to report it.

- **A GPU that does not fit is no obstacle.** The app tries the phone's GPU before Windows starts. If the driver lacks something,
  crashes or hangs, the processor draws instead, and the app says so once. The desktop and ordinary programs work as before;
  programs that use Direct3D are slower.
- **A report about the phone.** *Report a problem* shows what a report says: phone, GPU, how Windows started and ended, and the
  log, without the names of your files. It goes nowhere until you copy or share it.
- **Reasons instead of a blank screen.** When Windows does not start, stops, or takes very long, the app says why as far as it
  knows. A phone with 16 KB memory pages, on which Windows cannot run, is told before the download.
- **New versions.** Once a day the app asks GitHub whether there is one, and leads to the download. This can be turned off in
  *Help and feedback*.
- The taskbar and the desktop keep clear of the screen's round corners.
- The start animation is half as big and stays until the taskbar is there. The setup is blue.
- Fixed: Microsoft Edge could close by itself a few seconds after it started, and was missing from Start.
- Fixed: the desktop stayed black after going back from *Install Windows again*.

## 0.1.0

The first public version.

- **Windows programs on Android, natively.** A user-mode NT kernel runs unmodified ARM64 programs and Microsoft's own DLLs in
  ordinary Android processes: no virtual machine, no translation, no JIT.
- **Setup on the phone.** The app downloads Windows 11 Pro 24H2 for Arm from Microsoft, in English or Simplified Chinese, checks
  it and installs it. Interrupted downloads go on where they stopped. Windows can be installed again without losing your files.
- **A desktop.** Explorer's icons and folder windows, with PocketNT's own Start menu, taskbar, window switcher and
  notifications.
- **Programs.** Notepad, Registry Editor, Task Manager, 7-Zip, Notepad++, PuTTY, Microsoft Edge, PowerShell, .NET Framework
  programs, MSI packages.
- **Graphics and sound.** Direct3D 11 on the phone's GPU through Vulkan; Direct2D, DirectWrite, Direct3D 9 and 12; sound in and
  out.
- **Made for a phone.** Touch, the on-screen keyboard, programs as Android windows of their own, the phone's files as drive D:.
- The app is in English and Simplified Chinese. Its help menu leads to Discord, Telegram and the list of issues.

[Known limits](docs/roadmap.md#known-limits)
