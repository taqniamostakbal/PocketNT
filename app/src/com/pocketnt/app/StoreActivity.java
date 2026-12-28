package com.pocketnt.app;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The PocketNT store: a landscape page of its own, distinct from the original app's dialogs.
 * Search, categories, official ARM64 and x64 downloads, progress with cancel and resume,
 * then installation inside Windows. Browsing works before Windows is installed; installing
 * waits for it, and says so instead of pretending.
 */
public final class StoreActivity extends Activity {
    private static final int INK = 0xFFF7F2FF, FAINT = 0xFFC9C2E8, VIOLET = 0xFF7C3AED, PINK = 0xFFEC4899;
    private static final String[] CATEGORIES = {"", "browser", "office", "media", "graphics", "chat",
            "dev", "text", "tools", "security", "games", "ai"};
    private static int catString(String cat) {
        switch (cat) {
            case "browser": return R.string.store_cat_browser;
            case "office": return R.string.store_cat_office;
            case "media": return R.string.store_cat_media;
            case "graphics": return R.string.store_cat_graphics;
            case "chat": return R.string.store_cat_chat;
            case "dev": return R.string.store_cat_dev;
            case "text": return R.string.store_cat_text;
            case "security": return R.string.store_cat_security;
            case "games": return R.string.store_cat_games;
            case "ai": return R.string.store_cat_ai;
            default: return R.string.store_cat_tools;
        }
    }

    private final Handler main = new Handler(Looper.getMainLooper());
    private final Map<String, Programs> running = new HashMap<>();
    private final Map<String, TextView> status = new HashMap<>();
    private final Map<String, ProgressBar> bars = new HashMap<>();
    private final Map<String, Button> actions = new HashMap<>();
    private LinearLayout grid;
    private EditText search;
    private String category = "";
    private Programs store;
    private boolean installed;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        Language.followPhone(this);
        File root = Session.get(this).kernel.root();
        installed = Session.get(this).kernel.installed();
        if (state != null) category = state.getString("category", "");
        store = new Programs(this, root);
        getWindow().setDecorFitsSystemWindows(false);

