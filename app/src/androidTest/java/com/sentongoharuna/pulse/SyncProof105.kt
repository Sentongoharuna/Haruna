package com.sentongoharuna.pulse

import android.content.Context
import android.net.Uri
import android.view.View
import android.view.inspector.WindowInspector
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.ReturnCode
import java.io.File
import kotlin.math.abs
import kotlin.math.sin

/** Make two synthetic audible cues against an actual emulator picture track. */
internal fun syncProof105(app:Context,a:Cinema94,video:File,ui:(()->Unit)->Unit,
                         wait:(Int,String,()->Boolean)->Unit,shot:(String)->Unit){
    val source=Sync105.inspect(app,Uri.fromFile(video))
    val pcm=File(app.cacheDir,"cues105.pcm")
    val fixture=File(app.cacheDir,"cues105.mp4")
    val out=File(app.cacheDir,"aligned105.mp4")
    val decoded=File(app.cacheDir,"readback105.pcm")
    fun ff(vararg args:String){
        val session=FFmpegKit.executeWithArguments(arrayOf("-nostdin","-v","error","-y",*args))
        check(ReturnCode.isSuccess(session.returnCode)){session.output.takeLast(500)}
    }
    try{
        pcm.outputStream().buffered().use{stream->
            for(i in 0 until ((source.length-41000)*48/1000).toInt()){
                val n=if(i%48000 in 16800..20639&&i<96000)(19000*sin(i*Math.PI/24)).toInt() else 0
                stream.write(n);stream.write(n shr 8)
            }
        }
        ff("-i",video.path,"-itsoffset","0.325","-f","s16le","-ar","48000","-ac","1","-i",pcm.path,
           "-map","0:v:0","-map","1:a:0","-c:v","copy","-c:a","aac",fixture.path)
        val uri=Uri.fromFile(fixture)
        val c=Sync105.inspect(app,uri)
        check(c.start in 200000L..440000L){"Fixture clock $c"}
        for(edit in listOf(Sync105.Edit(),Sync105.Edit(-125,1000))){
            val result=Sync105.render(app,uri,c,edit,out)
            ff("-i",out.path,"-vn","-ac","1","-ar","48000","-f","s16le",decoded.path)
            val cues=mutableListOf<Long>()
            decoded.inputStream().buffered().use{stream->
                var index=0L
                while(true){
                    val lo=stream.read();val hi=stream.read()
                    if(hi<0)break
                    val ms=index++/48
                    if(abs((lo+256*hi).toShort().toInt())>5000 && ms-(cues.lastOrNull()?:-1000L)>300)cues.add(ms)
                }
            }
            android.util.Log.i("Cinema94","Sound cues $cues ms shift=$edit before=$c after=$result")
            check(cues.size==2&&cues.withIndex().all{(i,time)->abs(time-(c.start/1000+350+1000*i+edit.shift))<=65}){"Sound cues $cues ms for $edit at $c"}
        }
        fun button(name:String)=WindowInspector.getGlobalWindowViews().asReversed()
            .firstNotNullOfOrNull{it.findViewWithTag<View>("sync105.$name")}
        fun press(name:String)=ui{check(button(name)?.performClick()==true){name}}
        ui{SyncDesk105(a,uri,org.json.JSONObject()).show()}
        wait(20,"Audio inspection"){button("tab0")!=null}
        shot("Sync105")
        press("tab1");press("match");press("nudge1");shot("Adjust105")
        press("tab2");shot("Copy105");press("close")
        ui{Desk98(a).show(1)}
        fun desk(name:String)=ui{check(Desk98.open.get()?.window?.decorView?.findViewWithTag<View>("du98.$name")?.performClick()==true){name}}
        desk("watch105");desk("restore105");shot("Sound105");desk("done")
    }finally{listOf(pcm,decoded,fixture,out).forEach{it.delete()}}
}

internal fun auditSound105(app:Context,name:String,uri:Uri,log:File){
    val before=Sync105.inspect(app,uri)
    val dest=File(app.cacheDir,"$name-sync105.mp4")
    try{
        val after=Sync105.render(app,uri,before,Sync105.Edit(),dest)
        val msg="$name original head/tail ${before.start}/${before.end} µs, fitted copy ${after.start}/${after.end} µs, ${after.frames} pictures"
        log.appendText("\n$msg\n")
        android.util.Log.i("Sync36",msg)
    }finally{dest.delete()}
}
