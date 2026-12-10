package com.sentongoharuna.pulse

import android.app.Activity
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.RemoteViews
import android.widget.Toast
import java.text.DateFormat
import java.util.Date
import java.util.concurrent.Executors

enum class FieldWidgetKind(val title: Int, val provider: Class<out AppWidgetProvider>) {
    CAMERA(R.string.field_camera_widget, CameraShortcutsWidget::class.java),
    READINESS(R.string.field_readiness_widget, ShootReadinessWidget::class.java),
    SHOT(R.string.field_shot_widget, NextShotWidget::class.java),
    BUDGET(R.string.field_budget_widget, RecordingBudgetWidget::class.java)
}

class CameraShortcutsWidget : FieldWidgetProvider(FieldWidgetKind.CAMERA)
class ShootReadinessWidget : FieldWidgetProvider(FieldWidgetKind.READINESS)
class RecordingBudgetWidget : FieldWidgetProvider(FieldWidgetKind.BUDGET)
class NextShotWidget : FieldWidgetProvider(FieldWidgetKind.SHOT)

abstract class FieldWidgetProvider(private val kind: FieldWidgetKind) : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        if (ids.isEmpty()) return
        val pending = goAsync()
        FieldWidgets.worker.execute {
            try { ids.forEach { id -> manager.updateAppWidget(id, FieldWidgets.views(context, kind, id)) } }
            finally { pending?.finish() }
        }
    }
    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) {
        onUpdate(context, manager, intArrayOf(id))
    }
}

internal object FieldWidgets {
    internal val worker = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private const val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

