package com.sentongoharuna.pulse

import android.content.Context
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AlertDialog

internal object DevelopUgandaCameraLayout {
    data class Layout(val order: List<Int>, val pinned: Set<Int>, val hidden: Set<Int>, val compact: Boolean)
    private data class ToolRow(val index: Int, val selection: Spinner)

    private fun prefs(context: Context) = context.duSharedPreferences("du_camera_layout", Context.MODE_PRIVATE)

    fun read(context: Context, page: DevelopUgandaCameraPage, count: Int): Layout {
        val prefs = prefs(context)
        fun list(key: String) = prefs.getString("${page.name}_$key", "").orEmpty()
            .split(',').mapNotNull(String::toIntOrNull).filter { it in 0 until count }.distinct()
        return Layout(
            order = (list("order") + (0 until count)).distinct(),
            pinned = list("pinned").toSet(),
            hidden = list("hidden").toSet(),
            compact = prefs.getBoolean("${page.name}_compact", false),
        )
    }

    fun show(
        activity: DevelopUgandaCameraActivity,
        page: DevelopUgandaCameraPage,
        toolNames: List<String>,
        onSaved: () -> Unit,
    ) {
        val layout = read(activity, page, toolNames.size)
        fun dp(value: Int) = (value * activity.resources.displayMetrics.density + 0.5f).toInt()
        val form = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(10), dp(16), dp(10))
        }
        val compact = CheckBox(activity).apply {
            text = "Hide Q console readout"
            setTextColor(DevelopUgandaFivemods8Theme.content)
            isChecked = layout.compact
        }
        form.addView(compact)
        val rows = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        form.addView(rows)
        layout.order.forEach { index ->
            val row = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, dp(8), 0, dp(8))
            }
            row.addView(TextView(activity).apply {
                text = toolNames[index]
                setTextColor(DevelopUgandaFivemods8Theme.content)
            })
            val controls = LinearLayout(activity)
            val selection = Spinner(activity).apply {
                contentDescription = "Visibility for ${toolNames[index]}"
                adapter = ArrayAdapter(activity, android.R.layout.simple_spinner_dropdown_item,
                    listOf("Show", "Pin to top", "Hide"))
                setSelection(when (index) {
                    in layout.hidden -> 2
                    in layout.pinned -> 1
                    else -> 0
                })
            }
            controls.addView(selection, LinearLayout.LayoutParams(0, dp(48), 1f))
            for ((label, direction) in listOf("Up" to -1, "Down" to 1)) {
                controls.addView(Button(activity).apply {
                    text = label
                    isAllCaps = false
                    contentDescription = "Move ${toolNames[index]} $label"
                    setOnClickListener {
                        val from = rows.indexOfChild(row)
                        val to = from + direction
                        if (to in 0 until rows.childCount) {
                            rows.removeViewAt(from)
                            rows.addView(row, to)
                        }
                    }
                }, LinearLayout.LayoutParams(dp(72), dp(48)))
            }
            row.tag = ToolRow(index, selection)
            row.addView(controls)
            rows.addView(row)
        }
        val prefs = prefs(activity)
        val dialog = AlertDialog.Builder(activity)
            .setTitle("Camera layout • ${DevelopUgandaModeProfiles.forPage(page).displayName}")
            .setView(ScrollView(activity).apply { addView(form) })
            .setNegativeButton("Cancel", null)
            .setNeutralButton("Reset") { _, _ ->
                val editor = prefs.edit()
                listOf("order", "pinned", "hidden", "compact").forEach { editor.remove("${page.name}_$it") }
                editor.apply()
                onSaved()
            }
            .setPositiveButton("Save layout") { _, _ ->
                val entries = (0 until rows.childCount).map { rows.getChildAt(it).tag as ToolRow }
                prefs.edit()
                    .putString("${page.name}_order", entries.joinToString(",") { it.index.toString() })
                    .putString("${page.name}_pinned", entries.filter { it.selection.selectedItemPosition == 1 }.joinToString(",") { it.index.toString() })
                    .putString("${page.name}_hidden", entries.filter { it.selection.selectedItemPosition == 2 }.joinToString(",") { it.index.toString() })
                    .putBoolean("${page.name}_compact", compact.isChecked)
                    .apply()
                onSaved()
            }
            .create()
        DevelopUgandaDialogStyler.show(dialog)
    }
}
