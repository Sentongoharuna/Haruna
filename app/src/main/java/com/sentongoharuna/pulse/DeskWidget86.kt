package com.sentongoharuna.pulse

import android.app.*
import android.appwidget.*
import android.content.*
import android.os.*
import android.widget.*
import android.view.View

/** Widget operations route through explicit, immutable intents. No phone numbers on the launcher. */
class DeskWidget86:AppWidgetProvider(){
    override fun onDeleted(c:Context,ids:IntArray){Studio112.forget(c,ids)}
    override fun onUpdate(c:Context,m:AppWidgetManager,ids:IntArray){
        Cloud84.init(c)
        ids.forEach{id->
            val o=m.getAppWidgetOptions(id)
            val h=o.getInt(if(c.resources.configuration.orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE)AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT else AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,195)
            val w=o.getInt(if(c.resources.configuration.orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE)AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH else AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,276)
            val compact=if(w<100)1 else if(h<98)2 else if(w<210)4 else 0
            // Build a single, complete page directory. Rendering all six adaptive
            // dashboard variants here used to discard a destination absent at 44 dp.
            if(Deck104.prefs(c).contains("inside$id")){
                m.post112(id){render(c,2,0,id)}
            }else if(Build.VERSION.SDK_INT>=31 && Glass93.on(c) && !Frame108.fixed(o)
                && !Deck104.prefs(c).getBoolean("tools126.$id",false)){
                val variants=linkedMapOf<android.util.SizeF,RemoteViews>()
                for((width,height) in listOf(44 to 44,100 to 44,100 to 98,210 to 98,210 to 153,210 to 236)){
                    val (size,style)=Order09.widget(width,height)
                    variants[android.util.SizeF(width.toFloat(),height.toFloat())]=render(c,size,style,id)
                }
                // Android charges every size against one per-widget bitmap budget.
                // Some launchers have a smaller limit even on high-density screens.
                try {
                    Delivery1071.send(id){m.updateAppWidget(id,RemoteViews(variants))}
                } catch (e:IllegalArgumentException) {
                    if(e.message?.contains("bitmap",ignoreCase=true)!=true)throw e
                    val (size,style)=Order09.widget(w,h)
                    m.post112(id){render(c,size,style,id)}
                }
            }else m.post112(id){render(c,if(h<153)0 else if(h<236)1 else 2,compact,id)}
        }
    }
    override fun onAppWidgetOptionsChanged(c:Context,m:AppWidgetManager,id:Int,o:Bundle){onUpdate(c,m,intArrayOf(id))}
    companion object {
        val actions90=listOf("Voice","Video","Chat","File","Email","Voice note")
        fun key90(h:String)="widget90."+Cloud84.me+"."+h
        fun mode90(c:Context,h:String)=Pulse87.prefs(c).getInt(key90(h),0).coerceIn(actions90.indices)
        private val portraits90=intArrayOf(R.id.portrait900,R.id.portrait901,R.id.portrait902)
        private val contact90=mutableMapOf<String,android.graphics.Bitmap>()
        private val summary90=mutableMapOf<String,String>()
        fun details90(c:Context)=Pulse87.prefs(c).getBoolean("names",false) &&
            Pulse87.prefs(c).getBoolean(Cloud84.me+".details90",false) && !Cloud84.privateHost(c)
        fun load90(context:Context){
            val c=context.applicationContext
            val owner=Cloud84.me
            contact90.clear();summary90.clear()
            refresh(c,true)
            if(!details90(c)||owner.isBlank())return
            Mail86.init(c)
            for(h in Pulse87.fav(c)){
                val key=key90(h)
                fun valid()=owner==Cloud84.me && details90(c) && h in Pulse87.fav(c)
                Cloud84.find(h,{v->
                    if(valid()){
                        val photo=runCatching{
                            val bytes=android.util.Base64.decode(v.optString("photo").take(15000),0)
                            val opts=android.graphics.BitmapFactory.Options().apply{inJustDecodeBounds=true}
                            android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.size,opts)
                            if(opts.outWidth in 1..128 && opts.outHeight in 1..128)
                                android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.size) else null
                        }.getOrNull()
                        if(photo!=null)contact90[key]=photo
                        val whenChecked=android.text.format.DateFormat.getTimeFormat(c).format(java.util.Date())
                        val status=v.optString("presence92","Hidden")
                        Mail86.async{
                            val n=Mail86.unread90(owner,h)
                            Mail86.ui{
                                if(valid()){
                                    summary90[key]=listOfNotNull(if(n>0)"$n unread" else null,if(status=="Hidden")null else "$status $whenChecked").joinToString(" · ")
                                    refresh(c,true)
                                }
                            }
                        }
                    }
                },{})
            }
        }
        private val buttons=intArrayOf(R.id.w86b0,R.id.w86b1,R.id.w86b2,R.id.w86b3,R.id.w86b4,R.id.w86b5,R.id.w86b6,R.id.w86b7,R.id.w86b8)
        internal fun launch(c:Context,dest:String)=when(dest){
            "keypad","contacts","phone","settings"->Intent(c,DuPhone76::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP).putExtra("desk103",true).putExtra("tab",listOf("keypad","contacts","phone","settings").indexOf(dest))
            "calls","video","meetings"->Intent(c,IslandLanCallActivity::class.java).putExtra("page",if(dest=="video")"pickVideo86" else dest)
            "active"->if(IslandInCallService.active()!=null)Intent(c,IslandInCallActivity::class.java)else Intent(c,IslandLanCallActivity::class.java)
            else->Chat86Activity.open(c,dest)
        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or (if(dest=="active")Intent.FLAG_ACTIVITY_REORDER_TO_FRONT else 0))
        internal fun render(c:Context,size:Int=2,compact:Int=0,id:Int=-1):RemoteViews{
            Cloud84.init(c)
            val layout=if(Glass93.on(c)){
                if(compact==0) R.layout.du_desk93 else R.layout.du_compact93
            }else if(compact==0) R.layout.du_desk86 else R.layout.du_compact90
            val r=RemoteViews(c.packageName,layout)
            val type106=Rings104.read(c)
            Orbit107.mark(r,Mark107.CALLS,type106,compact!=1)
            if(compact==0)r.setViewVisibility(R.id.callClassic107,if(type106.emblems)View.GONE else View.VISIBLE)
            type106.text(r,12,R.id.signal89)
            type106.text(r,13,R.id.w86more,R.id.w86b0,R.id.w86b1,R.id.w86b2,R.id.w86b3,R.id.w86b4,R.id.w86b5,R.id.w86b6,R.id.w86b7,R.id.w86b8,R.id.f870,R.id.f871,R.id.f872)
            type106.text(r,14,R.id.w86status)
            val history=if(id==-500)org.json.JSONArray() else Cloud84.history()
            val missed=if(id==-500)0 else Pulse87.unseen(c)
            val stage=IslandAppCallState.stage
            val live=stage in listOf(IslandAppCallState.Stage.RINGING,IslandAppCallState.Stage.ACTIVE,IslandAppCallState.Stage.CONNECTING)||IslandInCallService.active()!=null
            val hue=when{
                live->sky76
                missed>0->warm76
                else->Link104.read(c).light().second
            }
            Signal104.edge(c,r,hue,compactBitmap=true)
            if(Island89.prefs(c).getBoolean("widget89",true))Signal104.illuminate(c,r,hue,true,type106,id,stage==IslandAppCallState.Stage.RINGING,Link104.read(c).light().second,hue,false,true)
            else r.setViewVisibility(R.id.signal_lamp,View.GONE)
            val inside=Page108(c,id)
            val status=when{
                stage==IslandAppCallState.Stage.ACTIVE->"DU call   ·   "+IslandAppCallState.quality90.ifBlank{"Controls"}
                live->"Call in progress  ›  Controls"
                missed>0->"$missed missed   ·   "+history.length()+" in DU log"
                Cloud84.me.isBlank()->"Get a DU number"
                else->"DU log   ·   "+history.length()+" calls"
            }
            if(compact!=0){
                val fav=Pulse87.fav(c)
                val names=Pulse87.prefs(c).getBoolean("names",false)
                r.setViewVisibility(R.id.compactBottom90,if(compact==4)View.VISIBLE else View.GONE)
                r.setViewVisibility(R.id.f871,if(compact==1)View.GONE else View.VISIBLE)
                for((index,b)in listOf(R.id.f870,R.id.f871,R.id.f872,R.id.w86more).withIndex()){
                    val person=fav.getOrNull(index)
                    if(person!=null && !live)bindFavourite90(c,r,b,index,person,names,inside)
                    else{
                        val dest=if(live)"active" else "tools"
                        r.setTextViewText(b,if(live)"Return" else if(index==3)"More" else "+ Add")
                        val open108=Instrument108.open(c,id,b,launch(c,dest))
                        r.setOnClickPendingIntent(b,if(live)open108 else Page108.key(c,id,"go",Pages1072.INDEX))
                    }
                }
                return inside.finish(r)
            }
            r.setTextViewText(R.id.w86status,status)
            val start=IslandAppCallState.startedAt
            val timer=stage==IslandAppCallState.Stage.ACTIVE&&start>0
            r.setViewVisibility(R.id.clock89,if(timer)View.VISIBLE else View.GONE)
            r.setChronometer(R.id.clock89,SystemClock.elapsedRealtime()-if(timer)(System.currentTimeMillis()-start).coerceAtLeast(0) else 0L,null,timer)
            val route=Pulse87.route(c)
            val signal=when{route.contains("Wi-Fi")->"● Wi-Fi";route.contains("Mobile")->"● Data";route=="Offline"->"○ Off";else->"◇ Net"}
            r.setTextViewText(R.id.signal89,if(missed>0)"● "+missed else signal)
            r.setTextColor(R.id.signal89,if(missed>0||route=="Offline")warm76 else mint76)
            r.setViewVisibility(R.id.signal89,if(!timer&&Island89.prefs(c).getBoolean("widget89",true))View.VISIBLE else View.GONE)
            if(!live && id>0){
                inside.add("desk1073","Calls & messages",status,
                    "$missed missed · ${history.length()} DU call records\n$route · "+Link104.read(c).signal,
                    "Refresh",Page108.key(c,id,"refresh"))
                inside.network()
            }
            fun bind(id:Int,k:String){
                val i=launch(c,k).setAction("com.sentongoharuna.du.desk."+k)
                val target=PendingIntent.getActivity(c,id,i,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                r.setOnClickPendingIntent(id,if(live && k=="active")target else inside.add("entry$id",when(k){
                    "home"->"Messages"
                    "log"->"Recent DU calls"
                    "phone"->"Phone history"
                    "tools"->"Communication tools"
                    else->k.replaceFirstChar{it.uppercase()}
                },when(k){
                    "log"->"${history.length()} calls · $missed missed"
                    "network"->Link104.read(c).signal
                    "contacts"->"${Pulse87.fav(c).size} favourites"
                    "active"->if(live)status else "No active call"
                    else->status
                },route,"Phone tool ↗",target))
            }
            bind(R.id.signal89,if(missed>0)"log" else "network")
            bind(R.id.clock89,"active")
            bind(R.id.w86head,if(live)"active" else "log");bind(R.id.w86more,"tools")
            listOf(if(live)"active" else "calls","video","home","keypad","contacts","log","phone","meetings","settings").forEachIndexed{i,s->bind(buttons[i],s)}
            val fav=if(id==-500)emptyList() else Pulse87.fav(c)
            val names=Pulse87.prefs(c).getBoolean("names",false)
            r.setViewVisibility(R.id.row872,if(size>0)View.VISIBLE else View.GONE)
            r.setViewVisibility(R.id.row873,if(size>0)View.VISIBLE else View.GONE)
            r.setViewVisibility(R.id.row874,if(size==2||fav.isNotEmpty())View.VISIBLE else View.GONE)
            for((i,b)in listOf(R.id.f870,R.id.f871,R.id.f872).withIndex()){
                val h=fav.getOrNull(i)
                val photo=if(h!=null && details90(c) && !Private93.hidden(c,Cloud84.me,peerRoom86(listOf(Cloud84.me,h))))contact90[key90(h)] else null
                val image=portraits90[i]
                r.setViewVisibility(image,if(photo==null)View.GONE else View.VISIBLE)
                if(photo!=null)r.putImage112(image,photo)
                if(h==null){r.setTextViewText(b,"+ Favourite");bind(b,"tools")}
                else bindFavourite90(c,r,b,i,h,names,inside)
            }
            if(!live)inside.dashboard(16){
                top();mid(hm,420,32,112,19,black)
                fun entry(i:Int)=link("entry"+buttons[i])
                val unread=if(id>0 && Phone108.personal(c) && Cloud84.me.isNotBlank() && !Private93.hidden(c,Cloud84.me,""))
                    runCatching{Mail86.init(c);Mail86.recent110(Cloud84.me).count{it.str("from")!=Cloud84.me && !it.optBoolean("seen")}}.getOrNull() else null
                listOf(missed,unread,null).forEachIndexed{i,v->
                    val digits=v?.coerceAtMost(99)?.toString()?.padStart(2,'0')?:"––"
                    repeat(2){mid(digits[it].toString(),70+153*i+47*it,101,40,49,if(i==0 && missed>0)red else white)}
                }
                taps(1,entry(5),entry(2),entry(7))
                listOf("Recent calls" to status,"Messages" to (unread?.let{"$it unread"}?:"Conversations and files"),"Meetings" to "Invitations and scheduled calls").forEachIndexed{i,pair->
                    val y=201+i*65
                    icon(listOf(Mark107.PHONE,Mark107.CHAT,Mark107.CAL)[i],28,y-6,39,black)
                    text(pair.first,88,y,328,21,black,true)
                    text(pair.second,88,y+25,343,17,black)
                    mid("›",445,y+9,46,31,black)
                    taps(2+i,entry(listOf(5,2,7)[i]))
                }
                choices(5,414,listOf(black,black,black),"Calls" to entry(0).second,"Inbox" to entry(2).second,"Keypad" to entry(3).second)
            }
            if(live)r.setTextViewText(buttons[0],"Controls")
            if(stage==IslandAppCallState.Stage.ACTIVE||stage==IslandAppCallState.Stage.RINGING){
                val ringing=stage==IslandAppCallState.Stage.RINGING
                val op=if(ringing)"silence" else "mute"
                r.setTextViewText(buttons[1],if(ringing)"Silence" else if(IslandAppCallState.muted)"Unmute" else "Mute")
                val i=Intent(c,Action87::class.java).setAction(op).setData(android.net.Uri.parse("du-widget:call/"+if(ringing)IslandAppCallState.ringingAt else start)).putExtra("session",if(ringing)IslandAppCallState.ringingAt else IslandAppCallState.startedAt)
                r.setOnClickPendingIntent(buttons[1],PendingIntent.getBroadcast(c,8701,i,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
                r.setTextViewText(buttons[2],"Return")
                bind(buttons[2],"active")
                if(!ringing){
                    if(size==2 && IslandInCallService.active()==null){
                        listOf("Video","Camera","Flip").forEachIndexed{n,label->
                            val button=buttons[6+n]
                            val op=listOf("video90","camera90","flip90")[n]
                            val intent=launch(c,"active").setAction("du.$op.$start")
                                .putExtra("control90",op).putExtra("session",start)
                            r.setTextViewText(button,label)
                            r.setOnClickPendingIntent(button,PendingIntent.getActivity(c,button,intent,PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
                        }
                    }
                    listOf("Speaker","Bluetooth","End call").forEachIndexed{index,label->
                        val id=buttons[3+index]
                        val op90=listOf("speaker90","bluetooth90","end90")[index]
                        val intent=Intent(c,Action87::class.java).setAction(op90).setData(android.net.Uri.parse("du-widget:call/$start")).putExtra("session",start)
                        r.setTextViewText(id,label)
                        r.setOnClickPendingIntent(id,PendingIntent.getBroadcast(c,id,intent,PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
                    }
                }
            }
            return inside.finish(r)
        }
        private fun bindFavourite90(c:Context,r:RemoteViews,b:Int,i:Int,h:String,names:Boolean,inside:Page108){
            val mode=mode90(c,h)
            val lastRead=Pulse87.prefs(c).getLong(Cloud84.me+".read",0L)
            val log=Cloud84.history()
            val missed=if(!names)0 else (0 until log.length()).count{index->
                val row=log.getJSONObject(index)
                row.str("h")==h && row.str("what")=="Missed" && row.optLong("when")>lastRead
            }
            val summary=if(details90(c)&&!Private93.hidden(c,Cloud84.me,peerRoom86(listOf(Cloud84.me,h))))summary90[key90(h)].orEmpty() else ""
            val count=if(missed>0)" · $missed missed" else if(summary.isNotBlank())"\n"+summary else ""
            r.setTextViewText(b,actions90[mode]+" "+if(names)h.duName86()+count else "★"+(i+1))
            r.setTextColor(b,sky76)
            val i87=when(mode){
                0,1->address86(c,h,mode==1).putExtra("widgetVideo90",mode==1)
                4->Intent(Intent.ACTION_SENDTO,android.net.Uri.fromParts("mailto",Pulse87.prefs(c).getString(key90(h)+".email","").orEmpty(),null))
                else->Chat86Activity.direct(c,h).putExtra("widget90",mode)
            }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if(mode!=4)i87.action="du.favourite."+i
            r.setOnClickPendingIntent(b,inside.add("fav$b","Favourite",if(names)h.duName86() else "Contact "+(i+1),
                count,actions90[mode]+" ↗",Instrument108.open(c,inside.id,b,i87)))
        }
        private var last=""
        internal fun refresh(c:Context,force:Boolean=false){
            val key=IslandAppCallState.stage.toString()+IslandAppCallState.muted+"/"+IslandAppCallState.startedAt+"/"+(IslandInCallService.active()!=null)
            if(!force&&last==key)return
            last=key
            runCatching{
                val m=AppWidgetManager.getInstance(c)
                val ids=m.getAppWidgetIds(ComponentName(c,DeskWidget86::class.java))
                if(ids.isNotEmpty())DeskWidget86().onUpdate(c,m,ids)
            }
        }
        internal fun pin(a:Activity){
            val m=AppWidgetManager.getInstance(a)
            if(Build.VERSION.SDK_INT>=26&&m.isRequestPinAppWidgetSupported&&m.requestPinAppWidget(ComponentName(a,DeskWidget86::class.java),null,null))return
            a.info76("Add DU Phone","Long press a blank part of your Home screen. Choose Widgets, then DU Camera 94.3 and drag DU Phone to your Home screen.")
        }
    }
}

class Action87:BroadcastReceiver(){
    override fun onReceive(c:Context,i:Intent){
        val when87=i.getLongExtra("session",0L)
        if(when87<=0L)return
        with(IslandAppCallState){
            if(stage==IslandAppCallState.Stage.ACTIVE&&startedAt==when87){
                when(i.action){
                    "end90"->end()
                    "speaker90","bluetooth90"->current84()?.audioWidget90(i.action=="bluetooth90")
                }
            }
            if(i.action=="mute"&&stage==IslandAppCallState.Stage.ACTIVE&&startedAt==when87)toggleMute()
            if(i.action=="silence"&&stage==IslandAppCallState.Stage.RINGING&&ringingAt==when87)silence()
        }
        DeskWidget86.refresh(c,true)
    }
}
