#!/usr/bin/env bash
# How fast programs run on the connected phone: the same work built for ARM64, x64 and x86 (tests/guest/src/speed.cpp).
#
#   scripts/bench.sh            all three
#   scripts/bench.sh x64        one
#
# Needs what scripts/test_device.sh has put on the device. A phone that is warm or busy is slower: let it rest before.
set -euo pipefail
cd "$(dirname "$0")/.."
PNT_DIR=${PNT_DIR:-/data/local/tmp/pnt}
mkdir -p build/guest
for kind in "${@:-arm64 x64 x86}"; do
    for k in $kind; do
        case $k in
            arm64) cpu=aarch64 ;;
            x64) cpu=x86_64 ;;
            x86) cpu=x86 ;;
            *) echo "arm64, x64 or x86, not $k" >&2; exit 2 ;;
        esac
        zig c++ -target $cpu-windows-gnu -O2 -s -w -fno-exceptions -fno-rtti -o "build/guest/speed-$k.exe" tests/guest/src/speed.cpp -luser32
        adb push -q "build/guest/speed-$k.exe" "$PNT_DIR/rootfs/t/"
        echo "$k"
        adb shell "cd $PNT_DIR && ./pocketnt --root rootfs 'C:\\t\\speed-$k.exe' 2>&1" </dev/null | tr -d '\r' | sed 's/^/  /'
    done
done
