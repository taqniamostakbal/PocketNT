package com.pocketnt.app;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Collections;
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
        p.topMargin = Math.max(0, Math.min(max, top));
        setLayoutParams(p);
    }

    private void savePosition() {
        if (!(getParent() instanceof View)) return;
        View parent = (View) getParent();
        if (parent.getHeight() <= 0) return;
        float fraction = (topMargin() + getHeight() / 2f) / parent.getHeight();
        getContext().getSharedPreferences("app", Context.MODE_PRIVATE)
                .edit().putFloat("bubble_y_fraction", fraction).apply();
    }

    /** First layout: restore the saved height on the edge, centre by default. */
    private void restorePosition() {
        if (placed || !(getParent() instanceof View)) return;
        View parent = (View) getParent();
        if (parent.getHeight() <= 0) { post(this::restorePosition); return; }
        placed = true;
        float fraction = getContext().getSharedPreferences("app", Context.MODE_PRIVATE)
                .getFloat("bubble_y_fraction", 0.5f);
        moveTo(Math.round(fraction * parent.getHeight() - getHeight() / 2f));
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        post(this::restorePosition);
    }

    @Override protected void onDetachedFromWindow() {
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
