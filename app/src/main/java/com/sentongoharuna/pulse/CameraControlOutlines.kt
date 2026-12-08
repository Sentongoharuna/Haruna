package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.*
import android.graphics.drawable.Drawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Handler
import android.os.Looper
import android.view.*
import android.widget.TextView
import androidx.camera.view.PreviewView
import java.util.WeakHashMap

/** A contour changes drawing only. The original control still owns layout, input and accessibility. */
internal enum class ControlOutline(val ink: Int, private val baseWidthDp: Float) {
    DARK(0xFF101318.toInt(), 1.35f),
    LIGHT(0xB3F4F7FA.toInt(), .75f);

    val widthDp: Float get() = widthAt(CameraControlInk.strength)
    fun widthAt(strength: OutlineStrength) = baseWidthDp * strength.scale

    fun forLuma(luma: Int) = when {
        luma >= 150 -> DARK
        luma <= 102 -> LIGHT
        else -> this
    }
}

internal object CameraControlInk {
    private val targets = WeakHashMap<View, ControlOutline>()
    private var savedStrength: OutlineStrength? = null
    val strength get() = savedStrength ?: OutlineStrength.STANDARD

    fun register(view: View) {
        if (savedStrength == null) reloadStrength(view.context)
        targets.putIfAbsent(view, ControlOutline.DARK)
    }

    fun reloadStrength(context: Context) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            val app = context.applicationContext
            Handler(Looper.getMainLooper()).post { reloadStrength(app) }
            return
        }
        val next = OutlineStrength.fromLabel(CameraButtonSetup.get(context, CameraButtonSetup.Option.OUTLINE))
        if (savedStrength == next) return
        savedStrength = next
        for (view in targets.keys.toList()) {
            view.background?.invalidateSelf()
            view.invalidate()
        }
    }
    fun edge(view: View) = targets[view] ?: ControlOutline.DARK

    /** Small two-line viewfinder labels use a single native glyph pass. */
    fun caption(view: TextView) {
        register(view)
        view.setTag(R.id.du_camera_plain_caption, true)
        view.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 13f)
        CameraPreviewStyle.regularLabel(view)
        view.includeFontPadding = false
        view.gravity = Gravity.CENTER
        view.maxLines = 2
        view.ellipsize = android.text.TextUtils.TruncateAt.END
        val padding = (4 * view.resources.displayMetrics.density).toInt()
        view.setPadding(padding, 0, padding, 0)
        tintCaption(view, edge(view))
    }

    fun actionCaption(view: TextView) {
        register(view)
        targets[view] = ControlOutline.LIGHT
        view.setTag(R.id.du_camera_plain_caption, true)
        CameraPreviewStyle.regularLabel(view)
        tintCaption(view, edge(view))
    }

    private fun tintCaption(view: TextView, edge: ControlOutline) {
        val brightScene = edge == ControlOutline.DARK
        view.setTextColor(if (brightScene) Color.rgb(20, 22, 25) else Color.WHITE)
        CameraPreviewStyle.contrastShadow(view, if (brightScene) 0xC0FFFFFF.toInt() else 0xC0000000.toInt(), compact = true)
    }

    fun text(view: TextView) {
        if (view.getTag(R.id.du_camera_plain_caption) == true) {
            tintCaption(view, edge(view))
            return
        }
        register(view)
        val background = view.background
        val layers = (if (background is InsetDrawable) background.drawable else background) as? LayerDrawable
        if (background is TextContour || layers?.findDrawableByLayerId(R.id.du_text_contour) != null) return
        val contour = TextContour(view)
        when {
            layers != null -> layers.setId(layers.addLayer(contour), R.id.du_text_contour)
            background == null -> view.background = contour
            else -> view.background = LayerDrawable(arrayOf(background, contour)).apply { setId(1, R.id.du_text_contour) }
        }
    }

    fun applyTo(window: View, choose: (View, ControlOutline) -> ControlOutline) {
        for (entry in targets.entries) {
            val view = entry.key ?: continue
            if (view.rootView !== window || !view.isShown) continue
            val edge = choose(view, entry.value)
            if (edge != entry.value) {
                entry.setValue(edge)
                if (view is TextView && view.getTag(R.id.du_camera_plain_caption) == true) tintCaption(view, edge)
                view.invalidate()
            }
        }
    }

    /** Draw behind the native text using its shaped layout, spans, baseline and scroll position. */
    private class TextContour(private val view: TextView) : Drawable() {
        private val backup = android.text.TextPaint()
        private val filters = ControlOutline.entries.associateWith { PorterDuffColorFilter(it.ink, PorterDuff.Mode.SRC_IN) }
        override fun draw(canvas: Canvas) {
            if (view.getTag(R.id.du_camera_plain_caption) == true) return
            val layout = view.layout ?: return
            if (!view.isEnabled || layout.lineCount == 0 || view.text.isNullOrEmpty()) return
            val left = view.compoundPaddingLeft
            val top = view.baseline - layout.getLineBaseline(0)
            val paint = layout.paint
            val edge = edge(view)
            val save = canvas.save()
            backup.set(paint)
            try {
                canvas.clipRect(0, 0, view.width, view.height)
                canvas.translate((left-view.scrollX).toFloat(), (top-view.scrollY).toFloat())
                paint.clearShadowLayer()
                paint.color = view.currentTextColor
                paint.style = Paint.Style.STROKE
                paint.strokeJoin = Paint.Join.ROUND
                paint.strokeWidth = 2f * edge.widthDp * view.resources.displayMetrics.density
                paint.colorFilter = filters.getValue(edge)
                layout.draw(canvas)
            } finally {
                paint.set(backup)
                canvas.restoreToCount(save)
            }
        }
        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(colorFilter: ColorFilter?) {}
        @Deprecated("Drawable contract") override fun getOpacity() = PixelFormat.TRANSLUCENT
    }
}

