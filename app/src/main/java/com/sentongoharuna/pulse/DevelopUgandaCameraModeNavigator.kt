package com.sentongoharuna.pulse

import android.app.Activity
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.WindowInsets
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.Toast

/**
 * The one routing table for the five camera faces. The hub uses the same
 * guarded activity targets through its route cards; the strip makes those
 * destinations reachable without returning to the Workflow/Home screen.
 */
object DevelopUgandaCameraModeRoutes {
    fun all(): List<DevelopUgandaModeProfile> = DevelopUgandaModeProfiles.all()

    internal fun guidance(page: DevelopUgandaCameraPage): Pair<String, String> = when (page) {
        DevelopUgandaCameraPage.MAIN -> "Capture photos and video with manual camera controls." to "Open Q for exposure controls or LUTs to preview a look."
        DevelopUgandaCameraPage.LIVE -> "Prepare your feed and start a live broadcast." to "Check the connection and microphone before going live."
        DevelopUgandaCameraPage.TIKTOK -> "Frame and record a vertical short." to "Check the subject’s headroom in the vertical frame."
        DevelopUgandaCameraPage.STATUS -> "Record a short update for sharing." to "Frame your update, then review the take before sharing."
        DevelopUgandaCameraPage.INTERVIEW -> "Frame the speaker and monitor interview audio." to "Check your subject and the microphone before each answer."
    }

    fun launch(activity: Activity, destination: DevelopUgandaModeProfile) {
        // Use the exact guarded Activity routing used by Workflow/Home cards.
        // This is called only after the departing CameraX session has had time
        // to release its hardware surface.
        DevelopUgandaModeProfiles.rememberSelected(activity, destination.page)
        if (DevelopUgandaV270Guidance.safeOpen(activity, destination.destination)) {
            activity.finish()
        }
    }
}

/**
 * The shared, icon-only selector. It is appended as the final child of every
 * camera deck. Its lower safe-area padding is part of the strip, so no screen
 * furniture can render below the five mode glyphs.
 */
object DevelopUgandaCameraModeNavigator {

    // CameraX releases the use cases synchronously, but a physical device can
    // keep its previous surface for a little longer. This bounded pause gives
    // the next mode a clean preview surface without changing either camera
    // engine or any recording profile.
    private const val CAMERA_HANDOFF_SETTLE_MS = 850L

    fun create(
        activity: Activity,
        current: DevelopUgandaCameraPage,
        dp: (Int) -> Int,
        canNavigate: () -> Boolean,
        releaseCamera: () -> Unit
    ): View {
        var handoffInFlight = false
        val outer =
            FrameLayout(activity).apply {
                tag = "fivemods_8_icon_strip"
                // GENERAL IMPROVE 3: the mode navigator is part of the
                // viewfinder, not a blue app-style card. The thin top rule and
                // selected-mode dot carry structure without covering preview.
                setBackgroundColor(DevelopUgandaFivemods8Theme.transparent)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    setOnApplyWindowInsetsListener { view, insets ->
                        view.setPadding(
                            0,
                            0,
                            0,
                            insets.getInsets(WindowInsets.Type.systemBars()).bottom
                        )
                        insets
                    }
                } else {
                    @Suppress("DEPRECATION")
                    setOnApplyWindowInsetsListener { view, insets ->
                        view.setPadding(0, 0, 0, insets.systemWindowInsetBottom)
                        insets
                    }
                }
            }

