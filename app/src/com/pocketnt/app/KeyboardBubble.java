package com.pocketnt.app;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Insets;
import android.graphics.Rect;
import android.os.Build;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.Display;
import android.view.ViewConfiguration;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Locale;
/**
 * Side bubble, rebuilt from the root after it stopped answering on the real phone.
 * The old tab was a 22dp sliver glued to the screen edge, inside Android's back
 * gesture strip, with no gesture exclusion, and it was re-centred by every layout
 * so dragging snapped back. Now: a 38dp tab that is easy to hit, system gesture
 * exclusion over its whole area, position kept in the layout margins and saved
 * between runs, separate real actions for the menu button and the keyboard button,
 * and a keyboard button that visibly lights while the keyboard is on.
 * Tap opens, tap the open strip or the chevron closes, drag moves it vertically,
 * untouched it folds away unless the keyboard is on.
 */
final class KeyboardBubble extends FrameLayout {
    static final int CLOSED_W = 38, CLOSED_H = 104, OPEN_W = 66, OPEN_H = 198;
    private final Runnable keyboardAction, menuAction;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final LinearLayout collapsed, expanded;
    private final ImageView keyboardButton;
    private final GradientDrawable keyboardBg;
    private boolean open, keyboardOn, dragging, placed;
    private float downY, startTop;
    private final int slop;
    private final Runnable autoCollapse = () -> { if (!keyboardOn) setOpen(false); };

    // Diagnostic log only (v28): a bounded in-memory event trail for the bubble
    // position, shown in the copyable report. It changes no position, design or
    // behaviour, and holds no personal data: sizes, gravity, margins and the
    // saved fraction only.
    private static final int DIAG_MAX = 80;
    private static final ArrayDeque<String> DIAG = new ArrayDeque<>();
    private static int diagSeq;
    private int lastParentW = -1, lastParentH = -1, lastRotation = -1;

    private void diag(String event, String extra) {
        try {
            Context ctx = getContext();
            View parent = getParent() instanceof View ? (View) getParent() : null;
            FrameLayout.LayoutParams lp = getLayoutParams() instanceof FrameLayout.LayoutParams
                    ? (FrameLayout.LayoutParams) getLayoutParams() : null;
            android.util.DisplayMetrics m = ctx.getResources().getDisplayMetrics();
            int rotation = -1;
            Display d = getDisplay();
            if (d != null) rotation = d.getRotation();
            String line = String.format(Locale.ROOT,
                    "#%d %s activity=%s screen=%dx%d parent=%dx%d bubble=%dx%d measured=%dx%d"
                    + " rotation=%d density=%.3f insets=%s gravity=%s margins=%s x=%.1f y=%.1f open=%b placed=%b %s",
                    ++diagSeq, event, ctx.getClass().getSimpleName(),
                    m.widthPixels, m.heightPixels,
                    parent == null ? -1 : parent.getWidth(), parent == null ? -1 : parent.getHeight(),
                    getWidth(), getHeight(), getMeasuredWidth(), getMeasuredHeight(),
                    rotation, m.density, insetsText(),
                    lp == null ? "none" : gravityText(lp.gravity),
                    lp == null ? "none" : lp.leftMargin + "," + lp.topMargin + "," + lp.rightMargin + "," + lp.bottomMargin,
                    getX(), getY(), open, placed, extra == null ? "" : extra);
            synchronized (DIAG) {
                // A drag fires moveTo many times a second; keep only its latest line.
                if (event.equals("moveTo") && !DIAG.isEmpty() && DIAG.peekLast().contains(" moveTo ")) DIAG.pollLast();
                DIAG.addLast(line);
                while (DIAG.size() > DIAG_MAX) DIAG.pollFirst();
            }
        } catch (RuntimeException ignored) {
            // Diagnostics must never break the bubble.
        }
    }

