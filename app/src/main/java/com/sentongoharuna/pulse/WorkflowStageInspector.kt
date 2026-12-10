package com.sentongoharuna.pulse

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONObject
import java.text.DateFormat
import java.util.Date

internal object WorkflowStageInspector {
    private data class Reading(val label: String, val text: String, val number: Long? = null, val unit: String = "")
    private fun readings(stage: String, s: DevelopUgandaV28012ProWorkflowConsole.Snapshot): List<Reading> {
        fun count(label: String, n: Long, unit: String = "") =
            if (n < 0) Reading(label, "Unavailable") else Reading(label, "$n$unit", n, unit)
        val ready = count("Readiness", s.readiness.toLong(), "%")
        val storage = count("Free storage", s.freeGb, " GB")
        val coverage = count("Coverage", s.coverage.toLong(), "%")
        val clips = count("Saved clips", s.clipCount.toLong())
        val story = count("Shot plan", s.storyProgress.toLong(), "%")
        return when (stage) {
            "Prepare" -> listOf(ready, Reading("Audio input", s.audio), Reading("Lighting", s.light), storage, Reading("Next shot", s.storyShot))
            "Shoot" -> listOf(count("Scene", s.scene.toLong()), count("Take", s.take.toLong()), Reading("Output", s.outputMode), Reading("Saved timecode", s.timecode), Reading("Recording safety", s.safety))
            "Direct" -> listOf(coverage, Reading("Director’s next shot", s.directorShot), Reading("Audio lock", s.audioLock), story)
            "Review" -> listOf(clips, count("Best takes", s.bestCount.toLong()), Reading("Last rating", s.lastRating), coverage)
            "Deliver" -> listOf(Reading("Delivery preset", s.deliveryPreset), count("In queue", s.deliveryQueue.toLong()), story, Reading("Output", s.outputMode))
            else -> listOf(ready, count("Battery", s.battery.toLong(), "%"), storage, Reading("Thermal", s.thermal), Reading("Recording safety", s.safety))
        }
    }

