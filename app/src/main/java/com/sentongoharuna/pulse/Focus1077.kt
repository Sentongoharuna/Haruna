package com.sentongoharuna.pulse

import android.app.ActivityManager
import android.app.PendingIntent
import android.content.Context
import android.net.ConnectivityManager
import android.net.TrafficStats
import android.os.BatteryManager
import android.os.PowerManager
import android.os.Build
import java.util.Calendar
import com.sentongoharuna.pulse.Page108.Section

/** Bind each study to the current copy's permission-filtered provider snapshot.
 * No synthetic measurements, no saved contact or report content, no new polling. */
internal class Focus1077(val c:Context,val id:Int,val number:Int,val pages:Map<String,Section>){
    private val prefs=Deck104.prefs(c)
    private val now=System.currentTimeMillis()
    private val refresh=Page108.key(c,id,"refresh")
    private val link by lazy{ Link104.read(c) }
    private val battery by lazy{ Dials111.battery(c) }
    private val traffic by lazy{ Dials111.history() }
    private val plan by lazy{ ProductionRunSheet.estimate(c,DevelopUgandaModeProfiles.selected(c).page) }
    private fun go(k:String)=Page108.key(c,id,"go",k)
    private fun op(k:String)=Page108.key(c,id,k)
    private fun data(title:String,value:String,detail:String,label:String="Refresh",target:PendingIntent=refresh)=
        Section(title,value,detail,label,target)
    private fun action(name:String,argument:String="")=Page108.key(c,id,"adjust1077",name+argument)
    private fun amount(n:Long)=if(n<0)"Unavailable" else Link104.volume(n)

