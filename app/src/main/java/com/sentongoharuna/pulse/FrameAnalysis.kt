package com.sentongoharuna.pulse

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import org.json.JSONObject
import kotlin.math.roundToInt

internal data class FrameSettings(
    val zones: Boolean = false,
    val header: Boolean = true,
    val captions: Boolean = true,
    val controls: Boolean = true,
    val left: Boolean = false,
    val shade: Boolean = true,
    val margin: Int = 5,
    val top: Int = 10,
    val bottom: Int = 25,
    val side: Int = 15,
    val histogram: Boolean = true,
    val clipping: Boolean = true,
    val safeOnly: Boolean = false,
    val red: Boolean = true,
    val green: Boolean = true,
    val blue: Boolean = true,
    val auto: Boolean = false
) {
    fun area(frame: RectF): RectF {
        val start = if (controls && left) side else margin
        val end = if (controls && !left) side else margin
        val w = frame.width()/100
        val h = frame.height()/100
        return RectF(frame.left + w*maxOf(start,margin),
            frame.top + h*(if (header) maxOf(top,margin) else margin),
            frame.right - w*maxOf(end,margin),
            frame.bottom - h*(if (captions) maxOf(bottom,margin) else margin))
    }

    fun encode() = JSONObject().apply {
        put("zones",zones)
        put("header",header)
        put("captions",captions)
        put("controls",controls)
        put("left",left)
        put("shade",shade)
        put("margin",margin)
        put("top",top)
        put("bottom",bottom)
        put("side",side)
        put("histogram",histogram)
        put("clipping",clipping)
        put("safeOnly",safeOnly)
        put("red",red)
        put("green",green)
        put("blue",blue)
        put("auto",auto)
    }.toString()

    companion object {
        fun decode(raw: String?): FrameSettings? {
            if (raw == null) return null
            return runCatching {
                val j = JSONObject(raw)
                FrameSettings(
                    zones = j.optBoolean("zones"),
                    header = j.optBoolean("header",true),
                    captions = j.optBoolean("captions",true),
                    controls = j.optBoolean("controls",true),
                    left = j.optBoolean("left"),
                    shade = j.optBoolean("shade",true),
                    margin = j.optInt("margin",5).coerceIn(0,20),
                    top = j.optInt("top",10).coerceIn(0,35),
                    bottom = j.optInt("bottom",25).coerceIn(0,45),
                    side = j.optInt("side",15).coerceIn(0,35),
                    histogram = j.optBoolean("histogram",true),
                    clipping = j.optBoolean("clipping",true),
                    safeOnly = j.optBoolean("safeOnly"),
                    red = j.optBoolean("red",true),
                    green = j.optBoolean("green",true),
                    blue = j.optBoolean("blue",true),
                    auto = j.optBoolean("auto")
                )
            }.getOrNull()
        }
    }
}

internal object FrameAnalysis {
    val outline = Color.rgb(83,241,206)
    fun guides(canvas: Canvas, frame: RectF, style: FrameSettings, d: Float, pen: Paint) {
        if (!style.zones || frame.isEmpty) return
        val area = style.area(frame)
        val save = canvas.save()
        canvas.clipRect(frame)
        pen.style = Paint.Style.FILL
        if (style.shade) {
            pen.color = Color.argb(112,6,19,34)
            canvas.drawRect(frame.left,frame.top,frame.right,area.top,pen)
            canvas.drawRect(frame.left,area.bottom,frame.right,frame.bottom,pen)
            canvas.drawRect(frame.left,area.top,area.left,area.bottom,pen)
            canvas.drawRect(area.right,area.top,frame.right,area.bottom,pen)
        }
        pen.style = Paint.Style.STROKE
        pen.strokeWidth = d*1.5f
        pen.color = outline
        canvas.drawRect(area,pen)
        pen.style = Paint.Style.FILL
        pen.textSize = minOf(12*d,frame.height()*.05f)
        pen.textAlign = Paint.Align.CENTER
        fun label(title: String, x: Float, y: Float, space: Float) {
            if (space < 1.35f*pen.textSize || pen.measureText(title) > area.width()) return
            pen.color = Color.rgb(12,31,46)
            val half = pen.measureText(title)/2 + 4*d
            canvas.drawRoundRect(x-half,y-pen.textSize*.66f,x+half,y+pen.textSize*.66f,3*d,3*d,pen)
            pen.color = Color.WHITE
            canvas.drawText(title,x,y-(pen.descent()+pen.ascent())/2,pen)
        }
        if (style.header) label("Header",area.centerX(),(area.top+frame.top)/2,area.top-frame.top)
        if (style.captions) label("Captions",area.centerX(),(area.bottom+frame.bottom)/2,frame.bottom-area.bottom)
        if (style.controls) {
            val space = if (style.left) area.left-frame.left else frame.right-area.right
            val x = if (style.left) frame.left+space/2 else frame.right-space/2
            canvas.rotate(if (style.left) -90f else 90f,x,area.centerY())
            label("Buttons",x,area.centerY(),space)
        }
        canvas.restoreToCount(save)
    }

    data class Levels(val bins: Array<IntArray>,val count: Int)

    // Count actual 8-bit channel values before grouping bins for the display.
    fun measure(frame: Bitmap, style: FrameSettings): Levels {
        val w=frame.width
        val h=frame.height
        val bounds=RectF(0f,0f,w.toFloat(),h.toFloat())
        val area=if (style.safeOnly) style.area(bounds) else bounds
        val x=area.left.roundToInt().coerceIn(0,w-1)
        val y=area.top.roundToInt().coerceIn(0,h-1)
        val width=area.right.roundToInt().coerceIn(x+1,w)-x
        val height=area.bottom.roundToInt().coerceIn(y+1,h)-y
        val pixels=IntArray(width*height)
        frame.getPixels(pixels,0,width,x,y,width,height)
        val bins=Array(3) { IntArray(256) }
        for (c in pixels) {
            bins[0][Color.red(c)]++
            bins[1][Color.green(c)]++
            bins[2][Color.blue(c)]++
        }
        return Levels(bins,pixels.size)
    }
}
