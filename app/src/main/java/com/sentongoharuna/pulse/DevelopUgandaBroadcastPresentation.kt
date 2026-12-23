package com.sentongoharuna.pulse

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.RippleDrawable
import android.graphics.drawable.StateListDrawable
import android.provider.Settings
import android.text.Spannable
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.TypefaceSpan
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import java.util.Locale

enum class DevelopUgandaButtonWeight { PRIMARY, SECONDARY, TERTIARY, DESTRUCTIVE }

/**
 * Shared presentation primitives for workflow pages. This object changes view
 * chrome only; it never receives a PreviewView or encoder surface.
 */
object DevelopUgandaBroadcastPresentation {
    private val numericToken = Regex("(?<![A-Za-z])[-+]?\\d+(?:[.,:]\\d+)*(?:%|GB|MB|KB|K|FPS|DBFS|DB|MS|S|M|KM/H)?", RegexOption.IGNORE_CASE)
    private val unitToken = Regex("(?<=\\d)(%|GB|MB|KB|K|FPS|DBFS|DB|MS|MIN|S|M|KM/H)\\b", RegexOption.IGNORE_CASE)

    fun motionLevel(context: Context): DevelopUgandaMotionLevel {
        if (systemReduceMotion(context)) return DevelopUgandaMotionLevel.OFF
        return DevelopUgandaMotionPreferences.level(context)
    }

    fun setMotionLevel(context: Context, level: DevelopUgandaMotionLevel) {
        DevelopUgandaMotionPreferences.setLevel(context, level)
    }

    fun decorate(root: View, profile: DevelopUgandaModeProfile? = null) {
        root.setBackgroundColor(DevelopUgandaFivemods8Theme.surface)
        val clickables = mutableListOf<TextView>()
        walk(root) { view ->
            if (view.tag == LiveCoach.badgeTag) return@walk
            view.elevation = 0f
            view.stateListAnimator = null
            if (view is TextView) {
                view.setShadowLayer(0f, 0f, 0f, DevelopUgandaFivemods8Theme.transparent)
                applyTypography(view)
                if ((view.isClickable || view is Button) && view !is EditText) clickables += view
                if (view.contentDescription.isNullOrBlank()) {
                    view.contentDescription = view.text?.toString()?.replace('\n', ' ')?.trim()
                }
            }
        }
        val primary = clickables.firstOrNull { it.tag == "du_primary_action" }
            ?: clickables.firstOrNull { isPrimaryVerb(it.text?.toString().orEmpty()) }
        clickables.forEach { view ->
            val text = view.text?.toString().orEmpty()
            val weight = when {
                view === primary -> DevelopUgandaButtonWeight.PRIMARY
                isDestructive(text) -> DevelopUgandaButtonWeight.DESTRUCTIVE
                looksLikeStage(text) -> DevelopUgandaButtonWeight.TERTIARY
                else -> DevelopUgandaButtonWeight.SECONDARY
            }
            stylePageAction(
                view,
                weight,
                profile?.chromeAccentColor ?: DevelopUgandaFivemods8Theme.accent,
                view.isSelected || view.isActivated,
            )
        }
        DevelopUgandaFivemods8Theme.enforceTouchTargets(root)
    }

    /** Flat hardware chrome only. Safe for camera pages: no layout or preview properties change. */
    fun flattenChrome(root: View) {
        walk(root) { view ->
            view.elevation = 0f
            view.translationZ = 0f
            view.stateListAnimator = null
            flattenDrawable(view.background)
            if (view is TextView) {
                view.setShadowLayer(0f, 0f, 0f, DevelopUgandaFivemods8Theme.transparent)
            }
        }
    }

    /** Typography-only pass for ordinary pages; it never replaces controls. */
    fun applyReadability(root: View) {
        flattenChrome(root)
        walk(root) { view ->
            if (view is TextView) {
                applyTypography(view)
            }
        }
    }

