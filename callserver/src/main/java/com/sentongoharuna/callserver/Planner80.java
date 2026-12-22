package com.sentongoharuna.callserver;

import com.sentongoharuna.du.Device75;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.json.*;

/** Runs under Relay's monitor. Stored separately from the transient media rooms. */
final class Planner80 {
    interface Store { void write(String json) throws Exception; }
    private final Rooms75 accounts;
    private final Meetings79 groups;
    private final Meetings79.Dispatch send;
    private final Store store;
    final Files83 files=new Files83();
    String activity83(){
        int actions=0,docs=0;
        for(Iterator<String> it=plans.keys();it.hasNext();){
            JSONObject p=plans.optJSONObject(it.next());JSONArray t=p.optJSONArray("tasks83"),f=p.optJSONArray("files83");
            if(t!=null)for(int i=0;i<t.length();i++)if(!t.optJSONObject(i).optBoolean("done"))actions++;
            if(f!=null)docs+=f.length();
        }
        return actions+" open tasks    ·    "+docs+" files";
    }
    private JSONObject plans=new JSONObject();
    private JSONObject pending=new JSONObject();
    Planner80(Rooms75 a,Meetings79 g,Meetings79.Dispatch d,Store s){
        accounts=a;groups=g;send=d;store=s;
    }
    void restore(String saved)throws Exception{
        JSONObject data=saved.isEmpty()?new JSONObject():new JSONObject(saved);
        plans=data.has("schedules82")?data.getJSONObject("schedules82"):data;
        pending=data.has("updates82")?data.getJSONObject("updates82"):new JSONObject();
    }
    int size(){return plans.length();}
    private String key(String user){
        Rooms75.Member m=accounts.accounts.get("phone/"+user);
        return m==null?"":m.pub;
    }
    private boolean eligible(JSONObject p,String who)throws Exception{
        String owner=p.getString("owner");
        if(!key(owner).equals(p.getString("key")))return false;
        JSONObject g=p.getJSONObject("guests").optJSONObject(who);
        return owner.equals(who) || (g!=null && key(who).equals(g.getString("key")));
    }
    private JSONObject out(String op)throws Exception{return new JSONObject().put("type","plan80").put("op",op);}
    private void error(String who,String msg)throws Exception{send.deliver(who,out("error").put("notice",msg));}

