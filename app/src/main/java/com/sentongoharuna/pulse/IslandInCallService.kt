package com.sentongoharuna.pulse

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.telecom.Call
import android.telecom.InCallService
import android.telecom.CallEndpoint
import android.telecom.CallAudioState
import android.app.Person
import android.provider.Settings

/** Telecom owns the call. This service presents and controls it only while selected as default Phone. */
class IslandInCallService:InCallService(){
    companion object {
        @Volatile var current:IslandInCallService?=null
            private set
        val listeners=mutableSetOf<()->Unit>()
        private const val CHANNEL="du_phone_calls"
        private const val ID=6601
        fun active():Call?=current?.calls?.firstOrNull{it.state==Call.STATE_RINGING}
            ?:current?.calls?.firstOrNull{it.state!=Call.STATE_DISCONNECTED}
        fun notifyViews(){listeners.toList().forEach{runCatching{it()}}}
        fun handle(action:String){val call=active() ?:return
            when(action){"ANSWER"->if(call.state==Call.STATE_RINGING){
                    val service=current ?:return
                    if(Call76.warn(service))service.onBringToForeground(false) else call.answer(0)
                }
                "DECLINE"->if(call.state==Call.STATE_RINGING)call.reject(false,null)
                "END"->call.disconnect()
                "SILENCE"->current?.silenceCallRinger()
            }
        }
    }
    private val main=Handler(Looper.getMainLooper())
    private val watched=linkedMapOf<Call,Call.Callback>()
    private val callStates=java.util.WeakHashMap<Call,Int>()
    private var muted=false
    private var currentEndpoint:CallEndpoint?=null
    private val diagnostics=linkedMapOf<String,String>()
    private var satelliteHandoff:PendingIntent?=null
    fun diagnostics():List<String> = diagnostics.values.toList()
    fun satelliteHandoff()=satelliteHandoff
    fun silenceCallRinger(){
        runCatching{(getSystemService(TELECOM_SERVICE) as android.telecom.TelecomManager).silenceRinger()}
    }
    fun isMuted()=muted
    fun endpoint()=currentEndpoint?.endpointName?.toString() ?: "Phone"
    fun route(type:Int){
        if(Build.VERSION.SDK_INT>=34){
            endpoints.firstOrNull{it.endpointType==type}?.let{target->
                requestCallEndpointChange(target,mainExecutor,
                    object:android.os.OutcomeReceiver<Void,android.telecom.CallEndpointException>{
                        override fun onResult(result:Void?){}
                        override fun onError(error:android.telecom.CallEndpointException){}
                    })
            }
        }else @Suppress("DEPRECATION") setAudioRoute(if(type==CallEndpoint.TYPE_SPEAKER)
            CallAudioState.ROUTE_SPEAKER else if(type==CallEndpoint.TYPE_BLUETOOTH)CallAudioState.ROUTE_BLUETOOTH else CallAudioState.ROUTE_EARPIECE)
    }
    var endpoints:List<CallEndpoint> = emptyList()
        private set
    override fun onAvailableCallEndpointsChanged(availableEndpoints:MutableList<CallEndpoint>){
        super.onAvailableCallEndpointsChanged(availableEndpoints)
        endpoints=availableEndpoints.toList();notifyViews()
    }
    @Suppress("DEPRECATION")
    override fun onCallAudioStateChanged(state:CallAudioState){
        super.onCallAudioStateChanged(state)
        if(Build.VERSION.SDK_INT<34){muted=state.isMuted;notifyViews();DialWidget103.refreshCalls(this)}
    }
    override fun onMuteStateChanged(isMuted:Boolean){super.onMuteStateChanged(isMuted);muted=isMuted;notifyViews();DialWidget103.refreshCalls(this)}
    override fun onCallEndpointChanged(callEndpoint:CallEndpoint){
        super.onCallEndpointChanged(callEndpoint);currentEndpoint=callEndpoint;notifyViews();DialWidget103.refreshCalls(this)
    }
    override fun onCreate(){super.onCreate();current=this
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(
            NotificationChannel(CHANNEL,"Phone calls",NotificationManager.IMPORTANCE_HIGH))
    }
    internal val waits76=mutableSetOf<Call>()
    override fun onCallAdded(call:Call){
        DialWidget103.refreshCalls(this)
        android.os.Handler(mainLooper).post{DeskWidget86.refresh(this,true)}
        super.onCallAdded(call)
        val callback=object:Call.Callback(){
            override fun onPostDialWait(call:Call,remainingPostDialSequence:String){main.post{
                if(watched.containsKey(call)){waits76.add(call);notifyViews()}
            }}
            override fun onStateChanged(call:Call,state:Int){main.post{
                DialWidget103.refreshCalls(this@IslandInCallService)
                if(callStates[call]!=state)Call76.state(this@IslandInCallService,call,state)
                if(state==Call.STATE_RINGING)IslandPhone69.ring(call)
                if(callStates.put(call,state)!=state)IslandPhone78.stateHaptic(this@IslandInCallService,state)
                if(state==Call.STATE_DISCONNECTED)recordEnded(call)
                publish()
            }}
            override fun onConnectionEvent(call:Call,event:String,extras:android.os.Bundle){main.post{
                if(Build.VERSION.SDK_INT>=31 && event==Call.EVENT_DISPLAY_DIAGNOSTIC_MESSAGE){
                    val id=extras.getInt(Call.EXTRA_DIAGNOSTIC_MESSAGE_ID).toString()
                    diagnostics[id]=extras.getCharSequence(Call.EXTRA_DIAGNOSTIC_MESSAGE)?.toString().orEmpty()
                }else if(Build.VERSION.SDK_INT>=31 && event==Call.EVENT_CLEAR_DIAGNOSTIC_MESSAGE){
                    diagnostics.remove(extras.getInt(Call.EXTRA_DIAGNOSTIC_MESSAGE_ID).toString())
                }else if(Build.VERSION.SDK_INT>=35 &&
                    event==android.telephony.TelephonyManager.EVENT_DISPLAY_EMERGENCY_MESSAGE){
                    satelliteHandoff=extras.getParcelable(
                        android.telephony.TelephonyManager.EXTRA_EMERGENCY_CALL_TO_SATELLITE_LAUNCH_INTENT,
                        PendingIntent::class.java)
                }
                notifyViews()
            }}
            override fun onDetailsChanged(call:Call,details:Call.Details){main.post{publish()}}
        }
        watched[call]=callback;call.registerCallback(callback)
        callStates[call]=call.state;Call76.state(this,call,call.state)
        if(call.state==Call.STATE_RINGING){IslandPhone69.ring(call);IslandPhone78.stateHaptic(this,Call.STATE_RINGING)}
        publish()
        if(Settings.canDrawOverlays(this) && !CameraIslandService.visible){
            val i=Intent(this,CameraIslandService::class.java).setAction("du.phone.call")
            runCatching{if(Build.VERSION.SDK_INT>=26)startForegroundService(i) else startService(i)}
        }
    }
    override fun onCallRemoved(call:Call){
        DialWidget103.refreshCalls(this)
        android.os.Handler(mainLooper).post{DeskWidget86.refresh(this,true)}
        recordEnded(call)
        IslandPhone69.clear(call)
        callStates.remove(call);waits76.remove(call)
        watched.remove(call)?.let{call.unregisterCallback(it)}
        super.onCallRemoved(call);publish()
    }
    private val ended=java.util.Collections.newSetFromMap(java.util.WeakHashMap<Call,Boolean>())
    private fun recordEnded(call:Call){
        if(!ended.add(call))return
        val cause=call.details.disconnectCause ?:return
        val number=call.details.handle?.schemeSpecificPart.orEmpty()
        val label=when(cause.code){
            android.telecom.DisconnectCause.MISSED->"Missed call"
            android.telecom.DisconnectCause.LOCAL->"Ended on this device"
            else->Call76.fail(cause)
        }
        val candidate=number.takeIf{it.count(Char::isDigit)>=7 && call.details.handle?.scheme=="tel" &&
            call.details.handlePresentation==android.telecom.TelecomManager.PRESENTATION_ALLOWED &&
            checkSelfPermission(android.Manifest.permission.READ_CONTACTS)==android.content.pm.PackageManager.PERMISSION_GRANTED &&
            !IslandPhone78.identity(this,call).saved}
        WorkflowSetup.prefs(this).edit().putString("phone74.unsaved",candidate.orEmpty()).apply()
        IslandPhone69.ended(this,number,label)
        if(cause.code==android.telecom.DisconnectCause.BUSY || cause.code==android.telecom.DisconnectCause.ERROR)
            IslandPhone69.failure(this,number,label)
        else IslandPhone69.clearFailure(this)
        if(cause.code==android.telecom.DisconnectCause.MISSED && number.isNotBlank())notifyMissed(number)
    }
    private fun notifyMissed(number:String){
        val manager=getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(NotificationChannel("du_phone_missed","Missed calls",NotificationManager.IMPORTANCE_DEFAULT))
        val intent=Intent(this,IslandDialerActivity::class.java).putExtra("followupNumber",number)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pi=PendingIntent.getActivity(this,number.hashCode(),intent,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        manager.notify(6900+number.hashCode().ushr(1)%10000,Notification.Builder(this,"du_phone_missed")
            .setSmallIcon(android.R.drawable.sym_action_call).setContentTitle("Missed call")
            .setContentText(if(IslandPhone78.boolean(this,"privacy",true))"Tap to review and call back later" else number)
            .setVisibility(Notification.VISIBILITY_PRIVATE).setContentIntent(pi)
            .addAction(Notification.Action.Builder(null,"Call back later",pi).build()).build())
    }
    override fun onBringToForeground(showDialpad:Boolean){
        super.onBringToForeground(showDialpad)
        startActivity(Intent(this,IslandInCallActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra("showDialpad",showDialpad))
    }
    private fun publish(){
        notifyViews()
        val call=active()
        val manager=getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if(call==null){manager.cancel(ID);return}
        val ringing=call.state==Call.STATE_RINGING
        val identity=IslandPhone78.identity(this,call)
        val locked=(getSystemService(KEYGUARD_SERVICE) as android.app.KeyguardManager).isKeyguardLocked
        val privateName=IslandPhone78.boolean(this,"privacy",true) && locked
        val display=if(privateName)"Private caller" else identity.name
        val intent=Intent(this,IslandInCallActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val pi=PendingIntent.getActivity(this,ID,intent,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        fun action(label:String,code:Int)=PendingIntent.getBroadcast(this,ID+code,
            Intent(this,IslandCallActionReceiver::class.java).setAction(label),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val builder=Notification.Builder(this,CHANNEL)
            .setSmallIcon(android.R.drawable.sym_action_call)
            .setContentTitle(if(ringing)"Incoming call" else "Call in progress")
            .setContentText(display)
            .setCategory(Notification.CATEGORY_CALL)
            .setVisibility(if(IslandPhone78.boolean(this,"privacy",true))Notification.VISIBILITY_SECRET else Notification.VISIBILITY_PRIVATE)
            .setPublicVersion(Notification.Builder(this,CHANNEL)
                .setSmallIcon(android.R.drawable.sym_action_call)
                .setContentTitle("Phone call")
                .setContentText("Caller hidden")
                .build())
            .setOngoing(true)
            .setContentIntent(pi)
        if(Build.VERSION.SDK_INT>=36 && !ringing && Data76.settings(this,"live"))runCatching{
            Notification.Builder::class.java.getMethod("setRequestPromotedOngoing",java.lang.Boolean.TYPE).invoke(builder,true)
        }
        if(ringing)builder.setFullScreenIntent(pi,true)
        if(Build.VERSION.SDK_INT>=31){
            val person=Person.Builder().setName(display.ifBlank{"Unknown caller"}).build()
            builder.setStyle(if(ringing)Notification.CallStyle.forIncomingCall(person,action("DECLINE",1),action("ANSWER",2))
                else Notification.CallStyle.forOngoingCall(person,action("END",3)))
        }else if(ringing){
            builder.addAction(android.R.drawable.ic_menu_close_clear_cancel,"Decline",action("DECLINE",1))
            builder.addAction(android.R.drawable.sym_action_call,"Answer",action("ANSWER",2))
        }else builder.addAction(android.R.drawable.ic_menu_close_clear_cancel,"End",action("END",3))
        manager.notify(ID,builder.build())
    }
    override fun onDestroy(){
        watched.forEach{(call,callback)->call.unregisterCallback(callback)};watched.clear()
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).cancel(ID)
        if(current===this)current=null
        notifyViews();super.onDestroy()
    }
}
