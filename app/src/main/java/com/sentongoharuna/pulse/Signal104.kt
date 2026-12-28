package com.sentongoharuna.pulse

import android.app.*
import android.appwidget.AppWidgetManager
import android.content.*
import android.graphics.*
import android.net.*
import android.os.*
import android.telecom.Call
import android.view.View
import android.widget.RemoteViews
import androidx.work.*
import java.util.Locale
import java.util.concurrent.TimeUnit

/** Estimates, device counters and reachability have different meanings. Never turn one into another. */
internal data class Link104(
    val route:String, val status:String, val metered:Boolean=false, val saver:Boolean=false,
    val downK:Int=0,val upK:Int=0,val dbm:Int?=null,val handle:Long=0,val cell:Int?=null
){
    val down get()=speed(downK)
    val up get()=speed(upK)
    val billing get()=if(handle==0L)"No cost estimate" else if(metered)"Metered" else "Unmetered"
    val policy get()=if(saver)"Data Saver restricted" else "Background data allowed"
    val signal get()=cell?.let{"Mobile  ·  $it of 4"}?:dbm?.let{"Wi-Fi  ·  $it dBm"}?:"Signal unavailable"
    fun light(call:String="",feed:String=""):Pair<String,Int> = when{
        call=="RINGING" -> "RINGING" to 0xffff82cd.toInt()
        call.isNotEmpty() -> call to 0xff6bc7ff.toInt()
        status=="Offline" -> "OFFLINE" to 0xffff737e.toInt()
        status=="Unknown" -> "UNKNOWN" to 0xffc2d0db.toInt()
        status!="Online" -> status.uppercase(Locale.US) to 0xffffc766.toInt()
        feed=="SYNC" -> feed to 0xffac86ff.toInt()
        feed=="TRANSFER" -> feed to 0xff40ebff.toInt()
        feed=="ALERT" -> feed to 0xffff737e.toInt()
        feed in listOf("SAVED","PARTIAL","STALE","NO FEED") -> feed to 0xffffc766.toInt()
        feed.isNotEmpty() -> feed to 0xff84c7ff.toInt()
        saver -> "SAVER" to 0xffffc766.toInt()
        metered -> "METERED" to 0xffc2a2ff.toInt()
        else -> "ONLINE" to 0xff59f5ba.toInt()
    }
    fun explain(state:String,mode:Int,summary:String=""):String=when(state){
        "OFFLINE"->"No link · check Wi-Fi or data"
        "UNKNOWN"->"Route unknown · tap to check"
        "SIGN IN"->"Network needs sign-in"
        "LOCAL ONLY"->"Local link · no internet"
        "UNVERIFIED"->"Internet not confirmed"
        "TRANSFER"->"Sending or receiving a file"
        "SYNC"->"Fetching new reports"
        "ALERT"->"Priority report · check source"
        "PARTIAL"->"Some sources did not respond"
        "SAVED","STALE"->"Saved data · refresh to check"
        "NO FEED"->"No reports · check Setup"
        "SAVER"->"Data Saver · updates may wait"
        "METERED"->"Data charges may apply"
        "IN CALL"->"Connected · open call controls"
        "DIALING"->"Waiting for connection"
        "RINGING"->"Incoming call · open Phone"
        "ON HOLD"->"Call paused · return to Phone"
        else->summary.ifBlank{when(mode){
            0,9->"Tap a name to open a contact"
            1->"Edit to set message privacy"
            2->"Edit to change time zones"
            3->"Tap a mode to open its camera"
            4->"Check shots before recording"
            5->"Review battery and storage"
            6->"Edit to choose a weather city"
            7->"Use arrows to switch pages"
            8->"Calls use the selected route"
            10->"Tap a row for call options"
            11->"Tap the light for live traffic"
            else->"Tap the light for network data"
        }}
    }
    companion object{
        fun speed(k:Int)=when{
            k<=0 -> "Unavailable"
            k<1000 -> "$k kbps"
            k>=1000000 -> String.format(Locale.US,"%.2f Gbps",k/1e6)
            else -> String.format(Locale.US,"%.1f Mbps",k/1000.0)
        }
        fun volume(n:Long)=when{
            n<0->"Unavailable"
            n<1000->"$n B"
            n<1000000->String.format(Locale.US,"%.1f kB",n/1e3)
            n<1000000000->String.format(Locale.US,"%.1f MB",n/1e6)
            else->String.format(Locale.US,"%.2f GB",n/1e9)
        }
        fun rate(a:Long,b:Long,ms:Long):Long? =
            if(a<0 || b<a || ms !in 250L..5000L)null else ((b-a)*1000.0/ms).toLong()
        fun read(c:Context):Link104=runCatching{
            val cm=c.getSystemService(ConnectivityManager::class.java)
            val saver=cm.restrictBackgroundStatus==ConnectivityManager.RESTRICT_BACKGROUND_STATUS_ENABLED
            val net=cm.activeNetwork?:return Link104("No link","Offline",saver=saver)
            val n=cm.getNetworkCapabilities(net)?:return Link104("Network","Unknown")
            val route=when{
                n.hasTransport(NetworkCapabilities.TRANSPORT_VPN)->"VPN"
                n.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)->"Wi-Fi"
                n.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)->"Mobile"
                n.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)->"Ethernet"
                n.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH)->"Bluetooth"
                else->"Network"
            }
            val status=when{
                n.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL)->"Sign in"
                n.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)->"Online"
                n.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)->"Unverified"
                else->"Local only"
            }
            val dbm=if(Build.VERSION.SDK_INT>=29 && route=="Wi-Fi")n.signalStrength.takeIf{it in -126..-1} else null
            val cell=if(route=="Mobile" && Build.VERSION.SDK_INT>=28)runCatching{
                c.getSystemService(android.telephony.TelephonyManager::class.java).signalStrength?.level?.takeIf{it in 1..4}
            }.getOrNull() else null
            Link104(route,status,!n.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED),saver,
                n.linkDownstreamBandwidthKbps,n.linkUpstreamBandwidthKbps,dbm,net.networkHandle,cell)
        }.getOrDefault(Link104("Network","Unknown"))
    }
}

