package com.sentongoharuna.pulse

import android.app.Activity
import android.app.AlertDialog
import android.net.Uri
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.VideoView
import kotlin.math.roundToInt

internal object DevelopUgandaCornerReplay {
    fun show(activity: Activity) {
        val density = activity.resources.displayMetrics.density
        val panel = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            val inset = (16 * density).roundToInt()
            setPadding(inset, inset, inset, 0)
        }
        val video = VideoView(activity).apply {
            contentDescription = "Around-the-corner LiDAR reconstruction replay"
        }
        val status = TextView(activity).apply {
            text = "RECORDED LIDAR REPLAY • Live mode requires a compatible external sensor."
            textSize = 13f
            setTextColor(DevelopUgandaFivemods8Theme.content)
        }
        panel.addView(video, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (184 * density).roundToInt()))
        panel.addView(status)
        val dialog = AlertDialog.Builder(activity)
            .setTitle("TOOL 01 • SEE AROUND CORNERS")
            .setView(panel)
            .setNegativeButton("CLOSE", null)
            .setNeutralButton("PAUSE", null)
            .setPositiveButton("RESTART", null)
            .create()
        dialog.setOnDismissListener { video.stopPlayback() }
        DevelopUgandaDialogStyler.show(dialog)

        val play = dialog.getButton(AlertDialog.BUTTON_NEUTRAL)
        play.setOnClickListener {
            if (video.isPlaying) {
                video.pause()
                play.text = "PLAY"
            } else {
                video.start()
                play.text = "PAUSE"
            }
        }
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            video.seekTo(0)
            video.start()
            play.text = "PAUSE"
        }
        video.setOnCompletionListener { play.text = "PLAY" }
        video.setOnErrorListener { _, _, _ ->
            status.text = "THE RECORDED REPLAY COULD NOT BE PLAYED"
            play.isEnabled = false
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled = false
            true
        }
        video.setVideoURI(Uri.parse("android.resource://${activity.packageName}/${R.raw.around_corner_replay}"))
        video.start()
    }
}
