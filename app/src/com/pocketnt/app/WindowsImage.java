package com.pocketnt.app;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.ParcelFileDescriptor;
import android.provider.MediaStore;
import android.system.ErrnoException;
import android.system.Os;
import android.system.OsConstants;
import android.util.Log;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * The Windows images PocketNT is made for. They are on Microsoft's servers, in one file for each language. The app
 * keeps its copy in the phone's Download/PocketNT, where the user sees it and where it outlives the app.
 */
final class WindowsImage {
    static final String VERSION = "26H2", EDITION = "Professional";
    static final String FOLDER = Environment.DIRECTORY_DOWNLOADS + "/PocketNT";
    private static final String SERVER = "http://dl.delivery.mp.microsoft.com/filestreamingservice/files/",
            BUILD_26H2 = "26300.10251.261209-2346.26h2_ge_release_svc_refresh_CLIENTCONSUMER_RET_A64FRE_";

    /** Another one takes a line here, and all of the tests with it. */
    static final WindowsImage[] ALL = {
            new WindowsImage(VERSION, BUILD_26H2, "en", "a59019b7-e04b-4a43-8182-4b30dbd9e1f2", "en-us", 6439436127L,
                    "72a1aa95966f4b077f97a048dcdbdc09166a9bb0b8a43effd384f3976783c77a"),
            new WindowsImage(VERSION, BUILD_26H2, "zh", "46ffa33a-ee7f-4ca7-83c8-1505e8816c76", "zh-cn", 6661209114L,
                    "b67c917daca0104ec1c01e35048f569026539d7f4ed082997d9200b7b055a795"),
            new WindowsImage(VERSION, BUILD_26H2, "ar", "de43fd8e-d02d-4b22-be2e-6fa35c8bc643", "ar-sa", 6404823326L,
                    "718d317583ab6503a5bb588c8a299886cc4dc0e3358687e8f08dc6d822d994b6"),
    };

    final String version;   // as Microsoft calls it
    final String language;  // of Android's locales that prefer it
    final String name;      // of the language, in the language itself
    final String url;
    final long size;
    final boolean custom;  // a file the user brought: not offered for download
    private final String stem, sha256;  // sha256 is null when no known sum exists for a custom file

    private WindowsImage(String version, String build, String language, String id, String culture, long size, String sha256) {
        this.version = version;
        this.language = language;
        this.name = switch (language) {
            case "zh" -> "简体中文";
            case "ar" -> "العربية";
            default -> "English";
        };
        this.url = SERVER + id + "/" + build + culture + ".esd";
        this.size = size;
        this.stem = "Windows11-" + version + "-Arm64-" + switch (language) {
            case "zh" -> "Chinese-Simplified";
            case "ar" -> "Arabic";
            default -> "English";
        };
        this.sha256 = sha256;
        this.custom = false;
    }

    private WindowsImage(String version, String language, String name, long size, String sha256) {
        this.version = version;
        this.language = language;
        this.name = name;
        this.url = "";
        this.size = size;
        this.stem = "Windows11-" + version + "-Arm64-custom";
        this.sha256 = sha256;
        this.custom = true;
    }

    /**
     * Files the user may bring that PocketNT does not download. The first is the exact
     * 26300.10253 CLIENTMULTI English ESD from woawin (size and SHA-256 as published there);
     * it contains a Professional ARM64 Client edition, which Setup.edition selects.
     */
    static final WindowsImage[] ACCEPTED = {
            ALL[0], ALL[1], ALL[2],
            new WindowsImage("26H2 (26300.10253)", "en", "English, CLIENTMULTI", 5688710298L,
                    "51bdfb9799a72acea4a25e54b165e0c737802834318631895be68967e5a44e29"),
    };

    /** Any other ESD the user insists on, Arabic 26300.10253 included if they obtain one.
     *  No known sum exists, so check() cannot verify it; Setup still requires a Professional
     *  ARM64 Client edition inside before installing, and the user is warned first. */
    static WindowsImage custom(long size) {
        return new WindowsImage("26H2", "custom", "custom ESD", size, null);
    }

