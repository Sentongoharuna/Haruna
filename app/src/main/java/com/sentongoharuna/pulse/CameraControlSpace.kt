package com.sentongoharuna.pulse

import android.graphics.Rect
import android.view.View

/** All rectangles use the viewfinder host's coordinates, even for controls in the decor. */
internal object CameraControlSpace {
    val fixedControls = listOf("lens63_row","cam62_AF","cam62_LUT","cam62_Mode","cam62_Monitor","cam62_Q","status57_handle","f12_status_strip", "camera_mode_settings", "v287_main_q_button",
        "develop_uganda_v235_live_grade_panel", "main_aperture_picker", "main_aperture_value",
        "main_zoom_value", "main_ev_scale", "main_ev_value", "main_ev_highlight_protect",
        "main_ev_record_format", "studio_clear_controls", "night_video_reading")

    fun rect(host: View, view: View?): Rect? {
        if (view == null || !view.isShown || view.width == 0 || view.height == 0) return null
        val visible = Rect()
        if (!view.getGlobalVisibleRect(visible)) return null
        val origin = IntArray(2).also(host::getLocationInWindow)
        visible.offset(-origin[0], -origin[1])
        return visible
    }

    /** Prefer a full-height panel. If it cannot fit, keep its header and scroll the rows. */
    fun slot(area: Rect, obstacles: List<Rect>, widths: List<Int>, desiredHeight: Int, minHeight: Int, preferRight: Boolean = false): Rect? {
        var best: Rect? = null
        for (width in widths.distinct()) {
            if (width > area.width() || width <= 0) continue
            val xs = (listOf(area.left, area.right - width) + obstacles.flatMap { listOf(it.right, it.left - width) })
                .filter { it >= area.left && it + width <= area.right }.distinct().sorted()
            val ys = (listOf(area.top) + obstacles.map { it.bottom }).filter { it in area.top until area.bottom }.distinct().sorted()
            for (x in if (preferRight) xs.asReversed() else xs) for (y in ys) {
                val column = obstacles.filter { it.left < x + width && it.right > x && it.bottom > y }
                val bottom = minOf(y + desiredHeight, area.bottom, column.minOfOrNull { it.top } ?: area.bottom)
                if (bottom - y < minHeight) continue
                val candidate = Rect(x, y, x + width, bottom)
                if (candidate.height() == desiredHeight) return candidate
                if (best == null || candidate.width() * candidate.height() > best.width() * best.height()) best = candidate
            }
        }
        return best
    }
}
