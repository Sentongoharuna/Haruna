package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Intent
import android.widget.Button
import android.widget.LinearLayout
import androidx.core.widget.doAfterTextChanged
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

internal data class OperatorAction(val id: String, val group: String, val title: String, val run: () -> Unit)

internal object OperatorWorkflow {
    private const val KEY = "operator.workflow.steps"
    private val defaults = listOf("home.camera","focus","shoot.budget","review.last")
    private fun prefs(a: Activity) = WorkflowSetup.prefs(a)
    private fun step(action: String) = JSONObject().put("id",UUID.randomUUID().toString()).put("action",action)
    private fun steps(a: Activity): MutableList<JSONObject> {
        val raw = prefs(a).getString(KEY,null)
        if (raw == null) {
            val initial = defaults.map(::step).toMutableList()
            save(a,initial)
            return initial
        }
        val arr = JSONArray(raw)
        return (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }.toMutableList()
    }
    private fun save(a: Activity, items: List<JSONObject>) { prefs(a).edit().putString(KEY,JSONArray(items).toString()).apply() }
    private fun route(id: String) = WorkflowRoute("My workflow","Step",id,false) {}
    fun add(a: Activity, action: String) {
        val items = steps(a)
        items.add(step(action))
        save(a,items)
    }
    fun actions(a: Activity, routes: List<WorkflowRoute>, home: List<OperatorAction>, changed: () -> Unit): List<OperatorAction> = buildList {
        addAll(home)
        fun entry(id: String,group: String,title: String,open: () -> Unit) { add(OperatorAction(id,group,title,open)) }
        entry("focus","Shoot","Focus assistant") { FieldFocusAssistant.settings(a,changed) }
        entry("shoot.budget","Prepare","Recording budget and take log") { ProductionRunSheet.show(a) }
        entry("prepare.clarity","Prepare","Clarity settings") { Clarity.prepare(a) }
        entry("direct.clarity","Direct","Clarity comparison") { Clarity.prepare(a,true) }
        entry("review.clarity","Review","Review clarity") { ReviewSource.open(a,inspectClarity=true) }
        entry("review.match","Review","Review shot match") { ReviewSource.open(a,inspectMatch=true) }
        entry("direct.match","Direct","Shot match guides") { ShotMatch.direct(a) }
        entry("review.frame","Review","Review frame check") { ReviewSource.open(a,inspectFrame=true) }
        entry("review.composition","Review","Review composition") { ReviewSource.open(a,inspectGuides=true) }
        entry("review.spot","Review","Compare spot colour") { ReviewSource.open(a,inspectColour=true) }
        entry("review.last","Review","Review take") { ReviewSource.open(a) }
        for (mode in DevelopUgandaModeProfiles.all()) {
            entry("cam.${mode.page}","Cameras","Open ${mode.displayName}") {
                DevelopUgandaModeProfiles.rememberSelected(a,mode.page)
                a.startActivity(Intent(a,mode.destination))
            }
            for (setting in ViewfinderControls.actionNames(mode.page)) {
                entry("dial.${mode.page}.$setting",mode.shortName+" controls",setting) {
                    a.startActivity(Intent(a,mode.destination).putExtra("du_open_camera_setting",setting))
                }
            }
            entry("review.${mode.page}","Review","Review "+mode.shortName+" takes") { ReviewSource.open(a,mode.page) }
            entry("desk.${mode.page}","Cameras","${mode.shortName} switches") { CameraSwitches(a,mode.page).show(a,changed=changed) }
            entry("path.${mode.page}","Cameras","${mode.shortName} shot path") { StudioPath.show(a,CameraSwitches(a,mode.page),changed) }
            entry("clarity.${mode.page}","Cameras","${mode.shortName} clarity") { Clarity.launch(a,mode.page) }
            entry("match.${mode.page}","Cameras","${mode.shortName} shot match") { ShotMatch.launch(a,mode.page) }
            entry("frame.${mode.page}","Cameras","${mode.shortName} frame check") { FrameCheck.launch(a,mode.page) }
            entry("composition.${mode.page}","Cameras","${mode.shortName} composition guides") { CompositionGuides.launch(a,mode.page) }
            entry("spot.${mode.page}","Cameras","${mode.shortName} spot colour") { SpotColour.launch(a,mode.page) }
            entry("resolution.${mode.page}","Cameras","${mode.shortName} recording resolution") { RecordingResolution.launch(a,mode.page) }
            entry("guides.${mode.page}","Cameras","${mode.shortName} framing guides") { CameraFraming.settings(a,mode.page,changed) }
            entry("budget.${mode.page}","Cameras","${mode.shortName} recording budget") { ProductionRunSheet.show(a,mode.page) }
        }
        NumberedToolSetup.titles.forEachIndexed { i,title ->
            entry("tool.${i+1}","Tools",title) {
                a.startActivity(Intent(a,DevelopUgandaAllProCameraActivity::class.java).putExtra("du_open_tool_number",i+1))
            }
            entry("tool.options.${i+1}","Tool options",title) { NumberedToolSetup.detail(a,i+1,changed) }
        }
        for (r in routes.distinctBy { it.id }) entry(r.id,r.stage,r.title,r.open)
    }.distinctBy { it.id }

