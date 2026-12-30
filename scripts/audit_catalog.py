#!/usr/bin/env python3
"""Lethal catalogue audit: every store entry must be installable in principle.

Checks all entries, no network: fields, https official URL, SHA-256 shape,
arch and kind enums, file extension vs kind, duplicate id/file, exeName,
silent-switch coverage by kind (the app supplies kind defaults), sizes.
Exit 1 on any hard defect; warnings are printed but do not fail.
"""
import collections
import json
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
catalog = json.loads((ROOT / "catalog.json").read_text(encoding="utf-8"))
assets = json.loads((ROOT / "app/assets/catalog.json").read_text(encoding="utf-8"))

hard, warn = [], []
if catalog != assets:
    hard.append("catalog.json and app/assets/catalog.json differ")

ARCH = {"ARM64", "x64", "x86"}
KIND = {"exe", "inno", "nullsoft", "burn", "msi", "wix", "zip", "portable", "special"}
ids, files = collections.Counter(), collections.Counter()
for e in catalog:
    i = e.get("id", "?")
    ids[i] += 1
    files[e.get("file", "")] += 1
    for field in ("id", "name", "cat", "arch", "kind", "file", "exeName", "url", "domain"):
        if not e.get(field):
            hard.append(f"{i}: empty {field}")
    if e.get("arch") not in ARCH:
        hard.append(f"{i}: arch {e.get('arch')}")
    if e.get("kind") not in KIND:
        hard.append(f"{i}: kind {e.get('kind')}")
    if not str(e.get("url", "")).startswith("https://"):
        hard.append(f"{i}: url not https")
    sha = e.get("sha256") or ""
    if sha and not re.fullmatch(r"[0-9a-f]{64}", sha):
        hard.append(f"{i}: sha256 shape")
    if not sha:
        warn.append(f"{i}: no sha256 (always-newest download)")
    if not str(e.get("exeName", "")).lower().endswith(".exe"):
        hard.append(f"{i}: exeName {e.get('exeName')}")
    ext = str(e.get("file", "")).rsplit(".", 1)[-1].lower()
    if e.get("kind") in ("msi", "zip") and ext != e["kind"]:
        warn.append(f"{i}: kind {e['kind']} but file .{ext} (app handles by kind)")
    if not e.get("mb"):
        warn.append(f"{i}: mb unknown")
    if e.get("arch") == "ARM64" and re.search(r"amd64|win64", str(e.get("url", "")), re.I):
        warn.append(f"{i}: ARM64 entry, x64-looking url")

for name, counter in (("id", ids), ("file", files)):
    for value, n in counter.items():
        if n > 1:
            hard.append(f"duplicate {name}: {value} x{n}")

print(f"entries {len(catalog)}")
print("arch", dict(collections.Counter(e["arch"] for e in catalog)))
print("kind", dict(collections.Counter(e["kind"] for e in catalog)))
print(f"warnings {len(warn)}")
for w in warn[:40]:
    print(" warn", w)
print(f"hard defects {len(hard)}")
for h in hard:
    print(" HARD", h)
sys.exit(1 if hard else 0)
