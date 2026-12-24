package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.TextureView
import android.view.ViewGroup
import android.os.SystemClock
import android.widget.LinearLayout
import androidx.appcompat.app.AlertDialog
import androidx.camera.view.PreviewView
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.roundToInt

internal object SpotColour {
    const val OPEN = "open_spot_colour"
    private const val EDGE = 640
    private val decoder = Executors.newSingleThreadExecutor()

    fun launch(a: Activity, page: DevelopUgandaCameraPage = DevelopUgandaModeProfiles.selected(a).page) {
        a.startActivity(Intent(a, DevelopUgandaModeProfiles.forPage(page).destination).putExtra(OPEN, true))
    }

    fun openIfRequested(a: Activity, page: DevelopUgandaCameraPage, preview: PreviewView) {
        if (!a.intent.getBooleanExtra(OPEN, false)) return
        a.intent.removeExtra(OPEN)
        // Keep the preview exposed while CameraX delivers its first frame.
        val started = SystemClock.uptimeMillis()
        preview.post(object : Runnable {
            override fun run() {
                if (a.isFinishing || a.isDestroyed) return
                val initial = liveFrame(preview)
                if (initial != null || SystemClock.uptimeMillis()-started >= 4500) {
                    openCamera(a,page,preview,initial)
                } else preview.postDelayed(this,180)
            }
        })
    }

    private fun scaled(frame: Bitmap): Bitmap = scaleTo(frame,EDGE)
    private fun scaleTo(frame: Bitmap, limit:Int): Bitmap {
        val scale = minOf(1f, limit.toFloat() / maxOf(frame.width, frame.height))
        if (scale == 1f) return frame
        return Bitmap.createScaledBitmap(frame, maxOf(1,(frame.width*scale).roundToInt()),
            maxOf(1,(frame.height*scale).roundToInt()), true).also { if (it !== frame) frame.recycle() }
    }

    fun camera(a: Activity, page: DevelopUgandaCameraPage, preview: PreviewView) {
        openCamera(a,page,preview,liveFrame(preview))
    }

    fun hasFrame(preview: PreviewView): Boolean {
        fun texture(v: View): TextureView? {
            if (v is TextureView) return v
            if (v is ViewGroup) for (i in 0 until v.childCount) texture(v.getChildAt(i))?.let { return it }
            return null
        }
        // PreviewView still supplies the transformed pixels. A delivered texture can
        // become readable before the stream-state callback is dispatched.
        return preview.previewStreamState.value == PreviewView.StreamState.STREAMING ||
            (texture(preview)?.surfaceTexture?.timestamp ?: 0L)>0L
    }

    @androidx.annotation.OptIn(androidx.camera.view.TransformExperimental::class)
    fun liveFrame(preview: PreviewView, trimBorders: Boolean = false, limit:Int=EDGE): Bitmap? {
        if (!preview.isAttachedToWindow || preview.width<=0 || preview.height<=0) return null
        if (!hasFrame(preview)) return null
        return runCatching {
            val bmp = preview.bitmap ?: return@runCatching null
            if (!trimBorders) return@runCatching scaled(bmp)
            val transform = preview.outputTransform ?: return@runCatching null
            val box = RectF(-1f,-1f,1f,1f)
            transform.matrix.mapRect(box)
            if (!box.intersect(0f,0f,preview.width.toFloat(),preview.height.toFloat())) return@runCatching null
            val x = (box.left*bmp.width/preview.width).roundToInt().coerceIn(0,bmp.width-1)
            val y = (box.top*bmp.height/preview.height).roundToInt().coerceIn(0,bmp.height-1)
            val end = (box.right*bmp.width/preview.width).roundToInt().coerceIn(x+1,bmp.width)
            val base = (box.bottom*bmp.height/preview.height).roundToInt().coerceIn(y+1,bmp.height)
            scaleTo(Bitmap.createBitmap(bmp,x,y,end-x,base-y),limit)
        }.getOrNull()
    }

    private fun openCamera(a: Activity, page: DevelopUgandaCameraPage, preview: PreviewView, initial: Bitmap?) {
        val panel = Panel(a, page.name, DevelopUgandaModeProfiles.forPage(page).displayName + " · preview")
        panel.frame(initial)
        panel.open(refresh = { panel.frame(liveFrame(preview)) }, other = { ReviewSource.open(a, inspectColour = true) }, restart = { camera(a,page,preview) })
    }

