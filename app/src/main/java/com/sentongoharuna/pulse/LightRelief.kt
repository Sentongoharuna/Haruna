package com.sentongoharuna.pulse

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.os.Build
import android.os.SystemClock
import android.view.View
import kotlin.math.abs
import kotlin.math.roundToInt

internal enum class FieldMode { CENTRE, TRACKS, RELIEF }

/** Compare measured zone levels across a short time baseline to suppress single-frame noise. */
internal class ReliefChange(val rates: FloatArray, val ready: Boolean) {
    val rising = rates.count { it >= GATE }
    val falling = rates.count { it <= -GATE }
    val phase = when {
        !ready -> "Sampling"
        rising > 0 && falling > 0 && minOf(rising, falling) * 4 >= maxOf(rising, falling) -> "Light shifting"
        rising > falling -> "Building light"
        falling > rising -> "Fading light"
        else -> "Settled"
    }

    companion object {
        const val GATE = 10f // luminance levels per second
        fun measure(current: List<Int>, at: Long, before: LightField.Frame?): ReliefChange {
            val dt = at - (before?.at ?: at)
            if (before == null || dt !in 100L..1200L) return ReliefChange(FloatArray(LightField.SIZE), false)
            return ReliefChange(FloatArray(LightField.SIZE) { i ->
                val change = current[i] - before.values[i]
                if (abs(change) <= 3) 0f else 1000f * change / dt
            }, true)
        }
    }
}

/** Oblique luminance relief. Both projection and colour use a fixed 0–255 scale. */
internal class LightReliefView(context: Context) : View(context) {
    private val density = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.MONOSPACE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val path = Path()
    private val levels = FloatArray(LightField.SIZE)
    private val meshLevels = FloatArray((NX + 1) * (NZ + 1))
    private val ramp = intArrayOf(0xff0f2c37.toInt(), 0xff28636b.toInt(), 0xff6c9d99.toInt(),
        0xffe7dab3.toInt(), 0xffe9ae78.toInt(), 0xffbd614e.toInt(), 0xfff8dfad.toInt())
    private val teal = Color.rgb(91, 226, 215)
    private val gold = Color.rgb(255, 191, 124)
    private val paper = Color.rgb(231, 239, 232)
    private val muted = Color.rgb(158, 184, 192)
    private var field: LightField? = null
    private var current: LightField.Frame? = null
    private val from = FloatArray(LightField.SIZE)
    private var arrived = 0L
    private var waiting = true
    private var drawHeight = 0f

    init { tag = "tool03_light_relief"; importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES }

    fun bind(source: LightField, stale: Boolean) {
        val next = source.last
        if (next !== current || source !== field) {
            val continuous = field === source && current != null && source.previous === current && !waiting
            if (next != null) {
                val now = SystemClock.uptimeMillis()
                if (continuous) interpolate(now) else for (i in levels.indices) levels[i] = next.values[i].toFloat()
                levels.copyInto(from)
                arrived = now
            }
            current = next
            field = source
        }
        waiting = stale
        contentDescription = if (stale || next == null) "Light relief, waiting for fresh frame"
            else "Light relief, ${next.change.phase}, ${next.change.rising} rising, ${next.change.falling} falling"
        invalidate()
    }

    private fun motionEnabled() = Build.VERSION.SDK_INT < 26 || ValueAnimator.areAnimatorsEnabled()
    private fun interpolate(now: Long) {
        val frame = current ?: return
        val t = if (waiting || !motionEnabled()) 1f else ((now - arrived) / 165f).coerceIn(0f, 1f)
        val ease = t * (2f - t)
        for (i in levels.indices) levels[i] = from[i] + (frame.values[i] - from[i]) * ease
    }

    private fun x(u: Float, z: Float) = width * (.048f + .155f * (1f - z) + .75f * u)
    private fun y(z: Float, v: Float) = 28f * density + drawHeight * (.62f + .32f * z - .59f * v / 255f)

    private fun label(c: Canvas, s: String, x: Float, y: Float, color: Int, right: Boolean = false, size: Float = 10f) {
        paint.style = Paint.Style.FILL
        paint.color = color
        paint.textSize = size * resources.displayMetrics.scaledDensity
        paint.textAlign = if (right) Paint.Align.RIGHT else Paint.Align.LEFT
        c.drawText(s, x, y, paint)
    }

