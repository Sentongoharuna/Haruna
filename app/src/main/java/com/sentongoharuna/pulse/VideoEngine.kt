package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.hardware.camera2.CameraCharacteristics as C
import android.hardware.camera2.CaptureRequest as R
import android.hardware.camera2.params.DynamicRangeProfiles
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaFormat
import android.os.Build
import android.util.Size
import androidx.camera.camera2.interop.*
import androidx.camera.core.CameraInfo
import androidx.camera.core.DynamicRange
import androidx.camera.core.Preview
import androidx.camera.core.SessionConfig
import androidx.camera.video.*
import java.util.concurrent.Executors

internal data class MoviePlan(
    val on:Boolean=false, val rate:Int=1, val fps:Int=0, val range:Int=0, val steady:Int=0,
    val codec:Int=0, val input:Int=-1, val clean:Boolean=true, val monitor:Boolean=true,
    val dials:Boolean=true, val continuous:Boolean=true, val audio:Int=1, val priority:Int=0
) {
    companion object {
        val priorities=listOf("4K first","HDR first","FPS first")
        val rates=listOf("Efficient","High","Maximum")
        val speeds=listOf("Auto","24","30","60")
        val ranges=listOf("Auto","SDR","HLG10")
        val stabs=listOf("Auto","Off","Optical","Electronic","Coordinated")
        val codecs=listOf("HEVC first","H.264")
        val aac=listOf("128","192","256")
        fun read(c:Context,p:DevelopUgandaCameraPage):MoviePlan {
            val values=WorkflowSetup.prefs(c).getString("master3."+p.name+ModeManager.suffix(c),null)?.split(",")?.mapNotNull {it.toIntOrNull()} ?: return MoviePlan(on=ModeManager.explicit(c)?.pro==true)
            if(values.size !in 12..13)return MoviePlan()
            return MoviePlan(values[0]==1,values[1].coerceIn(0,2),values[2].coerceIn(0,3),values[3].coerceIn(0,2),
                values[4].coerceIn(0,4),values[5].coerceIn(0,1),values[6],values[7]==1,values[8]==1,values[9]==1,values[10]==1,values[11].coerceIn(0,2),values.getOrNull(12)?.coerceIn(0,2) ?: 0)
        }
    }
    fun save(c:Context,p:DevelopUgandaCameraPage){
        fun bit(b:Boolean)=if(b)1 else 0
        WorkflowSetup.prefs(c).edit().putString("master3."+p.name+ModeManager.suffix(c),listOf(bit(on),rate,fps,range,steady,codec,input,bit(clean),bit(monitor),bit(dials),bit(continuous),audio,priority).joinToString(",")).apply()
    }
}

internal data class MasterFormat(val quality:Quality,val size:Size,val hz:Int,val hdr:Boolean,val mime:String,
    val bitrate:Int,val stab:Int,val lens:String,val oisKey:Boolean,val eisKey:Boolean){
    val range get()=if(hdr)DynamicRange.HLG_10_BIT else DynamicRange.SDR
    val text get()=size.toString()+" · "+(if(hz>0)""+hz+" fps" else "Auto fps")+" · "+(if(hdr)"HLG10" else "SDR")+
        "\n"+(if(mime==MediaFormat.MIMETYPE_VIDEO_HEVC)"HEVC" else "H.264")+" · "+Footage.rate(bitrate)+" · "+MoviePlan.stabs[stab]
    fun applyStab(b:CaptureRequestOptions.Builder){
        if(stab==0)return
        if(oisKey && stab!=4)b.setCaptureRequestOption(R.LENS_OPTICAL_STABILIZATION_MODE,if(stab==2)R.LENS_OPTICAL_STABILIZATION_MODE_ON else R.LENS_OPTICAL_STABILIZATION_MODE_OFF)
        if(eisKey)b.setCaptureRequestOption(R.CONTROL_VIDEO_STABILIZATION_MODE,when(stab){
            3->R.CONTROL_VIDEO_STABILIZATION_MODE_ON
            4->R.CONTROL_VIDEO_STABILIZATION_MODE_PREVIEW_STABILIZATION
            else->R.CONTROL_VIDEO_STABILIZATION_MODE_OFF
        })
    }
}

