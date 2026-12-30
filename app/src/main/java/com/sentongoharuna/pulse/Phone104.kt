package com.sentongoharuna.pulse

import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.net.Uri
import android.os.*
import android.provider.Settings
import android.telecom.*
import android.widget.Chronometer

/** Never forward data or actions from an external intent into the private phone task. */
class PhoneLauncher104Activity:Activity(){
    override fun onCreate(state:Bundle?){
        super.onCreate(state)
        startActivity(DeskWidget86.launch(this,"keypad"))
        finish()
    }
}

internal fun DuPhone76.togglePhone104(){
    val component=ComponentName(this,PhoneLauncher104Activity::class.java)
    val on=packageManager.getComponentEnabledSetting(component)==PackageManager.COMPONENT_ENABLED_STATE_ENABLED
    val label=if(on)"Hide DU Phone" else "Show DU Phone"
    AlertDialog.Builder(this).setTitle(label).setMessage("This changes the separate app drawer icon. The dialler widget stays installed.")
        .setNegativeButton("Cancel",null).setPositiveButton(label){_,_->
            runCatching{
                packageManager.setComponentEnabledSetting(component,if(on)PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
                    else PackageManager.COMPONENT_ENABLED_STATE_ENABLED,PackageManager.DONT_KILL_APP)
            }.onSuccess{tell("Launcher updated")}.onFailure{tell("Launcher unavailable")}
        }.show()
}

internal fun DuPhone76.system104(){
    val uri=Uri.parse("package:$packageName")
    val items=linkedMapOf<String,Intent>()
    items["Permissions"]=Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,uri)
    items["Sounds and vibration"]=Intent(Settings.ACTION_SOUND_SETTINGS)
    items["Default apps"]=Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
    if(Build.VERSION.SDK_INT>=26)items["Call notifications"]=Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,packageName)
    if(Build.VERSION.SDK_INT>=34)items["Lock screen calls"]=Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,uri)
    runCatching{items["System blocked numbers"]=getSystemService(TelecomManager::class.java).createManageBlockedNumbersIntent()}
    pick76("Phone settings",items.keys.toList()){n->runCatching{startActivity(items.values.elementAt(n))}.onFailure{tell("Unavailable on this phone")}}
}

internal fun rank104(book:List<Person76>,raw:String,aliases:Map<String,String>):List<Person76>{
    val q=raw.filter(Char::isDigit)
    if(q.isEmpty())return book.filter{Rules76.match(it,raw)}
    val normalized=IslandPhone67.number(raw)
    val groups=List(5){mutableListOf<Person76>()}
    for(p in book){
        val index=when{
            normalized.isNotEmpty() && p.key==normalized->0
            p.phone.filter(Char::isDigit).startsWith(q) || p.key.startsWith(q)->1
            p.digits.startsWith(q) || Rules76.t9(aliases[p.key].orEmpty()).startsWith(q)->2
            Rules76.t9(p.initials).startsWith(q) || p.words104.any{it.startsWith(q)}->3
            Rules76.match(p,raw) || Rules76.t9(aliases[p.key].orEmpty()).contains(q)->4
            else->continue
        }
        groups[index].add(p)
    }
    return groups.flatten()
}

internal fun risk104(c:Context,call:Call,n:String):String {
    val verification=if(Build.VERSION.SDK_INT>=30)call.details.callerNumberVerificationStatus else -1
    return when {
        n.isNotBlank() && IslandPhone67.flag(c,"block",n)->"On your block list"
        verification==Connection.VERIFICATION_STATUS_FAILED->"Carrier verification failed · check the number"
        Data76.repeated(c,n)->"Repeated calls in the last 10 minutes"
        verification==Connection.VERIFICATION_STATUS_PASSED->"Number verified by carrier · identity unknown"
        else->"Caller number unverified"
    }
}