        outer.addView(
            View(activity).apply {
                setBackgroundColor(DevelopUgandaFivemods8Theme.outlineScrim(53))
            },
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                dp(1),
                Gravity.TOP
            )
        )

        val strip =
            LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                setPadding(dp(8), dp(4), dp(8), dp(4))
            }
        outer.addView(
            strip,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                dp(56),
                Gravity.BOTTOM
            )
        )

        val destinations = DevelopUgandaCameraModeRoutes.all()
        fun chooseMode() {
            if (handoffInFlight) return
            val labels = destinations.map { it.displayName + "\n" + DevelopUgandaCameraModeRoutes.guidance(it.page).first }
            DevelopUgandaDialogStyler.PageBuilder(activity).setTitle("Camera modes")
                .setSingleChoiceItems(labels.toTypedArray(), destinations.indexOfFirst { it.page == current }) { dialog, index ->
                    dialog.dismiss()
                    if (destinations[index].page != current) strip.getChildAt(index).performClick()
                }.setNegativeButton("Close", null).show()
        }
        destinations.forEach { destination ->
            val active = destination.page == current
            val tab =
                DevelopUgandaCameraModeGlyphView(
                    activity = activity,
                    glyph = destination.glyph,
                    active = active,
                    accent = destination.chromeAccentColor,
                    label = if (destination.page == DevelopUgandaCameraPage.TIKTOK) "TikTok" else
                        destination.shortName.lowercase(java.util.Locale.ROOT).replaceFirstChar { it.uppercase() },
                ).apply {
                    contentDescription = DevelopUgandaFivemods12Identity.forPage(destination.page).badge
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) tooltipText = destination.displayName
                    isSelected = active
                    isClickable = !active
                    isFocusable = true
                    androidx.core.view.ViewCompat.setStateDescription(this, if (active) "Current mode" else null)
                    setOnLongClickListener { chooseMode(); true }
                    if (!active) {
                        WorkflowTouch.bind(this, WorkflowTouch.Group.ACTIONS)
                        setOnClickListener {
                            if (handoffInFlight) return@setOnClickListener
                            if (!canNavigate()) {
                                Toast.makeText(
                                    activity,
                                    "Stop recording before changing camera mode",
                                    Toast.LENGTH_SHORT
                                ).show()
                                return@setOnClickListener
                            }

                            // CameraX releases the use cases immediately, but
                            // the physical camera/device surface closes a beat
                            // later. Starting the next mode in the same tap can
                            // leave its PreviewView holding the last frame.
                            WorkflowTouch.action(this, HapticFeedbackConstants.CONFIRM)
                            handoffInFlight = true
                            isEnabled = false
                            DevelopUgandaFiveModesDiagnostics.markSwitchRequested(
                                activity,
                                current,
                                destination.page
                            )
                            releaseCamera()
                            outer.postDelayed(
                                {
                                    if (!activity.isFinishing && !activity.isDestroyed) {
                                        DevelopUgandaCameraModeRoutes.launch(activity, destination)
                                    }
                                },
                                CAMERA_HANDOFF_SETTLE_MS
                            )
                        }
                    }
                }
            strip.addView(
                tab,
                LinearLayout.LayoutParams(
                    0,
                    dp(48),
                    1f
                ).apply {
                    if (destination.page != DevelopUgandaCameraPage.MAIN) {
                        marginStart = dp(8)
                    }
                }
            )
        }

        return outer
    }
}

