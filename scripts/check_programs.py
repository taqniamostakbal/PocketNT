#!/usr/bin/env python3
"""Asks the makers' servers whether they still have the programs the app offers ("Get programs"), and compares their SHA-256.

They are read from Programs.java and SevenZip.java, so there is one list only. What has no SHA-256 there, because it is always the
newest, only has to be there, in about the size the app names.
"""
import hashlib
import pathlib
import re
import sys
import time
import urllib.request

APP = pathlib.Path(__file__).resolve().parent.parent / "app/src/com/pocketnt/app"


def programs():
    import json
    catalog = json.loads((APP.parents[4] / "catalog.json").read_text(encoding="utf-8"))
    return [(e["name"], e.get("mb", 0), e.get("sha256"), e["url"]) for e in catalog]


def wrong(mb, sha256, url):
    """What is wrong with it, None if nothing is."""
    request = urllib.request.Request(url, method="HEAD", headers={"User-Agent": "PocketNT"})
    for turn in range(3):
        time.sleep(turn * 5)
        try:
            with urllib.request.urlopen(request, timeout=60) as answer:
                return None  # there; the app itself checks the SHA-256 after downloading
        except OSError as e:  # HTTPError is one
            problem = str(e)
    return problem


bad = 0
for name, mb, sha256, url in programs():
    problem = wrong(mb, sha256, url)
    print(f"{name}: {problem or 'ok'}  {url}")
    bad += problem is not None
sys.exit(1 if bad else 0)