    private fun color(level: Float, shade: Float): Int {
        val k = (level.coerceIn(0f,255f) * ramp.lastIndex / 255f)
        val i = k.toInt()
        val a = ramp[i]
        val b = ramp[minOf(i + 1, ramp.lastIndex)]
        fun mix(lo: Int, hi: Int) = ((lo + (hi - lo) * (k - i)) * shade).roundToInt().coerceIn(0, 255)
        return Color.rgb(mix(Color.red(a), Color.red(b)), mix(Color.green(a), Color.green(b)), mix(Color.blue(a), Color.blue(b)))
    }

    private fun sample(u: Float, z: Float): Float {
        val gx = u * (LightField.COLS - 1)
        val gz = z * (LightField.ROWS - 1)
        val i = gx.toInt()
        val j = gz.toInt()
        val right = minOf(i + 1, LightField.COLS - 1)
        val bottom = minOf(j + 1, LightField.ROWS - 1)
        fun smooth(t: Float) = t*t*(3f - 2f*t)
        val a = smooth(gx-i)
        val b = smooth(gz-j)
        val left = levels[j*LightField.COLS+i]
        val low = levels[bottom*LightField.COLS+i]
        val top = left + (levels[j*LightField.COLS+right] - left)*a
        return top + (low + (levels[bottom*LightField.COLS+right] - low)*a - top)*b
    }

    private fun stroke(c: Canvas, x1: Float, y1: Float, x2: Float, y2: Float, ink: Int, w: Float) {
        paint.style = Paint.Style.STROKE
        paint.color = ink
        paint.strokeWidth = w*density
        c.drawLine(x1, y1, x2, y2, paint)
    }

    private fun terrain(c: Canvas) {
        val stride = NX+1
        for (j in 0..NZ) for (i in 0..NX) meshLevels[j*stride+i] = sample(i.toFloat()/NX,j.toFloat()/NZ)
        for (j in 1..NZ) {
            val back = (j-1f)/NZ
            val front = j.toFloat()/NZ
            for (i in 0 until NX) {
                val left = i.toFloat()/NX
                val right = (i+1f)/NX
                val k = (j-1)*stride+i
                val a = meshLevels[k]; val b = meshLevels[k+1]
                val e = meshLevels[k+stride]; val f = meshLevels[k+stride+1]
                val shade = (1f - (b-a)*.014f - (e-a)*.017f).coerceIn(.58f,1.25f)
                path.rewind()
                path.moveTo(x(left,back),y(back,a)); path.lineTo(x(right,back),y(back,b))
                path.lineTo(x(right,front),y(front,f)); path.lineTo(x(left,front),y(front,e)); path.close()
                paint.style = Paint.Style.FILL
                paint.color = color((a+b+e+f)*.25f,shade)
                c.drawPath(path,paint)
                if (j % 3 == 0) stroke(c,x(left,front),y(front,e),x(right,front),y(front,f),0x60e3edde,.7f)
            }
        }
        // Show the thickness of the front slice against the zero plane.
        for (i in 0 until NX) {
            val a = i.toFloat()/NX; val b = (i+1f)/NX
            val va = meshLevels[NZ*stride+i]; val vb = meshLevels[NZ*stride+i+1]
            path.rewind(); path.moveTo(x(a,1f),y(1f,va)); path.lineTo(x(b,1f),y(1f,vb))
            path.lineTo(x(b,1f),y(1f,0f)); path.lineTo(x(a,1f),y(1f,0f)); path.close()
            paint.style = Paint.Style.FILL; paint.color = color((va+vb)*.5f,.62f)
            c.drawPath(path,paint)
            stroke(c,x(a,1f),y(1f,va),x(b,1f),y(1f,vb),0xb0e0d8bb.toInt(),1f)
        }
    }

