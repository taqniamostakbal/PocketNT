package com.pocketnt.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.view.InputDevice;
import android.view.View;

/** One explicit mouse setting is shared by the phone panel and the external Windows view. */
final class MouseCapture {
    // true or false: what the user chose. Not there: automatic, which is for games that hold the mouse and for external displays.
    private static final String PREF = "mouse capture";
    // Until 0.6.1. Its false only meant that the mouse was not captured always.
    private static final String OLD_PREF = "capture";

    static boolean isSetting(String key) {
        return PREF.equals(key) || OLD_PREF.equals(key) || key == null;
    }

    static boolean wanted(Context context, boolean automatic) {
        SharedPreferences prefs = context.getSharedPreferences("app", Context.MODE_PRIVATE);
        if (prefs.contains(PREF)) return prefs.getBoolean(PREF, false);
        return automatic || prefs.getBoolean(OLD_PREF, false);
    }

    /** What is so by itself is not kept as a choice: that leads back to automatic. */
    static void choose(Context context, boolean on, boolean automatic) {
        SharedPreferences.Editor edit = context.getSharedPreferences("app", Context.MODE_PRIVATE).edit().remove(OLD_PREF);
        if (on == automatic) edit.remove(PREF);
        else edit.putBoolean(PREF, on);
        edit.apply();
    }

    static final String SPEED_PREF = "pointer speed";
    static final int MIN_SPEED = 25, MAX_SPEED = 300, DEFAULT_SPEED = 100;

    static int speedPercent(Context context) {
        int percent = context.getSharedPreferences("app", Context.MODE_PRIVATE).getInt(SPEED_PREF, DEFAULT_SPEED);
        return Math.max(MIN_SPEED, Math.min(MAX_SPEED, percent));
    }

    static float speed(Context context) {
        return speedPercent(context) / 100f;
    }

    private MouseCapture() { }

    static boolean hasMouse() {
        for (int id : InputDevice.getDeviceIds()) {
            InputDevice device = InputDevice.getDevice(id);
            if (device != null && !device.isVirtual() && (device.supportsSource(InputDevice.SOURCE_MOUSE)
                    || device.supportsSource(InputDevice.SOURCE_MOUSE_RELATIVE) || device.supportsSource(InputDevice.SOURCE_TOUCHPAD))) return true;
        }
        return false;
    }

    static void match(View view, boolean enabled) {
        if (view == null) return;
        boolean capture = enabled && view.isShown() && view.hasWindowFocus() && hasMouse();
        if (capture && !view.hasPointerCapture()) {
            view.requestFocus();
            // Android 17 can preserve trackpad fingers instead of converting them to a relative mouse.
            if (Build.VERSION.SDK_INT >= 37) { try { View.class.getMethod("requestPointerCapture", int.class).invoke(view, View.class.getField("POINTER_CAPTURE_MODE_ABSOLUTE").getInt(null)); } catch (Exception e) { view.requestPointerCapture(); } }
            else view.requestPointerCapture();
        } else if (!capture && view.hasPointerCapture()) view.releasePointerCapture();
    }
}
