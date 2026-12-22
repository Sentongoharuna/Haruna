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
    private JSONObject plans=new JSONObject();
    Planner80(Rooms75 a,Meetings79 g,Meetings79.Dispatch d,Store s){
        accounts=a;groups=g;send=d;store=s;
    }
    void restore(String saved)throws Exception{
        plans=saved.isEmpty()?new JSONObject():new JSONObject(saved);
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
        for(int tries=0;tries<3;tries++,n++){
            LocalDateTime tick=repeat.equals("monthly")?first.plusMonths(n):repeat.equals("weekly")?first.plusWeeks(n):repeat.equals("daily")?first.plusDays(n):first;
            long at=tick.atZone(zone).toInstant().toEpochMilli();
            if(at>=floor)return at;
            if(repeat.equals("once"))break;
        }
        return 0;
    }
    private JSONObject view(JSONObject p,String who,long at)throws Exception{
        JSONObject x=new JSONObject();
        for(String k:new String[]{"id","owner","title","wall","zone","repeat"})x.put(k,p.getString(k));
        x.put("at",at);
        if(p.getString("owner").equals(who)){
            JSONObject links=new JSONObject(),guests=p.getJSONObject("guests");
            for(Iterator<String> it=guests.keys();it.hasNext();){
                String name=it.next();
                if(eligible(p,name))links.put(name,guests.getJSONObject(name).getString("token"));
            }
            x.put("links",links);
        }
        return x;
    }
    private void list(String who,long now,String focus,String message)throws Exception{
        JSONArray rows=new JSONArray();
        for(Iterator<String> it=plans.keys();it.hasNext();){
            JSONObject p=plans.getJSONObject(it.next());
            if(!eligible(p,who))continue;
            long at=occurrence(p,now);
            if(at>0)rows.put(view(p,who,at));
        }
        send.deliver(who,out("list").put("rows",rows).put("focus",focus).put("notice",message));
    }
    private Set<String> affected(JSONObject p)throws Exception{
        Set<String> result=new HashSet<>();
        result.add(p.getString("owner"));
        for(Iterator<String> it=p.getJSONObject("guests").keys();it.hasNext();)result.add(it.next());
        return result;
    }
    private void commit(JSONObject next)throws Exception{store.write(next.toString());plans=next;}
    void revoke(String who)throws Exception{
        JSONObject next=new JSONObject(plans.toString());
        Set<String> changed=new HashSet<>();
        for(Iterator<String> it=plans.keys();it.hasNext();){
            String id=it.next();JSONObject p=next.getJSONObject(id);
            if(!affected(p).contains(who))continue;
            changed.addAll(affected(p));
            if(who.equals(p.getString("owner")))next.remove(id);else p.getJSONObject("guests").remove(who);
            groups.cancelPlan(id,next.has(id)?who:"");
        }
        if(changed.isEmpty())return;
        commit(next);changed.remove(who);
        for(String user:changed)list(user,System.currentTimeMillis(),"","");
    }
    void receive(String who,JSONObject m,long now)throws Exception{
        if(!accounts.allow("plan80/"+who,now,90)){error(who,"Please wait a minute");return;}
        String op=m.optString("op"),id=m.optString("id"),guest=m.optString("to");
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
        String message="Meeting scheduled";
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
                if(occurrence(old,now)==0)next.remove(k);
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
            if(op.equals("enter")){
                long at=occurrence(p,now);
                if(at==0 || at!=m.optLong("at") || at-now>900000){error(who,"Entry opens 15 minutes before this occurrence · refresh the agenda");return;}
                groups.planned(who,id+"/"+at,owner,now);return;
            }
            if(!owner){error(who,"Host access required");return;}
            changed.addAll(affected(p));
            JSONObject guests=p.getJSONObject("guests");
            if(op.equals("issue")){
                if(guest.equals(who) || key(guest).isEmpty() || (!guests.has(guest) && guests.length()>=3) ||
                    !accounts.allow("private/"+who,now,18) || !accounts.allow("guest/"+guest,now,12)){
                    error(who,"Choose an enrolled DU account · up to three guests");return;
                }
                guests.put(guest,new JSONObject().put("key",key(guest)).put("token",Device75.random()));
                message="Private link ready";
            }else if(op.equals("revoke") && guests.has(guest)){
                guests.remove(guest);message="Invitation cancelled";
            }else if(op.equals("delete")){
                next.remove(id);message="Schedule cancelled";
            }else{error(who,"Invalid request");return;}
        }
        changed.addAll(affected(p));
        try{commit(next);}catch(Exception storage){error(who,"Could not save · check server storage");return;}
        if(op.equals("delete") || op.equals("revoke"))groups.cancelPlan(id,op.equals("delete")?"":guest);
        changed.remove(who);
        list(who,now,next.has(id)?id:"",message);
        for(String h:changed)list(h,now,"","");
    }
}
