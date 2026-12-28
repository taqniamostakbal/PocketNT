package com.pocketnt.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

/** Floating side bubble like Mudif: tap shows or hides the PC keyboard, drag moves it, release snaps to a side. */
final class KeyboardBubble extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Runnable toggle;
    private final int slop;
    private float downX, downY, startX, startY;
    private boolean dragging, keyboardOn;

    KeyboardBubble(Context ctx, Runnable toggle) {
        super(ctx);
        this.toggle = toggle;
        slop = ViewConfiguration.get(ctx).getScaledTouchSlop();
        setContentDescription(ctx.getString(R.string.bar_keyboard));
        setFocusable(false);
    }

    void setKeyboardOn(boolean on) {
        if (keyboardOn == on) return;
        keyboardOn = on;
        animate().scaleX(1.14f).scaleY(1.14f).setDuration(130)
                .withEndAction(() -> animate().scaleX(1f).scaleY(1f).setDuration(220)
                        .setInterpolator(new android.view.animation.OvershootInterpolator(2f)).start()).start();
        invalidate();
    }

    @Override protected void onMeasure(int w, int h) {
        int size = Math.round(40 * getResources().getDisplayMetrics().density);
        setMeasuredDimension(resolveSize(size, w), resolveSize(size, h));
    }

    @Override protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight(), cx = w / 2f, cy = h / 2f, r = Math.min(w, h) * 0.46f;
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(null);
        paint.setColor(0x66000000);
        canvas.drawCircle(cx, cy + r * 0.10f, r * 0.94f, paint);
        paint.setShader(new LinearGradient(0, 0, w, h,
                new int[] {0xFF7C3AED, 0xFF2563EB, 0xFFEC4899}, null, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy, r, paint);
        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(r * 0.10f);
        paint.setColor(0xFFFFFFFF);
        canvas.drawCircle(cx, cy, r - paint.getStrokeWidth() / 2f, paint);
        // Liquid glass highlight.
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0x55FFFFFF);
        canvas.drawOval(new RectF(cx - r * 0.62f, cy - r * 0.78f, cx + r * 0.28f, cy - r * 0.28f), paint);
        // Keyboard glyph.
        paint.setColor(0xFFFFFFFF);
        RectF kb = new RectF(cx - r * 0.58f, cy - r * 0.36f, cx + r * 0.58f, cy + r * 0.38f);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(r * 0.09f);
        canvas.drawRoundRect(kb, r * 0.16f, r * 0.16f, paint);
        paint.setStyle(Paint.Style.FILL);
        for (int row = 0; row < 2; row++)
            for (int col = 0; col < 4; col++)
                canvas.drawCircle(cx - r * 0.36f + col * r * 0.24f, cy - r * 0.13f + row * r * 0.24f, r * 0.055f, paint);
        canvas.drawRoundRect(new RectF(cx - r * 0.28f, cy + r * 0.20f, cx + r * 0.28f, cy + r * 0.30f), r * 0.05f, r * 0.05f, paint);
        if (keyboardOn) {
            paint.setColor(0xFFFDE047);
            canvas.drawCircle(cx + r * 0.62f, cy - r * 0.62f, r * 0.16f, paint);
        }
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = e.getRawX(); downY = e.getRawY(); startX = getX(); startY = getY(); dragging = false;
                animate().scaleX(0.92f).scaleY(0.92f).setDuration(80).start();
                return true;
            case MotionEvent.ACTION_MOVE:
                float dx = e.getRawX() - downX, dy = e.getRawY() - downY;
                if (Math.abs(dx) > slop || Math.abs(dy) > slop) dragging = true;
                if (dragging && getParent() instanceof View) {
                    View parent = (View) getParent();
                    setX(Math.max(0, Math.min(parent.getWidth() - getWidth(), startX + dx)));
                    setY(Math.max(0, Math.min(parent.getHeight() - getHeight(), startY + dy)));
                }
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                animate().scaleX(1f).scaleY(1f).setDuration(240)
                        .setInterpolator(new android.view.animation.OvershootInterpolator(2f)).start();
                if (!dragging && e.getActionMasked() == MotionEvent.ACTION_UP) {
                    performClick();
                    toggle.run();
                } else if (getParent() instanceof View) {
                    View parent = (View) getParent();
                    float target = getX() + getWidth() / 2f < parent.getWidth() / 2f ? 0 : parent.getWidth() - getWidth();
                    animate().x(target).setDuration(280)
                            .setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f)).start();
                }
                return true;
            default:
                return super.onTouchEvent(e);
        }
    }

    @Override public boolean performClick() { super.performClick(); return true; }
}
