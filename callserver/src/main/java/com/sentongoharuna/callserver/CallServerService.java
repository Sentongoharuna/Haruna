package com.sentongoharuna.callserver;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import org.java_websocket.WebSocket;
import org.java_websocket.handshake.ClientHandshake;
import org.java_websocket.server.WebSocketServer;
import org.json.JSONObject;
import java.net.InetSocketAddress;
import java.util.*;
import com.sentongoharuna.du.Device75;
import org.java_websocket.server.DefaultSSLWebSocketServerFactory;
import okhttp3.tls.HeldCertificate;
import okhttp3.tls.HandshakeCertificates;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** A manually started LAN signalling relay. This service never handles call audio. */
public final class CallServerService extends Service {
    static final String START = "com.sentongoharuna.callserver.START";
    static final String STOP = "com.sentongoharuna.callserver.STOP";
    static volatile boolean running = false;
    static volatile Relay relay;
    static volatile String turnUrl="",turnSecret="";
    static volatile int reports=0;
    static volatile boolean starting=false;
    private final android.os.Handler timer=new android.os.Handler(android.os.Looper.getMainLooper());
    static volatile int connected = 0;
    static volatile String error = "";


    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && STOP.equals(intent.getAction())) {
            stopSelf(); return START_NOT_STICKY;
        }
        if (running || starting) return START_NOT_STICKY;
        starting=true;
        getSystemService(NotificationManager.class).createNotificationChannel(
            new NotificationChannel("du_server", "DU Call Server", NotificationManager.IMPORTANCE_LOW));
        Intent stop = new Intent(this, CallServerService.class).setAction(STOP);
        PendingIntent stopIntent = PendingIntent.getService(this, 1, stop,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification notification = new Notification.Builder(this, "du_server")
            .setSmallIcon(android.R.drawable.stat_sys_upload)
            .setContentTitle("DU Call Server · Private rooms")
            .setContentText("Encrypted signalling · Stop ends this session")
            .setOngoing(true).addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop", stopIntent).build();
        if (Build.VERSION.SDK_INT >= 29)
            startForeground(9, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE);
        else startForeground(9, notification);
        String ip=intent.getStringExtra("address");
        new Thread(()->{
            try {
                Relay next=new Relay(ip,8765);
                timer.post(()->{
                    if(!starting)return;
                    relay=next;error="";next.start();
                    timer.postDelayed(new Runnable(){
                        public void run(){if(relay==next){next.sweep();timer.postDelayed(this,2000);}}
                    },2000);
                });
            } catch(Exception e){error="Could not start TLS · check Wi-Fi";stopSelf();}
        },"du-server-tls").start();
        return START_NOT_STICKY;
    }
    @Override public void onDestroy(){
        starting=false;running=false;timer.removeCallbacksAndMessages(null);
        Relay old=relay;relay=null;connected=0;reports=0;turnSecret="";turnUrl="";
        if(old!=null)new Thread(()->{try{old.stop(1000);}catch(Exception ignored){}}).start();
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent intent){return null;}

    static final class Relay extends WebSocketServer {
        final Rooms75 policy=new Rooms75();
        final String ip,pin;
        final Map<WebSocket,String> open=new HashMap<>(),accounts=new HashMap<>();
        final Map<WebSocket,Long> pending=new HashMap<>();
        final Map<String,WebSocket> phones=new HashMap<>(),receivers=new HashMap<>();
        final Set<String> busy=new HashSet<>(),move=new HashSet<>();
        final Set<String> flags=new HashSet<>();
        Relay(String ip,int port)throws Exception{
            super(new InetSocketAddress(ip,port),2);
            this.ip=ip;
            HeldCertificate leaf=new HeldCertificate.Builder().commonName("DU Call Server 3")
                .addSubjectAlternativeName(ip).duration(30,java.util.concurrent.TimeUnit.DAYS).build();
            pin=Device75.digest(leaf.certificate().getEncoded());
            HandshakeCertificates tls=new HandshakeCertificates.Builder().heldCertificate(leaf).build();
            setWebSocketFactory(new DefaultSSLWebSocketServerFactory(tls.sslContext()));
            setConnectionLostTimeout(20);
        }
        synchronized String invite(String handle,String role,boolean issuer){
            String ticket=policy.invite(handle,role,issuer,System.currentTimeMillis());
            return ticket.isEmpty()?"":ip+"|"+handle+"|"+role+"|"+pin+"|"+ticket;
        }
        synchronized Map<String,String> enrolments(){
            Map<String,String> rows=new TreeMap<>();
            for(Map.Entry<String,Rooms75.Member> it:policy.accounts.entrySet()){
                String key=it.getKey(), name=key.substring(key.indexOf('/')+1);
                Rooms75.Member m=it.getValue();
                boolean live=(key.startsWith("phone/")?phones:receivers).containsKey(name);
                String status=live?"connected":m.pub.isEmpty()?(m.expires>System.currentTimeMillis()?"pending":"expired"):"offline";
                rows.put(key,key+" · "+status+(m.issuer?" · issuer":"")+(m.lastSeen>0?"\nLast login · "+java.text.DateFormat.getDateTimeInstance().format(new Date(m.lastSeen)):""));
            }
            return rows;
        }
        synchronized void revoke(String account){
            if(!policy.revoke(account))return;
            String who=account.substring(account.indexOf('/')+1);
            WebSocket ws=(account.startsWith("phone/")?phones:receivers).get(who);
            if(ws!=null){open.remove(ws);ws.close(1008,"Enrolment revoked");}
        }
        synchronized void sweep(){
            long now=System.currentTimeMillis();
            policy.expire(now);
            for(WebSocket ws:new ArrayList<>(pending.keySet()))if(pending.get(ws)<now)ws.close(1008);
        }
        private void presence()throws Exception{
            Set<String> handles=new HashSet<>(phones.keySet());handles.addAll(receivers.keySet());connected=handles.size();
            for(Map.Entry<String,WebSocket> entry:phones.entrySet()){
                org.json.JSONArray list=new org.json.JSONArray();
                for(String h:handles){
                    if(h.equals(entry.getKey()))continue;
                    list.put(new JSONObject().put("handle",h).put("busy",busy.contains(h))
                        .put("push",!phones.containsKey(h)).put("move",move.contains(h)));
                }
                if(entry.getValue().isOpen())entry.getValue().send(new JSONObject().put("type","presence")
                    .put("devices",connected).put("wake",receivers.containsKey(entry.getKey())).put("list",list).toString());
            }
        }
        private void settings(WebSocket ws,String who,JSONObject e)throws Exception{
            if(e.optBoolean("move"))move.add(who);else move.remove(who);
            if(e.optBoolean("busy"))busy.add(who);else busy.remove(who);
            presence();
        }
        private String address(WebSocket ws){return ws.getRemoteSocketAddress().getAddress().getHostAddress();}
        @Override public synchronized void onOpen(WebSocket ws,ClientHandshake hs){
            long now=System.currentTimeMillis();
            if(!"/v2/call".equals(hs.getResourceDescriptor()) || open.size()>=80 ||
                !policy.allow("login/"+address(ws),now,12)){ws.close(1008);return;}
            String challenge=Device75.random();
            open.put(ws,challenge);pending.put(ws,now+12000);
            ws.send("{\"type\":\"challenge\",\"nonce\":\""+challenge+"\"}");
        }
        private void register(WebSocket ws,JSONObject e,long now)throws Exception{
            String role=e.optString("role"),who=e.optString("account"),nonce=open.get(ws);
            if(nonce==null || pending.getOrDefault(ws,0L)<now || !role.matches("phone|wake") ||
                !policy.authenticate(pin,nonce,who,role,e.optString("ticket"),e.optString("pub"),e.optString("signature"),now)){
                ws.close(1008,"Device invitation rejected");return;
            }
            pending.remove(ws);accounts.put(ws,who);
            boolean wake=role.equals("wake");
            WebSocket prev=(wake?receivers:phones).put(who,ws);
            if(prev!=null && prev!=ws)prev.close(1008);
            Rooms75.Member m=policy.accounts.get(role+"/"+who);
            ws.send(new JSONObject().put("type","registered").put("protocol",75).put("questions",true).put("account",who)
                .put("business",m.issuer).put("turn",wake?null:Rooms75.turn(turnUrl,turnSecret,who,now)).toString());
            if(wake){presence();return;}
            settings(ws,who,e);
            policy.expire(now);
            for(Rooms75.Room r:policy.rooms.values())if(r.b.equals(who)){
                for(String message:r.pending)ws.send(message);
                r.pending.clear();
            }
        }
        @Override public synchronized void onMessage(WebSocket ws,String text){
            if(!open.containsKey(ws) || text.length()>24576){ws.close(1009);return;}
            long now=System.currentTimeMillis();
            try{
                JSONObject e=new JSONObject(text);
                String type=e.optString("type"),from=accounts.get(ws);
                if(from==null){
                    if(type.equals("hello"))register(ws,e,now);else ws.close(1008);
                    return;
                }
                if(phones.get(from)!=ws)return;
                if(type.equals("status")){
                    if(policy.allow("state/"+from,now,120))settings(ws,from,e);
                    return;
                }
                if(type.equals("renew")){
                    ws.send(new JSONObject().put("type","renew").put("turn",Rooms75.turn(turnUrl,turnSecret,from,now)).toString());return;
                }
                String id=e.optString("id");
                if(type.equals("report")){
                    Rooms75.Room r=policy.rooms.get(id);
                    if(r!=null && r.b.equals(from) && flags.add(id)){
                        reports++;lastFlag=r.a;
                        ws.send("{\"type\":\"reported\"}");
                    }
                    return;
                }
                if(!type.equals("rtc"))return;
                String to=e.optString("to"),kind=e.optString("kind"),mode=e.optString("mode");
                WebSocket target=phones.get(to),receiver=receivers.get(to);
                if((target==null && receiver==null) || ("offer".equals(kind)&&busy.contains(to))){
                    ws.send("{\"type\":\"unavailable\"}");return;
                }
                Rooms75.Room room=policy.route(id,from,to,mode,kind,now);
                if(room==null){
                    if(kind.equals("offer"))ws.send("{\"type\":\"unavailable\"}");
                    return;
                }
                e.put("from",from);e.remove("issuerKey");e.remove("issuer");
                if(kind.equals("offer") && room.mode.equals("call")){
                    Rooms75.Member account=policy.accounts.get("phone/"+from);
                    if(account.issuer)e.put("issuerKey",account.pub).put("issuer",from);
                }
                if(kind.equals("question")||kind.equals("reply")){
                    String body=e.optString("body").trim();
                    if(target!=null && target.isOpen() && !body.isEmpty() && body.length()<=180)
                        target.send(new JSONObject().put("type","rtc").put("id",id).put("kind",kind).put("body",body).put("from",from).toString());
                    return;
                }
                if(target!=null && target.isOpen())target.send(e.toString());
                else if(receiver!=null && room.mode.equals("call") && room.b.equals(to) && !room.answered){
                    if(kind.equals("bye")){receiver.send("{\"type\":\"cancel\"}");return;}
                    if(room.pending.size()<48)room.pending.add(e.toString());
                    if(kind.equals("offer"))receiver.send("{\"type\":\"wake\"}");
                }
            }catch(Exception rejected){ws.close(1008,"Invalid message");}
        }
        volatile String lastFlag="";
        @Override public synchronized void onClose(WebSocket ws,int code,String reason,boolean remote){
            pending.remove(ws);open.remove(ws);
            String name=accounts.remove(ws);
            if(name!=null){
                if(phones.remove(name,ws)){
                    busy.remove(name);move.remove(name);
                    policy.rooms.values().removeIf(r->r.a.equals(name)&&!r.answered);
                }
                receivers.remove(name,ws);
                try{presence();}catch(Exception ignored){}
            }
        }
        @Override public void onError(WebSocket ws,Exception ex){
            if(ws==null){error="Server error · check network and port 8765";starting=false;running=false;}
        }
        @Override public void onStart(){running=true;starting=false;}
    }
}
