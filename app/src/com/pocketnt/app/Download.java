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

    static File part(File to) { return new File(to.getPath() + ".part"); }

    /** Bytes already here from an earlier try, for a Resume button. */
    static long partial(File to) {
        File p = part(to);
        return p.isFile() ? p.length() : 0;
    }

    /** Not for the main thread. sha256 is null for a file that is always the newest. */
    static void get(Context ctx, String address, String sha256, File to, Progress progress) throws IOException {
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
                get(ctx, address, sha256, to, progress);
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
