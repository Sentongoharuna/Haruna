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
        check(cfg[0]=="127.0.0.1" && cfg[1] in setOf("office","studioeast"))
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
                send(JSONObject().put("type","hello").put("v",83).put("video78",true).put("account",cfg[1]).put("role",cfg[2])
                    .put("ticket",cfg[4]).put("pub",Device75.hex(key.public.encoded))
                    .put("signature",Device75.hex(signer.sign())).toString())
            }
            "registered"->{duId=e.getString("number");login.countDown()}
            "plan80"->if(e.optString("op")=="list")plans80=e.getJSONArray("rows")
                else if(e.optString("op")=="part83" && e.has("bytes"))file83=String(android.util.Base64.decode(e.getString("bytes"),android.util.Base64.NO_WRAP),Charsets.UTF_8)
            "group79"->main.post{if(!done)groupEvent(e)}
            "rtc"->if(e.optString("from")=="studio")main.post{if(!done)accept(e)}
        }
    }
    @Volatile var file83=""
    @Volatile var plans80=org.json.JSONArray()
    fun plan80(op:String){
        val e=JSONObject().put("type","plan80").put("op",op).put("to","studio")
        if(op=="rsvp")e.put("reply","accepted")
        if(op=="save")e.put("wall",wall80()).put("zone","Africa/Kampala").put("title","Project review").put("repeat","weekly")
        else{val row=plans80.getJSONObject(0);e.put("id",row.getString("id")).put("at",row.getLong("at"))}
        send(e.toString())
    }
    fun wall80()=java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm",java.util.Locale.ROOT).apply{
        timeZone=java.util.TimeZone.getTimeZone("Africa/Kampala")
    }.format(java.util.Date(System.currentTimeMillis()+600000L))
    var room:GroupMesh79?=null
        private set
    var replied=false
    private fun groupEvent(e:JSONObject){
        val roomId=e.getString("id")
        when(e.getString("op")){
            "invite"->if(e.optString("host")=="studio"){
                connection?.close();connection=null;leg?.close();leg=null
                send(JSONObject().put("type","group79").put("id",roomId).put("op","join").toString())
            }
            "state"->{
                val f=factory ?:PeerConnectionFactory.builder()
                    .setVideoEncoderFactory(org.webrtc.DefaultVideoEncoderFactory(null,true,true))
                    .setVideoDecoderFactory(org.webrtc.DefaultVideoDecoderFactory(null)).createPeerConnectionFactory().also{factory=it}
                val fresh=room==null
                val m=room ?: GroupMesh79(roomId,cfg[1],f,null,{emptyList()},{event->send(event.toString())},{_,_->},
                    {h,msg->
                        if(h=="studio" && msg.optString("kind")=="typed"){
                            room?.post(h,JSONObject().put("kind","receipt").put("key",msg.getString("key")))
                            if(!replied){
                                val body=if(cfg[1]=="office")"The picture is clear here." else "I can see both feeds."
                                val reply=JSONObject().put("kind","typed").put("key",newDuId()).put("body",body)
                                room?.post(h,reply);room?.post(h,reply);replied=true
                            }
                        }
                    },{}).also{room=it}
                m.roster(e)
                if(fresh){
                    send(JSONObject().put("type","group79").put("id",roomId).put("op","devices").put("camera",true).toString())
                    m.input.onCapturerStarted(true);m.enable(true);pattern(true)
                }
            }
            "signal"->room?.signal(e)
            "closed"->{room?.close();room=null}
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
    private fun pattern(group:Boolean=false){
        val v:VideoSender79=(if(group)room else connection) ?:return
        val w=if(group)320 else 480;val h=if(group)180 else 270
        val y=ByteArray(w*h)
        val u=ByteArray(w*h/4)
        val vv=ByteArray(w*h/4)
        val luma=intArrayOf(195,165,144,130,100,85,62)
        val blue=intArrayOf(128,47,149,60,196,103,206)
        val red=intArrayOf(128,145,43,60,196,209,111)
        for(j in 0 until h)for(i in 0 until w){
            val stripe=if(group && cfg[1]=="studioeast")6-j*7/h else i*7/w
            val band=j>=h*3/4
            val mark=i in count%(w-40) until count%(w-40)+27 && j in h*4/5..h*9/10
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
        main.postDelayed({if(!done && (v===connection || v===room))pattern(group)},if(group)180L else 99L)
    }
    fun release(){
        done=true;room?.close();room=null;connection?.close();connection=null;leg?.close();factory?.dispose();close()
    }
}
