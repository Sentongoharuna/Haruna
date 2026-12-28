package com.sentongoharuna.pulse

import android.app.*
import android.content.*
import android.content.res.Configuration
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.*
import android.text.*
import android.view.*
import android.widget.*
import androidx.core.view.*
import org.json.*
import java.io.File
import java.text.DateFormat
import java.util.*

internal class ConversationArt86(c:Context):View(c){
    private val pen=Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(canvas:Canvas){
        val p=pen
        canvas.save();canvas.scale(width/110f,height/94f)
        p.strokeWidth=1.7f;p.strokeCap=Paint.Cap.ROUND;p.style=Paint.Style.STROKE
        p.color=0xff39627b.toInt()
        canvas.drawOval(9f,18f,105f,74f,p);canvas.drawCircle(54f,44f,40f,p)
        p.color=sky76;canvas.drawCircle(13f,57f,3f,p);canvas.drawCircle(95f,17f,3f,p)
        fun bubble(x:Float,y:Float,w:Float,h:Float,front:Boolean){
            val path=Path().apply{
                moveTo(x+9,y);lineTo(x+w-9,y);quadTo(x+w,y,x+w,y+9)
                lineTo(x+w,y+h-9);quadTo(x+w,y+h,x+w-9,y+h)
                if(front){lineTo(x+w-22,y+h);lineTo(x+w-11,y+h+10);lineTo(x+w-13,y+h)}
                else{lineTo(x+26,y+h);lineTo(x+12,y+h+10);lineTo(x+15,y+h)}
                lineTo(x+9,y+h);quadTo(x,y+h,x,y+h-9);lineTo(x,y+9);quadTo(x,y,x+9,y);close()
            }
            p.style=Paint.Style.FILL;p.color=if(front)0xff13464b.toInt()else 0xff123559.toInt();canvas.drawPath(path,p)
            p.color=if(front)mint76 else sky76;p.style=Paint.Style.STROKE;canvas.drawPath(path,p)
        }
        bubble(14f,13f,61f,38f,false)
        p.color=ice76;canvas.drawLine(25f,25f,57f,25f,p);canvas.drawLine(25f,33f,44f,33f,p)
        bubble(43f,36f,56f,36f,true)
        p.style=Paint.Style.FILL
        for(i in 0..2)canvas.drawCircle(60f+i*11f,54f,2.7f,p)
        canvas.restore()
    }
}
internal fun String.duName86()=Cloud84.saved().optString(this).ifBlank{Cloud84.label(this)}
internal fun longTime86(t:Long)=DateFormat.getDateTimeInstance(DateFormat.MEDIUM,DateFormat.SHORT).format(Date(t))
internal fun address86(c:Context,h:String,video:Boolean):Intent=Intent(c,IslandLanCallActivity::class.java)
    .putExtra("target",Cloud84.label(h)).putExtra("page",if(video)"video84" else "voice84")
    .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)

