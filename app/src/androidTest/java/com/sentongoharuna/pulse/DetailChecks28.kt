package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.graphics.Color
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.SystemClock
import java.io.File
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import kotlin.math.abs

private fun source28(test:Instrumentation,app:Context):Uri{
    val f=File(app.filesDir,"detail-chart.mp4")
    test.context.assets.open("clarity-chart.mp4").use{input->f.outputStream().use{input.copyTo(it)}}
    return Uri.fromFile(f)
}

internal fun checkDetail28(test:Instrumentation,app:Context){
    videoTimeChecks()
    val target=MasterFormat(androidx.camera.video.Quality.UHD,android.util.Size(3840,2160),30,false,"video/avc",70000000,0,"0",false,false)
    val full=target.copy(quality=androidx.camera.video.Quality.FHD,size=android.util.Size(1920,1080),hdr=true,mime="video/hevc")
    val formats=listOf(target,full)
    check(VideoEngine.choose(formats,MoviePlan(priority=1),target.quality,30)==full)
    check(VideoEngine.choose(formats,MoviePlan(priority=0),target.quality,30)==target)
    check(VideoEngine.choose(formats,MoviePlan(priority=2),full.quality,30)==full)
    // The bundled local recognition runtime must load with the same model as prior versions.
    val runtime=ai.onnxruntime.OrtEnvironment.getEnvironment()
    ai.onnxruntime.OrtSession.SessionOptions().use{opts->
        runtime.createSession(app.assets.open("participant-sface.onnx").use{it.readBytes()},opts).use{session->
            check(session.inputNames.isNotEmpty() && session.outputNames.isNotEmpty())
        }
    }
    val steady=Settle29()
    for(i in 0..4)check(!steady.observe(i*40L,"rear",true,120,10_000_000,2f,1.5f))
    check(!steady.observe(230,"rear",true,120,10_000_000,2f,2f))
    for(i in 1..4)check(!steady.observe(230+i*50L,"rear",true,120,10_000_000,2f,2f))
    check(steady.observe(530,"rear",true,120,10_000_000,2f,2f))
    check(!steady.observe(600,"wide",true,120,10_000_000,2f,2f))
    check(!steady.observe(700,"wide",false,120,10_000_000,2f,2f))
    val c=Colour29()
    check(c.usePhone(120,12_000_000,10_000_000,false,100))
    check(c.usePhone(640,20_000_000,4_000_000,false,100))
    check(c.usePhone(100,10_000_000,4_000_000,false,170))
    check(c.usePhone(100,10_000_000,4_000_000,true,null))
    check(!c.usePhone(100,10_000_000,4_000_000,false,100))
    check(!Detail28().finish29(c,false).recover29)
    val patch=android.graphics.Bitmap.createBitmap(120,160,android.graphics.Bitmap.Config.ARGB_8888)
    patch.eraseColor(Color.rgb(89,89,89))
    check(Room29.inspect(patch).confidence==0f)
    // A white strip pushes a 50/50 split into the bright band (median 108).
    // Exercise both sides of the dark-room guard with the same swatches.
    fun amberChart(darkRows:Int):Room29.Reading {
        for(x in 0 until 120)for(y in 0 until 160)patch.setPixel(x,y,when {
            x<4-> Color.WHITE
            y<darkRows-> Color.rgb(68,43,10)
            else->Color.rgb(145,105,27)
        })
        return Room29.inspect(patch)
    }
    val bright=amberChart(80)
    val dim=amberChart(104)
    check(bright.median==108 && bright.confidence==0f){bright.toString()}
    check(dim.median==46 && dim.confidence==1f){dim.toString()}
    patch.eraseColor(Color.rgb(187,132,90))
    check(Room29.inspect(patch).confidence==0f)
    val target40=PreviewDetailTracker()
    fun corner(step:Int,level:Int){
        patch.eraseColor(Color.rgb(35,35,35))
        for(y in 77..83)for(x in 57..63){
            val n=((x*19+y*29+x*y*7)%117)+level
            patch.setPixel(x+step,y,Color.rgb(n,n,n))
        }
    }
    corner(0,50)
    check(target40.update(patch,1,.5f,.5f,emptyList())!=null)
    corner(3,79)
    check(target40.update(patch,1,null,null,emptyList())?.bounds?.centerX()==63)
    patch.eraseColor(Color.rgb(187,132,90))
    val picture=Picture31()
    val auto=picture.plan(Detail28())
    val amber=Scene31.scan(patch)
    patch.eraseColor(Color.rgb(89,89,89))
    val grey=Scene31.scan(patch)
    check(amber.resolve(auto).tint31>grey.resolve(auto).tint31)
    check(amber.combine(grey).cast==0f && amber.resolve(picture.plan(Detail28(),false)).tint31==0)
    check(!picture.copy(bypass=255).plan(Detail28()).active)
    patch.eraseColor(Color.rgb(16,18,23))
    check(Scene31.scan(patch).resolve(auto).fine<grey.resolve(auto).fine)
    patch.eraseColor(Color.rgb(255,255,255))
    val frame=Scope31.render(patch,picture,true,true,true,true)
    check(frame.image.getPixel(0,0)!=Color.WHITE && frame.image.getPixel(7,0)==Color.WHITE)
    frame.image.recycle();frame.graph.recycle()
    patch.recycle()
    val raw=source28(test,app)
    val dir=File(app.filesDir,"evidence28").apply{mkdirs()}
    val clips53=FieldLab53.samples(app,3,raw){}
    check(clips53.size>=6 && clips53.any{it.sharp>0})
    val scopes53=FrameStudy53.scopes(clips53.first().image)
    File(dir,"RGB53.png").outputStream().use{scopes53.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)}
    check(FrameStudy53.relative(emptyList()).isEmpty())
    val stacked53=FrameStudy53.stack(clips53.take(5))
    check(stacked53.width==clips53[2].image.width)
    scopes53.recycle();stacked53.recycle();clips53.forEach{it.image.recycle()}
    File(dir,"Timing53.txt").writeText(TakeAudit53.checkSaved(app,listOf(raw)))
    // Mixed 30/24 timestamps with no long gaps, plus a brief timing disturbance.
    val pts46=LongArray(343){if(it<=146)it*33_319L else 146*33_319L+(it-146)*41_650L}
    val transitions46=Indoor46.transitions(pts46)
    check(VideoReport.timing(pts46,30).missing==0L && transitions46.contains("4.86 s · 24 fps"))
    check(!Indoor46.transitions(LongArray(60){it*33367L+if(it>15)8333L else 0L}).contains("24 fps"))
    check(Indoor46.transitions(LongArray(5){it*33330L}).contains("No sustained"))
    val hlg24=full.copy(hz=24,quality=target.quality,size=target.size)
    check(VideoEngine.choose(listOf(hlg24,full),MoviePlan(range=2,priority=1),target.quality,30,true)==full)
    check(VideoEngine.choose(listOf(hlg24,full),MoviePlan(range=2,priority=1),target.quality,24,true)==hlg24)
    check(Indoor46.budget(76000000,true,"video/hevc",false)==62320000)
    check(Indoor46.budget(76000000,true,"video/hevc",true)==76000000)
    check(Indoor46.budget(76000000,true,"video/avc",false)==76000000)
    check(Indoor46.pan(8000000L,100,10000000L,4000000L)==3125000L)
    check(Indoor46.pan(8000000L,640,10000000L,4000000L)==8000000L)
    val neutral46=android.graphics.Bitmap.createBitmap(100,100,android.graphics.Bitmap.Config.ARGB_8888)
    neutral46.eraseColor(Color.rgb(158,147,141))
    val warm46=Scene31.scan(neutral46)
    val auto46=Picture31().plan(Detail28()).copy(flags41=setOf(115,116))
    check(warm46.resolve(auto46).indoor46.temperature>0f)
    check(warm46.resolve(auto46.copy(tint31=0)).indoor46.temperature==0f)
    check(warm46.resolve(auto46.copy(flags41=emptySet())).indoor46.tint==0f)
    neutral46.eraseColor(Color.rgb(250,230,25))
    check(Scene31.scan(neutral46).temp46==0f)
    neutral46.recycle()
    val sample46=File(app.filesDir,"hlg46.mp4")
    test.context.assets.open("hlg46.mp4").use{input->sample46.outputStream().use{input.copyTo(it)}}
    val verified46=HdrRecordingFile.inspect(app,Uri.fromFile(sample46),true)
    val sdr46=HdrRecordingFile.inspect(app,raw,true)
    File(dir,"IndoorChecks.txt").writeText(listOf(transitions46,verified46,sdr46,
        "Profiles, shutter guard, HEVC bounds, neutral sample and manual bypass passed.").joinToString("\n"))
    check(verified46.contains("header checked")){verified46}
    check(!Studio41.verify(sdr46,true).startsWith("Verified"))
    check(Studio41.stage==47)
    check(Studio41.labels.all { it.size==20 && it.toSet().size==20 })
    check(Studio41.verify("HLG HDR · 10-bit · BT.2020",true).startsWith("Verified"))
    check(Studio41.verify("SDR · 8-bit",true).contains("saved SDR"))
    check(!Studio41.verify("HLG · Bit depth unknown",true).startsWith("Verified"))
    File(dir,"Original.mp4").writeBytes(File(app.filesDir,"detail-chart.mp4").readBytes())
    check(Studio41.sharp42(IntArray(400){120},20,20)==0)
    check(Studio41.sharp42(IntArray(400){if(it%2==0)0 else 255},20,20)>200)
    Detail28.prefs(app,DevelopUgandaCameraPage.MAIN).edit().putBoolean("switch32",true).apply()
    val pair43=listOf(floatArrayOf(0f,0f,.01f,0f,0f),floatArrayOf(1000f,.02f,0f,.02f,.005f))
    check(abs(Ride43.at(pair43,500)[0]-.01f)<.0001f)
    check(Ride43.at(emptyList(),0).all{it==0f})
    check(Studio41.distance43(null).contains("unavailable"))
    check(Studio41.check44(2160,3840,29.97,62,"HLG HDR · 10-bit · BT.2020").contains("verified"))
    check(Studio41.check44(2160,3840,30.0,63,"HLG HDR · 10-bit · BT.2020").contains("not met"))
    Detail28.prefs(app,DevelopUgandaCameraPage.MAIN).edit().putBoolean("switch76",true).apply()
    val profile45=Setup45.encode(app)
    Setup45.validate(profile45)
    check(runCatching{Setup45.validate(org.json.JSONObject(profile45.toString()).put("schema","invalid"))}.isFailure)
    val main45=DevelopUgandaCameraPage.MAIN
    Setup45.record(app,main45,0)
    check(!Setup45.history(app,main45).startsWith("Home   ·   Not visited"))
    val source=TakeCheck28.inspect(app,raw)
    val adaptive40=Scene31.resolveFile(app,raw,Picture31(look=Look31.WINDOW,follow=true).plan(Detail28()))
    check(adaptive40.timeline40.size>=5 && adaptive40.timeline40.zipWithNext().all{it.first.first<it.second.first})
    check(source.count==48 && source.audioEnd!=null && !source.early && !source.hdr)
    check(source.copy(audioEnd=500000L).early)
    check(source.copy(gaps=2).alert!=null)
    val result=CompletableFuture<DevelopUgandaFivemods9DualOutputExporter.Outcome>()
    val meta=DevelopUgandaFivemods9DualOutputExporter.TakeMetadata("DU28_Detail","MAIN",System.currentTimeMillis(),
        "",null,null,null,null,null,null,null,false,brandSelection=DevelopUgandaBrandMetadataStore.Snapshot("","","","",false,emptySet()),
        detail28=Studio41.recipe(app,DevelopUgandaCameraPage.MAIN,Picture31(look=Look31.SAMSUNG).plan(Detail28())))
    test.runOnMainSync {
        DevelopUgandaFivemods9DualOutputExporter(app,{false}){result.complete(it)}.enqueue(raw,meta)
    }
    val outcome=result.get(230,TimeUnit.SECONDS)
    val uri=requireNotNull(outcome.brandUri){outcome.detail}
    val check=TakeCheck28.inspect(app,uri)
    check(check.count==source.count && check.audioEnd!=null && !check.early && abs(check.span-source.span)<2000)
    check(TakeCheck28.inspect(app,raw)==source)
    val file=File(dir,"Detail28.mp4")
    requireNotNull(app.contentResolver.openInputStream(uri)).use{input->file.outputStream().use{input.copyTo(it)}}
    fun still(u:Uri)=MediaMetadataRetriever().let{v->
        try{v.setDataSource(app,u);requireNotNull(v.getFrameAtTime(500000,MediaMetadataRetriever.OPTION_CLOSEST))}
        finally{v.release()}
    }
    val old=still(raw);val new=still(uri)
    check(old.width==new.width && old.height==new.height)
    var diff=0L;var samples=0
    for(y in old.height/4 until 3*old.height/4 step 2)for(x in old.width/4 until 3*old.width/4 step 2){
        diff+=abs(Color.green(new.getPixel(x,y))-Color.green(old.getPixel(x,y))).toLong();samples++
    }
    val delta=diff.toDouble()/samples
    File(dir,"checks.txt").writeText("Original\n"+source.display()+"\nDelivery\n"+check.display()+"\nMean absolute green change in centre = "+delta)
    check(delta>1.0){"No measurable change in the test chart"}
    old.recycle();new.recycle()
}

