package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PointF
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

internal data class WorkflowRoute(val stage: String, val title: String, val target: String, val hasReading: Boolean, val linkedDestinations: Set<String> = emptySet(), val open: () -> Unit) {
    val id = "$stage/$target/$title"
}

internal object WorkflowMap {
    fun card(a: Activity, route: WorkflowRoute, changed: () -> Unit) {
        val p = WorkflowSetup.prefs(a)
        val body = WorkflowSetup.column(a)
        fun option(label: String, key: String, default: Boolean) {
            WorkflowSetup.toggleFor(a,body,label,"route_option_$key",route.stage, {
                WorkflowSetup.effective(p,route.stage,route.id,key,default)
            }) { on -> p.edit().putBoolean("card.${route.id}.$key",on).apply(); changed() }
        }
        var menu:androidx.appcompat.app.AlertDialog?=null
        body.addView(WorkflowSetup.button(a,"Colour and border","route_glass17"){
            menu?.dismiss()
            LensGlass16.show(a,Cards17.route(route))
        })
        option("Show this card","visible",true)
        option("Star in workflow map","star",false)
        option("Show description","descriptions",true)
        if (route.hasReading) option("Show live reading","readings",true)
        option("Show navigation arrow","arrow",true)
        option("Expand description","expanded",false)
        option("Show tag labels","tagLabels",true)
        body.addView(WorkflowSetup.button(a,"Edit card tags","route_edit_tags") { WorkflowTags.edit(a,route,changed) })
        body.addView(WorkflowSetup.button(a,"Add to My workflow","route_add_step") {
            OperatorWorkflow.add(a,route.id)
            android.widget.Toast.makeText(a,"Step added to My workflow",android.widget.Toast.LENGTH_SHORT).show()
        })
        val dialog = DevelopUgandaDialogStyler.PageBuilder(a).setTitle(route.title)
            .setView(ScrollView(a).apply { addView(body) }).setNegativeButton("Done",null)
            .setNeutralButton("Use stage defaults") { _,_ ->
                val e = p.edit()
                listOf("visible","star","descriptions","readings","arrow","expanded","tagLabels").forEach { e.remove("card.${route.id}.$it") }
                e.apply()
                Cards17.save(a, Cards17.route(route).id, null)
                changed()
            }.show()
        menu=dialog
        dialog.setOnDismissListener { changed() }
    }

