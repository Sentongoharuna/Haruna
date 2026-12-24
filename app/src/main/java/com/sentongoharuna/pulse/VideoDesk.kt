package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.PowerManager
import android.view.Gravity
import android.view.View
import android.widget.*
import java.util.Locale
import java.util.concurrent.Executors

internal object VideoDesk {
    fun show(a:Activity,p:DevelopUgandaCameraPage,changed:()->Unit={}) {
        val skin=InterfaceSkin.active(a)
        val panel=WorkflowSetup.column(a)
        val options=WorkflowSetup.column(a)
        val initial=MoviePlan.read(a,p)
        var selected=initial
        var inventory=CameraDeviceProbe.latest
        val hero=WorkflowSetup.title(a,"").apply {tag="v3_summary";setTextColor(skin.accent);gravity=Gravity.CENTER}
        panel.addView(hero)
        panel.addView(options)
        val last=WorkflowSetup.prefs(a).getString("master3.signal."+p.name,null)
        val inputs=runCatching {a.getSystemService(AudioManager::class.java).getDevices(AudioManager.GET_DEVICES_INPUTS)
            .filter {it.isSource && it.type!=AudioDeviceInfo.TYPE_TELEPHONY && it.type!=AudioDeviceInfo.TYPE_REMOTE_SUBMIX}}.getOrDefault(emptyList())
        val prompt=WorkflowSetup.title(a,"")
        fun render(){
            options.removeAllViews()
            fun save(m:MoviePlan){selected=m;m.save(a,p);render()}
            fun flag(t:String,k:String,stage:String,value:Boolean,edit:(Boolean)->MoviePlan) {
                WorkflowSetup.toggleFor(a,options,t,"v3_"+k,stage,{value}){save(edit(it))}
            }
            val m=selected
            val lenses=inventory?.lenses.orEmpty().filter {it.publicId}
            val allowHdr=lenses.any{VideoEngine.canHdr(it)} && m.codec==0
            val allowedHertz=lenses.flatMap {it.regularFps.orEmpty()}.map{it.upper}.toSet()
            val rates=MoviePlan.speeds.indices.filter {it==0 || MoviePlan.speeds[it].toInt() in allowedHertz}
            val stabs=MoviePlan.stabs.indices.filter {it<2 || lenses.any {l->VideoEngine.supports(l,it)}}
            hero.text=if(m.on)"CLEAN   /   "+MoviePlan.codecs[m.codec]+"   /   "+MoviePlan.rates[m.rate] else "Camera profile   /   Standard recording"
            flag("Video master","on","Prepare",m.on){m.copy(on=it)}
            val labels=listOf("Bitrate","Frame rate","Range")
            val lists=listOf(MoviePlan.rates,rates.map {MoviePlan.speeds[it]},if(allowHdr)MoviePlan.ranges else MoviePlan.ranges.take(2))
            val current=listOf(m.rate,rates.indexOf(m.fps).coerceAtLeast(0),m.range.coerceAtMost(lists[2].lastIndex))
            fun change(i:Int,j:Int) {
                save(when(i){
                    0->m.copy(on=true,rate=j)
                    1->m.copy(on=true,fps=rates[j])
                    else->m.copy(on=true,range=j)
                })
            }
            if(m.dials && a.resources.configuration.fontScale<=1.25f){
                val stacked=skin.deck==ConsoleStyle.SAMPLER || skin.deck==ConsoleStyle.TAPE || skin.basicLines
                val row=LinearLayout(a).apply {orientation=if(stacked)LinearLayout.VERTICAL else LinearLayout.HORIZONTAL}
                for(i in labels.indices){
                    val dial=PhotoDial(a,labels[i],lists[i]) {change(i,it)}
                    dial.tag="v3_dial_"+i;dial.display(current[i])
                    dial.requires953("Choose a mode with multiple available values.").isEnabled=lists[i].size>1
                    row.addView(dial,if(stacked)LinearLayout.LayoutParams(-1,-2) else LinearLayout.LayoutParams(0,-2,1f))
                }
                options.addView(row)
            }
            val buttons=StudioTileGrid(a,124,2)
            options.addView(buttons)
            fun cycle(name:String,key:String,values:List<String>,index:Int,edit:(Int)->Unit) {
                val n=index.coerceIn(values.indices)
                buttons.addView(WorkflowSetup.button(a,name+"  ·  "+values[n],"v3_"+key) {edit((n+1)%values.size)}.apply {
                    minHeight=(a.resources.displayMetrics.density*48).toInt()
                    isEnabled=values.size>1
                })
            }
            if(!m.dials || a.resources.configuration.fontScale>1.25f) for(i in labels.indices)cycle(labels[i],"dial_"+i,lists[i],current[i]){change(i,it)}
            cycle("Codec","codec",MoviePlan.codecs,m.codec){save(m.copy(on=true,codec=it,range=if(it==1)1 else 0))}
            cycle("Stabilise","steady",stabs.map {MoviePlan.stabs[it]},stabs.indexOf(m.steady)){save(m.copy(on=true,steady=stabs[it]))}
            cycle("AAC","aac",MoviePlan.aac.map{it+" kbps"},m.audio){save(m.copy(on=true,audio=it))}
            val ids=listOf(-1)+inputs.map{it.id}
            val mic=listOf("System")+inputs.map { (if(it.type==AudioDeviceInfo.TYPE_BUILTIN_MIC)"Phone" else it.productName.toString().take(18))+" #"+it.id }
            cycle("Mic","mic",mic,ids.indexOf(m.input)){save(m.copy(on=true,input=ids[it]))}
            val priorities=MoviePlan.priorities.indices.filter {it!=1 || allowHdr}
            val prior=priorities.indexOf(m.priority).coerceAtLeast(0)
            options.addView(WorkflowSetup.button(a,"Auto priority    /    "+MoviePlan.priorities[priorities[prior]],"v3_priority"){
                save(m.copy(on=true,priority=priorities[(prior+1)%priorities.size]))
            }.apply{minHeight=(48*resources.displayMetrics.density).toInt()})
            flag("3D video dials","dials","Prepare",m.dials){m.copy(dials=it)}
            flag("Live levels and frame gaps","meter","Direct",m.monitor){m.copy(monitor=it)}
            if(p!=DevelopUgandaCameraPage.STATUS && p!=DevelopUgandaCameraPage.LIVE)
                flag("Continuous file","single","Shoot",m.continuous){m.copy(continuous=it)}
            flag("Original only · skip extra exports","clean","Deliver",m.clean){m.copy(clean=it)}
            prompt.text=buildString {
                append(if(inventory==null)"Checking lenses. " else "Lens and encoder decide the final combination. ")
                if(m.on){
                    if(!allowHdr)append("HLG10 unavailable with these lenses or codec. ")
                    if(m.steady==4)append("Android coordinates optical and electronic stabilisation. ")
                    if(m.rate==2)append("Maximum asks for the encoder limit. Watch heat and space. ")
                    if(p==DevelopUgandaCameraPage.STATUS)append("Status keeps its segment limit. ")
                    else if(p==DevelopUgandaCameraPage.LIVE)append("Local recordings only. Stream settings are separate. ")
                    else if(m.continuous)append("Continuous skips 15-second recovery splits. ")
                    if(m.input>=0)append("Confirm the input in the file report. ")
                }else append("Select a dial to enable Video master. ")
                append("Explicit resolution and frame rate settings for the lens take priority.")
            }
            options.addView(prompt)
            if(last!=null)options.addView(WorkflowSetup.title(a,"Last session\n"+last))
            val links=StudioTileGrid(a,114,2)
            links.addView(WorkflowSetup.button(a,"File report","v3_report"){VideoReport.show(a,p)})
            links.addView(WorkflowSetup.button(a,"Restore previous","v3_restore"){save(initial)})
            options.addView(links)
        }
        render()
        val dlg=WorkflowSetup.sheet(a,studioName(p)+"   /   Video master",panel)
        dlg.setOnDismissListener {if(initial!=selected)changed()}
        if(inventory==null)PhotoControls.probe(a){if(dlg.isShowing){inventory=it;render()}}
    }
}

