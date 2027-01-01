package com.pocketnt.app;

import android.app.Activity;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.ColorStateList;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.BatteryManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * The downloads section of the one PocketNT interface: Windows, the runtime
 * libraries and Chrome as artwork cards with real pause, resume, speed and
 * progress. It lives inside StoreActivity, above the store, on the same page;
 * there is no separate download screen any more.
 */
final class DownloadsSection {
    private final Activity host;
    private final Runnable openStore;
    DownloadsSection(Activity host, Runnable openStore) {
        this.host = host;
        this.openStore = openStore;
    }

    View build() {
        image = WindowsImage.of(host.getResources().getConfiguration().getLocales().get(0));
        int widthDp = host.getResources().getConfiguration().screenWidthDp;
        // Whole cards across in both orientations, never cut at the edge:
        // three in landscape, two in portrait, the rest scroll.
        boolean narrow = widthDp < 600;
        int across = narrow ? 2 : 3;
        cardWidth = Math.max(132, (widthDp - (narrow ? 48 : 76) - 12 - 8 * (across - 1)) / across);
        artHeight = narrow ? 66 : 76;
        LinearLayout section = new LinearLayout(host);
        section.setOrientation(LinearLayout.VERTICAL);
        section.addView(filters());
        HorizontalScrollView scroll = new HorizontalScrollView(host);
        scroll.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        LinearLayout row = new LinearLayout(host);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        row.setPadding(0, dp(6), 0, dp(2));
        row.addView(windowsCard());
        List<Library> libs = libraries();
        row.addView(libraryCard(libs.get(0)));
        row.addView(libraryCard(libs.get(3)));
        if (libs.size() > 4) row.addView(libraryCard(libs.get(4)));
        row.addView(chromeCard());
        row.addView(libraryCard(libs.get(1)));
        row.addView(libraryCard(libs.get(2)));
        row.addView(programsCard());
        for (int i = 0; i < row.getChildCount(); i++) Ui.enter(row.getChildAt(i), i);
        scroll.addView(row);
        scroll.post(() -> scroll.scrollTo(0, 0));
        section.addView(scroll);
        footCounts = text(10, FAINT, false);
        footCounts.setMaxLines(2);
        footCounts.setPadding(dp(4), dp(5), dp(4), dp(2));
        section.addView(footCounts);
        refreshCounts();
        // Live truth: while this page is alive, re-read every download state
        // twice a second, so progress, speed and status never lie or freeze.
        main.postDelayed(new Runnable() {
            @Override public void run() {
                if (host.isDestroyed() || host.isFinishing()) return;
                for (Item item : items)
                    if (item.refresh != null && (item.running || item.tag.equals("active")))
                        item.refresh.run();
                main.postDelayed(this, 700);
            }
        }, 600);
        return section;
    }

    private static final int INK = 0xFFFFFFFF, FAINT = 0xFFB9B9B9, DIM = 0xFF8E8E8E,
            LIME = 0xFF1677FF, CARD = 0xFF162232, LINE = 0xFF2A3A4F, PANEL = 0xFF0E1726;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final List<Item> items = new ArrayList<>();
    private WindowsImage image;
    private TextView footCounts;
    private int cardWidth, artHeight;

    private static final class Library {
        final String title, meta, badge, art, url, file;
        Library(String t, String m, String b, String a, String u, String f) {
            title = t; meta = m; badge = b; art = a; url = u; file = f;
        }
    }

    private final class Item {
        LinearLayout card;
        ProgressBar bar;
        TextView pct, amounts, status, eta, circle, activePill;
        String tag = "waiting";
        boolean running;
        Runnable tap;
        Runnable refresh;
        long lastAt, lastTime;
        double speed;
    }



    private int dpCard(int widthDp) { return Math.max(150, (widthDp - 28 - 20) / 3); }