internal fun uiDetail28(test:Instrumentation,app:Context,fold:Boolean)=with(GuideChecks(test,app)){
    isolated {
        val suffix=if(fold)"Fold" else "Phone"
        size(if(fold)"1800x1920" else "1080x1920")
        val page=DevelopUgandaCameraPage.MAIN
        val prefs=Detail28.prefs(app,page)
        prefs.edit().clear().apply()
        val cam=start(DevelopUgandaModeProfiles.forPage(page).destination){
            putExtra(ModeManager.PAGE,page.name);putExtra(ModeManager.MODE,ShootMode.VIDEO.name)
        }
        try{
            fun snap(label:String){SystemClock.sleep(500);saveWorkflowScreenshot(test,app,"Detail28"+label+suffix)}
            fun headerCheck(id:String){
                waitFor("Non-overlapping help on "+id){
                    val done=find(id) ?:return@waitFor false
                    val row=done.parent as? android.widget.LinearLayout ?:return@waitFor false
                    val help=row.findViewWithTag<android.view.View>(LiveCoach.badgeTag) ?:return@waitFor false
                    val a=android.graphics.Rect()
                    val b=android.graphics.Rect()
                    done.getGlobalVisibleRect(a) && help.getGlobalVisibleRect(b) &&
                        !android.graphics.Rect.intersects(a,b) && help.isClickable && b.width()>0
                }
            }
            fun hit(id:String){
                waitFor(id){find(id)?.isEnabled==true}
                ui{check(requireNotNull(find(id)).performClick())}
            }
            ui{
                val ledger=ShotPlan(cam,CameraSwitches(cam,page))
                ledger.clearArchive()
                ledger.annotate(0,"Bench test","North entrance")
                ledger.mark(0)
                ledger.newShot()
                check(ledger.history().getString(0).contains("North entrance") && ledger.note(0).isEmpty())
                ledger.clearArchive()
                check(ledger.history().length()==0)
            }
            // A saved camera 31 recipe has eight fields. Its custom dials and bypass flags must survive.
            prefs.edit().putString("profile31","true|NATURAL|true|2|true|false|true|10,20,30,40,50,60,70,80").apply()
            val inherited=Picture31.read(app,page)
            check(!inherited.follow && !inherited.has(1) && inherited.values.last()==80 && !inherited.budget)
            inherited.save(app,page)
            check(Picture31.read(app,page)==inherited)
            prefs.edit().remove("profile31").apply()
            val u=source28(test,app)
            prefs.edit().putString("source",u.toString()).putString("report",TakeCheck28.inspect(app,u).display()).apply()
            waitFor("Main camera"){cam.hasWindowFocus() && find("is17_pill")?.isShown==true}
            for(n in listOf(0,5,11,23,53)){
                val box53=ui{Capture53.show(cam,page,number=n)}
                snap("Controls53-"+n+"-")
                ui{box53.dismiss()}
                test.waitForIdleSync()
            }
            SystemClock.sleep(950)
            ui{check(requireNotNull(find("is17_pill")).performLongClick())}
            waitFor("Video shortcut"){find("is17_key_detail28")?.isShown==true}
            snap("Island")
            hit("is17_key_picture31")
            waitFor("Picture looks"){find("p31_NATURAL")?.isShown==true}
            headerCheck("p31_close")
            hit("p31_studio")
            val offset=Studio41.labels.lastIndex*20
            val sid=offset+1
            val prev41=Studio41.on(app,page,sid)
            hit("p31_switch"+sid)
            check(Studio41.on(app,page,sid)!=prev41)
            hit("p31_switch"+sid)
            snap("Studio"+(41+Studio41.labels.lastIndex))
            check(Studio41.on(app,page,sid)==prev41)
            val audit=File(app.filesDir,"evidence28").also{it.mkdirs()}
            val report45=File(audit,"controls"+suffix+".txt")
            report45.writeText("Main / "+suffix+" / Studio switch round trips\n")
            for(s in Studio41.labels.indices){
                hit("p31_section"+s)
                check(find("p31_switch"+(20*s+1))!=null)
                if(s!=5)snap("Studio"+(41+s))
                for(i in 1..20){
                    val no=s*20+i
                    if(no in listOf(106,111,116,120)){
                        ui {
                            val v=requireNotNull(find("p31_switch"+no))
                            v.requestRectangleOnScreen(android.graphics.Rect(0,0,v.width,v.height),true)
                        }
                        SystemClock.sleep(250);snap("Indoor"+no)
                    }
                    val before=Studio41.on(app,page,no)
                    val tag="p31_switch"+no
                    hit(tag)
                    check(Studio41.on(app,page,no)!=before){"No change for "+tag}
                    check(prefs.getBoolean("switch"+no,before)!=before)
                    hit(tag)
                    check(Studio41.on(app,page,no)==before){"Second press failed for "+tag}
                    check(prefs.getBoolean("switch"+no,!before)==before)
                    report45.appendText(no.toString()+"  "+Studio41.labels[s][i-1]+"   "+before+" -> "+(!before)+" -> "+before+"\n")
                }
            }
            val saved=Setup45.encode(app)
            val main45=page.name
            check((1..120).all{saved.getJSONObject(main45).has("switch"+it)})
            val keep=prefs.getBoolean("switch100",false)
            prefs.edit().putBoolean("switch100",!keep).apply()
            Setup45.apply45(app,org.json.JSONObject(saved.toString()))
            check(prefs.getBoolean("switch100",!keep)==keep)
            check(prefs.getString("source",null)==u.toString())
            check(DevelopUgandaCameraPage.entries.size==5)
            for(c in DevelopUgandaCameraPage.entries)check(saved.has(c.name))
            report45.appendText("120 switches restored. Five profile records validated. Source link retained.\n")
            hit("p31_tab0")
            hit("p31_SAMSUNG")
            check(Picture31.read(app,page).look==Look31.SAMSUNG)
            hit("p31_stage5")
            check(!Picture31.read(app,page).has(5))
            hit("p31_stage5")
            for(look in Look31.values()){
                hit("p31_"+look.name)
                val applied=Picture31.read(app,page)
                check(applied.look==look && applied.values==look.settings)
            }
            hit("p31_WINDOW")
            hit("p31_follow40")
            check(Picture31.read(app,page).follow && Picture31.read(app,page).look==Look31.WINDOW)
            hit("p31_SAMSUNG")
            snap("Looks31")
            ui {
                val v=requireNotNull(find("p31_dial0"))
                v.requestRectangleOnScreen(android.graphics.Rect(0,0,v.width,v.height),true)
            }
            snap("Dials31")
            hit("p31_dial0")
            check(Picture31.read(app,page).values.first()==Look31.SAMSUNG.settings.first()+1)
            hit("p31_SAMSUNG")
            hit("p31_tab1")
            hit("p31_peak")
            hit("p31_zones")
            hit("p31_shade")
            SystemClock.sleep(1300)
            snap("Scopes31")
            hit("p31_tab2")
            snap("Capture31")
            ui {
                val v=requireNotNull(find("p31_ACTION"))
                v.requestRectangleOnScreen(android.graphics.Rect(0,0,v.width,v.height),true)
            }
            snap("Motion31")
            hit("p31_tab4")
            hit("p31_level40")
            val island=IslandOptions(WorkflowSetup.prefs(app),page)
            check(island.on("level40"))
            hit("p31_pace40")
            check(island.index("pattern40",4)==1)
            hit("p31_restore40")
            check(!island.on("level40") && island.index("pattern40",4)==0)
            for(k in listOf("ticker40","wave40","guide40","eco40")){
                val before=island.on(k)
                hit("p31_"+k)
                check(island.on(k)!=before)
                hit("p31_"+k)
            }
            snap("Field40")
            ui{
                val v=requireNotNull(find("p31_shots40"))
                v.requestRectangleOnScreen(android.graphics.Rect(0,0,v.width,v.height),true)
            }
            snap("Tools40")
            hit("p31_all40")
            val setups=WorkflowSetup.prefs(app)
            for((section,ids) in listOf("Scene" to listOf(1,2,3,10),"Tracking" to listOf(4,5,6,7),"Capture" to listOf(8,9,11,12))){
                click("directory_"+section)
                for(n in ids){
                    click("directory_edit_$n")
                    waitFor("Check available for tool $n"){find("tools.check.$n")?.isEnabled==true}
                    click("tools.verified.$n")
                    check(setups.getBoolean("tools.verified.$n",false))
                    if(n==6){
                        click("tools.precise.6")
                        check(setups.getBoolean("tools.precise.6",false))
                        snap("Recognition40")
                    }
                    click("tools.defaults.$n")
                    check(!setups.contains("tools.verified.$n") && !setups.contains("tools.precise.$n"))
                    close("tools.check.$n")
                }
            }
            close("directory_Scene")
            waitFor("Field controls restored"){find("p31_shots40")?.isEnabled==true}
            hit("p31_shots40")
            waitFor("Shot notes editor"){find("plan_note")!=null}
            snap("Shots40")
            close("plan_note")
            hit("p31_tab3")
            snap("Output31")
            run {
                hit("p31_export")
                val deadline=SystemClock.elapsedRealtime()+120000L
                while(!prefs.contains("copy31") && SystemClock.elapsedRealtime()<deadline)SystemClock.sleep(250)
                check(prefs.contains("copy31")){"Picture copy not saved"}
                val saved=Uri.parse(prefs.getString("copy31",null)!!)
                check(TakeCheck28.inspect(app,saved).count==48)
                hit("p31_tab3")
                snap("Review40")
                hit("p31_playback40")
                fun abTime()=(find("ab40_clock") as? android.widget.TextView)?.text?.toString().orEmpty()
                fun abPoint()=(find("ab40_seek") as? android.widget.SeekBar)?.progress ?: -1
                waitFor("Original video ready"){abTime().startsWith("A") && find("ab40_seek")?.isEnabled==true}
                headerCheck("ab40_close")
                hit("ab40_next")
                waitFor("Original at one second"){abPoint() in 4670..5330}
                hit("ab40_b")
                waitFor("Enhanced copy, same time"){abTime().startsWith("B") && abPoint() in 4670..5330}
                hit("ab40_loop")
                hit("ab40_speed")
                hit("ab40_sound")
                waitFor("Playback controls applied"){
                    listOf("loop","sound","speed").all{find("ab40_"+it)?.isSelected==true}
                }
                hit("ab40_sound")
                snap("Playback40")
                hit("ab40_play")
                waitFor("Playing the enhanced clip"){abTime().startsWith("B") && abPoint() > 5400}
                hit("ab40_play")
                hit("ab40_a")
                waitFor("Return to original"){abTime().startsWith("A") && find("ab40_seek")?.isEnabled==true}
                hit("ab40_close")
                waitFor("Return to Review"){find("ab40_video")==null && find("p31_playback40")!=null}
            }
            hit("p31_close")
            waitFor("Camera restored"){cam.hasWindowFocus() && find("is17_pill")?.isShown==true}
            ui{check(requireNotNull(find("is17_pill")).performLongClick())}
            waitFor("Detail after Picture"){find("is17_key_detail28")?.isShown==true}
            hit("is17_key_detail28")
            waitFor("Capture controls"){find("d28_master")?.isShown==true}
            headerCheck("d28_close")
            snap("Capture")
            hit("d28_master");check(!Detail28.read(app,page).enabled)
            hit("d28_restore");check(Detail28.read(app,page)==Detail28())
            hit("d28_colour29")
            hit("d28_balance");check(!Colour29.read(app,page).enabled)
            hit("d28_defaults29");check(Colour29.read(app,page)==Colour29())
            hit("d28_fresh");check(!Colour29.read(app,page).refresh)
            check(Colour29.read(app,DevelopUgandaCameraPage.INTERVIEW).refresh)
            hit("d28_fresh")
            hit("d28_strength55");check(Colour29.read(app,page).strength==55)
            hit("d28_defaults29")
            snap("Colour")
            hit("d28_page4")
            waitFor("Meter and range"){find("d28_read")?.isShown==true && find("d28_resolution")!=null}
            snap("Meter")
            hit("d28_page1");hit("d28_Interior")
            check(Detail28.read(app,page).light==76 && Detail28.read(app,DevelopUgandaCameraPage.INTERVIEW).light!=76)
            snap("Finish")
            hit("d28_page2")
            waitFor("Review"){find("d28_render")?.isShown==true}
            if(!fold){
                hit("d28_render")
                val until=SystemClock.elapsedRealtime()+100000
                while(prefs.getString("copy",null)==null && SystemClock.elapsedRealtime()<until)SystemClock.sleep(300)
                val saved=Uri.parse(requireNotNull(prefs.getString("copy",null)){"Copy not saved"})
                check(TakeCheck28.inspect(app,saved).count==48)
                hit("d28_copy")
            }
            SystemClock.sleep(900);snap("Review")
            hit("d28_close")
            waitFor("Back to camera"){cam.hasWindowFocus() && find("d28_close")==null}
        }finally{finish(cam);prefs.edit().clear().apply()}
    }
}
