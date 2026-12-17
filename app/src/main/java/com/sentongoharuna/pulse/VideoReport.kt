package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.widget.Toast
import com.arthenica.ffmpegkit.FFmpegKitConfig
import com.arthenica.ffmpegkit.FFprobeKit
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.*

/** Whole-track timing in presentation order. Gaps estimate missing intervals, never decoder loss. */
internal object VideoReport {
    private val worker=Executors.newSingleThreadExecutor()
    private fun prefs(c:Context)=c.duSharedPreferences("du_video_files_v3",Context.MODE_PRIVATE)
    fun recent(c:Context,p:DevelopUgandaCameraPage)=prefs(c).getString(p.name+".summary",null)
    fun lastUri(c:Context,p:DevelopUgandaCameraPage)=prefs(c).getString(p.name+".uri",null)?.let(Uri::parse)
    fun details(c:Context,p:DevelopUgandaCameraPage)=prefs(c).getString(p.name+".text",null)
    private fun fmt(d:Double)=String.format(Locale.US,"%.2f",d)
    private fun num(f:MediaFormat,key:String)=runCatching {f.getInteger(key)}.getOrNull()
    data class Timing(val fps:Double,val missing:Long,val maxMs:Double,val duplicates:Int,val period:Double)
    // Measure contiguous cadence changes even when 24 fps samples never cross the gap threshold.
    internal fun cadence(points:LongArray):String? {
        if(points.size<2)return null
        var start=0
        var low=Double.POSITIVE_INFINITY
        var high=0.0
        var first=0.0
        var last=0.0
        for(end in 1 until points.size){
            val span=points[end]-points[start]
            if(span<950_000L)continue
            if(span<=1_200_000L && end-start>=5){
                val rate=(end-start)*1e6/span
                if(first==0.0)first=rate
                last=rate
                low=minOf(low,rate)
                high=maxOf(high,rate)
            }
            start=end
        }
        if(first==0.0)return null
        val range="Frame rate by second  ·  "+fmt(low)+"–"+fmt(high)+" fps"
        return if(last<first*.90)range+"  ·  Slowed from "+fmt(first)+" to "+fmt(last)+" fps" else range
    }
    fun timing(points:LongArray,target:Int):Timing {
        require(points.size>1)
        points.sort()
        val delta=LongArray(points.size-1){points[it+1]-points[it]}
        val elapsed=points.last()-points.first()
        require(elapsed>0)
        delta.sort()
        val median=delta[delta.size/2].coerceAtLeast(1)
        val tick=if(target>0)1e6/target else median.toDouble()
        val missed=delta.sumOf { if(it>tick*1.55)(it/tick).roundToLong()-1 else 0L }
        return Timing(delta.size*1e6/elapsed,missed,delta.last()/1e3,delta.count{it==0L},tick)
    }
    data class Result(val short:String,val body:String,val samples:Int,val seconds:Double,val audio:Boolean,val decoded:Int,val format44:List<String> = emptyList())
    fun inspect(c:Context,uri:Uri,target:Int,flags:Set<Int> = emptySet(),expected:String="",wanted:Int=target):Result {
        val media=MediaExtractor()
        try {
            media.setDataSource(c,uri,null)
            fun track(kind:String)=(0 until media.trackCount).firstOrNull {
                media.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith(kind)==true}
            val index=requireNotNull(track("video/"))
            val f=media.getTrackFormat(index)
            val a=track("audio/")?.let {media.getTrackFormat(it)}
            val codec=when(val m=f.getString(MediaFormat.KEY_MIME)) {
                "video/hevc"->"HEVC"
                "video/avc"->"H.264"
                else->m?:"Unknown codec"
            }
            val w=f.getInteger(MediaFormat.KEY_WIDTH)
            val h=f.getInteger(MediaFormat.KEY_HEIGHT)
            val profile=runCatching {
                val source=if(uri.scheme=="content")FFmpegKitConfig.getSafParameterForRead(c,uri) else requireNotNull(uri.path)
                FFprobeKit.getMediaInformation(source).mediaInformation?.streams?.firstOrNull {it.type=="video"}
                    ?.allProperties?.optString("profile")?.takeIf {it.isNotBlank() && it!="null"}?.let { value->
                        // FFprobe can supply an AVProfile number instead of the name.
                        when(codec to value) {
                            "H.264" to "578" -> "Constrained Baseline (578)"
                            "H.264" to "66" -> "Baseline (66)"
                            "H.264" to "77" -> "Main (77)"
                            "H.264" to "100" -> "High (100)"
                            "HEVC" to "1" -> "Main (1)"
                            "HEVC" to "2" -> "Main 10 (2)"
                            else -> value
                        }
                    }
            }.getOrNull() ?: num(f,MediaFormat.KEY_PROFILE)?.let{"profile code "+it} ?: "profile unknown"
            val color=HdrRecordingFile.inspect(c,uri,109 in flags)
            media.selectTrack(index)
            var count=0
            var stamps=LongArray(2048)
            var bytes=0L
            var known=Build.VERSION.SDK_INT>=28
            while(media.sampleTime>=0L){
                if(count>=2_000_000)error("File exceeds timing scan capacity")
                if(count==stamps.size)stamps=stamps.copyOf(count*2)
                stamps[count++]=media.sampleTime
                if(Build.VERSION.SDK_INT>=28) {
                    val sz=media.sampleSize
                    if(sz<0)known=false else bytes+=sz
                }
                if(!media.advance())break
            }
            val presentation=stamps.copyOf(count)
            val data=timing(presentation,target)
            val elapsed=(stamps.takeIf { count>1 }?.let { (0 until count).maxOf {j->it[j]}-(0 until count).minOf {j->it[j]} } ?: 0L)
            val duration=runCatching { f.getLong(MediaFormat.KEY_DURATION) }.getOrNull()?.takeIf { it>0 } ?: (elapsed+data.period).toLong()
            val sec=duration/1e6
            val mbps=if(known)fmt(bytes*8.0/duration)+" Mbps" else num(f,MediaFormat.KEY_BIT_RATE)?.let { Footage.rate(it)+" declared" } ?: "rate unknown"
            var decoded=0
            val highlights=mutableListOf<String>()
            val centres=mutableListOf<Int>()
            val retriever=MediaMetadataRetriever()
            try {
                retriever.setDataSource(c,uri)
                for(t in listOf(0L,duration/2,max(0L,duration-250000L))){
                    runCatching {
                        val b=if(Build.VERSION.SDK_INT>=27)retriever.getScaledFrameAtTime(t,MediaMetadataRetriever.OPTION_CLOSEST,320,180)
                            else retriever.getFrameAtTime(t,MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        if(b!=null){
                            decoded++
                            try {
                                if(color.startsWith("SDR")) {
                                    val scan=HighlightMap().measure(b,98)
                                    highlights.add(scan.percent(scan.bright))
                                    centres.add((Scene31.scan(b).centre*100).roundToInt())
                                }
                            } finally {b.recycle()}
                        }
                    }
                }
            } catch(_:Exception){} finally {runCatching {retriever.release()}}
            val audio=if(a==null)"No audio track" else buildString {
                val mime=a.getString(MediaFormat.KEY_MIME)
                append(if(mime=="audio/mp4a-latm")"AAC" else mime)
                num(a,MediaFormat.KEY_SAMPLE_RATE)?.let { append("  ·  "+it+" Hz") }
                num(a,MediaFormat.KEY_CHANNEL_COUNT)?.let { append("  ·  "+it+" ch") }
                num(a,MediaFormat.KEY_BIT_RATE)?.let {append("  ·  "+it/1000+" kbps")}
            }
            val extra46=buildList<String>{
                if(108 in flags)add(Indoor46.transitions(presentation))
                if(110 in flags)add(Indoor46.audit(codec,expected,wanted,data.fps,color))
            }
            val summary=""+w+" × "+h+"  ·  "+fmt(data.fps)+" fps\n"+codec+"  ·  "+mbps+"  ·  "+color.substringBefore('\n')+extra46.joinToString("",transform={"\n"+it})
            val minimum=min(w,h)
            val document=buildString {
                appendLine(summary)
                appendLine("Profile  ·  "+profile)
                appendLine(color);appendLine(audio)
                appendLine()
                appendLine(fmt(sec)+" s  ·  "+count+" frames")
                cadence(presentation)?.let { appendLine(it) }
                appendLine("Estimated missing frames  ·  "+data.missing)
                appendLine("Largest gap  ·  "+fmt(data.maxMs)+" ms")
                val firstGaps=(1 until count).asSequence().filter{presentation[it]-presentation[it-1]>data.period*1.55}.take(6).map{
                    fmt(presentation[it-1]/1e6)+" s  ("+fmt((presentation[it]-presentation[it-1])/1e3)+" ms)"
                }.toList()
                if(firstGaps.isNotEmpty())appendLine("Review motion at  "+firstGaps.joinToString("  /  "))
                if(centres.size==3)appendLine("Centre brightness  ·  "+centres.joinToString(" / "){"$it%"}+"   start / middle / end")
                appendLine("Repeated timestamps  ·  "+data.duplicates)
                appendLine("Timing basis  ·  "+(if(target>0)"requested "+target+" fps" else "median interval "+fmt(data.period/1000)+" ms"))
                appendLine("Playback samples decoded  ·  "+decoded+" / 3")
                if(highlights.size==3) {
                    appendLine("Bright areas  ·  "+highlights.joinToString(" / "))
                    appendLine("Display luma ≥98% in three SDR samples, start / middle / end. Sensor clipping cannot be inferred.")
                }
                appendLine("5 min at 4K  ·  "+if(minimum>=2160 && max(w,h)>=3840 && sec>=300)"duration and size reached" else "duration or size below target")
                appendLine()
                append("Timing uses all video sample timestamps. Pauses, variable frame rates and slow shutters can leave gaps. Check playback for sound and motion.")
            }
            return Result(summary,document,count,sec,a!=null,decoded,(62..64).map{Studio41.check44(w,h,data.fps,it,color)})
        }finally {media.release()}
    }
    fun queue(c:Context,page:DevelopUgandaCameraPage,uri:Uri,target:Int,signal:String,flags:Set<Int> = emptySet(),expected:String="",wanted:Int=target){
        if(uri==Uri.EMPTY)return
        val app=c.applicationContext
        val key=page.name
        prefs(app).edit().putString(key+".uri",uri.toString()).putString(key+".summary","Checking saved file…").remove(key+".text").apply()
        val job=IslandActivityCentre.begin("Checking video",page)
        worker.execute {
            val result=runCatching { inspect(app,uri,target,flags,expected,wanted) }.getOrNull()
            IslandActivityCentre.end(job,if(result==null)"Video check failed" else "Video checked")
            if(lastUri(app,page)==uri) {
                result?.format44?.forEachIndexed{i,v->if(Studio41.on(app,page,62+i))Detail28.prefs(app,page).edit().putString("check"+(62+i),v).apply()}
                if(result!=null && Studio41.on(app,page,80)){
                    val history=Detail28.prefs(app,page)
                    val prior=history.getString("recent44","").orEmpty().lines().filter{it.isNotEmpty()}.take(2)
                    history.edit().putString("recent44",(listOf(result.short.replace("\n"," · ")) + prior).joinToString("\n")).apply()
                }
                val short=result?.short ?: "File details unavailable"
                prefs(app).edit().putString(key+".summary",short)
                    .putString(key+".text",(result?.body ?: short)+"\n\n"+signal).apply()
                ModeFaces.refresh(app)
            }
        }
    }
    fun send(a:Activity,page:DevelopUgandaCameraPage,play:Boolean){
        val uri=lastUri(a,page) ?: return
        val intent=if(play)Intent(Intent.ACTION_VIEW).setDataAndType(uri,"video/mp4")
        else Intent(Intent.ACTION_SEND).setType("video/mp4").putExtra(Intent.EXTRA_STREAM,uri)
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        runCatching {a.startActivity(if(play)intent else Intent.createChooser(intent,"Share original video"))}
            .onFailure {Toast.makeText(a,"No compatible app for this clip",Toast.LENGTH_SHORT).show()}
    }
    fun show(a:Activity,page:DevelopUgandaCameraPage){
        val box=WorkflowSetup.column(a)
        lastUri(a,page)?.let {clip->
            box.addView(WorkflowSetup.button(a,"Inspect fine detail   /   Timeline","v3_timeline"){FrameDetail.show(a,page,clip)})
        }
        box.addView(WorkflowSetup.title(a,details(a,page) ?: recent(a,page) ?: "Record a video with this camera to see measured results."))
        lastUri(a,page)?.let {take->
            box.addView(WorkflowSetup.button(a,"Mixed light   /   Save a copy","v3_mixed"){MixedPanel.review(a,take,500)})
        }
        if(lastUri(a,page)!=null){
            val row=StudioTileGrid(a,118,2)
            row.addView(WorkflowSetup.button(a,"Play original","v3_play"){send(a,page,true)})
            row.addView(WorkflowSetup.button(a,"Share original","v3_send"){send(a,page,false)})
            box.addView(row)
            details(a,page)?.let { body->box.addView(WorkflowSetup.button(a,"Share report","v3_share") {
                a.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,body),"Share video report"))
            })}
        }
        WorkflowSetup.sheet(a,studioName(page)+"   /   File report",box)
    }
}