    private boolean ar() {
        return "ar".equals(host.getResources().getConfiguration().getLocales().get(0).getLanguage());
    }
    private String t(String arabic, String english) { return ar() ? arabic : english; }
    private String stDone() { return t("\u2713  اكتمل", "\u2713  Completed"); }
    private String stActive() { return t("\u2b07  جارٍ التنزيل", "\u2b07  Downloading"); }
    private String stPaused() { return t("\u275a\u275a  متوقف", "\u275a\u275a  Paused"); }
    private String stWaiting() { return t("\u25f7  في الانتظار", "\u25f7  Waiting"); }
    private String speedText(double rate) {
        return "\u2b07  " + String.format(Locale.US, "%.1f MB/s", rate / 1_000_000.0);
    }
    private String etaSuffix(long seconds) {
        return etaText(seconds) + t(" متبقية", " left");
    }
    /** Speed from the live registry, for a card whose download another screen started. */
    private void liveState(Item item, long done, long all) {
        long now = System.nanoTime();
        if (item.lastTime > 0 && now > item.lastTime && done >= item.lastAt) {
            double instant = (done - item.lastAt) * 1e9 / (now - item.lastTime);
            item.speed = item.speed == 0 ? instant : item.speed * 0.6 + instant * 0.4;
        }
        item.lastAt = done; item.lastTime = now;
        item.running = true;
        setState(item, "active", all > 0 ? (int) (1000 * done / all) : 0,
                pairMb(done, all), item.speed > 1024 ? speedText(item.speed) : stActive(),
                item.speed > 1024 && all > done ? etaSuffix((long) ((all - done) / item.speed)) : "", true);
    }





