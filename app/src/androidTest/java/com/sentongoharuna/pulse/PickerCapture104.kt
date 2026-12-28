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
    val all=manager.installedProviders.filter{it.provider.packageName==c.packageName}
    check(all.size==39 && all.all{manager.getAppWidgetIds(it.provider).isEmpty()})
    val headlines=listOf("Weather alert for the coast","Public bulletins","Local community updates",
        "World news briefing","Air travel and maritime updates","Regional weather forecast",
        "International media round-up","World news and public alerts","Satellite tracking updates",
        "Source availability","Community reports","Local headlines","Daily briefing")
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
        val k=Deck104.providers.indexOfFirst{it.simpleName==name}
        val panel=World103.panels.indexOfFirst{it.simpleName==name}
        val field=FieldWidgetKind.entries.firstOrNull{it.provider.simpleName==name}
        val id=-500
        val tile=Tiles106.providers.indexOfFirst{it.simpleName==name}
        val h=intArrayOf(216,204,216).getOrNull(tile)?:0
        val personal=Personal111.types.indexOfFirst{it.simpleName==name}
        val view:RemoteViews=when{
            personal>=0->Personal111.render(c,id,personal,true)
            tile>=0 -> {
                val now=System.currentTimeMillis()
                Tiles106.render(c,id,tile,TilePrefs106(caption="Countdown",start=now-7200000,end=now+3600000),TileSize106(366,h),true)
            }
            k==8 -> DialWidget103.render(c,id,"",skin=Skin104())
            k>=0 -> Deck104.render(c,id,k,Skin104(),sample=true)
            panel>=0 -> {
                val rows=listOf(News103(headlines[panel],level=if(panel==0)2 else 1,lat=0.32,lon=32.58),
                    News103("More updates from the region",level=1,lat=-1.28,lon=36.82))
                val data=listOf(Bulletin103("Sample",rows,System.currentTimeMillis(),false),
                    Bulletin103("Second source",emptyList(),System.currentTimeMillis(),false))
                World103.render(c,id,panel,data,true)
            }
            field==FieldWidgetKind.PHOTO -> PhotoWidget.views(c,id,false,3)
            field!=null->FieldWidgets.views(c,field,id)
            name=="ModeWidget"->ModeFaces.views(c,id,false,2)
            name=="DeskWidget86"->DeskWidget86.render(c,2)
            name=="MonitorWidget58"->{
                val cam=Panel58.camera(c,id)
                Panel58.views(c,id,cam,Panel58.page(c,id),1,Field58.read(c,cam))
            }
            else->error(name)
        }
        val height=when{
            tile>=0->h
            k==8->416
            k>=0 || panel>=0->252
            field!=null && field!=FieldWidgetKind.PHOTO->192
            else->248
        }
        fun px(dp:Int)=(dp*c.resources.displayMetrics.density).toInt()
        val b=Bitmap.createBitmap(px(366),px(height),Bitmap.Config.ARGB_8888)
        t.runOnMainSync{
            val frame=FrameLayout(c)
            val widget=view.apply(c,frame)
            frame.addView(widget,FrameLayout.LayoutParams(-1,-1))
            for(w in listOf(282,450,366)){
                frame.measure(View.MeasureSpec.makeMeasureSpec(px(w),View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(b.height,View.MeasureSpec.EXACTLY))
                frame.layout(0,0,px(w),b.height)
                report.add(inspect105(frame,name,w))
            }
            frame.draw(Canvas(b))
        }
        File(root,"preview_"+name.lowercase(Locale.ROOT)+".png").outputStream().use{
            check(b.compress(Bitmap.CompressFormat.PNG,100,it))
        }
        b.recycle()
    }
    check(report.size==118)
    File(root,"layout105.csv").writeText(report.joinToString("\n",postfix="\n"))
}
