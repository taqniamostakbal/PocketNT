#!/usr/bin/env bash
# Smoke tests of whole programs on a connected Android device: starts each, waits for its
# windows, and looks for them in the kernel's list of windows (input line "d 0"). Programs for the
# console do some work of their kind, and what they print is looked at.
#
#   scripts/test_apps.sh [name...]
#
# Programs that are not in the device's root filesystem are skipped. Third-party ones are
# looked for in C:\Program Files; they are not part of this repository. docs/programs.md says
# where each is from and how to put it there. Those for x64 are looked for in C:\x64,
# and those for x86 in C:\x86 or where their installers put them, C:\Program Files (x86).
# Several can run at once, each with a PNT_DIR of its own.
set -uo pipefail
PNT_DIR=${PNT_DIR:-/data/local/tmp/pnt}
R=$PNT_DIR/rootfs

# name | seconds | Windows path [arguments] | what the list of windows has to match, ;; between
#   | input lines, if any, each after so many seconds: "20:k 91 1;;21:k 91 0" (at distinct times: they are written in parallel)
# A name with "=seconds": its first window has to be there still after so long.
apps=(
    "notepad|25|C:\\Windows\\System32\\notepad.exe|Notepad ';;Edit '"
    "regedit|25|C:\\Windows\\regedit.exe|RegEdit_RegEdit ';;SysTreeView32 '';;SysListView32 ''"
    "charmap|40|C:\\Windows\\System32\\charmap.exe|#32770 ';;CharGridWClass '"
    "taskmgr|50|C:\\Windows\\System32\\Taskmgr.exe -d|TaskManagerWindow ';;SysTabControl32 '"
    "desktop|50|C:\\Windows\\System32\\pntshell.exe|Shell_TrayWnd ';;Progman 'Program Manager' .* 1280x800 client .* style 9;;SHELLDLL_DefView ';;SysListView32 'FolderView'"
    "start|60|C:\\Windows\\System32\\pntshell.exe|Shell_TrayWnd ';;PntStart ';;Notepad '|22:k 91 1;;23:k 91 0;;25:t notepad;;28:k 13 1;;29:k 13 0"
    "console|75|C:\\Windows\\System32\\pntshell.exe|ConsoleWindowClass '.*typed here|22:k 91 1;;23:k 91 0;;25:t cmd;;28:k 13 1;;29:k 13 0;;42:t title typed here;;44:k 13 1;;45:k 13 0"
    "show|60|C:\\Windows\\System32\\pntshell.exe|Shell_TrayWnd ';;CabinetWClass 'System32|20:r	pntshell.exe	show	C:\\\\Windows\\\\System32\\\\notepad.exe"
    "explorer|60|C:\\Windows\\explorer.exe 'C:\\Windows'|CabinetWClass ';;UIRibbonWorkPane ;;SHELLDLL_DefView ;;DirectUIHWND '"
    "7zip|25|C:\\Program Files\\7-Zip\\7zFM.exe|7-Zip::FM ';;ToolbarWindow32 ';;SysListView32 '"
    "putty|25|C:\\Program Files\\PuTTY\\putty.exe|PuTTYConfigBox 'PuTTY Configuration';;Button '&Open';;Static 'Host &Name"
    "edge=15|75|C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe|Chrome_WidgetWin_1 '.*Edge'"
    "notepad++|35|C:\\Program Files\\Notepad++\\notepad++.exe|Notepad\+\+ 'new 1 - Notepad\+\+;;Scintilla '"
    "winmerge|40|C:\\Program Files\\WinMerge\\WinMergeU.exe|WinMergeWindowClassW 'WinMerge';;MDIClient '';;msctls_statusbar32 '"
    "sumatrapdf|35|C:\\Program Files\\SumatraPDF\\SumatraPDF.exe|SUMATRA_PDF_FRAME 'SumatraPDF' .* glass;;SUMATRA_PDF_CANVAS '"
    "vlc|50|C:\\Program Files\\VideoLAN\\VLC\\vlc.exe --no-qt-privacy-ask|Qt5QWindowIcon 'VLC media player'"
    "vscode=10|90|C:\\Program Files\\Microsoft VS Code\\Code.exe|Chrome_WidgetWin_1 '.*Visual Studio Code;;Chrome_RenderWidgetHostHWND '"
    "paint.net=5|90|C:\\Program Files\\paint.net\\paintdotnet.exe|'Untitled - Paint.NET .* glass;; 'Layers' ;; 'Colors' "
    "handbrake=5|90|C:\\Program Files\\HandBrake\\HandBrake.exe|HwndWrapper\[HandBrake.* 'HandBrake'|25:k 78 1;;26:k 78 0"
    "firefox=10|90|C:\\Program Files\\Mozilla Firefox\\firefox.exe|MozillaWindowClass '.*Mozilla Firefox"
    "libreoffice=5|120|C:\\Program Files\\LibreOffice\\program\\soffice.exe --writer --norestore|SALFRAME '.*LibreOffice Writer'"
    # Tried for 0.2.0, in directories of their own: C:\a64 for ARM64, C:\x64 for x64.
    "everything|30|C:\\a64\\everything\\EverythingARM64.exe|EVERYTHING_TOOLBAR ';;SysListView32 '"
    "keepassxc=5|50|C:\\a64\\keepassxc\\KeePassXC.exe|QWindowIcon 'KeePassXC'"
    "dosbox-x=5|50|C:\\a64\\dosbox-x\\dosbox-x.exe|Button 'Choose'"
    "gvim|40|C:\\a64\\vim\\gvim.exe|#32770 'Vim Initialisation'"
    "sqlitebrowser=5|50|C:\\a64\\sqlitebrowser\\DB Browser for SQLite.exe|QWindowIcon 'DB Browser for SQLite'"
    "openttd=10|50|C:\\a64\\openttd\\openttd.exe|OTTD 'OpenTTD"
    "mpv=5|40|C:\\a64\\mpv\\mpv.exe --idle --force-window|mpv '.*mpv"
    "godot=10|60|C:\\a64\\godot\\godot.exe --project-manager|Engine 'Godot Engine - Project Manager'"
    "zen=10|90|C:\\a64\\zen\\zen.exe|MozillaWindowClass 'Zen Browser'"
    # For x64, in a directory of their own.
    "x64-7zip|40|C:\\x64\\7z\\7zFM.exe|7-Zip::FM ';;ToolbarWindow32 ';;SysListView32 '"
    "x64-putty|40|C:\\x64\\putty64.exe|PuTTYConfigBox 'PuTTY Configuration';;Button '&Open';;Static 'Host &Name"
    "x64-notepad++|60|C:\\x64\\npp\\notepad++.exe|Notepad\+\+ 'new 1 - Notepad\+\+;;Scintilla '"
    "x64-mpc-hc=5|90|C:\\x64\\xmpc\\mpc-hc64.exe|MediaPlayerClassicW 'Media Player Classic"
    "x64-doom=10|60|C:\\x64\\xdoom\\chocolate-doom.exe -iwad 'C:\\x64\\xdoom\\freedoom1.wad' -window|SDL_app '.*Doom"
    "x64-libreoffice=5|120|C:\\x64\\libreoffice\\program\\soffice.exe --writer --norestore|SALFRAME '.*LibreOffice Writer'"
    "x64-scummvm=5|60|C:\\x64\\scummvm\\scummvm.exe|SDL_app 'ScummVM"
    "x64-qbittorrent=5|60|C:\\x64\\qbittorrent\\qbittorrent.exe|QWindowIcon '"
    "x64-audacity=10|90|C:\\x64\\audacity\\bin\\Audacity4.exe|QWindowIcon 'Audacity"
    "x64-retroarch=10|60|C:\\x64\\retroarch\\retroarch.exe|RetroArch '"
    "x64-xnviewmp=10|80|C:\\x64\\xnviewmp\\xnviewmp.exe|QWindowIcon '.* - XnView MP'"
    "x64-obsidian=20|100|C:\\x64\\obsidian\\Obsidian.exe|Chrome_WidgetWin_1 'Obsidian"
    "x86-firefox=10|100|C:\\Program Files (x86)\\Mozilla Firefox\\firefox.exe https://example.com/|MozillaWindowClass 'Example Domain"
    "x86-7zip|40|C:\\Program Files (x86)\\7-Zip\\7zFM.exe|7-Zip::FM ';;ToolbarWindow32 ';;SysListView32 '"
    "x86-notepad++|60|C:\\Program Files (x86)\\Notepad++\\notepad++.exe|Notepad\+\+ 'new 1 - Notepad\+\+;;Scintilla '"
    "x86-winmerge|60|C:\\Program Files (x86)\\WinMerge\\WinMergeU.exe|WinMergeWindowClassW 'WinMerge';;MDIClient '';;msctls_statusbar32 '"
    "x86-vlc=5|80|C:\\Program Files (x86)\\VideoLAN\\VLC\\vlc.exe --no-qt-privacy-ask|Qt5QWindowIcon 'VLC media player'"
    "x86-putty|40|C:\\x86\\putty.exe|PuTTYConfigBox 'PuTTY Configuration';;Button '&Open';;Static 'Host &Name"
    "x86-sumatrapdf|40|C:\\x86\\sumatra\\SumatraPDF.exe|SUMATRA_PDF_FRAME 'SumatraPDF'"
    "x86-mpc-hc=5|90|C:\\x86\\mpc\\mpc-hc.exe|MediaPlayerClassicW 'Media Player Classic"
)

