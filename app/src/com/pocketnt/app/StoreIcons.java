package com.pocketnt.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.widget.ImageView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;

/**
 * Real program icons for the store, same size on every card: the maker's own site icon,
 * fetched once and cached on the phone. Bundled icons stay for the first programs.
 */
final class StoreIcons {
    private static final Map<String, Bitmap> MEMORY = new HashMap<>();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private StoreIcons() { }

    private static final java.util.concurrent.ExecutorService POOL =
            java.util.concurrent.Executors.newFixedThreadPool(4);
    private static final Map<String, Bitmap> GENERATED = new HashMap<>();

    /** A violet tile with the program initials, drawn at runtime: no thousands of PNG files in the APK. */
    static Bitmap generated(String name) {
        synchronized (GENERATED) {
            Bitmap hit = GENERATED.get(name);
            if (hit != null) return hit;
            int size = 128;
            Bitmap b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(b);
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            int hue = Math.abs(name.hashCode()) % 70;
            int from = Color.HSVToColor(new float[] {258 + hue, 0.72f, 0.85f});
            int to = Color.HSVToColor(new float[] {300 + hue, 0.75f, 0.95f});
            p.setShader(new LinearGradient(0, 0, size, size, from, to, Shader.TileMode.CLAMP));
            c.drawRoundRect(new RectF(2, 2, size - 2, size - 2), 28, 28, p);
            p.setShader(null);
            p.setColor(0x33FFFFFF);
            c.drawOval(new RectF(14, 8, 86, 52), p);
            StringBuilder initials = new StringBuilder();
            for (String word : name.replaceAll("[^A-Za-z0-9 ]", " ").split(" +")) {
                if (!word.isEmpty() && initials.length() < 2) initials.append(Character.toUpperCase(word.charAt(0)));
            }
            if (initials.length() == 0) initials.append("P");
            p.setColor(Color.WHITE);
            p.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            p.setTextSize(initials.length() > 1 ? 52 : 64);
            p.setTextAlign(Paint.Align.CENTER);
            Paint.FontMetrics fm = p.getFontMetrics();
            c.drawText(initials.toString(), size / 2f, size / 2f - (fm.ascent + fm.descent) / 2f, p);
            GENERATED.put(name, b);
            return b;
        }
    }

    static void load(Context ctx, String domain, ImageView into) {
        if (domain == null || domain.isEmpty()) return;
        Bitmap hit;
        synchronized (MEMORY) { hit = MEMORY.get(domain); }
        if (hit != null) { into.setImageBitmap(hit); return; }
        into.setTag(domain);
        POOL.execute(() -> {
            Bitmap b = fetch(ctx, domain);
            if (b == null) return;
            synchronized (MEMORY) { MEMORY.put(domain, b); }
            MAIN.post(() -> { if (domain.equals(into.getTag())) into.setImageBitmap(b); });
        });
    }

    private static Bitmap fetch(Context ctx, String domain) {
        File dir = new File(ctx.getFilesDir(), "store-icons");
        dir.mkdirs();
        File cached = new File(dir, domain.replaceAll("[^A-Za-z0-9.]", "_") + ".png");
        if (cached.isFile()) {
            Bitmap b = BitmapFactory.decodeFile(cached.getPath());
            if (b != null) return b;
        }
        String[] tries = {
            "https://www.google.com/s2/favicons?domain=" + domain + "&sz=128",
            "https://" + domain + "/favicon.ico",
        };
        for (String address : tries) {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(address).openConnection();
                c.setConnectTimeout(10000); c.setReadTimeout(10000);
                c.setRequestProperty("User-Agent", "PocketNT");
                if (c.getResponseCode() != 200) continue;
                try (InputStream in = c.getInputStream()) {
                    Bitmap b = BitmapFactory.decodeStream(in);
                    if (b == null || b.getWidth() < 16) continue;
                    try (FileOutputStream out = new FileOutputStream(cached)) {
                        b.compress(Bitmap.CompressFormat.PNG, 100, out);
                    }
                    return b;
                }
            } catch (Exception ignored) { }
        }
        return null;
    }
}
