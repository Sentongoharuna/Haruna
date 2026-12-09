package com.sentongoharuna.pulse

import kotlin.math.abs
import kotlin.math.sqrt

/** Positions and distances use the Field's own 8 × 6 sampling grid. */
internal class LightAreaTracker {
    data class Area(val x: Float, val y: Float, val mask: Long, val weight: Float) {
        fun zone(): String = LightField.zone(y.toInt().coerceIn(0, LightField.ROWS - 1) * LightField.COLS +
            x.toInt().coerceIn(0, LightField.COLS - 1))
    }
    enum class Phase(val label: String) {
        EVEN("Even light"), SINGLE("One bright area"), ACQUIRED("Pair acquired"),
        CLOSING("Approaching"), JOINED("One shared area"), OPENING("Separating"), STEADY("Two areas steady")
    }
    data class Reading(val first: Area?, val second: Area?, val phase: Phase, val series: Long) {
        val distance: Float? = if (first != null && second != null) distance(first, second) else null
    }
    private data class PairAt(val at: Long, val first: Area, val second: Area, val distance: Float)
    private val pairs = ArrayDeque<PairAt>()
    private var series = 0L
    private var joined = false

    fun clear() {
        pairs.clear()
        joined = false
        series++
    }

    fun measure(at: Long, values: List<Int>): Reading {
        val areas = components(values)
        val priorTime = pairs.lastOrNull()?.at
        if (priorTime != null && (at < priorTime || at - priorTime > 2800L)) clear()
        val last = pairs.lastOrNull()
        if (areas.size < 2) {
            val area = areas.firstOrNull()
            if (area != null && last != null && last.distance < 4.0f &&
                nearFootprint(area, last.first) && nearFootprint(area, last.second)) {
                joined = true
                return Reading(area, null, Phase.JOINED, series)
            }
            if (last != null) clear()
            return Reading(area, null, if (area == null) Phase.EVEN else Phase.SINGLE, series)
        }
        var first = areas[0]
        var second = areas[1]
        val reacquired = joined
        val earlier = last?.let { end ->
            pairs.minByOrNull { abs(end.at - it.at - 650L) }
        }
        fun error(candidate: Area, recent: Area, before: Area): Float {
            val ratio = if (last != null && earlier != null && last.at > earlier.at)
                ((at - last.at).toFloat() / (last.at - earlier.at)).coerceIn(0f, 3.5f) else 0f
            val dx = candidate.x - (recent.x + (recent.x - before.x) * ratio)
            val dy = candidate.y - (recent.y + (recent.y - before.y) * ratio)
            return dx * dx + dy * dy
        }
        if (last != null && earlier != null) {
            val keep = error(first, last.first, earlier.first) + error(second, last.second, earlier.second)
            val swap = error(second, last.first, earlier.first) + error(first, last.second, earlier.second)
            if (swap < keep) { val temp = first; first = second; second = temp }
            // A discontinuous scene change starts new trails.
            if (distance(first, last.first) > 3.8f || distance(second, last.second) > 3.8f) clear()
        }
        if (pairs.isEmpty() && first.x > second.x) { val temp = first; first = second; second = temp }
        val separation = distance(first, second)
        val prior = pairs.minByOrNull { abs(at - it.at - 800L) }
        val phase = when {
            prior == null -> Phase.ACQUIRED
            reacquired -> Phase.OPENING
            separation - prior.distance >= .30f -> Phase.OPENING
            prior.distance - separation >= .30f -> Phase.CLOSING
            else -> Phase.STEADY
        }
        joined = false
        pairs.addLast(PairAt(at, first, second, separation))
        while (pairs.size > 1 && at - pairs.first().at > 2000L) pairs.removeFirst()
        return Reading(first, second, phase, series)
    }

    private fun nearFootprint(area: Area, prior: Area): Boolean {
        for (i in 0 until LightField.SIZE) {
            if (area.mask and (1L shl i) != 0L) {
                val dx = i % LightField.COLS + .5f - prior.x
                val dy = i / LightField.COLS + .5f - prior.y
                if (dx * dx + dy * dy <= 2.25f) return true
            }
        }
        return false
    }

    private fun components(values: List<Int>): List<Area> {
        val floor = values.minOrNull() ?: return emptyList()
        val range = values.maxOrNull()!! - floor
        if (range < 14) return emptyList()
        val cutoff = floor + .53f * range
        val work = IntArray(LightField.SIZE)
        var seen = 0L
        val found = ArrayList<Area>()
        for (seed in values.indices) {
            if (values[seed] < cutoff || seen and (1L shl seed) != 0L) continue
            var head = 0
            var tail = 0
            var mask = 0L
            var mass = 0f
            var mx = 0f
            var my = 0f
            fun offer(i: Int) {
                val bit = 1L shl i
                if (values[i] >= cutoff && seen and bit == 0L) {
                    seen = seen or bit
                    work[tail++] = i
                }
            }
            offer(seed)
            while (head < tail) {
                val i = work[head++]
                mask = mask or (1L shl i)
                val weight = 1f + values[i] - cutoff
                mass += weight
                val col = i % LightField.COLS
                val row = i / LightField.COLS
                mx += weight * (col + .5f)
                my += weight * (row + .5f)
                if (col > 0) offer(i - 1)
                if (col + 1 < LightField.COLS) offer(i + 1)
                if (row > 0) offer(i - LightField.COLS)
                if (row + 1 < LightField.ROWS) offer(i + LightField.COLS)
            }
            found.add(Area(mx / mass, my / mass, mask, mass))
        }
        return found.sortedByDescending { it.weight }.take(2)
    }

    companion object {
        private fun distance(a: Area, b: Area): Float {
            val dx = a.x - b.x
            val dy = a.y - b.y
            return sqrt(dx * dx + dy * dy)
        }
    }
}
