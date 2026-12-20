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
            close("path56_search")
        }finally{finish(hub)}
    }
}
