package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.*
import android.view.*
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.camera.view.PreviewView
import java.util.Locale
import kotlin.math.*

internal object Touch52 {
    val events=listOf("Select","Step","Lock","Record","Stop","Lost","Found","Storage","Saved","Export","Error")
    fun prefs(c:Context)=c.duSharedPreferences("finder.52",0)
    fun quiet(v:View):Boolean{
        val p=prefs(v.context)
        if(p.getInt("intensity",2)==0)return true
        val a=generateSequence(v.context){(it as? android.content.ContextWrapper)?.baseContext}.filterIsInstance<Activity>().firstOrNull()
        return a!=null && (IslandFeed.forHost(a).recording || (a as? DevelopUgandaCameraActivity)?.studioRecording()==true) && !p.getBoolean("rolling",false)
    }
    fun pulse(v:View,event:String){
        val p=prefs(v.context)
        if(quiet(v)||!p.getBoolean("signal."+event,true)||!v.isHapticFeedbackEnabled)return
        val weight=p.getInt("intensity",2)
        val id=when{
            weight==1 || event=="Step"->HapticFeedbackConstants.CLOCK_TICK
            event in listOf("Lost","Storage","Error")->if(Build.VERSION.SDK_INT>=30)HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS
            event in listOf("Found","Lock","Saved","Export","Stop")->if(Build.VERSION.SDK_INT>=30)HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY
            weight==3||event=="Record"->HapticFeedbackConstants.LONG_PRESS
            else->HapticFeedbackConstants.VIRTUAL_KEY
        }
        v.performHapticFeedback(id)
    }
}

/** Camera views have one source of truth. The controls below dispatch to the original
 * camera host, never to a second copy of its preferences or its recorder. */