    fun file(a: Activity, uri: Uri, timeMs: Long) {
        val at = timeMs.coerceAtLeast(0)
        val panel = Panel(a, "Review", String.format(Locale.US, "Saved take · near %.2f s", at / 1000.0))
        val camera = ResolutionReceipt.read(a,uri)?.page?.let { runCatching { DevelopUgandaCameraPage.valueOf(it) }.getOrNull() }
        panel.open(other = { launch(a, camera ?: DevelopUgandaModeProfiles.selected(a).page) }, restart = { file(a,uri,at) })
        readFrame(a,uri,at,panel::frame)
    }

    fun readFrame(a: Activity, uri: Uri, at: Long, deliver: (Bitmap?) -> Unit) {
        readMoment(a,uri,at) { image,_ -> deliver(image) }
    }

    fun readMoment(a:Activity,uri:Uri,requested:Long,limit:Int=EDGE,deliver:(Bitmap?,Long)->Unit) {
        decoder.execute {
            var at=requested.coerceAtLeast(0L)
            val frame = runCatching {
                val reader = MediaMetadataRetriever()
                try {
                    reader.setDataSource(a.applicationContext, uri)
                    val duration=reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                    if(duration!=null && duration>0L) at=minOf(at,duration-1)
                    if (Build.VERSION.SDK_INT >= 27) reader.getScaledFrameAtTime(at * 1000,
                        MediaMetadataRetriever.OPTION_CLOSEST, limit, limit)
                    else reader.getFrameAtTime(at * 1000, MediaMetadataRetriever.OPTION_CLOSEST)?.let { scaleTo(it,limit) }
                } finally { reader.release() }
            }.getOrNull()
            a.runOnUiThread { if (!a.isFinishing && !a.isDestroyed) deliver(frame,at) }
        }
    }

    data class Sample(val rgb: Int, val low: Int, val high: Int, val count: Int)
    fun sample(frame: Bitmap, x: Float, y: Float, side: Int): Sample {
        val px = (x.coerceIn(0f,1f) * (frame.width-1)).roundToInt()
        val py = (y.coerceIn(0f,1f) * (frame.height-1)).roundToInt()
        val radius = side / 2
        var red = 0; var green = 0; var blue = 0
        var low = 0; var high = 0; var count = 0
        for (j in maxOf(0,py-radius)..minOf(frame.height-1,py+radius)) {
            for (i in maxOf(0,px-radius)..minOf(frame.width-1,px+radius)) {
                val pixel = frame.getPixel(i,j)
                val r = Color.red(pixel); val g = Color.green(pixel); val b = Color.blue(pixel)
                red += r; green += g; blue += b; count++
                if (r == 0) low = low or 4
                if (g == 0) low = low or 2
                if (b == 0) low = low or 1
                if (r == 255) high = high or 4
                if (g == 255) high = high or 2
                if (b == 255) high = high or 1
            }
        }
        fun mean(sum: Int) = (sum + count / 2) / count
        return Sample(Color.rgb(mean(red), mean(green), mean(blue)), low, high, count)
    }

    private fun hex(c: Int) = String.format(Locale.US, "#%06X", c and 0xffffff)
    private fun channels(bits: Int) = listOf(4 to "R",2 to "G",1 to "B")
        .filter { bits and it.first != 0 }.joinToString("") { it.second }.ifEmpty { "none" }

