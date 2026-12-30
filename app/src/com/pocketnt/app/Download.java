package com.pocketnt.app;

import android.content.Context;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/**
 * A file from its maker's site. It is there under its name only when it is whole.
 * An interrupted download stays as a .part file and the next try resumes it with
 * an HTTP Range request where the server allows that; where it does not, the
 * download starts again cleanly instead of appending a second copy.
 */
final class Download {
    interface Progress {
        /** False to give up for now; what arrived stays for a resume. `all` is 0 where the server does not say. */
        boolean at(long done, long all);
    }

    private Download() { }

    /** Files downloading right now, whoever started them: screens come and go, downloads do not. */
    private static final java.util.Map<String, long[]> LIVE = new java.util.concurrent.ConcurrentHashMap<>();
    static boolean live(File to) { return LIVE.containsKey(to.getAbsolutePath()); }
    static long[] liveProgress(File to) { return LIVE.get(to.getAbsolutePath()); }

    static File part(File to) { return new File(to.getPath() + ".part"); }

    /** Bytes already here from an earlier try, for a Resume button. */
    static long partial(File to) {
        long sum = 0;
        File p = part(to);
        if (p.isFile()) sum += p.length();
        for (int i = 0; i < 4; i++) {
            File segment = segment(to, i);
            if (segment.isFile()) sum += segment.length();
        }
        return sum;
    }

    private static File segment(File to, int i) { return new File(to.getPath() + ".part" + i); }

    /** Not for the main thread. sha256 is null for a file that is always the newest. */
    static void get(Context ctx, String address, String sha256, File to, Progress progress) throws IOException {
        if (LIVE.putIfAbsent(to.getAbsolutePath(), new long[] {partial(to), 0}) != null)
            throw new IOException("already downloading");
        try {
            getInner(ctx, address, sha256, to, (done, all) -> {
                LIVE.put(to.getAbsolutePath(), new long[] {done, all});
                return progress.at(done, all);
            });
        } finally {
            LIVE.remove(to.getAbsolutePath());
        }
    }

    private static void getInner(Context ctx, String address, String sha256, File to, Progress progress) throws IOException {
        if (!part(to).isFile() && parallel(ctx, address, sha256, to, progress)) return;
        File part = part(to);
        long have = part.isFile() ? part.length() : 0;
        HttpURLConnection c = (HttpURLConnection) new URL(address).openConnection();
        try {
            c.setRequestProperty("User-Agent", "PocketNT");
            c.setConnectTimeout(20000);
            c.setReadTimeout(30000);
            if (have > 0) c.setRequestProperty("Range", "bytes=" + have + "-");
            int code = c.getResponseCode();
            if (code == 416 && have > 0) {  // already whole, or stale: let the hash decide below
                if (sha256 != null && sha256.contentEquals(hash(part))) { finish(part, to); return; }
                part.delete();
                getInner(ctx, address, sha256, to, progress);
                return;
            }
            if (code != 200 && code != 206) throw new IOException(new URL(address).getHost() + ": " + code);
            boolean resume = code == 206 && have > 0;
            long rest = Math.max(c.getContentLengthLong(), 0);
            long all = resume && rest > 0 ? have + rest : rest;
            long done = resume ? have : 0;
            if (!progress.at(done, all)) throw new IOException("cancelled");
            try (InputStream in = c.getInputStream();
                 OutputStream out = new FileOutputStream(part, resume)) {
                byte[] b = new byte[1 << 16];
                for (int n; (n = in.read(b)) > 0; ) {
                    out.write(b, 0, n);
                    done += n;
                    if (!progress.at(done, all)) throw new IOException("cancelled");
                }
            }
            if ((all > 0 && done != all) || (sha256 != null && !sha256.contentEquals(hash(part)))) {
                if (sha256 != null && all > 0 && done == all) part.delete();  // whole but wrong: never resume it
                throw new IOException(ctx.getString(R.string.program_broken));
            }
            finish(part, to);
        } finally {
            c.disconnect();
        }
    }

