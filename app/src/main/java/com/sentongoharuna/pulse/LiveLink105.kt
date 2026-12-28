package com.sentongoharuna.pulse

import android.app.*
import android.content.*
import android.net.*
import android.os.*
import androidx.core.app.NotificationCompat
import java.util.concurrent.atomic.AtomicInteger

/** Explicitly enabled for a live session. No packets inspected, no boot start, aggregate counters only on the traffic page. */
class LiveLink105:Service(){
    companion object{
        @Volatile var running=false
            private set
        const val START="du.live105.start"
        const val END="du.live105.stop"
    }
    private val ui=android.os.Handler(android.os.Looper.getMainLooper())
    private val tick=object:Runnable{
        override fun run(){
            if(!running)return
            val app=applicationContext
            if(!Load104.busy() && app.getSystemService(android.os.PowerManager::class.java).isInteractive){
                Deck104.executor.execute{
                    if(!running || Load104.busy())return@execute
                    val graphs=Deck104.installed(app).filter{(id,k)->k==9 && Math.floorMod(Deck104.prefs(app).getInt("page$id",0),5)==3}
                    if(graphs.isNotEmpty()){
                        Dials111.sample()
                        graphs.forEach{if(!Load104.busy())Deck104.update(app,it.first)}
                    }
                }
            }
            ui.postDelayed(this,3500)
        }
    }
    override fun onBind(i:Intent?)=null
    override fun onStartCommand(i:Intent?,flags:Int,id:Int):Int{
        if(i?.action!=START){stopSelf();return START_NOT_STICKY}
        val name="du.live105"
        try{
            if(Build.VERSION.SDK_INT>=26)getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(name,"Widget connection watch",NotificationManager.IMPORTANCE_LOW))
            val stop=PendingIntent.getService(this,105,Intent(this,javaClass).setAction(END),PendingIntent.FLAG_IMMUTABLE)
            val open=PendingIntent.getActivity(this,105,Intent(this,Network104Activity::class.java),PendingIntent.FLAG_IMMUTABLE)
            startForeground(10580,NotificationCompat.Builder(this,name).setSmallIcon(android.R.drawable.stat_notify_sync_noanim)
                .setContentTitle("DU live widget signals").setContentText("Watching Android network changes")
                .setContentIntent(open).addAction(0,"Stop",stop).setOngoing(true).setOnlyAlertOnce(true).build())
            running=true;ui.removeCallbacks(tick);ui.post(tick)
            Signal104.observe(applicationContext,Link104.read(this))
            Signal104.changed(applicationContext,true)
        }catch(_:Exception){stopSelf()}
        return START_NOT_STICKY
    }
    override fun onDestroy(){running=false;ui.removeCallbacks(tick);super.onDestroy()}
}

/** A PendingIntent lets Android wake a cached process for a newly validated route. */
class Return105:BroadcastReceiver(){
    override fun onReceive(c:Context,i:Intent){
        if(i.action!="du.return105" || !Rings104.read(c).automatic)return
        val pending=goAsync()
        val app=c.applicationContext
        Deck104.executor.execute{
            try{Signal104.reconcile(app,true)}finally{pending.finish()}
        }
    }
    companion object{
        @Volatile private var installed=false
        @Synchronized fun arm(c:Context,on:Boolean){
            if(installed && on)return
            val cm=c.getSystemService(ConnectivityManager::class.java)
            val action=PendingIntent.getBroadcast(c,105,Intent(c,Return105::class.java).setAction("du.return105"),PendingIntent.FLAG_IMMUTABLE)
            runCatching{
                if(on)cm.registerNetworkCallback(NetworkRequest.Builder()
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED).build(),action)
                else cm.unregisterNetworkCallback(action)
                installed=on
            }
        }
    }
}

internal object FileMotion105{
    private val count=AtomicInteger()
    fun active()=count.get()>0
    fun transfer(c:Context,body:()->Unit){
        if(count.incrementAndGet()==1)Signal104.changed(c,true)
        try{body()}finally{if(count.decrementAndGet()==0)Signal104.changed(c,true)}
    }
}
