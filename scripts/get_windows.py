#!/usr/bin/env python3
"""Downloads the Windows image the app uses from Microsoft and checks it.

    scripts/get_windows.py en|zh|ar FILE

The address and the hash are read from WindowsImage.java, so there is one list only.
"""
import hashlib
import pathlib
import re
import subprocess
import sys

SOURCE = pathlib.Path(__file__).resolve().parent.parent / "app/src/com/pocketnt/app/WindowsImage.java"

language, out = sys.argv[1:]
text = SOURCE.read_text(encoding="utf-8")
server = re.search(r'SERVER = "([^"]+)"', text)[1]
builds = dict(re.findall(r'(BUILD_\w+) = "([^"]+)"', text))
text = text[text.index("static final WindowsImage[] ALL"):text.index("};", text.index("static final WindowsImage[] ALL"))]
for build, lang, ident, culture, size, sha in re.findall(
        r'new WindowsImage\(\w+, (BUILD_\w+), "(\w+)",\s*"([^"]+)",\s*"([^"]+)",\s*(\d+)L,\s*"(\w{64})"', text):
    if lang == language:
        break
else:
    sys.exit(f"{SOURCE.name} has no image in {language!r}")
subprocess.run(["curl", "-fsS", "--retry", "5", "--retry-all-errors", "-C", "-", "-A", "Android", "-o", out,
                f"{server}{ident}/{builds[build]}{culture}.esd"], check=True)
with open(out, "rb") as f:
    got = hashlib.file_digest(f, "sha256").hexdigest()
if got != sha:
    sys.exit(f"{out}: SHA-256 is {got}, not {sha}")
print(f"{out}: {size} bytes, as expected")
