package com.sentongoharuna.pulse

import android.app.Activity
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import androidx.appcompat.app.AlertDialog
import com.sentongoharuna.pulse.WorkflowTouch.Group
import com.sentongoharuna.pulse.WorkflowTouch.Setting

internal object WorkflowTouchSettings {
    fun show(activity: Activity) {
        val theme = DevelopUgandaFivemods8Theme
        var group = Group.ALL
        val gap = theme.spacingUnitPx
        val body = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(2 * gap, gap, 2 * gap, gap)
        }
        fun button(id: String, title: String) = Button(activity).apply {
            tag = id
            text = title
            DevelopUgandaBroadcastPresentation.workflowAction(this)
            WorkflowTouch.bind(this, Group.SETTINGS)
            minWidth = 0
            minimumWidth = 0
        }
        val tags = mutableMapOf<Group, Button>()
        val fields = mutableMapOf<Setting, Button>()
        val preview = button("feedback_preview", "Try this feedback")
        fun refresh() {
            tags.forEach { (id, button) ->
                button.isSelected = id == group
                button.text = if (button.isSelected) "✓ #${id.label}" else "#${id.label}"
                button.contentDescription = id.label
            }
            fields.forEach { (setting, button) ->
                val chosen = WorkflowTouch.value(activity, group, setting)
                val inherited = group != Group.ALL && WorkflowTouch.stored(activity, group, setting) == null
                WorkflowMenuStyle.label(button, setting.title, if (inherited) "$chosen · From All  ▾" else "$chosen  ▾")
            }
            WorkflowTouch.bind(preview, group)
        }

        val columns = if (activity.resources.configuration.screenWidthDp >= 440 &&
            activity.resources.configuration.fontScale < 1.3f) 3 else 2
        Group.entries.chunked(columns).forEach { groups ->
            val row = LinearLayout(activity)
            body.addView(row)
            groups.forEach { id ->
                val chip = button("feedback_tag_" + id.name, id.label)
                tags[id] = chip
                chip.setOnClickListener { group = id; refresh() }
                row.addView(chip, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(gap/4, 0, gap/4, gap/2) })
            }
        }
        Setting.entries.forEach { setting ->
            val field = button("feedback_field_" + setting.name, setting.title)
            fields[setting] = field
            field.setOnClickListener {
                val inherit = "Use All"
                val options = if (group == Group.ALL) setting.options else listOf(inherit) + setting.options
                val current = if (group == Group.ALL) WorkflowTouch.value(activity, group, setting)
                    else WorkflowTouch.stored(activity, group, setting) ?: inherit
                val picker = AlertDialog.Builder(activity).setTitle(setting.title + " · #" + group.label)
                    .setSingleChoiceItems(options.toTypedArray(), options.indexOf(current)) { dialog, index ->
                        WorkflowTouch.set(activity, group, setting, options[index].takeUnless { it == inherit })
                        dialog.dismiss()
                        refresh()
                    }.setNegativeButton("Cancel", null).create()
                DevelopUgandaDialogStyler.show(picker)
            }
            body.addView(field, LinearLayout.LayoutParams(-1, -2).apply { topMargin = gap / 2 })
        }
        preview.gravity = Gravity.CENTER
        preview.setOnClickListener {
            WorkflowTouch.action(preview)
            // TalkBack can activate the preview without sending a physical press.
            if (!preview.isPressed && !WorkflowTouch.recentPress(preview)) {
                preview.isPressed = true
                preview.postDelayed({ preview.isPressed = false }, 75L)
            }
        }
        body.addView(preview, LinearLayout.LayoutParams(-1, -2).apply { topMargin = gap * 2 })
        refresh()
        val dialog = AlertDialog.Builder(activity).setTitle("Touch feedback")
            .setView(ScrollView(activity).apply { addView(body) }).setPositiveButton("Done", null)
            .setNeutralButton("Reset tag", null).create()
        DevelopUgandaDialogStyler.show(dialog)
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
            Setting.entries.forEach { WorkflowTouch.set(activity, group, it, null) }
            refresh()
        }
    }
}
