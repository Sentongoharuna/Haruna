package com.sentongoharuna.pulse

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.Size
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.activity.OnBackPressedCallback
import androidx.camera.view.PreviewView
import kotlin.math.roundToInt

/** A saved photo or video frame beside the live view on wide screens. */
internal class CameraTakeReview(
    private val camera: DevelopUgandaCameraActivity,
    private val root: FrameLayout,
    private val preview: PreviewView,
    private val deck: View,
) {
    private val theme = DevelopUgandaFivemods8Theme
    private val panel = LinearLayout(camera).apply { orientation = LinearLayout.VERTICAL; tag = "studio_review"; isClickable = true }
    private val picture = ImageView(camera).apply { scaleType = ImageView.ScaleType.FIT_CENTER; contentDescription = "Saved frame" }
    private val title = TextView(camera)
    private val format = TextView(camera).apply {
        tag = "saved_video_format"
        setTextColor(theme.content); theme.applyTypeScale(this, 13f)
    }
    private var inspectFormat = false
    private val choices = LinearLayout(camera)
    private val worker = java.util.concurrent.Executors.newSingleThreadExecutor()
    private var originalParams: FrameLayout.LayoutParams? = null
    private var loadTask: java.util.concurrent.Future<*>? = null
    private var current: Uri? = null
    private var originalTake: Uri? = null
    private var annotatedUri: Uri? = null
    private var boxesUri: Uri? = null
    private lateinit var annotatedButton: Button
    private lateinit var boxesButton: Button

    private var waiting48=false
    fun onExportReady(source: Uri, annotated: Uri?, boxes: Uri?) {
        if (source != originalTake || panel.parent == null) return
        annotatedUri = annotated ?: annotatedUri
        boxesUri = boxes ?: boxesUri
        if(waiting48 && annotated!=null && current==originalTake){
            waiting48=false
            load(annotated,"Facial analysis",true)
        }
        annotatedButton.visibility = if (annotatedUri != null) View.VISIBLE else View.GONE
        boxesButton.visibility = if (boxesUri != null) View.VISIBLE else View.GONE
    }
    private var isVideo = false
    private val back = object : OnBackPressedCallback(true) { override fun handleOnBackPressed() = close() }
    private var geometry: List<Int> = emptyList()
    private val resize = View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> layout() }

    fun show(original:Uri, video:Boolean, ready:Uri?, look:String, inspectFormat: Boolean = false, recognition: Uri? = null, branded: Uri? = null, preferAnnotated: Boolean = true, onReplay: (() -> Unit)? = null) {
        this.inspectFormat = inspectFormat
        originalTake = original
        annotatedUri = branded
        waiting48=preferAnnotated && branded==null && video && camera.readings27!=null
        boxesUri = recognition
        originalParams = FrameLayout.LayoutParams(preview.layoutParams as FrameLayout.LayoutParams)
        isVideo = video
        panel.background = DevelopUgandaBroadcastPresentation.workflowPanel(edge = theme.accent)
        val header = LinearLayout(camera).apply { gravity=Gravity.CENTER_VERTICAL }
        title.setTextColor(theme.content)
        theme.applyTypeScale(title,16f)
        header.addView(title,LinearLayout.LayoutParams(0,-2,1f))
        header.addView(button("Done",::close))
        panel.setPadding(dp(6),dp(4),dp(6),dp(4))
        panel.addView(header)
        if (inspectFormat) panel.addView(format)
        panel.addView(picture,LinearLayout.LayoutParams(-1,0,1f))
        if (video && onReplay != null) choices.addView(button("Take Replay", onReplay))
        choices.addView(button("Original") { waiting48=false; load(original,"Original",video) })
        annotatedButton = button("Camera burn-in") { annotatedUri?.let { load(it, "Camera burn-in", true) } }
        boxesButton = button("Boxes and names") { boxesUri?.let { load(it, "Boxes and names", true) } }
        annotatedButton.visibility = if (branded == null) View.GONE else View.VISIBLE
        boxesButton.visibility = if (recognition == null) View.GONE else View.VISIBLE
        choices.addView(annotatedButton)
        choices.addView(boxesButton)
        if (ready != null) choices.addView(button("TikTok Ready") { load(ready,"TikTok Ready · $look",true) })
        if (video) choices.addView(button("Review controls") {
            val uri=current ?: return@button
            ReviewSource.play(camera,uri,title.text.toString())
        })
        choices.addView(button("Share") {
            if(waiting48 && camera.pending49()){
                Toast.makeText(camera,"Video 2 is still saving. Choose Original explicitly to share the clean take.",Toast.LENGTH_LONG).show()
                return@button
            }
            val chosen = current ?: return@button
            val uri = if(chosen.scheme=="file")runCatching{
                androidx.core.content.FileProvider.getUriForFile(camera,camera.packageName+".camera.report",java.io.File(requireNotNull(chosen.path)))
            }.getOrElse{Toast.makeText(camera,"Open Interview → Review to share",Toast.LENGTH_SHORT).show();return@button} else chosen
            val share = Intent(Intent.ACTION_SEND).apply {
                type = if (isVideo) "video/mp4" else "image/*"
                putExtra(Intent.EXTRA_STREAM, uri)
                clipData = android.content.ClipData.newRawUri("Saved take", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            camera.startActivity(Intent.createChooser(share, "Share " + title.text))
        })
        choices.addView(button("Open") {
            val uri = current ?: return@button
            if(camera.studioRecording()) { Toast.makeText(camera,"Finish recording to open the saved file",Toast.LENGTH_SHORT).show(); return@button }
            camera.startActivity(Intent(camera, GalleryActivity::class.java)
                .setDataAndType(uri, if (isVideo) "video/*" else "image/*")
                .putExtra("comparison", (if (uri == original) ready else original)?.toString()))
        })
        panel.addView(HorizontalScrollView(camera).apply { addView(choices) })
        picture.setOnClickListener { picture.scaleType = if(picture.scaleType==ImageView.ScaleType.FIT_CENTER) ImageView.ScaleType.CENTER_CROP else ImageView.ScaleType.FIT_CENTER }
        root.addView(panel,FrameLayout.LayoutParams(-2,-2))
        root.addOnLayoutChangeListener(resize)
        camera.onBackPressedDispatcher.addCallback(camera,back)
        layout()
        when {
            preferAnnotated && branded != null -> load(branded, "Camera burn-in", true)
            preferAnnotated && recognition != null -> load(recognition, "Boxes and names", true)
            else -> load(original, "Original", video)
        }
    }

    private fun layout() {
        if(root.width==0 || root.height==0) return
        val wide = root.width >= dp(600)
        val panelLeft = deck.left + deck.width/2 >= root.width/2
        val w = if(wide) root.width/2 else root.width
        val top = (root.rootWindowInsets?.systemWindowInsetTop ?: 0) + dp(6)
        val h = if(wide) root.height-top-dp(12) else minOf(root.height/2, (deck.top-top-dp(6)).coerceAtLeast(dp(100)))
        val nextGeometry=listOf(root.width,root.height,w,h,top,if(panelLeft) 1 else 0)
        if (geometry==nextGeometry) return
        geometry=nextGeometry
        val p = FrameLayout.LayoutParams(w-dp(12),h.coerceAtLeast(dp(100)),Gravity.TOP or if(panelLeft) Gravity.LEFT else Gravity.RIGHT)
        p.topMargin=top; p.leftMargin=dp(6); p.rightMargin=dp(6)
        panel.layoutParams=p
        val base=originalParams ?: return
        preview.layoutParams=FrameLayout.LayoutParams(base).apply {
            if(wide) { width=root.width-w; gravity=Gravity.TOP or if(panelLeft) Gravity.RIGHT else Gravity.LEFT }
        }
        panel.bringToFront()
    }

    private fun load(uri:Uri, label:String, video:Boolean) {
        current=uri; isVideo=video; title.text=label
        picture.scaleType=ImageView.ScaleType.FIT_CENTER
        picture.setImageDrawable(null)
        val inspect = inspectFormat && video
        format.visibility = if (inspect) View.VISIBLE else View.GONE
        if (inspect) format.text = "Checking saved video…"
        loadTask?.cancel(true)
        loadTask=worker.submit {
            if (inspect) {
                val details = HdrRecordingFile.inspect(camera.applicationContext, uri)
                camera.runOnUiThread {
                    if (panel.parent != null && current == uri) format.text = "Saved · $details"
                }
            }
            val frame=runCatching { thumbnail(uri,video) }.getOrNull()
            camera.runOnUiThread {
                if(panel.parent!=null && current==uri) {
                    picture.setImageBitmap(frame)
                    if(frame==null) title.text="$label · unavailable"
                }
            }
        }
    }

    private fun thumbnail(uri:Uri,video:Boolean):Bitmap? {
        if(Build.VERSION.SDK_INT>=29) return camera.contentResolver.loadThumbnail(uri,Size(1280,1280),null)
        if(video) {
            val reader=MediaMetadataRetriever()
            return try { reader.setDataSource(camera,uri); reader.getFrameAtTime(0) } finally { reader.release() }
        }
        val opts=BitmapFactory.Options().apply { inJustDecodeBounds=true }
        camera.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it,null,opts) }
        opts.inJustDecodeBounds=false
        opts.inSampleSize=1
        while(maxOf(opts.outWidth,opts.outHeight)/opts.inSampleSize>2048) opts.inSampleSize*=2
        return camera.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it,null,opts) }
    }

    fun close() {
        loadTask?.cancel(true); worker.shutdownNow(); back.remove()
        root.removeOnLayoutChangeListener(resize)
        if(panel.parent!=null) root.removeView(panel)
        originalParams?.let { preview.layoutParams=it }; originalParams=null
    }
    private fun dp(n:Int)=(n*camera.resources.displayMetrics.density).roundToInt()
    private fun button(name:String, click:()->Unit)=Button(camera).apply {
        text=name; isAllCaps=false; minHeight=dp(48); setOnClickListener { click() }
        DevelopUgandaBroadcastPresentation.workflowAction(this)
    }
}
