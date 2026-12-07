package com.sentongoharuna.pulse

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import org.json.JSONArray
import java.util.Locale
import kotlin.math.roundToInt

/** Envelope points are on the original source clock, so a split preserves the mix at the cut. */
internal data class ClipSound(
    val volume: Int = 100, val start: Long = 0, val end: Long = 0,
    val fadeIn: Long = 0, val fadeOut: Long = 0,
) {
    fun gain(ms: Long): Float {
        val up = if (fadeIn > 0) ((ms - start).toFloat() / fadeIn).coerceIn(0f, 1f) else 1f
        val down = if (fadeOut > 0) ((end - ms).toFloat() / fadeOut).coerceIn(0f, 1f) else 1f
        return volume / 100f * minOf(up, down)
    }
    fun json() = JSONArray(listOf(volume, start, end, fadeIn, fadeOut))
    companion object {
        fun read(a: JSONArray?) = if (a == null) ClipSound() else ClipSound(
            a.optInt(0, 100).coerceIn(0, 100), a.optLong(1), a.optLong(2),
            a.optLong(3).coerceAtLeast(0), a.optLong(4).coerceAtLeast(0))
    }
}

internal class ClipFrames(val times: LongArray, val audio: Boolean) {
    fun firstAt(ms: Long): Int = times.binarySearch(ms).let { if (it >= 0) it else (-it-1).coerceAtMost(times.lastIndex) }
    fun lastBefore(ms: Long): Int = times.binarySearch(ms).let { if (it >= 0) it-1 else -it-2 }.coerceIn(0, times.lastIndex)
    fun nearest(ms: Long): Int {
        val index = times.binarySearch(ms)
        if (index >= 0) return index
        val next = -index - 1
        if (next == 0) return 0
        if (next == times.size || ms - times[next - 1] <= times[next] - ms) return next - 1
        return next
    }
    companion object {
        fun read(context: Context, uri: Uri, duration: Long, photo: Boolean): ClipFrames {
            if (photo) return ClipFrames(LongArray(((duration * 30 + 999) / 1000).toInt().coerceAtLeast(1)) { it * 1000L / 30 }, false)
            val extractor = MediaExtractor()
            try {
                extractor.setDataSource(context, uri, null)
                val mime = (0 until extractor.trackCount).map { extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME).orEmpty() }
                val video = mime.indexOfFirst { it.startsWith("video/") }
                require(video >= 0)
                extractor.selectTrack(video)
                var points = LongArray(1024)
                var count = 0
                while (extractor.sampleTime >= 0) {
                    if (Thread.currentThread().isInterrupted) throw InterruptedException()
                    val ms = extractor.sampleTime / 1000
                    if (ms < duration) {
                        if (count == points.size) points = points.copyOf(count * 2)
                        points[count++] = ms
                    }
                    if (!extractor.advance()) break
                }
                require(count > 0)
                points.sort(0, count)
                var distinct = 1
                for (n in 1 until count) if (points[n] != points[distinct - 1]) points[distinct++] = points[n]
                return ClipFrames(points.copyOf(distinct), mime.any { it.startsWith("audio/") })
            } finally { extractor.release() }
        }
    }
}

internal class ClipTrackTools(private val context: Context) {
    private fun dp(value: Int) = (context.resources.displayMetrics.density * value).roundToInt()
    private fun panel() = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(8), dp(20), dp(4))
    }
    private fun slider(panel: LinearLayout, tagName: String, maxValue: Int, initial: Int,
                       caption: (Int) -> String, changed: (Int) -> Unit = {}): SeekBar {
        val label = TextView(context)
        panel.addView(label)
        return SeekBar(context).apply {
            tag = tagName; max = maxValue; progress = initial.coerceIn(0, maxValue); minimumHeight = dp(48)
            label.text = caption(progress); contentDescription = label.text
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar, p: Int, user: Boolean) {
                    label.text = caption(p); contentDescription = label.text
                    if (user) changed(p)
                }
                override fun onStartTrackingTouch(bar: SeekBar) {}
                override fun onStopTrackingTouch(bar: SeekBar) {}
            })
            panel.addView(this)
        }
    }
    fun volume(sound: ClipSound, apply: (ClipSound) -> Unit) {
        val box = panel()
        val level = slider(box, "track_volume_slider", 100, sound.volume, { "Clip volume · $it%" })
        AlertDialog.Builder(context).setTitle("Volume").setView(box).setNegativeButton("Cancel", null)
            .setPositiveButton("Apply") { _, _ -> apply(sound.copy(volume = level.progress)) }.show()
    }
    fun fade(sound: ClipSound, start: Long, end: Long, apply: (ClipSound) -> Unit) {
        val box = panel()
        val length = (end - start).coerceAtLeast(1)
        val steps = ((minOf(length, 10000) + 49) / 50).toInt()
        fun ms(p: Int) = minOf(length, p * 50L)
        fun duration(p: Int) = String.format(Locale.getDefault(), "%.2f s", ms(p) / 1000.0)
        val up = slider(box, "track_fade_in", steps, ((sound.start + sound.fadeIn - start).coerceIn(0, sound.fadeIn) / 50).toInt(), { "Fade in · " + duration(it) })
        val down = slider(box, "track_fade_out", steps, ((end - (sound.end - sound.fadeOut)).coerceIn(0, sound.fadeOut) / 50).toInt(), { "Fade out · " + duration(it) })
        AlertDialog.Builder(context).setTitle("Fade").setView(box).setNegativeButton("Cancel", null)
            .setPositiveButton("Apply") { _, _ -> apply(sound.copy(start = start, end = end, fadeIn = ms(up.progress), fadeOut = ms(down.progress))) }.show()
    }
    fun trim(frames: ClipFrames, duration: Long, start: Long, end: Long, preview: (Long) -> Unit,
             cancel: () -> Unit, apply: (Long, Long) -> Unit) {
        val box = panel()
        val last = frames.times.lastIndex
        val from = frames.firstAt(start)
        val until = frames.lastBefore(end).coerceAtLeast(from)
        fun control(name: String, initial: Int): SeekBar {
            val bar = slider(box, "track_trim_" + name.lowercase(Locale.ROOT), last, initial, { "$name · frame ${it + 1}" }, { preview(frames.times[it]) })
            val steps = LinearLayout(context)
            for (delta in listOf(-1, 1)) {
                steps.addView(Button(context).apply {
                    text = if (delta < 0) "−1 frame" else "+1 frame"; isAllCaps = false
                    contentDescription = "$name " + text
                    setOnClickListener { bar.progress = (bar.progress + delta).coerceIn(0, last); preview(frames.times[bar.progress]) }
                }, LinearLayout.LayoutParams(0, -2, 1f))
            }
            box.addView(steps)
            return bar
        }
        val first = control("In", from)
        val final = control("Out", until)
        val dialog = AlertDialog.Builder(context).setTitle("Trim clip").setView(android.widget.ScrollView(context).apply { addView(box) })
            .setNegativeButton("Cancel") { _, _ -> cancel() }.setOnCancelListener { cancel() }.setPositiveButton("Apply", null).show()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            if (first.progress > final.progress) {
                android.widget.Toast.makeText(context, "Choose an out frame at or after the in frame", android.widget.Toast.LENGTH_SHORT).show()
            } else {
                apply(frames.times[first.progress], frames.times.getOrNull(final.progress + 1) ?: duration)
                dialog.dismiss()
            }
        }
    }
}
