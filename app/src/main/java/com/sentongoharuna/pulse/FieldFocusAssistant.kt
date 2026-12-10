package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.graphics.Color

internal object FieldFocusAssistant {
    private fun prefs(c: Context) = c.duSharedPreferences("develop_uganda_v251_pro_assist", Context.MODE_PRIVATE)
    fun mode(c: Context): Int {
        val p = prefs(c)
        return p.getInt("monitor_mode", if (p.getBoolean("pro_assist", false)) 3 else 0).coerceIn(0, 3)
    }
    fun hasPeaking(c: Context) = mode(c) and 1 != 0
    fun setPeak(c: Context, on: Boolean) {
        val next = if (on) mode(c) or 1 else mode(c) and 2
        prefs(c).edit().putInt("monitor_mode", next).putBoolean("pro_assist", next != 0).apply()
    }
    private val colours = listOf("App accent", "Cyan", "Green", "White", "Red")
    fun colour(c: Context): Int = when (prefs(c).getInt("focus_colour", 0)) {
        1 -> Color.CYAN; 2 -> Color.GREEN; 3 -> Color.WHITE; 4 -> Color.RED; else -> DevelopUgandaFivemods8Theme.accent
    }
    fun threshold(c: Context) = when (prefs(c).getInt("focus_threshold", 0)) { 1 -> 46; 2 -> 110; else -> 76 }
    fun center(c: Context) = prefs(c).getBoolean("focus_center_guide", false)

    fun settings(a: Activity, changed: () -> Unit) {
        val p = prefs(a)
        fun choose(title: String, key: String, values: List<String>) {
            DevelopUgandaDialogStyler.PageBuilder(a).setTitle(title)
                .setSingleChoiceItems(values.toTypedArray(), p.getInt(key, 0)) { d, i ->
                    p.edit().putInt(key, i).apply()
                    d.dismiss()
                    changed()
                }.setNegativeButton("Cancel", null).show()
        }
        val state = if (hasPeaking(a)) "On" else "Off"
        val target = if (center(a)) "On" else "Off"
        val sensitivity = listOf("Standard", "More edges", "Strong edges only")
        val entries = arrayOf("Edge highlights  ·  " + state, "Highlight colour  ·  " + colours[p.getInt("focus_colour",0).coerceIn(colours.indices)],
            "Edge sensitivity  ·  " + sensitivity[p.getInt("focus_threshold",0).coerceIn(sensitivity.indices)], "Centre guide  ·  " + target)
        DevelopUgandaDialogStyler.PageBuilder(a).setTitle("Focus assistant")
            .setItems(entries) { _, i -> when (i) {
                0 -> { setPeak(a, !hasPeaking(a)); changed() }
                1 -> choose("Highlight colour", "focus_colour", colours)
                2 -> choose("Edge sensitivity", "focus_threshold", sensitivity)
                else -> { p.edit().putBoolean("focus_center_guide", !center(a)).apply(); changed() }
            } }.setNegativeButton("Done", null).show()
    }
}
