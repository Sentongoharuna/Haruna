package com.sentongoharuna.pulse

import android.app.*
import android.appwidget.*
import android.content.*
import android.graphics.*
import android.net.Uri
import android.os.*
import android.provider.*
import android.view.View
import android.widget.RemoteViews
import androidx.work.*
import java.util.concurrent.*
import org.json.JSONObject

class People104Widget:DeckProvider104()
class Inbox104Widget:DeckProvider104()
class Clock104Widget:DeckProvider104()
class Camera104Widget:DeckProvider104()
class Shoot104Widget:DeckProvider104()
class Health104Widget:DeckProvider104()
class Today104Widget:DeckProvider104()
class Stack104Widget:DeckProvider104()
class Internet104Widget:DeckProvider104()

abstract class DeckProvider104:AppWidgetProvider(){
    override fun onAppWidgetOptionsChanged(c:Context,m:AppWidgetManager,id:Int,options:Bundle){Deck104.dispatch(this,c,intArrayOf(id))}
    override fun onUpdate(c:Context,m:AppWidgetManager,ids:IntArray){
        Deck104.schedule(c)
        if(this is Today104Widget && !Load104.busy())Deck104.request(c)
        Deck104.dispatch(this,c,ids)
    }
    override fun onReceive(c:Context,i:Intent){
        if(!Deck104.receive(this,c,i))super.onReceive(c,i)
    }
    override fun onDeleted(c:Context,ids:IntArray){Studio112.forget(c,ids);ids.forEach{Deck104.clear(c,it)}}
    override fun onDisabled(c:Context){Deck104.schedule(c)}
}

internal data class Skin104(val tone:Int=0,val alpha:Int=95,val size:Int=15,val shape:Int=28,val glow:Int=35,
    val gradient:Boolean=true,val names:Boolean=false,val snippets:Boolean=false,val zone:Int=0,val analog:Boolean=false,
    val city:Int=0,val stack:String="6253041",val action:Int=0,val news:Boolean=false,val source:Int=0,val unread:Boolean=false,val icons:Boolean=true,
    val firstCamera:Int=0,val secondZone:Int=2,val fahrenheit:Boolean=false,val moreInfo:Boolean=true,val signals:Boolean=true,val blink:Boolean=true){
    fun save()=JSONObject().put("t",tone).put("a",alpha).put("s",size).put("r",shape).put("g",glow)
        .put("gradient",gradient).put("names",names).put("text",snippets).put("zone",zone).put("analog",analog)
        .put("city",city).put("order",stack).put("action",action).put("news",news).put("source",source)
        .put("unread",unread).put("icons",icons).put("firstCamera",firstCamera).put("second",secondZone)
        .put("fahrenheit",fahrenheit).put("moreInfo",moreInfo).put("signals",signals).put("blink",blink).toString()
    companion object{
        fun read(v:String?):Skin104{
            val j=runCatching{JSONObject(v?:"{}")}.getOrElse{return Skin104()}
            return Skin104(j.optInt("t").coerceIn(0,5),j.optInt("a",95).coerceIn(10,100),j.optInt("s",15).coerceIn(12,19),
                j.optInt("r",28).coerceIn(0,60),j.optInt("g",35).coerceIn(0,100),j.optBoolean("gradient",true),
                j.optBoolean("names"),j.optBoolean("text"),j.optInt("zone").coerceIn(Instruments104.places.indices),j.optBoolean("analog"),
                j.optInt("city").coerceIn(0,5),j.optString("order").filter{it in '0'..'6'}.toList().distinct().joinToString("").ifEmpty{"6253041"},
                j.optInt("action").coerceIn(0,2),j.optBoolean("news"),j.optInt("source").coerceIn(Instruments104.sources.indices),
                j.optBoolean("unread"),j.optBoolean("icons",true),j.optInt("firstCamera").coerceIn(0,7),
                j.optInt("second",2).coerceIn(Instruments104.places.indices),j.optBoolean("fahrenheit"),j.optBoolean("moreInfo",true),j.optBoolean("signals",true),j.optBoolean("blink",true))
        }
    }
}