    /** The one with this many bytes, which differ for all of them; null for a file that is none of them. */
    static WindowsImage ofSize(long size) {
        for (WindowsImage i : ACCEPTED) if (i.size == size) return i;
        return null;
    }

    /** The one in this language, or else the English one. */
    static WindowsImage of(String language) {
        for (WindowsImage i : ALL) if (i.language.equals(language)) return i;
        return ALL[0];
    }

    /** For the user: "26H2, English". */
    @Override public String toString() {
        return version + ", " + name;
    }

    // ---- The copy on the phone ----

    /** The whole file, null if it is not there. */
    Uri here(Context ctx) {
        Uri u = find(ctx, false);
        return u != null && sizeOf(ctx, u) == size ? u : null;
    }

    /** How much of an unfinished download there is. */
    long part(Context ctx) {
        Uri u = find(ctx, true);
        return u == null ? 0 : Math.max(0, sizeOf(ctx, u));
    }

    void delete(Context ctx) {
        for (boolean pending : new boolean[] {false, true}) {
            Uri u = find(ctx, pending);
            if (u != null) delete(ctx, u);
        }
    }

    static void delete(Context ctx, Uri u) {
        try {
            ctx.getContentResolver().delete(u, null, null);
        } catch (SecurityException e) {  // of an app that was removed since, as this one once
            Log.i(Kernel.TAG, "not deleted: " + e);
        }
    }

