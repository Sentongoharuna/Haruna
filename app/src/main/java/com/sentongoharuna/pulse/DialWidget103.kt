package com.sentongoharuna.pulse

import android.app.KeyguardManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.widget.RemoteViews

/** Draft digits live in memory. Number actions transfer once to the private phone task. */
class DialWidget103 : AppWidgetProvider() {
    override fun onAppWidgetOptionsChanged(c:Context,m:AppWidgetManager,id:Int,options:android.os.Bundle){
        onUpdate(c,m,intArrayOf(id))
    }
    override fun onUpdate(c:Context,m:AppWidgetManager,ids:IntArray){
        Signal104.schedule(c)
        ids.forEach{
            if(Deck104.prefs(c).getInt("page$it",0)%5==0)Contact110.post(c,m,it){render(c,it,current(it),speed=it in speedPages)}
            else Deck104.executor.execute{Deck104.update(c.applicationContext,it)}
        }
    }

    override fun onDisabled(c:Context){Signal104.schedule(c)}
    override fun onDeleted(c:Context,ids:IntArray){Studio112.forget(c,ids); ids.forEach{ forget(it); Deck104.clear(c,it) } }

    override fun onReceive(c:Context,i:Intent){
        if(i.action?.startsWith("du.deck104.")==true){
            if(i.action.orEmpty().endsWith(".home"))speedPages.remove(i.getIntExtra("widget",-1))
            if(Deck104.receive(this,c,i))return
        }
        if(i.action?.startsWith("du.dial103.")!=true){super.onReceive(c,i);return}
        val id=i.getIntExtra("widget",-1)
        val m=AppWidgetManager.getInstance(c)
        if(m.getAppWidgetInfo(id)?.provider!=ComponentName(c,javaClass))return
        if(Contact110.sealed(c,id))return
        val locked=c.getSystemService(KeyguardManager::class.java)?.isDeviceLocked!=false
        val command=i.action.orEmpty().substringAfterLast('.')
        if(command.substringBefore(':') in setOf("answer","reject","mute","unmute","hold","resume")){
            if(!locked)Phone108.handle(c,command)
            refreshCalls(c)
            return
        }
        if(command=="speed" && !locked){
            speedPages.add(id)
            Contact110.post(c,m,id){render(c,id,current(id),speed=true)}
            return
        }
        val pick=if(command.startsWith("pick:"))retrieve(c,id,command.substringAfter(':')) else null
        if(command.startsWith("pick:") && pick==null)return
        if(pick!=null)Deck104.prefs(c).edit().remove("inside$id").remove("turn$id").putInt("page$id",0).remove("offset$id").apply()
        val updated=when{
            pick!=null->pick
            locked->""
            command=="keys"->current(id)
            command=="candidate"->if(eligible(c,id))suggestions[id]?.firstOrNull()?.second?:current(id) else current(id)
            command.startsWith("load")->{
                val page=command.substringAfter(':',"").toIntOrNull()
                val slot=command.substringBefore(':').drop(4).toIntOrNull()?:return
                if(page==null || page!=Phone108.group(c,id) || slot !in 1..9 || !Phone108.personal(c))return
                Numbers104.get(c,slot,page)?:current(id)
            }
            else->edit(current(id),command)
        }
        forget(id)
        if(updated.isNotEmpty()){
            val clear=Runnable{
                forget(id)
                if(m.getAppWidgetInfo(id)?.provider==ComponentName(c,javaClass) && Deck104.prefs(c).getInt("page$id",0)%5==0)
                    Contact110.post(c,m,id){render(c,id,"")}
            }
            drafts[id]=Draft(updated,SystemClock.elapsedRealtime()+60000,clear)
            timer.postDelayed(clear,60000)
        }
        Contact110.post(c,m,id){render(c,id,updated,pressed=command)}
        if(updated.length>=2 && updated.all(Char::isDigit) && eligible(c,id)){
            val target=drafts[id]
            val app=c.applicationContext
            timer.postDelayed({
                if(drafts[id]===target && eligible(app,id))Deck104.executor.execute{
                    val matches=runCatching{
                        rank104(Data76.contacts(app).filter{!it.work},updated,emptyMap()).asSequence().mapNotNull{person->
                            val number=person.phone.filter{it.isDigit() || it=='+'}
                            if(Numbers104.plain(number))person.name to number else null
                        }.distinctBy{it.second}.take(5).toList()
                    }.getOrDefault(emptyList())
                    if(matches.isNotEmpty())timer.post{
                        if(drafts[id]===target && id !in speedPages && eligible(app,id) && Deck104.kind(app,id)==8){
                            suggestions[id]=matches
                            if(Deck104.prefs(app).getInt("page$id",0)%5!=0)return@post
                            Contact110.post(app,m,id){live108(app,id)}
                        }
                    }
                }
            },240)
        }
    }

