package com.sentongoharuna.pulse

import android.hardware.camera2.CameraCharacteristics as C
import android.hardware.camera2.CaptureRequest as R
import android.hardware.camera2.params.TonemapCurve
import android.os.Build
import androidx.camera.camera2.interop.CaptureRequestOptions
import kotlin.math.pow

/** Overrides for one lens. A null value leaves the existing capture profile in charge. */
internal class MainSensorControls {
    var mode: String? = null
    var iris: Float? = null
    var softwareShutter=false
    var ceiling: Int?=null
    var pattern="Camera"
    var lastMeterMs=0L
    val metersIso get() = mode=="Shutter priority" && softwareShutter
    var iso = 200
    var timeNs = 16_666_667L
    var angle: Int? = null
    var ev: Int? = null
    var aeLock: Boolean? = null
    var awb: Int? = null
    var wbLock: Boolean? = null
    var kelvin: Int? = null
    var tint = 0
    var nd: Float? = null
    var flicker: Int? = null
    var focus: Float? = null
    var meterSize = .15f
    var edge: Int? = null
    var noise: Int? = null
    var fringe: Int? = null
    var shading: Int? = null
    var distortion: Int? = null
    var optical: Int? = null
    var contrast = 0
    var shadows = 0
    var highs = 0
    var gamma = 100

    fun shutter(fps: Int): Long = angle?.let { (1e9 * it / (360.0 * fps.coerceAtLeast(1))).toLong() } ?: timeNs

    fun apply(b: CaptureRequestOptions.Builder, c: C, fps: Int, photo: Boolean) {
        val writable = c.availableCaptureRequestKeys.orEmpty()
        fun <T : Any> put(k: R.Key<T>, v: T?) { if (v != null && k in writable) b.setCaptureRequestOption(k, v) }
        if (mode != null) {
            put(R.CONTROL_AE_MODE, if (mode == "Manual" || metersIso) R.CONTROL_AE_MODE_OFF else R.CONTROL_AE_MODE_ON)
            if (mode == "Manual" || mode == "Shutter priority") {
                val range = c[C.SENSOR_INFO_EXPOSURE_TIME_RANGE]
                if(range!=null) {
                    val frame=1_000_000_000L / fps.coerceAtLeast(1)
                    val ns=range.clamp(if(photo) shutter(fps) else shutter(fps).coerceAtMost(frame))
                    put(R.SENSOR_EXPOSURE_TIME,ns)
                    if(mode=="Manual" || metersIso) put(R.SENSOR_FRAME_DURATION,c[C.SENSOR_INFO_MAX_FRAME_DURATION]?.let {minOf(it,maxOf(frame,ns))})
                }
            }
            if (mode == "Manual" || mode == "ISO priority" || metersIso) put(R.SENSOR_SENSITIVITY, c[C.SENSOR_INFO_SENSITIVITY_RANGE]?.clamp(if (metersIso) iso.coerceAtMost(ceiling ?: iso) else iso))
            if (Build.VERSION.SDK_INT >= 36 && !metersIso && (mode == "Shutter priority" || mode == "ISO priority")) {
                put(R.CONTROL_MODE, R.CONTROL_MODE_AUTO)
                put(R.CONTROL_AE_PRIORITY_MODE, if (mode == "ISO priority") R.CONTROL_AE_PRIORITY_MODE_SENSOR_SENSITIVITY_PRIORITY else R.CONTROL_AE_PRIORITY_MODE_SENSOR_EXPOSURE_TIME_PRIORITY)
            }
        }
        if (mode == "Aperture priority" || mode == "Manual") put(R.LENS_APERTURE, iris)
        // ExposureController owns the lock and EV options across all profiles.
        put(R.LENS_FILTER_DENSITY, nd)
        put(R.CONTROL_AE_ANTIBANDING_MODE, flicker)
        put(R.CONTROL_AWB_MODE, awb)
        if (Build.VERSION.SDK_INT >= 36 && kelvin != null) {
            put(R.CONTROL_AWB_MODE, R.CONTROL_AWB_MODE_OFF)
            put(R.COLOR_CORRECTION_MODE, R.COLOR_CORRECTION_MODE_CCT)
            put(R.COLOR_CORRECTION_COLOR_TEMPERATURE, kelvin)
            put(R.COLOR_CORRECTION_COLOR_TINT, tint)
        }
        if (focus != null) { put(R.CONTROL_AF_MODE, R.CONTROL_AF_MODE_OFF); put(R.LENS_FOCUS_DISTANCE, focus) }
        put(R.LENS_OPTICAL_STABILIZATION_MODE, optical)
        put(R.EDGE_MODE, edge); put(R.NOISE_REDUCTION_MODE, noise)
        put(R.COLOR_CORRECTION_ABERRATION_MODE, fringe); put(R.SHADING_MODE, shading)
        if (Build.VERSION.SDK_INT >= 28) put(R.DISTORTION_CORRECTION_MODE, distortion)
        if (contrast != 0 || shadows != 0 || highs != 0 || gamma != 100) {
            val points = tonePoints((c[C.TONEMAP_MAX_CURVE_POINTS] ?: 2).coerceIn(2, 32))
            put(R.TONEMAP_MODE, R.TONEMAP_MODE_CONTRAST_CURVE)
            put(R.TONEMAP_CURVE, TonemapCurve(points, points, points))
        }
    }

    fun tonePoints(n: Int): FloatArray {
        val points = FloatArray(n * 2)
        var previous = 0f
        for (i in 0 until n) {
            val x = i.toDouble() / (n - 1)
            val lift = shadows / 100.0 * (1-x).pow(3)
            val shoulder = highs / 100.0 * x.pow(3)
            val y = ((x.pow(100.0 / gamma) - .5) * (1 + contrast / 100.0) + .5 + lift + shoulder)
            points[2*i] = x.toFloat()
            previous = y.toFloat().coerceIn(previous, 1f)
            points[2*i+1] = previous
        }
        return points
    }
}
