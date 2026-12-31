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
import java.util.Locale;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/**
 * The Windows images PocketNT is made for. They are on Microsoft's servers, in one file for each language. The app
 * keeps its copy in the phone's Download/PocketNT, where the user sees it and where it outlives the app.
 */
final class WindowsImage {
    static final String VERSION = "26H2", EDITION = "Professional";
    static final String FOLDER = Environment.DIRECTORY_DOWNLOADS + "/PocketNT";
    private static final String SERVER = "http://dl.delivery.mp.microsoft.com/filestreamingservice/files/",
            BUILD_26H2 = "26300.10251.261209-2346.26h2_ge_release_svc_refresh_CLIENTCONSUMER_RET_A64FRE_";

    /** Another one takes a line here, from Microsoft's catalogue (docs/windows-image.md), and a run of scripts/test_language.sh. */
    static final WindowsImage[] ALL = {
            new WindowsImage(VERSION, BUILD_26H2, "en", "English", "English", "a59019b7-e04b-4a43-8182-4b30dbd9e1f2", "en-us", 6439436127L,
                    "72a1aa95966f4b077f97a048dcdbdc09166a9bb0b8a43effd384f3976783c77a", "ce3a21e81870f04c3a1513720945b02568165668"),
            new WindowsImage(VERSION, BUILD_26H2, "zh", "简体中文", "Chinese-Simplified", "46ffa33a-ee7f-4ca7-83c8-1505e8816c76", "zh-cn", 6661209114L,
                    "b67c917daca0104ec1c01e35048f569026539d7f4ed082997d9200b7b055a795", "ba78411af7992462e79a5b2fc803c870c1cc4e9e"),
            new WindowsImage(VERSION, BUILD_26H2, "cs", "Čeština", "Czech", "d92b1ee1-4bbe-4281-b9b6-004e64028c81", "cs-cz", 6340174013L,
                    "e974ab13e42a1ede215644d3866fb3496e52dc906269337e0bc3b2af6393d08e", null),
            new WindowsImage(VERSION, BUILD_26H2, "de", "Deutsch", "German", "a5341bd8-e05a-461c-931a-7191a97b8cff", "de-de", 6469342677L,
                    "f3edbd771e9999ba9ad546b6f67d8064c3f1275866fad9bdcbcd770a0b09d082", null),
            new WindowsImage(VERSION, BUILD_26H2, "es", "Español", "Spanish", "c28d1a93-6df8-48e5-b904-a8d0d7d6aa4f", "es-es", 6472373109L,
                    "ac16534403a3ffd83823090d0eed03b4f7db6ee8ea6d0fe9c90bb344603a97ac", "02c65f012f326a846a98e04ec2572cee52bbc512"),
            new WindowsImage(VERSION, BUILD_26H2, "fr", "Français", "French", "5957d0b6-ace4-4fb7-91d8-030be41ec3dc", "fr-fr", 6489542634L,
                    "a5df3a17177b51e7448dd14daa98b5a2e471bd10355f49e9c50106ebb4e72323", null),
            new WindowsImage(VERSION, BUILD_26H2, "it", "Italiano", "Italian", "b493fa05-4ff4-48d3-8b3c-c64d9caabaf0", "it-it", 6374838915L,
                    "5ec780825ed3d7b1380c446d849beb4ace7f30486cdb645ff1c678322e99c582", null),
            new WindowsImage(VERSION, BUILD_26H2, "nl", "Nederlands", "Dutch", "221af3d8-60f4-4b57-ab72-0d2ac96f2302", "nl-nl", 6336109980L,
                    "cfc6595e4ca10a4e924056151dc30236b07361fc2a5505eb24ec4515656740b8", null),
            new WindowsImage(VERSION, BUILD_26H2, "pl", "Polski", "Polish", "1cfacdf1-461a-46dc-85e5-3525163417a0", "pl-pl", 6369858361L,
                    "65fbe204df1e8ae1a985dc5d989757803cbfbac5c073ada3e1bf1a1a7d8c23c4", null),
            new WindowsImage(VERSION, BUILD_26H2, "pt", "Português (Brasil)", "Portuguese-Brazil", "a88db6c5-2f70-4f5e-8d0f-ac2d045622e4", "pt-br", 6418435708L,
                    "703d180e7926c5f8925437f409908ed5168343c4369187a2a384d568e7796f4b", null),
            new WindowsImage(VERSION, BUILD_26H2, "ro", "Română", "Romanian", "bad3e093-79e6-4e07-bb73-f28bc27b1e5f", "ro-ro", 6292128484L,
                    "33364f7b034f7ea403fd6fd42314ff755196d8c352dfa008063e2d08ce4857be", null),
            new WindowsImage(VERSION, BUILD_26H2, "tr", "Türkçe", "Turkish", "79dc69d6-8580-4965-b023-f091077d6696", "tr-tr", 6351591531L,
                    "a89b36e5f53dbf3a81fa53f565be3b677870065ec876894d2a651bdb7cfe4896", null),
            new WindowsImage(VERSION, BUILD_26H2, "ru", "Русский", "Russian", "be2c279f-ab4e-424e-8e25-4267630d575b", "ru-ru", 6404653397L,
                    "d9d61be7bc21bfd3150a61bbbaf0207acd4320783191d7ae966bb611f0c8cee4", null),
            new WindowsImage(VERSION, BUILD_26H2, "uk", "Українська", "Ukrainian", "9d89dfaf-70d5-461e-b036-18877d0acb77", "uk-ua", 6338432100L,
                    "eaa6eeb71b622603cbf01f8aa12fe6e94c74a848b26137a08ce9ca955300adb3", null),
            new WindowsImage(VERSION, BUILD_26H2, "th", "ไทย", "Thai", "2a1acf89-fc64-4fcf-a79d-6752d9fc0dd5", "th-th", 6351661769L,
                    "f66209077f76c5a3bc8bffffb0e2a4bf5f677ef52e0ff93580c6ebbe1fd63bd0", null),
            new WindowsImage(VERSION, BUILD_26H2, "ar", "العربية", "Arabic", "de43fd8e-d02d-4b22-be2e-6fa35c8bc643", "ar-sa", 6404823326L,
                    "718d317583ab6503a5bb588c8a299886cc4dc0e3358687e8f08dc6d822d994b6", null),
            new WindowsImage(VERSION, BUILD_26H2, "ja", "日本語", "Japanese", "bafa0a96-ff13-47cd-bc61-bae4222b259c", "ja-jp", 6563094951L,
                    "03da463568f6b75b148de76ea78956222dcb8ad4bffd6c3e7d9118537a699f95", null),
            new WindowsImage(VERSION, BUILD_26H2, "ko", "한국어", "Korean", "9c068c8a-3956-42f8-a3cd-fdcab3b80e42", "ko-kr", 6378238619L,
                    "23a47a31e87698c77409a1d4f1fa5d564be7099dc898ad6e6e3cd630301ae62c", null),
            new WindowsImage(VERSION, BUILD_26H2, "zh-Hant", "繁體中文", "Chinese-Traditional", "b5ffe614-0f60-46e5-9374-e6ebfe4873c2", "zh-tw", 6558194981L,
                    "982b22a43059c6800b8026e8b1ca1942b3a97663843d2fab0ee23151b690e757", null),
    };

