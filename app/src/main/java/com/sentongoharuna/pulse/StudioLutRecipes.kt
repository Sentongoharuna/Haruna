package com.sentongoharuna.pulse

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.Writer
import java.util.Locale
import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.roundToInt

internal object StudioLutRecipes {
    val trims = listOf("Warmth", "Contrast", "Saturation")
    private fun prefs(c: Context) = c.duSharedPreferences("lut_studio_recipes", Context.MODE_PRIVATE)
    private fun key(scope: String, id: String, index: Int) = "trim/${scope.uppercase(Locale.ROOT)}/$id/$index"
    fun trim(c: Context, scope: String, id: String, index: Int) = prefs(c).getInt(key(scope, id, index), 0)
    fun setTrim(c: Context, scope: String, id: String, index: Int, value: Int) {
        prefs(c).edit().putInt(key(scope, id, index), value.coerceIn(-50, 50)).apply()
    }
    fun reset(c: Context, scope: String, id: String) {
        prefs(c).edit().apply { trims.indices.forEach { remove(key(scope, id, it)) } }.apply()
    }
    fun adjusted(c: Context, scope: String, profile: DevelopUgandaColorEngine.Profile): DevelopUgandaColorEngine.Profile {
        val warmth = trim(c, scope, profile.id, 0) * .003f
        return profile.copy(redGain = profile.redGain * (1f + warmth), blueGain = profile.blueGain * (1f - warmth),
            contrast = profile.contrast * (1f + trim(c, scope, profile.id, 1) * .008f),
            saturation = profile.saturation * (1f + trim(c, scope, profile.id, 2) * .014f))
    }
    private val engine get() = DevelopUgandaColorEngine
    fun favourites(c: Context): Set<String> = prefs(c).getStringSet("favourites", emptySet()).orEmpty().toSet()

    fun toggleFavourite(c: Context, id: String) {
        val updated = favourites(c).toMutableSet()
        if (!updated.add(id)) updated.remove(id)
        prefs(c).edit().putStringSet("favourites", updated).apply()
    }

    fun names(c: Context) = prefs(c).all.keys.filter { it.startsWith("look/") }.map { it.removePrefix("look/") }.sortedBy { it.lowercase(Locale.ROOT) }
    fun snapshot(c: Context, scope: String, hint: String): JSONObject {
        val selection = engine.resolve(c, scope, hint)
        val id = requireNotNull(selection.profile).id
        return JSONObject().put("profile", id).put("strength", selection.strength)
            .put("trim", JSONArray(trims.indices.map { trim(c, scope, id, it) }))
            .put("palette", JSONArray(DevelopUgandaColorTuner.load(c, scope, id).values.toList()))
            .put("mixer", JSONArray(DevelopUgandaEverydayColorMixer.load(c, scope, id).values.toList()))
    }
    fun save(c: Context, scope: String, hint: String, name: String) {
        prefs(c).edit().putString("look/$name", snapshot(c,scope,hint).toString()).apply()
    }
    fun load(c: Context, scope: String, name: String): Boolean {
        val json = prefs(c).getString("look/$name", null)?.let(::JSONObject) ?: return false
        return restore(c,scope,json)
    }
    fun restore(c: Context, scope: String, json: JSONObject): Boolean {
        val id = json.getString("profile")
        val index = engine.profiles.indexOfFirst { it.id == id }
        if (index < 0) return false
        engine.setSelectedMenuIndex(c, scope, index + 2)
        engine.setStrength(c, scope, json.getInt("strength"))
        val colors = json.getJSONArray("palette")
        val mixer = json.getJSONArray("mixer")
        trims.indices.forEach { setTrim(c, scope, id, it, json.getJSONArray("trim").getInt(it)) }
        repeat(colors.length()) { DevelopUgandaColorTuner.set(c, scope, id, it, colors.getInt(it)) }
        repeat(mixer.length()) { DevelopUgandaEverydayColorMixer.set(c, scope, id, it, mixer.getInt(it)) }
        return true
    }
    fun remove(c: Context, name: String) { prefs(c).edit().remove("look/$name").apply() }

    fun writeCube(out: Writer, cube: Array<Array<IntArray>>) {
        out.write("TITLE \"Develop Uganda LUT Studio\"\nLUT_3D_SIZE ${cube.size}\n")
        val unit = Array(256) { String.format(Locale.ROOT, "%.6f", it / 255.0) }
        for (b in cube.indices) for (g in cube.indices) for (r in cube.indices) {
            val rgb = cube[r][g][b]
            out.write("${unit[Color.red(rgb)]} ${unit[Color.green(rgb)]} ${unit[Color.blue(rgb)]}\n")
        }
    }
    fun render(original: Bitmap, cube: Array<Array<IntArray>>): Bitmap {
        val w = original.width
        val h = original.height
        val pixels = IntArray(w * h)
        original.getPixels(pixels, 0, w, 0, 0, w, h)
        val positions = FloatArray(256) { it * (cube.size - 1) / 255f }
        for (i in pixels.indices) {
            if (i % w == 0 && Thread.interrupted()) throw InterruptedException()
            val src = pixels[i]
            val x = positions[Color.red(src)]; val y = positions[Color.green(src)]; val z = positions[Color.blue(src)]
            val r = x.toInt(); val g = y.toInt(); val b = z.toInt()
            val rr = (r+1).coerceAtMost(cube.lastIndex); val gg = (g+1).coerceAtMost(cube.lastIndex); val bb = (b+1).coerceAtMost(cube.lastIndex)
            fun component(shift: Int): Int {
                fun channel(v: Int) = (v ushr shift and 255).toFloat()
                fun mix(a: Float, c: Float, t: Float) = a + (c-a)*t
                fun plane(k: Int) = mix(mix(channel(cube[r][g][k]), channel(cube[rr][g][k]), x-r),
                    mix(channel(cube[r][gg][k]), channel(cube[rr][gg][k]), x-r), y-g)
                return mix(plane(b), plane(bb), z-b).roundToInt()
            }
            pixels[i] = Color.argb(Color.alpha(src), component(16), component(8), component(0))
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }
}
