package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.media.AudioManager
import android.os.Build
import android.os.SystemClock
import android.view.*
import android.view.animation.OvershootInterpolator
import android.widget.*
import kotlin.math.*

/** Window-local control state. No new camera, microphone, preview surface or capture effect. */
internal class IslandControls57(
    val a:Activity,val page:DevelopUgandaCameraPage,val view:LiveIsland,
    private val flags:IslandOptions,private val feed:IslandFeed,private val busy:()->Boolean,
    private val closeLive:()->Unit,private val relayout:()->Unit
){
    private val id=DevelopUgandaFivemods12Identity.forPage(page)
    private val jobs=InterviewQueue49.state(a)
    private val now get()=SystemClock.elapsedRealtime()
    private var upper:Status57?=null
    private var wheel:ShootingDial?=null
    private var wasReady=false
    private var previous=""
    private var warning=""
    private var warningAt=0L
    private var upperUntil=now+delay
    private var lowerUntil=0L
    private var upperForced=false
    private var lowerForced=false
    private var previousJob=""
    private var previousPercent=-2
    private var untilSaved=0L
    private var lastLook=""
    private var lastTick=0L
    private var lastClose=0L
    private var rolling=false
    private var displayOpen=false
    private var holdUntil=0L
    private var lastFocusAt=0L
    private var upperState=-1
    private var lowerState=-1
    private val look get()=InterfaceSkin.active(a).instrument30
    private val delay get()=longArrayOf(3000,1500,5000,8000,15000)[flags.index("delay57",5)]
    val travel get()=intArrayOf(12,6,22,32)[flags.index("travel57",4)]
    val span get()=intArrayOf(0,-18,22,40)[flags.index("width57",4)]
    val motion get()=flags.on("motion") && SignalLights.motion(a)
    private val accessible get()=(a.getSystemService(Context.ACCESSIBILITY_SERVICE) as android.view.accessibility.AccessibilityManager).isTouchExplorationEnabled
    val isRolling get()=rolling || feed.recording || busy()
    var task:String?=null
        private set
    var details:String?=null
        private set
    var fraction:Float?=null
        private set
    var alert:String?=null
        private set
    private fun <T:View> find(tag:String):T?=a.window.decorView.findViewWithTag<T>(tag)
    private val follow=Runnable{
        if((!isRolling || flags.on("during57")) && view.isShown && view.hasWindowFocus() && flags.on("haptic") && IslandAlerts.on(a,"touch"))
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }
    fun release(){view.removeCallbacks(follow)}
    fun feedback(event:String){
        val recording=isRolling
        if(!view.isShown || !view.hasWindowFocus())return
        if(recording && (event!="record" || !flags.on("during57")))return
        val stamp=now
        if(event=="close"){
            if(stamp-lastClose<650)return
            lastClose=stamp
        }
        if(event=="step"){
            if(stamp-lastTick<55)return
            lastTick=stamp
        }
        val h=flags.index("feedback",3)
        if(flags.on("haptic") && CameraButtonSetup.get(a,CameraButtonSetup.Option.FEEDBACK)!="Off" && flags.on("buzz57"+event) && IslandAlerts.on(a,"touch") &&
            flags.index("pattern40",4)!=1){
            val kind=when{
                h==1 || event in listOf("ready","close","focus","step")->HapticFeedbackConstants.CLOCK_TICK
                h==2 || event=="stop" || flags.index("pattern40",4)==3->HapticFeedbackConstants.LONG_PRESS
                event=="warn"->if(Build.VERSION.SDK_INT>=30)HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS
                event=="select" || event=="save"->if(Build.VERSION.SDK_INT>=30)HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY
                else->HapticFeedbackConstants.VIRTUAL_KEY
            }
            view.removeCallbacks(follow)
            view.performHapticFeedback(kind)
            if(flags.on("patterns") && (event=="warn" || event=="save" || event=="record" || flags.index("pattern40",4)==2))
                view.postDelayed(follow,if(event=="warn")165 else 82)
        }
        if(recording || event=="record" || !flags.on("sounds57") || !flags.on("tone57"+event))return
        val audio=a.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if(audio.ringerMode!=AudioManager.RINGER_MODE_NORMAL)return
        val sound=when(flags.index("voice57"+event,4)){
            1->AudioManager.FX_KEY_CLICK
            2->AudioManager.FX_KEYPRESS_STANDARD
            3->AudioManager.FX_KEYPRESS_RETURN
            else->when(event){
                "step","focus","close"->AudioManager.FX_KEYPRESS_STANDARD
                "select","save","stop"->AudioManager.FX_KEYPRESS_RETURN
                else->AudioManager.FX_KEY_CLICK
            }
        }
        audio.playSoundEffect(sound)
    }
    fun decorate(chip:TextView){
        val skin=look
        val radius=when(skin){
            Instrument30.ORBIT->30
            Instrument30.MATRIX->6
            Instrument30.SIGNAL->11
            Instrument30.RELAY->16
            Instrument30.VALVE->21
            Instrument30.BRASS->14
            else->26
        }
        val face=when(skin){
            Instrument30.BRASS->"monospace"
            Instrument30.MATRIX,Instrument30.VALVE->"sans-serif-condensed"
            else->"sans-serif"
        }
        chip.typeface=Typeface.create(face,Typeface.NORMAL)
        chip.textSize=if(skin==Instrument30.RELAY)14f else 13f
        chip.setTextColor(Color.WHITE)
        val tone=skin?.tones?.get(0) ?: 0xff0d1b28.toInt()
        chip.background=a.plate15(Color.argb(flags.opacity,Color.red(tone),Color.green(tone),Color.blue(tone)),0xff829aae.toInt(),radius)
        if(skin==null){
            val colour=CameraPreviewStyle.accent(a)
            chip.background=Field58.face(a,colour,21,chip.tag=="mode57_handle").apply{alpha=flags.opacity}
            chip.typeface=Typeface.create("sans-serif-medium",Typeface.NORMAL)
            chip.letterSpacing=.04f
        }
        val padding=a.px15(16+span/2)
        chip.setPadding(padding,0,padding,0)
        chip.minHeight=a.px15(48);chip.minWidth=a.px15(60)
        chip.isSoundEffectsEnabled=false
        chip.isHapticFeedbackEnabled=false
    }
    fun enter(v:View,top:Boolean){
        v.animate().cancel()
        v.alpha=1f;v.scaleX=1f;v.scaleY=1f;v.translationY=0f
        if(!motion || !v.isShown)return
        val style=look
        v.pivotY=if(top)0f else v.height.toFloat()
        v.scaleX=when(style){Instrument30.MATRIX->.96f;Instrument30.ORBIT->.72f;Instrument30.SIGNAL->.88f;else->.81f}
        v.scaleY=if(style==Instrument30.BRASS).85f else .64f
        v.translationY=a.px15(travel)*(if(top)-1f else 1f)
        v.alpha=.25f
        val tension=when(style){Instrument30.RELAY->.65f;Instrument30.VALVE->1.18f;else->1f}
        v.animate().alpha(1f).scaleX(1f).scaleY(1f).translationY(0f)
            .setDuration(flags.duration).setInterpolator(OvershootInterpolator(flags.spring*tension)).start()
    }
    fun settings(){if(!isRolling)settings57(a,page)}
    fun touchModes(){lowerUntil=now+delay}
    fun openModes(){
        if(isRolling)return
        closeLive()
        upperForced=false;upperUntil=0L
        lowerForced=true;touchModes()
        feedback("open");paint()
    }
    fun openStatus(){
        closeLive()
        lowerForced=false;lowerUntil=0L
        upperForced=true;upperUntil=now+delay
        feedback("open");paint()
    }
    fun dismissStatus(){
        upperForced=false;upperUntil=0L
        feedback("close");paint()
    }
    fun dismissModes(){
        lowerUntil=0L;lowerForced=false;feedback("close");paint()
    }
    fun live(open:Boolean){
        displayOpen=open
        if(open){upperUntil=0L;lowerUntil=0L;upperForced=false;lowerForced=false}
        paint()
    }
    fun resized57(){relayout()}
    fun recheck(){lastLook="";upperState=-1;lowerState=-1}
    fun pulse(text:String,focus:Boolean=false){
        if(displayOpen || isRolling || !flags.on("changes57") || lowerForced)return
        if(focus && now-lastFocusAt<4000L)return
        if(focus)lastFocusAt=now
        upper?.cue(text);holdUntil=now+1250
        paint()
    }
    private fun progress(){
        val key=jobs.getString("latest",null)
        task=null;fraction=null;details=null
        if(key==null || !flags.on("jobs57"))return
        val pc=jobs.getInt(key+"percent",-1)
        val review=jobs.getBoolean(key+"review",true)
        val second=jobs.contains(key+"two")
        val third=jobs.contains(key+"three")
        val complete=pc==100
        if(previousJob==key && previousPercent in 0..99 && (complete || pc<0)){
            untilSaved=now+6500L;feedback(if(complete)"save" else "warn")
        }
        previousJob=key;previousPercent=pc
        fun output(saved:Boolean,waiting:Boolean)=when{
            saved->"Saved";pc<0->"Check file";waiting->"Waiting";else->"Processing"
        }
        details="1  Clean  ·  "+(if(jobs.contains(key+"source"))"Source linked" else "Pending")+
            "\n2  Analysis  ·  "+output(second,false)+"\n3  Review  ·  "+
            (if(review)output(third,!second) else "Off")+"\n"+(jobs.getString(key+"status","")?:"")+
            (if(pc>=0)"   $pc%" else "")
        if(isRolling || (pc !in 0..99 && now>=untilSaved))return
        if(pc in 0..99)fraction=pc/100f
        task=when{
            pc<0->"Check interview files"
            complete->"Interview saved"
            pc==0->"Interview queued"
            second && review->"3  Review · $pc%"
            else->"2  Analysis · $pc%"
        }
    }
    fun tick(active:Boolean,sample:SignalLights.Sample?,audio:String?,hot:Boolean,low:Boolean){
        if(find<Finder54>("finder54")?.active==true)return
        val status=find<Status57>("upper57")
        val dial=find<ShootingDial>("m4_console")
        if(status!==upper || dial!==wheel){
            upper=status;wheel=dial;recheck()
            status?.bind(this,id.code)
            dial?.bind57(this)
            if(lowerUntil==0L)lowerUntil=now+delay
        }
        if(active!=rolling){
            rolling=active
            upperForced=false;lowerForced=false;upperUntil=0L;lowerUntil=0L;holdUntil=0L
            if(active){release();feedback("record")}else feedback("stop")
        }
        val text=status?.state?.text?.toString().orEmpty()
        val ready=text=="PREVIEW READY" || (a is MotionActivity && status?.ready==true)
        val failed=text.contains("UNAVAILABLE") || text.contains("RESTART") || (a is MotionActivity && status?.fault==true)
        if(ready && !wasReady){
            if(!rolling && !lowerForced && !displayOpen){
                upperUntil=now+delay
                if(flags.on("welcome57"))feedback("ready")
            }
        }
        if(text!=previous){previous=text;if(failed)upperUntil=now+delay}
        wasReady=ready
        val level=sample?.percent
        wheel?.power58(sample)
        alert=when{
            failed->text
            hot->"Temperature · "+sample?.thermal
            low->"Low storage"
            level!=null && level<=15 && sample.charging!=true->"Battery · $level%"
            feed.audioStall54->"Audio timing stalled"
            else->audio
        }
        if(alert.orEmpty()!=warning){
            warning=alert.orEmpty()
            if(warning.isNotEmpty()){
                warningAt=now+delay
                if(!hot && !low && audio==null)feedback("warn")
            }
        }
        progress();paint()
    }
    private fun paint(){
        val t=now
        val face=""+look+flags.opacity+span+CameraPreviewStyle.accent(a)
        if(lastLook!=face){
            lastLook=face;upper?.let{decorate(it.handle)};wheel?.style57()
        }
        val read=accessible
        val statusMode=flags.index("upper57",3)
        val modesMode=flags.index("lower57",3)
        val expanded=displayOpen
        val islandOwns=flags.on("enabled") && Pro59.spec(a).oneAlert && view.isShown && !expanded
        val critical=alert!=null && !islandOwns
        if(t>=upperUntil && !read)upperForced=false
        if(t>=lowerUntil && !read && wheel?.held57!=true)lowerForced=false
        val u=when{
            critical && (!expanded || !flags.on("enabled")) && (t<warningAt || upperForced)->1
            expanded->0
            upperForced->1
            critical->2
            statusMode==2 && flags.on("enabled") && CameraLayout21.level(a)!=0->3
            statusMode==1 || (t<upperUntil && !rolling && flags.on("welcome57"))->1
            t<holdUntil && !rolling->2
            else->0
        }
        val l=when{
            rolling->2
            expanded->0
            lowerForced || wheel?.held57==true->1
            modesMode==2 && flags.on("enabled") && CameraLayout21.level(a)!=0->2
            modesMode==1 || t<lowerUntil->1
            else->0
        }
        if(!rolling && !expanded && !critical && !lowerForced && !upperForced &&
            ((u==0 && upperState==1 && upperUntil>0L && t>=upperUntil) ||
                (l==0 && lowerState==1 && lowerUntil>0L && t>=lowerUntil)))feedback("close")
        upper?.let{
            it.warning(if(islandOwns)null else alert)
            if(u!=upperState){
                it.render(u,this);upperState=u;relayout()
            }
        }
        wheel?.let{if(l!=lowerState){
            it.fold57(l);lowerState=l;relayout()
        }}
    }
}

