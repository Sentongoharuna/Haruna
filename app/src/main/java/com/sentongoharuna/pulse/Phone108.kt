package com.sentongoharuna.pulse

import android.app.PendingIntent
import android.app.KeyguardManager
import android.content.*
import android.graphics.*
import android.graphics.drawable.*
import android.os.*
import android.telecom.*
import android.telephony.TelephonyManager
import android.view.*
import android.widget.*

internal object Phone108{
    val groups=listOf("Favourites","Family","Business","Emergency contacts","Colleagues")
    fun group(c:Context)=Data76.p(c).getInt("speed108.page",0).coerceIn(groups.indices)
    fun group(c:Context,id:Int)=Deck104.prefs(c).getInt("speed109.$id",group(c)).coerceIn(groups.indices)
    val controls=linkedMapOf(
        "order" to listOf("Telephone","Calculator","Mirrored"),
        "shape" to listOf("Rounded","Square","Pill"),
        "fill" to listOf("Glass","Clear","Solid"),
        "size" to listOf("Standard","Smaller","Larger"),
        "feedback" to listOf("Follow phone","Visual only","Quiet"))
    private val names=listOf("Key layout","Key shape","Key surface","Number size","Touch feedback")
    fun copyOption(c:Context,id:Int,k:String)=Deck104.prefs(c).getInt("key109.$id.$k",option(c,k)).coerceIn(controls.getValue(k).indices)
    fun clearCopy(c:Context,id:Int){
        Deck104.prefs(c).edit().apply{
            remove("speed109.$id")
            for(k in controls.keys)remove("key109.$id.$k")
        }.apply()
    }
    fun settings(c:Context,id:Int,pages:Page108):PendingIntent{
        val first=Page108.key(c,id,"go","keysorder")
        controls.entries.forEachIndexed{i,(k,items)->
            pages.add("keys$k",names[i],items[copyOption(c,id,k)],
                "Phone widget #$id  ·  Use the arrows for more settings.",
                "Change "+names[i].lowercase(),Page108.key(c,id,"keypad",k))
        }
        pages.add("reset109","Phone defaults","Follow DU Phone","Reset key settings and group selection on this copy. Saved numbers stay in place.",
            "Use phone defaults",Page108.key(c,id,"inherit"))
        return first
    }
    fun slot(page:Int,i:Int)=if(page==0)"speed104.$i" else "speed108.$page.$i"
    fun option(c:Context,key:String)=Data76.p(c).getInt("keys108.$key",0)
    fun colour(c:Context)=Deck104.colors[option(c,"colour").coerceIn(Deck104.colors.indices)]
    fun order(layout:Int)=when(layout){
        1->"789456123*0#"
        2->"321654987#0*"
        else->"123456789*0#"
    }
    fun digits(c:Context)=order(option(c,"order"))
    fun shape(c:Context)=listOf(18,6,28)[option(c,"shape")]
    fun alpha(c:Context)=listOf(190,65,245)[option(c,"fill")]
    fun surface(c:Context,tint:Int,pressed:Boolean=false,opacity:Int=alpha(c))=GradientDrawable(GradientDrawable.Orientation.TL_BR,
        intArrayOf((if(pressed)0x83000000.toInt() else 0x13000000) or (tint and 0xffffff),(opacity shl 24) or 0x202630)).apply{
        cornerRadius=c.dp76(shape(c)).toFloat()
        setStroke(c.dp76(1).coerceAtLeast(1),0x39000000.toInt() or (tint and 0xffffff))
    }
    fun plate(c:Context,tint:Int,hit:Boolean,id:Int=0)=Bitmap.createBitmap(192,84,Bitmap.Config.ARGB_8888).apply{
        val opacity=listOf(190,65,245)[copyOption(c,id,"fill")]
        surface(c,tint,hit,opacity).apply{setBounds(1,1,191,83);cornerRadius=listOf(18,6,28)[copyOption(c,id,"shape")]*1.75f;setStroke(2,(if(hit)tint else 0x26d8e7ff))}.draw(Canvas(this))
    }
    fun line(c:Context,account:PhoneAccount):String{
        val label=account.label.toString()
        val radio=runCatching{c.getSystemService(TelephonyManager::class.java).createForPhoneAccountHandle(account.accountHandle)}.getOrNull()
        val provider=runCatching{radio?.networkOperatorName}.getOrNull()
        val bars=if(Build.VERSION.SDK_INT>=28)runCatching{radio?.signalStrength?.level}.getOrNull() else null
        return listOfNotNull(label,provider?.takeIf{it.isNotBlank() && it!=label},bars?.let{"Signal $it/4"}).joinToString("  ·  ")
    }
    fun route(s:IslandInCallService):String{
        if(Build.VERSION.SDK_INT>=34)return s.endpoint()
        val state=s.callAudioState?:return "Route unknown"
        return when(state.route){
            CallAudioState.ROUTE_BLUETOOTH->if(Build.VERSION.SDK_INT>=28)runCatching{state.activeBluetoothDevice?.name}.getOrNull()?:"Bluetooth" else "Bluetooth"
            CallAudioState.ROUTE_SPEAKER->"Speaker"
            CallAudioState.ROUTE_WIRED_HEADSET->"Wired"
            CallAudioState.ROUTE_EARPIECE->"Handset"
            else->"Route unknown"
        }
    }
    fun personal(c:Context)=!Load104.busy() && !Safe103.confidential && !Cloud84.privateHost(c) &&
        c.getSystemService(KeyguardManager::class.java)?.isDeviceLocked==false && !Call76.locked(c)
    fun glyph(kind:Int)=when(kind){1->"↙";2->"↗";3->"↯";5->"×";6->"⊘";else->"◷"}