internal class CallRail104(private val a:DuPhone76){
    val view=a.row76(true)
    private var expanded=false
    private val update:()->Unit={a.runOnUiThread{if(!a.isDestroyed && !a.isFinishing)draw()}}
    fun attach(){IslandInCallService.listeners.add(update);draw()}
    fun detach(){IslandInCallService.listeners.remove(update);view.removeAllViews()}
    private fun draw(){
        view.removeAllViews()
        val s=IslandInCallService.current?:return
        val call=IslandInCallService.active()?:return
        val top=a.row76()
        view.add76(top)
        val active=call.state==Call.STATE_ACTIVE || call.state==Call.STATE_HOLDING
        fun open(pad:Boolean){a.startActivity(Intent(a,IslandInCallActivity::class.java).putExtra("showDialpad",pad))}
        top.add76(a.btn76(IslandPhone78.state(call)){open(false)},0,46,1f,2)
        val start=call.details.connectTimeMillis
        if(start>0 && active)top.add76(Chronometer(a).apply{
            setTextColor(mint76);base=SystemClock.elapsedRealtime()-(System.currentTimeMillis()-start).coerceAtLeast(0L);start()
        },76,46)
        val info=a.row76()
        view.add76(info)
        fun tag(label:String,action:()->Unit){info.add76(a.btn76(label){if(IslandInCallService.active()===call)action()},0,46,1f,2)}
        if(call.state==Call.STATE_RINGING){
            tag("Answer"){IslandInCallService.handle("ANSWER")}
            tag("Decline"){IslandInCallService.handle("DECLINE")}
            tag("Caller"){open(false)}
        }else if(active){
            val line=Data76.sims(a).find{it.accountHandle==call.details.accountHandle}
            info.add76(a.type76(listOfNotNull(if(s.isMuted())"Mic off" else "Mic on",Phone108.route(s),
                line?.let{Phone108.line(a,it)}).joinToString("  ·  "),13,mint76).apply{maxLines=2;pad76(5,3)})
        }
        if(!active)return
        top.add76(a.btn76(if(expanded)"Less" else "Controls"){expanded=!expanded;draw()},0,46,1f,2)
        if(!expanded)return
        val scroll=android.widget.HorizontalScrollView(a)
        val row=a.row76()
        scroll.addView(row);view.add76(scroll)
        fun key(t:String,action:()->Unit){row.add76(a.btn76(t){
            if(IslandInCallService.active()===call)runCatching{action()}.onFailure{a.tell("Call control unavailable")}
        },100,48,0f,2)}
        key(if(s.isMuted())"Unmute" else "Mute"){s.setMuted(!s.isMuted())}
        fun route(t:String,type:Int,mask:Int){
            val available=if(Build.VERSION.SDK_INT>=34)s.endpoints.any{it.endpointType==type}
                else (s.callAudioState?.supportedRouteMask?:0) and mask !=0
            if(available)key(t){s.route(type)}
        }
        route("Speaker",CallEndpoint.TYPE_SPEAKER,CallAudioState.ROUTE_SPEAKER)
        route("Handset",CallEndpoint.TYPE_EARPIECE,CallAudioState.ROUTE_EARPIECE)
        route("Bluetooth",CallEndpoint.TYPE_BLUETOOTH,CallAudioState.ROUTE_BLUETOOTH)
        if(call.details.can(Call.Details.CAPABILITY_HOLD)){
            if(call.state==Call.STATE_HOLDING)key("Resume"){call.unhold()} else key("Hold"){call.hold()}
        }
        key("Keypad"){open(true)}
        key("End call"){AlertDialog.Builder(a).setMessage("End this call?").setNegativeButton("Cancel",null)
            .setPositiveButton("End"){_,_->if(IslandInCallService.active()===call)call.disconnect()}.show()}
    }
}

internal object Load104{
    private val cameras=java.util.WeakHashMap<Any,Boolean>()
    @Synchronized fun cinema(key:Any,started:Boolean){if(started)cameras[key]=true else cameras.remove(key)}
    @Synchronized fun busy()=cameras.isNotEmpty() || Call76.rolling()
    fun independent(a:Activity)=a is Scanner108Activity || a is Studio112Activity || a is Vpn107Activity || a is TileStudio106 || a is DuPhone76 || a is IslandInCallActivity || a is PhoneLauncher104Activity ||
        a is Network104Activity || a is JournalEditor111 || a is Unlock110Activity || a is WorldMonitor103Activity || a is ReplyDesk104Activity || a is WidgetStudio104Activity || a is Chat86Activity || a is Incoming91 || a is DuRing76
}
