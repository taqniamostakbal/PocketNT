package com.pocketnt.app;

import android.content.Context;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * The full Windows keyboard of our own, Mudif principle: compact violet rows at the
 * bottom, the bubble shows and hides it, modifiers latch for the next key, Arabic and
 * English labels send the same Windows key codes so the Windows layout decides.
 * Never the stock white keyboard.
 */
final class PcKeyboard extends LinearLayout {
    private final PanelView panel;
    private boolean arabic;
    private final java.util.Map<Integer, TextView> modifiers = new java.util.HashMap<>();
    Runnable onClose;
    private boolean collapsed;
    private float scale;
    private boolean moved;
    private static final String SIZE_KEY = "pc_keyboard_scale";

    private static final class Key {
        final String en, ar;
        final int vk;
        final float weight;
        final int latch;
        Key(String en, String ar, int vk, float w) { this.en = en; this.ar = ar; this.vk = vk; weight = w; latch = 0; }
        Key(String en, int latch, float w) { this.en = en; this.ar = en; this.vk = 0; weight = w; this.latch = latch; }
    }

    private static Key k(String en, int vk) { return new Key(en, en, vk, 1f); }
    private static Key k(String en, String ar, int vk) { return new Key(en, ar, vk, 1f); }
    private static Key kw(String en, int vk, float w) { return new Key(en, en, vk, w); }

    PcKeyboard(Context ctx, PanelView panel, boolean arabic) {
        super(ctx);
        this.panel = panel;
        this.arabic = arabic;
        scale = KeyboardSize.load(ctx, SIZE_KEY);
        setOrientation(VERTICAL);
        int pad = sdp(6);
        setPadding(pad, pad, pad, pad);
        setBackground(Ui.glass(ctx, 18));
        setElevation(Ui.dp(ctx, Ui.SHADOW));
        panel.onLatched(this::showLatched);
        build();
    }

    private int sdp(int v) { return Math.max(1, Math.round(Ui.dp(getContext(), v) * scale)); }
    private float ssp(int v) { return Math.max(9f, Math.min(17f, v * scale)); }

    private final KeyboardSize.Host sizeHost = new KeyboardSize.Host() {
        @Override public float scale() { return scale; }
        @Override public float maxScale() {
            View parent = (View) getParent();
            if (parent == null || parent.getHeight() <= 0) return KeyboardSize.MAX;
            // Whole keyboard at scale 1 is about 322dp tall; never cover the screen.
            return parent.getHeight() * 0.94f / Ui.dp(getContext(), 322);
        }
        @Override public void preview(float next) {
            setPivotX(getWidth() / 2f);
            setPivotY(getHeight());
            float f = next / scale;
            setScaleX(f);
            setScaleY(f);
        }
        @Override public void commit(float next) {
            float centerX = getX() + getWidth() / 2f;
            float bottomY = getY() + getHeight();
            scale = KeyboardSize.clamp(next, maxScale());
            KeyboardSize.save(getContext(), SIZE_KEY, scale);
            setScaleX(1f);
            setScaleY(1f);
            int pad = sdp(6);
            setPadding(pad, pad, pad, pad);
            build();
            applyWidth();
            if (moved) post(() -> {
                View parent = (View) getParent();
                if (parent == null) return;
                setX(Math.max(0, Math.min(parent.getWidth() - getWidth(), centerX - getWidth() / 2f)));
                setY(Math.max(0, Math.min(parent.getHeight() - getHeight(), bottomY - getHeight())));
            });
        }
    };

    /** Width follows the saved size, always inside the parent. */
    void applyWidth() {
        post(() -> {
            View parent = (View) getParent();
            if (parent == null || parent.getWidth() <= 0) return;
            int full = parent.getWidth() - Ui.dp(getContext(), 12);
            int desired = Math.min(full, Math.round(Math.min(Ui.dp(getContext(), 760), full) * scale));
            android.view.ViewGroup.LayoutParams p = getLayoutParams();
            if (p != null && p.width != desired) { p.width = desired; setLayoutParams(p); }
        });
    }

