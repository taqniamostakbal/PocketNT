# Contributing

Thank you for helping. The most useful things right now:

- **Try it on your phone** and [report](https://github.com/everettjf/PocketNT/issues/new/choose) how far it gets, above all on phones
  with an Adreno or Mali GPU.
- **Report a program** that does not work. Attach the log file: *Help and feedback* → *Report a problem* saves it.
- **Fix something** from the [known limits](docs/roadmap.md#known-limits) or the roadmap. For anything large, open an issue first, so
  that nobody works for nothing.

## The clean room

PocketNT contains no Microsoft code, and it has to stay that way. Contributions may be based on:

- public documentation, public headers and the structure layouts in public symbols;
- what programs ask for at run time, seen from the outside: system calls, their arguments and results.

They may not be based on leaked source code, on decompiled Microsoft code, or on code of other projects whose license does not
allow it. If you have seen Windows source code, please do not work on the parts it covers.

Never commit files of Windows or of other people's programs, not even for a test.

## What fits

- ARM64 programs run natively, x64 and 32-bit (x86) ones with the translator that comes with Windows. No translator of our own.
- One version of Windows at a time, which is [tested as a whole](docs/windows-image.md).
- Code, comments and documents are in English. The app's texts are also in 24 other languages. If you change
  one and do not speak the other languages, say so in the pull request. A new text needs its Simplified Chinese; the other languages can
  wait, and show it in English until then.

## Building and testing

[docs/development.md](docs/development.md) has the steps. Before a pull request, run on a device:

```bash
./scripts/test_device.sh
```

```bash
./scripts/test_apps.sh
```

For every pull request GitHub builds the app, installs Windows 11 on an ARM64 computer and runs those guest tests that need no
phone, also as on an older processor and an older Linux. The app it built can be downloaded from the run (*PocketNT-debug*). The
first time, a maintainer has to allow the run.

A fix comes with a test where that is possible: a script in `tests/guest` with its expected output, which must not depend on
the language of Windows. Follow the style of the code around yours. Comments say why, not what.

By contributing you agree that your work is under the project's license, [GPL-3.0](LICENSE).

## Being together

Be kind and to the point. Criticize code, not people. Harassment is not tolerated; the maintainer removes it, and those who
keep at it.
