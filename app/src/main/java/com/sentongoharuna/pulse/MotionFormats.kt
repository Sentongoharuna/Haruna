package com.sentongoharuna.pulse

import android.hardware.camera2.CameraCharacteristics as C
import android.media.MediaCodecList
import android.media.MediaFormat
import android.media.MediaRecorder
import android.util.Range
import android.util.Size

/** A constrained session requires a fixed, advertised pair for simultaneous recording and preview. */
internal data class MotionFormat(val lens:LensReport,val size:Size,val rate:Range<Int>,val mime:String,val bits:Int){
    val encoder get()=if(mime==MediaFormat.MIMETYPE_VIDEO_HEVC)MediaRecorder.VideoEncoder.HEVC else MediaRecorder.VideoEncoder.H264
    val codec get()=if(encoder==MediaRecorder.VideoEncoder.HEVC)"HEVC" else "H.264"
    val summary get()=size.toString()+"  ·  "+rate.upper+" fps  ·  "+codec
}
internal object MotionFormats {
    val factors=listOf(2,3,4,6,8,10,12,16,20,24,30,40)
    const val playback=30
    private val codecs by lazy { MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.filter {it.isEncoder} }
    fun highPairs(lens:LensReport):List<Pair<Size,Range<Int>>> {
        if(!lens.publicId)return emptyList()
        return lens.fast.orEmpty().flatMap { (size,ranges) ->
            ranges.orEmpty().filter {it.lower==it.upper && it.upper>=100 && lens.fastCandidate(size,it.upper)}.map {size to it}
        }.sortedWith(compareByDescending<Pair<Size,Range<Int>>>{it.second.upper}.thenByDescending{it.first.width.toLong()*it.first.height})
    }
    fun normalPairs(lens:LensReport):List<Pair<Size,Range<Int>>> {
        if(!lens.publicId)return emptyList()
        val rate=lens.regularFps.orEmpty().filter {it.upper==playback}.maxByOrNull{it.lower} ?:return emptyList()
        return lens.recordDurationsNs.orEmpty().filterValues {it==null || it<=1_010_000_000L/playback}
            .keys.sortedByDescending {it.width.toLong()*it.height}.map {it to rate}
    }
    fun available(l:LensReport,mode:ShootMode):Boolean = when(mode){
        ShootMode.SLOW->highPairs(l).isNotEmpty()
        ShootMode.LAPSE->normalPairs(l).isNotEmpty()
        else->l.publicId && if(mode.still)!l.formats["JPEG"]?.sizes.isNullOrEmpty() else !l.recordDurationsNs.isNullOrEmpty()
    }
    // Called on the camera handler. Validate throughput at capture speed, not just at playback speed.
    fun choices(lens:LensReport,slow:Boolean):List<MotionFormat>{
        val pairs=if(slow)highPairs(lens) else normalPairs(lens)
        val choices=mutableListOf<MotionFormat>()
        for((size,rate) in pairs){
            for(mime in listOf(MediaFormat.MIMETYPE_VIDEO_HEVC,MediaFormat.MIMETYPE_VIDEO_AVC)){
                val range=codecs.firstNotNullOfOrNull { info ->
                    runCatching {
                        val v=info.getCapabilitiesForType(mime).videoCapabilities ?:return@runCatching null
                        if(v.areSizeAndRateSupported(size.width,size.height,rate.upper.toDouble()))v.bitrateRange else null
                    }.getOrNull()
                } ?:continue
                val bits=VideoEngine.bitrate(minOf(size.width,size.height),if(slow)rate.upper else playback,1,range.lower,range.upper)
                choices.add(MotionFormat(lens,size,rate,mime,bits))
            }
        }
        return choices
    }
    fun defaultLens(inventory:CameraInventory,mode:ShootMode,preferred:String?):LensReport? =
        inventory.lenses.filter {available(it,mode)}.maxWithOrNull(compareBy<LensReport>(
            {it.id==preferred},{it.characteristics?.get(C.LENS_FACING)==C.LENS_FACING_BACK},
            {if(mode==ShootMode.SLOW)it.topFast ?: 0 else 0},{it.recordDurationsNs?.keys?.maxOfOrNull {s->s.width.toLong()*s.height} ?:0L}))
}
