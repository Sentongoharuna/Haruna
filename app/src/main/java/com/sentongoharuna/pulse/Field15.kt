package com.sentongoharuna.pulse

import android.content.Intent
import android.os.*
import kotlin.math.*

/** Activity-owned, observation only. Camera start/stop never consult this class. */
internal class Field15(private val v:Vision101) {
    private val a=v.a
    private val p=a.duSharedPreferences("main.field15",0)
    private val performance get()=a.performance973
    private val clock get()=SystemClock.elapsedRealtime()
    private val ledger get()=Main13.prefs(a)
    val budget=Budget15()
    var guide=false
    var details get()=p.getBoolean("details",true)
        set(value){p.edit().putBoolean("details",value).apply()}
    var hints get()=p.getBoolean("hints",false)
        set(value){p.edit().putBoolean("hints",value).apply();island=null}
    var adaptive get()=p.getBoolean("adaptive",true)
        set(value){p.edit().putBoolean("adaptive",value).apply()}
    val reduced get()=adaptive&&budget.reduced(clock)
    var island:String?=null;private set
    private var until=0L
    private var next=0L
    private var fresh=0L
    private var preview=0L
    private var retries=0
    private var start=0L
    private var lag=0L
    private var lastBytes=0L
    private var lastMs=0L
    private var observedRate=0
    private var rate=0
    @Volatile private var free=-1L
    private var checkSpace=0L
    private var audible=false
    private var level=-1.0
    private var measured=0
    private var peaks=0
    private var statusTime=0L
    private var worst=0L
    val wantsLight get()=guide||hints
    val wantsFace get()=guide&&!a.studioRecording()&&!reduced
    fun clear(){fresh=0L;island=null;budget.reset()}
    fun live(){if(preview==0L)preview=(clock-a.launch15).coerceAtLeast(1);space()}
    fun retried(){retries++}
    fun sample(time:Long){
        val now=clock
        budget.observe((now-time).coerceAtLeast(0L),now)
        fresh=time
        if(hints&&!guide&&!a.studioRecording()&&now>=next&&now-time<1400){
            val tip=tip(Guide15.Topic.Auto)
            island="✦ "+tip.title
            until=now+3800;next=now+24000
        }
    }
    fun hint()=island?.takeIf{hints&&clock<until&&clock-fresh<2100&&v.active}
    fun tip(topic:Guide15.Topic):Guide15.Tip{
        val s=v.scene?.takeIf{v.active&&fresh>0&&clock-fresh<2100}
        return Guide15.advice(topic,s,v.desk.fresh(),v.desk.recentFace14()?:v.target)
    }
    fun history()=p.getString("lesson",null)
    fun remember(tip:Guide15.Tip){
        if(tip.style>=0)p.edit().putString("lesson",tip.title+"\n"+tip.how).apply()
    }
    fun forget(){p.edit().remove("lesson").apply()}
    private fun space(){
        if(clock<checkSpace)return
        checkSpace=clock+12000
        Vault98.io.execute{
            free=runCatching{StatFs(Environment.getExternalStorageDirectory().path).availableBytes}.getOrDefault(-1)
        }
    }
    fun configured(bps:Int){rate=bps;space()}
    fun requested(){start=clock}
    fun started(sound:Boolean,armed:Boolean){
        lag=if(start!=0L)clock-start else 0
        audible=sound;level=-1.0;measured=0;peaks=0;lastBytes=0;lastMs=0
        statusTime=clock;worst=0;observedRate=0
        if(!armed)mark()
    }
    fun mark(){
        // Keep the previous unfinished-take warning through a subsequent successful recording.
        p.edit().putBoolean("unresolved",p.getBoolean("open",false)||p.getBoolean("unresolved",false)).putBoolean("open",true).apply()
        Review13.invalidate(a,"Recording in progress. Waiting for a saved file.")
    }
    fun unresolved()=p.getBoolean("unresolved",false)||p.getBoolean("open",false)&&!a.studioRecording()
    fun acknowledge(){
        if(!a.studioRecording())p.edit().remove("unresolved").remove("open").apply()
    }
    fun checked()=ledger.getString("check",null)?:"Record a Main clip to inspect it."

    fun progress(ns:Long,bytes:Long,amp:Double){
        val now=clock
        if(statusTime>0)worst=max(worst,now-statusTime)
        statusTime=now
        if(audible&&amp.isFinite()&&amp in 0.0..1.0){measured++;level=max(level,amp);if(amp>=.99)peaks++}
        val ms=ns/1000000
        if(ms-lastMs>=1800&&bytes>lastBytes){
            val bps=((bytes-lastBytes)*8000.0/(ms-lastMs)).toInt()
            observedRate=if(observedRate==0)bps else ((observedRate*2L+bps)/3).toInt()
            lastBytes=bytes;lastMs=ms;space()
        }
    }
    fun time():String?{
        val copies=if(Main13.profile(a)==4||Vault98.prefs(a).getInt("segment",0)>0)2 else 1
        return Engine13.minutes(free,if(a.studioRecording()&&observedRate>0)observedRate else rate,copies)?.let{"≈$it min"}
    }
    fun audio()=when{
        !audible->"Sound off or muted. Enable Sound for speech."
        measured==0->"No audio readings. Check input and permission."
        peaks>0->"$peaks near-full-scale readings. Reduce input gain or move back."
        level<.018->"Very low signal. Check the route and move closer for speech."
        else->"Peak sample "+(20*log10(level)).roundToInt()+" dBFS · listen for distortion"
    }
    fun finish(code:Int,discard:Boolean,ms:Long,bytes:Long){
        if(discard)return
        if(code!=0||ms<=0||bytes<=0){
            Review13.invalidate(a,"No confirmed output for this take. Check Recovery.")
            v.lastClip=null
        }
        val label=if(code==0&&ms>0&&bytes>0)"Finalised" else if(code==0)"Check empty output" else Performance973.recording(code)
        val line="$label · "+ms/1000.0+" s · "+bytes/100000/10.0+" MB\nStart callback "+lag+" ms · longest status gap "+worst+" ms\n"+audio()
        p.edit().remove("open").putString("last",line).putBoolean("failed",code!=0||ms==0L||bytes==0L).apply()
    }
    fun recovery()=when{
        unresolved()->"Unconfirmed previous take. Inspect Recovery before deleting any part."
        p.getBoolean("failed",false)->"Inspect the last recording in Recovery."
        else->"Original recordings stay in their original destination."
    }
    fun last()=p.getString("last",null)?:"No completed take measured yet."
    fun stats():String{
        space()
        val c=performance.cadence
        val open=if(preview>0)"$preview ms" else "waiting"
        val sample=if(budget.count==0)"waiting" else "≈"+budget.delay+" ms"
        val cost=if(performance.busy()||reduced)"Reduced" else "Standard"
        return "First stream $open · $retries stall retries\nSensor "+c.samples+" · "+c.gaps+" long intervals\nAnalysis $sample · $cost\n"+
            if(free>=0)"Phone "+free/100000000/10.0+" GB free  "+(time()?:"") else "Phone space pending"
    }
    fun report()="DU Camera 102.1 · Main\n"+stats()+"\n"+Performance973.permissions(a)+"\n"+recovery()+"\n"+last()+
        "\nLast file check\n"+checked()
    fun recover(){
        if(!a.studioRecording())a.startActivity(Intent(a,DevelopUgandaV276RecoveryCenterActivity::class.java))
    }
}
