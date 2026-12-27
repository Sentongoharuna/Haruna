package com.sentongoharuna.pulse

import android.content.Context
import android.content.pm.PackageManager
import android.media.*
import android.net.Uri
import android.os.*
import android.provider.DocumentsContract
import java.io.File
import kotlin.math.*
import org.json.JSONObject

/** Continuous, bounded observations. Track clocks may differ in cadence and delivery order. */
internal class Sync104 {
    private class Track {
        var first=Long.MAX_VALUE
        var last=Long.MIN_VALUE
        var holes=0
        var worst=0L
        var samples=0L
        var repeats=0
        fun push(t:Long,hz:Double){
            if(samples>0){
                val delta=t-last
                worst=max(worst,delta)
                if(delta==0L)repeats++
                if(hz>0&&delta>1_650_000/hz)holes++
            }
            first=min(first,t);last=max(last,t);samples++
        }
    }
    private val video=Track()
    private val audio=Track()
    private var next=0L
    private var sum=0L
    private var n=0
    var windows=0;private set
    var peak=0L;private set
    private var baseline=0L
    fun sample(isVideo:Boolean,t:Long,hz:Double=0.0){
        (if(isVideo)video else audio).push(t,if(isVideo)hz else 16.5)
        if(video.samples==0L||audio.samples==0L)return
        val time=min(video.last-video.first,audio.last-audio.first)
        val skew=audio.last-video.last
        if(next==0L)next=2_000_000L
        sum+=skew;n++
        if(time>=next){
            val mean=sum/n
            if(windows==0)baseline=mean
            peak=max(peak,abs(mean-baseline))
            windows++;sum=0;n=0;next=time+2_000_000
        }
    }
    val offset get()=if(audio.samples==0L||video.samples==0L)null else audio.first-video.first
    val drift get()=if(offset==null)null else (audio.last-video.last)-offset!!
    fun report(audioExpected:Boolean):String{
        val issues=mutableListOf<String>()
        if(video.samples<2)issues+="empty or short video"
        if(audioExpected&&audio.samples==0L)issues+="missing audio"
        if(audio.holes>0)issues+="audio gaps"
        if(abs(offset?:0L)>80000)issues+="startup offset"
        if(abs(drift?:0L)>120000)issues+="possible drift"
        if(video.holes+video.repeats>0)issues+="frame timing"
        return buildString{
            append("Video   ${video.samples} samples   /   ${video.holes} long intervals   /   ${video.repeats} repeats")
            if(audio.samples>0)append("\nAudio   ${audio.samples} samples   /   ${audio.holes} gaps over 100 ms   /   longest ${audio.worst/1000} ms")
            if(offset!=null){
                append("\nA/V start   ${offset!!/1000} ms   /   span change   ${drift!!/1000} ms")
                if(windows>1)append("\n$windows windows   /   delivery variation ${peak/1000} ms (buffering included)")
            }
            if(issues.isNotEmpty())append("\nCheck   "+issues.joinToString())
        }
    }
}
internal class Budget104 {
    @Volatile private var until=0L
    private var slow=0
    private var avg=0.0
    private var prior=0L
    @Volatile var spikes=0;private set
    fun sample(ns:Long,hz:Int,now:Long){
        val before=prior;prior=ns
        val dt=ns-before
        if(before==0L||dt<=0||dt>2_000_000_000L)return
        val normal=if(hz>0)1e9/hz else avg
        if(normal>0&&dt>normal*1.65){
            spikes++;slow+=4
            if(slow>=7||dt>max(120_000_000.0,normal*3))until=now+4500
        }else slow=max(0,slow-1)
        avg=if(avg==0.0)dt.toDouble() else avg*.94+dt*.06
    }
    fun reduce(now:Long)=now<until
}
internal class Run104(private val ctx:Context){
    @Volatile var seen=0L
    @Volatile var budget=Budget104()
    private var blackCount=0
    val blank get()=blackCount>=3
    fun blackSample(black:Boolean){blackCount=if(black)blackCount+1 else 0}
    private var since=0L
    private var settled=0L
    private var idle=0L
    var retries=0;private set
    private var checkAt=0L
    @Volatile private var key=""
    @Volatile private var testing=false
    @Volatile var result=Status()
    data class Status(val camera:String="Checking",val mic:String="Checking",val storage:String="Checking",
                      val bytes:Long=-1,val ok:Boolean=false,val drive:Boolean=false)
    fun bound(){
        since=SystemClock.elapsedRealtime();blackCount=0;seen=0;settled=0;idle=0;checkAt=0;key=""
        budget=Budget104();result=Status()
    }
    fun stalled(now:Long,allowed:Boolean,streaming:Boolean):Boolean{
        if(!allowed||since==0L){idle=0;return false}
        if(streaming&&seen>0&&now-seen<2200){
            idle=0
            if(settled==0L)settled=now
            if(now-settled>20000)retries=0
            return false
        }
        settled=0
        if(idle==0L)idle=now
        if(now-idle<6500||now-since<9000||retries>=2)return false
        retries++;idle=0;return true
    }
    private fun driveSpace():Long{
        if(Build.VERSION.SDK_INT<30)return -1
        val tree=Uri.parse(Vault98.prefs(ctx).getString("tree",null)?:return -1)
        if(ctx.contentResolver.persistedUriPermissions.none{it.uri==tree&&it.isWritePermission})return -1
        val id=DocumentsContract.getTreeDocumentId(tree).substringBefore(':')
        return ctx.getSystemService(android.os.storage.StorageManager::class.java).storageVolumes.firstOrNull{
            it.isRemovable&&it.uuid?.equals(id,true)==true&&it.state==Environment.MEDIA_MOUNTED
        }?.directory?.usableSpace?:-1
    }
    private val codecs by lazy{MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.filter{it.isEncoder}}
    private val encoders=mutableMapOf<String,Boolean>()
    fun update(mode:CineRig94.Mode?,audio:Boolean,hz:Int,bps:Long,now:Long){
        mode?:return
        val drive=Drive9811.enabled(ctx)
        val id="${mode.key}/$audio/$hz/$drive"
        if(id!=key){key=id;result=Status(drive=drive);checkAt=0}
        if(testing||now<checkAt)return
        checkAt=now+2200;testing=true
        Vault98.io.execute{
            try{
                val free=runCatching{if(drive)driveSpace() else ctx.filesDir.usableSpace}.getOrDefault(-1L)
                val space=free>Engine971.guard(bps)
                val codec=runCatching{encoders.getOrPut("${mode.key}/$hz"){
                    val resolution=androidx.camera.video.QualitySelector.getResolution(mode.info,mode.quality)
                    codecs.any{encoder->runCatching{
                        val caps=encoder.getCapabilitiesForType(mode.mime)
                        val video=checkNotNull(caps.videoCapabilities)
                        val size=resolution!=null&&if(hz>0)video.areSizeAndRateSupported(resolution.width,resolution.height,hz.toDouble())
                            else video.isSizeSupported(resolution.width,resolution.height)
                        size&&(!mode.hdr||caps.profileLevels.any{it.profile==MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10})
                    }.getOrDefault(false)}
                }}.getOrDefault(false)
                val mic=runCatching{
                    val manager=ctx.getSystemService(AudioManager::class.java)
                    when{
                        !audio->"Off by choice"
                        ctx.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED->"Allow microphone"
                        manager.isMicrophoneMute->"System muted"
                        manager.getDevices(AudioManager.GET_DEVICES_INPUTS).isEmpty()->"No input detected"
                        Vault98.prefs(ctx).getString("input98",null)!=null&&Vault98.selected(ctx)<0->"Selected input missing"
                        else->"Input present"
                    }
                }.getOrDefault("Check microphone")
                if(key==id)result=Status(if(codec)"Encoder advertised" else "Check encoder",mic,
                    (if(drive)"Removable" else "Internal")+"   /   "+when{free<0->"Check access";!space->"Low space";else->"Reserve available"},
                    free,codec&&space&&(!audio||mic=="Input present"),drive)
            }finally{testing=false}
        }
    }
    companion object{
        /** Inspect both saved tracks in presentation-time order. No decoding or frame retention. */
        fun scan(c:Context,u:Uri,j:JSONObject):String{
            val ex=MediaExtractor()
            return try{
                ex.setDataSource(c,u,null)
                fun track(type:String)=(0 until ex.trackCount).firstOrNull{ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith(type)==true}
                val video=checkNotNull(track("video/"))
                val audio=track("audio/")
                val fmt=ex.getTrackFormat(video)
                val w=fmt.getInteger(MediaFormat.KEY_WIDTH);val h=fmt.getInteger(MediaFormat.KEY_HEIGHT)
                val rw=j.optInt("requestedWidth971");val rh=j.optInt("requestedHeight971")
                val rate=j.optDouble("fractionalFps",j.optInt("fps").toDouble()).takeIf{it>0}
                    ?:j.optDouble("fileFps",0.0)
                ex.selectTrack(video);audio?.let{ex.selectTrack(it)}
                val sync=Sync104()
                var first=Long.MAX_VALUE;var last=Long.MIN_VALUE;var frames=0;var randomAccess=false
                while(ex.sampleTrackIndex>=0){
                    val t=ex.sampleTime
                    val picture=ex.sampleTrackIndex==video
                    if(picture){
                        frames++;first=min(first,t);last=max(last,t)
                        if(ex.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC!=0)randomAccess=true
                    }
                    sync.sample(picture,t,rate)
                    if(!ex.advance())break
                }
                val duration=runCatching{fmt.getLong(MediaFormat.KEY_DURATION)}.getOrDefault(0)
                val problems=mutableListOf<String>()
                if(frames<2||!randomAccess||duration<=0)problems+="incomplete video track"
                else if(abs(duration-(last-first))>max(350000.0,3e6/max(1.0,rate)))problems+="duration mismatch"
                if(rw>0&&rh>0&&setOf(w,h)!=setOf(rw,rh))problems+="requested ${rw}×$rh"
                if(j.optInt("finalizeError")!=0)problems+="recorder ended with an error"
                if(j.optInt("lostBuffers9712")+j.optInt("captureFailures9712")>0)problems+="camera loss reported"
                if(j.optBoolean("audioIssue104"))problems+="mic status changed"
                if(j.optInt("written34")>0&&j.optInt("written34")!=frames)problems+="writer count differs"
                "$w × $h   /   "+(if(problems.isEmpty())"Track structure checked" else "Check "+problems.joinToString())+
                    "\n"+sync.report(j.optBoolean("audio"))
            }catch(_:Exception){"Container or sample index unreadable. Keep the original and try stream rescue."}
            finally{ex.release()}
        }
    }
}
