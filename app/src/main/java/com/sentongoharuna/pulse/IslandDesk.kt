package com.sentongoharuna.pulse
import android.graphics.Color

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.*
import android.provider.Settings
import android.view.*
import android.widget.*

internal fun Context.px15(dp:Int)=(resources.displayMetrics.density*dp+.5f).toInt()
internal fun Context.plate15(fill:Int,stroke:Int,r:Int)=GradientDrawable().apply {
    setColor(fill)
    setStroke(px15(1),stroke)
    cornerRadius=px15(r).toFloat()
    if(r>=10 && stroke!=0 && Color.alpha(fill)>185 && Glass93.on(this@plate15) &&
        androidx.core.graphics.ColorUtils.calculateLuminance(fill)<.15)
        Glass93.tint(this@plate15,this,r,stroke,opacity=Color.alpha(fill))
}
internal object IslandDesk {
    val names=listOf("Main","Live","TikTok","Status","Interview")
    fun name(p:DevelopUgandaCameraPage)=names[p.ordinal]
    fun open(c:Context,page:DevelopUgandaCameraPage=DevelopUgandaModeProfiles.selected(c).page,tab:Int=0){
        c.startActivity(intent(c,page,tab))
    }
    fun intent(c:Context,page:DevelopUgandaCameraPage,tab:Int)=
        Intent(c,CameraIslandActivity::class.java).putExtra("camera15",page.name).putExtra("tab15",tab)
    val optics=listOf("Battery","Storage","Heat","Clock","Cycle")
    val choices=linkedMapOf("animate" to "Pulse status light","readings" to "Battery, storage and heat",
        "motion16" to "Motion shortcut","tools" to "Extra tools","route" to "Review and delivery","drag" to "Drag by the top bar")
    fun page(c:Context)=DevelopUgandaCameraPage.entries.firstOrNull{it.name==WorkflowSetup.prefs(c).getString("is15.camera",null)}
        ?: DevelopUgandaModeProfiles.selected(c).page
    fun save(c:Context,p:DevelopUgandaCameraPage)=WorkflowSetup.prefs(c).edit().putString("is15.camera",p.name).apply()
}

