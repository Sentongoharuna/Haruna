package com.sentongoharuna.pulse

import android.graphics.Rect
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.TypefaceSpan
import android.view.Gravity
import android.view.View
import android.view.ViewTreeObserver
import android.widget.*
import androidx.activity.OnBackPressedCallback
import kotlin.math.roundToInt

/** Uses the same controls as Q so both entry points operate the same camera state. */
internal class CameraToolsMenu(
    private val camera: DevelopUgandaCameraActivity,
    private val tools: List<Pair<String, LinearLayout>>,
    private val bounds: () -> Rect?,
) {
    private val root get() = camera.studioRoot()
    private val theme = DevelopUgandaFivemods8Theme
    private val accent get() = DevelopUgandaModeProfiles.forPage(DevelopUgandaCameraPage.MAIN).chromeAccentColor
    private var panel: LinearLayout? = null
    private var expanded = false
    private var restore: (() -> Unit)? = null
    private var timer: CameraOptionTimeout? = null
    private val back = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() = close()
    }
    private val layout = ViewTreeObserver.OnGlobalLayoutListener { place() }
    init { camera.onBackPressedDispatcher.addCallback(camera, back) }

    fun close() {
        timer?.stop()
        timer = null
        restore?.invoke()
        restore = null
        panel?.let {
            if (root.viewTreeObserver.isAlive) root.viewTreeObserver.removeOnGlobalLayoutListener(layout)
            root.removeView(it)
        }
        panel = null
        back.isEnabled = false
        expanded = false
    }

    private fun dp(value: Int) = (value * camera.resources.displayMetrics.density).roundToInt()
    private fun button(title: String, id: String, click: () -> Unit) = Button(camera).apply {
        text = title
        tag = id
        isAllCaps = false
        gravity = Gravity.START or Gravity.CENTER_VERTICAL
        val numbered = id.startsWith("numbered_tool_") && title.firstOrNull()?.isDigit() == true
        DevelopUgandaBroadcastPresentation.workflowAction(this, primary = !numbered, accent = accent)
        if (numbered) {
            text = SpannableString(title).apply {
                setSpan(TypefaceSpan("monospace"), 0, 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                setSpan(ForegroundColorSpan(accent), 0, 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        } else typeface = android.graphics.Typeface.DEFAULT_BOLD
        setOnClickListener { click() }
    }

    fun reveal(list: Boolean = false) {
        if (!list && expanded) return
        close()
        if (tools.isEmpty() || bounds() == null) return
        expanded = list
        val box = LinearLayout(camera).apply {
            orientation = LinearLayout.VERTICAL
            tag = "numbered_tools_panel"
            if (list) background = DevelopUgandaBroadcastPresentation.workflowPanel(edge = accent)
            val pad = if (list) theme.spacingUnitPx else dp(2)
            setPadding(pad, pad, pad, pad)
            clipToOutline = true
        }
        panel = box
        if (!list) box.addView(button("Tools 1–12 ▾", "numbered_tools_touch") { reveal(true) })
        else {
            box.addView(button("Tools 1–12  ▴", "numbered_tools_close", ::close))
            val items = LinearLayout(camera).apply { orientation = LinearLayout.VERTICAL }
            tools.forEachIndexed { index, (title, original) ->
                items.addView(button(title.removePrefix("Tool "), "numbered_tool_${index + 1}") {
                    showControls(box, title, original)
                }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = theme.spacingUnitPx / 2 })
            }
            box.addView(ScrollView(camera).apply { addView(items) }, LinearLayout.LayoutParams(-1, 0, 1f))
        }
        val shutter = root.findViewWithTag<View>("gi4_professional_record_tally")
        box.translationZ = maxOf(shutter?.z ?: 0f, camera.studioPreview().z) + dp(14)
        root.addView(box, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.LEFT))
        root.viewTreeObserver.addOnGlobalLayoutListener(layout)
        place()
        timer = CameraOptionTimeout.watch(box, camera.window, ::close)
        back.isEnabled = list
    }

    private fun showControls(box: LinearLayout, title: String, original: LinearLayout) {
        val controls = original.getChildAt(1) ?: return
        val visibility = controls.visibility
        val alpha = controls.alpha
        val offset = controls.translationY
        original.removeView(controls)
        controls.animate().cancel()
        controls.visibility = View.VISIBLE
        controls.alpha = 1f
        controls.translationY = 0f
        val scroll = ScrollView(camera).apply { addView(controls) }
        restore = {
            scroll.removeView(controls)
            controls.visibility = visibility
            controls.alpha = alpha
            controls.translationY = offset
            original.addView(controls, 1)
        }
        box.removeAllViews()
        box.addView(button("‹  " + title, "numbered_tool_back") { reveal(true) })
        box.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
    }

    private fun place() {
        val view = panel ?: return
        val area = bounds()
        if (area == null || area.width() < dp(48) || area.height() < dp(48)) {
            view.visibility = View.INVISIBLE
            return
        }
        view.visibility = View.VISIBLE
        val width = minOf(area.width(), dp(if (expanded) 314 else 120))
        val height = minOf(area.height(), if (expanded) dp(350) else dp(54))
        val y = area.top + minOf(dp(62), (area.height() - height).coerceAtLeast(0))
        val lp = view.layoutParams as FrameLayout.LayoutParams
        if (lp.width != width || lp.height != height || lp.leftMargin != area.left || lp.topMargin != y) {
            lp.width = width; lp.height = height; lp.leftMargin = area.left; lp.topMargin = y
            view.layoutParams = lp
        }
    }
}
