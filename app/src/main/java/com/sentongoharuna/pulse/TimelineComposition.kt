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

internal data class MotionKey(val ms: Long, val zoom: Float, val x: Float, val y: Float)

internal fun motionAt(keys: List<MotionKey>, ms: Long): MotionKey {
    val end = keys.indexOfFirst { it.ms >= ms }
    if (end < 0) return keys.last()
    if (end == 0) return keys.first()
    val a = keys[end - 1]
    val b = keys[end]
    val t = (ms - a.ms).toFloat() / (b.ms - a.ms)
    return MotionKey(ms, a.zoom + t * (b.zoom - a.zoom), a.x + t * (b.x - a.x), a.y + t * (b.y - a.y))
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
) {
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
        if (keys.isNotEmpty()) add(androidx.media3.effect.MatrixTransformation { timeUs ->
            val key = motionAt(keys, startMs + timeUs / 1000)
            android.graphics.Matrix().apply { setScale(key.zoom, key.zoom); postTranslate(key.x, key.y) }
        })
        if (brightness != 0f) add(Brightness(brightness))
        if (contrast != 0f) add(Contrast(contrast))
        if (title.isNotBlank()) {
            val text = SpannableString(title.chunked(30).joinToString("\n")).apply {
                setSpan(ForegroundColorSpan(Color.WHITE), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                setSpan(BackgroundColorSpan(0xB0000000.toInt()), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                setSpan(AbsoluteSizeSpan(30), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            add(OverlayEffect(listOf(TextOverlay.createStaticTextOverlay(text, StaticOverlaySettings.Builder()
                .setBackgroundFrameAnchor(0f, -0.80f).setOverlayFrameAnchor(0f, -1f).build()))))
        }
    }
}

internal data class TimelinePart(val uri: Uri, val start: Long, val end: Long, val style: TimelineStyle)

@androidx.annotation.OptIn(UnstableApi::class)
internal fun timelineComposition(parts: List<TimelinePart>, width: Int, height: Int, music: Uri?): Composition {
    require(parts.isNotEmpty())
    val picture = parts.map { part ->
        require(part.start >= 0 && part.end > part.start && part.style.speed > 0)
        val media = MediaItem.Builder().setUri(part.uri).setClippingConfiguration(MediaItem.ClippingConfiguration.Builder()
            .setStartPositionMs(part.start).setEndPositionMs(part.end).build()).build()
        EditedMediaItem.Builder(media).setRemoveAudio(part.style.muted)
            .setSpeed(object : SpeedProvider {
                override fun getSpeed(timeUs: Long) = part.style.speed
                override fun getNextSpeedChangeTimeUs(timeUs: Long): Long = C.TIME_UNSET
            })
            .setEffects(Effects(emptyList(), part.style.effects(part.start) + Presentation.createForWidthAndHeight(
                width, height, Presentation.LAYOUT_SCALE_TO_FIT))).build()
    }
    val sequences = mutableListOf(if (parts.all { it.style.muted }) EditedMediaItemSequence.withVideoFrom(picture)
        else EditedMediaItemSequence.withAudioAndVideoFrom(picture))
    if (music != null) {
        val duration = ceil(parts.sumOf { (it.end - it.start) / it.style.speed.toDouble() }).toLong()
        val audio = MediaItem.Builder().setUri(music).setClippingConfiguration(
            MediaItem.ClippingConfiguration.Builder().setEndPositionMs(duration).build()).build()
        sequences.add(EditedMediaItemSequence.withAudioFrom(listOf(EditedMediaItem.Builder(audio).setRemoveVideo(true).build())))
    }
    return Composition.Builder(sequences).build()
}
