package com.sentongoharuna.pulse

import android.app.*
import android.content.*
import android.graphics.Bitmap
import android.os.SystemClock
import android.view.*
import android.widget.*
import java.io.File

internal fun proveGlass16(t:Instrumentation,app:Context){
    fun ui(fn:()->Unit){
        var fault:Throwable?=null
        t.runOnMainSync{try{fn()}catch(x:Throwable){fault=x}}
        fault?.let{throw it}
    }
    fun shot(name:String){
        Thread.sleep(1000)
        val image=checkNotNull(t.uiAutomation.takeScreenshot())
        try{
            File(app.filesDir,"$name-16.png").outputStream().use{check(image.compress(Bitmap.CompressFormat.PNG,100,it))}
        }finally{image.recycle()}
    }
    fun waitFor(label:String,fn:()->Boolean){
        val until=SystemClock.elapsedRealtime()+35000
        while(SystemClock.elapsedRealtime()<until){
            var ok=false
            ui{ok=fn()}
            if(ok)return
            Thread.sleep(250)
        }
        error("Timeout waiting for $label")
    }
    fun View.click(id:String){check(checkNotNull(findViewWithTag<View>(id)){id}.performClick()){id}}
    // Render just the view background, away from glyphs and edges, over an
    // empty bitmap. Even a light black or white wash would leave a nonzero alpha.
    fun verifyClear(v:View){
        val d=checkNotNull(v.background)
        check(v.width>0 && v.height>0)
        val b=Bitmap.createBitmap(v.width,v.height,Bitmap.Config.ARGB_8888)
        try{
            d.draw(android.graphics.Canvas(b))
            val y=v.height/2
            check(android.graphics.Color.alpha(b.getPixel(v.width/8,y))==0){"Tint on ${v.tag}"}
        }finally{b.recycle()}
    }
    fun editor()=checkNotNull(LensGlass16.editor?.window?.decorView)
    fun stage(v:View,label:String):Boolean{
        if(v.tag=="studio_section_tab" && v is TextView && v.text.toString().equals(label,true))return v.performClick()
        if(v is ViewGroup)for(i in 0 until v.childCount)if(stage(v.getChildAt(i),label))return true
        return false
    }
    val a=t.startActivitySync(Intent(app,DevelopUgandaGeneralHubActivity::class.java)
        .setAction(DevelopUgandaGeneralHubActivity.ACTION_WORKFLOW).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as DevelopUgandaGeneralHubActivity
    val root=a.window.decorView
    try{
        waitFor("Workflow camera"){LensGlass16.pane(a)?.streaming==true}
        ui{
            val inherited=LensGlass16.mix(a)
            check(inherited.live && inherited.fill()==0 && inherited.clear==100)
            check(inherited.blur==0 && inherited.shade==0 && inherited.cinema)
        }
        shot("Workflow")
        ui{
            verifyClear(root.findViewWithTag<View>("wf59_live16"))
            verifyClear(root.findViewWithTag<View>("stage88"))
        }
        ui{root.click("wf59_live16")}
        Thread.sleep(450)
        ui{
            check(LensGlass16.pane(a)?.controlsVisible==false)
            check(editor().findViewWithTag<SeekBar>("lens16.clear").progress==99)
            check(editor().findViewWithTag<View>("lens16.overlay").isSelected)
        }
        shot("Glass")
        ui{
            verifyClear(editor().findViewWithTag<View>("lens16.card"))
            check(editor().findViewWithTag<SeekBar>("lens16.shade").progress==0)
        }
        ui{
            editor().findViewWithTag<SeekBar>("lens16.clear").progress=88
            editor().findViewWithTag<SeekBar>("lens16.shade").progress=40
            editor().click("lens16.split")
            check(LensGlass16.mix(a).clear==89 && !LensGlass16.mix(a).cinema)
        }
        ui{editor().findViewWithTag<SeekBar>("lens16.blur").progress=48}
        shot("Blur")
        ui{
            editor().click("lens16.off")
            check(!LensGlass16.mix(a).live && LensGlass16.pane(a)?.streaming==false)
            editor().click("lens16.done")
        }
        shot("Original")
        ui{root.click("wf59_live16");editor().click("lens16.on");editor().click("lens16.done")}
        waitFor("restart"){LensGlass16.pane(a)?.streaming==true}
        ui{
            val saved=LensGlass16.mix(a)
            check(saved.blur==48 && saved.clear==89 && saved.shade==40 && !saved.cinema)
            root.click("wf59_live16")
            editor().click("lens16.reset")
            check(LensGlass16.mix(a)==GlassMix16())
            check(editor().findViewWithTag<View>("lens16.overlay").isSelected)
            editor().click("lens16.done")
        }
        for(name in listOf("Prepare","Shoot","Direct","Review","Deliver","Advanced")){
            ui{check(stage(root,name)){"Missing $name"}}
            shot(name)
            ui{
                val pane=checkNotNull(LensGlass16.pane(a))
                check(pane.streaming && pane.controlsVisible){"Missing controls after immediate dismissal on $name"}
            }
        }
        val targets=listOf(
            "Settings" to DevelopUgandaV275WorkflowSettingsActivity::class.java,
            "Lighting" to DevelopUgandaV277LightingExposureActivity::class.java,
            "Safety" to DevelopUgandaV276RecoveryCenterActivity::class.java,
            "RunSheet" to ProductionRunSheetActivity::class.java
        )
        for((name,type) in targets){
            val b=t.startActivitySync(Intent(app,type).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            try{
                waitFor(name){LensGlass16.pane(b)?.streaming==true && LensGlass16.pane(a)?.streaming==false}
                shot(name)
            }finally{ui{b.finish()}}
            waitFor("return from $name"){LensGlass16.pane(a)?.streaming==true}
        }
        val c=t.startActivitySync(Intent(app,Cinema94::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as Cinema94
        try{
            waitFor("single Cinematic finder"){c.rig.ready && LensGlass16.pane(a)?.streaming==false}
            ui{check(c.window.decorView.findViewWithTag<View>("cine94.overlay")?.isShown==true)}
            shot("Overlay")
            ui{verifyClear(c.window.decorView.findViewWithTag<View>("cine94.overlay"))}
            ui{c.window.decorView.click("cine94.glass16");editor().click("lens16.reset");editor().click("lens16.done")}
        }finally{ui{c.finish()}}
    }catch(e:Throwable){shot("Error");throw e}finally{ui{a.finish()}}
}
