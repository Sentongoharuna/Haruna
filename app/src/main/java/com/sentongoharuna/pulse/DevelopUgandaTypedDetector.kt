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
    data class Subject(val label: String, val bounds: Rect)

    private val detector = ObjectDetector.createFromOptions(
        context,
        ObjectDetector.ObjectDetectorOptions.builder()
            .setBaseOptions(BaseOptions.builder().setModelAssetPath("efficientdet_lite0.tflite").build())
            .setRunningMode(RunningMode.IMAGE)
            .setScoreThreshold(0.30f)
            .setMaxResults(20)
            .setCategoryAllowlist(listOf("person", "bicycle", "car", "motorcycle", "bus", "truck"))
            .build(),
    )

    fun detect(bitmap: Bitmap): List<Subject> {
        val image = BitmapImageBuilder(bitmap).build()
        try {
            return detector.detect(image).detections().mapNotNull { detection ->
                val label = detection.categories().firstOrNull()?.categoryName() ?: return@mapNotNull null
                val bounds = Rect()
                detection.boundingBox().roundOut(bounds)
                if (!bounds.intersect(0, 0, bitmap.width, bitmap.height)) return@mapNotNull null
                Subject(label.uppercase(Locale.US), bounds)
            }
        } finally {
            image.close()
        }
    }

    override fun close() = detector.close()

    companion object {
        fun follow(previous: Subject, candidates: List<Subject>): Subject? =
            candidates.asSequence()
                .filter { it.label == previous.label }
                .map { it to overlap(previous.bounds, it.bounds) }
                .filter { it.second >= 0.18f }
                .maxByOrNull { it.second }
                ?.first

        private fun overlap(a: Rect, b: Rect): Float {
            val intersectionWidth = (minOf(a.right, b.right) - maxOf(a.left, b.left)).coerceAtLeast(0)
            val intersectionHeight = (minOf(a.bottom, b.bottom) - maxOf(a.top, b.top)).coerceAtLeast(0)
            val intersection = intersectionWidth * intersectionHeight
            val union = a.width() * a.height() + b.width() * b.height() - intersection
            return if (union > 0) intersection.toFloat() / union else 0f
        }
    }
}
