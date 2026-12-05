package com.sentongoharuna.pulse

import android.content.Context
import androidx.annotation.ColorRes

/** Independent overrides for interface surfaces. A disabled override keeps its last selection. */
internal object DevelopUgandaAppearance {
    data class ColorChoice(val label: String, @ColorRes val resource: Int, @ColorRes val muted: Int = resource)

    enum class Surface(
        val label: String,
        val description: String,
        @ColorRes val standard: Int,
        val options: List<ColorChoice>,
    ) {
        PAGE("Page background", "The canvas behind workflow pages and settings.", R.color.du_surface, listOf(
            ColorChoice("Navy", R.color.du_surface),
            ColorChoice("Graphite", R.color.du_custom_graphite),
            ColorChoice("Forest", R.color.du_custom_forest),
            ColorChoice("Plum", R.color.du_custom_plum),
            ColorChoice("Midnight", R.color.du_custom_midnight),
        )),
        CARD("Cards and panels", "Raised panels, cards and list backgrounds.", R.color.du_surface_raised, listOf(
            ColorChoice("Slate blue", R.color.du_surface_raised),
            ColorChoice("Charcoal", R.color.du_custom_charcoal),
            ColorChoice("Deep teal", R.color.du_custom_deep_teal),
            ColorChoice("Aubergine", R.color.du_custom_aubergine),
            ColorChoice("Indigo", R.color.du_custom_indigo),
        )),
        TEXT("Text", "Main labels and their matching secondary text.", R.color.du_content, listOf(
            ColorChoice("White", R.color.du_content, R.color.du_content_dim),
            ColorChoice("Ivory", R.color.du_custom_ivory, R.color.du_custom_ivory_muted),
            ColorChoice("Ice blue", R.color.du_custom_ice, R.color.du_custom_ice_muted),
            ColorChoice("Rose white", R.color.du_custom_rose_white, R.color.du_custom_rose_muted),
        )),
        ACCENT("Buttons and highlights", "Primary buttons, active choices and highlights.", R.color.du_accent, listOf(
            ColorChoice("Hot pink", R.color.du_accent),
            ColorChoice("Mint", R.color.du_custom_mint),
            ColorChoice("Gold", R.color.du_custom_gold),
            ColorChoice("Sky blue", R.color.du_custom_sky),
            ColorChoice("Coral", R.color.du_custom_coral),
            ColorChoice("Lavender", R.color.du_custom_lavender),
        )),
        BORDER("Borders and dividers", "Outlines around panels and secondary controls.", R.color.du_outline, listOf(
            ColorChoice("Steel blue", R.color.du_outline),
            ColorChoice("Silver", R.color.du_custom_silver),
            ColorChoice("Teal", R.color.du_custom_teal_outline),
            ColorChoice("Violet", R.color.du_custom_violet_outline),
        )),
    }

    enum class TextSize(val label: String, val scale: Float) {
        STANDARD("Standard", 1f), LARGE("Large", 1.12f), EXTRA_LARGE("Extra large", 1.22f),
    }

    enum class Spacing(val label: String, val scale: Float) {
        COMPACT("Compact", 0.75f), STANDARD("Standard", 1f), ROOMY("Roomy", 1.25f),
    }

    enum class Corners(val label: String, val radiusDp: Int?) {
        SQUARE("Square", 0), STANDARD("Standard", null), SOFT("Soft", 18),
    }

    data class Snapshot(
        val surfaces: List<Int>,
        val modeColors: List<Int?>,
        val textSize: TextSize,
        val spacing: Spacing,
        val corners: Corners,
    )