    fun show(a: Activity, stage: String) {
        val prefs = a.duSharedPreferences("du_stage_references", Context.MODE_PRIVATE)
        val layout = WorkflowSetup.prefs(a)
        val originalKey = "reference_" + stage
        var slot = layout.getString("inspector.$stage.slot","A") ?: "A"
        fun refKey() = if (slot == "B") originalKey + "_B" else originalKey
        val liveKey = "live_" + stage
        var reference = runCatching { JSONObject(prefs.getString(refKey(), null) ?: "") }.getOrNull()
        var current: JSONObject? = null
        var lines = emptyList<Reading>()
        var pending = false
        val handler = Handler(Looper.getMainLooper())
        val theme = DevelopUgandaFivemods8Theme
        val body = LinearLayout(a).apply {
            orientation = LinearLayout.VERTICAL
            val pad = theme.spacingPx(12)
            setPadding(pad,pad,pad,pad)
        }
        fun line(size: Float) = TextView(a).apply {
            theme.applyTypeScale(this, size)
            setTextColor(theme.content)
            setPadding(0,theme.spacingPx(4),0,theme.spacingPx(4))
        }
        val status = line(14f)
        val results = line(14f).apply { tag = "stage_inspector_results" }
        val ref = line(12f)
        body.addView(status)
        body.addView(ref)
        val controls = StudioTileGrid(a, 112, 3)
        body.addView(controls)
        body.addView(results)
        fun action(name: String, id: String, task: () -> Unit) = Button(a).apply {
            text = name
            tag = id
            isAllCaps = false
            setTextColor(theme.content)
            theme.applyTypeScale(this, 13f)
            setOnClickListener { task() }
            StudioCardStyle.bind(this, StudioCardStyle.Role.SETTING)
        }.also(controls::addView)
        val fmt = DateFormat.getDateTimeInstance(DateFormat.SHORT,DateFormat.SHORT)
        fun stamp(j: JSONObject) = fmt.format(Date(j.getLong("time")))
        fun draw() {
            val sample = current
            val held = reference
            val comparable = held != null && sample != null && held.optString("project") == sample.optString("project") &&
                held.optString("mode") == sample.optString("mode")
            ref.text = when {
                held == null -> "No reference held"
                comparable -> "Reference $slot · " + stamp(held)
                else -> "Reference $slot · " + held.optString("project") + " · " + held.optString("mode") + " · " + stamp(held)
            }
            if (sample == null) { results.text = "Readings unavailable"; return }
            status.text = sample.optString("project") + " · " + sample.optString("mode") + " · " + stamp(sample)
            val visible = lines.filter { layout.getBoolean("inspector.$stage.metric." + it.label,true) }
            val rendered = visible.mapNotNull { r ->
                val previous = if (comparable) held?.optJSONObject("values")?.optJSONObject(r.label) else null
                val change = when {
                    previous == null -> ""
                    r.number != null && previous.has("n") -> {
                        val delta = r.number - previous.getLong("n")
                        val unit = if (r.unit == "%") " percentage points" else r.unit
                        if (delta == 0L) " · unchanged" else " · " + (if (delta > 0) "+" else "") + delta + unit + " from $slot"
                    }
                    previous.optString("value") != r.text -> " · was " + previous.optString("value")
                    else -> " · unchanged"
                }
                if (change == " · unchanged" && layout.getBoolean("inspector.$stage.changes",false)) null
                else r.label + "   " + r.text + change
            }
            results.text = when {
                visible.isEmpty() -> "All readings hidden"
                rendered.isEmpty() -> "No changes from reference $slot"
                else -> rendered.joinToString("\n\n")
            }
        }
        val dialog = DevelopUgandaDialogStyler.PageBuilder(a).setTitle("$stage readings")
            .setView(ScrollView(a).apply { addView(body) }).setNegativeButton("Done", null).create()
        val tick = object : Runnable {
            override fun run() {
                if (!dialog.isShowing || pending) return
                pending = true
                FieldWidgets.worker.execute {
                    val outcome = runCatching {
                        val s = DevelopUgandaV28012ProWorkflowConsole.snapshot(a.applicationContext)
                        val list = readings(stage,s)
                        val values = JSONObject()
                        list.forEach { r -> values.put(r.label, JSONObject().put("value",r.text).also { v -> r.number?.let { v.put("n",it) } }) }
                        JSONObject().put("time",System.currentTimeMillis()).put("project",s.project)
                            .put("mode",DevelopUgandaModeProfiles.selected(a.applicationContext).displayName).put("values",values) to list
                    }.getOrNull()
                    handler.post {
                        pending = false
                        if (!dialog.isShowing) return@post
                        current = outcome?.first
                        lines = outcome?.second.orEmpty()
                        if (current == null) status.text = "Could not read the current session"
                        draw()
                        handler.removeCallbacks(this)
                        if (prefs.getBoolean(liveKey,true)) handler.postDelayed(this,layout.getInt("inspector.$stage.seconds",5).coerceIn(2,30) * 1000L)
                    }
                }
            }
        }
        val live = action("", "stage_inspector_live") {}
        fun liveLabel() { live.text = if (prefs.getBoolean(liveKey,true)) "Live updates · On" else "Live updates · Off" }
        live.setOnClickListener {
            prefs.edit().putBoolean(liveKey, !prefs.getBoolean(liveKey,true)).apply()
            liveLabel()
            handler.removeCallbacks(tick)
            if (prefs.getBoolean(liveKey,true)) tick.run()
        }
        liveLabel()
        action("Refresh", "stage_inspector_refresh") { handler.removeCallbacks(tick); tick.run() }
        val hold = action("Hold reference $slot", "stage_inspector_hold") {
            current?.let { reference = it; prefs.edit().putString(refKey(),it.toString()).apply(); draw() }
        }
        val clear = action("Clear $slot", "stage_inspector_clear") { reference = null; prefs.edit().remove(refKey()).apply(); draw() }
        action("Switch A / B", "stage_inspector_slot") {
            slot = if (slot == "A") "B" else "A"
            layout.edit().putString("inspector.$stage.slot",slot).apply()
            reference = runCatching { JSONObject(prefs.getString(refKey(),null) ?: "") }.getOrNull()
            hold.text = "Hold reference $slot"; clear.text = "Clear $slot"; draw()
        }
        action("Reading options", "stage_inspector_options") {
            val panel = WorkflowSetup.column(a)
            fun flag(key: String, label: String, default: Boolean) {
                WorkflowSetup.toggle(a,panel,label,key,{ layout.getBoolean(key,default) }) {
                    layout.edit().putBoolean(key,it).apply(); draw()
                }
            }
            flag("inspector.$stage.changes","Only changes when a reference matches",false)
            for (r in lines) flag("inspector.$stage.metric." + r.label,r.label,true)
            val rate = WorkflowSetup.button(a,"", "inspector_interval") {}
            fun labelRate() { rate.text = "Refresh interval · " + layout.getInt("inspector.$stage.seconds",5) + " s" }
            rate.setOnClickListener {
                val values = listOf(2,5,10,30)
                DevelopUgandaDialogStyler.PageBuilder(a).setTitle("Refresh interval")
                    .setSingleChoiceItems(values.map { "$it seconds" }.toTypedArray(),values.indexOf(layout.getInt("inspector.$stage.seconds",5))) { picker,i ->
                        layout.edit().putInt("inspector.$stage.seconds",values[i]).apply()
                        picker.dismiss(); labelRate()
                        handler.removeCallbacks(tick)
                        if (prefs.getBoolean(liveKey,true)) tick.run()
                    }.setNegativeButton("Cancel",null).show()
            }
            labelRate(); panel.addView(rate)
            WorkflowSetup.sheet(a,"$stage reading options",panel)
        }
        action("Copy readings", "stage_inspector_copy") {
            if (current != null) a.getSystemService(ClipboardManager::class.java).setPrimaryClip(
                ClipData.newPlainText("$stage readings", status.text.toString() + "\n" + results.text + "\n" + ref.text))
        }
        dialog.setOnDismissListener { handler.removeCallbacks(tick) }
        status.text = "Reading current session…"
        DevelopUgandaDialogStyler.show(dialog)
        tick.run()
    }
}