    fun make(card:Catalog1077.Card):Section{
        val title=card.title
        val keys=card.matches(pages.keys)
        val first=keys.firstOrNull()
        val original=pages[first]
        fun related()=keys.take(5).joinToString("\n"){k->pages.getValue(k).let{it.title+"   ·   "+it.body.take(100)}}
        fun jump(name:String,value:String,detail:String,key:String)=data(title,value,detail,name,go(key))
        fun setting(body:String,detail:String,label:String,command:String)=data(title,body,detail,label,action(command))
        fun missing(message:String)=jump("Widget status",message,"Check access and available data for this copy.",Pages1072.STATUS)
        val base=when{
            first==null || original==null -> missing("No current entry")
            else -> jump(original.title,original.body, listOf(original.detail,keys.drop(1).take(4).joinToString("\n"){k->
                pages.getValue(k).let{it.title+"   ·   "+it.body.take(90)}
            }).filter{it.isNotBlank()}.joinToString("\n").ifBlank{original.label},first)
        }
        when(title){
            "Severity filter","Alert settings","Ticker speed","Auto rotation" -> {
                val q=WorldFeeds103.prefs(c)
                return when(title){
                    "Severity filter" -> setting(listOf("All reports","Flagged headlines and hazards","Earthquakes · magnitude 5+")[q.getInt("level$id",1).coerceIn(0,2)],"Only affects this copy","Next filter","severity")
                    "Alert settings" -> setting(if(q.getBoolean("auto$id",true))"Hourly checks enabled" else "Manual refresh","Android may defer background updates.","Toggle checks","alerts")
                    else -> setting(listOf("Standard · 7.8 s","Slow · 12 s","Fast · 5 s","Paused")[prefs.getInt("pace.$id",0).coerceIn(0,3)],
                        "Applies to the information ticker. Motion pauses during recording and battery saving.","Next speed","pace")
                }
            }
            "Unlock" -> return jump("Privacy controls","This copy is visible","Hide personal details until authentication.","shield")
            "Incoming call","Active call" -> {
                val state=IslandInCallService.active()?.state
                val line=when(state){
                    android.telecom.Call.STATE_ACTIVE->"On a call"
                    android.telecom.Call.STATE_RINGING->"Incoming call"
                    android.telecom.Call.STATE_DIALING->"Dialling"
                    android.telecom.Call.STATE_HOLDING->"On hold"
                    null->"No cellular call reported"
                    else->"Call state changing"
                }
                return base.copy(body=line,detail="DU · "+IslandAppCallState.stage.name.replace('_',' ')+"\n"+link.route+" · "+link.status)
            }
            "Line 1","Line 2" -> if(first=="sim")return base.copy(body="Line not reported",detail=original?.body.orEmpty())
            "Transfer retry" -> {
                val entry=pages.entries.firstOrNull{it.key.startsWith("file") && it.value.label.startsWith("Retry")}
                return if(entry!=null)jump("Review transfer",entry.value.body,entry.value.detail,entry.key)
                    else base.copy(body="No visible retry queued",detail=pages["files"]?.body?:"Check the signed-in account and message visibility.")
            }
            "Delivery status" -> original?.let{return base.copy(body=it.detail.ifBlank{it.body},detail=it.title)}
            "Recording priority","Camera priority" -> return data(title,"Record takes priority","Optional widget work waits during capture.\nThermal readings are advisory. Android protections stay active.\n"+battery)
            "Battery check","Power" -> {
                val pct=c.getSystemService(BatteryManager::class.java).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                return data(title,if(pct in 0..100)"$pct% remaining" else "Battery",battery)
            }
            "Memory" -> {
                val m=ActivityManager.MemoryInfo()
                c.getSystemService(ActivityManager::class.java).getMemoryInfo(m)
                return data(title,amount(m.availMem)+" available",amount(m.totalMem)+" total · "+amount(m.threshold)+" low threshold\n"+if(m.lowMemory)"Memory pressure" else "Normal memory state")
            }
            "Processor load" -> return data(title,Dials111.load(),"DU process usage · ${Runtime.getRuntime().availableProcessors()} logical processors\nAllow a second between samples.")
            "Thermal history","Thermal check","Alert" -> {
                val state=if(Build.VERSION.SDK_INT>=29)listOf("Normal","Light","Moderate","Severe","Critical","Emergency","Shutdown")
                    .getOrNull(c.getSystemService(PowerManager::class.java).currentThermalStatus) else null
                val samples=thermal(state?:"Unknown")
                return data(title,battery,"Android thermal state · "+samples)
            }
            "Bitrate calculator","Storage copies","Safety reserve","Storage check","Storage" -> {
                val rate=plan.manualRate.takeIf{it>0}?:plan.target
                val note=listOfNotNull(plan.reading,plan.margin,rate?.let{"$it Mbps · ${plan.copies} copies"},"Reserve ${plan.reserve} GB",plan.bytes?.let{amount(it)+" available"})
                val at=when(title){"Bitrate calculator"->0;"Storage copies"->note.indexOfFirst{it.contains("copies")};"Safety reserve"->note.indexOfFirst{it.startsWith("Reserve")};else->note.lastIndex}.coerceAtLeast(0)
                return base.copy(body=note[at],detail=note.filterIndexed{i,_->i!=at}.joinToString("\n"))
            }
            "Camera settings","Lens check","Lens selection","RAW settings","Photo controls" -> {
                val mode=DevelopUgandaModeProfiles.selected(c)
                val photo=PhotoSettings.read(c,mode.page)
                return base.copy(body=mode.shortName+" · "+photo.title,detail=PhotoSettings.looks[photo.look]+" · RAW "+(if(photo.raw)"on" else "off")+"\nLens availability is checked during capture.")
            }
            "Connected","Connection statistics","Connecting","Interrupted" -> {
                val r=Vpn107.reading
                val handshake=if(r.active && r.handshake>0)"Handshake · "+Readings104.age(r.handshake,now) else "No authenticated handshake reported"
                val recovery="Recovery attempts · ${r.retries}"
                val details=when(title){
                    "Connecting"->listOf(handshake,r.detail,link.route,link.status)
                    "Interrupted"->listOf(recovery,if(Servers111.auto(c))"Automatic recovery on" else "Automatic recovery off",r.detail)
                    "Connection statistics"->listOfNotNull(if(r.active)r.speed() else null,pages["stats"]?.body,handshake,recovery)
                    else->listOfNotNull(r.detail,if(r.active)r.speed() else null,handshake)
                }
                return base.copy(body=r.title,detail=details.filter{it.isNotBlank()}.distinct().joinToString("\n"))
            }
            "Reconnect policy" -> return setting(if(Servers111.auto(c))"Enabled" else "Disabled","Reconnect the selected profile after a network interruption.","Change policy","reconnect")
            "DNS check" -> {
                val cm=c.getSystemService(ConnectivityManager::class.java)
                val dns=if(Call76.locked(c)||Safe103.confidential)"Hidden" else cm.activeNetwork?.let{cm.getLinkProperties(it)}?.dnsServers?.mapNotNull{it.hostAddress}?.joinToString("\n")
                return base.copy(body=dns?.ifBlank{null}?:"No DNS servers reported",detail=link.route+" · Android resolver settings\nA resolver address alone cannot verify tunnel coverage.")
            }
            "Import profile","Gateway setup" -> return base.copy(body=if(title.startsWith("Import"))"WireGuard configuration" else "DU gateway",
                detail="Use the separate VPN setup to "+if(title.startsWith("Import"))"select a .conf file. Keys stay out of the widget." else "enrol this phone.\n"+Vpn107.reading.title)
            "Wi-Fi details","Mobile network" -> {
                val result=if(title.startsWith("Wi"))Dials111.wifi(c) else Dials111.mobile(c)
                return data(title,result.first,result.second+"\n"+link.billing)
            }
            "Signal quality" -> return data(title,link.signal,link.route+"   ·   "+link.status+"\n"+Readings104.advise(link))
            "Totals since boot" -> return data(title,"↓ "+amount(TrafficStats.getTotalRxBytes())+"    ↑ "+amount(TrafficStats.getTotalTxBytes()),
                "Mobile   ↓ "+amount(TrafficStats.getMobileRxBytes())+"    ↑ "+amount(TrafficStats.getMobileTxBytes())+"\nAll device interfaces")
            "Live history" -> {
                fun peak(i:Int)=traffic.maxOfOrNull{it[i]}?.let{amount(it)+"/s"}?:"—"
                return jump("Live signals","${traffic.size} recent samples","Peak download · ${peak(0)}\nPeak upload · ${peak(1)}\nDevice traffic across all interfaces","network")
            }
            "12-hour display","24-hour display" -> {
                val twelve=title.startsWith("12")
                return data(title,Journal111.stamp(now,if(twelve)"hh:mm:ss a" else "HH:mm:ss"),Journal111.stamp(now,"EEEE d MMMM · z"),"Use "+title.substringBefore(" "),op(if(twelve)"clock12" else "clock24"))
            }
            "Precision stamp" -> {
                val stamp=prefs.getLong("stamp112.$id",0)
                return data(title,if(stamp!=0L)Journal111.stamp(stamp,"HH:mm:ss.SSS") else "No timestamp captured",
                    if(stamp!=0L)Journal111.stamp(stamp,"EEE d MMM yyyy · Z")+"\nCaptured on tap" else "Capture the local time to milliseconds","Capture time",op("stamp112"))
            }
            "Week starts","Previous month","Next month","Private view" -> if(number==36){
                val tile=Tiles106.read(c,id)
                if(title=="Week starts")return setting(if(tile.monday)"Monday" else "Sunday","Saturday and Sunday remain weekends.","Switch day","week")
                if(title=="Private view")return setting(if(tile.counts)"Event times enabled" else "Event times hidden","Calendar details stay on this device.","Toggle times","counts")
                val by=if(title.startsWith("Next"))1 else -1
                val month=Calendar106Model.anchor(Calendar.getInstance(),true,tile.monday,(if(tile.view111==3)tile.offset else 0)+by)
                return setting(Journal111.stamp(month.timeInMillis,"MMMM yyyy"),Journal111.stamp(month.timeInMillis,"EEEE, d MMM")+" · "+month.getActualMaximum(Calendar.DAY_OF_MONTH)+" days","Show month","month$by")
            }
            "Repeat settings" -> {
                val tile=Tiles106.read(c,id)
                return if(tile.end<=0L)base.copy(body="Set an end date first") else setting(listOf("Once","Daily","Weekly","Monthly").getOrNull(tile.repeat111)?:"Once",Journal111.stamp(tile.end),"Next interval","repeat")
            }
            "Running","Paused","Time up" -> if(number==35){
                val timer=Tiles106.read(c,id)
                val left=timer.pause112.takeIf{it>0}?:timer.remaining(now)
                return base.copy(body=when{timer.pause112>0->"Paused";timer.end==0L->"Choose a timer";left>0->"Running";else->"Time up"},
                    detail=Rules76.clock(left)+" remaining"+if(timer.end>0 && timer.pause112<=0)"\nEnds "+Journal111.stamp(timer.end) else "")
            }
            "Reminder time","Streak","Week history","Target" -> {
                val p=Journal111.prefs(c)
                val goal=p.getInt("goal$id",1).coerceIn(1,99)
                val days=Journal111.habitDays(p,id,now)
                val alarm=p.getInt("alarm$id",-1)
                return when(title){
                    "Target" -> setting("$goal per day","${days.last()} completed today · range 1–99","Increase target","goal")
                    "Reminder time" -> base.copy(body=if(alarm<0)"Off" else "%02d:%02d".format(java.util.Locale.US,alarm/60,alarm%60),detail="Daily reminder · local time")
                    "Streak" -> base.copy(body="${Journal111.streak(p,id,goal,now)} days",detail="${days.count{it>=goal}} of 7 days on target")
                    else->base.copy(body="${days.sum()} entries",detail=days.mapIndexed{i,v->Journal111.stamp(Journal111.shift(now,i-6),"EEE")+"   $v / $goal"}.joinToString("     "))
                }
            }
            "Compare feeds","Service detail","Retry queue","Counter history","Incident timeline","Event timeline","Headline queue","Checklist","Busy time" ->
                return if(keys.size>1)base.copy(body="${keys.size} entries",detail=related()) else base
        }
        return base
    }

