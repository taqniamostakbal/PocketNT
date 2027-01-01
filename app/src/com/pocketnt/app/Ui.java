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
/** PocketNT blue identity from the app icon: deep navy panels, blue action, Cairo. */
final class Ui {
    static final int INK=0xFFFFFFFF, FAINT=0xFFB8B8B8, VIOLET=0xFF1677FF, BLUE=0xFF1677FF, PINK=0xFF1677FF, SKY=0xFF1677FF, DEEP=0xFF0D1522, CARD=0xFF172334, LINE=0xFF2A3A4F, RADIUS_CARD=16, RADIUS_PILL=999;
    /** One measurement system for every screen: page margin, gap, half gap, card padding, radius. No random sizes. */
    static final int PAGE=16, GAP=12, HALF=8, CARD_PAD=12, RADIUS=16, BTN_H=44, SHADOW=8, SHADOW_BIG=12;
    private Ui(){}
    static int dp(Context c,int v){return Math.round(v*c.getResources().getDisplayMetrics().density);}
    static GradientDrawable ground(){GradientDrawable g=new GradientDrawable();g.setColor(DEEP);return g;}
    static GradientDrawable glass(Context c,int r){GradientDrawable g=new GradientDrawable();g.setColor(CARD);g.setCornerRadius(dp(c,r));g.setStroke(dp(c,1),LINE);return g;}
    static GradientDrawable accent(Context c){GradientDrawable g=new GradientDrawable();g.setColor(VIOLET);g.setCornerRadius(dp(c,RADIUS_PILL));return g;}
    /** Small futuristic card skin shared by every interface: deep glass gradient,
     *  a thin light edge in the card accent, compact radius. Never classic flat. */
    static GradientDrawable futureCard(Context c,int radius,int accent){
        GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{0xF21C2D4A,0xF20D1B30,0xF2081424});
        g.setCornerRadius(dp(c,radius));g.setStroke(dp(c,1),accent);return g;}
    private static final int[] ACCENTS={0xFF38BDF8,0xFF1677FF,0xFF818CF8,0xFF2DD4BF,
        0xFFF59E0B,0xFFF472B6,0xFF34D399,0xFF60A5FA};
    static int accentFor(int seed){return ACCENTS[Math.floorMod(seed,ACCENTS.length)];}
    static RippleDrawable ripple(GradientDrawable g){return new RippleDrawable(ColorStateList.valueOf(0x551677FF),g,g);}
    static TextView text(Context c,int sp,int color,boolean bold){TextView t=new TextView(c);t.setTypeface(c.getResources().getFont(R.font.cairo),bold?Typeface.BOLD:Typeface.NORMAL);t.setTextSize(sp);t.setTextColor(color);return t;}
    static void bars(android.app.Activity a){try{a.getWindow().setStatusBarColor(DEEP);a.getWindow().setNavigationBarColor(DEEP);Older.colourBars(a.getWindow(),true);}catch(Exception ignored){}}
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
    /** The one navigation of the whole app: same pill, same order, every screen.
     *  0 home, 1 downloads, 2 store, 3 apps, 4 settings. */
    static android.widget.LinearLayout topNav(android.app.Activity a,int active){
        return topNav(a,active,null);
    }
    /** handler may claim an index (the one interface scrolls to its sections
     *  instead of opening another screen); unclaimed indexes navigate. */
    static android.widget.LinearLayout topNav(android.app.Activity a,int active,
            java.util.function.IntPredicate handler){
        android.widget.LinearLayout nav=new android.widget.LinearLayout(a);
        nav.setGravity(android.view.Gravity.CENTER_VERTICAL);
        nav.setPadding(dp(a,4),dp(a,4),dp(a,4),dp(a,4));
        GradientDrawable bg=new GradientDrawable();bg.setColor(0xFF1E242E);bg.setCornerRadius(dp(a,999));bg.setStroke(dp(a,1),0xFF323A46);
        nav.setBackground(bg);
        String[][] items={{"⌂",a.getString(R.string.nav_home)},{"↓",a.getString(R.string.download_center)},
            {"▦",a.getString(R.string.download_open_store)},{"▤",a.getString(R.string.apps_title)},
            {"⚙",a.getString(R.string.nav_settings)}};
        boolean compact=a.getResources().getConfiguration().screenWidthDp<620;
        for(int i=0;i<items.length;i++){
            boolean on=i==active;
            TextView item=text(a,compact?11:10,on?0xFFFFFFFF:INK,true);
            item.setText(compact&&!on?items[i][0]:items[i][1]+"  "+items[i][0]);
            item.setSingleLine();item.setGravity(android.view.Gravity.CENTER);
            item.setPadding(dp(a,compact?7:8),dp(a,7),dp(a,compact?7:8),dp(a,7));
            item.setContentDescription(items[i][1]);
            GradientDrawable g=new GradientDrawable();g.setColor(on?VIOLET:0x00000000);g.setCornerRadius(dp(a,999));
            item.setBackground(new RippleDrawable(ColorStateList.valueOf(on?0x55000000:0x331677FF),g,g));
            int index=i;
            item.setOnClickListener(v->{press(item);
                if(handler!=null&&handler.test(index))return;
                if(index==active)return;
                if(index==0)a.finish();
                else if(index==1){android.content.Intent one=new android.content.Intent(a,StoreActivity.class);
                    one.putExtra("section","downloads");a.startActivity(one);}
                else if(index==2){android.content.Intent one=new android.content.Intent(a,StoreActivity.class);
                    one.putExtra("section","store");a.startActivity(one);}
                else if(index==3)a.startActivity(new android.content.Intent(a,AppsActivity.class));
                else a.startActivity(new android.content.Intent(a,MainActivity.class));});
            nav.addView(item);
        }
        return nav;
    }
    static void pageIn(View v){
        v.setAlpha(0f);v.setTranslationY(dp(v.getContext(),20));
        v.animate().alpha(1f).translationY(0f).setDuration(340)
            .setInterpolator(new DecelerateInterpolator(1.8f)).start();
    }
}
