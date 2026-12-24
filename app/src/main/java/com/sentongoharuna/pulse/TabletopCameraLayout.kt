package com.sentongoharuna.pulse

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Size
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.video.AudioStats
import androidx.camera.view.PreviewView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import java.util.concurrent.Executors
import java.util.concurrent.Future
import kotlin.math.roundToInt

/** Reflows the existing preview and transport without replacing their camera or recording session. */
internal class TabletopCameraLayout(
    private val activity: AppCompatActivity,
    private val camera: FrameLayout,
    private val preview: PreviewView,
    private val deck: LinearLayout,
    private val recording: () -> Boolean,
    private val micEnabled: () -> Boolean,
    private val entering: () -> Unit = {},
) : DefaultLifecycleObserver {
    private class Placement(val view: View) {
        val parent = view.parent as ViewGroup
        val index = parent.indexOfChild(view)
        val params = view.layoutParams
        fun restore() {
            (view.parent as? ViewGroup)?.removeView(view)
            parent.addView(view, index.coerceAtMost(parent.childCount), params)
        }
    }

    private val host = activity.findViewById<FrameLayout>(android.R.id.content)
    private val work = Executors.newSingleThreadExecutor()
    private val meter = TabletopMicMeter(activity)
    private val lastFrame = ImageView(activity).apply {
        scaleType = ImageView.ScaleType.CENTER_CROP
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }
    private val lastTitle = TextView(activity).apply {
        text = "Last clip"; setTextColor(Color.WHITE); textSize = 13f
    }
    private val last = LinearLayout(activity).apply {
        tag = "tabletop_last"; orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
        setPadding(dp(4), 0, dp(4), 0); minimumHeight = dp(48)
        addView(lastFrame, LinearLayout.LayoutParams(dp(42), dp(42)).apply { marginEnd = dp(5) })
        addView(lastTitle)
        setOnClickListener {
            val uri = clip ?: return@setOnClickListener
            if (!recording()) activity.startActivity(Intent(activity, GalleryActivity::class.java).setDataAndType(uri, "video/*"))
        }
    }
    private val gearSlot = FrameLayout(activity)
    private val deckSlot = FrameLayout(activity).apply { tag = "tabletop_deck_slot" }
    private val lower = ScrollView(activity).apply {
        tag = "tabletop_controls"; isFillViewport = true
        setBackgroundColor(Color.rgb(15, 20, 24))
        val column = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        val row = LinearLayout(activity).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(3), dp(8), dp(3))
        }
        row.addView(meter, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(last, LinearLayout.LayoutParams(-2, -2))
        row.addView(gearSlot, LinearLayout.LayoutParams(dp(78), dp(54)))
        column.addView(row)
        column.addView(Space(activity), LinearLayout.LayoutParams(1, 0, 1f))
        column.addView(deckSlot)
        addView(column)
    }

    private var state = DevelopUgandaResponsiveDeviceLayout.state(activity)
    private var deckPlacement: Placement? = null
    private var gearPlacement: Placement? = null
    private var navigation: View? = null
    private var navigationOffset = 0f
    private var status: View? = null
    private var statusVisibility = View.VISIBLE
    private var originalHeight = -1
    private var previewParams: FrameLayout.LayoutParams? = null
    private var previewZ = 0f
    private var previewScale = preview.scaleType
    fun changeFraming(scale:PreviewView.ScaleType) {
        previewScale=scale
        if(!active)preview.scaleType=scale
    }
    private var clip: Uri? = null
    private var generation = 0
    private var clipJob: Future<*>? = null
    internal var active = false
        private set
    private var resumed = false
    private val resize = View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> layout() }
    private val observation = DevelopUgandaResponsiveDeviceLayout.observe(activity, ::applyWindow)

    init {
        gearSlot.setOnApplyWindowInsetsListener { _, insets -> insets.consumeSystemWindowInsets() }
        meter.setOnClickListener {
            if (resumed && active && !recording() && micEnabled()) meter.toggleCheck()
        }
        host.addOnLayoutChangeListener(resize)
        activity.lifecycle.addObserver(this)
        preview.previewStreamState.observe(activity) { if (active) placePicture() }
    }

    internal fun applyWindow(next: DevelopUgandaResponsiveDeviceLayout.WindowState) {
        state = next
        layout()
    }

    private fun layout() {
        if (host.height == 0) return
        val hinge = state.foldBounds
        val origin = IntArray(2).also(host::getLocationInWindow)
        val horizontal = hinge != null && state.posture == DevelopUgandaResponsiveDeviceLayout.Posture.TABLETOP &&
            state.foldAxis == DevelopUgandaResponsiveDeviceLayout.FoldAxis.HORIZONTAL
        val topEnd = (hinge?.top ?: 0) - origin[1]
        val lowerStart = (hinge?.bottom ?: 0) - origin[1]
        if (!horizontal || topEnd <= 0 || lowerStart >= host.height || lowerStart < topEnd) {
            if (active) leave()
            return
        }
        if (!active) enter()
        val top = camera.layoutParams as FrameLayout.LayoutParams
        if (top.height != topEnd) { top.height = topEnd; camera.layoutParams = top }
        val bottom = lower.layoutParams as FrameLayout.LayoutParams
        if (bottom.topMargin != lowerStart || bottom.height != host.height - lowerStart) {
            bottom.topMargin = lowerStart
            bottom.height = host.height - lowerStart
            lower.layoutParams = bottom
        }
    }

    private fun placePicture() {
        // Leave camera recovery messages visible while a stream is unavailable.
        preview.translationZ = if (preview.previewStreamState.value == PreviewView.StreamState.STREAMING) {
            val chrome = (0 until camera.childCount).map(camera::getChildAt).filter { it !== preview }
            maxOf(previewZ, (chrome.maxOfOrNull { it.z } ?: 0f) - preview.elevation + dp(2))
        } else previewZ
    }

    private fun enter() {
        entering()
        active = true
        originalHeight = camera.layoutParams.height
        previewParams = FrameLayout.LayoutParams(preview.layoutParams as FrameLayout.LayoutParams)
        preview.layoutParams = FrameLayout.LayoutParams(-1, -1)
        previewScale = preview.scaleType
        preview.scaleType = PreviewView.ScaleType.FIT_CENTER
        previewZ = preview.translationZ
        placePicture()
        navigation = deck.findViewWithTag("fivemods_8_icon_strip")
        navigation?.let { navigationOffset = it.translationY; it.translationY = 0f }
        deckPlacement = Placement(deck)
        camera.removeView(deck)
        deckSlot.addView(deck, FrameLayout.LayoutParams(-1, -2))
        val gear = host.findViewWithTag<View>("camera_mode_settings")
        if (gear != null) {
            gearPlacement = Placement(gear)
            (gear.parent as ViewGroup).removeView(gear)
            gearSlot.addView(gear, FrameLayout.LayoutParams(-1, dp(48), Gravity.CENTER))
        }
        status = camera.findViewWithTag("f12_status_strip")
        status?.let { statusVisibility = it.visibility; it.visibility = View.GONE }
        host.addView(lower, FrameLayout.LayoutParams(-1, 1, Gravity.TOP))
        ViewCompat.requestApplyInsets(lower)
        updateIdle()
        loadLast()
    }

    private fun leave() {
        active = false
        meter.stopCheck()
        generation++
        clipJob?.cancel(true)
        host.removeView(lower)
        navigation?.translationY = navigationOffset
        navigation = null
        deckPlacement?.restore(); deckPlacement = null
        gearPlacement?.restore(); gearPlacement = null
        status?.visibility = statusVisibility
        preview.translationZ = previewZ
        preview.scaleType = previewScale
        previewParams?.let { preview.layoutParams = it }; previewParams = null
        val top = camera.layoutParams as FrameLayout.LayoutParams
        top.height = originalHeight
        camera.layoutParams = top
        DevelopUgandaResponsiveDeviceLayout.applyDeckGeometry(activity, camera, deck, state)
        ViewCompat.requestApplyInsets(host)
    }

    fun beforeRecording() {
        meter.stopCheck()
        if (active) { meter.show("Starting", null); last.requires953("Stop recording and wait for a saved clip.").isEnabled = false }
    }

    fun levels(stats: AudioStats) {
        if (!active) return
        last.requires953("Stop recording and wait for a saved clip.").isEnabled = false
        when (stats.audioState) {
            AudioStats.AUDIO_STATE_ACTIVE -> meter.show("REC", stats.audioAmplitude.takeIf { it.isFinite() && it >= 0.0 })
            AudioStats.AUDIO_STATE_MUTED -> meter.show("Muted", null)
            AudioStats.AUDIO_STATE_DISABLED -> meter.show("Mic off", null)
            else -> meter.show("No input", null)
        }
    }

    fun finished(uri: Uri?) {
        if (active) {
            updateIdle()
            if (uri != null) loadLast(uri)
            else last.requires953("Stop recording and wait for a saved clip.").isEnabled = clip != null
        }
    }

    private fun updateIdle() {
        val ready = micEnabled() && activity.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        meter.idleLabel = if (ready) "Check mic" else if (!micEnabled()) "Mic off" else "Mic permission needed"
        if (!meter.checking) meter.show(if (recording()) "Recording" else meter.idleLabel, null)
    }

    private fun loadLast(saved: Uri? = null) {
        val ticket = ++generation
        clipJob?.cancel(true)
        clip = null
        last.requires953("Stop recording and wait for a saved clip.").isEnabled = false
        lastFrame.setImageDrawable(null)
        lastTitle.text = "Last clip"
        clipJob = work.submit {
            val uri = saved ?: runCatching { recentClip() }.getOrNull()
            val bitmap = uri?.let { runCatching { thumbnail(it) }.getOrNull() }
            activity.runOnUiThread {
                if (!active || ticket != generation) { bitmap?.recycle(); return@runOnUiThread }
                clip = uri
                lastFrame.setImageBitmap(bitmap)
                lastFrame.visibility = if (bitmap == null) View.GONE else View.VISIBLE
                lastTitle.text = if (uri == null) "No clips yet" else "Last clip"
                last.contentDescription = if (uri == null) "No clips yet" else "Open last recorded clip"
                last.requires953("Stop recording and wait for a saved clip.").isEnabled = uri != null && !recording()
            }
        }
    }

    private fun recentClip(): Uri? {
        val videos = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        val current = Build.VERSION.SDK_INT >= 29
        val where = if (current) "relative_path IN (?, ?) AND is_pending = 0 AND _display_name LIKE ?" else "_display_name LIKE ?"
        val args = if (current) arrayOf("Movies/develop.uganda/", "Movies/develop.uganda/Live/", "%_CLEAN.mp4") else arrayOf("%_CLEAN.mp4")
        return activity.contentResolver.query(videos, arrayOf("_id"), where, args, "date_added DESC, _id DESC")?.use {
            if (it.moveToFirst()) ContentUris.withAppendedId(videos, it.getLong(0)) else null
        }
    }

    private fun thumbnail(uri: Uri): Bitmap? {
        if (Build.VERSION.SDK_INT >= 29) return activity.contentResolver.loadThumbnail(uri, Size(128, 128), null)
        val reader = MediaMetadataRetriever()
        return try { reader.setDataSource(activity, uri); reader.getFrameAtTime(0) } finally { reader.release() }
    }

    override fun onResume(owner: LifecycleOwner) {
        resumed = true
        if (active) { updateIdle(); loadLast() }
    }
    override fun onPause(owner: LifecycleOwner) {
        resumed = false
        meter.stopCheck()
    }
    override fun onDestroy(owner: LifecycleOwner) {
        observation.close()
        host.removeOnLayoutChangeListener(resize)
        if (active) leave()
        work.shutdownNow()
    }
    private fun dp(value: Int) = (value * activity.resources.displayMetrics.density).roundToInt()
}
