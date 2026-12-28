# Use

## Touch

| You do | Windows gets |
| --- | --- |
| tap | a click |
| long press, or tap with two fingers | a right click |
| one finger moves | scrolling, or a title bar that is dragged |
| long press, then move | a drag with the left button |
| two fingers | zoom, moving the picture, and scrolling |
| three fingers, up or down | all windows, or the desktop |
| three fingers, left or right | the next window, or the one before |
| tap with three fingers | Start |
| four fingers, left or right | the window to that side of the screen |
| four fingers, up or down | the window larger or smaller |
| tap with four fingers | the notification area |

Three and four fingers work while the picture is not zoomed, and only where Android does not take them for itself: many phones
make a screenshot with three. Their settings can turn that off.

The **keyboard** appears when you tap where text goes, in Edge too, with a row for Esc, Tab, Ctrl, Alt and other keys above it.

![File Explorer on a Pixel 10 Pro](../site/static/images/explorer.jpg)

## Mouse

*Mouse* in the menu turns touches on the desktop into a trackpad for a pointer drawn over the picture:

| You do | Windows gets |
| --- | --- |
| one finger moves | the pointer moves, faster the faster the finger goes |
| tap | a click where the pointer is |
| long press | the left button held, to drag |
| two fingers move | the wheel, or a zoom of the view |
| two fingers apart or together | zoom |
| tap with two fingers | the right button |
| tap twice away from a pointer that rests | opens what is under the finger |
| three fingers move | panning the view, when zoomed in |

A small dock holds the left and right buttons and the wheel. The round button with the arrow folds it to one small button;
a tap on that brings it back. Drag either of them to move the dock. *Mouse buttons* in the menu, there
while the mouse is on, hides the dock altogether and shows it again. Hold a button and slide to drag, drag the wheel to
scroll or hold it to scroll further, and tap the wheel for the middle button. It hides while the keyboard is up. An
outside mouse or pen hides the drawn pointer and points for itself. *Mouse* again goes back to touching the desktop
directly; the choice is remembered. While the mouse is on, the three- and four-finger gestures above do not apply.

## Keyboard, mouse and trackpad

What you connect to the phone works in Windows. On a trackpad two fingers scroll, and moving them apart or together zooms, where the program can
do that. Android keeps some shortcuts for itself; from Android 17 on, Win and Alt+Tab come to Windows. A keyboard types with the layout chosen in Android.

*Mouse and trackpad for Windows only* is in the menu while one is connected. Android then keeps no gestures and no edges of the screen for
itself, and the pointer is the one of the virtual mouse. Choose it again to go back. Games that keep the mouse in their window need this; a
finger can still tap outside of it.

## Display

*Display* in the menu has the size of texts and windows, and:

- *Turn the desktop with the phone*, for an upright desktop;
- *Shape of the desktop*: as the screen, or 16:9, 16:10 or 4:3 as on a PC, with black bars beside it;
- the resolution Windows draws in: a lower one makes slow phones and games faster, and is stretched to the screen;
- *Theme*, for the app, Start and the taskbar: as Android is, light or dark. Programs have their own setting;
- *Keep clear of the camera and the gesture bar*, where they cover a part of the desktop;
- a line that says which GPU draws Windows. Task Manager does not list it.

## The menu

The button with three lines in the taskbar opens it. While the taskbar is covered, by a program with the whole screen, say, a pale handle at the left edge does: the keyboard, keeping the screen on, the display, the mouse, a window of
its own, a shortcut, the phone's storage, installing Windows again, the log, the app's language, and help and feedback.

- **Keep the screen on** does so while PocketNT is in front. While a program plays a video the screen stays on by itself.
- **Display** sets how large Windows draws, from 100 to 350 %, once Windows has started again. *Turn the desktop with the phone* gives an upright desktop
  when the phone is held upright.
- **Window of its own** turns a program's window into an Android window, with its own card among the recent apps.
- **Add to Home screen** makes an icon that starts the program that way.
- **App language** is for PocketNT's own menus and messages, from Android 13 on. Windows keeps the language it was installed in.
- **Phone storage** asks Android for access and gives Windows the phone's files as drive D:. Without it, files can be opened in
  PocketNT from other apps, and handed to them with *Open in Android* and *Share with Android* in Explorer's menu.
- **Disc images** (`.iso`): open one in Explorer, and its files are in drive E:. It stays there until you choose *Eject* in the drive's menu or open
  another one. Leave the `.iso` where it is meanwhile. Protected video DVDs do not play.
- **Install Windows again** gives you a new Windows, in another language if you like. What is on the desktop and in Documents,
  Downloads, Pictures, Music and Videos stays; programs and settings go.
- **Help and feedback** → *Report a problem* shows a report about the phone and the last start of Windows. *Save and open GitHub* puts
  it into a text file in the phone's `Download/PocketNT` folder, together with the whole logs of the last three starts, to attach to an
  issue; *Share* hands the file to another app. Names of your files and web addresses are taken out, and nothing is sent by itself.

## Programs

Download programs with Edge, or on the phone, and open them as on a PC. Take the ARM64 version where there is one, else the one for x64.
32-bit programs run too, since 0.2.5. [Programs that work](programs.md) says what to get.

## Start, without the desktop

A second icon among Android's apps, *Start*, lists the programs of Windows as the desktop's Start does, with those pinned there first. A tap opens one in an Android window of its own,
or goes back to the window it has; Windows starts for it if it does not run, and the desktop is not shown. A long press puts the
program on the home screen. The list comes from Start: it is there after the desktop has started once.

## Files

A double tap opens a file in the best program that is installed: videos and music in VLC, pages and PDFs in Chrome, text in Notepad++ or
Notepad, pictures in PocketNT's own viewer. What nothing here opens goes to Android's apps. **Open with** in the menu of a file lists the
programs, and *Always use it* keeps the choice for the type. An installer that registers its own program for a type is respected.

Android's file manager shows Windows' files, too, also while Windows does not run: **PocketNT** is in its menu twice, once with the user's own
folders (`C:\Users\user`) and once with the whole drive C:. Copy, move, rename and delete there as anywhere else; other apps can open and
save files there as well. What is in `C:\Windows` can only be read.

## Start and the taskbar

Start searches: type a program's name, in English or in the language of Windows. Its power button shuts Windows down or restarts it.

![The Start menu](../site/static/images/start.jpg)

Windows keeps running when you leave the app. The notification leads back to it, or turns it off.

## A larger screen, a mouse, a keyboard

The desktop takes the size of its window, also on another display. With a keyboard: Alt+Tab, Ctrl+Shift+Esc, and the Windows key with E,
R, D, M, S, N, Tab and the arrows. Android may keep the Windows key for itself.

![The window switcher](../site/static/images/switcher.jpg)

## New versions

Once a day the app asks GitHub whether there is a new PocketNT. GitHub sees that request like a visit to its website; nothing about you or
the phone is added to it. *Help and feedback* → *Check for a new version* turns it off.

## Security

Programs run with the rights of the Android app that hosts them, and nothing more. Inside, PocketNT does not enforce Windows' own
boundaries: file permissions, restricted tokens and app containers are kept but not checked. A browser's sandbox starts, but protects
less than it does on Windows. Do not use PocketNT to open what you do not trust.
