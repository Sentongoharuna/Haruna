package com.sentongoharuna.pulse

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.graphics.*
import android.os.*
import android.provider.*
import android.net.Uri
import android.telecom.*
import android.telephony.TelephonyManager
import android.text.*
import android.view.*
import android.widget.*
import androidx.window.layout.*
import com.google.i18n.phonenumbers.PhoneNumberUtil
import java.util.Locale
import java.util.concurrent.Executors
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collect

/** The new call desk keeps a single draft across screen and posture changes. */
class DuPhone76:Activity(){
    internal var people=emptyList<Person76>()
    internal var events=emptyList<Event76>()
    internal val pref by lazy{Data76.p(this)}
    internal var tab=0
    internal var raw=""
    internal var ext=""
    internal var waitKey=true
    internal var chosen:String?=null
    internal var selected:Person76?=null
    private var region="UG"
    internal var days104=0
    internal var account104=""
    internal var logFilter104=0
    internal fun redial104(){
        if(!Data76.allow(this,android.Manifest.permission.READ_CALL_LOG)){
            go(2);tell("Allow history to use redial");return
        }
        if(IslandPhone78.boolean(this,"hideHistory",false)){tell("History hidden");return}
        val token=seq
        worker.execute{
            val last=runCatching{Numbers104.last(Data76.log(this))}.getOrNull()
            runOnUiThread{
                if(!isFinishing && !isDestroyed && token==seq && !Call76.locked(this)){
                    if(last==null)tell("No outgoing number found") else use(Person76(-1,last.label,last.number))
                }
            }
        }
    }
    override fun onPostResume(){
        super.onPostResume()
        val op=intent.getStringExtra("action104")?:return
        val page=intent.getIntExtra("group109",Phone108.group(this)).coerceIn(Phone108.groups.indices)
        intent.removeExtra("group109")
        intent.removeExtra("action104")
        root.post{
            if(!isFinishing && !isDestroyed && !Call76.locked(this))when(op){
                "redial"->redial104()
                "speed"->speed104(page=page)
                "group"->group108()
                "video108"->if(raw.isNotBlank())video108(raw)
                "sms108"->sms104(raw)
                "t9108"->if(raw.isNotEmpty())refreshMatches()
                in (1..9).map{"slot$it"}->speed104(op.last()-'0',raw.takeIf{Numbers104.plain(it)}.orEmpty(),page)
                "actions"->numberActions104()
                "sim"->choose76()
                "matches"->{
                    query=raw;onlyStars=false;pref.edit().putString("phone68.search",query).apply();go(1)
                }
            }
        }
    }
    internal var search104=""
    private var aliases104=emptyMap<String,String>()
    private val rail104 by lazy { CallRail104(this) }
    private var query=""
    private var onlyStars=false
    private var hinge:FoldingFeature?=null
    private val tasks=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private val worker=Executors.newSingleThreadExecutor()
    @Volatile private var seq=0
    private var fixture=false
    private var pos=0
    private val root by lazy{row76(true)}
    private lateinit var number:EditText
    private lateinit var hits:LinearLayout
    private lateinit var sims:TextView
    private lateinit var matchBox:LinearLayout
    private var limit=60
    private var wide=false
    private var tight=false
    private var formatting=false
    private fun dp(n:Int)=dp76(n)
    internal fun tell(s:String)=Toast.makeText(this,s,Toast.LENGTH_SHORT).show()
    internal fun open(cls:Class<*>,extras:Intent.()->Unit={})=startActivity(Intent(this,cls).apply(extras))
    internal fun classic(n:String=raw)=open(IslandDialerActivity::class.java){putExtra("number",n)}
    internal fun du(n:String="")=open(IslandLanCallActivity::class.java){
        val h=IslandPhone67.get(this@DuPhone76,"appHandle",n)
        if(h.isNotBlank())putExtra("target",h) else putExtra("target",n.filter{it.isDigit()}.takeIf{it.length==9}.orEmpty())
    }
    private fun readWidget103(i:Intent){
        if(i.getBooleanExtra("first108",false)){
            i.removeExtra("first108")
            val favourite=pref.getString("speed104.1",null)?.takeIf{Numbers104.plain(it)}
            i.putExtra("number",favourite.orEmpty())
            if(favourite==null)i.putExtra("action104","speed")
        }
        if(i.hasExtra("transfer103")){
            val id=i.getIntExtra("transfer103",-1)
            i.removeExtra("transfer103")
            i.putExtra("number",DialWidget103.take(this,id))
            Deck104.prefs(this).getString("sim108.$id",null)?.let{i.putExtra("line108",it)}
        }
    }
    override fun onNewIntent(next:Intent){
        super.onNewIntent(next)
        readWidget103(next)
        setIntent(next)
        if(!next.getBooleanExtra("desk103",false))return
        next.getStringExtra("number")?.let{
            raw=it.filter{c->c in "0123456789+#*"}.take(32)
            pos=raw.length
            chosen=next.getStringExtra("line108")
            ext=Data76.get(this,raw,"ext")
            waitKey=Data76.get(this,raw,"wait")!="pause"
        }
        onlyStars=next.getBooleanExtra("stars103",false)
        if(onlyStars){query="";pref.edit().remove("phone68.search").apply()}
        go(next.getIntExtra("tab",0).coerceIn(0,3))
    }
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        window.statusBarColor=night76;window.navigationBarColor=night76
        if(Glass93.on(this))root.background=Glass93.canvas(this)else root.setBackgroundColor(night76)
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(root){v,insets->
            val edge=insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars() or androidx.core.view.WindowInsetsCompat.Type.ime() or androidx.core.view.WindowInsetsCompat.Type.displayCutout())
            v.setPadding(edge.left+dp(14),edge.top+dp(5),edge.right+dp(14),edge.bottom+dp(4));insets
        }
        setContentView(root)
        account104=savedInstanceState?.getString("account104").orEmpty()
        days104=savedInstanceState?.getInt("days104")?:0
        logFilter104=savedInstanceState?.getInt("logFilter104")?:0
        search104=savedInstanceState?.getString("search104").orEmpty()
        if(savedInstanceState==null)readWidget103(intent)
        raw=(savedInstanceState?.getString("raw") ?:intent.getStringExtra("number") ?:pref.getString("phone78.draft.number","")).orEmpty().take(32).filter{it in "0123456789+#*"}
        query=savedInstanceState?.getString("query") ?:pref.getString("phone68.search","").orEmpty()
        tab=(savedInstanceState?.getInt("tab") ?:intent.getIntExtra("tab",0)).coerceIn(0,3)
        ext=savedInstanceState?.getString("ext").orEmpty()
        chosen=if(savedInstanceState==null)intent.getStringExtra("line108") else savedInstanceState.getString("sim");waitKey=savedInstanceState?.getBoolean("wait",true) ?:true
        onlyStars=savedInstanceState?.getBoolean("stars103") ?:intent.getBooleanExtra("stars103",false)
        if(onlyStars && savedInstanceState==null){query="";pref.edit().remove("phone68.search").apply()}
        if(savedInstanceState==null && intent.hasExtra("number") && intent.getBooleanExtra("desk103",false)){
            ext=Data76.get(this,raw,"ext")
            waitKey=Data76.get(this,raw,"wait")!="pause"
        }
        pos=raw.length
        region=pref.getString("d76.region","UG") ?:"UG"
        render()
        tasks.launch{WindowInfoTracker.getOrCreate(this@DuPhone76).windowLayoutInfo(this@DuPhone76).collect{state->
            val fold=state.displayFeatures.filterIsInstance<FoldingFeature>().firstOrNull{it.isSeparating || it.state==FoldingFeature.State.HALF_OPENED}
            if(hinge!=fold){hinge=fold;render()}
        }}
    }
    override fun onConfigurationChanged(newConfig:android.content.res.Configuration){super.onConfigurationChanged(newConfig);root.post{render()}}
    override fun onSaveInstanceState(out:Bundle){
        out.putString("account104",account104);out.putInt("days104",days104)
        out.putInt("logFilter104",logFilter104);out.putString("search104",search104)
        out.putBoolean("stars103",onlyStars);out.putString("raw",raw);out.putString("query",query);out.putInt("tab",tab)
        out.putString("ext",ext);out.putString("sim",chosen);out.putBoolean("wait",waitKey)
        super.onSaveInstanceState(out)
    }
    override fun onResume(){
        super.onResume();rail104.attach()
        if(!fixture){
            val q=pref.getString("phone68.search","").orEmpty()
            if(tab==1 && q!=query && selected==null){query=q;render()}
            reload()
        }
    }
    override fun onPause(){rail104.detach();super.onPause();pref.edit().putString("phone78.draft.number",raw).putString("phone68.search",query).apply()}
    override fun onDestroy(){tasks.cancel();worker.shutdownNow();super.onDestroy()}
    override fun onBackPressed(){when{selected!=null->{selected=null;render()};tab!=0->go(0);else->super.onBackPressed()}}
    internal fun reload(){
        if(fixture)return
        val ticket=++seq
        if(tab==3)return
        val includeHistory=tab==2 || selected!=null
        val search=if(tab==1)query else ""
        worker.execute{
            if(ticket!=seq)return@execute
            val book=runCatching{Data76.contacts(this,search)}.getOrDefault(emptyList())
            val log=if(includeHistory)runCatching{Data76.log(this)}.getOrDefault(emptyList()) else emptyList()
            val aliases=book.associate{it.key to Data76.get(this,it.phone,"alias104")}
            runOnUiThread{
                if(!isDestroyed && !isFinishing && ticket==seq && !fixture){
                    people=book;aliases104=aliases
                    if(includeHistory)events=log
                    selected?.let{p->selected=book.find{it.id==p.id && it.key==p.key}?:p}

                    if(tab==2 || selected!=null)render() else refreshMatches()
                }
            }
        }
    }
    internal fun go(page:Int){selected=null;tab=page;limit=60;render();reload()}
    internal fun use(person:Person76){
        selected=null;raw=person.phone.filter{it in "0123456789+*#"};pos=raw.length;chosen=null
        ext=Data76.get(this,raw,"ext");waitKey=Data76.get(this,raw,"wait")!="pause";go(0)
    }
    internal fun profile(person:Person76){selected=person;tab=1;render();reload()}
    internal fun icon(id:String,name:String,fn:()->Unit)=Icon76(this,id,ice76).apply{contentDescription=name;tap76(fn)}
    internal fun section(name:String)=type76(name.uppercase(Locale.ROOT),11,hint76,true).apply{
        letterSpacing=.12f;pad76(6,10);minHeight=dp(38)
    }
    internal fun title(s:String)=type76(s,28,ice76,true).apply{letterSpacing=-.028f;pad76(4,6)}
    internal fun pageScroll(view:View)=ScrollView(this).apply{isVerticalScrollBarEnabled=false;addView(view,FrameLayout.LayoutParams(-1,-2))}
    private fun header():View{
        val top=row76()
        top.add76(icon("back",if(intent.getBooleanExtra("desk103",false))"Back" else "Back to camera"){onBackPressed()},44,44)
        val logo=row76().apply{gravity=Gravity.CENTER;pad76(13,0);background=shape76(0xff02070c.toInt(),line76,26)}
        logo.add76(Icon76(this,"call",mint76),19,22)
        val active=IslandAppCallState.stage==IslandAppCallState.Stage.ACTIVE
        logo.add76(type76(if(active)"  DU call   " else "  DU  PHONE   ",12,ice76,true).apply{letterSpacing=.05f},-2,32)
        if(active)logo.add76(Wave76(this),46,25)
        else logo.add76(type76("104",12,mint76,true),-2,28)
        logo.tap76{if(active)du() else open(IslandPhoneSettingsActivity::class.java)}
        if(Glass93.on(this)){
            logo.background=Island89.header(this)
            logo.setOnLongClickListener{Island89.open(this,"Phone");true}
            logo.contentDescription="DU phone. Hold for Dynamic Island"
        }
        val mid=row76().apply{gravity=Gravity.CENTER}
        mid.add76(logo,-2,36)
        top.add76(mid,0,48,1f)
        if(!active && resources.configuration.screenWidthDp>=350)top.add76(Orbit81(this).apply{
            importantForAccessibility=View.IMPORTANT_FOR_ACCESSIBILITY_YES;contentDescription="Meetings"
            tap76{startActivity(MeetingReminder80.open(this@DuPhone76))}
        },48,48)
        top.add76(icon("more","More phone tools"){tools76()},44,44)
        return top
    }
    private fun navigation():View{
        val nav=row76().apply{pad76(0,3)}
        listOf("Keypad","Contacts","Recent","Settings").forEachIndexed{i,label->
            val box=row76(true).apply{gravity=Gravity.CENTER;tag="du76_tab"+i}
            val tint=if(tab==i)mint76 else hint76
            box.add76(Icon76(this,listOf("dial","people","recent","choice")[i],tint),28,28)
            box.add76(type76(label,12,tint,tab==i).apply{gravity=Gravity.CENTER},-1,22)
            box.tap76{go(i)}
            nav.add76(box,0,57,1f)
        };return nav
    }
    internal fun render(){
        if(isDestroyed)return
        root.removeAllViews()
        val cfg=resources.configuration
        val horizontal=hinge?.orientation==FoldingFeature.Orientation.HORIZONTAL
        wide=!horizontal && (cfg.screenWidthDp>=630 || hinge!=null)
        tight=cfg.screenHeightDp<695 || horizontal
        root.add76(header(),-1,49)
        root.add76(rail104.view)
        val stage=row76(horizontal)
        root.add76(stage,-1,0,1f)
        val person=selected
        val first=when(tab){0->dialPage();1->contactsPage();2->recent76();else->options76()}
        val detail=when{
            person!=null->profile76(person)
            tab==0 && (wide||horizontal)->directory()
            tab==1 && (wide||horizontal)->dialPage()
            else->null
        }
        if(detail==null || (!wide && !horizontal)){
            stage.add76(if(person==null)first else requireNotNull(detail),-1,-1)
        }else{
            val leftPad=IslandPhone78.value(this,"side76","Right")=="Left"
            val swap=if(horizontal)tab==0 else if(tab==0)!leftPad else false
            val before=if(swap)detail else first;val after=if(swap)first else detail
            val bounds=hinge?.bounds
            if(horizontal){
                val h=(bounds!!.top-root.paddingTop-dp(49)).coerceAtLeast(dp(110))
                stage.add76(before,-1,-2);before.layoutParams.height=h-dp(6)
                stage.add76(View(this),-1,1);stage.getChildAt(1).layoutParams.height=bounds.height()+dp(12)
                stage.add76(after,-1,0,1f)
            }else{
                stage.add76(before,0,-1,if(bounds==null)1f else 0f)
                if(bounds!=null)before.layoutParams.width=(bounds.left-root.paddingLeft-dp(10)).coerceAtLeast(dp(150))
                stage.add76(View(this).apply{setBackgroundColor(line76)},1,-1,0f,9)
                stage.getChildAt(1).layoutParams.width=maxOf(dp(1),bounds?.width() ?:0)
                stage.add76(after,0,-1,1f)
            }
        }
        root.add76(View(this).apply{setBackgroundColor(line76)},-1,1)
        root.add76(navigation(),-1,63)
        refreshMatches()
        Finish09.finish(root)
    }
    private fun dialPage():View{
        val body=row76(true)
        val heading=row76()
        heading.add76(title("Dialler"),0,53,1f)
        heading.add76(btn76("Chats"){startActivity(Chat86Activity.open(this))},76,44)
        heading.add76(btn76("Check"){Check88.open(this)},72,44)
        val cc=PhoneNumberUtil.getInstance().getCountryCodeForRegion(region)
        heading.add76(type76("$region   +$cc  ▾",14,sky76,true).apply{
            gravity=Gravity.CENTER;pad76(14,0);background=shape76(slate76,line76);tap76{country76()}
        },-2,39)
        body.add76(heading)
        number=EditText(this).apply{
            tag="du76_number";hint="Enter number";textSize=(if(tight)28f else 32f)+listOf(0,-4,4)[Phone108.option(context,"size")];setTextColor(ice76);setHintTextColor(hint76)
            gravity=Gravity.CENTER;inputType=InputType.TYPE_CLASS_PHONE;showSoftInputOnFocus=false
            background=null;setSingleLine();includeFontPadding=false;isSaveEnabled=false
            addTextChangedListener(object:TextWatcher{
                override fun beforeTextChanged(t:CharSequence?,s:Int,c:Int,a:Int){}
                override fun onTextChanged(t:CharSequence?,s:Int,b:Int,c:Int){}
                override fun afterTextChanged(t:Editable?){
                    if(formatting)return
                    val v=t.toString();change(v.filter{it in "0123456789*#+"}.take(32),v.take(selectionStart.coerceAtLeast(0)).count{it in "0123456789*#+"})
                }
            })
        }
        val numberLine=row76()
        numberLine.add76(icon("plus","Paste or add extension"){dialTools76()},40,48)
        numberLine.add76(number,0,60,1f)
        numberLine.add76(icon("del","Delete digit"){editDigit("")}.apply{setOnLongClickListener{change("",0);true}},42,48)
        body.add76(numberLine)
        matchBox=row76()
        body.add76(matchBox,-1,if(tight)58 else 72)
        val grid=row76(true)
        val keyH=if(tight)54 else ((resources.configuration.screenHeightDp-504)/4).coerceIn(54,84)
        val tint=Phone108.colour(this)
        val feedback=Phone108.option(this,"feedback")
        for(keys in Phone108.digits(this).chunked(3)){
            val line=row76()
            for(digit in keys){
                val k=row76(true).apply{
                    tag="du76_"+digit;gravity=Gravity.CENTER;background=shape76(slate76,line76,19)
                    background=android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(
                        if(feedback==2)0 else (tint and 0xffffff) or 0x66000000),Phone108.surface(context,tint),null)
                    contentDescription=digit.toString()
                }
                val letters=if(digit.isDigit())Rules76.keypad[digit-'0'] else ""
                k.add76(type76(digit.toString(),(if(keyH<60)23 else 27)+listOf(0,-3,2)[Phone108.option(this,"size")],tint).apply{gravity=Gravity.CENTER},-1,if(keyH<60)27 else 33)
                if(letters.isNotEmpty())k.add76(type76(letters,10,hint76,true).apply{gravity=Gravity.CENTER;letterSpacing=.18f},-1,15)
                if(feedback==0)k.tap76{editDigit(digit.toString())}
                else k.setOnClickListener{editDigit(digit.toString())}
                if(digit in '1'..'9')k.setOnLongClickListener{speed104(digit-'0');true}
                if(digit=='0')k.setOnLongClickListener{editDigit("+");true}
                line.add76(k,0,keyH-6,1f,3)
            }
            grid.add76(line)
        }
        body.add76(grid)
        val tools=row76()
        tools.add76(btn76("Redial"){redial104()},0,48,1f,2)
        tools.add76(btn76("Speed dial"){speed104()},0,48,1f,2)
        tools.add76(btn76("Actions"){numberActions104()},0,48,1f,2)
        body.add76(tools)
        sims=type76("",14,sky76,true).apply{gravity=Gravity.CENTER;tap76{choose76()}}
        body.add76(sims,-1,45)
        val callRow=row76()
        val simCall=row76().apply{gravity=Gravity.CENTER;background=shape76(mint76,0,24);tag="du76_call";tap76{dial76()}}
        simCall.add76(Icon76(this,"call",night76),24,24)
        simCall.add76(type76("  SIM Call",15,night76,true),-2,39)
        callRow.add76(simCall,0,55,1.25f,3)
        val appCall=row76().apply{tag="du76_app";gravity=Gravity.CENTER;background=shape76(0xff102e36.toInt(),0xff21564e.toInt(),24);tap76{
            if(!Cloud84.privateHost(this@DuPhone76)&&Cloud84.handle(raw).isNotEmpty())open(IslandLanCallActivity::class.java){putExtra("target",raw);putExtra("page","voice84")}else du(raw)
        }}
        appCall.add76(Icon76(this,"signal",mint76),22,22)
        appCall.add76(type76("  DU Voice",15,mint76,true),-2,39)
        callRow.add76(appCall,0,55,1f,3)
        body.add76(callRow)
        if(!Cloud84.privateHost(this)){
            val web=row76()
            web.add76(btn76("DU Video"){
                open(IslandLanCallActivity::class.java){putExtra("target",raw);putExtra("page","video84")}
            }.apply{tag="du84_video"},0,45,1.25f,3)
            web.add76(btn76("Meeting"){startActivity(MeetingReminder80.open(this))}.apply{tag="du84_meeting"},0,45,1f,3)
            body.add76(web)
        }
        val side=IslandPhone78.value(this,"side76","Full")
        val frame=FrameLayout(this)
        frame.addView(pageScroll(body),FrameLayout.LayoutParams(if(!wide && side!="Full" && resources.configuration.screenWidthDp>400)dp(372) else -1,-2,
            (if(side=="Left")Gravity.START else Gravity.END) or Gravity.CENTER_VERTICAL))
        showDigits()
        return frame
    }
    private fun showDigits(){
        if(!::number.isInitialized)return
        formatting=true
        val shown=if(Data76.settings(this,"format"))Rules76.format(raw,region) else raw
        number.setText(shown)
        val cursor=if(pos==0)0 else shown.indices.filter{shown[it] in "0123456789*#+"}.getOrNull(pos-1)?.plus(1) ?:shown.length
        number.setSelection(cursor);formatting=false
    }
    private fun change(n:String,index:Int){
        if(n.length>32)return
        raw=n;pos=index.coerceIn(0,n.length);chosen=null;ext=Data76.get(this,n,"ext");waitKey=Data76.get(this,n,"wait")!="pause"
        showDigits();refreshMatches()
    }
    private fun editDigit(key:String){
        fun idx(i:Int)=number.text.toString().take(i.coerceAtLeast(0)).count{it in "0123456789*#+"}.coerceAtMost(raw.length)
        val a=idx(number.selectionStart);val b=idx(number.selectionEnd)
        val start=if(key.isBlank() && a==b)(a-1).coerceAtLeast(0) else minOf(a,b)
        change(raw.replaceRange(start,maxOf(a,b),key),start+key.length)
    }
    private fun country76(){
        val lib=PhoneNumberUtil.getInstance()
        val countries=lib.supportedRegions.sortedBy{Locale("",it).displayCountry}
        val items=countries.map{r->r.map{String(Character.toChars(127397+it.code))}.joinToString("")+"   "+Locale("",r).displayCountry+"  +"+lib.getCountryCodeForRegion(r)}
        val col=row76(true);val search=EditText(this).apply{hint="Country or code"};col.add76(search)
        val list=ListView(this);col.add76(list,-1,360)
        val dialog=AlertDialog.Builder(this).setView(col).setNegativeButton("Cancel",null).show()
        val adapter=ArrayAdapter(this,android.R.layout.simple_list_item_1,items)
        list.adapter=adapter
        search.onInput76{adapter.filter.filter(it)}
        list.setOnItemClickListener{_,_,i,_->
            region=countries[items.indexOf(adapter.getItem(i))]
            pref.edit().putString("d76.region",region).apply()
            if(raw.isEmpty()){raw="+"+lib.getCountryCodeForRegion(region);pos=raw.length}
            dialog.dismiss();render()
        }
    }
    private fun contactsPage():View{
        val col=row76(true)
        val head=row76();head.add76(title("Contacts"),0,52,1f)
        head.add76(icon("plus","Add or scan a contact"){contactTools76()},46,46);col.add76(head)
        val field=EditText(this).apply{
            hint="Name, digits or property";setText(query);setSingleLine();textSize=16f;setHintTextColor(hint76);setTextColor(ice76)
            pad76(15,6);background=shape76(slate76,line76);isSaveEnabled=false
            onInput76{query=it;limit=60;refreshMatches();if(Data76.settings(this@DuPhone76,"work",false))reload()}
        }
        col.add76(field,-1,51)
        val tools=row76()
        tools.add76(btn76(if(onlyStars)"★ Pinned" else "All people"){onlyStars=!onlyStars;render()},0,46,1f,3)
        tools.add76(btn76("Directory"){open(IslandContactsSearch68Activity::class.java){putExtra("query",query)}},0,46,1f,3)
        col.add76(tools)
        hits=row76(true);col.add76(pageScroll(hits),-1,0,1f)
        return col
    }
    private fun directory():View{
        val col=row76(true)
        col.add76(title("People"))
        col.add76(section("Matching contacts"))
        hits=row76(true);col.add76(pageScroll(hits),-1,0,1f)
        col.add76(btn76("Browse contacts"){go(1)},-1,48,0f,3)
        return col
    }
    internal fun personRow(p:Person76,caption:String="",active:Boolean=false,act:()->Unit):View{
        val box=row76().apply{pad76(10,6);background=shape76(if(active)0xff102f35.toInt() else slate76,if(active)0xff275a57.toInt() else 0,16)}
        if(Glass93.on(this))box.background=Glass93.action(this,active)
        box.add76(badge76(p),40,40)
        val label=row76(true).apply{pad76(11,0)}
        val term=if(tab==1)query.trim() else raw
        fun TextView.highlight76(s:String,offsets:List<Int> = emptyList()){
            if(term.isBlank())return
            var first=s.indexOf(term,ignoreCase=true)
            var last=first+term.length
            if(first<0 && offsets.isNotEmpty() && term.all{it.isDigit()}){
                val k=Rules76.t9(s).indexOf(term)
                if(k>=0 && k+term.length<=offsets.size){first=offsets[k];last=offsets[k+term.length-1]+1}
            }
            if(first>=0 && last<=s.length)text=SpannableString(s).apply{
                setSpan(android.text.style.BackgroundColorSpan(0xff27554f.toInt()),first,last,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                setSpan(android.text.style.ForegroundColorSpan(0xffabffe6.toInt()),first,last,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
        label.add76(type76(p.name,16,if(active)mint76 else ice76,true).apply{highlight76(p.name,p.name.indices.filter{p.name[it].isLetter()})},-1,23)
        val sub=caption.ifEmpty{listOf(if(p.work)"Work" else p.org,p.phone).filter{it.isNotBlank()}.joinToString("  ·  ")}
        label.add76(type76(sub,13,hint76).apply{
            val q=term.filter(Char::isDigit)
            val indices=sub.indices.filter{sub[it].isDigit()}
            val at=if(q.isEmpty() || term.any{it.isLetter()})-1 else sub.filter(Char::isDigit).indexOf(q)
            if(at>=0 && at+q.length<=indices.size)text=SpannableString(sub).apply{
                val a=indices[at];val b=indices[at+q.length-1]+1
                setSpan(android.text.style.ForegroundColorSpan(mint76),a,b,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }else highlight76(sub)
        },-1,20)
        box.add76(label,0,-2,1f);box.add76(Icon76(this,if(active)"arrow" else "next",if(active)mint76 else hint76),22,22)
        box.tap76(act);return box
    }
    internal fun refreshMatches(){
        val matches=if((tab==0 || (tab==1 && wide)) && Phone108.option(this,"match")==0)rank104(people,raw,aliases104) else emptyList()
        if(::matchBox.isInitialized){
            matchBox.removeAllViews()
            val best=matches.firstOrNull()
            if(best!=null && raw.isNotEmpty()){
                matchBox.add76(personRow(best,active=true){if(best.key!=IslandPhone67.number(raw))use(best) else profile(best)},0,-2,1f,2)
            }else{
                val label=if(raw.isEmpty())if(Phone108.option(this,"match")==0)"Search contacts with the keypad" else "Contacts" else "Add to contacts"
                matchBox.add76(type76(label,14,if(raw.isEmpty())hint76 else mint76).apply{gravity=Gravity.CENTER;tap76{
                    if(raw.isEmpty())go(1) else newContact76(raw)
                }},-1,50)
            }
            val route=chosen ?:Data76.route(this,raw)
            val account=Data76.sims(this).find{it.accountHandle.id==route}
            sims.text=(account?.label?.toString() ?:if(route.isBlank())"Default SIM" else "Choose another SIM")+"  ▾"+if(ext.isNotBlank())"   ·   Ext $ext" else ""
        }
        if(::hits.isInitialized){
            hits.removeAllViews()
            val found=if(tab==0)matches else if(query.isNotBlank() && query.all{it.isDigit()}){
                rank104(people,query,aliases104).filter{!onlyStars || IslandPhone67.flag(this,"pin",it.phone)}
            }else people.filter{p->
                (!onlyStars || IslandPhone67.flag(this,"pin",p.phone)) &&
                (Rules76.match(p,query) || aliases104[p.key].orEmpty().contains(query,true) || listOf("site","unit","tags","company","role").any{Data76.get(this,p.phone,it).contains(query,true)})
            }
            if(!fixture && !Data76.allow(this,Manifest.permission.READ_CONTACTS))hits.add76(btn76("Allow contact search"){requestPermissions(arrayOf(Manifest.permission.READ_CONTACTS),760)})
            else if(found.isEmpty())hits.add76(type76("No matches",15,hint76).apply{gravity=Gravity.CENTER},-1,62)
            for(p in found.take(limit))hits.add76(personRow(p,active=p.key==IslandPhone67.number(raw)){
                if(tab==0)use(p) else profile(p)
            },-1,64,0f,3)
            if(found.size>limit)hits.add76(btn76("Show more"){limit+=60;refreshMatches()})
            if(tab==0 && matches.size<4){
                val other=people.filter{it !in matches}.take(6)
                if(other.isNotEmpty())hits.add76(section("Directory"))
                for(p in other)hits.add76(personRow(p){use(p)},-1,64,0f,3)
            }
        }
    }
    internal var photoNumber=""
    override fun onActivityResult(code:Int,result:Int,data:Intent?){
        super.onActivityResult(code,result,data)
        if(code!=769 || result!=RESULT_OK || photoNumber.isEmpty())return
        val uri=data?.data ?:return
        runCatching{contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);Data76.put(this,photoNumber,"portrait",uri.toString());tell("Calling card saved")}.onFailure{tell("Choose a photo available on this phone")}
    }
    override fun onRequestPermissionsResult(requestCode:Int,permissions:Array<out String>,grants:IntArray){
        super.onRequestPermissionsResult(requestCode,permissions,grants)
        if(grants.all{it==PackageManager.PERMISSION_GRANTED}){reload();if(requestCode==761)choose76()}
        else tell("Permission unavailable · open Android app settings to change it")
    }
}
internal fun EditText.onInput76(fn:(String)->Unit){
    addTextChangedListener(object:TextWatcher{
        override fun beforeTextChanged(s:CharSequence?,a:Int,b:Int,c:Int){}
        override fun onTextChanged(s:CharSequence?,a:Int,b:Int,c:Int){fn(s.toString())}
        override fun afterTextChanged(s:Editable?){}
    })
}