    /**
     * One ordinary-page instrument pass. Camera activities never call this:
     * their preview and transport remain owned by the dedicated camera UI.
     */
    fun applyInstrumentPage(root: View) {
        root.setBackgroundColor(DevelopUgandaFivemods8Theme.surface)
        flattenChrome(root)
        StudioTracks.install(root)
        walk(root) { view ->
            if (view.getTag(R.id.du_card_role) != null) {
                StudioCardStyle.refresh(view)
            } else if (view is ViewGroup) {
                val face = view.background as? GradientDrawable
                if (face != null && face.shape == GradientDrawable.RECTANGLE && face.cornerRadius > 0f) {
                    StudioCardStyle.applyRing(view.context, face)
                    val fill=face.color?.defaultColor ?: android.graphics.Color.TRANSPARENT
                    val shell=StudioCardStyle.shell(view.context,face,fill)
                    if(shell!==face) view.background=shell
                }
            }
            if (view is TextView) applyTypography(view)
            if (view is EditText) {
                view.background = rounded(
                    DevelopUgandaFivemods8Theme.surfaceRaised,
                    DevelopUgandaFivemods8Theme.outline,
                )
                view.setTextColor(DevelopUgandaFivemods8Theme.content)
                view.setHintTextColor(DevelopUgandaFivemods8Theme.contentDim)
                val pad = DevelopUgandaFivemods8Theme.spacingUnitPx
                view.setPadding(pad, maxOf(1, pad / 2), pad, maxOf(1, pad / 2))
                view.minHeight = 0
                view.minimumHeight = 0
            }
        }
    }

    /** Re-applies instrument semantics after a live ordinary-page value changes. */
    fun refreshDynamicText(view: TextView) {
        if (view is EditText) return
        applyTypography(view)
    }

    /**
     * Gives every ordinary app Button the same workflow-page chrome
     * without replacing its click or touch behaviour. Camera record tallies
     * remain specialised transport controls.
     */
    fun unifyButtons(root: View, profile: DevelopUgandaModeProfile? = null) {
        val buttons = mutableListOf<Button>()
        walk(root) { view ->
            if (
                view is Button &&
                view.text?.isNotBlank() == true &&
                view.tag != "gi4_professional_record_tally"
            ) {
                buttons += view
            }
        }
        val primary = buttons.firstOrNull { it.tag == "du_primary_action" }
            ?: buttons.firstOrNull { isPrimaryVerb(it.text?.toString().orEmpty()) }
        buttons.forEach { button ->
            val value = button.text?.toString().orEmpty()
            val weight = when {
                button === primary -> DevelopUgandaButtonWeight.PRIMARY
                isDestructive(value) -> DevelopUgandaButtonWeight.DESTRUCTIVE
                looksLikeStage(value) -> DevelopUgandaButtonWeight.TERTIARY
                else -> DevelopUgandaButtonWeight.SECONDARY
            }
            styleButtonChromeOnly(
                button,
                weight,
                profile?.chromeAccentColor ?: DevelopUgandaFivemods8Theme.accent,
                button.isSelected || button.isActivated,
            )
        }
    }

    private fun styleButtonChromeOnly(
        button: Button,
        weight: DevelopUgandaButtonWeight,
        accent: Int,
        latched: Boolean,
    ) {
        stylePageAction(button, weight, accent, latched)
    }

    private fun sectionLabel(v:TextView):Boolean {
        val tag=v.tag as? String ?:return false
        return tag=="studio_section_tab" || tag=="studio_section_picker" || tag.startsWith("ui_tab_")
    }

