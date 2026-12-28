#!/usr/bin/env python3
"""Summarize PocketNT NT calls or replay one thread's recorded events in log order."""
import argparse
from collections import Counter
from pathlib import Path
import re
import sys


EVENT = re.compile(
    r"\[nt1\] (\d+) (\d+) (\d+) ([0-9a-f]{4}) (\w+|\?) "
    r"(?:(enter|replaced)|(return|missing) ([0-9a-f]{8}))$")


def status_names():
    header = Path(__file__).resolve().parents[1] / "kernel/src/nt.hpp"
    return {int(code, 16): "STATUS_" + name for name, code in re.findall(
        r"constexpr NTSTATUS (\w+) = 0x([0-9A-Fa-f]+);", header.read_text(encoding="utf8"))}


def analyze(lines, thread=None, replay=False, limit=20):
    names = status_names()
    counts = Counter()
    pending = {}
    events = malformed = 0
    capped = False
    for number, line in enumerate(lines, 1):
        if "[log] detail limit reached" in line:
            capped = True
        if "[nt1]" not in line:
            continue
        match = EVENT.search(line.rstrip())
        if not match:
            malformed += 1
            continue
        pid, tid, seq, ssn, name, action, result, code = match.groups()
        owner = f"{pid}:{tid}"
        if thread and owner != thread:
            continue
        events += 1
        key = owner, seq
        call = f"{name} 0x{ssn}"
        detail = action
        if action == "enter":
            pending[key] = call
        else:
            pending.pop(key, None)
            if result:
                value = int(code, 16)
                detail = f"{result} 0x{code} {names.get(value, '')}".rstrip()
                if result == "missing" or value >= 0xc0000000:
                    counts[result == "missing", call, detail] += 1
        if replay:
            print(f"{number} {owner} #{seq} {call} {detail}")
    if capped or malformed:
        print(f"Incomplete log: capped={capped}, malformed={malformed}", file=sys.stderr)
    if not events:
        print("No matching NT trace events", file=sys.stderr)
        return 1
    if not replay:
        print(f"{events} events, {len(pending)} entries without a recorded exit")
        for missing, label in [(True, "Missing handlers"), (False, "Error-shaped returns")]:
            print(label)
            group = Counter({(c, d): n for (m, c, d), n in counts.items() if m == missing})
            for (call, detail), count in group.most_common(limit):
                print(f"{count:8} {call} {detail}")
        for (owner, seq), call in list(pending.items())[:limit]:
            print(f"open {owner} #{seq} {call}")
    return 0


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("log", type=Path)
    parser.add_argument("--thread", metavar="PID:TID")
    parser.add_argument("--replay", action="store_true", help="print events in recorded order")
    parser.add_argument("--limit", type=int, default=20, help="rows per summary section")
    args = parser.parse_args()
    with args.log.open(encoding="utf8", errors="replace") as lines:
        return analyze(lines, args.thread, args.replay, args.limit)


if __name__ == "__main__":
    sys.exit(main())
