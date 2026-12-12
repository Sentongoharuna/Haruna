package com.sentongoharuna.pulse

import android.app.Activity
import android.content.SharedPreferences
import android.widget.LinearLayout
import org.json.JSONArray

internal object WorkflowTags {
    private val suggestions = listOf("Camera", "Sound", "Lighting", "Continuity", "Priority", "Client review")
    private const val catalog = "tags.catalog"
    fun key(card: String) = "card.$card.tags"

    fun decode(raw: String?): List<String> {
        if (raw.isNullOrEmpty()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).map { array.getString(it) }
        }.getOrDefault(emptyList())
    }

    fun known(p: SharedPreferences) = (suggestions + decode(p.getString(catalog,null))).distinct()
    fun assigned(p: SharedPreferences, card: String) = decode(p.getString(key(card),null))

    fun edit(a: Activity, route: WorkflowRoute, changed: () -> Unit) {
        val p = WorkflowSetup.prefs(a)
        val body = WorkflowSetup.column(a)
        val rows = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
        body.addView(rows)
        fun setTag(name: String, on: Boolean) {
            val current = assigned(p,route.id).toMutableList()
            if (on && name !in current) current.add(name)
            if (!on) current.remove(name)
            val e = p.edit()
            if (current.isEmpty()) e.remove(key(route.id)) else e.putString(key(route.id),JSONArray(current).toString())
            if (name !in known(p)) e.putString(catalog,JSONArray(decode(p.getString(catalog,null)) + name).toString())
            e.apply()
            changed()
        }
        fun render() {
            rows.removeAllViews()
            for (name in known(p)) {
                WorkflowSetup.toggleFor(a,rows,name,"tag_choice_$name",route.stage,{ name in assigned(p,route.id) }) { setTag(name,it) }
            }
        }
        val input = WorkflowSetup.input(a,"New tag").apply { tag = "card_new_tag" }
        body.addView(input)
        body.addView(WorkflowSetup.button(a,"Add tag to card","card_add_tag") {
            val label = input.text.toString().trim()
            if (label.isEmpty()) input.error = "Enter a tag" else {
                val canonical = known(p).firstOrNull { it.equals(label,true) } ?: label
                setTag(canonical,true)
                input.setText("")
                render()
            }
        })
        render()
        WorkflowSetup.sheet(a,route.title + " tags",body)
    }
}
