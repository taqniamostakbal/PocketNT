package com.pocketnt.app;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.util.Log;
import android.widget.Toast;

import java.io.File;
import java.io.IOException;
import java.util.Locale;

/**
 * What Windows needs for 32-bit programs, for those who installed it with a PocketNT before 0.2.5. It comes from the image
 * Windows was made from: at once if that is still on the phone, else from Microsoft's server, once the user agreed.
 */
final class Programs32 {
    private static final long SIZE = 1_300_000_000L;      // on the phone
    private static final long DOWNLOAD = 3_500_000_000L;  // of the image: it has the files in pieces with many others

    private static volatile boolean working, cancelled;
    private static volatile Process process;
    private static volatile int percent;

    private Programs32() { }

    private static File last(Kernel k) {
        return new File(k.root(), "Windows/SysWOW64/ntdll.dll");
    }

    static boolean missing(Kernel k) {
        return k.installed() && !last(k).isFile();
    }

    static boolean working() {
        return working;
    }

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences("app", Context.MODE_PRIVATE);
    }

    /** The image this Windows is from; null if it is of another version, or was made on a computer. */
    private static WindowsImage image(Context ctx) {
        if (!WindowsImage.VERSION.equals(prefs(ctx).getString("windows version", null))) return null;
        WindowsImage i = WindowsImage.of(prefs(ctx).getString("windows language", "en"));
        return i.x86 == null ? null : i;
    }

    /** At the start, with the desktop there. True if it has something to say. */
    static boolean look(MainActivity a) {
        Kernel k = a.session.kernel;
        if (working || !missing(k)) return false;
        WindowsImage image = image(a);
        if (image == null) return false;
        Uri here = image.here(a);
        if (here != null && k.root().getUsableSpace() > SIZE) {
            begin(a, image, here);
            return false;
        }
        if (prefs(a).getBoolean("told of 32", false)) return false;
        show(a);
        return true;
    }

    /** Asks, or says how far it is. */
    static void show(PanelActivity a) {
        if (working) {
            new AlertDialog.Builder(a).setTitle(R.string.bar_32).setMessage(a.getString(R.string.add32_working, percent))
                    .setPositiveButton(R.string.next, null)
                    .setNegativeButton(R.string.add32_stop, (d, w) -> cancel()).show();
            return;
        }
        WindowsImage image = image(a);
        if (image == null) {
            new AlertDialog.Builder(a).setTitle(R.string.bar_32).setMessage(R.string.add32_again).setPositiveButton(R.string.next, null).show();
            return;
        }
        Uri here = image.here(a);
        String text = here != null ? a.getString(R.string.add32_here, gb(SIZE)) : a.getString(R.string.add32_download, gb(DOWNLOAD), gb(SIZE));
        new AlertDialog.Builder(a).setTitle(R.string.bar_32).setMessage(text)
                .setPositiveButton(R.string.add32_add, (d, w) -> begin(a, image, here))
                .setNegativeButton(R.string.later, (d, w) -> d.cancel())
                .setOnCancelListener(d -> prefs(a).edit().putBoolean("told of 32", true).apply()).show();
    }

    static void cancel() {
        cancelled = true;
        Process p = process;
        if (p != null) p.destroy();
    }

    private static void begin(PanelActivity a, WindowsImage image, Uri here) {
        Kernel k = a.session.kernel;
        Context ctx = a.getApplicationContext();
        long free = k.root().getUsableSpace();
        if (free < SIZE) {
            Toast.makeText(ctx, ctx.getString(R.string.error_space, gb(SIZE), gb(free)), Toast.LENGTH_LONG).show();
            return;
        }
        if (working) return;
        working = true;
        cancelled = false;
        percent = 0;
        Toast.makeText(ctx, R.string.add32_begins, Toast.LENGTH_LONG).show();
        new Thread(() -> {
            String said = null;
            try {
                add(ctx, k, image, here);
                said = ctx.getString(R.string.add32_done);
            } catch (InterruptedException e) {
                Log.i(Kernel.TAG, "the 32-bit part: stopped");
            } catch (WindowsImage.Gone e) {
                said = ctx.getString(R.string.error_gone);
            } catch (IOException | RuntimeException e) {
                Log.i(Kernel.TAG, "the 32-bit part", e);
                said = ctx.getString(R.string.add32_failed, e.getMessage());
            }
            process = null;
            working = false;
            String s = said;
            if (s != null) new Handler(Looper.getMainLooper()).post(() -> Toast.makeText(ctx, s, Toast.LENGTH_LONG).show());
        }, "pocketnt-32").start();
    }

    private static void add(Context ctx, Kernel k, WindowsImage image, Uri here) throws IOException, InterruptedException {
        File made = new File(ctx.getFilesDir(), "x86.new");  // what an earlier try left there is used
        if (!made.isDirectory() && !made.mkdirs()) throw new IOException("mkdir " + made);
        if (here != null) {
            try (ParcelFileDescriptor f = ctx.getContentResolver().openFileDescriptor(here, "r")) {
                if (f == null) throw new IOException(ctx.getString(R.string.error_open));
                unpack(ctx, k, image, f, made);
            }
        } else {
            try (RemoteImage r = new RemoteImage(ctx, image, () -> !cancelled)) {
                try {
                    unpack(ctx, k, image, r.file, made);
                } catch (IOException e) {
                    if (r.gone) throw new WindowsImage.Gone();
                    throw e;
                }
            }
        }
        File ntdll = new File(made, "Windows/SysWOW64/ntdll.dll"), aside = new File(made, "ntdll.dll");
        if (!ntdll.isFile() && !aside.isFile()) throw new IOException("ntdll.dll");
        if (ntdll.isFile() && !ntdll.renameTo(aside)) throw new IOException("rename " + ntdll);
        for (String top : new String[] {"Windows", "Program Files (x86)"}) move(new File(made, top), new File(k.root(), top));
        k.updatePrograms();
        if (!aside.renameTo(last(k))) throw new IOException("rename " + aside);  // now it counts
        Kernel.deleteTree(made);
    }

    private static void unpack(Context ctx, Kernel k, WindowsImage image, ParcelFileDescriptor f, File made) throws IOException, InterruptedException {
        long[] total = {0};
        boolean[] right = {false};
        String edition = null;
        for (String line : Unpacker.run(ctx, f, Programs32::wanted, null, "list", "-")) {
            String[] v = line.split("\t", -1);
            if (v.length >= 7 && v[1].equals(WindowsImage.EDITION) && v[6].equals("Client") && v[4].equals("12")) edition = v[0];
        }
        if (edition == null) throw new WindowsImage.Damaged();
        Unpacker.run(ctx, f, Programs32::wanted, line -> {
            // The connection is not encrypted. This number stands for all that is unpacked.
            if (line.startsWith("contents ")) right[0] = line.substring(9).equals(image.x86);
            else if (line.startsWith("total ")) total[0] = Long.parseLong(line.substring(6));
            else if (line.startsWith("done ") && total[0] > 0) percent = (int) (Long.parseLong(line.substring(5)) * 100 / total[0]);
            Process p = process;
            if (!right[0] && p != null) p.destroy();
        }, "add", "-", edition, made.getAbsolutePath(), "x86", k.root().getAbsolutePath());
        if (!right[0]) throw new WindowsImage.Damaged();
    }

    private static boolean wanted(Process p) {
        process = p;
        return !cancelled;
    }

    /** What is there already stays: it may be a program's, or newer. */
    private static void move(File from, File to) throws IOException {
        if (!from.exists()) return;
        if (!to.exists()) {
            if (!from.renameTo(to)) throw new IOException("rename " + from);
            return;
        }
        File[] all = from.isDirectory() && to.isDirectory() ? from.listFiles() : null;
        if (all != null) for (File f : all) move(f, new File(to, f.getName()));
    }

    private static String gb(long bytes) {
        return String.format(Locale.getDefault(), "%.1f GB", bytes / 1e9);
    }
}
