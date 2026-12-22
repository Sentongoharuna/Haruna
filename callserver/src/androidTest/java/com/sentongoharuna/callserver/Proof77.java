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
    private volatile String ended="";
    private WebSocketClient client;
    private volatile String group="";
    @Override public void onCreate(Bundle b){
        super.onCreate(b);seed="true".equals(b.getString("seed77"));start();
    }
    private CallServerService.Relay host()throws Exception{
        app.startForegroundService(new Intent(app,CallServerService.class).setAction(CallServerService.START).putExtra("address","127.0.0.1"));
        for(int i=0;i<100 && !CallServerService.running;i++)Thread.sleep(120);
        if(!CallServerService.running)throw new IOException("Could not start "+CallServerService.error);
        return CallServerService.relay;
    }
    private volatile String planId="";
    private void expectUpdate(String expected)throws Exception{
        for(int j=0;j<60;j++){
            for(android.service.notification.StatusBarNotification entry:getTargetContext().getSystemService(NotificationManager.class).getActiveNotifications()){
                Notification n=entry.getNotification();
                if(entry.getId()==83 && expected.contentEquals(n.extras.getCharSequence(Notification.EXTRA_TITLE,""))){
                    if(n.extras.toString().contains("Secret subject"))throw new IOException("Private title leaked");
                    return;
                }
            }
            Thread.sleep(120);
        }
        throw new IOException("Missing receiver update "+expected);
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
                    else if(e.optString("type").equals("plan80") && !e.optString("focus").isEmpty())planId=e.getString("focus");
                    else if(e.optString("type").equals("group79") && e.optString("op").equals("state"))group=e.getString("id");
                    else if(e.optString("kind").equals("bye"))ended=e.getString("id");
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
            if(!seed)capture("Start-77");
            CallServerService.Relay r=host();
            if(seed){
                try(FileOutputStream stream=app.openFileOutput("third.tmp",0)){
                    stream.write(r.invite("studioeast","phone",false).getBytes("UTF-8"));
                }
                try(FileOutputStream stream=app.openFileOutput("peer.tmp",0)){
                    stream.write(r.invite("office","phone",false).getBytes("UTF-8"));
                }
                String code=r.invite("studio","phone",false);
                if(code.isEmpty())throw new IOException("No test invitation");
                try(FileOutputStream stream=app.openFileOutput("session.tmp",0)){stream.write(code.getBytes("UTF-8"));}
                Thread.sleep(260000);
            }else{
                String[] cfg=Device75.parse(r.invite("studio","phone",false),"phone");
                signIn(cfg);
                String first=number;
                String wall=java.time.LocalDateTime.now(java.time.ZoneId.of("Africa/Kampala")).plusMinutes(10)
                    .format(java.time.format.DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm",java.util.Locale.ROOT));
                client.send(new JSONObject().put("type","plan80").put("op","save").put("wall",wall)
                    .put("zone","Africa/Kampala").put("repeat","weekly").put("title","Studio planning").toString());
                for(int j=0;j<60 && r.planCount()!=1;j++)Thread.sleep(100);
                if(r.planCount()!=1)throw new IOException("Schedule failed");
                if(!first.matches("DU-[0-9]{9}"))throw new IOException("No DU number");
                client.closeBlocking();app.stopService(new Intent(app,CallServerService.class));
                Thread.sleep(2100);r=host();
                signIn(Arrays.copyOf(cfg,4));
                if(!first.equals(number) || !r.primary77("studio"))throw new IOException("Account recovery failed");
                if(r.planCount()!=1)throw new IOException("Schedule recovery failed");
                capture("Server-77");
                runOnMainSync(()->page.getWindow().getDecorView().findViewWithTag("server77_1").performClick());
                capture("Accounts-77");
                runOnMainSync(()->page.getWindow().getDecorView().findViewWithTag("server77_2").performClick());
                client.closeBlocking();
                Thread.sleep(800);
                app.startForegroundService(new Intent(app,WakeService.class)
                    .putExtra("code",r.invite("studio","wake",false)));
                for(int step=0;step<80 && !WakeService.state.startsWith("Listening");step++)Thread.sleep(150);
                if(!WakeService.state.startsWith("Listening"))throw new IOException("Receiver did not start");
                signIn(Device75.parse(r.invite("office","phone",false),"phone"));
                capture("Alerts-77");
                planId="";
                client.send(new JSONObject().put("type","plan80").put("op","save").put("wall",wall)
                    .put("zone","Africa/Kampala").put("repeat","weekly").put("title","Secret subject").toString());
                for(int j=0;j<60 && planId.isEmpty();j++)Thread.sleep(100);
                if(planId.isEmpty())throw new IOException("No meeting id");
                JSONObject change=new JSONObject().put("type","plan80").put("id",planId).put("to","studio");
                client.send(change.put("op","issue").toString());expectUpdate("New meeting invitation");
                long stamp=java.time.LocalDateTime.parse(wall).atZone(java.time.ZoneId.of("Africa/Kampala")).toInstant().toEpochMilli();
                client.send(change.put("op","move").put("at",stamp).put("newAt",stamp+1200000).toString());
                expectUpdate("Meeting time changed");
                app.stopService(new Intent(app,WakeService.class));
                for(int j=0;j<60 && !WakeService.state.equals("Receiver off");j++)Thread.sleep(100);
                Thread.sleep(400);
                client.send(change.put("op","delete").toString());
                for(int j=0;j<60 && r.pending82()==0;j++)Thread.sleep(100);
                if(r.pending82()==0)throw new IOException("Missing offline update");
                app.startForegroundService(new Intent(app,WakeService.class));
                expectUpdate("Meeting cancelled");
                for(int j=0;j<60 && r.pending82()>0;j++)Thread.sleep(100);
                if(r.pending82()!=0)throw new IOException("Unacknowledged update");
                String id=java.util.UUID.randomUUID().toString();
                client.send(new JSONObject().put("type","rtc").put("kind","offer").put("mode","call")
                    .put("id",id).put("to","studio").put("name","Do not show").toString());
                for(int step=0;step<60 && !id.equals(WakeService.ringing);step++)Thread.sleep(100);
                if(!id.equals(WakeService.ringing))throw new IOException("Invitation not received");
                Thread.sleep(800);
                boolean notification=false;
                for(android.service.notification.StatusBarNotification n:app.getSystemService(NotificationManager.class).getActiveNotifications()){
                    if(n.getId()!=81)continue;
                    Notification a=n.getNotification();
                    if(a.actions==null || a.actions.length!=2 || a.extras.toString().contains("Do not show"))throw new IOException("Private notification failed");
                    notification=true;
                }
                if(!notification)throw new IOException("No active notification");
                page=startActivitySync(new Intent(app,Incoming77.class).putExtra("room",id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                capture("Incoming-77");
                runOnMainSync(()->page.getWindow().getDecorView().findViewWithTag("decline77").performClick());
                for(int step=0;step<70 && !id.equals(ended);step++)Thread.sleep(100);
                if(!id.equals(ended)|| !WakeService.ringing.isEmpty())throw new IOException("Decline did not reach caller");
                client.send(new JSONObject().put("type","group79").put("op","create").toString());
                for(int j=0;j<60 && group.isEmpty();j++)Thread.sleep(100);
                if(group.isEmpty())throw new IOException("No host room");
                JSONObject target=new JSONObject().put("type","group79").put("op","invite").put("id",group).put("to","studio");
                client.send(target.toString());
                for(int j=0;j<60 && !group.equals(WakeService.ringing);j++)Thread.sleep(100);
                if(!group.equals(WakeService.ringing))throw new IOException("Group receiver alert missed");
                page=startActivitySync(new Intent(app,Incoming77.class).putExtra("room",group).putExtra("meeting",true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                capture("GroupAlert-77");
                client.send(target.put("op","retract").toString());
                for(int j=0;j<60 && !WakeService.ringing.isEmpty();j++)Thread.sleep(100);
                if(!WakeService.ringing.isEmpty())throw new IOException("Group withdrawal failed");
                client.closeBlocking();app.stopService(new Intent(app,WakeService.class));
            }
            result.putString("stream","\nOK (DU Server 77) · pinned sign-in, restart, retained account, notification, remote decline, schedule recovery, offline cancellation replay, update acknowledgement, group alert and retraction\n");ok=true;
        }catch(Throwable x){result.putString("stream","\nFAIL "+android.util.Log.getStackTraceString(x)+"\n");}
        finish(ok?Activity.RESULT_OK:Activity.RESULT_CANCELED,result);
    }
}
