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
    val downK:Int=0,val upK:Int=0,val dbm:Int?=null,val handle:Long=0
){
    val down get()=speed(downK)
    val up get()=speed(upK)
    val billing get()=if(handle==0L)"No cost estimate" else if(metered)"Metered" else "Unmetered"
    val policy get()=if(saver)"Data Saver restricted" else "Background data allowed"
    val signal get()=dbm?.let{"Wi-Fi  ·  $it dBm"}?:"Signal unavailable"
    fun light(call:String="",feed:String=""):Pair<String,Int> = when{
        call=="RINGING" -> "RINGING" to 0xffffb54a.toInt()
        call.isNotEmpty() -> call to 0xff6bc7ff.toInt()
        status=="Offline" -> "OFFLINE" to 0xffff737e.toInt()
        status=="Unknown" -> "UNKNOWN" to 0xffc2d0db.toInt()
        status!="Online" -> status.uppercase(Locale.US) to 0xffffc766.toInt()
        feed=="ALERT" -> feed to 0xffff737e.toInt()
        feed in listOf("SAVED","PARTIAL","STALE","NO FEED") -> feed to 0xffffc766.toInt()
        feed.isNotEmpty() -> feed to 0xff84c7ff.toInt()
        saver -> "SAVER" to 0xffffc766.toInt()
        metered -> "METERED" to 0xffc2a2ff.toInt()
        else -> "ONLINE" to 0xff59f5ba.toInt()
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
            Link104(route,status,!n.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED),saver,
                n.linkDownstreamBandwidthKbps,n.linkUpstreamBandwidthKbps,dbm,net.networkHandle)
        }.getOrDefault(Link104("Network","Unknown"))
    }
}

internal object Signal104{
    private val handler by lazy{Handler(Looper.getMainLooper())}
    @Volatile private var callback:ConnectivityManager.NetworkCallback?=null
    private var last:Link104?=null
    private var task:Runnable?=null

    /** Transparent outline only. Legacy field panels keep their own data, colours and lamps. */
    fun edge(v:RemoteViews,ink:Int,compactBitmap:Boolean=false){
        // Keep the six responsive Calls sizes under Android's shared memory cap.
        val b=Bitmap.createBitmap(if(compactBitmap) 180 else 300,if(compactBitmap) 110 else 184,Bitmap.Config.ARGB_8888)
        val cv=Canvas(b)
        cv.scale(b.width/300f,b.height/184f)
        val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{style=Paint.Style.STROKE;color=ink}
        for(i in 3 downTo 1){
            p.strokeWidth=2.7f*i;p.alpha=if(i==1)222 else 36
            cv.drawRoundRect(3f,3f,297f,181f,20f,20f,p)
        }
        v.setImageViewBitmap(R.id.signal_edge,b)
    }

