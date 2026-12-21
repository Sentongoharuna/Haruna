package com.sentongoharuna.pulse

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import java.util.Locale

/** Cache observations from an already-open camera. Never start a sensor from a widget. */
internal object Pulse62{
    val palette=listOf("Automatic","Ice","Mint","Amber","Coral","Violet","Blue","Lime","Rose","Teal","White","Silver")
    val inks=intArrayOf(0,0xff77deff.toInt(),0xff68ffbb.toInt(),0xffffbc58.toInt(),0xffff817a.toInt(),
        0xffc6a3ff.toInt(),0xff91acff.toInt(),0xffc5f478.toInt(),0xffff9ccc.toInt(),0xff64e3de.toInt(),-1,0xffc5d6eb.toInt())
    private fun key(p:Cam19)="observed62.$p."
    fun saved(c:Context,p:Cam19,photo:Boolean,duration:Long){
        val pref=WorkflowSetup.prefs(c)
        val k=key(p)
        val count=k+if(photo)"photos" else "videos"
        val e=pref.edit().putInt(count,pref.getInt(count,0)+1)
        if(!photo)e.putLong(k+"duration",pref.getLong(k+"duration",0)+duration.coerceAtLeast(0))
        e.apply()
        Panel58.refresh(c)
    }
    private val recent=mutableMapOf<String,Long>()
    @Synchronized fun sample(c:Context,p:Cam19,category:String,report:String){
        if(!Field58.on(c,p,"cache62"))return
        val k=key(p)+category
        val now=System.currentTimeMillis()
        if(now-(recent[k]?:0) in 0..4999L)return
        recent[k]=now
        WorkflowSetup.prefs(c).edit().putString(k,report.take(260)).putLong(k+".time",now).apply()
        if(category=="stream" || category=="camera")Panel58.refresh(c)
    }
    private fun power(c:Context,d:Field58.Data):List<String>{
        val status=runCatching{c.registerReceiver(null,IntentFilter(Intent.ACTION_BATTERY_CHANGED))}.getOrNull()
        val health=when(status?.getIntExtra(BatteryManager.EXTRA_HEALTH,0)){
            BatteryManager.BATTERY_HEALTH_GOOD->"Good"
            BatteryManager.BATTERY_HEALTH_COLD->"Cold"
            BatteryManager.BATTERY_HEALTH_OVERHEAT->"Overheating"
            BatteryManager.BATTERY_HEALTH_DEAD->"Depleted"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE->"Overvoltage"
            else->null
        }
        val items=mutableListOf<String>()
        if(health!=null)items+="Battery health  ·  "+health
        val level=d.power?:return items
        val s=WorkflowSetup.prefs(c)
        val now=System.currentTimeMillis()
        val old=s.getInt("drain62",level)
        val diff=old-level
        val minutes=(now-s.getLong("drainAt62",0L))/60000L
        if(minutes !in 0..180 || diff<0 || d.hw.charging!=false){
            s.edit().putInt("drain62",level).putLong("drainAt62",now).apply()
        }else if(minutes>=5 && diff>=2){
            items.add(0,"−$diff% in $minutes min")
            items+="Est. "+(level*minutes/diff)+" min at this rate"
        }
        return items
    }
    fun latest(c:Context,cam:Cam19,category:String):List<String>{
        if(!Field58.on(c,cam,"cache62"))return emptyList()
        val s=WorkflowSetup.prefs(c)
        val id=key(cam)+category
        val stamp=s.getLong(id+".time",0)
        val text=s.getString(id,null)?:return emptyList()
        val time=android.text.format.DateFormat.getTimeFormat(c).format(java.util.Date(stamp))
        val prefix=if(System.currentTimeMillis()-stamp in 0..10000L)"Sample  " else "Last  "
        return text.split("|").filter{it.isNotBlank()}.map{prefix+time+"  ·  "+it}
    }
    fun files(c:Context):List<String>{
        val j=InterviewQueue49.state(c)
        val id=j.getString("latest",null)?:return emptyList()
        val progress=j.getInt(id+"percent",-1)
        return listOf("source","two","three").mapIndexed{i,v->
            val label=when{
                !j.getString(id+v,null).isNullOrBlank()->"Saved"
                i==2 && !j.getBoolean(id+"review",true)->"Off"
                progress<0->"Check"
                progress==100->"Missing"
                else->"Pending"
            }
            listOf("Clean","Analysis","Review")[i]+"   /   "+label
        }
    }
    fun items(c:Context,p:Cam19,n:Int,d:Field58.Data):List<String>{
        val s=WorkflowSetup.prefs(c)
        val k=key(p)
        fun on(id:String)=Field58.on(c,p,id)
        fun observed(category:String,cam:Cam19=p)=latest(c,cam,category)
        fun counters():List<String>{
            if(!on("count"))return emptyList()
            val sec=s.getLong(k+"duration",0)/1000
            return listOf(s.getInt(k+"photos",0).toString()+" photos   ·   "+s.getInt(k+"videos",0)+" videos",
                String.format(Locale.US,"Recorded   %02d:%02d:%02d",sec/3600,sec/60%60,sec%60))
        }
        fun interview()=observed("faces",Cam19.INTERVIEW).ifEmpty{listOf("No recent face sample")}+
            (if(on("exports"))files(c) else emptyList())
        return when(n){
            0->{
                val items=listOf(d.warning,observed("camera").firstOrNull(),counters().firstOrNull(),d.time.takeIf{on("time") && it!="—"}?.let{"Est. $it remaining"},
                    d.plan?.let{"Shot plan   $it%"},d.output.takeIf{on("exports") && d.export!=null})
                val start=Field58.index(c,p,"first62",6)
                (0..5).map{(start+it)%6}.mapNotNull{if(on("master62_$it"))items[it] else null}
            }
            1->listOfNotNull(d.shot?.storyShot?.let{"Next   /   "+it})
            2->listOfNotNull(d.queue?.takeIf{on("queue")}?.let{"$it in delivery queue"},d.output.takeIf{on("exports")})
            3->if(on("power"))power(c,d) else emptyList()
            4->listOfNotNull(d.budget?.reading?.takeIf{on("time")})
            5->counters()
            6->listOfNotNull(d.warning?: "No current device alert",d.output.takeIf{on("exports") && (d.export?:0)<0})+observed("warning")
            7->(if(p==Cam19.LIVE)observed("stream") else emptyList())+observed("camera")
            8->observed("analysis")
            9->interview()
            else->emptyList()
        }
    }
}
