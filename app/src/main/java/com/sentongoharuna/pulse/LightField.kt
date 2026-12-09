package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.os.SystemClock
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sqrt
import kotlin.math.exp
import kotlin.math.roundToInt
import java.util.Locale

internal class LightField {
    data class Centre(val x: Float, val y: Float)
    data class Frame(val at: Long, val values: List<Int>, val centre: Centre?, val tracks: LightAreaTracker.Reading, val change: ReliefChange)
    private val frames = ArrayDeque<Frame>()
    private val tracker = LightAreaTracker()
    val last get() = frames.lastOrNull()
    val previous get() = frames.getOrNull(frames.lastIndex - 1)
    fun readings() = frames.toList()
    fun clear() {
        frames.clear()
        tracker.clear()
    }

    fun add(at: Long, values: List<Int>) {
        if (values.size != SIZE || values.any { it !in 0..255 }) { clear(); return }
        val prior = last
        if (at == prior?.at) return
        if (prior != null && (at < prior.at || at - prior.at > 2200L)) clear()
        while (frames.isNotEmpty() && at - frames.first().at > LightScopeHistory.WINDOW_MS) frames.removeFirst()
        val min = values.minOrNull()!!
        val max = values.maxOrNull()!!
        val threshold = min + (max - min) * .68f
        var x = 0f
        var y = 0f
        var mass = 0f
        if (max - min >= 14) {
            values.forEachIndexed { i, level ->
                val weight = (level - threshold).coerceAtLeast(0f)
                x += weight * ((i % COLS + .5f) / COLS)
                y += weight * ((i / COLS + .5f) / ROWS)
                mass += weight
            }
        }
        val centre = if (mass > 0f) Centre(x / mass, y / mass) else null
        val baseline = frames.minByOrNull { abs(at - it.at - 500L) }
        frames.addLast(Frame(at, values, centre, tracker.measure(at, values), ReliefChange.measure(values, at, baseline)))
    }

    fun direction(): String {
        val current = last ?: return "Waiting for a frame"
        val end = current.centre ?: return "Even light"
        val older = frames.dropLast(1).minByOrNull { abs(current.at - it.at - 900L) }
            ?: return "Locating light"
        val begin = older.centre ?: return "Locating light"
        val dx = end.x - begin.x
        val dy = end.y - begin.y
        if (maxOf(abs(dx), abs(dy)) < .065f) return "Centre steady"
        return if (abs(dx) >= abs(dy)) {
            if (dx > 0f) "Moving right" else "Moving left"
        } else {
            if (dy > 0f) "Moving down" else "Moving up"
        }
    }

    companion object {
        const val COLS = 8
        const val ROWS = 6
        const val SIZE = COLS * ROWS
        const val CHANGE = 5
        fun zone(i: Int) = "${'A' + (i % COLS)}${1 + i / COLS}"
    }
}

internal class LightFieldDemo(private val held: List<Int>, val started: Long, val mode: FieldMode = FieldMode.CENTRE) {
    val field = LightField()

