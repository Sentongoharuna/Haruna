package com.sentongoharuna.pulse

import android.app.AlertDialog
import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.PowerManager
import android.os.SystemClock
import android.view.View
import android.widget.TextView
import java.io.File

/** Run only on the disposable Android 15 CI emulator under simulated severe pressure. */
internal fun heatProof9713(t:Instrumentation,app:Context){
    val power=app.getSystemService(PowerManager::class.java)
    check(power.currentThermalStatus==PowerManager.THERMAL_STATUS_SEVERE)
    val a=t.startActivitySync(Intent(app,Cinema94::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as Cinema94
    val rig=a.rig
    fun ui(block:()->Unit){
        var error:Throwable?=null
        t.runOnMainSync{try{block()}catch(e:Throwable){error=e}}
        error?.let{throw it}
    }
    fun waitFor(seconds:Int,stage:String,ok:()->Boolean){
        val end=SystemClock.elapsedRealtime()+seconds*1000L
        while(SystemClock.elapsedRealtime()<end){
            var done=false
            ui{done=ok()}
            if(done)return
            Thread.sleep(200)
        }
        error("Timeout at $stage, suspended=${rig.suspended}, rolling=${rig.rolling}, ${rig.issue}")
    }
    fun control(id:String)=checkNotNull(a.window.decorView.findViewWithTag<View>("cine94.$id"))
    fun tap(id:String)=ui{val v=control(id);check(v.isEnabled&&v.performClick()){id}}
    fun shot(name:String){
        Thread.sleep(850)
        val bmp=checkNotNull(t.uiAutomation.takeScreenshot())
        try{File(app.filesDir,"$name-94.png").outputStream().use{check(bmp.compress(Bitmap.CompressFormat.PNG,100,it))}}
        finally{bmp.recycle()}
    }
    try{
        waitFor(45,"severe launch"){rig.ready&&control("record").isEnabled}
        tap("Film")
        waitFor(12,"film warning"){(control("notice") as TextView).text.contains("High heat")}
        shot("HotFilm")
        tap("Camera")
        tap("cool")
        waitFor(8,"manual pause"){rig.suspended}
        tap("resume")
        waitFor(45,"manual resume"){rig.ready&&control("record").isEnabled}
        shot("HotReady")
        tap("record")
        waitFor(10,"prompt"){a.recordPrompt?.isShowing==true}
        ui{checkNotNull(a.recordPrompt).getButton(AlertDialog.BUTTON_POSITIVE).performClick()}
        waitFor(25,"recording"){rig.started>0L}
        Thread.sleep(19000)
        ui{check(rig.rolling&&!rig.stopping&&!rig.suspended&&control("record").isEnabled)}
        check(power.currentThermalStatus==PowerManager.THERMAL_STATUS_SEVERE)
        shot("HotRecording")
        tap("record")
        waitFor(45,"manual stop"){!rig.rolling&&rig.lastFile!=null}
        val file=checkNotNull(rig.lastFile)
        waitFor(40,"file inspection"){CineMedia94.data(file).optString("state")=="inspected"}
        val j=CineMedia94.data(file)
        check(j.getInt("heatAtStart")==3&&j.getInt("heatAtEnd")==3)
        check(j.getInt("finalizeError")==0&&j.getDouble("durationSec")>15&&j.getInt("timestamps")>1)
        check(j.optString("stopReason").isBlank())
        File(app.filesDir,"heat-proof.json").writeText(org.json.JSONObject().apply{
            for(key in listOf("durationSec","heatAtStart","heatAtEnd","fileWidth","fileHeight","timestamps","finalizeError","stopReason"))put(key,j.get(key))
        }.toString())
    }finally{ui{a.finish()}}
}