    private fun currents(c: Canvas, frame: LightField.Frame, elapsed: Long, animated: Boolean) {
        val fade = if (animated) (1f - (elapsed-400L).coerceAtLeast(0L)/750f).coerceIn(0f,1f) else 1f
        if (fade == 0f) return
        for (i in levels.indices) {
            val rate = frame.change.rates[i]
            if (abs(rate) < ReliefChange.GATE) continue
            val z = (i / LightField.COLS).toFloat() / (LightField.ROWS-1)
            val u = (i % LightField.COLS).toFloat() / (LightField.COLS-1)
            val px = x(u,z); val foot = y(z,levels[i])
            val magnitude = (abs(rate) / 100f).coerceAtMost(1f)
            val length = (9f + 32f*magnitude)*density
            val period = (820f - 500f*magnitude).toLong()
            val travel = if (animated) ((frame.at % period + elapsed + i*37L) % period).toFloat()/period else .62f
            val t = if (rate > 0f) travel else 1f-travel
            val head = foot - t*length
            val tail = if (rate > 0) minOf(foot,head + length*.4f) else maxOf(foot-length,head - length*.4f)
            val hue = if (rate > 0f) gold else teal
            val rgb = hue and 0xffffff
            stroke(c,px,foot,px,foot-length,((65f*fade).toInt() shl 24) or rgb,.8f)
            stroke(c,px,tail,px,head,((218f*fade).toInt() shl 24) or rgb,1.5f)
            paint.style = Paint.Style.FILL; paint.color = ((248f*fade).toInt() shl 24) or rgb
            c.drawCircle(px,head,(1.45f+magnitude)*density,paint)
        }
    }

    private fun history(c: Canvas, source: LightField, latest: LightField.Frame) {
        val base = height - 17*density
        val left = 12*density; val right = width-12*density
        stroke(c,left,base,right,base,0xff36535a.toInt(),.8f)
        for (rise in listOf(true,false)) {
            path.rewind(); var started = false
            for (v in source.readings()) {
                if (!v.change.ready) { started = false; continue }
                val px = right - (latest.at-v.at).toFloat()/LightScopeHistory.WINDOW_MS*(right-left)
                val n = if (rise) v.change.rising else -v.change.falling
                val py = base - n / LightField.SIZE.toFloat()*14*density
                if (started) path.lineTo(px,py) else path.moveTo(px,py)
                started = true
            }
            paint.style = Paint.Style.STROKE; paint.strokeWidth = 1.5f*density
            paint.color = if (rise) gold else teal
            c.drawPath(path,paint)
        }
    }

    override fun onDraw(c: Canvas) {
        c.drawColor(0xff071721.toInt())
        val frame = current
        label(c,"Luminance relief",12*density,18*density,paper,size=12f)
        label(c,"Y  0–255",width-12*density,18*density,muted,true)
        if (frame == null) return
        val now = SystemClock.uptimeMillis()
        val elapsed = now-arrived
        val animated = motionEnabled() && !waiting
        interpolate(now)
        drawHeight = height - 89*density
        if (drawHeight <= 0f) return
        for (j in 0..5) stroke(c,x(0f,j/5f),y(j/5f,0f),x(1f,j/5f),y(j/5f,0f),0xff26434e.toInt(),.8f)
        for (i in 0..7) stroke(c,x(i/7f,0f),y(0f,0f),x(i/7f,1f),y(1f,0f),0xff26434e.toInt(),.8f)
        terrain(c)
        if (!waiting) currents(c,frame,elapsed,animated)
        val top = levels.indices.maxByOrNull { levels[it] } ?: 0
        val z = (top/LightField.COLS)/5f; val u = (top%LightField.COLS)/7f
        val px = x(u,z); val py = y(z,levels[top])
        if ((levels.maxOrNull() ?: 0f) - (levels.minOrNull() ?: 0f) >= 14f) {
            val leader = (py-18*density).coerceAtLeast(34*density)
            stroke(c,px,py,px,leader,0xbcecf5e9.toInt(),1f)
            paint.color=paper; paint.style = Paint.Style.FILL; c.drawCircle(px,py,2.3f*density,paint)
            label(c,LightField.zone(top),px+3*density,leader,paper)
        }
        val caption = if (waiting) "Waiting for fresh frame" else "↑ ${frame.change.rising} rising    ↓ ${frame.change.falling} falling"
        label(c,caption,12*density,height-38*density,paper)
        label(c,"Last 8 s",width-12*density,height-38*density,muted,true)
        field?.let { history(c,it,frame) }
        if (animated && isShown && elapsed < 1150L && (elapsed < 170L || frame.change.rising+frame.change.falling>0)) postInvalidateDelayed(33L)
    }
    companion object { private const val NX = 35; private const val NZ = 20 }
}
