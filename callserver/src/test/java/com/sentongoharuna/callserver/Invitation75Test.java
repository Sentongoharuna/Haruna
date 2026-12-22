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

/** Local, pinned TLS sockets. No public endpoint or mobile credentials are involved. */
public class Invitation75Test {
    static class Client extends WebSocketClient {
        final String[] ticket;
        final KeyPair key;
        final BlockingQueue<JSONObject> messages=new LinkedBlockingQueue<>();
        Client(CallServerService.Relay host,String who,String role,boolean business)throws Exception{
            super(new java.net.URI("wss://127.0.0.1:"+host.getPort()+"/v2/call"));
            ticket=Device75.parse(host.invite(who,role,business),role);
            KeyPairGenerator gen=KeyPairGenerator.getInstance("EC");gen.initialize(256);key=gen.generateKeyPair();
            setSocketFactory(Device75.pinned(ticket[3]));
        }
        @Override public void onOpen(ServerHandshake h){}
        @Override public void onClose(int code,String reason,boolean remote){}
        @Override public void onError(Exception e){e.printStackTrace();}
        @Override public void onMessage(String raw){
            try{
                JSONObject e=new JSONObject(raw);
                if(!"challenge".equals(e.optString("type"))){messages.offer(e);return;}
                Signature sig=Signature.getInstance("SHA256withECDSA");sig.initSign(key.getPrivate());
                sig.update(Device75.proof(ticket[3],e.getString("nonce"),ticket[1],ticket[2]).getBytes("UTF-8"));
                send(new JSONObject().put("type","hello").put("account",ticket[1]).put("role",ticket[2])
                    .put("ticket",ticket[4]).put("pub",Device75.hex(key.getPublic().getEncoded()))
                    .put("signature",Device75.hex(sig.sign())).toString());
            }catch(Exception err){throw new RuntimeException(err);}
        }
        JSONObject next(String type)throws Exception{
            for(int i=0;i<12;i++){
                JSONObject e=messages.poll(5,TimeUnit.SECONDS);
                assertNotNull("Missing "+type,e);
                if(type.equals(e.getString("type")))return e;
            }
            throw new AssertionError(type);
        }
        void login()throws Exception{assertTrue(connectBlocking(8,TimeUnit.SECONDS));next("registered");}
    }
    @Test public void closedAppGetsOnlyWakeAndPhoneGetsTheOfferOnce()throws Exception{
        CallServerService.Relay host=new CallServerService.Relay("127.0.0.1",0);
        host.start();
        try{
            for(int i=0;i<100 && host.getPort()==0;i++)Thread.sleep(40);
            Client wake=new Client(host,"beta","wake",false);
            Client caller=new Client(host,"alpha","phone",true);
            Client phone=new Client(host,"beta","phone",false);
            try{
                wake.login();caller.login();
                String id=UUID.randomUUID().toString();
                JSONObject offer=new JSONObject().put("type","rtc").put("id",id).put("mode","call").put("kind","offer")
                    .put("to","beta").put("from","spoof").put("purpose","Private").put("issuerKey","spoof");
                caller.send(offer.toString());
                assertEquals(1,wake.next("wake").length());
                phone.login();
                JSONObject present=phone.next("presence");
                assertTrue(present.getBoolean("wake"));
                assertEquals(2,present.getInt("devices"));
                JSONObject actual=phone.next("rtc");
                assertEquals("alpha",actual.getString("from"));
                assertEquals("alpha",actual.getString("issuer"));
                assertEquals(Device75.hex(caller.key.getPublic().getEncoded()),actual.getString("issuerKey"));
                assertEquals("Private",actual.getString("purpose"));
                assertTrue(host.policy.rooms.get(id).pending.isEmpty());
                caller.send(offer.toString());
                caller.next("unavailable");
                phone.send(new JSONObject().put("type","report").put("id",id).toString());
                phone.next("reported");
                assertEquals("alpha",host.lastFlag);
                assertTrue(wake.messages.isEmpty());
            }finally{phone.close();caller.close();wake.close();}
        }finally{host.stop(1500);}
    }
}
