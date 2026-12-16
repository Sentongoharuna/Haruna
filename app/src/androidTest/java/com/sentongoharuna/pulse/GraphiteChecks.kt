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
        check(look.ceramic && look.glaze && look.capFinish=="Ceramic")
        val lines=look.copy().apply {
            spec.put("relief",3).put("keyFinish","Brass").put("cameraDepth","3D")
            basic(true)
        }
        val plain=LookFiles.parse(LookFiles.encode(lines))
        check(plain.basicLines && plain.depth==0 && plain.thick==1 && plain.forCamera().depth==0)
        plain.chooseCameraDepth("3D")
        check(plain.depth==0 && plain.forCamera().depth==3)
        plain.chooseCameraDepth("Flat")
        plain.basic(false)
        check(plain.depth==3 && plain.cameraDepth=="3D" && plain.surfaceFinish=="Brass")
        val satin=look.copy().apply {spec.put("glaze",false)}
        val saved=LookFiles.parse(LookFiles.encode(satin))
        check(saved.ceramic && !saved.glaze && saved.capFinish=="Ceramic")
        check(!look.copy().apply{spec.put("keyFinish","Graphite")}.ceramic)
        val edge=android.hardware.camera2.CaptureRequest.EDGE_MODE_FAST
        val high=android.hardware.camera2.CaptureRequest.EDGE_MODE_HIGH_QUALITY
        val modes=intArrayOf(0,high,edge)
        check(NaturalDetail.preferredEdge(modes,false)==edge)
        check(NaturalDetail.preferredEdge(modes,true)==high)
        check(NaturalDetail.preferredEdge(intArrayOf(0,high),false)==null)
        check(NaturalDetail.preferredEdge(intArrayOf(),true)==null)
        check(MotionExposure.defaultFor(ShootMode.VIDEO,2160,30)==MotionExposure.MOTION)
        check(MotionExposure.defaultFor(ShootMode.VIDEO,2160,24)==MotionExposure.BALANCED)
        check(MotionExposure.defaultFor(ShootMode.PRO_VIDEO,2160,30)==MotionExposure.BALANCED)
        check(MotionExposure.defaultFor(ShootMode.PHOTO,3000,30)==MotionExposure.BALANCED)
        val stamps=LongArray(109){i->if(i<=60)i*1_000_000L/30 else 2_000_000L+(i-60)*1_000_000L/24}
        check(VideoReport.cadence(stamps)?.contains("Slowed from")==true)
        check(VideoReport.cadence(LongArray(90){it*1_000_000L/30})?.contains("Slowed from")==false)
        check(VideoReport.cadence(longArrayOf(0,1))==null)
        check(SubjectFocus.inTransit(3,android.hardware.camera2.CaptureResult.CONTROL_AF_STATE_ACTIVE_SCAN,null))
        check(!SubjectFocus.inTransit(0,null,android.hardware.camera2.CaptureResult.LENS_STATE_MOVING))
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
            fun surface(model:InterfaceSkin,press:Boolean):Int{
                bmp.eraseColor(0)
                val key=StudioHardware.plate(model,StudioHardware.Part.KEY,1f,14f,model.accent)
                key.setBounds(0,0,120,60)
                val enabled=android.R.attr.state_enabled
                key.state=if(press)intArrayOf(enabled,android.R.attr.state_pressed) else intArrayOf(enabled)
                key.draw(canvas)
                bmp.getPixels(pixels,0,120,0,0,120,120)
                return pixels.contentHashCode()
            }
            val glazed=graphite()
            check(surface(glazed,false)!=surface(satin,false))
            check(surface(glazed,false)!=surface(glazed,true))
            check(surface(glazed,false)!=surface(glazed.copy().apply{spec.put("keyFinish","Graphite")},false))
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
            android.util.Log.i("DU_Screen","Saving $name $form")
            saveWorkflowScreenshot(test,app,"Stage9"+name+form)
        }
        fun showControl(tag:String){
            waitFor("Layout of $tag"){(find(tag)?.height ?: 0)>0}
            test.waitForIdleSync()
            ui {
                val v=requireNotNull(find(tag))
                val box=android.graphics.Rect()
                v.getDrawingRect(box)
                var p=v.parent
                while(p is ViewGroup && p !is android.widget.ScrollView)p=p.parent
                val scroll=p as? android.widget.ScrollView
                if(scroll!=null){
                    scroll.offsetDescendantRectToMyCoords(v,box)
                    scroll.scrollTo(0,(box.top-v.height/2).coerceAtLeast(0))
                } else v.requestRectangleOnScreen(box,true)
            }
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
                ui{
                    check(raised())
                    val tab=requireNotNull(find("studio_section_tab") as? android.widget.TextView)
                    check(tab.paintFlags and android.graphics.Paint.UNDERLINE_TEXT_FLAG==0)
                    check((tab.parent as ViewGroup).childCount==1)
                    val ring=tab.background as RippleDrawable
                    check((0 until ring.numberOfLayers).none{ring.getDrawable(it) is KeyPlate})
                }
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
                ui {
                    val tab=requireNotNull(find("ui_tab_2")) as android.widget.TextView
                    val face=tab.background as RippleDrawable
                    check(tab.isSelected && (0 until face.numberOfLayers).none {face.getDrawable(it) is KeyPlate})
                }
                shot("Controls")
                click("ui_metal_Ceramic")
                waitFor("Ceramic preset selected"){find("ui_metal_Ceramic")?.isSelected==true}
                showControl("ui_metal_Ceramic")
                shot("Ceramic")
                click("ui_basic_lines")
                waitFor("Basic layout preview"){find("ui_basic_lines")?.isSelected==true}
                shot("LineOptions")
                click("ui_custom_look")
                click("ui_surface_1");click("ui_finder_1");click("ui_framing_1")
                close("ui_sample")
                check(StudioHardware.on(InterfaceSkin.active(app)) && !InterfaceSkin.active(app).defaultFit)
                var applied=false
                ui {InterfaceStudio(home){applied=true}.show()}
                click("ui_tab_2");click("ui_surface_1");click("ui_finder_2");click("ui_framing_1")
                click("ui_apply");check(applied)
                InterfaceSkin.restoreCache()
                val skin=InterfaceSkin.active(app)
                check(!StudioHardware.on(skin) && !StudioHardware.on(skin.forCamera()) && skin.defaultFit)
            }finally{finish(home)}
            val plain=start(DevelopUgandaGeneralHubActivity::class.java)
            try{
                waitFor("Flat home"){plain.hasWindowFocus() && (find("home_mode_MAIN")?.width ?: 0)>0}
                ui{check(!raised())}
                shot("Flat")
                click("home_widget_studio");waitFor("Flat switch"){(find("try_Home")?.width ?: 0)>0}
                shot("FlatSwitches");close("try_Home")
                var linked=false
                ui{InterfaceStudio(plain){linked=true}.show()}
                click("ui_tab_2");click("ui_finder_1");click("ui_apply")
                check(linked)
                InterfaceSkin.restoreCache()
                val raisedLook=InterfaceSkin.active(app)
                check(StudioHardware.on(raisedLook) && StudioHardware.on(raisedLook.forCamera()) && raisedLook.defaultFit)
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
                click("m4_controls");click("d5_open")
                waitFor("Lens detail options"){find("detail_edges")!=null && find("detail_texture")!=null}
                showControl("detail_edges")
                shot("Detail")
                val exposure=(cam as DevelopUgandaCameraActivity).exposureControl
                val canEdit=ui{exposure.detail?.canTuneEdge==true}
                if(canEdit){
                    val old=ui{requireNotNull(exposure.detail).sharpening}
                    val inherited=ui{requireNotNull(exposure.detail).inheritedEdge}
                    click("detail_edges")
                    waitFor("Edge request changed"){exposure.detail?.sharpening==!old &&
                        exposure.fresh?.edgeRequest==if(old)0 else 1}
                    if(inherited)click("detail_defaults") else click("detail_edges")
                    waitFor("Restored detail"){exposure.detail?.sharpening==old && exposure.detail?.inheritedEdge==inherited}
                }
                close("d5_readings");close("finder_fit")
                click("m4_controls");click("finder_fit");click("finder_default")
                close("finder_fit")
                waitFor("Rejoin app default"){ready(PreviewView.ScaleType.FIT_CENTER)}
                check(!store.contains(key))
            }finally{finish(cam)}
            InterfaceSkin.install(app,graphite().apply {basic(true)})
            val basicHome=start(DevelopUgandaGeneralHubActivity::class.java)
            try{
                waitFor("Basic lines home"){basicHome.hasWindowFocus() && (find("home_mode_MAIN")?.width ?: 0)>0}
                ui {
                    check(!raised())
                    val face=StudioCardAppearance.resolve(app,StudioCardStyle.Role.CAMERA)
                    check(face.pattern=="Solid" && face.fill==null && face.color==app.getColor(R.color.du_outline))
                }
                shot("Lines")
            }finally{finish(basicHome)}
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
