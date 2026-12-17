package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Intent
import android.graphics.*
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import kotlin.math.roundToInt

/** These checks belong to the operator. Opening a route never claims a shot was recorded or delivered. */
internal class ShotPlan(private val a:Activity,val bank:CameraSwitches) {
    val page=bank.page
    private val prefs=WorkflowSetup.prefs(a)
    private val key="run.$page."
    val titles=WorkflowSetup.stages.take(5)
    val current get()=prefs.getInt(key+"step",0).coerceIn(0,4)
    val number get()=prefs.getInt(key+"number",1).coerceAtLeast(1)
    val name get()=prefs.getString(key+"name",null)?.takeIf{it.isNotBlank()} ?: "Shot "+number.toString().padStart(2,'0')
    fun note(i:Int)=prefs.getString(key+"note.$i","").orEmpty()
    fun annotate(i:Int,name:String,note:String) {
        prefs.edit().putString(key+"name",name.trim().take(48).takeUnless { it==this.name && !prefs.contains(key+"name") })
            .putString(key+"note.$i",note.trim().take(240)).apply()
    }
    fun choose(i:Int) { prefs.edit().putInt(key+"step",i.coerceIn(0,4)).apply() }
    fun done(i:Int)=prefs.getBoolean(key+"done.$i",false)
    fun count()=titles.indices.count { done(it) }
    fun advance()=prefs.getBoolean(key+"auto",true)
    fun setAdvance(on:Boolean)=prefs.edit().putBoolean(key+"auto",on).apply()
    fun mark(i:Int) {
        val state=!done(i)
        val e=prefs.edit().putBoolean(key+"done.$i",state)
        if(state && advance())(1..4).map { (i+it)%5 }.firstOrNull { !done(it) }?.let { e.putInt(key+"step",it) }
        e.apply()
    }
    fun history()=org.json.JSONArray(prefs.getString(key+"history40","[]") ?: "[]")
    fun clearArchive(){prefs.edit().remove(key+"history40").apply()}
    fun newShot() {
        val e=prefs.edit().putInt(key+"number",number+1).putInt(key+"step",0).remove(key+"name")
        if(count()>0 || prefs.contains(key+"name") || titles.indices.any{note(it).isNotBlank()}){
            val saved=history()
            val archive=org.json.JSONArray().put(name+"   ·   "+count()+"/5\n"+
                titles.indices.joinToString("\n"){ (if(done(it))"✓ " else "○ ")+titles[it]+if(note(it).isBlank())"" else "   "+note(it) })
            for(i in 0 until minOf(saved.length(),24))archive.put(saved.getString(i))
            e.putString(key+"history40",archive.toString())
        }
        for(i in titles.indices)e.remove(key+"done.$i").remove(key+"note.$i")
        e.apply()
    }
    private fun defaults():List<String> = when(page) {
        DevelopUgandaCameraPage.MAIN -> listOf("frame_check","resolution","composition","clarity")
        DevelopUgandaCameraPage.LIVE -> listOf("resolution","composition","frame_check","spot")
        DevelopUgandaCameraPage.TIKTOK -> listOf("composition","resolution","spot","frame_check")
        DevelopUgandaCameraPage.STATUS -> listOf("composition","frame_check","clarity","shot_match")
        else -> listOf("frame_check","resolution","shot_match","clarity")
    }
    fun assign(i:Int,tool:String) {
        require(i in 0..3 && bank.groups.any{it.key==tool})
        if(group(i).key!=tool)prefs.edit().putString(key+"tool.$i",tool).putBoolean(key+"done.$i",false).apply()
    }
    fun group(i:Int):CameraSwitches.Group {
        val fallback=defaults()[i.coerceIn(0,3)]
        val saved=prefs.getString(key+"tool.$i",fallback)
        return bank.groups.firstOrNull { it.key==saved } ?: bank.groups.first { it.key==fallback }
    }
    fun option(i:Int):CameraSwitches.Option {
        val g=group(i)
        fun flag(id:String,title:String,initial:Boolean):CameraSwitches.Option {
            val idKey="path.$page."+g.key+"."+id
            return CameraSwitches.Option(id,title,{prefs.getBoolean(idKey,initial)}) { value->
                prefs.edit().putBoolean(idKey,value).apply()
            }
        }
        return when(i) {
            0 -> g.options.first()
            1 -> flag("launch","Open the assigned tool on entry",false)
            2 -> g.options[1]
            3 -> flag("restrict","Only show this camera’s takes",true)
            else -> flag("edit","Open Editor before delivery",false)
        }
    }
    fun summary(i:Int):String=when(i) {
        4 -> if(option(i).read())"Editor" else "Delivery queue"
        1 -> if(option(i).read())group(i).title else studioName(page)+" camera"
        else -> group(i).title
    }
    fun open(i:Int,changed:()->Unit) {
        val g=group(i)
        when(i) {
            0 -> bank.show(a,g.key,changed)
            1 -> {
                DevelopUgandaModeProfiles.rememberSelected(a,page)
                if(option(i).read())bank.openTool(a,g.key)
                else a.startActivity(Intent(a,DevelopUgandaModeProfiles.forPage(page).destination))
            }
            2 -> bank.openTool(a,g.key)
            3 -> bank.review(a,g.key,if(option(i).read())page else null)
            4 -> a.startActivity(Intent(a,if(option(i).read())DevelopUgandaEditorActivity::class.java else DevelopUgandaDeliveryQueueActivity::class.java))
        }
    }
}

