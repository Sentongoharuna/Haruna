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
        head.add76(title,0,54,1f,3);head.add76(back,76,48,m=2)
        root.add76(head);root.add76(message);root.add76(body,-1,0,1f)
    }
    fun notice(s:String){message.text=s;message.setTextColor(if(s.contains("unavailable"))warm76 else mint76)}
    fun registered(on:Boolean){
        ready=on
        if(ready){
            send("list")
            if(requested)open()
        }else if(requested) a.show("Meetings require DU Call Server 4.1")
    }
    fun offline(){
        ready=false;rows=emptyList()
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
        if(page=="check" && (waiting || instant.isNotEmpty() || a.meeting79.requesting80())){
            a.meeting79.cancel80(instant);close();return
        }
        if(page=="agenda")close() else route(if(page=="qr" || (page=="check" && selected()!=null))"detail" else "agenda")
    }
    fun open(input:String=""){
        if(a.meeting79.active || a.active() || a.moving()){a.show("Finish the call first");return}
        if(waiting)return
        requested=true;token=input
        if(!ready){a.show("Connect to DU Call Server 4.1 to open meetings");return}
        requested=false;route("agenda")
        if(token.isNotEmpty())lookup("du-meet://private/"+token)else send("list")
        token=""
    }
    private fun selected()=rows.find{it.optString("id")==current}
    private fun send(op:String,change:(JSONObject)->Unit={}):Boolean{
        val e=JSONObject().put("type","plan80").put("op",op).put("id",current)
        change(e)
        val ok=ready && a.groupRelay79(e)
        if(!ok)notice("Reconnect to the server")
        return ok
    }
    fun event(e:JSONObject){
        when(e.optString("op")){
            "probe"->checks.response(e.optLong("nonce"))
            "error"->{a.meeting79.failed80();notice(e.optString("notice"))}
            "list"->{
                val data=e.getJSONArray("rows")
                rows=(0 until data.length()).map{data.getJSONObject(it)}.sortedBy{it.getLong("at")}
                MeetingReminder80.update(a,rows)
                if(!visible)return
                val focus=e.optString("focus")
                if(focus.isNotBlank()){
                    current=focus
                    route(if(e.optString("notice")=="Private link ready" && links().has(guest))"qr" else "detail")
                }else if(current!="" && selected()==null && !waiting){
                    route("agenda")
                }else if(page=="agenda" || page=="detail")render()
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
        page=where
        if(page=="agenda"){current="";instant="";waiting=false}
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
        title.text=when(page){"new"->"Schedule";"detail"->"Meeting";"qr"->"Private invitation";"check"->if(waiting)"Waiting room" else "Before you join";else->"Meetings"}
        back.text=if(waiting)"Leave" else "Back"
        notice("DU    /    @"+a.ownHandle()+"    ·    Server 4.1")
        when(page){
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
        if(key!="")tag="du80_"+key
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
        top.add76(text,0,-2,1f,5);box.add76(top)
        line(box,z.replace('_',' ')+"   /   "+if(mine)"You host" else "Host @"+owner,14,ice76)
        if(z!=TimeZone.getDefault().id)line(box,"On this phone  ·  "+fmt(at,TimeZone.getDefault().id,"EEE d MMM, HH:mm z"),13)
        if(first)clock=line(box,"",16,warm76,true)
        if(page=="agenda"){
            pair(box,btn(if(mine)"Manage" else "Details","detail"){current=item.getString("id");route("detail")},
                btn("Check & join","check",first){current=item.getString("id");route("check")})
        }
    }
    private fun agenda(){
        if(rows.isEmpty()){
            val box=card(left,true);label(box,"VIDEO MEETINGS")
            line(box,"Your agenda is clear",22,ice76,true)
            line(box,"Schedule a session or open an invitation for this DU account.")
        }else{
            label(left,"UPCOMING    /    "+rows.size)
            header(rows.first())
        }
        val tools=card(right)
        pair(tools,btn("Schedule","new",true){
            whenLocal=Calendar.getInstance().apply{add(Calendar.MINUTE,10)}
            zone=TimeZone.getDefault().id;draft="Team meeting";repeat="once";route("new")
        },btn("Test devices","test"){route("check")})
        pair(tools,btn("Scan QR"){a.scan76(false){lookup(it.rawValue.orEmpty())}},btn("Paste link"){a.edit76("Private invitation","","du-meet://private/…",120,::lookup)})
        val alerts=card(right)
        label(alerts,"DYNAMIC ISLAND")
        val enabled=MeetingReminder80.enabled(a)
        line(alerts,"Countdown from 15 minutes. A private reminder is scheduled 10 minutes before the start.")
        pair(alerts,btn(if(enabled)"Reminders on" else "Reminders off","reminders"){
            MeetingReminder80.set(a,!enabled);if(!enabled)permission();render()
        },btn("Reset"){MeetingReminder80.set(a,true);permission();render()})
        if(enabled && !androidx.core.app.NotificationManagerCompat.from(a).areNotificationsEnabled())
            pair(alerts,btn("Allow notifications"){permission()})
        pair(right,btn("Refresh agenda"){send("list")})
        for(item in rows.drop(1))header(item,false)
    }
    private fun permission(){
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
        pair(right,btn("Save meeting","save",true){
            save(draft,local("yyyy-MM-dd'T'HH:mm"),zone,repeat)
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
        guest=name.trim().removePrefix("@").lowercase(Locale.ROOT)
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
        pair(left,btn("Check devices & join","check",true){route("check")})
        val box=card(right)
        if(item.has("links")){
            label(box,"PRIVATE GUESTS    /    "+links().length()+" OF 3")
            line(box,"Each link works only for its named DU account. You approve entry in People.")
            if(links().length()<3)pair(box,btn("Invite by DU handle","invite"){
                a.edit76("Enrolled DU account","","@handle",40,::invite)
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
        label(box,if(waiting)"WAITING FOR  @"+host else "PRIVATE PREVIEW")
        line(box,item?.optString("title") ?: if(host.isNotBlank())"Hosted by @"+host else "Device check",19,ice76,true)
        box.add76(checks.video,h=if(a.resources.configuration.screenHeightDp<720)142 else 189,m=3)
        box.add76(checks.picture,h=32,m=2)
        pair(box,checks.cameraButton,checks.micButton)
        val test=card(right)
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
}