/** A profile is a request until measured in the actual CLEAN file. */
@OptIn(ExperimentalCamera2Interop::class,ExperimentalMimeTypeApi::class,ExperimentalAudioApi::class)
internal object VideoEngine {
    private val worker=Executors.newSingleThreadExecutor()
    private val encoders by lazy { MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.filter {it.isEncoder} }
    private const val HEVC=MediaFormat.MIMETYPE_VIDEO_HEVC
    private const val AVC=MediaFormat.MIMETYPE_VIDEO_AVC
    fun bitrate(lines:Int,hz:Int,tier:Int,min:Int,max:Int):Int {
        val high=when {
            lines>=4320 -> if(hz>40)260 else 160
            lines>=2160 -> if(hz>40)110 else 76
            lines>=1440 -> if(hz>40)64 else 46
            lines>=1080 -> if(hz>40)42 else 28
            else -> if(hz>40)21 else 13
        }
        return when(tier){0->high*600000;2->max;else->high*1000000}.coerceIn(min,max)
    }
    fun supports(l:LensReport?,mode:Int):Boolean {
        val c=l?.characteristics ?: return mode<2
        return when(mode){
            2->c[C.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION]?.contains(R.LENS_OPTICAL_STABILIZATION_MODE_ON)==true
            3->c[C.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES]?.contains(R.CONTROL_VIDEO_STABILIZATION_MODE_ON)==true
            4->Build.VERSION.SDK_INT>=33 && c[C.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES]?.contains(R.CONTROL_VIDEO_STABILIZATION_MODE_PREVIEW_STABILIZATION)==true
            else->true
        }
    }
    fun canHdr(l:LensReport?)=Build.VERSION.SDK_INT>=33 && l?.tenBitCandidate(DynamicRangeProfiles.HLG10)==true
    fun configure(app:Context,b:Recorder.Builder,plan:MoviePlan,format:MasterFormat?,timing:DuMicInput.Timing):DuMicInput.Route? {
        if(!plan.on)return null
        format?.let {b.setVideoMimeType(it.mime)}
        if(MediaFormat.MIMETYPE_AUDIO_AAC in Recorder.getSupportedAudioMimeTypes())b.setAudioMimeType(MediaFormat.MIMETYPE_AUDIO_AAC)
        b.setTargetAudioEncodingBitRate(MoviePlan.aac[plan.audio].toInt()*1000)
        b.setRequiredFreeStorageBytes(Engine971.guard(format?.bitrate?.toLong()?:0L))
        return DuMicInput.attach(b,app,plan.input,timing)
    }
    internal fun ceiling(size:Size,hz:Int,mime:String,hdr:Boolean):android.util.Range<Int>?{
        for(info in encoders){
            if(info.supportedTypes.none {it.equals(mime,true)})continue
            val rates=runCatching {
                val caps=info.getCapabilitiesForType(mime)
                if(hdr && caps.profileLevels.none { it.profile==MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10 })return@runCatching null
                val vc=caps.videoCapabilities ?: return@runCatching null
                if(!vc.areSizeAndRateSupported(size.width,size.height,hz.toDouble()))return@runCatching null
                vc.bitrateRange
            }.getOrNull()
            if(rates!=null)return rates
        }
        return null
    }
    fun resolve(info:CameraInfo,plan:MoviePlan,preferred:Quality?,explicitHz:Int?,finder:FinderPlan,lens:LensReport?,hold30:Boolean=false,efficient:Boolean=false):MasterFormat? {
        val cc=lens?.characteristics ?: return null
        val hdr=plan.range!=1 && plan.codec==0 && canHdr(lens)
        val options=mutableListOf<MasterFormat>()
        val requested=explicitHz ?: MoviePlan.speeds[plan.fps].toIntOrNull()
        val qualities=listOfNotNull(preferred,Quality.UHD,Quality.QHD,Quality.FHD,Quality.HD,Quality.SD).distinct()
        val keys=cc.availableCaptureRequestKeys.orEmpty()
        val available=Recorder.getSupportedVideoMimeTypes()
        val stab=when {
            plan.steady>0 && supports(lens,plan.steady)->plan.steady
            supports(lens,4)->4
            supports(lens,2)->2
            supports(lens,3)->3
            else->1
        }
        for(mime in (if(plan.codec==1)listOf(AVC) else listOf(HEVC,AVC))){
            if(mime !in available)continue
            val caps=runCatching {Recorder.getVideoCapabilities(info,mime)}.getOrNull() ?: continue
            for(ten in if(hdr && mime==HEVC)listOf(true,false) else listOf(false)){
                val range=if(ten)DynamicRange.HLG_10_BIT else DynamicRange.SDR
                if(range !in caps.supportedDynamicRanges)continue
                val candidates=caps.getSupportedQualities(range)
                for(q in qualities.filter {it in candidates}) {
                    val size=QualitySelector.getResolution(info,q) ?: continue
                    val duration=lens.recordDurationsNs?.get(size)
                    val rates=runCatching {
                        val b=Recorder.Builder().setVideoMimeType(mime).setQualitySelector(QualitySelector.from(q))
                        val capture=VideoCapture.Builder(b.build()).setDynamicRange(range).build()
                        val session=SessionConfig.Builder(finder.configure(Preview.Builder(),false).build(),capture).build()
                        info.getSupportedFrameRateRanges(session)
                    }.getOrNull() ?: continue
                    val fixed=rates.filter {it.lower==it.upper}.map {it.upper}.toSet()
                    val picks=(listOfNotNull(requested,60,30,24)+fixed.sortedDescending()).distinct()
                    for(rate in picks){
                        if(rate !in 1..60 || rate !in fixed || (duration!=null && rate*duration>1_010_000_000L))continue
                        if(lens.regularFps?.none {rate in it.lower..it.upper}==true)continue
                        val limit=ceiling(size,rate,mime,ten) ?: continue
                        val high=bitrate(minOf(size.width,size.height),rate,plan.rate,limit.lower,limit.upper)
                        val bits=limit.clamp(Indoor46.budget(high,efficient && plan.rate==1,mime,ten))
                        options.add(MasterFormat(q,size,rate,ten,mime,bits,stab,lens.id,R.LENS_OPTICAL_STABILIZATION_MODE in keys,R.CONTROL_VIDEO_STABILIZATION_MODE in keys))
                        break
                    }
                    if(options.lastOrNull()?.let{it.quality==q && it.mime==mime && it.hdr==ten && (if(requested!=null)requested==it.hz else plan.priority!=2 || it.hz==60)}==true)break
                }
            }
        }
        return choose(options,plan,preferred,requested,hold30)
    }
    fun rate44(format:MasterFormat,mbps:Int):MasterFormat {
        if(mbps<=0)return format
        val range=ceiling(format.size,format.hz,format.mime,format.hdr) ?:return format
        return format.copy(bitrate=range.clamp(mbps.coerceIn(8,150)*1000000))
    }
    fun choose(options:List<MasterFormat>,plan:MoviePlan,preferred:Quality?,requested:Int?,hold30:Boolean=false):MasterFormat? {
        // Preserve an explicit HLG preference when no HLG 30 profile exists.
        val compatible=if(plan.range==2 && options.any{it.hdr})options.filter{it.hdr} else options
        val choices=if(hold30 && requested==30)compatible.filter{it.hz==30}.ifEmpty{options} else options
        return choices.maxWithOrNull(compareBy<MasterFormat>(
            {plan.priority==1 && plan.range!=1 && it.hdr},
            {plan.priority==2 && (if(requested==null)it.hz==60 else it.hz==requested)},
            {it.quality==preferred},
            {(plan.range==2 || (plan.range==0 && plan.priority==1)) && it.hdr},
            {it.hz==requested},{if(plan.priority==2)it.hz else 0},
            {it.size.width.toLong()*it.size.height},{it.hz},{it.hdr},{it.mime==HEVC}))
    }
    /** Prepare supported combinations off the UI thread. Session binding still happens on main. */
    fun compute(host:Activity,info:CameraInfo,plan:MoviePlan,q:Quality?,hz:Int?,finder:FinderPlan,mbps44:Int=0,hold30:Boolean=false,efficient:Boolean=false,done:(MasterFormat?)->Unit){
        val app=host.applicationContext
        worker.execute {
            val selected=runCatching {
                val id=Camera2CameraInfo.from(info).cameraId
                val lens=(CameraDeviceProbe.latest ?: CameraDeviceProbe.scan(app)).lens(id)
                resolve(info,plan,q,hz,finder,lens,hold30,efficient)?.let{rate44(it,mbps44)}
            }.onFailure { android.util.Log.w("DU_Video","Video combination unavailable",it) }.getOrNull()
            host.runOnUiThread {if(!host.isFinishing && !host.isDestroyed)done(selected)}
        }
    }
}
