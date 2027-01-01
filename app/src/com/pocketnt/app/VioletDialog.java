package com.pocketnt.app;
import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.function.IntConsumer;
/** Compact graphite dialog card, lime ribbon, centered. Never the plain phone card. */
final class VioletDialog {
    private VioletDialog(){}
    private static int dp(Context c,int v){return Ui.dp(c,v);}
    private static LinearLayout card(Context ctx,String title){
        LinearLayout card=new LinearLayout(ctx);card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(ctx,Ui.PAGE),dp(ctx,Ui.PAGE),dp(ctx,Ui.PAGE),dp(ctx,Ui.PAGE));
        GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xFF172334,0xFF121E2E});
        bg.setCornerRadius(dp(ctx,Ui.RADIUS));bg.setStroke(dp(ctx,1),0xFF2A3A4F);card.setBackground(bg);card.setElevation(dp(ctx,Ui.SHADOW_BIG));
        LinearLayout ribbon=new LinearLayout(ctx);ribbon.setGravity(Gravity.CENTER_VERTICAL);
        ribbon.setPadding(dp(ctx,10),dp(ctx,5),dp(ctx,10),dp(ctx,5));
        GradientDrawable lime=new GradientDrawable();lime.setColor(0xFF1677FF);lime.setCornerRadii(new float[]{dp(ctx,3),dp(ctx,3),dp(ctx,12),dp(ctx,12),dp(ctx,3),dp(ctx,3),dp(ctx,12),dp(ctx,12)});
        ribbon.setBackground(lime);
        ImageView mark=new ImageView(ctx);mark.setImageResource(R.drawable.ic_plump_windows);
        ribbon.addView(mark,new LinearLayout.LayoutParams(dp(ctx,20),dp(ctx,20)));
        TextView t=Ui.text(ctx,14,0xFFFFFFFF,true);t.setText(title);t.setSingleLine();t.setPadding(dp(ctx,7),0,0,0);
        ribbon.addView(t,new LinearLayout.LayoutParams(0,-2,1));
        card.addView(ribbon,new LinearLayout.LayoutParams(-1,-2));
        return card;
    }
    private static Dialog open(Context ctx,LinearLayout card,int widthDp){
        Dialog d=new Dialog(ctx);d.requestWindowFeature(Window.FEATURE_NO_TITLE);d.setContentView(card);
        if(d.getWindow()!=null){d.getWindow().setBackgroundDrawableResource(android.R.color.transparent);d.getWindow().setGravity(Gravity.CENTER);
            int w=ctx.getResources().getDisplayMetrics().widthPixels;int h=ctx.getResources().getDisplayMetrics().heightPixels;
            d.getWindow().setLayout(Math.min(w-dp(ctx,Ui.PAGE*2),dp(ctx,widthDp)),Math.min(h-dp(ctx,48),-2));}
        card.setAlpha(0f);card.setScaleX(.94f);card.setScaleY(.94f);card.setTranslationY(dp(ctx,10));
        card.animate().alpha(1f).scaleX(1f).scaleY(1f).translationY(0f).setDuration(340).setInterpolator(new android.view.animation.OvershootInterpolator(.7f)).start();
        if(!(ctx instanceof Activity)||!((Activity)ctx).isFinishing())d.show();return d;
    }
    static void show(Context ctx,String title,String message,String positive,Runnable onPositive,String negative){
        LinearLayout card=card(ctx,title);
        TextView m=Ui.text(ctx,13,Ui.FAINT,false);m.setText(message);m.setGravity(Gravity.START);m.setPadding(0,dp(ctx,10),0,dp(ctx,2));card.addView(m);
        Dialog[] holder=new Dialog[1];LinearLayout row=new LinearLayout(ctx);row.setGravity(Gravity.END);row.setPadding(0,dp(ctx,10),0,0);
        if(negative!=null){Button no=pill(ctx,negative,false);no.setOnClickListener(v->holder[0].dismiss());row.addView(no);}
        if(positive!=null){Button yes=pill(ctx,positive,true);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,dp(ctx,Ui.BTN_H));p.setMarginStart(dp(ctx,8));yes.setLayoutParams(p);yes.setOnClickListener(v->{holder[0].dismiss();if(onPositive!=null)onPositive.run();});row.addView(yes);}
        card.addView(row);holder[0]=open(ctx,card,300);
    }
    static void choice(Context ctx,String title,String[] names,int selected,String cancel,IntConsumer pick){
        LinearLayout card=card(ctx,title);Dialog[] holder=new Dialog[1];
        ScrollView scroll=new ScrollView(ctx);scroll.setVerticalScrollBarEnabled(true);scroll.setScrollbarFadingEnabled(false);
        GradientDrawable thumb=new GradientDrawable();thumb.setColor(0xFF1677FF);thumb.setCornerRadius(dp(ctx,4));scroll.setVerticalScrollbarThumbDrawable(thumb);
        LinearLayout list=new LinearLayout(ctx);list.setOrientation(LinearLayout.VERTICAL);list.setPadding(0,dp(ctx,8),dp(ctx,6),0);
        for(int i=0;i<names.length;i++){
            int index=i;LinearLayout row=new LinearLayout(ctx);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(ctx,10),0,dp(ctx,10),0);
            boolean on=i==selected;
            GradientDrawable bg=new GradientDrawable();bg.setColor(on?0xFF1677FF:0xFF172334);bg.setCornerRadius(dp(ctx,12));bg.setStroke(dp(ctx,1),on?0xFF1677FF:0xFF2A3A4F);
            row.setBackground(new RippleDrawable(ColorStateList.valueOf(0x441677FF),bg,bg));
            TextView radio=Ui.text(ctx,15,on?0xFFFFFFFF:0xFF5CC8FF,true);radio.setText(on?"●":"○");row.addView(radio);
            TextView name=Ui.text(ctx,13,on?0xFFFFFFFF:Ui.INK,on);name.setText(names[i]);name.setSingleLine();name.setPadding(dp(ctx,9),0,0,0);
            row.addView(name,new LinearLayout.LayoutParams(0,-2,1));
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(ctx,36));p.bottomMargin=dp(ctx,5);row.setLayoutParams(p);
            row.setOnClickListener(v->{holder[0].dismiss();pick.accept(index);});list.addView(row);
        }
        scroll.addView(list);card.addView(scroll,new LinearLayout.LayoutParams(-1,dp(ctx,168)));
        LinearLayout row=new LinearLayout(ctx);row.setGravity(Gravity.END);row.setPadding(0,dp(ctx,8),0,0);
        Button no=pill(ctx,cancel,false);no.setOnClickListener(v->holder[0].dismiss());row.addView(no);card.addView(row);
        holder[0]=open(ctx,card,300);
        scroll.post(()->scroll.scrollTo(0,Math.max(0,(selected-2)*dp(ctx,41))));
    }
    private static Button pill(Context ctx,String text,boolean filled){
        Button b=new Button(ctx);b.setText(text);b.setAllCaps(false);b.setTextSize(13);b.setTextColor(filled?0xFFFFFFFF:Ui.INK);
        b.setTypeface(ctx.getResources().getFont(R.font.cairo),Typeface.BOLD);b.setPadding(dp(ctx,16),0,dp(ctx,16),0);
        GradientDrawable g=new GradientDrawable();g.setColor(filled?0xFF1677FF:0xFF172334);g.setCornerRadius(dp(ctx,20));g.setStroke(dp(ctx,1),filled?0xFF1677FF:0xFF2A3A4F);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x441677FF),g,g));b.setLayoutParams(new LinearLayout.LayoutParams(-2,dp(ctx,Ui.BTN_H)));return b;
    }
}
