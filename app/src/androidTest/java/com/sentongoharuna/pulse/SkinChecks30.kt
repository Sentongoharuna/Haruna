package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.graphics.Rect
import android.view.inspector.WindowInspector

internal fun uiSkins30(test:Instrumentation,app:Context,fold:Boolean)=grid52(test,app,fold,false)
internal fun skinRoutes30(test:Instrumentation,app:Context,fold:Boolean)=grid52(test,app,fold,true)

private fun grid52(test:Instrumentation,app:Context,fold:Boolean,rest:Boolean)=with(GuideChecks(test,app)){
    isolated{
        val suffix=if(fold)"Fold" else "Phone"
        size(if(fold)"1800x1920" else "1080x1920")
        val initial=InterfaceSkin.active(app).copy()
        val report=java.io.File(app.filesDir,"grid52.txt")
        try{
          for(page in listOf(DevelopUgandaCameraPage.MAIN,DevelopUgandaCameraPage.LIVE,DevelopUgandaCameraPage.TIKTOK,DevelopUgandaCameraPage.STATUS,DevelopUgandaCameraPage.INTERVIEW)){
            if(rest!=(page.ordinal%2==1)) continue
            for(k in Instrument30.entries){
              val selected=initial.copy()
              k.applyFinder52(selected)
              InterfaceSkin.install(app,selected)
              val cam=start(DevelopUgandaModeProfiles.forPage(page).destination){
                putExtra(ModeManager.PAGE,page.name);putExtra(ModeManager.MODE,ShootMode.VIDEO.name)
              }
              try{
                val name="Grid-"+page.name+"-"+k.name+"-"+suffix
                val root=cam.window.decorView
                val shutter="finder52_Shutter"
                waitFor("Finder "+name){
                  if(page==DevelopUgandaCameraPage.INTERVIEW){
                    for(w in WindowInspector.getGlobalWindowViews()){
                      val msg=w.findViewById<TextView>(android.R.id.message)
                      if(msg?.text?.startsWith("Tell the subject")==true){
                        w.findViewById<View>(android.R.id.button2)?.performClick()
                        return@waitFor false
                      }
                    }
                  }
                  cam.hasWindowFocus() && root.findViewWithTag<View>("finder52_Lens")?.isShown==true &&
                    (root.findViewWithTag<View>(shutter)?.width?:0)>0
                }
                SystemClock.sleep(1400)
                ui{
                  check(InterfaceSkin.active(app).finderLayout52==k)
                  for(id in listOf("camera_mode_settings","develop_uganda_v235_live_grade_panel","v287_main_q_button","f12_status_strip","v250_left_edge_zone","v250_right_edge_zone")){
                      check(root.findViewWithTag<View>(id)?.isShown!=true){"Legacy control visible: $id / $name"}
                  }
                  val visible=mutableListOf<String>()
                  fun walk(v:View){
                    if(!v.isShown||v.alpha<.1f)return
                    val r=Rect()
                    if(v.isClickable && v.getGlobalVisibleRect(r) && r.width()>3 && r.height()>3){
                      val id=v.tag?.toString()?:v.contentDescription?.toString()?: (v as? TextView)?.text?.toString()?:v.javaClass.simpleName
                      visible+=id.replace("\n"," ").take(55)+"@"+r.flattenToString()
                    }
                    if(v is ViewGroup)for(i in 0 until v.childCount)walk(v.getChildAt(i))
                  }
                  walk(requireNotNull(root.findViewWithTag<View>("finder52")))
                  check(visible.size in 6..13){visible.toString()}
                  val bounds=visible.map{requireNotNull(Rect.unflattenFromString(it.substringAfterLast("@")))}
                  for((i,b)in bounds.withIndex()){
                    check(b.width()>=48*app.resources.displayMetrics.density && b.height()>=48*app.resources.displayMetrics.density){name+visible}
                    for(prev in bounds.take(i))check(!Rect.intersects(b,prev)){name+visible}
                  }
                  report.appendText(name+"|"+visible.size+"|"+visible.joinToString("|")+"\n")
                }
                saveWorkflowScreenshot(test,app,name)
                if(page==DevelopUgandaCameraPage.MAIN){
                    val id=when(k.name){"BRASS"->"Exposure";"VALVE"->"Meter";"RELAY"->"Sources";"ORBIT"->"Fan";"MATRIX"->"Shoot";else->"Scopes"}
                    click("finder52_"+id)
                    SystemClock.sleep(400)
                    saveWorkflowScreenshot(test,app,"Panel-"+k.name+"-"+suffix)
                    if(id=="Fan")click("finder52_QMAIN")
                    click("tool52_close")
                    if(!fold && k.name=="BRASS"){
                        size("900x2160")
                        waitFor("cover width"){root.width in 880..920 && find("finder52_Shutter")?.isShown==true}
                        SystemClock.sleep(850)
                        saveWorkflowScreenshot(test,app,"Cover-Main")
                        size("1080x1920")
                        waitFor("phone width"){root.width==1080 && find("finder52_Shutter")?.isShown==true}
                    }
                    if(k.name=="BRASS"){
                        click("finder52_QMAIN")
                        click("tool52_Layout")
                        click("tool52_20s")
                        val pref=Touch52.prefs(app)
                        check(pref.getInt("BRASS.timeout",0)==20)
                        click("tool52_close")
                        click("finder52_Exposure")
                        click("tool52_pin")
                        check(pref.getBoolean("keep.BRASS.Exposure",false))
                        click("tool52_pin")
                        click("tool52_close")
                        for(tool in listOf("Mode","Lens","Picture","Format","Status","Audio","QMAIN","Focus")){
                            click("finder52_"+tool)
                            waitFor(tool){find("tool52_close")?.isShown==true}
                            if(!fold && tool!="QMAIN"){
                                SystemClock.sleep(260)
                                saveWorkflowScreenshot(test,app,"Finder-"+tool+"-"+suffix)
                            }
                            if(tool=="QMAIN"){
                                saveWorkflowScreenshot(test,app,"Finder-QMAIN-"+suffix)
                                click("tool52_Skins")
                                click("tool52_skin_SIGNAL")
                                SystemClock.sleep(480)
                                saveWorkflowScreenshot(test,app,"Finder-Preview-"+suffix)
                                click("finder52_Cancel")
                                check(InterfaceSkin.active(app).finderLayout52==k)
                            }else click("tool52_close")
                        }
                    }
                }
              }finally{finish(cam)}
            }
          }
        }finally{InterfaceSkin.install(app,initial)}
    }
}
