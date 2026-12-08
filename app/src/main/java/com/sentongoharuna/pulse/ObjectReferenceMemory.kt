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
    val id: String, val category: String, val name: String, val signature: FloatArray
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
                val values = row.getJSONArray("signature")
                require(values.length() == GRID * GRID * CHANNELS)
                val vector = FloatArray(values.length()) { values.getDouble(it).toFloat().also { v -> require(v in 0f..1f) } }
                NamedObjectReference(row.getString("id"), row.getString("category"),
                    ParticipantRoster.displayName(row.getString("name")), vector)
            }
        }
        cached = data
        return data
    }

    private fun write(context: Context, next: List<NamedObjectReference>) {
        val array = JSONArray()
        next.forEach { item ->
            val vector = JSONArray()
            item.signature.forEach { vector.put(it.toDouble()) }
            array.put(JSONObject().put("id", item.id).put("category", item.category)
                .put("name", item.name).put("signature", vector))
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
        context: Context, category: String, name: String, signature: FloatArray, matchedId: String? = null
    ) {
        require(category != "PERSON" && category.isNotBlank())
        require(signature.size == GRID * GRID * CHANNELS && signature.all { it in 0f..1f })
        val entries = all(context)
        val id = matchedId?.takeIf { id -> entries.any { it.id == id && it.category == category } }
            ?: UUID.randomUUID().toString()
        val reference = NamedObjectReference(id, category, ParticipantRoster.displayName(name), signature.copyOf())
        write(context, entries.filterNot { it.id == id } + reference)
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

    fun match(category: String, query: FloatArray, entries: List<NamedObjectReference>): NamedObjectReference? {
        if (category == "PERSON" || query.size != GRID * GRID * CHANNELS) return null
        val matches = entries.asSequence().filter { it.category == category && it.signature.size == query.size }
            .map { item ->
                val distance = query.indices.sumOf { abs(query[it] - item.signature[it]).toDouble() } / query.size
                item to distance
            }.sortedBy { it.second }.take(2).toList()
        val best = matches.firstOrNull() ?: return null
        return best.first.takeIf { best.second <= .065 &&
            (matches.getOrNull(1)?.second ?: 1.0) - best.second >= .025 }
    }
}