    companion object {
        private val history=ArrayDeque<String>()
        @Synchronized private fun thermal(state:String):String{
            val entry=Journal111.stamp(System.currentTimeMillis(),"HH:mm")+" "+state
            if(history.lastOrNull()!=entry)history.addLast(entry)
            if(history.size>6)history.removeFirst()
            return history.reversed().joinToString("\n")
        }
        fun adjust(c:Context,id:Int,name:String):Boolean{
            if(Monitor125.busy() || Call76.locked(c) || Safe103.confidential)return false
            val component=android.appwidget.AppWidgetManager.getInstance(c).getAppWidgetInfo(id)?.provider?:return false
            val n=Ids126.providers.indexOf(component.className.substringAfterLast('.'))+1
            if(n==0)return false
            val current=Deck104.prefs(c).getString("inside$id",null)?:return false
            val title=Catalog1077.cards(c,n).firstOrNull{it.key==current}?.title?:return false
            if(name=="pace" && n in listOf(5,31) && title in listOf("Ticker speed","Auto rotation")){
                val prefs=Deck104.prefs(c)
                prefs.edit().putInt("pace.$id",(prefs.getInt("pace.$id",0)+1)%4).apply()
                return true
            }
            if(n==2){
                val q=WorldFeeds103.prefs(c)
                if(name=="severity" && title=="Severity filter"){
                    q.edit().putInt("level$id",(q.getInt("level$id",1)+1)%3).putInt("page$id",0).apply()
                    return true
                }
                if(name=="alerts" && title=="Alert settings"){
                    q.edit().putBoolean("auto$id",!q.getBoolean("auto$id",true)).apply()
                    World103.schedule(c)
                    return true
                }
            }
            if(n==28 && name=="reconnect" && title=="Reconnect policy"){Servers111.toggle(c);return true}
            if(n==38 && name=="goal" && title=="Target" && Journal111.safe(c)){
                val p=Journal111.prefs(c)
                p.edit().putInt("goal$id",p.getInt("goal$id",1)%99+1).apply()
                return true
            }
            if(n!=35 && n!=36)return false
            val old=Tiles106.read(c,id)
            val next=when{
                n==35 && name=="repeat" && title=="Repeat settings" && old.end>0 -> old.copy(repeat111=(old.repeat111+1)%4)
                n==36 && name=="week" && title=="Week starts" -> old.copy(monday=!old.monday)
                n==36 && name=="counts" && title=="Private view" -> old.copy(counts=!old.counts)
                n==36 && (name=="month1" && title=="Next month" || name=="month-1" && title=="Previous month") ->
                    old.copy(view111=3,offset=if(old.view111==3)old.offset else 0).move(if(name=="month1")1 else -1,true)
                else->return false
            }
            Tiles106.store(c,id,next)
            if(name.startsWith("month"))Deck104.prefs(c).edit().also{Trail1071.clear(it,id)}.apply()
            return true
        }
    }
}
