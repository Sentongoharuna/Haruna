package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.os.SystemClock

internal fun uiSkins30(test:Instrumentation,app:Context,fold:Boolean)=with(GuideChecks(test,app)){
    isolated {
        val suffix=if(fold)"Fold" else "Phone"
        size(if(fold)"1800x1920" else "1080x1920")
        val page=DevelopUgandaCameraPage.MAIN
        val initial=InterfaceSkin.active(app).copy()
        val recipe=Detail28.read(app,page)
        val cam=start(DevelopUgandaModeProfiles.forPage(page).destination){
            putExtra(ModeManager.PAGE,page.name);putExtra(ModeManager.MODE,ShootMode.VIDEO.name)
        }
        try{
            fun snap(label:String){SystemClock.sleep(600);saveWorkflowScreenshot(test,app,"Skin30"+label+suffix)}
            fun hit(id:String){
                waitFor(id){find(id)?.isEnabled==true}
                ui{check(requireNotNull(find(id)).performClick())}
            }
            fun hold(id:String){
                waitFor(id){find(id)?.isShown==true && find(id)?.isEnabled==true}
                ui{check(requireNotNull(find(id)).performLongClick())}
            }
            fun open(){
                hold("is17_pill")
                waitFor("UI skins in Island"){find("is17_key_skins30")?.isShown==true}
                hit("is17_key_skins30")
            }
            waitFor("Main camera"){cam.hasWindowFocus() && find("is17_pill")?.isShown==true}
            SystemClock.sleep(950)
            open()
            hit("sk30_ORBIT")
            snap("Picker")
            hit("sk30_meters"); hit("sk30_island")
            hit("sk30_cancel")
            waitFor("Dismiss draft"){cam.hasWindowFocus()}
            check(InterfaceSkin.active(app).spec.toString()==initial.spec.toString())
            open()
            for(k in Instrument30.entries){
                hit("sk30_"+k.name)
                hit("sk30_apply")
                waitFor("Active "+k.name){cam.hasWindowFocus() && InterfaceSkin.active(app).instrument30==k &&
                    find("sk30_zoom")?.isShown==true && (find("sk30_ev")?.width ?:0)>0}
                check(Detail28.read(app,page)==recipe)
                val stored=InterfaceSkin.read(InterfaceSkin.custom(app))
                check(stored.instrument30==k && stored.flag("meters30") && stored.flag("match30"))
                check(LookFiles.parse(LookFiles.encode(stored)).instrument30==k)
                snap(k.name)
                if(k==Instrument30.BRASS){
                    hit("sk30_zoom")
                    waitFor("Open zoom"){find("live21_close")?.isShown==true}
                    snap("Zoom")
                    hit("live21_close")
                    SystemClock.sleep(450)
                }
                if(k==Instrument30.VALVE){
                    hold("is17_pill")
                    waitFor("Expanded island"){find("is17_key_skins30")?.isShown==true}
                    snap("Island")
                    hit("is17_key_skins30")
                }else hold("sk30_zoom")
            }
            hit("sk30_meters");hit("sk30_island");hit("sk30_apply")
            waitFor("Dials off"){cam.hasWindowFocus() && find("sk30_zoom")==null && !InterfaceSkin.active(app).flag("match30")}
            open()
            hit("sk30_restore")
            waitFor("Previous UI"){cam.hasWindowFocus() && find("sk30_ev")==null && InterfaceSkin.active(app).instrument30==null}
            check(InterfaceSkin.active(app).spec.toString()==initial.spec.toString())
            check(Detail28.read(app,page)==recipe)
        }finally{finish(cam);InterfaceSkin.install(app,initial)}
    }
}

