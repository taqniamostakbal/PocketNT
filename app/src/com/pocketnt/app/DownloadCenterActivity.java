package com.pocketnt.app;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.graphics.Insets;
import android.view.Gravity;
import android.view.WindowInsets;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** One professional place for the Windows image, runtime libraries and fast program downloads. */
public final class DownloadCenterActivity extends Activity {
    private static final int INK = 0xFFF7FAFF, FAINT = 0xFFB9C8E8, BLUE = 0xFF1677FF, SKY = 0xFF35B6FF;
    private final Handler main = new Handler(Looper.getMainLooper());
    private WindowsImage image;
    private TextView windowsState, windowsMeta, speed;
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
        page.setPadding(dp(16), dp(10), dp(16), dp(12));
        page.setOnApplyWindowInsetsListener((v, in) -> {
            Insets i = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(dp(16) + i.left, dp(10) + i.top, dp(16) + i.right, dp(12) + i.bottom);
            return WindowInsets.CONSUMED;
        });
        page.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] {0xFF061B4D, 0xFF0A2E73, 0xFF07142F}));

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        Button back = pill("‹", false);
        back.setContentDescription(getString(R.string.back));
        back.setOnClickListener(v -> finish());
        head.addView(back, new LinearLayout.LayoutParams(dp(42), dp(42)));
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.ic_plump_windows);
        LinearLayout.LayoutParams logoP = new LinearLayout.LayoutParams(dp(38), dp(38));
        logoP.setMarginStart(dp(10));
        head.addView(logo, logoP);
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(dp(10), 0, dp(10), 0);
        TextView title = text(20, INK, true);
        title.setText(R.string.download_center_title);
        titles.addView(title);
        TextView sub = text(12, FAINT, false);
        sub.setText(R.string.download_center_subtitle);
        titles.addView(sub);
        head.addView(titles, new LinearLayout.LayoutParams(0, -2, 1));
        TextView fast = text(12, 0xFFFFFFFF, true);
        fast.setText(R.string.download_fast_badge);
        fast.setGravity(Gravity.CENTER);
        fast.setPadding(dp(14), dp(8), dp(14), dp(8));
        GradientDrawable badge = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[] {SKY, BLUE});
        badge.setCornerRadius(dp(999));
        fast.setBackground(badge);
        head.addView(fast);
        page.addView(head);

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(true);
        scroll.setScrollbarFadingEnabled(false);
        GradientDrawable thumb = new GradientDrawable();
        thumb.setColor(SKY); thumb.setCornerRadius(dp(4));
        scroll.setVerticalScrollbarThumbDrawable(thumb);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(0, dp(12), 0, dp(4));
        body.addView(windowsCard());
        body.addView(section(R.string.download_libraries_title, R.string.download_libraries_subtitle));
        for (Library library : libraries()) body.addView(libraryCard(library));
        body.addView(section(R.string.download_programs_title, R.string.download_programs_subtitle));
        body.addView(programsCard());
        scroll.addView(body);
        page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(page);
        refreshWindows();
    }

    private LinearLayout windowsCard() {
        LinearLayout card = card();
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.ic_plump_windows);
        row.addView(logo, new LinearLayout.LayoutParams(dp(54), dp(54)));
        LinearLayout words = new LinearLayout(this);
        words.setOrientation(LinearLayout.VERTICAL);
        words.setPadding(dp(12), 0, dp(12), 0);
        TextView name = text(17, INK, true);
        name.setText(R.string.download_windows_title);
        words.addView(name);
        windowsMeta = text(12, FAINT, false);
        words.addView(windowsMeta);
        windowsState = text(12, SKY, true);
        words.addView(windowsState);
        row.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
        Button language = pill(image.name, false);
        language.setOnClickListener(v -> chooseLanguage(language));
        row.addView(language);
        windowsButton = pill("", true);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(dp(150), dp(44));
        bp.setMarginStart(dp(8));
        windowsButton.setLayoutParams(bp);
        windowsButton.setOnClickListener(v -> {
            if (windowsRunning) windowsCancel = true;
            else downloadWindows();
        });
        row.addView(windowsButton);
        card.addView(row);
        windowsBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        windowsBar.setMax(1000);
        windowsBar.setProgressTintList(ColorStateList.valueOf(SKY));
        windowsBar.setProgressBackgroundTintList(ColorStateList.valueOf(0xFF17366E));
        LinearLayout.LayoutParams barP = new LinearLayout.LayoutParams(-1, dp(8));
        barP.topMargin = dp(12);
        card.addView(windowsBar, barP);
        speed = text(12, FAINT, false);
        speed.setPadding(0, dp(7), 0, 0);
        card.addView(speed);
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
        windowsBar.setProgress(here ? 1000 : (int) (1000 * part / Math.max(1, image.size)));
        windowsState.setText(here ? getString(R.string.download_windows_ready)
                : part > 0 ? Language.latin(getString(R.string.download_windows_part, gb(part)))
                : getString(R.string.download_windows_direct));
        windowsButton.setText(windowsRunning ? R.string.store_cancel
                : here ? R.string.download_windows_install
                : part > 0 ? R.string.store_resume : R.string.download_now);
        if (!windowsRunning) speed.setText(R.string.download_speed_note);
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
            windowsBar.setProgress((int) (1000 * at / Math.max(1, total)));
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
        LinearLayout card = card();
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.ic_plump_windows);
        row.addView(logo, new LinearLayout.LayoutParams(dp(38), dp(38)));
        LinearLayout words = new LinearLayout(this);
        words.setOrientation(LinearLayout.VERTICAL);
        words.setPadding(dp(11), 0, dp(11), 0);
        TextView name = text(15, INK, true);
        name.setText(Language.latin(library.name + "  ·  " + library.arch));
        words.addView(name);
        TextView about = text(12, FAINT, false);
        about.setText(library.about);
        words.addView(about);
        TextView state = text(11, SKY, true);
        words.addView(state);
        row.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
        Button button = pill(getString(R.string.download_now), true);
        button.setLayoutParams(new LinearLayout.LayoutParams(dp(132), dp(42)));
        row.addView(button);
        card.addView(row);
        ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(1000);
        bar.setProgressTintList(ColorStateList.valueOf(SKY));
        bar.setProgressBackgroundTintList(ColorStateList.valueOf(0xFF17366E));
        LinearLayout.LayoutParams barP = new LinearLayout.LayoutParams(-1, dp(6));
        barP.topMargin = dp(9);
        card.addView(bar, barP);
        File root = Session.get(this).kernel.root();
        File to = new File(root, "ProgramData/PocketNT/" + library.file);
        if (to.isFile()) {
            state.setText(R.string.download_library_ready);
            button.setText(R.string.download_again);
            bar.setProgress(1000);
        } else if (Download.partial(to) > 0) {
            state.setText(R.string.download_library_part);
            button.setText(R.string.store_resume);
        }
        boolean[] running = {false};
        boolean[] cancel = {false};
        button.setOnClickListener(v -> {
            if (running[0]) { cancel[0] = true; return; }
            running[0] = true;
            cancel[0] = false;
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
                    button.setText(to.isFile() ? R.string.download_again : R.string.store_resume);
                    state.setText(shown != null ? shown
                            : to.isFile() ? getString(R.string.download_library_ready)
                            : getString(R.string.download_library_part));
                    if (to.isFile()) bar.setProgress(1000);
                });
            }, "pocketnt-library").start();
        });
        return card;
    }

    private LinearLayout programsCard() {
        LinearLayout card = card();
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout words = new LinearLayout(this);
        words.setOrientation(LinearLayout.VERTICAL);
        TextView name = text(16, INK, true);
        name.setText(Language.latin(getString(R.string.download_programs_count, Programs.all(this).size())));
        words.addView(name);
        TextView about = text(12, FAINT, false);
        about.setText(R.string.download_programs_about);
        words.addView(about);
        row.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
        Button open = pill(getString(R.string.download_open_store), true);
        open.setLayoutParams(new LinearLayout.LayoutParams(dp(150), dp(44)));
        open.setOnClickListener(v -> startActivity(new Intent(this, StoreActivity.class)));
        row.addView(open);
        card.addView(row);
        return card;
    }

    private LinearLayout section(int title, int subtitle) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(2), dp(16), dp(2), dp(8));
        TextView t = text(16, INK, true);
        t.setText(title);
        box.addView(t);
        TextView s = text(12, FAINT, false);
        s.setText(subtitle);
        box.addView(s);
        return box;
    }

    private LinearLayout card() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] {0xF2132E63, 0xF20B1D42});
        bg.setCornerRadius(dp(18));
        bg.setStroke(dp(1), 0xFF2D5DA8);
        card.setBackground(bg);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = dp(9);
        card.setLayoutParams(p);
        return card;
    }

    private Button pill(String label, boolean filled) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(13);
        b.setTextColor(0xFFFFFFFF);
        b.setTypeface(getResources().getFont(R.font.cairo), Typeface.BOLD);
        b.setPadding(dp(14), 0, dp(14), 0);
        GradientDrawable g = filled
                ? new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[] {SKY, BLUE})
                : new GradientDrawable();
        if (!filled) {
            g.setColor(0xFF102A57);
            g.setStroke(dp(1), 0xFF2D5DA8);
        }
        g.setCornerRadius(dp(999));
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x55FFFFFF), g, g));
        return b;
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