/** Home and the shot path use these same actions for the selected camera. */
internal class HomeVideo(private val a:Activity,private val update:()->Unit):LinearLayout(a) {
    private val skin=InterfaceSkin.active(a)
    private val prefs=WorkflowSetup.prefs(a)
    private val density=resources.displayMetrics.density
    private fun dp(i:Int)=(density*i+.5f).toInt()
    private var p=DevelopUgandaModeProfiles.selected(a).page
    private val label=WorkflowSetup.title(a,"").apply {setTextColor(skin.accent);textSize=13f;tag="v3_reading"}
    private val headline=WorkflowSetup.title(a,"").apply {setTypeface(typeface,1);textSize=14f}
    private val last=WorkflowSetup.title(a,"").apply {textSize=12f;setPadding(dp(3),dp(6),0,dp(5))}
    private val keys=StudioTileGrid(a,112,2)
    private val dials=LinearLayout(a).apply {gravity=Gravity.CENTER;tag="home_v3_dials"}
    val parts=linkedMapOf<String,View>("Live video readings" to label,"3D video dials" to dials,"Last video review" to last)
    private var showSpace="Checking storage"
    private var activeReading:String?=null
    private var pulse=0L
    private val tick=object:Runnable{
        override fun run(){
            if(!isAttachedToWindow)return
            val current=VideoRecorder.reading(p)
            if(current!=activeReading || current!=null){
                activeReading=current
                label.text=current ?: showSpace
            }
            val stamp=++pulse
            val app=a.applicationContext
            val page=p
            service.execute {
                val free=runCatching {(app.getExternalFilesDir(null) ?: app.filesDir).usableSpace}.getOrNull()
                val heat=if(Build.VERSION.SDK_INT>=29)when(app.getSystemService(PowerManager::class.java).currentThermalStatus){
                    0->"Normal";1->"Warm";2->"Moderate";else->"Hot"
                }else "Unknown"
                val text=(free?.let { String.format(Locale.US,"%.1f GB free",it/1e9) } ?: "Storage unknown")+"   /   Heat · "+heat
                val saved=VideoReport.recent(app,page)
                post {
                    if(isAttachedToWindow && page==p && pulse==stamp){
                        showSpace=text
                        label.text=VideoRecorder.reading(p) ?: text
                        last.text=if(saved==null)"Review   /   No Video master clip yet" else "Last take   /   "+saved
                        last.contentDescription=last.text.toString()+". Open file report"
                    }
                }
            }
            postDelayed(this,if(current==null)2500L else 700L)
        }
    }
    init{
        orientation=VERTICAL;tag="home_video_desk"
        setPadding(dp(9),dp(8),dp(9),dp(9))
        background=GradientDrawable().apply {
            cornerRadius=dp(16).toFloat();setColor(skin.panel)
            setStroke(maxOf(1,dp(1)),skin.border)
        }
        val title=LinearLayout(a).apply {gravity=Gravity.CENTER_VERTICAL}
        val col=WorkflowSetup.column(a)
        col.addView(headline);col.addView(label)
        title.addView(col,LayoutParams(0,-2,1f))
        title.addView(WorkflowSetup.button(a,"Path","v3_path"){path()}.apply {minWidth=0;minimumWidth=0},LayoutParams(dp(68),dp(48)))
        addView(title)
        addView(dials)
        last.apply {
            tag="home_v3_last"
            minHeight=dp(48);gravity=Gravity.CENTER_VERTICAL
            setTextColor(skin.ink);setOnClickListener {WorkflowTouch.action(it);VideoReport.show(a,p)}
            isFocusable=true
        }
        addView(last)
        addView(keys,LayoutParams(-1,-2,1f))
    }
    override fun onAttachedToWindow(){
        super.onAttachedToWindow()
        refresh()
        if(CameraDeviceProbe.latest==null && androidx.core.content.ContextCompat.checkSelfPermission(a,android.Manifest.permission.CAMERA)==android.content.pm.PackageManager.PERMISSION_GRANTED)
            PhotoControls.probe(a){if(isAttachedToWindow && it!=null)refresh()}
    }
    override fun onDetachedFromWindow(){removeCallbacks(tick);pulse++;super.onDetachedFromWindow()}
    fun refresh(){
        p=DevelopUgandaModeProfiles.selected(a).page
        val m=MoviePlan.read(a,p)
        headline.text=studioName(p)+"   /   "+if(m.on)MoviePlan.rates[m.rate]+" · "+MoviePlan.speeds[m.fps]+" fps" else "Camera profile"
        for((title,v) in parts) v.visibility=if(prefs.getBoolean("home.show."+title,true))View.VISIBLE else View.GONE
        dials.removeAllViews()
        val stacked=skin.deck==ConsoleStyle.SAMPLER || skin.deck==ConsoleStyle.TAPE || skin.basicLines
        dials.orientation=if(stacked)LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
        fun dial(title:String,id:String,choices:List<String>,value:Int,edit:(Int)->MoviePlan){
            val item=PhotoDial(a,title,choices){index->
                edit(index).copy(on=true).save(a,p);update()
            }
            item.tag="home_v3_dial_"+id
            item.display(value.coerceIn(choices.indices))
            dials.addView(item,if(stacked)LayoutParams(-1,-2) else LayoutParams(0,-2,1f))
        }
        dial("Bitrate","rate",MoviePlan.rates,m.rate){m.copy(rate=it)}
        val lenses=CameraDeviceProbe.latest?.lenses.orEmpty().filter {it.publicId}
        val speeds=lenses.flatMap {it.regularFps.orEmpty()}.map {it.upper}.toSet()
        val allowed=MoviePlan.speeds.indices.filter {it==0 || MoviePlan.speeds[it].toInt() in speeds}
        if(allowed.size>1)dial("FPS","fps",allowed.map{MoviePlan.speeds[it]},allowed.indexOf(m.fps)){m.copy(fps=allowed[it])}
        else dial("Codec","codec",listOf("HEVC","H.264"),m.codec){m.copy(codec=it,range=if(it==1)1 else 0)}
        val dynamic=m.codec==0 && lenses.any {VideoEngine.canHdr(it)}
        if(dynamic)dial("Range","hdr",MoviePlan.ranges,m.range){m.copy(range=it)}
        else dial("Audio","audio",MoviePlan.aac,m.audio){m.copy(audio=it)}
        keys.removeAllViews()
        fun key(title:String,name:String,icon:String,color:Int,action:()->Unit){
            keys.addView(WorkflowSetup.button(a,title,"home_v3_"+name,action).apply {
                minHeight=dp(48);studioMark(icon,color)
            })
        }
        key("Video master","setup","resolution",skin.accent){VideoDesk.show(a,p){update()}}
        key("File report","review","review",skin.stage("Review")){VideoReport.show(a,p)}
        key("Display","display","settings",skin.stage("Prepare")){
            val panel=WorkflowSetup.column(a)
            for((title,item) in parts)WorkflowSetup.toggle(a,panel,title,"v3_part_"+item.tag,{item.visibility==View.VISIBLE}){show->
                prefs.edit().putBoolean("home.show."+title,show).apply()
                item.visibility=if(show)View.VISIBLE else View.GONE
            }
            panel.addView(WorkflowSetup.button(a,"Show all three","v3_show_all"){
                val edit=prefs.edit()
                for((title,item) in parts){edit.remove("home.show."+title);item.visibility=View.VISIBLE}
                edit.apply()
                panel.rootView.findViewById<Button>(android.R.id.button2)?.performClick()
            })
            WorkflowSetup.sheet(a,"Video desk   /   Home",panel)
        }
        key("Photo desk","widget","settings",skin.stage("Direct")){PhotoWidget.customise(a,true){update()}}
        key("Modes","modes","resolution",skin.accent){ModeManager.table(a,p)}
        key("Mode widget","face","settings",skin.stage("Direct")){ModeFaces.setup(a,true){update()}}
        removeCallbacks(tick)
        if(isAttachedToWindow)tick.run()
    }
    fun path(){
        val page=p
        val root=WorkflowSetup.column(a)
        val titles=listOf("Prepare","Shoot","Direct","Review","Deliver")
        val captions=listOf("Set codec, rate and colour","Open video","Level meter and frame timing","Inspect saved file","Share original clip")
        val link="v3.path."+page.name+"."
        val items=WorkflowSetup.column(a)
        root.addView(items)
        fun render(){
            items.removeAllViews()
            val m=MoviePlan.read(a,page)
            fun keep(next:MoviePlan){next.save(a,page);update();render()}
            for(i in titles.indices){
                val n=i+1
                val flag=link+n
                val active=when(i){0->m.on;2->m.monitor;else->prefs.getBoolean(flag,true)}
                val b=WorkflowSetup.button(a,"0"+n+"   "+titles[i]+"    /    "+captions[i],"v3_step_"+n){
                    when(i) {
                        0->VideoDesk.show(a,page){update();render()}
                        1->Footage.open(a,page)
                        2->VideoDesk.show(a,page){update();render()}
                        3->VideoReport.show(a,page)
                        4->if(VideoReport.lastUri(a,page)!=null)VideoReport.send(a,page,false)
                            else Toast.makeText(a,"No saved video for this camera yet",Toast.LENGTH_SHORT).show()
                    }
                }
                b.minHeight=dp(48)
                b.isEnabled=i==0 || i==2 || active
                b.setTextColor(if(b.isEnabled)skin.stage(titles[i]) else skin.border)
                items.addView(b)
                val name=listOf("Use Video master","Enable launch here","Show recording meter","Enable file review here","Enable sharing here")[i]
                WorkflowSetup.toggleFor(a,items,name,"v3_step_toggle_"+n,titles[i],{active}){
                    when(i){0->keep(m.copy(on=it));2->keep(m.copy(monitor=it));else->{prefs.edit().putBoolean(flag,it).apply();render()}}
                }
            }
            items.addView(WorkflowSetup.button(a,"Reset this path","v3_path_reset"){
                prefs.edit().remove(link+2).remove(link+4).remove(link+5).apply()
                keep(m.copy(on=false,monitor=true))
            })
        }
        render()
        WorkflowSetup.sheet(a,studioName(page)+"   /   Video path",root)
    }
    companion object {private val service=Executors.newSingleThreadExecutor()}
}
