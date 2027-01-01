package com.pocketnt.app;

import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.RadioButton;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * The one dialog of the whole app: a long, simple, consistent card.
 * Same margin, same padding, same radius, same buttons on every screen.
 * No classic system dialog anywhere.
 */
final class CardDialog extends Dialog {
    static final int BUTTON_POSITIVE = -1, BUTTON_NEGATIVE = -2, BUTTON_NEUTRAL = -3;

    private final LinearLayout card;
    private final LinearLayout buttons;
    private final Button[] slots = new Button[3];
    private final DialogInterface.OnClickListener[] actions = new DialogInterface.OnClickListener[3];
    private TextView titleView, messageView;
    private ListView listView;
    ListView getListView() { return listView; }

    private CardDialog(Context ctx) {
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
        buttons = new LinearLayout(ctx);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setGravity(Gravity.END);
        buttons.setPadding(0, Ui.dp(ctx, Ui.GAP), 0, 0);
        buttons.setVisibility(View.GONE);
        setContentView(card);
        Window w = getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int width = Math.min(ctx.getResources().getDisplayMetrics().widthPixels - Ui.dp(ctx, Ui.PAGE * 2),
                    Ui.dp(ctx, 560));
            w.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    private void ensureTitle() {
        if (titleView != null) return;
        titleView = Ui.text(getContext(), 17, Ui.INK, true);
        titleView.setPadding(0, 0, 0, Ui.dp(getContext(), Ui.HALF));
        card.addView(titleView, 0);
    }

    private void ensureMessage() {
        if (messageView != null) return;
        messageView = Ui.text(getContext(), 14, 0xFFD6E2F0, false);
        messageView.setLineSpacing(0, 1.25f);
        ScrollView scroll = new ScrollView(getContext());
        scroll.addView(messageView);
        card.addView(scroll, new LinearLayout.LayoutParams(-1, -2));
    }

    private void finishLayout() {
        if (buttons.getParent() == null) card.addView(buttons);
        int shown = 0;
        Button only = null;
        for (Button b : slots) if (b != null) { shown++; only = b; }
        if (shown == 1 && only != null) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, Ui.dp(getContext(), Ui.BTN_H));
            only.setLayoutParams(p);
        }
    }

    Button getButton(int which) {
        return slots[-which - 1];
    }

    void setButton(int which, CharSequence text, DialogInterface.OnClickListener action) {
        addButton(which, text, action);
        finishLayout();
    }

    private void addButton(int which, CharSequence text, DialogInterface.OnClickListener action) {
        int i = -which - 1;
        if (slots[i] == null) {
            Button b = new Button(getContext());
            b.setAllCaps(false);
            b.setTextSize(14);
            b.setTypeface(getContext().getResources().getFont(R.font.cairo));
            b.setMinHeight(Ui.dp(getContext(), Ui.BTN_H));
            b.setPadding(Ui.dp(getContext(), Ui.PAGE), 0, Ui.dp(getContext(), Ui.PAGE), 0);
            GradientDrawable g = new GradientDrawable();
            g.setCornerRadius(Ui.dp(getContext(), 999));
            if (which == BUTTON_POSITIVE) {
                g.setColor(Ui.BLUE);
                b.setTextColor(0xFFFFFFFF);
            } else {
                g.setColor(0xFF16263D);
                g.setStroke(Ui.dp(getContext(), 1), 0xFF2A4A73);
                b.setTextColor(Ui.INK);
            }
            b.setBackground(Ui.ripple(g));
            final int slot = i;
            b.setOnClickListener(v -> {
                DialogInterface.OnClickListener a = actions[slot];
                if (a != null) a.onClick(this, -slot - 1);
                if (isShowing()) dismiss();
            });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, Ui.dp(getContext(), Ui.BTN_H));
            p.setMarginStart(Ui.dp(getContext(), Ui.HALF));
            buttons.addView(b, p);
            slots[i] = b;
        }
        slots[i].setText(text);
        actions[i] = action;
        buttons.setVisibility(View.VISIBLE);
    }

    static final class Builder {
        private final Context ctx;
        private final CardDialog dialog;

        Builder(Context ctx) {
            this.ctx = ctx;
            dialog = new CardDialog(ctx);
        }

        Context getContext() { return ctx; }
        Builder setCustomTitle(View view) { dialog.card.addView(view, 0); return this; }
        Builder setTitle(int res) { return setTitle(ctx.getString(res)); }
        Builder setTitle(CharSequence text) {
            dialog.ensureTitle();
            dialog.titleView.setText(text);
            return this;
        }
        Builder setMessage(int res) { return setMessage(ctx.getString(res)); }
        Builder setMessage(CharSequence text) {
            dialog.ensureMessage();
            dialog.messageView.setText(text);
            return this;
        }
        Builder setIcon(int res) { return this; }  // one clean card, no classic icon slot
        Builder setView(View view) {
            dialog.card.addView(view);
            return this;
        }
        Builder setCancelable(boolean on) {
            dialog.setCancelable(on);
            dialog.setCanceledOnTouchOutside(on);
            return this;
        }
        Builder setOnCancelListener(DialogInterface.OnCancelListener l) {
            dialog.setOnCancelListener(l);
            return this;
        }
        Builder setOnDismissListener(DialogInterface.OnDismissListener l) {
            dialog.setOnDismissListener(l);
            return this;
        }
        Builder setPositiveButton(int res, DialogInterface.OnClickListener a) {
            return setPositiveButton(ctx.getString(res), a);
        }
        Builder setPositiveButton(CharSequence t, DialogInterface.OnClickListener a) {
            dialog.addButton(BUTTON_POSITIVE, t, a);
            return this;
        }
        Builder setNegativeButton(int res, DialogInterface.OnClickListener a) {
            return setNegativeButton(ctx.getString(res), a);
        }
        Builder setNegativeButton(CharSequence t, DialogInterface.OnClickListener a) {
            dialog.addButton(BUTTON_NEGATIVE, t, a);
            return this;
        }
        Builder setNeutralButton(int res, DialogInterface.OnClickListener a) {
            return setNeutralButton(ctx.getString(res), a);
        }
        Builder setNeutralButton(CharSequence t, DialogInterface.OnClickListener a) {
            dialog.addButton(BUTTON_NEUTRAL, t, a);
            return this;
        }
        Builder setItems(CharSequence[] items, DialogInterface.OnClickListener a) {
            return list(items, null, 0, a, null);
        }
        Builder setSingleChoiceItems(CharSequence[] items, int checked, DialogInterface.OnClickListener a) {
            return list(items, null, 1, a, new boolean[] {false});
        }
        Builder setMultiChoiceItems(CharSequence[] items, boolean[] checked,
                DialogInterface.OnMultiChoiceClickListener a) {
            LinearLayout rows = new LinearLayout(ctx);
            rows.setOrientation(LinearLayout.VERTICAL);
            for (int i = 0; i < items.length; i++) {
                CheckBox box = new CheckBox(ctx);
                box.setText(items[i]);
                box.setTextColor(Ui.INK);
                box.setTextSize(14);
                box.setChecked(checked != null && checked[i]);
                box.setMinHeight(Ui.dp(ctx, Ui.BTN_H));
                final int at = i;
                box.setOnCheckedChangeListener((v, on) -> {
                    if (checked != null) checked[at] = on;
                    if (a != null) a.onClick(dialog, at, on);
                });
                rows.addView(box);
            }
            ScrollView scroll = new ScrollView(ctx);
            scroll.addView(rows);
            dialog.card.addView(scroll, new LinearLayout.LayoutParams(-1, -2));
            return this;
        }
        Builder setAdapter(ListAdapter adapter, DialogInterface.OnClickListener a) {
            ListView list = new ListView(ctx);
            dialog.listView = list;
            list.setAdapter(adapter);
            list.setDividerHeight(0);
            if (a != null) list.setOnItemClickListener((p, v, i, id) -> {
                a.onClick(dialog, i);
                dialog.dismiss();
            });
            int h = Math.min(Ui.dp(ctx, 420), Ui.dp(ctx, 52) * Math.max(1, adapter.getCount()));
            dialog.card.addView(list, new LinearLayout.LayoutParams(-1, h));
            return this;
        }
        private Builder list(CharSequence[] items, boolean[] ignored, int mode,
                DialogInterface.OnClickListener a, boolean[] single) {
            LinearLayout rows = new LinearLayout(ctx);
            rows.setOrientation(LinearLayout.VERTICAL);
            List<RadioButton> radios = new ArrayList<>();
            for (int i = 0; i < items.length; i++) {
                View row;
                if (mode == 1) {
                    RadioButton r = new RadioButton(ctx);
                    r.setText(items[i]);
                    r.setTextColor(Ui.INK);
                    r.setTextSize(14);
                    radios.add(r);
                    row = r;
                } else {
                    TextView t = Ui.text(ctx, 14, Ui.INK, false);
                    t.setText(items[i]);
                    t.setGravity(Gravity.CENTER_VERTICAL);
                    row = t;
                }
                row.setMinimumHeight(Ui.dp(ctx, Ui.BTN_H));
                row.setPadding(Ui.dp(ctx, Ui.CARD_PAD), 0, Ui.dp(ctx, Ui.CARD_PAD), 0);
                GradientDrawable rowBg = new GradientDrawable();
                rowBg.setColor(0xFF16263D);
                rowBg.setCornerRadius(Ui.dp(ctx, Ui.RADIUS));
                rowBg.setStroke(Ui.dp(ctx, 1), 0xFF2A4A73);
                row.setBackground(Ui.ripple(rowBg));
                LinearLayout.LayoutParams rowP = new LinearLayout.LayoutParams(-1, Ui.dp(ctx, Ui.BTN_H));
                rowP.bottomMargin = Ui.dp(ctx, Ui.HALF);
                row.setLayoutParams(rowP);
                final int at = i;
                row.setOnClickListener(v -> {
                    for (RadioButton r : radios) r.setChecked(r == v);
                    if (a != null) a.onClick(dialog, at);
                    dialog.dismiss();
                });
                rows.addView(row);
            }
            ScrollView scroll = new ScrollView(ctx);
            scroll.addView(rows);
            dialog.card.addView(scroll, new LinearLayout.LayoutParams(-1, -2));
            return this;
        }
        CardDialog create() {
            dialog.finishLayout();
            return dialog;
        }
        CardDialog show() {
            dialog.finishLayout();
            dialog.show();
            return dialog;
        }
    }
}
