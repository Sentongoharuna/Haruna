package com.sentongoharuna.callserver;

import android.app.*;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.*;
import com.sentongoharuna.du.Device75;
import java.net.URI;
import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;
import org.json.JSONObject;

/** Separate, notification-only device registration. It never receives SDP, audio or call notes. */
public final class WakeService extends Service {
    static volatile String state="Receiver off";
    private WebSocketClient socket;
    @Override public IBinder onBind(Intent i){return null;}
    @Override public int onStartCommand(Intent i,int flags,int id){
        NotificationManager nm=getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("du_wait","Invitation receiver",NotificationManager.IMPORTANCE_LOW));
        nm.createNotificationChannel(new NotificationChannel("du_invite","Incoming DU invitations",NotificationManager.IMPORTANCE_HIGH));
        Notification n=new Notification.Builder(this,"du_wait").setSmallIcon(android.R.drawable.sym_action_call)
            .setContentTitle("DU · invitation receiver").setContentText("Open Server 2 to disconnect").setOngoing(true).build();
        if(Build.VERSION.SDK_INT>=29)startForeground(80,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE);
        else startForeground(80,n);
        if(socket!=null)return START_NOT_STICKY;
        state="Checking receiver…";
        try{
            String code=i.getStringExtra("code");
            if(code==null || code.isEmpty())code=getSharedPreferences("wake",0).getString("saved","");
            String[] config=Device75.parse(code,"wake");
            socket=new WebSocketClient(new URI("wss://"+config[0]+":8765/v2/call")){
                @Override public void onOpen(ServerHandshake h){}
                @Override public void onMessage(String raw){
                    try{
                        JSONObject e=new JSONObject(raw);
                        switch(e.optString("type")){
                            case "challenge":send(Device75.hello(config,e.getString("nonce"),false).toString());break;
                            case "registered":
                                getSharedPreferences("wake",0).edit().putString("saved",String.join("|",java.util.Arrays.copyOf(config,4))).apply();
                                state="Listening for @"+config[1];break;
                            case "cancel":nm.cancel(81);break;
                            case "wake":
                                Intent open=new Intent().setClassName("com.sentongoharuna.pulse.camera75","com.sentongoharuna.pulse.IslandDialerActivity")
                                    .putExtra("checkSecureInvites",true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                                PendingIntent tap=PendingIntent.getActivity(WakeService.this,75,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
                                nm.notify(81,new Notification.Builder(WakeService.this,"du_invite")
                                    .setSmallIcon(android.R.drawable.sym_action_call).setContentTitle("Incoming DU invitation")
                                    .setContentText("Tap to check and answer in Camera 75").setVisibility(Notification.VISIBILITY_PRIVATE)
                                    .setContentIntent(tap).setTimeoutAfter(45000).setAutoCancel(true).build());break;
                        }
                    }catch(Exception error){close();}
                }
                @Override public void onError(Exception ex){}
                @Override public void onClose(int code,String reason,boolean remote){
                    if(socket==this){state="Disconnected · reconnect receiver";stopSelf();}
                }
            };
            socket.setSocketFactory(Device75.pinned(config[3]));socket.connect();
        }catch(Exception ex){state="Check the receiver invitation";stopSelf();}
        return START_NOT_STICKY;
    }
    @Override public void onDestroy(){
        WebSocketClient old=socket;socket=null;
        if(old!=null)old.close();
        if(state.startsWith("Listening") || state.startsWith("Checking"))state="Receiver off";
        getSystemService(NotificationManager.class).cancel(81);
        super.onDestroy();
    }
}
