package com.sentongoharuna.pulse

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import org.json.JSONObject
import org.webrtc.*

internal data class Seat79(val name:String,val session:String,val online:Boolean,val co:Boolean,
    val locked:Boolean,val mic:Boolean,val cam:Boolean,val approved:Boolean)

internal fun seats79(e:JSONObject):Map<String,Seat79>{
    val arr=e.getJSONArray("members")
    require(arr.length() in 1..(if(e.optBoolean("large93") && e.optBoolean("audio93"))12 else 8))
    return (0 until arr.length()).map{
        val p=arr.getJSONObject(it)
        Seat79(p.getString("name"),p.getString("session"),p.optBoolean("online"),p.optBoolean("co"),
            p.optBoolean("lock"),p.optBoolean("mic"),p.optBoolean("camera"),p.optBoolean("yes"))
    }.associateBy{it.name}
}

/** Only measured sound affects automatic focus. Avoid switching on one short noise. */
internal class Floor79{
    private var candidate=""
    private var since=0L
    private var last=0L
    var active=""
        private set
    fun next(levels:Map<String,Double>,now:Long):String{
        if(active !in levels)active=""
        val loud=levels.maxByOrNull{it.value}?.takeIf{it.value>=.022}?.key.orEmpty()
        if(loud.isEmpty()){
            candidate=""
            if(now-last>=3000)active=""
        }else{
            last=now
            if(loud!=candidate){candidate=loud;since=now}
            if(now-since>=480 && (active.isBlank() || (levels[loud] ?:0.0)>(levels[active] ?:0.0)*1.15))active=loud
        }
        return active
    }
}

internal fun budget79(count:Int,level:Int,saver:Boolean):Int=
    if(saver || count>=5)0 else minOf(level.coerceIn(0,2),if(count>=3)1 else 2)

