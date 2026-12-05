package com.sentongoharuna.pulse

import android.content.Context
import androidx.annotation.ColorRes

/** Independent overrides for interface surfaces. A disabled override keeps its last selection. */
internal object DevelopUgandaAppearance {
    data class ColorChoice(val label: String, @ColorRes val resource: Int, @ColorRes val muted: Int = resource)

    enum class Surface(
        val label: String,
        @ColorRes val standard: Int,
        val options: List<ColorChoice>,
    ) {
        PAGE("Page background", R.color.du_surface, listOf(
            ColorChoice("Navy", R.color.du_surface),
            ColorChoice("Graphite", R.color.du_custom_graphite),
            ColorChoice("Forest", R.color.du_custom_forest),
            ColorChoice("Plum", R.color.du_custom_plum),
        )),
        CARD("Cards and panels", R.color.du_surface_raised, listOf(
            ColorChoice("Slate blue", R.color.du_surface_raised),
            ColorChoice("Charcoal", R.color.du_custom_charcoal),
            ColorChoice("Deep teal", R.color.du_custom_deep_teal),
            ColorChoice("Aubergine", R.color.du_custom_aubergine),
        )),
        TEXT("Text", R.color.du_content, listOf(
            ColorChoice("White", R.color.du_content, R.color.du_content_dim),
            ColorChoice("Ivory", R.color.du_custom_ivory, R.color.du_custom_ivory_muted),
            ColorChoice("Ice blue", R.color.du_custom_ice, R.color.du_custom_ice_muted),
        )),
        ACCENT("Buttons and highlights", R.color.du_accent, listOf(
            ColorChoice("Hot pink", R.color.du_accent),
            ColorChoice("Mint", R.color.du_custom_mint),
            ColorChoice("Gold", R.color.du_custom_gold),
            ColorChoice("Sky blue", R.color.du_custom_sky),
        )),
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

    fun reset(context: Context) {
        prefs(context).edit().clear().apply()
    }

    fun appliedColors(context: Context): List<Int> = Surface.entries.map { resource(context, it) }
}
