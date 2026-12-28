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
    private static final String[] NAMES = {"Esc", "Enter", "Tab", "Ctrl", "Alt", "Shift", "Win", "^C", "^V", "←", "↑", "↓", "→", "Del", "Home", "End",
        "PgUp", "PgDn", "F1", "F2", "F3", "F4", "F5", "F6", "F7", "F8", "F9", "F10", "F11", "F12"};
    private static final int[] KEYS = {0x1B, 0x0D, 0x09, -PanelView.CTRL, -PanelView.ALT, -PanelView.SHIFT, -PanelView.WIN,
        COPY, PASTE, 0x25, 0x26, 0x28, 0x27, 0x2E, 0x24, 0x23, 0x21, 0x22,
        0x70, 0x71, 0x72, 0x73, 0x74, 0x75, 0x76, 0x77, 0x78, 0x79, 0x7A, 0x7B};

    private final List<TextView> buttons = new ArrayList<>();

    KeyRow(Context ctx, PanelView panel) {
        super(ctx);
        setBackgroundColor(0xF2241447);
        setHorizontalScrollBarEnabled(true);
        setScrollBarStyle(SCROLLBARS_INSIDE_OVERLAY);
        setScrollbarFadingEnabled(false);
        LinearLayout row = new LinearLayout(ctx);
        float d = getResources().getDisplayMetrics().density;
        for (int i = 0; i < KEYS.length; i++) {
            int key = KEYS[i];
            TextView t = new TextView(ctx);
            t.setText(NAMES[i]);
            t.setTextColor(Color.WHITE);
            t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            t.setGravity(Gravity.CENTER);
            t.setMinWidth(Math.round(36 * d));
            t.setPadding(Math.round(7 * d), 0, Math.round(7 * d), 0);
            t.setFocusable(false);
            t.setTypeface(ctx.getResources().getFont(R.font.cairo), android.graphics.Typeface.BOLD);
            t.setOnClickListener(v -> {
                if (key == COPY) panel.combo(0x11, 0x43);
                else if (key == PASTE) panel.combo(0x11, 0x56);
                else if (key < 0) panel.latch(-key);
                else panel.press(key);
            });
            buttons.add(t);
            row.addView(t, new LinearLayout.LayoutParams(-2, -1));
        }
        addView(row, new LayoutParams(-2, -1));
        panel.onLatched(() -> {
            for (int i = 0; i < KEYS.length; i++)
                if (KEYS[i] < 0) buttons.get(i).setBackgroundColor((panel.latched() & -KEYS[i]) != 0 ? 0xFF7C3AED : 0);
        });
        setVisibility(View.GONE);
    }
}
