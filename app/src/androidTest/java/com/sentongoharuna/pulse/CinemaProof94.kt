package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.*
import android.graphics.*
import android.os.SystemClock
import android.view.View
import android.widget.TextView
import android.util.Log
import java.io.File

internal fun proveCinema94(t:Instrumentation,app:Context){
    fun ui(fn:()->Unit){
        var fault:Throwable?=null
        t.runOnMainSync{try{fn()}catch(x:Throwable){fault=x}}
        fault?.let{throw it}
    }
    val a=t.startActivitySync(Intent(app,Cinema94::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as Cinema94
    val r=a.rig
    fun waitFor(seconds:Int,name:String,fn:()->Boolean){
        val until=SystemClock.elapsedRealtime()+seconds*1000
        while(SystemClock.elapsedRealtime()<until){
            var ok=false
            ui{ok=fn()}
            if(ok)return
            Thread.sleep(200)
        }
        error("Timed out: $name  issue=${r.issue}  modes=${r.modes.size}  current=${r.mode?.key}   ISO=${r.live.iso} ready=${r.ready}")
    }
    fun shot(name:String){
        Thread.sleep(850)
        // TextureView does not draw its camera surface into a software Canvas.
        val b=checkNotNull(t.uiAutomation.takeScreenshot())
        try{
            File(app.filesDir,"$name-94.png").outputStream().use{check(b.compress(Bitmap.CompressFormat.PNG,100,it))}
        }finally{b.recycle()}
    }
    fun tab(name:String){
        ui{check(a.window.decorView.findViewWithTag<View>("cine94.$name").performClick())}
    }
    try{
        Thread.sleep(1800)
        shot("Initial")
        waitFor(32,"ready"){r.ready}
        Log.i("Cinema94","Capabilities "+r.survey)
        shot("Camera")
        tab("Exposure");shot("Exposure")
        tab("Focus");shot("Focus")
        tab("Meter")
        waitFor(12,"scope sample"){a.scopeReady}
        shot("Meter")
        tab("scope1");Thread.sleep(900);shot("Parade")
        tab("scope2");Thread.sleep(900);shot("Vector")
        tab("Grade")
        tab("Lut3")
        waitFor(10,"DU look"){r.lookId==3}
        Log.i("Cinema94","Live shader="+a.shaderActive)
        shot("Grade")
        tab("bypass");shot("Bypass");tab("bypass")
        check(r.lookId==3)
        tab("Camera")
        tab("record")
        waitFor(6,"confirm"){a.recordPrompt?.isShowing==true}
        shot("Confirm")
        ui{checkNotNull(a.recordPrompt).getButton(android.app.AlertDialog.BUTTON_POSITIVE).performClick()}
        waitFor(18,"started"){r.started>0L}
        Thread.sleep(1900)
        shot("Recording")
        tab("record")
        waitFor(28,"finalized"){!r.rolling&&r.lastFile!=null}
        val file=checkNotNull(r.lastFile)
        waitFor(18,"inspection"){CineMedia94.data(file).optString("state")=="inspected"}
        val j=CineMedia94.data(file)
        Log.i("Cinema94","Verified take "+j.toString())
        check(file.length()>1000 && j.optDouble("durationSec")>1 && !j.optBoolean("audio"))
        check(j.optInt("finalizeError")==0)
        check(j.optString("measured").contains("fps"))
        check(j.optDouble("fileFps")>0 && !j.optBoolean("fileAudio") && j.optInt("timestamps")>1)
        Thread.sleep(3400)
        tab("Takes");shot("Takes")
        check(r.suspended&&!r.ready)
        check(j.optString("monitorLut")=="Blockbuster"&&j.optString("masterTransform")=="none")
        val report=j.put("previewShader",a.shaderActive)
        ui{a.sourceScopes(CineMedia94.uri(app,file))}
        Thread.sleep(3800)
        shot("Source")
        val readable=a.sourceDialog!=null
        report.put("sourceScope",readable)
        Log.i("Cinema94","File scope opened="+readable)
        if(readable){
            ui{a.sourceDialog?.dismiss()}
            tab("resume")
            waitFor(20,"restart"){r.ready}
            tab("cool");shot("Cooling")
            check(r.suspended&&!r.ready)
        }else shot("Cooling")
        File(app.filesDir,"take94.json").writeText(j.toString(2))
    }finally{ui{a.finish()}}
}
