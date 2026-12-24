package com.sentongoharuna.pulse

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Environment
import android.os.StatFs
import android.os.Bundle
import android.widget.ScrollView
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.floor

internal object ProductionRunSheet {
    private val kinds = listOf("Keep", "Retake", "Note")

    // Decimal GB and megabits per second. Add an explicit audio allowance per copy.
    fun minutes(bytes: Long?, reserveGb: Int, videoMbps: Int?, copies: Int): Long? {
        if (bytes == null || bytes < 0 || reserveGb < 0 || videoMbps == null || videoMbps <= 0 || copies <= 0) return null
        val usable = (bytes - reserveGb * 1_000_000_000L).coerceAtLeast(0)
        return floor(usable * 8.0 / ((videoMbps * 1_000_000.0 + 192_000.0) * copies * 60)).toLong()
    }

    private fun availableBytes(a: Context): Long? {
        return runCatching {
            val dir = a.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: return null
            if (Environment.getExternalStorageState(dir) == Environment.MEDIA_MOUNTED) StatFs(dir.path).availableBytes else null
        }.getOrNull()
    }

    private fun timeText(minutes: Long): String {
        val hours = minutes / 60
        return if (hours == 0L) "$minutes min" else "${hours}h ${minutes % 60}m"
    }

    data class Estimate(val manualRate: Int, val target: Int?, val reserve: Int, val copies: Int,
                        val planned: Int, val bytes: Long?) {
        val capacity = minutes(bytes, reserve, if (manualRate == 0) target else manualRate, copies)
        val reading = when {
            bytes == null -> "Recording storage unavailable"
            capacity == null -> "Choose a planning bitrate"
            else -> "Estimated recording time · " + timeText(capacity)
        }
        val margin = capacity?.let { if (it >= planned) "After a $planned min shoot · ${timeText(it - planned)} left"
            else "Planned shoot exceeds budget by ${timeText(planned - it)}" }
    }

    fun estimate(c: Context, page: DevelopUgandaCameraPage): Estimate {
        val p = WorkflowSetup.prefs(c)
        fun value(key: String, fallback: Int) = p.getInt("run.${page.name}.$key",fallback)
        return Estimate(value("rate",0),DevelopUgandaModeProfiles.forPage(page).targetBitrateBps?.div(1_000_000),
            value("reserve",2),value("copies",1),value("duration",10),availableBytes(c))
    }

    fun show(a: Activity, initial: DevelopUgandaCameraPage = DevelopUgandaModeProfiles.selected(a).page) {
        var page = initial
        val prefs = WorkflowSetup.prefs(a)
        val log = ProductionRunLog.from(a)
        val body = WorkflowSetup.column(a)
        val head = WorkflowSetup.title(a, "").apply { tag = "run_camera" }
        val cam = WorkflowSetup.button(a,"Choose camera","run_choose_camera") {}
        val tabs = StudioTileGrid(a,110,2)
        val content = WorkflowSetup.column(a)
        body.addView(head); body.addView(cam); body.addView(tabs); body.addView(content)
        val planner = WorkflowSetup.button(a,"Recording budget","run_plan") {}
        val journal = WorkflowSetup.button(a,"Take log","run_log") {}
        tabs.addView(planner); tabs.addView(journal)
        val history = mutableListOf<Long>()
        var kindFilter: String? = null
        var search = ""
        var inLog = (a as? ProductionRunSheetActivity)?.logOpen == true
        fun mode() = DevelopUgandaModeProfiles.forPage(page)
        fun key(option: String) = "run.${page.name}.$option"
        fun line(label: String, id: String) = WorkflowSetup.title(a,label).apply { tag=id; content.addView(this) }
        fun control(label: String,id: String,action: () -> Unit) =
            WorkflowSetup.button(a,label,id,action).also { content.addView(it) }
        fun choice(title: String, options: List<String>, selected: Int, choose: (Int) -> Unit) {
            DevelopUgandaDialogStyler.PageBuilder(a).setTitle(title)
                .setSingleChoiceItems(options.toTypedArray(),selected) { dialog,i -> dialog.dismiss(); choose(i) }
                .setNegativeButton("Cancel",null).show()
        }
        fun describe(e: ProductionRunLog.Entry): String {
            val stamp = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(e.time))
            val context = listOfNotNull(e.project.takeIf { it.isNotBlank() }, e.scene?.let { "Scene $it" },
                e.take?.let { "Take $it" }).joinToString(" · ")
            return listOf("${e.kind} · ${e.camera} · $stamp",context,e.note).filter { it.isNotBlank() }.joinToString("\n")
        }