    /** Clear-LUT-style chrome shared by every ordinary-page action. */
    private fun stylePageAction(
        view: TextView,
        weight: DevelopUgandaButtonWeight,
        accent: Int,
        latched: Boolean,
        expandTarget: Boolean = true,
        outdoor: Boolean = false,
    ) {
        if (view is androidx.appcompat.widget.SwitchCompat) return
        if (view.getTag(R.id.du_card_role) != null) { StudioCardStyle.refresh(view); return }
        val sectionTab = sectionLabel(view)
        val fill = if (sectionTab) DevelopUgandaFivemods8Theme.surface else if (outdoor) android.graphics.Color.rgb(8,18,32) else when (weight) {
            DevelopUgandaButtonWeight.PRIMARY -> ColorUtils.blendARGB(DevelopUgandaFivemods8Theme.surfaceRaised, accent, .48f).let { highlight ->
                val background = ColorUtils.compositeColors(highlight, DevelopUgandaFivemods8Theme.surface)
                if (ColorUtils.calculateContrast(DevelopUgandaFivemods8Theme.content, background) >= 4.5) background
                else ColorUtils.blendARGB(DevelopUgandaFivemods8Theme.surfaceRaised, accent, .25f)
            }
            DevelopUgandaButtonWeight.DESTRUCTIVE -> ColorUtils.blendARGB(DevelopUgandaFivemods8Theme.surface, DevelopUgandaFivemods8Theme.record, .12f)
            DevelopUgandaButtonWeight.TERTIARY -> DevelopUgandaFivemods8Theme.transparent
            else -> DevelopUgandaFivemods8Theme.surfaceRaised
        }
        val content = DevelopUgandaFivemods8Theme.content
        view.backgroundTintList = null
        view.background = if (Island89.on(view.context)&&!CameraPreviewStyle.cameraContext(view.context)&&view !is android.widget.CompoundButton) {
            Island89.skin(view.context,fill,DevelopUgandaFivemods8Theme.outline,
                if(weight==DevelopUgandaButtonWeight.DESTRUCTIVE)DevelopUgandaFivemods8Theme.record else accent,
                latched,weight==DevelopUgandaButtonWeight.PRIMARY)
        } else if (sectionTab) {
            // Every page has one uninterrupted perimeter. Selection only changes its ink.
            val skin=InterfaceSkin.active(view.context)
            val mark=skin.stage(view.text.toString())
            val line=if(skin.basicLines)view.context.getColor(R.color.du_outline) else skin.border
            val unit=view.resources.displayMetrics.density
            val weight=if(skin.basicLines)skin.thick else skin.n("ringWidth",1,1,3)
            fun ring(color:Int)=GradientDrawable().apply {
                shape=GradientDrawable.RECTANGLE
                cornerRadius=999f*unit
                setColor(fill)
                setStroke((weight*unit+.5f).toInt().coerceAtLeast(1),color)
            }
            val states=StateListDrawable().apply{
                addState(intArrayOf(-android.R.attr.state_enabled),ring(ColorUtils.setAlphaComponent(line,100)))
                addState(intArrayOf(android.R.attr.state_pressed),ring(skin.ink))
                addState(intArrayOf(android.R.attr.state_focused),ring(skin.ink))
                addState(intArrayOf(android.R.attr.state_selected),ring(mark))
                addState(intArrayOf(),ring(line))
            }
            view.paintFlags=view.paintFlags and android.graphics.Paint.UNDERLINE_TEXT_FLAG.inv()
            RippleDrawable(ColorStateList.valueOf(ColorUtils.setAlphaComponent(content,34)),states,null)
        } else {
            StudioCardStyle.interactiveSurface(view, fill, accent, latched, DevelopUgandaFivemods8Theme.surface,
                if (outdoor) .42f else .22f)
        }
        view.setTextColor(ColorStateList(
            arrayOf(intArrayOf(-android.R.attr.state_enabled), intArrayOf()),
            intArrayOf(DevelopUgandaFivemods8Theme.contentDim, content),
        ))
        DevelopUgandaFivemods8Theme.applyTypeScale(view, 13f)
        val pad = DevelopUgandaFivemods8Theme.spacingUnitPx
        view.setPadding(pad, maxOf(1, pad / 2), pad, maxOf(1, pad / 2))
        view.minHeight = 0
        view.minimumHeight = 0
        view.isAllCaps = false
        view.stateListAnimator = null
        view.elevation = 0f
        view.translationZ = 0f
        WorkflowTouch.bind(view)
        if (expandTarget) DevelopUgandaFivemods8Theme.expandTouchTarget(view)
    }

