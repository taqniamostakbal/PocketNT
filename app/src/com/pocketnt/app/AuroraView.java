package com.pocketnt.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.View;

/** Original native aurora background, inspired by animated web backgrounds. No copied code or assets. */
final class AuroraView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private long start;
    private boolean running;

    AuroraView(Context ctx) { super(ctx); setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO); }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow(); running = true; start = System.nanoTime(); postInvalidateOnAnimation();
    }
    @Override protected void onDetachedFromWindow() { running = false; super.onDetachedFromWindow(); }

    @Override protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight();
        if (w == 0 || h == 0) return;
        float t = (System.nanoTime() - start) / 1_000_000_000f;
        blob(canvas, w * (0.18f + 0.08f * (float) Math.sin(t * 0.35f)), h * 0.18f, w * 0.42f, 0x663A3A3A);
        blob(canvas, w * (0.82f + 0.06f * (float) Math.cos(t * 0.28f)), h * 0.30f, w * 0.38f, 0x33DFFF00);
        blob(canvas, w * 0.55f, h * (0.92f + 0.08f * (float) Math.sin(t * 0.22f + 2f)), w * 0.46f, 0x22DFFF00);
        blob(canvas, w * 0.35f, h * 0.72f, w * 0.28f, 0x44FDE047);
        if (running) postInvalidateOnAnimation();
    }

    private void blob(Canvas canvas, float x, float y, float r, int color) {
        paint.setShader(new RadialGradient(x, y, r, color, color & 0x00FFFFFF, Shader.TileMode.CLAMP));
        canvas.drawCircle(x, y, r, paint);
        paint.setShader(null);
    }
}
