package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.graphics.*
import android.graphics.drawable.RippleDrawable
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.View
import android.view.MotionEvent
import android.widget.TextView
import android.widget.ImageView
import android.widget.ViewFlipper
import androidx.camera.view.PreviewView

internal fun nightMotionChecks(){
    val caps=ExposureCapabilities(true,true,android.util.Range(100,3200),android.util.Range(1000L,500_000_000L),
        250_000_000L,android.util.Range(-6,6),1.0/3)
    val frame=33_333_333L
    fun planned(rate:Float?,gain:GainBudget=GainBudget.FULL)=MotionExposure.NIGHT.plan(caps,400,20_000_000L,
        frame,0.0,gain,PanSample.targetNs(rate))
    check(MotionExposure.PAN.plan(caps,221,10_000_000L,frame)==SensorSetting(442,5_000_000L,frame))
    check(MotionExposure.PAN.plan(caps,400,3_000_000L,frame)==SensorSetting(400,3_000_000L,frame))
    check(MotionExposure.PAN.plan(caps,3200,10_000_000L,frame)==SensorSetting(3200,10_000_000L,frame))
    check(planned(null)==SensorSetting(800,10_000_000,frame))
    check(planned(.2f)==SensorSetting(1280,6_250_000,frame))
    check(planned(.7f)==SensorSetting(2000,4_000_000,frame))
    check(planned(.7f,GainBudget.TWO)==planned(null))
    check(planned(Float.NaN)==planned(null))
    check(MotionExposure.NIGHT.plan(caps.copy(iso=null),200,10_000_000,frame)==null)
    check(NaturalDetail.noiseFor(intArrayOf(1,3),true,true)==1)
    check(NaturalDetail.noiseFor(intArrayOf(1,3),true,false)==3)
    check(NaturalDetail.noiseFor(intArrayOf(3),true,true)==3)
    val subject=TrackingWindow()
    val camera=Any()
    subject.remember(.5f,.6f,.04f,"A","wide",camera)
    check(!subject.due(.51f,.6f,.04f,"A","wide",camera,750L,700L,true,false))
    check(subject.due(.64f,.6f,.04f,"A","wide",camera,400L,700L,true,false))
    check(subject.due(.5f,.6f,.04f,"B","wide",camera,150L,700L,true,false))
    check(!subject.due(.5f,.6f,.04f,"A","wide",camera,460L,360L,false,true))
    check(TrackingWindow.radius(.01f)<TrackingWindow.radius(.15f))
    val street=MixedLook(shoulder=4)
    check(street.map(.50,0)==.50 && street.map(.95,1)<.95)
}

internal fun sixStyles(){
    val model=InterfaceSkin().apply {pick(InterfaceSkin.Finish.GRAPHITE);spec.put("fontScale",108).put("finderFit",true)}
    val b=Bitmap.createBitmap(220,120,Bitmap.Config.ARGB_8888)
    val c=Canvas(b)
    val pixels=IntArray(b.width*b.height)
    fun fingerprint(render:()->Unit):Int {
        b.eraseColor(Color.TRANSPARENT)
        render()
        b.getPixels(pixels,0,b.width,0,0,b.width,b.height)
        return pixels.contentHashCode()
    }
    try{
        val faces=mutableSetOf<Int>()
        val caps=mutableSetOf<Int>()
        val pilots=mutableSetOf<Int>()
        val knobs=mutableSetOf<Int>()
        for(deck in ConsoleStyle.entries){
            model.selectDeck(deck)
            model.spec.put("padStep",7).put("turn",235)
            val copy=LookFiles.parse(LookFiles.encode(model))
            check(copy.n("padStep",5,1,10)==7 && copy.n("turn",270,180,360)==235)
            check(copy.deck==deck && copy.defaultFit && copy.size==108 && copy.contrast()>=4.5)
            if(!deck.hardware)continue
            val key=StudioHardware.plate(copy,StudioHardware.Part.KEY,2f,deck.radius*2f,copy.accent)
            key.setBounds(0,0,219,112)
            key.state=intArrayOf(android.R.attr.state_enabled)
            val normal=fingerprint {key.draw(c)}
            check(faces.add(normal))
            key.state=intArrayOf(android.R.attr.state_enabled,android.R.attr.state_pressed)
            check(normal!=fingerprint{key.draw(c)})
            val head=ShutterHead(copy)
            val renders=ShutterHead.State.entries.map { state->fingerprint{head.render(c,110f,60f,50f,state,false,true)} }
            check(renders.distinct().size==renders.size && caps.add(renders.first()))
            val art=ConsoleArt(deck)
            val on=fingerprint{art.switch(c,1f,false,copy.accent)}
            check(pilots.add(on) && on!=fingerprint{art.switch(c,0f,false,copy.accent)})
            check(knobs.add(fingerprint{c.save();c.translate(60f,60f);art.dial(c,.55f,copy.accent,false);c.restore()}))
        }
        check(ConsoleStyle.entries.size==6 && knobs.size==4)
        check(WidgetDeck.entries.map{it.style}.toSet()==ConsoleStyle.entries.toSet())
        check(WidgetDeck.entries.map{it.layout}.distinct().size==6)
        check(WidgetDeck.entries.map{it.target}.distinct().size==6)
    }finally{b.recycle()}
}

