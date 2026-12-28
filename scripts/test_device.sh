#!/usr/bin/env bash
# Runs the guest tests (tests/guest/*.cmd) on a connected Android device and compares what
# each prints with tests/guest/<name>.expected.
#
#   scripts/test_device.sh            build, push, run all tests
#   scripts/test_device.sh pipes      run one test
#   scripts/test_device.sh --update   record the current output as expected (check it first!)
#   NO_BUILD=1 REPEAT=5 scripts/test_device.sh
#   OLD_LINUX=1 scripts/test_device.sh   as on a phone with Android 12 and Linux 4.14 (kernel/src/oldlinux.hpp)
#   OLD_CPU=1 scripts/test_device.sh     as with a processor of ARMv8.0 (kernel/src/oldcpu.hpp)
#   X86=1 scripts/test_device.sh         for x86; the root needs Windows/SysWOW64 (pntsetup add)
#   X64=1 scripts/test_device.sh         with the programs of the tests built for x64
#
# The device needs the kernel's directory with a root filesystem (scripts/make_rootfs.py):
# PNT_DIR (default /data/local/tmp/pnt) holding pocketnt and rootfs/.
set -euo pipefail
cd "$(dirname "$0")/.."

PNT_DIR=${PNT_DIR:-/data/local/tmp/pnt}
REPEAT=${REPEAT:-1}
update=0
names=()
for a in "$@"; do
    case $a in
        --update) update=1 ;;
        *) names+=("$a") ;;
    esac
