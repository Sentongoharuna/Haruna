package com.sentongoharuna.pulse

import android.app.Activity
import android.widget.LinearLayout
import androidx.camera.view.PreviewView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/** Display only. No camera restart or change to still or video output. */
internal object FinderFraming {
    fun immersive(activity:Activity) {
        val window=activity.window
        WindowCompat.setDecorFitsSystemWindows(window,false)
        WindowCompat.getInsetsController(window,window.decorView).apply {
            systemBarsBehavior=WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }
    fun add(a:Activity,page:DevelopUgandaCameraPage,preview:PreviewView,body:LinearLayout) {
        val key="finder.$page.full"
        val prefs=WorkflowSetup.prefs(a)
        val group=StudioTileGrid(a,90,3)
        val hint=WorkflowSetup.title(a,"")
        fun table()=when(a){
            is DevelopUgandaCameraActivity->a.tabletop
            is DevelopUgandaLiveActivity->a.tabletop
            else->null
        }
        fun refresh() {
            val fit=FinderPlan.read(a,page).full
            val selected=if(!prefs.contains(key))2 else if(fit)1 else 0
            for(i in 0..2)group.getChildAt(i).isSelected=i==selected
            hint.text=when{
                table()?.active==true->"Tabletop fits the whole frame. Your choice applies when you unfold."
                fit->"Whole frame · Bars may appear at the edges."
                else->"Full screen · Preview edges may be cropped. Saved framing stays the same."
            }
        }
        body.addView(WorkflowSetup.title(a,"Camera view"))
        listOf("Fill screen","Fit frame","Use default").forEachIndexed { index,label->
            val tag=listOf("fill","fit","default")[index]
            val button=WorkflowSetup.button(a,label,"finder_"+tag) {
                prefs.edit().apply {
                    if(index==2)remove(key) else putBoolean(key,index==1)
                }.apply()
                val scale=FinderPlan.read(a,page).scale()
                if(a is DevelopUgandaLiveActivity) a.expandPreviewForFraming()
                val layout=table()
                if(layout==null)preview.scaleType=scale else layout.changeFraming(scale)
                if(layout?.active!=true)immersive(a)
                refresh()
            }
            group.addView(button.apply {
                minWidth=0;minimumWidth=0;setPadding(4,0,4,0)
                minimumHeight=(48*resources.displayMetrics.density).toInt()
            })
        }
        body.addView(group);body.addView(hint);refresh()
    }
}