/** Preserve the original live fields, including their actions, in the same measured lane. */
internal class Status57(private val host:Activity,private val full:View,val state:TextView):FrameLayout(host){
    private var controls:IslandControls57?=null
    private var code=""
    private var tip=""
    private var danger:String?=null
    private var stage=-1
    val full57 get()=stage==1
    override fun onSizeChanged(w:Int,h:Int,oldw:Int,oldh:Int){
        super.onSizeChanged(w,h,oldw,oldh)
        if(h!=oldh || w!=oldw)controls?.resized57()
    }
    var ready=false
    var fault=false
    val handle=Chip59(host).apply{
        tag="status57_handle";gravity=Gravity.CENTER;isFocusable=true;maxLines=2
        setOnClickListener{controls?.openStatus()}
        setOnLongClickListener{controls?.settings();true}
    }
    init{
        tag="upper57"
        addView(full,LayoutParams(-1,-2))
        addView(handle,LayoutParams(-2,-2,Gravity.START or Gravity.TOP))
        handle.visibility=GONE
        if(!state.isClickable){
            state.tag="status57_hide"
            state.isSoundEffectsEnabled=false
            state.setOnClickListener{controls?.dismissStatus()}
            state.setOnLongClickListener{controls?.settings();true}
        }
        full.setOnLongClickListener{controls?.settings();true}
        full.isSoundEffectsEnabled=false
        full.setOnClickListener{controls?.dismissStatus()}
    }
    fun bind(c:IslandControls57,label:String){controls=c;code=label}
    fun cue(value:String){tip=value;if(stage==2)label()}
    fun warning(value:String?){
        if(danger==value)return
        danger=value;label()
    }
    private fun label(){
        val caption=if(stage==2)danger ?: tip else "$code   ⌄"
        if(handle.text!=caption)handle.text=caption
        handle.contentDescription="$caption. Show camera status. Hold for island settings."
        handle.setTextColor(if(stage==2 && danger!=null)0xffffbf7d.toInt() else Color.WHITE)
    }
    fun render(next:Int,c:IslandControls57){
        val old=stage;stage=next
        val open=stage==1
        full.visibility=if(open)VISIBLE else GONE
        handle.visibility=if(open || stage==3)GONE else VISIBLE
        label()
        if(next!=old && next!=3)c.enter(if(open)full else handle,true)
    }
}