/** Sample only the preview surface into a reusable thumbnail (including the SurfaceView used by HDR). */
internal class CameraOutlineSampler(private val preview: PreviewView) : Runnable {
    private val main = Handler(Looper.getMainLooper())
    private val grid = Bitmap.createBitmap(48, 48, Bitmap.Config.ARGB_8888)
    private val pixels = IntArray(grid.width * grid.height)
    private val sourceMatrix = Matrix()
    private val inverse = Matrix()
    private val visible = Rect()
    private val region = Rect()
    private val point = FloatArray(2)
    private val lumas = IntArray(9)
    private var running = false
    private var copying = false
    private var generation = 0

    fun start() {
        if (running) return
        running = true
        main.post(this)
    }

    fun stop() {
        running = false
        generation++
        main.removeCallbacks(this)
        reset()
    }

    private fun reset() = CameraControlInk.applyTo(preview.rootView) { _, _ -> ControlOutline.DARK }

    override fun run() {
        if (!running) return
        main.postDelayed(this, 550)
        if (copying) return
        if (!preview.isShown || preview.previewStreamState.value != PreviewView.StreamState.STREAMING) {
            reset()
            return
        }
        val surface = (0 until preview.childCount).map { preview.getChildAt(it) }
            .firstOrNull { it is TextureView || it is SurfaceView } ?: return
        if (surface.width == 0 || surface.height == 0) return
        try {
            when (surface) {
                is TextureView -> if (surface.isAvailable && surface.getBitmap(grid) != null) update(grid, surface)
                is SurfaceView -> if (surface.holder.surface.isValid) {
                    val token = generation
                    copying = true
                    PixelCopy.request(surface, grid, { status ->
                        copying = false
                        if (running && token == generation && status == PixelCopy.SUCCESS &&
                            surface.parent === preview && preview.previewStreamState.value == PreviewView.StreamState.STREAMING) update(grid, surface)
                    }, main)
                }
            }
        } catch (_: IllegalArgumentException) { copying = false; reset() }
        catch (_: IllegalStateException) { copying = false; reset() }
    }

    // getGlobalVisibleRect uses root coordinates. Include CameraX child rotation, scale and crop.
    private fun toRoot(view: View, out: Matrix) {
        val parent = view.parent as? View ?: return
        toRoot(parent, out)
        out.preTranslate((view.left-parent.scrollX).toFloat(), (view.top-parent.scrollY).toFloat())
        out.preConcat(view.matrix)
    }

    internal fun update(frame: Bitmap, source: View) {
        require(frame.width == grid.width && frame.height == grid.height)
        if (!preview.getGlobalVisibleRect(visible) || source.width == 0 || source.height == 0) return
        sourceMatrix.reset()
        toRoot(source, sourceMatrix)
        if (!sourceMatrix.invert(inverse)) return
        frame.getPixels(pixels, 0, grid.width, 0, 0, frame.width, frame.height)
        CameraControlInk.applyTo(preview.rootView) { view, previous ->
            if (!view.getGlobalVisibleRect(region) || !region.intersect(visible)) return@applyTo ControlOutline.DARK
            var count = 0
            for (row in 1..3) for (col in 1..3) {
                point[0] = region.left + region.width() * col / 4f
                point[1] = region.top + region.height() * row / 4f
                inverse.mapPoints(point)
                val x = point[0] / source.width
                val y = point[1] / source.height
                if (x < 0 || x >= 1 || y < 0 || y >= 1) continue
                val rgb = pixels[(y * grid.height).toInt() * grid.width + (x * grid.width).toInt()]
                lumas[count++] = (54*Color.red(rgb) + 183*Color.green(rgb) + 19*Color.blue(rgb)) shr 8
            }
            if (count == 0) ControlOutline.DARK else {
                java.util.Arrays.sort(lumas, 0, count)
                previous.forLuma(lumas[count/2])
            }
        }
    }
}
