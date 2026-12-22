package com.sentongoharuna.callserver;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.View;
import com.sentongoharuna.du.Device75;
import java.io.*;
import java.net.URI;
import java.util.Arrays;
import java.util.concurrent.*;
import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;
import org.json.JSONObject;

/** Loopback only. No invitation, account key or certificate is exported in the evidence. */
public class Proof77 extends Instrumentation {
    private boolean seed;
    private Context app;
    private Activity page;
    private String number;
    private WebSocketClient client;
    @Override public void onCreate(Bundle b){
        super.onCreate(b);seed="true".equals(b.getString("seed77"));start();
    }
    private CallServerService.Relay host()throws Exception{
        app.startForegroundService(new Intent(app,CallServerService.class).setAction(CallServerService.START).putExtra("address","127.0.0.1"));
        for(int i=0;i<100 && !CallServerService.running;i++)Thread.sleep(120);
        if(!CallServerService.running)throw new IOException("Could not start "+CallServerService.error);
        return CallServerService.relay;
    }
    private void signIn(String[] cfg)throws Exception{
        CountDownLatch connected=new CountDownLatch(1);
        client=new WebSocketClient(URI.create("wss://127.0.0.1:8765/v2/call")){
            public void onOpen(ServerHandshake response){}
            public void onClose(int code,String reason,boolean remote){}
            public void onError(Exception e){android.util.Log.e("DU77","Loopback",e);}
            public void onMessage(String data){
                try{
                    JSONObject e=new JSONObject(data);
                    if(e.getString("type").equals("challenge"))send(Device75.hello(cfg,e.getString("nonce"),false).toString());
                    else if(e.getString("type").equals("registered")){number=e.getString("number");connected.countDown();}
                }catch(Exception x){android.util.Log.e("DU77","Proof",x);}
            }
        };
        client.setSocketFactory(Device75.pinned(cfg[3]));
        if(!client.connectBlocking(8,TimeUnit.SECONDS)|| !connected.await(6,TimeUnit.SECONDS))throw new IOException("Sign in failed");
    }
    private void capture(String file)throws Exception{
        Thread.sleep(1600);waitForIdleSync();
        Bitmap[] out=new Bitmap[1];
        runOnMainSync(()->{
            View v=page.findViewById(android.R.id.content);
            out[0]=Bitmap.createBitmap(v.getWidth(),v.getHeight(),Bitmap.Config.ARGB_8888);
            v.draw(new Canvas(out[0]));
        });
        try(FileOutputStream f=app.openFileOutput(file+".png",0)){out[0].compress(Bitmap.CompressFormat.PNG,100,f);}
        out[0].recycle();
    }
    @Override public void onStart(){
        Bundle result=new Bundle();boolean ok=false;
        try{
            app=getTargetContext();
            page=startActivitySync(new Intent(app,ServerActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            waitForIdleSync();Thread.sleep(700);
            CallServerService.Relay r=host();
            if(seed){
                String code=r.invite("studio","phone",false);
                if(code.isEmpty())throw new IOException("No test invitation");
                try(FileOutputStream stream=app.openFileOutput("session.tmp",0)){stream.write(code.getBytes("UTF-8"));}
                Thread.sleep(180000);
            }else{
                String[] cfg=Device75.parse(r.invite("studio","phone",false),"phone");
                signIn(cfg);
                String first=number;
                if(!first.matches("DU-[0-9]{9}"))throw new IOException("No DU number");
                client.closeBlocking();app.stopService(new Intent(app,CallServerService.class));
                Thread.sleep(2100);r=host();
                signIn(Arrays.copyOf(cfg,4));
                if(!first.equals(number) || !r.primary77("studio"))throw new IOException("Account recovery failed");
                capture("Server-77");
                runOnMainSync(()->page.getWindow().getDecorView().findViewWithTag("server77_1").performClick());
                capture("Accounts-77");
                runOnMainSync(()->page.getWindow().getDecorView().findViewWithTag("server77_2").performClick());
                capture("Alerts-77");
                client.closeBlocking();
            }
            result.putString("stream","\nOK (DU Server 77) · pinned sign-in, restart and retained account\n");ok=true;
        }catch(Throwable x){result.putString("stream","\nFAIL "+android.util.Log.getStackTraceString(x)+"\n");}
        finish(ok?Activity.RESULT_OK:Activity.RESULT_CANCELED,result);
    }
}
