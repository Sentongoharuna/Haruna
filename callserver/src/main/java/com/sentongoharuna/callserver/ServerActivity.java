package com.sentongoharuna.callserver;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.net.Inet4Address;
import java.net.NetworkInterface;
import java.util.Collections;
import android.widget.EditText;
import android.widget.Toast;
import android.app.AlertDialog;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;

/** Operator controls for a temporary private-network signalling host. */
public final class ServerActivity extends Activity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private LinearLayout body;
    private TextView health;
    private final Runnable update=new Runnable(){public void run(){
        health.setText((CallServerService.running?"Online · TLS · "+CallServerService.connected+" active devices":
            CallServerService.starting?"Starting…":"Stopped")+"\n"+WakeService.state+
            "\nPurpose reports · "+CallServerService.reports+
            (CallServerService.relay!=null && !CallServerService.relay.lastFlag.isEmpty()?" · Latest @"+CallServerService.relay.lastFlag:"")+
            "\n"+CallServerService.error);
        handler.postDelayed(this,1000);
    }};
    private int dp(int n) { return (int)(n * getResources().getDisplayMetrics().density + .5f); }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.rgb(8, 22, 35));
        body = new LinearLayout(this); body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(18), dp(28), dp(18), dp(30));
        scroll.addView(body);setContentView(scroll);render();
    }
    @Override public void onResume() { super.onResume(); handler.post(update); }
    @Override public void onPause() { handler.removeCallbacks(update); super.onPause(); }
    private void card(String text, boolean active) {
        TextView view = new TextView(this);
        view.setText(text); view.setTextSize(active ? 19 : 16);
        view.setTextColor(active ? Color.rgb(112, 231, 219) : Color.WHITE);
        view.setPadding(dp(16), dp(15), dp(16), dp(15));
        GradientDrawable frame = new GradientDrawable();
        frame.setColor(Color.rgb(18, 36, 52)); frame.setCornerRadius(dp(18));
        frame.setStroke(dp(1), active ? Color.rgb(112, 231, 219) : Color.rgb(75, 108, 133));
        view.setBackground(frame);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(10); body.addView(view, params);
    }
    private String address() {
        try {
            for (NetworkInterface nic : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!nic.isUp() || nic.isLoopback()) continue;
                for (java.net.InetAddress ip : Collections.list(nic.getInetAddresses()))
                    if (ip instanceof Inet4Address && ip.isSiteLocalAddress()) return ip.getHostAddress();
            }
        } catch (Exception ignored) { }
        return "Connect both phones to the same private Wi-Fi or hotspot";
    }
    private void say(String value){Toast.makeText(this,value,Toast.LENGTH_LONG).show();}
    private void button(String title,Runnable action){
        Button b=new Button(this);b.setText(title);b.setAllCaps(false);b.setMinHeight(dp(54));
        b.setTextColor(Color.WHITE);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(13,89,103)));
        b.setOnClickListener(v->action.run());body.addView(b,new LinearLayout.LayoutParams(-1,-2));
    }
    private EditText field(String label,boolean secret){
        EditText e=new EditText(this);e.setHint(label);e.setTextColor(Color.WHITE);e.setSingleLine();e.setSaveEnabled(false);
        if(secret)e.setInputType(129);body.addView(e);return e;
    }
    private void render(){
        card("DU CALL SERVER   /   3.0 PREVIEW",true);health=new TextView(this);
        health.setTextColor(Color.WHITE);health.setTextSize(17);health.setPadding(8,16,8,16);body.addView(health);
        card("Host · start once per network. Stopping clears accounts, invitations and rooms. Create a separate invitation for each phone and receiver.",false);
        button("Start encrypted server",()->{
            String ip=address();
            if(!ip.matches("[0-9.]{7,15}")){say(ip);return;}
            startForegroundService(new Intent(this,CallServerService.class).setAction(CallServerService.START).putExtra("address",ip));
        });
        EditText name=field("Handle · 3–48 characters",false);
        button("Issue device invitation",()->{
            if(!CallServerService.running)return;
            new AlertDialog.Builder(this).setTitle("Choose account authority")
                .setItems(new String[]{"Phone","Notification receiver only","Business phone · issuer trusted by this server"},(dialog,i)->{
                    CallServerService.Relay relay=CallServerService.relay;
                    if(relay==null)return;
                    String code=relay.invite(name.getText().toString().trim(),i==1?"wake":"phone",i==2);
                    if(code.isEmpty()){say("Use a valid, unclaimed handle");return;}
                    TextView value=new TextView(this);value.setTextIsSelectable(true);value.setPadding(30,26,30,26);
                    value.setText("Private · one use · expires in 5 minutes\n\n"+code);
                    new AlertDialog.Builder(this).setTitle("Share only with this device").setView(value)
                        .setNeutralButton("Show QR",(q,b)->{
                            try{
                                int size=640;
                                com.google.zxing.common.BitMatrix bits=new com.google.zxing.qrcode.QRCodeWriter().encode(code,com.google.zxing.BarcodeFormat.QR_CODE,size,size);
                                android.graphics.Bitmap bmp=android.graphics.Bitmap.createBitmap(size,size,android.graphics.Bitmap.Config.ARGB_8888);
                                int[] pixels=new int[size*size];
                                for(int y=0;y<size;y++)for(int x=0;x<size;x++)pixels[y*size+x]=bits.get(x,y)?Color.BLACK:Color.WHITE;
                                bmp.setPixels(pixels,0,size,0,0,size,size);
                                android.widget.ImageView image=new android.widget.ImageView(this);image.setImageBitmap(bmp);image.setAdjustViewBounds(true);
                                AlertDialog qr=new AlertDialog.Builder(this).setTitle("Private invitation · 5 minutes").setView(image).setPositiveButton("Done",null).create();
                                qr.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);qr.show();
                            }catch(Exception bad){say("Use Copy invitation");}
                        }).setNegativeButton("Close",null).setPositiveButton("Copy invitation",(d,w)->{
                            android.content.ClipData clip=android.content.ClipData.newPlainText("DU invitation",code);
                            if(android.os.Build.VERSION.SDK_INT>=33){
                                android.os.PersistableBundle data=new android.os.PersistableBundle();
                                data.putBoolean("android.content.extra.IS_SENSITIVE",true);clip.getDescription().setExtras(data);
                            }
                            getSystemService(android.content.ClipboardManager.class).setPrimaryClip(clip);
                        }).show();
                }).show();
        });
        button("Manage enrolled devices",()->{
            CallServerService.Relay host=CallServerService.relay;
            if(host==null){say("Start the local server first");return;}
            java.util.Map<String,String> rows=host.enrolments();
            if(rows.isEmpty()){say("No invitations issued yet");return;}
            String[] keys=rows.keySet().toArray(new String[0]);
            new AlertDialog.Builder(this).setTitle("Devices · this session").setItems(rows.values().toArray(new String[0]),(d,i)->{
                new AlertDialog.Builder(this).setTitle("Revoke "+keys[i]+"?")
                .setMessage("Disconnect this account and invalidate its invitation. Already established direct media may continue. Remove the receiver separately.")
                .setNegativeButton("Keep",null).setPositiveButton("Revoke",(dlg,which)->host.revoke(keys[i])).show();
            }).show();
        });
        button("Stop and clear server",()->stopService(new Intent(this,CallServerService.class)));
        card("Receive invitations while Camera 76 is closed. On this phone, paste a receiver-only invitation for the same handle. Keep this receiver running and connected.",false);
        EditText invite=field("Receiver invitation · blank to reconnect",true);
        button("Connect receiver",()->{
            if(android.os.Build.VERSION.SDK_INT>=33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0){
                requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},75);return;
            }
            startForegroundService(new Intent(this,WakeService.class).putExtra("code",invite.getText().toString().trim()));
            invite.setText("");
        });
        button("Disconnect receiver",()->stopService(new Intent(this,WakeService.class)));
        card("Optional TURN relay · for the operator of a compatible coturn server. The shared secret stays on this host for this session.",false);
        EditText url=field("turns:relay.example.org:5349",false);
        EditText secret=field("TURN REST secret",true);
        button("Use ten-minute TURN credentials",()->{
            try{
                String u=url.getText().toString().trim(),s=secret.getText().toString();
                if(!CallServerService.running || Rooms75.turn(u,s,"test",System.currentTimeMillis())==null){say("Start the server and check the TLS URL and secret");return;}
                CallServerService.turnUrl=u;CallServerService.turnSecret=s;secret.setText("");
                say("Configured · transport requires a successful relay connection");
            }catch(Exception ex){say("TURN configuration unavailable");}
        });
    }
}
