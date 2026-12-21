package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.RectF
import android.net.Uri
import android.util.AtomicFile
import com.sentongoharuna.pulse.DevelopUgandaBrandMetadataStore.Tag
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.FutureTask

data class InterviewTakeMarker(val elapsedMs: Long)

internal data class TakeReplayData(
    val takeId: String,
    val mode: String,
    val recognition: List<RecognitionCue>,
    val telemetry: List<BrandTelemetryCue>,
    val speaker: String = "",
    val markers: List<InterviewTakeMarker> = emptyList(),
    val edits: List<ReplayLabelEdit> = emptyList()
)

internal data class ReplayDecision(val ms: Long, val label: String)

internal fun TakeReplayData.decisions(): List<ReplayDecision> {
    val events = mutableListOf<ReplayDecision>()
    var lastMode: String? = null
    for (cue in recognition) {
        if (cue.mode != lastMode && (lastMode != null || cue.mode != "OFF")) {
            events.add(ReplayDecision(cue.startUs / 1000, "Recognition · ${cue.mode}"))
        }
        lastMode = cue.mode
    }
    var previous: String? = null
    for (cue in telemetry) {
        val reading = cue.fields[Tag.ACTION] ?: continue
        val confidence = reading.substringAfterLast(" · ")
        val key = if (confidence.endsWith("%") && confidence.dropLast(1).toIntOrNull() != null)
            reading.substringBeforeLast(" · ") else reading
        if (key != previous && (previous != null || !key.endsWith(" · Off"))) {
            events.add(ReplayDecision(cue.elapsedMs, reading))
        }
        previous = key
    }
    return events.sortedBy { it.ms }
}

data class ReplayLabelEdit(val atUs: Long, val category: String, val bounds: RectF, val name: String) {
    companion object {
        const val WINDOW_US = 500_000L
    }
}

internal object TakeReplayArchive {
    private val pending = ConcurrentHashMap<Uri, FutureTask<Unit>>()

    fun capture(context: Context, uri: Uri, data: TakeReplayData) {
        val app = context.applicationContext
        val task = FutureTask<Unit> { write(app, uri, data) }
        if (pending.putIfAbsent(uri, task) != null) return
        Thread({
            try {
                task.run()
                runCatching { task.get() }
                    .onFailure { android.util.Log.w("DU_TAKE_REPLAY", "Could not save take details", it) }
            } finally { pending.remove(uri, task) }
        }, "write-take-details").start()
    }

    private fun file(context: Context, uri: Uri): AtomicFile {
        val name = MessageDigest.getInstance("SHA-256").digest(uri.toString().toByteArray())
            .joinToString("") { String.format(java.util.Locale.US, "%02x", it) }
        return AtomicFile(File(context.filesDir, "take_replay/$name.json"))
    }

    fun read(context: Context, uri: Uri): TakeReplayData? = runCatching {
        pending[uri]?.get()
        val body = JSONObject(file(context, uri).readFully().decodeToString())
        TakeReplayData(body.getString("id"), body.getString("mode"),
            body.getJSONArray("recognition").mapValues { row ->
                val cue = row as JSONObject
                RecognitionCue(cue.getLong("at"), cue.getString("mode"), cue.getDouble("score").toFloat(),
                    cue.getJSONArray("people").mapValues { it as String },cue.optString("line","VERTICAL"),
                    cue.optString("session","GENERAL"))
            },
            body.getJSONArray("telemetry").mapValues { row ->
                val cue = row as JSONObject
                val fields = cue.getJSONObject("fields")
                BrandTelemetryCue(cue.getLong("at"), Tag.entries.filter { fields.has(it.key) }
                    .associateWith { if (fields.isNull(it.key)) null else fields.getString(it.key) })
            },
            body.optString("speaker"),
            (body.optJSONArray("markers") ?: JSONArray()).mapValues { InterviewTakeMarker((it as Number).toLong()) },
            (body.optJSONArray("edits") ?: JSONArray()).mapValues { row ->
                val edit = row as JSONObject
                ReplayLabelEdit(edit.getLong("at"), edit.getString("category"),
                    RectF(edit.getDouble("left").toFloat(), edit.getDouble("top").toFloat(),
                        edit.getDouble("right").toFloat(), edit.getDouble("bottom").toFloat()), edit.getString("name"))
            })
    }.getOrNull()

    fun save(context: Context, uri: Uri, data: TakeReplayData) {
        pending[uri]?.get()
        write(context, uri, data)
    }

    private fun write(context: Context, uri: Uri, data: TakeReplayData) {
        val recognition = JSONArray(data.recognition.map { cue ->
            JSONObject().put("at", cue.startUs).put("mode", cue.mode).put("score", cue.minimumScore.toDouble())
                .put("people", JSONArray(cue.people)).put("line",cue.countingLine).put("session",cue.session)
        })
        val telemetry = JSONArray(data.telemetry.map { cue ->
            val fields = JSONObject()
            cue.fields.forEach { (tag, value) -> fields.put(tag.key, value ?: JSONObject.NULL) }
            JSONObject().put("at", cue.elapsedMs).put("fields", fields)
        })
        val edits = JSONArray(data.edits.map { edit ->
            JSONObject().put("at", edit.atUs).put("category", edit.category).put("name", edit.name)
                .put("left", edit.bounds.left.toDouble()).put("top", edit.bounds.top.toDouble())
                .put("right", edit.bounds.right.toDouble()).put("bottom", edit.bounds.bottom.toDouble())
        })
        val body = JSONObject().put("id", data.takeId).put("mode", data.mode)
            .put("recognition", recognition).put("telemetry", telemetry).put("speaker", data.speaker)
            .put("markers", JSONArray(data.markers.map { it.elapsedMs })).put("edits", edits)
        val archive = file(context, uri)
        val stream = archive.startWrite()
        try {
            stream.write(body.toString().encodeToByteArray())
            archive.finishWrite(stream)
        } catch (error: Exception) {
            archive.failWrite(stream)
            throw error
        }
    }

    private fun <T> JSONArray.mapValues(transform: (Any) -> T) = List(length()) { transform(get(it)) }
}

internal fun List<RecognitionCue>.cueAt(us: Long): RecognitionCue? {
    val index = binarySearchBy(us) { it.startUs }
    return getOrNull(if (index >= 0) index else -index - 2)?.takeUnless { it.mode == "OFF" }
}

internal fun List<DevelopUgandaTypedDetector.Subject>.withReplayEdits(
    edits: List<ReplayLabelEdit>, us: Long, width: Int, height: Int
): List<DevelopUgandaTypedDetector.Subject> {
    if (edits.isEmpty()) return this
    val updates = mutableMapOf<Int, Pair<Long, String>>()
    edits.forEach { edit ->
        val distance = kotlin.math.abs(us - edit.atUs)
        if (distance > ReplayLabelEdit.WINDOW_US) return@forEach
        val anchor = edit.bounds.toPixelRect(width, height)
        val candidates = filter { it.category == edit.category }.map { it.copy(label = it.category) }
        val match = DevelopUgandaTypedDetector.followHeld(
            DevelopUgandaTypedDetector.Subject(edit.category, anchor), candidates
        ) ?: return@forEach
        val index = indexOfFirst { it.category == match.category && it.bounds == match.bounds }
        if ((updates[index]?.first ?: Long.MAX_VALUE) >= distance) updates[index] = distance to edit.name
    }
    return mapIndexed { index, item -> updates[index]?.second?.let { item.copy(label = it) } ?: item }
}
