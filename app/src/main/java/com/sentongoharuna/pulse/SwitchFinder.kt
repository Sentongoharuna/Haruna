package com.sentongoharuna.pulse

import android.app.Activity
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.core.widget.doAfterTextChanged
import kotlin.math.roundToInt

/** Search the live option objects. A pin only selects which flag gets a Home switch. */
internal class SwitchFinder(private val a:Activity,private val bank:CameraSwitches,private val changed:()->Unit) {
    private val d=a.resources.displayMetrics.density
    private fun px(v:Int)=(v*d).roundToInt()
    private val root=WorkflowSetup.column(a)
    private val search=WorkflowSetup.input(a,"Search all switches").apply { tag="finder_query" }
    private val filters=StudioTileGrid(a,64,4)
    private val list=LinearLayout(a).apply {orientation=LinearLayout.VERTICAL}
    private val pages=LinearLayout(a).apply {gravity=Gravity.CENTER_VERTICAL}
    private val count=WorkflowSetup.title(a,"").apply {gravity=Gravity.CENTER;tag="finder_total"}
    private val entries=bank.groups.flatMap { g -> g.options.map { o -> g to o } }
    private val labels=listOf("All","On","Off","Home")
    private val size=6
    private var filter=0
    private var page=0
    private fun action(title:String,id:String,run:()->Unit)=WorkflowSetup.button(a,title,"finder_"+id,run).apply {
        minHeight=px(48);minWidth=0;minimumWidth=0;setPadding(px(3),0,px(3),0)
    }
    private fun display(reset:Boolean=false) {
        if(reset)page=0
        val query=search.text.toString().trim().split(Regex("\\s+"))
        val hits=entries.filter { (group,option) ->
            val name=group.title+" "+option.label
            query.all { name.contains(it,true) } && when(filter) {
                1 -> option.read()
                2 -> !option.read()
                3 -> option.id==bank.homeFlag(group).id
                else -> true
            }
        }
        val end=((hits.size-1)/size).coerceAtLeast(0)
        page=page.coerceIn(0,end)
        count.text=if(hits.isEmpty())"No matches" else "${page*size+1}–${minOf(hits.size,(page+1)*size)} of ${hits.size}"
        pages.getChildAt(0).requires953("This is the first page. Move forward to enable Back.").isEnabled=page>0
        pages.getChildAt(2).requires953("This is the last page. Go back to review earlier pages.").isEnabled=page<end
        for(i in labels.indices)filters.getChildAt(i).isSelected=filter==i
        list.removeAllViews()
        for((g,o) in hits.drop(page*size).take(size)) {
            val id=g.key+"_"+o.id
            val pinned=bank.homeFlag(g).id==o.id
            val row=LinearLayout(a).apply {gravity=Gravity.CENTER_VERTICAL}
            val picker=action(if(pinned)"★" else "☆","pin_"+id) {
                bank.setHomeFlag(g,if(pinned)g.options.first() else o)
                changed();display()
            }.apply {
                textSize=21f
                contentDescription=if(pinned)"Use the default Home switch for "+g.title else "Put "+o.label+" on Home"
                isSelected=pinned
                setTextColor(if(pinned)g.color else DevelopUgandaFivemods8Theme.contentDim)
            }
            row.addView(picker,LinearLayout.LayoutParams(px(48),px(48)))
            val host=LinearLayout(a).apply {orientation=LinearLayout.VERTICAL}
            WorkflowSetup.toggle(a,host,o.label,"desk_"+g.key+"_"+o.id,{o.read()}) { on ->
                o.write(on);changed()
                if(filter==1 || filter==2)display()
            }
            val switch=host.getChildAt(0) as LinearLayout
            WorkflowMenuStyle.label(switch.getChildAt(0) as TextView,o.label,g.title)
            switch.contentDescription=g.title+" · "+o.label
            switch.tag="finder_option_"+id
            row.addView(host,LinearLayout.LayoutParams(0,-2,1f).apply {marginStart=px(4)})
            list.addView(row,LinearLayout.LayoutParams(-1,-2).apply {topMargin=px(5)})
        }
        if(hits.isEmpty())list.addView(action("Clear search and filters","clear"){ filter=0;search.setText("");display(true) })
    }
    fun show() {
        root.addView(search)
        labels.forEachIndexed { i,label -> filters.addView(action(label,"filter_"+i){filter=i;display(true)}) }
        root.addView(filters,LinearLayout.LayoutParams(-1,-2).apply {topMargin=px(7)})
        root.addView(WorkflowSetup.title(a,"Star one switch per tool for Home. Tap the filled star to restore its default.").apply {
            setTextColor(DevelopUgandaFivemods8Theme.contentDim);setPadding(0,px(6),0,px(6))
        })
        pages.addView(action("Previous","back"){page--;display()},LinearLayout.LayoutParams(px(82),-2))
        pages.addView(count,LinearLayout.LayoutParams(0,-2,1f))
        pages.addView(action("Next","next"){page++;display()},LinearLayout.LayoutParams(px(82),-2))
        root.addView(pages)
        root.addView(list)
        search.doAfterTextChanged { display(true) }
        display()
        WorkflowSetup.sheet(a,studioName(bank.page)+" · Find switch",root).window?.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN)
    }
}
