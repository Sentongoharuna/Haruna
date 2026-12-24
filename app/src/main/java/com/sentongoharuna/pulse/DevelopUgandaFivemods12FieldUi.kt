package com.sentongoharuna.pulse

import android.Manifest
import android.animation.ValueAnimator
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.util.Locale
import kotlin.math.log10

/**
 * Observes the existing Camera2 capture callback and PreviewView stream state.
 * It adds no use case or surface.  Recovery invokes the Activity's existing
 * session binder and stops after two consecutive failed restarts.
 */
class DevelopUgandaFivemods12PreviewMonitor(
    private val activity: Activity,
    private val page: DevelopUgandaCameraPage,
    private val isRecording: () -> Boolean,
    private val restartSession: () -> Unit,
    private val reportState: (String, Boolean) -> Unit,
) {
    private val main = Handler(Looper.getMainLooper())
    @Volatile private var lastFrameElapsedMs = SystemClock.elapsedRealtime()
    @Volatile private var streamReportedIdle = false
    private var running = false
    private var retryCount = 0
    private var readyReported = false
    private var stoppedAfterFailures = false

    private val check = object : Runnable {
        override fun run() {
            if (!running) return
            val ageMs = SystemClock.elapsedRealtime() - lastFrameElapsedMs
            val stalled = streamReportedIdle || ageMs >= FRAME_TIMEOUT_MS
            if (stalled && !isRecording()) {
                if (retryCount < MAX_RESTARTS) {
                    retryCount += 1
                    lastFrameElapsedMs = SystemClock.elapsedRealtime()
                    streamReportedIdle = false
                    val reason = if (ageMs >= FRAME_TIMEOUT_MS) "NO NEW FRAMES" else "BLACK / IDLE PREVIEW"
                    reportState("$reason • RESTART $retryCount/$MAX_RESTARTS", true)
                    DevelopUgandaFiveModesDiagnostics.markPreviewRetry(activity, page, retryCount, MAX_RESTARTS)
                    DevelopUgandaFivemods12SessionLog.recordPreview(activity, page, reason, retryCount)
                    runCatching { restartSession() }.onFailure {
                        DevelopUgandaFivemods12SessionLog.recordError(activity, page, "PREVIEW RESTART", it)
                    }
                } else if (!stoppedAfterFailures) {
                    stoppedAfterFailures = true
                    reportState("PREVIEW UNAVAILABLE • STOPPED AFTER 2 RESTARTS", true)
                    DevelopUgandaFiveModesDiagnostics.markPreviewUnavailable(activity, page)
                    DevelopUgandaFivemods12SessionLog.recordPreview(activity, page, "STOPPED_AFTER_TWO_FAILURES", retryCount)
                }
            }
            main.postDelayed(this, CHECK_INTERVAL_MS)
        }
    }

    fun onFrame() {
        lastFrameElapsedMs = SystemClock.elapsedRealtime()
        streamReportedIdle = false
        if (!readyReported || retryCount > 0 || stoppedAfterFailures) {
            main.post {
                readyReported = true
                retryCount = 0
                stoppedAfterFailures = false
                reportState("PREVIEW READY", false)
                DevelopUgandaFiveModesDiagnostics.markPreviewReady(activity, page)
                DevelopUgandaFivemods12SessionLog.recordPreview(activity, page, "READY", 0)
            }
        }
    }

    fun onStreamState(state: PreviewView.StreamState) {
        streamReportedIdle = state != PreviewView.StreamState.STREAMING
        if (state == PreviewView.StreamState.STREAMING) onFrame()
    }

    fun start() {
        running = true
        lastFrameElapsedMs = SystemClock.elapsedRealtime()
        main.removeCallbacks(check)
        main.postDelayed(check, FRAME_TIMEOUT_MS)
    }

    fun stop() {
        running = false
        main.removeCallbacks(check)
    }

    companion object {
        const val MAX_RESTARTS = 2
        const val FRAME_TIMEOUT_MS = 4_500L
        private const val CHECK_INTERVAL_MS = 1_500L
    }
}

/**
 * The single camera-status owner for all five modes. The strip is screen-only:
 * outline and text over the preview, never a capture Effect or filled scrim.
 */
object DevelopUgandaFivemods12CameraShell {
    // Provider and transport queries can block in Binder. Keep one pending sample
    // at most per active controller. A later session must never reuse an old result.
    private val statusWorker = java.util.concurrent.Executors.newSingleThreadExecutor()

