package com.sentongoharuna.pulse

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.*
import android.view.View
import android.widget.RemoteViews

/** Only page IDs and offsets survive a refresh. Content is regenerated under current privacy rules. */
internal class Page108(val c:Context,val id:Int){
    private val pages=linkedMapOf<String,Section>()
    internal data class Section(val title:String,val body:String,val detail:String,val label:String,val target:PendingIntent?)
    fun add(key:String,title:String,body:String,detail:String="",label:String="",target:PendingIntent?=null):PendingIntent{
        pages[key]=Section(title,body,detail,label,target)
        return key(c,id,"go",key)
    }
    fun network(target:PendingIntent?=null):PendingIntent{
        val link=Link104.read(c)
        if(target!=null)add("networkTools","Traffic",link.signal,link.policy,"Traffic tools ↗",target)
        val on=LiveLink105.running
        return add("network","Connection",link.route+"   ·   "+link.status+"\n"+link.signal,
            link.policy+"   ·   "+link.billing+"\n↓ "+link.down+"    ↑ "+link.up,
            if(on)"Stop live signals" else "Start live signals",key(c,id,if(on)"liveOff" else "liveOn"))
    }
    fun settings(target:PendingIntent?=null):PendingIntent{
        val p=Format108.read(c,id)
        val levels=listOf("Minimal","Compact","Balanced","Detailed","Maximum")
        val tap=add("layout","Layout",levels[p.density]+" density","Applies to this widget only","Change density",key(c,id,"density"))
        add("colour","Appearance",listOf("Inherit","Mint","Sky","Gold","Violet","Rose","Ice")[p.tint],"Widget accent","Change colour",key(c,id,"tint"))
        add("point","Typography",listOf("Small","Regular","Large","Larger")[p.size]+" text","Applies to this copy","Change size",key(c,id,"point"))
        fun type(k:String,label:String,value:String){
            add(k,label,value,"Applies to this widget only","Change "+label.lowercase(),key(c,id,"format",k))
        }
        type("weight","Weight",listOf("Regular","Bold","Light")[p.weight])
        type("spacing","Spacing",listOf("Condensed","Natural","Expanded")[p.spacing])
        type("digits","Numerals",listOf("Standard","Monospaced")[p.mono])
        type("heading","Heading",listOf("Original","Uppercase","Strong")[p.heading])
        if(target!=null)add("advanced","Customise","Advanced options","Edit this copy in the separate settings workspace.","Settings ↗",target)
        if(id>0)add("permissions107","Widget access","Review access for all 41 widgets","Android controls permission grants. Private details stay hidden until enabled.","Review access ↗",
            Instrument108.open(c,id,891,Intent(c,WidgetAccess107Activity::class.java)))
        if(id>0)add("studio112","Widget Studio","Design this widget","Preview colours, rings and saved looks. Other copies keep their appearance.","Studio ↗",
            Instrument108.open(c,id,890,Studio112.intent(c,id)))
        return tap
    }
    private val featured=mutableListOf<Ticker113.Entry>()
    fun feature(line:String,tap:PendingIntent){
        featured+=Ticker113.Entry(line,tap)
    }
    // Personal panels already bind their own privacy-filtered ticker.
    private var face:(()->RemoteViews)?=null
    fun dashboard(number:Int,rows:Int=7,draw:Face126.()->Unit){
        face={
            val frame=if(id==-500)Frame108(366,rows*45) else Frame108.read(c,id)
            Face126(c,id,number,rows,frame,pages).apply(draw).result()
        }
    }
    private fun surface(main:RemoteViews,personal:Boolean):RemoteViews{
        val active=selected(main)
        if(!personal)Ticker113.pages(c,id,active,pages,featured)
        val original=Studio112.finish(c,id,active)
        val paint=face?:return original
        if(active!==main || id<=0 && id!=-500 || Load104.busy() || InterviewMaster116.capturing)return original
        if(id>0){
            val frame=Frame108.read(c,id)
            if(!frame.known || frame.w<205 || frame.h<170 || Format108.read(c,id)!=Format108() ||
                Studio112.saved(c,id)!=null)return original
            if(Deck104.prefs(c).getBoolean("tools126.$id",false)){
                return RemoteViews(c.packageName,R.layout.controls126).apply{
                    setOnClickPendingIntent(R.id.home126,key(c,id,"home126"))
                    removeAllViews(R.id.slot126)
                    addView(R.id.slot126,original)
                }
            }
        }
        return runCatching{
            val display=paint()
            if(id<=0 || personal && ticker126.isEmpty())display else {
                val band=RemoteViews(c.packageName,R.layout.ticker126)
                if(!Ticker113.fits(c,band,Frame108.read(c,id)))display else {
                    band.removeAllViews(R.id.slot126)
                    band.addView(R.id.slot126,display)
                    if(personal)Ticker113.bind(c,band,ticker126,Ticker113.moving(c,id))
                    else Ticker113.pages(c,id,band,pages,featured)
                    band
                }
            }
        }.getOrElse{
            if(id==-500)throw it
            android.util.Log.w("DUWidget","Dashboard fallback "+it.javaClass.simpleName)
            original
        }
    }
    private var ticker126:List<Ticker113.Entry> = emptyList()
    fun finishPersonal(main:RemoteViews,entries:List<Ticker113.Entry>):RemoteViews{
        ticker126=entries
        return surface(main,true)
    }
    fun finish(main:RemoteViews):RemoteViews{
        return surface(main,false)
    }
    private fun selected(main:RemoteViews):RemoteViews{
        if(id<=0 || pages.isEmpty())return main
        val p=Deck104.prefs(c)
        val k=p.getString("inside$id",null)?:return main
        val offset=p.getInt("turn$id",0)
        val ix=pages.keys.indexOf(k)
        if(ix<0){
            // A source, account or permission can remove a previously selected row.
            // Never reopen it automatically if that data returns later.
            if(p.getString("inside$id",null)==k)p.edit().also{Trail1071.clear(it,id)}.apply()
            return main
        }
        val n=Math.floorMod(ix+offset,pages.size)
        val active=pages.values.elementAt(n)
        val frame=Frame108.read(c,id)
        val r=draw(c,id,active,n+1,pages.size,frame)
        // Use the actual destination key. An inserted feed row cannot change the
        // selected page during refresh and Back pops one level at a time.
        fun step(by:Int)=key(c,id,"switch1071",pages.keys.elementAt(Math.floorMod(n+by,pages.size)))
        r.setOnClickPendingIntent(R.id.next108,step(1))
        if(!frame.rail){
            r.setOnClickPendingIntent(R.id.prev108,step(-1))
            r.setOnClickPendingIntent(R.id.title108,step(1))
            if(active.target==null)r.setOnClickPendingIntent(R.id.do108,step(1))
            if(frame.w>=180 && frame.h>=145)r.setOnClickPendingIntent(R.id.text108,step(1))
            r.setViewVisibility(R.id.home1071,if(frame.w>=234)View.VISIBLE else View.GONE)
            r.setViewVisibility(R.id.check1071,if(frame.w>=300)View.VISIBLE else View.GONE)
            r.setOnClickPendingIntent(R.id.home1071,key(c,id,"home126"))
            r.setOnClickPendingIntent(R.id.check1071,Instrument108.open(c,id,1071,
                Intent(c,WidgetControl1071Activity::class.java).putExtra("id",id)))
        }
        if(android.os.Build.VERSION.SDK_INT>=31 && frame.h>=200 && frame.w>=175){
            val entries=listOf(Scroll125.Entry(pages.keys.elementAt(n),active.title+"   ·   ${n+1} / ${pages.size}",
                listOf(active.body,active.detail).filter{it.isNotBlank()}.joinToString("\n"))) +
                pages.entries.filterIndexed{i,_ -> i!=n}.map{(dest,item)->
                    Scroll125.Entry(dest,"›   "+item.title,item.body)
                }
            val template=Intent(c,PageReceiver108::class.java).setAction("du.scroll.$id")
                .putExtra("op","scroll").putExtra("id",id)
            r.setViewVisibility(R.id.text108,View.GONE)
            r.setViewVisibility(R.id.sub108,View.GONE)
            r.setViewVisibility(R.id.list112,View.GONE)
            Scroll125.bind(c,r,template,entries)
            return r
        }
        // Use the same already privacy-filtered sections for the navigation list.
        if(frame.h<236 || frame.w<180 || active.body.length+active.detail.length>frame.w/3 && frame.h<360)return r
        val siblings=pages.entries.filter{it.value.body.isNotBlank() && it.value.body!=active.body}
            .distinctBy{it.value.body}.take(((frame.h-150-(if(Ticker113.fits(c,r,frame))46 else 0))/50).coerceIn(1,6))
        if(siblings.isEmpty())return r
        val fmt=Format108.read(c,id)
        val views=intArrayOf(R.id.more112a,R.id.more112b,R.id.more112c,R.id.more112d,R.id.more112e,R.id.more112f)
        val intro=listOf(active.body,active.detail).filter{it.isNotBlank()}.joinToString("\n")
        r.setViewVisibility(R.id.sub108,View.GONE)
        fmt.put(r,R.id.text108,intro,if(frame.h>=360)16 else 13,true)
        r.setViewVisibility(R.id.list112,View.VISIBLE)
        siblings.forEachIndexed{i,(dest,item)->
            val cell=views[i]
            r.setViewVisibility(cell,View.VISIBLE)
            val line=if(item.title==active.title || item.title==item.body)item.body else item.title+"   ·   "+item.body
            val note=if(item.detail.isNotBlank() && line.length<frame.w/7)"\n"+item.detail else ""
            fmt.put(r,cell,"›   "+line+note,13)
            r.setOnClickPendingIntent(cell,key(c,id,"go",dest))
        }
        return r
    }
    companion object{
        fun key(c:Context,id:Int,op:String,page:String=""):PendingIntent{
            val b=Intent(c,PageReceiver108::class.java).setAction("du.inside.$id.$op.$page").putExtra("id",id).putExtra("op",op).putExtra("page",page)
            return PendingIntent.getBroadcast(c,id,b,PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        }
        fun draw(c:Context,id:Int,page:Section,n:Int,count:Int,frame:Frame108=Frame108.read(c,id)):RemoteViews{
            if(frame.rail){
                val row=RemoteViews(c.packageName,R.layout.page_strip109)
                val label=if(page.target==null)"Refresh" else page.label
                Format108.read(c,id).put(row,R.id.text108,page.body,12)
                row.setContentDescription(R.id.text108,page.title+". "+page.body+". "+page.detail+". Refresh")
                row.setTextViewText(R.id.do108,label)
                row.setOnClickPendingIntent(R.id.back108,key(c,id,"back"))
                row.setOnClickPendingIntent(R.id.next108,key(c,id,"next"))
                row.setOnClickPendingIntent(R.id.text108,key(c,id,"refresh"))
                row.setOnClickPendingIntent(R.id.do108,page.target?:key(c,id,"refresh"))
                return row
            }
            val r=RemoteViews(c.packageName,R.layout.page108)
            val small=frame.known && (frame.h<145 || frame.w<180)
            val tiny=frame.known && (frame.h<82 || frame.w<101)
            val p=Format108.read(c,id)
            fun show(k:Int,on:Boolean){r.setViewVisibility(k,if(on)View.VISIBLE else View.GONE)}
            fun tap(k:Int,pi:PendingIntent){r.setOnClickPendingIntent(k,pi)}
            val back=key(c,id,"back")
            val next=key(c,id,"next")
            val sync=key(c,id,"refresh")
            val pad=c.dp76(if(small)3 else 11)
            r.setViewPadding(R.id.panel108,pad,pad,pad,pad)
            show(R.id.scroll125,false)
            show(R.id.list112,false)
            show(R.id.text108,true)
            show(R.id.top108,!small)
            show(R.id.foot108,!tiny)
            show(R.id.sub108,!small && frame.h>=199 && page.detail.isNotBlank())
            p.put(r,R.id.title108,page.title,15,true)
            val caption=if(small && !tiny)"‹  "+page.title+"  ·  " else if(tiny)"‹  " else ""
            p.put(r,R.id.text108,caption+page.body,if(small)12 else if(frame.wide)19 else 16)
            if(small)p.put(r,R.id.do108,if(page.target==null)"$n / $count" else page.label,11)
            if(!small && frame.h>=253){
                val total=page.body.length+page.detail.length
                val inset=c.dp76(if(frame.wide)20 else 10)
                r.setViewPadding(R.id.text108,inset,0,inset,0)
                r.setViewPadding(R.id.sub108,inset,0,inset,0)
                p.put(r,R.id.text108,page.body,if(total<130)21 else 17)
            }
            r.setInt(R.id.text108,"setMaxLines",when{tiny->2;small->3;else->((frame.h-95)/28).coerceIn(2,14)})
            r.setTextViewText(R.id.sub108,page.detail)
            r.setTextViewText(R.id.do108,if(page.target==null)"$n / $count" else page.label)
            tap(R.id.back108,back);tap(R.id.title108,next);tap(R.id.refresh108,sync)
            tap(R.id.text108,if(small)back else next);tap(R.id.sub108,sync)
            tap(R.id.prev108,key(c,id,"prev"));tap(R.id.next108,next)
            tap(R.id.do108,page.target?:next)
            r.setContentDescription(R.id.text108,(if(small)"Back. " else "")+page.body+". "+page.detail)
            return r
        }
    }
}

class PageReceiver108:BroadcastReceiver(){
    override fun onReceive(c:Context,i:Intent){
        val id=i.getIntExtra("id",-1)
        if(id<=0)return
        val m=AppWidgetManager.getInstance(c)
        val owner=m.getAppWidgetInfo(id)?.provider?.takeIf{it.packageName==c.packageName}?:return
        val op=i.getStringExtra("op")?:return
        val page=i.getStringExtra("page").orEmpty()
        val p=Deck104.prefs(c)
        val edit=p.edit()
        val dial=owner.className==DialWidget103::class.java.name
        val world=World103.kind(c,id)
        val tile=Tiles106.kind(c,id)
        fun reset()=Trail1071.clear(edit,id)
        when(op){
            "tools126","home126"->{
                reset()
                if(op=="tools126")edit.putBoolean("tools126.$id",true) else edit.remove("tools126.$id")
            }
            "shot125"->if(owner.className==NextShotWidget::class.java.name && !Call76.locked(c)){
                val store=DevelopUgandaV269StoryDeskStore
                if(page in store.SHOTS && store.shotListEnabled(c))
                    store.setShotDone(c,page,!store.isShotDone(c,page))
            }
            "clock12","clock24"->edit.putInt("clock112.$id",if(op=="clock12")1 else 2)
            "clock112"->edit.putInt("clock112.$id",(p.getInt("clock112.$id",0)+1)%3)
            "stamp112"->edit.putLong("stamp112.$id",System.currentTimeMillis())
            "torch"->{
                if(!Load104.busy() && !Call76.locked(c))Torch108.toggle(c,goAsync())
                else android.widget.Toast.makeText(c,"Unlock the phone and finish recording before using the torch",0).show()
                return
            }
            "scroll","go","switch1071"->{
                val dest=if(op=="scroll")i.getStringExtra("destination125")?:return else page
                if(dest.isEmpty() || dest.length>1024)return
                Trail1071.navigate(p,edit,id,op,dest)
            }
            "next","prev"->edit.putInt("turn$id",p.getInt("turn$id",0)+if(op=="next")1 else -1)
            "back"->Trail1071.navigate(p,edit,id,op)
            "line"->if(dial && !Call76.locked(c)){
                if(page=="-")edit.remove("sim108.$id")
                else if(Data76.sims(c).any{it.accountHandle.id==page})edit.putString("sim108.$id",page)
            }
            "dial"->if(dial){
                reset();edit.putInt("page$id",page.toIntOrNull()?.coerceIn(0,4)?:0).remove("offset$id")
            }
            "group"->if(dial){
                edit.putInt("speed109.$id",(Phone108.group(c,id)+1)%Phone108.groups.size)
                reset()
            }
            "keypad"->if(dial){
                val values=Phone108.controls[page]?:return
                edit.putInt("key109.$id.$page",(Phone108.copyOption(c,id,page)+1)%values.size)
            }
            "inherit"->if(dial){Phone108.clearCopy(c,id);reset()}
            "format"->{
                val format=Format108.read(c,id)
                val next=when(page){
                    "weight"->format.copy(weight=(format.weight+1)%3)
                    "spacing"->format.copy(spacing=(format.spacing+1)%3)
                    "digits"->format.copy(mono=1-format.mono)
                    "heading"->format.copy(heading=(format.heading+1)%3)
                    else->return
                }
                edit.putString("format108.$id",next.encode())
            }
            "density","tint","point"->{
                val f=Format108.read(c,id)
                val next=when(op){"density"->f.copy(density=(f.density+1)%5);"point"->f.copy(size=(f.size+1)%4);else->f.copy(tint=(f.tint+1)%7)}
                edit.putString("format108.$id",next.encode())
            }
            "minutes"->if(tile==1){
                val mins=page.toLongOrNull()?.takeIf{it in 1..1440}?:return
                val now=System.currentTimeMillis()
                Tiles106.store(c,id,Tiles106.read(c,id).copy(start=now,end=now+mins*60000,repeat111=0,pause112=0,span112=0))
                reset()
            }
            "city","units"->if(Deck104.kind(c,id) in listOf(2,6,7)){
                val old=Deck104.style(c,id)
                val skin=if(op=="city")old.copy(city=(old.city+1)%Deck104.cities.size) else old.copy(fahrenheit=!old.fahrenheit)
                edit.putString("skin$id",skin.save())
            }
            "seal"->if(Deck104.kind(c,id) in listOf(0,1,7,8)){
                if(android.os.Build.VERSION.SDK_INT<30 || !c.getSystemService(android.app.KeyguardManager::class.java).isDeviceSecure){
                    android.widget.Toast.makeText(c,"Set a device lock on Android 11 or newer first",0).show()
                    return
                }
                edit.putBoolean("guard110.$id",true)
                reset()
            }
            "retry"->if(Deck104.kind(c,id) in listOf(1,7,8) && Contact110.allowed(c,id)){
                Mail86.init(c);Mail86.retry110(Cloud84.me,id,page)
            }
            "map"->if(world>=0){
                val q=WorldFeeds103.prefs(c)
                q.edit().putBoolean("map110$id",!q.getBoolean("map110$id",world==2)).apply()
                reset()
            }
            "region"->if(world>=0){
                val q=WorldFeeds103.prefs(c)
                q.edit().putInt("region$id",(q.getInt("region$id",0)+1)%WorldFeeds103.regions.size).putInt("page$id",0).apply()
            }
            "liveOn","liveOff"->{
                val service=Intent(c,LiveLink105::class.java)
                runCatching{
                    if(op=="liveOff")c.stopService(service)
                    else androidx.core.content.ContextCompat.startForegroundService(c,service.setAction(LiveLink105.START))
                }.onFailure{android.widget.Toast.makeText(c,"Live signals unavailable",0).show()}
                val pending=goAsync()
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                    try{
                        if(world>=0)World103.draw(c,id,world)
                        else c.sendBroadcast(Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).setComponent(owner)
                            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS,intArrayOf(id)))
                    }finally{pending.finish()}
                },650)
                return
            }
            "refresh"->Unit
            else->return
        }
        edit.apply()
        val reload=op=="refresh" || op=="region" || op=="city"
        if(op=="refresh" && Personal111.kind(c,id)>=0){
            c.sendBroadcast(Intent("du.personal111.sync").setComponent(owner).putExtra("id",id))
            return
        }
        if(world>=0){
            if(reload)World103.refresh(c,id,world,false) else World103.draw(c,id,world)
        }else{
            if(reload && Deck104.kind(c,id)>=0 && !Load104.busy()){
                Contact110.refresh(c,id)
                Deck104.request(c)
            }
            c.sendBroadcast(Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).setComponent(owner)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS,intArrayOf(id)))
        }
    }
}