internal object Signal104{
    private val handler by lazy{Handler(Looper.getMainLooper())}
    @Volatile private var callback:ConnectivityManager.NetworkCallback?=null
    @Volatile private var last:Link104?=null
    private var task:Runnable?=null

    /** Transparent outline only. Legacy field panels keep their own data, colours and lamps. */
    fun edge(c:Context,v:RemoteViews,ink:Int,compactBitmap:Boolean=false){
        // Keep the six responsive Calls sizes under Android's shared memory cap.
        val b=Bitmap.createBitmap(if(compactBitmap) 180 else 300,if(compactBitmap) 110 else 184,Bitmap.Config.ARGB_8888)
        val cv=Canvas(b)
        cv.scale(b.width/300f,b.height/184f)
        val style=Alien105.ambient(c,Rings104.read(c))
        val outline=style.width>0 && style.opacity>0
        v.setViewVisibility(R.id.signal_edge,if(style.alien || outline || style.circuit || style.theme!=0)View.VISIBLE else View.GONE)
        if(!style.alien && !outline && !style.circuit && style.theme==0)return
        val tint=Tiles106.colours[style.theme]
        if(style.theme!=0){
            val wash=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=tint;alpha=if(style.theme==6)6 else 18}
            cv.drawRoundRect(3f,3f,297f,181f,20f,20f,wash)
        }
        Alien105.glass(cv,RectF(3f,3f,297f,181f),20f,tint,style,125)
        if(style.circuit)Orbit107.bezel(cv,300f,184f,tint)
        if(!outline){v.setImageViewBitmap(R.id.signal_edge,b);return}
        val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{this.style=Paint.Style.STROKE;color=style.border(ink)}
        for(i in 3 downTo 1){
            p.strokeWidth=style.stroke*.675f*i;p.alpha=if(i==1)style.alpha else style.glow*style.alpha/(100*i)
            cv.drawRoundRect(3f,3f,297f,181f,20f,20f,p)
        }
        v.setImageViewBitmap(R.id.signal_edge,b)
    }

    fun lamp(colour:Int,size:Int):Bitmap{
        val b=Bitmap.createBitmap(80,80,Bitmap.Config.ARGB_8888)
        val cv=Canvas(b)
        cv.scale(size/100f,size/100f,40f,40f)
        val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=colour}
        for(r in 37 downTo 14 step 3){
            p.alpha=12
            cv.drawCircle(40f,40f,r.toFloat(),p)
        }
        p.style=Paint.Style.STROKE;p.strokeWidth=2.6f;p.alpha=185
        cv.drawCircle(40f,40f,26f,p)
        p.style=Paint.Style.FILL;p.alpha=255
        cv.drawCircle(40f,40f,14f,p)
        p.color=0x99ffffff.toInt()
        cv.drawCircle(36f,35f,4f,p)
        return b
    }
    fun illuminate(c:Context,v:RemoteViews,colour:Int,blink:Boolean,style:Rings104=Rings104.read(c),id:Int=-1,
        activity:Boolean=false,network:Int?=null,service:Int?=null,warning:Boolean=false,compact:Boolean=false,round:Float=.09f){
        v.setViewVisibility(R.id.signal_lamp,if(style.lamp==2)View.GONE else View.VISIBLE)
        Alien105.animate(c,v,id,style,colour,blink,activity,network,service,warning,compact,round=round)
    }
    fun bind(c:Context,v:RemoteViews,id:Int,s:Skin104,mode:Int,tall:Boolean=false,sample:Boolean=false,
             feed:String="",link:Link104=Link104.read(c),summary:String="",panel:Mark107?=Orbit107.deck.getOrNull(mode)):Link104{
        val call=if(mode==8 && !sample)when(IslandInCallService.active()?.state){
            Call.STATE_RINGING->"RINGING"
            Call.STATE_DIALING,Call.STATE_CONNECTING->"DIALING"
            Call.STATE_HOLDING->"ON HOLD"
            null,Call.STATE_DISCONNECTED->""
            else->"IN CALL"
        }else ""
        val event=if(mode==1 && !sample && FileMotion105.active())"TRANSFER" else feed
        val (name,source)=link.light(call,event)
        val style=Alien105.ambient(c,Rings104.read(c))
        val colour=style.ink(source)
        val shown=if(s.signals)View.VISIBLE else View.GONE
        v.setViewVisibility(R.id.signal_line,shown)
        v.setViewVisibility(R.id.signal_lamp,shown)
        v.setImageViewBitmap(R.id.deck_bg,Deck104.plate(s,style.border(source).takeIf{s.signals},tall,style,panel?.let{Orbit107.tone(it)}))
        if(!s.signals)return link
        val stamp=java.text.SimpleDateFormat("HH:mm",Locale.US).format(java.util.Date())
        val extra=when{
            call!="" || feed!=""->link.status
            link.status=="Offline"->"Check settings"
            link.cell!=null->"Signal "+link.cell+"/4"
            link.dbm!=null->"${link.dbm} dBm"
            link.downK>0->"Est. ↓ "+link.down
            else->"Details"
        }
        val info="${link.route}  ·  $extra"+if(style.clock)"  ·  $stamp" else ""
        val work=name in listOf("SYNC","ALERT","TRANSFER","RINGING","DIALING","IN CALL","UNVERIFIED")
        val warn=name in listOf("ALERT","OFFLINE","SIGN IN","PARTIAL","STALE","NO FEED","SAVED")
        illuminate(c,v,source,s.blink,style,id,work,link.light().second,
            if(event.isNotBlank() || call.isNotBlank() || mode==12)Link104("","Online").light(call,event).second else null,
            warn,round=s.shape/(if(tall)480f else 320f))
        v.setTextViewText(R.id.signal_label,"↻  "+name)
        v.setContentDescription(R.id.signal_label,"$name. Refresh widget connection")
        val refresh=Intent(c,RefreshSignal104::class.java).setAction("du.refresh104")
        v.setOnClickPendingIntent(R.id.signal_label,PendingIntent.getBroadcast(c,0,refresh,PendingIntent.FLAG_IMMUTABLE))
        val level=(link.cell?:Readings104.bars(link.dbm)).takeIf{style.bars}
        v.setViewVisibility(R.id.signal_bars,if(level==null)View.GONE else View.VISIBLE)
        if(level!=null){
            v.setTextViewText(R.id.signal_bars,"▂▄▆█".take(level))
            v.setTextColor(R.id.signal_bars,colour)
            v.setContentDescription(R.id.signal_bars,"${link.route} signal $level of 4")
        }
        v.setTextColor(R.id.signal_label,colour)
        val why=if(name=="ONLINE" && !sample && restored())"Internet restored · verified" else link.explain(name,mode,summary)
        val animate=Alien105.motion(c,id).pattern!=4 && style.explain && style.lamp==0 && s.blink && SignalLights.motion(c) &&
            !Load104.busy() && !c.getSystemService(PowerManager::class.java).isPowerSaveMode
        style.text(v,11,R.id.signal_static107,R.id.reason107,R.id.signal_reading)
        v.setViewVisibility(R.id.report107,if(animate)View.VISIBLE else View.GONE)
        v.setViewVisibility(R.id.signal_static107,if(animate)View.GONE else View.VISIBLE)
        v.setTextViewText(R.id.signal_static107,if(style.explain && (name !in listOf("ONLINE","DEMO") || (name=="ONLINE" && restored())))why else info)
        v.setTextViewText(R.id.reason107,why)
        v.setTextColor(R.id.reason107,colour)
        v.setTextViewText(R.id.signal_reading,info)
        val i=Intent(c,Network104Activity::class.java).setAction("du.link104.$id")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val tap=PendingIntent.getActivity(c,id,i,PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        for(view in intArrayOf(R.id.signal_lamp,R.id.signal_line)){
            v.setContentDescription(view,"$name. $info. "+(if(style.explain)"$why. " else "")+"Open live device traffic")
            v.setOnClickPendingIntent(view,tap)
        }
        if(!sample && id>0){
            if(callback==null)watch(c.applicationContext)
            if(link.status=="Offline" && style.automatic)waitForInternet(c.applicationContext)
        }
        return link
    }

    fun observe(c:Context,link:Link104){
        if(callback==null)watch(c.applicationContext)
        if(link.status=="Offline" && Rings104.read(c).automatic)waitForInternet(c.applicationContext)
    }
    private const val RETURN_JOB="du.signal104.connected"
    fun configure(c:Context,on:Boolean){
        Return105.arm(c,on)
        if(!on)WorkManager.getInstance(c).cancelUniqueWork(RETURN_JOB)
        else if(Link104.read(c).status=="Offline")waitForInternet(c.applicationContext)
    }
    private var queuedAt=-10000L
    // Android can freeze a cached widget process before its callback gets the return event.
    // Queue a single network-constrained refresh, shared by all installed instances.
    @Synchronized private fun waitForInternet(c:Context){
        val now=android.os.SystemClock.elapsedRealtime()
        if(now-queuedAt<3000)return
        queuedAt=now
        val request=OneTimeWorkRequest.Builder(SignalWork104::class.java)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .addTag(RETURN_JOB).build()
        WorkManager.getInstance(c).enqueueUniqueWork(RETURN_JOB,ExistingWorkPolicy.KEEP,request)
    }

    /** A process-scoped callback, no foreground service. Read settled capabilities off the callback thread. */
    @Synchronized private fun watch(c:Context){
        if(Rings104.read(c).automatic)Return105.arm(c,true)
        if(callback!=null)return
        val cb=object:ConnectivityManager.NetworkCallback(){
            override fun onAvailable(network:Network)=changed(c)
            override fun onLost(network:Network)=changed(c)
            override fun onCapabilitiesChanged(network:Network,caps:NetworkCapabilities)=changed(c)
        }
        runCatching{c.getSystemService(ConnectivityManager::class.java).registerDefaultNetworkCallback(cb);callback=cb}
    }
    @Volatile private var recoveredAt=-60000L
    private var forceNext=false
    private fun restored()=android.os.SystemClock.elapsedRealtime()-recoveredAt in 0..20000L
    @Synchronized fun changed(c:Context,force:Boolean=false){
        forceNext=forceNext || force
        if(task!=null)return
        val app=c.applicationContext
        task=Runnable{
            val requested=synchronized(this){task=null;val r=forceNext;forceNext=false;r}
            Deck104.executor.execute{reconcile(app,requested)}
        }
        handler.postDelayed(task!!,if(force)150 else 400)
    }
    fun reconcile(c:Context,force:Boolean=false){
        if(Load104.busy()){
            // Defer all decorative work until capture releases its resources.
            last=null
            handler.removeCallbacks(retry)
            deferred=c.applicationContext
            handler.postDelayed(retry,12000)
            return
        }
        val link=Link104.read(c)
        val previous=last
        if(previous?.status!=null && previous.status!="Online" && link.status=="Online"){
            recoveredAt=android.os.SystemClock.elapsedRealtime()
            handler.postDelayed({changed(c,true)},21000)
        }
        if(force || previous!=link){
            runCatching{redraw(c,link);last=if(Load104.busy())null else link}
        }
    }
    @Volatile private var deferred:Context?=null
    private val retry=Runnable{deferred?.let{deferred=null;changed(it,true)}}
    fun schedule(c:Context){
        val app=c.applicationContext
        Deck104.executor.execute{
            val any=Tiles106.installed(app).any{it.second==0} || Deck104.installed(app).isNotEmpty() || World103.installed(app).isNotEmpty()
            val work=WorkManager.getInstance(app)
            Return105.arm(app,any && Rings104.read(app).automatic)
            if(!any){
                if(LiveLink105.running)app.stopService(Intent(app,LiveLink105::class.java))
                work.cancelUniqueWork("du.signal104")
                work.cancelUniqueWork(RETURN_JOB)
                synchronized(this){
                    callback?.let{runCatching{app.getSystemService(ConnectivityManager::class.java).unregisterNetworkCallback(it)}}
                    callback=null
                }
            }else{
                val job=PeriodicWorkRequest.Builder(SignalWork104::class.java,30,TimeUnit.MINUTES)
                    .setInitialDelay(30,TimeUnit.MINUTES).build()
                work.enqueueUniquePeriodicWork("du.signal104",ExistingPeriodicWorkPolicy.KEEP,job)
            }
        }
    }
    fun redraw(c:Context,link:Link104){
        val m=AppWidgetManager.getInstance(c)
        if(Load104.busy())return
        if(link.status=="Offline" && Rings104.read(c).automatic)waitForInternet(c.applicationContext)
        Tiles106.refresh(c,true)
        for((id,k) in Deck104.installed(c)){
            if(Load104.busy())return
            val skin=Deck104.style(c,id)
            if(k==9){Deck104.update(c,id);continue}

            val keys=k==8 && Math.floorMod(Deck104.prefs(c).getInt("page$id",0),4)==0
            // Do not replace keypad state, typed numbers, private rows or click actions.
            val v=RemoteViews(c.packageName,if(keys)R.layout.du_phone103 else R.layout.deck104)
            val page=Deck104.prefs(c).getInt("page$id",0)
            val mode=if(k==8)listOf(8,0,9,10)[Math.floorMod(page,4)] else k
            bind(c,v,id,skin,mode,tall=keys,link=link)
            runCatching{m.partiallyUpdateAppWidget(id,v)}
        }
        for((id,k) in World103.installed(c)){
            if(Load104.busy())return
            runCatching{World103.draw(c,id,k)}
        }
    }
}

class SignalWork104(c:Context,p:WorkerParameters):Worker(c,p){
    override fun doWork():Result{
        if(Load104.busy())return Result.retry()
        val link=Link104.read(applicationContext)
        if("du.signal104.connected" in tags && link.status!="Online" && runAttemptCount<3)return Result.retry()
        Signal104.reconcile(applicationContext,true)
        return Result.success()
    }
}

/** A status-label tap refreshes only local readings and never transfers keypad digits. */
class RefreshSignal104:BroadcastReceiver(){
    override fun onReceive(context:Context,intent:Intent){
        if(intent.action!="du.refresh104" || Load104.busy())return
        val c=context.applicationContext
        val pending=goAsync()
        Deck104.executor.execute{
            try{Signal104.reconcile(c,true)}finally{pending.finish()}
        }
    }
}
