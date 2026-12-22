package com.sentongoharuna.callserver;
import static org.junit.Assert.*;
import org.junit.Test;
import java.util.UUID;
public class Screen76Test {
    @Test public void onlyRingingPeersCanExchangeQuestions(){
        Rooms75 p=new Rooms75();String id=UUID.randomUUID().toString();
        p.route(id,"a","b","call","offer",1);
        assertNull(p.route(id,"a","b","","reply",2));
        assertNull(p.route(id,"x","a","","question",3));
        assertNull(p.route(id,"a","b","","question",4));
        assertNotNull(p.route(id,"b","a","","question",5));
        assertNull(p.route(id,"b","a","","question",6));
        assertNotNull(p.route(id,"a","b","","reply",7));
        assertNotNull(p.route(id,"b","a","","answer",8));
        assertNull(p.route(id,"b","a","","question",9));
    }
    @Test public void revokeIsScoped(){
        Rooms75 p=new Rooms75();String id=UUID.randomUUID().toString();
        p.invite("alice","phone",false,1);p.invite("alice","wake",false,1);
        p.route(id,"alice","beta","call","offer",1);
        assertTrue(p.revoke("phone/alice"));
        assertTrue(p.accounts.containsKey("wake/alice"));
        assertFalse(p.accounts.containsKey("phone/alice"));
        assertFalse(p.rooms.containsKey(id));
    }
}