    /** Workflow-page styling for controls laid out inside the camera or a guide. */
    internal fun workflowAction(view: TextView, primary: Boolean = false,
                                accent: Int = DevelopUgandaFivemods8Theme.accent) {
        val theme = DevelopUgandaFivemods8Theme
        view.backgroundTintList = null
        stylePageAction(view, if (primary) DevelopUgandaButtonWeight.PRIMARY else DevelopUgandaButtonWeight.SECONDARY,
            accent, latched = false, expandTarget = false,
            outdoor = CameraButtonSetup.get(view.context,CameraButtonSetup.Option.LOOK) == "Outdoor")
        view.setTextColor(ColorStateList(
            arrayOf(intArrayOf(-android.R.attr.state_enabled), intArrayOf()),
            intArrayOf(ColorUtils.setAlphaComponent(theme.contentDim, 145), theme.content)))
        if (!sectionLabel(view) && CameraPreviewStyle.cameraContext(view.context)) CameraPreviewStyle.action(view, accent, primary)
        view.minHeight = theme.touchMinimumPx
        view.minimumHeight = theme.touchMinimumPx
        view.isFocusable = true
    }

    internal fun workflowPanel(fill: Int = DevelopUgandaFivemods8Theme.surface,
                               edge: Int = DevelopUgandaFivemods8Theme.outline) = rounded(fill, edge)

    /** Dialog actions use the same outlined control language as workflow pages. */
    fun styleDialogAction(view: TextView, accent: Int, primary: Boolean) {
        val text = view.text?.toString().orEmpty()
        val weight = when {
            isDestructive(text) -> DevelopUgandaButtonWeight.DESTRUCTIVE
            primary -> DevelopUgandaButtonWeight.PRIMARY
            else -> DevelopUgandaButtonWeight.SECONDARY
        }
        stylePageAction(view, weight, accent, latched = false)
    }

    fun styleButton(
        view: TextView,
        weight: DevelopUgandaButtonWeight,
        modeAccent: Int = DevelopUgandaFivemods8Theme.accent,
        disabledReason: String? = null,
        latched: Boolean = false,
        busy: Boolean = false,
    ) {
        view.isSelected = latched
        styleActionSurface(view, weight, modeAccent, latched)
        view.setTextColor(DevelopUgandaFivemods8Theme.content)
        val pad = DevelopUgandaFivemods8Theme.spacingUnitPx
        view.setPadding(pad, maxOf(1, pad / 2), pad, maxOf(1, pad / 2))
        view.isAllCaps = false
        val baseDescription = view.text?.toString()?.replace('\n', ' ')?.trim().orEmpty()
        view.contentDescription = buildString {
            append(baseDescription)
            if (latched) append(". On")
            if (busy) append(". Working")
            disabledReason?.takeIf { it.isNotBlank() }?.let { append(". Disabled: ").append(it) }
        }
        if (!view.isEnabled && !disabledReason.isNullOrBlank() && !baseDescription.contains(disabledReason, true)) {
            view.text = "$baseDescription\n$disabledReason"
        }
    }

