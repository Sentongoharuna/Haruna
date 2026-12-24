package com.sentongoharuna.pulse

import android.graphics.Color
import android.net.Uri
import android.text.SpannableString
import android.text.Spanned
import android.text.style.AbsoluteSizeSpan
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import androidx.media3.common.C
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.audio.SpeedProvider
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Brightness
import androidx.media3.effect.Contrast
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.effect.StaticOverlaySettings
import androidx.media3.effect.TextOverlay
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import kotlin.math.ceil

internal data class MotionKey(val ms: Long, val zoom: Float, val x: Float, val y: Float,
    val angle: Float = 0f, val titleX: Float = 0f, val titleY: Float = -.8f, val gain: Float = 1f,
    val easeStart: Float = 1f/3, val easeEnd: Float = 2f/3)

internal fun curveProgress(t: Float, first: Float, second: Float): Float {
    val u = 1f-t
    return 3*u*u*t*first + 3*u*t*t*second + t*t*t
}

internal fun motionAt(keys: List<MotionKey>, ms: Long): MotionKey {
    val end = keys.indexOfFirst { it.ms >= ms }
    if (end < 0) return keys.last()
    if (end == 0) return keys.first()
    val a = keys[end - 1]
    val b = keys[end]
    val t = curveProgress((ms - a.ms).toFloat() / (b.ms - a.ms), a.easeStart, a.easeEnd)
    fun mix(from: Float,to: Float) = from+t*(to-from)
    return MotionKey(ms, a.zoom + t * (b.zoom - a.zoom), a.x + t * (b.x - a.x), mix(a.y,b.y),mix(a.angle,b.angle),mix(a.titleX,b.titleX),mix(a.titleY,b.titleY),mix(a.gain,b.gain), a.easeStart,a.easeEnd)
}