        FrameLayout whole = new FrameLayout(this);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] {0xFF160B33, 0xFF2A145E, 0xFF123B7A});
        whole.setBackground(bg);
        whole.addView(new AuroraView(this), new FrameLayout.LayoutParams(-1, -1));

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(18), dp(12), dp(18), dp(12));

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        ImageView mark = new ImageView(this);
        mark.setImageResource(R.drawable.ic_plump_windows);
        head.addView(mark, new LinearLayout.LayoutParams(dp(40), dp(40)));
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(dp(12), 0, dp(12), 0);
        TextView title = text(22, INK, true);
        title.setText(R.string.store_title);
        titles.addView(title);
        TextView sub = text(12, FAINT, false);
        sub.setText(installed ? getString(R.string.store_subtitle, Programs.all(this).size()) : getString(R.string.store_need_windows));
        titles.addView(sub);
        head.addView(titles, new LinearLayout.LayoutParams(0, -2, 1));

        LinearLayout box = new LinearLayout(this);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setPadding(dp(14), 0, dp(14), 0);
        box.setBackground(glass(24));
        ImageView lens = new ImageView(this);
        lens.setImageResource(R.drawable.ic_search);
        lens.setImageTintList(ColorStateList.valueOf(FAINT));
        box.addView(lens, new LinearLayout.LayoutParams(dp(18), dp(18)));
        search = new EditText(this);
        search.setHint(R.string.store_search);
        search.setTextColor(INK);
        search.setHintTextColor(FAINT);
        search.setTextSize(14);
        search.setTypeface(getResources().getFont(R.font.cairo));
        search.setBackground(null);
        search.setSingleLine();
        search.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI | android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        search.setPadding(dp(10), 0, 0, 0);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { fill(); }
        });
        box.addView(search, new LinearLayout.LayoutParams(0, -1, 1));
        head.addView(box, new LinearLayout.LayoutParams(dp(300), dp(44)));
        page.addView(head);

        HorizontalScrollView catsScroll = new HorizontalScrollView(this);
        catsScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout cats = new LinearLayout(this);
        cats.setPadding(0, dp(10), 0, dp(4));
        for (String c : CATEGORIES) cats.addView(chip(c));
        catsScroll.addView(cats);
        page.addView(catsScroll);

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(true);
        scroll.setScrollbarFadingEnabled(false);
        scroll.setScrollBarStyle(View.SCROLLBARS_INSIDE_OVERLAY);
        grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setPadding(0, dp(6), dp(8), dp(16));
        scroll.addView(grid);
        page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        whole.addView(page, new FrameLayout.LayoutParams(-1, -1));
        whole.setOnApplyWindowInsetsListener((v, in) -> {
            Insets i = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(i.left, i.top, i.right, i.bottom);
            return WindowInsets.CONSUMED;
        });
        setContentView(whole);
        page.setAlpha(0f);
        page.setTranslationY(dp(24));
        page.animate().alpha(1f).translationY(0f).setDuration(260)
                .setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f)).start();
        if (state != null && state.getString("search") != null) search.setText(state.getString("search"));
        fill();
        Programs.refresh(this, this::fill);
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("category", category);
        out.putString("search", search == null ? "" : search.getText().toString());
    }

    private TextView chip(String cat) {
        TextView t = text(13, cat.equals(category) ? Color.WHITE : INK, true);
        t.setText(cat.isEmpty() ? R.string.store_all : catString(cat));
        t.setPadding(dp(18), dp(9), dp(18), dp(9));
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                cat.equals(category) ? new int[] {VIOLET, PINK} : new int[] {0x33FFFFFF, 0x22E9DFFF});
        g.setCornerRadius(dp(24));
        g.setStroke(dp(1), 0xFF8B5CF6);
        t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x44FFFFFF), g, g));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.setMarginEnd(dp(8));
        t.setLayoutParams(p);
        t.setOnClickListener(v -> { category = cat; recreate(); });
        return t;
    }

    private void fill() {
        if (grid == null) return;
        String want = search.getText().toString().trim().toLowerCase(Locale.ROOT);
        List<Programs.Program> shown = new ArrayList<>();
        for (Programs.Program p : Programs.all(this)) {
            if (!category.isEmpty() && !p.cat.equals(category)) continue;
            String hay = (p.name + " " + p.what + " " + p.whatAr + " " + p.cat + " " + p.arch + " " + p.id)
                    .toLowerCase(Locale.ROOT);
            if (want.isEmpty() || hay.contains(want)) shown.add(p);
        }
        grid.removeAllViews();
        status.clear(); bars.clear(); actions.clear();
        if (shown.isEmpty()) {
            TextView none = text(15, FAINT, false);
            none.setText(R.string.store_none);
            none.setGravity(Gravity.CENTER);
            none.setPadding(0, dp(40), 0, 0);
            grid.addView(none);
            return;
        }
        int columns = getResources().getConfiguration().screenWidthDp >= 900 ? 3 : 2;
        for (int i = 0; i < shown.size(); i += columns) {
            LinearLayout row = new LinearLayout(this);
            for (int j = i; j < Math.min(shown.size(), i + columns); j++) {
                View card = card(shown.get(j));
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
                p.setMargins(dp(5), dp(5), dp(5), dp(5));
                row.addView(card, p);
                card.setAlpha(0f);
                card.setTranslationY(dp(18));
                card.animate().alpha(1f).translationY(0f).setStartDelay(30L * j).setDuration(240)
                        .setInterpolator(new android.view.animation.DecelerateInterpolator(1.5f)).start();
            }
            for (int j = Math.min(shown.size(), i + columns); j < i + columns; j++)
                row.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
            grid.addView(row);
        }
    }

    private View card(Programs.Program p) {
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setPadding(dp(16), dp(14), dp(16), dp(14));
        v.setBackground(glass(26));
        v.setElevation(dp(4));

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        // The program's own official icon, on a light glass tile so dark and light
        // artwork both read at card size. No letter badges, no redrawn logos.
        ImageView badge = new ImageView(this);
        if (!p.iconName.isEmpty()) {
            int res = getResources().getIdentifier(p.iconName, "drawable", getPackageName());
            if (res != 0) badge.setImageResource(res);
        } else {
            badge.setImageResource(R.drawable.ic_plump_windows);
            StoreIcons.load(this, p.domain, badge);
        }
        badge.setContentDescription(p.name);
        badge.setScaleType(ImageView.ScaleType.FIT_CENTER);
        badge.setPadding(dp(8), dp(8), dp(8), dp(8));
        GradientDrawable badgeBg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] {0xFFF8F7FF, 0xFFDDD6FE});
        badgeBg.setCornerRadius(dp(18));
        badgeBg.setStroke(dp(1), 0xFF8B5CF6);
        badge.setBackground(badgeBg);
        badge.setElevation(dp(3));
        top.addView(badge, new LinearLayout.LayoutParams(dp(56), dp(56)));
        LinearLayout names = new LinearLayout(this);
        names.setOrientation(LinearLayout.VERTICAL);
        names.setPadding(dp(12), 0, dp(8), 0);
        TextView name = text(16, INK, true);
        name.setText(p.name);
        name.setSingleLine();
        names.addView(name);
        TextView what = text(12, FAINT, false);
        what.setText("ar".equals(getResources().getConfiguration().getLocales().get(0).getLanguage()) ? p.whatAr : p.what);
        what.setSingleLine();
        names.addView(what);
        TextView meta = text(11, 0xFFB79CFF, true);
        meta.setText(p.arch + (p.mb > 0 ? "  ·  " + getString(R.string.program_size, p.mb) : "") + "  ·  " + getString(catString(p.cat)));
        names.addView(meta);
        top.addView(names, new LinearLayout.LayoutParams(0, -2, 1));
        v.addView(top);

        TextView official = text(11, FAINT, false);
        official.setText(getString(R.string.store_official, p.host()));
        official.setPadding(0, dp(10), 0, 0);
        official.setSingleLine();
        v.addView(official);

        ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(1000);
        bar.setProgressTintList(ColorStateList.valueOf(PINK));
        bar.setProgressBackgroundTintList(ColorStateList.valueOf(0x33FFFFFF));
        bar.setVisibility(View.GONE);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, dp(8));
        bp.topMargin = dp(10);
        v.addView(bar, bp);
        bars.put(p.id, bar);

        TextView state = text(12, FAINT, false);
        state.setPadding(0, dp(8), 0, 0);
        v.addView(state);
        status.put(p.id, state);

        Button action = new Button(this);
        action.setTypeface(getResources().getFont(R.font.cairo), Typeface.BOLD);
        action.setTextColor(Color.WHITE);
        action.setAllCaps(false);
        GradientDrawable pill = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[] {VIOLET, 0xFF2563EB, PINK});
        pill.setCornerRadius(dp(24));
        action.setBackground(new RippleDrawable(ColorStateList.valueOf(0x55FFFFFF), pill, pill));
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(-1, dp(44));
        ap.topMargin = dp(10);
        v.addView(action, ap);
        actions.put(p.id, action);
        action.setOnClickListener(x -> {
            x.animate().scaleX(0.96f).scaleY(0.96f).setDuration(80).withEndAction(() ->
                    x.animate().scaleX(1f).scaleY(1f).setDuration(240)
                            .setInterpolator(new android.view.animation.OvershootInterpolator(2f)).start()).start();
            tap(p);
        });
        refresh(p);
        return v;
    }

    private void refresh(Programs.Program p) {
        Button action = actions.get(p.id);
        TextView state = status.get(p.id);
        if (action == null || state == null) return;
        if (running.containsKey(p.id)) {
            action.setText(R.string.store_cancel);
            return;
        }
        bars.get(p.id).setVisibility(View.GONE);
        state.setVisibility(View.VISIBLE);
        if (!installed) {
            action.setText(R.string.store_install);
            state.setVisibility(View.GONE);
        } else if (store.has(p)) {
            action.setText(R.string.store_open);
            state.setText(R.string.store_installed);
        } else if (store.partial(p) > 0) {
            action.setText(R.string.store_resume);
            state.setText(getString(R.string.store_paused, (int) (store.partial(p) >> 20)));
        } else {
            action.setText(R.string.store_install);
            state.setText(getString(R.string.program_about, p.host(), p.mb, p.needs));
        }
    }

    private void tap(Programs.Program p) {
        Programs busy = running.get(p.id);
        if (busy != null) { busy.cancel(); return; }
        if (!installed) {
            Toast.makeText(this, R.string.store_need_windows, Toast.LENGTH_LONG).show();
            return;
        }
        if (store.has(p)) {
            String exe = store.openPath(p);
            if (exe != null) { startActivity(ProgramActivity.starter(this, exe)); return; }
        }
        VioletDialog.show(this, p.name, getString(R.string.program_about, p.host(), p.mb, p.needs),
                getString(store.partial(p) > 0 ? R.string.store_resume : R.string.store_install),
                () -> begin(p), getString(R.string.cancel));
    }

    private void begin(Programs.Program p) {
        Programs job = new Programs(this, Session.get(this).kernel.root());
        running.put(p.id, job);
        bars.get(p.id).setVisibility(View.VISIBLE);
        bars.get(p.id).setProgress(0);
        status.get(p.id).setText(R.string.program_loading);
        refresh(p);
        job.download(p, new Programs.Listener() {
            @Override public void progress(Programs.Program x, long done, long all) {
                main.post(() -> {
                    ProgressBar bar = bars.get(x.id);
                    TextView state = status.get(x.id);
                    if (bar == null || state == null) return;
                    bar.setVisibility(View.VISIBLE);
                    if (all > 0) bar.setProgress((int) (1000 * done / all));
                    state.setText(getString(R.string.store_downloading,
                            (int) (done >> 20), (int) Math.max(1, (all > 0 ? all : x.mb * 1048576L) >> 20)));
                });
            }
            @Override public void downloaded(Programs.Program x, String line) {
                main.post(() -> {
                    running.remove(x.id);
                    refresh(x);
                    startActivity(ProgramActivity.starter(StoreActivity.this,
                            "C:\\Windows\\System32\\cmd.exe\t/c\t" + line));
                });
            }
            @Override public void failed(Programs.Program x, String why, boolean kept) {
                main.post(() -> {
                    running.remove(x.id);
                    refresh(x);
                    if (kept) status.get(x.id).setText(R.string.store_failed);
                    else Toast.makeText(StoreActivity.this, why, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private GradientDrawable glass(int corner) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] {0xE63A2470, 0xD9241447, 0xCC173B8F});
        g.setCornerRadius(dp(corner));
        g.setStroke(dp(1), 0xFF8B5CF6);
        return g;
    }

    private TextView text(int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setTypeface(getResources().getFont(R.font.cairo), bold ? Typeface.BOLD : Typeface.NORMAL);
        t.setTextSize(sp);
        t.setTextColor(color);
        return t;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
