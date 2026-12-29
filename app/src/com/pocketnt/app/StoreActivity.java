package com.pocketnt.app;

import android.app.Activity;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.ColorStateList;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.BatteryManager;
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
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * PocketNT Store, rebuilt to the light Arabic reference: white right sidebar,
 * pale blue page, Windows 11 hero banner, category chips, featured row and
 * white program cards with blue download pills. Search, categories and
 * downloads are real.
 */
public final class StoreActivity extends Activity {
    private static final int INK = 0xFF14263F, FAINT = 0xFF5B6B82, BLUE = 0xFF0878E8,
            DEEP_BLUE = 0xFF063A8A, LINE = 0xFFD9E6F5, WHITE = 0xFFFFFFFF;
    private static final String[] CATEGORIES = {"", "media", "browser", "tools", "office",
            "graphics", "dev", "chat", "text", "security", "games", "ai"};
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
    private static String catArabic(String cat) {
        switch (cat) {
            case "browser": return "المتصفح";
            case "office": return "المكتب";
            case "media": return "الصوتيات";
            case "graphics": return "التصميم";
            case "chat": return "المحادثة";
            case "dev": return "المطورين";
            case "text": return "النصوص";
            case "security": return "الحماية";
            case "games": return "الألعاب";
            case "ai": return "الذكاء";
            case "tools": return "الأدوات";
            default: return "الكل";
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
    private ScrollView contentScroll;
    private int limit = 10;
    private final Runnable refill = this::fill;
    private String category = "";
    private Programs store;
    private boolean installed;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Language.followPhone(this);
        File root = Session.get(this).kernel.root();
        installed = Session.get(this).kernel.installed();
        if (state != null) category = state.getString("category", "");
        store = new Programs(this, root);
        getWindow().setDecorFitsSystemWindows(false);
        getWindow().setStatusBarColor(0xFFEAF3FF);
        getWindow().setNavigationBarColor(0xFFEAF3FF);
        Older.colourBars(getWindow(), false);

        FrameLayout whole = new FrameLayout(this);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xFFE3EEFD, 0xFFF4F9FF, 0xFFEAF3FF});
        whole.setBackground(bg);

