package com.pocketnt.app;

import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.ConnectivityManager;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.os.PowerManager;
import android.os.StatFs;
import android.provider.DocumentsContract;
import android.provider.Settings;
import android.system.ErrnoException;
import android.system.Os;
import android.system.OsConstants;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.ImageView;
import android.widget.FrameLayout;
import android.view.animation.OvershootInterpolator;
import android.view.animation.DecelerateInterpolator;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileDescriptor;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * The first screens: the language, the license, the file with Windows, from Microsoft's server or from the user, and
 * then the work. libpntsetup.so (setup/ in the repository) reads the file and unpacks what PocketNT uses.
 */
final class Setup {
    static final int PICK = 2;  // the request code of the file chooser
    private static final String TERMS = "https://www.microsoft.com/useterms";
    private static final long ROOT = 6_500_000_000L;  // the files of Windows, with some room to start
    private static final int LIGHT = 0xFF5B4B7A, ACCENT = 0xFF7C3AED, WARNING = 0xFFB45309, INK = 0xFF241447;

    private enum Page { LANGUAGE, AGREE, GET, WORK, READY }

    private final MainActivity activity;
    private final Kernel kernel;
    private final Runnable done, back;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final SharedPreferences prefs;

    private Page page;
    private WindowsImage image;
    private ScrollView scroll;
    private String problem;            // why the work stopped, for the page with the file
    private boolean problemIsSpace;
    private Uri kept;                  // the app's own copy of the file Windows was made from

    private volatile Process process;
    private volatile boolean cancelled, working;
    private volatile boolean discard;  // the user does not want the rest of the download

    /** `back` leads to the Windows there is already, null if there is none. */
    Setup(MainActivity activity, Kernel kernel, Runnable done, Runnable back) {
        this.activity = activity;
        this.kernel = kernel;
        this.done = done;
        this.back = back;
        prefs = activity.getSharedPreferences("app", Context.MODE_PRIVATE);
        String language = prefs.getString("windows language", null);
        if (language == null) {
            Locale l = Language.phone(activity);
            // Traditional characters are another language of Windows.
            boolean traditional = l.getScript().equals("Hant") || l.getScript().isEmpty()
                    && Arrays.asList("TW", "HK", "MO").contains(l.getCountry());
            language = traditional ? "en" : l.getLanguage();
        }
        image = WindowsImage.of(language);
    }

    boolean working() {
        return working;
    }

