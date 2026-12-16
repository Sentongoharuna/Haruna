package com.sentongoharuna.pulse

import android.app.*
import android.content.*
import android.os.*
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.view.View
import android.widget.TextView
import android.widget.Toast

/** Only active notifications. No history, files, analytics, network or notification writes. */
internal object IslandAlerts {
    data class Item(val key:String,val pkg:String,val app:String,val time:Long,
                    val title:String,val text:String,val ongoing:Boolean,val priority:Boolean)
    val speeds=listOf(8000L,5000L,3200L)
    val paceNames=listOf("Relaxed","Steady","Fast")
    fun prefs(c:Context)=c.duSharedPreferences("island_local_25",Context.MODE_PRIVATE)
    private val offByDefault=setOf("listen","details","spoken","important","paused")
    fun on(c:Context,k:String)=prefs(c).getBoolean(k,k !in offByDefault)
    fun pace(c:Context)=prefs(c).getInt("speed",1).coerceIn(0,2)
    fun granted(c:Context):Boolean {
        val id=ComponentName(c,IslandNotificationService::class.java)
        return runCatching {
            if(Build.VERSION.SDK_INT>=27)c.getSystemService(NotificationManager::class.java)?.isNotificationListenerAccessGranted(id)==true
            else Settings.Secure.getString(c.contentResolver,"enabled_notification_listeners").orEmpty()
                .split(':').any{ComponentName.unflattenFromString(it)==id}
        }.getOrDefault(false)
    }
    fun unlocked(c:Context)=c.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked==false &&
        c.getSystemService(PowerManager::class.java)?.isInteractive==true
    fun allowed(c:Context)=on(c,"listen") && !on(c,"paused") && unlocked(c) && granted(c)
    fun access(c:Context) {
        val screen=Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        if(c !is Activity)screen.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching{c.startActivity(screen)}.onFailure{
            Toast.makeText(c,"Open Android Settings and search for Notification access",Toast.LENGTH_LONG).show()
        }
    }
    fun appOn(c:Context,pkg:String)=prefs(c).getBoolean("app."+pkg,true)
    fun set(c:Context,k:String,v:Boolean) {
        prefs(c).edit().putBoolean(k,v).apply()
        reload(c)
    }
    fun reload(c:Context) {
        if(!allowed(c))publish(emptyList()) else {
            service?.refresh() ?: publish(emptyList())
        }
    }
    internal var service:IslandNotificationService?=null
    private var alerts=emptyList<Item>()
    private var readers=0
    fun reading()=readers>0
    fun enterReader(c:Context){
        readers++
        reload(c)
    }
    fun leaveReader(){
        readers=(readers-1).coerceAtLeast(0)
        if(readers==0 && alerts.any{it.title.isNotEmpty() || it.text.isNotEmpty()})
            publish(alerts.map{it.copy(title="",text="")})
    }
    private val subscribers=linkedSetOf<()->Unit>()
    fun subscribe(observer:()->Unit){subscribers.add(observer)}
    fun unsubscribe(observer:()->Unit){subscribers.remove(observer)}
    fun publish(now:List<Item>){
        alerts=now
        subscribers.toList().forEach{it()}
    }
    fun visible(c:Context):List<Item> = if(service!=null && on(c,"listen") && !on(c,"paused") && unlocked(c))
        alerts else emptyList()
    fun title(c:Context):String = when {
        !on(c,"listen")->"Notification access off"
        on(c,"paused")->"Paused"
        !granted(c)->"Allow notification access"
        service==null->"Waiting for Android"
        else->"${visible(c).size} active"
    }
    fun ticker(c:Context,now:Long,compact:Boolean=false):String? {
        if(!on(c,"ticker") || !on(c,if(compact)"finder" else "floating"))return null
        val items=visible(c)
        if(items.isEmpty() || ModeFaces.session()!=null)return null
        val groups=items.groupBy {it.pkg}.values.toList()
        val slot=if(on(c,"motion") && SignalLights.motion(c)) (now/speeds[pace(c)]).toInt() else 0
        if(slot%3==2)return null
        val group=groups[(slot-slot/3)%groups.size]
        val entry=group.first()
        return if(compact) "${group.size}  ·  ${entry.app}" else
            "${entry.app}   ·   ${group.size} active    /    ${items.size} total"
    }
    fun moving(v:TextView,enabled:Boolean){
        v.isSingleLine=true
        v.ellipsize=if(enabled)android.text.TextUtils.TruncateAt.MARQUEE else android.text.TextUtils.TruncateAt.END
        v.marqueeRepeatLimit=-1
        v.isSelected=enabled
        v.isHorizontalFadingEdgeEnabled=false
    }
    fun haptic(v:View){
        if(on(v.context,"touch"))WorkflowTouch.action(v)
    }
    fun activity(c:Context,tab:Int=0,pkg:String?=null)=Intent(c,IslandInboxActivity::class.java)
        .putExtra("inbox_tab",tab).putExtra("inbox_app",pkg)
    fun age(time:Long):String{
        val now=System.currentTimeMillis()
        return if(now-time in 0L..59999L)"Just now"
            else android.text.format.DateUtils.getRelativeTimeSpanString(time,now,60000L).toString()
    }
    fun appTitle(c:Context,pkg:String)=runCatching {
        val pm=c.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(pkg,0)).toString().replace(Regex("[\\p{Cc}\\p{Cf}]")," ").trim().take(60)
    }.getOrNull()?.takeIf{it.isNotBlank()} ?:pkg
    private val sensitive=Regex("""(?i)\b(?:otp|password|verification|passcode|one[- ]time|security code|login code|pin)\b|\d{4,8}\b""")
    fun clean(v:CharSequence?)=v?.toString()?.take(750)?.replace(Regex("[\\p{Cc}\\p{Cf}]+")," ")?.trim().orEmpty()
    fun safe(title:String,text:String)=!sensitive.containsMatchIn("$title $text")
}

