package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View

/** Real camera activities and their existing controls, using the normal Android touch path. */
internal fun liveIslandChecks(test:Instrumentation,app:Context,fold:Boolean)=with(GuideChecks(test,app)){
    isolated {
        val suffix=if(fold)"Fold" else "Phone"
        size(if(fold)"1800x1920" else "1080x1920")
        val main=DevelopUgandaCameraPage.MAIN
        val prefs=WorkflowSetup.prefs(app)
        val shared=IslandOptions(prefs,null)
        val local=IslandOptions(prefs,main)
        val live=IslandOptions(prefs,DevelopUgandaCameraPage.LIVE)
        val old=prefs.all.filterKeys{it.startsWith("is17.")}
        fun shot(id:String){
            SystemClock.sleep(450)
            saveWorkflowScreenshot(test,app,"Island17"+id+suffix)
        }
        try{
            shared.restore()
            for(p in DevelopUgandaCameraPage.entries)IslandOptions(prefs,p).restore()
            shared.choose("audio",false);check(!live.on("audio") && !local.on("audio"))
            local.choose("audio",true);check(local.on("audio") && !live.on("audio"))
            local.restore();check(!local.on("audio"))
            shared.restore();check(local.on("audio"))
            val setup=start(CameraIslandActivity::class.java){putExtra("tab15",4);putExtra("camera15","MAIN")}
            try{
                waitFor("Live UI setup"){setup.hasWindowFocus() && find("is17_enabled")!=null}
                shot("Setup")
                click("is17_enabled");check(!local.on("enabled") && live.on("enabled"))
                click("is17_enabled")
                click("is17_position");check(local.index("position",4)==1)
                click("is15_cam1");check(live.index("position",4)==0)
                click("is15_cam0")
                local.restore()
                for((_,switches) in IslandOptions.stages)for((id,_) in switches)check(ui{find("is17_"+id)!=null})
            }finally{finish(setup)}
            for(profile in DevelopUgandaModeProfiles.all()){
                val cam=start(profile.destination){putExtra(ModeManager.PAGE,profile.page.name);putExtra(ModeManager.MODE,ShootMode.VIDEO.name)}
                try{
                    val pill="is17_pill"
                    waitFor("Live island on "+profile.page){
                        val v=find(pill) as? IslandMeter
                        cam.hasWindowFocus() && v!=null && v.isShown && v.width>0 && v.line.isNotEmpty()
                    }
                    SystemClock.sleep(950)
                    shot(profile.page.name)
                    if(profile.page==main){
                        fun press(action:Int,t:Long,dx:Float=0f,dy:Float=0f)=ui{
                            val v=requireNotNull(find(pill))
                            val e=MotionEvent.obtain(t,SystemClock.uptimeMillis(),action,v.width*.5f+dx,v.height*.5f+dy,0)
                            try{check(v.dispatchTouchEvent(e))}finally{e.recycle()}
                        }
                        fun slide(dx:Float,dy:Float){
                            val t=SystemClock.uptimeMillis()
                            press(MotionEvent.ACTION_DOWN,t)
                            press(MotionEvent.ACTION_MOVE,t,dx,dy)
                            press(MotionEvent.ACTION_UP,t,dx,dy)
                        }
                        val t=SystemClock.uptimeMillis()
                        press(MotionEvent.ACTION_DOWN,t)
                        waitFor("Hold opens island"){find("is17_panel")?.isShown==true}
                        press(MotionEvent.ACTION_UP,t)
                        waitFor("Expanded controls"){find("is17_key_settings")?.isShown==true}
                        check(ui{find("is17_key_review")!=null && find("is17_key_up")!=null})
                        shot("Open")
                        slide(0f,-app.px15(50).toFloat())
                        waitFor("Swipe collapses"){find("is17_panel")?.visibility==View.GONE}
                        slide(-app.px15(50).toFloat(),0f)
                        waitFor("Swipe changes reading"){(find(pill) as? IslandMeter)?.line?.startsWith("Zoom")==true}
                        ui{check(requireNotNull(find(pill)).performClick())}
                        waitFor("Tap expands"){find("is17_panel")?.isShown==true}
                        ui{check(requireNotNull(find("is17_key_close")).performClick())}
                        local.choose("enabled",false)
                        waitFor("Disabled locally"){find(pill)?.isShown==false}
                        local.restore()
                        waitFor("Restored defaults"){find(pill)?.isShown==true}
                    }
                }finally{finish(cam)}
            }
        }finally{
            prefs.edit().apply {
                prefs.all.keys.filter{it.startsWith("is17.")}.forEach{remove(it)}
                for((key,v) in old)when(v){is Boolean->putBoolean(key,v);is Int->putInt(key,v)}
            }.commit()
        }
    }
}
