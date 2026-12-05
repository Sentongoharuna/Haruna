package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import androidx.appcompat.app.AlertDialog

internal object DevelopUgandaWorkspaceOptions {
    enum class Area(val title: String) {
        HOME("Customize Home"), EDITOR("Customize Editor Workspace"), VAULT("Customize Clip Cards"),
    }

    enum class Option(val area: Area, val title: String, val default: Boolean = true) {
        HOME_DETAILED(Area.HOME, "Use full dashboard on Home", false),
        HOME_COACH(Area.HOME, "Show the next-step coach", false),
        HOME_CAMERA(Area.HOME, "Main Camera shortcut", false),
        HOME_EDITOR(Area.HOME, "Video Editor shortcut", false),
        HOME_VAULT(Area.HOME, "Media Vault shortcut", false),
        HOME_CONSOLE(Area.HOME, "Production console", false),
        HOME_TELEMETRY(Area.HOME, "Advanced status and workflow panels", false),
        HOME_SPECIALIST(Area.HOME, "Specialist video cameras", false),
        HOME_PHOTO(Area.HOME, "Photo cameras", false),
        EDITOR_ASSEMBLY(Area.EDITOR, "Multi-clip assembly controls"),
        EDITOR_SAVED(Area.EDITOR, "Play, share and load saved edits"),
        EDITOR_SOCIAL(Area.EDITOR, "TikTok and Reels export shortcuts"),
        VAULT_IDENTITY(Area.VAULT, "Camera mode badge"),
        VAULT_SLATE(Area.VAULT, "Project, camera, scene and take"),
        VAULT_STATS(Area.VAULT, "Duration, file size and output type"),
        VAULT_WARNINGS(Area.VAULT, "Recording health and warning details"),
    }

    private fun prefs(context: Context) = context.duSharedPreferences("du_workspace_options", Context.MODE_PRIVATE)

    fun visible(context: Context, option: Option): Boolean =
        prefs(context).getBoolean(option.name, option.default)

    fun setVisible(context: Context, option: Option, visible: Boolean) {
        prefs(context).edit().putBoolean(option.name, visible).apply()
    }

    fun snapshot(context: Context, area: Area): List<Boolean> =
        Option.entries.filter { it.area == area }.map { visible(context, it) }

    fun show(activity: Activity, area: Area, onSaved: () -> Unit) {
        val options = Option.entries.filter { it.area == area }
        val enabled = options.map { visible(activity, it) }.toBooleanArray()
        val dialog = AlertDialog.Builder(activity)
            .setTitle(area.title)
            .setMultiChoiceItems(options.map { it.title }.toTypedArray(), enabled) { _, index, checked ->
                enabled[index] = checked
            }
            .setNegativeButton("Cancel", null)
            .setNeutralButton("Reset") { _, _ ->
                val editor = prefs(activity).edit()
                options.forEach { editor.remove(it.name) }
                editor.apply()
                onSaved()
            }
            .setPositiveButton("Save") { _, _ ->
                val editor = prefs(activity).edit()
                options.forEachIndexed { index, option -> editor.putBoolean(option.name, enabled[index]) }
                editor.apply()
                onSaved()
            }
            .create()
        DevelopUgandaDialogStyler.show(dialog)
    }
}
