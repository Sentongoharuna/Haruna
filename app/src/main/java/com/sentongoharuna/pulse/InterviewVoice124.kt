package com.sentongoharuna.pulse

import kotlin.math.sqrt

/** Per-take clustering of Vosk x-vectors. Never persist the vectors or link voices across takes. */
internal class InterviewVoice124 {
    private val centers = mutableListOf<DoubleArray>()
    private fun normalized(v: DoubleArray): DoubleArray? {
        val length = sqrt(v.sumOf { it * it })
        if (length < 1e-8 || !length.isFinite()) return null
        return DoubleArray(v.size) { v[it] / length }
    }

    fun label(raw: DoubleArray, frames: Int): String {
        if (frames < 60 || raw.size != 128) return ""
        val v = normalized(raw) ?: return ""
        val ranked = centers.mapIndexed { i, center ->
            i to center.indices.sumOf { v[it] * center[it] }
        }.sortedByDescending { it.second }
        val best = ranked.firstOrNull()
        // Keep borderline or competing matches out of the reference set.
        if (best != null && best.second >= 0.55) {
            if (ranked.size > 1 && best.second - ranked[1].second < 0.07) return ""
            if (frames >= 150 && best.second >= 0.7) {
                val center = centers[best.first]
                centers[best.first] = normalized(DoubleArray(v.size) { 3 * center[it] + v[it] }) ?: center
            }
            return "Speaker ${best.first + 1}"
        }
        if (frames < 90 || centers.size >= 16 || (best != null && best.second > 0.42)) return ""
        centers.add(v)
        return "Speaker ${centers.size}"
    }
}

internal data class Subtitle124(val start: Long, val end: Long, val text: String, val speaker: String)

/** Project source word times onto the actual reel timeline. Never use prompts, notes or tags. */
internal fun subtitles124(clips: List<Cut121>, names: Boolean): List<Subtitle124> = buildList {
    var offset = 0L
    for (clip in clips) {
        val answer = clip.answer.trim().replace(Regex("\\s+"), " ")
        val who = if (names) clip.speaker.trim().replace(Regex("\\s+"), " ") else ""
        if (answer.isNotEmpty()) {
            val timed = clip.timing.isNotEmpty() && clip.timing.joinToString(" ") { it.text } == answer &&
                clip.timing.all { it.start < it.end && it.end > clip.start && it.start < clip.end } &&
                clip.timing.zipWithNext().all { (a,b) -> a.end <= b.start }
            // Edited text has no trustworthy word timestamps. Pace it over the selected excerpt.
            val tokens = if (timed) clip.timing else answer.split(" ").let { parts ->
                parts.mapIndexed { i, part ->
                    Word123(clip.start + i * clip.length / parts.size,
                        clip.start + (i+1) * clip.length / parts.size, part)
                }
            }
            var first = 0
            while (first < tokens.size) {
                var last = first
                var length = tokens[first].text.length
                while (last < tokens.lastIndex) {
                    val next = tokens[last+1]
                    if (length + next.text.length + 1 > 48 || next.end - tokens[first].start > 4200 ||
                        next.start - tokens[last].end > 600) break
                    length += next.text.length + 1
                    last++
                }
                val start = maxOf(clip.start, tokens[first].start)
                val end = minOf(clip.end, tokens.getOrNull(last+1)?.start ?: clip.end,
                    tokens[last].end + 180)
                if (end > start) add(Subtitle124(offset + start - clip.start, offset + end - clip.start,
                    tokens.subList(first,last+1).joinToString(" ") { it.text }, who))
                first = last + 1
            }
        }
        offset += clip.length
    }
}