internal class Finder52(val island:LiveIsland,val deck:View,val busy:()->Boolean):FrameLayout(island.context),Runnable{
    val e=island.engine
    val a=e.a
    val host=e.host
    val page=e.p
    val main=e.main
    val feed=e.feed
    val pref=Touch52.prefs(a)
    private val d=resources.displayMetrics.density
    fun px(n:Int)=(d*n+.5f).toInt()
    val look get()=InterfaceSkin.active(a).instrument30?:Instrument30.BRASS
    private var previewStyle:Instrument30?=null
    val style get()=previewStyle?:look
    val accent get()=when(style.name){
        "BRASS"->0xffffd594.toInt();"ORBIT"->0xff97c8ff.toInt();"VALVE"->0xffffb572.toInt()
        "MATRIX"->0xffd0c0ff.toInt();"SIGNAL"->0xffb2e782.toInt();else->0xff66dfca.toInt()
    }
    val side get()=pref.getBoolean(style.name+".left",false)
    val rolling get()=feed.recording||main?.studioRecording()==true
    private val trigger get()=host.findViewWithTag<View>(if(page.name=="LIVE")"du_live_shutter" else "gi4_professional_record_tally")
    private val lower=FrameLayout(a)
    private val words=linkedMapOf<String,TextView>()
    private var classic=false
    private var expanded=false
    private var returning=false
    private var hand=false
    private var dragTop52=Float.NaN
    private var pending=false
    private var began=false
    private var flash=""
    private var until=0L
    private var sign: Boolean?=null
    private var transition=0L
    private var alert=""
    private var checkTime=0L
    private var lastJob=""
    private var lastPct=-2
    private var workText=""
    private var prevEvent:IslandFeed.Event?=null
    private var viewW=0
    private var viewH=0
    private var signature=""
    private var footer=102
    private var cap=0
    private var W=0
    private var H=0
    private var top=0
    private val graph=Paint(Paint.ANTI_ALIAS_FLAG)
    val scope=IntArray(32)
    private val probe=Bitmap.createBitmap(96,54,Bitmap.Config.ARGB_8888)
    private val colours=IntArray(96*54)
    var scopeCount=0
    private var prevScope=0L
    private var freshScope=0L
    val hasScope get()=scopeCount>0 && SystemClock.elapsedRealtime()-freshScope<2400L
    var compare:IntArray?=null
    private var consumeOutside=false
    private val saved=mutableMapOf<View,Int>()
    val sheet=Panel52(this)
    val back=object:OnBackPressedCallback(false){
        override fun handleOnBackPressed(){when{
            sheet.active->sheet.close()
            previewStyle!=null->sample(null)
            expanded->{expanded=false;layoutNow()}
            classic->console(false)
        }}
    }
    fun backState(){back.isEnabled=sheet.active||previewStyle!=null||expanded||classic}
    init{
        tag="finder52"
        setWillNotDraw(false)
        isClickable=false
        addView(lower,LayoutParams(-1,-1))
        (a as? ComponentActivity)?.onBackPressedDispatcher?.addCallback(a,back)
    }
    private val legacy=listOf("v250_left_edge_zone","v250_right_edge_zone","v271_live_coach_chip","main_zoom_value","main_ev_scale","main_ev_value","main_ev_highlight_protect","main_ev_record_format","camera_status_lane","f12_status_strip","camera_mode_settings","v287_main_q_button","develop_uganda_v235_live_grade_panel","v237_live_top_panel","main_aperture_picker","main_aperture_value","du.live.coach","zoom_lens_reading","sk30_ev","sk30_zoom")
    private fun conceal(v:View?){
        if(v!=null && v!==this && v.visibility==VISIBLE){saved.putIfAbsent(v,v.visibility);v.visibility=INVISIBLE}
    }
    private fun restore(){
        for((v,state)in saved)if(v.visibility==INVISIBLE)v.visibility=state
        saved.clear()
    }
    private val decor get()=a.window.decorView
    private var quietDisplay=false
    private var chip52:View?=null
    private var gear52:View?=null
    private var coach52:View?=null
    // Some old controllers place actions on the activity decor, outside the camera root.
    // Resolve once per layout and suppress their periodic visibility updates before draw.
    private val clean52=ViewTreeObserver.OnPreDrawListener{
        if(quietDisplay){
            conceal(chip52);conceal(gear52);conceal(coach52)
            if(fpage52()){
                conceal(main?.readings27?.legacy)
                conceal(host.findViewWithTag<View>("gi6_optional_camera_director"))
            }
        }
        true
    }
    private fun maintain(){
        val tabletop=deck.parent!==host && deck.parent!=null
        val quiet=!classic && !tabletop
        if(quiet){
            conceal(deck)
            gear52=decor.findViewWithTag("camera_mode_settings")
            chip52=decor.findViewWithTag("develop_uganda_v235_live_grade_panel")
            coach52=decor.findViewWithTag("du.live.coach")
            conceal(gear52);conceal(chip52);conceal(coach52)
            for(t in legacy)conceal(host.findViewWithTag<View>(t))
            if(page.name!="MAIN")conceal(host.findViewWithTag<View>("studio_exposure_monitor"))
            for(i in 0 until host.childCount)if(host.getChildAt(i) is QMainStateTag)conceal(host.getChildAt(i))
        }else restore()
        quietDisplay=quiet
        island.quiet52=quiet
        val covered=tabletop||island.open52||host.findViewWithTag<View>("v242_settings_drawer")?.let{it.isShown&&it.translationX==0f&&it.alpha>.3f}==true||host.findViewWithTag<View>("studio_review")?.isShown==true||
            host.findViewWithTag<View>("live21_sheet")?.isShown==true||e.visible
        if(visibility!=(if(covered)INVISIBLE else VISIBLE))visibility=if(covered)INVISIBLE else VISIBLE
    }
    fun console(open:Boolean=true){
        sheet.close();classic=open;expanded=false
        if(!open)island.collapse52()
        maintain();layoutNow()
    }
    fun sample(k:Instrument30?,apply:Boolean=false){
        if(k!=null && rolling)return tell("Finish recording before changing the workspace")
        sheet.close();expanded=false
        if(apply && k!=null){
            val next=InterfaceSkin.active(a).copy()
            k.applyTo(next)
            SkinDesk30.remember(a,InterfaceSkin.active(a),next)
            InterfaceSkin.install(a,next)
            check(InterfaceSkin.active(a).instrument30==k)
        }
        previewStyle=if(apply)null else k
        layoutNow()
    }
    fun tell(s:String,code:String=""){
        flash=s;until=SystemClock.elapsedRealtime()+2400
        if(code.isNotEmpty())Touch52.pulse(this,code)
        invalidate()
    }
    fun lookup(id:String)=host.findViewWithTag<View>(id)?:decor.findViewWithTag<View>(id)
    fun press(id:String){
        val v=lookup(id)
        if(v==null||!v.isEnabled||!v.performClick())tell("Unavailable in this camera","Error")
    }
    fun focusPoint(x:Float,y:Float){
        if(classic||sheet.active)return
        sheet.pointX=x;sheet.pointY=y
        sheet.show("Focus")
    }
    fun dispatch(name:String){
        if(name !in listOf("Shutter","Mark","Apply"))Touch52.pulse(this,"Select")
        when(name){
            "Shutter"->{
                sheet.close()
                if(previewStyle!=null){tell("Apply or cancel the preview first");return}
                val v=trigger
                if(v?.isEnabled==true && !pending){
                    pending=true;postDelayed({pending=false},250L)
                    if(!v.performClick())tell("Shutter unavailable","Error")
                }else if(!pending)tell("Waiting for camera","Error")
            }
            "Fan"->{sheet.close();expanded=!expanded;layoutNow()}
            "Mark"->{if(!rolling)sheet.show("Marks") else{
                val t=feed.mark();tell(if(t!=null)"Marked   "+clock27(t) else "Marker unavailable",if(t!=null)"Lock" else "Error")}}
            "Back to finder"->console(false)
            "Apply"->{val changed=previewStyle!=look;sample(previewStyle,true);if(changed)tell("Layout saved","Saved")}
            "Meter"->sheet.show("Audio")
            "Cancel"->sample(null)
            "Next"->{val all=Instrument30.entries;sample(all[(all.indexOf(style)+1)%all.size])}
            "Review"->sheet.review()
            else->{expanded=false;layoutNow();sheet.show(name)}
        }
    }
    fun layoutNow(){signature="";if(width>0&&height>0)compose();invalidate();backState()}
    fun chip(s:String,size:Float=13f)=TextView(a).apply{
        text=s;gravity=Gravity.CENTER;setTextColor(Color.WHITE)
        typeface=Typeface.create("sans-serif-medium",Typeface.NORMAL);textSize=size
        setPadding(px(3),0,px(3),0);includeFontPadding=false
        maxLines=2;ellipsize=android.text.TextUtils.TruncateAt.END
        if(Build.VERSION.SDK_INT>=26)setAutoSizeTextTypeUniformWithConfiguration(10,size.roundToInt(),1,android.util.TypedValue.COMPLEX_UNIT_SP)
        isFocusable=true
    }
    private fun place(id:String,title:String,x:Int,y:Int,w:Int,h:Int=48,selected:Boolean=false):TextView{
        val v=chip(title,if(id=="Mode")14f else 13f)
        v.tag="finder52_"+id;v.contentDescription=id
        if(selected)v.setTextColor(accent)
        v.setOnClickListener{dispatch(id)}
        v.setOnLongClickListener{if(id=="Mode")sheet.show("Skins") else sheet.favourite(id);true}
        if(id=="Shutter"){
            v.text="";v.setOnLongClickListener(null);v.isLongClickable=false
        }
        words[id]=v
        lower.addView(v,LayoutParams(px(x+w)-px(x),px(y+h)-px(y)).apply{leftMargin=px(x);topMargin=px(y)})
        return v
    }
    private fun compose(){
        val insets=rootWindowInsets
        val bar=if(Build.VERSION.SDK_INT>=30)insets?.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()) else null
        val dx=ceil((bar?.left?:0)/d).toInt()
        val dy=ceil((bar?.top?:0)/d).toInt()
        val wide=(width/d).toInt()-dx-ceil((bar?.right?:0)/d).toInt()
        val tall=(height/d).toInt()-ceil((bar?.bottom?:0)/d).toInt()
        val key="$wide:$tall:$dx:$dy:$style:$side:$classic:$expanded:$previewStyle"
        if(wide<268||tall-dy<220||key==signature)return
        signature=key;W=wide;H=tall;top=dy
        lower.translationX=px(dx).toFloat()
        lower.removeAllViews();words.clear()
        val mid=W/2
        if(classic){place("Back to finder","‹   Finder",W-94,top+122,90,48,true).setBackgroundColor(0xee101b27.toInt());return}
        val big=W>=620
        val mini=H-top<395
        val button=if(mini)52 else 66
        val bottom=H-button-9
        val pad=if(big)22 else 6
        val available=W-2*pad
        val part=(available/5).coerceAtLeast(48)
        val time=if(W>385)part else 64
        val modeW=(available-time-2*part)
        place("Mode",page.name,pad,top,modeW,48,true)
        place("Format","Format",pad+modeW,top,part)
        place("Audio","Mic",pad+modeW+part,top,part)
        place("Status","Ready",W-pad-time,top,time)
        val context=when(page.name){"INTERVIEW"->"Tracking";"LIVE"->"Output";"TIKTOK"->"Timing";"STATUS"->"Clips";else->"Focus"}
        val label=when(context){"Tracking"->"Guest";"Output"->"Output";"Timing"->"Timing";"Clips"->"Clips";else->"AF"}
        fun lowerKey(id:String,s:String,x:Int,span:Int=part,y:Int=bottom+(button-48)/2,sel:Boolean=false)=place(id,s,x,y,span,48,sel)
        val room=(W-button-2*pad)/2
        val half=room/2
        fun shutter(x:Int=mid-button/2){place("Shutter","",x,bottom,button,button)}
        fun row(a1:String,b1:String,a2:String,b2:String,a3:String,b3:String,a4:String,b4:String){
            lowerKey(a1,b1,pad,half);lowerKey(a2,b2,pad+half,half)
            shutter()
            lowerKey(a3,b3,mid+button/2,half);lowerKey(a4,b4,mid+button/2+half,half,sel=true)
        }
        footer=button+18
        val y=H-footer-48
        val margin=if(big)32 else 10
        when(style.name){
            "BRASS"->{
                if(page.name=="MAIN"){
                    lowerKey("Picture","LUT",pad,room)
                    shutter()
                    lowerKey("Focus","Focus",mid+button/2,half)
                    lowerKey("QMAIN","QMAIN",mid+button/2+half,half,sel=true)
                }else row("Review","Takes","Picture","LUT",context,label,"QMAIN","QMAIN")
                lowerKey("Lens","1×",margin,(W-2*margin)/2,y,true)
                lowerKey("Exposure","EV",mid,(W-2*margin)/2,y)
                footer+=48
            }
            "VALVE"->{
                row("Review","Turns","Mark","Mark",context,label,"QMAIN","QMAIN")
                lowerKey("Lens","1×",W-pad-58,58,top+60)
                lowerKey("Exposure","EV",W-pad-58,58,top+110)
                footer+=18
                val meterHeight=H-footer-top-78
                if(meterHeight>=48)place("Meter","",0,top+63,48,meterHeight).contentDescription="Audio level and inputs"
            }
            "MATRIX"->{
                val rail=if(big)140 else 82
                val start=if(big)top+65 else y
                for((i,s)in listOf("Prepare","Shoot","Direct").withIndex()){
                    val x=if(big)W-rail-pad else pad+i*available/3
                    lowerKey(s,s,x,if(big)rail else available/3,if(big)start+i*58 else start,i==1)
                }
                row("Review","Scene","Lens","1×",context,label,"QMAIN","QMAIN")
                if(!big)footer+=48
            }
            "ORBIT"->{
                val x=if(side)pad+4 else W-pad-button-4
                val span=(W-button-pad*2-8)/3
                val x0=if(side)pad+button+8 else pad
                shutter(x)
                lowerKey("Review","Take",x0,span)
                lowerKey("Lens","1×",x0+span,span)
                val fan=lowerKey("Fan",if(expanded)"Close" else "QMAIN",x0+2*span,span,sel=true)
                fan.contentDescription="QMAIN fan, tap or drag"
                val wideArc=!mini && W>=335
                if(expanded){
                    val arc=min(170f,min((H-top-148)*.85f,W*.54f))
                    val names=listOf("Exposure","Picture",context,"QMAIN")
                    names.forEachIndexed{i,n->
                        val angle=(12+i*24)*Math.PI/180
                        val lx=if(wideArc)(x+button/2+(if(side)1 else -1)*arc*cos(angle)-31).roundToInt().coerceIn(0,W-62) else pad+i*available/4
                        val ly=if(wideArc)(bottom-14-arc*sin(angle)).roundToInt() else y
                        lowerKey(n,listOf("EV","LUT",label,"Tools")[i],lx,if(wideArc)62 else available/4,ly,true).background=plate52()
                    }
                }
                if(context=="Tracking" && !expanded)lowerKey(context,label,pad,100,top+56).background=plate52()
            }
            "SIGNAL"->{
                row("Review","Inspect","Exposure","EV","Lens","1×","QMAIN","QMAIN")
                place("Scopes","LUMA",pad,top+57,86,64,true)
                lowerKey(context,label,W-pad-78,78,top+57).background=plate52()
            }
            else->{
                row("Lens","1×","Mark","Mark","Review","Cuts","QMAIN","QMAIN")
                lowerKey("Sources","Source",pad,available/3,y,true)
                lowerKey(context,label,pad+available/3,available/3,y)
                if(context!="Output")lowerKey("Output","Output",pad+available*2/3,available/3,y)
                else lowerKey("Picture","LUT",pad+available*2/3,available/3,y)
                footer+=48
            }
        }
        if(previewStyle!=null){
            val barY=H-footer-52
            for((i,s)in listOf("Cancel","Next","Apply").withIndex()){
                place(s,if(s=="Apply")"Apply" else if(s=="Next")"Next  ›" else s,pad+i*available/3,barY,available/3,48,i==2).background=plate52()
            }
        }
        cap=H-footer
        backState()
    }
    private fun showFan(){if(!expanded){expanded=true;layoutNow()}}
    fun plate52()=GradientDrawable().apply{setColor(0xf0111e2b.toInt());cornerRadius=px(9).toFloat();setStroke(1,0xff496070.toInt())}
    fun bottomLimit()=px(if(cap>0)cap else H-90)
    private fun update(id:String,s:String){
        val b=words[id]?:return
        if(b.text.toString()!=s)b.text=s
    }
    private fun fpage52()=page.name=="INTERVIEW"
    private fun observe(now:Long){
        val active=rolling
        if(expanded && active!=began){expanded=false;layoutNow()}
        if(active!=began){
            began=active
            if(active && previewStyle!=null)sample(null)
            tell(if(active)"Recording" else "Finishing take",if(active)"Record" else "Stop")
        }
        if(fpage52()){
            val st=InterviewQueue49.state(a)
            val job=st.getString("latest","").orEmpty()
            val progress=st.getInt(job+"percent",-2)
            if(!active&&job.isNotEmpty()){
                if(job==lastJob&&lastPct in 0..99 && progress==100)tell("Three videos ready","Export")
                if(progress==-1 && lastPct!=-1)tell("Export needs attention","Error")
                workText=when(progress){
                    in 0..99 -> "Export   $progress%   "+st.getString(job+"eta","")
                    -1 -> "Analysis failed   ·   Tap Guest"
                    else -> ""
                }
                lastJob=job;lastPct=progress
            }else workText=""
        }
        val frame=main?.readings27?.sample()
        val trackOn=main?.readings27?.enabled==true
        if(trackOn){
            val ok=frame!=null && frame.active>=0
            if(sign==null){if(ok)sign=true}
            else if(sign==ok)transition=0
            else if(transition==0L)transition=now
            else if(now-transition>if(ok)400L else 1400L){
                sign=ok;transition=0
                tell(if(ok)"Tracking resumed" else "Tracking paused",if(ok)"Found" else "Lost")
            }
            update("Tracking",if(ok)"G"+frame!!.track+"   •" else "Search")
        }else update("Tracking","Guest")
        feed.event?.let{
            if(prevEvent!==it && now<it.until && (it.failed || it.saved!=null)){
                tell(it.label,if(it.failed)"Error" else "Saved")
            }
            prevEvent=it
        }
        if(now>checkTime){
            checkTime=now+2300
            val next=when{
                a.filesDir.usableSpace<400000000L->"Low storage"
                Build.VERSION.SDK_INT>=29 && a.getSystemService(android.os.PowerManager::class.java)!!.currentThermalStatus>=3->"Device hot"
                else->""
            }
            if(next!="" && next!=alert)tell(next,"Storage")
            alert=next
        }
        val zoom=e.camera()?.cameraInfo?.zoomState?.value?.zoomRatio
        val read=main?.studioReadings()
        val ev=read?.get("Exposure compensation")
        val level=feed.level?.takeIf{active}?.let{(20*log10(it.coerceAtLeast(.0001))).roundToInt().toString()+" dB"}?:read?.get("Movie audio")?:(a as? DevelopUgandaLiveActivity)?.mic52()?:"—"
        val dims=feed.dimensions?.replace(" ","")?.substringAfter("×")?.takeIf{it.length<6}?.plus("p")
        update("Mode",page.name+"  ▾\n"+e.mode().title)
        update("Audio","MIC\n"+level)
        update("Format",if(e.mode().still)"Photo" else RecordingResolution.owner23(a)?.finder52()?:dims?:"Format")
        update("Status",if(active)clock27(feed.elapsed()) else if(alert!="")alert else if(e.camera()==null)"Starting" else "Ready  ›")
        words["Status"]?.setTextColor(if(active||alert!="")0xffff9985.toInt() else accent)
        update("Exposure",if(ev==null||ev=="—")"EV" else "EV  "+ev)
        update("Lens",if(zoom==null)"Lens" else String.format(Locale.US,if(style.name=="BRASS")(read?.get("Lens and focal length")?.takeUnless{it=="—"}?:"Lens")+"   %.2f×   ▾" else "%.1f×",zoom))
        words["Shutter"]?.contentDescription=if(active)"Stop" else if(e.mode().still)"Take photo" else "Record"
        if(style.name=="SIGNAL"||sheet.page=="Scopes"){
            if(now-prevScope>(if(active)1450 else 760) && alert.isEmpty() && !a.isFinishing && a.hasWindowFocus() && !(active && fpage52())){
                prevScope=now
                runCatching{(e.preview as? PreviewView)?.bitmap?.let{
                    Canvas(probe).drawBitmap(it,null,Rect(0,0,96,54),null);it.recycle()
                    probe.getPixels(colours,0,96,0,0,96,54);scope.fill(0)
                    for(c in colours)scope[(((c shr 16 and 255)*54+(c shr 8 and 255)*183+(c and 255)*19) shr 11).coerceIn(0,31)]++
                    scopeCount=colours.size;freshScope=now
                }}
            }
        }
    }
    override fun run(){
        removeCallbacks(this)
        if(!isAttachedToWindow||a.isFinishing||a.isDestroyed)return
        maintain()
        if(!classic&&visibility==VISIBLE){compose();observe(SystemClock.elapsedRealtime());invalidate()}
        postDelayed(this,if(rolling)200 else 360)
    }
    override fun onAttachedToWindow(){
        super.onAttachedToWindow()
        viewTreeObserver.addOnPreDrawListener(clean52)
        post(this)
    }
    override fun onDetachedFromWindow(){
        if(viewTreeObserver.isAlive)viewTreeObserver.removeOnPreDrawListener(clean52)
        quietDisplay=false;restore();removeCallbacks(this);back.remove();sheet.close();super.onDetachedFromWindow()
    }
    override fun onSizeChanged(w:Int,h:Int,oldw:Int,oldh:Int){super.onSizeChanged(w,h,oldw,oldh);post{layoutNow();sheet.reflow()}}
    override fun dispatchTouchEvent(event:MotionEvent):Boolean{
        if(event.actionMasked==MotionEvent.ACTION_DOWN){
            hand=false
            val fan=words["Fan"]
            val x=event.x-lower.x;val y=event.y-lower.y
            dragTop52=if(!sheet.active && fan!=null && x>=fan.left && x<fan.right && y>=fan.top && y<fan.bottom)fan.top.toFloat() else Float.NaN
        }
        if(!dragTop52.isNaN()){
            val x=event.x-lower.x;val y=event.y-lower.y
            if(!hand && event.actionMasked==MotionEvent.ACTION_MOVE && y<dragTop52-px(9)){
                hand=true
                val stop=MotionEvent.obtain(event);stop.action=MotionEvent.ACTION_CANCEL
                super.dispatchTouchEvent(stop);stop.recycle();showFan()
            }
            if(hand){
                if(event.actionMasked==MotionEvent.ACTION_UP || event.actionMasked==MotionEvent.ACTION_CANCEL){
                    if(event.actionMasked==MotionEvent.ACTION_UP){
                        val code=words.entries.firstOrNull{(k,b)->k in listOf("Exposure","Picture","Focus","Output","Timing","Clips","Tracking","QMAIN")&&x>=b.left&&x<b.right&&y>=b.top&&y<b.bottom}?.key
                        if(code!=null)dispatch(code)
                    }
                    hand=false;dragTop52=Float.NaN
                }
                return true
            }
        }
        if(event.actionMasked==MotionEvent.ACTION_DOWN)consumeOutside=false
        if(consumeOutside)return true
        if(sheet.active){
            if(event.actionMasked==MotionEvent.ACTION_DOWN){
                val key=words.values.any{v->event.x-lower.x>=v.left && event.x-lower.x<v.right && event.y>=v.top && event.y<v.bottom}
                sheet.outside(event)
                if(!sheet.active && !key){consumeOutside=true;return true}
            }
            sheet.touch(event)
        }
        return super.dispatchTouchEvent(event)
    }
    override fun onDraw(c:Canvas){
        if(classic||W==0)return
        c.save();c.translate(lower.translationX,0f);c.scale(d,d)
        val p=graph
        fun bar(l:Int,t:Int,r:Int,b:Int,col:Int=0xeb09131e.toInt()){
            p.color=col;p.style=Paint.Style.FILL;c.drawRect(l.toFloat(),t.toFloat(),r.toFloat(),b.toFloat(),p)
        }
        fun type(s:String,x:Int,y:Int,size:Float=11f,col:Int=accent){
            p.color=col;p.textSize=size;p.style=Paint.Style.FILL;p.typeface=Typeface.create("sans-serif-medium",0);c.drawText(s,x.toFloat(),y.toFloat(),p)
        }
        bar(0,0,W,top+50);bar(0,H-footer,W,(height/d).toInt())
        bar(0,H-footer,W,H-footer+1,0x995d7082.toInt())
        val shutter=words["Shutter"]
        if(shutter!=null){
            val x=(shutter.x+shutter.width/2)/d;val y=(shutter.y+shutter.height/2)/d
            val r=shutter.height/d/2-3
            if(r>4){
                p.color=Color.WHITE;p.style=Paint.Style.STROKE;p.strokeWidth=2f
                c.drawCircle(x,y,r,p);p.style=Paint.Style.FILL
                p.color=if(e.mode().still)Color.WHITE else 0xfffb5148.toInt()
                if(rolling)c.drawRoundRect(x-11,y-11,x+11,y+11,3f,3f,p) else c.drawCircle(x,y,r-5,p)
            }
        }
        when(style.name){
            "BRASS"->{
                for(i in -12..12){val x=W*3/4+i*W/62;val y=H-footer+42;bar(x,y-if(i%4==0)7 else 3,x+1,y,if(i==0)accent else 0xff8393a3.toInt())}
                bar(W/2,H-footer+10,W/2+1,H-footer+38,0x66556677)
            }
            "VALVE"->{
                val start=top+63;val end=H-footer-15
                bar(10,start,43,end);type("dB",18,start+17)
                for(i in 0..23){val y=end-12-i*(end-start-38)/24
                    bar(17,y-3,36,y,if(rolling && feed.level!=null && feed.history.last()*24>i)if(i>20)0xffee6345.toInt() else accent else 0xff435267.toInt())}
                for(i in 0..40)bar(12+i*(W-24)/40,H-footer+5,13+i*(W-24)/40,H-footer+if(i%5==0)15 else 9,if(i%5==0)accent else 0xff677588.toInt())
                if(rolling)bar(12,H-footer+3,12+((W-24)*(feed.elapsed()%60000)/60000).toInt(),H-footer+5,accent)
                for(k in listOf("Lens","Exposure"))words[k]?.let{bar((it.x/d).toInt(),(it.y/d).toInt(),W,(it.y/d).toInt()+48)}
            }
            "MATRIX"->for((i,id) in listOf("Prepare","Shoot","Direct").withIndex())words[id]?.let{
                val x=(it.x/d).toInt();val y=(it.y/d).toInt()
                bar(x+2,y+2,x+(it.width/d).roundToInt()-2,y+46,0xf51c273a.toInt());bar(x+2,y+2,x+4,y+46,accent)
            }
            "SIGNAL"->words["Scopes"]?.let{
                val x=(it.x/d).toInt();val y=(it.y/d).toInt()
                bar(x,y,x+86,y+64);val max=scope.maxOrNull()?.coerceAtLeast(1)?:1
                if(hasScope)for(i in scope.indices)bar(x+10+i*2,y+60-20*scope[i]/max,x+12+i*2,y+60,accent)
                if(hasScope && scope.last()>scopeCount/20)type("HIGH",x+6,y+14,10f,0xffffaf58.toInt())
            }
            "RELAY"->{
                bar(0,H-footer,W/3,H-footer+2,accent)
                bar(W/3,H-footer,2*W/3,H-footer+2,0xff95a2ad.toInt())
                bar(2*W/3,H-footer,W,H-footer+2,0xff688497.toInt())
                bar(12,top+61,144,top+87);type(if(rolling)"●  LOCAL REC" else "○  PREVIEW",22,top+78)
            }
            else->Unit
        }
        val info=previewStyle?.let{"Preview   /   "+skinName52(it)}?:alert.ifEmpty{if(rolling)feed.audioWarning.orEmpty() else ""}.ifEmpty{if(SystemClock.elapsedRealtime()<until)flash else workText}
        if(info.isNotEmpty()){
            val y=top+when(style.name){"RELAY"->94;"SIGNAL","ORBIT"->126;else->57}
            val x=(W-232)/2
            bar(x,y,x+232,y+30);type(info.take(33),x+8,y+20,12f)
        }
        c.restore()
    }
}
internal fun skinName52(k:Instrument30)=when(k.name){"BRASS"->"Brass 35";"MATRIX"->"Studio Keys";"ORBIT"->"Orbit";"RELAY"->"Teal Relay";"SIGNAL"->"Signal Box";else->"Amber VU"}
