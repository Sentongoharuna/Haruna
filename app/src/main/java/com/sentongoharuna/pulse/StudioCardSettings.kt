package com.sentongoharuna.pulse

import android.app.Activity
import android.widget.EditText
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog

internal object StudioCardSettings {
    fun show(activity: Activity, initialRole: StudioCardStyle.Role? = null, done: () -> Unit) {
        val theme = DevelopUgandaFivemods8Theme
        val gap = theme.spacingUnitPx.coerceAtLeast(4)
        val body = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(2*gap, gap, 2*gap, gap)
        }
        var scope = initialRole
        var selectedPreview = false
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
        body.addView(ScrollView(activity).apply { addView(controls) }, LinearLayout.LayoutParams(-1, -2))
        fun draw() {
            controls.removeAllViews()
            val role = scope ?: StudioCardStyle.Role.ROUTE
            StudioCardStyle.bind(preview, role, active = selectedPreview)
            preview.background = StudioCardStyle.interactiveSurface(preview, theme.surfaceRaised, theme.accent, selectedPreview, role = scope)
            heading.text = (scope?.label ?: "All cards") + if (selectedPreview) " · Selected" else " · Preview"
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
            field("scope", "Apply to", listOf(null) + StudioCardStyle.Role.entries, scope, { it?.label ?: "All cards" }) { scope = it }
            field("preview", "Preview state", listOf(false, true), selectedPreview, { if (it) "Selected" else "Idle" }) { selectedPreview = it }
            for (part in StudioCardAppearance.Part.entries) {
                val key = StudioCardAppearance.key(scope, part)
                val inherited = "Follow all cards"
                val stored = prefs.getString(key, null)
                val value = stored ?: if (scope == null) part.choices.first() else inherited
                val color = part == StudioCardAppearance.Part.COLOR || part == StudioCardAppearance.Part.FILL
                val options = buildList {
                    if (scope != null) add(inherited)
                    addAll(part.choices)
                    if (color && value.startsWith("#")) add(value)
                    if (color) add("Custom colour…")
                }
                field(part.name.lowercase(), part.label, options, value, { it }) { picked ->
                    when (picked) {
                        inherited -> prefs.edit().remove(key).apply()
                        "Custom colour…" -> {
                            val input = EditText(activity).apply {
                                isSingleLine = true
                                hint = "#506880"
                                setText(stored?.takeIf { it.startsWith("#") }.orEmpty())
                            }
                            val picker = AlertDialog.Builder(activity).setTitle(part.label).setView(input)
                                .setPositiveButton("Apply", null).setNegativeButton("Cancel", null).create()
                            DevelopUgandaDialogStyler.show(picker)
                            picker.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                                val hex = input.text.toString().trim().removePrefix("#")
                                if (!Regex("[0-9a-fA-F]{6}").matches(hex)) input.error = "Enter six colour digits, for example 506880"
                                else {
                                    prefs.edit().putString(key, "#" + hex.uppercase()).apply()
                                    picker.dismiss()
                                    draw()
                                }
                            }
                        }
                        else -> prefs.edit().putString(key, picked).apply()
                    }
                }
            }
            val entryKey = scope?.let { "entry_${it.name}" } ?: "entry_ALL"
            val defaultEntry = if (scope == null) "By card type" else "Follow all cards"
            field("entry", "Entrance motion", listOf(defaultEntry) + StudioCardStyle.Entry.entries.map { it.label },
                StudioCardStyle.Entry.entries.firstOrNull { it.name == prefs.getString(entryKey, null) }?.label ?: defaultEntry, { it }) { choice ->
                prefs.edit().putString(entryKey, StudioCardStyle.Entry.entries.firstOrNull { it.label == choice }?.name).apply()
            }
            field("words", "Changing captions", StudioCardStyle.Words.entries, StudioCardStyle.words(activity), { it.label }) {
                prefs.edit().putString("words", it.name).apply()
            }
            if (StudioCardStyle.words(activity) != StudioCardStyle.Words.STATIC)
                field("seconds", "Time between captions", listOf(4,7,15), StudioCardStyle.interval(activity), { "$it seconds" }) {
                    prefs.edit().putInt("seconds", it).apply()
                }
            controls.addView(Button(activity).apply {
                text = "Edit additional captions"
                DevelopUgandaBroadcastPresentation.workflowAction(this)
                setOnClickListener {
                    val input = EditText(activity).apply {
                        hint = "One caption per line"
                        minLines = 2
                        setText(prefs.getString("extra_captions", ""))
                    }
                    val dialog = AlertDialog.Builder(activity).setTitle("Additional rotating captions").setView(input)
                        .setNegativeButton("Cancel", null).setPositiveButton("Save") { _, _ ->
                            prefs.edit().putString("extra_captions", input.text.toString().trim()).apply()
                            draw()
                        }.create()
                    DevelopUgandaDialogStyler.show(dialog)
                }
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = gap })
            field("badge", "On/off tags", StudioCardStyle.Badge.entries, StudioCardStyle.badge(activity), { it.label }) {
                prefs.edit().putString("badge", it.name).apply()
            }
        }
        draw()
        val dialog = AlertDialog.Builder(activity).setTitle("Card appearance")
            .setView(body)
            .setNeutralButton("Reset outline & fill", null).setPositiveButton("Done", null).create()
        dialog.setOnDismissListener { done() }
        DevelopUgandaDialogStyler.show(dialog)
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
            StudioCardAppearance.reset(activity, scope, allTypes = scope == null)
            draw()
        }
    }
}
