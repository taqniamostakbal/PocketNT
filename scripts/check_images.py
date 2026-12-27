#!/usr/bin/env python3
"""Asks Microsoft's server whether it still has the Windows images the app downloads, in the size the app expects.

They are read from WindowsImage.java, so there is one list only. Nothing is downloaded.
"""
import pathlib
import re
import sys
import urllib.error
import urllib.request

SOURCE = pathlib.Path(__file__).resolve().parent.parent / "app/src/com/pocketnt/app/WindowsImage.java"


def images():
    text = SOURCE.read_text(encoding="utf-8")
    server = re.search(r'SERVER = "([^"]+)"', text)[1]
    builds = dict(re.findall(r'(BUILD_\w+) = "([^"]+)"', text))
    text = text[text.index("static final WindowsImage[] ALL"):text.index("};", text.index("static final WindowsImage[] ALL"))]
    found = re.findall(r'new WindowsImage\(\w+, (BUILD_\w+), "(\w+)",\s*"([^"]+)",\s*"([^"]+)",\s*(\d+)L', text)
    if not found or len(found) != text.count("new WindowsImage("):
        sys.exit(f"{SOURCE.name} is not as this script expects it")
    return [(f"{build[6:]} {language}", f"{server}{ident}/{builds[build]}{culture}.esd", int(size))
            for build, language, ident, culture, size in found]


def wrong(url, size):
    """What is wrong with it, None if nothing is."""
    request = urllib.request.Request(url, method="HEAD", headers={"User-Agent": "Android"})
    for _ in range(3):
        try:
            with urllib.request.urlopen(request, timeout=30) as answer:
                got = int(answer.headers.get("Content-Length", 0))
                return None if got == size else f"{got} bytes instead of {size}"
        except urllib.error.HTTPError as e:
            return f"status {e.code}"
        except OSError as e:
            problem = str(e)
    return problem


bad = 0
for language, url, size in images():
    problem = wrong(url, size)
    print(f"{language}: {problem or 'ok'}  {url}")
    bad += problem is not None
sys.exit(1 if bad else 0)
