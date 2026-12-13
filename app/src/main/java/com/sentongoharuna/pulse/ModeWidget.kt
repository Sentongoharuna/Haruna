package com.sentongoharuna.pulse

import android.app.Activity
import android.app.PendingIntent
import android.appwidget.*
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.*
import android.util.TypedValue
import android.view.View
import android.widget.*
import java.text.DateFormat
import java.util.Date
import java.util.Locale

class ModeWidget:AppWidgetProvider(){
    private fun dispatch(c:Context,ids:IntArray,step:Int=0){
        val done=goAsync()
        FieldWidgets.worker.execute {
            try{
                val m=AppWidgetManager.getInstance(c)
                for(id in ids)if(m.getAppWidgetInfo(id)?.provider==ComponentName(c,ModeWidget::class.java)){
                    runCatching{m.updateAppWidget(id,ModeFaces.views(c,id,false,0,step))}
                        .onFailure {android.util.Log.w("DU_Mode","Update unavailable",it)}
                }
            }finally{done?.finish()}
        }
    }
    override fun onReceive(c:Context,intent:Intent){
        if(intent.action?.startsWith(c.packageName+".modeRead.")==true){
            dispatch(c,intArrayOf(intent.getIntExtra("id",-1)),intent.getIntExtra("step",0).coerceIn(-1,1))
        }else super.onReceive(c,intent)
    }
    override fun onUpdate(c:Context,m:AppWidgetManager,ids:IntArray)=dispatch(c,ids)
    override fun onAppWidgetOptionsChanged(c:Context,m:AppWidgetManager,id:Int,b:Bundle)=dispatch(c,intArrayOf(id))
    override fun onDeleted(c:Context,ids:IntArray) {
        val e=WorkflowSetup.prefs(c).edit()
        for(id in ids)e.remove("m4.offset.$id")
        e.apply()
    }
}

/** Android animates the light, metric cards and clock locally. Values are measured on refresh,
 * never extrapolated. No wakeups just to change a slide or blink the signal lamp. */
