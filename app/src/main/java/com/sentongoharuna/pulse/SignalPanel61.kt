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
    val names=Widget60.pages.map{it.uppercase(Locale.ROOT)}
    val sources=listOf("Run sheet","Director","Delivery queue","Device","Storage","Take log","Camera alerts","Capture session","Image readings","Interview files")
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
        val expanded=size==2 || size==4
        val medium=expanded || size==1
        val pageKey="w62_"+n+"_"
        fun pick(k:String,count:Int)=Field58.index(c,cam,pageKey+k,count)
        val ink=Pulse62.inks[pick("ink",12)]
        val accent=if(ink==0)Field58.colour(c,cam) else ink
        val density=pick("density",4)
        val observations=Pulse62.items(c,cam,n,d)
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
            4->free;5->observations.firstOrNull()?:count
            6,7,8,9->observations.firstOrNull()?:listOf("Device monitor","Open camera for readings","No image sample","Interview files")[n-6]
            else-> ready
        }?.takeIf{it.isNotBlank()} ?: Field58.steps[Widget60.stages[n]]
        val header=when{
            d.warning!=null->d.warning.orEmpty()
            running && n in listOf(0,6,7)->"Recording  /  "+Field58.names[requireNotNull(session).page.ordinal]
            n==2 && on("exports") && (d.export?:-1) in 0..99->d.output
            else->primary
        }
        val second=when(n){1->count;2->last;3->temp;4->budget;5->scene;6,7,8,9->observations.getOrNull(1)?:health;else->health}
        val options=when(n){
            1->listOf(plan,cover,next,ready)
            2->listOf(export,queue,shot?.deliveryPreset?.takeIf{on("queue")},count)
            3->listOf(temp,free,budget,mode)
            4->listOf(percent,budget,mode,ready)
            5->listOf(last,cover,plan,next)
            6,7,8,9->listOf(health,budget,mode)
            else->listOf(scene.takeIf{on("master62_4")},budget.takeIf{on("master62_3")},plan.takeIf{on("master62_4")},count.takeIf{on("master62_2")},mode.takeIf{on("master62_1")})
        }
        val stage=Field58.steps[Widget60.stages[n]]
        val detail=second?.takeIf{it.isNotBlank() && it!=header}?:("Source  /  "+sources[n])
        val lines=(listOf(primary)+observations+options+listOf(health,mode,stage)).filterNotNull().distinct()
            .filter{it.isNotBlank() && it!=header && (size==0 || it!=detail)}
        val reel=lines.take(if(on("rotate61") && on(pageKey+"rotate") && motion)7 else 1)
        put(R.id.fm58_title,if(expanded && !board && density!=1)"DU   /   "+name else names[n]+"  /  "+name,Field58.white)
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
        put(R.id.fm58_kicker,names[n]+"   /   "+(n+1).toString().padStart(2,'0')+"    ·    "+stage.uppercase(Locale.ROOT),accent)
        put(R.id.fm58_value,header,if(d.warning!=null)light.ink else Field58.white)
        put(R.id.fm58_detail,detail,0xffc3d5eb.toInt())
        put(R.id.fm58_extra,sources[n]+"    ·    Sampled "+d.stamp,grey)
        put(R.id.fm62_more,lines.drop(1).take(if(size==4)4 else if(density==3)2 else 1).joinToString("\n"),0xffd2e5f4.toInt())
        show(R.id.fm62_more,expanded && !board && density!=1 && lines.size>1)
        v.setTextViewTextSize(R.id.fm58_value,android.util.TypedValue.COMPLEX_UNIT_SP,listOf(16f,17f,15f,14f)[density])
        show(R.id.fm58_kicker,expanded && density!=1 && !board)
        show(R.id.fm61_rule,true)
        show(R.id.fm58_detail,medium && density!=1 && on("second60"))
        show(R.id.fm58_extra,medium && on("source61"))
        fun step(holder:Int,layout:Int,key:Int,label:String,tint:Int){
            val child=RemoteViews(c.packageName,layout)
            child.setTextViewText(key,label)
            child.setTextColor(key,tint)
            v.addView(holder,child)
        }
        v.removeAllViews(R.id.fm61_lamp)
        step(R.id.fm61_lamp,R.layout.fm61_bulb,R.id.fm61_bulb,if(on(pageKey+"dots") && size!=0)"⠿" else "●",light.ink)
        if(motion && on("pulse61") && on(pageKey+"pulse"))step(R.id.fm61_lamp,R.layout.fm61_bulb,R.id.fm61_bulb,"○",Field58.alpha(light.ink,131))
        val layouts=intArrayOf(R.layout.fm62_reel_0_4,R.layout.fm62_reel_0_2,R.layout.fm62_reel_0_6,R.layout.fm62_reel_0_10,R.layout.fm62_reel_0_15,R.layout.fm62_reel_0_30,R.layout.fm62_reel_1_4,R.layout.fm62_reel_1_2,R.layout.fm62_reel_1_6,R.layout.fm62_reel_1_10,R.layout.fm62_reel_1_15,R.layout.fm62_reel_1_30,R.layout.fm62_reel_2_4,R.layout.fm62_reel_2_2,R.layout.fm62_reel_2_6,R.layout.fm62_reel_2_10,R.layout.fm62_reel_2_15,R.layout.fm62_reel_2_30,R.layout.fm62_reel_3_4,R.layout.fm62_reel_3_2,R.layout.fm62_reel_3_6,R.layout.fm62_reel_3_10,R.layout.fm62_reel_3_15,R.layout.fm62_reel_3_30)
        val reelView=RemoteViews(c.packageName,layouts[pick("motion",4)*6+pick("period",6)])
        v.removeAllViews(R.id.fm62_lines)
        for((i,msg)in reel.withIndex()){
            val tint=when{
                !on("colour61") || ink!=0->accent
                d.warning!=null && i==0->gold
                else->when((i+n)%4){0->mint;1->cyan;2->violet;else->gold}
            }
            val line=RemoteViews(c.packageName,R.layout.fm61_line)
            line.setTextViewText(R.id.fm61_line,msg)
            line.setTextColor(R.id.fm61_line,tint)
            reelView.addView(R.id.fm61_reel,line)
        }
        v.addView(R.id.fm62_lines,reelView)
        v.setContentDescription(R.id.fm58_body,join(listOf(header,detail)+reel)+". Open "+stage)
        show(R.id.fm60_track,medium && on("track60"))
        if(medium && on("track60"))v.setImageViewBitmap(R.id.fm60_track,Widget60.track(n,accent))
        show(R.id.fm58_quick,size==4 && on("quick") && !board)
        show(R.id.fm58_base,!slim && !board)
        put(R.id.fm58_camera,if(size==0)"Cam" else "Camera",Field58.white)
        put(R.id.fm58_launch,if(running)"REC" else mode,accent)
        v.setContentDescription(R.id.fm58_camera,"Next camera. Current camera is $name")
        v.setContentDescription(R.id.fm58_next,"Show "+Widget60.pages[(n+1)%10])
        v.setContentDescription(R.id.fm61_back,"Previous page. Show "+Widget60.pages[(n+9)%10])
        return v
    }
}