        LinearLayout rootRow = new LinearLayout(this);
        // Arabic RTL: first child sits on the right, exactly like the reference sidebar.
        rootRow.addView(sidebar(), new LinearLayout.LayoutParams(dp(122), -1));
        rootRow.addView(mainColumn(), new LinearLayout.LayoutParams(0, -1, 1));
        whole.addView(rootRow, new FrameLayout.LayoutParams(-1, -1));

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
        FrameLayout.LayoutParams bubbleAt = new FrameLayout.LayoutParams(dp(18), dp(72),
                Gravity.LEFT | Gravity.CENTER_VERTICAL);
        whole.addView(bubble, bubbleAt);
        whole.setOnApplyWindowInsetsListener((v, in) -> {
            Insets i = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(i.left, i.top, i.right, i.bottom);
            return WindowInsets.CONSUMED;
        });
        setContentView(whole);
        Ui.pageIn(rootRow);
        if (state != null && state.getString("search") != null) search.setText(state.getString("search"));
        fill();
        Programs.refresh(this, this::fill);
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("category", category);
        out.putString("search", search == null ? "" : search.getText().toString());
    }

    private LinearLayout sidebar() {
        LinearLayout side = new LinearLayout(this);
        side.setOrientation(LinearLayout.VERTICAL);
        side.setPadding(dp(8), dp(7), dp(8), dp(5));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(WHITE);
        bg.setStroke(dp(1), LINE);
        side.setBackground(bg);
        side.setElevation(dp(3));

        LinearLayout brand = new LinearLayout(this);
        brand.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout brandWords = new LinearLayout(this);
        brandWords.setOrientation(LinearLayout.VERTICAL);
        TextView name = text(15, INK, true);
        name.setText("PocketNT");
        brandWords.addView(name);
        TextView sub = text(10, INK, true);
        sub.setText("متجر برامج ويندوز");
        brandWords.addView(sub);
        TextView pill = text(9, BLUE, true);
        pill.setText("لأندرويد");
        pill.setGravity(Gravity.CENTER);
        pill.setPadding(dp(8), dp(1), dp(8), dp(1));
        GradientDrawable pillBg = new GradientDrawable();
        pillBg.setColor(0xFFE3F0FE); pillBg.setCornerRadius(dp(999));
        pill.setBackground(pillBg);
        LinearLayout.LayoutParams pillP = new LinearLayout.LayoutParams(-2, -2);
        pillP.gravity = Gravity.START;
        pillP.topMargin = dp(2);
        brandWords.addView(pill, pillP);
        brand.addView(brandWords, new LinearLayout.LayoutParams(0, -2, 1));
        ImageView mark = new ImageView(this);
        mark.setImageResource(R.drawable.ic_plump_windows);
        brand.addView(mark, new LinearLayout.LayoutParams(dp(28), dp(28)));
        side.addView(brand);

        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.VERTICAL);
        nav.setPadding(0, dp(6), 0, 0);
        nav.addView(sideItem("⌂", "الرئيسية", true, null, v -> { category = ""; limit = 10; recreate(); }));
        nav.addView(sideItem("▦", "كل البرامج", false, null, v -> { category = ""; limit = 30; fill(); scrollToGrid(); }));
        nav.addView(sideItem("▤", "الفئات", false, null, v -> contentScroll.smoothScrollTo(0, 0)));
        nav.addView(sideItem("★", "المميزة", false, null, v -> contentScroll.smoothScrollTo(0, dp(120))));
        nav.addView(sideItem("⬇", "التحميلات", false, "3",
                v -> startActivity(new Intent(this, DownloadCenterActivity.class))));
        nav.addView(sideItem("↻", "التحديثات", false, "•", v -> {
            Programs.refresh(this, this::fill);
            Toast.makeText(this, R.string.store_more, Toast.LENGTH_SHORT).show();
        }));
        nav.addView(sideItem("♡", "المفضلة", false, null, v ->
                VioletDialog.show(this, "المفضلة", getString(R.string.store_none),
                        getString(R.string.close), null, null)));
        nav.addView(sideItem("ⓘ", "حول PocketNT", false, null, v ->
                VioletDialog.show(this, "PocketNT",
                        Language.latin(getString(R.string.store_subtitle, Programs.all(this).size())),
                        getString(R.string.close), null, null)));
        side.addView(nav);

        LinearLayout promo = new LinearLayout(this);
        promo.setOrientation(LinearLayout.VERTICAL);
        promo.setGravity(Gravity.CENTER);
        promo.setPadding(dp(8), dp(7), dp(8), dp(7));
        GradientDrawable promoBg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF9CC8F5, 0xFF5B9BE8, 0xFF2B6FD6});
        promoBg.setCornerRadius(dp(16));
        promo.setBackground(promoBg);
        promo.setElevation(dp(3));
        ImageView promoPanes = new ImageView(this);
        promoPanes.setImageResource(R.drawable.ic_plump_windows);
        promo.addView(promoPanes, new LinearLayout.LayoutParams(dp(14), dp(14)));
        TextView promoText = text(9, WHITE, true);
        promoText.setSingleLine();
        promoText.setText("شغّل برامج ويندوز على أندرويد");
        promoText.setGravity(Gravity.CENTER);
        promoText.setPadding(0, dp(3), 0, dp(5));
        promo.addView(promoText);
        Button discover = whitePill("‹  اكتشف المزيد");
        discover.setOnClickListener(v -> { Ui.press(v); startActivity(new Intent(this, DownloadCenterActivity.class)); });
        promo.addView(discover, new LinearLayout.LayoutParams(-1, dp(20)));
        LinearLayout.LayoutParams promoP = new LinearLayout.LayoutParams(-1, -2);
        promoP.topMargin = dp(5);
        side.addView(promo, promoP);

        side.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1));
        side.addView(sideItem("⚙", "الإعدادات", false, null,
                v -> startActivity(new Intent(this, MainActivity.class))));
        LinearLayout user = new LinearLayout(this);
        user.setGravity(Gravity.CENTER_VERTICAL);
        user.setPadding(0, dp(6), 0, 0);
        LinearLayout userWords = new LinearLayout(this);
        userWords.setOrientation(LinearLayout.VERTICAL);
        TextView guest = text(11, INK, true);
        guest.setText("زائر");
        userWords.addView(guest);
        TextView free = text(10, FAINT, false);
        free.setText("حساب مجاني");
        userWords.addView(free);
        user.addView(userWords, new LinearLayout.LayoutParams(0, -2, 1));
        TextView avatar = text(16, WHITE, true);
        avatar.setText("◉");
        avatar.setGravity(Gravity.CENTER);
        GradientDrawable av = new GradientDrawable();
        av.setShape(GradientDrawable.OVAL);
        av.setColor(0xFF9CC8F5);
        avatar.setBackground(av);
        user.addView(avatar, new LinearLayout.LayoutParams(dp(28), dp(28)));
        side.addView(user);
        return side;
    }

    private LinearLayout sideItem(String glyph, String label, boolean active, String badge,
                                  View.OnClickListener tap) {
        LinearLayout item = new LinearLayout(this);
        item.setGravity(Gravity.CENTER_VERTICAL);
        item.setPadding(dp(8), dp(3), dp(8), dp(3));
        if (active) {
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(0xFFDCEBFD);
            bg.setCornerRadius(dp(10));
            item.setBackground(new RippleDrawable(ColorStateList.valueOf(0x330878E8), bg, bg));
        } else {
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(0x00000000);
            bg.setCornerRadius(dp(10));
            item.setBackground(new RippleDrawable(ColorStateList.valueOf(0x220878E8), bg, bg));
        }
        if (badge != null) {
            TextView b = text(10, WHITE, true);
            b.setText(badge);
            b.setGravity(Gravity.CENTER);
            b.setPadding(dp(6), 0, dp(6), 0);
            GradientDrawable bb = new GradientDrawable();
            bb.setColor(badge.equals("•") ? 0xFFE53935 : BLUE);
            bb.setCornerRadius(dp(999));
            b.setBackground(bb);
            item.addView(b);
        }
        TextView name = text(10, active ? BLUE : INK, active);
        name.setSingleLine();
        name.setText(label);
        name.setPadding(dp(4), 0, dp(4), 0);
        item.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
        TextView icon = text(15, active ? BLUE : 0xFF33506E, true);
        icon.setText(glyph);
        icon.setGravity(Gravity.CENTER);
        item.addView(icon, new LinearLayout.LayoutParams(dp(18), dp(18)));
        item.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(20)));
        item.setOnClickListener(v -> { Ui.press(item); tap.onClick(v); });
        return item;
    }

    private LinearLayout mainColumn() {
        LinearLayout mainCol = new LinearLayout(this);
        mainCol.setOrientation(LinearLayout.VERTICAL);
        mainCol.setPadding(dp(12), dp(6), dp(12), dp(3));
        mainCol.addView(topBar());

        contentScroll = new ScrollView(this);
        contentScroll.setVerticalScrollBarEnabled(false);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.addView(hero(), new LinearLayout.LayoutParams(-1, -2));
        content.addView(chipsRow(), new LinearLayout.LayoutParams(-1, -2));
        content.addView(featuredSection(), new LinearLayout.LayoutParams(-1, -2));
        content.addView(latestHead(), new LinearLayout.LayoutParams(-1, -2));
        grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        content.addView(grid, new LinearLayout.LayoutParams(-1, -2));
        contentScroll.addView(content);
        mainCol.addView(contentScroll, new LinearLayout.LayoutParams(-1, 0, 1));
        mainCol.addView(footer());
        return mainCol;
    }

    private LinearLayout topBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        // Search pill on the right of the main area, round tools on the left.
        LinearLayout box = new LinearLayout(this);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setPadding(dp(14), 0, dp(14), 0);
        GradientDrawable boxBg = new GradientDrawable();
        boxBg.setColor(WHITE);
        boxBg.setCornerRadius(dp(999));
        boxBg.setStroke(dp(1), LINE);
        box.setBackground(boxBg);
        box.setElevation(dp(2));
        ImageView lens = new ImageView(this);
        lens.setImageResource(R.drawable.ic_search);
        lens.setImageTintList(ColorStateList.valueOf(FAINT));
        box.addView(lens, new LinearLayout.LayoutParams(dp(17), dp(17)));
        search = new EditText(this);
        search.setHint("ابحث عن برنامج، لعبة، أداة نظام...");
        search.setTextColor(INK);
        search.setHintTextColor(FAINT);
        search.setTextSize(12);
        search.setTypeface(getResources().getFont(R.font.cairo));
        search.setBackground(null);
        search.setSingleLine();
        search.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI
                | android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        search.setShowSoftInputOnFocus(false);
        search.setOnClickListener(v -> showKeyboard(true));
        search.setOnFocusChangeListener((v, has) -> { if (has) showKeyboard(true); });
        search.setPadding(dp(8), 0, dp(8), 0);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) {
                limit = 10;
                main.removeCallbacks(refill);
                main.postDelayed(refill, 140);
            }
        });
        box.addView(search, new LinearLayout.LayoutParams(0, -1, 1));
        TextView ctrlK = text(10, BLUE, true);
        ctrlK.setText("Ctrl + K");
        ctrlK.setPadding(dp(8), dp(2), dp(8), dp(2));
        GradientDrawable ck = new GradientDrawable();
        ck.setColor(0xFFE3F0FE); ck.setCornerRadius(dp(7));
        ctrlK.setBackground(ck);
        box.addView(ctrlK);
        TextView mic = text(14, BLUE, true);
        mic.setText("◉");
        mic.setPadding(dp(10), 0, 0, 0);
        box.addView(mic);
        bar.addView(box, new LinearLayout.LayoutParams(dp(272), dp(33)));
        bar.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
        bar.addView(toolPill("العربية  ⌄", v -> Toast.makeText(this, "العربية", Toast.LENGTH_SHORT).show()));
        bar.addView(toolCircle("☾", v -> startActivity(new Intent(this, DownloadCenterActivity.class))));
        bar.addView(toolCircle("⬇", v -> startActivity(new Intent(this, DownloadCenterActivity.class))));
        bar.addView(toolCircle("◍", v -> Toast.makeText(this, R.string.store_none, Toast.LENGTH_SHORT).show()));
        return bar;
    }

    private Button toolCircle(String glyph, View.OnClickListener tap) {
        Button b = new Button(this);
        b.setText(glyph);
        b.setAllCaps(false);
        b.setTextSize(14);
        b.setTextColor(INK);
        b.setTypeface(getResources().getFont(R.font.cairo), Typeface.BOLD);
        b.setPadding(0, 0, 0, 0);
        GradientDrawable g = new GradientDrawable();
        g.setColor(WHITE);
        g.setCornerRadius(dp(12));
        g.setStroke(dp(1), LINE);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x330878E8), g, g));
        b.setElevation(dp(2));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(33), dp(33));
        p.setMarginStart(dp(6));
        b.setLayoutParams(p);
        b.setOnClickListener(v -> { Ui.press(b); tap.onClick(v); });
        return b;
    }

    private Button toolPill(String label, View.OnClickListener tap) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(12);
        b.setTextColor(INK);
        b.setTypeface(getResources().getFont(R.font.cairo), Typeface.BOLD);
        b.setPadding(dp(12), 0, dp(12), 0);
        GradientDrawable g = new GradientDrawable();
        g.setColor(WHITE);
        g.setCornerRadius(dp(12));
        g.setStroke(dp(1), LINE);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x330878E8), g, g));
        b.setElevation(dp(2));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, dp(36));
        p.setMarginStart(dp(8));
        b.setLayoutParams(p);
        b.setOnClickListener(v -> { Ui.press(b); tap.onClick(v); });
        return b;
    }

    private LinearLayout hero() {
        LinearLayout hero = new LinearLayout(this);
        hero.setGravity(Gravity.CENTER_VERTICAL);
        hero.setPadding(0, dp(7), 0, dp(2));
        LinearLayout words = new LinearLayout(this);
        words.setOrientation(LinearLayout.VERTICAL);
        TextView title = text(21, 0xFF10233F, true);
        title.setSingleLine();
        title.setText("تصفح برامج ويندوز");
        words.addView(title);
        TextView sub = text(10, FAINT, false);
        sub.setText("حمّل، ثبّت وشغّل أفضل برامج الكمبيوتر على جهازك الأندرويد");
        sub.setPadding(0, dp(4), 0, 0);
        words.addView(sub);
        hero.addView(words, new LinearLayout.LayoutParams(0, -2, 1));

        LinearLayout banner = new LinearLayout(this);
        banner.setGravity(Gravity.CENTER_VERTICAL);
        banner.setPadding(dp(12), dp(7), dp(12), dp(7));
        GradientDrawable bannerBg = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{0xFF041E4E, 0xFF063A8A, 0xFF0B6FE0});
        bannerBg.setCornerRadius(dp(16));
        banner.setBackground(bannerBg);
        banner.setElevation(dp(4));
        LinearLayout bannerWords = new LinearLayout(this);
        bannerWords.setOrientation(LinearLayout.VERTICAL);
        LinearLayout winRow = new LinearLayout(this);
        winRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView winTitle = text(16, WHITE, true);
        winTitle.setText("Windows 11");
        winRow.addView(winTitle);
        ImageView panes = new ImageView(this);
        panes.setImageResource(R.drawable.ic_plump_windows);
        LinearLayout.LayoutParams panesP = new LinearLayout.LayoutParams(dp(20), dp(20));
        panesP.setMarginStart(dp(10));
        winRow.addView(panes, panesP);
        bannerWords.addView(winRow);
        TextView bannerSub = text(12, WHITE, true);
        bannerSub.setText("الإصدار الأحدث جاهز الآن");
        bannerWords.addView(bannerSub);
        TextView bannerMeta = text(10, 0xFFCFE4FF, false);
        bannerMeta.setText("أداء أسرع  •  توافق كامل  •  تحديث مجاني");
        bannerWords.addView(bannerMeta);
        Button now = whitePill("تحميل الآن  ⬇");
        now.setOnClickListener(v -> { Ui.press(v); startActivity(new Intent(this, DownloadCenterActivity.class)); });
        LinearLayout.LayoutParams nowP = new LinearLayout.LayoutParams(-2, dp(24));
        nowP.topMargin = dp(4);
        nowP.gravity = Gravity.START;
        bannerWords.addView(now, nowP);
        banner.addView(bannerWords, new LinearLayout.LayoutParams(0, -2, 1));
        ImageView laptop = new ImageView(this);
        laptop.setImageResource(R.drawable.ic_plump_windows);
        laptop.setAlpha(0.9f);
        banner.addView(laptop, new LinearLayout.LayoutParams(dp(50), dp(50)));
        LinearLayout.LayoutParams bannerP = new LinearLayout.LayoutParams(dp(258), -2);
        bannerP.setMarginStart(dp(12));
        hero.addView(banner, bannerP);
        Ui.enter(banner, 0);
        Ui.enter(words, 1);
        return hero;
    }

    private Button whitePill(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(12);
        b.setTextColor(DEEP_BLUE);
        b.setTypeface(getResources().getFont(R.font.cairo), Typeface.BOLD);
        b.setPadding(dp(14), 0, dp(14), 0);
        GradientDrawable g = new GradientDrawable();
        g.setColor(WHITE);
        g.setCornerRadius(dp(999));
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x330878E8), g, g));
        return b;
    }

    private HorizontalScrollView chipsRow() {
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        LinearLayout cats = new LinearLayout(this);
        cats.setPadding(dp(2), dp(5), dp(2), dp(2));
        for (String c : CATEGORIES) cats.addView(chip(c));
        scroll.addView(cats);
        return scroll;
    }

    private View chip(String cat) {
        LinearLayout t = new LinearLayout(this);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setPadding(dp(9), dp(5), dp(9), dp(5));
        boolean on = cat.equals(category);
        GradientDrawable g = new GradientDrawable();
        g.setColor(on ? BLUE : WHITE);
        g.setCornerRadius(dp(11));
        g.setStroke(dp(1), on ? BLUE : LINE);
        t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x330878E8), g, g));
        t.setElevation(dp(2));
        ImageView icon = new ImageView(this);
        String iconName = "ic_cat_" + (cat.isEmpty() ? "all" : cat);
        int res = getResources().getIdentifier(iconName, "drawable", getPackageName());
        if (res != 0) icon.setImageResource(res);
        icon.setImageTintList(ColorStateList.valueOf(on ? WHITE : BLUE));
        t.addView(icon, new LinearLayout.LayoutParams(dp(16), dp(16)));
        TextView label = text(11, on ? WHITE : INK, true);
        label.setText(cat.isEmpty() ? "الكل" : catArabic(cat));
        label.setPadding(dp(7), 0, 0, 0);
        t.addView(label);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, dp(29));
        p.setMarginEnd(dp(8));
        t.setLayoutParams(p);
        t.setOnClickListener(v -> { Ui.press(t); category = cat; limit = 10; recreate(); });
        return t;
    }

    private LinearLayout featuredSection() {
        LinearLayout section = new LinearLayout(this);
        section.setOrientation(LinearLayout.VERTICAL);
        section.setPadding(0, dp(4), 0, 0);
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = text(14, INK, true);
        title.setText("تطبيقات مميزة");
        head.addView(title);
        head.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
        TextView all = text(12, BLUE, true);
        all.setText("عرض الكل  ‹");
        all.setOnClickListener(v -> { limit = 30; fill(); scrollToGrid(); });
        head.addView(all);
        section.addView(head);
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        LinearLayout row = new LinearLayout(this);
        row.setPadding(dp(2), dp(4), dp(2), dp(1));
        String[] featured = {"LibreOffice", "Visual Studio Code", "VLC", "7-Zip",
                "Google Chrome", "Steam", "Spotify", "Discord"};
        for (int i = 0; i < featured.length; i++) {
            String name = featured[i];
            LinearLayout tileCol = new LinearLayout(this);
            tileCol.setOrientation(LinearLayout.VERTICAL);
            tileCol.setGravity(Gravity.CENTER);
            ImageView tile = new ImageView(this);
            tile.setContentDescription(name);
            tile.setScaleType(ImageView.ScaleType.FIT_CENTER);
            tile.setPadding(dp(7), dp(7), dp(7), dp(7));
            GradientDrawable fg = new GradientDrawable();
            fg.setColor(WHITE); fg.setCornerRadius(dp(15)); fg.setStroke(dp(1), LINE);
            tile.setBackground(new RippleDrawable(ColorStateList.valueOf(0x330878E8), fg, fg));
            tile.setElevation(dp(3));
            Programs.Program fp = findProgram(name);
            if (fp != null) setProgramIcon(tile, fp);
            else tile.setImageBitmap(StoreIcons.generated(name));
            tileCol.addView(tile, new LinearLayout.LayoutParams(dp(40), dp(40)));
            TextView label = text(10, INK, false);
            label.setText(name.equals("LibreOffice") ? "Microsoft Office"
                    : name.equals("Visual Studio Code") ? "VS Code"
                    : name.equals("Google Chrome") ? "Chrome" : name);
            label.setGravity(Gravity.CENTER);
            label.setSingleLine();
            label.setPadding(0, dp(4), 0, 0);
            tileCol.addView(label, new LinearLayout.LayoutParams(dp(72), -2));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(76), -2);
            p.setMarginEnd(dp(4));
            tileCol.setLayoutParams(p);
            tileCol.setOnClickListener(v -> {
                Ui.press(tile);
                search.setText(name);
                search.setSelection(name.length());
            });
            Ui.enter(tileCol, i);
            row.addView(tileCol);
        }
        scroll.addView(row);
        section.addView(scroll);
        return section;
    }

    private Programs.Program findProgram(String name) {
        for (Programs.Program p : Programs.all(this)) if (p.name.equals(name)) return p;
        return null;
    }

    private void setProgramIcon(ImageView view, Programs.Program p) {
        view.setImageBitmap(StoreIcons.generated(p.name));
        if (!p.iconName.isEmpty()) {
            int res = getResources().getIdentifier(p.iconName, "drawable", getPackageName());
            if (res != 0) { view.setImageResource(res); return; }
        }
        StoreIcons.load(this, p.domain, view);
    }

    private LinearLayout latestHead() {
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(0, dp(5), 0, dp(1));
        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        TextView title = text(14, INK, true);
        title.setText("أحدث البرامج");
        titleCol.addView(title);
        View underline = new View(this);
        underline.setBackgroundColor(BLUE);
        LinearLayout.LayoutParams up = new LinearLayout.LayoutParams(dp(34), dp(3));
        up.gravity = Gravity.START;
        up.topMargin = dp(2);
        titleCol.addView(underline, up);
        head.addView(titleCol, new LinearLayout.LayoutParams(dp(112), -2));
        head.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
        Button sort = toolPill("الأحدث  ⌄", v -> { limit = 10; fill(); });
        head.addView(sort, new LinearLayout.LayoutParams(-2, dp(30)));
        TextView all = text(12, BLUE, true);
        all.setText("عرض الكل  ‹");
        all.setPadding(dp(12), 0, 0, 0);
        all.setOnClickListener(v -> { limit = 30; fill(); });
        head.addView(all);
        return head;
    }

    private void scrollToGrid() {
        if (contentScroll != null) contentScroll.post(() ->
                contentScroll.smoothScrollTo(0, dp(330)));
    }

    private void fill() {
        if (grid == null) return;
        String want = search.getText().toString().trim().toLowerCase(Locale.ROOT);
        List<Programs.Program> shown = new ArrayList<>();
        for (Programs.Program p : Programs.all(this)) {
            if (!category.isEmpty() && !p.cat.equals(category)) continue;
            String hay = (p.name + " " + p.what + " " + p.whatAr + " " + p.cat + " " + p.arch
                    + " " + p.id + " " + p.winget + " " + p.domain).toLowerCase(Locale.ROOT);
            if (want.isEmpty() || hay.contains(want)) shown.add(p);
        }
        List<String> featuredNames = java.util.Arrays.asList("Adobe Photoshop", "Microsoft Word",
                "VLC", "Visual Studio Code", "7-Zip", "Google Chrome", "Steam", "Blender",
                "Telegram", "Firefox", "Spotify", "Discord", "Git", "LibreOffice", "Notepad++");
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
            TextView none = text(14, FAINT, false);
            none.setText(R.string.store_none);
            none.setGravity(Gravity.CENTER);
            none.setPadding(0, dp(30), 0, dp(30));
            grid.addView(none);
            return;
        }
        int mainWidth = getResources().getConfiguration().screenWidthDp - 122 - 24;
        int columns = mainWidth >= 430 ? 5 : mainWidth >= 340 ? 4 : 3;
        int count = Math.min(shown.size(), limit);
        for (int i = 0; i < count; i += columns) {
            LinearLayout row = new LinearLayout(this);
            for (int j = i; j < Math.min(count, i + columns); j++) {
                View card = card(shown.get(j));
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(88), 1);
                p.setMargins(dp(4), dp(4), dp(4), dp(4));
                row.addView(card, p);
                if (j < 10) Ui.enter(card, j);
            }
            for (int j = Math.min(count, i + columns); j < i + columns; j++)
                row.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
            grid.addView(row);
        }
        if (shown.size() > count) {
            Button more = new Button(this);
            more.setText(Language.latin(getString(R.string.store_more) + "  (" + (shown.size() - count) + ")"));
            more.setTypeface(getResources().getFont(R.font.cairo), Typeface.BOLD);
            more.setTextColor(WHITE);
            more.setTextSize(13);
            more.setAllCaps(false);
            GradientDrawable pill = new GradientDrawable();
            pill.setColor(BLUE);
            pill.setCornerRadius(dp(999));
            more.setBackground(new RippleDrawable(ColorStateList.valueOf(0x55FFFFFF), pill, pill));
            LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(dp(280), dp(38));
            mp.gravity = Gravity.CENTER_HORIZONTAL;
            mp.topMargin = dp(8); mp.bottomMargin = dp(12);
            more.setLayoutParams(mp);
            more.setOnClickListener(v -> { limit += 20; fill(); });
            grid.addView(more);
        }
    }

    private View card(Programs.Program p) {
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setPadding(dp(8), dp(6), dp(8), dp(6));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(WHITE);
        bg.setCornerRadius(dp(14));
        bg.setStroke(dp(1), LINE);
        v.setBackground(bg);
        v.setElevation(dp(2));

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout names = new LinearLayout(this);
        names.setOrientation(LinearLayout.VERTICAL);
        TextView name = text(11, INK, true);
        name.setText(p.name.equals("Google Chrome") ? "Chrome"
                : p.name.equals("Visual Studio Code") ? "VS Code" : p.name);
        name.setSingleLine();
        names.addView(name);
        TextView what = text(10, FAINT, false);
        what.setText(catArabic(p.cat));
        what.setSingleLine();
        names.addView(what);
        top.addView(names, new LinearLayout.LayoutParams(0, -2, 1));
        ImageView badge = new ImageView(this);
        setProgramIcon(badge, p);
        badge.setContentDescription(p.name);
        badge.setScaleType(ImageView.ScaleType.FIT_CENTER);
        badge.setPadding(dp(4), dp(4), dp(4), dp(4));
        top.addView(badge, new LinearLayout.LayoutParams(dp(26), dp(26)));
        v.addView(top);

        TextView meta = text(8, FAINT, false);
        meta.setSingleLine();
        meta.setText(Language.latin("★  " + p.arch + (p.mb > 0 ? "  •  " + p.mb + " MB" : "")));
        meta.setPadding(0, dp(3), 0, 0);
        v.addView(meta);

        ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(1000);
        bar.setProgressTintList(ColorStateList.valueOf(BLUE));
        bar.setProgressBackgroundTintList(ColorStateList.valueOf(LINE));
        bar.setVisibility(View.GONE);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, dp(6));
        bp.topMargin = dp(4);
        v.addView(bar, bp);
        bars.put(p.id, bar);

        TextView state = text(10, FAINT, false);
        state.setSingleLine();
        v.addView(state);
        status.put(p.id, state);

        Button action = new Button(this);
        action.setTypeface(getResources().getFont(R.font.cairo), Typeface.BOLD);
        action.setTextColor(WHITE);
        action.setTextSize(12);
        action.setAllCaps(false);
        action.setPadding(dp(12), 0, dp(12), 0);
        action.setMinHeight(0);
        action.setMinimumHeight(0);
        GradientDrawable pill = new GradientDrawable();
        pill.setColor(BLUE);
        pill.setCornerRadius(dp(999));
        action.setBackground(new RippleDrawable(ColorStateList.valueOf(0x55FFFFFF), pill, pill));
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(dp(66), dp(21));
        ap.gravity = Gravity.LEFT;
        ap.topMargin = dp(3);
        v.addView(action, ap);
        actions.put(p.id, action);
        action.setOnClickListener(x -> { Ui.press(x); tap(p); });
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
        if (!installed) {
            action.setText("⬇  تحميل");
            state.setVisibility(View.GONE);
        } else if (store.has(p)) {
            action.setText(R.string.store_open);
            state.setVisibility(View.VISIBLE);
            state.setText(R.string.store_installed);
        } else if (store.partial(p) > 0) {
            action.setText(R.string.store_resume);
            state.setVisibility(View.VISIBLE);
            state.setText(Language.latin(getString(R.string.store_paused, (int) (store.partial(p) >> 20))));
        } else {
            action.setText("⬇  تحميل");
            state.setVisibility(View.GONE);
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
        VioletDialog.show(this, p.name,
                Language.latin(p.mb > 0 ? getString(R.string.program_about, p.host(), p.mb, p.needs)
                        : getString(R.string.store_about_plain, p.host())),
                getString(store.partial(p) > 0 ? R.string.store_resume : R.string.store_install),
                () -> begin(p), getString(R.string.cancel));
    }

    private void begin(Programs.Program p) {
        Programs job = new Programs(this, Session.get(this).kernel.root());
        running.put(p.id, job);
        bars.get(p.id).setVisibility(View.VISIBLE);
        bars.get(p.id).setProgress(0);
        status.get(p.id).setVisibility(View.VISIBLE);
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

    private LinearLayout footer() {
        LinearLayout foot = new LinearLayout(this);
        foot.setGravity(Gravity.CENTER_VERTICAL);
        foot.setPadding(0, dp(4), 0, 0);
        TextView version = text(10, FAINT, false);
        String v = "";
        try { v = getPackageManager().getPackageInfo(getPackageName(), 0).versionName; }
        catch (Exception ignored) { }
        version.setText("PocketNT Store v" + v + "  ●");
        foot.addView(version);
        TextView compat = text(10, FAINT, false);
        compat.setText("متوافق مع Windows 10  •  يعمل على Android 10+");
        compat.setGravity(Gravity.CENTER);
        foot.addView(compat, new LinearLayout.LayoutParams(0, -2, 1));
        // Pagination like the reference, wired to how many cards are shown.
        LinearLayout pages = new LinearLayout(this);
        pages.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        int[] limits = {10, 20, 30};
        for (int i = 0; i < 3; i++) {
            int pageLimit = limits[i];
            Button page = new Button(this);
            page.setText(String.valueOf(i + 1));
            page.setAllCaps(false);
            page.setTextSize(11);
            page.setTypeface(getResources().getFont(R.font.cairo), Typeface.BOLD);
            page.setPadding(0, 0, 0, 0);
            boolean active = limit == pageLimit;
            page.setTextColor(active ? WHITE : FAINT);
            GradientDrawable g = new GradientDrawable();
            g.setColor(active ? BLUE : WHITE);
            g.setCornerRadius(dp(7));
            g.setStroke(dp(1), LINE);
            page.setBackground(new RippleDrawable(ColorStateList.valueOf(0x330878E8), g, g));
            LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(dp(24), dp(22));
            pp.setMargins(dp(2), 0, dp(2), 0);
            page.setLayoutParams(pp);
            page.setOnClickListener(x -> { limit = pageLimit; recreate(); });
            pages.addView(page);
        }
        foot.addView(pages);
        TextView clock = text(10, FAINT, false);
        clock.setText("   " + batteryPercent() + "%   "
                + new SimpleDateFormat("HH:mm", Locale.US).format(new Date()));
        foot.addView(clock);
        return foot;
    }

    private int batteryPercent() {
        try {
            Intent i = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (i != null) {
                int level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                int scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                if (level >= 0 && scale > 0) return level * 100 / scale;
            }
        } catch (Exception ignored) { }
        return 100;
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

    @Override public void onBackPressed() {
        if (keyboard != null && keyboard.getVisibility() == View.VISIBLE) { showKeyboard(false); return; }
        if (search != null && search.getText().length() > 0) { search.setText(""); return; }
        if (!category.isEmpty()) { category = ""; limit = 10; recreate(); return; }
        finish();
    }

    private TextView text(int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setTypeface(getResources().getFont(R.font.cairo), bold ? Typeface.BOLD : Typeface.NORMAL);
        t.setTextSize(sp);
        t.setTextColor(color);
        return t;
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
}
