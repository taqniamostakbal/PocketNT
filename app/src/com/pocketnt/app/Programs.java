package com.pocketnt.app;

import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Context;

import java.io.File;
import java.io.IOException;

/**
 * The PocketNT store catalogue: programs known to work, each downloaded from its maker's own
 * official site as an ARM64 build where there is one, otherwise x64 for Prism, then installed
 * inside Windows by res/raw/get.cmd in a window the user sees. Downloads resume after a cancel
 * or a lost connection instead of starting again.
 */
final class Programs {
    static final class Program {
        final String id, name, address, file, exe, sha256, arch;
        final int what, category, icon, color;
        final int mb, needs;  // the download, and the space installing takes

        Program(String id, String name, int what, int category, int icon, String arch, int color,
                String file, String exe, int mb, int needs, String sha256, String address) {
            this.id = id;
            this.name = name;
            this.what = what;
            this.category = category;
            this.icon = icon;
            this.arch = arch;
            this.color = color;
            this.file = file;
            this.exe = exe;
            this.mb = mb;
            this.needs = needs;
            this.sha256 = sha256;
            this.address = address;
        }

        String host() { return address.split("/")[2]; }
    }

    private static final Program SEVEN_ZIP = new Program("7zip", "7-Zip", R.string.program_archives,
            R.string.store_cat_tools, R.drawable.store_7zip, "ARM64", 0xFF7C3AED, SevenZip.FILE, SevenZip.EXE,
            2, 10, SevenZip.SHA256, SevenZip.ADDRESS);

    static final Program[] ALL = {
        new Program("chrome", "Google Chrome", R.string.program_browser, R.string.store_cat_browser, R.drawable.store_chrome,
                "ARM64", 0xFF2563EB, "chrome.msi", "Google/Chrome/Application/chrome.exe",
                171, 1500, null, "https://dl.google.com/dl/chrome/install/googlechromestandaloneenterprise_arm64.msi"),
        new Program("vscode", "Visual Studio Code", R.string.program_code, R.string.store_cat_dev, R.drawable.store_vscode,
                "ARM64", 0xFF0EA5E9, "vscode.zip", "VSCode/Code.exe",
                328, 1800, null, "https://update.code.visualstudio.com/latest/win32-arm64-archive/stable"),
        new Program("libreoffice", "LibreOffice", R.string.program_office, R.string.store_cat_office, R.drawable.store_libreoffice,
                "ARM64", 0xFF059669, "libreoffice.msi", "LibreOffice/program/soffice.exe",
                350, 2500, null, "https://download.documentfoundation.org/libreoffice/stable/26.8.4/win/aarch64/LibreOffice_26.8.4_Win_aarch64.msi"),
        new Program("vlc", "VLC", R.string.program_video, R.string.store_cat_media, R.drawable.store_vlc,
                "ARM64", 0xFFF59E0B, "vlc.7z", "VideoLAN/VLC/vlc.exe",
                34, 350, "4c448ca4995bafc4954a4c929bc7dad756eb0a234afc9d58946ad05b8fe51389",
                "https://download.videolan.org/pub/videolan/vlc/3.0.24/winarm64/vlc-3.0.24-winarm64.7z"),
        new Program("audacity", "Audacity", R.string.program_audio, R.string.store_cat_media, R.drawable.store_audacity,
                "x64", 0xFFEC4899, "audacity.7z", "Audacity/Audacity.exe",
                43, 500, "6f375602254672b4f0db959e8b1e6fd46a97462aeab85b7ff21e1e9d9a54c5b3",
                "https://github.com/audacity/audacity/releases/download/Audacity-4.0.2/audacity-win-4.0.2-x86_64.7z"),
        new Program("mpchc", "MPC-HC", R.string.program_video, R.string.store_cat_media, R.drawable.store_mpchc,
                "x64", 0xFF8B5CF6, "mpchc.zip", "MPC-HC/mpc-hc64.exe",
                29, 200, "4b4cc555caefa144e051f0f2a76bad4e54175c522354fcba62834536fc33dbcb",
                "https://github.com/clsid2/mpc-hc/releases/download/2.8.7/MPC-HC.2.8.7.x64.zip"),
        new Program("notepadpp", "Notepad++", R.string.program_text, R.string.store_cat_text, R.drawable.store_notepadpp,
                "ARM64", 0xFF22C55E, "notepadpp.zip", "Notepad++/notepad++.exe",
                8, 60, "de0c5d1f15ccbdeac05421e1c282cb3d7e2da97bac674efa576d8ace04a5f20b",
                "https://github.com/notepad-plus-plus/notepad-plus-plus/releases/download/v8.9.9.1/npp.8.9.9.1.portable.arm64.zip"),
        new Program("sumatra", "SumatraPDF", R.string.program_pdf, R.string.store_cat_office, R.drawable.store_sumatra,
                "ARM64", 0xFFF97316, "sumatra.zip", "SumatraPDF/SumatraPDF.exe",
                9, 60, "f21091ca6741e4049b0ca375121708a7959803d39336f0468084808943667ffe",
                "https://www.sumatrapdfreader.org/dl/rel/3.6.1/SumatraPDF-3.6.1-arm64.zip"),
        new Program("git", "Git", R.string.program_git, R.string.store_cat_dev, R.drawable.store_git,
                "ARM64", 0xFFEF4444, "mingit.zip", "MinGit/cmd/git.exe",
                49, 400, "84ae1d8b39131a6ad363004a3681cc9fa7490ce8eb82bc4f956fa047a2701caf",
                "https://github.com/git-for-windows/git/releases/download/v2.56.1.windows.2/MinGit-2.56.1.2-arm64.zip"),
        new Program("powershell", "PowerShell", R.string.program_shell, R.string.store_cat_dev, R.drawable.store_powershell,
                "ARM64", 0xFF334155, "powershell.zip", "PowerShell/pwsh.exe",
                103, 600, "b0717912547d5ec7c1cf02ab61543fe1034ac6d1e91a4bba96d317cab5b9fe42",
                "https://github.com/PowerShell/PowerShell/releases/download/v7.7.1/PowerShell-7.7.1-win-arm64.zip"),
        new Program("edit", "Edit", R.string.program_text, R.string.store_cat_text, R.drawable.store_edit,
                "ARM64", 0xFF14B8A6, "edit.zip", "Edit/edit.exe",
                2, 30, "0213a8eac7a7b84a77e83a1c1d8adf0b42d0b41edb5a4f2b3040e5945b5319f0",
                "https://github.com/microsoft/edit/releases/download/v2.1.0/edit-2.1.0-aarch64-windows.zip"),
        SEVEN_ZIP,
    };

