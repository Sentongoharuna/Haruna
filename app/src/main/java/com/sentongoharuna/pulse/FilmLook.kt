package com.sentongoharuna.pulse

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.roundToInt

/** Ordinals match film IDs in saved timeline projects. */
internal enum class FilmLook(val title: String, val description: String) {
    ORIGINAL("Original", "Keeps the clip’s original colour and contrast. Use it as your reference."),
    AMBER("Amber highlights", "Adds warmth to brighter areas. Look at sunlit faces, fruit and shop lights."),
    FADED("Faded print", "Lifts deep blacks and softens bright colours. Compare the detail under a stall canopy."),
    COOL("Cool shadows", "Adds blue to the darker parts of the frame, with less change to brighter areas.");

    // Shared by the timeline’s video LUT and Imaging Lab’s comparison frames.
    fun transform(rgb: FloatArray, amount: Float) {
        val light = .2126f * rgb[0] + .7152f * rgb[1] + .0722f * rgb[2]
        when (this) {
            ORIGINAL -> Unit
            AMBER -> {
                rgb[0] += amount * .17f * light
                rgb[1] += amount * .04f * light
                rgb[2] -= amount * .12f * light
            }
            FADED -> {
                rgb[0] += amount * (.09f - .15f * rgb[0])
                rgb[1] += amount * (.07f - .15f * rgb[1])
                rgb[2] += amount * (.085f - .20f * rgb[2])
            }
            COOL -> {
                val shadow = (1f - light) * (1f - light) * amount
                rgb[0] -= shadow * .07f
                rgb[1] += shadow * .035f
                rgb[2] += shadow * .14f
            }
        }
    }

    fun preview(source: Bitmap): Bitmap {
        if (this == ORIGINAL) return source
        val width = source.width
        val pixels = IntArray(width * source.height)
        source.getPixels(pixels, 0, width, 0, 0, width, source.height)
        val rgb = FloatArray(3)
        fun channel(value: Float) = (value.coerceIn(0f, 1f) * 255).roundToInt()
        for (i in pixels.indices) {
            if (i % width == 0 && Thread.currentThread().isInterrupted) throw InterruptedException()
            val pixel = pixels[i]
            rgb[0] = Color.red(pixel) / 255f
            rgb[1] = Color.green(pixel) / 255f
            rgb[2] = Color.blue(pixel) / 255f
            transform(rgb, 1f)
            pixels[i] = Color.rgb(channel(rgb[0]), channel(rgb[1]), channel(rgb[2]))
        }
        return Bitmap.createBitmap(pixels, width, source.height, Bitmap.Config.ARGB_8888)
    }
}
