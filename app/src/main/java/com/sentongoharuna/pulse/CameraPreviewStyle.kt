package com.sentongoharuna.pulse

import android.content.Context
import android.content.ContextWrapper
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.Rect
import android.text.SpannableString
import android.text.Spanned
import android.text.method.TransformationMethod
import android.text.style.BackgroundColorSpan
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
        if (view is TextView && view !is EditText) readable(view)
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) labelTree(view.getChildAt(index))
        }
    }

    private class PreviewLabelContrast(
        private val previous: TransformationMethod?,
        private val color: Int
    ) : TransformationMethod {
        override fun getTransformation(source: CharSequence?, view: View?): CharSequence? {
            val display = previous?.getTransformation(source, view) ?: source
            if (display.isNullOrEmpty()) return display
            return SpannableString(display).apply {
                setSpan(BackgroundColorSpan(color), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }

        override fun onFocusChanged(view: View?, source: CharSequence?, focused: Boolean, direction: Int, oldBounds: Rect?) {
            previous?.onFocusChanged(view, source, focused, direction, oldBounds)
        }
    }

    // The display transformation follows changing labels without touching their values, hit areas or the camera image.
    fun protectPreviewLabel(view: TextView) {
        if (view.transformationMethod !is PreviewLabelContrast) {
            view.transformationMethod = PreviewLabelContrast(view.transformationMethod,
                view.context.getColor(R.color.du_viewfinder_indicator_backing))
        }
    }

    fun readable(view: TextView) {
        when (view.tag) {
            "camera_mode_settings", "v287_main_q_button", "develop_uganda_v235_live_grade_panel",
            "numbered_tools_touch", "du.live.coach" -> protectPreviewLabel(view)
        }
        regularLabel(view)
        if (view.currentTextColor != Color.WHITE || view.textColors.isStateful) {
            view.setTextColor(Color.WHITE)
        }
        if (view.shadowRadius != 0f) view.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT)
        val styled = view.text as? android.text.Spanned ?: return
        val spans = styled.getSpans(0, styled.length, android.text.style.CharacterStyle::class.java)
            .filter {
                it is android.text.style.ForegroundColorSpan ||
                    it is android.text.style.StyleSpan ||
                    it is android.text.style.TypefaceSpan
            }
        if (spans.isNotEmpty()) {
            view.text = android.text.SpannableString(styled).apply { spans.forEach(::removeSpan) }
        }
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