        lateinit var render: () -> Unit
        fun plan() {
            val plan = estimate(a,page)
            val (manualRate,target,reserve,copies,planned,bytes) = plan
            line(plan.reading,"run_capacity")
            if(Glass93.on(a)){
                val sample=SignalLights.read(a)
                line("Battery "+sample.power+"   ·   Heat "+sample.thermal,"run93_thermal")
                plan.capacity?.let { minutes ->
                    val pct=(100.0*plan.planned/minutes.coerceAtLeast(1)).coerceIn(0.0,100.0).toInt()
                    content.addView(android.widget.ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal).apply{
                        max=100
                        progress=pct
                        progressTintList=android.content.res.ColorStateList.valueOf(if(minutes<plan.planned)warm76 else mint76)
                        contentDescription=if(minutes<plan.planned)"Plan exceeds available recording time" else "Plan uses $pct percent of available recording time"
                    })
                }
            }
            plan.margin?.let { line(it,"run_margin") }
            if (bytes != null) line(String.format(Locale.getDefault(),"%.1f GB free · %d GB reserved",bytes / 1_000_000_000.0,reserve),"run_free")
            fun picker(id: String,label: String,values: List<Int>,captions: List<String>,value: Int,unit: String) {
                val index = values.indexOf(value)
                fun save(n: Int) {
                    prefs.edit().putInt(key(id),n).apply()
                    FieldWidgets.refreshInstalled(a,FieldWidgetKind.BUDGET)
                    render()
                }
                val current = captions.getOrNull(index) ?: "$value $unit".trim()
                control("$label · $current","run_$id") {
                    choice(label,captions + "Custom value…",index) { i ->
                        if (i < values.size) save(values[i]) else {
                            val input = WorkflowSetup.input(a,unit.ifEmpty { label }).apply {
                                tag = "run_custom_value"
                                inputType = android.text.InputType.TYPE_CLASS_NUMBER
                                setText(value.toString()); selectAll()
                            }
                            val dlg = DevelopUgandaDialogStyler.PageBuilder(a).setTitle(label)
                                .setView(input).setNegativeButton("Cancel",null).setPositiveButton("Apply",null).show()
                            dlg.getButton(-1).setOnClickListener {
                                val n = input.text.toString().trim().toIntOrNull()
                                val minimum = if (id == "reserve") 0 else 1
                                if (n == null || n < minimum) input.error = "Enter a whole number of $minimum or more"
                                else { dlg.dismiss(); save(n) }
                            }
                        }
                    }
                }
            }
            val rates = listOf(0,5,7,8,12,18,24,35,50,100)
            picker("rate","Video bitrate",rates, listOf(target?.let { "Mode target $it Mbps" } ?: "Mode target unavailable") +
                rates.drop(1).map { "$it Mbps" },manualRate,"Mbps")
            val reserves = listOf(0,1,2,5,10,20)
            picker("reserve","Keep free",reserves,reserves.map { "$it GB" },reserve,"GB")
            picker("copies","Simultaneous local copies",listOf(1,2,3),listOf("1","2","3"),copies,"")
            val durations = listOf(5,10,15,30,45,60,90,120,180)
            picker("duration","Planned shoot",durations,durations.map { "$it min" },planned,"min")
            val flag = key("assumptions")
            WorkflowSetup.toggle(a,content,"Show estimate details","run_assumptions",{prefs.getBoolean(flag,true)}) {
                prefs.edit().putBoolean(flag,it).apply(); render()
            }
            if (prefs.getBoolean(flag,true)) line("Uses the primary recording volume, the same video rate for each copy and 192 kbps audio per copy. Actual file sizes vary.","run_basis")
            control("Refresh storage","run_refresh") { render() }
        }

        fun addEntry(kind: String) {
            val snapshot = runCatching { DevelopUgandaV28012ProWorkflowConsole.snapshot(a) }.getOrNull()
            val input = WorkflowSetup.input(a,if (kind == "Note") "Write a note" else "Optional note").apply {
                isSingleLine = false; minLines = 2; tag = "run_note_input"
            }
            val builder = DevelopUgandaDialogStyler.PageBuilder(a).setTitle("Log " + kind.lowercase(Locale.ROOT))
                .setView(input).setMessage(snapshot?.let { "${mode().shortName} · ${it.project} · Scene ${it.scene} · Take ${it.take}" }
                    ?: "${mode().shortName} · Slate unavailable")
            val d = builder.setNegativeButton("Cancel",null).setPositiveButton("Save",null).show()
            d.getButton(-1).setOnClickListener {
                val note = input.text.toString().trim()
                if (kind == "Note" && note.isEmpty()) { input.error = "Enter a note"; return@setOnClickListener }
                log.add(page.name,snapshot?.project.orEmpty(),snapshot?.scene,snapshot?.take,kind,note)
                d.dismiss(); history.clear(); kindFilter = null; search = ""; render()
            }
        }

        fun journal() {
            val toolbar = StudioTileGrid(a,86,3).also { content.addView(it) }
            kinds.forEach { kind -> toolbar.addView(WorkflowSetup.button(a,kind,"run_add_$kind") { addEntry(kind) }) }
            val filterKey = "run.log.currentCamera"
            WorkflowSetup.toggle(a,content,"Only this camera","run_current_camera",{prefs.getBoolean(filterKey,true)}) {
                prefs.edit().putBoolean(filterKey,it).apply(); history.clear(); render()
            }
            val filters = listOf("All marks") + kinds
            control("Show · " + (kindFilter ?: filters.first()),"run_filter") {
                choice("Filter take log",filters,filters.indexOf(kindFilter ?: filters.first())) { i ->
                    kindFilter = filters[i].takeIf { i > 0 }; history.clear(); render()
                }
            }
            control(if (search.isEmpty()) "Search notes and projects" else "Search · $search","run_search") {
                val input = WorkflowSetup.input(a,"Note or project").apply { setText(search); tag = "take_search_text" }
                DevelopUgandaDialogStyler.PageBuilder(a).setTitle("Search take log").setView(input)
                    .setPositiveButton("Search") { _,_ -> search = input.text.toString().trim(); history.clear(); render() }
                    .setNeutralButton("Clear") { _,_ -> search = ""; history.clear(); render() }
                    .setNegativeButton("Cancel",null).show()
            }
            val rows = log.page(page.name.takeIf { prefs.getBoolean(filterKey,true) },kindFilter,history.lastOrNull(),13,search)
            val visible = rows.take(12)
            if (rows.isEmpty()) line("No marks in this view","run_empty")
            for (entry in visible) {
                val label = describe(entry)
                control(label,"run_mark_${entry.id}") {
                    val detail = WorkflowSetup.column(a)
                    detail.addView(WorkflowSetup.title(a,label))
                    detail.addView(WorkflowSetup.button(a,"Share mark…","run_share_mark") {
                        val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(android.content.Intent.EXTRA_TEXT,label)
                        }
                        a.startActivity(android.content.Intent.createChooser(send,"Share take mark"))
                    })
                    DevelopUgandaDialogStyler.PageBuilder(a).setTitle(entry.kind).setView(detail)
                        .setPositiveButton("Copy") { _,_ ->
                            val clipboard = a.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Take mark",label))
                        }.setNeutralButton("Delete…") { _,_ ->
                            DevelopUgandaDialogStyler.PageBuilder(a).setTitle("Delete this mark?").setMessage(label)
                                .setNegativeButton("Keep",null).setPositiveButton("Delete") { _,_ ->
                                    log.remove(entry.id); history.clear(); render()
                                }.show()
                        }.setNegativeButton("Done",null).show()
                }.gravity = android.view.Gravity.START or android.view.Gravity.CENTER_VERTICAL
            }
            if (history.isNotEmpty()) control("Newer marks","run_newer") { history.removeAt(history.lastIndex); render() }
            if (rows.size > visible.size) control("Older marks","run_older") { history.add(visible.last().id); render() }
        }

        render = {
            if (a is ProductionRunSheetActivity) { a.activeCamera = page; a.logOpen = inLog }
            head.text = mode().displayName
            planner.isSelected = !inLog; journal.isSelected = inLog
            planner.text = if (inLog) "Recording budget" else "✓ Recording budget"
            journal.text = if (inLog) "✓ Take log" else "Take log"
            content.removeAllViews()
            if (inLog) journal() else plan()
        }
        planner.setOnClickListener { inLog=false; render() }
        journal.setOnClickListener { inLog=true; render() }
        cam.setOnClickListener {
            val modes = DevelopUgandaModeProfiles.all()
            choice("Plan for camera",modes.map { it.displayName },modes.indexOfFirst { it.page == page }) { i ->
                page=modes[i].page; history.clear(); render()
            }
        }
        render()
        if (a is ProductionRunSheetActivity) {
            body.addView(WorkflowSetup.title(a,"Production run sheet"),0)
            body.addView(WorkflowSetup.button(a,"Done","run_done") { a.finish() })
            body.addView(WorkflowSetup.button(a,"Camera glass","sheet_glass16"){LensGlass16.show(a)},1)
            a.setContentView(LensPane16(a,ScrollView(a).apply {
                setBackgroundColor(DevelopUgandaFivemods8Theme.surface)
                addView(body)
            }))
        } else WorkflowSetup.sheet(a,"Production run sheet",body)
    }
}

class ProductionRunSheetActivity : Activity() {
    internal var activeCamera = DevelopUgandaCameraPage.MAIN
    internal var logOpen = false
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val requested = savedInstanceState?.getString("camera") ?: intent.getStringExtra("camera")
        activeCamera = DevelopUgandaCameraPage.values().firstOrNull { it.name == requested }
            ?: DevelopUgandaModeProfiles.selected(this).page
        logOpen = savedInstanceState?.getBoolean("logOpen") ?: false
        ProductionRunSheet.show(this, activeCamera)
    }
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("camera", activeCamera.name)
        outState.putBoolean("logOpen", logOpen)
    }
}
