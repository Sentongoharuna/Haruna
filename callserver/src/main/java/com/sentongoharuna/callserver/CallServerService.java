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

/** A manually started Android host for private or externally routed signalling. This service never handles call audio. */
public final class CallServerService extends Service {
    static final String START = "com.sentongoharuna.callserver.START";
    static final String STOP = "com.sentongoharuna.callserver.STOP";
    static volatile boolean routed=false;
    static volatile String endpoint="";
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
        boolean internet=intent.getBooleanExtra("internet",false);
        if(!Device75.address(ip)){error="Invalid address";stopSelf();return START_NOT_STICKY;}
        new Thread(()->{
            try {
                Vault77 vault=new Vault77(this);
                Relay next=new Relay(ip,8765,internet,vault);
                routed=internet;endpoint=ip;
                timer.post(()->{
                    if(!starting)return;
                    relay=next;error="";next.start();
                    timer.postDelayed(new Runnable(){
                        public void run(){if(relay==next){next.sweep();timer.postDelayed(this,2000);}}
                    },2000);
                });
            } catch(Exception e){error="Check network, server storage and Android security settings";stopSelf();}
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
        final Vault77 vault;
        final Set<WebSocket> modern=new HashSet<>(),videoClients=new HashSet<>();
        synchronized int videoCount(){
            int count=0;for(WebSocket ws:phones.values())if(videoClients.contains(ws))count++;return count;
        }
        public synchronized void persist()throws Exception{
            if(vault!=null)vault.save("accounts",policy.snapshot());
        }
        final Rooms75 policy=new Rooms75();
        final String ip,pin;
        final Map<WebSocket,String> open=new HashMap<>(),accounts=new HashMap<>();
        final Map<WebSocket,Long> pending=new HashMap<>();
        final Map<String,WebSocket> phones=new HashMap<>(),receivers=new HashMap<>();
        final Set<String> busy=new HashSet<>(),move=new HashSet<>();
        final Set<String> flags=new HashSet<>();
        final Set<WebSocket> groupClients=new HashSet<>();
        final Set<WebSocket> meetingClients=new HashSet<>();
        final Set<WebSocket> background80=new HashSet<>();
        final Planner80 planner;
        boolean groupOnline(String h){return groupClients.contains(phones.get(h)) || meetingClients.contains(receivers.get(h));}
        final Meetings79 groups=new Meetings79(policy,this::groupOnline,busy::contains,(h,msg)->{
            String op=msg.optString("op");
            boolean foreground=groupClients.contains(phones.get(h)) && !background80.contains(phones.get(h));
            if(meetingClients.contains(receivers.get(h))){
                if(op.equals("invite") && !foreground)alert(h,"groupWake80",msg.optString("id"),msg.optLong("until"));
                if(op.matches("cancel|waiting|invite") && (!op.equals("invite") || foreground))alert(h,"cancel",msg.optString("id"),0);
            }
            WebSocket dst=phones.get(h);
            if(dst!=null && dst.isOpen() && groupClients.contains(dst)){
                try{dst.send(msg.toString());}catch(org.java_websocket.exceptions.WebsocketNotConnectedException ignored){}
            }
        });
        synchronized int pending82(){return planner.queued82();}
        synchronized String activity83(){return planner.activity83();}
        synchronized int planCount(){return planner.size();}
        synchronized int groupCount(){return groups.size();}
        Relay(String ip,int port)throws Exception{
            this(ip,port,false,null);
        }
        Relay(String ip,int port,boolean publicBind,Vault77 vault)throws Exception{
            super(publicBind?new InetSocketAddress(port):new InetSocketAddress(ip,port),2);
            this.vault=vault;
            this.ip=ip;
            if(vault!=null)policy.restore(vault.read("accounts"));
            planner=new Planner80(policy,groups,(h,msg)->{
                WebSocket dst=phones.get(h);
                if("change".equals(msg.optString("op")) && (dst==null || !dst.isOpen() || !meetingClients.contains(dst))){
                    WebSocket wake=receivers.get(h);
                    if(wake!=null && wake.isOpen() && meetingClients.contains(wake))try{
                        wake.send(new JSONObject().put("type","agenda81").put("notice",msg.getString("notice"))
                            .put("id",msg.getString("id")).put("stamp",msg.optString("stamp")).put("recovered",msg.optBoolean("recovered")).toString());
                    }catch(org.java_websocket.exceptions.WebsocketNotConnectedException ignored){}
                    return;
                }
                if(dst!=null && dst.isOpen() && meetingClients.contains(dst)){
                    try{dst.send(msg.toString());}catch(org.java_websocket.exceptions.WebsocketNotConnectedException ignored){}
                }
            },json->{if(vault!=null)vault.save("meetings80",json);});
            planner.files.disk=vault;
            if(vault!=null)planner.restore(vault.read("meetings80"));
            HeldCertificate leaf=vault==null?Vault77.create(ip):vault.certificate(ip);
            pin=Device75.digest(leaf.certificate().getEncoded());
            HandshakeCertificates tls=new HandshakeCertificates.Builder().heldCertificate(leaf).build();
            setWebSocketFactory(new DefaultSSLWebSocketServerFactory(tls.sslContext()));
            setConnectionLostTimeout(20);
        }
        synchronized String invite(String handle,String role,boolean issuer){
            String ticket=policy.invite(handle,role,issuer,System.currentTimeMillis());
            return ticket.isEmpty()?"":ip+"|"+handle+"|"+role+"|"+pin+"|"+ticket;
        }
        synchronized boolean primary77(String who){
            Rooms75.Member m=policy.accounts.get("phone/"+who);
            return m!=null && !m.pub.isEmpty() && who.equals(m.owner);
        }
        synchronized int total77(){
            int n=0;for(Rooms75.Member m:policy.accounts.values())if(!m.pub.isEmpty())n++;return n;
        }
        synchronized String access(String device){
            Rooms75.Member m=policy.accounts.get(device);
            if(m==null || m.pub.isEmpty())return "";
            String[] parts=device.split("/");
            return ip+"|"+parts[1]+"|"+parts[0]+"|"+pin;
        }
        synchronized String linked(String owner,String label){
            String h=policy.link(owner,label,System.currentTimeMillis());
            return h.isEmpty()?"":ip+"|"+h+"|phone|"+pin+"|"+policy.accounts.get("phone/"+h).ticket;
        }
        synchronized String recovery(String name){
            Rooms75.Member old=policy.accounts.get("phone/"+name);
            if(old==null || !old.owner.equals(name) || old.pub.isEmpty())return "";
            boolean trusted=old.issuer;
            if(!revoke("phone/"+name))return "";
            return invite(name,"phone",trusted);
        }
        synchronized Map<String,String> enrolments(){
            Map<String,String> rows=new TreeMap<>();
            for(Map.Entry<String,Rooms75.Member> it:policy.accounts.entrySet()){
                String key=it.getKey(), name=key.substring(key.indexOf('/')+1);
                Rooms75.Member m=it.getValue();
                boolean live=(key.startsWith("phone/")?phones:receivers).containsKey(name);
                String status=live?"connected":m.pub.isEmpty()?(m.expires>System.currentTimeMillis()?"pending":"expired"):"offline";
                rows.put(key,m.label+"  ·  "+m.number+"\n@"+name+" · "+status+(m.issuer?" · issuer":"")+(m.lastSeen>0?"\nLast login · "+java.text.DateFormat.getDateTimeInstance().format(new Date(m.lastSeen)):""));
            }
            return rows;
        }
        private void drop(String key){
            String who=key.substring(key.indexOf('/')+1);
            if(key.startsWith("phone/")){
                try{groups.revoke(who);planner.revoke(who);}catch(Exception ignored){}
                for(Map.Entry<String,Rooms75.Room> entry:policy.rooms.entrySet()){
                    Rooms75.Room room=entry.getValue();
                    if(!room.a.equals(who) && !room.b.equals(who))continue;
                    WebSocket peer=phones.get(room.a.equals(who)?room.b:room.a);
                    try{if(peer!=null && peer.isOpen())peer.send(new JSONObject().put("type","rtc")
                        .put("id",entry.getKey()).put("kind","bye").put("from",who).toString());}catch(Exception ignored){}
                }
                busy.remove(who);move.remove(who);
            }
            policy.revoke(key);
            WebSocket ws=(key.startsWith("phone/")?phones:receivers).remove(who);
            if(ws!=null){open.remove(ws);ws.close(1008,"Enrolment revoked");}
        }
        synchronized boolean revoke(String account){
            Rooms75.Member old=policy.accounts.get(account);
            if(old==null)return false;
            String who=account.substring(account.indexOf('/')+1);
            if(account.equals("phone/"+old.owner)){
                for(String k:new ArrayList<>(policy.accounts.keySet()))
                    if(policy.accounts.get(k).owner.equals(who))drop(k);
            }else{
                drop(account);if(account.startsWith("phone/"))drop("wake/"+who);
            }
            try{persist();presence();return true;}
            catch(Exception ex){error="Could not save device change · check storage";return false;}
        }
        private void listDevices(WebSocket ws,String who)throws Exception{
            Rooms75.Member caller=policy.accounts.get("phone/"+who);
            if(caller==null)return;
            org.json.JSONArray rows=new org.json.JSONArray();
            for(Map.Entry<String,Rooms75.Member> row:policy.accounts.entrySet()){
                Rooms75.Member m=row.getValue();
                if(!m.owner.equals(caller.owner) || !row.getKey().startsWith("phone/"))continue;
                String h=row.getKey().substring(6);
                rows.put(new JSONObject().put("handle",h).put("label",m.label)
                    .put("state",m.pub.isEmpty()?"Awaiting sign-in":phones.containsKey(h)?"Online":"Offline")
                    .put("last",m.lastSeen).put("receiver",receivers.containsKey(h)));
            }
            ws.send(new JSONObject().put("type","devices77").put("list",rows).toString());
        }
        private void alert(String who,String type,String id,long end)throws Exception{
            WebSocket wake=receivers.get(who);
            if(wake==null || !wake.isOpen())return;
            JSONObject e=new JSONObject().put("type",type);
            if(modern.contains(wake))e.put("id",id).put("until",end);
            wake.send(e.toString());
        }
        synchronized void sweep(){
            try{groups.sweep(System.currentTimeMillis());}catch(Exception ignored){}
            long now=System.currentTimeMillis();
            for(Map.Entry<String,Rooms75.Room> en:policy.rooms.entrySet()){
                Rooms75.Room r=en.getValue();
                if(!r.answered && r.deadline<=now)try{alert(r.b,"cancel",en.getKey(),0);}catch(Exception ignored){}
            }
            policy.expire(now);
            for(WebSocket ws:new ArrayList<>(pending.keySet()))if(pending.get(ws)<now)ws.close(1008);
        }
        private void presence()throws Exception{
            Set<String> handles=new HashSet<>(phones.keySet());handles.addAll(receivers.keySet());connected=handles.size();
            for(Map.Entry<String,WebSocket> entry:phones.entrySet()){
                org.json.JSONArray list=new org.json.JSONArray();
                for(String h:handles){
                    if(h.equals(entry.getKey()))continue;
                    Rooms75.Member m=policy.accounts.get("phone/"+h);
                    if(m==null)continue;
                    boolean primary=m.owner.equals(h);
                    boolean selected=primary || !handles.contains(m.owner) && handles.stream().filter(other->{
                        Rooms75.Member a=policy.accounts.get("phone/"+other);
                        return a!=null && a.owner.equals(m.owner);
                    }).min(String::compareTo).orElse(h).equals(h);
                    list.put(new JSONObject().put("handle",h).put("number",selected?m.number:"").put("busy",busy.contains(h) || groups.inRoom(h)).put("group79",groupOnline(h))
                        .put("video78",videoClients.contains(phones.get(h))).put("push",!phones.containsKey(h)).put("move",move.contains(h)));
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
            if(e.optInt("v")>=80)meetingClients.add(ws);
            if(e.optInt("v")>=79 && role.equals("phone"))groupClients.add(ws);
            if(e.optInt("v")>=77)modern.add(ws);
            if(e.optInt("v")>=78 && role.equals("phone") && e.optBoolean("video78"))videoClients.add(ws);
            persist();
            pending.remove(ws);accounts.put(ws,who);
            boolean wake=role.equals("wake");
            WebSocket prev=(wake?receivers:phones).put(who,ws);
            if(prev!=null && prev!=ws){
                if(!wake)groups.offline(who,now);
                prev.close(1008);
            }
            Rooms75.Member m=policy.accounts.get(role+"/"+who);
            ws.send(new JSONObject().put("type","registered").put("protocol",75).put("questions",true).put("account",who)
                .put("generation",86).put("owner",m.owner).put("number",m.number)
                .put("business",m.issuer).put("turn",wake?null:Rooms75.turn(turnUrl,turnSecret,who,now)).toString());
            if(meetingClients.contains(ws))planner.replay82(who,now);
            if(wake){
                if(!phones.containsKey(who))groups.replay(who,now);
                presence();
                if(modern.contains(ws) && !phones.containsKey(who))
                    for(Map.Entry<String,Rooms75.Room> en:policy.rooms.entrySet()){
                        Rooms75.Room r=en.getValue();
                        if(!r.answered && r.deadline>now && r.b.equals(who) && !r.pending.isEmpty())alert(who,"wake",en.getKey(),r.deadline);
                    }
                return;
            }
            if(modern.contains(receivers.get(who))){
                for(Map.Entry<String,Rooms75.Room> en:policy.rooms.entrySet()){
                    Rooms75.Room r=en.getValue();
                    if(!r.answered && r.b.equals(who) && !r.pending.isEmpty())alert(who,"cancel",en.getKey(),0);
                }
            }
            settings(ws,who,e);
            if(groupClients.contains(ws))groups.replay(who,now);
            if(modern.contains(ws))listDevices(ws,who);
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
                if(receivers.get(from)==ws){
                    String rid=e.optString("id");Rooms75.Room r=policy.rooms.get(rid);
                    if(type.equals("ack82")){planner.acknowledge82(from,rid,e.optString("stamp"));return;}
                    if(type.equals("decline80")){groups.decline(from,rid);return;}
                    if(type.equals("decline77") && r!=null && r.b.equals(from) && !r.answered && r.deadline>now){
                        policy.rooms.remove(rid);
                        WebSocket caller=phones.get(r.a);
                        if(caller!=null && caller.isOpen())caller.send(new JSONObject().put("type","rtc")
                            .put("kind","bye").put("from",from).put("id",rid).toString());
                        WebSocket recipient=phones.get(from);
                        if(recipient!=null && recipient.isOpen())recipient.send(new JSONObject().put("type","rtc")
                            .put("kind","bye").put("from",r.a).put("id",rid).toString());
                        alert(from,"cancel",rid,0);
                    }
                    return;
                }
                if(phones.get(from)!=ws)return;
                if(type.equals("visible80") && meetingClients.contains(ws)){
                    if(e.optBoolean("on"))background80.remove(ws);else background80.add(ws);
                    if(policy.allow("surface/"+from,now,30))groups.replay(from,now);
                    return;
                }
                if(type.equals("plan80") && meetingClients.contains(ws)){
                    planner.receive(from,e,now);
                    if("enter".equals(e.optString("op")))presence();
                    return;
                }
                if(type.equals("group79") && groupClients.contains(ws)){
                    boolean signal="signal".equals(e.optString("op"));
                    boolean before=groups.inRoom(from);
                    int total=groups.size();
                    if(signal || policy.allow("group79/"+from,now,180))groups.receive(from,e,now);
                    if(!signal && (before!=groups.inRoom(from) || total!=groups.size() || "admit".equals(e.optString("op")) || "remove".equals(e.optString("op"))))presence();
                    return;
                }
                if(type.equals("devices77") || type.equals("link77") || type.equals("remove77")){
                    if(!policy.allow("manage/"+from,now,30))return;
                    Rooms75.Member user=policy.accounts.get("phone/"+from);
                    if(user==null)return;
                    if(type.equals("link77") && user.owner.equals(from)){
                        String code=linked(from,e.optString("label").trim());
                        ws.send(new JSONObject().put("type","link77").put("code",code).toString());
                    }
                    if(type.equals("remove77") && user.owner.equals(from)){
                        String h=e.optString("handle");
                        Rooms75.Member m=policy.accounts.get("phone/"+h);
                        if(m!=null && !h.equals(from) && m.owner.equals(from))revoke("phone/"+h);
                    }
                    listDevices(ws,from);return;
                }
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
                if("offer".equals(kind) && ((target==null && receiver==null) || busy.contains(to) || groups.inRoom(to) || groups.inRoom(from) ||
                     (target==null && !mode.equals("call")) || policy.rooms.values().stream().anyMatch(r->!r.answered &&
                        r.b.equals(to) && r.mode.equals("call") && r.deadline>now))){
                    ws.send("{\"type\":\"unavailable\"}");return;
                }
                Rooms75.Room room=policy.route(id,from,to,mode,kind,now);
                if(room==null){
                    if(kind.equals("offer"))ws.send("{\"type\":\"unavailable\"}");
                    return;
                }
                e.put("from",from);e.remove("issuerKey");e.remove("issuer");
                if(kind.equals("offer") && room.mode.equals("call")){
                    // An invitation describes intent only. Consent and video travel over the call.
                    if(!videoClients.contains(ws) || !videoClients.contains(target))e.remove("video78");
                    Rooms75.Member account=policy.accounts.get("phone/"+from);
                    if(account.issuer)e.put("issuerKey",account.pub).put("issuer",from);
                }
                if(kind.equals("question")||kind.equals("reply")){
                    String body=e.optString("body").trim();
                    if(target!=null && target.isOpen() && !body.isEmpty() && body.length()<=180)
                        target.send(new JSONObject().put("type","rtc").put("id",id).put("kind",kind).put("body",body).put("from",from).toString());
                    return;
                }
                if(("bye".equals(kind) || "answer".equals(kind)) && modern.contains(receivers.get(room.b)))alert(room.b,"cancel",id,0);
                if(target!=null && target.isOpen())target.send(e.toString());
                else if(receiver!=null && room.mode.equals("call") && room.b.equals(to) && !room.answered){
                    if(kind.equals("bye")){receiver.send("{\"type\":\"cancel\"}");return;}
                    if(room.pending.size()<48)room.pending.add(e.toString());
                    if(kind.equals("offer"))alert(to,"wake",id,room.deadline);
                }
            }catch(Exception rejected){ws.close(1008,"Invalid message");}
        }
        volatile String lastFlag="";
        @Override public synchronized void onClose(WebSocket ws,int code,String reason,boolean remote){
            pending.remove(ws);open.remove(ws);modern.remove(ws);groupClients.remove(ws);meetingClients.remove(ws);background80.remove(ws);videoClients.remove(ws);
            String name=accounts.remove(ws);
            if(name!=null){
                if(phones.remove(name,ws)){
                    planner.files.clear(name);
                    try{groups.offline(name,System.currentTimeMillis());groups.replay(name,System.currentTimeMillis());}catch(Exception ignored){}
                    busy.remove(name);move.remove(name);
                    for(Map.Entry<String,Rooms75.Room> en:policy.rooms.entrySet()){
                        Rooms75.Room r=en.getValue();
                        if(r.a.equals(name)&&!r.answered)try{alert(r.b,"cancel",en.getKey(),0);}catch(Exception ignored){}
                    }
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