done
if [ ${#names[@]} -eq 0 ]; then
    for f in tests/guest/*.cmd; do
        n=$(basename "$f" .cmd)
        [[ $n == _* ]] && continue  # helpers that tests call
        [[ -n "${X86:-}" && ( $n == atomics || $n == answers ) ]] && continue  # both know 64-bit processors and structures only
        [ -f "tests/guest/$n.expected" ] || [ $update = 1 ] || continue
        names+=("$n")
    done
fi

if [ "${NO_BUILD:-0}" != 1 ]; then
    ./scripts/build_kernel.sh >/dev/null
    adb push -q build/android/{pocketnt,pntgpu,pntvk,pntsound} "$PNT_DIR/"
fi
adb shell "mkdir -p $PNT_DIR/rootfs/t"
adb push -q tests/guest/*.cmd tests/guest/*.vbs tests/guest/*.cs "$PNT_DIR/rootfs/t/"
adb shell "TZ=UTC touch -t 202601150000 $PNT_DIR/rootfs/t/_helper.cmd"
# Programs in tests/guest/src are built with zig, which has the Windows headers and libraries.
if command -v zig >/dev/null; then
    [ "${NO_BUILD:-0}" = 1 ] || ./scripts/build_driver.sh >/dev/null
    [ -f build/guest/pntd3d.dll ] && adb push -q build/guest/pnt{d3d,audio,vk}{,64}.dll "$PNT_DIR/rootfs/Windows/System32/"
    cpu=aarch64 dir=build/guest
    [ -n "${X64:-}" ] && cpu=x86_64 dir=build/guest/x64
    [ -n "${X86:-}" ] && cpu=x86 dir=build/guest/x86
    guest() {  # name, libraries
        local out=$dir/$1.exe src=tests/guest/src/$1.cpp
        shift
        if [ "$src" -nt "$out" ]; then
            zig c++ -target $cpu-windows-gnu -O1 -s -w -fno-exceptions -fno-rtti -o "$out" "$src" "$@"
        fi
        adb push -q "$out" "$PNT_DIR/rootfs/t/"
    }
    mkdir -p build/guest/x64 build/guest/x86
    guest graphics -ld2d1 -ldwrite -ld3d11 -ldxgi -ldcomp -ld3dcompiler_47 -luser32 -lgdi32
    [ -n "${X86:-}" ] || guest atomics
    guest changes
    guest starting
    guest keys -luser32
    guest layouts -luser32
    guest pictures -luser32 -lgdi32
    guest pressed -luser32
    guest layered -lgdi32 -luser32
    guest messages -luser32
    guest threads -lgdi32 -luser32
    guest known -luser32 tests/guest/src/known.rc
    guest sharing
    guest hotkeys -luser32
    guest clip -luser32
    guest maximize -luser32
    guest mirrored -luser32 -lgdi32
    guest links -luser32
    guest terminal -Wl,--subsystem,windows
    guest closing -luser32
    guest framecaption -luser32 -lgdi32
    guest look -lgdi32 -luser32
    guest dpi -lgdi32 -luser32
    guest winhooks -luser32
    guest focus -luser32
    guest gpu -ld3d11 -ld3dcompiler_47 -ldxguid
    guest profile -luserenv -ladvapi32
    guest answers -lws2_32 -luser32 -lgdi32 -lpdh -lntdll
    guest clients -lole32 -luser32 -luuid
    guest direct3d -ld3d12 -ld3d9 -ldxgi -ld3dcompiler_47 -luser32 -lgdi32
    guest vk_smoke
    guest vk_triangle
    guest vk_objects
    guest workgroup -lnetapi32
    guest clock -lapi-ms-win-core-realtime-l1-1-1
    guest display -ldxgi -luser32
    guest modes -lddraw -ld3d9 -ld3d11 -ldxgi -luser32 -lgdi32
    guest video -ld3d11 -ld3dcompiler_47 -ldxguid -luuid
    guest textscale -luser32 -lgdi32
    guest placement -luser32
    guest awake -lpowrprof
    guest fibers
    guest connections -lws2_32 -lmswsock -liphlpapi -lsetupapi -lcfgmgr32
    guest opening -lshlwapi -luser32 -ladvapi32
    guest resources
    guest labels -ladvapi32
    guest firsthand
    guest disk
    guest volume
    guest usage
    guest limited -ladvapi32
    guest disc
    guest scrolldc -lgdi32 -luser32
    guest rawinput -luser32
    guest waitable -ld3d11 -ldxgi -ldxguid -luser32
    guest textures -ld3d11 -ldxgi -ldxguid
    guest sound -lole32 -lwinmm -luser32 -lmf -lmfplat -lmfuuid -ldsound -ldxguid -luuid
    cpu=x86_64 dir=build/guest/x64 guest x64 -luser32 -fexceptions  # always for x64
    for v in a:1:0x300000 b:2:64; do  # its two libraries
        IFS=: read -r l value room <<<"$v"
        zig cc -target x86_64-windows-gnu -O1 -s -w -shared -DVALUE=$value -DROOM=$room -o build/guest/x64/x64$l.dll tests/guest/src/x64dll.c
        adb push -q build/guest/x64/x64$l.dll "$PNT_DIR/rootfs/t/"
    done
    zig cc -target x86-windows-gnu -O1 -s -w -shared -o build/guest/msi86.dll tests/guest/src/msi86.c  # for msi
    adb push -q build/guest/msi86.dll "$PNT_DIR/rootfs/t/"
else
    echo "zig is not installed: the graphics and gpu tests use the programs that are on the device, if any"
fi

tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
pass=0 fail=0
for n in "${names[@]}"; do
    for ((r = 1; r <= REPEAT; r++)); do
        env=${OLD_LINUX:+POCKETNT_OLD_LINUX=1}
        [ -n "${OLD_CPU:-}" ] && env+=" POCKETNT_OLD_CPU=1"
        [ "$n" = dpi ] && env+=" POCKETNT_DPI=192 POCKETNT_SCREEN_SIZE=2560x1600"
        # In a time zone of its own, so that the time test does not depend on the phone's.
        # Output goes through a pipe, so it is in the ANSI code page; the tests print ASCII.
        adb shell "cd $PNT_DIR && TZ=Asia/Kolkata $env timeout 120 ./pocketnt --root rootfs cmd.exe /c C:\\\\t\\\\$n.cmd 2>&1; echo \"[exit \$?]\"" |
            tr -d '\r' >"$tmp/$n.out"
        if [ $update = 1 ]; then
            cp "$tmp/$n.out" "tests/guest/$n.expected"
            echo "recorded $n"
            break
        fi
        if diff -a -u "tests/guest/$n.expected" "$tmp/$n.out" >"$tmp/$n.diff"; then
            pass=$((pass + 1))
            echo "ok   $n${REPEAT:+ #$r}"
        else
            fail=$((fail + 1))
            echo "FAIL $n #$r"
            tr -d '\0' <"$tmp/$n.diff"  # msiexec writes its errors in UTF-16
        fi
    done
done
[ $update = 1 ] && exit 0
echo "$pass passed, $fail failed"
[ $fail = 0 ]
