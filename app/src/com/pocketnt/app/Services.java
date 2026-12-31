package com.pocketnt.app;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;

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
        final int start;  // registry Start value while on: 2 automatic, 3 when wanted

        Feature(String id, int name, int about, boolean on, String... services) {
            this(id, name, about, on, 3, services);
        }

        Feature(String id, int name, int about, boolean on, int start, String... services) {
            this.id = id;
            this.name = name;
            this.about = about;
            this.on = on;
            this.start = start;
            this.services = services;
        }
    }

    private static final Feature[] ALL = {
        new Feature("speed", R.string.feature_speed, R.string.feature_speed_about, true, 2, "XtaCache"),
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

    /** For the kernel's POCKETNT_SERVICES: 2 automatic, 3 starts when it is wanted, 4 never. */
    static String setting(Context ctx) {
        StringBuilder s = new StringBuilder();
        for (Feature f : ALL)
            for (String one : f.services) s.append(s.length() == 0 ? "" : ",").append(one).append(on(ctx, f) ? "=" + f.start : "=4");
        return s.toString();
    }

    static void show(MainActivity a) {
        CharSequence[] names = new CharSequence[ALL.length];
        boolean[] now = new boolean[ALL.length], before = new boolean[ALL.length];
        for (int i = 0; i < ALL.length; i++) {
            names[i] = MainActivity.twoLines(a.getString(ALL[i].name), a.getString(ALL[i].about));
            now[i] = before[i] = on(a, ALL[i]);
        }
        new AlertDialog.Builder(a).setTitle(R.string.bar_features)
                .setMultiChoiceItems(names, now, (d, i, on) -> now[i] = on)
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
        new AlertDialog.Builder(a).setMessage(R.string.features_restart)
                .setPositiveButton(R.string.drive_restart, (d, w) -> a.restart())
                .setNegativeButton(R.string.later, null).show();
    }
}
