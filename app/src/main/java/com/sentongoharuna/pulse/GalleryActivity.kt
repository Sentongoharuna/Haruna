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
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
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
    private var player: ExoPlayer? = null
    private var saveBusy = false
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
                reference = uri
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
        comparisonMs = state?.getLong("comparisonMs") ?: 0L
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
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
        generation++
        frameJob?.cancel(true)
        releasePlayer()
        page = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.BLACK) }
        setContentView(page)
        ViewCompat.setOnApplyWindowInsetsListener(page) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        ViewCompat.requestApplyInsets(page)
        val header = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        header.addView(button("‹", "Back") { onBackPressedDispatcher.onBackPressed() }, dp(48), -2)
        heading = label(item?.let(::nameOf) ?: "Gallery").apply {
            isSingleLine = true
            ellipsize = TextUtils.TruncateAt.MIDDLE
            gravity = Gravity.CENTER
        }
        header.addView(heading, weight())
        header.addView(button("Browse") { browse() })
        page.addView(header)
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
        strip = LinearLayout(this).apply {
            tag = "gallery_actions"
            gravity = Gravity.CENTER
            background = shape(0xCD191C20.toInt(), 0x6679838C)
            setPadding(dp(4), dp(3), dp(4), dp(3))
        }
        for (option in Action.entries) {
            val cell = button(option.label) { choose(option) }.apply { tag = "gallery_" + option.name.lowercase() }
            strip.addView(cell, weight())
        }
        val width = minOf(dp(360), (resources.displayMetrics.widthPixels - dp(24)).coerceAtLeast(dp(180)))
        body.addView(strip, FrameLayout.LayoutParams(width, -2, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply { bottomMargin = dp(10) })
        markSelection()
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
                startActivity(Intent.createChooser(send, "Share " + if (video) "clip" else "photo"))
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
            cell.background = shape(if (selected) 0x463D4851 else Color.TRANSPARENT,
                if (selected) 0xFFE2E7EA.toInt() else Color.TRANSPARENT)
        }
    }

    private fun showVideo(uri: Uri) {
        val surface = PlayerView(this).apply {
            tag = "gallery_player"
            setPadding(0, 0, 0, dp(72))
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
        toolsRow.addView(button("Change reference") { pickReference.launch(arrayOf(if (video) "video/*" else "image/*")) })
        val panel = LinearLayout(this).apply {
            orientation = if (resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE)
                LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
            setPadding(0, 0, 0, dp(68))
        }
        body.addView(panel)
        fun pane(title: String, uri: Uri): ImageView {
            val frame = FrameLayout(this)
            val params = if (panel.orientation == LinearLayout.HORIZONTAL) LinearLayout.LayoutParams(0, -1, 1f)
                else LinearLayout.LayoutParams(-1, 0, 1f)
            panel.addView(frame, params)
            val image = picture(title)
            frame.addView(image)
            frame.addView(label(title + " · " + nameOf(uri)).apply {
                textSize = 12f
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.MIDDLE
                setBackgroundColor(0xB0181B1E.toInt())
                setPadding(dp(8), dp(3), dp(8), dp(3))
            }, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.START))
            return image
        }
        val images = listOf(pane("Selected", left), pane("Reference", right))
        if (!video) {
            loadFrames({ listOf(decodePhoto(left, 1440), decodePhoto(right, 1440)) }, images)
            return
        }
        val scrub = SeekBar(this).apply { tag = "gallery_time"; contentDescription = "Comparison time"; isEnabled = false; minimumHeight = dp(48) }
        toolsRow.addView(scrub, weight())
        val stamp = label("").apply { textSize = 13f; setPadding(dp(4), 0, dp(8), 0) }
        toolsRow.addView(stamp)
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

    private fun saveCopy(destination: Uri) {
        val source = item ?: return
        if (destination == source) { message("Choose a different file for the copy"); return }
        val turns = quarterTurns
        saveBusy = true
        heading.text = "Saving copy…"
        // Complete the write across Activity recreation, then refresh only the Activity that requested it.
        val app = applicationContext
        worker.execute {
            val saved = runCatching {
                val bitmap = rotated(app.decodePhoto(source, 4096), turns)
                try {
                    requireNotNull(app.contentResolver.openOutputStream(destination, "wt")).use {
                        check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
                    }
                } finally { bitmap.recycle() }
            }
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                saveBusy = false
                if (saved.isSuccess) {
                    retain(destination)
                    reference = source
                    item = destination
                    mime = "image/png"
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
        text = value; contentDescription = description; isAllCaps = false; textSize = 15f
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        setTextColor(Color.WHITE); setBackgroundColor(Color.TRANSPARENT)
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
        if (!saveBusy) draw()
    }
    override fun onStop() { player?.pause(); super.onStop() }
    override fun onSaveInstanceState(out: Bundle) {
        super.onSaveInstanceState(out)
        out.putString("item", item?.toString()); out.putString("mime", mime)
        out.putString("reference", reference?.toString()); out.putString("action", action?.name)
        out.putInt("turns", quarterTurns); out.putLong("position", player?.currentPosition ?: position)
        out.putLong("comparisonMs", comparisonMs)
    }
    override fun onDestroy() { generation++; frameJob?.cancel(true); releasePlayer(); worker.shutdown(); super.onDestroy() }
}
