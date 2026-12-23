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
    iceServers:List<PeerConnection.IceServer> = emptyList(),
    outbound79:VideoTrack?=null,private val render79:VideoSink?=null,
    private val voiceCap90:Int=48000
) {
    private val main=Handler(Looper.getMainLooper())
    private var closed=false
    private var incoming:AudioTrack?=null
    private var picture79:VideoTrack?=null
    private var duration79=0.0
    private var energy79=0.0
    private val rate79=Rate78()
    private var channel:DataChannel?=null
    private val ice=mutableListOf<IceCandidate>()
    private var remoteSet=false
    private var announced=false
    private var everConnected=false
    var origin77=false
        private set
    var path77=""
        private set
    private var negotiating=false
    private var lastRestart=0L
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
            if(connected){everConnected=true;cap90(voiceCap90)}
            if(!everConnected && state==PeerConnection.IceConnectionState.FAILED)failed(this@DuRtcLeg) else changed(this@DuRtcLeg)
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
            when(val track=receiver?.track()){
                is AudioTrack->{incoming=track;track.setEnabled(audible)}
                is VideoTrack->if(render79!=null && picture79!==track){
                    picture79?.removeSink(render79);picture79=track;track.addSink(render79)
                }
            }
            changed(this@DuRtcLeg)
        }
    }
    private val pc=requireNotNull(factory.createPeerConnection(PeerConnection.RTCConfiguration(iceServers).apply{
        if(iceServers.isNotEmpty() && iceServers.all{it.urls.all{u->u.startsWith("turn:") || u.startsWith("turns:")}})
            iceTransportsType=PeerConnection.IceTransportsType.RELAY
        audioJitterBufferFastAccelerate=true
        audioJitterBufferMaxPackets=if(voiceCap90<=24000)100 else 60
        enableDscp=true
        continualGatheringPolicy=PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
        sdpSemantics=PeerConnection.SdpSemantics.UNIFIED_PLAN
    },observer))
    private var voiceSender90=mine?.let{pc.addTrack(it,listOf("du"))}
    var mic90:Double?=null
        private set
    var loss90:Double?=null
        private set
    var jitter91:Double?=null
        private set
    var voice90="Measuring"
        private set
    private fun cap90(bps:Int){
        val sender=voiceSender90?:return
        runCatching{
            val params=sender.parameters
            if(params.encodings.any{it.maxBitrateBps!=bps}){
                params.encodings.forEach{
                    it.maxBitrateBps=bps
                    it.bitratePriority=2.0
                    it.networkPriority=org.webrtc.Priority.HIGH
                }
                sender.setParameters(params)
            }
        }
    }
    private val send79=outbound79?.let{pc.addTrack(it,listOf("du"))}
    private var previous79=-1
    private var enabled81=true
    fun limit79(level:Int,enabled:Boolean=true){
        val sender=send79 ?:return
        if(closed || (level==previous79 && enabled==enabled81))return
        runCatching{
            val params=sender.parameters
            if(params.encodings.isEmpty())return
            params.encodings.forEach{
                it.active=enabled
                it.maxBitrateBps=intArrayOf(175000,460000,930000)[level]
                it.maxFramerate=intArrayOf(10,16,20)[level]
                it.scaleResolutionDownBy=if(level==0)2.0 else 1.0
            }
            if(sender.setParameters(params)){previous79=level;enabled81=enabled}
        }
    }
    var available81=-1.0
        private set
    var bufferDelay92:Double?=null
        private set
    private var emitted92=0.0
    private var delay92=0.0
    fun firstAudio92(report:(Long)->Unit){
        val start=android.os.SystemClock.elapsedRealtime()
        fun measure(){
            if(closed||android.os.SystemClock.elapsedRealtime()-start>20000)return
            pc.getStats(RTCStatsCollectorCallback{r->
                val audio=r.statsMap.values.firstOrNull{it.type=="inbound-rtp"&&it.members["kind"]=="audio"}
                val count=(audio?.members?.get("jitterBufferEmittedCount") as? Number)?.toLong()?:0
                later{if(count>0)report(android.os.SystemClock.elapsedRealtime()-start)else main.postDelayed({measure()},150)}
            })
        }
        main.postDelayed({measure()},100)
    }
    fun sample79(result:(Double,Int,Long,Double,Double)->Unit){
        if(closed || !open)return
        pc.getStats(RTCStatsCollectorCallback{report->
            val stats=report.statsMap.values
            val audio=stats.firstOrNull{it.type=="inbound-rtp" && it.members["kind"]=="audio"}?.members
            val direct=(audio?.get("audioLevel") as? Number)?.toDouble()
            val d=(audio?.get("totalSamplesDuration") as? Number)?.toDouble() ?:0.0
            val e=(audio?.get("totalAudioEnergy") as? Number)?.toDouble() ?:0.0
            val transport=stats.firstOrNull{it.type=="transport" && it.members["selectedCandidatePairId"]!=null}
            val pair=report.statsMap[transport?.members?.get("selectedCandidatePairId") as? String ?: ""]
                ?:stats.firstOrNull{it.type=="candidate-pair" && it.members["nominated"]==true && it.members["state"]=="succeeded"}
            val usage=if(transport?.members?.get("bytesSent")!=null)transport else pair
            val tx=(usage?.members?.get("bytesSent") as? Number)?.toLong()
            val rx=(usage?.members?.get("bytesReceived") as? Number)?.toLong()
            val bytes=if(tx==null || rx==null)-1L else tx+rx
            val bps=(pair?.members?.get("availableOutgoingBitrate") as? Number)?.toDouble() ?:-1.0
            val rtt=(pair?.members?.get("currentRoundTripTime") as? Number)?.toDouble() ?:-1.0
            val measured=stats.firstOrNull{it.type=="remote-inbound-rtp" && it.members["kind"]=="audio"}
                ?.members?.get("fractionLost") as? Number
            val mic=stats.firstOrNull{it.type=="media-source" && it.members["kind"]=="audio"}
                ?.members?.get("audioLevel") as? Number
            val loss=measured?.toDouble()?:0.0
            later{
                val power=if(d>duration79 && e>=energy79)kotlin.math.sqrt((e-energy79)/(d-duration79)) else 0.0
                duration79=d;energy79=e
                available81=bps
                mic90=mic?.toDouble()
                loss90=measured?.toDouble()
                jitter91=(audio?.get("jitter") as? Number)?.toDouble()?.takeIf{it>=0.0}
                val emitted=(audio?.get("jitterBufferEmittedCount") as? Number)?.toDouble()?:0.0
                val total=(audio?.get("jitterBufferDelay") as? Number)?.toDouble()?:0.0
                bufferDelay92=if(emitted>emitted92 && total>=delay92)1000*(total-delay92)/(emitted-emitted92)else null
                delay92=total;emitted92=emitted
                voice90=CallPolicy91.grade(rtt,loss90,jitter91)
                cap90(minOf(voiceCap90,when{
                    bps in 0.0..90000.0||loss>=.08 -> 20000
                    bps in 0.0..200000.0||loss>=.03 -> 32000
                    else -> voiceCap90
                }))
                val local=pair?.members?.get("localCandidateId") as? String
                val url=local?.let{report.statsMap[it]?.members?.get("url") as? String}
                if(url!=null)Relay85.observed89(url,rtt,loss)
                result(maxOf(direct ?:0.0,power),rate79.sample(bps,rtt,loss),bytes,rtt,loss)
            }
        })
    }
    fun post(event:JSONObject):Boolean=runCatching{
        val bytes=event.toString().toByteArray()
        open && bytes.size<=63000 && channel!!.send(DataChannel.Buffer(ByteBuffer.wrap(bytes),false))
    }.getOrDefault(false)
    fun addVoice(track:AudioTrack){voiceSender90=pc.addTrack(track,listOf("du"))}
    fun listenOnly(){pc.addTransceiver(MediaStreamTrack.MediaType.MEDIA_TYPE_AUDIO,RtpTransceiver.RtpTransceiverInit(RtpTransceiver.RtpTransceiverDirection.RECV_ONLY))}
    fun offer(){
        origin77=true
        listen(requireNotNull(pc.createDataChannel("du74",DataChannel.Init())))
        pc.createOffer(callback{local(it)},MediaConstraints())
    }
    // Preserve the peer, DTLS identity, journal and data channel. Only the original caller offers.
    fun restart77(servers:List<PeerConnection.IceServer>):Boolean{
        val now=android.os.SystemClock.elapsedRealtime()
        if(!origin77 || closed || !everConnected || negotiating || (lastRestart>0 && now-lastRestart<4000))return false
        if(pc.signalingState()!=PeerConnection.SignalingState.STABLE)return false
        refresh77(servers)
        negotiating=true;lastRestart=now;remoteSet=false;announced=false
        pc.createOffer(callback{local(it,"restart_offer")},MediaConstraints().apply{
            mandatory.add(MediaConstraints.KeyValuePair("IceRestart","true"))
        })
        return true
    }
    fun refresh77(servers:List<PeerConnection.IceServer>){
        if(!closed)runCatching{pc.setConfiguration(PeerConnection.RTCConfiguration(servers).apply{
            audioJitterBufferFastAccelerate=true
        audioJitterBufferMaxPackets=if(voiceCap90<=24000)100 else 60
            enableDscp=true
            continualGatheringPolicy=PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
            if(servers.isNotEmpty()&&servers.all{it.urls.all{u->u.startsWith("turn:")||u.startsWith("turns:")}})
                iceTransportsType=PeerConnection.IceTransportsType.RELAY
            sdpSemantics=PeerConnection.SdpSemantics.UNIFIED_PLAN
        })}
    }
    fun accept(event:JSONObject){
        when(val kind=event.optString("kind")){
            "offer","answer","restart_offer","restart_answer"->{
                val restart=kind.startsWith("restart_")
                val offer=kind.endsWith("offer")
                if(restart){
                    if(!everConnected || offer==origin77 || (offer && negotiating) || (!offer && !negotiating))return
                    if(offer){announced=false;negotiating=true}
                    remoteSet=false
                }
                val sdp=SessionDescription(if(offer)SessionDescription.Type.OFFER else SessionDescription.Type.ANSWER,event.getString("sdp"))
                pc.setRemoteDescription(callback{
                    remoteSet=true;ice.forEach{pc.addIceCandidate(it)};ice.clear()
                    if(offer)pc.createAnswer(callback{local(it,if(restart)"restart_answer" else "answer")},MediaConstraints())
                    else negotiating=false
                },sdp)
            }
            "ice"->{
                val c=IceCandidate(event.optString("mid"),event.optInt("line"),event.optString("sdp"))
                if(remoteSet)pc.addIceCandidate(c) else if(ice.size<128)ice.add(c)
            }
        }
    }
    private fun local(sdp:SessionDescription,kind:String=sdp.type.canonicalForm()){
        pc.setLocalDescription(callback{
            if(kind=="restart_answer")negotiating=false
            signal(JSONObject().put("kind",kind).put("sdp",Media92.opus(sdp.description)))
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
            val stats=report.statsMap
            val pairId=stats.values.firstOrNull{it.type=="transport"}?.members?.get("selectedCandidatePairId") as? String
            val pair=pairId?.let{stats[it]} ?: stats.values.firstOrNull{it.type=="candidate-pair" &&
                it.members["nominated"]==true && it.members["state"]=="succeeded"}
            val types=listOf("localCandidateId","remoteCandidateId").mapNotNull{k->
                val key=pair?.members?.get(k) as? String
                key?.let{stats[it]?.members?.get("candidateType") as? String}
            }
            later{
                path77=when{"relay" in types->"TURN relay";types.size==2->"Direct media";else->""}
                result(incomingAudio && open)
            }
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
        if(render79!=null)picture79?.removeSink(render79)
        picture79=null;pc.close();pc.dispose()
    }
}