class Chat86Activity:Activity(){
    companion object{
        internal fun open(c:Context,page:String="home",room:String="")=Intent(c,Chat86Activity::class.java)
            .putExtra("view86",page).putExtra("thread86",room)
        internal fun direct(c:Context,h:String)=open(c,"thread",h)
    }
    private val owner get()=Cloud84.me
    private val wide get()=resources.configuration.screenWidthDp>=660
    private lateinit var root:LinearLayout
    private val main=Handler(Looper.getMainLooper())
    private var page="home"
    internal fun coachPage95()=when(page){
        "network"->"Call readiness"
        "files"->"Transfers"
        "move"->"Account transfer"
        "log"->"Call history"
        "tools"->"Phone tools"
        "thread"->"Conversation"
        else->"Messages"
    }
    private var epoch=0
    private var snapshot=-1
    private var active=false
    private var user=""
    private var room=""
    private var title86=""
    private var peers=emptyList<String>()
    private var reply=""
    private var source91=""
    private var draft=""
    // Deliberately session-only. Never write cleartext message drafts to shared preferences.
    private val drafts91=linkedMapOf<String,Triple<String,String,String>>()
    private var listFilter91="All"
    private var search91=""
    private val presence92=mutableMapOf<String,String>()
    private var checked92=0L
    private fun refreshPresence92(){
        val now=SystemClock.elapsedRealtime()
        if(now<checked92||page!="home"||locked92||!active)return
        checked92=now+60000
        val account=owner
        if(getSystemService(PowerManager::class.java)?.isPowerSaveMode==true){presence92.clear();return}
        val favourites=Pulse87.fav(this).take(8)
        presence92.keys.retainAll(favourites.toSet())
        for(h in favourites){
            if(protected93(peerRoom86(listOf(account,h))))continue
            Cloud84.find(h,{v->
                if(!isDestroyed && account==owner){
                    presence92[h]=v.optString("presence92","Hidden")
                    Contact110.observed(account,h,presence92.getValue(h))
                    if(page=="home"&&active&&!locked92)refresh()
                }
            },{presence92.remove(h)})
        }
    }
    private val chatPrefs91 by lazy { duSharedPreferences("du91Rooms",MODE_PRIVATE) }
    private fun mark91(v:JSONObject,kind:String)=kind+"."+owner+"."+v.str("room")
    private fun flagged91(v:JSONObject,kind:String)=chatPrefs91.getBoolean(mark91(v,kind),false)
    private val groups92 by lazy{Rooms92(this)}
    private var deferred92:(()->Unit)?=null
    private var unlocking92=false
    private var locked92=false
    private var privateSession93=false
    private fun protected93(id:String)=Private93.locked(this,owner,id)
    private fun privateAccess93(action:()->Unit){
        if(privateSession93){action();return}
        val current=owner
        ChatGuard92.verify(this,{
            if(current==owner && !isFinishing && !isDestroyed){
                privateSession93=true
                action()
            }
        },{note("Requires Android 11 or later and device authentication")})
    }
    private fun move93(v:JSONObject){
        val id=v.str("room")
        val hide=!protected93(id)
        val account=owner
        ChatGuard92.verify(this,{
            if(account!=owner||isDestroyed||isFinishing)return@verify
            hub.edit().putBoolean(Private93.key(owner,id),hide).apply()
            privateSession93=false;listFilter91="All";search91=""
            Mail86.preview="";Mail86.until=0
            getSystemService(NotificationManager::class.java)?.cancel(id.hashCode())
            DeskWidget86.load90(this)
            draw()
            note(if(hide)"Moved to View · Locked" else "Returned to chats")
        },{note("Set up a secure screen lock on Android 11 or later")})
    }
    private fun guarded92()=hub.getBoolean("lock92."+owner,false)
    private fun unlock92(){
        if(unlocking92||!locked92)return
        unlocking92=true
        ChatGuard92.verify(this,{
            unlocking92=false;locked92=false;privateSession93=protected93(room)||listFilter91=="Locked";root.visibility=View.VISIBLE
            if(user.isBlank()){deferred92=null;route(intent)} else {
                val ready=deferred92;deferred92=null;ready?.invoke()
                Mail86.roomOpen=room;refresh()
                if(active){main.removeCallbacks(pulse);main.post(pulse)}
            }
        },{unlocking92=false;finish()})
    }
    override fun onStop(){
        if((privateSession93||protected93(room)||guarded92())&&!unlocking92){
            privateSession93=false
            locked92=true;root.visibility=View.INVISIBLE
        }
        super.onStop()
    }
    private fun controls92(){
        val network=duSharedPreferences("network84",0)
        val ws=network.getBoolean("socket92",true)
        val parallel=hub.getBoolean("parallel92",true)
        val lock=guarded92()
        pick76("Communication controls",listOf("Who can see my activity","Messages lock · "+if(lock)"On" else "Off",
            "Persistent signalling · "+(if(ws)"On" else "Off"),"Paired uploads · "+(if(parallel)"On" else "Off"),
            "Appearance and motion","Restore connection defaults",
            "Auto-convert 4K videos · "+if(hub.getBoolean("auto93",false))"On" else "Off")){i->
            when(i){
                0->Cloud84.settings92(JSONObject().put("action","presence92"),{v->
                    if(!isDestroyed&&!isFinishing)pick76("Activity · "+v.str("mode"),listOf("Hidden","Online and busy","Also share last active minute")){idx->
                        Cloud84.settings92(JSONObject().put("action","presence92").put("mode",listOf("hidden","online","last")[idx]),
                            {note("Activity sharing updated")},::note)
                    }
                },::note)
                1->ChatGuard92.verify(this,{
                    hub.edit().putBoolean("lock92."+owner,!lock).apply()
                    if(!lock){
                        Mail86.preview="";Mail86.until=0L
                        val manager=getSystemService(NotificationManager::class.java)
                        if(Build.VERSION.SDK_INT>=26)manager?.activeNotifications?.filter{it.notification.channelId=="messages86"}?.forEach{manager.cancel(it.id)}
                    }
                    DeskWidget86.load90(this)
                    note(if(lock)"Messages lock off" else "Reopen messages to unlock")
                },{note("Requires Android 11 or later and a secure screen lock")})
                2->{network.edit().putBoolean("socket92",!ws).apply();Signal92.close();controls92()}
                3->{hub.edit().putBoolean("parallel92",!parallel).apply();controls92()}
                4->Island89.options(this)
                5->{network.edit().remove("socket92").apply();hub.edit().remove("parallel92").remove("auto93").apply();controls92()}
                6->{hub.edit().putBoolean("auto93",!hub.getBoolean("auto93",false)).apply();controls92()}
            }
        }
    }
    private fun saveDraft92(){
        if(room.isEmpty()||owner!=user||page!="thread")return
        val label="draft92.$owner.$room"
        val e=hub.edit()
        if(draft.isBlank()&&reply.isEmpty())e.remove(label).apply()
        else runCatching{
            val data=JSONArray().put(draft).put(reply).put(source91).toString()
            e.putString(label,Box86.seal(Box86.local,label,data.toByteArray())).apply()
        }
    }
    private fun loadDraft92(rid:String):Triple<String,String,String>?=runCatching{
        val label="draft92.$owner.$rid"
        val data=hub.getString(label,null)?:return null
        val array=JSONArray(String(Box86.open(Box86.local,label,data),Charsets.UTF_8))
        Triple(array.getString(0),array.getString(1),array.getString(2))
    }.getOrNull()
    private fun scheduled92(){
        val id=room
        Mail86.scheduled92(id){rows->
            if(isFinishing||isDestroyed||room!=id)return@scheduled92
            if(rows.isEmpty())note("No scheduled messages here")
            else pick76("Select a message to cancel",rows.map{longTime86(it.getLong("time"))+" · "+it.str("text").take(50)}){i->
                confirm("Cancel this scheduled message?"){
                    note(if(Mail86.cancel92(rows[i].str("id")))"Cancelled" else "Already queued")
                }
            }
        }
    }
    private fun schedule92(){
        val value=draft.trim()
        if(value.isEmpty()){note("Write your message first");return}
        val target=destination91()
        val time=Calendar.getInstance().apply{add(Calendar.MINUTE,5)}
        DatePickerDialog(this,{_,y,m,d->
            TimePickerDialog(this,{_,hour,min->
                time.set(y,m,d,hour,min,0);time.set(Calendar.MILLISECOND,0)
                val at=time.timeInMillis
                if(at-System.currentTimeMillis() !in 5000L..31536000000L)note("Pick a future time within one year")
                else confirm("Queue for "+longTime86(at)+"? Android may delay delivery while offline or asleep."){
                    if(destination91()==target&&target.isNotBlank()&&draft.trim()==value){
                        val j=compose86(peers,title86,room).put("text",value).put("reply",reply).put("replyId",source91).put("rich92",true)
                        Mail86.schedule92(j,at){ok->
                            if(!isDestroyed&&!isFinishing){
                                if(ok&&target==destination91()&&value==draft.trim()){
                                    draft="";reply="";source91="";remember91();draw()
                                }
                                note(if(ok)"Scheduled" else "Could not schedule message")
                            }
                        }
                    }
                }
            },time.get(Calendar.HOUR_OF_DAY),time.get(Calendar.MINUTE),true).show()
        },time.get(Calendar.YEAR),time.get(Calendar.MONTH),time.get(Calendar.DAY_OF_MONTH)).show()
    }
    private fun format92(){
        val input=editor?:return
        val start=minOf(input.selectionStart,input.selectionEnd)
        val end=maxOf(input.selectionStart,input.selectionEnd)
        pick76("Format selected text",listOf("Bold","Italic","Monospace")){n->
            val marker=listOf("**","_","`")[n]
            val a=if(start>=0&&end>start)start else 0
            val b=if(start>=0&&end>start)end else input.length()
            if(input.length()+2*marker.length<=3500)input.text.replace(a,b,marker+input.text.substring(a,b)+marker)
        }
    }
    private fun formatted92(value:String):CharSequence{
        val text=SpannableStringBuilder(value)
        for(m in Regex("""(\*\*|_|`)([^\n]{1,500}?)\1""").findAll(value).toList().asReversed()){
            val key=m.groupValues[1]
            val start=m.range.first;val end=m.range.last+1
            text.delete(end-key.length,end);text.delete(start,start+key.length)
            val span=if(key=="`")android.text.style.TypefaceSpan("monospace") else android.text.style.StyleSpan(if(key=="_")Typeface.ITALIC else Typeface.BOLD)
            text.setSpan(span,start,end-2*key.length,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        return text
    }
    private fun remember91(){
        saveDraft92()
        if(page!="thread" || room.isBlank())return
        if(draft.isBlank() && reply.isBlank())drafts91.remove(room)
        else drafts91[room]=Triple(draft,reply,source91)
    }
    private var editor:EditText?=null
    private var directory:LinearLayout?=null
    private var timeline:LinearLayout?=null
    private var mediaPane:LinearLayout?=null
    private var scroll:ScrollView?=null
    private var signal:TextView?=null
    private var status:TextView?=null
    private var messages=emptyList<JSONObject>()
    private var limit=70
    private val hub get()=duSharedPreferences("mail86",0)
    private fun destination91()=if(!locked92 && user==owner && page=="thread" && peers.size>1)owner+"/"+room else ""
    private val copy92 by lazy{VideoCopy92(this,::destination91,::sendFile)}
    private val scan91 by lazy{Scan91(this,::destination91,::sendFile)}
    private val share by lazy{Share86(this,::destination91){j,f->sendFile(j,f)}}
    private val pulse=object:Runnable{
        var n=0
        override fun run(){
            if(!active)return
            if(user.isNotBlank()&&owner!=user){finish();return}
            val slow=getSystemService(PowerManager::class.java)?.isPowerSaveMode==true
            if(n++%(if(page=="thread")if(slow)4 else 2 else if(slow)12 else 5)==0)Mail86.kick()
            if(page=="files")meterRefresh87?.invoke()
            if(n%26==0)updateSignal()
            if(n%25==1)refreshPresence92()
            status?.text=Mail86.typing[room]?.let{it.duName86()+" is typing…"}?:Mail86.state
            if(snapshot!=Mail86.revision.get())refresh()
            main.postDelayed(this,600)
        }
    }
    private fun updateSignal(){
        signal?.text=(if(Signal92.connected())"Live · " else "")+Pulse87.readiness(this)+"   •   "+Pulse87.route(this)+(Cloud84.serverMs93?.let{" · Server $it ms"}?:"")
    }
    override fun onCreate(state:Bundle?){
        super.onCreate(state)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        Mail86.init(this)
        root=row76(true).apply{setBackgroundColor(night76)}
        ViewCompat.setOnApplyWindowInsetsListener(root){v,insets->
            val b=insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.ime())
            v.setPadding(b.left+dp76(10),b.top+dp76(6),b.right+dp76(10),b.bottom+dp76(6));insets
        }
        if(Glass93.on(this))root.background=Glass93.canvas(this)
        setContentView(root)
        if(Cloud84.privateHost(this)){
            info76("Private host","Choose Return to DU Cloud in DU calls for internet chat.")
            root.add76(btn76("Open DU calls"){go("calls")},h=56);return
        }
        if(owner.isBlank()){
            root.add76(type76("Getting your DU number…",20,mint76),h=70)
            Cloud84.ensure({if(!isFinishing&&!isDestroyed)route(intent)},{why->
                root.removeAllViews();root.add76(type76(why,15,warm76),h=56)
                root.add76(btn76("Retry"){recreate()})
            })
        }else if(guarded92()){locked92=true;root.visibility=View.INVISIBLE}else route(intent)
    }
    override fun onNewIntent(i:Intent){super.onNewIntent(i);setIntent(i);if(locked92){user="";unlock92()}else route(i)}
    private fun route(i:Intent){
        user=owner;Mail86.ready(this)
        page=i.getStringExtra("view86")?:"home"
        val input=i.getStringExtra("thread86").orEmpty()
        if(page=="thread"&&input.isNotBlank()){
            val h=Cloud84.handle(input)
            if(h.isNotEmpty()&&h!=owner){
                thread(listOf(owner,h))
                val action=i.getIntExtra("widget90",2)
                i.removeExtra("widget90")
                if((action==3||action==5)&&!protected93(room))root.post{
                    if(!isFinishing&&!isDestroyed&&page=="thread"&&peer()==h){
                        if(action==3)share.pick("*/*") else share.record()
                    }
                }
            } else {
                page="home";draw()
                Mail86.async{val row=Mail86.list(input,1).firstOrNull();Mail86.ui{if(!isDestroyed&&row!=null)thread(row.members86(),row.str("title"),input)}}
            }
        }else draw()
    }
    override fun onWindowFocusChanged(hasFocus:Boolean){
        super.onWindowFocusChanged(hasFocus)
        if(hasFocus&&active&&page=="thread")refresh()
    }
    override fun onResume(){
        super.onResume();active=true
        if(!privateSession93&&protected93(room)){locked92=true;root.visibility=View.INVISIBLE}
        if(locked92){unlock92();return};Mail86.roomOpen=room
        if(user.isNotEmpty()){snapshot=-1;main.removeCallbacks(pulse);main.post(pulse)}
    }
    override fun onPause(){
        remember91();active=false;Mail86.roomOpen="";main.removeCallbacks(pulse);share.stop();super.onPause()
    }
    override fun onDestroy(){copy92.clear();scan91.close();main.removeCallbacksAndMessages(null);share.stop();super.onDestroy()}
    private var scroll87:Int?=null
    override fun onConfigurationChanged(c:Configuration){
        val pos=editor?.selectionStart?:0;val end=editor?.selectionEnd?:0;val focus=editor?.hasFocus()==true
        val old=scroll
        if(page=="thread"&&old!=null&&old.canScrollVertically(1))scroll87=old.scrollY
        super.onConfigurationChanged(c)
        if(user.isBlank()||Cloud84.privateHost(this))return
        draft=editor?.text?.toString().orEmpty()
        draw()
        editor?.let{e->e.setSelection(pos.coerceIn(0,e.length()),end.coerceIn(0,e.length()));if(focus)e.requestFocus()}
    }
    override fun onActivityResult(req:Int,result:Int,data:Intent?){super.onActivityResult(req,result,data)
        if(locked92){deferred92={receiveResult92(req,result,data)};return}
        receiveResult92(req,result,data)
    }
    private fun receiveResult92(req:Int,result:Int,data:Intent?){
        if(req==9304){if(result==RESULT_OK)copy92.received(data?.data,true);return}
        if(req==8602&&result!=RESULT_OK){share.cancelSave11();return};if(req==9204){if(result==RESULT_OK)copy92.received(data?.data);return};if(req in 9101..9102){scan91.result(req,result==RESULT_OK,data?.data);return};if(result==RESULT_OK){if(req in 8701..8703)data?.data?.let{archive87.result(req,it)}else share.result(req,data)}}
    override fun onRequestPermissionsResult(req:Int,p:Array<out String>,grants:IntArray){
        super.onRequestPermissionsResult(req,p,grants);if(req==9103){scan91.permission(grants.firstOrNull()==0);return};share.permission(req,grants.firstOrNull()==0)
    }
    @Deprecated("Android bridge") override fun onBackPressed(){back86()}
    private fun back86(){remember91();if(page=="home")finish()else{if(privateSession93){privateSession93=false;listFilter91="All"};page="home";room="";peers=emptyList();draft="";reply="";source91="";draw()}}
    private fun go(dest:String){startActivity(DeskWidget86.launch(this,dest))}
    private fun note(s:String){Toast.makeText(this,s,Toast.LENGTH_SHORT).show()}
    private fun icon(name:String,label:String,block:()->Unit)=Icon76(this,name,sky76).apply{contentDescription=label;tap76(block)}
    private fun line(s:String,n:Int=15,col:Int=ice76)=type76(s,n,col).apply{maxLines=5;pad76(5,3)}
    private fun caption(s:String)=type76(s,11,sky76,true).apply{letterSpacing=.11f;pad76(6,9)}
    private fun primary(s:String,fn:()->Unit)=btn76(s,fn).apply{background=shape76(mint76,0,26);setTextColor(night76)}
    private fun pair(box:LinearLayout,a:View,b:View){
        val r=row76();r.add76(a,0,47,1f,3);r.add76(b,0,47,1f,3);box.add76(r)
    }
    private fun card()=row76(true).apply{background=shape76(slate76,line76,18);pad76(12,10)}
    private fun title(s:String)=type76(s,25,ice76,true).apply{letterSpacing=-.025f}
    private fun bar(label:String){
        val b=row76()
        if(Island89.on(this)){b.background=Island89.header(this);b.pad76(8,2)}
        if(page!="home")b.add76(icon("back","Back"){back86()},40,42)
        b.add76(title(label).apply{
            if(Island89.on(context)){
                tag="island89";contentDescription=label+". Open Dynamic Island"
                text="  "+label;tap76{Island89.open(this@Chat86Activity,label)}
            }
            if(Build.VERSION.SDK_INT>=26)setAutoSizeTextTypeUniformWithConfiguration(14,25,1,2)
            else textSize=if(label.length>11)18f else 22f
        },0,52,1f)
        b.add76(help87(if(page=="home")"Connect" else page),48,48,0f,2)
        if(page=="home"||page=="log")b.add76(icon("find","Find DU number or username"){address()},39,42)
        b.add76(icon("choice","Phone tools"){page="tools";draw()},40,42)
        root.add76(b)
    }
    private fun pane(parent:LinearLayout,weight:Float=1f):LinearLayout{
        val body=row76(true)
        val frame=ScrollView(this).apply{isFillViewport=false;addView(body);isVerticalScrollBarEnabled=false}
        if(parent.orientation==LinearLayout.HORIZONTAL)parent.add76(frame,0,-1,weight,3)else parent.add76(frame,-1,0,weight)
        return body
    }
    private fun draw(){
        meterRefresh87=null;epoch++;root.removeAllViews();directory=null;timeline=null;scroll=null;editor=null;mediaPane=null;status=null;signal=null
        if(page!="thread"){room="";peers=emptyList()}
        Mail86.roomOpen=if(active)room else ""
        when(page){
            "log"->calls()
            "network"->network87()
            "files"->transfers87()
            "move"->move87()
            "tools"->tools()
            "thread"->conversation()
            else->home()
        }
        snapshot=-1;refresh()
        Finish09.finish(root)
        if(active){main.removeCallbacks(pulse);main.post(pulse)}
    }
    private fun home(){
        page="home"
        bar("Connect")
        val all=row76(!wide)
        root.add76(all,-1,0,1f)
        val body=pane(all,if(wide).48f else 1f)
        val hero=row76().apply{
            pad76(15,12)
            background=GradientDrawable().apply{setColor(0xff102b38.toInt())
                setStroke(dp76(1),0xff295c68.toInt());cornerRadius=dp76(23).toFloat()}
        }
        val text=row76(true)
        text.add76(type76("DU   /   MY NUMBER",11,mint76,true).apply{letterSpacing=.13f},h=20)
        text.add76(type76(Cloud84.number,23,ice76,true).apply{
            if(Build.VERSION.SDK_INT>=26)setAutoSizeTextTypeUniformWithConfiguration(13,23,1,2)
        },h=39)
        signal=type76("",12,hint76);updateSignal();text.add76(signal!!,h=21)
        hero.add76(text,0,-2,1f)
        hero.add76(ConversationArt86(this),if(wide)108 else 90,85)
        hero.tap76{go("calls")};body.add76(hero,m=3)
        val nav=row76()
        for((k,n) in listOf("call" to "DU calls","dial" to "Keypad","recent" to "DU log","people" to "People")){
            val tile=row76(true).apply{background=shape76(slate76,line76,16);pad76(2,8);tap76{
                when(k){"call"->go("calls");"dial"->go("keypad");"recent"->{page="log";draw()};else->people()}
            }}
            tile.add76(Icon76(this,k,if(k=="call")mint76 else sky76),30,29)
            tile.add76(type76(n,12,ice76,true).apply{gravity=Gravity.CENTER},h=24)
            nav.add76(tile,0,71,1f,3)
        }
        body.add76(nav,m=1)
        pair(body,btn76("Managed groups"){groups92.open()},btn76("Privacy and speed"){controls92()})
        pair(body,btn76("Call check"){Check88.open(this)},btn76("Phone tools"){open87("tools")})
        pair(body,primary("New message"){address()}.apply{tag="new86"},btn76("New group"){group()})
        link87(body,"files","Transfer centre","Progress, pause and resume"){open87("files")}
        link87(body,"network","Connection lab",Pulse87.route(this)+"   /   "+Pulse87.readiness(this)){open87("network")}
        val services=card()
        val line=row76()
        line.add76(type76("Media & files",16,ice76,true).apply{mark82("files",sky76,20)},0,39,1f)
        line.add76(btn76("Open"){storage()},86,43)
        services.add76(line);services.add76(type76("Originals   •   Downloads   •   Storage",12,hint76),h=25)
        body.add76(services,m=3)
        pair(body,btn76("Meetings"){go("meetings")},btn76("Add widget"){DeskWidget86.pin(this)})
        val right=if(wide)pane(all,.52f)else body
        val row=row76()
        row.add76(type76("Chats",22,ice76,true),0,48,1f)
        status=type76(Mail86.state,12,mint76).apply{gravity=Gravity.END or Gravity.CENTER_VERTICAL;tap76{Mail86.kick()}}
        row.add76(status!!,0,43,1.6f)
        right.add76(row,m=5)
        pair(right,btn76("View · "+listFilter91){
            val filters=listOf("All","New","Groups","Pinned","Archived","Queued","Locked")
            pick76("Chats on this phone",filters){i->
                if(filters[i]=="Locked")privateAccess93{listFilter91="Locked";draw()}
                else {privateSession93=false;listFilter91=filters[i];draw()}
            }
        },btn76(if(search91.isBlank())"Find chat" else "Clear search"){
            if(search91.isNotBlank()){search91="";draw()}
            else edit76("Find chat","","Name, DU number or latest text",80){search91=it.trim();draw()}
        })
        right.add76(line("Hold a chat to pin, archive or call",12,hint76),m=2)
        directory=row76(true);right.add76(directory!!)
        val shared=intent.getParcelableExtra<android.net.Uri>("media86")
        if(shared!=null)body.add76(line("Choose a chat to share this original. You will confirm before sending.",14,mint76))
    }
    private fun people(){
        val j=Cloud84.saved();val ids=j.keys().asSequence().filter{Cloud84.handle(it).isNotEmpty()&&it!=owner}.toList()
        pick76("DU people",listOf("New DU number or @name")+ids.map{it.duName86()+"   "+Cloud84.label(it)}){i->
            if(i==0)address()else thread(listOf(owner,ids[i-1]))
        }
    }
    private fun resolve(input:String,done:(String)->Unit){
        val h=Cloud84.handle(input)
        if(h==owner){note("Use another DU number");return}
        if(h.isNotBlank()){done(h);return}
        if(input.isBlank()){note("Enter a DU number or username");return}
        Cloud84.api("directory",JSONObject().put("nick",input.removePrefix("@")),{v->
            if(!isDestroyed&&v.str("h")!=owner)done(v.getString("h"))
        },::note)
    }
    private fun address(){edit76("New message","","Nine digits or @username",30){s->resolve(s){thread(listOf(owner,it))}}}
    private fun group(){
        edit76("Group name","","Site team",52){label->
            if(label.isNotBlank())edit76("Two to seven DU numbers","","Separate numbers with commas",110){raw->
                val ids=raw.split(",").map{Cloud84.handle(it)}.distinct().filter{it!=owner}
                if(ids.size !in 2..7||"" in ids)note("Enter two to seven different DU numbers")
                else thread((ids+owner).sorted(),label,UUID.randomUUID().toString())
            }
        }
    }
    internal fun thread(members:List<String>,label:String="",rid:String=peerRoom86(members)){
        require(owner in members&&members.size in 2..8)
        if(protected93(rid)&&!privateSession93){
            privateAccess93{thread(members,label,rid)}
            return
        }
        remember91()
        peers=members.sorted();room=rid;title86=label;page="thread"
        if(rid !in drafts91)loadDraft92(rid)?.let{drafts91[rid]=it}
        draft=drafts91[rid]?.first.orEmpty();reply=drafts91[rid]?.second.orEmpty();source91=drafts91[rid]?.third.orEmpty();messages=emptyList();limit=70
        draw()
        intent.getParcelableExtra<android.net.Uri>("media86")?.let{uri->intent.removeExtra("media86");share.confirm(uri)}
    }
    private fun peer()=peers.firstOrNull{it!=owner}.orEmpty()
    private fun conversation(){
        val top=row76().apply{if(Island89.on(context))background=Island89.header(context)}
        if(Glass93.on(this))top.setOnLongClickListener{Island89.open(this,"Conversation");true}
        top.add76(icon("back","Back to chats"){back86()},39,46)
        val who=row76(true)
        who.add76(type76(title86.ifBlank{peer().duName86()},18,ice76,true),h=28)
        status=type76(Mail86.state,12,mint76);who.add76(status!!,h=20)
        who.tap76{keys()}
        top.add76(who,0,-2,1f,3)
        fun call(video:Boolean){
            val contacts=peers.filter{it!=owner}
            if(contacts.size==1)startActivity(address86(this,contacts[0],video))
            else pick76("Call a participant",contacts.map{it.duName86()}){startActivity(address86(this,contacts[it],video))}
        }
        top.add76(help87("Chat"),43,44)
        top.add76(icon("call","Voice call"){call(false)},37,44)
        top.add76(btn76("Video"){call(true)}.apply{textSize=12f},62,41,0f,2)
        top.add76(icon("more","Conversation options"){options()},36,44)
        root.add76(top)
        val mainPanel=row76()
        root.add76(mainPanel,-1,0,1f)
        val dialog=row76(true)
        mainPanel.add76(dialog,0,-1,if(wide).58f else 1f)
        val context92=destination91()
        val shield=line(if(peers.size>2)"Group · "+peers.size+" members  /  Compare keys" else "End-to-end encrypted   •   Compare keys",12,hint76)
        shield.mark82("minutes",mint76,16);shield.tap76{keys()};dialog.add76(shield,h=37)
        if(peers.size==2){
            val label=peer()
            Cloud84.find(label,{v->
                if(!isDestroyed && destination91()==context92){
                    val state=v.optString("presence92","Hidden")
                    val time=v.optLong("last92")
                    if(state!="Hidden")shield.text=(if(time>0)"Last active "+longTime86(time) else state)+" · Compare keys"
                }
            },{})
        }
        scroll=ScrollView(this).apply{isFillViewport=true}
        timeline=row76(true);scroll!!.addView(timeline);dialog.add76(scroll!!,-1,0,1f)
        if(reply.isNotBlank())dialog.add76(btn76("Reply   /   "+reply.take(38)+"   ×"){reply="";source91="";draw()},h=43)
        val row=row76()
        val glassComposer=Glass93.on(this)
        if(glassComposer){row.background=Glass93.panel(this,26);row.pad76(3,4);row.gravity=Gravity.CENTER_VERTICAL}
        row.add76(icon("plus","Attach or record"){attach()},if(glassComposer)48 else 40,50)
        val input=EditText(this).apply{
            tag="draft86";hint="Message";setTextColor(ice76);setHintTextColor(hint76);setText(draft);textSize=16f
            setSelection(text.length);maxLines=4;minHeight=dp76(47)
            background=shape76(slate76,line76,19);pad76(13,9)
            if(glassComposer){
                background=Glass93.panel(context,18)
                setTextColor(Glass93.ink(context).text)
                setHintTextColor(Glass93.ink(context).accent)
                contentDescription="Message, up to 3500 characters"
                minHeight=dp76(48)
            }
            filters=arrayOf(InputFilter.LengthFilter(3500))
            addTextChangedListener(object:TextWatcher{
                override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){}
                override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){}
                override fun afterTextChanged(s:Editable?){draft=s.toString();if(draft.isNotBlank()&&peers.size>1)Mail86.typing(peers,room)}
            })
        }
        editor=input;row.add76(input,0,-2,1f,2)
        row.add76(primary("Send"){
            val s=input.text.toString().trim()
            if(s.isNotBlank()){
                drafts91.remove(room);hub.edit().remove("draft92.$owner.$room").apply()
                Mail86.send(compose86(peers,title86,room).put("text",s).put("reply",reply).put("replyId",source91).put("rich92",true))
                input.setText("");if(reply.isNotBlank()){reply="";source91="";draw()}
            }
        }.apply{tag="send86"
            if(glassComposer){background=Glass93.action(context,primary=true);contentDescription="Send message"}
        },if(glassComposer)76 else 65,if(glassComposer)52 else 47,0f,3)
        dialog.add76(row)
        if(wide){
            val side=pane(mainPanel,.42f)
            side.add76(caption("CONVERSATION"))
            pair(side,btn76("Files"){share.pick("*/*")},btn76("Voice note"){share.record()})
            side.add76(caption("SHARED MEDIA"))
            mediaPane=row76(true);side.add76(mediaPane!!)
        }
    }
    private fun keys(){
        val savedRoom=room
        Mail86.keyList(peers){value,code,changed,trust->
            if(room!=savedRoom||isDestroyed||isFinishing)return@keyList
            val pad=row76(true).apply{pad76(16,10);background=shape76(night76,line76,14)}
            val d=AlertDialog.Builder(this).setTitle(if(changed)"Device identity changed" else "Compare devices")
                .setView(ScrollView(this).apply{addView(pad)}).setNegativeButton("Close",null).create()
            d.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            if(changed)pad.add76(line("Recheck every phone with this person before approving the new keys.",15,warm76))
            if(code.isNotEmpty()){
                pad.add76(line("Open Compare keys on both phones. One person scans the other screen. Check linked devices too.",14,ice76))
                val n=520
                val bits=com.google.zxing.qrcode.QRCodeWriter().encode(code,com.google.zxing.BarcodeFormat.QR_CODE,n,n)
                val img=Bitmap.createBitmap(IntArray(n*n){if(bits[it%n,it/n])Color.BLACK else Color.WHITE},n,n,Bitmap.Config.ARGB_8888)
                pad.add76(ImageView(this).apply{setImageBitmap(img);contentDescription="Conversation device comparison QR"},202,202,0f,5)
                pad.add76(btn76("Scan the other phone"){
                    scan76(false){b->
                        if(room!=savedRoom||!d.isShowing)return@scan76
                        if(code!=b.rawValue){info76("Different device lists","Check the conversation, then reopen Compare keys on both phones. No approval was saved.");return@scan76}
                        confirm("The device lists match. Do you recognise every device shown on both phones?"){
                            if(room==savedRoom&&d.isShowing){trust();d.dismiss();note("Device list approved")}
                        }
                    }
                },h=48)
            }
            pad.add76(line("Compare every fingerprint in person or on a trusted channel.",13,hint76))
            pad.add76(line(value,13,ice76).apply{maxLines=150;typeface=Typeface.MONOSPACE})
            pad.add76(btn76("Approve after manual comparison"){
                confirm("Have you checked all fingerprints and recognised every linked device?"){
                    if(room==savedRoom&&d.isShowing){trust();d.dismiss();note("Device list approved")}
                }
            },h=54)
            d.show()
        }
    }
    private fun options(){
        pick76("Conversation",listOf("Photos, voice notes and files","Pinned messages","Compare device keys","Save a DU contact","Participants","Search messages","Retry pending transfers","Shared links","Voice notes","Messages by member","Start another group","Format text","Schedule message","View scheduled messages","Managed groups")){i->
            when(i){
                0->gallery()
                1->history91("Pinned messages"){it.optBoolean("pinned")}
                2->keys()
                3->edit76("Save "+Cloud84.label(peer()),"","Name",52){if(it.isNotBlank()){Cloud84.save(peer(),it);draw()}}
                4->info76("Participants",peers.joinToString("\n"){Cloud84.label(it)})
                5->edit76("Search this chat","","Text or file name",60){term->
                    val id=room;Mail86.async{val hits=Mail86.list(id,10000).filter{!it.optBoolean("deleted") && (it.str("text").contains(term,true)||it.str("from").duName86().contains(term,true)||it.str("mime").contains(term,true)||it.str("reply").contains(term,true))}
                        Mail86.ui{if(room==id&&!isDestroyed)showList("Search",hits)}}}
                6->Mail86.kick()
                7->history91("Shared links"){it.str("text").contains("https://",true)}
                8->history91("Voice notes"){it.str("mime").startsWith("audio/")}
                9->pick76("Messages by member",peers.map{it.duName86()+"   "+Cloud84.label(it)}){index->
                    val target=peers[index]
                    history91("From "+target.duName86()){it.str("from")==target}
                }
                10->group()
                11->format92()
                12->schedule92()
                13->scheduled92()
                14->groups92.open()

            }
        }
    }
    private fun refresh(){
        snapshot=Mail86.revision.get()
        if(page=="files"&&meterRefresh87!=null){draw();return}
        if(page!="thread"&&page!="home")return
        val id=room;val rev=epoch;val n=limit
        Mail86.async{
            val rows=Mail86.list(id,n)
            Mail86.ui{
                if(rev!=epoch||isDestroyed||user!=owner)return@ui
                if(id.isBlank()){renderList(rows);directory?.let{Finish09.finish(it)}}else renderMessages(rows)
            }
        }
    }
    private fun renderList(rows:List<JSONObject>){
        val dest=directory?:return
        dest.removeAllViews()
        val visible=rows.filter{v->
            if(protected93(v.str("room")))return@filter privateSession93&&listFilter91=="Locked"
            if(listFilter91=="Locked")return@filter false
            val archive=flagged91(v,"archive")
            (archive==(listFilter91=="Archived")) && when(listFilter91){
                "New" -> !v.optBoolean("seen") && v.str("from")!=owner
                "Groups" -> v.members86().size>2
                "Pinned" -> flagged91(v,"pin")
                "Queued" -> v.optBoolean("queued")
                else -> true
            } && (search91.isBlank() || v.str("title").contains(search91,true) ||
                v.str("text").contains(search91,true) || v.members86().any{it!=owner &&
                (it.duName86().contains(search91,true)||Cloud84.label(it).contains(search91))})
        }.sortedByDescending{flagged91(it,"pin")}
        if(visible.isEmpty())dest.add76(line(if(rows.isEmpty())"Start a chat with a DU number or @username." else "No chats in this view. Check the filter and search.",14,hint76),m=4)
        for(v in visible){
            val other=v.members86().firstOrNull{it!=owner}?:continue
            val row=row76().apply{background=shape76(slate76,line76,18);pad76(11,8)}
            row.add76(Icon76(this,if(v.members86().size>2)"people" else "signal",mint76),33,35)
            val main=row76(true)
            main.add76(type76((if(flagged91(v,"pin"))"★  " else "")+v.str("title").ifBlank{other.duName86()},16,ice76,true),h=24)
            val saved=drafts91[v.str("room")]?.first
            if(v.members86().size==2)presence92[other]?.takeIf{it!="Hidden"}?.let{main.add76(type76(it,12,mint76),h=20)}
            main.add76(type76(if(saved.isNullOrBlank())v.str("text") else "Draft · "+saved,14,hint76),h=24)
            row.add76(main,0,-2,1f,6)
            row.add76(type76(if(v.optBoolean("queued"))"Queued" else if(!v.optBoolean("seen")&&v.str("from")!=owner)"New" else DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(v.getLong("time"))),11,mint76),-2,35)
            row.tap76{thread(v.members86(),v.str("title"),v.str("room"))}
            row.setOnLongClickListener{
                val actions=mutableListOf(if(flagged91(v,"pin"))"Unpin" else "Pin",if(flagged91(v,"archive"))"Restore" else "Archive")
                if(v.members86().size==2)actions.addAll(listOf("DU voice","DU video","Send document","Voice message","Write email"))
                actions.add(if(protected93(v.str("room")))"Remove chat lock" else "Move to Locked")
                pick76("Chat on this phone",actions){i->
                    if(i==actions.lastIndex){move93(v);return@pick76}
                    if(i<2){
                        val key=mark91(v,if(i==0)"pin" else "archive")
                        chatPrefs91.edit().putBoolean(key,!chatPrefs91.getBoolean(key,false)).apply()
                        refresh()
                    }else when(i){
                        2,3->startActivity(address86(this,other,i==3))
                        4->{thread(listOf(owner,other));share.pick("*/*")}
                        5->{thread(listOf(owner,other));share.record()}
                        6->edit76("Write email",Pulse87.prefs(this).getString(DeskWidget86.key90(other)+".email","").orEmpty(),"Address",200){mail->
                            if(android.util.Patterns.EMAIL_ADDRESS.matcher(mail).matches()){
                                runCatching{startActivity(Intent(Intent.ACTION_SENDTO,android.net.Uri.fromParts("mailto",mail,null)))}.onFailure{note("No email app available")}
                            }else note("Check email address")
                        }
                    }
                }
                true
            }
            dest.add76(row,m=3)
        }
    }
    private fun renderMessages(rows:List<JSONObject>){
        val body=timeline?:return
        val bottom=scroll?.canScrollVertically(1)!=true
        val old=scroll?.scrollY?:0
        body.removeAllViews();messages=rows
        if(rows.size>=limit)body.add76(btn76("Load earlier messages"){limit+=70;refresh()})
        if(rows.isEmpty()){
            body.add76(ConversationArt86(this),135,116,0f,16)
            body.add76(line("Start the conversation",19).apply{gravity=Gravity.CENTER})
            body.add76(line("Use + for an original photo, video, document or voice note.",14,hint76).apply{gravity=Gravity.CENTER})
        }
        for(j in rows){
            val mine=j.str("from")==owner
            val row=row76()
            val bubble=row76(true).apply{background=if(Glass93.on(context)){
                val sw=Glass93.ink(context)
                val corner=dp76(20).toFloat()
                val tail=dp76(6).toFloat()
                Glass93.panel(context,20,sw.accent,mine).apply{
                    if(Glass93.get(context,"round")==0)
                        cornerRadii=floatArrayOf(corner,corner,corner,corner,if(mine)tail else corner,if(mine)tail else corner,if(mine)corner else tail,if(mine)corner else tail)
                }
            }else shape76(if(mine)0xff10413f.toInt()else slate76,if(mine)0xff205953.toInt()else line76,16);pad76(11,8)}
            if(mine)row.add76(Space(this),0,1,.14f)
            if(!mine&&peers.size>2)bubble.add76(type76(j.str("from").duName86(),12,sky76,true),h=22)
            if(j.str("reply").isNotBlank())bubble.add76(line("↳  "+j.str("reply"),13,sky76).apply{
                if(j.str("replyId").isNotBlank())tap76{original91(j)}
            })
            if(j.optBoolean("forward"))bubble.add76(line("Forwarded",11,hint76))
            val file=j.str("kind")=="file"&&!j.optBoolean("deleted")
            val text=line(j.str("text"),16).apply{maxLines=if(file)4 else Int.MAX_VALUE;tag="body86"}
            if(!file&&!j.optBoolean("deleted") && j.optBoolean("rich92"))text.text=formatted92(j.str("text"))
            if(file)text.mark82("files",mint76)
            bubble.add76(text)
            if(file)bubble.add76(line(share.describe(j),12,mint76))
            val reactions=peers.map{j.str("emoji."+it)}.filter{it.isNotBlank()}.joinToString("  ")
            if(j.has("choices91")&&!j.optBoolean("deleted"))bubble.add76(line("Tap for voting and results",13,mint76))
            else if(reactions.isNotEmpty()&&!j.optBoolean("deleted"))bubble.add76(line(reactions,15,mint76))
            val acks=peers.filter{it!=owner}.map{j.str("ack."+it)}
            val receipt=when{
                !mine->""
                j.optBoolean("queued")->"  •  Queued"
                acks.all{it=="read"}->"  •  Read"
                acks.all{it.isNotBlank()}->"  •  Delivered"
                else->"  •  Sent"
            }
            val state=listOfNotNull(if(j.optBoolean("pinned"))"Pinned" else null,if(j.optBoolean("edited"))"Edited" else null,longTime86(j.getLong("time"))).joinToString(" · ")
            bubble.add76(line(state+receipt,11,if(mine)mint76 else hint76))
            Finish09.finish(bubble)
            bubble.tap76{if(file)share.preview(j)else actions(j)}
            bubble.setOnLongClickListener{actions(j);true}
            if(!j.optBoolean("deleted")){
                var x=0f;var y=0f;var swipe=false;var held=false
                bubble.setOnLongClickListener{held=true;actions(j);true}
                bubble.setOnTouchListener{v,e->
                    when(e.actionMasked){
                        MotionEvent.ACTION_DOWN->{x=e.rawX;y=e.rawY;swipe=false;held=false}
                        MotionEvent.ACTION_MOVE->if(!held && !swipe && Compose91.swipe(e.rawX-x,e.rawY-y,dp76(64))){
                            swipe=true;v.cancelLongPress();v.isPressed=false
                        }
                        MotionEvent.ACTION_UP->if(swipe){quote91(j);return@setOnTouchListener true}
                    }
                    false
                }
            }
            row.add76(bubble,0,-2,.86f,4)
            if(!mine)row.add76(Space(this),0,1,.14f)
            body.add76(row)
        }
        mediaPane?.let{box->
            box.removeAllViews()
            val all=rows.filter{it.str("kind")=="file"&&!it.optBoolean("deleted")}
            if(all.isEmpty())box.add76(line("Shared files will appear here.",14,hint76))
            all.asReversed().forEach{v->box.add76(btn76(v.str("text")){share.preview(v)}.apply{mark82("files",sky76)},m=3)}
        }
        val restore=scroll87;scroll87=null
        scroll?.post{if(restore!=null)scroll?.scrollTo(0,restore)else if(bottom)scroll?.fullScroll(View.FOCUS_DOWN)else scroll?.scrollTo(0,old)}
        if(active&&hasWindowFocus())Mail86.seen(rows)
    }
    private fun history91(name:String,include:(JSONObject)->Boolean){
        val savedRoom=room
        val account=owner
        Mail86.async{
            val hits=Mail86.list(savedRoom,10000).filter{!it.optBoolean("deleted") && include(it)}.asReversed()
            Mail86.ui{if(!isDestroyed && room==savedRoom && owner==account)showList(name,hits)}
        }
    }
    private fun showList(title:String,rows:List<JSONObject>){
        if(rows.isEmpty()){note("No matching messages");return}
        pick76(title,rows.map{it.str("from").duName86()+" · "+longTime86(it.optLong("time"))+"\n"+it.str("text").take(70)}){i->val j=rows[i];if(j.str("kind")=="file"&&!j.optBoolean("deleted"))share.preview(j)else actions(j)}
    }
    private fun quote91(j:JSONObject){
        if(j.optBoolean("deleted")||room!=j.str("room"))return
        source91=j.str("id")
        reply=j.str("text").take(150)
        draw();editor?.requestFocus()
    }
    private fun original91(j:JSONObject){
        val id=j.str("replyId")
        val target=destination91()
        Mail86.async{
            val original=Mail86.quoted91(j.str("room"),id)
            Mail86.ui{
                if(!isDestroyed && !isFinishing && target==destination91()){
                    if(original==null)note("Original message unavailable")
                    else info76(original.str("from").duName86()+" · "+longTime86(original.optLong("time")),original.str("text"))
                }
            }
        }
    }
    private fun poll91(){
        val target=destination91()
        edit76("Poll · separate choices with |","","When? | Today | Tomorrow",850){raw->
            val fields=Compose91.options(raw)
            if(fields.isEmpty())note("Enter a question and 2 to 6 different choices, up to 120 characters each")
            else{
                val text="DU poll · "+fields.first()+"\n"+fields.drop(1).mapIndexed{i,s->"${i+1}. $s"}.joinToString("\n")
                confirm(text+"\n\nOne public vote each. Votes replace reactions."){
                    if(target==destination91()&&target.isNotEmpty())Mail86.send(compose86(peers,title86,room)
                        .put("text",text).put("choices91",JSONArray(fields.drop(1))))
                }
            }
        }
    }
    private fun actions(j:JSONObject){
        if(j.optBoolean("deleted"))return
        val opts=linkedMapOf<String,()->Unit>()
        val mine=j.str("from")==owner
        opts["Read full message"]={info76(j.str("from").duName86(),j.str("text"))}
        opts["Reply"]={quote91(j)}
        opts["Forward"]={edit76("Forward to","","DU number or @name",28){s->resolve(s){target->
            val f=compose86(listOf(owner,target)).put("text",j.str("text")).put("forward",true)
            confirm("Forward to "+Cloud84.label(target)+"?"){
                if(j.str("kind")=="file")Mail86.fetch(j){file->Mail86.send(f.put("kind","file").put("mime",j.str("mime")),file)}
                else Mail86.send(f)
            }
        }}}
        opts["React"]={val marks=listOf("👍","❤️","😂","👏","✅","🙏","🔥","🎉","😮","😢","💡","👀","🤝","❓","Remove reaction");pick76("Reaction",marks){Mail86.change(j,"react",if(it==marks.lastIndex)"" else marks[it])}}
        val choices=j.optJSONArray("choices91")
        if(choices!=null && choices.length() in 2..6){
            opts.remove("React")
            val labels=(1..choices.length()).map{n->
                val voters=peers.filter{j.str("emoji."+it)==n.toString()}.map{it.duName86()}
                "$n. "+choices.optString(n-1).take(120)+" · "+voters.size+" votes\n"+voters.joinToString()
            }
            opts["Vote and view results"]={pick76("Public votes",labels+"Withdraw vote"){n->
                if(destination91().isNotEmpty()&&room==j.str("room"))Mail86.change(j,"react",if(n==labels.size)"" else (n+1).toString())
            }}
        }
        opts[if(j.optBoolean("pinned"))"Unpin" else "Pin"]={Mail86.change(j,"pin",if(j.optBoolean("pinned"))"off" else "on")}
        if(mine&&j.str("kind")=="text"&&choices==null)opts["Edit"]={edit76("Edit message",j.str("text"),"",3500){if(it.isNotBlank())Mail86.change(j,"edit",it)}}
        if(mine)opts["Delete for everyone"]={confirm("Send a deletion request? Saved copies and forwarded messages will remain."){Mail86.change(j,"delete")}}
        if(mine)opts["Delivery"]={info76("Delivery",peers.filter{it!=owner}.joinToString("\n"){it.duName86()+"   "+j.str("ack."+it).ifEmpty{if(j.optBoolean("queued"))"queued" else "sent"}})}
        pick76("Message",opts.keys.toList()){opts.values.toList()[it]()}
    }
    private fun confirm(s:String,fn:()->Unit){AlertDialog.Builder(this).setMessage(s).setPositiveButton("Continue"){_,_->fn()}.setNegativeButton("Cancel",null).show()}
    private fun attach(){
        pick76("Share with this chat",listOf("Photo or video · original","Document or other file","Voice note","DU contact","Approximate location","Media gallery","Compare keys","Scan pages to PDF","Photo · smaller copy","Create a poll","Video · make smaller MP4","4K video · automatic Full HD copy")){i->
            when(i){
                0->share.pick("media")
                1->share.pick("*/*")
                2->share.record()
                3->{
                    val all=Cloud84.saved().keys().asSequence().filter{it==Cloud84.handle(it)}.toList()
                    pick76("Choose a DU contact",all.map{it.duName86()}){n->
                        val contact=all[n].duName86()+"  ·  "+Cloud84.label(all[n])
                        confirm("Share "+contact+"?"){sendText(contact)}
                    }
                }
                4->share.location()
                5->gallery()
                6->keys()
                7->scan91.begin(true)
                8->scan91.begin(false)
                9->poll91()
                10->copy92.pick()
                11->copy92.pick4k()
            }
        }
    }
    internal fun sendText(s:String){
        if(page=="thread"&&peers.size>1)Mail86.send(compose86(peers,title86,room).put("text",s.take(3500)))
    }
    private fun sendFile(j:JSONObject,file:File){
        if(page!="thread"||peers.size<2){note("Open a chat to send an attachment");return}
        val d=compose86(peers,title86,room,"file").put("text",j.str("text")).put("mime",j.str("mime"))
        Mail86.send(d,file)
    }
    private fun gallery(){
        val id=room
        Mail86.async{val rows=Mail86.files().filter{it.str("room")==id}
            Mail86.ui{if(!isDestroyed&&room==id)showList("Media and files",rows)}}
    }
    private fun storage(){
        Mail86.async{
            val rows=Mail86.files().filter{!protected93(it.str("room"))&&!it.optBoolean("queued")}
            val local=rows.filter{Mail86.local(it).exists()}
            val bytes=local.sumOf{Mail86.local(it).length()}
            Mail86.ui{
                if(isDestroyed)return@ui
                pick76("On this phone   ·   "+android.text.format.Formatter.formatFileSize(this,bytes),
                    listOf("Received and sent files","Downloaded on this phone","Remove downloaded copies","Retry pending transfers")){i->
                    when(i){
                        0->showList("Media and files",rows)
                        1->showList("Saved locally",local)
                        2->confirm("Remove downloaded copies from this app? Files older than 30 days may be unavailable."){
                            local.filter{it.str("from")!=owner}.forEach{Mail86.local(it).delete()};note("Downloaded copies removed")
                        }
                        3->Mail86.kick()
                    }
                }
            }
        }
    }
    private var filter="All"
    private var query=""
    private val archive87 by lazy{Archive87(this)}
    internal var size87=2
    internal fun preview87(n:Int){size87=n;draw()}
    private var older87=0
    private var date87=0
    private val expanded87=mutableSetOf<String>()
    private fun banner87(body:LinearLayout,kind:String,eyebrow:String,heading:String,summary:String){
        val row=row76().apply{pad76(12,9);background=shape76(0xff0c2634.toInt(),0xff295568.toInt(),20)}
        val text=row76(true)
        text.add76(type76(eyebrow,11,mint76,true).apply{letterSpacing=.11f},h=20)
        text.add76(type76(heading,21,ice76,true).apply{maxLines=2},h=-2)
        text.add76(line(summary,13,hint76).apply{pad76(0,5)})
        row.add76(text,0,-2,1f,5)
        row.add76(GuideArt87(this,kind),81,83)
        body.add76(row,m=3)
    }
    private fun link87(body:LinearLayout,icon:String,name:String,detail:String,go:()->Unit){
        val r=row76().apply{pad76(10,6);background=shape76(slate76,line76,16);tap76(go)}
        r.add76(GuideArt87(this,icon),48,49)
        val col=row76(true)
        col.add76(type76(name,16,ice76,true),h=24)
        col.add76(line(detail,12,hint76).apply{pad76(0,2);maxLines=2})
        r.add76(col,0,-2,1f,7)
        r.add76(type76("›",25,mint76),16,36)
        body.add76(r,m=3)
    }
    private fun open87(dest:String){page=dest;draw()}
    private fun network87(){
        bar("Connection lab")
        val b=pane(root)
        banner87(b,"network","DU CLOUD   /   5.5",Pulse87.route(this),Pulse87.readiness(this))
        val check=card()
        check.add76(type76("Incoming calls",17,ice76,true),h=32)
        check.add76(line("Last successful mailbox check\n"+Pulse87.last(this),14,hint76))
        check.add76(line("Dedicated relays   ·   "+Relay85.relayCount+" configured\nAndroid push   ·   "+when{
            Relay85.push->"registered";Relay85.wakeReady->"available, check alerts";else->"inactive"
        },14,sky76))
        b.add76(check,m=3)
        b.add76(btn76("Check microphone, camera and alerts"){Check88.open(this)}.apply{mark82("test",mint76)},h=48,m=2)
        pair(b,primary("Check again"){
            Relay85.refresh(this,true);Cloud84.speed()
            note("Checking the DU service")
            main.postDelayed({if(page=="network"&&!isDestroyed)draw()},2400)
        },btn76("Incoming alerts"){go("calls")})
        pair(b,btn76("Notifications"){
            val i=if(Build.VERSION.SDK_INT>=26)Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,packageName)
                else Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+packageName))
            runCatching{startActivity(i)}.onFailure{note("Open Android notification settings")}
        },btn76("Ring guide"){Coach87.open(this,"Incoming alerts")})
        b.add76(caption("LOCKED PHONE TEST"))
        b.add76(btn76("Full-screen permission and alerts"){Check88.open(this)},h=50)
        b.add76(line("Check for Call push received, Alert posted and Call screen focused. Focus confirms that Android opened the screen. Record whether you saw it and heard it.",14,sky76))
        b.add76(line("Leave alerts on and lock this phone. From a different network, call it after ten minutes and again overnight. A posted alert does not prove you heard the ring.",14,hint76))
        pair(b,btn76("Start test"){Pulse87.event(this,"Test started · "+Pulse87.route(this));draw()},btn76("Record result"){
            val results=listOf("Heard ring","No ring","Answered both ways","Audio interrupted","Recovered on data")
            pick76("What happened?",results){Pulse87.event(this,"Manual · "+results[it]);draw()}
        })
        val record=Pulse87.records(this)
        b.add76(line(record.ifBlank{"No test events on this phone yet."},13,ice76).apply{maxLines=50})
        b.add76(btn76("Clear test events"){confirm("Remove the test events on this phone?"){Pulse87.clear(this);draw()}},m=3)
    }
    private fun move87(){
        bar("Move account")
        val b=pane(root)
        banner87(b,"files","ENCRYPTED ARCHIVE",Cloud84.number,"Save your number and recovery key separately.")
        b.add76(caption("1    /    BEFORE YOU MOVE"))
        fun installed(n:Int)=runCatching{packageManager.getApplicationInfo("com.sentongoharuna.pulse.camera"+n,0)}.isSuccess
        if(installed(88))b.add76(line("Camera 88 detected  ·  Export an archive in 88. Save the recovery key separately before moving the number.",14,mint76))
        if(installed(87))b.add76(line("Camera 87 detected  ·  Use Move account in 87 to export chats, contacts, call history and selected settings.",14,mint76))
        if(installed(86))b.add76(line("Camera 86 detected  ·  No archive exporter",14,warm76))
        b.add76(line("Keep the old installation. In DU calls open Account and save your private recovery key. Finish sending any queued messages."))
        b.add76(line("Coming from Camera 86? Save your recovery key there and keep the app installed. Your number can move. Old local chats and settings stay in 86.",14,warm76))
        b.add76(caption("2    /    EXPORT ON YOUR FIRST PHONE"))
        b.add76(line("Save up to 10,000 messages, DU contacts, favourites, the latest 500 calls and selected settings. Save original media separately. Pending items, device approvals and sign-in keys stay on this phone.",14,hint76))
        b.add76(primary("Save encrypted archive"){
            if(Private93.any(this,owner))privateAccess93{
                confirm("Include locked chats in the encrypted backup? The destination phone will need new chat locks."){archive87.export()}
            }else archive87.export()
        },m=3)
        b.add76(caption("3    /    RESTORE ON THE NEW PHONE"))
        b.add76(line("Select Restore my DU number in Account. This revokes the old sign-in. Then unlock the archive with the separate archive key. Review the totals before merging.",14,hint76))
        pair(b,btn76("DU calls"){go("calls")},btn76("Open archive"){archive87.restore()})
        if(archive87.pending89()>0){
            b.add76(line("Interrupted encrypted copy  ·  "+archive87.pending89()/1024+" KiB saved. Open the same file to continue. Some providers restart from the beginning.",14,sky76))
            b.add76(btn76("Discard partial copy"){archive87.clear89();draw()},h=46)
        }
        b.add76(line("Check the new phone before removing anything. Archives support 10,000 entries and 18 MiB of uncompressed data.",13,hint76))
    }
    private var meterRefresh87:(()->Unit)?=null
    private var filter89=0
    private fun transfers87(){
        bar("Transfer centre")
        val b=pane(root)
        banner87(b,"files","ORIGINAL QUALITY","256 MiB per file","Transfers resume in 256 KiB parts. Cloud copies expire after 30 days.")
        val quota=line("Checking your allowance…",13,mint76)
        b.add76(quota,m=3)
        Mail86.quota87{quota.text=it}
        val only=Mail86.wifi88()
        b.add76(btn76("Wi-Fi only for files   ·   "+if(only)"On" else "Off"){
            Mail86.setWifi88(!only);draw()
        }.apply{tag="wifi88";mark82("options63",sky76)},h=48,m=2)
        pair(b,btn76("Storage"){storage()},btn76("Retry queue"){Mail86.kick();draw()})
        val categories=listOf("All files","Outgoing","Incoming","Paused","Priority")
        b.add76(btn76("Queue    /    "+categories[filter89]+"    ▾"){pick76("Filter transfers",categories){filter89=it;draw()}},h=47,m=2)
        b.add76(caption("FILES    /    PRIORITY FIRST"))
        val body=row76(true);b.add76(body)
        val rev=epoch
        Mail86.async{
            val files=Mail86.files().filterNot{protected93(it.str("room"))}.filter{j->when(filter89){
                1->j.str("from")==owner
                2->j.str("from")!=owner
                3->Mail86.paused87(j)
                4->Mail86.priority89(j)
                else->true
            }}.sortedByDescending{Mail86.priority89(it)}
            Mail86.ui{
                if(epoch!=rev||isDestroyed)return@ui
                val refreshers=mutableListOf<()->Unit>()
                if(files.isEmpty())body.add76(line("Open a chat and use + to attach a file. Uploads and downloads appear here.",14,hint76))
                for(j in files.take(60)){
                    val box=card()
                    val id=j.str("file");val f=Mail86.local(j)
                    val sent=j.str("from")==owner
                    val dir=if(sent)"Sent" else "Received"
                    val label=type76("",13,mint76,true)
                    box.add76(type76(j.str("text"),16,ice76,true),h=29)
                    box.add76(line((if(j.optBoolean("queued"))"Sending" else dir)+"   /   "+android.text.format.Formatter.formatFileSize(this,j.optLong("size"))+"   /   "+longTime86(j.optLong("time")),12,hint76))
                    val meter=ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal).apply{
                        max=100;progressTintList=android.content.res.ColorStateList.valueOf(mint76)
                    }
                    box.add76(meter,h=14);box.add76(label,h=29)
                    val row=row76();box.add76(row)
                    val star=btn76(if(Mail86.priority89(j))"★  Priority   ·   Return to normal" else "☆  Give priority"){Mail86.toggle89(j);draw()}
                    box.add76(star,h=44,m=2)
                    var last=""
                    val update:()->Unit={
                        val current=Mail86.meter87(j)
                        star.visibility=if(current.first<100||Mail86.priority89(j))View.VISIBLE else View.GONE
                        meter.progress=current.first;label.text=current.first.toString()+"%   ·   "+current.second
                        if(Glass93.on(this)){
                            meter.progressTintList=android.content.res.ColorStateList.valueOf(Glass93.ink(this).accent)
                            if(current.first<100)Mail86.rate93(j)?.let{label.append("  ·  "+it)}
                            meter.contentDescription=label.text
                        }
                        val mode=when{
                            current.first==100->"Open"
                            Mail86.paused87(j)->"Resume"
                            current.second=="Ready to download"&&!File(f.path+".part").exists()->"Download"
                            else->"Pause"
                        }
                        if(last!=mode){
                            last=mode;row.removeAllViews()
                            row.add76(btn76(mode){
                                if(mode=="Open")share.preview(j)
                                else{Mail86.transfer87(j,if(mode=="Pause")"pause" else "");draw()}
                            },0,43,1f,2)
                            if(mode=="Open"||mode=="Download")row.add76(btn76("Chat"){thread(j.members86(),j.str("title"),j.str("room"))},0,43,1f,2)
                            else row.add76(btn76("Cancel"){confirm("Cancel this transfer at the next part? A delivered copy stays with its recipient."){Mail86.transfer87(j,"cancel");draw()}},0,43,1f,2)
                        }
                    }
                    if(id.isNotEmpty()){refreshers.add(update);update();body.add76(box,m=3)}
                }
                meterRefresh87={refreshers.forEach{it()}}
                if(files.size>60)body.add76(btn76("Browse all files"){storage()})
            }
        }
    }
    private fun chooseFav87(){
        val saved=Cloud84.saved()
        val list=saved.keys().asSequence().filter{it!=owner}.toList().sortedBy{it.duName86()}
        if(list.isEmpty()){info76("Save a DU contact","Open a DU log entry, choose Save DU contact and give it a name. Return here to pick favourites.");return}
        val selected=Pulse87.fav(this).filter{it in list}.toMutableList()
        AlertDialog.Builder(this).setTitle("Choose up to three")
            .setMultiChoiceItems(list.map{it.duName86()}.toTypedArray(),BooleanArray(list.size){list[it] in selected}){dlg,i,on->
                if(!on)selected.remove(list[i])else if(selected.size<3)selected.add(list[i])else{
                    (dlg as AlertDialog).listView.setItemChecked(i,false);note("Choose up to three")
                }
            }.setNegativeButton("Cancel",null).setPositiveButton("Save"){_,_->Pulse87.saveFav(this,selected);draw()}.show()
    }
    private fun calls(){
        bar("DU call log")
        val body=pane(root)
        val log=Cloud84.history()
        val h=(0 until log.length()).map{log.getJSONObject(it)}
        val unseen=Pulse87.unseen(this)
        banner87(body,"log","CALL ACTIVITY",if(unseen>0)"$unseen new missed" else "Calls at a glance",
            h.size.toString()+" entries   /   "+(h.sumOf{it.optLong("seconds87")}/60)+" min   /   "+android.text.format.Formatter.formatFileSize(this,h.sumOf{it.optLong("bytes87").coerceAtLeast(0)}))
        if(unseen>0)body.add76(btn76("Mark missed calls as seen"){Pulse87.mark(this);draw()},m=3)
        val filters=row76()
        for(key in listOf("All","Missed","Outgoing","Video")){
            val b=btn76(key){filter=key;older87=0;draw()}.apply{textSize=12f;pad76(1)}
            if(filter==key){b.background=shape76(mint76,0,14);b.setTextColor(night76)}
            filters.add76(b,0,43,1f,2)
        }
        body.add76(filters)
        val dates=listOf("All dates","Last 24 hours","Last 7 days","Last 30 days")
        pair(body,btn76(if(query.isBlank())"Search log" else "Reset search"){
            if(query.isBlank())edit76("Search DU calls","","Name or DU number",65){query=it;draw()}else{query="";draw()}
        },btn76(dates[date87]){pick76("Filter by date",dates){date87=it;older87=0;draw()}})
        val since=if(date87==0)0L else System.currentTimeMillis()-listOf(0,1,7,30)[date87]*86400000L
        val selected=h.filter{
            val who=it.str("h")
            (filter=="All"||it.str("what")==filter||filter=="Video"&&it.optBoolean("video86")||filter=="Outgoing"&&it.str("what")=="Video")&&
            (who.duName86()+" "+Cloud84.label(who)).contains(query,true)&&it.optLong("when")>=since
        }
        pair(body,btn76("Export CSV"){archive87.csv(selected)},btn76("Phone log"){go("phone")})
        val date=DateFormat.getDateInstance(DateFormat.MEDIUM)
        val groups=selected.groupBy{date.format(Date(it.optLong("when")))+"/"+it.str("h")}
        var day=""
        if(selected.isEmpty())body.add76(line("No matching calls. Use DU calls to start your history.",15,hint76))
        for((k,group) in groups.entries.take(25+older87)){
            val stamp=date.format(Date(group.first().optLong("when")))
            if(day!=stamp){day=stamp;body.add76(caption(stamp.uppercase()))}
            val first=group.first()
            val name=first.str("h").duName86()
            if(group.size>1)body.add76(btn76(name+"    ·    "+group.size+" calls    "+if(k in expanded87)"−" else "+"){
                if(!expanded87.add(k))expanded87.remove(k);draw()
            },m=3)
            for(j in if(k in expanded87)group else group.take(1))entry87(body,j)
        }
        if(groups.size>25+older87)body.add76(btn76("Show older calls"){older87+=25;draw()})
        pair(body,btn76("DU calls"){go("calls")},btn76("Clear log"){confirm("Clear DU history on this device?"){Cloud84.clearHistory();draw()}})
    }
    private fun entry87(body:LinearLayout,j:JSONObject){

            val who=j.str("h");val mode=j.str("what")
            val col=if(mode=="Missed"||mode=="Declined")0xffffab9f.toInt()else mint76
            val r=row76().apply{background=shape76(slate76,line76,17);pad76(10,10)}
            r.add76(Icon76(this,"call",col),31,35)
            val lines=row76(true)
            lines.add76(type76(who.duName86(),17,ice76,true),h=25)
            lines.add76(type76(mode+(if(j.optBoolean("video86")&&mode!="Video")"  ·  Video" else "")+"    "+longTime86(j.getLong("when")),12,col),h=22)
            if(j.str("details").isNotBlank())lines.add76(line(j.str("details").trim(' ','·'),12,hint76))
            r.add76(lines,0,-2,1f,6)
            r.add76(Icon76(this,"more",sky76),31,40)
            r.tap76{
                pick76(Cloud84.label(who),listOf("DU voice call","DU video call","Message","Save DU contact","Remove this log entry","Schedule a callback","Send document")){i->
                    when(i){
                        0,1->startActivity(address86(this,who,i==1))
                        2->thread(listOf(owner,who))
                        3->edit76("Save DU number","","Contact name",52){Cloud84.save(who,it);draw()}
                        4->confirm("Remove this call from your local history?"){Cloud84.remove86(j.str("id"));draw()}
                        5->{
                            val start=System.currentTimeMillis()+3600000L
                            val calendar=android.provider.CalendarContract.Events.CONTENT_URI
                            val callback=Intent(Intent.ACTION_INSERT,calendar)
                                .putExtra(android.provider.CalendarContract.Events.TITLE,"DU callback · "+who.duName86())
                                .putExtra(android.provider.CalendarContract.EXTRA_EVENT_BEGIN_TIME,start)
                                .putExtra(android.provider.CalendarContract.EXTRA_EVENT_END_TIME,start+900000L)
                            runCatching{startActivity(callback)}.onFailure{note("Open a calendar app to schedule a callback")}
                        }
                        6->{thread(listOf(owner,who));share.pick("*/*")}
                    }
                }
            }
            body.add76(r,m=3)
    }
    private fun tools(){
        bar("Phone tools")
        val body=pane(root)
        val modes=row76()
        listOf("Compact","Standard","Expanded").forEachIndexed{i,name->
            modes.add76(btn76(name){size87=i;draw()}.apply{textSize=12f;if(size87==i){background=shape76(mint76,0,14);setTextColor(night76)}},0,43,1f,2)
        }
        body.add76(modes)
        val hasFav=Pulse87.fav(this).isNotEmpty()
        body.add76(DeskWidget86.render(this,size87).apply(this,body),h=listOf(if(hasFav)160 else 122,if(hasFav)249 else 209,264)[size87],m=3)
        val names=Pulse87.prefs(this).getBoolean("names",false)
        pair(body,btn76("Widget favourites"){chooseFav87()},btn76("Show names   ·   "+if(names)"On" else "Off"){
            Pulse87.prefs(this).edit().putBoolean("names",!names).apply()
            if(names)Pulse87.prefs(this).edit().remove(owner+".details90").apply()
            DeskWidget86.load90(this);draw()
        })
        if(names){
            val details=DeskWidget86.details90(this)
            body.add76(btn76("Photos and activity  ·  "+if(details)"On" else "Off"){
                Pulse87.prefs(this).edit().putBoolean(owner+".details90",!details).apply()
                DeskWidget86.load90(this);draw()
            },m=3)
            if(details){
                body.add76(line("Refresh to show profile photos, status at the time checked and unread counts from the latest 100 direct messages on Home.",12,hint76))
                body.add76(btn76("Refresh Home screen contacts"){DeskWidget86.load90(this)},m=3)
            }
        }
        body.add76(primary("Add DU Phone to Home screen"){DeskWidget86.pin(this)},m=3)
        body.add76(line("Tap a favourite on Home to use its action. Voice calls start immediately. Choose an action below.",12,hint76))
        Pulse87.fav(this).forEach{h->
            val actions=DeskWidget86.actions90
            body.add76(btn76(h.duName86()+"   ·   "+actions[DeskWidget86.mode90(this,h)]){
                pick76("Home screen action",actions){mode->
                    val key=DeskWidget86.key90(h)
                    fun save(address:String?){
                        Pulse87.prefs(this).edit().putInt(key,mode).putString(key+".email",address).apply()
                        DeskWidget86.refresh(this,true);draw()
                    }
                    if(mode!=4)save(null) else edit76("Email address",Pulse87.prefs(this).getString(key+".email","").orEmpty(),"name@example.com",254){raw->
                        if(android.util.Patterns.EMAIL_ADDRESS.matcher(raw.trim()).matches())save(raw.trim()) else note("Check the email address")
                    }
                }
            },m=3)
        }
        link87(body,"network","Connection lab","Ring checks and alert history"){open87("network")}
        link87(body,"files","Move account","Protected chat and settings archive"){open87("move")}
        body.add76(caption("QUICK ACCESS"))
        pair(body,btn76("DU directory"){people()},btn76("Phone dialler"){go("keypad")})
        pair(body,btn76("Return to call"){
            if(IslandInCallService.active()!=null||IslandAppCallState.current84()?.active()==true)go("active")else note("No active call")
        },btn76("Voice notes"){startActivity(Intent(this,IslandVoiceNotes68Activity::class.java))})
        pair(body,btn76("Blocked numbers"){startActivity(Intent(this,IslandBlocked69Activity::class.java))},btn76("Phone settings"){go("settings")})
        body.add76(caption("PRIVACY"))
        body.add76(btn76("Verified sending   ·   "+if(Mail86.verifiedOnly)"On" else "Off"){
            Mail86.verifiedOnly=!Mail86.verifiedOnly;draw()
        },m=3)
        body.add76(line("When on, compare and approve each recipient’s devices before sending messages or files.",13,hint76))
        val show=hub.getBoolean("show",false)
        body.add76(btn76("Message previews   ·   "+if(show)"On" else "Off"){
            hub.edit().putBoolean("show",!show).apply();Mail86.preview="";Mail86.until=0;draw()
        },m=3)
        body.add76(line("Previewing shows the sender and a short extract on the Island and in alerts. Widget names have a separate switch.",13,hint76))
        body.add76(btn76("Storage and downloads"){storage()},m=3)
    }
}
