package com.sentongoharuna.pulse

import android.content.Context
import android.content.ContextWrapper
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.text.TextPaint
import android.view.ViewGroup
import android.graphics.drawable.RippleDrawable
import android.graphics.drawable.StateListDrawable
import android.view.Gravity
import android.view.View
import android.widget.*

internal object CameraPreviewStyle {
    // One colour per camera window. Reading preferences inside onDraw allocates
    // a full guarded preferences snapshot for every glyph on every frame.
    private val colours = java.util.WeakHashMap<Context, Int>()
    fun accent(context: Context): Int {
        var c = context
        while (c is ContextWrapper) {
            colours[c]?.let { return it }
            if (c is android.app.Activity) break
            val next = c.baseContext ?: break
            if (next === c) break
            c = next
        }
        return SignalLights.MINT
    }

    fun islandColour(activity: android.app.Activity, host: View, colour: Int) {
        if (colours.put(activity, colour) == colour) return
        fun update(view: View) {
            if (view is androidx.camera.view.PreviewView || view is LiveIsland) return
            if (view is TextView && view.background != null &&
                view.getTag(R.id.du_camera_clear_edge) === view.background) {
                installEdge(view, colour)
            }
            if (view is ViewGroup) for (i in 0 until view.childCount) update(view.getChildAt(i))
            else view.invalidate()
        }
        update(host)
    }

    fun cameraContext(context: Context): Boolean {
        var current = context
        while (current is ContextWrapper) {
            if (current is DevelopUgandaCameraActivity || current is DevelopUgandaLiveActivity || current is MotionActivity) return true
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
        if (view.tag=="power58" || view.tag=="monitor58" || view.tag=="field58_dock" || view.tag=="status57_handle" || view.tag=="mode57_handle" || view.tag=="mode57_hint")return
        if (view is Finder54 || view is LiveIsland || view is QMainStateTag || view.tag=="engine20_sheet" || view.tag=="live21_sheet") return
        if (view is TextView && view !is EditText) {
            if(view.getTag(R.id.du_card_role)!=null && InterfaceSkin.active(view.context).instrument30!=null){
                // Bound cards already own their selected skin, press state and typography.
                return
            }
            if (view is Button || view.isClickable) {
                clearControl(view)
            }
            readable(view)
        }
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) labelTree(view.getChildAt(index))
        }
    }

    fun readable(view: TextView) {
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

    fun outline(accent: Int, edge: Int, card:StudioCardAppearance.Face?=null): RippleDrawable {
        fun shape(color: Int) = if(card==null)DevelopUgandaBroadcastPresentation.workflowPanel(Color.TRANSPARENT, color)
            else android.graphics.drawable.GradientDrawable().apply{
                card.copy(color=color).applyTo(this)
                setColor(Color.TRANSPARENT)
            }
        val states = StateListDrawable().apply {
            addState(intArrayOf(-android.R.attr.state_enabled), shape(0x667E8793))
            addState(intArrayOf(android.R.attr.state_pressed), shape(accent))
            addState(intArrayOf(android.R.attr.state_focused), shape(accent))
            addState(intArrayOf(android.R.attr.state_selected), shape(accent))
            addState(intArrayOf(android.R.attr.state_checked), shape(accent))
            addState(intArrayOf(), shape(edge))
        }
        return RippleDrawable(ColorStateList.valueOf(Color.TRANSPARENT), states, null)
    }

    private fun clearControl(view: TextView) {
        if (view.tag=="gi4_professional_record_tally")return
        if (view is CompoundButton || view.getTag(R.id.du_camera_clear_edge) === view.background && view.background != null) return
        installEdge(view, accent(view.context))
    }

    private fun installEdge(view: TextView, accent: Int, primary: Boolean = false) {
        if(view.tag=="gi4_professional_record_tally")return
        val outdoor = CameraButtonSetup.get(view.context, CameraButtonSetup.Option.LOOK) == "Outdoor"
        val look=InterfaceSkin.active(view.context)
        val card=if(look.instrument30!=null || look.basicLines)StudioCardAppearance.resolve(view.context,StudioCardStyle.Role.CAMERA) else null
        val clear = outline(accent, if (outdoor && !primary) Color.WHITE else card?.color ?: accent,card)
        view.stateListAnimator = null
        view.elevation = 0f
        view.translationZ = 0f
        val skin=InterfaceSkin.active(view.context).forCamera()
        val inset=card?.let{if(it.pattern=="Hidden")0 else it.width} ?: maxOf(1,view.resources.displayMetrics.density.toInt())
        val radius=card?.radius ?: DevelopUgandaFivemods8Theme.radiusPx.toFloat()
        StudioHardware.layer(view,clear,accent,StudioHardware.Part.FINDER,
            (radius-inset).coerceAtLeast(0f),inset,false,skin)
        val padding = intArrayOf(view.paddingLeft, view.paddingTop, view.paddingRight, view.paddingBottom)
        view.backgroundTintList = null
        val coat=if(Pro59.spec(view.context).surface==0 && cameraContext(view.context))ToolFace60(view) else clear
        view.background = coat
        view.setPadding(padding[0], padding[1], padding[2], padding[3])
        view.setTag(R.id.du_camera_clear_edge, coat)
    }

    fun action(view: TextView, accent: Int, primary: Boolean) {
        WorkflowTouch.bind(view)
        installEdge(view, if (cameraContext(view.context)) this.accent(view.context) else accent, primary)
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
    // Older HUD controllers keep refreshing their own keys, including the 250 ms
    // LUT tick. Retain their actions but never restore a second touch target between frames.
    var replacement62: View? = null
    override fun setVisibility(visibility: Int) {
        super.setVisibility(if (visibility == View.VISIBLE && replacement62?.isShown == true) View.INVISIBLE else visibility)
    }
    private val face59=KeyFace59()
    override fun draw(canvas:android.graphics.Canvas){
        val target=tag
        if((target=="numbered_tools_touch" || target=="camera_mode_settings" || target=="v287_main_q_button" || target=="develop_uganda_v235_live_grade_panel") &&
            face59.draw(this,canvas))return
        super.draw(canvas)
    }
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
            contour.strokeWidth=resources.displayMetrics.density*1.05f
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
