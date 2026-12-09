package com.sentongoharuna.pulse

import android.content.Context
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Each mode stays visible. Wider text produces fewer columns, including at large font scales. */
internal class StudioModeGrid(context: Context) : ViewGroup(context) {
    private val gap get() = (4 * resources.displayMetrics.density).roundToInt()
    private var columns = 1
    private var rowHeight = 0

    override fun onMeasure(widthSpec: Int, heightSpec: Int) {
        val width = MeasureSpec.getSize(widthSpec)
        val minimum = DevelopUgandaFivemods8Theme.touchMinimumPx
        var preferred = minimum
        for (i in 0 until childCount) {
            val item = getChildAt(i) as Button
            preferred = maxOf(preferred, ceil(item.paint.measureText(item.text.toString())).toInt() +
                item.paddingLeft + item.paddingRight + gap)
        }
        val capacity = ((width + gap) / (preferred + gap)).coerceIn(1, maxOf(1, childCount))
        val rows = (childCount + capacity - 1) / capacity
        columns = (childCount + maxOf(1, rows) - 1) / maxOf(1, rows)
        rowHeight = minimum
        for (i in 0 until childCount) {
            val count = minOf(columns, childCount - (i / columns) * columns)
            val cell = ((width - gap * (count - 1)) / count).coerceAtLeast(1)
            val item = getChildAt(i)
            item.measure(MeasureSpec.makeMeasureSpec(cell, MeasureSpec.EXACTLY), MeasureSpec.UNSPECIFIED)
            rowHeight = maxOf(rowHeight, item.measuredHeight)
        }
        // Android lays out a Button's text using its measured height, even when its parent draws a taller cell.
        for (i in 0 until childCount) {
            val item = getChildAt(i)
            item.measure(MeasureSpec.makeMeasureSpec(item.measuredWidth, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(rowHeight, MeasureSpec.EXACTLY))
        }
        setMeasuredDimension(width, resolveSize(rows * rowHeight + maxOf(0, rows - 1) * gap, heightSpec))
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        for (i in 0 until childCount) {
            val row = i / columns
            val count = minOf(columns, childCount - row * columns)
            val index = if (layoutDirection == LAYOUT_DIRECTION_RTL) count - 1 - i % columns else i % columns
            val x = (width + gap) * index / count
            val end = (width + gap) * (index + 1) / count - gap
            val top = row * (rowHeight + gap)
            getChildAt(i).layout(x, top, end, top + rowHeight)
        }
    }

    override fun generateDefaultLayoutParams() = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
}

/** Uses the actual card width, including when a hinge puts the card in the smaller pane. */
internal class StudioHomePanes(context: Context) : LinearLayout(context) {
    private var split: Boolean? = null
    override fun onMeasure(widthSpec: Int, heightSpec: Int) {
        val density = resources.displayMetrics.density
        val wide = MeasureSpec.getSize(widthSpec) / density >= 620 * maxOf(1f, resources.configuration.fontScale)
        if (wide != split) {
            split = wide
            orientation = if (wide) HORIZONTAL else VERTICAL
            for (i in 0 until childCount) {
                getChildAt(i).layoutParams = LayoutParams(if (wide) 0 else LayoutParams.MATCH_PARENT,
                    LayoutParams.WRAP_CONTENT, if (wide) 1f else 0f).apply {
                    if (i > 0 && wide) marginStart = (18 * density).roundToInt()
                    if (i > 0 && !wide) topMargin = (8 * density).roundToInt()
                }
            }
        }
        super.onMeasure(widthSpec, heightSpec)
    }
}

internal fun android.widget.TextView.studioIcon(resource: Int, above: Boolean = false) {
    val icon = androidx.core.content.ContextCompat.getDrawable(context, resource)?.mutate() ?: return
    icon.setTint(DevelopUgandaFivemods8Theme.content)
    icon.setBounds(0, 0, icon.intrinsicWidth, icon.intrinsicHeight)
    compoundDrawablePadding = (5 * resources.displayMetrics.density).roundToInt()
    if (above) setCompoundDrawablesRelative(null, icon, null, null)
    else setCompoundDrawablesRelative(icon, null, null, null)
}
