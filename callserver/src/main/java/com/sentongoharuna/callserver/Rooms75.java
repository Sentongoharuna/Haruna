package com.sentongoharuna.callserver;

import com.sentongoharuna.du.Device75;
import java.util.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.json.JSONObject;

/** State is scoped to one explicit server session. No shared credential or message log. */
final class Rooms75 {
    static final class Member {
        String pub="",ticket=Device75.random();
        final long expires;
        long lastSeen;
        final boolean issuer;
        Member(long now,boolean issuer){expires=now+300000L;this.issuer=issuer;}
    }
    static final class Room {
        final String a,b,mode;
        long deadline;
        boolean answered=false;
        int questions=0,replies=0;
        final List<String> pending=new ArrayList<>();
        Room(String a,String b,String mode,long now){this.a=a;this.b=b;this.mode=mode;deadline=now+45000;}
        boolean owns(String x,String y){return (a.equals(x)&&b.equals(y))||(a.equals(y)&&b.equals(x));}
    }
    final Map<String,Member> accounts=new HashMap<>();
    final Map<String,Room> rooms=new HashMap<>();
    final Map<String,Deque<Long>> limits=new HashMap<>();
    final Set<String> spent=new HashSet<>();
    synchronized String invite(String handle,String role,boolean issuer,long now){
        if(!handle.matches("[a-zA-Z0-9_.-]{3,48}") || !("phone".equals(role)||"wake".equals(role)))return "";
        String id=role+"/"+handle;
        Member old=accounts.get(id);
        if(old!=null && !old.pub.isEmpty())return "";
        if(old==null && accounts.size()>=128)return "";
        Member m=new Member(now,issuer&&role.equals("phone"));accounts.put(id,m);
        return m.ticket;
    }
    synchronized boolean authenticate(String pin,String challenge,String handle,String role,String token,
                                      String pub,String signature,long now){
        Member m=accounts.get(role+"/"+handle);
        if(m==null || !handle.matches("[a-zA-Z0-9_.-]{3,48}") ||
            !Device75.verify(pub,Device75.proof(pin,challenge,handle,role),signature))return false;
        if(!m.pub.isEmpty()){if(!m.pub.equals(pub))return false;m.lastSeen=now;return true;}
        if(now>=m.expires || token.isEmpty() || !m.ticket.equals(token))return false;
        m.pub=pub;m.lastSeen=now;m.ticket="";return true;
    }
    synchronized boolean allow(String id,long now,int count){
        if(limits.size()>2048 && !limits.containsKey(id))return false;
        Deque<Long> q=limits.computeIfAbsent(id,k->new ArrayDeque<>());
        while(!q.isEmpty() && now-q.peekFirst()>=60000L)q.removeFirst();
        if(q.size()>=count)return false;
        q.addLast(now);return true;
    }
    synchronized void expire(long now){
        rooms.values().removeIf(r->r.deadline<=now);
        limits.values().removeIf(q->q.isEmpty() || now-q.peekLast()>60000);
    }
    synchronized Room route(String id,String from,String to,String mode,String kind,long now){
        expire(now);
        if(!id.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")||from.equals(to))return null;
        Room r=rooms.get(id);
        if(kind.equals("offer")){
            if(spent.size()>=10000 || spent.contains(id) || rooms.size()>=128 ||
                !(mode.equals("call")||mode.equals("pair")) ||
                !allow("invite/"+from,now,6)||!allow("target/"+to,now,10))return null;
            r=new Room(from,to,mode,now);rooms.put(id,r);spent.add(id);return r;
        }
        if(r==null || !r.owns(from,to))return null;
        if(!r.answered && r.mode.equals("call")){
            if(kind.equals("question") && from.equals(r.b) && r.questions==r.replies && r.questions<4){r.questions++;return r;}
            if(kind.equals("reply") && from.equals(r.a) && r.replies<r.questions){r.replies++;return r;}
        }
        if(kind.equals("answer") && r.b.equals(from) && !r.answered){
            r.answered=true;r.deadline=now+3600000L;return r;
        }
        if(kind.equals("bye")){rooms.remove(id);return r;}
        if(kind.equals("ice") && allow("ice/"+from+"/"+id,now,128))return r;
        return null;
    }
    synchronized boolean revoke(String key){
        if(accounts.remove(key)==null)return false;
        String user=key.substring(key.indexOf('/')+1);
        if(key.startsWith("phone/"))rooms.values().removeIf(r->r.a.equals(user)||r.b.equals(user));
        return true;
    }
    static JSONObject turn(String uri,String secret,String who,long now)throws Exception{
        if(!uri.matches("turns:[A-Za-z0-9.-]+:[0-9]{2,5}([?]transport=tcp)?") || secret.length()<20)return null;
        long expires=now/1000+600;
        String name=expires+":"+who;
        Mac mac=Mac.getInstance("HmacSHA1");mac.init(new SecretKeySpec(secret.getBytes("UTF-8"),"HmacSHA1"));
        return new JSONObject().put("url",uri).put("name",name).put("expires",expires)
            .put("password",Base64.getEncoder().encodeToString(mac.doFinal(name.getBytes("UTF-8"))));
    }
}
