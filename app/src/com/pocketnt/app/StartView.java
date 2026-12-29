package com.pocketnt.app;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
/** PocketNT splash: graphite stage, lime ribbon, four panes assemble, wordmark rises. No robot. */
final class StartView extends View {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final boolean moves=ValueAnimator.areAnimatorsEnabled();
    private long since;private boolean ready;private float leaving=-1;
    StartView(Context c){super(c);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
    void ready(){post(()->ready=true);}
    private float seconds(){return since==0?0:(SystemClock.uptimeMillis()-since)/1000f;}
    private static float part(float t,float a,float b){return Math.max(0,Math.min(1,(t-a)/(b-a)));}
    private static float soft(float t,float a,float b){float x=part(t,a,b);return x*x*(3-2*x);}
    @Override public boolean onTouchEvent(MotionEvent e){if(e.getAction()==MotionEvent.ACTION_DOWN&&leaving<0)leaving=seconds();invalidate();return true;}
    @Override protected void onDraw(Canvas c){
        if(since==0)since=SystemClock.uptimeMillis();float now=seconds();float t=moves?now:2.2f;
        if(leaving<0&&ready&&(now>=1.65f||!moves))leaving=now;
        if(leaving>=0){setAlpha(1-part(now,leaving,leaving+.28f));if(now>=leaving+.28f){post(()->{if(getParent() instanceof ViewGroup)((ViewGroup)getParent()).removeView(this);});return;}}
        float w=getWidth(),h=getHeight(),cx=w/2f,cy=h/2f-30;
        paint.setShader(new LinearGradient(0,0,w,h,0xFF0D0F12,0xFF171B20,Shader.TileMode.CLAMP));c.drawRect(0,0,w,h,paint);paint.setShader(null);
        // Lime ribbon sweeping behind the mark.
        float sweep=soft(t,.05f,.75f);Path ribbon=new Path();float rw=Math.min(w*.72f,620),rh=54;
        ribbon.moveTo(cx-rw/2*sweep,cy-18);ribbon.lineTo(cx+rw/2*sweep,cy-34);ribbon.lineTo(cx+rw/2*sweep-28,cy+rh-34);ribbon.lineTo(cx-rw/2*sweep-28,cy+rh-18);ribbon.close();
        paint.setColor(0xFFD8FF3E);c.drawPath(ribbon,paint);
        // Pocket window.
        float scale=.82f+.18f*soft(t,.15f,.9f);c.save();c.translate(cx,cy);c.scale(scale,scale);
        paint.setColor(0xFF111318);c.drawRoundRect(new RectF(-86,-76,86,76),24,24,paint);
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(2);paint.setColor(0xFF343943);c.drawRoundRect(new RectF(-86,-76,86,76),24,24,paint);paint.setStyle(Paint.Style.FILL);
        int[] colors={0xFFD8FF3E,0xFF22D3EE,0xFFF7F8F2,0xFF343943};
        float[][] pos={{-72,-62},{4,-62},{-72,4},{4,4}};
        for(int i=0;i<4;i++){float k=soft(t,.25f+i*.16f,.75f+i*.16f);float x=pos[i][0]+(1-k)*(i%2==0?-90:90);float y=pos[i][1]+(1-k)*(i<2?-70:70);
            paint.setColor(colors[i]);paint.setAlpha((int)(255*k));c.drawRoundRect(new RectF(x,y,x+68,y+58),14,14,paint);}
        paint.setAlpha(255);c.restore();
        float word=soft(t,.75f,1.25f);paint.setColor(0xFFF7F8F2);paint.setTextAlign(Paint.Align.CENTER);paint.setTypeface(Typeface.create(getResources().getFont(R.font.cairo),Typeface.BOLD));paint.setTextSize(42);paint.setAlpha((int)(255*word));
        c.drawText("PocketNT",cx,cy+132+(1-word)*24,paint);
        paint.setColor(0xFFB8BCC4);paint.setTextSize(16);paint.setTypeface(getResources().getFont(R.font.cairo));
        c.drawText("Windows, in your pocket",cx,cy+162+(1-word)*24,paint);paint.setAlpha(255);
        for(int i=0;i<3;i++){float pulse=.45f+.55f*(float)Math.abs(Math.sin(now*3-i*.7));paint.setColor(i==1?0xFF22D3EE:0xFFD8FF3E);paint.setAlpha((int)(255*pulse));c.drawCircle(cx-22+i*22,cy+196,5,paint);}
        paint.setAlpha(255);postInvalidateOnAnimation();
    }
}