    fun refreshInstalled(c: Context, kind: FieldWidgetKind) {
        val provider = ComponentName(c, kind.provider)
        val ids = AppWidgetManager.getInstance(c).getAppWidgetIds(provider)
        if (ids.isNotEmpty()) c.sendBroadcast(Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
            .setComponent(provider).putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids))
    }

    fun views(c: Context, kind: FieldWidgetKind, id: Int): RemoteViews {
        val remote = RemoteViews(c.packageName, R.layout.du_field_widget)
        val camera = kind == FieldWidgetKind.CAMERA
        remote.setTextViewText(R.id.field_widget_title, c.getString(kind.title))
        remote.setViewVisibility(R.id.widget_row_0, if (camera) View.VISIBLE else View.GONE)
        remote.setViewVisibility(R.id.widget_row_1, if (camera) View.VISIBLE else View.GONE)
        remote.setViewVisibility(R.id.widget_row_2, if (camera) View.GONE else View.VISIBLE)
        fun open(view: Int, title: String, target: Class<out Activity>, page: DevelopUgandaCameraPage? = null) {
            val intent = Intent(c, target).setAction(c.packageName + ".widget.open." + kind.name + "." + view)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (page != null) intent.putExtra("camera",page.name)
            remote.setTextViewText(view, title)
            remote.setOnClickPendingIntent(view, PendingIntent.getActivity(c, id, intent, flags))
        }
        val time = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date())
        val settings = WorkflowSetup.prefs(c)
        fun enabled(key: String) = settings.getBoolean("widget." + key,true)
        val stamp = if (enabled("time")) " · $time" else ""
        val detail = when (kind) {
            FieldWidgetKind.CAMERA -> {
                val buttons = listOf(R.id.mode_main, R.id.mode_live, R.id.mode_tiktok, R.id.mode_status, R.id.mode_interview)
                DevelopUgandaModeProfiles.all().zip(buttons).forEach { (mode, view) -> open(view, mode.shortName, mode.destination) }
                ""
            }
            FieldWidgetKind.READINESS -> {
                open(R.id.widget_open, "Camera health", DevelopUgandaCameraHealthActivity::class.java)
                runCatching {
                    val s = DevelopUgandaV28012ProWorkflowConsole.snapshot(c)
                    val bat = if (s.battery >= 0) "${s.battery}%" else "unknown"
                    val free = if (s.freeGb >= 0) "${s.freeGb} GB" else "unknown"
                    val ready = if (s.readiness >= 0) "${s.readiness}%" else "unknown"
                    val fields = listOf("ready" to "Ready $ready","battery" to "Battery $bat","storage" to "Free $free","thermal" to s.thermal)
                        .filter { enabled(it.first) }.map { it.second }
                    fields.chunked(2).joinToString("\n") { it.joinToString(" · ") } +
                        (if (fields.isEmpty()) stamp.removePrefix(" · ") else stamp)
                }.getOrElse { "Readings unavailable" + stamp }
            }
            FieldWidgetKind.BUDGET -> {
                val mode = DevelopUgandaModeProfiles.selected(c)
                open(R.id.widget_open,"Open run sheet",ProductionRunSheetActivity::class.java,mode.page)
                val plan = ProductionRunSheet.estimate(c,mode.page)
                listOfNotNull(mode.shortName + " · " + plan.reading,plan.margin?.takeIf { enabled("budget_margin") })
                    .joinToString("\n") + stamp
            }
            FieldWidgetKind.SHOT -> {
                open(R.id.widget_open, "Shot planner", DevelopUgandaV269SmartStoryDeskActivity::class.java)
                val desk = DevelopUgandaV269StoryDeskStore
                when {
                    !desk.shotListEnabled(c) -> "Shot checklist is off"
                    desk.SHOTS.all { desk.isShotDone(c, it) } -> "Shot plan complete · ${desk.SHOTS.size} of ${desk.SHOTS.size}"
                    else -> desk.activeShot(c) + if (enabled("progress")) " · ${desk.progress(c)}% complete" else ""
                } + stamp
            }
        }
        remote.setViewVisibility(R.id.field_widget_detail, if (detail.isEmpty()) View.GONE else View.VISIBLE)
        remote.setTextViewText(R.id.field_widget_detail, detail)
        remote.setTextViewText(R.id.widget_refresh, "Refresh")
        if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
            val intent = Intent(c, kind.provider).setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(id))
            remote.setOnClickPendingIntent(R.id.widget_refresh, PendingIntent.getBroadcast(c, id, intent, flags))
        }
        return remote
    }

    class Workspace(private val a: Activity) : LinearLayout(a) {
        private val prefs = a.duSharedPreferences("du_workspace_widgets", Context.MODE_PRIVATE)
        val panel = LinearLayout(a).apply {
            orientation = VERTICAL
            tag = "workspace_widget_panel"
            val space = DevelopUgandaFivemods8Theme.spacingUnitPx
            setPadding(0, space, 0, 0)
        }
        private val toggle = Button(a)
        private var open = prefs.getBoolean("expanded", false)
        private var generation = 0
        init {
            orientation = VERTICAL
            toggle.tag = "workspace_widgets_toggle"
            toggle.isAllCaps = false
            toggle.setTextColor(DevelopUgandaFivemods8Theme.content)
            toggle.setOnClickListener { open = !open; prefs.edit().putBoolean("expanded", open).apply(); refresh() }
            StudioCardStyle.bind(toggle, StudioCardStyle.Role.WORKSPACE)
            addView(toggle)
            refresh()
        }
        override fun onAttachedToWindow() { super.onAttachedToWindow(); refresh() }
        override fun onDetachedFromWindow() { generation++; super.onDetachedFromWindow() }
        fun refresh() {
            val token = ++generation
            toggle.text = if (open) "Hide workspace widgets ▴" else "Workspace widgets ▾"
            androidx.core.view.ViewCompat.setStateDescription(toggle, if (open) "Expanded" else "Collapsed")
            panel.visibility = if (open) View.VISIBLE else View.GONE
            if (!open || !isAttachedToWindow) return
            worker.execute {
                val cards = FieldWidgetKind.entries.map { it to views(a.applicationContext, it, AppWidgetManager.INVALID_APPWIDGET_ID) }
                main.post {
                    if (token != generation || !isAttachedToWindow) return@post
                    panel.removeAllViews()
                    val cardsGrid = StudioTileGrid(a, 215, 3)
                    val actions = StudioTileGrid(a, 156, 2)
                    panel.addView(cardsGrid)
                    panel.addView(actions, LayoutParams(-1,-2).apply { topMargin = DevelopUgandaFivemods8Theme.spacingUnitPx })
                    for ((kind, remote) in cards) {
                        if (!prefs.getBoolean("show_" + kind.name, true)) continue
                        val view = remote.apply(a, cardsGrid)
                        view.tag = "workspace_widget_" + kind.name
                        view.findViewById<View>(R.id.widget_refresh).setOnClickListener { refresh(); refreshInstalled(a, kind) }
                        cardsGrid.addView(view)
                    }
                    val choose = Button(a).apply {
                        text = "Choose workspace widgets"
                        isAllCaps = false
                        setTextColor(DevelopUgandaFivemods8Theme.content)
                        setOnClickListener {
                            val kinds = FieldWidgetKind.entries
                            val choice = BooleanArray(kinds.size) { prefs.getBoolean("show_" + kinds[it].name,true) }
                            DevelopUgandaDialogStyler.PageBuilder(a).setTitle("Workspace widgets")
                                .setMultiChoiceItems(kinds.map { a.getString(it.title) }.toTypedArray(),choice.copyOf()) { _,i,on -> choice[i] = on }
                                .setPositiveButton("Apply") { _,_ ->
                                    val edit = prefs.edit()
                                    kinds.forEachIndexed { i, k -> edit.putBoolean("show_" + k.name,choice[i]) }
                                    edit.apply()
                                    refresh()
                                }.setNegativeButton("Cancel",null).show()
                        }
                    }
                    StudioCardStyle.bind(choose, StudioCardStyle.Role.WORKSPACE)
                    actions.addView(choose)
                    actions.addView(WorkflowSetup.button(a,"Widget readings","workspace_widget_fields") {
                        val panel = WorkflowSetup.column(a)
                        val settings = WorkflowSetup.prefs(a)
                        val fields = linkedMapOf("ready" to "Readiness score","battery" to "Battery","storage" to "Free storage",
                            "thermal" to "Thermal state","progress" to "Shot progress","budget_margin" to "Recording budget margin","time" to "Last update time")
                        for ((id,label) in fields) WorkflowSetup.toggle(a,panel,label,"widget_setting_$id", {
                            settings.getBoolean("widget." + id,true)
                        }) { on -> settings.edit().putBoolean("widget." + id,on).apply() }
                        WorkflowSetup.sheet(a,"Widget readings",panel).setOnDismissListener {
                            refresh()
                            refreshInstalled(a,FieldWidgetKind.READINESS)
                            refreshInstalled(a,FieldWidgetKind.SHOT)
                            refreshInstalled(a,FieldWidgetKind.BUDGET)
                        }
                    })
                    val pin = Button(a).apply {
                        text = "Add to Android home screen"
                        isAllCaps = false
                        setTextColor(DevelopUgandaFivemods8Theme.content)
                        setOnClickListener { pinWidget() }
                    }
                    StudioCardStyle.bind(pin, StudioCardStyle.Role.WORKSPACE)
                    actions.addView(pin)
                }
            }
        }
        private fun pinWidget() {
            val manager = AppWidgetManager.getInstance(a)
            if (Build.VERSION.SDK_INT < 26 || !manager.isRequestPinAppWidgetSupported) {
                Toast.makeText(a, "Long-press the Android home screen, open Widgets, then choose develop.uganda.", Toast.LENGTH_LONG).show()
                return
            }
            DevelopUgandaDialogStyler.PageBuilder(a).setTitle("Add a home-screen widget")
                .setItems(FieldWidgetKind.entries.map { a.getString(it.title) }.toTypedArray()) { _, i ->
                    manager.requestPinAppWidget(ComponentName(a, FieldWidgetKind.entries[i].provider), null, null)
                }.setNegativeButton("Cancel", null).show()
        }
    }
}
