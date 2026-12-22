package com.sentongoharuna.pulse

import android.animation.ValueAnimator
import android.app.*
import android.content.*
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.os.*
import android.provider.Settings
import android.view.*
import android.widget.*
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** A visible, user-started shortcut window. No sensor, camera, mic or accessibility service. */
class CameraIslandService:Service() {
    companion object {
        @Volatile internal var visible=false
            private set
        private const val STOP="du.island.stop"
        private const val CHANNEL="du_camera_island"
    }
    override fun onBind(i:Intent?)=null
    private val loop=Handler(Looper.getMainLooper())
    private val prefs by lazy{WorkflowSetup.prefs(this)}
    private val wm by lazy{getSystemService(Context.WINDOW_SERVICE) as WindowManager}
    private val keyguard by lazy{getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager}
    private lateinit var params:WindowManager.LayoutParams
    private lateinit var shell:LinearLayout
    private lateinit var light:TextView
    private lateinit var heading:TextView
    private var readings:TextView?=null
    private var alertHost:LinearLayout?=null
    private var signalLine:TextView?=null
    private var scroll25:ScrollView?=null
    private var alertOpen=true
    private var focusPackage:String?=null
    private var alertPage=0
    private var dialOpen=false
    private var dialNumber=""
    private var phoneBefore=false
    private var phoneWasExpanded=false
    private var phoneRinging=false
    private var callStartedIsland=false
    private var lastCallState=""
    private var callPadOpen=false
    private var appBefore=false
    private var appWasExpanded=false
    private var lastAudio=""
    private var lastAppStage=IslandAppCallState.Stage.IDLE
    private val alertsChanged:()->Unit={
        if(visible && !stopped){
            renderAlerts()
            loop.removeCallbacks(tick)
            loop.post(tick)
        }
    }
    private fun renderAlerts(){
        val parent=alertHost ?:return
        parent.removeAllViews()
        val items=if(IslandAlerts.on(this,"floating"))IslandAlerts.visible(this).filterNot{IslandAlerts.quiet(this,it.pkg)} else emptyList()
        val groups=items.groupBy{it.pkg}.values.toList()
        val line=row(parent)
        key(line,"Alerts  ·  "+items.size+if(alertOpen)"  ▴" else "  ▾","alerts",alertOpen){
            alertOpen=!alertOpen
            IslandAlerts.prefs(this).edit().putBoolean("expand",alertOpen).apply()
        }
        key(line,"Inbox","inbox"){launch(IslandAlerts.activity(this))}
        key(line,"Apps","apps"){launch(IslandAlerts.activity(this,1))}
        if(!alertOpen)return
        val actions=row(parent)
        key(actions,"Display","display"){launch(IslandAlerts.activity(this,2))}
        key(actions,"Access","access"){launch(IslandAlerts.activity(this,3))}
        if(IslandAlerts.on(this,"listen"))key(actions,if(IslandAlerts.on(this,"paused"))"Resume" else "Pause","silence"){
            IslandAlerts.set(this,"paused",!IslandAlerts.on(this,"paused"))
        }
        if(items.isEmpty()){
            parent.addView(text(if(!IslandAlerts.on(this,"floating"))"Floating alerts off" else IslandAlerts.title(this),13f,look.ink))
            return
        }
        alertPage=alertPage.coerceIn(0,(groups.size-1)/4)
        for(group in groups.drop(alertPage*4).take(4)){
            val first=group.first()
            val active=focusPackage==first.pkg
            val r=row(parent)
            val icon=ImageView(this)
            runCatching{icon.setImageDrawable(packageManager.getApplicationIcon(first.pkg))}
            r.addView(icon,LinearLayout.LayoutParams(px15(24),px15(24)))
            key(r,first.app+"    ·    "+group.size+if(active)"    ▴" else "    ▾","alert_"+first.pkg,active){
                focusPackage=if(active)null else first.pkg
                renderAlerts()
            }
            if(active){
                val summary=IslandAlerts.age(first.time)
                parent.addView(text("Latest  ·  "+summary+"    /    "+group.count{it.priority}+" important",12f,
                    IslandAlerts.colour(this,first.pkg)))
                val detail=row(parent)
                key(detail,"Read","read"){launch(IslandAlerts.activity(this,0,first.pkg))}
                key(detail,"Hide app","hide"){IslandAlerts.set(this,"app."+first.pkg,false)}
            }
        }
        if(groups.size>4){
            val pager=row(parent)
            if(alertPage>0)key(pager,"Previous","alertsPrev"){alertPage--;renderAlerts()}
            if((alertPage+1)*4<groups.size)key(pager,"Next","alertsNext"){alertPage++;renderAlerts()}
        }
    }
    private var open=false
    private var dragging=false
    private var stopped=false
    private var page=DevelopUgandaCameraPage.MAIN
    private var pulses:ValueAnimator?=null
    private var fx=0.5f
    private var fy=0f
    private var w=0
    private var h=0
    private var registered=false
    private var musicType=false
    private fun foreground(music:Boolean){
        if(Build.VERSION.SDK_INT>=34){
            val kind=android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE or
                (if(music)android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0)
            startForeground(15415,notification(),kind)
        }else if(Build.VERSION.SDK_INT>=29)startForeground(15415,notification(),if(music)android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0)
        else startForeground(15415,notification())
        musicType=music
    }
    private val music by lazy{IslandPlayer21(this,{state->
        if(visible && !stopped && musicType!=state)foreground(state)
    },{if(visible && !stopped)loop.post{updatePlayer()}})}
    private var playerTitle:TextView?=null
    private var progress:SeekBar?=null
    private var positionLabel:TextView?=null
    private var moving=false
    private var look=InterfaceSkin()
    private fun updatePlayer(){
        if(!visible || stopped)return
        playerTitle?.text=if(prefs.getBoolean("is15.privacy",true))"Music playing" else music.heading
        positionLabel?.text=music.clock()
        if(!moving)progress?.let{it.max=music.duration.coerceAtLeast(1);it.progress=music.position}
        shell.findViewWithTag<TextView>("float15_play21")?.text=if(music.playing || music.loading)"Pause" else "Play"
    }
    private fun player(parent:LinearLayout){
        playerTitle=text(if(prefs.getBoolean("is15.privacy",true))"Music playing" else music.heading,15f,look.accent).apply{tag="float15_title21";maxLines=2}
        parent.addView(playerTitle)
        if(prefs.getBoolean("is15.musicVisual",false)){
            parent.addView(text("▂ ▅ ▇ ▃ ▆ ▄ ▇ ▂ ▅ ▃ ▆ ▄",21f,look.accent).apply{
                tag="float15_musicVisual"
                contentDescription="Music activity, no playback controls"
            })
            return
        }
        if(IslandMusic21.queue(this).isNotEmpty()){
            if(option("time21")){
                val time=row(parent)
                progress=SeekBar(this).apply{
                    tag="float15_seek21";contentDescription="Seek track"
                    setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                        override fun onStartTrackingTouch(s:SeekBar){moving=true}
                        override fun onStopTrackingTouch(s:SeekBar){moving=false;music.seek(s.progress);updatePlayer()}
                        override fun onProgressChanged(s:SeekBar,v:Int,fromUser:Boolean){}
                    })
                }
                time.addView(progress,LinearLayout.LayoutParams(0,px15(40),1f))
                positionLabel=text("",12f,look.ink);time.addView(positionLabel)
            }
            val keys=row(parent)
            key(keys,"Previous","prev21"){music.move(-1)}
            key(keys,"Play","play21",true){if(music.playing || music.loading)music.pause() else music.play()}
            key(keys,"Next","next21"){music.move(1)}
        }
        val options=row(parent)
        key(options,"Choose songs","songs21"){launch(IslandDesk.intent(this,page,0).putExtra("pick21",true))}
        key(options,"Skin  /  "+IslandMusic21.skins[IslandMusic21.idx(this,"skin21",IslandMusic21.skins)],"skin21"){IslandMusic21.next(this,"skin21",IslandMusic21.skins)}
        val size=row(parent)
        key(size,"Width","width21"){IslandMusic21.next(this,"width21",IslandMusic21.widths)}
        key(size,"Open size","open21"){IslandMusic21.next(this,"open21",IslandMusic21.expanded)}
        key(size,"Height","height21"){IslandMusic21.next(this,"height21",IslandMusic21.heights)}
        updatePlayer()
    }
    private val listener=SharedPreferences.OnSharedPreferenceChangeListener { _,key ->
        if(visible && !stopped && !dragging && (key?.startsWith("is15.")==true || key=="current" || key?.startsWith("is17.")==true || key in listOf("expand","floating","motion","signals","speed","touch"))){
            loop.removeCallbacks(rebuild)
            loop.post(rebuild)
        }
    }
    private val rebuild=Runnable{
        if(visible && !stopped){
            page=IslandDesk.page(this)
            position()
            drawBar()
        }
    }
    private val screen=object:BroadcastReceiver(){
        override fun onReceive(c:Context,i:Intent){
            if(!visible)return
            if(i.action==android.media.AudioManager.ACTION_AUDIO_BECOMING_NOISY){music.pause();return}
            if(i.action==Intent.ACTION_SCREEN_OFF){
                open=false;focusPackage=null;heading.text="";alertHost?.removeAllViews();shell.visibility=View.GONE;loop.removeCallbacks(tick);pulses?.cancel()
            }else if(!keyguard.isKeyguardLocked){
                shell.visibility=View.VISIBLE;drawBar()
            }
        }
    }
    private fun option(id:String)=prefs.getBoolean("is15."+id,true)
    private fun position(){
        val suffix=if(resources.configuration.screenWidthDp>=600)"unfolded" else "folded"
        fx=prefs.getFloat("is15.$suffix.x",.5f).coerceIn(0f,1f)
        fy=prefs.getFloat("is15.$suffix.y",0f).coerceIn(0f,1f)
    }
    @Suppress("DEPRECATION")
    private fun notification():Notification {
        val m=getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val b=if(Build.VERSION.SDK_INT>=26){
            m.createNotificationChannel(NotificationChannel(CHANNEL,"Camera Island",NotificationManager.IMPORTANCE_LOW))
            Notification.Builder(this,CHANNEL)
        }else Notification.Builder(this)
        val flags=PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val settings=PendingIntent.getActivity(this,938,IslandDesk.intent(this,page,0),flags)
        val stop=PendingIntent.getService(this,939,Intent(this,CameraIslandService::class.java).setAction(STOP),flags)
        return b.setContentTitle("Camera Island").setContentText("Floating shortcuts are visible. Tap for settings.")
            .setSmallIcon(android.R.drawable.ic_menu_camera).setContentIntent(settings).setOngoing(true)
            .setVisibility(Notification.VISIBILITY_PRIVATE).addAction(android.R.drawable.ic_menu_close_clear_cancel,"Stop",stop).build()
    }
    private fun close(){stopped=true;remove();stopSelf()}
    @Suppress("DEPRECATION")
    override fun onStartCommand(i:Intent?,flags:Int,id:Int):Int {
        if(i==null || i.action==STOP || !Settings.canDrawOverlays(this)){close();return START_NOT_STICKY}
        if(visible){if(IslandInCallService.active()!=null){open=true;drawBar()};return START_NOT_STICKY}
        try{
            callStartedIsland=i.action=="du.phone.call"
            page=IslandDesk.page(this)
            position()
            foreground(false)
            val kind=if(Build.VERSION.SDK_INT>=26)WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE
            params=WindowManager.LayoutParams(-2,-2,kind,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT).apply{
                gravity=Gravity.TOP or Gravity.LEFT
                title="DU Camera Island"
                if(Build.VERSION.SDK_INT>=28)layoutInDisplayCutoutMode=WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_NEVER
            }
            shell=LinearLayout(this).apply{
                orientation=LinearLayout.VERTICAL
                elevation=0f
                addOnLayoutChangeListener{_,_,_,_,_,_,_,_,_->if(visible)place()}
            }
            wm.addView(shell,params)
            visible=true
            prefs.registerOnSharedPreferenceChangeListener(listener)
            InterfaceSkin.storage(this).registerOnSharedPreferenceChangeListener(listener)
            IslandAlerts.prefs(this).registerOnSharedPreferenceChangeListener(listener)
            IslandAlerts.subscribe(alertsChanged)
            val filter=IntentFilter(Intent.ACTION_SCREEN_OFF).apply{addAction(Intent.ACTION_SCREEN_ON);addAction(Intent.ACTION_USER_PRESENT);addAction(android.media.AudioManager.ACTION_AUDIO_BECOMING_NOISY)}
            if(Build.VERSION.SDK_INT>=33)registerReceiver(screen,filter,Context.RECEIVER_NOT_EXPORTED) else registerReceiver(screen,filter)
            registered=true
            drawBar()
        }catch(e:Exception){
            android.util.Log.w("DU_Island","Display unavailable",e)
            Toast.makeText(this,"Could not show Camera Island. Check display permission.",Toast.LENGTH_LONG).show()
            close()
        }
        return START_NOT_STICKY
    }
    private fun remove(){
        visible=false
        music.release()
        loop.removeCallbacksAndMessages(null)
        pulses?.cancel()
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
        InterfaceSkin.storage(this).unregisterOnSharedPreferenceChangeListener(listener)
        IslandAlerts.prefs(this).unregisterOnSharedPreferenceChangeListener(listener)
        IslandAlerts.unsubscribe(alertsChanged)
        if(registered){runCatching{unregisterReceiver(screen)};registered=false}
        if(::shell.isInitialized)runCatching{wm.removeViewImmediate(shell)}
        stopForeground(STOP_FOREGROUND_REMOVE)
    }
    override fun onDestroy(){queueWorker.shutdownNow();remove();super.onDestroy()}
    override fun onConfigurationChanged(newConfig:Configuration){super.onConfigurationChanged(newConfig);if(visible)loop.post(rebuild)}
    private fun limitX()=(w-params.width).coerceAtLeast(0)
    private fun limitY()=(h-shell.height-px15(12)).coerceAtLeast(0)
    private fun place(){
        val appCall=IslandAppCallState.stage in listOf(IslandAppCallState.Stage.RINGING,
            IslandAppCallState.Stage.CONNECTING,IslandAppCallState.Stage.ACTIVE)
        val snap=if(IslandInCallService.active()!=null || appCall)when(IslandPhone78.value(this,
            if(IslandInCallService.active()?.state==android.telecom.Call.STATE_RINGING ||
                IslandAppCallState.stage==IslandAppCallState.Stage.RINGING)"ringPosition" else "activePosition",
            IslandPhone78.value(this,"position","CENTRE"))){
            "LEFT"->"TOP LEFT";"RIGHT"->"TOP RIGHT";else->"TOP CENTRE"
        }else prefs.getString("is15.snap","TOP CENTRE")
        val x=when(snap){"TOP LEFT"->px15(12);"TOP RIGHT"->limitX()-px15(12);"TOP CENTRE"->limitX()/2;else->(limitX()*fx).roundToInt()}.coerceIn(0,limitX())
        val y=(if(snap=="FREE") (limitY()*fy).roundToInt() else 0)+px15(12)
        if(params.x!=x || params.y!=y){params.x=x;params.y=y;update()}
    }
    private fun update(){
        if(visible)try{wm.updateViewLayout(shell,params)}catch(e:RuntimeException){close()}
    }
    private fun launch(i:Intent){
        if(ModeFaces.session()!=null){
            Toast.makeText(this,"Finish the active recording before switching",Toast.LENGTH_SHORT).show()
            return
        }
        open=false
        drawBar()
        runCatching{startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))}
            .onFailure{Toast.makeText(this,"Open Develop Uganda to continue",Toast.LENGTH_SHORT).show()}
    }
    private fun launchCall(showPad:Boolean=false){
        runCatching{startActivity(Intent(this,IslandInCallActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra("showDialpad",showPad))}
    }
    private fun text(label:String,sz:Float,tint:Int=0xffedf5fe.toInt())=TextView(this).apply{
        text=label;textSize=sz;setTextColor(tint);gravity=Gravity.CENTER
        typeface=look.font(false);textSize=sz*look.size/100f
    }
    private fun row(host:LinearLayout)=LinearLayout(this).apply {
        gravity=Gravity.CENTER_VERTICAL
        host.addView(this,LinearLayout.LayoutParams(-1,-2))
    }
    private fun key(host:LinearLayout,s:String,id:String,selected:Boolean=false,fn:()->Unit){
        val item=text(s,13f,if(selected)SignalLights.MINT else 0xffe6f1ff.toInt()).apply{
            tag="float15_"+id
            isFocusable=true;isClickable=true
            background=CameraLayout21.face(this@CameraIslandService,selected,12,look)
            setTextColor(if(selected)look.accent else look.ink)
            minimumHeight=px15(48);setPadding(px15(3),px15(5),px15(3),px15(5))
            setOnClickListener{if(IslandInCallService.active()!=null)IslandPhone78.feedback(this)
                else if(IslandAlerts.on(this@CameraIslandService,"touch") && IslandOptions(prefs,page).on("haptic"))performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                fn()}
        }
        if(id=="meet80" || id=="dial76")item.mark82(id,look.accent,17)
        host.addView(item,LinearLayout.LayoutParams(0,-2,1f).apply{setMargins(px15(3),px15(3),px15(3),px15(3))})
    }
    private var lastTap76=0L
    private fun shortcut76():Boolean{
        val now=android.os.SystemClock.elapsedRealtime()
        val second=now-lastTap76 in 1L..350L
        lastTap76=if(second)0 else now
        if(!second || keyguard.isKeyguardLocked || ModeFaces.session()!=null)return false
        val route=IslandPhone78.value(this,"double76","Off")
        if(route=="Off")return false
        if(route=="DU call")launch(Intent(this,IslandLanCallActivity::class.java))
        else launch(Intent(this,DuPhone76::class.java).putExtra("tab",when(route){"Contacts"->1;"Recent"->2;else->0}))
        return true
    }
    private fun drag(bar:View){
        var x=0f;var y=0f;var left=0;var top=0;var moved=false
        val threshold=ViewConfiguration.get(this).scaledTouchSlop
        var held=false
        val hold=Runnable{held=true;if(!open)bar.performClick()}
        bar.setOnTouchListener{v,e->
            when(e.actionMasked){
                MotionEvent.ACTION_DOWN->{dragging=true;x=e.rawX;y=e.rawY;left=params.x;top=params.y;moved=false;held=false
                    bar.postDelayed(hold,ViewConfiguration.getLongPressTimeout().toLong())}
                MotionEvent.ACTION_CANCEL,MotionEvent.ACTION_POINTER_DOWN->{bar.removeCallbacks(hold);held=true;dragging=false}
                MotionEvent.ACTION_MOVE->{
                    val dx=e.rawX-x;val dy=e.rawY-y
                    if(abs(dx)+abs(dy)>threshold){moved=true;bar.removeCallbacks(hold)}
                    if(moved && option("drag")){
                        if(prefs.getString("is15.snap","TOP CENTRE")!="FREE")prefs.edit().putString("is15.snap","FREE").apply()
                        if(limitX()>0)fx=((left+dx)/limitX()).coerceIn(0f,1f)
                        if(limitY()>0)fy=((top+dy-px15(6))/limitY()).coerceIn(0f,1f)
                        place()
                    }
                }
                MotionEvent.ACTION_UP->{
                    bar.removeCallbacks(hold)
                    if(!held && !moved){if(!shortcut76())v.performClick()} else if(moved && option("drag")){
                        val suffix=if(resources.configuration.screenWidthDp>=600)"unfolded" else "folded"
                        prefs.edit().putFloat("is15.$suffix.x",fx).putFloat("is15.$suffix.y",fy).apply()
                    }
                    dragging=false
                }
            }
            true
        }
    }
    private fun drawBar(){
        if(!visible || stopped)return
        pulses?.cancel()
        loop.removeCallbacks(tick)
        shell.removeAllViews()
        readings=null;alertHost=null;signalLine=null
        val oldY=scroll25?.scrollY ?:0
        scroll25=null
        alertOpen=IslandAlerts.on(this,"expand")
        val move=IslandAlerts.on(this,"motion") && IslandOptions(prefs,page).on("motion") && SignalLights.motion(this)
        val cfg=resources.configuration
        w=px15(cfg.screenWidthDp).coerceAtMost(resources.displayMetrics.widthPixels)
        h=(px15(cfg.screenHeightDp)-px15(64)).coerceAtLeast(px15(120))
        music.sync();look=IslandMusic21.skin(this)
        playerTitle=null;progress=null;positionLabel=null;moving=false
        val call=IslandInCallService.active()
        val callSize=if(call!=null || IslandAppCallState.stage in listOf(IslandAppCallState.Stage.RINGING,
                IslandAppCallState.Stage.CONNECTING,IslandAppCallState.Stage.ACTIVE))
            IslandPhone78.value(this,"size.${IslandPhone78.shape(this)}",
                IslandPhone78.value(this,"size","STANDARD")) else prefs.getString("is15.size","STANDARD")
        val configured=when(callSize){
            "COMPACT"->if(open)280 else 180
            "EXPANDED"->if(open)420 else 300
            else->if(open)340 else 240
        }
        val span=if(prefs.contains("is15.size"))configured else if(open)IslandMusic21.dim(this,"open21",IslandMusic21.expanded) else IslandMusic21.dim(this,"width21",IslandMusic21.widths)
        val thickness=IslandMusic21.dim(this,"height21",IslandMusic21.heights)
        val appVoice=IslandAppCallState.stage==IslandAppCallState.Stage.ACTIVE
        val onCall=appVoice || call!=null
        val discreet=onCall && Data76.settings(this,"discreet",false) && !open
        val motion=if(onCall)IslandPhone78.value(this,"motion76","Wave") else "Pulse"
        val width76=when{
            discreet->174
            onCall && !open && Data76.settings(this,"resize") && !keyguard.isKeyguardLocked->{
                val name=if(call!=null)IslandPhone78.identity(this,call).name else IslandAppCallState.peerHandle
                (name.length*8+if(appVoice)201 else 164).coerceIn(214,386)
            }
            else->span
        }
        params.width=minOf(px15(width76),w-px15(12)).coerceAtLeast(1)
        shell.background=plate15(look.page,look.border,IslandMusic21.dim(this,"radius21",IslandMusic21.corners))
        val pad=px15(if(open)10 else 4)
        shell.setPadding(pad,0,pad,if(open)pad else 0)
        val bar=row(shell)
        bar.tag="float15_header"
        bar.minimumHeight=px15(thickness)
        bar.contentDescription=if(open)"Collapse Camera Island" else "Expand Camera Island"
        bar.isFocusable=true
        bar.setOnClickListener{
            if(IslandAlerts.on(this@CameraIslandService,"touch") && IslandOptions(prefs,page).on("haptic"))bar.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            open=!open;drawBar()
            if(move){
                shell.pivotY=0f;shell.scaleY=if(open).68f else .9f
                shell.animate().scaleY(1f).setDuration(IslandOptions(prefs,page).duration)
                    .setInterpolator(android.view.animation.OvershootInterpolator(IslandOptions(prefs,page).spring)).start()
            }
        }
        drag(bar)
        light=text("●",16f)
        bar.addView(light,LinearLayout.LayoutParams(px15(34),-2))
        heading=text("",if(thickness<45)12f else 14f,look.ink).apply{
            gravity=Gravity.START or Gravity.CENTER_VERTICAL;maxLines=if(thickness<45)1 else 2
            ellipsize=android.text.TextUtils.TruncateAt.END
        }
        IslandAlerts.moving(heading,move)
        if(appVoice && call==null && !discreet && motion=="Wave" && move)bar.addView(Wave76(this),LinearLayout.LayoutParams(px15(56),px15(28)))
        bar.addView(heading,LinearLayout.LayoutParams(0,-2,1f))
        bar.addView(text(if(open)"⌃" else "⌄",18f,look.accent),LinearLayout.LayoutParams(px15(31),px15(thickness)))
        if(motion!="Still" && option("animate") && move && Field58.on(this,page,"beacon61")){
            pulses=ValueAnimator.ofFloat(.55f,1f).apply{
                duration=if(motion=="Breathe")1700L else if(motion=="Pulse")650L else 950L;repeatMode=ValueAnimator.REVERSE;repeatCount=ValueAnimator.INFINITE
                addUpdateListener{
                    val v=it.animatedValue as Float;light.alpha=v
                    if(motion=="Slide")light.translationX=(v-.76f)*px15(26)
                    if(motion=="Breathe"){light.scaleX=v+.22f;light.scaleY=v+.22f}
                };start()
            }
        }
        if(open){
            val content=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
            val scroll=object:ScrollView(this){
                override fun onMeasure(widthMeasureSpec:Int,heightMeasureSpec:Int){
                    super.onMeasure(widthMeasureSpec,MeasureSpec.makeMeasureSpec((h-px15(thickness+26)).coerceAtLeast(px15(52)),MeasureSpec.AT_MOST))
                }
            }
            scroll.addView(content)
            shell.addView(scroll,LinearLayout.LayoutParams(-1,-2))
            scroll25=scroll
            content.addView(text("Floating Island  ·  Running",13f,SignalLights.MINT))
            if(Call76.rolling()){
                content.addView(text("Recording   ·   Mic   "+Call76.ownerLabel(),13f,warm76))
                if(Call76.canMute())key(row(content),"Mute video track","muteTake76"){
                    if(!Call76.muteTake(this))Toast.makeText(this,"Track unavailable",Toast.LENGTH_SHORT).show()
                    drawBar()
                }
            }
            if(call!=null)phonePanel(content,call)
            else if(IslandAppCallState.stage in listOf(IslandAppCallState.Stage.RINGING,
                    IslandAppCallState.Stage.CONNECTING,IslandAppCallState.Stage.ACTIVE))appCallPanel(content)
            val stopNow=row(content)
            key(stopNow,"Stop floating Island","persistentStop"){close()}
            if(IslandAlerts.on(this,"signals")){
                signalLine=text("",13f,look.accent).also{content.addView(it)}
            }
            val sizes=row(content)
            key(sizes,"Mini","mini26"){launch(IslandHub26.intent(this,2))}
            key(sizes,"Half","half26"){launch(IslandHub26.intent(this,3))}
            key(sizes,"Full","full26"){launch(IslandHub26.intent(this,4))}
            val phone=row(content)
            key(phone,if(dialOpen)"Dialler  ▴" else "Dialler  ▾","dialler",dialOpen){
                dialOpen=!dialOpen;drawBar()
            }
            key(phone,"Call settings","callSettings"){
                launch(Intent(this,IslandPhoneSettingsActivity::class.java))
            }
            val unsaved=WorkflowSetup.prefs(this).getString("phone74.unsaved","").orEmpty()
            if(call==null && unsaved.isNotBlank() && !keyguard.isKeyguardLocked){
                val save=row(content)
                key(save,"Save last caller","saveCaller"){
                    launch(Intent(Intent.ACTION_INSERT_OR_EDIT).setType(android.provider.ContactsContract.Contacts.CONTENT_ITEM_TYPE)
                        .putExtra(android.provider.ContactsContract.Intents.Insert.PHONE,unsaved))
                    WorkflowSetup.prefs(this).edit().remove("phone74.unsaved").apply()
                }
                key(save,"Dismiss","dismissCaller"){
                    WorkflowSetup.prefs(this).edit().remove("phone74.unsaved").apply();drawBar()
                }
            }
            if(dialOpen){
                val input=EditText(this).apply{
                    tag="float15_dialNumber";hint="Phone number";setSingleLine(true)
                    inputType=android.text.InputType.TYPE_CLASS_PHONE
                    setText(dialNumber);setSelection(length())
                    setTextColor(look.ink);setHintTextColor(look.accent)
                    background=CameraLayout21.face(this@CameraIslandService,false,look.corners,look)
                    setPadding(px15(9),px15(5),px15(9),px15(5))
                    addTextChangedListener(object:android.text.TextWatcher{
                        override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){}
                        override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){dialNumber=s.toString()}
                        override fun afterTextChanged(s:android.text.Editable?){}
                    })
                }
                content.addView(input,LinearLayout.LayoutParams(-1,px15(48)))
                for(digits in listOf("123","456","789","*0#")){
                    val dialRow=row(content)
                    for(digit in digits)key(dialRow,digit.toString(),"dial$digit"){
                        input.append(digit.toString())
                    }
                }
                val dialActions=row(content)
                key(dialActions,"⌫","dialDelete"){
                    val e=input.text;if(e.isNotEmpty())e.delete(e.length-1,e.length)
                }
                key(dialActions,"Contacts","dialContacts"){
                    launch(Intent(this,IslandContactsSearch68Activity::class.java))
                }
                val people=row(content)
                key(people,"★ Favourites","dialStars"){
                    launch(Intent(this,IslandContactsSearch68Activity::class.java).putExtra("favourites",true).putExtra("query",""))
                }
                key(people,"Full dialler","dialFull"){
                    launch(Intent(this,DuPhone76::class.java).putExtra("number",dialNumber))
                }
                key(people,"DU Voice","dialApp"){launch(Intent(this,IslandLanCallActivity::class.java).putExtra("target",dialNumber).putExtra("page","voice84"))}
                key(row(content),"DU Video","video84"){launch(Intent(this,IslandLanCallActivity::class.java).putExtra("target",dialNumber).putExtra("page","video84"))}
                key(row(content),"Meetings   ·   Tasks","meet80"){launch(MeetingReminder80.open(this))}
                key(dialActions,"Call","dialCall"){
                    val value=dialNumber.trim()
                    if(value.isNotEmpty() && value.matches(Regex("[+0-9*#() .-]{1,32}")))
                        launch(Intent(this,DuPhone76::class.java).putExtra("number",value))
                    else input.error="Enter a valid number"
                }
            }
            alertHost=LinearLayout(this).apply{
                orientation=LinearLayout.VERTICAL
                background=plate15(look.panel,look.border,look.corners)
                setPadding(px15(5),px15(4),px15(5),px15(6))
            }.also{content.addView(it)}
            renderAlerts()
            if(oldY>0)scroll.post{scroll.scrollTo(0,oldY)}
            if(option("player21"))player(content)
            if(option("readings")){
                readings=text("",13f,SignalLights.ICE).apply{setPadding(0,0,0,px15(10))}
                content.addView(readings)
            }
            for(group in DevelopUgandaCameraPage.entries.chunked(3)){
                val buttons=row(content)
                for(p in group)key(buttons,IslandDesk.name(p),"cam"+p.ordinal,p==page){
                    page=p;IslandDesk.save(this,p);drawBar()
                }
            }
            val camera=row(content)
            key(camera,"Photo","photo"){launch(ModeManager.intent(this,page,ShootMode.PHOTO))}
            key(camera,"Video","video"){launch(ModeManager.intent(this,page,ShootMode.VIDEO))}
            key(camera,"Pro video","pro"){launch(ModeManager.intent(this,page,ShootMode.PRO_VIDEO))}
            val controls=row(content)
            key(controls,"Clarity","clarity"){launch(IslandDesk.intent(this,page,1))}
            if(option("motion16"))key(controls,"Motion","motion"){launch(IslandDesk.intent(this,page,3))}
            key(controls,"Shot path","path"){launch(IslandDesk.intent(this,page,2))}
            if(option("route"))key(controls,"Review","review"){launch(IslandDesk.intent(this,page,2).putExtra("review15",true))}
            if(option("tools")){
                val tools=row(content)
                key(tools,"Health","health"){launch(Intent(this,DevelopUgandaCameraHealthActivity::class.java))}
                key(tools,"Run sheet","plan"){launch(Intent(this,ProductionRunSheetActivity::class.java))}
                key(tools,"Director","director"){launch(Intent(this,LocalDirectorMonitor::class.java))}
            }
            val bottom=row(content)
            key(bottom,"Settings","settings"){launch(IslandDesk.intent(this,page,0))}
            key(bottom,"Stop island","stop"){close()}
        }
        update()
        place()
        tick.run()
    }
    private fun phonePanel(host:LinearLayout,call:android.telecom.Call){
        val identity=IslandPhone78.identity(this,call)
        val privateName=IslandPhone78.boolean(this,"privacy",true) && keyguard.isKeyguardLocked
        val name=if(privateName)"Incoming call" else identity.name
        val head=row(host)
        head.setOnClickListener{startActivity(Intent(this,DuRing76::class.java).putExtra("live",true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))}
        if(Call76.warn(this))host.addView(text("Answering may interrupt your video",13f,warm76))
        if(IslandPhone78.boolean(this,"photo",true) && !privateName && identity.photo!=null){
            val photo=ImageView(this).apply{setImageURI(identity.photo);scaleType=ImageView.ScaleType.CENTER_CROP}
            head.addView(photo,LinearLayout.LayoutParams(px15(42),px15(42)))
        }
        val tint=if(privateName)look.accent else DuDirectory.colour(IslandPhone67.get(this,"colour",identity.number),look.accent)
        head.addView(text("$name · ${IslandPhone78.state(call)}",15f,tint),
            LinearLayout.LayoutParams(0,px15(48),1f))
        host.addView(text((if(privateName)"Private number" else identity.number)+"  ·  "+IslandPhone78.sim(this,call),12f,look.ink))
        if(Build.VERSION.SDK_INT>=30 && !privateName)
            host.addView(text(IslandPhone67.verification(call.details.callerNumberVerificationStatus),11f,look.ink))
        if(Build.VERSION.SDK_INT>=31 && !privateName){
            val supplied=call.details.extras?.getParcelable<android.net.Uri>(
                android.telecom.TelecomManager.EXTRA_PICTURE_URI)
            if(supplied!=null)host.addView(ImageView(this).apply{
                runCatching{setImageURI(supplied)}
                contentDescription="Picture supplied with this call"
                scaleType=ImageView.ScaleType.CENTER_INSIDE
            },LinearLayout.LayoutParams(-1,px15(110)))
        }
        if(!privateName){
            val group=IslandPhone67.get(this,"group",identity.number)
            if(group.isNotBlank())host.addView(text("Group · $group",11f,look.ink))
            val subject=call.details.extras?.getString(android.telecom.TelecomManager.EXTRA_CALL_SUBJECT).orEmpty()
            if(subject.isNotBlank())host.addView(text("Purpose · $subject",11f,look.accent))
        }
        IslandInCallService.current?.diagnostics()?.lastOrNull()?.let{
            host.addView(text("Call diagnostic · $it",11f,look.accent))
        }
        val configure=row(host)
        key(configure,"Call options","callOptions"){
            launch(Intent(this,IslandPhoneSettingsActivity::class.java))
        }
        val service=IslandInCallService.current
        if(call.state==android.telecom.Call.STATE_RINGING){
            host.addView(text("Ringing · ${IslandPhone69.ringingSeconds(call)} s",12f,look.ink).apply{tag="float15_ringTimer"})
            val actions=row(host)
            phoneAction(actions,"Answer","answer",true){if(Call76.warn(this))launchCall() else call.answer(0)}
            phoneAction(actions,"Decline","decline",false){call.reject(false,null)}
            val other=row(host)
            key(other,"Silence","silence"){service?.silenceCallRinger()}
            key(other,"Full screen","callScreen"){launchCall()}
        }else{
            val status=row(host)
            key(status,"${IslandPhone78.duration(call)} · ${service?.endpoint() ?: "Phone"}","callStatus"){
                launchCall()
            }
            val control=row(host)
            key(control,if(service?.isMuted()==true)"Unmute" else "Mute","callMute",service?.isMuted()==true){
                service?.setMuted(service.isMuted().not())
            }
            key(control,"Speaker","callSpeaker"){
                service?.route(android.telecom.CallEndpoint.TYPE_SPEAKER)
            }
            key(control,if(callPadOpen)"Hide keys" else "Keypad","callKeypad"){
                callPadOpen=!callPadOpen;drawBar()
            }
            val audio=row(host)
            key(audio,"Earpiece","callEarpiece"){
                service?.route(android.telecom.CallEndpoint.TYPE_EARPIECE)
            }
            if(Build.VERSION.SDK_INT>=34 && service?.endpoints?.any{
                    it.endpointType==android.telecom.CallEndpoint.TYPE_BLUETOOTH}==true){
                key(audio,"Bluetooth","callBluetooth"){
                    service.endpoints.firstOrNull{it.endpointType==android.telecom.CallEndpoint.TYPE_BLUETOOTH}
                        ?.let{target->service.requestCallEndpointChange(target,mainExecutor,
                            object:android.os.OutcomeReceiver<Void,android.telecom.CallEndpointException>{
                                override fun onResult(result:Void?){}
                                override fun onError(error:android.telecom.CallEndpointException){}
                            })}
                }
            }
            val other=row(host)
            if(call.state==android.telecom.Call.STATE_ACTIVE && call.details.can(android.telecom.Call.Details.CAPABILITY_HOLD))
                key(other,"Hold","callHold"){call.hold()}
            if(call.state==android.telecom.Call.STATE_HOLDING)key(other,"Resume","callResume"){call.unhold()}
            if(call.state==android.telecom.Call.STATE_ACTIVE &&
                !call.details.can(android.telecom.Call.Details.CAPABILITY_HOLD))
                host.addView(text("Hold unavailable on this call",11f,look.ink))
            key(other,"Full screen","callScreen"){launchCall()}
            key(other,"End","callEnd",true){call.disconnect()}
            if(callPadOpen){
                for(line in listOf("123","456","789","*0#")){
                    val pad=row(host)
                    for(c in line)key(pad,c.toString(),"tone$c"){
                        call.playDtmfTone(c);loop.postDelayed({call.stopDtmfTone()},170)
                    }
                }
            }
        }
        IslandInCallService.current?.calls?.filter{it!==call && it.state!=android.telecom.Call.STATE_DISCONNECTED}
            ?.take(2)?.forEach{other->
                val card=row(host)
                val second=IslandPhone78.identity(this,other)
                key(card,"${second.name} · ${IslandPhone78.state(other)} · ${IslandPhone78.sim(this,other)}","callSecond"){
                    launchCall()
                }
                if(other.state==android.telecom.Call.STATE_RINGING){
                    host.addView(text("Waiting · ${if(privateName)"Private number" else second.number} · ${IslandPhone69.ringingSeconds(other)} s",11f,look.ink))
                    key(card,"Answer","secondAnswer"){if(Call76.warn(this))launchCall() else other.answer(0)}
                    key(card,"Decline","secondDecline"){other.reject(false,null)}
                }
            }
    }
    private fun appCallPanel(host:LinearLayout){
        val stage=IslandAppCallState.stage
        val privateName=IslandPhone78.boolean(this,"privacy",true) && keyguard.isKeyguardLocked
        val who=if(privateName)"Private caller" else IslandAppCallState.displayName.ifBlank { IslandAppCallState.peerHandle }
        host.addView(text("DU app call · "+stage.name.lowercase()+"   ›",15f,look.accent).apply{
            setOnClickListener{startActivity(Intent(this@CameraIslandService,DuRing76::class.java).putExtra("live",true).putExtra("app",true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))}
        })
        if(!privateName && IslandPhone78.boolean(this,"photo",true)) IslandAppCallState.photo?.let { bitmap ->
            host.addView(ImageView(this).apply { setImageBitmap(bitmap); scaleType=ImageView.ScaleType.CENTER_CROP },
                LinearLayout.LayoutParams(px15(52),px15(52)))
        }
        if(!privateName && stage==IslandAppCallState.Stage.ACTIVE){
            host.addView(VideoTile78(this),LinearLayout.LayoutParams(-1,px15(144)))
        }
        val contact=if(privateName)null else DuDirectory.number(this,IslandAppCallState.peerHandle)
        host.addView(text("Caller · $who",14f,contact?.let{DuDirectory.colour(IslandPhone67.get(this,"colour",it),look.ink)} ?: look.ink))
        if(!privateName) {
            host.addView(text("Account · ${IslandAppCallState.peerHandle}",12f,look.ink))
            host.addView(text("Purpose · ${IslandAppCallState.callPurpose.ifBlank { "Not supplied" }}",12f,look.ink))
            if(IslandAppCallState.purposeStatus.isNotBlank())host.addView(text(IslandAppCallState.purposeStatus,12f,look.accent))
        }
        IslandAppCallState.diagnostic.takeIf{it.isNotBlank()}?.let{
            host.addView(text(it,11f,look.ink))
        }
        val actions=row(host)
        if(stage==IslandAppCallState.Stage.RINGING){
            val seconds=((System.currentTimeMillis()-IslandAppCallState.ringingAt)/1000).coerceAtLeast(0)
            host.addView(text("Ringing · ${seconds}s",14f,look.ink))
            phoneAction(actions,"Answer","appAnswer",true){
                if(Call76.warn(this) || !IslandAppCallState.answer())
                    startActivity(Intent(this,IslandLanCallActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP))
            }
            phoneAction(actions,"Decline","appDecline",false){IslandAppCallState.decline()}
            phoneAction(row(host),"Silence ringtone","appSilence",false){IslandAppCallState.silence()}
        }else{
            val elapsed=IslandAppCallState.startedAt.takeIf{it>0L}?.let{
                ((System.currentTimeMillis()-it)/1000).coerceAtLeast(0L)}
            host.addView(text(if(elapsed!=null)"Voice connected · ${elapsed/60}:${(elapsed%60).toString().padStart(2,'0')}" else "Connecting media…",17f,look.ink))
            host.addView(text("Audio · ${IslandAppCallState.audioRoute} · Microphone ${if(IslandAppCallState.muted)"muted" else "on"}",12f,look.ink))
            host.addView(text("Control · ${IslandAppCallState.controlDevice}",11f,look.ink))
            phoneAction(actions,"Open call","appOpen",false){launch(Intent(this,IslandLanCallActivity::class.java))}
            phoneAction(row(host),if(IslandAppCallState.muted)"Unmute" else "Mute","appMute",false){IslandAppCallState.toggleMute()}
            phoneAction(row(host),"Speaker","appSpeaker",false){IslandAppTelecomService.current?.requestRoute("speaker")}
            phoneAction(row(host),"Bluetooth","appBluetooth",false){IslandAppTelecomService.current?.requestRoute("bluetooth")}
            phoneAction(row(host),"Keypad","appKeypad",false){launch(Intent(this,IslandLanCallActivity::class.java))}
            host.addView(text("App-call keypad tones, Hold, Swap and Merge require a compatible call path.",11f,look.ink))
            phoneAction(row(host),"End call","appEnd",true){IslandAppCallState.end()}
        }
    }
    private fun phoneAction(parent:LinearLayout,label:String,id:String,primary:Boolean,action:()->Unit){
        val button=text(label,15f,if(primary)look.accent else look.ink).apply{
            tag="float15_call_$id";isFocusable=true;isClickable=true;minimumHeight=px15(58)
            background=CameraLayout21.face(this@CameraIslandService,primary,12,look)
        }
        val gesture=IslandPhone78.value(this,"answerGesture","TAP")
        if(id!="answer" && id!="appAnswer" || gesture=="TAP")button.setOnClickListener{IslandPhone78.feedback(button);action()}
        else if(gesture=="HOLD"){
            button.setOnClickListener{Toast.makeText(this,"Hold to answer",Toast.LENGTH_SHORT).show()}
            button.setOnLongClickListener{button.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);action();true}
        }else{
            var start=0f
            button.setOnTouchListener{_,e->when(e.actionMasked){
                MotionEvent.ACTION_DOWN->{start=e.rawX;true}
                MotionEvent.ACTION_UP->{if(abs(e.rawX-start)>px15(64)){IslandPhone78.feedback(button);action()}else
                    Toast.makeText(this,"Swipe to answer",Toast.LENGTH_SHORT).show();true}
                else->true
            }}
        }
        parent.addView(button,LinearLayout.LayoutParams(0,-2,1f).apply{setMargins(px15(3),px15(3),px15(3),px15(3))})
    }
    @Volatile private var queueSnapshot=listOf<DevelopUgandaQueuedDelivery>()
    private val queueWorker=java.util.concurrent.Executors.newSingleThreadExecutor()
    private val tick=object:Runnable{
        override fun run(){
            if(!visible || stopped)return
            if(!Settings.canDrawOverlays(this@CameraIslandService)){close();return}
            val currentCall=IslandInCallService.active()
            val appStage=IslandAppCallState.stage
            if(appStage!=lastAppStage && currentCall==null){
                lastAppStage=appStage
                if(appStage==IslandAppCallState.Stage.RINGING){
                    if(!appBefore){appBefore=true;appWasExpanded=open}
                    open=true;drawBar();return
                }
                if(appStage==IslandAppCallState.Stage.IDLE || appStage==IslandAppCallState.Stage.SERVER_PAIRED){
                    if(appBefore){appBefore=false;open=appWasExpanded;drawBar();return}
                }else if(appBefore){drawBar();return}
            }
            val audioKey=listOf(IslandAppCallState.audioRoute,IslandAppCallState.controlDevice,
                IslandAppCallState.muted,IslandAppCallState.diagnostic).joinToString()
            if(audioKey!=lastAudio){
                lastAudio=audioKey
                if(open && appStage==IslandAppCallState.Stage.ACTIVE && currentCall==null){drawBar();return}
            }
            val callKey=currentCall?.let{System.identityHashCode(it).toString()+":"+it.state}.orEmpty()
            if(callKey!=lastCallState){
                lastCallState=callKey
                if(currentCall!=null){
                    if(!phoneBefore){phoneBefore=true;phoneWasExpanded=open}
                    if(currentCall.state==android.telecom.Call.STATE_RINGING){open=true;phoneRinging=true}
                    else if(phoneRinging && currentCall.state==android.telecom.Call.STATE_ACTIVE){
                        phoneRinging=false
                        val delay=IslandPhone78.value(this@CameraIslandService,"collapseDelay","3")
                            .toLongOrNull()?.coerceIn(0,30) ?:3L
                        loop.postDelayed({if(IslandInCallService.active()?.state==android.telecom.Call.STATE_ACTIVE &&
                            visible){open=false;drawBar()}},delay*1000)
                    }
                }else if(phoneBefore){
                    phoneBefore=false;phoneRinging=false
                    loop.post {if(IslandInCallService.active()==null && visible){
                        if(callStartedIsland)close() else{open=phoneWasExpanded;drawBar()}
                    }}
                }
                if(currentCall!=null){drawBar();return}
            }
            if(!IslandAlerts.unlocked(this@CameraIslandService)){shell.visibility=View.GONE;pulses?.cancel();return}
            // During an active preview only the in-camera island should receive gestures.
            if((LiveIsland.inViewfinder() || ModeFaces.session()!=null) && (music.playing || music.loading))music.pause()
            if(LiveIsland.inViewfinder() || IslandHub26.showing>0){
                shell.visibility=View.INVISIBLE
                loop.postDelayed(this,450L)
                return
            }
            if(shell.visibility!=View.VISIBLE)shell.visibility=View.VISIBLE
            val live=ModeFaces.session()
            val sample=SignalLights.read(this@CameraIslandService)
            val flag=sample.light(live!=null,0)
            light.setTextColor(flag.second)
            val time=SystemClock.elapsedRealtime()
            val metric=when(val choice=prefs.getInt("is15.metric",4)){in 0..3->choice;else->((time/6000)%4).toInt()}
            val display=when(metric){0->sample.power;1->sample.space;2->sample.thermal;else->android.text.format.DateFormat.getTimeFormat(this@CameraIslandService).format(java.util.Date())}
            val line=if(live!=null){
                val t=((time-live.since)/1000).coerceAtLeast(0)
                val minutes=(getExternalFilesDir(null)?.usableSpace ?: filesDir.usableSpace)/9_000_000L/60L
                "Running · REC Video · "+IslandDesk.name(live.page)+String.format(Locale.US,"   %02d:%02d",t/60,t%60)+
                    " · ≈${minutes}m at 72 Mbps"
            } else "Running · "+IslandDesk.name(page)+"    ·    "+display
            val rules=IslandOptions(prefs,page)
            if(rules.on("jobs") && rules.on("uploads") && !queueWorker.isShutdown)
                queueWorker.execute{queueSnapshot=DevelopUgandaDeliveryQueue.items(applicationContext)}
            val queue54=InterviewQueue49.state(this@CameraIslandService)
            val job54=queue54.getString("latest",null)
            val pct54=queue54.getInt(job54+"percent",-1)
            val pending54=if(rules.on("jobs") && job54!=null && pct54 in 0..99)
                listOf("Video export    "+pct54+"%  "+queue54.getString(job54+"eta","").orEmpty()) else emptyList()
            val tasks=pending54+IslandActivityCentre.lines(page,rules,queueSnapshot)+StudioLive19.dashboard(this@CameraIslandService,page,queueSnapshot,time)
            updatePlayer()
            val alert=if(live==null && flag.second!=SignalLights.RED) IslandAlerts.ticker(this@CameraIslandService,time) else null
            val caller=IslandInCallService.active()
            val compact76=Data76.settings(this@CameraIslandService,"discreet",false) && !open
            val meeting80=if(live==null)MeetingReminder80.countdown(this@CameraIslandService) else null
            val caption=if(caller!=null){
                val name=if(compact76 || keyguard.isKeyguardLocked)"" else IslandPhone78.identity(this@CameraIslandService,caller).name+" · "
                val mic=if(IslandInCallService.current?.isMuted()==true)"Muted" else if(caller.state==android.telecom.Call.STATE_ACTIVE)"Mic" else "Call"
                name+IslandPhone78.duration(caller)+" · "+mic
            }else if(appStage in listOf(IslandAppCallState.Stage.RINGING,IslandAppCallState.Stage.CONNECTING,IslandAppCallState.Stage.ACTIVE)){
                val who=if(compact76 || keyguard.isKeyguardLocked)"" else IslandAppCallState.peerHandle+" · "
                if(appStage==IslandAppCallState.Stage.ACTIVE){
                    who+Rules76.clock(System.currentTimeMillis()-IslandAppCallState.startedAt)+if(IslandAppCallState.muted)" · Muted" else " · Mic"
                }else who+appStage.name.lowercase()
            }else meeting80 ?: alert ?: if(live==null && music.playing && option("name21"))
                "♫   "+if(prefs.getBoolean("is15.privacy",true))"Music playing" else music.heading
                else if(live==null && tasks.isNotEmpty())tasks[((time/4500)%tasks.size).toInt()] else line
            if(heading.text!=caption)heading.text=caption
            if(caller!=null)light.setTextColor(if(caller.state==android.telecom.Call.STATE_RINGING)SignalLights.GOLD else SignalLights.MINT)
            else if(appStage==IslandAppCallState.Stage.RINGING)light.setTextColor(SignalLights.GOLD)
            else if(appStage==IslandAppCallState.Stage.ACTIVE)light.setTextColor(SignalLights.MINT)
            shell.findViewWithTag<TextView>("float15_ringTimer")?.text=caller?.takeIf{
                it.state==android.telecom.Call.STATE_RINGING}?.let{"Ringing · ${IslandPhone69.ringingSeconds(it)} s"}
            shell.findViewWithTag<TextView>("float15_callStatus")?.text=caller?.let{
                "${IslandPhone78.duration(it)} · ${IslandInCallService.current?.endpoint() ?: "Phone"}"
            }
            shell.findViewWithTag<TextView>("float15_musicVisual")?.let{visual->
                val symbols=listOf("▁","▂","▃","▄","▅","▆","▇","█")
                visual.text=if(!music.playing)"▁ ▁ ▁ ▁ ▁ ▁ ▁ ▁ ▁ ▁ ▁ ▁"
                    else music.levels?.joinToString(" "){symbols[it.coerceIn(symbols.indices)]} ?: "Audio visual unavailable"
            }
            if(alert!=null){
                val sources=IslandAlerts.visible(this@CameraIslandService).filterNot{IslandAlerts.quiet(this@CameraIslandService,it.pkg)}
                val source=sources.firstOrNull{alert.startsWith(it.app)}
                light.setTextColor(if(source!=null)IslandAlerts.colour(this@CameraIslandService,source.pkg) else look.accent)
            }else if(live==null && tasks.isNotEmpty())light.setTextColor(SignalLights.ICE)
            val rich61=Field58.on(this@CameraIslandService,page,"island61")
            if(rich61){
                val data=IslandSignals61.read(sample,rules)
                signalLine?.text=IslandSignals61.summary(data)
                signalLine?.contentDescription=data.joinToString(", "){it.title+" "+it.value}
                if(alert==null && live==null && tasks.isEmpty() && !music.playing && flag.second!=SignalLights.RED && flag.second!=SignalLights.GOLD)
                    light.setTextColor(SignalPanel61.mint)
            }else signalLine?.text="●  "+sample.power+"    ●  "+sample.space+"    ●  "+sample.thermal
            signalLine?.setTextColor(if(flag.second==SignalLights.RED || flag.second==SignalLights.GOLD)flag.second else look.accent)
            light.contentDescription=flag.first
            readings?.text=if(rich61 && signalLine!=null)tasks.joinToString("\n") else
                "Power "+sample.power+"    /    "+sample.space+" free    /    "+sample.thermal+tasks.joinToString(""){"\n"+it}
            loop.postDelayed(this,if(music.playing)500L else if(live!=null || tasks.isNotEmpty())1000L else 1200L)
        }
    }
}
