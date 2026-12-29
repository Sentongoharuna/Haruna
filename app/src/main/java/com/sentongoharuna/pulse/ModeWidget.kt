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
                    runCatching{
                    if(step!=0 && ModeFaces.moves(c,false)){
                        val delta=RemoteViews(c.packageName,WidgetDeck.current(c,false).layout)
                        if(step>0)delta.showNext(R.id.mw_flip) else delta.showPrevious(R.id.mw_flip)
                        m.partiallyUpdateAppWidget(id,delta)
                    }else m.post112(id){ModeFaces.views(c,id,false,0,step)}
                }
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
    override fun onDeleted(c:Context,ids:IntArray) {Studio112.forget(c,ids);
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
    private val options=linkedMapOf("meter" to "Show instrument", "job" to "Style shortcut", "rotate" to "Rotate readings","lamps" to "Signal lights","blink" to "Pulse signal lights","right" to "Lights on the right",
        "charge15" to "Charging status","temp15" to "Battery temperature","budget15" to "Estimated minutes at 72 Mbps",
        "access15" to "Camera and mic permissions","flags15" to "Signal summary","clock" to "Clock",
        "space" to "Free storage","power" to "Battery and heat","take" to "Last take","keys" to "Mode shortcuts","arrows" to "Reading arrows")
    fun key(here:Boolean)=if(here)"mode4.workspace." else "mode4.home."
    private data class Reading(val number:String,val caption:String,val accent:Int,val fraction:Float?=null)
    data class Taking(val page:DevelopUgandaCameraPage,val since:Long)
    @Volatile private var active:Taking?=null
    fun session():Taking?=active
    fun recording(c:Context,page:DevelopUgandaCameraPage,start:Boolean){
        if(start)active=Taking(page,SystemClock.elapsedRealtime()) else if(active?.page==page)active=null
        WidgetDeck.refreshHome(c)
    }
    fun refresh(c:Context) {
        val app=c.applicationContext
        FieldWidgets.worker.execute {
            runCatching {
                val m=AppWidgetManager.getInstance(app)
                for(id in m.getAppWidgetIds(ComponentName(app,ModeWidget::class.java)))m.post112(id){views(app,id,false)}
            }
        }
    }
    fun moves(c:Context,here:Boolean):Boolean{
        val reader=c.getSystemService(android.view.accessibility.AccessibilityManager::class.java)?.isTouchExplorationEnabled==true
        return !reader && (Build.VERSION.SDK_INT<26 || android.animation.ValueAnimator.areAnimatorsEnabled()) &&
            WorkflowSetup.prefs(c).getBoolean(key(here)+"rotate",true)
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
        val deck=WidgetDeck.current(c,here)
        val tint=if(s.contains(k+"tone"))colors[index("tone",3)] else deck.accent
        val camera=DevelopUgandaCameraPage.entries[index("camera",5)]
        val p=DevelopUgandaModeProfiles.forPage(camera)
        val labels=listOf("Main","Live","TikTok","Status","Interview")
        val name=labels[camera.ordinal]
        val file=VideoReport.recent(c,camera)?.replace("\n","   /   ")
        fun pick(id:String,default:ShootMode):ShootMode{
            val chosen=ShootMode.entries[index(id,ShootMode.entries.size,default.ordinal)]
            val known=CameraDeviceProbe.latest
            return if(known!=null && known.lenses.none{MotionFormats.available(it,chosen)})default else chosen
        }
        val action=pick("one",ShootMode.PHOTO)
        val other=pick("two",ShootMode.VIDEO)
        val remote=RemoteViews(c.packageName,deck.layout)
        val type106=Rings104.read(c)
        Orbit107.mark(remote,Mark107.RADAR,type106)
        type106.text(remote,10,R.id.mw_time)
        type106.text(remote,11,R.id.mw_title,R.id.mw_fact,R.id.mw_stamp)
        type106.text(remote,12,R.id.mw_clip,R.id.mw_job)
        type106.text(remote,13,R.id.mw_first,R.id.mw_second,R.id.mw_modes)
        type106.text(remote,17,R.id.mw_update)
        type106.text(remote,21,R.id.mw_back,R.id.mw_ahead)
        deck.applyTo(remote,R.id.mw_root,R.id.mw_update,R.id.mw_back,R.id.mw_ahead,
            R.id.mw_job,R.id.mw_first,R.id.mw_second,R.id.mw_modes)
        remote.setTextColor(R.id.mw_clip,deck.accent)
        remote.setContentDescription(R.id.mw_title,if(small)"Refresh readings" else deck.style.title+" · Mode monitor settings")
        fun visible(v:Int,value:Boolean)=remote.setViewVisibility(v,if(value)View.VISIBLE else View.GONE)
        fun text(v:Int,value:String){remote.setTextViewText(v,value)}
        val inside=Page108(c,id)
        val reading=SignalLights.read(c)
        fun route(v:Int,which:String,mode:ShootMode?=null){
            if(mode==null && id>0 && !here){
                val available=ShootMode.entries.filter{s.getBoolean("strip4.$camera.$it",true)}
                val destination=when(which){
                    "review"->inside.add("review","Last take · $name",
                        if(Call76.locked(c))"Unlock to review" else file?:"No saved take",
                        reading.space+" free","Refresh",Page108.key(c,id,"refresh"))
                    "settings"->inside.settings()
                    else->inside.add("modes","$name · Modes",available.joinToString("  ·  "){it.title},
                        "Enabled shortcuts · Lens support varies","Run sheet",Page108.key(c,id,"go","plan1072."+camera.name))
                }
                remote.setOnClickPendingIntent(v,destination)
                return
            }
            val launch=if(mode!=null)ModeManager.intent(c,camera,mode)
            else Intent(c,DevelopUgandaGeneralHubActivity::class.java).putExtra(PAGE,camera.name).putExtra(ACTION,which)
            launch.action=c.packageName+".modeGo.$id.$v.$which."+camera.name+"."+mode?.name
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            remote.setOnClickPendingIntent(v,inside.add("mode$v",camera.name,mode?.name?:which,
                "Battery "+reading.power+"  ·  "+reading.space+" free","Open tool ↗",PendingIntent.getActivity(c,id,launch,flags)))
        }
        fun command(v:Int,by:Int,label:String){
            remote.setContentDescription(v,label)
            val it=Intent(c,ModeWidget::class.java).setAction(c.packageName+".modeRead.$id.$by").putExtra("step",by).putExtra("id",id)
            remote.setOnClickPendingIntent(v,PendingIntent.getBroadcast(c,id,it,flags))
        }
        val live=active
        val since=live?.since ?:0L
        val recording=live!=null
        val volume=runCatching{StatFs((c.getExternalFilesDir(null) ?: c.filesDir).absolutePath)}.getOrNull()
        val free=volume?.availableBytes
        val fraction=volume?.takeIf{it.totalBytes>0L}?.let{it.availableBytes.toFloat()/it.totalBytes}
        val gb=free?.let {String.format(Locale.US,"%.1f",it/1e9)}
        val sample=SignalLights.read(c)
        val battery=sample.percent
        val thermal=sample.heat
        val quality=MoviePlan.read(c.applicationContext,camera)
        val plan=if(quality.on)MoviePlan.rates[quality.rate]+"  ·  "+MoviePlan.speeds[quality.fps]+" fps" else "Camera profile"
        val stamp=DateFormat.getTimeInstance(DateFormat.SHORT).format(Date())
        val critical=0xffff8d82.toInt()
        val lines=ArrayList<Reading>()
        if(recording)lines+=Reading("REC",labels[requireNotNull(live).page.ordinal],critical)
        if(on("space") && gb!=null)lines+=Reading(gb,"GB FREE",if(free!=null && free<512_000_000L)critical else tint,fraction)
        if(on("power") && battery!=null)lines+=Reading("$battery%","BATTERY",if(battery<15)critical else tint,battery/100f)
        if(on("power") && thermal!=null)lines+=Reading(listOf("Normal","Light","Warm","Hot")[thermal.coerceIn(0,3)],"THERMAL",if(thermal>1)critical else tint)
        if(on("take") && file!=null){
            val fps=Regex("([0-9.]+) fps").find(file)?.groupValues?.get(1)
            if(fps!=null)lines+=Reading(fps,"LAST FPS",0xffffc279.toInt())
        }
        if(on("charge15"))sample.charging?.let{lines+=Reading(if(it)"Charging" else "Battery","POWER SOURCE",tint)}
        if(on("temp15"))sample.temp?.let{lines+=Reading(String.format(Locale.US,"%.1f°C",it/10.0),"BATTERY TEMP",tint)}
        if(on("budget15") && free!=null)lines+=Reading("≈"+(free/540_000_000L),"MIN · 72 Mbps",tint)
        if(on("access15")) {
            fun grant(key:String)=c.checkSelfPermission(key)==android.content.pm.PackageManager.PERMISSION_GRANTED
            for((permission,label) in listOf(android.Manifest.permission.CAMERA to "CAM ACCESS",android.Manifest.permission.RECORD_AUDIO to "MIC ACCESS")){
                val ok=grant(permission)
                lines+=Reading(if(ok)"Allowed" else "Off",label,if(ok)tint else SignalLights.GOLD)
            }
        }
        if(on("flags15")){
            val signals=sample.flags(recording,0)
            val count=signals.count{it.second==SignalLights.RED || it.second==SignalLights.GOLD} - (if(recording)1 else 0)
            lines+=Reading(if(signals.isEmpty())"—" else count.toString(),"WARNINGS",if(count>0)SignalLights.GOLD else tint)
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
        SignalLights.render(c,remote,here,recording,sample,id)
        visible(R.id.mw_update,!small)
        remote.removeAllViews(R.id.mw_flip)
        for(i in 0 until (if(on("rotate") && motion)lines.size else 1)){
            val item=lines[(n+i)%lines.size]
            val tile=RemoteViews(c.packageName,if(small)R.layout.du_mode_compact_reading else R.layout.du_mode_reading)
            if(on("meter"))deck.meter(tile,item.fraction,item.accent,small)
            tile.setTextViewText(R.id.mw_number,item.number)
            tile.setTextViewText(R.id.mw_caption,item.caption)
            tile.setTextColor(R.id.mw_number,item.accent)
            tile.setTextViewTextSize(R.id.mw_number,TypedValue.COMPLEX_UNIT_SP,when{small && item.number.length>5->15f;small->21f;item.number.length>6->15f;large && (deck!=WidgetDeck.CHANNEL || w>=300)->26f;else->18f}+type106.shift)
            remote.addView(R.id.mw_flip,tile)
        }
        visible(R.id.mw_fact,!small && (large || h>=140 || preview>0))
        text(R.id.mw_fact,listOfNotNull(if(on("space") && gb!=null)"$gb GB" else null,if(on("power") && battery!=null)"$battery%" else null,plan).joinToString("  ·  "))
        visible(R.id.mw_jobs,large && (on("take") || on("job")))
        visible(R.id.mw_job,large && on("job"))
        text(R.id.mw_job,deck.job)
        val job=Intent(c,deck.target).setAction(c.packageName+".widgetJob.$id."+deck.name+"."+camera.name)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if(deck==WidgetDeck.LENS)job.putExtra("camera",camera.name)
        remote.setOnClickPendingIntent(R.id.mw_job,inside.add("job",name,deck.job,plan.orEmpty(),"Open workflow ↗",
            PendingIntent.getActivity(c,id,job,flags)))
        visible(R.id.mw_clip,large && on("take"))
        text(R.id.mw_clip,if(file==null)"Open $name video  ·  First take" else "Last take  /  $file")
        visible(R.id.mw_keys,large && on("keys"))
        visible(R.id.mw_footer,large && on("arrows"))
        text(R.id.mw_stamp,"Updated  ·  "+stamp)
        if(deck==WidgetDeck.PADS){
            text(R.id.mw_first,"01  "+action.title);text(R.id.mw_second,"02  "+other.title);text(R.id.mw_modes,"03  Modes")
        }else{
            text(R.id.mw_first,action.title);text(R.id.mw_second,other.title)
        }
        route(R.id.mw_first,"first",action);route(R.id.mw_second,"second",other)
        route(R.id.mw_modes,"modes");route(R.id.mw_title,"settings")
        route(R.id.mw_flip,"modes")
        route(R.id.mw_clip,"review",if(file==null)ShootMode.VIDEO else null)
        command(R.id.mw_update,0,"Refresh readings")
        command(R.id.mw_back,-1,"Previous reading")
        command(R.id.mw_ahead,1,"Next reading")
        if(small)command(R.id.mw_title,0,"Refresh readings")
        if(!here && since<=0L)inside.dashboard(22){
            productionFace(name+"   ·   "+deck.job,action.title,other.title)
        }
        return inside.finish(remote)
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
        val height=if(overrideSize>0 && a.resources.configuration.screenWidthDp<735)
            listOf(0,116,133,269)[layout] else listOf(0,124,149,286)[layout]
        val d=a.resources.displayMetrics.density
        // Page geometry is measured before worker results arrive. Keep the whole face visible.
        box.minimumHeight=(height*d).toInt()+box.paddingTop+box.paddingBottom
        val ticket=Any()
        box.tag=box.tag ?: "m4_face_host"
        box.setTag(R.id.mw_root,ticket)
        FieldWidgets.worker.execute{
            val app=a.applicationContext
            val face=views(app,if(here)-4 else -5,here,layout)
            main.post {
                if(a.isFinishing || a.isDestroyed || box.getTag(R.id.mw_root)!==ticket)return@post
                val v=runCatching{WidgetDeck.inflate(face,box)}.getOrElse {failure->
                    android.util.Log.w("DU_Mode","Face unavailable",failure)
                    box.removeAllViews()
                    box.addView(WorkflowSetup.button(a,"Open shooting modes","m4_fallback"){
                        ModeManager.table(a,DevelopUgandaModeProfiles.selected(a).page)
                    })
                    return@post
                }
                v.tag="m4_face_"+layout
                box.removeAllViews()
                val limit=if(overrideSize>0 && a.resources.configuration.screenWidthDp>=735)242 else width
                val safe=minOf((minOf(width,limit)*d).toInt(),(a.resources.displayMetrics.widthPixels-48*d).toInt())
                box.addView(v,FrameLayout.LayoutParams(safe,(height*d).toInt(),android.view.Gravity.CENTER))
                box.addOnLayoutChangeListener(object:View.OnLayoutChangeListener {
                    override fun onLayoutChange(target:View,l:Int,t:Int,r:Int,b:Int,ol:Int,ot:Int,or:Int,ob:Int){
                        if(v.parent!==box || box.getTag(R.id.mw_root)!==ticket){box.removeOnLayoutChangeListener(this);return}
                        val exact=minOf(safe,r-l-box.paddingLeft-box.paddingRight)
                        if(exact>0 && v.layoutParams.width!=exact) v.post {if(v.parent===box)v.layoutParams=v.layoutParams.apply{this.width=exact}}
                    }
                })
                val flip=v.findViewById<ViewFlipper>(R.id.mw_flip)
                fun bind(id:Int,fn:()->Unit)=v.findViewById<View>(id).setOnClickListener{WorkflowTouch.action(it);fn()}
                fun step(delta:Int){
                    if(flip.childCount>1){
                        if(delta>0)flip.showNext() else flip.showPrevious()
                    }else {
                        val offset="m4.offset."+if(here)"-4" else "-5"
                        settings.edit().putInt(offset,settings.getInt(offset,0)+delta).apply()
                        place(a,box,here,overrideSize,showOnly)
                    }
                }
                bind(R.id.mw_ahead){step(1)}
                bind(R.id.mw_back){step(-1)}
                bind(R.id.mw_update){place(a,box,here,overrideSize,showOnly)}
                if(showOnly)for(id in listOf(R.id.mw_first,R.id.mw_second,R.id.mw_modes,R.id.mw_job,R.id.mw_clip,R.id.mw_title,R.id.mw_flip)){
                    bind(id){step(1)}
                }
            }
        }
    }
    private fun gallery(a:Activity,here:Boolean){
        val root=WorkflowSetup.column(a)
        val group=LinearLayout(a)
        val d=a.resources.displayMetrics.density
        val wide=a.resources.configuration.screenWidthDp>=735
        group.orientation=if(wide)LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
        group.gravity=android.view.Gravity.CENTER
        fun card(size:Int)=FrameLayout(a).apply{
            tag="m4_compare_"+size
            setPadding(0,(4*d).toInt(),0,(4*d).toInt())
            place(a,this,here,size,true)
        }
        val compact=WorkflowSetup.column(a)
        compact.gravity=android.view.Gravity.CENTER_HORIZONTAL
        compact.addView(card(2))
        compact.addView(card(1))
        fun add(view:View){
            if(wide)group.addView(view,LinearLayout.LayoutParams(0,-2,1f))
            else group.addView(view,LinearLayout.LayoutParams(-1,-2))
        }
        add(card(3));add(compact)
        root.addView(group,LinearLayout.LayoutParams(-1,-2))
        root.addView(WorkflowSetup.title(a,"Tap a reading to see the next one."))
        val source=if(here)"In app" else "Android"
        WorkflowSetup.sheet(a,WidgetDeck.current(a,here).style.title+"   /   "+source,root)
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
            fun save(styleChanged:Boolean=false){
                if(!here){
                    if(styleChanged)WidgetDeck.refreshHome(a) else refresh(a)
                }
                changed();render()
            }
            val fixed=WidgetDeck.saved(a,here)
            val deck=WidgetDeck.current(a,here)
            val title=if(fixed==null)"Follow camera" else "Widget style"
            body.addView(WorkflowSetup.button(a,title+"  ·  "+deck.style.title+"   ›","m4_face_style"){
                val picker=WorkflowSetup.column(a)
                val dialog=WorkflowSetup.sheet(a,if(here)"In-app widgets" else "Android widgets",picker)
                fun choice(d:WidgetDeck?,label:String){
                    val key=d?.style?.name ?: "auto"
                    picker.addView(WorkflowSetup.button(a,(if(fixed==d)"✓  " else "")+label,"m4_style_"+key){
                        s.edit().apply{
                            if(d==null)remove(k+"deck") else putString(k+"deck",d.style.name)
                        }.apply()
                        dialog.dismiss();save(true)
                    }.apply { isSelected=fixed==d })
                }
                choice(null,"Follow camera  ·  "+InterfaceSkin.active(a).deck.title)
                for(d in WidgetDeck.entries)choice(d,d.style.title+"  /  "+d.job)
                picker.addView(WorkflowSetup.title(a,"Styles apply to all widgets on this screen."))
            })
            val grid=StudioTileGrid(a,117,2)
            body.addView(grid)
            fun cycle(id:String,title:String,list:List<String>,default:Int=0){
                val n=s.getInt(k+id,default).coerceIn(0,list.lastIndex)
                grid.addView(WorkflowSetup.button(a,title+"  ·  "+list[n],"m4_face_"+id){
                    s.edit().putInt(k+id,(n+1)%list.size).apply();save()
                })
            }
            grid.addView(WorkflowSetup.button(a,"All sizes","m4_compare"){gallery(a,here)})
            if(!here && Build.VERSION.SDK_INT>=26 && a.getSystemService(AppWidgetManager::class.java).isRequestPinAppWidgetSupported){
                grid.addView(WorkflowSetup.button(a,"Add widget","m4_pin"){
                    val submitted=runCatching{a.getSystemService(AppWidgetManager::class.java).requestPinAppWidget(
                        ComponentName(a,ModeWidget::class.java),null,null)}.getOrDefault(false)
                    if(!submitted)Toast.makeText(a,"Add DU Mode Monitor from the launcher’s widget list.",Toast.LENGTH_LONG).show()
                })
            }
            cycle("size","Face",sizes)
            val source=s.getInt(k+"signal",0).coerceIn(SignalLights.options.indices)
            grid.addView(WorkflowSetup.button(a,"Lights  ·  "+SignalLights.options[source],"m4_face_signal"){
                s.edit().putInt(k+"signal",(source+1)%SignalLights.options.size).apply()
                save(true)
            })
            grid.addView(WorkflowSetup.button(a,"Camera Island","m4_island"){IslandDesk.open(a)})
            val tone=s.getInt(k+"tone",-1).takeIf{it in tones.indices} ?: -1
            grid.addView(WorkflowSetup.button(a,"Light  ·  "+(tones.getOrNull(tone) ?: "Style"),"m4_face_tone"){
                if(tone==tones.lastIndex)s.edit().remove(k+"tone").apply() else s.edit().putInt(k+"tone",tone+1).apply()
                save()
            })
            cycle("camera","Camera",listOf("Main","Live","TikTok","Status","Interview"))
            fun shortcut(id:String,title:String,default:ShootMode){
                val inv=CameraDeviceProbe.latest
                val modes=ShootMode.entries.filter {mode->if(inv==null)!mode.motion else inv.lenses.any{MotionFormats.available(it,mode)}}
                if(modes.isEmpty())return
                val saved=ShootMode.entries[s.getInt(k+id,default.ordinal).coerceIn(0,ShootMode.entries.lastIndex)]
                val pick=modes.indexOf(saved).takeIf{it>=0} ?:modes.indexOf(default).coerceAtLeast(0)
                grid.addView(WorkflowSetup.button(a,title+"  ·  "+modes[pick].title,"m4_face_"+id){
                    s.edit().putInt(k+id,modes[(pick+1)%modes.size].ordinal).apply();save()
                })
            }
            shortcut("one","First",ShootMode.PHOTO);shortcut("two","Second",ShootMode.VIDEO)
            grid.addView(WorkflowSetup.button(a,"Reset face","m4_face_reset"){
                val e=s.edit()
                for(id in s.all.keys.filter {it.startsWith(k)})e.remove(id)
                e.apply();save(true)
            })
            body.addView(WorkflowSetup.title(a,"Lights from left to right show battery, free space and heat when available. Amber warns, red signals a critical reading or REC. Tap ↻ to update. Recording time is a storage estimate."))
            for((key,title) in options)WorkflowSetup.toggle(a,body,title,"m4_face_"+key,{s.getBoolean(k+key,true)}){
                s.edit().putBoolean(k+key,it).apply();place(a,preview,here,0,true);if(!here)WidgetDeck.refreshHome(a);changed()
            }
        }
        render()
        val dialog=WorkflowSetup.sheet(a,"Mode monitor",col)
        if(CameraDeviceProbe.latest==null && a.checkSelfPermission(android.Manifest.permission.CAMERA)==android.content.pm.PackageManager.PERMISSION_GRANTED)
            PhotoControls.probe(a){if(dialog.isShowing && it!=null)render()}
    }
}