    fun update(elapsed: Long) {
        val t = elapsed.coerceIn(0L, DURATION)
        if (mode == FieldMode.RELIEF) {
            // Vary only the input luminance. The live and preview renderer share the same measurements.
            fun ease(value: Double): Double {
                val u = value.coerceIn(0.0, 1.0)
                return u*u*(3.0-2.0*u)
            }
            val power = ease((t-500)/2300.0) * (1.0-ease((t-6750)/2000.0))
            val position = ease((t-3200)/2800.0)
            val cx = .23+.56*position
            val cy = .65-.32*position
            field.add(t, held.mapIndexed { i, value ->
                val x = (i % LightField.COLS + .5) / LightField.COLS
                val y = (i / LightField.COLS + .5) / LightField.ROWS
                val dx = (x-cx)/.185; val dy = (y-cy)/.235
                (value*.22 + 14 + power*(22 + 178*exp(-.5*(dx*dx+dy*dy)))).roundToInt().coerceIn(0,255)
            })
            return
        }
        if (mode == FieldMode.TRACKS) {
            val u = ((t - 700L) / 8000.0).coerceIn(0.0, 1.0)
            val progress = u * u * (3.0 - 2.0 * u)
            val cx = .13 + .74 * progress
            val cy = .33 + .34 * progress
            fun beam(x: Double, y: Double, bx: Double, by: Double): Double {
                val dx = (x - bx) / .105
                val dy = (y - by) / .145
                return exp(-.5 * (dx * dx + dy * dy))
            }
            field.add(t, held.mapIndexed { i, v ->
                val x = (i % LightField.COLS + .5) / LightField.COLS
                val y = (i / LightField.COLS + .5) / LightField.ROWS
                // Two independent lights approach, overlap, pass and settle on opposite sides.
                val a = (210 - 40 * progress) * beam(x, y, cx, cy)
                val b = (170 + 40 * progress) * beam(x, y, 1.0 - cx, 1.0 - cy)
                (v * .14 + maxOf(a, b)).roundToInt().coerceIn(0, 255)
            })
            return
        }
        val travel = when {
            t < 4200L -> t / 4200.0
            t <= 5600L -> 1.0
            else -> (DURATION - t) / 4400.0
        }
        val eased = (1.0 - cos(Math.PI * travel)) * .5
        val cx = .10 + .80 * eased
        val cy = .70 - .42 * eased
        val levels = held.mapIndexed { i, value ->
            val dx = ((i % LightField.COLS + .5) / LightField.COLS - cx) / .18
            val dy = ((i / LightField.COLS + .5) / LightField.ROWS - cy) / .24
            (value * .34 + 168 * exp(-.5 * (dx * dx + dy * dy))).roundToInt().coerceIn(0, 255)
        }
        field.add(t, levels)
    }

    companion object { const val DURATION = 10000L }
}

internal class LightFieldView(context: Context) : View(context) {
    private val d = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        typeface = Typeface.MONOSPACE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val plot = RectF()
    private val trace = Path()
    private val ink = Color.rgb(5, 18, 27)
    private val teal = Color.rgb(83, 238, 208)
    private val amber = Color.rgb(255, 198, 132)
    private val cool = Color.rgb(97, 184, 244)
    private val pale = Color.rgb(223, 235, 235)
    private val muted = Color.rgb(159, 187, 195)
    private val palette = intArrayOf(0xff081823.toInt(), 0xff143443.toInt(), 0xff215257.toInt(),
        0xff437977.toInt(), 0xff829f8c.toInt(), 0xffcbcb9f.toInt(), 0xffe4b47f.toInt(),
        0xffcb805c.toInt(), 0xffa95040.toInt())
    private val rasterWidth = 160
    private val rasterHeight = 120
    private val pixels = IntArray(rasterWidth * rasterHeight)
    private val maps = Array(2) { Bitmap.createBitmap(rasterWidth, rasterHeight, Bitmap.Config.ARGB_8888) }
    private var front = 0
    private var blendFromLast = false
    private var field: LightField? = null
    private var rendered: LightField.Frame? = null
    private var arrived = 0L
    private var tracks = false
    private var waitingForFrame = false
    private var pinned: Int? = null
    private var lastTouchZone: Int? = null

    init {
        tag = "tool03_light_field"
        isClickable = true
        isFocusable = true
    }

    fun bind(source: LightField, waiting: Boolean, showTracks: Boolean = tracks) {
        if (showTracks != tracks) pinned = null
        tracks = showTracks
        waitingForFrame = waiting
        val next = source.last
        val switched = source !== field
        if (switched) pinned = null
        field = source
        if (switched || rendered !== next) {
            blendFromLast = !switched && rendered != null && source.previous === rendered
            rendered = next
            arrived = SystemClock.uptimeMillis()
            if (next != null) {
                front = 1 - front
                rasterize(next.values)
            }
        }
        if (waiting) blendFromLast = false
        val description = "Light field, " + when {
            waiting || next == null -> "waiting for fresh frame"
            pinned != null -> "pinned ${LightField.zone(pinned!!)}"
            tracks -> next.tracks.phase.label
            else -> source.direction()
        }
        if (contentDescription != description) contentDescription = description
        invalidate()
    }

