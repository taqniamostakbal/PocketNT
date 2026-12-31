package com.pocketnt.app;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The PocketNT store catalogue, winget style: every program is one entry in catalog.json,
 * downloaded from its maker's official site (the same installer address and SHA-256 the
 * winget community manifest lists), then installed inside Windows by a generated script
 * the user sees. The bundled catalogue merges with the fork's online catalog.json, so new
 * programs arrive without a new APK: the store can grow without end.
 */
final class Programs {
    static final String REMOTE = "https://raw.githubusercontent.com/taqniamostakbal/PocketNT/arabic-windows/catalog.json";

    static final class Program {
        final String id, name, what, whatAr, cat, arch, kind, file, exe, exeName, nested, silent, sha256, address, domain, iconName, winget;
        final int mb, needs;

        Program(JSONObject o) {
            id = o.optString("id"); name = o.optString("name");
            what = o.optString("what"); whatAr = o.optString("whatAr", what);
            cat = o.optString("cat", "tools"); arch = o.optString("arch", "x64");
            kind = o.optString("kind", "exe"); file = o.optString("file", id + ".exe");
            exe = o.optString("exe", ""); exeName = o.optString("exeName", "");
            nested = o.optString("nested", ""); silent = o.optString("silent", "");
            String sha = o.optString("sha256", "");
            sha256 = sha.length() == 64 ? sha : null;
            address = o.optString("url"); domain = o.optString("domain", hostOf(address));
            iconName = o.optString("icon", "");
            winget = o.optString("winget", "");
            mb = o.optInt("mb", 0); needs = o.optInt("needs", 800);
        }
        String host() { return hostOf(address); }
        static String hostOf(String a) {
            try { return new URL(a).getHost(); } catch (Exception e) { return a; }
        }
        /** Where it lands inside Windows, relative to Program Files, when known. */
        String exePath() {
            if (!exe.isEmpty()) return exe;
            return folder() + "/" + exeName;
        }
        String folder() {
            String n = name.replaceAll("[^A-Za-z0-9 .+\\-]", "").trim();
            return n.isEmpty() ? id : n;
        }
    }

    interface Listener {
        void progress(Program p, long done, long all);
        void downloaded(Program p, String commandLine);
        void failed(Program p, String why, boolean keptForResume);
    }

    private static List<Program> cached;
    /** Downloads live here, not in a screen: leaving the store never loses or restarts one. */
    private static final java.util.Map<String, Programs> ACTIVE = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.Map<String, long[]> PROGRESS = new java.util.concurrent.ConcurrentHashMap<>();
    static boolean active(String id) { return ACTIVE.containsKey(id); }
    static long[] progressOf(String id) { return PROGRESS.get(id); }
    static void cancelActive(String id) { Programs j = ACTIVE.get(id); if (j != null) j.cancel(); }
    private final Context ctx;
    private final File root;
    private volatile boolean cancelled;

    Programs(Context ctx, File root) { this.ctx = ctx; this.root = root; }

    static void show(MainActivity a, File root) {
        a.startActivity(new android.content.Intent(a, StoreActivity.class).putExtra("section", "store"));
    }

    /** Bundled catalogue, merged with the cached online one. Fast enough for the main thread. */
    static synchronized List<Program> all(Context ctx) {
        if (cached != null) return cached;
        Map<String, Program> byId = new LinkedHashMap<>();
        try (InputStream in = ctx.getAssets().open("catalog.json")) {
            add(byId, read(in));
        } catch (Exception ignored) { }
        File cache = new File(ctx.getFilesDir(), "catalog.json");
        if (cache.isFile()) {
            try { add(byId, new String(Files.readAllBytes(cache.toPath()), StandardCharsets.UTF_8)); }
            catch (Exception ignored) { }
        }
        cached = new ArrayList<>(byId.values());
        return cached;
    }

