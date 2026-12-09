package com.sentongoharuna.pulse

import android.content.Context
import java.util.Locale

internal object WorkflowToolPage {
    fun fitSystemBars(window: android.view.Window, root: android.view.View) {
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val safe = insets.getInsets(
                androidx.core.view.WindowInsetsCompat.Type.systemBars() or
                    androidx.core.view.WindowInsetsCompat.Type.displayCutout()
            )
            view.setPadding(safe.left, safe.top, safe.right, safe.bottom)
            insets
        }
        androidx.core.view.ViewCompat.requestApplyInsets(root)
    }

    fun sizeDialog(window: android.view.Window, context: Context, maxWidthDp: Int = 1020) {
        val config = context.resources.configuration
        val available = config.screenWidthDp
        if (available <= 0) return
        val widthDp = minOf(maxWidthDp, available - if (available >= 680) 40 else 28)
        if (widthDp <= 0) return
        val width = (widthDp * context.resources.displayMetrics.density).toInt()
        window.setLayout(width, android.view.ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    fun style(context: Context, html: String): String {
        val theme = DevelopUgandaFivemods8Theme
        val density = context.resources.displayMetrics.density
        fun color(value: Int) = String.format(Locale.ROOT, "#%06x", value and 0xffffff)
        val palette = """
            :root {
              --page: ${color(theme.surface)}; --card: ${color(theme.surfaceRaised)};
              --ink: ${color(theme.content)}; --muted: ${color(theme.contentDim)};
              --line: ${color(theme.outline)}; --accent: ${color(DevelopUgandaModeProfiles.forPage(DevelopUgandaCameraPage.MAIN).chromeAccentColor)};
              --gap: ${theme.spacingUnitPx / density}px; --radius: ${theme.radiusPx / density}px;
              --target: ${theme.touchMinimumPx / density}px;
              --type: ${13 * DevelopUgandaAppearance.textSize(context).scale}px;
            }
        """.trimIndent()
        val styles = context.assets.open("workflow_camera_tools.css").bufferedReader().use { it.readText() }
        return html.replace("</style>", "</style><style>$palette\n$styles</style>")
    }
}