    private Uri find(Context ctx, boolean pending) {
        Uri all = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY);
        Bundle query = new Bundle();
        query.putString(ContentResolver.QUERY_ARG_SQL_SELECTION, "relative_path=? AND _display_name LIKE ? AND is_pending=?");
        query.putStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS,
                new String[] {FOLDER + "/", stem + "%", pending ? "1" : "0"});
        query.putInt(MediaStore.QUERY_ARG_MATCH_PENDING, MediaStore.MATCH_INCLUDE);
        try (Cursor c = ctx.getContentResolver().query(all, new String[] {MediaStore.MediaColumns._ID}, query, null)) {
            while (c != null && c.moveToNext()) {
                Uri u = ContentUris.withAppendedId(all, c.getLong(0));
                if (sizeOf(ctx, u) >= 0) return u;
            }
        }
        return null;
    }

    /** -1 for a file that is gone, or that Android does not let us read: it throws IllegalStateException for one in the trash. */
    static long sizeOf(Context ctx, Uri u) {
        try (ParcelFileDescriptor f = ctx.getContentResolver().openFileDescriptor(u, "r")) {
            return f == null ? -1 : f.getStatSize();
        } catch (IOException | RuntimeException e) {
            return -1;
        }
    }

    // ---- The download ----

    /** Microsoft's server does not have the file. */
    static final class Gone extends IOException {
    }

    static final class NoConnection extends IOException {
    }

    static final class Damaged extends IOException {
    }

    interface Progress {
        /** False ends the work. */
        boolean at(long done, long total, boolean waiting);
    }

    /** Downloads what is missing. The file stays pending, which other apps do not see, until it is checked. */
    Uri download(Context ctx, Progress progress) throws IOException, InterruptedException {
        Uri file = find(ctx, true);
        if (file == null) {
            ContentValues v = new ContentValues();
            v.put(MediaStore.MediaColumns.DISPLAY_NAME, stem + ".esd");
            v.put(MediaStore.MediaColumns.MIME_TYPE, "application/octet-stream");
            v.put(MediaStore.MediaColumns.RELATIVE_PATH, FOLDER);
            v.put(MediaStore.MediaColumns.IS_PENDING, 1);
            file = ctx.getContentResolver().insert(MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), v);
            if (file == null) throw new IOException(FOLDER);
        }
        try (ParcelFileDescriptor f = ctx.getContentResolver().openFileDescriptor(file, "rw")) {
            if (f == null) throw new IOException(FOLDER);
            long at = f.getStatSize(), moved = System.nanoTime();
            if (at > size) at = 0;
            while (at < size) {
                if (!progress.at(at, size, false)) throw new InterruptedException();
                final long before = at;
                try {
                    at = fetch(f, at, progress);
                } catch (Gone | Full e) {
                    throw e;
                } catch (IOException e) {
                    Log.i(Kernel.TAG, "download: " + e);
                    at = Math.min(f.getStatSize(), size);
                }
                if (at > before) moved = System.nanoTime();
                if (at >= size) break;
                if (System.nanoTime() - moved > 180e9) throw new NoConnection();
                for (int i = 0; i < 15; i++) {
                    if (!progress.at(at, size, true)) throw new InterruptedException();
                    Thread.sleep(200);
                }
            }
            f.getFileDescriptor().sync();
        }
        return file;
    }

    /** Writing failed: not the connection's fault. */
    private static final class Full extends IOException {
        Full(Throwable cause) {
            super(cause.getMessage(), cause);
        }
    }

    private long fetch(ParcelFileDescriptor f, long at, Progress progress) throws IOException, InterruptedException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        try {
            c.setConnectTimeout(15000);
            c.setReadTimeout(15000);
            c.setRequestProperty("User-Agent", "Android");
            c.setRequestProperty("Accept-Encoding", "identity");
            if (at > 0) c.setRequestProperty("Range", "bytes=" + at + "-");
            int code = c.getResponseCode();
            if (code == 403 || code == 404 || code == 410) throw new Gone();
            if (code == 200) at = 0;
            else if (code != 206) throw new IOException("status " + code);
            // A network's sign-in page would answer too, with something else.
            if (c.getContentLengthLong() != size - at) throw new IOException("length " + c.getContentLengthLong());
            try {
                Os.ftruncate(f.getFileDescriptor(), at);
                Os.lseek(f.getFileDescriptor(), at, OsConstants.SEEK_SET);
            } catch (ErrnoException e) {
                throw new Full(e);
            }
            try (InputStream in = c.getInputStream()) {
                FileOutputStream out = new FileOutputStream(f.getFileDescriptor());
                byte[] b = new byte[1 << 18];
                for (int n; at < size && (n = in.read(b, 0, (int) Math.min(b.length, size - at))) > 0; ) {
                    try {
                        out.write(b, 0, n);
                    } catch (IOException e) {
                        throw new Full(e);
                    }
                    at += n;
                    if (!progress.at(at, size, false)) throw new InterruptedException();
                }
            }
            return at;
        } finally {
            c.disconnect();
        }
    }

    /** The connection is not encrypted, and a file from elsewhere can be anything: only these very bytes will do. */
    void check(Context ctx, Uri file, Progress progress) throws IOException, InterruptedException {
        MessageDigest d;
        try {
            d = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IOException(e);
        }
        try (ParcelFileDescriptor f = ctx.getContentResolver().openFileDescriptor(file, "r")) {
            if (f == null) throw new IOException();
            FileInputStream in = new FileInputStream(f.getFileDescriptor());
            byte[] b = new byte[1 << 20];
            long at = 0;
            for (int n; (n = in.read(b)) > 0; ) {
                d.update(b, 0, n);
                at += n;
                if (!progress.at(at, size, false)) throw new InterruptedException();
            }
        }
        StringBuilder hex = new StringBuilder();
        for (byte x : d.digest()) hex.append(String.format("%02x", x));
        if (sha256 != null && !hex.toString().equals(sha256)) throw new Damaged();
    }

    /** From here on it is a file like any other in the folder. */
    static void publish(Context ctx, Uri file) {
        ContentValues v = new ContentValues();
        v.put(MediaStore.MediaColumns.IS_PENDING, 0);
        ctx.getContentResolver().update(file, v, null, null);
    }
}
