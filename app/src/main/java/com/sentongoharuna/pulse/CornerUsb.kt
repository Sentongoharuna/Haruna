package com.sentongoharuna.pulse

import android.hardware.usb.*
import android.os.SystemClock
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicBoolean

/** Packet layout from the consumer-nlos VL53L8CH firmware. */
internal class CornerRows {
    private val line = StringBuilder()
    private var overflow = false
    private var reading = false
    private val rows = arrayOfNulls<IntArray>(16)
    private val distances = IntArray(16)
    var ready = false
        private set

    fun reset() {
        ready = false
        reading = false
        overflow = false
        line.setLength(0)
        rows.fill(null)
    }

    fun bytes(data: ByteArray, size: Int, onFrame: (IntArray, Array<IntArray>) -> Unit) {
        for (i in 0 until size) {
            val c = (data[i].toInt() and 255).toChar()
            if (c == '\n') {
                if (!overflow) parse(line.toString().trim(), onFrame) else reading = false
                line.setLength(0)
                overflow = false
            } else if (line.length < 1100) line.append(c) else overflow = true
        }
    }

    private fun parse(value: String, emit: (IntArray, Array<IntArray>) -> Unit) {
        if (value.startsWith("Error", ignoreCase = true)) error("Sensor firmware reported a configuration error.")
        if (value == "Sensor configuration applied and ranging started.") { ready = true; return }
        if (!ready) return
        if (value == "D") { rows.fill(null); reading = true; return }
        if (!reading) return
        val fields = value.split(' ').filter { it.isNotEmpty() }
        if (fields.size != 51) { reading = false; return }
        val numbers = IntArray(51)
        for (i in fields.indices) {
            val n = fields[i].toIntOrNull()
            if (n == null) { reading = false; return }
            numbers[i] = n
        }
        val zone = numbers[0]
        if (zone !in rows.indices || rows[zone] != null) { reading = false; return }
        distances[zone] = numbers[2]
        rows[zone] = numbers.copyOfRange(3, 51)
        if (rows.all { it != null }) {
            reading = false
            emit(distances.copyOf(), Array(16) { rows[it]!! })
        }
    }
}

internal object CornerUsb {
    fun ports(device: UsbDevice): Pair<UsbInterface, UsbInterface>? {
        if (device.vendorId != 0x0483 || device.productId !in setOf(0x374b,0x3752)) return null
        val interfaces = (0 until device.interfaceCount).map(device::getInterface)
        val control = interfaces.firstOrNull { it.interfaceClass == UsbConstants.USB_CLASS_COMM && it.interfaceSubclass == 2 } ?: return null
        val data = interfaces.firstOrNull { it.interfaceClass == UsbConstants.USB_CLASS_CDC_DATA && it.id == control.id + 1 } ?: return null
        return control to data
    }

    fun configuration(start: Int): ByteArray {
        val packet = ByteBuffer.allocate(26).order(ByteOrder.LITTLE_ENDIAN)
        for (value in listOf(16, 1, 30, 10, start, 48, 1, 0, 0, 1, 1, 4, 4)) packet.putShort(value.toShort())
        return packet.array()
    }

    fun stream(manager: UsbManager, device: UsbDevice, active: AtomicBoolean, changeWindow: AtomicBoolean,
               wallReady: () -> Unit, frame: (Int, IntArray, Array<IntArray>) -> Unit) {
        val (control, data) = requireNotNull(ports(device))
        val connection = manager.openDevice(device) ?: error("Cannot open the board. Check USB permission.")
        try {
            check(connection.claimInterface(control,true) && connection.claimInterface(data,true)) { "The USB serial port is busy." }
            val endpoints = (0 until data.endpointCount).map(data::getEndpoint).filter { it.type == UsbConstants.USB_ENDPOINT_XFER_BULK }
            val input = endpoints.first { it.direction == UsbConstants.USB_DIR_IN }
            val output = endpoints.first { it.direction == UsbConstants.USB_DIR_OUT }
            val coding = ByteBuffer.allocate(7).order(ByteOrder.LITTLE_ENDIAN).putInt(2250000).put(0).put(0).put(8).array()
            check(connection.controlTransfer(0x21, 0x20, 0, control.id, coding, 7, 1000) == 7) { "Board declined the 2250000 baud serial setting." }
            check(connection.controlTransfer(0x21, 0x22, 3, control.id, null, 0, 1000) >= 0) { "Unable to open ST-LINK serial." }
            val bytes = ByteArray(8192)
            // Clear previously buffered serial output before requesting a new timing window.
            val drainUntil=SystemClock.elapsedRealtime()+200
            while(active.get() && SystemClock.elapsedRealtime()<drainUntil &&
                connection.bulkTransfer(input,bytes,bytes.size,20)>0) { /* discard */ }
            val reader = CornerRows()
            var start = 1
            var configure = true
            var lastComplete = SystemClock.elapsedRealtime()
            var lastDisplay = 0L
            while (active.get()) {
                if (changeWindow.getAndSet(false)) { start = 30; configure = true }
                if (configure) {
                    reader.reset()
                    val packet = configuration(start)
                    check(connection.bulkTransfer(output,packet,packet.size,1000) == packet.size) { "USB setup write failed." }
                    configure = false
                    lastComplete = SystemClock.elapsedRealtime()
                }
                val n = connection.bulkTransfer(input,bytes,bytes.size,180)
                val wasReady = reader.ready
                if (n > 0) reader.bytes(bytes,n) { d,h ->
                    lastComplete = SystemClock.elapsedRealtime()
                    if (lastComplete-lastDisplay >= 66) { lastDisplay=lastComplete; frame(start,d,h) }
                }
                if (!wasReady && reader.ready && start == 1) wallReady()
                check(SystemClock.elapsedRealtime()-lastComplete < 6500) { "No complete sensor frames. Check the cable, board power and consumer-nlos firmware." }
            }
        } finally {
            connection.releaseInterface(data)
            connection.releaseInterface(control)
            connection.close()
        }
    }
}
