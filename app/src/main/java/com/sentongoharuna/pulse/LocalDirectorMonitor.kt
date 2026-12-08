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
            text = "Open Main Camera with a monitor tool already active. The scopes measure the camera preview."
            textSize = 13f
            setTextColor(palette.contentDim)
        })
        for ((tool, title) in listOf(
            "waveform" to "Exposure · Luma waveform",
            "parade" to "Color · RGB parade",
            "guides" to "Composition · Frame guides",
            "audio" to "Sound · Audio headroom",
            "pairing" to "Main Camera · Director pairing"
        )) {
            page.addView(Button(this).apply {
                text = title
                isAllCaps = false
                DevelopUgandaBroadcastPresentation.workflowAction(this)
                CameraPreviewStyle.regularLabel(this)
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
