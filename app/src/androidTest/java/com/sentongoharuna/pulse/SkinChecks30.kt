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
              k.applyTo(selected)
              InterfaceSkin.install(app,selected)
              val cam=start(DevelopUgandaModeProfiles.forPage(page).destination){
                putExtra(ModeManager.PAGE,page.name);putExtra(ModeManager.MODE,ShootMode.VIDEO.name)
              }
              try{
                val name="Grid-"+page.name+"-"+k.name+"-"+suffix
                val root=cam.window.decorView
                val shutter=if(page==DevelopUgandaCameraPage.LIVE)"du_live_shutter" else "gi4_professional_record_tally"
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
                  cam.hasWindowFocus() && root.findViewWithTag<View>("sk30_zoom")?.isShown==true &&
                    (root.findViewWithTag<View>(shutter)?.width?:0)>0
                }
                SystemClock.sleep(1400)
                ui{
                  check(InterfaceSkin.active(app).instrument30==k)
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
                  walk(root)
                  report.appendText(name+"|"+visible.size+"|"+visible.joinToString("|")+"\n")
                }
                saveWorkflowScreenshot(test,app,name)
                // extra checks
              }finally{finish(cam)}
            }
          }
        }finally{InterfaceSkin.install(app,initial)}
    }
}
