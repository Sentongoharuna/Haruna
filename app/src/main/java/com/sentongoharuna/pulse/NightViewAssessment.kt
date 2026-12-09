package com.sentongoharuna.pulse

/** One lens and one recent window of unfiltered viewfinder samples. */
internal class NightViewAssessment {
    data class Reading(val at: Long, val shadow: Float, val highlight: Float)

    data class Review(val readings: List<Reading>) {
        val nearBlack = readings.map { it.shadow }.average()
        val nearWhite = readings.map { it.highlight }.average()
        val durationMs = readings.last().at - readings.first().at

        fun guidance(exposureShare: Int?): String = when {
            nearBlack >= 40 && nearWhite >= 10 ->
                "Deep shadows and bright areas. Add fill light or change the angle."
            nearBlack >= 40 -> "Much of the frame is dark. Add light or adjust exposure."
            nearWhite >= 10 -> "Check bright areas for lost detail. Consider lowering exposure."
            exposureShare != null && exposureShare >= 75 ->
                "Exposure is long for this frame rate. Keep the camera steady and check subject motion."
            else -> "Check the original preview before recording."
        }
    }

    private val readings = ArrayDeque<Reading>()
    private var lens: String? = null
    private var acceptAfter = Long.MIN_VALUE
    private var latestAt = Long.MIN_VALUE

    fun reset(now: Long) {
        readings.clear()
        acceptAfter = now
        latestAt = Long.MIN_VALUE
    }

    fun update(lensKey: String?, reading: Reading?, now: Long) {
        if (lensKey != lens) {
            readings.clear()
            latestAt = Long.MIN_VALUE
            lens = lensKey
        }
        while (readings.firstOrNull()?.let { now - it.at > WINDOW_MS } == true) {
            readings.removeFirst()
        }
        if (lensKey == null || reading == null || reading.at <= latestAt ||
            reading.at <= acceptAfter || reading.at > now || now - reading.at > WINDOW_MS ||
            reading.shadow !in 0f..100f || reading.highlight !in 0f..100f
        ) return
        if (latestAt != Long.MIN_VALUE && reading.at - latestAt > MAX_SAMPLE_GAP_MS) {
            readings.clear()
        }
        readings.addLast(reading)
        latestAt = reading.at
    }

    fun liveReadings(): List<Reading> = readings.toList()

    fun review(now: Long): Review? {
        val first = readings.firstOrNull() ?: return null
        val last = readings.last()
        if (readings.size < 3 || last.at - first.at < 800L || now - last.at > MAX_SAMPLE_GAP_MS) {
            return null
        }
        return Review(liveReadings())
    }

    companion object {
        const val WINDOW_MS = 12000L
        const val MAX_SAMPLE_GAP_MS = 1800L
    }
}
