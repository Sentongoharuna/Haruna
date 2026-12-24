package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.inspector.frame.FrameExtractor
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@androidx.annotation.OptIn(UnstableApi::class)
internal class ImagingLookPicker(
    context: Context,
    private val clip: Uri,
    private val worker: ExecutorService,
    initialLook: FilmLook,
    initialPosition: Int,
    private val select: (FilmLook) -> Unit,
    private val setPosition: (Int) -> Unit,
    private val showFrame: (Bitmap?) -> Unit,
) : LinearLayout(context) {
    private val theme = DevelopUgandaFivemods8Theme
    private var selected = initialLook
    private var position = initialPosition.coerceIn(0, 1000)
    private val time = label(14f)
    private val detail = label(15f)
    private val seek = SeekBar(context)
    private val images = mutableMapOf<FilmLook, ImageView>()
    private val captions = mutableMapOf<FilmLook, TextView>()
    private val cards = mutableMapOf<FilmLook, LinearLayout>()
    private var frames: Map<FilmLook, Bitmap> = emptyMap()
    private var durationMs = 0L
    private var task: Future<*>? = null
    private var generation = 0
    private var closed = false

    init {
        orientation = VERTICAL
        tag = "lab_looks_picker"
        val row = LinearLayout(context)
        addView(HorizontalScrollView(context).apply { isHorizontalScrollBarEnabled = false; addView(row) })
        for (look in FilmLook.entries) {
            val tile = LinearLayout(context).apply {
                tag = "look_card_" + look.name
                orientation = VERTICAL
                isFocusable = true
                setPadding(dp(4), dp(4), dp(4), dp(3))
                setOnClickListener {
                    if (frames.isNotEmpty()) {
                        selected = look
                        select(look)
                        refreshSelection()
                        showFrame(frames[look])
                    }
                }
            }
            val thumbnail = ImageView(context).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                setBackgroundColor(android.graphics.Color.BLACK)
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                tag = "look_frame_" + look.name
            }
            val caption = label(13f).apply {
                gravity = Gravity.CENTER
                minHeight = dp(32)
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }
            tile.addView(thumbnail, LayoutParams(-1, dp(78)))
            tile.addView(caption, LayoutParams(-1, -2))
            row.addView(tile, LayoutParams(dp(126), -2).apply { marginEnd = dp(7) })
            images[look] = thumbnail; captions[look] = caption; cards[look] = tile
        }
        detail.tag = "look_description"
        detail.accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        detail.setPadding(0, dp(9), 0, dp(5))
        addView(detail)
        time.tag = "look_time"
        addView(time)
        seek.tag = "look_scrubber"
        seek.contentDescription = "Choose comparison frame"
        seek.max = 1000
        seek.progress = position
        seek.minimumHeight = dp(48)
        seek.requires953("A playable clip with a known duration is required.").isEnabled = false
        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            var dragging = false
            override fun onStartTrackingTouch(bar: SeekBar) { dragging = true }
            override fun onProgressChanged(bar: SeekBar, progress: Int, fromUser: Boolean) {
                if (!fromUser) return
                time.text = "Move to " + stamp(targetMs(durationMs, progress))
                if (!dragging) moveTo(progress)
            }
            override fun onStopTrackingTouch(bar: SeekBar) { dragging = false; moveTo(bar.progress) }
        })
        addView(seek)
        refreshSelection()
    }

    private fun dp(value: Int) = (resources.displayMetrics.density * value).roundToInt()
    private fun label(size: Float) = TextView(context).apply { textSize = size; setTextColor(theme.content) }
    private fun refreshSelection() {
        for ((look, card) in cards) {
            val active = look == selected
            card.isSelected = active
            card.requires953("Wait for the sample frame for this look.").isEnabled = frames.containsKey(look)
            card.contentDescription = look.title + if (active) ", selected" else ""
            card.background = GradientDrawable().apply {
                cornerRadius = dp(8).toFloat(); setColor(theme.surfaceRaised)
                setStroke(dp(if (active) 2 else 1), if (active) theme.accent else theme.outline)
            }
            captions.getValue(look).apply {
                text = (if (active) "✓ " else "") + look.title
                setTypeface(Typeface.DEFAULT, if (active) Typeface.BOLD else Typeface.NORMAL)
            }
        }
        detail.text = selected.title + " · " + selected.description
    }

    private fun stamp(ms: Long) = String.format(Locale.US, "%d:%02d.%03d", ms / 60000, ms / 1000 % 60, ms % 1000)
    private fun targetMs(duration: Long, fraction: Int) = ((duration - 1).coerceAtLeast(0) * (fraction / 1000.0)).roundToLong()

    private fun moveTo(progress: Int) {
        position = progress
        setPosition(position)
        load()
    }

    fun load() {
        val ticket = ++generation
        task?.cancel(true)
        val fraction = position
        frames = emptyMap()
        images.values.forEach { it.setImageDrawable(null) }
        refreshSelection()
        showFrame(null)
        time.text = "Loading comparison frame…"
        task = worker.submit {
            try {
                val reader = MediaMetadataRetriever()
                val metadata = try {
                    reader.setDataSource(context, clip)
                    fun number(key: Int) = reader.extractMetadata(key)?.toLongOrNull() ?: 0L
                    val duration = number(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    val width = number(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                    val height = number(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                    val rotation = number(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                    require(duration > 0 && width > 0 && height > 0) { "Choose a readable video clip." }
                    val displayHeight = if (rotation % 180L == 0L) height else width
                    val previewHeight = (displayHeight * minOf(1.0, 720.0 / maxOf(width, height))).roundToInt().coerceAtLeast(1)
                    duration to previewHeight
                } finally { reader.release() }
                val frame = FrameExtractor.Builder(context, MediaItem.fromUri(clip))
                    .setSeekParameters(SeekParameters.EXACT)
                    .setEffects(listOf(Presentation.createForHeight(metadata.second)))
                    .setExtractHdrFrames(false).build().use { extractor ->
                        extractor.getFrame(targetMs(metadata.first, fraction)).get(30, TimeUnit.SECONDS)
                    }
                val comparison = FilmLook.entries.associateWith { it.preview(frame.bitmap) }
                post {
                    if (!closed && ticket == generation) {
                        frames = comparison
                        durationMs = metadata.first
                        for ((look, bitmap) in comparison) images.getValue(look).setImageBitmap(bitmap)
                        seek.requires953("A playable clip with a known duration is required.").isEnabled = durationMs > 1
                        time.text = "Comparison frame  " + stamp(frame.presentationTimeMs.coerceAtLeast(0)) + " / " + stamp(durationMs)
                        refreshSelection()
                        showFrame(frames.getValue(selected))
                    }
                }
            } catch (e: InterruptedException) {
                Thread.currentThread().interrupt()
            } catch (e: Exception) {
                post {
                    if (!closed && generation == ticket) time.text = "Couldn’t read this frame. Choose another frame or clip."
                }
            }
        }
    }

    fun close() {
        closed = true
        generation++
        task?.cancel(true)
        frames = emptyMap()
    }
}