    private View filters() {
        LinearLayout outer = new LinearLayout(host);
        outer.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        outer.setGravity(Gravity.CENTER);
        outer.setPadding(0, dp(Ui.GAP), 0, 0);
        LinearLayout box = new LinearLayout(host);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setPadding(dp(4), dp(4), dp(4), dp(4));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF121E2E); bg.setCornerRadius(dp(999));
        box.setBackground(bg);
        String[] labels = {t("الكل", "All"), t("جارٍ التنزيل ↓", "Downloading ↓"),
                t("اكتمل", "Completed"), t("متوقف", "Paused")};
        String[] keys = {"all", "active", "done", "paused"};
        List<Button> pills = new ArrayList<>();
        for (int i = 0; i < labels.length; i++) {
            String key = keys[i];
            Button pill = pillButton(labels[i], i == 0);
            pill.setTextSize(12);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, dp(25));
            pill.setLayoutParams(p);
            pill.setOnClickListener(v -> {
                Ui.press(v);
                for (Button other : pills) stylePill(other, other == pill, true);
                int shown = 0;
                for (Item item : items) {
                    boolean show = key.equals("all") || key.equals(item.tag);
                    item.card.setVisibility(show ? View.VISIBLE : View.GONE);
                    if (show) Ui.enter(item.card, shown++);
                }
            });
            pills.add(pill);
            box.addView(pill);
        }
        outer.addView(box);
        ImageButton search = iconButton(R.drawable.ic_search, host.getString(R.string.store_search));
        search.setOnClickListener(v -> { Ui.press(v); openStore.run(); });
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(dp(34), dp(34));
        sp.setMarginStart(dp(8));
        outer.addView(search, sp);
        // Portrait is narrower than the pills: the row scrolls instead of clipping.
        android.widget.HorizontalScrollView scroll = new android.widget.HorizontalScrollView(host);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        scroll.addView(outer);
        scroll.post(() -> scroll.scrollTo(0, 0));
        return scroll;
    }

    private Item baseCard(boolean active, String title, String meta) {
        Item item = new Item();
        LinearLayout card = new LinearLayout(host);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        card.setPadding(dp(Ui.CARD_PAD), dp(Ui.CARD_PAD), dp(Ui.CARD_PAD), dp(Ui.CARD_PAD));
        card.setBackground(Ui.futureCard(host, 16,
                active ? 0xFF38BDF8 : Ui.accentFor(title.hashCode())));
        card.setElevation(dp(Ui.SHADOW));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(cardWidth), -1);
        p.setMarginEnd(dp(8));
        card.setLayoutParams(p);
        item.card = card;
        items.add(item);
        return item;
    }

    private void finishCard(Item item, FrameLayout art, String title, String meta) {
        item.card.addView(art, new LinearLayout.LayoutParams(-1, dp(artHeight)));
        TextView name = text(12, INK, true);
        name.setText(title);
        name.setMaxLines(2);
        name.setAutoSizeTextTypeUniformWithConfiguration(10, 12, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        name.setPadding(0, dp(3), 0, 0);
        item.card.addView(name);
        TextView sub = text(10, FAINT, false);
        sub.setText(meta);
        sub.setMaxLines(2);
        item.card.addView(sub);
        item.bar = bar();
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, dp(6));
        bp.topMargin = dp(5);
        item.card.addView(item.bar, bp);
        LinearLayout amountsRow = new LinearLayout(host);
        amountsRow.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        amountsRow.setPadding(0, dp(3), 0, 0);
        item.amounts = text(9, FAINT, false);
        item.amounts.setMaxLines(2);
        LinearLayout.LayoutParams amp = new LinearLayout.LayoutParams(0, -2, 1);
        amp.setMarginEnd(dp(5));
        amountsRow.addView(item.amounts, amp);
        item.pct = text(10, LIME, true);
        amountsRow.addView(item.pct);
        item.card.addView(amountsRow);
        LinearLayout statusRow = new LinearLayout(host);
        statusRow.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        statusRow.setPadding(0, dp(2), 0, 0);
        item.status = text(10, LIME, true);
        item.status.setMaxLines(2);
        LinearLayout.LayoutParams stp = new LinearLayout.LayoutParams(0, -2, 1);
        stp.setMarginEnd(dp(5));
        statusRow.addView(item.status, stp);
        item.eta = text(8, DIM, false);
        item.eta.setMaxLines(2);
        statusRow.addView(item.eta);
        item.card.addView(statusRow);
        item.card.setOnClickListener(v -> { if (item.tap != null) item.tap.run(); });
    }

    private FrameLayout art(int[] colors, View center, String chipTopLeft, Item item, boolean whiteCircle) {
        FrameLayout tile = new FrameLayout(host);
        tile.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, colors);
        bg.setCornerRadius(dp(16));
        tile.setBackground(bg);
        tile.setClipToOutline(true);
        if (center != null) tile.addView(center,
                new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        if (chipTopLeft != null) {
            TextView chip = text(7, INK, true);
            chip.setText(chipTopLeft);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(5), dp(1), dp(5), dp(1));
            GradientDrawable chipBg = new GradientDrawable();
            chipBg.setColor(0xAA1A2433); chipBg.setCornerRadius(dp(7));
            chip.setBackground(chipBg);
            FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.LEFT);
            p.setMargins(dp(6), dp(6), dp(6), dp(6));
            tile.addView(chip, p);
            item.activePill = chip;
        }
        TextView circle = text(13, whiteCircle ? 0xFF141414 : INK, true);
        circle.setText("▶");
        circle.setGravity(Gravity.CENTER);
        GradientDrawable cg = new GradientDrawable();
        cg.setShape(GradientDrawable.OVAL);
        cg.setColor(whiteCircle ? 0xFFFFFFFF : 0xCC222222);
        cg.setStroke(dp(1), whiteCircle ? 0xFFFFFFFF : 0xFF777777);
        circle.setBackground(new RippleDrawable(ColorStateList.valueOf(0x551677FF), cg, cg));
        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(dp(26), dp(26), Gravity.BOTTOM | Gravity.RIGHT);
        cp.setMargins(dp(6), dp(6), dp(6), dp(6));
        tile.addView(circle, cp);
        item.circle = circle;
        circle.setOnClickListener(v -> { Ui.press(circle); if (item.tap != null) item.tap.run(); });
        return tile;
    }

    private TextView artText(String s, int sp, int color) {
        TextView t = text(sp, color, true);
        t.setText(s);
        t.setGravity(Gravity.CENTER);
        t.setSingleLine();
        return t;
    }

    private void setState(Item item, String tag, int progress1000, String amounts,
                          String status, String eta, boolean limeStatus) {
        item.tag = tag;
        item.bar.setProgress(Math.max(0, Math.min(1000, progress1000)));
        item.pct.setText((progress1000 / 10) + "%");
        item.amounts.setText(amounts);
        item.status.setText(status);
        item.status.setTextColor(limeStatus ? LIME : FAINT);
        item.eta.setText(eta == null ? "" : eta);
        boolean done = tag.equals("done");
        item.circle.setText(item.running ? "❚❚" : done ? "✓" : "▶");
        GradientDrawable cg = new GradientDrawable();
        cg.setShape(GradientDrawable.OVAL);
        cg.setColor(done ? LIME : item.running ? 0xFFFFFFFF : 0xCC222222);
        cg.setStroke(dp(1), done ? LIME : item.running ? 0xFFFFFFFF : 0xFF777777);
        item.circle.setBackground(new RippleDrawable(ColorStateList.valueOf(0x551677FF), cg, cg));
        item.circle.setTextColor(done ? 0xFFFFFFFF : item.running ? 0xFF141414 : INK);
        refreshCounts();
    }

    private void refreshCounts() {
        if (footCounts == null) return;
        int active = 0, paused = 0, done = 0;
        for (Item i : items) {
            if (i.tag.equals("active")) active++;
            else if (i.tag.equals("done")) done++;
            else if (i.tag.equals("paused")) paused++;
        }
        footCounts.setText(t("⬇  جارٍ التنزيل: ", "⬇  Downloading: ") + active
                + t("      ❚❚  متوقف: ", "      ❚❚  Paused: ") + paused
                + t("      ✓  اكتمل: ", "      ✓  Completed: ") + done);
    }

    // Windows card. The download lives in statics, not in a screen: leaving
    // and returning (or a recreate) can never make it read Paused while it runs.
    private static volatile boolean winRunning, winCancel, winChecking, winWaiting;
    private static volatile long winAt, winTotal;
    private static volatile double winRate;
    private static volatile String winError;
    private boolean windowsRunning, windowsCancel;
    private long winLastAt, winLastTime;
    private double winSpeed;

    private LinearLayout windowsCard() {
        Item item = baseCard(true, "Windows 11 Arabic", "ESD");
        ImageView panes = new ImageView(host);
        panes.setImageResource(R.drawable.ic_plump_windows);
        int paneSize = Math.max(34, Math.min(66, artHeight * 62 / 100));
        panes.setLayoutParams(new FrameLayout.LayoutParams(dp(paneSize), dp(paneSize), Gravity.CENTER));
        FrameLayout art = art(new int[]{0xFF061A3A, 0xFF0A3D91, 0xFF123B7A}, panes,
                languageEnglish(), item, true);
        if (item.activePill != null) {
            item.activePill.setOnClickListener(v -> chooseLanguage(item));
            // Active pill top right, like the reference.
            TextView active = text(7, 0xFFFFFFFF, true);
            active.setText("• Active");
            active.setPadding(dp(5), dp(1), dp(5), dp(1));
            GradientDrawable ab = new GradientDrawable();
            ab.setColor(LIME); ab.setCornerRadius(dp(999));
            active.setBackground(ab);
            FrameLayout.LayoutParams ap = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.RIGHT);
            ap.setMargins(dp(6), dp(6), dp(6), dp(6));
            art.addView(active, ap);
            item.activePill.setTag(active);
        }
        finishCard(item, art, "Windows 11 " + languageEnglish(),
                "ESD  •  " + gbShort(image.size));
        item.tap = () -> {
            if (winRunning) { winCancel = true; windowsCancel = true; }
            else if (image.here(host) != null) host.startActivity(new Intent(host, MainActivity.class));
            else downloadWindows(item);
        };
        item.refresh = () -> refreshWindows(item);
        refreshWindows(item);
        return item.card;
    }

    private String languageEnglish() {
        for (WindowsImage w : WindowsImage.ALL) if (w == image) return w.name.equals("العربية") ? "Arabic" : w.name;
        return image.name;
    }

    private void chooseLanguage(Item item) {
        String[] names = new String[WindowsImage.ALL.length];
        int selected = 0;
        for (int i = 0; i < names.length; i++) {
            names[i] = WindowsImage.ALL[i].name;
            if (WindowsImage.ALL[i] == image) selected = i;
        }
        VioletDialog.choice(host, host.getString(R.string.download_windows_language), names, selected,
                host.getString(R.string.cancel), i -> {
                    image = WindowsImage.ALL[i];
                    host.recreate();
                });
    }

    private void refreshWindows(Item item) {
        boolean here = image.here(host) != null;
        long part = winRunning ? Math.max(image.part(host), winAt) : image.part(host);
        int prog = here ? 1000 : (int) (1000 * part / Math.max(1, image.size));
        item.running = winRunning;
        windowsRunning = winRunning;
        if (here) setState(item, "done", 1000, gbShort(image.size) + " / " + gbShort(image.size),
                stDone(), t("جاهز", "Ready"), true);
        else if (winRunning && winChecking) setState(item, "active", prog,
                gbShort(part) + " / " + gbShort(image.size),
                t("جارٍ التحقق من الملف…", "Checking the file…"), "", true);
        else if (winRunning) setState(item, "active", prog,
                gbShort(part) + " / " + gbShort(image.size),
                winWaiting ? t("◷  في انتظار الاتصال…", "◷  Waiting for connection…")
                        : winRate > 1024 ? speedText(winRate) : stActive(),
                winRate > 1024 && image.size > part
                        ? etaSuffix((long) ((image.size - part) / winRate)) : "", true);
        else if (winError != null) setState(item, "paused", prog,
                gbShort(part) + " / " + gbShort(image.size), winError, "", true);
        else if (part >= image.size) setState(item, "paused", 1000,
                gbShort(part) + " / " + gbShort(image.size),
                t("اكتمل، اضغط للتحقق", "Downloaded, tap to check"), "", true);
        else if (part > 0) setState(item, "paused", prog,
                gbShort(part) + " / " + gbShort(image.size), stPaused(), "", true);
        else setState(item, "waiting", 0, "0 / " + gbShort(image.size), stWaiting(), "", false);
        if (item.activePill != null && item.activePill.getTag() instanceof View)
            ((View) item.activePill.getTag()).setVisibility(part > 0 || winRunning ? View.VISIBLE : View.GONE);
    }

    private void downloadWindows(Item item) {
        if (winRunning) return;
        winRunning = true; winCancel = false; winChecking = false; winError = null;
        winAt = image.part(host); winTotal = image.size; winRate = 0;
        windowsRunning = true;
        windowsCancel = false;
        winLastAt = image.part(host);
        winLastTime = System.nanoTime();
        winSpeed = 0;
        refreshWindows(item);
        WindowsImage chosen = image;
        new Thread(() -> {
            String error = null;
            try {
                android.net.Uri file = chosen.download(host, new Flow(), (at, total, waiting) -> {
                    showWindowsSpeed(item, at, total, waiting);
                    return !winCancel;
                });
                winChecking = true;
                main.post(() -> refreshWindows(item));
                chosen.check(host, file, (at, total, waiting) -> !winCancel);
                WindowsImage.publish(host, file);
            } catch (Exception e) {
                error = winCancel ? null : String.valueOf(e.getMessage());
            }
            String shown = error;
            winRunning = false; winChecking = false;
            if (shown != null) winError = t("⚠  توقف: ", "⚠  Stopped: ") + shown;
            main.post(() -> {
                windowsRunning = false;
                refreshWindows(item);
                if (shown != null) Toast.makeText(host, shown, Toast.LENGTH_LONG).show();
                else if (!windowsCancel) Toast.makeText(host, R.string.download_windows_ready, Toast.LENGTH_LONG).show();
            });
        }, "pocketnt-download-center").start();
    }

    private synchronized void showWindowsSpeed(Item item, long at, long total, boolean waiting) {
        // Four segment threads call this at once: one lock, one true speed.
        winAt = at; winTotal = total; winWaiting = waiting;
        long now = System.nanoTime();
        if (now - winLastTime < 350_000_000L && at < total) return;
        double instant = Math.max(0, at - winLastAt) * 1e9 / Math.max(1, now - winLastTime);
        winSpeed = winSpeed == 0 ? instant : winSpeed * 0.65 + instant * 0.35;
        winRate = winSpeed;
        winLastAt = at;
        winLastTime = now;
        main.post(() -> { if (!host.isDestroyed()) refreshWindows(item); });
    }

    private List<Library> libraries() {
        List<Library> out = new ArrayList<>();
        out.add(new Library("Visual C++ ARM64", "Redistributable", "ARM64", "cpp",
                "https://aka.ms/vs/17/release/vc_redist.arm64.exe", "vc_redist.arm64.exe"));
        out.add(new Library("Visual C++ x64", "Redistributable  •  x64", "x64", "cpp",
                "https://aka.ms/vs/17/release/vc_redist.x64.exe", "vc_redist.x64.exe"));
        out.add(new Library("Visual C++ x86", "Redistributable  •  x86", "x86", "cpp",
                "https://aka.ms/vs/17/release/vc_redist.x86.exe", "vc_redist.x86.exe"));
        out.add(new Library("WebView2", "Runtime  •  ARM64", null, "webview",
                "https://go.microsoft.com/fwlink/p/?LinkId=2124703", "MicrosoftEdgeWebview2Setup.exe"));
        for (Catalog.Program p : Catalog.all(host)) {
            String n = p.name.toLowerCase(Locale.ROOT);
            if ((n.contains("desktop runtime") || n.contains("dotnet runtime")) && p.arch.equalsIgnoreCase("ARM64")) {
                out.add(new Library(".NET Runtime", p.arch + "  •  " + (p.mb > 0 ? p.mb + " MB" : "Official"),
                        null, "dotnet", p.address, p.file));
                break;
            }
        }
        if (out.size() == 4) out.add(new Library(".NET Runtime", "Runtime  •  ARM64", null, "dotnet",
                "https://aka.ms/dotnet/8.0/windowsdesktop-runtime-win-arm64.exe",
                "windowsdesktop-runtime-arm64.exe"));
        return out;
    }

    private FrameLayout libraryArt(Item item, Library lib) {
        switch (lib.art) {
            case "webview": {
                LinearLayout col = new LinearLayout(host);
                col.setOrientation(LinearLayout.VERTICAL);
                col.setGravity(Gravity.CENTER);
                col.addView(artText("e", 22, 0xFF2ED3C6));
                
                return art(new int[]{0xFF062A3A, 0xFF0A4D6E, 0xFF0B2A4A}, col, "WebView2", item, false);
            }
            case "dotnet": {
                LinearLayout col = new LinearLayout(host);
                col.setOrientation(LinearLayout.VERTICAL);
                col.setGravity(Gravity.CENTER);
                col.addView(artText("∞", 22, 0xFF9B5CFF));
                
                
                return art(new int[]{0xFF1B0B3A, 0xFF2A1060, 0xFF0A1E4A}, col, ".NET", item, false);
            }
            default: {
                LinearLayout col = new LinearLayout(host);
                col.setOrientation(LinearLayout.VERTICAL);
                col.setGravity(Gravity.CENTER);
                col.addView(artText("C++", 20, 0xFFB9A7FF));
                
                return art(new int[]{0xFF141038, 0xFF2A1E6E, 0xFF101A3A}, col, lib.badge, item, false);
            }
        }
    }

    private LinearLayout libraryCard(Library lib) {
        Item item = baseCard(false, lib.title, lib.meta);
        finishCard(item, libraryArt(item, lib), lib.title, lib.meta);
        File root = Session.get(host).kernel.root();
        File to = new File(root, "ProgramData/PocketNT/" + lib.file);
        boolean[] running = {false};
        boolean[] cancel = {false};
        Runnable refresh = () -> {
            item.running = running[0] || Download.live(to);
            if (Download.live(to)) { long[] at = Download.liveProgress(to);
                liveState(item, at != null ? at[0] : 0, at != null ? at[1] : 0); }
            else if (to.isFile()) setState(item, "done", 1000,
                    pairMb(to.length(), to.length()), stDone(), t("جاهز", "Ready"), true);
            else if (Download.partial(to) > 0) setState(item, "paused",
                    Download.knownTotal(to) > 0 ? (int) (1000 * Download.partial(to) / Download.knownTotal(to)) : 0,
                    pairMb(Download.partial(to), Download.knownTotal(to)), stPaused(), "", true);
            else setState(item, "waiting", 0, t("رسمي من Microsoft", "Microsoft official"), stWaiting(), "", false);
        };
        item.tap = () -> {
            if (running[0] || Download.live(to)) { cancel[0] = true; Download.cancel(to); return; }
            running[0] = true;
            cancel[0] = false;
            item.running = true;
            setState(item, "active", 0, t("جارٍ البدء…", "Starting…"), stActive(), "", true);
            long[] last = {Download.partial(to), System.nanoTime()};
            double[] rate = {0};
            new Thread(() -> {
                String error = null;
                try {
                    to.getParentFile().mkdirs();
                    Download.get(host, lib.url, null, to, (done, all) -> {
                        long now = System.nanoTime();
                        if (now - last[1] > 350_000_000L || done == all) {
                            double instant = Math.max(0, done - last[0]) * 1e9 / Math.max(1, now - last[1]);
                            rate[0] = rate[0] == 0 ? instant : rate[0] * .65 + instant * .35;
                            last[0] = done; last[1] = now;
                            main.post(() -> {
                                item.running = true;
                                setState(item, "active", all > 0 ? (int) (1000 * done / all) : 0,
                                        pairMb(done, all),
                                        speedText(rate[0]),
                                        rate[0] > 1024 && all > done ? etaSuffix((long) ((all - done) / rate[0])) : "", true);
                            });
                        }
                        return !cancel[0];
                    });
                } catch (Exception e) {
                    error = cancel[0] ? null : String.valueOf(e.getMessage());
                }
                String shown = error;
                main.post(() -> {
                    running[0] = false;
                    item.running = false;
                    refresh.run();
                    if (shown != null) {
                        item.status.setText(shown);
                        Toast.makeText(host, shown, Toast.LENGTH_LONG).show();
                    }
                });
            }, "pocketnt-library").start();
        };
        item.refresh = refresh;
        refresh.run();
        return item.card;
    }

    private LinearLayout chromeCard() {
        Catalog.Program chrome = null;
        for (Catalog.Program p : Catalog.all(host))
            if (p.name.equals("Google Chrome")) { chrome = p; break; }
        Item item = baseCard(false, "Chrome", "Browser");
        ImageView icon = new ImageView(host);
        icon.setImageResource(R.drawable.store_chrome);
        int iconSize = Math.max(34, Math.min(64, artHeight * 60 / 100));
        icon.setLayoutParams(new FrameLayout.LayoutParams(dp(iconSize), dp(iconSize), Gravity.CENTER));
        String meta = chrome == null ? "Browser" : chrome.arch
                + (chrome.mb > 0 ? "  •  " + chrome.mb + " MB" : "");
        finishCard(item, art(new int[]{0xFF1A1210, 0xFF2A1A12, 0xFF121A12}, icon, null, item, false),
                "Chrome", meta);
        if (chrome == null) {
            setState(item, "waiting", 0, t("في الصف", "Queued"), stWaiting(), "", false);
            item.tap = () -> openStore.run();
            return item.card;
        }
        Catalog.Program program = chrome;
        File root = Session.get(host).kernel.root();
        Catalog store = new Catalog(host, root);
        boolean[] running = {false};
        boolean[] cancel = {false};
        Runnable refresh = () -> {
            item.running = running[0];
            if (store.has(program)) setState(item, "done", 1000,
                    (program.mb > 0 ? program.mb + " MB" : t("مثبت", "Installed")), stDone(), t("مثبت", "Installed"), true);
            else if (store.downloaded(program)) setState(item, "done", 1000,
                    pairMb(new File(root, "ProgramData/PocketNT/" + program.file).length(),
                            new File(root, "ProgramData/PocketNT/" + program.file).length()),
                    stDone(), t("جاهز", "Ready"), true);
            else if (store.partial(program) > 0) setState(item, "paused",
                    program.mb > 0 ? (int) (1000 * store.partial(program) / (program.mb * 1048576L)) : 0,
                    pairMb(store.partial(program), program.mb * 1048576L), stPaused(), "", true);
            else setState(item, "waiting", 0, t("في الصف", "Queued"), stWaiting(), "", false);
        };
        File chromeTo = new File(root, "ProgramData/PocketNT/" + program.file);
        item.tap = () -> {
            if (running[0] || Download.live(chromeTo)) { cancel[0] = true; Download.cancel(chromeTo); return; }
            if (store.has(program) || store.downloaded(program)) { openStore.run(); return; }
            running[0] = true;
            cancel[0] = false;
            item.running = true;
            setState(item, "active", 0, t("جارٍ البدء…", "Starting…"), stActive(), "", true);
            File to = chromeTo;
            long[] last = {Download.partial(to), System.nanoTime()};
            double[] rate = {0};
            new Thread(() -> {
                String error = null;
                try {
                    to.getParentFile().mkdirs();
                    Download.get(host, program.address, program.sha256, to, (done, all) -> {
                        long now = System.nanoTime();
                        if (now - last[1] > 350_000_000L || done == all) {
                            double instant = Math.max(0, done - last[0]) * 1e9 / Math.max(1, now - last[1]);
                            rate[0] = rate[0] == 0 ? instant : rate[0] * .65 + instant * .35;
                            last[0] = done; last[1] = now;
                            main.post(() -> {
                                item.running = true;
                                setState(item, "active", all > 0 ? (int) (1000 * done / all) : 0,
                                        pairMb(done, all),
                                        speedText(rate[0]),
                                        rate[0] > 1024 && all > done ? etaSuffix((long) ((all - done) / rate[0])) : "", true);
                            });
                        }
                        return !cancel[0];
                    });
                } catch (Exception e) {
                    error = cancel[0] ? null : String.valueOf(e.getMessage());
                }
                String shown = error;
                main.post(() -> {
                    running[0] = false;
                    item.running = false;
                    refresh.run();
                    if (shown != null) {
                        item.status.setText(shown);
                        Toast.makeText(host, shown, Toast.LENGTH_LONG).show();
                    }
                    else if (!cancel[0]) Toast.makeText(host, R.string.download_library_ready, Toast.LENGTH_LONG).show();
                });
            }, "pocketnt-chrome").start();
        };
        item.refresh = refresh;
        refresh.run();
        return item.card;
    }

    private LinearLayout programsCard() {
        Item item = baseCard(false, t("كل البرامج", "All Catalog"), t("المتجر", "Store"));
        ImageView panes = new ImageView(host);
        panes.setImageResource(R.drawable.ic_plump_windows);
        int allSize = Math.max(32, Math.min(58, artHeight * 55 / 100));
        panes.setLayoutParams(new FrameLayout.LayoutParams(dp(allSize), dp(allSize), Gravity.CENTER));
        finishCard(item, art(new int[]{0xFF0A1E3A, 0xFF123B7A, 0xFF0B2A4A}, panes, "winget", item, false),
                t("كل البرامج", "All Catalog"),
                Catalog.all(host).size() + t(" برنامجا رسميا", " official programs"));
        setState(item, "store", 0, t("4 اتصالات  •  استئناف", "4 connections  •  Resume"),
                t("⬇  افتح المتجر", "⬇  Open the store"), "", true);
        item.tap = () -> openStore.run();
        return item.card;
    }



    private ProgressBar bar() {
        ProgressBar bar = new ProgressBar(host, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(1000);
        bar.setProgressTintList(ColorStateList.valueOf(LIME));
        bar.setProgressBackgroundTintList(ColorStateList.valueOf(0xFF3D3D3D));
        return bar;
    }

    /** A real icon button: vector icon, button role for accessibility, label and tooltip. */
    private ImageButton iconButton(int iconRes, String label) {
        ImageButton b = new ImageButton(host);
        b.setImageResource(iconRes);
        b.setImageTintList(ColorStateList.valueOf(INK));
        b.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        b.setPadding(dp(8), dp(7), dp(8), dp(7));
        b.setContentDescription(label);
        b.setTooltipText(label);
        b.setFocusable(true);
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xFF152233);
        g.setCornerRadius(dp(999));
        g.setStroke(dp(1), LINE);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x551677FF), g, g));
        return b;
    }

    private Button circleButton(String glyph, boolean active, int sp) {
        Button b = new Button(host);
        b.setText(glyph);
        b.setAllCaps(false);
        b.setTextSize(sp);
        b.setTextColor(active ? 0xFFFFFFFF : INK);
        b.setTypeface(host.getResources().getFont(R.font.cairo), Typeface.BOLD);
        b.setPadding(0, 0, 0, 0);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(active ? LIME : 0xFF152233);
        g.setStroke(dp(1), active ? LIME : LINE);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x551677FF), g, g));
        return b;
    }

    private Button pillButton(String label, boolean filled) {
        Button b = new Button(host);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(12);
        b.setTypeface(host.getResources().getFont(R.font.cairo), Typeface.BOLD);
        b.setPadding(dp(14), 0, dp(14), 0);
        stylePill(b, filled, false);
        return b;
    }

    private void stylePill(Button b, boolean filled, boolean inFilterBox) {
        b.setTextColor(filled ? 0xFFFFFFFF : FAINT);
        GradientDrawable g = new GradientDrawable();
        g.setColor(filled ? LIME : inFilterBox ? 0x00000000 : 0xFF152233);
        g.setCornerRadius(dp(999));
        if (!inFilterBox) g.setStroke(dp(1), filled ? LIME : LINE);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x551677FF), g, g));
    }

    private TextView text(int sp, int color, boolean bold) { return Ui.text(host, sp, color, bold); }
    private int dp(int v) { return Ui.dp(host, v); }
    private static String gbShort(long bytes) {
        return String.format(Locale.US, "%.2f GB", bytes / 1_000_000_000.0);
    }
    private static String pairMb(long done, long all) {
        if (all >= 1_000_000_000L) return gbShort(done) + " / " + gbShort(all);
        return String.format(Locale.US, "%.1f / %.1f MB", done / 1_000_000.0, all / 1_000_000.0);
    }
    private static String mbShort(long bytes) {
        if (bytes >= 1_000_000_000L) return gbShort(bytes);
        return String.format(Locale.US, "%.1f MB", bytes / 1_000_000.0);
    }
    private String etaText(long seconds) {
        if (seconds < 60) return seconds + t(" ثانية", " sec");
        if (seconds < 3600) return (seconds / 60) + t(" دقيقة", " min");
        return (seconds / 3600) + t(" ساعة ", " h ") + ((seconds % 3600) / 60) + t(" دقيقة", " min");
    }
}
