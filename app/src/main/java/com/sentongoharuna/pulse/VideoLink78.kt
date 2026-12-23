package com.sentongoharuna.pulse

import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import org.webrtc.*

/** Additional video transport. Its SDP and ICE travel inside the authorised call data channel.
 * Closing it cannot remove the original audio sender, text channel or transcript. */
internal interface VideoSender79{
    val input:CapturerObserver
    fun enable(on:Boolean)
    fun screenFormat(width:Int,height:Int){}
}
internal class VideoLink78(
    factory:PeerConnectionFactory,servers:List<PeerConnection.IceServer>,
    val caller:Boolean,private val output:VideoSink,
    private val send:(JSONObject)->Boolean,private val connected:()->Unit,
    private val problem:()->Unit,private val adjust:(Int)->Unit
):VideoSender79{
    private val main=Handler(Looper.getMainLooper())
    @Volatile private var done=false
    private val source=factory.createVideoSource(false)
    override val input:CapturerObserver get()=source.capturerObserver
    private val track=factory.createVideoTrack("du-v78-"+newDuId(),source)
    private var incoming:VideoTrack?=null
    private var announced=false
    private var received=false
    private var busy=false
    private var joined=false
    private val localIce=mutableListOf<JSONObject>()
    private val remoteIce=mutableListOf<IceCandidate>()
    private val rate=Rate90()
    private val sent90=Stream90(true)
    private val received90=Stream90(false)
    var measurement=""
        private set
    private var constrained88=false
    private var stable88=0
    private fun later(task:()->Unit){main.post{if(!done)task()}}
    private fun emit(m:JSONObject){if(!done && !send(m))later(problem)}
    private fun pipe(receiver:RtpReceiver?){
        val v=receiver?.track() as? VideoTrack ?:return
        later{
            if(incoming!==v){
                incoming?.removeSink(output);incoming=v;v.setEnabled(true);v.addSink(output)
            }
        }
    }
    private val observer=object:PeerConnection.Observer{
        override fun onSignalingChange(state:PeerConnection.SignalingState?){}
        override fun onIceConnectionChange(state:PeerConnection.IceConnectionState?)=later{
            when(state){
                PeerConnection.IceConnectionState.CONNECTED,PeerConnection.IceConnectionState.COMPLETED->{
                    if(!joined){joined=true;connected();poll()}
                }
                PeerConnection.IceConnectionState.FAILED->problem()
                else->Unit
            }
        }
        override fun onIceConnectionReceivingChange(receiving:Boolean){}
        override fun onIceGatheringChange(state:PeerConnection.IceGatheringState?){}
        override fun onIceCandidate(c:IceCandidate?)=later{
            if(c!=null){
                val m=JSONObject().put("op","ice").put("mid",c.sdpMid).put("line",c.sdpMLineIndex).put("sdp",c.sdp)
                if(announced)emit(m) else if(localIce.size<96)localIce.add(m)
            }
        }
        override fun onIceCandidatesRemoved(c:Array<out IceCandidate>?){}
        override fun onAddStream(stream:MediaStream?){}
        override fun onRemoveStream(stream:MediaStream?){}
        override fun onDataChannel(channel:DataChannel?){}
        override fun onRenegotiationNeeded(){}
        override fun onAddTrack(receiver:RtpReceiver?,streams:Array<out MediaStream>?){pipe(receiver)}
    }
    private val pc=requireNotNull(factory.createPeerConnection(PeerConnection.RTCConfiguration(servers).apply{
        continualGatheringPolicy=PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
        sdpSemantics=PeerConnection.SdpSemantics.UNIFIED_PLAN
    },observer))
    private val sender=pc.addTrack(track,listOf("du78"))
    init{track.setEnabled(false);Media92.prefer(factory,pc);quality(1)}
    override fun enable(on:Boolean){if(!done)track.setEnabled(on)}
    fun offer(){if(caller && !done)pc.createOffer(callback{local(it)},MediaConstraints())}
    private fun callback(next:(SessionDescription)->Unit)=object:SdpObserver{
        override fun onCreateSuccess(d:SessionDescription?)=later{if(d!=null)next(d)else problem()}
        override fun onSetSuccess()=later{next(SessionDescription(SessionDescription.Type.OFFER,""))}
        override fun onCreateFailure(error:String?)=later(problem)
        override fun onSetFailure(error:String?)=later(problem)
    }
    private fun local(s:SessionDescription){
        pc.setLocalDescription(callback{
            emit(JSONObject().put("op",s.type.canonicalForm()).put("sdp",s.description))
            announced=true;localIce.forEach(::emit);localIce.clear()
        },s)
    }
    fun event(m:JSONObject){
        if(done)return
        val op=m.optString("op")
        val s=m.optString("sdp")
        if(s.isBlank() || s.length>54000)return
        if(op=="ice"){
            val ice=IceCandidate(m.optString("mid"),m.optInt("line"),s)
            if(received)pc.addIceCandidate(ice) else if(remoteIce.size<96)remoteIce.add(ice)
        }else if(!received && !busy && op==(if(caller)"answer" else "offer")){
            if(!s.contains("m=video ") || s.contains("m=audio ") || s.contains("m=application ")){problem();return}
            busy=true
            pc.setRemoteDescription(callback{
                received=true;remoteIce.forEach{pc.addIceCandidate(it)};remoteIce.clear()
                if(!caller)pc.createAnswer(callback{local(it)},MediaConstraints())
            },SessionDescription(if(caller)SessionDescription.Type.ANSWER else SessionDescription.Type.OFFER,s))
        }
    }
    private var projecting86=false
    override fun screenFormat(width:Int,height:Int){
        projecting86=width!=640||height!=360
        if(!done)source.adaptOutputFormat(width,height,12)
    }
    private var detail89=false
    private var rated89=0
    fun quality(level:Int){
        rated89=level
        if(projecting86)return
        if(done)return
        val w=intArrayOf(320,640,960,1280,1920)[level]
        val fps=if(detail89)intArrayOf(12,18,20,24,30)[level] else intArrayOf(12,20,24,30,30)[level]
        source.adaptOutputFormat(w,w*9/16,fps)
        runCatching{
            val params=sender.parameters
            params.encodings.forEach{it.maxBitrateBps=intArrayOf(290000,950000,1550000,2800000,6000000)[level];it.maxFramerate=fps}
            sender.setParameters(params)
        }
    }
    private fun poll(){
        if(done)return
        pc.getStats(RTCStatsCollectorCallback{report->
            val stats=report.statsMap
            val pairId=stats.values.firstOrNull{it.type=="transport"}?.members?.get("selectedCandidatePairId") as? String
            val pair=pairId?.let{stats[it]} ?:stats.values.firstOrNull{it.type=="candidate-pair" && it.members["nominated"]==true}
            val inbound=stats.values.firstOrNull{it.type=="remote-inbound-rtp"}
            val rateBps=(pair?.members?.get("availableOutgoingBitrate") as? Number)?.toDouble() ?:-1.0
            val rtt=((pair?.members?.get("currentRoundTripTime") ?: inbound?.members?.get("roundTripTime")) as? Number)?.toDouble() ?:-1.0
            val loss=(inbound?.members?.get("fractionLost") as? Number)?.toDouble() ?:-1.0
            later{
                val time=android.os.SystemClock.elapsedRealtime()
                fun video(kind:String)=stats.values.firstOrNull{it.type==kind && it.members["kind"]=="video"}?.members
                val codec=stats[video("outbound-rtp")?.get("codecId") as? String?:""]?.members?.get("mimeType")?.toString()?.substringAfter("/")?:""
                val rxCodec=stats[video("inbound-rtp")?.get("codecId") as? String?:""]?.members?.get("mimeType")?.toString()?.substringAfter("/")?:""
                val accelerated=video("outbound-rtp")?.get("powerEfficientEncoder") as? Boolean
                val engine=if(accelerated==true)" · efficient" else ""
                measurement=codec+engine+" ↑ "+sent90.read(video("outbound-rtp"),time)+"\n"+rxCodec+" ↓ "+received90.read(video("inbound-rtp"),time)
                // Protect the independent voice stream first. Restore one tier at a time.
                Mail86.prioritiseVoice90(loss>=.06 || rtt>=.35 || rateBps in 0.0..400000.0)
                val level=rate.sample(rateBps,rtt,loss)
                if(rateBps in 0.0..300000.0||loss>=.10||rtt>=.50){
                    constrained88=true;stable88=0
                }else if(constrained88){
                    stable88=if(rateBps>=520000&&loss<.04&&rtt in 0.0..0.30)stable88+1 else 0
                    if(stable88>=3)constrained88=false
                }
                // Under moderate congestion preserve detail by giving each frame more of the budget.
                val detail=!constrained88&&loss in 0.0..0.05&&rateBps in 520000.0..1850000.0
                if(detail89!=detail){detail89=detail;quality(rated89)}
                adjust(if(constrained88)0 else level)
                main.postDelayed({if(!done)poll()},3000)
            }
        })
    }
    fun close(){
        if(done)return
        done=true;track.setEnabled(false)
        incoming?.removeSink(output);incoming=null
        pc.close();pc.dispose();track.dispose();source.dispose()
        main.removeCallbacksAndMessages(null)
    }
}
