package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.appwidget.AppWidgetManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.view.View
import android.widget.FrameLayout
import android.widget.RemoteViews
import java.io.File
import java.util.Locale

/** Capture real initial RemoteViews for Android picker fallbacks on a new, empty emulator only. */
internal fun capturePickers104(t:Instrumentation,c:Context){
    check(Build.MODEL.contains("sdk",true) || Build.HARDWARE in listOf("ranchu","goldfish"))
    val manager=AppWidgetManager.getInstance(c)
    await1074("Waiting for Android to register the widget providers"){
        manager.installedProviders.count{it.provider.packageName==c.packageName}==41
    }
    val all=manager.installedProviders.filter{it.provider.packageName==c.packageName}
    check(all.size==41 && all.all{manager.getAppWidgetIds(it.provider).isEmpty()})
    val root=File(c.filesDir,"picker").apply{mkdirs()}
    t.runOnMainSync{
        val root=FrameLayout(c)
        fun example():View{
            val v=RemoteViews(c.packageName,R.layout.deck104)
            Signal104.bind(c,v,-500,Skin104(),1,sample=true,feed="TRANSFER",link=Link104("Wi-Fi","Online"))
            return v.apply(c,root)
        }
        val proof=example()
        check(proof.findViewById<android.widget.TextView>(R.id.signal_label).text.contains("TRANSFER"))
        if(SignalLights.motion(c) && !c.getSystemService(android.os.PowerManager::class.java).isPowerSaveMode){
            val host=proof.findViewById<FrameLayout>(R.id.alienTrack105)
            check((host.getChildAt(0) as android.widget.ViewFlipper).childCount==6)
        }
        val fake=Any()
        Load104.cinema(fake,true)
        try{
            val quiet=example()
            check(quiet.findViewById<View>(R.id.alienTrack105).visibility==View.GONE)
            check(quiet.findViewById<View>(R.id.lamp_static).visibility==View.VISIBLE)
        }finally{Load104.cinema(fake,false)}
    }
    val report=mutableListOf("provider,width_dp,targets,findings")
    for(info in all){
        val name=info.provider.shortClassName.substringAfterLast('.')
        val sample=Picker112.sample(c,info.provider)
        val game=name=="FruitRush124"
        val monitor=name=="WorldDesk125"
        val view=if(game)FruitRush124.turn(c,700124,-1) else if(monitor)Monitor125(c,700125).view() else sample.view
        val height=sample.height
        if(!game)check(view.layoutId==Grids107.layouts[Ids126.providers.indexOf(name)+1]){"Missing dashboard for $name"}
        val styled=Picker112.sample(c,info.provider,Theme112.samples[2])
        t.runOnMainSync{
            val host=FrameLayout(c)
            val root=styled.view.apply(c,host)
            if(monitor){
                check(root.findViewById<android.widget.ImageView>(R.id.plate126).drawable!=null)
            }else if(game){
                check(root.findViewById<android.widget.ImageView>(R.id.fruitBoard124).drawable!=null)
                check(root.findViewById<View>(R.id.fruitInfo124).contentDescription.contains("Level 1"))
            }else{
                check(root.findViewById<FrameLayout>(R.id.slot112).childCount==1)
                check(root.findViewById<android.widget.ImageView>(R.id.art112).drawable!=null)
            }
        }
        fun px(dp:Int)=(dp*c.resources.displayMetrics.density).toInt()
        val b=Bitmap.createBitmap(px(366),px(height),Bitmap.Config.ARGB_8888)
        t.runOnMainSync{
            val frame=FrameLayout(c)
            val widget=view.apply(c,frame)
            if(!game){
                check(widget.findViewById<android.widget.ImageView>(R.id.plate126).drawable!=null)
                val counts=Grids107.cells[Grids107.layouts.indexOf(view.layoutId)]
                for(i in counts.indices)for(j in 0 until counts[i]){
                    val hit=widget.findViewById<View>(Ids126.hits[i][j])
                    check(hit.hasOnClickListeners() && !hit.contentDescription.isNullOrBlank() && hit.visibility==View.VISIBLE){"Missing action in $name row $i"}
                }
            }
            frame.addView(widget,FrameLayout.LayoutParams(-1,-1))
            for(w in listOf(282,450,366)){
                frame.measure(View.MeasureSpec.makeMeasureSpec(px(w),View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(b.height,View.MeasureSpec.EXACTLY))
                frame.layout(0,0,px(w),b.height)
                val result=inspect105(frame,name,w)
                if(game)check(result=="$name,$w,75,"){result}
                if(!game)check(result=="$name,$w,${Grids107.cells[Grids107.layouts.indexOf(view.layoutId)].sum()},"){result}
                report.add(result)
            }
            frame.draw(Canvas(b))
            if(name=="Clock104Widget"){
                // Require ink in both the main clock and a city time.
                for(band in listOf(110 to 188,355 to 401)){
                    var ink=0
                    for(y in band.first*b.height/427 until band.second*b.height/427 step 2){
                        for(x in (if(band.first==110)b.width/20 else b.width*36/100) until (if(band.first==110)b.width*41/100 else b.width*64/100) step 2){
                            val pixel=b.getPixel(x,y)
                            if(android.graphics.Color.red(pixel)>200 && android.graphics.Color.blue(pixel)>200)ink++
                        }
                    }
                    check(ink>70){"Blank world clock preview in band $band"}
                }
            }
        }
        File(root,"preview_"+name.lowercase(Locale.ROOT)+".png").outputStream().use{
            check(b.compress(Bitmap.CompressFormat.PNG,100,it))
        }
        b.recycle()
    }
    if(Build.VERSION.SDK_INT>=35){
        Picker112.schedule(c)
        val end=android.os.SystemClock.elapsedRealtime()+25000L
        var accepted=0
        do{
            Thread.sleep(500)
            accepted=manager.installedProviders.count{it.provider.packageName==c.packageName && it.generatedPreviewCategories and 1 != 0}
        }while(accepted<all.size && android.os.SystemClock.elapsedRealtime()<end)
        android.util.Log.i("DUDesign","Android accepted $accepted of ${all.size} previews")
        File(root,"accepted.txt").writeText("$accepted of ${all.size} previews registered")
        check(accepted>0)
    }
    check(report.size==1+3*all.size)
    File(root,"layout105.csv").writeText(report.joinToString("\n",postfix="\n"))
}
