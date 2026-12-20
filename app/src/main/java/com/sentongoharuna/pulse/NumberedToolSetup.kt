package com.sentongoharuna.pulse

import android.app.Activity

internal object NumberedToolSetup {
    val titles = listOf("Around Corners Studio","Night View","Light Scope","Motion Events","Action Priority",
        "Subject Recognition","Head-Align AF","Whole-frame Instant Capture","Reframe later","Filmed location to 3D scene","Physical Iris","Metalens Color Fringe Correction")
    private val checks40=listOf(72,58,87,75,49,68,62,56,73,79,52,48)
    fun show(a: Activity, changed: () -> Unit) {
        val p = WorkflowSetup.prefs(a)
        val body = WorkflowSetup.column(a)
        fun option(key: String, title: String, default: Boolean) {
            WorkflowSetup.toggle(a,body,title,key,{ p.getBoolean(key,default) }) { p.edit().putBoolean(key,it).apply() }
        }
        option("tools.status","Show tool readings",true)
        option("tools.resume","Show last-used shortcut",true)
        option("tools.pinned","Show pinned shortcut",true)
        for ((i,title) in titles.withIndex()) option("tools.show.${i+1}","${i+1}  $title",true)
        body.addView(WorkflowSetup.button(a,"Individual tool options","tools.individual") {
            DevelopUgandaDialogStyler.PageBuilder(a).setTitle("Choose a tool")
                .setItems(titles.mapIndexed { i,title -> "${i+1}  $title" }.toTypedArray()) { _,i -> detail(a,i+1) {} }
                .setNegativeButton("Cancel",null).show()
        })
        val dialog = WorkflowSetup.sheet(a,"Camera tool menu",body)
        dialog.setOnDismissListener { changed() }
    }

    fun detail(a: Activity, number: Int, changed: () -> Unit) {
        val p = WorkflowSetup.prefs(a)
        val body = WorkflowSetup.column(a)
        val rows = WorkflowSetup.column(a)
        body.addView(rows)
        fun render() {
            rows.removeAllViews()
            fun option(field: String, label: String, fallback: Boolean) {
                val key = "tools.$field.$number"
                WorkflowSetup.toggle(a,rows,label,key,{ p.getBoolean(key,fallback) }) { p.edit().putBoolean(key,it).apply() }
            }
            option("show","Show in camera tool menu",true)
            rows.addView(WorkflowSetup.title(a,"Quick action when tapped · hold the menu item for controls"))
            StudioToolActions.toggle(a,rows,number)
            rows.addView(WorkflowSetup.button(a,FieldLab53.names[number],"tools.lab53."+number){FieldLab53.launch(a,number)})
            val companionId=checks40[number-1]
            rows.addView(WorkflowSetup.button(a,"Field check   /   "+EngineIndex.name(companionId),"tools.check.$number") {
                EngineIndex.open(a,Cam19.MAIN,companionId)
            })
            if(number==6)option("precise","Only show general object scores of 60% or higher",false)
            option("verified","Field check complete",false)
            option("star","Star this tool",false)
            option("reading","Show its menu reading",p.getBoolean("tools.status",true))
            option("export","Include in tool metadata when its burn-in group is enabled",true)
        }
        render()
        if(Studio41.on(a,Cam19.MAIN,95)){
            val k="tools.note45.$number"
            val input=WorkflowSetup.input(a,"Field note for "+titles[number-1])
            input.setText(p.getString(k,""));body.addView(input)
            body.addView(WorkflowSetup.button(a,"Save note with this tool","tools.note.$number"){
                p.edit().putString(k,input.text.toString().trim().take(200)).apply()
                android.widget.Toast.makeText(a,"Tool note saved",android.widget.Toast.LENGTH_SHORT).show()
            })
        }
        body.addView(WorkflowSetup.button(a,"Add tool to My workflow","tools.workflow.$number") {
            OperatorWorkflow.add(a,"tool.$number")
            android.widget.Toast.makeText(a,"Step added to My workflow",android.widget.Toast.LENGTH_SHORT).show()
        })
        body.addView(WorkflowSetup.button(a,"Restore tool defaults","tools.defaults.$number") {
            p.edit().remove("tools.show.$number").remove(StudioToolActions.key(number)).remove("tools.star.$number").remove("tools.reading.$number").remove("tools.export.$number").remove("tools.precise.$number").remove("tools.verified.$number").remove("tools.note45.$number").apply()
            render()
        })
        WorkflowSetup.sheet(a,titles[number-1],body).setOnDismissListener { changed() }
    }
}
