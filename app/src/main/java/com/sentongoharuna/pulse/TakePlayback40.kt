package com.sentongoharuna.pulse

import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import java.util.Locale

/** One decoder, one audio output. Seek to the current media time on a cut between files. */
@androidx.annotation.OptIn(UnstableApi::class)
internal class TakePlayback40(private val host: Activity, private val original: Uri, private val enhanced: Uri) :
    Dialog(host, android.R.style.Theme_Material_Dialog_NoActionBar), DefaultLifecycleObserver {
    private val skin = InterfaceSkin.active(host).forCamera()
    private val accent = CameraPreviewStyle.accent(host)
    private val root = LinearLayout(host).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundColor(skin.page)
    }
    private val surface = PlayerView(host).apply {
        tag = "ab40_video"
        useController = false
        setShutterBackgroundColor(Color.BLACK)
    }
    private val progress = SeekBar(host).apply { tag = "ab40_seek"; max = 10000 }
    private val clock = TextView(host).apply {
        tag = "ab40_clock"
        gravity = Gravity.CENTER
        setTextColor(skin.ink)
        textSize = 13f
        setPadding(0, dp(5), 0, dp(5))
    }
    private var engine: ExoPlayer? = null
    private var copy = false
    private var scrubbing = false
    private var resumeAfterSeek = false
    private var failed = false
    private var ready = false
    private val buttons = mutableMapOf<String, TextView>()
    private val owner = host as? LifecycleOwner
    private fun dp(n: Int) = host.px15(n)
    private fun row() = LinearLayout(host).also { root.addView(it, MATCH_PARENT, WRAP_CONTENT) }

    private fun button(row: LinearLayout, name: String, label: String, action: () -> Unit) {
        val key = TextView(host).apply {
            tag = "ab40_" + name
            text = label
            typeface = skin.font(false)
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(dp(3), dp(4), dp(3), dp(4))
            minHeight = dp(46)
            setOnClickListener { IslandAlerts.haptic(it); action() }
        }
        row.addView(key, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { setMargins(dp(2),dp(2),dp(2),dp(2)) })
        buttons[name] = key
    }

    private fun paint() {
        val p = engine ?: return
        val loop = p.repeatMode == Player.REPEAT_MODE_ONE
        buttons.getValue("play").text = when {
            failed -> "Retry"
            p.playbackState == Player.STATE_ENDED -> "Replay"
            p.playWhenReady -> "Pause"
            else -> "Play"
        }
        buttons.getValue("speed").text = when (p.playbackParameters.speed) {
            .5f -> "0.5×"
            .25f -> "0.25×"
            else -> "1×"
        }
        buttons.getValue("loop").text = if (loop) "Loop ON" else "Loop OFF"
        buttons.getValue("sound").text = if (p.volume > 0f) "Sound ON" else "Sound OFF"
        for ((name, v) in buttons) {
            val selected = when (name) {
                "a" -> !copy
                "b" -> copy
                "loop" -> loop
                "sound" -> p.volume > 0f
                "speed" -> p.playbackParameters.speed != 1f
                else -> false
            }
            v.isSelected = selected
            v.setTextColor(if (selected) accent else skin.ink)
            v.background = host.plate15(skin.panel, if (selected) accent else skin.border, skin.corners)
        }
    }

    private fun time(ms: Long) = String.format(Locale.US, "%02d:%02d.%03d", ms/60000, ms/1000%60, ms%1000)
    private fun position() = (engine?.duration ?: 0L).coerceAtLeast(0L) * progress.progress / progress.max
    private fun update() {
        val p = engine ?: return
        val duration = p.duration.coerceAtLeast(0L)
        val t = if (scrubbing) position() else p.currentPosition.coerceAtLeast(0L)
        if (!scrubbing && duration > 0) progress.progress = (t * progress.max / duration).toInt()
        progress.requires953("Open playable media with a known duration.").isEnabled = duration > 0L && !failed && ready
        val title = if (copy) "B   Enhanced" else "A   Original"
        clock.text = when {
            failed -> "Cannot play this file. Try the other version."
            !ready -> "$title    ·    Loading…"
            else -> "$title     " + time(t) + "   /   " + time(duration)
        }
    }
    private val pulse = object : Runnable {
        override fun run() {
            if (engine == null) return
            update()
            root.postDelayed(this, 100L)
        }
    }
    private fun select(next: Boolean) {
        val p = engine ?: return
        val at = if (p.playbackState == Player.STATE_ENDED) 0L else p.currentPosition.coerceAtLeast(0L)
        val run = p.playWhenReady && p.playbackState != Player.STATE_ENDED
        copy = next
        ready = false
        failed = false
        p.setMediaItem(MediaItem.fromUri(if (copy) enhanced else original), at)
        p.playWhenReady = run
        p.prepare()
        paint()
        update()
    }
    private fun skip(amount: Long) {
        val p = engine ?: return
        if (p.duration > 0L) p.seekTo((p.currentPosition + amount).coerceIn(0L,p.duration-1))
    }
    override fun onStart() {
        super<Dialog>.onStart()
        val p = ExoPlayer.Builder(host).build()
        engine = p
        surface.player = p
        p.volume = 0f
        p.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) ready = true
                paint()
                update()
            }
            override fun onPlayerError(error: PlaybackException) {
                failed = true
                p.pause()
                paint()
                update()
            }
        })
        owner?.lifecycle?.addObserver(this)
        select(false)
        root.post(pulse)
    }
    override fun onPause(owner: LifecycleOwner) {
        engine?.pause()
        resumeAfterSeek = false
        paint()
    }
    override fun onStop() {
        root.removeCallbacks(pulse)
        owner?.lifecycle?.removeObserver(this)
        val p = engine
        engine = null
        surface.player = null
        p?.release()
        super<Dialog>.onStop()
    }
    override fun onDestroy(owner: LifecycleOwner) { dismiss() }
    init {
        val sources = row()
        button(sources, "a", "A   Original") { if (copy) select(false) }
        button(sources, "b", "B   Enhanced") { if (!copy) select(true) }
        button(sources, "close", "Done") { dismiss() }
        root.addView(surface, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
        root.addView(clock, MATCH_PARENT, WRAP_CONTENT)
        root.addView(progress, MATCH_PARENT, dp(40))
        val transport = row()
        button(transport, "back", "−1 s") { skip(-1000L) }
        button(transport, "play", "Play") {
            engine?.let { p ->
                if (failed) select(copy)
                if (p.playbackState == Player.STATE_ENDED) { p.seekTo(0L); p.play() }
                else if (p.playWhenReady) p.pause() else p.play()
                paint()
            }
        }
        button(transport, "next", "+1 s") { skip(1000L) }
        val options = row()
        button(options, "speed", "1×") {
            engine?.let { it.setPlaybackSpeed(when (it.playbackParameters.speed) { 1f -> .5f; .5f -> .25f; else -> 1f }) }
            paint()
        }
        button(options, "loop", "Loop OFF") {
            engine?.let { it.repeatMode = if (it.repeatMode == Player.REPEAT_MODE_ONE) Player.REPEAT_MODE_OFF else Player.REPEAT_MODE_ONE }
            paint()
        }
        button(options, "sound", "Sound OFF") {
            engine?.let { it.volume = if (it.volume > 0f) 0f else 1f }
            paint()
        }
        progress.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onStartTrackingTouch(bar: SeekBar) {
                scrubbing = true
                resumeAfterSeek = engine?.playWhenReady == true
                engine?.pause()
            }
            override fun onProgressChanged(bar: SeekBar, value: Int, user: Boolean) {
                if (user && !scrubbing) engine?.seekTo(position())
            }
            override fun onStopTrackingTouch(bar: SeekBar) {
                engine?.seekTo(position())
                scrubbing = false
                if (resumeAfterSeek) engine?.play()
                paint()
            }
        })
        setContentView(root)
        LiveCoach.placeInHeader(host, window, sources)
        window?.setBackgroundDrawable(ColorDrawable(skin.page))
        window?.setLayout(MATCH_PARENT, MATCH_PARENT)
        root.setOnApplyWindowInsetsListener { v, i ->
            v.setPadding(dp(8)+i.systemWindowInsetLeft,dp(8)+i.systemWindowInsetTop,
                dp(8)+i.systemWindowInsetRight,dp(8)+i.systemWindowInsetBottom)
            i
        }
    }
}