    private fun lamp(colour:Int):Bitmap{
        val b=Bitmap.createBitmap(80,80,Bitmap.Config.ARGB_8888)
        val cv=Canvas(b)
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
    fun illuminate(c:Context,v:RemoteViews,colour:Int,blink:Boolean){
        v.setViewVisibility(R.id.signal_lamp,View.VISIBLE)
        val dot=lamp(colour)
        val animated=blink && SignalLights.motion(c) && !Load104.busy() &&
            !c.getSystemService(PowerManager::class.java).isPowerSaveMode
        v.setViewVisibility(R.id.lamp_static,if(animated)View.GONE else View.VISIBLE)
        v.setViewVisibility(R.id.lamp_pulse,if(animated)View.VISIBLE else View.GONE)
        v.setImageViewBitmap(R.id.lamp_static,dot)
        v.setImageViewBitmap(R.id.lamp_on,dot)
        v.setImageViewBitmap(R.id.lamp_rest,dot)
    }
    fun bind(c:Context,v:RemoteViews,id:Int,s:Skin104,mode:Int,tall:Boolean=false,sample:Boolean=false,
             feed:String="",link:Link104=Link104.read(c)):Link104{
        val call=if(mode==8 && !sample)when(IslandInCallService.active()?.state){
            Call.STATE_RINGING->"RINGING"
            Call.STATE_DIALING,Call.STATE_CONNECTING->"DIALING"
            Call.STATE_HOLDING->"ON HOLD"
            null,Call.STATE_DISCONNECTED->""
            else->"IN CALL"
        }else ""
        val (name,colour)=link.light(call,feed)
        val shown=if(s.signals)View.VISIBLE else View.GONE
        v.setViewVisibility(R.id.signal_line,shown)
        v.setViewVisibility(R.id.signal_lamp,shown)
        v.setImageViewBitmap(R.id.deck_bg,Deck104.plate(s,colour.takeIf{s.signals},tall))
        if(!s.signals)return link
        val stamp=java.text.SimpleDateFormat("HH:mm",Locale.US).format(java.util.Date())
        val extra=when{
            call!="" || feed!=""->link.status
            link.status=="Offline"->"Check settings"
            link.dbm!=null->"${link.dbm} dBm"
            link.downK>0->"Est. ↓ "+link.down
            else->"Details"
        }
        val info="${link.route}   ·   $extra   ·   $stamp"
        illuminate(c,v,colour,s.blink)
        v.setTextViewText(R.id.signal_label,name)
        v.setTextColor(R.id.signal_label,colour)
        v.setTextViewText(R.id.signal_reading,info)
        val i=Intent(c,Network104Activity::class.java).setAction("du.link104.$id")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val tap=PendingIntent.getActivity(c,id,i,PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        for(view in intArrayOf(R.id.signal_lamp,R.id.signal_line)){
            v.setContentDescription(view,"$name. $info. Open live device traffic")
            v.setOnClickPendingIntent(view,tap)
        }
        if(!sample && id>0 && callback==null)watch(c.applicationContext)
        return link
    }

    /** A process-scoped callback, no foreground service. Read settled capabilities off the callback thread. */
    @Synchronized private fun watch(c:Context){
        if(callback!=null)return
        val cb=object:ConnectivityManager.NetworkCallback(){
            override fun onAvailable(network:Network)=changed(c)
            override fun onLost(network:Network)=changed(c)
            override fun onCapabilitiesChanged(network:Network,caps:NetworkCapabilities)=changed(c)
        }
        runCatching{c.getSystemService(ConnectivityManager::class.java).registerDefaultNetworkCallback(cb);callback=cb}
    }
    @Synchronized fun changed(c:Context){
        task?.let{handler.removeCallbacks(it)}
        task=Runnable{Deck104.executor.execute{
            val link=Link104.read(c)
            if(Load104.busy()){
                last=null
            }else if(link!=last){
                runCatching{redraw(c,link);last=link}
            }
        }}
        handler.postDelayed(task!!,1600)
    }
    fun schedule(c:Context){
        val app=c.applicationContext
        Deck104.executor.execute{
            val any=Deck104.installed(app).isNotEmpty() || World103.installed(app).isNotEmpty()
            val work=WorkManager.getInstance(app)
            if(!any){
                work.cancelUniqueWork("du.signal104")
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
        for((id,k) in Deck104.installed(c)){
            if(Load104.busy())return
            val skin=Deck104.style(c,id)
            if(k==9){Deck104.update(c,id);continue}
            if(!skin.signals)continue
            val keys=k==8 && Math.floorMod(Deck104.prefs(c).getInt("page$id",0),4)==0
            // Do not replace keypad state, typed numbers, private rows or click actions.
            val v=RemoteViews(c.packageName,if(keys)R.layout.du_phone103 else R.layout.deck104)
            bind(c,v,id,skin,k,tall=keys,link=link)
            m.partiallyUpdateAppWidget(id,v)
        }
        for((id,k) in World103.installed(c)){
            if(Load104.busy())return
            if(WorldFeeds103.prefs(c).getBoolean("signals$id",true))World103.draw(c,id,k)
        }
    }
}

class SignalWork104(c:Context,p:WorkerParameters):Worker(c,p){
    override fun doWork():Result{
        if(Load104.busy())return Result.retry()
        Signal104.redraw(applicationContext,Link104.read(applicationContext))
        return Result.success()
    }
}
