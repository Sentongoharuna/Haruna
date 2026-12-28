package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.*
import android.view.View
import android.graphics.Bitmap
import androidx.camera.view.PreviewView

internal fun mainProof101(t:Instrumentation,app:Context,ui:(()->Unit)->Unit,wait:(Int,String,()->Boolean)->Unit,shot:(String)->Unit){
    val a=t.startActivitySync(Intent(app,DevelopUgandaAllProCameraActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as DevelopUgandaAllProCameraActivity
    try{
        wait(45,"Main streaming"){
            a.mainVision101()!=null && a.studioPreview().previewStreamState.value==PreviewView.StreamState.STREAMING
        }
        val v=checkNotNull(a.mainVision101())
        val dock=DevelopUgandaCameraModeRoutes.all().map{"camera_tab_"+it.page.name}+listOf("camera_open_workflow","camera_tab_CINEMATIC")
        check(dock.toSet().size==7)
        wait(16,"Seven Main routes"){
            dock.all{a.window.decorView.findViewWithTag<View>(it)?.isShown==true}
        }
        wait(32,"Main detail measurement"){v.scene!=null}
        ui{check(a.window.decorView.findViewWithTag<View>("camera_open_workflow").performLongClick())}
        wait(10,"Main studio"){IconStudio973.open.get()?.window?.decorView?.findViewWithTag<View>("dock973_field")!=null}
        ui{check(IconStudio973.open.get()!!.window!!.decorView.findViewWithTag<View>("dock973_field").performClick())}
        wait(10,"Field controls"){FieldDesk9732.open.get()?.window?.decorView?.findViewWithTag<View>("fd32_main101")!=null}
        ui{check(FieldDesk9732.open.get()!!.window!!.decorView.findViewWithTag<View>("fd32_main101").performClick())}
        fun key(k:String)=ui{check(v.dialog!!.dialog.window!!.decorView.findViewWithTag<View>("main101.$k").performClick()){k}}
        wait(16,"Detail crop"){v.crop!=null}
        key("resetLens");shot("Detail101")
        key("tab1");key("mode2");shot("Focus101")
        key("mode3");key("speed4");key("glass")
        check(v.mode==3&&v.speed==4)
        key("tab2");key("hud");shot("Capture101")
        key("close")
        wait(12,"Return from settings"){a.hasWindowFocus()}
        ui{v.magnify(.52f,.46f)}
        wait(12,"Live magnifier"){v.glass?.isShown==true&&v.scene!=null}
        shot("Glass101")
        ui{v.glass!!.performClick();v.show()}
        key("tab2");key("reset");key("close")
        check(v.mode==0&&v.speed==2&&v.active&&!v.on("hud",false))
        wait(16,"Main returned"){a.hasWindowFocus()&&a.visible101()}
        ui{check(a.window.decorView.findViewWithTag<View>("q14.open")==null)}
        fun zoomKey(id:String)=ui{check(a.window.decorView.findViewWithTag<View>("range12.$id").performClick()){id}}
        ui{check(a.window.decorView.findViewWithTag<View>("camera_open_workflow").performLongClick())}
        wait(10,"Studio again"){IconStudio973.open.get()?.window?.decorView?.findViewWithTag<View>("dock973_field")!=null}
        ui{IconStudio973.open.get()!!.window!!.decorView.findViewWithTag<View>("dock973_field").performClick()}
        wait(10,"Zoom & light entry"){FieldDesk9732.open.get()?.window?.decorView?.findViewWithTag<View>("fd32_range12")!=null}
        ui{FieldDesk9732.open.get()!!.window!!.decorView.findViewWithTag<View>("fd32_range12").performClick()}
        wait(32,"Meter reading"){v.desk.fresh()!=null&&a.window.decorView.findViewWithTag<View>("range12.scale")?.isShown==true}
        zoomKey("speed")
        check(v.desk.prefs.getInt("pace",1)==2)
        shot("Zoom12")
        zoomKey("page1");shot("Light12")
        zoomKey("page2");zoomKey("iso");zoomKey("shadows")
        check(v.desk.on("iso")&&v.desk.on("shadows"))
        shot("Assist12")
        zoomKey("reset");zoomKey("done")
        check(!v.desk.on("iso")&&!v.desk.on("shadows")&&v.desk.panel==null)
        fun engine(id:String)=ui{check(a.window.decorView.findViewWithTag<View>("deck13.$id").performClick()){id}}
        ui{v.engine.open()}
        wait(10,"Record options"){a.window.decorView.findViewWithTag<View>("deck13.arm15")?.isShown==true}
        shot("Record13")
        engine("meter");check(!Main13.prefs(a).getBoolean("meter",true));engine("meter")
        engine("tab1");engine("crop");engine("crop");shot("Steady13")
        engine("tab2");engine("refresh");engine("tab3");engine("done")
        lateinit var example:android.app.Dialog
        ui{example=a.recovery13("Example take • salvaged 2 playable segments / 00:32 • 1 unfinished segment\nExample_S0003_CLEAN_SAFETY.wav.part • raw preserved • recovered copy Example_S0003_CLEAN_SAFETY.wav",true)}
        shot("Recovery13")
        ui{example.dismiss()}
        wait(12,"After recovery example"){a.hasWindowFocus()&&a.visible101()}
        ui{a.arm13(3)}
        wait(30,"Main pre-roll armed"){
            if(!a.studioRecording())android.view.inspector.WindowInspector.getGlobalWindowViews().asReversed()
                .mapNotNull{it.findViewById<android.widget.Button>(android.R.id.button1)}
                .firstOrNull{it.text.toString().equals("Use for this take",true)}?.performClick()
            a.window.decorView.findViewWithTag<View>("deck13.keep")?.isShown==true
        }
        Thread.sleep(3100)
        shot("Armed13")
        engine("keep")
        Thread.sleep(2350)
        ui{check(a.studioRecording());a.pressStudioRecord()}
        wait(40,"Main pre-roll saved"){!a.studioRecording()&&v.lastClip!=null}
        val clip=checkNotNull(v.lastClip)
        val measured=ClarityExport.info(app,clip)
        val samples=TakeCheck28.inspect(app,clip).count
        check(measured.duration>0&&samples>0)
        android.util.Log.i("Cinema94","Pre-roll saved "+measured.duration+" ms, "+samples+" frames")
        wait(25,"Main take inspected"){Main13.prefs(a).getString("check","").orEmpty().contains("video samples")}
        ui{v.engine.open()}
        engine("tab3");shot("Report13");engine("done")
        fun press14(tag:String)=ui{
            val item=checkNotNull(a.window.decorView.findViewWithTag<View>(tag)){tag}
            check(item.performClick()){tag}
        }
        fun q(id:String)=press14("q14.$id")
        fun review14()=a.window.decorView.findViewWithTag<View>("still14.review")?.isShown==true
        wait(15,"Preview after recording"){a.visible101()}
        ui{
            check(a.window.decorView.findViewWithTag<View>("q14.open")==null)
            val finder=checkNotNull(a.window.decorView.findViewWithTag<ViewfinderControls>("viewfinder_controls"))
            finder.onFocusTap(a.studioRoot().height*.5f)
        }
        wait(12,"Tools dropdown"){a.window.decorView.findViewWithTag<View>("numbered_tools_touch")?.isShown==true}
        press14("numbered_tools_touch")
        wait(12,"Main Controls in Tools"){a.window.decorView.findViewWithTag<View>("tools_main103")?.isShown==true}
        shot("Ready103")
        press14("tools_main103")
        wait(8,"Main panel"){v.quick.covers103}
        q("tab0");q("style3")
        check(v.quick.recipe()?.program==1)
        shot("Looks14")
        ui{
            val done=a.window.decorView.findViewWithTag<View>("q14.done")
            check(a.window.decorView.findViewWithTag<View>("numbered_tools_touch")?.isShown!=true)
            check(a.window.decorView.findViewWithTag<View>("q14.rail103")?.isShown==true)
            val tray=done.parent.parent as View
            val panel=tray.background as android.graphics.drawable.GradientDrawable
            val palette=Glass992.active(a)?:Crystal992()
            check(android.graphics.Color.alpha(checkNotNull(panel.color).defaultColor)==palette.opacity("panels"))
            check(android.graphics.Color.alpha(((tray.parent as View).background as android.graphics.drawable.ColorDrawable).color)==palette["shade"]*255/100)
        }
        q("tab1");shot("Capture14")
        q("tab2");wait(8,"Quick keys"){a.window.decorView.findViewWithTag<View>("q14.key0")!=null}
        shot("Quick14");q("tab3");q("density103_0");shot("Density103")
        q("density103_1");q("left");shot("Layout14");q("right");q("done")
        ui{v.quick.open()};q("coach15");q("guide1")
        wait(22,"New coach measurement"){v.field.tip(Guide15.Topic.Light).style>=0}
        shot("Coach15")
        q("hints");check(v.field.hints);q("hints");check(!v.field.hints)
        q("details");q("guide4");shot("Frame15");q("details")
        q("quality102");q("profile102_2")
        check(v.quick.recipe()?.quality?.mode==2)
        q("profile102_1");shot("Quality102")
        q("calibrate102");shot("Bench102")
        q("measure102");q("cancel102");check(!v.quality.benchmarking)
        q("routes102");shot("Routes102")
        q("health15");q("adaptive");check(!v.field.adaptive);q("adaptive");check(v.field.adaptive)
        check(v.field.report().contains("video samples"))
        shot("Health15");q("take16")
        val clock=Sync105.inspect(app,clip)
        val timing=v.field.checked()
        check(timing.contains(clock.frames.toString()+" video samples"))
        if(clock.hasSound){
            check(timing.contains("Audio start "+Timing16.offset(clock.start)))
            check(timing.contains("end "+Timing16.offset(clock.end)))
        }
        shot("Timing16");q("sync16")
        fun studio16(tag:String)=android.view.inspector.WindowInspector.getGlobalWindowViews()
            .asReversed().mapNotNull{it.findViewById<View>(android.R.id.content)?.findViewWithTag<View>("sync105.$tag")}.firstOrNull{it.isShown}
        wait(24,"Sync Studio read"){studio16("tab0")!=null}
        shot("Sync16")
        ui{check(studio16("close")!!.performClick())}
        wait(8,"Sync studio closed"){studio16("sheet")==null}
        q("back16");q("done")
        ui{v.photos.motion(clip,measured.duration/2)}
        wait(25,"Motion frame picker"){review14()}
        shot("Moment14");press14("still14.full")
        wait(10,"Motion disclosure"){
            android.view.inspector.WindowInspector.getGlobalWindowViews().asReversed()
              .mapNotNull{it.findViewById<android.widget.Button>(android.R.id.button1)}
              .firstOrNull{it.text.toString().equals("Save Motion",true)}?.performClick()==true
        }
        wait(30,"Embedded motion saved"){!v.photos.pending&&v.photos.finalCopy!=null&&!review14()}
        fun bytes15(uri:android.net.Uri)=app.contentResolver.openInputStream(uri)!!.use{it.readBytes()}
        val combined=bytes15(checkNotNull(v.photos.finalCopy))
        val video=bytes15(clip)
        check(combined.size>video.size&&combined.copyOfRange(combined.size-video.size,combined.size).contentEquals(video))
        check(String(combined,0,1024).contains("Camera:MotionPhoto"))
        android.util.Log.i("Cinema94","Motion Photo verified "+video.size+" embedded bytes")
        ui{v.quick.open()};q("tab0");q("photo")
        wait(35,"Main photo mode"){a.mainPhotoReady()&&a.hasWindowFocus()}
        // Allow the new photo session to deliver more than its first frame.
        Thread.sleep(1200)
        wait(15,"Stable photo preview"){a.mainPhotoReady()&&a.hasWindowFocus()&&!v.photos.pending}
        ui{
            check(v.quick.recipe()?.program==1&&a.photoIssue14()==null){a.mainPhotoStatus()}
            a.pressStudioRecord()
        }
        var previous15=""
        wait(90,"Three-shot merge"){
            val state=a.mainPhotoStatus()+" · originals "+a.lastMainPhotos().size+
                " · shooting "+a.photoInProgress()+" · processing "+v.photos.pending+" · review "+review14()
            if(state!=previous15){android.util.Log.i("Cinema94",state);previous15=state}
            review14()&&a.lastMainPhotos().size==3
        }
        val originals=a.lastMainPhotos()
        shot("Compare14");press14("still14.compare");press14("still14.compare")
        press14("still14.save")
        wait(30,"Separate JPEG"){!v.photos.pending&&PhotoLab.info(app,Cam19.MAIN)?.contains("enhanced copy")==true}
        check(originals.all{app.contentResolver.openInputStream(it)?.use{f->f.read()==255}==true})
        ui{v.quick.open()};q("tab0");q("again")
        wait(50,"Redevelop"){review14()}
        press14("still14.full")
        wait(60,"Full size merge"){!v.photos.pending&&v.photos.finalCopy!=null&&!review14()}
        fun bounds15(uri:android.net.Uri):List<Int>{
            val opt=android.graphics.BitmapFactory.Options().apply{inJustDecodeBounds=true}
            app.contentResolver.openInputStream(uri)!!.use{android.graphics.BitmapFactory.decodeStream(it,null,opt)}
            check(opt.outHeight>0&&opt.outWidth>0)
            return listOf(opt.outWidth,opt.outHeight).sorted()
        }
        val actual=bounds15(checkNotNull(v.photos.finalCopy))
        check(actual==bounds15(originals.first()))
        android.util.Log.i("Cinema94","Full JPEG verified "+actual)
        ui{v.quick.open()};q("off");q("done")
        check(v.quick.recipe()==null)
        val image=Bitmap.createBitmap(256,160,Bitmap.Config.ARGB_8888)
        image.eraseColor(0xff886644.toInt())
        DetailCopy101.apply(image,55,40){true}
        check(image.getPixel(13,60)==0xff886644.toInt());image.recycle()
        widgetProof103(a,ui,shot)
    }finally{ui{a.finish()}}
    val phone=t.startActivitySync(DeskWidget86.launch(app,"keypad")) as DuPhone76
    try{
        for(n in listOf(1,2,3,0)){
            ui{phone.go(n)}
            t.waitForIdleSync()
            check(!phone.isFinishing)
        }
    }finally{ui{phone.finish()}}
    val studio=t.startActivitySync(Intent(app,WidgetStudio104Activity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    try{
        t.waitForIdleSync()
        check(studio.window.decorView.findViewById<View>(R.id.deck_title)!=null)
    }finally{ui{studio.finish()}}
}
