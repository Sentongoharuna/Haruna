package com.sentongoharuna.pulse

import android.app.Activity

internal object NumberedToolSetup {
    val titles = listOf("Around Corners Studio","Night View","Light Scope","Motion Events","Action Priority",
        "Subject Recognition","Head-Align AF","Whole-frame Instant Capture","Reframe later","Filmed location to 3D scene","Physical Iris","Metalens Color Fringe Correction")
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
        val dialog = WorkflowSetup.sheet(a,"Camera tool menu",body)
        dialog.setOnDismissListener { changed() }
    }
}
