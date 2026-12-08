package com.sentongoharuna.pulse

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.os.StatFs
import java.util.Locale

internal data class CameraHealthReadout(
    val battery: Int?,
    val charging: Boolean,
    val freeGb: Double?,
    val thermal: String,
    val input: String
) {
    fun display(): String {
        val power = battery?.let { "$it%" } ?: "Unavailable"
        val storage = freeGb?.let { String.format(Locale.US, "%.1f GB", it) } ?: "Unavailable"
        return "Battery $power${if (charging) " · charging" else ""}  |  Free $storage\nThermal $thermal  |  Input $input"
    }

    companion object {
        fun read(context: Context): CameraHealthReadout {
            val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val percentage = if (scale > 0 && level in 0..scale) level * 100 / scale else null
            val charging = battery?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)?.let { it != 0 } ?: false
            val storage = runCatching { StatFs(context.filesDir.path).availableBytes / 1_073_741_824.0 }.getOrNull()
            val thermal = if (Build.VERSION.SDK_INT < 29) "Unavailable" else when (
                context.getSystemService(PowerManager::class.java)?.currentThermalStatus
            ) {
                PowerManager.THERMAL_STATUS_NONE -> "Normal"
                PowerManager.THERMAL_STATUS_LIGHT -> "Light"
                PowerManager.THERMAL_STATUS_MODERATE -> "Moderate"
                PowerManager.THERMAL_STATUS_SEVERE -> "Severe"
                PowerManager.THERMAL_STATUS_CRITICAL -> "Critical"
                PowerManager.THERMAL_STATUS_EMERGENCY, PowerManager.THERMAL_STATUS_SHUTDOWN -> "Emergency"
                else -> "Unavailable"
            }
            val devices = context.getSystemService(AudioManager::class.java)
                ?.getDevices(AudioManager.GET_DEVICES_INPUTS).orEmpty()
            val input = when {
                devices.any { it.type != AudioDeviceInfo.TYPE_BUILTIN_MIC && it.isSource } -> "External available"
                devices.any { it.type == AudioDeviceInfo.TYPE_BUILTIN_MIC } -> "Built-in available"
                else -> "Unavailable"
            }
            return CameraHealthReadout(percentage, charging, storage, thermal, input)
        }
    }
}