internal object Deck104 {
    val providers=listOf(People104Widget::class.java,Inbox104Widget::class.java,Clock104Widget::class.java,
        Camera104Widget::class.java,Shoot104Widget::class.java,Health104Widget::class.java,Today104Widget::class.java,
        Stack104Widget::class.java,DialWidget103::class.java,Internet104Widget::class.java)
    val titles=listOf("Favourites","Messages","World clock","Camera","Production","Device health","Today","Smart stack","DU Phone","Contacts","Recent calls","Internet")
    val zones=Instruments104.places
    val cities=listOf("Off","Kampala","Entebbe","Nairobi","London","Dubai")
    val coords=listOf("","0.35,32.58","0.06,32.46","-1.29,36.82","51.51,-0.13","25.20,55.27")
    val tones=listOf("Sea glass","Sky","Honey","Orchid","Rose","Silver")
    val colors=intArrayOf(0xff00cf78.toInt(),0xff179fff.toInt(),0xffffb700.toInt(),0xffaf70ff.toInt(),0xffff3985.toInt(),ice76)
    val executor=Executors.newSingleThreadExecutor{r->Thread(r,"DU widget reader").apply{priority=Thread.MIN_PRIORITY}}
    private val refreshHandler by lazy{Handler(Looper.getMainLooper())}
    private var pendingInbox:Runnable?=null
    @Synchronized fun mailChanged(c:Context){
        val app=c.applicationContext
        pendingInbox?.let{refreshHandler.removeCallbacks(it)}
        val refresh=Runnable{
            executor.execute{
                runCatching{installed(app).filter{it.second==0 || it.second==1 || it.second==7 || it.second==8 && Math.floorMod(prefs(app).getInt("page${it.first}",0),5)==4}.forEach{update(app,it.first)}}
            }
        }
        pendingInbox=refresh
        refreshHandler.postDelayed(refresh,1200)
    }
    fun prefs(c:Context)=c.duSharedPreferences("widget104",0)
    fun style(c:Context,id:Int):Skin104{
        val p=prefs(c)
        val raw=p.getString("skin$id",null)
        if(raw!=null || id<=0)return Skin104.read(raw)
        val k=kind(c,id)
        if(k<0)return Skin104()
        val defaults=p.getString("skin"+(-1-k),null)
        val initial=when{
            k==6 && defaults==null->Skin104(city=1)
            k==2 && defaults==null && java.util.TimeZone.getDefault().rawOffset==0->Skin104(zone=1)
            else->Skin104.read(defaults).copy(names=false,snippets=false)
        }
        p.edit().putString("skin$id",initial.save()).apply()
        return initial
    }
    fun clear(c:Context,id:Int){Phone108.clearCopy(c,id);prefs(c).edit().remove("clock112.$id").remove("stamp112.$id").remove("guard110.$id").remove("sim108.$id").remove("inside$id").remove("turn$id").apply();Format108.clear(c,id);prefs(c).edit().remove("skin$id").remove("page$id").remove("offset$id").apply()}
    fun kind(c:Context,id:Int):Int{
        val owner=AppWidgetManager.getInstance(c).getAppWidgetInfo(id)?.provider ?:return -1
        return providers.indexOfFirst{owner==ComponentName(c,it)}
    }
    fun installed(c:Context):List<Pair<Int,Int>>{
        val m=AppWidgetManager.getInstance(c)
        return providers.flatMapIndexed{k,cls->m.getAppWidgetIds(ComponentName(c,cls)).map{it to k}}
    }
    fun schedule(c:Context){
        Signal104.schedule(c)
        val w=WorkManager.getInstance(c)
        if(installed(c).none{it.second!=8 && it.second!=9}){w.cancelUniqueWork("deck104");return}
        val work=PeriodicWorkRequest.Builder(DeckWork104::class.java,30,TimeUnit.MINUTES).build()
        w.enqueueUniquePeriodicWork("deck104",ExistingPeriodicWorkPolicy.KEEP,work)
    }
    fun request(c:Context){
        WorkManager.getInstance(c).enqueueUniqueWork("deck104.sync",ExistingWorkPolicy.KEEP,OneTimeWorkRequest.Builder(DeckWork104::class.java).build())
    }
    fun button(c:Context,id:Int,k:Int,op:String):PendingIntent{
        val i=Intent(c,providers[k]).setAction("du.deck104.$id.$op").putExtra("widget",id)
        return PendingIntent.getBroadcast(c,id,i,PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }
    fun receive(receiver:AppWidgetProvider,c:Context,i:Intent):Boolean{
        val id=i.getIntExtra("widget",-1)
        if(i.action?.startsWith("du.deck104.$id.")!=true)return false
        val k=kind(c,id)
        if(k<0 || providers[k]!=receiver.javaClass)return true
        val op=i.action.orEmpty().substringAfterLast('.')
        val p=prefs(c)
        val field=if(op=="more")"offset$id" else "page$id"
        val value=p.getInt(field,0)
        if(op=="refresh"){if(k!=9 && !Load104.busy()){Contact110.refresh(c,id);request(c)}}
        else p.edit().apply{
            putInt(field,when(op){"home"->0;"prev"->value-1;"more","next"->value+1;else->value})
            if(op!="more")remove("offset$id")
        }.apply()
        dispatch(receiver,c,intArrayOf(id))
        return true
    }
    fun dispatch(receiver:AppWidgetProvider,c:Context,ids:IntArray){
        val result=receiver.goAsync()
        val app=c.applicationContext
        executor.execute{try{ids.forEach{update(app,it)}}finally{result?.finish()}}
    }
    fun update(c:Context,id:Int){
        val k=kind(c,id)
        if(k<0)return
        val p=prefs(c)
        val pg=p.getInt("page$id",0)
        val m=AppWidgetManager.getInstance(c)
        fun remote()=runCatching{
            if(k==8 && Math.floorMod(pg,5)==0)DialWidget103.live108(c,id)
            else render(c,id,k,style(c,id),pg,p.getInt("offset$id",0))
        }.getOrElse{
            android.util.Log.w("DUWidget","Widget unavailable: "+it.javaClass.simpleName)
            render(c,id,k,Skin104(),pg,0,safe=true)
        }
        if(kind(c,id)==k)runCatching{m.post112(id){if(Contact110.sealed(c,id))Contact110.lockView(c,id) else remote()}}
    }
    // Keep only the most recent non-personal surface. Reuse it on repeated number taps.
    private data class PlateKey(val shape:Int,val tone:Int,val alpha:Int,val glare:Int,val gradient:Boolean,val edge:Int?,val tall:Boolean,val style:Rings104,val signature:Int?)
    private var previousPlate:Pair<PlateKey,Bitmap>?=null
    @Synchronized fun plate(s:Skin104,edge:Int?=null,tall:Boolean=false,style:Rings104=Rings104(),signature:Int?=null):Bitmap{
        val key=PlateKey(s.shape,s.tone,s.alpha,s.glow,s.gradient,edge,tall,style,signature)
        previousPlate?.takeIf{it.first==key && !it.second.isRecycled}?.let{return it.second}
        val h=if(tall)480 else 320
        val b=Bitmap.createBitmap(336,h*7/10,Bitmap.Config.ARGB_8888)
        val pen=Paint(Paint.ANTI_ALIAS_FLAG)
        val cv=Canvas(b);cv.scale(.7f,.7f)
        val tint=when{
            style.theme!=0->Tiles106.colours[style.theme]
            style.circuit && signature!=null && s.tone==0->signature
            else->colors[s.tone]
        }
        val r=s.shape.toFloat()*.82f
        val rect=RectF(4f,4f,476f,h-4f)
        val base=if(style.theme==0)0xff12171e.toInt() else Tiles106.bases[style.theme]
        pen.color=base
        if(s.gradient && style.theme!=6)pen.shader=LinearGradient(0f,0f,480f,300f,androidx.core.graphics.ColorUtils.blendARGB(base,tint,if(style.circuit).19f else .045f),base,Shader.TileMode.CLAMP)
        pen.alpha=s.alpha*255/100
        cv.drawRoundRect(rect,r,r,pen)
        if(s.gradient && style.theme!=6)Alien105.glass(cv,rect,r,tint,style,s.alpha*255/100)
        pen.shader=null;pen.style=Paint.Style.STROKE;pen.color=edge?:tint
        if(style.width>0 && style.opacity>0)for(i in 4 downTo 1){
            pen.strokeWidth=style.stroke*i
            pen.alpha=if(i==1) (if(edge==null)style.alpha/3 else style.alpha)
                else (s.glow*style.glow*style.alpha/5000/i/i).coerceIn(0,255)
            cv.drawRoundRect(rect,r,r,pen)
        }
        if(style.circuit && s.alpha>0)Orbit107.bezel(cv,480f,h.toFloat(),tint,s.alpha*255/100)
        previousPlate=key to b
        return b
    }
    private fun portrait(c:Context,p:Person76):Bitmap?=runCatching{
        if(p.id<=0 || p.work || Phone108.option(c,"portraits")==1)return null
        val custom=Data76.get(c,p.phone,"portrait").takeIf{it.startsWith("content://")}
        if(custom!=null){
            val uri=android.net.Uri.parse(custom)
            val opt=BitmapFactory.Options().apply{inJustDecodeBounds=true}
            c.contentResolver.openInputStream(uri)?.use{BitmapFactory.decodeStream(it,null,opt)}
            opt.inJustDecodeBounds=false;opt.inSampleSize=1
            while(maxOf(opt.outWidth,opt.outHeight)/opt.inSampleSize>160)opt.inSampleSize*=2
            c.contentResolver.openInputStream(uri)?.use{BitmapFactory.decodeStream(it,null,opt)}?.let{return Bitmap.createScaledBitmap(it,64,64,true)}
        }
        val uri=ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI,p.id)
        ContactsContract.Contacts.openContactPhotoInputStream(c.contentResolver,uri,false)?.use{
            val img=BitmapFactory.decodeStream(it)?:return null
            Bitmap.createScaledBitmap(img,64,64,true)
        }
    }.getOrNull()
    private val rows=intArrayOf(R.id.deck_row0,R.id.deck_row1,R.id.deck_row2,R.id.deck_row3)
    private val keys=intArrayOf(R.id.deck_key0,R.id.deck_key1,R.id.deck_key2,R.id.deck_key3)
    private val photos=intArrayOf(R.id.avatar0,R.id.avatar1,R.id.avatar2,R.id.avatar3)
    private fun visible108(c:Context,s:Skin104)=s.names && Phone108.personal(c)
    fun render(c:Context,id:Int,k:Int,s:Skin104,page:Int=0,offset:Int=0,safe:Boolean=false,sample:Boolean=false):RemoteViews{
        if(!sample && Contact110.sealed(c,id))return Contact110.lockView(c,id)
        val pages=when(k){7->s.stack.map{it-'0'};8->listOf(8,0,9,10,1);9->listOf(11);else->listOf(k)}
        val index=Math.floorMod(page,pages.size)
        val mode=pages[index]
        val v=RemoteViews(c.packageName,R.layout.deck104)
        val fmt=Format108.read(c,id)
        val frame=if(sample)Frame108(0,0) else Frame108.read(c,id)
        val shared=Rings104.read(c)
        shared.text(v,9,R.id.signal_bars)
        shared.text(v,11,R.id.signal_label,R.id.signal_reading)
        shared.text(v,12,R.id.deck_edit,R.id.deck_page)
        shared.text(v,13,R.id.deck_key0,R.id.deck_key1,R.id.deck_key2,R.id.deck_key3)
        shared.text(v,15,R.id.deck_title)
        shared.text(v,20,R.id.deck_sync)
        shared.text(v,21,R.id.deck_prev,R.id.deck_next)
        val symbol=if(k==7)Mark107.STACK else Orbit107.deck[mode]
        Orbit107.mark(v,symbol,shared,s.icons)
        val accent=if(fmt.tint>0)colors[fmt.tint-1] else if(shared.emblems && s.tone==0 && s.icons)Orbit107.tone(Orbit107.deck[mode]) else colors[s.tone]
        val edit=Intent(c,WidgetStudio104Activity::class.java).putExtra("widget",id)
        fun send(key:Int,op:String){v.setOnClickPendingIntent(key,button(c,id,k,op))}
        fun text(key:Int,msg:String){v.setTextViewText(key,msg)}
        fun open(key:Int,i:Intent){
            val target=Intent(i).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if(target.component!=null)target.action="du.widget104.$id.$key"
            val flags=PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            v.setOnClickPendingIntent(key,PendingIntent.getActivity(c,31*id+key,target,flags))
        }
        fun desk(dest:String)=DeskWidget86.launch(c,dest)
        val height=frame.h
        val width=frame.w
        val lines=intArrayOf(R.id.line104_0,R.id.line104_1,R.id.line104_2,R.id.line104_3)
        val pages108=Page108(c,id)
        val portraits126=mutableMapOf<Int,Bitmap>()
        val entries=mutableListOf<Triple<String,Intent,String>>()
        val rich=(s.moreInfo || fmt.density>=3) && mode!=2 && (height==0 || height>=if(fmt.density>=3)215 else 244) && (width==0 || width>=275)
        fun row(n:Int,label:String,i:Intent,action:String="",target:Intent=i,detail:String="",slot:Int=n){
            entries.add(Triple(label,i,detail))
            v.setViewVisibility(lines[n],View.VISIBLE)
            open(rows[n],i);text(keys[n],action);open(keys[n],target)
            v.setTextViewTextSize(rows[n],android.util.TypedValue.COMPLEX_UNIT_SP,(s.size+shared.shift).coerceAtLeast(10).toFloat())
            val info=if(rich)detail.replace('\n',' ') else ""
            v.setTextViewText(rows[n],fmt.styled(Instruments104.subtitle(label,info)))
            if(fmt.size!=1)v.setTextViewTextSize(rows[n],android.util.TypedValue.COMPLEX_UNIT_SP,(s.size+shared.shift+fmt.size-1).coerceAtLeast(10).toFloat())
            if(info.isNotBlank() && fmt.size==1)v.setTextViewTextSize(rows[n],android.util.TypedValue.COMPLEX_UNIT_SP,(s.size.coerceAtMost(15)+shared.shift).coerceAtLeast(10).toFloat())
            v.setContentDescription(rows[n],listOf(label,detail).filter{it.isNotBlank()}.joinToString(", "))
            if(s.icons && (mode in listOf(0,1,3,4,5,9,10) || (shared.emblems && mode==6)) && (width==0 || width>=265)){
                v.setViewVisibility(photos[n],View.VISIBLE)
                val mark=when{
                    !shared.emblems -> null
                    mode==6 -> listOf(Mark107.SUN,Mark107.NEWS,Mark107.PHONE,Mark107.CAMERA)[n]
                    mode==1 -> when(label){
                        "Files and transfers"->Mark107.FILE
                        "Private previews","Message filters"->Mark107.LOCK
                        "Find a contact","Choose a contact"->Mark107.CONTACT
                        else->Mark107.CHAT
                    }
                    else->null
                }
                v.putImage112(photos[n],if(mark==null)Instruments104.badge(mode,slot,accent) else Orbit107.emblem(mark,frame=false))
                open(photos[n],i)
            }
            v.setTextColor(keys[n],accent)
            fun tool(slot:Int,intent:Intent):PendingIntent{
                if(intent.component?.className==DevelopUgandaGeneralHubActivity::class.java.name)
                    return Page108.key(c,id,"go","plan1072."+DevelopUgandaModeProfiles.selected(c).page.name)
                return Instrument108.open(c,id,slot,intent)
            }
            val handoff=tool(301+n,i)
            val load=if(k==8 && mode in listOf(0,9,10) && visible108(c,s))
                i.getStringExtra("number")?.let{DialWidget103.choose108(c,id,it)} else null
            val primary=pages108.add("row$n",titles[mode],label,detail,
                if(load!=null)"Load on keypad" else if(label=="Workflow")"Run sheet" else action.ifBlank{"Tools"}+" ↗",load?:handoff)
            if(mode in listOf(2,5,6,11))pages108.feature(
                listOf(action,label,detail).filter{it.isNotBlank()}.distinct().joinToString("  ·  "),primary)
            v.setOnClickPendingIntent(rows[n],primary)
            if(mode !in listOf(0,9,10) || !visible108(c,s)){
                v.setOnClickPendingIntent(photos[n],primary)
                v.setOnClickPendingIntent(keys[n],pages108.add("act$n",action.ifBlank{titles[mode]},label,detail,
                    if(label=="Workflow")"Run sheet" else (action.ifBlank{"Open"})+" ↗",tool(311+n,target)))
            }
        }
        fun footer(label:String){
            text(R.id.deck_page,label);send(R.id.deck_page,if(k==8)"home" else "more")
        }
        fun slots(total:Int,count:Int=4):Int{
            val countPages=maxOf(1,(total+count-1)/count)
            val pos=Math.floorMod(if(pages.size==1)page else offset,countPages)
            if(countPages>1){
                text(R.id.deck_page,"More  ·  ${pos+1} / $countPages")
                send(R.id.deck_page,if(pages.size==1)"next" else "more")
            }
            return pos*count
        }
        // Launchers can reapply the same layout. Clear the previous page, including click targets.
        v.setViewVisibility(R.id.chart111,View.GONE)
        v.setViewVisibility(R.id.meter115,View.GONE)
        v.setViewVisibility(R.id.deck_clock,View.GONE)
        for(j in rows.indices){
            v.setViewVisibility(lines[j],View.GONE)
            text(rows[j],"");text(keys[j],"")
            v.setViewVisibility(photos[j],View.GONE)
            v.putImage112(photos[j],null)
            v.setContentDescription(rows[j],"")
            v.setOnClickPendingIntent(photos[j],null)
            v.setOnClickPendingIntent(rows[j],null)
            v.setOnClickPendingIntent(keys[j],null)
        }
        val link=Signal104.bind(c,v,id,s,mode,sample=sample,
            panel=symbol,summary=if(k==7)"Use arrows to switch pages" else "")
        v.setTextColor(R.id.deck_title,accent)
        fmt.put(v,R.id.deck_title,(if(k==7)"${index+1}  /  " else "")+titles[mode],18+shared.shift,true)
        text(R.id.deck_edit,"Edit");open(R.id.deck_edit,edit)
        text(R.id.deck_sync,"↻");send(R.id.deck_sync,"refresh")
        v.setContentDescription(R.id.deck_sync,"Refresh widgets")
        text(R.id.deck_prev,"‹");text(R.id.deck_next,"›")
        send(R.id.deck_prev,"prev");send(R.id.deck_next,"next")
        v.setContentDescription(R.id.deck_prev,"Previous page");v.setContentDescription(R.id.deck_next,"Next page")
        open(R.id.deck_title,edit)
        footer(if(k==8)"Back to keypad" else if(k==7)"Smart stack  ·  ${pages.size} pages" else "Updated  ·  "+android.text.format.DateFormat.getTimeFormat(c).format(java.util.Date()))
        if(pages.size==1 && mode==6 && !s.news){
            text(R.id.deck_prev,"");text(R.id.deck_next,"")
            v.setViewVisibility(R.id.deck_prev,View.GONE);v.setViewVisibility(R.id.deck_next,View.GONE)
        }
        if(safe){row(0,"Data unavailable",edit,"Edit");return pages108.finish(v)}
        val busy=Load104.busy()
        val visible=!sample && !safe && visible108(c,s)
        val air=prefs(c).getString("air112"+s.city,"").orEmpty()
        val conditions=listOf(prefs(c).getString("conditions"+s.city,"").orEmpty(),air).filter{it.isNotBlank()}.joinToString(" · ")
        val weather=if(s.city==0)"Weather off · Choose city" else if(sample)"Kampala · 24°C · Demo" else cities[s.city]+"   "+prefs(c).getString((if(s.fahrenheit)"weatherF" else "weather")+s.city,"· refresh")
        val section=if(pages.size==1)page else offset
        fun pageLabel(total:Int){
            val current=Math.floorMod(section,total)
            text(R.id.deck_page,"Details   ·   ${current+1} / $total")
            send(R.id.deck_page,if(pages.size==1)"next" else "more")
        }
        val calendar=Intent(Intent.ACTION_VIEW,Uri.parse("content://com.android.calendar/time/"+System.currentTimeMillis()))
        val planner=Intent(c,DevelopUgandaV269SmartStoryDeskActivity::class.java)
        val sheet=Intent(c,ProductionRunSheetActivity::class.java)
        val health=Intent(c,DevelopUgandaCameraHealthActivity::class.java)
        val selectedZone=zones[if(Math.floorMod(section,2)==0)s.zone else s.secondZone]
        val zone=if(sample && selectedZone=="UTC" && java.util.TimeZone.getDefault().rawOffset==0)"Africa/Kampala" else selectedZone
        when(mode){
            11->{
                val monitor=Intent(c,Network104Activity::class.java)
                val settings=Intent(android.provider.Settings.ACTION_WIRELESS_SETTINGS)
                pageLabel(5)
                when(Math.floorMod(section,5)){
                3->{
                    val samples=Dials111.history()
                    if(samples.size>=2 && frame.h>=243){
                        v.setViewVisibility(R.id.chart111,View.VISIBLE)
                        v.putImage112(R.id.chart111,Dials111.graph(samples))
                        v.setContentDescription(R.id.chart111,"Mint download · blue upload")
                    }
                    row(0,if(LiveLink105.running)"Traffic · last 30 samples" else "Tap signal for live readings",monitor,"Live",monitor,"All device interfaces")
                    for(j in 0..1){
                        fun rate111(n:Long?)=n?.let{Link104.volume(it)+"/s"}?:"—"
                        row(j+1,(if(j==0)"↓ " else "↑ ")+rate111(samples.lastOrNull()?.get(j)),monitor,if(j==0)"Down" else "Up",monitor,
                            "Peak "+rate111(samples.maxOfOrNull{it[j]}))
                    }
                    row(3,"Open continuous graph",monitor,"Chart")
                }
                4->{
                    val wifi=Dials111.wifi(c);val phone=Dials111.mobile(c)
                    row(0,wifi.first,monitor,"Wi-Fi",monitor,wifi.second)
                    row(1,phone.first,monitor,"Data SIM",monitor,phone.second)
                    row(2,"Mobile ↓ "+Link104.volume(android.net.TrafficStats.getMobileRxBytes()),monitor,"Usage",monitor,"All SIMs since boot")
                    row(3,"Mobile ↑ "+Link104.volume(android.net.TrafficStats.getMobileTxBytes()),monitor,"Usage",monitor,"All SIMs since boot")
                }
                0->{
                    row(0,link.route+"  ·  "+link.status,monitor,"Live  ›",monitor,link.policy)
                    row(1,"↓  "+link.down,monitor,"Down",monitor,"Android link estimate")
                    row(2,"↑  "+link.up,monitor,"Up",monitor,"Android link estimate")
                    row(3,link.signal,monitor,"Settings",settings,link.billing)
                }
                1->{
                    val rx=android.net.TrafficStats.getTotalRxBytes()
                    val tx=android.net.TrafficStats.getTotalTxBytes()
                    row(0,"Device since boot",monitor,"Live  ›",monitor,"All interfaces combined")
                    row(1,"↓  "+Link104.volume(rx),monitor,"Received")
                    row(2,"↑  "+Link104.volume(tx),monitor,"Sent")
                    row(3,link.billing,monitor,"Settings",settings,link.policy)
                }
                else->{
                    row(0,Readings104.advise(link),monitor,"Live  ›",monitor,link.route+"  ·  "+link.status)
                    row(1,if(link.route=="Wi-Fi")"Wi-Fi  ·  "+Readings104.radio(link.dbm) else link.route,monitor,"Radio",monitor,link.signal)
                    row(2,link.billing,monitor,"Data",monitor,link.policy)
                    row(3,"Connection settings",settings,"Open",settings,"Wi-Fi, mobile data and VPN")
                }
                }
            }
            0,9,10->{
                val dest=if(mode==10)"phone" else "contacts"
                val launch=desk(dest).putExtra("stars103",mode==0)
                open(R.id.deck_title,launch)
                val hidden=mode==10 && IslandPhone78.boolean(c,"hideHistory",false)
                if(!visible || hidden){
                    val access=c.checkSelfPermission(android.Manifest.permission.READ_CALL_LOG)==android.content.pm.PackageManager.PERMISSION_GRANTED
                    row(0,"Open "+titles[mode],launch,"Phone",desk("keypad"),if(mode==10 && !access)"Android call history access is off" else "Review privately in DU Phone")
                    row(1,"SIM contacts",desk("contacts"),"Recent",desk("phone"),"Search contacts")
                    row(2,"DU audio",desk("calls"),"Video",desk("video"),link.route+"  ·  "+link.status+"  ·  Internet call")
                    row(3,if(busy)"Recording · private" else "Names hidden",edit,"Messages",desk("home"),if(hidden)"History hidden in Phone settings" else "Review privacy")
                }else if(mode==10){
                    val data=Data76.log(c)
                    if(data.isEmpty()){
                        row(0,"Check history access",launch,"Open")
                        row(1,"Phone keypad",desk("keypad"),"Dial")
                        row(2,"Contacts",desk("contacts"),"Find")
                        row(3,"Phone settings",desk("settings"),"Tools")
                    }
                    data.drop(slots(data.size)).take(4).forEachIndexed{j,e->
                        row(j,Phone108.glyph(e.kind)+"  "+e.label.ifBlank{"Caller"}+"  ·  "+Data76.stamp(e.at),Intent(launch).putExtra("number",e.number),if(e.number.isBlank())"Log" else "Review",
                            if(e.number.isBlank())launch else desk("keypad").putExtra("number",e.number),
                            Numbers104.label(e.kind)+"  ·  "+Rules76.clock(e.seconds*1000))
                    }
                }else{
                    val book=Data76.contacts(c).filter{!it.work && (mode==9 || IslandPhone67.flag(c,"pin",it.phone))}
                    val du=if(mode==0)Pulse87.fav(c).filter{!Private93.hidden(c,Cloud84.me,peerRoom86(listOf(Cloud84.me,it)))} else emptyList()
                    val linked=if(du.isNotEmpty() && s.icons)Contact110.linked(c) else emptyMap()
                    val data=du.map{it to null}+book.map{"" to it}
                    if(data.isEmpty()){
                        row(0,"Choose people in Phone",launch,"Open")
                        row(1,"Dial a number",desk("keypad"),"Dial")
                        row(2,"Recent calls",desk("phone"),"History")
                        row(3,"Manage privacy",edit,"Edit")
                    }
                    // Advance by the three visible portraits on the full favourites dashboard.
                    val batch=if(k==0 && frame.w>=205 && frame.h>=170 && fmt==Format108() &&
                        Studio112.saved(c,id)==null && !prefs(c).getBoolean("tools126.$id",false))3 else 4
                    data.drop(slots(data.size,batch)).take(batch).forEachIndexed{j,(h,p)->
                        if(p!=null){
                            val dial=desk("keypad").putExtra("number",p.phone)
                            val contactNumber=p.phone.filter{it.isDigit() || it=='+'}
                            val secondary=desk("keypad").putExtra("number",contactNumber)
                            if(s.action>0)secondary.putExtra("action104",if(s.action==1)"video108" else "sms108")
                            row(j,p.name,dial,listOf("SIM","Video","SMS")[s.action],secondary,"Phone  ·  •••"+p.phone.takeLast(3))
                            open(photos[j],desk("keypad").putExtra("number",contactNumber).putExtra("action104",if(s.action==1)"sms108" else "video108"))
                            portrait(c,p)?.let{portraits126[j]=it;v.putImage112(photos[j],it);v.setViewVisibility(photos[j],View.VISIBLE)}
                            listOf("Review call","Message","Video").forEachIndexed{op,label->
                                val target110=Intent(dial)
                                if(op!=0)target110.putExtra("action104",if(op==1)"sms108" else "video108")
                                pages108.add("person$j-$op",p.name,"Phone · •••"+p.phone.takeLast(3),
                                    "Opening the tool never sends a message automatically.",label+" ↗",Instrument108.open(c,id,600+j*3+op,target110))
                            }
                        }else{
                            val chat=Chat86Activity.direct(c,h)
                            val target=if(s.action==2)chat else address86(c,h,s.action==1).putExtra("widgetVideo90",s.action==1)
                            val name=h.duName86()
                            val state=Contact110.status(h)
                            row(j,name,chat,listOf("Audio","Video","Chat")[s.action],target,"DU  ·  "+state)
                            if(s.icons)v.putImage112(photos[j],Contact110.badge(linked[h]?.let{portrait(c,it)},name,0,state).also{portraits126[j]=it})
                            listOf("Message" to chat,"DU voice" to address86(c,h,false),"DU video" to address86(c,h,true)).forEachIndexed{op,pair->
                                pages108.add("du$j-$op",name,pair.first,state,pair.first+" ↗",Instrument108.open(c,id,640+j*3+op,pair.second))
                            }
                        }
                    }
                }
            }
            1->{
                val home=desk("home")
                open(R.id.deck_title,home)
                if(!visible || Cloud84.me.isEmpty() || Private93.hidden(c,Cloud84.me,"")){
                    row(0,"Open messages",home,"New",home,"Read threads or write a message")
                    row(1,"Files and transfers",desk("files"),"Calls",desk("calls"),when{Cloud84.me.isBlank()->"Sign in to DU to share files";!visible->"Private preview · Open to check progress";FileMotion105.active()->"Transfer in progress";else->"No active transfer · Review sent files"})
                    row(2,"Private previews",edit,"Edit",edit,"Choose which details appear here")
                    row(3,"Find a contact",desk("contacts"),"People",desk("contacts"),"Search by name or number")
                }else{
                    Mail86.init(c)
                    val user=Cloud84.me
                    val chats=Mail86.list().asSequence().filter{!it.optBoolean("deleted") && !Private93.hidden(c,user,it.str("room")) &&
                        it.optJSONArray("members")?.length()==2 && it.members86().contains(user) && it.members86().distinct().size==2}
                        .map{msg->msg to msg.members86().first{it!=user}}
                        .filter{(_,h)->!s.unread || Mail86.unread90(user,h)>0}.toList()
                    if(chats.isEmpty()){
                        row(0,if(s.unread)"No unread conversations" else "No visible conversations",home,"Open")
                        row(1,"Choose a contact",desk("contacts"),"People")
                        row(2,"Files and transfers",desk("files"),"Files")
                        row(3,"Message filters",edit,"Edit")
                    }
                    val linked=if(chats.isNotEmpty() && s.icons)Contact110.linked(c) else emptyMap()
                    if(prefs(c).contains("inside$id")){
                        // Use the same account, room, name, snippet and unread filters as the dashboard.
                        chats.take(48).forEachIndexed{j,(msg,h)->
                            val count=Mail86.unread90(user,h)
                            val seen=Contact110.delivery(msg,user,h)
                            val stamp=Data76.stamp(msg.optLong("time"))
                            val snippet=if(s.snippets)msg.str("text").take(480) else ""
                            pages108.add("conversation1072$j",h.duName86(),snippet.ifBlank{"$count unread · $stamp"},
                                "$seen · $stamp\n$count unread · "+Contact110.status(h),"Reply ↗",
                                Instrument108.open(c,id,7300+j,ReplyDesk104Activity.launch(c,id,user,h)))
                        }
                    }
                    // Keep two neighbouring threads available even on the last page.
                    val inbox=k==1 && frame.w>=205 && frame.h>=170 && fmt==Format108() &&
                        Studio112.saved(c,id)==null && !prefs(c).getBoolean("tools126.$id",false)
                    val start=if(inbox && chats.isNotEmpty())Math.floorMod(page,chats.size) else slots(chats.size)
                    (if(inbox)chats.drop(start)+chats.take(start) else chats.drop(start)).take(4).forEachIndexed{j,(msg,h)->
                        val count=Mail86.unread90(user,h)
                        val name=h.duName86()
                        val state=Contact110.status(h)
                        val brief=if(s.snippets)msg.str("text").take(50) else ""
                        val mark=Contact110.delivery(msg,user,h)
                        val stamp=Data76.stamp(msg.optLong("time"))
                        val reply=ReplyDesk104Activity.launch(c,id,user,h)
                        val detail=listOf(mark,stamp,brief).filter{it.isNotBlank()}.joinToString(" · ")
                        row(j,name+if(rich)"" else "  ·  $mark",Chat86Activity.direct(c,h),if(count>0)"$count · Reply" else "Reply",reply,detail)
                        v.setOnClickPendingIntent(keys[j],Instrument108.open(c,id,680+j,reply))
                        if(s.icons){
                            v.putImage112(photos[j],Contact110.badge(linked[h]?.let{portrait(c,it)},name,count,state).also{portraits126[j]=it})
                            v.setContentDescription(photos[j],"$name · $state · $count unread")
                        }
                        val detailPage=pages108.add("thread$j",name,brief.ifBlank{mark},"$detail · $count unread · $state",
                            "Reply or record ↗",Instrument108.open(c,id,690+j,reply))
                        v.setOnClickPendingIntent(rows[j],detailPage)
                        v.setOnClickPendingIntent(photos[j],pages108.add("read$j",name,"Open conversation",stamp,"Read chat ↗",
                            Instrument108.open(c,id,700+j,Chat86Activity.direct(c,h))))
                    }
                }
            }
            2->{
                v.setViewVisibility(R.id.deck_clock,View.VISIBLE)
                v.setViewVisibility(R.id.deck_analog,if(s.analog)View.VISIBLE else View.GONE)
                v.setViewVisibility(R.id.deck_here,if(s.analog)View.GONE else View.VISIBLE)
                v.setString(R.id.deck_there,"setTimeZone",zone)
                Clock112.setup(c,id,v,R.id.deck_here)
                Clock112.setup(c,id,v,R.id.deck_there)
                val hourMode=prefs(c).getInt("clock112.$id",0).coerceIn(0,2)
                val captured=prefs(c).getLong("stamp112.$id",0L)
                val local=java.util.TimeZone.getDefault().id.substringAfterLast('/').replace('_',' ')
                row(0,local+"  /  "+zone.substringAfterLast('/').replace('_',' '),edit,Clock112.labels[hourMode])
                row(1,weather,edit,"Weather",edit,conditions)
                row(2,Journal111.stamp(System.currentTimeMillis(),"EEE, d MMM yyyy")+if(conditions.isBlank())"" else " · "+conditions,calendar,"Calendar")
                row(3,if(captured==0L)Instruments104.daylight(zone)
                    else "Marked "+Journal111.stamp(captured,"HH:mm:ss.SSS · d MMM"),edit,"Mark ms")
                footer("World clock   ·   ${Math.floorMod(section,2)+1}/2")
                send(R.id.deck_page,if(pages.size==1)"next" else "more")
            }
            3->{
                val all=DevelopUgandaModeProfiles.all().map{it.shortName to Intent(c,it.destination)}+
                    listOf("Workflow" to Intent(c,DevelopUgandaGeneralHubActivity::class.java),"Cinematic" to Intent(c,Cinema94::class.java),
                        "Main photo" to Intent(c,DevelopUgandaAllProCameraActivity::class.java).putExtra(PhotoLab.EXTRA,DevelopUgandaCameraPage.MAIN.name))
                val hints=listOf("Everyday photo and video","Start a live production","Short vertical video","Record a status",
                    "Speech and interviews","Plan, review and deliver","Film stocks and grading","Saved photo setup")
                val order=listOf(s.firstCamera)+all.indices.filter{it!=s.firstCamera}
                val start=slots(all.size)
                order.drop(start).take(4).forEachIndexed{j,ix->
                    val (name,launch)=all[ix]
                    row(j,name,launch,"Open  ›",launch,hints[ix],ix)
                }
            }
            4,5->{
                val free=StatFs(c.filesDir.absolutePath).availableBytes/1e9
                val estimate=ProductionRunSheet.estimate(c,DevelopUgandaModeProfiles.selected(c).page)
                val store=DevelopUgandaV269StoryDeskStore
                pageLabel(2)
                if(Math.floorMod(section,2)==1){
                    if(mode==4){
                        val pending=store.SHOTS.filterNot{store.isShotDone(c,it)}
                        row(0,"${store.clipCount(c)} clips  ·  ${store.bestCount(c)} best",planner,"Review")
                        row(1,"${store.interviewCount(c)} interviews",planner,"Shots")
                        row(2,Rules76.clock(store.totalDurationMs(c))+" recorded",sheet,"Plan")
                        row(3,"${pending.size} shots left",planner,"Next",planner,if(visible)pending.firstOrNull().orEmpty() else "")
                    }else{
                        val mem=ActivityManager.MemoryInfo()
                        c.getSystemService(ActivityManager::class.java).getMemoryInfo(mem)
                        val pm=c.getSystemService(PowerManager::class.java)
                        val charging=c.getSystemService(BatteryManager::class.java).isCharging
                        row(0,"%.1f GB available RAM".format(java.util.Locale.US,mem.availMem/1e9),health,"Memory")
                        row(1,if(charging)"Charging" else "On battery",health,if(pm.isPowerSaveMode)"Saver" else "Power",health,Dials111.battery(c))
                        row(2,if(busy)"Recording priority" else "Preview available",health,"Workload",health,Dials111.load())
                        row(3,"${estimate.reserve} GB reserved",sheet,"Budget",sheet,estimate.margin.orEmpty())
                    }
                    return pages108.finish(v)
                }
                if(mode==4){
                    row(0,"Shot list  ·  ${store.progress(c)}%",planner,"Planner",planner,"${store.SHOTS.count{store.isShotDone(c,it)}} of ${store.SHOTS.size} complete")
                    row(1,if(visible)store.activeShot(c) else "Current shot",planner,"Review")
                }else{
                    val battery=c.getSystemService(BatteryManager::class.java)?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                    if((sample || frame.h>=249) && !busy){
                        val m=ActivityManager.MemoryInfo()
                        c.getSystemService(ActivityManager::class.java).getMemoryInfo(m)
                        val disk=c.filesDir.totalSpace
                        val data=listOf("BAT" to (battery?:-1),
                            "DISK" to if(disk>0)(100-100*c.filesDir.usableSpace/disk).toInt() else -1,
                            "RAM" to if(m.totalMem>0)(100-100*m.availMem/m.totalMem).toInt() else -1)
                        val gauge=if(sample || frame.h>=305)R.id.meter115 else R.id.chart111
                        v.setViewVisibility(gauge,View.VISIBLE)
                        v.putImage112(gauge,Meters115.health(data))
                        v.setContentDescription(gauge,data.joinToString { (label,percent)->label+" "+if(percent in 0..100)"$percent%" else "unavailable" })
                    }
                    row(0,"Battery   "+(battery?.takeIf{it in 0..100}?.let{"$it%"}?:"—"),health,"Health")
                    row(1,Pulse87.route(c),health,if(busy)"REC" else "Network")
                }
                row(2,"%.1f GB free".format(java.util.Locale.US,free),sheet,"Storage",sheet,"Internal  ·  ${estimate.copies} planned copies")
                row(3,estimate.capacity?.let{"≈ $it min available"}?:"Set plan bitrate",sheet,"Plan")
            }
            6->{
                val forecast=if(sample)"Cloudy · Wind 8 km/h" else conditions.ifBlank{if(s.city==0)"Kampala · Entebbe · Nairobi · London · Dubai" else "Open-Meteo · "+link.status+" · Tap refresh"}
                row(0,weather,edit,"Calendar",calendar,forecast)
                val feed=WorldFeeds103.read(c,Instruments104.sources[s.source])
                val story=if(s.news)feed.records.getOrNull(slots(feed.records.size,1)) else null
                val url=WorldFeeds103.safe(story?.url.orEmpty())
                if(!s.news){
                    row(1,forecast.substringBefore(" · Humidity").ifBlank{"Weather source · Open-Meteo"},edit,"Units",edit,air)
                    row(2,if(sample)"Humidity 73% · Rain 0 mm" else air.ifBlank{link.route+" · "+link.status},edit,"City",edit,"City · no GPS")
                    row(3,Journal111.stamp(System.currentTimeMillis(),"EEEE, d MMMM"),calendar,"News",edit,"Enable headlines in settings")
                }else{
                row(1,if(s.news)story?.title?:"Refresh headlines" else "News off · Edit",if(s.news && url.isNotEmpty())Intent(Intent.ACTION_VIEW,Uri.parse(url)) else edit,"News",edit,if(s.news)feed.source+(if(feed.failed)" · saved" else "") else "")
                row(2,"Calls",desk("phone"),"Messages",desk("home"))
                row(3,"Main camera",Intent(c,DevelopUgandaModeProfiles.all().first().destination),"Shots",planner)
                }
            }
        }
        if(mode==2){
            val cities1071=listOf(zone,"Europe/London","Asia/Dubai","Asia/Tokyo","America/New_York").distinct().take(3)
            cities1071.forEachIndexed{i,z->
                val tz=java.util.TimeZone.getTimeZone(z)
                val name=z.substringAfterLast('/').replace('_',' ')
                val at=System.currentTimeMillis()
                val time=Journal111.stamp(at,"EEE, d MMM · HH:mm:ss",tz)
                val delta=(tz.getOffset(at)-java.util.TimeZone.getDefault().getOffset(at))/60000
                val difference=when{
                    delta==0->"Same as local time"
                    else->"%d h %02d min".format(java.util.Locale.ROOT,kotlin.math.abs(delta)/60,kotlin.math.abs(delta)%60)+
                        (if(delta>0)" ahead" else " behind")
                }
                pages108.add("zone1071$i",name,time,"$difference · Time at refresh","Refresh",Page108.key(c,id,"refresh"))
            }
        }
        if(mode==2 || mode==6){
            pages108.add("city","Weather location",cities[s.city],conditions.ifBlank{"Select a city. No GPS required."},
                "Next city",Page108.key(c,id,"city"))
            pages108.add("units","Temperature",weather,"Weather from Open-Meteo","Switch °C / °F",Page108.key(c,id,"units"))
        }
        val shield=if(k in listOf(0,1,7,8))Contact110.guard(c,id,pages108) else null
        val activity=if(mode==1 && visible && Cloud84.me.isNotBlank() && !Private93.hidden(c,Cloud84.me,""))
            Contact110.pages(c,id,pages108,Cloud84.me,s) else null
        if(!safe && k!=8 && !(mode==2 && s.analog)){
            pages108.dashboard(listOf(17,18,32,19,20,30,33,31,15,29)[k]){
                deckFace(k,mode,s,zone,link,portraits126)
            }
        }
        val setup108=pages108.settings(Instrument108.open(c,id,3020,edit))
        val net108=pages108.network(Instrument108.open(c,id,3021,Intent(c,Network104Activity::class.java)))
        v.setOnClickPendingIntent(R.id.deck_edit,setup108)
        if(mode==6 || mode==2){
            val weatherRow=if(mode==6)0 else 1
            if(mode==6 && !s.news){
                v.setOnClickPendingIntent(keys[1],Page108.key(c,id,"go","units"))
                v.setOnClickPendingIntent(keys[2],Page108.key(c,id,"go","city"))
            }
            v.setOnClickPendingIntent(rows[weatherRow],Page108.key(c,id,"go","city"))
        }
        if(mode==2){
            v.setOnClickPendingIntent(keys[0],Page108.key(c,id,"clock112"))
            v.setOnClickPendingIntent(keys[3],Page108.key(c,id,"stamp112"))
            v.setContentDescription(keys[0],"Cycle system, 12 and 24 hour time")
            v.setContentDescription(keys[3],"Mark device time to milliseconds")
        }
        if(k==8){
            text(R.id.deck_page,"‹ Keypad")
            v.setOnClickPendingIntent(R.id.deck_page,Page108.key(c,id,"dial","0"))
        }
        v.setOnClickPendingIntent(R.id.deck_title,activity?:Page108.key(c,id,"go","row0"))
        if(activity!=null){
            text(R.id.deck_title,"Messages  ·  Activity")
            v.setContentDescription(R.id.deck_title,"Daily communication and missed activity")
        }else if(mode==1 && shield!=null && !sample){
            v.setOnClickPendingIntent(R.id.deck_title,shield)
        }
        v.setOnClickPendingIntent(R.id.signal_lamp,net108)
        v.setOnClickPendingIntent(R.id.signal_line,net108)
        if(frame.known && frame.small(fmt.density) && entries.isNotEmpty()){
            val first=entries.first()
            val primary=if(mode==6)Page108.key(c,id,"go","city") else activity?:Page108.key(c,id,"go","row0")
            val alt=entries.getOrNull(1)
            val extra=entries.drop(1).take(if(frame.h>=275)3 else 1).joinToString("  ·  "){it.first}
            return pages108.finish(Instrument108.draw(c,id,frame,fmt,symbol,s,if(mode==6)"Weather" else titles[mode],
                first.first,when(mode){
                    2->Journal111.stamp(System.currentTimeMillis(),"EEE, d MMM")+"    ·    "+entries.last().first
                    6->first.third
                    else->listOf(first.third,extra).filter{it.isNotBlank()}.joinToString("  ·  ")
                },primary,setup108,
                (if(k==8)"Keys" else "Open") to (if(k==8)Page108.key(c,id,"dial","0") else primary),if(mode==6 && s.news && alt!=null)"News" to Page108.key(c,id,"go","row1")
                    else (if(k==8 || k==7 || mode==2)"Next" else "Sync") to button(c,id,k,if(k==8 || k==7 || mode==2)"next" else "refresh"),
                link.light().second,zone=if(mode==2)zone else null))
        }
        return pages108.finish(v)
    }
}
