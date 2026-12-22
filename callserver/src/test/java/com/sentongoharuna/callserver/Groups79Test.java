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