/** Drawn locally so the five glyphs do not add an icon-library dependency. */
private class DevelopUgandaCameraModeGlyphView(
    activity: Activity,
    private val glyph: DevelopUgandaModeGlyph,
    private val active: Boolean,
    private val accent: Int,
    private val label: String,
) : View(activity) {

    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
    }

    init { CameraControlInk.register(this) }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val unit = minOf(width, height).toFloat()
        if (unit <= 0f) return

        val color =
            if (active) {
                accent
            } else {
                android.graphics.Color.WHITE
            }
        val edge = CameraControlInk.edge(this)
        val thickness = if(edge==ControlOutline.DARK) minOf(1.2f,edge.widthDp)*resources.displayMetrics.density else 0f
        if(thickness>0)drawGlyph(canvas, unit, edge.ink, thickness)
        drawGlyph(canvas, unit, color, 0f)

        if (active) {
            val x = width * .5f
            val y = height * .15f
            val half = unit * .23f
            val radius = unit * .025f
            val inset = thickness / 2
            backgroundPaint.color = edge.ink
            canvas.drawRoundRect(x - half - inset, y - radius - inset, x + half + inset, y + radius + inset,
                radius + inset, radius + inset, backgroundPaint)
            backgroundPaint.color = accent
            canvas.drawRoundRect(x - half, y - radius, x + half, y + radius, radius, radius, backgroundPaint)
        }
        if(!WorkflowSetup.prefs(context).getBoolean("shutter.names",true))return
        labelPaint.textSize = unit * .22f
        val available = (width - thickness * 2).coerceAtLeast(1f)
        val measured = labelPaint.measureText(label)
        if (measured > available) labelPaint.textSize *= available / measured
        val baseline = height - labelPaint.descent() - resources.displayMetrics.density
        labelPaint.color = edge.ink
        labelPaint.style = Paint.Style.STROKE
        labelPaint.strokeWidth = minOf(thickness, resources.displayMetrics.density * 1.6f)
        if(thickness>0)canvas.drawText(label, width * 0.5f, baseline, labelPaint)
        labelPaint.color = color
        labelPaint.style = Paint.Style.FILL
        canvas.drawText(label, width * 0.5f, baseline, labelPaint)
    }

    private fun drawGlyph(canvas: Canvas, unit: Float, color: Int, extra: Float) {
        iconPaint.color = color
        iconPaint.style = Paint.Style.STROKE
        iconPaint.strokeWidth = unit * .065f + extra
        when (glyph) {
            DevelopUgandaModeGlyph.MAIN_CAMERA -> drawCamera(canvas, unit, false)
            DevelopUgandaModeGlyph.LIVE_CAMERA -> drawCamera(canvas, unit, true)
            DevelopUgandaModeGlyph.TIKTOK_NOTE -> drawMusicNote(canvas, unit, extra)
            DevelopUgandaModeGlyph.STATUS_BUBBLE -> drawStatusBubble(canvas, unit, extra)
            DevelopUgandaModeGlyph.INTERVIEW_MIC -> drawMicrophone(canvas, unit)
        }
    }

    private fun drawCamera(canvas: Canvas, u: Float, live: Boolean) {
        val body = RectF(width * 0.25f, height * 0.36f, width * 0.75f, height * 0.68f)
        canvas.drawRoundRect(body, u * 0.07f, u * 0.07f, iconPaint)
        canvas.drawCircle(width * 0.5f, height * 0.52f, u * 0.105f, iconPaint)
        canvas.drawRoundRect(
            RectF(width * 0.36f, height * 0.28f, width * 0.52f, height * 0.38f),
            u * 0.025f,
            u * 0.025f,
            iconPaint
        )
        if (live) {
            canvas.drawArc(
                RectF(width * 0.62f, height * 0.22f, width * 0.94f, height * 0.54f),
                -65f,
                130f,
                false,
                iconPaint
            )
            canvas.drawArc(
                RectF(width * 0.69f, height * 0.29f, width * 0.87f, height * 0.47f),
                -65f,
                130f,
                false,
                iconPaint
            )
        }
    }

    private fun drawMusicNote(canvas: Canvas, u: Float, extra: Float) {
        iconPaint.style = Paint.Style.STROKE
        iconPaint.strokeWidth = u * 0.075f + extra
        canvas.drawLine(width * 0.60f, height * 0.25f, width * 0.60f, height * 0.66f, iconPaint)
        canvas.drawLine(width * 0.60f, height * 0.25f, width * 0.79f, height * 0.31f, iconPaint)
        iconPaint.style = Paint.Style.STROKE
        canvas.drawOval(
            RectF(width * 0.27f, height * 0.59f, width * 0.51f, height * 0.78f),
            iconPaint
        )
    }

    private fun drawStatusBubble(canvas: Canvas, u: Float, extra: Float) {
        val bubble = RectF(width * 0.24f, height * 0.28f, width * 0.76f, height * 0.66f)
        canvas.drawRoundRect(bubble, u * 0.14f, u * 0.14f, iconPaint)
        iconPaint.style = Paint.Style.STROKE
        canvas.drawLine(width * 0.39f, height * 0.66f, width * 0.34f, height * 0.78f, iconPaint)
        canvas.drawLine(width * 0.34f, height * 0.78f, width * 0.49f, height * 0.69f, iconPaint)
        iconPaint.strokeWidth = u * 0.048f + extra
        canvas.drawLine(width * 0.35f, height * 0.47f, width * 0.65f, height * 0.47f, iconPaint)
    }

    private fun drawMicrophone(canvas: Canvas, u: Float) {
        val mic = RectF(width * 0.40f, height * 0.22f, width * 0.60f, height * 0.57f)
        canvas.drawRoundRect(mic, u * 0.12f, u * 0.12f, iconPaint)
        iconPaint.style = Paint.Style.STROKE
        canvas.drawArc(
            RectF(width * 0.31f, height * 0.37f, width * 0.69f, height * 0.73f),
            0f,
            180f,
            false,
            iconPaint
        )
        canvas.drawLine(width * 0.50f, height * 0.73f, width * 0.50f, height * 0.82f, iconPaint)
        canvas.drawLine(width * 0.38f, height * 0.82f, width * 0.62f, height * 0.82f, iconPaint)
    }
}
