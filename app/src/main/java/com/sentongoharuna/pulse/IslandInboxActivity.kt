package com.sentongoharuna.pulse

import android.app.Activity
import android.content.*
import android.os.*
import android.speech.tts.TextToSpeech
import android.text.*
import android.view.*
import android.widget.*
import java.util.Locale

/** Private, local reader. Only the unlocked, foreground page can reveal or speak text. */
class IslandInboxActivity:Activity(){
    private val prefs by lazy{IslandAlerts.prefs(this)}
    private val handler=Handler(Looper.getMainLooper())
    private val worker=java.util.concurrent.Executors.newSingleThreadExecutor()
    private var directory=listOf<Pair<String,String>>()
    private var dataLoaded=false
    private var tab=0
    private var filter:String?=null
    private var query=""
    private var page=0
    private var brief=false
    private var active=false
    private var selected:String?=null
    private var player:TextToSpeech?=null
    private var voiceReady=false
    private var speaking:IslandAlerts.Item?=null
    private lateinit var screen:LinearLayout
    private lateinit var pageBody:LinearLayout
    private lateinit var pages:ScrollView
    private lateinit var metrics:TextView
    private lateinit var ticker:TextView
    private lateinit var signals:TextView
    private lateinit var skin:InterfaceSkin
    private val tabs=listOf("Inbox","Apps","Display","Access")
    private fun dp(n:Int)=px15(n)
    private fun enabled(id:String)=IslandAlerts.on(this,id)
    private fun info(t:String)=Toast.makeText(this,t,Toast.LENGTH_SHORT).show()
    private fun type(s:String,sz:Int=14,colour:Int=skin.ink,bold:Boolean=false)=TextView(this).apply{
        text=s;setTextColor(colour);textSize=sz*skin.size/100f
        typeface=skin.font(bold);gravity=Gravity.CENTER_VERTICAL
        setPadding(dp(9),dp(5),dp(9),dp(5))
    }
    private fun stack()=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
    private fun row(parent:LinearLayout):LinearLayout=LinearLayout(this).also{
        it.gravity=Gravity.CENTER_VERTICAL
        parent.addView(it,LinearLayout.LayoutParams(-1,-2))
    }
    private fun group(name:String,body:String?=null,container:LinearLayout=pageBody):LinearLayout{
        val box=stack()
        val gap=dp(skin.spacing)
        box.setPadding(gap,gap,gap,gap)
        box.background=plate15(skin.panel,skin.border,skin.corners)
        container.addView(box,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(skin.spacing)})
        if(name.isNotBlank())box.addView(type(name,16,skin.accent,true))
        if(body!=null)box.addView(type(body,13))
        return box
    }
    private fun key(parent:LinearLayout,label:String,id:String,on:Boolean=false,weight:Float=1f,fn:()->Unit):TextView{
        val v=type(label,13,if(on)skin.accent else skin.ink,on).apply{
            tag="in25_"+id;gravity=Gravity.CENTER;isSelected=on;isFocusable=true;minHeight=dp(48)
            setPadding(dp(3),dp(5),dp(3),dp(5))
            background=CameraLayout21.face(this@IslandInboxActivity,on,skin.corners,skin)
            if(enabled("touch"))WorkflowTouch.bind(this)
            setOnClickListener {IslandAlerts.haptic(it);fn()}
        }
        parent.addView(v,LinearLayout.LayoutParams(0,-2,weight).apply{setMargins(dp(2),dp(2),dp(2),dp(2))})
        return v
    }
    private fun setting(box:LinearLayout,label:String,id:String){
        val r=row(box)
        val on=enabled(id)
        val title=type(label,14)
        r.addView(title,LinearLayout.LayoutParams(0,-2,2.6f))
        val b=key(r,if(on)"ON" else "OFF",id,on){
            if(id=="spoken" && !on && !enabled("details")){info("Enable private text first");return@key}
            if(id=="details" && on)prefs.edit().putBoolean("spoken",false).apply()
            stopVoice()
            IslandAlerts.set(this,id,!on)
            build(true)
        }
        b.contentDescription="$label, "+if(on)"on" else "off"
        title.setOnClickListener{b.performClick()}
    }
    override fun onCreate(state:Bundle?){
        super.onCreate(state)
        brief=intent.getBooleanExtra("brief26",false)
        tab=state?.getInt("tab") ?: intent.getIntExtra("inbox_tab",0).coerceIn(0,3)
        filter=if(state!=null)state.getString("pkg") else intent.getStringExtra("inbox_app")
        if(enabled("details"))window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        loadApps()
    }
    private fun loadApps(){
        worker.execute{
            val pm=packageManager
            val apps=runCatching{
                pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)
                    .map{it.activityInfo.packageName to it.loadLabel(pm).toString()}.distinctBy{it.first}
            }.getOrDefault(emptyList())
            handler.post{if(!isDestroyed){
                directory=apps;dataLoaded=true
                if(active && tab==1)appList()
            }}
        }
    }
    override fun onSaveInstanceState(b:Bundle){super.onSaveInstanceState(b);b.putInt("tab",tab);b.putString("pkg",filter)}
    private val changed:()->Unit={
        if(active && ::pageBody.isInitialized){
            val items=IslandAlerts.visible(this)
            if(speaking!=null && items.none{it==speaking})stopVoice()
            if(tab==0 || tab==3)render(true) else if(tab==1)appList()
            updateStatus()
        }
    }
    override fun onResume(){
        super.onResume()
        active=true
        IslandAlerts.enterReader(this)
        build(false)
        IslandAlerts.subscribe(changed)
        handler.post(clock)
    }
    override fun onPause(){
        active=false
        IslandAlerts.unsubscribe(changed)
        IslandAlerts.leaveReader()
        handler.removeCallbacks(clock)
        stopVoice()
        if(::pageBody.isInitialized)pageBody.removeAllViews()
        selected=null
        super.onPause()
    }
    override fun onDestroy(){
        player?.shutdown();player=null
        worker.shutdownNow()
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
    private fun stopVoice(){speaking=null;player?.stop()}
    private fun speakCurrent(){
        val item=speaking ?:return
        if(!active || !voiceReady || !IslandAlerts.allowed(this) || !enabled("details") ||
            !enabled("spoken") || !IslandAlerts.visible(this).contains(item))return
        val phrase=listOf(item.app,item.title,item.text).filter{it.isNotBlank()}.joinToString(". ")
        if(player?.speak(phrase,TextToSpeech.QUEUE_FLUSH,null,"island")!=TextToSpeech.SUCCESS)
            info("Voice unavailable")
    }
    private fun read(item:IslandAlerts.Item){
        if(!active || !enabled("details") || !enabled("spoken") || !IslandAlerts.allowed(this))return
        stopVoice();speaking=item
        if(player!=null){if(voiceReady)speakCurrent();return}
        player=TextToSpeech(this){status->handler.post{
            if(isDestroyed)return@post
            val tts=player ?:return@post
            val lang=Locale.getDefault().language
            val voice=if(status==TextToSpeech.SUCCESS)tts.voices.orEmpty().filter{!it.isNetworkConnectionRequired &&
                TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features.orEmpty()}.sortedByDescending{it.locale.language==lang}
                .firstOrNull{it.locale.language==lang || it.locale.language=="en"} else null
            voiceReady=voice!=null && tts.setVoice(voice)==TextToSpeech.SUCCESS
            if(voiceReady)speakCurrent() else{
                tts.shutdown();player=null;speaking=null
                if(active)info("Install an offline speech voice in Android settings")
            }
        }}
    }
    private fun navigate(which:Int,pkg:String?=null){
        stopVoice();tab=which;filter=pkg;page=0;query="";selected=null
        build(false)
    }
    private fun build(keep:Boolean){
        if(!active)return
        if(enabled("details"))window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        val y=if(keep && ::pages.isInitialized)pages.scrollY else 0
        skin=InterfaceSkin.active(this)
        val pad=dp(if(resources.configuration.screenWidthDp>=600)24 else 10)
        screen=stack().apply{setBackgroundColor(skin.page);setPadding(pad,dp(6),pad,0)}
        val head=row(screen)
        head.addView(type("Camera Island",21,skin.ink,true),LinearLayout.LayoutParams(0,-2,2.4f))
        key(head,"Done","done"){finish()}
        val top=group("",null,screen)
        metrics=type("",15,skin.accent,true);top.addView(metrics)
        ticker=type("",14);IslandAlerts.moving(ticker,enabled("motion") && SignalLights.motion(this));top.addView(ticker)
        signals=type("",12);top.addView(signals)
        val nav=row(screen)
        tabs.forEachIndexed{i,s->key(nav,s,"tab$i",tab==i){navigate(i)}}
        pages=ScrollView(this).apply{isFillViewport=true}
        pageBody=stack().apply{setPadding(0,dp(8),0,dp(20))}
        pages.addView(pageBody)
        screen.addView(pages,LinearLayout.LayoutParams(-1,0,1f))
        setContentView(screen)
        updateStatus()
        render(false)
        if(keep)pages.post{pages.scrollTo(0,y)}
    }
    private val clock=object:Runnable{
        override fun run(){
            if(!active)return
            if(!IslandAlerts.unlocked(this@IslandInboxActivity)){
                stopVoice();pageBody.removeAllViews();finish();return
            }
            updateStatus()
            handler.postDelayed(this,1200)
        }
    }
    private fun updateStatus(){
        val list=IslandAlerts.visible(this)
        val appCount=list.distinctBy{it.pkg}.size
        metrics.text=IslandAlerts.title(this)+"    /    "+appCount+if(appCount==1)" app" else " apps"
        val s=SignalLights.read(this)
        val flags=s.flags(false,0)
        val time=SystemClock.elapsedRealtime()
        val line=IslandAlerts.ticker(this,time) ?: if(list.isEmpty())"App notifications   ·   On this phone" else
            list.distinctBy{it.pkg}.joinToString("     •     "){it.app}
        if(ticker.text!=line)ticker.text=line
        signals.visibility=if(enabled("signals"))View.VISIBLE else View.GONE
        signals.text=SpannableStringBuilder().apply{
            for((flag,colour) in flags){
                if(isNotEmpty())append("    ")
                val start=length
                append("● ").append(flag)
                val tint=when(colour){SignalLights.GOLD,SignalLights.RED->colour;else->skin.accent}
                setSpan(android.text.style.ForegroundColorSpan(tint),start,start+1,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
    }
    private fun render(keep:Boolean){
        val y=if(keep)pages.scrollY else 0
        pageBody.removeAllViews()
        when(tab){
            0->inbox()
            1->apps()
            2->display()
            else->access()
        }
        if(y>0)pages.post{pages.scrollTo(0,y)}
    }
    private fun columns(parent:LinearLayout=pageBody):Pair<LinearLayout,LinearLayout>{
        if(resources.configuration.screenWidthDp<650)return parent to parent
        val line=row(parent).apply{gravity=Gravity.TOP}
        val gap=dp(skin.spacing)/2
        val left=stack()
        val right=stack()
        line.addView(left,LinearLayout.LayoutParams(0,-2,1f).apply{marginEnd=gap})
        line.addView(right,LinearLayout.LayoutParams(0,-2,1f).apply{marginStart=gap})
        return left to right
    }
    private fun access(){
        val (left,right)=columns()
        val first=group("01   Notification access","Android can give DU Camera access to notification content. Choose the apps you want under Apps. Notifications are held in memory on this phone and cleared on lock, pause or disconnect.",left)
        setting(first,"Show notifications in the Island","listen")
        val grant=IslandAlerts.granted(this)
        key(row(first),if(grant)"Manage Android access" else "Allow notification access","permission",grant){
            IslandAlerts.access(this)
        }
        if(enabled("listen") && grant && IslandAlerts.service==null)
            key(row(first),"Reconnect","rebind"){
                android.service.notification.NotificationListenerService.requestRebind(ComponentName(this,IslandNotificationService::class.java))
            }
        val privacy=group("02   Privacy","Private text appears only inside the unlocked inbox. Android can withhold protected content. Spoken reading starts only when you tap Read aloud.",right)
        setting(privacy,"Show private text in the inbox","details")
        setting(privacy,"Read aloud with an offline voice","spoken")
        setting(privacy,"Pause notifications","paused")
        val show=group("03   Above other apps","Enable the floating Island separately to see alerts outside DU Camera. The camera Island works without overlay access.",right)
        key(row(show),"Floating Island settings","overlay"){IslandDesk.open(this,IslandDesk.page(this),0)}
        key(row(show),"Manage apps","manage"){navigate(1)}
    }
    private fun display(){
        val (left,right)=columns()
        val box=group("Where to show alerts",container=left)
        setting(box,"Floating Island","floating")
        setting(box,"In the viewfinder","finder")
        setting(box,"Rotating headlines","ticker")
        setting(box,"Device signal lights","signals")
        val motion=group("Movement and touch",container=left)
        setting(motion,"Moving words and transitions","motion")
        setting(motion,"Haptic touch","touch")
        setting(motion,"Expand the latest apps","expand")
        key(row(motion),"Headline speed  ·  "+IslandAlerts.paceNames[IslandAlerts.pace(this)],"pace"){
            prefs.edit().putInt("speed",(IslandAlerts.pace(this)+1)%3).apply();build(true)
        }
        val rules=group("Notification filters",container=right)
        setting(rules,"Include ongoing activity","ongoing")
        setting(rules,"High importance only","important")
        val msg=group("Message tools","The first translation uses Wi-Fi to download a language model. App vibrations follow the phone’s sound settings.",right)
        setting(msg,"Use app vibration patterns","cent26.patterns")
        setting(msg,"Translate expanded messages","cent26.translate")
        key(row(msg),"Choose translation language","language26"){IslandText26.language(this)}
        val appearance=group("Interface","The inbox uses your chosen app interface. The floating Island can also use its own finish.",right)
        key(row(appearance),"Match the app interface","match"){
            WorkflowSetup.prefs(this).edit().putInt("is15.skin21",0).apply()
            info("Floating Island now follows the app")
        }
        key(row(appearance),"Restore display defaults","reset"){
            val edit=prefs.edit()
            for(k in listOf("ticker","signals","motion","touch","expand","floating","finder","speed","ongoing","important"))edit.remove(k)
            edit.apply();IslandAlerts.reload(this);build(true)
        }
    }
    private fun inbox(){
        val all=IslandAlerts.visible(this)
        if(!enabled("listen") || !IslandAlerts.granted(this) || IslandAlerts.service==null){
            val prompt=group("Connect your apps","Switch on notifications, then allow DU Camera 63 in Android notification access. The Island shows app names and counts by default.")
            key(row(prompt),"Set up notifications","setup",true){navigate(3)}
            key(row(prompt),"Choose apps","choose"){navigate(1)}
            return
        }
        if(enabled("paused")){
            val b=group("Notifications paused")
            key(row(b),"Resume","resume"){IslandAlerts.set(this,"paused",false)}
            return
        }
        val list=all.filter{filter==null || it.pkg==filter}
        val controls=row(pageBody)
        if(filter!=null)key(controls,"All apps","all"){navigate(0)}
        key(controls,"Privacy","privacy"){navigate(3)}
        if(enabled("details"))key(controls,"Summary","summary26",brief){brief=!brief;render(false)}
        if(brief && enabled("details")){
            val panel=group("Private summary","Top sentences ranked on this phone")
            val lines=IslandText26.summary(list.map{it.text.ifBlank{it.title}})
            if(lines.isEmpty())panel.addView(type("No readable text available"))
            for(s in lines)panel.addView(type("•  "+s))
        }else if(brief)group("Enable private text under Access for summaries.")
        if(enabled("spoken"))key(controls,"Stop speech","stop"){stopVoice()}
        if(list.isEmpty()){group("No active notifications","New alerts from your selected apps appear here. Review Apps and Display to change the filters.");return}
        val packs=list.groupBy{it.pkg}.values.toList()
        val start=page.coerceIn(0,(packs.size-1)/10)*10
        for(items in packs.drop(start).take(10)){
            val first=items.first()
            val box=group("")
            val expanded=first.pkg==selected || filter!=null
            val h=row(box)
            key(h,(if(first.favourite)"★  " else "")+first.app+"  ·  "+items.sumOf{it.number}+if(expanded)"   ▴" else "   ▾","app_"+first.pkg,expanded){
                stopVoice()
                if(filter!=null){filter=null;selected=null}else selected=if(expanded)null else first.pkg
                render(true)
            }
            if(!expanded){
                box.addView(type(stamp(first)+"   ·   "+if(first.priority)"High importance" else if(first.ongoing)"Ongoing" else "Active",13))
                continue
            }
            val groupButtons=row(box)
            val open=packageManager.getLaunchIntentForPackage(first.pkg)
            if(open!=null && first.pkg!=packageName)key(groupButtons,"Open app","open_"+first.pkg){runCatching{startActivity(open)}.onFailure{info("App unavailable")}}
            key(groupButtons,"Hide app","hide_"+first.pkg){IslandAlerts.set(this,"app."+first.pkg,false)}
            if(!enabled("details"))key(row(box),"Enable private text","preview_"+first.pkg){navigate(3)}
            for((index,item) in items.withIndex()){
                box.addView(type(stamp(item)+if(item.priority)"   ·   High importance" else if(item.ongoing)"   ·   Ongoing" else "",12,skin.accent))
                val notification=if(enabled("details") && item.title.isNotBlank())IslandText26.current(this,item) else null
                if(item.title.isNotBlank()){
                    val person=row(box)
                    if(notification!=null && prefs.getBoolean("cent26.avatars",true)){
                        val drawable=runCatching{notification.getLargeIcon()?.loadDrawable(this)}.getOrNull()
                        if(drawable!=null)person.addView(ImageView(this).apply{setImageDrawable(drawable)},LinearLayout.LayoutParams(dp(42),dp(42)))
                    }
                    person.addView(type(item.title,15,skin.ink,true),LinearLayout.LayoutParams(0,-2,1f))
                    if(item.conversation)key(person,if(item.favourite)"★" else "☆","priority26_"+index,item.favourite,.28f){
                        IslandAlerts.set(this,IslandText26.pinKey(item.pkg,item.title),!item.favourite)
                    }.contentDescription="Priority conversation"
                }
                if(item.text.isNotBlank())box.addView(type(item.text))
                if(item.title.isBlank() && item.text.isBlank())box.addView(type(if(enabled("details"))"Content unavailable or protected" else "Private text hidden",13))
                else if(enabled("spoken"))key(row(box),"Read aloud","speak_"+first.pkg+"_"+index){read(item)}
                val buttons=row(box)
                if(Build.VERSION.SDK_INT>=26 && !item.ongoing)
                    key(buttons,"Snooze","snooze26_"+index){IslandText26.snooze(this,item)}
                if(notification!=null && IslandText26.replyAction(notification,item.pkg)!=null)
                    key(buttons,"Reply","reply26_"+index){stopVoice();IslandText26.reply(this,item)}
                if(enabled("details") && (item.text.isNotBlank() || item.title.isNotBlank())){
                    val out=type("",13,skin.accent)
                    box.addView(out)
                    key(buttons,"Translate","translate26_"+index){IslandText26.translate(this,item,out)}
                    if(prefs.getBoolean("cent26.translate",false) && index<5)out.post{if(out.isAttachedToWindow)IslandText26.translate(this,item,out)}
                }
            }
            if(enabled("motion") && SignalLights.motion(this))box.animate().translationY(0f).setDuration(190).also{box.translationY=dp(6).toFloat()}.start()
        }
        pagination(start,packs.size,10){render(false);pages.scrollTo(0,0)}
    }
    private fun stamp(item:IslandAlerts.Item)=IslandAlerts.age(item.time)
    private lateinit var rows:LinearLayout
    private fun apps(){
        val box=group("App directory","★ pins an app. Tap ♫ to choose a vibration pattern. ON and OFF control Island alerts.")
        val search=EditText(this).apply{
            tag="in25_search";hint="Find an app";setText(query);setTextColor(skin.ink);setHintTextColor(skin.ink)
            isSingleLine=true;minHeight=dp(48);inputType=InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        }
        box.addView(search)
        val bulk=row(box)
        key(bulk,"Show all","showAll"){
            prefs.edit().apply{prefs.all.keys.filter{it.startsWith("app.")}.forEach{remove(it)}}.apply()
            IslandAlerts.reload(this);appList()
        }
        key(bulk,"Hide listed apps","hideAll"){
            val edit=prefs.edit()
            for((pkg,_) in sources())edit.putBoolean("app."+pkg,false)
            edit.apply();IslandAlerts.reload(this);appList()
        }
        rows=stack();pageBody.addView(rows)
        search.addTextChangedListener(object:TextWatcher{
            override fun beforeTextChanged(s:CharSequence?,start:Int,old:Int,n:Int){}
            override fun onTextChanged(s:CharSequence?,start:Int,old:Int,n:Int){query=s.toString();page=0;appList()}
            override fun afterTextChanged(s:Editable?){}
        })
        appList()
    }
    private fun sources():List<Pair<String,String>>{
        val notified=IslandAlerts.visible(this).map{it.pkg to it.app}
        val known=directory.mapTo(hashSetOf()){it.first}
        val hidden=prefs.all.keys.filter{it.startsWith("app.")}.map{it.removePrefix("app.")}.filterNot{it in known}.map{it to IslandAlerts.appTitle(this,it)}
        return (directory+notified+hidden).distinctBy{it.first}.sortedBy{it.second.lowercase(Locale.ROOT)}
    }
    private fun appList(){
        if(!::rows.isInitialized || !active || tab!=1)return
        rows.removeAllViews()
        val all=sources().filter{it.second.contains(query,true)||it.first.contains(query,true)}
        val counts=IslandAlerts.visible(this).groupingBy{it.pkg}.eachCount()
        val start=page.coerceIn(0,((all.size-1)/12).coerceAtLeast(0))*12
        rows.addView(type(if(dataLoaded)"${all.size} apps   ·   ${all.count{IslandAlerts.appOn(this,it.first)}} enabled" else "Loading apps…",13))
        val (left,right)=columns(rows)
        for((index,app) in all.drop(start).take(12).withIndex()){
            val (pkg,name)=app
            val r=row(if(index%2==0)left else right)
            val b=IslandAlerts.appOn(this,pkg)
            val fav=prefs.getStringSet("fav26",emptySet()).orEmpty()
            val pinned=pkg in fav
            key(r,if(pinned)"★" else "☆","pin26_"+pkg,pinned,.72f){
                prefs.edit().putStringSet("fav26",if(pinned)fav-pkg else fav+pkg).apply();appList()
            }.contentDescription="Favourite "+name
            val badge=ImageView(this)
            runCatching{badge.setImageDrawable(packageManager.getApplicationIcon(pkg))}
            r.addView(badge,LinearLayout.LayoutParams(dp(28),dp(28)))
            key(r,"$name  ·  "+(counts[pkg] ?:0),"view_"+pkg,false,2.7f){navigate(0,pkg)}
            key(r,if(b)"ON" else "OFF","allow_"+pkg,b){
                IslandAlerts.set(this,"app."+pkg,!b);appList()
            }.contentDescription="$name notifications "+if(b)"on" else "off"
            key(r,"♫","haptic26_"+pkg,prefs.getInt("tap26."+pkg,0)>0,.72f){Haptics26.choose(this,pkg)}.contentDescription="Haptic for "+name
            val options=row(if(index%2==0)left else right)
            val quiet=IslandAlerts.quiet(this,pkg)
            key(options,if(quiet)"Quiet ON" else "Quiet OFF","quiet_"+pkg,quiet){
                IslandAlerts.set(this,"quiet."+pkg,!quiet);appList()
            }
            val colour=prefs.getInt("colour."+pkg,0).coerceIn(IslandAlerts.sourceColours.indices)
            key(options,"●  Source colour","colour_"+pkg,false){
                prefs.edit().putInt("colour."+pkg,(colour+1)%IslandAlerts.sourceColours.size).apply();appList()
            }.setTextColor(IslandAlerts.sourceColours[colour])
        }
        pagination(start,all.size,12,rows){appList();pages.scrollTo(0,0)}
    }
    private fun pagination(start:Int,total:Int,step:Int,container:LinearLayout=pageBody,run:()->Unit){
        if(total<=step)return
        val r=row(container)
        if(start>0)key(r,"Previous","prev"){page=start/step-1;run()}
        r.addView(type("${start+1}–${minOf(start+step,total)}",13))
        if(start+step<total)key(r,"Next","next"){page=start/step+1;run()}
    }
}