@androidx.annotation.OptIn(UnstableApi::class)
internal data class TimelineStyle(
    val speed: Float = 1f,
    val rotation: Int = 0,
    val mirror: Boolean = false,
    val brightness: Float = 0f,
    val contrast: Float = 0f,
    val muted: Boolean = false,
    val title: String = "",
    val filter: String = "Original",
    val strength: Int = 100,
    val keys: List<MotionKey> = emptyList(),
    val photo: Boolean = false,
    val cutaway: String = "",
    val cutawayOrigin: Long = 0,
    val group: String = "",
    val canvas: CanvasEdit = CanvasEdit(),
    val curve: List<Pair<Long,Float>> = emptyList(),
    val grade: Grade = Grade(),
    val layers: List<TimelineLayer> = emptyList(),
    val shotEffect:Int=0, val effectAmount:Int=70, val subtitles:String="",val captionPreset:String="Standard",val followFile:String="",val followMode:Int=1,
    val sound: ClipSound = ClipSound(),
) {
    fun gainAt(ms: Long) = sound.gain(ms) * (if (keys.isEmpty()) 1f else motionAt(keys,ms).gain)

    fun audioEffects(start: Long): List<androidx.media3.common.audio.AudioProcessor> {
        if (sound.volume == 100 && sound.fadeIn == 0L && sound.fadeOut == 0L && keys.none { it.gain != 1f }) return emptyList()
        return listOf(androidx.media3.common.audio.GainProcessor(object : androidx.media3.common.audio.GainProcessor.GainProvider {
            private var lastMs = Long.MIN_VALUE
            private var lastGain = 1f
            override fun getGainFactorAtSamplePosition(samplePosition: Long, sampleRate: Int): Float {
                val ms = start + samplePosition*1000/sampleRate
                if (ms != lastMs) { lastGain=gainAt(ms); lastMs=ms }
                return lastGain
            }
            override fun isUnityUntil(samplePosition: Long, sampleRate: Int): Long =
                if (getGainFactorAtSamplePosition(samplePosition,sampleRate) == 1f) samplePosition + 1 else C.TIME_UNSET
        }))
    }

    fun rateAt(ms: Long): Float {
        if (curve.isEmpty()) return speed
        val i = curve.indexOfFirst { it.first >= ms }
        if (i < 0) return curve.last().second
        if (i == 0) return curve.first().second
        val (a, v) = curve[i-1]
        val (b, w) = curve[i]
        val t = ((ms-a).toFloat()/(b-a)).coerceIn(0f,1f)
        return v + (w-v)*t*t*(3-2*t)
    }

    fun provider(start: Long, end: Long) = object : SpeedProvider {
        override fun getSpeed(timeUs: Long) = rateAt(start + (timeUs/40000)*40)
        override fun getNextSpeedChangeTimeUs(timeUs: Long): Long {
            if (curve.isEmpty()) return C.TIME_UNSET
            val next = (timeUs/40000+1)*40000
            return if (next < (end-start)*1000) next else C.TIME_UNSET
        }
    }

    fun editedDuration(start: Long, end: Long): Double {
        if (curve.isEmpty()) return (end-start)/speed.toDouble()
        var length = 0.0
        var at = start
        while (at < end) {
            val step = minOf(40L,end-at)
            length += step/rateAt(at).toDouble()
            at += step
        }
        return length
    }

    fun framedEffects(width: Int, height: Int, fill: Boolean, start: Long = 0, exporting: Boolean = false): List<Effect> {
        val geometry = if (canvas != CanvasEdit()) TimelineCanvas(width,height,fill,this,start)
            else Presentation.createForWidthAndHeight(width,height,if (fill) Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP else Presentation.LAYOUT_SCALE_TO_FIT)
        val cues = if (subtitles.isBlank()) emptyList() else DevelopUgandaCaptionReview.parseSrt(subtitles)
        val captionEffect = if (cues.isEmpty()) emptyList() else listOf(OverlayEffect(listOf(
            DevelopUgandaReviewedCaptionOverlay(cues.map { it.copy(startMs=it.startMs-start,endMs=it.endMs-start) },captionPreset)
        )))
        val tracked = if (followFile.isNotEmpty() && java.io.File(followFile).isFile) listOf(FollowEffect(followFile,followMode,start,exporting)) else emptyList()
        return tracked + effects(start) + geometry + (if(shotEffect in 1..3 && effectAmount>0) listOf(ShotEffect(shotEffect,effectAmount)) else emptyList()) + layers.map { CompositeLayer(it,start,exporting) } + captionEffect
    }
    fun effects(startMs: Long = 0): List<Effect> = buildList {
        if (rotation != 0 || mirror) add(ScaleAndRotateTransformation.Builder()
            .setRotationDegrees(rotation.toFloat()).setScale(if (mirror) -1f else 1f, 1f).build())
        val mix = strength.coerceIn(0, 100) / 100f
        fun tint(r: Float, g: Float, b: Float) = androidx.media3.effect.RgbAdjustment.Builder()
            .setRedScale(1f + mix * r).setGreenScale(1f + mix * g).setBlueScale(1f + mix * b).build()
        when (filter) {
            "Warm" -> add(tint(.16f, .02f, -.16f))
            "Cool" -> add(tint(-.14f, .01f, .16f))
            "Monochrome" -> add(androidx.media3.effect.HslAdjustment.Builder().adjustSaturation(-100f * mix).build())
            "Vivid" -> add(androidx.media3.effect.HslAdjustment.Builder().adjustSaturation(38f * mix).build())
        }
        if (grade.squeeze>1f) add(ScaleAndRotateTransformation.Builder().setScale(grade.squeeze,1f).build())
        if (grade != Grade()) add(grade.effect())
        if (keys.isNotEmpty()) add(object : androidx.media3.effect.MatrixTransformation {
            private var aspect = 1f
            override fun configure(inputWidth: Int,inputHeight: Int): androidx.media3.common.util.Size {
                aspect = inputWidth.toFloat()/inputHeight
                return androidx.media3.common.util.Size(inputWidth,inputHeight)
            }
            override fun getMatrix(presentationTimeUs: Long): android.graphics.Matrix {
                val key = motionAt(keys,startMs+presentationTimeUs/1000)
                return android.graphics.Matrix().apply {
                    setScale(aspect*key.zoom,key.zoom)
                    postRotate(key.angle)
                    postScale(1f/aspect,1f)
                    postTranslate(key.x,key.y)
                }
            }
        })
        if (brightness != 0f) add(Brightness(brightness))
        if (contrast != 0f) add(Contrast(contrast))
        if (title.isNotBlank()) {
            val text = SpannableString(title.chunked(30).joinToString("\n")).apply {
                setSpan(ForegroundColorSpan(Color.WHITE), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                setSpan(BackgroundColorSpan(0xB0000000.toInt()), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                setSpan(AbsoluteSizeSpan(30), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            add(OverlayEffect(listOf(object : TextOverlay() {
                override fun getText(presentationTimeUs: Long) = text
                override fun getOverlaySettings(presentationTimeUs: Long): StaticOverlaySettings {
                    val key = if(keys.isEmpty()) null else motionAt(keys,startMs+presentationTimeUs/1000)
                    return StaticOverlaySettings.Builder().setBackgroundFrameAnchor(key?.titleX ?: 0f,key?.titleY ?: -.8f)
                        .setOverlayFrameAnchor(0f,-1f).build()
                }
            })))
        }
    }
}

internal data class TimelinePart(val uri: Uri, val start: Long, val end: Long, val style: TimelineStyle)

@androidx.annotation.OptIn(UnstableApi::class)
internal fun timelineComposition(parts: List<TimelinePart>, width: Int, height: Int, music: Uri?, fill: Boolean = false): Composition {
    require(parts.isNotEmpty())
    val separateSound = parts.any { it.style.cutaway.isNotEmpty() }
    val picture = parts.map { part ->
        require(part.start >= 0 && part.end > part.start && part.style.speed > 0)
        val layer = part.style.cutaway.isNotEmpty()
        val builder = MediaItem.Builder().setUri(if (layer) Uri.parse(part.style.cutaway) else part.uri)
        if (part.style.photo && !layer) builder.setImageDurationMs(part.end - part.start)
        else {
            val offset = if (layer) part.style.cutawayOrigin else 0L
            builder.setClippingConfiguration(MediaItem.ClippingConfiguration.Builder()
                .setStartPositionMs(part.start - offset).setEndPositionMs(part.end - offset).build())
        }
        EditedMediaItem.Builder(builder.build()).setFrameRate(30)
            .setRemoveAudio(part.style.muted || separateSound || part.style.photo)
            .setSpeed(part.style.provider(part.start,part.end))
            .setEffects(Effects(part.style.audioEffects(part.start), part.style.framedEffects(width,height,fill,part.start,exporting=true))).build()
    }
    val sequences = mutableListOf(if (separateSound || parts.all { it.style.muted || it.style.photo }) EditedMediaItemSequence.withVideoFrom(picture)
        else EditedMediaItemSequence.withAudioAndVideoFrom(picture))
    if (separateSound && parts.any { !it.style.photo && !it.style.muted }) {
        val audioTrack = EditedMediaItemSequence.Builder(setOf(C.TRACK_TYPE_AUDIO))
        for (part in parts) {
            if (part.style.photo || part.style.muted) {
                audioTrack.addGap((part.style.editedDuration(part.start,part.end)*1000).toLong())
            } else {
                val source = MediaItem.Builder().setUri(part.uri).setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder().setStartPositionMs(part.start).setEndPositionMs(part.end).build()).build()
                audioTrack.addItem(EditedMediaItem.Builder(source).setRemoveVideo(true).setSpeed(part.style.provider(part.start,part.end))
                    .setEffects(Effects(part.style.audioEffects(part.start),emptyList())).build())
            }
        }
        sequences.add(audioTrack.build())
    }
    if (music != null) {
        val duration = ceil(parts.sumOf { it.style.editedDuration(it.start,it.end) }).toLong()
        val audio = MediaItem.Builder().setUri(music).setClippingConfiguration(
            MediaItem.ClippingConfiguration.Builder().setEndPositionMs(duration).build()).build()
        sequences.add(EditedMediaItemSequence.withAudioFrom(listOf(EditedMediaItem.Builder(audio).setRemoveVideo(true).build())))
    }
    return Composition.Builder(sequences).build()
}
