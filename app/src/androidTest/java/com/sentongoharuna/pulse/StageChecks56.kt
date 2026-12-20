package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.os.SystemClock
import android.widget.EditText
import android.widget.TextView

internal fun path56(test:Instrumentation,app:Context,fold:Boolean)=with(GuideChecks(test,app)){
    isolated{
        val suffix=if(fold)"Fold" else "Phone"
        size(if(fold)"1800x1920" else "1080x1920")
        for(name in listOf("silence56.m4a","tone56.m4a")){
            val sample=java.io.File(app.cacheDir,name)
            try{
                test.context.assets.open(name).use{src->sample.outputStream().use{dst->src.copyTo(dst)}}
                val result=requireNotNull(AudioProof56.decode(app,android.net.Uri.fromFile(sample)))
                check(result.count>80000)
                if(name.startsWith("silence"))check(result.peak==0.0)
                else check(result.peak in 0.08..0.3 && result.thirds.all{it>0.08} && result.rms>0.06)
                android.util.Log.i("DU_DESIGN",name+" "+result.label())
            }finally{sample.delete()}
        }
        val hub=start(DevelopUgandaGeneralHubActivity::class.java){
            action=DevelopUgandaGeneralHubActivity.ACTION_WORKFLOW
            putExtra(ProductionPath56.extra,"Home")
        }
        try{
            fun shot(name:String){SystemClock.sleep(480);saveWorkflowScreenshot(test,app,"Path56"+name+suffix)}
            waitFor("checklist"){find("path56_search")?.isShown==true}
            ui{
                check(ProductionPath56.picture(hub).size==120)
                check(Studio19.routes(hub).size==40 && EngineIndex.routes(hub).size==60)
                check(NumberedToolSetup.titles.size==12)
            }
            for(stage in ProductionPath56.stages){
                click("path56_go_"+stage)
                waitFor(stage){find("path56_item_0")?.isShown==true}
                shot(stage)
            }
            click("path56_settings")
            click("path56_opt_read")
            check(!WorkflowSetup.prefs(app).getBoolean("path56.Deliver.read",true))
            shot("Options")
            click("path56_inherit")
            waitFor("restored"){!WorkflowSetup.prefs(app).contains("path56.Deliver.read") && find("path56_opt_read")==null}
            click("path56_scope")
            ui{(find("path56_search") as EditText).setText("Picture 101")}
            waitFor("single result"){(find("path56_item_0")as? TextView)?.text?.contains("Picture 101")==true}
            shot("Found")
            click("path56_edit_0")
            click("path56_pin")
            click("path56_done")
            val note="Check the scene " + suffix
            ui{(find("path56_note") as EditText).setText(note)}
            click("path56_save")
            shot("Detail")
            close("path56_pin")
            waitFor("saved detail closed"){find("path56_pin")==null}
            click("path56_edit_0")
            waitFor("saved note"){(find("path56_note")as? EditText)?.text?.toString()==note}
            close("path56_pin")
            click("path56_files")
            waitFor("take files"){find("files56_state")!=null}
            shot("Files")
            close("files56_state")
            val mode=DevelopUgandaModeProfiles.selected(app)
            val before=Studio41.on(app,mode.page,101)
            val monitor=test.addMonitor(mode.destination.name,null,false)
            try{
                click("path56_item_0")
                val editor=requireNotNull(test.waitForMonitorWithTimeout(monitor,15000))
                try{
                    waitFor("Picture Studio switch 101"){find("p31_switch101")?.isShown==true}
                    check(Studio41.on(app,mode.page,101)==before)
                    shot("Control")
                }finally{finish(editor)}
            }finally{test.removeMonitor(monitor)}
        }finally{finish(hub)}
    }
}
