package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.widget.LinearLayout
import kotlin.math.min

internal object CameraFraming {
    val ratios = linkedMapOf("Preview" to 0f, "16:9" to 16f/9, "9:16" to 9f/16, "1:1" to 1f,
        "4:3" to 4f/3, "4:5" to 4f/5, "2.39:1" to 2.39f, "14:9" to 14f/9, "1.85:1" to 1.85f,
        "2:1" to 2f, "2.35:1" to 2.35f, "2.4:1" to 2.4f, "2.76:1" to 2.76f)
    private val colours = linkedMapOf("White" to Color.WHITE, "Cyan" to Color.CYAN, "Amber" to Color.rgb(255,202,110), "Green" to Color.GREEN)
    data class Guide(val enabled: Boolean, val thirds: Boolean, val action: Boolean, val title: Boolean,
        val cross: Boolean, val labels: Boolean, val mask: Boolean, val ratio: String, val colour: Int, val opacity: Int,
        val dot: Boolean, val diagonals: Boolean, val golden: Boolean, val weight: Int, val shade: Int)
    fun key(page: DevelopUgandaCameraPage, field: String) = "guide.${page.name}.$field"
    fun read(c: Context, page: DevelopUgandaCameraPage): Guide {
        val p = WorkflowSetup.prefs(c)
        fun flag(name: String, default: Boolean) = p.getBoolean(key(page,name),default)
        return Guide(flag("enabled",false),flag("thirds",true),flag("action",false),flag("title",false),
            flag("cross",false),flag("labels",true),flag("mask",false),
            p.getString(key(page,"ratio"),"Preview").orEmpty(),
            colours[p.getString(key(page,"colour"),"White")] ?: Color.WHITE,
            p.getInt(key(page,"opacity"),75).coerceIn(10,100),
            flag("dot",false),flag("diagonals",false),flag("golden",false),
            p.getInt(key(page,"weight"),1),p.getInt(key(page,"shade"),40))
    }
    fun chooseCamera(a: Activity, changed: () -> Unit) {
        val pages = DevelopUgandaModeProfiles.all()
        DevelopUgandaDialogStyler.PageBuilder(a).setTitle("Framing by camera")
            .setItems(pages.map { it.displayName }.toTypedArray()) { _,i -> settings(a,pages[i].page,changed) }
            .setNegativeButton("Done",null).show()
    }
    fun settings(a: Activity, page: DevelopUgandaCameraPage, changed: () -> Unit) {
        val body = WorkflowSetup.column(a)
        val p = WorkflowSetup.prefs(a)
        val preview = object : android.view.View(a) {
            private val pen = Paint(Paint.ANTI_ALIAS_FLAG)
            init { tag = "framing_sample"; contentDescription = "Preview of selected framing guides" }
            override fun onDraw(canvas: Canvas) {
                super.onDraw(canvas)
                val bounds = RectF(0f,0f,width.toFloat(),height.toFloat())
                canvas.drawColor(Color.rgb(33,49,66))
                CameraFraming.draw(canvas,bounds,read(a,page),resources.displayMetrics.density,pen)
            }
        }
        body.addView(preview,LinearLayout.LayoutParams(-1,(116*a.resources.displayMetrics.density).toInt()))
        fun update() { preview.invalidate(); changed() }
        for ((name,label,default) in listOf(
            Triple("enabled","Show framing guides",false),Triple("thirds","Rule of thirds",true),
            Triple("action","Action safe · 5% inset",false),Triple("title","Title safe · 10% inset",false),
            Triple("dot","Centre dot",false),Triple("diagonals","Diagonal guides",false),
            Triple("golden","Golden ratio grid",false),Triple("cross","Centre cross",false),Triple("labels","Aspect label",true),Triple("mask","Shade outside aspect frame",false))) {
            val k = key(page,name)
            WorkflowSetup.toggle(a,body,label,"framing_$name",{ p.getBoolean(k,default) }) { value ->
                p.edit().putBoolean(k,value).apply(); update()
            }
        }
        fun choice(name: String, label: String, options: List<String>, current: () -> String, set: (String) -> Unit) {
            val button = WorkflowSetup.button(a,"", "framing_$name") {}
            fun sync() { button.text = "$label · ${current()}" }
            button.setOnClickListener {
                DevelopUgandaDialogStyler.PageBuilder(a).setTitle(label)
                    .setSingleChoiceItems(options.toTypedArray(),options.indexOf(current())) { dialog,index ->
                        set(options[index]); dialog.dismiss(); sync(); update()
                    }.setNegativeButton("Cancel",null).show()
            }
            sync(); body.addView(button)
        }
        choice("ratio","Aspect frame",ratios.keys.toList(),{ read(a,page).ratio }) { p.edit().putString(key(page,"ratio"),it).apply() }
        choice("colour","Guide colour",colours.keys.toList(),{ p.getString(key(page,"colour"),"White") ?: "White" }) { p.edit().putString(key(page,"colour"),it).apply() }
        choice("opacity","Line opacity",listOf("25%","50%","75%","100%"),{ "${read(a,page).opacity}%" }) { p.edit().putInt(key(page,"opacity"),it.removeSuffix("%").toInt()).apply() }
        choice("weight","Line thickness",listOf("1 dp","2 dp","3 dp","4 dp"),{ "${read(a,page).weight} dp" }) {
            p.edit().putInt(key(page,"weight"),it.substringBefore(" ").toInt()).apply()
        }
        choice("shade","Outside frame shade",listOf("15%","25%","40%","60%","80%","100%"),{ "${read(a,page).shade}%" }) {
            p.edit().putInt(key(page,"shade"),it.removeSuffix("%").toInt()).apply()
        }
        body.addView(WorkflowSetup.button(a,"Composition guides","framing_composition") { CompositionGuides.camera(a,page) })
        body.addView(WorkflowSetup.button(a,"Copy guides to cameras…","framing_copy") {
            val others = DevelopUgandaModeProfiles.all().filter { it.page != page }
            val selected = BooleanArray(others.size)
            DevelopUgandaDialogStyler.PageBuilder(a).setTitle("Copy these framing settings")
                .setMultiChoiceItems(others.map { it.displayName }.toTypedArray(),selected) { _,i,on -> selected[i] = on }
                .setNegativeButton("Cancel",null).setPositiveButton("Copy") { _,_ ->
                    val targets = others.filterIndexed { index,_ -> selected[index] }.map { it.page }
                    copyTo(a,page,targets)
                    if (targets.isNotEmpty()) changed()
                }.show()
        })
        WorkflowSetup.sheet(a,DevelopUgandaModeProfiles.forPage(page).displayName + " framing",body)
    }

