package com.sentongoharuna.pulse

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.graphics.*
import android.os.*
import android.text.*
import android.view.*
import android.widget.*
import java.text.SimpleDateFormat
import java.util.*
import org.json.*

internal class Planner80(private val a:IslandLanCallActivity){
    val root=a.row76(true).apply{visibility=View.GONE;tag="du80_root";pad76(4,2)}
    val visible get()=root.visibility==View.VISIBLE
    private var ready=false
    private val main=Handler(Looper.getMainLooper())
    private val title=a.type76("Meetings",27,ice76,true)
    private val message=a.type76("",14,mint76,true).apply{maxLines=3;pad76(5,5);accessibilityLiveRegion=View.ACCESSIBILITY_LIVE_REGION_POLITE}
    private val back=a.btn76("Back"){back()}.apply{tag="du80_back"}
    private val body=a.row76()
    private val left=a.row76(true)
    private val right=a.row76(true)
    val checks=Preflight80(a,::notice)
    var rows:List<JSONObject> = emptyList()
        private set
    private var past=emptyList<JSONObject>()
    val all83 get()=rows+past
    private var from83="detail"
    private fun update83(){if(visible)render() else if(a.meeting79.active)a.meeting79.stage.refresh83()}
    private fun say83(s:String){if(visible)notice(s)else if(a.meeting79.active)a.meeting79.stage.status(s)}
    val desk83=Desk83(a,::update83,::say83)
    private var page="agenda"
    private var current=""
    private var token=""
    private var requested=false
    private var guest=""
    private var instant=""
    private var host=""
    private var waiting=false
    private var draft="Team meeting"
    private var zone=TimeZone.getDefault().id
    private var repeat="once"
    private var whenLocal=Calendar.getInstance().apply{add(Calendar.MINUTE,10)}
    private var clock:TextView?=null
    private var moveAt=0L
    private var moveDate=0L
    private var moveTime=0L
    private var moveZone=""
    private var changeNotice=""
    private val received=mutableSetOf<String>()
    private val opened=mutableSetOf<String>()
    val export82=MeetingExport82(a,::notice)
    val calendar82=LinkedCalendar82(a,{s->if(visible && page=="sync")render();notice(s)},{e->ready && a.groupRelay79(e)})
    private fun receipt82(row:JSONObject,read:Boolean){
        val key=row.optString("invitation")
        if(key.isBlank() || row.optLong(if(read)"read" else "delivered")>0L)return
        val seen=if(read)opened else received
        if(key !in seen && send("receipt"){it.put("id",row.getString("id")).put("invitation",key).put("read",read)})seen.add(key)
    }
    private val ticker=object:Runnable{
        override fun run(){
            if(!visible)return
            val at=selected()?.optLong("at") ?: rows.firstOrNull()?.optLong("at") ?:0L
            val left=(at-System.currentTimeMillis())/1000
            clock?.text=when{
                at==0L->""
                left< -7200L->"Refresh agenda"
                left<=0L->"Scheduled now"
                left>=86400L->"In "+left/86400L+"d "+left%86400/3600+"h"
                else->"Starts in %02d:%02d:%02d".format(Locale.ROOT,left/3600,left%3600/60,left%60)
            }
            if(page=="check" && (Call76.locked(a) || IslandInCallService.active()!=null))checks.stop()
            main.postDelayed(this,1000L)
        }
    }
    init{
        val head=a.row76()
        head.add76(title.apply{maxLines=2;if(Build.VERSION.SDK_INT>=26)setAutoSizeTextTypeUniformWithConfiguration(13,25,1,android.util.TypedValue.COMPLEX_UNIT_SP)},0,54,1f,3)
        head.add76(a.help87("Meetings").apply{setOnClickListener{Coach87.open(a,"Meetings",false,when(page){
            "sync","move"->"calendar";"topics"->"agenda timer";"personal","alerts"->"reminders"
            "minutes"->"consent";"reports"->"xlsx";"qr","detail"->"receipts";else->"meetings"
        })}},44,44,0f,2)
        head.add76(back,76,48,m=2)
        root.add76(head);root.add76(message);root.add76(body,-1,0,1f)
    }
    fun notice(s:String){message.text=s;message.setTextColor(if(s.contains("unavailable"))warm76 else mint76)}
    fun registered(on:Boolean){
        ready=on
        if(ready){
            send("list")
            if(requested)open(token)
        }else if(requested) a.show("Meetings require DU Call Server 6.3")
    }
    fun connectionLost83(){
        ready=false;calendar82.offline();received.clear();opened.clear()
        desk83.documents.clear()
        if(visible)notice("Reconnecting · changes paused")
    }
    fun offline(){
        ready=false;rows=emptyList();past=emptyList();desk83.documents.clear();calendar82.offline();received.clear();opened.clear()
        if(visible)close()
    }
    fun pause(){checks.stop()}
    fun close(){
        main.removeCallbacksAndMessages(null);checks.stop()
        root.visibility=View.GONE;instant="";host="";waiting=false;requested=false;token="";current="";guest=""
        left.removeAllViews();right.removeAllViews()
        a.layout80()
    }
    fun back(){
        if(page=="work83"){route(from83);return}
        if(page=="check" && (waiting || instant.isNotEmpty() || a.meeting79.requesting80())){
            a.meeting79.cancel80(instant);close();return
        }
        if(page=="agenda")close() else route(if(page in listOf("qr","move","sync","personal","topics") || (page=="check" && selected()!=null))"detail" else "agenda")
    }
    private var guest85=""
    fun schedule85(h:String){
        if(!ready||waiting||a.active()||a.meeting79.active){a.show("Connect and finish the current call first");return}
        guest85=h;whenLocal=Calendar.getInstance().apply{add(Calendar.MINUTE,10)}
        zone=TimeZone.getDefault().id;draft="Meeting with "+Cloud84.label(h);repeat="once";route("new")
    }
    fun open(input:String=""){
        if(a.meeting79.active || a.active() || a.moving()){a.show("Finish the call first");return}
        if(waiting)return
        requested=true;token=input
        if(!ready){a.show("Connect to DU Call Server 6.3 to open meetings");return}
        requested=false;route("agenda")
        if(token.isNotEmpty())lookup("du-meet://private/"+token)else send("list")
        token=""
    }
    private fun selected()=all83.find{it.optString("id")==current}
    private fun send(op:String,change:(JSONObject)->Unit={}):Boolean{
        val e=JSONObject().put("type","plan80").put("op",op).put("id",current)
        change(e)
        val ok=ready && a.groupRelay79(e)
        if(!ok)notice("Reconnect to the server")
        return ok
    }
    fun event(e:JSONObject){
        when(e.optString("op")){
            "change"->{
                changeNotice=e.optString("notice")
                MeetingReminder80.change(a,e.optString("id"),changeNotice)
                if(e.optBoolean("recovered"))changeNotice="Recovered · "+changeNotice
                send("ack82"){it.put("id",e.optString("id")).put("stamp",e.optString("stamp"))}
                if(!visible)a.show(changeNotice)
            }
            "part83"->desk83.documents.part(e)
            "probe"->checks.response(e.optLong("nonce"))
            "error"->{a.meeting79.failed80()
                if(desk83.documents.status.isNotEmpty())desk83.documents.clear()
                say83(e.optString("notice"))
            }
            "list"->{
                val data=e.getJSONArray("rows")
                rows=(0 until data.length()).map{data.getJSONObject(it)}.sortedBy{it.getLong("at")}
                past=items83(e,"past83")
                desk83.documents.listed(all83)
                Follow83.update(a,a.ownHandle(),all83)
                if(a.meeting79.active)a.meeting79.stage.refresh83()
                MeetingReminder80.update(a,rows)
                calendar82.update(rows)
                rows.forEach{receipt82(it,false)}
                if(!visible)return
                val focus=e.optString("focus")
                if(focus.isNotBlank()){
                    val person=if(page=="new")guest85 else ""
                    current=focus
                    if(person.isNotEmpty()){
                        guest85=""
                        AlertDialog.Builder(a).setTitle("Invite "+Cloud84.label(person)+"?").setMessage("Your meeting is saved.")
                            .setNegativeButton("Skip",null).setPositiveButton("Invite"){_,_->if(current==focus)invite(person)}.show()
                    }
                    route(if(e.optString("notice")=="Agenda saved")"topics" else if(e.optString("notice")=="Private link ready" && links().has(guest))"qr" else "detail")
                }else if(current!="" && selected()==null && !waiting){
                    route("agenda")
                }else if(page in listOf("agenda","detail","sync","personal","topics","tasks83","files83","work83","polls83"))render()
                if(changeNotice.isNotEmpty()){notice(changeNotice);changeNotice=""}
                if(e.optString("notice").isNotBlank())notice(e.optString("notice"))
            }
        }
    }
    private fun links()=selected()?.optJSONObject("links") ?: JSONObject()
    fun hasRoom(room:String)=instant==room && room.isNotEmpty()
    fun lobby(who:String,room:String,queued:Boolean){
        host=who;instant=room;waiting=queued
        if(queued && visible && page=="check"){render();return}
        if(!queued)current=""
        route("check")
    }
    fun cancelled(reason:String){
        waiting=false;instant=""
        if(visible){route("agenda");notice(reason)}else a.show(reason)
    }
    fun route(where:String){
        if(where!="check")checks.stop()
        if(page!=where){checkToken83++;submit83=null;use83=null;note83="";choices83=emptyList()}
        if(page=="work83" && where!="work83" && desk83.documents.open)desk83.documents.clear()
        if(where in listOf("tasks83","files83","polls83"))current=""
        page=where
        if(page=="agenda"){current="";instant="";host="";waiting=false}
        root.visibility=View.VISIBLE
        a.layout80();render()
    }
    private fun scroll(v:View)=ScrollView(a).apply{addView(v);isVerticalScrollBarEnabled=false;isFillViewport=false}
    private fun detach(v:View){(v.parent as? ViewGroup)?.removeView(v)}
    fun render(){
        if(!visible)return
        val split=a.resources.configuration.screenWidthDp>=660
        clock=null;body.removeAllViews();detach(left);detach(right)
        left.removeAllViews();right.removeAllViews()
        for(v in listOf(checks.video,checks.picture,checks.cameraButton,checks.micButton,checks.network,checks.sound,checks.peak))detach(v)
        val col=a.row76(true)
        if(split){
            body.add76(scroll(left),0,-1,1f,3);body.add76(scroll(right),0,-1,1f,3)
        }else{
            col.add76(left);col.add76(right);body.add76(scroll(col),-1,-1)
        }
        title.text=when(page){"work83"->"Workspace";"tasks83"->"My tasks";"polls83"->"Polls";"files83"->"Documents";"sync"->"Calendar";"topics"->"Agenda";"personal"->"Meeting alerts";"minutes"->"Private minutes";"reports"->"Private reports";"move"->"Move a date";"alerts"->"Reminders";"new"->"Schedule";"detail"->"Meeting";"qr"->"Private invitation";"check"->if(waiting)"Waiting room" else "Before you join";else->"Meetings"}
        back.text=if(waiting)"Leave" else "Back"
        title.mark82(when(page){
            "topics"->"topics";"minutes"->"minutes";"reports"->"reports";"check"->"test";"sync"->"syncNow"
            "personal","alerts"->"reminders";"tasks83"->"tasks";"files83"->"files";"polls83"->"poll";else->"calendar"
        },mint76,21)
        notice("DU    /    @"+a.ownHandle()+"    ·    "+if(Cloud84.privateHost(a))"Private host" else "DU Cloud")
        when(page){
            "work83"->selected()?.let{desk83.show(it,left,right,false)}
            "tasks83","files83","polls83"->desk83.directory(page,left,right,all83){id,section->
                from83=page;current=id;desk83.section=section;route("work83")
            }
            "sync"->sync82()
            "topics"->topics82()
            "personal"->personal82()
            "minutes"->minutes82()
            "alerts"->alerts81()
            "move"->move81()
            "reports"->reports81()
            "new"->editor()
            "detail"->detail()
            "qr"->qr()
            "check"->preflight()
            else->agenda()
        }
        main.removeCallbacks(ticker);ticker.run()
    }
    private fun card(col:LinearLayout,accent:Boolean=false)=a.row76(true).apply{
        background=a.shape76(if(accent)0xff102b33.toInt() else slate76,if(accent)0xff2c625d.toInt() else line76,20)
        pad76(13,11);col.add76(this,m=4)
    }
    private fun line(col:LinearLayout,text:String,size:Int=14,ink:Int=hint76,strong:Boolean=false)=a.type76(text,size,ink,strong).apply{
        maxLines=5;pad76(2,4);col.add76(this)
    }
    private fun label(col:LinearLayout,s:String)=line(col,s,12,sky76,true).apply{letterSpacing=.12f}
    private fun btn(s:String,key:String="",focus:Boolean=false,action:()->Unit)=a.btn76(s,action).apply{
        textSize=14f;maxLines=2;pad76(6,2)
        if(key!="")tag="du80_"+key
        if(key in listOf("new","test","reminders","reports","minutes","topics","calendar","personal","pdf","xlsx","syncNow") && a.resources.configuration.screenWidthDp>=360){
            pad76(10,2);mark82(key,if(focus)night76 else sky76,17)
        }
        if(focus){background=a.shape76(mint76,0,14);setTextColor(night76)}
    }
    private fun pair(col:LinearLayout,vararg views:View){
        val row=a.row76();for(v in views)row.add76(v,0,50,1f,3)
        col.add76(row)
    }
    private fun fmt(ms:Long,id:String,pattern:String)=SimpleDateFormat(pattern,Locale.UK).apply{timeZone=TimeZone.getTimeZone(id)}.format(Date(ms))
    private fun header(item:JSONObject,first:Boolean=true){
        val box=card(left,first)
        val at=item.getLong("at");val z=item.getString("zone")
        val owner=item.getString("owner")
        val mine=owner==a.ownHandle()
        val top=a.row76()
        val badge=a.row76(true).apply{pad76(2,5);background=a.shape76(night76,line76,13)}
        badge.add76(a.type76(fmt(at,z,"MMM").uppercase(Locale.UK),12,sky76,true).apply{gravity=Gravity.CENTER},h=19)
        badge.add76(a.type76(fmt(at,z,"dd"),23,ice76,true).apply{gravity=Gravity.CENTER},h=29)
        top.add76(badge,58,62,m=2)
        val text=a.row76(true)
        line(text,item.getString("title"),20,ice76,true)
        line(text,fmt(at,z,"EEE, HH:mm")+"  ·  "+item.getString("repeat").replaceFirstChar{it.uppercase()},15,mint76,true)
        top.add76(text,0,-2,1f,5)
        if(first && a.resources.configuration.screenWidthDp>=360)top.add76(Orbit81(a),72,62)
        box.add76(top)
        line(box,z.replace('_',' ')+"   /   "+if(mine)"You host" else "Host @"+owner,14,ice76)
        if(z!=TimeZone.getDefault().id)line(box,"On this phone  ·  "+fmt(at,TimeZone.getDefault().id,"EEE d MMM, HH:mm z"),13)
        if(first)clock=line(box,"",16,warm76,true)
        if(page=="agenda"){
            if(mine){
                val answers=item.optJSONObject("answers") ?:JSONObject()
                val values=answers.keys().asSequence().map{answers.optString(it)}.toList()
                if(values.isNotEmpty())line(box,values.count{it=="accepted"}.toString()+" confirmed   ·   "+values.count{it=="pending"}+" awaiting reply",14,sky76,true)
            }else line(box,"Your reply   ·   "+response81(item.optString("reply")),14,sky76,true)
        }
        if(page=="agenda"){
            pair(box,btn(if(mine)"Manage" else "Details","detail"){current=item.getString("id");route("detail")},
                btn("Check & join","check",first){current=item.getString("id");route("check")})
        }
    }
    private fun agenda(){
        desk83.overview(left,rows,all83,{route(it)},{route("reports")})
        if(rows.isEmpty()){
            val box=card(left,true);label(box,"VIDEO MEETINGS")
            box.add76(Orbit81(a),h=90)
            line(box,"Your agenda is clear",22,ice76,true)
            line(box,"Schedule a session or open an invitation for this DU account.")
        }else{
            label(left,"UPCOMING    /    "+rows.size)
            header(rows.first())
        }
        val tools=card(right)
        pair(tools,btn("Schedule","new",true){
            whenLocal=Calendar.getInstance().apply{add(Calendar.MINUTE,10)}
            guest85="";zone=TimeZone.getDefault().id;draft="Team meeting";repeat="once";route("new")
        },btn("Test devices","test"){route("check")})
        pair(tools,btn("Scan QR"){a.scan76(false){lookup(it.rawValue.orEmpty())}},btn("Paste link"){a.edit76("Private invitation","","du-meet://private/…",120,::lookup)})
        val alerts=card(right)
        label(alerts,"MEETING PREFERENCES")
        val enabled=MeetingReminder80.enabled(a)
        line(alerts,if(enabled)"Alerts   ·   "+MeetingReminder80.offsets(a).joinToString(" / ")+" min before" else "Meeting reminders off")
        pair(alerts,btn("Reminders","reminders"){route("alerts")},btn("Reports","reports"){route("reports")})
        if(enabled && !androidx.core.app.NotificationManagerCompat.from(a).areNotificationsEnabled())
            pair(alerts,btn("Allow notifications"){permission()})
        pair(right,btn("Private minutes","minutes"){route("minutes")},btn("Refresh"){send("list")})
        for(item in rows.drop(1))header(item,false)
    }
    fun permission(){
        if(Build.VERSION.SDK_INT>=33 && a.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)
            a.requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS),805)
        else if(!androidx.core.app.NotificationManagerCompat.from(a).areNotificationsEnabled())
            a.startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+a.packageName)))
    }
    private fun lookup(value:String){
        val key=MeetingReminder80.token(value)
        if(key==null){notice("Use a DU meeting link or QR code");return}
        send("lookup"){it.put("token",key)}
    }
    private var pending83:(()->Unit)?=null
    private var checkToken83=0
    private var slotAt83=0L
    private var zone83=""
    private var note83=""
    var choices83=emptyList<Long>();private set
    private var use83:((Long)->Unit)?=null
    private var submit83:(()->Unit)?=null
    fun permission83(){
        val fn=pending83;pending83=null
        if(visible)fn?.invoke()
    }
    fun check83(at:Long,zoneId:String,prompt:Boolean=true,pick:(Long)->Unit,save:(()->Unit)?=null){
        if(at<System.currentTimeMillis()){notice("Choose a future start time");return}
        val allowed=a.checkSelfPermission(Manifest.permission.READ_CALENDAR)==PackageManager.PERMISSION_GRANTED
        if(prompt && !allowed){
            pending83={check83(at,zoneId,false,pick,save)}
            a.requestPermissions(arrayOf(Manifest.permission.READ_CALENDAR),834);return
        }
        val own=if(page=="move")current else ""
        val skip=calendar82.event(own)
        val busy=mutableListOf<Pair<Long,Long>>()
        for(r in rows){
            if(r.optString("reply")=="declined")continue
            val dates=r.getJSONArray("dates")
            for(i in 0 until dates.length()){
                val t=dates.getLong(i)
                if(r.getString("id")!=own || t!=moveAt)busy.add(t to t+Slots83.hour)
            }
        }
        val request=++checkToken83
        val source=page
        notice("Checking availability…")
        Thread{
            val local=if(allowed)runCatching{Slots83.read(a,at,skip)}.getOrNull()else null
            if(local!=null)busy.addAll(local)
            val clash=Slots83.clashes(at,busy)
            val suggestions=Slots83.alternatives(at,TimeZone.getTimeZone(zoneId),busy)
            a.runOnUiThread{
                if(request!=checkToken83 || !visible || source!=page || a.isDestroyed)return@runOnUiThread
                if(save!=null && !clash && (!allowed || local!=null)){save();return@runOnUiThread}
                slotAt83=at;zone83=zoneId;use83=pick;submit83=save
                note83=(if(clash)"Time conflict" else "No overlap found")+"   ·   "+(if(local==null)"DU only" else "DU + calendar")
                choices83=suggestions
                render();notice(note83)
            }
        }.start()
    }
    private fun slots83(box:LinearLayout,at:Long,zoneId:String,pick:(Long)->Unit){
        pair(box,btn("Check availability","availability"){check83(at,zoneId,true,pick)})
        if(at!=slotAt83 || zone83!=zoneId || note83.isEmpty())return
        line(box,note83,16,if(note83.startsWith("Time"))warm76 else mint76,true)
        line(box,"One-hour slots in "+zoneId+". Only your schedule is checked.",13)
        if(choices83.isEmpty())line(box,"No daytime alternatives this week.")
        choices83.forEachIndexed{i,t->
            pair(box,btn(fmt(t,zoneId,"EEE  d MMM   ·   HH:mm"),"slot"+i){
                val select=use83;note83="";slotAt83=0L;submit83=null;select?.invoke(t)
            })
        }
        submit83?.let{fn->pair(box,btn("Keep selected time","override83"){submit83=null;fn()})}
    }

    private fun editor(){
        val fields=card(left,true)
        label(fields,"MEETING NAME")
        pair(fields,btn(draft,"rename"){a.edit76("Meeting name",draft,"Title",60){if(it.isNotBlank()){draft=it;render()}}})
        label(fields,"DATE AND TIME")
        val c=whenLocal
        fun local(pattern:String)=SimpleDateFormat(pattern,Locale.UK).apply{timeZone=c.timeZone}.format(c.time)
        pair(fields,btn(local("dd MMM yyyy")){
            DatePickerDialog(a,{_,y,m,d->c.set(y,m,d);render()},c.get(Calendar.YEAR),c.get(Calendar.MONTH),c.get(Calendar.DAY_OF_MONTH)).show()
        },btn(local("HH:mm")){
            TimePickerDialog(a,{_,h,m->c.set(Calendar.HOUR_OF_DAY,h);c.set(Calendar.MINUTE,m);render()},c.get(Calendar.HOUR_OF_DAY),c.get(Calendar.MINUTE),true).show()
        })
        label(fields,"TIME ZONE")
        pair(fields,btn(zone.replace('_',' ')){zones()})
        val freq=card(right);label(freq,"REPEAT")
        fun choice(s:String)=btn(s.replaceFirstChar{it.uppercase()},"freq_"+s,s==repeat){repeat=s;render()}
        pair(freq,choice("once"),choice("daily"));pair(freq,choice("weekly"),choice("monthly"))
        line(freq,when(repeat){
            "monthly"->"Uses the last day of shorter months, then returns to the original date."
            "weekly"->"Every "+local("EEEE")+" at "+local("HH:mm")+" in the selected zone."
            "daily"->"Every day at this local time."
            else->"One meeting. Entry opens 15 minutes before the start."
        })
        val planned=Calendar.getInstance(TimeZone.getTimeZone(zone)).apply{
            clear();set(c.get(Calendar.YEAR),c.get(Calendar.MONTH),c.get(Calendar.DAY_OF_MONTH),c.get(Calendar.HOUR_OF_DAY),c.get(Calendar.MINUTE))
        }.timeInMillis
        fun pick(t:Long){whenLocal=Calendar.getInstance(TimeZone.getTimeZone(zone)).apply{timeInMillis=t};render()}
        slots83(fields,planned,zone,::pick)
        pair(right,btn("Save meeting","save",true){
            check83(planned,zone,false,::pick){save(draft,local("yyyy-MM-dd'T'HH:mm"),zone,repeat)}
        })
    }
    fun save(name:String,wall:String,zoneId:String,cadence:String){
        send("save"){it.put("wall",wall).put("zone",zoneId).put("repeat",cadence).put("title",name)}
    }
    private fun zones(){
        val all=(listOf(TimeZone.getDefault().id,"Africa/Kampala","UTC")+TimeZone.getAvailableIDs().filter{it.contains('/')}.sorted()).distinct()
        val box=a.row76(true)
        val find=EditText(a).apply{hint="Find city or region";setSingleLine()}
        val view=ListView(a)
        val adapter=ArrayAdapter<String>(a,android.R.layout.simple_list_item_1,all.toMutableList())
        view.adapter=adapter;box.add76(find,h=54);box.add76(view,h=320)
        val dialog=AlertDialog.Builder(a).setTitle("Time zone").setView(box).setNegativeButton("Cancel",null).show()
        view.setOnItemClickListener{_,_,i,_->zone=adapter.getItem(i) ?: zone;dialog.dismiss();render()}
        find.addTextChangedListener(object:TextWatcher{
            override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){}
            override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){}
            override fun afterTextChanged(s:Editable?){
                val term=s.toString().trim().replace(' ','_')
                adapter.clear();adapter.addAll(all.filter{it.contains(term,true)})
            }
        })
    }
    fun invite(name:String){
        guest=if(a.internet84)Cloud84.handle(name)else name.trim().removePrefix("@")
        if(guest.isBlank()){notice("Enter a DU number");return}
        send("issue"){it.put("to",guest)}
    }
    fun revoke(name:String){send("revoke"){it.put("to",name)}}
    private fun confirm(what:String,action:()->Unit){
        val id=current
        AlertDialog.Builder(a).setTitle(what).setMessage("This applies to the entire series. Anyone already admitted stays in the live call.")
            .setPositiveButton("Confirm"){_,_->if(id==current)action()}.setNegativeButton("Back",null).show()
    }
    private fun detail(){
        val item=selected() ?:return
        header(item)
        if(!item.has("links")){
            if(a.visible79() && !Call76.locked(a))receipt82(item,true)
            reply81(item)
        }
        pair(left,btn("Check & join","check",true){route("check")},btn("Calendar","calendar"){route("sync")})
        pair(left,btn("Agenda","topics"){route("topics")},btn("My alerts","personal"){route("personal")})
        pair(left,btn("Tasks, files, polls & recap","work",true){from83="detail";desk83.section="Tasks";route("work83")})
        if(item.has("links")){
            attendance81(item)
            pair(left,btn("Reschedule one date","move"){selectMove81(item,item.getLong("at"))})
        }
        if(calendar82.linked(current))line(left,"Calendar linked   ·   Open Calendar to manage",13,sky76)
        if(MeetingReminder80.custom(a,current))line(left,"Personal reminder settings apply",13,sky76)
        val box=card(right)
        if(item.has("links")){
            label(box,"PRIVATE GUESTS    /    "+links().length()+" OF 7")
            line(box,if(a.internet84)"Enter a DU number. The meeting appears in their agenda. Approve entry in People." else "Each link works only for its named DU account. You approve entry in People.")
            if(links().length()<7)pair(box,btn(if(a.internet84)"Add DU number" else "Invite by DU handle","invite"){
                a.edit76(if(a.internet84)"Add a participant" else "Enrolled DU account","",if(a.internet84)"DU-123456789" else "@handle",49,::invite)
            })
            for(name in links().keys().asSequence().toList().sorted()){
                line(box,"@"+name,17,ice76,true)
                pair(box,btn("Link & QR"){guest=name;route("qr")},btn("Cancel invite"){confirm("Cancel @"+name+"?"){revoke(name)}})
            }
            pair(right,btn(if(item.optString("repeat")=="once")"Cancel meeting" else "Cancel series"){
                confirm("Cancel this schedule?"){send("delete")}
            }.apply{setTextColor(warm76)})
        }else{
            label(box,"PRIVATE ACCESS")
            line(box,"The host must start the meeting and admit you. You can check your camera and sound here beforehand.")
        }
    }
    private fun qr(){
        val key=links().optString(guest)
        if(key.isEmpty()){route("detail");return}
        val value="du-meet://private/"+key
        val box=card(left,true)
        label(box,"FOR  @"+guest)
        line(box,selected()?.optString("title").orEmpty(),19,ice76,true)
        val size=640
        val bits=com.google.zxing.qrcode.QRCodeWriter().encode(value,com.google.zxing.BarcodeFormat.QR_CODE,size,size)
        val pixels=IntArray(size*size){if(bits[it%size,it/size])Color.BLACK else Color.WHITE}
        box.add76(ImageView(a).apply{setImageBitmap(Bitmap.createBitmap(pixels,size,size,Bitmap.Config.ARGB_8888))
            contentDescription="Meeting QR for @"+guest},222,222,m=8)
        val sharing=card(right)
        label(sharing,"ACCOUNT-BOUND LINK")
        line(sharing,"Scan in DU meetings or send the link privately. Entry still requires host approval.")
        pair(sharing,btn("Share link","share",true){
            a.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,value),"Share with @"+guest))
        },btn("Cancel invite"){confirm("Cancel @"+guest+"?"){revoke(guest)}})
        pair(right,btn("Done"){route("detail")})
    }
    private fun preflight(){
        val item=selected()
        val box=card(left,true)
        if(Glass93.on(a)){
            box.background=Glass93.panel(a,24)
            box.add76(a.type76(if(waiting)"Waiting for @$host" else "Private preview",17,ice76,true).apply{
                Finish09.header(this,a,"Meeting lobby")
            })
            box.add76(a.type76("Join muted   ·   Camera off",14,mint76,true).apply{
                pad76(12,8);background=Glass93.panel(a,20);maxLines=2
            })
            Finish09.action(checks.cameraButton)
            Finish09.action(checks.micButton)
        }else label(box,if(waiting)"WAITING FOR  @"+host else "PRIVATE PREVIEW")
        line(box,item?.optString("title") ?: if(host.isNotBlank())"Hosted by @"+host else "Device check",19,ice76,true)
        box.add76(checks.video,h=if(a.resources.configuration.screenHeightDp<720)142 else 189,m=3)
        box.add76(checks.picture,h=32,m=2)
        pair(box,checks.cameraButton,checks.micButton)
        val test=card(right)
        if(Glass93.on(a))test.background=Glass93.panel(a,22)
        label(test,"SOUND & CONNECTION")
        test.add76(checks.sound,h=29);test.add76(checks.peak,h=10)
        val r=a.row76()
        r.add76(checks.network,0,48,1f,2);r.add76(btn("Retest"){checks.probe()},79,48,m=2);test.add76(r)
        line(test,if(waiting)"Only you can see the preview. Entry expires in five minutes. You will join with mic and camera off."
            else "Nothing is sent. The mic test stops after 8 seconds. Network timing is to your DU server.",13)
        if(waiting)pair(right,btn("Leave waiting room"){back()})
        else if(item!=null || instant!=""){
            val owner=item?.optString("owner")==a.ownHandle()
            pair(right,btn(if(owner)"Start meeting muted" else "Request entry","enter",true){
                checks.stop()
                if(item!=null)a.meeting79.enter80(item)
                else a.meeting79.join80(instant)
            })
        }else pair(right,btn("Done"){back()})
        checks.probe()
    }
    private fun response81(v:String)=when(v){
        "accepted"->"Confirmed"
        "declined"->"Declined"
        "tentative"->"Tentative"
        else->"Awaiting reply"
    }
    private fun tint81(v:String)=when(v){
        "accepted"->mint76
        "tentative"->warm76
        "declined"->0xffffaeb4.toInt()
        else->hint76
    }
    private fun reply81(item:JSONObject){
        val box=card(left)
        label(box,"YOUR RSVP   /   THIS DATE")
        val v=item.optString("reply")
        line(box,response81(v),18,tint81(v),true)
        fun option(name:String,value:String)=btn(name,value,v==value){
            send("rsvp"){it.put("at",item.getLong("at")).put("reply",value)}
        }
        pair(box,option("Accept","accepted"),option("Tentative","tentative"),option("Decline","declined"))
        line(box,"Only the host sees your reply. Decline silences this date’s reminders.",13)
    }
    private fun attendance81(item:JSONObject){
        val box=card(left)
        val answers=item.optJSONObject("answers") ?:JSONObject()
        val names=answers.keys().asSequence().toList().sorted()
        label(box,"ATTENDANCE   /   THIS DATE")
        if(names.isEmpty()){line(box,"Invite a guest to track replies.");return}
        val yes=names.count{answers.optString(it)=="accepted"}
        val pending=names.count{answers.optString(it)=="pending"}
        line(box,"$yes confirmed   ·   $pending outstanding",17,ice76,true)
        val meter=a.row76()
        for(name in names)meter.add76(View(a).apply{background=a.shape76(tint81(answers.optString(name)),0,4)},0,6,1f,2)
        box.add76(meter,m=3)
        for(name in names){
            val v=answers.optString(name)
            val row=a.row76()
            row.add76(a.type76("@"+name,15,ice76,true),0,32,1f)
            row.add76(a.type76(response81(v),14,tint81(v),true),-2,32)
            box.add76(row)
            val stamp=item.optJSONObject("receipts")?.optJSONObject(name)
            val read=stamp?.optLong("read") ?:0L
            val delivered=stamp?.optLong("delivered") ?:0L
            val receivedAt=when{
                read>0L->"Read  ·  "+fmt(read,TimeZone.getDefault().id,"d MMM, HH:mm")
                delivered>0L->"Delivered  ·  "+fmt(delivered,TimeZone.getDefault().id,"d MMM, HH:mm")
                else->"Awaiting delivery"
            }
            line(box,receivedAt,12,if(read>0)mint76 else hint76)
        }
    }
    private fun export81(item:JSONObject){
        runCatching{a.startActivity(calendar81(item))}.onFailure{notice("No calendar editor available on this phone")}
    }
    private fun selectMove81(item:JSONObject,at:Long){
        moveZone=item.getString("zone");moveAt=at
        val local=fmt(at,moveZone,"yyyyMMddHHmm").toLong()
        moveDate=local/10000;moveTime=local%10000
        route("move")
    }
    private fun move81(){
        val item=selected() ?:return
        val choices=item.getJSONArray("dates")
        val box=card(left,true)
        label(box,"ONE OCCURRENCE")
        line(box,item.getString("title"),20,ice76,true)
        line(box,fmt(moveAt,moveZone,"EEE d MMM yyyy, HH:mm")+"  ·  "+moveZone,14,sky76)
        val y=(moveDate/10000).toInt();val month=(moveDate/100%100).toInt();val d=(moveDate%100).toInt()
        val h=(moveTime/100).toInt();val min=(moveTime%100).toInt()
        fun date()="%04d-%02d-%02d".format(Locale.ROOT,y,month,d)
        fun time()="%02d:%02d".format(Locale.ROOT,h,min)
        label(box,"NEW LOCAL TIME")
        pair(box,btn(date()){DatePickerDialog(a,{_,yr,m,day->moveDate=yr*10000L+(m+1)*100+day;render()},y,month-1,d).show()},
            btn(time()){TimePickerDialog(a,{_,hour,minute->moveTime=hour*100L+minute;render()},h,min,true).show()})
        line(box,"Other dates stay unchanged. Guests receive an update and can reply again.")
        fun movePick(t:Long){moveDate=fmt(t,moveZone,"yyyyMMdd").toLong();moveTime=fmt(t,moveZone,"HHmm").toLong();render()}
        val input83=SimpleDateFormat("yyyy-MM-dd HH:mm",Locale.ROOT).apply{timeZone=TimeZone.getTimeZone(moveZone);isLenient=false}
        val candidate83=runCatching{input83.parse(date()+" "+time())?.time}.getOrNull()
        if(candidate83!=null)slots83(box,candidate83,moveZone,::movePick)
        pair(box,btn("Move this date","saveMove",true){
            val fmt=SimpleDateFormat("yyyy-MM-dd HH:mm",Locale.ROOT).apply{timeZone=TimeZone.getTimeZone(moveZone);isLenient=false}
            val at=runCatching{fmt.parse(date()+" "+time())?.time}.getOrNull()
            if(at==null)notice("Invalid time in this time zone")else check83(at,moveZone,false,::movePick){reschedule81(moveAt,at)}
        })
        val dates=card(right);label(dates,"SELECT A DATE   /   "+choices.length())
        for(i in 0 until choices.length()){
            val at=choices.getLong(i)
            pair(dates,btn(fmt(at,moveZone,"EEE  dd MMM yyyy   ·   HH:mm"),"date"+i,at==moveAt){selectMove81(item,at)})
        }
    }
    fun reschedule81(old:Long,target:Long){send("move"){it.put("at",old).put("newAt",target)}}
    private fun alerts81(){
        val box=card(left,true)
        val enabled=MeetingReminder80.enabled(a)
        label(box,"ON THIS PHONE")
        line(box,if(enabled)"Reminders on" else "Reminders off",21,ice76,true)
        line(box,"The Island counts down from 15 minutes. Snooze a notification for five minutes or until the start.")
        pair(box,btn(if(enabled)"Turn off" else "Turn on","switch"){
            MeetingReminder80.set(a,!enabled);if(!enabled)permission();render()
        },btn("Reset","restore"){MeetingReminder80.configure(a,listOf(10));permission();render()})
        val panel=card(right)
        label(panel,"MINUTES BEFORE START")
        val choices=MeetingReminder80.offsets(a)
        fun choice(n:Int)=btn("$n min","min$n",n in choices && enabled){
            val next=if(n in choices && enabled)choices-n else (choices+n).distinct()
            if(next.isEmpty())MeetingReminder80.set(a,false)else MeetingReminder80.configure(a,next)
            render()
        }
        pair(panel,choice(5),choice(10),choice(15));pair(panel,choice(30),choice(60),choice(120))
        for(extra in choices-listOf(5,10,15,30,60,120))pair(panel,choice(extra))
        pair(panel,btn("Add a custom time"){
            a.edit76("Minutes before start","","1 to 720",3){raw->
                val n=raw.trim().toIntOrNull()
                if(n==null || n !in 1..720)notice("Choose 1 to 720 minutes")
                else{MeetingReminder80.configure(a,(choices+n).distinct());render()}
            }
        })
        line(panel,"Choose several times. Android can delay alerts, especially in battery saver.")
        if(!androidx.core.app.NotificationManagerCompat.from(a).areNotificationsEnabled())pair(panel,btn("Allow notifications"){permission()})
    }
    private fun reports81(){
        val box=card(left,true)
        val rows=Reports81.rows(a)
        val on=Reports81.enabled(a)
        label(box,"ON THIS PHONE   /   "+rows.size+" OF 12")
        val head=a.row76()
        head.add76(a.type76(if(rows.isEmpty())"No reports yet" else "Latest meeting",21,ice76,true),0,60,1f)
        head.add76(Orbit81(a,true),82,65)
        box.add76(head)
        fun report(col:LinearLayout,r:JSONObject){
            line(col,"Ended  ·  "+fmt(r.getLong("at"),TimeZone.getDefault().id,"d MMM yyyy, HH:mm"),14,sky76,true)
            line(col,Reports81.duration(r.getLong("elapsed")),31,ice76,true)
            for((k,v) in listOf("Interruptions" to r.getInt("interruptions").toString(),"Estimated data" to Reports81.size(r.getLong("bytes")),"Audio fallbacks" to r.getInt("pauses").toString(),"Video restores" to r.optInt("restores").toString())){
                val row=a.row76().apply{background=a.shape76(night76,line76,12);pad76(11,3)}
                row.add76(a.type76(k,14,hint76),0,35,1f);row.add76(a.type76(v,16,mint76,true),-2,35);col.add76(row,m=2)
            }
        }
        rows.firstOrNull()?.let{report(box,it)}
        val info=card(right)
        if(rows.isNotEmpty()){
            label(info,"EXPORT   /   "+rows.size+if(rows.size==1)" REPORT" else " REPORTS")
            pair(info,btn("PDF","pdf",true){export82.start(false)},btn("Excel","xlsx"){export82.start(true)})
            line(info,"Choose where to save. The export excludes names and minutes.",13)
        }
        label(info,"PRIVACY")
        line(info,"Only times, connection breaks, estimated data, fallbacks and video restores are kept. No names, text, audio or video.")
        pair(info,btn(if(on)"Saving on" else "Saving off","keep",on){Reports81.enable(a,!on);render()},btn("Clear history"){
            AlertDialog.Builder(a).setTitle("Clear all meeting reports?").setNegativeButton("Back",null)
                .setPositiveButton("Clear"){_,_->Reports81.clear(a);render()}.show()
        })
        line(info,"Counts drops after a link connects. Data estimates can differ from your carrier’s totals.",13)
        for(r in rows.drop(1))report(card(right),r)
    }
    private fun sync82(){
        val item=selected() ?:return
        val mine=item.has("links");val linked=calendar82.linked(current)
        val box=card(left,true)
        label(box,if(mine)"TWO-WAY SYNC   /   HOST" else "FOLLOW HOST   /   GUEST")
        line(box,item.getString("title"),21,ice76,true).tag="du82_calendar_title"
        line(box,fmt(item.getLong("at"),item.getString("zone"),"EEE d MMM, HH:mm z"),15,mint76,true)
        line(box,if(mine)"Link this date. Changing its start in your calendar moves this date for the guests. A new title renames the series."
            else "Your calendar can follow the host’s changes. Only the host can change the shared schedule.")
        if(linked){
            pair(box,btn("Sync now","syncNow",true){calendar82.sync()},btn("Unlink","unlink"){calendar82.unlink(current)})
            pair(box,btn("Use DU version"){
                val id=current
                AlertDialog.Builder(a).setTitle("Replace the calendar time and title?")
                    .setPositiveButton("Use DU"){_,_->if(id==current)calendar82.sync(id)}.setNegativeButton("Cancel",null).show()
            })
        }else pair(box,btn("Link calendar","link",true){calendar82.request(item)})
        val info=card(right);label(info,"YOUR CALENDAR")
        line(info,if(linked)"Linked" else "Not linked",20,ice76,true)
        line(info,"Only the selected calendar receives this title and time. Sync runs while connected and on return to DU. Use a private calendar if needed.")
        line(info,"Deleting the event unlinks it. Cancelling a meeting leaves your copy for review. If both sides change, keep the DU version or unlink first.",13)
        pair(info,btn("Save a separate copy","copy"){export81(item)})
    }
    private fun personal82(){
        val item=selected() ?:return
        val id=current;val custom=MeetingReminder80.custom(a,id)
        val values=MeetingReminder80.choices(a,id)
        val box=card(left,true)
        label(box,"THIS MEETING   /   ALL DATES")
        line(box,item.getString("title"),21,ice76,true)
        line(box,if(!custom)"Using phone defaults" else if(values.isEmpty())"Alerts muted" else "Personal reminders",16,mint76,true)
        line(box,"This choice stays on this phone. The main reminders switch controls all meetings.")
        if(!MeetingReminder80.enabled(a))pair(box,btn("Turn global alerts on"){MeetingReminder80.set(a,true);permission();render()})
        fun change(v:List<Int>?){if(id==current){MeetingReminder80.override82(a,id,v);render()}}
        pair(box,btn("Use defaults","default82",!custom){change(null)},btn("Mute","mute82",values.isEmpty()){change(emptyList())})
        val times=card(right);label(times,"MINUTES BEFORE START")
        fun choice(n:Int)=btn("$n min","offset$n",n in values){change(if(n in values)values-n else values+n)}
        pair(times,choice(5),choice(10),choice(15));pair(times,choice(30),choice(60),choice(120))
        for(t in values-listOf(5,10,15,30,60,120))pair(times,choice(t))
        pair(times,btn("Add minutes"){a.edit76("Remind me before this meeting","","1 to 720 minutes",3){raw->
            val n=raw.toIntOrNull()
            if(n!=null && n in 1..720)change((values+n).distinct())else notice("Choose 1 to 720 minutes")
        }})
    }
    fun saveTopics82(list:List<JSONObject>){send("topics"){it.put("topics",JSONArray(list))}}
    private fun topics82(){
        val item=selected() ?:return
        val id=current;val owner=item.has("links")
        val topics=item.optJSONArray("topics") ?:JSONArray()
        val data=(0 until topics.length()).map{topics.getJSONObject(it)}
        val box=card(left,true);label(box,"DISCUSSION PLAN")
        line(box,item.getString("title"),21,ice76,true)
        val total=data.sumOf{it.getInt("minutes")}
        line(box,data.size.toString()+(if(data.size==1)" topic" else " topics")+"    ·    "+total+" min",18,mint76,true)
        if(total>0){
            val bar=a.row76()
            data.forEachIndexed{i,t->bar.add76(View(a).apply{background=a.shape76(listOf(mint76,sky76,warm76)[i%3],0,5)},0,9,t.getInt("minutes").toFloat(),2)}
            box.add76(bar,m=3)
        }
        fun edit(index:Int){
            val prev=data.getOrNull(index)
            a.edit76("Discussion topic",prev?.getString("label").orEmpty(),"Topic title",70){title->
                if(title.isNotBlank())a.edit76("Time allocation",prev?.optInt("minutes")?.toString() ?:"10","Minutes",3){value->
                    val min=value.toIntOrNull()
                    if(id==current && min!=null && min in 1..180){
                        val t=JSONObject().put("label",title.trim()).put("minutes",min)
                        val list=data.toMutableList()
                        if(prev==null)list.add(t)else list[index]=t
                        saveTopics82(list)
                    }else notice("Choose 1 to 180 minutes")
                }
            }
        }
        if(owner && data.size<24)pair(box,btn("Add topic","newTopic",true){edit(data.size)})
        line(box,"The host or a moderator starts the shared timer during the meeting. The agenda applies to every date.",13)
        if(data.isEmpty())line(card(right),"No topics scheduled yet.",16,hint76)
        var at=item.getLong("at")
        for((i,t) in data.withIndex()){
            val panel=card(right)
            val n=t.getInt("minutes")
            val colour=listOf(mint76,sky76,warm76)[i%3]
            line(panel,"●   "+fmt(at,item.getString("zone"),"HH:mm")+"     /     $n MIN",13,colour,true)
            line(panel,(i+1).toString()+"   "+t.getString("label"),17,ice76,true)
            at+=60000L*n
            if(owner){
                val edit=btn("Edit"){edit(i)}
                val remove=btn("Remove"){saveTopics82(data.filterIndexed{k,_->k!=i})}
                if(i>0)pair(panel,btn("Up"){saveTopics82(data.toMutableList().apply{Collections.swap(this,i,i-1)})},edit,remove)
                else pair(panel,edit,remove)
            }
        }
    }
    private fun minutes82(){
        val list=runCatching{Minutes82.rows(a)}.getOrNull()
        val intro=card(left,true)
        label(intro,"ENCRYPTED   /   ON THIS PHONE")
        line(intro,when{list==null->"Unable to unlock notes";list.isEmpty()->"No saved minutes";else->"Saved minutes   ·   "+list.size},21,ice76,true)
        line(intro,"As host, open Room during a call and ask everyone to agree. Type the decisions and save before anyone leaves. Reports never include these notes.")
        if(!list.isNullOrEmpty())pair(intro,btn("Delete all minutes"){
            AlertDialog.Builder(a).setTitle("Delete all saved meeting minutes?").setNegativeButton("Back",null)
                .setPositiveButton("Delete"){_,_->Minutes82.clear(a);render()}.show()
        })
        for(r in list.orEmpty()){
            val note=card(right)
            label(note,fmt(r.getLong("at"),TimeZone.getDefault().id,"dd MMM yyyy   ·   HH:mm"))
            line(note,"All "+r.getInt("count")+" participants agreed",14,mint76,true)
            line(note,r.getString("body"),16,ice76).apply{maxLines=Int.MAX_VALUE;ellipsize=null}
        }
    }
}
