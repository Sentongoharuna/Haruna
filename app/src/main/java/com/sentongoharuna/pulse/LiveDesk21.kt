package com.sentongoharuna.pulse

import android.graphics.*
import android.view.*
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.camera.view.PreviewView
import java.util.Locale
import kotlin.math.*

/** The sheet is a sibling of the live preview. Moving a dial uses the bound camera's controller. */
internal class LiveDesk21(private val e:Engine20,private val command:(String)->Unit,private val idle:()->Boolean){
    private val a=e.a
    private val p=e.p
    private val root=e.host
    private val prefs=e.prefs
    private val level get()=CameraLayout21.level(a)
    private val names=CameraLayout21.names
    private val accent get()=InterfaceSkin.active(a).accent
    private fun picture23()=PicturePanel23(e,body,idle,::go){
        if(box.parent!=null){
            val y=scroll.scrollY;render();scroll.post{scroll.scrollTo(0,y)}
        }
    }
    private val dial get()=a.window.decorView.findViewWithTag<ShootingDial>("m4_console")
    private val rules=IslandOptions(prefs,p)
    private val box=column().apply{tag="live21_sheet";isClickable=true}
    val open63 get()=box.parent!=null
    private val body=column()
    private val scroll=ScrollView(a).apply{addView(body);isScrollbarFadingEnabled=false}
    private val hidden=mutableSetOf<View>()
    private val trail=mutableListOf<String>()
    private var page="Controls"
    private var side=false
    private var coach23:View?=null
    private val back=object:OnBackPressedCallback(false){
        override fun handleOnBackPressed(){up()}
    }
    init{(a as? ComponentActivity)?.let{it.onBackPressedDispatcher.addCallback(it,back)}}
    private fun dp(x:Int)=e.dp(x)
    private fun column()=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL}
    private fun row(parent:LinearLayout=body)=LinearLayout(a).also{it.gravity=Gravity.CENTER_VERTICAL;parent.addView(it,-1,-2)}
    private fun label(s:String,sz:Float=14f,tint:Int=Color.WHITE)=TextView(a).apply{
        text=s;textSize=sz;setTextColor(tint);setPadding(dp(7),dp(6),dp(7),dp(6))
    }
    private fun key(r:LinearLayout,s:String,id:String,on:Boolean=false,w:Float=1f,run:()->Unit){
        r.addView(label(s,14f,if(on)accent else Color.WHITE).apply{
            tag="live21_"+id;gravity=Gravity.CENTER;minimumHeight=dp(46)
            isFocusable=true;isSelected=on;background=CameraLayout21.face(a,on)
            setOnClickListener{WorkflowTouch.action(it);run()}
        },LinearLayout.LayoutParams(0,-2,w).apply{setMargins(dp(2),dp(2),dp(2),dp(2))})
    }
    private fun note(s:String){body.addView(label(s,13f,0xffcbdaec.toInt()))}
    private fun tell(s:String){Toast.makeText(a,s,Toast.LENGTH_SHORT).show()}
    private fun ready(f:()->Unit){if(idle())f() else tell("Finish this take before changing the camera")}
    private fun go(next:String){trail.add(page);page=next;render()}
    private fun up(){if(trail.isEmpty())close() else{page=trail.removeAt(trail.lastIndex);render()}}
    private fun notifications(){
        key(row(),"Island   /   Control centre","centre26"){ready{
            close()
            val button=a.window.decorView.findViewWithTag<View>("is17_key_centre26")
            if(button!=null)button.performClick() else a.startActivity(IslandHub26.intent(a))
        }}
        val keys=row()
        key(keys,"Inbox","inbox25"){ready{close();a.startActivity(IslandAlerts.activity(a))}}
        key(keys,"Apps","apps25"){ready{close();a.startActivity(IslandAlerts.activity(a,1))}}
        key(keys,"Display","display25"){ready{close();a.startActivity(IslandAlerts.activity(a,2))}}
    }
    private fun branch(vararg pages:String){
        for(items in pages.asList().chunked(2)){
            val bar=row()
            for(name in items)key(bar,name+"   ▾","go"+name){go(name)}
        }
    }
    private fun toggle(title:String,id:String,read:()->Boolean,write:(Boolean)->Unit){
        val on=read()
        key(row(),title+"     "+if(on)"ON" else "OFF",id,on){
            val y=scroll.scrollY;write(!on);render();scroll.post{scroll.scrollTo(0,y)}
        }
    }
    fun tidy(){
        if(a.isDestroyed)return
        val simple=level==0 && !e.mode().motion
        if(!simple && hidden.isNotEmpty()){
            a.window.decorView.findViewWithTag<View>("develop_uganda_v235_live_grade_panel")?.let{
                if(it.visibility==View.INVISIBLE)it.visibility=View.VISIBLE
            }
            for(v in hidden)if(v.visibility==View.INVISIBLE)v.visibility=View.VISIBLE
            hidden.clear()
        }
        if(simple){
            for(id in listOf("camera_mode_settings","v287_main_q_button","develop_uganda_v235_live_grade_panel",
                "studio_exposure_monitor","main_aperture_picker","main_aperture_value","m4_monitor")){
                val v=a.window.decorView.findViewWithTag<View>(id) ?:continue
                if(v.visibility==View.VISIBLE){v.visibility=View.INVISIBLE;hidden.add(v)}
            }
        }
    }
    fun flip(){close();command("Switch lens")}
    fun show(name:String="Controls"){
        if(e.working){tell("Camera Engine is processing a file");return}
        e.collapse()
        if(e.visible)e.close()
        trail.clear();if(name!="Controls")trail.add("Controls")
        page=name;render()
    }
    fun close(){
        back.isEnabled=false;root.removeView(box)
        coach23?.let{if(it.visibility==View.INVISIBLE)it.visibility=View.VISIBLE}
        coach23=null
    }
    fun detach(){close();back.remove();hidden.clear()}
    private fun render(){
        box.removeAllViews();body.removeAllViews()
        val wide=a.resources.configuration.screenWidthDp>=600
        box.setPadding(dp(7),dp(6),dp(7),dp(7))
        val hardware=page in setOf("Picture","Copy","Dials","Touch","Check")
        val shape=when(level){0->28;1->19;else->12}
        val fill=when(level){0->0xf10a1d28.toInt();1->0xf10c1a24.toInt();else->0xf108121d.toInt()}
        val metal=InterfaceSkin.active(a).instrument30
        box.background=if(metal==null)a.plate15(fill,0xff5c7489.toInt(),shape)
            else a.plate15(metal.tones[0],metal.tones[4],metal.radius)
        val bar=row(box)
        key(bar,if(trail.isEmpty())names[level]+" ▾" else "‹  "+page,"back",true,2f){
            if(trail.isEmpty())go("Layout") else up()
        }
        key(bar,if(side)"Move ↓" else "Move ↑","move"){side=!side;render()}
        key(bar,"Close","close"){close()}
        box.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        val h=root.height.takeIf{it>0} ?:a.resources.displayMetrics.heightPixels
        val gravity=(if(side)Gravity.TOP else Gravity.BOTTOM) or (if(wide && side)Gravity.START else Gravity.END)
        val lp=FrameLayout.LayoutParams(if(wide)dp(if(level==2 && hardware)416 else 365) else -1,
            (h*(if(wide).79 else if(hardware)when(level){0->.61;1->.57;else->.64} else if(level==0).42 else .50)).toInt(),gravity).apply{
            setMargins(dp(8),dp(28),dp(8),dp(12))
        }
        if(box.parent==null)root.addView(box,lp) else box.layoutParams=lp
        a.window.decorView.findViewWithTag<View>("du.live.coach")?.let{
            if(it.visibility==View.VISIBLE){coach23=it;it.visibility=View.INVISIBLE}
        }
        box.bringToFront();back.isEnabled=true
        val sensor=a.exposureEngine()
        if(page=="Controls" || page=="Layout")
            key(row(),"UI skins   /   "+(InterfaceSkin.active(a).instrument30?.title ?: "Choose"),"skins30"){
                ready{close();root.findViewWithTag<LiveIsland>("is17_layer")?.openSkins30()}
            }
        if(page=="Controls" && a is DevelopUgandaCameraActivity && Detail28.supports(p))
            key(row(),"Vivid Detail","detail28"){close();DetailDesk28(a).show()}
        if(page=="Controls" && a is DevelopUgandaCameraActivity)
            a.mainVision101()?.let{v->key(row(),"Main   /   Detail & focus","vision101"){close();v.show()}}
        if(page=="Controls" && p==DevelopUgandaCameraPage.INTERVIEW)
            key(row(),"Interview Intelligence","interview27"){close();(a as? DevelopUgandaCameraActivity)?.readings27?.show()}
        when(page){
            "Picture"->picture23().build()
            "Copy"->picture23().corrections()
            "Check"->{
                note("Live checks  /  "+IslandDesk.name(p))
                for(i in listOf(85,86,87,88,94,95,97,98,99,100)){
                    val r=row()
                    key(r,EngineIndex.name(i),"check"+i,false,3.5f){e.show(i)}
                    key(r,if(e.on(i))"ON" else "OFF","toggle"+i,e.on(i)){
                        val y=scroll.scrollY
                        prefs.edit().putBoolean(Studio19.key(a,p,"on"+i),!e.on(i)).apply()
                        render();scroll.post{scroll.scrollTo(0,y)}
                    }
                }
            }
            "Touch"->{
                note("Button response   /   "+IslandDesk.name(p))
                for((id,title) in listOf("haptic" to "Touch feedback","motion" to "Spring motion","patterns" to "Event patterns")){
                    toggle(title,id,{rules.on(id)}){rules.choose(id,it)}
                }
                for((id,title,values) in listOf(
                    Triple("feedback","Haptic",listOf("Click","Tick","Firm")),
                    Triple("spring","Return",listOf("Soft","Direct","Elastic")),
                    Triple("speed","Speed",listOf("Normal","Quick","Slow")))){
                    key(row(),title+"    /    "+values[rules.index(id,3)],id){
                        rules.advance(id,3);render()
                    }
                }
                key(row(),"Try touch feedback","try"){
                    tell("Feedback tested")
                }
                note("System vibration, reduced motion and app feedback settings still apply.")
            }
            "Controls"->{
                val entry=row()
                key(entry,"3D picture","picture",true,1.7f){go("Picture")}
                key(entry,"Touch","touch"){go("Touch")}
                val first=row()
                key(first,"Layout","layout"){go("Layout")}
                key(first,"Modes","modes"){go("Modes")}
                key(first,"Flip","flip"){flip()}
                if(level==0){
                    notifications()
                    branch("Zoom","Light")
                    key(row(),"My camera path","goWorkflow"){go("Workflow")}
                    key(row(),"See last photo or video","last"){close();command("Review")}
                    key(row(),"Check brightness","easy22"){e.show(85)}
                }else{
                    if(level==2)branch("Dials","Optics")
                    key(row(),"Clarity     /     81–100","clarity22"){e.stage=0;e.show(-22)}
                    branch("Zoom","Light","Focus","Colour","Framing","Detail","Workflow","Island","Music","Widgets")
                    key(row(),"Camera Engine     /     41–80","engine"){e.show(0)}
                    key(row(),"All capture settings","capture"){press("m4_controls")}
                }
            }
            "Layout"->{
                for((i,name)in names.withIndex()){
                    key(row(),name+"     "+if(i==level)"ON" else "OFF","level"+i,i==level){
                        CameraLayout21.choose(a,i);close()
                    }
                    note(CameraLayout21.captions[i])
                }
                val r=row()
                val raised=InterfaceSkin.active(a).depth>0
                key(r,"Outline","flat",!raised){CameraLayout21.finish(a,false);render()}
                key(r,"Raised 3D","raised",raised){CameraLayout21.finish(a,true);render()}
                note("The card style follows you through the app. Layout changes keep the active shot.")
            }
            "Modes"->{
                val wheel=dial
                if(wheel!=null)key(row(),"Scanner","modeSCANNER"){ready{close();wheel.openScanner()}}
                val choices=wheel?.choices21().orEmpty().filter{level==2 || !it.expert && (level>0 || !it.pro && !it.motion)}
                for(group in choices.chunked(2)){
                    val r=row()
                    for(m in group)key(r,m.title,"mode"+m.name,m==e.mode()){ready{close();wheel?.select21(m)}}
                }
                if(choices.isEmpty())note("This camera has a fixed capture mode.")
            }
            "Zoom"->zoom(level==2)
            "Light"->{
                ev(false)
                val cam=e.camera()
                if(cam!=null && cam.cameraInfo.hasFlashUnit())toggle("Torch","lamp",{cam.cameraInfo.torchState.value==1}){
                    cam.cameraControl.enableTorch(it).addListener({if(box.parent!=null && page=="Light")render()},androidx.core.content.ContextCompat.getMainExecutor(a))
                }
                if(sensor!=null && level>0){
                    toggle("Exposure lock","hold",{sensor.wantAe}){ready{sensor.choose(it,sensor.wantWb)}}
                    toggle("White balance lock","white",{sensor.wantWb}){ready{sensor.whiteBalance(it)}}
                    if(level==2)branch("Dials","Optics")
                    key(row(),"Clarity     /     81–100","clarity22"){e.stage=0;e.show(-22)}
                }
                val attrs=a.window.attributes
                slider("Screen only","screen",0,100,if(attrs.screenBrightness<0)0 else (attrs.screenBrightness*100).toInt(),false,{if(it==0)"System" else "$it%"}){
                    val win=a.window.attributes;win.screenBrightness=if(it==0)-1f else it/100f;a.window.attributes=win
                }
            }
            "Dials"->{
                key(row(),"3D picture controls","pictures"){go("Picture")}
                note("Drag a dial up or right to increase. Drag left to reduce. Tap − or + for a single step.")
                zoom(true);manual();ev(true)
            }
            "Focus","Optics","Colour"->{
                if(page=="Focus" && sensor!=null){
                    val pin=sensor.pinned
                    key(row(),if(pin)"Resume autofocus" else "Hold current focus","focus",pin){ready{
                        if(!(if(pin)sensor.resumeFocus() else sensor.holdFocus()))tell("Wait for a stable focus reading")
                        render()
                    }}
                    key(row(),"Track a point in the picture","track"){close();e.pickSubject()}
                }
                if(page=="Colour"){
                    key(row(),"LUT and colour controls","lut"){press("develop_uganda_v235_live_grade_panel")}
                    if(sensor!=null)toggle("White balance lock","white",{sensor.wantWb}){ready{sensor.whiteBalance(it)}}
                }
                if(page=="Optics" || page=="Focus" || page=="Colour"){
                    val kit=sensor?.tools
                    if(kit!=null && sensor!=null && idle()){
                        kit.addPanel(body,live={if(idle())sensor.previewOptics()}){
                            root.findViewWithTag<ModeMonitor>("m4_monitor")?.refresh()
                        }
                    }else if(!idle())note("Focus and colour settings are held while recording.")
                    else {note("Choose a Pro or Expert capture mode for lens-specific focus, white balance and scopes.");branch("Modes")}
                }
            }
            "Framing"->{
                (e.preview as? PreviewView)?.let{FinderFraming.add(a,p,it,body)}
                if(level==2)branch("Optics")
                key(row(),"Crop quality","crop"){e.show(42)}
            }
            "Detail"->{
                val d=sensor?.detail
                if(d!=null && sensor!=null){
                    if(d.canTuneTexture)toggle("Fine texture","texture",{d.fine}){if(!sensor.setDetail(texture=it))tell("Texture is fixed by the current mode")}
                    if(d.canTuneEdge)toggle("Edge sharpening","edge",{d.sharpening}){if(!sensor.setDetail(edge=it))tell("Sharpening is fixed by the current mode")}
                    key(row(),"Restore lens defaults","defaults"){sensor.setDetail(reset=true);render()}
                }
                for(i in listOf(45,46,49,59,60,61))key(row(),EngineIndex.name(i),"engine"+i){e.show(i)}
            }
            "Workflow"->{
                val titles=listOf("Choose layout","Check light","Turn dials","Match scene","Check take")
                for((i,name) in EngineIndex.stages.withIndex()){
                    val r=row()
                    key(r,"0"+(i+1)+"   "+name,"go"+name,true,1.2f){go(name)}
                    key(r,titles[i],"fast23"+i){when(i){
                        0->go("Layout");1->go("Check");2->go("Picture");3->e.show(93);else->e.show(97)
                    }}
                }
            }
            in EngineIndex.stages->{
                val stage=EngineIndex.stages.indexOf(page)
                when(stage){
                    0->branch("Layout","Touch")
                    1->branch("Check","Light")
                    2->key(row(),"3D picture and capture","stagePicture",true){go("Picture")}
                    3->{
                        val row=row()
                        for((i,title) in listOf("Light","Detail","Colour").withIndex())key(row,title,"match"+i){e.show(93+i)}
                    }
                    4->{
                        val r=row()
                        key(r,"Save a copy","save23"){go("Copy")}
                        key(r,"Timing","timing23"){e.show(97)}
                    }
                }
                branch("Engine · "+page,"Studio · "+page,"Island · "+page)
                key(row(),"Clarity   /   "+page,"clarityStage"+stage){e.stage=stage;e.show(-22)}
                if(stage==0)branch("Music","Widgets")
                if(stage==2)branch("Light","Zoom","Focus","Detail")
                if(stage==4)key(row(),"Open latest take","last"){close();command("Review")}
            }
            "Island"->{
                notifications()
                branch(*IslandOptions.stages.keys.map{"Island · "+it}.toTypedArray())
                branch("Pins","Layout")
                key(row(),"Restore shared Island settings","reset"){rules.restore();render()}
            }
            "Pins"->{
                val choices=listOf("Status","Zoom","Battery","Focus","Storage","Detail","Audio","Off")
                toggle("Pinned readings","pinOn",{Studio19.on(a,p,6)}){prefs.edit().putBoolean(Studio19.key(a,p,"on6"),it).apply()}
                for(i in 0..2){
                    val v=Studio19.get(a,p,"pin"+i,listOf("Status","Zoom","Battery")[i])
                    key(row(),"Reading "+(i+1)+"   /   "+v,"pin"+i){
                        Studio19.put(a,p,"pin"+i,choices[(choices.indexOf(v)+1)%choices.size]);render()
                    }
                }
            }
            "Music","Widgets"->{
                if(page=="Music")IslandMusic21.controls(a,body,{ready{IslandDesk.open(a,p)}},{render()})
                else WidgetTools21.controls(a,body){render()}
            }
            else->catalogue()
        }
        scroll.post{scroll.scrollTo(0,0)}
    }
    private fun press(id:String){
        ready{
            val v=a.window.decorView.findViewWithTag<View>(id)
            if(v!=null && v.isEnabled && v.isClickable){close();v.performClick()}else tell("Unavailable in this camera")
        }
    }
    private fun catalogue(){
        val name=page.substringAfter(" · ")
        when{
            page.startsWith("Engine")->{
                val group=EngineIndex.stages.indexOf(name)
                for(i in EngineIndex.groups[group])key(row(),i.toString()+"   "+EngineIndex.name(i)+"    "+if(e.on(i))"ON" else "OFF","engine"+i,e.on(i)){e.show(i)}
            }
            page.startsWith("Island")->{
                val stages=if(name=="Review")listOf(name,"Deliver")else listOf(name)
                for(stage in stages)for((id,title)in IslandOptions.stages[stage].orEmpty()){
                    if(id=="enabled")continue
                    toggle(title,"flag"+id,{rules.on(id)}){rules.choose(id,it)}
                }
            }
            else->{
                note("Tap ON or OFF to change this camera. The title opens the full tool.")
                for(i in 1..40){
                    val stage=when(i){in 1..5->"Home";in 12..18->"Prepare";else->Studio19.stage(i).replace("Deliver","Review")}
                    if(name!=stage)continue
                    val bar=row()
                    val k=Studio19.key(a,p,"on"+i)
                    val on=Studio19.on(a,p,i)
                    key(bar,"$i   "+Studio19.title(i),"tool"+i,false,2.8f){ready{Studio19.open(a,p,i)}}
                    key(bar,if(on)"ON" else "OFF","tag"+i,on){
                        val y=scroll.scrollY;prefs.edit().putBoolean(k,!on).apply();render();scroll.post{scroll.scrollTo(0,y)}
                    }
                    key(bar,"↺","restore"+i){prefs.edit().remove(k).apply();render()}
                }
            }
        }
    }
    private fun zoom(knob:Boolean){
        val camera=e.camera()
        val z=camera?.cameraInfo?.zoomState?.value
        if(camera==null || z==null || z.maxZoomRatio<=z.minZoomRatio){note("Zoom unavailable in the current session");return}
        val low=(z.minZoomRatio*100).roundToInt()
        val high=(z.maxZoomRatio*100).roundToInt()
        if(high<=low || low<1)return
        val span=ln(high.toDouble()/low)
        fun ratio(i:Int)=(low*exp(span*i/240)/100).toFloat().coerceIn(z.minZoomRatio,z.maxZoomRatio)
        slider("Zoom","zoom",0,240,(ln(z.zoomRatio*100.0/low)*240/span).roundToInt(),knob,{String.format(Locale.US,"%.2f×",ratio(it))}){
            if(e.camera()===camera)camera.cameraControl.setZoomRatio(ratio(it))
        }
        val r=row()
        for(x in listOf(z.minZoomRatio,1f,2f,3f,5f).distinct().filter{it<=z.maxZoomRatio && it>=z.minZoomRatio}){
            key(r,x.toString()+"×","zoom"+x){
                if(e.camera()===camera)camera.cameraControl.setZoomRatio(x).addListener({
                    if(box.parent!=null)render()
                },androidx.core.content.ContextCompat.getMainExecutor(a))
            }
        }
    }
    private fun ev(knob:Boolean){
        val s=a.exposureEngine()
        val caps=s?.limits
        val range=caps?.ev
        if(range==null || caps==null || s==null || !s.canSetEv || !idle()){
            note("Exposure compensation needs an idle, metered lens. Manual exposure uses ISO and shutter.")
            if(s!=null && idle() && s.manual)key(row(),"Return to metered exposure","auto"){s.choose(false,s.wantWb);render()}
            return
        }
        slider("Exposure","ev",range.lower,range.upper,s.ev,knob,{String.format(Locale.US,"%+.2f EV",it*caps.step)}){
            if(idle() && a.exposureEngine()===s)s.setEv(it)
        }
    }
    private fun manual(){
        val s=a.exposureEngine() ?:return
        val caps=s.limits ?:return
        val range=caps.iso;val times=caps.shutter
        if(!caps.manual || range==null || times==null || !idle()){note("ISO and shutter require an idle manual-capable lens.");return}
        val frame=s.fresh
        val saved=s.tools?.manual(caps,s.framePeriod)
        var iso=range.clamp(saved?.iso ?: frame?.iso ?: 100)
        val maxTime=min(times.upper,if(e.mode().still)caps.maxFrame ?: times.upper else s.framePeriod)
        val minTime=times.lower.coerceAtLeast(1L)
        if(maxTime<=minTime)return
        var ns=(saved?.shutter ?: frame?.shutter ?: 16_666_667L).coerceIn(minTime,maxTime)
        fun apply(){
            if(!idle() || a.exposureEngine()!==s)return
            SensorSetting.fit(caps,iso,ns,s.framePeriod,e.mode().still)?.let{s.manual(it)}
        }
        val span=ln(maxTime.toDouble()/minTime)
        fun time(i:Int)=(minTime*exp(span*i/360)).roundToLong().coerceIn(minTime,maxTime)
        slider("ISO","iso",range.lower,range.upper,iso,true,{it.toString()}){iso=it;apply()}
        slider("Shutter","shutter",0,360,(ln(ns.toDouble()/minTime)*360/span).roundToInt(),true,{
            if(time(it)>=1_000_000_000L)String.format(Locale.US,"%.2f s",time(it)/1e9)
            else "1/"+(1e9/time(it)).roundToInt()+" s"
        }){ns=time(it);apply()}
        key(row(),"Meter again   /   leave manual","meter"){ready{s.choose(false,s.wantWb);render()}}
    }
    private fun slider(title:String,id:String,low:Int,high:Int,initial:Int,knob:Boolean,format:(Int)->String,change:(Int)->Unit){
        if(high<=low)return
        val r=row()
        val bar=SeekBar(a).apply{tag="live21_"+id;max=high-low;progress=initial.coerceIn(low,high)-low;contentDescription=title;minimumHeight=dp(44)}
        val copy=column()
        val text=label(title+"    "+format(low+bar.progress),15f,accent)
        var display23:PictureDial23?=null
        fun set(v:Int){
            val n=v.coerceIn(0,high-low)
            if(bar.progress!=n){bar.progress=n;display23?.sync(n);change(low+n)}
        }
        val wheel=if(knob)PictureDial23(a,title,bar.max,bar.progress,accent,{format(it+low)},true,{}){
            set(it);true
        }.apply{tag="live23_dial_"+id} else null
        display23=wheel
        if(wheel!=null)r.addView(wheel,LinearLayout.LayoutParams(dp(78),dp(78)))
        r.addView(copy,LinearLayout.LayoutParams(0,-2,1f))
        copy.addView(text);val track=row(copy)
        if(knob)key(track,"−","minus"+id){set(bar.progress-1)}
        track.addView(bar,LinearLayout.LayoutParams(0,-2,if(knob)3.7f else 1f))
        if(knob)key(track,"+","plus"+id){set(bar.progress+1)}
        bar.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
            override fun onStartTrackingTouch(v:SeekBar){}
            override fun onStopTrackingTouch(v:SeekBar){}
            override fun onProgressChanged(v:SeekBar,x:Int,user:Boolean){
                text.text=title+"    "+format(low+x);if(user)wheel?.sync(x) else wheel?.invalidate()
                if(user)change(low+x)
            }
        })
    }
}
