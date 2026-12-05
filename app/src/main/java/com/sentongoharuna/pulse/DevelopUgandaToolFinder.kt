package com.sentongoharuna.pulse

import android.app.Activity
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.widget.doAfterTextChanged

internal object DevelopUgandaToolFinder {
    private data class Tool(
        val name: String,
        val keywords: String,
        val destination: Class<out Activity>,
        val page: DevelopUgandaCameraPage? = null,
    )

    fun show(activity: Activity) {
        val tools = DevelopUgandaModeProfiles.all().map { profile ->
            Tool(profile.displayName, "camera shoot record Q tools settings profile", profile.destination, profile.page)
        } + listOf(
            Tool("Story Desk", "plan project shot list", DevelopUgandaV269SmartStoryDeskActivity::class.java),
            Tool("Camera Settings", "setup recording audio focus output", DevelopUgandaV275CameraSettingsActivity::class.java),
            Tool("Workflow Settings", "colors appearance customization motion layout guide", DevelopUgandaV275WorkflowSettingsActivity::class.java),
            Tool("Camera Health", "storage battery temperature permissions", DevelopUgandaCameraHealthActivity::class.java),
            Tool("Field Console", "diagnostics recovery network status", DevelopUgandaFivemods12FieldConsoleActivity::class.java),
            Tool("Recovery Center", "interrupted recording manual scan", DevelopUgandaV276RecoveryCenterActivity::class.java),
            Tool("Lighting and Exposure", "lighting histogram highlights exposure", DevelopUgandaV277LightingExposureActivity::class.java),
            Tool("Brand and Metadata", "title credit story branding", DevelopUgandaBrandMetadataActivity::class.java),
            Tool("Remote Director", "LAN remote monitor", DevelopUgandaV262RemoteDirectorActivity::class.java),
            Tool("Multi-Camera Director", "camera angles sync", DevelopUgandaV263MultiCamDirectorActivity::class.java),
            Tool("Live Cut Director", "switch preview program", DevelopUgandaV264LiveCutDirectorActivity::class.java),
            Tool("Proxy and Sync Review", "review proxy multi camera", DevelopUgandaV265ProxySyncReviewActivity::class.java),
            Tool("Color Studio", "LUT grading looks", DevelopUgandaColorStudioActivity::class.java),
            Tool("Media Vault", "review clips protect search sort organization", DevelopUgandaV274MediaVaultActivity::class.java),
            Tool("Video Editor", "trim assemble branding export presets MP4", DevelopUgandaEditorActivity::class.java),
            Tool("Story Packages", "review packages quality control", DevelopUgandaStoryPackagesActivity::class.java),
            Tool("Delivery Queue", "share upload send", DevelopUgandaDeliveryQueueActivity::class.java),
            Tool("Photo Pro", "still photograph picture", DevelopUgandaPhotoProCameraActivity::class.java),
            Tool("Buildings Camera", "architecture vertical level", DevelopUgandaHorizonCameraActivity::class.java),
            Tool("Night Camera", "dark low light", DevelopUgandaNightIntelligenceCameraActivity::class.java),
            Tool("Full App Deck", "all tools newsroom specialist", DevelopUgandaNewsroomActivity::class.java),
        )
        val root = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            val padding = DevelopUgandaFivemods8Theme.spacingUnitPx * 2
            setPadding(padding, 0, padding, padding)
        }
        val search = EditText(activity).apply {
            hint = "Search camera, audio, export…"
            contentDescription = "Search every tool in this directory"
            setSingleLine()
            setTextColor(DevelopUgandaFivemods8Theme.content)
            setHintTextColor(DevelopUgandaFivemods8Theme.contentDim)
        }
        val list = ListView(activity)
        val empty = TextView(activity).apply {
            text = "No tools match that search."
            setTextColor(DevelopUgandaFivemods8Theme.content)
            visibility = android.view.View.GONE
        }
        root.addView(search)
        root.addView(empty)
        root.addView(list, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
            (activity.resources.displayMetrics.heightPixels * 0.35f).toInt()))
        list.emptyView = empty
        val adapter = object : ArrayAdapter<Tool>(activity, android.R.layout.simple_list_item_1) {
            override fun getView(position: Int, recycled: android.view.View?, parent: ViewGroup): android.view.View =
                (super.getView(position, recycled, parent) as TextView).apply {
                    getItem(position)?.let { text = it.name }
                    setTextColor(DevelopUgandaFivemods8Theme.content)
                }
        }
        list.adapter = adapter
        fun render(query: String) {
            val terms = query.trim().split(Regex("""\s+""")).filter(String::isNotEmpty)
            adapter.clear()
            adapter.addAll(tools.filter { tool ->
                terms.all { term -> tool.name.contains(term, true) || tool.keywords.contains(term, true) }
            })
        }
        render("")
        search.doAfterTextChanged { render(it.toString()) }
        val dialog = AlertDialog.Builder(activity)
            .setTitle("Find a tool")
            .setView(root)
            .setNegativeButton("Close", null)
            .create()
        list.setOnItemClickListener { _, _, position, _ ->
            val tool = adapter.getItem(position) ?: return@setOnItemClickListener
            dialog.dismiss()
            tool.page?.let { DevelopUgandaModeProfiles.rememberSelected(activity, it) }
            DevelopUgandaV270Guidance.safeOpen(activity, tool.destination)
        }
        DevelopUgandaDialogStyler.show(dialog)
    }
}
