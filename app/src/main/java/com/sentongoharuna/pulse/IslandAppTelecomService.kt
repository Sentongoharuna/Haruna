package com.sentongoharuna.pulse

import android.app.Service
import android.app.PendingIntent
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.Person
import androidx.core.telecom.CallAttributesCompat
import androidx.core.telecom.CallControlScope
import androidx.core.telecom.CallsManager
import android.telecom.DisconnectCause
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect
import androidx.core.telecom.CallEndpointCompat
import androidx.core.telecom.CallControlResult
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

/** Registers only DU-owned media calls; Android SIM calls stay with InCallService. */
class IslandAppTelecomService : Service() {
    companion object {
        const val START_INCOMING = "du.appcall.INCOMING"
        const val START_OUTGOING = "du.appcall.OUTGOING"
        const val ANSWER = "du.appcall.ANSWER"
        const val END = "du.appcall.END"
        @Volatile var current: IslandAppTelecomService? = null
            private set
    }
    private val tasks = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var scope: CallControlScope? = null
    private var endpoints: List<CallEndpointCompat> = emptyList()
    private var peer = ""
    private var incoming = false
    private var session=""
    private var answered=false
    private var connectedAt09=0L
    private var starting = false
    private var finishing = false
    internal fun registered75()=scope!=null && !finishing
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if(intent?.action==ANSWER || intent?.action==END){
            if(!starting || intent.getStringExtra("session")!=session){
                if(!starting)stopSelf()
                return START_NOT_STICKY
            }
        }
        when(intent?.action) {
            ANSWER -> { IslandAppCallState.answer(); return START_NOT_STICKY }
            END -> { finish(true); return START_NOT_STICKY }
        }
        if (Build.VERSION.SDK_INT < 26 || starting) return START_NOT_STICKY
        peer = intent?.getStringExtra("peer").orEmpty().take(48)
        if (peer.isEmpty()) { stopSelf(); return START_NOT_STICKY }
        incoming = intent?.action == START_INCOMING
        session=intent?.getStringExtra("session").orEmpty()
        starting = true
        current = this
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel("du_app_call", "DU app calls", NotificationManager.IMPORTANCE_HIGH))
        try {
            if(Build.VERSION.SDK_INT>=29)startForeground(308, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_PHONE_CALL)
            else startForeground(308,notification())
            tasks.launch {
                try {
                    val manager = CallsManager(this@IslandAppTelecomService)
                    manager.registerAppWithTelecom(CallsManager.CAPABILITY_BASELINE)
                    val attributes = CallAttributesCompat(
                        displayName = peer,
                        address = Uri.parse("duapp:$peer"),
                        direction = if(incoming) CallAttributesCompat.DIRECTION_INCOMING else CallAttributesCompat.DIRECTION_OUTGOING,
                        callType = CallAttributesCompat.CALL_TYPE_AUDIO_CALL,
                        callCapabilities = 0
                    )
                    manager.addCall(attributes,
                        { remoteAction {
                            check(!finishing && IslandAppCallState.remoteAnswer())
                            answered=true
                        } },
                        { remoteAction {
                            if(!finishing){
                                finishing=true
                                check(IslandAppCallState.end())
                            }
                        } },
                        { remoteAction { check(IslandAppCallState.hold(false)) } },
                        { remoteAction { check(IslandAppCallState.hold(true)) } }
                    ) {
                        scope = this
                        val callScope=this
                        if(IslandAppCallState.stage==IslandAppCallState.Stage.ACTIVE)mediaConnected()
                        tasks.launch { callScope.availableEndpoints.collect { endpoints = it } }
                        tasks.launch { callScope.currentCallEndpoint.collect { IslandAppCallState.route(it.name.toString()) } }
                        tasks.launch { callScope.isMuted.collect { IslandAppCallState.systemMute(it) } }
                    }
                } catch (error: Exception) {
                    IslandAppCallState.diagnostic = "Telecom registration failed: ${error.javaClass.simpleName}"
                } finally { stopSelf() }
            }
        } catch (error: Exception) {
            IslandAppCallState.diagnostic = "Call notification unavailable: ${error.javaClass.simpleName}"
            stopSelf()
        }
        return START_NOT_STICKY
    }
    private suspend fun remoteAction(block:()->Unit){
        withTimeout(4000L){withContext(Dispatchers.Main.immediate){block()}}
    }
    fun answerFromPhone(){
        val s=scope
        if(s==null){IslandAppCallState.diagnostic="Registering call · tap Answer again";return}
        if(answered || finishing)return
        tasks.launch{
            val ok=runCatching{s.answer(CallAttributesCompat.CALL_TYPE_AUDIO_CALL) is CallControlResult.Success}.getOrDefault(false)
            if(ok && !finishing){
                answered=true
                IslandAppCallState.controlDevice="Phone"
                if(!IslandAppCallState.remoteAnswerLocal())finish(true)
            }else IslandAppCallState.diagnostic="Android could not answer this call"
        }
    }
    fun updatePeer(name:String){
        peer=name
        runCatching{getSystemService(NotificationManager::class.java).notify(308,notification())}
    }
    private fun pending(action:String, id:Int) = PendingIntent.getService(this,id,
        Intent(this,IslandAppTelecomService::class.java).setAction(action).putExtra("session",session),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    private fun notification(): android.app.Notification {
        val person = Person.Builder().setName(peer).build()
        val open = PendingIntent.getActivity(this, 7,
            Intent(this,IslandLanCallActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val style = if(incoming) NotificationCompat.CallStyle.forIncomingCall(person,
            pending(END, 8), pending(ANSWER, 9))
            else NotificationCompat.CallStyle.forOngoingCall(person, pending(END, 8))
        return NotificationCompat.Builder(this,"du_app_call")
            .setSmallIcon(android.R.drawable.sym_action_call)
            .setContentTitle("DU app call · $peer")
            .setContentIntent(open)
            .apply{if(incoming && (Build.VERSION.SDK_INT < 34 ||
                getSystemService(NotificationManager::class.java).canUseFullScreenIntent()))setFullScreenIntent(open,true)}
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(NotificationCompat.Builder(this,"du_app_call")
                .setSmallIcon(android.R.drawable.sym_action_call)
                .setContentTitle("DU app call")
                .setContentText("Open to view call details")
                .build())
            .setOngoing(true)
            .apply{
                if(!incoming && connectedAt09>0){
                    setWhen(connectedAt09);setUsesChronometer(true);setShowWhen(true)
                    setOnlyAlertOnce(true)
                    setShortCriticalText("DU")
                }
            }
            .setRequestPromotedOngoing(!incoming && Data76.settings(this,"live"))
            .setStyle(style).build()
    }
    fun mediaConnected() {
        if(connectedAt09==0L)connectedAt09=System.currentTimeMillis()
        if (!incoming && !answered) tasks.launch { runCatching { scope?.setActive() } }
        incoming = false
        updatePeer(peer)
    }
    fun requestRoute(name: String) {
        val endpoint=endpoints.firstOrNull { it.name.toString().contains(name,true) }
        if(endpoint==null) { IslandAppCallState.diagnostic="$name route unavailable";return }
        tasks.launch { runCatching { scope?.requestEndpointChange(endpoint) }
            .onFailure { IslandAppCallState.diagnostic="Audio route failed: ${it.javaClass.simpleName}" } }
    }
    fun finish(local: Boolean) {
        if(finishing) return
        finishing = true
        if(local) IslandAppCallState.end()
        tasks.launch { runCatching { scope?.disconnect(DisconnectCause(DisconnectCause.LOCAL)) }; stopSelf() }
    }
    override fun onDestroy() {
        if(current === this) current = null
        tasks.cancel(); scope = null
        super.onDestroy()
    }
}
