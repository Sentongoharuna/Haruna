package com.sentongoharuna.pulse

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.sentongoharuna.pulse.Page108.Section
import com.sentongoharuna.pulse.Scroll125.Entry

/** All navigation is addressed to the bound copy. Only a labelled action may leave the widget. */
internal object Pages1072 {
    const val INDEX="pages1072"
    const val STATUS="health1072"

    fun preview(c:Context,base:RemoteViews)=RemoteViews(c.packageName,R.layout.dock1072).apply{
        removeAllViews(R.id.slot1072)
        addView(R.id.slot1072,base)
    }

    fun dock(c:Context,id:Int,base:RemoteViews):RemoteViews {
        if(id<=0 || Monitor125.busy())return base
        val owner=AppWidgetManager.getInstance(c).getAppWidgetInfo(id)?.provider?:return base
        if(owner.packageName!=c.packageName)return base
        val f=Frame108.read(c,id)
        val short=f.known && f.h<186
        return RemoteViews(c.packageName,if(short)R.layout.short_dock1072 else R.layout.dock1072).apply{
            removeAllViews(R.id.slot1072)
            addView(R.id.slot1072,base)
            setOnClickPendingIntent(R.id.pages1072,Page108.key(c,id,"go",INDEX))
            if(!short){
                setOnClickPendingIntent(R.id.status1072,Page108.key(c,id,"go",STATUS))
                setOnClickPendingIntent(R.id.reload1072,Page108.key(c,id,"refresh"))
                val number=Ids126.providers.indexOf(owner.className.substringAfterLast('.'))+1
                if(number>0){
                    PhoneLinks1078.band(c,this,id,number,f)
                    val feature=Catalog1077.cards(c,number).first{it.key.startsWith("focus.")}
                    val ink=Catalog1077.accent(number)
                    setTextColor(R.id.pages1072,ink)
                    Choice1077.accent(this,R.id.focus1077,ink)
                    setTextViewText(R.id.reload1072,"↻")
                    setTextViewTextSize(R.id.reload1072,android.util.TypedValue.COMPLEX_UNIT_SP,22f)
                    setContentDescription(R.id.reload1072,"Refresh")
                    setTextViewText(R.id.focus1077,if(f.w<300)"Explore" else feature.liveTitle(number))
                    setOnClickPendingIntent(R.id.focus1077,Page108.key(c,id,"go",feature.key))
                }
                if(f.w<205){
                    setViewVisibility(R.id.focus1077,View.GONE)
                    setViewVisibility(R.id.status1072,View.GONE)
                    setTextViewText(R.id.pages1072,"Pages")
                    setTextViewText(R.id.reload1072,"↻")
                    setContentDescription(R.id.reload1072,"Refresh")
                }
            }
        }
    }

    fun rows(pages:Map<String,Section>,at:Int):List<Entry> = buildList{
        if(at>=0){
            val (key,s)=pages.entries.elementAt(at)
            val reading=listOf(s.body,s.detail).filter{it.isNotBlank()}.distinct().joinToString("\n")
            add(Entry(key,s.title,reading.ifBlank{s.label}))
        }
        pages.entries.forEachIndexed{i,(key,s)->
            if(i!=at){
                val text=if(s.body.isBlank() || s.body==s.title)s.detail.ifBlank{s.label} else s.body
                val snippet=text.replace('\n',' ').trim()
                add(Entry(key,"${(i+1).toString().padStart(2,'0')}    ${s.title}    ›",
                    if(snippet.length>112)snippet.take(111)+"…" else snippet))
            }
        }
    }

    // Keep a useful next step inside this copy even when an optional tool needs an Activity.
    fun related(key:String,keys:List<String>):String{
        val choices=when{
            key in setOf("studio112","advanced","editor1073")->listOf("layout","colour")
            key=="permissions107"->listOf(STATUS)
            key.startsWith("article") || key in setOf("report","licence","map")->listOf("sources","region")
            key in setOf("overview","visible112","add112")->listOf("agenda1071","time5","network")
            key=="networkTools"->listOf("network")
            key.startsWith("entry")->listOf("desk1073","network")
            else->listOfNotNull(keys.firstOrNull{it.startsWith("plan1072.")},"personal","activity","network","layout")
        }
        return choices.firstOrNull{it!=key && it in keys}?:STATUS
    }