    class Controller internal constructor(
        private val activity: AppCompatActivity,
        private val page: DevelopUgandaCameraPage,
        preview: PreviewView,
        private val isRecording: () -> Boolean,
        private val recordingDurationMs: () -> Long,
        private val audioAmplitude: () -> Double?,
        restartSession: () -> Unit,
        private val identity: DevelopUgandaFivemods12ModeIdentity,
        private val stateView: TextView,
        private val modeView: TextView,
        private val formatView: TextView,
        private val codecView: TextView,
        private val timecodeView: DevelopUgandaLiveMetricTextView,
        private val storageView: DevelopUgandaLiveMetricTextView,
        private val batteryView: DevelopUgandaLiveMetricTextView,
        private val audioView: DevelopUgandaLiveMetricTextView,
        private val deviceView: TextView,
        private val exposureView: ExposureFeedbackRow?,
    ) {
        private val main = Handler(Looper.getMainLooper())
        private var started = false
        private var broadcastStatus = DevelopUgandaBroadcastStatus(
            format = null,
            codec = null,
            timecode = null,
            battery = null,
            freeStorageGb = null,
            audio = null,
            recording = false,
        )
        private val monitor = DevelopUgandaFivemods12PreviewMonitor(
            activity,
            page,
            isRecording,
            restartSession,
        ) { text, _ ->
            stateView.text = text
            CameraPreviewStyle.readable(stateView)
        }
        private var gpsHud = "…"
        private var networkHud = "…"
        private var lastSample = 0L
        private var session = 0L
        private var sampling = false

        private fun requestStatus() {
            val now = SystemClock.elapsedRealtime()
            if (lastSample == 0L || now - lastSample > 4_000L) {
                gpsHud = "…"
                networkHud = "…"
            }
            if (!started || sampling || (lastSample != 0L && now - lastSample < 1_000L)) return
            sampling = true
            val generation = session
            statusWorker.execute {
                val gps = runCatching {
                    compactGpsHud(DevelopUgandaFivemods12Preflight.shortGpsLabel(activity))
                }.getOrDefault("UNKNOWN")
                val network = runCatching {
                    compactStateHud(DevelopUgandaFivemods12Preflight.shortNetworkLabel(activity))
                }.getOrDefault("UNKNOWN")
                main.post {
                    sampling = false
                    if (started && generation == session && SystemClock.elapsedRealtime() - now < 4_000L) {
                        lastSample = now
                        gpsHud = gps
                        networkHud = network
                    }
                }
            }
        }
        private val outlines = CameraOutlineSampler(preview)
        private val refresh = object : Runnable {
            override fun run() {
                if (!started) return
                update()
                main.postDelayed(this, 1_000L)
            }
        }

        init {
            preview.previewStreamState.observe(activity) { monitor.onStreamState(it) }
        }

        fun onFrame() = monitor.onFrame()

        fun updateBroadcastStatus(value: DevelopUgandaBroadcastStatus) {
            broadcastStatus = value
            update()
        }

        fun onResume() {
            if (started) return
            started = true
            monitor.start()
            outlines.start()
            main.post(refresh)
        }

        fun onPause() {
            started = false
            session++
            lastSample = 0L
            monitor.stop()
            outlines.stop()
            main.removeCallbacks(refresh)
            DevelopUgandaStatusMotion.setBreathing(activity, stateView, false)
        }

        /** Exactly one call site per owned value; ci enforces this inventory. */
        private fun update() {
            exposureView?.let { row ->
                val engine=activity.exposureEngine()
                val meter=(activity as? DevelopUgandaCameraActivity)?.cameraExposureStatus()
                row.visibility=if(engine!=null) View.VISIBLE else View.GONE
                if(engine!=null) {
                    val label=engine.badge()
                    val reading=meter?.copy(lock=label,detail=false) ?: ExposureReadout(label,null,false,false,false)
                    if(row.resources.configuration.fontScale>=1.3f) {
                        // Keep AE and focus visible on a single line at large text sizes.
                        // The panel and accessibility service still receive the full readout.
                        val focus=engine.fresh?.focus ?: "AF —"
                        val ae=label.substringBefore("   ·").replace("AE auto only","AE auto")
                        val compact=ae+" · "+focus+if(reading.warning) " !" else ""
                        row.bind(reading.copy(lock=compact,sample=null))
                        row.contentDescription=reading.label+". Open exposure controls"
                    } else {
                        row.bind(reading.copy(lock=label+"   ›"))
                    }
                }
            }
            val animate = DevelopUgandaBroadcastPresentation.motionLevel(activity) != DevelopUgandaMotionLevel.OFF
            statusText(modeView, "MODE", identity.code)
            statusText(
                formatView,
                "FORMAT",
                broadcastStatus.format ?: DevelopUgandaModeProfiles.forPage(page)
                    .takeIf { it.hasProfileData }
                    ?.let { profile ->
                        listOfNotNull(profile.qualityName, profile.frameRate?.let { "${it}FPS" })
                            .joinToString("/")
                    },
            )
            statusText(codecView, "CODEC", broadcastStatus.codec)

            if (isRecording()) {
                val seconds = recordingDurationMs().coerceAtLeast(0L) / 1_000.0
                bind(timecodeView, "f12_tc_${page.name}", "TIMECODE", seconds, { value ->
                    val whole = value.toLong().coerceAtLeast(0L)
                    String.format(
                        Locale.US,
                        "TC %02d:%02d:%02d",
                        whole / 3_600L,
                        (whole / 60L) % 60L,
                        whole % 60L,
                    )
                }, animate)
            } else {
                statusText(timecodeView, "TC", broadcastStatus.timecode)
            }

            val protection = DevelopUgandaFivemods12RecordingProtection.state(activity, page)
            val measuredFreeStorageGb = broadcastStatus.freeStorageGb
            when {
                protection.storageMinutes != null -> bind(
                    storageView,
                    "f12_space_${page.name}",
                    "STORAGE",
                    protection.storageMinutes.toDouble(),
                    { "TIME ${it.toInt()}m" },
                    animate,
                )
                measuredFreeStorageGb != null -> bind(
                    storageView,
                    "f12_free_${page.name}",
                    "STORAGE",
                    measuredFreeStorageGb.toDouble(),
                    { "FREE ${it.toLong()}GB" },
                    animate,
                )
                else -> statusText(storageView, "FREE", null)
            }
            protection.batteryPercent?.let { value ->
                bind(batteryView, "f12_battery", "BATTERY", value.toDouble(), { "BAT ${it.toInt()}%" }, animate)
            } ?: statusText(batteryView, "BAT", broadcastStatus.battery?.let { "$it%" })
            audioAmplitude()?.takeIf { it.isFinite() && isRecording() }?.let { amplitude ->
                val db = if (amplitude <= 0.000001) -120.0 else 20.0 * log10(amplitude.coerceAtMost(1.0))
                bind(audioView, "f12_audio_${page.name}", "AUDIO", db, { String.format(Locale.US, "AUDIO %.0fdB", it) }, animate)
            } ?: statusText(audioView, "AUDIO", broadcastStatus.audio)

            val warnings = protection.warnings
            requestStatus()
            deviceView.text = buildString {
                append("THM ").append(protection.thermalStatus)
                append(" • GPS ").append(gpsHud)
                append(" • NET ").append(networkHud)
                if (warnings.isNotEmpty()) append(" • WARN ").append(warnings.size)
            }
            CameraPreviewStyle.readable(deviceView)
        }

        private fun compactStateHud(value: String): String =
            value.substringBefore(" • ").trim().uppercase(Locale.US)

        private fun compactGpsHud(value: String): String {
            val age = Regex("""\b(now|\d+\s+s|\d+\s+min)\s+old\b""", RegexOption.IGNORE_CASE)
                .find(value)?.groupValues?.getOrNull(1)?.replace(" ", "")?.uppercase(Locale.US)
            val accuracy = Regex("""±\d+\s*m""", RegexOption.IGNORE_CASE)
                .find(value)?.value?.replace(" ", "")?.uppercase(Locale.US)
            return listOfNotNull(compactStateHud(value), age, accuracy).joinToString("/")
        }

        private fun bind(
            view: DevelopUgandaLiveMetricTextView,
            id: String,
            label: String,
            value: Double,
            format: (Double) -> String,
            animate: Boolean,
        ) {
            DevelopUgandaMetricReadouts.bind(
                activity,
                view,
                DevelopUgandaMetricReadout(
                    id,
                    label,
                    value,
                    format,
                    "A real device or recording value.",
                    "Open Field Console for the related control.",
                    DevelopUgandaMetricOrigin.MEASURED,
                    "Android platform / current recorder status",
                ),
                animate,
            )
        }

        private fun statusText(
            view: TextView,
            label: String,
            value: String?,
        ) {
            view.animate().cancel()
            view.visibility = View.VISIBLE
            val present = value?.takeIf { it.isNotBlank() }
            view.text = "$label ${present ?: "—"}"
            CameraPreviewStyle.readable(view)
            view.contentDescription = if (present == null) "$label unavailable" else view.text
        }
    }