    final String version;   // as Microsoft calls it
    final String language;  // of Android's locales that prefer it; zh is Simplified Chinese
    final String name;      // of the language, in the language itself
    final String url;
    final long size;
    final String x86;       // the number `pntsetup add ... x86` has for its 32-bit part; null where every Windows was installed with that
    final boolean custom;  // a file the user brought: not offered for download
    private final String stem, sha256;  // sha256 is null when no known sum exists for a custom file

    private WindowsImage(String version, String build, String language, String name, String file, String id, String culture, long size,
                         String sha256, String x86) {
        this.version = version;
        this.language = language;
        this.name = name;
        this.url = SERVER + id + "/" + build + culture + ".esd";
        this.size = size;
        this.stem = "Windows11-" + version + "-Arm64-" + file;
        this.sha256 = sha256;
        this.x86 = x86;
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
        this.x86 = null;
        this.custom = true;
    }

    /** Files the user may bring that PocketNT does not download, the exact 26300.10253 CLIENTMULTI English ESD included. */
    static final WindowsImage[] ACCEPTED = java.util.stream.Stream.concat(java.util.Arrays.stream(ALL),
            java.util.stream.Stream.of(new WindowsImage("26H2 (26300.10253)", "en", "English, CLIENTMULTI",
                    5688710298L, "51bdfb9799a72acea4a25e54b165e0c737802834318631895be68967e5a44e29")))
            .toArray(WindowsImage[]::new);

