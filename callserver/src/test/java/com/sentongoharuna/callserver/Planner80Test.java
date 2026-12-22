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
    @Test public void durableReconnectionAndStaleAck()throws Exception{
        create();assertEquals(1,engine.queued82());engine.replay82("sam",now);
        String stamp=last.get("sam").getString("stamp");
        engine.receive("lily",command("move").put("newAt",now+60000),now);
        engine.acknowledge82("sam",id,stamp);assertEquals(1,engine.queued82());
        engine=new Planner80(accounts,groups,last::put,s->saved=s);engine.restore(saved);
        plan("lily","delete");engine.restore(saved);
        last.clear();engine.replay82("tom",now);assertTrue(last.isEmpty());
        engine.replay82("sam",now);JSONObject event=last.get("sam");
        assertEquals("Meeting cancelled",event.getString("notice"));assertFalse(event.has("title"));
        engine.acknowledge82("tom",id,event.getString("stamp"));assertEquals(1,engine.queued82());
        engine.acknowledge82("sam",id,event.getString("stamp"));assertEquals(0,engine.queued82());
    }
    @Test public void receiptRequiresThisInvitation()throws Exception{
        create();JSONObject ack=command("receipt").put("invitation",first("sam").getString("invitation"));
        engine.receive("sam",ack,now);
        JSONObject rec=first("lily").getJSONObject("receipts").getJSONObject("sam");
        assertEquals(now,rec.getLong("delivered"));assertEquals(0,rec.getLong("read"));
        engine.receive("sam",ack.put("read",true),now+1000);
        assertEquals(now+1000,first("lily").getJSONObject("receipts").getJSONObject("sam").getLong("read"));
        plan("lily","issue");engine.receive("sam",ack,now+4000);
        assertEquals(0,first("lily").getJSONObject("receipts").getJSONObject("sam").getLong("read"));
        assertFalse(first("sam").has("receipts"));
    }
    @Test public void syncRejectsGuestAndConflict()throws Exception{
        create();JSONObject msg=command("calendar").put("revision",0).put("title","New title").put("newAt",now+120000);
        engine.receive("sam",msg,now);assertEquals("error",last.get("sam").getString("op"));
        engine.receive("lily",msg,now);assertEquals("New title",first("sam").getString("title"));
        engine.receive("lily",msg.put("title","Lost change"),now);assertEquals("error",last.get("lily").getString("op"));
        assertEquals(now+120000,first("sam").getLong("at"));
    }
    @Test public void agendaIsHostOwnedAndSurvivesRestart()throws Exception{
        create();JSONObject msg=command("topics").put("topics",new JSONArray().put(new JSONObject().put("label","Review").put("minutes",12)));
        engine.receive("sam",msg,now);assertEquals("error",last.get("sam").getString("op"));
        engine.receive("lily",msg,now);engine.restore(saved);plan("sam","list");
        assertEquals(12,first("sam").getJSONArray("topics").getJSONObject(0).getInt("minutes"));
        plan("lily","enter");assertEquals("Review",last.get("lily").getJSONArray("topics").getJSONObject(0).getString("label"));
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
    @Test public void assignmentAndAuthority()throws Exception{
        create();
        JSONObject task=command("task83").put("text","Review plans").put("due",now+4000000);
        engine.receive("sam",task,now);assertEquals("error",last.get("sam").getString("op"));
        engine.receive("lily",task,now);
        String k=first("sam").getJSONArray("tasks83").getJSONObject(0).getString("key");
        engine.receive("tom",command("done83").put("item",k).put("on",true),now);
        assertEquals("error",last.get("tom").getString("op"));
        engine.receive("sam",command("done83").put("item",k).put("on",true),now);
        engine.restore(saved);plan("lily","list");assertTrue(first("lily").getJSONArray("tasks83").getJSONObject(0).getBoolean("done"));
        plan("lily","revoke");assertEquals("lily",first("lily").getJSONArray("tasks83").getJSONObject(0).getString("assignee"));
    }
    @Test public void summaryRequiresCurrentReviews()throws Exception{
        create();engine.receive("lily",command("summary83").put("text","Draft A"),now);
        String k=first("sam").getJSONObject("summary83").getString("key");
        engine.receive("sam",command("review83").put("item",k).put("on",true),now);
        assertTrue(first("lily").getJSONObject("summary83").getBoolean("approved"));
        engine.receive("lily",command("summary83").put("text","Draft B"),now);
        engine.receive("sam",command("review83").put("item",k).put("on",true),now);
        assertEquals("error",last.get("sam").getString("op"));
        assertFalse(first("lily").getJSONObject("summary83").getBoolean("approved"));
        engine.receive("lily",command("issue").put("to","tom"),now);
        assertFalse(first("tom").has("summary83"));
    }
    @Test public void oneCurrentBallotAndClosedPoll()throws Exception{
        create();engine.receive("lily",command("ask83").put("text","Next site?").put("options",new JSONArray().put("East").put("West")),now);
        String k=first("sam").getJSONObject("poll83").getString("key");
        JSONObject vote=command("vote83").put("item",k);
        engine.receive("sam",vote.put("choice",1),now);engine.receive("sam",vote.put("choice",0),now);
        JSONObject view=first("lily").getJSONObject("poll83");
        assertEquals("[1,0]",view.getJSONArray("counts").toString());assertFalse(view.has("votes"));assertEquals(-1,view.getInt("mine"));
        engine.receive("lily",command("close83").put("item",k),now);
        engine.receive("sam",vote.put("choice",1),now);
        assertEquals("error",last.get("sam").getString("op"));
    }
    @Test public void attachmentOrderRevocationAndCleanup()throws Exception{
        create();Map<String,byte[]> blobs=new HashMap<>();
        engine.files.disk=new Files83.Storage(){
            public void saveFile(String id,byte[] b){blobs.put(id,b);}
            public byte[] readFile(String id){return blobs.get(id);}
            public void deleteFile(String id){blobs.remove(id);}
        };
        engine.receive("lily",command("begin83").put("name","Notes.txt").put("format","text/plain").put("size",12290),now);
        String k=last.get("lily").getString("item");
        JSONObject part=command("part83").put("item",k).put("offset",12288).put("bytes","QUI=");
        engine.receive("lily",part,now);assertTrue(blobs.isEmpty());
        engine.receive("lily",command("part83").put("item",k).put("offset",0).put("bytes",Base64.getEncoder().encodeToString(new byte[12288])),now);
        engine.receive("lily",part,now);assertEquals(12290,blobs.get(k).length);
        assertFalse(first("sam").getJSONArray("files83").getJSONObject(0).has("bytes"));
        engine.receive("sam",command("read83").put("item",k),now);
        assertArrayEquals(blobs.get(k),Base64.getDecoder().decode(last.get("sam").getString("bytes")));
        plan("lily","revoke");engine.receive("sam",command("read83").put("item",k),now);
        assertEquals("error",last.get("sam").getString("op"));
        plan("lily","delete");assertTrue(blobs.isEmpty());
    }
    @Test public void afterMeetingWorkSurvivesRestart()throws Exception{
        engine.receive("lily",schedule().put("repeat","once"),now);id=last.get("lily").getString("focus");plan("lily","issue");
        engine.receive("lily",command("task83").put("text","Follow up").put("due",now+Work83.DAY),now);
        now+=10000000;engine.restore(saved);plan("sam","list");
        assertEquals(0,last.get("sam").getJSONArray("rows").length());
        assertEquals(1,last.get("sam").getJSONArray("past83").length());
        now+=Work83.DAY*32;plan("sam","list");assertEquals(0,last.get("sam").getJSONArray("past83").length());
    }
    @Test public void scheduledSeatSurvivesSwitch()throws Exception{
        start();group("lily","admit");assertTrue(groups.inRoom("sam"));
        groups.offline("sam",now);groups.sweep(now+48000);assertTrue(groups.inRoom("sam"));
        groups.sweep(now+61000);assertFalse(groups.inRoom("sam"));
    }
}