    fun copyTo(a: Context, source: DevelopUgandaCameraPage, targets: List<DevelopUgandaCameraPage>) {
        val p = WorkflowSetup.prefs(a)
        val values = p.all
        val prefix = key(source,"")
        val edit = p.edit()
        for (page in targets.filter { it != source }) {
            val target = key(page,"")
            values.keys.filter { it.startsWith(target) }.forEach { edit.remove(it) }
            for ((k,v) in values) if (k.startsWith(prefix)) {
                val name = target + k.removePrefix(prefix)
                when (v) {
                    is String -> edit.putString(name,v)
                    is Boolean -> edit.putBoolean(name,v)
                    is Int -> edit.putInt(name,v)
                }
            }
        }
        edit.apply()
    }

    fun frame(bounds: RectF, ratio: Float): RectF {
        if (ratio <= 0f || bounds.isEmpty) return RectF(bounds)
        val w = min(bounds.width(),bounds.height()*ratio)
        val h = w/ratio
        return RectF(bounds.centerX()-w/2,bounds.centerY()-h/2,bounds.centerX()+w/2,bounds.centerY()+h/2)
    }
    fun draw(canvas: Canvas, bounds: RectF, g: Guide, d: Float, pen: Paint) {
        if (!g.enabled || bounds.isEmpty) return
        val f = frame(bounds,ratios[g.ratio] ?: 0f)
        val save = canvas.save()
        canvas.clipRect(bounds)
        pen.style = Paint.Style.FILL
        if (g.mask && f != bounds) {
            pen.color = Color.argb(g.shade * 255 / 100,0,0,0)
            canvas.drawRect(bounds.left,bounds.top,bounds.right,f.top,pen)
            canvas.drawRect(bounds.left,f.bottom,bounds.right,bounds.bottom,pen)
            canvas.drawRect(bounds.left,f.top,f.left,f.bottom,pen)
            canvas.drawRect(f.right,f.top,bounds.right,f.bottom,pen)
        }
        pen.style = Paint.Style.STROKE; pen.strokeWidth = d * g.weight; pen.color = g.colour; pen.alpha = g.opacity * 255 / 100
        if (g.ratio != "Preview") canvas.drawRect(f,pen)
        fun inset(amount: Float) { val rect = RectF(f); rect.inset(f.width()*amount,f.height()*amount); canvas.drawRect(rect,pen) }
        if (g.action) inset(.05f)
        if (g.title) inset(.10f)
        if (g.thirds) for (i in 1..2) {
            val x = f.left + f.width()*i/3; val y = f.top + f.height()*i/3
            canvas.drawLine(x,f.top,x,f.bottom,pen); canvas.drawLine(f.left,y,f.right,y,pen)
        }
        if (g.golden) for (fraction in listOf(.382f,.618f)) {
            val x = f.left + f.width()*fraction
            val y = f.top + f.height()*fraction
            canvas.drawLine(x,f.top,x,f.bottom,pen)
            canvas.drawLine(f.left,y,f.right,y,pen)
        }
        if (g.diagonals) {
            canvas.drawLine(f.left,f.top,f.right,f.bottom,pen)
            canvas.drawLine(f.left,f.bottom,f.right,f.top,pen)
        }
        if (g.dot) {
            pen.style = Paint.Style.FILL
            canvas.drawCircle(f.centerX(),f.centerY(),2.5f*d*g.weight,pen)
            pen.style = Paint.Style.STROKE
        }
        if (g.cross) {
            val x = f.centerX(); val y = f.centerY()
            canvas.drawLine(x-8*d,y,x+8*d,y,pen); canvas.drawLine(x,y-8*d,x,y+8*d,pen)
        }
        if (g.labels && g.ratio != "Preview") {
            pen.style = Paint.Style.FILL; pen.textSize = 12*d
            canvas.drawText(g.ratio,f.left+6*d,f.top+16*d,pen)
        }
        canvas.restoreToCount(save)
    }
}
