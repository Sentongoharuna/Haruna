package com.sentongoharuna.pulse

import android.content.Context
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import java.util.Locale

/** A reading is a snapshot. The launcher flips its detail lines locally, without polling sensors. */
internal object SignalPanel61{
    const val mint=0xff54f6a4.toInt()
    const val red=0xffff736c.toInt()
    const val gold=0xffffb755.toInt()
    const val cyan=0xff70daff.toInt()
    const val violet=0xffc1aaff.toInt()
    const val grey=0xffa7bed5.toInt()
    val names=listOf("READINESS","SHOT PLAN","DELIVERY","POWER","STORAGE","REVIEW")
    val sources=listOf("Run sheet","Director","Delivery queue","Device","Storage","Take log")
    data class Light(val label:String,val ink:Int)
    fun light(d:Field58.Data,rolling:Boolean,export:Boolean):Light=when{
        d.warning!=null->Light("ALERT",if((d.hw.heat?:0)>=4 || (d.hw.free?:Long.MAX_VALUE)<512000000L || (d.power?:100)<=10)red else gold)
        rolling->Light("REC",red)
        export && (d.export?:-1) in 0..99->Light("EXPORT",violet)
        d.hw.heat==2->Light("WARM",gold)
        d.power==null && d.hw.free==null && d.hw.heat==null->Light("CHECK",grey)
        else->Light("SYSTEM OK",mint)
    }
    private fun join(items:List<String?>)=items.filterNotNull().filter{it.isNotBlank()}.joinToString("  ·  ")
    fun watch(c:Context,cam:Cam19,n:Int,size:Int,d:Field58.Data,board:Boolean=false):RemoteViews{
        val v=RemoteViews(c.packageName,R.layout.fm61_watch)
        fun show(k:Int,b:Boolean)=v.setViewVisibility(k,if(b)View.VISIBLE else View.GONE)
        fun put(k:Int,s:String,t:Int){v.setTextViewText(k,s);v.setTextColor(k,t)}
        fun on(k:String)=Field58.on(c,cam,k)
        val slim=size==3
        val expanded=size==2
        val medium=expanded || size==1
        val accent=Field58.colour(c,cam)
        val session=ModeFaces.session()
        val running=session!=null
        val motion=SignalLights.motion(c)
        val light=light(d,running,on("exports"))
        val name=Field58.names[cam.ordinal].uppercase(Locale.ROOT)
        val mode=Field58.mode(c,cam).title
        val shot=d.shot
        val power=d.power?.takeIf{on("power")}?.let{"PWR $it%"}
        val free=d.hw.free?.takeIf{on("space")}?.let{d.space+" free"}
        val thermal=d.hw.heat?.takeIf{on("thermal")}?.let{d.hw.thermal}
        val health=join(listOf(power,free,thermal))
        val budget=d.budget?.takeIf{on("time") && d.time!="—"}?.let{"Est. "+d.time+" left"}
        val charge=if(on("power"))when(d.hw.charging){true->"Charging";false->"On battery";else->null} else null
        val temp=if(on("power") && d.hw.temp!=null)"Battery "+d.temp else null
        val scene=shot?.let{"Scene "+it.scene+"  /  Take "+it.take}
        val ready=d.ready?.let{"$it% ready to shoot"}
        val plan=d.plan?.let{"Plan  $it%"}
        val cover=shot?.coverage?.takeIf{on("coverage") && it in 0..100}?.let{"Coverage  $it%"}
        val count=shot?.takeIf{on("count")}?.let{it.clipCount.toString()+" takes  ·  "+it.bestCount+" best"}
        val queue=d.queue?.takeIf{on("queue")}?.let{"Delivery queue  "+it}
        val export=d.output.takeIf{on("exports")}
        val last=if(on("latest"))if(d.last)"Last take available" else "No recent take" else null
        val next=shot?.storyShot?.takeIf{it.isNotBlank()}?.let{"Next  /  "+it}
        val percent=if(on("space") && n==4)Widget60.free(c)?.let{"Available  $it%"} else null
        val primary=when(n){
            1->scene;2->queue;3->join(listOf(d.hw.power.takeIf{on("power")},charge,thermal))
            4->free;5->count;else-> ready
        }?.takeIf{it.isNotBlank()} ?: Field58.steps[Widget60.stages[n]]
        val header=when{
            d.warning!=null->d.warning.orEmpty()
            running->"Recording  /  "+Field58.names[requireNotNull(session).page.ordinal]
            n==2 && on("exports") && (d.export?:-1) in 0..99->d.output
            else->primary
        }
        val second=when(n){1->count;2->last;3->temp;4->budget;5->scene;else->health}
        val options=when(n){
            1->listOf(plan,cover,next,ready)
            2->listOf(export,queue,shot?.deliveryPreset?.takeIf{on("queue")},count)
            3->listOf(temp,free,budget,mode)
            4->listOf(percent,budget,mode,ready)
            5->listOf(last,cover,plan,next)
            else->listOf(scene,budget,plan,count,mode)
        }
        val stage=Field58.steps[Widget60.stages[n]]
        val detail=second?.takeIf{it.isNotBlank() && it!=header}?:("Source  /  "+sources[n])
        val lines=(listOf(primary)+options+listOf(health,mode,stage)).filterNotNull().distinct()
            .filter{it.isNotBlank() && it!=header && (size==0 || it!=detail)}
        val reel=lines.take(if(on("rotate61") && motion)3 else 1)
        put(R.id.fm58_title,if(medium)"DU  /  $name" else if(slim)name+"   /   "+names[n] else name,Field58.white)
        put(R.id.fm61_state,light.label,light.ink)
        val timer=running && on("clock60")
        put(R.id.fm58_stamp,d.stamp,grey)
        show(R.id.fm58_stamp,!timer)
        show(R.id.fm60_clock,timer)
        v.setChronometer(R.id.fm60_clock,session?.since?:SystemClock.elapsedRealtime(),"%s",timer)
        v.setContentDescription(R.id.fm60_clock,"Recording elapsed time")
        v.setContentDescription(R.id.fm58_stamp,"Sampled at "+d.stamp)
        v.setContentDescription(R.id.fm58_refresh,"Refresh readings")
        v.setTextColor(R.id.fm58_refresh,accent)
        put(R.id.fm58_kicker,names[n]+"    /    0"+(n+1)+"   ·   "+stage.uppercase(Locale.ROOT),accent)
        put(R.id.fm58_value,header,if(d.warning!=null)light.ink else Field58.white)
        put(R.id.fm58_detail,detail,0xffc3d5eb.toInt())
        put(R.id.fm58_extra,"Source   /   "+sources[n],grey)
        show(R.id.fm58_kicker,medium)
        show(R.id.fm61_rule,medium)
        show(R.id.fm58_detail,(slim || medium) && on("second60"))
        show(R.id.fm58_extra,expanded && on("source61"))
        fun step(holder:Int,layout:Int,key:Int,label:String,tint:Int){
            val child=RemoteViews(c.packageName,layout)
            child.setTextViewText(key,label)
            child.setTextColor(key,tint)
            v.addView(holder,child)
        }
        v.removeAllViews(R.id.fm61_lamp)
        step(R.id.fm61_lamp,R.layout.fm61_bulb,R.id.fm61_bulb,"●",light.ink)
        if(motion && on("pulse61"))step(R.id.fm61_lamp,R.layout.fm61_bulb,R.id.fm61_bulb,"○",Field58.alpha(light.ink,131))
        v.removeAllViews(R.id.fm61_reel)
        for((i,msg)in reel.withIndex()){
            val tint=when{
                !on("colour61")->accent
                d.warning!=null && i==0->gold
                else->when((i+n)%4){0->mint;1->cyan;2->violet;else->gold}
            }
            step(R.id.fm61_reel,R.layout.fm61_line,R.id.fm61_line,msg,tint)
        }
        v.setContentDescription(R.id.fm58_body,join(listOf(header,detail)+reel)+". Open "+stage)
        show(R.id.fm60_track,medium && on("track60"))
        if(medium && on("track60"))v.setImageViewBitmap(R.id.fm60_track,Widget60.track(n,accent))
        show(R.id.fm58_quick,expanded && on("quick") && !board)
        show(R.id.fm58_base,!slim && !board)
        put(R.id.fm58_camera,if(size==0)"Cam" else "Camera",Field58.white)
        put(R.id.fm58_launch,if(running)"REC" else mode,accent)
        v.setContentDescription(R.id.fm58_camera,"Next camera. Current camera is $name")
        v.setContentDescription(R.id.fm58_next,"Show "+Widget60.pages[(n+1)%6])
        v.setContentDescription(R.id.fm61_back,"Previous page. Show "+Widget60.pages[(n+5)%6])
        return v
    }
}
