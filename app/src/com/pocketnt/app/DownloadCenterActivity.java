package com.pocketnt.app;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Download Center in the dark lime reference style: horizontal cards, lime pills, round nav. */
public final class DownloadCenterActivity extends Activity {
    private static final int INK = 0xFFFFFFFF, FAINT = 0xFFB8B8B8, LIME = 0xFFDFFF00, CARD = 0xFF2B2B2B, LINE = 0xFF3A3A3A;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final List<View> cards = new ArrayList<>();
    private WindowsImage image;
    private LinearLayout windowsCardView;
    private TextView windowsState, windowsMeta, speed, windowsPct;
    private ProgressBar windowsBar;
    private Button windowsButton;
    private volatile boolean windowsRunning, windowsCancel;
    private long lastAt, lastTime;
    private double shownSpeed;

    private static final class Library {
        final String name, about, arch, url, file;
        Library(String n, String a, String arch, String url, String file) {
            name = n; about = a; this.arch = arch; this.url = url; this.file = file;
        }
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Language.followPhone(this);
        image = WindowsImage.of(getResources().getConfiguration().getLocales().get(0));
        getWindow().setDecorFitsSystemWindows(false);
        Ui.bars(this);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(18), dp(10), dp(18), dp(8));
        page.setOnApplyWindowInsetsListener((v, in) -> {
            Insets i = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(dp(18) + i.left, dp(10) + i.top, dp(18) + i.right, dp(8) + i.bottom);
            return WindowInsets.CONSUMED;
        });
        page.setBackground(Ui.ground());
        page.addView(head());
        page.addView(filters());

        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        LinearLayout row = new LinearLayout(this);
        row.setPadding(dp(2), dp(8), dp(2), dp(4));
        row.addView(windowsCard());
        for (Library library : libraries()) row.addView(libraryCard(library));
        row.addView(programsCard());
        for (int i = 0; i < row.getChildCount(); i++) Ui.enter(row.getChildAt(i), i);
        scroll.addView(row);
        page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        page.addView(bottomNav());
        // footer omitted: cards need the height in landscape
        setContentView(page);
        Ui.pageIn(page);
        refreshWindows();
    }

    private LinearLayout head() {
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.ic_plump_windows);
        head.addView(logo, new LinearLayout.LayoutParams(dp(30), dp(30)));
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(dp(10), 0, dp(10), 0);
        TextView title = text(16, INK, true);
        title.setText("PocketNT");
        titles.addView(title);
        TextView sub = text(9, FAINT, true);
        sub.setText("DOWNLOAD CENTER");
        sub.setLetterSpacing(0.22f);
        titles.addView(sub);
        head.addView(titles);
        TextView center = text(14, INK, true);
        center.setText(R.string.download_center_title);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, -2, 1);
        cp.setMarginStart(dp(14));
        head.addView(center, cp);
        TextView fast = text(11, 0xFF141414, true);
        fast.setText(R.string.download_fast_badge);
        fast.setGravity(Gravity.CENTER);
        fast.setPadding(dp(14), dp(7), dp(14), dp(7));
        fast.setBackground(Ui.accent(this));
        head.addView(fast);
        Button back = circle("‹", false);
        back.setContentDescription(getString(R.string.back));
        back.setOnClickListener(v -> { Ui.press(v); finish(); });
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(dp(40), dp(40));
        bp.setMarginStart(dp(10));
        head.addView(back, bp);
        return head;
    }

    private LinearLayout filters() {
        LinearLayout box = new LinearLayout(this);
        box.setGravity(Gravity.CENTER);
        box.setPadding(0, dp(6), 0, 0);
        int[] labels = {R.string.filter_all, R.string.filter_active, R.string.filter_done, R.string.filter_paused};
        String[] keys = {"all", "active", "done", "paused"};
        List<Button> pills = new ArrayList<>();
        for (int i = 0; i < labels.length; i++) {
            String key = keys[i];
            Button pill = pill(getString(labels[i]), i == 0);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, dp(27));
            p.setMarginStart(dp(4)); p.setMarginEnd(dp(4));
            pill.setLayoutParams(p);
            pill.setOnClickListener(v -> {
                Ui.press(v);
                for (Button other : pills) stylePill(other, other == pill);
                int shown = 0;
                for (View card : cards) {
                    boolean show = key.equals("all") || key.equals(card.getTag());
                    card.setVisibility(show ? View.VISIBLE : View.GONE);
                    if (show) Ui.enter(card, shown++);
                }
            });
            pills.add(pill);
            box.addView(pill);
        }
        return box;
    }

    private FrameLayout tile(String badge) {
        FrameLayout tile = new FrameLayout(this);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] {0xFF202020, 0xFF2B2B2B});
        bg.setCornerRadius(dp(20));
        bg.setStroke(dp(1), LINE);
        tile.setBackground(bg);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.ic_plump_windows);
        tile.addView(logo, new FrameLayout.LayoutParams(dp(32), dp(32), Gravity.CENTER));
        if (badge != null) {
            TextView chip = text(9, LIME, true);
            chip.setText(badge);
            chip.setPadding(dp(8), dp(1), dp(8), dp(1));
            GradientDrawable chipBg = new GradientDrawable();
            chipBg.setColor(0xCC1A1A1A); chipBg.setCornerRadius(dp(999)); chipBg.setStroke(dp(1), LINE);
            chip.setBackground(chipBg);
            FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.START);
            p.setMargins(dp(7), dp(4), dp(7), dp(4));
            tile.addView(chip, p);
        }
        return tile;
    }

    private LinearLayout windowsCard() {
        LinearLayout card = card(true);
        windowsCardView = card;
        card.addView(tile(image.name), new LinearLayout.LayoutParams(-1, dp(28)));
        TextView name = text(15, INK, true);
        name.setText(R.string.download_windows_title);
        name.setPadding(0, dp(3), 0, 0);
        card.addView(name);
        windowsMeta = text(10, FAINT, false); windowsMeta.setSingleLine();
        card.addView(windowsMeta);
        LinearLayout barRow = new LinearLayout(this);
        barRow.setGravity(Gravity.CENTER_VERTICAL);
        windowsBar = bar();
        barRow.addView(windowsBar, new LinearLayout.LayoutParams(0, dp(7), 1));
        windowsPct = text(11, LIME, true);
        windowsPct.setPadding(dp(8), 0, 0, 0);
        barRow.addView(windowsPct);
        LinearLayout.LayoutParams brp = new LinearLayout.LayoutParams(-1, -2);
        brp.topMargin = dp(3);
        card.addView(barRow, brp);
        windowsState = text(10, LIME, true); windowsState.setSingleLine();
        windowsState.setPadding(0, dp(2), 0, 0);
        card.addView(windowsState);
        speed = text(10, FAINT, false); speed.setSingleLine(); speed.setVisibility(View.GONE);
        card.addView(speed);
        LinearLayout actions = new LinearLayout(this);
        actions.setPadding(0, dp(2), 0, 0);
        Button language = pill(image.name, false);
        language.setOnClickListener(v -> { Ui.press(v); chooseLanguage(language); });
        actions.addView(language, new LinearLayout.LayoutParams(0, dp(28), 1));
        windowsButton = pill("", true);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(0, dp(28), 1.4f);
        bp.setMarginStart(dp(8));
        windowsButton.setLayoutParams(bp);
        windowsButton.setOnClickListener(v -> {
            Ui.press(v);
            if (windowsRunning) windowsCancel = true;
            else downloadWindows();
        });
        actions.addView(windowsButton);
        card.addView(actions);
        cards.add(card);
        return card;
    }

    private void chooseLanguage(Button button) {
        String[] names = new String[WindowsImage.ALL.length];
        int selected = 0;
        for (int i = 0; i < names.length; i++) {
            names[i] = WindowsImage.ALL[i].name;
            if (WindowsImage.ALL[i] == image) selected = i;
        }
        VioletDialog.choice(this, getString(R.string.download_windows_language), names, selected,
                getString(R.string.cancel), i -> {
                    image = WindowsImage.ALL[i];
                    button.setText(image.name);
                    refreshWindows();
                });
    }

    private void refreshWindows() {
        windowsMeta.setText(Language.latin(getString(R.string.download_windows_meta,
                WindowsImage.VERSION, image.name, gb(image.size))));
        long part = image.part(this);
        boolean here = image.here(this) != null;
        int pct = here ? 100 : (int) (100 * part / Math.max(1, image.size));
        windowsBar.setProgress(here ? 1000 : (int) (1000 * part / Math.max(1, image.size)));
        windowsPct.setText(pct + "%");
        windowsCardView.setTag(here ? "done" : windowsRunning ? "active" : "paused");
        windowsState.setText(here ? getString(R.string.download_windows_ready)
                : part > 0 ? Language.latin(getString(R.string.download_windows_part, gb(part)))
                : getString(R.string.download_windows_direct));
        windowsButton.setText(windowsRunning ? R.string.store_cancel
                : here ? R.string.download_windows_install
                : part > 0 ? R.string.store_resume : R.string.download_now);
        if (!windowsRunning) { speed.setVisibility(View.GONE); windowsState.setVisibility(View.VISIBLE); }
    }

    private void downloadWindows() {
        if (image.here(this) != null) {
            startActivity(new Intent(this, MainActivity.class));
            return;
        }
        windowsRunning = true;
        windowsCancel = false;
        lastAt = image.part(this);
        lastTime = System.nanoTime();
        shownSpeed = 0;
        refreshWindows();
        WindowsImage chosen = image;
        new Thread(() -> {
            String error = null;
            try {
                android.net.Uri file = chosen.download(this, (at, total, waiting) -> {
                    showSpeed(at, total, waiting);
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
                refreshWindows();
                if (shown != null) Toast.makeText(this, shown, Toast.LENGTH_LONG).show();
                else if (!windowsCancel) Toast.makeText(this, R.string.download_windows_ready, Toast.LENGTH_LONG).show();
            });
        }, "pocketnt-download-center").start();
    }

    private void showSpeed(long at, long total, boolean waiting) {
        long now = System.nanoTime();
        if (now - lastTime < 350_000_000L && at < total) return;
        double instant = Math.max(0, at - lastAt) * 1e9 / Math.max(1, now - lastTime);
        shownSpeed = shownSpeed == 0 ? instant : shownSpeed * 0.65 + instant * 0.35;
        lastAt = at;
        lastTime = now;
        main.post(() -> {
            speed.setVisibility(View.VISIBLE); windowsState.setVisibility(View.GONE);
            windowsBar.setProgress((int) (1000 * at / Math.max(1, total)));
            windowsPct.setText((int) (100 * at / Math.max(1, total)) + "%");
            long left = Math.max(0, total - at);
            String eta = shownSpeed > 1024 ? eta((long) (left / shownSpeed)) : "—";
            speed.setText(waiting ? getString(R.string.download_waiting)
                    : Language.latin(getString(R.string.download_speed, gb(at), gb(total),
                    String.format(Locale.US, "%.1f", shownSpeed / 1_000_000.0), eta)));
        });
    }

    private List<Library> libraries() {
        List<Library> out = new ArrayList<>();
        out.add(new Library("Visual C++ Runtime", getString(R.string.download_library_vcpp), "ARM64",
                "https://aka.ms/vs/17/release/vc_redist.arm64.exe", "vc_redist.arm64.exe"));
        out.add(new Library("Visual C++ Runtime", getString(R.string.download_library_vcpp), "x64",
                "https://aka.ms/vs/17/release/vc_redist.x64.exe", "vc_redist.x64.exe"));
        out.add(new Library("Visual C++ Runtime", getString(R.string.download_library_vcpp), "x86",
                "https://aka.ms/vs/17/release/vc_redist.x86.exe", "vc_redist.x86.exe"));
        out.add(new Library("WebView2 Runtime", getString(R.string.download_library_webview), "ARM64",
                "https://go.microsoft.com/fwlink/p/?LinkId=2124703", "MicrosoftEdgeWebview2Setup.exe"));
        for (Programs.Program p : Programs.all(this)) {
            String n = p.name.toLowerCase(Locale.ROOT);
            if ((n.contains("desktop runtime") || n.contains("dotnet runtime")) && p.arch.equalsIgnoreCase("ARM64")) {
                out.add(new Library(p.name, getString(R.string.download_library_dotnet), p.arch, p.address, p.file));
                break;
            }
        }
        return out;
    }

    private LinearLayout libraryCard(Library library) {
        LinearLayout card = card(false);
        card.addView(tile(library.arch), new LinearLayout.LayoutParams(-1, dp(28)));
        TextView name = text(15, INK, true);
        name.setText(Language.latin(library.name));
        name.setSingleLine();
        name.setPadding(0, dp(3), 0, 0);
        card.addView(name);
        TextView about = text(11, FAINT, false);
        about.setText(library.about);
        card.addView(about);
        ProgressBar bar = bar();
        LinearLayout.LayoutParams barP = new LinearLayout.LayoutParams(-1, dp(7));
        barP.topMargin = dp(6);
        card.addView(bar, barP);
        TextView state = text(11, LIME, true);
        state.setPadding(0, dp(4), 0, dp(6));
        card.addView(state);
        Button button = pill(getString(R.string.download_now), true);
        card.addView(button, new LinearLayout.LayoutParams(-1, dp(28)));
        File root = Session.get(this).kernel.root();
        File to = new File(root, "ProgramData/PocketNT/" + library.file);
        if (to.isFile()) {
            state.setText(R.string.download_library_ready);
            button.setText(R.string.download_again);
            bar.setProgress(1000);
            card.setTag("done");
        } else if (Download.partial(to) > 0) {
            state.setText(R.string.download_library_part);
            button.setText(R.string.store_resume);
            card.setTag("paused");
        } else {
            state.setText(R.string.download_windows_direct);
            card.setTag("paused");
        }
        boolean[] running = {false};
        boolean[] cancel = {false};
        button.setOnClickListener(v -> {
            Ui.press(v);
            if (running[0]) { cancel[0] = true; return; }
            running[0] = true;
            cancel[0] = false;
            card.setTag("active");
            button.setText(R.string.store_cancel);
            long[] last = {Download.partial(to), System.nanoTime()};
            double[] rate = {0};
            new Thread(() -> {
                String error = null;
                try {
                    to.getParentFile().mkdirs();
                    Download.get(this, library.url, null, to, (done, all) -> {
                        long now = System.nanoTime();
                        if (now - last[1] > 350_000_000L || done == all) {
                            double instant = Math.max(0, done - last[0]) * 1e9 / Math.max(1, now - last[1]);
                            rate[0] = rate[0] == 0 ? instant : rate[0] * .65 + instant * .35;
                            last[0] = done; last[1] = now;
                            main.post(() -> {
                                if (all > 0) bar.setProgress((int) (1000 * done / all));
                                state.setText(Language.latin(getString(R.string.download_speed,
                                        mb(done), mb(all), String.format(Locale.US, "%.1f", rate[0] / 1_000_000.0),
                                        rate[0] > 1024 && all > done ? eta((long) ((all - done) / rate[0])) : "—")));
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
                    card.setTag(to.isFile() ? "done" : "paused");
                    button.setText(to.isFile() ? R.string.download_again : R.string.store_resume);
                    state.setText(shown != null ? shown
                            : to.isFile() ? getString(R.string.download_library_ready)
                            : getString(R.string.download_library_part));
                    if (to.isFile()) bar.setProgress(1000);
                });
            }, "pocketnt-library").start();
        });
        cards.add(card);
        return card;
    }

    private LinearLayout programsCard() {
        LinearLayout card = card(false);
        card.setTag("paused");
        card.addView(tile("winget"), new LinearLayout.LayoutParams(-1, dp(28)));
        TextView name = text(15, INK, true);
        name.setText(R.string.download_programs_title);
        name.setPadding(0, dp(3), 0, 0);
        card.addView(name);
        TextView count = text(12, LIME, true);
        count.setText(Language.latin(getString(R.string.download_programs_count, Programs.all(this).size())));
        card.addView(count);
        TextView about = text(11, FAINT, false);
        about.setText(R.string.download_programs_about);
        about.setPadding(0, dp(2), 0, dp(6));
        card.addView(about);
        Button open = pill(getString(R.string.download_open_store), true);
        open.setOnClickListener(v -> { Ui.press(v); startActivity(new Intent(this, StoreActivity.class)); });
        card.addView(open, new LinearLayout.LayoutParams(-1, dp(28)));
        cards.add(card);
        return card;
    }

    private LinearLayout bottomNav() {
        LinearLayout nav = new LinearLayout(this);
        nav.setGravity(Gravity.CENTER);
        nav.setPadding(0, dp(6), 0, dp(2));
        nav.addView(navItem("⌂", getString(R.string.nav_home), false, v -> finish()));
        nav.addView(navItem("↓", getString(R.string.download_center), true, v -> { }));
        nav.addView(navItem("▦", getString(R.string.download_open_store), false,
                v -> startActivity(new Intent(this, StoreActivity.class))));
        nav.addView(navItem("▤", getString(R.string.apps_title), false,
                v -> startActivity(new Intent(this, AppsActivity.class))));
        nav.addView(navItem("⚙", getString(R.string.nav_settings), false,
                v -> startActivity(new Intent(this, MainActivity.class))));
        return nav;
    }

    private LinearLayout navItem(String glyph, String label, boolean active, View.OnClickListener tap) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER);
        Button circle = circle(glyph, active);
        circle.setOnClickListener(v -> { Ui.press(circle); tap.onClick(v); });
        item.addView(circle, new LinearLayout.LayoutParams(dp(30), dp(30)));
        TextView name = text(10, active ? LIME : FAINT, active);
        name.setText(label);
        name.setGravity(Gravity.CENTER);
        item.addView(name);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(86), -2);
        item.setLayoutParams(p);
        return item;
    }

    private LinearLayout footer() {
        LinearLayout foot = new LinearLayout(this);
        foot.setGravity(Gravity.CENTER_VERTICAL);
        foot.setPadding(dp(4), dp(4), dp(4), 0);
        long free = getFilesDir().getUsableSpace();
        TextView left = text(10, FAINT, false);
        left.setText(Language.latin(getString(R.string.free_space, gb(free))));
        foot.addView(left, new LinearLayout.LayoutParams(0, -2, 1));
        TextView mid = text(10, FAINT, false);
        mid.setText(R.string.download_fast_badge);
        foot.addView(mid);
        TextView right = text(10, FAINT, false);
        right.setText("PocketNT");
        right.setPadding(dp(16), 0, 0, 0);
        foot.addView(right);
        return foot;
    }

    private LinearLayout card(boolean active) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(12), dp(8), dp(12), dp(8));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(CARD);
        bg.setCornerRadius(dp(26));
        bg.setStroke(dp(active ? 2 : 1), active ? LIME : LINE);
        card.setBackground(bg);
        card.setElevation(dp(6));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(252), -1);
        p.setMarginEnd(dp(12));
        card.setLayoutParams(p);
        return card;
    }

    private ProgressBar bar() {
        ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(1000);
        bar.setProgressTintList(ColorStateList.valueOf(LIME));
        bar.setProgressBackgroundTintList(ColorStateList.valueOf(LINE));
        return bar;
    }

    private Button circle(String glyph, boolean active) {
        Button b = new Button(this);
        b.setText(glyph);
        b.setAllCaps(false);
        b.setTextSize(17);
        b.setTextColor(active ? 0xFF141414 : INK);
        b.setTypeface(getResources().getFont(R.font.cairo), Typeface.BOLD);
        b.setPadding(0, 0, 0, 0);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(active ? LIME : CARD);
        g.setStroke(dp(1), active ? LIME : LINE);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x55DFFF00), g, g));
        return b;
    }

    private Button pill(String label, boolean filled) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(12);
        b.setTypeface(getResources().getFont(R.font.cairo), Typeface.BOLD);
        b.setPadding(dp(14), 0, dp(14), 0);
        stylePill(b, filled);
        return b;
    }

    private void stylePill(Button b, boolean filled) {
        b.setTextColor(filled ? 0xFF141414 : INK);
        GradientDrawable g = new GradientDrawable();
        g.setColor(filled ? LIME : CARD);
        g.setCornerRadius(dp(999));
        g.setStroke(dp(1), filled ? LIME : LINE);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x55DFFF00), g, g));
    }

    private TextView text(int sp, int color, boolean bold) {
        return Ui.text(this, sp, color, bold);
    }

    private int dp(int v) { return Ui.dp(this, v); }
    private static String gb(long bytes) {
        return String.format(Locale.US, "%.2f GB", bytes / 1_000_000_000.0);
    }
    private static String mb(long bytes) {
        return String.format(Locale.US, "%.1f MB", bytes / 1_000_000.0);
    }
    private static String eta(long seconds) {
        if (seconds < 60) return seconds + "s";
        if (seconds < 3600) return (seconds / 60) + "m " + (seconds % 60) + "s";
        return (seconds / 3600) + "h " + ((seconds % 3600) / 60) + "m";
    }
}
