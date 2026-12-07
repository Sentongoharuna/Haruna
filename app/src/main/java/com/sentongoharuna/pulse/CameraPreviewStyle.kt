package com.sentongoharuna.pulse

import android.content.Context
import android.content.ContextWrapper
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.RippleDrawable
import android.graphics.drawable.StateListDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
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

    fun readable(view: TextView) {
        val density = view.resources.displayMetrics.density
        view.setShadowLayer(2.5f*density, 0f, density, Color.BLACK)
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
        val outdoor = CameraButtonSetup.get(view.context, CameraButtonSetup.Option.LOOK) == "Outdoor"
        val edge = if (outdoor) Color.WHITE else if (primary) accent else DevelopUgandaFivemods8Theme.outline
        view.backgroundTintList = null
        view.background = outline(accent, edge)
        readable(view)
    }

    /** Style native choice rows as they enter the viewport. Keep their check marks and list click owner. */
    fun choices(list: ListView?, accent: Int) {
        if (list == null) return
        val styled = java.util.WeakHashMap<TextView, Boolean>()
        fun refresh() {
            for (i in 0 until list.childCount) {
                val item = list.getChildAt(i) as? TextView ?: continue
                if (styled.put(item, true) == null) {
                    val padding = intArrayOf(item.paddingLeft, item.paddingTop, item.paddingRight, item.paddingBottom)
                    action(item, accent, false)
                    item.setPadding(padding[0], padding[1], padding[2], padding[3])
                    item.minHeight = maxOf(item.minHeight, DevelopUgandaFivemods8Theme.touchMinimumPx)
                    item.setTextColor(DevelopUgandaFivemods8Theme.content)
                }
            }
        }
        list.viewTreeObserver.addOnGlobalLayoutListener { refresh() }
        refresh()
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
