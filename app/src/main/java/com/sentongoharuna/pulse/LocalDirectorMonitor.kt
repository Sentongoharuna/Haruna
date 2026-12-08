package com.sentongoharuna.pulse

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class LocalDirectorMonitor : AppCompatActivity() {
    companion object {
        const val EXTRA_TOOL = "local_director_tool"
        const val EXTRA_PAIRING = "director_camera_pairing"

        fun mainCamera(context: Context, tool: String) =
            Intent(context, DevelopUgandaAllProCameraActivity::class.java).putExtra(EXTRA_TOOL, tool)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val palette = DevelopUgandaFivemods8Theme
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val inset = palette.spacingUnitPx * 3
            setPadding(inset, inset, inset, inset)
            setBackgroundColor(palette.surface)
        }
        page.addView(TextView(this).apply {
            text = "Local Director Monitor"
            textSize = 22f
            setTextColor(palette.content)
        })
        page.addView(TextView(this).apply {
            text = "Choose what to monitor in Main Camera."
            textSize = 13f
            setTextColor(palette.contentDim)
        })
        for ((tool, title, details) in listOf(
            Triple("waveform", "Exposure", "Luma waveform"),
            Triple("parade", "Color", "Red, green and blue levels"),
            Triple("guides", "Framing", "Composition guides"),
            Triple("audio", "Sound", "Audio headroom"),
            Triple("pairing", "Camera host", "Pair a director phone on Wi-Fi")
        )) {
            page.addView(Button(this).apply {
                isAllCaps = false
                gravity = android.view.Gravity.START or android.view.Gravity.CENTER_VERTICAL
                DevelopUgandaBroadcastPresentation.workflowAction(this)
                WorkflowMenuStyle.label(this, title, details)
                minimumHeight = (62 * resources.displayMetrics.density).toInt()
                setOnClickListener {
                    WorkflowTouch.action(this)
                    startActivity(mainCamera(this@LocalDirectorMonitor, tool))
                }
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = palette.spacingUnitPx })
        }
        val scroll = ScrollView(this).apply { addView(page) }
        setContentView(DevelopUgandaAdaptivePageLayout.wrap(this, scroll, maxWideDp = 680))
    }
}