/** A connected five-stop instrument. Each stop is a separate keyboard and TalkBack target. */
internal class ShotRail(private val a:Activity,private val prefix:String,private val select:(Int)->Unit):LinearLayout(a) {
    private val skin=InterfaceSkin.active(a)
    private val d=resources.displayMetrics.density
    private val paint=Paint(Paint.ANTI_ALIAS_FLAG)
    private val titles=WorkflowSetup.stages.take(5)
    private var activeStep=0
    private var done=BooleanArray(5)
    private var hints=List(5){""}
    private val fontScale get()=resources.configuration.fontScale.coerceIn(.95f,1.7f)
    private fun px(n:Int)=(d*n).roundToInt()
    init {
        orientation=HORIZONTAL
        tag=prefix+"rail"
        setPadding(px(4),px(1),px(4),px(1))
        background=StudioCardStyle.surface(a,ColorUtils.blendARGB(skin.page,Color.BLACK,.18f))
        for(i in 0..4)addView(Stop(i),LayoutParams(0,-2,1f))
    }
    fun display(plan:ShotPlan) {
        activeStep=plan.current
        done=BooleanArray(5){plan.done(it)}
        hints=titles.indices.map { plan.summary(it) }
        for(i in titles.indices) {
            val stop=getChildAt(i)
            stop.isSelected=activeStep==i
            stop.contentDescription=titles[i]+", "+hints[i]+", "+plan.name
            ViewCompat.setStateDescription(stop,if(done[i])"Checked" else "Pending")
            stop.invalidate()
        }
    }
    private inner class Stop(private val step:Int):View(a) {
        init {
            tag=prefix+step
            isFocusable=true
            isClickable=true
            setOnClickListener { WorkflowTouch.action(it);select(step) }
            WorkflowTouch.bind(this,WorkflowTouch.Group.ACTIONS)
        }
        override fun onMeasure(w:Int,h:Int) {
            val span=MeasureSpec.getSize(w)
            val tool=span/d>108 && skin.flag("stepTool")
            setMeasuredDimension(span,((if(tool) 42+33*fontScale else 38+20*fontScale)*d).roundToInt().coerceAtLeast(px(48)))
        }
        override fun onDraw(canvas:Canvas) {
            val p=paint
            val w=width/d
            val h=height/d
            val x=w*.5f
            val y=18f
            val selected=activeStep==step
            val tint=skin.stage(titles[step])
            val edge=if(done[step] || selected)tint else skin.border
            val mark=if(done[step])"✓" else "0"+(step+1)
            canvas.save()
            canvas.scale(d,d)
            p.style=Paint.Style.FILL
            if(selected || isPressed || isFocused) {
                p.color=ColorUtils.setAlphaComponent(tint,if(isPressed)68 else 30)
                canvas.drawRoundRect(2f,3f,w-2f,h-3f,9f,9f,p)
            }
            p.style=Paint.Style.STROKE;p.strokeWidth=1.4f
            if(isFocused) { p.color=tint;canvas.drawRoundRect(2f,3f,w-2f,h-3f,9f,9f,p) }
            if(skin.flag("stepLines")) {
                val rev=layoutDirection==LAYOUT_DIRECTION_RTL
                if(step>0) { p.color=if(done[step-1])skin.stage(titles[step-1]) else skin.border
                    canvas.drawLine(if(rev)w else 0f,y,x+if(rev)15f else -15f,y,p) }
                if(step<4) { p.color=if(done[step])tint else skin.border
                    canvas.drawLine(x+if(rev)-15f else 15f,y,if(rev)0f else w,y,p) }
            }
            fun node(r:Float) {
                if(skin.string("nodes","Round")=="Keys")canvas.drawRoundRect(x-r,y-r,x+r,y+r,4f,4f,p)
                else canvas.drawCircle(x,y,r,p)
            }
            p.color=edge;p.strokeWidth=if(selected)2f else 1.1f;node(11.6f)
            p.style=Paint.Style.FILL
            if(done[step]) { p.color=tint;node(11.4f) }
            fun text(s:String,cy:Float,size:Float,color:Int,bold:Boolean) {
                p.color=color;p.typeface=skin.font(bold);p.textAlign=Paint.Align.CENTER;p.textSize=size
                val span=p.measureText(s)
                if(span>w-4 && span>0)p.textSize*=((w-4)/span).coerceIn(.45f,1f)
                canvas.drawText(s,x,cy-(p.ascent()+p.descent())*.5f,p)
            }
            text(mark,y,if(done[step])14f else 10f,if(done[step])skin.page else if(selected)tint else skin.ink,true)
            val subtitle=w>108f && skin.flag("stepTool")
            text(titles[step],if(subtitle)36f+7f*fontScale else (31+h)*.5f,12f*fontScale,if(selected)tint else skin.ink,selected)
            if(subtitle)text(hints[step],h-5f-8f*fontScale,11f*fontScale,ColorUtils.blendARGB(skin.ink,skin.panel,.21f),false)
            canvas.restore()
        }
    }
}

