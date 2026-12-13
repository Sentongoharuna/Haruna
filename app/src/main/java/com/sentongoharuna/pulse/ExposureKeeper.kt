package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.hardware.camera2.CameraCharacteristics as C
import android.hardware.camera2.CaptureRequest as R
import android.hardware.camera2.CaptureResult as F
import android.os.SystemClock
import android.view.View
import android.widget.*
import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.core.Camera
import androidx.core.content.ContextCompat
import java.util.Locale

/** Separate policies for screen luminance and lens exposure. Only a result from this
 * camera can mark a hold as confirmed. Meter again at each new camera session. */
@OptIn(androidx.camera.camera2.interop.ExperimentalCamera2Interop::class)
internal class ExposureKeeper(private val host:Activity, private val page:DevelopUgandaCameraPage,
    private val getCamera:()->Camera?, private val manual:()->Boolean,
    private val releasePrior:()->Unit) {
    private val prefs=WorkflowSetup.prefs(host)
    private val key="exposure.keep.$page"
    var fixed=prefs.getBoolean(key,true)
        private set
    private var supported=false
    private var owner:Camera?=null
    private var lens=""
    private var bindTime=0L
    private var generation=0
    private var submitted=0L
    private var attempts=0
    private var seen=0
    private var last=0L
    private var state="Starting"
    private var feedback=""
    private var measured:String=""
    private var manualLast=false
    private var badge:Button?=null
    private var detail:TextView?=null
    private var updatePanel:(()->Unit)?=null
    private val density=host.resources.displayMetrics.density
    private fun label(value:String) {
        state=value
        val title=when(value) {
            "Exposure held" -> "Held"
            "Manual exposure" -> "Manual"
            "Automatic exposure" -> "Auto"
            "Lock unsupported","Lock declined","Lock unconfirmed" -> "No lock"
            else -> "Meter"
        }
        val b=badge
        if(b!=null && b.text.toString()!="☀  $title")b.text="☀  $title"
        if(b!=null && b.contentDescription!="Brightness • $state")b.contentDescription="Brightness • $state"
        detail?.text=listOf(state,measured,feedback).filter(String::isNotBlank).joinToString("\n")
    }
    fun button():Button=WorkflowSetup.button(host,"☀  Meter","du_light") { panel() }.also {
        badge=it;label(state)
    }
    fun start(cam:Camera?) {
        generation++;owner=cam;attempts=0;submitted=0;seen=0;feedback="";measured=""
        bindTime=SystemClock.elapsedRealtime();manualLast=false
        val info=cam?.let { runCatching {Camera2CameraInfo.from(it.cameraInfo)}.getOrNull() }
        lens=info?.cameraId.orEmpty()
        supported=runCatching {info?.getCameraCharacteristic(C.CONTROL_AE_LOCK_AVAILABLE)==true}.getOrDefault(false)
        updatePanel?.invoke()
        label(when{cam==null->"Starting";manual()->"Manual exposure";!fixed->"Automatic exposure";!supported->"Lock unsupported";else->"Metering once"})
    }
    private fun setLock(on:Boolean) {
        val cam=owner ?: return
        if(!supported||cam!==getCamera()||manual())return
        val ticket=++generation
        submitted=SystemClock.elapsedRealtime()
        if(on)attempts++
        label(if(on)"Requesting hold" else "Metering")
        runCatching {
            val call=Camera2CameraControl.from(cam.cameraControl).addCaptureRequestOptions(
                CaptureRequestOptions.Builder().setCaptureRequestOption(R.CONTROL_AE_LOCK,on).build())
            call.addListener({
                if(ticket==generation && owner===cam && cam===getCamera() && runCatching{call.get()}.isFailure) {
                    label("Lock declined")
                }
            },ContextCompat.getMainExecutor(host))
        }.onFailure { label("Lock declined") }
    }
    fun explicit(on:Boolean) {
        fixed=on
        prefs.edit().putBoolean(key,on).apply()
        generation++;attempts=0;submitted=0;seen=0
        bindTime=SystemClock.elapsedRealtime()
    }
    private fun change(on:Boolean) {
        releasePrior();explicit(on)
        if(manual()) { label("Manual exposure");return }
        if(!supported) {label(if(on)"Lock unsupported" else "Automatic exposure");return}
        setLock(false)
    }
    fun keepRequest(builder:CaptureRequestOptions.Builder) {
        if(fixed&&supported&&owner===getCamera()&&attempts>0&&!manual())
            builder.setCaptureRequestOption(R.CONTROL_AE_LOCK,true)
    }
    @Volatile private var lastDispatch=0L
    fun frame(id:String,request:R,result:F) {
        val now=SystemClock.elapsedRealtime()
        if(now-lastDispatch<105L)return
        lastDispatch=now
        val ae=result[F.CONTROL_AE_STATE]
        val locked=result[F.CONTROL_AE_LOCK]==true||ae==F.CONTROL_AE_STATE_LOCKED
        val asked=request[R.CONTROL_AE_LOCK]==true
        val off=result[F.CONTROL_AE_MODE]==R.CONTROL_AE_MODE_OFF
        val iso=result[F.SENSOR_SENSITIVITY]
        val ns=result[F.SENSOR_EXPOSURE_TIME]
        val ev=result[F.CONTROL_AE_EXPOSURE_COMPENSATION]
        host.runOnUiThread {
            if(host.isFinishing||host.isDestroyed||now<bindTime||id!=lens||owner==null||owner!==getCamera()||now<=last)return@runOnUiThread
            last=now
            measured=listOfNotNull(iso?.let{"ISO $it"},ns?.takeIf{it>0}?.let{String.format(Locale.US,"%.2f ms",it/1e6)},
                ev?.let{e->owner?.cameraInfo?.exposureState?.takeIf{it.isExposureCompensationSupported}?.let{String.format(Locale.US,"%+.2f EV",e*it.exposureCompensationStep.toFloat())}}).joinToString("   ·   ")
            if(off||manual()){manualLast=true;label("Manual exposure");return@runOnUiThread}
            if(manualLast){manualLast=false;attempts=0;submitted=0;seen=0;bindTime=now}
            when {
                locked -> label("Exposure held")
                !fixed -> label("Automatic exposure")
                !supported -> label("Lock unsupported")
                attempts==0 -> {
                    val settled=ae==F.CONTROL_AE_STATE_CONVERGED||ae==F.CONTROL_AE_STATE_FLASH_REQUIRED
                    seen=if(settled)seen+1 else 0
                    if((now-bindTime>=380 && seen>=2)||now-bindTime>=1900)setLock(true)
                    else label("Metering once")
                }
                now-submitted>1800 && !asked && attempts<2 -> setLock(true)
                now-submitted>1800 -> label(if(asked)"Lock unconfirmed" else "Lock declined")
                else -> label("Requesting hold")
            }
        }
    }
    private fun adjust(delta:Int?) {
        val cam=getCamera() ?: return
        if(manual()){feedback="Use shutter speed or ISO for manual exposure.";label(state);return}
        val e=cam.cameraInfo.exposureState
        if(!e.isExposureCompensationSupported)return
        val i=(delta?.let{e.exposureCompensationIndex+it}?:0).coerceIn(e.exposureCompensationRange.lower,e.exposureCompensationRange.upper)
        feedback="Adjusting exposure"
        val future=cam.cameraControl.setExposureCompensationIndex(i)
        future.addListener({
            if(cam===getCamera()){
                feedback=runCatching{future.get();""}.getOrDefault("Exposure adjustment declined")
                label(state)
            }
        },ContextCompat.getMainExecutor(host))
    }
    fun panel() {
        val box=WorkflowSetup.column(host)
        val t=WorkflowSetup.title(host,"").apply {tag="du_light_state";minLines=2;setTextColor(InterfaceSkin.active(host).accent)}
        detail=t;box.addView(t);label(state)
        WorkflowSetup.toggleFor(host,box,"Hold exposure after metering","du_light_fixed","Shoot",{fixed}) {change(it)}
        box.addView(WorkflowSetup.title(host,"On holds the first settled reading where supported. Meter again after a light change. Off follows the scene."))
        val meter=WorkflowSetup.button(host,"Meter again","du_remeter") {change(fixed)}
        box.addView(meter)
        val correction=LinearLayout(host).apply{orientation=LinearLayout.VERTICAL}
        box.addView(correction)
        updatePanel={
            meter.isEnabled=supported&&!manual()
            correction.removeAllViews()
            val e=owner?.cameraInfo?.exposureState
            if(e?.isExposureCompensationSupported==true && !manual()){
                val grid=StudioTileGrid(host,78,3)
                listOf("− EV","0 EV","+ EV").forEachIndexed{i,text->
                    grid.addView(WorkflowSetup.button(host,text,"du_ev_$i"){adjust(if(i==1)null else i-1)})
                }
                correction.addView(grid)
            } else correction.addView(WorkflowSetup.title(host,when{
                owner==null->"Waiting for the lens"
                manual()->"Adjust ISO and shutter speed in Pro controls."
                else->"EV adjustment unavailable on this lens."
            }))
        }
        updatePanel?.invoke()
        val p=WorkflowSetup.prefs(host)
        val screen=WorkflowSetup.title(host,"")
        val slider=SeekBar(host).apply {tag="du_screen_amount";max=90;progress=screenValue(host)-10;minimumHeight=(48*density).toInt();contentDescription="Screen brightness"}
        fun update(){
            slider.isEnabled=p.getBoolean(SCREEN,true)
            screen.text=if(slider.isEnabled)"Screen only    "+screenValue(host)+"%" else "Screen follows Android"
            applyDisplay(host)
        }
        WorkflowSetup.toggleFor(host,box,"Fixed screen brightness","du_screen_fixed","Direct",{p.getBoolean(SCREEN,true)}) {
            p.edit().putBoolean(SCREEN,it).apply();update()
        }
        box.addView(screen);box.addView(slider);update()
        slider.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener {
            override fun onStartTrackingTouch(s:SeekBar){}
            override fun onStopTrackingTouch(s:SeekBar){}
            override fun onProgressChanged(s:SeekBar,i:Int,user:Boolean){if(user){p.edit().putInt(AMOUNT,i+10).apply();update()}}
        })
        box.addView(WorkflowSetup.title(host,"Only this camera window changes. Photos and recordings keep their exposure."))
        WorkflowSetup.sheet(host,"Brightness",box).setOnDismissListener { if(detail===t){detail=null;updatePanel=null} }
    }
    companion object {
        const val SCREEN="screen.constant"
        const val AMOUNT="screen.manual.percent"
        fun screenValue(a:Activity):Int {
            val p=WorkflowSetup.prefs(a)
            if(!p.contains(AMOUNT)){
                val v=android.provider.Settings.System.getInt(a.contentResolver,android.provider.Settings.System.SCREEN_BRIGHTNESS,160)
                p.edit().putInt(AMOUNT,(v*100/255).coerceIn(10,100)).apply()
            }
            return p.getInt(AMOUNT,63).coerceIn(10,100)
        }
        fun applyDisplay(a:Activity) {
            val attr=a.window.attributes
            attr.screenBrightness=if(WorkflowSetup.prefs(a).getBoolean(SCREEN,true))screenValue(a)/100f else -1f
            a.window.attributes=attr
        }
    }
}