/** Android binds this only after the phone owner grants Notification access. */
class IslandNotificationService:NotificationListenerService(){
    private val handler=Handler(Looper.getMainLooper())
    private var scheduled=false
    private val reload=Runnable { refresh() }
    private var registered=false
    private val screen=object:BroadcastReceiver(){
        override fun onReceive(c:Context,i:Intent){
            if(i.action==Intent.ACTION_SCREEN_OFF)IslandAlerts.publish(emptyList())
            else refresh()
        }
    }
    override fun onListenerConnected(){
        super.onListenerConnected()
        IslandAlerts.service=this
        if(!registered){
            val f=IntentFilter(Intent.ACTION_SCREEN_OFF).apply{addAction(Intent.ACTION_USER_PRESENT);addAction(Intent.ACTION_SCREEN_ON)}
            if(Build.VERSION.SDK_INT>=33)registerReceiver(screen,f,Context.RECEIVER_NOT_EXPORTED) else registerReceiver(screen,f)
            registered=true
        }
        refresh()
    }
    private fun schedule(){
        if(!IslandAlerts.on(this,"listen") || IslandAlerts.on(this,"paused"))return
        if(!scheduled)scheduled=handler.postDelayed(reload,180L)
    }
    override fun onNotificationPosted(sbn:StatusBarNotification){schedule()}
    override fun onNotificationRemoved(sbn:StatusBarNotification){schedule()}
    internal fun refresh(){
        scheduled=false
        handler.removeCallbacks(reload)
        if(IslandAlerts.service!==this)return
        if(!IslandAlerts.allowed(this)){IslandAlerts.publish(emptyList());return}
        val details=IslandAlerts.reading() && IslandAlerts.on(this,"details")
        val includeOngoing=IslandAlerts.on(this,"ongoing")
        val priorityOnly=IslandAlerts.on(this,"important")
        val names=mutableMapOf<String,String>()
        val notifications=runCatching{activeNotifications?.toList()}.getOrNull().orEmpty()
        val ranks=runCatching{currentRanking}.getOrNull()
        val items=notifications.mapNotNull{entry->
            runCatching{
                val pkg=entry.packageName
                val n=entry.notification
                if(entry.user!=android.os.Process.myUserHandle() || n.visibility==Notification.VISIBILITY_SECRET ||
                    (pkg==packageName && entry.id==15415) || !IslandAlerts.appOn(this,pkg) ||
                    (!includeOngoing && entry.isOngoing))return@mapNotNull null
                val rank=NotificationListenerService.Ranking()
                val important=ranks?.getRanking(entry.key,rank)==true && rank.importance>=NotificationManager.IMPORTANCE_HIGH
                if(priorityOnly && !important)return@mapNotNull null
                var title=""
                var text=""
                if(details){
                    title=IslandAlerts.clean(n.extras.getCharSequence(Notification.EXTRA_TITLE))
                    text=IslandAlerts.clean(n.extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
                        ?: n.extras.getCharSequence(Notification.EXTRA_TEXT)
                        ?: n.extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.joinToString(" · "))
                    if(!IslandAlerts.safe(title,text)){title="";text=""}
                }
                IslandAlerts.Item(entry.key,pkg,names.getOrPut(pkg){IslandAlerts.appTitle(this,pkg)},entry.postTime,title,text,entry.isOngoing,important)
            }.getOrNull()
        }.sortedByDescending{it.time}
        IslandAlerts.publish(items)
    }
    private fun disconnect(){
        handler.removeCallbacksAndMessages(null)
        if(registered){unregisterReceiver(screen);registered=false}
        if(IslandAlerts.service===this){
            IslandAlerts.service=null
            IslandAlerts.publish(emptyList())
        }
    }
    override fun onListenerDisconnected(){disconnect();super.onListenerDisconnected()}
    override fun onDestroy(){disconnect();super.onDestroy()}
}
