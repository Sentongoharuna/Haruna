package com.sentongoharuna.pulse

import android.content.Context
import android.media.*
import android.net.Uri
import android.util.Size
import java.io.File
import kotlin.math.*

internal object Review13 {
    fun sealed(c:Context,file:File){
        Vault98.io.execute{
            val label=runCatching{
                val ex=MediaExtractor()
                try{
                    ex.setDataSource(file.absolutePath)
                    val v=(0 until ex.trackCount).first{ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("video/")==true}
                    ex.selectTrack(v)
                    check(ex.sampleTime>=0 && ex.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC!=0)
                    val first=ex.sampleTime
                    val span=ex.getTrackFormat(v).let{if(it.containsKey(MediaFormat.KEY_DURATION))it.getLong(MediaFormat.KEY_DURATION) else -1L}
                    val audio=(0 until ex.trackCount).firstOrNull{ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/")==true}
                    val videoResult=if(span>0L){
                        ex.seekTo((span-1L).coerceAtLeast(first),MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
                        var n=0
                        while(ex.sampleTime>=0&&ex.sampleTime<span-500000L&&n++<240&&ex.advance())Unit
                        if(ex.sampleTime>=span-500000L)"Video start and tail sampled" else "Video tail unconfirmed · review part"
                    }else "Keyframe found · duration unavailable"
                    val sound=if(audio==null)"No audio track" else{
                        ex.unselectTrack(v);ex.selectTrack(audio);ex.seekTo(0L,MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                        if(ex.sampleTime>=0)"Audio sample present" else "Check sound"
                    }
                    videoResult+" · "+sound
                }finally{ex.release()}
            }.getOrDefault("Check this part in Recovery")
            Main13.prefs(c).edit().putString("part",file.name+"\n"+label).apply()
        }
    }
    // A slow scan of an older recording must never replace the current report.
    private val revision=java.util.concurrent.atomic.AtomicLong()
    @Synchronized fun invalidate(c:Context,message:String){
        revision.incrementAndGet()
        Main13.prefs(c).edit().putString("check",message).apply()
    }
    @Synchronized fun inspect(c:Context,uri:Uri,size:Size?,count:Int,sound:Boolean){
        val id=revision.incrementAndGet()
        val p=Main13.prefs(c)
        p.edit().putString("check","Checking sample timing…").apply()
        Vault98.io.execute {
            val result=runCatching{
                val ex=MediaExtractor()
                try{
                    ex.setDataSource(c,uri,null)
                    val tracks=(0 until ex.trackCount)
                    fun track(name:String)=tracks.firstOrNull{ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith(name)==true}
                    val video=checkNotNull(track("video/"))
                    val audio=track("audio/")
                    val f=ex.getTrackFormat(video)
                    val w=f.getInteger(MediaFormat.KEY_WIDTH);val h=f.getInteger(MediaFormat.KEY_HEIGHT)
                    ex.selectTrack(video);audio?.let{ex.selectTrack(it)}
                    val v=Track16()
                    val a=Track16(true)
                    var empty=0
                    var scanned=0
                    var videoFirst=true
                    var firstKey=false
                    while(ex.sampleTrackIndex>=0){
                        if(++scanned%512==0 && id!=revision.get())return@execute
                        if(android.os.Build.VERSION.SDK_INT>=28&&ex.sampleSize<=0)empty++
                        if(ex.sampleTrackIndex==video){
                            if(videoFirst){firstKey=ex.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC!=0;videoFirst=false}
                            v.put(ex.sampleTime)
                        }else a.put(ex.sampleTime)
                        if(!ex.advance())break
                    }
                    v.finish();a.finish()
                    check(v.count>0)
                    val length=v.length(runCatching{f.getLong(MediaFormat.KEY_DURATION)}.getOrDefault(0L))
                    buildString {
                        append("$w×$h  ·  "+f.getString(MediaFormat.KEY_MIME)?.substringAfter('/')?.uppercase()+"  ·  "+v.count+" video samples")
                        if(v.last>v.first)append("  ·  "+((v.count-1)*1e7/(v.last-v.first)).roundToInt()/10.0+" fps")
                        if(!firstKey)append("\nCheck playback at start. No initial sync frame.")
                        if(size!=null&&setOf(w,h)!=setOf(size.width,size.height))append("\nCheck requested size $size")
                        if(count>0&&v.count!=count.toLong())append("\nWriter reported $count samples")
                        append("\n"+v.gaps+" long frame intervals  ·  $empty empty samples")
                        if(v.gaps>0)append("\nLongest picture interval "+v.gap/1000+" ms near "+(v.where-v.first)/1000+" ms")
                        if(a.count>=2&&v.count>=2){
                            val start=a.first-v.first
                            val end=a.last-v.first+a.step-length
                            append("\nAudio start "+Timing16.offset(start)+"  ·  end "+Timing16.offset(end))
                            append("\nSpan change "+Timing16.offset(end-start)+"  ·  "+a.gaps+" sound gaps")
                            if(a.gaps>0)append("\nLongest sound interval "+a.gap/1000+" ms near "+max(0L,a.where-v.first)/1000+" ms")
                            append("\n"+Timing16.advice(start,end,length,v.count,a.gap))
                        }else append(when{
                            v.count<2L->"\nInsufficient video samples."
                            a.count>0L->"\nIncomplete audio track."
                            sound->"\nExpected audio missing"
                            else->"\nSilent video"
                        })
                        if(a.repeats+v.repeats+a.late+v.late>0)
                            append("\nRepeated timestamps "+(a.repeats+v.repeats)+" · late "+(a.late+v.late))
                    }
                }finally{ex.release()}
            }.getOrDefault("Container unreadable or unavailable. Keep the original and check Recovery.")
            synchronized(this@Review13){
                if(id==revision.get())p.edit().putString("check",result).apply()
            }
        }
    }
}