    // Short-lived call tokens do not identify callers. Never apply a stale action to another call.
    private val tokens=java.util.WeakHashMap<Call,String>()
    @Synchronized fun token(call:Call)=tokens.getOrPut(call){java.util.UUID.randomUUID().toString()}
    fun handle(c:Context,cmd:String){
        val call=IslandInCallService.active()?:return
        if(!personal(c) || token(call)!=cmd.substringAfter(':'))return
        val op=cmd.substringBefore(':')
        val service=IslandInCallService.current?:return
        if(call.state==Call.STATE_ACTIVE || call.state==Call.STATE_HOLDING){
            runCatching{
                when(op){
                    "mute"->service.setMuted(true)
                    "unmute"->service.setMuted(false)
                    "hold"->if(call.state==Call.STATE_ACTIVE && call.details.can(Call.Details.CAPABILITY_HOLD))call.hold()
                    "resume"->if(call.state==Call.STATE_HOLDING && call.details.can(Call.Details.CAPABILITY_HOLD))call.unhold()
                }
            }.onFailure{Toast.makeText(c,"Call control unavailable",Toast.LENGTH_SHORT).show()}
            return
        }
        if(call.state!=Call.STATE_RINGING)return
        if(cmd.startsWith("answer:"))IslandInCallService.handle("ANSWER")
        if(cmd.startsWith("reject:"))IslandInCallService.handle("DECLINE")
    }
}

internal fun DuPhone76.keys108(){
    val options=linkedMapOf(
        "order" to listOf("Telephone","Calculator","Mirrored"),
        "shape" to listOf("Rounded","Square","Pill"),
        "fill" to listOf("Glass","Clear","Solid"),
        "size" to listOf("Standard","Smaller","Larger"),
        "colour" to listOf("Mint","Sky","Gold","Violet","Rose","Ice"),
        "feedback" to listOf("Follow phone","Visual only","Quiet"),
        "match" to listOf("Show when permitted","Hide matches"),
        "portraits" to listOf("Show when permitted","Initials only"))
    val labels=listOf("Layout","Key shape","Surface","Number size","Lighting","Feedback","T9","Portraits")
    pick76("DU Phone · Keys & contacts",options.entries.mapIndexed{i,(k,values)->labels[i]+"  ·  "+values[Phone108.option(this,k)]}+
        listOf("Speed dial groups","SIM for this call","Reset keypad")){i->
        fun update(){render();DialWidget103.refreshCalls(this);Deck104.request(this)}
        when(i){
            8->group108()
            9->choose76()
            10->{pref.edit().apply{options.keys.forEach{remove("keys108.$it")}}.apply();update()}
            else->{
                val k=options.keys.elementAt(i)
                pick76(labels[i],options.getValue(k)){v->
                    pref.edit().putInt("keys108.$k",v).apply();update();keys108()
                }
            }
        }
    }
}
internal fun DuPhone76.group108(assign:String=""){
    pick76("Speed dial · nine slots per group",Phone108.groups){page->
        pref.edit().putInt("speed108.page",page).apply()
        DialWidget103.refreshCalls(this)
        speed104(assign=assign)
    }
}
internal fun DuPhone76.video108(n:String){
    val h=IslandPhone67.get(this,"appHandle",n)
    if(h.isBlank()){
        edit76("DU video · link contact","","DU call ID",48){
            val key=it.trim()
            if(key.isNotEmpty()){IslandPhone67.put(this,"appHandle",n,key);video108(n)}
        }
    }else startActivity(address86(this,h,true))
}