    fun attach(
        activity: AppCompatActivity,
        root: FrameLayout,
        preview: PreviewView,
        page: DevelopUgandaCameraPage,
        isRecording: () -> Boolean,
        recordingDurationMs: () -> Long,
        audioAmplitude: () -> Double?,
        restartSession: () -> Unit,
        openCameraSettings: () -> Unit,
    ): Controller {
        val identity = DevelopUgandaFivemods12Identity.forPage(page)
        val density = activity.resources.displayMetrics.density
        fun dp(value: Int) = (value * density + 0.5f).toInt()
        val panel = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(6), dp(4), dp(6), dp(4))
            val backing=if(InterfaceSkin.active(activity).flag("meterBacking")) 0xb8071421.toInt() else Color.TRANSPARENT
            background = rounded(backing, identity.accent, DevelopUgandaFivemods8Theme.radiusPx, dp(1))
            elevation = 0f
            tag = "f12_status_strip"
        }
        val fontScale = activity.resources.configuration.fontScale
        val largeSystemText = fontScale >= 1.3f
        val maximumAccessibilityText = fontScale >= 1.8f
        val header = LinearLayout(activity).apply {
            orientation = if (largeSystemText) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val badge = TextView(activity).apply {
            // The navigator already owns the icon word. Keep this compact owner
            // to the required fixed code + name so it remains legible at 200%
            // system text without dropping identity information.
            text = identity.burnLabel.uppercase(Locale.US)
            setTextColor(DevelopUgandaFivemods8Theme.content)
            DevelopUgandaFivemods8Theme.applyTypeScale(this, 11f)
            typeface = Typeface.MONOSPACE
            letterSpacing = 0.06f
            maxLines = 1
            isSingleLine = true
            setAutoSizeTextTypeUniformWithConfiguration(6, 11, 1, android.util.TypedValue.COMPLEX_UNIT_SP)
            if (maximumAccessibilityText) {
                setAutoSizeTextTypeWithDefaults(TextView.AUTO_SIZE_TEXT_TYPE_NONE)
                setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 6f)
            }
            isClickable = true
            isFocusable = true
            tag = "f12_identity_badge"
            contentDescription = "${identity.name} identity. Open Field Console."
            setOnClickListener {
                activity.startActivity(Intent(activity, DevelopUgandaFivemods12FieldConsoleActivity::class.java).putExtra(DevelopUgandaFivemods12FieldConsoleActivity.EXTRA_MODE, page.name))
            }
        }
        val state = TextView(activity).apply {
            text = "PREVIEW CHECKING"
            setTextColor(DevelopUgandaFivemods8Theme.contentDim)
            DevelopUgandaFivemods8Theme.applyTypeScale(this, 11f)
            typeface = Typeface.MONOSPACE
            gravity = Gravity.END
            maxLines = 1
            isSingleLine = true
            setAutoSizeTextTypeUniformWithConfiguration(6, 11, 1, android.util.TypedValue.COMPLEX_UNIT_SP)
            if (maximumAccessibilityText) {
                setAutoSizeTextTypeWithDefaults(TextView.AUTO_SIZE_TEXT_TYPE_NONE)
                setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 6f)
            }
        }
        if (largeSystemText) {
            header.addView(badge, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(22)))
            header.addView(state, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(22)))
        } else {
            header.addView(badge, LinearLayout.LayoutParams(0, dp(22), 1f))
            header.addView(state, LinearLayout.LayoutParams(0, dp(22), 1f))
        }
        val buttonWidth = dp(if (largeSystemText) 92 else 80)
        val settings = FinderKey(activity).apply {
            text = "Settings ▾"
            isAllCaps = false
            maxLines = 1
            setHorizontallyScrolling(false)
            tag = "camera_mode_settings"
            contentDescription = "Open ${identity.name} settings"
            setTextColor(DevelopUgandaFivemods8Theme.content)
            backgroundTintList = null
            DevelopUgandaBroadcastPresentation.workflowAction(this, primary = true, accent = identity.accent)
            setPadding(dp(6), 0, dp(6), 0)
            setAutoSizeTextTypeUniformWithConfiguration(10, 17, 1, android.util.TypedValue.COMPLEX_UNIT_SP)
            setOnClickListener { CameraButtonSetup.feedback(this); openCameraSettings() }
        }
        header.minimumHeight = dp(26)
        panel.addView(header)
        val content = activity.findViewById<FrameLayout>(android.R.id.content)
        content.findViewWithTag<android.view.View>("camera_mode_settings")?.let { old ->
            (old.parent as? ViewGroup)?.removeView(old)
        }
        content.addView(settings, FrameLayout.LayoutParams(buttonWidth, dp(48), Gravity.TOP or Gravity.LEFT))
        fun reservedTop(v: View, insets: android.view.WindowInsets): Int {
            val compat = androidx.core.view.WindowInsetsCompat.toWindowInsetsCompat(insets, v)
            return compat.getInsetsIgnoringVisibility(androidx.core.view.WindowInsetsCompat.Type.statusBars() or
                androidx.core.view.WindowInsetsCompat.Type.displayCutout()).top
        }
        val slot = View(activity).apply { importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO }
        val upper = Status57(activity,panel,state)
        val lane = CameraStatusLane(activity, upper, slot, buttonWidth)
        val position = android.view.ViewTreeObserver.OnGlobalLayoutListener {
            if (slot.isLaidOut) {
                val anchor = IntArray(2).also(slot::getLocationInWindow)
                val parent = IntArray(2).also(content::getLocationInWindow)
                settings.translationX = (anchor[0] - parent[0]).toFloat()
                settings.translationY = (anchor[1] - parent[1]).toFloat()
                // Use the same measured bounds in Live, TikTok, Status and Interview as in Main.
                val lut=content.findViewWithTag<View>("develop_uganda_v235_live_grade_panel")
                if(lut!=null && lut.isShown && lut.isLaidOut){
                    val bounds=CameraControlSpace.rect(root,lut)
                    val strip=CameraControlSpace.rect(root,upper)
                    val gear=CameraControlSpace.rect(root,settings)
                    if(bounds!=null){
                        val bottom=listOfNotNull(strip,gear).filter { it.left<bounds.right && it.right>bounds.left }
                            .maxOfOrNull { it.bottom }
                        val raw=bounds.top-lut.translationY.toInt()
                        val offset=if(bottom==null)0 else (bottom+dp(6)-raw).coerceAtLeast(0)
                        if(lut.translationY!=offset.toFloat())lut.translationY=offset.toFloat()
                    }
                    val monitor=content.findViewWithTag<DevelopUgandaV255ProMonitorView>("studio_exposure_monitor")
                    if(monitor!=null && monitor.isShown) {
                        val chip=CameraControlSpace.rect(monitor,lut)
                        if(chip!=null)monitor.placeExposureReadout(chip.right+dp(6),chip.top,chip.bottom+dp(5))
                    }
                }
            }
        }
        lane.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) { v.viewTreeObserver.addOnGlobalLayoutListener(position) }
            override fun onViewDetachedFromWindow(v: View) {
                if (v.viewTreeObserver.isAlive) v.viewTreeObserver.removeOnGlobalLayoutListener(position)
            }
        })

        fun metric(): DevelopUgandaLiveMetricTextView = DevelopUgandaLiveMetricTextView(activity).apply {
            DevelopUgandaFivemods8Theme.applyTypeScale(this, 11f)
            setTextColor(DevelopUgandaFivemods8Theme.content)
            typeface = Typeface.MONOSPACE
            gravity = Gravity.START
            setPadding(dp(2), 0, dp(2), 0)
            maxLines = 1
            isSingleLine = true
            setAutoSizeTextTypeUniformWithConfiguration(6, 11, 1, android.util.TypedValue.COMPLEX_UNIT_SP)
            if (maximumAccessibilityText) {
                setAutoSizeTextTypeWithDefaults(TextView.AUTO_SIZE_TEXT_TYPE_NONE)
                setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 6f)
            }
        }
        val mode = metric()
        val format = metric()
        val codec = metric()
        val timecode = metric().apply { tag = "record_tally" }
        val storage = metric()
        val battery = metric()
        val audio = metric().apply {
            if (activity is DevelopUgandaCameraActivity && page in listOf(DevelopUgandaCameraPage.MAIN, DevelopUgandaCameraPage.TIKTOK)) {
                contentDescription = "Movie audio level and mute"
                setOnClickListener { activity.openStudioAudio() }
            }
        }
        fun row(vararg views: View): LinearLayout = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            views.forEach { addView(it, LinearLayout.LayoutParams(0, dp(22), 1f)) }
        }
        if (largeSystemText) {
            panel.addView(row(mode))
            panel.addView(row(format))
            panel.addView(row(codec))
            panel.addView(row(timecode))
            panel.addView(row(storage))
            panel.addView(row(battery))
            panel.addView(row(audio))
        } else {
            panel.addView(row(mode, format, codec, timecode))
            panel.addView(row(storage, battery, audio))
        }
        val device = TextView(activity).apply {
            text = "THERM UNKNOWN • GPS UNKNOWN • NET UNKNOWN"
            setTextColor(DevelopUgandaFivemods8Theme.contentDim)
            DevelopUgandaFivemods8Theme.applyTypeScale(this, 11f)
            typeface = Typeface.MONOSPACE
            maxLines = 1
            isSingleLine = true
            setAutoSizeTextTypeUniformWithConfiguration(6, 11, 1, android.util.TypedValue.COMPLEX_UNIT_SP)
            if (maximumAccessibilityText) {
                setAutoSizeTextTypeWithDefaults(TextView.AUTO_SIZE_TEXT_TYPE_NONE)
                setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 6f)
            }
        }
        panel.addView(device, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(22)))
        val exposure = if (activity.exposureEngine()!=null) ExposureFeedbackRow(activity).apply {
            tag = "main_exposure_status"
            isFocusable=true
            setOnClickListener {activity.exposureEngine()?.let {ExposurePanel.show(activity,it)}}

            visibility = View.GONE
            typeface = Typeface.MONOSPACE
            gravity = Gravity.CENTER_VERTICAL
            isSingleLine = true
            if (largeSystemText) {
                setAutoSizeTextTypeWithDefaults(TextView.AUTO_SIZE_TEXT_TYPE_NONE)
                setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, if(maximumAccessibilityText) 8f else 10f)
            } else setAutoSizeTextTypeUniformWithConfiguration(7, 11, 1, android.util.TypedValue.COMPLEX_UNIT_SP)
            panel.addView(this, LinearLayout.LayoutParams(-1, dp(30)))
        } else null
        listOfNotNull(badge, state, mode, format, codec, timecode, storage, battery, audio, device, exposure).forEach { label ->
            CameraPreviewStyle.readable(label)
        }
        root.addView(
            lane,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP).apply {
                leftMargin = dp(6)
                rightMargin = dp(6)
                topMargin = DevelopUgandaFivemods8Theme.spacingUnitPx * 3
            },
        )
        lane.setOnApplyWindowInsetsListener { view, insets ->
            (view.layoutParams as? FrameLayout.LayoutParams)?.let { params ->
                params.topMargin = maxOf(dp(6), reservedTop(view, insets) + dp(4))
                view.layoutParams = params
            }
            insets
        }
        return Controller(
            activity,
            page,
            preview,
            isRecording,
            recordingDurationMs,
            audioAmplitude,
            restartSession,
            identity,
            state,
            mode,
            format,
            codec,
            timecode,
            storage,
            battery,
            audio,
            device,
            exposure,
        ).also { it.onResume() }
    }

    private fun rounded(fill: Int, stroke: Int, radius: Int, strokeWidth: Int) = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = radius.toFloat()
        setColor(fill)
        setStroke(strokeWidth.coerceAtLeast(1), stroke)
    }
}

