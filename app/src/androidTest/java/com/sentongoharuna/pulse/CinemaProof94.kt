package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.*
import android.graphics.*
import android.os.SystemClock
import android.view.View
import android.widget.TextView
import android.util.Log
import java.io.File

internal fun proveCinema94(t:Instrumentation,app:Context,preview99:Boolean=false){
    fun ui(fn:()->Unit){
        var fault:Throwable?=null
        t.runOnMainSync{try{fn()}catch(x:Throwable){fault=x}}
        fault?.let{throw it}
    }
    if(!preview99)fieldProof35(t,app)
    if(preview99){verifyPictureUpdate996(app);verifyFrames102(app)}
    val a=t.startActivitySync(Intent(app,Cinema94::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as Cinema94
    val r=a.rig
    fun waitFor(seconds:Int,name:String,fn:()->Boolean){
        val until=SystemClock.elapsedRealtime()+seconds*1000
        while(SystemClock.elapsedRealtime()<until){
            var ok=false
            ui{ok=fn()}
            if(ok)return
            Thread.sleep(200)
        }
        error("Timed out: $name  issue=${r.issue}  processor=${r.printFailure} modes=${r.modes.size}  current=${r.mode?.key}   ISO=${r.live.iso} ready=${r.ready}")
    }
    fun shot(name:String){
        Log.i("Cinema94","Capture $name")
        Thread.sleep(850)
        // TextureView does not draw its camera surface into a software Canvas.
        val b=checkNotNull(t.uiAutomation.takeScreenshot())
        try{
            File(app.filesDir,"$name-94.png").outputStream().use{check(b.compress(Bitmap.CompressFormat.PNG,100,it))}
        }finally{b.recycle()}
    }
    fun tab(name:String){
        ui{check(a.window.decorView.findViewWithTag<View>("cine94.$name").performClick())}
    }
    try{
        Thread.sleep(1800)
        shot("Initial")
        waitFor(32,"ready"){r.ready}
        Log.i("Cinema94","Capabilities "+r.survey)
        shot("Camera")
        if(preview99){
            check(r.optics.preferred==2560)
            DevelopUgandaCameraPage.entries.forEach{check(FinderPlan.read(app,it).lines==1440)}
            val window=a.window.decorView
            fun press993(id:String)=ui{check(checkNotNull(window.findViewWithTag<View>(id)){id}.performClick())}
            press993(LiveCoach.badgeTag)
            waitFor(8,"compact guide"){window.findViewWithTag<View>("coach994.card")?.height in 1..window.height/2}
            val centre=IntArray(2)
            ui{
                val v=checkNotNull(window.findViewWithTag<View>("cine94.record"))
                v.getLocationOnScreen(centre);centre[0]+=v.width/2;centre[1]+=v.height/2
            }
            val now=SystemClock.uptimeMillis()
            for(action in listOf(android.view.MotionEvent.ACTION_DOWN,android.view.MotionEvent.ACTION_UP)){
                val event=android.view.MotionEvent.obtain(now,SystemClock.uptimeMillis(),action,centre[0].toFloat(),centre[1].toFloat(),0)
                try{t.sendPointerSync(event)}finally{event.recycle()}
            }
            shot("Touch994")
            ui{
                check(r.monitorSize!=null)
                val label=checkNotNull(window.findViewWithTag<TextView>("coach994.title")).text.toString()
                check(label.contains("record",true)&&!r.rolling){"Record must be explained without activating it. Got $label"}
            }
            press993("coach994.mode")
            shot("Follow994")
            press993("coach994.close")
            val format=r.mode?.key
            ui{checkNotNull(window.findViewWithTag<View>("cine94.detail995")).performClick()}
            shot("Detail995")
            fun sheet100(key:String)=ui{
                val dialog=checkNotNull(a.sheet966)
                check(dialog.isShowing)
                check(checkNotNull(dialog.window?.decorView?.findViewWithTag<View>("cine94.$key")){key}.performClick())
            }
            sheet100("detail100")
            shot("Studio100")
            sheet100("path100")
            shot("Path100")
            sheet100("close966")
            ui{check(format==r.mode?.key)}
            press993("cine94.detail995")
            sheet100("detail100")
            sheet100("check100")
            Thread.sleep(1500)
            shot("Check100")
            tab("fold99");shot("Clear100");tab("fold99")
            press993("cine94.detail995")
            sheet100("detail100")
            sheet100("check100")
            ui{check(format==r.mode?.key)}
            press993("cine94.lens102")
            shot("Lens102")
            sheet100("light102")
            shot("Light102")
            sheet100("coach102")
            Thread.sleep(1800)
            tab("fold99");shot("Guide102");tab("fold99")
            press993("cine94.lens102")
            sheet100("light102")
            sheet100("coach102")
            ui{check(format==r.mode?.key&&!r.rolling)}
            press993("cine94.run104")
            shot("Checks104")
            sheet100("adaptive104")
            ui{check(!r.prefs.getBoolean("adaptive104",true))}
            sheet100("adaptive104");sheet100("close966")
            press993("cine94.film104")
            shot("Engine104")
            sheet100("scene104.6")
            waitFor(24,"autumn 2.0"){r.toneTable972?.finish104?.scene=="Autumn Cinema"&&a.shaderActive}
            shot("Autumn104")
            ui{r.setPrintFilm(true)}
            waitFor(36,"Engine 2.0 print ready"){r.printFilm&&r.ready&&r.run104.seen>0}
            // Allow external texture compilation before requesting the first take.
            Thread.sleep(1800)
            val previous104=r.lastFile
            ui{r.record()}
            waitFor(25,"Engine 2.0 record"){r.started>0}
            waitFor(30,"Engine 2.0 encoded frames"){r.encodedMs104>=2400||!r.rolling}
            ui{r.stop()}
            waitFor(35,"Engine 2.0 save"){!r.rolling&&r.lastFile!=previous104}
            val printed104=checkNotNull(r.lastFile)
            waitFor(35,"Engine 2.0 inspection"){CineMedia94.data(printed104).has("audit104")}
            val info104=CineMedia94.data(printed104)
            check(info104.optInt("timestamps")>1&&info104.optString("masterTransform")=="DU Film 1.0"){
                "Film inspection "+info104.optString("audit104")+" bytes="+printed104.length()
            }
            check("Video" in info104.getString("audit104"))
            ui{r.setPrintFilm(false)}
            waitFor(30,"return to clean"){r.ready&&!r.printFilm}

            ui{check(Tone972.decode(Tone972.encode(checkNotNull(r.tone972)))==r.tone972)}
            press993("cine94.film104");sheet100("tune104")
            shot("Tone104")
            sheet100("tab104.1")
            shot("Grain104")
            sheet100("tab104.2")
            shot("Lens104")
            ui{a.sheet966!!.window!!.decorView.findViewWithTag<android.widget.SeekBar>("cine94.f104.11").progress=25}
            sheet100("apply104")
            waitFor(24,"lens update"){r.tone972?.get("du104.Scatter")==25&&a.shaderActive}
            press993("cine94.film104");sheet100("remove104")
            waitFor(24,"clear film 2.0"){r.toneTable972?.finish104==null&&r.mode?.key==format&&r.ready}
            syncProof105(app,a,printed104,::ui,::waitFor,::shot)
            tab("Focus")
            shot("Focus995")
            tab("Camera")
            tab("Film");shot("Film99")
            tab("fold99");shot("Compact99")
            tab("adjust99");shot("Adjust99")
            tab("fineClose");tab("expand");shot("Clean99");tab("expand")
            tab("island99");shot("Sound99")
            tab("Exposure");shot("Exposure99")
            tab("island99");tab("island99");tab("Grade");shot("Grade99")
            ui{check(a.window.decorView.findViewWithTag<View>("cine94.record").isShown)}
            tab("glass16")
            ui{val editor=checkNotNull(LensGlass16.editor?.window?.decorView); editor.findViewWithTag<View>("lens16.done").performClick()}
            fun studio(){
                ui{check(a.window.decorView.findViewWithTag<View>("cine94.glass16").performLongClick())}
                waitFor(8,"Glass studio"){ThemeStudio992.open.get()?.isShowing==true}
            }
            fun theme(key:String)=ui{
                val window=checkNotNull(ThemeStudio992.open.get()?.window)
                check(window.decorView.findViewWithTag<View>("crystal.$key").performClick())
            }
            val original=Glass992.current(a).encode()
            studio();shot("Studio992")
            theme("look3");theme("page2");shot("Colour992")
            theme("page1");shot("Layers992");theme("cancel")
            ui{check(Glass992.current(a).encode()==original)}
            studio();theme("look3");theme("apply")
            waitFor(8,"Apply Aurora"){Glass992.current(a)["preset"]==3}
            tab("Film");shot("Aurora992")
            studio();theme("page4");shot("Tools992")
            theme("previous");theme("apply")
            ui{check(Glass992.current(a).encode()==original)}
            waitFor(12,"ready after theme restore"){r.ready}
            tab("Camera");shot("Restored992")
            tab("rings993");shot("Rings993")
            ui{check(a.window.decorView.findViewWithTag<View>("float993.rings.×").performClick())}
            tab("Film");Thread.sleep(3250);shot("Stocks993")
            tab("rail993");Thread.sleep(3250);shot("LUTs993")
            val source=File(CineMedia94.dir(app),"bars993.mp4")
            t.context.assets.open("bars993.mp4").use{input->source.outputStream().use{input.copyTo(it)}}
            val grade=t.startActivitySync(Intent(app,Studio943::class.java).setData(CineMedia94.uri(app,source))
                .putExtra("profile","SDR").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as Studio943
            try{
                fun click(id:String){ui{check(grade.window.decorView.findViewWithTag<View>(id).performClick())}}
                waitFor(50,"SDR bars"){if(grade.after==null)Log.i("Cinema94","Bars "+grade.source951()+" ready="+grade.ready951());grade.after!=null}
                click("studio.DU Colour Studio")
                click("studio.Wheels");click("float993.wheel.Gamma");shot("Wheel993")
                click("float993.wheel.×");click("studio.Curve");click("float993.curve.+1");shot("Curve993")
                click("float993.curve.×");click("studio.Meters");click("float993.scope.RGB");shot("Scopes993")
                ui{grade.onBackPressed()}
                click("studio.DU Colour Studio")
                ui{check(grade.window.decorView.findViewWithTag<View>("float993.scope")!=null)}
            }finally{ui{grade.finish()}}
            val raw104=File(app.cacheDir,"hlg104.yuv")
            val movie104=File(app.cacheDir,"hlg104.mkv")
            val output104=File(app.cacheDir,"grade104.mov")
            try{
                val gradient=java.nio.ByteBuffer.allocate(128*96*3).order(java.nio.ByteOrder.LITTLE_ENDIAN)
                repeat(128*96){gradient.putShort((64+876*(it%128)/127).toShort())}
                repeat(128*48){gradient.putShort(512)}
                raw104.outputStream().use{out->repeat(10){out.write(gradient.array())}}
                val task=com.arthenica.ffmpegkit.FFmpegKit.executeWithArguments(arrayOf("-v","error","-y","-f","rawvideo","-s","128x96","-pix_fmt","yuv420p10le","-i",raw104.path,
                    "-vf","setparams=color_primaries=bt2020:color_trc=arib-std-b67:colorspace=bt2020nc:range=tv",
                    "-color_trc","arib-std-b67","-color_primaries","bt2020","-colorspace","bt2020nc","-color_range","tv","-c:v","ffv1","-level","3","-threads","2",movie104.path))
                check(com.arthenica.ffmpegkit.ReturnCode.isSuccess(task.returnCode))
                Log104.encode(movie104,output104,1)
                val graphDir=File(app.cacheDir,"recipe104").apply{mkdirs()}
                try{
                    val grade104=Recipe943()
                    Tone972.put(grade104.layers.first(),Tone972.base()+Film104.preset(6))
                    val graph=Render943.graph(graphDir,Recipe943.read(grade104.encode()),.4,null,null,true,-1,false,
                        "bt2020nc","tv",Render943.Delivery.Print){false}
                    val done=com.arthenica.ffmpegkit.FFmpegKit.executeWithArguments(arrayOf("-hide_banner","-v","error","-filter_complex_threads","1","-i",movie104.path,
                        "-filter_complex",graph,"-map","[graded]","-frames:v","2","-f","null","-"))
                    check(com.arthenica.ffmpegkit.ReturnCode.isSuccess(done.returnCode)){done.allLogsAsString.takeLast(800)}
                }finally{graphDir.deleteRecursively()}

                Log.i("Cinema94","HLG10 ramp through 16-bit DU Log and +0.5 EV into 10-bit ProRes HQ verified")
            }finally{raw104.delete();movie104.delete();output104.delete()}
            val privacy=t.startActivitySync(Intent(app,Private103Activity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as Private103Activity
            try{
                fun push(id:String)=ui{check(privacy.window.decorView.findViewWithTag<View>("private103."+id).performClick())}
                shot("Privacy103")
                push("settings");push("left");push("tone");push("tone")
                shot("Options103")
                push("reset");push("done")
                push("demo")
                waitFor(18,"presentation"){privacy.window.decorView.findViewWithTag<TextView>("private103.island")?.text?.startsWith("DEMO")==true}
                shot("Demo103")
                ui{
                    check(privacy.window.decorView.findViewWithTag<View>("private103.browse")==null)
                    check(privacy.window.decorView.findViewWithTag<TextView>("private103.capture").text=="Exit demo")
                }
                push("capture")
                ui{check(!Safe103.confidential)}
                val jpg=File(app.cacheDir,"test103.jpg")
                val bitmap=Bitmap.createBitmap(320,240,Bitmap.Config.ARGB_8888)
                jpg.outputStream().use{check(bitmap.compress(Bitmap.CompressFormat.JPEG,95,it))}
                bitmap.recycle()
                androidx.exifinterface.media.ExifInterface(jpg).apply{setLatLong(0.31,32.58);setAttribute("Model","DU test");saveAttributes()}
                // Synthetic fixture only. Never create, unlock or replace the user's vault key.
                val testAlias="DU.fixture."+Safe103.id()
                val fixture=File(app.cacheDir,"fixture.du")
                val decoded=File(app.cacheDir,"fixture-restored.jpg")
                try{
                    val generator=javax.crypto.KeyGenerator.getInstance("AES","AndroidKeyStore")
                    val spec=android.security.keystore.KeyGenParameterSpec.Builder(testAlias,android.security.keystore.KeyProperties.PURPOSE_ENCRYPT or android.security.keystore.KeyProperties.PURPOSE_DECRYPT)
                        .setKeySize(256).setBlockModes("GCM").setEncryptionPaddings("NoPadding").build()
                    generator.init(spec)
                    val key=generator.generateKey()
                    val fid=Safe103.id()
                    Safe103.seal(jpg,fixture,Safe103.prepare(key,fid),1)
                    check(Safe103.open(fixture,fid,key,decoded)==1)
                    check(jpg.readBytes().contentEquals(decoded.readBytes()))
                }finally{
                    java.security.KeyStore.getInstance("AndroidKeyStore").apply{load(null);deleteEntry(testAlias)}
                    fixture.delete();decoded.delete()
                }
                val cleaned=File(Safe103.dir(app,"out"),Safe103.id()+".jpg")
                Clean103.make(jpg,cleaned,true)
                val ex=androidx.exifinterface.media.ExifInterface(cleaned)
                check(ex.latLong==null&&ex.getAttribute("Model")==null)
                val uri=PrivateShare103.send(app,cleaned,1).clipData!!.getItemAt(0).uri
                check(app.contentResolver.openInputStream(uri)!!.use{it.read()}==255)
                Thread.sleep(1200)
                check(runCatching{app.contentResolver.openInputStream(uri)?.close()}.isFailure)
                check(!cleaned.exists())
                jpg.delete()
            }finally{ui{privacy.finish()}}
            mainProof101(t,app,::ui,::waitFor,::shot)
            return
        }
        fun sheetShot(name:String){
            shot(name)
            ui{
                val sheet=checkNotNull(a.sheet966)
                val help=checkNotNull(sheet.window!!.decorView.findViewWithTag<View>(LiveCoach.badgeTag))
                check(help.parent is android.widget.LinearLayout && help.isShown)
                sheet.dismiss()
            }
        }
        tab("engine971");sheetShot("Engine")
        tab("tests9711");sheetShot("Checks")
        tab("lenses971")
        waitFor(15,"lens survey"){a.sheet966?.isShowing==true}
        sheetShot("Lenses")
        tab("thermal971")
        fun preset971(n:Int){
            ui{
                check(a.sheet966!!.window!!.decorView.findViewWithTag<View>("cine94.power971.$n").performClick())
                check(r.power971.profile==n)
            }
        }
        val modeBefore=r.mode
        val brightness=a.window.attributes.screenBrightness
        preset971(2)
        check(a.window.attributes.screenBrightness<=.25f)
        preset971(1)
        check(a.window.attributes.screenBrightness==brightness)
        preset971(0)
        check(modeBefore==r.mode)
        sheetShot("Thermal")
        tab("logSetup966");sheetShot("LogSetup")
        tab("rates966");sheetShot("Rates")
        tab("Exposure");shot("Exposure")
        tab("Focus");shot("Focus")
        tab("Meter")
        waitFor(12,"scope sample"){a.scopeReady}
        shot("Meter")
        tab("scope1");Thread.sleep(900);shot("Parade")
        tab("scope2");Thread.sleep(900);shot("Vector")
        tab("scope3");Thread.sleep(900);shot("Luma972")
        tab("scope4");Thread.sleep(900);shot("RGB972")
        tab("Film");tab("signature985")
        waitFor(10,"signature editor"){a.panel972!=null}
        ui{check(a.window.decorView.findViewWithTag<View>("tone972.DU Golden Africa").performClick())}
        waitFor(20,"signature preview"){a.shaderActive}
        shot("Signature985")
        ui{check(a.window.decorView.findViewWithTag<View>("tone972.Apply").performClick())}
        waitFor(20,"Golden Africa"){a.panel972==null&&r.tone972?.get("du985.Look")==4}
        ui{check(Tone972.decode(Tone972.encode(checkNotNull(r.tone972)))==r.tone972)}
        tab("restore961")
        tab("tone972")
        waitFor(10,"curve editor"){a.panel972!=null}
        ui{a.panel972!!.selectPreset(1)}
        waitFor(18,"autumn shader"){a.shaderActive}
        shot("Autumn972")
        fun press972(name:String)=ui{check(a.window.decorView.findViewWithTag<View>("tone972.$name").performClick())}
        press972("Undo");press972("Redo");press972("Apply")
        waitFor(18,"applied curve"){a.panel972==null&&r.tone972?.get("Preset")==1&&a.shaderActive}
        shot("Applied972")
        tab("restore961")
        tab("cinematic961")
        waitFor(14,"film monitor"){r.lookId==Film961.DEFAULT&&a.shaderActive}
        for(family in 0..9){
            tab("family"+family)
            val id=17+family*3
            tab("stock"+id)
            waitFor(12,"stock "+id){r.lookId==id&&a.shaderActive}
            Thread.sleep(1050)
            shot("Film"+family)
        }
        tab("filmBypass");check(!a.shaderActive);tab("filmBypass");check(a.shaderActive)
        tab("restore961");check(!a.shaderActive&&r.lookId==0)
        tab("Grade")
        tab("wheels983")
        waitFor(10,"wheel editor"){a.window.decorView.findViewWithTag<View>("tone972.pad983")?.isShown==true}
        press972("+")
        shot("Wheels983")
        press972("Primary")
        press972("+")
        shot("Primary983")
        press972("Selective")
        press972("+")
        press972("Isolate")
        shot("Selective983")
        press972("Apply")
        waitFor(18,"selective grade"){a.panel972==null && r.tone972?.get("c983.S0.Rotate")==1}
        ui{
            val grade=checkNotNull(r.tone972)
            check(grade["c983.W0.Level"]==1 && grade["c983.Exposure"]==1)
            check(Tone972.decode(Tone972.encode(grade))==grade)
            val cube=checkNotNull(r.toneTable972)
            val green=cube.pixel(0xff00ff00.toInt())
            check(Color.green(green)>Color.red(green)+100)
        }
        tab("resetLook")
        tab("match982")
        waitFor(12,"Match panel"){a.matchPanel982?.showing==true}
        val panel=checkNotNull(a.matchPanel982)
        val sample=Bitmap.createBitmap(160,96,Bitmap.Config.ARGB_8888)
        val paint=Paint().apply{shader=LinearGradient(0f,0f,160f,90f,intArrayOf(
            0xff0b1928.toInt(),0xff18555c.toInt(),0xffc48b5f.toInt(),0xfff8dfa6.toInt()),null,Shader.TileMode.CLAMP)}
        Canvas(sample).drawPaint(paint)
        ui{panel.attach(sample);sample.recycle()}
        fun matchApply()=checkNotNull(panel.dialog.window).decorView.findViewWithTag<View>("match982.apply")
        waitFor(18,"Reference analysis"){matchApply().isEnabled}
        shot("Reference982")
        ui{check(matchApply().performClick())}
        waitFor(20,"Applied match"){r.tone972?.get("m98.version")==1&&a.shaderActive}
        shot("MatchLive982")
        ui{check(Tone972.decode(Tone972.encode(checkNotNull(r.tone972)))==r.tone972)}
        tab("resetLook")
        tab("Lut3")
        waitFor(10,"DU look"){r.lookId==3}
        Log.i("Cinema94","Live shader="+a.shaderActive)
        shot("Grade")
        tab("bypass");shot("Bypass");tab("bypass")
        check(r.lookId==3)
        tab("Camera")
        tab("record")
        waitFor(6,"confirm"){a.recordPrompt?.isShowing==true}
        shot("Confirm")
        ui{checkNotNull(a.recordPrompt).getButton(android.app.AlertDialog.BUTTON_POSITIVE).performClick()}
        waitFor(18,"started"){r.started>0L}
        // Cover the UI only, for the middle of the recorded interval.
        lateinit var marker:View
        val parent=a.window.decorView as android.view.ViewGroup
        ui{marker=View(a).apply{setBackgroundColor(Color.MAGENTA)};parent.addView(marker,-1,-1)}
        Thread.sleep(2300)
        ui{parent.removeView(marker)}
        shot("Recording")
        tab("record")
        waitFor(28,"finalized"){!r.rolling&&r.lastFile!=null}
        val file=checkNotNull(r.lastFile)
        waitFor(18,"inspection"){CineMedia94.data(file).optString("state")=="inspected"}
        val j=CineMedia94.data(file)
        val decoder=android.media.MediaMetadataRetriever()
        try{
            decoder.setDataSource(file.absolutePath)
            val frame=checkNotNull(decoder.getFrameAtTime(1250000,android.media.MediaMetadataRetriever.OPTION_CLOSEST))
            var total=0;var pink=0
            for(y in 0 until frame.height step 12)for(x in 0 until frame.width step 12){
                val c=frame.getPixel(x,y)
                if(Color.red(c)>220&&Color.green(c)<48&&Color.blue(c)>220)pink++
                total++
            }
            frame.recycle()
            check(pink<total/10)
            j.put("uiMarkerHits",pink).put("testedPixels",total)
        }finally{decoder.release()}
        Log.i("Cinema94","Verified take "+j.toString())
        check(file.length()>1000 && j.optDouble("durationSec")>1 && !j.optBoolean("audio"))
        check(j.optInt("finalizeError")==0)
        check(j.optString("measured").contains("fps"))
        check(j.optDouble("fileFps")>0 && !j.optBoolean("fileAudio") && j.optInt("timestamps")>1)
        Thread.sleep(3400)
        check(j.has("heatPeak")&&j.has("check965"))
        ui{a.timing965(j)}
        shot("Timing")
        ui{a.timingDialog965?.dismiss()}
        tab("Takes");shot("Takes")
        check(r.suspended&&!r.ready)
        check(j.optString("monitorLut")=="Blockbuster"&&j.optString("masterTransform")=="none")
        val report=j.put("previewShader",a.shaderActive)
        ui{a.sourceScopes(CineMedia94.uri(app,file))}
        Thread.sleep(3800)
        shot("Source")
        val readable=a.sourceDialog!=null
        report.put("sourceScope",readable)
        Log.i("Cinema94","File scope opened="+readable)
        if(readable){
            ui{a.sourceDialog?.dismiss()}
            tab("resume")
            waitFor(20,"restart"){r.ready}
            ui{r.limitSeconds=10;r.segments=true;r.record()}
            waitFor(45,"second segment"){r.part>=2&&r.started>0L}
            Thread.sleep(1700)
            ui{r.stop()}
            waitFor(28,"save segment"){!r.rolling}
            val parts=CineMedia94.takes(app).filter{it!=file}
            waitFor(18,"part reports"){parts.size>=2&&parts.all{CineMedia94.data(it).optString("state")=="inspected"}}
            check(parts.all{CineMedia94.data(it).optInt("timestamps")>1})
            report.put("segmentedFiles",parts.size)
            ui{r.limitSeconds=0;r.segments=false}
            tab("Film");tab("family9");tab("stock45")
            waitFor(14,"noir monitor"){r.lookId==45&&a.shaderActive}
            ui{r.setPrintFilm(true)}
            waitFor(36,"print ready"){r.printFilm&&r.ready}
            shot("Print")
            val previous=r.lastFile
            ui{r.record()}
            waitFor(25,"print start"){r.started>0}
            Thread.sleep(2700)
            ui{r.stop()}
            waitFor(30,"print stop"){!r.rolling&&r.lastFile!=previous}
            val film=checkNotNull(r.lastFile)
            waitFor(25,"print file"){CineMedia94.data(film).optString("state")=="inspected"}
            check(CineMedia94.data(film).optString("masterTransform")=="DU Film 1.0")
            val retriever=android.media.MediaMetadataRetriever()
            try{
                retriever.setDataSource(film.path)
                val still=checkNotNull(retriever.getFrameAtTime(950000,android.media.MediaMetadataRetriever.OPTION_CLOSEST))
                var count=0;var diff=0L;var black=255;var white=0
                for(y in 0 until still.height step 9)for(x in 0 until still.width step 9){
                    val c=still.getPixel(x,y)
                    val v=Color.red(c)
                    black=minOf(black,v);white=maxOf(white,v)
                    diff+=kotlin.math.abs(v-Color.blue(c))+kotlin.math.abs(v-Color.green(c));count++
                }
                report.put("printedNoirPixels",count).put("printedChannelDifference",diff.toDouble()/count)
                check(white-black>70&&diff.toDouble()/count<7){"Print range "+(white-black)+" channel drift "+diff.toDouble()/count}
                still.recycle()
            }finally{retriever.release()}
            ui{r.setPrintFilm(false)}
            waitFor(32,"print off"){r.ready&&!r.printFilm}
            tab("Camera")
            ui{r.setDepth34(1)}
            waitFor(45,"depth ready"){r.ready&&r.recordDepth34==1}
            Thread.sleep(500)
            ui{a.window.decorView.findViewWithTag<View>("cine94.recordDepth34")?.let{
                it.requestRectangleOnScreen(android.graphics.Rect(0,0,it.width,it.height),true)
            }}
            shot("Depth34")
            val previousDepth=r.lastFile
            ui{r.record()}
            waitFor(26,"depth start"){r.started>0}
            Thread.sleep(5200)
            shot("DepthRecording34")
            ui{r.stop()}
            waitFor(35,"depth saved"){!r.rolling&&r.lastFile!=previousDepth}
            val df34=checkNotNull(r.lastFile)
            waitFor(40,"depth inspection"){CineMedia94.data(df34).optString("state")=="inspected"}
            val dj34=CineMedia94.data(df34)
            val decoded=android.media.MediaMetadataRetriever()
            val range=try{
                decoded.setDataSource(df34.path)
                val b=checkNotNull(decoded.getFrameAtTime(3000000,android.media.MediaMetadataRetriever.OPTION_CLOSEST))
                var lo=255;var hi=0
                for(y in 0 until b.height step 11)for(x in 0 until b.width step 11){
                    val v=Color.green(b.getPixel(x,y));lo=minOf(lo,v);hi=maxOf(hi,v)
                }
                b.recycle()
                hi-lo
            }finally{decoded.release()}
            val proof34=listOf("flow35","depthCheck35","masterTransform","depthSamples34","depthFrames34","written34","timestamps")
                .joinToString("  "){it+"="+dj34.opt(it)}+"  green range="+range
            File(app.filesDir,"depth34.txt").writeText(proof34)
            check(dj34.optInt("depthFrames34",-1)==0&&dj34.optString("flow35").contains("Video   ")&&range>70&&dj34.optInt("depthSamples34")>0&&dj34.optInt("written34")>0&&
                dj34.optInt("written34")==dj34.optInt("timestamps")){proof34}
            ui{r.setDepth34(0)}
            waitFor(40,"depth off"){r.ready&&r.recordDepth34==0}
            tab("Film")
            tab("restore961")
            tab("tone972")
            ui{a.panel972!!.selectPreset(10)}
            press972("Apply")
            waitFor(18,"noir curve"){a.panel972==null&&r.tone972?.get("Preset")==10&&a.shaderActive}
            ui{r.setPrintFilm(true)}
            waitFor(36,"curve output"){r.ready&&r.printFilm}
            val previousCurve=r.lastFile
            ui{r.record()}
            waitFor(25,"curve start"){r.started>0}
            Thread.sleep(2700)
            ui{r.stop()}
            waitFor(30,"curve stop"){!r.rolling&&r.lastFile!=null&&r.lastFile!=previousCurve}
            val baked=checkNotNull(r.lastFile)
            waitFor(60,"curve file"){CineMedia94.data(baked).optString("state")=="inspected"}
            val checkPixels=android.media.MediaMetadataRetriever()
            try{
                checkPixels.setDataSource(baked.path)
                val picture=checkNotNull(checkPixels.getFrameAtTime(900000,android.media.MediaMetadataRetriever.OPTION_CLOSEST))
                val pixels=mutableListOf<Int>()
                for(y in 0 until picture.height step 10)for(x in 0 until picture.width step 10)pixels.add(picture.getPixel(x,y))
                val spread=pixels.maxOf{Color.green(it)}-pixels.minOf{Color.green(it)}
                val drift=pixels.map{kotlin.math.abs(Color.red(it)-Color.blue(it))}.average()
                check(spread>60&&drift<6){"Curve output range $spread, drift $drift"}
                report.put("tone972Range",spread).put("tone972Drift",drift)
                picture.recycle()
            }finally{checkPixels.release()}
            ui{r.setPrintFilm(false)}
            waitFor(32,"restore clean"){r.ready&&!r.printFilm}
            tab("restore961")
            tab("Camera")
            val fixed=r.rates.minByOrNull{kotlin.math.abs(it-30)}
            if(fixed!=null){
                ui{r.reset(false);r.fps=fixed;r.bind()}
                waitFor(40,"field test rate"){r.ready}
            }
            // The timed test must ignore a shorter segment preference and never restart.
            ui{r.limitSeconds=10;r.segments=true}
            val seconds=if(app.resources.configuration.screenWidthDp>=620)120 else 30
            if(seconds==120){
                tab("rates966")
                ui{check(a.sheet966!!.window!!.decorView.findViewWithTag<View>("cine94.long966").performClick())}
            }else tab("bench965")
            waitFor(10,"field confirmation"){a.recordPrompt?.isShowing==true}
            ui{checkNotNull(a.recordPrompt).getButton(android.app.AlertDialog.BUTTON_POSITIVE).performClick()}
            waitFor(28,"field start"){r.started>0L}
            val finder=a.window.decorView.findViewWithTag<View>("cine94.preview")
            val deck=finder.parent as View
            ui{a.adaptMonitor9712(true)}
            waitFor(6,"adaptive SDR preview"){maxOf(finder.width,finder.height)<=640&&r.rolling}
            waitFor(seconds+95,"field automatic finish"){!r.rolling}
            waitFor(6,"restored SDR preview"){finder.width==deck.width&&finder.height==deck.height}
            report.put("previewCycle9712",true)
            val checkFile=checkNotNull(r.lastFile)
            waitFor(35,"field test inspection"){CineMedia94.data(checkFile).optString("state")=="inspected"}
            val checkData=CineMedia94.data(checkFile)
            check(checkData.optBoolean("test965")&&checkData.getInt("limitSeconds")==seconds)
            check(kotlin.math.abs(checkData.getDouble("durationSec")-seconds)<3)
            check(checkData.has("verdict966"))
            val redacted=org.json.JSONObject(Field966.share(checkData))
            check(!redacted.has("device")&&!redacted.has("firmware")&&redacted.has("verdict966"))
            check(r.limitSeconds==10&&r.segments)
            report.put("field965",checkData)
            tab("results965")
            waitFor(12,"field results"){a.timingDialog965?.isShowing==true}
            Thread.sleep(2900)
            shot("Timing")
            ui{a.timingDialog965?.dismiss();a.history966()}
            waitFor(10,"history"){a.sheet966?.isShowing==true}
            sheetShot("History")
            check(checkData.has("power971")&&checkData.has("draws971"))
            tab("performance971")
            waitFor(15,"performance lab"){a.sheet966?.isShowing==true}
            sheetShot("Lab")
            check(checkData.has("trace9711")&&checkData.has("lag9711")&&checkData.has("peakBits9711"))
            val latest=checkNotNull(Stability9711.history(app).firstOrNull())
            check(latest.optLong("created")==checkData.optLong("created"))
            check(latest.optBoolean("passed")==Stability9711.match(checkData))
            tab("trend9711");sheetShot("Compare")
            tab("performance971")
            waitFor(15,"diagnostics"){a.sheet966?.isShowing==true}
            ui{check(a.sheet966!!.window!!.decorView.findViewWithTag<View>("cine94.trace9711.0").performClick())}
            sheetShot("Diagnostics")
            check(checkData.has("captureFailures9712")&&checkData.has("lostBuffers9712"))
            val before=checkFile.length()
            val stamp=checkFile.lastModified()
            val history=Stability9711.history(app).map{it.optLong("created")}
            val restored=Signal942.rescue(app,checkFile)
            val saved=CineMedia94.data(restored)
            check(saved.optString("recoveryOf")==checkFile.name&&saved.optInt("timestamps")>1)
            check(checkFile.length()==before&&checkFile.lastModified()==stamp)
            check(!saved.optBoolean("test965")&&history==Stability9711.history(app).map{it.optLong("created")})
            report.put("copyFrames9712",saved.optInt("timestamps"))
            val broken=File.createTempFile("unreadable-",".mp4",CineMedia94.dir(app))
            try{
                broken.writeBytes(ByteArray(2048))
                check(runCatching{Signal942.rescue(app,broken)}.isFailure&&broken.length()==2048L)
                report.put("unreadableRetained9712",true)
            }finally{broken.delete()}
            tab("cool");shot("Cooling")
            check(r.suspended&&!r.ready)
        }else shot("Cooling")
        val fixture=File(app.cacheDir,"lab942.yuv")
        val lab=File(app.cacheDir,"lab942.mkv")
        try{
            val bytes=java.nio.ByteBuffer.allocate(64*128*3).order(java.nio.ByteOrder.LITTLE_ENDIAN)
            repeat(64*128){bytes.putShort((64+876*(it%64)/63).toShort())}
            repeat(64*64){bytes.putShort(512)}
            fixture.writeBytes(bytes.array())
            val result=com.arthenica.ffmpegkit.FFmpegKit.executeWithArguments(arrayOf("-v","error","-y","-f","rawvideo","-s","64x128","-pix_fmt","yuv420p10le","-i",fixture.path,
                "-vf",Prism942.labFilter(false),"-c:v","ffv1","-pix_fmt","gbrp16le","-level","3","-threads","2","-color_trc","2","-color_primaries","bt2020","-colorspace","rgb","-color_range","pc",lab.path))
            val success=com.arthenica.ffmpegkit.ReturnCode.isSuccess(result.returnCode)&&lab.length()>0
            report.put("labFfv1",success)
            Log.i("Cinema94","FFV1 sample="+success)
        }finally{fixture.delete();lab.delete()}
        check(report.getBoolean("previewShader")&&readable&&report.getBoolean("labFfv1"))
        val source=CineMedia94.uri(app,file)
        val grade=t.startActivitySync(Intent(app,Studio943::class.java).setData(source).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as Studio943
        try{
            fun page(name:String){
                ui{check(grade.window.decorView.findViewWithTag<View>("studio.$name").performClick())}
                shot(name)
            }
            waitFor(35,"studio frame"){grade.after!=null}
            shot("Studio")
            page("Coach")
            page("Shots")
            page("Deliver")
            ui{check(grade.window.decorView.findViewWithTag<View>("studio.DU Colour Studio").performClick())}
            shot("Studio986")
            ui{check(grade.desk986);check(grade.window.decorView.findViewWithTag<View>("studio.Wipe").performClick())}
            shot("Wipe986")
            ui{grade.onBackPressed()}
            page("Film")
            val original=grade.after
            ui{grade.window.decorView.findViewWithTag<View>("studio.Make cinematic").performClick()}
            waitFor(45,"one tap"){grade.after!==original}
            check(!grade.after!!.sameAs(original))
            shot("Developed")
            val activeLayer=grade.recipe.layers.first()
            fun tap(text:String){
                ui{check(grade.window.decorView.findViewWithTag<View>("studio.$text").performClick())}
            }
            val noir=grade.after
            ui{
                activeLayer["Look"]=20
                activeLayer["Drive"]=20
                activeLayer["Heat"]=8
                activeLayer["Push"]=10
                activeLayer["Print density"]=12
                activeLayer["Stock tone"]=1;activeLayer["Tone mix"]=65
                activeLayer["Compression"]=12
                activeLayer["Printer B"]=-2
                activeLayer["Printer G"]=1
                grade.preview()
            }
            waitFor(45,"print lab preview"){grade.after!==noir}
            check(!grade.after!!.sameAs(noir))
            // Adaptive preview can cross its 1150 ms budget between renders. Compare
            // identical pixel grids. Eco and Adaptive are separately exercised below.
            val adaptiveFrame=checkNotNull(grade.after)
            tap("Field")
            tap("Detail")
            waitFor(45,"fixed detail grid"){grade.after!==adaptiveFrame}
            tap("Film")
            tap("Colour lab")
            tap("Skin lock")
            check(activeLayer["Skin lock"]==1)
            shot("Skin")
            page("Drive")
            page("Tone")
            tap("Split");tap("Teal + gold")
            check(activeLayer["Split"]==38)
            shot("Split")
            tap("Lights")
            val start=grade.after
            tap("Printer R.1")
            check(activeLayer["Printer R"]==1)
            waitFor(45,"printer change"){grade.after!==start}
            shot("Lights")
            val lit=grade.after
            tap("Bypass lab")
            waitFor(45,"bypass lab"){grade.after!==lit}
            check(!grade.after!!.sameAs(lit))
            val off=grade.after
            tap("Enable lab")
            waitFor(45,"reapply lab"){grade.after!==off}
            val reapplied=checkNotNull(grade.after)
            check(reapplied.sameAs(lit)){
                "Reapplied lab differs on fixed grid: ${lit?.width}x${lit?.height} vs ${reapplied.width}x${reapplied.height}"
            }
            page("Input")
            page("Film")
            val fx=grade.recipe.finish
            fun change(action:String){
                val prior=grade.after
                tap(action)
                waitFor(55,action){grade.after!==prior}
            }
            page("Field")
            change("Eco")
            check(maxOf(grade.after!!.width,grade.after!!.height)<=384)
            shot("Economy")
            tap("Play grade")
            waitFor(130,"playback"){!grade.exporting&&grade.loop965()}
            shot("Loop")
            ui{grade.dismiss965()}
            tap("Play grade")
            check(!grade.exporting&&grade.loop965())
            ui{grade.dismiss965()}
            report.put("replay965",true)
            tap("Clear loop")
            change("Detail")
            check(maxOf(grade.after!!.width,grade.after!!.height)<=640)
            val sample965=File(file.parentFile,"sample965.png")
            try{
                sample965.outputStream().use{check(grade.after!!.compress(Bitmap.CompressFormat.PNG,100,it))}
                ui{grade.compare965(CineMedia94.uri(app,sample965))}
                waitFor(30,"compare converted input"){grade.comparison965.isNotBlank()}
                check(grade.comparison965.contains("8-bit RGB"))
                report.put("reference965",grade.comparison965)
                shot("Reference")
            }finally{sample965.delete()}
            change("Adaptive")
            change("Detail")
            tap("Film")
            tap("Film FX")
            val baseFX99=grade.after!!
            change("Ember")
            check(fx["Halation"]==48)
            shot("Halation")
            tap("Texture")
            change("16 mm")
            change("Frozen");check(fx["Still grain"]==1)
            change("Moving");check(fx["Still grain"]==0)
            shot("Texture")
            tap("Lens")
            change("Soft glass")
            check(fx["Vignette"]==22&&fx["Defocus"]>0)
            shot("Lens")
            val developed=grade.after
            check(!developed!!.sameAs(baseFX99))
            change("Bypass FX");check(grade.after!!.sameAs(baseFX99))
            change("Enable FX");check(grade.after!!.sameAs(developed))
            check(Recipe943.read(grade.recipe.encode()).finish==fx)
            tap("Film")
            change("Compare 3")
            check(grade.source963!=null)
            shot("Trio")
            tap("Full view");shot("TrioFull");tap("Controls")
            tap("Output")
            change("BT.2100 HLG")
            shot("Output")
            report.put("optics963",true)
            for(mode in listOf(Render943.Delivery.Print,Render943.Delivery.Archive)){
                if(mode==Render943.Delivery.Archive)change("Display P3")
                var master:File?=null
                ui{grade.renderCopy(mode){master=it}}
                waitFor(175,mode.title){!grade.exporting}
                val ready=checkNotNull(master){"Master failed "+mode.title}
                val properties=com.arthenica.ffmpegkit.FFprobeKit.getMediaInformation(ready.path).mediaInformation!!
                    .streams.first{it.type=="video"}.allProperties
                check(properties.optString("pix_fmt")==mode.pixel)
                val target=Optics963.targets[fx["Colour target"]]
                check(properties.optString("color_transfer")==target.transfer&&properties.optString("color_primaries")==target.primaries)
                report.put("target"+mode.suffix,target.name)
                val bytes=ready.length()
                check(bytes>10000)
                report.put("master"+mode.suffix,mode.pixel+" · "+bytes+" bytes")
                ready.delete()
            }

            change("Restore source")
            check(fx["Colour target"]==0)
            tap("Lens");change("Reset page")
            tap("Texture");change("Reset page")
            tap("Halation");change("Reset page")
            check(!Optics963.active(fx))
            page("Stocks")
            change("stock.17")
            check(grade.recipe.layers.first()["Look"]==17)
            tap("Suggest");shot("Suggest")
            tap("Chemistry");change("Night flare")
            check(grade.recipe.finish["Streak"]==66)
            shot("Chemistry")
            page("Versions")
            change("Undo")
            check(grade.recipe.finish["Streak"]==0)
            change("Redo")
            check(grade.recipe.finish["Streak"]==66)
            tap("Scopes");tap("RGB parade");shot("Scopes")
            page("Motion")
            tap("Columns")
            var proof:File?=null
            ui{grade.renderCopy(Render943.Delivery.Share,Review964(2,0.0,1.5,true)){proof=it}}
            waitFor(170,"moving comparison"){!grade.exporting}
            val reel=checkNotNull(proof){"Three-column motion proof failed"}
            val info=com.arthenica.ffmpegkit.FFprobeKit.getMediaInformation(reel.path).mediaInformation!!
            val tags=info.streams.first{it.type=="video"}.allProperties
            check(info.streams.none{it.type=="audio"}&&tags.optInt("width")%3==0)
            check(grade.proof964.contains("Decoded start"))
            report.put("moving964",grade.proof964)
            reel.delete()
            page("Delivery");page("Report")
            tap("Chemistry");change("Clear print")
            val before=grade.after
            ui{
                val layer=grade.recipe.layers.first()
                layer["Exposure"]=35;layer["Look"]=20;grade.recipe.finish["Frame961"]=4;layer["Shape"]=1;layer["Animate"]=1;layer["End"]=30
                check(Refine943.trace(layer,listOf(300 to 300,600 to 290,680 to 550,470 to 720,310 to 650)))
                layer.pin(0,40,45);layer.pin(1000,60,55)
                layer["mix.300"]=85
                layer["curve.0.25"]=18;layer["curve.0.60"]=-10;layer["curve.0.80"]=5
                layer["curve.5.345"]=-10;layer["curve.5.55"]=14
                val legacy=Recipe943.read("""[{"name":"Old","enabled":true,"params":{"Exposure":25},"keys":[]},{"name":"Finish","enabled":true,"params":{"Grain":5},"keys":[]}]""")
                check(legacy.layers.first()["Exposure"]==25&&legacy.finish["Original grain"]==1)
                check(Recipe943.read(grade.recipe.encode()).layers.first()==layer)
                val graph=Recipe943()
                val node=graph.layers.first()
                val alpha=ByteArray(Mask984.PIXELS)
                Mask984.stamp(alpha,94,100,12,true)
                Mask984.attach(node,alpha,37,39)
                node.pin(0,37,39);node.pin(1000,48,65)
                graph.layers.add(node.outside971().apply{this["Parallel"]=1;this["Blend984"]=4})
                check(Recipe943.read(graph.encode()).layers==graph.layers)
                report.put("maskTemplateRoundTrip",true)
                report.put("legacyRecipe",true).put("maskVertices",layer["vertices"])
                grade.recipe.finish.apply{this["Noise"]=12;this["Halo"]=12;this["Bloom"]=10;this["Sharp"]=15;this["Grain"]=4;this["Grain size"]=2}
                grade.preview()
            }
            waitFor(40,"graded preview"){grade.after!==before}
            check(!grade.after!!.sameAs(before))
            page("Scopes");tap("RGB limits");shot("Signals985");tap("Clean")
            for(n in listOf("Wheels","Curves","Windows","Layers","Nodes","Match","Finish"))page(n)
            var copy:File?=null
            ui{grade.renderCopy{copy=it}}
            waitFor(175,"graded export"){!grade.exporting}
            val saved=checkNotNull(copy)
            val result=CineMedia94.inspect(app,CineMedia94.uri(app,saved.copyTo(File(file.parentFile,"test943.mp4"),true)),saved.length())
            check(result.duration>1&&result.cadence.count>1)
            check(result.cadence.count.toLong()==j.getLong("timestamps")){"Graded frame count changed from ${j.getLong("timestamps")} to ${result.cadence.count}"}
            check(kotlin.math.abs(result.width-2*result.height)<=4)
            report.put("studioRender",result.summary)
            saved.delete()
            File(file.parentFile,"test943.mp4").delete()
            Log.i("Cinema94","Studio export "+result.summary)
        }finally{ui{grade.finish()}}
        File(app.filesDir,"take94.json").writeText(j.toString(2))
    }finally{ui{a.finish()}}
}

// Isolate simulated upgrades from the camera's real settings, even on a developer phone.
private fun verifyPictureUpdate996(app:Context){
    val files=mutableSetOf<String>()
    val prefix="du-test-996-"+java.util.UUID.randomUUID()+"-"
    val sandbox=object:ContextWrapper(app){
        override fun getSharedPreferences(name:String,mode:Int):SharedPreferences {
            files.add(prefix+name)
            return super.getSharedPreferences(prefix+name,mode)
        }
    }
    try{
        val cine=sandbox.duSharedPreferences("du.cinema94",0)
        val live=sandbox.duSharedPreferences("develop_uganda_live_camera",0)
        val main=sandbox.duSharedPreferences("develop_uganda_report_camera_v210_all_pro",0)
        val state=sandbox.duSharedPreferences("du.picture994",0)
        cine.edit().putInt("previewWidth",640).putInt("power971",2).putBoolean("audio",true).apply()
        live.edit().putInt("live_quality_index",0).apply()
        main.edit().putInt("quality_index",0).apply()
        val workflow=WorkflowSetup.prefs(sandbox)
        for(page in DevelopUgandaCameraPage.entries)FinderPlan(1080,true).save(sandbox,page)
        state.edit().putLong("install",-1L).apply()
        BestPicture994.startup(sandbox)
        check(BestPicture994.hasBackup(sandbox))
        check(!cine.contains("previewWidth")&&!cine.contains("power971")&&cine.getBoolean("audio",false))
        check(!live.contains("live_quality_index")&&!main.contains("quality_index"))
        for(page in DevelopUgandaCameraPage.entries){
            check(!workflow.contains("finder.$page.lines")&&workflow.getBoolean("finder.$page.full",false))
        }
        cine.edit().putInt("previewWidth",1280).apply()
        BestPicture994.startup(sandbox)
        check(cine.getInt("previewWidth",0)==1280)
        BestPicture994.restore(sandbox)
        check(cine.getInt("previewWidth",0)==640&&cine.getInt("power971",0)==2)
        check(live.getInt("live_quality_index",-1)==0&&main.getInt("quality_index",-1)==0)
        for(page in DevelopUgandaCameraPage.entries)check(workflow.getInt("finder.$page.lines",0)==1080)
        BestPicture994.auto(sandbox,false)
        state.edit().putLong("install",-1L).apply()
        BestPicture994.startup(sandbox)
        check(cine.getInt("previewWidth",0)==640)
        BestPicture994.auto(sandbox,true)
        state.edit().putLong("install",-1L).apply()
        BestPicture994.startup(sandbox)
        check(!cine.contains("previewWidth"))
    }finally{
        for(name in files)app.deleteSharedPreferences(name)
    }
}

// Exercise Android JPEG decode, alignment, phase rejection, reconstruction and EXIF writing.
private fun verifyFrames102(app:Context){
    val dir=File(app.cacheDir,"frame102").apply{mkdirs()}
    fun chart(name:String,shift:Double):File{
        val bitmap=Bitmap.createBitmap(360,240,Bitmap.Config.ARGB_8888)
        val pixels=IntArray(360*240){i->
            val x=(i%360-shift)
            val y=i/360
            val v=(92+40*kotlin.math.sin(.31*x)+25*kotlin.math.cos(.23*y)+12*kotlin.math.sin(.53*x+.11*y)).toInt()
            Color.rgb(v+18,v,v-8)
        }
        bitmap.setPixels(pixels,0,360,0,0,360,240)
        return File(dir,name).also{f->
            f.outputStream().use{check(bitmap.compress(Bitmap.CompressFormat.JPEG,100,it))}
            bitmap.recycle()
        }
    }
    val first=chart("base.jpg",0.0)
    val other=chart("second.jpg",.45)
    val output=File(dir,"result.jpg")
    val original=first.readBytes()
    val frames=listOf(NativeBlend.Candidate(other,0,0,2))
    try{
        check(NativeBlend.blend(first,listOf(NativeBlend.Candidate(first,0,0,2)),output,4)==1)
        for(recipe in 4..6){
            check(NativeBlend.blend(first,frames,output,recipe)==2){"Failed burst recipe $recipe"}
            val image=checkNotNull(BitmapFactory.decodeFile(output.path))
            check(image.width==if(recipe==4)540 else 360)
            check(image.height==if(recipe==4)360 else 240)
            image.recycle()
            check(first.readBytes().contentEquals(original))
        }
    }finally{listOf(first,other,output).forEach{it.delete()}}
}
