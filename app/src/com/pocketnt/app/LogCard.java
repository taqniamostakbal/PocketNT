package com.pocketnt.app;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The log as a small advanced card: search, filter chips, copy, wrapped text
 * that is never clipped, one unified style with every other card.
 */
final class LogCard {
    private LogCard() { }

    static void show(Activity a, String logText, Runnable report) {
        String[] lines = logText.split("\n");
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);

        EditText search = new EditText(a);
        search.setHint(R.string.log_search);
        search.setTextColor(Ui.INK);
        search.setHintTextColor(Ui.FAINT);
        search.setTextSize(13);
        search.setSingleLine();
        search.setTypeface(a.getResources().getFont(R.font.cairo));
        search.setPadding(Ui.dp(a, Ui.CARD_PAD), 0, Ui.dp(a, Ui.CARD_PAD), 0);
        GradientDrawable searchBg = new GradientDrawable();
        searchBg.setColor(0xFF16263D);
        searchBg.setCornerRadius(Ui.dp(a, 999));
        searchBg.setStroke(Ui.dp(a, 1), 0xFF2A4A73);
        search.setBackground(searchBg);
        root.addView(search, new LinearLayout.LayoutParams(-1, Ui.dp(a, Ui.BTN_H)));

        String[][] filters = {
            {a.getString(R.string.log_all), ""},
            {a.getString(R.string.log_errors), "error|fail|crash|fatal|exception"},
            {a.getString(R.string.log_net), "net|connect|socket|dns"},
            {a.getString(R.string.log_gpu), "gpu|vulkan|d3d|gl|video"}};
        LinearLayout chips = new LinearLayout(a);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        chips.setPadding(0, Ui.dp(a, Ui.HALF), 0, Ui.dp(a, Ui.HALF));
        HorizontalScrollView chipsScroll = new HorizontalScrollView(a);
        chipsScroll.setHorizontalScrollBarEnabled(false);
        chipsScroll.addView(chips);
        root.addView(chipsScroll);

        TextView count = Ui.text(a, 11, Ui.FAINT, false);
        root.addView(count);

        TextView body = new TextView(a);
        body.setTypeface(Typeface.MONOSPACE);
        body.setTextSize(11);
        body.setTextColor(0xFFD6E2F0);
        body.setTextIsSelectable(true);
        body.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        body.setTextDirection(View.TEXT_DIRECTION_LTR);
        body.setPadding(Ui.dp(a, Ui.CARD_PAD), Ui.dp(a, Ui.CARD_PAD),
                Ui.dp(a, Ui.CARD_PAD), Ui.dp(a, Ui.CARD_PAD));
        ScrollView scroll = new ScrollView(a);
        GradientDrawable bodyBg = new GradientDrawable();
        bodyBg.setColor(0xFF0A1424);
        bodyBg.setCornerRadius(Ui.dp(a, Ui.RADIUS));
        bodyBg.setStroke(Ui.dp(a, 1), 0xFF2A4A73);
        scroll.setBackground(bodyBg);
        scroll.setElevation(Ui.dp(a, Ui.SHADOW));
        scroll.addView(body);
        int cap = (int) (a.getResources().getDisplayMetrics().heightPixels * 0.5f);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, cap));

        String[] pattern = {""};
        Runnable refresh = () -> {
            String q = search.getText().toString().trim().toLowerCase(Locale.ROOT);
            List<String> shown = new ArrayList<>();
            for (String line : lines) {
                String low = line.toLowerCase(Locale.ROOT);
                if (!q.isEmpty() && !low.contains(q)) continue;
                if (!pattern[0].isEmpty() && !low.matches(".*(" + pattern[0] + ").*")) continue;
                shown.add(line);
            }
            body.setText(shown.isEmpty() ? a.getString(R.string.log_empty)
                    : String.join("\n", shown));
            count.setText(Language.latin(shown.size() + " / " + lines.length));
            scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
        };
        List<TextView> chipViews = new ArrayList<>();
        for (int i = 0; i < filters.length; i++) {
            TextView chip = Ui.text(a, 12, Ui.INK, true);
            chip.setText(filters[i][0]);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(Ui.dp(a, Ui.CARD_PAD), 0, Ui.dp(a, Ui.CARD_PAD), 0);
            final int at = i;
            chip.setOnClickListener(v -> {
                pattern[0] = filters[at][1];
                for (int j = 0; j < chipViews.size(); j++) paintChip(a, chipViews.get(j), j == at);
                refresh.run();
            });
            paintChip(a, chip, i == 0);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, Ui.dp(a, 36));
            p.setMarginEnd(Ui.dp(a, Ui.HALF));
            chips.addView(chip, p);
            chipViews.add(chip);
        }
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int x, int y, int z) { }
            @Override public void onTextChanged(CharSequence s, int x, int y, int z) { }
            @Override public void afterTextChanged(Editable s) { refresh.run(); }
        });
        refresh.run();

        new CardDialog.Builder(a)
                .setTitle(R.string.log_title)
                .setView(root)
                .setNeutralButton(R.string.log_copy, (d, w) -> {
                    ClipboardManager cm = (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
                    cm.setPrimaryClip(ClipData.newPlainText("PocketNT log", body.getText()));
                    Toast.makeText(a, R.string.log_copied, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.help_report, (d, w) -> { if (report != null) report.run(); })
                .setPositiveButton(R.string.close, null)
                .show();
    }

    private static void paintChip(Activity a, TextView chip, boolean on) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(on ? Ui.BLUE : 0xFF16263D);
        g.setCornerRadius(Ui.dp(a, 999));
        g.setStroke(Ui.dp(a, 1), on ? Ui.BLUE : 0xFF2A4A73);
        chip.setBackground(Ui.ripple(g));
        chip.setTextColor(0xFFFFFFFF);
        chip.setElevation(Ui.dp(a, Ui.SHADOW));
    }
}
