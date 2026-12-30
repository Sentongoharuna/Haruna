package com.sentongoharuna.pulse

import android.app.Activity
import android.os.Build
import android.os.PowerManager
import java.lang.ref.WeakReference

/**
 * The system may retain the Binder callback after unregistration. Use the
 * application service and an unbound method reference, so neither the manager
 * nor a pending temperature notification owns a closed camera window.
 * Registration and delivery run on the main thread.
 */
internal class CameraHeat1075<T : Activity>(owner: T, private val deliver: (T, Int) -> Unit) {
    private val target = WeakReference(owner)
    private var service: PowerManager? = null
    private var listener: PowerManager.OnThermalStatusChangedListener? = null

    private fun manager(): PowerManager? {
        service?.let { return it }
        val app = target.get()?.applicationContext ?: return null
        return app.getSystemService(PowerManager::class.java).also { service = it }
    }

    fun read(previous: Int): Int {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return previous
        return try {
            manager()?.currentThermalStatus ?: previous
        } catch (_: RuntimeException) {
            previous
        }
    }

    fun start() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || listener != null) return
        val callback = object : PowerManager.OnThermalStatusChangedListener {
            override fun onThermalStatusChanged(status: Int) {
                if (listener !== this) return
                val activity = target.get() ?: return
                if (!activity.isDestroyed) deliver(activity, status)
            }
        }
        try {
            val power = manager() ?: return
            power.addThermalStatusListener(callback)
            listener = callback
        } catch (_: RuntimeException) {
            // Temperature telemetry is optional on devices with limited services.
        }
    }

    fun stop() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        val callback = listener ?: return
        listener = null
        try {
            service?.removeThermalStatusListener(callback)
        } catch (_: RuntimeException) {
            // Ignore late callbacks even if the system service has gone away.
        }
    }
}
