package com.sentongoharuna.pulse

import android.app.*
import android.graphics.*
import android.os.*
import android.net.Uri
import android.view.*
import android.widget.*
import org.json.JSONObject
import java.util.Locale
import kotlin.math.*

internal fun fmt20(value:Double)=String.format(Locale.US,"%.2f",value)
internal fun Engine20.snapshot():String{
    val f=a.exposureEngine()?.fresh
    val c=camera()?.cameraInfo
    return JSONObject().put("lens",c?.let{DevelopUgandaLensIntelligence.cameraIdOf(it)} ?: "?")
        .put("optic",f?.lens ?: "?").put("mode",mode().title).put("zoom",c?.zoomState?.value?.zoomRatio?.toDouble() ?: 1.0)
        .put("ev",f?.ev).put("ISO",f?.iso).put("exposure µs",f?.shutter?.div(1000))
        .put("focus D",f?.diopters?.toDouble()).put("OIS",f?.ois).put("EIS",f?.eis).put("target",feed.dimensions)
        .put("time",System.currentTimeMillis()).toString()
}
internal fun Engine20.snapshotText(s:String):String=runCatching{
    val data=JSONObject(s)
    java.text.DateFormat.getDateTimeInstance().format(java.util.Date(data.getLong("time")))+"\n"+
    data.keys().asSequence().filter{it!="time"}.joinToString("   "){it+" "+data.get(it)}
}.getOrDefault("Save a tested setup first.")
private fun Engine20.applySetup(raw:String){
    val c=camera() ?:return tell("Wait for a camera")
    val data=runCatching{JSONObject(raw)}.getOrNull() ?:return tell("No saved setup")
    if(data.optString("lens")!=DevelopUgandaLensIntelligence.cameraIdOf(c.cameraInfo))return tell("Switch to camera "+data.optString("lens")+" before recalling.")
    val state=c.cameraInfo.zoomState.value ?:return tell("Zoom unavailable")
    val zoom=data.optDouble("zoom",1.0).toFloat().coerceIn(state.minZoomRatio,state.maxZoomRatio)
    val f=c.cameraControl.setZoomRatio(zoom)
    val ev=if(data.has("ev"))a.exposureEngine()?.setEv(data.getInt("ev"))==true else false
    f.addListener({tell(if(runCatching{f.get()}.isSuccess)"Zoom "+zoom+"× • "+(if(ev)"EV requested" else "EV unchanged")+" • confirm lens, ISO, shutter and format manually." else "Zoom rejected")},androidx.core.content.ContextCompat.getMainExecutor(a))
}
internal fun Engine20.press():Boolean{
    if(main!=null){main?.pressStudioRecord();return true}
    return host.findViewWithTag<View>(if(a is MotionActivity)"m4_record" else "du_live_shutter")?.performClick()==true
}
private fun Engine20.rehearse(){
    if(mode().still || mode().motion)return tell("Select Video or Pro Video for this recording test.")
    if(feed.recording)return
    val was=latest(false);val start=SystemClock.elapsedRealtime()
    val setup=snapshot()
    if(!press())return tell("Wait for the shutter")
    close()
    var began=0L;var requested=false
    val seq=feed.serial20
    val check=object:Runnable{
        override fun run(){
            val t=SystemClock.elapsedRealtime()
            if(!host.isAttachedToWindow || a.isFinishing || a.isDestroyed || feed.serial20>seq+1)return
            if(feed.recording){
                if(began==0L)began=t
                if(t-began>=20000 && !requested){requested=true;press()}
                if(t-began>27000)return
            }else if(began>0){
                val u=feed.event?.saved ?: latest(false)
                if(u!=null && u!=was){
                    show(51);job{
                        val info=ClarityExport.info(a,u)
                        val r=VideoReport.inspect(a,u,info.fps.roundToInt().coerceAtLeast(1))
                        if(r.decoded>0 && info.duration>=19000){
                            put("tested",setup);put("testedUri",u.toString());put("testedDetail",info.summary+" • "+r.short)
                        }
                        "Recorded "+fmt20(info.duration/1000.0)+" s • "+r.body
                    };return
                }
                if(t-began>33000){Toast.makeText(a,"Open Engine 51 to inspect the last file",Toast.LENGTH_LONG).show();return}
            }else if(t-start>5500){Toast.makeText(a,"Recording did not start",Toast.LENGTH_LONG).show();return}
            host.postDelayed(this,175)
        }
    }
    host.postDelayed(check,110)
}
internal fun Engine20.prepare20(){
    val scene=StudioLive19.scene(p)
    val sensor=a.exposureEngine()?.fresh
    fun test(k:String)=read(k).ifBlank{"No sample yet"}
    when(n){
        41,43,44->{
            val saved=read(if(n==44)"lastSetup" else "tested")
            note("Current\n"+snapshotText(snapshot()))
            note((if(n==44)"Last take" else "Tested setup")+"\n"+snapshotText(saved)+"\n"+if(n!=44)read("testedDetail") else "")
            if(n==41)action("Run a 20 second recording test"){show(51)}
            if(n==44){
                val u=latest(false)
                if(u!=null){
                    val events=StudioLive19.events(a,p,u)
                    note(events.takeLast(6).joinToString("\n"){StudioLive19.time(it.first)+"  "+it.second})
                    action("Overlay the previous shot"){job{
                        val b=EngineMedia.frame(a,u,0,720)
                        a.runOnUiThread{close();ghost20(b)}
                        "Tap the reference to dismiss it"
                    }}
                }
            }
            if(saved.isNotBlank()){
                action("Apply saved zoom and exposure compensation"){idle{put("undo",snapshot());applySetup(saved)}}
                action("Undo last recall"){idle{applySetup(read("undo"))}}
            }
            action("Recording details"){idle{VideoReport.show(a,p)}}
        }
        42->{
            sources()
            option("ratio","Output shape",listOf("9:16","16:9","1:1","4:5"))
            option("target","Short side",listOf("1080","720","1440","2160"))
            slider("trim","Crop lost per side",5,0,40)
            action("Check usable pixels"){job{
                val v=ClarityExport.info(a,file());val scale=1-num("trim",5)*.02
                val (x,y)=read("ratio","9:16").split(":").map{it.toDouble()}
                val m=min(v.w*scale/x,v.h*scale/y);val w=(m*x).toInt();val h=(m*y).toInt()
                val f=num("target",1080).toDouble()/min(w,h).coerceAtLeast(1)
                v.summary+"\n"+w+" × "+h+" usable • "+if(f>1)"Enlargement "+fmt20(f)+"× required" else "Enough pixels"
            }}
        }
        45->{
            note("Use the same backlit subject, exposure and focus before and after wiping the lens.")
            fun sample(key:String){live{b->
                val d=EngineImage.contrast(b);b.recycle();put(key,d.toString())
                val first=read("hazeA").toDoubleOrNull()
                tell("Contrast "+fmt20(d)+if(key=="hazeB" && first!=null && first>1)" • change "+fmt20(100*(d/first-1))+"% • "+if(d>first*1.12)"possible flare or haze in A" else "no clear improvement" else "")
            }}
            action("A   /   Before cleaning"){sample("hazeA")}
            action("B   /   After cleaning"){sample("hazeB")}
        }
        46->{
            sources(true);note("Use a flat chart with slanted lines. Compare identical crops. Scores show relative edge strength.")
            action("Measure five zones"){job{
                val b=StudioMedia19.photo(a,file(true),3000)
                try{EngineImage.zones(b).also{put("chart"+(sensor?.lens ?: "logical"),it)}}finally{b.recycle()}
            }}
            note(test("chart"+(sensor?.lens ?: "logical")))
        }
        47->{
            option("light","Lighting",listOf("Daylight","Shade","Night"))
            val k="optics"+read("light","Daylight")
            note(test(k))
            action("Sample this zoom and lens"){live{b->
                val f=a.exposureEngine()?.fresh
                val line=(camera()?.cameraInfo?.zoomState?.value?.zoomRatio ?: "–").toString()+"×   lens "+(f?.lens ?: "unconfirmed")+"   centre "+EngineImage.centre(b)
                b.recycle();put(k,(read(k)+"\n"+line).lines().takeLast(9).joinToString("\n"));show(n)
            }}
            action("Clear this light test"){put(k,"");show(n)}
        }
        48->{
            sources(true,2);option("chartLight","Lighting",listOf("Daylight","LED","Studio"))
            val k="chartGains"+read("chartLight","Daylight")+(sensor?.lens ?: main?.stillId() ?:p.name)
            note("Fill both frames with the same 6 × 4 chart. A is the reference, B is the lens to correct.")
            action("Measure and save 24-patch correction"){job{EngineImage.calibrate(this,k)}}
            note(test(k))
            action("Apply saved correction to photo A"){job{EngineImage.correct(this,k)}}
            result(true)
        }
        49->{
            note("Place the moving subject in the centre. Measurement uses two live samples and the actual shutter time when available.")
            slider("shutter","Fallback shutter 1/",100,25,1000," s")
            action("Measure movement now"){live{b->
                val at=SystemClock.elapsedRealtime()
                host.postDelayed({live{c->
                    val elapsed=(SystemClock.elapsedRealtime()-at).coerceAtLeast(1)
                    job{
                        val d=EngineImage.motion(b,c);b.recycle();c.recycle()
                        val speed=d*1000/elapsed
                        val seconds=sensor?.shutter?.div(1e9) ?: (1.0/num("shutter",100))
                        val blur=seconds*speed
                        if(speed<1)"No reliable motion" else fmt20(blur)+" preview pixels of smear • "+(if(blur>1)"try 1/"+ceil(speed).toInt()+" s • "+fmt20(log2(blur))+" stops less light" else "under one pixel")
                    }
                }},130)
            }}
        }
        50->{
            note("Record A and B at different shutter times. At 25 fps under 50 Hz lighting try 1/50 and 1/100 s. No changes are automatic.")
            sources(false,2)
            action("Compare bands and pulsing"){job{
                val x=EngineMedia.flicker(a,file());val y=EngineMedia.flicker(a,file(false,1))
                "Flicker estimates • A "+fmt20(x)+"   B "+fmt20(y)+"\n"+when{min(x,y)>45->"Both show variation. Test a different shutter.";abs(x-y)<2->"Inconclusive";x<y->"A looks steadier";else->"B looks steadier"}
            }}
            note(if(scene?.band==true)"Repeated bands in preview" else "No current band warning")
            action("Open shutter and sensor controls"){idle{close();host.findViewWithTag<View>("m4_controls")?.performClick()}}
        }
        51->{
            note("Uses this camera, microphone and storage settings. Keep the camera open. The shutter can end the trial early.")
            action("Record 20 seconds and inspect","trial"){idle{rehearse()}}
            sources()
            action("Inspect file and playback timing"){job{val u=file();VideoReport.inspect(a,u,ClarityExport.info(a,u).fps.roundToInt().coerceAtLeast(1)).body}}
        }
        52->{
            note("Set the near and far subject distances. Estimates assume a thin lens. Check both subjects with the dual magnifier.")
            slider("near","Near",1,1,30," m");slider("far","Far",20,2,150," m")
            action("Calculate focus range"){
                val id=main?.stillId() ?:camera()?.cameraInfo?.let{DevelopUgandaLensIntelligence.cameraIdOf(it)}
                val r=runCatching{
                    val c=a.getSystemService(android.hardware.camera2.CameraManager::class.java)!!.getCameraCharacteristics(sensor?.lens ?:requireNotNull(id))
                    val f=c.get(android.hardware.camera2.CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)!!.first().toDouble()
                    val ap=c.get(android.hardware.camera2.CameraCharacteristics.LENS_INFO_AVAILABLE_APERTURES)!!.first()
                    val coc=c.get(android.hardware.camera2.CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE)!!.width/1800.0
                    val h=f*f/(ap*coc)+f;val l=num("near",1)*1000.0;val v=num("far",20)*1000.0
                    require(l<v);val s=2*l*v/(l+v)
                    val low=h*s/(h+s-f);val hi=if(h>s-f)h*s/(h-s+f) else Double.POSITIVE_INFINITY
                    "Aim at "+fmt20(s/1000)+" m • estimated "+fmt20(low/1000)+"–"+(if(hi.isFinite())fmt20(hi/1000) else "∞")+" m\n"+if(low<=l && hi>=v)"One focus point may cover both" else "Try a focus stack"
                }
                tell(r.getOrNull() ?: "Check distance order or use manual focus marks. Lens calibration unavailable.")
            }
            action("Check both regions"){show(69)}
        }
    }
}
