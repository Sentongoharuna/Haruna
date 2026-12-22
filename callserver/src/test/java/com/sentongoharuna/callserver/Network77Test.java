package com.sentongoharuna.callserver;
import org.junit.Test;
import static org.junit.Assert.*;
import com.sentongoharuna.du.Device75;
import org.json.JSONObject;
import java.util.UUID;
public class Network77Test {
    @Test public void endpointInput(){
        for(String value:new String[]{"192.168.0.1","calls.example.org","[2001:db8::1]"})
            assertTrue(value,Device75.address(value));
        for(String value:new String[]{"http://host","host@other.org","a..b","[abc]",".org","127.1","222.303.0.1","0.0.0.0","server.net:80","server.net/path"})
            assertFalse(value,Device75.address(value));
    }
    @Test public void accountsSurviveRoomsAndSecretsDoNot()throws Exception{
        Rooms75 first=new Rooms75();String code=first.invite("tina","phone",false,1000);
        Rooms75.Member m=first.accounts.get("phone/tina");m.pub="abcd";m.ticket="";m.lastSeen=2000;
        assertTrue(m.number.matches("DU-[0-9]{9}"));
        first.invite("remote","phone",false,2000);
        String child=first.link("tina","Office tablet",2100);
        assertFalse(child.isEmpty());
        Rooms75.Member c=first.accounts.get("phone/"+child);c.pub="ef12";c.ticket="";
        assertEquals(c.number,m.number);assertEquals("",first.link(child,"Other",2200));
        String room=UUID.randomUUID().toString();
        first.route(room,"tina","remote","call","offer",2400);
        String state=first.snapshot();
        assertFalse(state.contains(code));assertFalse(state.contains(room));
        Rooms75 next=new Rooms75();next.restore(state);
        assertEquals(2,next.accounts.size());assertTrue(next.rooms.isEmpty());
        assertEquals("Office tablet",next.accounts.get("phone/"+child).label);
        assertEquals(m.number,next.accounts.get("phone/tina").number);
        assertFalse(next.accounts.containsKey("phone/remote"));
        assertTrue(next.revoke("phone/tina"));next.invite("tina","phone",false,3000);
        assertEquals(m.number,next.accounts.get("phone/tina").number);
    }
    @Test public void restartRequiresLiveRoomAndCorrectPeer(){
        Rooms75 state=new Rooms75();
        String id=UUID.randomUUID().toString();
        state.route(id,"aa","bb","call","offer",1);
        assertNull(state.route(id,"aa","bb","","restart_offer",3));
        state.route(id,"bb","aa","","answer",4);
        assertNull(state.route(id,"cc","aa","","recheck",5));
        assertNull(state.route(id,"bb","aa","","restart_answer",6));
        assertNotNull(state.route(id,"bb","aa","","recheck",7));
        assertNotNull(state.route(id,"aa","bb","","restart_offer",8));
        assertNotNull(state.route(id,"bb","aa","","restart_answer",9));
        assertNull(state.route(id,"bb","aa","","restart_answer",10));
        assertNull(state.route(id,"aa","bb","","restart_offer",3700000));
    }
    @Test public void serverRejectsCrossAccountDeviceControls()throws Exception{
        CallServerService.Relay relay=new CallServerService.Relay("127.0.0.1",0);relay.start();
        try{
            for(int i=0;i<100 && relay.getPort()==0;i++)Thread.sleep(40);
            Invitation75Test.Client a=new Invitation75Test.Client(relay,"anna","phone",false);
            Invitation75Test.Client b=new Invitation75Test.Client(relay,"brian","phone",false);
            try{
                a.login();b.login();
                a.send("{\"type\":\"link77\",\"label\":\"Second phone\"}");
                String child=Device75.parse(a.next("link77").getString("code"),"phone")[1];
                assertEquals(2,a.next("devices77").getJSONArray("list").length());
                b.send(new JSONObject().put("type","remove77").put("handle",child).toString());
                assertEquals(1,b.next("devices77").getJSONArray("list").length());
                a.send("{\"type\":\"devices77\"}");
                assertEquals(2,a.next("devices77").getJSONArray("list").length());
                a.send(new JSONObject().put("type","remove77").put("handle",child).toString());
                assertEquals(1,a.next("devices77").getJSONArray("list").length());
            }finally{a.close();b.close();}
        }finally{relay.stop(1500);}
    }
}