// Start the other camera activities with a stored skin to cover cold launches and
// Live's independent shutter host. Never accept a disclosure in an automated test.
internal fun skinRoutes30(test:Instrumentation,app:Context,fold:Boolean)=with(GuideChecks(test,app)){
    isolated {
        val suffix=if(fold)"Fold" else "Phone"
        size(if(fold)"1800x1920" else "1080x1920")
        val initial=InterfaceSkin.active(app).copy()
        try{
            val styles=mapOf(
                DevelopUgandaCameraPage.LIVE to Instrument30.RELAY,
                DevelopUgandaCameraPage.INTERVIEW to Instrument30.BRASS,
                DevelopUgandaCameraPage.STATUS to Instrument30.MATRIX,
                DevelopUgandaCameraPage.TIKTOK to Instrument30.ORBIT)
            for((page,style) in styles){
                val selected=initial.copy()
                style.applyTo(selected)
                InterfaceSkin.install(app,selected)
                val cam=start(DevelopUgandaModeProfiles.forPage(page).destination){
                    putExtra(ModeManager.PAGE,page.name);putExtra(ModeManager.MODE,ShootMode.VIDEO.name)
                }
                try{
                    SystemClock.sleep(1200)
                    val shutter=if(page==DevelopUgandaCameraPage.LIVE)"du_live_shutter" else "gi4_professional_record_tally"
                    waitFor(page.name+" controls"){
                        if(page==DevelopUgandaCameraPage.INTERVIEW){
                            for(w in android.view.inspector.WindowInspector.getGlobalWindowViews()){
                                val msg=w.findViewById<android.widget.TextView>(android.R.id.message)
                                if(msg?.text?.startsWith("Tell the subject that they are being recorded")!=true)continue
                                val close=w.findViewById<android.widget.Button>(android.R.id.button2)
                                if(close!=null && close.text.toString().equals("Close",true) && close.isShown){
                                    close.performClick()
                                    return@waitFor false
                                }
                            }
                        }
                        if(!cam.hasWindowFocus())return@waitFor false
                        val areas=listOf("sk30_zoom",shutter,"sk30_ev").map {id->
                            val v=cam.window.decorView.findViewWithTag<android.view.View>(id) ?:return@waitFor false
                            val box=android.graphics.Rect()
                            if(!v.isShown || !v.getGlobalVisibleRect(box) || box.width()<=1)return@waitFor false
                            box
                        }
                        areas[0].right<=areas[1].left && areas[1].right<=areas[2].left
                    }
                    check(InterfaceSkin.active(app).instrument30==style)
                    saveWorkflowScreenshot(test,app,"Skin30"+page.name+suffix)
                    waitFor("Island on "+page.name){find("is17_pill")?.isShown==true}
                    ui{check(requireNotNull(find("is17_pill")).performLongClick())}
                    click("is17_key_picture31")
                    waitFor("Picture panel on "+page.name){find("p31_LANDSCAPE")?.isShown==true}
                    val original=Picture31.read(app,page)
                    try{
                        click("p31_LANDSCAPE")
                        check(Picture31.read(app,page).look==Look31.LANDSCAPE)
                        saveWorkflowScreenshot(test,app,"Picture31"+page.name+suffix)
                    }finally{
                        original.save(app,page)
                        click("p31_close")
                    }
                }finally{finish(cam)}
            }
        }finally{InterfaceSkin.install(app,initial)}
    }
    quietRoutes54(test,app,fold)
}
internal fun quietRoutes54(test:Instrumentation,app:Context,fold:Boolean)=with(GuideChecks(test,app)){
    isolated {
        WorkflowSetup.prefs(app).edit().putBoolean("quiet54",true).commit()
        val suffix=if(fold)"Fold" else "Phone"
        size(if(fold)"1800x1920" else "1080x1920")
        val initial=InterfaceSkin.active(app).copy()
        try{
            val main=DevelopUgandaCameraPage.MAIN
            val fresh=start(DevelopUgandaModeProfiles.forPage(main).destination){
                putExtra(ModeManager.PAGE,main.name);putExtra(ModeManager.MODE,ShootMode.VIDEO.name)
            }
            try{
                waitFor("Default quiet Main"){
                    fresh.hasWindowFocus() && find("f54_record")?.isShown==true && (find("f54_QMAIN")?.width ?:0)>0
                }
                SystemClock.sleep(950)
                census53(fresh,"Default"+suffix)
                saveWorkflowScreenshot(test,app,"Skin54Default"+suffix)
            }finally{finish(fresh)}
            for(page in DevelopUgandaCameraPage.entries)for(style in Instrument30.entries){
                val selected=initial.copy()
                style.applyTo(selected)
                InterfaceSkin.install(app,selected)
                val cam=start(DevelopUgandaModeProfiles.forPage(page).destination){
                    putExtra(ModeManager.PAGE,page.name);putExtra(ModeManager.MODE,ShootMode.VIDEO.name)
                }
                try{
                    SystemClock.sleep(1200)
                    val shutter="f54_record"
                    waitFor(page.name+" controls"){
                        if(page==DevelopUgandaCameraPage.INTERVIEW){
                            for(w in android.view.inspector.WindowInspector.getGlobalWindowViews()){
                                val msg=w.findViewById<android.widget.TextView>(android.R.id.message)
                                if(msg?.text?.startsWith("Tell the subject that they are being recorded")!=true)continue
                                val close=w.findViewById<android.widget.Button>(android.R.id.button2)
                                if(close!=null && close.text.toString().equals("Close",true) && close.isShown){
                                    close.performClick()
                                    return@waitFor false
                                }
                            }
                        }
                        if(!cam.hasWindowFocus())return@waitFor false
                        val areas=listOf("f54_QMAIN",shutter,"f54_Flip").map {id->
                            val v=cam.window.decorView.findViewWithTag<android.view.View>(id) ?:return@waitFor false
                            val box=android.graphics.Rect()
                            if(!v.isShown || !v.getGlobalVisibleRect(box) || box.width()<=1)return@waitFor false
                            box
                        }
                        areas[0].right<=areas[1].left && areas[1].right<=areas[2].left
                    }
                    check(InterfaceSkin.active(app).instrument30==style)
                    SystemClock.sleep(700)
                    val label=page.name+"-"+style.name+"-"+suffix
                    census53(cam,label)
                    saveWorkflowScreenshot(test,app,"Skin54"+label)
                    if(page==DevelopUgandaCameraPage.MAIN && style==Instrument30.BRASS){

                        for(id in listOf("Camera","Lens","Mic","Format","ISO","Shutter","White","QMAIN","Status")){
                            click("f54_"+id)
                            waitFor("Control "+id){find("f54_close")?.isShown==true}
                            if(id=="QMAIN"){
                                saveWorkflowScreenshot(test,app,"Panel54Qmain"+suffix)
                                click("f54_goDesigner")
                                waitFor("Designer"){find("f54_Feedback")?.isShown==true}
                                saveWorkflowScreenshot(test,app,"Panel54Designer"+suffix)
                                val surface=ui{requireNotNull(cam.window.decorView.findViewWithTag<Finder54>("finder54"))}
                                val wasLeft=ui{surface.leftHand}
                                click("f54_left")
                                check(ui{surface.leftHand!=wasLeft})
                                click("f54_left")
                                check(ui{surface.leftHand==wasLeft})
                                val originalBank=ui{surface.bank(2)}
                                ui{surface.show("Tool 1")}
                                click("f54_tool1")
                                check(ui{surface.bank(2)!=originalBank})
                                click("f54_tool1")
                                check(ui{surface.bank(2)==originalBank})
                                val points=(0..19).map{i->FrameStudy53.Tie(10+i*7,18+i*3,3+i%4,0)}
                                ui{
                                    val valid=FrameStudy53.relative(points)
                                    check(valid.size==20 && FrameStudy53.relative(points.take(3)).isEmpty())
                                    val scene=Cloud54(cam,valid)
                                    scene.layout(0,0,320,240)
                                    val bmp=android.graphics.Bitmap.createBitmap(320,240,android.graphics.Bitmap.Config.ARGB_8888)
                                    scene.draw(android.graphics.Canvas(bmp))
                                    val after=android.graphics.Bitmap.createBitmap(320,240,android.graphics.Bitmap.Config.ARGB_8888)
                                    scene.move(43f,15f,1.2f);scene.draw(android.graphics.Canvas(after))
                                    check(!bmp.sameAs(after))
                                    scene.move(0f,0f,1f);scene.draw(android.graphics.Canvas(after))
                                    check(bmp.sameAs(after))
                                    bmp.recycle();after.recycle()
                                }
                                for(tool in 1..12){
                                    ui{surface.show("Tool "+tool)}
                                    waitFor("Tool "+tool){find("f54_openTool"+tool)?.isShown==true}
                                }
                                for(name in listOf("Search","Feedback","Scenes","Presets","Adjustments","Colours","Skins","Focus","Scopes","LUTs","Prepare","Shoot","Direct")){
                                    ui{surface.show(name)}
                                    waitFor("Open "+name){surface.panel==name && find("f54_close")?.isShown==true}
                                    if(name in listOf("Feedback","Scenes","Skins","Scopes"))saveWorkflowScreenshot(test,app,"Panel54"+name+suffix)
                                }
                                ui{surface.show("Skins")}
                                click("f54_previewORBIT")
                                waitFor("Full preview"){find("f54_apply")?.isShown==true}
                                saveWorkflowScreenshot(test,app,"Panel54Preview"+suffix)
                                click("f54_Cancel")
                                check(InterfaceSkin.active(app).instrument30==Instrument30.BRASS)
                                ui{surface.show("QMAIN")}
                                click("f54_pin")
                                check(ui{surface.pin})
                            }else if(id in listOf("Lens","Camera","Mic"))saveWorkflowScreenshot(test,app,"Panel54"+id+suffix)
                            click("f54_close")
                            waitFor("Dismiss "+id){find("f54_close")?.isShown!=true}
                        }
                    }
                }finally{finish(cam)}
            }
        }finally{InterfaceSkin.install(app,initial);WorkflowSetup.prefs(app).edit().putBoolean("quiet54",false).commit()}
    }
}

