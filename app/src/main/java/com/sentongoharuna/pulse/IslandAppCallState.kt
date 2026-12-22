package com.sentongoharuna.pulse

import java.lang.ref.WeakReference

/** App-owned calls are separate from Android SIM InCallService state. */
object IslandAppCallState {
    enum class Stage { IDLE, SERVER_PAIRED, PEER_FOUND, RINGING, CONNECTING, ACTIVE, ENDED }
    @Volatile var stage = Stage.IDLE
        private set
    @Volatile var peerHandle = ""
        private set
    @Volatile var startedAt = 0L
        private set
    @Volatile var diagnostic = ""
    private var screen = WeakReference<IslandLanCallActivity>(null)

    fun attach(activity: IslandLanCallActivity) { screen = WeakReference(activity) }
    fun detach(activity: IslandLanCallActivity) {
        if (screen.get() === activity) screen.clear()
    }
    fun update(next: Stage, peer: String = peerHandle) {
        stage = next
        peerHandle = peer
        if (next == Stage.ACTIVE && startedAt == 0L) startedAt = System.currentTimeMillis()
        if (next == Stage.IDLE || next == Stage.ENDED) startedAt = 0L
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
