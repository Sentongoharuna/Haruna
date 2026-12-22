package com.sentongoharuna.callserver;

import com.sentongoharuna.du.Device75;
import java.util.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.json.JSONObject;

/** Only enrolled public keys and identities survive a restart. Rooms and secrets stay transient. */
final class Rooms75 {
    static final class Member {
        String pub="",ticket=Device75.random(),owner="",number="",label="";
        final long expires;
        long lastSeen;
        final boolean issuer;
        Member(long now,boolean issuer){expires=now+300000L;this.issuer=issuer;}
    }
    static final class Room {
        final String a,b,mode;
        long deadline;
        boolean answered=false;
        int questions=0,replies=0; boolean restarting=false;
        final List<String> pending=new ArrayList<>();
        Room(String a,String b,String mode,long now){this.a=a;this.b=b;this.mode=mode;deadline=now+45000;}
        boolean owns(String x,String y){return (a.equals(x)&&b.equals(y))||(a.equals(y)&&b.equals(x));}
    }
    final Map<String,Member> accounts=new HashMap<>();
    final Map<String,Room> rooms=new HashMap<>();
    final Map<String,Deque<Long>> limits=new HashMap<>();
    final Set<String> spent=new HashSet<>();
    final Map<String,String> numbers=new HashMap<>();
    private final java.security.SecureRandom rng=new java.security.SecureRandom();
    private String number(String owner){
        if(!numbers.containsKey(owner)){
            String n;
            do{n="DU-"+(100000000+rng.nextInt(900000000));}while(numbers.containsValue(n));
            numbers.put(owner,n);
        }
        return numbers.get(owner);
    }
    synchronized String link(String owner,String label,long now){
        Member home=accounts.get("phone/"+owner);
        if(home==null || home.pub.isEmpty() || !home.owner.equals(owner) ||
           !allow("link/"+owner,now,4) || !label.matches("[a-zA-Z0-9 _.-]{1,28}"))return "";
        int n=0;
        for(Member m:accounts.values())if(owner.equals(m.owner) && (!m.pub.isEmpty() || m.expires>now))n++;
        if(n>=12)return "";
        String name;
        do{name=owner.substring(0,Math.min(owner.length(),34))+"-"+Device75.random().substring(0,10);}
        while(accounts.containsKey("phone/"+name));
        Member m=new Member(now,false);m.owner=owner;m.number=home.number;m.label=label;
        accounts.put("phone/"+name,m);return name;
    }
    synchronized String snapshot()throws Exception{
        org.json.JSONArray out=new org.json.JSONArray();
        for(Map.Entry<String,Member> e:accounts.entrySet()){
            Member m=e.getValue();
            if(!m.pub.isEmpty())out.put(new JSONObject().put("key",e.getKey()).put("pub",m.pub)
                .put("owner",m.owner).put("number",m.number).put("issuer",m.issuer)
                .put("seen",m.lastSeen).put("label",m.label));
        }
        return new JSONObject().put("profiles",out).put("numbers",new JSONObject(numbers)).toString();
    }
    synchronized void restore(String state)throws Exception{
        if(state.isEmpty())return;
        JSONObject doc=new JSONObject(state),map=doc.getJSONObject("numbers");
        for(Iterator<String> iter=map.keys();iter.hasNext();){String k=iter.next();numbers.put(k,map.getString(k));}
        org.json.JSONArray rows=doc.getJSONArray("profiles");
        for(int i=0;i<rows.length();i++){
            JSONObject e=rows.getJSONObject(i);Member m=new Member(0,e.getBoolean("issuer"));
            m.ticket="";m.pub=e.getString("pub");m.owner=e.getString("owner");m.number=e.getString("number");
            m.label=e.getString("label");m.lastSeen=e.getLong("seen");
            if(!m.pub.isEmpty())accounts.put(e.getString("key"),m);
        }
    }
    synchronized String invite(String handle,String role,boolean issuer,long now){
        if(!handle.matches("[a-zA-Z0-9_.-]{3,48}") || !("phone".equals(role)||"wake".equals(role)))return "";
        String id=role+"/"+handle;
        Member old=accounts.get(id);
        if(old!=null && !old.pub.isEmpty())return "";
        if(old==null && accounts.size()>=128)return "";
        Member m=new Member(now,issuer&&role.equals("phone"));
        Member main=accounts.get("phone/"+handle);
        m.owner=main!=null?main.owner:handle;m.number=number(m.owner);
        m.label=role.equals("wake")?"Alert receiver":main!=null?main.label:"Primary phone";
        accounts.put(id,m);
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
        accounts.values().removeIf(m->m.pub.isEmpty() && m.expires<=now);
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
        if(r.answered && r.mode.equals("call")){
            if(kind.equals("recheck") && from.equals(r.b) && allow("check/"+id,now,5))return r;
            if(kind.equals("restart_offer") && from.equals(r.a) && allow("restart/"+id,now,5)){
                r.restarting=true;return r;
            }
            if(kind.equals("restart_answer") && from.equals(r.b) && r.restarting){r.restarting=false;return r;}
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
