package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.graphics.*
import android.hardware.*
import android.hardware.camera2.CameraCharacteristics as C
import android.hardware.camera2.CaptureRequest as R
import android.os.Build
import android.view.*
import android.widget.*
import androidx.camera.camera2.interop.*
import androidx.camera.core.Camera
import androidx.camera.view.PreviewView
import java.util.concurrent.Executors
import kotlin.math.*

/** Per-lens sensor requests. ExposureController remains the only AE and lock owner. */
internal class ModeTools(val a:Activity,val page:DevelopUgandaCameraPage,val mode:ShootMode,val lens:LensReport) {
    val prefix="mode4.$page.$mode."+lens.id+"."
    private val p=WorkflowSetup.prefs(a)
    private val c=lens.characteristics
    private val keys=c?.availableCaptureRequestKeys.orEmpty()
    private val focusLimit=c?.get(C.LENS_INFO_MINIMUM_FOCUS_DISTANCE)?.takeIf{it>0f && R.LENS_FOCUS_DISTANCE in keys &&
        R.CONTROL_AF_MODE in keys && c?.get(C.CONTROL_AF_AVAILABLE_MODES)?.contains(R.CONTROL_AF_MODE_OFF)==true}
    private val kelvin=if(Build.VERSION.SDK_INT>=36 && R.COLOR_CORRECTION_COLOR_TEMPERATURE in keys &&
        R.CONTROL_AWB_MODE in keys && R.COLOR_CORRECTION_MODE in keys &&
        c?.get(C.COLOR_CORRECTION_AVAILABLE_MODES)?.contains(R.COLOR_CORRECTION_MODE_CCT)==true &&
        c[C.CONTROL_AWB_AVAILABLE_MODES]?.contains(R.CONTROL_AWB_MODE_OFF)==true)c[C.COLOR_CORRECTION_COLOR_TEMPERATURE_RANGE] else null
    private val balances=linkedMapOf(R.CONTROL_AWB_MODE_AUTO to "Auto",R.CONTROL_AWB_MODE_DAYLIGHT to "Daylight",
        R.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT to "Cloudy",R.CONTROL_AWB_MODE_SHADE to "Shade",
        R.CONTROL_AWB_MODE_INCANDESCENT to "Tungsten",R.CONTROL_AWB_MODE_FLUORESCENT to "Fluorescent")
        .filterKeys {R.CONTROL_AWB_MODE in keys && c?.get(C.CONTROL_AWB_AVAILABLE_MODES)?.contains(it)==true}
    private val wb get()=p.getInt(prefix+"wb",R.CONTROL_AWB_MODE_AUTO)
    private val temp get()=p.getInt(prefix+"K",0)
    val manualFocus get()=focusLimit!=null && p.getFloat(prefix+"focus",-1f)>=0f
    val fixed get()=temp>0 && kelvin!=null || wb in balances && wb!=R.CONTROL_AWB_MODE_AUTO
    fun flag(key:String)=p.getBoolean(prefix+key,false)
    fun manual(l:ExposureCapabilities?,period:Long):SensorSetting? {
        val iso=p.getInt(prefix+"iso",0)
        if(iso<=0 || l==null)return null
        return SensorSetting.fit(l,iso,p.getLong(prefix+"ns",period),period,mode.still)
    }
    fun ev()=p.getInt(prefix+"ev",0)
    fun ev(value:Int){p.edit().putInt(prefix+"ev",value).apply()}
    fun save(s:SensorSetting?){
        p.edit().putInt(prefix+"iso",s?.iso ?:0).putLong(prefix+"ns",s?.shutter ?:0L).apply()
    }
    private val curvePoints=(c?.get(C.TONEMAP_MAX_CURVE_POINTS) ?:0).coerceIn(0,64)
    private val canFlatten=mode==ShootMode.EXPERT_VIDEO && curvePoints>=16 && R.TONEMAP_MODE in keys && R.TONEMAP_CURVE in keys &&
        c?.get(C.TONEMAP_AVAILABLE_TONE_MAP_MODES)?.contains(R.TONEMAP_MODE_CONTRAST_CURVE)==true
    private val sdr=canFlatten && MoviePlan.read(a,page).range==1 && when(a){
        is DevelopUgandaCameraActivity->a.hasSdrMaster()
        is DevelopUgandaLiveActivity->a.hasSdrMaster()
        else->false
    }
    fun overlay(b:CaptureRequestOptions.Builder){
        val sensor=c ?:return
        val setting=MainSensorControls()
        if(temp>0 && kelvin!=null){
            setting.kelvin=kelvin.clamp(temp)
            if(Build.VERSION.SDK_INT>=36 && R.COLOR_CORRECTION_COLOR_TINT in keys)setting.tint=p.getInt(prefix+"tint",0).coerceIn(-50,50)
        }
        else if(wb in balances && p.contains(prefix+"wb"))setting.awb=wb
        if(focusLimit!=null)setting.focus=p.getFloat(prefix+"focus",-1f).takeIf {it>=0}?.coerceAtMost(focusLimit)
        setting.apply(b,sensor,30,mode.still)
        if(mode.still && !mode.expert && Studio41.on(a,page,71) &&
            R.NOISE_REDUCTION_MODE in keys && sensor[C.NOISE_REDUCTION_AVAILABLE_NOISE_REDUCTION_MODES]?.contains(R.NOISE_REDUCTION_MODE_HIGH_QUALITY)==true)
            b.setCaptureRequestOption(R.NOISE_REDUCTION_MODE,R.NOISE_REDUCTION_MODE_HIGH_QUALITY)
        if(mode.still && mode.expert && Studio41.on(a,page,72) &&
            R.COLOR_CORRECTION_ABERRATION_MODE in keys && sensor[C.COLOR_CORRECTION_AVAILABLE_ABERRATION_MODES]?.contains(R.COLOR_CORRECTION_ABERRATION_MODE_HIGH_QUALITY)==true)
            b.setCaptureRequestOption(R.COLOR_CORRECTION_ABERRATION_MODE,R.COLOR_CORRECTION_ABERRATION_MODE_HIGH_QUALITY)
        if(sdr && flag("flat")){
            // A shared, monotonic SDR curve. Give the shadow end more sampling points.
            val points=FloatArray(curvePoints*2)
            for(i in 0 until curvePoints){
                val t=i.toDouble()/(curvePoints-1)
                points[2*i]=t.pow(2.2).toFloat()
                points[2*i+1]=(.035+.93*t).toFloat()
            }
            val curve=android.hardware.camera2.params.TonemapCurve(points,points,points)
            b.setCaptureRequestOption(R.TONEMAP_MODE,R.TONEMAP_MODE_CONTRAST_CURVE)
            b.setCaptureRequestOption(R.TONEMAP_CURVE,curve)
        }
    }
    fun addPanel(root:LinearLayout,live:(()->Unit)?=null,refresh:()->Unit){
        fun slider(title:String,key:String,limit:Int,value:Int,text:(Int)->String,write:(Int)->Unit){
            val label=WorkflowSetup.title(a,title+"  ·  "+text(value));root.addView(label)
            val bar=SeekBar(a).apply {
                tag="m4_"+key;contentDescription=title;max=limit;progress=value
                minimumHeight=(48*resources.displayMetrics.density).toInt()
                setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                    override fun onStartTrackingTouch(v:SeekBar){}
                    override fun onProgressChanged(v:SeekBar,x:Int,user:Boolean){
                        label.text=title+"  ·  "+text(x)
                        if(user){write(x);live?.invoke()}
                    }
                    override fun onStopTrackingTouch(v:SeekBar){write(v.progress)}
                })
            }
            root.addView(bar)
        }
        if(focusLimit!=null) {
            val pos=p.getFloat(prefix+"focus",-1f)
            slider("Focus","focus",101,if(pos<0)0 else 1+(pos/focusLimit*100).roundToInt().coerceIn(0,100),
                {if(it==0)"Continuous AF" else if(it==1)"Infinity" else String.format(java.util.Locale.US,"%.2f D",(it-1)*focusLimit/100f)}){
                p.edit().putFloat(prefix+"focus",if(it==0)-1f else (it-1)*focusLimit/100f).apply()
            }
        }else root.addView(WorkflowSetup.title(a,"Manual focus unavailable on this lens"))
        if(kelvin!=null){
            val count=((kelvin.upper-kelvin.lower)/50).coerceAtLeast(1)
            slider("White balance","kelvin",count+1,if(temp==0)0 else ((temp-kelvin.lower)/50+1).coerceIn(1,count+1),
                {if(it==0)"Auto" else (kelvin.lower+(it-1)*50).toString()+" K"}){
                p.edit().putInt(prefix+"K",if(it==0)0 else kelvin.lower+(it-1)*50).putInt(prefix+"wb",R.CONTROL_AWB_MODE_AUTO).apply()
            }
            if(Build.VERSION.SDK_INT>=36 && R.COLOR_CORRECTION_COLOR_TINT in keys){
                slider("Tint in Kelvin mode","tint",100,p.getInt(prefix+"tint",0).coerceIn(-50,50)+50,{(it-50).toString()}){
                    p.edit().putInt(prefix+"tint",it-50).apply()
                }
            }
        }else if(balances.size>1) {
            val list=balances.keys.toList()
            val btn=WorkflowSetup.button(a,"WB   ·   "+(balances[wb] ?: "Auto"),"m4_wb"){}
            btn.setOnClickListener {
                val choice=list[(list.indexOf(wb)+1)%list.size]
                p.edit().putInt(prefix+"wb",choice).apply()
                live?.invoke();btn.text="WB   ·   "+balances[choice]
            }
            root.addView(btn)
            root.addView(WorkflowSetup.title(a,"Native Kelvin control unavailable. These are the lens’s white balance presets."))
        }
        if(sdr){
            WorkflowSetup.toggle(a,root,"Flat SDR","m4_flat",{flag("flat")}){v->p.edit().putBoolean(prefix+"flat",v).apply();live?.invoke()}
            root.addView(WorkflowSetup.title(a,"Optional lower contrast for grading. Keeps SDR capture and does not add sensor range."))
        }else if(canFlatten)root.addView(WorkflowSetup.title(a,"Choose SDR in Video master and reopen Set to enable Flat."))
        for((id,title) in listOf("hist" to "Histogram","zebra" to "Zebras","peak" to "Focus peaking","grid" to "Grid","level" to "Level")){
            if(id=="level" && a.getSystemService(SensorManager::class.java).getDefaultSensor(Sensor.TYPE_ACCELEROMETER)==null)continue
            WorkflowSetup.toggle(a,root,title,"m4_"+id,{flag(id)}){v->
                p.edit().putBoolean(prefix+id,v).apply();refresh()
            }
        }
    }
    fun clear(){
        val edit=p.edit()
        for(key in p.all.keys.filter{it.startsWith(prefix)})edit.remove(key)
        edit.apply()
    }
}

