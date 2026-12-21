package com.sentongoharuna.pulse

import android.animation.ValueAnimator
import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Rect
import android.graphics.Typeface
import android.os.SystemClock
import android.view.*
import android.view.animation.OvershootInterpolator
import android.widget.*
import androidx.camera.core.Camera
import java.util.Locale
import kotlin.math.*

/** Sibling of the preview. Only the pill, bubble and open panel consume touches. */
internal class LiveIsland private constructor(
    private val a:Activity,private val page:DevelopUgandaCameraPage,private val host:FrameLayout,
    private val deck:View,private val preview:View,private val camera:()->Camera?,private val busy:()->Boolean,private val mode:()->ShootMode
):FrameLayout(a),Runnable {
    companion object {
        private val visibleOwners=java.util.WeakHashMap<LiveIsland,Boolean>()
        fun inViewfinder()=visibleOwners.isNotEmpty()
        fun install(a:Activity,page:DevelopUgandaCameraPage,root:FrameLayout,deck:View,preview:View,camera:()->Camera?,busy:()->Boolean,mode:()->ShootMode) {
            root.findViewWithTag<LiveIsland>("is17_layer")?.let{root.removeView(it)}
            Setup45.record(a,page,0)
            val layer=LiveIsland(a,page,root,deck,preview,camera,busy,mode)
            root.addView(layer,FrameLayout.LayoutParams(-1,-1))
            layer.engine.attach()
            root.findViewWithTag<Finder54>("finder54")?.let{root.removeView(it)}
            // The original deck is the default. Instantiate the separate quiet surface only on request.
            if(WorkflowSetup.prefs(a).getBoolean("quiet54",false))Finder54(layer,deck).start()
            if(a.intent.getBooleanExtra("island26camera",false)){
                a.intent.removeExtra("island26camera")
                layer.postDelayed({
                    if(layer.isAttachedToWindow && layer.canOpenWorkflow() && !a.isFinishing)
                        IslandHub26(a,preview,camera,layer.feed).show(4,2)
                },950L)
            }
            WorkflowTouch.camera(a.window.decorView,layer.flags)
            if(a.intent.getBooleanExtra("picture31",false)){
                a.intent.removeExtra("picture31")
                val focus=a.intent.getIntExtra("focus56",0)
                a.intent.removeExtra("focus56")
                root.post{
                    if(layer.isAttachedToWindow && !a.isFinishing && !a.isDestroyed && layer.canOpenWorkflow())
                        PictureDesk31(layer.engine).show(focus)
                }
            }else if(a.intent.getBooleanExtra("picture23",false)){
                a.intent.removeExtra("picture23")
                root.post{if(layer.isAttachedToWindow)layer.desk.show("Picture")}
            }
        }
    }
    private val flags=IslandOptions(WorkflowSetup.prefs(a),page)
    private val feed=IslandFeed.forHost(a)
    private val modes57=IslandControls57(a,page,this,flags,feed,busy,{fold(false)},{placeAfterLayout57()})
    private val meter=IslandMeter(a,feed)
    private val strip61=IslandSignals61.Strip(a)
    private var detailed61=true
    private var cycle61=true
    private var pace61=4000L
    private val bubble=Chip59(a)
    private val liquidPath=android.graphics.Path()
    private val liquidInk=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    private var mergeAt=0L
    private var preferredUntil=0L
    private val mini=Chip59(a)
    private val vision=IslandVision(this,preview,flags,page)
    internal val engine=Engine20(a,page,host,preview,camera,feed,mode,{fold(false)},{pick=true;removeCallbacks(endPick);postDelayed(endPick,12000);message("Tap a subject")})
    internal val desk=LiveDesk21(engine,::command,::canLeave)
    private val studio=StudioOverlay19(a,page,feed,host)
    fun remote19(event:KeyEvent)=studio.remote(event)
    private val reviewCard=IslandReview(a,page,flags){canLeave()}
    private val voice=IslandVoice(a,::message,::command)
    private var lastUse=SystemClock.elapsedRealtime()
    private var lastNotification=0L
    private var nextHeadline=0L
    private var headline:String?=null
    private var previousWarning:String?=null
    private var previousTracking:String?=null
    private var tracking:String?=null
    private var warning:String?=null
    private var detail:String?=null
    private var remaining:String?=null
    private var quality:String?=null
    private var lastFeedback=0L
    private var accessory=""
    private var pick=false
    private var watch20:String?=null
    private var consumePick=false
    private var xShift=0
    private var tuningOnly=false
    private val details=ScrollView(a)
    private val column=LinearLayout(a)
    private val report=TextView(a)
    private val readout=TextView(a)
    private val name=IslandDesk.name(page)
    private val buttons=mutableMapOf<String,TextView>()
    private var expanded=false
    private var channel="status"
    private var companionChannel="status"
    private var flashUntil=0L
    private var flash=""
    private var oldHeat=false
    private var oldStorage=false
    private var lastEvent:IslandFeed.Event?=null
    private var oldZoom:Float?=null
    private var oldEv:Int?=null
    private var oldAf=""
    private var previousRoll=false
    private var health:SignalLights.Sample?=null
    private var refreshAt=0L
    private var placeAt=0L
    private var topLimit=0
    private var endLimit=0
    private var currentEvent:IslandFeed.Event?=null
    private var shape:ValueAnimator?=null
    private var targetWidth=0
    private var jet=0
    private val pad get()=dp(8)
    private fun dp(n:Int)=a.px15(n)
    private fun enabled(id:String)=flags.on(id) && (id!="haptic" || IslandAlerts.on(a,"touch"))
    private fun motion()=enabled("motion") && SignalLights.motion(a)
    private fun sound(){modes57.feedback(if(expanded)"close" else "open")}
    private fun message(text:String){
        val now=SystemClock.elapsedRealtime()
        lastUse=now;flash=text;flashUntil=now+2400;refresh()
        if(expanded && !text.startsWith("Marked"))Toast.makeText(a,text,Toast.LENGTH_SHORT).show()
    }
    private fun feedback(kind:String){
        val now=SystemClock.elapsedRealtime()
        if(now-lastFeedback<1200 && kind!="save")return
        lastFeedback=now
        modes57.feedback(kind)
    }
    fun track54(x:Float,y:Float){
        vision.target(x*width,y*height);channel="follow";message("Tracking detail")
    }
    private fun command(target:String){
        if(!isAttachedToWindow || !hasWindowFocus() || !isShown || !enabled("enabled"))return
        val rolling=feed.recording
        if(target=="Mark moment" || rolling && target=="Shutter"){
            if(!enabled("marks")){message("Marks off");return}
            val mark=feed.mark()
            message(if(mark!=null)"Marked  "+DevelopUgandaTakeMarks.format(mark) else if(!rolling)"Record first" else "Mark unavailable")
            return
        }
        if(!canLeave()){message("Camera busy");return}
        when(target){
            "Voice command" -> if(enabled("voice"))voice.start() else message("Enable voice in Live UI")
            "Review" -> if(enabled("review"))review() else message("Review off")
            "Switch lens" -> {
                if(camera()==null){message("Lens unavailable");return}
                vision.clear();fold(false)
                when(a){
                    is DevelopUgandaCameraActivity -> a.islandFlip()
                    is DevelopUgandaLiveActivity -> a.islandFlip()
                    else -> message("Lens unavailable")
                }
            }
            "Take photo","Start video","Shutter" -> {
                if(target=="Take photo" && !mode().still){message("Select photo mode");return}
                if(target=="Start video" && mode().still){message("Select video mode");return}
                voice.stop();fold(false)
                val tag=when(a){
                    is DevelopUgandaLiveActivity -> "du_live_shutter"
                    is MotionActivity -> "m4_record"
                    else -> "gi4_professional_record_tally"
                }
                val shutter=host.findViewWithTag<View>(tag)
                if(a is DevelopUgandaCameraActivity)a.pressStudioRecord()
                else if(shutter!=null && shutter.isEnabled)shutter.performClick() else message("Wait for camera")
            }
        }
    }
    private val endPick=Runnable{pick=false;message("Selection ended")}
    override fun onInterceptTouchEvent(e:MotionEvent):Boolean{
        if(e.actionMasked==MotionEvent.ACTION_DOWN)consumePick=pick
        if(pick && e.actionMasked==MotionEvent.ACTION_DOWN){
            pick=false;removeCallbacks(endPick)
            if(e.y in (topLimit+dp(48)).toFloat()..endLimit.toFloat()){
                vision.target(e.x,e.y);channel="follow";message("Tracking detail")
            }else message("Selection cancelled")
            return true
        }
        return super.onInterceptTouchEvent(e)
    }
    override fun onTouchEvent(e:MotionEvent)=consumePick
    internal fun canOpenWorkflow()=canLeave() && !engine.working
    private fun canLeave()=!busy() && !feed.recording && ModeFaces.session()==null
    private fun review(){
        if(!canLeave())return
        val result=currentEvent
        val uri=result?.saved
        when{
            uri!=null && result.photo->PhotoLab.inspect(a,uri,null,"$name  ·  Original")
            uri!=null->ReviewSource.play(a,uri,"$name  ·  Latest take")
            enabled("thumb") && reviewCard.open() -> Unit
            mode().still && PhotoLab.last(a,page)!=null->PhotoLab.last(a,page)?.let{PhotoLab.inspect(a,it,null,PhotoLab.info(a,page).orEmpty())}
            VideoReport.lastUri(a,page)!=null->VideoReport.lastUri(a,page)?.let{ReviewSource.play(a,it,name+"  ·  Latest take")}
            else->ReviewSource.open(a,page)
        }
    }
    private fun adjust(id:String,dir:Int){
        if(!canLeave())return
        val engine=a.exposureEngine()
        when(id){
            "ev"->engine?.setEv(engine.ev+dir)
            "zoom"->camera()?.let {cam->
                val z=cam.cameraInfo.zoomState.value ?:return
                val ratio=(z.zoomRatio*if(dir>0)1.15f else 1f/1.15f).coerceIn(z.minZoomRatio,z.maxZoomRatio)
                runCatching{cam.cameraControl.setZoomRatio(ratio)}
            }
            "focus"->if(engine?.pinned==true)engine.resumeFocus() else engine?.holdFocus()
        }
        channel=id
    }
    private fun next(dir:Int){
        val choices=listOf("status","zoom","ev","focus","audio","clarity","follow","remaining","quality","subject","storage","battery","heat").filter{
            it=="status" || (enabled(it) && when(it){
                "audio"->feed.recording && !mode().motion
                "clarity"->detail!=null
                "quality"->quality!=null
                "remaining"->remaining!=null
                "follow"->tracking!=null
                "subject"->subject()!=null
                "zoom","ev","focus"->camera()!=null
                else->true
            })
        }
        preferredUntil=SystemClock.elapsedRealtime()+3200
        channel=choices[(choices.indexOf(channel).coerceAtLeast(0)+dir+choices.size)%choices.size]
        flashUntil=0L
        sound();refresh()
    }
    private fun subject()=if(enabled("subject"))(a as? DevelopUgandaCameraActivity)?.islandSubject() else null
    private fun row():LinearLayout=LinearLayout(a).also{column.addView(it,LinearLayout.LayoutParams(-1,-2))}
    private fun key(r:LinearLayout,id:String,label:String,action:()->Unit){
        val item=TextView(a).apply{
            text=label;tag="is17_key_"+id
            isFocusable=true;gravity=Gravity.CENTER;minimumHeight=dp(48);textSize=13f
            setTextColor(0xfff3f8ff.toInt());setPadding(dp(2),0,dp(2),0)
            background=a.plate15(0x301e4057,0xff415970.toInt(),14)
            isSoundEffectsEnabled=false
            setOnClickListener{lastUse=SystemClock.elapsedRealtime();if(!modes57.isRolling && !id.endsWith("57"))IslandAlerts.haptic(it);action();refresh()}
        }
        buttons[id]=item
        r.addView(item,LinearLayout.LayoutParams(0,-2,1f).apply{setMargins(dp(2),dp(2),dp(2),dp(2))})
    }
    private fun buildPanel(){
        column.orientation=LinearLayout.VERTICAL
        column.setPadding(pad,pad,pad,pad)
        readout.apply{
            textSize=14f;gravity=Gravity.CENTER;setTextColor(0xfff4f7ff.toInt());tag="is17_detail"
            setPadding(0,dp(3),0,dp(6))
        }
        report.apply{
            textSize=12f;gravity=Gravity.CENTER;setTextColor(0xffb7cde3.toInt())
            setPadding(dp(3),dp(5),dp(3),dp(7))
        }
        column.addView(readout)
        column.addView(strip61,LinearLayout.LayoutParams(-1,-2).apply{setMargins(0,dp(2),0,dp(4))})
        column.addView(report)
        key(row(),"field58","Field Monitor   /   Widget studio"){
            if(canOpenWorkflow()){fold(false);Field58.show(a,page)}
        }
        key(row(),"appearance59","Appearance"){
            if(canOpenWorkflow()){fold(false);Pro59.edit(a,page)}
        }
        val group57=row()
        key(group57,"top57","Status"){modes57.openStatus()}
        key(group57,"modes57","Modes"){modes57.openModes()}
        key(group57,"options57","Islands"){fold(false);modes57.settings()}
        key(row(),"outputs57","Interview take files"){fold(false);TakeFiles56.show(a)}
        if(page==DevelopUgandaCameraPage.INTERVIEW)key(row(),"interview27","Interview Intelligence    ▾"){
            fold(false)
            (a as? DevelopUgandaCameraActivity)?.readings27?.show()
        }
        val video31=row()
        key(video31,"picture31","Picture ${Studio41.stage}   ▾"){
            if(canOpenWorkflow()){fold(false);PictureDesk31(this@LiveIsland.engine).show()}else message("Finish the take first")
        }
        if(a is DevelopUgandaCameraActivity && Detail28.supports(page))
            key(video31,"detail28","Vivid Detail   ▾"){
                if(canOpenWorkflow()){fold(false);DetailDesk28(a).show()}else message("Finish the take first")
            }
        key(row(),"quiet54","Quiet view    /    Optional"){
            if(canOpenWorkflow()){WorkflowSetup.prefs(a).edit().putBoolean("quiet54",true).apply();fold(false);a.recreate()}
            else message("Finish the take first")
        }
        val controls30=row()
        key(controls30,"skins30","UI skins   ▾"){openSkins30()}
        key(controls30,"centre26","Control centre   ▾"){
            if(canOpenWorkflow()){
                fold(false)
                IslandHub26(a,preview,camera,feed).show(2,0)
            }else message("Finish the take first")
        }
        key(row(),"path56","Production checklist"){
            if(canOpenWorkflow()){
                fold(false)
                a.startActivity(Intent(a,DevelopUgandaGeneralHubActivity::class.java)
                    .setAction(DevelopUgandaGeneralHubActivity.ACTION_WORKFLOW)
                    .putExtra(ProductionPath56.extra,when(page){
                        Cam19.LIVE->"Direct"
                        Cam19.STATUS->"Deliver"
                        Cam19.INTERVIEW->"Review"
                        else->"Shoot"
                    }))
            }else message("Finish the take first")
        }
        val notices=row()
        key(notices,"inbox25","Inbox"){if(canOpenWorkflow())a.startActivity(IslandAlerts.activity(a))}
        key(notices,"apps25","Apps"){if(canOpenWorkflow())a.startActivity(IslandAlerts.activity(a,1))}
        key(notices,"display25","Display"){if(canOpenWorkflow())a.startActivity(IslandAlerts.activity(a,2))}
        val nav=row()
        key(nav,"adjust21","Live controls   ▾"){desk.show()}
        key(nav,"level21","Layout   ▾"){desk.show("Layout")}
        val picture=row()
        key(picture,"picture23","3D picture controls"){desk.show("Picture")}
        key(picture,"touch23","Touch"){desk.show("Touch")}
        val access=row()
        key(access,"engine20","Engine  41–80"){engine.show(0)}
        key(access,"clarity22","Clarity  81–100"){engine.stage=0;engine.show(-22)}
        studio.panel(column)
        val tools=row()
        key(tools,"field19","Studio"){if(canLeave())Studio19.open(a,page)}
        key(tools,"events19","History"){studio.history()}
        key(tools,"play19","Replay"){if(canLeave())studio.replay(column)}
        key(tools,"abc19","A B C"){(a as? DevelopUgandaCameraActivity)?.sequence19()}
        val assist=row()
        key(assist,"mark","⚑  Mark"){command("Mark moment")}
        key(assist,"pick","Pick subject"){
            if(vision.hasTarget()){
                vision.clear();channel="status";message("Tracking off")
            }else{
                fold(false);pick=true;message("Tap a detail below")
                removeCallbacks(endPick);postDelayed(endPick,8000)
            }
        }
        key(assist,"voice","Speak"){command("Voice command")}
        key(assist,"cycle","Readings"){next(1)}
        key(assist,"tune","Controls"){tuningOnly=!tuningOnly;details.scrollTo(0,0)}
        column.addView(reviewCard,LinearLayout.LayoutParams(-1,-2))
        val tuning=row()
        key(tuning,"minus","Zoom −"){adjust("zoom",-1)}
        key(tuning,"plus","Zoom +"){adjust("zoom",1)}
        key(tuning,"down","EV −"){adjust("ev",-1)}
        key(tuning,"up","EV +"){adjust("ev",1)}
        val local=row()
        key(local,"focus","Hold focus"){adjust("focus",1)}
        key(local,"next","Switch lens"){command("Switch lens")}
        key(local,"close","Collapse"){fold(false)}
        val actions=row()
        key(actions,"review","Review"){review()}
        key(actions,"report","Report"){if(canLeave())VideoReport.show(a,page)}
        key(actions,"queue","Deliver"){if(canLeave())a.startActivity(Intent(a,DevelopUgandaDeliveryQueueActivity::class.java))}
        key(actions,"settings","Settings"){if(canLeave())IslandDesk.open(a,page,4)}
        details.clipChildren=true
        details.clipToPadding=true
        details.isScrollbarFadingEnabled=false
        details.addOnLayoutChangeListener { v,l,t,r,b,_,_,_,_->v.clipBounds=Rect(0,0,r-l,b-t) }
        details.addView(column)
        details.isClickable=true;details.visibility=GONE;details.tag="is17_panel"
        details.isVerticalScrollBarEnabled=true
        addView(details,LayoutParams(1,1))
    }
    private var seen30:InterfaceSkin?=null
    private var tint30:Int?=null
    private val hue30 get()=tint30 ?: flags.accent
    internal fun openSkins30(){
        if(!canOpenWorkflow()){message("Finish the take first");return}
        fold(false)
        SkinDesk30.show(a,::canOpenWorkflow){
            if(isAttachedToWindow){style();refresh()}
        }
    }
    private fun style(){
        val skin=InterfaceSkin.active(a)
        val instrument=skin.instrument30
        tint30=if(instrument!=null && skin.flag("match30"))skin.accent else null
        Field58.remember(a,page)
        Pro59.attach(a,page)
        meter.scale58=Field58.on(a,page,"marks")
        detailed61=Field58.on(a,page,"island61")
        cycle61=Field58.on(a,page,"scan61")
        pace61=longArrayOf(4000,2000,8000)[Field58.index(a,page,"pace61",3)]
        meter.beacon61=detailed61 && Field58.on(a,page,"beacon61")
        host.findViewWithTag<View>("gi4_professional_record_tally")?.invalidate()
        host.findViewWithTag<View>("du_live_shutter")?.invalidate()
        val dock=host.findViewWithTag<View>("field58_dock")
        if(dock is ViewGroup){
            dock.background=null
            for(i in 0 until dock.childCount)dock.getChildAt(i).invalidate()
        }
        for(tag in listOf("camera_mode_settings","v287_main_q_button","develop_uganda_v235_live_grade_panel","mode57_handle","status57_handle","monitor58","power58")){
            a.window.decorView.findViewWithTag<View>(tag)?.invalidate()
        }
        val accent=hue30
        CameraPreviewStyle.islandColour(a,host,accent)
        if(seen30!==skin){
            val was=seen30
            seen30=skin
            post{
                if(isAttachedToWindow && seen30===skin){
                    if(instrument!=null || was?.instrument30!=null){
                        Wings30.install(this,skin)
                        CameraLayout21.refresh30(a)
                        host.findViewWithTag<View>("gi4_professional_record_tally")?.invalidate()
                        host.findViewWithTag<View>("du_live_shutter")?.invalidate()
                    }
                }
            }
        }
        meter.model30=instrument
        buttons["skins30"]?.text=if(instrument==null)"UI skins   ▾" else instrument.title+"   ▾"
        val background=(flags.opacity shl 24) or (skin.page and 0x00ffffff)
        details.background=a.plate15(background,skin.border,skin.corners)
        bubble.background=a.plate15(background,skin.border,if(instrument==null)30 else skin.corners)
        mini.background=a.plate15(background,skin.border,if(instrument==null)30 else skin.corners)
        meter.surface=skin.page;meter.rim=skin.border;meter.letters=skin.ink;meter.useFont(skin.font(false))
        for(btn in buttons.values){
            btn.includeFontPadding=false
            btn.setTextColor(skin.ink)
            btn.typeface=skin.font(false)
            btn.textSize=13f*skin.size/100f
            btn.background=CameraLayout21.face(a,false,skin.corners,skin)
        }
        if(instrument==null){
            details.background=Field58.face(a,accent,22).apply{alpha=flags.opacity}
            bubble.background=Field58.face(a,accent,18).apply{alpha=flags.opacity}
            mini.background=Field58.face(a,accent,18).apply{alpha=flags.opacity}
            meter.surface=0xff0b1b2b.toInt();meter.rim=0xff658097.toInt()
            meter.letters=Color.WHITE
            for((key,button)in buttons)if(key in listOf("appearance59","field58","top57","modes57","options57")){
                button.background=Field58.face(a,accent,14,key=="field58")
                button.setTextColor(if(key=="field58")accent else Color.WHITE)
            }
        }
        if(Pro59.spec(a).surface==0)for(button in buttons.values)button.background=ToolFace60(button)
        host.findViewWithTag<ShootingDial>("m4_console")?.style57()
        meter.alphaFill=flags.opacity
        readout.setTextColor(accent)
        buttons["close"]?.setTextColor(accent)
        buttons["next"]?.setTextColor(accent)
    }
    init{
        feed.page=page
        tag="is17_layer"
        clipChildren=true
        isClickable=false;isFocusable=false
        post { if(isAttachedToWindow)bringToFront() }
        buildPanel()
        bubble.apply{
            tag="is17_bubble";gravity=Gravity.CENTER;textSize=12f
            typeface=Typeface.create("sans-serif-medium",Typeface.NORMAL)
            isFocusable=true;maxLines=1;visibility=GONE
            setOnClickListener{
                sound()
                channel=companionChannel
                flashUntil=0L
                fold(true)
            }
            setOnLongClickListener{sound();fold(true);true}
        }
        addView(bubble,LayoutParams(dp(62),dp(48)))
        mini.apply{
            tag="is18_mini";gravity=Gravity.CENTER;visibility=GONE
            typeface=Typeface.create("sans-serif-medium",Typeface.NORMAL)
            textSize=12f;isFocusable=true;maxLines=1
            setOnClickListener{channel=accessory;lastUse=SystemClock.elapsedRealtime();sound();fold(true)}
        }
        addView(mini,LayoutParams(dp(56),dp(48)))
        meter.isSoundEffectsEnabled=false;bubble.isSoundEffectsEnabled=false;mini.isSoundEffectsEnabled=false
        meter.apply{
            tag="is17_pill";isFocusable=true
            setOnClickListener{
                lastUse=SystemClock.elapsedRealtime();sound()
                if(!expanded && modes57.task!=null && currentEvent==null && modes57.alert==null && canLeave())TakeFiles56.show(a)
                else if(!expanded && currentEvent?.saved!=null && enabled("review") && canLeave())review()
                else fold(!expanded)
            }
            setOnLongClickListener{sound();fold(true);true}
        }
        addView(meter,LayoutParams(dp(182),dp(48)))
        style()
        gestures()
    }
    private var tapAt=0L
    private val tap=Runnable{
        tapAt=0L
        if(isShown && hasWindowFocus() && enabled("enabled"))meter.performClick()
    }
    private fun gestures(){
        var x0=0f;var y0=0f;var cancelled=false;var held=false
        var zoom=1f;var ev=0;var axis=0;var wasOpen=false
        val slop=ViewConfiguration.get(a).scaledTouchSlop
        val hold=Runnable{
            held=true;removeCallbacks(tap);tapAt=0L
            zoom=camera()?.cameraInfo?.zoomState?.value?.zoomRatio ?:1f
            ev=a.exposureEngine()?.ev ?:0
            meter.performLongClick()
        }
        meter.setOnTouchListener{v,event->
            val dx=event.rawX-x0;val dy=event.rawY-y0
            when(event.actionMasked){
                MotionEvent.ACTION_DOWN->{
                    lastUse=SystemClock.elapsedRealtime()
                    x0=event.rawX;y0=event.rawY;cancelled=false;held=false;axis=0;wasOpen=expanded
                    v.postDelayed(hold,ViewConfiguration.getLongPressTimeout().toLong())
                }
                MotionEvent.ACTION_MOVE->{
                    if(abs(dx)+abs(dy)>slop){cancelled=true;v.removeCallbacks(hold)}
                    if(held && enabled("slide") && canLeave() && !mode().motion){
                        if(axis==0 && max(abs(dx),abs(dy))>dp(12))axis=if(abs(dx)>abs(dy))1 else 2
                        if(axis==1 && enabled("zoom")){
                            val cam=camera()
                            val z=cam?.cameraInfo?.zoomState?.value
                            if(z!=null && cam!=null){
                                val ratio=(zoom*2.0.pow(dx.toDouble()/dp(105))).toFloat().coerceIn(z.minZoomRatio,z.maxZoomRatio)
                                runCatching{cam.cameraControl.setZoomRatio(ratio)}
                                channel="zoom"
                            }
                        }else if(axis==2 && enabled("ev")){
                            val engine=a.exposureEngine()
                            val range=engine?.limits?.ev
                            if(engine!=null && engine.canSetEv && range!=null){
                                engine.setEv(range.clamp(ev-(dy/dp(22)).roundToInt()))
                                channel="ev"
                            }
                        }
                    }
                }
                MotionEvent.ACTION_POINTER_DOWN,MotionEvent.ACTION_CANCEL->{
                    v.removeCallbacks(hold);held=true;axis=3;tapAt=0L;removeCallbacks(tap)
                }
                MotionEvent.ACTION_UP->{
                    v.removeCallbacks(hold)
                    if(held && axis in 1..2 && !wasOpen)fold(false)
                    if(!held)when{
                        !cancelled && abs(dx)+abs(dy)<=slop->{
                            val now=SystemClock.uptimeMillis()
                            val delay=ViewConfiguration.getDoubleTapTimeout().toLong()
                            if(!enabled("double") || expanded)v.performClick()
                            else if(tapAt>0 && now-tapAt in 0..delay){
                                tapAt=0;removeCallbacks(tap);sound()
                                val all=IslandOptions.actions
                                command(if(feed.recording && enabled("marks"))"Mark moment" else all[flags.index("action",all.size)])
                            }else{tapAt=now;removeCallbacks(tap);postDelayed(tap,delay)}
                        }
                        !enabled("swipe")->Unit
                        abs(dx)>abs(dy) && abs(dx)>dp(32)->next(if(dx<0)1 else -1)
                        abs(dy)>dp(25)->{sound();fold(dy>0);if(dy>0)studio.history()}
                    }
                }
            }
            true
        }
        meter.addOnAttachStateChangeListener(object:OnAttachStateChangeListener{
            override fun onViewAttachedToWindow(v:View){}
            override fun onViewDetachedFromWindow(v:View){v.removeCallbacks(hold)}
        })
    }
    private var level40:Horizon26?=null
    private fun horizon40(show:Boolean){
        if(show && level40==null){
            level40=Horizon26(a,hue30).also{v->
                v.tag="horizon40";v.isClickable=false
                addView(v,0,LayoutParams(dp(134),dp(45),Gravity.CENTER))
            }
        }else if(!show && level40!=null){
            removeView(level40);level40=null
        }
    }
    private fun suspendUI(){
        horizon40(false)
        studio.clear();vision.pause();voice.stop();modes57.release()
        pick=false;removeCallbacks(endPick);removeCallbacks(tap);tapAt=0L
    }
    private fun fold(show:Boolean){
        if(show && CameraLayout21.level(a)==0 && !mode().motion){desk.show();return}
        if(show==expanded)return
        lastUse=SystemClock.elapsedRealtime()
        if(!show)studio.stop()
        expanded=show
        modes57.live(show)
        meter.expanded=show
        flashUntil=0L
        details.animate().cancel()
        if(show){
            tuningOnly=false
            details.scrollTo(0,0)
            details.visibility=VISIBLE
            details.pivotY=0f
            if(motion()){
                details.scaleX=.78f;details.scaleY=.32f;details.alpha=0f
                details.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(flags.duration)
                    .setInterpolator(OvershootInterpolator(flags.spring)).start()
            }else{details.alpha=1f;details.scaleX=1f;details.scaleY=1f}
        }else if(motion()){
            details.animate().scaleY(.18f).scaleX(.74f).alpha(0f).setDuration(flags.duration/2)
                .setInterpolator(android.view.animation.AccelerateInterpolator())
                .withEndAction{if(!expanded)details.visibility=GONE}.start()
        }else details.visibility=GONE
        placeAt=0L;refresh()
    }
    private val onPaletteChange = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == null || key.startsWith("field58.") || key == "is17.all.colour" || key == "is17.${page.name}.colour") {
            style()
            refresh()
        }
    }
    override fun onAttachedToWindow(){
        super.onAttachedToWindow()
        WorkflowSetup.prefs(a).registerOnSharedPreferenceChangeListener(onPaletteChange)
        post(this)
    }
    override fun onDetachedFromWindow(){
        placementPending57=false
        WorkflowSetup.prefs(a).unregisterOnSharedPreferenceChangeListener(onPaletteChange)
        modes57.release();desk.detach();suspendUI();vision.release()
        visibleOwners.remove(this);removeCallbacks(this);shape?.cancel();details.animate().cancel()
        super.onDetachedFromWindow()
    }
    override fun onWindowFocusChanged(hasWindowFocus:Boolean){
        super.onWindowFocusChanged(hasWindowFocus)
        if(hasWindowFocus){modes57.recheck();headline=null;nextHeadline=0L;style();placeAt=0L;post(this)}
        else {
            // A modal window can arrive between the first preview and the final LUT layout.
            suspendUI();alpha=0f;meter.motion=false;meter.invalidate();removeCallbacks(this)
            if(windowVisibility!=VISIBLE)visibleOwners.remove(this)
        }
    }
    override fun onWindowVisibilityChanged(visibility:Int){
        super.onWindowVisibilityChanged(visibility)
        if(visibility!=VISIBLE){suspendUI();visibleOwners.remove(this)}
        else if(isAttachedToWindow && hasWindowFocus())refresh()
    }
    override fun onSizeChanged(w:Int,h:Int,oldw:Int,oldh:Int){super.onSizeChanged(w,h,oldw,oldh);placeAt=0L}
    private fun refresh(){removeCallbacks(this);post(this)}
    // Folding changes the position of LUT and QMAIN at global layout. Recheck their
    // final bounds before drawing the new chrome, including on a busy preview.
    private var placementPending57=false
    private fun placeAfterLayout57(){
        placeAt=0L
        if(placementPending57 || !isAttachedToWindow)return
        placementPending57=true
        androidx.core.view.OneShotPreDrawListener.add(this){
            placementPending57=false
            if(isShown && width>0 && height>0){
                updateBounds()
                meter.translationY=topLimit.toFloat()
                mini.translationY=topLimit.toFloat()
                bubble.translationY=topLimit.toFloat()
                if(expanded)details.translationY=(topLimit+dp(52)).toFloat()
                placeAt=0L
            }
        }
        refresh()
    }
    private fun updateBounds(){
        val inset=androidx.core.view.ViewCompat.getRootWindowInsets(this)?.getInsets(
            androidx.core.view.WindowInsetsCompat.Type.displayCutout() or androidx.core.view.WindowInsetsCompat.Type.systemBars())
        val origin=IntArray(2);getLocationInWindow(origin)
        val top=max(pad,(inset?.top ?: 0)-origin[1]+dp(3))
        val bottom=min(height-pad,rootView.height-origin[1]-(inset?.bottom ?: 0)-pad)
        val base=CameraControlSpace.rect(this,deck)?.top?.takeIf{it>height/3} ?: (height*.73f).toInt()
        endLimit=min(base-pad,bottom)
        val blocks=(CameraControlSpace.fixedControls+listOf("v3_meter","is17_motion_bar")).mapNotNull {
            CameraControlSpace.rect(this,a.window.decorView.findViewWithTag<View>(it))
        }.filter{it.height()<height/2}.toMutableList()
        host.findViewWithTag<DevelopUgandaV255ProMonitorView>("studio_exposure_monitor")
            ?.exposureBoundsIn(this)?.let {blocks.add(it)}
        // The animated status child can be much smaller than its occupied
        // space. Reserve the unscaled parent until the strip actually closes.
        val status=a.window.decorView.findViewWithTag<Status57>("upper57")
        val openBand=if(status?.full57==true)CameraControlSpace.rect(this,status) else null
        if(openBand!=null)blocks.add(openBand)
        var start=if(openBand==null)top else max(top,openBand.bottom+dp(5))
        val middle=width/2
        val offset=if(flags.index("position",4)==3) endLimit-dp(48) else top
        val widthBudget=when{
            expanded->348
            meter.minimal && meter.width<=dp(54)->52
            enabled("triple")->max(380,244+modes57.span+134)
            else->max(316,244+modes57.span+70)
        }
        val occupiedWidth=min(width-pad*2,dp(widthBudget))
        val left=when(flags.index("position",4)){1->pad;2->width-pad-occupiedWidth;else->middle-occupiedWidth/2}
        val occupied=Rect(left,offset,left+occupiedWidth,offset+dp(48))
        for(r in blocks.sortedBy{it.top}){
            if(r.left<occupied.right && r.right>occupied.left && r.bottom>start && r.top<start+dp(52))
                start=r.bottom+dp(4)
        }
        val upper=(endLimit-dp(48)).coerceAtLeast(top)
        topLimit=if(!expanded && offset>top && blocks.none{Rect.intersects(occupied,it)})upper else start.coerceIn(top,upper)
        if(expanded)topLimit=min(topLimit,(endLimit-dp(165)).coerceAtLeast(top))
        xShift=0
        val faces=vision.obstacles(SystemClock.elapsedRealtime())
        if(!expanded && faces.isNotEmpty() && Pro59.spec(a).edge==2){
            val candidate=Rect(left,topLimit,left+occupiedWidth,topLimit+dp(48))
            if(faces.any{Rect.intersects(it,candidate)}){
                val xs=listOf(left,pad,width-occupiedWidth-pad).distinct()
                val ys=(listOf(topLimit,upper)+faces.flatMap{listOf(it.bottom+pad,it.top-pad-dp(48))})
                    .filter{it in top..upper}.distinct().sortedBy{abs(it-topLimit)}
                val free=ys.flatMap{y->xs.map{x->Rect(x,y,x+occupiedWidth,y+dp(48))}}
                    .firstOrNull{box->(blocks+faces).none{Rect.intersects(it,box)}}
                if(free!=null){xShift=free.left-left;topLimit=free.top}
            }
        }
        jet=max(pad,max((inset?.left ?: 0)-origin[0],(inset?.right ?: 0)-(rootView.width-origin[0]-width)))
        // Constrain the whole animated group to the opening between both corner
        // controls. Keep the legacy free-space search for open sheets or tight windows.
        if(Pro59.spec(a).edge!=2 && !expanded && openBand==null && flags.index("position",4)==0){
            var safe=jet
            for(b in blocks)if(b.bottom>top && b.top<top+dp(48)){
                safe=max(safe,min(b.right,width-b.left)+dp(5))
            }
            if(width-2*safe>=dp(152)){
                jet=safe
                topLimit=top
            }
        }
    }
    private fun layoutIsland(secondary:String?,wide:Boolean){
        val usable=(width-2*jet).coerceAtLeast(dp(90))
        val split=!expanded && !meter.minimal && secondary!=null && usable>=dp(248) && enabled("split")
        val third=split && enabled("triple") && usable>=dp(292) && accessory.isNotEmpty()
        val right=(if(split)dp(70) else 0)+(if(third)dp(64) else 0)
        val changed=third!=(mini.visibility==VISIBLE)
        if(third){
            mini.visibility=VISIBLE
            val value=when(accessory){
                "audio"->feed.level?.let{if(it<=0)"Quiet" else (20*log10(it)).roundToInt().toString()+" dB"} ?: "Mic —"
                "clarity"->"D "+detail?.substringAfterLast(" ")?.substringBefore("/")
                "remaining"->remaining?.substringBefore(" ")+"m"
                else->health?.power ?: "—"
            }
            mini.text=studio.pinned.ifBlank{value}
            mini.contentDescription="Open "+accessory+" "+value
            mini.setTextColor(if(accessory=="audio")SignalLights.ICE else hue30)
            if(changed && motion() && enabled("liquid")){
                mergeAt=SystemClock.elapsedRealtime();invalidate()
                mini.scaleX=.25f;mini.scaleY=.6f
                mini.animate().scaleX(1f).scaleY(1f).setDuration(flags.duration).setInterpolator(OvershootInterpolator(flags.spring)).start()
            }
        }else mini.visibility=GONE
        if(split && bubble.visibility!=VISIBLE){
            bubble.visibility=VISIBLE
            if(motion()){
                bubble.scaleX=.45f;bubble.scaleY=.45f
                bubble.animate().scaleX(1f).scaleY(1f).setDuration(flags.duration).setInterpolator(OvershootInterpolator(flags.spring)).start()
            }
        }else if(!split)bubble.visibility=GONE
        if(split && bubble.text!=secondary){bubble.text=secondary;bubble.contentDescription="Open activity · "+secondary}
        val desired=min(usable-right,dp(when{meter.minimal->50;expanded->348;wide->244+modes57.span;meter.wave->205+studio.size()+modes57.span;else->180+studio.size()+modes57.span}))
        fun position(w:Int){
            val total=w+right
            val anchor=when(flags.index("position",4)){
                1->jet;2->width-jet-total;else->(width-total)/2
            }
            val left=(anchor+xShift).coerceIn(jet,max(jet,width-jet-total))
            meter.translationX=left.toFloat();meter.translationY=topLimit.toFloat()
            if(meter.layoutParams.width!=w)meter.layoutParams=meter.layoutParams.apply{width=w}
            mini.translationX=(left+w+dp(78)).toFloat();mini.translationY=topLimit.toFloat()
            bubble.translationX=(left+w+dp(8)).toFloat();bubble.translationY=topLimit.toFloat()
        }
        if(expanded){
            val cap=(endLimit-topLimit-dp(56)).coerceIn(dp(48),dp(340))
            val h=if(column.height>0 && column.width==desired)min(cap,column.height) else cap
            if(details.layoutParams.width!=desired || details.layoutParams.height!=h)
                details.layoutParams=LayoutParams(desired,h)
            details.translationX=when(flags.index("position",4)){
                1->jet;2->width-jet-desired;else->(width-desired)/2
            }.toFloat()
            details.translationY=(topLimit+dp(52)).toFloat()
        }
        if(desired!=targetWidth){
            if(motion() && enabled("liquid") && split){mergeAt=SystemClock.elapsedRealtime();invalidate()}
            shape?.cancel()
            val animate=targetWidth!=0 && motion()
            targetWidth=desired
            if(animate)shape=ValueAnimator.ofInt(meter.layoutParams.width,desired).apply{
                duration=flags.duration;interpolator=OvershootInterpolator(flags.spring)
                addUpdateListener{
                    meter.stretch=if(enabled("liquid"))sin(Math.PI*it.animatedFraction.coerceIn(0f,1f)).toFloat() else 0f
                    position((it.animatedValue as Int).coerceIn(dp(48),usable-right))
                    meter.invalidate()
                    if(meter.minimal && it.animatedFraction>=1f)placeAt=0L
                }
                start()
            }else {meter.stretch=0f;position(desired)}
        }else if(shape?.isRunning!=true)position(desired)
    }
    override fun dispatchDraw(canvas:android.graphics.Canvas){
        val progress=(SystemClock.elapsedRealtime()-mergeAt).toFloat()/flags.duration
        if(progress<1f && mergeAt>0L && meter.liquid && bubble.visibility==VISIBLE){
            val radius=dp(17)*(1f-progress)
            val y=meter.translationY+dp(24)
            liquidInk.color=(flags.opacity shl 24) or 0x060f1b
            fun join(l:Float,r:Float){
                val mid=(l+r)*.5f
                liquidPath.reset();liquidPath.moveTo(l,y-radius)
                liquidPath.cubicTo(mid,y-radius*.2f,mid,y-radius*.2f,r,y-radius)
                liquidPath.lineTo(r,y+radius)
                liquidPath.cubicTo(mid,y+radius*.2f,mid,y+radius*.2f,l,y+radius)
                liquidPath.close();canvas.drawPath(liquidPath,liquidInk)
            }
            join(meter.translationX+meter.width-dp(14),bubble.translationX+dp(14))
            if(mini.visibility==VISIBLE)join(bubble.translationX+bubble.width-dp(14),mini.translationX+dp(14))
            postInvalidateOnAnimation()
        }
        super.dispatchDraw(canvas)
    }
    private fun button(id:String,show:Boolean,allow:Boolean=true){
        val v=buttons.getValue(id)
        v.visibility=if(show)VISIBLE else GONE
        v.isEnabled=allow;v.alpha=if(allow)1f else .43f
    }
    private fun brief(text:String,now:Long,ms:Long=1700L){
        if(enabled("alerts") && !expanded && now>=preferredUntil && !pick && !voice.listening){lastUse=now;flash=text;flashUntil=now+ms}
    }
    override fun run(){
        removeCallbacks(this)
        if(!isAttachedToWindow || a.isDestroyed || a.isFinishing){
            visibleOwners.remove(this);return
        }
        if(!hasWindowFocus() || windowVisibility!=VISIBLE)return
        if(width<=0 || height<=0){postDelayed(this,120);return}
        // Respect Clean and the existing camera's lock, including a GONE set by broadcast chrome.
        if(visibility==GONE || (a as? DevelopUgandaCameraActivity)?.islandSuppressed()==true ||
            host.findViewWithTag<View>("studio_review")?.isShown==true || !enabled("enabled")){
            suspendUI()
            if(enabled("enabled"))visibleOwners[this]=true else visibleOwners.remove(this)
            if(visibility!=GONE)visibility=INVISIBLE
            if(expanded){expanded=false;meter.expanded=false;details.visibility=GONE;modes57.live(false)}
            if(!enabled("enabled") && visibility!=GONE){
                val stamp=SystemClock.elapsedRealtime()
                if(stamp>=refreshAt){health=SignalLights.read(a);refreshAt=stamp+4000}
                modes57.tick(feed.recording || ModeFaces.session()?.page==page,health,feed.audioWarning,
                    (health?.heat?:0)>=3,(health?.free?:Long.MAX_VALUE)<512000000L)
            }
            meter.motion=false
            postDelayed(this,350);return
        }
        if(seen30!==InterfaceSkin.active(a))style()
        if(channel!="status" && !enabled(channel))channel="status"
        visibleOwners[this]=true
        visibility=VISIBLE
        val now=SystemClock.elapsedRealtime()
        studio.mount();desk.tidy()
        if(now>=refreshAt){
            health=SignalLights.read(a)
            refreshAt=now+4000
        }
        val sample=health
        val hot=enabled("heat") && (sample?.heat ?: 0)>=3
        val low=enabled("storage") && (sample?.free ?: Long.MAX_VALUE)<512_000_000L
        val engine=a.exposureEngine()
        val frame=engine?.fresh
        val z=camera()?.cameraInfo?.zoomState?.value
        val focus=frame?.focus ?: "AF —"
        val ev=frame?.ev?.takeIf{frame.manual==false && engine?.limits?.ev!=null}
        val zoom=z?.let{String.format(Locale.US,"%.2f×",it.zoomRatio)}
        val value=ev?.let {String.format(Locale.US,"%+.2f EV",it*(engine?.limits?.step ?: 0.0))}
        val item=subject()
        val live=ModeFaces.session()?.takeIf{it.page==page}
        val rolling=live!=null || feed.recording
        val time=if(feed.recording)feed.elapsed()/1000 else (engine?.recordedNs?.div(1_000_000_000L) ?: live?.let{(now-it.since)/1000} ?:0L).coerceAtLeast(0L)
        val clock=if(enabled("clock")) String.format(Locale.US,"REC  %02d:%02d",time/60,time%60) else "REC"
        val audio=enabled("audio") && rolling && !mode().motion
        val peak=feed.level?.takeIf{audio && now-feed.peakAt in 0L..1500L}
        val level=when{peak==null->"Mic —";peak==0.0->"Silent";else->"Mic "+(20*log10(peak)).roundToInt()+" dBFS"}
        val event=feed.event?.takeIf {it.until>now && (it.failed || if(it.saved==null)enabled("progress") else enabled("saved"))}
        currentEvent=event
        if(voice.listening && (rolling || !enabled("voice")))voice.stop()
        val economy=enabled("eco40") && ((sample?.heat ?: 0)>=2 || (sample?.percent ?: 100) in 1..12)
        horizon40(enabled("level40") && !expanded && !pick && !this@LiveIsland.engine.visible)
        vision.step(now,hot || economy,this@LiveIsland.engine.scope22)
        detail=vision.reading(now)
        tracking=vision.tracking(now)
        val engineReading=if(vision.hasTarget() && (this@LiveIsland.engine.on(68) || this@LiveIsland.engine.on(62) || Studio41.on(a,page,43)))this@LiveIsland.engine.watch20(vision,now) else null
        if(watch20!=tracking && this@LiveIsland.engine.on(68) && tracking in listOf("Subject lost","Subject soft")){
            StudioLive19.add(a,page,if(feed.recording)feed.elapsed() else 0L,tracking.orEmpty())
        }
        watch20=tracking
        if(tracking!=previousTracking && tracking!=null){
            brief(requireNotNull(tracking),now)
            if(tracking=="Subject sharp")feedback("focus")
            if(tracking=="Subject lost" || tracking=="Subject soft")feedback("warn")
        }
        previousTracking=tracking
        val audioAlert=feed.audioWarning?.takeIf{rolling && enabled("soundCheck") && now-feed.peakAt<1500}
        modes57.tick(rolling,sample,audioAlert,(sample?.heat?:0)>=3,(sample?.free?:Long.MAX_VALUE)<512000000L)
        val face57=(a as? DevelopUgandaCameraActivity)?.readings27?.takeIf{
            page==DevelopUgandaCameraPage.INTERVIEW && it.enabled && enabled("tracking57")
        }?.sample()?.let{if(it.active>=0)"Face tracked" else "Finding face"}
        warning=studio.tick(now,hot,low,audioAlert ?: vision.warning(now),focus)
        if(warning!=previousWarning && warning!=null && enabled("alerts")){
            brief(requireNotNull(warning),now,2700L)
            feedback("warn")
        }
        previousWarning=warning
        remaining=if(enabled("remaining") && !mode().still)feed.remaining(sample?.free) else null
        quality=if(enabled("quality") && !mode().still)buildList<String>{
            feed.dimensions?.let{add(it)}
            if(feed.format40.isNotBlank())add(feed.format40+" target")
            if(rolling){
                if(Studio41.on(a,page,85) && feed.targetBits>0){
                    feed.mbps()?.let{add(((it*1000000/feed.targetBits)*100).roundToInt().toString()+"% of target")}
                    remaining?.let{add(it)}
                }
                feed.mbps()?.let{add(String.format(Locale.US,"%.1f Mbps",it))}
                feed.fps?.let{add(String.format(Locale.US,"%.1f fps",it))}
                feed.gaps?.let{add("~"+it+" gaps")}
            }
        }.joinToString(" · ").ifEmpty{null} else null
        if(previousRoll!=rolling){lastUse=now;channel="status";flashUntil=0;placeAt=0;previousRoll=rolling}
        if(enabled("focus") && focus!=oldAf && oldAf in listOf("AF seeking","Lens moving") &&
            focus in listOf("AF locked","AF focused","AF missed")){modes57.pulse(focus,true);brief(focus,now,1000);feedback(if(focus=="AF missed")"warn" else "focus")}
        if(enabled("zoom") && z!=null && oldZoom!=null && abs(z.zoomRatio-requireNotNull(oldZoom))>.001f)
            brief("Zoom  "+zoom,now)
        if(enabled("ev") && ev!=null && oldEv!=null && ev!=oldEv){brief("Light  "+value,now);modes57.pulse("Exposure   "+value)}
        if(hot && !oldHeat)brief("Heat  ·  "+sample?.thermal,now,4000)
        if(low && !oldStorage)brief("Low storage",now,4000)
        if((hot && !oldHeat)||(low && !oldStorage))feedback("warn")
        if(event!=lastEvent){
            lastEvent=event
            if(event!=null){lastUse=now;flashUntil=0L;if(event.saved!=null)feedback("save") else if(event.failed)feedback("warn")}
        }
        oldHeat=hot;oldStorage=low;oldZoom=z?.zoomRatio;oldEv=ev;oldAf=focus
        val status=if(rolling)clock else name+(if(enabled("zoom") && zoom!=null)"   "+zoom else "   "+mode().title)
        val primary=when(channel){
            "focus"->focus
            "zoom"->"Zoom  "+(zoom ?: "—")
            "ev"->value ?: frame?.iso?.let{"ISO  "+it} ?: "Exposure —"
            "audio"->level
            "clarity"->detail ?: status
            "follow"->tracking ?: status
            "quality"->if(rolling && feed.mbps()!=null)String.format(Locale.US,"%.1f Mbps",feed.mbps()) else quality ?: status
            "remaining"->remaining ?: status
            "subject"->item ?: status
            "storage"->(sample?.space ?: "—")+" free"
            "battery"->"Battery  "+sample?.power
            "heat"->"Heat  ·  "+sample?.thermal
            else->status
        }
        val flashed=now<flashUntil
        fun reading19(pin:String):String?=when(pin){
            "Status"->status;"Battery"->if(enabled("battery"))sample?.power else null
            "Zoom"->if(enabled("zoom"))zoom else null;"Audio"->if(enabled("audio"))level else null
            "Detail"->detail;"Focus"->if(enabled("focus"))focus else null
            "Storage"->if(enabled("storage"))sample?.space else null
            else->null
        }
        if(now>=nextHeadline){
            headline=if(!rolling && !expanded && channel=="status" && IslandAlerts.on(a,"listen"))IslandAlerts.ticker(a,now,true) else null
            if(headline!=null){
                val newest=IslandAlerts.visible(a).firstOrNull()?.time ?:0L
                if(newest>lastNotification){
                    lastNotification=newest
                    lastUse=now
                }
            }
            nextHeadline=now+950L
        }
        val notice=if(rolling || expanded || channel!="status" || warning!=null || hot || low || !hasWindowFocus())null else headline
        val primary19=reading19(studio.pin(0))
        val ticker=if(rolling && channel=="status" && enabled("ticker40") && motion() &&
            !expanded && warning==null && !hot && !low && studio.pin(0).isBlank()){
            when((time/3L)%6L){
                1L -> if(enabled("quality"))feed.fps?.let{String.format(Locale.US,"%.1f fps",it)} else null
                2L -> if(enabled("quality"))feed.mbps()?.let{String.format(Locale.US,"%.1f Mb/s",it)} else null
                3L -> if(enabled("audio"))level else null
                4L -> remaining
                5L -> if(enabled("quality"))feed.format40.ifBlank{null} else null
                else -> null
            }
        }else null
        val displayed=when{
            modes57.alert!=null->modes57.alert.orEmpty()
            event==null && modes57.task!=null && channel=="status" && !expanded && !pick && !voice.listening->modes57.task.orEmpty()
            face57!=null && channel=="status" && event==null && !expanded && !flashed && !pick && !voice.listening && (!rolling || time%6==2L)->face57
            (hot || low) && Studio19.on(a,page,7)->if(hot)"Heat  ·  "+sample?.thermal else "Low storage"
            event!=null->event.label
            pick->"Tap a detail below"
            voice.listening->"Listening…"
            flashed->flash
            engineReading!=null && this@LiveIsland.engine.on(68)->engineReading
            rolling && EngineTrace.relieve(a)->"Gaps • lighter scopes"
            (hot || low) && !rolling && channel=="status"->if(hot)"Heat  ·  "+sample?.thermal else "Low storage"
            ticker!=null->ticker
            notice!=null->notice
            channel=="status" && item!=null && !rolling->item
            channel=="status" && primary19!=null && !rolling->primary19
            else->primary
        }
        meter.marquee=notice!=null && displayed==notice && motion() && IslandAlerts.on(a,"motion")
        meter.line=displayed
        val timeout=longArrayOf(8000,4000,15000,30000)[flags.index("timeout",4)]
        val tiny=modes57.task==null && modes57.alert==null && enabled("idle") && !expanded && !hot && !low && !rolling && event==null && !pick &&
            !flashed && !voice.listening && tracking==null && now-lastUse>timeout
        if(tiny!=meter.minimal){meter.minimal=tiny;placeAt=0L}
        meter.liquid=enabled("liquid") && motion()
        val description=displayed+when{
            expanded->" · Collapse controls"
            event?.saved!=null && enabled("review") && canLeave()->" · Review take"
            else->" · Open island controls"
        }
        if(meter.contentDescription!=description)meter.contentDescription=description
        meter.rolling=rolling
        meter.pulse=enabled("pulse")
        meter.motion=motion()
        meter.wave=peak!=null && (displayed==clock || channel=="audio" || enabled("wave40") && !expanded)
        meter.loading=if(event==null)modes57.fraction!=null else event.saved==null && !event.failed
        meter.fraction=event?.fraction ?: modes57.fraction
        meter.hue=when{
            !enabled("tints")->hue30
            modes57.alert!=null || event?.failed==true || hot || low || (warning!=null && warning==displayed) -> 0xffffa351.toInt()
            event?.saved!=null->SignalLights.MINT
            meter.loading->0xff55dbee.toInt()
            rolling->SignalLights.RED
            tracking==displayed || item==displayed || voice.listening ->0xffc69aff.toInt()
            else->hue30
        }
        val range=engine?.limits?.ev
        meter.aim=when{
            (displayed.startsWith("Zoom") || channel=="zoom") && z!=null->z.linearZoom
            (displayed.startsWith("Light") || channel=="ev") && ev!=null && range!=null->(ev-range.lower).toFloat()/(range.upper-range.lower).coerceAtLeast(1)
            else->null
        }
        val device61=if(detailed61)IslandSignals61.read(sample,flags) else emptyList()
        val observations61=if(detailed61)buildList<String>{
            if(rolling && enabled("clock") && displayed!=clock)add(clock)
            if(rolling && enabled("quality"))feed.fps?.let{add(String.format(Locale.US,"%.1f FPS",it))}
            if(enabled("ev"))frame?.iso?.let{add("ISO "+it)}
            if(enabled("focus") && focus!="AF —" && focus!=displayed && !mode().motion)add(focus)
            if(rolling && enabled("quality"))feed.mbps()?.let{add(String.format(Locale.US,"%.1f Mb/s",it))}
            if(enabled("zoom") && zoom!=null && !displayed.contains(zoom))add("LENS  "+zoom)
            for(v in device61)if(!displayed.contains(v.value))add(v.title+"  "+v.value)
            if(isEmpty())add(mode().title)
        } else emptyList()
        val visible61=when{
            !detailed61 || meter.aim!=null || pick || voice.listening || notice!=null->""
            rolling && displayed!=clock && enabled("clock")->clock
            meter.loading && meter.fraction!=null->"PROGRESS  "+((meter.fraction?:0f)*100f).roundToInt()+"%"
            event?.failed==true->"CHECK FILE"
            event?.saved!=null->"SAVED"
            else->observations61[if(cycle61 && meter.motion && !economy && (!rolling || enabled("ticker40")))
                ((now/pace61)%observations61.size).toInt() else 0]
        }
        meter.sub61=visible61
        meter.tint61=when{
            !enabled("tints")->hue30
            rolling && visible61==clock->SignalPanel61.red
            event?.saved!=null->SignalPanel61.mint
            event?.failed==true->SignalPanel61.gold
            else->device61.firstOrNull{visible61.startsWith(it.title)}?.ink ?: hue30
        }
        meter.invalidate()
        val side=when{
            modes57.alert!=null && Pro59.spec(a).oneAlert->if(rolling && enabled("clock"))clock.removePrefix("REC  ") else null
            !hot && !low && studio.pin(1)=="Off"->null
            !hot && !low && studio.pin(1)!=""->reading19(studio.pin(1))
            hot->"HOT"
            low->"LOW"
            rolling && displayed!=clock && enabled("clock")->clock.removePrefix("REC  ")
            item!=null && displayed!=item->item.substringAfterLast(' ')
            enabled("focus") && !mode().motion && channel!="focus"->when(focus){
                "AF focused","AF locked"->"AF ✓"
                "Lens moving","AF seeking"->"AF …"
                "AF missed","AF soft"->"AF !"
                "AF off"->"MF"
                else->if(enabled("battery"))sample?.power else null
            }
            enabled("battery")->sample?.power
            enabled("zoom")->zoom
            else->null
        }
        companionChannel=when{
            modes57.alert!=null && Pro59.spec(a).oneAlert->"status"
            !hot && !low && studio.pin(1)!=""->studio.pin(1).lowercase().replace("detail","clarity")
            hot->"heat"
            low->"storage"
            rolling && displayed!=clock && enabled("clock")->"status"
            item!=null && displayed!=item->"subject"
            side?.startsWith("AF")==true || side=="MF"->"focus"
            enabled("battery")->"battery"
            else->"zoom"
        }
        studio.pinned=reading19(studio.pin(2)).orEmpty()
        accessory=when{
            studio.pin(2)=="Off"->""
            studio.pinned!=""->studio.pin(2).lowercase().replace("detail","clarity")
            peak!=null && channel!="audio"->"audio"
            detail!=null && channel!="clarity" ->"clarity"
            remaining!=null && channel!="remaining" ->"remaining"
            enabled("battery") && companionChannel!="battery"->"battery"
            else->""
        }
        bubble.setTextColor(when{hot || low->SignalLights.GOLD;side=="AF !"->SignalLights.GOLD;else->hue30})
        if(expanded){
            strip61.render(device61)
            val can=canLeave()
            val bits=mutableListOf<String>()
            if(rolling)bits+=clock
            if(enabled("zoom") && zoom!=null)bits+=zoom
            if(enabled("focus") && !mode().motion)bits+=focus
            if(enabled("ev") && value!=null)bits+=value
            val title=bits.joinToString("   ·   ").ifBlank{name+"   ·   "+mode().title}
            if(readout.text!=title)readout.text=title
            val lines=mutableListOf<String>()
            if(page==DevelopUgandaCameraPage.INTERVIEW)(a as? DevelopUgandaCameraActivity)?.readings27?.summary()?.let{lines+=it}
            studio.guide()?.let{lines+=it}
            button("picture31",!rolling,can && !this@LiveIsland.engine.working)
            if(buttons.containsKey("detail28"))button("detail28",!rolling,can && !this@LiveIsland.engine.working)
            button("skins30",!rolling,can && !this@LiveIsland.engine.working)
            button("centre26",!rolling,can && !this@LiveIsland.engine.working)
            button("path56",!rolling,can && !this@LiveIsland.engine.working)
            val showNotices=!rolling && IslandAlerts.on(a,"finder")
            button("inbox25",!rolling,can && !this@LiveIsland.engine.working)
            button("apps25",!rolling,can && !this@LiveIsland.engine.working)
            button("display25",!rolling,can && !this@LiveIsland.engine.working)
            val inbox=if(showNotices)"Inbox  ·  "+IslandAlerts.visible(a).size else "Inbox"
            if(buttons["inbox25"]?.text!=inbox)buttons["inbox25"]?.text=inbox
            button("field19",!rolling,can)
            button("play19",!rolling && Studio19.on(a,page,10),can && VideoReport.lastUri(a,page)!=null)
            button("events19",Studio19.on(a,page,9))
            button("abc19",a is DevelopUgandaCameraActivity && Studio19.on(a,Cam19.entries[a.intent.getIntExtra("sequence19",page.ordinal).coerceIn(0,4)],20))
            warning?.let{lines+=it}
            if(enabled("guide40"))vision.lighting40(now)?.let{lines+=it}
            if(economy)lines+="Reduced preview sampling"
            vision.motion43()?.let{lines+=it}
            if(Studio41.on(a,page,59) && engine?.dioptres42!=null)lines+=Studio41.distance43(engine.dioptres42)
            tracking?.let{lines+=it}
            detail?.let{lines+=it}
            remaining?.let{lines+=it}
            quality?.let{lines+=it}
            if(audio)lines+=level
            if(rolling && feed.bytes>0)lines+=String.format(Locale.US,"%.1f MB",feed.bytes/1e6)
            if(item!=null)lines+=item
            if(enabled("ev"))frame?.iso?.let{lines+="ISO "+it}
            if(!detailed61 && enabled("heat") && sample?.heat!=null)lines+=sample.thermal
            if(!detailed61 && enabled("battery") && sample?.percent!=null)lines+="Power "+sample.power
            if(!detailed61 && enabled("storage") && sample?.free!=null)lines+=sample.space+" free"
            if(rolling && enabled("marks") && feed.moments.isNotEmpty())lines+="Marks  "+feed.moments.size
            if(rolling && feed.picture31!=null){
                feed.fps?.let{lines+=String.format(Locale.US,"%.1f fps",it)}
                feed.mbps()?.let{lines+=String.format(Locale.US,"%.1f Mb/s",it)}
                feed.gaps?.takeIf{it>0}?.let{lines+="Long intervals  "+it}
            }
            face57?.let{lines+=it}
            modes57.details?.let{lines+=it}
            button("field58",!rolling,can)
            button("appearance59",!rolling,can)
            button("modes57",!rolling,can)
            button("options57",!rolling,can)
            button("outputs57",!rolling && (page==DevelopUgandaCameraPage.INTERVIEW || modes57.details!=null),can)
            val stats=lines.joinToString("   /   ")
            report.setTextColor(if(warning!=null)SignalLights.GOLD else 0xffb7cde3.toInt())
            button("mark",feed.recording && enabled("marks"))
            button("voice",enabled("voice") && !rolling,can)
            val speak=if(voice.listening)"Cancel" else "Speak"
            if(buttons["voice"]?.text!=speak)buttons["voice"]?.text=speak
            button("pick",enabled("follow"))
            val label=if(vision.hasTarget())"Release detail" else "Pick subject"
            if(buttons["pick"]?.text!=label)buttons["pick"]?.text=label
            val hasMedia=can && enabled("review") && (enabled("thumb") || enabled("marks")) && reviewCard.render(!tuningOnly)
            val showMedia=hasMedia && !tuningOnly
            if(!showMedia)reviewCard.visibility=GONE
            button("tune",hasMedia)
            val tuneLabel=if(showMedia)"Controls" else "Latest"
            if(buttons["tune"]?.text!=tuneLabel)buttons["tune"]?.text=tuneLabel
            val tune=!rolling && !showMedia && !mode().motion
            button("next",tune,can && camera()!=null)
            button("close",!showMedia)
            if(report.text!=stats)report.text=stats
            report.visibility=if(stats.isEmpty())GONE else VISIBLE
            val lens=enabled("zoom") && tune
            button("minus",lens,can && z!=null && z.zoomRatio>z.minZoomRatio)
            button("plus",lens,can && z!=null && z.zoomRatio<z.maxZoomRatio)
            val light=enabled("ev") && tune
            val adjust=can && engine?.canSetEv==true
            button("down",light,adjust && range!=null && engine!=null && engine.ev>range.lower)
            button("up",light,adjust && range!=null && engine!=null && engine.ev<range.upper)
            button("focus",enabled("focus") && tune,can && engine!=null && (engine.pinned || engine.canPin))
            val action=if(engine?.pinned==true)"Resume AF" else "Hold focus"
            if(buttons["focus"]?.text!=action)buttons["focus"]?.text=action
            button("review",!rolling && enabled("review"),can)
            button("report",!rolling && enabled("report"),can)
            button("queue",!rolling && enabled("queue"),can)
            button("settings",!rolling,can)
        }
        if(now>=placeAt){updateBounds();placeAt=now+1150L}
        layoutIsland(side,flashed || event!=null || displayed==item || displayed.length>15)
        if(alpha!=1f)alpha=1f
        postDelayed(this,if(economy)360L else if(rolling || expanded || flashed)125L else 250L)
    }
}
