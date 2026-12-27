package com.sentongoharuna.pulse

import android.app.*
import android.content.*
import android.os.*
import android.media.AudioAttributes
import android.media.RingtoneManager
import androidx.core.app.NotificationCompat
import androidx.core.app.Person
import org.json.JSONObject

/** Opt-in listener remains in Camera. It never acquires the microphone or camera. */
class CloudReceiver84:Service(){
    companion object {
        private const val calls="du84.calls"
        private const val alerts="du84.alerts"
        private const val service="du84.receiver"
        private const val flag=PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        private fun channels(c:Context){
            if(Build.VERSION.SDK_INT<26)return
            val manager=requireNotNull(c.getSystemService(NotificationManager::class.java))
            manager.createNotificationChannel(NotificationChannel(service,"DU incoming call listener",NotificationManager.IMPORTANCE_LOW))
            manager.createNotificationChannel(NotificationChannel(alerts,"DU missed calls and meetings",NotificationManager.IMPORTANCE_DEFAULT))
            manager.createNotificationChannel(NotificationChannel(calls,"Incoming DU calls",NotificationManager.IMPORTANCE_HIGH).apply{
                lockscreenVisibility=Notification.VISIBILITY_PRIVATE
                setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE),AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE).build())
                enableVibration(true)
            })
        }
        private fun action(c:Context,op:String,h:String="",key:String="")=PendingIntent.getBroadcast(c,(key+op).hashCode(),
            Intent(c,CloudAction84::class.java).setAction(op).putExtra("peer",h).putExtra("key",key),flag)
        private fun open(c:Context,op:String,h:String="",key:String="")=PendingIntent.getActivity(c,(op+key).hashCode(),
            Intent(c,IslandLanCallActivity::class.java).putExtra("ring84",key).putExtra("page",op)
                .putExtra("target",Cloud84.label(h)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),flag)
        fun dismiss(c:Context){Pulse87.prefs(c).edit().remove("ring").apply();requireNotNull(c.getSystemService(NotificationManager::class.java)).cancel(8481)}
        fun progress90(id:String,step:String){
            Receipts952.event(id,step,false)
            val event=JSONObject().put("type","progress90").put("id",id).put("step",step)
            Cloud84.send(event,{},{})
        }
        fun incoming(c:Context,e:JSONObject){
            val m=requireNotNull(c.getSystemService(NotificationManager::class.java))
            val h=e.optString("from");val key=e.optString("id")
            val type=e.optString("type")
            if(e.optString("kind")=="bye"||type=="settled88"){
                if(Pulse87.prefs(c).getString("ring","")==key)dismiss(c)
                return
            }
            if(!m.areNotificationsEnabled()){if(e.optString("kind")=="offer")Pulse87.event(c,"Call notifications blocked");return}
            channels(c)
            val discreet=Safe103.confidential
            val name=if(discreet)"DU call" else Cloud84.label(h)
            if(e.optString("kind")=="offer"){
                val left=e.optLong("until")-System.currentTimeMillis()
                if(left<=0L)return
                if(Build.VERSION.SDK_INT>=26 && m.getNotificationChannel(calls)?.importance==NotificationManager.IMPORTANCE_NONE){Pulse87.event(c,"Incoming DU calls channel blocked");return}
                val alias=if(discreet)"" else Cloud84.saved().optString(h)
                val icon=if(discreet)null else runCatching{
                    val bytes=android.util.Base64.decode(e.optString("photo").take(8000),android.util.Base64.DEFAULT)
                    val dims=android.graphics.BitmapFactory.Options().apply{inJustDecodeBounds=true}
                    android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.size,dims)
                    if(dims.outWidth in 1..1024&&dims.outHeight in 1..1024)
                        android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.size)?.let{androidx.core.graphics.drawable.IconCompat.createWithBitmap(it)}
                    else null
                }.getOrNull()
                val person=Person.Builder().setName(if(alias.isBlank())name else "$alias  ·  $name").setImportant(true).apply{if(icon!=null)setIcon(icon)}.build()
                val ringScreen=Incoming91.screen(c,e)
                val full=Build.VERSION.SDK_INT<34 || m.canUseFullScreenIntent()
                val publicCard=NotificationCompat.Builder(c,calls).setSmallIcon(android.R.drawable.sym_call_incoming)
                    .setCategory(NotificationCompat.CATEGORY_CALL).setContentTitle("Incoming DU call")
                    .setContentText("Tap for call controls").setContentIntent(ringScreen)
                    .addAction(android.R.drawable.sym_call_incoming,"Answer",open(c,"answer84",h,key))
                    .addAction(android.R.drawable.ic_delete,"Decline",action(c,"decline",h,key)).build()
                val b=NotificationCompat.Builder(c,calls).setSmallIcon(android.R.drawable.sym_call_incoming)
                    .setContentTitle(name).setCategory(NotificationCompat.CATEGORY_CALL).setOngoing(true)
                    .setContentText(if(e.optBoolean("video78"))"DU video call" else "DU voice call")
                    .setStyle(NotificationCompat.CallStyle.forIncomingCall(person,action(c,"decline",h,key),open(c,"answer84",h,key)).setIsVideo(e.optBoolean("video78")))
                    .setContentIntent(ringScreen).setPublicVersion(publicCard)
                    .apply{if(full)setFullScreenIntent(ringScreen,true)}
                    .addAction(android.R.drawable.ic_lock_silent_mode,"Silence",action(c,"quiet89",h,key))
                    .setOnlyAlertOnce(true).setTimeoutAfter(left).setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                    .setPriority(NotificationCompat.PRIORITY_MAX)
                if(Pulse87.fresh(c,key)){
                    if(!full)Pulse87.event(c,"Full-screen permission off · using notification")
                    runCatching{m.notify(8481,b.build())}.onSuccess{Pulse87.posted(c,key);progress90(key,"alert")}
                        .onFailure{Pulse87.failed90(c,key)}
                };return
            }
            val missed=type=="history84"
            if(!missed&&type!="memo85"&&type!="sync84"&&e.optString("op")!="invite")return
            if(missed&&System.currentTimeMillis()-e.optLong("at")<44000)return
            if(type=="sync84"&&e.optString("notice").isBlank())return
            val note=NotificationCompat.Builder(c,alerts).setSmallIcon(android.R.drawable.sym_call_missed)
                .setContentTitle(if(type=="memo85")"DU voice message" else if(missed)"Missed DU call" else "DU meeting")
                .setContentText(if(type=="memo85")"DU Calls  /  Hub  /  Inbox" else if(missed)name else e.optString("notice","Open DU calls to join"))
                .setOnlyAlertOnce(true).setVisibility(NotificationCompat.VISIBILITY_PRIVATE).setAutoCancel(true)
                .setContentIntent(open(c,if(missed)"callback84" else if(type=="sync84")"meetings" else "ring84",h,key))
            runCatching{m.notify(key.hashCode(),note.build())}
        }
    }
    override fun onBind(intent:Intent?)=null
    private val callback86=object:android.net.ConnectivityManager.NetworkCallback(){
        override fun onAvailable(n:android.net.Network){
            android.os.Handler(android.os.Looper.getMainLooper()).post{
                if(Cloud84.listener && Cloud84.alerts(applicationContext) && !Cloud84.privateHost(applicationContext)){
                    Signal92.close();Cloud84.speed();Mail86.ready(applicationContext)
                    if(Cloud84.me.isNotBlank())Relay85.refresh(applicationContext,!Relay85.push)
                }
            }
        }
    }
    override fun onCreate(){
        super.onCreate();Cloud84.init(this);channels(this)
        val note=NotificationCompat.Builder(this,service).setSmallIcon(android.R.drawable.stat_notify_chat)
            .setContentTitle("DU calls are on").setContentText("Ready for internet calls · tap to open")
            .setOngoing(true).setSilent(true).setContentIntent(open(this,"home84"))
            .addAction(android.R.drawable.ic_media_pause,"Pause",action(this,"pause")).build()
        startForeground(8480,note)
        if(!Cloud84.alerts(this)||Cloud84.privateHost(this)){stopSelf();return}
        Cloud84.listener=true
        runCatching{getSystemService(android.net.ConnectivityManager::class.java).registerDefaultNetworkCallback(callback86)}
        Mail86.ready(this)
        if(Cloud84.me.isBlank())Cloud84.ensure({Cloud84.speed()},{}) else Cloud84.speed()
    }
    override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int{
        if(!Cloud84.alerts(this)||Cloud84.privateHost(this)){stopSelf();return START_NOT_STICKY}
        Cloud84.speed();return START_STICKY
    }
    override fun onDestroy(){Cloud84.listener=false;runCatching{getSystemService(android.net.ConnectivityManager::class.java).unregisterNetworkCallback(callback86)};super.onDestroy()}
}
class CloudAction84:BroadcastReceiver(){
    override fun onReceive(c:Context,i:Intent){
        Cloud84.init(c)
        if(i.action=="pause"){Cloud84.listen(false);return}
        if(i.action=="quiet89"){
            if(Pulse87.prefs(c).getString("ring","")==i.getStringExtra("key")){
                IslandAppCallState.silence()
                val manager=c.getSystemService(NotificationManager::class.java)
                val alert=manager?.activeNotifications?.find{it.id==8481}?.notification
                manager?.cancel(8481)
                if(alert!=null)runCatching{
                    val silent=Notification.Builder.recoverBuilder(c,alert).setOnlyAlertOnce(true).setFullScreenIntent(null,false)
                    if(Build.VERSION.SDK_INT>=26){
                        manager?.createNotificationChannel(NotificationChannel("quiet89","Silenced DU calls",NotificationManager.IMPORTANCE_LOW))
                        silent.setChannelId("quiet89")
                    }else silent.setSound(null)
                    manager?.notify(8481,silent.build())
                }
            }
            return
        }
        if(i.action!="decline" || Pulse87.prefs(c).getString("ring","")!=i.getStringExtra("key"))return
        val h=i.getStringExtra("peer")?:return
        val key=i.getStringExtra("key")?:return
        CloudReceiver84.dismiss(c)
        Cloud84.record(h,key,"Declined")
        val active=IslandAppCallState.current84()
        if(active!=null&&active.decline84(key))return
        Cloud84.send(JSONObject().put("type","rtc").put("kind","bye").put("id",key).put("to",h),{},{})
    }
}
