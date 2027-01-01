package com.pocketnt.app;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.LinearLayout;
import android.widget.TextView;
/**
 * Professional keyboard resizing shared by the Windows keyboard and the store
 * keyboard. One clear grip pill at the bottom corner showing the live percent:
 * drag right or up to grow, left or down to shrink, double tap to return to
 * 100 percent. The movement previews smoothly by scaling from the bottom centre
 * and commits on release, where the keyboard rebuilds at the true size and the
 * size is saved for the next run. Hard limits keep every key reachable.
 */
final class KeyboardSize {
    static final float MIN = 0.70f, MAX = 1.30f;

    interface Host {
        float scale();
        float maxScale();
        void preview(float scale);
        void commit(float scale);
    }

    private KeyboardSize() { }

    static float clamp(float scale, float max) {
        return Math.max(MIN, Math.min(Math.min(MAX, max), scale));
    }

    static float load(Context ctx, String key) {
        float saved = ctx.getSharedPreferences("app", Context.MODE_PRIVATE).getFloat(key, 1f);
        return Math.max(MIN, Math.min(MAX, saved));
    }

    static void save(Context ctx, String key, float scale) {
        ctx.getSharedPreferences("app", Context.MODE_PRIVATE).edit().putFloat(key, scale).apply();
    }

    /** The grip row: a hint on the start side, the grip pill at the end corner. */
    static View gripRow(Context ctx, Host host) {
        LinearLayout row = new LinearLayout(ctx);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView hint = Ui.text(ctx, 10, Ui.FAINT, false);
        hint.setText("⇲");
        hint.setGravity(Gravity.CENTER);
        row.addView(hint, new LinearLayout.LayoutParams(Ui.dp(ctx, 28), -1));
        row.addView(new View(ctx), new LinearLayout.LayoutParams(0, 1, 1));

        TextView grip = Ui.text(ctx, 12, 0xFFFFFFFF, true);
        grip.setGravity(Gravity.CENTER);
        grip.setContentDescription("Resize keyboard");
        GradientDrawable pill = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{0xFF1677FF, 0xFF0047FF});
        pill.setCornerRadius(Ui.dp(ctx, 999));
        pill.setStroke(Ui.dp(ctx, 1), 0xFF5CC8FF);
        grip.setBackground(pill);
        grip.setElevation(Ui.dp(ctx, Ui.SHADOW));
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(Ui.dp(ctx, 104), Ui.dp(ctx, 30));
        gp.setMargins(Ui.dp(ctx, 4), Ui.dp(ctx, 3), Ui.dp(ctx, 2), Ui.dp(ctx, 2));
        row.addView(grip, gp);
        paint(grip, host.scale());

        int slop = ViewConfiguration.get(ctx).getScaledTouchSlop();
        float[] down = new float[3];       // raw x, raw y, scale at grab
        long[] lastTap = {0};
        boolean[] moved = {false}, atLimit = {false};
        grip.setOnTouchListener((v, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    down[0] = e.getRawX();
                    down[1] = e.getRawY();
                    down[2] = host.scale();
                    moved[0] = false;
                    atLimit[0] = false;
                    v.animate().cancel();
                    v.animate().scaleX(1.06f).scaleY(1.10f).setDuration(70).start();
                    return true;
                case MotionEvent.ACTION_MOVE: {
                    float dx = e.getRawX() - down[0];
                    float dy = e.getRawY() - down[1];
                    if (Math.abs(dx) > slop || Math.abs(dy) > slop) moved[0] = true;
                    if (!moved[0]) return true;
                    float wanted = down[2] + (dx - dy) / Ui.dp(ctx, 360);
                    float next = clamp(wanted, host.maxScale());
                    boolean limited = next != wanted;
                    if (limited && !atLimit[0])
                        v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                    atLimit[0] = limited;
                    paint(grip, next);
                    host.preview(next);
                    return true;
                }
                case MotionEvent.ACTION_UP: {
                    v.animate().scaleX(1f).scaleY(1f).setDuration(180)
                            .setInterpolator(new android.view.animation.OvershootInterpolator(1.8f)).start();
                    long now = System.currentTimeMillis();
                    if (!moved[0] && now - lastTap[0] < 320) {
                        lastTap[0] = 0;
                        paint(grip, 1f);
                        host.commit(clamp(1f, host.maxScale()));
                    } else if (!moved[0]) {
                        lastTap[0] = now;
                        host.preview(host.scale());
                    } else {
                        float dx = e.getRawX() - down[0];
                        float dy = e.getRawY() - down[1];
                        float next = clamp(down[2] + (dx - dy) / Ui.dp(ctx, 360), host.maxScale());
                        v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                        host.commit(next);
                    }
                    return true;
                }
                case MotionEvent.ACTION_CANCEL:
                    v.animate().scaleX(1f).scaleY(1f).setDuration(120).start();
                    paint(grip, host.scale());
                    host.preview(host.scale());
                    return true;
                default:
                    return true;
            }
        });
        return row;
    }

    private static void paint(TextView grip, float scale) {
        grip.setText("↘  " + Math.round(scale * 100) + "%");
    }
}
