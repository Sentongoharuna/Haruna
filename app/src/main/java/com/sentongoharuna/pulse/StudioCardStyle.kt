package com.sentongoharuna.pulse

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.RippleDrawable
import android.view.View
import android.view.accessibility.AccessibilityManager
import android.widget.TextView
import androidx.core.graphics.ColorUtils

internal object StudioCardStyle {
    enum class Entry(val label: String) { RISE("Rise"), SLIDE("Slide"), FADE("Fade"), STILL("Still") }
    enum class Words(val label: String) { SLIDE("Slide"), FADE("Fade"), STATIC("Static") }
    enum class Badge(val label: String) { TACTILE("Tactile by stage"), TRACK("Switch and word"), SYMBOL("Symbol and word"), WORD("Word only") }
    enum class Role(val label: String, val entry: Entry) {
        ROUTE("Navigation", Entry.SLIDE), SETTING("Settings", Entry.FADE),
        READOUT("Readouts", Entry.RISE), LOOK("LUT looks", Entry.FADE),
        CAMERA("Camera modes", Entry.FADE), WORKSPACE("Workspace", Entry.SLIDE), CONSOLE("Production console", Entry.RISE)
    }

    fun prefs(c: Context) = c.duSharedPreferences("studio_card_style", Context.MODE_PRIVATE)
    private inline fun <reified E : Enum<E>> read(c: Context, key: String, default: E) =
        prefs(c).getString(key, null)?.let { saved -> enumValues<E>().firstOrNull { it.name == saved } } ?: default
    fun entry(c: Context, role: Role) = read(c, "entry_${role.name}", read(c, "entry_ALL", role.entry))
    fun words(c: Context) = read(c, "words", Words.SLIDE)
    fun badge(c: Context) = read(c, "badge", Badge.TACTILE)
    fun interval(c: Context) = prefs(c).getInt("seconds", 7).coerceIn(4, 15)
    fun motion(c: Context) = !Glass93.reduced(c) && DevelopUgandaBroadcastPresentation.motionLevel(c) != DevelopUgandaMotionLevel.OFF &&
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

    // The Develop Uganda home card defines the perimeter for every instrument card.
    class CardDrawable : GradientDrawable()

    fun applyRing(context: Context, face: GradientDrawable) {
        val style = StudioCardAppearance.resolve(context, null)
        style.applyTo(face)
        style.fill?.let { face.setColor(it) }
    }

    fun surface(context: Context, fill: Int): android.graphics.drawable.Drawable {
        val look=InterfaceSkin.active(context)
        val face=CardDrawable().apply {
            setColor(if(look.basicLines && Color.alpha(fill)>200)look.page else fill)
            applyRing(context,this)
        }
        return shell(context,face,fill)
    }

    fun shell(context:Context,face:GradientDrawable,fill:Int):android.graphics.drawable.Drawable {
        if(Glass93.on(context)&&Color.alpha(fill)>200 && ColorUtils.calculateLuminance(fill)<.28 &&
            !CameraPreviewStyle.cameraContext(context))return Glass93.panel(context,18)
        val skin=InterfaceSkin.active(context)
        if(Color.alpha(fill)<201 || !StudioHardware.on(skin) || !skin.flag("shells") ||
            (skin.instrument30==null && !SwitchDesign.raised(context)))return face
        val density=context.resources.displayMetrics.density
        val edge=StudioCardAppearance.resolve(context,null).let{if(it.pattern=="Hidden")0 else it.width}
        val plate=StudioHardware.plate(skin,StudioHardware.Part.PANEL,density,
            (face.cornerRadius-edge).coerceAtLeast(0f),skin.accent)
        return RippleDrawable(ColorStateList.valueOf(Color.TRANSPARENT),face,null).apply {
            val i=addLayer(plate)
            setLayerInset(i,edge,edge,edge,edge)
        }
    }

