package com.sentongoharuna.pulse

import android.content.ClipData
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import java.util.concurrent.Executors
import java.util.concurrent.Future
import kotlin.math.roundToInt

class GalleryActivity : AppCompatActivity() {
    private enum class Action(val label: String) { EDIT("Edit"), COMPARE("Compare"), SHARE("Share") }

    private var item: Uri? = null
    private var mime = ""
    private var reference: Uri? = null
    private var action: Action? = null
    private var quarterTurns = 0
    private var position = 0L
    private var comparisonMs = 0L
    private var referenceFirst = false
    private var wipePhotos = false
    private var wipePercent = 50
    private var photoZoom=1f
    private var photoX=.5f
    private var photoY=.5f
    private fun resetPhotoCrop() { photoZoom=1f; photoX=.5f; photoY=.5f; wipePhotos=false; wipePercent=50 }
    private var player: ExoPlayer? = null
    private var lensCard: TextView?=null
    private var lensTimer: CameraOptionTimeout?=null
    private var saveBusy = false
    private var panel972:TonePanel972?=null
    private val recipes972 by lazy{duSharedPreferences("du.photo972",0)}
    private var grade972:MonitorCube942?=null
    private val jpeg972=registerForActivityResult(ActivityResultContracts.CreateDocument("image/jpeg")){u->
        if(u!=null&&grade972!=null)saveCopy(u,grade972,true)
        grade972=null
    }
    private val heif972=registerForActivityResult(ActivityResultContracts.CreateDocument("image/heic")){u->
        if(u!=null&&grade972!=null)saveCopy(u,grade972,heic=true)
        grade972=null
    }
    private val png972=registerForActivityResult(ActivityResultContracts.CreateDocument("image/png")){u->
        if(u!=null&&grade972!=null)saveCopy(u,grade972)
        grade972=null
    }
    override fun onActivityResult(req:Int,result:Int,data:Intent?){
        super.onActivityResult(req,result,data)
        panel972?.receive(req,result,data)
    }
    private fun curves972(){
        val u=item?:return
        if(video){player?.pause();Studio943.open(this,u,film=true);return}
        if(saveBusy||panel972!=null)return
        val turns=quarterTurns
        val key=android.net.Uri.encode(u.toString())
        val old=runCatching{Tone972.decode(recipes972.getString(key,"")!!)}.getOrDefault(Tone972.base())
        worker.execute{
            val b=runCatching{rotated(decodePhoto(u,960),turns)}.getOrNull()
            runOnUiThread{
                if(isDestroyed||item!=u||panel972!=null)return@runOnUiThread
                if(b==null){message("Could not decode image");return@runOnUiThread}
                panel972=TonePanel972(this,old,null,{b},null){p,table->
                    panel972=null
                    if(p!=null&&table!=null){
                        recipes972.edit().putString(key,Tone972.encode(p)).apply()
                        android.app.AlertDialog.Builder(this).setTitle("Grade saved · copy up to 4096 px")
                            .setItems(listOfNotNull("JPEG · 97%","PNG · lossless","Keep recipe only",if(android.os.Build.VERSION.SDK_INT>=28)"HEIF · 95% · requires encoder" else null).toTypedArray()){_,i->
                                if(i!=2){
                                    grade972=table
                                    when(i){0->jpeg972.launch("DU-Grade.jpg");1->png972.launch("DU-Grade.png");3->heif972.launch("DU-Grade.heic")}
                                }
                            }.show()
                    }
                }.also{it.show()}
            }
        }
    }
    private var generation = 0
    private val worker = Executors.newSingleThreadExecutor()
    private var frameJob: Future<*>? = null
    private lateinit var page: LinearLayout
    private lateinit var heading: TextView
    private lateinit var body: FrameLayout
    private lateinit var toolsRow: LinearLayout
    private lateinit var strip: LinearLayout
    private val video get() = mime.startsWith("video/")
    private val comparing get() = action == Action.COMPARE && reference != null

