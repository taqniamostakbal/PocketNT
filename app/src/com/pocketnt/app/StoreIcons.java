package com.pocketnt.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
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

    static void load(Context ctx, String domain, ImageView into) {
        if (domain == null || domain.isEmpty()) return;
        Bitmap hit;
        synchronized (MEMORY) { hit = MEMORY.get(domain); }
        if (hit != null) { into.setImageBitmap(hit); return; }
        into.setTag(domain);
        Executors.newSingleThreadExecutor().execute(() -> {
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
