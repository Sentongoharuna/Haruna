package com.sentongoharuna.pulse

import android.animation.ValueAnimator
import android.app.Activity
import android.content.*
import android.graphics.*
import android.hardware.*
import android.hardware.camera2.CaptureResult
import android.media.*
import android.net.Uri
import android.os.*
import android.view.*
import android.widget.*
import androidx.camera.core.FocusMeteringAction
import androidx.camera.view.PreviewView
import kotlin.math.*

internal class EngineTrace(val a:Activity):SensorEventListener{
    companion object{
        @Volatile var skew=0L
        @Volatile var readAt=0L
        fun readout(result:CaptureResult){
            skew=result[CaptureResult.SENSOR_ROLLING_SHUTTER_SKEW] ?:0
            readAt=SystemClock.elapsedRealtime()
        }
        fun relieve(host:Activity):Boolean{
            val f=IslandFeed.forHost(host)
            return f.recording && (f.gaps ?:0L)>0 && EngineIndex.on(host,f.page,66)
        }
    }
    private val mgr=a.getSystemService(SensorManager::class.java)
    private val samples=ArrayList<Double>()
    private var start=0L
    var e:Engine20?=null
    fun start(engine:Engine20){
        stop(null);samples.clear();e=engine;start=SystemClock.elapsedRealtime()
        if(engine.on(64))mgr?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)?.let{mgr.registerListener(this,it,SensorManager.SENSOR_DELAY_UI)}
    }
    override fun onAccuracyChanged(s:Sensor?,accuracy:Int){}
    override fun onSensorChanged(event:SensorEvent){
        if(skew !in 1..100000000 || SystemClock.elapsedRealtime()-readAt>600)return
        if(samples.size<40000)samples+=event.values[1]*skew.toDouble()/1e9
    }
    fun stop(u:Uri?){
        mgr?.unregisterListener(this)
        val x=e ?:return;e=null
        if(u!=null){
            x.put("logUri",u.toString())
            x.put("sensorRate",listOfNotNull(x.feed.fps?.let{fmt20(it)+" fps"},x.feed.gaps?.let{"~"+it+" gaps"}).joinToString(" • "))
            val s=samples.sorted()
            val m=s.getOrNull(s.size/2) ?:0.0
            val reliable=s.size>=8 && abs(m)>.0001 && s.count{it*m>0}>s.size*.70
            x.put("pan",if(reliable)m.toString() else "")
        }
        samples.clear()
    }
}
internal fun Engine20.begin20(){
    put("lastSetup",snapshot())
    motionTrace.start(this)
    EngineRelay.begin(this)
}
internal fun Engine20.end20(u:Uri?){
    motionTrace.stop(u);EngineRelay.finish(this)
}
internal fun Engine20.zoomSweep(){
    val c=camera() ?:return tell("Lens not ready")
    val start=c.cameraInfo.zoomState.value ?:return tell("No zoom control")
    val target=(num("zoomTo",200)/100f).coerceIn(start.minZoomRatio,start.maxZoomRatio)
    val lens=a.exposureEngine()?.fresh?.lens
    close()
    val original=start.zoomRatio
    var before=original
    val locked=read("handoff")=="Stop on switch"
    ValueAnimator.ofFloat(original,target).apply{
        duration=num("travel",3)*1000L
        interpolator=android.view.animation.AccelerateDecelerateInterpolator()
        addUpdateListener{anim->
            val now=a.exposureEngine()?.fresh?.lens
            if(!host.isAttachedToWindow || c!==camera() || !on(63)){anim.cancel()}
            else if(locked && lens!=null && now!=null && now!=lens){
                c.cameraControl.setZoomRatio(before);anim.cancel()
                Toast.makeText(a,"Optic changed • stopped zoom",Toast.LENGTH_SHORT).show()
            }else{
                val v=anim.animatedValue as Float
                c.cameraControl.setZoomRatio(v)
                if(abs(v-before)>.14f)before=v
            }
        };start()
    }
}
internal fun Engine20.video20(){
    when(n){
        59->{
            sources();option("region","Region",listOf("Lettering","Faces","Background","Whole scene"))
            slider("x59","Centre X",50,15,85);slider("y59","Centre Y",50,15,85);slider("power","Sharpening",42,0,100)
            action("Render selective detail"){idle{job{
                val v=file();val region=read("region","Lettering")
                val amount=num("power",42)/100.0*(if(region=="Faces").45 else 1.15)
                val sharp="unsharp=5:5:"+fmt20(amount)+":3:3:0"
                if(region=="Whole scene") EngineMedia.render(this,v,sharp,"Detail")
                else{
                    val x=fmt20(num("x59",50)/100.0);val y=fmt20(num("y59",50)/100.0)
                    val layers=if(region=="Background")"[0:v]split=2[raw][copy];[raw]"+sharp+"[base];[copy]" else "[0:v]split=2[base][copy];[copy]"+sharp+","
                    val g=layers+"crop=trunc(iw*0.15)*2:trunc(ih*0.15)*2:iw*"+x+"-ow/2:ih*"+y+"-oh/2[patch];[base][patch]overlay=W*"+x+"-w/2:H*"+y+"-h/2[out]"
                    EngineMedia.render(this,v,g,"Detail",true)
                }
            }}}
            result()
        }
        60->{
            sources()
            slider("denoise","Shadow noise reduction",45,5,90)
            option("align","Frame alignment",listOf("Stationary","Handheld"))
            note("Temporal averaging rejects large changes. Handheld alignment compensates global shake and can crop edges. Creates an SDR review copy.")
            action("Render clean shadows"){idle{job{
                val k=num("denoise",45)/100.0
                val filter=(if(read("align")=="Handheld")"deshake=rx=16:ry=16:edge=mirror," else "")+
                    "atadenoise=0a="+fmt20(.01+k*.055)+":0b="+fmt20(.025+k*.105)+":1a=0.04:1b=0.08:2a=0.04:2b=0.08:s=5"
                EngineMedia.render(this,file(),filter,"Temporal")
            }}}
            result()
        }
        61->{
            sources()
            note("Adjust the three crop amounts to keep a fixed building edge steady during the A–B–C focus move.")
            slider("breathA","A • start",0,0,15);slider("breathB","B • middle",3,0,15);slider("breathC","C • end",0,0,15)
            slider("middle","B location",50,5,95)
            action("Calibrate and render focus move"){idle{job{
                val v=file();val duration=ClarityExport.info(a,v).duration/1000.0
                val q=fmt20(duration*num("middle",50)/100);val end=fmt20(duration)
                val start=num("breathA",0);val mid=num("breathB",3);val finish=num("breathC",0)
                val z="(1+if(lt(t,"+q+"),"+start+"+"+(mid-start)+"*t/"+q+","+mid+"+"+(finish-mid)+"*(t-"+q+")/("+end+"-"+q+"))/100)"
                val info=ClarityExport.info(a,v)
                EngineMedia.render(this,v,"scale=w='2*ceil(iw*"+z+"/2)':h='2*ceil(ih*"+z+"/2)':eval=frame,crop="+(info.w/2*2)+":"+(info.h/2*2)+",setsar=1","Focus")
            }}}
            result()
        }
        62->{
            note("Pick a subject. While tracking, request autofocus only after the subject returns and stays visible for the chosen delay. Manual focus takes priority.")
            slider("waitAF","Wait after interruption",650,100,3000," ms")
            slider("repeatAF","Refocus interval",1500,600,5000," ms")
            action("Pick a subject"){track20()}
        }
        63->{
            note("Uses the phone’s lens transition. When physical lens IDs are exposed, Stop on switch backs up to the last zoom step.")
            slider("zoomTo","End zoom",200,50,1000,"%")
            slider("travel","Travel",3,1,15," s")
            option("handoff","Optic policy",listOf("Allow handoff","Stop on switch"))
            action("Start smooth zoom"){zoomSweep()}
        }
        64->{
            sources()
            note("Enable before filming a steady horizontal pan. The gyro and readout timing estimate a constant shear for that take. Variable pans need manual inspection.")
            slider("fov","Horizontal field of view",65,25,115,"°")
            option("sign","Direction",listOf("Normal","Reverse"))
            action("Measure pan and preview crop"){job{
                val shear=panPixels()
                "Estimated correction "+shear+" px • "+(abs(shear)*2)+" px total edge crop"
            }}
            action("Correct pan in a copy"){idle{job{
                val s=panPixels();val v=ClarityExport.info(a,file());val k=abs(s)
                val graph="perspective=x0="+s+":y0=0:x1=W+"+s+":y1=0:x2="+(-s)+":y2=H:x3=W-"+s+":y3=H:sense=destination,crop="+(v.w-2*k)+":"+v.h
                EngineMedia.render(this,file(),graph,"Pan")
            }}}
            result()
        }
        65->{
            note("Uses a dedicated rear-camera AVC encoder. Choose the sensor-frame area to protect. The recorder checks ROI support before arming.")
            slider("roiX","Priority X",50,15,85);slider("roiY","Priority Y",50,15,85)
            slider("roiQ","Quantiser reduction",6,1,12,"")
            val names=roiCodecs()
            note(if(names.isEmpty())"No AVC encoder advertises ROI support." else names.joinToString())
            if(names.isNotEmpty())action("Open priority recorder"){idle{
                a.startActivity(Intent(a,StudioRecordActivity::class.java).putExtra("p",p.ordinal).putExtra("n",23).putExtra("priority20",true))
            }}
        }
        66->{
            note("If the sensor reports gaps, temporarily slow optional histogram, peaking and preview checks. Recording format, frame rate and exposure stay unchanged.")
            action("Read recorder load"){tell("Estimated gaps "+(feed.gaps ?: "unknown")+" • "+(if(EngineTrace.relieve(a))"reduced scopes" else "normal scopes"))}
        }
        67->{sources();option("playRate","Playback fps",listOf("30","24","25","60"));action("Check safe slow motion"){job{EngineMedia.inspect(this,file(),num("playRate",30))}}}
    }
}
private fun Engine20.panPixels():Int{
    val v=file();val info=ClarityExport.info(a,v)
    val raw=read("pan").toDoubleOrNull()
    require(v.toString()==read("logUri") && raw!=null){"No reliable steady pan trace for this file. Enable before capture."}
    val px=(raw*info.w/(4*tan(Math.toRadians(num("fov",65)/2.0)))).roundToInt()*(if(read("sign")=="Reverse")-1 else 1)
    require(abs(px) in 1..info.w/10){"Correction too small or unstable"};return px
}
internal fun roiCodecs():List<String> = if(Build.VERSION.SDK_INT<35)emptyList() else runCatching{
    MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.filter{
        it.isEncoder && "video/avc" in it.supportedTypes && it.getCapabilitiesForType("video/avc").isFeatureSupported("roi")
    }.map{it.name}
}.getOrDefault(emptyList())
