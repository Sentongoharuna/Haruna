package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.RippleDrawable
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import androidx.camera.view.PreviewView

private fun graphite()=InterfaceSkin().apply { pick(InterfaceSkin.Finish.GRAPHITE) }

internal fun graphiteModels(test:Instrumentation,app:Context)=with(GuideChecks(test,app)){
    ui {
        val look=graphite()
        check(look.contrast()>=4.5 && look.graphite)
        check(look.corners==15)
        check(look.copy().apply { pick(InterfaceSkin.Finish.PLAN) }.corners==18)
        check(look.copy().apply { spec.put("radius",12) }.forCamera().corners==12)
        for(raised in listOf(true,false)){
            look.setRaised(raised)
            for(camera in listOf("Follow app","3D","Flat")){
                look.spec.put("cameraDepth",camera).put("finderFit",true)
                val exported=LookFiles.parse(LookFiles.encode(look))
                check(exported.graphite && exported.defaultFit && exported.cameraDepth==camera)
                val resolved=exported.forCamera()
                check(StudioHardware.on(resolved)==(camera=="3D" || (camera=="Follow app" && raised)))
                check(StudioHardware.on(exported)==raised)
            }
        }
        val bmp=Bitmap.createBitmap(120,120,Bitmap.Config.ARGB_8888)
        try{
            val shutter=ShutterHead(graphite())
            val canvas=Canvas(bmp)
            val pixels=IntArray(120*120)
            val frames=ShutterHead.State.entries.map { state->
                bmp.eraseColor(0)
                shutter.render(canvas,60f,60f,55f,state,false,true)
                bmp.getPixels(pixels,0,120,0,0,120,120)
                pixels.contentHashCode()
            }
            check(frames.distinct().size==frames.size)
        }finally{bmp.recycle()}
    }
}

private fun previewUnder(view:View):PreviewView?{
    if(view is PreviewView)return view
    if(view is ViewGroup)for(i in 0 until view.childCount)previewUnder(view.getChildAt(i))?.let{return it}
    return null
}