internal object ModePanel {
    fun show(a:Activity,page:DevelopUgandaCameraPage,mode:ShootMode,camera:Camera?,busy:()->Boolean,
        assist:()->Unit,rebind:()->Unit,previewView:PreviewView) {
        if(busy()){Toast.makeText(a,"Finish this take to change mode settings",Toast.LENGTH_SHORT).show();return}
        val root=WorkflowSetup.column(a)
        val e=a.exposureEngine()
        val kit=e?.tools
        val k=kit?.prefix
        fun sensorSnapshot():Map<String,Any?> = if(k==null)emptyMap() else WorkflowSetup.prefs(a).all.filterKeys {it in listOf(k+"K",k+"wb",k+"focus",k+"flat")}
        val old=sensorSnapshot()
        val raw=mode.still && mode.expert && StillCapabilities.raw(camera?.cameraInfo)
        var changes=false
        fun button(title:String,tag:String,action:()->Unit){root.addView(WorkflowSetup.button(a,title,"m4_"+tag,action))}
        FinderFraming.add(a,page,previewView,root)
        button("Camera profiles and take checks","field53"){Capture53.show(a,page,mode)}
        if(e?.limits!=null && !mode.still)button("Mixed light   /   Tone, colour and motion","mixed"){MixedPanel.camera(a,e)}
        if(e?.limits!=null && !mode.still)button("Steady capture   ·   "+e.motion.title,"steady"){SteadyPanel.show(a,e)}
        if(e?.limits!=null)root.addView(WorkflowSetup.button(a,"Subject detail   ·   "+e.motion.title,"d5_open"){DetailPanel.show(a,e)})
        if(mode.pro){
            val caption=if(e?.limits?.manual==true)"Exposure   /   ISO, shutter and EV" else "Exposure   /   Locks and EV"
            button(caption,"exposure"){if(e!=null)ExposurePanel.show(a,e)}
            if(e!=null && e.limits?.manual==true && !mode.still){
                root.addView(WorkflowSetup.title(a,"Manual shutter   /   Match the current brightness and hold white balance"))
                for(rate in listOf(50,60,100,120))button("1/"+rate+" s   ·   Match ISO","match40_"+rate){
                    val now=e.fresh
                    val cap=e.limits
                    val iso=now?.iso
                    val ns=now?.shutter
                    val target=1_000_000_000L/rate
                    val match=if(iso!=null && ns!=null && ns>0)(iso.toDouble()*ns/target).roundToInt() else 0
                    val setting=if(cap?.manual==true && e.steadyAvailable && match>0)
                        SensorSetting.fit(cap,match,target,e.framePeriod) else null
                    val msg=when{
                        setting==null->"Wait for a live reading while the camera is idle"
                        setting.shutter!=target || setting.iso!=match->"Outside this lens or frame rate’s range. Settings unchanged."
                        else->{ e.manual(setting); "Requested 1/"+rate+" s   ·   ISO "+match }
                    }
                    Toast.makeText(a,msg,Toast.LENGTH_SHORT).show()
                }
            }
            if(kit!=null)kit.addPanel(root,refresh=assist)
            else root.addView(WorkflowSetup.title(a,"Sensor controls need an active standard camera session."))
        }
        e?.detail?.let {profile->
            val reading=e.fresh
            root.addView(WorkflowSetup.title(a,"Subject detail   /   "+(reading?.focus ?: "Reading camera")+"\n"+
                NaturalDetail.exposure(reading?.iso,reading?.shutter)))
            if(profile.eligible){
                WorkflowSetup.toggle(a,root,"Fine texture","m4_texture",{profile.fine}){on->
                    profile.choose(on);changes=true
                }
                root.addView(WorkflowSetup.title(a,"On uses lighter noise reduction where possible. Expect more grain. Off favours noise control. Manual sensor choices take priority."))
            }
            if(!mode.pro)button("Exposure and re-meter","exposure"){ExposurePanel.show(a,e)}
        }
        if(mode.still){
            if(raw){
                WorkflowSetup.toggle(a,root,"RAW + JPEG","m4_raw",{PhotoSettings.read(a,page).raw}){yes->
                    val oldPhoto=PhotoSettings.read(a,page)
                    oldPhoto.copy(engine=if(yes && oldPhoto.vendor)0 else oldPhoto.engine,raw=yes).save(a,page)
                    changes=true
                }
            }else if(mode.expert)root.addView(WorkflowSetup.title(a,"This lens does not offer RAW + JPEG together."))
            button("Photo quality and comparison","photo"){PhotoControls.show(a,page){changes=true}}
        }else{
            button(if(mode.expert)"Codec, bitrate, fps, HDR and audio" else "Video master","video"){
                VideoDesk.show(a,page){changes=true}
            }
            button("File report","review"){VideoReport.show(a,page)}
        }
        if(kit!=null){
            button("Reset manual settings","reset_tools"){kit.clear();changes=true;assist();Toast.makeText(a,"Reopen controls to see defaults",Toast.LENGTH_SHORT).show()}
        }
        root.addView(WorkflowSetup.title(a,"Close this panel to apply sensor and recording changes."))
        val dlg=WorkflowSetup.sheet(a,mode.title+"   /   "+DevelopUgandaModeProfiles.forPage(page).shortName,root)
        dlg.setOnDismissListener{if(!busy() && (changes || old!=sensorSnapshot()))rebind()}
    }
}