    private class Panel(val a: Activity, val mode: String, val source: String) {
        val prefs = WorkflowSetup.prefs(a)
        val prefix = "spotColour.$mode."
        val slots = listOf("A","B","C")
        var slot = prefs.getString(prefix+"slot","A")?.takeIf { it in slots } ?: "A"
        var side = prefs.getInt(prefix+"side",5).takeIf { it in listOf(1,3,5,11) } ?: 5
        var bitmap: Bitmap? = null
        var closed = false
        var message = "Reading frame…"
        val body = WorkflowSetup.column(a)
        val picture = ProbeView(a) { drawValues() }
        val values = WorkflowSetup.title(a,"").apply { tag = "spot_values" }
        val difference = WorkflowSetup.title(a,"").apply { tag = "spot_difference" }
        val swatch = View(a)
        val reference = View(a)
        val sizeButton = WorkflowSetup.button(a,"","spot_size") {
            val sizes = listOf(1,3,5,11)
            DevelopUgandaDialogStyler.PageBuilder(a).setTitle("Sample area on analysis frame")
                .setSingleChoiceItems(sizes.map { "$it × $it" }.toTypedArray(),sizes.indexOf(side)) { dialog,i ->
                    side = sizes[i]; prefs.edit().putInt(prefix+"side",side).apply()
                    dialog.dismiss(); drawValues()
                }.setNegativeButton("Cancel",null).show()
        }
        val slotButton = WorkflowSetup.button(a,"","spot_slot") {
            DevelopUgandaDialogStyler.PageBuilder(a).setTitle("Reference swatch")
                .setSingleChoiceItems(slots.map { "Reference $it" }.toTypedArray(), slots.indexOf(slot)) { dialog,i ->
                    slot = slots[i]; prefs.edit().putString(prefix+"slot",slot).apply()
                    dialog.dismiss(); drawValues()
                }.setNegativeButton("Cancel",null).show()
        }
        val pin = WorkflowSetup.button(a,"Save reference","spot_pin") {
            reading()?.let { prefs.edit().putInt(refKey(),it.rgb).apply(); drawValues() }
        }
        val clear = WorkflowSetup.button(a,"Clear reference","spot_clear") {
            prefs.edit().remove(refKey()).apply(); drawValues()
        }
        private fun refKey() = "spotColour.reference.$slot"
        private fun reading() = bitmap?.let { sample(it,picture.xPos,picture.yPos,side) }
        private fun flag(key: String, default: Boolean) = prefs.getBoolean(prefix+key,default)
        private fun row(vararg views: View) {
            val line = LinearLayout(a)
            for (v in views) line.addView(v,LinearLayout.LayoutParams(0,-2,1f))
            body.addView(line)
        }
        private fun swatchRow(chip: View, text: View) {
            val line = LinearLayout(a).apply { gravity = Gravity.CENTER_VERTICAL }
            val d = a.resources.displayMetrics.density
            line.addView(chip,LinearLayout.LayoutParams((25*d).toInt(),(25*d).toInt()).apply { marginEnd=(8*d).toInt() })
            line.addView(text,LinearLayout.LayoutParams(0,-2,1f)); body.addView(line)
        }
        fun open(refresh: (() -> Unit)? = null, other: () -> Unit, restart: () -> Unit) {
            lateinit var dialog: AlertDialog
            body.addView(WorkflowSetup.title(a,source+" · tap a spot"))
            body.addView(picture,LinearLayout.LayoutParams(-1,(164*a.resources.displayMetrics.density).roundToInt()))
            swatchRow(swatch,values); swatchRow(reference,difference)
            row(sizeButton,slotButton); row(pin,clear)
            if (refresh != null) {
                row(WorkflowSetup.button(a,"Refresh frame","spot_refresh",refresh),
                    WorkflowSetup.button(a,"Centre spot","spot_centre") { picture.centre() })
                WorkflowSetup.toggle(a,body,"Refresh every 2 seconds","spot_auto",{ flag("auto",false) }) {
                    prefs.edit().putBoolean(prefix+"auto",it).apply(); if(it) refresh()
                }
            } else body.addView(WorkflowSetup.button(a,"Centre spot","spot_centre") { picture.centre() })
            for ((key,label,initial) in listOf(Triple("rgb","RGB values",true),Triple("hex","Hex code",true),
                Triple("clip","Channel clipping indicators",true),Triple("delta","Difference from reference",true))) {
                WorkflowSetup.toggle(a,body,label,"spot_"+key,{ flag(key,initial) }) {
                    prefs.edit().putBoolean(prefix+key,it).apply(); drawValues()
                }
            }
            body.addView(WorkflowSetup.button(a,if(refresh==null) "Sample camera preview" else "Compare a saved take","spot_other",other))
            body.addView(WorkflowSetup.button(a,"Restore sampler defaults","spot_reset") {
                val edit = prefs.edit()
                prefs.all.keys.filter { it.startsWith(prefix) }.forEach { edit.remove(it) }
                edit.apply(); dialog.dismiss(); restart()
            })
            body.addView(WorkflowSetup.title(a,"Samples the displayed analysis frame in 8-bit RGB."))
            dialog = WorkflowSetup.sheet(a,"Spot colour",body)
            picture.viewTreeObserver.addOnWindowFocusChangeListener { focused ->
                if (focused && !closed) drawValues()
            }
            val timer = object : Runnable {
                override fun run() {
                    if (closed || a.isFinishing || a.isDestroyed) return
                    if (refresh != null && picture.isShown && (bitmap==null || (flag("auto",false) && picture.hasWindowFocus()))) refresh()
                    picture.postDelayed(this,2000)
                }
            }
            dialog.setOnDismissListener {
                closed = true; picture.removeCallbacks(timer); bitmap = null; picture.image = null
            }
            drawValues()
            if (refresh != null) { if (bitmap == null) refresh(); picture.postDelayed(timer,400) }
        }
        fun frame(frame: Bitmap?) {
            if (closed || a.isFinishing || a.isDestroyed) return
            if (frame == null && bitmap != null) return
            bitmap = frame
            message = if (mode=="Review") "Frame unavailable at this position" else "Waiting for camera preview"
            picture.image = frame; picture.invalidate(); drawValues()
        }
        private fun drawValues() {
            val m = reading()
            val ref = if (prefs.contains(refKey())) prefs.getInt(refKey(),0) else null
            sizeButton.text = "Sample · $side × $side"; slotButton.text = "Reference · $slot"
            pin.requires953("Wait for a colour reading before pinning a sample.").isEnabled = m != null; clear.requires953("Pin a reference before clearing it.").isEnabled = ref != null
            swatch.setBackgroundColor(m?.rgb ?: Color.TRANSPARENT); reference.setBackgroundColor(ref ?: Color.TRANSPARENT)
            values.text = if (m == null) message else buildList {
                if (flag("rgb",true)) add("RGB  ${Color.red(m.rgb)}  ${Color.green(m.rgb)}  ${Color.blue(m.rgb)}")
                if (flag("hex",true)) add(hex(m.rgb))
                if (flag("clip",true)) add("At 0: ${channels(m.low)}   At 255: ${channels(m.high)}")
            }.joinToString("   ")
            difference.text = if (ref == null) "Reference $slot · empty" else buildString {
                append("Reference $slot · "+hex(ref))
                if (m != null && flag("delta",true)) append(String.format(Locale.US,"   ΔRGB  %+d  %+d  %+d",
                    Color.red(m.rgb)-Color.red(ref),Color.green(m.rgb)-Color.green(ref),Color.blue(m.rgb)-Color.blue(ref)))
            }
        }
    }

