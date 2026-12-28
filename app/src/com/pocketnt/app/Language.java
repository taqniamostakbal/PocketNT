package com.pocketnt.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.LocaleConfig;
import android.app.LocaleManager;
import android.content.Context;
import android.content.res.Resources;
import android.content.res.Configuration;
import android.os.Build;
import android.os.LocaleList;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.TreeMap;

/**
 * The language of the app, which need not be the phone's, nor that of Windows. Android keeps the choice and has the same
 * one in its settings, from Android 13 on; before, the app follows the phone.
 */
final class Language {
    private Language() { }

    static boolean canChoose() {
        return Build.VERSION.SDK_INT >= 33;
    }

    /** The phone's own first language, even if Android has an old language stored for this app alone. */
    static Locale phone(Activity a) {
        if (canChoose()) {
            LocaleList system = a.getSystemService(LocaleManager.class).getSystemLocales();
            if (!system.isEmpty()) return system.get(0);
        }
        return Resources.getSystem().getConfiguration().getLocales().get(0);
    }

    private static Locale supported(Activity a, Locale want) {
        LocaleList known = new LocaleConfig(a).getSupportedLocales();
        for (int i = 0; known != null && i < known.size(); i++)
            if (known.get(i).getLanguage().equals(want.getLanguage())) return known.get(i);
        return null;
    }

    /**
     * Follow the phone automatically until the user makes an explicit app-language choice here.
     * This repairs installs where Android kept English for PocketNT while the phone itself is Arabic.
     */
    static void followPhone(Activity a) {
        if (!canChoose() || a.getSharedPreferences("app", Context.MODE_PRIVATE)
                .getBoolean("app language chosen", false)) return;
        Locale want = supported(a, phone(a));
        if (want == null) return;
        LocaleList chosen = a.getSystemService(LocaleManager.class).getApplicationLocales();
        if (chosen.isEmpty() || !chosen.get(0).getLanguage().equals(want.getLanguage()))
            a.getSystemService(LocaleManager.class).setApplicationLocales(new LocaleList(western(want)));
    }

    /** Western digits 0 to 9 in every language, so sizes and counts never confuse. */
    static String latin(String s) {
        StringBuilder out = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '\u0660' && c <= '\u0669') c = (char) ('0' + c - '\u0660');
            else if (c >= '\u06F0' && c <= '\u06F9') c = (char) ('0' + c - '\u06F0');
            out.append(c);
        }
        return out.toString();
    }

    private static Locale western(Locale l) {
        return new Locale.Builder().setLocale(l).setUnicodeLocaleKeyword("nu", "latn").build();
    }

    /** Set app and Windows setup to the same language. */
    static void set(Activity a, String language) {
        if (!canChoose()) return;
        Locale want = supported(a, Locale.forLanguageTag(language));
        if (want == null) return;
        a.getSharedPreferences("app", Context.MODE_PRIVATE).edit()
                .putBoolean("app language chosen", true).apply();
        LocaleList chosen = a.getSystemService(LocaleManager.class).getApplicationLocales();
        if (chosen.isEmpty() || !chosen.get(0).getLanguage().equals(want.getLanguage()))
            a.getSystemService(LocaleManager.class).setApplicationLocales(new LocaleList(western(want)));
    }

    /** Asks for one of those in xml/locales_config.xml. */
    static void choose(Activity a) {
        LocaleManager m = a.getSystemService(LocaleManager.class);
        LocaleList known = new LocaleConfig(a).getSupportedLocales(), chosen = m.getApplicationLocales();
        TreeMap<String, Locale> all = new TreeMap<>();  // by their names in themselves; Android has them in no order
        for (int i = 0; known != null && i < known.size(); i++) {
            Configuration c = new Configuration();
            c.setLocales(new LocaleList(known.get(i)));
            all.put(a.createConfigurationContext(c).getString(R.string.language_name), known.get(i));
        }
        List<String> names = new ArrayList<>(all.keySet());
        int now = 0;
        for (int i = 0; i < names.size() && !chosen.isEmpty(); i++)
            if (same(all.get(names.get(i)), chosen.get(0))) now = i + 1;
        names.add(0, a.getString(R.string.language_phone));
        new AlertDialog.Builder(a).setTitle(a.getString(R.string.language_sign, a.getString(R.string.language_app)))
                .setSingleChoiceItems(names.toArray(new String[0]), now, (d, i) -> {
                    d.dismiss();
                    a.getSharedPreferences("app", Context.MODE_PRIVATE).edit()
                            .putBoolean("app language chosen", i != 0).apply();
                    m.setApplicationLocales(i == 0 ? LocaleList.getEmptyLocaleList() : new LocaleList(all.get(names.get(i))));
                })
                .setNegativeButton(R.string.cancel, null).show();
    }

    /** Chinese is two of our languages, one for each way to write it; of the others the country does not matter. */
    private static boolean same(Locale ours, Locale chosen) {
        return ours.getLanguage().equals(chosen.getLanguage())
                && (ours.getScript().isEmpty() || ours.getScript().equals(script(chosen)));
    }

    /** Hant or Hans for Chinese, also where only the country says so. */
    static String script(Locale l) {
        if (!l.getScript().isEmpty() || !l.getLanguage().equals("zh")) return l.getScript();
        return Arrays.asList("TW", "HK", "MO").contains(l.getCountry()) ? "Hant" : "Hans";
    }

    /** What a notification that is there says does not change by itself. */
    static void changed(Context ctx, Session session) {
        if (session.running()) SessionService.start(ctx.getApplicationContext());
    }
}
