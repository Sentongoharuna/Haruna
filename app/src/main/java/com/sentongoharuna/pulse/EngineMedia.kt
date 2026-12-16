package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.*
import android.media.*
import android.net.Uri
import android.os.*
import com.arthenica.ffmpegkit.*
import java.io.File
import java.util.Locale
import kotlin.math.*

internal object EngineMedia{
    fun <T> reader(c:Context,u:Uri,body:(MediaMetadataRetriever)->T):T{
        val r=MediaMetadataRetriever()
        return try{r.setDataSource(c,u);body(r)}finally{r.release()}
    }
    fun frame(c:Context,u:Uri,ms:Long,limit:Int=0)=reader(c,u){frame(it,ms,limit)}
    fun frame(r:MediaMetadataRetriever,ms:Long,limit:Int=0):Bitmap{
        fun n(k:Int)=r.extractMetadata(k)?.toIntOrNull() ?:0
        val rotate=n(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)%180!=0
        var w=n(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH);var h=n(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
        if(rotate){val t=w;w=h;h=t}
        val f=if(limit==0)1.0 else min(1.0,limit.toDouble()/max(w,h).coerceAtLeast(1))
        val b=if(f<1 && Build.VERSION.SDK_INT>=27)r.getScaledFrameAtTime(ms*1000,MediaMetadataRetriever.OPTION_CLOSEST,(w*f).roundToInt().coerceAtLeast(1),(h*f).roundToInt().coerceAtLeast(1))
            else r.getFrameAtTime(ms*1000,MediaMetadataRetriever.OPTION_CLOSEST)
        return requireNotNull(b){"No frame at "+StudioLive19.time(ms)}
    }
    fun flicker(c:Context,u:Uri)=reader(c,u){r->
        val v=ClarityExport.info(c,u)
        val metrics=(0 until 18).map{i->
            val b=frame(r,i*min(3000L,v.duration)/18,320)
            try{StudioLive19.analyse(b)}finally{b.recycle()}
        }
        val mean=metrics.map{it.luma}.average()
        metrics.count{it.band}*100.0/18+metrics.map{abs(it.luma-mean)}.average()
    }
    fun times(c:Context,u:Uri):LongArray{
        val m=MediaExtractor()
        try{
            m.setDataSource(c,u,null)
            val id=(0 until m.trackCount).first{m.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("video/")==true}
            m.selectTrack(id)
            val list=ArrayList<Long>()
            while(m.sampleTime>=0 && list.size<500000){list.add(m.sampleTime);if(!m.advance())break}
            return list.toLongArray().also{it.sort()}
        }finally{m.release()}
    }
    fun inspect(e:Engine20,u:Uri,playback:Int):String{
        val v=ClarityExport.info(e.a,u)
        val t=times(e.a,u);require(t.size>=3){"Too few samples"}
        val steps=LongArray(t.size-1){t[it+1]-t[it]}
        val typical=steps.sortedArray()[steps.size/2].coerceAtLeast(1L)
        val gaps=steps.indices.filter{steps[it]>typical*1.55}
        val duplicates=steps.count{it==0L}
        val fps=1e6/typical
        val repeats=reader(e.a,u){r->
            var last:IntArray?=null;var similar=0
            for(i in 0 until min(24,t.size)){
                val b=frame(r,(t[i]-t[0]+500)/1000,96)
                val pix=IntArray(b.width*b.height);b.getPixels(pix,0,b.width,0,0,b.width,b.height);b.recycle()
                last?.let{prev->if(prev.size==pix.size && pix.indices.sumOf{k->abs(EngineImage.luma(pix[k])-EngineImage.luma(prev[k]))}<pix.size)similar++}
                last=pix
            }
            similar
        }
        val linked=Studio19.get(e.a,e.p,"e20.logUri")==u.toString()
        val sensor=if(linked)e.read("sensorRate") else ""
        val gapTimes=gaps.take(5).joinToString("   "){StudioLive19.time((t[it]-t[0])/1000)}
        val ratio=fps/playback
        return v.summary+"\n"+t.size+" encoded frames • "+duplicates+" repeated timestamps • "+gaps.size+" gaps "+gapTimes+
            "\n"+(if(sensor.isNotBlank())"Sensor • "+sensor else "No linked sensor trace")+
            "\n"+repeats+" similar pairs in first "+min(24,t.size)+" samples. Still content can look repeated."+
            "\nTiming permits "+fmt20(ratio)+"× at "+playback+" fps before interpolation. Verify motion visually."
    }
    fun render(e:Engine20,u:Uri,graph:String,name:String,complex:Boolean=false):String{
        val tmp=File.createTempFile("engine20",".mp4",e.a.cacheDir)
        val script=File.createTempFile("filter20",".txt",e.a.cacheDir)
        val v=ClarityExport.info(e.a,u)
        val job=IslandActivityCentre.begin("Rendering "+name,e.p)
        try{
            val source=if(u.scheme=="content")FFmpegKitConfig.getSafParameterForRead(e.a,u) else requireNotNull(u.path)
            script.writeText(graph)
            val filters=if(complex)listOf("-/filter_complex",script.path,"-map","[out]") else listOf("-/filter:v",script.path,"-map","0:v:0")
            val session=FFmpegKit.executeWithArguments((listOf("-y","-hide_banner","-loglevel","error","-i",source)+filters+
                listOf("-map","0:a?","-c:v","mpeg4","-q:v","2","-pix_fmt","yuv420p","-c:a","aac","-movflags","+faststart",tmp.path)).toTypedArray())
            check(ReturnCode.isSuccess(session.returnCode)){"Filter unavailable • "+session.allLogsAsString.takeLast(300)}
            val saved=ClarityExport.info(e.a,Uri.fromFile(tmp))
            check(saved.duration>=v.duration-250 && (!v.audio || saved.audio)){"Copy failed duration or sound check"}
            val dest=ClarityExport.publish(e.a,tmp,"DU_"+name)
            e.put("videoOut",dest.toString())
            IslandActivityCentre.end(job,"Copy saved")
            return name+" • "+saved.summary+" • "+if(saved.audio)"audio retained" else "silent"
        }catch(t:Throwable){IslandActivityCentre.end(job,"Export failed");throw t}finally{tmp.delete();script.delete()}
    }
    fun shadowGraph(k:Double,align:Boolean):String{
        val filter="atadenoise=0a="+fmt20(.01+k*.055)+":0b="+fmt20(.025+k*.105)+":1a=0.04:1b=0.08:2a=0.04:2b=0.08:s=5"
        return "[0:v]"+(if(align)"deshake=rx=16:ry=16:edge=mirror," else "")+
            "split=3[base][pre][light];[pre]"+filter+"[clean];[light]format=gray,lut=y='clip((185-val)*2,0,255)'[mask];[base][clean][mask]maskedmerge[out]"
    }
    fun reframe(e:Engine20,u:Uri,vertical:Boolean):String{
        val v=ClarityExport.info(e.a,u)
        val ratio=if(vertical)9.0/16 else 16.0/9
        val w=(min(v.w.toDouble(),v.h*ratio)/2).toInt()*2
        val h=(min(v.h.toDouble(),v.w/ratio)/2).toInt()*2
        val x=e.num(if(vertical)"portraitX" else "wideX",50)/100f
        val y=e.num(if(vertical)"portraitY" else "wideY",50)/100f
        val follow=e.read(if(vertical)"followV" else "followW")=="Follow"
        fun coord(q:Float,full:Int,crop:Int)=(q*full-crop/2).roundToInt().coerceIn(0,full-crop)
        var left=coord(x,v.w,w).toString();var top=coord(y,v.h,h).toString()
        var missed=0
        if(follow){
            val samples=mutableListOf<Triple<Long,Int,Int>>()
            reader(e.a,u){r->
                var tracker:ClipPointTracker?=null
                for(ms in 0L until v.duration step max(250L,v.duration/95)){
                    val b=frame(r,ms,384)
                    val point=if(tracker==null){tracker=ClipPointTracker(b,x,y);x to y}else tracker?.next(b)
                    b.recycle()
                    if(point==null)missed++ else samples.add(Triple(ms,coord(point.first,v.w,w),coord(point.second,v.h,h)))
                }
            }
            fun path(axis:(Triple<Long,Int,Int>)->Int):String{
                var value=axis(samples.last()).toString()
                for(i in samples.lastIndex-1 downTo 0){
                    val a=samples[i];val b=samples[i+1]
                    value="if(lt(t,"+fmt20(b.first/1000.0)+"),"+axis(a)+"+"+(axis(b)-axis(a))+"*(t-"+fmt20(a.first/1000.0)+")/"+fmt20((b.first-a.first)/1000.0)+","+value+")"
                }
                return value
            }
            left=path{it.second};top=path{it.third}
        }
        return render(e,u,"crop="+w+":"+h+":x='"+left+"':y='"+top+"'",if(vertical)"Vertical" else "Wide")+
            if(missed>0)" • check "+missed+" uncertain tracking samples" else ""
    }
}
