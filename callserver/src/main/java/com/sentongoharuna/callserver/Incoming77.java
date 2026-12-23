package com.sentongoharuna.callserver;
import android.app.*;
import android.content.Intent;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.*;
/** Unlock before showing account details. Nothing in a notification can activate a microphone. */
public final class Incoming77 extends Activity{
    private String id;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable check=new Runnable(){public void run(){
        if(!valid())finish();else handler.postDelayed(this,400);
    }};
    private boolean valid(){return id!=null && !id.isEmpty() && id.equals(WakeService.ringing);}
    private void action(String which){
        if(valid())startService(new Intent(this,WakeService.class).setAction(which).putExtra("room",id));
        finish();
    }
    private void open(){
        if(!valid()){finish();return;}
        try{
            startActivity(new Intent().setClassName("com.sentongoharuna.pulse.camera90","com.sentongoharuna.pulse.IslandDialerActivity")
                .putExtra("checkSecureInvites",true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            action(WakeService.CLEAR);
        }catch(Exception missing){Toast.makeText(this,"Install DU Camera 92 to answer",Toast.LENGTH_LONG).show();}
    }
    private int dp(int v){return (int)(getResources().getDisplayMetrics().density*v+.5f);}
    private TextView text(String value,int size,int colour){
        TextView v=new TextView(this);v.setTextColor(colour);v.setText(value);v.setTextSize(size);
        v.setGravity(Gravity.CENTER);v.setIncludeFontPadding(false);return v;
    }
    @Override public void onCreate(Bundle b){
        super.onCreate(b);id=getIntent().getStringExtra("room");
        if(!valid()){finish();return;}
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setGravity(Gravity.CENTER);
        box.setPadding(dp(24),dp(34),dp(24),dp(38));box.setBackgroundColor(0xff08131f);
        TextView banner=text("DU CALLS     /     86",13,0xff68e3c6);
        banner.setLetterSpacing(.13f);
        box.addView(banner,new LinearLayout.LayoutParams(-1,0,1f));
        android.graphics.drawable.GradientDrawable g=new android.graphics.drawable.GradientDrawable();
        g.setShape(android.graphics.drawable.GradientDrawable.OVAL);g.setColor(0xff123834);g.setStroke(dp(2),0xff34796b);
        TextView mark=text("DU",34,0xff68e3c6);mark.setBackground(g);
        box.addView(mark,new LinearLayout.LayoutParams(dp(112),dp(112)));
        boolean group=getIntent().getBooleanExtra("meeting",false);
        box.addView(text(group?"Group invitation":"Incoming DU call",28,0xffeef6ff),new LinearLayout.LayoutParams(-1,dp(78)));
        TextView privacy=text(group?"Check the meeting before requesting entry. Your camera and microphone start off.":"Open Camera to review the caller before answering.",16,0xffa7bed2);
        privacy.setPadding(dp(14),0,dp(14),0);
        box.addView(privacy,new LinearLayout.LayoutParams(-1,-2));
        box.addView(new View(this),new LinearLayout.LayoutParams(-1,0,1.5f));
        for(int i=0;i<2;i++){
            boolean open=i==0;
            TextView btn=text(open?(group?"Review meeting":"Open Camera to answer"):"Decline",17,open?0xff08131f:0xffffa4a4);
            btn.setTag(open?"open77":"decline77");btn.setFocusable(true);
            android.graphics.drawable.GradientDrawable plate=new android.graphics.drawable.GradientDrawable();
            plate.setColor(open?0xff68e3c6:0xff261c27);plate.setCornerRadius(dp(18));
            if(!open)plate.setStroke(dp(1),0xff553140);
            btn.setBackground(plate);
            btn.setOnClickListener(v->{
                if(!open){action(WakeService.DECLINE);return;}
                KeyguardManager k=getSystemService(KeyguardManager.class);
                if(k.isKeyguardLocked())k.requestDismissKeyguard(this,new KeyguardManager.KeyguardDismissCallback(){
                    public void onDismissSucceeded(){open();}
                });else open();
            });
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(58));
            lp.bottomMargin=dp(10);box.addView(btn,lp);
        }
        setContentView(box);handler.post(check);
    }
    @Override public void onDestroy(){handler.removeCallbacksAndMessages(null);super.onDestroy();}
}
