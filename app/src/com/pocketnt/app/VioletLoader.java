package com.pocketnt.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/** Original violet orbit loader, inspired by community loader patterns. No copied code. */
final class VioletLoader extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private long start;
    private boolean running;

    VioletLoader(Context ctx) {
        super(ctx);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow(); running = true; start = System.nanoTime(); postInvalidateOnAnimation();
    }
    @Override protected void onDetachedFromWindow() { running = false; super.onDetachedFromWindow(); }

    @Override protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight(), cx = w / 2f, cy = h / 2f;
        float r = Math.min(w, h) * 0.34f;
        float t = (System.nanoTime() - start) / 1_000_000_000f;
        paint.setStrokeWidth(Math.max(3f, r * 0.16f));
        paint.setColor(0xFFDDD6FE);
        canvas.drawCircle(cx, cy, r, paint);
        paint.setColor(0xFFD8FF3E);
        canvas.drawArc(new RectF(cx - r, cy - r, cx + r, cy + r), t * 260f % 360f, 115f, false, paint);
        paint.setColor(0xFF22D3EE);
        canvas.drawArc(new RectF(cx - r * 0.68f, cy - r * 0.68f, cx + r * 0.68f, cy + r * 0.68f),
                -t * 340f % 360f, 90f, false, paint);
        paint.setStyle(Paint.Style.FILL);
        int[] colors = {0xFFD8FF3E, 0xFF22D3EE, 0xFF22D3EE, 0xFFF59E0B};
        for (int i = 0; i < colors.length; i++) {
            double a = t * 2.4 + i * Math.PI / 2;
            float pulse = 0.75f + 0.25f * (float) Math.sin(t * 5 + i);
            paint.setColor(colors[i]);
            canvas.drawCircle(cx + (float) Math.cos(a) * r, cy + (float) Math.sin(a) * r, r * 0.14f * pulse, paint);
        }
        paint.setStyle(Paint.Style.STROKE);
        if (running) postInvalidateOnAnimation();
    }
}