/** Fixed instrument footer. It reserves its own row and never covers home content. */
object DevelopUgandaFivemods12HomeShell {
    fun wrap(activity: AppCompatActivity, existing: View): View {
        val density = activity.resources.displayMetrics.density
        fun dp(value: Int) = (value * density + 0.5f).toInt()
        val host = LinearLayout(activity).apply {
            tag = "du_instrument_home_shell"
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(DevelopUgandaFivemods8Theme.surface)
        }
        host.addView(
            existing,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f),
        )
        val footer = FrameLayout(activity).apply {
            tag = "du_instrument_status_footer"
            setBackgroundColor(DevelopUgandaFivemods8Theme.surface)
        }
        val card = TextView(activity).apply {
            tag = "f12_home_status_footer"
            setPadding(dp(8), dp(6), dp(8), dp(6))
            setTextColor(DevelopUgandaFivemods8Theme.content)
            DevelopUgandaFivemods8Theme.applyTypeScale(this, 11f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            minHeight = dp(48)
            isClickable = true
            isFocusable = true
            elevation = 0f
            contentDescription = "FIVEMODS 12 field status. Open Field Console."
            setOnClickListener { activity.startActivity(Intent(activity, DevelopUgandaFivemods12FieldConsoleActivity::class.java)) }
        }
        val details = TextView(activity).apply {
            tag = "home_field_details"
            setTextColor(DevelopUgandaFivemods8Theme.contentDim)
            DevelopUgandaFivemods8Theme.applyTypeScale(this, 13f)
            setPadding(dp(12), dp(4), dp(12), dp(10))
            visibility = View.GONE
        }
        val bar = LinearLayout(activity).apply { gravity = Gravity.CENTER_VERTICAL }
        val disclosure = Button(activity).apply {
            tag = "home_field_disclosure"
            text = "Details"
            contentDescription = "Show field status details"
            DevelopUgandaBroadcastPresentation.workflowAction(this)
            setOnClickListener {
                val open = details.visibility != View.VISIBLE
                details.visibility = if (open) View.VISIBLE else View.GONE
                isSelected = open
                text = if (open) "Less" else "Details"
                contentDescription = if (open) "Hide field status details" else "Show field status details"
            }
        }
        bar.addView(card, LinearLayout.LayoutParams(0, -2, 1f))
        bar.addView(disclosure)
        LiveCoach.addHelp(activity, bar)
        val statusPanel = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(4), 0, dp(2), 0)
            background = StudioCardStyle.surface(context, DevelopUgandaFivemods8Theme.surfaceRaised)
            addView(bar)
            addView(details)
        }
        footer.addView(statusPanel, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM).apply {
            leftMargin = dp(12)
            rightMargin = dp(12)
            bottomMargin = dp(12)
        })
        host.addView(
            footer,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT),
        )
        val windowObservation = DevelopUgandaResponsiveDeviceLayout.observe(activity) { state ->
            card.post {
                DevelopUgandaResponsiveDeviceLayout.applyBottomCardGeometry(activity, footer, statusPanel, state)
                footer.requestLayout()
            }
        }
        host.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) = Unit
            override fun onViewDetachedFromWindow(v: View) = windowObservation.close()
        })
        val main = Handler(Looper.getMainLooper())
        val refresh = object : Runnable {
            override fun run() {
                if (!card.isAttachedToWindow) return
                val profile = DevelopUgandaModeProfiles.selected(activity)
                val preflight = DevelopUgandaFivemods12Preflight.snapshot(activity, profile.page, log = false)
                val protection = DevelopUgandaFivemods12RecordingProtection.state(activity, profile.page)
                val recent = DevelopUgandaV274MediaVaultStore.lastClipSummary(activity)
                val shortStatus = profile.shortName + " · " + preflight.summary
                val battery = protection.batteryPercent?.let { "Battery $it%" } ?: "Battery unknown"
                card.text = "$shortStatus\n$battery"
                card.contentDescription = "$shortStatus. $battery. Open Field Console"
                details.text = buildString {
                    append("SPACE ").append(protection.storageMinutes?.let { "$it MIN" } ?: "UNKNOWN")
                    append(" • BAT ").append(protection.batteryPercent?.let { "$it%" } ?: "UNKNOWN")
                    append(" • THERM ").append(protection.thermalStatus)
                    append("\nGPS ").append(DevelopUgandaFivemods12Preflight.shortGpsLabel(activity))
                    append(" • NET ").append(DevelopUgandaFivemods12Preflight.shortNetworkLabel(activity))
                    append("\n").append(recent)
                }
                main.postDelayed(this, 4_000L)
            }
        }
        card.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            private var stopWatching:(()->Unit)?=null
            private fun refreshNow() {
                main.removeCallbacks(refresh)
                main.post(refresh)
            }
            override fun onViewAttachedToWindow(v: View) {
                stopWatching=DevelopUgandaModeProfiles.observeSelection(activity,::refreshNow)
                refreshNow()
            }
            override fun onViewDetachedFromWindow(v: View) {
                stopWatching?.invoke()
                stopWatching=null
                main.removeCallbacks(refresh)
            }
        })
        return host
    }
}

