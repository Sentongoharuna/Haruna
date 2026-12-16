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
            for(j in 1..40){
                ui{a.go(j)}
                val was=Studio19.on(app,Cam19.MAIN,j)
                if(!was)press("switch")
                check(ui{find("fs19_switch")?.isShown==true && find("fs19_restore")!=null})
                if(!was)press("restore")
            }
            ui{a.go(0)};press("stage4");shot("Review")
            if(!fold){
                val file=java.io.File(a.cacheDir,"studio19-clip.mp4")
                test.context.assets.open("clarity-chart.mp4").use{input->file.outputStream().use{out->input.copyTo(out)}}
                val u=android.net.Uri.fromFile(file)
                try{
                    check(EngineIndex.items.size==40 && EngineIndex.groups.flatMap{it.toList()}==(41..80).toList())
                    val f=EngineMedia.frame(a,u,500,288)
                    val m=EngineImage.merge(listOf(f,f,f),55)
                    check(m.width==f.width && m.height==f.height && m.getPixel(20,20)==f.getPixel(20,20))
                    check(EngineImage.zones(m).lines().size==5)
                    check(EngineMedia.times(a,u).size>=20)
                    check(EngineMedia.flicker(a,u).isFinite())
                    f.recycle();m.recycle()
                    StudioMedia19.scan(a,u,false)
                    StudioMedia19.proxy(a,u)
                    val proxy=requireNotNull(a.uri("proxy"))
                    val read=ClarityExport.info(a,proxy)
                    check(read.audio && read.duration>=1500 && maxOf(read.w,read.h)<=640)
                    check(ClarityExport.info(a,u).duration in 1950L..2050L)
                    val edit=DevelopUgandaTranscriptArchiveEntry("a","MAIN",u,"",listOf(
                        DevelopUgandaCaptionCue(1,0,600,"one"),
                        DevelopUgandaCaptionCue(2,1000,1800,"two")
                    ),null,emptyList())
                    StudioMedia19.edit(a,edit,"2,1")
                    val cut=requireNotNull(a.uri("copy34"))
                    val edited=ClarityExport.info(a,cut)
                    check(edited.duration in 1250L..1650L && edited.audio)
                    a.contentResolver.delete(cut,null,null);a.set("copy34","")
                    android.util.Log.i("DU_Screen","Checked QC scan and proxy audio, size and duration • "+read.summary)
                    a.contentResolver.delete(proxy,null,null)
                    a.set("proxy","");a.set("proxyFor","")
                }finally{file.delete()}
            }
        }finally{finish(a)}
        if(!fold){
            val activity=start(StudioRecordActivity::class.java){putExtra("p",0);putExtra("n",23)}
            try{
                fun key()=(find("fs19_shutter") as? android.widget.Button)?.text?.toString().orEmpty()
                fun line()=(find("fs19_status") as? android.widget.TextView)?.text?.toString().orEmpty()
                waitFor("Arm recorder"){key().startsWith("Arm")}
                press("shutter")
                waitFor("Encoder or unavailable report"){key()=="Record" || key()=="Try again"}
                if(ui{key()=="Record"}){
                    SystemClock.sleep(3600)
                    shot("Armed")
                    press("shutter")
                    waitFor("Saving rolling buffer"){key()=="Stop and save"}
                    SystemClock.sleep(1700);shot("Recording")
                    press("shutter")
                    waitFor("Saved field take"){line().startsWith("Saved on phone")}
                    val u=requireNotNull(VideoReport.lastUri(app,Cam19.MAIN))
                    val details=ClarityExport.info(app,u)
                    check(details.duration>=1800 && details.w>0 && details.h>0)
                    val r=android.media.MediaMetadataRetriever()
                    try{
                        r.setDataSource(app,u)
                        val b=requireNotNull(r.getFrameAtTime(300000L,android.media.MediaMetadataRetriever.OPTION_CLOSEST))
                        b.recycle()
                    }finally{r.release()}
                    android.util.Log.i("DU_Screen","Pre-roll decoded • "+details.duration+" ms • "+details.summary)
                    shot("Saved")
                }else{
                    android.util.Log.i("DU_Screen","Emulator unavailable • "+ui{line()})
                    shot("Unavailable")
                }
            }finally{finish(activity)}
        }
    }
}
