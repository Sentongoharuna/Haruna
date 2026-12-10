package com.sentongoharuna.pulse

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.graphics.drawable.RippleDrawable
import android.view.View
import android.view.accessibility.AccessibilityManager
import android.widget.TextView
import androidx.core.graphics.ColorUtils

internal object StudioCardStyle {
    enum class Edge(val label: String) {
        LINE("Fine outline"), RAIL("Accent rail"), DASH("Dashed outline"), DOUBLE("Double edge"), NONE("No outline")
    }
    enum class Entry(val label: String) { RISE("Rise"), SLIDE("Slide"), FADE("Fade"), STILL("Still") }
    enum class Words(val label: String) { SLIDE("Slide"), FADE("Fade"), STATIC("Static") }
    enum class Badge(val label: String) { TRACK("Switch and word"), SYMBOL("Symbol and word"), WORD("Word only") }
    enum class Role(val label: String, val edge: Edge, val entry: Entry) {
        ROUTE("Navigation", Edge.RAIL, Entry.SLIDE), SETTING("Settings", Edge.LINE, Entry.FADE),
        READOUT("Readouts", Edge.DASH, Entry.RISE), LOOK("LUT looks", Edge.DOUBLE, Entry.FADE)
    }

    fun prefs(c: Context) = c.duSharedPreferences("studio_card_style", Context.MODE_PRIVATE)
    private inline fun <reified E : Enum<E>> read(c: Context, key: String, default: E) =
        prefs(c).getString(key, null)?.let { saved -> enumValues<E>().firstOrNull { it.name == saved } } ?: default
    fun edge(c: Context, role: Role) = read(c, "edge_${role.name}", role.edge)
    fun entry(c: Context, role: Role) = read(c, "entry_${role.name}", role.entry)
    fun words(c: Context) = read(c, "words", Words.SLIDE)
    fun badge(c: Context) = read(c, "badge", Badge.TRACK)
    fun interval(c: Context) = prefs(c).getInt("seconds", 7).coerceIn(4, 15)
    fun motion(c: Context) = DevelopUgandaBroadcastPresentation.motionLevel(c) != DevelopUgandaMotionLevel.OFF &&
        DevelopUgandaMotionPreferences.animationAllowed(c) && (android.os.Build.VERSION.SDK_INT < 26 || android.animation.ValueAnimator.areAnimatorsEnabled())

