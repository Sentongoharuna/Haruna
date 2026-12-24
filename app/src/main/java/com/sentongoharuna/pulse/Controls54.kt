package com.sentongoharuna.pulse

import android.app.Activity
import android.content.*
import android.graphics.*
import android.net.Uri
import android.os.*
import android.view.*
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.camera.view.PreviewView
import java.util.Locale
import kotlin.math.*

internal val Finder54.contextTool get()=when(p){
    Cam19.MAIN->"Scenes";Cam19.LIVE->"Direct";Cam19.TIKTOK->"Retake";Cam19.STATUS->"Trim";Cam19.INTERVIEW->"Guest"
}
internal fun Finder54.bank(i:Int):List<String>{
    val initial=when(i){
        0->listOf("Lens","ISO","Shutter","White","Focus","Mic","Format","LUTs",contextTool,"Tools","Modes","Settings")
        1->listOf("Prepare","Shoot","Direct","Console","Mark","Review","Workflow","Output","Deliver")
        else->listOf("Skins","Designer","Presets","History","Clean","Scopes")
    }
    return str("bank"+i,initial.joinToString("|")).split("|").filter{it.isNotBlank()}.distinct()
}
private fun Finder54.allTools():List<String> = (listOf("QMAIN","Camera","Lens","ISO","Shutter","White","EV","Mic","Format","Focus",
    "LUTs","Scopes","Scenes","Settings","Profiles","Presets","Adjustments","Skins","Designer","Feedback","Clean","Picture",
    "Tools","Modes","Original QMAIN","Engine","Dials","Optics","Frame guides","Help","Live Cut Director","Flip","Mark","Prepare","Shoot","Direct","Console",
    "Workflow","Review","Output","Deliver","Device","Storage","Metadata","History","Verification","Layout","Island","Search",contextTool)+
    (1..12).map{"Tool "+it+"  ·  "+FieldLab53.names[it]}+if(p==Cam19.INTERVIEW)listOf("Guest","Readings","Interview settings","Import interview","Details")else emptyList()).distinct()
