#!/usr/bin/env bash
# The short check of Windows in another language: the desktop, the Start menu, typing and saving in Notepad, Explorer, a program
# that is installed, and all of it still there after a restart. What can be compared is; the pictures are for a look.
#
#   PNT_DIR=/data/local/tmp/lang scripts/test_language.sh ja [text to type]
#
# The first argument names the language, as the registry's Nls\Language has it or by its culture ("ja", "pt-BR"). Pictures go to
# build/languages. PNT_DIR has a rootfs of that language, fresh from scripts/make_rootfs.py; the kernel is pushed by this script.
# Notepad saves by its menu: the letter of the shortcut depends on the language.
# INSTALLER is a program's installer that works without questions with /S (one of NSIS, such as that of 7-Zip).
set -uo pipefail
cd "$(dirname "$0")/.."
D=${PNT_DIR:-/data/local/tmp/lang} lang=$1 text=${2:-hello} out=build/languages
installer=${INSTALLER:-}
mkdir -p "$out"
adb shell "mkdir -p $D/rootfs/t" && adb push -q build/android/{pocketnt,pntgpu,pntsound} "$D/" && adb push -q build/guest/pntshell.exe "$D/rootfs/Windows/System32/" || exit 1
[ -z "$installer" ] || adb push -q "$installer" "$D/rootfs/t/setup.exe"
failed=0
stop='for p in $(pidof pocketnt); do [ "$(readlink /proc/$p/cwd)" = "$PWD" ] && kill -9 $p; done'  # only the session of this directory
check() { if [ "$2" = 0 ]; then echo "ok   $lang: $1"; else echo "FAIL $lang: $1"; failed=1; fi; }

# A session with the desktop: the lines are for the kernel's input, "wait N", or "shot NAME".
session() {  # name of the log; the lines come from standard input
    {
        echo "cd $D; rm -f l.in l.bmp $1.log; : > l.in"
        echo "POCKETNT_INPUT=\$PWD/l.in POCKETNT_SCREEN=\$PWD/l.bmp timeout 170 ./pocketnt --root rootfs --log \$PWD/$1.log -v 'C:\\Windows\\System32\\pntshell.exe' </dev/null >/dev/null 2>&1 &"
        while IFS= read -r l; do
            case $l in
            wait*) echo "sleep ${l#wait }" ;;
            shot*) echo "cp l.bmp l_${l#shot }.bmp" ;;
            key*) for k in ${l#key }; do echo "echo 'k $k 1' >> l.in"; done; for k in $(echo "${l#key }" | tr ' ' '\n' | sed '1!G;h;$!d'); do echo "echo 'k $k 0' >> l.in"; done; echo "sleep 0.5" ;;
            *) printf "printf '%%s\\\\n' %q >> l.in\n" "$l" ;;
            esac
        done
        echo "sleep 1; $stop; sleep 1; rm l.in"
    } >"$out/session.sh"
    adb push -q "$out/session.sh" "$D/session.sh"
    adb shell "sh $D/session.sh" </dev/null >/dev/null 2>&1
}
run() {  # lines of a command file
    printf '@echo off\r\n%s\r\n' "$1" >"$out/run.cmd"
    adb push -q "$out/run.cmd" "$D/rootfs/t/run.cmd"
    adb shell "cd $D && timeout ${2:-90} ./pocketnt --root rootfs 'C:\\Windows\\System32\\cmd.exe' /c 'C:\\t\\run.cmd' 2>/dev/null; $stop" </dev/null | tr -d '\r'
}

run 'reg query HKLM\SYSTEM\CurrentControlSet\Control\Nls\Language /v InstallLanguage & reg query "HKCU\Control Panel\International" /v LocaleName & reg query "HKLM\SYSTEM\CurrentControlSet\Control\MUI\UILanguages"' >"$out/$lang.txt"
grep -qi "UILanguages.$lang" "$out/$lang.txt"; check "it is the language of the system" $?
grep -qi "LocaleName .*$lang" "$out/$lang.txt"; check "the formats are of its region" $?

session one <<S
wait 22
shot 1desktop
key 91
wait 3
shot 2start
t notepad
wait 3
key 13
wait 9
t $text
wait 1
shot 3notepad
key 121
key 40
key 40
key 40
key 40
key 13
wait 6
t C:\\t\\typed.txt
wait 1
shot 4save
key 13
wait 3
r	pntshell.exe	show	C:\\Windows\\System32\\notepad.exe
wait 14
shot 5explorer
d 0
wait 1
S
[ "$(adb shell "cat $D/rootfs/t/typed.txt" 2>/dev/null)" = "$text" ]; check "what was typed is in the file" $?
adb shell "cat $D/one.log" >"$out/$lang.log"
for w in "Shell_TrayWnd " "SHELLDLL_DefView " "Notepad '" "CabinetWClass '"; do grep -aq "\[tree\].*$w" "$out/$lang.log"; check "window $w" $?; done
if [ -n "$installer" ]; then
    run 'C:\t\setup.exe /S & echo ended %errorlevel%' 120 >"$out/$lang.setup.txt"
    grep -q '^ended 0' "$out/$lang.setup.txt"; check "the installer ends well" $?
fi
adb shell "echo saved > $D/rootfs/Users/user/Desktop/kept.txt"
session two <<S
wait 20
key 91
wait 3
t ${START_FIND:-7-zip}
wait 3
shot 6after
d 0
wait 1
S
adb shell "cat $D/two.log" >"$out/$lang.2.log"
grep -aq "\[tree\].*Shell_TrayWnd " "$out/$lang.2.log"; check "it starts again" $?
! grep -aE 'unhandled exception' "$out/$lang.log" "$out/$lang.2.log" | cut -c1-200; check "nothing crashed" $?
for n in 1desktop 2start 3notepad 4save 5explorer 6after; do adb pull -q "$D/l_$n.bmp" "$out/$lang-$n.bmp"; done
adb shell "rm -f $D/l_*.bmp"
if command -v ffmpeg >/dev/null; then  # all six in one
    ffmpeg -v error -y $(for n in 1desktop 2start 3notepad 4save 5explorer 6after; do echo "-i $out/$lang-$n.bmp"; done) \
        -filter_complex "[0][1][2]hstack=3[a];[3][4][5]hstack=3[b];[a][b]vstack,scale=2560:-1" "$out/$lang.png" && rm -f "$out/$lang"-*.bmp
    echo "     $out/$lang.png"
fi
exit $failed
