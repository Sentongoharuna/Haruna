package com.sentongoharuna.pulse

import android.app.Activity
import android.content.SharedPreferences
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout

/** Both the V291.89 swipe rail and the wrapping layout host the same instrument views. */
internal class ProductionConsoleBank(activity: Activity, private val widthDp: Int, columns: Int, style: Int) : FrameLayout(activity) {
    val cells: ViewGroup
    private val rail = style == 0
    init {
        if (rail) {
            val scroll = HorizontalScrollView(activity).apply { isHorizontalScrollBarEnabled = true }
            cells = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL }
            scroll.addView(cells)
            addView(scroll)
        } else {
            cells = StudioTileGrid(activity, widthDp, if (style == 2) 1 else columns)
            addView(cells)
        }
    }

    fun addCell(view: View) {
        if (rail) {
            val scale = resources.displayMetrics.density * maxOf(1f, resources.configuration.fontScale)
            cells.addView(view, LinearLayout.LayoutParams((widthDp * scale).toInt(), -2).apply {
                marginEnd = DevelopUgandaFivemods8Theme.spacingUnitPx
            })
        } else cells.addView(view)
    }
}

internal object ProductionConsoleControls {
    private val instruments = linkedMapOf(
        "battery" to "Battery", "storage" to "Free storage", "thermal" to "Thermal",
        "readiness" to "Readiness", "take" to "Take", "clips" to "Clips",
        "coverage" to "Coverage", "story" to "Story progress",
    )

    fun readingOrder(prefs: SharedPreferences): List<String> {
        val saved = prefs.getString("console_reading_order", "").orEmpty().split(',').filter(instruments::containsKey)
        return (saved + instruments.keys).distinct()
    }

    private fun editReadingOrder(activity: Activity, prefs: SharedPreferences, apply: () -> Unit) {
        val order = readingOrder(prefs)
        val names = order.mapIndexed { index, id -> "${index + 1}   ${instruments.getValue(id)}" }
        DevelopUgandaDialogStyler.PageBuilder(activity).setTitle("Choose a reading to move")
            .setItems(names.toTypedArray()) { _, from ->
                val moving = instruments.getValue(order[from])
                DevelopUgandaDialogStyler.PageBuilder(activity).setTitle("Move $moving to position")
                    .setSingleChoiceItems(names.toTypedArray(), from) { dialog, to ->
                        val updated = order.toMutableList()
                        updated.add(to, updated.removeAt(from))
                        prefs.edit().putString("console_reading_order", updated.joinToString(",")).apply()
                        dialog.dismiss()
                        apply()
                    }.setNegativeButton("Cancel", null).show()
            }.setNegativeButton("Cancel", null).show()
    }

    fun layout(activity: Activity, prefs: SharedPreferences, apply: () -> Unit) {
        data class Choice(val key: String, val label: String, val options: List<String>)
        val choices = listOf(
            Choice("bank", "Readings", listOf("V291.89 swipe strip", "Fit to width", "Single column")),
            Choice("stages", "Workflow stages", listOf("V291.89 swipe strip", "Fit to width", "Single column")),
            Choice("type", "Console text size", listOf("Standard", "Larger", "Largest")),
            Choice("spacing", "Row spacing", listOf("Standard", "Compact", "Roomy")),
            Choice("refresh", "Reading updates", listOf("Follow app refresh", "Every 10 seconds", "Manual")),
            Choice("motion", "Reading transitions", listOf("Use card appearance", "Still")),
        )
        fun index(c: Choice) = prefs.getInt("console_ui_" + c.key, 0).coerceIn(c.options.indices)
        val items = choices.map { it.label + "  ·  " + it.options[index(it)] } + listOf("Reading order", "Console card appearance")
        DevelopUgandaDialogStyler.PageBuilder(activity).setTitle("Console layout and feedback")
            .setItems(items.toTypedArray()) { _, i ->
                if (i == choices.size) editReadingOrder(activity, prefs, apply)
                else if (i > choices.size) {
                    StudioCardSettings.show(activity, StudioCardStyle.Role.CONSOLE, apply)
                } else {
                    val c = choices[i]
                    DevelopUgandaDialogStyler.PageBuilder(activity).setTitle(c.label)
                        .setSingleChoiceItems(c.options.toTypedArray(), index(c)) { dialog, selected ->
                            prefs.edit().putInt("console_ui_" + c.key, selected).apply()
                            dialog.dismiss()
                            apply()
                        }.setNegativeButton("Cancel", null).show()
                }
            }.setNeutralButton("Restore layout") { _, _ ->
                val edit = prefs.edit().remove("console_reading_order")
                choices.forEach { edit.remove("console_ui_" + it.key) }
                edit.apply()
                apply()
            }.setNegativeButton("Done", null).show()
    }