private object Torch108{
    fun toggle(c:Context,pending:BroadcastReceiver.PendingResult){
        val cm=c.getSystemService(android.hardware.camera2.CameraManager::class.java)
        val main=android.os.Handler(android.os.Looper.getMainLooper())
        var ended=false
        val lens=runCatching{cm.cameraIdList.firstOrNull{key->
            val props=cm.getCameraCharacteristics(key)
            props[android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE]==true &&
                props[android.hardware.camera2.CameraCharacteristics.LENS_FACING]==android.hardware.camera2.CameraCharacteristics.LENS_FACING_BACK
        }}.getOrNull()
        val watch=object:android.hardware.camera2.CameraManager.TorchCallback(){
            fun finish(on:Boolean?=null){
                if(ended)return
                ended=true
                runCatching{cm.unregisterTorchCallback(this)}
                val ok=on!=null && lens!=null && !Load104.busy() && runCatching{cm.setTorchMode(lens,!on)}.isSuccess
                if(!ok)android.widget.Toast.makeText(c,"Flashlight unavailable. Check camera access.",0).show()
                pending.finish()
            }
            override fun onTorchModeChanged(id:String,enabled:Boolean){if(id==lens)finish(enabled)}
            override fun onTorchModeUnavailable(id:String){if(id==lens)finish()}
        }
        if(lens==null || runCatching{cm.registerTorchCallback(watch,main)}.isFailure)watch.finish()
        else main.postDelayed({watch.finish()},1500)
    }
}