    companion object {
        // Cache voice accounts briefly so keypad taps do not repeatedly call Telecom.
        private var simAt=0L
        private var simCache=emptyList<android.telecom.PhoneAccount>()
        @Synchronized private fun lines(c:Context,fresh:Boolean):List<android.telecom.PhoneAccount>{
            if(!Phone108.personal(c))return emptyList()
            val now=SystemClock.elapsedRealtime()
            if(fresh || simAt==0L || now-simAt>30000){
                simCache=Data76.sims(c);simAt=now
            }
            return simCache
        }
        private data class Draft(val number:String,val until:Long,val clear:Runnable)
        private data class Choice(val value:String,val until:Long)
        private val choices=java.util.concurrent.ConcurrentHashMap<String,Choice>()
        // Never put a contact number in a broadcast or permanent widget setting.
        internal fun choose108(c:Context,id:Int,value:String):PendingIntent?{
            val n=value.filter{it.isDigit() || it=='+'}
            if(!Numbers104.plain(n))return null
            val now=SystemClock.elapsedRealtime()
            choices.entries.removeIf{it.value.until<now}
            if(choices.size>256)choices.clear()
            val ticket=java.util.UUID.randomUUID().toString()
            val code="$id:$ticket"
            choices[code]=Choice(n,now+120000)
            timer.postDelayed({choices.remove(code)},120000)
            val i=Intent(c,DialWidget103::class.java).setAction("du.dial103.$id.pick:$ticket").putExtra("widget",id)
            return PendingIntent.getBroadcast(c,id,i,PendingIntent.FLAG_IMMUTABLE)
        }
        private fun retrieve(c:Context,id:Int,token:String)=choices.remove("$id:$token")?.takeIf{
            it.until>SystemClock.elapsedRealtime() && Deck104.style(c,id).names && Phone108.personal(c)
        }?.value
        private val drafts=java.util.concurrent.ConcurrentHashMap<Int,Draft>()
        private val suggestions=java.util.concurrent.ConcurrentHashMap<Int,List<Pair<String,String>>>()
        private fun eligible(c:Context,id:Int)=Deck104.style(c,id).names && Phone108.option(c,"match")==0 && Phone108.personal(c)
        internal fun live108(c:Context,id:Int)=render(c,id,current(id),id in speedPages)
        // Match the draft lifetime. A launcher update must not silently reinterpret a speed key.
        private val speedPages=java.util.concurrent.ConcurrentHashMap.newKeySet<Int>()
        private val timer by lazy { Handler(Looper.getMainLooper()) }
        internal fun clearPrivate(id:Int){
            forget(id)
            choices.keys.removeIf{it.startsWith("$id:")}
        }
        private fun forget(id:Int){ suggestions.remove(id); speedPages.remove(id);drafts.remove(id)?.let{timer.removeCallbacks(it.clear)} }
        private fun current(id:Int)=drafts[id]?.takeIf{it.until>SystemClock.elapsedRealtime()}?.number.orEmpty()
        internal fun take(c:Context,id:Int):String{
            val m=AppWidgetManager.getInstance(c)
            if(Contact110.sealed(c,id))return ""
            val n=current(id)
            forget(id)
            if(m.getAppWidgetInfo(id)?.provider!=ComponentName(c,DialWidget103::class.java))return ""
            Contact110.post(c,m,id){render(c,id,"")}
            return n
        }
        internal fun edit(raw:String,key:String)=when{
            key=="clear"->""
            key=="delete"->raw.dropLast(1)
            key=="+" && raw.isEmpty()->"+"
            key.length==1 && key[0] in "0123456789*#" && raw.length<32->raw+key
            else->raw
        }
        internal fun refreshCalls(c:Context){
            val app=c.applicationContext
            timer.post{
                runCatching{
                    val m=AppWidgetManager.getInstance(app)
                    m.getAppWidgetIds(ComponentName(app,DialWidget103::class.java)).forEach{id->
                        if(IslandInCallService.active()?.state==android.telecom.Call.STATE_RINGING && Phone108.personal(app)){
                            Deck104.prefs(app).edit().remove("inside$id").remove("turn$id").putInt("page$id",0).apply()
                        }
                        if(Deck104.prefs(app).getInt("page$id",0)%5==0)Contact110.post(app,m,id){render(app,id,current(id),speed=id in speedPages)}
                    }
                }
            }
        }
        internal fun render(c:Context,id:Int,n:String,speed:Boolean=false,skin:Skin104=Deck104.style(c,id),pressed:String=""):RemoteViews{
            if(Contact110.sealed(c,id)){
                forget(id)
                return Contact110.lockView(c,id)
            }
            val f=Frame108.read(c,id)
            val fmt=Format108.read(c,id)
            val call=if(id<0)null else IslandInCallService.active()
            val pages=Page108(c,id)
            fun desk108(slot:Int,dest:String,op:String?=null)=Instrument108.open(c,id,slot,DeskWidget86.launch(c,dest).apply{
                if(op!=null)putExtra("action104",op)
                if(dest=="keypad")putExtra("transfer103",id)
            })
            val groupPage=Phone108.group(c,id)
            val group=pages.add("group","Speed dial",Phone108.groups[groupPage],"Nine slots per group","Next group",Page108.key(c,id,"group"))
            val menu=pages.add("phone","DU Phone","Dialler and contacts","Open the keypad, go to recent calls or check your SIM lines.","Keypad",Page108.key(c,id,"dial","0"))
            listOf("Favourites","Contacts","Recent calls","Messages").forEachIndexed{index,title->
                pages.add("browse1072$index",title,"DU Phone · "+title,
                    "Use the arrows to move through this copy’s records.","Show "+title,Page108.key(c,id,"dial",(index+1).toString()))
            }
            val inspecting=Deck104.prefs(c).contains("inside$id")
            val lineList=if(f.known)lines(c,inspecting) else emptyList()
            val account=if(inspecting)lineList else emptyList()
            val sim=pages.add("sim","SIM lines",account.joinToString("\n"){Phone108.line(c,it)}.ifBlank{"No lines reported"},
                "Choose an available line for this call.","Choose SIM ↗",desk108(62,"keypad","sim"))
            val preferred=Deck104.prefs(c).getString("sim108.$id",null)
            account.forEachIndexed{j,line->
                val lineId=line.accountHandle.id
                pages.add("line$j","SIM "+(j+1),Phone108.line(c,line),
                    if(preferred==lineId)"Preferred for this keypad" else "Only applies to this keypad. Emergency calls use Android routing.",
                    if(preferred==lineId)"Use default" else "Prefer line",Page108.key(c,id,"line",if(preferred==lineId)"-" else lineId))
            }
            val net=pages.network(Instrument108.open(c,id,63,Intent(c,Network104Activity::class.java)))
            pages.add("tools","Phone settings","Keys & contacts","Configure number size, key shape, feedback, portraits and T9.",
                "Phone settings ↗",desk108(64,"settings"))
            val localKeys=Phone108.settings(c,id,pages)
            Contact110.guard(c,id,pages)
            val config=pages.settings(Instrument108.open(c,id,65,Intent(c,WidgetStudio104Activity::class.java).putExtra("widget",id)))
            fun dial(page:Int)=Page108.key(c,id,"dial",page.toString())
            if(call!=null || !skin.names) suggestions.remove(id)
            if(call?.state==android.telecom.Call.STATE_RINGING)Deck104.prefs(c).edit().remove("inside$id").remove("turn$id").apply()
            if(f.known && (f.w<244 || f.h<275 || fmt.density==0)){
                fun phone(dest:String,slot:Int)=Instrument108.open(c,id,slot,DeskWidget86.launch(c,dest).apply{
                    if(dest=="keypad")putExtra("transfer103",id)
                })
                val main=phone(if(call!=null)"active" else "keypad",41)
                return pages.finish(Instrument108.draw(c,id,f,fmt,Mark107.PHONE,skin,"DU Phone",call?.let{IslandPhone78.state(it)}?:"Keypad",
                    Link104.read(c).signal,if(call!=null || !f.rail && (f.w<101 || f.h<82))main else menu,config,"Recent" to dial(3),"People" to dial(2),
                    if(call==null)Link104.read(c).light().second else warm76))
            }
            val r=RemoteViews(c.packageName,R.layout.du_phone103)
            val taps126=mutableMapOf<Int,PendingIntent>()
            fun route126(view:Int,target:PendingIntent){
                taps126[view]=target
                r.setOnClickPendingIntent(view,target)
            }
            val type106=Rings104.read(c)
            Orbit107.mark(r,Mark107.PHONE,type106,skin.icons)
            type106.text(r,9,R.id.signal_bars)
            type106.text(r,11,R.id.signal_label,R.id.signal_reading)
            type106.text(r,12,R.id.d103log,R.id.d103contacts,R.id.d103tools,R.id.d103pin)
            type106.text(r,13,R.id.phone_last,R.id.phone_fast,R.id.phone_sim,R.id.phone_options,R.id.d103clear)
            type106.text(r,14,R.id.d103phone)
            type106.text(r,17,R.id.d103call)
            type106.text(r,19,R.id.d103number)
            type106.text(r,21,R.id.d103plus,R.id.d103del)
            val flags=PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            fun key(view:Int,key:String){
                val i=Intent(c,DialWidget103::class.java).setAction("du.dial103.$id.$key").putExtra("widget",id)
                route126(view,PendingIntent.getBroadcast(c,id,i,flags))
            }
            fun open(view:Int,dest:String,pinned:Boolean=false,transfer:Boolean=false){
                val i=DeskWidget86.launch(c,dest).setAction("du.desk103.$id.$view")
                    .putExtra("stars103",pinned)
                if(transfer)i.putExtra("transfer103",id)
                route126(view,PendingIntent.getActivity(c,id,i,flags))
            }
            val keys=intArrayOf(R.id.d103k0,R.id.d103k1,R.id.d103k2,R.id.d103k3,R.id.d103k4,R.id.d103k5,
                R.id.d103k6,R.id.d103k7,R.id.d103k8,R.id.d103k9,R.id.d103k10,R.id.d103k11)
            val order=Phone108.order(Phone108.copyOption(c,id,"order"))
            keys.forEachIndexed{j,v->key(v,order[j].toString())}
            key(R.id.d103plus,"+")
            key(R.id.d103del,"delete")
            key(R.id.d103clear,"clear")
            val masked=if(n.length<=3)n else "•".repeat((n.length-3).coerceAtMost(9))+n.takeLast(3)
            r.setTextViewText(R.id.d103number,masked.ifEmpty{"Enter number"})
            r.setTextViewText(R.id.d103call,if(n.isBlank())"Dial  ›" else "Review & call")
            open(R.id.d103call,"keypad",transfer=true)
            open(R.id.d103number,"keypad",transfer=true)
            r.setTextViewText(R.id.d103phone,"Pages  ›")
            route126(R.id.d103phone,Deck104.button(c,id,8,"next"))
            open(R.id.d103contacts,"contacts")
            open(R.id.d103pin,"contacts",true)
            open(R.id.d103log,"phone")
            open(R.id.d103tools,"settings")
            fun action(view:Int,op:String,transfer:Boolean=true){
                val launch=DeskWidget86.launch(c,"keypad").setAction("du.dialdesk104.$id.$view.$op")
                    .putExtra("action104",op).putExtra("group109",groupPage)
                if(transfer)launch.putExtra("transfer103",id)
                route126(view,PendingIntent.getActivity(c,id,launch,flags))
            }
            val accent=if(fmt.tint>0)Deck104.colors[fmt.tint-1] else if(Phone108.option(c,"colour")>0)Phone108.colour(c) else Deck104.colors[skin.tone]
            val backgrounds=intArrayOf(R.id.back108_0,R.id.back108_1,R.id.back108_2,R.id.back108_3,R.id.back108_4,R.id.back108_5,R.id.back108_6,R.id.back108_7,R.id.back108_8,R.id.back108_9,R.id.back108_10,R.id.back108_11)
            val normal=Phone108.plate(c,accent,false,id)
            val hot=Phone108.plate(c,accent,true,id)
            val size108=listOf(0,-2,2)[Phone108.copyOption(c,id,"size")]
            r.setTextViewTextSize(R.id.d103number,android.util.TypedValue.COMPLEX_UNIT_SP,(18+fmt.size+size108).toFloat())
            for(v in intArrayOf(R.id.d103phone,R.id.phone_options,R.id.phone_last,R.id.phone_sim,R.id.phone_fast))r.setTextColor(v,accent)
            r.setTextColor(R.id.d103number,if(n.isBlank())hint76 else ice76)
            val shift=Rings104.read(c).shift
            for(v in keys)r.setTextViewTextSize(v,android.util.TypedValue.COMPLEX_UNIT_SP,(skin.size+2+shift).coerceIn(12,21).toFloat())
            val inCall=call!=null
            if(inCall){
                r.setTextViewText(R.id.phone_last,"In call")
                open(R.id.phone_last,"active")
            }else if(n.isEmpty()){
                r.setTextViewText(R.id.phone_last,"Redial")
                action(R.id.phone_last,"redial",false)
            }else{
                r.setTextViewText(R.id.phone_last,"Find T9")
                action(R.id.phone_last,"matches")
            }
            action(R.id.phone_sim,"sim")
            action(R.id.phone_options,"actions")
            r.setTextViewText(R.id.phone_fast,if(speed)"Keypad" else "Speed")
            key(R.id.phone_fast,if(speed)"keys" else "speed")
            val labels=listOf("1","2  ABC","3  DEF","4  GHI","5  JKL","6  MNO","7  PQRS","8  TUV","9  WXYZ","✱","0","#")
            keys.forEachIndexed{j,view->
                val set=speed && j<9 && Numbers104.get(c,j+1,groupPage)!=null
                val label=when{
                    !speed->labels["123456789*0#".indexOf(order[j])]
                    j>=9->listOf("Manage","Keypad","Groups")[j-9]
                    set->"★   "+(j+1)
                    else->"+   "+(j+1)
                }
                val lit=Phone108.copyOption(c,id,"feedback")!=2 && !speed && pressed==order[j].toString()
                r.putImage112(backgrounds[j],if(lit)hot else normal)
                fmt.put(r,view,label,(skin.size+shift+size108+if(f.wide)4 else 1).coerceIn(11,22))
                r.setContentDescription(view,if(speed && j<9)(if(set)"Load speed dial " else "Assign speed dial ")+(j+1) else label)
                r.setTextColor(view,if(set || lit)accent else ice76)
                if(speed)when{
                    set->key(view,"load"+(j+1)+":"+groupPage)
                    j==10->key(view,"keys")
                    j<9->action(view,"slot"+(j+1))
                    j==11->action(view,"group",false)
                    else->action(view,"speed")
                }
            }
            if(speed)r.setTextViewText(R.id.d103number,Phone108.groups[groupPage]+"  ·  1–9")
            val suggestion=suggestions[id]?.firstOrNull()?.takeIf{!speed && eligible(c,id) && n==current(id)}
            val active=call?.state==android.telecom.Call.STATE_ACTIVE || call?.state==android.telecom.Call.STATE_HOLDING
            val ringing=call?.state==android.telecom.Call.STATE_RINGING
            val svc=IslandInCallService.current
            val banner=when{
                call!=null && ringing->{
                    val caller=if(skin.names && Phone108.personal(c))call.details.callerDisplayName?.toString()?.take(40) else null
                    "Incoming · "+(caller?:"Open caller details")
                }
                call!=null && svc!=null->IslandPhone78.state(call)+" · "+(if(svc.isMuted())"Mic off" else "Mic on")+" · "+Phone108.route(svc)
                suggestion!=null->"T9   ›   "+suggestion.first.take(36)+"  ·  •••"+suggestion.second.takeLast(3)
                f.h>=410 && lineList.isNotEmpty()->lineList.take(2).mapIndexed{i,l->"SIM ${i+1} · "+l.label.toString().take(15)}.joinToString("     ")
                else->""
            }
            fun visible(view:Int,b:Boolean)=r.setViewVisibility(view,if(b)android.view.View.VISIBLE else android.view.View.GONE)
            visible(R.id.banner108,banner.isNotBlank())
            r.setTextViewText(R.id.status108,banner)
            val start=call?.details?.connectTimeMillis?:0
            visible(R.id.elapsed108,active && start>0)
            r.setChronometer(R.id.elapsed108,SystemClock.elapsedRealtime()-(System.currentTimeMillis()-start).coerceAtLeast(0),null,active && start>0)
            if(call!=null){
                open(R.id.status108,"active")
                open(R.id.d103call,"active")
                r.setTextViewText(R.id.d103call,"Call controls")
                if(ringing && Phone108.personal(c)){
                    r.setTextViewText(R.id.d103clear,"Decline")
                    r.setTextViewText(R.id.d103call,"Answer")
                    key(R.id.d103clear,"reject:"+Phone108.token(call))
                    key(R.id.d103call,"answer:"+Phone108.token(call))
                }
            }else if(suggestion!=null)key(R.id.status108,"candidate")
            else action(R.id.status108,"sim")
            if(!ringing || !Phone108.personal(c))r.setTextViewText(R.id.d103clear,"Clear")
            Signal104.bind(c,r,id,skin,8,tall=true)
            route126(R.id.d103log,dial(3))
            route126(R.id.d103contacts,dial(2))
            route126(R.id.d103pin,dial(1))
            route126(R.id.d103tools,localKeys)
            route126(R.id.phone_sim,sim)
            route126(R.id.signal_lamp,net)
            route126(R.id.signal_line,net)
            val showFooter=(!f.known || f.h>=358) && call==null
            visible(R.id.footer110,showFooter)
            route126(R.id.messages110,dial(4))
            route126(R.id.fav110,dial(1))
            route126(R.id.du110,pages.add("calls","DU calls","Voice and video","Choose a contact in the DU calling workspace.",
                "DU calls ↗",Instrument108.open(c,id,730,DeskWidget86.launch(c,"calls"))))
            if(showFooter && lineList.size>=2){
                for((i,view) in listOf(R.id.d103clear,R.id.d103pin).withIndex()){
                    val line=lineList[i]
                    r.setTextViewText(view,"SIM ${i+1}"+if(preferred==line.accountHandle.id)" ✓" else "")
                    r.setTextColor(view,if(preferred==line.accountHandle.id)accent else ice76)
                    route126(view,Page108.key(c,id,"go","line$i"))
                }
                r.setTextViewText(R.id.fav110,"Clear")
                key(R.id.fav110,"clear")
            }
            if(speed)route126(keys[11],group)
            if(call==null && suggestion==null)route126(R.id.status108,sim)
            if(active && call!=null && svc!=null && Phone108.personal(c)){
                val idCall=Phone108.token(call)
                val held=call.state==android.telecom.Call.STATE_HOLDING
                r.setTextViewText(R.id.phone_sim,if(svc.isMuted())"Unmute" else "Mute")
                key(R.id.phone_sim,(if(svc.isMuted())"unmute:" else "mute:")+idCall)
                if(call.details.can(android.telecom.Call.Details.CAPABILITY_HOLD)){
                    r.setTextViewText(R.id.phone_options,if(held)"Resume" else "Hold")
                    key(R.id.phone_options,(if(held)"resume:" else "hold:")+idCall)
                }
            }
            if(!inCall){
                if(n.isBlank()){
                    route126(R.id.d103call,pages.add("call1073","Review call","Enter a number on the keypad",
                        "Use Back to enter digits, or choose a recent number. No call has been placed.",
                        "Recent calls",dial(3)))
                }
                val matches=suggestions[id]?.takeIf{eligible(c,id)}.orEmpty()
                val match=matches.firstOrNull()
                val hint=if(n.isEmpty())"Browse previous calls" else if(match!=null)"T9 · "+match.first else if(!skin.names)"Private · names hidden" else "Matching contacts"
                val lookup=pages.add("lookup","Phone",hint,if(n.isEmpty())"Recent calls" else "Tap the matching name above the keypad to load its number.",
                    if(n.isEmpty())"Recent" else "Find contact ↗",if(n.isEmpty())dial(3) else desk108(66,"keypad","matches"))
                route126(R.id.phone_last,lookup)
                route126(R.id.phone_options,pages.add("actions","Number actions",masked.ifBlank{"No number entered"},
                    "Review before calling. Swipe through pages with the arrows.","More actions ↗",desk108(67,"keypad","actions")))
                if(n.isEmpty()){
                    r.setTextViewText(R.id.phone_last,"Redial")
                    route126(R.id.phone_last,pages.add("redial","Redial","Last outgoing call",
                        "Open recent calls to choose a number or review the last number in DU Phone.","Review ↗",desk108(68,"keypad","redial")))
                }
                matches.forEachIndexed{index,item->
                    val browse=pages.add("t9$index","T9  ·  ${index+1} / ${matches.size}",item.first,
                        "•••"+item.second.takeLast(3),"Load on keypad",choose108(c,id,item.second))
                    if(index==0){
                        r.setTextViewText(R.id.phone_last,"T9  ·  "+matches.size)
                        route126(R.id.phone_last,browse)
                    }
                }
                if(!speed)route126(R.id.d103number,if(matches.isEmpty())lookup else Page108.key(c,id,"go","t90"))
            }
            if(!inCall && !speed && size108==0 && fmt.tint==0 && Phone108.option(c,"colour")==0){
                pages.dashboard(15,10){
                    tag("DU Phone  /  "+Link104.read(c).route,24,32,350,black)
                    taps(0,tools,"Recents" to dial(3),"Contacts" to dial(2))
                    val show=masked.ifBlank{"Enter number"}
                    text(show,29,99,380,35,black,true)
                    text(lineList.take(2).joinToString("    /    "){it.label.toString()}.ifBlank{Link104.read(c).signal},31,144,424,16,black)
                    taps(1,show to taps126.getValue(R.id.d103number),"Delete" to taps126.getValue(R.id.d103del))
                    for(i in 0..3){
                        val group=(3*i until 3*i+3).map{j->
                            val key=order[j].toString()
                            val x=16+157*(j%3);val y=181+i*66
                            if(key==pressed && Phone108.copyOption(c,id,"feedback")!=2)rect(x,y,151,60,gold,14)
                            val label=labels["123456789*0#".indexOf(order[j])]
                            mid(key,x+43,y+30,58,38,black)
                            mid(if(key=="0")"+" else label.substringAfter("  ",""),x+107,y+31,72,17,black)
                            label to taps126.getValue(keys[j])
                        }
                        taps(2+i,*group.toTypedArray())
                    }
                    fun line(i:Int)=if(lineList.size>i)("SIM ${i+1}" + if(preferred==lineList[i].accountHandle.id)" ✓" else "") to op("go","line$i")
                        else if(i==0)"SIM" to sim else "Clear" to taps126.getValue(R.id.d103clear)
                    mid(line(0).first,63,479,84,16);mid(line(1).first,438,479,80,16,black)
                    taps(6,line(0),"Review call" to taps126.getValue(R.id.d103call),line(1))
                    taps(7,"Messages" to dial(4),"DU calls" to taps126.getValue(R.id.du110),"Favourites" to dial(1))
                }
            }
            return pages.finish(r)
        }
    }
}
