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
                send(JSONObject().put("type","hello").put("v",78).put("video78",true).put("account",cfg[1]).put("role",cfg[2])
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
            val f=PeerConnectionFactory.builder()
                .setVideoEncoderFactory(org.webrtc.DefaultVideoEncoderFactory(null,true,true))
                .setVideoDecoderFactory(org.webrtc.DefaultVideoDecoderFactory(null)).createPeerConnectionFactory()
            factory=f
            leg=DuRtcLeg(id,"studio",f,null,{event->
                send(event.put("type","rtc").put("to","studio").put("id",id).put("mode","call").toString())
            },{peer,data->
                if(data.optString("type")=="du78")videoSignal(data)
                else if(data.optString("type")=="text" && data.optString("body")=="Can you read this?"){
                    peer.post(JSONObject().put("type","ack").put("call",id).put("id",data.getString("id")))
                    val answer=JSONObject().put("type","text").put("call",id).put("id",receipt).put("body","Yes, loud and clear.")
                    // Deliver a duplicate intentionally. The phone must display the line once.
                    peer.post(answer);peer.post(answer);received.countDown()
                }else if(data.optString("type")=="ack" && data.optString("id")==receipt)ack.countDown()
            },{},{})
        }
        if(leg?.id==id)leg?.accept(e)
    }
    private var connection:VideoLink78?=null
    private var token=""
    private var count=0
    @Volatile var receivedCamera=0
    @Volatile var off=false
    @Volatile var failed=false
    @Volatile var invitation=false
    fun acceptVideo(){
        val peer=requireNotNull(leg)
        val v=VideoLink78(requireNotNull(factory),emptyList(),false,org.webrtc.VideoSink{
            receivedCamera++
        },{packet->videoMessage(packet)},{
            connection?.input?.onCapturerStarted(true)
            connection?.enable(true)
            videoMessage(JSONObject().put("op","camera").put("on",true))
            pattern()
        },{failed=true},{})
        connection=v
        check(peer.open && videoMessage(JSONObject().put("op","yes")))
    }
    private fun videoMessage(e:JSONObject):Boolean{
        val p=leg ?:return false
        return p.post(e.put("type","du78").put("id",token).put("call",p.id))
    }
    private fun videoSignal(e:JSONObject){
        if(e.optString("op")=="ask"){token=e.getString("id");invitation=true;return}
        if(e.optString("id")!=token)return
        when(e.optString("op")){
            "stop"->{connection?.close();connection=null;invitation=false}
            "camera"->off=!e.optBoolean("on")
            else->connection?.event(e)
        }
    }
    // A moving YUV test signal sent over the negotiated video track, never drawn into app views.
    private fun pattern(){
        val v=connection ?:return
        val w=480;val h=270
        val y=ByteArray(w*h)
        val u=ByteArray(w*h/4)
        val vv=ByteArray(w*h/4)
        val luma=intArrayOf(195,165,144,130,100,85,62)
        val blue=intArrayOf(128,47,149,60,196,103,206)
        val red=intArrayOf(128,145,43,60,196,209,111)
        for(j in 0 until h)for(i in 0 until w){
            val stripe=i*7/w
            val band=j>=202
            val mark=i in count%440 until count%440+27 && j in 215..252
            y[j*w+i]=(if(mark)217 else if(band)27 else luma[stripe]).toByte()
            if(i%2==0 && j%2==0){
                val index=j/2*w/2+i/2
                u[index]=(if(band)130 else blue[stripe]).toByte()
                vv[index]=(if(band)126 else red[stripe]).toByte()
            }
        }
        count+=9
        val b=org.webrtc.JavaI420Buffer.allocate(w,h)
        try{
            b.dataY.put(y);b.dataU.put(u);b.dataV.put(vv)
            v.input.onFrameCaptured(org.webrtc.VideoFrame(b,0,System.nanoTime()))
        }finally{b.release()}
        main.postDelayed({if(!done && v===connection)pattern()},99)
    }
    fun release(){
        done=true;connection?.close();connection=null;leg?.close();factory?.dispose();close()
    }
}
