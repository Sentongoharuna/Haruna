package com.sentongoharuna.pulse

import android.app.Activity
import android.os.SystemClock

/** Auto progress is tied to an explicit user choice and its successful result. */
internal object Progress953 {
    enum class Event(val stage:Int,val step:Int,val caption:String){
        Lens(1,0,"Lens ready"),Rate(0,2,"Capture matches project"),Mic(0,3,"Microphone measured"),
        Take(1,3,"Test recording with audio inspected"),Export(4,2,"Graded copy saved")
    }
    data class Ticket(val event:Event,val project:Int,val revision:Int)
    fun eligible(t:Ticket,project:Int,revision:Int,tracking:Boolean,success:Boolean)=
        success && tracking && project==t.project && revision==t.revision
    fun capture(a:Activity,event:Event):Ticket?{
        val p=Guidance95.prefs(a)
        if(!p.getBoolean("session",false)||!p.getBoolean("track952",true))return null
        return Ticket(event,Session951.job(a),p.getInt("taskRevision953",0))
    }
    fun complete(a:Activity,t:Ticket?,success:Boolean=true){
        if(t==null||a.isFinishing||a.isDestroyed)return
        val p=Guidance95.prefs(a)
        if(!eligible(t,Session951.job(a),p.getInt("taskRevision953",0),
            p.getBoolean("session",false)&&p.getBoolean("track952",true),success))return
        val e=t.event
        if(!Session951.done(a,e.stage,e.step)){
            Session951.mark(a,e.stage,e.step,true)
            p.edit().putString("confirmed953/"+t.project,e.caption).apply()
        }
    }
    fun invalidate(a:Activity){
        val p=Guidance95.prefs(a)
        p.edit().putInt("taskRevision953",p.getInt("taskRevision953",0)+1)
            .remove("confirmed953/"+Session951.job(a)).apply()
    }
    private val trail=ArrayDeque<Pair<Long,String>>()
    fun record(id:String,now:Long=SystemClock.elapsedRealtime()){
        if(id !in setOf("lens","format","fps","project","angle","shutter","audio","input","grade","output","record","mic","export","review"))return
        if(trail.lastOrNull()?.second!=id)trail.addLast(now to id)
        while(trail.size>12)trail.removeFirst()
    }
    fun clear(){trail.clear()}
    fun hint(now:Long=SystemClock.elapsedRealtime()):String?{
        while(trail.isNotEmpty()&&now-trail.first().first>600000L)trail.removeFirst()
        val list=trail.map{it.second}
        if(list.takeLast(5).distinct().size==2 && list.size>=5 && list.last() in listOf("lens","format","fps","project","input","grade"))
            return "Comparing settings? Change one value at a time and check a short sample. Keep the original."
        return when{
            list.lastOrNull()=="review"&&"record" in list->"Check this take for motion, clipping and audio before you grade."
            list.lastOrNull()=="input"&&"record" in list->"Check the recorded colour profile before choosing a transform. Keep your original."
            list.lastOrNull()=="export"->"Play the exported copy on the receiving screen. Check sound and skin tones before sending."
            else->Steps952.sequence(list)
        }
    }
}
