package com.sentongoharuna.pulse

import android.app.Activity
import android.app.AlertDialog
import android.media.MediaPlayer
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.VideoView
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale
import kotlin.math.roundToInt

internal object DevelopUgandaCornerReplay {
    fun show(activity: Activity) {
        val density = activity.resources.displayMetrics.density
        fun dp(value: Int) = (value * density).roundToInt()
        val panel = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(8))
        }
        val video = VideoView(activity).apply {
            contentDescription = "Recorded around-the-corner LiDAR replay"
        }
        val status = TextView(activity).apply {
            text = "Recorded LiDAR example. Live hidden-scene sensing requires external hardware."
            textSize = 13f
            setTextColor(DevelopUgandaFivemods8Theme.content)
        }
        val position = TextView(activity).apply { text = "0:00 / —"; textSize = 13f }
        val scrub = SeekBar(activity).apply {
            contentDescription = "Replay position"
            isEnabled = false
        }
        panel.addView(video, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(184)))
        panel.addView(scrub, LinearLayout.LayoutParams(-1, dp(48)))
        panel.addView(position)
        panel.addView(status)
        val builder = AlertDialog.Builder(activity)
            .setTitle("Tool 01 · Around corners")
            .setView(panel)
            .setNegativeButton("Close", null)
            .setNeutralButton("Pause", null)
            .setPositiveButton("Restart", null)
        val dialog = builder.create()
        val handler = Handler(Looper.getMainLooper())
        fun clock(ms: Int) = String.format(Locale.US, "%d:%02d", ms / 60_000, ms / 1_000 % 60)
        var ready = false
        var dragging = false
        val update = object : Runnable {
            override fun run() {
                if (!dialog.isShowing || !ready) return
                val value = if (dragging) scrub.progress else video.currentPosition.also { scrub.progress = it }
                position.text = "${clock(value)} / ${clock(scrub.max)}"
                handler.postDelayed(this, 150L)
            }
        }
        dialog.setOnDismissListener {
            handler.removeCallbacks(update)
            video.stopPlayback()
        }
        DevelopUgandaDialogStyler.show(dialog)
        val play = dialog.getButton(AlertDialog.BUTTON_NEUTRAL)
        val restart = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
        play.requires953("Wait for a playable take and its duration.").isEnabled = false
        restart.requires953("Wait for a playable take and its duration.").isEnabled = false
        play.setOnClickListener {
            if (video.isPlaying) video.pause() else video.start()
            play.text = if (video.isPlaying) "Pause" else "Play"
        }
        restart.setOnClickListener {
            video.seekTo(0)
            video.start()
            play.text = "Pause"
        }
        scrub.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onStartTrackingTouch(bar: SeekBar) { dragging = true }
            override fun onProgressChanged(bar: SeekBar, progress: Int, fromUser: Boolean) {
                if (fromUser && !dragging && ready) video.seekTo(progress)
            }
            override fun onStopTrackingTouch(bar: SeekBar) {
                video.seekTo(bar.progress)
                dragging = false
            }
        })
        video.setOnPreparedListener { media: MediaPlayer ->
            scrub.max = media.duration.coerceAtLeast(1)
            play.requires953("Wait for a playable take and its duration.").isEnabled = true
            restart.requires953("Wait for a playable take and its duration.").isEnabled = true
            scrub.requires953("Wait for a playable take and its duration.").isEnabled = true
            ready = true
            handler.post(update)
        }
        video.setOnCompletionListener { play.text = "Play" }
        video.setOnErrorListener { _, _, _ ->
            status.text = "The recorded replay could not be played."
            play.requires953("Wait for a playable take and its duration.").isEnabled = false
            restart.requires953("Wait for a playable take and its duration.").isEnabled = false
            scrub.requires953("Wait for a playable take and its duration.").isEnabled = false
            ready = false
            true
        }
        (activity as? AppCompatActivity)?.let { host ->
            panel.addView(android.widget.Button(activity).apply {
                text = "Open Around Corners Studio"
                isAllCaps = false
                DevelopUgandaBroadcastPresentation.workflowAction(this)
                setOnClickListener {
                    dialog.dismiss()
                    SpatialSceneDialog.aroundCorners().show(host.supportFragmentManager, "du_corner_scene")
                }
            }, LinearLayout.LayoutParams(-1, dp(48)))
        }
        video.setVideoURI(Uri.parse("android.resource://${activity.packageName}/${R.raw.around_corner_replay}"))
        video.start()
    }
}
