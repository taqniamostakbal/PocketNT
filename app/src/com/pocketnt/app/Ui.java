package com.pocketnt.app;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.widget.TextView;
/** PocketNT graphite identity: charcoal panels, lime action, cyan detail, Cairo. */
final class Ui {
    static final int INK=0xFFF7F8F2, FAINT=0xFFB8BCC4, VIOLET=0xFFD8FF3E, BLUE=0xFF22D3EE, PINK=0xFFD8FF3E, SKY=0xFF22D3EE, DEEP=0xFF0D0F12, CARD=0xF21B1E24, LINE=0xFF343943, RADIUS_CARD=18, RADIUS_PILL=999;
    private Ui(){}
    static int dp(Context c,int v){return Math.round(v*c.getResources().getDisplayMetrics().density);}
    static GradientDrawable ground(){return new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xFF0D0F12,0xFF15181D,0xFF101820});}
    static GradientDrawable glass(Context c,int r){GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xF222262E,0xF2181B20,0xF2141A20});g.setCornerRadius(dp(c,r));g.setStroke(dp(c,1),LINE);return g;}
    static GradientDrawable accent(Context c){GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{0xFFD8FF3E,0xFFB7F34A});g.setCornerRadius(dp(c,RADIUS_PILL));return g;}
    static RippleDrawable ripple(GradientDrawable g){return new RippleDrawable(ColorStateList.valueOf(0x44D8FF3E),g,g);}
    static TextView text(Context c,int sp,int color,boolean bold){TextView t=new TextView(c);t.setTypeface(c.getResources().getFont(R.font.cairo),bold?Typeface.BOLD:Typeface.NORMAL);t.setTextSize(sp);t.setTextColor(color);return t;}
    static void bars(android.app.Activity a){a.getWindow().setStatusBarColor(DEEP);a.getWindow().setNavigationBarColor(DEEP);Older.colourBars(a.getWindow(),true);}
}
