package com.sentongoharuna.pulse

import android.content.Context
import android.media.*
import android.net.Uri
import com.arthenica.ffmpegkit.*
import java.io.File
import kotlin.math.*

/** All times are presentation times, in microseconds. Keep no decoded samples. */
internal object Sync105 {
    data class Clock(val start:Long,val end:Long,val length:Long,val frames:Long,
                     val hz:Int,val channels:Int,val longest:Long,val hole:Long,
                     val width:Int,val height:Int,val codec:String,val colour:List<Int?>){
        val change get()=end-start
        val threshold get()=max(80_000L,length/max(1L,frames))
        val hasSound get()=hz>0
        val advice get()=when{
            !hasSound->"Video only. No audio to align."
            longest>150000->"Listen around the longest gap. Missing sound cannot be recovered."
            abs(start)>80000->"Check the first clap. Keep timing preserves when the sound occurred."
            abs(end)>threshold->"Review the final words. Fitting to picture can shorten the sound."
            else->"Endpoints agree within tolerance. Confirm with a visible clap."
        }
    }
    private class Track{
        var first=Long.MAX_VALUE
        var last=Long.MIN_VALUE
        var count=0L
        var gap=0L
        var where=0L
        // Estimate one last sample from positive deltas. Ignore reordered pictures.
        val periods=LongArray(63)
        var n=0
        fun put(t:Long){
            if(count>0&&t>last){
                val delta=t-last
                if(delta>gap){gap=delta;where=last}
                if(delta<=1_000_000)periods[n++%periods.size]=delta
            }
            first=minOf(first,t);last=maxOf(last,t);count++
        }
        val step get()=if(n==0)0L else periods.copyOf(minOf(n,periods.size)).sortedArray()[minOf(n,periods.size)/2]
    }
    fun inspect(ctx:Context,uri:Uri):Clock{
        val ex=MediaExtractor()
        try{
            ex.setDataSource(ctx,uri,null)
            val tracks=(0 until ex.trackCount).map{ex.getTrackFormat(it)}
            fun index(prefix:String)=tracks.indexOfFirst{it.getString(MediaFormat.KEY_MIME)?.startsWith(prefix)==true}
            val vi=index("video/");val ai=index("audio/")
            require(vi>=0){"Choose a readable video."}
            val vf=tracks[vi];val af=tracks.getOrNull(ai)
            ex.selectTrack(vi);if(ai>=0)ex.selectTrack(ai)
            val v=Track();val a=Track()
            while(ex.sampleTrackIndex>=0){
                (if(ex.sampleTrackIndex==vi)v else a).put(ex.sampleTime)
                if(!ex.advance())break
            }
            require(v.count>=2&&v.last>v.first){"Not enough picture timestamps."}
            val sound=a.count>1
            val span=v.last-v.first
            val length=runCatching{vf.getLong(MediaFormat.KEY_DURATION)}.getOrDefault(0L)
                .takeIf{it in span..(span+maxOf(500_000L,v.step*3))}?: (span+v.step)
            fun MediaFormat.num(k:String)=runCatching{getInteger(k)}.getOrNull()
            return Clock(if(sound)a.first-v.first else 0,if(sound)a.last-v.first+a.step-length else 0,
                length,v.count,if(sound)af?.num(MediaFormat.KEY_SAMPLE_RATE)?:0 else 0,af?.num(MediaFormat.KEY_CHANNEL_COUNT)?:0,
                a.gap,(a.where-v.first).coerceAtLeast(0),vf.getInteger(MediaFormat.KEY_WIDTH),vf.getInteger(MediaFormat.KEY_HEIGHT),
                vf.getString(MediaFormat.KEY_MIME).orEmpty(),listOf(MediaFormat.KEY_COLOR_STANDARD,MediaFormat.KEY_COLOR_TRANSFER,MediaFormat.KEY_COLOR_RANGE).map{vf.num(it)})
        }finally{ex.release()}
    }

    // Never infer a speech offset from the difference in queue arrival times.
    // Default repair fills missing boundaries with silence and keeps content timing.
    data class Edit(val shift:Int=0,val ppm:Int=0,val fit:Boolean=true,val normalize:Boolean=false){
        init{require(shift in -2000..2000 && ppm in -10000..10000 && ppm%10==0)}
        fun filter(c:Clock):String{
            require(c.hasSound&&c.channels in 1..2&&c.length>0)
            val head=c.start+shift*1000L
            require(abs(head)<c.length&&abs(head)<15_000_000){"Check the offset and clip length."}
            val count=(c.length*48+500)/1000
            val steps=mutableListOf("asetpts=PTS-STARTPTS","aresample=48000:async=1:min_hard_comp=0.08:first_pts=0")
            // Clock resampling avoids the variable leading silence removed by
            // overlap-based tempo filters. 100 kHz gives exact 10 ppm steps.
            if(ppm!=0)steps+=listOf("aresample=100000","asetrate="+(100000+ppm/10),"aresample=48000")
            if(head<0)steps+=listOf("atrim=start_sample="+(-head*48/1000),"asetpts=PTS-STARTPTS")
            if(head>0)steps+="adelay="+(head*48/1000)+"S:all=1"
            if(normalize)steps+="loudnorm=I=-16:TP=-1.5:LRA=11"
            steps+="aresample=48000"
            if(fit)steps+=listOf("apad=whole_len=$count","atrim=end_sample=$count")
            return steps.joinToString(",")
        }
    }

    fun render(c:Context,uri:Uri,before:Clock,e:Edit,out:File,job:(Long)->Unit={}):Clock{
        require(before.codec in setOf("video/avc","video/hevc")){"Select AVC or HEVC material."}
        val input=if(uri.scheme=="content") FFmpegKitConfig.getSafParameterForRead(c,uri) else requireNotNull(uri.path)
        val args=arrayOf("-nostdin","-v","error","-y","-i",input,"-map","0:v:0","-map","0:a:0",
            "-c:v","copy","-bsf:v","setts=pts=PTS-STARTPTS:dts=DTS-STARTPTS","-af",e.filter(before),"-c:a","aac","-ar","48000","-b:a","192k",
            "-movflags","+faststart","-threads","2",out.path)
        val task=FFmpegSession.create(args)
        job(task.sessionId)
        FFmpegKitConfig.ffmpegExecute(task)
        check(ReturnCode.isSuccess(task.returnCode)){"Audio processing interrupted. Original retained."}
        val after=inspect(c,Uri.fromFile(out))
        check(after.frames==before.frames && after.codec==before.codec && after.width==before.width &&
            after.height==before.height && abs(after.length-before.length)<100000 &&
            before.colour.indices.all{before.colour[it]==null||before.colour[it]==0||before.colour[it]==after.colour[it]})
            {"Picture verification failed. Keep the original."}
        check(after.channels==before.channels&&after.hz==48000&&abs(after.start)<60000&&(!e.fit||abs(after.end)<80000))
            {"Audio verification failed. Keep the original."}
        return after
    }
}
