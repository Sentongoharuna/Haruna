package com.sentongoharuna.pulse

import android.app.Activity
import android.content.ClipData
import android.content.Context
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
        if (DevelopUgandaV270Guidance.safeOpen(activity, destination) && stage == Stage.SETUP) {
            prefs(activity).edit().putString("last_setup_story",
                DevelopUgandaV269StoryDeskStore.storyTitle(activity)).apply()
        }
    }

    private fun prefs(context: Context) =
        context.duSharedPreferences("du_workflow_coach", Context.MODE_PRIVATE)

    data class Suggestion(
        val stage: Stage,
        val explanation: String,
        val clip: DevelopUgandaV274MediaVaultStore.Clip? = null,
        val exportUri: Uri? = null,
    )

    fun rememberExport(context: Context, source: Uri?, export: Uri) {
        if (source == null) return
        prefs(context).edit().putString("source_uri", source.toString())
            .putString("export_uri", export.toString()).apply()
    }

    fun suggestion(context: Context): Suggestion {
        val latest = DevelopUgandaV274MediaVaultStore.clips(context).firstOrNull()
        val state = prefs(context)
        val savedExport = state.getString("export_uri", null)?.takeIf { it.isNotBlank() }
        if (latest != null && savedExport != null && state.getString("source_uri", null) == latest.uri) {
            return Suggestion(Stage.DELIVER, "Your latest take has a finished export.", exportUri = Uri.parse(savedExport))
        }
        if (DevelopUgandaDeliveryQueue.items(context).any { it.state != DevelopUgandaDeliveryState.DELIVERED }) {
            return Suggestion(Stage.DELIVER, "There is a delivery in your queue.")
        }
        if (latest != null) {
            return when (latest.rating) {
                "KEEP", "BEST" -> Suggestion(Stage.EDIT, "Open your rated take in the editor.", clip = latest)
                "RETAKE" -> Suggestion(Stage.SHOOT, "Your latest take is marked for a retake.")
                else -> Suggestion(Stage.REVIEW, "Review and rate your latest take in Media Vault.")
            }
        }
        val storyTitle = DevelopUgandaV269SmartStoryDeskStore.storyTitle(context)
        if (storyTitle.isBlank()) return Suggestion(Stage.PLAN, "Name your story and choose your first shot.")
        if (state.getString("last_setup_story", null) != storyTitle) {
            return Suggestion(Stage.SETUP, "Your story is saved. Check camera and audio settings.")
        }
        return Suggestion(Stage.SHOOT, "Open ${DevelopUgandaModeProfiles.selected(context).displayName} to record the next shot.")
    }

    fun follow(activity: Activity, suggestion: Suggestion) {
        val export = suggestion.exportUri
        val clip = suggestion.clip
        if (export != null) {
            // Never share the original if the saved copy has been moved or deleted.
            val readable = runCatching {
                activity.contentResolver.openAssetFileDescriptor(export, "r")?.use { true } ?: false
            }.getOrDefault(false)
            if (readable) {
                activity.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                    type = "video/mp4"
                    clipData = ClipData.newRawUri("Finished video", export)
                    putExtra(Intent.EXTRA_STREAM, export)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }, "Share finished video"))
                return
            }
            prefs(activity).edit().remove("source_uri").remove("export_uri").apply()
            Toast.makeText(activity, "Export is unavailable. Open the editor to make a copy.",
                Toast.LENGTH_SHORT).show()
            open(activity, Stage.EDIT)
        } else if (clip != null) {
            editClip(activity, Uri.parse(clip.uri), clip.displayTitle.ifBlank { clip.name })
        } else {
            open(activity, suggestion.stage)
        }
    }

    fun showGuide(activity: Activity) {
        val stages = Stage.entries
        val dialog = androidx.appcompat.app.AlertDialog.Builder(activity)
            .setTitle("Workflow guide")
            .setItems(stages.map { "${it.ordinal + 1}. ${it.title} — ${it.detail}" }.toTypedArray()) { _, index ->
                open(activity, stages[index])
            }
            .setNegativeButton("Close", null)
            .create()
        DevelopUgandaDialogStyler.show(dialog)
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