private fun Finder54.tools(ids:List<String>,cols:Int=3){for(line in ids.chunked(cols)){val r=row();line.forEach{id->key(r,id,"go"+id){route(id)}}}}
private fun Finder54.remember(name:String,value:String,action:()->Unit){
    undo=action;restore=name
    val list=(listOf(name)+str("recent").split("|")).filter{it!=""}.distinct().take(12)
    put("recent",list.joinToString("|"));put("recent."+name,value)
}
private fun Finder54.changeBank(i:Int,ids:List<String>){
    put("bank"+i,ids.distinct().joinToString("|"));layoutKeys();feedback("Saved")
}
internal fun Finder54.route(id:String){
    val cam=e.main
    when(id){
        "Flip"->launch{when(val host=a){
            is DevelopUgandaCameraActivity->host.islandFlip()
            is DevelopUgandaLiveActivity->host.islandFlip()
            else->tip("Change lenses in video or photo mode")
        }}
        "Frame","Clean"->{dismiss();clean=!clean;layoutKeys()}
        "LUTs"->show("LUTs")
        "Fan"->fan()
        "Mark","Cut"->{
            val t=feed.mark()
            if(t!=null && id=="Cut")StudioLive19.add(a,p,t,"Cut")
            if(t!=null){feedback("Saved");tip(id+"    "+time47(t))}else tip("Start a take or wait for the next moment")
        }
        "Meters"->show("Mic")
        "Review","History"->show("Review")
        "QMAIN"->{group=0;show("QMAIN")}
        "Tools"->show("Tools")
        "Workflow"->launch{press("camera_open_workflow")}
        "Settings"->launch{press("camera_mode_settings")}
        "Help"->launch{CoachPanel95.open(a,a.window.decorView as FrameLayout,0)}
        "Live Cut Director"->launch{a.startActivity(Intent(a,DevelopUgandaV264LiveCutDirectorActivity::class.java))}
        "Original QMAIN"->launch{press("v287_main_q_button")}
        "Deliver"->launch{a.startActivity(Intent(a,DevelopUgandaDeliveryQueueActivity::class.java))}
        "Console"->launch{Studio19.open(a,p)}
        "Picture"->launch{PictureDesk31(e).show()}
        "Engine"->launch{e.show(0)}
        "Modes","Dials","Optics","Layout","Island","Frame guides"->launch{island.desk.show(if(id=="Frame guides")"Framing" else id)}
        "Profiles"->launch{Capture53.show(a,p,e.mode())}
        "Metadata"->launch{cam?.viewfinderDials(4)?.find{it.name.startsWith("Brand tags")}?.open?.invoke() ?: island.desk.show("Controls")}
        "Import interview"->launch{cam?.pickInterview48()}
        "Interview settings"->launch{live?.show()}
        "Output"->show(if(p==Cam19.LIVE)"Direct" else "Exports")
        "Guest"->show("Guest")
        "Verification"->show("Exports")
        "Prepare","Shoot"->show(id)
        else->if(id.startsWith("Tool "))show("Tool "+id.substringAfter("Tool ").substringBefore(" "))else show(id)
    }
}
private fun Finder54.shortcuts(){
    val tabs=row()
    listOf("Camera","Production","Personal").forEachIndexed{i,s->key(tabs,s,"bank"+i,i==group){group=i;show("QMAIN")}}
    val ids=bank(group)
    for(line in ids.chunked(3)){
        val r=row()
        for(id in line){
            val b=key(r,id,"go"+id){route(id)}
            b.setOnLongClickListener{
                it.startDragAndDrop(ClipData.newPlainText("du54",id),View.DragShadowBuilder(it),id,0)
            }
            b.setOnDragListener{_,event->
                val src=event.localState as? String
                if(src==null || src !in ids)false else{
                    if(event.action==DragEvent.ACTION_DROP && src!=id){
                        val copy=ids.toMutableList();copy.remove(src);copy.add(ids.indexOf(id),src)
                        changeBank(group,copy);post{show("QMAIN")}
                    }
                    true
                }
            }
        }
    }
    tools(listOf("Search","Adjustments","Edit bank","Skins","Designer","Clean"))
    info("Hold and drag a shortcut to move it. Use Edit bank for tap controls.")
}
private fun Finder54.editBank(){
    val ids=bank(group)
    key(row(),"Add or assign shortcut"){assign=-1;show("Search")}
    for((i,k) in ids.withIndex()){
        val r=row()
        key(r,k,w=2f){assign=i;show("Search")}
        key(r,"↑","up"+i){if(i>0){val copy=ids.toMutableList();copy.removeAt(i);copy.add(i-1,k);changeBank(group,copy);show(panel)}}
        key(r,"Remove","delete"+i){changeBank(group,ids-k);show(panel)}
    }
    key(row(),"Restore this bank"){prefs.edit().remove(scope+"bank"+group).apply();layoutKeys();show(panel)}
}
private fun Finder54.search(){
    val box=EditText(a).apply{setSingleLine();hint="Find ISO, histogram, LUT, metadata…";setHintTextColor(mist);setTextColor(Color.WHITE)}
    body.addView(box,-1,dp(54))
    val results=LinearLayout(a).also{it.orientation=LinearLayout.VERTICAL;body.addView(it,-1,-2)}
    val dials=e.main?.let{cam->(0..5).flatMap{runCatching{cam.viewfinderDials(it)}.getOrDefault(emptyList())}}.orEmpty()
    val other=e.main?.let{cam->runCatching{cam.proDials(3)}.getOrDefault(emptyList())}.orEmpty()
    val catalog=(dials+other).distinctBy{it.name}
    val aliases=mapOf("Verification" to "audio video 1 2 3 export checks analysis jobs", "Feedback" to "vibrate haptics tick lock", "Designer" to "layout density favourites hand font colour transparency", "Retake" to "safe area captions ghost", "Trim" to "duration clip segment length", "Picture" to "grade profiles studio", "Console" to "scene take director", "Modes" to "pro expert video photo slow motion hyperlapse", "Lens" to "zoom focal length", "History" to "questions answers bookmarks notes transcript", "Device" to "battery storage heat memory temperature", "Adjustments" to "recent changes undo", "Focus" to "lock loupe magnification track", "Engine" to "advanced", "White" to "temperature kelvin tint white balance", "Scopes" to "waveform histogram RGB parade false colour", "Mic" to "audio microphone gain", "Format" to "resolution fps codec video","LUTs" to "colour grading intensity picture","Guest" to "consent calibration tracking")
    fun filter(s:String){
        results.removeAllViews()
        val dest=if(assign==-2)2 else group
        for(k in allTools().filter{(it+" "+aliases[it].orEmpty()).contains(s,true)}){
            val r=row(results)
            key(r,k,"open"+k,false,2.5f){assign=-2;route(k)}
            val ids=bank(dest)
            val label=if(assign>=0)"Assign" else if(k in ids)"Unpin" else "Pin"
            key(r,label,"star"+k,k in ids){
                changeBank(dest,when{
                    assign in ids.indices->ids.toMutableList().apply{set(assign,k)}
                    k in ids->ids-k
                    else->ids+k
                })
                assign=-2;group=dest;show("QMAIN")
            }
        }
        if(s.isNotBlank())for(d in catalog.filter{it.name.contains(s,true) || it.detail.contains(s,true)}){
            key(row(results),d.name+"   "+d.value){if(d.open!=null)launch{d.open.invoke()}else{show("Setting");dial(d)}}
        }
    }
    filter("")
    box.addTextChangedListener(object:android.text.TextWatcher{
        override fun afterTextChanged(v:android.text.Editable?){filter(v.toString())}
        override fun beforeTextChanged(s:CharSequence?,i:Int,n:Int,k:Int){}
        override fun onTextChanged(s:CharSequence?,i:Int,n:Int,k:Int){}
    })
}
private fun Finder54.dial(d:CameraDial){
    info(d.detail)
    if(d.open!=null)key(row(),d.name){launch{d.open.invoke()}}
    else if(d.apply!=null && d.values.isNotEmpty())scale(d.name,d.values.lastIndex,d.index,{d.values[it]}){n->
        if(!shooting){d.apply.invoke(n);remember(d.name,d.values[n]){d.apply.invoke(d.index)}}else tip("Finish recording first")
    }
}
private fun Finder54.zoom(){
    val cam=e.camera()
    val z=cam?.cameraInfo?.zoomState?.value
    watch{e.main?.zoomDetail()?:e.camera()?.cameraInfo?.zoomState?.value?.let{MainZoomReading.ratio(it.zoomRatio)}?:"Waiting for lens"}
    if(z!=null && cam!=null && z.maxZoomRatio>z.minZoomRatio){
        val lo=z.minZoomRatio
        val span=ln(z.maxZoomRatio/lo)
        var before=z.zoomRatio
        fun set(x:Float){
            if(e.camera()!==cam)return
            val old=before
            cam.cameraControl.setZoomRatio(x);before=x;remember("Lens",MainZoomReading.ratio(x)){cam.cameraControl.setZoomRatio(old)}
        }
        scale("Zoom",300,(300*ln(z.zoomRatio/lo)/span).roundToInt(),{MainZoomReading.ratio(lo*exp(it*span/300))}){
            set((lo*exp(it*span/300)).coerceIn(lo,z.maxZoomRatio))
        }
        val stops=e.main?.stops54().orEmpty().filter{it.second in lo*.985f..z.maxZoomRatio*1.015f}
        if(stops.isNotEmpty()){
            info("Focal length    ·    Tap a measured ratio. Android chooses the active lens.")
            for(line in stops.chunked(4)){
                val r=row()
                for((focal,ratio) in line){
                    val target=ratio.coerceIn(lo,z.maxZoomRatio)
                    key(r,fmt("%.1f mm",focal)+"\n"+MainZoomReading.ratio(target),on=abs(z.zoomRatio-target)<.025f){set(target);show("Lens")}
                }
            }
        }
        val choices=listOf(lo,1f,2f,3f,5f,10f,z.maxZoomRatio).distinct().filter{it in lo..z.maxZoomRatio}
        for(line in choices.chunked(4)){val r=row();for(q in line)key(r,MainZoomReading.ratio(q),on=abs(z.zoomRatio-q)<.02f){set(q);show("Lens")}}
    }
    info(Studio41.lenses())
    key(row(),"Physical lenses and compatible modes"){launch{ModeManager.table(a,p)}}
    tools(listOf("Flip","Focus","Optics"))
}
private fun Finder54.light(id:String){
    val sensor=ex
    val c=sensor?.limits
    if(c==null || sensor==null){info("Waiting for the lens report");tools(listOf("Dials","Modes"));return}
    val frame=sensor.fresh
    watch{sensor.readings()}
    if(id=="EV" || (id=="ISO" && !flag("show.EV"))){
        val ev=c.ev
        if(ev!=null && sensor.canSetEv)scale("EV",ev.upper-ev.lower,sensor.ev-ev.lower,{fmt("%+.2f",(it+ev.lower)*c.step)}){
            val old=sensor.ev
            if(sensor.setEv(ev.lower+it))remember("EV",fmt("%+.2f",(it+ev.lower)*c.step)){sensor.setEv(old)}
        }else info("Compensation requires automatic exposure on a supported camera.")
    }
    if(id!="EV"){
        val iso=frame?.iso;val ns=frame?.shutter
        val ir=c.iso;val sr=c.shutter
        if(iso!=null && ns!=null && ir!=null && sr!=null && c.manual && !shooting){
            val fixed=sensor.manual;val ae=sensor.wantAe;val wb=sensor.wantWb
            fun apply(x:Int,t:Long){
                val setting=SensorSetting.fit(c,x,t,sensor.framePeriod,e.mode().still)
                if(setting==null || shooting){tip("Combination unavailable");return}
                sensor.manual(setting)
                remember(id,"ISO "+setting.iso+"    1/"+(1e9/setting.shutter).roundToInt()){
                    if(!fixed)sensor.choose(ae,wb)else SensorSetting.fit(c,iso,ns,sensor.framePeriod,e.mode().still)?.let{sensor.manual(it)}
                }
            }
            if(id=="ISO")scale("ISO",ir.upper-ir.lower,iso-ir.lower,{(it+ir.lower).toString()}){apply(it+ir.lower,ns)}
            else{
                val times=(listOf(15,24,25,30,48,50,60,90,100,120,125,180,200,240,250,320,500,1000,2000,4000,8000).map{1_000_000_000L/it}+ns)
                    .filter{sr.contains(it) && (e.mode().still || it<=sensor.framePeriod)}.distinct().sortedDescending()
                if(times.isNotEmpty())scale("Shutter",times.lastIndex,times.indexOf(ns),{"1/"+(1e9/times[it]).roundToInt()}){apply(iso,times[it])}
            }
        }else info(if(shooting)"Manual settings held for this recording." else "Manual sensor control needs a supported lens and a current reading.")
    }
    if(!shooting){
        if(c.ae)toggle("Hold exposure","lockAE",sensor.wantAe){
            val last=sensor.wantAe;sensor.choose(it,sensor.wantWb);feedback("Lock")
            remember("Exposure hold",if(it)"On" else "Off"){sensor.choose(last,sensor.wantWb)}
        }
        if(c.wb)toggle("Hold white balance","lockWB",sensor.wantWb){
            val last=sensor.wantWb;sensor.whiteBalance(it);feedback("Lock")
            remember("White balance hold",if(it)"On" else "Off"){sensor.whiteBalance(last)}
        }
        key(row(),"Advanced exposure and metering"){launch{ExposurePanel.show(a,sensor)}}
    }
    tools(listOf("ISO","Shutter","EV"))
}
private fun Finder54.focusWhite(id:String){
    val sensor=ex
    if(id=="Focus"){
        watch{(e.main?.studioReadings()?.get("Focus and subject")?:"AF")+"    "+Studio41.distance43(sensor?.dioptres42)+"    "+if(sensor?.pinned==true)"Locked" else if(sensor?.canPin==true)"Stable" else "Seeking"}
        val r=row()
        key(r,if(sensor?.pinned==true)"Release" else "Lock focus"){
            if((if(sensor?.pinned==true)sensor.resumeFocus() else sensor?.holdFocus())==true){feedback("Lock");show("Focus")}else tip("Wait for stable focus on a compatible lens")
        }
        key(r,"Track"){dismiss();island.track54(focusX,focusY)}
        key(r,"Loupe"){graph.loupe=!graph.loupe;graph.invalidate()}
        info("Tap the picture to move focus. The loupe affects the preview only.")
    }else{
        watch{"Balance    "+(e.main?.studioReadings()?.get("White balance")?:"—")}
        if(sensor!=null && !shooting)toggle("Lock white balance","wb",sensor.wantWb){
            val last=sensor.wantWb;sensor.whiteBalance(it);remember("White balance hold",if(it)"On" else "Off"){sensor.whiteBalance(last)}
        }
    }
    if(!shooting && sensor?.tools!=null){
        sensor.tools?.addPanel(body,live={sensor.previewOptics()}){find<ModeMonitor>("m4_monitor")?.refresh()}
    }else if(!shooting){
        e.main?.viewfinderDials(if(id=="Focus")1 else 2)?.filter{d->listOf("White","Kelvin","Tint","Focus").any{d.name.contains(it,true)}}?.forEach{dial(it)}
        info("Pro and Expert modes expose additional controls when the camera reports support.")
        tools(listOf("Modes","Dials"))
    }
}
private fun Finder54.sound(){
    val meter=Meter54(this)
    body.addView(meter,-1,dp(88));updaters+={meter.invalidate()}
    watch{(feed.level?.let{if(it>0)fmt("%.1f dBFS",20*log10(it))else "Silent"}?:"No live level")+"   "+feed.audioWarning.orEmpty()+"\n"+feed.audioReport54()}
    val routes=a.getSystemService(android.media.AudioManager::class.java)?.getDevices(android.media.AudioManager.GET_DEVICES_INPUTS)
    info("Detected inputs    "+routes.orEmpty().map{it.productName.toString()}.distinct().joinToString("  ·  ").ifBlank{"No route reported"})
    if(!shooting){
        e.main?.viewfinderDials(5)?.filter{it.name.contains("Movie audio",true)}?.forEach{dial(it)}
        val wav=e.main?.audioDials54().orEmpty()
        if(wav.isNotEmpty()){
            info("Separate safety WAV    ·    Android routes the MP4 microphone independently.")
            wav.forEach{dial(it)}
        }else info("The active recording path uses system microphone routing. Separate WAV controls require the supported Main camera mode.")
        key(row(),"Input and monitoring"){launch{
            when(val host=a){
                is DevelopUgandaCameraActivity->host.openStudioAudio()
                is DevelopUgandaLiveActivity->host.audio54(shutter)
                else->island.desk.show("Controls")
            }
        }}
    }
    info("Meter follows the recorder. An available input is not proof of the active route.")
}
internal fun Finder54.populate(id:String){
    when(id){
        "Camera"->{
            for(line in Cam19.entries.chunked(3)){
                val r=row()
                for(page in line)key(r,IslandDesk.name(page),"cam"+page.name,page==p){
                    if(p==page)dismiss()else launch{press("camera_tab_"+page.name)}
                }
            }
            tools(listOf("Workflow","Modes","Settings","QMAIN","Skins","Designer"))
            key(row(),"Original Camera 51 interface","original"){launch{prefs.edit().putBoolean("quiet54",false).apply();a.recreate()}}
        }
        "QMAIN"->shortcuts()
        "Edit bank"->editBank()
        "Search"->search()
        "Fan"->Unit
        "Lens"->zoom()
        "Mic"->sound()
        "Focus","White"->focusWhite(id)
        "ISO","Shutter","EV"->light(id)
        "LUTs"->{
            val recipe=Picture31.read(a,p)
            info("Picture copy    "+recipe.look.title+"    "+if(recipe.on)"ON" else "OFF")
            key(row(),"LUT library, intensity and comparison"){launch{press("develop_uganda_v235_live_grade_panel")}}
            tools(listOf("Picture","Scenes","White","Presets","Scopes","Adjustments"))
        }
        "Format"->{
            watch{(e.main?.recordingFormat()?:feed.format40)+"    "+feed.dimensions.orEmpty()}
            info(Studio41.lenses())
            key(row(),"Select recording resolution"){launch{press("camera_resolution")}}
            key(row(),"Lens, frame rate and codec compatibility"){launch{ModeManager.table(a,p)}}
            key(row(),"Active mode and codec settings"){launch{press("m4_controls")}}
            tools(listOf("Modes","Profiles"))
        }
        "Status","Storage","Device"->{
            watch{power+" battery    ·    "+space+"\n"+memory+"    ·    "+warmth+"    "+warning}
            val r=row()
            key(r,"Battery"){launch{runCatching{a.startActivity(Intent(Intent.ACTION_POWER_USAGE_SUMMARY))}.onFailure{tip("Battery information unavailable")}}}
            key(r,"Storage"){launch{runCatching{a.startActivity(Intent(android.provider.Settings.ACTION_INTERNAL_STORAGE_SETTINGS))}.onFailure{tip("Storage information unavailable")}}}
            tools(listOf("Verification","Clean","QMAIN","Workflow","Designer","Feedback"))
            watch{ex?.readings().orEmpty()+"\n"+(e.main?.zoomDetail()?:"")+"\n"+feed.format40+"   "+(feed.mbps()?.let{fmt("%.2f Mb/s",it)}?:"")}
            if(p==Cam19.INTERVIEW)tools(listOf("Guest","Details","History"))
        }
        "Tools"->for(i in 1..12)key(row(),"Tool "+i+"     "+FieldLab53.names[i],"tool"+i){show("Tool "+i)}
        "Prepare"->tools(listOf("Profiles","Scenes","Format","Mic","Lens","Device","Frame guides","Console","Workflow"))
        "Shoot"->tools(listOf("Focus","ISO","Shutter","Lens","Mark","Scopes","Mic","Console","Workflow"))
        "Source","Direct"->{
            info(if(p==Cam19.LIVE)"Camera preview    ·    Local "+if(shooting)"recording" else "standby" else "Preview    ·    "+IslandDesk.name(p))
            tools(listOf("Flip","Mic","Mark","Console","Workflow","Settings"))
            key(row(),"Live Cut Director    /    Connected cameras"){route("Live Cut Director")}
            info("Use Director for preview, programme selection and recorded edit decisions. The independent RTMPS sender uses its own camera.")
            if(p==Cam19.LIVE)key(row(),"Open real RTMPS output and backup controls"){launch{a.startActivity(Intent(a,DevelopUgandaRtmpsLiveActivity::class.java))}}
            else key(row(),"Open Live Cam"){launch{press("camera_tab_LIVE")}}
            info("Cut adds a timeline event. A second source or return feed requires a connected production route.")
        }
        "Scopes"->{
            option("Original director and exposure readings","monitorOverlay")
            val scopeView=Meter54(this,true);body.addView(scopeView,-1,dp(154));updaters+={scopeView.invalidate()}
            watch{graph.scopeReport};tools(listOf("ISO","Shutter","Focus","White","EV","Tool 3"))
        }
        "Retake"->{
            option("Vertical safe areas","guide",true)
            for((key,title)in listOf("cap" to "Caption clearance","rail" to "Side controls","head" to "Headroom")){
                val initial=if(key=="cap")22 else 12
                scale(title,40,num(key,initial),{"$it%"}){put(key,it);graph.invalidate()}
            }
            key(row(),"Load last take as reference"){graph.reference()}
            scale("Reference opacity",90,num("ghost",35),{"$it%"}){put("ghost",it);graph.invalidate()}
            key(row(),"Clear reference"){graph.ghost?.recycle();graph.ghost=null;graph.invalidate()}
            key(row(),"Compare previous takes"){launch{FieldLab53.pick(a,25)}}
        }
        "Trim"->{
            info("Segment    "+(DevelopUgandaStatusPolicy.segmentDurationMs(a)?.let{time47(it)}?:"Choose a duration"))
            key(row(),"Set Status length"){launch{DevelopUgandaStatusPolicy.editLimit(a){graph.invalidate()}}}
            key(row(),"Trim and save a copy"){launch{FieldLab53.pick(a,26)}}
            tools(listOf("Review","Deliver"))
        }
        "Adjustments"->{
            if(undo!=null)key(row(),"Undo    "+restore){if(!shooting){undo?.invoke();undo=null;show(panel)}else tip("Finish the take first")}
            val readings=e.main?.studioReadings().orEmpty()
            for(k in str("recent").split("|").filter{it.isNotEmpty()}){
                info(k+"    "+(readings[mapOf("ISO" to "ISO / gain","EV" to "Exposure compensation","Lens" to "Zoom","Shutter" to "Shutter speed")[k]?:k]?:str("recent."+k)))
            }
            tools(listOf("Search","Presets","QMAIN"))
        }
        "Scenes","Presets"->recipes(id)
        "Feedback","Designer","Skins","Colours"->customise(id)
        "Readings","Details","Guest","Exports"->interview(id)
        "Review"->review54()
        "Setting"->Unit
        else->if(id.startsWith("Tool ")){
            val n=id.substringAfter(" ").toInt()
            info(FieldLab53.names[n],accent,16)
            val label="Tool "+n+"  ·  "+FieldLab53.names[n]
            toggle("Include in personal shortcuts","tool"+n,label in bank(2)){v->changeBank(2,if(v)bank(2)+label else bank(2)-label)}
            key(row(),"Open Tool "+n+"   /   "+FieldLab53.names[n],"openTool"+n){launch{FieldLab53.launch(a,n)}}
            if(n==7){
                val camera=e.main
                if(camera!=null && p==Cam19.MAIN){
                    watch{camera.headFocusStatus()+"   ·   "+camera.alignment54()}
                    toggle("Head alignment","align54",camera.headFocusStatus()!="OFF"){camera.setHeadFocusEnabled(it)}
                }
                tools(listOf("Focus","Lens"))
            }
            if(n==3)tools(listOf("Scopes","EV"))
        }
    }
    if(id in allTools() && id !in listOf("Search","QMAIN","Camera")){
        val ids=bank(2)
        key(row(),if(id in ids)"Remove from Personal" else "Pin to Personal","star",id in ids){changeBank(2,if(id in ids)ids-id else ids+id);show(id)}
    }
}
private fun Finder54.recipes(id:String){
    val original=Picture31.read(a,p)
    fun change(name:String,recipe:Picture31){
        recipe.save(a,p);remember("Picture",name){original.save(a,p)};feedback("Saved");tip(name+"   ·   Picture copy")
    }
    if(id=="Scenes"){
        for((k,v) in Capture53.scenes){
            key(row(),k+"    "+listOf("▥","◫","⌂","◯","▤","⊞")[Capture53.scenes.keys.indexOf(k)]+"\nDetail "+v[0]+"     Contrast "+v[1]+"     Colour "+v[2],on=original.values==v){
                change(k,original.copy(on=true,values=v,skin=true,adapt=false,bypass=0,follow=false));show(panel)
            }
        }
        tools(listOf("Presets","Picture","Adjustments"))
        return
    }
    val camera=e.main
    info(if(camera==null)"Save this camera’s picture and monitoring settings." else "Saves picture controls, scene, look, quality, capture mode, shutter, ISO, white balance, bitrate, timecode, tracking and stabilisation.")
    info("A profile recalls the controls for this camera. Review the active lens and manual locks after recall.")
    val input=EditText(a).apply{hint="Name this look";setTextColor(Color.WHITE);setHintTextColor(mist);setSingleLine()}
    body.addView(input,-1,dp(50))
    val prefix="54.preset."+p.name+"."
    fun slot(k:String)="named54."+p.name+"."+k.removePrefix(prefix)
    key(row(),"Save named configuration"){
        if(shooting){tip("Finish the take first");return@key}
        val name=input.text.toString().trim().take(40)
        if(name.isNotEmpty()){
            if(prefs.contains(prefix+name)){tip("Choose a new name or delete the existing preset");return@key}
            camera?.v260SaveCameraPreset(slot(prefix+name))
            original.save(a,p)
            prefs.edit().putString(prefix+name,Detail28.prefs(a,p).getString("profile31","")).apply()
            feedback("Saved");show(panel)
        }else tip("Enter a name")
    }
    for(k in prefs.all.keys.filter{it.startsWith(prefix)}.sorted()){
        val s=prefs.getString(k,"")?:continue
        val v=s.split("|").getOrNull(7)?.split(",")?.mapNotNull{it.toIntOrNull()}?:continue
        if(v.size!=original.values.size)continue
        val r=row()
        key(r,k.removePrefix(prefix),w=2f){
            if(shooting){tip("Finish the take first");return@key}
            val back="named54."+p.name+".undo"
            camera?.v260SaveCameraPreset(back)
            Detail28.prefs(a,p).edit().putString("profile31",s).apply()
            camera?.v260ApplyCameraPreset(slot(k))
            remember("Picture",k.removePrefix(prefix)){original.save(a,p);camera?.v260ApplyCameraPreset(back)}
            dismiss()
        }
        key(r,"Compare"){
            compare54(original,original.copy(on=true,values=v,adapt=false,bypass=0))
            info(Picture31.controls.indices.joinToString("\n"){Picture31.controls[it]+"   "+original.values[it]+"  →  "+v[it]},mint);scroll.post{scroll.fullScroll(View.FOCUS_DOWN)}}
        key(r,"Delete"){camera?.discard54(slot(k));prefs.edit().remove(k).apply();show(panel)}
    }
    tools(listOf("Profiles","Scenes","Adjustments"))
}