    fun shotList(activity: Activity, refresh: () -> Unit) {
        val desk = DevelopUgandaV269StoryDeskStore
        if (!desk.shotListEnabled(activity)) {
            DevelopUgandaDialogStyler.PageBuilder(activity).setTitle("Shot list is off")
                .setMessage("Enable the shot list in Story planner to track completed shots.")
                .setPositiveButton("Open story planner") { _, _ ->
                    activity.startActivity(android.content.Intent(activity, DevelopUgandaV269SmartStoryDeskActivity::class.java))
                }.setNegativeButton("Close", null).show()
            return
        }
        val shots = desk.SHOTS
        val initial = BooleanArray(shots.size) { desk.isShotDone(activity, shots[it]) }
        val selected = initial.copyOf()
        DevelopUgandaDialogStyler.PageBuilder(activity).setTitle("Completed shots")
            .setMultiChoiceItems(shots.toTypedArray(), selected.copyOf()) { _, i, on -> selected[i] = on }
            .setNegativeButton("Cancel", null).setPositiveButton("Save") { _, _ ->
                shots.forEachIndexed { i, shot -> if (initial[i] != selected[i]) desk.setShotDone(activity, shot, selected[i]) }
                refresh()
            }.show()
    }

    fun stageDetail(activity: Activity, stage: DevelopUgandaModeStage, mode: DevelopUgandaModeProfile,
                    snap: DevelopUgandaV28012ProWorkflowConsole.Snapshot): String = when (stage.id) {
        "STREAM_KEY", "CONNECTION" -> "Stream destination · " + DevelopUgandaSecureStreamConfig.endpointLabel(activity)
        "FRAME", "SUBJECT_LOCK" -> "Frame ${snap.storyShot} · ${snap.light}"
        "RECORD", "SEGMENT" -> "Scene ${snap.scene} · Take ${snap.take} · ${snap.outputMode}"
        "SOUND" -> snap.audio + " · " + snap.audioLock
        "CAPTIONS", "TRANSCRIPT" -> "Review ${snap.clipCount} saved clips for ${mode.shortName}"
        "MARKERS" -> "Question markers · Scene ${snap.scene} · Take ${snap.take}"
        else -> DevelopUgandaV28012ProWorkflowConsole.stageSummary(snap, DevelopUgandaV28012ProWorkflowConsole.shellStage(stage))
    }

    data class Destination(val label: String, val screen: Class<out Activity>)

    fun route(id: String?, mode: DevelopUgandaModeProfile, recovery: Boolean): Destination {
        if (recovery) return Destination("Open recording recovery", DevelopUgandaV276RecoveryCenterActivity::class.java)
        return when (id) {
            "READY", "PREPARE" -> Destination("Open camera health", DevelopUgandaCameraHealthActivity::class.java)
            "STREAM_KEY", "CONNECTION" -> Destination("Open stream setup", DevelopUgandaRtmpsLiveActivity::class.java)
            "SOUND" -> Destination("Open audio guard", DevelopUgandaAudioGuardCameraActivity::class.java)
            "REVIEW" -> Destination("Open media vault", DevelopUgandaV274MediaVaultActivity::class.java)
            "CAPTIONS", "TRANSCRIPT" -> Destination("Open media vault", DevelopUgandaV274MediaVaultActivity::class.java)
            "DELIVER", "DELIVERY", "SHARE" -> Destination("Open delivery queue", DevelopUgandaDeliveryQueueActivity::class.java)
            else -> Destination("Open " + mode.displayName, mode.destination)
        }
    }
}
