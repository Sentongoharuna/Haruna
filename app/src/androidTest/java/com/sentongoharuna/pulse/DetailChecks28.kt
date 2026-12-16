package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.graphics.Color
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.SystemClock
import java.io.File
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import kotlin.math.abs

private fun source28(test:Instrumentation,app:Context):Uri{
    val f=File(app.filesDir,"detail-chart.mp4")
    test.context.assets.open("clarity-chart.mp4").use{input->f.outputStream().use{input.copyTo(it)}}
    return Uri.fromFile(f)
}

internal fun checkDetail28(test:Instrumentation,app:Context){
    val raw=source28(test,app)
    val dir=File(app.filesDir,"evidence28").apply{mkdirs()}
    val source=TakeCheck28.inspect(app,raw)
    check(source.count==48 && source.audioEnd!=null && !source.early && !source.hdr)
    check(source.copy(audioEnd=500000L).early)
    check(source.copy(gaps=2).alert!=null)
    val result=CompletableFuture<DevelopUgandaFivemods9DualOutputExporter.Outcome>()
    val meta=DevelopUgandaFivemods9DualOutputExporter.TakeMetadata("DU28_Detail","MAIN",System.currentTimeMillis(),
        "",null,null,null,null,null,null,null,false,brandSelection=DevelopUgandaBrandMetadataStore.Snapshot("","","","",false,emptySet()),
        detail28=Detail28())
    test.runOnMainSync {
        DevelopUgandaFivemods9DualOutputExporter(app,{false}){result.complete(it)}.enqueue(raw,meta)
    }
    val outcome=result.get(230,TimeUnit.SECONDS)
    val uri=requireNotNull(outcome.brandUri){outcome.detail}
    val check=TakeCheck28.inspect(app,uri)
    check(check.count==source.count && check.audioEnd!=null && !check.early && abs(check.span-source.span)<2000)
    check(TakeCheck28.inspect(app,raw)==source)
    val file=File(dir,"Detail28.mp4")
    requireNotNull(app.contentResolver.openInputStream(uri)).use{input->file.outputStream().use{input.copyTo(it)}}
    fun still(u:Uri)=MediaMetadataRetriever().let{v->
        try{v.setDataSource(app,u);requireNotNull(v.getFrameAtTime(500000,MediaMetadataRetriever.OPTION_CLOSEST))}
        finally{v.release()}
    }
    val old=still(raw);val new=still(uri)
    check(old.width==new.width && old.height==new.height)
    var diff=0L;var samples=0
    for(y in old.height/4 until 3*old.height/4 step 2)for(x in old.width/4 until 3*old.width/4 step 2){
        diff+=abs(Color.green(new.getPixel(x,y))-Color.green(old.getPixel(x,y))).toLong();samples++
    }
    val delta=diff.toDouble()/samples
    File(dir,"checks.txt").writeText("Original\n"+source.display()+"\nDelivery\n"+check.display()+"\nMean absolute green change in centre = "+delta)
    check(delta>1.0){"No measurable change in the test chart"}
    old.recycle();new.recycle()
}

internal fun uiDetail28(test:Instrumentation,app:Context,fold:Boolean)=with(GuideChecks(test,app)){
    isolated {
        val suffix=if(fold)"Fold" else "Phone"
        size(if(fold)"1800x1920" else "1080x1920")
        val page=DevelopUgandaCameraPage.MAIN
        val prefs=Detail28.prefs(app,page)
        prefs.edit().clear().apply()
        val cam=start(DevelopUgandaModeProfiles.forPage(page).destination){
            putExtra(ModeManager.PAGE,page.name);putExtra(ModeManager.MODE,ShootMode.VIDEO.name)
        }
        try{
            fun snap(label:String){SystemClock.sleep(500);saveWorkflowScreenshot(test,app,"Detail28"+label+suffix)}
            fun hit(id:String){
                waitFor(id){find(id)?.isEnabled==true}
                ui{check(requireNotNull(find(id)).performClick())}
            }
            val u=source28(test,app)
            prefs.edit().putString("source",u.toString()).putString("report",TakeCheck28.inspect(app,u).display()).apply()
            waitFor("Main camera"){cam.hasWindowFocus() && find("is17_pill")?.isShown==true}
            SystemClock.sleep(950)
            ui{check(requireNotNull(find("is17_pill")).performLongClick())}
            waitFor("Video shortcut"){find("is17_key_detail28")?.isShown==true}
            snap("Island")
            hit("is17_key_detail28")
            waitFor("Capture controls"){find("d28_master")?.isShown==true}
            snap("Capture")
            hit("d28_master");check(!Detail28.read(app,page).enabled)
            hit("d28_restore");check(Detail28.read(app,page)==Detail28())
            hit("d28_page1");hit("d28_Interior")
            check(Detail28.read(app,page).light==76 && Detail28.read(app,DevelopUgandaCameraPage.INTERVIEW).light!=76)
            snap("Finish")
            hit("d28_page2")
            waitFor("Review"){find("d28_render")?.isShown==true}
            if(!fold){
                hit("d28_render")
                val until=SystemClock.elapsedRealtime()+100000
                while(prefs.getString("copy",null)==null && SystemClock.elapsedRealtime()<until)SystemClock.sleep(300)
                val saved=Uri.parse(requireNotNull(prefs.getString("copy",null)){"Copy not saved"})
                check(TakeCheck28.inspect(app,saved).count==48)
                hit("d28_copy")
            }
            SystemClock.sleep(900);snap("Review")
            hit("d28_close")
            waitFor("Back to camera"){cam.hasWindowFocus() && find("d28_close")==null}
        }finally{finish(cam);prefs.edit().clear().apply()}
    }
}
