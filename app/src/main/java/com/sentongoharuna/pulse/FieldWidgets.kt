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
    BUDGET(R.string.field_budget_widget, RecordingBudgetWidget::class.java),
    PHOTO(R.string.field_photo_widget,PhotoDeskWidget::class.java)
}

class PhotoDeskWidget : FieldWidgetProvider(FieldWidgetKind.PHOTO)

class CameraShortcutsWidget : FieldWidgetProvider(FieldWidgetKind.CAMERA)
class ShootReadinessWidget : FieldWidgetProvider(FieldWidgetKind.READINESS)
class RecordingBudgetWidget : FieldWidgetProvider(FieldWidgetKind.BUDGET)
class NextShotWidget : FieldWidgetProvider(FieldWidgetKind.SHOT)

abstract class FieldWidgetProvider(private val kind: FieldWidgetKind) : AppWidgetProvider() {
    override fun onDeleted(c:Context,ids:IntArray){Studio112.forget(c,ids)}
    override fun onReceive(context:Context,intent:Intent) {
        if(kind==FieldWidgetKind.READINESS && intent.action==context.packageName+".widget.hold") {
            val id=intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,AppWidgetManager.INVALID_APPWIDGET_ID)
            val manager=AppWidgetManager.getInstance(context)
            if(id==AppWidgetManager.INVALID_APPWIDGET_ID || manager.getAppWidgetInfo(id)?.provider!=ComponentName(context,kind.provider))return
            val key=intent.getStringExtra("reading") ?: return
            val pending=goAsync()
            FieldWidgets.worker.execute {
                try { manager.post112(id){FieldWidgets.views(context,kind,id,key)} }
                finally { pending?.finish() }
            }
            return
        }
        super.onReceive(context,intent)
    }
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        if (ids.isEmpty()) return
        val pending = goAsync()
        FieldWidgets.worker.execute {
            try { ids.forEach { id -> manager.post112(id){FieldWidgets.views(context, kind, id)} } }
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

    fun views(c: Context, kind: FieldWidgetKind, id: Int, hold:String?=null): RemoteViews {
        if(kind==FieldWidgetKind.PHOTO)return PhotoWidget.views(c,id)
        val remote = RemoteViews(c.packageName, R.layout.du_field_widget)
        val type106=Rings104.read(c)
        Orbit107.mark(remote,listOf(Mark107.VIDEO,Mark107.READY,Mark107.TARGET,Mark107.DISK,Mark107.PHOTO)[kind.ordinal],type106)
        type106.text(remote,13,R.id.field_widget_detail,R.id.mode_main,R.id.mode_live,R.id.mode_tiktok,R.id.mode_status,R.id.mode_interview,R.id.widget_photo_still,R.id.widget_open,R.id.widget_refresh,R.id.widget21_first,R.id.widget21_second,R.id.widget21_third)
        type106.text(remote,16,R.id.field_widget_title)
        SignalLights.render(c,remote,id==AppWidgetManager.INVALID_APPWIDGET_ID,id=id)
        val camera = kind == FieldWidgetKind.CAMERA
        val deck=WidgetDeck.current(c,id==AppWidgetManager.INVALID_APPWIDGET_ID)
        deck.applyTo(remote,R.id.field_widget_card,R.id.mode_main,R.id.mode_live,R.id.mode_tiktok,
            R.id.mode_status,R.id.mode_interview,R.id.widget_photo_still,R.id.widget_open,R.id.widget_refresh)
        remote.setTextColor(R.id.field_widget_title,deck.accent)
        var scrolling=false
        var pinned=false
        remote.removeAllViews(R.id.widget_pages)
        remote.setViewVisibility(R.id.widget_pages,View.GONE)
        remote.setTextViewText(R.id.field_widget_title, c.getString(kind.title))
        remote.setViewVisibility(R.id.widget_row_0, if (camera) View.VISIBLE else View.GONE)
        remote.setViewVisibility(R.id.widget_row_1, if (camera) View.VISIBLE else View.GONE)
        remote.setViewVisibility(R.id.widget_row_2, if (camera) View.GONE else View.VISIBLE)
        val inside=Page108(c,id)
        val system108=SignalLights.read(c)
        fun open(view: Int, title: String, target: Class<out Activity>, page: DevelopUgandaCameraPage? = null) {
            val intent = Intent(c, target).setAction(c.packageName + ".widget.open." + kind.name + "." + view)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (page != null) intent.putExtra("camera",page.name)
            if(view==R.id.widget_photo_still)intent.putExtra(PhotoLab.EXTRA,DevelopUgandaCameraPage.MAIN.name)
            remote.setTextViewText(view, title)
            remote.setOnClickPendingIntent(view,inside.add("open$view",c.getString(kind.title),title,
                system108.space+" free  ·  Battery "+system108.power,"Open tool ↗",PendingIntent.getActivity(c, id, intent, flags)))
        }
        val time = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date())
        val settings = WorkflowSetup.prefs(c)
        fun enabled(key: String) = settings.getBoolean("widget." + key,true)
        val stamp = if (enabled("time")) " · $time" else ""
        val detail = when (kind) {
            FieldWidgetKind.PHOTO -> return PhotoWidget.views(c,id)
            FieldWidgetKind.CAMERA -> {
                val photo=settings.getBoolean("widget.photo",false)
                remote.setViewVisibility(R.id.widget_photo_still,if(photo)View.VISIBLE else View.GONE)
                if(photo) {
                    val selected=PhotoSettings.read(c,DevelopUgandaCameraPage.MAIN)
                    val name=if(selected.stacked)"Stack" else if(selected.vendor)selected.title else "Photo"
                    open(R.id.widget_photo_still,name,DevelopUgandaAllProCameraActivity::class.java)
                    remote.setContentDescription(R.id.widget_photo_still,"Open Main photo · "+selected.title+" · "+PhotoSettings.looks[selected.look])
                }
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
                         .filter { enabled(it.first) }
                    val cards=fields.map { it.first }
                    val rotate=settings.getBoolean("monitor.launcher",true)
                    val exploration=c.getSystemService(android.view.accessibility.AccessibilityManager::class.java)?.isTouchExplorationEnabled==true
                    if(fields.size>1 && rotate) {
                        scrolling=true
                        pinned=(hold!=null && hold in cards) || (exploration && id!=AppWidgetManager.INVALID_APPWIDGET_ID)
                        remote.setViewVisibility(R.id.widget_pages,View.VISIBLE)
                        if(Build.VERSION.SDK_INT>=31)remote.setInt(R.id.widget_pages,"setFlipInterval",SwitchDesign.rotate(c)*1000)
                        val first=cards.indexOf(hold.orEmpty()).coerceAtLeast(0)
                        for(i in fields.indices) {
                            if(pinned && i!=first)continue
                            val item=RemoteViews(c.packageName,R.layout.du_widget_reading)
                            val field=fields[i]
                            item.setTextViewText(R.id.reading_metric,field.second)
                            item.setTextColor(R.id.reading_metric,when(field.first) {
                                "battery" -> if(s.battery in 0..19) android.graphics.Color.rgb(255,117,118) else android.graphics.Color.rgb(123,216,255)
                                "storage" -> WidgetStudio.copper
                                else -> android.graphics.Color.rgb(119,231,178)
                            })
                            fun arrow(view:Int,delta:Int,name:String) {
                                item.setContentDescription(view,name)
                                if(id==AppWidgetManager.INVALID_APPWIDGET_ID)return
                                val key=fields[(i+delta+fields.size)%fields.size].first
                                val intent=Intent(c,kind.provider).setAction(c.packageName+".widget.hold")
                                    .setData(android.net.Uri.parse("du-reading://widget/$id/$key"))
                                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id).putExtra("reading",key)
                                item.setOnClickPendingIntent(view,PendingIntent.getBroadcast(c,id,intent,flags))
                            }
                            arrow(R.id.reading_back,-1,"Previous reading")
                            arrow(R.id.reading_ahead,1,"Next reading")
                            remote.addView(R.id.widget_pages,item)
                        }
                        val label=if(pinned)"Held" else "Auto"
                        remote.setTextViewText(R.id.field_widget_title,c.getString(kind.title)+"  ·  "+label+stamp)
                    }
                    fields.chunked(2).joinToString("\n") { row->row.joinToString(" · ") { it.second } } +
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
                if(id>0 && desk.shotListEnabled(c))desk.SHOTS.forEach{shot->
                    val done=desk.isShotDone(c,shot)
                    inside.add("shot.$shot","Shot list · ${desk.progress(c)}%",shot,
                        if(done)"Complete" else "Still to shoot",if(done)"Reopen" else "Mark complete",
                        Page108.key(c,id,"shot125",shot))
                }
                when {
                    id==-500 -> "Shot checklist  ·  Sample"
                    !desk.shotListEnabled(c) -> "Shot checklist is off"
                    desk.SHOTS.all { desk.isShotDone(c, it) } -> "Shot plan complete · ${desk.SHOTS.size} of ${desk.SHOTS.size}"
                    else -> desk.activeShot(c) + if (enabled("progress")) " · ${desk.progress(c)}% complete" else ""
                } + stamp
            }
        }
        remote.setViewVisibility(R.id.field_widget_detail, if (detail.isEmpty() || scrolling) View.GONE else View.VISIBLE)
        remote.setTextViewText(R.id.field_widget_detail, detail)
        remote.setTextViewText(R.id.widget_refresh, if(pinned)"Resume" else "Refresh")
        if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
            val intent = Intent(c, kind.provider).setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(id))
            remote.setOnClickPendingIntent(R.id.widget_refresh, PendingIntent.getBroadcast(c, id, intent, flags))
        }
        WidgetTools21.decorate(c,remote,kind,id,deck,inside)
        remote.setOnClickPendingIntent(R.id.field_widget_title,inside.add("summary",c.getString(kind.title),
            detail.ifBlank{system108.space+" free"},"Battery "+system108.power,"Refresh",Page108.key(c,id,"refresh")))
        if(kind==FieldWidgetKind.SHOT && id>0 && DevelopUgandaV269StoryDeskStore.shotListEnabled(c)){
            val shot=DevelopUgandaV269StoryDeskStore.activeShot(c)
            remote.setOnClickPendingIntent(R.id.field_widget_detail,Page108.key(c,id,"go","shot.$shot"))
        }
        inside.dashboard(when(kind){
            FieldWidgetKind.CAMERA->24
            FieldWidgetKind.READINESS->26
            FieldWidgetKind.SHOT->27
            else->25
        }){productionFace(detail,system108.space,system108.power)}
        return inside.finish(remote)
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
                    if(prefs.getBoolean("field58",true)){
                        val holder=android.widget.FrameLayout(a)
                        panel.addView(holder,LayoutParams(-1,a.px15(278)).apply{bottomMargin=a.px15(12)})
                        Panel58.workspace(a,holder)
                    }
                    val face=android.widget.FrameLayout(a)
                    panel.addView(face,LayoutParams(-1,-2))
                    ModeFaces.place(a,face,true)
                    panel.addView(cardsGrid)
                    panel.addView(actions, LayoutParams(-1,-2).apply { topMargin = DevelopUgandaFivemods8Theme.spacingUnitPx })
                    for ((kind, remote) in cards) {
                        if (!prefs.getBoolean("show_" + kind.name, true)) continue
                        val view = WidgetDeck.inflate(remote,cardsGrid)
                        view.tag = "workspace_widget_" + kind.name
                        if(kind==FieldWidgetKind.PHOTO){
                            cardsGrid.addView(view)
                            continue
                        }
                        val flipper=view.findViewById<android.widget.ViewFlipper>(R.id.widget_pages)
                        val refreshKey=view.findViewById<android.widget.TextView>(R.id.widget_refresh)
                        if(flipper.visibility==VISIBLE) {
                            flipper.flipInterval=SwitchDesign.rotate(a)*1000
                            val reader=a.getSystemService(android.view.accessibility.AccessibilityManager::class.java)?.isTouchExplorationEnabled==true
                            if(reader || !StudioCardStyle.motion(a)) {
                                flipper.inAnimation=null
                                flipper.outAnimation=null
                            }
                            val heading=view.findViewById<android.widget.TextView>(R.id.field_widget_title)
                            fun showHeld() {
                                heading.text=heading.text.toString().replace(" ·  Auto"," ·  Held")
                                refreshKey.text="Resume"
                            }
                            if(reader) { flipper.stopFlipping();showHeld() }
                            fun hold(step:Int) {
                                flipper.stopFlipping()
                                flipper.displayedChild=(flipper.displayedChild+step+flipper.childCount)%flipper.childCount
                                showHeld()
                            }
                            for(i in 0 until flipper.childCount) {
                                val child=flipper.getChildAt(i)
                                child.findViewById<View>(R.id.reading_back).setOnClickListener { hold(-1) }
                                child.findViewById<View>(R.id.reading_ahead).setOnClickListener { hold(1) }
                            }
                        }
                        refreshKey.setOnClickListener { refresh(); refreshInstalled(a, kind) }
                        cardsGrid.addView(view)
                    }
                    actions.addView(WorkflowSetup.button(a,"Customise Photo desk","widget_photo_edit"){
                        PhotoWidget.customise(a,true){refresh()}
                    })
                    actions.addView(WorkflowSetup.button(a,"Field Monitor  ·  Widget studio","workspace_field58"){
                        a.startActivity(Field58.open(a,Panel58.camera(a,-58),0,-58).putExtra("preview58",true))
                    })
                    val choose = Button(a).apply {
                        text = "Choose workspace widgets"
                        isAllCaps = false
                        setTextColor(DevelopUgandaFivemods8Theme.content)
                        setOnClickListener {
                            val kinds = FieldWidgetKind.entries
                            val choice = BooleanArray(kinds.size+1) { if(it==kinds.size)prefs.getBoolean("field58",true)else prefs.getBoolean("show_" + kinds[it].name,true) }
                            DevelopUgandaDialogStyler.PageBuilder(a).setTitle("Workspace widgets")
                                .setMultiChoiceItems((kinds.map { a.getString(it.title) }+"Field Monitor").toTypedArray(),choice.copyOf()) { _,i,on -> choice[i] = on }
                                .setPositiveButton("Apply") { _,_ ->
                                    val edit = prefs.edit()
                                    edit.putBoolean("field58",choice.last())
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
                        WorkflowSetup.toggle(a,panel,"Photo shortcut on the Camera widget","widget_setting_photo",{
                            settings.getBoolean("widget.photo",false)
                        }) { on -> settings.edit().putBoolean("widget.photo",on).apply() }
                        for ((id,label) in fields) WorkflowSetup.toggle(a,panel,label,"widget_setting_$id", {
                            settings.getBoolean("widget." + id,true)
                        }) { on -> settings.edit().putBoolean("widget." + id,on).apply() }
                        WorkflowSetup.sheet(a,"Widget readings",panel).setOnDismissListener {
                            refresh()
                            refreshInstalled(a,FieldWidgetKind.CAMERA)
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
                .setItems((FieldWidgetKind.entries.map { a.getString(it.title) }+"Field Monitor").toTypedArray()) { _, i ->
                    if(i==FieldWidgetKind.entries.size)Panel58.pin(a) else manager.requestPinAppWidget(ComponentName(a, FieldWidgetKind.entries[i].provider), null, null)
                }.setNegativeButton("Cancel", null).show()
        }
    }
}