    private void build() {
        removeAllViews();
        modifiers.clear();
        addView(header());
        if (collapsed) return;
        Key[][] rows = {
            {k("Esc", 0x1B), k("F1", 0x70), k("F2", 0x71), k("F3", 0x72), k("F4", 0x73), k("F5", 0x74),
             k("F6", 0x75), k("F7", 0x76), k("F8", 0x77), k("F9", 0x78), k("F10", 0x79), k("F11", 0x7A),
             k("F12", 0x7B), k("Del", 0x2E)},
            {k("`", "ذ", 0xC0), k("1", 0x31), k("2", 0x32), k("3", 0x33), k("4", 0x34), k("5", 0x35),
             k("6", 0x36), k("7", 0x37), k("8", 0x38), k("9", 0x39), k("0", 0x30), k("-", 0xBD),
             k("=", 0xBB), kw("⌫", 0x08, 1.6f)},
            {kw("Tab", 0x09, 1.4f), k("Q", "ض", 0x51), k("W", "ص", 0x57), k("E", "ث", 0x45), k("R", "ق", 0x52),
             k("T", "ف", 0x54), k("Y", "غ", 0x59), k("U", "ع", 0x55), k("I", "ه", 0x49), k("O", "خ", 0x4F),
             k("P", "ح", 0x50), k("[", "ج", 0xDB), k("]", "د", 0xDD), kw("\\", 0xDC, 1.2f)},
            {kw("Caps", 0x14, 1.5f), k("A", "ش", 0x41), k("S", "س", 0x53), k("D", "ي", 0x44), k("F", "ب", 0x46),
             k("G", "ل", 0x47), k("H", "ا", 0x48), k("J", "ت", 0x4A), k("K", "ن", 0x4B), k("L", "م", 0x4C),
             k(";", "ك", 0xBA), k("'", "ط", 0xDE), kw("Enter ⏎", 0x0D, 1.9f)},
            {new Key("Shift", PanelView.SHIFT, 1.8f), k("Z", "ئ", 0x5A), k("X", "ء", 0x58), k("C", "ؤ", 0x43),
             k("V", "ر", 0x56), k("B", "لا", 0x42), k("N", "ى", 0x4E), k("M", "ة", 0x4D), k(",", "و", 0xBC),
             k(".", "ز", 0xBE), k("/", "ظ", 0xBF), k("↑", 0x26), kw("PgUp", 0x21, 1.2f)},
            {new Key("Ctrl", PanelView.CTRL, 1.3f), new Key("Win", PanelView.WIN, 1.1f),
             new Key("Alt", PanelView.ALT, 1.1f), kw("Space ␣", 0x20, 4.2f),
             new Key("Alt", PanelView.ALT, 1.1f), k("Menu", 0x5D), new Key("Ctrl", PanelView.CTRL, 1.3f),
             k("←", 0x25), k("↓", 0x28), k("→", 0x27), kw("PgDn", 0x22, 1.2f)},
        };
        for (Key[] row : rows) {
            LinearLayout line = new LinearLayout(getContext());
            line.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            for (Key key : row) line.addView(keyView(key));
            addView(line);
        }
        LinearLayout tools = new LinearLayout(getContext());
        tools.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        tools.addView(tool(arabic ? "EN" : "عربي", () -> { arabic = !arabic; build(); }));
        tools.addView(tool("^C", () -> panel.combo(0x11, 0x43)));
        tools.addView(tool("^V", () -> panel.combo(0x11, 0x56)));
        tools.addView(tool("^X", () -> panel.combo(0x11, 0x58)));
        tools.addView(tool("^Z", () -> panel.combo(0x11, 0x5A)));
        tools.addView(tool("Home", () -> panel.press(0x24)));
        tools.addView(tool("End", () -> panel.press(0x23)));
        tools.addView(tool("Ins", () -> panel.press(0x2D)));
        addView(tools);
        addView(KeyboardSize.gripRow(getContext(), sizeHost),
                new LinearLayout.LayoutParams(-1, Ui.dp(getContext(), 36)));
        showLatched();
    }

