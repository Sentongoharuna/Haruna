package com.sentongoharuna.pulse

import android.app.Activity
import android.app.AlertDialog
import android.content.*
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.*
import android.view.*
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.camera.view.PreviewView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.io.File
import java.util.Locale
import kotlin.math.*

class Cinema94:ComponentActivity(){
    companion object {
        fun open(a:Activity){
            if(ModeFaces.session()!=null){Toast.makeText(a,"Finish recording before opening Cinematic",Toast.LENGTH_SHORT).show();return}
            a.startActivity(Intent(a,Cinema94::class.java))
        }
    }
    private val ink=0xfff3f6fa.toInt()
    private val dim=0xffadbdc9.toInt()
    private val gold=0xffffc16b.toInt()
    private val mint=0xff78ead0.toInt()
    private val base=0xff080e14.toInt()
    private val panel=0xff121d27.toInt()
    private val edge=0xff334654.toInt()
    private val coral=0xffff544b.toInt()
    private val a get()=this
    private val main=Handler(Looper.getMainLooper())
    private lateinit var finder:PreviewView
    internal lateinit var rig:CineRig94
    private lateinit var body:LinearLayout
    private lateinit var controls:LinearLayout
    private lateinit var scroll:ScrollView
    private lateinit var status:TextView
    private lateinit var readout:TextView
    private lateinit var report:TextView
    private lateinit var meterLine:TextView
    private lateinit var rec:FrameLayout
    private lateinit var dot:View
    private lateinit var overlay:Marks
    private lateinit var format:TextView
    private lateinit var footer:TextView
    private val tabs=listOf("Camera","Exposure","Meter","Takes")
    private var tab=0
    private var copying:File?=null
    private var ffv=false
    private var pendingImport:Uri?=null
    private var measuredAt=0L
    private var ndRef=0L to 0
    private var table=mutableListOf<String>()
    private var comparison=false
    private var guide=true
    private var card=false
    private var look=false
    private var lastMeter=0L
    private var bindAgain=false
    private fun unit(n:Int)=(n*resources.displayMetrics.density).roundToInt()
    private fun note(s:String){if(!isFinishing&&!isDestroyed)Toast.makeText(this,s,Toast.LENGTH_LONG).show()}
    private fun plate(fill:Int=panel,r:Int=16,line:Int=edge)=GradientDrawable().apply{
        cornerRadius=unit(r).toFloat();setColor(fill);setStroke(max(1,unit(1)),line)
    }
    private fun row(vertical:Boolean=false)=LinearLayout(this).apply{
        orientation=if(vertical)LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
        gravity=Gravity.CENTER_VERTICAL;isBaselineAligned=false
    }
    private fun LinearLayout.put(v:View,w:Int=-1,h:Int=-2,weight:Float=0f,m:Int=0){
        addView(v,LinearLayout.LayoutParams(if(w>0)unit(w)else w,if(h>0)unit(h)else h,weight)
            .apply{setMargins(unit(m),unit(m),unit(m),unit(m))})
    }
    private fun title(value:String,size:Int=14,col:Int=ink,bold:Boolean=false)=TextView(this).apply{
        text=value;textSize=size.toFloat();setTextColor(col);gravity=Gravity.CENTER_VERTICAL
        typeface=Typeface.create(if(bold)"sans-serif-medium" else "sans-serif",Typeface.NORMAL)
        fontFeatureSettings="tnum"
    }
    private fun key(name:String,id:String,selected:Boolean=false,fn:()->Unit)=title(name,14,if(selected)gold else ink,true).apply{
        tag="cine94."+id;gravity=Gravity.CENTER;background=plate(if(selected)0xff302719.toInt()else panel,19,if(selected)0xffad8352.toInt()else edge)
        minHeight=unit(48);setPadding(unit(5),unit(4),unit(5),unit(4));isFocusable=true
        setOnClickListener{WorkflowTouch.action(it);fn()}
    }
    private fun message(name:String,s:String){AlertDialog.Builder(this).setTitle(name).setMessage(s).setPositiveButton("Close",null).show()}
    private fun choose(name:String,options:List<String>,pick:(Int)->Unit){
        if(options.isEmpty()){note("No options reported for this camera");return}
        AlertDialog.Builder(this).setTitle(name).setItems(options.toTypedArray()){_,i->pick(i)}.setNegativeButton("Cancel",null).show()
    }
    private fun confirm(title:String,s:String,ok:String,run:()->Unit){
        AlertDialog.Builder(a).setTitle(title).setMessage(s).setNegativeButton("Cancel",null).setPositiveButton(ok){_,_->run()}.show()
    }
    private inner class Marks:View(a){
        val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply{strokeWidth=unit(1).toFloat();style=Paint.Style.STROKE}
        override fun onDraw(c:Canvas){
            val w=width.toFloat();val h=height.toFloat()
            val x=w*.5f;val y=h*.5f
            pen.color=0xaaffffff.toInt()
            val r=unit(if(card)24 else 10).toFloat()
            if(guide){
                for(i in listOf(1,2)){
                    pen.color=0x35ffffff
                    c.drawLine(i*w/3,0f,i*w/3,h,pen);c.drawLine(0f,i*h/3,w,i*h/3,pen)
                }
            }
            pen.color=gold
            for(i in listOf(-1,1))for(j in listOf(-1,1)){
                c.drawLine(x+i*r,y+j*r,x+i*r*.42f,y+j*r,pen);c.drawLine(x+i*r,y+j*r,x+i*r,y+j*r*.42f,pen)
            }
            if(guide){
                pen.color=0xaaffffff.toInt()
                for(i in -12..12){
                    val tick=x+i*w/34
                    c.drawLine(tick,h-unit(10),tick,h-unit(if(i%4==0)18 else 14),pen)
                }
            }
        }
    }
    override fun onCreate(state:Bundle?){
        super.onCreate(state)
        finder=PreviewView(this).apply{scaleType=PreviewView.ScaleType.FIT_CENTER;tag="cine94.preview"}
        rig=CineRig94(this,finder,{refresh()},::note)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        state?.getString("destination")?.let{copying=File(it)}
        ffv=state?.getBoolean("ffv")==true
        layout()
        if(checkSelfPermission(android.Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED)rig.start()
        else requestPermissions(arrayOf(android.Manifest.permission.CAMERA),941)
    }
    override fun onSaveInstanceState(out:Bundle){out.putString("destination",copying?.path);out.putBoolean("ffv",ffv);super.onSaveInstanceState(out)}
    override fun onRequestPermissionsResult(code:Int,permissions:Array<String>,res:IntArray){
        super.onRequestPermissionsResult(code,permissions,res)
        if(code==941)rig.start()
        if(code==942){rig.audio=res.firstOrNull()==PackageManager.PERMISSION_GRANTED;refresh()}
    }
    override fun onConfigurationChanged(newConfig:Configuration){
        super.onConfigurationChanged(newConfig)
        if(!rig.rolling)layout() else bindAgain=true
    }
    override fun onResume(){super.onResume();main.post(tick)}
    override fun onPause(){main.removeCallbacks(tick);rig.stop();super.onPause()}
    override fun onDestroy(){main.removeCallbacksAndMessages(null);rig.detach();super.onDestroy()}
    @Deprecated("Activity compatibility")
    override fun onBackPressed(){if(rig.rolling)rig.stop() else finish()}
    private fun layout(){
        val cfg=resources.configuration
        val wide=cfg.screenWidthDp>=620||cfg.screenWidthDp>cfg.screenHeightDp
        val root=row(true).apply{setBackgroundColor(base)}
        ViewCompat.setOnApplyWindowInsetsListener(root){v,win->
            val p=win.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            v.setPadding(p.left+unit(10),p.top+unit(4),p.right+unit(10),p.bottom+unit(4));win
        }
        val top=row()
        top.put(key("‹","back"){onBackPressed()}.apply{textSize=26f;contentDescription="Back"},48,48)
        val brand=row(true).apply{setPadding(unit(14),0,0,0)}
        brand.put(title("DU   /   94.1",11,gold,true).apply{letterSpacing=.1f})
        brand.put(title("Cinematic",21,ink,true))
        top.put(brand,0,-2,1f)
        status=title("OPENING",12,mint,true).apply{
            background=plate(0xff0b181c.toInt(),30,0xff36555d.toInt());gravity=Gravity.CENTER;tag="cine94.status"
            setOnClickListener{if(!rig.rolling){tab=3;refresh()}};isFocusable=true
        }
        top.put(status,118,42)
        root.put(top,-1,58)
        val stage=row(!wide)
        val monitor=row(true)
        val deck=FrameLayout(a).apply{setBackgroundColor(Color.BLACK)}
        (finder.parent as? ViewGroup)?.removeView(finder)
        deck.addView(finder,-1,-1)
        overlay=Marks()
        deck.addView(overlay,-1,-1)
        format=title("",12,ink,true).apply{background=plate(0xcc090e16.toInt(),9,0x55597485);setPadding(unit(9),unit(4),unit(9),unit(4))}
        deck.addView(format,FrameLayout.LayoutParams(-2,-2,Gravity.TOP or Gravity.START).apply{leftMargin=unit(10);topMargin=unit(10)})
        monitor.put(deck,-1,0,1f)
        readout=title("",13,ink,true).apply{gravity=Gravity.CENTER;tag="cine94.readout"}
        monitor.put(readout,-1,36)
        val right=row(true)
        controls=row()
        right.put(controls)
        report=title("",12,dim).apply{setPadding(unit(5),unit(5),unit(5),unit(5));maxLines=3}
        right.put(report)
        body=row(true)
        scroll=ScrollView(a).apply{addView(body);isFillViewport=false}
        right.put(scroll,-1,0,1f)
        val action=row()
        footer=title("",12,dim,true).apply{gravity=Gravity.CENTER}
        action.put(footer,0,-2,1f)
        rec=FrameLayout(a).apply{
            background=plate(0xff19191e.toInt(),50,ink);tag="cine94.record";isFocusable=true
            setOnClickListener{WorkflowTouch.action(it);if(rig.rolling)rig.stop() else begin()}
        }
        dot=View(a)
        rec.addView(dot,FrameLayout.LayoutParams(unit(50),unit(50),Gravity.CENTER))
        action.put(rec,66,66,0f,3)
        action.put(key("Import","import"){if(!rig.rolling)importVideo() else note("Finish the take first")},0,-2,1f,5)
        right.put(action,-1,76)
        if(wide){
            stage.put(monitor,0,-1,1.12f);stage.put(right,0,-1,1f,3)
        }else{
            stage.put(monitor,-1,0,if(cfg.screenHeightDp>=840)1.04f else .76f)
            stage.put(right,-1,0,1f)
        }
        root.put(stage,-1,0,1f)
        setContentView(root)
        refresh()
    }
    internal var recordPrompt:AlertDialog?=null
        private set
    private fun begin(){
        if(!rig.ready){if(rig.issue.isNotBlank())note(rig.issue);return}
        val m=rig.mode?:return
        if(ModeFaces.session()!=null||IslandAppCallState.current84()?.active()==true){note("Finish the active session first");return}
        val label=m.label+" · "+m.name+" · "+m.profile+" "+m.codec+
            "\n"+(if(rig.fps>0)"Request "+rig.fps+" fps" else "Automatic frame rate")+"  /  "+(if(rig.audio)"Microphone on" else "Silent")+
            "\n\nClean master in Takes. The file is checked after stop. No viewing look is recorded."
        if(recordPrompt!=null)return
        recordPrompt=AlertDialog.Builder(this).setTitle("Start this take?").setMessage(label)
            .setNegativeButton("Cancel",null).setPositiveButton("Record"){_,_->
                if(!isFinishing&&!isDestroyed&&lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)&&rig.ready)rig.record()
            }.setOnDismissListener{recordPrompt=null}.show()
    }
    private fun pair(left:View,right:View){body.put(row().apply{put(left,0,-2,1f,3);put(right,0,-2,1f,3)})}
    private fun option(label:String,value:String,id:String,fn:()->Unit)=row(true).apply{
        background=plate();setPadding(unit(13),unit(9),unit(10),unit(9));tag="cine94."+id
        put(title(label.uppercase(Locale.US),10,dim,true).apply{letterSpacing=.08f})
        put(title(value,16,ink,true).apply{maxLines=3})
        minimumHeight=unit(58)
        isFocusable=true;contentDescription="$label, $value"
        setOnClickListener{if(!rig.rolling){WorkflowTouch.action(it);fn()}else note("Recording settings are locked")}
    }
    private fun info(value:String)=title(value,13,dim).apply{setPadding(unit(8),unit(8),unit(8),unit(8))}
    private fun refresh(){
        if(isDestroyed||isFinishing||!::body.isInitialized)return
        if(bindAgain&&!rig.rolling){bindAgain=false;layout();return}
        controls.removeAllViews()
        tabs.forEachIndexed{i,name->controls.put(key(name,name,i==tab){
            if(rig.rolling&&i==3){note("Finish the take first");return@key}
            tab=i;scroll.scrollTo(0,0);refresh()
        }.apply{textSize=13f},0,-2,1f,2)}
        body.removeAllViews()
        card=tab==2
        overlay.invalidate()
        val m=rig.mode
        if(rig.rolling){
            body.put(info("Clean master   /   Tap the red square to finish."))
            meterPanel()
        }else when(tab){
            0->{
                if(m==null||rig.issue.isNotBlank())body.put(key("Retry camera","retry"){
                    if(checkSelfPermission(android.Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED)
                        requestPermissions(arrayOf(android.Manifest.permission.CAMERA),941) else rig.start()
                })
                pair(option("Lens",m?.label?:"Choose","lens"){lenses()},
                    option("Format",m?.let{it.name+"  "+it.profile}?:"Choose","format"){formats()})
                pair(option("Capture",if(rig.fps==0)"Auto fps" else "${rig.fps} fps","fps"){speed()},
                    option("Project","${rig.project} fps","project"){choose("Timeline reference",listOf("24 fps","25 fps","30 fps")){i->
                        rig.project=listOf(24,25,30)[i];rig.prefs.edit().putInt("project",rig.project).apply();rig.apply();refresh()
                    }})
                pair(option("Bitrate",if(rig.rate==0)"Auto" else "${rig.rate} Mb/s","rate"){bitrate()},
                    option("Sound",if(rig.audio)"Mic on" else "Silent","audio"){
                        if(!rig.audio&&checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED)
                            requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO),942)
                        else{rig.audio=!rig.audio;refresh()}
                    })
                pair(key("Camera map","map"){message("Advertised camera formats",rig.survey+"Fixed frame rates are checked per selected session. Log capture requires a verified vendor profile.")},
                    key("Log profiles","profiles"){profiles()})
                pair(key(if(guide)"Grid on" else "Grid off","grid",guide){guide=!guide;refresh()},
                    key(if(look)"Warm preview" else "Clean view","look",look){previewLook()})
            }
            1->exposure()
            2->meterPanel()
            3->library()
        }
        indicators()
    }
    private fun lenses(){
        val options=rig.modes.distinctBy{it.lens}
        choose("Exposed cameras",options.map{it.label+"  ·  "+it.name+" "+it.profile}){
            val l=options[it]
            val fit=rig.modes.firstOrNull{it.lens==l.lens&&it.name==rig.mode?.name&&it.mime==rig.mode?.mime&&it.hdr==rig.mode?.hdr}
            if(fit!=null)select(fit) else confirm("Use ${l.profile} on ${l.label}?","This lens starts with ${l.name} ${l.codec}, auto fps and exposure.","Use format"){select(l)}
        }
    }
    private fun formats(){
        val choices=rig.modes.filter{it.lens==rig.mode?.lens}
        choose("Capture format · resets exposure",choices.map{it.name+"    "+it.profile+"   /   "+it.codec}){select(choices[it])}
    }
    private fun select(m:CineRig94.Mode){
        if(look)setLook(false)
        ndRef=0L to 0;table.clear();rig.select(m)
    }
    private fun speed(){
        val list=listOf(0)+rig.rates
        choose("Session frame rates",list.map{if(it==0)"Auto · camera decides" else "$it fps   /   "+CineMath94.text(it.toDouble()/rig.project,2)+"× at ${rig.project} fps"}){
            rig.fps=list[it];rig.rate=0;rig.reset(false);rig.bind()
        }
    }
    private fun bitrate(){
        val m=rig.mode?:return
        val size=androidx.camera.video.QualitySelector.getResolution(m.info,m.quality)?:return note("Resolution unavailable")
        val limits=VideoEngine.ceiling(size,rig.fps.takeIf{it>0}?:30,m.mime,m.hdr)
        val values=listOf(0)+listOf(15,30,60,100,150).filter{limits?.contains(it*1000000)==true}
        choose("Encoder requests",values.map{if(it==0)"Automatic" else "$it Mb/s  ·  "+CineMath94.text(it*.45)+" GB per hour"}){
            rig.rate=values[it];rig.bind()
        }
    }
    private fun profiles(){
        val code=CineMath94.text(CineMath94.encodeStudy(.18)*100)
        confirm("Camera Log","Native Log is unverified on this camera. Record in Samsung Pro Video with Log enabled if offered, then import the original. Supply the matching technical LUT in the editor.\n\nHLG10 uses its own HDR transfer. SDR is processed by the camera.\n\nDU Log lab · 18% linear maps to $code% in a research curve. No sensor is certified for this curve. It cannot be selected for capture.","Import clip"){importVideo()}
    }
    private fun setLook(enabled:Boolean){
        look=enabled
        if(Build.VERSION.SDK_INT>=31)finder.setRenderEffect(if(!enabled)null else RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(
            ColorMatrix(floatArrayOf(1.06f,0f,0f,0f,3f,0f,1.01f,0f,0f,1f,0f,0f,.94f,0f,-2f,0f,0f,0f,1f,0f)))))
    }
    private fun previewLook(){
        if(Build.VERSION.SDK_INT<31||rig.mode?.hdr!=false)return note("Warm monitoring requires Android 12+ with SDR")
        setLook(!look);refresh()
    }
    private fun exposure(){
        val c=rig.settings
        val r=rig.live
        fun auto(){rig.iso=0;rig.aeLock=false;rig.apply();refresh()}
        pair(option("Sensitivity",if(rig.iso==0)"Auto ISO" else "ISO "+rig.iso,"iso"){
            val range=c?.iso?:return@option note("Manual sensor unavailable")
            val choices=(listOf(range.lower,50,80,100,125,160,200,250,320,400,500,640,800,1250,1600,3200,6400,range.upper)).filter{range.contains(it)}.distinct().sorted()
            choose("ISO · manual shutter",listOf("Auto exposure")+choices.map{"ISO $it"}){i->
                if(i==0)auto() else{rig.iso=choices[i-1];rig.aeLock=false;rig.apply();refresh()}
            }
        },option("Shutter",if(rig.iso==0)"Auto" else "${rig.angle}°","shutter"){
            val range=c?.iso?:return@option note("Manual shutter unavailable")
            val hz=rig.fps.takeIf{it>0}?:rig.project
            val choices=listOf(45,90,120,144,150,172,180,216,270,300,360)
            choose("Angle at $hz fps · locks ISO",choices.map{val n=CineMath94.shutter(hz,it);"$it°    1/"+CineMath94.text(1e9/n,1)+" s"}){
                rig.iso=range.clamp(if(rig.iso>0)rig.iso else r.iso.coerceAtLeast(range.lower));rig.angle=choices[it];rig.aeLock=false;rig.apply();refresh()
            }
        })
        pair(option("White balance",rig.wbName,"wb"){balance()},
            option("Tint",if(rig.manualGains==null)"Auto" else String.format(Locale.US,"%+d",rig.tint),"tint"){
                if(!rig.wbControl)return@option note("Manual gains unavailable")
                val t=(-20..20 step 5).toList()
                choose("Tint at ${rig.kelvin} K · approximate",t.map{if(it==0)"Neutral" else if(it<0)"Green $it" else "Magenta +$it"}){
                    setWB(rig.kelvin,t[it])
                }
            })
        pair(option("Light frequency",if(rig.mains==0)"Default" else "${rig.mains} Hz","mains"){
            choose("AE anti-banding",listOf("Camera default","50 Hz · try 25 fps and 1/50","60 Hz · try 30 fps and 1/60")){
                rig.mains=listOf(0,50,60)[it];rig.apply();refresh()
            }
        },option("Metering",if(rig.iso!=0)"Manual" else if(rig.aeLock)"AE lock" else "Auto","lock"){
            if(rig.iso!=0)auto() else if(c?.ae==true){rig.aeLock=!rig.aeLock;rig.apply();refresh()}else note("AE lock unavailable")
        })
        pair(key("Grey card","card"){grey()},key("Reset auto","reset"){rig.reset();refresh()})
        body.put(info("Shutter angle uses fixed fps or the project rate in Auto. Confirm the actual exposure above. Anti-banding applies to automatic exposure only."))
    }
    private fun setWB(k:Int,t:Int){
        runCatching{CineMath94.wb(k,t)}.onSuccess{
            rig.kelvin=k;rig.tint=t;rig.wbName="≈ $k K";rig.manualGains=it;rig.wbLock=false;rig.apply();refresh()
        }.onFailure{note("Requested gains outside range")}
    }
    private fun balance(){
        val temps=(2500..8500 step 250).toList()+listOf(3200,5600)
        val ordered=temps.sorted()
        val options=mutableListOf("Auto","Hold current AWB")
        if(rig.wbControl)options+=ordered.map{"≈ $it K  ·  manual gains"}
        choose("White balance",options){
            if(it>1)setWB(ordered[it-2],rig.tint)
            else{
                if(it==1&&rig.settings?.wb!=true)return@choose note("AWB lock unavailable")
                rig.manualGains=null;rig.wbLock=it==1;rig.wbName=if(it==1)"Hold" else "Auto";rig.apply();refresh()
            }
        }
    }
    private fun grey(){
        if(!rig.wbControl)return note("This lens does not expose manual white balance")
        val g=rig.live.gains?:return note("Waiting for camera gains")
        val m=sample()?:return note("No SDR monitor sample available")
        val gains=runCatching{m.gains(g)}.getOrNull()?:return note("Fill centre with an evenly lit, neutral card")
        confirm("Balance from centre?","Fill the central 20% with a neutral card. Preview RGB ${m.r.toInt()} / ${m.g.toInt()} / ${m.b.toInt()}. Gains are estimates. Verify the next take.","Apply"){
            rig.manualGains=gains;rig.wbLock=false;rig.wbName="Card";rig.apply();refresh()
        }
    }
    private fun meterPanel(){
        meterLine=title("",14,ink,true).apply{setPadding(unit(12),unit(10),unit(12),unit(10));background=plate()}
        body.put(meterLine,-1,-2,0f,3)
        if(rig.rolling)return
        pair(key("ND guide","nd"){nd()},key("Grey card","gray"){grey()})
        pair(key("Chart test","chart"){chart()},key("ISO samples","samples"){samples()})
        body.put(info("Display estimates from the SDR preview. Near-white means ≥250/255. Use a calibrated chart for source levels."))
    }
    private fun nd(){
        val now=rig.live
        if(now.iso==0||now.ns==0L)return note("Wait for sensor readings")
        if(ndRef.first==0L){
            if(rig.iso>0)return note("First reset exposure to automatic")
            ndRef=now.ns to now.iso
            message("Reference saved","Metered at ${now.shutter} s · ISO ${now.iso}. Set the desired shutter and ISO under Exposure, then tap ND guide again.")
        }else{
            val ns=rig.requested.takeIf{it>0}?:CineMath94.shutter(rig.project,180)
            val iso=rig.iso.takeIf{it>0}?:now.iso
            val stops=CineMath94.ndStops(ndRef.first,ndRef.second,ns,iso)
            confirm("ND · "+CineMath94.text(stops)+" stops","Target 1/"+(1e9/ns).roundToInt()+" s at ISO $iso. Estimate assumes unchanged lens, lighting and aperture.","Clear reference"){ndRef=0L to 0}
        }
    }
    private fun samples(){
        val m=sample()?:return note("No SDR sample")
        if(table.size==12)table.removeAt(0)
        table+="ISO ${rig.live.iso}    ${rig.live.shutter}    Y′ "+CineMath94.text(m.grey)+"%    σ "+CineMath94.text(m.noise)
        confirm("Centre patch comparison",table.joinToString("\n")+"\n\nTap ISO samples after each change. Keep the grey patch equally bright and the camera still. Lower σ indicates a more uniform patch. Texture and phone processing affect this reading.","Clear"){table.clear()}
    }
    private fun chart(){
        val m=sample()
        message("Profile test · 18% grey","Record a neutral card, stepped grey wedge and colour chart under steady light. Measure the original with its published curve and range. Compare each stop and each channel.\n\nDisplay centre: "+(if(m==null)"unavailable" else CineMath94.text(m.grey)+"%")+
            "\nNominal scene-linear 18% through the BT.709 OETF: about 41%. Actual camera tone mapping may differ. HLG and vendor Log have different reference levels. No Log profile is certified here.")
    }
    private fun sample():CineMath94.Meter?{
        if(rig.mode?.hdr!=false||finder.previewStreamState.value!=PreviewView.StreamState.STREAMING)return null
        val bitmap=runCatching{finder.bitmap}.getOrNull()?:return null
        return try{
            val scaled=Bitmap.createScaledBitmap(bitmap,96,72,true)
            val px=IntArray(96*72);scaled.getPixels(px,0,96,0,0,96,72)
            if(scaled!==bitmap)scaled.recycle()
            CineMath94.meter(px,96)
        }catch(_:RuntimeException){null}finally{bitmap.recycle()}
    }
    private fun indicators(){
        val m=rig.mode
        val t=SystemClock.elapsedRealtime()
        val r=rig.live
        val rolling=rig.rolling
        val elapsed=if(rig.started==0L)0 else (t-rig.started)/1000
        val liveAngle=if(r.ns>0&&r.fps>0)CineMath94.degrees(r.fps.roundToInt(),r.ns).roundToInt().toString()+"°" else "—"
        val warning=when{
            rig.requested>0 && r.ns>0 && (abs(r.ns-rig.requested)>rig.requested*.06||r.iso!=rig.iso)->"Sensor differs from manual request"
            rig.aeLock&&!r.locked->"AE lock unconfirmed"
            rig.wbLock&&!r.balanced->"WB lock unconfirmed"
            rig.fps>0&&r.fps>0&&abs(r.fps-rig.fps)>1.2->"Frame rate differs from request"
            else->""
        }
        val power=if(Build.VERSION.SDK_INT>=29)getSystemService(PowerManager::class.java)?.currentThermalStatus?:0 else 0
        val available=CineMedia94.dir(a).usableSpace
        val budget=when{
            power>=3->"High temperature"
            available<512000000->"Storage low"
            warning.isNotBlank()->warning
            else->""
        }
        status.text=when{
            rig.stopping->"SAVING"
            rolling->"●  REC  "+String.format(Locale.US,"%02d:%02d",elapsed/60,elapsed%60)
            rig.ready->"●   READY"
            else->"STANDBY"
        }
        status.setTextColor(if(rolling)coral else if(rig.ready)mint else gold)
        format.text=(m?.let{it.label+"   /   "+it.name+" "+it.profile}?: "No active lens")+(if(look)"  ·  Warm view" else "")
        readout.text="ISO "+r.iso.takeIf{it>0}.let{it?:"—"}+"    "+r.shutter+"    "+liveAngle+"    "+(if(r.fps>0)CineMath94.text(r.fps)+" fps" else "— fps")+"    WB "+rig.wbName
        report.setTextColor(if(budget.isNotBlank())gold else dim)
        report.text=rig.issue.ifBlank{budget.ifBlank{
            if(tab==3)"Private masters  /  Save copies before uninstalling"
            else (m?.codec?:"")+"  ·  "+(if(rig.fps>0)"${rig.fps} fps requested" else "Auto fps")+"  ·  "+(if(rig.audio)"Mic on" else "Silent")+
                (if(rolling&&rig.bps>0)"  ·  "+CineMath94.text(rig.bps/1e6)+" Mb/s" else "  ·  Clean master")
        }}
        val bits=if(rolling&&rig.bps>0)rig.bps else if(rig.rate>0)rig.rate*1000000L else (if((m?.short?:0)>=2160)76000000L else 28000000L)
        footer.text=CineMath94.text(available/1e9)+" GB free\n≈ "+CineMath94.minutes(available,bits)+" min"
        rec.contentDescription=if(rolling)"Stop recording" else "Start clean recording"
        rec.isEnabled=(rig.ready||rolling)&&!rig.stopping
        rec.alpha=if(rec.isEnabled)1f else .45f
        dot.background=plate(coral,if(rolling)6 else 44,coral)
        dot.scaleX=if(rolling).60f else 1f;dot.scaleY=dot.scaleX
        if((tab==2||rolling)&&::meterLine.isInitialized){
            if(tab==2&&!rolling&&t-lastMeter>1000){rig.meter=sample();lastMeter=t;measuredAt=t}
            val s=rig.meter
            meterLine.text=when{
                rolling->"Sensor   /   "+CineMath94.text(r.fps)+" fps    "+rig.wbName+" WB\nMeter sampling paused during recording"
                s==null->"No SDR sample   ·   Inspect saved file for HDR"
                else->"Centre Y′    "+CineMath94.text(s.grey)+"%    /    Near white\n"+s.clipped.mapIndexed{i,v->"RGB"[i]+"  "+CineMath94.text(v)+"%"}.joinToString("     ")
            }
        }
    }
    private val tick=object:Runnable{
        override fun run(){if(!isDestroyed&&!isFinishing){indicators();main.postDelayed(this,500)}}
    }
    private fun library(){
        val takes=CineMedia94.takes(a)
        pair(key("Import video","pick"){importVideo()},key("Log guide","guide"){profiles()})
        if(takes.isEmpty())body.put(info("Record a clean take or import a video from Files. Saved takes include a format and frame timing report."))
        for(f in takes){
            val j=CineMedia94.data(f)
            val mark=when{
                j.optInt("finalizeError")!=0->"Interrupted"
                j.optString("state")!="inspected"->"Inspect / recover"
                else->j.optString("result")
            }
            val name=f.nameWithoutExtension.removePrefix("DU_").replace('_',' ').take(15)
            body.put(option(name+"    "+j.optString("profile"),mark+"  ·  "+CineMath94.text(f.length()/1e6)+" MB","take"){take(f)},m=3)
        }
        val imports=rig.prefs.getStringSet("uris",emptySet()).orEmpty().toList()
        for(u in imports)body.put(option("Linked original",rig.prefs.getString("name.$u",null)?:"Imported video","link"){
            val uri=Uri.parse(u)
            choose("Imported video",listOf("Inspect and grade","Remove from list")){n->
                if(n==0)inspectImport(uri) else{
                    rig.prefs.edit().putStringSet("uris",imports.toSet()-u).remove("name.$u").apply()
                    refresh()
                }
            }
        },m=3)
    }
    private fun take(f:File){
        val j=CineMedia94.data(f)
        val actions=mutableListOf("File report","Grade in editor","Save master copy","Save metadata","Recheck or recover")
        if(j.optBoolean("verifiedHlg"))actions.add("10-bit FFV1 intermediate")
        actions.add("Delete private take")
        choose(f.name,actions){i->
            when(actions[i]){
                "File report"->message(f.name,j.optString("measured","Pending. Choose Recheck or recover.")+
                    "\n\nRequested: "+j.optString("profile")+" "+j.optString("codec")+"  ·  "+j.optInt("fps").takeIf{it>0}.let{it?:"Auto"}+
                    " fps\nTimeline: "+j.optInt("projectFps")+" fps\nISO "+j.optInt("isoObserved")+"   WB "+j.optString("wb")+
                    "\nCamera gaps: "+j.optInt("gaps")+"   Finalise code: "+j.optInt("finalizeError")+"\n"+j.optString("result")+
                    "\nTiming flags gaps, repeated timestamps or over 10% uneven steps in up to 18,000 samples. Variable frame rate can cause these.")
                "Grade in editor"->edit(CineMedia94.uri(a,f))
                "Save master copy"->export(f,"video/mp4")
                "Save metadata"->export(CineMedia94.meta(f),"application/json")
                "Recheck or recover"->{
                    note("Inspecting original file")
                    CineMedia94.worker.execute{
                        val result=runCatching{CineMedia94.review(applicationContext,f).getString("measured")}.getOrDefault("Could not read the original. Keep it for recovery on a computer.")
                        runOnUiThread{if(!isDestroyed&&!isFinishing){refresh();message("Take inspection",result)}}
                    }
                }
                "10-bit FFV1 intermediate"->{
                    val est=j.optDouble("durationSec",0.0)*j.optInt("shortEdge").toDouble().pow(2)*16/9*
                        max(60,j.optInt("fps"))*3/1e9
                    confirm("10-bit editing copy","FFV1 in MKV for compatible desktop editors. This may take several minutes. Uncompressed reference at 60 fps: "+CineMath94.text(est)+" GB. Actual size varies. Keep DU open and check the destination space.","Choose file"){export(f,"video/x-matroska",true)}
                }
                else->confirm("Delete this take?","This permanently removes the original and report from private storage. Keep an exported copy first.","Delete"){
                    if(f.delete())CineMedia94.meta(f).delete() else note("Could not remove file")
                    refresh()
                }
            }
        }
    }
    private fun edit(uri:Uri){
        if(!rig.rolling)startActivity(Intent(this,DevelopUgandaEditorActivity::class.java)
            .putExtra("develop_uganda_edit_uri",uri.toString()))
    }
    private fun importVideo(){
        runCatching{startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).setType("video/*")
            .addCategory(Intent.CATEGORY_OPENABLE).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION),943)}
            .onFailure{note("No video picker installed")}
    }
    private fun inspectImport(u:Uri){
        note("Checking video format")
        val c=applicationContext
        CineMedia94.worker.execute{
            val result=runCatching{
                val size=c.contentResolver.openAssetFileDescriptor(u,"r")?.use{it.length}?:-1
                CineMedia94.inspect(c,u,size)
            }.getOrNull()
            runOnUiThread{
                if(isDestroyed||isFinishing||rig.rolling)return@runOnUiThread
                if(result==null){note("Cannot read this video. Import it again from Files.");return@runOnUiThread}
                val opts=listOf("Samsung Log · declared","Other Log · declared","HLG · declared","SDR · declared","Unknown")
                AlertDialog.Builder(a).setTitle("Source profile").setMessage(result.summary+
                    "\n\nLog requires the exact manufacturer transform. A profile label is a note only. No automatic Log conversion is applied.")
                    .setPositiveButton("Identify"){_,_->choose("Source provided by operator",opts){i->
                        val note=opts[i]+" · "+result.width+"×"+result.height
                        val links=rig.prefs.getStringSet("uris",emptySet()).orEmpty()+u.toString()
                        rig.prefs.edit().putStringSet("uris",links).putString("name.$u",note).apply()
                        tab=3;refresh()
                        confirm("Grade original?",note+"\n\nChoose a matching input LUT in the editor when needed. Check footage before exporting. Existing HDR delivery may tone-map to SDR.","Open editor"){edit(u)}
                    }}.setNegativeButton("Close",null).show()
            }
        }
    }
    private fun export(f:File,type:String,intermediate:Boolean=false){
        if(!f.isFile)return note("File unavailable")
        ffv=intermediate;copying=f
        runCatching{startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).setType(type).addCategory(Intent.CATEGORY_OPENABLE)
            .putExtra(Intent.EXTRA_TITLE,if(intermediate)f.nameWithoutExtension+".mkv" else f.name),944)}
            .onFailure{note("No file picker available");copying=null}
    }
    @Deprecated("Android result bridge")
    override fun onActivityResult(req:Int,result:Int,data:Intent?){
        super.onActivityResult(req,result,data)
        val u=data?.data
        if(result!=RESULT_OK||u?.scheme!="content"){copying=null;return}
        if(req==943){
            runCatching{contentResolver.takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION)}
            inspectImport(u)
        }
        if(req==944){
            val f=copying?:return
            copying=null
            val c=applicationContext
            val intermediate=ffv
            if(f.canonicalFile.parentFile!=CineMedia94.dir(c).canonicalFile||u.authority=="$packageName.camera.report")return
            note("Writing copy…")
            CineMedia94.worker.execute{
                val ok=runCatching{
                    if(intermediate)CineMedia94.intermediate(c,f,u)
                    else c.contentResolver.openOutputStream(u,"w")!!.use{out->f.inputStream().use{src->check(src.copyTo(out)==f.length())}}
                }
                runOnUiThread{note(if(ok.isSuccess)"Copy saved" else "Could not save. Check storage and discard the incomplete copy.")}
            }
        }
    }
}
