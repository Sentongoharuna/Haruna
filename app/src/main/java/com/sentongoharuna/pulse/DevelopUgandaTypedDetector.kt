package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.objectdetector.ObjectDetector
import java.util.Locale
import kotlin.math.roundToInt

internal class DevelopUgandaTypedDetector(private val context: Context) : AutoCloseable {
    data class Subject(val label: String, val bounds: Rect, val score: Float = 1f, val category: String = label,
                       val trackId:Int?=null)

    private val general = lazy { ObjectDetector.createFromOptions(
        context.applicationContext,
        ObjectDetector.ObjectDetectorOptions.builder()
            .setBaseOptions(BaseOptions.builder().setModelAssetPath("efficientdet_lite0.tflite").build())
            .setRunningMode(RunningMode.IMAGE)
            .setScoreThreshold(0.30f)
            .setMaxResults(20)
            .build(),
    ) }
    private val materials by lazy { ConstructionMaterials(context.assets.open("construction-materials.bin")) }

    private val participants = lazy { ParticipantFaces(context.applicationContext) }
    private val generic = lazy {
        com.google.mlkit.vision.objects.ObjectDetection.getClient(
            com.google.mlkit.vision.objects.defaults.ObjectDetectorOptions.Builder()
                .setDetectorMode(com.google.mlkit.vision.objects.defaults.ObjectDetectorOptions.SINGLE_IMAGE_MODE)
                .enableMultipleObjects().build()
        )
    }
    fun detect(bitmap: Bitmap, mode: String = "AUTO TYPE", exportIds: List<String>? = null): List<Subject> {
        if (mode == ParticipantRoster.MODE) return participants.value.detect(bitmap, exportIds)
        if (mode == "CONSTRUCTION") return detectMaterials(bitmap)
        if (mode == ObjectReferenceMemory.MODE) return detectReferences(bitmap, exportIds)
        return detectObjects(bitmap,WorkflowSetup.prefs(context).getBoolean("tools.precise.6",false))
    }

    private fun detectObjects(bitmap: Bitmap, precise:Boolean=false): List<Subject> {
        val image = BitmapImageBuilder(bitmap).build()
        try {
            val candidates45=general.value.detect(image).detections().mapNotNull { detection ->
                val category = detection.categories().firstOrNull() ?: return@mapNotNull null
                val label = category.categoryName()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val score = category.score().takeIf { it.isFinite() && it in 0f..1f } ?: return@mapNotNull null
                if(precise && score<.60f)return@mapNotNull null
                val bounds = Rect()
                detection.boundingBox().roundOut(bounds)
                if (!bounds.intersect(0, 0, bitmap.width, bitmap.height)) return@mapNotNull null
                Subject(label.uppercase(Locale.US), bounds, score)
            }
            if(!Studio41.on(context,Cam19.MAIN,92))return candidates45
            val cut=Studio41.value(context,Cam19.MAIN,92,55)/100f
            val keep=mutableListOf<Subject>()
            for(v in candidates45.sortedByDescending{it.score}){
                if(v.score<cut)continue
                if(keep.none{other->
                    val box=Rect(v.bounds)
                    fun area45(r:Rect)=r.width().toFloat()*r.height()
                    v.label==other.label && box.intersect(other.bounds) &&
                        area45(box)>.52f*(area45(v.bounds)+area45(other.bounds)-area45(box))
                })keep.add(v)
            }
            return keep
        } finally {
            image.close()
        }
    }

    fun scanCandidates(bitmap: Bitmap): List<Subject> {
        val inference = bitmap.copy(Bitmap.Config.ARGB_8888, false)
        val objects = try { detectObjects(inference) } finally { if (!inference.isRecycled) inference.recycle() }
        if (objects.isNotEmpty()) return objects
        return runCatching {
            val image = com.google.mlkit.vision.common.InputImage.fromBitmap(bitmap, 0)
            com.google.android.gms.tasks.Tasks.await(generic.value.process(image), 3, java.util.concurrent.TimeUnit.SECONDS)
                .mapNotNull { detection ->
                    val bounds = Rect(detection.boundingBox)
                    if (bounds.intersect(0, 0, bitmap.width, bitmap.height)) Subject("OBJECT", bounds) else null
                }
        }.getOrDefault(emptyList())
    }

