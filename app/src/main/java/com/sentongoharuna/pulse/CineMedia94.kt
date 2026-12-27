package com.sentongoharuna.pulse

import android.content.Context
import android.media.*
import android.net.Uri
import android.util.AtomicFile
import androidx.core.content.FileProvider
import com.arthenica.ffmpegkit.*
import org.json.JSONObject
import java.io.File
import java.util.concurrent.Executors
import kotlin.math.*

internal object CineMedia94 {
    val worker=Executors.newSingleThreadExecutor()
    fun dir(c:Context)=File(c.filesDir,"cinema94").apply{mkdirs()}
    fun uri(c:Context,f:File)=FileProvider.getUriForFile(c,c.packageName+".camera.report",f)
    fun meta(f:File)=File(f.parentFile,f.nameWithoutExtension+".json")
    fun write(f:File,obj:JSONObject){
        val atomic=AtomicFile(meta(f))
        val stream=atomic.startWrite()
        try{stream.write(obj.toString(2).toByteArray());atomic.finishWrite(stream)}
        catch(e:Exception){atomic.failWrite(stream);throw e}
    }
    fun data(f:File)=runCatching{JSONObject(meta(f).readText())}.getOrElse{JSONObject()}
    fun takes(c:Context)=dir(c).listFiles().orEmpty().filter{it.extension=="mp4"}.sortedByDescending{it.lastModified()}
    data class Report(val format:String,val codec:String,val width:Int,val height:Int,val duration:Double,
                      val mbps:Double,val cadence:CineMath94.Cadence,val trackFps:Int,val audio:Boolean,val range:String,val signal:JSONObject,val sync:String,val pace:Cadence962.Verdict?=null,val timing965:String="",val fullHz966:Double=0.0,val window966:Double=-1.0){
        val summary get()="$width × $height  ·  $codec  ·  "+CineMath94.text(mbps)+" Mb/s\n$format · $range\n$cadence\n"+
            CineMath94.text(duration)+" s  ·  "+(if(audio)"Audio track present" else "No audio track")+"\n"+Signal942.text(signal)+"\n"+sync
        val hlg get()=format.startsWith("HLG HDR")&&format.contains("header checked")&&codec=="HEVC"
        fun compare(m:JSONObject):String {
            val problems=mutableListOf<String>()
            if(m.optInt("shortEdge")>0&&m.optInt("shortEdge")!=min(width,height))problems+="resolution"
            if(m.optString("profile")=="HLG10"&&!hlg)problems+="HLG10 unconfirmed"
            if(m.optString("profile")=="SDR"&&!format.contains("SDR"))problems+="SDR unconfirmed"
            if(m.optString("codec",codec)!=codec)problems+="codec"
            if(m.has("audio")&&m.optBoolean("audio")!=audio)problems+="sound"
            val hz=m.optInt("fps")
            if(hz>0&&abs(cadence.fps-hz)>.6)problems+="frame rate"
            if(cadence.warning)problems+="timing"
            return if(problems.isEmpty())"File inspected" else "Check "+problems.joinToString()
        }
    }
    fun inspect(c:Context,u:Uri,bytes:Long,hz:Int=0,fractional:Boolean=false,checkSeconds:Int=0,all:Timeline9711?=null):Report{
        val ex=MediaExtractor()
        try{
            ex.setDataSource(c,u,null)
            val formats=(0 until ex.trackCount).map{ex.getTrackFormat(it)}
            val vid=formats.indexOfFirst{it.getString(MediaFormat.KEY_MIME)?.startsWith("video/")==true}
            require(vid>=0){"No playable video track"}
            val f=formats[vid]
            val codec=when(val name=f.getString(MediaFormat.KEY_MIME)){
                "video/av01"->"AV1";"video/hevc"->"HEVC";"video/avc"->"AVC";else->name.orEmpty()
            }
            ex.selectTrack(vid)
            val pts=ArrayList<Long>()
            val bound=if(checkSeconds>0)36000 else 18000
            var partial=false
            while(ex.sampleTrackIndex>=0){
                val t=ex.sampleTime
                if(pts.size<bound)pts+=t else{
                    partial=true
                    if(all==null)break
                }
                all?.add(t)
                if(!ex.advance())break
            }
            all?.finish()
            val pace=if(hz !in 1..240)null else if(partial&&all!=null){
                val status=if(all.clean(checkSeconds.takeIf{it>0}?:all.elapsed.roundToInt()))"Requested rate measured" else "Uneven frame timing"
                Cadence962.Verdict(status,all.measured,max(0,all.count-2*hz),all.worst,all.drift)
            }else Cadence962.inspect(pts,hz,fractional,partial)
            require(pts.isNotEmpty()){"Empty video track"}
            val duration=runCatching{f.getLong(MediaFormat.KEY_DURATION)/1e6}.getOrDefault(0.0)
            val declared=runCatching{f.getInteger(MediaFormat.KEY_FRAME_RATE)}.getOrDefault(0)
            val audio=formats.indexOfFirst{it.getString(MediaFormat.KEY_MIME)?.startsWith("audio/")==true}
            val sync=if(audio<0)"Silent" else runCatching{
                ex.unselectTrack(vid);ex.selectTrack(audio);ex.seekTo(0,MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                require(ex.sampleTrackIndex==audio&&ex.sampleTime>=0)
                val offset=ex.sampleTime-pts.minOrNull()!!
                val trackLength=formats[audio].getLong(MediaFormat.KEY_DURATION)
                require(trackLength>0&&duration>0)
                val delta=trackLength-f.getLong(MediaFormat.KEY_DURATION)
                val warn=if(abs(offset)>80000||abs(delta+offset)>120000)" · check sync" else ""
                "Audio start Δ ${offset/1000} ms · length Δ ${delta/1000} ms$warn"
            }.getOrDefault("Audio offset unknown")
            return Report(HdrRecordingFile.inspect(c,u,true),codec,f.getInteger(MediaFormat.KEY_WIDTH),f.getInteger(MediaFormat.KEY_HEIGHT),
                duration,if(bytes>0&&duration>0)bytes*8.0/1e6/duration else 0.0,if(partial&&all!=null)CineMath94.Cadence(all.measured,all.count,all.gaps,all.repeats,all.uneven)else CineMath94.timing(pts,hz),declared,
                formats.any{it.getString(MediaFormat.KEY_MIME)?.startsWith("audio/")==true},
                when(runCatching{f.getInteger(MediaFormat.KEY_COLOR_RANGE)}.getOrNull()){
                    MediaFormat.COLOR_RANGE_FULL->"Full range"
                    MediaFormat.COLOR_RANGE_LIMITED->"Limited range"
                    else->"Range unknown"
                },runCatching{Signal942.tags(c,u)}.getOrDefault(JSONObject()),sync,pace,
                if(hz in 1..240)Bench965.cadence(pts,Film961.rate(hz,fractional),partial) else "",
                if(partial&&all!=null)all.measured else if(checkSeconds>0&&!partial)Field966.window(pts.sorted(),checkSeconds) else 0.0,
                if(partial&&all!=null)all.worst else if(checkSeconds>0&&hz in 1..240)Field966.worst(pts,Film961.rate(hz,fractional)) else -1.0)
        }finally{ex.release()}
    }
    fun review(c:Context,f:File):JSONObject{
        val j=data(f)
        val timeline=Timeline9711(j.optDouble("fractionalFps",j.optInt("fps").toDouble()))
        val report=inspect(c,uri(c,f),f.length(),j.optInt("fps"),j.has("fractionalFps"),
            if(j.optBoolean("test965"))j.optInt("limitSeconds") else 0,timeline)
        if(timeline.hz>0)j.put("missing9711",timeline.omitted).put("fileClean9711",timeline.clean(j.optInt("limitSeconds")))
        if(j.optString("state")=="pending"){
            j.put("stopReason","Recovered after interruption").put("finalizeError",-1)
        }
        j.put("signal",report.signal).put("result",report.compare(j)).put("measured",report.summary).put("verifiedHlg",report.hlg)
            .put("fileFormat",report.format).put("fileRange",report.range).put("fileAudio",report.audio)
            .put("fileCodec",report.codec).put("fileWidth",report.width).put("fileHeight",report.height)
            .put("fileFps",report.cadence.fps).put("trackFps",report.trackFps).put("fileMbps",report.mbps)
            .put("timingWarning",report.cadence.warning).put("timestamps",report.cadence.count)
            .put("fileGaps",report.cadence.gaps).put("repeatedTimestamps",report.cadence.same)
            .put("irregularSteps",report.cadence.irregular)
            .put("durationSec",report.duration).put("sizeBytes",f.length()).put("state","inspected")
        report.pace?.let{pace->
            val target=j.optDouble("fractionalFps",j.optInt("fps").toDouble())
            j.put("cadenceStatus",pace.state).put("peakFrameDrift",pace.drift).put("worstWindowFpsError",pace.worst)
                .put("measured","Sensor request "+CineMath94.text(target,3)+" fps · "+pace.line+"\n"+report.summary)
            if(pace.state!="Requested rate measured")j.put("result",pace.state+" · "+j.optString("result"))
        }
        val verdict=Bench965.verdict(report.duration,report.pace?.state.orEmpty(),j.optString("sensorStatus"),
            report.cadence.fps,j.optDouble("sensorFps"),report.cadence.gaps+report.cadence.same+j.optInt("gaps"),
            j.optBoolean("stalled"),report.sync,j.optInt("finalizeError")!=0||j.optBoolean("lensChanged"))
        j.put("check965",verdict).put("fileDetail",report.timing965).put("sync965",report.sync)
        if(j.optBoolean("test965")){
            j.put("fileWindow966",report.window966).put("fullFile966",report.fullHz966)
            if(j.optInt("limitSeconds")>120)j.put("verdict966",Stability9711.enduranceVerdict(j))
            else Field966.assess(j)
            if(j.optInt("captureFailures9712")>0||j.optInt("lostBuffers9712")>0)
                j.put("verdict966","Camera reported capture failures or lost buffers")
            if(j.optBoolean("lensUnknown9711"))j.put("verdict966","Physical lens evidence incomplete")
            if(j.optBoolean("audio")&&(!report.audio||report.sync.contains("check sync")||!report.sync.startsWith("Audio start")))
                j.put("verdict966","Review audio timing and track")
        }
        if(j.has("requestedWidth971")){
            val match=Engine971.matches(j)
            j.put("dimensions971",when{
                !match->"Requested and saved sizes differ"
                Engine971.eight(report.width,report.height)->"8K size confirmed"
                j.optBoolean("gateRatio971")->"Sensor aspect size confirmed"
                else->"Size confirmed"
            })
            if(!match)j.put("result","Check dimensions · "+j.optString("result"))
            if(j.optBoolean("test965")&&(!match||j.has("lensLock")&&j.optString("lensLock")!=j.optString("physical")))
                j.put("verdict966","Check recorded dimensions or physical lens")
        }
        val audit=Run104.scan(c,uri(c,f),j)
        j.put("audit104",audit)
        if((audit.contains("Check ")||audit.contains("unreadable"))&&j.optString("result")=="File inspected")
            j.put("result","Review integrity report")
        write(f,j)
        Engine971.register(c,j)
        Stability9711.record(c,j)
        return j
    }
    // No generation loss on compatible 10-bit 4:2:0 sources. No SDR to 10-bit up-conversion.
    fun intermediate(c:Context,src:File,destination:Uri,lab:Boolean=false){
        val j=data(src)
        require(j.optBoolean("verifiedHlg") && j.optLong("sizeBytes")==src.length())
        val source=FFprobeKit.getMediaInformation(src.path).mediaInformation?.streams?.firstOrNull{it.type=="video"}
        require(source?.allProperties?.optString("pix_fmt")=="yuv420p10le"){"Requires 10-bit 4:2:0 planar input"}
        val tags=source!!.allProperties
        if(lab)require(tags.optString("color_space")=="bt2020nc"&&tags.optString("color_range") in listOf("tv","pc"))
        val target=FFmpegKitConfig.getSafParameterForWrite(c,destination)
        val cmd=mutableListOf("-hide_banner","-v","error","-nostdin","-y","-threads","2","-noautorotate","-i",src.path,"-map","0:v:0","-map","0:a?")
        if(lab)cmd.addAll(listOf("-vf",Prism942.labFilter(tags.optString("color_range")=="pc"),"-metadata","title=DU Lab v1 / HLG-derived RGB"))
        cmd.addAll(listOf("-c:v","ffv1","-level","3","-threads","2","-slicecrc","1","-pix_fmt",if(lab)"gbrp16le" else "yuv420p10le",
            "-color_trc",if(lab)"2" else "arib-std-b67","-color_primaries","bt2020","-colorspace",if(lab)"rgb" else "bt2020nc",
            "-color_range",if(lab)"pc" else tags.optString("color_range","tv"),"-c:a","copy","-f","matroska",target))
        val power=c.getSystemService(android.os.PowerManager::class.java)
        val session=FFmpegKit.executeWithArgumentsAsync(cmd.toTypedArray(),{})
        while(session.state in listOf(SessionState.CREATED,SessionState.RUNNING)){
            if(android.os.Build.VERSION.SDK_INT>=29&&power.currentThermalStatus>=3)FFmpegKit.cancel(session.sessionId)
            Thread.sleep(350)
        }
        require(ReturnCode.isSuccess(session.returnCode)){"FFV1 unavailable or interrupted. Check destination."}
    }
}
