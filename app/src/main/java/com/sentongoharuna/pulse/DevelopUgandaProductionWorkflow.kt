package com.sentongoharuna.pulse

import android.app.Activity
import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

internal object DevelopUgandaProductionWorkflow {
    enum class Stage(val title: String, val detail: String) {
        PLAN("Plan", "Name the story and choose the next shot."),
        SETUP("Set up", "Check camera, audio, lighting and recording output."),
        SHOOT("Shoot", "Open the selected camera mode and record a take."),
        REVIEW("Review", "Play, rate or protect a clip in Media Vault."),
        EDIT("Edit", "Trim, choose your export settings and save a copy."),
        DELIVER("Deliver", "Share in the Editor or manage queued uploads."),
    }

    const val EDIT_URI = "develop_uganda_edit_uri"
    const val EDIT_LABEL = "develop_uganda_edit_label"

    fun open(activity: Activity, stage: Stage) {
        val destination = when (stage) {
            Stage.PLAN -> DevelopUgandaV269SmartStoryDeskActivity::class.java
            Stage.SETUP -> DevelopUgandaV275CameraSettingsActivity::class.java
            Stage.SHOOT -> DevelopUgandaModeProfiles.selected(activity).destination
            Stage.REVIEW -> DevelopUgandaV274MediaVaultActivity::class.java
            Stage.EDIT -> DevelopUgandaEditorActivity::class.java
            Stage.DELIVER -> DevelopUgandaDeliveryQueueActivity::class.java
        }
        DevelopUgandaV270Guidance.safeOpen(activity, destination)
    }

    fun editClip(activity: Activity, uri: Uri, label: String) {
        if (uri.scheme != "content" && uri.scheme != "file") {
            Toast.makeText(activity, "This clip has no local video to edit", Toast.LENGTH_SHORT).show()
            return
        }
        activity.startActivity(Intent(activity, DevelopUgandaEditorActivity::class.java).apply {
            data = uri
            clipData = ClipData.newRawUri(label, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            putExtra(EDIT_URI, uri.toString())
            putExtra(EDIT_LABEL, label)
        })
    }

    fun reviewClip(activity: Activity, clip: DevelopUgandaV274MediaVaultStore.Clip) {
        activity.startActivity(Intent(activity, DevelopUgandaStoryPlayerActivity::class.java).apply {
            putExtra(DevelopUgandaStoryPlayerActivity.EXTRA_DIRECT_URI, clip.uri)
            putExtra(DevelopUgandaStoryPlayerActivity.EXTRA_DIRECT_LABEL, clip.displayTitle.ifBlank { clip.name })
            putExtra(DevelopUgandaStoryPlayerActivity.EXTRA_TAKE_ID, clip.name)
        })
    }

    fun stepLabel(activity: Activity, stage: Stage): TextView = TextView(activity).apply {
        val theme = DevelopUgandaFivemods8Theme
        text = "${stage.ordinal + 1} / ${Stage.entries.size}  ·  ${stage.title}\n${stage.detail}"
        theme.applyTypeScale(this, 13f)
        setTextColor(theme.content)
        val padding = theme.spacingUnitPx
        setPadding(padding, padding, padding, padding)
        setBackgroundColor(theme.surfaceRaised)
        layoutParams = LinearLayout.LayoutParams(-1, -2)
        tag = DevelopUgandaAdaptivePageLayout.TAG_FULL_SPAN
    }
}
