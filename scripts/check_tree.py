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
            text = "".join(e.itertext())
            if re.search(r"(?<!\\)['\"]", text):
                bad.append(f"app/res/{folder}: {e.get('name')} has a quote without a backslash")
            if e.get("translatable") != "false":
                found[e.get("name")] = sorted(re.findall(r"%\d+\$[a-z]|%%|%[a-z]", text))
    return found


def shell_texts(path):
    return {n: re.findall("%.", t) for n, t in re.findall(r'^TEXT_\((\w+), u"([^"\\]*)"\)$', path.read_text(), re.M)}


def compare(where, texts, english, whole=True):
    if whole:
        bad.extend(f"{where}: {n} is missing" for n in english if n not in texts)
    bad.extend(f"{where}: {n} is not in the English texts" for n in texts if n not in english)
    bad.extend(f"{where}: {n} has {texts[n]}, the English text {english[n]}" for n in english if n in texts and english[n] != texts[n])


english = strings("values")
languages = [d.name for d in sorted((ROOT / "app/res").glob("values-*")) if (d / "strings.xml").exists()]
for d in languages:
    # Android shows the English text where a language has none, so a new text need not wait for all of them.
    compare(f"app/res/{d}", strings(d), english, whole=d == "values-b+zh+Hans")
offered = len(re.findall("<locale ", (ROOT / "app/res/xml/locales_config.xml").read_text()))
if offered != len(languages) + 1:
    bad.append(f"locales_config.xml has {offered} languages, app/res {len(languages) + 1}")
menu = shell_texts(ROOT / "shell/texts/en.inc")
for f in sorted((ROOT / "shell/texts").glob("*.inc")):
    compare(f"shell/texts/{f.name}", shell_texts(f), menu)
print("\n".join(bad))
print(f"[tree] {len(english)} texts in {len(languages) + 1} languages, {len(bad)} problems")
sys.exit(bool(bad))
