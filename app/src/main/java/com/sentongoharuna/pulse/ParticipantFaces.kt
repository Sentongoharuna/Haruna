package com.sentongoharuna.pulse

import ai.onnxruntime.*
import android.content.Context
import android.graphics.*
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.*
import java.nio.FloatBuffer
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.sqrt

internal class ParticipantFaces(private val context: Context) : AutoCloseable {
    data class Sample(val rect: Rect, val vector: FloatArray)
    private val locator = FaceDetection.getClient(FaceDetectorOptions.Builder()
        .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
        .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL).build())
    private val environment = OrtEnvironment.getEnvironment()
    private val model = lazy {
        OrtSession.SessionOptions().use { opts ->
            opts.setIntraOpNumThreads(2)
            opts.setInterOpNumThreads(1)
            environment.createSession(context.assets.open("participant-sface.onnx").use { it.readBytes() }, opts)
        }
    }

    /** Called by a worker on display-oriented pixels. Never reuses an identity after a cut. */
    fun samples(bitmap: Bitmap, region: Rect? = null): List<Sample> {
        val faces = Tasks.await(locator.process(InputImage.fromBitmap(bitmap, 0)), 8, TimeUnit.SECONDS)
        return faces.mapNotNull { face ->
            if (region != null && !region.contains(face.boundingBox.centerX(), face.boundingBox.centerY())) return@mapNotNull null
            if (face.boundingBox.width() < 42 || abs(face.headEulerAngleY) > 32 || abs(face.headEulerAngleX) > 25) return@mapNotNull null
            val points = intArrayOf(FaceLandmark.LEFT_EYE, FaceLandmark.RIGHT_EYE, FaceLandmark.NOSE_BASE,
                FaceLandmark.MOUTH_LEFT, FaceLandmark.MOUTH_RIGHT).map { face.getLandmark(it)?.position ?: return@mapNotNull null }
            val ordered = points.take(2).sortedBy { it.x } + points[2] + points.takeLast(2).sortedBy { it.x }
            val aligned = Bitmap.createBitmap(112,112,Bitmap.Config.ARGB_8888)
            try {
                Canvas(aligned).drawBitmap(bitmap, transform(ordered) ?: return@mapNotNull null, Paint(Paint.FILTER_BITMAP_FLAG))
                val rgb = IntArray(112*112)
                aligned.getPixels(rgb,0,112,0,0,112,112)
                val chw = FloatArray(3*rgb.size)
                for (i in rgb.indices) {
                    val p = rgb[i]
                    chw[i] = Color.red(p).toFloat(); chw[i+rgb.size] = Color.green(p).toFloat(); chw[i+2*rgb.size] = Color.blue(p).toFloat()
                }
                val engine = model.value
                val vector = OnnxTensor.createTensor(environment, FloatBuffer.wrap(chw), longArrayOf(1,3,112,112)).use { tensor ->
                    engine.run(mapOf(engine.inputNames.first() to tensor)).use { result ->
                        val output = result[0] as OnnxTensor
                        FloatArray(128).also { output.floatBuffer.get(it) }
                    }
                }
                val norm = sqrt(vector.sumOf { it.toDouble()*it }).toFloat()
                if (!norm.isFinite() || norm < .0001f) return@mapNotNull null
                for (i in vector.indices) vector[i] /= norm
                val rect = Rect(face.boundingBox)
                if (!rect.intersect(0,0,bitmap.width,bitmap.height)) return@mapNotNull null
                Sample(rect, vector)
            } finally { aligned.recycle() }
        }
    }
    private fun transform(points: List<PointF>): Matrix? {
        val dx = floatArrayOf(38.2946f,73.5318f,56.0252f,41.5493f,70.7299f)
        val dy = floatArrayOf(51.6963f,51.5014f,71.7366f,92.3655f,92.2041f)
        val cx = points.map { it.x }.average().toFloat(); val cy = points.map { it.y }.average().toFloat()
        val tx = dx.average().toFloat(); val ty = dy.average().toFloat()
        var dot = 0f; var cross = 0f; var norm = 0f
        for (i in points.indices) {
            val x = points[i].x-cx; val y = points[i].y-cy
            dot += x*(dx[i]-tx)+y*(dy[i]-ty); cross += x*(dy[i]-ty)-y*(dx[i]-tx); norm += x*x+y*y
        }
        if (norm < 1) return null
        val a = dot/norm; val b = cross/norm
        return Matrix().apply { setValues(floatArrayOf(a,-b,tx-a*cx+b*cy,b,a,ty-b*cx-a*cy,0f,0f,1f)) }
    }

    fun detect(bitmap: Bitmap, allowed: List<String>?): List<DevelopUgandaTypedDetector.Subject> {
        val all = ParticipantRoster.all(context)
        if (all.isEmpty()) return emptyList()
        return samples(bitmap).mapNotNull { sample ->
            // Compare the full roster before applying export permission so a withheld person cannot become a runner-up.
            val (match, score) = ParticipantRoster.match(sample.vector, all) ?: return@mapNotNull null
            if (allowed != null && (!match.export || match.id !in allowed)) return@mapNotNull null
            DevelopUgandaTypedDetector.Subject("≈ " + match.name, sample.rect, score, "PERSON")
        }
    }
    override fun close() { try { locator.close() } finally { if (model.isInitialized()) model.value.close() } }
}