    fun show(a: Activity, catalog: List<OperatorAction>, changed: () -> Unit) {
        val byId = catalog.associateBy { it.id }
        val body = WorkflowSetup.column(a)
        val summary = WorkflowSetup.title(a,"").apply { tag = "sequence_summary" }
        body.addView(summary)
        val commands = StudioTileGrid(a,133,2)
        body.addView(commands)
        val list = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
        body.addView(list)
        val dialog = DevelopUgandaDialogStyler.PageBuilder(a).setTitle("My workflow")
            .setView(android.widget.ScrollView(a).apply { addView(body) }).setNegativeButton("Done",null).create()
        val p = prefs(a)
        lateinit var render: () -> Unit
        fun update(id: String, edit: (JSONObject) -> Unit) {
            val all = steps(a); all.firstOrNull { it.optString("id") == id }?.let(edit); save(a,all); render()
        }
        fun name(s: JSONObject) = s.optString("name").ifBlank { byId[s.getString("action")]?.title ?: "Unavailable action" }
        fun options(id: String) {
            val s = steps(a).firstOrNull { it.getString("id") == id } ?: return
            val box = WorkflowSetup.column(a)
            val title = name(s)
            fun current() = steps(a).firstOrNull { it.getString("id") == id } ?: s
            WorkflowSetup.toggle(a,box,"Include step","sequence_enabled",{ current().optBoolean("enabled",true) }) { on -> update(id){ it.put("enabled",on) } }
            WorkflowSetup.toggle(a,box,"Completed","sequence_done",{ current().optBoolean("done") }) { on -> update(id){ it.put("done",on) } }
            box.addView(WorkflowSetup.button(a,"Label and note","sequence_edit") {
                val fields = WorkflowSetup.column(a)
                val label = WorkflowSetup.input(a,"Step label").apply { setText(current().optString("name")); tag = "sequence_label" }
                val note = WorkflowSetup.input(a,"Operator note").apply { setSingleLine(false); setText(current().optString("note")); tag = "sequence_note" }
                fields.addView(label); fields.addView(note)
                DevelopUgandaDialogStyler.PageBuilder(a).setTitle("Step details").setView(fields)
                    .setPositiveButton("Save") { _,_ -> update(id){ it.put("name",label.text.toString().trim()).put("note",note.text.toString().trim()) } }
                    .setNegativeButton("Cancel",null).show()
            })
            box.addView(WorkflowSetup.button(a,"Edit step tags","sequence_tags") { WorkflowTags.edit(a,route(id),render) })
            box.addView(WorkflowSetup.button(a,"Move to position…","sequence_move") {
                val rows = steps(a)
                DevelopUgandaDialogStyler.PageBuilder(a).setTitle("Move step to position")
                    .setItems(rows.mapIndexed { i,item -> "${i+1} · ${name(item)}" }.toTypedArray()) { _,pos ->
                        val all = steps(a); val from = all.indexOfFirst { it.getString("id")==id }
                        if (from >= 0) { val item=all.removeAt(from); all.add(pos.coerceAtMost(all.size),item); save(a,all); render() }
                    }.setNegativeButton("Cancel",null).show()
            })
            val options = WorkflowSetup.sheet(a,title,box)
            box.addView(WorkflowSetup.button(a,"Remove step…","sequence_remove") {
                DevelopUgandaDialogStyler.PageBuilder(a).setTitle("Remove $title?")
                    .setNegativeButton("Keep",null).setPositiveButton("Remove") { _,_ ->
                        save(a,steps(a).filter { it.getString("id")!=id })
                        p.edit().remove(WorkflowTags.key(route(id).id)).apply()
                        options.dismiss(); render()
                    }.show()
            })
        }
        fun launch(s: JSONObject) {
            val action = byId[s.getString("action")] ?: return
            dialog.dismiss(); action.run()
        }
        val next = WorkflowSetup.button(a,"Next step","sequence_next") {
            steps(a).firstOrNull { it.optBoolean("enabled",true) && !it.optBoolean("done") && it.optString("action") in byId }?.let(::launch)
        }
        commands.addView(next)
        commands.addView(WorkflowSetup.button(a,"Add action","sequence_add") { picker(a,catalog) { add(a,it.id); render() } })
        commands.addView(WorkflowSetup.button(a,"View options","sequence_view") {
            val box=WorkflowSetup.column(a)
            for ((key,label) in listOf("notes" to "Show notes","tags" to "Show tags","done" to "Show completed","off" to "Show disabled")) {
                val k="sequence.display.$key"
                WorkflowSetup.toggle(a,box,label,k,{ p.getBoolean(k,true) }) { p.edit().putBoolean(k,it).apply(); render() }
            }
            WorkflowSetup.sheet(a,"Workflow display",box)
        })
        commands.addView(WorkflowSetup.button(a,"Share checklist","sequence_share") {
            val rows=steps(a).filter { it.optBoolean("enabled",true) }
            val report=rows.mapIndexed { i,s ->
                val parts=listOf("${i+1}. ${if(s.optBoolean("done")) "[x]" else "[ ]"} ${name(s)}",s.optString("note"),
                    WorkflowTags.assigned(p,route(s.getString("id")).id).joinToString(" · "))
                parts.filter { it.isNotBlank() }.joinToString("\n")
            }.joinToString("\n\n")
            if (report.isNotBlank()) a.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT,report),"Share workflow"))
            else android.widget.Toast.makeText(a,"Include a step to share",android.widget.Toast.LENGTH_SHORT).show()
        })
        render = {
            val rows=steps(a)
            val enabled=rows.filter { it.optBoolean("enabled",true) }
            summary.text="${enabled.count { it.optBoolean("done") }} of ${enabled.size} enabled steps complete"
            val todo=enabled.firstOrNull { !it.optBoolean("done") && it.optString("action") in byId }
            next.requires953("Next becomes available when there is an unfinished task.").isEnabled=todo!=null; next.text=todo?.let { "Next · ${name(it)}" } ?: "No pending step"
            list.removeAllViews()
            for ((index,s) in rows.withIndex()) {
                val on=s.optBoolean("enabled",true); val done=s.optBoolean("done"); val id=s.getString("id")
                if ((!on && !p.getBoolean("sequence.display.off",true)) || (done && !p.getBoolean("sequence.display.done",true))) continue
                val section=WorkflowSetup.column(a)
                StudioCardStyle.bind(section,StudioCardStyle.Role.WORKSPACE)
                val grid=StudioTileGrid(a,108,2); section.addView(grid)
                val action=byId[s.optString("action")]
                grid.addView(WorkflowSetup.button(a,"${index+1}. ${name(s)}","sequence_launch_$id") { launch(s) }.apply { isEnabled=on && action!=null })
                grid.addView(WorkflowSetup.button(a,"Step options","sequence_options_$id") { options(id) })
                val tags=if(p.getBoolean("sequence.display.tags",true)) WorkflowTags.assigned(p,route(id).id) else emptyList()
                val info = listOfNotNull(action?.group,if (!on) "Off" else if(done) "Done" else "Ready") + tags
                section.addView(WorkflowSetup.title(a,info.joinToString(" · ")))
                if (s.optString("note").isNotBlank() && p.getBoolean("sequence.display.notes",true)) section.addView(WorkflowSetup.title(a,s.optString("note")))
                list.addView(section)
            }
            changed()
        }
        render(); DevelopUgandaDialogStyler.show(dialog)
    }

    private fun picker(a: Activity,catalog: List<OperatorAction>,pick: (OperatorAction)->Unit) {
        val body=WorkflowSetup.column(a)
        val search=WorkflowSetup.input(a,"Find action or card tag").apply { tag="sequence_search" }
        body.addView(search)
        val groups=LinearLayout(a)
        body.addView(android.widget.HorizontalScrollView(a).apply { addView(groups) })
        val list=LinearLayout(a).apply { orientation=LinearLayout.VERTICAL }; body.addView(list)
        val dialog=DevelopUgandaDialogStyler.PageBuilder(a).setTitle("Add workflow action")
            .setView(android.widget.ScrollView(a).apply { addView(body) }).setNegativeButton("Cancel",null).create()
        var group="All"
        val p=prefs(a)
        fun render() {
            val q=search.text.toString().trim(); list.removeAllViews()
            val matches=catalog.filter { x -> (group=="All" || group==x.group) && (q.isEmpty() || x.title.contains(q,true) ||
                x.group.contains(q,true) || WorkflowTags.assigned(p,x.id).any { it.contains(q,true) }) }
            for (x in matches) list.addView(WorkflowSetup.button(a,"${x.title} · ${x.group}","sequence_pick_${x.id}") { dialog.dismiss(); pick(x) })
            if (matches.isEmpty()) list.addView(WorkflowSetup.title(a,"No matching actions"))
            for (i in 0 until groups.childCount) { val b=groups.getChildAt(i) as Button; b.isSelected=b.contentDescription==group; b.text=(if(b.isSelected) "✓ " else "")+b.contentDescription }
        }
        for (g in listOf("All")+catalog.map { it.group }.distinct()) groups.addView(WorkflowSetup.button(a,g,"sequence_group_$g") { group=g; render() }.apply { contentDescription=g })
        body.isFocusableInTouchMode=true; body.requestFocus()
        search.doAfterTextChanged { render() }; render(); DevelopUgandaDialogStyler.show(dialog)
    }
}
