package com.sentongoharuna.callserver;

import android.app.*;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.*;
import android.net.*;
import com.sentongoharuna.du.Device75;
import java.net.URI;
import java.util.Arrays;
import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;
import org.json.JSONObject;

/** A second, receiver-only account. No caller identity, call media, notes or SDP are sent here. */
public final class WakeService extends Service {
    static volatile String state="Receiver off";
    static volatile String ringing="";
    static final String DECLINE="du.receiver.DECLINE", CLEAR="du.receiver.OPEN";
    private final Handler main=new Handler(Looper.getMainLooper());
    private WebSocketClient socket;
    private String[] config;
    private boolean stopped,online;
    private int tries;
    private NotificationManager nm;
    private ConnectivityManager network;
    private Network current;
    private final Runnable attempt=this::connect;
    private final ConnectivityManager.NetworkCallback monitor=new ConnectivityManager.NetworkCallback(){
        @Override public void onAvailable(Network n){main.post(()->{
            if(stopped)return;
            boolean changed=current!=null && !current.equals(n);current=n;
            if(changed || socket==null){drop();main.removeCallbacks(attempt);main.postDelayed(attempt,700);}
        });}
    };
    @Override public IBinder onBind(Intent i){return null;}
    @Override public void onCreate(){
        nm=getSystemService(NotificationManager.class);
        network=getSystemService(ConnectivityManager.class);
        nm.createNotificationChannel(new NotificationChannel("du_wait","Invitation receiver",NotificationManager.IMPORTANCE_LOW));
        NotificationChannel channel=new NotificationChannel("du_invite77","Incoming DU calls",NotificationManager.IMPORTANCE_HIGH);
        channel.setSound(android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_RINGTONE),
            new android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION_RINGTONE).build());
        channel.enableVibration(true);nm.createNotificationChannel(channel);
    }
    private boolean meeting;
    private void foreground(){
        Notification n=new Notification.Builder(this,"du_wait").setSmallIcon(android.R.drawable.sym_action_call)
            .setContentTitle("DU · call alerts").setContentText(state).setOnlyAlertOnce(true)
            .setContentIntent(PendingIntent.getActivity(this,79,new Intent(this,ServerActivity.class),PendingIntent.FLAG_IMMUTABLE))
            .setOngoing(true).build();
        if(Build.VERSION.SDK_INT>=29)startForeground(80,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE);
        else startForeground(80,n);
    }
    @Override public int onStartCommand(Intent i,int flags,int id){
        if(i!=null && (DECLINE.equals(i.getAction()) || CLEAR.equals(i.getAction()))){
            String room=i.getStringExtra("room");
            if(room!=null && !room.isEmpty() && ringing.equals(room)){
                if(DECLINE.equals(i.getAction()) && online && socket!=null)try{
                    socket.send(new JSONObject().put("type",meeting?"decline80":"decline77").put("id",room).toString());
                }catch(Exception ignored){}
                clear();
            }
            if(config==null)stopSelf();
            return START_NOT_STICKY;
        }
        if(config!=null)return START_STICKY;
        state="Checking receiver…";foreground();
        try{
            String code=i==null?"":i.getStringExtra("code");
            if(code==null || code.isEmpty())code=getSharedPreferences("wake",0).getString("saved","");
            config=Device75.parse(code,"wake");
            network.registerDefaultNetworkCallback(monitor);
            connect();
        }catch(Exception invalid){state="Check your receiver invitation";stopSelf();return START_NOT_STICKY;}
        return START_STICKY;
    }
    private void drop(){WebSocketClient old=socket;socket=null;online=false;if(old!=null)old.close();}
    private void retry(){
        if(stopped || config==null)return;
        long delay=Math.min(45000,1000L<<Math.min(6,tries++));
        state="Reconnecting in "+delay/1000+" s";foreground();
        main.removeCallbacks(attempt);main.postDelayed(attempt,delay);
    }
    private void connect(){
        if(stopped || socket!=null || config==null)return;
        try{
            String[] ticket=config;
            socket=new WebSocketClient(new URI("wss://"+ticket[0]+":8765/v2/call")){
                @Override public void onOpen(ServerHandshake h){}
                @Override public void onMessage(String raw){
                    try{
                        JSONObject e=new JSONObject(raw);
                        if("challenge".equals(e.optString("type"))){
                            send(Device75.hello(ticket,e.getString("nonce"),false).toString());return;
                        }
                        main.post(()->{if(socket==this && !stopped)handle(e);});
                    }catch(Exception error){close();}
                }
                @Override public void onError(Exception ex){}
                @Override public void onClose(int code,String reason,boolean remote){
                    main.post(()->{
                        if(socket!=this || stopped)return;
                        socket=null;online=false;clear();
                        if(code==1008 && !reason.isEmpty()){
                            state="Receiver access ended · check device registration";stopSelf();
                        }else retry();
                    });
                }
            };
            socket.setSocketFactory(Device75.pinned(ticket[3]));socket.setConnectionLostTimeout(18);
            WebSocketClient waiting=socket;socket.connect();
            main.postDelayed(()->{if(socket==waiting && !online){drop();retry();}},18000);
        }catch(Exception ex){drop();retry();}
    }
    private void handle(JSONObject e){
        String type=e.optString("type");
        if("registered".equals(type) && config[1].equals(e.optString("account"))){
            config=Arrays.copyOf(config,4);
            getSharedPreferences("wake",0).edit().putString("saved",String.join("|",config)).apply();
            tries=0;online=true;state="Listening for @"+config[1];foreground();return;
        }
        if(!online)return;
        String id=e.optString("id");
        if("cancel".equals(type) && (ringing.equals(id)||id.isEmpty())){clear();return;}
        if("agenda81".equals(type)){
            nm.createNotificationChannel(new NotificationChannel("du_changes81","Meeting changes",NotificationManager.IMPORTANCE_DEFAULT));
            Intent intent=new Intent("com.sentongoharuna.AGENDA81").setClassName(
                "com.sentongoharuna.pulse.camera88","com.sentongoharuna.pulse.MeetingLink80");
            Notification note=new Notification.Builder(this,"du_changes81").setSmallIcon(android.R.drawable.ic_menu_today)
                .setContentTitle(e.optString("notice","DU agenda updated")).setContentText(e.optBoolean("recovered")?"Recovered while reconnecting · open your agenda":"Open DU Camera to refresh your agenda and reminders")
                .setAutoCancel(true).setVisibility(Notification.VISIBILITY_PRIVATE)
                .setContentIntent(PendingIntent.getActivity(this,83,intent,PendingIntent.FLAG_IMMUTABLE)).build();
            try{
                if(!nm.areNotificationsEnabled()){state="Allow meeting notifications";foreground();return;}
                nm.notify(id,83,note);
                if(socket!=null)socket.send(new JSONObject().put("type","ack82").put("id",id).put("stamp",e.optString("stamp")).toString());
            }catch(Exception denied){state="Check meeting notifications";foreground();}
            return;
        }
        boolean group="groupWake80".equals(type);
        if((!group && !"wake".equals(type)) || id.equals(ringing) || !id.matches("[a-f0-9-]{36}"))return;
        long left=Math.min(group?90000:45000,e.optLong("until")-System.currentTimeMillis());
        if(left<1000)return;
        meeting=group;ringing=id;
        int immutable=PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT;
        Uri data=Uri.parse("du77://ring/"+id);
        PendingIntent open=PendingIntent.getActivity(this,75,new Intent(this,Incoming77.class)
            .setData(data).putExtra("room",id).putExtra("meeting",group).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),immutable);
        PendingIntent decline=PendingIntent.getService(this,76,new Intent(this,WakeService.class)
            .setAction(DECLINE).setData(data).putExtra("room",id),immutable);
        Notification.Builder b=new Notification.Builder(this,"du_invite77").setSmallIcon(android.R.drawable.sym_action_call)
            .setContentTitle(group?"DU group invitation":"Incoming DU call").setContentText(group?"Review before requesting entry":"Open to review and answer")
            .setVisibility(Notification.VISIBILITY_PRIVATE).setCategory(Notification.CATEGORY_CALL)
            .setOngoing(true).setContentIntent(open).setTimeoutAfter(left);
        b.addAction(android.R.drawable.ic_menu_close_clear_cancel,"Decline",decline)
            .addAction(android.R.drawable.sym_action_call,"Open call",open);
        if(Build.VERSION.SDK_INT<34 || nm.canUseFullScreenIntent())b.setFullScreenIntent(open,true);
        try{nm.notify(81,b.build());}catch(SecurityException denied){state="Allow incoming notifications";foreground();}
        main.postDelayed(()->{if(id.equals(ringing))clear();},left);
    }
    private void clear(){ringing="";nm.cancel(81);}
    @Override public void onDestroy(){
        stopped=true;drop();main.removeCallbacksAndMessages(null);
        try{network.unregisterNetworkCallback(monitor);}catch(Exception ignored){}
        if(!state.startsWith("Check") && !state.startsWith("Receiver access"))state="Receiver off";
        clear();super.onDestroy();
    }
}