internal fun graphiteLayouts(test:Instrumentation,app:Context,fold:Boolean)=with(GuideChecks(test,app)){
    inStudio {
        val form=if(fold)"Fold" else "Phone"
        val prefs=InterfaceSkin.storage(app)
        val saved=listOf("current","undo").associateWith{prefs.getString(it,null)}
        val page=DevelopUgandaCameraPage.MAIN
        val store=WorkflowSetup.prefs(app)
        val key="finder.$page.full"
        val previous=store.all[key] as? Boolean
        fun shot(name:String){
            test.waitForIdleSync();SystemClock.sleep(600)
            saveWorkflowScreenshot(test,app,"Stage9"+name+form)
        }
        fun raised():Boolean{
            val bg=requireNotNull(find("home_mode_MAIN")).background as? RippleDrawable ?:return false
            return (0 until bg.numberOfLayers).any {bg.getDrawable(it) is KeyPlate}
        }
        try{
            size(if(fold)"1384x1536" else "1080x1920")
            if(fold){
                ParcelFileDescriptor.AutoCloseInputStream(test.uiAutomation.executeShellCommand("wm density 266")).use{it.readBytes()}
                SystemClock.sleep(500)
            }
            store.edit().remove(key).commit()
            InterfaceSkin.install(app,graphite())
            val home=start(DevelopUgandaGeneralHubActivity::class.java)
            try{
                waitFor("Graphite home"){home.hasWindowFocus() && (find("home_mode_MAIN")?.width ?: 0)>0}
                ui{check(raised())}
                shot("Home")
                val other=FinderPlan.read(app,DevelopUgandaCameraPage.LIVE)
                val selected=FinderPlan.read(app,page)
                click("home_fill")
                check(FinderPlan.read(app,page).full!=selected.full)
                check(FinderPlan.read(app,DevelopUgandaCameraPage.LIVE)==other)
                click("home_fill")
                check(FinderPlan.read(app,page)==selected)
                store.edit().remove(key).commit()
                val guides=CompositionGuides.cameraStyle(app,page)
                click("home_quick_guides");check(CompositionGuides.cameraStyle(app,page).enabled!=guides.enabled)
                click("home_quick_guides");check(CompositionGuides.cameraStyle(app,page).enabled==guides.enabled)
                click("home_widget_studio")
                waitFor("Graphite switch"){(find("try_Home")?.width ?: 0)>0}
                ui{
                    val sample=requireNotNull(find("try_Home") as? ViewGroup)
                    val badge=sample.getChildAt(0) as QMainStateTag
                    check(badge.control.face==SwitchFace.PILL)
                    val before=sample.createAccessibilityNodeInfo().isChecked
                    check(sample.performClick() && sample.createAccessibilityNodeInfo().isChecked!=before)
                    check(sample.performClick() && sample.createAccessibilityNodeInfo().isChecked==before)
                }
                shot("Switches");close("try_Home")
                click("home_interface");click("ui_tab_2")
                shot("Controls")
                click("ui_surface_1");click("ui_finder_1");click("ui_framing_1")
                close("ui_sample")
                check(StudioHardware.on(InterfaceSkin.active(app)) && !InterfaceSkin.active(app).defaultFit)
                var applied=false
                ui {InterfaceStudio(home){applied=true}.show()}
                click("ui_tab_2");click("ui_surface_1");click("ui_finder_1");click("ui_framing_1")
                click("ui_apply");check(applied)
                InterfaceSkin.restoreCache()
                val skin=InterfaceSkin.active(app)
                check(!StudioHardware.on(skin) && StudioHardware.on(skin.forCamera()) && skin.defaultFit)
            }finally{finish(home)}
            val plain=start(DevelopUgandaGeneralHubActivity::class.java)
            try{
                waitFor("Flat home"){plain.hasWindowFocus() && (find("home_mode_MAIN")?.width ?: 0)>0}
                ui{check(!raised())}
                shot("Flat")
                click("home_widget_studio");waitFor("Flat switch"){(find("try_Home")?.width ?: 0)>0}
                shot("FlatSwitches");close("try_Home")
            }finally{finish(plain)}
            fun camera()=start(DevelopUgandaAllProCameraActivity::class.java){
                putExtras(ModeManager.intent(app,page,ShootMode.PRO_VIDEO))
            }
            fun cameraKeys(raised:Boolean)=ui {
                for(tag in listOf("v287_main_q_button","develop_uganda_v235_live_grade_panel","camera_mode_settings")){
                    val button=requireNotNull(find(tag))
                    check(button.isShown && button.isClickable && button.width>0 && button.height>0) { "Missing $tag on $form" }
                    checkCameraKeyFace(button,raised)
                }
            }
            val cam=camera()
            try{
                fun ready(scale:PreviewView.ScaleType):Boolean{
                    val view=previewUnder(cam.window.decorView)
                    return view!=null && view.scaleType==scale && view.previewStreamState.value==PreviewView.StreamState.STREAMING &&
                        cam.hasWindowFocus() && (find("gi4_professional_record_tally")?.width ?: 0)>0
                }
                waitFor("Inherited fit preview"){ready(PreviewView.ScaleType.FIT_CENTER)}
                shot("Fit")
                click("m4_controls");click("finder_fill");shot("Framing")
                close("finder_fit")
                waitFor("Fill with raised controls"){ready(PreviewView.ScaleType.FILL_CENTER)}
                check(!FinderPlan.read(app,page).full)
                shot("Fill")
                cameraKeys(true)
                click("m4_controls");click("finder_fit");click("finder_default")
                close("finder_fit")
                waitFor("Rejoin app default"){ready(PreviewView.ScaleType.FIT_CENTER)}
                check(!store.contains(key))
            }finally{finish(cam)}
            InterfaceSkin.install(app,graphite().apply {setRaised(false)})
            val flat=camera()
            try{
                waitFor("Flat camera"){flat.hasWindowFocus() && (find("gi4_professional_record_tally")?.width ?: 0)>0 &&
                    previewUnder(flat.window.decorView)?.previewStreamState?.value==PreviewView.StreamState.STREAMING}
                shot("FlatCamera")
                cameraKeys(false)
            }finally{finish(flat)}
        }finally{
            store.edit().apply{if(previous==null)remove(key) else putBoolean(key,previous)}.commit()
            prefs.edit().apply{saved.forEach{(k,v)->putString(k,v)}}.commit()
            InterfaceSkin.restoreCache()
        }
    }
}
