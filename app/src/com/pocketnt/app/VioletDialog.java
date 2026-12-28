package com.pocketnt.app;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.Window;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Every phone dialog is a violet glass card of our own, never the plain Android card. */
final class VioletDialog {
    private VioletDialog() { }

    static void show(Context ctx, String title, String message,
                     String positive, Runnable onPositive, String negative) {
        Dialog d = new Dialog(ctx);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        int dp = Math.round(ctx.getResources().getDisplayMetrics().density);
        card.setPadding(22 * dp, 20 * dp, 22 * dp, 18 * dp);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] {0xFF2A145E, 0xFF1B0F45, 0xFF123B7A});
        bg.setCornerRadius(28 * dp);
        bg.setStroke(dp, 0xFF8B5CF6);
        card.setBackground(bg);
        card.setElevation(10 * dp);

        TextView t = new TextView(ctx);
        t.setText(title);
        t.setTextSize(19);
        t.setTextColor(0xFFF7F2FF);
        t.setTypeface(ctx.getResources().getFont(R.font.cairo), Typeface.BOLD);
        card.addView(t);
        TextView m = new TextView(ctx);
        m.setText(message);
        m.setTextSize(14);
        m.setTextColor(0xFFC9C2E8);
        m.setTypeface(ctx.getResources().getFont(R.font.cairo));
        m.setPadding(0, 10 * dp, 0, 4 * dp);
        card.addView(m);

        LinearLayout row = new LinearLayout(ctx);
        row.setGravity(Gravity.END);
        row.setPadding(0, 14 * dp, 0, 0);
        if (negative != null) {
            Button no = pill(ctx, negative, false);
            no.setOnClickListener(v -> d.dismiss());
            row.addView(no);
        }
        if (positive != null) {
            Button yes = pill(ctx, positive, true);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, 46 * dp);
            p.setMarginStart(10 * dp);
            yes.setLayoutParams(p);
            yes.setOnClickListener(v -> { d.dismiss(); if (onPositive != null) onPositive.run(); });
            row.addView(yes);
        }
        card.addView(row);
        d.setContentView(card);
        if (d.getWindow() != null) {
            d.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
            int w = ctx.getResources().getDisplayMetrics().widthPixels;
            d.getWindow().setLayout(Math.min(w - 48 * dp, 560 * dp), -2);
        }
        card.setAlpha(0f);
        card.setScaleX(0.92f); card.setScaleY(0.92f);
        card.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(260)
                .setInterpolator(new android.view.animation.OvershootInterpolator(1.6f)).start();
        if (!(ctx instanceof Activity) || !((Activity) ctx).isFinishing()) d.show();
    }

    private static Button pill(Context ctx, String text, boolean filled) {
        int dp = Math.round(ctx.getResources().getDisplayMetrics().density);
        Button b = new Button(ctx);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(14);
        b.setTextColor(Color.WHITE);
        b.setTypeface(ctx.getResources().getFont(R.font.cairo), Typeface.BOLD);
        b.setPadding(20 * dp, 0, 20 * dp, 0);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                filled ? new int[] {0xFF7C3AED, 0xFF2563EB, 0xFFEC4899}
                       : new int[] {0x33FFFFFF, 0x22E9DFFF});
        g.setCornerRadius(24 * dp);
        g.setStroke(dp, 0xFF8B5CF6);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x55FFFFFF), g, g));
        b.setLayoutParams(new LinearLayout.LayoutParams(-2, 46 * dp));
        return b;
    }
}