/** These controls inherit the same per-camera defaults as the activity island. */
internal fun settings57(a:Activity,page:DevelopUgandaCameraPage?,start:String="Home"){
    val flags=IslandOptions(WorkflowSetup.prefs(a),page)
    val root=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL}
    val sheet=WorkflowSetup.sheet(a,(page?.let{IslandDesk.name(it)}?:"All cameras")+"   /   Dynamic Islands",root)
    var section=start
    fun button(label:String,key:String,f:()->Unit){
        root.addView(WorkflowSetup.button(a,label,"du57_"+key,f))
    }
    fun option(label:String,key:String){
        WorkflowSetup.toggleFor(a,root,label,"du57_"+key,section,{flags.on(key)}){flags.choose(key,it)}
    }
    fun cycle(title:String,key:String,vararg labels:String){
        fun label()=title+"   ·   "+labels[flags.index(key,labels.size)]
        val v=WorkflowSetup.button(a,label(),"du57_"+key){}
        v.setOnClickListener{flags.advance(key,labels.size);v.text=label();WorkflowTouch.action(it)}
        root.addView(v)
    }
    fun render(){
        root.removeAllViews()
        for(row in ProductionPath56.stages.chunked(3)){
            val group=LinearLayout(a);root.addView(group)
            for(s in row){
                val b=WorkflowSetup.button(a,s,"du57_stage_"+s){section=s;render()}
                b.isSelected=section==s
                if(b.isSelected)b.setTextColor(flags.accent)
                group.addView(b,LinearLayout.LayoutParams(0,-2,1f))
            }
        }
        root.addView(WorkflowSetup.title(a,section+"   /   "+when(section){
            "Home"->"Tap the camera badge or mode to expand. Hold either to customise. Hidden panels can be opened from the live island."
            "Prepare"->"The first preview frame triggers readiness. Critical alerts override hidden panels."
            "Shoot"->"Swipe the mode label, or scroll the expanded strip and tap a mode. Sounds stop during recording."
            "Direct"->"Adjust the three islands for this display. The original camera grid is retained."
            "Review"->"Open the latest take or follow the current interview export."
            else->"Follow processing, then verify sound from Interview take files."
        }))
        when(section){
            "Home"->{
                button("Field Monitor   /   Widget studio","monitor58"){
                    sheet.dismiss()
                    a.startActivity(Field58.open(a,page?:DevelopUgandaModeProfiles.selected(a).page).putExtra("preview58",true))
                }
                cycle("Camera status","upper57","Auto","Always open","Hidden")
                cycle("Shooting controls","lower57","Auto","Always open","Hidden")
                cycle("Fold after","delay57","3 seconds","1.5 seconds","5 seconds","8 seconds","15 seconds")
                option("Animate transitions","motion")
                cycle("Speed","speed","Natural","Quick","Relaxed")
                cycle("Bounce","spring","Soft","None","Lively")
                cycle("Travel distance","travel57","12 dp","6 dp","22 dp","32 dp")
                cycle("Width","width57","Standard","Compact","Wide","Extra wide")
                cycle("Opacity","opacity","94%","80%","65%","100%")
                if(page!=null)button("Edit shared defaults","shared"){sheet.dismiss();settings57(a,null)}
                button(if(page==null)"Restore shared settings" else "Use shared island settings","restore"){flags.restore();render()}
            }
            "Prepare"->{
                option("Preview ready","welcome57");option("Focus and exposure changes","changes57")
                option("Microphone level warnings","soundCheck");option("Storage information","storage")
                option("Battery information","battery");option("Thermal information","heat")
                option("Recording time estimate","remaining")
            }
            "Shoot"->{
                option("Haptic feedback","haptic")
                cycle("Haptic feel","feedback","Standard","Light","Firm")
                cycle("Event pattern","pattern40","Standard","Quiet","Double","Firm")
                option("Allow recording start pulse","during57")
                option("Interface sounds","sounds57")
                if(page!=null)button("Mode visibility and memory","modes"){sheet.dismiss();ModeManager.table(a,page)}
                for((key,label) in listOf("ready" to "Preview ready","open" to "Expand","close" to "Collapse","step" to "Mode tick",
                    "select" to "Mode selection","focus" to "Focus","record" to "Recording start","stop" to "Stop","warn" to "Warning","save" to "Saved")){
                    option("$label haptics","buzz57"+key)
                    if(key!="record"){
                        option("$label sound","tone57"+key)
                        cycle("$label sound type","voice57"+key,"Automatic","Click","Key","Return")
                    }
                }
            }
            "Direct"->{
                option("Avoid subjects","magnet");option("Second activity","split");option("Third activity","triple")
                option("Live waveform","wave40");option("Recording ticker","ticker40");option("Frame rate and bitrate","quality")
                option("Interview tracking status","tracking57");option("Liquid transitions","liquid")
                cycle("Live position","position","Centre","Left","Right","Lower")
            }
            "Review"->{
                option("Latest take shortcut","review");option("Show thumbnail","thumb");option("Saved confirmation","saved")
                button("Interview take files","files"){TakeFiles56.show(a)}
            }
            "Deliver"->{
                option("Three interview outputs","jobs57");option("Processing progress","progress")
                option("Delivery queue shortcut","queue")
                button("Check files and sound","check"){TakeFiles56.show(a)}
            }
        }
        (root.parent as? ScrollView)?.scrollTo(0,0)
    }
    render()
}