    private String insetsText() {
        try {
            WindowInsets wi = getRootWindowInsets();
            if (wi == null) return "none";
            if (Build.VERSION.SDK_INT >= 30) {
                Insets bars = wi.getInsets(WindowInsets.Type.systemBars());
                Insets cut = wi.getInsets(WindowInsets.Type.displayCutout());
                Insets gestures = wi.getInsets(WindowInsets.Type.systemGestures());
                return "bars=" + insetsText(bars) + " cutout=" + insetsText(cut) + " gestures=" + insetsText(gestures);
            }
            String out = "system=" + wi.getSystemWindowInsetLeft() + "," + wi.getSystemWindowInsetTop()
                    + "," + wi.getSystemWindowInsetRight() + "," + wi.getSystemWindowInsetBottom();
            if (Build.VERSION.SDK_INT >= 28 && wi.getDisplayCutout() != null) {
                out += " cutout=" + wi.getDisplayCutout().getSafeInsetLeft() + "," + wi.getDisplayCutout().getSafeInsetTop()
                        + "," + wi.getDisplayCutout().getSafeInsetRight() + "," + wi.getDisplayCutout().getSafeInsetBottom();
            }
            return out;
        } catch (RuntimeException e) {
            return "unavailable";
        }
    }

    private static String insetsText(Insets i) {
        return i.left + "," + i.top + "," + i.right + "," + i.bottom;
    }

    private static String gravityText(int g) {
        StringBuilder b = new StringBuilder();
        if ((g & Gravity.LEFT) == Gravity.LEFT) b.append("LEFT");
        if ((g & Gravity.RIGHT) == Gravity.RIGHT) b.append(b.length() > 0 ? "|RIGHT" : "RIGHT");
        if ((g & Gravity.TOP) == Gravity.TOP) b.append(b.length() > 0 ? "|TOP" : "TOP");
        if ((g & Gravity.BOTTOM) == Gravity.BOTTOM) b.append(b.length() > 0 ? "|BOTTOM" : "BOTTOM");
        if (b.length() == 0) b.append("none");
        return b + "(" + g + ")";
    }

    /** The bubble diagnostic section for the copyable report. */
    static String diagnostics(Context ctx) {
        StringBuilder b = new StringBuilder();
        float saved = ctx.getSharedPreferences("app", Context.MODE_PRIVATE)
                .getFloat("bubble_y_fraction", 0.5f);
        b.append("version=").append(Updates.version(ctx))
                .append(" saved bubble_y_fraction=").append(String.format(Locale.ROOT, "%.4f", saved)).append('\n');
        synchronized (DIAG) {
            if (DIAG.isEmpty()) b.append("(no bubble events recorded in this run)\n");
            for (String line : DIAG) b.append(line).append('\n');
        }
        return b.toString();
    }

