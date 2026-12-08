package com.sentongoharuna.pulse

import android.content.Context
import java.util.Locale

internal object WorkflowToolPage {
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
