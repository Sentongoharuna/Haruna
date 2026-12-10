package com.sentongoharuna.pulse

import android.app.Activity
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog

internal object StudioCardSettings {
    fun show(activity: Activity, done: () -> Unit) {
        val theme = DevelopUgandaFivemods8Theme
        val gap = theme.spacingUnitPx.coerceAtLeast(4)
        val body = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(2*gap, gap, 2*gap, gap)
        }
        var role = StudioCardStyle.Role.ROUTE
        val prefs = StudioCardStyle.prefs(activity)
        val controls = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        val preview = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(2*gap, 2*gap, 2*gap, 2*gap)
            tag = "studio_card_sample"
        }
        val heading = TextView(activity).apply { WorkflowMenuStyle.heading(this, true); setTextColor(theme.content) }
        val words = StudioCardCaption(activity).apply { WorkflowMenuStyle.description(this) }
        preview.addView(heading)
        preview.addView(words)
        body.addView(preview)
        body.addView(controls)
        fun draw() {
            controls.removeAllViews()
            StudioCardStyle.bind(preview, role)
            heading.text = role.label
            words.showLines("Preview of the selected card style.", "The title stays in place as the caption changes.")
            StudioCardStyle.enter(preview)
            fun <T> field(key: String, title: String, options: List<T>, selected: T, label: (T) -> String, save: (T) -> Unit) {
                controls.addView(Button(activity).apply {
                    tag = "studio_card_field_$key"
                    DevelopUgandaBroadcastPresentation.workflowAction(this)
                    WorkflowMenuStyle.label(this, title, label(selected) + "  ▾")
                    setOnClickListener {
                        val picker = AlertDialog.Builder(activity).setTitle(title)
                            .setSingleChoiceItems(options.map(label).toTypedArray(), options.indexOf(selected)) { dialog, index ->
                                save(options[index])
                                dialog.dismiss()
                                draw()
                            }.setNegativeButton("Cancel", null).create()
                        DevelopUgandaDialogStyler.show(picker)
                    }
                }, LinearLayout.LayoutParams(-1,-2).apply { topMargin = gap })
            }
            field("role", "Card type", StudioCardStyle.Role.entries, role, { it.label }) { role = it }
            field("edge", "Outline · " + role.label, StudioCardStyle.Edge.entries, StudioCardStyle.edge(activity, role), { it.label }) {
                prefs.edit().putString("edge_${role.name}", it.name).apply()
            }
            field("entry", "Entrance · " + role.label, StudioCardStyle.Entry.entries, StudioCardStyle.entry(activity, role), { it.label }) {
                prefs.edit().putString("entry_${role.name}", it.name).apply()
            }
            field("words", "Changing captions", StudioCardStyle.Words.entries, StudioCardStyle.words(activity), { it.label }) {
                prefs.edit().putString("words", it.name).apply()
            }
            if (StudioCardStyle.words(activity) != StudioCardStyle.Words.STATIC)
                field("seconds", "Time between captions", listOf(4,7,15), StudioCardStyle.interval(activity), { "$it seconds" }) {
                    prefs.edit().putInt("seconds", it).apply()
                }
            field("badge", "On/off tags", StudioCardStyle.Badge.entries, StudioCardStyle.badge(activity), { it.label }) {
                prefs.edit().putString("badge", it.name).apply()
            }
        }
        draw()
        val dialog = AlertDialog.Builder(activity).setTitle("Card appearance")
            .setView(ScrollView(activity).apply { addView(body) })
            .setNeutralButton("Reset this type", null).setPositiveButton("Done", null).create()
        dialog.setOnDismissListener { done() }
        DevelopUgandaDialogStyler.show(dialog)
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
            prefs.edit().remove("edge_${role.name}").remove("entry_${role.name}").apply()
            draw()
        }
    }
}
