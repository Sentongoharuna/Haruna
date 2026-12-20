package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import kotlin.math.roundToInt

/** A missing type setting follows All cards. Old per-role edge choices are deliberately ignored. */
internal object StudioCardAppearance {
    enum class Part(val label: String, val choices: List<String>) {
        COLOR("Outline colour", listOf("Theme", "Blue-grey", "Silver", "Teal", "Violet", "Gold")),
        WIDTH("Line thickness", listOf("1 dp", "2 dp", "3 dp", "4 dp")),
        PATTERN("Line pattern", listOf("Solid", "Dashed", "Dotted", "Hidden")),
        CORNERS("Corners", listOf("Theme", "Square", "8 dp", "12 dp", "18 dp", "24 dp")),
        FILL("Card background", listOf("Theme", "Slate blue", "Charcoal", "Deep teal", "Indigo")),
        SELECTION("Selection tint", listOf("Standard", "Subtle", "Strong")),
    }
    private val colors = mapOf("Blue-grey" to R.color.du_outline, "Silver" to R.color.du_custom_silver,
        "Teal" to R.color.du_custom_teal_outline, "Violet" to R.color.du_custom_violet_outline, "Gold" to R.color.du_custom_gold,
        "Slate blue" to R.color.du_surface_raised, "Charcoal" to R.color.du_custom_charcoal,
        "Deep teal" to R.color.du_custom_deep_teal, "Indigo" to R.color.du_custom_indigo)

    fun key(role: StudioCardStyle.Role?, part: Part) = "card_face_${role?.name ?: "ALL"}_${part.name}"

    data class Face(val color: Int, val width: Int, val pattern: String, val radius: Float,
                    val fill: Int?, val selection: Float) {
        fun applyTo(shape: GradientDrawable) {
            shape.cornerRadius = radius
            when (pattern) {
                "Hidden" -> shape.setStroke(0, Color.TRANSPARENT)
                "Dashed" -> shape.setStroke(width, color, 5f * width, 3f * width)
                "Dotted" -> shape.setStroke(width, color, width.toFloat(), 2f * width)
                else -> shape.setStroke(width, color)
            }
        }
    }
    fun resolve(context: Context, role: StudioCardStyle.Role?): Face {
        val skin=InterfaceSkin.active(context)
        if(skin.basicLines){
            val d=context.resources.displayMetrics.density
            return Face(context.getColor(R.color.du_outline),(d*skin.thick).roundToInt().coerceAtLeast(1),
                "Solid",d*skin.corners,null,.08f)
        }
        val saved = StudioCardStyle.prefs(context).all
        fun value(part: Part): String {
            val local = role?.let { saved[key(it, part)] as? String }
            return local ?: saved[key(null, part)] as? String ?: part.choices.first()
        }
        fun color(part: Part): Int? {
            val name = value(part)
            return colors[name]?.let(context::getColor) ?: if (name.startsWith("#"))
                runCatching { Color.parseColor(name) }.getOrNull() else null
        }
        val density = context.resources.displayMetrics.density
        val width = if(saved[key(null,Part.WIDTH)]==null && (role==null || saved[key(role,Part.WIDTH)]==null))
            InterfaceSkin.active(context).thick else value(Part.WIDTH).substringBefore(' ').toIntOrNull()?.coerceIn(1, 4) ?: 1
        val radius = value(Part.CORNERS)
        val outline=if(skin.instrument30!=null && value(Part.COLOR)=="Theme")skin.border
            else color(Part.COLOR) ?: DevelopUgandaFivemods8Theme.outline
        return Face(outline,
            (width * density).roundToInt().coerceAtLeast(1), value(Part.PATTERN),
            when (radius) {
                "Square" -> 0f
                "Theme" -> DevelopUgandaFivemods8Theme.radiusPx.toFloat()
                else -> ((radius.substringBefore(' ').toIntOrNull() ?: 18) * density).roundToInt().toFloat()
            }, color(Part.FILL), when (value(Part.SELECTION)) { "Subtle" -> .08f; "Strong" -> .32f; else -> .16f })
    }

    fun reset(context: Context, role: StudioCardStyle.Role?, allTypes: Boolean = false) {
        val editor = StudioCardStyle.prefs(context).edit()
        val scopes = if (allTypes) listOf(null) + StudioCardStyle.Role.entries else listOf(role)
        for (scope in scopes) for (part in Part.entries) editor.remove(key(scope, part))
        editor.apply()
    }
}