    interface Listener {
        void progress(Program p, long done, long all);
        void downloaded(Program p, String commandLine);
        void failed(Program p, String why, boolean keptForResume);
    }

    private final Context ctx;
    private final File root;
    private volatile boolean cancelled;

    Programs(Context ctx, File root) {
        this.ctx = ctx;
        this.root = root;
    }

    static void show(MainActivity a, File root) {
        a.startActivity(new android.content.Intent(a, StoreActivity.class));
    }

    /** The programs in a 32-bit installer. 7-Zip takes them out, and is asked for if it is not there. */
    static void unpack(PanelActivity a, File root, String installer) {
        Programs all = new Programs(a, root);
        Runnable go = () -> a.launch("pntshell.exe\tunpack\t" + installer);
        if (SevenZip.there(root)) go.run();
        else all.ask(a, SEVEN_ZIP, go);
    }

    boolean has(Program p) {
        return new File(root, "Program Files/" + p.exe).isFile();
    }

    /** Bytes of an interrupted download waiting inside Windows, 0 when there is none. */
    long partial(Program p) {
        return Download.partial(new File(root, "ProgramData/PocketNT/" + p.file));
    }

    void cancel() { cancelled = true; }

    private void ask(PanelActivity a, Program p, Runnable then) {
        new AlertDialog.Builder(a).setTitle(p.name)
                .setMessage(a.getString(R.string.program_about, p.host(), p.mb, p.needs))
                .setPositiveButton(has(p) ? R.string.program_again : R.string.program_get,
                        (d, w) -> getDialog(a, p, then))
                .setNegativeButton(R.string.cancel, null).show();
    }

    @SuppressWarnings("deprecation")
    private void getDialog(PanelActivity a, Program p, Runnable then) {
        ProgressDialog shown = new ProgressDialog(a);
        shown.setTitle(p.name);
        shown.setMessage(a.getString(R.string.program_loading));
        shown.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL);
        shown.setMax(Math.max(1, p.mb));
        shown.setProgressNumberFormat("%1d / %2d MB");
        shown.setCancelable(false);
        shown.setButton(AlertDialog.BUTTON_NEGATIVE, a.getString(R.string.cancel), (d, w) -> cancelled = true);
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
        cancelled = false;
        if (root.getUsableSpace() < (p.needs + p.mb) * 1_000_000L) {
            listener.failed(p, ctx.getString(R.string.program_space, p.needs + p.mb), partial(p) > 0);
            return;
        }
        new Thread(() -> {
            String wrong = null, line = null;
            try {
                File to = new File(SevenZip.folder(ctx, root), p.file);
                String first = p == SEVEN_ZIP ? "" : SevenZip.first(ctx, root, (done, all) -> !cancelled);
                Download.get(ctx, p.address, p.sha256, to, (done, all) -> {
                    listener.progress(p, done, all);
                    return !cancelled;
                });
                line = first + SevenZip.install(p.id);
            } catch (IOException e) {
                wrong = String.valueOf(e.getMessage());
            }
            if (wrong == null) listener.downloaded(p, line);
            else listener.failed(p, wrong, partial(p) > 0);
        }, "pocketnt-program").start();
    }

    private void fail(PanelActivity a, Program p, String why) {
        new AlertDialog.Builder(a).setTitle(a.getString(R.string.program_failed, p.name)).setMessage(why)
                .setPositiveButton(R.string.close, null).show();
    }
}