/** Opening the system permission screen never starts the service. The operator explicitly starts it here. */
class CameraIslandActivity:Activity() {
    private val store by lazy{WorkflowSetup.prefs(this)}
    private lateinit var page:DevelopUgandaCameraPage
    private var tab=0
    private var shared=false
    private lateinit var root:LinearLayout
    private lateinit var scroll:ScrollView
    private lateinit var list:LinearLayout
    private var posted=false
    private var islandLevel=0
    private fun action(label:String,id:String,run:()->Unit)=WorkflowSetup.button(this,label,"is15_"+id,run).apply {
        minHeight=px15(48)
    }
    private fun label(s:String,accent:Int=SignalLights.ICE,sz:Int=14)=TextView(this).apply{
        text=s;setTextColor(accent);textSize=sz.toFloat()
        setPadding(px15(4),px15(8),px15(4),px15(7))
    }
    private fun group(parent:LinearLayout):LinearLayout {
        val container=LinearLayout(this).apply{
            orientation=LinearLayout.VERTICAL
            background=plate15(0xff101f30.toInt(),0xff3f576f.toInt(),18)
            setPadding(px15(12),px15(8),px15(12),px15(12))
        }
        parent.addView(container,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=px15(12)})
        return container
    }
    private fun tabs(names:List<String>,active:Int,prefix:String,change:(Int)->Unit)=LinearLayout(this).apply {
        gravity=Gravity.CENTER
        for((i,t) in names.withIndex()){
            val item=action(t,prefix+i){change(i)}.apply{
                isSelected=i==active
                setPadding(2,2,2,2)
                textSize=if(names.size>3)12f else 14f
                setTextColor(if(i==active)SignalLights.MINT else 0xffdaebfc.toInt())
                background=plate15(if(i==active)0xff183936.toInt() else 0xff122132.toInt(),
                    if(i==active)0xff60bfa6.toInt() else 0xff374a61.toInt(),13)
            }
            addView(item,LinearLayout.LayoutParams(0,-2,1f).apply{marginEnd=px15(3)})
        }
    }
    override fun onCreate(state:Bundle?){
        super.onCreate(state)
        page=DevelopUgandaCameraPage.entries.firstOrNull{it.name==(state?.getString("p") ?: intent.getStringExtra("camera15"))} ?: IslandDesk.page(this)
        tab=state?.getInt("t") ?: intent.getIntExtra("tab15",0)
        shared=state?.getBoolean("shared") ?: false
        root=LinearLayout(this).apply{
            orientation=LinearLayout.VERTICAL
            setBackgroundColor(0xff091421.toInt())
            setOnApplyWindowInsetsListener{v,insets->
                @Suppress("DEPRECATION")
                v.setPadding(px15(13)+insets.systemWindowInsetLeft,px15(8)+insets.systemWindowInsetTop,
                    px15(13)+insets.systemWindowInsetRight,insets.systemWindowInsetBottom)
                insets
            }
        }
        setContentView(root)
        islandPage()
        if(intent.getBooleanExtra("pick21",false)){intent.removeExtra("pick21");root.post{IslandMusic21.pick(this)}}
    }
    override fun onSaveInstanceState(out:Bundle){super.onSaveInstanceState(out);out.putString("p",page.name);out.putInt("t",tab);out.putBoolean("shared",shared)}
    override fun onResume(){
        super.onResume()
        if(tab==0 && ::list.isInitialized)render()
    }
    override fun onActivityResult(code:Int,result:Int,data:Intent?){
        super.onActivityResult(code,result,data)
        if(code==2107 && result==RESULT_OK && data!=null){IslandMusic21.result(this,data);render()}
    }
    private fun islandPage(){
        root.removeAllViews()
        val top=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL}
        top.addView(label("Camera Island",0xfff3f8ff.toInt(),23).apply{typeface=Typeface.DEFAULT_BOLD},LinearLayout.LayoutParams(0,-2,1f))
        top.addView(action("Done","close"){finish()})
        root.addView(top)
        root.addView(tabs(listOf("Island","Clarity","Shot path","Motion","Live UI"),tab,"tab"){tab=it;islandPage()})
        root.addView(tabs(IslandDesk.names,page.ordinal,"cam"){
            shared=false;page=DevelopUgandaCameraPage.entries[it];IslandDesk.save(this,page);islandPage()
        },LinearLayout.LayoutParams(-1,-2).apply{topMargin=px15(8);bottomMargin=px15(8)})
        scroll=ScrollView(this)
        root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        list=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
        scroll.addView(list)
        render()
        if(!posted && intent.getBooleanExtra("review15",false)){
            posted=true;intent.removeExtra("review15")
            root.post{if(!isFinishing && !isDestroyed)review()}
        }
    }
    private fun note(s:String)=label(s,0xffb4c9dc.toInt(),13)
    private fun render(){
        list.removeAllViews()
        val name=IslandDesk.name(page)
        when(tab){
            0->{
                val panel=group(list)
                val running=CameraIslandService.visible
                val granted=Settings.canDrawOverlays(this)
                panel.addView(label("Run above other apps   ·   "+when{!granted->"Permission needed";running->"Running";else->"Stopped"},
                    if(granted)SignalLights.MINT else SignalLights.GOLD,16))
                WorkflowSetup.toggle(this,panel,"Run above other apps   ·   "+if(granted)"Allowed" else "Permission needed",
                    "is15_overlay",{CameraIslandService.visible}){
                    if(it && granted)startFloatingIsland() else if(it)openOverlayPermission()
                    else stopService(Intent(this,CameraIslandService::class.java))
                    root.postDelayed({if(!isDestroyed)render()},500)
                }
                panel.addView(action("Android Settings   /   Appear on top","overlaySettings"){openOverlayPermission()})
                if(granted && !running)panel.addView(action("Start floating Island","startFloating"){startFloatingIsland();root.postDelayed({if(!isDestroyed)render()},500)})
                panel.addView(action("Test floating Island above another app","testFloating"){
                    if(!Settings.canDrawOverlays(this))openOverlayPermission()
                    else {startFloatingIsland();startActivity(Intent(Settings.ACTION_SETTINGS))}
                })
                val sample=SignalLights.read(this)
                val reading=label("●   DU    /    "+name.uppercase()+"      "+sample.power+"     "+sample.space,SignalLights.MINT,14)
                reading.setPadding(px15(15),px15(14),px15(15),px15(14))
                reading.gravity=Gravity.CENTER
                reading.typeface=Typeface.MONOSPACE
                reading.background=plate15(0xff050b13.toInt(),0xff44657a.toInt(),32)
                panel.addView(reading)
                panel.addView(action("Island control centre","centre26"){startActivity(IslandHub26.intent(this))})
                panel.addView(action("Notifications   /   "+IslandAlerts.title(this),"inbox25"){
                    startActivity(IslandAlerts.activity(this,if(IslandAlerts.on(this,"listen"))0 else 3))
                })
                panel.addView(action("Apps   /   Choose notification sources","apps25"){startActivity(IslandAlerts.activity(this,1))})
                panel.addView(action("Layout   /   "+CameraLayout21.names[CameraLayout21.level(this)],"layout21"){CameraLayout21.dialog(this){render()}})
                panel.addView(action("Cards throughout the app   /   "+if(InterfaceSkin.active(this).depth>0)"3D" else "Outline","cards21"){CameraLayout21.surfaceDialog(this){render()}})
                panel.addView(action("Live island   /   Viewfinder settings","live17"){tab=4;islandPage()})
                panel.addView(note("The viewfinder island works inside all five cameras without additional permissions."))
                panel.addView(note("Tap the floating bar to expand. Drag it by the header. Camera and microphone stay off until opened in the app."))
                panel.addView(action(when{running->"Stop Camera Island";granted->"Start above other apps";else->"Allow display over other apps"},"power"){
                    when{
                        CameraIslandService.visible->stopService(Intent(this,CameraIslandService::class.java))
                        !Settings.canDrawOverlays(this)->{
                            val overlay=Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+packageName))
                            if(runCatching{startActivity(overlay)}.isFailure)
                                runCatching{startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))}
                                    .onFailure{Toast.makeText(this,"Open Special app access in Settings",Toast.LENGTH_LONG).show()}
                        }
                        else->{
                            IslandDesk.save(this,page)
                            val service=Intent(this,CameraIslandService::class.java)
                            runCatching{if(Build.VERSION.SDK_INT>=26)startForegroundService(service) else startService(service)}
                                .onFailure{Toast.makeText(this,"Unable to start the floating panel",Toast.LENGTH_LONG).show()}
                        }
                    }
                    root.postDelayed({if(!isFinishing && !isDestroyed && tab==0)render()},450)
                }.apply{setTextColor(if(running)SignalLights.GOLD else SignalLights.MINT)})
                val levels=group(list)
                levels.addView(action("Island settings   /   "+listOf("Common","Advanced","Per camera")[islandLevel],"islandLevel"){
                    islandLevel=(islandLevel+1)%3;render()
                })
                when(islandLevel){
                    0->{
                        levels.addView(action("Placement   /   "+store.getString("is15.snap","TOP CENTRE"),"snap"){
                            val choices=arrayOf("TOP CENTRE","TOP LEFT","TOP RIGHT","FREE")
                            val next=(choices.indexOf(store.getString("is15.snap","TOP CENTRE"))+1)%choices.size
                            store.edit().putString("is15.snap",choices[next]).apply();render()
                        })
                        levels.addView(action("Size   /   "+store.getString("is15.size","STANDARD"),"size"){
                            val choices=arrayOf("COMPACT","STANDARD","EXPANDED")
                            val next=(choices.indexOf(store.getString("is15.size","STANDARD"))+1)%choices.size
                            store.edit().putString("is15.size",choices[next]).apply();render()
                        })
                        WorkflowSetup.toggle(this,levels,"Hide names and message text","is15_privacy",{store.getBoolean("is15.privacy",true)}){
                            store.edit().putBoolean("is15.privacy",it).apply();render()
                        }
                        WorkflowSetup.toggle(this,levels,"Music movement without playback buttons","is15_musicVisual",{store.getBoolean("is15.musicVisual",false)}){
                            store.edit().putBoolean("is15.musicVisual",it).apply();render()
                        }
                    }
                    1->{
                        levels.addView(action("Notification sources and quiet modes","sources"){startActivity(IslandAlerts.activity(this,1))})
                        levels.addView(action("Signal and music display","display"){startActivity(IslandAlerts.activity(this,2))})
                    }
                    else->{
                        levels.addView(action("Settings for "+name,"perCamera"){tab=4;shared=false;islandPage()})
                    }
                }
                val player=group(list)
                IslandMusic21.controls(this,player,{IslandMusic21.pick(this)},{render()})
                val options=group(list)
                options.addView(label("Display",SignalLights.ICE,16))
                val metric=store.getInt("is15.metric",4).coerceIn(IslandDesk.optics.indices)
                options.addView(action("Compact reading   ·   "+IslandDesk.optics[metric],"metric"){
                    store.edit().putInt("is15.metric",(metric+1)%IslandDesk.optics.size).apply();render()
                })
                options.addView(action("Move to top centre","resetPosition"){
                    store.edit().putString("is15.snap","TOP CENTRE")
                        .remove("is15.folded.x").remove("is15.folded.y")
                        .remove("is15.unfolded.x").remove("is15.unfolded.y")
                        .putLong("is15.reset",SystemClock.elapsedRealtime()).apply()
                })
                for((id,title) in IslandDesk.choices)WorkflowSetup.toggle(this,options,title,"is15_"+id,{store.getBoolean("is15."+id,true)}){
                    store.edit().putBoolean("is15."+id,it).apply()
                }
                options.addView(action("Widget keys and 3D lights","widget21"){
                    val body=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
                    fun redraw(){body.removeAllViews();WidgetTools21.controls(this,body){redraw()}}
                    redraw()
                    android.app.AlertDialog.Builder(this).setTitle("Home widgets").setView(ScrollView(this).apply{addView(body)}).setPositiveButton("Done",null).show()
                })
                options.addView(action("Widget lights and readings","widgets"){ModeFaces.setup(this,false){}})
                options.addView(action("Restore island defaults","reset"){
                    IslandMusic21.replace(this,emptyList())
                    store.edit().apply{store.all.keys.filter{it.startsWith("is15.")}.forEach{remove(it)};putLong("is15.reset",SystemClock.elapsedRealtime())}.apply()
                    render()
                })
            }
            1->{
                val box=group(list)
                box.addView(label(name+"   /   Capture defaults",SignalLights.MINT,17))
                box.addView(action("Motion   /   Shutter and focus","motion16"){tab=3;islandPage()})
                box.addView(note("Applies on next open. Pro, manual and saved lens settings take priority."))
                for((id,title) in ClearBase.labels){
                    val key=ClearBase.key(page,id)
                    WorkflowSetup.toggle(this,box,title,"is15_"+id,{store.getBoolean(key,true)}){
                        store.edit().putBoolean(key,it).apply()
                    }
                }
                box.addView(note("Exposure and white balance hold during recording. Unsupported settings use the camera’s available controls."))
                box.addView(action("Open "+name+" video","shoot"){startActivity(ModeManager.intent(this,page,ShootMode.VIDEO))})
                val other=group(list)
                other.addView(action("Detail loupe and recording quality","detail"){Clarity.launch(this,page)})
                other.addView(action("Review camera readings","report"){VideoReport.show(this,page)})
                other.addView(action("Restore "+name+" capture defaults","restore"){
                    StreetDetail.restore(this,page)
                    store.edit().apply{ClearBase.labels.keys.forEach{remove(ClearBase.key(page,it))}}.apply()
                    render()
                })
            }
            4->islandOptions(this,if(shared)null else page,{group(list)}){shared=!shared;islandPage()}
            3->motionDesk(name)
            else->{
                val restrict="c15.restrict."+page
                val comparison="c15.compare."+page
                val original="c15.original."+page
                val photo="c15.still."+page
                val block=group(list)
                block.addView(action("Home   /   Live island switches","path17"){tab=4;islandPage()})
                fun step(n:Int,title:String,flag:String,key:String,default:Boolean,job:()->Unit) {
                    block.addView(action("0"+n+"     "+title,"step"+n,job).apply{gravity=Gravity.START or Gravity.CENTER_VERTICAL})
                    WorkflowSetup.toggle(this,block,flag,"is15_option"+n,{store.getBoolean(key,default)}){
                        store.edit().putBoolean(key,it).apply()
                    }
                }
                step(1,"Prepare   /   "+name,"Preserve texture",ClearBase.key(page,"texture"),true){tab=1;islandPage()}
                step(2,"Shoot   /   "+name,"Start in photo mode",photo,false){
                    startActivity(ModeManager.intent(this,page,if(store.getBoolean(photo,false))ShootMode.PHOTO else ShootMode.VIDEO))
                }
                step(3,"Direct   /   Camera tools","Inspect detail during Review",comparison,true){CameraSwitches(this,page).show(this)}
                step(4,"Review   /   Takes","Only "+name+" takes",restrict,true){review()}
                step(5,"Deliver   /   Output","Use original video",original,true){
                    if(store.getBoolean(original,true))VideoReport.show(this,page)
                    else startActivity(Intent(this,DevelopUgandaDeliveryQueueActivity::class.java))
                }
                block.addView(note("Share original sends the saved video without re-encoding. Clarity edits save a separate copy."))
                block.addView(action("Inspect saved frames","cuts"){inspect()})
                block.addView(action("Full shot path","path"){StudioPath.show(this,CameraSwitches(this,page)) {}})
            }
        }
    }
    private fun openOverlayPermission(){
        val screen=Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+packageName))
        if(runCatching{startActivity(screen)}.isFailure)
            runCatching{startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))}
                .onFailure{Toast.makeText(this,"Open Special app access in Android Settings",Toast.LENGTH_LONG).show()}
    }
    private fun startFloatingIsland(){
        if(!Settings.canDrawOverlays(this)){openOverlayPermission();return}
        IslandDesk.save(this,page)
        val service=Intent(this,CameraIslandService::class.java)
        runCatching{if(Build.VERSION.SDK_INT>=26)startForegroundService(service) else startService(service)}
            .onFailure{Toast.makeText(this,"Unable to start the floating Island",Toast.LENGTH_LONG).show()}
    }
    private fun inspect(){
        val clip=VideoReport.lastUri(this,page)
        if(clip==null)Toast.makeText(this,"Record a video in "+IslandDesk.name(page)+" first",Toast.LENGTH_SHORT).show()
        else FrameDetail.show(this,page,clip)
    }
    private fun motionDesk(name:String){
        val d=StreetDetail.read(this,page)
        val inherited=ClearBase.read(this,page)
        fun key(id:String)=StreetDetail.key(page,id)
        fun toggle(box:LinearLayout,id:String,name:String,default:Boolean=true){
            WorkflowSetup.toggle(this,box,name,"is15_motion_"+id,{store.getBoolean(key(id),default)}){
                store.edit().putBoolean(key(id),it).apply()
                render()
            }
        }
        fun cycle(box:LinearLayout,id:String,name:String,next:Int){
            box.addView(action(name,"motion_"+id){store.edit().putInt(key(id),next).apply();render()})
        }
        val capture=group(list)
        capture.addView(label(name+"   /   Daylight video",SignalLights.MINT,18))
        if(!inherited.motion){
            capture.addView(action("Enable movement control in Clarity","parent"){tab=1;islandPage()})
        } else {
            toggle(capture,"daylight","Faster shutter for moving subjects")
            if(d.daylight){
                cycle(capture,"speed","Daylight target    ·    1/"+d.ordinary+" s",(d.speed+1)%3)
                toggle(capture,"pan","Faster start during a pan")
                if(d.pan)capture.addView(note("Pan target    ·    1/"+d.moving+" s when movement is detected at Record."))
                toggle(capture,"guard","Limit extra noise")
                if(d.guard)cycle(capture,"ceiling","Extra speed up to ISO "+d.budget,(d.ceiling+1)%3)
            }
        }
        capture.addView(note("4K prepares for movement from the start. HD and Full HD keep exposure locked unless you are panning at Record. Light and saved lens settings can limit speed. If lights flicker, turn off the faster shutter."))
        val focus=group(list)
        focus.addView(label("Focus and texture",SignalLights.ICE,16))
        if(inherited.texture)toggle(focus,"weave","Less smoothing at ISO 320 or below")
        else focus.addView(action("Enable fine texture in Clarity","parentTexture"){tab=1;islandPage()})
        if(inherited.settle){
            toggle(focus,"retry","Retry repeated focus misses once")
            if(d.retry)cycle(focus,"size","Centre focus area    ·    "+d.spot+"%",(d.size+1)%3)
        }else focus.addView(action("Enable focus settling in Clarity","parentAf"){tab=1;islandPage()})
        focus.addView(note("Uses continuous video autofocus. Manual focus, tracking and focus locks take priority."))
        focus.addView(action("Open "+name+" video","record16"){startActivity(ModeManager.intent(this,page,ShootMode.VIDEO))})
        val check=group(list)
        check.addView(label("Review   /   Saved video",SignalLights.MINT,16))
        toggle(check,"five","Five samples instead of three")
        toggle(check,"wide","Compare left, centre and right",false)
        toggle(check,"marks","Mark strong edges in the crops",false)
        check.addView(action("Inspect last "+name+" video","inspect16"){inspect()})
        check.addView(action("Measured shutter and ISO","report16"){VideoReport.show(this,page)})
        check.addView(action("Restore "+name+" motion and review defaults","reset16"){
            StreetDetail.restore(this,page);render();scroll.scrollTo(0,0)
        })
    }
    private fun review(){
        ReviewSource.open(this,if(store.getBoolean("c15.restrict."+page,true))page else null,inspectClarity=store.getBoolean("c15.compare."+page,true))
    }
}