internal class ShotDesk(private val a:Activity,private val bank:CameraSwitches,private val changed:()->Unit) {
    private var canOpenPaths=true
    private val plan=ShotPlan(a,bank)
    private val skin=InterfaceSkin.active(a)
    private val body=WorkflowSetup.column(a)
    private val rail=ShotRail(a,"plan_step_") { plan.choose(it);refresh() }
    private val panel=LinearLayout(a).apply {orientation=LinearLayout.VERTICAL}
    private val header=WorkflowSetup.title(a,"").apply {tag="plan_header";setTypeface(typeface,Typeface.BOLD)}
    private val progress=ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal).apply {max=5;tag="plan_progress"}
    private fun px(n:Int)=(a.resources.displayMetrics.density*n).roundToInt()
    private fun add(v:View,space:Int=7)=panel.addView(v,LinearLayout.LayoutParams(-1,-2).apply { topMargin=px(space) })
    private fun button(text:String,id:String,fn:()->Unit)=WorkflowSetup.button(a,text,"plan_"+id,fn).apply {
        minHeight=px(48);setPadding(px(5),px(5),px(5),px(5))
    }
    private fun pair(one:View,two:View)=StudioTileGrid(a,120,2).apply { addView(one);addView(two) }
    private fun note(i:Int) {
        val box=WorkflowSetup.column(a)
        val name=WorkflowSetup.input(a,"Shot name").apply {tag="plan_name";setText(plan.name);selectAll();filters=arrayOf(android.text.InputFilter.LengthFilter(48))}
        val text=WorkflowSetup.input(a,"Note for "+plan.titles[i]).apply {
            tag="plan_memo";isSingleLine=false;minLines=2;maxLines=6;filters=arrayOf(android.text.InputFilter.LengthFilter(240));setText(plan.note(i))
        }
        box.addView(name);box.addView(text,LinearLayout.LayoutParams(-1,-2).apply {topMargin=px(9)})
        DevelopUgandaDialogStyler.PageBuilder(a).setTitle("Shot and step notes").setView(ScrollView(a).apply {addView(box)})
            .setNegativeButton("Cancel",null).setPositiveButton("Save") { _,_ ->
                plan.annotate(i,name.text.toString(),text.text.toString());refresh()
            }.show()
    }
    private fun assign(i:Int) {
        val box=WorkflowSetup.column(a)
        val grid=StudioTileGrid(a,124,2)
        box.addView(grid)
        val dialog=WorkflowSetup.sheet(a,"Assign to "+plan.titles[i],box)
        for(g in bank.groups)grid.addView(button(g.title,"assign_"+g.key) {
            plan.assign(i,g.key);dialog.dismiss();refresh()
        }.apply { isSelected=plan.group(i).key==g.key;studioMark(g.key,g.color,true) })
    }
    private fun refresh() {
        val i=plan.current
        val title=plan.titles[i]
        val accent=skin.stage(title)
        val tool=plan.group(i)
        val option=plan.option(i)
        panel.removeAllViews()
        header.text=plan.name+"    /    "+plan.count()+" of 5 checked"
        header.setTextColor(accent)
        progress.progressTintList=android.content.res.ColorStateList.valueOf(accent)
        progress.progress=plan.count()
        rail.display(plan)
        val action=listOf("Configure ","Open ","Inspect with ","Review with ","Open ")[i]+plan.summary(i)
        val primary=button(action,"open") { plan.open(i){refresh()} }.apply {
            setTextColor(accent)
            StudioCardStyle.bind(this,StudioCardStyle.Role.ROUTE,accent,true)
        }
        add(primary,10)
        val host=LinearLayout(a).apply {orientation=LinearLayout.VERTICAL}
        WorkflowSetup.toggleFor(a,host,option.label,"plan_toggle",title,option.read) {
            option.write(it);refresh()
        }
        add(host)
        if(i<4) add(button("Tool   ·   "+tool.title+"    ▾","pick") { assign(i) }.apply {studioMark(tool.key,tool.color)})
        val tip=listOf("Set up the tool before you start.","Opening the camera leaves recording under your control.",
            "Check the frame using this camera’s live tool.","Select a saved take to inspect it.","Opens the destination. You choose what to send.")[i]
        add(WorkflowSetup.title(a,tip).apply {setTextColor(DevelopUgandaFivemods8Theme.contentDim)})
        if(plan.note(i).isNotBlank())add(WorkflowSetup.title(a,plan.note(i)).apply {tag="plan_note_text"})
        add(pair(button("Shot name & note","note") { note(i) },
            button(if(plan.done(i))"Reopen step" else "Mark checked","done") { plan.mark(i);refresh() }
                .apply {setTextColor(accent)}))
        val opts=LinearLayout(a).apply {orientation=LinearLayout.VERTICAL}
        WorkflowSetup.toggleFor(a,opts,"Advance to next unchecked step","plan_advance",title,plan::advance) {plan.setAdvance(it)}
        add(opts)
        add(pair(if(canOpenPaths)button("All tool paths","paths") { StudioPath.show(a,bank) {refresh()} }
            else button("Camera controls","controls") { bank.show(a,tool.key) {refresh()} },
            button("Next shot","new") {
                DevelopUgandaDialogStyler.PageBuilder(a).setTitle("Start the next shot?")
                    .setMessage("Keep the latest 25 shot notes and checkmarks locally for "+studioName(bank.page)+"? Tool assignments, camera settings and media stay in place.")
                    .setNegativeButton("Cancel",null).setPositiveButton("Next shot"){_,_-> plan.newShot();refresh()}.show()
            }))
        val history=plan.history()
        if(history.length()>0)add(button("Previous shots   /   "+history.length(),"archive40"){
            val body=WorkflowSetup.column(a)
            for(j in 0 until history.length())body.addView(WorkflowSetup.title(a,history.getString(j)+"\n"))
            val sheet=WorkflowSetup.sheet(a,"Recent shots",body)
            body.addView(WorkflowSetup.button(a,"Clear archived notes","plan_clear40"){
                DevelopUgandaDialogStyler.PageBuilder(a).setTitle("Remove archived notes?")
                    .setMessage("The current shot and all recordings stay in place.")
                    .setNegativeButton("Cancel",null).setPositiveButton("Clear"){_,_-> plan.clearArchive();sheet.dismiss();refresh()}.show()
            })
        })
        changed()
    }
    fun show(offerPaths:Boolean=true) {
        canOpenPaths=offerPaths
        body.addView(header)
        body.addView(progress,LinearLayout.LayoutParams(-1,px(12)).apply{topMargin=px(4);bottomMargin=px(7)})
        body.addView(rail)
        body.addView(panel)
        refresh()
        WorkflowSetup.sheet(a,studioName(bank.page)+" shot desk",body)
    }
}
