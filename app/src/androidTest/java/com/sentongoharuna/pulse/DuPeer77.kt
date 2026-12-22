package com.sentongoharuna.pulse

import android.os.Handler
import android.os.Looper
import com.sentongoharuna.du.Device75
import java.net.URI
import java.security.KeyPairGenerator
import java.security.Signature
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.java_websocket.client.WebSocketClient
import org.java_websocket.handshake.ServerHandshake
import org.json.JSONObject
import org.webrtc.PeerConnectionFactory

/** A second, independent account confined to the emulator test APK and its loopback host. */
internal class DuPeer77(code:String):WebSocketClient(URI("wss://127.0.0.1:8765/v2/call")){
    private val cfg=Device75.parse(code,"phone")
    private val key=KeyPairGenerator.getInstance("EC").apply{initialize(256)}.generateKeyPair()
    private val main=Handler(Looper.getMainLooper())
    private val login=CountDownLatch(1)
    private var leg:DuRtcLeg?=null
    private var factory:PeerConnectionFactory?=null
    val ack=CountDownLatch(1)
    val received=CountDownLatch(1)
    var duId=""
    private val receipt=UUID.randomUUID().toString()
    @Volatile private var done=false
    init{
        check(cfg[0]=="127.0.0.1" && cfg[1]=="office")
        setSocketFactory(Device75.pinned(cfg[3]))
    }
    fun enrol(){
        check(connectBlocking(8,TimeUnit.SECONDS) && login.await(8,TimeUnit.SECONDS)){"Second endpoint failed to enrol"}
        check(duId.matches(Regex("DU-[0-9]{9}")))
    }
    override fun onOpen(h:ServerHandshake?){}
    override fun onError(e:Exception?){}
    override fun onClose(c:Int,s:String?,r:Boolean){}
    override fun onMessage(raw:String){
        val e=JSONObject(raw)
        when(e.optString("type")){
            "challenge"->{
                val signer=Signature.getInstance("SHA256withECDSA")
                signer.initSign(key.private)
                signer.update(Device75.proof(cfg[3],e.getString("nonce"),cfg[1],cfg[2]).toByteArray())
                send(JSONObject().put("type","hello").put("v",77).put("account",cfg[1]).put("role",cfg[2])
                    .put("ticket",cfg[4]).put("pub",Device75.hex(key.public.encoded))
                    .put("signature",Device75.hex(signer.sign())).toString())
            }
            "registered"->{duId=e.getString("number");login.countDown()}
            "rtc"->if(e.optString("from")=="studio")main.post{if(!done)accept(e)}
        }
    }
    private fun accept(e:JSONObject){
        val id=e.getString("id")
        if(e.optString("kind")=="offer" && leg==null){
            val f=PeerConnectionFactory.builder().createPeerConnectionFactory()
            factory=f
            leg=DuRtcLeg(id,"studio",f,null,{event->
                send(event.put("type","rtc").put("to","studio").put("id",id).put("mode","call").toString())
            },{peer,data->
                if(data.optString("type")=="text" && data.optString("body")=="Can you read this?"){
                    peer.post(JSONObject().put("type","ack").put("call",id).put("id",data.getString("id")))
                    val answer=JSONObject().put("type","text").put("call",id).put("id",receipt).put("body","Yes, loud and clear.")
                    // Deliver a duplicate intentionally. The phone must display the line once.
                    peer.post(answer);peer.post(answer);received.countDown()
                }else if(data.optString("type")=="ack" && data.optString("id")==receipt)ack.countDown()
            },{},{})
        }
        if(leg?.id==id)leg?.accept(e)
    }
    fun release(){
        done=true;leg?.close();factory?.dispose();close()
    }
}