/** One sender source, one authorised WebRTC peer per remote phone. The host never mixes media. */
internal class GroupMesh79(
    val id:String,val me:String,private val factory:PeerConnectionFactory,private val audio:AudioTrack?,
    private val servers:()->List<PeerConnection.IceServer>,private val upstream:(JSONObject)->Unit,
    private val image:(String,android.graphics.Bitmap)->Unit,private val message:(String,JSONObject)->Unit,
    private val updated:()->Unit
):VideoSender79 {
    private val main=Handler(Looper.getMainLooper())
    private val source=factory.createVideoSource(false)
    private val track=factory.createVideoTrack("du-meeting-"+newDuId(),source).apply{setEnabled(false)}
    override val input:CapturerObserver get()=source.capturerObserver
    @Volatile private var closed=false
    override fun enable(on:Boolean){if(!closed)track.setEnabled(on)}
    private class Path(val leg:DuRtcLeg,val output:Preview78,val src:String,val dst:String){
        var unhealthy=SystemClock.elapsedRealtime()
        var level=1
        var loudness=0.0
        var sampleTime=0L
        var lastBytes=0L
        var rtt=-1.0
        var loss=0.0
        var shown=false
        val guard=LinkGuard81()
        var wasOpen=false
    }
    private val edges=linkedMapOf<String,Path>()
    private val bytes80=mutableMapOf<String,Long>()
    fun quality80(h:String):String{
        val value=if(h==me)bytes80.values.sum() else bytes80[h] ?:0L
        val size=if(value==0L)"Measuring…" else if(value<1000000L)"~"+(value/1000L)+" kB"
            else "~%.2f MB".format(java.util.Locale.ROOT,value/1000000.0)
        if(h==me)return "All links  ·  "+size
        val c=edges[h] ?:return "Offline  ·  "+size
        val label=when{
            !c.leg.open->"Connecting"
            c.rtt<0 || SystemClock.elapsedRealtime()-c.sampleTime>4500L->"Checking"
            c.rtt>.4 || c.loss>.08->"Poor"
            c.rtt>.18 || c.loss>.025->"Fair"
            else->"Good"
        }
        val time=if(c.rtt>=0 && label!="Checking" && c.leg.open)"  "+(c.rtt*1000).toInt()+" ms" else ""
        return label+time+"  ·  "+size
    }
    var interrupted81:()->Unit={}
    var deteriorated81:()->Unit={}
    var recovered82:()->Unit={}
    private val recovery82=Recovery82()
    var voice81=false
        private set
    var hands81:List<String> = emptyList()
        private set
    var turn81=""
        private set
    private var voicePeers81=emptySet<String>()
    fun usage81()=if(bytes80.isEmpty())-1L else bytes80.values.sum()
    private fun track81(edge:Path){
        val open=edge.leg.open
        if(edge.wasOpen && !open)interrupted81()
        edge.wasOpen=open
    }
    private val localSilent=mutableSetOf<String>()
    var people:Map<String,Seat79> = emptyMap()
        private set
    var share=""
        private set
    var saver=false
    var visible=true
        set(value){field=value;edges.forEach{(h,c)->display(h,c)}}
    private val floor=Floor79()
    val focus get()=floor.active
    val online get()=edges.filterValues{it.leg.open}.keys.toSet()
    fun frames(name:String)=edges[name]?.output?.frames ?:0
    fun quiet(h:String)=h in localSilent
    fun silence(h:String){
        if(!localSilent.add(h))localSilent.remove(h)
        edges[h]?.leg?.audible=h !in localSilent && people[h]?.mic==true && visible
        updated()
    }
    private fun display(h:String,c:Path){
        val allow=!voice81 && (people[h]?.cam==true || share==h) && visible
        if(allow!=c.shown){c.shown=allow;c.output.display(allow)}
        c.leg.audible=visible && people[h]?.mic==true && h !in localSilent
    }
    private fun later(leg:DuRtcLeg,error:Boolean=false){
        main.post{
            if(closed || edges[leg.handle]?.leg!==leg)return@post
            val edge=edges[leg.handle] ?:return@post
            track81(edge)
            if(error)edge.unhealthy=SystemClock.elapsedRealtime()-13500L
            else if(leg.open)edge.unhealthy=0L
            updated()
        }
    }
    fun roster(e:JSONObject){
        if(closed || id!=e.optString("id"))return
        people=seats79(e);share=e.optString("share")
        val arr=e.getJSONArray("members")
        voicePeers81=(0 until arr.length()).map{arr.getJSONObject(it)}.filter{it.optBoolean("voiceOnly")}.map{it.getString("name")}.toSet()
        voice81=me in voicePeers81
        val hands=e.optJSONArray("hands")
        hands81=if(hands==null)emptyList() else (0 until hands.length()).map{hands.getString(it)}
        turn81=e.optString("turn")
        val src=people.getValue(me).session
        for((h,edge) in edges.toMap()){
            val p=people[h]
            if(p==null || !p.online || p.session!=edge.dst || src!=edge.src){
                if(edge.wasOpen && p!=null)interrupted81()
                edges.remove(h);edge.output.display(false);edge.leg.close()
            }
        }
        for((h,p) in people){
            if(h==me || !p.online)continue
            val edge=edges[h] ?:run{
                val sink=Preview78{frame->if(!closed && edges[h]?.shown==true)image(h,frame)}
                val leg=DuRtcLeg(id,h,factory,audio,{o->
                    if(!closed && edges[h]?.dst==p.session)upstream(o.put("type","group79").put("op","signal")
                        .put("id",id).put("src",src).put("dst",p.session).put("to",h))
                },{l,data->
                    if(!closed && edges[h]?.leg===l && data.optString("room")==id)message(h,data)
                },{later(it)},{later(it,true)},servers(),if(e.optBoolean("audio93"))null else track,
                    if(e.optBoolean("audio93"))null else sink,if(e.optBoolean("large93"))24000 else 48000)
                val next=Path(leg,sink,src,p.session)
                edges[h]=next
                if(audio==null)leg.listenOnly()
                if(me<h)leg.offer()
                next
            }
            display(h,edge)
            if(edge.leg.open)edge.leg.limit79(budget79(people.size,edge.level,saver),!voice81 && h !in voicePeers81)
        }
        updated()
    }
    fun signal(e:JSONObject){
        val edge=edges[e.optString("from")] ?:return
        if(!closed && e.optString("id")==id && edge.src==e.optString("dst") && edge.dst==e.optString("src"))
            edge.leg.accept(e)
    }
    fun post(h:String,e:JSONObject)=edges[h]?.leg?.post(e.put("room",id))==true
    fun broadcast(e:JSONObject){for(h in edges.keys)post(h,e)}
    private var lastFix=0L
    private val poll=object:Runnable{
        override fun run(){
            if(closed)return
            val now=SystemClock.elapsedRealtime()
            val levels=mutableMapOf<String,Double>()
            for((h,c) in edges){
                track81(c)
                if(!c.leg.open){
                    if(c.unhealthy==0L)c.unhealthy=now
                    if(now-c.unhealthy>=15000 && now-lastFix>=12000){
                        lastFix=now;c.unhealthy=now
                        upstream(JSONObject().put("type","group79").put("id",id).put("op","repair")
                            .put("to",h).put("dst",c.dst))
                    }
                    continue
                }
                c.unhealthy=0L
                if(people[h]?.mic==true && h !in localSilent && now-c.sampleTime<1500)levels[h]=c.loudness
                c.leg.sample79{level,budget,bytes,rtt,loss->
                    if(closed || edges[h]!==c)return@sample79
                    if(bytes>=0){
                        bytes80[h]=(bytes80[h] ?:0L)+if(bytes<c.lastBytes)bytes else bytes-c.lastBytes
                        c.lastBytes=bytes
                    }
                    c.rtt=rtt;c.loss=loss
                    c.sampleTime=SystemClock.elapsedRealtime();c.loudness=level;c.level=budget
                    val videoAllowed=!voice81 && h !in voicePeers81
                    c.leg.limit79(budget79(people.size,budget,saver),videoAllowed)
                    val video=videoAllowed && (people[h]?.cam==true || people[me]?.cam==true || share==h || share==me)
                    if(c.guard.sample(if(video)rtt else -1.0,if(video)loss else 0.0,if(video)c.leg.available81 else -1.0))deteriorated81()
                }
            }
            val stable=voice81 && visible && edges.isNotEmpty() && edges.size==people.size-1 &&
                edges.values.all{it.leg.open && now-it.sampleTime in 0L..2200L &&
                    it.rtt>=0.0 && it.rtt<.25 && it.loss<.04 &&
                    (it.leg.available81<0.0 || it.leg.available81>=230000.0)}
            if(recovery82.next(stable))recovered82()
            val old=focus
            if(floor.next(levels,now)!=old)updated()
            main.postDelayed(this,620)
        }
    }
    init{source.adaptOutputFormat(640,360,18);main.post(poll)}
    override fun screenFormat(width:Int,height:Int){
        if(!closed)source.adaptOutputFormat(width,height,if(width==640 && height==360)18 else 12)
    }
    fun suspend79(){
        edges.values.forEach{it.output.display(false);it.leg.close()}
        edges.clear();updated()
    }
    fun close(){
        if(closed)return
        closed=true;main.removeCallbacksAndMessages(null)
        track.setEnabled(false)
        edges.values.forEach{it.output.display(false);it.leg.close()}
        edges.clear();track.dispose();source.dispose()
    }
}