/** Preview analysis and level stay outside every recording surface. */
internal class ModeMonitor(
    private val host:Activity,private val preview:PreviewView,private val source:()->ModeTools?
):FrameLayout(host),SensorEventListener {
    private val marks=DevelopUgandaShotAssistView(host)
    private val sensor=host.getSystemService(SensorManager::class.java)
    private val pen=Paint(Paint.ANTI_ALIAS_FLAG)
    private val d=resources.displayMetrics.density
    private var grid=false
    private var level=false
    private var hist=false
    private var edge=0
    private var tilt=0f
    private var known=false
    private var values=IntArray(64)
    private var busy=false
    private val chart=object:View(host){
        override fun onDraw(c:Canvas){
            val w=width.toFloat();val h=height.toFloat()
            pen.strokeWidth=d;pen.color=0x9ad3edf7.toInt()
            if(grid)for(i in 1..2){c.drawLine(w*i/3,0f,w*i/3,h,pen);c.drawLine(0f,h*i/3,w,h*i/3,pen)}
            if(level && known){
                c.save();c.translate(w*.5f,h*.5f);c.rotate(-tilt)
                pen.strokeWidth=2*d;pen.color=if(abs(tilt)<1.5f)0xff76efbf.toInt() else Color.WHITE
                c.drawLine(-48*d,0f,48*d,0f,pen);c.restore()
            }
            if(hist && values.maxOrNull()!!>0){
                val peak=values.maxOrNull()!!.toFloat()
                val left=12*d;val base=h*.47f;val dx=min(w*.36f,144*d)/values.size
                pen.color=0xb305111d.toInt();c.drawRoundRect(left-4*d,base-65*d,left+dx*64+4*d,base+5*d,5*d,5*d,pen)
                pen.strokeWidth=dx*.85f;pen.color=0xffa2eddb.toInt()
                for(i in values.indices)c.drawLine(left+i*dx,base,left+i*dx,base-60*d*values[i]/peak,pen)
            }
        }
    }
    init{tag="m4_overlay";addView(marks,LayoutParams(-1,-1));addView(chart,LayoutParams(-1,-1))}
    private val sample=object:Runnable{
        override fun run(){
            if(!isAttachedToWindow || (!hist && edge==0))return
            if(EngineTrace.relieve(host)){postDelayed(this,800);return}
            if(isShown && !busy && hasWindowFocus()){
                val bitmap=runCatching {preview.bitmap}.getOrNull()
                if(bitmap!=null){
                    if(edge!=0)marks.submitFrame(bitmap)
                    if(hist){
                        busy=true
                        worker.execute{
                            val bins=IntArray(64)
                            runCatching{
                                val scaled=Bitmap.createScaledBitmap(bitmap,128,96,true)
                                val pixels=IntArray(128*96);scaled.getPixels(pixels,0,128,0,0,128,96)
                                if(scaled!==bitmap)scaled.recycle()
                                for(color in pixels){
                                    val y=(Color.red(color)*54+Color.green(color)*183+Color.blue(color)*19) shr 8
                                    bins[LightScopeHistogram.bin(y)]++
                                }
                            }
                            post {busy=false;values=bins;chart.invalidate()}
                        }
                    }
                }
            }
            postDelayed(this,550)
        }
    }
    fun refresh(){
        val t=source()
        grid=t?.flag("grid")==true;hist=t?.flag("hist")==true
        level=t?.flag("level")==true
        edge=(if(t?.flag("peak")==true)1 else 0)+(if(t?.flag("zebra")==true)2 else 0)
        marks.setAssistMode(edge)
        sensor.unregisterListener(this)
        if(level && isAttachedToWindow && windowVisibility==VISIBLE)sensor.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let {
            sensor.registerListener(this,it,SensorManager.SENSOR_DELAY_UI)
        }
        removeCallbacks(sample);if(hist || edge!=0)post(sample)
        chart.invalidate()
    }
    override fun onWindowVisibilityChanged(v:Int){super.onWindowVisibilityChanged(v);if(isAttachedToWindow)refresh()}
    override fun onDetachedFromWindow(){sensor.unregisterListener(this);removeCallbacks(sample);super.onDetachedFromWindow()}
    override fun onAccuracyChanged(s:Sensor?,accuracy:Int){}
    override fun onSensorChanged(e:SensorEvent){
        val x=e.values[0];val y=e.values[1]
        known=x*x+y*y>4
        val angle=Math.toDegrees(atan2(x.toDouble(),y.toDouble())).toFloat()
        tilt=(angle+225f)%90f-45f
        chart.invalidate()
    }
    companion object{private val worker=Executors.newSingleThreadExecutor()}
}
