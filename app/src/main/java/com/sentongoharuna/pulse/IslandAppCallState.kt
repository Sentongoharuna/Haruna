package com.sentongoharuna.pulse

import java.lang.ref.WeakReference
import android.graphics.Bitmap

/** App-owned calls are separate from Android SIM InCallService state. */
object IslandAppCallState {
    enum class Stage { IDLE, SERVER_PAIRED, PEER_FOUND, RINGING, CONNECTING, ACTIVE, ENDED }
    @Volatile var stage = Stage.IDLE
        private set
    @Volatile var peerHandle = ""
        private set
    @Volatile var displayName = ""
        private set
    @Volatile var purposeStatus = ""
    @Volatile var callPurpose = ""
        private set
    @Volatile var photo: Bitmap? = null
        private set
    @Volatile var ringingAt = 0L
        private set
    @Volatile var muted = false
    @Volatile var audioRoute = "Device"
    @Volatile var controlDevice = "Phone"
    @Volatile var startedAt = 0L
        private set
    @Volatile var quality90 = ""
    @Volatile var diagnostic = ""
    @Volatile var reconnect88=0L
    private var screen = WeakReference<IslandLanCallActivity>(null)

    internal fun current84()=screen.get()
    fun attach(activity: IslandLanCallActivity) { screen = WeakReference(activity) }
    fun detach(activity: IslandLanCallActivity) {
        if (screen.get() === activity) screen.clear()
    }
    fun update(next: Stage, peer: String = peerHandle) {
        if(next == Stage.RINGING && stage != Stage.RINGING) ringingAt=System.currentTimeMillis()
        if(next != Stage.RINGING) ringingAt=0L
        if(next==Stage.ENDED && stage==Stage.ACTIVE)History93.record("DU call ended","Calls")
        stage = next
        if(next!=Stage.ACTIVE){reconnect88=0L;quality90=""}
        peerHandle = peer
        if (next == Stage.ACTIVE && startedAt == 0L) startedAt = System.currentTimeMillis()
        if (next == Stage.IDLE || next == Stage.ENDED || next == Stage.SERVER_PAIRED) {
            startedAt = 0L
            if(next == Stage.IDLE || next == Stage.SERVER_PAIRED){
                displayName="";callPurpose="";purposeStatus="";photo=null;muted=false;controlDevice="Phone";audioRoute="Device";diagnostic=""
            }
        }
    }
    fun identity(name: String, purpose: String, image: Bitmap?) {
        displayName=name.take(80);callPurpose=purpose.take(160);photo=image
    }
    fun silence(): Boolean = screen.get()?.let { it.islandSilence(); true } ?: false
    fun toggleMute(): Boolean = screen.get()?.let { it.islandToggleMute(); true } ?: false
    fun systemMute(value:Boolean){screen.get()?.islandSystemMute(value)}
    fun route(name:String){audioRoute=name;screen.get()?.routeChanged()}
    fun hold(value:Boolean)=screen.get()?.hold(value)==true
    fun remoteAnswerLocal()=screen.get()?.answerNow()==true
    fun remoteAnswer():Boolean{
        val a=screen.get() ?:return false
        if(stage!=Stage.RINGING || !a.canAnswer() || Call76.warn(a))return false
        controlDevice="Remote · Android Telecom"
        return a.answerNow()
    }
    fun answer(): Boolean = screen.get()?.isFinishing?.takeIf { !it }?.let {
        screen.get()?.islandAnswer(); true
    } ?: false
    fun decline(): Boolean = screen.get()?.isFinishing?.takeIf { !it }?.let {
        screen.get()?.islandDecline(); true
    } ?: false
    fun end(): Boolean = screen.get()?.isFinishing?.takeIf { !it }?.let {
        screen.get()?.islandEnd(); true
    } ?: false
}
