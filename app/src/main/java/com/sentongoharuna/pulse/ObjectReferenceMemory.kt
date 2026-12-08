package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Rect
import android.util.AtomicFile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import kotlin.math.abs

internal data class NamedObjectReference(
    val id: String, val category: String, val name: String, val views: List<FloatArray>
)

/** Local visual references are constrained to one detector class and rejected when two references are close. */
internal object ObjectReferenceMemory {
    const val MODE = "REFERENCE"
    private const val GRID = 5
    private const val CHANNELS = 4
    private var cached: List<NamedObjectReference>? = null

    private fun file(context: Context) = AtomicFile(File(context.noBackupFilesDir, "object-references.v1.json"))

    @Synchronized fun all(context: Context): List<NamedObjectReference> {
        cached?.let { return it }
        val store = file(context)
        val data = if (!store.baseFile.exists() && !File(store.baseFile.path + ".bak").exists()) emptyList() else {
            val array = JSONArray(String(store.readFully(), Charsets.UTF_8))
            List(array.length()) { index ->
                val row = array.getJSONObject(index)
                val views = row.optJSONArray("views") ?: JSONArray().put(row.getJSONArray("signature"))
                require(views.length() > 0)
                val vectors = List(views.length()) { viewIndex ->
                    val values = views.getJSONArray(viewIndex)
                    require(values.length() == GRID * GRID * CHANNELS)
                    FloatArray(values.length()) { values.getDouble(it).toFloat().also { v -> require(v in 0f..1f) } }
                }
                NamedObjectReference(row.getString("id"), row.getString("category"),
                    ParticipantRoster.displayName(row.getString("name")), vectors)
            }
        }
        cached = data
        return data
    }

    private fun write(context: Context, next: List<NamedObjectReference>) {
        val array = JSONArray()
        next.forEach { item ->
            val views = JSONArray().apply {
                item.views.forEach { signature ->
                    put(JSONArray().apply { signature.forEach { put(it.toDouble()) } })
                }
            }
            array.put(JSONObject().put("id", item.id).put("category", item.category)
                .put("name", item.name).put("views", views))
        }
        val store = file(context)
        val stream = store.startWrite()
        try {
            stream.write(array.toString().toByteArray(Charsets.UTF_8))
            store.finishWrite(stream)
        } catch (error: Exception) {
            store.failWrite(stream)
            throw error
        }
        cached = next
    }

    @Synchronized fun save(
        context: Context, category: String, name: String, signature: FloatArray
    ) {
        require(category != "PERSON" && category.isNotBlank())
        require(signature.size == GRID * GRID * CHANNELS && signature.all { it in 0f..1f })
        val entries = all(context)
        val reference = NamedObjectReference(UUID.randomUUID().toString(), category,
            ParticipantRoster.displayName(name), listOf(signature.copyOf()))
        write(context, entries + reference)
    }

    @Synchronized fun addView(context: Context, id: String, category: String, signature: FloatArray): Boolean {
        require(signature.size == GRID * GRID * CHANNELS && signature.all { it in 0f..1f })
        val entries = all(context)
        val item = requireNotNull(entries.find { it.id == id && it.category == category })
        if (item.views.any { distance(it, signature) < .006 }) return false
        write(context, entries.map { if (it.id == id) it.copy(views = it.views + signature.copyOf()) else it })
        return true
    }

    @Synchronized fun rename(context: Context, id: String, name: String) {
        val valid = ParticipantRoster.displayName(name)
        write(context, all(context).map { if (it.id == id) it.copy(name = valid) else it })
    }

    @Synchronized fun remove(context: Context, id: String) =
        write(context, all(context).filterNot { it.id == id })

    fun signature(bitmap: Bitmap, region: Rect): FloatArray {
        val area = Rect(region)
        require(area.intersect(0, 0, bitmap.width, bitmap.height) && area.width() >= 5 && area.height() >= 5)
        val signature = FloatArray(GRID * GRID * CHANNELS)
        val size = GRID * 3
        for (y in 0 until size) for (x in 0 until size) {
            val px = bitmap.getPixel(area.left + (x * 2 + 1) * area.width() / (size * 2),
                area.top + (y * 2 + 1) * area.height() / (size * 2))
            val r = Color.red(px) / 255f
            val g = Color.green(px) / 255f
            val b = Color.blue(px) / 255f
            val sum = (r + g + b).coerceAtLeast(.01f)
            val offset = ((y / 3) * GRID + x / 3) * CHANNELS
            signature[offset] += r / sum / 9f
            signature[offset + 1] += g / sum / 9f
            signature[offset + 2] += b / sum / 9f
            signature[offset + 3] += (.2126f * r + .7152f * g + .0722f * b) / 9f
        }
        for (i in signature.indices) signature[i] = signature[i].coerceIn(0f, 1f)
        return signature
    }

    private fun distance(a: FloatArray, b: FloatArray): Double =
        a.indices.sumOf { abs(a[it] - b[it]).toDouble() } / a.size

    fun match(category: String, query: FloatArray, entries: List<NamedObjectReference>): NamedObjectReference? {
        if (category == "PERSON" || query.size != GRID * GRID * CHANNELS) return null
        val matches = entries.asSequence().filter { it.category == category }
            .mapNotNull { item ->
                val nearest = item.views.asSequence().filter { it.size == query.size }
                    .minOfOrNull { distance(query, it) }
                nearest?.let { item to it }
            }.sortedBy { it.second }.take(2).toList()
        val best = matches.firstOrNull() ?: return null
        return best.first.takeIf { best.second <= .065 &&
            (matches.getOrNull(1)?.second ?: 1.0) - best.second >= .025 }
    }
}