    // Always advance from the original local wall clock, including after short months.
    static long occurrence(JSONObject p,long now)throws Exception{
        ZoneId zone=ZoneId.of(p.getString("zone"));
        LocalDateTime first=LocalDateTime.parse(p.getString("wall"));
        String repeat=p.getString("repeat");
        long floor=now-7200000;
        LocalDate day=Instant.ofEpochMilli(floor).atZone(zone).toLocalDate();
        long n=Math.max(0,ChronoUnit.DAYS.between(first.toLocalDate(),day));
        if(repeat.equals("weekly"))n/=7;
        if(repeat.equals("monthly"))n=Math.max(0,ChronoUnit.MONTHS.between(YearMonth.from(first),YearMonth.from(day)));
        JSONObject moves=p.optJSONObject("moves");
        long best=Long.MAX_VALUE;
        if(moves!=null)for(Iterator<String> it=moves.keys();it.hasNext();){
            long shifted=moves.getLong(it.next());
            if(shifted>=floor)best=Math.min(best,shifted);
        }
        for(int tries=0;tries<3+(moves==null?0:moves.length());tries++,n++){
            LocalDateTime tick=repeat.equals("monthly")?first.plusMonths(n):repeat.equals("weekly")?first.plusWeeks(n):repeat.equals("daily")?first.plusDays(n):first;
            long at=tick.atZone(zone).toInstant().toEpochMilli();
            if(at>=floor && (moves==null || !moves.has(Long.toString(at))))return Math.min(best,at);
            if(repeat.equals("once"))break;
        }
        return best==Long.MAX_VALUE?0:best;
    }
    // A change is indexed by the original instant. A second edit replaces the first.
    static JSONArray dates(JSONObject p,long now)throws Exception{
        JSONArray result=new JSONArray();
        for(int i=0;i<8;i++){
            long at=occurrence(p,now);
            if(at==0)break;
            result.put(at);now=at+7200001;
        }
        return result;
    }
    private String answer(JSONObject guest,long at){
        return guest.optLong("replyAt")==at?guest.optString("reply","pending"):"pending";
    }
    private JSONObject view(JSONObject p,String who,long at)throws Exception{
        JSONObject x=new JSONObject();
        for(String k:new String[]{"id","owner","title","wall","zone","repeat"})x.put(k,p.getString(k));
        x.put("at",at).put("dates",at==0?new JSONArray():dates(p,at+7200000));
        Work83.view(p,x,who);
        if(p.has("moves"))x.put("moves",p.getJSONObject("moves"));
        x.put("topics",p.has("topics")?p.getJSONArray("topics"):new JSONArray());
        x.put("revision",p.optInt("revision"));
        JSONObject answers=new JSONObject(),receipts=new JSONObject();
        if(p.getString("owner").equals(who)){
            JSONObject links=new JSONObject(),guests=p.getJSONObject("guests");
            for(Iterator<String> it=guests.keys();it.hasNext();){
                String name=it.next();
                if(eligible(p,name)){
                    links.put(name,guests.getJSONObject(name).getString("token"));
                    JSONObject g=guests.getJSONObject(name);
                    receipts.put(name,new JSONObject().put("delivered",g.optLong("delivered")).put("read",g.optLong("read")));
                    answers.put(name,answer(guests.getJSONObject(name),at));
                }
            }
            x.put("links",links).put("answers",answers).put("receipts",receipts);
        }else{
            JSONObject g=p.getJSONObject("guests").getJSONObject(who);
            x.put("reply",answer(g,at)).put("invitation",g.optString("invitation"))
                .put("delivered",g.optLong("delivered")).put("read",g.optLong("read"));
        }
        return x;
    }
    private void list(String who,long now,String focus,String message)throws Exception{
        JSONArray rows=new JSONArray(),past=new JSONArray();
        for(Iterator<String> it=plans.keys();it.hasNext();){
            JSONObject p=plans.getJSONObject(it.next());
            if(!eligible(p,who))continue;
            long at=occurrence(p,now);
            if(at>0)rows.put(view(p,who,at));
            else if(Work83.retained(p,now))past.put(view(p,who,0));
        }
        send.deliver(who,out("list").put("rows",rows).put("past83",past).put("focus",focus).put("notice",message));
    }
    private Set<String> affected(JSONObject p)throws Exception{
        Set<String> result=new HashSet<>();
        result.add(p.getString("owner"));
        for(Iterator<String> it=p.getJSONObject("guests").keys();it.hasNext();)result.add(it.next());
        return result;
    }
    private void commit(JSONObject next)throws Exception{commit(next,pending);}
    private void commit(JSONObject next,JSONObject notifications)throws Exception{
        store.write(new JSONObject().put("schedules82",next).put("updates82",notifications).toString());
        JSONObject prev=plans;
        plans=next;pending=notifications;
        for(Iterator<String> it=prev.keys();it.hasNext();){
            String k=it.next();if(next.has(k))continue;
            JSONArray docs=prev.optJSONObject(k).optJSONArray("files83");
            if(docs!=null)for(int i=0;i<docs.length();i++)files.discard(docs.getJSONObject(i).getString("key"));
        }
    }
    int queued82(){return pending.length();}
    private JSONObject delivery(JSONObject event)throws Exception{
        return out("change").put("notice",event.getString("notice")).put("id",event.getString("id"))
            .put("stamp",event.getString("stamp"));
    }
    void replay82(String user,long now)throws Exception{
        for(Iterator<String> it=pending.keys();it.hasNext();){
            JSONObject msg=pending.getJSONObject(it.next());
            if(user.equals(msg.getString("to")) && key(user).equals(msg.getString("key")) && msg.getLong("until")>now)
                send.deliver(user,delivery(msg).put("recovered",true));
        }
    }
    void acknowledge82(String user,String id,String stamp)throws Exception{
        String slot=user+"/"+id;
        JSONObject x=pending.optJSONObject(slot);
        if(x==null || !stamp.equals(x.getString("stamp")) || !key(user).equals(x.getString("key")))return;
        JSONObject q=new JSONObject(pending.toString());q.remove(slot);commit(plans,q);
    }
    // Retain only the most recent status for a given account and schedule. No title or access token.
    private JSONObject updates82(Set<String> users,String op,String id,String guest,String who,long now)throws Exception{
        JSONObject q=new JSONObject();
        for(Iterator<String> it=pending.keys();it.hasNext();){
            String k=it.next();JSONObject m=pending.getJSONObject(k);
            if(m.getLong("until")>now && key(m.getString("to")).equals(m.getString("key")))q.put(k,m);
        }
        for(String h:users){
            if(h.equals(who) || key(h).isEmpty())continue;
            String notice=op.equals("move") || op.equals("calendar")?"Meeting time or title changed":
                op.equals("topics")?"Meeting agenda changed":op.equals("delete")?"Meeting cancelled":
                op.equals("revoke") && h.equals(guest)?"Invitation cancelled":
                op.equals("issue") && h.equals(guest)?"New meeting invitation":"";
            if(op.equals("task83") || op.equals("edit83"))notice="Meeting tasks updated";
            if(op.equals("summary83"))notice="Meeting summary ready for review";
            if(op.equals("part83"))notice="Meeting file added";
            if(op.equals("ask83"))notice="New meeting poll";
            if(op.equals("move"))notice="Meeting time changed";
            if(!notice.isEmpty())q.put(h+"/"+id,new JSONObject().put("id",id).put("to",h)
                .put("key",key(h)).put("stamp",Meetings79.uuid()).put("notice",notice).put("until",now+30L*86400000));
        }
        return q;
    }
    void revoke(String who)throws Exception{
        JSONObject next=new JSONObject(plans.toString());
        Set<String> changed=new HashSet<>();
        for(Iterator<String> it=plans.keys();it.hasNext();){
            String id=it.next();JSONObject p=next.getJSONObject(id);
            if(!affected(p).contains(who))continue;
            changed.addAll(affected(p));
            if(who.equals(p.getString("owner")))next.remove(id);else {p.getJSONObject("guests").remove(who);Work83.removed(p,who);}
            groups.cancelPlan(id,next.has(id)?who:"");
        }
        files.clear(who);
        if(changed.isEmpty())return;
        commit(next);changed.remove(who);
        for(String user:changed)list(user,System.currentTimeMillis(),"","");
    }
    void receive(String who,JSONObject m,long now)throws Exception{
        String op=m.optString("op"),id=m.optString("id"),guest=m.optString("to");
        boolean chunk=op.equals("part83");
        if(!accounts.allow((chunk?"upload83/":"plan80/")+who,now,chunk?1200:140)){error(who,"Please wait a minute");return;}
        if(op.equals("ack82")){acknowledge82(who,id,m.optString("stamp"));return;}
        if(op.equals("probe")){send.deliver(who,out("probe").put("nonce",m.optLong("nonce")));return;}
        if(op.equals("list")){list(who,now,"","");return;}
        if(op.equals("lookup")){
            for(Iterator<String> it=plans.keys();it.hasNext();){
                JSONObject p=plans.getJSONObject(it.next());
                JSONObject g=p.getJSONObject("guests").optJSONObject(who);
                if(g!=null && eligible(p,who) && occurrence(p,now)>0 && g.getString("token").equals(m.optString("token"))){
                    list(who,now,p.getString("id"),"Private invitation confirmed");return;
                }
            }
            error(who,"Link unavailable · check your DU account and invitation");return;
        }
        JSONObject next=new JSONObject(plans.toString());
        JSONObject p=next.optJSONObject(id);
        Set<String> changed=new HashSet<>();
        String message="Meeting scheduled",removed="",uploaded="";
        boolean work=op.endsWith("83");
        if(op.equals("save")){
            String title=m.optString("title").trim(),zone=m.optString("zone"),wall=m.optString("wall"),repeat=m.optString("repeat");
            if(title.isEmpty() || title.length()>60 || title.matches("(?s).*\\p{Cntrl}.*") ||
                !repeat.matches("once|daily|weekly|monthly") || !ZoneId.getAvailableZoneIds().contains(zone) ||
                !wall.matches("\\d{4}-\\d\\d-\\d\\dT\\d\\d:\\d\\d")){
                error(who,"Check the title, time zone and recurrence");return;
            }
            try{
                LocalDateTime local=LocalDateTime.parse(wall);
                ZonedDateTime z=local.atZone(ZoneId.of(zone));
                long time=z.toInstant().toEpochMilli();
                if(!local.equals(z.toLocalDateTime()) || time<now-60000 || time>now+5L*366*86400000)throw new DateTimeException("range");
            }catch(DateTimeException bad){error(who,"Choose a valid local time within the next five years");return;}
            int own=0;
            for(Iterator<String> it=plans.keys();it.hasNext();){
                String k=it.next();JSONObject old=plans.getJSONObject(k);
                if(occurrence(old,now)==0 && !Work83.retained(old,now))next.remove(k);
                else if(who.equals(old.getString("owner")))own++;
            }
            if(own>=48 || next.length()>=500 || !accounts.allow("schedule/"+who,now,12)){error(who,"Schedule full or saving too quickly");return;}
            id=Meetings79.uuid();
            p=new JSONObject().put("title",title).put("zone",zone).put("wall",wall).put("repeat",repeat)
                .put("owner",who).put("id",id).put("key",key(who)).put("guests",new JSONObject());
            next.put(id,p);
        }else{
            if(p==null || !eligible(p,who)){error(who,"Meeting unavailable");return;}
            boolean owner=who.equals(p.getString("owner"));
            if(work){
                if(occurrence(p,now)==0 && !Work83.retained(p,now)){error(who,"This meeting has expired");return;}
                try{
                    if(op.equals("begin83") || chunk || op.equals("read83")){
                        JSONObject response=files.transfer(p,m,who,now);
                        if(response!=null){send.deliver(who,response);return;}
                        uploaded=m.getString("item");message="File shared";
                    }else if(op.equals("removeFile83")){
                        removed=files.remove(p,m.optString("item"),who);message="File removed";
                    }else{
                        if((op.equals("task83") || op.equals("edit83")) && !eligible(p,guest))
                            throw new IllegalArgumentException("Choose a current participant");
                        message=Work83.change(p,m,who,now);
                    }
                    Work83.retain(p,now);
                }catch(IllegalArgumentException failure){error(who,"Check the item, role and meeting participants");return;}
                catch(Exception failure){error(who,"Unable to process this meeting item");return;}
            }else{
            if(op.equals("enter")){
                long at=occurrence(p,now);
                if(at==0 || at!=m.optLong("at") || at-now>900000){error(who,"Entry opens 15 minutes before this occurrence · refresh the agenda");return;}
                groups.planned(who,id+"/"+at,owner,now,p.optJSONArray("topics"));return;
            }
            if(op.equals("receipt")){
                JSONObject g=p.getJSONObject("guests").optJSONObject(who);
                if(owner || g==null || m.optString("invitation").isEmpty() || !m.optString("invitation").equals(g.optString("invitation")))return;
                boolean read=m.optBoolean("read");
                if(g.has(read?"read":"delivered"))return;
                if(!g.has("delivered"))g.put("delivered",now);
                if(read)g.put("read",now);
                commit(next);list(p.getString("owner"),now,"","");return;
            }
            if(!owner && !op.equals("rsvp")){error(who,"Host access required");return;}
            JSONObject guests=p.getJSONObject("guests");
            if(op.equals("rsvp")){
                long at=occurrence(p,now);
                String reply=m.optString("reply");
                if(owner || at==0 || at!=m.optLong("at") || !reply.matches("accepted|declined|tentative")){
                    error(who,"Check this invitation and refresh the agenda");return;
                }
                guests.getJSONObject(who).put("reply",reply).put("replyAt",at);
                message="Response saved";
                changed.add(p.getString("owner"));
            }else if(op.equals("topics")){
                JSONArray requested=m.optJSONArray("topics");
                if(requested==null || requested.length()>24 || groups.hasPlan82(id)){
                    error(who,"End the live meeting before editing its agenda");return;
                }
                JSONArray topics=new JSONArray();
                for(int i=0;i<requested.length();i++){
                    JSONObject item=requested.getJSONObject(i);
                    String name=item.optString("label").trim();int minutes=item.optInt("minutes");
                    if(name.isEmpty() || name.length()>70 || minutes<1 || minutes>180 || name.matches("(?s).*\\p{Cntrl}.*")){
                        error(who,"Check the topic and minutes");return;
                    }
                    topics.put(new JSONObject().put("label",name).put("minutes",minutes));
                }
                p.put("topics",topics);message="Agenda saved";
            }else if(op.equals("move") || op.equals("calendar")){
                long old=m.optLong("at"),at=m.optLong("newAt");
                boolean found=false;
                JSONArray choices=dates(p,now);
                for(int i=0;i<choices.length();i++)if(choices.getLong(i)==old)found=true;
                boolean sync=op.equals("calendar");
                if(sync){
                    String title=m.optString("title").trim();
                    if(p.optInt("revision")!=m.optInt("revision",-1) || title.isEmpty() || title.length()>60 || title.matches("(?s).*\\p{Cntrl}.*")){
                        error(who,"Calendar conflict · refresh before syncing");return;
                    }
                    p.put("title",title);
                }
                if(!found || at<now || at>now+5L*366*86400000 || (!sync && at==old) || at%60000!=0 ||
                    groups.live(id+"/"+old)){
                    error(who,"Choose a new future time for a meeting that has not started");return;
                }
                if(old!=at){
                JSONObject moves=p.optJSONObject("moves");
                if(moves==null){moves=new JSONObject();p.put("moves",moves);}
                String key=Long.toString(old);
                for(Iterator<String> it=moves.keys();it.hasNext();){
                    String k=it.next();if(moves.getLong(k)==old){key=k;break;}
                }
                if(moves.length()>=128 && !moves.has(key)){error(who,"Start a new series to add more changes");return;}
                if(occurrence(p,at+7200000)==at){error(who,"Another date in this series uses that time");return;}
                if(key.equals(Long.toString(at)))moves.remove(key);else moves.put(key,at);
                for(Iterator<String> it=guests.keys();it.hasNext();){
                    JSONObject g=guests.getJSONObject(it.next());
                    if(g.optLong("replyAt")==old){g.remove("reply");g.remove("replyAt");}
                }
                }
                p.put("revision",p.optInt("revision")+1);
                message=sync?"Calendar synced":"One date rescheduled";
            }else if(op.equals("issue")){
                if(guest.equals(who) || key(guest).isEmpty() || (!guests.has(guest) && guests.length()>=3) ||
                    !accounts.allow("private/"+who,now,18) || !accounts.allow("guest/"+guest,now,12)){
                    error(who,"Choose an enrolled DU account · up to three guests");return;
                }
                p.remove("summary83");
                guests.put(guest,new JSONObject().put("key",key(guest)).put("token",Device75.random()).put("invitation",Meetings79.uuid()));
                message="Private link ready";
            }else if(op.equals("revoke") && guests.has(guest)){
                changed.add(guest);guests.remove(guest);Work83.removed(p,guest);message="Invitation cancelled";
            }else if(op.equals("delete")){
                next.remove(id);message="Schedule cancelled";
            }else{error(who,"Invalid request");return;}
        }
        }
        if(!op.equals("rsvp"))changed.addAll(affected(p));
        JSONObject before=pending;
        try{commit(next,updates82(changed,op,id,guest,who,now));}catch(Exception storage){if(!uploaded.isEmpty())files.discard(uploaded);error(who,"Could not save · check server storage");return;}
        if(!removed.isEmpty())files.discard(removed);
        if(op.equals("delete") || op.equals("revoke"))groups.cancelPlan(id,op.equals("delete")?"":guest);
        changed.remove(who);
        list(who,now,next.has(id) && !work && !op.equals("calendar")?id:"",message);
        for(String h:changed){
            JSONObject notice=pending.optJSONObject(h+"/"+id),old=before.optJSONObject(h+"/"+id);
            if(notice!=null && (old==null || !notice.optString("stamp").equals(old.optString("stamp"))))send.deliver(h,delivery(notice));
            list(h,now,"","");
        }
    }
}
