package com.sentongoharuna.callserver;
import org.junit.Test;
import static org.junit.Assert.*;
import org.json.*;
import java.time.*;
import java.util.*;

public class Planner80Test {
    private final Map<String,JSONObject> last=new HashMap<>();
    private final Rooms75 accounts=new Rooms75();
    private final Meetings79 groups=new Meetings79(accounts,h->true,h->false,last::put);
    private String saved="", id="", room="";
    private boolean full;
    private Planner80 engine=new Planner80(accounts,groups,last::put,s->{if(full)throw new Exception();saved=s;});
    private long now=Instant.parse("2027-01-31T09:00:00Z").toEpochMilli();
    public Planner80Test(){
        for(String u:new String[]{"lily","sam","tom"}){
            Rooms75.Member m=new Rooms75.Member(now,false);m.pub="key"+u;accounts.accounts.put("phone/"+u,m);
        }
    }
    JSONObject command(String op)throws Exception{return new JSONObject().put("op",op).put("id",id).put("to","sam").put("at",now);}
    JSONObject schedule()throws Exception{return command("save").put("title","Weekly review").put("zone","Africa/Kampala").put("wall","2027-01-31T12:00").put("repeat","monthly");}
    void plan(String who,String op)throws Exception{engine.receive(who,command(op),now);}
    void group(String who,String op)throws Exception{groups.receive(who,command(op).put("id",room).put("on",true),now);}
    void create()throws Exception{
        engine.receive("lily",schedule(),now);
        id=last.get("lily").getString("focus");plan("lily","issue");
    }
    JSONObject first(String u)throws Exception{return last.get(u).getJSONArray("rows").getJSONObject(0);}
    void start()throws Exception{
        create();plan("lily","enter");room=last.get("lily").getString("id");plan("sam","enter");
        assertEquals("waiting",last.get("sam").getString("op"));assertFalse(groups.inRoom("sam"));
    }
    @Test public void repliesArePrivateAndScoped()throws Exception{
        create();engine.receive("lily",command("issue").put("to","tom"),now);
        for(String value:new String[]{"accepted","declined","tentative"}){
            engine.receive("sam",command("rsvp").put("reply",value),now);
            assertEquals(value,first("sam").getString("reply"));
            assertEquals(value,first("lily").getJSONObject("answers").getString("sam"));
            assertFalse(first("tom").has("answers"));
        }
        engine.restore(saved);plan("sam","list");assertEquals("tentative",first("sam").getString("reply"));
        now+=86400000;plan("sam","list");assertEquals("pending",first("sam").getString("reply"));
    }
    @Test public void moveOnlyOneAndRejectReplay()throws Exception{
        create();engine.receive("sam",command("rsvp").put("reply","accepted"),now);
        JSONObject move=command("move").put("newAt",now+3600000);
        engine.receive("sam",move,now);assertEquals("error",last.get("sam").getString("op"));
        engine.receive("lily",move,now);assertEquals(now+3600000,first("sam").getLong("at"));
        assertEquals("pending",first("sam").getString("reply"));
        assertEquals(Instant.parse("2027-02-28T09:00:00Z").toEpochMilli(),first("sam").getJSONArray("dates").getLong(1));
        engine.receive("lily",move,now);assertEquals("error",last.get("lily").getString("op"));
        engine.restore(saved);plan("lily","list");assertEquals(now+3600000,first("lily").getLong("at"));
    }
    @Test public void movingPastOtherDatesPreservesOrder()throws Exception{
        create();long future=Instant.parse("2027-03-02T09:00:00Z").toEpochMilli();
        engine.receive("lily",command("move").put("newAt",future),now);
        JSONArray d=first("sam").getJSONArray("dates");
        assertEquals(Instant.parse("2027-02-28T09:00:00Z").toEpochMilli(),d.getLong(0));
        assertEquals(future,d.getLong(1));
        assertEquals(Instant.parse("2027-03-31T09:00:00Z").toEpochMilli(),d.getLong(2));
    }
    @Test public void liveRoomCannotBeMoved()throws Exception{
        start();engine.receive("lily",command("move").put("newAt",now+600000),now);
        assertEquals("error",last.get("lily").getString("op"));
    }
    @Test public void repeatFromOriginalDay()throws Exception{
        JSONObject row=schedule();
        assertEquals(Instant.parse("2027-02-28T09:00:00Z").toEpochMilli(),Planner80.occurrence(row,now+86400000));
        assertEquals(Instant.parse("2027-03-31T09:00:00Z").toEpochMilli(),Planner80.occurrence(row,now+30*86400000L));
        assertEquals(now+86400000L,Planner80.occurrence(row.put("repeat","daily"),now+86400000));
        assertEquals(now+604800000L,Planner80.occurrence(row.put("repeat","weekly"),now+86400000));
        assertEquals(0,Planner80.occurrence(row.put("repeat","once"),now+86400000));
    }
    @Test public void daylightSavingAndInvalidWallClock()throws Exception{
        JSONObject row=schedule().put("zone","America/New_York").put("wall","2027-03-07T09:00").put("repeat","weekly");
        assertEquals(Instant.parse("2027-03-14T13:00:00Z").toEpochMilli(),Planner80.occurrence(row,Instant.parse("2027-03-12T10:00:00Z").toEpochMilli()));
        engine.receive("lily",row.put("wall","2027-03-14T02:30"),now);assertEquals(0,engine.size());
    }
    @Test public void accountBoundAndRevocable()throws Exception{
        create();String token=first("lily").getJSONObject("links").getString("sam");
        assertFalse(first("sam").has("links"));assertFalse(first("sam").has("key"));
        engine=new Planner80(accounts,groups,last::put,s->saved=s);engine.restore(saved);
        JSONObject lookup=command("lookup").put("token",token);
        engine.receive("tom",lookup,now);assertEquals("error",last.get("tom").getString("op"));
        engine.receive("sam",lookup,now);assertEquals(id,first("sam").getString("id"));
        plan("sam","delete");assertEquals(1,engine.size());
        plan("lily","revoke");engine.receive("sam",lookup,now);assertEquals("error",last.get("sam").getString("op"));
        plan("lily","delete");assertEquals(0,engine.size());
    }
    @Test public void noMediaOrAdmissionBeforeHostApproval()throws Exception{
        start();JSONObject state=last.get("lily");
        group("sam","signal");group("sam","admit");assertSame(state,last.get("lily"));assertFalse(groups.inRoom("sam"));
        group("lily","admit");assertTrue(groups.inRoom("sam"));assertFalse(last.get("sam").has("waiting"));
    }
    @Test public void lockRejectsPendingAndNew()throws Exception{
        start();group("lily","lock");assertEquals("cancel",last.get("sam").getString("op"));
        plan("sam","enter");group("lily","admit");assertFalse(groups.inRoom("sam"));
    }
    @Test public void pendingRevokeAndStaleOccurrence()throws Exception{
        start();plan("lily","revoke");group("lily","admit");assertFalse(groups.inRoom("sam"));
        plan("lily","issue");engine.receive("sam",command("enter").put("at",now-86400000),now);
        assertEquals("error",last.get("sam").getString("op"));
    }
    @Test public void revokeOnNewDeviceAndStorageError()throws Exception{
        create();accounts.accounts.get("phone/sam").pub="different";
        plan("sam","list");assertEquals(0,last.get("sam").getJSONArray("rows").length());
        full=true;plan("lily","delete");assertEquals(1,engine.size());
    }
    @Test public void replayThenCancelAndExpire()throws Exception{
        group("lily","create");room=last.get("lily").getString("id");group("lily","invite");
        last.clear();groups.replay("sam",now+20000);assertEquals("invite",last.get("sam").getString("op"));
        group("lily","retract");group("sam","join");assertFalse(groups.inRoom("sam"));
        group("lily","invite");group("sam","join");groups.sweep(now+301000);
        group("lily","admit");assertFalse(groups.inRoom("sam"));
    }
}
