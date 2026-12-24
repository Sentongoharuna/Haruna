package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.*
import android.graphics.*
import android.view.View
import android.widget.*
import androidx.core.graphics.ColorUtils
import java.io.File

internal fun proveMaintenance09(t:Instrumentation,app:Context){
    Cloud84.init(app)
    val sample=File.createTempFile("voice11",".m4a",app.cacheDir)
    val doc=File.createTempFile("paper11",".jpg",app.cacheDir)
    try{
        t.context.assets.open("tone56.m4a").use{input->sample.outputStream().use{input.copyTo(it)}}
        val waveform=Note11.peaks(sample)
        check(waveform.size>10&&waveform.any{it>50})
        check(Paper11.layout("")==null&&Paper11.layout("x".repeat(6100))==null)
        Paper11.page("DEVELOP UGANDA\n\nSAMSUNG CAMERA TEST 2026",doc)
        check(doc.length()>1000)
        val read=Paper11.read(doc)
        check(read.contains("UGANDA",true)){"OCR could not read the test page"}
        android.util.Log.i("DU11","AAC waveform and offline page round trip passed")
    }finally{sample.delete();doc.delete()}
    val previous=Glass93.config(app)
    val saved=InterfaceSkin.custom(app)
    fun ui(block:()->Unit){
        var problem:Throwable?=null
        t.runOnMainSync{try{block()}catch(e:Throwable){problem=e}}
        problem?.let{throw it}
    }
    fun capture(view:View,name:String){
        check(view.width>0&&view.height>0)
        val b=Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888)
        view.draw(Canvas(b))
        File(app.filesDir,name+"-09.png").outputStream().use{check(b.compress(Bitmap.CompressFormat.PNG,100,it))}
        b.recycle()
    }
    try{
        for(palette in listOf(4,0)){
            ui{Glass93.save(app,previous+mapOf("base" to 0,"palette" to palette,"type" to 2,"rank" to 23,"level" to 4))}
            val a=t.startActivitySync(Intent(app,GlassStudio93::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as GlassStudio93
            t.waitForIdleSync()
            ui{
                val root=a.findViewById<View>(android.R.id.content)
                val clip=File.createTempFile("review11",".m4a",app.cacheDir)
                try{
                    t.context.assets.open("tone56.m4a").use{src->clip.outputStream().use{src.copyTo(it)}}
                    val edit=VoiceCut09.editor(a,clip,listOf(20,90,50),{},true){error("Unexpected send")}
                    try{
                        val panel=checkNotNull(edit.window).decorView
                        val seek=panel.findViewWithTag<SeekBar>("note11.start")
                        check(panel.findViewWithTag<View>("note11.true.20").performClick())
                        check(seek.progress==20)
                        check(panel.findViewWithTag<View>("note11.undo").performClick())
                        check(seek.progress==0)
                    }finally{edit.dismiss()}
                }finally{clip.delete()}
                val header=TextView(a).apply{text="Audio settings"}
                WorkflowMenuStyle.heading(header)
                check(header.isClickable && header.compoundDrawablesRelative[0]!=null)
                val initial=header.textSize
                Finish09.type(header)
                check(initial==header.textSize)
                if(palette==4)check(ColorUtils.calculateLuminance(header.currentTextColor)<.2)
                val button=root.findViewWithTag<View>("glass93.apply")
                check(button.isFocusable && button.isClickable)
                check(button.createAccessibilityNodeInfo().className==Button::class.java.name)
                capture(root,"Studio$palette")
                val sw=Glass93.ink(a,dark=false)
                check(ColorUtils.calculateContrast(sw.text,sw.panel)>4.5)
                val frame=FrameLayout(a)
                for((size,style) in listOf(0 to 1,0 to 2,0 to 4,0 to 0,1 to 0,2 to 0)){
                    val widget=DeskWidget86.render(app,size,style).apply(a,frame)
                    check(widget.findViewById<View>(R.id.glass93_root)!=null)
                }
                check(Glass93.get(a,"rank")==23)
                GlassIsland93.open(a,"Test")
            }
            Thread.sleep(1150)
            ui{
                val d=requireNotNull(Island89.current.get())
                val root=d.findViewById<View>(android.R.id.content)
                val status=root.findViewWithTag<TextView>("glass93.status")
                check(status.isFocusable && status.contentDescription.isNotBlank())
                val search=root.findViewWithTag<EditText>("glass93.search")
                check(search.isEnabled)
                search.setText("Production")
                val result=root.findViewWithTag<TextView>("glass93.tool.Production")
                check(result.textSize>16f*a.resources.displayMetrics.density)
                if(palette==4)check(ColorUtils.calculateLuminance(status.currentTextColor)<.2)
            }
            Thread.sleep(450)
            ui{
                val d=requireNotNull(Island89.current.get())
                capture(requireNotNull(d.window).decorView,"Island$palette")
                d.dismiss()
                a.finish()
            }
            t.waitForIdleSync()
        }
        check(saved==InterfaceSkin.custom(app))
    }finally{ui{Glass93.save(app,previous)}}
}
