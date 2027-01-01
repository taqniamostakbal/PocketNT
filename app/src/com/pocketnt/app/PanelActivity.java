package com.pocketnt.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.hardware.input.InputManager;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.LocaleList;
import android.os.Looper;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.window.OnBackInvokedDispatcher;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;

/** What the desktop and the windows of single programs have in common: the panel, its bar and the keys. */
abstract class PanelActivity extends Activity implements Link.Listener {
    protected Session session;
    protected PanelView panel;
    protected LinearLayout bar;
    private LinearLayout barShell;
    private LinearLayout barHead;
    private ScrollView barScroll;
    private View barFadeTop, barFadeBottom, barThumb, barTrack;
    private TextView barChevron;
    private android.animation.ObjectAnimator barChevronAnim;
    private MouseDock mouseDock;
    private boolean keyboardShown;
    protected final Handler main = new Handler(Looper.getMainLooper());
    private boolean shown;
    private static boolean keepsCrashes;
    private LocaleList language;
    private String theme;
    private TextView handle;
    private PcKeyboard pcKeyboard;
    private boolean pcShown;
    private KeyboardBubble keyboardBubble;

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(Older.themed(base));
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        session = Session.get(this);
        language = getResources().getConfiguration().getLocales();
        theme = theme(getResources().getConfiguration());
        session.setTheme(theme);
        if (!keepsCrashes) Report.keepCrashes(getApplicationContext());
        keepsCrashes = true;
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        if (Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::onBackPressed);
        }
    }

    /**
     * Another language does not make a new activity, as it would by itself: without the old one Windows would be turned
     * off, or its program started once more.
     */
    @Override
    public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        resizeBarShell();  // portrait and landscape alike, the menu always fits
        if (!theme(c).equals(theme)) {
            theme = theme(c);
            session.setTheme(theme);
            onLook();
        }
        if (c.getLocales().equals(language)) return;
        language = c.getLocales();
        onLook();
        Language.changed(this, session);
    }

    /** Android's theme, or the one chosen for this app, by the name that the shell knows it by (shell/ui.cpp). */
    private static String theme(Configuration c) {
        return (c.uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES ? "dark" : "light";
    }

    /** What stays on the screen is to be in another language, or to have other colours. */
    protected void onLook() {
        if (panel == null) return;
        handle.setContentDescription(getString(R.string.bar_handle));
        colorBar();
        
        mouseDock.color();
        if (barShell != null) barShell.setVisibility(View.GONE);
        bar.setVisibility(View.GONE);
        if (barHead != null) barHead.removeAllViews();
        bar.removeAllViews();
        fillBar();
        if (barScroll != null) barScroll.post(() -> { barScroll.scrollTo(0, 0); updateBarScroll(); });
    }

    private void colorBar() {
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[] {0xF71A2A42, 0xF70C1626});
        bg.setStroke(dp(1), 0xFF3D6496);
        bg.setCornerRadius(dp(20));
        if (barShell != null) barShell.setBackground(bg); else bar.setBackground(bg);
        GradientDrawable grip = new GradientDrawable();
        grip.setColor(getColor(R.color.grip));
        grip.setStroke(dp(1), getColor(R.color.grip_line));
        float r = dp(8);
        grip.setCornerRadii(new float[] {0, 0, r, r, r, r, 0, 0});
        handle.setTextColor(getColor(R.color.ink));
        handle.setBackground(new InsetDrawable(grip, -dp(1), 0, dp(12), 0));
        handle.setPadding(0, 0, dp(12), dp(4));  // after the background, which brings its own
    }

    /** What the bar has, in the language of now. */
    protected abstract void fillBar();

    boolean isShown() {
        return shown;
    }

    @Override
    protected void onStart() {
        super.onStart();
        getSystemService(InputManager.class).registerInputDeviceListener(devices, null);
        matchCapture();
        shown = true;
        if (panel != null) {
            panel.setSmoothWhenZoomed(savedSmoothZoom());
            panel.post(this::onSize);
        }
    }

    @Override
    protected void onStop() {
        getSystemService(InputManager.class).unregisterInputDeviceListener(devices);
        super.onStop();
        shown = false;
        onSize();
    }

    /** The panel has another size, or is seen again or no more. */
    protected abstract void onSize();

    /** Where this activity's input goes, null while there is nothing. */
    protected abstract Link link();

    /** The clipboard may only be read while the window has the focus. */
    @Override
    public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);
        if (focused) session.nowAt(this);  // also during the setup: the focus does not come again when the desktop takes its place
        if (panel == null) return;
        if (!focused) {
            panel.releaseKeys();
            return;
        }
        session.sendClipboard();
        if (link() != null) link().focus();
        matchCapture();
    }

    // ---- A mouse or trackpad for Windows alone ----

    private View captureButton;

    private boolean wantsCapture() {
        return getSharedPreferences("app", MODE_PRIVATE).getBoolean("capture", false);
    }

    /** Android gives the pointer to one window that has the focus, and takes it back with the focus. */
    private void matchCapture() {
        if (panel == null) return;
        boolean on = wantsCapture() && hasWindowFocus() && bar.getVisibility() != View.VISIBLE && hasMouse();
        if (on && !panel.hasPointerCapture()) {
            // From 17 on Android makes a mouse out of a trackpad, unless asked for its fingers.
            if (Build.VERSION.SDK_INT >= 37) {
                try { View.class.getMethod("requestPointerCapture", int.class).invoke(panel, View.class.getField("POINTER_CAPTURE_MODE_ABSOLUTE").getInt(null)); }
                catch (Exception e) { panel.requestPointerCapture(); }
            }
            else panel.requestPointerCapture();
        } else if (!on && panel.hasPointerCapture()) panel.releasePointerCapture();
        if (captureButton == null) return;
        captureButton.setVisibility(hasMouse() ? View.VISIBLE : View.GONE);
        barState(captureButton, wantsCapture());
    }

    // One that is connected while the desktop is there counts, too.
    private final InputManager.InputDeviceListener devices = new InputManager.InputDeviceListener() {
        @Override
        public void onInputDeviceAdded(int id) {
            matchCapture();
        }

        @Override
        public void onInputDeviceRemoved(int id) {
            matchCapture();
        }

        @Override
        public void onInputDeviceChanged(int id) {
            matchCapture();
        }
    };

    private static boolean hasMouse() {
        for (int id : InputDevice.getDeviceIds()) {
            InputDevice d = InputDevice.getDevice(id);
            if (d != null && !d.isVirtual() && (d.supportsSource(InputDevice.SOURCE_MOUSE) || d.supportsSource(InputDevice.SOURCE_TOUCHPAD))) return true;
        }
        return false;
    }

    protected void addCaptureButton() {
        captureButton = barButton(R.string.bar_capture, R.drawable.ic_menu_capture, () -> {
            boolean on = !wantsCapture();
            getSharedPreferences("app", MODE_PRIVATE).edit().putBoolean("capture", on).apply();
            matchCapture();
            Toast.makeText(this, on ? R.string.capture_on : R.string.capture_off, Toast.LENGTH_LONG).show();
        });
        matchCapture();
    }

    /** What is typed on a keyboard is for Windows, also when a button had the focus or nothing had. */
    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        if (panel != null && panel.isShown() && !panel.hasFocus() && bar.getVisibility() != View.VISIBLE && PanelView.fromKeyboard(e))
            panel.requestFocus();
        return super.dispatchKeyEvent(e);
    }

    /** Win, Alt+Tab and the like come to Windows, where Android can leave them to an app (from 17 on). */
    private void captureKeys() {
        if (Build.VERSION.SDK_INT < 37) return;
        WindowManager.LayoutParams at = getWindow().getAttributes();
        try { at.getClass().getMethod("setKeyboardCaptureEnabled", boolean.class).invoke(at, true); }
        catch (Exception ignored) { }
        getWindow().setAttributes(at);
    }

    protected static final String PREF_DISPLAY_SCALE = "display_scale_percent";
    protected static final String PREF_SMOOTH_ZOOM = "display_smooth_zoom";
    protected static final String PREF_RES_SCALE = "display_res_percent";
    protected static final String PREF_RES_W = "display_res_w";
    protected static final String PREF_RES_H = "display_res_h";
    protected static final int MIN_SCALE_PERCENT = 100;
    protected static final int MAX_SCALE_PERCENT = 350;
    private static volatile boolean sessionCustomScale;

    protected boolean sessionUsedCustomScale() {
        return sessionCustomScale;
    }

    /** Saved display scale percent (0 = Auto, or 100..350). */
    protected int savedDisplayScale() {
        int pct = getSharedPreferences("app", MODE_PRIVATE).getInt(PREF_DISPLAY_SCALE, 0);
        if (pct <= 0) return 0;
        return Math.max(MIN_SCALE_PERCENT, Math.min(MAX_SCALE_PERCENT, pct));
    }

    /** Whether zoomed/scaled frames use bilinear filtering (1:1 frames always stay crisp). */
    protected boolean savedSmoothZoom() {
        return getSharedPreferences("app", MODE_PRIVATE).getBoolean(PREF_SMOOTH_ZOOM, true);
    }

    /** Saved render resolution percent (100 = Native, 75, 50, 35, 25, or 0 = Custom WxH). */
    protected int savedResScale() {
        int r = getSharedPreferences("app", MODE_PRIVATE).getInt(PREF_RES_SCALE, 100);
        if (r == 0 || r == 25 || r == 35 || r == 50 || r == 75 || r == 100) return r;
        return 100;
    }

    protected int savedCustomResW() {
        return Math.max(320, Math.min(4096, getSharedPreferences("app", MODE_PRIVATE).getInt(PREF_RES_W, 1280)));
    }

    protected int savedCustomResH() {
        return Math.max(240, Math.min(4096, getSharedPreferences("app", MODE_PRIVATE).getInt(PREF_RES_H, 720)));
    }

    /** How large Windows shows things: on a phone's screen about twice as large as on a monitor, so that they can be touched. */
    protected float scale() {
        if ((getResources().getConfiguration().uiMode & Configuration.UI_MODE_TYPE_MASK) == Configuration.UI_MODE_TYPE_DESK) return 1;
        return Math.max(1, getResources().getDisplayMetrics().density / 1.4f);
    }

    /** Automatic DPI for this screen when no custom display scale is chosen. */
    protected int autoDpi() {
        if (Gpu.unfit()) return 96;  // the CPU draws everything: fewer pixels matter more than sharp ones
        return Math.min(480, 24 * (int) (4 * scale() + 0.25f));
    }

    /** The DPI that will be used for the next (or new) Windows session. */
    protected int configuredDpi() {
        int pct = savedDisplayScale();
        if (pct > 0) return Math.max(96, Math.min(480, Math.round(96f * pct / 100f)));
        int baseDpi = autoDpi();
        int res = savedResScale();
        if (res == 0) {
            int pw = (panel != null && panel.getWidth() > 0) ? panel.getWidth() : getResources().getDisplayMetrics().widthPixels;
            int ph = (panel != null && panel.getHeight() > 0) ? panel.getHeight() : getResources().getDisplayMetrics().heightPixels;
            float ratio = Math.min(1f, Math.min(savedCustomResW() / (float) Math.max(1, pw), savedCustomResH() / (float) Math.max(1, ph)));
            return Math.max(96, Math.min(480, Math.round(baseDpi * ratio)));
        }
        if (res < 100) return Math.max(96, Math.min(480, Math.round(baseDpi * res / 100f)));
        return baseDpi;
    }

    /** The DPI for Windows, in the steps it has itself, so that a pixel of its is one of the screen: text is sharp then. */
    protected int desktopDpi() {
        int running = session.dpi();
        if (running > 0) return running;
        Gpu.decide(this);
        sessionCustomScale = savedDisplayScale() > 0;
        return configuredDpi();
    }

    /** Windows' pixels for the panel. */
    protected int[] desktopSize() {
        if (panel == null) return new int[] {0, 0};
        int w = panel.getWidth(), h = panel.getHeight();
        if (w <= 0 || h <= 0) return new int[] {0, 0};
        int resPct = savedResScale();
        if (resPct == 0) resPct = 100;  // Custom WxH applies to the main desktop, not popped-out windows
        boolean custom = session.running() ? sessionCustomScale : savedDisplayScale() > 0;
        if (custom) {
            int rw = Math.round(w * resPct / 100f), rh = Math.round(h * resPct / 100f);
            return new int[] {Math.max(320, rw), Math.max(240, rh)};
        }
        float each = Math.max(1, scale() * 96 / autoDpi());
        if (each < 1.2f) each = 1;  // things are a little larger or smaller, but sharp
        int rw = Math.round(w / each * resPct / 100f), rh = Math.round(h / each * resPct / 100f);
        return new int[] {Math.max(320, rw), Math.max(240, rh)};
    }

    /** The largest size of a shape such as 16:9 within another one, turned like that. A shape of 0:0 is any. */
    static int[] shaped(int w, int h, int across, int down) {
        if (across <= 0 || down <= 0 || w <= 0 || h <= 0) return new int[] {w, h};
        if (h > w) {  // upright
            int turned = across;
            across = down;
            down = turned;
        }
        if ((long) w * down > (long) h * across) w = Math.round(h * (float) across / down);
        else h = Math.round(w * (float) down / across);
        return new int[] {w, h};
    }

    /**
     * How far from the sides things have to stay, in Windows' pixels, so that the round corners of the screen do not
     * cut the clock, Start or a window's buttons. 0 on a screen, or in a part of it, that has none.
     */
    protected int edge() {
        WindowInsets in = panel.getRootWindowInsets();
        int[] size = desktopSize();
        if (in == null || size[0] <= 0) return 0;
        double scale = Math.min(panel.getWidth() / (double) size[0], panel.getHeight() / (double) size[1]), r = Older.corner(in) / scale;
        // The lowest line of the clock is 8 pixels above the edge, and the taskbar leaves 12 beside it anyway, at 96 DPI.
        // Black bars around the desktop keep it from the corners, too.
        double beside = Math.max(0, panel.getWidth() / scale - size[0]) / 2, below = Math.max(0, panel.getHeight() / scale - size[1]) / 2;
        double unit = desktopDpi() / 96.0, up = Math.max(0, r - below - 8 * unit);
        return (int) Math.max(0, Math.ceil(r - Math.sqrt(r * r - up * up) - beside - 12 * unit));
    }

    // ---- The camera and Android's gesture bar ----

    private Insets clear = Insets.NONE;  // what the panel leaves free, if the user wants so
    private int beside;                  // and what it leaves free at the left and the right for another reason

    protected boolean staysClear() {
        return getSharedPreferences("app", MODE_PRIVATE).getBoolean("stay clear", false);
    }

    protected void keepClear(WindowInsets in) {
        clear = in == null || !staysClear() ? Insets.NONE : Insets.max(Older.camera(in), Insets.of(0, 0, 0, Older.navigation(in)));
        placePanel(beside);
    }

    /** Puts the panel where it is to be. False if it was there already. */
    protected boolean placePanel(int beside) {
        this.beside = beside;
        FrameLayout.LayoutParams at = (FrameLayout.LayoutParams) panel.getLayoutParams();
        int left = clear.left + beside, right = clear.right + beside;
        if (Math.abs(at.leftMargin - left) <= 4 && Math.abs(at.rightMargin - right) <= 4 && at.topMargin == clear.top && at.bottomMargin == clear.bottom) return false;
        at.setMargins(left, clear.top, right, clear.bottom);  // keyboard overlays, Windows never shrinks
        // Later: this can be within a layout, as when the phone is turned, which would forget it.
        panel.post(() -> {
            panel.setLayoutParams(at);
            panel.post(this::onSize);
        });
        return true;
    }

    // ---- The panel ----

    /** Menu size follows the current screen in both orientations. */
    private void resizeBarShell() {
        if (barShell == null) return;
        int screenH = getResources().getDisplayMetrics().heightPixels;
        int menuH = Math.max(dp(240), Math.min(Math.round(screenH * 0.86f), dp(540)));
        int menuW = Math.min(dp(238), getResources().getDisplayMetrics().widthPixels - dp(24));
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) barShell.getLayoutParams();
        if (lp == null) return;
        lp.width = menuW;
        lp.height = menuH;
        lp.gravity = Gravity.LEFT | Gravity.CENTER_VERTICAL;
        lp.leftMargin = dp(10);
        barShell.setLayoutParams(lp);
        if (barScroll != null) barScroll.post(this::updateBarScroll);
    }

    protected void showPanel() {
        captureKeys();
        FrameLayout frame = new FrameLayout(this);
        frame.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);  // the bar is at the left edge in every language
        frame.setBackgroundColor(Color.BLACK);
        panel = new PanelView(this);
        panel.setSmoothWhenZoomed(savedSmoothZoom());
        frame.addView(panel, new FrameLayout.LayoutParams(-1, -1));
        panel.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (r - l != or - ol || b - t != ob - ot) onSize();
        });

        // Compact floating menu: fixed head, only the rows scroll, with a
        // visible thumb, edge fades and a bouncing chevron while more is below.
        barShell = new LinearLayout(this);
        barShell.setOrientation(LinearLayout.VERTICAL);
        barShell.setPadding(dp(8), dp(8), dp(8), dp(8));
        barShell.setVisibility(View.GONE);
        barShell.setElevation(dp(14));
        barShell.setClipToOutline(true);
        barHead = new LinearLayout(this);
        barHead.setOrientation(LinearLayout.VERTICAL);
        barShell.addView(barHead, new LinearLayout.LayoutParams(-1, -2));
        View barRule = new View(this);
        barRule.setBackgroundColor(0xFF2A4468);
        LinearLayout.LayoutParams ruleAt = new LinearLayout.LayoutParams(-1, dp(1));
        ruleAt.setMargins(dp(4), dp(2), dp(4), dp(2));
        barShell.addView(barRule, ruleAt);
        FrameLayout scrollHost = new FrameLayout(this);
        barScroll = new ScrollView(this);
        barScroll.setVerticalScrollBarEnabled(false);
        barScroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        barScroll.setFillViewport(true);
        bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.VERTICAL);
        bar.setPadding(dp(2), dp(2), dp(12), dp(16));  // right room keeps cards clear of the scroll thumb
        bar.setVisibility(View.GONE);
        barScroll.addView(bar, new FrameLayout.LayoutParams(-1, -2));
        scrollHost.addView(barScroll, new FrameLayout.LayoutParams(-1, -1));
        barFadeTop = new View(this);
        barFadeTop.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[] {0xE6122036, 0x00122036}));
        barFadeTop.setAlpha(0f);
        scrollHost.addView(barFadeTop, new FrameLayout.LayoutParams(-1, dp(26), Gravity.TOP));
        barFadeBottom = new View(this);
        barFadeBottom.setBackground(new GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP,
                new int[] {0xE60C1626, 0x000C1626}));
        scrollHost.addView(barFadeBottom, new FrameLayout.LayoutParams(-1, dp(30), Gravity.BOTTOM));
        barTrack = new View(this);
        GradientDrawable trackBg = new GradientDrawable();
        trackBg.setColor(0xFF1D2C44); trackBg.setCornerRadius(dp(999));
        barTrack.setBackground(trackBg);
        FrameLayout.LayoutParams trackAt = new FrameLayout.LayoutParams(dp(4), -1, Gravity.RIGHT);
        trackAt.setMargins(0, dp(6), dp(1), dp(6));
        scrollHost.addView(barTrack, trackAt);
        barThumb = new View(this);
        GradientDrawable thumbBg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[] {0xFF4DA3FF, 0xFF1677FF});
        thumbBg.setCornerRadius(dp(999));
        barThumb.setBackground(thumbBg);
        FrameLayout.LayoutParams thumbAt = new FrameLayout.LayoutParams(dp(4), dp(36), Gravity.RIGHT | Gravity.TOP);
        thumbAt.setMargins(0, dp(6), dp(1), 0);
        scrollHost.addView(barThumb, thumbAt);
        // Dragging the track jumps through the menu like a real scrollbar.
        View.OnTouchListener scrub = (v, e) -> {
            if (barScroll == null || bar.getHeight() <= barScroll.getHeight()) return false;
            float f = Math.max(0f, Math.min(1f, e.getY() / Math.max(1, v.getHeight())));
            barScroll.scrollTo(0, Math.round(f * (bar.getHeight() - barScroll.getHeight())));
            return true;
        };
        barTrack.setOnTouchListener(scrub);
        barScroll.getViewTreeObserver().addOnScrollChangedListener(this::updateBarScroll);
        barChevron = text("\u2304", 15, 0xFFFFFFFF);
        barChevron.setGravity(Gravity.CENTER);
        GradientDrawable chevBg = new GradientDrawable();
        chevBg.setColor(0xE61677FF); chevBg.setCornerRadius(dp(999));
        chevBg.setStroke(dp(1), 0xFF4DA3FF);
        barChevron.setBackground(chevBg);
        barChevron.setElevation(dp(6));
        barChevron.setOnClickListener(v -> barScroll.smoothScrollBy(0, Math.max(dp(120), barScroll.getHeight() * 3 / 4)));
        FrameLayout.LayoutParams chevAt = new FrameLayout.LayoutParams(dp(30), dp(22), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        chevAt.bottomMargin = dp(4);
        scrollHost.addView(barChevron, chevAt);
        barShell.addView(scrollHost, new LinearLayout.LayoutParams(-1, 0, 1));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(238), dp(300), Gravity.LEFT | Gravity.CENTER_VERTICAL);
        lp.leftMargin = dp(10);
        frame.addView(barShell, lp);
        resizeBarShell();
        ScrollView all = barScroll;
        // The bar would cover a part of the desktop: a handle at the edge shows and hides it, by a tap or drawn out.
        handle = text("\u203A", 16, getColor(R.color.ink));
        handle.setGravity(Gravity.CENTER);
        colorBar();
        handle.setContentDescription(getString(R.string.bar_handle));
        handle.setOnClickListener(v -> showBar(bar.getVisibility() != View.VISIBLE));
        handle.setOnTouchListener(new View.OnTouchListener() {
            private float from;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                    from = e.getRawX();
                    handle.setAlpha(1);
                }
                if (e.getActionMasked() == MotionEvent.ACTION_CANCEL) quietHandle();
                if (e.getActionMasked() != MotionEvent.ACTION_UP) return true;
                float way = e.getRawX() - from;
                if (Math.abs(way) < dp(12)) v.performClick();
                else showBar(way > 0);
                return true;
            }
        });
        frame.addView(handle, new FrameLayout.LayoutParams(dp(26), dp(56), Gravity.LEFT | Gravity.CENTER_VERTICAL));
        // Drawing it out is not Android's gesture to go back.
        handle.addOnLayoutChangeListener((v, l, t, right, b, ol, ot, oldRight, ob) ->
                v.setSystemGestureExclusionRects(java.util.Collections.singletonList(new android.graphics.Rect(0, 0, right - l, b - t))));
        quietHandle();
        panel.onTouched(() -> {
            if (bar.getVisibility() == View.VISIBLE) barLeft = SystemClock.uptimeMillis();
            showBar(false);
        });

        keyboardBubble = new KeyboardBubble(this, this::togglePcKeyboard, () -> showBar(true));
        FrameLayout.LayoutParams bubbleAt = new FrameLayout.LayoutParams(
                dp(KeyboardBubble.CLOSED_W), dp(KeyboardBubble.CLOSED_H), Gravity.LEFT | Gravity.TOP);
        bubbleAt.topMargin = dp(120);
        frame.addView(keyboardBubble, bubbleAt);
        boolean arabic = "ar".equals(getResources().getConfiguration().getLocales().get(0).getLanguage());
        pcKeyboard = new PcKeyboard(this, panel, arabic);
        pcKeyboard.onClose = this::hidePcKeyboard;
        pcKeyboard.setVisibility(View.GONE);
        FrameLayout.LayoutParams keyboardAt = new FrameLayout.LayoutParams(Math.min(dp(760), getResources().getDisplayMetrics().widthPixels - dp(48)), -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        keyboardAt.setMargins(dp(34), dp(6), dp(6), dp(6));
        frame.addView(pcKeyboard, keyboardAt);

        MouseDock dock = new MouseDock(this, panel);
        mouseDock = dock;
        frame.addView(dock, new FrameLayout.LayoutParams(-2, -2, Gravity.START | Gravity.TOP));
        frame.addOnLayoutChangeListener((v, l, t, right, b, ol, ot, oldRight, ob) -> {
            if (right - l != oldRight - ol || b - t != ob - ot) dock.post(dock::place);
        });
        dock.setVisibility(View.GONE);

        panel.onKeyboard(height -> {
            keyboardShown = height > 0;
            if (keyboardBubble != null) keyboardBubble.setKeyboardOn(keyboardShown || pcShown);
            refreshMouseDock();
            return 0;
        });
        panel.onMouseMode(this::refreshMouseDock);
        refreshMouseDock();

        frame.setOnApplyWindowInsetsListener((v, in) -> {
            // The camera can cover the bar even when Windows uses the whole screen. The handle stays at the edge, above the camera.
            all.setTranslationX(Older.camera(in).left);
            v.post(() -> {  // once the size is known
                handle.setTranslationY(besideCamera(in, v.getHeight()));
            });
            keepClear(in);
            return v.onApplyWindowInsets(in);
        });
        Older.wholeScreen(getWindow());
        setContentView(frame);
        Older.hideBars(getWindow());
        panel.requestFocus();
        matchAwake();
    }

    /** How far the handle goes from the middle of the left edge, so that the camera is not on it. */
    private float besideCamera(WindowInsets in, int height) {
        android.view.DisplayCutout cut = in.getDisplayCutout();
        if (cut == null || height == 0) return 0;
        android.graphics.Rect hole = cut.getBoundingRectLeft();
        int half = dp(28), gap = dp(8), middle = height / 2;
        if (hole.isEmpty() || hole.bottom + gap < middle - half || hole.top - gap > middle + half) return 0;
        int above = hole.top - gap - half;
        return (above >= half ? above : hole.bottom + gap + half) - middle;
    }

    /** On the desktop the taskbar's button opens the bar, and the handle is there only while that cannot be reached. */
    void matchHandle() {
        // The side bubble is the one edge tab now; its menu button opens the bar.
        if (handle != null) handle.setVisibility(View.GONE);
    }

    /** See Session.menuButton. */
    protected int taskbarButton() {
        return 0;
    }

    /** Hardly to be seen, once the user knows it: the taskbar has a button for the bar too. */
    private void quietHandle() {
        handle.setAlpha(getSharedPreferences("app", MODE_PRIVATE).getBoolean("knows the bar", false) ? .4f : 1);
    }

    private long barLeft;  // when a touch beside the bar hid it
    private View hint;

    protected void showBar(boolean on) {
        if (keyboardBubble != null) {  // menu and keyboard never fight for the screen
            if (on) {
                panel.hideKeyboard();
                hidePcKeyboard();
                keyboardBubble.animate().cancel();
                keyboardBubble.animate().alpha(0f).translationX(-dp(44)).setDuration(180)
                        .withEndAction(() -> keyboardBubble.setVisibility(View.GONE)).start();
            } else if (keyboardBubble.getVisibility() != View.VISIBLE
                    || keyboardBubble.getAlpha() < 1f || keyboardBubble.getTranslationX() != 0f) {
                keyboardBubble.animate().cancel();
                keyboardBubble.setVisibility(View.VISIBLE);
                keyboardBubble.setAlpha(0f); keyboardBubble.setTranslationX(-dp(44));
                keyboardBubble.animate().alpha(1f).translationX(0f).setDuration(220)
                        .setInterpolator(new android.view.animation.OvershootInterpolator(1.4f)).start();
            }
        }
        if (barShell != null) barShell.setVisibility(on ? View.VISIBLE : View.GONE);
        bar.setVisibility(on ? View.VISIBLE : View.GONE);
        if (barChevronAnim != null) { barChevronAnim.cancel(); barChevronAnim = null; }
        if (on) {  // spring-in with staggered rows, always from the top
            if (barScroll != null) barScroll.scrollTo(0, 0);
            View shell = barShell != null ? barShell : bar;
            shell.setAlpha(0f); shell.setTranslationX(-dp(30)); shell.setScaleX(0.97f); shell.setScaleY(0.97f);
            shell.animate().alpha(1f).translationX(0f).scaleX(1f).scaleY(1f).setDuration(230)
                    .setInterpolator(new android.view.animation.OvershootInterpolator(0.9f)).start();
            for (int i = 0; i < bar.getChildCount(); i++) {
                View child = bar.getChildAt(i);
                child.setAlpha(0f); child.setTranslationX(-dp(14));
                child.animate().alpha(1f).translationX(0f).setStartDelay(Math.min(180L, 16L * i)).setDuration(200).start();
            }
            if (barScroll != null) barScroll.post(this::updateBarScroll);
            if (barChevron != null) {
                barChevronAnim = android.animation.ObjectAnimator.ofFloat(barChevron, "translationY", 0f, (float) dp(4));
                barChevronAnim.setDuration(550);
                barChevronAnim.setRepeatMode(android.animation.ValueAnimator.REVERSE);
                barChevronAnim.setRepeatCount(android.animation.ValueAnimator.INFINITE);
                barChevronAnim.start();
            }
        }
        matchCapture();
        if (on) handle.setAlpha(1);
        else quietHandle();
        matchHandle();
        if (!on) return;
        if (hint != null) ((ViewGroup) hint.getParent()).removeView(hint);
        hint = null;
        getSharedPreferences("app", MODE_PRIVATE).edit().putBoolean("knows the bar", true).apply();
    }

    /** The bubble: our full Windows keyboard comes and goes, content shrinks, never covered. */
    void togglePcKeyboard() {
        if (pcKeyboard == null) return;
        if (pcShown) hidePcKeyboard();
        else {
            panel.hideKeyboard();
            pcShown = true;
            pcKeyboard.showAnimated();
            if (keyboardBubble != null) {
                keyboardBubble.setKeyboardOn(true);
                keyboardBubble.setOpen(true);
            }
            reserveKeyboardSpace();
        }
    }

    void hidePcKeyboard() {
        if (!pcShown) return;
        pcShown = false;
        if (pcKeyboard != null) pcKeyboard.hideAnimated();
        if (keyboardBubble != null) {
            keyboardBubble.setKeyboardOn(false);
            keyboardBubble.setOpen(false);
        }
        reserveKeyboardSpace();
    }

    private void reserveKeyboardSpace() {
        if (panel == null) return;
        FrameLayout.LayoutParams at = (FrameLayout.LayoutParams) panel.getLayoutParams();
        at.bottomMargin = clear.bottom;  // overlay only: no black band, no shrink
        panel.setLayoutParams(at);
        panel.post(this::onSize);
    }

    /** Return closes the menu first, then the keyboard, like Mudif. True if it closed something. */
    protected boolean closeMenuOrKeyboard() {
        if (bar != null && bar.getVisibility() == View.VISIBLE) { showBar(false); return true; }
        if (pcShown) { hidePcKeyboard(); return true; }
        if (panel != null && panel.keyboardShown()) { panel.hideKeyboard(); return true; }
        return false;
    }

    /** The taskbar's button for the bar was tapped. That touch has hidden it if it was there. */
    void menuAsked() {
        if (panel != null && SystemClock.uptimeMillis() - barLeft > 1000) showBar(true);
    }

    /** Starts a program of Windows, with its arguments after tabs. */
    void launch(String program) {
        Link l = session.link();
        if (l != null) l.start(program);
    }

    /** A 32-bit program was started, and Windows' part for them is not there: what that means, and what may help. */
    void wrongProcessor(String program) {
        if (isFinishing()) return;
        if (Programs32.working()) {  // it says how far that is
            Programs32.show(this);
            return;
        }
        int sep = Math.max(program.lastIndexOf('\\'), program.lastIndexOf('/'));
        String shown = sep >= 0 ? program.substring(sep + 1) : program;
        boolean hasPath = program.length() > 3 && program.charAt(1) == ':' && (program.charAt(2) == '\\' || program.charAt(2) == '/');
        AlertDialog.Builder d = new AlertDialog.Builder(this).setTitle(R.string.x86_title).setMessage(getString(R.string.x86_about, shown))
                .setNegativeButton(R.string.close, null);
        if (hasPath) d.setPositiveButton(R.string.x86_unpack, (dlg, which) -> Programs.unpack(this, session.kernel.root(), program));
        if (Programs32.missing(session.kernel)) d.setNeutralButton(R.string.add32_add, (dlg, which) -> Programs32.show(this));
        d.show();
    }

    /** A program could not start without this file, and would otherwise end without a word. */
    void missingFile(String program, String file) {
        if (isFinishing()) return;
        new AlertDialog.Builder(this).setTitle(R.string.missing_title).setMessage(getString(R.string.missing_about, program, file))
                .setNegativeButton(R.string.close, null).show();
    }

    /** Says where the bar is, until the user has opened it once. */
    protected void showHint() {
        if (panel == null || hint != null || getSharedPreferences("app", MODE_PRIVATE).getBoolean("knows the bar", false)) return;
        TextView t = text(getString(R.string.bar_hint), 14, Color.WHITE);
        t.setPadding(dp(14), dp(10), dp(14), dp(10));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xF01565C0);
        bg.setCornerRadius(dp(10));
        t.setBackground(bg);
        t.setOnClickListener(v -> showBar(true));
        FrameLayout.LayoutParams at;
        if (taskbarButton() > 0) {  // above the button
            at = new FrameLayout.LayoutParams(-2, -2, Gravity.LEFT | Gravity.BOTTOM);
            at.leftMargin = Math.max(dp(8), panel.getWidth() * taskbarButton() / 1000 - dp(24));
            at.bottomMargin = dp(60);
        } else {
            at = new FrameLayout.LayoutParams(-2, -2, Gravity.LEFT | Gravity.CENTER_VERTICAL);
            at.leftMargin = dp(28);
            t.setTranslationY(handle.getTranslationY());
        }
        ((ViewGroup) panel.getParent()).addView(t, at);
        hint = t;
        main.postDelayed(() -> t.setVisibility(View.GONE), 15000);
    }

    // ---- The screen stays on ----

    /** Only while this is in front, so the phone's own setting stays as it is. */
    void matchAwake() {
        if (panel == null) return;  // the setup looks after it itself
        if (session.awake()) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (awakeButton != null) barState(awakeButton, session.wantsAwake());
    }

    private View awakeButton;

    protected void addAwakeButton() {
        awakeButton = barButton(R.string.bar_awake, R.drawable.ic_menu_awake, () -> {
            session.wantAwake(!session.wantsAwake());
            Toast.makeText(this, session.wantsAwake() ? R.string.awake_on : R.string.awake_off, Toast.LENGTH_LONG).show();
        });
        matchAwake();
    }

    /** The bar's mouse button: touches become a trackpad with a pointer, or the desktop is touched directly. */
    protected void toggleMouseMode() {
        if (panel == null) return;
        panel.toggleMouse();
        refreshMouseDock();
    }

    private void refreshMouseDock() {
        if (mouseDock == null || panel == null) return;
        mouseDock.setVisibility(panel.mouseMode() && wantsDock() && !keyboardShown ? View.VISIBLE : View.GONE);
        if (dockButton == null) return;
        dockButton.setVisibility(panel.mouseMode() ? View.VISIBLE : View.GONE);
        barState(dockButton, wantsDock());
    }

    private View dockButton;

    private boolean wantsDock() {
        return getSharedPreferences("app", MODE_PRIVATE).getBoolean("dock shown", true);
    }

    /** Shows or hides the buttons of the virtual mouse, whose gestures do without them. It is there while that mouse is on. */
    protected void addDockButton() {
        dockButton = barButton(R.string.mouse_dock, R.drawable.ic_menu_dock, () -> {
            boolean on = !wantsDock();
            getSharedPreferences("app", MODE_PRIVATE).edit().putBoolean("dock shown", on).apply();
            refreshMouseDock();
            if (!on) Toast.makeText(this, R.string.mouse_dock_off, Toast.LENGTH_LONG).show();
        });
        refreshMouseDock();
    }

    // ---- What the session tells us (on the link's thread) ----

    @Override
    public void onFrame(Bitmap frame) {
        PanelView p = panel;
        if (p != null) p.show(frame);
    }

    @Override
    public void onCaret(Rect caret, Rect window) {
        main.post(() -> {
            if (panel != null) panel.setCaret(caret, window);
        });
    }

    @Override
    public void onTouchKind(boolean drags, int x, int y) {
        main.post(() -> {
            if (panel != null) panel.setTouchKind(drags, x, y);
        });
    }

    @Override
    public void onPointerShape(int shape) {
        main.post(() -> {
            if (panel != null) panel.setPointerShape(shape);
        });
    }

    @Override
    public void onCursor(int x, int y, int buttons) {
        main.post(() -> {
            if (panel != null) panel.setCursor(x, y, buttons);
        });
    }

    @Override
    public void onCursorClip(Rect clip) {
        main.post(() -> {
            if (panel != null) panel.setCursorClip(clip);
        });
    }

    void askForMicrophone() {
        if (!isDestroyed() && checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[] {Manifest.permission.RECORD_AUDIO}, 1);
    }

    // ---- Small view helpers ----

    protected void showLog() {
        StringBuilder sb = new StringBuilder();
        File log = session.kernel.log();
        try (FileInputStream in = new FileInputStream(log)) {
            long skip = Math.max(0, log.length() - 16384);
            in.skip(skip);
            sb.append(Link.readAll(in));
        } catch (IOException e) {
            sb.append(e.getMessage());
        }
        TextView t = text(sb.toString(), 11, getColor(R.color.log_ink));
        t.setTypeface(android.graphics.Typeface.MONOSPACE);
        t.setTextIsSelectable(true);
        ScrollView s = new ScrollView(this);
        s.setBackgroundColor(getColor(R.color.back));
        s.addView(t);
        new AlertDialog.Builder(this).setTitle(R.string.log_title).setView(s)
                .setNeutralButton(R.string.help_report, (d, w) -> Report.show(this))
                .setPositiveButton(R.string.close, null).show();
    }

    /** Windows did not start, or ended. `again` is null where there is nothing to try. */
    protected void showLost(int title, String why, Runnable again) {
        if (isDestroyed() || isFinishing()) return;
        AlertDialog.Builder b = new AlertDialog.Builder(this).setTitle(title).setMessage(why).setCancelable(false)
                .setNegativeButton(R.string.close, (d, w) -> finishAndRemoveTask());
        if (again != null) b.setPositiveButton(R.string.lost_again, (d, w) -> again.run());
        AlertDialog d = b.setNeutralButton(R.string.help_report, null).show();
        // The report opens above it, and leads back to it.
        d.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> Report.show(this));
    }

    protected TextView text(String s, int sp, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        return t;
    }

    /** The menu head: logo, name, what this panel is, and a close button. */
    protected void barHeader() {
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setLayoutDirection(getResources().getConfiguration().getLayoutDirection());
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(4), dp(1), dp(4), dp(7));
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.ic_launcher_foreground);
        head.addView(logo, new LinearLayout.LayoutParams(dp(30), dp(30)));
        LinearLayout words = new LinearLayout(this);
        words.setOrientation(LinearLayout.VERTICAL);
        TextView name = text("PocketNT", 15, 0xFF4DA3FF);
        name.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD));
        TextView sub = text(getString(R.string.bar_subtitle), 10, 0xFF9DB4D0);
        sub.setMaxLines(2);
        sub.setAutoSizeTextTypeUniformWithConfiguration(8, 10, 1, TypedValue.COMPLEX_UNIT_SP);
        words.addView(name);
        words.addView(sub);
        LinearLayout.LayoutParams wp = new LinearLayout.LayoutParams(0, -2, 1);
        wp.setMarginStart(dp(8)); wp.setMarginEnd(dp(5));
        head.addView(words, wp);
        ImageView close = new ImageView(this);
        close.setImageResource(R.drawable.ic_menu_close);
        close.setColorFilter(0xFF9DB4D0);
        close.setPadding(dp(7), dp(7), dp(7), dp(7));
        GradientDrawable chip = new GradientDrawable();
        chip.setColor(0xFF1D2C44); chip.setCornerRadius(dp(999));
        chip.setStroke(dp(1), 0xFF33507A);
        close.setBackground(new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(0x441677FF), chip, chip));
        close.setContentDescription(getString(R.string.close));
        close.setOnClickListener(v -> showBar(false));
        head.addView(close, new LinearLayout.LayoutParams(dp(30), dp(30)));
        (barHead != null ? barHead : bar).addView(head, new LinearLayout.LayoutParams(-1, -2));
    }

    /** A small group title inside the menu. */
    protected void barSection(int label) {
        TextView t = text(getString(label), 10, 0xFF7E97B8);
        t.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD));
        t.setLetterSpacing(0.08f);
        t.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        t.setMaxLines(2);
        t.setPadding(dp(8), dp(10), dp(8), dp(4));
        bar.addView(t, new LinearLayout.LayoutParams(-1, -2));
    }

    /** Shows a toggle row as on (blue check pill) or off (dim empty pill). */
    protected void barState(View row, boolean on) {
        if (row == null || !(row.getTag() instanceof TextView)) return;
        TextView pill = (TextView) row.getTag();
        pill.setText(on ? "\u2713" : "\u25cb");
        pill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        pill.setIncludeFontPadding(false);
        pill.setTextColor(on ? 0xFFFFFFFF : 0xFF63799A);
        GradientDrawable g = new GradientDrawable();
        g.setColor(on ? 0xFF1677FF : 0xFF1D2C44);
        g.setCornerRadius(dp(999));
        if (!on) g.setStroke(dp(1), 0xFF33507A);
        pill.setBackground(g);
    }

    /** One small futuristic menu card: its own accent and icon at the start side,
     *  the full label beside it with room to wrap, and the state mark in its own
     *  fixed place at the end side so it can never cover the text. RTL mirrors
     *  the whole row, so Arabic reads from the right like it should. */
    protected View barButton(int label, int icon, Runnable r) {
        boolean rtl = getResources().getConfiguration().getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
        int accent = Ui.accentFor(icon);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setLayoutDirection(rtl ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(8), dp(6), dp(8), dp(6));
        row.setMinimumHeight(dp(46));
        row.setContentDescription(getString(label));
        row.setBackground(new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(0x441677FF),
                Ui.futureCard(this, 15, accent), Ui.futureCard(this, 15, accent)));
        ImageView pic = new ImageView(this);
        pic.setImageResource(icon);
        pic.setColorFilter(0xFFFFFFFF);
        pic.setPadding(dp(5), dp(5), dp(5), dp(5));
        GradientDrawable tile = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] {accent, 0xFF0A2A52});
        tile.setCornerRadius(dp(10));
        tile.setStroke(dp(1), accent);
        pic.setBackground(tile);
        row.addView(pic, new LinearLayout.LayoutParams(dp(32), dp(32)));
        TextView t = text(getString(label), 12, 0xFFFFFFFF);
        t.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
        t.setMaxLines(2);
        t.setLineSpacing(0, 1.08f);
        t.setAutoSizeTextTypeUniformWithConfiguration(10, 12, 1, TypedValue.COMPLEX_UNIT_SP);
        t.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        t.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, -2, 1);
        tp.setMarginStart(dp(9));
        tp.setMarginEnd(dp(8));
        row.addView(t, tp);
        TextView pill = text(rtl ? "\u2039" : "\u203a", 15, 0xFF9DB4D0);
        pill.setGravity(Gravity.CENTER);
        pill.setIncludeFontPadding(false);
        row.addView(pill, new LinearLayout.LayoutParams(dp(24), dp(24)));
        row.setTag(pill);
        row.setOnClickListener(v -> {
            Ui.press(row);
            showBar(false);
            r.run();
        });
        row.setFocusable(false);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, -2);
        bp.setMargins(0, dp(3), 0, dp(3));
        bar.addView(row, bp);
        return row;
    }

    /** Thumb, fades and chevron always tell the truth about the scroll. */
    protected void updateBarScroll() {
        if (barScroll == null || bar == null || barThumb == null) return;
        int view = barScroll.getHeight(), content = bar.getHeight();
        boolean scrolls = content > view + dp(4) && view > 0;
        barThumb.setVisibility(scrolls ? View.VISIBLE : View.GONE);
        if (barTrack != null) barTrack.setVisibility(scrolls ? View.VISIBLE : View.GONE);
        if (!scrolls) {
            if (barFadeTop != null) barFadeTop.setAlpha(0f);
            if (barFadeBottom != null) barFadeBottom.setAlpha(0f);
            if (barChevron != null) barChevron.setVisibility(View.GONE);
            return;
        }
        int y = barScroll.getScrollY(), max = content - view;
        int track = view - dp(12);
        int thumbH = Math.max(dp(30), Math.round(track * (float) view / content));
        FrameLayout.LayoutParams at = (FrameLayout.LayoutParams) barThumb.getLayoutParams();
        if (at.height != thumbH) { at.height = thumbH; barThumb.setLayoutParams(at); }
        barThumb.setTranslationY(Math.round((track - thumbH) * (float) y / Math.max(1, max)));
        float topF = Math.min(1f, y / (float) dp(36));
        float botF = Math.min(1f, (max - y) / (float) dp(36));
        if (barFadeTop != null) barFadeTop.setAlpha(topF);
        if (barFadeBottom != null) barFadeBottom.setAlpha(botF);
        if (barChevron != null) barChevron.setVisibility(max - y > dp(24) ? View.VISIBLE : View.GONE);
    }

    protected int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