    private static void add(Map<String, Program> byId, String json) throws Exception {
        JSONArray a = new JSONArray(json);
        java.util.Set<String> removed = new java.util.HashSet<>(java.util.Arrays.asList(
                "videolan-vlc", "7zip-7zip", "microsoft-edit", "notepad-notepad",
                "sumatrapdf-sumatrapdf", "clsid2-mpc-hc", "git",
                "microsoft-visualstudio-2022-remotetools"));
        for (int i = 0; i < a.length(); i++) {
            Program p = new Program(a.getJSONObject(i));
            if (!p.id.isEmpty() && !removed.contains(p.id) && p.address.startsWith("https://"))
                byId.put(p.id, p);
        }
    }

    private static String read(InputStream in) throws IOException {
        StringBuilder s = new StringBuilder();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line; while ((line = r.readLine()) != null) s.append(line);
        }
        return s.toString();
    }

    /** Fetch the online catalogue in the background; calls back on the main thread when it grew. */
    static void refresh(Context ctx, Runnable grew) {
        new Thread(() -> {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(REMOTE).openConnection();
                c.setConnectTimeout(15000); c.setReadTimeout(20000);
                c.setRequestProperty("User-Agent", "PocketNT");
                if (c.getResponseCode() != 200) return;
                String json;
                try (InputStream in = c.getInputStream()) { json = read(in); }
                Map<String, Program> probe = new LinkedHashMap<>();
                add(probe, json);
                if (probe.size() < 10) return;
                File cache = new File(ctx.getFilesDir(), "catalog.json");
                Files.write(cache.toPath(), json.getBytes(StandardCharsets.UTF_8));
                synchronized (Programs.class) { cached = null; }
                new android.os.Handler(android.os.Looper.getMainLooper()).post(grew);
            } catch (Exception ignored) { }
        }, "pocketnt-catalog").start();
    }

    static Program sevenZip(Context ctx) {
        for (Program p : all(ctx)) if (p.id.equals("7zip")) return p;
        return null;
    }

    /** The programs in a 32-bit installer. 7-Zip takes them out, and is asked for if it is not there. */
    static void unpack(PanelActivity a, File root, String installer) {
        Programs all = new Programs(a, root);
        Runnable go = () -> a.launch("pntshell.exe\tunpack\t" + installer);
        if (SevenZip.there(root)) go.run();
        else all.ask(a, sevenZip(a), go);
    }

    boolean has(Program p) {
        if (new File(root, "ProgramData/PocketNT/" + p.id + ".done").isFile()) return true;
        if (new File(root, "Program Files/" + p.exePath()).isFile()) return true;
        // Installers choose their own folder: look for the program file one level deep.
        File pf = new File(root, "Program Files");
        File[] dirs = pf.listFiles();
        if (dirs != null && !p.exeName.isEmpty())
            for (File d : dirs)
                if (d.isDirectory() && new File(d, p.exeName).isFile()) return true;
        return false;
    }

    /** The Windows path to open, or null when it is not installed. */
    String openPath(Program p) {
        File direct = new File(root, "Program Files/" + p.exePath());
        if (direct.isFile()) return "C:\\Program Files\\" + p.exePath().replace('/', '\\');
        File pf = new File(root, "Program Files");
        File[] dirs = pf.listFiles();
        if (dirs != null && !p.exeName.isEmpty())
            for (File d : dirs) {
                if (!d.isDirectory()) continue;
                if (new File(d, p.exeName).isFile())
                    return "C:\\Program Files\\" + d.getName() + "\\" + p.exeName;
                File[] inner = d.listFiles();
                if (inner != null) for (File sub : inner)
                    if (sub.isDirectory() && new File(sub, p.exeName).isFile())
                        return "C:\\Program Files\\" + d.getName() + "\\" + sub.getName() + "\\" + p.exeName;
            }
        // The installer chose a name we did not guess: open the main program file of its folder.
        if (dirs != null) for (File d : dirs) {
            if (!d.isDirectory() || !d.getName().equalsIgnoreCase(p.folder())) continue;
            File[] files = d.listFiles();
            if (files != null) for (File exe : files) {
                String n = exe.getName().toLowerCase(java.util.Locale.ROOT);
                if (n.endsWith(".exe") && !n.contains("unins") && !n.contains("setup") && !n.contains("update"))
                    return "C:\\Program Files\\" + d.getName() + "\\" + exe.getName();
            }
        }
        return null;
    }

    /** The whole installer is already here, waiting for Windows to install it. */
    boolean downloaded(Program p) {
        File to = new File(root, "ProgramData/PocketNT/" + p.file);
        return to.isFile() && to.length() > 0;
    }

    long partial(Program p) {
        return Download.partial(new File(root, "ProgramData/PocketNT/" + p.file));
    }

    void cancel() { cancelled = true; }

    private void ask(PanelActivity a, Program p, Runnable then) {
        if (p == null) { then.run(); return; }
        VioletDialog.show(a, p.name, a.getString(R.string.program_about, p.host(), p.mb, p.needs),
                a.getString(has(p) ? R.string.program_again : R.string.program_get),
                () -> getDialog(a, p, then), a.getString(R.string.cancel));
    }

    @SuppressWarnings("deprecation")
    private void getDialog(PanelActivity a, Program p, Runnable then) {
        android.app.ProgressDialog shown = new android.app.ProgressDialog(a);
        shown.setTitle(p.name);
        shown.setMessage(a.getString(R.string.program_loading));
        shown.setProgressStyle(android.app.ProgressDialog.STYLE_HORIZONTAL);
        shown.setMax(Math.max(1, p.mb));
        shown.setProgressNumberFormat("%1d / %2d MB");
        shown.setCancelable(false);
        shown.setButton(android.app.AlertDialog.BUTTON_NEGATIVE, a.getString(R.string.cancel), (d, w) -> cancelled = true);
        shown.show();
        download(p, new Listener() {
            @Override public void progress(Program x, long done, long all) {
                if (all > 0) shown.setMax((int) Math.max(1, all >> 20));
                shown.setProgress((int) (done >> 20));
            }
            @Override public void downloaded(Program x, String line) {
                a.runOnUiThread(() -> {
                    if (a.isDestroyed()) return;
                    shown.dismiss();
                    if (then != null) then.run();
                    else a.launch("C:\\Windows\\System32\\cmd.exe\t/c\t" + line);
                });
            }
            @Override public void failed(Program x, String why, boolean kept) {
                a.runOnUiThread(() -> {
                    if (a.isDestroyed()) return;
                    shown.dismiss();
                    if (!cancelled) fail(a, x, why);
                });
            }
        });
    }

    /** Downloads into Windows (ProgramData\PocketNT), resuming a .part, then hands back the install line. */
    void download(Program p, Listener listener) {
        if (ACTIVE.putIfAbsent(p.id, this) != null) {
            long[] at = PROGRESS.get(p.id);
            if (at != null) listener.progress(p, at[0], at[1]);
            return;  // already downloading: never a second copy of the same file
        }
        cancelled = false;
        if (root.getUsableSpace() < (p.needs + Math.max(p.mb, 50)) * 1_000_000L) {
            ACTIVE.remove(p.id, this);
            listener.failed(p, ctx.getString(R.string.program_space, p.needs + p.mb,
                    (int) (root.getUsableSpace() / 1_000_000L)), partial(p) > 0);
            return;
        }
        new Thread(() -> {
            String wrong = null, line = null;
            try {
                File folder = SevenZip.folder(ctx, root);
                File to = new File(folder, p.file);
                String first = p.id.equals("7zip") ? "" : SevenZip.first(ctx, root, (done, all) -> !cancelled);
                Download.get(ctx, p.address, p.sha256, to, (done, all) -> {
                    PROGRESS.put(p.id, new long[] {done, all});
                    listener.progress(p, done, all);
                    return !cancelled;
                });
                line = first + installLine(p, folder);
            } catch (IOException e) {
                wrong = String.valueOf(e.getMessage());
            }
            ACTIVE.remove(p.id, this);
            if (wrong == null) { PROGRESS.remove(p.id); listener.downloaded(p, line); }
            else listener.failed(p, wrong, partial(p) > 0);
        }, "pocketnt-program").start();
    }

    /**
     * The install script for one program, written beside the download so Windows runs it
     * in a visible window: unpack archives into Program Files, run MSI quietly, run EXE
     * installers with their winget silent switches, then a desktop and Start shortcut.
     * Root fix for programs that never opened: the script searches for the real program
     * file after installing and shortcuts that, instead of guessing a folder.
     */
    private String installLine(Program p, File folder) throws IOException {
        if (p.kind.equals("special")) return SevenZip.install(p.id);
        String dir = p.folder();
        StringBuilder s = new StringBuilder();
        s.append("@echo off\r\nsetlocal\r\ncd /d \"%~dp0\"\r\n");
        s.append("set Z=\"%ProgramFiles%\\7-Zip\\7z.exe\"\r\n");
        s.append("title Installing ").append(p.name).append("\r\n");
        s.append("echo.\r\necho   Installing ").append(p.name).append(". This window closes by itself when it is done.\r\necho.\r\n");
        String kind = p.kind;
        String lowerFile = p.file.toLowerCase(java.util.Locale.ROOT);
        if (lowerFile.endsWith(".zip") || lowerFile.endsWith(".7z")) kind = "zip";
        if (lowerFile.endsWith(".msi")) kind = "msi";
        switch (kind) {
            case "zip": case "portable":
                if (p.file.endsWith(".exe")) {  // a single portable program file
                    s.append("md \"%ProgramFiles%\\").append(dir).append("\" 2>nul\r\n");
                    s.append("copy /y \"").append(p.file).append("\" \"%ProgramFiles%\\").append(dir)
                     .append("\\").append(p.exeName).append("\" >nul || goto failed\r\n");
                } else {
                    s.append("rd /s /q \"").append(p.id).append("-tmp\" 2>nul\r\n");
                    s.append("%Z% x -y -bso0 -bsp1 \"").append(p.file).append("\" -o\"").append(p.id).append("-tmp\" || goto failed\r\n");
                    s.append("rd /s /q \"%ProgramFiles%\\").append(dir).append("\" 2>nul\r\n");
                    s.append("md \"%ProgramFiles%\" 2>nul\r\n");
                    if (!p.nested.isEmpty()) {
                        String nested = p.nested.replace('/', '\\');
                        s.append("if exist \"").append(p.id).append("-tmp\\").append(nested)
                         .append("\" move \"").append(p.id).append("-tmp\\").append(nested)
                         .append("\" \"%ProgramFiles%\\").append(dir).append("\\").append(p.exeName).append("\" >nul\r\n");
                    }
                    s.append("if not exist \"%ProgramFiles%\\").append(dir).append("\\").append(p.exeName)
                     .append("\" if exist \"").append(p.id).append("-tmp\\").append(p.exeName)
                     .append("\" move \"").append(p.id).append("-tmp\" \"%ProgramFiles%\\").append(dir).append("\" >nul\r\n");
                    s.append("if not exist \"%ProgramFiles%\\").append(dir).append("\\").append(p.exeName)
                     .append("\" for /d %%d in (\"").append(p.id).append("-tmp\\*\") do if exist \"%%d\\")
                     .append(p.exeName).append("\" move \"%%d\" \"%ProgramFiles%\\").append(dir).append("\" >nul\r\n");
                    s.append("if not exist \"%ProgramFiles%\\").append(dir).append("\\").append(p.exeName)
                     .append("\" move \"").append(p.id).append("-tmp\" \"%ProgramFiles%\\").append(dir).append("\" >nul\r\n");
                    s.append("rd /s /q \"").append(p.id).append("-tmp\" 2>nul\r\n");
                }
                break;
            case "msi":
                s.append("msiexec /i \"").append(p.file).append("\" /quiet /norestart\r\n");
                break;
            case "wix":
                if (p.file.toLowerCase(java.util.Locale.ROOT).endsWith(".msi"))
                    s.append("msiexec /i \"").append(p.file).append("\" /quiet /norestart\r\n");
                else
                    s.append("\"").append(p.file).append("\" ")
                     .append(p.silent.isEmpty() ? "/quiet /norestart" : p.silent.replace("\"", "")).append("\r\n");
                break;
            default:  // exe, inno, nullsoft, burn: the maker's installer, silent by kind
                String silent = p.silent;
                if (silent.isEmpty()) {
                    switch (p.kind) {
                        case "inno": silent = "/SP- /VERYSILENT /SUPPRESSMSGBOXES /NORESTART"; break;
                        case "burn": silent = "/quiet /norestart"; break;
                        default: silent = "/S"; break;  // nullsoft and plain exe
                    }
                }
                s.append("\"").append(p.file).append("\" ").append(silent.replace("\"", "")).append("\r\n");
                break;
        }
        // Lethal honesty: a failed installer must never write .done or lose the
        // downloaded file. 3010 and 1641 mean success, restart needed.
        if (!kind.equals("zip") && !kind.equals("portable")) {
            s.append("set RC=%ERRORLEVEL%\r\n");
            s.append("if not \"%RC%\"==\"0\" if not \"%RC%\"==\"3010\" if not \"%RC%\"==\"1641\" goto failed\r\n");
        }
        // Find the real program file wherever the installer put it, then shortcut it.
        s.append("set FOUND=\r\n");
        s.append("if exist \"%ProgramFiles%\\").append(dir).append("\\").append(p.exeName)
         .append("\" set FOUND=%ProgramFiles%\\").append(dir).append("\\").append(p.exeName).append("\r\n");
        // Generic names (3.exe, runtime.exe) match other programs: only the
        // program's own folder may vouch for them, never a global search.
        String base = p.exeName.toLowerCase(java.util.Locale.ROOT);
        boolean generic = base.matches("[0-9.]+\\.exe")
                || java.util.Arrays.asList("runtime.exe", "cli.exe", "sdk.exe", "beta.exe",
                        "preview.exe", "canary.exe", "x86.exe", "arm64.exe", "setup.exe").contains(base);
        if (!generic) {
            s.append("if not defined FOUND for /d %%d in (\"%ProgramFiles%\\*\") do if exist \"%%d\\").append(p.exeName)
             .append("\" set FOUND=%%d\\").append(p.exeName).append("\r\n");
            s.append("if not defined FOUND for /d %%d in (\"%ProgramFiles(x86)%\\*\") do if exist \"%%d\\").append(p.exeName)
             .append("\" set FOUND=%%d\\").append(p.exeName).append("\r\n");
        }
        s.append("if not defined FOUND echo   Installed. Open it from the Start menu in Windows.\r\n");
        s.append("if not defined FOUND echo ok>") .append(p.id).append(".done\r\nif not defined FOUND exit /b 0\r\n");
        s.append("powershell -NoProfile -Command \"$s = New-Object -ComObject WScript.Shell; foreach ($d in 'Desktop', 'Programs') { $l = $s.CreateShortcut((Join-Path ([Environment]::GetFolderPath($d)) '")
         .append(p.name.replace("'", "''")).append(".lnk')); $l.TargetPath = $env:FOUND; $l.WorkingDirectory = Split-Path $env:FOUND; $l.Save() }\"\r\n");
        s.append("del \"").append(p.file).append("\" 2>nul\r\n");
        s.append("echo ok>").append(p.id).append(".done\r\nexit /b 0\r\n");
        s.append(":failed\r\necho.\r\necho   This did not work. Is there enough free space on the phone? Please try again.\r\npause\r\nexit /b 1\r\n");
        File script = new File(folder, p.id + ".cmd");
        Files.write(script.toPath(), s.toString().getBytes(StandardCharsets.UTF_8));
        return "C:\\ProgramData\\PocketNT\\" + p.id + ".cmd";
    }

    private void fail(PanelActivity a, Program p, String why) {
        VioletDialog.show(a, a.getString(R.string.program_failed, p.name), why,
                a.getString(R.string.close), null, null);
    }
}
