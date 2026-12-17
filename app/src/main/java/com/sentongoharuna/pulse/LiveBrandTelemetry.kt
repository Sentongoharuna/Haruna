package com.sentongoharuna.pulse

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import android.os.SystemClock
import com.sentongoharuna.pulse.DevelopUgandaBrandMetadataStore.Tag
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.roundToInt

/** LIVE has its own camera activity. Acquire only sensors for the enabled burn-in fields. */
internal class LiveBrandTelemetry(private val context: Context) : LocationListener, SensorEventListener {
    private val locations = context.getSystemService(LocationManager::class.java)
    private val sensors = context.getSystemService(SensorManager::class.java)
    private val geocoder = Executors.newSingleThreadExecutor()
    private val weather = WeatherRepository()
    private val rotation = FloatArray(9)
    private val angles = FloatArray(3)
    private var tags = emptySet<Tag>()
    private var fix: Location? = null
    private var bearing: Int? = null
    private var attitude: String? = null
    private var requestedPlace: Location? = null
    @Volatile private var place: Pair<Location, String>? = null
    private var placeRequestedAt = 0L
    private var weatherRequestedAt = 0L
    private var generation = 0

    @SuppressLint("MissingPermission")
    fun start(enabled: Set<Tag>, lastFix: Location?) {
        stop()
        tags = enabled
        if (Tag.COMPASS in tags || Tag.HORIZON in tags) {
            sensors?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)?.let {
                sensors?.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
            }
        }
        if (tags.any { it in LOCATION_FIELDS }) {
            lastFix?.let(::onLocationChanged)
            locations?.getProviders(true).orEmpty()
                .filter { it == LocationManager.GPS_PROVIDER || it == LocationManager.NETWORK_PROVIDER }
                .forEach { provider ->
                    runCatching { locations?.requestLocationUpdates(provider, 1_000L, 1f, this, Looper.getMainLooper()) }
                }
        }
    }

    fun stop() {
        generation++
        locations?.removeUpdates(this)
        sensors?.unregisterListener(this)
        tags = emptySet()
        fix = null
        bearing = null
        attitude = null
        requestedPlace = null
        place = null
        placeRequestedAt = 0L
        weatherRequestedAt = 0L
    }

    fun close() {
        stop()
        geocoder.shutdownNow()
        weather.close()
    }

    @Suppress("DEPRECATION")
    override fun onLocationChanged(location: Location) {
        if(location.latitude !in -90.0..90.0 || location.longitude !in -180.0..180.0 ||
            location.hasAccuracy() && (!location.accuracy.isFinite() || location.accuracy<0f))return
        val age = SystemClock.elapsedRealtimeNanos() - location.elapsedRealtimeNanos
        if (location.elapsedRealtimeNanos <= 0 || age !in 0..30_000_000_000L) return
        if(Studio41.on(context,Cam19.MAIN,93) && (!location.hasAccuracy() ||
            location.accuracy>Studio41.value(context,Cam19.MAIN,93,20).coerceAtLeast(1)))return
        if (fix?.elapsedRealtimeNanos?.let { location.elapsedRealtimeNanos < it } == true) return
        fix = location
        val now = SystemClock.elapsedRealtime()
        if (Tag.LOCATION in tags && (requestedPlace == null || now - placeRequestedAt >= 7_000L &&
                requestedPlace?.distanceTo(location)?.let { it >= 100f } == true)) {
            requestedPlace = location
            placeRequestedAt = now
            val current = generation
            geocoder.execute {
                val area = runCatching {
                    Geocoder(context.applicationContext).getFromLocation(location.latitude, location.longitude, 1)
                        ?.firstOrNull()?.let {
                            listOfNotNull(it.subLocality, it.locality, it.adminArea).distinct().joinToString(", ")
                        }?.takeIf(String::isNotBlank)
                }.getOrNull()
                android.os.Handler(Looper.getMainLooper()).post {
                    if (current == generation && area != null) place = location to area
                }
            }
        }
        if (Tag.WEATHER in tags && (weatherRequestedAt == 0L || now - weatherRequestedAt >= 60_000L)) {
            weatherRequestedAt = now
            weather.refresh(location.latitude, location.longitude)
        }
    }

    @Deprecated("Legacy LocationListener callback")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
    override fun onProviderEnabled(provider: String) = Unit
    override fun onProviderDisabled(provider: String) = Unit
    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    override fun onSensorChanged(event: SensorEvent) {
        SensorManager.getRotationMatrixFromVector(rotation, event.values)
        SensorManager.getOrientation(rotation, angles)
        bearing = (Math.toDegrees(angles[0].toDouble()).roundToInt() + 360) % 360
        attitude = "Roll ${Math.toDegrees(angles[2].toDouble()).roundToInt()}° · Pitch ${Math.toDegrees(angles[1].toDouble()).roundToInt()}°"
    }

    fun snapshot(): Map<Tag, String?> {
        val location = fix?.takeIf {
            SystemClock.elapsedRealtimeNanos() - it.elapsedRealtimeNanos in 0..30_000_000_000L
        }
        val wx = weather.latest
        return mapOf(
            Tag.LOCATION to place?.takeIf { location != null && it.first.distanceTo(location) < 150f }?.second,
            Tag.GPS_COORDS to location?.let { String.format(Locale.US, "GPS %.5f, %.5f", it.latitude, it.longitude) },
            Tag.GPS_ACCURACY to location?.takeIf { it.hasAccuracy() }?.let { "GPS accuracy ±${it.accuracy.roundToInt()} m · ${(SystemClock.elapsedRealtimeNanos()-it.elapsedRealtimeNanos)/1_000_000_000L}s old" },
            Tag.ALTITUDE to location?.takeIf { it.hasAltitude() }?.let { "Altitude ${it.altitude.roundToInt()} m" },
            Tag.SPEED_MOTION to location?.takeIf { it.hasSpeed() }?.let { "Speed ${(it.speed * 3.6f).roundToInt()} km/h" },
            Tag.COMPASS to bearing?.let { "Heading $it°" },
            Tag.HORIZON to attitude,
            Tag.WEATHER to wx.label()
        )
    }

    private companion object {
        val LOCATION_FIELDS = setOf(Tag.LOCATION, Tag.GPS_COORDS, Tag.GPS_ACCURACY, Tag.ALTITUDE, Tag.SPEED_MOTION, Tag.WEATHER)
    }
}
