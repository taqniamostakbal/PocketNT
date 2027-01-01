package com.pocketnt.app;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * The store search keyboard of our own: compact violet PC style like Mudif, Arabic and
 * English, never the stock white keyboard covering half the screen.
 */
final class StoreKeyboard extends LinearLayout {
    interface Listener {
        void type(String text);
        void backspace();
        void clear();
        void hide();
    }

    private static final String[][] EN = {
        {"1", "2", "3", "4", "5", "6", "7", "8", "9", "0"},
        {"q", "w", "e", "r", "t", "y", "u", "i", "o", "p"},
        {"a", "s", "d", "f", "g", "h", "j", "k", "l", "-"},
        {"z", "x", "c", "v", "b", "n", "m", ".", "_", "+"}};
    private static final String[][] AR = {
        {"1", "2", "3", "4", "5", "6", "7", "8", "9", "0"},
        {"ض", "ص", "ث", "ق", "ف", "غ", "ع", "ه", "خ", "ح"},
        {"ش", "س", "ي", "ب", "ل", "ا", "ت", "ن", "م", "ك"},
        {"ئ", "ء", "ؤ", "ر", "لا", "ى", "ة", "و", "ز", "ظ"}};

    private final Listener listener;
    private boolean arabic;
    private float scale;
    private boolean moved;
    private static final String SIZE_KEY = "store_keyboard_scale";