    private val pickItem = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val type = mediaType(uri)
            if (type.startsWith("image/") || type.startsWith("video/")) {
                retain(uri)
                releasePlayer()
                item = uri
                mime = type
                reference = null
                referenceFirst = false
                resetPhotoCrop()
                action = null
                position = 0
                quarterTurns = 0
                draw()
            } else message("Choose a photo or video clip")
        }
    }
    private val pickReference = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (::strip.isInitialized) markSelection()
        if (uri != null) {
            if (uri == item || mediaType(uri).substringBefore('/') != mime.substringBefore('/')) {
                message(if (video) "Choose a different clip" else "Choose a different photo")
            } else {
                retain(uri)
                resetPhotoCrop()
                reference = uri
                referenceFirst = false
                comparisonMs = player?.currentPosition ?: position
                quarterTurns = 0
                action = Action.COMPARE
                draw()
            }
        }
    }
    private val createCopy = registerForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        if (uri != null) saveCopy(uri)
    }

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        item = state?.getString("item")?.let(Uri::parse) ?: intent.data
        mime = state?.getString("mime") ?: item?.let { mediaType(it, intent.type) }.orEmpty()
        reference = (if (state != null) state.getString("reference") else intent.getStringExtra("comparison"))?.let(Uri::parse)
        action = state?.getString("action")?.let(Action::valueOf)
        quarterTurns = state?.getInt("turns") ?: 0
        position = state?.getLong("position") ?: 0L
        referenceFirst = state?.getBoolean("referenceFirst") ?: false
        wipePhotos = state?.getBoolean("wipePhotos") ?: false
        wipePercent = (state?.getInt("wipePercent", 50) ?: 50).coerceIn(0, 100)
        comparisonMs = state?.getLong("comparisonMs") ?: 0L
        photoZoom=state?.getFloat("photoZoom",1f) ?: 1f
        photoX=state?.getFloat("photoX",.5f) ?: .5f; photoY=state?.getFloat("photoY",.5f) ?: .5f
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if(panel972!=null){panel972?.close(false);return}
                if (saveBusy) return
                if (comparing || action == Action.EDIT && !video) {
                    quarterTurns = 0
                    action = null
                    draw()
                } else finish()
            }
        })
        draw()
        if (item == null && state == null) browse()
    }

    private fun draw() {
        hideLensCard()
        generation++
        frameJob?.cancel(true)
        releasePlayer()
        page = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(DevelopUgandaFivemods8Theme.surface) }
        setContentView(page)
        val header = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(6), dp(5), dp(6), dp(5))
            if(Glass93.on(context))background=Island89.header(context)else setBackgroundColor(DevelopUgandaFivemods8Theme.surfaceRaised)
        }
        header.addView(button("‹", "Back") { onBackPressedDispatcher.onBackPressed() }, dp(48), -2)
        header.addView(label(if (item == null) "Gallery" else if (video) "Gallery · Video" else "Gallery · Photo").apply {
            tag = "du_page_title"
            if(Glass93.on(context))Finish09.header(this,this@GalleryActivity,"Gallery")
            WorkflowMenuStyle.heading(this, compact = true)
            setPadding(dp(8), 0, dp(4), 0)
        }, weight())
        if(item!=null)header.addView(button("Curves"){curves972()})
        header.addView(button("Browse") { browse() })
        LiveCoach.addHelp(this, header)
        page.addView(header)
        heading = label(item?.let(::nameOf).orEmpty()).apply {
            tag = "gallery_filename"
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            WorkflowMenuStyle.description(this)
        }
        if (item != null) {
            val fileRow = LinearLayout(this).apply {
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(12), 0, dp(8), 0)
                addView(heading, weight())
                if (!video) addView(button("Lens", "Show saved capture lens") { showLensCard() }.apply { tag = "gallery_lens" })
            }
            page.addView(fileRow)
        }
        toolsRow = LinearLayout(this).apply { gravity = Gravity.CENTER; visibility = View.GONE }
        page.addView(toolsRow)
        body = FrameLayout(this).apply { tag = "gallery_media" }
        page.addView(body, LinearLayout.LayoutParams(-1, 0, 1f))
        val uri = item
        if (uri == null) {
            body.addView(button("Choose photo or clip") { browse() }, FrameLayout.LayoutParams(-2, -2, Gravity.CENTER))
            return
        }
        if (comparing) showComparison(uri, requireNotNull(reference))
        else if (video) showVideo(uri)
        else {
            val image = picture("Selected photo")
            body.addView(image, FrameLayout.LayoutParams(-1, -1))
            val turns = quarterTurns
            loadFrames({ listOf(rotated(decodePhoto(uri, 2048), turns)) }, listOf(image))
            if (action == Action.EDIT) {
                toolsRow.visibility = View.VISIBLE
                toolsRow.addView(button("Rotate 90°") {
                    quarterTurns = (quarterTurns + 1) % 4
                    draw()
                })
                toolsRow.addView(button("Save copy", "Save rotated PNG copy, up to 4096 pixels") {
                    createCopy.launch(nameOf(uri).substringBeforeLast('.').take(80) + "-edit.png")
                }.apply { isEnabled = quarterTurns != 0 })
            }
        }
        strip = object : LinearLayout(this) {
            override fun onMeasure(widthSpec: Int, heightSpec: Int) {
                val width = minOf(dp(480), MeasureSpec.getSize(widthSpec))
                super.onMeasure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY), heightSpec)
            }
        }.apply {
            tag = "gallery_actions"
            gravity = Gravity.CENTER
            background = shape(DevelopUgandaFivemods8Theme.surfaceScrim(238), DevelopUgandaFivemods8Theme.outline)
            setPadding(dp(4), dp(3), dp(4), dp(3))
        }
        for (option in Action.entries) {
            val cell = button(option.label) { choose(option) }.apply { tag = "gallery_" + option.name.lowercase() }
            cell.studioIcon(when (option) {
                Action.EDIT -> R.drawable.studio_edit
                Action.COMPARE -> R.drawable.studio_compare
                Action.SHARE -> R.drawable.studio_share
            }, above = true)
            cell.setPadding(dp(3), dp(5), dp(3), dp(5))
            strip.addView(cell, weight())
        }
        val dock = FrameLayout(this).apply {
            tag = "gallery_dock"
            setPadding(dp(6), dp(3), dp(6), dp(3))
            setBackgroundColor(DevelopUgandaFivemods8Theme.surface)
        }
        dock.addView(strip, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER))
        page.addView(dock, LinearLayout.LayoutParams(-1, -2))
        markSelection()
    }

    private fun hideLensCard() {
        lensTimer?.stop(); lensTimer=null
        lensCard?.let { (it.parent as? FrameLayout)?.removeView(it) }; lensCard=null
    }

    private fun showLensCard() {
        if (lensCard!=null) { hideLensCard(); return }
        val photo=item ?: return
        val other=reference.takeIf { comparing }
        val first = if (referenceFirst && other != null) other else photo
        val second = if (referenceFirst && other != null) photo else other
        val card=label("Reading capture lens…").apply {
            tag="gallery_lens_reading"; setPadding(dp(12),dp(8),dp(12),dp(8))
            background=shape(0xEB191C20.toInt(),0x7798A5AD)
            setOnClickListener { hideLensCard() }
        }
        lensCard=card
        body.addView(card,FrameLayout.LayoutParams(-1,-2,Gravity.TOP))
        worker.execute {
            val a=CaptureLens.read(this,first,nameOf(first))
            val details=if(second==null) a else "Top / left · $a\nBottom / right · " + CaptureLens.read(this,second,nameOf(second))
            runOnUiThread {
                if(!isDestroyed && lensCard===card) {
                    card.text=details
                    lensTimer=CameraOptionTimeout.watch(card,window,::hideLensCard)
                }
            }
        }
    }

    private fun choose(next: Action) {
        val uri = item ?: return
        if (saveBusy) return
        when (next) {
            Action.EDIT -> {
                action = next
                draw()
                if (video) startActivity(Intent(this, DevelopUgandaEditorActivity::class.java)
                    .putExtra("develop_uganda_edit_uri", uri.toString()))
            }
            Action.COMPARE -> {
                if (!video && reference==null) reference=ZoomBurst.partner(this,nameOf(uri))
                if (reference == null) {
                    markSelection(Action.COMPARE)
                    pickReference.launch(arrayOf(if (video) "video/*" else "image/*"))
                } else {
                    if (!comparing) comparisonMs = player?.currentPosition ?: position
                    action = next
                    quarterTurns = 0
                    draw()
                }
            }
            Action.SHARE -> {
                if (uri.scheme != "content") { message("Open the saved item with Browse to share it"); return }
                action = next
                quarterTurns = 0
                draw()
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = mediaType(uri, mime)
                    putExtra(Intent.EXTRA_STREAM, uri)
                    clipData = ClipData.newRawUri("Selected media", uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                android.app.AlertDialog.Builder(this).setTitle(if(video)"Share video" else "Share photo")
                    .setItems(arrayOf("DU Messages  ·  Original quality","Other apps")){_,which->
                        if(which==0)startActivity(Chat86Activity.open(this).putExtra("media86",uri))
                        else startActivity(Intent.createChooser(send,"Share original"))
                    }.setNegativeButton("Cancel",null).show()
            }
        }
    }

    private fun markSelection(selection: Action? = action) {
        for (i in Action.entries.indices) {
            val option = Action.entries[i]
            val cell = strip.getChildAt(i) as Button
            val selected = option == selection
            cell.isSelected = selected
            cell.text = if (selected) "✓ " + option.label else option.label
            cell.contentDescription = option.label
            StudioCardStyle.bind(cell, StudioCardStyle.Role.ROUTE, active = selected)
        }
    }

    private fun showVideo(uri: Uri) {
        val surface = PlayerView(this).apply {
            tag = "gallery_player"
            setPadding(0, 0, 0, 0)
        }
        body.addView(surface)
        val exo = ExoPlayer.Builder(this).build()
        player = exo
        surface.player = exo
        exo.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) { message("This clip could not be played") }
        })
        exo.setMediaItem(MediaItem.fromUri(uri))
        exo.seekTo(position)
        exo.prepare()
    }

    private fun showComparison(left: Uri, right: Uri) {
        toolsRow.visibility = View.VISIBLE
        toolsRow.orientation = LinearLayout.VERTICAL
        val commands = LinearLayout(this).apply { gravity = Gravity.CENTER }
        toolsRow.addView(commands, LinearLayout.LayoutParams(-1, -2))
        commands.addView(button("Change reference") { pickReference.launch(arrayOf(if (video) "video/*" else "image/*")) })
        val panel = GalleryComparisonPanes(this).apply {
            tag = "gallery_compare_panes"
            orientation = LinearLayout.VERTICAL
            showDividers = LinearLayout.SHOW_DIVIDER_MIDDLE
            dividerDrawable = GradientDrawable().apply {
                setColor(DevelopUgandaFivemods8Theme.outline)
                setSize(dp(1), dp(1))
            }
        }
        body.addView(panel, FrameLayout.LayoutParams(-1, -1))
        fun pane(title: String, uri: Uri): ImageView {
            val frame = FrameLayout(this)
            val params = if (panel.orientation == LinearLayout.HORIZONTAL) LinearLayout.LayoutParams(0, -1, 1f)
                else LinearLayout.LayoutParams(-1, 0, 1f)
            panel.addView(frame, params)
            val image = picture(title)
            frame.addView(image)
            frame.addView(label(title + " · " + nameOf(uri)).apply {
                tag = "gallery_pane_label"
                textSize = 12f
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.MIDDLE
                setBackgroundColor(0xB0181B1E.toInt())
                setPadding(dp(8), dp(3), dp(8), dp(3))
            }, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.START))
            return image
        }
        val pair = !video && ZoomBurst.partner(this,nameOf(left))==right
        fun title(uri:Uri, fallback:String) = if (!pair) fallback else if (nameOf(uri).endsWith("_Original.jpg")) "Sharpest original" else "Combined"
        val images = listOf(pane(title(left,"Selected"), left), pane(title(right,"Reference"), right))
        fun swapPanes() {
            val first = panel.getChildAt(0)
            val params = first.layoutParams
            panel.removeViewAt(0)
            panel.addView(first, params)
        }
        if (referenceFirst) swapPanes()
        val swap = button("Swap", "Swap comparison order") {
            hideLensCard()
            swapPanes()
            referenceFirst = !referenceFirst
            panel.announceForAccessibility(if (referenceFirst) "Reference first" else "Selected item first")
        }.apply { tag = "gallery_compare_swap" }
        commands.addView(swap)
        if (!video) {
            val divider = SeekBar(this).apply {
                tag = "gallery_wipe_position"
                contentDescription = "Photo comparison divider"
                max = 100
                progress = wipePercent
                minimumHeight = dp(48)
            }
            val mode = button("Wipe", "Switch photo comparison layout") {
                wipePhotos = !wipePhotos
                panel.wipeEnabled = wipePhotos
                divider.visibility = if (wipePhotos) View.VISIBLE else View.GONE
                val toggle = commands.findViewWithTag<Button>("gallery_wipe")
                toggle.text = if (wipePhotos) "Split" else "Wipe"
                toggle.contentDescription = if (wipePhotos) "Show both photo panes" else "Overlay photos with a draggable divider"
            }.apply {
                tag = "gallery_wipe"
                text = if (wipePhotos) "Split" else "Wipe"
                contentDescription = if (wipePhotos) "Show both photo panes" else "Overlay photos with a draggable divider"
            }
            commands.addView(mode)
            toolsRow.addView(divider, LinearLayout.LayoutParams(-1, -2))
            divider.visibility = if (wipePhotos) View.VISIBLE else View.GONE
            panel.wipeEnabled = wipePhotos
            panel.percent = wipePercent
            panel.onDrag = { value -> divider.progress = value }
            divider.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onStartTrackingTouch(bar: SeekBar) = Unit
                override fun onStopTrackingTouch(bar: SeekBar) = Unit
                override fun onProgressChanged(bar: SeekBar, value: Int, user: Boolean) {
                    wipePercent = value
                    panel.percent = value
                }
            })
            bindPhotoComparison(left, right, images, commands)
            return
        }
        val scrub = SeekBar(this).apply { tag = "gallery_time"; contentDescription = "Comparison time"; isEnabled = false; minimumHeight = dp(48) }
        val timeline = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        toolsRow.addView(timeline, LinearLayout.LayoutParams(-1, -2))
        timeline.addView(scrub, weight())
        val stamp = label("").apply { textSize = 13f; setPadding(dp(4), 0, dp(8), 0) }
        timeline.addView(stamp)
        fun frames() {
            val ms = comparisonMs
            stamp.text = "%.1fs".format(java.util.Locale.getDefault(), ms / 1000.0)
            loadFrames({ listOf(frameAt(left, ms), frameAt(right, ms)) }, images)
        }
        val ticket = generation
        worker.execute {
            val duration = runCatching { minOf(duration(left), duration(right)) }.getOrDefault(0L)
            runOnUiThread {
                if (generation != ticket || isDestroyed) return@runOnUiThread
                if (duration <= 0L) { message("Could not read a comparison clip"); return@runOnUiThread }
                scrub.max = (duration - 1).coerceIn(0, Int.MAX_VALUE.toLong()).toInt()
                comparisonMs = comparisonMs.coerceIn(0, scrub.max.toLong())
                scrub.progress = comparisonMs.toInt()
                scrub.isEnabled = true
                frames()
                scrub.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onStartTrackingTouch(bar: SeekBar) = Unit
                    override fun onStopTrackingTouch(bar: SeekBar) = Unit
                    override fun onProgressChanged(bar: SeekBar, value: Int, user: Boolean) {
                        if (user) { comparisonMs = value.toLong(); frames() }
                    }
                })
            }
        }
    }

    private fun bindPhotoComparison(left: Uri, right: Uri, images: List<ImageView>, commands: LinearLayout) {
        lateinit var magnify: Button
        fun refresh() {
            val z=photoZoom; val x=photoX; val y=photoY
            magnify.text=MainZoomReading.ratio(z)
            magnify.contentDescription="Comparison magnification, ${magnify.text}. Tap to change."
            loadFrames({
                val a=compareCrop(left,z,x,y)
                try { listOf(a,compareCrop(right,z,x,y)) } catch (failure: Exception) { a.recycle(); throw failure }
            },images)
        }
        fun constrain() {
            val half=.5f/photoZoom
            photoX=photoX.coerceIn(half,1f-half); photoY=photoY.coerceIn(half,1f-half)
        }
        magnify=button("") {
            photoZoom=when { photoZoom<1.99f -> 2f; photoZoom<3.99f -> 4f; photoZoom<7.99f -> 8f; else -> 1f }
            constrain(); refresh()
        }.apply { tag="gallery_compare_zoom" }
        commands.addView(magnify)
        for (image in images) {
            var lastX=0f; var lastY=0f; var dirty=false
            val scale=android.view.ScaleGestureDetector(this,object : android.view.ScaleGestureDetector.SimpleOnScaleGestureListener(){
                override fun onScale(d:android.view.ScaleGestureDetector):Boolean {
                    photoZoom=(photoZoom*d.scaleFactor).coerceIn(1f,8f); constrain(); dirty=true; return true
                }
            })
            image.setOnTouchListener { _, event ->
                scale.onTouchEvent(event)
                when(event.actionMasked) {
                    android.view.MotionEvent.ACTION_DOWN -> { dirty=false; lastX=event.x; lastY=event.y }
                    android.view.MotionEvent.ACTION_POINTER_UP -> {
                        val index=if (event.actionIndex==0) 1 else 0
                        lastX=event.getX(index); lastY=event.getY(index)
                    }
                    android.view.MotionEvent.ACTION_MOVE -> if (!scale.isInProgress && event.pointerCount==1 && photoZoom>1) {
                        val drawable=image.drawable
                        if (drawable!=null) {
                            val fit=minOf(image.width.toFloat()/drawable.intrinsicWidth,image.height.toFloat()/drawable.intrinsicHeight)
                            photoX+=(lastX-event.x)/(drawable.intrinsicWidth*fit*photoZoom).coerceAtLeast(1f)
                            photoY+=(lastY-event.y)/(drawable.intrinsicHeight*fit*photoZoom).coerceAtLeast(1f)
                            constrain(); dirty=true
                        }
                        lastX=event.x; lastY=event.y
                    }
                    android.view.MotionEvent.ACTION_UP -> if (dirty) refresh() else image.performClick()
                }
                true
            }
        }
        refresh()
    }

    private fun loadFrames(read: () -> List<Bitmap>, images: List<ImageView>) {
        frameJob?.cancel(true)
        val ticket = ++generation
        frameJob = worker.submit {
            val result = runCatching(read)
            runOnUiThread {
                if (ticket != generation || isDestroyed) {
                    result.getOrNull()?.forEach(Bitmap::recycle)
                } else result.onSuccess { frames ->
                    images.zip(frames).forEach { (view, bitmap) -> view.setImageBitmap(bitmap) }
                }.onFailure { message("Could not open the selected media") }
            }
        }
    }

    private fun <T> readClip(uri: Uri, read: (MediaMetadataRetriever) -> T): T {
        val metadata = MediaMetadataRetriever()
        try { metadata.setDataSource(this, uri); return read(metadata) }
        finally { metadata.release() }
    }
    private fun duration(uri: Uri) = readClip(uri) {
        it.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
    }
    private fun frameAt(uri: Uri, ms: Long) = readClip(uri) { reader ->
        val option = MediaMetadataRetriever.OPTION_CLOSEST
        if (Build.VERSION.SDK_INT >= 27) requireNotNull(reader.getScaledFrameAtTime(ms * 1000, option, 1080, 1080))
        else requireNotNull(reader.getFrameAtTime(ms * 1000, option))
    }

    private fun rotated(bitmap: Bitmap, turns: Int): Bitmap {
        if (turns == 0) return bitmap
        val rotation = Matrix().apply { setRotate(turns * 90f) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, rotation, true).also {
            if (it !== bitmap) bitmap.recycle()
        }
    }

    private fun saveCopy(destination: Uri,table:MonitorCube942?=null,jpeg:Boolean=false,heic:Boolean=false) {
        val source = item ?: return
        if (destination == source) { message("Choose a different file for the copy"); return }
        val turns = quarterTurns
        saveBusy = true
        heading.text = "Saving copy…"
        // Complete the write across Activity recreation, then refresh only the Activity that requested it.
        val app = applicationContext
        worker.execute {
            val saved = runCatching {
                val original=rotated(app.decodePhoto(source,4096),turns)
                val bitmap=if(table==null)original else original.copy(Bitmap.Config.ARGB_8888,true).also{original.recycle()}
                try {
                    if(table!=null){
                        val line=IntArray(bitmap.width)
                        for(y in 0 until bitmap.height){
                            bitmap.getPixels(line,0,line.size,0,y,line.size,1)
                            for(x in line.indices)line[x]=(line[x] and -0x1000000) or (table.pixel(line[x]) and 0xffffff)
                            bitmap.setPixels(line,0,line.size,0,y,line.size,1)
                        }
                    }
                    requireNotNull(app.contentResolver.openOutputStream(destination, "wt")).use {
                        if(heic&&android.os.Build.VERSION.SDK_INT>=28){
                            PhotoHeif972.write(app,bitmap,it)
                        }else check(bitmap.compress(if(jpeg)Bitmap.CompressFormat.JPEG else Bitmap.CompressFormat.PNG,97,it))
                    }
                } finally { bitmap.recycle() }
            }
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                saveBusy = false
                if (saved.isSuccess) {
                    retain(destination)
                    resetPhotoCrop()
                    referenceFirst = false
                    reference = source
                    item = destination
                    mime = if(heic)"image/heic" else if(jpeg)"image/jpeg" else "image/png"
                    quarterTurns = 0
                    action = null
                    draw()
                    message("Edited copy saved")
                } else { heading.text = nameOf(source); message("Could not save the edited copy") }
            }
        }
    }

    private fun browse() { if (!saveBusy) pickItem.launch(arrayOf("image/*", "video/*")) }
    private fun retain(uri: Uri) {
        runCatching { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
    }
    private fun mediaType(uri: Uri, fallback: String? = null): String =
        runCatching { contentResolver.getType(uri) }.getOrNull() ?: fallback.orEmpty()
    private fun nameOf(uri: Uri): String = runCatching {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        }
    }.getOrNull() ?: uri.lastPathSegment ?: "Gallery"
    private fun picture(label: String) = ImageView(this).apply {
        scaleType = ImageView.ScaleType.FIT_CENTER
        contentDescription = label
        tag = "gallery_image_" + label
    }
    private fun label(value: String) = TextView(this).apply {
        text = value; textSize = 16f; setTextColor(Color.WHITE)
    }
    private fun button(value: String, description: String = value, click: () -> Unit) = Button(this).apply {
        text = value; contentDescription = description
        DevelopUgandaBroadcastPresentation.workflowAction(this)
        minHeight = dp(48); minWidth = dp(48); minimumWidth = dp(48)
        setPadding(dp(8), 0, dp(8), 0)
        setOnClickListener { if (!saveBusy) click() }
    }
    private fun shape(color: Int, outline: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(24).toFloat(); setStroke(dp(1), outline)
    }
    private fun weight() = LinearLayout.LayoutParams(0, -2, 1f)
    private fun dp(n: Int) = (n * resources.displayMetrics.density).roundToInt()
    private fun message(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
    private fun releasePlayer() {
        player?.let { position = it.currentPosition; it.release() }
        player = null
    }
    override fun onConfigurationChanged(config: android.content.res.Configuration) {
        super.onConfigurationChanged(config)
        if (!saveBusy) {
            val reopen=lensCard!=null
            draw()
            if (reopen) showLensCard()
        }
    }
    override fun onStop() { player?.pause(); super.onStop() }
    override fun onSaveInstanceState(out: Bundle) {
        out.putFloat("photoZoom",photoZoom); out.putFloat("photoX",photoX); out.putFloat("photoY",photoY)
        super.onSaveInstanceState(out)
        out.putString("item", item?.toString()); out.putString("mime", mime)
        out.putString("reference", reference?.toString()); out.putString("action", action?.name)
        out.putInt("turns", quarterTurns); out.putLong("position", player?.currentPosition ?: position)
        out.putBoolean("referenceFirst", referenceFirst)
        out.putBoolean("wipePhotos", wipePhotos); out.putInt("wipePercent", wipePercent)
        out.putLong("comparisonMs", comparisonMs)
    }
    override fun onDestroy() { panel972?.dispose();generation++; frameJob?.cancel(true); releasePlayer(); worker.shutdown(); super.onDestroy() }
}

@androidx.annotation.RequiresApi(28)
private object PhotoHeif972 {
    fun write(app:android.content.Context,bitmap:Bitmap,out:java.io.OutputStream){
        val tmp=java.io.File.createTempFile("du-grade",".heic",app.cacheDir)
        try {
            val writer=androidx.heifwriter.HeifWriter.Builder(tmp.path,bitmap.width,bitmap.height,
                androidx.heifwriter.HeifWriter.INPUT_MODE_BITMAP).setQuality(95).build()
            try{writer.start();writer.addBitmap(bitmap);writer.stop(30000)}finally{writer.close()}
            check(tmp.length()>0)
            tmp.inputStream().use{src->src.copyTo(out)}
        }finally{tmp.delete()}
    }
}
