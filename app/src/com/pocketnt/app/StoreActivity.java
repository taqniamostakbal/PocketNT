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
import android.content.Intent;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The one PocketNT interface: a single landscape page holding everything.
 * At the top the downloads (Windows, runtime libraries, programs in flight,
 * with pause and resume), below them the store (search, categories, official
 * ARM64 and x64 programs), then installation inside Windows. The top
 * navigation scrolls between the sections of this page; it never opens a
 * second screen for downloads or the store. Browsing and downloading work
 * before Windows is installed; installing waits for it, and says so.
 */
public final class StoreActivity extends Activity {
    private static final int INK = 0xFFFFFFFF, FAINT = 0xFFB8B8B8, VIOLET = 0xFF1677FF, PINK = 0xFF1677FF;
    private static final String[] CATEGORIES = {"", "tools", "games", "security", "graphics",
            "dev", "office", "media", "browser", "chat", "text", "ai"};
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
    private final Map<String, Catalog> running = new HashMap<>();
    private final Map<String, TextView> status = new HashMap<>();
    private final Map<String, ProgressBar> bars = new HashMap<>();
    private final Map<String, Button> actions = new HashMap<>();
    private LinearLayout grid;
    private EditText search;
    private StoreKeyboard keyboard;
    private KeyboardBubble bubble;
    private TextView subtitle;
    private int limit = 60;
    private final Runnable refill = this::fill;
    private String category = "";
    private Catalog store;
    private boolean installed;
    private LinearLayout chrome;
    private boolean chromeHidden;
    private int lastScrollY;
    private ScrollView pageScroll;
    private View downloadsAnchor, storeAnchor;
    private LinearLayout navView;
    private LinearLayout searchBox;
    private final java.util.List<View> chipViews = new java.util.ArrayList<>();
    private final java.util.List<String> chipCats = new java.util.ArrayList<>();

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        Language.followPhone(this);
        File root = Session.get(this).kernel.root();
        installed = Session.get(this).kernel.installed();
        if (state != null) category = state.getString("category", "");
        store = new Catalog(this, root);
        getWindow().setDecorFitsSystemWindows(false);
        Ui.bars(this);

        FrameLayout whole = new FrameLayout(this);
        whole.setBackground(Ui.ground());
        whole.addView(new AuroraView(this), new FrameLayout.LayoutParams(-1, -1));

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        boolean narrow = getResources().getConfiguration().screenWidthDp < 600;
        page.setPadding(dp(Ui.PAGE), dp(Ui.PAGE), dp(Ui.PAGE), dp(Ui.PAGE));  // one equal margin on every side, portrait and landscape

        // Top bar exactly as the reference: logo at the right in RTL, search with
        // Ctrl+K, then one dark pill holding home, downloads, store, start, settings.
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        ImageView mark = new ImageView(this);
        mark.setImageResource(R.drawable.ic_plump_windows);
        head.addView(mark, new LinearLayout.LayoutParams(dp(34), dp(34)));
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(dp(8), 0, dp(8), 0);
        TextView title = text(17, 0xFF5CC8FF, true);
        title.setText("PocketNT"); title.setSingleLine();
        titles.addView(title);
        subtitle = text(9, FAINT, false);
        subtitle.setText(getString(R.string.download_center_subtitle));
        subtitle.setMaxLines(2);
        if (narrow) subtitle.setVisibility(View.GONE);
        titles.addView(subtitle);
        head.addView(titles, new LinearLayout.LayoutParams(dp(narrow ? 104 : 196), -2));

