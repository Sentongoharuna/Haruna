package com.sentongoharuna.pulse

import android.animation.ValueAnimator
import android.app.Activity
import android.content.Intent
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
    private val deck:View,private val camera:()->Camera?,private val busy:()->Boolean,private val mode:()->ShootMode
):FrameLayout(a),Runnable {
    companion object {
        private val visibleOwners=java.util.WeakHashMap<LiveIsland,Boolean>()
        fun inViewfinder()=visibleOwners.isNotEmpty()
        fun install(a:Activity,page:DevelopUgandaCameraPage,root:FrameLayout,deck:View,camera:()->Camera?,busy:()->Boolean,mode:()->ShootMode) {
            root.findViewWithTag<LiveIsland>("is17_layer")?.let{root.removeView(it)}
            val layer=LiveIsland(a,page,root,deck,camera,busy,mode)
            root.addView(layer,FrameLayout.LayoutParams(-1,-1))
        }
    }
    private val flags=IslandOptions(WorkflowSetup.prefs(a),page)
    private val feed=IslandFeed.forHost(a)
    private val meter=IslandMeter(a,feed)
    private val bubble=TextView(a)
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
    private fun enabled(id:String)=flags.on(id)
    private fun motion()=enabled("motion") && SignalLights.motion(a)
    private fun sound(){
        if(enabled("haptic"))performHapticFeedback(when(flags.index("feedback",3)){
            1->HapticFeedbackConstants.CLOCK_TICK
            2->HapticFeedbackConstants.LONG_PRESS
            else->HapticFeedbackConstants.VIRTUAL_KEY
        })
    }
    private fun canLeave()=!busy() && !feed.recording && ModeFaces.session()==null
    private fun review(){
        if(!canLeave())return
        val result=currentEvent
        val uri=result?.saved
        when{
            uri!=null && result.photo->PhotoLab.inspect(a,uri,null,"$name  ·  Original")
            uri!=null->ReviewSource.play(a,uri,"$name  ·  Latest take")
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
        val choices=listOf("status","zoom","ev","focus","audio","subject","storage","battery","heat").filter{
            it=="status" || (enabled(it) && when(it){
                "audio"->feed.recording && !mode().motion
                "subject"->subject()!=null
                "zoom","ev","focus"->camera()!=null
                else->true
            })
        }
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
            setOnClickListener{sound();action();refresh()}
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
        column.addView(readout);column.addView(report)
        val tuning=row()
        key(tuning,"minus","Zoom −"){adjust("zoom",-1)}
        key(tuning,"plus","Zoom +"){adjust("zoom",1)}
        key(tuning,"down","EV −"){adjust("ev",-1)}
        key(tuning,"up","EV +"){adjust("ev",1)}
        val local=row()
        key(local,"focus","Hold focus"){adjust("focus",1)}
        key(local,"next","Next reading"){next(1)}
        key(local,"close","Collapse"){fold(false)}
        val actions=row()
        key(actions,"review","Review"){review()}
        key(actions,"report","Report"){if(canLeave())VideoReport.show(a,page)}
        key(actions,"queue","Deliver"){if(canLeave())a.startActivity(Intent(a,DevelopUgandaDeliveryQueueActivity::class.java))}
        key(actions,"settings","Settings"){if(canLeave())IslandDesk.open(a,page,4)}
        details.addView(column)
        details.isClickable=true;details.visibility=GONE;details.tag="is17_panel"
        details.isVerticalScrollBarEnabled=true
        addView(details,LayoutParams(1,1))
    }
    private fun style(){
        val accent=flags.accent
        val background=(flags.opacity shl 24) or 0x060f1b
        details.background=a.plate15(background,0xff536d85.toInt(),22)
        bubble.background=a.plate15(background,0xff536d85.toInt(),30)
        meter.alphaFill=flags.opacity
        readout.setTextColor(accent)
        buttons["close"]?.setTextColor(accent)
        buttons["next"]?.setTextColor(accent)
    }
    init{
        tag="is17_layer"
        clipChildren=false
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
        addView(bubble,LayoutParams(dp(62),dp(40)))
        meter.apply{
            tag="is17_pill";isFocusable=true
            setOnClickListener{
                sound()
                if(!expanded && currentEvent?.saved!=null && enabled("review") && canLeave())review()
                else fold(!expanded)
            }
            setOnLongClickListener{sound();fold(true);true}
        }
        addView(meter,LayoutParams(dp(182),dp(48)))
        style()
        gestures()
    }
    private fun gestures(){
        var x0=0f;var y0=0f;var cancelled=false;var held=false
        val slop=ViewConfiguration.get(a).scaledTouchSlop
        val hold=Runnable{held=true;meter.performLongClick()}
        meter.setOnTouchListener{v,event->
            val dx=event.rawX-x0;val dy=event.rawY-y0
            when(event.actionMasked){
                MotionEvent.ACTION_DOWN->{
                    x0=event.rawX;y0=event.rawY;cancelled=false;held=false
                    v.postDelayed(hold,ViewConfiguration.getLongPressTimeout().toLong())
                }
                MotionEvent.ACTION_MOVE->if(abs(dx)+abs(dy)>slop){cancelled=true;v.removeCallbacks(hold)}
                MotionEvent.ACTION_POINTER_DOWN,MotionEvent.ACTION_CANCEL->{v.removeCallbacks(hold);held=true}
                MotionEvent.ACTION_UP->{
                    v.removeCallbacks(hold)
                    if(!held)when{
                        !cancelled && abs(dx)+abs(dy)<=slop->v.performClick()
                        !enabled("swipe")->Unit
                        abs(dx)>abs(dy) && abs(dx)>dp(32)->next(if(dx<0)1 else -1)
                        abs(dy)>dp(25)->{sound();fold(dy>0)}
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
    private fun fold(show:Boolean){
        if(show==expanded)return
        expanded=show
        meter.expanded=show
        flashUntil=0L
        details.animate().cancel()
        if(show){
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
    override fun onAttachedToWindow(){super.onAttachedToWindow();post(this)}
    override fun onDetachedFromWindow(){
        visibleOwners.remove(this);removeCallbacks(this);shape?.cancel();details.animate().cancel()
        super.onDetachedFromWindow()
    }
    override fun onWindowFocusChanged(hasWindowFocus:Boolean){
        super.onWindowFocusChanged(hasWindowFocus)
        if(hasWindowFocus){style();placeAt=0L;post(this)}
        else {
            // A modal window can arrive between the first preview and the final LUT layout.
            alpha=0f;meter.motion=false;meter.invalidate();removeCallbacks(this)
            if(windowVisibility!=VISIBLE)visibleOwners.remove(this)
        }
    }
    override fun onWindowVisibilityChanged(visibility:Int){
        super.onWindowVisibilityChanged(visibility)
        if(visibility!=VISIBLE)visibleOwners.remove(this)
        else if(isAttachedToWindow && hasWindowFocus())refresh()
    }
    override fun onSizeChanged(w:Int,h:Int,oldw:Int,oldh:Int){super.onSizeChanged(w,h,oldw,oldh);placeAt=0L}
    private fun refresh(){removeCallbacks(this);post(this)}
    private fun updateBounds(){
        val inset=androidx.core.view.ViewCompat.getRootWindowInsets(this)?.getInsets(
            androidx.core.view.WindowInsetsCompat.Type.displayCutout() or androidx.core.view.WindowInsetsCompat.Type.systemBars())
        val origin=IntArray(2);getLocationInWindow(origin)
        val top=max(pad,(inset?.top ?: 0)-origin[1]+dp(3))
        val bottom=min(height-pad,rootView.height-origin[1]-(inset?.bottom ?: 0)-pad)
        val base=CameraControlSpace.rect(this,deck)?.top?.takeIf{it>height/3} ?: (height*.73f).toInt()
        endLimit=min(base-pad,bottom)
        val blocks=(CameraControlSpace.fixedControls+listOf("v3_meter","is17_motion_bar")).mapNotNull {
            CameraControlSpace.rect(this,host.findViewWithTag<View>(it))
        }.filter{it.height()<height/2}.toMutableList()
        host.findViewWithTag<DevelopUgandaV255ProMonitorView>("studio_exposure_monitor")
            ?.exposureBoundsIn(this)?.let {blocks.add(it)}
        var start=top
        val middle=width/2
        val offset=if(flags.index("position",4)==3) endLimit-dp(48) else top
        val occupiedWidth=min(width-pad*2,dp(if(expanded)348 else 316))
        val left=when(flags.index("position",4)){1->pad;2->width-pad-occupiedWidth;else->middle-occupiedWidth/2}
        val occupied=Rect(left,offset,left+occupiedWidth,offset+dp(48))
        for(r in blocks.sortedBy{it.top}){
            if(r.left<occupied.right && r.right>occupied.left && r.bottom>start && r.top<start+dp(52))
                start=r.bottom+dp(4)
        }
        val upper=(endLimit-dp(48)).coerceAtLeast(top)
        topLimit=if(!expanded && offset>top && blocks.none{Rect.intersects(occupied,it)})upper else start.coerceIn(top,upper)
        if(expanded)topLimit=min(topLimit,(endLimit-dp(165)).coerceAtLeast(top))
        jet=max(pad,max((inset?.left ?: 0)-origin[0],(inset?.right ?: 0)-(rootView.width-origin[0]-width)))
    }
    private fun layoutIsland(secondary:String?,wide:Boolean){
        val usable=(width-2*jet).coerceAtLeast(dp(90))
        val split=!expanded && secondary!=null && usable>=dp(248) && enabled("split")
        val right=if(split)dp(70) else 0
        if(split && bubble.visibility!=VISIBLE){
            bubble.visibility=VISIBLE
            if(motion()){
                bubble.scaleX=.45f;bubble.scaleY=.45f
                bubble.animate().scaleX(1f).scaleY(1f).setDuration(flags.duration).setInterpolator(OvershootInterpolator(flags.spring)).start()
            }
        }else if(!split)bubble.visibility=GONE
        if(split && bubble.text!=secondary){bubble.text=secondary;bubble.contentDescription="Open activity · "+secondary}
        val desired=min(usable-right,dp(when{expanded->348;wide->244;meter.wave->205;else->180}))
        fun position(w:Int){
            val total=w+right
            val left=when(flags.index("position",4)){
                1->jet;2->width-jet-total;else->(width-total)/2
            }
            meter.translationX=left.toFloat();meter.translationY=topLimit.toFloat()
            if(meter.layoutParams.width!=w)meter.layoutParams=meter.layoutParams.apply{width=w}
            bubble.translationX=(left+w+dp(8)).toFloat();bubble.translationY=(topLimit+dp(4)).toFloat()
        }
        if(expanded){
            val cap=(endLimit-topLimit-dp(52)).coerceIn(dp(76),dp(260))
            val h=if(column.height>0 && column.width==desired)min(cap,column.height) else cap
            if(details.layoutParams.width!=desired || details.layoutParams.height!=h)
                details.layoutParams=LayoutParams(desired,h)
            details.translationX=when(flags.index("position",4)){
                1->jet;2->width-jet-desired;else->(width-desired)/2
            }.toFloat()
            details.translationY=(topLimit+dp(52)).toFloat()
        }
        if(desired!=targetWidth){
            shape?.cancel()
            val animate=targetWidth!=0 && motion()
            targetWidth=desired
            if(animate)shape=ValueAnimator.ofInt(meter.layoutParams.width,desired).apply{
                duration=flags.duration;interpolator=OvershootInterpolator(flags.spring)
                addUpdateListener{position((it.animatedValue as Int).coerceIn(dp(90),usable-right))}
                start()
            }else position(desired)
        }else if(shape?.isRunning!=true)position(desired)
    }
    private fun button(id:String,show:Boolean,allow:Boolean=true){
        val v=buttons.getValue(id)
        v.visibility=if(show)VISIBLE else GONE
        v.isEnabled=allow;v.alpha=if(allow)1f else .43f
    }
    private fun brief(text:String,now:Long,ms:Long=1700L){
        if(enabled("alerts") && !expanded){flash=text;flashUntil=now+ms}
    }
    override fun run(){
        removeCallbacks(this)
        if(!isAttachedToWindow || a.isDestroyed || a.isFinishing){
            visibleOwners.remove(this);return
        }
        if(!hasWindowFocus())return
        if(width<=0 || height<=0){postDelayed(this,120);return}
        // Respect Clean and the existing camera's lock, including a GONE set by broadcast chrome.
        if(visibility==GONE || (a as? DevelopUgandaCameraActivity)?.islandSuppressed()==true ||
            host.findViewWithTag<View>("studio_review")?.isShown==true || !enabled("enabled")){
            if(enabled("enabled"))visibleOwners[this]=true else visibleOwners.remove(this)
            if(visibility!=GONE)visibility=INVISIBLE
            if(expanded){expanded=false;meter.expanded=false;details.visibility=GONE}
            meter.motion=false
            postDelayed(this,350);return
        }
        if(channel!="status" && !enabled(channel))channel="status"
        visibleOwners[this]=true
        visibility=VISIBLE
        val now=SystemClock.elapsedRealtime()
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
        val time=(engine?.recordedNs?.div(1_000_000_000L) ?: live?.let{(now-it.since)/1000} ?:0L).coerceAtLeast(0L)
        val clock=if(enabled("clock")) String.format(Locale.US,"REC  %02d:%02d",time/60,time%60) else "REC"
        val audio=enabled("audio") && rolling && !mode().motion
        val peak=feed.level?.takeIf{audio && now-feed.peakAt in 0L..1500L}
        val level=when{peak==null->"Mic —";peak==0.0->"Silent";else->"Mic "+(20*log10(peak)).roundToInt()+" dBFS"}
        val event=feed.event?.takeIf {it.until>now && (it.failed || if(it.saved==null)enabled("progress") else enabled("saved"))}
        currentEvent=event
        if(previousRoll!=rolling){channel="status";flashUntil=0;placeAt=0;previousRoll=rolling}
        if(enabled("focus") && focus!=oldAf && oldAf in listOf("AF seeking","Lens moving") &&
            focus in listOf("AF locked","AF focused","AF missed"))brief(focus,now,1000)
        if(enabled("zoom") && z!=null && oldZoom!=null && abs(z.zoomRatio-requireNotNull(oldZoom))>.001f)
            brief("Zoom  "+zoom,now)
        if(enabled("ev") && ev!=null && oldEv!=null && ev!=oldEv)brief("Light  "+value,now)
        if(hot && !oldHeat)brief("Heat  ·  "+sample?.thermal,now,4000)
        if(low && !oldStorage)brief("Low storage",now,4000)
        if(event!=lastEvent){lastEvent=event;if(event!=null)flashUntil=0L}
        oldHeat=hot;oldStorage=low;oldZoom=z?.zoomRatio;oldEv=ev;oldAf=focus
        val status=if(rolling)clock else name+(if(enabled("zoom") && zoom!=null)"   "+zoom else "   "+mode().title)
        val primary=when(channel){
            "focus"->focus
            "zoom"->"Zoom  "+(zoom ?: "—")
            "ev"->value ?: frame?.iso?.let{"ISO  "+it} ?: "Exposure —"
            "audio"->level
            "subject"->item ?: status
            "storage"->(sample?.space ?: "—")+" free"
            "battery"->"Battery  "+sample?.power
            "heat"->"Heat  ·  "+sample?.thermal
            else->status
        }
        val flashed=now<flashUntil
        val displayed=when{
            event!=null->event.label
            flashed->flash
            (hot || low) && !rolling && channel=="status"->if(hot)"Heat  ·  "+sample?.thermal else "Low storage"
            channel=="status" && item!=null && !rolling->item
            else->primary
        }
        meter.line=displayed
        val description=displayed+when{
            expanded->" · Collapse controls"
            event?.saved!=null && enabled("review") && canLeave()->" · Review take"
            else->" · Open island controls"
        }
        if(meter.contentDescription!=description)meter.contentDescription=description
        meter.rolling=rolling
        meter.pulse=enabled("pulse")
        meter.motion=motion()
        meter.wave=peak!=null && (displayed==clock || channel=="audio")
        meter.loading=event!=null && event.saved==null && !event.failed
        meter.fraction=event?.fraction
        meter.hue=when{event?.failed==true || hot || low->SignalLights.RED;event?.saved!=null->SignalLights.MINT;else->flags.accent}
        val range=engine?.limits?.ev
        meter.aim=when{
            (displayed.startsWith("Zoom") || channel=="zoom") && z!=null->z.linearZoom
            (displayed.startsWith("Light") || channel=="ev") && ev!=null && range!=null->(ev-range.lower).toFloat()/(range.upper-range.lower).coerceAtLeast(1)
            else->null
        }
        meter.invalidate()
        val side=when{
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
            hot->"heat"
            low->"storage"
            rolling && displayed!=clock && enabled("clock")->"status"
            item!=null && displayed!=item->"subject"
            side?.startsWith("AF")==true || side=="MF"->"focus"
            enabled("battery")->"battery"
            else->"zoom"
        }
        bubble.setTextColor(when{hot || low->SignalLights.RED;side=="AF !"->SignalLights.GOLD;else->flags.accent})
        if(expanded){
            val can=canLeave()
            val bits=mutableListOf<String>()
            if(rolling)bits+=clock
            if(enabled("zoom") && zoom!=null)bits+=zoom
            if(enabled("focus") && !mode().motion)bits+=focus
            if(enabled("ev") && value!=null)bits+=value
            val title=bits.joinToString("   ·   ").ifBlank{name+"   ·   "+mode().title}
            if(readout.text!=title)readout.text=title
            val lines=mutableListOf<String>()
            if(audio)lines+=level
            if(rolling && feed.bytes>0)lines+=String.format(Locale.US,"%.1f MB",feed.bytes/1e6)
            if(item!=null)lines+=item
            if(enabled("ev"))frame?.iso?.let{lines+="ISO "+it}
            if(enabled("heat") && sample?.heat!=null)lines+=sample.thermal
            if(enabled("battery") && sample?.percent!=null)lines+="Power "+sample.power
            if(enabled("storage") && sample?.free!=null)lines+=sample.space+" free"
            val stats=lines.joinToString("   /   ")
            if(report.text!=stats)report.text=stats
            report.visibility=if(stats.isEmpty())GONE else VISIBLE
            val lens=enabled("zoom") && !mode().motion
            button("minus",lens,can && z!=null && z.zoomRatio>z.minZoomRatio)
            button("plus",lens,can && z!=null && z.zoomRatio<z.maxZoomRatio)
            val light=enabled("ev") && !mode().motion
            val adjust=can && engine?.canSetEv==true
            button("down",light,adjust && range!=null && engine!=null && engine.ev>range.lower)
            button("up",light,adjust && range!=null && engine!=null && engine.ev<range.upper)
            button("focus",enabled("focus") && !mode().motion,can && engine!=null && (engine.pinned || engine.canPin))
            val action=if(engine?.pinned==true)"Resume AF" else "Hold focus"
            if(buttons["focus"]?.text!=action)buttons["focus"]?.text=action
            button("review",enabled("review"),can)
            button("report",enabled("report"),can)
            button("queue",enabled("queue"),can)
            button("settings",true,can)
        }
        if(now>=placeAt){updateBounds();placeAt=now+1150L}
        layoutIsland(side,flashed || event!=null || displayed==item || displayed.length>15)
        if(alpha!=1f)alpha=1f
        postDelayed(this,if(rolling || expanded || flashed)125L else 250L)
    }
}