    fun show(a: Activity, routes: List<WorkflowRoute>, changed: () -> Unit, initialStage: String? = null) {
        val p = WorkflowSetup.prefs(a)
        val body = WorkflowSetup.column(a)
        val search = WorkflowSetup.input(a,"Search workflow cards").apply { tag = "map_search" }
        body.addView(search)
        val chart = StageNetwork(a,routes,p).apply { tag="studio_path_network" }
        body.addView(chart,LinearLayout.LayoutParams(-1,(212 * a.resources.displayMetrics.density).toInt()))
        val stages = LinearLayout(a)
        body.addView(HorizontalScrollView(a).apply { addView(stages); isHorizontalScrollBarEnabled = false })
        val filterRow = LinearLayout(a)
        body.addView(HorizontalScrollView(a).apply { addView(filterRow); isHorizontalScrollBarEnabled = false })
        val tagRow = LinearLayout(a)
        body.addView(HorizontalScrollView(a).apply { addView(tagRow); isHorizontalScrollBarEnabled = false })
        val activeTags = mutableSetOf<String>()
        val summary = WorkflowSetup.title(a,"")
        body.addView(summary)
        val list = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
        body.addView(list)
        val dialog = DevelopUgandaDialogStyler.PageBuilder(a).setTitle("Workflow map")
            .setView(ScrollView(a).apply { addView(body) }).setNegativeButton("Done",null)
            .setNeutralButton("Setups",null).create()
        var stage = initialStage
        var filter = "All cards"
        fun flag(r: WorkflowRoute, key: String, default: Boolean) = WorkflowSetup.effective(p,r.stage,r.id,key,default)
        fun render() {
            val query = search.text.toString().trim()
            val tags = routes.associate { it.id to WorkflowTags.assigned(p,it.id) }
            val used = tags.values.flatten().distinct().sortedWith(String.CASE_INSENSITIVE_ORDER)
            activeTags.retainAll(used.toSet())
            tagRow.removeAllViews()
            tagRow.visibility = if (used.isEmpty()) View.GONE else View.VISIBLE
            for (tag in used) {
                val selected = tag in activeTags
                tagRow.addView(WorkflowSetup.button(a,(if (selected) "✓ " else "") + tag,"map_tag_$tag") {
                    if (!activeTags.add(tag)) activeTags.remove(tag)
                    render()
                }.apply { isSelected = selected; contentDescription = "Filter by $tag" })
            }
            val matches = routes.filter { r ->
                (stage == null || stage == r.stage) &&
                    (query.isEmpty() || r.title.contains(query,true) || r.stage.contains(query,true) || tags[r.id].orEmpty().any { it.contains(query,true) }) &&
                    tags[r.id].orEmpty().containsAll(activeTags) &&
                    when (filter) {
                        "Starred" -> flag(r,"star",false)
                        "Hidden" -> !flag(r,"visible",true)
                        else -> true
                    }
            }
            for (i in 0 until stages.childCount) {
                val b = stages.getChildAt(i) as Button
                val label = (listOf("All stages") + WorkflowSetup.stages)[i]
                b.isSelected = (stage ?: "All stages") == label
                b.text = (if (b.isSelected) "✓ " else "") + label
            }
            for (i in 0 until filterRow.childCount) {
                val b = filterRow.getChildAt(i) as Button
                val label = listOf("All cards","Starred","Hidden")[i]
                b.isSelected = filter == label; b.text = (if (b.isSelected) "✓ " else "") + label
            }
            chart.select(stage, matches, tags)
            summary.text = when {
                matches.isEmpty() -> "No matching cards"
                matches.size == 1 -> "1 card"
                else -> "${matches.size} cards"
            }
            list.removeAllViews()
            var last = ""
            for (r in matches) {
                if (last != r.stage) {
                    list.addView(WorkflowSetup.title(a,r.stage)); last = r.stage
                }
                val row = LinearLayout(a).apply { gravity = Gravity.CENTER_VERTICAL }
                val label = (if (flag(r,"star",false)) "★ " else "") + r.title + (if (flag(r,"visible",true)) "" else " · Hidden")
                val tagText = if (flag(r,"tagLabels",true)) tags[r.id].orEmpty().joinToString(" · ") else ""
                val launch = WorkflowSetup.button(a,if (tagText.isEmpty()) label else label + "\n" + tagText,"map_launch_" + r.id) { dialog.dismiss(); r.open() }
                launch.gravity = Gravity.START or Gravity.CENTER_VERTICAL
                row.addView(launch,LinearLayout.LayoutParams(0,-2,1f))
                row.addView(WorkflowSetup.button(a,"Options","map_options_" + r.id) {
                    card(a,r) { changed(); render() }
                }.apply { contentDescription = "Options for " + r.title })
                list.addView(row)
            }
        }
        chart.pick={ picked ->
            stage=if(picked==stage || picked=="All") null else picked
            render()
        }
        for (name in listOf("All stages") + WorkflowSetup.stages) stages.addView(
            WorkflowSetup.button(a,name,"map_stage_$name") { stage = name.takeUnless { it == "All stages" }; render() })
        for (name in listOf("All cards","Starred","Hidden")) filterRow.addView(
            WorkflowSetup.button(a,name,"map_filter_$name") { filter = name; render() })
        search.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) { render() }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
        body.isFocusableInTouchMode = true
        body.requestFocus()
        render()
        DevelopUgandaDialogStyler.show(dialog)
        dialog.window?.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN)
        dialog.getButton(-3).setOnClickListener { WorkflowSetup.setups(a) { changed(); render() } }
    }
}

/** The six inner points are stages. Each outer point is a real card in that stage.
 * Branches connect stages with shared destinations or direct navigation between their cards. */
