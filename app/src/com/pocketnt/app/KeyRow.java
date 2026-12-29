package com.pocketnt.app;

import android.content.Context;
import android.graphics.Color;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** The keys of a PC that a phone's keyboard has not, in a row above it. Ctrl and the like wait for the next key. */
final class KeyRow extends HorizontalScrollView {
    private static final int COPY = -100, PASTE = -101;
    private static final String[] NAMES = {"Esc", "Tab", "Ctrl", "Alt", "Shift", "Win", "^C", "^V", "←", "↑", "↓", "→", "Del", "Home", "End",
        "PgUp", "PgDn", "F1", "F2", "F3", "F4", "F5", "F6", "F7", "F8", "F9", "F10", "F11", "F12"};
    private static final int[] KEYS = {0x1B, 0x09, -PanelView.CTRL, -PanelView.ALT, -PanelView.SHIFT, -PanelView.WIN,
        COPY, PASTE, 0x25, 0x26, 0x28, 0x27, 0x2E, 0x24, 0x23, 0x21, 0x22,
        0x70, 0x71, 0x72, 0x73, 0x74, 0x75, 0x76, 0x77, 0x78, 0x79, 0x7A, 0x7B};

    private final List<TextView> buttons = new ArrayList<>();
    private final PanelView panel;
    private int ink;

    KeyRow(Context ctx, PanelView panel) {
        super(ctx);
        setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(ctx);
        float d = getResources().getDisplayMetrics().density;
        for (int i = 0; i < KEYS.length; i++) {
            int key = KEYS[i];
            TextView t = new TextView(ctx);
            t.setText(NAMES[i]);
            t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            t.setGravity(Gravity.CENTER);
            t.setMinWidth(Math.round(38 * d));
            t.setPadding(Math.round(8 * d), 0, Math.round(8 * d), 0);
            android.graphics.drawable.GradientDrawable pill = new android.graphics.drawable.GradientDrawable(
                    android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,
                    new int[] {0xFF22262E, 0xFF14171C});
            pill.setCornerRadius(14 * d);
            pill.setStroke(Math.round(d), 0xFF343943);
            t.setBackground(pill);
            t.setTextColor(0xFFF7F8F2);
            t.setFocusable(false);
            t.setOnClickListener(v -> {
                if (key == COPY) panel.combo(0x11, 0x43);
                else if (key == PASTE) panel.combo(0x11, 0x56);
                else if (key < 0) panel.latch(-key);
                else panel.press(key);
            });
            buttons.add(t);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, Math.round(26 * d));
            lp.setMargins(Math.round(2 * d), Math.round(3 * d), Math.round(2 * d), Math.round(3 * d));
            row.addView(t, lp);
        }
        addView(row, new LayoutParams(-2, -1));
        this.panel = panel;
        panel.onLatched(this::showLatched);
        color();
        setVisibility(View.GONE);
    }

    /** In the colours of now. */
    void color() {
        android.graphics.drawable.GradientDrawable bar = new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,
                new int[] {0xF20D0F12, 0xF215181D, 0xF2101820});
        setBackground(bar);
        ink = getContext().getColor(R.color.ink);
        for (TextView t : buttons) t.setTextColor(0xFFF7F8F2);
        showLatched();
    }

    private void showLatched() {
        for (int i = 0; i < KEYS.length; i++) {
            if (KEYS[i] >= 0) continue;
            boolean latched = (panel.latched() & -KEYS[i]) != 0;
            buttons.get(i).setBackgroundColor(latched ? 0xFF0067C0 : 0);
            buttons.get(i).setTextColor(0xFFF7F8F2);
        }
    }
}
