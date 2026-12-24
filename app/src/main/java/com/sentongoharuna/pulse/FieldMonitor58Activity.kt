package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Intent
import android.graphics.*
import android.os.Bundle
import android.view.*
import android.widget.*
import java.util.Locale

/** Full-screen production monitor. Exiting returns to the camera or the workspace that opened it. */
class FieldMonitor58Activity:Activity(){
    private val f=Field58
    private val prefs by lazy{WorkflowSetup.prefs(this)}
    private var cam=Cam19.MAIN
    private var stage=0
    private var preview=false
    private var appearance=false
    private var shared=false
    private var size=1
    private var index=0
    private val studio62 by lazy{Studio62(this){load()}}
    @Deprecated("Document result")
    override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){
        super.onActivityResult(requestCode,resultCode,data)
        if(resultCode==Activity.RESULT_OK)data?.data?.let{studio62.document(requestCode,it,cam)}
    }
    private var widget=0
    private var generation=0
    private var loadedFor:Cam19?=null
    private var latest:Field58.Data?=null
    private lateinit var scroll:ScrollView
    private lateinit var root:LinearLayout
    private val scope get()=if(shared)null else cam
    private val ink get()=Field58.colour(this,cam)
    private val name get()=f.names[cam.ordinal]
    private val wide get()=resources.configuration.screenWidthDp>=635
    private fun dp(n:Int)=px15(n)
    private fun pad(v:View,x:Int,y:Int)=v.setPadding(dp(x),dp(y),dp(x),dp(y))
    private fun box(vertical:Boolean=true)=LinearLayout(this).apply{
        orientation=if(vertical)LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
        isBaselineAligned=false
        gravity=Gravity.CENTER_VERTICAL
    }
    private fun LinearLayout.place(v:View,h:Int=-2,space:Int=0,weight:Float=0f){
        addView(v,LinearLayout.LayoutParams(if(weight>0)0 else -1,if(h<0)h else dp(h),weight).apply{
            if(orientation==LinearLayout.HORIZONTAL)marginStart=dp(space) else topMargin=dp(space)
        })
    }
    private fun words(label:String,sp:Int=14,tone:Int=f.white,code:Boolean=false)=TextView(this).apply{
        text=label;textSize=sp.toFloat();setTextColor(tone)
        typeface=if(code)f.mono else Typeface.create("sans-serif-medium",Typeface.NORMAL)
        includeFontPadding=false
        if(code)letterSpacing=.04f
        gravity=Gravity.CENTER_VERTICAL
    }
    private fun key(label:String,id:String,selected:Boolean=false,action:()->Unit)=words(label,14,if(selected)ink else f.white).apply{
        tag="fm58_"+id
        val slot=Slot17("monitor/"+id,label,"Monitor",true)
        Cards17.tag(this,slot)
        setOnLongClickListener{LensGlass16.show(this@FieldMonitor58Activity,slot);true}
        gravity=Gravity.CENTER;isFocusable=true;isSelected=selected;maxLines=2
        minHeight=dp(48);pad(this,4,4)
        if(android.os.Build.VERSION.SDK_INT>=26)setAutoSizeTextTypeUniformWithConfiguration(10,14,1,android.util.TypedValue.COMPLEX_UNIT_SP)
        background=if(selected)f.face(this@FieldMonitor58Activity,ink,14,true) else plate15(0xff101e2e.toInt(),0xff384e66.toInt(),14)
        contentDescription=label
        setOnClickListener{WorkflowTouch.action(it);action()}
    }
    private fun LinearLayout.pair(l:String,id:String,r:String,id2:String,one:()->Unit,two:()->Unit){
        val row=box(false)
        row.place(key(l,id,true,one),52,0,1f);row.place(key(r,id2,false,two),52,7,1f)
        place(row,-2,9)
    }
    private fun LinearLayout.eyebrow(label:String){place(words(label.uppercase(Locale.ROOT),12,ink,true),21,15)}
    private fun LinearLayout.textLine(label:String){place(words(label,14,f.muted),-2,9)}
    private fun LinearLayout.switch(id:String,label:String){
        val k=f.pref(scope)+id
        val check=f.on(this@FieldMonitor58Activity,scope,id)
        val local=prefs.contains(k)
        val row=box(false).apply{
            tag="fm58_option_"+id
            minimumHeight=dp(54);isFocusable=true
            background=plate15(0xff0d1b2a.toInt(),0xff30465e.toInt(),14)
            pad(this,12,7)
            val desc=box()
            desc.place(words(label,14))
            desc.place(words(if(shared)"Shared" else if(local)"This camera" else "Inherited",11,f.muted),-2,3)
            place(desc,-2,0,1f)
            val state=words(if(check)"ON   ●" else "○   OFF",12,if(check)ink else f.muted,true).apply{
                gravity=Gravity.CENTER
                background=plate15(if(check)f.alpha(ink,24) else 0xff102033.toInt(),if(check)ink else f.edge,18)
            }
            addView(state,LinearLayout.LayoutParams(dp(73),dp(32)))
            contentDescription=label;isSelected=check
            accessibilityDelegate=object:View.AccessibilityDelegate(){
                override fun onInitializeAccessibilityNodeInfo(v:View,info:android.view.accessibility.AccessibilityNodeInfo){
                    super.onInitializeAccessibilityNodeInfo(v,info)
                    info.className="android.widget.Switch";info.isCheckable=true;info.isChecked=check
                }
            }
            setOnClickListener{WorkflowTouch.action(it);prefs.edit().putBoolean(k,!check).apply();changed()}
        }
        place(row,-2,6)
    }
    private fun LinearLayout.cycle(id:String,label:String,items:List<String>){
        val pos=f.index(this@FieldMonitor58Activity,scope,id,items.size)
        place(key(label+"    /    "+items[pos]+"    ›","cycle_"+id){
            prefs.edit().putInt(f.pref(scope)+id,(pos+1)%items.size).apply();changed()
        },50,7)
    }
    private fun changed(){
        Panel58.refresh(this)
        draw(true)
    }
    private fun selectCamera(p:Cam19){
        cam=p;shared=false
        if(widget!=0){Panel58.set(this,widget,cam,index);Panel58.refresh(this)}
        load()
    }
    private fun load(){
        val token=++generation;val camera=cam;val app=applicationContext
        if(loadedFor!=camera){
            latest=null;loadedFor=camera
            root.removeAllViews();root.place(words("Reading "+name+" camera…",17,ink),68)
        }
        FieldWidgets.worker.execute{
            val snapshot=f.read(app,camera)
            runOnUiThread{
                if(generation!=token || isDestroyed || isFinishing)return@runOnUiThread
                val preserve=latest!=null
                latest=snapshot
                draw(preserve)
            }
        }
    }
    override fun onCreate(state:Bundle?){
        super.onCreate(state)
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        widget=intent.getIntExtra("widget58",0)
        cam=f.cameras[(state?.getInt("cam") ?: intent.getIntExtra("camera58",0)).coerceIn(0,4)]
        stage=(state?.getInt("stage") ?: intent.getIntExtra("step58",0)).coerceIn(0,5)
        appearance=state?.getBoolean("appearance59") ?: intent.getBooleanExtra("appearance59",false)
        preview=state?.getBoolean("preview") ?: intent.getBooleanExtra("preview58",false)
        size=(state?.getInt("size") ?: if(wide)2 else 1).coerceIn(0,4)
        index=(state?.getInt("index") ?: Panel58.page(this,widget)).coerceIn(0,9)
        shared=state?.getBoolean("shared")?:false
        val base=FrameLayout(this).apply{setBackgroundColor(f.bg)}
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window,false)
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(base){v,ins->
            val safe=ins.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars() or androidx.core.view.WindowInsetsCompat.Type.displayCutout())
            v.setPadding(safe.left,safe.top,safe.right,safe.bottom);ins
        }
        scroll=ScrollView(this).apply{isFillViewport=true;isVerticalScrollBarEnabled=false}
        root=box().apply{gravity=Gravity.TOP;pad(this,if(wide)22 else 14,13)}
        scroll.addView(root,FrameLayout.LayoutParams(-1,-2));base.addView(scroll,FrameLayout.LayoutParams(-1,-1))
        setContentView(LensPane16(this,base))
        if(state==null)base.post{
            if(intent.getBooleanExtra("layouts62",false))studio62.layouts(cam)
            if(intent.getBooleanExtra("compare62",false))studio62.compare()
        }
    }
    override fun onSaveInstanceState(out:Bundle){
        out.putBoolean("appearance59",appearance);out.putInt("cam",cam.ordinal);out.putInt("stage",stage);out.putInt("index",index)
        out.putInt("size",size);out.putBoolean("preview",preview);out.putBoolean("shared",shared)
        super.onSaveInstanceState(out)
    }
    private val live60=object:Runnable{
        override fun run(){
            if(isFinishing || isDestroyed)return
            if(!appearance && hasWindowFocus() && !scroll.isPressed && f.on(this@FieldMonitor58Activity,cam,"refresh60"))load()
            scroll.postDelayed(this,15000L)
        }
    }
    override fun onResume(){super.onResume();load();scroll.postDelayed(live60,15000L)}
    override fun onPause(){scroll.removeCallbacks(live60);super.onPause()}
    override fun onDestroy(){generation++;super.onDestroy()}
    private fun launch(i:Intent){
        if(ModeFaces.session()!=null){Toast.makeText(this,"Finish the active recording first",Toast.LENGTH_SHORT).show();return}
        startActivity(i)
    }
    private fun hero(d:Field58.Data):View{
        if(f.on(this,cam,"signals61")){
            val panel=FrameLayout(this)
            val n=Widget60.stages.indexOf(stage).coerceAtLeast(0)
            val watch=WidgetDeck.inflate(SignalPanel61.watch(this,cam,n,2,d,true),panel)
            watch.tag="fm58_readings"
            watch.isFocusable=true
            for(k in listOf(R.id.fm58_body,R.id.fm58_refresh,R.id.fm58_title)){
                watch.findViewById<View>(k).setOnClickListener{WorkflowTouch.action(it);load()}
            }
            watch.findViewById<View>(R.id.fm58_body).contentDescription="Refresh "+f.steps[stage]+" readings"
            panel.addView(watch,FrameLayout.LayoutParams(-1,dp(178)))
            return panel
        }
        val plate=box(false)
        pad(plate,12,12)
        val value=when(stage){3->d.plan;5->d.export?.takeIf{it in 0..100 && f.on(this,cam,"exports")};else->d.ready}
        val kind=when(stage){3->"SHOTS";5->"EXPORT";else->"READY"}
        val shade=if(d.warning==null)ink else f.amber
        // A fine graticule stays behind the gauge without covering the labels.
        plate.background=android.graphics.drawable.LayerDrawable(arrayOf(
            f.face(this,ink,24),object:android.graphics.drawable.Drawable(){
                private val grid=Paint(Paint.ANTI_ALIAS_FLAG).apply{strokeWidth=1f}
                override fun draw(c:Canvas){
                    val cell=dp(13).coerceAtLeast(1)
                    val end=minOf(bounds.width()-cell,dp(153))
                    grid.color=f.alpha(shade,25)
                    for(x in cell..end step cell)c.drawLine(x.toFloat(),cell.toFloat(),x.toFloat(),(bounds.height()-cell).toFloat(),grid)
                    for(y in cell until bounds.height() step cell)c.drawLine(cell.toFloat(),y.toFloat(),end.toFloat(),y.toFloat(),grid)
                }
                override fun setAlpha(n:Int){grid.alpha=n}
                override fun setColorFilter(filter:ColorFilter?){grid.colorFilter=filter}
                override fun getOpacity()=PixelFormat.TRANSLUCENT
            }
        ))
        val gauge=ImageView(this).apply{
            setImageBitmap(f.dial(value,kind,shade))
            contentDescription=kind+" "+(value?.let{"$it percent"}?:"unavailable")
        }
        val diameter=dp(if(wide)119 else 113)
        plate.addView(gauge,LinearLayout.LayoutParams(diameter,diameter))
        val lines=box()
        val phase=when(stage){
            1->"Equipment";2->f.mode(this,cam).title;3->"Shot plan";4->"Review";5->"Delivery";else->name+" Cam"
        }
        lines.place(words("0"+(stage+1)+"  /  "+f.steps[stage].uppercase(Locale.ROOT),12,shade,true))
        lines.place(words(phase,24),-2,7)
        val state=when{
            d.active!=null->"Recording  ·  "+f.names[d.active.ordinal]
            d.warning!=null->d.warning.orEmpty()
            stage==5 && f.on(this,cam,"exports")->d.output
            stage==4 && f.on(this,cam,"latest")->if(d.last)"Last video available" else "No saved video yet"
            stage==3->d.shot?.storyShot?:"No shot selected"
            else->listOfNotNull(d.hw.power.takeIf{f.on(this,cam,"power")},d.space.takeIf{f.on(this,cam,"space")},d.hw.thermal.takeIf{f.on(this,cam,"thermal")}).joinToString("   ·   ").ifEmpty{"Camera health"}
        }
        lines.place(words(state,14,if(d.warning!=null)f.amber else f.muted).apply{maxLines=3},-2,6)
        lines.place(words("Updated   "+d.stamp+"   ↻",12,ink),-2,9)
        plate.place(lines,-2,10,1f)
        plate.tag="fm58_readings";plate.isFocusable=true
        plate.setOnClickListener{WorkflowTouch.action(it);load()}
        return plate
    }
    private fun LinearLayout.nav(){
        for(group in f.steps.indices.chunked(3)){
            val row=box(false)
            for(i in group){
                row.place(key(f.steps[i],"stage_"+i,i==stage){
                    stage=i;preview=false;draw()
                },48,if(i%3==0)0 else 6,1f)
            }
            place(row,-2,7)
        }
    }
    private fun LinearLayout.controls(d:Field58.Data){
        val a=this@FieldMonitor58Activity
        val m=f.mode(a,cam)
        val snap=d.shot
        when(stage){
            0->{
                eyebrow("Camera  /  "+name)
                pair("Open "+m.title,"go","Pin widget","pin",{launch(ModeManager.intent(a,cam,m))},{Panel58.pin(a,cam,0)})
                place(key("Camera layouts   ·   Save or transfer","layouts62"){studio62.layouts(cam)},50,6)
                switch("tiles","Show camera shortcuts")
                switch("cache62","Share camera readings with widgets")
                place(key("Appearance   ·   Camera and Workflow","appearance59"){appearance=true;draw()},50,7)
                cycle("colour","Accent",f.themes)
            }
            1->{
                eyebrow("Equipment   /   "+name)
                pair("Camera health","health","Run sheet","run",{launch(Intent(a,DevelopUgandaCameraHealthActivity::class.java))},{ProductionRunSheet.show(a,cam)})
                if(f.on(a,cam,"power"))textLine("Battery temperature   "+d.temp+"     ·     "+(when(d.hw.charging){true->"Charging";false->"On battery";null->"Power unknown"}))
                if(f.on(a,cam,"time"))textLine(d.budget?.reading?:"No recording estimate")
                switch("power","Battery reading")
                switch("space","Free storage")
                switch("thermal","Heat status")
                switch("time","Recording time estimate")
            }
            2->{
                eyebrow("Capture  /  "+name)
                pair("Open "+m.title,"go","All modes","modes",{launch(ModeManager.intent(a,cam,m))},{ModeManager.table(a,cam)})
                if(cam==Cam19.LIVE){
                    cycle("tier62","Start broadcast",listOf("720p · 2.5 Mb/s","540p · 1.5 Mb/s","480p · 0.9 Mb/s"))
                    cycle("retries62","Reconnect attempts",listOf("3","1","5","8"))
                    textLine("Applies to the next RTMPS session. The encoder can step down on a weak connection.")
                }
                if(cam==Cam19.STATUS)place(key("Status clip duration","duration62"){DevelopUgandaStatusPolicy.editLimit(a){load()}},50,5)
                if(cam==Cam19.TIKTOK){
                    switch("guide62","Vertical safe area")
                    cycle("crop62","Caption area",listOf("20%","15%","25%","30%"))
                }
                cycle("shortcut","Launch mode",f.actions.map{it.title})
                pair("Dynamic Islands","islands","Picture Studio","picture",{settings57(a,cam,"Shoot")},{launch(ModeManager.intent(a,cam,ShootMode.VIDEO).putExtra("picture31",true))})
                switch("quick","Extra widget shortcuts")
                switch("marks","Live Island scale")
                switch("island61","Detailed Dynamic Island")
                switch("beacon61","Pulse the Island signal")
                switch("scan61","Cycle the second line")
                cycle("pace61","Reading interval",listOf("4 seconds","2 seconds","8 seconds"))
            }
            3->{
                eyebrow("Direction   /   "+name)
                pair("Shot planner","plan","Director","director",{launch(Intent(a,DevelopUgandaV269SmartStoryDeskActivity::class.java))},{launch(Intent(a,LocalDirectorMonitor::class.java))})
                textLine("Next shot   ·   "+(snap?.storyShot?:"Unavailable"))
                if(f.on(a,cam,"coverage"))textLine("Coverage   "+(snap?.coverage?.let{"$it%"}?:"—"))
                switch("coverage","Coverage reading")
                switch("count","Take and best counts")
            }
            4->{
                eyebrow("Review   /   "+name)
                pair("Video report","report","Interview files","files",{VideoReport.show(a,cam)},{TakeFiles56.show(a)})
                place(key("Compare two takes   ·   A / B","compare62"){studio62.compare()},50,5)
                if(f.on(a,cam,"latest"))place(key("Review last take","review"){
                    launch(IslandDesk.intent(a,cam,2).putExtra("review15",true))
                },50,7)
                if(f.on(a,cam,"count"))textLine("Production   ·   ${snap?.clipCount?:"—"} takes    /    ${snap?.bestCount?:"—"} best")
                switch("latest","Latest take shortcut")
                switch("count","Take and best counts")
            }
            else->{
                eyebrow("Delivery   /   "+name)
                pair("Open queue","queue","Verify files","verify",{launch(Intent(a,DevelopUgandaDeliveryQueueActivity::class.java))},{TakeFiles56.show(a)})
                if(f.on(a,cam,"queue"))textLine("Delivery queue   ·   ${d.queue?:"—"}")
                if(f.on(a,cam,"exports"))textLine(d.output)
                switch("queue","Delivery queue count")
                switch("exports","Interview export progress")
            }
        }
        eyebrow("Preferences")
        pair(if(shared)"Shared defaults" else "This camera","scope",if(shared)"Reset defaults" else "Use shared","reset",{
            shared=!shared;draw(true)
        },{
            f.clear(a,scope);changed()
        })
        textLine(if(shared)"Editing shared defaults. Camera overrides still apply." else "Only changes made for $name override shared defaults.")
        place(key("Production checklist   →   "+f.steps[stage],"checklist"){
            DevelopUgandaModeProfiles.rememberSelected(a,cam)
            launch(Intent(a,DevelopUgandaGeneralHubActivity::class.java).setAction(DevelopUgandaGeneralHubActivity.ACTION_WORKFLOW)
                .putExtra(ProductionPath56.extra,f.steps[stage]))
        },52,11)
    }
    private fun LinearLayout.widgetCard(d:Field58.Data){
        val a=this@FieldMonitor58Activity
        eyebrow("Widget size")
        val options=box(false)
        for((i,caption)in listOf("Compact","Standard","Expanded","Slim").withIndex())options.place(key(caption,"size_"+i,i==size){
            size=i;draw()
        },48,if(i==0)0 else 5,1f)
        place(options,-2,5)
        place(key("Dashboard   /   5", "size_4",size==4){size=4;draw()},48,4)
        val holder=FrameLayout(a)
        val remote=Panel58.views(a,widget,cam,index,size,d)
        val tile=WidgetDeck.inflate(remote,holder)
        tile.tag="fm58_preview"
        fun bind(id:Int,action:()->Unit){tile.findViewById<View>(id).setOnClickListener{WorkflowTouch.action(it);action()}}
        bind(R.id.fm58_camera){selectCamera(f.cameras[(cam.ordinal+1)%5])}
        fun page60(i:Int){
            index=i
            if(widget!=0){Panel58.set(a,widget,cam,index);Panel58.refresh(a)}
            draw(true)
        }
        bind(R.id.fm58_next){page60((index+1)%10)}
        tile.findViewById<View>(R.id.fm61_back)?.setOnClickListener{WorkflowTouch.action(it);page60((index+9)%10)}
        bind(R.id.fm58_refresh){load()}
        val shortcuts=listOf(R.id.fm58_prepare,R.id.fm58_direct,R.id.fm58_review).zip(Widget60.shortcuts(a,cam,index))
        for((k,n)in listOf(R.id.fm58_title to 0,R.id.fm58_stamp to 0,R.id.fm58_body to Widget60.stages[index])+shortcuts){
            bind(k){stage=n;preview=false;draw()}
        }
        val width=intArrayOf(240,319,390,360,420)[size].coerceAtMost(if(wide)resources.configuration.screenWidthDp/2-45 else resources.configuration.screenWidthDp-30)
        holder.addView(tile,FrameLayout.LayoutParams(dp(width),dp(intArrayOf(164,210,280,110,336)[size]),Gravity.CENTER))
        place(holder,-2,16)
        pair("Pin widget","pin","Next reading","next",{
            Panel58.pin(a,cam,index)
        },{tile.findViewById<View>(R.id.fm58_next).performClick()})
        eyebrow("Readings   /   "+f.steps[Widget60.stages[index]])
        for(ids in Widget60.pages.indices.chunked(3)){
            val rail=box(false)
            for(i in ids)rail.place(key(Widget60.pages[i],"page60_"+i,index==i){page60(i)},48,if(i%3==0)0 else 4,1f)
            place(rail,-2,5)
        }
        textLine("Pin this camera and page, then resize on your home screen. Each widget remembers its own page. The time shows when data was sampled. Tap ↻ to update.")
        pair(if(shared)"Shared defaults" else "This camera","widgetScope",if(shared)"Reset defaults" else "Use shared","widgetReset",{
            shared=!shared;draw(true)
        },{
            val edit=prefs.edit()
            for(id in listOf("signals61","rotate61","pulse61","colour61","source61","row60","gauge60","clock60","track60","second60","refresh60","quick","colour","shortcut"))
                edit.remove(f.pref(scope)+id)
            prefs.all.keys.filter{it.startsWith(f.pref(scope)+"w62_") || it.startsWith(f.pref(scope)+"master62_") || it==f.pref(scope)+"first62"}.forEach{edit.remove(it)}
            edit.apply();changed()
        })
        eyebrow(Widget60.pages[index]+"   /   Display")
        val k="w62_"+index+"_"
        cycle(k+"period","Change line every",listOf("4 s","2 s","6 s","10 s","15 s","30 s"))
        cycle(k+"motion","Movement",listOf("Fade","Vertical","Horizontal","Instant"))
        cycle(k+"ink","Colour",Pulse62.palette)
        cycle(k+"density","Detail",listOf("Standard","Minimal","Compact","Detailed"))
        switch(k+"pulse","Pulse on this page")
        switch(k+"rotate","Rotate this page")
        switch(k+"dots","Digital light matrix")
        cycle(k+"spectrum","Matrix colours",Signal63.styles)
        textLine("The round light shows camera status. The square lights blink independently of the reading interval.")
        if(index==0){
            val labels=listOf("Alerts","Camera","Counters","Time","Plan","Files")
            cycle("first62","First section",labels)
            for((i,label)in labels.withIndex())switch("master62_$i","Master   /   "+label)
        }
        eyebrow("Signal display")
        switch("signals61","Signal panel")
        switch("pulse61","Pulse the status light")
        switch("rotate61","Rotate detail readings")
        switch("colour61","Colour the changing lines")
        switch("source61","Source and sample time")
        textLine("Slim always uses signals. Turn off Signal panel to use the dial styles.")
        cycle("gauge60","Dial style",Widget60.styles)
        cycle("row60","Stage shortcuts",Widget60.keys)
        switch("clock60","Recording timer")
        switch("second60","Secondary measurement")
        switch("track60","Page indicator")
        switch("refresh60","Refresh in workspace")
        switch("quick","Dashboard shortcuts")
        cycle("shortcut","Launch mode",f.actions.map{it.title})
        cycle("colour","Accent",f.themes)
        place(key("Existing widget controls","classic"){ModeFaces.setup(a,false){load()}},50,8)
    }
    private fun LinearLayout.appearanceKeys(other:LinearLayout){
        val a=this@FieldMonitor58Activity
        val who=if(shared)"All cameras" else name
        place(key("Camera glass  ·  Transparency & blur","live16"){LensGlass16.show(a)},50,5)
        eyebrow("Apply to   /   "+who)
        pair(if(shared)"Shared defaults" else "This camera","scope",if(shared)"Reset defaults" else "Use shared","reset",{
            shared=!shared;draw(true)
        },{
            val prefix=f.pref(scope)+"pro59"
            val editor=prefs.edit()
            prefs.all.keys.filter{it.startsWith(prefix)}.forEach{editor.remove(it)}
            editor.apply();changed()
        })
        textLine(if(shared)"Editing shared settings. Individual camera choices take priority." else
            "Changes apply to "+name+". Tap This camera to edit shared defaults.")
        eyebrow("Viewfinder")
        cycle("pro59Size","Control size",listOf("Compact","Small","Full"))
        cycle("pro59Surface","Button style",listOf("Clear frames","Text only","Skin","Matte"))
        switch("pro59Short","Short key labels")
        cycle("pro59Place","Position",listOf("Edges","Mirror edges","Classic row"))
        cycle("pro59Quick","Corner shortcut",listOf("Widget","Appearance","Review","Off"))
        switch("pro59Trim","Island outline follows camera")
        switch("pro59Alert","Single Island warning")
        eyebrow("Record")
        switch("pro59Mono","Monochrome shutter")
        cycle("pro59Release","Shutter",listOf("Classic","Fine ring","Skin"))
        val style=f.index(a,scope,"pro59Release",3)
        if(style==2)textLine("The selected camera skin controls the shutter finish and size.")
        else{
            cycle("pro59Diameter","Diameter",listOf("54 dp","46 dp","64 dp"))
            switch("pro59Edge","Dark outer edge")
        }
        other.eyebrow("Camera row")
        other.cycle("pro59Fold","Unfolded icons",FoldDock63.choices)
        other.textLine("On a large window, group cameras on either half or separate Workflow. The cover screen keeps the full bottom row.")
        other.cycle("pro59Icon","Icon size",listOf("Compact","Small","Full"))
        other.cycle("pro59Labels","Labels",listOf("All","Selected","Hidden"))
        other.cycle("pro59Ink","Icon colour",listOf("White","Island","Selected only"))
        other.cycle("pro59Active","Selection",listOf("Line","Dot","None"))
        other.textLine("The row stays transparent. Each icon keeps its full touch area.")
        other.eyebrow("Workflow")
        other.cycle("pro59Home","Home tools",listOf("Collapsed","Expanded","Minimal"))
        other.switch("pro59Jumps","Quick links")
        other.switch("pro59Sections","Compact stage controls")
        other.place(key("Done","done"){finish()},52,12)
    }
    private fun draw(preserve:Boolean=false){
        val d=latest?:return
        val y=if(preserve)scroll.scrollY else 0
        root.removeAllViews()
        val head=box(false)
        val title=box()
        if(Glass93.on(this)){
            head.background=Island89.header(this)
            title.contentDescription="DU Island and monitor tools"
            title.tap76{Island89.open(this,"Field Monitor")}
        }
        title.place(words("DU  /  63    +    "+name.uppercase(Locale.ROOT),12,ink,true))
        title.place(words(if(appearance)"Appearance" else if(preview)"Widget studio" else "Field Monitor",24),-2,2)
        head.place(title,-2,0,1f)
        head.addView(key(if(preview || appearance)"Monitor" else "Widget","widget",preview || appearance){if(appearance)appearance=false else preview=!preview;draw()},LinearLayout.LayoutParams(dp(84),dp(48)))
        head.addView(key("×","close"){finish()}.apply{contentDescription="Close Field Monitor";textSize=22f},LinearLayout.LayoutParams(dp(48),dp(48)).apply{marginStart=dp(7)})
        root.place(head,56)
        val cams=box(false)
        f.names.forEachIndexed{i,n->cams.place(key(n,"cam_"+i,i==cam.ordinal){selectCamera(f.cameras[i])},48,if(i>0)4 else 0,if(i==4)1.23f else 1f)}
        root.place(cams,-2,12)
        val left=box().apply{gravity=Gravity.TOP}
        val right=if(wide)box().apply{gravity=Gravity.TOP} else left
        if(wide){
            val both=box(false).apply{gravity=Gravity.TOP}
            both.place(left,-2,0,1f);both.place(right,-2,18,1f);root.place(both)
        }else root.place(left)
        if(appearance){
            left.appearanceKeys(right)
            scroll.post{scroll.scrollTo(0,y)}
            return
        }
        if(preview && wide && f.on(this,cam,"signals61")){
            left.eyebrow("Production   /   "+name)
            val pages=listOf(0,1,3,2).filter{it!=index}.take(3)
            for(i in pages){
                val box=FrameLayout(this)
                val tile=WidgetDeck.inflate(SignalPanel61.watch(this,cam,i,3,d,true),box)
                tile.tag="stack61_"+i
                tile.findViewById<View>(R.id.fm58_refresh).setOnClickListener{WorkflowTouch.action(it);load()}
                for(key in listOf(R.id.fm58_title,R.id.fm58_body)){
                    tile.findViewById<View>(key).setOnClickListener{
                        WorkflowTouch.action(it);index=i
                        if(widget!=0){Panel58.set(this,widget,cam,index);Panel58.refresh(this)}
                        draw(true)
                    }
                }
                tile.findViewById<View>(R.id.fm58_body).contentDescription="Preview "+Widget60.pages[i]
                box.addView(tile,FrameLayout.LayoutParams(-1,dp(110)))
                left.place(box,110,9)
            }
            left.textLine("Tap a strip to preview and pin that page.")
        }else if(!preview || wide){
            left.place(hero(d),-2,13)
            left.nav()
            if(wide){
                val readings=listOf("power" to ("Battery   "+d.hw.power),"space" to ("Storage   "+d.space),
                    "thermal" to ("Thermal   "+d.hw.thermal),"time" to ("Budget   "+d.time))
                    .filter{f.on(this,cam,it.first)}
                if(readings.isNotEmpty())left.eyebrow("System   /   Last refresh")
                for(part in readings.chunked(2))left.textLine(part.joinToString("    ·    "){it.second})
            }
        }
        if(preview)right.widgetCard(d) else right.controls(d)
        val help=box(false)
        help.place(words("Live Coach   /   Help with controls",13,f.muted),48,0,1f)
        LiveCoach.addHelp(this,help)
        root.place(help,-2,12)
        scroll.post{scroll.scrollTo(0,y)}
    }
}
