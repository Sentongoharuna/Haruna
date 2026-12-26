package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.math.*

/** Sampling fixed regions in repository fixtures. Region means measure mask
 * coverage only, never hair-strand accuracy or hardware recording speed. */
internal fun fieldProof35(t:Instrumentation,app:Context){
    val report=File(app.filesDir,"check35.txt")
    val timing=File(app.filesDir,"timing35.mp4")
    val s=TakeCheck28.inspect(app,Uri.fromFile(timing))
    val end=checkNotNull(s.audioEnd)-s.span
    report.writeText("4K fixture · ${s.count} frames · span ${s.span} us · audio start ${s.audioStart} us · tail $end us\n")
    check(s.count==18000 && abs(s.span-600000000L)<50000 && abs(end)<50000 && abs(checkNotNull(s.audioStart))<50000)
    fun scene(asset:String,start:Long,kind:String,n:Int){
        val f=File(app.cacheDir,"analysis35.mp4")
        t.context.assets.open(asset+".mp4").use{source->f.outputStream().use{source.copyTo(it)}}
        val gate=Subject34()
        val model=Segmentation.getClient(SelfieSegmenterOptions.Builder().setDetectorMode(SelfieSegmenterOptions.STREAM_MODE).build())
        val media=MediaMetadataRetriever()
        try{
            media.setDataSource(f.path)
            var accepted=0;var fg=0.0;var bg=0.0
            for(i in 0 until n){
                val w=if(kind=="crossing")192 else 256
                val h=256
                val b=checkNotNull(media.getScaledFrameAtTime(start+150000L*i,MediaMetadataRetriever.OPTION_CLOSEST,w,h))
                check(b.width==w&&b.height==h)
                try{
                    val mask=Tasks.await(model.process(InputImage.fromBitmap(b,0)),12,TimeUnit.SECONDS)
                    val m=FloatArray(w*h)
                    mask.buffer.apply{rewind()}.asFloatBuffer().get(m)
                    if(gate.accept(m,1,i*150L))accepted++
                    val pixels=IntArray(m.size)
                    b.getPixels(pixels,0,w,0,0,w,h)
                    Portrait33.refine(m,pixels,w)
                    fun mean(x:Int,y:Int,r:Int):Double{
                        var sum=0.0
                        for(yy in y-r..y+r)for(xx in x-r..x+r)sum+=m[yy*w+xx]
                        return sum/((2*r+1)*(2*r+1))
                    }
                    fg+=when(kind){
                        "hair"->mean(106,34,9)
                        "glasses"->mean(130,100,12)
                        else->mean(66-(i*1.42).roundToInt(),137,7)
                    }
                    bg+=mean(if(kind=="crossing")130 else 22,50,10)
                }finally{b.recycle()}
            }
            val line="$kind · $accepted/$n accepted · subject ${(100*fg/n).roundToInt()}% · background ${(100*bg/n).roundToInt()}%"
            report.appendText(line+"\n")
            android.util.Log.i("Cinema94",line)
            if(kind!="crossing")check(accepted>0&&fg>bg){line}
        }finally{model.close();media.release();f.delete()}
    }
    scene("participant-check",50000L,"hair",6)
    scene("participant-check",1050000L,"glasses",6)
    scene("recognition-crossing",250000L,"crossing",15)
}