        LinearLayout box = new LinearLayout(this);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setPadding(dp(12), 0, dp(12), 0);
        box.setBackground(glass(999));
        ImageView lens = new ImageView(this);
        lens.setImageResource(R.drawable.ic_search);
        lens.setImageTintList(ColorStateList.valueOf(FAINT));
        box.addView(lens, new LinearLayout.LayoutParams(dp(16), dp(16)));
        search = new EditText(this);
        search.setHint(R.string.store_search);
        search.setTextColor(INK);
        search.setHintTextColor(FAINT);
        search.setTextSize(12);
        search.setTypeface(getResources().getFont(R.font.cairo));
        search.setBackground(null);
        search.setSingleLine();
        search.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI | android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        search.setShowSoftInputOnFocus(false);
        search.setOnClickListener(v -> showKeyboard(true));
        search.setOnFocusChangeListener((v, has) -> { if (has) showKeyboard(true); });
        search.setPadding(dp(8), 0, dp(8), 0);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { limit = 60; main.removeCallbacks(refill); main.postDelayed(refill, 140); }
        });
        box.addView(search, new LinearLayout.LayoutParams(0, -1, 1));
        TextView ctrlK = text(9, VIOLET, true);
        ctrlK.setText("Ctrl + K");
        ctrlK.setPadding(dp(5), dp(3), dp(5), dp(3));
        GradientDrawable ctrlBg = new GradientDrawable();
        ctrlBg.setColor(0xFF0E2238); ctrlBg.setCornerRadius(dp(8)); ctrlBg.setStroke(dp(1), 0xFF1E4E79);
        ctrlK.setBackground(ctrlBg);
        box.addView(ctrlK);
        TextView clearBtn = text(13, FAINT, true);
        clearBtn.setText("\u2715");
        clearBtn.setGravity(Gravity.CENTER);
        clearBtn.setPadding(dp(6), dp(6), dp(2), dp(6));
        clearBtn.setOnClickListener(v -> search.setText(""));
        clearBtn.setVisibility(View.GONE);
        box.addView(clearBtn);
        searchBox = box;  // search lives in the store section, full width
        head.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
        head.addView(topNav());
        page.addView(head);

        chrome = new LinearLayout(this);
        chrome.setOrientation(LinearLayout.VERTICAL);
        HorizontalScrollView catsScroll = new HorizontalScrollView(this);
        catsScroll.setHorizontalScrollBarEnabled(false);
        catsScroll.setHorizontalFadingEdgeEnabled(false);
        catsScroll.setClipToPadding(false);
        LinearLayout cats = new LinearLayout(this);
        cats.setPadding(0, dp(Ui.HALF), 0, dp(Ui.HALF));
        for (String c : CATEGORIES) cats.addView(chip(c));
        catsScroll.addView(cats);
        chrome.addView(catsScroll);

        ScrollView scroll = new ScrollView(this);
        pageScroll = scroll;
        scroll.setFillViewport(true);
        scroll.setSmoothScrollingEnabled(true);
        scroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        scroll.setVerticalScrollBarEnabled(true);
        scroll.setScrollbarFadingEnabled(false);
        scroll.setScrollBarStyle(View.SCROLLBARS_INSIDE_OVERLAY);
        GradientDrawable thumb = new GradientDrawable();
        thumb.setColor(0xFF1677FF); thumb.setCornerRadius(dp(4));
        scroll.setVerticalScrollbarThumbDrawable(thumb);
        GradientDrawable track = new GradientDrawable();
        track.setColor(0x22000000); track.setCornerRadius(dp(4));
        scroll.setVerticalScrollbarTrackDrawable(track);
        // One page, organized top to bottom: downloads first, then the store.
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        downloadsAnchor = plainTitle(getString(R.string.download_center));
        content.addView(downloadsAnchor);
        DownloadsSection downloads = new DownloadsSection(this, () -> scrollToSection(storeAnchor, 2));
        content.addView(downloads.build());
        storeAnchor = plainTitle(getString(R.string.store_title));
        content.addView(storeAnchor);
        LinearLayout.LayoutParams searchP = new LinearLayout.LayoutParams(-1, dp(42));
        searchP.setMargins(0, dp(Ui.GAP), 0, dp(Ui.GAP));
        content.addView(searchBox, searchP);
        content.addView(chrome);
        grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setPadding(0, 0, 0, dp(Ui.PAGE));
        content.addView(grid);
        scroll.addView(content, new ScrollView.LayoutParams(-1, -2));
        page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        whole.addView(page, new FrameLayout.LayoutParams(-1, -1));
        boolean arabic = "ar".equals(getResources().getConfiguration().getLocales().get(0).getLanguage());
        keyboard = new StoreKeyboard(this, false, new StoreKeyboard.Listener() {  // program names are English; عربي toggle stays
            @Override public void type(String text) { search.append(text); }
            @Override public void backspace() {
                CharSequence now = search.getText();
                if (now.length() > 0) search.setText(now.subSequence(0, now.length() - 1));
                search.setSelection(search.getText().length());
            }
            @Override public void clear() { search.setText(""); }
            @Override public void hide() { showKeyboard(false); }
        });
        keyboard.setVisibility(View.GONE);
        FrameLayout.LayoutParams keyboardAt = new FrameLayout.LayoutParams(dp(680), -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        keyboardAt.setMargins(dp(Ui.PAGE), dp(Ui.PAGE), dp(Ui.PAGE), dp(Ui.PAGE));
        whole.addView(keyboard, keyboardAt);
        bubble = new KeyboardBubble(this,
                () -> showKeyboard(keyboard.getVisibility() != View.VISIBLE),
                () -> scrollToSection(downloadsAnchor, 1));
        bubble.setContentDescription(getString(R.string.store_keyboard));
        FrameLayout.LayoutParams bubbleAt = new FrameLayout.LayoutParams(
                dp(KeyboardBubble.CLOSED_W), dp(KeyboardBubble.CLOSED_H), Gravity.LEFT | Gravity.BOTTOM);
        bubbleAt.setMargins(dp(Ui.PAGE), dp(Ui.PAGE), dp(Ui.PAGE), dp(Ui.PAGE));  // same inset as the page margin, never stuck to the edge
        whole.addView(bubble, bubbleAt);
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
        if ("store".equals(getIntent().getStringExtra("section")))
            scrollToSection(storeAnchor, 2);
        Catalog.refresh(this, this::fill);
        main.postDelayed(new Runnable() {
            @Override public void run() {
                if (isDestroyed()) return;
                for (Catalog.Program p : Catalog.all(StoreActivity.this))
                    if (Catalog.active(p.id) && actions.containsKey(p.id)) refresh(p);
                main.postDelayed(this, 700);
            }
        }, 700);
    }

    @Override public void onConfigurationChanged(android.content.res.Configuration c) {
        super.onConfigurationChanged(c);
        recreate();  // dynamic layout: rebuild for the new width, search and category are saved
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("category", category);
        out.putString("search", search == null ? "" : search.getText().toString());
    }

    private int navActive = 1;

    private LinearLayout topNav() {
        // Every button goes to its own section, precisely. None falls through to the system.
        navView = Ui.topNav(this, 1, index -> {
            if (index == 0) {  // الرئيسية: top of this page
                setNavActive(0);
                if (pageScroll != null) pageScroll.post(() -> pageScroll.smoothScrollTo(0, 0));
            } else if (index == 1) {  // التنزيلات
                scrollToSection(downloadsAnchor, 1);
            } else if (index == 2) {  // المتجر
                scrollToSection(storeAnchor, 2);
            } else if (index == 3) {  // ابدأ: the start apps screen
                setNavActive(3);
                startActivity(new Intent(this, AppsActivity.class));
            } else if (index == 4) {  // الإعدادات: a settings card here, not the system
                showSettings();
            }
            return true;
        });
        return navView;
    }

    private void showSettings() {
        int before = navActive;
        setNavActive(4);
        android.content.SharedPreferences prefs = getSharedPreferences("app", MODE_PRIVATE);
        boolean netOff = prefs.getBoolean("net_off", false);
        String[] rows = {
            getString(R.string.language_app),
            getString(netOff ? R.string.settings_net_on : R.string.settings_net_off),
            getString(R.string.about)};
        new CardDialog.Builder(this)
                .setTitle(R.string.nav_settings)
                .setItems(rows, (d, i) -> {
                    if (i == 0) { if (Language.canChoose()) Language.choose(this); }
                    else if (i == 1) {
                        prefs.edit().putBoolean("net_off", !netOff).apply();
                        android.widget.Toast.makeText(this,
                                getString(netOff ? R.string.settings_net_on : R.string.settings_net_off),
                                android.widget.Toast.LENGTH_SHORT).show();
                    } else About.show(this);
                })
                .setNegativeButton(R.string.close, null)
                .setOnDismissListener(d -> setNavActive(before))
                .show();
    }

    /** The navigation moves inside this one page, never to another screen. */
    private void scrollToSection(View anchor, int navIndex) {
        setNavActive(navIndex);
        if (pageScroll == null || anchor == null) return;
        pageScroll.post(() -> {
            int y = Math.max(0, anchor.getTop() - dp(4));
            pageScroll.smoothScrollTo(0, y);
            // One tap must land there: if layout moved under us, go again.
            pageScroll.postDelayed(() -> {
                int target = Math.max(0, anchor.getTop() - dp(4));
                if (Math.abs(pageScroll.getScrollY() - target) > dp(24))
                    pageScroll.smoothScrollTo(0, target);
            }, 380);
        });
    }

    private void setNavActive(int active) {
        navActive = active;
        if (navView == null) return;
        for (int i = 0; i < navView.getChildCount(); i++) {
            if (!(navView.getChildAt(i) instanceof TextView)) continue;
            TextView item = (TextView) navView.getChildAt(i);
            boolean on = i == active;
            item.setTextColor(on ? 0xFFFFFFFF : INK);
            GradientDrawable g = new GradientDrawable();
            g.setColor(on ? VIOLET : 0x00000000);
            g.setCornerRadius(dp(999));
            item.setBackground(new RippleDrawable(
                    ColorStateList.valueOf(on ? 0x55000000 : 0x331677FF), g, g));
        }
    }

    private View plainTitle(String titleText) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(8), dp(7), dp(8), dp(2));
        TextView bar = text(16, VIOLET, true);
        bar.setText("|");
        row.addView(bar);
        TextView t = text(16, INK, true);
        t.setText(titleText);
        t.setSingleLine();
        t.setPadding(dp(6), 0, dp(6), 0);
        row.addView(t);
        return row;
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if ("downloads".equals(intent.getStringExtra("section")))
            scrollToSection(downloadsAnchor, 1);
        else scrollToSection(storeAnchor, 2);
    }

    private View sectionTitle(String titleText) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(8), dp(10), dp(8), dp(6));
        TextView bar = text(15, VIOLET, true);
        bar.setText("|");
        row.addView(bar);
        TextView t = text(15, INK, true);
        t.setText(titleText);
        t.setMaxLines(2);
        t.setPadding(dp(6), 0, dp(6), 0);
        row.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        TextView all = text(11, FAINT, false);
        all.setText(getString(R.string.store_all) + "  \u2039");
        all.setSingleLine();
        all.setPadding(dp(6), dp(4), dp(6), dp(4));
        all.setOnClickListener(v -> { category = ""; search.setText(""); limit = 60; restyleChips(); fill(); scrollToSection(storeAnchor, 2); });
        row.addView(all);
        return row;
    }

    private View hero() {
        boolean narrow = getResources().getConfiguration().screenWidthDp < 600;
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(narrow ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(Ui.GAP), 0, 0);
        // Blue hero banner, text at the right in RTL, artwork at the left.
        LinearLayout banner = new LinearLayout(this);
        banner.setGravity(Gravity.CENTER_VERTICAL);
        banner.setPadding(dp(Ui.PAGE), dp(Ui.PAGE), dp(Ui.PAGE), dp(Ui.PAGE));
        GradientDrawable bannerBg = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[] {0xFF2EA8FF, 0xFF1677FF, 0xFF0047FF});
        bannerBg.setCornerRadius(dp(Ui.RADIUS));
        banner.setBackground(bannerBg);
        banner.setElevation(dp(Ui.SHADOW));
        LinearLayout words = new LinearLayout(this);
        words.setOrientation(LinearLayout.VERTICAL);
        TextView big = text(17, 0xFFFFFFFF, true);
        big.setText(getString(R.string.store_hero_title));
        big.setLineSpacing(0, 1.05f);
        words.addView(big);
        TextView sub = text(11, 0xFFEAF4FF, false);
        sub.setText(getString(R.string.store_hero_sub));
        sub.setPadding(0, dp(4), 0, dp(8));
        words.addView(sub);
        TextView discover = text(12, INK, true);
        discover.setText(getString(R.string.store_hero_button) + "  \u2190");
        discover.setGravity(Gravity.CENTER);
        discover.setPadding(dp(16), dp(7), dp(16), dp(7));
        GradientDrawable discBg = new GradientDrawable();
        discBg.setColor(0xFF141414); discBg.setCornerRadius(dp(999));
        discover.setBackground(new RippleDrawable(ColorStateList.valueOf(0x55FFFFFF), discBg, discBg));
        discover.setOnClickListener(v -> search.requestFocus());
        LinearLayout discRow = new LinearLayout(this);
        discRow.addView(discover);
        words.addView(discRow);
        TextView trust = text(10, 0xFFEAF4FF, true);
        trust.setText(Language.latin(getString(R.string.store_hero_trust, Catalog.all(this).size())));
        trust.setPadding(0, dp(9), 0, 0);
        words.addView(trust);
        banner.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
        FrameLayout art = new FrameLayout(this);
        ImageView panes = new ImageView(this);
        panes.setImageResource(R.drawable.ic_plump_windows);
        FrameLayout.LayoutParams panesP = new FrameLayout.LayoutParams(dp(74), dp(74), Gravity.CENTER);
        art.addView(panes, panesP);
        String[] floats = {"Google Chrome", "Visual Studio Code", "Spotify", "VLC"};
        int[] spots = {Gravity.TOP | Gravity.LEFT, Gravity.TOP | Gravity.RIGHT, Gravity.BOTTOM | Gravity.LEFT, Gravity.BOTTOM | Gravity.RIGHT};
        for (int i = 0; i < floats.length; i++) {
            ImageView tile = new ImageView(this);
            tile.setScaleType(ImageView.ScaleType.FIT_CENTER);
            tile.setPadding(dp(5), dp(5), dp(5), dp(5));
            GradientDrawable fg = new GradientDrawable();
            fg.setColor(0xE6FFFFFF); fg.setCornerRadius(dp(12));
            tile.setBackground(fg);
            tile.setElevation(dp(Ui.SHADOW));
            for (Catalog.Program cand : Catalog.all(this)) if (cand.name.equals(floats[i])) {
                if (!cand.iconName.isEmpty()) {
                    int res = getResources().getIdentifier(cand.iconName, "drawable", getPackageName());
                    if (res != 0) tile.setImageResource(res); else tile.setImageBitmap(StoreIcons.generated(floats[i]));
                } else { tile.setImageBitmap(StoreIcons.generated(floats[i])); StoreIcons.load(this, cand.domain, tile); }
                break;
            }
            art.addView(tile, new FrameLayout.LayoutParams(dp(38), dp(38), spots[i]));
            tile.setAlpha(0f); tile.setTranslationY(dp(14));
            tile.animate().alpha(1f).translationY(0f).setStartDelay(160 + i * 110).setDuration(420)
                    .setInterpolator(new android.view.animation.OvershootInterpolator(1.4f)).start();
        }
        banner.addView(art, new LinearLayout.LayoutParams(dp(narrow ? 104 : 150), dp(narrow ? 96 : 118)));
        LinearLayout.LayoutParams bannerP = narrow
                ? new LinearLayout.LayoutParams(-1, -2)
                : new LinearLayout.LayoutParams(0, -2, 1);
        if (narrow) bannerP.bottomMargin = dp(Ui.GAP); else bannerP.setMarginEnd(dp(Ui.GAP));
        row.addView(banner, bannerP);
        // Stats card at the left, real numbers only.
        LinearLayout stats = new LinearLayout(this);
        stats.setOrientation(LinearLayout.VERTICAL);
        stats.setPadding(dp(Ui.CARD_PAD), dp(Ui.CARD_PAD), dp(Ui.CARD_PAD), dp(Ui.CARD_PAD));
        stats.setBackground(glass(Ui.RADIUS));
        TextView statsTitle = text(11, FAINT, true);
        statsTitle.setText(getString(R.string.store_stats));
        stats.addView(statsTitle);
        String[][] rows = {
            {Language.latin(Catalog.all(this).size() + "+"), getString(R.string.store_stats_apps)},
            {"ARM64", getString(R.string.store_stats_arch)},
            {"winget", getString(R.string.store_stats_official)}};
        for (String[] r : rows) {
            TextView big2 = text(13, INK, true);
            big2.setText(r[0]);
            big2.setPadding(0, dp(2), 0, 0);
            stats.addView(big2);
            TextView small = text(10, FAINT, false);
            small.setText(r[1]);
            stats.addView(small);
        }
        long freeGb = new java.io.File(getFilesDir().getAbsolutePath()).getFreeSpace() >> 30;
        TextView free = text(10, VIOLET, true);
        free.setText(Language.latin(freeGb + " GB"));
        free.setPadding(0, dp(2), 0, 0);
        stats.addView(free);
        row.addView(stats, narrow ? new LinearLayout.LayoutParams(-1, -2) : new LinearLayout.LayoutParams(dp(148), -1));
        return row;
    }

    private View popular() {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.addView(sectionTitle(getString(R.string.store_popular)));
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        String[] names = {"Google Chrome", "Visual Studio Code", "Spotify", "Discord", "Steam", "VLC", "Telegram", "Firefox"};
        for (String name : names) {
            LinearLayout tile = new LinearLayout(this);
            tile.setOrientation(LinearLayout.VERTICAL);
            tile.setGravity(Gravity.CENTER);
            tile.setPadding(dp(6), dp(9), dp(6), dp(7));
            tile.setBackground(glass(16));
            ImageView icon = new ImageView(this);
            icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
            icon.setPadding(dp(5), dp(5), dp(5), dp(5));
            GradientDrawable fg = new GradientDrawable();
            fg.setColor(0xFFFFFFFF); fg.setCornerRadius(dp(13));
            icon.setBackground(fg);
            for (Catalog.Program cand : Catalog.all(this)) if (cand.name.equals(name)) {
                if (!cand.iconName.isEmpty()) {
                    int res = getResources().getIdentifier(cand.iconName, "drawable", getPackageName());
                    if (res != 0) icon.setImageResource(res); else icon.setImageBitmap(StoreIcons.generated(name));
                } else { icon.setImageBitmap(StoreIcons.generated(name)); StoreIcons.load(this, cand.domain, icon); }
                break;
            }
            tile.addView(icon, new LinearLayout.LayoutParams(dp(42), dp(42)));
            TextView label = text(9, INK, false);
            label.setText(name);
            label.setMaxLines(2);
            label.setGravity(Gravity.CENTER);
            label.setPadding(0, dp(5), 0, 0);
            tile.addView(label);
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(dp(92), -2);
            tp.setMarginEnd(dp(8));
            tile.setLayoutParams(tp);
            tile.setOnClickListener(v -> { search.setText(name); search.setSelection(name.length()); });
            row.addView(tile);
        }
        scroll.addView(row);
        wrap.addView(scroll);
        return wrap;
    }

    private void restyleChips() {
        for (int i = 0; i < chipViews.size(); i++) {
            boolean on = chipCats.get(i).equals(category);
            LinearLayout t = (LinearLayout) chipViews.get(i);
            GradientDrawable g = new GradientDrawable();
            g.setColor(on ? VIOLET : 0xFF172334);
            g.setCornerRadius(dp(20));
            g.setStroke(dp(1), on ? VIOLET : 0xFF2A3A4F);
            t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x441677FF), g, g));
            if (t.getChildCount() > 0 && t.getChildAt(0) instanceof ImageView)
                ((ImageView) t.getChildAt(0)).setImageTintList(
                        ColorStateList.valueOf(on ? 0xFFFFFFFF : 0xFF5CC8FF));
            if (t.getChildCount() > 1 && t.getChildAt(1) instanceof TextView)
                ((TextView) t.getChildAt(1)).setTextColor(on ? 0xFFFFFFFF : INK);
        }
    }

    private View chip(String cat) {
        LinearLayout t = new LinearLayout(this);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setPadding(dp(11), dp(6), dp(13), dp(6));
        boolean on = cat.equals(category);
        GradientDrawable g = new GradientDrawable();
        g.setColor(on ? VIOLET : 0xFF172334);
        g.setCornerRadius(dp(20));
        g.setStroke(dp(1), on ? VIOLET : 0xFF2A3A4F);
        t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x441677FF), g, g));
        ImageView icon = new ImageView(this);
        String iconName = "ic_cat_" + (cat.isEmpty() ? "all" : cat);
        int res = getResources().getIdentifier(iconName, "drawable", getPackageName());
        if (res != 0) icon.setImageResource(res);
        icon.setImageTintList(ColorStateList.valueOf(on ? 0xFFFFFFFF : 0xFF5CC8FF));
        t.addView(icon, new LinearLayout.LayoutParams(dp(17), dp(17)));
        TextView label = text(12, on ? 0xFFFFFFFF : INK, true);
        label.setText(cat.isEmpty() ? R.string.store_all : catString(cat));
        label.setPadding(dp(6), 0, 0, 0);
        t.addView(label);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, dp(36));
        p.setMarginEnd(dp(7));
        t.setLayoutParams(p);
        chipViews.add(t); chipCats.add(cat);
        t.setOnClickListener(v -> {
            // One page: the category filters here, no separate screen opens.
            category = cat; limit = 60; restyleChips(); fill();
            scrollToSection(storeAnchor, 2);
        });
        return t;
    }

    private void fill() {
        if (grid == null) return;
        String want = search.getText().toString().trim().toLowerCase(Locale.ROOT);
        List<Catalog.Program> shown = new ArrayList<>();
        for (Catalog.Program p : Catalog.all(this)) {
            if (!category.isEmpty() && !p.cat.equals(category)) continue;
            String hay = (p.name + " " + p.what + " " + p.whatAr + " " + p.cat + " " + p.arch + " " + p.id + " " + p.winget + " " + p.domain)
                    .toLowerCase(Locale.ROOT);
            if (want.isEmpty() || hay.contains(want)) shown.add(p);
        }
        java.util.List<String> featuredNames = java.util.Arrays.asList("Google Chrome", "Visual Studio Code", "VLC", "Steam", "Telegram", "Blender", "Firefox", "Spotify", "Discord", "Git", "7-Zip", "LibreOffice");
        shown.sort((a, b) -> {
            int fa = featuredNames.indexOf(a.name), fb = featuredNames.indexOf(b.name);
            if (fa >= 0 || fb >= 0) return Integer.compare(fa < 0 ? 99 : fa, fb < 0 ? 99 : fb);
            boolean da = !a.name.isEmpty() && Character.isDigit(a.name.charAt(0));
            boolean db = !b.name.isEmpty() && Character.isDigit(b.name.charAt(0));
            if (da != db) return da ? 1 : -1;
            return a.name.compareToIgnoreCase(b.name);
        });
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
        if (want.isEmpty() && category.isEmpty()) {
            grid.addView(hero());
            grid.addView(popular());
            grid.addView(sectionTitle(getString(R.string.store_featured)));
        }
        int widthDp = getResources().getConfiguration().screenWidthDp;
        int columns = widthDp >= 1000 ? 4 : widthDp >= 640 ? 3 : widthDp >= 460 ? 2 : 1;
        int count = Math.min(shown.size(), limit);

        for (int i = 0; i < count; i += columns) {
            LinearLayout row = new LinearLayout(this);
            for (int j = i; j < Math.min(count, i + columns); j++) {
                View card = card(shown.get(j));
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, 1);  // row height follows the tallest card, nothing clipped
                p.setMargins(dp(5), dp(5), dp(5), dp(5));
                row.addView(card, p);
                if (j < 12) Ui.enter(card, j);
            }
            for (int j = Math.min(count, i + columns); j < i + columns; j++)
                row.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
            grid.addView(row, new LinearLayout.LayoutParams(-1, -2));
        }
        if (shown.size() > count) {
            Button more = new Button(this);
            more.setText(Language.latin(getString(R.string.store_more) + "  (" + (shown.size() - count) + ")"));
            more.setTypeface(getResources().getFont(R.font.cairo), Typeface.BOLD);
            more.setTextColor(0xFFFFFFFF);
            more.setAllCaps(false);
            GradientDrawable pill = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                    new int[] {VIOLET, 0xFF0047FF});
            pill.setCornerRadius(dp(22));
            more.setBackground(new RippleDrawable(ColorStateList.valueOf(0x55FFFFFF), pill, pill));
            LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(-1, dp(42));
            mp.setMargins(dp(5), dp(10), dp(5), dp(14));
            mp.gravity = Gravity.CENTER_HORIZONTAL;
            more.setLayoutParams(mp);
            more.setOnClickListener(v -> { limit += 60; fill(); });
            grid.addView(more);
        }
    }

    private void showKeyboard(boolean on) {
        if (keyboard == null) return;
        if (on && keyboard.getVisibility() != View.VISIBLE) keyboard.showAnimated();
        else if (!on && keyboard.getVisibility() == View.VISIBLE) keyboard.hideAnimated();
        if (bubble != null) {
            bubble.setKeyboardOn(on);
            bubble.setOpen(on);
        }
        if (on) search.requestFocus();
    }

    @Override
    public void onBackPressed() {
        if (keyboard != null && keyboard.getVisibility() == View.VISIBLE) { showKeyboard(false); return; }
        if (search != null && search.getText().length() > 0) { search.setText(""); return; }
        if (!category.isEmpty()) { category = ""; limit = 60; restyleChips(); fill(); return; }
        finish();  // back to the desktop or Start, never out of the app by surprise
    }

    private View card(Catalog.Program p) {
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setPadding(dp(10), dp(9), dp(10), dp(9));
        v.setBackground(Ui.futureCard(this, 16, Ui.accentFor(p.id.hashCode())));
        v.setElevation(dp(Ui.SHADOW));

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        // The program's own official icon, on a light glass tile so dark and light
        // artwork both read at card size. No letter badges, no redrawn logos.
        ImageView badge = new ImageView(this);
        badge.setImageBitmap(StoreIcons.generated(p.name));
        if (!p.iconName.isEmpty()) {
            int res = getResources().getIdentifier(p.iconName, "drawable", getPackageName());
            if (res != 0) badge.setImageResource(res);
        } else {
            StoreIcons.load(this, p.domain, badge);
        }
        badge.setContentDescription(p.name);
        badge.setScaleType(ImageView.ScaleType.FIT_CENTER);
        badge.setPadding(dp(6), dp(6), dp(6), dp(6));
        GradientDrawable badgeBg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] {0xFFF8F7FF, 0xFFDDD6FE});
        badgeBg.setCornerRadius(dp(14));
        badgeBg.setStroke(dp(1), 0xFF2A3A4F);
        badge.setBackground(badgeBg);
        badge.setElevation(dp(Ui.SHADOW));
        top.addView(badge, new LinearLayout.LayoutParams(dp(40), dp(40)));
        LinearLayout names = new LinearLayout(this);
        names.setOrientation(LinearLayout.VERTICAL);
        names.setPadding(dp(10), 0, dp(6), 0);
        TextView name = text(13, INK, true);
        name.setText(p.name);
        name.setMaxLines(2);
        name.setAutoSizeTextTypeUniformWithConfiguration(11, 13, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        name.setLineSpacing(0, 1.05f);
        names.addView(name);
        TextView what = text(11, FAINT, false);
        what.setText((CharSequence) (getResources().getConfiguration().getLayoutDirection() == View.LAYOUT_DIRECTION_RTL ? p.whatAr : p.what));
        what.setMaxLines(2);
        names.addView(what);
        TextView meta = text(10, 0xFF1677FF, true);
        meta.setSingleLine();
        meta.setText(Language.latin(p.arch + (p.mb > 0 ? "  ·  " + p.mb + " MB" : "")));
        names.addView(meta);
        top.addView(names, new LinearLayout.LayoutParams(0, -2, 1));
        v.addView(top);

        TextView official = text(9, FAINT, false);
        official.setText(Language.latin(p.host()));
        official.setPadding(0, dp(6), 0, 0);
        official.setMaxLines(2);
        v.addView(official);

        v.addView(new View(this), new LinearLayout.LayoutParams(-1, 0, 1));
        ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(1000);
        bar.setProgressTintList(ColorStateList.valueOf(VIOLET));
        bar.setProgressBackgroundTintList(ColorStateList.valueOf(0x33FFFFFF));
        bar.setVisibility(View.GONE);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, dp(8));
        bp.topMargin = dp(10);
        v.addView(bar, bp);
        bars.put(p.id, bar);

        TextView state = text(11, FAINT, false);
        state.setPadding(0, dp(5), 0, 0);
        state.setMaxLines(2);
        state.setVisibility(View.GONE);
        v.addView(state, new LinearLayout.LayoutParams(-1, -2));
        status.put(p.id, state);

        Button action = new Button(this);
        action.setTypeface(getResources().getFont(R.font.cairo), Typeface.BOLD);
        action.setTextColor(0xFFFFFFFF);
        action.setAllCaps(false);
        action.setTextSize(13);
        action.setPadding(0, 0, 0, 0);
        action.setIncludeFontPadding(false);
        GradientDrawable pill = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[] {VIOLET, 0xFF0047FF});
        pill.setCornerRadius(dp(24));
        action.setBackground(new RippleDrawable(ColorStateList.valueOf(0x55FFFFFF), pill, pill));
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(-1, dp(38));
        ap.topMargin = dp(8);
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

    private void refresh(Catalog.Program p) {
        Button action = actions.get(p.id);
        TextView state = status.get(p.id);
        if (action == null || state == null) return;
        if (running.containsKey(p.id) || Catalog.active(p.id)) {
            action.setText(R.string.work_pause);
            state.setVisibility(View.VISIBLE);
            long[] at = Catalog.progressOf(p.id);
            if (at != null && at[1] > 0) {
                bars.get(p.id).setVisibility(View.VISIBLE);
                bars.get(p.id).setProgress((int) (1000 * at[0] / at[1]));
                state.setText(Language.latin(getString(R.string.store_downloading,
                        (int) (at[0] >> 20), (int) Math.max(1, at[1] >> 20))));
            }
            return;
        }
        if (store.has(p)) {
            action.setText(R.string.store_open);
            state.setText(R.string.store_installed);
        } else if (store.downloaded(p)) {
            action.setText(R.string.store_install);
            state.setText(R.string.download_library_ready);
        } else if (store.partial(p) > 0) {
            action.setText(R.string.store_resume);
            state.setText(Language.latin(getString(R.string.store_paused, (int) (store.partial(p) >> 20))));
        } else {
            action.setText(R.string.store_install);
            state.setText("");
        }
        boolean showState = state.getText().length() > 0;
        state.setVisibility(showState ? View.VISIBLE : View.GONE);
        bars.get(p.id).setVisibility(store.partial(p) > 0 && !store.has(p) ? View.VISIBLE : View.GONE);
        if (store.partial(p) > 0 && p.mb > 0)
            bars.get(p.id).setProgress((int) Math.min(1000, 1000 * store.partial(p) / (p.mb * 1048576L)));
    }

    private void tap(Catalog.Program p) {
        Catalog busy = running.get(p.id);
        if (busy != null) { busy.cancel(); return; }
        if (Catalog.active(p.id)) { Catalog.cancelActive(p.id); return; }
        if (store.has(p)) {
            String exe = store.openPath(p);
            if (exe != null) { startActivity(ProgramActivity.starter(this, exe)); return; }
        }
        VioletDialog.show(this, p.name, Language.latin(p.mb > 0 ? getString(R.string.program_about, p.host(), p.mb, p.needs) : getString(R.string.store_about_plain, p.host())),
                getString(store.partial(p) > 0 ? R.string.store_resume : R.string.store_install),
                () -> begin(p), getString(R.string.cancel));
    }

    private void begin(Catalog.Program p) {
        Catalog job = new Catalog(this, Session.get(this).kernel.root());
        running.put(p.id, job);
        bars.get(p.id).setVisibility(View.VISIBLE);
        bars.get(p.id).setProgress(0);
        status.get(p.id).setVisibility(View.VISIBLE);
        status.get(p.id).setText(R.string.program_loading);
        refresh(p);
        job.download(p, new Catalog.Listener() {
            @Override public void progress(Catalog.Program x, long done, long all) {
                main.post(() -> {
                    ProgressBar bar = bars.get(x.id);
                    TextView state = status.get(x.id);
                    if (bar == null || state == null) return;
                    bar.setVisibility(View.VISIBLE);
                    if (all > 0) bar.setProgress((int) (1000 * done / all));
                    state.setText(Language.latin(getString(R.string.store_downloading,
                            (int) (done >> 20), (int) Math.max(1, (all > 0 ? all : x.mb * 1048576L) >> 20))));
                });
            }
            @Override public void downloaded(Catalog.Program x, String line) {
                main.post(() -> {
                    running.remove(x.id);
                    installed = Session.get(StoreActivity.this).kernel.installed();
                    refresh(x);
                    if (installed) {
                        startActivity(ProgramActivity.starter(StoreActivity.this,
                                "C:\\Windows\\System32\\cmd.exe\t/c\t" + line));
                    } else {
                        status.get(x.id).setVisibility(View.VISIBLE);
                        status.get(x.id).setText(R.string.download_library_ready);
                        Toast.makeText(StoreActivity.this, R.string.download_library_ready,
                                Toast.LENGTH_LONG).show();
                    }
                });
            }
            @Override public void failed(Catalog.Program x, String why, boolean kept) {
                main.post(() -> {
                    running.remove(x.id);
                    refresh(x);
                    status.get(x.id).setVisibility(View.VISIBLE);
                    status.get(x.id).setText(kept ? getString(R.string.store_failed) : why);
                    if (!kept) Toast.makeText(StoreActivity.this, why, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private GradientDrawable glass(int corner) {
        return Ui.futureCard(this, Math.min(corner, 18), 0xFF2A6FBF);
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
