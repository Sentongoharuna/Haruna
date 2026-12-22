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
    private var starting = false
    private var finishing = false
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when(intent?.action) {
            ANSWER -> { IslandAppCallState.answer(); return START_NOT_STICKY }
            END -> { finish(true); return START_NOT_STICKY }
        }
        if (Build.VERSION.SDK_INT < 26 || starting) return START_NOT_STICKY
        peer = intent?.getStringExtra("peer").orEmpty().take(48)
        if (peer.isEmpty()) { stopSelf(); return START_NOT_STICKY }
        incoming = intent?.action == START_INCOMING
        starting = true
        current = this
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel("du_app_call", "DU app calls", NotificationManager.IMPORTANCE_HIGH))
        try {
            startForeground(308, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_PHONE_CALL)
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
                        { IslandAppCallState.controlDevice="Telecom remote control"
                            if(!IslandAppCallState.answer()) throw IllegalStateException("App call no longer ringing") },
                        { if(!finishing) IslandAppCallState.end() },
                        { /* Media is controlled by its connected WebRTC peer. */ },
                        { /* No hold capability advertised for this LAN call. */ }
                    ) {
                        scope = this
                        val callScope=this
                        tasks.launch { callScope.availableEndpoints.collect { endpoints = it } }
                        tasks.launch { callScope.currentCallEndpoint.collect { IslandAppCallState.audioRoute = it.name.toString() } }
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
    private fun pending(action:String, id:Int) = PendingIntent.getService(this,id,
        Intent(this,IslandAppTelecomService::class.java).setAction(action),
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
            .setFullScreenIntent(open, incoming && (Build.VERSION.SDK_INT < 34 ||
                getSystemService(NotificationManager::class.java).canUseFullScreenIntent()))
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(NotificationCompat.Builder(this,"du_app_call")
                .setSmallIcon(android.R.drawable.sym_action_call)
                .setContentTitle("DU app call")
                .setContentText("Open to view call details")
                .build())
            .setOngoing(true)
            .setStyle(style).build()
    }
    fun mediaConnected() {
        if (!incoming) tasks.launch { runCatching { scope?.setActive() } }
        incoming = false
        getSystemService(NotificationManager::class.java).notify(308, notification())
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
