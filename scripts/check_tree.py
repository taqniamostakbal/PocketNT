#!/usr/bin/env python3
"""Checks what needs no build: nothing of Windows is in the repository, and the app's translations fit its texts."""
import pathlib
import re
import subprocess
import sys
import xml.etree.ElementTree as ET

ROOT = pathlib.Path(__file__).resolve().parent.parent
LARGEST = 3_000_000
# How files begin that do not belong here: programs and DLLs, Windows images, registry hives, cabinets and MSIs.
MAGIC = {b"MZ": "a Windows program", b"MSWIM\0\0\0": "a Windows image", b"WLPWM\0\0\0": "a Windows image",
         b"regf": "a registry hive", b"MSCF": "a cabinet", b"\xd0\xcf\x11\xe0": "an MSI or Office file",
         b"\x7fELF": "a built program"}

bad = []
for name in subprocess.run(["git", "ls-files", "-z"], cwd=ROOT, capture_output=True, check=True).stdout.decode().split("\0"):
    path = ROOT / name
    if not name or path.is_symlink() or not path.is_file():
        continue
    with open(path, "rb") as f:
        head = f.read(8)
    bad += [f"{name}: is {what}" for magic, what in MAGIC.items() if head.startswith(magic)]
    if path.stat().st_size > LARGEST:
        bad.append(f"{name}: {path.stat().st_size} bytes, more than {LARGEST}")


def strings(folder):
    """Name: the placeholders in it, for each text that is translated."""
    found = {}
    for f in sorted((ROOT / "app/res" / folder).glob("strings*.xml")):
        for e in ET.parse(f).getroot():
            if e.get("translatable") != "false":
                found[e.get("name")] = sorted(set(re.findall(r"%\d+\$[a-z]|%[a-z]", "".join(e.itertext()))))
    return found


english, chinese = strings("values"), strings("values-b+zh+Hans")
bad += [f"app/res: {n} has no Chinese text" for n in sorted(english.keys() - chinese.keys())]
# Android shows the English text where another language has none, so a new text need not wait for all of them.
for language, texts in ("Chinese", chinese), ("Spanish", strings("values-es")), ("Arabic", strings("values-ar")):
    bad += [f"app/res: {n} is in {language} only" for n in sorted(texts.keys() - english.keys())]
    bad += [f"app/res: {n} has {texts[n]} in {language}, {english[n]} in English"
            for n in sorted(english.keys() & texts.keys()) if english[n] != texts[n]]
print("\n".join(bad))
print(f"[tree] {len(english)} texts, {len(bad)} problems")
sys.exit(bool(bad))
