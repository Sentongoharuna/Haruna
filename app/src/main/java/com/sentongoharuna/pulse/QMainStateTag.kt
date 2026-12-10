package com.sentongoharuna.pulse

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.widget.SwitchCompat
import androidx.core.graphics.ColorUtils
import kotlin.math.roundToInt

/** One visible state for a Q Main setting. The enclosing row owns input and accessibility. */
internal class QMainStateTag(context: Context) : LinearLayout(context) {
    private fun dp(value: Int) = (resources.displayMetrics.density * value).roundToInt()
    private val theme = DevelopUgandaFivemods8Theme
    private val mint = context.getColor(R.color.du_custom_mint)
    private val word = TextView(context).apply {
        includeFontPadding = false
        gravity = Gravity.CENTER
        setSingleLine()
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private val indicator = SwitchCompat(context).apply {
        isClickable = false
        isFocusable = false
        showText = false
        switchMinWidth = dp(36)
        isSaveEnabled = false
        background = null
        val states = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
        thumbTintList = ColorStateList(states, intArrayOf(mint, theme.contentDim))
        trackTintList = ColorStateList(states, intArrayOf(ColorUtils.blendARGB(theme.surfaceRaised, mint, .50f), theme.outline))
    }
    private var lastOn: Boolean? = null
    private var lastStyle: StudioCardStyle.Badge? = null

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER
        minimumHeight = dp(32)
        setPaddingRelative(dp(9), dp(3), dp(9), dp(3))
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        addView(indicator, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(5) })
        addView(word)
    }

    fun show(on: Boolean, style: StudioCardStyle.Badge, animate: Boolean) {
        if (on == lastOn && style == lastStyle) return
        val animated = animate && lastOn != null && isShown
        indicator.visibility = if (style == StudioCardStyle.Badge.TRACK) VISIBLE else GONE
        indicator.isChecked = on
        if (!animated) indicator.jumpDrawablesToCurrentState()
        val label = if (on) "On" else "Off"
        word.text = if (style == StudioCardStyle.Badge.SYMBOL) (if (on) "✓  " else "○  ") + label else label
        word.setTextColor(if (on) mint else theme.contentDim)
        background = GradientDrawable().apply {
            cornerRadius = dp(32).toFloat()
            setColor(if (on) ColorUtils.blendARGB(theme.surface, mint, .12f) else theme.surface)
            setStroke(dp(1).coerceAtLeast(1), if (on) ColorUtils.blendARGB(theme.outline, mint, .50f) else theme.outline)
        }
        lastOn = on
        lastStyle = style
    }
}
