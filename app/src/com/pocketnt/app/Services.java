package com.pocketnt.app;


import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * What Windows does beside running programs, by what it is good for. Each choice stands for the services of Windows it
 * needs. One that is on starts when a program asks for it; one that is off never does, which saves memory. Here is only
 * what was seen to work.
 */
final class Services {
    private static final class Feature {
        final String id;
        final int name, about;
        final boolean on;  // unless the user chose otherwise
        final String[] services;

        Feature(String id, int name, int about, boolean on, String... services) {
            this.id = id;
            this.name = name;
            this.about = about;
            this.on = on;
            this.services = services;
        }
    }

    private static final Feature[] ALL = {
        new Feature("install", R.string.feature_install, R.string.feature_install_about, true, "msiserver", "VSS", "swprv"),
        new Feature("packages", R.string.feature_packages, R.string.feature_packages_about, true, "AppXSvc", "ClipSVC", "InstallService", "LicenseManager"),
        new Feature("look", R.string.feature_look, R.string.feature_look_about, true, "Themes"),
        new Feature("health", R.string.feature_health, R.string.feature_health_about, true, "Winmgmt", "EventLog"),
        new Feature("devices", R.string.feature_devices, R.string.feature_devices_about, false, "fdPHost", "SSDPSRV"),
        new Feature("reports", R.string.feature_reports, R.string.feature_reports_about, false, "WerSvc"),
        new Feature("place", R.string.feature_place, R.string.feature_place_about, false, "lfsvc", "PhoneSvc"),
        new Feature("fingerprint", R.string.feature_fingerprint, R.string.feature_fingerprint_about, false, "WbioSrvc"),
    };

    private Services() { }

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences("app", Context.MODE_PRIVATE);
    }

    private static boolean on(Context ctx, Feature f) {
        return prefs(ctx).getBoolean("feature " + f.id, f.on);
    }

    /** For the kernel's POCKETNT_SERVICES: 3 starts when it is wanted, 4 never. */
    static String setting(Context ctx) {
        StringBuilder s = new StringBuilder();
        for (Feature f : ALL)
            for (String one : f.services) s.append(s.length() == 0 ? "" : ",").append(one).append(on(ctx, f) ? "=3" : "=4");
        return s.toString();
    }

    private static final String[] GLYPHS = {"\u2B07", "\u25A6", "\u2726", "\u2764", "\u2318", "\u26A0", "\u2316", "\u2733"};

    static void show(MainActivity a) {
        boolean[] now = new boolean[ALL.length], before = new boolean[ALL.length];
        for (int i = 0; i < ALL.length; i++) now[i] = before[i] = on(a, ALL[i]);
        LinearLayout rows = new LinearLayout(a);
        rows.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < ALL.length; i++) {
            final int at = i;
            LinearLayout row = new LinearLayout(a);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(Ui.dp(a, Ui.CARD_PAD), Ui.dp(a, Ui.HALF), Ui.dp(a, Ui.CARD_PAD), Ui.dp(a, Ui.HALF));
            GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    new int[] {0xF21C2D4A, 0xF20D1B30});
            bg.setCornerRadius(Ui.dp(a, Ui.RADIUS));
            bg.setStroke(Ui.dp(a, 1), Ui.accentFor(i));
            row.setBackground(Ui.ripple(bg));
            row.setElevation(Ui.dp(a, Ui.SHADOW));
            TextView icon = Ui.text(a, 16, 0xFFFFFFFF, true);
            icon.setText(GLYPHS[i % GLYPHS.length]);
            icon.setGravity(Gravity.CENTER);
            GradientDrawable tile = new GradientDrawable();
            tile.setColor(Ui.accentFor(i));
            tile.setCornerRadius(Ui.dp(a, Ui.RADIUS));
            icon.setBackground(tile);
            row.addView(icon, new LinearLayout.LayoutParams(Ui.dp(a, 40), Ui.dp(a, 40)));
            LinearLayout words = new LinearLayout(a);
            words.setOrientation(LinearLayout.VERTICAL);
            words.setPadding(Ui.dp(a, Ui.GAP), 0, Ui.dp(a, Ui.GAP), 0);
            TextView name = Ui.text(a, 14, Ui.INK, true);
            name.setText(ALL[i].name);
            words.addView(name);
            TextView about = Ui.text(a, 11, Ui.FAINT, false);
            about.setText(ALL[i].about);
            words.addView(about);
            row.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
            TextView toggle = Ui.text(a, 13, 0xFFFFFFFF, true);
            toggle.setGravity(Gravity.CENTER);
            Runnable paint = () -> {
                toggle.setText(now[at] ? "\u2713" : "\u2014");
                GradientDrawable g = new GradientDrawable();
                g.setColor(now[at] ? Ui.BLUE : 0xFF2A3A4F);
                g.setCornerRadius(Ui.dp(a, 999));
                toggle.setBackground(g);
            };
            paint.run();
            row.addView(toggle, new LinearLayout.LayoutParams(Ui.dp(a, 44), Ui.dp(a, 28)));
            row.setOnClickListener(v -> { now[at] = !now[at]; paint.run(); Ui.press(row); });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
            p.bottomMargin = Ui.dp(a, Ui.HALF);
            rows.addView(row, p);
        }
        ScrollView scroll = new ScrollView(a);
        scroll.addView(rows);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(-1, (int) (a.getResources().getDisplayMetrics().heightPixels * 0.55f)));
        new CardDialog.Builder(a).setTitle(R.string.bar_features)
                .setView(scroll)
                .setNeutralButton(R.string.features_usual, (d, w) -> {
                    boolean[] usual = new boolean[ALL.length];
                    for (int i = 0; i < ALL.length; i++) usual[i] = ALL[i].on;
                    keep(a, before, usual);
                })
                .setPositiveButton(R.string.features_keep, (d, w) -> keep(a, before, now))
                .setNegativeButton(R.string.cancel, null).show();
    }

    private static void keep(MainActivity a, boolean[] before, boolean[] now) {
        if (java.util.Arrays.equals(before, now)) return;
        SharedPreferences.Editor e = prefs(a).edit();
        for (int i = 0; i < ALL.length; i++) e.putBoolean("feature " + ALL[i].id, now[i]);
        e.apply();
        new CardDialog.Builder(a).setMessage(R.string.features_restart)
                .setPositiveButton(R.string.drive_restart, (d, w) -> a.restart())
                .setNegativeButton(R.string.later, null).show();
    }
}
