package com.sentongoharuna.pulse

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Paint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.roundToInt

/** A read-only pre-roll mic check and the recorder's own audio level during a take. */
internal class TabletopMicMeter(context: Context) : LinearLayout(context) {
    private val label = TextView(context)
    private var input: AudioRecord? = null
    private val samples = ShortArray(4096)
    private var level = 0f
    private var peak = 0f
    private var peakTime = 0L
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val scale = object : View(context) {
        override fun onDraw(canvas: Canvas) {
            val gap = dp(2).toFloat()
            val step = width / 22f
            for (i in 0 until 22) {
                val lit = (i + 1) / 22f <= level
                paint.color = when {
                    !lit -> 0xFF354046.toInt()
                    i >= 20 -> 0xFFF66C63.toInt()
                    i >= 16 -> 0xFFF4C86A.toInt()
                    else -> 0xFF7DDABA.toInt()
                }
                canvas.drawRect(i * step, 0f, ((i + 1) * step - gap).coerceAtLeast(i * step), height.toFloat(), paint)
            }
            if (peak > 0f) {
                paint.color = 0xFFF0F5F6.toInt()
                val x = ((width - dp(2)) * peak).coerceAtLeast(0f)
                canvas.drawRect(x, 0f, x + dp(2), height.toFloat(), paint)
            }
        }
    }
    var idleLabel = "Check mic"
    val checking get() = input != null

    init {
        tag = "tabletop_meter"
        orientation = VERTICAL; gravity = Gravity.CENTER_VERTICAL
        minimumHeight = dp(48); isFocusable = true
        setPadding(dp(5), 0, dp(8), 0)
        label.textSize = 13f; label.setTextColor(-1)
        addView(label)
        addView(scale, LayoutParams(-1, dp(7)).apply { topMargin = dp(4) })
        show(idleLabel, null)
    }
    fun show(source: String, amplitude: Double?) {
        val db = amplitude?.let { if (it > 0) (20 * log10(it.coerceAtMost(1.0))).roundToInt() else -120 }
        level = if (db == null) 0f else ((db + 60) / 60f).coerceIn(0f, 1f)
        val now = SystemClock.elapsedRealtime()
        if (db == null || level >= peak || now - peakTime >= 1200) {
            peak = level
            peakTime = now
        }
        val value = when { db == null -> source; db <= -60 -> "$source · ≤−60 dBFS"; else -> "$source · $db dBFS" }
        if (label.text != value) { label.text = value; contentDescription = value }
        scale.invalidate()
    }

    fun toggleCheck() {
        if (checking) { stopCheck(); return }
        if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            show("Mic permission needed", null)
            return
        }
        try {
            val rate = 16_000
            val channel = AudioFormat.CHANNEL_IN_MONO
            val encoding = AudioFormat.ENCODING_PCM_16BIT
            val size = AudioRecord.getMinBufferSize(rate, channel, encoding)
            require(size > 0)
            val record = AudioRecord(MediaRecorder.AudioSource.CAMCORDER, rate, channel, encoding, maxOf(size, samples.size * 2))
            input = record
            check(record.state == AudioRecord.STATE_INITIALIZED)
            record.startRecording()
            check(record.recordingState == AudioRecord.RECORDSTATE_RECORDING)
            show("Listening", null)
            post(read)
        } catch (_: Exception) {
            stopCheck()
            show("Mic unavailable", null)
        }
    }
    private val read = object : Runnable {
        override fun run() {
            val record = input ?: return
            val n = runCatching { record.read(samples, 0, samples.size, AudioRecord.READ_NON_BLOCKING) }.getOrDefault(-1)
            if (n < 0) { stopCheck(); show("Mic unavailable", null); return }
            if (n > 0) {
                var max = 0
                for (i in 0 until n) max = maxOf(max, abs(samples[i].toInt()))
                show("Mic", max / 32768.0)
            }
            postDelayed(this, 100L)
        }
    }
    fun stopCheck() {
        removeCallbacks(read)
        input?.let { runCatching { it.stop() }; it.release() }
        input = null
        show(idleLabel, null)
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).roundToInt()
}
