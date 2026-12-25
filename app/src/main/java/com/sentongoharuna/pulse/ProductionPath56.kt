package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.view.View
import android.view.Gravity
import android.widget.*
import androidx.core.widget.doAfterTextChanged
import java.util.Locale
import org.json.JSONArray

/** A project checklist over actual actions. Marking a step never changes a camera setting. */
internal class ProductionPath56(
    private val a:DevelopUgandaGeneralHubActivity,
    private val routes:List<WorkflowRoute>,
    private val home:List<OperatorAction>,
    private val changed:()->Unit
){
    companion object{
        val stages=listOf("Home","Prepare","Shoot","Direct","Review","Deliver")
        const val extra="du_stage56"
        private fun group(n:Int)=when(n){
            in 1..20->"Prepare"
            in 21..40->"Review"
            in 41..60->"Shoot"
            in 61..80->"Prepare"
            in 81..100->"Direct"
            in 107..110->"Review"
            else->"Shoot"
        }
        fun picture(a:Activity):List<OperatorAction> = Studio41.labels.flatten().mapIndexed{i,name->
            OperatorAction("picture56."+(i+1),group(i+1),name){
                val profile=DevelopUgandaModeProfiles.selected(a)
                a.startActivity(Intent(a,profile.destination).putExtra(ModeManager.PAGE,profile.page.name)
                    .putExtra("picture31",true).putExtra("focus56",i+1))
            }
        }
        fun catalog(a:Activity,routes:List<WorkflowRoute>,home:List<OperatorAction>,changed:()->Unit):List<OperatorAction>{
            val extras=picture(a)+stages.mapIndexed{i,stage->
                OperatorAction("monitor58."+stage,stage,"Field Monitor · "+stage){
                    Field58.show(a,DevelopUgandaModeProfiles.selected(a).page,i)
                }
            }+stages.map{stage->
                OperatorAction("island57."+stage,stage,"Dynamic Islands · "+stage){
                    settings57(a,DevelopUgandaModeProfiles.selected(a).page,stage)
                }
            }+listOf(
                OperatorAction("check56","Deliver","Verify interview videos"){TakeFiles56.show(a)},
                OperatorAction("inspect56","Review","Review interview files"){TakeFiles56.show(a)},
                OperatorAction("card56","Home","Save or recall operator setup"){WorkflowSetup.setups(a,changed)}
            )
            return OperatorWorkflow.actions(a,routes+Studio19.routes(a)+EngineIndex.routes(a),home+extras,changed)
        }
    }
    private val setup=WorkflowSetup.prefs(a)
    // Keep completion and notes out of portable camera profiles.
    private val work=a.duSharedPreferences("production.checks56",Context.MODE_PRIVATE)
    private val snap get()=runCatching{DevelopUgandaV28012ProWorkflowConsole.snapshot(a)}.getOrNull()
    private val project=snap?.project?:"General"
    private val projectKey="${project.length}.$project."
    private val camera get()=DevelopUgandaModeProfiles.selected(a).page
    private val all=catalog(a,routes,home,changed)
    private val tools=(Studio19.routes(a)+EngineIndex.routes(a)).mapIndexed{i,r->r.id to i+1}.toMap()
    private val links=(routes+Studio19.routes(a)+EngineIndex.routes(a)).associateBy{it.id}
    private var stage="Home"
    private var filter="All"
    private var searchAll=false
    private var offset=0
    private val body=WorkflowSetup.column(a)
    private val guidance88=FrameLayout(a)
    private val status=WorkflowSetup.title(a,"")
    private fun entry(label:String,id:String)=WorkflowSetup.input(a,label).apply{
        tag="path56_"+id
        val backgroundInk=DevelopUgandaFivemods8Theme.surface
        val dark=androidx.core.graphics.ColorUtils.calculateLuminance(backgroundInk)<0.35
        setHintTextColor(if(dark)0xffe0eaf4.toInt()else 0xff17212b.toInt())
        setTextColor(if(dark)android.graphics.Color.WHITE else android.graphics.Color.BLACK)
    }
    private val search=entry("Find a feature, number, tag or note","search")
    private val list=LinearLayout(a).apply{orientation=LinearLayout.VERTICAL}
    private val stagesBar=StudioTileGrid(a,92,3)
    private val toolbar=StudioTileGrid(a,102,3)
    private lateinit var close:()->Unit
    private fun key(label:String,id:String,run:()->Unit)=WorkflowSetup.button(a,label,"path56_"+id,run).apply{
        minHeight=a.px15(48);gravity=Gravity.CENTER;includeFontPadding=false
    }
    private fun toast(s:String)=Toast.makeText(a,s,Toast.LENGTH_SHORT).show()
    private fun target(v:OperatorAction):String=when{
        v.id.startsWith("section.") -> "Home"
        v.id.startsWith("tool.options.") -> "Prepare"
        v.id.startsWith("tool.") || v.id.startsWith("cam.") || v.group.endsWith(" controls")->"Shoot"
        v.id.startsWith("budget.") || v.id.startsWith("desk.") || v.id.startsWith("resolution.") ->"Prepare"
        v.group in stages->v.group
        v.group=="Cameras"->"Shoot"
        v.group.contains("console",true)->"Direct"
        else->"Home"
    }
    private fun feature(v:OperatorAction)=v.id.substringAfter("picture56.","").toIntOrNull()
    private fun number(v:OperatorAction)=if(v.id.startsWith("tool."))v.id.substringAfterLast('.').toIntOrNull() else null
    private fun name(v:OperatorAction):String{
        val pic=feature(v)
        val n=tools[v.id]
        val t=number(v)
        return when{
            pic!=null->"Picture $pic  ·  "+v.title
            n!=null && n<=40->"Studio $n  ·  "+v.title
            n!=null->"Engine  "+v.title
            t!=null->"Tool $t  ·  "+v.title+(if(v.id.contains("options"))" settings" else "")
            v.group.endsWith(" controls")->v.group.substringBefore(" controls")+"  ·  "+v.title
            else->v.title
        }
    }
    private fun help(v:OperatorAction):String{
        val n=tools[v.id];val pic=feature(v);val t=number(v)
        return when{
            n!=null && n<=40->Studio19.hint(n)
            n!=null->EngineIndex.hint(n)
            pic!=null->"Picture Studio  ·  "+Studio41.titles[(pic-1)/20]+"  ·  "+DevelopUgandaModeProfiles.selected(a).shortName
            t!=null -> StudioToolActions.captions[t-1]
            else -> if(v.group==target(v))"" else v.group+"  ·  "+target(v)
        }
    }
    private fun state(v:OperatorAction):Boolean?{
        val n=tools[v.id];val pic=feature(v);val t=number(v)
        return when{
            n!=null && n<=40->Studio19.on(a,camera,n)
            n!=null->EngineIndex.on(a,camera,n)
            pic!=null->Studio41.on(a,camera,pic)
            t!=null->setup.getBoolean("tools.show.$t",true)
            else->null
        }
    }
    private fun origin(v:OperatorAction):String{
        val n=tools[v.id];val pic=feature(v);val t=number(v)
        val local=when{
            n!=null->setup.contains(Studio19.key(a,camera,"on$n"))
            pic!=null->Studio41.prefs(a,camera).contains("switch$pic")
            t!=null->setup.contains("tools.show.$t")
            else ->return ""
        }
        return if(local)"Local" else "Inherited"
    }
    private fun star(v:OperatorAction)=number(v)?.let{"tools.star.$it"}?:"card.${v.id}.star"
    private fun pin(v:OperatorAction)=setup.getBoolean(star(v),false)
    private fun step(v:OperatorAction)="${projectKey}step.${v.id}"
    private fun done(v:OperatorAction)=work.getBoolean(step(v),false)
    private fun note(v:OperatorAction)=work.getString("note."+step(v),"").orEmpty()
    private fun names(v:OperatorAction)=WorkflowTags.assigned(setup,v.id)
    private fun recent()=WorkflowTags.decode(work.getString("${projectKey}recent",null))
    private fun flag(option:String)=setup.getBoolean("path56.$stage.$option",setup.getBoolean("path56.all.$option",true))
    private fun open(v:OperatorAction){
        runCatching{v.run()}.onSuccess{
            work.edit().putString("${projectKey}recent",JSONArray((listOf(v.id)+recent()).distinct().take(16)).toString()).apply()
            close()
        }.onFailure{toast("This feature could not open. Check the selected camera.")}
    }
    private fun reading():String{
        val s=snap?:return "Live readings unavailable"
        return when(stage){
            "Prepare"->"${s.readiness}% ready  ·  ${s.audio}  ·  ${s.light}  ·  ${s.safety}"
            "Shoot"->"Scene ${s.scene}  ·  Take ${s.take}  ·  ${s.outputMode}  ·  ${s.timecode}"
            "Direct"->"${s.coverage}% coverage  ·  ${s.audioLock}  ·  ${s.directorShot}"
            "Review"->"${s.clipCount} clips  ·  ${s.bestCount} best takes  ·  ${s.lastRating}"
            "Deliver"->"${s.deliveryPreset}  ·  ${s.deliveryQueue} queued  ·  ${s.outputMode}"
            else->"$project  ·  ${s.battery}% battery  ·  ${s.freeGb} GB free  ·  ${s.thermal}"
        }
    }
    private fun options(){
        val b=WorkflowSetup.column(a)
        val readingLabel=when(stage){
            "Prepare"->"Readiness, audio and lighting"
            "Shoot"->"Scene, take and timecode"
            "Direct"->"Coverage and director cue"
            "Review"->"Clips and best takes"
            "Deliver"->"Preset and delivery queue"
            else->"Project, battery and storage"
        }
        val labels=listOf("read" to readingLabel,"info" to "Feature descriptions","progress" to "Checklist progress","note" to "Show saved notes","state" to "Settings status","coach88" to "Illustrated stage help")
        for((k,t)in labels)WorkflowSetup.toggleFor(a,b,t,"path56_opt_$k",stage,{flag(k)}){on->
            setup.edit().putBoolean("path56.$stage.$k",on).apply();draw()
        }
        val dialog=WorkflowSetup.sheet(a,"$stage options",b)
        b.addView(key("Use inherited settings","inherit"){
            val e=setup.edit();labels.forEach{e.remove("path56.$stage.${it.first}")};e.apply()
            dialog.dismiss();draw()
        })
        b.addView(key("Defaults for all stages","default"){
            val base=WorkflowSetup.column(a)
            for((k,t)in labels)WorkflowSetup.toggle(a,base,if(k=="read")"Stage readings" else t,"path56_def_$k",{setup.getBoolean("path56.all.$k",true)}){
                setup.edit().putBoolean("path56.all.$k",it).apply();draw()
            }
            dialog.dismiss();WorkflowSetup.sheet(a,"Inherited options",base)
        })
        b.addView(key("Clear completed checks for $stage","reset"){
            android.app.AlertDialog.Builder(a).setTitle("Clear $stage check marks?")
                .setMessage("Keep notes, favourites, recordings and camera settings.")
                .setPositiveButton("Clear"){_,_->
                    val e=work.edit()
                    all.filter{target(it)==stage}.forEach{e.remove(step(it))}
                    e.apply();dialog.dismiss();draw()
                }.setNegativeButton("Cancel",null).show()
        })
    }
    private fun details(v:OperatorAction){
        val block=WorkflowSetup.column(a)
        val stateText=state(v)?.let{ (if(number(v)!=null)"Tool menu visibility" else "Saved setting")+"  ·  "+(if(it)"ON" else "OFF")+"  ·  "+origin(v) }
        block.addView(WorkflowSetup.title(a,listOfNotNull(help(v).ifBlank{target(v)},stateText).joinToString("\n")))
        val dialog=WorkflowSetup.sheet(a,name(v),block)
        block.addView(key("Open "+v.title,"open"){dialog.dismiss();open(v)})
        WorkflowSetup.toggleFor(a,block,"Favourite","path56_pin",target(v),{pin(v)}){on->
            setup.edit().putBoolean(star(v),on).apply();changed();draw()
        }
        WorkflowSetup.toggleFor(a,block,"Checked for $project","path56_done",target(v),{done(v)}){on->
            work.edit().putBoolean(step(v),on).apply();draw()
        }
        val text=entry("Note for this project","note").apply{setSingleLine(false);maxLines=4;setText(note(v))}
        block.addView(text)
        block.addView(key("Save note","save"){
            val input=text.text.toString().trim()
            val e=work.edit()
            if(input.isEmpty())e.remove("note."+step(v))else e.putString("note."+step(v),input)
            e.apply();draw();toast(if(input.isEmpty())"Note cleared" else "Note saved")
        })
        number(v)?.let{n->block.addView(key("Tool $n controls","tool"){dialog.dismiss();NumberedToolSetup.detail(a,n){draw()}})}
        links[v.id]?.let{route->
            block.addView(key("Card options and tags","options"){dialog.dismiss();WorkflowMap.card(a,route){changed();draw()}})
        }
        block.addView(key("Add to My workflow","add"){
            OperatorWorkflow.add(a,v.id);dialog.dismiss();toast("Added to My workflow")
        })
    }
    private fun filters(){
        val titles=listOf("All","Favourites","Recent","Unchecked","Checked","Has notes","ON","OFF","Local","Inherited","Tools 1–12","Picture","Studio and Engine")
        android.app.AlertDialog.Builder(a).setTitle("Filter features").setSingleChoiceItems(titles.toTypedArray(),titles.indexOf(filter)){d,i->
            filter=titles[i];offset=0;d.dismiss();draw()
        }.setNegativeButton("Cancel",null).show()
    }
    private fun draw(){
        val q=search.text.toString().trim().lowercase(Locale.ROOT).split(Regex("\\s+")).filter{it.isNotBlank()}
        if(guidance88.tag!=stage){
            guidance88.removeAllViews()
            guidance88.addView(Stage88(a,stage),FrameLayout.LayoutParams(-1,-1))
            guidance88.tag=stage
        }
        guidance88.visibility=if(flag("coach88"))View.VISIBLE else View.GONE
        val history=recent()
        val scoped=all.filter{target(it)==stage}
        val doneTotal=scoped.count(::done)
        val groups=all.groupBy(::target)
        var completed=0
        for((i,phase) in listOf("Prepare","Shoot","Review","Deliver").withIndex()){
            val steps=groups[phase].orEmpty()
            if(steps.isNotEmpty() && steps.all(::done))completed=completed or (1 shl i)
        }
        IconDock973.prefs(a).edit().putInt("checks.${project.length}.$project",completed).apply()
        (guidance88.getChildAt(0) as? Stage88)?.checked89=if(flag("progress"))"$doneTotal / ${scoped.size}" else ""
        status.text=buildString{
            append(stage+"   /   "+DevelopUgandaModeProfiles.selected(a).shortName)
            if(flag("progress"))append("    ·    $doneTotal of ${scoped.size} checked")
            if(flag("read"))append("\n"+reading())
        }
        for(i in stages.indices)stagesBar.getChildAt(i).isSelected=stage==stages[i]
        val found=(if(searchAll)all else scoped).filter{v->
            val matches=when(filter){
                "Favourites"->pin(v)
                "Recent"->v.id in history
                "Unchecked"->!done(v)
                "Checked"->done(v)
                "Has notes"->note(v).isNotEmpty()
                "ON"->state(v)==true
                "OFF"->state(v)==false
                "Local","Inherited"->origin(v)==filter
                "Tools 1–12"->number(v)!=null
                "Picture"->feature(v)!=null
                "Studio and Engine"->tools.containsKey(v.id)
                else->true
            }
            matches && (q.isEmpty() || run{
                val str=listOf(name(v),target(v),v.group,help(v),note(v),names(v).joinToString(" ")).joinToString(" ").lowercase(Locale.ROOT)
                q.all{it in str}
            })
        }.sortedBy{if(filter=="Recent")history.indexOf(it.id)else if(pin(it))0 else 1}
        list.removeAllViews()
        if(offset>=found.size)offset=0
        val nav=StudioTileGrid(a,110,2)
        list.addView(WorkflowSetup.title(a,if(found.isEmpty())"No matches. Try All stages or clear filters." else "${offset+1}–${minOf(offset+10,found.size)} of ${found.size}   ·   $filter"))
        if(found.size>10){
            nav.addView(key("Previous results","prev"){offset-=10;draw()}.apply{isEnabled=offset>0})
            nav.addView(key("Next results","next"){offset+=10;draw()}.apply{isEnabled=offset+10<found.size})
            list.addView(nav)
        }
        for((i,v)in found.drop(offset).take(10).withIndex()){
            val line=LinearLayout(a).apply{gravity=Gravity.CENTER_VERTICAL;isBaselineAligned=false}
            val cap=buildString{
                if(pin(v))append("★  ")
                if(flag("progress") && done(v))append("✓  ")
                append(name(v))
                if(searchAll)append("  /  "+target(v))
                if(flag("state"))state(v)?.let{append("\n"+(if(number(v)!=null)"Menu " else "")+(if(it)"ON" else "OFF")+"  ·  "+origin(v))}
                if(flag("info"))help(v).takeIf{it.isNotBlank()}?.let{append("\n"+it)}
                if(flag("note") && note(v).isNotEmpty())append("\n"+note(v))
            }
            val launch=key(cap,"item_$i"){open(v)}
            launch.gravity=Gravity.START or Gravity.CENTER_VERTICAL
            line.addView(launch,LinearLayout.LayoutParams(0,-2,1f))
            line.addView(key("Edit","edit_$i"){details(v)}.apply{contentDescription="Checklist options for "+name(v)},LinearLayout.LayoutParams(a.px15(74),-2))
            list.addView(line)
        }
        (toolbar.getChildAt(0) as Button).text=if(searchAll)"All stages" else "This stage"
        (toolbar.getChildAt(1) as Button).text="Filter · $filter"
    }
    fun show(initial:String){
        stage=initial.takeIf{it in stages}?:"Home"
        for(n in stages)stagesBar.addView(key(n,"go_$n"){stage=n;offset=0;searchAll=false;draw()})
        body.addView(stagesBar)
        body.addView(guidance88,LinearLayout.LayoutParams(-1,a.dp76(74)))
        body.addView(status)
        body.addView(search)
        toolbar.addView(key("This stage","scope"){searchAll=!searchAll;offset=0;draw()})
        toolbar.addView(key("Filter","filter"){filters()})
        toolbar.addView(key("Clear filters","clear"){filter="All";offset=0;search.setText("");draw()})
        toolbar.addView(key("Options","settings"){options()})
        toolbar.addView(key("Readings","readings"){WorkflowStageInspector.show(a,stage)})
        toolbar.addView(key("Take files","files"){TakeFiles56.show(a)})
        toolbar.addView(key("Choose camera","camera"){home.firstOrNull{it.id=="home.camera"}?.run?.invoke()})
        toolbar.addView(key("Next unchecked","todo"){
            val next=all.firstOrNull{target(it)==stage && !done(it)}
            if(next!=null)details(next)else toast("All features checked for this stage")
        })
        toolbar.addView(key("Open stage","stage"){
            val step=home.firstOrNull{it.id=="section."+stage}
            if(step==null)toast("Stage is unavailable")else{close();step.run()}
        })
        body.addView(toolbar)
        body.addView(list)
        search.doAfterTextChanged{offset=0;draw()}
        draw()
        val dialog=WorkflowSetup.sheet(a,"Production checklist",body)
        close={dialog.dismiss()}

        dialog.window?.decorView?.viewTreeObserver?.addOnWindowFocusChangeListener{has->if(has && dialog.isShowing)draw()}
    }
}
