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
            startActivity(new Intent().setClassName("com.sentongoharuna.pulse.camera77","com.sentongoharuna.pulse.IslandDialerActivity")
                .putExtra("checkSecureInvites",true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            action(WakeService.CLEAR);
        }catch(Exception missing){Toast.makeText(this,"Install DU Camera 77 to answer",Toast.LENGTH_LONG).show();}
    }
    @Override public void onCreate(Bundle b){
        super.onCreate(b);id=getIntent().getStringExtra("room");
        if(!valid()){finish();return;}
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setGravity(Gravity.CENTER);
        box.setPadding(72,72,72,72);box.setBackgroundColor(0xff091724);
        TextView label=new TextView(this);label.setText("DU  /  PRIVATE CALL\n\nIncoming voice call");label.setGravity(Gravity.CENTER);
        label.setTextSize(25);label.setTextColor(Color.WHITE);label.setPadding(0,0,0,84);box.addView(label);
        for(int i=0;i<2;i++){
            boolean open=i==0;Button btn=new Button(this);
            btn.setText(open?"Open Camera to answer":"Decline");btn.setAllCaps(false);
            btn.setBackgroundTintList(android.content.res.ColorStateList.valueOf(open?0xff65e4c8:0xffff9e9e));
            btn.setTextColor(0xff091724);btn.setTextSize(17);
            btn.setOnClickListener(v->{
                if(!open){action(WakeService.DECLINE);return;}
                KeyguardManager k=getSystemService(KeyguardManager.class);
                if(k.isKeyguardLocked())k.requestDismissKeyguard(this,new KeyguardManager.KeyguardDismissCallback(){
                    public void onDismissSucceeded(){open();}
                });else open();
            });
            box.addView(btn,new LinearLayout.LayoutParams(-1,(int)(76*getResources().getDisplayMetrics().density)));
        }
        setContentView(box);handler.post(check);
    }
    @Override public void onDestroy(){handler.removeCallbacksAndMessages(null);super.onDestroy();}
}