class DevelopUgandaFivemods12FieldConsoleActivity : AppCompatActivity() {
    companion object { const val EXTRA_MODE = "develop_uganda_fivemods12_mode" }

    private val ink = DevelopUgandaFivemods8Theme.surface
    private val cardColor = DevelopUgandaFivemods8Theme.surfaceRaised
    private val white = DevelopUgandaFivemods8Theme.content
    private val muted = DevelopUgandaFivemods8Theme.contentDim
    private val line = DevelopUgandaFivemods8Theme.outline
    private lateinit var page: LinearLayout
    private lateinit var batteryMetric: DevelopUgandaLiveMetricTextView
    private lateinit var storageMetric: DevelopUgandaLiveMetricTextView
    private lateinit var deviceMetric: TextView
    private val main = Handler(Looper.getMainLooper())
    private var firstResume = true
    private var selected = DevelopUgandaCameraPage.MAIN
    private val liveRefresh = object : Runnable {
        override fun run() {
            if (!::batteryMetric.isInitialized || !batteryMetric.isAttachedToWindow) return
            refreshLiveValues()
            main.postDelayed(this, 2_000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        selected = intent.getStringExtra(EXTRA_MODE)
            ?.let { runCatching { DevelopUgandaCameraPage.valueOf(it) }.getOrNull() }
            ?: DevelopUgandaModeProfiles.selected(this).page
        setContentView(LensPane16(this,buildPage()))
    }

    override fun onResume() {
        super.onResume()
        if (!firstResume) rebuildPreflight()
        firstResume = false
        main.removeCallbacks(liveRefresh)
        main.post(liveRefresh)
    }

    override fun onPause() {
        main.removeCallbacks(liveRefresh)
        super.onPause()
    }

    private fun buildPage(): View {
        val scroll = ScrollView(this).apply {
            setBackgroundColor(ink)
            isFillViewport = true
            clipToPadding = false
        }
        page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(10), dp(10), dp(20))
        }
        scroll.addView(page, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        page.addView(text("FIVEMODS 12 • FIELD CONSOLE", 13f, white, true).apply { tag = "du_page_title" })
        page.addView(text("Reliability, recovery, identity and readable live state. Values are measured, LIMITED, UNAVAILABLE or UNKNOWN.", 11f, muted, false).apply { setPadding(0, dp(3), 0, dp(6)) })
        addModeStrip()
        addLiveSignals()
        rebuildPreflight()
        addRecovery()
        addMediaState()
        addSettingsState()
        addDiagnostics()
        addIdentityOutputReport()
        DevelopUgandaAdaptivePageLayout.attach(this, scroll, page, fullSpanCount = 2)
        return scroll
    }

    private fun addModeStrip() {
        section("CAMERA IDENTITY")
        val scroller = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        DevelopUgandaFivemods12Identity.all().forEachIndexed { index, identity ->
            val active = identity.page == selected
            val button = Button(this).apply {
                text = "${identity.iconLabel}\n${identity.code}"
                textSize = 11f
                isAllCaps = false
                setTextColor(white)
                background = StudioCardStyle.surface(context, if (active) ink else cardColor)
                setOnClickListener {
                    selected = identity.page
                    DevelopUgandaModeProfiles.rememberSelected(this@DevelopUgandaFivemods12FieldConsoleActivity, selected)
                    recreate()
                }
            }
            row.addView(button, LinearLayout.LayoutParams(dp(92), dp(58)).apply { if (index > 0) leftMargin = dp(6) })
        }
        scroller.addView(row)
        page.addView(scroller)
        val identity = DevelopUgandaFivemods12Identity.forPage(selected)
        page.addView(card(identity.badge, "Fixed code, existing mode name, distinct accent and icon. Tap another identity to inspect its preflight.", identity.accent))
    }

    private fun addLiveSignals() {
        section("LIVE DEVICE SIGNALS")
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        batteryMetric = liveMetric("BATTERY UNKNOWN")
        storageMetric = liveMetric("STORAGE TIME UNKNOWN")
        row.addView(batteryMetric, LinearLayout.LayoutParams(0, dp(58), 1f))
        row.addView(storageMetric, LinearLayout.LayoutParams(0, dp(58), 1f).apply { leftMargin = dp(6) })
        page.addView(row)
        deviceMetric = text("TEMPERATURE UNKNOWN\nGPS UNKNOWN\nNETWORK UNKNOWN", 11f, muted, false)
        page.addView(card("LIVE STATE", "", line).apply { addView(deviceMetric) })
    }

    private fun rebuildPreflight() {
        if (!::page.isInitialized) return
        val old = page.findViewWithTag<ViewGroup>("f12_preflight_block")
        val index = old?.let { page.indexOfChild(it) } ?: -1
        val block = LinearLayout(this).apply {
            tag = "f12_preflight_block"
            orientation = LinearLayout.VERTICAL
        }
        block.addView(text("FIVE-MODE PREFLIGHT", 11f, DevelopUgandaFivemods12Identity.forPage(selected).accent, true).apply { tag = "du_section_label"; setPadding(dp(2), dp(8), 0, dp(4)) })
        val snapshot = DevelopUgandaFivemods12Preflight.snapshot(this, selected)
        block.addView(card("${DevelopUgandaFivemods12Identity.forPage(selected).badge} • ${snapshot.summary}", if (snapshot.mayRecord) "Warnings are advisory. Tap REC when ready." else "Check camera access, required permissions and free storage before recording.", DevelopUgandaFivemods12Identity.forPage(selected).accent))
        snapshot.items.forEach { item -> block.addView(preflightCard(item)) }
        if (old != null && DevelopUgandaAdaptivePageLayout.replace(page, old, block)) return
        (old?.parent as? ViewGroup)?.removeView(old)
        if (index >= 0) page.addView(block, index) else page.addView(block)
    }

    private fun preflightCard(item: DevelopUgandaFivemods12PreflightItem): View {
        val accent = when (item.state) {
            DevelopUgandaFivemods12Availability.READY -> DevelopUgandaFivemods8Theme.accent
            DevelopUgandaFivemods12Availability.LIMITED -> DevelopUgandaFivemods8Theme.warning
            DevelopUgandaFivemods12Availability.UNAVAILABLE -> DevelopUgandaFivemods8Theme.record
            DevelopUgandaFivemods12Availability.UNKNOWN -> muted
        }
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(6), dp(8), dp(6))
            background = StudioCardStyle.surface(context, cardColor)
            addView(text("${item.label} • ${item.stateLabel}", 13f, white, true))
            addView(text(item.reason, 11f, muted, false).apply { setPadding(0, dp(2), 0, 0) })
            if (item.fix != DevelopUgandaFivemods12Fix.NONE) {
                addView(button(fixLabel(item.fix), accent) { runFix(item.fix) }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(40)).apply { topMargin = dp(4) })
            }
        }.also { pageStyleMargin(it) }
    }

    private fun addRecovery() {
        section("RECOVERY")
        val results = DevelopUgandaCrashSafeTake.recoveryResults(this)
        if (results.isEmpty()) {
            page.addView(card("FILES FOUND • 0", "No interrupted take is awaiting review. Originals are never deleted by recovery.", line))
        } else {
            results.forEach { result ->
                val state = DevelopUgandaFivemods12Recovery.state(result)
                val identity = DevelopUgandaFivemods12Identity.forModeText(result.takeId)
                DevelopUgandaFivemods12SessionLog.recordRecovery(this, state, result.playableSegments, result.unfinishedSegments)
                page.addView(DevelopUgandaResultStateView(this).apply {
                    when (state) {
                        DevelopUgandaFivemods12RecoveryState.RECOVERED ->
                            setSuccess("RECOVERED", "all finalized segments are playable; originals are preserved")
                        DevelopUgandaFivemods12RecoveryState.PARTLY_RECOVERED ->
                            setFailure("PARTLY RECOVERED", result.message.ifBlank { "some segments remain unfinished; originals are preserved" })
                        DevelopUgandaFivemods12RecoveryState.COULD_NOT_RECOVER ->
                            setFailure("COULD NOT RECOVER", result.message.ifBlank { "no playable finalized segment was found; originals are preserved" })
                    }
                })
                page.addView(card(
                    "${identity?.badge ?: "MODE UNKNOWN"} • ${state.label}",
                    "RECOVERY 100% • PLAYABLE ${result.playableSegments} • UNFINISHED ${result.unfinishedSegments} • RAW PRESERVED ${result.rawFragmentsPreserved}\nOriginals remain untouched until any recovery copy is independently verified.",
                    if (state == DevelopUgandaFivemods12RecoveryState.RECOVERED) DevelopUgandaFivemods8Theme.accent else DevelopUgandaFivemods8Theme.warning,
                ))
            }
        }
        page.addView(button("OPEN RECOVERY CENTER", DevelopUgandaFivemods8Theme.accent) {
            startActivity(Intent(this, DevelopUgandaV276RecoveryCenterActivity::class.java))
        })
    }

    private fun addMediaState() {
        section("STORY + MEDIA / VAULT")
        val clips = DevelopUgandaV274MediaVaultStore.clips(this)
        val duration = clips.sumOf { it.durationMs.coerceAtLeast(0L) }
        val bytes = clips.sumOf { it.bytes.coerceAtLeast(0L) }
        val queue = DevelopUgandaDeliveryQueue.items(this)
        val delivered = queue.count { it.state == DevelopUgandaDeliveryState.DELIVERED }
        val sentBytes = queue.sumOf { it.bytesSent.coerceAtLeast(0L) }
        val totalBytes = queue.sumOf { it.bytesTotal.coerceAtLeast(0L) }
        val uploadProgress = if (totalBytes > 0L) {
            val percent = ((sentBytes.toDouble() / totalBytes.toDouble()) * 100.0).coerceIn(0.0, 100.0)
            String.format(Locale.US, "%.0f%% • %s / %s", percent, formatBytes(sentBytes), formatBytes(totalBytes))
        } else {
            "UNKNOWN • no measurable queued bytes"
        }
        val identityCounts = DevelopUgandaCameraPage.values().joinToString(" • ") { mode ->
            "${DevelopUgandaFivemods12Identity.forPage(mode).code} ${clips.count { it.mode == mode }}"
        }
        page.addView(card(
            "CLIPS ${clips.size} • ${formatDuration(duration)}",
            "STORAGE ${formatBytes(bytes)} • DELIVERY $delivered/${queue.size}\nUPLOAD $uploadProgress\n$identityCounts",
            DevelopUgandaFivemods12Identity.forPage(selected).accent,
        ))
        page.addView(button("OPEN MEDIA VAULT", DevelopUgandaFivemods8Theme.accent) {
            startActivity(Intent(this, DevelopUgandaV274MediaVaultActivity::class.java))
        })
    }

    private fun addSettingsState() {
        section("SETTINGS STATE")
        val motion = DevelopUgandaBroadcastPresentation.motionLevel(this)
        page.addView(settingCard("DISPLAY LAYOUT", DevelopUgandaResponsiveDeviceLayout.summary(this), "AUTO follows compact, wide, book and tabletop windows. It never changes capture or media."))
        page.addView(button("CHANGE PHONE / FOLD / WIDE LAYOUT", DevelopUgandaFivemods12Identity.forPage(selected).accent) {
            DevelopUgandaResponsiveDeviceLayout.showChooser(this, selected, onChanged = ::recreate)
        })
        page.addView(settingCard("MOTION LEVEL", motion.name, if (motion == DevelopUgandaMotionLevel.OFF) "OFF because the app setting or phone Remove animations setting is off." else "Real changing digits roll; UNKNOWN and UNAVAILABLE stay still."))
        page.addView(settingCard("HEALTH MONITOR", onOff(DevelopUgandaV276RecordingSafety.bool(this, "health_monitor", true)), "Battery, measured storage and Android thermal status."))
        page.addView(settingCard("SESSION JOURNAL", onOff(DevelopUgandaV276RecordingSafety.bool(this, "session_journal", true)), "Interrupted-session state for recovery; CLEAN media is never rewritten."))
        page.addView(settingCard("FINALIZE VERIFICATION", onOff(DevelopUgandaV276RecordingSafety.bool(this, "finalize_verify", true)), "Checks URI, non-empty bytes and duration before CLIP SAFE."))
        page.addView(settingCard("PREVIEW RECOVERY", "ON • 2 RETRIES MAX", "Restarts only this mode's camera session after real capture frames stop; never while recording."))
    }

    private fun addDiagnostics() {
        section("DIAGNOSTICS")
        page.addView(card("SESSION LOG • ${DevelopUgandaFivemods12SessionLog.events(this).length()} EVENTS", "Preflight states, recoveries, preview restarts and error classes only. No names, coordinates, media URIs, endpoints, stream keys or exception messages.", line))
        page.addView(button("EXPORT PRIVACY-SAFE BUG REPORT", DevelopUgandaFivemods8Theme.accent) {
            val uri = DevelopUgandaFivemods12SessionLog.export(this)
            Toast.makeText(this, if (uri == null) "DIAGNOSTICS EXPORT FAILED" else "DIAGNOSTICS SAVED TO DOWNLOADS", Toast.LENGTH_LONG).show()
        })
    }

    private fun addIdentityOutputReport() {
        section("OUTPUT IDENTITY")
        page.addView(card(
            "CLEAN • BYTES UNTOUCHED",
            "Identity is carried by the mode-code filename, crash-safe manifest and verified JSON sidecar only.",
            DevelopUgandaFivemods8Theme.accent,
        ))
        page.addView(card(
            "BRAND • EXISTING OVERLAY PATH",
            "The one-pass reviewed BRAND exporter burns CODE + EXISTING MODE NAME. Captions remain reviewed-only. The RTMPS network encoder has no approved identity overlay hook; its local output remains CLEAN and is identified by filename/sidecar rather than changing that encoder.",
            DevelopUgandaFivemods8Theme.warning,
        ))
    }

    private fun refreshLiveValues() {
        val animate = DevelopUgandaBroadcastPresentation.motionLevel(this) != DevelopUgandaMotionLevel.OFF
        val protection = DevelopUgandaFivemods12RecordingProtection.state(this, selected)
        protection.batteryPercent?.let { value ->
            bindMetric(batteryMetric, "field_battery", value.toDouble(), { "BATTERY ${it.toInt()}%" }, animate)
        } ?: still(batteryMetric, "BATTERY UNKNOWN")
        protection.storageMinutes?.let { value ->
            bindMetric(storageMetric, "field_storage_${selected.name}", value.toDouble(), { "STORAGE ${it.toInt()} MIN" }, animate)
        } ?: still(storageMetric, "STORAGE TIME UNKNOWN")
        deviceMetric.text = "TEMPERATURE ${protection.thermalStatus}\nGPS ${DevelopUgandaFivemods12Preflight.shortGpsLabel(this)}\nNETWORK ${DevelopUgandaFivemods12Preflight.shortNetworkLabel(this)}"
    }

    private fun bindMetric(view: DevelopUgandaLiveMetricTextView, id: String, value: Double, format: (Double) -> String, animate: Boolean) {
        DevelopUgandaMetricReadouts.bind(
            this,
            view,
            DevelopUgandaMetricReadout(id, id, value, format, "Live measured value.", "Use the related preflight control if limited.", DevelopUgandaMetricOrigin.MEASURED, "Android platform"),
            animate,
        )
    }

    private fun still(view: TextView, value: String) {
        view.animate().cancel()
        view.text = value
        view.setTextColor(muted)
    }

    private fun runFix(fix: DevelopUgandaFivemods12Fix) {
        if (fix == DevelopUgandaFivemods12Fix.CONNECT_POWER || fix == DevelopUgandaFivemods12Fix.COOL_DEVICE) {
            val instruction = if (fix == DevelopUgandaFivemods12Fix.CONNECT_POWER) {
                "Connect a charger, then tap the mode again to recheck the measured battery."
            } else {
                "Stop recording, remove the case if safe, move out of heat, then tap the mode again to recheck Android thermal status."
            }
            Toast.makeText(this, instruction, Toast.LENGTH_LONG).show()
            rebuildPreflight()
            return
        }
        val request: Array<String> = when (fix) {
            DevelopUgandaFivemods12Fix.REQUEST_CAMERA -> arrayOf(Manifest.permission.CAMERA)
            DevelopUgandaFivemods12Fix.REQUEST_MICROPHONE -> arrayOf(Manifest.permission.RECORD_AUDIO)
            DevelopUgandaFivemods12Fix.REQUEST_LOCATION -> arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            else -> emptyArray()
        }
        if (request.isNotEmpty()) ActivityCompat.requestPermissions(this, request, 1212)
        else DevelopUgandaFivemods12Preflight.openFix(this, fix)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 1212) rebuildPreflight()
    }

    private fun section(value: String) {
        page.addView(text(value, 11f, DevelopUgandaFivemods12Identity.forPage(selected).accent, true).apply { tag = "du_section_label"; setPadding(dp(2), dp(8), 0, dp(4)) })
    }

    private fun card(title: String, detail: String, accent: Int): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(8), dp(6), dp(8), dp(6))
        background = StudioCardStyle.surface(context, cardColor)
        addView(text(title, 13f, if (accent == line) white else accent, true))
        if (detail.isNotBlank()) addView(text(detail, 11f, muted, false).apply { setPadding(0, dp(2), 0, 0) })
        pageStyleMargin(this)
    }

    private fun settingCard(title: String, state: String, detail: String): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(8), dp(6), dp(6), dp(6))
        background = StudioCardStyle.surface(context, cardColor)
        val copy = LinearLayout(this@DevelopUgandaFivemods12FieldConsoleActivity).apply {
            orientation = LinearLayout.VERTICAL
            addView(text(title, 13f, white, true))
            addView(text(detail, 11f, muted, false).apply { setPadding(0, dp(2), 0, 0) })
        }
        addView(copy, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        addView(text(state, 11f, white, true).apply {
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(5), dp(8), dp(5))
            background = StudioCardStyle.surface(context, ink)
        })
        pageStyleMargin(this)
    }

    private fun button(label: String, accent: Int, action: () -> Unit): Button = Button(this).apply {
        text = label
        textSize = 11f
        isAllCaps = false
        setTextColor(white)
        typeface = Typeface.DEFAULT_BOLD
        background = StudioCardStyle.interactiveSurface(this, cardColor, accent, false)
        setOnClickListener { action() }
    }

    private fun liveMetric(value: String) = DevelopUgandaLiveMetricTextView(this).apply {
        text = value
        textSize = 13f
        setTextColor(white)
        typeface = Typeface.MONOSPACE
        gravity = Gravity.CENTER
        setPadding(dp(8), dp(8), dp(8), dp(8))
        background = StudioCardStyle.surface(context, cardColor)
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    }

    private fun pageStyleMargin(view: View) {
        view.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(4) }
    }

    private fun fixLabel(fix: DevelopUgandaFivemods12Fix): String = when (fix) {
        DevelopUgandaFivemods12Fix.REQUEST_CAMERA -> "ALLOW CAMERA"
        DevelopUgandaFivemods12Fix.REQUEST_MICROPHONE -> "ALLOW MICROPHONE"
        DevelopUgandaFivemods12Fix.REQUEST_LOCATION -> "ALLOW LOCATION"
        DevelopUgandaFivemods12Fix.OPEN_APP_PERMISSIONS -> "OPEN APP PERMISSIONS"
        DevelopUgandaFivemods12Fix.OPEN_LOCATION_SETTINGS -> "OPEN LOCATION SETTINGS"
        DevelopUgandaFivemods12Fix.OPEN_NETWORK_SETTINGS -> "OPEN NETWORK SETTINGS"
        DevelopUgandaFivemods12Fix.FREE_STORAGE -> "OPEN STORAGE SETTINGS"
        DevelopUgandaFivemods12Fix.CONNECT_POWER -> "CONNECT POWER, THEN RECHECK"
        DevelopUgandaFivemods12Fix.COOL_DEVICE -> "COOL PHONE, THEN RECHECK"
        DevelopUgandaFivemods12Fix.NONE -> "NO ACTION"
    }

    private fun onOff(value: Boolean) = if (value) "ON" else "OFF"

    private fun formatDuration(ms: Long): String {
        val total = ms.coerceAtLeast(0L) / 1_000L
        return String.format(Locale.US, "%02d:%02d:%02d", total / 3_600L, (total / 60L) % 60L, total % 60L)
    }

    private fun formatBytes(bytes: Long): String = String.format(Locale.US, "%.1fGB", bytes.coerceAtLeast(0L) / 1_073_741_824.0)

    private fun dp(value: Int) = (value * resources.displayMetrics.density + 0.5f).toInt()
}