    private fun detectReferences(bitmap: Bitmap, exportIds: List<String>?): List<Subject> {
        val objects = scanCandidates(bitmap)
        val items = runCatching { ObjectReferenceMemory.all(context) }.getOrDefault(emptyList())
        val namedPeople = runCatching {
            if (ParticipantRoster.all(context).none { exportIds == null || (it.export && it.id in exportIds) })
                emptyList()
            else participants.value.detect(bitmap, exportIds)
        }.getOrDefault(emptyList())
        val renamed = objects.map { subject ->
            if (subject.label == "PERSON") {
                val faces = namedPeople.filter { subject.bounds.contains(it.bounds.centerX(), it.bounds.centerY()) }
                faces.singleOrNull()?.let { subject.copy(label = it.label, score = minOf(subject.score, it.score)) } ?: subject
            } else if (items.none { it.category == subject.label }) {
                subject
            } else {
                runCatching {
                    ObjectReferenceMemory.match(subject.label, ObjectReferenceMemory.signature(bitmap, subject.bounds), items)
                }.getOrNull()?.let { subject.copy(label = "≈ " + it.name) } ?: subject
            }
        }
        return renamed + namedPeople.filter { face ->
            objects.none { it.label == "PERSON" && it.bounds.contains(face.bounds.centerX(), face.bounds.centerY()) }
        }
    }

    private fun detectMaterials(bitmap: Bitmap): List<Subject> {
        val width = bitmap.width
        val height = bitmap.height
        val scale = ConstructionMaterials.LONG_EDGE.toFloat() / maxOf(width, height)
        val small = Bitmap.createScaledBitmap(bitmap, maxOf(1, (width * scale).roundToInt()),
            maxOf(1, (height * scale).roundToInt()), true)
        try {
            val w = small.width
            val h = small.height
            val pixels = IntArray(w * h)
            small.getPixels(pixels, 0, w, 0, 0, w, h)
            return materials.detect(pixels, w, h).map { region ->
                val bounds = Rect(region.left * width / w, region.top * height / h,
                    region.right * width / w, region.bottom * height / h)
                Subject(if (region.type == 1) "TIMBER FORMWORK" else "REBAR CAGE", bounds, region.score)
            }
        } finally {
            if (small !== bitmap) small.recycle()
        }
    }

    override fun close() {
        if (participants.isInitialized()) participants.value.close()
        if (general.isInitialized()) general.value.close()
        if (generic.isInitialized()) generic.value.close()
    }

    companion object {
        private val people = setOf("PERSON")
        private val vehicles = setOf("BICYCLE", "CAR", "MOTORCYCLE", "BUS", "TRUCK", "TRAIN")
        private val animals = setOf("CAT", "DOG", "HORSE", "SHEEP", "COW", "ELEPHANT", "BEAR", "ZEBRA", "GIRAFFE")
        private val birds = setOf("BIRD")
        private val aircraft = setOf("AIRPLANE")

        fun isTypedMode(mode: String): Boolean = mode in setOf(
            "PERSON", "VEHICLE", "ACTION", "ANIMAL", "BIRD", "AIRCRAFT", "AUTO TYPE", "CONSTRUCTION", ParticipantRoster.MODE, ObjectReferenceMemory.MODE,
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
                "CONSTRUCTION" -> setOf("TIMBER FORMWORK", "REBAR CAGE")
                ParticipantRoster.MODE -> return detections.filter { it.label.startsWith("≈ ") && it.score >= minimumScore }
                "AUTO TYPE", ObjectReferenceMemory.MODE -> return detections.filter { it.score >= minimumScore }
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