// Render the same preview moment through both Picture recipes without applying either.
private fun Finder54.compare54(before:Picture31,other:Picture31){
    if(shooting)return
    val b=(e.preview as? PreviewView)?.bitmap ?:return tip("Preview unavailable")
    val scale=min(1f,720f/max(b.width,b.height))
    val thumb=Bitmap.createScaledBitmap(b,max(1,(b.width*scale).toInt()),max(1,(b.height*scale).toInt()),true)
    if(b!==thumb)b.recycle()
    val image=ImageView(a)
    val text=info("Rendering a preview comparison…")
    body.addView(image,-1,dp(175))
    Thread{
        val result=runCatching{
            val one=Scope31.render(thumb,before,false,false,true,true)
            val two=Scope31.render(thumb,other,false,false,true,true)
            val x=thumb.width/2
            val tile=Bitmap.createBitmap(x*2,thumb.height,Bitmap.Config.ARGB_8888)
            val c=Canvas(tile)
            val rect=Rect(x,0,x*2,thumb.height)
            c.drawBitmap(one.image,rect,Rect(0,0,x,thumb.height),null)
            c.drawBitmap(two.image,rect,rect,null)
            one.image.recycle();one.graph.recycle();two.image.recycle();two.graph.recycle()
            tile
        }.getOrNull()
        thumb.recycle()
        post{
            if(image.isAttachedToWindow && result!=null){
                text.text="Current    /    Saved     ·     Preview of the same half-frame"
                image.setImageBitmap(result)
            }else {result?.recycle();text.text="Image comparison unavailable"}
        }
    }.start()
}
