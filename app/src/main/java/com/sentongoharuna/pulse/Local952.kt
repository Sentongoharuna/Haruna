package com.sentongoharuna.pulse

import android.app.AlertDialog
import android.graphics.Bitmap
import android.view.WindowManager
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions

// Each open panel remembers only the topic and speed, never the question text.
internal class Conversation952{
    private var rate:Int?=null
    private var previous=""
    private var stamp=0L
    private val fps=Regex("""\b(24|25|30|48|50|60|90|120)\s*(fps|frames|p\b)""")
    fun answer(input:String,now:Long):String?{
        if(now-stamp>300000){rate=null;previous=""}
        val q=input.lowercase().take(360)
        val speed=fps.find(q)?.groupValues?.get(1)?.toIntOrNull()
        val follow=q.startsWith("what about")||q.startsWith("and ")||q.startsWith("how about")||q.startsWith("what if")
        val motion="shutter" in q || "motion" in q || "angle" in q || previous=="motion" && speed!=null
        val advice=mutableListOf<String>()
        if(motion){
            val r=speed?:rate
            advice+=if(r!=null)"Motion at $r fps • start at 1/"+(2*r)+" s for a 180° shutter. Check exposure and flicker under the actual lights."
                else "Which capture rate are you using? Try asking about 25 fps."
        }
        if(("dark" in q || "dim" in q || "transparent" in q || "button" in q)&&
            ("button" in q||"panel" in q||"finder" in q||"glass" in q||"menu" in q||follow&&previous=="glass"))
            advice+="Camera glass → Camera adjusts viewfinder dimming and camera button fill independently. View → Panel background dimming changes open menus."
        if("dark" in q && (motion||"iso" in q||"exposure" in q))
            advice+="Add light before raising ISO. If you lengthen exposure, check moving edges for blur."
        if("hlg" in q&&("log" in q||"lut" in q||"sdr" in q))
            advice+="Use a single HLG to Rec.709 tone map for an SDR copy. Keep HLG separate from camera Log conversions."
        if("log" in q && ("lut" in q||"samsung" in q||"grade" in q) && "hlg" !in q)
            advice+="Verify Samsung Log in the original recording, then use the matching conversion once before applying a creative LUT."
        if(("ring" in q||"push" in q||follow&&previous=="call")&&("lock" in q||"see" in q||"screen" in q||"sound" in q))
            advice+="In Calls → ? → Check compare push, alert and screen steps. If sound works but the screen is missing, check full-screen alerts and lock-screen permissions."
        if("export" in q || follow&&previous=="export" && ("send" in q||"master" in q||"online" in q))
            advice+="In Tasks → Deliver choose "+when{
                "send" in q||"message" in q->"Message for a small compatible copy."
                "master" in q->"Master and keep the source frame rate."
                else->"Online for general playback. Compare colour and sound on the receiving screen."
            }
        if(advice.isEmpty())return null
        stamp=now
        if(speed!=null)rate=speed
        previous=when{
            motion->"motion"
            "export" in q->"export"
            "ring" in q||"push" in q->"call"
            "dim" in q||"glass" in q||"button" in q->"glass"
            follow->previous
            else->""
        }
        return advice.joinToString("\n\n")
    }
}
internal object Local952{
    private var busy=false
    fun hint(labels:List<String>):String{
        val words=labels.map{it.lowercase()}.toSet()
        return when{
            words.any{it in setOf("person","people","face","portrait","selfie","smile","hair","human")}->"Focus on the near eye. Leave room above the head and compare skin colour against a neutral reference."
            words.any{it in setOf("sports","sport","running","vehicle","car","bicycle","football")}->"Leave room ahead of movement. Try a faster shutter if moving detail is too soft."
            words.any{it in setOf("sky","sunset","sunrise","cloud","water","beach","mountain","landscape")}->"Level the horizon and check highlights in the sky or reflections with zebras and the waveform."
            words.any{it in setOf("room","furniture","building","house","interior design")}->"Keep vertical lines straight. Compare window brightness with interior detail and check for mixed lighting."
            words.any{it in setOf("food","dish","meal","flower","plant")}->"Try a closer frame, side lighting and a neutral reference. Check texture before adding saturation."
            else->"Check the subject at full size, review bright areas with the waveform and confirm white balance under the subject light."
        }
    }
    fun scene(a:DevelopUgandaCameraActivity){
        if(busy||Beacon95.blocked(a)||Guidance95.busy(a)||!Guidance95.prefs(a).getBoolean("scene952",false))return
        if((Guidance95.sample(a).heat?:0)>=2)return a.notice20("Let the phone cool first")
        val source=runCatching{a.studioPreview().bitmap}.getOrNull()?:return a.notice20("Wait for the camera preview")
        val scale=512f/maxOf(source.width,source.height)
        val frame=runCatching{Bitmap.createScaledBitmap(source,(source.width*scale).toInt().coerceAtLeast(1),(source.height*scale).toInt().coerceAtLeast(1),true)}
            .getOrElse{source.recycle();return a.notice20("Preview unavailable")}
        if(source!==frame)source.recycle()
        val detector=runCatching{ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS)}.getOrNull()
            ?:run{frame.recycle();return a.notice20("Scene model unavailable. Use Check subject detail.")}
        busy=true
        fun release(){busy=false;detector.close();frame.recycle()}
        try{
            detector.process(InputImage.fromBitmap(frame,0)).addOnCompleteListener{task->
                try{
                    if(!a.isFinishing&&!a.isDestroyed&&LensGlass16.active(a)&&!Beacon95.blocked(a)&&!Guidance95.busy(a)&&Guidance95.prefs(a).getBoolean("scene952",false)){
                        val labels=if(task.isSuccessful)task.result.filter{it.confidence>=.72f}.take(4).map{it.text} else emptyList()
                        val text=labels.joinToString(" · ").ifEmpty{"No confident scene match"}+"\n\n"+hint(labels)
                        val d=AlertDialog.Builder(a).setTitle("Scene suggestions • on device").setMessage(text).setPositiveButton("Close",null).create()
                        d.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        d.show()
                    }
                }finally{release()}
            }
        }catch(_:Exception){release();a.notice20("Unable to inspect this frame")}
    }
}