    fun styleActionSurface(
        view: View,
        weight: DevelopUgandaButtonWeight,
        modeAccent: Int = DevelopUgandaFivemods8Theme.accent,
        latched: Boolean = false,
    ) {
        if (view is TextView && !CameraPreviewStyle.cameraContext(view.context)) {
            stylePageAction(view, weight, modeAccent, latched)
            return
        }
        if (view is ViewGroup && !CameraPreviewStyle.cameraContext(view.context)) {
            val role = if (WorkflowTouch.group(view) == WorkflowTouch.Group.SETTINGS) StudioCardStyle.Role.SETTING else StudioCardStyle.Role.ROUTE
            StudioCardStyle.bind(view, role, modeAccent, latched || weight == DevelopUgandaButtonWeight.PRIMARY)
            DevelopUgandaFivemods8Theme.expandTouchTarget(view)
            return
        }
        val resolvedFill = if (weight == DevelopUgandaButtonWeight.TERTIARY && !latched)
            DevelopUgandaFivemods8Theme.transparent else DevelopUgandaFivemods8Theme.surfaceRaised
        val border = when {
            weight == DevelopUgandaButtonWeight.DESTRUCTIVE -> DevelopUgandaFivemods8Theme.record
            latched || weight == DevelopUgandaButtonWeight.PRIMARY -> modeAccent
            weight == DevelopUgandaButtonWeight.TERTIARY -> DevelopUgandaFivemods8Theme.transparent
            else -> DevelopUgandaFivemods8Theme.outline
        }
        view.background = if(Island89.on(view.context)&&!CameraPreviewStyle.cameraContext(view.context)&&android.graphics.Color.alpha(resolvedFill)>200)
            Island89.skin(view.context,resolvedFill,border,modeAccent,latched) else RippleDrawable(
            ColorStateList.valueOf(ColorUtils.setAlphaComponent(DevelopUgandaFivemods8Theme.content, 56)),
            rounded(resolvedFill, border),
            null,
        ).also { key->
            if(android.graphics.Color.alpha(resolvedFill)>200)StudioHardware.layer(view,key,modeAccent,
                StudioHardware.Part.KEY,DevelopUgandaFivemods8Theme.radiusPx.toFloat(),
                view.resources.displayMetrics.density.toInt().coerceAtLeast(1),latched)
        }
        DevelopUgandaFivemods8Theme.expandTouchTarget(view)
        view.stateListAnimator = null
        view.elevation = 0f
        WorkflowTouch.bind(view)

    }

    fun thresholdColor(value: Double?, cautionBelow: Double, alarmBelow: Double): Int = when {
        value == null -> DevelopUgandaFivemods8Theme.contentDim
        value <= alarmBelow -> DevelopUgandaFivemods8Theme.record
        value <= cautionBelow -> DevelopUgandaFivemods8Theme.warning
        else -> DevelopUgandaFivemods8Theme.content
    }

