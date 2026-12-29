package com.sentongoharuna.pulse

import android.app.Activity
import android.view.Gravity
import android.view.View
import android.widget.*

internal fun widgetProof103(a:Activity,ui:(()->Unit)->Unit,shot:(String)->Unit){
    val parsed=WorldFeeds103.parse(WorldFeeds103.BBC,"""<rss><channel><item><title>Storm warning</title><link>https://example.org/</link></item></channel></rss>""")
    check(parsed.single().level==1)
    check(Session951.delivery(a).isNotEmpty())
    val phone=DeskWidget86.launch(a,"phone")
    check(phone.component?.className==DuPhone76::class.java.name && phone.getIntExtra("tab",-1)==2)
    val pm=a.packageManager
    check(pm.getActivityInfo(phone.component!!,0).taskAffinity==a.packageName+".phone")
    lateinit var holder:FrameLayout
    ui{
        holder=FrameLayout(a)
        val flat=Theme112(pattern=9,line=3,interval=4)
        val raised=Studio112.art(a,flat.copy(relief=1),320,180)
        val inset=Studio112.art(a,flat.copy(relief=2),320,180)
        check(!raised.sameAs(inset))
        check(!raised.sameAs(Studio112.art(a,flat.copy(relief=1,light=135),320,180)))
        check(Studio112.art(a,flat,320,180).sameAs(Studio112.art(a,flat.copy(relief=1,depth=0),320,180)))
        val items=listOf("Wind · 12 km/h","Rain · 35%","Rain · 35%").map{Ticker113.Entry(it)}
        for(layout in listOf(R.layout.deck104,R.layout.du_world103,R.layout.tile106,R.layout.page108,R.layout.du_phone103)){
            val v=RemoteViews(a.packageName,layout)
            check(!Ticker113.fits(a,v,Frame108(360,94)))
            check(Ticker113.fits(a,v,Frame108(360,800)))
            Ticker113.bind(a,v,items,true)
            val card=v.apply(a,holder)
            val reel=card.findViewById<ViewFlipper>(R.id.reel113)
            check(reel.childCount==2 && reel.inAnimation!=null && reel.outAnimation!=null)
            reel.showNext()
            check(reel.currentView.findViewById<TextView>(R.id.news113).text=="Rain · 35%")
            val still=RemoteViews(a.packageName,layout)
            Ticker113.bind(a,still,items,false)
            still.reapply(a,card)
            check(reel.childCount==0 && reel.visibility==View.GONE)
            check(card.findViewById<FrameLayout>(R.id.fixed113).childCount==1)
        }
        val flash=RemoteViews(a.packageName,R.layout.deck104)
        Alien105.animate(a,flash,-500,Rings104(),0xff00cf78.toInt(),true,activity=true)
        val lights=flash.apply(a,holder).findViewById<FrameLayout>(R.id.alienLamp105)
        if(lights.visibility==View.VISIBLE){
            val phases=lights.getChildAt(0) as ViewFlipper
            check(phases.childCount==6)
            for(i in 0 until phases.childCount){
                val lamp=(phases.getChildAt(i) as ImageView).drawable as android.graphics.drawable.BitmapDrawable
                val b=lamp.bitmap
                val pixel=b.getPixel(b.width/2,b.height/2)
                check(android.graphics.Color.red(pixel) in 160..190 &&
                    android.graphics.Color.green(pixel)<10 && android.graphics.Color.blue(pixel)<35)
            }
        }
        val edge=MusicEdge63(a)
        val image=android.graphics.Bitmap.createBitmap(1153,64,android.graphics.Bitmap.Config.ARGB_8888)
        try{
            edge.visibility=View.VISIBLE
            edge.layout(0,0,image.width,image.height)
            edge.draw(android.graphics.Canvas(image))
            val row=IntArray(image.width)
            for(y in 0 until image.height){
                image.getPixels(row,0,row.size,0,y,row.size,1)
                check(row.all{it==0}){"Silent visualiser obscures camera icons"}
            }
        }finally{image.recycle()}
    }
    val density=a.resources.displayMetrics.density
    fun dp(v:Int)=(density*v).toInt()
    val width=minOf(dp(396),a.resources.displayMetrics.widthPixels-dp(24))
    fun card(remote:RemoteViews,h:Int,offset:Int):View{
        val child=remote.apply(a,holder)
        holder.addView(child,FrameLayout.LayoutParams(width,dp(h),Gravity.CENTER))
        child.translationY=dp(offset).toFloat()
        return child
    }
    ui{
        holder.setBackgroundColor(0xff203d47.toInt())
        holder.translationZ=dp(150).toFloat()
        a.addContentView(holder,FrameLayout.LayoutParams(-1,-1))
        val panel=card(DialWidget103.render(a,701,"+256000"),410,0)
        check(panel.findViewById<TextView>(R.id.d103number).text.toString()=="••••000")
        check(panel.findViewById<View>(R.id.d103call).hasOnClickListeners())
        for(key in listOf(R.id.messages110,R.id.fav110,R.id.du110)) check(panel.findViewById<View>(key).hasOnClickListeners())
    }
    try{
        Thread.sleep(500)
        shot("Dial103")
        ui{
            holder.removeAllViews()
            val launch=Page108.key(a,770,"refresh")
            val examples=listOf(Frame108(64,64),Frame108(142,138),Frame108(354,60),Frame108(320,135),Frame108(500,278))
            for(f in examples){
                val tile=Instrument108.draw(a,770,f,Format108(),Mark107.SHIELD,Skin104(),"VPN","Profile needed","No configuration",
                    launch,launch,"Profile" to launch,"Traffic" to launch,sky76)
                val layout=FrameLayout(a)
                val v=tile.apply(a,layout)
                layout.addView(v,FrameLayout.LayoutParams(-1,-1))
                layout.measure(View.MeasureSpec.makeMeasureSpec(dp(f.w),View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(dp(f.h),View.MeasureSpec.EXACTLY))
                layout.layout(0,0,dp(f.w),dp(f.h))
                check(v.findViewById<View>(R.id.body108).hasOnClickListeners())
                check(v.findViewById<View>(R.id.alienLamp105).visibility==View.GONE)
                check((v.findViewById<View>(R.id.solo108).visibility==View.VISIBLE)==(f.w==64))
                check(v.findViewById<View>(R.id.lamp_static).visibility==View.VISIBLE)
                if(f.rail){
                    val left=v.findViewById<View>(R.id.left108)
                    val right=v.findViewById<View>(R.id.right108)
                    check(left.hasOnClickListeners() && left.width>=dp(42) && right.width>=dp(42))
                    check(right.hasOnClickListeners() && left.right<=right.left)
                    val detail=Page108.draw(a,770,Page108.Section("Traffic","Connected","Wi-Fi","Sync",launch),1,3,f).apply(a,layout)
                    for(key in listOf(R.id.back108,R.id.text108,R.id.next108,R.id.do108))
                        check(detail.findViewById<View>(key).hasOnClickListeners())
                }
                tile.reapply(a,v)
            }
            val copyA=8900001
            val copyB=8900002
            try{
                Deck104.prefs(a).edit().putInt("speed109.$copyA",1).putInt("speed109.$copyB",3)
                    .putInt("key109.$copyA.order",1).putInt("key109.$copyB.order",2).apply()
                check(Phone108.group(a,copyA)==1 && Phone108.group(a,copyB)==3)
                check(Phone108.copyOption(a,copyA,"order")==1 && Phone108.copyOption(a,copyB,"order")==2)
                Phone108.clearCopy(a,copyA)
                check(Phone108.group(a,copyB)==3 && Phone108.copyOption(a,copyB,"order")==2)
            }finally{Phone108.clearCopy(a,copyA);Phone108.clearCopy(a,copyB)}
            val page=Page108.draw(a,770,Page108.Section("Connection","Wi-Fi   ·   Online","Device route","Refresh",launch),1,3,Frame108(330,212))
            val v=card(page,212,0)
            for(key in listOf(R.id.back108,R.id.prev108,R.id.next108,R.id.do108,R.id.refresh108))
                check(v.findViewById<View>(key).hasOnClickListeners())
        }
        ui{
            holder.removeAllViews()
            val fast=card(DialWidget103.render(a,701,"",speed=true),420,0)
            check(fast.findViewById<TextView>(R.id.phone_fast).text=="Keypad")
            check(fast.findViewById<View>(R.id.phone_last).hasOnClickListeners())
        }
        Thread.sleep(500)
        shot("Speed104")
        val demo=listOf(Bulletin103("Demo",listOf(
            News103("Kampala · Morning bulletin from the city desk",lat=0.32,lon=32.58),
            News103("Weather outlook · East Africa",level=1,lat=-2.0,lon=39.0)),System.currentTimeMillis(),false))
        ui{
            holder.removeAllViews()
            for(k in World103.labels.indices){
                val v=World103.render(a,702+k,k,demo,true).apply(a,holder)
                check(v.findViewById<ImageView>(R.id.mark107).drawable!=null)
                check(v.findViewById<View>(R.id.mark107).contentDescription==Orbit107.world[k].label)
                check(v.findViewById<View>(R.id.wm103refresh).hasOnClickListeners())
            }
            card(World103.render(a,710,12,demo,true),242,-124)
            card(World103.render(a,711,11,demo,true),222,124)
        }
        Thread.sleep(500)
        shot("World103")
        ui{
            holder.removeAllViews()
            val now=System.currentTimeMillis()
            val feed=Tracks115.sample(now).single()
            val radar=card(World103.render(a,706,4,listOf(feed),true),264,0)
            for(key in listOf(R.id.scope115,R.id.watch115,R.id.wm103page)){
                val item=radar.findViewById<View>(key)
                check(item.visibility==View.VISIBLE && item.hasOnClickListeners())
            }
        }
        Thread.sleep(500)
        shot("Radar115")
        ui{
            holder.removeAllViews()
            val now=System.currentTimeMillis()
            val feed=Tracks115.sample(now).single()
            val b=Scope115.plot(a,false,feed.records,feed,feed.records.first(),now,true,true)
            val size=minOf(holder.width,holder.height,dp(515))
            holder.addView(ImageView(a).apply{setImageBitmap(b)},FrameLayout.LayoutParams(size,size,Gravity.CENTER))
        }
        Thread.sleep(500)
        shot("Scope115")
        ui{
            holder.removeAllViews()
            val sky=demo.map{it.copy(records=listOf(News103("Orbital tracking bulletin",level=1)))}
            val weather=demo.map{it.copy(records=listOf(News103("Weather outlook for East Africa",level=1)))}
            card(World103.render(a,708,8,sky,true),238,-128)
            card(World103.render(a,705,5,weather,true),238,128)
            for(icon in Mark107.entries)check(Orbit107.emblem(icon).width==96)
        }
        Thread.sleep(500)
        shot("Orbit107")
        fun deck(kind:Int,page:Int=0,skin:Skin104=Skin104())=Deck104.render(a,900+kind,kind,skin,page,sample=true)
        ui{
            holder.removeAllViews()
            for(kind in 0..8){
                val view=deck(kind,if(kind==8)1 else 0).apply(a,holder)
                check(view.findViewById<View>(R.id.deck_edit).hasOnClickListeners())
                check(view.findViewById<View>(R.id.deck_next).hasOnClickListeners())
            }
            check(Skin104.read(Skin104(2,85,16).save())==Skin104(2,85,16))
            card(deck(4),258,-136)
            card(deck(5,0,Skin104(tone=1)),258,136)
        }
        Thread.sleep(500)
        shot("Deck104")
        ui{
            holder.removeAllViews()
            val style=Skin104(tone=3,source=3,firstCamera=6,secondZone=13,unread=true,icons=false,fahrenheit=true)
            check(Skin104.read(style.save())==style)
            val custom=deck(3,0,style).apply(a,holder)
            check(custom.findViewById<TextView>(R.id.deck_row0).text.contains("Cinematic"))
            val production=card(deck(4,1,Skin104(tone=2)),260,-136)
            val health=card(deck(5,1,Skin104(tone=3)),260,136)
            check(health.findViewById<TextView>(R.id.deck_row0).text.contains("RAM"))
            check(production.findViewById<TextView>(R.id.deck_row3).text.contains("shots left"))
        }
        Thread.sleep(500)
        shot("Details104")
        ui{
            holder.removeAllViews()
            val shortcuts=card(deck(3),256,-134)
            val extras=card(deck(3,1,Skin104(tone=2)),256,134)
            check(shortcuts.findViewById<TextView>(R.id.deck_row0).text.toString().contains("Main",true))
            check(extras.findViewById<TextView>(R.id.deck_row2).text.toString().contains("Cinematic"))
        }
        Thread.sleep(500)
        shot("Camera104")
        ui{
            holder.removeAllViews()
            card(deck(2,0,Skin104(zone=1)),270,-140)
            card(deck(2,0,Skin104(tone=3,zone=3,analog=true)),270,140)
        }
        Thread.sleep(500)
        shot("Clock104")
        ui{
            holder.removeAllViews()
            card(deck(8,1,Skin104(tone=2)),260,-136)
            card(deck(1),260,136)
        }
        Thread.sleep(500)
        shot("Phone104")
        ui{
            holder.removeAllViews()
            val net=card(deck(9),265,-137)
            check(net.findViewById<View>(R.id.signal_lamp).hasOnClickListeners())
            check(net.findViewById<View>(R.id.signal_line).visibility==View.VISIBLE)
            val totals=card(deck(9,1),265,137)
            check(totals.findViewById<TextView>(R.id.deck_row0).text.contains("Device since boot"))
            val original=deck(9,0,Skin104(signals=false)).apply(a,holder)
            check(original.findViewById<View>(R.id.signal_line).visibility==View.GONE)
            check(!Skin104.read(Skin104(signals=false).save()).signals)
        }
        Thread.sleep(500)
        shot("Internet104")
        ui{
            holder.removeAllViews()
            val diag=card(deck(9,2),260,-135)
            check(diag.findViewById<TextView>(R.id.deck_row3).text.contains("Connection settings"))
            check(diag.findViewById<View>(R.id.signal_label).hasOnClickListeners())
            val monitor=card(World103.render(a,711,11,demo,true),260,135)
            check(monitor.findViewById<View>(R.id.wm104nextStory).visibility==View.VISIBLE)
            check(monitor.findViewById<View>(R.id.wm104nextStory).hasOnClickListeners())
        }
        Thread.sleep(420)
        shot("Diagnostics105")
        lateinit var rings:android.app.Dialog
        ui{rings=a.rings104{error("Unexpected Apply")}}
        try{
            Thread.sleep(520)
            shot("Rings105")
        }finally{ui{rings.dismiss()}}
        ui{
            holder.removeAllViews()
            val slim=card(World103.render(a,711,7,demo,true,130),130,0)
            check(slim.findViewById<View>(R.id.signal_line).visibility==View.GONE)
            check(slim.findViewById<View>(R.id.wm103globe).visibility==View.GONE)
            check(slim.findViewById<View>(R.id.wm103next).hasOnClickListeners())
        }
        val now=System.currentTimeMillis()
        val demoTime=TilePrefs106(caption="Studio call",start=now-7200000,end=now+3600000)
        ui{
            holder.removeAllViews()
            val vpn=card(Tiles106.render(a,-51,0,TilePrefs106(),TileSize106(366,205),true),205,-177)
            check(vpn.findViewById<ImageView>(R.id.vpnPaint126).drawable!=null)
            check(vpn.findViewById<View>(R.id.tile_body).hasOnClickListeners())
            val timer=card(Tiles106.render(a,-52,1,demoTime,TileSize106(366,192),true),192,30)
            check(timer.findViewById<View>(R.id.tile_timer).visibility==View.VISIBLE)
            check(timer.findViewById<View>(R.id.tile_edit).hasOnClickListeners())
            val cal=card(Tiles106.render(a,-53,2,TilePrefs106(),TileSize106(366,144),true),144,207)
            check(cal.findViewById<View>(R.id.tile_figure).visibility==View.VISIBLE)
        }
        Thread.sleep(450)
        shot("Tiles106")
        ui{
            holder.removeAllViews()
            val vpn=card(Tiles106.render(a,-51,0,TilePrefs106(theme=6),TileSize106(366,80),true),80,-222)
            check(vpn.findViewById<View>(R.id.vpnTrack126).visibility==View.GONE)
            check(vpn.findViewById<View>(R.id.tile_actions).visibility==View.GONE)
            card(Tiles106.render(a,-52,1,demoTime.copy(theme=2),TileSize106(366,130),true),130,-107)
            val cal=card(Tiles106.render(a,-53,2,TilePrefs106(theme=3,monday=false),TileSize106(366,312),true),312,124)
            check(cal.findViewById<View>(R.id.tile_btn1).hasOnClickListeners())
            check(cal.findViewById<View>(R.id.tile_actions).visibility==View.VISIBLE)
        }
        Thread.sleep(450)
        shot("Sizes106")
        val providers=android.appwidget.AppWidgetManager.getInstance(a).installedProviders
            .filter{it.provider.packageName==a.packageName}.sortedBy{it.provider.className}
        check(providers.size==41)
        check(providers.map{it.previewImage}.distinct().size==41)
        check(providers.map{it.previewLayout}.distinct().size==41)
        for((ix,items) in providers.chunked(6).withIndex()){
            ui{
                holder.removeAllViews()
                val w=(holder.width/2-dp(8)).coerceAtLeast(dp(100))
                val h=(holder.height/3-dp(12)).coerceAtLeast(dp(88))
                items.forEachIndexed{n,info->
                    check(info.previewImage!=0 && info.previewLayout!=0)
                    val preview=RemoteViews(a.packageName,info.previewLayout).apply(a,holder)
                    val view=(preview as FrameLayout).getChildAt(0) as ImageView
                    val drawable=view.drawable
                    check(drawable!=null && drawable.intrinsicWidth>0 && drawable.intrinsicHeight>0)
                    val ratio=minOf(w.toFloat()/drawable.intrinsicWidth,h.toFloat()/drawable.intrinsicHeight)
                    holder.addView(preview,FrameLayout.LayoutParams((drawable.intrinsicWidth*ratio).toInt(),(drawable.intrinsicHeight*ratio).toInt(),Gravity.CENTER))
                    preview.translationX=(if(n%2==0)-1f else 1f)*holder.width/4
                    preview.translationY=(n/2-1f)*holder.height/3
                }
            }
            Thread.sleep(380)
            shot("Picker104_"+ix)
        }
    }finally{ui{(holder.parent as? android.view.ViewGroup)?.removeView(holder)}}
}
