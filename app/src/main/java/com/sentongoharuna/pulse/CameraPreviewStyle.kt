package com.sentongoharuna.pulse

import android.content.Context
import android.content.ContextWrapper
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.view.ViewGroup
import android.graphics.drawable.RippleDrawable
import android.graphics.drawable.StateListDrawable
import android.view.Gravity
import android.view.View
import android.widget.*

internal object CameraPreviewStyle {
    fun cameraContext(context: Context): Boolean {
        var current = context
        while (current is ContextWrapper) {
            if (current is DevelopUgandaCameraActivity || current is DevelopUgandaLiveActivity) return true
            val base = current.baseContext ?: return false
            if (base === current) break
            current = base
        }
        return false
    }

    fun regularLabel(view: TextView) {
        if (view.typeface != Typeface.DEFAULT || view.paint.isFakeBoldText) {
            view.typeface = Typeface.DEFAULT
            view.paint.isFakeBoldText = false
        }
        if (view.letterSpacing != 0f) view.letterSpacing = 0f
    }

    fun labelTree(view: View) {
        if (view is Button || view is TextView && view.isClickable && view !is EditText) {
            regularLabel(view as TextView)
        }
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) labelTree(view.getChildAt(index))
        }
    }

    fun readable(view: TextView) {
        if (view.getTag(R.id.du_camera_plain_caption) == true) {
            CameraControlInk.text(view)
        } else if (view is Button || view.isClickable) {
            // Share the regular camera type without overriding the control's own text color.
            regularLabel(view)
            contrastShadow(view, compact = true)
        } else {
            contrastShadow(view)
            CameraControlInk.text(view)
        }
    }

    fun contrastShadow(view: TextView, color: Int = Color.BLACK, compact: Boolean = false) {
        val radius = view.resources.displayMetrics.density * if (compact) .8f else 1f
        view.setShadowLayer(radius, 0f, 0f, color)
    }

    fun outline(accent: Int, edge: Int): RippleDrawable {
        fun shape(color: Int) = DevelopUgandaBroadcastPresentation.workflowPanel(Color.TRANSPARENT, color)
        val states = StateListDrawable().apply {
            addState(intArrayOf(-android.R.attr.state_enabled), shape(0x667E8793))
            addState(intArrayOf(android.R.attr.state_pressed), shape(Color.WHITE))
            addState(intArrayOf(android.R.attr.state_focused), shape(Color.WHITE))
            addState(intArrayOf(android.R.attr.state_selected), shape(accent))
            addState(intArrayOf(android.R.attr.state_checked), shape(accent))
            addState(intArrayOf(), shape(edge))
        }
        return RippleDrawable(ColorStateList.valueOf(0x30FFFFFF), states,
            DevelopUgandaBroadcastPresentation.workflowPanel(Color.WHITE, Color.WHITE))
    }

    fun action(view: TextView, accent: Int, primary: Boolean) {
        WorkflowTouch.bind(view)
        val outdoor = CameraButtonSetup.get(view.context, CameraButtonSetup.Option.LOOK) == "Outdoor"
        val edge = if (outdoor) Color.WHITE else if (primary) accent else DevelopUgandaFivemods8Theme.outline
        view.backgroundTintList = null
        view.background = outline(accent, edge)
        readable(view)
    }


}

/** The settings button lives in the top-level touch layer. This sibling reserves its actual rectangle. */
internal class CameraStatusLane(context: Context, private val status: View, val slot: View, private val buttonWidth: Int)
    : LinearLayout(context) {
    private val gap = (6*resources.displayMetrics.density).toInt()
    private val buttonHeight = (48*resources.displayMetrics.density).toInt()
    private var stacked: Boolean? = null
    init {
        tag = "camera_status_lane"
        isBaselineAligned = false
        addView(status)
        addView(slot)
    }
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val narrow = MeasureSpec.getSize(widthMeasureSpec) < buttonWidth + 218*resources.displayMetrics.density ||
            resources.configuration.fontScale >= 1.3f
        if (stacked != narrow) {
            stacked = narrow
            orientation = if (narrow) VERTICAL else HORIZONTAL
            if (narrow) {
                bringChildToFront(status)
                slot.layoutParams = LayoutParams(buttonWidth, buttonHeight).apply { gravity = Gravity.END; bottomMargin = gap }
                status.layoutParams = LayoutParams(-1,-2)
            } else {
                bringChildToFront(slot)
                slot.layoutParams = LayoutParams(buttonWidth,buttonHeight).apply { marginStart = gap }
                status.layoutParams = LayoutParams(0,-2,1f)
            }
        }
        super.onMeasure(widthMeasureSpec,heightMeasureSpec)
    }
}