private fun GuideChecks.census53(a:android.app.Activity,key:String){
    val lines=mutableListOf<String>()
    ui{
        val density=a.resources.displayMetrics.density
        fun scan(v:android.view.View){
            val rect=android.graphics.Rect()
            if(v.visibility!=android.view.View.VISIBLE || v.alpha<.1f || !v.getGlobalVisibleRect(rect))return
            if(v.isClickable || v.isLongClickable){
                val desc=(v.contentDescription?.toString() ?: (v as? android.widget.TextView)?.text?.toString()).orEmpty()
                lines.add(listOf(rect.left,rect.top,rect.right,rect.bottom,rect.width()/density,rect.height()/density,
                    v.isEnabled,v.isClickable,v.isLongClickable,v.javaClass.simpleName,v.tag,desc.replace("\n"," ").take(160)).joinToString("\t"))
            }
            if(v is android.view.ViewGroup)for(i in 0 until v.childCount)scan(v.getChildAt(i))
        }
        scan(a.window.decorView)
    }
    val dir=java.io.File(a.filesDir,"census53").also{it.mkdirs()}
    java.io.File(dir,key+".tsv").writeText(lines.joinToString("\n"))
}

internal fun original55(test:Instrumentation,app:Context,fold:Boolean)=with(GuideChecks(test,app)){
    isolated {
        check(!WorkflowSetup.prefs(app).contains("quiet54"))
        // Check the original full grid in pinned mode. Auto fold has its own test on each size.
        WorkflowSetup.prefs(app).edit().putInt("is17.all.upper57",1).putInt("is17.all.lower57",1).commit()
        val suffix=if(fold)"Fold" else "Phone"
        size(if(fold)"1800x1920" else "1080x1920")
        val initial=InterfaceSkin.active(app).copy()
        try{
            val main=DevelopUgandaCameraPage.MAIN
            val fresh=start(DevelopUgandaModeProfiles.forPage(main).destination){
                putExtra(ModeManager.PAGE,main.name);putExtra(ModeManager.MODE,ShootMode.VIDEO.name)
            }
            try{
                waitFor("Original Main with QMAIN and Workflow"){
                    fresh.hasWindowFocus() && find("finder54")==null &&
                    listOf("is17_pill","v287_main_q_button","gi4_professional_record_tally","camera_open_workflow").all{
                        val key=find(it)
                        key!=null && key.isShown && key.width>0
                    }
                }
                SystemClock.sleep(950)
                ui { verifyShootingKeys55(fresh,fold) }
                census53(fresh,"Default"+suffix)
                saveWorkflowScreenshot(test,app,"Skin55Default"+suffix)
                ui { verifyGrid55(fresh) }
            }finally{finish(fresh)}
            for(page in DevelopUgandaCameraPage.entries)for(style in Instrument30.entries){
                val selected=initial.copy()
                style.applyTo(selected)
                InterfaceSkin.install(app,selected)
                val cam=start(DevelopUgandaModeProfiles.forPage(page).destination){
                    putExtra(ModeManager.PAGE,page.name);putExtra(ModeManager.MODE,ShootMode.VIDEO.name)
                }
                try{
                    SystemClock.sleep(1200)
                    val shutter=if(page==DevelopUgandaCameraPage.LIVE)"du_live_shutter" else "gi4_professional_record_tally"
                    waitFor(page.name+" controls"){
                        if(page==DevelopUgandaCameraPage.INTERVIEW){
                            for(w in android.view.inspector.WindowInspector.getGlobalWindowViews()){
                                val msg=w.findViewById<android.widget.TextView>(android.R.id.message)
                                if(msg?.text?.startsWith("Tell the subject that they are being recorded")!=true)continue
                                val close=w.findViewById<android.widget.Button>(android.R.id.button2)
                                if(close!=null && close.text.toString().equals("Close",true) && close.isShown){
                                    close.performClick()
                                    return@waitFor false
                                }
                            }
                        }
                        if(!cam.hasWindowFocus())return@waitFor false
                        val areas=listOf("sk30_zoom",shutter,"sk30_ev").map {id->
                            val v=cam.window.decorView.findViewWithTag<android.view.View>(id) ?:return@waitFor false
                            val box=android.graphics.Rect()
                            if(!v.isShown || !v.getGlobalVisibleRect(box) || box.width()<=1)return@waitFor false
                            box
                        }
                        areas[0].right<=areas[1].left && areas[1].right<=areas[2].left
                    }
                    check(InterfaceSkin.active(app).instrument30==style)
                    val label=page.name+"-"+style.name+"-"+suffix
                    val face=StudioCardAppearance.resolve(app,null)
                    for(role in StudioCardStyle.Role.entries){
                        val card=StudioCardAppearance.resolve(app,role)
                        check(face==card){"$label mismatch in $role"}
                    }
                    ui { check(find("finder54")==null) }
                    // Allow a late emulator camera surface to come up. Save the actual display even if black.
                    val end=SystemClock.elapsedRealtime()+6000
                    do{
                        SystemClock.sleep(300)
                        val screen=test.uiAutomation.takeScreenshot() ?:continue
                        val visible=try{
                            (4..6).any{x-> (4..6).any{y->
                                val px=screen.getPixel(screen.width*x/10,screen.height*y/10)
                                android.graphics.Color.green(px)>24 || android.graphics.Color.red(px)>24
                            }}
                        }finally{screen.recycle()}
                        if(visible)break
                    }while(SystemClock.elapsedRealtime()<end)
                    ui { verifyShootingKeys55(cam,fold) }
                    census53(cam,label)
                    saveWorkflowScreenshot(test,app,"Skin55"+label)
                    if(page==main){
                        waitFor("Island on $label"){find("is17_pill")?.isShown==true}
                        ui{check(requireNotNull(find("is17_pill")).performLongClick())}
                        waitFor("Expanded cards on $label"){find("is17_key_picture31")?.isShown==true}
                        SystemClock.sleep(500)
                        saveWorkflowScreenshot(test,app,"Cards55"+style.name+suffix)
                        click("is17_key_picture31")
                        waitFor("Picture on $label"){find("p31_LANDSCAPE")?.isShown==true}
                        SystemClock.sleep(400)
                        saveWorkflowScreenshot(test,app,"Picture55"+style.name+suffix)
                        click("p31_close")
                    }
                }finally{finish(cam)}
            }
        }finally{InterfaceSkin.install(app,initial)}
    }
}

