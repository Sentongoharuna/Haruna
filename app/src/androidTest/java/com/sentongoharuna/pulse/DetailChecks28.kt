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
    val steady=Settle29()
    for(i in 0..4)check(!steady.observe(i*40L,"rear",true,120,10_000_000,2f,1.5f))
    check(!steady.observe(230,"rear",true,120,10_000_000,2f,2f))
    for(i in 1..4)check(!steady.observe(230+i*50L,"rear",true,120,10_000_000,2f,2f))
    check(steady.observe(530,"rear",true,120,10_000_000,2f,2f))
    check(!steady.observe(600,"wide",true,120,10_000_000,2f,2f))
    check(!steady.observe(700,"wide",false,120,10_000_000,2f,2f))
    val c=Colour29()
    check(c.usePhone(120,12_000_000,10_000_000,false,100))
    check(c.usePhone(640,20_000_000,4_000_000,false,100))
    check(c.usePhone(100,10_000_000,4_000_000,false,170))
    check(c.usePhone(100,10_000_000,4_000_000,true,null))
    check(!c.usePhone(100,10_000_000,4_000_000,false,100))
    check(!Detail28().finish29(c,false).recover29)
    val patch=android.graphics.Bitmap.createBitmap(120,160,android.graphics.Bitmap.Config.ARGB_8888)
    patch.eraseColor(Color.rgb(89,89,89))
    check(Room29.inspect(patch).confidence==0f)
    // A white strip pushes a 50/50 split into the bright band (median 108).
    // Exercise both sides of the dark-room guard with the same swatches.
    fun amberChart(darkRows:Int):Room29.Reading {
        for(x in 0 until 120)for(y in 0 until 160)patch.setPixel(x,y,when {
            x<4-> Color.WHITE
            y<darkRows-> Color.rgb(68,43,10)
            else->Color.rgb(145,105,27)
        })
        return Room29.inspect(patch)
    }
    val bright=amberChart(80)
    val dim=amberChart(104)
    check(bright.median==108 && bright.confidence==0f){bright.toString()}
    check(dim.median==46 && dim.confidence==1f){dim.toString()}
    patch.eraseColor(Color.rgb(187,132,90))
    check(Room29.inspect(patch).confidence==0f)
    val picture=Picture31()
    val auto=picture.plan(Detail28())
    val amber=Scene31.scan(patch)
    patch.eraseColor(Color.rgb(89,89,89))
    val grey=Scene31.scan(patch)
    check(amber.resolve(auto).tint31>grey.resolve(auto).tint31)
    check(amber.combine(grey).cast==0f && amber.resolve(picture.plan(Detail28(),false)).tint31==0)
    check(!picture.copy(bypass=255).plan(Detail28()).active)
    patch.eraseColor(Color.rgb(16,18,23))
    check(Scene31.scan(patch).resolve(auto).fine<grey.resolve(auto).fine)
    patch.eraseColor(Color.rgb(255,255,255))
    val frame=Scope31.render(patch,picture,true,true,true,true)
    check(frame.image.getPixel(0,0)!=Color.WHITE && frame.image.getPixel(7,0)==Color.WHITE)
    frame.image.recycle();frame.graph.recycle()
    patch.recycle()
    val raw=source28(test,app)
    val dir=File(app.filesDir,"evidence28").apply{mkdirs()}
    val source=TakeCheck28.inspect(app,raw)
    val adaptive40=Scene31.resolveFile(app,raw,Picture31(look=Look31.WINDOW,follow=true).plan(Detail28()))
    check(adaptive40.timeline40.size>=5 && adaptive40.timeline40.zipWithNext().all{it.first.first<it.second.first})
    check(source.count==48 && source.audioEnd!=null && !source.early && !source.hdr)
    check(source.copy(audioEnd=500000L).early)
    check(source.copy(gaps=2).alert!=null)
    val result=CompletableFuture<DevelopUgandaFivemods9DualOutputExporter.Outcome>()
    val meta=DevelopUgandaFivemods9DualOutputExporter.TakeMetadata("DU28_Detail","MAIN",System.currentTimeMillis(),
        "",null,null,null,null,null,null,null,false,brandSelection=DevelopUgandaBrandMetadataStore.Snapshot("","","","",false,emptySet()),
        detail28=Picture31(look=Look31.SAMSUNG).plan(Detail28()))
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
            hit("is17_key_picture31")
            waitFor("Picture looks"){find("p31_NATURAL")?.isShown==true}
            hit("p31_SAMSUNG")
            check(Picture31.read(app,page).look==Look31.SAMSUNG)
            hit("p31_stage5")
            check(!Picture31.read(app,page).has(5))
            hit("p31_stage5")
            hit("p31_WINDOW")
            hit("p31_follow40")
            check(Picture31.read(app,page).follow && Picture31.read(app,page).look==Look31.WINDOW)
            hit("p31_SAMSUNG")
            snap("Looks31")
            ui {
                val v=requireNotNull(find("p31_dial0"))
                v.requestRectangleOnScreen(android.graphics.Rect(0,0,v.width,v.height),true)
            }
            snap("Dials31")
            hit("p31_dial0")
            check(Picture31.read(app,page).values.first()==Look31.SAMSUNG.settings.first()+1)
            hit("p31_SAMSUNG")
            hit("p31_tab1")
            hit("p31_peak")
            hit("p31_zones")
            hit("p31_shade")
            SystemClock.sleep(1300)
            snap("Scopes31")
            hit("p31_tab2")
            snap("Capture31")
            ui {
                val v=requireNotNull(find("p31_ACTION"))
                v.requestRectangleOnScreen(android.graphics.Rect(0,0,v.width,v.height),true)
            }
            snap("Motion31")
            hit("p31_tab4")
            hit("p31_level40")
            snap("Field40")
            hit("p31_tab3")
            snap("Output31")
            if(!fold){
                hit("p31_export")
                val deadline=SystemClock.elapsedRealtime()+120000L
                while(!prefs.contains("copy31") && SystemClock.elapsedRealtime()<deadline)SystemClock.sleep(250)
                check(prefs.contains("copy31")){"Picture copy not saved"}
                val saved=Uri.parse(prefs.getString("copy31",null)!!)
                check(TakeCheck28.inspect(app,saved).count==48)
                hit("p31_tab3")
                snap("Review40")
            }
            hit("p31_close")
            waitFor("Camera restored"){cam.hasWindowFocus() && find("is17_pill")?.isShown==true}
            ui{check(requireNotNull(find("is17_pill")).performLongClick())}
            waitFor("Detail after Picture"){find("is17_key_detail28")?.isShown==true}
            hit("is17_key_detail28")
            waitFor("Capture controls"){find("d28_master")?.isShown==true}
            snap("Capture")
            hit("d28_master");check(!Detail28.read(app,page).enabled)
            hit("d28_restore");check(Detail28.read(app,page)==Detail28())
            hit("d28_colour29")
            hit("d28_balance");check(!Colour29.read(app,page).enabled)
            hit("d28_defaults29");check(Colour29.read(app,page)==Colour29())
            hit("d28_fresh");check(!Colour29.read(app,page).refresh)
            check(Colour29.read(app,DevelopUgandaCameraPage.INTERVIEW).refresh)
            hit("d28_fresh")
            hit("d28_strength55");check(Colour29.read(app,page).strength==55)
            hit("d28_defaults29")
            snap("Colour")
            hit("d28_page4")
            waitFor("Meter and range"){find("d28_read")?.isShown==true && find("d28_resolution")!=null}
            snap("Meter")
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
