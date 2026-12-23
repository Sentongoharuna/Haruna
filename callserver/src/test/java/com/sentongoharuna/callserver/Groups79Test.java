package com.sentongoharuna.callserver;

import org.junit.Test;
import static org.junit.Assert.*;
import org.json.*;
import java.util.*;

public class Groups79Test {
    final Map<String,JSONObject> last=new HashMap<>();
    final Meetings79 s=new Meetings79(new Rooms75(),h->!h.equals("offline"),h->false,last::put);
    String id="";
    long now=100000L;
    JSONObject cmd(String op)throws Exception{return new JSONObject().put("op",op).put("id",id);}
    void act(String user,String op,String to)throws Exception{s.receive(user,cmd(op).put("to",to),now);}
    void start()throws Exception{act("a","create","");id=last.get("a").getString("id");}
    void join(String user)throws Exception{act("a","invite",user);act(user,"join","");assertFalse(s.inRoom(user));act("a","admit",user);assertTrue(s.inRoom(user));}
    JSONObject state(){return last.get("a");}
    JSONObject member(int i)throws Exception{return state().getJSONArray("members").getJSONObject(i);}
    @Test public void moderatorCanManageButCannotTakeOwnership()throws Exception{
        start();join("b");act("a","invite","c");act("c","join","");act("b","admit","c");assertFalse(s.inRoom("c"));
        s.receive("a",cmd("moderate").put("on",true).put("to","b"),now);
        act("b","admit","c");assertTrue(s.inRoom("c"));assertTrue(member(1).getBoolean("moderator"));
        act("b","mute","c");assertTrue(member(2).getBoolean("lock"));act("b","remove","c");assertTrue(s.inRoom("c"));
        act("b","end","");assertEquals(1,s.size());
        act("a","moderate","b");assertFalse(member(1).getBoolean("moderator"));
    }
    @Test public void notesNeedFreshUnanimity()throws Exception{
        start();join("b");act("a","minuteAsk","");String key=state().getString("minutes");
        s.receive("a",cmd("minuteSave").put("minutes",key),now);assertFalse(state().getBoolean("approved"));
        s.receive("b",cmd("minuteAllow").put("minutes",key),now);assertTrue(state().getBoolean("approved"));
        join("c");assertFalse(state().getBoolean("approved"));assertEquals("",state().getString("minutes"));
        act("a","minuteAsk","");String fresh=state().getString("minutes");
        s.receive("b",cmd("minuteAllow").put("minutes",key),now);assertEquals(1,state().getInt("permits"));
        s.receive("c",cmd("minuteStop").put("minutes",fresh),now);assertEquals("",state().getString("minutes"));
        act("a","minuteAsk","");s.sweep(now+61000);assertEquals("",state().getString("minutes"));
    }
    @Test public void timerOrderAndModeration()throws Exception{
        JSONArray topics=new JSONArray().put(new JSONObject().put("label","One")).put(new JSONObject().put("label","Two"));
        s.planned("a","plan/1",true,now,topics);id=state().getString("id");join("b");
        JSONObject step=cmd("timer").put("index",0).put("action","next");
        s.receive("b",step,now);assertEquals(0,state().getInt("topic"));
        s.receive("a",cmd("moderate").put("to","b").put("on",true),now);
        s.receive("b",step,now);assertEquals(1,state().getInt("topic"));
        s.receive("b",step.put("index",1).put("action","start"),now);assertTrue(state().getBoolean("running82"));
        s.receive("b",step.put("action","pause"),now);assertFalse(state().getBoolean("running82"));
    }
    @Test public void attendancePausesAcrossNetworkLoss()throws Exception{
        start();join("b");Thread.sleep(25);s.offline("b",now);long t=member(1).getLong("attended");
        assertTrue(t>0);Thread.sleep(25);act("a","devices","");assertEquals(t,member(1).getLong("attended"));
        act("b","rejoin","");Thread.sleep(20);act("a","devices","");assertTrue(member(1).getLong("attended")>t);
    }
    @Test public void queueIsOrderedAndHostOnly()throws Exception{
        start();join("b");join("c");
        for(String user:new String[]{"b","b","c"})s.receive(user,cmd("hand").put("on",true),now);
        assertEquals(2,state().getJSONArray("hands").length());
        act("c","grant","c");assertEquals("",state().getString("turn"));
        act("a","first","c");assertEquals("c",state().getJSONArray("hands").getString(0));
        act("a","grant","c");assertEquals("c",state().getString("turn"));assertFalse(member(2).getBoolean("mic"));
        s.offline("c",now);assertEquals("",state().getString("turn"));
        act("b","leave","");assertEquals(0,state().getJSONArray("hands").length());
    }
    @Test public void invitationBoundAndExpires()throws Exception{
        start();act("a","invite","b");act("c","join","");assertFalse(s.inRoom("c"));
        now+=91000;act("b","join","");assertFalse(s.inRoom("b"));join("b");act("b","leave","");
        act("b","join","");assertFalse(s.inRoom("b"));
    }
    @Test public void eightSeatsAndNoNinth()throws Exception{
        start();for(String u:new String[]{"b","c","d","e","f","g","h"})join(u);
        assertEquals(8,state().getJSONArray("members").length());
        act("a","invite","i");act("i","join","");act("a","admit","i");
        assertFalse(s.inRoom("i"));
        for(String u:new String[]{"a","b","c","d","e","f","g","h"})assertTrue(s.inRoom(u));
    }
    @Test public void fourSeatsAndOfflineOnlyByInvitation()throws Exception{
        start();join("b");join("c");join("d");act("a","invite","e");act("e","join","");
        assertFalse(s.inRoom("e"));s.revoke("c");assertFalse(s.inRoom("c"));
        act("a","invite","offline");act("offline","join","");assertFalse(s.inRoom("offline"));
    }
    @Test public void hostsAndRevocation()throws Exception{
        start();join("b");join("c");act("b","remove","c");assertTrue(s.inRoom("c"));
        s.receive("a",cmd("co").put("to","b").put("on",true),now);
        act("b","remove","a");assertTrue(s.inRoom("a"));act("b","mute","c");
        s.receive("c",cmd("devices").put("mic",true),now);
        assertTrue(member(2).getBoolean("lock"));assertFalse(member(2).getBoolean("mic"));
        act("b","release","c");assertFalse(member(2).getBoolean("mic"));
        act("b","remove","c");assertFalse(s.inRoom("c"));act("a","invite","c");act("c","join","");
        assertFalse(s.inRoom("c"));act("a","leave","");assertEquals("b",last.get("b").getString("host"));
        act("b","end","");assertEquals(0,s.size());
    }
    @Test public void captionsRequireFreshVotes()throws Exception{
        start();join("b");act("a","ask","");String old=state().getString("vote");
        assertFalse(state().getBoolean("captions"));
        s.receive("b",cmd("yes").put("vote",old),now);
        assertTrue(state().getBoolean("captions"));join("c");assertFalse(state().getBoolean("captions"));
        act("b","ask","");String vote=state().getString("vote");assertNotEquals(old,vote);
        s.receive("a",cmd("yes").put("vote",old),now);
        s.receive("c",cmd("yes").put("vote",vote),now);assertFalse(state().getBoolean("captions"));
        s.receive("a",cmd("yes").put("vote",vote),now);assertTrue(state().getBoolean("captions"));
        s.receive("c",cmd("stop").put("vote",vote),now);
        assertFalse(state().getBoolean("captions"));act("a","ask","");s.sweep(now+31001);assertEquals("",state().getString("vote"));
    }
    @Test public void screenBoundToMembership()throws Exception{
        start();join("b");
        JSONObject request=cmd("share").put("on",true).put("src",member(1).getString("session")).put("roster","a,b");
        s.receive("b",request,now);assertEquals("b",state().getString("share"));
        join("c");assertEquals("",state().getString("share"));s.receive("b",request,now);
        assertEquals("shareDenied",last.get("b").getString("op"));
    }
    @Test public void staleSignalsAndReconnect()throws Exception{
        start();join("b");
        JSONObject signal=cmd("signal").put("src",member(0).getString("session")).put("dst",member(1).getString("session"))
            .put("to","b").put("kind","offer").put("from","c").put("body","private");
        s.receive("a",signal,now);assertEquals("a",last.get("b").getString("from"));assertFalse(last.get("b").has("body"));
        s.offline("b",now);assertFalse(member(1).getBoolean("online"));act("b","rejoin","");
        s.receive("a",signal,now);assertEquals("state",last.get("b").getString("op"));
        s.offline("b",now);s.sweep(now+36000);assertFalse(s.inRoom("b"));
    }
}
