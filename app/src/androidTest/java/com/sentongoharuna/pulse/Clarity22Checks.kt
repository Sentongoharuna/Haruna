package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.graphics.*
import android.net.Uri
import android.os.SystemClock
import android.view.View
import java.io.File

internal fun clarity22Checks(test:Instrumentation,app:Context,fold:Boolean)=with(GuideChecks(test,app)){
    isolated {
        val suffix=if(fold)"Fold" else "Phone"
        size(if(fold)"1800x1920" else "1080x1920")
        fun snap(label:String){
            SystemClock.sleep(500)
            saveWorkflowScreenshot(test,app,"Quality22"+label+suffix)
        }
        val camera=Cam19.MAIN
        val prefs=WorkflowSetup.prefs(app)
        val prefix=Studio19.key(app,camera,"")
        val original=prefs.all.filterKeys{it.startsWith(prefix)}
        val base=start(FieldStudioActivity::class.java){putExtra("p",0)}
        try{
            waitFor("Clarity in Field Studio"){base.hasWindowFocus() && find("fs19_clarity22")?.isShown==true}
            snap("Entry")
            check(EngineIndex.routes(base).size==60)
            check(Clarity22.groups.flatten()==(81..100).toList())
            check(Clarity22.titles.distinct().size==20 && Clarity22.hints.size==20)
        }finally{finish(base)}
        val solid=Bitmap.createBitmap(96,96,Bitmap.Config.ARGB_8888)
        solid.eraseColor(Color.WHITE)
        check(ClarityPixels22.stats(solid).hi==100.0)
        solid.eraseColor(Color.BLACK)
        check(ClarityPixels22.stats(solid).lo==100.0)
        solid.eraseColor(Color.rgb(48,48,48))
        val lighter=ClarityPixels22.edit(solid,ClarityPixels22.Recipe(60,0,0,0))
        check(Color.red(lighter.getPixel(12,12))>48 && Color.red(solid.getPixel(12,12))==48)
        lighter.recycle()
        solid.setPixel(30,30,Color.rgb(54,54,54))
        val quieter=ClarityPixels22.edit(solid,ClarityPixels22.Recipe(0,0,0,90))
        check(Color.red(quieter.getPixel(30,30))<54)
        quieter.recycle();solid.recycle()
        check(ClarityPixels22.cadence(longArrayOf(0L,33333L,66666L,166666L),30).contains("1 long"))
        val profile=DevelopUgandaModeProfiles.all().first{it.page==camera}
        val cam=start(profile.destination){putExtra(ModeManager.PAGE,camera.name);putExtra(ModeManager.MODE,ShootMode.VIDEO.name)}
        val source=File(cam.cacheDir,"quality22.mp4")
        val image=File(cam.cacheDir,"quality22.jpg")
        val outputs=mutableListOf<Uri>()
        try{
            waitFor("Main preview"){cam.hasWindowFocus() && find("is17_pill")?.isShown==true}
            val island=ui{requireNotNull(cam.window.decorView.findViewWithTag<LiveIsland>("is17_layer"))}
            val engine=island.engine
            fun tap(id:String)=ui{
                check(requireNotNull(cam.window.decorView.findViewWithTag<View>(id)){id}.performClick())
            }
            fun key(id:String)=tap("engine20_"+id)
            SystemClock.sleep(2700)
            val originalLevel=CameraLayout21.level(cam)
            val oldMode=engine.mode()
            val oldRules=IslandOptions(prefs,camera)
            val startHaptic=oldRules.on("haptic")
            val hapticKey="is17."+camera.name+".haptic"
            val hadHaptic=prefs.contains(hapticKey)
            try{
                for(i in 0..2){
                    ui{CameraLayout21.choose(cam,i)}
                    tap("is17_key_picture23")
                    waitFor("Picture level "+i){find("pic23_sensor")?.isShown==true && engine.preview.isShown}
                    check(ui{engine.mode()==oldMode})
                    val count=ui{listOf("high","low","warm","motion","noise","edge","steady","hdr","focus","hold")
                        .count{cam.window.decorView.findViewWithTag<View>("pic23_dial_"+it)!=null}}
                    check(count==if(i==0)1 else 10){"Picture controls "+count}
                    snap("Dials"+i)
                    if(i==0){tap("pic23_next");tap("pic23_prev")}
                    if(i!=2)tap("live21_close")
                }
                tap("pic23_copy")
                waitFor("Copy preview knobs"){find("pic23_dial_copy89")?.isShown==true}
                val prior=Clarity22.recipe(engine).shadow
                snap("Copies")
                tap("pic23_copy89_more")
                check(Clarity22.recipe(engine).shadow==prior+1)
                tap("pic23_copy89_less")
                check(Clarity22.recipe(engine).shadow==prior)
                ui{
                    val dial=requireNotNull(cam.window.decorView.findViewWithTag<PictureDial23>("pic23_dial_copy89"))
                    val t=SystemClock.uptimeMillis()
                    fun event(action:Int,x:Float){
                        val event=android.view.MotionEvent.obtain(t,SystemClock.uptimeMillis(),action,x,30f,0)
                        try{check(dial.dispatchTouchEvent(event))}finally{event.recycle()}
                    }
                    event(0,10f);event(2,145f)
                    check(Clarity22.recipe(engine).shadow>prior)
                    event(3,145f)
                    check(Clarity22.recipe(engine).shadow==prior)
                    val args=android.os.Bundle().apply{putFloat(android.view.accessibility.AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE,42f)}
                    check(dial.performAccessibilityAction(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.id,args))
                    check(Clarity22.recipe(engine).shadow==42)
                }
                tap("pic23_tag89");check(!engine.on(89));tap("pic23_tag89")
                tap("pic23_restore")
                check(Clarity22.recipe(engine).shadow==Clarity22.presets.getValue("Natural")[0])
                tap("live21_close")
                tap("is17_key_touch23")
                tap("live21_haptic");check(oldRules.on("haptic")!=startHaptic)
                tap("live21_haptic");check(oldRules.on("haptic")==startHaptic)
                snap("Response")
                check(ui{find("live21_try")?.getTag(R.id.du_workflow_touch)!=null})
                tap("live21_close")
                tap("is17_key_adjust21");tap("live21_goWorkflow")
                snap("Path23")
                tap("live21_fast232")
                check(ui{find("pic23_camera")?.isShown==true && engine.preview.isShown})
                tap("live21_close")
                android.util.Log.i("DU_Screen","3 layouts, ten controls, copy step, drag, cancel, TalkBack, touch, path verified "+suffix)
            }finally{
                ui{island.desk.close();CameraLayout21.choose(cam,originalLevel)}
                if(hadHaptic)oldRules.choose("haptic",startHaptic) else prefs.edit().remove(hapticKey).apply()
            }
            tap("is17_key_clarity22")
            waitFor("Clarity starts on Home"){engine.visible && find("engine20_card81")?.isShown==true}
            val other=EngineIndex.on(app,Cam19.LIVE,85)
            for(stage in 0..4){
                key("stage"+stage)
                val title=EngineIndex.stages[stage]
                snap(title)
                for(i in Clarity22.groups[stage]){
                    val inherited=engine.on(i)
                    key("tag"+i)
                    check(engine.on(i)!=inherited && EngineIndex.on(app,Cam19.LIVE,85)==other)
                    key("card"+i);check(engine.n==i)
                    if(i==85)snap("Off")
                    key("restore");check(engine.on(i)==inherited)
                    if(!inherited)key("switch")
                    if(i in listOf(85,88,91,94)){
                        waitFor("Live reading "+i){engine.scope22.reading22()!=null}
                        if(i==94)key("anchor22")
                        key("hold22");snap("Card"+i);key("hold22")
                    }
                    if(i==81){key("minutes22");snap("Card81")}
                    if(i==83)key("preset22Architecture")
                    if(i==91)check(Clarity22.recipe(engine).edge==48)
                    if(i==96){key("mark22Focus");check(ui{engine.status.text.contains("Start recording")})}
                    key("home");check(engine.clarity && engine.stage==stage)
                }
            }
            test.context.assets.open("clarity-chart.mp4").use{input->source.outputStream().use{input.copyTo(it)}}
            val u=Uri.fromFile(source)
            engine.put("clip0",u.toString())
            val still=EngineMedia.frame(app,u,600,640)
            image.outputStream().use{check(still.compress(Bitmap.CompressFormat.JPEG,98,it))};still.recycle()
            engine.put("image0",Uri.fromFile(image).toString())
            val originalBytes=image.readBytes()
            fun runTool(i:Int,keyName:String,expect:String){
                ui{engine.show(i)};key(keyName)
                waitFor("Job "+i){!engine.working}
                val message=ui{engine.status.text.toString()}
                check(message.contains(expect)){"$i • $message"}
                android.util.Log.i("DU_Screen","Clarity "+i+" • "+message)
            }
            runTool(89,"photo22","JPEG copy saved")
            val saved=Uri.parse(engine.read("pair22copy"));outputs.add(saved)
            check(!saved.equals(Uri.fromFile(image)) && image.readBytes().contentEquals(originalBytes))
            val photo=StudioMedia19.photo(app,saved,640)
            check(photo.width>0 && photo.height>0);photo.recycle()
            ui{engine.show(100)};key("pair22")
            waitFor("Photo comparison"){!engine.working && engine.status.text.contains("Detail")}
            snap("Card100")
            runTool(97,"cadence22","fps mean");snap("Card97")
            runTool(98,"scan22","Biggest luma");snap("Card98")
            runTool(99,"scan22","Top candidates");snap("Card99")
            runTool(99,"grab22","Saved ");outputs.add(Uri.parse(engine.read("imageOut")))
            if(!fold){
                runTool(90,"video22","audio retained")
                val dest=Uri.parse(engine.read("videoOut"));outputs.add(dest)
                check(EngineMedia.times(app,u).size==EngineMedia.times(app,dest).size)
            }
            ui{engine.close()}
            tap("is17_key_adjust21")
            tap("live21_goWorkflow")
            tap("live21_goReview")
            tap("live21_clarityStage4")
            check(engine.stage==4 && engine.clarity)
            key("reset22")
            check(Clarity22.groups[4].none{prefs.contains(Studio19.key(app,camera,"on"+it))})
            ui{engine.close()}
            check(ui{engine.preview.isShown})
        }finally{
            finish(cam)
            outputs.forEach{app.contentResolver.delete(it,null,null)}
            source.delete();image.delete()
            val editor=prefs.edit()
            prefs.all.keys.filter{it.startsWith(prefix)}.forEach{editor.remove(it)}
            original.forEach{(k,v)->when(v){
                is String -> editor.putString(k,v)
                is Boolean -> editor.putBoolean(k,v)
                is Long -> editor.putLong(k,v)
                is Int -> editor.putInt(k,v)
                is Float -> editor.putFloat(k,v)
                is Set<*> -> editor.putStringSet(k,v.filterIsInstance<String>().toSet())
                else -> Unit
            }}
            editor.commit()
        }
    }
}