    View view() {
        scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] {0xFFDCEBFF, 0xFFE9DFFF, 0xFFFFDFF2});
        scroll.setBackground(bg);
        scroll.setFitsSystemWindows(true);
        scroll.setVerticalScrollBarEnabled(true);
        scroll.setScrollBarStyle(View.SCROLLBARS_INSIDE_OVERLAY);
        scroll.setScrollbarFadingEnabled(false);
        // After an interrupted download the user has been through the first pages.
        boolean goOn = back == null && prefs.getBoolean("terms accepted", false) && image.part(activity) > 0;
        show(goOn ? Page.GET : Page.LANGUAGE);
        FrameLayout frame = new FrameLayout(activity);
        frame.addView(new AuroraView(activity), new FrameLayout.LayoutParams(-1, -1));
        frame.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
        return frame;
    }

    /** The Back button. False if there is no page before this one. */
    boolean goBack() {
        if (working || page == Page.LANGUAGE && back == null || page == Page.READY) return false;
        if (page == Page.LANGUAGE) back.run();
        else show(page == Page.AGREE ? Page.LANGUAGE : Page.AGREE);
        return true;
    }

    /** The app has another language now. The page at work goes on as it is. */
    void onLanguage() {
        // Changing the app language also changes the Windows image offered, instead of leaving
        // the old English radio selected under an Arabic interface (and the reverse).
        if (page == Page.LANGUAGE || page == Page.AGREE || page == Page.GET) {
            String language = activity.getResources().getConfiguration().getLocales().get(0).getLanguage();
            WindowsImage next = WindowsImage.of(language);
            if (next.language.equals(language)) {
                image = next;
                prefs.edit().putString("windows language", image.language).apply();
            }
        }
        if (page != Page.WORK) show(page);
    }

    // ---- The pages ----

    private LinearLayout col;

    private void show(Page p) {
        if (p != Page.GET) problem = null;
        page = p;
        col = new LinearLayout(activity);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_VERTICAL);
        int side = Math.max(dp(24), (activity.getResources().getDisplayMetrics().widthPixels - dp(680)) / 2);
        col.setPadding(side, dp(10), side, dp(12));
        hero(p);
        switch (p) {
            case LANGUAGE: language(); break;
            case AGREE: agree(); break;
            case GET: get(); break;
            case WORK: work(); break;
            case READY: ready(); break;
        }
        scroll.removeAllViews();
        scroll.addView(col);
        boolean rtl = activity.getResources().getConfiguration().getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
        col.setAlpha(0f);
        col.setTranslationX((rtl ? -1 : 1) * dp(56));
        col.setTranslationY(dp(14));
        col.setScaleX(0.97f); col.setScaleY(0.97f);
        col.animate().alpha(1f).translationX(0f).translationY(0f).scaleX(1f).scaleY(1f)
                .setDuration(430).setInterpolator(new DecelerateInterpolator(1.6f)).start();
        for (int i = 0; i < col.getChildCount(); i++) {
            View child = col.getChildAt(i);
            child.setAlpha(0f); child.setTranslationY(dp(16));
            child.animate().alpha(1f).translationY(0f).setStartDelay(45L * i).setDuration(380)
                    .setInterpolator(new OvershootInterpolator(0.7f)).start();
        }
    }

    private void hero(Page p) {
        LinearLayout row = new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        ImageView icon = new ImageView(activity);
        icon.setImageResource(R.drawable.ic_plump_windows);
        icon.setContentDescription(string(R.string.app_name));
        row.addView(icon, new LinearLayout.LayoutParams(dp(46), dp(46)));
        icon.animate().translationY(-dp(4)).rotation(-3f).setDuration(900)
                .setInterpolator(new DecelerateInterpolator()).withEndAction(() ->
                        icon.animate().translationY(0f).rotation(3f).setDuration(900).start()).start();
        LinearLayout dots = new LinearLayout(activity);
        dots.setGravity(Gravity.CENTER);
        for (Page each : Page.values()) {
            View dot = new View(activity);
            GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                    each == p ? new int[] {0xFF7C3AED, 0xFFEC4899} : new int[] {0xFFC4B5FD, 0xFFC4B5FD});
            d.setCornerRadius(dp(6)); dot.setBackground(d);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(each == p ? 28 : 9), dp(9));
            lp.setMarginStart(dp(5)); dots.addView(dot, lp);
        }
        row.addView(dots, new LinearLayout.LayoutParams(0, -2, 1));
        ImageView sparkle = new ImageView(activity);
        sparkle.setImageResource(R.drawable.ic_sparkle);
        row.addView(sparkle, new LinearLayout.LayoutParams(dp(24), dp(24)));
        sparkle.animate().scaleX(1.35f).scaleY(1.35f).rotation(35f).setDuration(650)
                .withEndAction(() -> sparkle.animate().scaleX(1f).scaleY(1f).rotation(0f).setDuration(650).start()).start();
        col.addView(row);
    }

    private void language() {
        LinearLayout header = new LinearLayout(activity);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView heading = text(string(back == null ? R.string.language_title : R.string.again_title), 27, INK);
        heading.setTypeface(activity.getResources().getFont(R.font.cairo), Typeface.BOLD);
        heading.setAccessibilityHeading(true);
        header.addView(heading, new LinearLayout.LayoutParams(0, -2, 1));
        if (Language.canChoose()) {
            Button b = button(R.string.language_name, v -> Language.choose(activity));
            b.setMinHeight(dp(42));
            b.setContentDescription(string(R.string.language_app) + ": " + string(R.string.language_name));
            b.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_language, 0, 0, 0);
            b.setCompoundDrawablePadding(dp(8));
            header.addView(b);
        }
        col.addView(header);
        about(string(back == null ? R.string.language_about : R.string.again_about));
        String unfit = Kernel.unfit(activity);
        if (unfit != null) card().addView(text(unfit, 15, WARNING));  // better to know before the download
        RadioGroup group = new RadioGroup(activity);
        for (int i = 0; i < WindowsImage.ALL.length; i++) {
            RadioButton b = new RadioButton(activity);
            b.setId(i + 1);
            b.setText(WindowsImage.ALL[i].name);
            b.setTextColor(WindowsImage.ALL[i] == image ? Color.WHITE : INK);
            b.setTypeface(activity.getResources().getFont(R.font.cairo));
            b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
            b.setMinHeight(dp(42));
            b.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
            b.setPadding(dp(14), 0, dp(18), 0);
            int flag = switch (WindowsImage.ALL[i].language) {
                case "zh" -> R.drawable.flag_cn;
                case "ar" -> R.drawable.flag_sa;
                default -> R.drawable.flag_us;
            };
            b.setCompoundDrawablesRelativeWithIntrinsicBounds(flag, 0, 0, 0);
            b.setCompoundDrawablePadding(dp(10));
            GradientDrawable cardBg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    WindowsImage.ALL[i] == image
                            ? new int[] {0xFF7C3AED, 0xFF2563EB, 0xFFEC4899}
                            : new int[] {0xE6FFFFFF, 0xD9F3EFFF});
            cardBg.setCornerRadius(dp(18));
            cardBg.setStroke(dp(WindowsImage.ALL[i] == image ? 2 : 1),
                    WindowsImage.ALL[i] == image ? 0xFFEC4899 : 0xFFB79CFF);
            b.setBackground(cardBg);
            RadioGroup.LayoutParams lp = new RadioGroup.LayoutParams(-1, -2);
            lp.bottomMargin = dp(5);
            group.addView(b, lp);
            if (WindowsImage.ALL[i] == image) group.check(i + 1);
        }
        group.setOnCheckedChangeListener((g, id) -> {
            View picked = g.findViewById(id);
            if (picked != null) { picked.setScaleX(0.96f); picked.setScaleY(0.96f);
                picked.animate().scaleX(1f).scaleY(1f).setDuration(320).setInterpolator(new OvershootInterpolator(2f)).start(); }
            image = WindowsImage.ALL[id - 1];
            prefs.edit().putString("windows language", image.language).apply();
            Language.set(activity, image.language);
        });
        col.addView(group);
        TextView note = text(string(R.string.language_note), 13, LIGHT);
        note.setPadding(0, dp(1), 0, dp(8));
        col.addView(note);
        Button next = mainButton(R.string.next, v -> {
            prefs.edit().putString("windows language", image.language).apply();
            show(Page.AGREE);
        });
        if (back == null) row(col, next, button(R.string.help, v -> Help.show(activity)));
        else row(col, next, button(R.string.again_back, v -> back.run()));
    }

    private void agree() {
        title(R.string.agree_title);
        LinearLayout card = card();
        card.addView(text(string(R.string.agree_windows), 15, INK));
        TextView space = text(string(R.string.agree_space, gb(needed()), gb(free())), 15, needed() > free() ? WARNING : LIGHT);
        space.setPadding(0, dp(6), 0, 0);
        card.addView(space);
        CheckBox box = new CheckBox(activity);
        box.setText(string(R.string.agree_box));
        box.setTextColor(INK);
        box.setTypeface(activity.getResources().getFont(R.font.cairo));
        box.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        box.setMinHeight(dp(48));
        box.setChecked(prefs.getBoolean("terms accepted", false));
        col.addView(box);
        TextView first = text("", 13, WARNING);
        first.setPadding(0, 0, 0, dp(8));
        first.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        col.addView(first);
        box.setOnCheckedChangeListener((b, on) -> first.setText(""));
        row(col, mainButton(R.string.next, v -> {
            if (!box.isChecked()) {
                first.setText(string(R.string.agree_first));
                return;
            }
            prefs.edit().putBoolean("terms accepted", true).apply();
            show(Page.GET);
        }), button(R.string.agree_read, v -> open(TERMS)), button(R.string.back, v -> goBack()));
    }

    private void get() {
        title(R.string.get_title);
        about(string(R.string.get_about, image.version, image.name));
        if (problem != null) {
            LinearLayout card = card();
            TextView t = text(problem, 15, WARNING);
            t.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
            card.addView(t);
            Button report = button(R.string.help_report, v -> Report.show(activity));
            if (problemIsSpace) row(card, button(R.string.error_space_button, v ->
                    start(new Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS), null)), report);
            else row(card, report);
        }
        Uri here = image.here(activity);
        long part = here != null ? 0 : image.part(activity);
        if (here != null) {
            option(string(R.string.get_here), string(R.string.get_here_about, WindowsImage.FOLDER, gb(image.size)),
                    mainButton(R.string.get_here_button, v -> begin(here, true)));
        } else if (part > 0) {
            option(string(R.string.get_download), string(R.string.get_part_about, gb(part), gb(image.size)),
                    mainButton(R.string.get_part_button, v -> askForData()));
        } else {
            option(string(R.string.get_download), string(R.string.get_download_about, gb(image.size)),
                    mainButton(R.string.get_download_button, v -> askForData()));
        }
        option(string(R.string.get_own), string(R.string.get_own_about),
                button(R.string.get_own_link, v -> {
                    activity.getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newRawUri("Windows", Uri.parse(image.url)));
                    toast(R.string.link_copied);
                }), folderButton());
        Button change = button(R.string.get_change, v -> show(Page.LANGUAGE));
        if (kernel.importTar().isFile()) row(col, button(R.string.get_tar, v -> importTar()), change);
        else row(col, change);
    }

    // The three lines of the page at work, and what is behind them.
    private final TextView[] amounts = new TextView[3];
    private final ProgressBar[] bars = new ProgressBar[3];
    private Button pause;
    private boolean downloads;

    private void work() {
        title(R.string.work_title);
        about(string(R.string.work_about));
        VioletLoader loader = new VioletLoader(activity);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(76), dp(76));
        lp.gravity = Gravity.CENTER_HORIZONTAL;
        col.addView(loader, lp);
        int[] names = {R.string.work_download, R.string.work_check, R.string.work_install};
        LinearLayout card = card();
        for (int i = 0; i < 3; i++) {
            LinearLayout line = new LinearLayout(activity);
            line.setPadding(0, dp(4), 0, 0);
            line.addView(text(string(names[i]), 15, INK), new LinearLayout.LayoutParams(0, -2, 1));
            line.addView(amounts[i] = text("", 15, LIGHT));
            bars[i] = new ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal);
            bars[i].setMax(1000);
            bars[i].setProgressTintList(ColorStateList.valueOf(ACCENT));
            bars[i].setProgressBackgroundTintList(ColorStateList.valueOf(0xFFDDD6FE));
            if (i == 0 && !downloads) continue;
            card.addView(line);
            card.addView(bars[i], new LinearLayout.LayoutParams(-1, -2));
        }
        pause = button(R.string.work_pause, v -> cancel());
        Button cancel = button(R.string.cancel, v -> stop());
        if (downloads) row(col, pause, cancel);
        else row(col, cancel);
    }

    private void ready() {
        title(R.string.ready_title);
        about(string(R.string.ready_about));
        LinearLayout card = card();
        for (int s : new int[] {R.string.ready_tap, R.string.ready_scroll, R.string.ready_bar}) {
            TextView t = text(string(s), 15, INK);
            t.setPadding(0, dp(3), 0, dp(3));
            card.addView(t);
        }
        if (kept != null) {
            LinearLayout line = card();
            TextView t = text(string(R.string.ready_kept, WindowsImage.FOLDER, gb(image.size)), 14, LIGHT);
            line.addView(t);
            Button[] delete = {null};
            delete[0] = button(R.string.ready_delete, v -> {
                WindowsImage.delete(activity, kept);
                kept = null;
                t.setText(string(R.string.ready_deleted));
                delete[0].setVisibility(View.GONE);
            });
            row(line, delete[0]);
        }
        row(col, mainButton(R.string.ready_open, v -> done.run()));
    }

    // ---- What the buttons do ----

    private void askForData() {
        ConnectivityManager net = activity.getSystemService(ConnectivityManager.class);
        if (net.getActiveNetwork() == null || !net.isActiveNetworkMetered()) {
            begin(null, true);
            return;
        }
        new AlertDialog.Builder(activity).setTitle(string(R.string.metered_title))
                .setMessage(string(R.string.metered_about, gb(image.size - image.part(activity))))
                .setPositiveButton(R.string.metered_button, (d, w) -> begin(null, true))
                .setNegativeButton(R.string.cancel, null).show();
    }

    private Button folderButton() {
        Button b = button(R.string.get_own_button, v -> pick());
        b.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_folder, 0, 0, 0);
        b.setCompoundDrawablePadding(dp(8));
        return b;
    }

    private void pick() {
        // Image files have no type of their own that every file manager knows.
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
                .putExtra(DocumentsContract.EXTRA_INITIAL_URI, DocumentsContract.buildDocumentUri(
                        "com.android.externalstorage.documents", "primary:" + WindowsImage.FOLDER));
        try {
            activity.startActivityForResult(i, PICK);
        } catch (ActivityNotFoundException e) {
            fail(string(R.string.error_no_chooser), false);
        }
    }

    /** The file the user chose. */
    void picked(Uri file) {
        if (working || page != Page.GET) return;
        long size = WindowsImage.sizeOf(activity, file);
        WindowsImage is = WindowsImage.ofSize(size);
        if (is == null) {
            if (size < 0) {
                fail(string(R.string.error_open), false);
                return;
            }
            // A file PocketNT does not know, an Arabic 26300.10253 CLIENTMULTI ESD included:
            // let the user insist, with the warning shown, instead of refusing it outright.
            // edition() still requires a Professional ARM64 Client edition inside it.
            WindowsImage custom = WindowsImage.custom(size);
            new AlertDialog.Builder(activity).setTitle(string(R.string.custom_file_title))
                    .setMessage(string(R.string.custom_file_about))
                    .setPositiveButton(R.string.install, (d, w) -> {
                        image = custom;
                        begin(file, false);
                    }).setNegativeButton(R.string.cancel, null).show();
            return;
        }
        if (is == image) {
            begin(file, false);
            return;
        }
        new AlertDialog.Builder(activity).setTitle(string(R.string.other_file_title, is))
                .setMessage(string(R.string.other_file_about, image, is))
                .setPositiveButton(R.string.install, (d, w) -> {
                    image = is;
                    begin(file, false);
                }).setNegativeButton(R.string.cancel, null).show();
    }

    private void stop() {
        if (!downloading) {
            cancel();
            return;
        }
        new AlertDialog.Builder(activity).setTitle(string(R.string.discard_title)).setMessage(string(R.string.discard_about))
                .setPositiveButton(R.string.discard_button, (d, w) -> {
                    if (!downloading) return;  // complete by now
                    discard = true;
                    cancel();
                }).setNegativeButton(R.string.back, null).show();
    }

    private void fail(String why, boolean space) {
        problem = why;
        problemIsSpace = space;
        show(Page.GET);
    }

    private long needed() {
        return ROOT + (image.here(activity) != null ? 0 : image.size - Math.min(image.size, image.part(activity)));
    }

    private long free() {
        return new StatFs(activity.getFilesDir().getPath()).getAvailableBytes();
    }

    // ---- The work ----

    private static Setup current;

    /** The user closed the app. */
    static void abandon() {
        if (current != null) current.cancel();
    }

    /** Ends the work; what was downloaded stays. */
    void cancel() {
        cancelled = true;
        Process p = process;
        if (p != null) p.destroy();
    }

    private volatile boolean downloading;

    /** Installs from this file, or from Microsoft's if it is null. `ours` is a file of the app's own. */
    private void begin(Uri file, boolean ours) {
        long need = ROOT + (file != null ? 0 : image.size - Math.min(image.size, image.part(activity)));
        if (need > free()) {
            fail(string(R.string.error_space, gb(need), gb(free())), true);
            return;
        }
        prefs.edit().putString("windows language", image.language).apply();
        activity.askForNotifications();
        kept = null;
        WindowsImage from = image;
        run(file == null, () -> {
            Uri f = file;
            if (f == null) {
                downloading = true;
                f = from.download(activity, (at, of, waiting) -> progress(0, at, of, waiting));
                downloading = false;
                main.post(() -> pause.setVisibility(View.GONE));
            }
            try {
                from.check(activity, f, (at, of, waiting) -> progress(1, at, of, waiting));
            } catch (WindowsImage.Damaged e) {
                if (ours) WindowsImage.delete(activity, f);
                throw e;
            }
            if (file == null) WindowsImage.publish(activity, f);
            install(f, edition(f));
            prefs.edit().putString("windows version", from.version).apply();
            if (ours) kept = f;
        });
    }

    private String edition(Uri file) throws IOException, InterruptedException {
        // Any Windows for ARM64 the user brings, ESD, WIM or ISO, Windows 10 included:
        // Professional first, then any Client edition, then any complete ARM64 edition.
        // Prism x64 translation exists only in Windows 11; Windows 10 runs ARM64 programs only.
        String client = null, any = null;
        for (String line : tool(file, null, "list", "-")) {
            String[] f = line.split("\t", -1);  // index, id, name, language, architecture, build, type
            if (f.length < 7 || !f[4].equals("12") || f[1].equals("Unknown")) continue;
            if (f[1].equals(WindowsImage.EDITION) && f[6].equals("Client")) return f[0];
            if (client == null && f[6].equals("Client")) client = f[0];
            if (any == null) any = f[0];
        }
        if (client != null) return client;
        if (any != null) return any;
        throw new IOException(string(R.string.error_other_file, WindowsImage.VERSION));
    }

    private void install(Uri file, String edition) throws IOException, InterruptedException {
        File tmp = fresh();
        long[] total = {0};
        tool(file, line -> {
            if (line.startsWith("total ")) total[0] = Long.parseLong(line.substring(6));
            else if (line.startsWith("done ") && total[0] > 0) progress(2, Long.parseLong(line.substring(5)), total[0], false);
        }, "install", "-", edition, tmp.getAbsolutePath(), "--edge");
        kernel.replaceRoot(tmp);
    }

    private long shown;

    /** Called by the thread at work, often. */
    private boolean progress(int line, long at, long of, boolean waiting) {
        long now = System.nanoTime();
        if (now - shown > 300e6 || at == of) {
            shown = now;
            int percent = (int) (at * 100 / of);
            String amount = waiting ? string(R.string.work_waiting) : string(R.string.work_amount, gb(at), gb(of));
            main.post(() -> {
                if (page != Page.WORK) return;
                for (int i = 0; i < line; i++) {
                    bars[i].setProgress(1000);
                    amounts[i].setText("✓");
                }
                bars[line].setProgress((int) (at * 1000 / of));
                amounts[line].setText(amount);
            });
            SessionService.progress(activity, percent, new int[] {R.string.work_download, R.string.work_check, R.string.work_install}[line]);
        }
        return !cancelled;
    }

    /** Runs pntsetup with the file as its standard input, and returns the lines it wrote. */
    private List<String> tool(Uri file, Consumer<String> each, String... args) throws IOException, InterruptedException {
        List<String> cmd = new ArrayList<>();
        cmd.add(new File(activity.getApplicationInfo().nativeLibraryDir, "libpntsetup.so").getAbsolutePath());
        cmd.addAll(Arrays.asList(args));
        List<String> lines = new ArrayList<>();
        Process p;
        // The file may be opened by this process only: it hands the descriptor on.
        try (ParcelFileDescriptor f = activity.getContentResolver().openFileDescriptor(file, "r")) {
            if (f == null) throw new IOException(activity.getString(R.string.error_open));
            synchronized (Setup.class) {
                FileDescriptor none = null;
                try {
                    Os.dup2(f.getFileDescriptor(), 0);
                    p = new ProcessBuilder(cmd).redirectInput(ProcessBuilder.Redirect.INHERIT).redirectErrorStream(true).start();
                } finally {
                    none = Os.open("/dev/null", OsConstants.O_RDONLY, 0);
                    Os.dup2(none, 0);
                    Os.close(none);
                }
            }
        } catch (ErrnoException | SecurityException e) {
            throw new IOException(activity.getString(R.string.error_open) + " " + e.getMessage());
        }
        process = p;
        if (cancelled) p.destroy();
        String error = null;
        try (BufferedReader in = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
            for (String line; (line = in.readLine()) != null; ) {
                if (line.startsWith("error ")) error = line.substring(6);
                else if (each != null) each.accept(line);
                else lines.add(line);
            }
        } catch (IOException e) {
            if (!cancelled) throw e;
        }
        int code = p.waitFor();
        process = null;
        if (cancelled) throw new InterruptedException();
        if (error != null) throw new IOException(error);
        if (code != 0) throw new IOException("Unpacking ended with code " + code + ".");
        return lines;
    }

    // ---- A root made on a computer ----

    void importTar() {
        run(false, () -> {
            File tar = kernel.importTar(), tmp = fresh();
            Process p = process = new ProcessBuilder("/system/bin/tar", "-xf", tar.getAbsolutePath(), "-C",
                    tmp.getAbsolutePath()).redirectErrorStream(true).start();
            String out;
            try {
                out = Link.readAll(p.getInputStream());
            } catch (IOException e) {
                out = e.getMessage();
            }
            int code = p.waitFor();
            process = null;
            if (cancelled) throw new InterruptedException();
            if (code != 0) throw new IOException("tar: " + out);
            kernel.replaceRoot(tmp);
            prefs.edit().putString("windows version", "from rootfs.tar").apply();
            if (!tar.delete()) tar.deleteOnExit();
        });
    }

    // ---- Both ----

    private File fresh() throws IOException {
        File tmp = kernel.newRoot();
        Kernel.deleteTree(tmp);
        if (!tmp.mkdirs()) throw new IOException("mkdir " + tmp);
        return tmp;
    }

    private interface Work {
        void run() throws IOException, InterruptedException;
    }

    private void run(boolean download, Work work) {
        if (back != null) activity.session.stop();  // its files are about to go
        working = true;
        current = this;
        cancelled = discard = false;
        downloads = download;
        problem = null;
        WindowsImage from = image;
        activity.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        SessionService.startSetup(activity);
        show(Page.WORK);
        new Thread(() -> {
            // The screen may go off once the user is elsewhere; the processor should not.
            PowerManager.WakeLock awake = activity.getSystemService(PowerManager.class)
                    .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "PocketNT:setup");
            awake.acquire(6 * 3600 * 1000L);
            String why = null;
            boolean space = false, ok = false;
            try {
                work.run();
                ok = true;
            } catch (InterruptedException e) {
                if (discard) from.delete(activity);
            } catch (WindowsImage.Gone e) {
                why = string(R.string.error_gone);
            } catch (WindowsImage.NoConnection e) {
                why = string(R.string.error_connection);
            } catch (WindowsImage.Damaged e) {
                why = string(R.string.error_damaged);
            } catch (IOException | RuntimeException e) {
                Log.i(Kernel.TAG, "setup", e);
                space = free() < 100_000_000;
                why = space ? string(R.string.error_space, gb(ROOT), gb(free())) : string(R.string.error_setup, e.getMessage());
            }
            process = null;
            downloading = false;
            if (!ok) Kernel.deleteTree(kernel.newRoot());
            awake.release();
            boolean finished = ok, isSpace = space;
            String message = why;
            main.post(() -> {
                working = false;
                SessionService.stop(activity);
                if (activity.isDestroyed()) return;
                activity.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                if (finished) show(Page.READY);
                else if (message != null) fail(message, isSpace);
                else show(Page.GET);
                if (!activity.isShown() && (finished || message != null))
                    SessionService.tell(activity, finished ? string(R.string.ready_title) : message);
            });
        }, "pocketnt-setup").start();
    }

    // ---- Small view helpers ----

    private String string(int id, Object... with) {
        return activity.getString(id, with);
    }

    private static String gb(long bytes) {
        return String.format(Locale.getDefault(), "%.1f GB", bytes / 1e9);
    }

    private void toast(int id) {
        Toast.makeText(activity, id, Toast.LENGTH_SHORT).show();
    }

    private void open(String page) {
        Help.open(activity, page);
    }

    private void start(Intent i, String otherwise) {
        try {
            activity.startActivity(i);
        } catch (ActivityNotFoundException e) {
            if (otherwise != null) Toast.makeText(activity, otherwise, Toast.LENGTH_LONG).show();
        }
    }

    private void title(int id) {
        TextView t = text(string(id), 27, INK);
        t.setTypeface(activity.getResources().getFont(R.font.cairo), Typeface.BOLD);
        t.setAccessibilityHeading(true);
        col.addView(t);
    }

    private void about(String s) {
        TextView t = text(s, 15, LIGHT);
        t.setPadding(0, dp(2), 0, dp(8));
        col.addView(t);
    }

    private LinearLayout card() {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(14), dp(18), dp(14));
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] {0xE6FFFFFF, 0xD9F3EFFF});
        bg.setCornerRadius(dp(24));
        bg.setStroke(dp(1), 0xFFB79CFF);
        card.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(4);
        lp.bottomMargin = dp(8);
        col.addView(card, lp);
        return card;
    }

    /** A card with a name and a line about it at the left, and its buttons at the right. */
    private void option(String name, String about, Button... buttons) {
        LinearLayout card = card(), words = new LinearLayout(activity);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        words.setOrientation(LinearLayout.VERTICAL);
        TextView n = text(name, 16, INK);
        n.setTypeface(activity.getResources().getFont(R.font.cairo), Typeface.BOLD);
        words.addView(n);
        words.addView(text(about, 14, LIGHT));
        card.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
        for (Button b : buttons) add(card, b);
    }

    private void row(LinearLayout to, Button... buttons) {
        LinearLayout row = new LinearLayout(activity);
        row.setGravity(Gravity.START);
        for (Button b : buttons) add(row, b);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(4);
        to.addView(row, lp);
    }

    private void add(LinearLayout to, Button b) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.setMarginStart(to.getChildCount() > 0 ? dp(8) : 0);
        to.addView(b, lp);
    }

    private TextView text(String s, int sp, int color) {
        TextView t = new TextView(activity);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setTypeface(activity.getResources().getFont(R.font.cairo));
        return t;
    }

    private Button button(int label, View.OnClickListener l) {
        Button b = new Button(activity);
        b.setText(string(label));
        b.setAllCaps(false);
        b.setTypeface(activity.getResources().getFont(R.font.cairo), Typeface.BOLD);
        b.setMinHeight(dp(48));
        b.setPadding(dp(20), dp(10), dp(20), dp(10));
        b.setTextColor(INK);
        GradientDrawable pill = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[] {0xE6FFFFFF, 0xD9E9DFFF});
        pill.setCornerRadius(dp(28));
        pill.setStroke(dp(1), 0xFFB79CFF);
        b.setBackground(pill);
        b.setOnClickListener(l);
        b.setOnTouchListener((v, e) -> {
            if (e.getAction() == android.view.MotionEvent.ACTION_DOWN)
                v.animate().scaleX(0.93f).scaleY(0.93f).translationY(dp(2)).setDuration(90).start();
            else if (e.getAction() == android.view.MotionEvent.ACTION_UP
                    || e.getAction() == android.view.MotionEvent.ACTION_CANCEL)
                v.animate().scaleX(1f).scaleY(1f).translationY(0f).setDuration(260).setInterpolator(new OvershootInterpolator(2.2f)).start();
            return false;
        });
        return b;
    }

    /** The one most people want. */
    private Button mainButton(int label, View.OnClickListener l) {
        Button b = button(label, l);
        b.setTextColor(Color.WHITE);
        b.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_download, 0, 0, 0);
        b.setCompoundDrawablePadding(dp(8));
        GradientDrawable pill = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[] {0xFF7C3AED, 0xFF2563EB, 0xFFEC4899});
        pill.setCornerRadius(dp(28));
        b.setBackground(pill);
        return b;
    }

    private int dp(int v) {
        return Math.round(v * activity.getResources().getDisplayMetrics().density);
    }
}