    fun screen(c:Context,id:Int,pages:LinkedHashMap<String,Section>,panels:Map<String,Section> = emptyMap(),graph:android.graphics.Bitmap?=null):RemoteViews? {
        if(id<=0)return null
        val prefs=Deck104.prefs(c)
        val selected=prefs.getString("inside$id",null)?:return null
        val owner=AppWidgetManager.getInstance(c).getAppWidgetInfo(id)?.provider?:return null
        if(owner.packageName!=c.packageName)return null
        val number=Ids126.providers.indexOf(owner.className.substringAfterLast('.'))+1
        if(number==0)return null
        val copy=WidgetChecks1071.Copy(number,owner,id)
        fun op(action:String,key:String="")=Page108.key(c,id,action,key)
        val frame=Frame108.read(c,id)
        val busy=Monitor125.busy()
        // Detail-only readings. No camera session or microphone is opened by these commands.
        if(!busy && number in 19..27){
            val plans=linkedMapOf<String,Section>()
            val store=DevelopUgandaV269StoryDeskStore
            val selectedMode=DevelopUgandaModeProfiles.selected(c)
            val modes=DevelopUgandaModeProfiles.all().sortedByDescending{it.page==selectedMode.page}
            for(mode in modes){
                val plan=ProductionRunSheet.estimate(c,mode.page)
                val photo=PhotoSettings.read(c,mode.page)
                val rate=plan.manualRate.takeIf{it>0}?:plan.target
                val details=listOfNotNull(
                    "Storage reserve   ${plan.reserve} GB  ·  Copies   ${plan.copies}",
                    rate?.let{"Planning bitrate   $it Mbps"},
                    plan.margin,
                    "Photo   ${photo.title} · ${PhotoSettings.looks[photo.look]}"+if(photo.raw)" · RAW" else "")
                plans["plan1072."+mode.page.name]=Section(mode.shortName+"  /  Run sheet",
                    plan.reading,details.joinToString("\n"),"Refresh",op("refresh"))
            }
            if(store.shotListEnabled(c) && !Call76.locked(c)){
                val done=store.SHOTS.count{store.isShotDone(c,it)}
                plans["progress1072"]=Section("Production","${store.progress(c)}% complete",
                    "$done of ${store.SHOTS.size} shots · ${store.clipCount(c)} clips\n"+
                    "${store.bestCount(c)} best · ${store.interviewCount(c)} interviews\n"+
                    Rules76.clock(store.totalDurationMs(c))+" recorded","Refresh",op("refresh"))
            }
            val original=pages.toMap()
            pages.clear()
            pages.putAll(plans)
            pages.putAll(original)
        }
        val cards=Catalog1077.cards(c,number)
        // Providers often give several buttons the same widget title. Preserve
        // their underlying values and destinations but name each route clearly.
        if(!busy){
            val repeated=pages.values.groupingBy{it.title}.eachCount()
            for(design in cards){
                val old=pages[design.key]?:continue
                if((repeated[old.title]?:0)<2 || design.title==old.title)continue
                val reading=if(old.title==copy.name || old.title in old.body)old.body
                    else listOf(old.title,old.body).filter{it.isNotBlank()}.joinToString(" · ")
                pages[design.key]=old.copy(title=design.liveTitle(number),body=reading)
            }
        }
        val additions=cards.filter{it.key.startsWith("focus.")}
        val focus=Focus1077(c,id,number,pages)
        if(!busy){
            for(card in additions){
                val match=card.matches(pages.keys).firstOrNull()
                pages[card.key]=panels[card.title]?:Section(card.title,
                    pages[match]?.body?:copy.name,"","Details",op("go",match?:STATUS))
            }
        }
        fun nameFocus(){
            if(busy)return
            for(design in additions){
                val s=pages[design.key]?:continue
                val label=design.liveTitle(number)
                if(s.title!=label)pages[design.key]=s.copy(title=label)
            }
        }
        if(!busy)PhoneLinks1078.pages(c,id,number,pages)
        if(!busy && selected==STATUS){
            val report=runCatching{WidgetChecks1071.scan(c,copy).single()}.getOrNull()
            pages[STATUS]=Section("Status · "+copy.name,
                report?.issues?.joinToString("\n")?.ifBlank{"No setup issues detected"}?:"Could not read status",
                report?.info?.joinToString("\n").orEmpty(),"Refresh",op("refresh"))
        }else pages[STATUS]=Section("Widget status",copy.name,"Check data sources and permissions","Refresh",op("refresh"))
        if(!busy && selected.startsWith(Catalog1077.PREVIEW)){
            val sample=selected.substringAfter('.').toIntOrNull()?:0
            return Catalog1077.preview(c,id,number,sample,pages)
        }
        if(selected.startsWith(Actions1074.PREFIX)){
            nameFocus()
            return Actions1074.panel(c,id,selected.removePrefix(Actions1074.PREFIX),pages,frame.known && frame.h<151,number)
        }
        val keys=pages.keys.toList()
        val index=keys.indexOf(selected)
        if(selected!=INDEX && index<0){
            if(prefs.getString("inside$id",null)==selected)prefs.edit().also{Trail1071.clear(it,id)}.apply()
            return null
        }
        val at=if(index<0)-1 else Math.floorMod(index+prefs.getInt("turn$id",0),keys.size)
        val active=keys.getOrNull(at)
        val card=additions.firstOrNull{it.key==active}
        if(card!=null && !busy && card.title !in panels){
            pages[card.key]=focus.make(card)
        }
        nameFocus()
        val page=if(at<0)null else pages.getValue(keys[at])
        // Entering from the index pushes it once. Sibling turns replace only the leaf.
        val turn=if(at<0)"go" else "switch1071"
        val previous=op(turn,keys[if(at<=0)keys.lastIndex else at-1])
        val next=op(turn,keys[(at+1)%keys.size])
        val openIndex=op("go",INDEX)
        val short=frame.known && frame.h<151
        val narrow=frame.known && frame.w<237
        val outside=page?.outside()==true
        val related=if(outside)related(keys[at],keys) else null
        val view=RemoteViews(c.packageName,if(short)R.layout.browse_short1072 else R.layout.browse1072)
        with(view){
            fun tap(k:Int,p:PendingIntent)=setOnClickPendingIntent(k,p)
            tap(R.id.back108,op("back"))
            tap(R.id.next108,next)
            tap(R.id.prev108,previous)
            val primary=when{
                page==null -> next
                related!=null -> op("go",related)
                outside -> openIndex
                else -> page.target?:openIndex
            }
            tap(R.id.do108,primary)
            val action=when{
                page==null->"Open first"
                related!=null->pages.getValue(related).title.substringBefore(" · ")
                outside || page.target==null->"All pages"
                else->page.label.ifBlank{"Update"}
            }
            setTextViewText(R.id.do108,action)
            setContentDescription(R.id.do108,action)
            setViewVisibility(R.id.leave1073,if(outside)View.VISIBLE else View.GONE)
            setTextViewText(R.id.leave1073,"⋯")
            setOnClickPendingIntent(R.id.leave1073,if(outside)op("go",Actions1074.PREFIX+keys[at]) else null)
            if(outside)setContentDescription(R.id.leave1073,"More actions · "+page?.title)
            if(!short){
                val ink=Catalog1077.accent(number)
                val showAccess=frame.h>=200 && !busy && (active==STATUS || active?.startsWith("phone1078.")==true)
                setViewVisibility(R.id.access1078,if(showAccess)View.VISIBLE else View.GONE)
                if(showAccess){
                    setTextColor(R.id.access1078,ink)
                    tap(R.id.access1078,Instrument108.open(c,id,10780,Intent(c,WidgetAccess107Activity::class.java)
                        .putExtra("number",number).putExtra("id",id)))
                }
                setTextColor(R.id.home1071,ink)
                setTextColor(R.id.index1072,ink)
                setTextColor(R.id.title108,android.graphics.Color.WHITE)
                Choice1077.accent(this,R.id.do108,ink)
                if(card!=null && !busy && frame.w>=300 && frame.h>=224){
                    Choice1077.shortcuts(c,this,id,number,pages,card.matches(pages.keys))
                }else Choice1077.strip(c,this,id,number,active,frame,busy)
                setViewVisibility(R.id.study1077,if(frame.w<290 || busy || active?.startsWith("phone1078.")==true)View.GONE else View.VISIBLE)
                val demo=if(active==null)0 else cards.indexOfFirst{Catalog1077.route(it,pages)==active}.coerceAtLeast(0)
                tap(R.id.study1077,op("go",Catalog1077.PREVIEW+demo))
                setTextViewText(R.id.title108,if(at<0)copy.name else page?.title)
                setTextViewText(R.id.index1072,if(at<0)"${keys.size} pages" else "${at+1} / ${keys.size}")
                tap(R.id.title108,if(at<0)op("home126") else openIndex)
                tap(R.id.home1071,op("home126"))
                tap(R.id.refresh108,op("refresh"))
                tap(R.id.index1072,if(page==null)op("go",STATUS) else openIndex)
                if(narrow){
                    setViewVisibility(R.id.index1072,View.GONE)
                    setViewVisibility(R.id.refresh108,View.GONE)
                    setTextViewText(R.id.back108,"‹")
                }
            }else{
                tap(R.id.home1071,op("home126"))
                if(frame.w<178)setViewVisibility(R.id.home1071,View.GONE)
            }
        }
        val template=Intent(c,PageReceiver108::class.java).setAction("du.scroll.$id")
            .putExtra("op","scroll").putExtra("id",id)
        val content=rows(pages,at).toMutableList()
        if(at>=0){
            val first=content.first()
            val note=if(outside)"\n⋯  More actions · "+page!!.label.replace("↗","").trim() else ""
            content[0]=first.copy(key=INDEX,text=first.text+note)
        }
        if(card!=null){
            val source=card.matches(pages.keys)
            content.subList(1,content.size).sortBy{source.indexOf(it.key).takeIf{j->j>=0}?:Int.MAX_VALUE}
        }
        if(active?.startsWith("phone1078.")==true || active==STATUS){
            content.subList(1,content.size).sortBy{!it.key.startsWith("phone1078.")}
        }
        val chart=if(at>=0 && !busy && !short)graph?:Chart1077.make(c,id,number,keys[at],page!!,pages) else null
        Scroll125.bind(c,view,template,content.mapIndexed{j,r->
            r.copy(number=number,lead=at>=0 && j==0,graph=if(j==0)chart else null)
        },id)
        return view
    }
}
