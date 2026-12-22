package com.sentongoharuna.callserver;

import java.util.*;
import org.json.*;

/** Mutate only the planner's copy. Each command is checked against the enrolled sender. */
final class Work83 {
    static final long DAY=86400000L;
    static final int LIMIT=4*1024*1024;
    private static void need(boolean ok,String s){if(!ok)throw new IllegalArgumentException(s);}
    private static String clean(String raw,int size){
        String s=raw.trim();
        need(!s.isEmpty() && s.length()<=size && !s.matches("(?s).*\\p{Cntrl}.*"),"Check the text and length");return s;
    }
    static JSONArray array(JSONObject p,String k)throws Exception{
        if(!p.has(k))p.put(k,new JSONArray());
        return p.getJSONArray(k);
    }
    static JSONObject find(JSONArray list,String id)throws Exception{
        if(list!=null)for(int i=0;i<list.length();i++)
            if(id.equals(list.getJSONObject(i).getString("key")))return list.getJSONObject(i);
        throw new IllegalArgumentException("Item changed or no longer available");
    }
    static void removed(JSONObject p,String h)throws Exception{
        p.remove("summary83");
        JSONObject poll=p.optJSONObject("poll83");
        if(poll!=null)poll.getJSONObject("votes").remove(h);
        JSONArray tasks=p.optJSONArray("tasks83");
        if(tasks!=null)for(int i=0;i<tasks.length();i++){
            JSONObject t=tasks.getJSONObject(i);
            if(h.equals(t.getString("assignee")))t.put("assignee",p.getString("owner"));
        }
    }
    static boolean retained(JSONObject p,long now){return p.optLong("keep83")>now;}
    static void retain(JSONObject p,long now)throws Exception{
        long till=now+30*DAY;
        JSONArray tasks=p.optJSONArray("tasks83");
        if(tasks!=null)for(int i=0;i<tasks.length();i++){
            JSONObject t=tasks.getJSONObject(i);
            if(!t.optBoolean("done"))till=Math.max(till,t.getLong("due")+30*DAY);
        }
        p.put("keep83",till);
    }
    static void view(JSONObject p,JSONObject out,String who)throws Exception{
        for(String k:new String[]{"tasks83","files83"})if(p.has(k))out.put(k,p.getJSONArray(k));
        JSONObject poll=p.optJSONObject("poll83");
        if(poll!=null){
            JSONObject votes=poll.getJSONObject("votes");int[] totals=new int[poll.getJSONArray("options").length()];
            for(Iterator<String> it=votes.keys();it.hasNext();)totals[votes.getInt(it.next())]++;
            JSONArray counts=new JSONArray();for(int n:totals)counts.put(n);
            JSONObject data=new JSONObject(poll.toString());data.remove("votes");
            out.put("poll83",data.put("counts",counts).put("mine",votes.optInt(who,-1)));
        }
        JSONObject summary=p.optJSONObject("summary83");
        if(summary!=null){
            JSONObject approvals=summary.getJSONObject("answers");
            int yes=0,no=0;for(Iterator<String> it=approvals.keys();it.hasNext();)if(approvals.getBoolean(it.next()))yes++;else no++;
            int all=p.getJSONObject("guests").length()+1;
            JSONObject copy=new JSONObject(summary.toString());copy.remove("answers");
            out.put("summary83",copy.put("yes",yes).put("total",all).put("approved",yes==all)
                .put("revise",no>0).put("mine",!approvals.has(who)?"waiting":approvals.getBoolean(who)?"yes":"no"));
        }
    }
    static String change(JSONObject p,JSONObject m,String who,long now)throws Exception{
        String op=m.optString("op"),key=m.optString("item"),owner=p.getString("owner");
        boolean host=owner.equals(who);
        String hostOnly="Only the meeting organiser can do that";
        if(op.equals("task83") || op.equals("edit83")){
            need(host,hostOnly);
            String to=m.optString("to");
            need(to.equals(owner)||p.getJSONObject("guests").has(to),"Choose a current participant");
            long due=m.optLong("due");
            need(due>now && due<now+5*366*DAY,"Choose a future deadline within five years");
            JSONArray tasks=array(p,"tasks83");JSONObject t;
            if(op.equals("task83")){
                need(tasks.length()<50,"Remove an old action before adding another");
                t=new JSONObject().put("key",Meetings79.uuid()).put("done",false);tasks.put(t);
            }else t=find(tasks,key);
            t.put("text",clean(m.optString("text"),140)).put("assignee",to).put("due",due);
            t.remove("finished");t.put("done",false);
            return "Meeting task assigned";
        }
        if(op.equals("done83") || op.equals("removeTask83")){
            JSONArray tasks=array(p,"tasks83");JSONObject t=find(tasks,key);
            if(op.equals("removeTask83")){
                need(host,hostOnly);for(int i=0;i<tasks.length();i++)if(tasks.getJSONObject(i)==t){tasks.remove(i);break;}
                return "Task removed";
            }
            need(host || who.equals(t.getString("assignee")),"Only the assignee or organiser can update this");
            boolean on=m.optBoolean("on");
            t.put("done",on);if(on)t.put("finished",now);else t.remove("finished");
            return on?"Meeting task completed":"Meeting task reopened";
        }
        if(op.equals("ask83")){
            need(host,hostOnly);
            JSONObject old=p.optJSONObject("poll83");
            need(old==null || old.optBoolean("closed"),"Close the current poll first");
            JSONArray options=m.optJSONArray("options");
            need(options!=null && options.length()>=2 && options.length()<=6,"Choose two to six options");
            Set<String> seen=new HashSet<>();JSONArray choices=new JSONArray();
            for(int i=0;i<options.length();i++){
                String label=clean(options.getString(i),60);need(seen.add(label.toLowerCase(Locale.ROOT)),"Options must differ");choices.put(label);
            }
            p.put("poll83",new JSONObject().put("key",Meetings79.uuid()).put("question",clean(m.optString("text"),140))
                .put("options",choices).put("votes",new JSONObject()).put("closed",false));
            return "Poll opened";
        }
        if(op.equals("vote83") || op.equals("close83")){
            JSONObject poll=p.optJSONObject("poll83");
            need(poll!=null && !poll.optBoolean("closed") && key.equals(poll.getString("key")),"Poll closed or replaced");
            if(op.equals("close83")){need(host,hostOnly);poll.put("closed",true);return "Poll closed";}
            int choice=m.optInt("choice",-1);
            need(choice>=0 && choice<poll.getJSONArray("options").length(),"Choose an option");
            poll.getJSONObject("votes").put(who,choice);return "Vote saved";
        }
        if(op.equals("summary83")){
            need(host,hostOnly);
            need(p.getJSONObject("guests").length()>0,"Invite a participant first");
            p.put("summary83",new JSONObject().put("key",Meetings79.uuid()).put("text",clean(m.optString("text"),2000))
                .put("answers",new JSONObject().put(owner,true)));
            return "Summary ready for review";
        }
        if(op.equals("review83")){
            JSONObject s=p.optJSONObject("summary83");
            need(!host && s!=null && key.equals(s.getString("key")) && m.has("on"),"Check the latest draft first");
            s.getJSONObject("answers").put(who,m.getBoolean("on"));
            return "Review saved";
        }
        throw new IllegalArgumentException("Update unavailable");
    }
}
