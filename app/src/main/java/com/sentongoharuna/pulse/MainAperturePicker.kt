package com.sentongoharuna.pulse

import android.content.Context
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.roundToInt

internal data class MainApertureState(
    val lens: String?, val stops: List<Float>, val measured: Float?, val target: Float?,
    val writable: Boolean, val ready: Boolean, val confirmed: Boolean, val error: String?
) {
    val adjustable get() = ready && lens != null && writable && stops.size > 1
    private val fixed get() = stops.singleOrNull()
    val badge get() = (measured ?: fixed)?.let { "f/$it" } ?: "Aperture"
    val detail get() = when {
        !ready -> "Waiting for camera"
        fixed != null -> "Fixed aperture · $badge"
        !adjustable -> if (measured == null) "Aperture unavailable" else "Read only · $badge"
        error != null -> error
        target != null && !confirmed -> "Requested f/$target · " + (measured?.let { "lens reports f/$it" } ?: "waiting for lens")
        target != null -> "Selected · $badge"
        !confirmed -> "Returning to Auto"
        else -> "Auto · " + (measured?.let { "f/$it" } ?: "waiting for lens")
    }
}

/** Renders current physical-lens capabilities. A click carries the lens that offered the stop. */
internal class MainAperturePicker(
    context: Context,
    private val choose: (String, Float?) -> Unit,
    close: () -> Unit
) : LinearLayout(context) {
    private val theme = DevelopUgandaFivemods8Theme
    private val reading = TextView(context)
    private val row = LinearLayout(context)
    private val scroll = HorizontalScrollView(context)
    private var previous: MainApertureState? = null
    private fun dp(n: Int) = (resources.displayMetrics.density * n).roundToInt()
    private fun chip(label: String, action: () -> Unit) = Button(context).apply {
        text = label; isAllCaps = false; textSize = 14f
        minimumWidth = dp(48); minWidth = dp(48); setPadding(dp(8), 0, dp(8), 0)
        setTextColor(theme.content); backgroundTintList = android.content.res.ColorStateList.valueOf(theme.surfaceScrim(245))
        setOnClickListener { action() }
    }

    init {
        tag = "main_aperture_picker"; orientation = VERTICAL; isClickable = true
        setPadding(dp(5), 0, dp(5), 0)
        background = android.graphics.drawable.GradientDrawable().apply {
            setColor(theme.surfaceScrim(242)); cornerRadius = dp(10).toFloat(); setStroke(dp(1), theme.outline)
        }
        val header = LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL }
        reading.tag = "main_aperture_reading"; reading.setTextColor(theme.content); reading.textSize = 14f
        reading.setPadding(dp(5), 0, 0, 0)
        header.addView(reading, LayoutParams(0, -2, 1f))
        header.addView(chip("Done", close).apply { tag = "main_aperture_done" }, LayoutParams(-2, dp(48)))
        addView(header)
        scroll.addView(row); addView(scroll, LayoutParams(-1, dp(48)))
    }

    fun render(state: MainApertureState) {
        val old = previous
        if (state == old) return
        previous = state
        reading.text = state.detail; reading.contentDescription = "Aperture. " + state.detail
        if (old?.lens != state.lens || old?.stops != state.stops || old?.adjustable != state.adjustable) {
            row.removeAllViews()
            scroll.visibility = if (state.adjustable) View.VISIBLE else View.GONE
            if (state.adjustable) {
                val lens = requireNotNull(state.lens)
                for (stop in listOf<Float?>(null) + state.stops) {
                    val label = stop?.let { "f/$it" } ?: "Auto"
                    row.addView(chip(label) { choose(lens, stop) }.apply { tag = "aperture_" + (stop ?: "auto") },
                        LayoutParams(-2, dp(48)))
                }
                scroll.scrollTo(0, 0)
            }
        }
        for (i in 0 until row.childCount) {
            val button = row.getChildAt(i) as Button
            val selected = (button.tag == "aperture_" + (state.target ?: "auto")) && state.confirmed && state.error == null
            button.isSelected = selected
            button.setTextColor(if (selected) DevelopUgandaModeProfiles.forPage(DevelopUgandaCameraPage.MAIN).chromeAccentColor else theme.content)
            button.contentDescription = button.text.toString() + if (selected) ", selected" else ""
        }
    }
}
