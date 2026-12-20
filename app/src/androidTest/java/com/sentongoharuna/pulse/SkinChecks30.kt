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
            census53(cam,"Default"+suffix)
            snap("Default")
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
                    SystemClock.sleep(700)
                    val label=page.name+"-"+style.name+"-"+suffix
                    census53(cam,label)
                    saveWorkflowScreenshot(test,app,"Skin30"+label)
                }finally{finish(cam)}
            }
        }finally{InterfaceSkin.install(app,initial)}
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