internal fun consoleScreens(test:Instrumentation,app:Context,fold:Boolean)=with(GuideChecks(test,app)){
    inStudio {
        val form=if(fold)"Fold" else "Phone"
        val prefs=InterfaceSkin.storage(app)
        val old=listOf("current","undo").associateWith { prefs.getString(it,null) }
        fun shot(name:String){
            SystemClock.sleep(490L)
            android.util.Log.i("DU_Screen","Capturing "+name+" "+form)
            saveWorkflowScreenshot(test,app,"Six"+name+form)
            android.util.Log.i("DU_Screen","Saved "+name+" "+form)
        }
        try{
            size(if(fold)"1384x1536" else "1080x1920")
            if(fold){
                ParcelFileDescriptor.AutoCloseInputStream(test.uiAutomation.executeShellCommand("wm density 266")).use{it.readBytes()}
                SystemClock.sleep(500)
            }
            InterfaceSkin.install(app,InterfaceSkin().apply{selectDeck(ConsoleStyle.CERAMIC)})
            val page=DevelopUgandaCameraPage.MAIN
            // Start with the four camera launches, then exercise the lightweight layouts.
            // The emulator releases the previous display's buffers asynchronously.
            val order=ConsoleStyle.entries.sortedByDescending { it.hardware }
            for(deck in order){
                android.util.Log.i("DU_Screen","Opening "+deck.title+" "+form)
                val editor=start(DevelopUgandaGeneralHubActivity::class.java)
                try{
                    waitFor("Interface shortcut"){editor.hasWindowFocus() && (find("home_interface")?.width ?: 0)>0}
                    val before=InterfaceSkin.active(app).deck
                    var applied=false
                    ui{InterfaceStudio(editor){applied=true}.show()}
                    waitFor("All six selectors"){ConsoleStyle.entries.all{find("ui_deck_"+it.name)!=null}}
                    click("ui_deck_"+deck.name)
                    waitFor("Draft selected"){find("ui_deck_"+deck.name)?.isSelected==true}
                    check(InterfaceSkin.active(app).deck==before)
                    if(deck==ConsoleStyle.SAMPLER)shot("Picker")
                    click("ui_apply")
                    check(applied)
                    InterfaceSkin.restoreCache()
                    check(InterfaceSkin.active(app).deck==deck)
                }finally{finish(editor)}
                test.waitForIdleSync()
                SystemClock.sleep(480L)
                android.util.Log.i("DU_Screen","Home "+deck.title+" "+form)
                val home=start(DevelopUgandaGeneralHubActivity::class.java)
                try{
                    waitFor("New controls on "+deck.title){home.hasWindowFocus() && (find("home_fill")?.width ?: 0)>0 &&
                        (find("knob_detail")?.height ?: 0)>0}
                    ui{
                        val tab=requireNotNull(find("studio_section_tab") as? TextView)
                        check(tab.paintFlags and Paint.UNDERLINE_TEXT_FLAG==0)
                        val ring=tab.background as RippleDrawable
                        check((0 until ring.numberOfLayers).none{ring.getDrawable(it) is KeyPlate})
                        val mode=requireNotNull(find("home_mode_MAIN")).background as RippleDrawable
                        check((0 until mode.numberOfLayers).any{mode.getDrawable(it) is KeyPlate}==(deck!=ConsoleStyle.LINES))
                        check((find("studio_mode_grid") as CameraBank).childCount==when(deck) {
                            ConsoleStyle.MIXER->5
                            ConsoleStyle.SAMPLER,ConsoleStyle.DASH->2
                            else->if(home.resources.configuration.screenWidthDp<365 || home.resources.configuration.fontScale>1.24f)2 else 1
                        })
                    }
                    shot(deck.name)
                    // Render the RemoteViews of the applied interface, not a design sample.
                    val widget=WidgetDeck.current(app,fold)
                    check(widget.style==deck)
                    val component=android.content.ComponentName(app,widget.target)
                    check(app.packageManager.getActivityInfo(component,0).enabled)
                    val cards=FieldWidgetKind.entries.map { kind->
                        FieldWidgets.views(app,kind,android.appwidget.AppWidgetManager.INVALID_APPWIDGET_ID)
                    }
                    ui{
                        val host=android.widget.FrameLayout(home)
                        for(card in cards){
                            val view=WidgetDeck.inflate(card,host)
                            val primary=view.findViewById<View>(R.id.mode_main)
                                ?: view.findViewById<View>(R.id.still_widget_open)
                            check(primary!=null && primary.background!=null)
                        }
                        ModeFaces.setup(home,fold){}
                    }
                    waitFor("Widget controls"){find("m4_face_style")!=null}
                    click("m4_compare")
                    waitFor("Three live "+deck.title+" widgets"){
                        (1..3).all { size->
                            val root=find("m4_compare_"+size)?.findViewById<View>(R.id.mw_root) ?: return@all false
                            val flip=root.findViewById<ViewFlipper>(R.id.mw_flip)
                            val card=flip.currentView ?: return@all false
                            val art=card.findViewById<ImageView>(R.id.mw_glyph_start)?.takeIf { it.visibility==View.VISIBLE }
                                ?: card.findViewById<ImageView>(R.id.mw_glyph_end)
                            val job=root.findViewById<TextView>(R.id.mw_job)
                            root.height>0 && art?.drawable!=null && art.width>0 && art.height>0 &&
                                card.findViewById<TextView>(R.id.mw_number).text.isNotBlank() &&
                                job.text==widget.job && (job.visibility==View.VISIBLE)==(size==3)
                        }
                    }
                    shot(deck.name+"Widget")
                    close("m4_compare_3")
                    if(deck==ConsoleStyle.SAMPLER){
                        click("m4_face_style")
                        waitFor("Widget style picker"){find("m4_style_TAPE")!=null}
                        shot("WidgetPicker")
                        click("m4_style_TAPE")
                        waitFor("Independent widget style"){
                            WidgetDeck.current(app,fold)==WidgetDeck.REELS &&
                                WidgetDeck.current(app,!fold)==widget &&
                                (find("m4_face_3")?.findViewById<TextView>(R.id.mw_job))?.text==WidgetDeck.REELS.job
                        }
                        check(InterfaceSkin.active(app).deck==deck)
                        click("m4_face_style");click("m4_style_auto")
                        check(WidgetDeck.saved(app,fold)==null && WidgetDeck.current(app,fold)==widget)
                    }
                    close("m4_face_style")
                    waitFor("Home after widgets"){home.hasWindowFocus()}
                    android.util.Log.i("DU_Screen","Drag and cancel "+deck.title)
                    ui {
                        val volume=requireNotNull(find("knob_monitor"))
                        val before=MonitorLevel.get(app)
                        val store=WorkflowSetup.prefs(app)
                        val saved=store.contains(MonitorLevel.key)
                        fun gesture(cancel:Boolean){
                            val t=SystemClock.uptimeMillis()
                            var tick=0
                            fun at(action:Int,x:Float,y:Float) {
                                val event=MotionEvent.obtain(t,t+tick,action,volume.width*x,volume.height*y,0)
                                try{volume.dispatchTouchEvent(event)}finally{event.recycle()}
                                tick+=25
                            }
                            val end=if(cancel)MotionEvent.ACTION_CANCEL else MotionEvent.ACTION_UP
                            when(deck){
                                ConsoleStyle.MIXER->{at(MotionEvent.ACTION_DOWN,.5f,.25f);at(MotionEvent.ACTION_MOVE,.5f,.7f);at(end,.5f,.7f)}
                                ConsoleStyle.DASH->{at(MotionEvent.ACTION_DOWN,.82f,.41f);at(MotionEvent.ACTION_MOVE,.5f,.10f);at(end,.5f,.10f)}
                                ConsoleStyle.SAMPLER->{at(MotionEvent.ACTION_DOWN,.12f,.5f);at(end,.12f,.5f)}
                                else->{at(MotionEvent.ACTION_DOWN,.85f,.5f);at(MotionEvent.ACTION_MOVE,.38f,.5f);at(end,.38f,.5f)}
                            }
                        }
                        try{
                            gesture(true);check(MonitorLevel.get(app)==before)
                            gesture(false);check(MonitorLevel.get(app)<before)
                        }finally{
                            if(saved)MonitorLevel.set(app,before) else store.edit().remove(MonitorLevel.key).apply()
                            (find("clarity_rack") as ClarityRack).sync()
                        }
                    }
                    val original=FinderPlan.read(app,page).full
                    android.util.Log.i("DU_Screen","Switch fit "+deck.title)
                    click("home_fill")
                    check(FinderPlan.read(app,page).full!=original)
                    click("home_fill")
                    check(FinderPlan.read(app,page).full==original)
                    click("knob_detail");click("rack_plus");close("rack_value")
                    android.util.Log.i("DU_Screen","Adjust volume "+deck.title)
                    if(!fold){
                        click("knob_monitor")
                        click("rack_jump_50")
                        shot(deck.name+"Adjust")
                        close("rack_value")
                    }
                }finally{finish(home)}
                if(!fold && deck.hardware){
                    val cam=start(DevelopUgandaAllProCameraActivity::class.java){
                        putExtras(ModeManager.intent(app,page,ShootMode.PRO_VIDEO))
                    } as DevelopUgandaCameraActivity
                    try{
                        waitFor("Camera "+deck.title){cam.hasWindowFocus() && cam.exposureControl.fresh!=null &&
                            (find("gi4_professional_record_tally")?.width ?: 0)>0}
                        // Use the visible control and the resulting sensor/UI state as
                        // barriers. A streaming camera need not have an idle queue.
                        fun press(tag:String) {
                            waitFor(tag){find(tag)?.let{it.isEnabled && it.isShown}==true}
                            ui{ check(requireNotNull(find(tag)).performClick()) }
                        }
                        shot(deck.name+"Cam")
                        ui{cam.openStudioAudio()}
                        press("quick_headphones")
                        waitFor("WAV control on "+deck.title){find("quick_slider") is PhotoDial && (find("quick_slider")?.width ?: 0)>0}
                        val oldLevel=MonitorLevel.get(app)
                        val hadLevel=WorkflowSetup.prefs(app).contains(MonitorLevel.key)
                        try {
                            press("quick_step_-1")
                            check(MonitorLevel.get(app)==oldLevel-1)
                            shot(deck.name+"Volume")
                            press("quick_step_1")
                            check(MonitorLevel.get(app)==oldLevel)
                        }finally{
                            if(hadLevel)MonitorLevel.set(app,oldLevel)
                            else WorkflowSetup.prefs(app).edit().remove(MonitorLevel.key).apply()
                        }
                        press("quick_done")
                        waitFor("Headphone panel closed"){find("quick_slider")?.isShown!=true}
                        if(deck==ConsoleStyle.DASH){
                            press("m4_controls");press("d5_open")
                            waitFor("Night shutter available"){find("d5_NIGHT")?.isEnabled==true && cam.exposureControl.held}
                            val e=cam.exposureControl
                            press("d5_PAN")
                            waitFor("Pan applied"){e.motion==MotionExposure.PAN && e.fresh?.manual==true && find("d5_PAN")?.isSelected==true}
                            shot("Pan")
                            press("d5_NIGHT")
                            waitFor("Night motion applied"){e.motion==MotionExposure.NIGHT && e.fresh?.manual==true &&
                                find("d5_NIGHT")?.isSelected==true}
                            shot("Night")
                            press("detail_motion_reset")
                            waitFor("Night motion cleared"){e.motion==MotionExposure.BALANCED}
                            close("d5_readings");close("finder_fit")
                        }
                    }finally{finish(cam)}
                }
                test.waitForIdleSync()
                System.gc()
                SystemClock.sleep(720L)
            }
        }finally{
            prefs.edit().apply{old.forEach{(k,v)->putString(k,v)}}.commit()
            InterfaceSkin.restoreCache()
        }
    }
}
