package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Screen-only operator assist.
 * PEAK is a preview contrast-edge heuristic, not sensor-native focus peaking.
 * ZEBRA marks very bright preview regions.
 * Neither layer is part of CameraX OverlayEffect, so neither is saved.
 */
class DevelopUgandaShotAssistView(
    context: Context
) : View(context) {

    companion object {
        const val MODE_OFF = 0
        const val MODE_PEAK = 1
        const val MODE_ZEBRA = 2
        const val MODE_BOTH = 3
    }

    @Volatile var zebraThreshold = 236

    private var worker: java.util.concurrent.ExecutorService? = null
    private val busy = AtomicBoolean(false)
    @Volatile private var assistMode = MODE_OFF

    private data class Samples(val width: Int, val height: Int, val luma: IntArray, val contrast: IntArray)
    private var samples: Samples? = null
    private var dirty = true
    private var edges = FloatArray(0)
    private var stripes = FloatArray(0)
    private var coverage = 0
    private var lastZebra = -1
    private var geometryWidth = 0
    private var geometryHeight = 0
    private var display = FieldFocusAssistant.display(context)

    private val peakPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = DevelopUgandaFivemods8Theme.accent
            strokeWidth = 2.2f
            style = Paint.Style.STROKE
        }

    private val zebraPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = DevelopUgandaFivemods8Theme.contentScrim(217)
            strokeWidth = 2.0f
            style = Paint.Style.STROKE
        }

    private val labelPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = DevelopUgandaFivemods8Theme.content
            textSize = 22f
        }

    @Volatile private var edgeThreshold = FieldFocusAssistant.threshold(context)
    private var centerGuide = FieldFocusAssistant.center(context)

    private var guidePage: DevelopUgandaCameraPage? = null
    private var guidePreview: androidx.camera.view.PreviewView? = null
    private var framing: CameraFraming.Guide? = null
    private val matchGuide = MatchGuide(this)
    private var frameCheck = FrameSettings()
    private val framePen = Paint(Paint.ANTI_ALIAS_FLAG)
    private var composition = CompositionStyle()
    private val compositionPen = Paint(Paint.ANTI_ALIAS_FLAG)
    private val compositionChanges = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        guidePage?.let { page ->
            matchGuide.refresh(page,key)
            if (key == null || key == FrameCheck.key(page)) {
                frameCheck = FrameCheck.cameraStyle(context,page)
                invalidate()
            }
            if (key == null || key == CompositionGuides.key(page)) {
                composition = CompositionGuides.cameraStyle(context,page)
                invalidate()
            }
        }
    }
    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        guidePage?.let { composition = CompositionGuides.cameraStyle(context,it) }
        guidePage?.let { matchGuide.refresh(it) }
        guidePage?.let { frameCheck = FrameCheck.cameraStyle(context,it) }
        WorkflowSetup.prefs(context).registerOnSharedPreferenceChangeListener(compositionChanges)
    }
    private val guidePen = Paint(Paint.ANTI_ALIAS_FLAG)
    private val previewLocation = IntArray(2)
    private val overlayLocation = IntArray(2)

    fun bindFraming(page: DevelopUgandaCameraPage, preview: androidx.camera.view.PreviewView, owner: androidx.lifecycle.LifecycleOwner) {
        composition = CompositionGuides.cameraStyle(context,page)
        frameCheck = FrameCheck.cameraStyle(context,page)
        guidePage = page
        matchGuide.refresh(page)
        guidePreview = preview
        framing = CameraFraming.read(context,page)
        preview.previewStreamState.observe(owner) { postInvalidateOnAnimation() }
        preview.addOnLayoutChangeListener { _,_,_,_,_,_,_,_,_ -> invalidate() }
        invalidate()
    }

    @androidx.annotation.OptIn(androidx.camera.view.TransformExperimental::class)
    private fun drawFraming(canvas: Canvas) {
        val guide = framing
        if (guide?.enabled != true && !composition.enabled && !frameCheck.zones && !matchGuide.active) return
        val preview = guidePreview ?: return
        val transform = preview.outputTransform ?: return
        val bounds = android.graphics.RectF(-1f,-1f,1f,1f)
        transform.matrix.mapRect(bounds)
        if (!bounds.intersect(0f,0f,preview.width.toFloat(),preview.height.toFloat())) return
        preview.getLocationInWindow(previewLocation)
        getLocationInWindow(overlayLocation)
        bounds.offset((previewLocation[0]-overlayLocation[0]).toFloat(), (previewLocation[1]-overlayLocation[1]).toFloat())
        matchGuide.draw(canvas,bounds)
        guide?.let { CameraFraming.draw(canvas,bounds,it,resources.displayMetrics.density,guidePen) }
        CompositionGuides.draw(canvas,bounds,composition,resources.displayMetrics.density,compositionPen)
        FrameAnalysis.guides(canvas,bounds,frameCheck,resources.displayMetrics.density,framePen)
    }

    fun updateFocusStyle() {
        guidePage?.let { framing = CameraFraming.read(context,it) }
        edgeThreshold = FieldFocusAssistant.threshold(context)
        peakPaint.color = FieldFocusAssistant.colour(context)
        centerGuide = FieldFocusAssistant.center(context)
        display = FieldFocusAssistant.display(context)
        peakPaint.alpha = display.opacity * 255 / 100
        peakPaint.strokeWidth = display.stroke
        dirty = true
        invalidate()
    }

    init { updateFocusStyle() }

    fun setAssistMode(mode: Int) {
        val next = mode.coerceIn(MODE_OFF,MODE_BOTH)
        if (next != assistMode) {
            assistMode = next
            dirty = true
            invalidate()
        }
    }

    fun submitFrame(source: Bitmap) {
        if (assistMode == MODE_OFF || source.isRecycled || !busy.compareAndSet(false,true)) return
        val service = worker ?: Executors.newSingleThreadExecutor().also { worker = it }
        service.execute {
            try {
                val w = 96
                val h = max(72,(source.height * w.toFloat() / source.width).roundToInt())
                val bitmap = Bitmap.createScaledBitmap(source,w,h,false)
                val luma = IntArray(w*h)
                try { bitmap.getPixels(luma,0,w,0,0,w,h) }
                finally { if (bitmap !== source) bitmap.recycle() }
                for (i in luma.indices) {
                    val pixel = luma[i]
                    luma[i] = (Color.red(pixel)*54 + Color.green(pixel)*183 + Color.blue(pixel)*19)/256
                }
                val contrast = IntArray(luma.size)
                for (y in 1 until h-1) for (x in 1 until w-1) {
                    val i = y*w+x
                    contrast[i] = abs(luma[i]-luma[i+1]) + abs(luma[i]-luma[i+w])
                }
                val next = Samples(w,h,luma,contrast)
                post {
                    if (worker === service) {
                        samples = next
                        dirty = true
                        postInvalidateOnAnimation()
                    }
                }
            } catch (_: IllegalStateException) {
                // A camera frame may be released while the preview is being replaced.
            } finally { busy.set(false) }
        }
    }

    private fun rebuild(frame: Samples) {
        val region = FieldFocusAssistant.region(display.region)
        val edge = FloatArray(if (assistMode and MODE_PEAK != 0) frame.contrast.size*4 else 0)
        val zebra = FloatArray(if (assistMode and MODE_ZEBRA != 0) frame.luma.size/2+16 else 0)
        val sx = width.toFloat()/frame.width
        val sy = height.toFloat()/frame.height
        var n = 0
        var z = 0
        var inspected = 0
        for (y in 1 until frame.height-1) for (x in 1 until frame.width-1) {
            val i = y*frame.width+x
            if (edge.isNotEmpty() && region.contains((x+.5f)/frame.width,(y+.5f)/frame.height)) {
                inspected++
                if (frame.contrast[i] >= edgeThreshold) {
                    val px = (x+.5f)*sx
                    val py = (y+.5f)*sy
                    edge[n++] = px-3f; edge[n++] = py
                    edge[n++] = px+3f; edge[n++] = py
                }
            }
            if (zebra.isNotEmpty() && x%4 == 0 && y%4 == 0 && frame.luma[i] >= zebraThreshold) {
                zebra[z++] = x*sx; zebra[z++] = (y+4)*sy
                zebra[z++] = (x+4)*sx; zebra[z++] = y*sy
            }
        }
        edges = edge.copyOf(n)
        stripes = zebra.copyOf(z)
        coverage = if (inspected == 0) 0 else (n/4.0*100/inspected).roundToInt()
        dirty = false
        geometryWidth = width; geometryHeight = height; lastZebra = zebraThreshold
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        drawFraming(canvas)
        if (assistMode == MODE_OFF) return
        val frame = samples
        if (frame != null && (dirty || width != geometryWidth || height != geometryHeight || lastZebra != zebraThreshold)) rebuild(frame)
        val peak = assistMode and MODE_PEAK != 0
        if (peak) {
            val r = FieldFocusAssistant.region(display.region)
            val area = android.graphics.RectF(r.left*width,r.top*height,r.right*width,r.bottom*height)
            if (display.boundary && display.region != 0) canvas.drawRect(area,peakPaint)
            val saved = canvas.save()
            canvas.clipRect(area)
            if (display.split) canvas.clipRect(area.centerX(),area.top,area.right,area.bottom)
            if (frame != null && edges.isNotEmpty()) canvas.drawLines(edges,peakPaint)
            canvas.restoreToCount(saved)
            if (display.split) canvas.drawLine(area.centerX(),area.top,area.centerX(),area.bottom,peakPaint)
            if (centerGuide) canvas.drawCircle(width/2f,height/2f,12f*resources.displayMetrics.density,peakPaint)
        }
        if (frame != null && assistMode and MODE_ZEBRA != 0 && stripes.isNotEmpty()) canvas.drawLines(stripes,zebraPaint)
        val name = when (assistMode) {
            MODE_PEAK -> "ASSIST • EDGE PEAK"
            MODE_ZEBRA -> "ASSIST • ZEBRA"
            else -> "ASSIST • PEAK + ZEBRA"
        }
        val label = if (peak && display.density && frame != null) "$name · $coverage% edges" else name
        canvas.drawText(label,22f,height-28f,labelPaint)
    }

    override fun onDetachedFromWindow() {
        WorkflowSetup.prefs(context).unregisterOnSharedPreferenceChangeListener(compositionChanges)
        worker?.shutdown()
        worker = null
        samples = null
        dirty = true
        super.onDetachedFromWindow()
    }
}
