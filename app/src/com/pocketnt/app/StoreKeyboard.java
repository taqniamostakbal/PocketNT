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

    StoreKeyboard(Context ctx, boolean arabic, Listener listener) {
        super(ctx);
        this.arabic = arabic;
        this.listener = listener;
        setOrientation(VERTICAL);
        setPadding(dp(8), dp(6), dp(8), dp(8));
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[] {0xF2160B33, 0xF22A145E, 0xF2123B7A});
        bg.setCornerRadii(new float[] {dp(20), dp(20), dp(20), dp(20), 0, 0, 0, 0});
        bg.setStroke(dp(1), 0xFF8B5CF6);
        setBackground(bg);
        setElevation(dp(8));
        build();
    }

    private void build() {
        removeAllViews();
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
        bottom.addView(key("␣", 3.4f, () -> listener.type(" ")));
        bottom.addView(key("✕", 1f, listener::clear));
        bottom.addView(key("▾", 1f, listener::hide));
        addView(bottom);
    }

    private TextView key(String label, float weight, Runnable tap) {
        TextView t = new TextView(getContext());
        t.setText(label);
        t.setTextSize(15);
        t.setTextColor(0xFFF7F2FF);
        t.setGravity(Gravity.CENTER);
        t.setTypeface(getResources().getFont(R.font.cairo), Typeface.BOLD);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] {0xFF3A2470, 0xFF241447});
        g.setCornerRadius(dp(10));
        g.setStroke(dp(1), 0x668B5CF6);
        t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x55EC4899), g, g));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(30), weight);
        p.setMargins(dp(2), dp(2), dp(2), dp(2));
        t.setLayoutParams(p);
        t.setOnClickListener(v -> {
            v.animate().scaleX(0.92f).scaleY(0.92f).setDuration(60)
                    .withEndAction(() -> v.animate().scaleX(1f).scaleY(1f).setDuration(140).start()).start();
            tap.run();
        });
        return t;
    }

    void showAnimated() {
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
