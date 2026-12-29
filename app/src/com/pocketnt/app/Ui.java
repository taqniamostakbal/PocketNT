package com.pocketnt.app;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.TextView;
/** PocketNT dark lime identity, exact reference: charcoal panels, lime action, Cairo. */
final class Ui {
    static final int INK=0xFFFFFFFF, FAINT=0xFFB8B8B8, VIOLET=0xFFDFFF00, BLUE=0xFFDFFF00, PINK=0xFFDFFF00, SKY=0xFFDFFF00, DEEP=0xFF1A1A1A, CARD=0xFF2B2B2B, LINE=0xFF3A3A3A, RADIUS_CARD=26, RADIUS_PILL=999;
    private Ui(){}
    static int dp(Context c,int v){return Math.round(v*c.getResources().getDisplayMetrics().density);}
    static GradientDrawable ground(){GradientDrawable g=new GradientDrawable();g.setColor(DEEP);return g;}
    static GradientDrawable glass(Context c,int r){GradientDrawable g=new GradientDrawable();g.setColor(CARD);g.setCornerRadius(dp(c,r));g.setStroke(dp(c,1),LINE);return g;}
    static GradientDrawable accent(Context c){GradientDrawable g=new GradientDrawable();g.setColor(VIOLET);g.setCornerRadius(dp(c,RADIUS_PILL));return g;}
    static RippleDrawable ripple(GradientDrawable g){return new RippleDrawable(ColorStateList.valueOf(0x55DFFF00),g,g);}
    static TextView text(Context c,int sp,int color,boolean bold){TextView t=new TextView(c);t.setTypeface(c.getResources().getFont(R.font.cairo),bold?Typeface.BOLD:Typeface.NORMAL);t.setTextSize(sp);t.setTextColor(color);return t;}
    static void bars(android.app.Activity a){a.getWindow().setStatusBarColor(DEEP);a.getWindow().setNavigationBarColor(DEEP);Older.colourBars(a.getWindow(),true);}
    /** Staggered rise and settle, not a classic fade. */
    static void enter(View v,int index){
        v.setAlpha(0f);v.setTranslationY(dp(v.getContext(),26));v.setScaleX(.96f);v.setScaleY(.96f);
        v.animate().alpha(1f).translationY(0f).scaleX(1f).scaleY(1f)
            .setStartDelay(Math.min(index,8)*55L).setDuration(420)
            .setInterpolator(new OvershootInterpolator(.55f)).start();
    }
    /** Spring press feedback for cards, pills and nav circles. */
    static void press(View v){
        v.animate().cancel();
        v.animate().scaleX(.94f).scaleY(.94f).setDuration(70)
            .withEndAction(()->v.animate().scaleX(1f).scaleY(1f).setDuration(260)
                .setInterpolator(new OvershootInterpolator(2.2f)).start()).start();
    }
    static void pageIn(View v){
        v.setAlpha(0f);v.setTranslationY(dp(v.getContext(),20));
        v.animate().alpha(1f).translationY(0f).setDuration(340)
            .setInterpolator(new DecelerateInterpolator(1.8f)).start();
    }
}
