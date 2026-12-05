package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.objectdetector.ObjectDetector
import java.util.Locale

internal class DevelopUgandaTypedDetector(context: Context) : AutoCloseable {
    data class Subject(val label: String, val bounds: Rect, val score: Float = 1f)

    private val detector = ObjectDetector.createFromOptions(
        context,
        ObjectDetector.ObjectDetectorOptions.builder()
            .setBaseOptions(BaseOptions.builder().setModelAssetPath("efficientdet_lite0.tflite").build())
            .setRunningMode(RunningMode.IMAGE)
            .setScoreThreshold(0.30f)
            .setMaxResults(20)
            .setCategoryAllowlist(allTypedLabels.map { it.lowercase(Locale.US) })
            .build(),
    )

    fun detect(bitmap: Bitmap): List<Subject> {
        val image = BitmapImageBuilder(bitmap).build()
        try {
            return detector.detect(image).detections().mapNotNull { detection ->
                val category = detection.categories().firstOrNull() ?: return@mapNotNull null
                val label = category.categoryName()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val score = category.score().takeIf { it.isFinite() && it in 0f..1f } ?: return@mapNotNull null
                val bounds = Rect()
                detection.boundingBox().roundOut(bounds)
                if (!bounds.intersect(0, 0, bitmap.width, bitmap.height)) return@mapNotNull null
                Subject(label.uppercase(Locale.US), bounds, score)
            }
        } finally {
            image.close()
        }
    }

    override fun close() = detector.close()

    companion object {
        private val people = setOf("PERSON")
        private val vehicles = setOf("BICYCLE", "CAR", "MOTORCYCLE", "BUS", "TRUCK", "TRAIN")
        private val animals = setOf("CAT", "DOG", "HORSE", "SHEEP", "COW", "ELEPHANT", "BEAR", "ZEBRA", "GIRAFFE")
        private val birds = setOf("BIRD")
        private val aircraft = setOf("AIRPLANE")
        private val allTypedLabels = people + vehicles + animals + birds + aircraft

        fun isTypedMode(mode: String): Boolean = mode in setOf(
            "PERSON", "VEHICLE", "ACTION", "ANIMAL", "BIRD", "AIRCRAFT", "AUTO TYPE",
        )

        // Recognition owns native resources. A cold camera launch always opens
        // with live view available before the operator enables typed analysis.
        fun restoreAtCameraLaunch(savedMode: String?): String =
            savedMode?.takeUnless(::isTypedMode) ?: "OFF"

        fun subjectsFor(
            mode: String, detections: List<Subject>, minimumScore: Float = 0.30f,
        ): List<Subject> {
            val labels = when (mode) {
                "PERSON", "ACTION" -> people
                "VEHICLE" -> vehicles
                "ANIMAL" -> animals
                "BIRD" -> birds
                "AIRCRAFT" -> aircraft
                "AUTO TYPE" -> allTypedLabels
                else -> emptySet()
            }
            return detections.filter { it.label in labels && it.score >= minimumScore }
        }

        fun follow(previous: Subject, candidates: List<Subject>): Subject? =
            candidates.asSequence()
                .filter { it.label == previous.label }
                .map { it to overlap(previous.bounds, it.bounds) }
                .filter { it.second >= 0.18f }
                .maxByOrNull { it.second }
                ?.first

        fun followHeld(previous: Subject, candidates: List<Subject>): Subject? {
            val plausible = candidates.filter { it.label == previous.label && overlap(previous.bounds, it.bounds) >= 0.35f }
            return plausible.singleOrNull()
        }

        fun actionCandidate(
            previous: List<Subject>, current: List<Subject>, held: Subject?,
            width: Int, height: Int,
        ): Subject? {
            if (width <= 0 || height <= 0) return null
            val matches = previous.mapNotNull { before ->
                val after = follow(before, current) ?: return@mapNotNull null
                if (follow(after, previous) != before) return@mapNotNull null
                Triple(after,
                    (after.bounds.exactCenterX() - before.bounds.exactCenterX()) / width,
                    (after.bounds.exactCenterY() - before.bounds.exactCenterY()) / height)
            }
            if (matches.isEmpty()) return null
            val driftX = if (matches.size >= 3) matches.map { it.second }.sorted()[matches.size / 2] else 0f
            val driftY = if (matches.size >= 3) matches.map { it.third }.sorted()[matches.size / 2] else 0f
            val motion = matches.associate { (subject, x, y) ->
                subject to kotlin.math.hypot(x - driftX, y - driftY)
            }
            val strongest = motion.maxByOrNull { it.value } ?: return null
            val heldMotion = held?.let { motion[it] } ?: 0f
            return strongest.key.takeIf { it != held && strongest.value >= 0.022f &&
                strongest.value >= heldMotion + 0.015f }
        }

        private fun overlap(a: Rect, b: Rect): Float {
            val intersectionWidth = (minOf(a.right, b.right) - maxOf(a.left, b.left)).coerceAtLeast(0)
            val intersectionHeight = (minOf(a.bottom, b.bottom) - maxOf(a.top, b.top)).coerceAtLeast(0)
            val intersection = intersectionWidth * intersectionHeight
            val union = a.width() * a.height() + b.width() * b.height() - intersection
            return if (union > 0) intersection.toFloat() / union else 0f
        }
    }
}
