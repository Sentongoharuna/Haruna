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
import android.text.TextPaint
import android.text.style.CharacterStyle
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
        if (view is QMainStateTag || view.tag=="engine20_sheet" || view.tag=="live21_sheet") return
        if (view is TextView && view !is EditText) {
            if (view is Button || view.isClickable) {
                clearControl(view)
                protectPreviewLabel(view)
            }
            readable(view)
        }
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) labelTree(view.getChildAt(index))
        }
    }

    private class PreviewLabelContrast(
        private val previous: TransformationMethod?,
        private val label: TextView
    ) : TransformationMethod {
        override fun getTransformation(source: CharSequence?, view: View?): CharSequence? {
            val display = previous?.getTransformation(source, view) ?: source
            if (display.isNullOrEmpty()) return display
            return SpannableString(display).apply {
                setSpan(object : CharacterStyle() {
                    override fun updateDrawState(paint: TextPaint) {
                        val radius = label.resources.displayMetrics.density * ControlOutline.DARK.widthDp
                        paint.setShadowLayer(radius, 0f, 0f, Color.BLACK)
                    }
                }, 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }

        override fun onFocusChanged(view: View?, source: CharSequence?, focused: Boolean, direction: Int, oldBounds: Rect?) {
            previous?.onFocusChanged(view, source, focused, direction, oldBounds)
        }
    }

    // The display transformation follows changing labels without touching their values, hit areas or the camera image.
    fun protectPreviewLabel(view: TextView) {
        if (view.transformationMethod !is PreviewLabelContrast) {
            view.transformationMethod = PreviewLabelContrast(view.transformationMethod, view)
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
        return RippleDrawable(ColorStateList.valueOf(Color.TRANSPARENT), states, null)
    }

    private fun clearControl(view: TextView) {
        if (view.tag=="gi4_professional_record_tally")return
        if (view is CompoundButton || view.getTag(R.id.du_camera_clear_edge) === view.background && view.background != null) return
        val accent = DevelopUgandaFivemods8Theme.accent
        installEdge(view, accent, DevelopUgandaFivemods8Theme.outline)
    }

    private fun installEdge(view: TextView, accent: Int, edge: Int) {
        if(view.tag=="gi4_professional_record_tally")return
        val clear = outline(accent, edge)
        val skin=InterfaceSkin.active(view.context).forCamera()
        StudioHardware.layer(view,clear,accent,StudioHardware.Part.FINDER,
            DevelopUgandaFivemods8Theme.radiusPx.toFloat(),maxOf(1,view.resources.displayMetrics.density.toInt()),false,skin)
        val padding = intArrayOf(view.paddingLeft, view.paddingTop, view.paddingRight, view.paddingBottom)
        view.backgroundTintList = null
        view.background = clear
        view.setPadding(padding[0], padding[1], padding[2], padding[3])
        view.setTag(R.id.du_camera_clear_edge, clear)
    }

    fun action(view: TextView, accent: Int, primary: Boolean) {
        WorkflowTouch.bind(view)
        val outdoor = CameraButtonSetup.get(view.context, CameraButtonSetup.Option.LOOK) == "Outdoor"
        val edge = if (outdoor) Color.WHITE else if (primary) accent else DevelopUgandaFivemods8Theme.outline
        installEdge(view, accent, edge)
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

/** Draw just the outline of the laid-out glyphs behind the original white text.
 * The shaped lines, ellipsis, hit area, and transparent centre stay with Button. */
internal class FinderKey(context: Context): Button(context) {
    private val contour = TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    private val enabledEdge = InterfaceSkin.active(context).flag("finderInk")
    override fun onDraw(canvas:android.graphics.Canvas) {
        val lines=layout
        if(enabledEdge && lines!=null && isEnabled && tag in listOf("camera_mode_settings",
                "develop_uganda_v235_live_grade_panel","v287_main_q_button")){
            contour.set(paint)
            contour.clearShadowLayer()
            contour.color=0xf20a121d.toInt()
            contour.style=android.graphics.Paint.Style.STROKE
            contour.strokeJoin=android.graphics.Paint.Join.ROUND
            contour.strokeWidth=resources.displayMetrics.density*1.85f
            canvas.save()
            canvas.translate(compoundPaddingLeft.toFloat(),totalPaddingTop.toFloat())
            for(i in 0 until lines.lineCount){
                val start=lines.getLineStart(i)
                var stop=lines.getLineEnd(i)
                if(stop>start && lines.text[stop-1]=='\n')stop--
                canvas.drawText(lines.text,start,stop,lines.getLineLeft(i),lines.getLineBaseline(i).toFloat(),contour)
            }
            canvas.restore()
        }
        super.onDraw(canvas)
    }
}
