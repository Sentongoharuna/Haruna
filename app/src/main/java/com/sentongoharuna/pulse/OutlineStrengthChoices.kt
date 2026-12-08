package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.*
import android.graphics.drawable.Drawable
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.CheckedTextView
import kotlin.math.roundToInt

internal enum class OutlineStrength(val label: String, val scale: Float) {
    FINE("Fine", .60f), STANDARD("Standard", 1f), BOLD("Bold", 1.55f);
    companion object {
        fun fromLabel(value: String) = entries.firstOrNull { it.label == value } ?: STANDARD
    }
}

internal class OutlineStrengthChoices(context: Context) : ArrayAdapter<String>(
    context, android.R.layout.select_dialog_singlechoice, OutlineStrength.entries.map { it.label }
) {
    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val row = super.getView(position, convertView, parent) as CheckedTextView
        val density = row.resources.displayMetrics.density
        row.compoundDrawablePadding = (8*density).roundToInt()
        row.setCompoundDrawablesRelative(null, null, OutlineExample(OutlineStrength.entries[position], density), null)
        return row
    }
}

private class OutlineExample(private val strength: OutlineStrength, private val density: Float) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
        textSize = 15 * density
        strokeJoin = Paint.Join.ROUND
    }
    init { setBounds(0, 0, (80*density).roundToInt(), (32*density).roundToInt()) }
    override fun draw(canvas: Canvas) {
        val mid = bounds.exactCenterX()
        val baseline = bounds.exactCenterY() - (paint.ascent() + paint.descent()) / 2
        fun sample(left: Float, right: Float, backdrop: Int, edge: ControlOutline) {
            paint.style = Paint.Style.FILL
            paint.color = backdrop
            canvas.drawRoundRect(left, bounds.top.toFloat(), right, bounds.bottom.toFloat(), 4*density, 4*density, paint)
            val x = (left + right) / 2
            paint.color = edge.ink
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2 * edge.widthAt(strength) * density
            canvas.drawText("1×", x, baseline, paint)
            paint.style = Paint.Style.FILL
            paint.color = Color.WHITE
            canvas.drawText("1×", x, baseline, paint)
        }
        sample(bounds.left.toFloat(), mid-density, 0xFFEEEAE2.toInt(), ControlOutline.DARK)
        sample(mid+density, bounds.right.toFloat(), 0xFF262A30.toInt(), ControlOutline.LIGHT)
    }
    override fun setAlpha(alpha: Int) {}
    override fun setColorFilter(colorFilter: ColorFilter?) {}
    @Deprecated("Drawable contract") override fun getOpacity() = PixelFormat.TRANSLUCENT
}