    private View header() {
        LinearLayout head = new LinearLayout(getContext());
        head.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(sdp(10), 0, sdp(4), 0);
        TextView title = Ui.text(getContext(), Math.round(ssp(12)), 0xFFFFFFFF, true);
        title.setText(getResources().getConfiguration().screenWidthDp < 600 ? "PC Keyboard  ⠿" : "PC Keyboard  ·  EN / عربي   ⠿");
        title.setMaxLines(1);
        title.setAutoSizeTextTypeUniformWithConfiguration(9, 12, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        title.setGravity(Gravity.CENTER_VERTICAL);
        android.graphics.drawable.GradientDrawable lime = new android.graphics.drawable.GradientDrawable();
        lime.setColor(0xFF1677FF); lime.setCornerRadius(Ui.dp(getContext(), 10));
        head.setBackground(lime);
        head.addView(title, new LinearLayout.LayoutParams(0, sdp(34), 1));
        TextView collapse = Ui.text(getContext(), 18, 0xFFFFFFFF, true);
        collapse.setText(collapsed ? "+" : "−"); collapse.setGravity(Gravity.CENTER);
        collapse.setOnClickListener(v -> { collapsed = !collapsed; build(); });
        head.addView(collapse, new LinearLayout.LayoutParams(sdp(42), sdp(34)));
        TextView close = Ui.text(getContext(), 18, 0xFFFFFFFF, true);
        close.setText("×"); close.setGravity(Gravity.CENTER);
        close.setOnClickListener(v -> { if (onClose != null) onClose.run(); else hideAnimated(); });
        head.addView(close, new LinearLayout.LayoutParams(sdp(42), sdp(34)));
        final float[] down = new float[4];
        title.setOnTouchListener((v, e) -> {
            View parent = (View) getParent();
            if (parent == null) return true;
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) { down[0]=e.getRawX(); down[1]=e.getRawY(); down[2]=getX(); down[3]=getY(); }
            else if (e.getActionMasked() == MotionEvent.ACTION_MOVE) {
                moved = true;
                setX(Math.max(0, Math.min(parent.getWidth()-getWidth(), down[2]+e.getRawX()-down[0])));
                setY(Math.max(0, Math.min(parent.getHeight()-getHeight(), down[3]+e.getRawY()-down[1])));
            }
            return true;
        });
        return head;
    }
    private TextView keyView(Key key) {
        boolean limeKey = key.vk == 0x20 || key.vk == 0x0D;
        TextView t = Ui.text(getContext(), Math.round(ssp(limeKey ? 13 : 12)), limeKey ? 0xFFFFFFFF : Ui.INK, true);
        t.setText(arabic && !limeKey ? key.ar : key.en);
        t.setMaxLines(1);
        t.setAutoSizeTextTypeUniformWithConfiguration(7, Math.round(ssp(limeKey ? 13 : 12)), 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Ui.ripple(limeKey ? limeBg() : keyBg(false)));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, sdp(getResources().getConfiguration().screenWidthDp < 600 ? 40 : 34), key.weight);
        p.setMargins(Ui.dp(getContext(), 2), Ui.dp(getContext(), 2), Ui.dp(getContext(), 2), Ui.dp(getContext(), 2));
        t.setLayoutParams(p);
        if (key.latch != 0) modifiers.put(key.latch, t);
        boolean repeat = key.vk == 0x20 || key.vk == 0x08 || (key.vk >= 0x25 && key.vk <= 0x28);
        Runnable[] again = new Runnable[1];
        again[0] = () -> { panel.press(key.vk); t.postDelayed(again[0], 55); };
        t.setOnTouchListener((v, e) -> {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                v.animate().cancel();
                v.animate().scaleX(0.9f).scaleY(0.88f).setDuration(45).start();
                if (!limeKey && key.latch == 0) { t.setBackground(Ui.ripple(limeBg())); t.setTextColor(0xFFFFFFFF); }
                if (key.latch != 0) panel.latch(key.latch);
                else panel.press(key.vk);
                if (repeat) t.postDelayed(again[0], 380);
                return true;
            }
            if (e.getActionMasked() == MotionEvent.ACTION_UP || e.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                t.removeCallbacks(again[0]);
                if (!limeKey && key.latch == 0) { t.setBackground(Ui.ripple(keyBg(false))); t.setTextColor(Ui.INK); }
                v.animate().scaleX(1f).scaleY(1f).setDuration(240)
                        .setInterpolator(new android.view.animation.OvershootInterpolator(2.4f)).start();
                return true;
            }
            return true;
        });
        return t;
    }

    private android.graphics.drawable.GradientDrawable limeBg() {
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(0xFF1677FF);
        g.setCornerRadius(Ui.dp(getContext(), 10));
        g.setStroke(Ui.dp(getContext(), 1), 0xFF1677FF);
        return g;
    }

    private TextView tool(String label, Runnable tap) {
        TextView t = Ui.text(getContext(), Math.round(ssp(11)), Ui.FAINT, true);
        t.setText(label);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Ui.ripple(keyBg(true)));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, sdp(26), 1f);
        p.setMargins(Ui.dp(getContext(), 1), Ui.dp(getContext(), 2), Ui.dp(getContext(), 1), Ui.dp(getContext(), 1));
        t.setLayoutParams(p);
        t.setOnClickListener(v -> tap.run());
        return t;
    }

    private android.graphics.drawable.GradientDrawable keyBg(boolean tool) {
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                tool ? new int[] {0xFF121E2E, 0xFF1F1F1F} : new int[] {0xFF172334, 0xFF131F30});
        g.setCornerRadius(Ui.dp(getContext(), 10));
        g.setStroke(Ui.dp(getContext(), 1), 0x662A3A4F);
        return g;
    }

    private void showLatched() {
        for (java.util.Map.Entry<Integer, TextView> e : modifiers.entrySet()) {
            boolean on = (panel.latched() & e.getKey()) != 0;
            e.getValue().setBackground(Ui.ripple(on ? Ui.accent(getContext()) : keyBg(false)));
        }
    }

    @Override protected void onConfigurationChanged(android.content.res.Configuration c) {
        super.onConfigurationChanged(c);
        // Turning the phone with the keyboard open: refit width and position.
        build();
        applyWidth();
        post(() -> {
            View parent = (View) getParent();
            if (parent == null) return;
            setX(Math.max(0, Math.min(parent.getWidth() - getWidth(), getX())));
            setY(Math.max(0, Math.min(parent.getHeight() - getHeight(), getY())));
        });
    }

    void showAnimated() {
        setScaleX(1f);
        setScaleY(1f);
        applyWidth();
        setVisibility(View.VISIBLE);
        setTranslationY(Ui.dp(getContext(), 60));
        setAlpha(0f);
        animate().translationY(0f).alpha(1f).setDuration(220)
                .setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f)).start();
    }

    void hideAnimated() {
        animate().translationY(Ui.dp(getContext(), 60)).alpha(0f).setDuration(180)
                .withEndAction(() -> setVisibility(View.GONE)).start();
    }
}