internal object ModeFaces {
    private val sizes=listOf("Auto","Compact","Wide","Expanded")
    private val colors=listOf(0xff89f3c7.toInt(),0xff9ad7ff.toInt(),0xffffc279.toInt())
    private val tones=listOf("Mint","Ice","Copper")
    private val flags=PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    private val main=Handler(Looper.getMainLooper())
    private const val PAGE="mode_widget_page"
    private const val ACTION="mode_widget_action"
    private val options=linkedMapOf("rotate" to "Rotate readings","blink" to "Pulse signal light","clock" to "Clock",
        "space" to "Free storage","power" to "Battery and heat","take" to "Last take","keys" to "Mode shortcuts","arrows" to "Reading arrows")
    private fun key(here:Boolean)=if(here)"mode4.workspace." else "mode4.home."
    private data class Reading(val number:String,val caption:String,val accent:Int)
    private data class Taking(val page:DevelopUgandaCameraPage,val since:Long)
    @Volatile private var active:Taking?=null
    fun recording(c:Context,page:DevelopUgandaCameraPage,start:Boolean){
        if(start)active=Taking(page,SystemClock.elapsedRealtime()) else if(active?.page==page)active=null
        refresh(c)
    }
    fun refresh(c:Context) {
        val app=c.applicationContext
        FieldWidgets.worker.execute {
            runCatching {
                val m=AppWidgetManager.getInstance(app)
                for(id in m.getAppWidgetIds(ComponentName(app,ModeWidget::class.java)))m.updateAppWidget(id,views(app,id,false))
            }
        }
    }
    fun fit(w:Int,h:Int,pick:Int):Int{
        val max=if(w<185 || h<120)1 else if(h<245 || w<225)2 else 3
        return if(pick==0)max else minOf(max,pick.coerceIn(1,3))
    }
    fun views(c:Context,id:Int,here:Boolean,preview:Int=0,step:Int=0):RemoteViews{
        val s=WorkflowSetup.prefs(c)
        val k=key(here)
        fun index(name:String,n:Int,initial:Int=0)=s.getInt(k+name,initial).coerceIn(0,n-1)
        fun on(name:String)=s.getBoolean(k+name,true)
        val opts=if(preview>0 || id<1)null else AppWidgetManager.getInstance(c).getAppWidgetOptions(id)
        val w=opts?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,256) ?: 265
        val h=opts?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,160) ?: 280
        val size=if(preview>0)preview else fit(w,h,index("size",4))
        val large=size==3
        val small=size==1
        val tint=colors[index("tone",3)]
        val camera=DevelopUgandaCameraPage.entries[index("camera",5)]
        val p=DevelopUgandaModeProfiles.forPage(camera)
        val labels=listOf("Main","Live","TikTok","Status","Interview")
        val name=labels[camera.ordinal]
        val file=VideoReport.recent(c,camera)?.replace("\n","   /   ")
        val action=ShootMode.entries[index("one",ShootMode.entries.size)]
        val other=ShootMode.entries[index("two",ShootMode.entries.size,ShootMode.VIDEO.ordinal)]
        val remote=RemoteViews(c.packageName,R.layout.du_mode_widget)
        fun visible(v:Int,value:Boolean)=remote.setViewVisibility(v,if(value)View.VISIBLE else View.GONE)
        fun text(v:Int,value:String){remote.setTextViewText(v,value)}
        fun route(v:Int,which:String,mode:ShootMode?=null){
            val launch=if(mode!=null)ModeManager.intent(c,camera,mode)
            else Intent(c,DevelopUgandaGeneralHubActivity::class.java).putExtra(PAGE,camera.name).putExtra(ACTION,which)
            launch.action=c.packageName+".modeGo.$id.$v.$which."+camera.name+"."+mode?.name
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            remote.setOnClickPendingIntent(v,PendingIntent.getActivity(c,id,launch,flags))
        }
        fun command(v:Int,by:Int,label:String){
            remote.setContentDescription(v,label)
            val it=Intent(c,ModeWidget::class.java).setAction(c.packageName+".modeRead.$id.$by").putExtra("step",by).putExtra("id",id)
            remote.setOnClickPendingIntent(v,PendingIntent.getBroadcast(c,id,it,flags))
        }
        val live=active
        val since=live?.since ?:0L
        val recording=live!=null
        val free=runCatching{(c.getExternalFilesDir(null) ?: c.filesDir).usableSpace}.getOrNull()
        val gb=free?.let {String.format(Locale.US,"%.1f",it/1e9)}
        val battery=runCatching{c.getSystemService(BatteryManager::class.java).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)}.getOrNull()?.takeIf{it in 0..100}
        val thermal=if(Build.VERSION.SDK_INT>=29)runCatching{c.getSystemService(PowerManager::class.java).currentThermalStatus}.getOrNull() else null
        val quality=MoviePlan.read(c.applicationContext,camera)
        val plan=if(quality.on)MoviePlan.rates[quality.rate]+"  ·  "+MoviePlan.speeds[quality.fps]+" fps" else "Camera profile"
        val stamp=DateFormat.getTimeInstance(DateFormat.SHORT).format(Date())
        val critical=0xffff8d82.toInt()
        val lines=ArrayList<Reading>()
        if(recording)lines+=Reading("REC",labels[requireNotNull(live).page.ordinal],critical)
        if(on("space") && gb!=null)lines+=Reading(gb,"GB FREE",if(free!=null && free<512_000_000L)critical else tint)
        if(on("power") && battery!=null)lines+=Reading("$battery%","BATTERY",if(battery<15)critical else 0xff99cdff.toInt())
        if(on("power") && thermal!=null)lines+=Reading(listOf("Cool","Warm","Warm","Hot")[thermal.coerceIn(0,3)],"THERMAL",if(thermal>1)critical else tint)
        if(on("take") && file!=null){
            val fps=Regex("([0-9.]+) fps").find(file)?.groupValues?.get(1)
            if(fps!=null)lines+=Reading(fps,"LAST FPS",0xffffc279.toInt())
        }
        lines+=Reading(name,"OPEN MODES",tint)
        if(lines.size==1)lines+=Reading("DU","CAMERA",tint)
        val reader=c.getSystemService(android.view.accessibility.AccessibilityManager::class.java)?.isTouchExplorationEnabled==true
        val motion= !reader && (Build.VERSION.SDK_INT<26 || android.animation.ValueAnimator.areAnimatorsEnabled())
        val offset="m4.offset.$id"
        val old=s.getInt(offset,0)
        val n=Math.floorMod(old+step,lines.size)
        if(step!=0 && id>0)s.edit().putInt(offset,n).apply()
        text(R.id.mw_title,if(small)if(recording)"REC" else "DU CAM" else if(recording)"DU  /  REC" else "DU  /  "+name.uppercase(Locale.US))
        remote.setTextColor(R.id.mw_title,if(recording)critical else tint)
        visible(R.id.mw_time,!small && on("clock") && !recording)
        visible(R.id.mw_chrono,recording)
        remote.setChronometer(R.id.mw_chrono,since,null,recording)
        visible(R.id.mw_light,on("blink") && motion)
        visible(R.id.mw_update,!small)
        remote.removeAllViews(R.id.mw_flip)
        for(i in 0 until (if(on("rotate") && motion)lines.size else 1)){
            val item=lines[(n+i)%lines.size]
            val tile=RemoteViews(c.packageName,R.layout.du_mode_reading)
            tile.setTextViewText(R.id.mw_number,item.number)
            tile.setTextViewText(R.id.mw_caption,item.caption)
            tile.setTextColor(R.id.mw_number,item.accent)
            tile.setTextViewTextSize(R.id.mw_number,TypedValue.COMPLEX_UNIT_SP,when{small && item.number.length>5->15f;small->21f;large->26f;else->18f})
            remote.addView(R.id.mw_flip,tile)
        }
        visible(R.id.mw_fact,!small && (large || h>=140 || preview>0))
        text(R.id.mw_fact,listOfNotNull(if(on("space") && gb!=null)"$gb GB" else null,if(on("power") && battery!=null)"$battery%" else null,plan).joinToString("  ·  "))
        visible(R.id.mw_clip,large && on("take"))
        text(R.id.mw_clip,if(file==null)"Open $name video  ·  First take" else "Last take  /  $file")
        visible(R.id.mw_keys,large && on("keys"))
        visible(R.id.mw_footer,large && on("arrows"))
        text(R.id.mw_stamp,"Updated  ·  "+stamp)
        text(R.id.mw_first,action.title);text(R.id.mw_second,other.title)
        route(R.id.mw_first,"first",action);route(R.id.mw_second,"second",other)
        route(R.id.mw_modes,"modes");route(R.id.mw_title,"settings")
        route(R.id.mw_flip,"modes")
        route(R.id.mw_clip,"review",if(file==null)ShootMode.VIDEO else null)
        command(R.id.mw_update,0,"Refresh readings")
        command(R.id.mw_back,-1,"Previous reading")
        command(R.id.mw_ahead,1,"Next reading")
        if(small)command(R.id.mw_title,0,"Refresh readings")
        return remote
    }
    fun handle(a:Activity){
        val action=a.intent.getStringExtra(ACTION) ?:return
        a.intent.removeExtra(ACTION)
        val page=DevelopUgandaCameraPage.entries.firstOrNull {it.name==a.intent.getStringExtra(PAGE)} ?:return
        a.window.decorView.post{
            if(!a.isFinishing && !a.isDestroyed)when(action){
                "review"->VideoReport.show(a,page)
                "settings"->setup(a,false){}
                else->ModeManager.table(a,page)
            }
        }
    }
    fun place(a:Activity,box:FrameLayout,here:Boolean,overrideSize:Int=0,showOnly:Boolean=false){
        val settings=WorkflowSetup.prefs(a)
        val choice=settings.getInt(key(here)+"size",0)
        val layout=if(overrideSize!=0)overrideSize else if(choice==0)3 else choice.coerceIn(1,3)
        val width=listOf(0,120,310,330)[layout]
        val height=listOf(0,124,149,286)[layout]
        val d=a.resources.displayMetrics.density
        val ticket=Any()
        box.tag=box.tag ?: "m4_face_host"
        box.setTag(R.id.mw_root,ticket)
        FieldWidgets.worker.execute{
            val app=a.applicationContext
            val face=views(app,if(here)-4 else -5,here,layout)
            main.post {
                if(a.isFinishing || a.isDestroyed || box.getTag(R.id.mw_root)!==ticket)return@post
                val v=face.apply(a,box)
                v.tag="m4_face_"+layout
                box.removeAllViews()
                box.addView(v,FrameLayout.LayoutParams(minOf((width*d).toInt(),(a.resources.displayMetrics.widthPixels-44*d).toInt()),(height*d).toInt(),android.view.Gravity.CENTER))
                val flip=v.findViewById<ViewFlipper>(R.id.mw_flip)
                fun bind(id:Int,fn:()->Unit)=v.findViewById<View>(id).setOnClickListener{WorkflowTouch.action(it);fn()}
                bind(R.id.mw_ahead){flip.showNext()}
                bind(R.id.mw_back){flip.showPrevious()}
                bind(R.id.mw_update){place(a,box,here,overrideSize,showOnly)}
                if(showOnly)for(id in listOf(R.id.mw_first,R.id.mw_second,R.id.mw_modes,R.id.mw_clip,R.id.mw_title,R.id.mw_flip)){
                    bind(id){flip.showNext()}
                }
            }
        }
    }
    fun setup(a:Activity,initial:Boolean,changed:()->Unit){
        val s=WorkflowSetup.prefs(a)
        val col=WorkflowSetup.column(a)
        val head=StudioTileGrid(a,112,2);col.addView(head)
        val preview=FrameLayout(a);col.addView(preview)
        val body=WorkflowSetup.column(a);col.addView(body)
        var here=initial
        fun render(){
            head.removeAllViews();body.removeAllViews()
            val k=key(here)
            for(at in listOf(false,true))head.addView(WorkflowSetup.button(a,(if(at==here)"✓  " else "")+if(at)"In app" else "Android","m4_face_tab_"+at){here=at;render()})
            place(a,preview,here,0,true)
            fun save(){if(!here)refresh(a);changed();render()}
            val grid=StudioTileGrid(a,117,2)
            body.addView(grid)
            fun cycle(id:String,title:String,list:List<String>,default:Int=0){
                val n=s.getInt(k+id,default).coerceIn(0,list.lastIndex)
                grid.addView(WorkflowSetup.button(a,title+"  ·  "+list[n],"m4_face_"+id){
                    s.edit().putInt(k+id,(n+1)%list.size).apply();save()
                })
            }
            cycle("size","Face",sizes)
            cycle("tone","Light",tones)
            cycle("camera","Camera",listOf("Main","Live","TikTok","Status","Interview"))
            cycle("one","Left",ShootMode.entries.map {it.title})
            cycle("two","Right",ShootMode.entries.map {it.title},ShootMode.VIDEO.ordinal)
            grid.addView(WorkflowSetup.button(a,"Reset face","m4_face_reset"){
                val e=s.edit()
                for(id in s.all.keys.filter {it.startsWith(k)})e.remove(id)
                e.apply();save()
            })
            body.addView(WorkflowSetup.title(a,"Live clock and local rotation. The readings refresh when the camera changes state or you tap ↻. Small faces open Modes from the number."))
            for((key,title) in options)WorkflowSetup.toggle(a,body,title,"m4_face_"+key,{s.getBoolean(k+key,true)}){
                s.edit().putBoolean(k+key,it).apply();place(a,preview,here,0,true);if(!here)refresh(a);changed()
            }
        }
        render()
        WorkflowSetup.sheet(a,"Mode monitor",col)
    }
}
