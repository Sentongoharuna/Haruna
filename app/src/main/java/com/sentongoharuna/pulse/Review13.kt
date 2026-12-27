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
                    "Video keyframe found"
                }finally{ex.release()}
            }.getOrDefault("Check this part in Recovery")
            Main13.prefs(c).edit().putString("part",file.name+"\n"+label).apply()
        }
    }
    fun inspect(c:Context,uri:Uri,size:Size?,count:Int,sound:Boolean){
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
                    var first=-1L;var prev=-1L;var startAudio=-1L;var lastAudio=-1L
                    var n=0;var gaps=0;var audioGaps=0;var empty=0
                    val steps=ArrayList<Long>()
                    var threshold=100000L
                    while(ex.sampleTrackIndex>=0){
                        val t=ex.sampleTime
                        if(android.os.Build.VERSION.SDK_INT>=28&&ex.sampleSize<=0)empty++
                        if(ex.sampleTrackIndex==video){
                            if(n==0)first=t
                            if(prev>=0){
                                val step=t-prev
                                if(step>0 && steps.size<31){
                                    steps.add(step)
                                    if(steps.size==31)threshold=steps.sorted()[15]*18/10
                                }
                                if(step>threshold)gaps++
                            }
                            prev=t;n++
                        }else{
                            if(startAudio<0)startAudio=t
                            if(lastAudio>=0&&t-lastAudio>85000)audioGaps++
                            lastAudio=t
                        }
                        if(!ex.advance())break
                    }
                    check(n>0)
                    buildString {
                        append("$w×$h  ·  $n video samples")
                        if(prev>first)append("  ·  ${((n-1)*1e7/(prev-first)).roundToInt()/10.0} fps")
                        if(size!=null&&setOf(w,h)!=setOf(size.width,size.height))append("\nCheck requested size $size")
                        if(count>0&&n!=count)append("\nWriter reported $count samples")
                        append("\n$gaps long frame intervals  ·  $empty empty samples")
                        if(startAudio>=0){
                            append("\n"+Guide15.sync((startAudio-first)/1000,(lastAudio-prev)/1000,(prev-first)/1000))
                            append("\nAudio start ${(startAudio-first)/1000} ms  ·  end ${(lastAudio-prev)/1000} ms  ·  $audioGaps gaps")}
                        else append(if(sound)"\nExpected audio missing" else "\nSilent video")
                    }
                }finally{ex.release()}
            }.getOrDefault("Container unreadable or unavailable. Keep the original and check Recovery.")
            p.edit().putString("check",result).apply()
        }
    }
}
