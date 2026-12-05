package com.sentongoharuna.pulse

import android.graphics.Bitmap
import android.graphics.Rect
import kotlin.math.abs

/** Tracks an unnamed detail from its original luminance pattern on the analysis worker. */
internal class PreviewDetailTracker {
    private var epoch = -1
    private var samples: IntArray? = null
    private var cx = 0
    private var cy = 0
    private var stride = 1
    private var width = 0
    private var height = 0

    fun update(frame: Bitmap, generation: Int, x: Float?, y: Float?, named: List<DevelopUgandaTypedDetector.Subject>): DevelopUgandaTypedDetector.Subject? {
        if (epoch != generation || width != frame.width || height != frame.height) {
            epoch = generation
            width = frame.width
            height = frame.height
            samples = null
            if (x == null || y == null) return null
            cx = (x * width).toInt()
            cy = (y * height).toInt()
            if (named.any { it.bounds.contains(cx, cy) }) return null
            stride = (minOf(width, height) / 100).coerceIn(1, 5)
            if (!inside(cx, cy)) return null
            val patch = IntArray(49) { sample(frame, cx, cy, it) }
            if (patch.max() - patch.min() < 24) return null
            samples = patch
        }
        val reference = samples ?: return null
        // Bulk-copy only the bounded search window to avoid thousands of JNI calls per frame.
        val left = maxOf(0, cx - 7 * stride)
        val top = maxOf(0, cy - 7 * stride)
        val w = minOf(width, cx + 7 * stride + 1) - left
        val h = minOf(height, cy + 7 * stride + 1) - top
        val pixels = IntArray(w * h)
        frame.getPixels(pixels, 0, w, left, top, w, h)
        var best = Int.MAX_VALUE
        var bestX = cx
        var bestY = cy
        // Prefer the prior position when repeated textures give equal scores.
        for (radius in 0..4) {
            for (dy in -radius..radius) for (dx in -radius..radius) {
                if (maxOf(abs(dx), abs(dy)) != radius) continue
                val tx = cx + dx * stride
                val ty = cy + dy * stride
                if (!inside(tx, ty)) continue
                var error = 0
                for (i in reference.indices) {
                    val px = tx - left + (i % 7 - 3) * stride
                    val py = ty - top + (i / 7 - 3) * stride
                    error += abs(luminance(pixels[py * w + px]) - reference[i])
                    if (error >= best) break
                }
                if (error < best) {
                    best = error
                    bestX = tx
                    bestY = ty
                }
            }
        }
        if (best > 49 * 18) return null
        cx = bestX
        cy = bestY
        val r = 3 * stride
        return DevelopUgandaTypedDetector.Subject("VISUAL DETAIL", Rect(cx-r, cy-r, cx+r+1, cy+r+1))
    }

    private fun inside(x: Int, y: Int): Boolean {
        val r = 3 * stride
        return x in r until width-r && y in r until height-r
    }

    private fun sample(frame: Bitmap, x: Int, y: Int, i: Int): Int {
        val pixel = frame.getPixel(x + (i % 7 - 3) * stride, y + (i / 7 - 3) * stride)
        return luminance(pixel)
    }

    private fun luminance(pixel: Int): Int {
        return (77 * (pixel ushr 16 and 255) + 150 * (pixel ushr 8 and 255) + 29 * (pixel and 255)) ushr 8
    }
}
