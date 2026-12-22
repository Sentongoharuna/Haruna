package com.sentongoharuna.pulse

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.content.Intent

/** Controls for app-owned calls. SIM audio and call state are never exposed here. */
class IslandAppCallsActivity : Activity() {
    private val skin by lazy { IslandMusic21.skin(this) }
    private val prefs by lazy { WorkflowSetup.prefs(this) }
    private lateinit var content: LinearLayout
    private fun dp(n: Int) = px15(n)

    private fun row(text: String, active: Boolean = false, action: (() -> Unit)? = null) {
        val view = TextView(this).apply {
            this.text = text
            textSize = 16f * skin.size / 100f
            setTextColor(if (active) skin.accent else skin.ink)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(10), dp(14), dp(10))
            minHeight = dp(56)
            background = CameraLayout21.face(this@IslandAppCallsActivity, active, skin.corners, skin)
            if (action != null) setOnClickListener { IslandPhone78.feedback(this); action() }
        }
        content.addView(view, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(6) })
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(14), dp(12), dp(14))
            background = plate15(skin.page, skin.border, skin.corners)
        }
        setContentView(ScrollView(this).apply { addView(content) })
        render()
    }

    private fun render() {
        content.removeAllViews()
        row("APP CALLS · ADVANCED", true)
        row("Open LAN app call · paired server") {
            startActivity(Intent(this, IslandLanCallActivity::class.java))
        }
        row(if(DuDirectory.online)"Server connected · "+DuDirectory.available.size+" available" else "Connect with DU Call Server 2.0 on a private hotspot")
        row("Android Telecom · "+IslandAppCallState.controlDevice+" · "+IslandAppCallState.audioRoute)
        row("Live text · Type during a DU call, choose Text only, or open Text options for accessibility and transcript consent.")
        row("Guided setup · speech model and translation") {
            startActivity(Intent(this,IslandLanCallActivity::class.java).putExtra("page","setup"))
        }
        row("Permissions, connection, audio and Telecom diagnostics") {
            startActivity(Intent(this,IslandLanCallActivity::class.java).putExtra("page","diagnostics"))
        }
        row("Privacy · retention and deletion"){
            startActivity(Intent(this,IslandLanCallActivity::class.java).putExtra("page","privacy"))
        }
        row("Spoken captions require everyone’s approval. Translation and speech recognition may make mistakes.")
        row("Business context verifies the server-approved issuer for one call. Open the purpose to report it.")
        row("Notes stay private. Preview the summary, then ask the recipient for permission.")
    }
}