    private class ProbeView(a: Activity, val changed: () -> Unit) : View(a) {
        val pen = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val target = RectF()
        var image: Bitmap? = null
        var xPos = .5f; var yPos = .5f
        init { tag="spot_picture"; contentDescription="Select a point in the analysis frame"; isClickable=true }
        fun centre() { xPos=.5f; yPos=.5f; invalidate(); changed() }
        override fun onDraw(canvas: Canvas) {
            canvas.drawColor(Color.rgb(10,19,30))
            val frame = image ?: return
            val scale = minOf(width.toFloat()/frame.width,height.toFloat()/frame.height)
            val w = frame.width*scale; val h = frame.height*scale
            target.set((width-w)/2,(height-h)/2,(width+w)/2,(height+h)/2)
            pen.style=Paint.Style.FILL; pen.color=Color.WHITE
            canvas.drawBitmap(frame,null,target,pen)
            val cx=target.left+w*xPos; val cy=target.top+h*yPos; val d=resources.displayMetrics.density
            pen.style=Paint.Style.STROKE
            for ((weight,colour) in listOf(3f to Color.BLACK,1f to Color.WHITE)) {
                pen.color=colour; pen.strokeWidth=d*weight; canvas.drawCircle(cx,cy,8*d,pen)
                canvas.drawLine(cx-13*d,cy,cx-5*d,cy,pen); canvas.drawLine(cx+5*d,cy,cx+13*d,cy,pen)
                canvas.drawLine(cx,cy-13*d,cx,cy-5*d,pen); canvas.drawLine(cx,cy+5*d,cx,cy+13*d,pen)
            }
        }
        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (image==null || target.isEmpty) return false
            if (event.actionMasked==MotionEvent.ACTION_DOWN && !target.contains(event.x,event.y)) return false
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN,MotionEvent.ACTION_MOVE,MotionEvent.ACTION_UP -> {
                    parent.requestDisallowInterceptTouchEvent(event.actionMasked!=MotionEvent.ACTION_UP)
                    xPos=((event.x-target.left)/target.width()).coerceIn(0f,1f)
                    yPos=((event.y-target.top)/target.height()).coerceIn(0f,1f)
                    invalidate(); changed()
                    if(event.actionMasked==MotionEvent.ACTION_UP) performClick()
                }
                MotionEvent.ACTION_CANCEL -> parent.requestDisallowInterceptTouchEvent(false)
            }
            return true
        }
        override fun performClick(): Boolean { super.performClick(); return true }
    }
}
