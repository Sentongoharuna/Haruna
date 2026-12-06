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

@androidx.annotation.OptIn(UnstableApi::class)
internal data class TimelineStyle(
    val speed: Float = 1f,
    val rotation: Int = 0,
    val mirror: Boolean = false,
    val brightness: Float = 0f,
    val contrast: Float = 0f,
    val muted: Boolean = false,
    val title: String = "",
) {
    fun effects(): List<Effect> = buildList {
        if (rotation != 0 || mirror) add(ScaleAndRotateTransformation.Builder()
            .setRotationDegrees(rotation.toFloat()).setScale(if (mirror) -1f else 1f, 1f).build())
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
            .setEffects(Effects(emptyList(), part.style.effects() + Presentation.createForWidthAndHeight(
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
