package com.sentongoharuna.pulse

import android.app.Activity
import android.graphics.Color
import android.graphics.Rect
import android.graphics.RectF
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import kotlin.math.roundToInt

internal data class LiveRecognitionTarget(
    val label: String,
    val category: String,
    val score: Float,
    val bounds: RectF
)

internal fun RectF.toPixelRect(width: Int, height: Int) = Rect(
    (left * width).roundToInt(), (top * height).roundToInt(),
    (right * width).roundToInt(), (bottom * height).roundToInt()
)

internal class LiveSubjectPanel(private val camera: Activity) {
    private var current: PopupWindow? = null
    private fun dp(n: Int) = (n * camera.resources.displayMetrics.density).roundToInt()

    fun close() {
        current?.dismiss()
        current = null
    }

    fun show(anchor: View, target: LiveRecognitionTarget, held: Boolean,
             hold: () -> Unit, edit: (Boolean) -> Unit) {
        close()
        val width = minOf(dp(280), anchor.width - dp(16))
        if (width <= 0) return
        val card = LinearLayout(camera).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(8), dp(10), dp(8))
            background = DevelopUgandaBroadcastPresentation.workflowPanel(edge = Color.rgb(100, 230, 207))
        }
        card.addView(TextView(camera).apply {
            text = target.label.removePrefix("≈ ")
            setTextColor(Color.WHITE)
            textSize = 17f
        })
        card.addView(TextView(camera).apply {
            text = buildString {
                append(target.category.lowercase().replaceFirstChar(Char::uppercaseChar))
                if (target.label.startsWith("≈ ")) append(" · Possible saved match")
                else append(" · ${(target.score * 100).roundToInt()}%")
            }
            setTextColor(Color.WHITE)
            textSize = 13f
        })
        fun action(label: String, run: () -> Unit) {
            card.addView(Button(camera).apply {
                text = label
                isAllCaps = false
                DevelopUgandaBroadcastPresentation.workflowAction(this)
                setTextColor(Color.WHITE)
                setOnClickListener {
                    WorkflowTouch.action(this)
                    close()
                    run()
                }
            })
        }
        action(if (held) "Release subject hold" else "Hold focus on subject", hold)
        action(if (target.label.startsWith("≈ ")) "Correct name" else "Add name") { edit(false) }
        if (target.category != "PERSON") action("Save another angle") { edit(true) }
        card.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
        val origin = IntArray(2).also(anchor::getLocationOnScreen)
        val visible = Rect().also(anchor::getWindowVisibleDisplayFrame)
        val left = origin[0] + (anchor.width * target.bounds.left).roundToInt()
        val bottom = origin[1] + (anchor.height * target.bounds.bottom).roundToInt() + dp(6)
        val top = origin[1] + (anchor.height * target.bounds.top).roundToInt() - card.measuredHeight - dp(6)
        val maxY = maxOf(visible.top, visible.bottom - card.measuredHeight)
        current = PopupWindow(card, width, LinearLayout.LayoutParams.WRAP_CONTENT, true).apply {
            isOutsideTouchable = true
            setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
            showAtLocation(anchor, Gravity.TOP or Gravity.LEFT,
                left.coerceIn(visible.left, maxOf(visible.left, visible.right - width)),
                (if (bottom <= maxY) bottom else top).coerceIn(visible.top, maxY))
        }
    }
}