    KeyboardBubble(Context ctx, Runnable keyboardAction, Runnable menuAction) {
        super(ctx);
        this.keyboardAction = keyboardAction;
        this.menuAction = menuAction;
        slop = ViewConfiguration.get(ctx).getScaledTouchSlop();
        setContentDescription(ctx.getString(R.string.bar_keyboard));
        setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        setElevation(dp(Ui.SHADOW));
        setClickable(true);
        setFocusable(true);

        collapsed = new LinearLayout(ctx);
        collapsed.setOrientation(LinearLayout.VERTICAL);
        collapsed.setGravity(Gravity.CENTER);
        collapsed.setBackground(tabBg(0xF2172334));
        collapsed.addView(icon(R.drawable.ic_controls, 18));
        TextView chev = Ui.text(ctx, 20, 0xFF5CC8FF, true);
        chev.setText("›");
        chev.setGravity(Gravity.CENTER);
        collapsed.addView(chev, new LinearLayout.LayoutParams(-1, dp(34)));
        collapsed.addView(icon(R.drawable.ic_keyboard, 18));
        addView(collapsed, new FrameLayout.LayoutParams(-1, -1));

        expanded = new LinearLayout(ctx);
        expanded.setOrientation(LinearLayout.VERTICAL);
        expanded.setGravity(Gravity.CENTER_HORIZONTAL);
        expanded.setBackground(tabBg(0xF2121E2E));
        expanded.setPadding(dp(7), dp(4), dp(7), dp(8));
        expanded.setVisibility(GONE);
        TextView close = Ui.text(ctx, 24, 0xFF5CC8FF, true);
        close.setText("‹");
        close.setGravity(Gravity.CENTER);
        close.setContentDescription("Close");
        close.setOnClickListener(v -> setOpen(false));
        expanded.addView(close, new LinearLayout.LayoutParams(-1, dp(40)));

        ImageView controls = icon(R.drawable.ic_controls, 50);
        controls.setPadding(dp(12), dp(12), dp(12), dp(12));
        controls.setContentDescription("Menu");
        GradientDrawable box = new GradientDrawable();
        box.setColor(0xFF172334);
        box.setCornerRadius(dp(14));
        box.setStroke(dp(1), 0xFF2A3A4F);
        controls.setBackground(box);
        controls.setOnClickListener(v -> {
            performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            setOpen(false);
            menuAction.run();
        });
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(dp(50), dp(50));
        cp.topMargin = dp(6);
        expanded.addView(controls, cp);

        keyboardButton = icon(R.drawable.ic_keyboard, 50);
        keyboardButton.setPadding(dp(12), dp(12), dp(12), dp(12));
        keyboardButton.setContentDescription(ctx.getString(R.string.bar_keyboard));
        keyboardBg = new GradientDrawable();
        keyboardBg.setShape(GradientDrawable.OVAL);
        keyboardBg.setStroke(dp(1), 0xFF2A3A4F);
        keyboardButton.setBackground(keyboardBg);
        paintKeyboardButton();
        keyboardButton.setOnClickListener(v -> {
            performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            touch();
            keyboardAction.run();
        });
        LinearLayout.LayoutParams kp = new LinearLayout.LayoutParams(dp(50), dp(50));
        kp.topMargin = dp(12);
        expanded.addView(keyboardButton, kp);
        addView(expanded, new FrameLayout.LayoutParams(-1, -1));

        // The edge belongs to the bubble while the finger is on it, not to the
        // system back gesture that used to swallow every tap.
        addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (getParent() instanceof View) {
                View parent = (View) getParent();
                Display d = getDisplay();
                int rotation = d == null ? -1 : d.getRotation();
                if (parent.getWidth() != lastParentW || parent.getHeight() != lastParentH || rotation != lastRotation) {
                    boolean rotated = lastRotation != -1 && rotation != lastRotation;
                    lastParentW = parent.getWidth();
                    lastParentH = parent.getHeight();
                    lastRotation = rotation;
                    diag(rotated ? "layout-after-rotation" : "layout",
                            "bounds=" + l + "," + t + "," + r + "," + b);
                }
            }
            setSystemGestureExclusionRects(
                    Collections.singletonList(new Rect(0, 0, r - l, b - t)));
            // Turning the phone must never leave the bubble off the edge.
            if (getParent() instanceof View) {
                int max = Math.max(0, ((View) getParent()).getHeight() - (b - t));
                if (topMargin() > max) post(() -> moveTo(max));
            }
        });

        setOnTouchListener((v, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downY = e.getRawY();
                    startTop = topMargin();
                    dragging = false;
                    animate().cancel();
                    animate().scaleX(0.96f).scaleY(0.98f).setDuration(60).start();
                    touch();
                    return true;
                case MotionEvent.ACTION_MOVE: {
                    float dy = e.getRawY() - downY;
                    if (Math.abs(dy) > slop) dragging = true;
                    if (dragging) moveTo(Math.round(startTop + dy));
                    return true;
                }
                case MotionEvent.ACTION_UP:
                    animate().scaleX(1f).scaleY(1f).setDuration(160)
                            .setInterpolator(new android.view.animation.OvershootInterpolator(1.6f)).start();
                    if (dragging) savePosition();
                    else {
                        performClick();
                        performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                        setOpen(!open);
                    }
                    touch();
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    animate().scaleX(1f).scaleY(1f).setDuration(120).start();
                    dragging = false;
                    touch();
                    return true;
                default:
                    return true;
            }
        });
    }

    private ImageView icon(int res, int size) {
        ImageView i = new ImageView(getContext());
        i.setImageResource(res);
        i.setImageTintList(ColorStateList.valueOf(0xFFFFFFFF));
        i.setLayoutParams(new LinearLayout.LayoutParams(dp(size), dp(size)));
        return i;
    }

    private GradientDrawable tabBg(int color) {
        GradientDrawable g = new GradientDrawable();
        float r = dp(16);
        g.setCornerRadii(new float[]{0, 0, r, r, r, r, 0, 0});
        g.setColor(color);
        g.setStroke(dp(1), 0xFF2A6FBF);
        return g;
    }

    private int dp(int v) { return Ui.dp(getContext(), v); }

    private int topMargin() {
        FrameLayout.LayoutParams p = (FrameLayout.LayoutParams) getLayoutParams();
        return p == null ? getTop() : p.topMargin;
    }

    /** Position lives in the margins, so relayouts never snap the bubble back. */
    private void moveTo(int top) {
        if (!(getParent() instanceof View)) return;
        View parent = (View) getParent();
        int max = Math.max(0, parent.getHeight() - getHeight());
        FrameLayout.LayoutParams p = (FrameLayout.LayoutParams) getLayoutParams();
        if (p == null) return;
        p.gravity = Gravity.LEFT | Gravity.TOP;
        int clamped = Math.max(0, Math.min(max, top));
        p.topMargin = clamped;
        setLayoutParams(p);
        diag("moveTo", "requestedTop=" + top + " maxTop=" + max + " topMargin=" + clamped
                + " clamp=" + (clamped != top));
    }

    private void savePosition() {
        if (!(getParent() instanceof View)) return;
        View parent = (View) getParent();
        if (parent.getHeight() <= 0) return;
        float fraction = (topMargin() + getHeight() / 2f) / parent.getHeight();
        getContext().getSharedPreferences("app", Context.MODE_PRIVATE)
                .edit().putFloat("bubble_y_fraction", fraction).apply();
        diag("savePosition", "bubble_y_fraction written="
                + String.format(Locale.ROOT, "%.4f", fraction));
    }

    /** First layout: restore the saved height on the edge, centre by default. */
    private void restorePosition() {
        if (placed || !(getParent() instanceof View)) return;
        View parent = (View) getParent();
        if (parent.getHeight() <= 0) { post(this::restorePosition); return; }
        placed = true;
        float fraction = getContext().getSharedPreferences("app", Context.MODE_PRIVATE)
                .getFloat("bubble_y_fraction", 0.5f);
        int target = Math.round(fraction * parent.getHeight() - getHeight() / 2f);
        diag("restorePosition", "bubble_y_fraction read="
                + String.format(Locale.ROOT, "%.4f", fraction) + " targetTop=" + target);
        moveTo(target);
        diag("restored", "topMargin=" + topMargin());
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        diag("attach", "restoreScheduled=true");
        post(this::restorePosition);
    }

    @Override public void onConfigurationChanged(android.content.res.Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        diag("configurationChanged", "orientation=" + newConfig.orientation);
    }

    @Override protected void onDetachedFromWindow() {
        diag("detach", "");
        handler.removeCallbacks(autoCollapse);
        super.onDetachedFromWindow();
    }

    private void touch() {
        handler.removeCallbacks(autoCollapse);
        if (open && !keyboardOn) handler.postDelayed(autoCollapse, 6000);
    }

    void setOpen(boolean on) {
        if (open == on) { touch(); return; }
        open = on;
        handler.removeCallbacks(autoCollapse);
        int oldH = getHeight() > 0 ? getHeight() : dp(CLOSED_H);
        collapsed.setVisibility(on ? GONE : VISIBLE);
        expanded.setVisibility(on ? VISIBLE : GONE);
        FrameLayout.LayoutParams p = (FrameLayout.LayoutParams) getLayoutParams();
        if (p != null) {
            p.width = dp(on ? OPEN_W : CLOSED_W);
            p.height = dp(on ? OPEN_H : CLOSED_H);
            p.gravity = Gravity.LEFT | Gravity.TOP;
            // Keep the centre where the finger left it while it grows or folds.
            p.topMargin = Math.max(0, topMargin() + (oldH - p.height) / 2);
            setLayoutParams(p);
            post(() -> moveTo(topMargin()));
        }
        setAlpha(0.6f);
        animate().alpha(1f).setDuration(180).start();
        diag("setOpen", "open=" + on);
        touch();
    }

    boolean isOpen() { return open; }

    private void paintKeyboardButton() {
        keyboardBg.setColor(keyboardOn ? 0xFF1677FF : 0xFF172334);
        keyboardButton.setImageTintList(ColorStateList.valueOf(0xFFFFFFFF));
    }

    void setKeyboardOn(boolean on) {
        keyboardOn = on;
        paintKeyboardButton();
        if (on) setOpen(true);
        else touch();
    }

    @Override public boolean performClick() { super.performClick(); return true; }
}
