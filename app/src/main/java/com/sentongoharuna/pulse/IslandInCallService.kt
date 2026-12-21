package com.sentongoharuna.pulse

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.telecom.Call
import android.telecom.InCallService
import android.telecom.CallEndpoint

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
    }
    private val main=Handler(Looper.getMainLooper())
    private val watched=linkedMapOf<Call,Call.Callback>()
    var endpoints:List<CallEndpoint> = emptyList()
        private set
    override fun onAvailableCallEndpointsChanged(availableEndpoints:MutableList<CallEndpoint>){
        super.onAvailableCallEndpointsChanged(availableEndpoints)
        endpoints=availableEndpoints.toList();notifyViews()
    }
    override fun onMuteStateChanged(isMuted:Boolean){super.onMuteStateChanged(isMuted);notifyViews()}
    override fun onCallEndpointChanged(callEndpoint:CallEndpoint){
        super.onCallEndpointChanged(callEndpoint);notifyViews()
    }
    override fun onCreate(){super.onCreate();current=this
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(
            NotificationChannel(CHANNEL,"Phone calls",NotificationManager.IMPORTANCE_HIGH))
    }
    override fun onCallAdded(call:Call){
        super.onCallAdded(call)
        val callback=object:Call.Callback(){
            override fun onStateChanged(call:Call,state:Int){main.post{publish()}}
            override fun onDetailsChanged(call:Call,details:Call.Details){main.post{publish()}}
        }
        watched[call]=callback;call.registerCallback(callback);publish()
    }
    override fun onCallRemoved(call:Call){
        watched.remove(call)?.let{call.unregisterCallback(it)}
        super.onCallRemoved(call);publish()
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
        val display=call.details.handle?.schemeSpecificPart ?: "Unknown number"
        val intent=Intent(this,IslandInCallActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val pi=PendingIntent.getActivity(this,ID,intent,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val builder=Notification.Builder(this,CHANNEL)
            .setSmallIcon(android.R.drawable.sym_action_call)
            .setContentTitle(if(ringing)"Incoming call" else "Call in progress")
            .setContentText(display)
            .setCategory(Notification.CATEGORY_CALL)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setOngoing(true)
            .setContentIntent(pi)
        if(ringing)builder.setFullScreenIntent(pi,true)
        manager.notify(ID,builder.build())
    }
    override fun onDestroy(){
        watched.forEach{(call,callback)->call.unregisterCallback(callback)};watched.clear()
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).cancel(ID)
        if(current===this)current=null
        notifyViews();super.onDestroy()
    }
}
