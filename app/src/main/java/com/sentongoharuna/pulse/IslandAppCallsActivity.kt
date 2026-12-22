package com.sentongoharuna.pulse

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.content.Intent

/** Controls for future app-owned calls. SIM audio and call state are never exposed here. */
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

    private fun option(key: String, title: String, explanation: String) {
        val on = prefs.getBoolean("phone.appCall.$key", false)
        row("$title · ${if (on) "ON" else "OFF"}") {
            AlertDialog.Builder(this).setTitle(title).setMessage(explanation)
                .setNegativeButton("Cancel", null)
                .setPositiveButton(if (on) "Turn off" else "Turn on") { _, _ ->
                    prefs.edit().putBoolean("phone.appCall.$key", !on).apply()
                    render()
                }.show()
        }
    }

    private fun render() {
        content.removeAllViews()
        row("APP CALLS · ADVANCED", true)
        row("Open LAN app call · paired server") {
            startActivity(Intent(this, IslandLanCallActivity::class.java))
        }
        row(if(DuDirectory.online)"Server connected · "+DuDirectory.available.size+" available" else "Connect with DU Call Server 1.3 on a private hotspot")
        row("Android Telecom · "+IslandAppCallState.controlDevice+" · "+IslandAppCallState.audioRoute)
        row("Live text · Type during a DU call, choose Text only, or open Text options for accessibility and transcript consent.")
        option("businessContext", "Verified business context", "Display a signed purpose and identity record only after its signature and registered business key have been verified. Never treat it as network caller verification.")
        option("captions", "Consent-based live captions", "Allow captions only for a future app-owned media stream and only after each participant consents. This does not grant access to SIM call audio.")
        option("translation", "Translate consented captions", "Translate captions from an app-owned call when a language model is available. Speech and translation may contain errors.")
        option("sharedNotes", "Shared call notes", "Offer a summary or action list only after each participant explicitly approves sharing. Local phone notes are never shared automatically.")
        row("Privacy · Call notes stay with this call. Moving a call to your paired device includes the note and messages.")
    }
}
