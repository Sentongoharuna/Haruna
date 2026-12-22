package com.sentongoharuna.pulse

import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import org.webrtc.*
import java.nio.ByteBuffer

/** One point-to-point connection. All mutable state is confined to the main looper. */
internal class DuRtcLeg(
    val id:String, val handle:String, factory:PeerConnectionFactory, mine:AudioTrack?,
    private val signal:(JSONObject)->Unit,
    private val data:(DuRtcLeg,JSONObject)->Unit,
    private val changed:(DuRtcLeg)->Unit,
    private val failed:(DuRtcLeg)->Unit,
    iceServers:List<PeerConnection.IceServer> = emptyList()
) {
    private val main=Handler(Looper.getMainLooper())
    private var closed=false
    private var incoming:AudioTrack?=null
    private var channel:DataChannel?=null
    private val ice=mutableListOf<IceCandidate>()
    private var remoteSet=false
    private var announced=false
    private val localIce=mutableListOf<JSONObject>()
    var audible=false
        set(value){field=value;incoming?.setEnabled(value)}
    var connected=false
        private set
    val open get()=!closed && connected && channel?.state()==DataChannel.State.OPEN
    val hasAudio get()=incoming!=null
    private fun later(block:()->Unit){main.post{if(!closed)block()}}
    private fun listen(dc:DataChannel){
        if(channel!=null){dc.close();return}
        channel=dc
        dc.registerObserver(object:DataChannel.Observer{
            override fun onBufferedAmountChange(previous:Long){}
            override fun onStateChange()=later{changed(this@DuRtcLeg)}
            override fun onMessage(buffer:DataChannel.Buffer){
                if(buffer.binary || buffer.data.remaining()>64000)return
                val bytes=ByteArray(buffer.data.remaining())
                buffer.data.get(bytes)
                later{runCatching{JSONObject(String(bytes,Charsets.UTF_8))}.getOrNull()?.let{data(this@DuRtcLeg,it)}}
            }
        })
        changed(this)
    }
    private val observer=object:PeerConnection.Observer{
        override fun onSignalingChange(state:PeerConnection.SignalingState?){}
        override fun onIceConnectionChange(state:PeerConnection.IceConnectionState?)=later{
            connected=state==PeerConnection.IceConnectionState.CONNECTED || state==PeerConnection.IceConnectionState.COMPLETED
            if(state==PeerConnection.IceConnectionState.FAILED)failed(this@DuRtcLeg) else changed(this@DuRtcLeg)
        }
        override fun onIceConnectionReceivingChange(receiving:Boolean){}
        override fun onIceGatheringChange(state:PeerConnection.IceGatheringState?){}
        override fun onIceCandidate(candidate:IceCandidate?)=later{
            if(candidate!=null){
                val msg=JSONObject().put("kind","ice").put("mid",candidate.sdpMid)
                    .put("line",candidate.sdpMLineIndex).put("sdp",candidate.sdp)
                if(announced)signal(msg) else localIce.add(msg)
            }
        }
        override fun onIceCandidatesRemoved(candidates:Array<out IceCandidate>?){}
        override fun onAddStream(stream:MediaStream?){}
        override fun onRemoveStream(stream:MediaStream?){}
        override fun onDataChannel(channel:DataChannel?)=later{if(channel!=null)listen(channel)}
        override fun onRenegotiationNeeded(){}
        override fun onAddTrack(receiver:RtpReceiver?,streams:Array<out MediaStream>?)=later{
            incoming=receiver?.track() as? AudioTrack
            incoming?.setEnabled(audible)
            changed(this@DuRtcLeg)
        }
    }
    private val pc=requireNotNull(factory.createPeerConnection(PeerConnection.RTCConfiguration(iceServers).apply{
        sdpSemantics=PeerConnection.SdpSemantics.UNIFIED_PLAN
    },observer))
    init{if(mine!=null)pc.addTrack(mine,listOf("du"))}
    fun post(event:JSONObject):Boolean=runCatching{
        val bytes=event.toString().toByteArray()
        open && bytes.size<=63000 && channel!!.send(DataChannel.Buffer(ByteBuffer.wrap(bytes),false))
    }.getOrDefault(false)
    fun addVoice(track:AudioTrack){pc.addTrack(track,listOf("du"))}
    fun listenOnly(){pc.addTransceiver(MediaStreamTrack.MediaType.MEDIA_TYPE_AUDIO,RtpTransceiver.RtpTransceiverInit(RtpTransceiver.RtpTransceiverDirection.RECV_ONLY))}
    fun offer(){
        listen(requireNotNull(pc.createDataChannel("du74",DataChannel.Init())))
        pc.createOffer(callback{local(it)},MediaConstraints())
    }
    fun accept(event:JSONObject){
        when(val kind=event.optString("kind")){
            "offer","answer"->{
                val sdp=SessionDescription(if(kind=="offer")SessionDescription.Type.OFFER else SessionDescription.Type.ANSWER,event.getString("sdp"))
                pc.setRemoteDescription(callback{
                    remoteSet=true;ice.forEach{pc.addIceCandidate(it)};ice.clear()
                    if(kind=="offer")pc.createAnswer(callback{local(it)},MediaConstraints())
                },sdp)
            }
            "ice"->{
                val c=IceCandidate(event.optString("mid"),event.optInt("line"),event.optString("sdp"))
                if(remoteSet)pc.addIceCandidate(c) else if(ice.size<128)ice.add(c)
            }
        }
    }
    private fun local(sdp:SessionDescription){
        pc.setLocalDescription(callback{
            signal(JSONObject().put("kind",sdp.type.canonicalForm()).put("sdp",sdp.description))
            announced=true;localIce.forEach(signal);localIce.clear()
        },sdp)
    }
    private fun callback(success:(SessionDescription)->Unit)=object:SdpObserver{
        override fun onCreateSuccess(description:SessionDescription?)=later{if(description!=null)success(description)}
        override fun onSetSuccess()=later{success(SessionDescription(SessionDescription.Type.OFFER,""))}
        override fun onCreateFailure(error:String?)=later{failed(this@DuRtcLeg)}
        override fun onSetFailure(error:String?)=later{failed(this@DuRtcLeg)}
    }
    fun checkAudio(result:(Boolean)->Unit){
        if(!open || !hasAudio){result(false);return}
        pc.getStats(RTCStatsCollectorCallback{report->
            val incomingAudio=report.statsMap.values.any{stat->
                stat.type=="inbound-rtp" && (stat.members["kind"]=="audio" || stat.members["mediaType"]=="audio") &&
                    (stat.members["packetsReceived"] as? Number)?.toLong()?.let{it>0}==true
            }
            later{result(incomingAudio && open)}
        })
    }
    fun pairingCode():String{
        val fingerprints=listOf(pc.localDescription,pc.remoteDescription).map{
            it?.description?.lineSequence()?.firstOrNull{line->line.startsWith("a=fingerprint:")}?.trim().orEmpty()
        }.sorted()
        if(fingerprints.any{it.isBlank()})return ""
        return java.security.MessageDigest.getInstance("SHA-256").digest(fingerprints.joinToString("|").toByteArray())
            .take(4).joinToString(""){Integer.toHexString(it.toInt() and 255).padStart(2,'0').uppercase(java.util.Locale.ROOT)}
    }
    fun close(){
        if(closed)return
        closed=true
        channel?.unregisterObserver();channel?.close();channel?.dispose();channel=null
        pc.close();pc.dispose()
    }
}
