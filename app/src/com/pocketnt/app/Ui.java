package com.pocketnt.app;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.widget.TextView;

/**
 * The one PocketNT design system. Every screen uses these tokens: violet gradient
 * ground, glass cards, pill buttons, Cairo, 8dp spacing, 20dp card radius.
 * No screen invents its own colours or shapes.
 */
final class Ui {
    static final int INK = 0xFFF7F2FF;
    static final int FAINT = 0xFFC9C2E8;
    static final int VIOLET = 0xFF7C3AED;
    static final int BLUE = 0xFF2563EB;
    static final int PINK = 0xFFEC4899;
    static final int SKY = 0xFF38BDF8;
    static final int DEEP = 0xFF160B33;
    static final int CARD = 0xE63A2470;
    static final int LINE = 0xFF8B5CF6;
    static final int RADIUS_CARD = 20;
    static final int RADIUS_PILL = 999;

    private Ui() { }

    static int dp(Context ctx, int v) {
        return Math.round(v * ctx.getResources().getDisplayMetrics().density);
    }

    /** The violet aurora ground of every full screen. */
    static GradientDrawable ground() {
        return new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] {0xFF160B33, 0xFF2A145E, 0xFF123B7A});
    }

    static GradientDrawable glass(Context ctx, int radiusDp) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] {CARD, 0xD9241447, 0xCC173B8F});
        g.setCornerRadius(dp(ctx, radiusDp));
        g.setStroke(dp(ctx, 1), LINE);
        return g;
    }

    static GradientDrawable accent(Context ctx) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[] {VIOLET, BLUE, PINK});
        g.setCornerRadius(dp(ctx, RADIUS_PILL));
        return g;
    }

    static RippleDrawable ripple(GradientDrawable g) {
        return new RippleDrawable(ColorStateList.valueOf(0x55FFFFFF), g, g);
    }

    static TextView text(Context ctx, int sp, int color, boolean bold) {
        TextView t = new TextView(ctx);
        t.setTypeface(ctx.getResources().getFont(R.font.cairo), bold ? Typeface.BOLD : Typeface.NORMAL);
        t.setTextSize(sp);
        t.setTextColor(color);
        return t;
    }

    static void bars(android.app.Activity a) {
        a.getWindow().setStatusBarColor(DEEP);
        a.getWindow().setNavigationBarColor(DEEP);
        Older.colourBars(a.getWindow(), true);
    }
}
