package com.sentongoharuna.pulse

import android.graphics.Rect
import android.hardware.camera2.CameraCharacteristics as C
import android.hardware.camera2.CaptureRequest as R
import android.hardware.camera2.CaptureResult as F
import android.hardware.camera2.params.MeteringRectangle
import android.os.*
import androidx.camera.camera2.interop.*
import androidx.camera.core.Camera
import androidx.camera.core.FocusMeteringAction
import androidx.camera.view.PreviewView
import java.util.concurrent.TimeUnit
import kotlin.math.*

@OptIn(ExperimentalCamera2Interop::class)
internal class Optics995(private val rig:CineRig94,private val note:(String)->Unit){
    private val main=Handler(Looper.getMainLooper())
    val prefs get()=rig.prefs
    var previewLimit=Int.MAX_VALUE
    val preferred get()=prefs.getInt("previewWidth",Detail995.DEFAULT)
    fun width(level:Int)=min(previewLimit,Detail995.width(preferred,rig.power971.profile,level,rig.power971.risk))
    var continuous=false
    var faces=false
    var fullFaces=false
    var eye=0
    var eyeFound=false
    var regions=false
    var target:Detail100.Point?=null
    var profile=0
    private var dark=false
    private var lastTune=0L
    private fun slot()="detail100.profile.$lens"
    fun chooseProfile(id:Int){
        if(rig.rolling||rig.suspended)return
        profile=id
        prefs.edit().putInt(slot(),id).apply()
        if(id==0){
            edge=prefs.getInt("detail995.edge.$lens",-1).takeIf{it in edges}
            nr=prefs.getInt("detail995.nr.$lens",-1).takeIf{it in noise}
        }else adjust(rig.live.iso)
        rig.apply()
    }
    private fun adjust(iso:Int):Boolean{
        val (e,n)=Detail100.processing(profile,iso,dark,tracking)
        dark=iso>=800||dark&&iso>=500
        val next=e?.takeIf{it in edges}
        val noiseMode=n?.takeIf{it in noise}?:1.takeIf{it in noise}
        if(next==edge&&noiseMode==nr)return false
        edge=next;nr=noiseMode
        return true
    }
    fun trackAt(view:PreviewView,x:Float,y:Float){
        if(!regions||!continuous||tapping||rig.rack.request!=null||rig.rack.pulling)return
        val p=view.meteringPointFactory.createPoint(x,y)
        if(p.x in 0f..1f&&p.y in 0f..1f)target=Detail100.Point(p.x,p.y)
    }
    var edges=intArrayOf()
    var noise=intArrayOf()
    var hold=false
    var tapping=false
    var tracking=false
    var face:Rect?=null
    var edge:Int?=null
    var nr:Int?=null
    var af="Auto"
    var observed="Camera default"
    private var bypass=false
    fun recover():Boolean {
        if(bypass||(!continuous&&nr==null&&edge==null))return false
        bypass=true
        tracking=false;faces=false;continuous=false;edge=null;nr=null;target=null;profile=0
        note("Detail settings unavailable. Retrying with camera defaults.")
        return true
    }
    private var token=0
    private var lastRegion=0L
    private var lens=""
    fun configure(c:Camera2CameraInfo) {
        bypass=false
        continuous=c.getCameraCharacteristic(C.CONTROL_AF_AVAILABLE_MODES)?.contains(R.CONTROL_AF_MODE_CONTINUOUS_VIDEO)==true
        regions=continuous&&(c.getCameraCharacteristic(C.CONTROL_MAX_REGIONS_AF)?:0)>0
        val modes=c.getCameraCharacteristic(C.STATISTICS_INFO_AVAILABLE_FACE_DETECT_MODES)?:intArrayOf()
        fullFaces=regions&&R.STATISTICS_FACE_DETECT_MODE_FULL in modes
        faces=fullFaces||regions&&R.STATISTICS_FACE_DETECT_MODE_SIMPLE in modes
        edges=c.getCameraCharacteristic(C.EDGE_AVAILABLE_EDGE_MODES)?:intArrayOf()
        noise=c.getCameraCharacteristic(C.NOISE_REDUCTION_AVAILABLE_NOISE_REDUCTION_MODES)?:intArrayOf()
        if(lens!=c.cameraId){lens=c.cameraId;tracking=false;hold=false}
        tracking=tracking&&faces
        if(!fullFaces)eye=0
        profile=prefs.getInt(slot(),0).coerceIn(0,3)
        dark=false
        edge=prefs.getInt("detail995.edge.$lens",-1).takeIf{it in edges}
        nr=prefs.getInt("detail995.nr.$lens",-1).takeIf{it in noise}
        if(profile!=0)adjust(0)
    }
    fun tune(sharp:Boolean,value:Int?){
        if(rig.rolling||rig.suspended)return
        if(profile!=0)chooseProfile(0)
        val key=if(sharp)"edge" else "nr"
        if(sharp)edge=value else nr=value
        prefs.edit().putInt("detail995.$key.$lens",value?:-1).apply()
        rig.apply()
    }
    fun clear(){
        token++;main.removeCallbacksAndMessages(null)
        tapping=false;face=null;target=null;eyeFound=false;lastRegion=0L;af="Auto";observed="Camera default"
    }
    fun options(b:CaptureRequestOptions.Builder,manual:Boolean){
        edge?.let{b.setCaptureRequestOption(R.EDGE_MODE,it)}
        nr?.let{b.setCaptureRequestOption(R.NOISE_REDUCTION_MODE,it)}
        if(!manual&&!tapping&&continuous){
            b.setCaptureRequestOption(R.CONTROL_AF_MODE,R.CONTROL_AF_MODE_CONTINUOUS_VIDEO)
            if(tracking&&faces){
                b.setCaptureRequestOption(R.STATISTICS_FACE_DETECT_MODE,if(fullFaces)R.STATISTICS_FACE_DETECT_MODE_FULL else R.STATISTICS_FACE_DETECT_MODE_SIMPLE)
            }
            if(regions&&(tracking||target!=null))face?.let{b.setCaptureRequestOption(R.CONTROL_AF_REGIONS,arrayOf(MeteringRectangle(it,900)))}
        }
    }
    fun tap(camera:Camera,view:PreviewView,x:Float,y:Float){
        val point=view.meteringPointFactory.createPoint(x,y,.14f)
        val builder=FocusMeteringAction.Builder(point,FocusMeteringAction.FLAG_AF)
        if(hold)builder.disableAutoCancel() else builder.setAutoCancelDuration(3,TimeUnit.SECONDS)
        val action=builder.build()
        if(!camera.cameraInfo.isFocusMeteringSupported(action))return note("Tap focus unavailable")
        rig.rack.cancel();rig.rack.request=null
        clear();tapping=true
        val current=token
        rig.apply(true)
        val result=camera.cameraControl.startFocusAndMetering(action)
        result.addListener({
            if(current==token&&!rig.a.isDestroyed&&!runCatching{result.get().isFocusSuccessful}.getOrDefault(false)){
                note("Focus unconfirmed. Tap a higher contrast edge.")
                rig.autoFocus()
            }
        },androidx.core.content.ContextCompat.getMainExecutor(rig.a))
        if(!hold)main.postDelayed({if(token==current&&tapping&&!rig.a.isDestroyed)rig.autoFocus()},3050)
    }
    fun observe(result:F){
        af=when(result[F.CONTROL_AF_STATE]){
            F.CONTROL_AF_STATE_PASSIVE_FOCUSED->"AF focused"
            F.CONTROL_AF_STATE_FOCUSED_LOCKED->if(hold)"AF locked" else "Tap focused"
            F.CONTROL_AF_STATE_NOT_FOCUSED_LOCKED,F.CONTROL_AF_STATE_PASSIVE_UNFOCUSED->"AF unconfirmed"
            F.CONTROL_AF_STATE_ACTIVE_SCAN,F.CONTROL_AF_STATE_PASSIVE_SCAN->"Focusing"
            else->if(rig.rack.request!=null)"Manual" else "Auto"
        }
        fun label(v:Int?)=when(v){0->"off";1->"fast";2->"HQ";3->"minimal";4->"ZSL";else->"—"}
        observed="Edge "+label(result[F.EDGE_MODE])+" · Noise "+label(result[F.NOISE_REDUCTION_MODE])
        if(!rig.ready&&!rig.rolling)return
        val now=SystemClock.elapsedRealtime()
        if(profile!=0&&!bypass&&!tapping&&!rig.rack.pulling&&now-lastTune>=1500){
            lastTune=now
            if(adjust(result[F.SENSOR_SENSITIVITY]?:0))rig.apply(true)
        }
        if(!regions||(!tracking&&target==null)||tapping||rig.rack.request!=null||rig.rack.pulling)return
        if(now-lastRegion<280)return
        lastRegion=now
        val crop=result[F.SCALER_CROP_REGION]?:return
        val old=face
        fun box(x:Int,y:Int,r:Int)=Rect(x-r,y-r,x+r,y+r).takeIf{it.intersect(crop)&&!it.isEmpty}
        eyeFound=false
        val next=target?.let{p->box(crop.left+(crop.width()*p.x).toInt(),crop.top+(crop.height()*p.y).toInt(),max(4,min(crop.width(),crop.height())/16))}
            ?:if(tracking&&faces){
                val choices=result[F.STATISTICS_FACES].orEmpty().filter{it.score>=50&&Rect.intersects(it.bounds,crop)}
                val f=if(old==null)choices.maxByOrNull{it.bounds.width()*it.bounds.height()}
                    else choices.minByOrNull{abs(it.bounds.centerX()-old.centerX())+abs(it.bounds.centerY()-old.centerY())}
                val point=when(eye){1->f?.leftEyePosition;2->f?.rightEyePosition;else->null}
                if(f!=null&&point!=null&&crop.contains(point.x,point.y)){
                    eyeFound=true
                    box(point.x,point.y,max(5,f.bounds.width()/9))
                }else f?.let{Rect(it.bounds).takeIf{rect->rect.intersect(crop)}}
            }else null
        if(next==null&&old==null)return
        if(next!=null&&old!=null&&abs(next.centerX()-old.centerX())<max(1,old.width()/5)&&
            abs(next.centerY()-old.centerY())<max(1,old.height()/5)&&abs(next.width()-old.width())<max(1,old.width()/4))return
        face=next
        rig.apply(true)
    }
}