    /**
     * Four Range connections for a large file, each segment resumable on its own.
     * Returns false where the server will not serve ranges, so the caller uses one
     * connection. This is the speed path for every store program and library.
     */
    private static boolean parallel(Context ctx, String address, String sha256, File to, Progress progress)
            throws IOException {
        long total;
        HttpURLConnection probe = (HttpURLConnection) new URL(address).openConnection();
        try {
            probe.setRequestProperty("User-Agent", "PocketNT");
            probe.setConnectTimeout(20000);
            probe.setReadTimeout(30000);
            probe.setRequestProperty("Range", "bytes=0-0");
            if (probe.getResponseCode() != 206) return false;
            String range = probe.getHeaderField("Content-Range");
            if (range == null || !range.contains("/")) return false;
            try { total = Long.parseLong(range.substring(range.lastIndexOf('/') + 1)); }
            catch (NumberFormatException e) { return false; }
            if (total < 16_000_000L) return false;
        } finally {
            probe.disconnect();
        }
        int count = 4;
        long each = (total + count - 1) / count;
        AtomicLong done = new AtomicLong();
        AtomicBoolean cancelled = new AtomicBoolean();
        List<Thread> threads = new ArrayList<>();
        List<IOException> failures = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            final int index = i;
            final long start = i * each;
            final long end = Math.min(total, start + each);
            File segment = segment(to, i);
            if (segment.length() > end - start) segment.delete();
            done.addAndGet(Math.min(segment.length(), end - start));
            Thread thread = new Thread(() -> {
                try {
                    long have = segment.isFile() ? segment.length() : 0;
                    if (have >= end - start) return;
                    HttpURLConnection c = (HttpURLConnection) new URL(address).openConnection();
                    try {
                        c.setRequestProperty("User-Agent", "PocketNT");
                        c.setConnectTimeout(20000);
                        c.setReadTimeout(30000);
                        c.setRequestProperty("Range", "bytes=" + (start + have) + "-" + (end - 1));
                        if (c.getResponseCode() != 206) throw new IOException("range " + c.getResponseCode());
                        try (InputStream in = c.getInputStream();
                             OutputStream out = new FileOutputStream(segment, have > 0)) {
                            byte[] b = new byte[1 << 18];
                            long left = end - start - have;
                            for (int n; left > 0 && (n = in.read(b, 0, (int) Math.min(b.length, left))) > 0; ) {
                                out.write(b, 0, n);
                                left -= n;
                                long now = done.addAndGet(n);
                                if (!progress.at(now, total)) {
                                    cancelled.set(true);
                                    throw new IOException("cancelled");
                                }
                            }
                            if (left > 0) throw new IOException("short segment " + index);
                        }
                    } finally {
                        c.disconnect();
                    }
                } catch (IOException e) {
                    synchronized (failures) { failures.add(e); }
                }
            }, "pocketnt-segment-" + i);
            threads.add(thread);
        }
        if (!progress.at(done.get(), total)) throw new IOException("cancelled");
        for (Thread thread : threads) thread.start();
        for (Thread thread : threads) {
            try { thread.join(); }
            catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("cancelled");
            }
        }
        if (cancelled.get()) throw new IOException("cancelled");
        if (!failures.isEmpty()) throw failures.get(0);
        File part = part(to);
        try (OutputStream out = new FileOutputStream(part)) {
            byte[] b = new byte[1 << 18];
            for (int i = 0; i < count; i++) {
                try (InputStream in = new FileInputStream(segment(to, i))) {
                    for (int n; (n = in.read(b)) > 0; ) out.write(b, 0, n);
                }
            }
        }
        if (part.length() != total || (sha256 != null && !sha256.contentEquals(hash(part)))) {
            if (sha256 != null && part.length() == total) {
                part.delete();
                for (int i = 0; i < count; i++) segment(to, i).delete();
            }
            throw new IOException(ctx.getString(R.string.program_broken));
        }
        finish(part, to);
        for (int i = 0; i < count; i++) segment(to, i).delete();
        return true;
    }

    private static void finish(File part, File to) throws IOException {
        if (to.exists()) to.delete();
        if (!part.renameTo(to)) throw new IOException("rename " + part);
    }

    private static String hash(File f) throws IOException {
        try {
            MessageDigest sum = MessageDigest.getInstance("SHA-256");
            try (InputStream in = new FileInputStream(f)) {
                byte[] b = new byte[1 << 16];
                for (int n; (n = in.read(b)) > 0; ) sum.update(b, 0, n);
            }
            StringBuilder hex = new StringBuilder();
            for (byte x : sum.digest()) hex.append(String.format("%02x", x));
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IOException(e);
        }
    }
}