private class StageNetwork(c: Context, routes: List<WorkflowRoute>, private val prefs: SharedPreferences) : View(c) {
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stages = WorkflowSetup.stages
    private val byStage = routes.groupBy { it.stage }
    private val shared = stages.flatMapIndexed { i, stage ->
        val own = byStage[stage].orEmpty().map { it.target }.toSet()
        val reachable = own + byStage[stage].orEmpty().flatMap { it.linkedDestinations }
        stages.drop(i + 1).filter { other ->
            byStage[other].orEmpty().any { route -> route.target in reachable || route.linkedDestinations.any { it in own } }
        }.map { stage to it }
    }
    var pick:(String?)->Unit = {}
    private val buttons=mutableMapOf<String,android.graphics.RectF>()
    private var pressedStage:String?=null
    override fun onTouchEvent(e:android.view.MotionEvent):Boolean {
        val hit=buttons.entries.firstOrNull { it.value.contains(e.x,e.y) }?.key
        when(e.actionMasked) {
            android.view.MotionEvent.ACTION_DOWN -> { pressedStage=hit;return hit!=null }
            android.view.MotionEvent.ACTION_UP -> {
                if(hit!=null && hit==pressedStage) performClick()
                pressedStage=null
            }
            android.view.MotionEvent.ACTION_CANCEL -> pressedStage=null
        }
        return true
    }
    override fun performClick():Boolean {
        super.performClick()
        pick(pressedStage)
        return true
    }
    private var active: String? = null
    private var matched = emptySet<String>()
    private var tagLinks = emptyMap<String,List<String>>()
    fun select(stage: String?, matches: List<WorkflowRoute>, tags: Map<String,List<String>>) {
        tagLinks = tags
        active = stage; matched = matches.map { it.id }.toSet()
        contentDescription = "Workflow connections. " + (stage ?: "All stages") + ". " + matches.size + " matching cards."
        invalidate()
    }
    override fun onDraw(canvas: Canvas) {
        val r = min(width / 2f,height / 2f) * .66f
        buttons.clear()
        ink.style=Paint.Style.FILL
        fun point(angle: Double, length: Float) = PointF(width / 2f + cos(angle).toFloat()*length,height / 2f + sin(angle).toFloat()*length)
        fun angle(i: Int) = -Math.PI/2 + i * Math.PI / 3
        fun hub(i: Int) = point(angle(i),r*.54f)
        val density = resources.displayMetrics.density
        ink.strokeWidth = density
        val theme = DevelopUgandaFivemods8Theme
        ink.color = theme.outline
        for ((left,right) in shared) {
            val a = hub(stages.indexOf(left)); val b = hub(stages.indexOf(right))
            canvas.drawLine(a.x,a.y,b.x,b.y,ink)
        }
        val linkedPoints = mutableMapOf<String,MutableList<PointF>>()
        for ((i,stage) in stages.withIndex()) {
            val parent = hub(i)
            ink.color = if (stage == active) theme.accent else theme.outline
            canvas.drawLine(width / 2f,height / 2f,parent.x,parent.y,ink)
            val cards = byStage[stage].orEmpty()
            for ((n,card) in cards.withIndex()) {
                val fraction = (n + .5) / cards.size
                val tip = point(angle(i)+(fraction-.5)*Math.PI*.30,r)
                if (card.id in matched) for (tag in tagLinks[card.id].orEmpty()) {
                    linkedPoints.getOrPut(tag) { mutableListOf() }.add(tip)
                }
                ink.color = if (card.id in matched) theme.accent else theme.outline
                ink.alpha = if (card.id in matched) 190 else 65
                canvas.drawLine(parent.x,parent.y,tip.x,tip.y,ink)
                val starred = WorkflowSetup.effective(prefs,stage,card.id,"star",false)
                canvas.drawCircle(tip.x,tip.y,if (starred) 3.4f*density else 1.8f*density,ink)
            }
            ink.color = if (stage == active) theme.accent else theme.content
            canvas.drawCircle(parent.x,parent.y,3.5f*density,ink)
        }
        for ((tag, points) in linkedPoints) {
            ink.color = android.graphics.Color.HSVToColor(150,floatArrayOf(Math.floorMod(tag.hashCode(),360).toFloat(), .56f, .96f))
            for (i in 1 until points.size) canvas.drawLine(points[i-1].x,points[i-1].y,points[i].x,points[i].y,ink)
            if (points.size > 2) canvas.drawLine(points.last().x,points.last().y,points.first().x,points.first().y,ink)
        }
        ink.color = theme.accent
        canvas.drawCircle(width/2f,height/2f,4.5f*density,ink)
        ink.textAlign=Paint.Align.CENTER
        ink.typeface=android.graphics.Typeface.create("sans-serif-medium",0)
        val names=stages+listOf("All")
        for ((i,title) in names.withIndex()) {
            val node=if(i==6) PointF(width*.5f,height*.5f) else PointF(
                width*.5f+cos(angle(i)).toFloat()*width*.39f,
                height*.5f+sin(angle(i)).toFloat()*height*.39f)
            val w=if(i==6) min(26*density,width*.09f) else min(46*density,width*.158f)
            val h=19*density
            val rect=android.graphics.RectF(node.x-w,node.y-h,node.x+w,node.y+h)
            val selected=if(i==6) active==null else active==title
            val hue=if(i==6) theme.content else studioTint(DevelopUgandaCameraPage.values()[i%5])
            if(i<6) {
                val from=hub(i)
                ink.color=hue
                ink.strokeWidth=1.15f*density
                canvas.drawLine(from.x,from.y,node.x,node.y,ink)
            }
            ink.style=Paint.Style.FILL
            ink.color=if(selected) androidx.core.graphics.ColorUtils.blendARGB(theme.surface,hue,.22f) else theme.surface
            canvas.drawRoundRect(rect,h*.60f,h*.60f,ink)
            ink.style=Paint.Style.STROKE
            ink.strokeWidth=if(selected) 2*density else density
            ink.color=if(selected) hue else theme.outline
            canvas.drawRoundRect(rect,h*.60f,h*.60f,ink)
            ink.style=Paint.Style.FILL
            ink.color=hue
            ink.textSize=12*density
            if(ink.measureText(title)>w*1.78f) ink.textSize*=w*1.78f/ink.measureText(title)
            canvas.drawText(title,node.x,node.y-1.5f*density,ink)
            ink.textSize=10*density
            ink.color=theme.contentDim
            val count=if(i==6) matched.size else byStage[title].orEmpty().count { it.id in matched }
            canvas.drawText(count.toString(),node.x,node.y+11*density,ink)
            rect.inset(0f,-5*density)
            buttons[title]=rect
        }
    }
}
