package com.sentongoharuna.pulse

import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AlertDialog
import kotlin.math.roundToInt

/** A discrete dial can be dragged or stepped with accessible buttons. Only a committed step
 * reaches the camera, so dragging across encoder profiles never opens a series of sessions. */
internal data class CameraDial(
    val name: String, val detail: String, val values: List<String> = emptyList(),
    val index: Int = 0, val apply: ((Int) -> Unit)? = null, val open: (() -> Unit)? = null,
) {
    val value get() = values.getOrNull(index) ?: ""
}

internal class MainCameraAdjustments(private val activity: DevelopUgandaCameraActivity, private val group: Int) {
    companion object {
        val groups = listOf("Exposure and motion", "Lens and focus", "Colour and detail", "Recording and photo")
    }

    private val theme = DevelopUgandaFivemods8Theme
    private val body = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
    private val scroll = ScrollView(activity).apply { addView(body) }
    private lateinit var dialog: AlertDialog
    private var selected: String? = null
    private var lastLens: String? = null
    private val live = label("", 13f)
    private val tick = object : Runnable {
        override fun run() {
            if (!dialog.isShowing) return
            val key = activity.irisLensKey()
            if (key != lastLens) { lastLens = key; render() }
            live.text = activity.proFrameReading()
            live.postDelayed(this, 550)
        }
    }

    fun show() {
        val panel = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(8), dp(14), dp(8))
            background = surface(theme.surface, theme.outline)
        }
        val bar = LinearLayout(activity).apply { gravity = Gravity.CENTER_VERTICAL }
        bar.addView(label(groups[group], 18f).apply { typeface = Typeface.DEFAULT_BOLD }, LinearLayout.LayoutParams(0, -2, 1f))
        bar.addView(button("Done") { dialog.dismiss() })
        panel.addView(bar)
        panel.addView(live)
        panel.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        dialog = AlertDialog.Builder(activity).setView(panel).create()
        dialog.setOnDismissListener { live.removeCallbacks(tick) }
        dialog.show()
        CameraOptionTimeout.dialog(dialog)
        dialog.window?.apply {
            setGravity(Gravity.BOTTOM)
            setBackgroundDrawableResource(android.R.color.transparent)
            setDimAmount(.12f)
            val height = activity.window.decorView.height.takeIf { it > 0 } ?: activity.resources.displayMetrics.heightPixels
            setLayout(-1, (height * .60f).roundToInt())
        }
        lastLens = activity.irisLensKey()
        render()
        live.post(tick)
    }

    private fun render() {
        val y = scroll.scrollY
        body.removeAllViews()
        val dials = activity.proDials(group)
        val row = selected?.let { key -> dials.firstOrNull { it.name == key } }
        if (row == null) {
            for (dial in dials) {
                body.addView(button(listOf(dial.name, dial.value).filter { it.isNotBlank() }.joinToString("   ·   ")) {
                    val act = dial.open
                    if (act != null) { dialog.dismiss(); act() }
                    else { selected = dial.name; render(); scroll.scrollTo(0, 0) }
                })
            }
        } else {
            body.addView(button("‹  " + groups[group]) { selected = null; render() })
            body.addView(label(row.name, 20f))
            body.addView(label(row.detail, 15f))
            val change = row.apply
            if (row.values.isNotEmpty()) {
                val value = label(row.value, 22f).apply { gravity = Gravity.CENTER; setTextColor(theme.accent) }
                body.addView(value)
                if (change != null && row.values.size > 1) {
                    val tools = LinearLayout(activity).apply { gravity = Gravity.CENTER_VERTICAL }
                    fun commit(i: Int) {
                        // A lens may hand over while a finger is still on the ruler.
                        if (activity.irisLensKey() == lastLens) change(i)
                        render()
                    }
                    tools.addView(button("−") { commit((row.index-1).coerceAtLeast(0)) }.apply { contentDescription = "Decrease " + row.name; isEnabled = row.index > 0 })
                    tools.addView(SeekBar(activity).apply {
                        contentDescription = row.name
                        max = row.values.lastIndex
                        progress = row.index
                        var dragging = false
                        setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                            override fun onStartTrackingTouch(v: SeekBar) { dragging = true }
                            override fun onProgressChanged(v: SeekBar, p: Int, user: Boolean) {
                                if (user) { value.text = row.values[p]; if (!dragging) commit(p) }
                            }
                            override fun onStopTrackingTouch(v: SeekBar) { dragging = false; commit(v.progress) }
                        })
                    }, LinearLayout.LayoutParams(0, dp(48), 1f))
                    tools.addView(button("+") { commit((row.index+1).coerceAtMost(row.values.lastIndex)) }.apply { contentDescription = "Increase " + row.name; isEnabled = row.index < row.values.lastIndex })
                    body.addView(tools)
                    if (row.values.size <= 10) row.values.forEachIndexed { i, name ->
                        body.addView(button(if (i == row.index) "✓  $name" else name) { commit(i) })
                    }
                }
            }
        }
        scroll.post { scroll.scrollTo(0, y.coerceAtMost(body.height)) }
    }

    private fun dp(n: Int) = (activity.resources.displayMetrics.density*n).roundToInt()
    private fun surface(fill: Int, border: Int) = GradientDrawable().apply {
        setColor(fill); cornerRadius = dp(12).toFloat(); setStroke(dp(1), border)
    }
    private fun label(value: String, size: Float) = TextView(activity).apply {
        text = value; textSize = size; setTextColor(theme.content); setPadding(dp(8),dp(6),dp(8),dp(6))
    }
    private fun button(value: String, tap: () -> Unit) = Button(activity).apply {
        text = value; isAllCaps = false; textSize = 15f; minWidth = dp(48); minimumWidth = dp(48)
        minHeight = dp(48); setTextColor(theme.content); background = surface(theme.surface, theme.outline)
        setOnClickListener { performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK); tap() }
    }
}
