package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Intent
import android.view.View
import android.widget.LinearLayout
import android.widget.Toast

/** Only explicit tool taps run a shortcut. Merely opening Home or enabling a shortcut does nothing to the camera. */
internal object StudioToolActions {
    val captions=listOf(
        "Open the two-photo studio","Open Night View","Open the Light Scope",
        "Inspect motion history","Toggle Action Priority AF","Toggle Auto Type recognition",
        "Toggle front camera head focus","Show camera capabilities","Open 360° video import",
        "Open 3D reconstruction","Show the lens aperture bar","Open colour alignment"
    )
    fun key(n:Int)="tools.direct.$n"
    fun toggle(a:Activity,body:LinearLayout,n:Int) {
        val p=WorkflowSetup.prefs(a)
        val k=key(n)
        WorkflowSetup.toggle(a,body,captions[n-1],k,{p.getBoolean(k,false)}) { on ->
            p.edit().putBoolean(k,on).apply()
        }
    }
    fun directory(a:Activity) {
        val body=WorkflowSetup.column(a)
        body.addView(WorkflowSetup.title(a,"On goes straight to the named action when you tap Open. Off opens the controls first."))
        val groups=linkedMapOf("Scene" to listOf(1,2,3,10),"Tracking" to listOf(4,5,6,7),"Capture" to listOf(8,9,11,12))
        val p=WorkflowSetup.prefs(a)
        val tabs=StudioTileGrid(a,67,4)
        val list=LinearLayout(a).apply { orientation=LinearLayout.VERTICAL }
        body.addView(tabs)
        body.addView(list)
        fun render(name:String) {
            list.removeAllViews()
            (groups.keys.toList()+"Stars").forEachIndexed { index,title -> tabs.getChildAt(index).isSelected=title==name }
            val ids=if(name=="Stars")(1..12).filter { p.getBoolean("tools.star.$it",false) } else groups.getValue(name)
            if(ids.isEmpty())list.addView(WorkflowSetup.title(a,"Star a tool in Scene, Tracking or Capture. Your shortcuts appear here."))
            for(n in ids) {
                val heading=WorkflowSetup.title(a,n.toString().padStart(2,'0')+"   "+NumberedToolSetup.titles[n-1])
                if(p.getBoolean("tools.verified.$n",false))heading.append("   ✓")
                heading.setPadding(6,22,6,12)
                heading.setTypeface(heading.typeface,android.graphics.Typeface.BOLD)
                val header=LinearLayout(a).apply {gravity=android.view.Gravity.CENTER_VERTICAL}
                header.addView(heading,LinearLayout.LayoutParams(0,-2,1f))
                val starKey="tools.star.$n"
                val star=WorkflowSetup.button(a,"","directory_star_$n") {
                    p.edit().putBoolean(starKey,!p.getBoolean(starKey,false)).apply()
                    render(name)
                }.apply {
                    val saved=p.getBoolean(starKey,false)
                    isSelected=saved
                    contentDescription=(if(saved)"Unstar " else "Star ")+NumberedToolSetup.titles[n-1]
                    text=if(saved)"★" else "☆"
                    textSize=21f
                    setPadding(0,0,0,0)
                    setTextColor(InterfaceSkin.active(a).stage("Prepare"))
                }
                val side=DevelopUgandaFivemods8Theme.touchMinimumPx
                header.addView(star,LinearLayout.LayoutParams(side,side))
                list.addView(header)
                toggle(a,list,n)
                val actions=StudioTileGrid(a,106,2)
                actions.addView(WorkflowSetup.button(a,"Open","directory_open_$n") {
                    a.startActivity(Intent(a,DevelopUgandaAllProCameraActivity::class.java).putExtra("du_open_tool_number",n))
                })
                actions.addView(WorkflowSetup.button(a,"Options","directory_edit_$n") {
                    NumberedToolSetup.detail(a,n) { render(name) }
                })
                list.addView(actions)
                if(n==8) list.addView(WorkflowSetup.title(a,"This camera path has no verified global shutter."))
            }
        }
        for(name in groups.keys.toList()+"Stars") tabs.addView(WorkflowSetup.button(a,name,"directory_$name") { render(name) }.apply {
            minWidth=0;minimumWidth=0;setPadding(3,2,3,2)
        })
        render("Scene")
        WorkflowSetup.sheet(a,"Main camera · 12 tools",body)
    }

    private val targets=mapOf(1 to "du_corner_studio_action",2 to "tool02_open_night_view",
        3 to "tool03_open_scope",4 to "tool04_open_history",9 to "studio_open_sphere",
        10 to "studio_open_scene",11 to "studio_open_iris",12 to "studio_open_fringe")

    fun execute(a:DevelopUgandaCameraActivity,n:Int,row:CameraToolRow,close:()->Unit):Boolean {
        if(!WorkflowSetup.prefs(a).getBoolean(key(n),false) || a.isFinishing || a.isDestroyed) return false
        val target=targets[n]
        if(target!=null) {
            val action=row.controls.findViewWithTag<View>(target) ?: return false
            if(!action.isEnabled || !action.hasOnClickListeners()) return false
            close()
            return action.performClick()
        }
        if(n !in 5..8 || (n!=8 && a.studioRecording())) return false
        close()
        val message=when(n) {
            5 -> a.v287SetFocusMode(if(a.v255SubjectTrackingMode()=="ACTION") "CONTINUOUS" else "ACTION")
            6 -> a.v287SetFocusMode(if(a.v255SubjectTrackingMode()=="AUTO TYPE") "CONTINUOUS" else "AUTO TYPE")
            7 -> {
                a.setHeadFocusEnabled(a.headFocusStatus()=="OFF")
                a.headFocusStatus()
            }
            else -> {
                DevelopUgandaDialogStyler.PageBuilder(a).setTitle("Whole-frame capture")
                    .setMessage("No verified global shutter is available here.\n\n"+a.v287CameraCapabilitySummary())
                    .setNegativeButton("Done",null).show()
                return true
            }
        }
        Toast.makeText(a,message,Toast.LENGTH_SHORT).show()
        return true
    }
}
