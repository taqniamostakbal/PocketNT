package com.pocketnt.app;

import android.Manifest;
import android.app.AlertDialog;
import android.app.UiModeManager;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.SpannableString;
import android.text.style.RelativeSizeSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.CheckBox;
import android.widget.EditText;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** The Windows desktop, and before there is one, its setup. */
public final class MainActivity extends PanelActivity {
    private Setup setup;
    private volatile StartView start;  // over everything while the app starts
    private long firstFrame;
    private volatile boolean seen;       // the desktop, since the session was started

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
Ui.bars(this);
        // Dynamic in portrait and landscape alike from this version on.
        android.content.SharedPreferences prefs = getSharedPreferences("app", MODE_PRIVATE);
        if (!prefs.getBoolean("turns_both_ways", false))
            prefs.edit().putBoolean("turns", true).putBoolean("turns_both_ways", true).apply();
        turn();
        boolean fresh = state == null && !session.running();
        session.attach(this);
        pretend(getIntent());
        // `adb shell am start -S -n com.pocketnt.app/.MainActivity --ez import true`
        // (re)imports a pushed rootfs.tar, replacing an installed root.
        boolean reimport = getIntent().getBooleanExtra("import", false) && session.kernel.importTar().isFile();
        session.kernel.tidy();
        if (session.kernel.installed() && !reimport) {
            showDesktop();
        } else {
            session.kernel.killStrays();
            showSetup(reimport, false);
        }
        if (fresh) {
            StartView v = new StartView(this);
            addContentView(v, new ViewGroup.LayoutParams(-1, -1));
            if (setup != null) v.ready();
            else start = v;
        }
        if (setup != null) main.postDelayed(() -> {
            if (!isDestroyed()) Updates.look(this);
        }, 5000);
    }

    /** The desktop can be seen once something is on it; a black one counts after a while. */
    @Override
    public void onFrame(Bitmap frame) {
        super.onFrame(frame);
        if (seen || session.hasShell()) return;
        long now = SystemClock.uptimeMillis();
        if (firstFrame == 0) firstFrame = now;
        boolean seen = now - firstFrame > 3000;
        synchronized (frame) {
            for (int i = 1; i < 8 && !seen; i++)
                seen = (frame.getPixel(frame.getWidth() * i / 8, frame.getHeight() / 2) & 0xFFFFFF) != 0;
        }
        if (seen) seen();
    }

    /** With a shell, the desktop is there when its taskbar is. */
    @Override
    public void onShell() {
        if (!seen) seen();
    }

    private void seen() {
        seen = true;
        session.kernel.hasDesktop();
        main.postDelayed(this::onSeen, 200);  // it draws itself first
    }

    @Override
    protected int taskbarButton() {
        return session == null ? 0 : session.menuButton();
    }

    /** The desktop is there: time for what the user should know. */
    private void onSeen() {
        main.removeCallbacks(tooLong);
        StartView v = start;
        if (v != null) v.ready();
        start = null;
        main.postDelayed(() -> {
            if (isDestroyed() || panel == null) return;
            showHint();
            if (Programs32.look(this)) return;
            SharedPreferences prefs = getSharedPreferences("app", MODE_PRIVATE);
            String told = Gpu.name();
            if (Gpu.fits() || told.equals(prefs.getString("told of gpu", null))) {
                Updates.look(this);
                return;
            }
            prefs.edit().putString("told of gpu", told).apply();
            new AlertDialog.Builder(this).setTitle(R.string.gpu_title).setMessage(R.string.gpu_about)
                    .setPositiveButton(R.string.next, null)
                    .setNeutralButton(R.string.help_report, (d, w) -> Report.show(this)).show();
        }, 2000);
    }

    /** No desktop yet. On a slow phone the first start takes its time, so this only asks. */
    private final Runnable tooLong = this::askToWait;

    private void askToWait() {
        if (isDestroyed() || seen || !session.running()) return;
        if (!isShown()) {  // nothing is drawn while nobody looks
            main.postDelayed(tooLong, PATIENCE);
            return;
        }
        AlertDialog d = new AlertDialog.Builder(this).setTitle(R.string.slow_title).setMessage(R.string.slow_about)
                .setCancelable(false)
                .setPositiveButton(R.string.slow_wait, (x, w) -> main.postDelayed(tooLong, PATIENCE))
                .setNeutralButton(R.string.help_report, null).show();
        d.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> Report.show(this));
    }

    private static final int PATIENCE = 60000;

    @Override
    protected void onResume() {
        super.onResume();
        if (seen) Updates.look(this);
        if (!askedForStorage) return;
        askedForStorage = false;
        if (Older.mayUseFiles(this) && panel != null && session.running() && !session.kernel.hasDriveD())
            new AlertDialog.Builder(this).setMessage(R.string.drive_about)
                    .setPositiveButton(R.string.drive_restart, (d, w) -> restart())
                    .setNegativeButton(R.string.later, null).show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        main.removeCallbacks(tooLong);
        if (setup != null) setup.cancel();
        session.detach(this);
    }

    // ---- Setup ----

    /** `again` replaces the Windows there is, and can still go back to it. */
    private void showSetup(boolean reimport, boolean again) {
        setup = new Setup(this, session.kernel, () -> {
            setup = null;
            showDesktop();
            if (!Older.mayUseFiles(this)) askForStorage();
        }, !again ? null : () -> {
            setup = null;
            showDesktop();
        });
        panel = null;
        bar = null;
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setContentView(setup.view());
        if (reimport) setup.importTar();
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == Setup.PICK && result == RESULT_OK && data != null && data.getData() != null && setup != null)
            setup.picked(data.getData());
    }

    // ---- The desktop ----

    private void showDesktop() {
        showPanel();
        fillBar();
        // Once the view has its size, so the display can match it.
        String first = program(getIntent());
        panel.post(() -> launch(first, () -> receive(getIntent())));
    }

    @Override
    protected void fillBar() {
        barHeader();
        barSection(R.string.bar_sec_input);
        barButton(R.string.bar_keyboard, R.drawable.ic_keyboard, this::togglePcKeyboard);
        barButton(R.string.bar_mouse, R.drawable.ic_menu_mouse, this::toggleMouseMode);
        addDockButton();
        addCaptureButton();
        barSection(R.string.bar_sec_programs);
        barButton(R.string.bar_programs, R.drawable.ic_menu_programs, () -> Programs.show(this, session.kernel.root()));
        barButton(R.string.bar_features, R.drawable.ic_controls, () -> Services.show(this));
        if (Programs32.missing(session.kernel)) barButton(R.string.bar_32, R.drawable.ic_menu_chip, () -> Programs32.show(this));
        barSection(R.string.bar_sec_screen);
        barButton(R.string.bar_display, R.drawable.ic_menu_display, this::showDisplaySettings);
        addAwakeButton();
        barSection(R.string.bar_sec_window);
        barButton(R.string.bar_own_window, R.drawable.ic_menu_window, this::popOut);
        barButton(R.string.bar_shortcut, R.drawable.ic_menu_shortcut, () -> {
            Session.Window w = session.frontWindow();
            if (w == null) Toast.makeText(this, R.string.no_window, Toast.LENGTH_SHORT).show();
            else ProgramActivity.makeShortcut(this, w);
        });
        View storage = barButton(R.string.bar_storage, R.drawable.ic_folder, this::askForStorage);
        storage.setVisibility(Older.mayUseFiles(this) ? View.GONE : View.VISIBLE);
        barSection(R.string.bar_sec_system);
        barButton(R.string.bar_again, R.drawable.ic_menu_again, () -> showSetup(false, true));
        barButton(R.string.bar_log, R.drawable.ic_menu_log, this::showLog);
        if (Language.canChoose()) barButton(R.string.language_app, R.drawable.ic_language, () -> Language.choose(this));
        barButton(R.string.help, R.drawable.ic_menu_help, () -> Help.show(this));
    }

    @Override
    protected void onLook() {
        super.onLook();
        if (setup != null) setup.onLook();
    }

    /** The window in front becomes an Android window. */
    private void popOut() {
        Session.Window w = session.frontWindow();
        if (w == null) Toast.makeText(this, R.string.no_window, Toast.LENGTH_SHORT).show();
        else session.bringUp(this, w.hwnd);
    }

    @Override
    protected Link link() {
        return session.link();
    }

    @Override
    protected void onSize() {
        if (panel == null) return;
        int[] size = isShown() ? desktopSize() : new int[] {0, 0};
        session.showDesktop(size[0], size[1], edge());
    }

    /** Ends Windows and starts it again. */
    void restart() {
        session.stop();
        launch(null);
    }

    /** An entry of a list: what it is, and below in small letters more about it. */
    static CharSequence twoLines(String first, String second) {
        SpannableString s = new SpannableString(first + "\n" + second);
        s.setSpan(new RelativeSizeSpan(0.75f), first.length() + 1, s.length(), 0);
        return s;
    }

    /** Has Windows run, and starts a program if there is one to start. */
    @Override
    void launch(String program) {
        launch(program, null);
    }

    private void launch(String program, Runnable then) {
        Gpu.ask(this, () -> {
            if (isDestroyed() || panel == null || !start(program)) return;
            if (then != null) then.run();
        });
    }

    private boolean start(String program) {
        int[] size = desktopSize();
        try {
            onSize();
            if (!session.running()) {
                seen = false;
                firstFrame = 0;
                main.removeCallbacks(tooLong);
                main.postDelayed(tooLong, PATIENCE);
            } else if (!seen && session.kernel.desktopSeen()) {
                seen();  // by another one of us
            }
            session.start(Math.max(size[0], 640), Math.max(size[1], 400), desktopDpi());
        } catch (IOException e) {
            leaveStart();
            showLost(R.string.not_started, e.getMessage(), Kernel.unfit(this) == null ? () -> launch(null) : null);
            return false;
        }
        panel.attach(session.link(), desktopDpi());
        // What is on the display already does not come again by itself.
        if (session.link().frame() != null) panel.show(session.link().frame());
        if (hasWindowFocus()) session.link().focus();
        if (program != null) session.link().start(program);
        askForNotifications();
        return true;
    }

    private void leaveStart() {
        main.removeCallbacks(tooLong);
        StartView v = start;
        if (v != null) v.ready();
        start = null;
    }

    /** Once: the notification that leads back to Windows, and turns it off. */
    void askForNotifications() {
        SharedPreferences prefs = getSharedPreferences("app", MODE_PRIVATE);
        if (Build.VERSION.SDK_INT < 33 || prefs.getBoolean("asked for notifications", false)
                || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return;
        prefs.edit().putBoolean("asked for notifications", true).apply();
        requestPermissions(new String[] {Manifest.permission.POST_NOTIFICATIONS}, 2);
    }

    void onLost(String why) {
        leaveStart();
        showLost(R.string.lost_title, why, () -> launch(null));
    }

    /** Back hides the bar; without it, it leaves the app with Windows still running. */
    @Override
    public void onBackPressed() {
        if (closeMenuOrKeyboard()) return;
        else if (setup != null && setup.goBack()) return;
        else if (setup != null && setup.working() || session.running()) moveTaskToBack(true);
        else finish();
    }

    // ---- Files from and to other apps ----

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (panel == null) return;  // still setting up
        String program = program(intent);
        launch(program, () -> receive(intent));
    }

    /** A program to start: for development only, as any app could ask for it. */
    private String program(Intent intent) {
        boolean debug = (getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
        String alone = debug ? intent.getStringExtra("own") : null;
        if (alone != null) startActivity(ProgramActivity.starter(this, alone));
        return debug ? intent.getStringExtra("run") : null;
    }

    /** For development only: how it is on another phone, or with another version. */
    private void pretend(Intent intent) {
        if ((getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) == 0) return;
        Gpu.pretend = intent.getStringExtra("gpu");
        Updates.pretendCurrent = intent.getStringExtra("version");
        Updates.pretendLatest = intent.getStringExtra("latest");
        Updates.pretendApk = intent.getStringExtra("apk");
    }

    private void receive(Intent intent) {
        if ((intent.getFlags() & Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0) return;  // done before
        String action = String.valueOf(intent.getAction());
        List<Uri> files = new ArrayList<>();
        switch (action) {
            case Intent.ACTION_VIEW:
                if (intent.getData() != null) files.add(intent.getData());
                break;
            case Intent.ACTION_SEND: {
                Uri one = intent.getParcelableExtra(Intent.EXTRA_STREAM);
                CharSequence text = intent.getCharSequenceExtra(Intent.EXTRA_TEXT);
                if (one != null) files.add(one);
                else if (text != null) {
                    session.link().clipboard(text.toString());
                    Toast.makeText(this, R.string.text_brought, Toast.LENGTH_LONG).show();
                }
                break;
            }
            case Intent.ACTION_SEND_MULTIPLE: {
                List<Uri> some = intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM);
                if (some != null) files.addAll(some);
                break;
            }
            default:
        }
        files.removeIf(java.util.Objects::isNull);
        setIntent(new Intent());
        if (files.isEmpty()) return;
        boolean open = action.equals(Intent.ACTION_VIEW);
        String name = WindowsFiles.nameOf(this, files.get(0));
        if (!open || WindowsFiles.harmless(name)) {
            bring(files, open);
            return;
        }
        // Another app can send a program here without the user's doing.
        new AlertDialog.Builder(this).setTitle(getString(R.string.open_title, name))
                .setMessage(R.string.open_about)
                .setPositiveButton(R.string.open_button, (d, w) -> bring(files, true)).setNegativeButton(R.string.cancel, null).show();
    }

    private void bring(List<Uri> files, boolean open) {
        Link to = session.link();
        boolean driveD = session.kernel.hasDriveD();
        new Thread(() -> {
            try {
                String last = null;
                for (Uri f : files) last = WindowsFiles.bring(this, f, driveD);
                to.start("pntshell.exe\t" + (open ? "run" : "show") + "\t" + last);
            } catch (IOException e) {
                main.post(() -> Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show());
            }
        }, "pocketnt-files").start();
    }

    private boolean askedForStorage;

    private void askForStorage() {
        new AlertDialog.Builder(this).setTitle(R.string.bar_storage)
                .setMessage(R.string.storage_about)
                .setPositiveButton(R.string.storage_allow, (d, w) -> {
                    askedForStorage = true;
                    if (Older.askForFiles(this)) return;
                    try {
                        startActivity(new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                Uri.parse("package:" + getPackageName())));
                    } catch (ActivityNotFoundException e) {
                        startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));
                    }
                })
                .setNegativeButton(R.string.storage_not_now, null).show();
    }

    private static final int[] SCALE_PRESETS = {0, 100, 125, 150, 175, 200, 225, 250, 300};
    private static final int SCALE_STEP = 5;
    private static final String PREF_THEME = "theme";
    private static final String PREF_SHAPE = "display_shape";
    private static final int[][] SHAPES = {{0, 0}, {16, 9}, {16, 10}, {4, 3}};

    /** The shape of the desktop: an index into SHAPES, of which the first is the screen's own. */
    private int shape() {
        int i = getSharedPreferences("app", MODE_PRIVATE).getInt(PREF_SHAPE, 0);
        return i > 0 && i < SHAPES.length ? i : 0;
    }

    /** Only here: a program in a window of Android's own fills that. */
    @Override
    protected int[] desktopSize() {
        if (savedResScale() == 0) {
            if (panel == null || panel.getWidth() <= 0 || panel.getHeight() <= 0) return new int[] {0, 0};
            return new int[] {savedCustomResW(), savedCustomResH()};
        }
        int[] all = super.desktopSize(), shape = SHAPES[shape()];
        if (all[0] <= 0 || all[1] <= 0) return all;
        int[] out = shaped(all[0], all[1], shape[0], shape[1]);
        return new int[] {Math.max(320, out[0]), Math.max(240, out[1])};
    }

    /** Whether the desktop turns with the phone. Otherwise it lies on its side, as wide as a PC's. */
    private boolean turns() {
        return getSharedPreferences("app", MODE_PRIVATE).getBoolean("turns", true);
    }

    private void turn() {
        setRequestedOrientation(turns() ? ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR : ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
    }

    private TextView caption(Context ctx, int label) {
        TextView t = new TextView(ctx);
        t.setText(label);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        t.setAlpha(0.75f);
        return t;
    }

    private void showDisplaySettings() {
        final int[] chosen = {savedDisplayScale()};
        final int autoDpi = autoDpi();
        final int autoPct = Math.round(autoDpi * 100f / 96f);

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        Context dlgCtx = builder.getContext();

        ScrollView scroll = new ScrollView(dlgCtx);
        LinearLayout root = new LinearLayout(dlgCtx);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(20);
        root.setPadding(pad, dp(12), pad, dp(8));
        scroll.addView(root);

        TextView valueLabel = new TextView(dlgCtx);
        valueLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        root.addView(valueLabel);

        SeekBar slider = new SeekBar(dlgCtx);
        slider.setMax((MAX_SCALE_PERCENT - MIN_SCALE_PERCENT) / SCALE_STEP);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = dp(8);
        slp.bottomMargin = dp(12);
        root.addView(slider, slp);

        root.addView(caption(dlgCtx, R.string.display_presets));

        List<TextView> chips = new ArrayList<>();
        int perRow = 3;
        LinearLayout row = null;
        for (int i = 0; i < SCALE_PRESETS.length; i++) {
            if (i % perRow == 0) {
                row = new LinearLayout(dlgCtx);
                row.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rlp.topMargin = dp(6);
                root.addView(row, rlp);
            }
            int preset = SCALE_PRESETS[i];
            TextView chip = new TextView(dlgCtx);
            chip.setText(preset == 0 ? getString(R.string.display_auto) : preset + "%");
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(8), dp(8), dp(8), dp(8));
            chip.setTag(preset);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i % perRow != 0) clp.leftMargin = dp(6);
            row.addView(chip, clp);
            chips.add(chip);
        }

        final int defaultChipColor = valueLabel.getCurrentTextColor();
        final boolean[] updatingSlider = {false};
        final Runnable[] refreshResRef = {null};
        Runnable refresh = () -> {
            int pct = chosen[0];
            if (pct == 0) {
                valueLabel.setText(getString(R.string.display_scale_auto_value, autoPct, autoDpi));
            } else {
                int dpi = Math.max(96, Math.min(480, Math.round(96f * pct / 100f)));
                valueLabel.setText(getString(R.string.display_scale_custom_value, pct, dpi));
            }
            updatingSlider[0] = true;
            int sliderPct = pct == 0 ? Math.max(MIN_SCALE_PERCENT, Math.min(MAX_SCALE_PERCENT, autoPct)) : pct;
            slider.setProgress(Math.round((sliderPct - MIN_SCALE_PERCENT) / (float) SCALE_STEP));
            updatingSlider[0] = false;

            for (TextView chip : chips) {
                boolean active = ((Integer) chip.getTag()) == pct;
                GradientDrawable bg = new GradientDrawable();
                bg.setCornerRadius(dp(8));
                bg.setColor(active ? 0xFF1677FF : 0x26808080);
                chip.setBackground(bg);
                chip.setTextColor(active ? 0xFFFFFFFF : defaultChipColor);
            }
            if (refreshResRef[0] != null) refreshResRef[0].run();
        };

        for (TextView chip : chips) {
            chip.setOnClickListener(v -> {
                chosen[0] = (Integer) v.getTag();
                refresh.run();
            });
        }

        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                if (updatingSlider[0] || !fromUser) return;
                chosen[0] = MIN_SCALE_PERCENT + progress * SCALE_STEP;
                refresh.run();
            }

            @Override
            public void onStartTrackingTouch(SeekBar bar) { }

            @Override
            public void onStopTrackingTouch(SeekBar bar) { }
        });

        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.topMargin = dp(16);
        root.addView(caption(dlgCtx, R.string.display_shape), blp);
        RadioGroup shapes = new RadioGroup(dlgCtx);
        for (int i = 0; i < SHAPES.length; i++) {
            RadioButton b = new RadioButton(dlgCtx);
            b.setId(i + 1);
            b.setText(i == 0 ? getString(R.string.shape_screen) : SHAPES[i][0] + ":" + SHAPES[i][1]);
            shapes.addView(b);
        }
        shapes.check(shape() + 1);
        root.addView(shapes);

        root.addView(caption(dlgCtx, R.string.display_theme), blp);
        // Android keeps the choice, but does not tell it: so it is kept here too.
        int theme = getSharedPreferences("app", MODE_PRIVATE).getInt(PREF_THEME, UiModeManager.MODE_NIGHT_AUTO);
        RadioGroup themes = new RadioGroup(dlgCtx);
        int[] modes = {UiModeManager.MODE_NIGHT_AUTO, UiModeManager.MODE_NIGHT_NO, UiModeManager.MODE_NIGHT_YES};
        int[] modeNames = {R.string.theme_android, R.string.theme_light, R.string.theme_dark};
        for (int i = 0; i < modes.length; i++) {
            RadioButton b = new RadioButton(dlgCtx);
            b.setId(i + 1);
            b.setText(modeNames[i]);
            themes.addView(b);
            if (modes[i] == theme) themes.check(i + 1);
        }
        root.addView(themes);

        TextView resLabel = new TextView(dlgCtx);
        resLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        resLabel.setAlpha(0.75f);
        LinearLayout.LayoutParams rllp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rllp.topMargin = dp(14);
        root.addView(resLabel, rllp);

        final int[] resChosen = {savedResScale()};
        int[] resPresets = {100, 75, 50, 35, 25, 0};
        String[] resNames = {getString(R.string.display_res_native), "75%", "50%", "35%", "25%", getString(R.string.display_res_custom)};
        List<TextView> resChips = new ArrayList<>();

        LinearLayout customResRow = new LinearLayout(dlgCtx);
        customResRow.setOrientation(LinearLayout.HORIZONTAL);
        customResRow.setGravity(Gravity.CENTER_VERTICAL);
        EditText customW = new EditText(dlgCtx);
        customW.setInputType(InputType.TYPE_CLASS_NUMBER);
        customW.setText(String.valueOf(savedCustomResW()));
        customW.setHint("1280");
        customW.setGravity(Gravity.CENTER);
        TextView times = new TextView(dlgCtx);
        times.setText(" \u00D7 ");
        times.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        EditText customH = new EditText(dlgCtx);
        customH.setInputType(InputType.TYPE_CLASS_NUMBER);
        customH.setText(String.valueOf(savedCustomResH()));
        customH.setHint("720");
        customH.setGravity(Gravity.CENTER);
        customResRow.addView(customW, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        customResRow.addView(times);
        customResRow.addView(customH, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Runnable refreshRes = () -> {
            int pw = (panel != null && panel.getWidth() > 0) ? panel.getWidth() : getResources().getDisplayMetrics().widthPixels;
            int ph = (panel != null && panel.getHeight() > 0) ? panel.getHeight() : getResources().getDisplayMetrics().heightPixels;
            int rw, rh;
            if (resChosen[0] == 0) {
                int tw = savedCustomResW(), th = savedCustomResH();
                try { tw = Integer.parseInt(customW.getText().toString().trim()); } catch (Exception ignored) {}
                try { th = Integer.parseInt(customH.getText().toString().trim()); } catch (Exception ignored) {}
                rw = Math.max(320, Math.min(4096, tw));
                rh = Math.max(240, Math.min(4096, th));
            } else {
                float each = chosen[0] == 0 ? Math.max(1f, scale() * 96f / autoDpi) : 1f;
                if (each < 1.2f) each = 1f;
                rw = Math.max(320, Math.round(pw / each * resChosen[0] / 100f));
                rh = Math.max(240, Math.round(ph / each * resChosen[0] / 100f));
                int shIdx = shapes.getCheckedRadioButtonId() - 1;
                if (shIdx > 0 && shIdx < SHAPES.length) {
                    int[] sh = shaped(rw, rh, SHAPES[shIdx][0], SHAPES[shIdx][1]);
                    rw = Math.max(320, sh[0]);
                    rh = Math.max(240, sh[1]);
                }
            }
            resLabel.setText(getString(R.string.display_res_label, rw, rh));
            customResRow.setVisibility(resChosen[0] == 0 ? View.VISIBLE : View.GONE);
            for (int i = 0; i < resPresets.length; i++) {
                boolean active = resChosen[0] == resPresets[i];
                GradientDrawable bg = new GradientDrawable();
                bg.setCornerRadius(dp(8));
                bg.setColor(active ? 0xFF1677FF : 0x26808080);
                resChips.get(i).setBackground(bg);
                resChips.get(i).setTextColor(active ? 0xFFFFFFFF : defaultChipColor);
            }
        };

        LinearLayout resRow = null;
        for (int i = 0; i < resPresets.length; i++) {
            if (i % 3 == 0) {
                resRow = new LinearLayout(dlgCtx);
                resRow.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rrlp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rrlp.topMargin = dp(6);
                root.addView(resRow, rrlp);
            }
            final int rp = resPresets[i];
            TextView rc = new TextView(dlgCtx);
            rc.setText(resNames[i]);
            rc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            rc.setGravity(Gravity.CENTER);
            rc.setPadding(dp(8), dp(8), dp(8), dp(8));
            rc.setOnClickListener(v -> {
                resChosen[0] = rp;
                refreshRes.run();
            });
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i % 3 > 0) clp.leftMargin = dp(6);
            resRow.addView(rc, clp);
            resChips.add(rc);
        }
        LinearLayout.LayoutParams crlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        crlp.topMargin = dp(8);
        root.addView(customResRow, crlp);
        refreshResRef[0] = refreshRes;
        TextWatcher resWatcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence cs, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence cs, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable e) { refreshRes.run(); }
        };
        customW.addTextChangedListener(resWatcher);
        customH.addTextChangedListener(resWatcher);
        shapes.setOnCheckedChangeListener((g, id) -> refreshRes.run());
        refreshRes.run();

        CheckBox smoothBox = new CheckBox(dlgCtx);
        smoothBox.setText(R.string.display_smooth_zoom);
        smoothBox.setChecked(savedSmoothZoom());
        root.addView(smoothBox, blp);

        TextView smoothNote = new TextView(dlgCtx);
        smoothNote.setText(R.string.display_smooth_zoom_about);
        smoothNote.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        smoothNote.setAlpha(0.75f);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nlp.topMargin = dp(4);
        root.addView(smoothNote, nlp);

        CheckBox turnBox = new CheckBox(dlgCtx);
        turnBox.setText(R.string.display_turn);
        turnBox.setChecked(turns());
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = dp(12);
        root.addView(turnBox, tlp);

        CheckBox clearBox = new CheckBox(dlgCtx);
        clearBox.setText(R.string.display_clear);
        clearBox.setChecked(staysClear());
        root.addView(clearBox, tlp);

        TextView gpu = new TextView(dlgCtx);
        gpu.setText(Gpu.unfit() ? getString(R.string.display_no_gpu) : getString(R.string.display_gpu, Gpu.name()));
        gpu.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        root.addView(gpu, blp);

        refresh.run();

        builder
                .setTitle(R.string.bar_display)
                .setView(scroll)
                .setPositiveButton(R.string.display_apply, (d, w) -> {
                    boolean smooth = smoothBox.isChecked();
                    int cw = savedCustomResW(), ch = savedCustomResH();
                    try { cw = Math.max(320, Math.min(4096, Integer.parseInt(customW.getText().toString().trim()))); } catch (Exception ignored) {}
                    try { ch = Math.max(240, Math.min(4096, Integer.parseInt(customH.getText().toString().trim()))); } catch (Exception ignored) {}
                    int mode = modes[themes.getCheckedRadioButtonId() - 1];
                    getSharedPreferences("app", MODE_PRIVATE).edit()
                            .putInt(PREF_DISPLAY_SCALE, chosen[0])
                            .putInt(PREF_RES_SCALE, resChosen[0])
                            .putInt(PREF_RES_W, cw)
                            .putInt(PREF_RES_H, ch)
                            .putBoolean(PREF_SMOOTH_ZOOM, smooth)
                            .putInt(PREF_THEME, mode)
                            .putInt(PREF_SHAPE, shapes.getCheckedRadioButtonId() - 1)
                            .putBoolean("turns", turnBox.isChecked())
                            .putBoolean("stay clear", clearBox.isChecked())
                            .apply();
                    Older.theme(MainActivity.this, mode);
                    if (panel != null) panel.setSmoothWhenZoomed(smooth);
                    turn();
                    if (panel != null) keepClear(panel.getRootWindowInsets());
                    onSize();  // the shape
                    boolean scaleChanged = configuredDpi() != session.dpi() || (chosen[0] > 0) != sessionUsedCustomScale();
                    if (session.running() && scaleChanged) {
                        new AlertDialog.Builder(this)
                                .setMessage(R.string.display_restart_about)
                                .setPositiveButton(R.string.drive_restart, (d2, w2) -> {
                                    session.stop();
                                    launch(null);
                                })
                                .setNegativeButton(R.string.later, null)
                                .show();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