    private fun rasterize(values: List<Int>) {
        for (py in 0 until rasterHeight) {
            val gy = ((py + .5f) * LightField.ROWS / rasterHeight - .5f).coerceIn(0f, LightField.ROWS - 1f)
            val row = gy.toInt()
            val below = minOf(row + 1, LightField.ROWS - 1)
            val fy = gy - row
            for (px in 0 until rasterWidth) {
                val gx = ((px + .5f) * LightField.COLS / rasterWidth - .5f).coerceIn(0f, LightField.COLS - 1f)
                val col = gx.toInt()
                val right = minOf(col + 1, LightField.COLS - 1)
                val fx = gx - col
                val a = values[row * LightField.COLS + col]
                val b = values[row * LightField.COLS + right]
                val c = values[below * LightField.COLS + col]
                val e = values[below * LightField.COLS + right]
                val upper = a + fx * (b - a)
                val lower = c + fx * (e - c)
                val value = upper + fy * (lower - upper)
                val slopeX = (b - a) * (1f - fy) + (e - c) * fy
                val slopeY = lower - upper
                val relief = (1f - (slopeX * .35f + slopeY * .65f) / 240f).coerceIn(.73f, 1.23f)
                val rate = abs(slopeX) * LightField.COLS / rasterWidth + abs(slopeY) * LightField.ROWS / rasterHeight
                val distance = abs(value - (value / 20f).roundToInt() * 20f)
                val contour = if (rate > .2f) (1f - distance / rate.coerceAtLeast(.8f)).coerceIn(0f, 1f) else 0f
                val position = value / 255f * palette.lastIndex
                val band = position.toInt()
                val leftColor = palette[band]
                val rightColor = palette[minOf(band + 1, palette.lastIndex)]
                val mix = position - band
                fun channel(lo: Int, hi: Int) = ((lo + mix * (hi - lo)) * relief + 32f * contour).roundToInt().coerceIn(0, 255)
                pixels[py * rasterWidth + px] = Color.rgb(channel(Color.red(leftColor), Color.red(rightColor)),
                    channel(Color.green(leftColor), Color.green(rightColor)), channel(Color.blue(leftColor), Color.blue(rightColor)))
            }
        }
        maps[front].setPixels(pixels, 0, rasterWidth, 0, 0, rasterWidth, rasterHeight)
    }