    fun interactiveSurface(view: View, baseFill: Int, accent: Int, active: Boolean,
                           disabled: Int = baseFill, pressedBlend: Float = .22f,
                           role: Role? = null): android.graphics.drawable.Drawable {
        val style = StudioCardAppearance.resolve(view.context, role)
        val skin=InterfaceSkin.active(view.context)
        if(Island89.on(view.context)&&view is TextView&&view !is android.widget.CompoundButton&&
            view !is android.widget.EditText&&Color.alpha(baseFill)>200&&
            !CameraPreviewStyle.cameraContext(view.context)&&role!=Role.READOUT&&role!=Role.CONSOLE){
            return Island89.skin(view.context,style.fill?:baseFill,skin.border,accent,active,view.tag=="du_primary_action")
        }
        val raised = StudioHardware.on(skin) && skin.flag("keyDepth") && role!=null && Color.alpha(baseFill)>200 &&
            (skin.instrument30!=null || SwitchDesign.raised(view.context))
        val primary = raised && view.tag=="du_primary_action" && role==Role.CAMERA && style.fill==null
        val fill = style.fill ?: when {
            skin.basicLines && Color.alpha(baseFill)>200 -> skin.page
            primary -> skin.primary
            skin.instrument30!=null && Color.alpha(baseFill)>200 && baseFill==DevelopUgandaFivemods8Theme.surfaceRaised -> skin.panel
            raised -> ColorUtils.blendARGB(baseFill,skin.page,skin.depth*.11f)
            else -> baseFill
        }
        val amount=if(skin.basicLines).08f else if(skin.graphite && raised)style.selection*.30f else (style.selection+.045f).coerceAtMost(.35f)
        val selected = if(primary)fill else ColorUtils.blendARGB(fill, accent,amount)
        val face = CardDrawable().apply {
            style.applyTo(this)
            setColor(ColorStateList(
                arrayOf(intArrayOf(-android.R.attr.state_enabled), intArrayOf(android.R.attr.state_pressed),
                    intArrayOf(android.R.attr.state_focused), intArrayOf(android.R.attr.state_selected),
                    intArrayOf(android.R.attr.state_checked), intArrayOf(android.R.attr.state_activated), intArrayOf()),
                intArrayOf(disabled, ColorUtils.blendARGB(fill, accent, pressedBlend),
                    ColorUtils.blendARGB(fill, accent, .30f), selected, selected, selected, if (active) selected else fill)
            ))
        }
        if (!view.isClickable && view !is TextView && !StudioHardware.on(skin)) return face
        val stroke = if (style.pattern == "Hidden") 0 else style.width
        val mask = GradientDrawable().apply {
            setColor(Color.WHITE)
            cornerRadius = (style.radius - stroke).coerceAtLeast(0f)
        }
        val ripple = RippleDrawable(ColorStateList.valueOf(ColorUtils.setAlphaComponent(accent, skin.n("ripple",32,0,90))), face, InsetDrawable(mask, stroke))
        // The bevel is a stateful overlay. Retain the existing ring, ripple mask and accessible view.
        val machined=Color.alpha(fill)>200 && StudioHardware.layer(view,ripple,accent,
            StudioHardware.part(view,role),mask.cornerRadius,stroke,active,skin)
        // A shallow, inset highlight keeps the shared one-dp perimeter and an unshaded finder.
        if (!machined && raised && role!=Role.CONSOLE && role!=Role.READOUT && Color.alpha(fill) > 200) {
            // Thin light and dark lips use solid strokes. No per-button shader buffers.
            val lip = GradientDrawable().apply {
                cornerRadius = mask.cornerRadius
                setColor(Color.TRANSPARENT)
                setStroke((view.resources.displayMetrics.density*.8f).toInt().coerceAtLeast(1),
                    ColorStateList(arrayOf(intArrayOf(android.R.attr.state_pressed),intArrayOf(android.R.attr.state_selected),intArrayOf()),
                        intArrayOf(0x74000000,ColorUtils.setAlphaComponent(accent,130),ColorUtils.setAlphaComponent(Color.WHITE,skin.depth*15))))
            }
            val layer = ripple.addLayer(lip)
            ripple.setLayerInset(layer,stroke,stroke,stroke,stroke+skin.depth-1)
        }
        if(raised && Color.alpha(fill)>200) Relief.decorate(view,skin,role,mask.cornerRadius,stroke,ripple,machined)
        return ripple
    }

    fun refresh(view: View) {
        val binding = view.getTag(R.id.du_card_role) as? Binding ?: return
        val relative = view.isPaddingRelative
        val start = if (relative) view.paddingStart else view.paddingLeft
        val end = if (relative) view.paddingEnd else view.paddingRight
        val top = view.paddingTop
        val bottom = view.paddingBottom
        val skin=InterfaceSkin.active(view.context)
        if(view is TextView && skin.instrument30!=null && view !is android.widget.EditText){
            skin.applyType(view)
            if(view is android.widget.Button){
                view.includeFontPadding=false
                view.gravity=(view.gravity and android.view.Gravity.VERTICAL_GRAVITY_MASK.inv()) or android.view.Gravity.CENTER_VERTICAL
            }
        }
        view.backgroundTintList = null
        view.background = interactiveSurface(view, DevelopUgandaFivemods8Theme.surfaceRaised, binding.accent, binding.active, role = binding.role)
        if(view is TextView && view !is android.widget.EditText && Glass93.on(view.context) &&
            !CameraPreviewStyle.cameraContext(view.context)){
            Finish09.type(view)
            Finish11.action(view,binding.active)
        }
        if (relative) view.setPaddingRelative(start, top, end, bottom)
        else view.setPadding(start, top, end, bottom)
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
}

/** Rotate only secondary guidance. The action and its accessible name stay in place. */
internal class StudioCardCaption(context: Context) : androidx.appcompat.widget.AppCompatTextView(context), Runnable {
    private var lines = emptyList<String>()
    private var index = 0
    private val visibleRect = android.graphics.Rect()
    fun showLines(vararg values: String) {
        lines = values.toList() + StudioCardStyle.prefs(context).getString("extra_captions", "").orEmpty().lineSequence()
            .map { it.trim() }.filter { it.isNotEmpty() }.distinct().toList()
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