# Those for the console: name | seconds | Windows path | the command, run in an empty directory with the program's own
# directory first in the path | what it has to print, ;; between
tools=(
    "git|60|C:\\Program Files\\MinGit\\cmd\\git.exe|git init -q . & git config user.name tester & git config user.email tester@example.com & echo one>a.txt& git add . & git commit -q -m first & echo two>>a.txt& git diff --stat & git log --format=%%s:%%an|a.txt \| +1 +;;first:tester"
    "git-https|90|C:\\Program Files\\MinGit\\cmd\\git.exe|git clone -q --depth 1 https://github.com/octocat/Hello-World hw & type hw\\README|Hello World!"
    "node|60|C:\\Program Files\\nodejs\\node.exe|node -e \"const h=require('http');const s=h.createServer((q,r)=>r.end('served '+q.url)).listen(0,()=>h.get({port:s.address().port,path:'/x'},r=>r.on('data',d=>{console.log(String(d),require('child_process').execSync('cmd /c echo child').toString().trim());s.close()})))\"|served /x child"
    "npm|120|C:\\Program Files\\nodejs\\node.exe|echo {}>package.json& call npm.cmd install --no-audit --no-fund ms & node -p \"require('ms')('2 days')\"|added 1 package;;172800000"
    "python|60|C:\\Program Files\\Python\\python.exe|python -c \"import sqlite3,subprocess,sys;c=sqlite3.connect('t.db');c.execute('create table t(a)');c.executemany('insert into t values(?)',[(i,) for i in range(10)]);print('sum',c.execute('select sum(a) from t').fetchone()[0],subprocess.check_output([sys.executable,'-c','print(6*7)']).strip().decode())\"|sum 45 42"
    "pwsh|60|C:\\Program Files\\PowerShell\\7\\pwsh.exe|pwsh -NoProfile -Command \"(1..4 \| ForEach-Object -Parallel { \$_ * \$_ } \| Measure-Object -Sum).Sum; [pscustomobject]@{a=1} \| ConvertTo-Json -Compress\"|^30;;\{.a.:1\}"
    "neovim|60|C:\\Program Files\\Neovim\\bin\\nvim.exe|echo hello>n.txt& nvim --headless --clean n.txt -c \"%%s/hello/from lua/\" -c \"lua vim.api.nvim_buf_set_lines(0,-1,-1,true,{tostring(6*7)})\" -c wq & type n.txt|from lua;;42"
    "edit|30|C:\\Program Files\\edit\\edit.exe|edit --version|edit version [0-9]"
    "imagemagick|60|C:\\Program Files\\ImageMagick\\magick.exe|magick -size 64x48 gradient:red-blue -resize 50%% g.png & magick identify g.png|g.png PNG 32x24"
    "7z|60|C:\\Program Files\\7-Zip\\7z.exe|echo packed>p.txt& 7z a -bd p.7z p.txt >nul & del p.txt & 7z x -bd p.7z >nul & type p.txt|packed"
    "office|400|C:\\Program Files\\LibreOffice\\program\\python.exe|set PYTHONIOENCODING=utf-8& python C:\\t\\office.py .|writer rtf 200 True last cell;;calc ods 199990000 28567143 4 29.011492 2026-12-26 charts 1;;calc xlsx 199990000 28567143 4 29.011492 2026-12-26 charts 1;;impress pptx 3 ;;draw png b'PNG' svg True;;pdf .True, True, True, True. zip .None, None, None.;;ended 0"
    # For x64
    "x64-git|90|C:\\x64\\mingit\\cmd\\git.exe|git init -q . & git config user.name tester & git config user.email tester@example.com & echo one>a.txt& git add . & git commit -q -m first & echo two>>a.txt& git diff --stat & git log --format=%%s:%%an|a.txt \| +1 +;;first:tester"
    "x64-node|90|C:\\x64\\node\\node.exe|node -e \"const h=require('http');const s=h.createServer((q,r)=>r.end('served '+q.url)).listen(0,()=>h.get({port:s.address().port,path:'/x'},r=>r.on('data',d=>{console.log(String(d),require('child_process').execSync('cmd /c echo child').toString().trim());s.close()})))\"|served /x child"
    "x64-python|90|C:\\x64\\py\\python.exe|python -c \"import sqlite3,subprocess,sys;c=sqlite3.connect('t.db');c.execute('create table t(a)');c.executemany('insert into t values(?)',[(i,) for i in range(10)]);print('sum',c.execute('select sum(a) from t').fetchone()[0],subprocess.check_output([sys.executable,'-c','print(6*7)']).strip().decode())\"|sum 45 42"
    "x86-python|90|C:\\x86\\python\\python.exe|python -c \"import sqlite3,subprocess,sys;c=sqlite3.connect('t.db');c.execute('create table t(a)');c.executemany('insert into t values(?)',[(i,) for i in range(10)]);print('sum',c.execute('select sum(a) from t').fetchone()[0],subprocess.check_output([sys.executable,'-c','print(6*7)']).strip().decode())\"|sum 45 42"
    "x64-pwsh|90|C:\\x64\\pwsh\\pwsh.exe|pwsh -NoProfile -Command \"(1..4 \| ForEach-Object -Parallel { \$_ * \$_ } \| Measure-Object -Sum).Sum; [pscustomobject]@{a=1} \| ConvertTo-Json -Compress\"|^30;;\{.a.:1\}"
    "x64-7z|90|C:\\x64\\7z\\7z.exe|echo packed>p.txt& 7z a -bd p.7z p.txt >nul & del p.txt & 7z x -bd p.7z >nul & type p.txt|packed"
    "x64-office|400|C:\\x64\\libreoffice\\program\\python.exe|set PYTHONIOENCODING=utf-8& python C:\\t\\office.py .|writer rtf 200 True last cell;;calc ods 199990000 28567143 4 29.011492 2026-12-26 charts 1;;calc xlsx 199990000 28567143 4 29.011492 2026-12-26 charts 1;;impress pptx 3 ;;draw png b'PNG' svg True;;pdf .True, True, True, True. zip .None, None, None.;;ended 0"
    "x64-ffmpeg|120|C:\\x64\\ffmpeg\\ffmpeg.exe|ffmpeg -v error -y -f lavfi -i testsrc=duration=2:size=320x180:rate=30 -c:v libx264 o.mp4 & ffmpeg -hide_banner -i o.mp4 -f null - 2>&1|Video: h264;;frame= *60"
)

