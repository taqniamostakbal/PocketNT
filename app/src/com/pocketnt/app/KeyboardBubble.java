package com.pocketnt.app;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
/** Mudif side bubble exactly in behaviour: 22dp left sliver, tap expands 58dp strip, drag moves vertically, untouched collapses. */
final class KeyboardBubble extends FrameLayout {
    private final Runnable toggle;private final Handler handler=new Handler(Looper.getMainLooper());
    private final LinearLayout collapsed,expanded;private boolean open,keyboardOn,dragging;
    private float downY,startY;private final int slop;
    private final Runnable autoCollapse=()->setOpen(false);
    KeyboardBubble(Context ctx,Runnable toggle){
        super(ctx);this.toggle=toggle;slop=ViewConfiguration.get(ctx).getScaledTouchSlop();
        setContentDescription(ctx.getString(R.string.bar_keyboard));setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        collapsed=new LinearLayout(ctx);collapsed.setOrientation(LinearLayout.VERTICAL);collapsed.setGravity(Gravity.CENTER);
        collapsed.setBackground(tabBg(0xFFF7F7FC));collapsed.setElevation(0);
        collapsed.addView(icon(R.drawable.ic_controls,14));
        TextView chev=Ui.text(ctx,16,0xFF593BFE,true);chev.setText("›");chev.setGravity(Gravity.CENTER);
        collapsed.addView(chev,new LinearLayout.LayoutParams(-1,dp(28)));
        collapsed.addView(icon(R.drawable.ic_keyboard,14));
        addView(collapsed,new FrameLayout.LayoutParams(-1,-1));
        expanded=new LinearLayout(ctx);expanded.setOrientation(LinearLayout.VERTICAL);expanded.setGravity(Gravity.CENTER_HORIZONTAL);
        expanded.setBackground(tabBg(0xFFF1F2F6));expanded.setPadding(dp(6),dp(4),dp(6),dp(6));expanded.setVisibility(GONE);
        TextView close=Ui.text(ctx,20,0xFF593BFE,true);close.setText("‹");close.setGravity(Gravity.CENTER);
        close.setOnClickListener(v->setOpen(false));expanded.addView(close,new LinearLayout.LayoutParams(-1,dp(34)));
        ImageView controls=icon(R.drawable.ic_controls,46);controls.setPadding(dp(11),dp(11),dp(11),dp(11));
        GradientDrawable box=new GradientDrawable();box.setColor(0xFFFFFFFF);box.setCornerRadius(dp(10));box.setStroke(dp(1),0xFFD8DAE3);controls.setBackground(box);
        controls.setOnClickListener(v->{touch();toggle.run();});
        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(dp(46),dp(46));cp.topMargin=dp(4);expanded.addView(controls,cp);
        ImageView keyboard=icon(R.drawable.ic_keyboard,46);keyboard.setPadding(dp(11),dp(11),dp(11),dp(11));
        GradientDrawable circle=new GradientDrawable();circle.setShape(GradientDrawable.OVAL);circle.setColor(keyboardOn?0xFFD8FF3E:0xFFFFFFFF);circle.setStroke(dp(1),0xFFD8DAE3);keyboard.setBackground(circle);
        keyboard.setOnClickListener(v->{touch();toggle.run();});
        LinearLayout.LayoutParams kp=new LinearLayout.LayoutParams(dp(46),dp(46));kp.topMargin=dp(10);expanded.addView(keyboard,kp);
        addView(expanded,new FrameLayout.LayoutParams(-1,-1));
        setOnTouchListener((v,e)->{
            switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN:downY=e.getRawY();startY=getY();dragging=false;touch();return true;
                case MotionEvent.ACTION_MOVE:
                    float dy=e.getRawY()-downY;if(Math.abs(dy)>slop)dragging=true;
                    if(dragging&&getParent() instanceof View){View p=(View)getParent();setY(Math.max(0,Math.min(p.getHeight()-getHeight(),startY+dy)));}
                    return true;
                case MotionEvent.ACTION_UP:
                    if(!dragging){performClick();if(open)toggle.run();else setOpen(true);}
                    touch();return true;
                default:return true;
            }
        });
    }
    private ImageView icon(int res,int size){ImageView i=new ImageView(getContext());i.setImageResource(res);i.setLayoutParams(new LinearLayout.LayoutParams(dp(size),dp(size)));return i;}
    private GradientDrawable tabBg(int color){GradientDrawable g=new GradientDrawable();float r=dp(12);g.setCornerRadii(new float[]{0,0,r,r,r,r,0,0});g.setColor(color);return g;}
    private int dp(int v){return Ui.dp(getContext(),v);}
    private void touch(){handler.removeCallbacks(autoCollapse);if(open)handler.postDelayed(autoCollapse,3500);}
    void setOpen(boolean on){
        if(open==on){touch();return;}open=on;handler.removeCallbacks(autoCollapse);
        collapsed.setVisibility(on?GONE:VISIBLE);expanded.setVisibility(on?VISIBLE:GONE);
        FrameLayout.LayoutParams p=(FrameLayout.LayoutParams)getLayoutParams();
        if(p!=null){p.width=dp(on?58:22);p.height=dp(on?172:88);setLayoutParams(p);}
        setAlpha(.55f);animate().alpha(1f).setDuration(200).start();touch();
    }
    void setKeyboardOn(boolean on){keyboardOn=on;if(on)setOpen(true);else touch();}
    @Override public boolean performClick(){super.performClick();return true;}
}
