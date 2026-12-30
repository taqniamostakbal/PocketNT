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
 * Download Center, rebuilt to the dark lime reference: charcoal panel, five
 * artwork cards across, lime filter pill, round bottom nav, status footer.
 * Every card is a real download with pause, resume, speed and progress.
 */
public final class DownloadCenterActivity extends Activity {
    private static final int INK = 0xFFFFFFFF, FAINT = 0xFFB9B9B9, DIM = 0xFF8E8E8E,
            LIME = 0xFFDFFF00, CARD = 0xFF2A2A2A, LINE = 0xFF3A3A3A, PANEL = 0xFF1B1B1B;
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
        String tag = "paused";
        boolean running;
        Runnable tap;
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Language.followPhone(this);
        image = WindowsImage.of(getResources().getConfiguration().getLocales().get(0));
        getWindow().setDecorFitsSystemWindows(false);
        Ui.bars(this);
        int widthDp = getResources().getConfiguration().screenWidthDp;
        int heightDp = getResources().getConfiguration().screenHeightDp;
        cardWidth = (widthDp - 28 - 32) / 5;
        artHeight = Math.max(56, Math.min(150, heightDp - 294));

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        page.setPadding(dp(14), dp(5), dp(14), dp(2));
        page.setBackgroundColor(PANEL);
        page.setOnApplyWindowInsetsListener((v, in) -> {
            Insets i = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(dp(14) + i.left, dp(5) + i.top, dp(14) + i.right, dp(2) + i.bottom);
            return WindowInsets.CONSUMED;
        });
        page.addView(head());
        page.addView(filters());

        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        LinearLayout row = new LinearLayout(this);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        row.setPadding(0, dp(5), 0, dp(1));
        row.addView(windowsCard());
        List<Library> libs = libraries();
        // Reference order first: Visual C++ ARM64, WebView2, .NET, Chrome.
        row.addView(libraryCard(libs.get(0)));
        row.addView(libraryCard(libs.get(3)));
        if (libs.size() > 4) row.addView(libraryCard(libs.get(4)));
        row.addView(chromeCard());
        row.addView(libraryCard(libs.get(1)));
        row.addView(libraryCard(libs.get(2)));
        row.addView(programsCard());
        for (int i = 0; i < row.getChildCount(); i++) Ui.enter(row.getChildAt(i), i);
        scroll.addView(row);
        page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        page.addView(bottomNav());
        page.addView(footer());
        setContentView(page);
        Ui.pageIn(page);
        refreshCounts();
    }

    private int dpCard(int widthDp) { return Math.max(150, (widthDp - 28 - 20) / 3); }

    private LinearLayout head() {
        LinearLayout head = new LinearLayout(this);
        head.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        head.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.ic_plump_windows);
        head.addView(logo, new LinearLayout.LayoutParams(dp(32), dp(32)));
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(dp(8), 0, dp(8), 0);
        LinearLayout word = new LinearLayout(this);
        TextView pocket = text(19, INK, true); pocket.setText("Pocket");
        TextView nt = text(19, 0xFF1E9BE0, true); nt.setText("NT");
        word.addView(pocket); word.addView(nt);
        titles.addView(word);
        TextView sub = text(8, FAINT, true);
        sub.setText("DOWNLOAD CENTER");
        sub.setLetterSpacing(0.28f);
        titles.addView(sub);
        head.addView(titles);
        ImageButton plus = iconButton(R.drawable.ic_add, getString(R.string.download_open_store));
        plus.setOnClickListener(v -> { Ui.press(v); startActivity(new Intent(this, StoreActivity.class)); });
        LinearLayout.LayoutParams plusP = new LinearLayout.LayoutParams(dp(44), dp(34));
        plusP.setMarginStart(dp(4));
        head.addView(plus, plusP);
        head.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
        TextView clock = text(12, INK, false);
        clock.setText(new SimpleDateFormat("h:mm a", Locale.US).format(new Date()));
        head.addView(clock);
        TextView wifi = text(11, INK, false);
        wifi.setText("  Wi-Fi  ");
        head.addView(wifi);
        TextView battery = text(12, INK, false);
        battery.setText(batteryPercent() + "%");
        head.addView(battery);
        ImageButton sliders = iconButton(R.drawable.ic_controls, getString(R.string.nav_settings));
        sliders.setOnClickListener(v -> { Ui.press(v); startActivity(new Intent(this, MainActivity.class)); });
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(dp(31), dp(31));
        sp.setMargins(dp(12), 0, dp(8), 0);
        head.addView(sliders, sp);
        ImageButton power = iconButton(R.drawable.ic_power, getString(R.string.back));
        power.setOnClickListener(v -> { Ui.press(v); finish(); });
        head.addView(power, new LinearLayout.LayoutParams(dp(34), dp(34)));
        return head;
    }

    private int batteryPercent() {
        try {
            Intent i = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (i != null) {
                int level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                int scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                if (level >= 0 && scale > 0) return level * 100 / scale;
            }
        } catch (Exception ignored) { }
        return 100;
    }

    private LinearLayout filters() {
        LinearLayout outer = new LinearLayout(this);
        outer.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        outer.setGravity(Gravity.CENTER);
        outer.setPadding(0, dp(4), 0, 0);
        LinearLayout box = new LinearLayout(this);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setPadding(dp(3), dp(3), dp(3), dp(3));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF232323); bg.setCornerRadius(dp(999));
        box.setBackground(bg);
        String[] labels = {"All", "Downloading ↓", "Completed", "Paused"};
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
        ImageButton search = iconButton(R.drawable.ic_search, getString(R.string.store_search));
        search.setOnClickListener(v -> { Ui.press(v); startActivity(new Intent(this, StoreActivity.class)); });
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(dp(34), dp(34));
        sp.setMarginStart(dp(8));
        outer.addView(search, sp);
        return outer;
    }

    private Item baseCard(boolean active, String title, String meta) {
        Item item = new Item();
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        card.setPadding(dp(8), dp(5), dp(8), dp(5));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(CARD);
        bg.setCornerRadius(dp(22));
        bg.setStroke(dp(active ? 2 : 1), active ? LIME : LINE);
        card.setBackground(bg);
        card.setElevation(dp(6));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(cardWidth), -1);
        p.setMarginEnd(dp(8));
        card.setLayoutParams(p);
        item.card = card;
        items.add(item);
        return item;
    }

    private void finishCard(Item item, FrameLayout art, String title, String meta) {
        item.card.addView(art, new LinearLayout.LayoutParams(-1, dp(artHeight)));
        TextView name = text(10, INK, true);
        name.setText(title);
        name.setSingleLine();
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        name.setPadding(0, dp(3), 0, 0);
        item.card.addView(name);
        TextView sub = text(8, FAINT, false);
        sub.setText(meta);
        sub.setSingleLine();
        sub.setEllipsize(android.text.TextUtils.TruncateAt.END);
        item.card.addView(sub);
        item.bar = bar();
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, dp(6));
        bp.topMargin = dp(5);
        item.card.addView(item.bar, bp);
        LinearLayout amountsRow = new LinearLayout(this);
        amountsRow.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        amountsRow.setPadding(0, dp(3), 0, 0);
        item.amounts = text(8, FAINT, false);
        item.amounts.setSingleLine();
        item.amounts.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams amp = new LinearLayout.LayoutParams(0, -2, 1);
        amp.setMarginEnd(dp(5));
        amountsRow.addView(item.amounts, amp);
        item.pct = text(10, LIME, true);
        amountsRow.addView(item.pct);
        item.card.addView(amountsRow);
        LinearLayout statusRow = new LinearLayout(this);
        statusRow.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        statusRow.setPadding(0, dp(2), 0, 0);
        item.status = text(9, LIME, true);
        item.status.setSingleLine();
        item.status.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams stp = new LinearLayout.LayoutParams(0, -2, 1);
        stp.setMarginEnd(dp(5));
        statusRow.addView(item.status, stp);
        item.eta = text(8, DIM, false);
        item.eta.setSingleLine();
        item.eta.setEllipsize(android.text.TextUtils.TruncateAt.END);
        statusRow.addView(item.eta);
        item.card.addView(statusRow);
        item.card.setOnClickListener(v -> { if (item.tap != null) item.tap.run(); });
    }

    private FrameLayout art(int[] colors, View center, String chipTopLeft, Item item, boolean whiteCircle) {
        FrameLayout tile = new FrameLayout(this);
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
        circle.setBackground(new RippleDrawable(ColorStateList.valueOf(0x55DFFF00), cg, cg));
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
        item.circle.setBackground(new RippleDrawable(ColorStateList.valueOf(0x55DFFF00), cg, cg));
        item.circle.setTextColor(done || item.running ? 0xFF141414 : INK);
        refreshCounts();
    }

    private void refreshCounts() {
        if (footCounts == null) return;
        int active = 0, paused = 0, done = 0;
        for (Item i : items) {
            if (i.tag.equals("active")) active++;
            else if (i.tag.equals("done")) done++;
            else paused++;
        }
        footCounts.setText("⬇  Downloading: " + active + "      ❚❚  Paused: " + paused
                + "      ✓  Completed: " + done + "      •••  More");
    }

    // Windows card
    private boolean windowsRunning, windowsCancel;
    private long winLastAt, winLastTime;
    private double winSpeed;

    private LinearLayout windowsCard() {
        Item item = baseCard(true, "Windows 11 Arabic", "ISO");
        ImageView panes = new ImageView(this);
        panes.setImageResource(R.drawable.ic_plump_windows);
        int paneSize = Math.max(34, Math.min(66, artHeight * 62 / 100));
        panes.setLayoutParams(new FrameLayout.LayoutParams(dp(paneSize), dp(paneSize), Gravity.CENTER));
        FrameLayout art = art(new int[]{0xFF061A3A, 0xFF0A3D91, 0xFF123B7A}, panes,
                languageEnglish(), item, true);
        if (item.activePill != null) {
            item.activePill.setOnClickListener(v -> chooseLanguage(item));
            // Active pill top right, like the reference.
            TextView active = text(7, 0xFF141414, true);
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
                "ISO  •  " + gbShort(image.size));
        item.tap = () -> {
            if (windowsRunning) windowsCancel = true;
            else if (image.here(this) != null) startActivity(new Intent(this, MainActivity.class));
            else downloadWindows(item);
        };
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
        VioletDialog.choice(this, getString(R.string.download_windows_language), names, selected,
                getString(R.string.cancel), i -> {
                    image = WindowsImage.ALL[i];
                    recreate();
                });
    }

    private void refreshWindows(Item item) {
        long part = image.part(this);
        boolean here = image.here(this) != null;
        int prog = here ? 1000 : (int) (1000 * part / Math.max(1, image.size));
        item.running = windowsRunning;
        if (here) setState(item, "done", 1000, gbShort(image.size) + " / " + gbShort(image.size),
                "✓  Completed", "Ready", true);
        else if (windowsRunning) setState(item, "active", prog,
                gbShort(part) + " / " + gbShort(image.size), "⬇  Downloading", "", true);
        else if (part > 0) setState(item, "paused", prog,
                gbShort(part) + " / " + gbShort(image.size), "❚❚  Paused", "", true);
        else setState(item, "paused", 0, "0 / " + gbShort(image.size),
                "◷  Waiting", "", false);
        if (item.activePill != null && item.activePill.getTag() instanceof View)
            ((View) item.activePill.getTag()).setVisibility(part > 0 || windowsRunning ? View.VISIBLE : View.GONE);
    }

    private void downloadWindows(Item item) {
        windowsRunning = true;
        windowsCancel = false;
        winLastAt = image.part(this);
        winLastTime = System.nanoTime();
        winSpeed = 0;
        refreshWindows(item);
        WindowsImage chosen = image;
        new Thread(() -> {
            String error = null;
            try {
                android.net.Uri file = chosen.download(this, (at, total, waiting) -> {
                    showWindowsSpeed(item, at, total, waiting);
                    return !windowsCancel;
                });
                chosen.check(this, file, (at, total, waiting) -> !windowsCancel);
                WindowsImage.publish(this, file);
            } catch (Exception e) {
                error = windowsCancel ? null : String.valueOf(e.getMessage());
            }
            String shown = error;
            main.post(() -> {
                windowsRunning = false;
                refreshWindows(item);
                if (shown != null) Toast.makeText(this, shown, Toast.LENGTH_LONG).show();
                else if (!windowsCancel) Toast.makeText(this, R.string.download_windows_ready, Toast.LENGTH_LONG).show();
            });
        }, "pocketnt-download-center").start();
    }

    private void showWindowsSpeed(Item item, long at, long total, boolean waiting) {
        long now = System.nanoTime();
        if (now - winLastTime < 350_000_000L && at < total) return;
        double instant = Math.max(0, at - winLastAt) * 1e9 / Math.max(1, now - winLastTime);
        winSpeed = winSpeed == 0 ? instant : winSpeed * 0.65 + instant * 0.35;
        winLastAt = at;
        winLastTime = now;
        main.post(() -> {
            item.running = true;
            int prog = (int) (1000 * at / Math.max(1, total));
            String eta = winSpeed > 1024 ? etaText((long) ((total - at) / winSpeed)) + " left" : "";
            setState(item, "active", prog, gbShort(at) + " / " + gbShort(total),
                    waiting ? "◷  Waiting" : "⬇  Downloading  •  "
                            + String.format(Locale.US, "%.1f MB/s", winSpeed / 1_000_000.0), eta, true);
        });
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
        for (Programs.Program p : Programs.all(this)) {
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
                LinearLayout col = new LinearLayout(this);
                col.setOrientation(LinearLayout.VERTICAL);
                col.setGravity(Gravity.CENTER);
                col.addView(artText("e", 22, 0xFF2ED3C6));
                
                return art(new int[]{0xFF062A3A, 0xFF0A4D6E, 0xFF0B2A4A}, col, "WebView2", item, false);
            }
            case "dotnet": {
                LinearLayout col = new LinearLayout(this);
                col.setOrientation(LinearLayout.VERTICAL);
                col.setGravity(Gravity.CENTER);
                col.addView(artText("∞", 22, 0xFF9B5CFF));
                
                
                return art(new int[]{0xFF1B0B3A, 0xFF2A1060, 0xFF0A1E4A}, col, ".NET", item, false);
            }
            default: {
                LinearLayout col = new LinearLayout(this);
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
        File root = Session.get(this).kernel.root();
        File to = new File(root, "ProgramData/PocketNT/" + lib.file);
        boolean[] running = {false};
        boolean[] cancel = {false};
        Runnable refresh = () -> {
            item.running = running[0] || Download.live(to);
            if (Download.live(to)) { long[] at = Download.liveProgress(to);
                setState(item, "active", at != null && at[1] > 0 ? (int) (1000 * at[0] / at[1]) : 0,
                        at != null ? pairMb(at[0], at[1]) : "Downloading", "⬇  Downloading", "", true); }
            else if (to.isFile()) setState(item, "done", 1000,
                    pairMb(to.length(), to.length()), "✓  Completed", "Just now", true);
            else if (Download.partial(to) > 0) setState(item, "paused",
                    Download.knownTotal(to) > 0 ? (int) (1000 * Download.partial(to) / Download.knownTotal(to)) : 0,
                    pairMb(Download.partial(to), Download.knownTotal(to)), "❚❚  Paused", "", true);
            else setState(item, "paused", 0, "Microsoft official", "◷  Waiting", "", false);
        };
        item.tap = () -> {
            if (running[0] || Download.live(to)) { cancel[0] = true; Download.cancel(to); return; }
            running[0] = true;
            cancel[0] = false;
            item.running = true;
            setState(item, "active", 0, "Starting", "⬇  Downloading", "", true);
            long[] last = {Download.partial(to), System.nanoTime()};
            double[] rate = {0};
            new Thread(() -> {
                String error = null;
                try {
                    to.getParentFile().mkdirs();
                    Download.get(this, lib.url, null, to, (done, all) -> {
                        long now = System.nanoTime();
                        if (now - last[1] > 350_000_000L || done == all) {
                            double instant = Math.max(0, done - last[0]) * 1e9 / Math.max(1, now - last[1]);
                            rate[0] = rate[0] == 0 ? instant : rate[0] * .65 + instant * .35;
                            last[0] = done; last[1] = now;
                            main.post(() -> {
                                item.running = true;
                                setState(item, "active", all > 0 ? (int) (1000 * done / all) : 0,
                                        pairMb(done, all),
                                        "⬇  Downloading  •  " + String.format(Locale.US, "%.1f MB/s", rate[0] / 1_000_000.0),
                                        rate[0] > 1024 && all > done ? etaText((long) ((all - done) / rate[0])) + " left" : "", true);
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
                        Toast.makeText(this, shown, Toast.LENGTH_LONG).show();
                    }
                });
            }, "pocketnt-library").start();
        };
        refresh.run();
        return item.card;
    }

    private LinearLayout chromeCard() {
        Programs.Program chrome = null;
        for (Programs.Program p : Programs.all(this))
            if (p.name.equals("Google Chrome")) { chrome = p; break; }
        Item item = baseCard(false, "Chrome", "Browser");
        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.store_chrome);
        int iconSize = Math.max(34, Math.min(64, artHeight * 60 / 100));
        icon.setLayoutParams(new FrameLayout.LayoutParams(dp(iconSize), dp(iconSize), Gravity.CENTER));
        String meta = chrome == null ? "Browser" : chrome.arch
                + (chrome.mb > 0 ? "  •  " + chrome.mb + " MB" : "");
        finishCard(item, art(new int[]{0xFF1A1210, 0xFF2A1A12, 0xFF121A12}, icon, null, item, false),
                "Chrome", meta);
        if (chrome == null) {
            setState(item, "paused", 0, "Queued", "◷  Waiting", "", false);
            item.tap = () -> startActivity(new Intent(this, StoreActivity.class));
            return item.card;
        }
        Programs.Program program = chrome;
        File root = Session.get(this).kernel.root();
        Programs store = new Programs(this, root);
        boolean[] running = {false};
        boolean[] cancel = {false};
        Runnable refresh = () -> {
            item.running = running[0];
            if (store.has(program)) setState(item, "done", 1000,
                    (program.mb > 0 ? program.mb + " MB" : "Installed"), "✓  Completed", "Installed", true);
            else if (store.downloaded(program)) setState(item, "done", 1000,
                    pairMb(new File(root, "ProgramData/PocketNT/" + program.file).length(),
                            new File(root, "ProgramData/PocketNT/" + program.file).length()),
                    "✓  Completed", "Ready", true);
            else if (store.partial(program) > 0) setState(item, "paused",
                    program.mb > 0 ? (int) (1000 * store.partial(program) / (program.mb * 1048576L)) : 0,
                    pairMb(store.partial(program), program.mb * 1048576L), "❚❚  Paused", "", true);
            else setState(item, "paused", 0, "Queued", "◷  Waiting", "", false);
        };
        File chromeTo = new File(root, "ProgramData/PocketNT/" + program.file);
        item.tap = () -> {
            if (running[0] || Download.live(chromeTo)) { cancel[0] = true; Download.cancel(chromeTo); return; }
            if (store.has(program) || store.downloaded(program)) { startActivity(new Intent(this, StoreActivity.class)); return; }
            running[0] = true;
            cancel[0] = false;
            item.running = true;
            setState(item, "active", 0, "Starting", "⬇  Downloading", "", true);
            File to = chromeTo;
            long[] last = {Download.partial(to), System.nanoTime()};
            double[] rate = {0};
            new Thread(() -> {
                String error = null;
                try {
                    to.getParentFile().mkdirs();
                    Download.get(this, program.address, program.sha256, to, (done, all) -> {
                        long now = System.nanoTime();
                        if (now - last[1] > 350_000_000L || done == all) {
                            double instant = Math.max(0, done - last[0]) * 1e9 / Math.max(1, now - last[1]);
                            rate[0] = rate[0] == 0 ? instant : rate[0] * .65 + instant * .35;
                            last[0] = done; last[1] = now;
                            main.post(() -> {
                                item.running = true;
                                setState(item, "active", all > 0 ? (int) (1000 * done / all) : 0,
                                        pairMb(done, all),
                                        "⬇  Downloading  •  " + String.format(Locale.US, "%.1f MB/s", rate[0] / 1_000_000.0),
                                        "", true);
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
                        Toast.makeText(this, shown, Toast.LENGTH_LONG).show();
                    }
                    else if (!cancel[0]) Toast.makeText(this, R.string.download_library_ready, Toast.LENGTH_LONG).show();
                });
            }, "pocketnt-chrome").start();
        };
        refresh.run();
        return item.card;
    }

    private LinearLayout programsCard() {
        Item item = baseCard(false, "All Programs", "Store");
        ImageView panes = new ImageView(this);
        panes.setImageResource(R.drawable.ic_plump_windows);
        int allSize = Math.max(32, Math.min(58, artHeight * 55 / 100));
        panes.setLayoutParams(new FrameLayout.LayoutParams(dp(allSize), dp(allSize), Gravity.CENTER));
        finishCard(item, art(new int[]{0xFF10200A, 0xFF243A0A, 0xFF141A10}, panes, "winget", item, false),
                "All Programs", Programs.all(this).size() + " official programs");
        setState(item, "paused", 0, "4 connections  •  Resume", "⬇  Open the store", "", true);
        item.tap = () -> startActivity(new Intent(this, StoreActivity.class));
        return item.card;
    }

    private LinearLayout bottomNav() {
        LinearLayout nav = new LinearLayout(this);
        nav.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        nav.setGravity(Gravity.CENTER_VERTICAL);
        nav.setPadding(0, dp(2), 0, 0);
        nav.addView(new View(this), new LinearLayout.LayoutParams(dp(104), 1));
        LinearLayout center = new LinearLayout(this);
        center.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        center.setGravity(Gravity.CENTER);
        center.addView(navItem("⌂", "Home", false, v -> finish()));
        center.addView(navItem("⬇", "Downloads", true, v -> { }));
        center.addView(navItem("▤", "Library", false,
                v -> startActivity(new Intent(this, AppsActivity.class))));
        center.addView(navItem("▦", "Files", false,
                v -> startActivity(new Intent(this, AppsActivity.class))));
        center.addView(navItem("⚙", "Settings", false,
                v -> startActivity(new Intent(this, MainActivity.class))));
        nav.addView(center, new LinearLayout.LayoutParams(0, -2, 1));
        Button manage = pillButton("☰  Manage", true);
        manage.setTextSize(12);
        manage.setOnClickListener(v -> { Ui.press(v); startActivity(new Intent(this, StoreActivity.class)); });
        nav.addView(manage, new LinearLayout.LayoutParams(dp(104), dp(32)));
        return nav;
    }

    private LinearLayout navItem(String glyph, String label, boolean active, View.OnClickListener tap) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER);
        Button circle = circleButton(glyph, active, active ? 18 : 16);
        circle.setOnClickListener(v -> { Ui.press(circle); tap.onClick(v); });
        int size = active ? 33 : 29;
        item.addView(circle, new LinearLayout.LayoutParams(dp(size), dp(size)));
        TextView name = text(10, active ? LIME : FAINT, active);
        name.setText(label);
        name.setGravity(Gravity.CENTER);
        item.addView(name);
        item.setLayoutParams(new LinearLayout.LayoutParams(dp(68), -2));
        return item;
    }

    private LinearLayout footer() {
        LinearLayout foot = new LinearLayout(this);
        foot.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        foot.setGravity(Gravity.CENTER_VERTICAL);
        foot.setPadding(dp(2), dp(3), dp(2), 0);
        GradientDrawable line = new GradientDrawable();
        line.setColor(0xFF262626);
        // Top hairline via background of a thin spacer is skipped; spacing matches reference.
        long free = getFilesDir().getUsableSpace();
        TextView left = text(10, FAINT, false);
        left.setText(String.format(Locale.US, "%.1f GB free", free / 1_000_000_000.0));
        left.setSingleLine();
        foot.addView(left, new LinearLayout.LayoutParams(dp(92), -2));
        footCounts = text(9, FAINT, false);
        footCounts.setSingleLine();
        footCounts.setGravity(Gravity.CENTER);
        foot.addView(footCounts, new LinearLayout.LayoutParams(0, -2, 1));
        TextView right = text(10, DIM, false);
        String version = "";
        try { version = getPackageManager().getPackageInfo(getPackageName(), 0).versionName; }
        catch (Exception ignored) { }
        right.setText("PocketNT v" + version + "  ");
        right.setGravity(Gravity.RIGHT);
        right.setSingleLine();
        foot.addView(right, new LinearLayout.LayoutParams(dp(112), -2));
        ImageView panes = new ImageView(this);
        panes.setImageResource(R.drawable.ic_plump_windows);
        foot.addView(panes, new LinearLayout.LayoutParams(dp(16), dp(16)));
        return foot;
    }

    private ProgressBar bar() {
        ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(1000);
        bar.setProgressTintList(ColorStateList.valueOf(LIME));
        bar.setProgressBackgroundTintList(ColorStateList.valueOf(0xFF3D3D3D));
        return bar;
    }

    /** A real icon button: vector icon, button role for accessibility, label and tooltip. */
    private ImageButton iconButton(int iconRes, String label) {
        ImageButton b = new ImageButton(this);
        b.setImageResource(iconRes);
        b.setImageTintList(ColorStateList.valueOf(INK));
        b.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        b.setPadding(dp(8), dp(7), dp(8), dp(7));
        b.setContentDescription(label);
        b.setTooltipText(label);
        b.setFocusable(true);
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xFF262626);
        g.setCornerRadius(dp(999));
        g.setStroke(dp(1), LINE);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x55DFFF00), g, g));
        return b;
    }

    private Button circleButton(String glyph, boolean active, int sp) {
        Button b = new Button(this);
        b.setText(glyph);
        b.setAllCaps(false);
        b.setTextSize(sp);
        b.setTextColor(active ? 0xFF141414 : INK);
        b.setTypeface(getResources().getFont(R.font.cairo), Typeface.BOLD);
        b.setPadding(0, 0, 0, 0);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(active ? LIME : 0xFF262626);
        g.setStroke(dp(1), active ? LIME : LINE);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x55DFFF00), g, g));
        return b;
    }

    private Button pillButton(String label, boolean filled) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(12);
        b.setTypeface(getResources().getFont(R.font.cairo), Typeface.BOLD);
        b.setPadding(dp(14), 0, dp(14), 0);
        stylePill(b, filled, false);
        return b;
    }

    private void stylePill(Button b, boolean filled, boolean inFilterBox) {
        b.setTextColor(filled ? 0xFF141414 : FAINT);
        GradientDrawable g = new GradientDrawable();
        g.setColor(filled ? LIME : inFilterBox ? 0x00000000 : 0xFF262626);
        g.setCornerRadius(dp(999));
        if (!inFilterBox) g.setStroke(dp(1), filled ? LIME : LINE);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x55DFFF00), g, g));
    }

    private TextView text(int sp, int color, boolean bold) { return Ui.text(this, sp, color, bold); }
    private int dp(int v) { return Ui.dp(this, v); }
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
    private static String etaText(long seconds) {
        if (seconds < 60) return seconds + " sec";
        if (seconds < 3600) return (seconds / 60) + " min";
        return (seconds / 3600) + " h " + ((seconds % 3600) / 60) + " min";
    }
}
