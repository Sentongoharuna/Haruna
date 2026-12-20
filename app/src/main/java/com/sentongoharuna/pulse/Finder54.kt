package com.sentongoharuna.pulse

import android.app.Activity
import android.content.*
import android.graphics.*
import android.net.Uri
import android.os.*
import android.view.*
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.camera.view.PreviewView
import java.util.Locale
import kotlin.math.*

/** A reversible control surface. The underlying camera still owns preview, focus, sound,
 * capture, settings, permissions and media. Only actual control targets take touch events. */
internal class Finder54(val island:LiveIsland,private val deck:View):FrameLayout(island.engine.a),Runnable{
    val e=island.engine
    val a=e.a
    val p=e.p
    val live get()=e.main?.readings27
    val feed=e.feed
    val prefs=e.prefs
    val jobs=InterviewQueue49.state(a)
    val ex get()=a.exposureEngine()
    val shooting get()=feed.recording
    val now get()=SystemClock.elapsedRealtime()
    val selected get()=InterfaceSkin.active(a).instrument30
    var trial:Instrument30?=null
    val skin get()=trial ?: selected ?: Instrument30.BRASS
    val scope get()="du54."+p.name+"."+skin.name+"."
    val leftHand get()=flag("left")
    val wide get()=width>=dp(600)
    val accent get()=skin.accent
    val mist=0xffc1d5e6.toInt()
    val mint=0xff74ebc7.toInt()
    val warn=0xffffb390.toInt()
    val chrome=FrameLayout(a)
    val tray=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL;isClickable=true;tag="f54_panel";visibility=GONE}
    val body=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL}
    val scroll=ScrollView(a).apply{addView(body)}
    val back=object:OnBackPressedCallback(false){override fun handleOnBackPressed(){dismiss()}}
    val graph=Optics54(this)
    val shutter=Trigger54(this)
    var panel=""
    var pin=false
    var clean=false
    var active=false
    var focusX=.5f
    var focusY=.5f
    var hand=false
    var lastTouch=0L
    var moving=false
    var level=0
    var upper=0
    var lower=0
    var inset=0
    var basic=0
    var below=false
    var previous:Instrument30?=null
    var rolling=false
    var warning=""
    var power="—"
    var space="—"
    var memory="—"
    var warmth="—"
    var healthAt=0L
    var changeAt=0L
    var seen=false
    var lost=false
    var lostAt=0L
    var progress=-1
    private var banner54=""
    var undo:(()->Unit)?=null
    var restore=""
    var point=false
    var shade=140
    var group=0
    var assign=-2
    val items=linkedMapOf<String,TextView>()
    val updaters=mutableListOf<()->Unit>()
    val releases=mutableListOf<()->Unit>()
    val old=mutableMapOf<View,Int>()
    private val monitors=mutableMapOf<View,Float>()
    private fun restoreMonitors(){
        monitors.forEach{(v,value)->v.alpha=value}
        monitors.clear()
    }
    val tagged=listOf("camera_mode_settings","v287_main_q_button","develop_uganda_v235_live_grade_panel",
        "v250_left_edge_zone","v250_right_edge_zone","f12_identity_badge","f12_status_strip","main_exposure_status",
        "du.live.coach","v237_live_top_panel","v237_live_output_status","sk30_zoom","sk30_ev","camera_open_workflow",
        "gi4_professional_record_tally","du_live_shutter","m4_record","camera_resolution","m4_current","v237_camera_deck")
    fun dp(n:Int)=e.dp(n)
    fun flag(key:String,default:Boolean=false)=prefs.getBoolean(scope+key,default)
    fun num(key:String,default:Int)=prefs.getInt(scope+key,default)
    fun str(key:String,default:String="")=prefs.getString(scope+key,default).orEmpty()
    fun put(k:String,v:Any){prefs.edit().apply{when(v){is String->putString(scope+k,v);is Int->putInt(scope+k,v);is Boolean->putBoolean(scope+k,v)}}.apply()}
    fun tint(k:String,value:Int)=num("ink."+k,value)
    fun tip(s:String)=Toast.makeText(a,s,Toast.LENGTH_SHORT).show()
    fun fmt(f:String,vararg v:Any)=String.format(Locale.US,f,*v)
    fun <T:View> find(key:String):T?=a.window.decorView.findViewWithTag<T>(key)
    fun feedback(name:String="Select",force:Boolean=false){
        if((shooting || name=="Start" || name=="Stop") && !flag("buzzRec") && !force)return
        val n=num("haptics",2)
        if(n==0 || !flag("buzz."+name,true) || !IslandOptions(prefs,p).on("haptic"))return
        val kind=when{
            n==1->HapticFeedbackConstants.CLOCK_TICK
            name in listOf("Loss","Storage","Error")->if(Build.VERSION.SDK_INT>=30)17 else 0
            name=="Stop"->HapticFeedbackConstants.LONG_PRESS
            name in listOf("Saved","Export","Lock","Recovered","Start")->if(Build.VERSION.SDK_INT>=30)16 else 3
            name=="Step"->HapticFeedbackConstants.CLOCK_TICK
            n==3->HapticFeedbackConstants.LONG_PRESS
            else->HapticFeedbackConstants.VIRTUAL_KEY
        }
        performHapticFeedback(kind)
    }
    fun paintKey(s:String,id:String,size:Int=13,ink:Int=Color.WHITE,doIt:()->Unit):TextView{
        return TextView(a).apply{
            isHapticFeedbackEnabled=false
            tag="f54_"+id;text=s;gravity=Gravity.CENTER;isFocusable=true
            typeface=Typeface.create(listOf("sans-serif","sans-serif-medium","monospace","sans-serif-condensed","sans-serif-light")[num("font",0).coerceIn(0,4)],0)
            textSize=(size+num("size",0)).toFloat();includeFontPadding=false
            setTextColor(ink);minHeight=dp(48);minWidth=dp(48)
            setPadding(dp(3),0,dp(3),0)
            setOnClickListener{
                if(flag("motion",true)){
                    animate().cancel();scaleX=.94f;scaleY=.94f
                    animate().scaleX(1f).scaleY(1f).setDuration(125L).start()
                }
                if(id!="record")feedback()
                lastTouch=now
                doIt()
            }
        }
    }
    fun row(box:LinearLayout=body)=LinearLayout(a).also{box.addView(it,-1,-2);it.gravity=Gravity.CENTER_VERTICAL}
    fun key(r:LinearLayout,s:String,id:String=s,on:Boolean=false,w:Float=1f,action:()->Unit)=
        paintKey(s,id,13,if(on)accent else Color.WHITE,action).also{
            it.background=a.plate15(if(on)0x362a7dad else 0x25172432,if(on)accent else 0x75668196,10)
            r.addView(it,LinearLayout.LayoutParams(0,-2,w).apply{setMargins(dp(2),dp(2),dp(2),dp(2))})
        }
    fun info(s:String,ink:Int=mist,size:Int=13)=TextView(a).apply{
        text=s;setTextColor(ink);textSize=(size+num("size",0)).toFloat();setPadding(dp(8),dp(7),dp(8),dp(7));body.addView(this,-1,-2)
    }
    fun watch(fn:()->String){
        val t=info(fn())
        updaters+={val s=fn();if(s!=t.text)t.text=s}
    }
    fun toggle(title:String,id:String,on:Boolean,change:(Boolean)->Unit){
        val pos=scroll.scrollY
        key(row(),title+"      "+if(on)"ON" else "OFF",id,on){
            change(!on);feedback("Saved");if(panel.isNotEmpty()){show(panel);scroll.post{scroll.scrollTo(0,pos)}}
        }
    }
    fun option(title:String,id:String,default:Boolean=false)=toggle(title,id,flag(id,default)){put(id,it);layoutKeys()}
    fun scale(title:String,steps:Int,value:Int,describe:(Int)->String,applyValue:(Int)->Unit){
        if(steps<=0){info(title+"    "+describe(0));return}
        val t=info(title+"    "+describe(value.coerceIn(0,steps)),accent,16)
        val r=row()
        val bar=SeekBar(a).apply{max=steps;progress=value.coerceIn(0,steps);contentDescription=title;tag="scale54_"+title}
        var previous=bar.progress
        fun commit(){if(previous!=bar.progress){previous=bar.progress;applyValue(previous)}}
        fun adjust(d:Int){bar.progress=(bar.progress+d).coerceIn(0,steps);commit()}
        key(r,"−",title+"Less"){adjust(-1)}
        r.addView(bar,LinearLayout.LayoutParams(0,dp(48),3f))
        key(r,"+",title+"More"){adjust(1)}
        bar.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
            override fun onProgressChanged(b:SeekBar,n:Int,user:Boolean){
                t.text=title+"    "+describe(n);lastTouch=now
                if(user){feedback("Step");if(!moving)commit()}
            }
            override fun onStartTrackingTouch(b:SeekBar){moving=true}
            override fun onStopTrackingTouch(b:SeekBar){moving=false;commit()}
        })
    }
    private val listener=ViewTreeObserver.OnPreDrawListener{
        if(active && e.host.childCount!=basic)conceal()
        if(active && shooting && e.host.indexOfChild(this)!=e.host.childCount-1)bringToFront()
        if(active)for(v in old.keys)if(v.visibility==VISIBLE)v.visibility=INVISIBLE
        true
    }
    private fun conceal(){
        val host=e.host
        fun hide(v:View?){
            if(v==null || v===host || v===this || v===e.preview || v===live)return
            if(v.visibility==VISIBLE){old.putIfAbsent(v,VISIBLE);v.visibility=INVISIBLE}
        }
        hide(deck);hide(island)
        // Both controls are installed on the window content, outside the preview host.
        hide(find<View>("camera_mode_settings"));hide(find<View>("du.live.coach"))
        if(!clean && flag("monitorOverlay"))restoreMonitors()else{
            fun legacy(v:View){
                if(v===this || v===e.preview || v===deck || v===island)return
                if(v is DevelopUgandaDirectorOverlayView || v is DevelopUgandaV255ProMonitorView){
                    monitors.putIfAbsent(v,v.alpha);v.alpha=0f
                }else if(v is ViewGroup)for(i in 0 until v.childCount)legacy(v.getChildAt(i))
            }
            legacy(host)
        }
        island.isHapticFeedbackEnabled=false
        for(id in listOf("gi4_professional_record_tally","du_live_shutter","m4_record"))host.findViewWithTag<View>(id)?.isHapticFeedbackEnabled=false
        for(id in tagged){
            var v=host.findViewWithTag<View>(id)?:continue
            while(v.parent is View && v.parent!==host)v=v.parent as View
            if(v.parent===host && v!==this && (v !is ViewGroup || !ancestor(v,e.preview)))hide(v)
        }
        basic=host.childCount
    }
    private fun ancestor(v:View,c:View):Boolean{
        var u=c.parent
        while(u is View){if(u===v)return true;u=u.parent}
        return false
    }
    fun start(){
        tag="finder54";e.host.addView(this,LayoutParams(-1,-1))
        addView(graph,LayoutParams(-1,-1));addView(chrome,LayoutParams(-1,-1));addView(tray);addView(shutter)
        (a as? ComponentActivity)?.onBackPressedDispatcher?.addCallback(back)
        post(this)
    }
    override fun onAttachedToWindow(){
        super.onAttachedToWindow();viewTreeObserver.addOnPreDrawListener(listener);removeCallbacks(this);post(this)
    }
    override fun onDetachedFromWindow(){
        removeCallbacks(this);if(viewTreeObserver.isAlive)viewTreeObserver.removeOnPreDrawListener(listener)
        back.remove();unload();graph.release();super.onDetachedFromWindow()
    }
    fun unload(){updaters.clear();releases.forEach{it()};releases.clear();body.removeAllViews()}
    fun dismiss(){
        unload();panel="";pin=false;below=false;moving=false;tray.visibility=GONE;back.isEnabled=false
        if(trial!=null){trial=null;layoutKeys()}
        graph.invalidate()
    }
    fun launch(block:()->Unit){
        if(shooting || !island.canOpenWorkflow()){tip("Finish this take first");return}
        dismiss();block()
    }
    fun press(id:String){
        val v=find<View>(id)
        if(v?.isClickable==true && v.isEnabled)v.performClick() else tip("Unavailable for this camera or mode")
    }
    fun record(){
        if(trial!=null || (!shooting && panel.isNotEmpty()))dismiss()
        when(a){
            is DevelopUgandaCameraActivity->a.pressStudioRecord()
            is DevelopUgandaLiveActivity->press("du_live_shutter")
            else->press("m4_record")
        }
    }
    override fun onSizeChanged(w:Int,h:Int,ow:Int,oh:Int){super.onSizeChanged(w,h,ow,oh);post{layoutKeys();if(panel!="")position()}}
    fun place(v:View,x:Int,y:Int,w:Int,h:Int,parent:FrameLayout=chrome){
        val lp=LayoutParams(w,h).apply{leftMargin=x;topMargin=y}
        if(v.parent===parent)v.layoutParams=lp else parent.addView(v,lp)
    }
    fun layoutKeys(){
        if(!active || width<=0 || height<=0)return
        chrome.removeAllViews();items.clear();previous=skin;conceal()
        val ins=rootWindowInsets
        inset=max(dp(6),max(ins?.systemWindowInsetLeft?:0,ins?.systemWindowInsetRight?:0))
        upper=max(dp(8),ins?.systemWindowInsetTop?:0)
        level=dp(num("density",52))
        lower=height-max(dp(8),ins?.systemWindowInsetBottom?:0)-dp(64)
        val w=width-2*inset
        val base=width/2
        val recWidth=dp(num("recordSize",64))
        val sy=lower
        val centre=base+dp(num("offset",0)).coerceIn(-max(0,(w-recWidth)/2-dp(96)),max(0,(w-recWidth)/2-dp(96)))
        place(shutter,centre-recWidth/2,sy,recWidth,dp(64),this)
        fun strip(ids:List<String>,x:Int,y:Int,span:Int,height:Int,framed:Boolean=false){
            if(ids.isEmpty())return
            val strip=LinearLayout(a).apply{orientation=LinearLayout.HORIZONTAL}
            if(framed)strip.background=a.plate15(Color.argb(shade,8,16,24),0x55678ca3,14)
            place(strip,x,y,span,height)
            for(id in ids){
                val v=paintKey(id,id,if(id in listOf("QMAIN","LUTs"))13 else 12){route(id)}
                if(id=="Fan")fanGesture(v)
                if(id=="Meters")v.contentDescription="Audio level and microphone controls"
                if(id=="Scopes")v.contentDescription="Enlarge live exposure scope"
                if(skin==Instrument30.MATRIX && !framed)v.background=a.plate15(0xb30f2234.toInt(),0x80567388.toInt(),5)
                v.maxLines=2;v.ellipsize=android.text.TextUtils.TruncateAt.END
                if(Build.VERSION.SDK_INT>=26)v.setAutoSizeTextTypeUniformWithConfiguration(10+num("size",0),14+num("size",0),1,android.util.TypedValue.COMPLEX_UNIT_SP)
                strip.addView(v,LinearLayout.LayoutParams(0,-1,if(id=="Camera")1.32f else if(id=="Status")1.24f else 1f))
                items[id]=v
            }
        }
        val top=if(clean)listOf("Status","Mic","Frame")else listOf("Camera","Format","Status","Mic")
        strip(top,inset,upper,w,level,true)
        if(!clean){
            val n=when(p){Cam19.INTERVIEW->"Guest";Cam19.LIVE->"Direct";Cam19.TIKTOK->"Retake";Cam19.STATUS->"Trim";else->"Review"}
            val l=if(skin==Instrument30.ORBIT)"Fan" else "LUTs"
            val baseStrip=View(a).apply{background=a.plate15(Color.argb(max(166,shade),8,16,24),0x38678ca3,14)}
            place(baseStrip,inset,sy,w,dp(64))
            val sides=if(leftHand)listOf("Flip",n,l,"QMAIN")else listOf("QMAIN",l,n,"Flip")
            strip(sides.take(2),inset,sy,centre-inset-recWidth/2,dp(64))
            strip(sides.takeLast(2),centre+recWidth/2,sy,width-inset-centre-recWidth/2,dp(64))
            val slots=str("slots","Lens|ISO|Shutter|White|EV").split("|").filter{it.isNotBlank() && flag("show."+it,it!="EV")}
            val ys=sy-level-dp(3)
            if(slots.isNotEmpty())strip(slots,inset,ys,w,level,true)
            if(skin==Instrument30.MATRIX){
                val keys=bank(1).take(3)
                if(wide)keys.forEachIndexed{i,k->strip(listOf(k),if(leftHand)inset else width-inset-dp(126),upper+level+dp(14+i*54),dp(126),dp(50))}
                else strip(listOf("Prepare","Shoot","Direct"),inset,ys-dp(50),w,dp(48),true)
            }
            if(skin==Instrument30.RELAY)strip(listOf("Source","Output","Cut","Mark"),inset,upper+level+dp(4),w,dp(48),true)
            if(skin==Instrument30.VALVE || skin==Instrument30.SIGNAL){
                val id=if(skin==Instrument30.VALVE)"Meters" else "Scopes"
                val b=paintKey("",id){route(id)}
                b.contentDescription=id
                items[id]=b
                place(b,if(leftHand)inset else width-inset-dp(54),upper+level+dp(12),dp(54),min(dp(166),max(dp(48),ys-upper-level-dp(16))))
                if(skin==Instrument30.VALVE)strip(listOf("Mark"),if(leftHand)width-inset-dp(58) else inset,ys-dp(78),dp(58),dp(48),true)
            }
        }
        refreshKeys()
    }
    fun refreshKeys(){
        val readings=e.main?.studioReadings().orEmpty()
        val f=ex?.fresh
        val face=live?.sample()
        val key=jobs.getString("latest",null)
        val pct=key?.let{jobs.getInt(it+"percent",-1)}
        val pending=pct!=null && pct in 0..99
        val clock=if(shooting)clock27(feed.elapsed()).substringBefore('.') else ""
        val meter=feed.level?.let{if(it<=0)"Silent" else (20*log10(it)).roundToInt().toString()+" dB"}
        val msg=feed.event?.takeIf{it.until>now}?.label
        val event54=if(shooting)"record" else if(pending)"export" else msg.orEmpty()
        if(banner54!=event54){
            banner54=event54
            items["Status"]?.let{v->
                if(flag("motion",true)){v.animate().cancel();v.alpha=.6f;v.scaleX=.9f;v.animate().alpha(1f).scaleX(1f).setDuration(170).start()}
            }
        }
        val comp=if("EV" !in items) "  "+(readings["Exposure compensation"]?:"") else ""
        val labels=mapOf(
            "Camera" to (IslandDesk.name(p)+" ▾\n"+e.mode().title),
            "Format" to ((feed.dimensions ?: (find<View>("camera_resolution")?.contentDescription?.toString()?.substringAfterLast(". ")) ?: "Format")+"\n"+(feed.fps?.let{fmt("%.1f fps",it)}?:readings["Frame rate"]?:"Video")),
            "Status" to when{shooting->"● REC\n"+clock;pending->"Export\n"+pct+"%";msg!=null->msg;else->power+"   ▾\n"+space.substringBefore("   ")},
            "Mic" to ("MIC\n"+(meter?:readings["Movie audio"]?:if(shooting)"Check" else "Input")),
            "Frame" to "Show UI",
            "Lens" to ((readings["Lens and focal length"]?.takeUnless{it=="—"}?:"LENS")+"\n"+(e.camera()?.cameraInfo?.zoomState?.value?.zoomRatio?.let{MainZoomReading.ratio(it)}?:"—")),
            "ISO" to ("ISO"+if(ex?.manual==true)" · M\n"+(f?.iso?:"—")else "\n"+(f?.iso?:readings["ISO / gain"]?:"—")+comp),
            "Shutter" to ((if(ex?.manual==true)"TIME •\n" else "TIME\n")+(readings["Shutter speed"] ?: f?.shutter?.takeIf{it>0}?.let{"1/"+(1e9/it).roundToInt()} ?: "—")),
            "White" to ("WB"+(if(f?.whiteLocked==true)" •" else "")+"\n"+(readings["White balance"]?:"Adjust")),
            "EV" to ("EV"+(if(f?.locked==true)" •" else "")+"\n"+(readings["Exposure compensation"]?:ex?.ev?.toString()?:"—")),
            "Guest" to if(live?.enabled!=true)"Consent" else if(face==null || face.active<0)"Find face" else "Guest "+face.track,
            "Meters" to "","Scopes" to "")
        for((id,v)in items){
            val label=when{
                id=="Lens" && ex?.pinned==true->"AF LOCK\n"+labels["Lens"].orEmpty().substringAfterLast('\n')
                id=="ISO" && f?.locked==true && ex?.manual!=true->"AE LOCK\n"+(f.iso?:"—")
                id=="White" && f?.whiteLocked==true->"WB LOCK\n"+(readings["White balance"]?:"—")
                else->labels[id]?:id
            }
            if(v.text!=label)v.text=label
            v.setTextColor(when(id){
                "Status"->if(shooting)tint("Record",0xffff7878.toInt())else accent
                "Guest"->tint("Tracking",mint)
                "Mic"->if(feed.audioWarning==null)tint("Sound",Color.WHITE)else warn
                "Lens"->tint("Focus",accent)
                "EV","ISO","Shutter"->tint("Exposure",Color.WHITE)
                "QMAIN","Fan","Direct"->accent
                else->Color.WHITE
            })
        }
        shutter.contentDescription=if(shooting)"Stop recording" else if(e.mode().still)"Take photo" else "Record"
        shutter.invalidate()
    }
    fun resources54(){
        healthAt=now
        val free=a.filesDir.usableSpace
        space=fmt("%.1f GB",free/1e9)+"   "+feed.remaining(free).orEmpty()
        val m=android.app.ActivityManager.MemoryInfo()
        a.getSystemService(android.app.ActivityManager::class.java)?.getMemoryInfo(m)
        memory=fmt("%.1f GB available",m.availMem/1e9)
        val heat=if(Build.VERSION.SDK_INT>=29)a.getSystemService(PowerManager::class.java)?.currentThermalStatus else null
        warmth=listOf("Normal","Light","Moderate","Severe","Critical","Emergency","Shutting down").getOrNull(heat?:-1)?:"Unavailable"
        val b=a.getSystemService(BatteryManager::class.java)?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        power=if(b!=null && b in 0..100)"$b%" else "Battery"
        val oldWarning=warning
        warning=when{
            free<300_000_000L->"Storage low"
            (heat?:0)>=3->"Device hot"
            m.lowMemory->"Low memory"
            feed.audioStall54->"Audio clock stalled"
            !feed.audioWarning.isNullOrBlank()->feed.audioWarning.orEmpty()
            (feed.gaps?:0L)>0->"Frame gaps   "+feed.gaps
            else->""
        }
        if(warning.substringBefore("   ")!=oldWarning.substringBefore("   ") && warning!="")feedback(if(warning=="Storage low")"Storage" else "Error")
        val k=jobs.getString("latest",null)
        val pct=jobs.getInt(k+"percent",-1)
        if(progress in 0..99 && pct==100)feedback("Export")
        progress=pct
    }
    override fun run(){
        removeCallbacks(this)
        if(!isAttachedToWindow || a.isDestroyed || a.isFinishing)return
        val table=e.main?.tabletop?.active==true || (a as? DevelopUgandaLiveActivity)?.tabletop?.active==true
        val enabled=prefs.getBoolean("quiet54",false) && !table
        if(enabled!=active){
            active=enabled
            if(enabled){visibility=VISIBLE;conceal();layoutKeys()}
            else{
                restoreMonitors();island.isHapticFeedbackEnabled=true
                for(id in listOf("gi4_professional_record_tally","du_live_shutter","m4_record"))find<View>(id)?.isHapticFeedbackEnabled=true
                dismiss();old.forEach{(v,i)->if(v.visibility==INVISIBLE)v.visibility=i};old.clear()}
        }
        if(!enabled)visibility=GONE
        if(active){
            val external=e.visible || find<View>("live21_sheet")?.isShown==true || find<View>("p31_close")?.isShown==true ||
                find<View>("studio_review")?.isShown==true
            visibility=if(external && !shooting)INVISIBLE else VISIBLE
        }
        if(active && hasWindowFocus()){
            if(now-healthAt>1400)resources54()
            if(rolling!=shooting){rolling=shooting;feedback(if(rolling)"Start" else "Stop")}
            if(previous!=skin || items.isEmpty() || upper!=max(dp(8),rootWindowInsets?.systemWindowInsetTop?:0))layoutKeys()
            if(now-changeAt>800){changeAt=now;conceal()}
            if(live?.enabled==true){
                val have=(live?.sample()?.active?:-1)>=0
                if(have!=seen){seen=have;lostAt=now}
                if(seen && lost && now-lostAt>600){lost=false;feedback("Recovered")}
                if(!seen && !lost && lostAt!=0L && now-lostAt>1400){lost=true;feedback("Loss")}
            }
            if(panel.isNotEmpty() && !pin && !moving && !hand && now-lastTouch>num("idle",8)*1000L &&
                a.getSystemService(android.view.accessibility.AccessibilityManager::class.java)?.isTouchExplorationEnabled!=true &&
                body.findFocus() !is EditText && !body.hasFocus())dismiss()
            graph.sample();refreshKeys();updaters.toList().forEach{it()}
        }
        postDelayed(this,if(active && hasWindowFocus())260 else 550)
    }
    override fun dispatchTouchEvent(ev:MotionEvent):Boolean{
        lastTouch=now
        if(ev.actionMasked==MotionEvent.ACTION_DOWN){
            hand=true
            if(panel.isNotEmpty() && !tray.hit(ev) && !shutter.hit(ev)){dismiss();hand=false;return true}
            if(point && !shutter.hit(ev)){point=false;focusX=ev.x/width;focusY=ev.y/height;postDelayed({show("Focus")},160);hand=false;return false}
        }
        if(ev.actionMasked==MotionEvent.ACTION_CANCEL || ev.actionMasked==MotionEvent.ACTION_UP)hand=false
        val handled=super.dispatchTouchEvent(ev)
        if(!handled)hand=false
        return handled
    }
    fun View.hit(ev:MotionEvent)=ev.x>=x && ev.y>=y && ev.x<x+width && ev.y<y+height
    fun focused(x:Float,y:Float){
        if(active && !clean && panel.isEmpty() && flag("focusTips",true)){
            focusX=x;focusY=y;show("Focus")
        }
    }
    fun position(){
        val bounds=panelBounds54()
        place(tray,bounds.left,bounds.top,bounds.width(),bounds.height(),this)
    }
    fun show(name:String){
        if(name=="")return
        val new=panel!=name
        if(trial!=null && name!="Preview"){trial=null;layoutKeys()}
        val offset=if(new)0 else scroll.scrollY
        unload();(scroll.parent as? ViewGroup)?.removeView(scroll);tray.removeAllViews();panel=name;lastTouch=now;back.isEnabled=true;tray.visibility=VISIBLE
        tray.setPadding(dp(5),dp(3),dp(5),dp(3))
        tray.background=a.plate15(0xe7091522.toInt(),0xad7791a6.toInt(),16)
        val r=row(tray)
        if(name=="Preview"){
            key(r,skin.title+"   Apply","apply",true,2f){
                val next=InterfaceSkin.active(a).copy()
                skin.applyTo(next);InterfaceSkin.install(a,next);CameraLayout21.refresh30(a);feedback("Saved");dismiss();layoutKeys()
            }
            key(r,"Cancel"){dismiss()}
        }else{
            key(r,name,"title",true,2f){below=!below;position()}
            key(r,if(pin)"Pinned" else "Pin","pin",pin){pin=!pin;show(panel)}
            key(r,"Close","close"){dismiss()}
            tray.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
            populate(name)
        }
        position();scroll.post{scroll.scrollTo(0,offset)}
    }
}

