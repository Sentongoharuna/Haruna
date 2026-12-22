package com.sentongoharuna.pulse

import android.app.*
import android.content.*
import android.graphics.*
import android.net.Uri
import android.os.*
import android.telecom.Call
import android.view.*
import android.widget.*
import androidx.camera.core.Camera
import androidx.camera.video.Recording
import java.lang.ref.WeakReference
import java.util.WeakHashMap

/** Only app-owned recorder handles. The SIM path receives no audio. */
internal object Call76{
    @Volatile var level=0f
    private var owner=WeakReference<Activity>(null)
    private var recorder=WeakReference<Recording>(null)
    private var page:DevelopUgandaCameraPage?=null
    private var since=0L
    private var sound=false
    private var muted=false
    private var zoom=1f
    private var ev=0
    private var returnPending=false
    private var snapshot:Intent?=null
    private val timer=Handler(Looper.getMainLooper())
    private class Clock(var held:Long=0,var total:Long=0,var started:Long=0)
    private val clocks=WeakHashMap<Call,Clock>()
    fun frame(host:Activity,camera:Camera?){
        if(camera==null)return
        if(returnPending && owner.get()===host && IslandInCallService.active()==null &&
            IslandAppCallState.stage!=IslandAppCallState.Stage.ACTIVE){
            returnPending=false
            runCatching{
                val state=camera.cameraInfo.zoomState.value ?:return@runCatching
                camera.cameraControl.setZoomRatio(zoom.coerceIn(state.minZoomRatio,state.maxZoomRatio))
                val exp=camera.cameraInfo.exposureState
                if(exp.isExposureCompensationSupported && exp.exposureCompensationRange.contains(ev))
                    camera.cameraControl.setExposureCompensationIndex(ev)
            }
        }
        if(!returnPending){
            if(owner.get()!==host){owner=WeakReference(host);snapshot=Intent(host.intent).setClass(host,host.javaClass)}
            zoom=camera.cameraInfo.zoomState.value?.zoomRatio ?:1f;ev=camera.cameraInfo.exposureState.exposureCompensationIndex
        }
    }
    fun capture(host:Activity,recording:Recording?,mode:DevelopUgandaCameraPage,hasSound:Boolean){
        owner=WeakReference(host);snapshot=Intent(host.intent).setClass(host,host.javaClass)
        recorder=WeakReference(recording);page=mode;since=SystemClock.elapsedRealtime();sound=hasSound;muted=false
    }
    fun finalise(host:Activity){
        if(host===owner.get()){recorder.clear();sound=false;muted=false;since=0}
    }
    fun rolling()=recorder.get()!=null || ModeFaces.session()!=null
    fun warn(c:Context)=rolling() && Data76.settings(c,"record")
    fun ownerLabel():String=when{
        IslandInCallService.active()?.state==Call.STATE_ACTIVE->"Phone call"
        IslandAppCallState.stage==IslandAppCallState.Stage.ACTIVE->if(IslandAppCallState.muted)"DU muted" else "DU call"
        rolling()->if(!sound || muted)"Video muted" else "Camera"
        else->"Idle"
    }
    fun mark(c:Context,event:String){
        if(event=="Ringing" || event=="DU ringing" || event=="Connected")returnPending=owner.get()!=null
        if(!rolling())return
        val stamp=SystemClock.elapsedRealtime()-(since.takeIf{it>0} ?:ModeFaces.session()?.since ?:SystemClock.elapsedRealtime())
        Data76.event(c,"","REC "+(page?.name ?:ModeFaces.session()?.page?.name.orEmpty())+"  "+Rules76.clock(stamp)+"."+((stamp/100)%10)+" · "+event)
    }
    fun returnToCamera(a:Activity){
        val i=snapshot
        if(i!=null)runCatching{a.startActivity(Intent(i).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_SINGLE_TOP))}
            .onFailure{a.finish()}
        a.finish()
    }
    fun hasCamera()=snapshot!=null
    fun canMute()=recorder.get()!=null && sound && !muted
    fun muteTake(c:Context):Boolean{
        val r=recorder.get() ?:return false
        return runCatching{r.mute(true);muted=true;mark(c,"Video track muted by operator");true}.getOrDefault(false)
    }
    fun answer(c:Context,answer:()->Unit){
        if(!warn(c)){answer();return}
        if(c !is Activity || c.isFinishing)return
        val dialog=AlertDialog.Builder(c).setTitle("Video is recording")
            .setMessage("Android may interrupt audio or stop this take. Muting affects the CameraX movie track only. Separate sound recorders have their own controls.")
            .setNegativeButton("Cancel",null).setPositiveButton("Answer"){_,_->answer()}
        if(canMute())dialog.setNeutralButton("Mute video and answer"){_,_->
            if(muteTake(c))answer() else Toast.makeText(c,"Could not mute the video",Toast.LENGTH_SHORT).show()
        }
        dialog.show()
    }
    fun state(c:Context,call:Call,state:Int){
        val clock=clocks.getOrPut(call){Clock()}
        val now=SystemClock.elapsedRealtime()
        if(state==Call.STATE_ACTIVE && clock.started==0L)clock.started=now
        if(state==Call.STATE_HOLDING && clock.held==0L){
            clock.held=now
            val delay=Data76.p(c).getInt("d76.hold",90)
            if(delay>0)timer.postDelayed({
                if(call.state==Call.STATE_HOLDING && clock.held==now){
                    Toast.makeText(c,"Call on hold for $delay seconds",Toast.LENGTH_LONG).show()
                    IslandInCallService.notifyViews()
                    if(Build.VERSION.SDK_INT>=26)runCatching{(c.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator)
                        .vibrate(VibrationEffect.createOneShot(170,VibrationEffect.DEFAULT_AMPLITUDE))}
                }
            },delay*1000L)
        }else if(state!=Call.STATE_HOLDING && clock.held>0){
            clock.total+=now-clock.held;clock.held=0
        }
        mark(c,when(state){Call.STATE_RINGING->"Ringing";Call.STATE_ACTIVE->"Connected";Call.STATE_DISCONNECTED->"Call ended";else->IslandPhone78.state(call)})
    }
    fun held(call:Call):Long=clocks[call]?.let{if(it.held==0L)0 else SystemClock.elapsedRealtime()-it.held} ?:0
    fun timing(call:Call):String{
        val clock=clocks[call] ?:return IslandPhone78.duration(call)
        val total=if(call.details.connectTimeMillis>0)System.currentTimeMillis()-call.details.connectTimeMillis else if(clock.started>0)SystemClock.elapsedRealtime()-clock.started else 0L
        val hold=clock.total+held(call)
        val first=if(call.details.connectTimeMillis>0)Data76.stamp(call.details.connectTimeMillis) else "Pending"
        return "Connected · $first\nElapsed · "+Rules76.clock(total)+"\nOn hold · "+Rules76.clock(hold)+"\nConversation · "+Rules76.clock(total-hold)
    }
    fun locked(c:Context)=(c.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager).isKeyguardLocked
    fun fail(cause:android.telecom.DisconnectCause):String=when(cause.code){
        android.telecom.DisconnectCause.BUSY->"Busy · try a callback later"
        android.telecom.DisconnectCause.ERROR->"Connection failed · check coverage or choose another SIM"
        android.telecom.DisconnectCause.RESTRICTED->"Restricted · check network and account settings"
        android.telecom.DisconnectCause.CANCELED->"Cancelled before connection"
        android.telecom.DisconnectCause.REJECTED->"Call declined"
        android.telecom.DisconnectCause.REMOTE->"Ended by the other caller"
        else->cause.description?.toString() ?:cause.label?.toString() ?:"Call ended"
    }
}
// These public transfer members were added after the app's compile SDK.
// Require both the public capability constant and the matching method.
internal object Transfer76{
    fun method(call:Call,consult:Boolean):java.lang.reflect.Method?{
        if(Build.VERSION.SDK_INT<37 || call.state!=Call.STATE_ACTIVE)return null
        return runCatching{
            val name=if(consult)"CAPABILITY_TRANSFER_CONSULTATIVE" else "CAPABILITY_TRANSFER"
            val flag=Call.Details::class.java.getField(name).getInt(null)
            if(flag==0 || !call.details.can(flag))return@runCatching null
            if(consult)Call::class.java.getMethod("transfer",Call::class.java)
            else Call::class.java.getMethod("transfer",Uri::class.java,java.lang.Boolean.TYPE)
        }.getOrNull()
    }
    fun available(call:Call)=method(call,false)!=null || method(call,true)!=null &&
        IslandInCallService.current?.calls?.any{it!==call && it.state==Call.STATE_HOLDING}==true
}
internal fun Activity.route76(call:Call,deflect:Boolean){
    if(Build.VERSION.SDK_INT<28 || Call76.locked(this))return
    val options=mutableListOf<Pair<String,()->Unit>>()
    if((deflect && call.details.can(Call.Details.CAPABILITY_SUPPORT_DEFLECT)) ||
        (!deflect && Transfer76.method(call,false)!=null)){
        options.add((if(deflect)"Redirect incoming call" else "Transfer to number") to {
            val edit=EditText(this).apply{inputType=android.text.InputType.TYPE_CLASS_PHONE;hint="Destination"}
            AlertDialog.Builder(this).setTitle("Confirm destination").setView(edit).setNegativeButton("Cancel",null)
                .setPositiveButton("Confirm"){_,_->
                    val n=edit.text.toString().replace(" ","")
                    if(!n.matches(Regex("\\+?[0-9]{6,15}")))return@setPositiveButton
                    val u=Uri.fromParts("tel",n,null)
                    runCatching{
                        if(deflect && call.state==Call.STATE_RINGING && call.details.can(Call.Details.CAPABILITY_SUPPORT_DEFLECT))call.deflect(u)
                        else if(!deflect)requireNotNull(Transfer76.method(call,false)).invoke(call,u,true)
                        Unit
                    }.onFailure{info76("Network","Transfer unavailable")}
                }.show()
            Unit
        })
    }
    if(!deflect && Transfer76.method(call,true)!=null){
        IslandInCallService.current?.calls?.filter{it!==call && it.state==Call.STATE_HOLDING}?.forEach{peer->
            options.add(("Complete consultation with "+IslandPhone78.identity(this,peer).name) to {
                if(peer.state==Call.STATE_HOLDING && call.state==Call.STATE_ACTIVE)
                    runCatching{requireNotNull(Transfer76.method(call,true)).invoke(call,peer)}.onFailure{info76("Transfer","Network refused the transfer")}
                Unit
            })
        }
    }
    pick76("Confirm call routing",options.map{it.first}){options[it].second()}
}
internal fun Activity.menu76(call:Call?){
    val pref=Data76.p(this);val rows=pref.getString("d76.tones","").orEmpty().lines().filter{it.isNotBlank()}
    pick76("Menu sequences · never store PINs",rows+listOf("Add a sequence","Clear all")){i->
        if(i==rows.size)edit76("Save menu digits only",hint="Example 1,2,5",limit=24){s->
            if(Regex("[0-9*#,]{1,24}").matches(s))pref.edit().putString("d76.tones",(rows+s).distinct().takeLast(24).joinToString("\n")).apply()
            else info76("Menu sequence","Use digits, * or # and commas for pauses.")
        }else if(i==rows.size+1)pref.edit().remove("d76.tones").apply()
        else if(call!=null){
            AlertDialog.Builder(this).setTitle("Send "+rows[i]+"?").setNegativeButton("Cancel",null).setPositiveButton("Send"){_,_->
                val h=Handler(mainLooper)
                fun tone(j:Int){
                    if(j>=rows[i].length || call.state!=Call.STATE_ACTIVE || IslandInCallService.active()!==call || isFinishing)return
                    val digit=rows[i][j]
                    if(digit==','){h.postDelayed({tone(j+1)},1600);return}
                    call.playDtmfTone(digit)
                    h.postDelayed({call.stopDtmfTone();h.postDelayed({tone(j+1)},160)},180)
                };tone(0)
            }.show()
        }else info76("Saved sequence","Use Telephone menus during an active SIM call.")
    }
}
