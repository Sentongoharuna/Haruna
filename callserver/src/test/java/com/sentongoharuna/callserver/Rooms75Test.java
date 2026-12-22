package com.sentongoharuna.callserver;
import static org.junit.Assert.*;
import org.junit.Test;
import java.security.*;
import java.util.*;
import java.util.concurrent.*;
import org.json.JSONObject;
import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;
import com.sentongoharuna.du.Device75;

public class Rooms75Test {
    private static KeyPair key()throws Exception{
        KeyPairGenerator g=KeyPairGenerator.getInstance("EC");g.initialize(256);return g.generateKeyPair();
    }
    private static String sign(KeyPair k,String data)throws Exception{
        Signature s=Signature.getInstance("SHA256withECDSA");s.initSign(k.getPrivate());s.update(data.getBytes("UTF-8"));
        return Device75.hex(s.sign());
    }
    @Test public void oneTimeTickets()throws Exception{
        Rooms75 policy=new Rooms75();String code=policy.invite("one","phone",false,100);
        KeyPair k=key(),other=key();
        String proof=Device75.proof("pin","challenge","one","phone");
        String pub=Device75.hex(k.getPublic().getEncoded());
        assertTrue(policy.authenticate("pin","challenge","one","phone",code,pub,sign(k,proof),101));
        assertFalse(policy.authenticate("pin","challenge","one","phone",code,Device75.hex(other.getPublic().getEncoded()),sign(other,proof),102));
        assertFalse(policy.authenticate("pin","fresh","one","phone","",pub,sign(k,proof),103));
        assertTrue(policy.authenticate("pin","fresh","one","phone","",pub,sign(k,Device75.proof("pin","fresh","one","phone")),104));
        code=policy.invite("two","phone",false,1);
        assertFalse(policy.authenticate("pin","challenge","two","phone",code,pub,sign(k,Device75.proof("pin","challenge","two","phone")),310000));
    }
    @Test public void rooms(){
        Rooms75 policy=new Rooms75();String id=UUID.randomUUID().toString();
        assertNotNull(policy.route(id,"a","b","call","offer",1));
        assertNull(policy.route(id,"a","b","call","offer",2));
        assertNull(policy.route(id,"c","a","call","ice",3));
        assertNull(policy.route(id,"a","b","call","answer",4));
        assertNotNull(policy.route(id,"b","a","call","answer",5));
        assertNotNull(policy.route(id,"a","b","call","bye",6));
        assertNull(policy.route(id,"b","a","call","ice",7));
        assertNull(policy.route(id,"a","b","call","offer",8));
        String next=UUID.randomUUID().toString();
        policy.route(next,"a","b","call","offer",10);
        assertNull(policy.route(next,"b","a","call","answer",45011));
    }
    @Test public void throttleAndTurn()throws Exception{
        Rooms75 p=new Rooms75();
        for(int i=0;i<6;i++)assertNotNull(p.route(UUID.randomUUID().toString(),"a","b","call","offer",i));
        assertNull(p.route(UUID.randomUUID().toString(),"a","b","call","offer",7));
        for(int i=0;i<12;i++)assertTrue(p.allow("login/1",i,12));
        assertFalse(p.allow("login/1",13,12));assertTrue(p.allow("login/1",61000,12));
        assertNull(Rooms75.turn("","", "a",1000));
        JSONObject c=Rooms75.turn("turns:relay.example.org:5349",Device75.random(),"a",1000);
        assertEquals(601,c.getLong("expires"));assertTrue(c.getString("name").endsWith(":a"));
    }
    @Test public void encryptedDeviceLogin()throws Exception{
        CallServerService.Relay host=new CallServerService.Relay("127.0.0.1",0);
        host.start();
        try{
            for(int i=0;i<100 && host.getPort()==0;i++)Thread.sleep(40);
            String[] ticket=Device75.parse(host.invite("alpha","phone",true),"phone");
            KeyPair k=key();CountDownLatch login=new CountDownLatch(1);
            WebSocketClient client=new WebSocketClient(new java.net.URI("wss://127.0.0.1:"+host.getPort()+"/v2/call")){
                public void onOpen(ServerHandshake h){}
                public void onClose(int code,String reason,boolean remote){}
                public void onError(Exception e){e.printStackTrace();}
                public void onMessage(String text){
                    try{
                        JSONObject e=new JSONObject(text);
                        if(e.optString("type").equals("registered") && e.optBoolean("business"))login.countDown();
                        if(e.optString("type").equals("challenge")){
                            send(new JSONObject().put("type","hello").put("account","alpha").put("role","phone")
                                .put("ticket",ticket[4]).put("pub",Device75.hex(k.getPublic().getEncoded()))
                                .put("signature",sign(k,Device75.proof(host.pin,e.getString("nonce"),"alpha","phone"))).toString());
                        }
                    }catch(Exception ex){throw new RuntimeException(ex);}
                }
            };
            client.setSocketFactory(Device75.pinned(ticket[3]));
            try{assertTrue(client.connectBlocking(8,TimeUnit.SECONDS));assertTrue(login.await(6,TimeUnit.SECONDS));}
            finally{client.close();}
        }finally{host.stop(1500);}
    }
}