private fun verifyGrid55(c:Context){
    for(direction in listOf(android.view.View.LAYOUT_DIRECTION_LTR,android.view.View.LAYOUT_DIRECTION_RTL)){
        val grid=StudioModeGrid(c)
        grid.layoutDirection=direction
        grid.setPadding(11,7,12,5)
        val keys=(0..6).map{ i->
            android.widget.Button(c).apply{
                text="Key $i"
                if(i==2)visibility=android.view.View.GONE
                grid.addView(this)
            }
        }
        val spec=android.view.View.MeasureSpec.makeMeasureSpec(937,android.view.View.MeasureSpec.EXACTLY)
        grid.measure(spec,0)
        grid.layout(0,0,grid.measuredWidth,grid.measuredHeight)
        val rows=keys.filter{it.visibility!=android.view.View.GONE}.groupBy{it.top}
        for(row in rows.values){
            val items=row.sortedBy{it.left}
            check(items.first().left==11 && items.last().right==925)
            check(items.all{it.width==it.measuredWidth && it.height==it.measuredHeight})
            check(items.zipWithNext().all{it.first.right<it.second.left})
            check(items.maxOf{it.width}-items.minOf{it.width}<=1)
        }
    }
}

private fun verifyShootingKeys55(cam:android.app.Activity,wide:Boolean){
    val min=(48*cam.resources.displayMetrics.density+.5f).toInt()
    val keys=mutableListOf("m4_wheel","picture23_open","engine20_open","m4_current","camera_resolution","m4_controls","layout21_dials")
    if(wide)keys.add("layout30_skins")
    var end=0
    for(id in keys){
        val key=requireNotNull(cam.window.decorView.findViewWithTag<android.view.View>(id)){id}
        val bounds=android.graphics.Rect()
        check(key.getGlobalVisibleRect(bounds) && bounds.width()==key.width && bounds.height()==key.height &&
            bounds.width()>=min && bounds.height()>=min && bounds.left>=end){
            "Shooting control $id clipped or overlapping. Full size "+key.width+"x"+key.height+", visible "+bounds
        }
        end=bounds.right
    }
}
