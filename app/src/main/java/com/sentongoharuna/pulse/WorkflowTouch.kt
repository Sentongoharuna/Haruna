package com.sentongoharuna.pulse

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Build
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator

internal object WorkflowTouch {
    enum class Group(val label: String) {
        ALL("All"), CARDS("Cards"), TOOLS("Tools"), COACH("Coach"), SETTINGS("Settings"), ACTIONS("Actions")
    }
    enum class Setting(val title: String, val options: List<String>) {
        MOTION("Press motion", listOf("Soft bounce", "Firm bounce", "Simple press", "Still")),
        SPEED("Return speed", listOf("Balanced", "Quick", "Relaxed")),
        HAPTIC("Touch haptic", listOf("Selection tick", "Button click", "Off"))
    }

    private fun prefs(c: Context) = c.duSharedPreferences("workflow_touch", Context.MODE_PRIVATE)
    fun stored(c: Context, group: Group, setting: Setting): String? =
        prefs(c).getString("${group.name}.${setting.name}", null)?.takeIf { it in setting.options }

    fun value(c: Context, group: Group, setting: Setting): String =
        stored(c, group, setting) ?: stored(c, Group.ALL, setting) ?: setting.options.first()

    fun set(c: Context, group: Group, setting: Setting, value: String?) {
        require(value == null || value in setting.options)
        prefs(c).edit().putString("${group.name}.${setting.name}", value).apply()
    }

    fun reset(c: Context) { prefs(c).edit().clear().apply() }

    fun bind(view: View, group: Group? = null) {
        val existing = view.getTag(R.id.du_workflow_touch) as? Press
        if (existing != null) {
            if (group != null) existing.group = group
            return
        }
        val observer = Press(view, group ?: Group.ACTIONS)
        view.setTag(R.id.du_workflow_touch, observer)
        val previous = view.foreground
        view.foreground = if (previous == null) observer else LayerDrawable(arrayOf(previous, observer))
        view.addOnAttachStateChangeListener(observer)
    }

    fun group(view: View): Group {
        var parent = view.parent as? View
        while (parent != null) {
            (parent.getTag(R.id.du_feedback_scope) as? Group)?.let { return it }
            parent = parent.parent as? View
        }
        return (view.getTag(R.id.du_workflow_touch) as? Press)?.group ?: Group.ACTIONS
    }
    fun recentPress(view: View) = (view.getTag(R.id.du_workflow_touch) as? Press)?.feltPress == true

    /** Explicit clicks also work for accessibility actions which never enter a pressed state. */
    fun action(view: View, kind: Int = HapticFeedbackConstants.CLOCK_TICK) {
        if(Glass93.on(view.context)&&Glass93.get(view.context,"touch")==2)return
        val observer = view.getTag(R.id.du_workflow_touch) as? Press
        if (observer?.feltPress == true) return
        if (observer != null) observer.feltPress = true
        vibrate(view, group(view), kind)
        view.post { if (observer != null) observer.feltPress = false }
    }

    private val cameraWindows=java.util.WeakHashMap<View,IslandOptions>()
    fun camera(root:View,options:IslandOptions){
        val decor=root.rootView
        val fresh=cameraWindows.put(decor,options)==null
        fun visit(v:View){
            if(v.tag in listOf("monitor58","power58","status57_handle","mode57_handle","status57_hide","m4_current","m4_wheel","is17_pill","is17_bubble","is18_mini") ||
                (v.tag as? String)?.startsWith("m4_pick_")==true)return
            if(v is android.widget.EditText || v is androidx.camera.view.PreviewView ||
                v is androidx.media3.ui.PlayerView || v is android.view.SurfaceView || v is android.view.TextureView)return
            if((v.isClickable || v.isLongClickable) && v !is android.widget.ScrollView &&
                v !is android.widget.HorizontalScrollView && v !is android.widget.AbsSeekBar &&
                (v !is android.view.ViewGroup || v.hasOnClickListeners()) &&
                v.getTag(R.id.du_workflow_touch)==null)bind(v)
            if(v is android.view.ViewGroup)for(i in 0 until v.childCount)visit(v.getChildAt(i))
        }
        if(fresh){
            decor.viewTreeObserver.addOnGlobalLayoutListener{visit(decor)}
            visit(decor)
        }
    }
    fun detent(v:View)=vibrate(v,group(v),HapticFeedbackConstants.CLOCK_TICK)
    private fun vibrate(view: View, group: Group, kind: Int) {
        if(Glass93.on(view.context)&&Glass93.get(view.context,"touch")==2)return
        val options=cameraWindows[view.rootView]
        if(options?.on("haptic")==false)return
        if (!view.isEnabled || CameraButtonSetup.get(view.context, CameraButtonSetup.Option.FEEDBACK) == "Off") return
        val pattern = when (value(view.context, group, Setting.HAPTIC)) {
            "Off" -> return
            "Button click" -> HapticFeedbackConstants.VIRTUAL_KEY
            else -> if(options!=null && view !is PictureDial23 && kind==HapticFeedbackConstants.CLOCK_TICK &&
                options.index("feedback",3)!=1) {
                if(options.index("feedback",3)==2)HapticFeedbackConstants.LONG_PRESS else HapticFeedbackConstants.VIRTUAL_KEY
            } else if (kind == HapticFeedbackConstants.CLOCK_TICK && Build.VERSION.SDK_INT >= 34)
                HapticFeedbackConstants.SEGMENT_TICK else kind
        }
        val strength=(view as? DevelopUgandaCameraModeGlyphView)?.feedback973()
        if(strength==0)return
        view.performHapticFeedback(if(strength==2 || Glass93.on(view.context)&&Glass93.get(view.context,"touch")==1)HapticFeedbackConstants.LONG_PRESS else pattern)
    }