    private fun x(f: Float) = plot.left + f * plot.width()
    private fun y(f: Float) = plot.top + f * plot.height()
    private fun zoneAt(fx: Float, fy: Float) =
        (fy * LightField.ROWS).toInt().coerceIn(0, LightField.ROWS - 1) * LightField.COLS +
            (fx * LightField.COLS).toInt().coerceIn(0, LightField.COLS - 1)

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) return plot.contains(event.x, event.y)
        if (event.actionMasked == MotionEvent.ACTION_UP && plot.contains(event.x, event.y)) {
            lastTouchZone = zoneAt((event.x - plot.left) / plot.width(), (event.y - plot.top) / plot.height())
            return performClick()
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        super.performClick()
        val target = lastTouchZone ?: pinned ?: 0
        pinned = if (pinned == target) null else target
        lastTouchZone = null
        field?.let { bind(it, waitingForFrame) }
        return true
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val i = pinned ?: 0
        val target = when (keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT -> if (i % LightField.COLS > 0) i - 1 else i
            KeyEvent.KEYCODE_DPAD_RIGHT -> if (i % LightField.COLS < LightField.COLS - 1) i + 1 else i
            KeyEvent.KEYCODE_DPAD_UP -> (i - LightField.COLS).coerceAtLeast(i % LightField.COLS)
            KeyEvent.KEYCODE_DPAD_DOWN -> minOf(i + LightField.COLS, LightField.SIZE - LightField.COLS + i % LightField.COLS)
            else -> return super.onKeyDown(keyCode, event)
        }
        pinned = target
        field?.let { bind(it, waitingForFrame) }
        return true
    }

    private fun text(canvas: Canvas, value: String, px: Float, py: Float, color: Int, size: Float = 11f) {
        paint.style = Paint.Style.FILL
        paint.color = color
        paint.textSize = size * resources.displayMetrics.scaledDensity
        canvas.drawText(value, px, py, paint)
    }

    private fun drawTracks(canvas: Canvas, frames: List<LightField.Frame>, t: Float) {
        val latest = frames.last()
        val current = latest.tracks
        val joined = current.phase == LightAreaTracker.Phase.JOINED
        val hasPair = current.second != null
        fun area(frame: LightField.Frame, index: Int) =
            if (index == 0) frame.tracks.first else frame.tracks.second
        for (index in 0..1) {
            val hue = if (index == 0) teal else amber
            for (i in 1 until frames.size) {
                val a = frames[i - 1]
                val b = frames[i]
                val age = latest.at - b.at
                if (age > 4000L || a.tracks.series != current.series || b.tracks.series != current.series ||
                    a.tracks.second == null || b.tracks.second == null) continue
                val start = area(a, index) ?: continue
                val end = area(b, index) ?: continue
                val blend = if (i == frames.lastIndex) t else 1f
                paint.color = hue
                paint.alpha = (235f * (1f - age / 4200f)).toInt()
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2.4f * d
                canvas.drawLine(x(start.x / LightField.COLS), y(start.y / LightField.ROWS),
                    x((start.x + (end.x - start.x) * blend) / LightField.COLS),
                    y((start.y + (end.y - start.y) * blend) / LightField.ROWS), paint)
            }
            val spot = area(latest, index) ?: continue
            val previous = frames.getOrNull(frames.lastIndex - 1)
            val start = if (hasPair && previous?.tracks?.series == current.series && previous.tracks.second != null)
                area(previous, index) ?: spot else spot
            val px = x((start.x + (spot.x - start.x) * t) / LightField.COLS)
            val py = y((start.y + (spot.y - start.y) * t) / LightField.ROWS)
            val label = if (joined) "1+2" else if (hasPair) (index + 1).toString() else "•"
            paint.textSize = 11f * resources.displayMetrics.scaledDensity
            val radius = maxOf(9*d, paint.measureText(label) * .5f + 4*d)
            if (hasPair) {
                val earlier = frames.lastOrNull { it.tracks.series == current.series &&
                    it.tracks.second != null && latest.at - it.at in 350L..800L }
                val origin = earlier?.let { area(it, index) }
                if (origin != null) {
                    val dx = px - x(origin.x / LightField.COLS)
                    val dy = py - y(origin.y / LightField.ROWS)
                    val length = sqrt(dx*dx + dy*dy)
                    if (length >= 4*d) {
                        val ux = dx / length
                        val uy = dy / length
                        val extension = (length * .32f).coerceIn(6*d,19*d)
                        val ax = px + ux * (radius + extension)
                        val ay = py + uy * (radius + extension)
                        paint.style = Paint.Style.STROKE
                        paint.color = hue
                        paint.strokeWidth = 2*d
                        canvas.drawLine(px, py, ax, ay, paint)
                        canvas.drawLine(ax, ay, ax - (5*ux - 3*uy)*d, ay - (5*uy + 3*ux)*d, paint)
                        canvas.drawLine(ax, ay, ax - (5*ux + 3*uy)*d, ay - (5*uy - 3*ux)*d, paint)
                    }
                }
            }
            paint.color = ink
            paint.style = Paint.Style.FILL
            canvas.drawCircle(px, py, radius, paint)
            paint.color = if (joined) pale else hue
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.8f*d
            canvas.drawCircle(px, py, radius, paint)
            if (joined) {
                paint.color = amber
                canvas.drawArc(px-radius-3*d, py-radius-3*d, px+radius+3*d, py+radius+3*d, 0f, 180f, false, paint)
                paint.color = teal
                canvas.drawArc(px-radius-3*d, py-radius-3*d, px+radius+3*d, py+radius+3*d, 180f, 180f, false, paint)
            }
            paint.textAlign = Paint.Align.CENTER
            text(canvas, label, px, py - (paint.ascent() + paint.descent()) * .5f, pale)
            paint.textAlign = Paint.Align.LEFT
        }
    }

    private fun drawSeparation(canvas: Canvas, frames: List<LightField.Frame>) {
        val latest = frames.last()
        val distance = latest.tracks.distance
        val caption = when {
            distance != null -> String.format(Locale.US, "%.1f zones apart", distance)
            latest.tracks.phase == LightAreaTracker.Phase.JOINED -> "Shared footprint"
            else -> "Waiting for two areas"
        }
        text(canvas, caption, plot.left, plot.bottom + 16*d, pale)
        paint.textAlign = Paint.Align.RIGHT
        text(canvas, "Last 8 s", plot.right, plot.bottom + 16*d, muted)
        paint.textAlign = Paint.Align.LEFT
        val base = height - 7*d
        paint.color = 0xFF254451.toInt()
        paint.strokeWidth = d
        canvas.drawLine(plot.left, base, plot.right, base, paint)
        trace.reset()
        var connected = false
        for (f in frames) {
            val gap = f.tracks.distance
            val px = x(1f - (latest.at - f.at).toFloat() / LightScopeHistory.WINDOW_MS)
            if (f.tracks.series != latest.tracks.series || gap == null) {
                connected = false
                if (f.tracks.series == latest.tracks.series && f.tracks.phase == LightAreaTracker.Phase.JOINED) {
                    paint.color = amber
                    canvas.drawLine(px, base - 3*d, px, base, paint)
                }
            } else {
                val py = base - 36*d*gap / 8.61f
                if (connected) trace.lineTo(px, py) else trace.moveTo(px, py)
                connected = true
            }
        }
        paint.style = Paint.Style.STROKE
        paint.color = teal
        paint.strokeWidth = 1.8f*d
        canvas.drawPath(trace, paint)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(ink)
        plot.set(9*d, 27*d, width-9*d, height-68*d)
        if (plot.width() <= 0f || plot.height() <= 0f) return
        val source = field ?: return
        val frame = rendered ?: return
        val recent = source.previous
        val elapsed = (SystemClock.uptimeMillis() - arrived).coerceAtLeast(0L)
        val animate = android.os.Build.VERSION.SDK_INT < 26 || android.animation.ValueAnimator.areAnimatorsEnabled()
        val t = if (animate && blendFromLast) (elapsed / 180f).coerceIn(0f, 1f) else 1f
        paint.style = Paint.Style.FILL
        paint.color = Color.WHITE
        if (t < 1f) canvas.drawBitmap(maps[1-front], null, plot, paint)
        paint.alpha = (255 * t).toInt()
        canvas.drawBitmap(maps[front], null, plot, paint)
        paint.alpha = 255
        if (plot.width() > 250*d) {
            val start = width * .5f - 28*d
            val band = 6*d
            text(canvas, "0", start - 10*d, 16*d, muted, 9f)
            palette.forEachIndexed { i, color ->
                paint.color = color
                paint.style = Paint.Style.FILL
                canvas.drawRect(start + i*band, 9*d, start + (i+1)*band, 15*d, paint)
            }
            text(canvas, "255", start + palette.size*band + 4*d, 16*d, muted, 9f)
        }
        text(canvas, if (tracks) "Light tracks" else "Light field", plot.left, 17*d, pale)
        paint.textAlign = Paint.Align.RIGHT
        text(canvas, "8 × 6 zones", plot.right, 17*d, muted)
        paint.textAlign = Paint.Align.LEFT

        val previous = recent?.values
        for (i in frame.values.indices) {
            val px = x((i % LightField.COLS + .5f) / LightField.COLS)
            val py = y((i / LightField.COLS + .5f) / LightField.ROWS)
            val delta = if (previous == null) 0 else frame.values[i] - previous[i]
            paint.style = Paint.Style.FILL
            paint.color = 0x77081523
            canvas.drawCircle(px, py, 2.6f*d, paint)
            paint.color = if (abs(delta) < LightField.CHANGE) 0xB8DAE6DA.toInt() else if (delta > 0) amber else cool
            canvas.drawCircle(px, py, if (abs(delta) < LightField.CHANGE) 1.15f*d else 2.6f*d, paint)
            if (abs(delta) >= LightField.CHANGE && elapsed < 530L && animate) {
                val progress = elapsed / 530f
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = d * 1.25f
                paint.alpha = ((1f - progress) * 220).toInt()
                canvas.drawCircle(px, py, (3.5f + progress * 7f)*d, paint)
            }
        }
        val frames = source.readings()
        val centre = frame.centre
        if (tracks) drawTracks(canvas, frames, t) else {
            for (i in 1 until frames.size) {
                val first = frames[i - 1].centre ?: continue
                val second = frames[i].centre ?: continue
                val age = frame.at - frames[i].at
                if (age > 3500L) continue
                val endX = if (i == frames.lastIndex) first.x + (second.x - first.x)*t else second.x
                val endY = if (i == frames.lastIndex) first.y + (second.y - first.y)*t else second.y
                paint.style = Paint.Style.STROKE
                paint.color = teal
                paint.alpha = (220 * (1f - age / 3600f)).toInt()
                paint.strokeWidth = d * 2
                canvas.drawLine(x(first.x), y(first.y), x(endX), y(endY), paint)
            }
            if (centre != null) {
                val before = recent?.centre ?: centre
                val cx = x(before.x + (centre.x - before.x)*t)
                val cy = y(before.y + (centre.y - before.y)*t)
                paint.style = Paint.Style.STROKE
                paint.color = ink
                paint.strokeWidth = 4*d
                canvas.drawCircle(cx, cy, 7*d, paint)
                paint.color = teal
                paint.strokeWidth = 1.8f*d
                canvas.drawCircle(cx, cy, 7*d, paint)
                paint.style = Paint.Style.FILL
                canvas.drawCircle(cx, cy, 2.3f*d, paint)
            }
        }
        val selected = pinned ?: centre?.let { zoneAt(it.x, it.y) }
        if (tracks && pinned == null) drawSeparation(canvas, frames) else if (selected != null) {
            if (pinned != null) {
                val col = selected % LightField.COLS
                val row = selected / LightField.COLS
                paint.style = Paint.Style.STROKE
                paint.color = pale
                paint.strokeWidth = 1.8f*d
                canvas.drawRect(x(col / 8f), y(row / 6f), x((col + 1) / 8f), y((row + 1) / 6f), paint)
            }
            val label = if (pinned != null) "Pinned" else "Centre"
            val delta = recent?.let { frame.values[selected] - it.values[selected] }
            val change = delta?.let { "  Δ" + (if (it > 0) "+$it" else it.toString()) }.orEmpty()
            text(canvas, "$label ${LightField.zone(selected)}   Y ${frame.values[selected]}$change", plot.left, plot.bottom + 16*d, pale)
            paint.textAlign = Paint.Align.RIGHT
            text(canvas, "Last 8 s", plot.right, plot.bottom + 16*d, muted)
            paint.textAlign = Paint.Align.LEFT
            val baseline = height - 7*d
            paint.color = 0xFF254451.toInt()
            paint.strokeWidth = d
            canvas.drawLine(plot.left, baseline, plot.right, baseline, paint)
            trace.reset()
            frames.forEachIndexed { i, f ->
                val px = x(1f - (frame.at - f.at).toFloat() / LightScopeHistory.WINDOW_MS)
                val py = baseline - 35*d*f.values[selected]/255f
                if (i == 0) trace.moveTo(px, py) else trace.lineTo(px, py)
            }
            paint.color = teal
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.6f*d
            canvas.drawPath(trace, paint)
        } else text(canvas, "Tap a zone to see its history", plot.left, plot.bottom + 18*d, muted)
        if (animate && elapsed < 530L && isShown) postInvalidateDelayed(33L)
    }
}