    private data class Binding(val role: Role, val accent: Int, var active: Boolean)
    fun bind(view: View, role: Role, accent: Int = DevelopUgandaFivemods8Theme.accent, active: Boolean = false) {
        val previous = view.getTag(R.id.du_card_role) as? Binding
        val initial = previous == null
        val binding = if (previous?.role == role && previous.accent == accent) previous else Binding(role, accent, active)
        binding.active = active
        view.setTag(R.id.du_card_role, binding)
        refresh(view)
        if (view.isClickable) WorkflowTouch.bind(view, if (role == Role.SETTING) WorkflowTouch.Group.SETTINGS else WorkflowTouch.Group.CARDS)
        if (initial) {
            view.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
                override fun onViewAttachedToWindow(v: View) {
                    refresh(v)
                    v.postOnAnimation { if (v.isAttachedToWindow && v.isShown && v.getLocalVisibleRect(android.graphics.Rect())) enter(v) }
                }
                override fun onViewDetachedFromWindow(v: View) {
                    v.animate().cancel()
                    v.translationX = 0f
                    v.translationY = 0f
                    v.alpha = 1f
                }
            })
        }
    }

    fun refresh(view: View) {
        val binding = view.getTag(R.id.du_card_role) as? Binding ?: return
        val face = Face(view, edge(view.context, binding.role), binding.accent, binding.active)
        view.background = if (view.isClickable) RippleDrawable(
            ColorStateList.valueOf(ColorUtils.setAlphaComponent(binding.accent, 30)), face, null) else face
    }

    fun enter(view: View) {
        val binding = view.getTag(R.id.du_card_role) as? Binding ?: return
        val effect = entry(view.context, binding.role)
        if (effect == Entry.STILL || !motion(view.context)) return
        val unit = view.resources.displayMetrics.density
        view.animate().cancel()
        view.alpha = .76f
        view.translationX = if (effect == Entry.SLIDE) (if (view.layoutDirection == View.LAYOUT_DIRECTION_RTL) 8 else -8) * unit else 0f
        view.translationY = if (effect == Entry.RISE) 7 * unit else 0f
        view.animate().alpha(1f).translationX(0f).translationY(0f).setDuration(190).start()
    }

    private class Face(val view: View, val style: Edge, val accent: Int, val active: Boolean) : Drawable() {
        private val d = view.resources.displayMetrics.density
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val frame = RectF()
        private val dash = DashPathEffect(floatArrayOf(4*d, 3*d), 0f)
        override fun isStateful() = true
        override fun onStateChange(state: IntArray): Boolean { invalidateSelf(); return true }
        override fun draw(canvas: Canvas) {
            val theme = DevelopUgandaFivemods8Theme
            val focus = android.R.attr.state_focused in state || android.R.attr.state_pressed in state
            val selected = active || android.R.attr.state_selected in state || android.R.attr.state_checked in state
            val weight = if (focus || selected) 2*d else d
            val radius = theme.radiusPx.toFloat()
            frame.set(bounds)
            frame.inset(weight/2, weight/2)
            paint.style = Paint.Style.FILL
            paint.pathEffect = null
            paint.color = if (selected) ColorUtils.blendARGB(theme.surfaceRaised, accent, .09f) else theme.surfaceRaised
            canvas.drawRoundRect(frame, radius, radius, paint)
            if (style == Edge.NONE && !focus && !selected) return
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = weight
            paint.color = if (focus || selected) accent else theme.outline
            if (style == Edge.DASH && !focus) paint.pathEffect = dash
            canvas.drawRoundRect(frame, radius, radius, paint)
            paint.pathEffect = null
            if (style == Edge.RAIL) {
                val x = if (view.layoutDirection == View.LAYOUT_DIRECTION_RTL) frame.right-2*d else frame.left+2*d
                val inset = minOf(frame.height()*.25f, 10*d)
                paint.color = accent
                paint.strokeWidth = 2*d
                canvas.drawLine(x, frame.top+inset, x, frame.bottom-inset, paint)
            } else if (style == Edge.DOUBLE) {
                frame.inset(3*d, 3*d)
                paint.strokeWidth = d
                paint.color = ColorUtils.setAlphaComponent(if (selected) accent else theme.outline, 150)
                canvas.drawRoundRect(frame, (radius-2*d).coerceAtLeast(0f), (radius-2*d).coerceAtLeast(0f), paint)
            }
        }
        override fun setAlpha(alpha: Int) = Unit
        override fun setColorFilter(colorFilter: ColorFilter?) = Unit
        @Deprecated("Deprecated in Android") override fun getOpacity() = PixelFormat.TRANSLUCENT
    }
}

/** Rotate only secondary guidance. The action and its accessible name stay in place. */
internal class StudioCardCaption(context: Context) : androidx.appcompat.widget.AppCompatTextView(context), Runnable {
    private var lines = emptyList<String>()
    private var index = 0
    private val visibleRect = android.graphics.Rect()
    fun showLines(vararg values: String) {
        lines = values.toList()
        index = 0
        animate().cancel()
        translationY = 0f
        alpha = 1f
        text = lines.firstOrNull().orEmpty()
        schedule()
    }
    private fun schedule() {
        removeCallbacks(this)
        if (lines.size > 1 && isAttachedToWindow && hasWindowFocus() && isShown &&
            StudioCardStyle.words(context) != StudioCardStyle.Words.STATIC && StudioCardStyle.motion(context) &&
            context.getSystemService(AccessibilityManager::class.java)?.isTouchExplorationEnabled != true) {
            postDelayed(this, StudioCardStyle.interval(context)*1000L)
        }
    }
    override fun run() {
        if (StudioCardStyle.motion(context) && StudioCardStyle.words(context) != StudioCardStyle.Words.STATIC &&
            context.getSystemService(AccessibilityManager::class.java)?.isTouchExplorationEnabled != true &&
            hasWindowFocus() && isShown && getLocalVisibleRect(visibleRect)) {
            index = (index+1) % lines.size
            text = lines[index]
            alpha = .65f
            translationY = if (StudioCardStyle.words(context) == StudioCardStyle.Words.SLIDE) 4*resources.displayMetrics.density else 0f
            animate().alpha(1f).translationY(0f).setDuration(185).start()
        }
        schedule()
    }
    override fun onWindowFocusChanged(hasWindowFocus: Boolean) { super.onWindowFocusChanged(hasWindowFocus); schedule() }
    override fun onAttachedToWindow() { super.onAttachedToWindow(); schedule() }
    override fun onDetachedFromWindow() { removeCallbacks(this); animate().cancel(); super.onDetachedFromWindow() }
}