    enum class Preset(val label: String, val detail: String, val colors: Map<Surface, Int>) {
        ORIGINAL("Original", "Navy, white and hot pink", emptyMap()),
        GRAPHITE("Graphite & Gold", "Graphite, charcoal, ivory, gold and silver", mapOf(
            Surface.PAGE to R.color.du_custom_graphite, Surface.CARD to R.color.du_custom_charcoal,
            Surface.TEXT to R.color.du_custom_ivory, Surface.ACCENT to R.color.du_custom_gold,
            Surface.BORDER to R.color.du_custom_silver,
        )),
        FOREST("Forest & Mint", "Forest, deep teal, ivory, mint and teal", mapOf(
            Surface.PAGE to R.color.du_custom_forest, Surface.CARD to R.color.du_custom_deep_teal,
            Surface.TEXT to R.color.du_custom_ivory, Surface.ACCENT to R.color.du_custom_mint,
            Surface.BORDER to R.color.du_custom_teal_outline,
        )),
        PLUM("Plum & Lavender", "Plum, aubergine, rose white, lavender and violet", mapOf(
            Surface.PAGE to R.color.du_custom_plum, Surface.CARD to R.color.du_custom_aubergine,
            Surface.TEXT to R.color.du_custom_rose_white, Surface.ACCENT to R.color.du_custom_lavender,
            Surface.BORDER to R.color.du_custom_violet_outline,
        )),
        MIDNIGHT("Midnight & Sky", "Midnight, indigo, ice blue, sky blue and steel blue", mapOf(
            Surface.PAGE to R.color.du_custom_midnight, Surface.CARD to R.color.du_custom_indigo,
            Surface.TEXT to R.color.du_custom_ice, Surface.ACCENT to R.color.du_custom_sky,
            Surface.BORDER to R.color.du_outline,
        )),
    }

    fun applyPreset(context: Context, preset: Preset) {
        val editor = prefs(context).edit()
        Surface.entries.forEach { surface ->
            val resource = preset.colors[surface]
            editor.putBoolean("${surface.name}_enabled", resource != null)
            if (resource != null) {
                val choice = surface.options.single { it.resource == resource }
                editor.putString("${surface.name}_color", choice.label)
            }
        }
        editor.apply()
    }

    private fun prefs(context: Context) = context.duSharedPreferences("du_appearance", Context.MODE_PRIVATE)

    fun enabled(context: Context, surface: Surface): Boolean =
        prefs(context).getBoolean("${surface.name}_enabled", false)

    fun choice(context: Context, surface: Surface): ColorChoice {
        val saved = prefs(context).getString("${surface.name}_color", null)
        return surface.options.firstOrNull { it.label == saved } ?: surface.options.first()
    }

    fun resource(context: Context, surface: Surface, muted: Boolean = false): Int {
        if (!enabled(context, surface)) return if (muted) R.color.du_content_dim else surface.standard
        val choice = choice(context, surface)
        return if (muted) choice.muted else choice.resource
    }

    fun setEnabled(context: Context, surface: Surface, enabled: Boolean) {
        prefs(context).edit().putBoolean("${surface.name}_enabled", enabled).apply()
    }

    fun select(context: Context, surface: Surface, choice: ColorChoice) {
        require(choice in surface.options)
        prefs(context).edit()
            .putString("${surface.name}_color", choice.label)
            .putBoolean("${surface.name}_enabled", true)
            .apply()
    }

    fun textSize(context: Context): TextSize =
        prefs(context).getString("text_size", null).let { saved ->
            TextSize.entries.firstOrNull { it.name == saved } ?: TextSize.STANDARD
        }

    fun spacing(context: Context): Spacing =
        prefs(context).getString("spacing", null).let { saved ->
            Spacing.entries.firstOrNull { it.name == saved } ?: Spacing.STANDARD
        }

    fun corners(context: Context): Corners =
        prefs(context).getString("corners", null).let { saved ->
            Corners.entries.firstOrNull { it.name == saved } ?: Corners.STANDARD
        }

    fun setTextSize(context: Context, choice: TextSize) {
        prefs(context).edit().putString("text_size", choice.name).apply()
    }

    fun setSpacing(context: Context, choice: Spacing) {
        prefs(context).edit().putString("spacing", choice.name).apply()
    }

    fun setCorners(context: Context, choice: Corners) {
        prefs(context).edit().putString("corners", choice.name).apply()
    }

    fun modeChoice(context: Context, page: DevelopUgandaCameraPage): ColorChoice? {
        val saved = prefs(context).getString("mode_accent_${page.name}", null)
        return Surface.ACCENT.options.firstOrNull { it.label == saved }
    }

    fun setModeChoice(context: Context, page: DevelopUgandaCameraPage, choice: ColorChoice?) {
        require(choice == null || choice in Surface.ACCENT.options)
        prefs(context).edit().putString("mode_accent_${page.name}", choice?.label).apply()
    }

    fun snapshot(context: Context) = Snapshot(
        surfaces = appliedColors(context),
        modeColors = DevelopUgandaCameraPage.entries.map { modeChoice(context, it)?.resource },
        textSize = textSize(context),
        spacing = spacing(context),
        corners = corners(context),
    )

    fun reset(context: Context) {
        prefs(context).edit().clear().apply()
    }

    fun appliedColors(context: Context): List<Int> = Surface.entries.map { resource(context, it) }
}