    StoreKeyboard(Context ctx, boolean arabic, Listener listener) {
        super(ctx);
        this.arabic = arabic;
        this.listener = listener;
        scale = KeyboardSize.load(ctx, SIZE_KEY);
        setOrientation(VERTICAL);
        setPadding(sdp(8), sdp(6), sdp(8), sdp(8));
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[] {0xF20D1522, 0xF2131F30, 0xF21F1F1F});
        bg.setCornerRadii(new float[] {dp(20), dp(20), dp(20), dp(20), 0, 0, 0, 0});
        bg.setStroke(dp(1), 0xFF2A3A4F);
        setBackground(bg);
        setElevation(dp(Ui.SHADOW));
        build();
    }

    private int sdp(int v) { return Math.max(1, Math.round(dp(v) * scale)); }
    private float ssp(int v) { return Math.max(9f, Math.min(19f, v * scale)); }

    private final KeyboardSize.Host sizeHost = new KeyboardSize.Host() {
        @Override public float scale() { return scale; }
        @Override public float maxScale() {
            View parent = (View) getParent();
            if (parent == null || parent.getHeight() <= 0) return KeyboardSize.MAX;
            // Whole keyboard at scale 1 is about 272dp tall with the grip row.
            return parent.getHeight() * 0.94f / dp(272);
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
            setPadding(sdp(8), sdp(6), sdp(8), sdp(8));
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
            int full = parent.getWidth() - dp(12);
            int desired = Math.min(full, Math.round(Math.min(dp(680), full) * scale));
            android.view.ViewGroup.LayoutParams p = getLayoutParams();
            if (p != null && p.width != desired) { p.width = desired; setLayoutParams(p); }
        });
    }

    private void build() {
        removeAllViews();
        TextView handle = new TextView(getContext());
        handle.setText("⠿  PC Keyboard"); handle.setTextColor(0xFFFFFFFF); handle.setTextSize(ssp(12));
        handle.setTypeface(getResources().getFont(R.font.cairo), Typeface.BOLD); handle.setGravity(Gravity.CENTER);
        GradientDrawable lime = new GradientDrawable(); lime.setColor(0xFF1677FF); lime.setCornerRadius(dp(10)); handle.setBackground(lime);
        final float[] down = new float[4];
        handle.setOnTouchListener((v, e) -> {
            View parent = (View) getParent(); if (parent == null) return true;
            if (e.getActionMasked() == android.view.MotionEvent.ACTION_DOWN) { down[0]=e.getRawX(); down[1]=e.getRawY(); down[2]=getX(); down[3]=getY(); }
            else if (e.getActionMasked() == android.view.MotionEvent.ACTION_MOVE) {
                moved = true;
                setX(Math.max(0, Math.min(parent.getWidth()-getWidth(), down[2]+e.getRawX()-down[0])));
                setY(Math.max(0, Math.min(parent.getHeight()-getHeight(), down[3]+e.getRawY()-down[1])));
            }
            return true;
        });
        addView(handle, new LinearLayout.LayoutParams(-1, sdp(30)));
        String[][] rows = arabic ? AR : EN;
        int r = 0;
        for (String[] row : rows) {
            LinearLayout line = new LinearLayout(getContext());
            line.setLayoutDirection(r++ == 0 || !arabic ? View.LAYOUT_DIRECTION_LTR : View.LAYOUT_DIRECTION_RTL);
            line.setGravity(Gravity.CENTER);
            for (String k : row) line.addView(key(k, 1f, () -> listener.type(k)));
            addView(line);
        }
        LinearLayout bottom = new LinearLayout(getContext());
        bottom.setGravity(Gravity.CENTER);
        bottom.addView(key(arabic ? "EN" : "عربي", 1.4f, () -> { arabic = !arabic; build(); }));
        bottom.addView(key("⌫", 1.2f, listener::backspace));
        bottom.addView(limeKey("Space ␣", 3.4f, () -> listener.type(" ")));
        bottom.addView(limeKey("Enter ⏎", 1.8f, listener::hide));
        bottom.addView(key(arabic ? "مسح" : "Clear", 1.2f, listener::clear));
        bottom.addView(key("✕", 1f, listener::hide));
        addView(bottom);
        addView(KeyboardSize.gripRow(getContext(), sizeHost),
                new LinearLayout.LayoutParams(-1, dp(36)));
    }

    private TextView key(String label, float weight, Runnable tap) {
        TextView t = new TextView(getContext());
        t.setText(label);
        t.setTextSize(ssp(15));
        t.setTextColor(0xFFFFFFFF);
        t.setGravity(Gravity.CENTER);
        t.setTypeface(getResources().getFont(R.font.cairo), Typeface.BOLD);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] {0xFF172334, 0xFF131F30});
        g.setCornerRadius(dp(12));
        g.setStroke(dp(1), 0x662A3A4F);
        t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x441677FF), g, g));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, sdp(getResources().getConfiguration().screenWidthDp < 600 ? 38 : 30), weight);
        p.setMargins(dp(2), dp(2), dp(2), dp(2));
        t.setLayoutParams(p);
        pressable(t, tap, label.equals("⌫"));
        return t;
    }

    private TextView limeKey(String label, float weight, Runnable tap) {
        TextView t = new TextView(getContext());
        t.setText(label);
        t.setTextSize(ssp(14));
        t.setTextColor(0xFFFFFFFF);
        t.setGravity(Gravity.CENTER);
        t.setTypeface(getResources().getFont(R.font.cairo), Typeface.BOLD);
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xFF1677FF);
        g.setCornerRadius(dp(12));
        g.setStroke(dp(1), 0xFF1677FF);
        t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x55FFFFFF), g, g));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, sdp(getResources().getConfiguration().screenWidthDp < 600 ? 42 : 36), weight);
        p.setMargins(dp(2), dp(2), dp(2), dp(2));
        t.setLayoutParams(p);
        pressable(t, tap, label.startsWith("Space"));
        return t;
    }

    /** Real press: fires on finger down, springs back on release, repeats while held. */
    private void pressable(TextView t, Runnable tap, boolean repeat) {
        Runnable[] again = new Runnable[1];
        again[0] = () -> { tap.run(); t.postDelayed(again[0], 55); };
        t.setOnTouchListener((v, e) -> {
            if (e.getActionMasked() == android.view.MotionEvent.ACTION_DOWN) {
                v.animate().cancel();
                v.animate().scaleX(0.9f).scaleY(0.88f).setDuration(45).start();
                tap.run();
                if (repeat) t.postDelayed(again[0], 380);
                return true;
            }
            if (e.getActionMasked() == android.view.MotionEvent.ACTION_UP
                    || e.getActionMasked() == android.view.MotionEvent.ACTION_CANCEL) {
                t.removeCallbacks(again[0]);
                v.animate().scaleX(1f).scaleY(1f).setDuration(240)
                        .setInterpolator(new android.view.animation.OvershootInterpolator(2.4f)).start();
                return true;
            }
            return true;
        });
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
        setTranslationY(dp(40));
        setAlpha(0f);
        animate().translationY(0f).alpha(1f).setDuration(220)
                .setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f)).start();
    }

    void hideAnimated() {
        animate().translationY(dp(40)).alpha(0f).setDuration(180)
                .withEndAction(() -> setVisibility(View.GONE)).start();
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
