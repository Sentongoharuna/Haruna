package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.graphics.*
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.SystemClock
import android.view.inspector.WindowInspector
import android.widget.*
import android.view.View
import android.view.ViewGroup
import androidx.camera.view.PreviewView
import java.io.File

internal fun proof116(test:Instrumentation,app:Context)=with(GuideChecks(test,app)){
    fun touch117(tag:String){
        waitFor(tag){find(tag)?.isEnabled==true}
        ui{check(requireNotNull(find(tag)).performClick())}
    }
    val dir=File(app.filesDir,"proof116").apply{mkdirs()}
    fun save(name:String,image:Bitmap){
        File(dir,"$name.png").outputStream().use{check(image.compress(Bitmap.CompressFormat.PNG,100,it))}
        image.recycle()
    }
    fun shot(name:String){
        SystemClock.sleep(800)
        save(name,requireNotNull(test.uiAutomation.takeScreenshot()))
    }
    // Exercise the actual home-screen RemoteViews and restore the move log between taps.
    fun board124(name:String,tap:Int):String{
        val remote=FruitRush124.turn(app,800124,tap)
        val bitmap=Bitmap.createBitmap(800,1145,Bitmap.Config.ARGB_8888)
        val info=ui{
            val view=remote.apply(app,FrameLayout(app))
            view.measure(View.MeasureSpec.makeMeasureSpec(800,View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(1145,View.MeasureSpec.EXACTLY))
            view.layout(0,0,800,1145)
            check(view.findViewById<View>(R.id.fr124_26).hasOnClickListeners())
            view.draw(Canvas(bitmap))
            view.findViewById<View>(R.id.fruitInfo124).contentDescription.toString()
        }
        save(name,bitmap)
        return info
    }
    check(board124("Fruit",-1).contains("20 moves"))
    check(board124("Selected",26).contains("selected"))
    check(board124("Cascade",73).contains("19 moves"))
    check(board124("Timed",68).contains("19 moves"))
    check(board124("Paused",68).contains("Paused"))
    val sampleTime=System.currentTimeMillis()
    val samples=List(5){k->News103("SAMPLE 0${k+1} · Airborne · ${8000+k*450} m · ${720+k*14} km/h",
        lat=.4+k*.7,lon=32.4-k*1.3,published=sampleTime-k*60000,course=k*50.0)}
    val airFixture=Bulletin103(WorldFeeds103.AIR,samples,sampleTime,false)
    val desk=Monitor125(app,800125,listOf(airFixture))
    desk.p.edit().clear().apply()
    fun world(name:String,key:Int){
        desk.press(key)
        val remote=desk.view()
        val bitmap=Bitmap.createBitmap(720,992,Bitmap.Config.ARGB_8888)
        ui{
            val host=android.appwidget.AppWidgetHostView(app)
            val view=remote.apply(app,host)
            view.measure(View.MeasureSpec.makeMeasureSpec(720,View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(992,View.MeasureSpec.EXACTLY))
            view.layout(0,0,720,992)
            val menu=if(remote.layoutId==R.layout.panel107_1)R.id.hit126_0_2 else R.id.desk125_17
            check(view.findViewById<View>(menu).hasOnClickListeners())
            view.draw(Canvas(bitmap))
        }
        save(name,bitmap)
    }
    world("Globe",16)
    world("Sections",17)
    world("Aircraft",0)
    check(desk.section==0)
    world("Details",0)
    check(desk.selected?.n?.title==samples.first().title)
    desk.press(13)
    desk.press(12)
    check(desk.selected==null && desk.saved.size==1)
    world("SavedWorld",18)
    world("Options",19)
    desk.press(16)
    check(desk.section==Monitor125.HOME)
    if(android.os.Build.VERSION.SDK_INT>=31){
        val longer=Monitor125(app,800125,listOf(airFixture.copy(records=samples+samples.map{it.copy(title="TEST "+it.title)})))
        longer.press(8)
        val view=longer.view()
        ui{
            val rows=view.apply(app,android.appwidget.AppWidgetHostView(app)).findViewById<ListView>(R.id.scroll125)
            check(rows.count==10)
        }
        longer.choose("0|"+longer.entries(longer.feeds).last().key)
        check(longer.selected!=null)
    }
    desk.p.edit().clear().apply()
    // An intentionally synthetic stereo sample for non-silent waveform verification.
    // Never written to the user's recordings, question queue or latest Interview state.
    val check119=Sound119(8000,2)
    val random=java.util.Random(119L)
    for(i in 0 until 108){
        val data=java.nio.ByteBuffer.allocate(800*4)
        val gain=when(i){
            in 21..29,in 63..76->0.0
            in 44..47->.99
            else->.008+.43*random.nextDouble()*random.nextDouble()
        }
        repeat(800){
            val sample=(gain*32767*(random.nextDouble()*2-1)).toInt()
            data.putShort(sample.toShort());data.putShort((sample/2).toShort())
        }
        data.rewind()
        check119.read(data,2,i*100000L)
    }
    val sample119=check119.finish().section(0,10800,-42,600)
    check(sample119.gaps.size==2 && sample119.peak>.95 && sample119.left>sample119.right)
    val board119=Bitmap.createBitmap(1080,650,Bitmap.Config.ARGB_8888)
    ui{
        val c=Canvas(board119)
        c.drawColor(0xff101c2a.toInt())
        val text119=Paint(Paint.ANTI_ALIAS_FLAG).apply{typeface=Typeface.create("sans-serif-medium",0)}
        fun print119(s:String,y:Float,size:Float,color:Int){
            text119.textSize=size;text119.color=color;c.drawText(s,50f,y,text119)
        }
        print119("DU   /   INTERVIEW     +     AUDIO CHECK",68f,29f,0xff00e4bd.toInt())
        print119("Stereo test signal",145f,54f,Color.WHITE)
        print119("Synthetic PCM    /    8 kHz    /    10.8 seconds",198f,28f,0xffbbd6ec.toInt())
        c.save();c.translate(50f,240f)
        Wave119(app,sample119,-3,-42).apply{layout(0,0,980,192);draw(c)}
        c.restore()
        print119("PEAK   "+level119(sample119.peak)+" dBFS        RMS   "+level119(sample119.rms)+" dBFS",503f,36f,Color.WHITE)
        print119("L   "+level119(sample119.left)+"      R   "+level119(sample119.right)+"       /       "+sample119.gaps.size+" gaps     "+seconds119(sample119.quiet)+" quiet",556f,29f,0xffbbd6ec.toInt())
        print119("Red peaks above −3 dBFS    /    Gold below −42 dBFS RMS",610f,26f,0xffffb500.toInt())
    }
    save("Calibration",board119)
    val fixture=File(app.cacheDir,"guest116.mp4")
    test.context.assets.open("participant-check.mp4").use{data->fixture.outputStream().use{data.copyTo(it)}}
    val reader=MediaMetadataRetriever()
    reader.setDataSource(fixture.absolutePath)
    val guest=requireNotNull(reader.getFrameAtTime(0))
    reader.release()
    check(runCatching{InterviewMaster116.audit(app,Uri.fromFile(fixture),999999L,true)}.isFailure)
    val prefs=app.duSharedPreferences("interview27",0)
    val render=InterviewDirector116(prefs)
    val wide=app.resources.configuration.screenWidthDp>=650
    val width=if(wide)1768 else 1080
    val height=if(wide)2208 else 1920
    val background=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888)
    Canvas(background).apply{
        drawColor(0xff111820.toInt())
        val size=width*1.12f
        val top=(height-size)*.48f
        drawBitmap(guest,null,RectF((width-size)/2,top,(width+size)/2,top+size),Paint(Paint.FILTER_BITMAP_FLAG))
    }
    guest.recycle()
    val scaled=Bitmap.createScaledBitmap(background,width*820/height,820,true)
    val model=Motion27(app)
    val f=try{model.read(scaled,1200,Plan27())}finally{model.close()}
    check(f.active>=0){"Guest detection failed: "+f.status}
    for(i in 0..5){
        prefs.edit().putBoolean("director116",true).putInt("d116style",i).putInt("d116ink",listOf(6,0,5,1,2,4)[i])
            .putInt("d116lineInk",listOf(6,5,6,1,2,5)[i]).putInt("d116shot",i%3).apply()
        val bitmap=background.copy(Bitmap.Config.ARGB_8888,true)
        render.clear()
        render.accept(f,scaled,"",null,floatArrayOf(1f,1f,1f),false,2000)
        render.draw(Canvas(bitmap),2000,false,0,"Q1 / 3    What inspired your first flight?",2.5f)
        save(Presets116.displays[i],bitmap)
    }
    // Public test images stay in the instrumentation package. Exercise the production model and renderer.
    val tracker=Motion27(app)
    val hud=MovementHud117(prefs)
    val history=History117()
    fun scene(image:Bitmap,label:String,face:Boolean):Reading117 {
        tracker.reset()
        var current:Reading117?=null
        for(i in 0..2){
            val f=tracker.read(image,1200L+i*165,Plan27(),lab=Options117())
            current=f.movement
            if(face)requireNotNull(current?.primary){"$label · "+f.status}
            if(face)current?.people?.forEach{history.add(i*165L,it,if(i==0)"Q1   Question" else "Q1   Answer")}
        }
        val result=requireNotNull(current)
        val display=image.copy(Bitmap.Config.ARGB_8888,true)
        hud.draw(Canvas(display),result,"Keep face in view",minOf(image.width/380f,image.height/590f))
        save(label,display)
        return result
    }
    val portrait=Bitmap.createScaledBitmap(background,width*1100/height,1100,true)
    val face=scene(portrait,"Mesh",true)
    check(requireNotNull(face.primary).face.size==478)
    check(face.primary?.angles!=null)
    prefs.edit().putBoolean("m117mesh",false).apply()
    scene(portrait,"Features",true)
    val hand=test.context.assets.open("hands117.jpg").use{requireNotNull(BitmapFactory.decodeStream(it))}
    val hands=scene(hand,"Hands",false)
    check(hands.hands.any{it.dots.size==21 && it.bends.any{a->a!=null}}){"No measured hand · "+hands.handStatus}
    check(hands.primary?.slope==null){"Unreliable shoulder estimate visible through occlusion"}
    val duo=Bitmap.createBitmap(1120,866,Bitmap.Config.ARGB_8888)
    Canvas(duo).apply{
        drawColor(0xff0b1322.toInt())
        for(x in listOf(0f,560f))drawBitmap(portrait,null,RectF(x,-26f,x+560f,918f),Paint(Paint.FILTER_BITMAP_FLAG))
    }
    val both=scene(duo,"Tracks",true)
    check(both.people.size>=2 && both.people.map{it.id}.distinct().size==both.people.size)
    File(dir,"movement.txt").writeText("478 facial landmarks · "+hands.hands.size+" detected hands · "+both.people.size+" simultaneous face tracks\n"+hands.details117())
    tracker.close()
    portrait.recycle();hand.recycle();duo.recycle()
    history.save(app)
    scaled.recycle();background.recycle()
    prefs.edit().clear().putStringSet("off",setOf("Burn into video","Auto playback","Include brand panel")).commit()
    isolated{
        val cam=start(DevelopUgandaInterviewCameraActivity::class.java){
            putExtra(ModeManager.PAGE,DevelopUgandaCameraPage.INTERVIEW.name)
            putExtra(ModeManager.MODE,ShootMode.VIDEO.name)
        } as DevelopUgandaCameraActivity
        try{
            waitFor("Consent"){
                WindowInspector.getGlobalWindowViews().any{w->
                    val b=w.findViewById<Button>(android.R.id.button1)
                    b?.text.toString().equals("I have permission",true) && b.performClick()
                }
            }
            waitFor("Interview camera"){cam.readings27?.enabled==true && cam.studioPreview().previewStreamState.value==PreviewView.StreamState.STREAMING}
            val live=ui{requireNotNull(cam.readings27)}
            ui{live.show()}
            touch117("i27_directorDesk116");touch117("i27_director116")
            touch117("i27_d116profile2");check(live.director.which==3)
            touch117("i27_d116shot0");touch117("i27_d116style2")
            touch117("i27_protect116")
            check(live.director.on && live.director.style==2 && live.director.which==0 && live.director.flag("protect",false))
            shot("Settings")
            touch117("i27_page0");touch117("i27_movement117");touch117("i27_m117on")
            check(live.movementOn && live.layer117)
            shot("Tracking")
            touch117("i27_history117")
            touch117("i27_history117_0")
            waitFor("History ready"){find("i27_mode117windows")!=null}
            shot("Compare")
            touch117("i27_mode117windows");shot("Posture")
            touch117("i27_settings117")
            touch117("i27_m117keep")
            check(prefs.getBoolean("m117keep",false))
            touch117("i27_page0");touch117("i27_console119")
            for(option in listOf("audio","guide","keep"))touch117("i27_i119"+option)
            shot("Sound")
            touch117("i27_queue119");touch117("i27_set119Accountability")
            touch117("i27_next119")
            shot("Questions")
            touch117("i27_add1190")
            val script=Prompts119.parse(prefs.getString("questions47","").orEmpty())
            check(script.size==6 && script[2].contains("records"))
            touch117("i27_up119");touch117("i27_down119")
            touch117("i27_close")
            val shutter="gi4_professional_record_tally"
            waitFor("Ready"){find(shutter)?.isEnabled==true && cam.hasWindowFocus()}
            SystemClock.sleep(2200)
            touch117(shutter)
            waitFor("Recording"){live.rolling && live.recordedMs50>1900}
            check(live.strip119.guide && live.strip119.audio && live.continuous50)
            val before119=InterviewMaster116.state(app).getString("latest",null)
            touch117("q47")
            shot("Recording")
            touch117("q47");SystemClock.sleep(550)
            touch117("q47")
            waitFor("Answer clock"){live.turns47.stage119==3 && live.turns47.elapsed119(live.recordedMs50)>600}
            waitFor("Continuous clean take across 15 s"){live.recordedMs50>=16000L}
            check(InterviewMaster116.state(app).getString("latest",null)==before119)
            check(live.turns47.stage119==3)
            shot("Answer")
            touch117("q119")
            shot("Follow")
            waitFor("Select live follow-up"){
                WindowInspector.getGlobalWindowViews().any{w->
                    val list=w.findViewById<ListView>(android.R.id.list)
                    list!=null && list.childCount>0 && list.performItemClick(list.getChildAt(0),0,list.adapter.getItemId(0))
                } || WindowInspector.getGlobalWindowViews().any{w->
                    fun select(view:View):Boolean{
                        if(view is ListView && view.childCount>0)return view.performItemClick(view.getChildAt(0),0,view.adapter.getItemId(0))
                        if(view is ViewGroup)for(i in 0 until view.childCount)if(select(view.getChildAt(i)))return true
                        return false
                    }
                    select(w)
                }
            }
            touch117("q47")
            check(live.turns47.current119==Prompts119.probes(script.first()).first())
            check(live.strip119.meter.count>0)
            touch117(shutter)
            val state=InterviewMaster116.state(app)
            waitFor("Saved master"){!cam.studioRecording() && state.contains("source")}
            val uri=Uri.parse(state.getString("source",null))
            val result=InterviewMaster116.audit(app,uri,0,true)
            val deadline119=SystemClock.elapsedRealtime()+90000
            while(!state.getString("check","").orEmpty().contains("safety copy saved")){
                check(SystemClock.elapsedRealtime()<deadline119){"Safety copy: "+state.getString("check","")}
                SystemClock.sleep(250)
            }
            val copy=File(app.filesDir,"interview-safety/"+state.getString("latest",null)+".mp4")
            check(copy.exists() && copy.length()>0)
            check(InterviewMaster116.audit(app,Uri.fromFile(copy),0,true)==result)
            File(dir,"audit.txt").writeText(result+" · verified duplicate "+copy.length()+" bytes")
            ui{live.show()}
            shot("Saved")
            check(live.movementOn)
            touch117("i27_console119");touch117("i27_review119");touch117("i27_scan119")
            val limit119=SystemClock.elapsedRealtime()+120000
            while(!ui{find("i27_levels119")!=null && find("i27_response1190")!=null}){
                check(SystemClock.elapsedRealtime()<limit119){"Audio review: "+ui{(find("i27_scanStatus119") as? TextView)?.text}+" marks "+Review119.load(app,state.getString("latest","").orEmpty()).size}
                SystemClock.sleep(300)
            }
            shot("Audio")
            touch117("i27_response1190")
            check(ui{(find("i27_selectClip119") as TextView).text.toString().contains("Answer")})
            shot("Response")
            touch117("i27_play119");SystemClock.sleep(400);touch117("i27_stop119")
            val marks=Review119.load(app,state.getString("latest","").orEmpty()).single()
            check(marks.a1>marks.a0 && marks.a0>marks.q1 && marks.q1>marks.q0)
            File(dir,"sound.txt").writeText("CameraX status samples "+live.strip119.meter.count+
                " · Question "+(marks.q1-marks.q0)+" ms · Wait "+(marks.a0-marks.q1)+" ms · Answer "+(marks.a1-marks.a0)+" ms\n"+
                ui{(find("i27_levels119") as TextView).text.toString()})
            touch117("i27_back119");touch117("i27_reset119")
            check(!prefs.getBoolean("i119audio",false) && prefs.getString("questions47","").orEmpty().contains("records"))
            touch117("i27_page0");touch117("i27_directorDesk116");touch117("i27_reset116")
            check(!live.director.on)
            touch117("i27_page0");touch117("i27_review121")
            shot("Library")
            touch117("i121_latest")
            waitFor("Imported cue"){find("i121_item0")!=null}
            touch117("i121_edit")
            ui{
                (find("i121_speaker") as EditText).setText("Guest 01")
                (find("i121_tags") as EditText).setText("Budget  •  Public works")
                (find("i121_note") as EditText).setText("Verify against the project brief")
            }
            shot("Trim")
            touch117("i121_apply")
            if(ui{find("i121_star")?.isSelected==false})touch117("i121_star")
            if(ui{find("i121_toggle")?.isSelected==false})touch117("i121_toggle")
            shot("Index")
            touch117("i121_quality");shot("Coverage");touch117("i121_flag0")
            touch117("i121_play")
            waitFor("Source replay"){
                (find("i121_video") as? VideoView)?.let{it.isPlaying || it.currentPosition.toLong()>=marks.a0}==true
            }
            waitFor("Seek completed"){find("i121_started")!=null}
            touch117("i121_speed1.25");SystemClock.sleep(1200)
            shot("Replay")
            touch117("i121_stop");touch117("i121_new")
            ui{
                (find("i121_out") as SeekBar).progress=minOf(marks.a0,1600L).toInt()
                (find("i121_prompt") as EditText).setText("Opening   /   Room tone")
            }
            touch117("i121_apply");touch117("i121_toggle")
            touch117("i121_tab2");touch117("i121_up1");shot("Reel")
            touch117("i121_save")
            waitFor("Private review saved"){find("i121_save")?.isSelected==false}
            touch117("i121_tab3");touch117("i121_ordered")
            check(ui{find("i121_words")?.isSelected==false && find("i121_notes")?.isSelected==false})
            shot("Exports")
            val data121=InterviewFiles121.library(app).first().ordered()
            check(data121.size==2 && data121.first().start==0L && data121.last().marked)
            val pdf121=InterviewFiles121.export(app,data121,"pdf",true,false)
            val csv121=InterviewFiles121.export(app,data121,"csv",false,false)
            val vtt121=InterviewFiles121.export(app,data121,"vtt",true,false)
            check(!csv121.readText().contains("Guest 01") && !csv121.readText().contains("brief"))
            check(vtt121.readText().contains("Opening") && !vtt121.readText().contains("brief"))
            val share121=androidx.core.content.FileProvider.getUriForFile(app,app.packageName+".camera.report",pdf121)
            android.graphics.pdf.PdfRenderer(requireNotNull(app.contentResolver.openFileDescriptor(share121,"r"))).use{doc->
                check(doc.pageCount>0)
                doc.openPage(0).use{page->
                    val bmp=Bitmap.createBitmap(1190,1684,Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(Color.WHITE)
                    page.render(bmp,null,null,android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    save("Report",bmp)
                }
            }
            File(dir,"review.txt").writeText("Two excerpts saved and reordered. PDF "+pdf121.length()+
                " bytes, time-only CSV "+csv121.length()+" bytes, WebVTT "+vtt121.length()+" bytes")
            touch117("i121_library");touch117("i121_saved0")
            waitFor("Reopened edits"){find("i121_item1")!=null}
            touch117("i121_done")
            val kit=InterviewFiles121.export(app,data121,"zip",false,false)
            java.util.zip.ZipFile(kit).use{z->
                check(z.size()==3 && z.getEntry("Transcript.txt")==null)
                check(!z.getInputStream(z.getEntry("Edits.csv")).bufferedReader().readText().contains("Guest 01"))
            }
            val subtitles=InterviewFiles121.export(app,listOf(data121.first().copy(answer="Caption check")),"srt",true,false)
            check(subtitles.readText().contains("00:00:00,000 --> "))
            ui{live.show()}
            touch117("i27_field122")
            touch117("i121_rate60")
            shot("Safety")
            touch117("i121_inspect")
            waitFor("Media details"){find("i121_format")!=null}
            touch117("i121_verify")
            waitFor("Original and copy match"){(find("i121_hash") as? TextView)?.text?.startsWith("Original and safety copy match")==true}
            ui{
                val hash=requireNotNull(find("i121_hash"))
                hash.requestRectangleOnScreen(Rect(0,0,hash.width,hash.height),true)
            }
            shot("Integrity")
            touch117("i121_studio1")
            ui{
                for((key,value) in mapOf("title" to "Public works", "guest" to "Guest 01",
                    "location" to "Studio A   /   Unit 2","rundown" to "00:40 What was promised?\n01:30 What is the budget?",
                    "setup" to "Medium shot, light from left","pickups" to "What is the next deadline?")){
                    (find("i121_"+key) as EditText).setText(value)
                }
            }
            touch117("i121_pick");touch117("i121_check1");touch117("i121_check4")
            shot("Slate")
            touch117("i121_run");touch117("i121_start")
            shot("Rehearsal")
            touch117("i121_return");touch117("i121_studio3")
            touch117("i121_link")
            ui{(find("i121_take0") as EditText).setText("Keep the opening answer")}
            touch117("i121_rating0Select")
            shot("TakeLog")
            touch117("i121_keepSlate")
            waitFor("Saved slate"){find("i121_keepSlate")?.isSelected==false}
            touch117("i121_studio2");touch117("i121_project0")
            touch117("i121_studio3")
            check(ui{find("i121_rating0Select")?.isSelected==true && (find("i121_take0") as EditText).text.toString().contains("opening")})
            check(prefs.getString("questions47","").orEmpty().contains("records"))
            File(dir,"review.txt").appendText("\nOriginal SHA-256 matches backup, saved take rating reopened, SRT timing verified, timing-only ZIP "+kit.length()+" bytes")
            touch117("i121_done")
            // Only the generated two-colour speech fixture is used for the public example.
            val source123=File(app.filesDir,"fixture123.mp4")
            test.context.assets.open("interview124.mp4").use{input->source123.outputStream().use{input.copyTo(it)}}
            val first123=Cut121(start=1720,end=5160,prompt="Counting")
            val last123=Cut121(start=9160,end=12700,prompt="Closing")
            val book123=InterviewFiles121.open(app,Uri.fromFile(source123).toString(),emptyList())
                .copy(cuts=listOf(first123,last123),reel=listOf(last123.id,first123.id))
            InterviewFiles121.save(app,book123)
            fun until123(tag:String){
                val limit=SystemClock.elapsedRealtime()+180000
                while(!ui{find(tag)!=null}){
                    val error=ui{(find("i121_problem") as? TextView)?.text}
                    check(error==null && SystemClock.elapsedRealtime()<limit){"$tag   $error   "+ui{(find("i121_work") as? TextView)?.text}}
                    SystemClock.sleep(300)
                }
            }
            fun capture123(name:String){SystemClock.sleep(1450);shot(name)}
            ui{live.show()}
            touch117("i27_review121");touch117("i121_saved0")
            touch117("i121_speech");touch117("i121_voices");capture123("Speech")
            touch117("i121_recognize");until123("i121_recognized")
            capture123("Transcript")
            check(ui{find("i121_voice0")!=null && find("i121_voice1")!=null}){"Expected two distinct synthetic voices"}
            touch117("i121_separate");until123("i121_separateSaved")
            val automatic=InterviewFiles121.library(app).first()
            val words123=automatic.cuts.joinToString(" "){it.answer}
            check(automatic.source==book123.source && words123.split(" ").size>=3 &&
                listOf("one","two","three","four","five","interview","thank").any{it in words123}){"Speech result: $words123"}
            check(Delivery122.captions(automatic.cuts).contains("-->"))
            touch117("i121_fill");touch117("i121_save")
            waitFor("Saved filled marks"){find("i121_save")?.isSelected==false}
            val filled123=InterviewFiles121.load(app,book123.id)
            check(filled123.reel==book123.reel && filled123.cuts.any{it.answer.isNotEmpty()})
            check(filled123.cuts.map{it.speaker}==listOf("Speaker 1","Speaker 2"))
            check(filled123.cuts.all{it.timing.isNotEmpty()})
            capture123("Captioned")
            touch117("i121_tab2");touch117("i121_render");touch117("i121_subtitle2");capture123("Render")
            touch117("i121_encode");until123("i121_ready")
            capture123("Rendered")
            val reel123=InterviewReel123.list(app).first()
            val checked123=InterviewMaster116.audit(app,Uri.fromFile(reel123),6980,true)
            val access123=androidx.core.content.FileProvider.getUriForFile(app,app.packageName+".camera.report",reel123)
            val frames123=MediaMetadataRetriever()
            try{
                frames123.setDataSource(app,access123)
                val length=requireNotNull(frames123.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)).toLong()
                check(kotlin.math.abs(length-6980)<350){"Reel duration $length"}
                fun blue(t:Long):Boolean{
                    val bmp=requireNotNull(frames123.getFrameAtTime(t,MediaMetadataRetriever.OPTION_CLOSEST))
                    val rgb=bmp.getPixel(bmp.width/2,bmp.height/2)
                    var whites=0
                    var gold=0
                    for(y in bmp.height/2 until bmp.height)for(x in 0 until bmp.width step 2){
                        val pixel=bmp.getPixel(x,y)
                        if(Color.red(pixel)>195 && Color.green(pixel)>195 && Color.blue(pixel)>195)whites++
                        if(Color.red(pixel)>190 && Color.green(pixel)>130 && Color.blue(pixel)<110)gold++
                    }
                    check(whites>80 && gold>10){"Missing subtitle at $t · white $whites · gold $gold"}
                    save(if(t<3500000)"Guest" else "Host",bmp)
                    return Color.blue(rgb)>Color.red(rgb)
                }
                check(blue(800000) && !blue(4600000)){"Incorrect clip order"}
            }finally{frames123.release()}
            check(requireNotNull(AudioProof56.decode(app,access123)).peak>0.01)
            touch117("i121_gallery0");until123("i121_published")
            touch117("i121_done");touch117("i121_library");touch117("i121_videos")
            until123("i121_movie0");capture123("Highlights")
            check(reel123.length()>0)
            reel123.copyTo(File(dir,"Example.mp4"),overwrite=true)
            File(dir,"results.txt").writeText("Offline speech: $words123\n$checked123 · verified two voice labels and burned subtitles on blue then red · decoded sound · Gallery copy saved · "+reel123.length()+" bytes")
            touch117("i121_done")
        }finally{finish(cam)}
    }
}