    fun rejected(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.REJECT)
    }

    private fun applyTypography(view: TextView) {
        val raw = view.text?.toString().orEmpty()
        val numericMatches = numericToken.findAll(raw).toList()
        val telemetry = view.tag == "du_telemetry_value" ||
            view is DevelopUgandaLiveMetricTextView ||
            (numericMatches.size == 1 && numericMatches.single().value == raw.trim())
        val requested = when {
            view.tag == "du_record_tally" -> 40f
            view.tag == "du_hero_value" -> 22f
            view is Button -> 13f
            view.tag == "du_page_title" -> 21f
            view.tag == "du_section_label" -> 14f
            raw.startsWith("develop.uganda", ignoreCase = true) -> 13f
            telemetry -> 13f
            view.typeface?.isBold == true && raw.length < 54 -> 14f
            else -> 13f
        }
        if (view.tag == "du_page_title") WorkflowMenuStyle.heading(view)
        else DevelopUgandaFivemods8Theme.applyTypeScale(view, requested)
        view.includeFontPadding = false
        view.setLineSpacing(0f, if (view !is Button && !telemetry && raw.length > 55) 1.12f else 1f)
        if (view.tag == "du_section_label") {
            androidx.core.view.ViewCompat.setAccessibilityHeading(view, true)
            view.letterSpacing = 0.02f
            view.setTextColor(DevelopUgandaFivemods8Theme.contentDim)
        }
        if (numericMatches.isNotEmpty()) {
            val styled = SpannableString(view.text)
            if (telemetry) {
                view.typeface = Typeface.create(
                    Typeface.MONOSPACE,
                    if (view.typeface?.isBold == true) Typeface.BOLD else Typeface.NORMAL,
                )
            } else {
                numericMatches.forEach { match ->
                    styled.setSpan(
                        TypefaceSpan("monospace"),
                        match.range.first,
                        match.range.last + 1,
                        Spannable.SPAN_EXCLUSIVE_EXCLUSIVE,
                    )
                }
            }
            unitToken.findAll(raw).forEach { match ->
                styled.setSpan(RelativeSizeSpan(0.72f), match.range.first, match.range.last + 1, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                styled.setSpan(ForegroundColorSpan(DevelopUgandaFivemods8Theme.contentDim), match.range.first, match.range.last + 1, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            view.text = styled
        }
        if (view.tag == "du_state_value") applyStateColor(view, raw)
    }

    private fun applyStateColor(view: TextView, raw: String) {
        val upper = raw.uppercase(Locale.US)
        val color = when {
            listOf("CRITICAL", "EMERGENCY", "SHUTDOWN", "FAILED", "FAILURE", "REFUSED", "ERROR", "CORRUPT", "UNSAFE")
                .any(upper::contains) -> DevelopUgandaFivemods8Theme.record
            listOf("SEVERE", "WARNING", "WARN", "MODERATE", "LOW", "DEGRADED", "NEEDS CHECK", "INCOMPLETE", "INTERRUPTED")
                .any(upper::contains) -> DevelopUgandaFivemods8Theme.warning
            listOf("UNKNOWN", "UNAVAILABLE", "ABSENT", "NO DATA", "NOT RUN")
                .any(upper::contains) -> DevelopUgandaFivemods8Theme.contentDim
            else -> DevelopUgandaFivemods8Theme.content
        }
        view.setTextColor(color)
    }

    private fun flattenDrawable(drawable: Drawable?) {
        when (drawable) {
            is StudioCardStyle.CardDrawable -> return
            is GradientDrawable -> drawable.cornerRadius = DevelopUgandaFivemods8Theme.radiusPx.toFloat()
            is LayerDrawable -> for (index in 0 until drawable.numberOfLayers) {
                flattenDrawable(drawable.getDrawable(index))
            }
        }
    }

    private fun systemReduceMotion(context: Context): Boolean = runCatching {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.TRANSITION_ANIMATION_SCALE, 1f) == 0f
    }.getOrDefault(false)

    private fun rounded(fill: Int, border: Int): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = DevelopUgandaFivemods8Theme.radiusPx.toFloat()
        setColor(fill)
        if (border != DevelopUgandaFivemods8Theme.transparent) {
            setStroke(maxOf(1, DevelopUgandaFivemods8Theme.spacingUnitPx / 8), border)
        }
    }

    private fun walk(view: View, action: (View) -> Unit) {
        if(view is Workflow59 || view is StageTab59)return
        // Media3 draws the skip arrows in its button backgrounds and the duration as text.
        if (view is androidx.media3.ui.PlayerView || view.tag=="engine20_sheet" || view.tag=="live21_sheet") return
        action(view)
        if (view is ViewGroup) for (index in 0 until view.childCount) walk(view.getChildAt(index), action)
    }

    private fun isPrimaryVerb(text: String): Boolean {
        val first = text.trim().substringBefore(' ').substringBefore('\n').uppercase(Locale.US)
        return first in setOf("START", "OPEN", "LOCK", "SEND", "VERIFY", "SHOOT", "RECORD")
    }

    private fun isDestructive(text: String): Boolean {
        val upper = text.uppercase(Locale.US)
        return upper.contains("DELETE") || upper.contains("CLEAR") || upper.contains("STOP") || upper.contains("DISCARD")
    }

    private fun looksLikeStage(text: String): Boolean {
        val upper = text.uppercase(Locale.US)
        return Regex("^\\d+\\s+(READY|LIGHT|SOUND|FRAME|TRACK|RECORD|PROTECT|RATE|PREPARE|SHOOT|DIRECT|REVIEW|DELIVER)").containsMatchIn(upper)
    }
}
