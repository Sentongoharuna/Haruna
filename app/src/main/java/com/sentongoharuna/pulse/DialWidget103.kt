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
            if(Deck104.prefs(c).getInt("page$it",0)%4==0)m.updateAppWidget(it,render(c,it,current(it),speed=it in speedPages))
            else Deck104.executor.execute{Deck104.update(c.applicationContext,it)}
        }
    }

    override fun onDisabled(c:Context){Signal104.schedule(c)}
    override fun onDeleted(c:Context,ids:IntArray){ ids.forEach{ forget(it); Deck104.clear(c,it) } }

    override fun onReceive(c:Context,i:Intent){
        if(i.action?.startsWith("du.deck104.")==true){
            if(!i.action.orEmpty().endsWith(".refresh"))forget(i.getIntExtra("widget",-1))
            if(Deck104.receive(this,c,i))return
        }
        if(i.action?.startsWith("du.dial103.")!=true){super.onReceive(c,i);return}
        val id=i.getIntExtra("widget",-1)
        val m=AppWidgetManager.getInstance(c)
        if(m.getAppWidgetInfo(id)?.provider!=ComponentName(c,javaClass))return
        val locked=c.getSystemService(KeyguardManager::class.java)?.isDeviceLocked!=false
        val command=i.action.orEmpty().substringAfterLast('.')
        if(command.startsWith("answer:") || command.startsWith("reject:")){
            if(!locked)Phone108.handle(c,command)
            refreshCalls(c)
            return
        }
        if(command=="speed" && !locked){
            speedPages.add(id)
            m.updateAppWidget(id,render(c,id,current(id),speed=true))
            return
        }
        val updated=when{
            locked->""
            command=="keys"->current(id)
            command=="candidate"->suggestions[id]?.second?:current(id)
            command.startsWith("load")->Numbers104.get(c,command.drop(4).toIntOrNull()?:0)?:current(id)
            else->edit(current(id),command)
        }
        forget(id)
        if(updated.isNotEmpty()){
            val clear=Runnable{
                forget(id)
                if(m.getAppWidgetInfo(id)?.provider==ComponentName(c,javaClass))
                    m.updateAppWidget(id,render(c,id,""))
            }
            drafts[id]=Draft(updated,SystemClock.elapsedRealtime()+60000,clear)
            timer.postDelayed(clear,60000)
        }
        m.updateAppWidget(id,render(c,id,updated,pressed=command))
        if(updated.length>=2 && updated.all(Char::isDigit) && eligible(c,id)){
            val target=drafts[id]
            val app=c.applicationContext
            timer.postDelayed({
                if(drafts[id]===target && eligible(app,id))Deck104.executor.execute{
                    val best=runCatching{rank104(Data76.contacts(app).filter{!it.work},updated,emptyMap()).firstOrNull()}.getOrNull()
                    val num=best?.phone.orEmpty().filter{it.isDigit() || it=='+'}
                    if(best!=null && Numbers104.plain(num))timer.post{
                        if(drafts[id]===target && id !in speedPages && eligible(app,id) && Deck104.kind(app,id)==8){
                            suggestions[id]=best.name to num
                            m.updateAppWidget(id,live108(app,id))
                        }
                    }
                }
            },240)
        }
    }

    companion object {
        private data class Draft(val number:String,val until:Long,val clear:Runnable)
        private val drafts=java.util.concurrent.ConcurrentHashMap<Int,Draft>()
        private val suggestions=java.util.concurrent.ConcurrentHashMap<Int,Pair<String,String>>()
        private fun eligible(c:Context,id:Int)=Deck104.style(c,id).names && Phone108.option(c,"match")==0 && Phone108.personal(c)
        internal fun live108(c:Context,id:Int)=render(c,id,current(id),id in speedPages)
        // Match the draft lifetime. A launcher update must not silently reinterpret a speed key.
        private val speedPages=java.util.concurrent.ConcurrentHashMap.newKeySet<Int>()
        private val timer by lazy { Handler(Looper.getMainLooper()) }
        private fun forget(id:Int){ suggestions.remove(id); speedPages.remove(id);drafts.remove(id)?.let{timer.removeCallbacks(it.clear)} }
        private fun current(id:Int)=drafts[id]?.takeIf{it.until>SystemClock.elapsedRealtime()}?.number.orEmpty()
        internal fun take(c:Context,id:Int):String{
            val m=AppWidgetManager.getInstance(c)
            val n=current(id)
            forget(id)
            if(m.getAppWidgetInfo(id)?.provider!=ComponentName(c,DialWidget103::class.java))return ""
            m.updateAppWidget(id,render(c,id,""))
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
                        if(Deck104.prefs(app).getInt("page$id",0)%4==0)m.updateAppWidget(id,render(app,id,current(id),speed=id in speedPages))
                    }
                }
            }
        }
        internal fun render(c:Context,id:Int,n:String,speed:Boolean=false,skin:Skin104=Deck104.style(c,id),pressed:String=""):RemoteViews{
            val f=Frame108.read(c,id)
            val fmt=Format108.read(c,id)
            val call=IslandInCallService.active()
            if(f.known && (f.w<244 || f.h<275 || fmt.density==0)){
                fun phone(dest:String,slot:Int)=Instrument108.open(c,id,slot,DeskWidget86.launch(c,dest).apply{
                    if(dest=="keypad")putExtra("transfer103",id)
                })
                val main=phone(if(call!=null)"active" else "keypad",41)
                return Instrument108.draw(c,id,f,fmt,Mark107.PHONE,skin,"DU Phone",call?.let{IslandPhone78.state(it)}?:"Keypad",
                    Link104.read(c).signal,main,phone("settings",42),"Recent" to phone("phone",43),"People" to phone("contacts",44),
                    if(call==null)Link104.read(c).light().second else warm76)
            }
            val r=RemoteViews(c.packageName,R.layout.du_phone103)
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
                r.setOnClickPendingIntent(view,PendingIntent.getBroadcast(c,id,i,flags))
            }
            fun open(view:Int,dest:String,pinned:Boolean=false,transfer:Boolean=false){
                val i=DeskWidget86.launch(c,dest).setAction("du.desk103.$id.$view")
                    .putExtra("stars103",pinned)
                if(transfer)i.putExtra("transfer103",id)
                r.setOnClickPendingIntent(view,PendingIntent.getActivity(c,id,i,flags))
            }
            val keys=intArrayOf(R.id.d103k0,R.id.d103k1,R.id.d103k2,R.id.d103k3,R.id.d103k4,R.id.d103k5,
                R.id.d103k6,R.id.d103k7,R.id.d103k8,R.id.d103k9,R.id.d103k10,R.id.d103k11)
            val order=Phone108.digits(c)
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
            r.setOnClickPendingIntent(R.id.d103phone,Deck104.button(c,id,8,"next"))
            open(R.id.d103contacts,"contacts")
            open(R.id.d103pin,"contacts",true)
            open(R.id.d103log,"phone")
            open(R.id.d103tools,"settings")
            fun action(view:Int,op:String,transfer:Boolean=true){
                val launch=DeskWidget86.launch(c,"keypad").setAction("du.dialdesk104.$id.$view.$op")
                    .putExtra("action104",op)
                if(transfer)launch.putExtra("transfer103",id)
                r.setOnClickPendingIntent(view,PendingIntent.getActivity(c,id,launch,flags))
            }
            val accent=if(fmt.tint>0)Deck104.colors[fmt.tint-1] else if(Phone108.option(c,"colour")>0)Phone108.colour(c) else Deck104.colors[skin.tone]
            val backgrounds=intArrayOf(R.id.back108_0,R.id.back108_1,R.id.back108_2,R.id.back108_3,R.id.back108_4,R.id.back108_5,R.id.back108_6,R.id.back108_7,R.id.back108_8,R.id.back108_9,R.id.back108_10,R.id.back108_11)
            val normal=Phone108.plate(c,accent,false)
            val hot=Phone108.plate(c,accent,true)
            val size108=listOf(0,-2,2)[Phone108.option(c,"size")]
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
                val set=speed && j<9 && Numbers104.get(c,j+1)!=null
                val label=when{
                    !speed->labels["123456789*0#".indexOf(order[j])]
                    j>=9->listOf("Manage","Keypad","Groups")[j-9]
                    set->"★   "+(j+1)
                    else->"+   "+(j+1)
                }
                val lit=Phone108.option(c,"feedback")!=2 && !speed && pressed==order[j].toString()
                r.setImageViewBitmap(backgrounds[j],if(lit)hot else normal)
                fmt.put(r,view,label,(skin.size+shift+size108+if(f.wide)4 else 1).coerceIn(11,22))
                r.setContentDescription(view,if(speed && j<9)(if(set)"Load speed dial " else "Assign speed dial ")+(j+1) else label)
                r.setTextColor(view,if(set || lit)accent else ice76)
                if(speed)when{
                    set->key(view,"load"+(j+1))
                    j==10->key(view,"keys")
                    j<9->action(view,"slot"+(j+1))
                    j==11->action(view,"group",false)
                    else->action(view,"speed")
                }
            }
            if(speed)r.setTextViewText(R.id.d103number,Phone108.groups[Phone108.group(c)]+"  ·  1–9")
            val suggestion=suggestions[id]?.takeIf{!speed && eligible(c,id) && n==current(id)}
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
                f.h>=400 && fmt.density>=3->"SIM   /   "+Link104.read(c).signal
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
            if(!ringing)r.setTextViewText(R.id.d103clear,"Clear")
            Signal104.bind(c,r,id,skin,8,tall=true)
            return r
        }
    }
}