    /** Any other ESD, WIM or ISO the user insists on, with a warning first and no known sum to check. */
    static WindowsImage custom(long size) {
        return new WindowsImage("26H2", "custom", "custom file", size, null);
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

    /** The one for somebody who reads this. */
    static WindowsImage of(Locale l) {
        return of(Language.script(l).equals("Hant") ? "zh-Hant" : l.getLanguage());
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
        if (u == null) { clearSegments(ctx); return 0; }  // no file, no ghost progress
        long[] segments = segmentState(ctx);
        if (segments != null) return sum(segments);
        return Math.max(0, sizeOf(ctx, u));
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
            long[] segments = segmentState(ctx);
            if (segments != null) at = sum(segments);
            while (at < size) {
                if (!progress.at(at, size, false)) throw new InterruptedException();
                final long before = at;
                try {
                    at = segments != null || before == 0 ? fetchParallel(ctx, f, progress) : fetch(f, at, progress);
                    segments = segmentState(ctx);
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
            clearSegments(ctx);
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

    private String segmentKey() { return "download segments " + stem; }

    private long[] segmentState(Context ctx) {
        String saved = ctx.getSharedPreferences("pocketnt", Context.MODE_PRIVATE).getString(segmentKey(), null);
        if (saved == null) return null;
        String[] parts = saved.split(",");
        if (parts.length != 4) return null;
        long[] out = new long[4];
        try {
            for (int i = 0; i < 4; i++) out[i] = Long.parseLong(parts[i]);
        } catch (NumberFormatException e) {
            return null;
        }
        return out;
    }

    private void saveSegments(Context ctx, long[] done) {
        StringBuilder value = new StringBuilder();
        for (int i = 0; i < done.length; i++) {
            if (i > 0) value.append(',');
            value.append(done[i]);
        }
        ctx.getSharedPreferences("pocketnt", Context.MODE_PRIVATE).edit()
                .putString(segmentKey(), value.toString()).apply();
    }

    private void clearSegments(Context ctx) {
        ctx.getSharedPreferences("pocketnt", Context.MODE_PRIVATE).edit().remove(segmentKey()).apply();
    }

    private static long sum(long[] values) {
        long total = 0;
        for (long value : values) total += value;
        return total;
    }

    /**
     * Four direct Range connections to Microsoft at once. Segment progress is saved,
     * so an interrupted image resumes every segment instead of starting again.
     */
    private long fetchParallel(Context ctx, ParcelFileDescriptor f, Progress progress)
            throws IOException, InterruptedException {
        int count = 4;
        long each = (size + count - 1) / count;
        long[] loaded = segmentState(ctx);
        final long[] done = loaded == null ? new long[count] : loaded;
        for (int i = 0; i < count; i++) {
            long length = Math.min(size, (i + 1) * each) - i * each;
            if (done[i] < 0 || done[i] > length) done[i] = 0;
        }
        try {
            Os.ftruncate(f.getFileDescriptor(), size);
        } catch (ErrnoException e) {
            throw new Full(e);
        }
        saveSegments(ctx, done);
        AtomicLong totalDone = new AtomicLong(sum(done));
        AtomicBoolean cancelled = new AtomicBoolean();
        List<Thread> threads = new ArrayList<>();
        List<IOException> failures = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            final int index = i;
            final long start = i * each;
            final long end = Math.min(size, start + each);
            Thread thread = new Thread(() -> {
                try {
                    long at = start + done[index];
                    if (at >= end) return;
                    HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                    try {
                        c.setConnectTimeout(15000);
                        c.setReadTimeout(30000);
                        c.setRequestProperty("User-Agent", "Android");
                        c.setRequestProperty("Accept-Encoding", "identity");
                        c.setRequestProperty("Range", "bytes=" + at + "-" + (end - 1));
                        int code = c.getResponseCode();
                        if (code == 403 || code == 404 || code == 410) throw new Gone();
                        if (code != 206 || c.getContentLengthLong() != end - at)
                            throw new IOException("status " + code + ", length " + c.getContentLengthLong());
                        try (InputStream in = c.getInputStream()) {
                            byte[] b = new byte[1 << 18];
                            for (int n; at < end && (n = in.read(b, 0, (int) Math.min(b.length, end - at))) > 0; ) {
                                try {
                                    ByteBuffer buffer = ByteBuffer.wrap(b, 0, n);
                                    long position = at;
                                    while (buffer.hasRemaining())
                                        position += Os.pwrite(f.getFileDescriptor(), buffer, position);
                                } catch (ErrnoException e) {
                                    throw new Full(e);
                                }
                                at += n;
                                synchronized (done) {
                                    done[index] = at - start;
                                    saveSegments(ctx, done);
                                }
                                if (!progress.at(totalDone.addAndGet(n), size, false)) {
                                    cancelled.set(true);
                                    return;
                                }
                            }
                        }
                        if (at < end && !cancelled.get()) throw new IOException("short segment " + index);
                    } finally {
                        c.disconnect();
                    }
                } catch (IOException e) {
                    // Retry this segment from where it stopped, a few times,
                    // before the whole image is allowed to fail.
                    boolean recovered = false;
                    for (int attempt = 0; attempt < 4 && !cancelled.get() && !recovered; attempt++) {
                        try {
                            Thread.sleep(1500L * (attempt + 1));
                            long at = start + done[index];
                            if (at >= end) { recovered = true; break; }
                            HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                            try {
                                c.setConnectTimeout(15000);
                                c.setReadTimeout(30000);
                                c.setRequestProperty("User-Agent", "Android");
                                c.setRequestProperty("Accept-Encoding", "identity");
                                c.setRequestProperty("Range", "bytes=" + at + "-" + (end - 1));
                                int code = c.getResponseCode();
                                if (code != 206 || c.getContentLengthLong() != end - at)
                                    throw new IOException("status " + code);
                                try (InputStream in = c.getInputStream()) {
                                    byte[] b = new byte[1 << 18];
                                    for (int n; at < end && (n = in.read(b, 0, (int) Math.min(b.length, end - at))) > 0; ) {
                                        ByteBuffer buffer = ByteBuffer.wrap(b, 0, n);
                                        long position = at;
                                        while (buffer.hasRemaining())
                                            position += Os.pwrite(f.getFileDescriptor(), buffer, position);
                                        at += n;
                                        synchronized (done) { done[index] = at - start; saveSegments(ctx, done); }
                                        if (!progress.at(totalDone.addAndGet(n), size, false)) {
                                            cancelled.set(true);
                                            return;
                                        }
                                    }
                                }
                                recovered = at >= end;
                            } finally { c.disconnect(); }
                        } catch (Exception retry) {
                            if (retry instanceof Gone || retry instanceof Full) break;
                        }
                    }
                    if (!recovered && !cancelled.get())
                        synchronized (failures) { failures.add(e); }
                }
            }, "pocketnt-windows-" + i);
            threads.add(thread);
        }
        for (Thread thread : threads) thread.start();
        for (Thread thread : threads) thread.join();
        synchronized (done) { saveSegments(ctx, done); }
        if (cancelled.get()) throw new InterruptedException();
        for (IOException failure : failures) {
            if (failure instanceof Gone || failure instanceof Full) throw failure;
        }
        if (!failures.isEmpty()) throw failures.get(0);
        return sum(done);
    }

    /** Some of its bytes, which are not checked: that is up to who reads the image. */
    byte[] piece(long at, int n) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(15000);
        c.setRequestProperty("User-Agent", "Android");
        c.setRequestProperty("Accept-Encoding", "identity");
        c.setRequestProperty("Range", "bytes=" + at + "-" + (at + n - 1));
        int code = c.getResponseCode();
        if (code == 403 || code == 404 || code == 410) throw new Gone();
        if (code != 206 || c.getContentLengthLong() != n) throw new IOException("status " + code + ", length " + c.getContentLengthLong());
        byte[] b = new byte[n];
        try (InputStream in = c.getInputStream()) {  // read to its end, the connection serves the next one too
            new java.io.DataInputStream(in).readFully(b);
        }
        return b;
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
