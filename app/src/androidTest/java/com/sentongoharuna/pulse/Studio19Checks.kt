package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.os.SystemClock
import android.graphics.*
import android.widget.EditText

internal fun studio19Checks(test:Instrumentation,app:Context,fold:Boolean)=with(GuideChecks(test,app)){
    isolated{
        val suffix=if(fold)"Fold" else "Phone"
        size(if(fold)"1800x1920" else "1080x1920")
        val a=start(FieldStudioActivity::class.java){putExtra("p",0)} as FieldStudioActivity
        fun shot(label:String){SystemClock.sleep(450);saveWorkflowScreenshot(test,app,"Studio19"+label+suffix)}
        fun press(id:String){ui{check(requireNotNull(find("fs19_"+id)).performClick())}}
        try{
            waitFor("Field Studio loaded"){a.hasWindowFocus() && find("fs19_query")!=null}
            check(Studio19.catalogue.size==40 && Studio19.routes(a).size==40)
            val b=Bitmap.createBitmap(128,128,Bitmap.Config.ARGB_8888)
            b.eraseColor(Color.BLACK);check(StudioLive19.analyse(b).shadow==100)
            for(y in 0..127)if(y%12<6)for(x in 0..127)b.setPixel(x,y,Color.WHITE)
            check(StudioLive19.analyse(b).band);b.recycle()
            shot("Home")
            ui{(find("fs19_query") as EditText).setText("video too dark")}
            waitFor("Dark video fix"){find("fs19_card8")!=null && find("fs19_card23")==null}
            shot("Search");press("card8");shot("Exposure")
            val initial=Studio19.on(app,Cam19.MAIN,8)
            val other=Studio19.on(app,Cam19.INTERVIEW,8)
            press("switch")
            check(Studio19.on(app,Cam19.MAIN,8)!=initial && Studio19.on(app,Cam19.INTERVIEW,8)==other)
            press("restore");check(Studio19.on(app,Cam19.MAIN,8)==initial)
            for((i,name) in listOf(6 to "Pins",20 to "Focus",30 to "Script",13 to "Formats",31 to "Broadcast",36 to "Mix",39 to "Delivery")){
                ui{a.go(i)}
                val on=Studio19.on(app,Cam19.MAIN,i)
                if(!on)press("switch")
                shot(name)
                if(!on)press("restore")
            }
            ui{a.go(0)};press("stage4");shot("Review")
            if(!fold){
                val file=java.io.File(a.cacheDir,"studio19-clip.mp4")
                test.context.assets.open("clarity-chart.mp4").use{input->file.outputStream().use{out->input.copyTo(out)}}
                val u=android.net.Uri.fromFile(file)
                try{
                    StudioMedia19.scan(a,u,false)
                    StudioMedia19.proxy(a,u)
                    val proxy=requireNotNull(a.uri("proxy"))
                    val read=ClarityExport.info(a,proxy)
                    check(read.audio && read.duration>=1500 && maxOf(read.w,read.h)<=640)
                    check(ClarityExport.info(a,u).duration in 1950L..2050L)
                    android.util.Log.i("DU_Screen","Checked QC scan and proxy audio, size and duration • "+read.summary)
                    a.contentResolver.delete(proxy,null,null)
                    a.set("proxy","");a.set("proxyFor","")
                }finally{file.delete()}
            }
        }finally{finish(a)}
    }
}
