# Install

PocketNT needs nothing but the phone: no computer, no adb, no root.

## What you need

- An **arm64 phone or tablet with Android 12 or later**. Android's settings say which version it is, under *About phone*.
- About **13 GB of free space**. The download is 6.4 GB of it.
- A **license for Windows 11**.

Phones with memory pages of 16 KB cannot run Windows; the app says so when it starts. The graphics are drawn with the phone's GPU if it
fits, and with the processor if not. The app finds out by itself.

The app contains no Windows files. It gets them from Microsoft.

## Step by step

1. Download the APK from the [releases](https://github.com/everettjf/PocketNT/releases) and open it on the phone.
   Android asks first whether your browser may install apps.
2. Choose the language of Windows, English, Simplified Chinese or Arabic, and accept Microsoft's terms.
3. Tap *Download and install*. The app downloads Windows from Microsoft's server, checks it and installs it. You can
   use other apps meanwhile, and a download that was interrupted goes on where it stopped.

If you would rather download on a computer, *Copy link* has the address, and *Choose file* takes the file.
[The Windows image](windows-image.md) has the details.

The first start of the desktop takes longer, since Windows creates its accounts then.

## Afterwards

- [How to use it](use.md): touch, keyboard, files, windows of their own
- [Programs that work](programs.md), and how to install each. The website has [a list to search](https://pocketnt.com/software)
- Take a program's ARM64 version where there is one, else the x64 one. 32-bit programs do not run

## Update

Install the new APK over the old one. Windows, your programs and your files stay. The [changelog](../CHANGELOG.md) says when something new
needs *Install Windows again*.

## If it does not work

*Help and feedback* → *Report a problem* → *Save and open GitHub* puts a log into the phone's `Download/PocketNT` folder and opens the page for
a new [issue](https://github.com/everettjf/PocketNT/issues/new/choose): attach the file there. PocketNT is developed on one phone, a Pixel 10 Pro, so reports from others help most.
Nothing is sent by itself.
