package com.pocketnt.app;

import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

/** Progress in the same long card as every dialog. No classic progress dialog. */
final class CardProgress extends Dialog {
    static final int STYLE_HORIZONTAL = 1;
    private final TextView title, message, numbers;
    private final ProgressBar bar;
    private final LinearLayout card;
    private int max = 100, progress;
    private String format;

    CardProgress(Context ctx) {
        super(ctx);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(Ui.dp(ctx, Ui.PAGE), Ui.dp(ctx, Ui.PAGE), Ui.dp(ctx, Ui.PAGE), Ui.dp(ctx, Ui.PAGE));
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] {0xFF1C2D4A, 0xFF0D1B30, 0xFF081424});
        bg.setCornerRadius(Ui.dp(ctx, Ui.RADIUS));
        bg.setStroke(Ui.dp(ctx, 1), 0xFF2A4A73);
        card.setBackground(bg);
        card.setElevation(Ui.dp(ctx, Ui.SHADOW_BIG));
        title = Ui.text(ctx, 17, Ui.INK, true);
        title.setPadding(0, 0, 0, Ui.dp(ctx, Ui.HALF));
        card.addView(title);
        message = Ui.text(ctx, 14, 0xFFD6E2F0, false);
        card.addView(message);
        bar = new ProgressBar(ctx, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, Ui.dp(ctx, Ui.HALF));
        bp.setMargins(0, Ui.dp(ctx, Ui.GAP), 0, Ui.dp(ctx, Ui.HALF));
        card.addView(bar, bp);
        numbers = Ui.text(ctx, 12, Ui.FAINT, false);
        card.addView(numbers);
        setContentView(card);
        Window w = getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int width = Math.min(ctx.getResources().getDisplayMetrics().widthPixels - Ui.dp(ctx, Ui.PAGE * 2),
                    Ui.dp(ctx, 560));
            w.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    static CardProgress show(Context ctx, CharSequence title, CharSequence message,
            boolean indeterminate, boolean cancelable) {
        CardProgress p = new CardProgress(ctx);
        if (title != null) p.setTitle(title);
        p.setMessage(message);
        p.bar.setIndeterminate(indeterminate);
        p.setCancelable(cancelable);
        p.show();
        return p;
    }

    @Override public void setTitle(CharSequence t) { title.setText(t); }
    void setMessage(CharSequence m) { message.setText(m); }
    void setProgressStyle(int style) { bar.setIndeterminate(style != STYLE_HORIZONTAL); }
    void setMax(int m) { max = Math.max(1, m); bar.setMax(max); refresh(); }
    void setProgress(int p) { progress = p; bar.setProgress(p); refresh(); }
    void setProgressNumberFormat(String f) { format = f; refresh(); }
    private void refresh() {
        numbers.setText(format != null ? String.format(format, progress, max)
                : progress + " / " + max);
    }
    void setButton(int which, CharSequence text, DialogInterface.OnClickListener action) {
        Button b = new Button(getContext());
        b.setAllCaps(false);
        b.setText(text);
        b.setTextSize(14);
        b.setTypeface(getContext().getResources().getFont(R.font.cairo));
        b.setTextColor(Ui.INK);
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xFF16263D);
        g.setCornerRadius(Ui.dp(getContext(), 999));
        g.setStroke(Ui.dp(getContext(), 1), 0xFF2A4A73);
        b.setBackground(Ui.ripple(g));
        b.setOnClickListener(v -> {
            if (action != null) action.onClick(this, which);
            dismiss();
        });
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, Ui.dp(getContext(), Ui.BTN_H));
        p.gravity = Gravity.END;
        p.setMargins(0, Ui.dp(getContext(), Ui.GAP), 0, 0);
        card.addView(b, p);
    }
}
