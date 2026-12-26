package com.sentongoharuna.pulse

import android.app.*
import android.content.*
import android.graphics.Bitmap
import android.os.SystemClock
import android.view.*
import android.widget.*
import java.io.File

internal fun proveGlass16(t:Instrumentation,app:Context,launchOnly:Boolean=false,denied:Boolean=false){
    fun ui(fn:()->Unit){
        var fault:Throwable?=null
        t.runOnMainSync{try{fn()}catch(x:Throwable){fault=x}}
        fault?.let{throw it}
    }
    fun shot(name:String){
        Thread.sleep(1000)
        val image=checkNotNull(t.uiAutomation.takeScreenshot())
        try{
            File(app.filesDir,"$name-16.png").outputStream().use{check(image.compress(Bitmap.CompressFormat.PNG,100,it))}
        }finally{image.recycle()}
    }
    fun waitFor(label:String,fn:()->Boolean){
        val until=SystemClock.elapsedRealtime()+35000
        while(SystemClock.elapsedRealtime()<until){
            var ok=false
            ui{ok=fn()}
            if(ok)return
            Thread.sleep(250)
        }
        error("Timeout waiting for $label")
    }
    fun View.click(id:String){check(checkNotNull(findViewWithTag<View>(id)){id}.performClick()){id}}
    // Render just the view background, away from glyphs and edges, over an
    // empty bitmap. Even a light black or white wash would leave a nonzero alpha.
    fun verifyFill(v:View,expected:Int=0){
        val d=checkNotNull(v.background)
        check(v.width>0 && v.height>0)
        val b=Bitmap.createBitmap(v.width,v.height,Bitmap.Config.ARGB_8888)
        try{
            d.draw(android.graphics.Canvas(b))
            val y=v.height/2
            val actual=android.graphics.Color.alpha(b.getPixel(v.width/8,y))
            check(kotlin.math.abs(actual-expected)<=1){"Unexpected alpha $actual on ${v.tag}, expected $expected"}
        }finally{b.recycle()}
    }
    fun editor()=checkNotNull(LensGlass16.editor?.window?.decorView)
    fun stage(v:View,label:String):Boolean{
        if(v.tag=="studio_section_tab" && v is TextView && v.text.toString().equals(label,true))return v.performClick()
        if(v is ViewGroup)for(i in 0 until v.childCount)if(stage(v.getChildAt(i),label))return true
        return false
    }
    if(launchOnly){
        val monitor=t.addMonitor(DevelopUgandaAllProCameraActivity::class.java.name,null,false)
        var launched:Activity?=null
        try{
            val intent=requireNotNull(app.packageManager.getLaunchIntentForPackage(app.packageName))
            check(intent.hasCategory(Intent.CATEGORY_LAUNCHER))
            val start=SystemClock.elapsedRealtime()
            app.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
            val camera=t.waitForMonitorWithTimeout(monitor,25000) as DevelopUgandaAllProCameraActivity
            launched=camera
            waitFor("Main preview through launcher"){
                camera.window.decorView.findViewWithTag<View>("camera_open_workflow")?.isShown==true &&
                    camera.studioPreview().previewStreamState.value==androidx.camera.view.PreviewView.StreamState.STREAMING
            }
            val delay=SystemClock.elapsedRealtime()-start
            File(app.filesDir,"launch20.txt").appendText("launcher to streaming $delay ms\n")
            // Prove the undimmed new-install state before exercising the preserved Original profile.
            if(Glass992.current(camera)["preset"]==0){
                repeat(5){
                    Thread.sleep(260)
                    ui{
                        val finder=camera.studioPreview()
                        check((finder.foreground as? android.graphics.drawable.ColorDrawable)?.alpha==0)
                        check(LensGlass16.mix(camera).let{it.clear==85&&it.shade==10&&it.blur==8})
                    }
                }
                shot("CrystalMain")
                ui{
                    ThemeStudio992(camera).show()
                    val w=checkNotNull(ThemeStudio992.open.get()?.window).decorView
                    w.click("crystal.look9")
                    w.click("crystal.apply")
                }
                waitFor("Original appearance"){Glass992.active(camera)==null&&LensGlass16.mix(camera)==GlassMix16()}
                check(Glass992.prefs(app).edit().commit())
            }
            shot("Main")
            repeat(18){
                Thread.sleep(350)
                ui{
                    val tint=camera.studioPreview().foreground as android.graphics.drawable.ColorDrawable
                    check(tint.alpha==51){"Main shade changed"}
                    check(LensGlass16.mix(camera)==GlassMix16())
                    check(camera.window.decorView.findViewWithTag<View>("camera_open_workflow")?.isShown==true)
                }
            }
            shot("MainLater")
            fun studio()=checkNotNull(IconStudio973.open.get()?.window).decorView
            fun enter(){
                val v=checkNotNull(camera.window.decorView.findViewWithTag<View>("camera_open_workflow"))
                check(v.performLongClick())
            }
            val saved=IconDock973.load(camera).encode()
            ui{
                check(camera.report973().contains("streaming"))
                enter()
            }
            shot("Icons973")
            ui{studio().click("dock973_health")}
            shot("Recovery973")
            ui{checkNotNull(IconStudio973.recovery.get()).dismiss()}
            ui{
                for(i in 0..6)studio().click("dock973_icon$i")
                studio().click("dock973_icon0")
                studio().click("dock973_page1")
            }
            shot("Spectrum973")
            ui{studio().click("dock973_page3")}
            shot("Presets973")
            ui{
                studio().click("dock973_preset3")
                studio().click("dock973_apply")
                check(IconDock973.load(camera).encode()==IconLook973.preset(3).encode())
            }
            shot("Golden973")
            ui{
                check((camera.studioPreview().foreground as android.graphics.drawable.ColorDrawable).alpha==51)
                enter()
                studio().click("dock973_page3")
                studio().click("dock973_preset0")
                studio().click("dock973_cancel")
                check(IconDock973.load(camera).encode()==IconLook973.preset(3).encode())
                IconDock973.prefs(camera).edit().putString("current",saved).apply()
                IconDock973.forHost(camera)?.let{it.look=IconLook973.decode(saved);it.redraw()}
            }
            Thread.sleep(650)
            ui{
                val icon=camera.packageManager.getApplicationIcon(camera.packageName)
                check(icon is android.graphics.drawable.AdaptiveIconDrawable)
                val b=Bitmap.createBitmap(512,512,Bitmap.Config.ARGB_8888)
                icon.setBounds(0,0,512,512)
                icon.draw(android.graphics.Canvas(b))
                check(android.graphics.Color.blue(b.getPixel(256,220))>android.graphics.Color.red(b.getPixel(256,220)))
                File(app.filesDir,"Logo-16.png").outputStream().use{check(b.compress(Bitmap.CompressFormat.PNG,100,it))}
                b.recycle()
                check(Atlas953.purpose(camera).contains("•"))
            }
            ui{
                val button=checkNotNull(camera.window.decorView.findViewWithTag<View>(Beacon95.tag))
                check(button.isShown && button.performClick())
                camera.window.decorView.click("coach994.dashboard")
            }
            shot("Coach")
            ui{
                val panel=checkNotNull(CoachPanel95.current.get()?.window).decorView
                panel.click("coach95.tab1")
            }
            shot("Readings")
            var originalBrightness=0f
            ui{
                originalBrightness=camera.window.attributes.screenBrightness
                Assist951.adjust(camera)
                checkNotNull(CoachPanel95.current.get()?.window).decorView.click("coach95.close")
                check(LensGlass16.mix(camera)==GlassMix16())
            }
            fun alpha()=(camera.studioPreview().foreground as android.graphics.drawable.ColorDrawable).alpha
            waitFor("Temporary coach brightness restored"){!Assist951.dimmed(camera)}
            ui{
                check(camera.window.attributes.screenBrightness==originalBrightness)
                LensGlass16.show(camera)
                editor().findViewWithTag<SeekBar>("lens16.shade").progress=75
                editor().findViewWithTag<SeekBar>("lens16.clear").progress=64
                check(alpha()==51 && LensGlass16.controlFill(camera)==0)
                check(LensGlass16.editor!!.window!!.attributes.dimAmount==.75f)
            }
            shot("DarkPanel")
            ui{
                val items=LiveCoach.items(editor())
                check(items.any{it.target?.tag=="lens16.shade" && it.detail.contains("viewfinder",true)})
            }
            ui{
                fun bounds(v:View)=android.graphics.Rect().also{check(v.getGlobalVisibleRect(it))}
                val help=bounds(editor().findViewWithTag<View>(LiveCoach.badgeTag))
                val off=bounds(editor().findViewWithTag<View>("lens16.off"))
                check(!android.graphics.Rect.intersects(help,off)){"Coach obscures the Off button"}
            }
            ui{editor().click("lens16.done")}
            waitFor("Save panel"){LensGlass16.editor==null}
            ui{check(alpha()==51 && LensGlass16.mix(camera).shade==75 && LensGlass16.controlFill(camera)==0)}
            shot("AfterPanel")
            ui{Coach87.open(camera,"Camera",false,"Which shutter at 25 fps in low light?")}
            waitFor("Coach reply"){Coach87.current.get()?.window?.decorView?.findViewWithTag<TextView>("reply953")?.text?.contains("1/50")==true}
            shot("Dialogue")
            ui{
                val ask=checkNotNull(Coach87.current.get())
                val pane=ask.window!!.decorView
                pane.findViewWithTag<EditText>("ask87").setText("And 60 fps?")
            }
            waitFor("Follow-up answer"){Coach87.current.get()?.window?.decorView?.findViewWithTag<TextView>("reply953")?.text?.contains("1/120")==true}
            ui{
                val ask=checkNotNull(Coach87.current.get())
                ask.dismiss()
            }
            ui{
                LensGlass16.show(camera)
                editor().click("lens16.tab2")
                editor().findViewWithTag<SeekBar>("lens16.finder").progress=0
                editor().findViewWithTag<SeekBar>("lens16.keys").progress=45
                check(alpha()==0 && LensGlass16.controlFill(camera)==114)
            }
            shot("Independent")
            ui{editor().click("lens16.cancel")}
            waitFor("Cancel camera"){LensGlass16.editor==null}
            ui{
                check(alpha()==51 && LensGlass16.controlFill(camera)==0)
                LensGlass16.show(camera)
                editor().click("lens16.tab2")
                editor().findViewWithTag<SeekBar>("lens16.finder").progress=12
                editor().click("lens16.done")
            }
            waitFor("Apply independent camera"){LensGlass16.editor==null}
            ui{
                check(alpha()==30 && Finder952.read(camera).dim==12 && LensGlass16.mix(camera).shade==75)
                LensGlass16.show(camera)
                editor().click("lens16.tab2")
                editor().click("lens16.reset952")
                editor().click("lens16.tab0")
                editor().findViewWithTag<SeekBar>("lens16.shade").progress=20
                editor().findViewWithTag<SeekBar>("lens16.clear").progress=99
                editor().click("lens16.default19")
                editor().click("lens16.done")
            }
            waitFor("Reset both surfaces"){LensGlass16.editor==null}
            ui{check(alpha()==51 && LensGlass16.mix(camera)==GlassMix16())}
            // Instrumentation exits straight into force-stop without a normal Activity stop.
            // Wait on the instrumentation thread for pending apply() writes before process death.
            check(LensGlass16.prefs(app).edit().commit())
            check(Session20.prefs(app).edit().commit())
        }catch(e:Throwable){shot("Error");throw e}finally{
            t.removeMonitor(monitor)
            ui{launched?.finish()}
        }
        return
    }
    val a=t.startActivitySync(Intent(app,DevelopUgandaGeneralHubActivity::class.java)
        .setAction(DevelopUgandaGeneralHubActivity.ACTION_WORKFLOW).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as DevelopUgandaGeneralHubActivity
    val root=a.window.decorView
    try{
        if(denied){
            waitFor("no permission"){LensGlass16.pane(a)?.status?.startsWith("Allow Camera")==true}
            ui{
                check(LensGlass16.pane(a)?.streaming==false)
                check(Glass992.current(a)["preset"]==0)
                check(LensGlass16.mix(a).let{it.shade==10&&it.blur==8&&it.clear==85})
            }
            return
        }
        waitFor("Workflow camera"){LensGlass16.pane(a)?.streaming==true}
        ui{
            val inherited=LensGlass16.mix(a)
            check(inherited.live && inherited.fill()==0 && inherited.clear==100)
            check(inherited.blur==0 && inherited.shade==20 && inherited.cinema)
        }
        shot("Workflow")
        fun coach()=checkNotNull(CoachPanel95.current.get()?.window).decorView
        ui{
            root.click(LiveCoach.badgeTag)
            coach().click("coach95.tab2")
            // CompoundButton toggles first. Its return value describes an OnClickListener.
            val first=checkNotNull(coach().findViewWithTag<CheckBox>("coach95.task0"))
            check(!first.isChecked)
            first.performClick()
            coach().click("coach95.tab0")
            coach().click("coach95.tab2")
            check(coach().findViewWithTag<CheckBox>("coach95.task0").isChecked)
        }
        shot("Tasks")
        ui{
            coach().click("coach95.resetStage")
            check(!coach().findViewWithTag<CheckBox>("coach95.task0").isChecked)
            coach().click("coach95.tab3")
            coach().click("coach95.local")
            check(Guidance95.level(a,"Workflow")==3)
            coach().click("coach95.inherit")
            check(Guidance95.level(a,"Workflow")==2)
        }
        shot("CoachStyle")
        ui{check(LensGlass16.pane(a)?.controlsVisible==false)}
        ui{
            coach().click("coach95.depth")
            check(Guidance95.prefs(a).getInt("depth",-1)==2)
            coach().click("coach95.depth")
            coach().click("coach95.depth")
            check(Guidance95.prefs(a).getInt("depth",-1)==1)
            check(!Session951.report(a).contains("@"))
            coach().click("coach95.tab2")
            repeat(4){coach().click("coach95.next")}
            coach().click("coach95.dest2")
            check(Guidance95.prefs(a).getInt("output",-1)==2)
        }
        shot("DeliverCoach")
        ui{
            coach().click("coach95.close")
            root.click(LiveCoach.badgeTag)
            coach().click("coach95.continue")
            check(coach().findViewWithTag<View>("coach95.dest1")!=null)
            coach().click("coach95.dest1")
            coach().click("coach95.keep")
        }
        ui{
            coach().click("coach95.close")
            check(LensGlass16.mix(a)==GlassMix16())
        }
        waitFor("Workflow visible after Coach"){LensGlass16.pane(a)?.controlsVisible==true}
        val tip=checkNotNull(root.findViewWithTag<View>("stage88"))
        val slot=checkNotNull(Cards17.slot(tip))
        ui{
            verifyFill(root.findViewWithTag<View>("wf59_live16"))
            verifyFill(root.findViewWithTag<View>("stage88"),0)
            val group=LinearLayout(a).apply{
                setBackgroundColor(android.graphics.Color.RED)
                isClickable=true
                addView(Button(a))
                addView(Button(a))
            }
            GlassSurface16.paint(group,GlassMix16(clear=1))
            check(Cards17.slot(group)==null && group.background.alpha==0)
            root.findViewWithTag<View>("studio_home_card")?.let{check(Cards17.slot(it)==null)}
        }
        fun ringPixels(view:View):Int{
            val b=Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888)
            return try{
                view.background.draw(android.graphics.Canvas(b))
                // Exclude all text and camera pixels from the stability metric.
                var hash=1
                for(x in 0 until b.width)for(y in 0..2)hash=31*hash+b.getPixel(x,y)
                hash
            }finally{b.recycle()}
        }
        var baseline=0
        ui{baseline=ringPixels(tip)}
        repeat(12){
            Thread.sleep(370)
            ui{verifyFill(tip);check(baseline==ringPixels(tip));verifyFill(root.findViewWithTag<View>("wf59_live16"))}
        }
        ui{
            // Pause the preview owner without taking down the controls.
            LensGlass16.resume(a,false)
            check(!checkNotNull(LensGlass16.pane(a)).streaming)
            verifyFill(tip)
            LensGlass16.resume(a,true)
            verifyFill(tip)
        }
        waitFor("steady after interruption"){LensGlass16.pane(a)?.streaming==true}
        ui{
            val pane=checkNotNull(LensGlass16.pane(a))
            val previous=pane.callBusy
            pane.callBusy={true};pane.sync()
            check(!pane.streaming&&pane.status.contains("call"))
            verifyFill(tip)
            pane.callBusy=previous;pane.retry()
        }
        waitFor("call release"){LensGlass16.pane(a)?.streaming==true}
        ui{LensGlass16.show(a,slot)}
        Thread.sleep(550)
        ui{
            editor().findViewWithTag<SeekBar>("cards17.width").progress=73
            editor().findViewWithTag<SeekBar>("cards17.radius").progress=19
            check(Cards17.custom(slot.id)?.radius==19)
            editor().click("lens16.undo")
            check(Cards17.custom(slot.id)?.line==73 && Cards17.custom(slot.id)?.radius==-1)
            editor().click("lens16.redo")
            check(Cards17.custom(slot.id)?.radius==19)
            val draft=checkNotNull(Session20.current).look
            val data=draft.encode()
            check(!data.contains(slot.id) && Look20.parse(data).rings.values.single().radius==19)
            check(runCatching{Look20.parse(data.dropLast(1)+",\"extra\":1}")}.isFailure)
            check(runCatching{Look20.parse(data.replace(draft.raw.look(),"0,120,85,0,0,0,100"))}.isFailure)
            editor().click("lens16.cancel")
        }
        Thread.sleep(500)
        ui{
            check(LensGlass16.mix(a).steady && Cards17.custom(slot.id)==null)
            LensGlass16.show(a,slot)
        }
        Thread.sleep(550)
        ui{
            check(editor().findViewWithTag<View>("cards17.outline").isSelected)
            editor().click("cards17.fill")
            editor().click("cards17.tone6")
            editor().click("cards17.outline")
            editor().click("cards17.tone3")
            editor().findViewWithTag<SeekBar>("cards17.amount").progress=36
            editor().click("cards17.copy")
            editor().click("cards17.default")
            check(Cards17.custom(slot.id)==null)
            editor().click("cards17.paste")
            val p=checkNotNull(Cards17.custom(slot.id))
            check(p.tone==6 && p.rim==3 && p.amount==36)
            check(Cards17.custom(Cards17.all.id)==null)
        }
        shot("Cards")
        ui{editor().click("lens16.done")}
        shot("Personal")
        ui{
            verifyFill(tip,91)
            root.click("wf59_live16")
            editor().click("lens16.default19")
            editor().click("lens16.done")
        }
        Thread.sleep(550)
        ui{
            check(LensGlass16.mix(a).steady)
            verifyFill(tip)
            check(Cards17.custom(slot.id)?.tone==6)
            root.click("wf59_live16")
            editor().click("lens16.custom19")
            editor().click("lens16.done")
        }
        Thread.sleep(550)
        fun picker()=checkNotNull(Spectrum18.editor?.window?.decorView)
        fun touchColour(u:Float,v:Float){
            val field=picker().findViewWithTag<ColourField18>("spectrum18.field")
            val time=SystemClock.uptimeMillis()
            for(action in listOf(MotionEvent.ACTION_DOWN,MotionEvent.ACTION_UP)){
                val event=MotionEvent.obtain(time,time,action,field.width*u,field.height*v,0)
                try{check(field.dispatchTouchEvent(event))}finally{event.recycle()}
            }
        }
        ui{
            verifyFill(tip,91)
            verifyFill(root.findViewWithTag<View>("wf59_live16"))
            LensGlass16.show(a,slot)
            editor().click("cards17.clear")
            editor().click("cards17.spectrum")
        }
        Thread.sleep(600)
        ui{
            val code=picker().findViewWithTag<EditText>("spectrum18.hex")
            code.setText("ABC")
            check(!picker().findViewWithTag<View>("spectrum18.apply").isEnabled)
            picker().findViewWithTag<SeekBar>("spectrum18.brightness").progress=255
            touchColour(.54f,.22f)
            check(android.graphics.Color.red(android.graphics.Color.parseColor(code.text.toString())) in 55..57)
        }
        shot("Spectrum")
        ui{
            picker().findViewWithTag<EditText>("spectrum18.hex").setText("#24EAC8")
            picker().click("spectrum18.apply")
            val style=checkNotNull(Cards17.custom(slot.id))
            check(style.rim==Rgb18.parse("24EAC8") && style.amount==0)
            editor().findViewWithTag<SeekBar>("cards17.edge").progress=100
            editor().click("cards17.weight2")
            editor().click("lens16.done")
        }
        shot("Ring")
        // A deterministic picker response. Exercise the system result path, decoding,
        // letterboxed coordinates and commit against a chart with known RGB data.
        val file=File(app.cacheDir,"camera-reports/spectrum18.png")
        file.parentFile!!.mkdirs()
        val chart=Bitmap.createBitmap(960,480,Bitmap.Config.ARGB_8888)
        val inks=listOf("#0C2646","#107C90","#35D2B4","#FFE480","#FB9952","#E45159")
        val canvas=android.graphics.Canvas(chart)
        val paint=android.graphics.Paint()
        inks.forEachIndexed{i,c->
            paint.color=android.graphics.Color.parseColor(c)
            canvas.drawRect(i*160f,0f,(i+1)*160f,480f,paint)
        }
        file.outputStream().use{check(chart.compress(Bitmap.CompressFormat.PNG,100,it))}
        chart.recycle()
        val uri=androidx.core.content.FileProvider.getUriForFile(app,app.packageName+".camera.report",file)
        val cancel=java.util.concurrent.atomic.AtomicBoolean(false)
        val cancelled=java.util.concurrent.atomic.AtomicBoolean(false)
        val mock=object:Instrumentation.ActivityMonitor(){
            override fun onStartActivity(intent:Intent):Instrumentation.ActivityResult?{
                if(intent.type!="image/*" && intent.action?.contains("PICK_IMAGES")!=true)return null
                if(cancel.get()){
                    cancelled.set(true)
                    return Instrumentation.ActivityResult(Activity.RESULT_CANCELED,null)
                }
                return Instrumentation.ActivityResult(Activity.RESULT_OK,Intent().setData(uri))
            }
        }
        t.addMonitor(mock)
        try{
            ui{
                verifyFill(tip)
                LensGlass16.show(a,slot)
                editor().click("cards17.fill")
                editor().click("cards17.picture")
            }
            waitFor("picture preview"){
                Spectrum18.editor?.window?.decorView?.findViewWithTag<View>("spectrum18.field")
                    ?.contentDescription?.startsWith("Drag on the picture")==true
            }
            ui{
                touchColour(.75f,.5f)
                check(picker().findViewWithTag<EditText>("spectrum18.hex").text.toString()=="#FB9952")
            }
            check(exact20(app,uri,.75f,.5f,2)==Rgb18.parse("FB9952"))
            ui{picker().click("spectrum18.exact")}
            Thread.sleep(500)
            shot("Picture")
            cancel.set(true)
            ui{picker().click("spectrum18.photo")}
            waitFor("cancel picker"){cancelled.get()}
            Thread.sleep(600)
            ui{
                check(picker().findViewWithTag<EditText>("spectrum18.hex").text.toString()=="#FB9952")
                picker().click("spectrum18.in")
                picker().click("spectrum18.pan")
                touchColour(.5f,.5f)
                check(picker().findViewWithTag<EditText>("spectrum18.hex").text.toString()=="#FB9952")
            }
            ui{
                picker().click("spectrum18.apply")
                val p=checkNotNull(Cards17.custom(slot.id))
                check(p.tone==Rgb18.parse("FB9952") && p.rim==Rgb18.parse("24EAC8") && p.amount==24)
                editor().click("cards17.copy")
                editor().click("cards17.default")
                editor().click("cards17.paste")
                check(Cards17.custom(slot.id)==p)
                editor().click("cards17.default")
                editor().click("lens16.done")
            }
        }finally{t.removeMonitor(mock);file.delete()}
        Thread.sleep(450)
        ui{root.click("wf59_live16")}
        Thread.sleep(450)
        ui{
            check(LensGlass16.pane(a)?.controlsVisible==false)
            check(editor().findViewWithTag<SeekBar>("lens16.clear").progress==99)
            check(editor().findViewWithTag<View>("lens16.overlay").isSelected)
        }
        ui{editor().click("lens16.default19")}
        shot("Glass")
        ui{
            verifyFill(editor().findViewWithTag<View>("lens16.card"))
            check(editor().findViewWithTag<SeekBar>("lens16.shade").progress==20)
        }
        ui{
            editor().click("lens16.compare")
            check(LensGlass16.mix(a).shade==20)
            editor().click("lens16.compare")
            editor().click("lens16.look2")
            check(LensGlass16.mix(a).shade==62)
            editor().click("lens16.tab1")
            editor().click("lens16.tone1")
            editor().click("lens16.weight2")
            editor().click("lens16.shape1")
            editor().findViewWithTag<SeekBar>("lens16.edge").progress=84
            editor().click("lens16.save")
            editor().click("lens16.reset")
            editor().click("lens16.recall")
            val look=LensGlass16.mix(a)
            check(look.accent==1 && look.weight==2 && look.edge==84 && look.shape==1 && look.shade==62)
        }
        shot("Style")
        ui{editor().click("lens16.tab2")}
        shot("Layout")
        ui{
            editor().click("lens16.size2")
            editor().click("lens16.left")
            editor().click("lens16.pause")
            check(Session20.left(a)&&Session20.paused(a)&&Session20.size(a)==2)
            editor().click("lens16.right");editor().click("lens16.size0");editor().click("lens16.pause")
        }
        ui{
            editor().click("lens16.tab0")
            editor().click("lens16.look1")
            editor().findViewWithTag<SeekBar>("lens16.clear").progress=88
            editor().findViewWithTag<SeekBar>("lens16.shade").progress=40
            editor().click("lens16.split")
            check(LensGlass16.mix(a).clear==89 && !LensGlass16.mix(a).cinema)
        }
        ui{editor().findViewWithTag<SeekBar>("lens16.blur").progress=48}
        shot("Blur")
        ui{
            editor().click("lens16.off")
            check(!LensGlass16.mix(a).live && LensGlass16.pane(a)?.streaming==false)
            editor().click("lens16.done")
        }
        shot("Original")
        ui{root.click("wf59_live16");editor().click("lens16.on");editor().click("lens16.done")}
        waitFor("restart"){LensGlass16.pane(a)?.streaming==true}
        ui{
            val saved=LensGlass16.mix(a)
            check(saved.blur==48 && saved.clear==89 && saved.shade==40 && !saved.cinema)
            root.click("wf59_live16")
            editor().click("lens16.reset")
            check(LensGlass16.mix(a)==GlassMix16())
            check(editor().findViewWithTag<View>("lens16.overlay").isSelected)
            editor().click("lens16.done")
        }
        for(name in listOf("Prepare","Shoot","Direct","Review","Deliver","Advanced")){
            ui{check(stage(root,name)){"Missing $name"}}
            shot(name)
            ui{
                val pane=checkNotNull(LensGlass16.pane(a))
                check(pane.streaming && pane.controlsVisible){"Missing controls after immediate dismissal on $name"}
            }
        }
        val targets=listOf(
            "Settings" to DevelopUgandaV275WorkflowSettingsActivity::class.java,
            "Lighting" to DevelopUgandaV277LightingExposureActivity::class.java,
            "Safety" to DevelopUgandaV276RecoveryCenterActivity::class.java,
            "RunSheet" to ProductionRunSheetActivity::class.java
        )
        for((name,type) in targets){
            val b=t.startActivitySync(Intent(app,type).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            try{
                waitFor(name){LensGlass16.pane(b)?.streaming==true && LensGlass16.pane(a)?.streaming==false}
                shot(name)
            }finally{ui{b.finish()}}
            waitFor("return from $name"){LensGlass16.pane(a)?.streaming==true}
        }
        val c=t.startActivitySync(Intent(app,Cinema94::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as Cinema94
        try{
            waitFor("single Cinematic finder"){c.rig.ready && LensGlass16.pane(a)?.streaming==false}
            ui{check(c.window.decorView.findViewWithTag<View>("cine94.overlay")?.isShown==true)}
            shot("Overlay")
            ui{
                c.window.decorView.click(LiveCoach.badgeTag)
                c.window.decorView.click("coach994.dashboard")
                coach().click("coach95.tab2")
                coach().click("coach95.suggested")
                check(Session951.job(c)==2)
                check(Session951.tasks(c,0).last().contains("transfer"))
            }
            shot("Production")
            ui{
                coach().click("coach95.close")
                Guidance95.prefs(a).edit().putInt("production",0).putBoolean("session",false).apply()
            }
            ui{verifyFill(c.window.decorView.findViewWithTag<View>("cine94.lens"),0)}
            ui{c.window.decorView.click("cine94.glass16");editor().click("lens16.reset");editor().click("lens16.done")}
        }finally{ui{c.finish()}}
    }catch(e:Throwable){shot("Error");throw e}finally{ui{a.finish()}}
}
