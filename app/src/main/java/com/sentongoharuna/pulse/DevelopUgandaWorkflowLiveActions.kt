package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView

/** Workflow shortcuts open the operator controls and leave capture under their normal controls. */
internal object DevelopUgandaWorkflowLiveActions {
    private val navy = Color.rgb(15, 27, 61)
    private val pink = Color.rgb(255, 61, 139)
    private val white = Color.WHITE

    enum class Placement { HUB, GUIDED, SETTINGS, STORY }

    fun panel(activity: Activity, placement: Placement): LinearLayout {
        fun dp(value: Int) = (value * activity.resources.displayMetrics.density + 0.5f).toInt()
        fun shape(fill: Int, stroke: Int) = GradientDrawable().apply {
            setColor(fill)
            cornerRadius = dp(12).toFloat()
            setStroke(dp(1), stroke)
        }
        fun label(value: String, size: Float) = TextView(activity).apply {
            text = value
            textSize = size
            setTextColor(white)
        }
        val status = label("", 13f).apply {
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
            setPadding(0, dp(6), 0, dp(4))
        }
        fun refreshConnection(announce: Boolean = false) {
            val network = DevelopUgandaFivemods12Preflight.network(activity)
            status.text = "Network • ${network.stateLabel}\n${network.reason}"
            status.contentDescription = status.text
            if (announce) android.widget.Toast.makeText(activity, network.reason, android.widget.Toast.LENGTH_SHORT).show()
        }
        val panel = object : LinearLayout(activity) {
            override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
                super.onWindowFocusChanged(hasWindowFocus)
                if (hasWindowFocus) refreshConnection()
            }
        }.apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = shape(navy, Color.argb(100, 255, 255, 255))
        }
        panel.addView(label("Live actions", 17f).apply { typeface = Typeface.DEFAULT_BOLD })
        panel.addView(status)
        refreshConnection()

        fun action(title: String, primary: Boolean = false, run: () -> Unit) {
            // Use a native clickable label with button semantics and the workflow palette.
            val button = object : TextView(activity) {
                override fun getAccessibilityClassName(): CharSequence = android.widget.Button::class.java.name
            }.apply {
                text = title
                textSize = 14f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                minimumHeight = dp(48)
                isFocusable = true
                setPadding(dp(12), dp(8), dp(12), dp(8))
                setTextColor(if (primary) navy else white)
                tag = "du_workflow_live_action"
                background = RippleDrawable(
                    ColorStateList.valueOf(Color.argb(52, 255, 255, 255)),
                    shape(if (primary) pink else navy, if (primary) pink else white),
                    null,
                )
                setOnClickListener { run() }
            }
            panel.addView(button, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(6) })
        }

        val openCamera = {
            DevelopUgandaV270Guidance.safeOpen(activity, DevelopUgandaLiveActivity::class.java)
            Unit
        }
        val openSetup = {
            activity.startActivity(Intent(activity, DevelopUgandaRtmpsLiveActivity::class.java)
                .putExtra(DevelopUgandaRtmpsLiveActivity.EXTRA_OPEN_BROADCAST_SETUP, true))
        }
        when (placement) {
            Placement.HUB -> {
                action("Open Live Camera", primary = true, run = openCamera)
                action("Broadcast Setup", run = openSetup)
                action("Check Connection") { refreshConnection(announce = true) }
            }
            Placement.GUIDED, Placement.STORY -> {
                action("Open Live Camera", run = openCamera)
                action("Review Recordings") {
                    DevelopUgandaV270Guidance.safeOpen(activity, DevelopUgandaV274MediaVaultActivity::class.java)
                }
            }
            Placement.SETTINGS -> {
                action("Broadcast Setup", primary = true, run = openSetup)
                action("Check Connection") { refreshConnection(announce = true) }
            }
        }
        return panel
    }
}
