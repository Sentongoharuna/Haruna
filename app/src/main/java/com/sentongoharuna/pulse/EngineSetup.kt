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
    var seq=if(feed.recording)feed.serial20 else -1
    val check=object:Runnable{
        override fun run(){
            val t=SystemClock.elapsedRealtime()
            if(!host.isAttachedToWindow || a.isFinishing || a.isDestroyed || (seq>=0 && feed.serial20!=seq))return
            if(feed.recording){
                if(began==0L){began=t;seq=feed.serial20}
                if(t-began>=20000 && !requested){requested=true;press()}
                if(t-began>27000)return
            }else if(began>0){
                val u=feed.event?.saved ?: latest(false)
                if(u!=null && u!=was){
                    show(51);job{
                        val info=ClarityExport.info(a,u)
                        val r=VideoReport.inspect(a,u,info.fps.roundToInt().coerceAtLeast(1))
                        if(r.decoded>0 && info.duration>=19000){
                            val lens=JSONObject(setup).optString("optic","?")
                            val optic=if(lens!="?")lens else JSONObject(setup).optString("lens","?")
                            val targets=(read("testedLenses").split("|").filter{it!=""}+optic).distinct().joinToString("|")
                            put("testedLenses",targets)
                            put("tested."+optic,setup);put("testedDetail."+optic,info.summary+" • "+r.short)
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
            val lenses=read("testedLenses").split("|").filter{it.isNotBlank()}
            if(n!=44 && lenses.isNotEmpty())option("testedLens","Saved optic",listOf("Latest")+lenses)
            val optic=read("testedLens","Latest")
            val suffix=if(optic=="Latest")"" else "."+optic
            val saved=read(if(n==44)"lastSetup" else "tested"+suffix)
            note("Current\n"+snapshotText(snapshot()))
            note((if(n==44)"Last take" else "Tested setup")+"\n"+snapshotText(saved)+"\n"+if(n!=44)read("testedDetail"+suffix) else "")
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
                action("Apply measured ISO and shutter manually"){idle{put("undoMeasured",snapshot());applyMeasured(saved)}}
                action("Restore prior ISO and shutter"){idle{applyMeasured(read("undoMeasured"))}}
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
                val d=EngineImage.contrast(b)
                val thumb=Bitmap.createScaledBitmap(b,6,6,true)
                val grid=List(36){EngineImage.luma(thumb.getPixel(it%6,it/6))}
                val mean=grid.average();val norm=grid.map{((it-mean)*30/max(1.0,d)).toInt()}
                if(thumb!==b)thumb.recycle()
                val sharp=EngineImage.centre(b)
                b.recycle()
                put(key,d.toString())
                if(key=="hazeA"){put("hazeGrid",norm.joinToString(","));put("hazeFocus",sharp.toString())}
                val prior=read("hazeGrid").split(",").mapNotNull{it.toIntOrNull()}
                if(key=="hazeB" && (prior.size!=36 || prior.indices.map{abs(prior[it]-norm[it])}.average()>18 || abs(num("hazeFocus",0)-sharp)>36)){
                    tell("Inconclusive • match the original framing and focus, then retry.")
                    return@live
                }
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
            val measurements=read(k).lines().filter{it.contains("centre ")}
            val best=measurements.maxByOrNull{it.substringAfterLast("centre ").toIntOrNull() ?:0}
            if(best!=null)note("Highest centre score for this target • "+best)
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
            note("Position the measurement box on a subject. The estimate uses two live samples and the shutter time when available.")
            slider("motionX","Subject X",50,15,85)
            slider("motionY","Subject Y",50,15,85)
            slider("shutter","Fallback shutter 1/",100,25,1000," s")
            action("Measure movement now"){live{b->
                val at=SystemClock.elapsedRealtime()
                host.postDelayed({live{c->
                    val elapsed=(SystemClock.elapsedRealtime()-at).coerceAtLeast(1)
                    job{
                        val d=EngineImage.motion(b,c,num("motionX",50)/100f,num("motionY",50)/100f);b.recycle();c.recycle()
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
            option("mains","Supply",listOf("50 Hz","60 Hz"))
            action("Record two 3-second tests"){
                idle{
                    val hz=if(read("mains")=="60 Hz")60 else 50
                    AlertDialog.Builder(a).setTitle("Record A and B?").setMessage("Use 1/"+hz+" and 1/"+(2*hz)+" s with the selected ISO and recording audio settings. Keep the camera open until the readings appear.").setNegativeButton("Cancel",null).setPositiveButton("Record both"){_,_->ledTest(hz,2*hz)}.show()
                }
            }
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

// Keep these tests opt-in. All timing changes pass through the existing manual controller.
private fun Engine20.applyMeasured(raw:String){
    val s=runCatching{JSONObject(raw)}.getOrNull() ?:return tell("Measure this setup first")
    val engine=a.exposureEngine() ?:return tell("Manual exposure unavailable")
    val cap=engine.limits ?:return tell("No active sensor")
    val iso=s.optInt("ISO",0);val time=s.optLong("exposure µs",0L)*1000
    if(iso<1 || time<1 || engine.filming || !engine.steadyAvailable)return tell("This take lacks sensor data or the camera is busy")
    val value=SensorSetting.fit(cap,iso,time,engine.framePeriod) ?:return tell("Unsupported manual setting")
    if(value.iso!=iso || value.shutter!=time)return tell("Outside this lens or frame rate. Original values retained.")
    engine.manual(value)
    tell("Requested ISO "+iso+" • "+time/1000+" µs. Check the camera readout.")
}
private fun Engine20.ledTest(first:Int,second:Int){
    val engine=a.exposureEngine() ?:return tell("No sensor controls")
    val caps=engine.limits ?:return tell("No active sensor")
    val current=engine.fresh
    val iso=current?.iso;val time=current?.shutter
    if(mode().still || mode().motion || iso==null || time==null || !engine.steadyAvailable || !engine.manual)
        return tell("Set manual ISO and shutter in Pro Video before a timed test, or compare two existing clips.")
    val original=SensorSetting.fit(caps,iso,time,engine.framePeriod) ?:return tell("Manual exposure unavailable")
    val times=listOf(first,second).map{1000000000L/it}
    if(times.any{it>engine.framePeriod || caps.shutter?.contains(it)!=true})return tell("Shutter times unavailable at this frame rate.")
    val handler=Handler(Looper.getMainLooper())
    val created=mutableListOf<Uri>()
    val until=SystemClock.elapsedRealtime()+25000
    var step=0;var began=0L;var stopped=false;var previous:Uri?=null;var token=-1
    fun finish(msg:String){
        if(!host.isAttachedToWindow)return
        if(engine.steadyAvailable)engine.manual(original)
        show(50)
        if(created.size==2){
            created.forEachIndexed{i,u->put(slotKey(false,i),u.toString())}
            show(50)
            job{
                val x=EngineMedia.flicker(a,created[0]);val y=EngineMedia.flicker(a,created[1])
                "A "+fmt20(x)+" • B "+fmt20(y)+" • "+when{
                    min(x,y)>45->"Both vary"
                    abs(x-y)<2->"Inconclusive"
                    x<y->"A looks steadier"
                    else->"B looks steadier"
                }+" • manual settings restored"
            }
        }else tell(msg)
    }
    val sequence=object:Runnable{
        override fun run(){
            if(!host.isAttachedToWindow || a.isFinishing || a.isDestroyed)return
            val now=SystemClock.elapsedRealtime()
            if(now>until || !on(50) || (token>=0 && token!=feed.serial20)){
                if(!feed.recording)finish("Trial ended. Check the two saved clips.")
                return
            }
            when(step){
                0->if(engine.steadyAvailable && !feed.recording){
                    if(created.size==2){finish("Ready");return}
                    engine.manual(original.copy(shutter=times[created.size]))
                    began=now;step=1
                }
                1->if(now-began>900){
                    if(feed.recording || !engine.steadyAvailable)return finish("Camera busy")
                    val actual=engine.fresh?.shutter
                    if(actual==null || abs(actual-times[created.size])>500000L)return finish("Camera did not confirm this shutter")
                    previous=latest(false);token=-1
                    if(!press())return finish("Recorder unavailable")
                    step=2
                }
                2->if(feed.recording){token=feed.serial20;began=now;step=3;stopped=false}
                3->if(!feed.recording){
                    if(!stopped)return finish("Stopped by operator")
                    step=4
                }else if(now-began>=3000 && !stopped){stopped=true;press()}
                4->if(engine.steadyAvailable){
                    val u=feed.event?.saved ?:latest(false)
                    if(u!=null && u!=previous){created+=u;step=0;token=-1}
                }
            }
            handler.postDelayed(this,150)
        }
    }
    close();handler.post(sequence)
}