pass=0 fail=0 skip=0
for line in "${apps[@]}"; do
    IFS='|' read -r name secs cmd want input <<<"$line"
    stay=0
    [[ $name == *=* ]] && stay=${name#*=} name=${name%=*}
    [ $# -gt 0 ] && [[ " $* " != *" $name "* ]] && continue
    exe=${cmd%%.exe*}.exe
    args=${cmd#"$exe"}
    host=${exe#C:\\}
    host=$R/${host//\\//}
    if ! adb shell "[ -f '$host' ]"; then
        echo "skip $name (not installed)"
        skip=$((skip + 1))
        continue
    fi
    typing=
    while [ -n "$input" ]; do
        one=${input%%;;*}
        [ "$one" = "$input" ] && input= || input=${input#*;;}
        typing+="(sleep ${one%%:*}; echo '${one#*:}' >> app.in) & "
    done
    # Ask for the windows every two seconds until all are there or the time is up.
    adb shell "cd $PNT_DIR; rm -f app.log app.in; touch app.in; $typing
        POCKETNT_INPUT=app.in timeout $secs ./pocketnt --root rootfs --log $PNT_DIR/app.log -v '$exe'$args >/dev/null 2>&1 </dev/null &
        i=0; while [ \$i -lt $((secs / 2)) ]; do sleep 2; echo 'd 0' >> app.in; i=\$((i+1)); done; wait" &
    waiter=$!
    missing=$want
    for ((t = 0; t < secs; t += 3)); do
        sleep 3
        tree=$(adb shell "grep -a '\[tree\]' $PNT_DIR/app.log" 2>/dev/null)
        missing=
        rest=$want
        while [ -n "$rest" ]; do
            one=${rest%%;;*}
            [ "$one" = "$rest" ] && rest= || rest=${rest#*;;}
            grep -qE -- "$one" <<<"$tree" || missing+="  no window: $one"$'\n'
        done
        [ -z "$missing" ] && break
    done
    if [ -z "$missing" ] && [ $stay != 0 ]; then
        sleep "$stay"
        lines=$(adb shell "wc -l < $PNT_DIR/app.log" | tr -d '\r')
        sleep 5
        tree=$(adb shell "tail -n +$((lines + 1)) $PNT_DIR/app.log | grep -a '\[tree\]'" 2>/dev/null)
        grep -qE -- "${want%%;;*}" <<<"$tree" || missing="  it did not stay"$'\n'
    fi
    # A fault in a program of its own, or one of the kernel anywhere.
    crash=$(adb shell "grep -aE 'exception\]|\[crash\]' $PNT_DIR/app.log | grep -aE '^\[|\[crash\]' | head -3" 2>/dev/null)
    # Only the kernel started above is stopped, by its log's name.
    adb shell "pkill -9 -f '[l]og $PNT_DIR/app.log'" >/dev/null 2>&1
    wait $waiter 2>/dev/null
    if [ -z "$missing" ] && [ -z "$crash" ]; then
        echo "ok   $name"
        pass=$((pass + 1))
    else
        echo "FAIL $name"
        printf '%s%s\n' "$missing" "$crash"
        fail=$((fail + 1))
    fi
done
# What the office programs are asked to do (tests/apps/office.py).
adb shell "mkdir -p $R/t"
adb push "$(dirname "$0")/../tests/apps/office.py" "$R/t/office.py" >/dev/null 2>&1 </dev/null
for line in "${tools[@]}"; do
    # The command has bars of its own only as \|.
    line=${line//\\|/$'\x01'}
    IFS='|' read -r name secs exe cmd want <<<"$line"
    cmd=${cmd//$'\x01'/|} want=${want//$'\x01'/\\|}
    [ $# -gt 0 ] && [[ " $* " != *" $name "* ]] && continue
    host=${exe#C:\\}
    if ! adb shell "[ -f '$R/${host//\\//}' ]"; then
        echo "skip $name (not installed)"
        skip=$((skip + 1))
        continue
    fi
    printf '@echo off\r\nset PATH=%s;%%PATH%%\r\ncd /d C:\\t\\tool\r\n%s\r\n' "${exe%\\*}" "${cmd// & /$'\r\n'}" | adb shell "rm -rf $R/t/tool; mkdir -p $R/t/tool; cat > $R/t/tool.cmd"
    out=$(adb shell "cd $PNT_DIR; timeout $secs ./pocketnt --root rootfs cmd.exe /c 'C:\\t\\tool.cmd' 2>&1 </dev/null" | tr -d '\r')
    missing=
    rest=$want
    while [ -n "$rest" ]; do
        one=${rest%%;;*}
        [ "$one" = "$rest" ] && rest= || rest=${rest#*;;}
        grep -qE -- "$one" <<<"$out" || missing+="  not printed: $one"$'\n'
    done
    if [ -z "$missing" ]; then
        echo "ok   $name"
        pass=$((pass + 1))
    else
        echo "FAIL $name"
        printf '%s%s\n' "$missing" "$(tail -8 <<<"$out")"
        fail=$((fail + 1))
    fi
done
adb shell "rm -rf $R/t/tool $R/t/tool.cmd $R/t/office.py"
echo "$pass passed, $fail failed, $skip skipped"
[ $fail = 0 ]
