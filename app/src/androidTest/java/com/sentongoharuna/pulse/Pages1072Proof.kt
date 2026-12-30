package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.app.PendingIntent
import android.view.ViewGroup
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.SystemClock
import android.view.View
import android.widget.ListView
import android.widget.TextView
import java.io.File

/** Read back the RemoteViews actually posted to Android, including wrapper/size variants. */
internal fun provePages1072(test:Instrumentation,c:Context,host:AppWidgetHost,copies:Map<Int,Int>,dir:File,launchTools:Boolean,cycleCameras:Boolean){
    val tools=mutableListOf<Launch1074>()
    val cases=File(dir,"tools.csv").apply{writeText("widget,key,localPanel,back\n")}
    val manager=AppWidgetManager.getInstance(c)
    val shots=File(dir,"Pages").apply{mkdirs()}
    val csv=File(dir,"pages.csv").apply{writeText("number,widget,rows,scrolled,detail,back,home\n")}
    val buttons=File(dir,"buttons.csv").apply{
        writeText("number,widget,homeBindings,homeClicks,rowClicks,primaryBindings,primaryClicks,externalActions,navClicks,homeDispatches,primaryDispatches,updatesObserved,result\n")
    }
    // Android 15 RemoteViews stores each click token on its target view. Inspect
    // the posted token rather than inferring its type from a translated label.
    val tag=c.resources.getIdentifier("pending_intent_tag","id","android")
    check(tag!=0){"Android 15 click tag unavailable"}
    fun token(v:View):PendingIntent{
        val pi=requireNotNull(v.getTag(tag) as? PendingIntent){"Missing click token ${v.id}"}
        check(pi.creatorPackage==c.packageName && v.hasOnClickListeners() && v.isEnabled)
        return pi
    }
    val prefs=Deck104.prefs(c)
    val w=c.dp76(if(c.resources.configuration.screenWidthDp>=640)620 else 366)
    val h=c.dp76(385)
    fun exact(x:Int)=View.MeasureSpec.makeMeasureSpec(x,View.MeasureSpec.EXACTLY)
    fun ui(body:()->Unit){
        var error:Throwable?=null
        test.runOnMainSync{try{body()}catch(t:Throwable){error=t}}
        error?.let{throw it}
    }
    val deferred=mutableListOf<()->Unit>()
    fun checkCopy(number:Int,id:Int){
        val label=Ids126.names[number-1]
        File(dir,"step.txt").writeText("Widget $number $label")
        android.util.Log.i("DU1074","Starting widget $number")
        var step="home"
        val dashboard=mutableListOf<Pair<View,PendingIntent>>()
        var expected=0
        var homeClicks=0
        var navClicks=0
        var primaryClicks=0
        var handoffs=0
        fun collect(v:View){
            if(v.visibility!=View.VISIBLE)return
            if(v.hasOnClickListeners() && v.getTag(tag) is PendingIntent)dashboard.add(v to token(v))
            if(v is ViewGroup)for(j in 0 until v.childCount)collect(v.getChildAt(j))
        }
        fun read(key:Int,block:(View)->Unit){
            val until=SystemClock.elapsedRealtime()+6000
            var found=false
            while(!found){
                ui{
                    val view=host.createView(c,id,manager.getAppWidgetInfo(id))
                    view.measure(exact(w),exact(h))
                    view.layout(0,0,w,h)
                    val badge=view.findViewById<TextView>(R.id.index1072)?.text?.toString().orEmpty()
                    val ready=when(step){
                        "pages","back" -> badge.endsWith("pages")
                        "tools" -> view.findViewById<View>(R.id.launch1074)!=null
                        else -> expected==0 || badge.startsWith("$expected /")
                    }
                    if(ready && view.findViewById<View>(key)!=null){
                        found=true
                        block(view)
                    }
                }
                check(found || SystemClock.elapsedRealtime()<until){"$number $label missing $step $expected"}
                if(!found)SystemClock.sleep(30)
            }
        }
        fun click(v:View,key:Int){
            val button=v.findViewById<View>(key)
            check(token(button).isBroadcast && button.performClick()){"$label $step unbound"}
            navClicks++
        }
        fun waitFor(condition:(String)->Boolean){
            val until=SystemClock.elapsedRealtime()+5000
            while(!condition(prefs.getString("inside$id","").orEmpty())){
                check(SystemClock.elapsedRealtime()<until){"$number $label $step did not navigate"}
                SystemClock.sleep(15)
            }
        }
        // Bind a real launcher host before each capture. Keep one scaled image
        // in memory and never mix the demo art with live-route evidence.
        val all=if(!launchTools && !cycleCameras && c.resources.configuration.screenWidthDp<640)
            File(shots,"Live").apply{mkdirs()} else null
        var serial=0
        fun record(v:View,route:String){
            val folder=all?:return
            val name="%02d-%03d.jpg".format(java.util.Locale.ROOT,number,++serial)
            val width=640
            val b=Bitmap.createBitmap(width,h*width/w,Bitmap.Config.ARGB_8888)
            try{
                val canvas=Canvas(b)
                canvas.scale(width.toFloat()/w,width.toFloat()/w)
                v.draw(canvas)
                File(folder,name).outputStream().use{check(b.compress(Bitmap.CompressFormat.JPEG,90,it))}
                File(folder,"routes.tsv").appendText(name+"\t"+number+"\t"+route+"\n")
            }finally{b.recycle()}
        }
        fun capture(v:View,name:String){
            val b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
            v.draw(Canvas(b))
            File(shots,name+".png").outputStream().use{b.compress(Bitmap.CompressFormat.PNG,100,it)}
            b.recycle()
        }
        read(R.id.pages1072){
            if(number==34 || number in 37..40)check(it.findViewById<View>(R.id.plate126)!=null){"$label lost its dashboard"}
            collect(it)
            check(dashboard.size>3){"$label no controls"}
            record(it,"home")
            if(number==28)check(it.findViewById<TextView>(R.id.focus1077).text=="VPN status")
            capture(it,number.toString().padStart(2,'0')+"-home")
            click(it,R.id.pages1072)
            homeClicks++
        }
        step="pages"
        waitFor{it==Pages1072.INDEX}
        lateinit var index:View
        lateinit var list:ListView
        var count=0
        var scrolled=false
        read(R.id.scroll125){view->
            index=view
            list=view.findViewById(R.id.scroll125)
            count=list.count
            check(count>=2 && list.childCount>0){"$label empty list ($count)"}
            record(view,Pages1072.INDEX)
            capture(view,number.toString().padStart(2,'0')+"-pages")
            if(list.canScrollVertically(1)){
                val y=list.getChildAt(0).top
                list.scrollListBy(c.dp76(100))
                scrolled=list.firstVisiblePosition>0 || list.getChildAt(0).top<y
                check(scrolled){"$label did not scroll"}
            }
        }
        val designs=Catalog1077.cards(c,number)
        val extra=designs.filter{it.key.startsWith("focus.")}.map{it.key}
        if(!launchTools && !cycleCameras){
            step="sample"
            ui{ click(index,R.id.study1077) }
            waitFor{it=="study.0"}
            expected=0
            read(R.id.art1077){v->
                check(v.findViewById<TextView>(R.id.title108).text.startsWith("SAMPLE"))
                check(v.findViewById<android.widget.ImageView>(R.id.art1077).drawable!=null)
                capture(v,number.toString().padStart(2,'0')+"-sample")
                click(v,R.id.prev108)
            }
            waitFor{it=="study."+designs.lastIndex}
            read(R.id.art1077){v->click(v,R.id.back108)}
            waitFor{it==Pages1072.INDEX}
        }
        // Use every real fill-in intent from this directory snapshot, including
        // rows initially below the fold. Read the posted result after each tap.
        val routes=mutableMapOf<PendingIntent,String>()
        val seen=mutableSetOf<String>()
        val local=mutableListOf<Pair<View,PendingIntent>>()
        for(i in 0 until count){
            step="row ${i+1}"
            expected=i+1
            val before=prefs.getString("inside$id","")
            ui{
                // The Android collection handler walks from the clicked child
                // up to its AdapterView to obtain the broadcast template.
                list.setSelectionFromTop(i,0)
                list.requestLayout()
                list.measure(exact(list.width),exact(list.height))
                list.layout(list.left,list.top,list.right,list.bottom)
                val child=requireNotNull(list.getChildAt(i-list.firstVisiblePosition)){
                    "$label could not bring row $i into view"
                }
                check(child.parent===list && list.getPositionForView(child)==i)
                check(list.performItemClick(child,i,list.adapter.getItemId(i))){"$label row $i unbound"}
            }
            waitFor{it.isNotEmpty() && it!=before && it!=Pages1072.INDEX}
            var more:String?=null
            read(R.id.index1072){v->
                val key=requireNotNull(prefs.getString("inside$id",null))
                record(v,key)
                check(seen.add(key)){"$label duplicate row $i"}
                routes[Page108.key(c,id,"go",key)]=key
                for(k in listOf(R.id.back108,R.id.title108,R.id.home1071,R.id.refresh108,
                        R.id.prev108,R.id.index1072,R.id.next108,R.id.do108)){
                    val b=v.findViewById<View>(k)
                    check(b.width>0 && b.height>0 && token(b).isBroadcast){"$label row $i invalid control $k"}
                }
                val primary=v.findViewById<TextView>(R.id.do108)
                check(primary.text.isNotBlank())
                val button=token(primary)
                if(key.startsWith("focus.") && listOf("month1","month-1","week","counts","goal","repeat","reconnect","pace","severity","order","alerts").any{
                    button==Page108.key(c,id,"adjust1077",it)
                }){
                    check(button.isBroadcast)
                    // Don't enable VPN recovery, modify calendar visibility or change shared settings in a navigation test.
                }else local.add(primary to button)
                val ext=v.findViewById<View>(R.id.leave1073)
                if(ext.visibility==View.VISIBLE){
                    check(token(ext).isBroadcast && ext.contentDescription.isNotBlank())
                    more=key
                    check(ext.performClick())
                    handoffs++
                }
                if(key in Choice1077.options){
                    val strip=v.findViewById<ViewGroup>(R.id.choices1077)
                    check(strip.visibility==View.VISIBLE)
                    val choices=(0 until strip.childCount).map{strip.getChildAt(it)}.filter{it.visibility==View.VISIBLE}
                    check(choices.size==Choice1077.options.getValue(key).size)
                    choices.forEachIndexed{j,opt->
                        check(opt.width>0 && token(opt)==Page108.key(c,id,"option1077","$key.$j"))
                    }
                    if(key=="colour")capture(v,number.toString().padStart(2,'0')+"-palette")
                }
                if(key==extra.first()){
                    check(v.findViewById<TextView>(R.id.title108).text==designs.first{it.key==key}.liveTitle(number))
                    capture(v,number.toString().padStart(2,'0')+"-featured")
                }
                if(i==0)capture(v,number.toString().padStart(2,'0')+"-detail")
            }
            more?.let{key->
                step="tools"
                waitFor{it==Actions1074.PREFIX+key}
                read(R.id.launch1074){panel->
                    record(panel,Actions1074.PREFIX+key)
                    val launchButton=panel.findViewById<TextView>(R.id.launch1074)
                    check(token(launchButton).isActivity && launchButton.text.endsWith("↗")){"$number $key missing launch"}
                    val menu=panel.findViewById<ListView>(R.id.scroll125)
                    check(menu.count>=3 && menu.childCount>0 && launchButton.height>0)
                    if(handoffs==1)capture(panel,number.toString().padStart(2,'0')+"-tools")
                    tools.add(Launch1074(number,id,key,token(launchButton)))
                    val back=panel.findViewById<View>(R.id.back108)
                    check(token(back).isBroadcast && back.performClick())
                }
                step="return to $key"
                waitFor{it==key}
                read(R.id.index1072){check(it.findViewById<View>(R.id.leave1073).visibility==View.VISIBLE)}
                cases.appendText("$number,$key,ok,ok\n")
            }
            if(i==0){
                read(R.id.index1072){click(it,R.id.back108)}
                waitFor{it==Pages1072.INDEX}
            }
        }
        check(seen.containsAll(extra)){"Widget $number missing focus pages: ${extra-seen}"}
        check(seen.last()==Pages1072.STATUS)
        step="index counter"
        read(R.id.index1072){click(it,R.id.index1072)}
        waitFor{it==Pages1072.INDEX}
        fun turn(k:Int,n:Int){
            step="turn $n via ${c.resources.getResourceEntryName(k)}"
            expected=n
            read(R.id.index1072){click(it,k)}
        }
        step="back"
        expected=0
        read(R.id.next108){click(it,R.id.next108)}
        turn(R.id.prev108,1)
        turn(R.id.next108,count)
        turn(R.id.back108,1)
        waitFor{it==Pages1072.INDEX}
        // Preferences change before asynchronous providers finish posting the
        // list. Require the directory badge before pressing its primary button.
        step="pages"
        expected=0
        read(R.id.do108){click(it,R.id.do108)}
        turn(R.id.title108,1)
        waitFor{it==Pages1072.INDEX}
        step="pages"
        expected=0
        read(R.id.index1072){click(it,R.id.index1072)}
        waitFor{it==Pages1072.STATUS}
        turn(R.id.back108,count)
        waitFor{it==Pages1072.INDEX}
        expected=0
        routes[Page108.key(c,id,"go",Pages1072.INDEX)]=Pages1072.INDEX
        // Replay only navigational destinations and reversible appearance
        // settings. Never send a message, open a camera, or approve a VPN.
        val style=mutableSetOf<PendingIntent>()
        for(op in listOf("density","tint","point"))style.add(Page108.key(c,id,op))
        for(k in listOf("weight","digits","spacing","heading"))style.add(Page108.key(c,id,"format",k))
        val original=prefs.getString("format108.$id",null)
        fun navigate(v:View,pi:PendingIntent):Boolean{
            val to=routes[pi]?:return false
            step="local route"
            val prior=Delivery1071.read(id)
            ui{check(v.performClick())}
            waitFor{it==to && Delivery1071.read(id)!==prior}
            return true
        }
        for((v,pi) in local){
            if(navigate(v,pi))primaryClicks++
            else if(pi in style){
                step="appearance"
                val old=Format108.read(c,id)
                ui{check(v.performClick())}
                waitFor{Format108.read(c,id)!=old}
                primaryClicks++
            }
        }
        prefs.edit().putString("format108.$id",original).apply()
        for((v,pi) in dashboard){
            if(v.id!=R.id.pages1072 && navigate(v,pi))homeClicks++
        }
        step="return"
        ui{click(index,R.id.home1071)}
        waitFor{it.isEmpty()}
        read(R.id.pages1072){}
        if(number==41){
            val cells=dashboard.filter{c.resources.getResourceEntryName(it.first.id).startsWith("fr124_")}
            check(cells.size==75){"Fruit Rush controls ${cells.size}"}
            for((v,pi) in cells){
                step="game"
                val prior=Delivery1071.read(id)
                ui{check(pi.isBroadcast && v.performClick())}
                waitFor{Delivery1071.read(id)!==prior}
                homeClicks++
            }
        }
        // Defer refresh, paging, timer and other provider controls until after
        // all directory snapshots. A feed refresh can change another list.
        val excluded=listOf("torch","seal","retry").map{Page108.key(c,id,it)}
        val watch=Page108.key(c,id,"liveOn")
        fun remaining(pair:Pair<View,PendingIntent>):Boolean{
            val (v,pi)=pair
            return pi.isBroadcast && pi !in routes && pi !in style && pi !in excluded &&
                !(number==41 && c.resources.getResourceEntryName(v.id).startsWith("fr124_"))
        }
        val home=dashboard.filter(::remaining).map{it.second}
        val actions=local.filter(::remaining).map{it.second}
        val row="$number,$label,${dashboard.size},$homeClicks,$count,${local.size},$primaryClicks,$handoffs,$navClicks"
        deferred.add{
            var updates=0
            for(button in home+actions){
                val prior=Delivery1071.read(id)
                button.send()
                // A large multi-size view can be rejected before its compact
                // retry succeeds. Never count a rejection as a completed tap.
                val until=SystemClock.elapsedRealtime()+9000
                fun delivered()=Delivery1071.read(id)?.let{it!==prior && it.accepted}==true
                while(!delivered() && SystemClock.elapsedRealtime()<until)SystemClock.sleep(25)
                if(button==watch){
                    await1074("Live signals failed to start for $number"){LiveLink105.running}
                    Page108.key(c,id,"liveOff").send()
                    await1074("Live signals failed to stop for $number"){!LiveLink105.running}
                }
                check(delivered()){"Widget $number button $updates of ${home.size}+${actions.size} missing refresh"}
                updates++
            }
            buttons.appendText("$row,${home.size},${actions.size},$updates,pass\n")
        }
        csv.appendText("$number,$label,$count,$scrolled,ok,ok,ok\n")
    }
    val errors=mutableListOf<String>()
    for((number,id) in copies){
        try{checkCopy(number,id)}
        catch(e:Exception){
            errors.add("$number "+(e.message?:e.javaClass.simpleName).take(105))
            android.util.Log.e("DUWidget","Page check $number",e)
        }
    }
    check(errors.isEmpty()){errors.joinToString(" / ")}
    if (cycleCameras) {
        val shortcuts = tools.filter { it.number == 24 && it.key.startsWith("open") }
        check(shortcuts.size == 5)
        proveLaunch1074(test,c,List(10) { shortcuts }.flatten(),dir,cycleCameras=true)
        return
    }
    check(tools.size>=259){"Only ${tools.size} tool actions"}
    if(launchTools)proveLaunch1074(test,c,tools,dir)
    else {
        val owner=test.startActivitySync(android.content.Intent(c,WidgetControl1071Activity::class.java)
            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
        try{
            // Exercise a quick cancellation before the service has been promoted.
            ui{LiveLink105.request(c,true);LiveLink105.request(c,false)}
            SystemClock.sleep(1000)
            check(!LiveLink105.running)
            deferred.forEach{it()}
            // Collect live positions after the fixed directory snapshots. A feed
            // may legitimately be unavailable. Navigation must still work offline.
            val report=File(shots,"map-checks.txt")
            for((number,source) in listOf(7 to WorldFeeds103.QUAKE,6 to WorldFeeds103.AIR,10 to WorldFeeds103.ISS)){
                val id=copies.getValue(number)
                WorldFeeds103.acquire(c,source)
                val feed=WorldFeeds103.read(c,source)
                Page108.key(c,id,"go",Map1076.PAGE).send()
                await1074("Map $number did not open"){prefs.getString("inside$id",null)==Map1076.PAGE}
                fun press(key:Int,shot:String?=null){
                    val prior=Delivery1071.read(id)
                    var tapped=false
                    await1074("Map $number button $key missing"){
                        ui{
                            val v=host.createView(c,id,manager.getAppWidgetInfo(id))
                            v.measure(exact(w),exact(h))
                            v.layout(0,0,w,h)
                            val button=v.findViewById<View>(key)
                            if(button!=null && button.visibility==View.VISIBLE && button.width>0 && button.height>0){
                                if(shot!=null){
                                    val b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
                                    v.draw(Canvas(b))
                                    // The launcher may dispatch touches even when a weighted
                                    // single-line TextView has scrolled its text out of view.
                                    fun checkLabels(child:View){
                                        if(child.visibility!=View.VISIBLE)return
                                        if(child is ViewGroup)for(j in 0 until child.childCount)checkLabels(child.getChildAt(j))
                                        if(child !is TextView || !child.hasOnClickListeners())return
                                        val pos=android.graphics.Rect()
                                        child.getDrawingRect(pos)
                                        (v as ViewGroup).offsetDescendantRectToMyCoords(child,pos)
                                        check(child.text.isNotBlank() && (pos.top until pos.bottom).any{y->
                                            (pos.left until pos.right).any{x->
                                                val pixel=b.getPixel(x,y)
                                                android.graphics.Color.green(pixel)>150 && android.graphics.Color.blue(pixel)>150
                                            }
                                        }){"Map $number missing visible label for ${child.text}"}
                                    }
                                    checkLabels(v)
                                    File(shots,"$number-$shot.png").outputStream().use{check(b.compress(Bitmap.CompressFormat.PNG,100,it))}
                                    b.recycle()
                                }
                                check(token(button).isBroadcast && button.performClick())
                                tapped=true
                            }
                        }
                        tapped
                    }
                    await1074("Map $number button $key failed"){Delivery1071.read(id)?.let{it!==prior && it.accepted}==true}
                }
                for(key in listOf(R.id.atlasZoom,R.id.atlasEast,R.id.atlasWest,R.id.atlasNorth,R.id.atlasSouth,
                        R.id.atlasNext,R.id.atlasPrev,R.id.atlasWide,R.id.atlasPoint))press(key)
                press(R.id.atlasImage,"focus")
                press(R.id.atlasHome,"atlas")
                await1074("Map home"){prefs.getString("inside$id",null).isNullOrEmpty()}
                ui{
                    val v=host.createView(c,id,manager.getAppWidgetInfo(id))
                    v.measure(exact(w),exact(h))
                    v.layout(0,0,w,h)
                    val b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
                    v.draw(Canvas(b))
                    File(shots,"$number-refreshed.png").outputStream().use{check(b.compress(Bitmap.CompressFormat.PNG,100,it))}
                    b.recycle()
                }
                report.appendText("$number $source checked=${feed.at} records=${feed.records.size} failed=${feed.failed} controls=pass width=$w\n")
            }
        }finally{ui{owner.finish()}}
    }
}