    /** The native pressed state handles scrolling, cancellation, keyboard and list rows.
     * Observe it without taking over the control's click, touch or gesture listeners. */
    private class Press(val view: View, var group: Group) :
        ColorDrawable(Color.TRANSPARENT), View.OnAttachStateChangeListener {
        var feltPress = false
        private var down = false
        private var engaged = false
        private var animator: ValueAnimator? = null
        private var motion = ""
        private var speed = 185L
        private var baseX = 1f
        private var baseY = 1f
        private var factor = 1f
        private var stroke:android.graphics.Paint?=null
        private var islandSpring:Float?=null
        override fun draw(canvas:android.graphics.Canvas){
            val line=stroke ?:return
            if(!down || bounds.isEmpty)return
            val inset=line.strokeWidth
            val radius=(bounds.height()*.45f).coerceAtMost(24*view.resources.displayMetrics.density)
            canvas.drawRoundRect(bounds.left+inset,bounds.top+inset,bounds.right-inset,bounds.bottom-inset,radius,radius,line)
        }
        override fun isStateful() = true

        override fun onStateChange(states: IntArray): Boolean {
            val next = android.R.attr.state_pressed in states && android.R.attr.state_enabled in states
            if (next == down) return false
            down = next
            if (next) {
                if (!view.isAttachedToWindow) return false
                feltPress = false
                val target = WorkflowTouch.group(view)
                val c = view.context
                val options=cameraWindows[view.rootView]
                if(options!=null){
                    // Native pressed state leaves click, scroll, focus and hold recognisers intact.
                    if(view.tag!="is17_pill" && view.tag!="is17_bubble" && view.tag!="is18_mini"){
                        feltPress=true
                        vibrate(view,target,HapticFeedbackConstants.CLOCK_TICK)
                    }
                    if(view !is PictureDial23){
                        stroke=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply{
                            color=options.accent;alpha=210;style=android.graphics.Paint.Style.STROKE
                            strokeWidth=1.4f*view.resources.displayMetrics.density
                        }
                        invalidateSelf()
                    }
                }
                islandSpring=options?.spring
                motion = value(c, target, Setting.MOTION)
                if (motion == "Still" || options?.on("motion")==false || !DevelopUgandaMotionPreferences.animationAllowed(c) ||
                    Settings.Global.getFloat(c.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f) {
                    settle()
                    return false
                }
                speed = when (value(c, target, Setting.SPEED)) {
                    "Quick" -> 125L
                    "Relaxed" -> 255L
                    else -> options?.duration?.let{it*2/3} ?:185L
                }
                if (!engaged) {
                    baseX = view.scaleX
                    baseY = view.scaleY
                    engaged = true
                }
                animator?.cancel()
                animateScale(if (motion == "Firm bounce") .943f else if(options!=null).961f else .976f, 70L, DecelerateInterpolator(1.6f))
            } else {
                if(stroke!=null){stroke=null;invalidateSelf()}
                view.post { if (!down) feltPress = false }
                if (engaged) {
                    animator?.cancel()
                    animator = ValueAnimator.ofFloat(factor, 1f).apply {
                        duration = speed
                        interpolator = when (motion) {
                            "Firm bounce" -> OvershootInterpolator(2.4f)
                            "Soft bounce" -> OvershootInterpolator(islandSpring ?:1.45f)
                            else -> DecelerateInterpolator()
                        }
                        addUpdateListener {
                            scale(it.animatedValue as Float)
                            if (it.animatedFraction == 1f) engaged = false
                        }
                        start()
                    }
                }
            }
            return false
        }

        private fun animateScale(to: Float, timeMs: Long, easing: android.animation.TimeInterpolator) {
            animator = ValueAnimator.ofFloat(factor, to).apply {
                duration = timeMs
                interpolator = easing
                addUpdateListener { scale(it.animatedValue as Float) }
                start()
            }
        }

        private fun scale(next: Float) {
            factor = next
            view.scaleX = baseX * next
            view.scaleY = baseY * next
        }

        private fun settle() {
            animator?.cancel()
            animator = null
            if (engaged) scale(1f)
            engaged = false
        }

        override fun onViewAttachedToWindow(v: View) = Unit
        override fun onViewDetachedFromWindow(v: View) {
            down = false
            stroke=null
            feltPress = false
            settle()
        }
    }
}
