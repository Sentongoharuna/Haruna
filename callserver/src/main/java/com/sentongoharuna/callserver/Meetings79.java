package com.sentongoharuna.callserver;

import org.json.JSONArray;
import org.json.JSONObject;
import java.util.*;
import java.util.function.Predicate;

/** Accessed only under the relay monitor. This router never receives chat, captions or media. */
final class Meetings79 {
    interface Dispatch { void deliver(String to, JSONObject msg) throws Exception; }
    private final Dispatch dispatch;
    private final Predicate<String> online;
    private final Predicate<String> busy;
    private final Rooms75 limits;
    private static final class Person {
        boolean co, locked, mic, camera, voiceOnly;
        long away;
        boolean moderator;
        long accumulated, entered=System.nanoTime();
        long present(){return accumulated+(entered==0?0:Math.max(0,(System.nanoTime()-entered)/1000000L));}
        void pause(){accumulated=present();entered=0;}
        void resume(){if(entered==0)entered=System.nanoTime();}
        String session=uuid();
    }
    private static final class Room {
        final String id=uuid();
        String host, speaker="", request="", requester="";
        long until;
        String plan="";
        boolean locked;
        JSONArray topics=new JSONArray();
        int topic;
        long tick,elapsed;
        long elapsed(){return elapsed+(tick==0?0:Math.max(0,(System.nanoTime()-tick)/1000000L));}
        String minutes="";
        long voteDeadline;
        final Set<String> permits=new HashSet<>();
        boolean canNote(){return !minutes.isEmpty() && permits.containsAll(members.keySet());}
        void resetMinutes(){minutes="";permits.clear();voteDeadline=0;}
        boolean manage(String name){return host.equals(name) || (members.containsKey(name) && members.get(name).moderator);}
        final List<String> hands=new ArrayList<>();
        String turn="";
        void lower(String user){hands.remove(user);if(turn.equals(user))turn="";}
        final Map<String,Long> waiting=new LinkedHashMap<>();
        final Map<String,Person> members=new LinkedHashMap<>();
        final Map<String,Long> invited=new HashMap<>();
        final Set<String> approvals=new HashSet<>();
        final Set<String> removed=new HashSet<>();
        Room(String h){host=h;members.put(h,new Person());}
        boolean admin(String h){return h.equals(host) || members.containsKey(h) && members.get(h).co;}
        boolean online(String h){Person p=members.get(h);return p!=null && p.away==0;}
        boolean all(){return !request.isEmpty() && approvals.containsAll(members.keySet());}
        void resetVote(){request="";requester="";approvals.clear();until=0;}
        void changed(){resetVote();resetMinutes();speaker="";}
    }
    private final Map<String,Room> rooms=new HashMap<>();
    private final Map<String,Room> active=new HashMap<>();
    Meetings79(Rooms75 limits, Predicate<String> online, Predicate<String> busy, Dispatch dispatch){
        this.limits=limits;this.online=online;this.busy=busy;this.dispatch=dispatch;
    }
    static String uuid(){return UUID.randomUUID().toString();}
    boolean hasPlan82(String id){for(Room r:rooms.values())if(r.plan.startsWith(id+"/"))return true;return false;}
    boolean live(String key){for(Room r:rooms.values())if(r.plan.equals(key))return true;return false;}
    int size(){return rooms.size();}
    boolean inRoom(String user){return active.containsKey(user);}
    private JSONObject out(String op,String id)throws Exception{
        return new JSONObject().put("type","group79").put("op",op).put("id",id);
    }
    private void notify(String user, String op, String id,String text)throws Exception{
        dispatch.deliver(user,out(op,id).put("notice",text));
    }
    private void roster(Room r)throws Exception{
        JSONArray list=new JSONArray();
        for(Map.Entry<String,Person> entry:r.members.entrySet()){
            String h=entry.getKey();Person p=entry.getValue();
            list.put(new JSONObject().put("name",h).put("session",p.session).put("co",p.co)
                .put("lock",p.locked).put("mic",p.mic && !p.locked).put("camera",p.camera)
                .put("moderator",p.moderator).put("attended",p.present()).put("consent",r.permits.contains(h))
                .put("voiceOnly",p.voiceOnly).put("online",p.away==0).put("yes",r.approvals.contains(h)));
        }
        JSONObject e=out("state",r.id).put("host",r.host).put("members",list)
            .put("share",r.speaker).put("vote",r.request).put("requester",r.requester).put("captions",r.all());
        e.put("plan83",r.plan.split("/",2)[0]);
        e.put("topics",r.topics).put("topic",r.topic).put("elapsed82",r.elapsed()).put("running82",r.tick!=0)
            .put("minutes",r.minutes).put("approved",r.canNote()).put("permits",r.permits.size());
        e.put("locked",r.locked).put("hands",new JSONArray(r.hands)).put("turn",r.turn);
        for(String h:r.members.keySet())if(r.online(h)){
            if(r.manage(h))dispatch.deliver(h,new JSONObject(e.toString())
                .put("waiting",new JSONArray(r.waiting.keySet())).put("invited",new JSONArray(r.invited.keySet())));
            else dispatch.deliver(h,e);
        }
    }
    private void cancel(Room r,String who,String why)throws Exception{
        boolean pending=r.waiting.remove(who)!=null;
        if(r.invited.remove(who)!=null || pending)notify(who,"cancel",r.id,why);
    }
    private void clear(Room r,String why)throws Exception{
        for(String h:new ArrayList<>(r.invited.keySet()))cancel(r,h,why);
        for(String h:new ArrayList<>(r.waiting.keySet()))cancel(r,h,why);
    }
    void cancelPlan(String id,String name)throws Exception{
        for(Room r:rooms.values())if(r.plan.startsWith(id+"/")){
            if(name.isEmpty())clear(r,"Meeting cancelled");
            else cancel(r,name,"Invitation cancelled");
            roster(r);
        }
    }
    private void request(Room r,String who,long now)throws Exception{
        if(r.locked || r.members.size()+r.waiting.size()>=8 || active.containsKey(who) ||
           r.removed.contains(who) || busy.test(who) || r.waiting.containsKey(who)){
            notify(who,"error",r.id,"Meeting locked, full or unavailable");return;
        }
        r.invited.remove(who);
        r.waiting.put(who,now+300000);
        dispatch.deliver(who,out("waiting",r.id).put("host",r.host));
        roster(r);
    }
    void planned(String who,String key,boolean owner,long now)throws Exception{planned(who,key,owner,now,null);}
    void planned(String who,String key,boolean owner,long now,JSONArray topics)throws Exception{
        Room room=null;
        for(Room r:rooms.values())if(key.equals(r.plan))room=r;
        if(!owner){
            if(room==null){notify(who,"error","","The host has not started this meeting yet");return;}
            request(room,who,now);return;
        }
        if(room!=null || active.containsKey(who) || busy.test(who) || !limits.allow("new79/"+who,now,10)){
            notify(who,"error","","Room already open or you are busy");return;
        }
        Room r=new Room(who);r.plan=key;
        if(topics!=null)r.topics=new JSONArray(topics.toString());
        rooms.put(r.id,r);active.put(who,r);roster(r);
    }
    void replay(String who,long now)throws Exception{
        for(Room r:rooms.values())if(r.invited.getOrDefault(who,0L)>now)
            dispatch.deliver(who,out("invite",r.id).put("from",r.host).put("host",r.host)
                .put("count",r.members.size()).put("until",r.invited.get(who)));
    }
    void decline(String who,String id)throws Exception{
        Room r=rooms.get(id);
        if(r!=null && r.invited.containsKey(who)){cancel(r,who,"Declined");roster(r);}
    }
    private void withdraw(String who)throws Exception{
        for(Room r:rooms.values())if(r.waiting.remove(who)!=null)roster(r);
    }
    private void exit(Room r,String who,String reason)throws Exception{
        r.lower(who);r.changed();r.members.remove(who);active.remove(who);
        notify(who,"closed",r.id,reason);
        if(r.members.isEmpty()){
            rooms.remove(r.id);
            clear(r,"Meeting ended");
            return;
        }
        if(who.equals(r.host)){
            r.host=r.members.keySet().stream().filter(r::online).filter(r::admin).findFirst()
                .orElseGet(()->r.members.keySet().stream().filter(r::online).findFirst().orElse(r.members.keySet().iterator().next()));
            r.members.get(r.host).co=false;r.members.get(r.host).moderator=false;
        }
        roster(r);
    }
    void offline(String who,long now)throws Exception{
        withdraw(who);
        Room r=active.get(who);if(r==null)return;
        r.lower(who);Person p=r.members.get(who);p.pause();p.away=now+(r.plan.isEmpty()?35000:60000);p.mic=false;p.camera=false;
        r.changed();roster(r);
    }
    void revoke(String h)throws Exception{
        Room r=active.get(h);if(r!=null)exit(r,h,"Access revoked");
        for(Room other:rooms.values()){cancel(other,h,"Access revoked");roster(other);}
    }
    void sweep(long now)throws Exception{
        for(Room r:new ArrayList<>(rooms.values())){
            for(String h:new ArrayList<>(r.invited.keySet()))if(r.invited.get(h)<=now){
                r.invited.remove(h);notify(h,"cancel",r.id,"Invitation expired");
                notify(r.host,"notice",r.id,"@"+h+" did not join");roster(r);
            }
            for(String h:new ArrayList<>(r.waiting.keySet()))if(r.waiting.get(h)<=now){
                cancel(r,h,"Waiting time expired");roster(r);
            }
            if(r.voteDeadline>0 && now>=r.voteDeadline && !r.canNote()){r.resetMinutes();roster(r);}
            if(r.until>0 && r.until<=now && !r.all()){r.resetVote();roster(r);}
            for(String h:new ArrayList<>(r.members.keySet())){
                Person p=r.members.get(h);
                if(p.away>0 && p.away<=now)exit(r,h,"Rejoin window expired");
            }
        }
    }
    void receive(String who,JSONObject m,long now)throws Exception{
        String op=m.optString("op"),id=m.optString("id"),to=m.optString("to");
        Room r=active.get(who);
        if(op.equals("create")){
            if(r!=null || busy.test(who) || !limits.allow("new79/"+who,now,10)){
                notify(who,"error",id,"Finish the current call or try again later");return;
            }
            r=new Room(who);rooms.put(r.id,r);active.put(who,r);roster(r);return;
        }
        if(op.equals("withdraw")){
            Room wait=rooms.get(id);
            if(wait!=null && wait.waiting.remove(who)!=null)roster(wait);
            return;
        }
        if(op.equals("join") || op.equals("decline")){
            Room target=rooms.get(id);
            Long expires=target==null?null:target.invited.remove(who);
            if(expires==null || expires<=now || r!=null || busy.test(who) || target.members.size()>=8 || target.removed.contains(who)){
                notify(who,"error",id,"Invitation expired or room full");return;
            }
            if(op.equals("decline")){notify(target.host,"notice",id,"@"+who+" declined");roster(target);return;}
            request(target,who,now);return;
        }
        if(r==null || !r.id.equals(id)){
            if(op.equals("rejoin"))notify(who,"closed",id,"Meeting no longer available");
            return;
        }
        Person me=r.members.get(who);
        if(op.equals("leave")){exit(r,who,"You left the call");return;}
        if(op.equals("rejoin")){
            if(me.away>0 && me.away<=now){exit(r,who,"Rejoin window expired");return;}
            me.resume();me.away=0;me.session=uuid();me.mic=false;me.camera=false;
            r.changed();roster(r);return;
        }
        if(me.away!=0)return;
        if(op.equals("moderate")){
            if(!r.host.equals(who) || !r.online(to) || who.equals(to))return;
            r.members.get(to).moderator=m.optBoolean("on");roster(r);return;
        }
        if(op.equals("timer")){
            if(!r.manage(who) || r.topics.length()==0 || m.optInt("index",-1)!=r.topic)return;
            switch(m.optString("action")){
                case "start":if(r.tick==0)r.tick=System.nanoTime();break;
                case "pause":r.elapsed=r.elapsed();r.tick=0;break;
                case "next":if(r.topic+1>=r.topics.length())return;r.topic++;r.elapsed=0;if(r.tick!=0)r.tick=System.nanoTime();break;
                case "previous":if(r.topic==0)return;r.topic--;r.elapsed=0;if(r.tick!=0)r.tick=System.nanoTime();break;
                case "reset":r.tick=0;r.elapsed=0;break;
                default:return;
            }
            roster(r);return;
        }
        if(op.equals("minuteAsk")){
            if(!r.host.equals(who) || !r.minutes.isEmpty() || r.members.size()<2 || r.members.values().stream().anyMatch(p->p.away!=0))return;
            r.minutes=uuid();r.permits.add(who);r.voteDeadline=now+60000;roster(r);return;
        }
        if(op.matches("minuteAllow|minuteStop|minuteSave")){
            if(r.minutes.isEmpty() || !r.minutes.equals(m.optString("minutes")))return;
            if(op.equals("minuteStop") || (!r.canNote() && now>=r.voteDeadline))r.resetMinutes();
            else if(op.equals("minuteAllow"))r.permits.add(who);
            else if(r.host.equals(who) && r.canNote()){
                dispatch.deliver(who,out("minuteSaved",id).put("minutes",r.minutes));r.resetMinutes();
                for(String user:r.members.keySet())notify(user,"notice",id,"Host saved private minutes");
            }
            roster(r);return;
        }
        if(op.equals("hand")){
            if(m.optBoolean("on")){
                if(!r.hands.contains(who) && !r.turn.equals(who))r.hands.add(who);
            }else r.lower(who);
            roster(r);return;
        }
        if(op.matches("grant|first|lower|done")){
            if(!r.manage(who))return;
            if(op.equals("done")){if(!r.turn.equals(to))return;r.turn="";}
            else{
                if(!r.online(to) || !r.hands.remove(to))return;
                if(op.equals("grant"))r.turn=to;
                if(op.equals("first"))r.hands.add(0,to);
            }
            roster(r);return;
        }
        if(op.equals("lock") && who.equals(r.host)){
            r.locked=m.optBoolean("on");
            if(r.locked)clear(r,"Meeting locked");
            roster(r);return;
        }
        if(op.matches("admit|deny|retract") && r.manage(who)){
            if(!op.equals("admit")){
                cancel(r,to,op.equals("deny")?"Entry declined":"Invitation cancelled");roster(r);return;
            }
            Long deadline=r.waiting.remove(to);
            if(deadline==null)return;
            if(r.locked || deadline<=now || !online.test(to) || r.removed.contains(to) ||
                r.members.size()>=8 || active.containsKey(to) || busy.test(to)){
                notify(to,"cancel",r.id,"Cannot enter now");roster(r);return;
            }
            r.members.put(to,new Person());active.put(to,r);r.changed();roster(r);return;
        }
        if(op.equals("invite")){
            if(r.locked || !r.admin(who) || r.waiting.containsKey(to) || r.members.size()+r.invited.size()+r.waiting.size()>=8 || active.containsKey(to) ||
                r.invited.containsKey(to) || r.removed.contains(to) || !online.test(to) || busy.test(to) ||
                !limits.allow("ask79/"+who,now,10) || !limits.allow("target79/"+to,now,8)){
                notify(who,"notice",id,"Cannot invite this person now · check capacity and availability");return;
            }
            r.invited.put(to,now+90000);
            dispatch.deliver(to,out("invite",id).put("until",now+90000).put("from",who).put("host",r.host).put("count",r.members.size()));
            notify(who,"notice",id,"Invited @"+to+" · 90 seconds");roster(r);return;
        }
        Person peer=r.members.get(to);
        if(op.equals("signal")){
            if(who.equals(to) || !r.online(to) || !me.session.equals(m.optString("src")) ||
                !peer.session.equals(m.optString("dst")) || !limits.allow("media79/"+who,now,480))return;
            String kind=m.optString("kind");
            if(!kind.matches("offer|answer|ice"))return;
            if((kind.equals("offer") && who.compareTo(to)>0) || (kind.equals("answer") && who.compareTo(to)<0))return;
            dispatch.deliver(to,out(op,id).put("from",who).put("kind",kind).put("src",me.session)
                .put("dst",peer.session).put("sdp",m.optString("sdp")).put("mid",m.optString("mid")).put("line",m.optInt("line")));
            return;
        }
        if(op.equals("repair")){
            if(peer==null || !peer.session.equals(m.optString("dst")) || !limits.allow("repair79/"+who,now,6))return;
            me.session=uuid();r.changed();
        }else if(op.equals("voiceOnly")){
            me.voiceOnly=m.optBoolean("on");
            if(me.voiceOnly){me.camera=false;if(who.equals(r.speaker))r.speaker="";}
        }else if(op.equals("devices")){
            me.mic=!me.locked && m.optBoolean("mic");me.camera=!me.voiceOnly && m.optBoolean("camera");
        }else if(op.matches("co|release|mute|remove")){
            if((!r.admin(who) && !(me.moderator && op.matches("mute|release"))) || peer==null ||
                r.host.equals(to) || who.equals(to) || ((peer.co || peer.moderator) && !r.host.equals(who)))return;
            if(op.equals("co")){if(!who.equals(r.host))return;peer.co=m.optBoolean("on");}
            if(op.equals("mute")){peer.locked=true;peer.mic=false;}
            if(op.equals("release"))peer.locked=false;
            if(op.equals("remove")){r.removed.add(to);exit(r,to,"Removed by a meeting host");return;}
        }else if(op.equals("ask")){
            if(!r.request.isEmpty() || r.members.size()<2 || r.members.values().stream().anyMatch(p->p.away!=0))return;
            r.request=uuid();r.requester=who;r.approvals.add(who);r.until=now+30000;
        }else if(op.equals("yes") || op.equals("stop")){
            if(r.request.isEmpty() || !r.request.equals(m.optString("vote")))return;
            if(op.equals("stop") || (!r.all() && r.until<=now))r.resetVote();
            else r.approvals.add(who);
        }else if(op.equals("share")){
            if(m.optBoolean("on")){
                if(me.voiceOnly || !r.speaker.isEmpty() || r.members.size()<2 || !me.session.equals(m.optString("src")) ||
                   !m.optString("roster").equals(String.join(",",r.members.keySet()))){
                    notify(who,"shareDenied",id,"The room changed or another screen is active");return;
                }
                r.speaker=who;me.camera=false;
            }else if(who.equals(r.speaker) || r.admin(who))r.speaker="";
            else return;
        }else if(op.equals("end") && who.equals(r.host)){
            for(String h:new ArrayList<>(r.members.keySet()))exit(r,h,"Meeting ended by host");
            return;
        }else return;
        roster(r);
    }
}
