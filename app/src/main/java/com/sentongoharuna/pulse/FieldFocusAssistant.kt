package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.RectF
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout

internal object FieldFocusAssistant {
    private fun prefs(c: Context) = c.duSharedPreferences("develop_uganda_v251_pro_assist", Context.MODE_PRIVATE)
    fun mode(c: Context): Int {
        val p = prefs(c)
        return p.getInt("monitor_mode", if (p.getBoolean("pro_assist", false)) 3 else 0).coerceIn(0, 3)
    }
    fun hasPeaking(c: Context) = mode(c) and 1 != 0
    fun setPeak(c: Context, on: Boolean) {
        val next = if (on) mode(c) or 1 else mode(c) and 2
        prefs(c).edit().putInt("monitor_mode", next).putBoolean("pro_assist", next != 0).apply()
    }
    private val colours = listOf("App accent", "Cyan", "Green", "White", "Red", "Yellow", "Magenta", "Blue")
    fun colour(c: Context): Int = when (prefs(c).getInt("focus_colour", 0)) {
        1 -> Color.CYAN; 2 -> Color.GREEN; 3 -> Color.WHITE; 4 -> Color.RED
        5 -> Color.YELLOW; 6 -> Color.MAGENTA; 7 -> Color.rgb(90,158,255)
        else -> DevelopUgandaFivemods8Theme.accent
    }
    fun threshold(c: Context) = when (prefs(c).getInt("focus_threshold", 0)) { 1 -> 46; 2 -> 110; else -> 76 }
    fun center(c: Context) = prefs(c).getBoolean("focus_center_guide", false)

    data class Display(val region: Int, val split: Boolean, val boundary: Boolean, val density: Boolean,
                       val opacity: Int, val stroke: Float)
    private val regions = listOf("Full frame","Centre box","Left third","Right third","Upper half","Lower half")
    private val strokes = listOf(2.2f,1f,3.5f,5f)
    private val opacities = listOf(100,75,50,25)
    fun display(c: Context): Display {
        val p = prefs(c)
        return Display(p.getInt("focus_region",0),p.getBoolean("focus_split",false),
            p.getBoolean("focus_boundary",true),p.getBoolean("focus_density",false),
            opacities.getOrElse(p.getInt("focus_opacity",0)) { 100 },
            strokes.getOrElse(p.getInt("focus_stroke",0)) { 2.2f })
    }
    fun region(index: Int): RectF = when (index) {
        1 -> RectF(.25f,.25f,.75f,.75f)
        2 -> RectF(0f,0f,1f/3f,1f)
        3 -> RectF(2f/3f,0f,1f,1f)
        4 -> RectF(0f,0f,1f,.5f)
        5 -> RectF(0f,.5f,1f,1f)
        else -> RectF(0f,0f,1f,1f)
    }

    fun settings(a: Activity, changed: () -> Unit) {
        val p = prefs(a)
        val body = WorkflowSetup.column(a)
        val bitmap = BitmapFactory.decodeResource(a.resources,R.drawable.focus_reference)
        body.addView(WorkflowSetup.title(a,"Reference frame · highlight preview"))
        val frame = FrameLayout(a)
        val picture = ImageView(a).apply {
            setImageBitmap(bitmap)
            scaleType = ImageView.ScaleType.FIT_XY
            importantForAccessibility = android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        val overlay = DevelopUgandaShotAssistView(a).apply { tag = "focus_sample" }
        frame.addView(picture,FrameLayout.LayoutParams(-1,-1))
        frame.addView(overlay,FrameLayout.LayoutParams(-1,-1))
        // Fit the same reference aspect on both phone and unfolded screens.
        val sample = object : FrameLayout(a) {
            override fun onMeasure(w: Int,h: Int) {
                val width = MeasureSpec.getSize(w)
                val maxHeight = (195 * resources.displayMetrics.density).toInt()
                val height = minOf(maxHeight,width * bitmap.height / bitmap.width)
                val childWidth = height * bitmap.width / bitmap.height
                (frame.layoutParams as FrameLayout.LayoutParams).apply {
                    this.width = childWidth; this.height = height; gravity = android.view.Gravity.CENTER
                }
                super.onMeasure(w,MeasureSpec.makeMeasureSpec(height,MeasureSpec.EXACTLY))
            }
        }
        sample.addView(frame)
        body.addView(sample,LinearLayout.LayoutParams(-1,-2))
        fun refresh() {
            overlay.updateFocusStyle()
            overlay.setAssistMode(if (hasPeaking(a)) DevelopUgandaShotAssistView.MODE_PEAK else DevelopUgandaShotAssistView.MODE_OFF)
            if (overlay.width > 0) overlay.submitFrame(bitmap)
        }
        overlay.addOnLayoutChangeListener { _,l,t,r,b,ol,ot,oright,ob ->
            if (r-l != oright-ol || b-t != ob-ot) refresh()
        }
        fun change() { refresh(); changed() }
        WorkflowSetup.toggle(a,body,"Edge highlights","focus_enabled",{ hasPeaking(a) }) { setPeak(a,it); change() }
        fun toggle(key: String,label: String,default: Boolean) {
            WorkflowSetup.toggle(a,body,label,key,{ p.getBoolean(key,default) }) { p.edit().putBoolean(key,it).apply(); change() }
        }
        fun choice(key: String,label: String,values: List<String>) {
            fun index() = p.getInt(key,0).coerceIn(values.indices)
            val button = WorkflowSetup.button(a,"",key) {}
            fun sync() { button.text = "$label · ${values[index()]}" }
            button.setOnClickListener {
                DevelopUgandaDialogStyler.PageBuilder(a).setTitle(label)
                    .setSingleChoiceItems(values.toTypedArray(),index()) { dialog,i ->
                        p.edit().putInt(key,i).apply(); dialog.dismiss(); sync(); change()
                    }.setNegativeButton("Cancel",null).show()
            }
            sync(); body.addView(button)
        }
        toggle("focus_split","Compare left original / right highlights",false)
        choice("focus_region","Analysis area",regions)
        choice("focus_colour","Highlight colour",colours)
        choice("focus_threshold","Edge sensitivity",listOf("Standard","More edges","Strong edges only"))
        choice("focus_stroke","Highlight weight",listOf("Standard","Fine","Bold","Heavy"))
        choice("focus_opacity","Highlight opacity",opacities.map { "$it%" })
        toggle("focus_boundary","Outline analysis area",true)
        toggle("focus_density","Show edge coverage",false)
        toggle("focus_center_guide","Centre guide",false)
        refresh()
        WorkflowSetup.sheet(a,"Focus assistant",body)
    }
}
