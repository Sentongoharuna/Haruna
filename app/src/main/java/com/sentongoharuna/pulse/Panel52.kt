package com.sentongoharuna.pulse

import android.graphics.*
import android.os.*
import android.view.*
import android.widget.*
import android.text.*
import androidx.camera.view.PreviewView
import java.util.Locale
import kotlin.math.*

internal class Panel52(val f:Finder52){
    private val a=f.a
    private val p=f.pref
    private val e=f.e
    private val main=f.main
    private val s get()=f.style.name+"."
    private fun dp(n:Int)=f.px(n)
    var page=""
        private set
    private var wrapper:LinearLayout?=null
    private lateinit var body:LinearLayout
    var pointX=-1f
    var pointY=-1f
    private var pinned=false
    private var pressed=false
    private var assign=""
    val active get()=wrapper!=null
    private val timer=Runnable{
        val talk=a.getSystemService(android.view.accessibility.AccessibilityManager::class.java)?.isTouchExplorationEnabled==true
        if(!pinned&&!pressed&&!talk && wrapper?.isInTouchMode!=false && a.hasWindowFocus() && wrapper?.findFocus() !is EditText)close()
    }
    fun reset(){
        f.removeCallbacks(timer)
        val timeout=p.getInt(s+"timeout",10)
        if(timeout>0 && page !in listOf("Search","Signals","Skins","Assign","Readings","Layout"))f.postDelayed(timer,timeout*1000L)
    }
    fun touch(m:MotionEvent){
        pressed=m.actionMasked!=MotionEvent.ACTION_CANCEL&&m.actionMasked!=MotionEvent.ACTION_UP
        reset()
    }
    fun outside(m:MotionEvent){
        val v=wrapper?:return
        if(!pinned&&(m.x<v.left||m.x>v.right||m.y<v.top||m.y>v.bottom))close()
    }
    fun close(){
        f.removeCallbacks(timer)
        wrapper?.let{f.removeView(it)}
        wrapper=null;page="";pressed=false
        f.backState()
    }
    fun reflow(){
        val v=wrapper?:return
        val wide=f.width>=dp(610)
        val w=min(f.width-dp(20),dp(if(wide)355 else 410))
        val cap=f.bottomLimit()-dp(8)
        val inset=if(Build.VERSION.SDK_INT>=30)f.rootWindowInsets?.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()) else null
        val top=dp(54)+(inset?.top?:0)
        val maxH=max(dp(102),cap-top)
        val h=min(maxH,dp(if(page=="Focus")280 else if(page in listOf("QMAIN","Mode","Skins","Exposure","Search","Readings","Signals"))412 else 315))
        val right=when(f.style.name){"VALVE"->false;"ORBIT"->!f.side;"BRASS"->false;else->true}
        val left=if(!wide)(f.width-w)/2 else if(right)f.width-w-dp(12) else dp(12)
        val pos=if(page=="Focus" && pointY>0){
            val target=if(pointY>f.height/2)top else cap-h
            if(wide && pointX>=0) (if(pointX>f.width/2)dp(10) else f.width-w-dp(10)) to target else left to target
        }else left to if(f.style.name in listOf("VALVE","SIGNAL"))top else cap-h
        v.layoutParams=FrameLayout.LayoutParams(w,h).apply{leftMargin=pos.first;topMargin=pos.second}
    }
    private fun row()=LinearLayout(a).apply{gravity=Gravity.CENTER_VERTICAL;body.addView(this,-1,-2)}
    private fun text(x:String,tint:Int=0xffc4d5df.toInt()){
        body.addView(TextView(a).apply{setTextColor(tint);text=x;textSize=14f;setPadding(dp(10),dp(7),dp(8),dp(7))},-1,-2)
    }
    private fun key(r:LinearLayout,name:String,id:String=name,fn:()->Unit){
        val v=f.chip(name,14f)
        v.tag="tool52_"+id
        v.background=android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x337bafce),null,android.graphics.drawable.ColorDrawable(-1))
        v.setOnClickListener{reset();Touch52.pulse(v,"Select");fn()}
        r.addView(v,LinearLayout.LayoutParams(0,dp(50),1f))
    }
    private fun action(name:String,id:String=name,fn:()->Unit)=key(row(),name,id,fn)
    private fun open(fn:()->Unit){
        if(f.rolling){f.tell("Finish this take first");return}
        close();fn()
    }
    private fun press(tag:String)=open{f.press(tag)}
    private fun dial(name:String)=open{f.island.desk.show(name)}
    private val options=listOf("Lens","Focus","Exposure","Audio","Picture","Format","Scopes","Skins","Signals","Layout","Review","Tools 1–12","Settings","Control centre","Workflow","Advanced","Production","Clarity","Capture modes","Framing","Colour","Q camera","Statistics","Retake","Look comparison","History")
    private fun available()=options.filter{when(it){
        "Q camera"->f.page.name=="MAIN"
        "History"->f.page.name=="INTERVIEW"
        "Retake"->f.page.name in listOf("STATUS","TIKTOK")
        "Tools 1–12"->f.page.name=="MAIN"||f.page.name=="TIKTOK"
        else->true
    }}
    private fun favourites()=p.getString(s+"faves","")!!.split("|").filter{it in available()}.distinct()
    fun favourite(n:String){
        if(n !in available()){show("Layout");return}
        val fav=p.getString(s+"faves","")!!.split("|").filter{it.isNotEmpty()}.distinct().toMutableList()
        if(!fav.remove(n))fav.add(0,n)
        p.edit().putString(s+"faves",fav.joinToString("|")).apply()
        f.tell(if(n in fav)"Pinned  ·  "+n else "Removed  ·  "+n)
    }
    private fun buttons(items:List<String>){
        for(pair in items.distinct().chunked(2)){
            val r=row()
            for(n in pair)key(r,n){route(n)}
        }
    }
    private fun route(n:String){
        when(n){
            "Workflow"->press("camera_open_workflow")
            "Control centre"->open{IslandHub26(a,e.preview,e.camera,e.feed).show(2,0)}
            "Q camera"->press("v287_main_q_button")
            "Production"->open{f.console();f.island.expand52()}
            "Settings"->press("camera_mode_settings")
            "Advanced"->open{f.console()}
            "Clarity"->open{e.stage=0;e.show(-22)}
            "Tools 1–12"->open{f.console();main?.tools52()}
            "Framing","Colour"->dial(n)
            "Look comparison"->open{PictureDesk31(e).show()}
            "Review"->review()
            "Retake"->show("Retake")
            "History"->open{Archive52.show(a,f.page,"History")}
            else->show(n)
        }
    }
    fun review()=open{Archive52.show(a,f.page,f.style.name)}
    private fun slider(title:String,maxValue:Int,value:Int,fn:(Int)->Unit){
        val v=SeekBar(a);v.max=maxValue;v.progress=value.coerceIn(0,maxValue);v.contentDescription=title
        v.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
            override fun onProgressChanged(bar:SeekBar,n:Int,user:Boolean){
                if(user){fn(n);if(n%5==0)Touch52.pulse(v,"Step")}
            }
            override fun onStartTrackingTouch(bar:SeekBar){pressed=true}
            override fun onStopTrackingTouch(bar:SeekBar){pressed=false;reset()}
        })
        body.addView(v,-1,dp(50))
    }
    private fun meter(view:View,h:Int=88){
        body.addView(view,-1,dp(h))
        view.postInvalidateDelayed(110)
    }
    fun show(name:String){
        close();page=name
        pinned=p.getBoolean("keep."+s+name,false)
        val w=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL;background=f.plate52();isClickable=true;setPadding(dp(6),dp(4),dp(6),dp(6))}
        wrapper=w
        val header=LinearLayout(a)
        val title=f.chip(if(name=="Mode")"Camera" else name,15f).apply{setTextColor(f.accent);isFocusable=false;gravity=Gravity.CENTER_VERTICAL;setPadding(dp(9),0,0,0)}
        header.addView(title,LinearLayout.LayoutParams(0,dp(50),1.7f))
        key(header,if(pinned)"Unpin" else "Pin","pin"){p.edit().putBoolean("keep."+s+name,!pinned).apply();show(name)}
        key(header,"Close","close"){close()}
        w.addView(header,-1,-2)
        w.addView(View(a).apply{setBackgroundColor(0x553e6278)},-1,1)
        body=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL}
        w.addView(ScrollView(a).apply{isScrollbarFadingEnabled=false;addView(body,-1,-2)},LinearLayout.LayoutParams(-1,0,1f))
        f.addView(w);reflow();f.backState();reset()
        when(name){
            "Mode"->{
                for(list in DevelopUgandaCameraModeRoutes.all().chunked(2)){
                    val r=row()
                    for(item in list)key(r,if(item.page==f.page)"✓  "+item.displayName else item.displayName,item.page.name){
                        if(item.page==f.page)close() else press("camera_tab_"+item.page.name)
                    }
                }
                buttons(listOf("Workflow","Capture modes","Skins","Settings","Review"))
            }
            "Capture modes"->{
                val strip=f.lookup("m4_console") as? ShootingDial
                val modes=strip?.choices21().orEmpty()
                for(chunk in modes.chunked(2)){
                    val r=row()
                    for(mode in chunk)key(r,mode.title){open{strip?.select21(mode)}}
                }
                if(modes.isEmpty())text("The active camera has a fixed capture mode.")
            }
            "QMAIN"->{
                val hot=when(f.page.name){"LIVE"->listOf("Output","Sources");"INTERVIEW"->listOf("Tracking","History");"STATUS"->listOf("Clips","Retake");"TIKTOK"->listOf("Timing","Retake");else->listOf("Focus","Q camera")}
                buttons(listOf("Search","Skins")+favourites()+hot+listOf("Picture","Exposure","Lens","Audio","Format","Focus","Scopes","Layout","Signals","Control centre","Production","Settings","Workflow","Advanced","Capture modes")+available())
            }
            "Search","Favourites","Assign"->{
                val names=available()+if(f.page.name=="INTERVIEW")listOf("Tracking","Readings") else emptyList()
                val field=EditText(a).apply{hint="Find a camera tool";setSingleLine(true);setTextColor(Color.WHITE);setHintTextColor(0xffa0b1c2.toInt())}
                body.addView(field,-1,dp(52))
                val index=mapOf("Picture" to "LUT looks colour", "Exposure" to "shutter iso EV", "Production" to "console island studio", "Advanced" to "legacy controls tools", "Audio" to "gain microphone", "Format" to "codec resolution video fps", "Tracking" to "interview questions")
                for(n in names){
                    val r=row()
                    key(r,(if(name=="Favourites"&&n in favourites())"★  " else "")+n){
                        when(name){
                            "Favourites"->{favourite(n);show(name)}
                            "Assign"->{p.edit().putString(s+"key."+assign,n).apply();show(assign.substringBefore("."))}
                            else->route(n)
                        }
                    }
                    field.addTextChangedListener(object:TextWatcher{
                        override fun afterTextChanged(x:Editable?){r.visibility=if((n+" "+index[n].orEmpty()).contains(x.toString(),true))View.VISIBLE else View.GONE}
                        override fun beforeTextChanged(q:CharSequence?,start:Int,count:Int,after:Int){}
                        override fun onTextChanged(q:CharSequence?,start:Int,before:Int,count:Int){}
                    })
                }
            }
            "Layout"->{
                action(if(f.side)"Left hand  ·  ON" else "Left hand  ·  OFF"){p.edit().putBoolean(s+"left",!f.side).apply();f.layoutNow();show(name)}
                action("Edit QMAIN favourites"){show("Favourites")}
                val time=p.getInt(s+"timeout",10)
                text("Panel timeout  ·  "+if(time==0)"Manual close" else "$time seconds")
                val r=row()
                for(i in listOf(5,10,20,0))key(r,if(i==0)"Off" else i.toString()+"s"){p.edit().putInt(s+"timeout",i).apply();show(name)}
                action("Reset only "+skinName52(f.style)){
                    val edit=p.edit();for(k in p.all.keys)if(k.startsWith(s)||k.startsWith("keep."+s))edit.remove(k)
                    edit.apply();f.layoutNow();show(name)
                }
                buttons(listOf("Signals","Skins"))
            }
            "Skins"->{
                text("Preview on this camera. Apply keeps your recording settings.")
                for(k in Instrument30.entries)action(skinName52(k)+(if(f.look==k)"   ✓" else ""),"skin_"+k.name){f.sample(k)}
            }
            "Signals"->{
                val r=row()
                for((i,label)in listOf("Off","Light","Standard","Strong").withIndex()){
                    key(r,if(p.getInt("intensity",2)==i)"✓ "+label else label){p.edit().putInt("intensity",i).apply();show(name);Touch52.pulse(f,"Select")}
                }
                key(row(),"Export notifications  ·  Android"){
                    if(Build.VERSION.SDK_INT>=33 && a.checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=android.content.pm.PackageManager.PERMISSION_GRANTED)
                        a.requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"),5282)
                    else a.startActivity(android.content.Intent("android.settings.APP_NOTIFICATION_SETTINGS").putExtra("android.provider.extra.APP_PACKAGE",a.packageName))
                }
                for(event in listOf("rolling")+Touch52.events){
                    val on=p.getBoolean(if(event=="rolling")event else "signal."+event,event!="rolling")
                    val bar=row()
                    key(bar,(if(event=="rolling")"While recording" else event)+"  "+if(on)"ON" else "OFF"){
                        p.edit().putBoolean(if(event=="rolling")event else "signal."+event,!on).apply();show(name)}
                    if(event!="rolling")key(bar,"Try","try"+event){f.tell("Preview   ·   "+event,event)}
                }
            }
            "Prepare","Shoot","Direct"->{
                val actions=when(name){"Prepare"->listOf("Lens","Format","Audio");"Shoot"->listOf("Focus","Exposure","Picture");else->listOf("Scopes","Control centre","Review")}
                for((i,default)in actions.withIndex()){
                    val id="$name.$i";val tool=p.getString(s+"key."+id,default)?.takeIf{it in available()}?:default
                    val bank=row()
                    key(bank,tool){route(tool)}
                    key(bank,"Assign","edit$id"){assign=id;show("Assign")}
                }
                buttons(listOf("Workflow","Production"))
            }
            "Lens","Sources"->{
                val cam=e.camera()
                val z=cam?.cameraInfo?.zoomState?.value
                text(main?.zoomDetail()?:"Camera zoom range")
                if(cam!=null && z!=null && z.maxZoomRatio>z.minZoomRatio){
                    val range=z.minZoomRatio..z.maxZoomRatio
                    val stops=(listOf(z.minZoomRatio,1f,2f,3f,5f,z.maxZoomRatio).filter{it in range}.distinct().sorted())
                    for(part in stops.chunked(4)){
                        val r=row()
                        for(i in part)key(r,String.format(Locale.US,"%.1f×",i)){cam.cameraControl.setZoomRatio(i)}
                    }
                    slider("Zoom",200,(200*z.linearZoom).roundToInt()){cam.cameraControl.setLinearZoom(it/200f)}
                }else text("Waiting for an adjustable lens")
                action("Switch front / rear"){open{f.island.desk.flip()}}
                if(main!=null && !f.rolling){
                    for(device in main.devices52())action(device.label()){
                        open{if(!main.select52(device.cameraId))f.tell("Lens not ready","Error")}
                    }
                }
                if(name=="Sources")buttons(listOf("Output","Marks"))
            }
            "Focus"->{
                if(f.style.name=="BRASS"&& pointY>=0){
                    val b=runCatching{(e.preview as? PreviewView)?.bitmap}.getOrNull()
                    if(b!=null){
                        val edge=min(b.width,b.height)/4
                        val x=(pointX.toInt()-edge/2).coerceIn(0,b.width-edge)
                        val y=(pointY.toInt()-edge/2).coerceIn(0,b.height-edge)
                        val crop=Bitmap.createBitmap(b,x,y,edge,edge)
                        meter(ImageView(a).apply{setImageBitmap(crop);scaleType=ImageView.ScaleType.FIT_CENTER},92)
                        if(b!==crop)b.recycle()
                    }
                }
                val sensor=a.exposureEngine()
                if(sensor!=null)action(if(sensor.pinned)"Release focus" else "Lock focus"){
                    if(if(sensor.pinned)sensor.resumeFocus() else sensor.holdFocus()){f.tell("Focus updated","Lock");show(name)}
                    else f.tell("Waiting for focus","Error")
                }
                action("Track a point"){close();e.pickSubject()}
                action("Focus and magnification"){dial("Focus")}
                buttons(listOf("Lens","Exposure"))
            }
            "Exposure"->{
                val sensor=a.exposureEngine();val caps=sensor?.limits
                val range=caps?.ev
                text(main?.studioReadings()?.let{"ISO "+it["ISO / gain"]+"    "+it["Shutter speed"]+"    EV "+it["Exposure compensation"]}?:"Lens exposure")
                if(sensor!=null&&caps!=null&&range!=null&&sensor.canSetEv&&!f.rolling){
                    slider("Exposure compensation",range.upper-range.lower,sensor.ev-range.lower){sensor.setEv(it+range.lower)}
                    action(if(sensor.wantAe)"Unlock exposure" else "Lock exposure"){sensor.choose(!sensor.wantAe,sensor.wantWb);Touch52.pulse(f,"Lock");show(name)}
                    action(if(sensor.wantWb)"Unlock white balance" else "Lock white balance"){sensor.whiteBalance(!sensor.wantWb);show(name)}
                }else text("Compensation needs an idle, metered lens.")
                if(sensor!=null && caps!=null && !f.rolling){
                    action("Shutter, ISO and re-meter","Sensor"){open{ExposurePanel.show(a,sensor)}}
                }else if(!f.rolling)action("Shutter speed and ISO"){dial("Manual52")}
                else text("Exposure hold stays active until Stop.")
                action("Light and exposure controls"){dial("Light")}
            }
            "Picture"->{
                action("LUT library and intensity"){press("develop_uganda_v235_live_grade_panel")}
                buttons(listOf("Colour","Look comparison"))
                action("Picture adjustments"){dial("Picture")}
            }
            "Format"->{
                text(RecordingResolution.owner23(a)?.description52()?:main?.recordingFormat()?:e.mode().title)
                action("Resolution and frame rate"){press("camera_resolution")}
                if(f.lookup("m4_controls")!=null)action("Capture settings"){press("m4_controls")}
                text("Recorder codecs follow the selected camera profile. Unsupported combinations are omitted.")
                buttons(listOf("Capture modes"))
            }
            "Audio"->{
                text(main?.v272AudioInputStatus()?:"Live microphone")
                meter(object:View(a){
                    override fun onDraw(c:Canvas){
                        val v=e.feed.history;val paint=Paint(Paint.ANTI_ALIAS_FLAG)
                        paint.color=f.accent
                        if(f.rolling)for(i in v.indices) c.drawRect(width*i/15f,height*(1-v[i]),width*(i+1)/15f-3,height.toFloat(),paint)
                        if(!f.rolling || e.feed.level==null){paint.textSize=dp(14).toFloat();c.drawText("Awaiting live audio",dp(10).toFloat(),height*.5f,paint)}
                        postInvalidateDelayed(150)
                    }
                })
                action("Microphone and input controls"){open{
                    if(a is DevelopUgandaLiveActivity)a.input52(f)
                    else if(f.page.name=="MAIN"||f.page.name=="TIKTOK"){f.console();main?.openStudioAudio()}
                    else f.press("camera_mode_settings")
                }}
                action("Input devices"){
                    val audio=a.getSystemService(android.media.AudioManager::class.java)
                    val inputs=audio!!.getDevices(android.media.AudioManager.GET_DEVICES_INPUTS)
                    text(inputs.joinToString("\n"){it.productName.toString()+"  ·  "+it.channelCounts.joinToString("/")+" ch"}.ifBlank{"No available inputs"})
                }
            }
            "Tracking","Marks"->{
                val live=main?.readings27
                if(live!=null && f.page.name=="INTERVIEW"){
                    text(live.summary(),f.accent)
                    val group=live.sample()?.regions47.orEmpty()
                    for(guest in group){
                        val quality=guest.quality.values.takeIf{it.isNotEmpty()}?.average()?.roundToInt()
                        text("G"+guest.id+"   ·   "+(if(guest.ready)"Calibrated" else "Calibrating")+"   ·   "+(quality?.let{"Q $it/100"}?:"Q —")+"   ·   "+guest.values.size+" readings")
                    }
                    if(group.isNotEmpty())text("Quality reflects visible detail, angle and light. Tap a visible guest to select.")
                    action(if(live.clear52)"Show live analysis" else "Clear live analysis"){live.clear52=!live.clear52;live.invalidate();close()}
                    val jobs=InterviewQueue49.state(a)
                    jobs.getString("latest",null)?.let{job->
                        val pct=jobs.getInt(job+"percent",-2)
                        if(pct==-1)text("Clean video kept. "+jobs.getString(job+"status","Analysis failed"),0xffffbd84.toInt())
                        if(pct in 0..99)text(jobs.getString(job+"status","Export").orEmpty()+"  $pct%"+jobs.getString(job+"eta",""))
                    }
                    if(!f.rolling && main?.hasOriginal48()==true)action("Rebuild last interview"){open{main?.rebuildInterview48()}}
                    if(f.rolling)action("Question / answer marker"){f.press("q47");f.tell((f.lookup("q47") as? TextView)?.text.toString())}
                    buttons(listOf("Readings","History"))
                    action("Interview Intelligence"){open{live.show()}}
                    action("Preview analysis layout"){previewBoard()}
                }
                if(f.rolling)action("Mark this moment"){f.dispatch("Mark")}
                text(e.feed.moments.takeLast(8).joinToString("     "){clock27(it)}.ifEmpty{"No manual marks in this session"})
            }
            "Readings"->{
                val frame=main?.readings27?.sample()
                val reg=frame?.regions47?.firstOrNull()
                text("Q estimates detail, lighting, angle and continuity. A dash indicates no measurement. Values are a snapshot.",f.accent)
                for(k in Signal27.entries){
                    val v=frame?.values?.get(k)
                    val reason=when{
                        main?.readings27?.enabled!=true->"Consent or readings off"
                        main?.readings27?.plan()?.on(k.name)==false->"Disabled"
                        reg==null->"No tracked guest"
                        frame?.low50==true->"Low light or incomplete view"
                        k.name.contains("BLINK")||k.name in listOf("CYCLE","SPEECH")->"Need more observation time or a completed event"
                        !reg.ready->"Calibrating"
                        else->"Region obscured or unsupported in this view"
                    }
                    text(k.title+"   "+if(v!=null)display27(v,k.unit)+"     Q "+(reg?.quality?.get(k)?: "—") else "—   "+reason)
                }
            }
            "Status","Statistics"->{
                text(e.mode().title+"   ·   "+(main?.recordingFormat()?:f.page.name))
                text("Free space  "+(a.filesDir.usableSpace/1000000)+" MB    "+(e.feed.remaining(a.filesDir.usableSpace)?:""))
                main?.studioReadings()?.forEach{(k,v)->text(k+"    "+v)}
                buttons(listOf("Format","Settings","Control centre"))
                if(f.lookup("du.live.coach")!=null)action("Camera help"){press("du.live.coach")}
            }
            "Scopes"->{
                text(if(f.rolling && f.page.name=="INTERVIEW")"Scope paused to protect Interview recording." else "Preview luminance   ·   shadows to highlights")
                meter(object:View(a){
                    override fun onDraw(c:Canvas){
                        if(!f.hasScope){postInvalidateDelayed(600);return}
                        val data=f.scope;val high=max(data.maxOrNull()?:0,f.compare?.maxOrNull()?:0).coerceAtLeast(1)
                        val paint=Paint().apply{color=f.accent}
                        for(i in data.indices)c.drawRect(i*width/32f,height*(1f-data[i].toFloat()/high),width*(i+1)/32f-1,height*1f,paint)
                        f.compare?.let{ref->
                            paint.color=Color.WHITE;paint.strokeWidth=dp(2).toFloat()
                            for(i in 1..31)c.drawLine((i-.5f)*width/32,height*(1f-ref[i-1].toFloat()/high),(i+.5f)*width/32,height*(1f-ref[i].toFloat()/high),paint)
                        }
                        postInvalidateDelayed(600)
                    }},110)
                if(f.hasScope)text("At open    •    dark "+f.scope.first()+"    bright "+f.scope.last()+"    /    "+f.scopeCount+" pixels")
                action(if(f.compare==null)"Hold reference for comparison" else "Clear white reference"){
                    if(f.compare!=null)f.compare=null else if(f.hasScope)f.compare=f.scope.copyOf() else f.tell("Waiting for preview")
                    show(name)
                }
                buttons(listOf("Exposure","Framing","Statistics"))
            }
            "Output"->{
                text(if(f.rolling)"Local recording" else "Preview  ·  Off air",f.accent)
                text("The current camera supplies one local source. No verified external programme feed.")
                action("Open RTMPS broadcast controls"){open{a.startActivity(android.content.Intent(a,DevelopUgandaRtmpsLiveActivity::class.java))}}
                buttons(listOf("Sources","Audio","Production","Settings"))
            }
            "Retake"->{
                text("Keep the previous clip. Check framing before starting a new take.")
                if(!f.rolling)action(if(e.mode().still)"Take another photo" else "Record another take"){close();f.dispatch("Shutter")}
                else text("Stop the current take first.")
                buttons(listOf("Review","Framing"))
            }
            "Clips","Timing"->{text("Current take   "+if(f.rolling)clock27(e.feed.elapsed()) else "Ready")
                buttons(listOf("Review","Retake","Framing","Format"))
                val prefs=WorkflowSetup.prefs(a)
                val key="is18.last."+f.page.name
                val last=prefs.getString(key,null)
                if(last!=null && !prefs.getBoolean(key+".photo",false)){
                    action("Trim last clip"){open{a.startActivity(android.content.Intent(a,DevelopUgandaEditorActivity::class.java).putExtra("develop_uganda_edit_uri",last))}}
                    action("Share last clip"){open{
                        val u=android.net.Uri.parse(last)
                        if(u.scheme=="content")a.startActivity(android.content.Intent.createChooser(android.content.Intent(android.content.Intent.ACTION_SEND).apply{
                            type="video/mp4";putExtra(android.content.Intent.EXTRA_STREAM,u);addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            clipData=android.content.ClipData.newRawUri("Clip",u)
                        },"Share clip")) else f.tell("Export this private clip from Review first")
                    }}
                }
                action("Delivery queue"){open{a.startActivity(android.content.Intent(a,DevelopUgandaDeliveryQueueActivity::class.java))}}}
        }
    }
    private fun previewBoard(){
        val live=main?.readings27?:return
        val frame=live.sample()
        if(frame==null||frame.active<0){f.tell("Wait for face tracking");return}
        val src=(e.preview as? PreviewView)?.bitmap?:return
        val output=Bitmap.createBitmap(540,960,Bitmap.Config.ARGB_8888)
        val board=BurnBoard49()
        try{
            board.draw(Canvas(output),frame,live.plan(),frame.ms*1000,src)
            text("Layout preview   ·   current camera and latest sample")
            meter(ImageView(a).apply{setImageBitmap(output);scaleType=ImageView.ScaleType.FIT_CENTER},250)
            (body.parent as? ScrollView)?.let{it.post{it.fullScroll(View.FOCUS_DOWN)}}
        }finally{board.release();src.recycle()}
    }
}
