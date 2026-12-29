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
 * The PocketNT store: a landscape page of its own, distinct from the original app's dialogs.
 * Search, categories, official ARM64 and x64 downloads, progress with cancel and resume,
 * then installation inside Windows. Browsing works before Windows is installed; installing
 * waits for it, and says so instead of pretending.
 */
public final class StoreActivity extends Activity {
    private static final int INK = 0xFFFFFFFF, FAINT = 0xFFB8B8B8, VIOLET = 0xFFDFFF00, PINK = 0xFFDFFF00;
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
    private StoreKeyboard keyboard;
    private KeyboardBubble bubble;
    private TextView subtitle;
    private int limit = 60;
    private final Runnable refill = this::fill;
    private String category = "";
    private Programs store;
    private boolean installed;
    private LinearLayout chrome;
    private boolean chromeHidden;
    private int lastScrollY;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        Language.followPhone(this);
        File root = Session.get(this).kernel.root();
        installed = Session.get(this).kernel.installed();
        if (state != null) category = state.getString("category", "");
        store = new Programs(this, root);
        getWindow().setDecorFitsSystemWindows(false);
        Ui.bars(this);

        FrameLayout whole = new FrameLayout(this);
        whole.setBackground(Ui.ground());
        whole.addView(new AuroraView(this), new FrameLayout.LayoutParams(-1, -1));

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(14), dp(8), dp(14), dp(8));

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView backBtn = text(18, INK, true);
        backBtn.setText("\u2039");
        backBtn.setGravity(Gravity.CENTER);
        backBtn.setContentDescription(getString(R.string.back));
        GradientDrawable backBg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] {0xFF2B2B2B, 0xFF232323});
        backBg.setCornerRadius(dp(20)); backBg.setStroke(dp(1), 0xFF3A3A3A);
        backBtn.setBackground(new RippleDrawable(ColorStateList.valueOf(0x55FFFFFF), backBg, backBg));
        backBtn.setOnClickListener(v -> onBackPressed());
        LinearLayout.LayoutParams backP = new LinearLayout.LayoutParams(dp(40), dp(40));
        backP.setMarginEnd(dp(8));
        head.addView(backBtn, backP);
        ImageView mark = new ImageView(this);
        mark.setImageResource(R.drawable.ic_plump_windows);
        head.addView(mark, new LinearLayout.LayoutParams(dp(32), dp(32)));
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(dp(12), 0, dp(12), 0);
        TextView title = text(19, INK, true);
        title.setText(R.string.store_title); title.setSingleLine();
        titles.addView(title);
        subtitle = text(11, FAINT, false);
        subtitle.setText(Language.latin(installed ? getString(R.string.store_subtitle, Programs.all(this).size()) : getString(R.string.store_need_windows)));
        titles.addView(subtitle);
        head.addView(titles, new LinearLayout.LayoutParams(0, -2, 1)); subtitle.setSingleLine();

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
        search.setShowSoftInputOnFocus(false);
        search.setOnClickListener(v -> showKeyboard(true));
        search.setOnFocusChangeListener((v, has) -> { if (has) showKeyboard(true); });
        search.setPadding(dp(10), 0, 0, 0);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { limit = 60; main.removeCallbacks(refill); main.postDelayed(refill, 140); }
        });
        box.addView(search, new LinearLayout.LayoutParams(0, -1, 1));
        TextView clearBtn = text(14, FAINT, true);
        clearBtn.setText("\u2715");
        clearBtn.setGravity(Gravity.CENTER);
        clearBtn.setPadding(dp(6), dp(6), dp(2), dp(6));
        clearBtn.setOnClickListener(v -> search.setText(""));
        box.addView(clearBtn);
        head.addView(box, new LinearLayout.LayoutParams(dp(205), dp(40)));
        Button downloads = new Button(this);
        downloads.setText(R.string.download_center);
        downloads.setAllCaps(false);
        downloads.setTextSize(13);
        downloads.setTextColor(0xFF141414);
        downloads.setTypeface(getResources().getFont(R.font.cairo), Typeface.BOLD);
        GradientDrawable downloadsBg = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[] {0xFFDFFF00, 0xFFDFFF00});
        downloadsBg.setCornerRadius(dp(999));
        downloads.setBackground(new RippleDrawable(ColorStateList.valueOf(0x55FFFFFF), downloadsBg, downloadsBg));
        downloads.setOnClickListener(v -> startActivity(new Intent(this, DownloadCenterActivity.class)));
        LinearLayout.LayoutParams downloadsP = new LinearLayout.LayoutParams(dp(104), dp(40));
        downloadsP.setMarginStart(dp(8));
        head.addView(downloads, downloadsP);
        page.addView(head);

        chrome = new LinearLayout(this);
        chrome.setOrientation(LinearLayout.VERTICAL);
        HorizontalScrollView catsScroll = new HorizontalScrollView(this);
        catsScroll.setHorizontalScrollBarEnabled(false);
        catsScroll.setHorizontalFadingEdgeEnabled(false);
        catsScroll.setFadingEdgeLength(dp(28));
        catsScroll.setClipToPadding(false);
        LinearLayout cats = new LinearLayout(this);
        cats.setPadding(dp(2), dp(8), dp(2), dp(4));
        for (String c : CATEGORIES) cats.addView(chip(c));
        catsScroll.addView(cats);
        chrome.addView(catsScroll);

        // Banner: the four panes are the PocketNT mark, deep indigo is the night desktop.
        LinearLayout banner = new LinearLayout(this);
        banner.setGravity(Gravity.CENTER_VERTICAL);
        banner.setPadding(dp(14), dp(5), dp(14), dp(5));
        GradientDrawable bannerBg = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[] {0xFFDFFF00, 0xFFDFFF00});
        bannerBg.setCornerRadius(dp(24));
        bannerBg.setStroke(dp(1), 0xFFDFFF00);
        banner.setBackground(bannerBg);
        banner.setElevation(dp(4));
        ImageView bannerMark = new ImageView(this);
        bannerMark.setImageResource(R.drawable.ic_plump_windows);
        banner.addView(bannerMark, new LinearLayout.LayoutParams(dp(34), dp(34)));
        LinearLayout bannerWords = new LinearLayout(this);
        bannerWords.setOrientation(LinearLayout.VERTICAL);
        bannerWords.setPadding(dp(10), 0, dp(10), 0);
        TextView bannerTitle = text(14, 0xFF141414, true);
        bannerTitle.setSingleLine();
        bannerTitle.setText(Language.latin(getString(R.string.store_subtitle, Programs.all(this).size())));
        bannerWords.addView(bannerTitle);
        TextView bannerSub = text(11, 0xFF27300F, false);
        bannerSub.setSingleLine();
        bannerSub.setText(getString(R.string.store_official, "winget"));
        bannerWords.addView(bannerSub);
        banner.addView(bannerWords, new LinearLayout.LayoutParams(0, -2, 1));
        HorizontalScrollView featuredScroll = new HorizontalScrollView(this);
        featuredScroll.setHorizontalScrollBarEnabled(false);
        featuredScroll.setHorizontalFadingEdgeEnabled(false);
        LinearLayout featuredRow = new LinearLayout(this);
        featuredRow.setPadding(dp(2), dp(6), dp(2), dp(2));
        String[] featured = {"Google Chrome", "Visual Studio Code", "VLC", "Steam", "Telegram", "Blender", "Firefox", "Spotify", "Discord", "Git"};
        for (String name : featured) {
            ImageView tile = new ImageView(this);
            tile.setContentDescription(name);
            tile.setScaleType(ImageView.ScaleType.FIT_CENTER);
            tile.setPadding(dp(7), dp(7), dp(7), dp(7));
            GradientDrawable fg = new GradientDrawable();
            fg.setColor(0xFFFFFFFF); fg.setCornerRadius(dp(14)); fg.setStroke(dp(1), 0xFF3A3A3A);
            tile.setBackground(new RippleDrawable(ColorStateList.valueOf(0x44DFFF00), fg, fg));
            String bundled = "store_" + name.toLowerCase(java.util.Locale.ROOT).replace(" ", "").replace("visualstudiocode", "vscode").replace("googlechrome", "chrome");
            int bundledRes = getResources().getIdentifier(bundled, "drawable", getPackageName());
            if (bundledRes != 0) tile.setImageResource(bundledRes);
            Programs.Program fp0 = null;
            for (Programs.Program candidate : Programs.all(this)) if (candidate.name.equals(name)) { fp0 = candidate; break; }
            if (fp0 != null && !fp0.iconName.isEmpty()) {
                int res = getResources().getIdentifier(fp0.iconName, "drawable", getPackageName());
                if (res != 0) tile.setImageResource(res); else tile.setImageBitmap(StoreIcons.generated(name));
            } else if (bundledRes == 0 && fp0 != null) { tile.setImageBitmap(StoreIcons.generated(name)); StoreIcons.load(this, fp0.domain, tile); }
            else if (bundledRes == 0) tile.setImageBitmap(StoreIcons.generated(name));
            LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(dp(40), dp(40));
            fp.setMarginStart(dp(7));
            tile.setLayoutParams(fp);
            tile.setOnClickListener(v -> { search.setText(name); search.setSelection(name.length()); });
            featuredRow.addView(tile);
        }
        LinearLayout.LayoutParams bannerP = new LinearLayout.LayoutParams(-1, -2);
        bannerP.topMargin = dp(6);
        chrome.addView(banner, bannerP);
        featuredScroll.addView(featuredRow);
        chrome.addView(featuredScroll);
        page.addView(chrome);

        ScrollView scroll = new ScrollView(this);
        scroll.setSmoothScrollingEnabled(true);
        scroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        scroll.setVerticalScrollBarEnabled(true);
        scroll.setScrollbarFadingEnabled(false);
        scroll.setScrollBarStyle(View.SCROLLBARS_INSIDE_OVERLAY);
        GradientDrawable thumb = new GradientDrawable();
        thumb.setColor(0xFFDFFF00); thumb.setCornerRadius(dp(4));
        scroll.setVerticalScrollbarThumbDrawable(thumb);
        GradientDrawable track = new GradientDrawable();
        track.setColor(0x22000000); track.setCornerRadius(dp(4));
        scroll.setVerticalScrollbarTrackDrawable(track);
        scroll.setOnScrollChangeListener((v, x, y, ox, oy) -> {
            boolean hide = y > dp(90);
            boolean show = y < dp(24);
            if ((hide && !chromeHidden) || (show && chromeHidden)) {
                chromeHidden = hide;
                chrome.animate().cancel();
                if (hide) chrome.animate().alpha(0f).translationY(-dp(18)).setDuration(190)
                        .withEndAction(() -> { if (chromeHidden) chrome.setVisibility(View.GONE); }).start();
                else { chrome.setVisibility(View.VISIBLE); chrome.setAlpha(0f); chrome.setTranslationY(-dp(18));
                    chrome.animate().alpha(1f).translationY(0f).setDuration(230)
                    .setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f)).start(); }
            }
            lastScrollY = y;
        });
        grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setPadding(0, dp(6), dp(8), dp(16));
        scroll.addView(grid);
        page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        page.addView(bottomNav());
        whole.addView(page, new FrameLayout.LayoutParams(-1, -1));
        boolean arabic = "ar".equals(getResources().getConfiguration().getLocales().get(0).getLanguage());
        keyboard = new StoreKeyboard(this, arabic, new StoreKeyboard.Listener() {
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
        whole.addView(keyboard, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        bubble = new KeyboardBubble(this, () -> showKeyboard(keyboard.getVisibility() != View.VISIBLE));
        bubble.setContentDescription(getString(R.string.store_keyboard));
        FrameLayout.LayoutParams bubbleAt = new FrameLayout.LayoutParams(dp(22), dp(88), Gravity.LEFT | Gravity.CENTER_VERTICAL);
        bubbleAt.setMargins(0, dp(6), dp(6), dp(6));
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
        Programs.refresh(this, this::fill);
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("category", category);
        out.putString("search", search == null ? "" : search.getText().toString());
    }

    private LinearLayout bottomNav() {
        LinearLayout nav = new LinearLayout(this);
        nav.setGravity(Gravity.CENTER);
        nav.setPadding(0, dp(4), 0, 0);
        String[][] items = {{"\u2302", getString(R.string.nav_home)}, {"\u2193", getString(R.string.download_center)},
                {"\u25a6", getString(R.string.download_open_store)}, {"\u25a4", getString(R.string.apps_title)},
                {"\u2699", getString(R.string.nav_settings)}};
        for (int i = 0; i < items.length; i++) {
            boolean active = i == 2;
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);
            TextView circle = text(16, active ? 0xFF141414 : INK, true);
            circle.setText(items[i][0]);
            circle.setGravity(Gravity.CENTER);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(active ? VIOLET : 0xFF2B2B2B);
            g.setStroke(dp(1), active ? VIOLET : 0xFF3A3A3A);
            circle.setBackground(new RippleDrawable(ColorStateList.valueOf(0x55DFFF00), g, g));
            item.addView(circle, new LinearLayout.LayoutParams(dp(34), dp(34)));
            TextView label = text(9, active ? VIOLET : FAINT, active);
            label.setText(items[i][1]);
            label.setGravity(Gravity.CENTER);
            item.addView(label);
            int index = i;
            item.setOnClickListener(v -> {
                Ui.press(circle);
                if (index == 0) finish();
                else if (index == 1) startActivity(new Intent(this, DownloadCenterActivity.class));
                else if (index == 3) startActivity(new Intent(this, AppsActivity.class));
                else if (index == 4) startActivity(new Intent(this, MainActivity.class));
            });
            nav.addView(item, new LinearLayout.LayoutParams(dp(82), -2));
        }
        return nav;
    }

    private View chip(String cat) {
        LinearLayout t = new LinearLayout(this);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setPadding(dp(11), dp(6), dp(13), dp(6));
        boolean on = cat.equals(category);
        GradientDrawable g = new GradientDrawable();
        g.setColor(on ? VIOLET : 0xFF2B2B2B);
        g.setCornerRadius(dp(20));
        g.setStroke(dp(1), on ? VIOLET : 0xFF3A3A3A);
        t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x44DFFF00), g, g));
        ImageView icon = new ImageView(this);
        String iconName = "ic_cat_" + (cat.isEmpty() ? "all" : cat);
        int res = getResources().getIdentifier(iconName, "drawable", getPackageName());
        if (res != 0) icon.setImageResource(res);
        icon.setImageTintList(ColorStateList.valueOf(on ? 0xFF141414 : 0xFFDFFF00));
        t.addView(icon, new LinearLayout.LayoutParams(dp(17), dp(17)));
        TextView label = text(12, on ? 0xFF141414 : INK, true);
        label.setText(cat.isEmpty() ? R.string.store_all : catString(cat));
        label.setPadding(dp(6), 0, 0, 0);
        t.addView(label);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, dp(36));
        p.setMarginEnd(dp(7));
        t.setLayoutParams(p);
        t.setOnClickListener(v -> { category = cat; limit = 60; recreate(); });
        return t;
    }

    private void fill() {
        if (grid == null) return;
        String want = search.getText().toString().trim().toLowerCase(Locale.ROOT);
        List<Programs.Program> shown = new ArrayList<>();
        for (Programs.Program p : Programs.all(this)) {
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
        int columns = getResources().getConfiguration().screenWidthDp >= 1000 ? 4
                : getResources().getConfiguration().screenWidthDp >= 700 ? 3 : 2;
        int count = Math.min(shown.size(), limit);
        if (subtitle != null && installed)
            subtitle.setText(Language.latin(getString(R.string.store_showing, count, shown.size())));
        for (int i = 0; i < count; i += columns) {
            LinearLayout row = new LinearLayout(this);
            for (int j = i; j < Math.min(count, i + columns); j++) {
                View card = card(shown.get(j));
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
                p.setMargins(dp(5), dp(5), dp(5), dp(5));
                row.addView(card, p);
                if (j < 12) Ui.enter(card, j);
            }
            for (int j = Math.min(count, i + columns); j < i + columns; j++)
                row.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
            grid.addView(row);
        }
        if (shown.size() > count) {
            Button more = new Button(this);
            more.setText(Language.latin(getString(R.string.store_more) + "  (" + (shown.size() - count) + ")"));
            more.setTypeface(getResources().getFont(R.font.cairo), Typeface.BOLD);
            more.setTextColor(0xFF141414);
            more.setAllCaps(false);
            GradientDrawable pill = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                    new int[] {VIOLET, 0xFFC6F000});
            pill.setCornerRadius(dp(22));
            more.setBackground(new RippleDrawable(ColorStateList.valueOf(0x55FFFFFF), pill, pill));
            LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(dp(280), dp(42));
            mp.gravity = Gravity.CENTER_HORIZONTAL;
            mp.topMargin = dp(10); mp.bottomMargin = dp(14);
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
        if (!category.isEmpty()) { category = ""; limit = 60; recreate(); return; }
        finish();  // back to the desktop or Start, never out of the app by surprise
    }

    private View card(Programs.Program p) {
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setPadding(dp(12), dp(10), dp(12), dp(10));
        v.setBackground(glass(26));
        v.setElevation(dp(4));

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
        badgeBg.setStroke(dp(1), 0xFF3A3A3A);
        badge.setBackground(badgeBg);
        badge.setElevation(dp(3));
        top.addView(badge, new LinearLayout.LayoutParams(dp(44), dp(44)));
        LinearLayout names = new LinearLayout(this);
        names.setOrientation(LinearLayout.VERTICAL);
        names.setPadding(dp(10), 0, dp(6), 0);
        TextView name = text(14, INK, true);
        name.setText(p.name);
        name.setSingleLine();
        names.addView(name);
        TextView what = text(11, FAINT, false);
        what.setText(getResources().getConfiguration().getLayoutDirection() == View.LAYOUT_DIRECTION_RTL ? p.whatAr : p.what);
        what.setSingleLine();
        names.addView(what);
        TextView meta = text(11, 0xFFDFFF00, true);
        meta.setText(Language.latin(p.arch + (p.mb > 0 ? "  ·  " + getString(R.string.program_size, p.mb) : "")));
        names.addView(meta);
        top.addView(names, new LinearLayout.LayoutParams(0, -2, 1));
        v.addView(top);

        TextView official = text(10, FAINT, false);
        official.setText(getString(R.string.store_official, p.host()));
        official.setPadding(0, dp(6), 0, 0);
        official.setSingleLine();
        v.addView(official);

        ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(1000);
        bar.setProgressTintList(ColorStateList.valueOf(VIOLET));
        bar.setProgressBackgroundTintList(ColorStateList.valueOf(0x33FFFFFF));
        bar.setVisibility(View.GONE);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, dp(8));
        bp.topMargin = dp(10);
        v.addView(bar, bp);
        bars.put(p.id, bar);

        TextView state = text(12, FAINT, false);
        state.setPadding(0, dp(5), 0, 0);
        v.addView(state);
        status.put(p.id, state);

        Button action = new Button(this);
        action.setTypeface(getResources().getFont(R.font.cairo), Typeface.BOLD);
        action.setTextColor(0xFF141414);
        action.setAllCaps(false);
        GradientDrawable pill = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[] {VIOLET, 0xFFC6F000});
        pill.setCornerRadius(dp(24));
        action.setBackground(new RippleDrawable(ColorStateList.valueOf(0x55FFFFFF), pill, pill));
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(-1, dp(36));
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
            action.setAlpha(1f);
            state.setVisibility(View.GONE);
        } else if (store.has(p)) {
            action.setText(R.string.store_open);
            state.setText(R.string.store_installed);
        } else if (store.partial(p) > 0) {
            action.setText(R.string.store_resume);
            state.setText(Language.latin(getString(R.string.store_paused, (int) (store.partial(p) >> 20))));
        } else {
            action.setText(R.string.store_install);
            state.setText(Language.latin(p.mb > 0 ? getString(R.string.program_about, p.host(), p.mb, p.needs) : getString(R.string.store_about_plain, p.host())));
        }
    }

    private void tap(Programs.Program p) {
        Programs busy = running.get(p.id);
        if (busy != null) { busy.cancel(); return; }
        if (!installed) {
            VioletDialog.show(this, p.name, getString(R.string.store_need_windows),
                    getString(R.string.store_go_setup),
                    () -> startActivity(new Intent(this, MainActivity.class)), getString(R.string.close));
            return;
        }
        if (store.has(p)) {
            String exe = store.openPath(p);
            if (exe != null) { startActivity(ProgramActivity.starter(this, exe)); return; }
        }
        VioletDialog.show(this, p.name, Language.latin(p.mb > 0 ? getString(R.string.program_about, p.host(), p.mb, p.needs) : getString(R.string.store_about_plain, p.host())),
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
                    state.setText(Language.latin(getString(R.string.store_downloading,
                            (int) (done >> 20), (int) Math.max(1, (all > 0 ? all : x.mb * 1048576L) >> 20))));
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
                new int[] {0xF22B2B2B, 0xF2242424, 0xF2141A20});
        g.setCornerRadius(dp(corner));
        g.setStroke(dp(1), 0xFF3A3A3A);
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
