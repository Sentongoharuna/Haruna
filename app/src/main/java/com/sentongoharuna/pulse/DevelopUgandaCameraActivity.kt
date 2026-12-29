package com.sentongoharuna.pulse

import android.Manifest
import android.app.AlertDialog
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CaptureRequest
import android.location.Address
import android.location.Geocoder
import android.location.GnssStatus
import android.location.LocationManager
import android.media.MediaCodecInfo
import android.media.MediaMetadataRetriever
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.StatFs
import android.os.SystemClock
import android.provider.MediaStore
import android.text.Spannable
import android.text.SpannableString
import android.text.style.AbsoluteSizeSpan
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.TypefaceSpan
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.Camera
import androidx.camera.core.CameraEffect
import androidx.camera.core.CameraSelector
import androidx.camera.core.AspectRatio
import androidx.camera.core.DynamicRange
import androidx.camera.core.ExposureState
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.SessionConfig
import androidx.camera.core.TorchState
import androidx.camera.core.ZoomState
import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.effects.Frame
import androidx.camera.effects.OverlayEffect
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.PendingRecording
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.Effect
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Brightness
import androidx.media3.effect.Contrast
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.OverlayEffect as Media3OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.StaticOverlaySettings
import androidx.media3.effect.TextOverlay
import androidx.media3.transformer.AudioEncoderSettings
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeler
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.time.Instant
import java.util.ArrayDeque
import java.time.ZoneId
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(UnstableApi::class)
open class DevelopUgandaCameraActivity : AppCompatActivity(), SensorEventListener {

    private companion object {
        const val ACTION_SCENE = 1
        const val ACTION_LOOK = 2
        const val ACTION_QUALITY = 3
        const val ACTION_CAPTURE_MODE = 4
        const val ACTION_LENS = 5
        const val ACTION_TORCH = 6
        const val ACTION_RECORD = 7
        const val ACTION_IDENTITY = 8
        const val ACTION_VIEW_MODE = 9
        const val ACTION_SETTINGS = 10
        const val ACTION_GUIDES = 11
        const val ACTION_RESET = 12
        const val ACTION_AUTO_UI = 13
        const val ACTION_LOCK = 14
        const val ACTION_INTEGRITY = 15
        const val ACTION_CAPABILITIES = 16
        const val ACTION_CLEAN = 17
        const val ACTION_HUD_SIZE = 18
        const val ACTION_HUD_CONTRAST = 19
        const val ACTION_REPORT_PRESET = 20
        const val ACTION_HUD_BACKING = 21
        const val ACTION_AUTO_DIRECTOR = 22
        const val ACTION_SHOT_ASSIST = 23
        const val ACTION_DIRECTOR = 24
        const val ACTION_CONTINUITY = 25
        const val ACTION_HEALTH = 26
        const val ACTION_BRAND_METADATA = 27
        const val ACTION_COLOR_ENGINE = 28
        const val CAMERA_PREVIEW_RECOVERY_MAX_ATTEMPTS = 2
        const val CAMERA_PREVIEW_START_TIMEOUT_MS = 4_000L
    }


    private lateinit var root: FrameLayout
    internal var tabletop: TabletopCameraLayout? = null
        private set
    private lateinit var previewView: PreviewView
    private lateinit var guidesView: GuidesView
    private var cameraUiReady = false
    private var cameraActivityResumed = false
    internal val launch15=SystemClock.elapsedRealtime()
    internal fun sound15()=proMic&&!studioMuted
    private var cameraPreviewStreaming = false
        set(value) {
            field = value
            if (!value) {
                headFocusCandidate = null
                headFocusSamples = 0
                lightScopeSample = null
                motionEventsView?.reset()
            }
            if (::recordButton.isInitialized) recordButton.waitingForPreview = !value
        }
    private var cameraPreviewRecoveryAttempts = 0
    private var cameraRecoveryView: TextView? = null
    private var advancedCameraHudAttached = false
    private var cameraProviderRequestInFlight = false
    private var cameraProviderRequestGeneration = 0L
    private var cameraOwnershipGeneration = 0L
    private var cameraBindInProgress = false
    private var cameraBindRequested = false
    private var releaseAfterRecordingFinalizes = false

    // V187: dedicated screen-space narration. This is visible to the
    // operator but is NOT burned into the recording. The recorded overlay
    // keeps its existing safe geometry independently.
    private lateinit var previewNarrationPanel: LinearLayout
    private lateinit var previewBrandView: TextView
    private lateinit var previewTagView: TextView
    private lateinit var previewIdentityView: TextView
    private lateinit var previewClockView: TextView
    private lateinit var previewModeView: TextView
    private lateinit var previewPlaceView: TextView
    private lateinit var previewGpsView: TextView
    private lateinit var previewNavView: TextView
    private lateinit var previewSystemView: TextView
    private lateinit var previewHealthView: TextView
    private lateinit var cameraExperienceBannerView: TextView
    private var broadcastCameraChrome: DevelopUgandaBroadcastCameraChrome.Controller? = null
    private var f12CameraShell: DevelopUgandaFivemods12CameraShell.Controller? = null
    private lateinit var autoViewDescriptionView: TextView
    private lateinit var shotQualityGuardView: TextView
    private lateinit var shotAssistView: DevelopUgandaShotAssistView
    private lateinit var directorOverlayView: DevelopUgandaDirectorOverlayView
    private var interviewObservationEngine: DevelopUgandaInterviewObservationEngine? = null
    private var interviewAnnotatedExporter: DevelopUgandaInterviewAnnotatedExporter? = null

    // FIVEMODS 9 dual-delivery and truthful capture telemetry.
    private val f9DualOutputExporter by lazy {
        DevelopUgandaFivemods9DualOutputExporter(
            context = this,
            recordingActive = { recording != null },
            onFinished = ::f9HandleDualOutput,
        ).also { exporter ->
            exporter.onAnalysis48 = { id,clean,uri ->
                if(studioPrefs.getString("original",null)==clean.toString()){
                    studioPrefs.edit().putString("branded_copy",uri.toString()).apply()
                    studioReview?.onExportReady(clean,uri,null)
                }
                if(id==graphTakeId){
                    reviewing48=true
                    interviewCameraPrefs().edit().putString("last_graph_video",uri.toString()).apply()
                }
            }
            exporter.onGraphProgress = { id, percent ->
                if (id == graphTakeId && ::brandResultView.isInitialized) {
                    brandResultView.setWorking(percent?.toLong(), 100L,
                        if(reviewing48)"Saving review video" else "Saving interview video",
                        if(reviewing48)"Facial analysis is ready in Gallery" else "Keep Interview Cam open until saving finishes")
                }
            }
        }
    }
    private var graphTakeId: String? = null
    private var reviewing48=false
    private var poll49=0L
    private var shown49=""
    private var closed50=""
    private var attached49=""
    internal fun pending49():Boolean{
        val st=InterviewQueue49.state(this)
        val k=st.getString("latest",null)?:return false
        return st.getInt(k+"percent",-1) in 0..99 && !st.contains(k+"two") &&
            st.getString(k+"source",null)==studioPrefs.getString("original",null)
    }
    internal fun status49(){
        if(!cameraActivityResumed || isFinishing || isDestroyed || recording!=null || !::brandResultView.isInitialized)return
        val now=android.os.SystemClock.elapsedRealtime()
        if(now<poll49)return
        poll49=now+390
        val st=InterviewQueue49.state(this)
        val k=st.getString("latest",null)?:return
        val seen50=k==shown49 || st.getBoolean(k+"seen",false)
        if(seen50 && closed50==k)return
        val src=st.getString(k+"source",null)?:return
        if(src!=interviewCameraPrefs().getString("last_interview_clean",null))return
        val pct=st.getInt(k+"percent",0)
        val line=st.getString(k+"status","Preparing video").orEmpty()
        val second=st.getString(k+"two",null)?.let{Uri.parse(it)}
        val third=st.getString(k+"three",null)?.let{Uri.parse(it)}
        if(second!=null && attached49!=k){
            attached49=k
            interviewCameraPrefs().edit().putString("last_graph_video",second.toString()).apply()
            if(studioPrefs.getString("original",null)==src){
                studioPrefs.edit().putString("branded_copy",second.toString()).apply()
                studioReview?.onExportReady(Uri.parse(src),second,null)
            }
            brandResultView.setOnClickListener{openInterviewVideo(second)}
        }
        if(pct in 0..99 && second==null){
            val file=LivePass50.draft(this,st.getString(k+"draft",null))
            brandResultView.setWorking(pct.toLong(),100L,"$line  ·  $pct%"+st.getString(k+"eta",""),
                if(file!=null)"Original safe   ·   Tap for silent preview" else "Original safe  ·  Background export")
            brandResultView.setOnClickListener(if(file==null)null else View.OnClickListener{
                if(file.isFile)InterviewPlayback49.show(this,Uri.fromFile(file),null,"",k,true)
            })
            return
        }
        if(pct<0 || second==null){
            brandResultView.setFailure(if(second!=null)"Video 2 ready · review failed" else "Analysis missing · tap to retry",line)
            brandResultView.setOnClickListener{if(second!=null)openInterviewVideo(second)else rebuildInterview48()}
            shown49=k;closed50=k
            return
        }
        val summary=st.getString(k+"summary","").orEmpty()
        if(pct==100){
            closed50=k
            brandResultView.setSuccess("100%   ·   Play facial analysis",if(third!=null)summary else "Video 2 saved")
        }else brandResultView.setWorking(pct.toLong(),100L,"Review   ·   $pct%"+st.getString(k+"eta",""),"02 ready  ·  Play facial analysis")
        if(seen50)return
        if(!hasWindowFocus() || readings27?.sheet!=null)return
        shown49=k
        st.edit().putBoolean(k+"seen",true).apply()
        if(readings27?.plan()?.on("Auto playback")==true){
            runCatching{InterviewPlayback49.show(this,second,third,summary,k)}.onFailure{android.util.Log.w("DU49","Playback",it)}
        }
    }
    private val savedInterview48=registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null && !isDestroyed && !isFinishing){
            runCatching{contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION)}
            confirmBurn48(uri)
        }
    }
    private fun rememberInterview48(uri:Uri){
        interviewCameraPrefs().edit().putString("last_interview_clean",uri.toString()).remove("last_graph_video").apply()
    }
    internal fun hasOriginal48()=interviewCameraPrefs().contains("last_interview_clean")
    internal fun hasAnalysis48()=interviewCameraPrefs().contains("last_graph_video")
    internal fun playAnalysis48(){
        interviewCameraPrefs().getString("last_graph_video",null)?.let{openInterviewVideo(Uri.parse(it))}
    }
    internal fun rebuildInterview48(){
        interviewCameraPrefs().getString("last_interview_clean",null)?.let{confirmBurn48(Uri.parse(it))}
    }
    internal fun pickInterview48(){
        if(studioRecording() || f9DualOutputExporter.working48){toast("Finish recording or saving first");return}
        savedInterview48.launch(arrayOf("video/*"))
    }
    private fun confirmBurn48(uri:Uri){
        if(studioRecording() || f9DualOutputExporter.working48){toast("Finish recording or saving first");return}
        AlertDialog.Builder(this).setTitle("Burn into saved video")
            .setMessage("Confirm permission from everyone in this video. Keep the original. Choose the standard foreground export or queue analysis and review with your visible movement settings. Transcription stays off.")
            .setPositiveButton("Permission granted · standard"){_,_->burnSaved48(uri)}
            .setNeutralButton("Permission granted · full set"){_,_->queueSaved56(uri)}
            .setNegativeButton("Cancel",null).show()
    }
    private fun queueSaved56(uri:Uri){
        if(studioRecording() || f9DualOutputExporter.working48){toast("Finish recording or saving first");return}
        val live=readings27?:return
        val stable=contentResolver.persistedUriPermissions.any{it.uri==uri && it.isReadPermission} ||
            uri.toString()==interviewCameraPrefs().getString("last_interview_clean",null) &&
            uri.authority=="media" && runCatching{contentResolver.openFileDescriptor(uri,"r")?.use{it.statSize!=0L}==true}.getOrDefault(false)
        if(!stable){toast("This source gives temporary access only. Choose the standard foreground export.");return}
        val st=InterviewQueue49.state(this)
        val pending=st.all.entries.any{(k,v)->k.endsWith("source") && v==uri.toString() &&
            st.getInt(k.removeSuffix("source")+"percent",-1) in 0..99}
        if(pending){toast("This video is already queued");TakeFiles56.show(this);return}
        val current=live.plan()
        val meta=InterviewBurn48.saved(current)
        val plan=requireNotNull(meta.interviewPlan).copy(style=current.style,draft50="",speech51=false,
            off=(current.off-setOf("Burn into video","Review master","Full interview board","Local report"))+"Include brand panel")
        runCatching{
            InterviewQueue49.enqueue(applicationContext,uri,meta.copy(interviewPlan=plan))
        }.onSuccess{rememberInterview48(uri);TakeFiles56.show(this)}.onFailure{toast("Unable to queue this video. The original is unchanged.")}
    }
    internal fun burnSaved48(uri:Uri){
        val live=readings27?:return
        if(studioRecording() || f9DualOutputExporter.working48){toast("Finish recording or saving first");return}
        val meta=InterviewBurn48.saved(live.plan())
        rememberInterview48(uri)
        rememberOriginal(uri,true)
        graphTakeId=meta.takeId
        reviewing48=false
        if(::brandResultView.isInitialized){
            brandResultGeneration++
            brandResultView.setOnClickListener(null)
            brandResultView.setWorking(null,null,"Burning facial analysis","Keep Interview Cam open")
        }
        f9DualOutputExporter.enqueue(uri,meta)
    }
    private val participantDesk = ParticipantDesk(this)
    internal fun showParticipants() = participantDesk.showRoster()
    private val recognitionDesk = RecognitionReferenceDesk(this, participantDesk)
    private val liveSubjectPanel = LiveSubjectPanel(this)
    private var liveSubjectTap: Runnable? = null
    private var replayDesk: TakeReplayDesk? = null
    private var markRow47: LinearLayout? = null
    private var turnButton47: Button? = null
    private var probe119: Button? = null
    private var interviewMarkerButton: Button? = null
    private val interviewTakeMarkers = mutableListOf<InterviewTakeMarker>()
    private var interviewStatusAtNs = 0L
    internal fun scanRecognitionReferences() = recognitionDesk.scan()
    internal fun showRecognitionMemory() = recognitionDesk.memory()
    private val recognitionTimeline = RecognitionTimeline()
    private var recognitionStatusAtNs = 0L
    private fun recognitionSetting() = RecognitionSetting(v255SubjectTracking,
        if (TrackerControls.get(this, TrackerControls.Setting.RECOGNITION_SCORE) == "STRICT") .55f else .30f,
        if (v255SubjectTracking in setOf(ParticipantRoster.MODE, ObjectReferenceMemory.MODE))
            ParticipantRoster.exportIds(this) else emptyList(),
        WorkflowSetup.prefs(this).getString("tool06.line","VERTICAL") ?: "VERTICAL",
        WorkflowSetup.prefs(this).getString("tool06.session","GENERAL") ?: "GENERAL",
        WorkflowSetup.prefs(this).getInt("tool06.linePercent",50).coerceIn(15,85)/100f)
    internal fun markRecognitionChange() {
        if (f9ActiveTake != null && mainControlsEnabled() && recognitionStatusAtNs > 0L) {
            recognitionTimeline.update((v255RecordedDurationNs + (SystemClock.elapsedRealtimeNanos() - recognitionStatusAtNs)) / 1000,
                recognitionSetting())
        }
    }
    private var f9ActiveTake: DevelopUgandaFivemods9DualOutputExporter.TakeMetadata? = null
    private val brandTimeline = BrandTelemetryTimeline()
    @Volatile private var f9ActualIso: Int? = null
    @Volatile private var f9ActualShutterNs: Long? = null
    @Volatile private var f9AeReadout = ""
    @Volatile private var f9AwbReadout = ""
    @Volatile private var f9AudioPeakDbfs: Double? = null
    @Volatile private var f9ActiveMic: String? = null
    private var f9SilenceStartedAtMs = 0L

    private data class IrisFrame(val cameraId: String, val physicalId: String?, val stop: Float?,
        val requested: Float?, val iso: Int?, val exposure: Long?, val received: Long,
        val evIndex: Int?, val aeMode: Int?, val aeLock: Boolean?, val aeState: Int?,
        val focal: Float?, val wb: Int?, val af: Int?, val distance: Float?, val frameNs: Long?, val requestedAeLock: Boolean?)
    @Volatile private var irisFrame: IrisFrame? = null
    private var irisOwner: androidx.camera.core.Camera? = null
    private var irisTarget: Float? = null
    private var irisError: String? = null
    private var irisRevision = 0
    private var irisSubmittedAt = 0L
    private var irisAcknowledged = false
    private var irisRequestLens: String? = null
    private var irisCacheLens: String? = null
    private var irisCachedStops = emptyList<Float>()

    internal fun irisLensKey(): String? {
        val cam = camera ?: return null
        val id = runCatching { Camera2CameraInfo.from(cam.cameraInfo).cameraId }.getOrNull() ?: return null
        val physical = irisFrame?.takeIf { it.cameraId == id }?.physicalId
        return id + "/" + (physical ?: id)
    }

    internal fun irisStops(): List<Float> {
        val cam = camera ?: return emptyList()
        val key = irisLensKey() ?: return emptyList()
        if (key == irisCacheLens) return irisCachedStops
        irisCachedStops = runCatching {
            val logical = Camera2CameraInfo.from(cam.cameraInfo)
                .getCameraCharacteristic(CameraCharacteristics.LENS_INFO_AVAILABLE_APERTURES)
                ?.filter { it.isFinite() && it > 0f }?.distinct()?.sorted().orEmpty()
            if (key.substringBefore('/') == key.substringAfter('/')) logical else {
                val manager = getSystemService(android.hardware.camera2.CameraManager::class.java)
                val physical = manager?.getCameraCharacteristics(key.substringAfter('/'))
                    ?.get(CameraCharacteristics.LENS_INFO_AVAILABLE_APERTURES)
                logical.filter { candidate -> physical?.any { it == candidate } == true }
            }
        }.getOrDefault(emptyList())
        irisCacheLens = key
        return irisCachedStops
    }

    internal fun irisWritable(): Boolean {
        val cam = camera ?: return false
        return runCatching {
            val id = Camera2CameraInfo.from(cam.cameraInfo).cameraId
            val manager = getSystemService(android.hardware.camera2.CameraManager::class.java) ?: return false
            CaptureRequest.LENS_APERTURE in manager.getCameraCharacteristics(id).availableCaptureRequestKeys.orEmpty()
        }.getOrDefault(false)
    }

    internal fun fringePreview(): android.graphics.Bitmap? =
        if (::previewView.isInitialized && cameraPreviewStreaming) previewView.bitmap else null

    internal fun irisSummary(): String {
        val cam = camera ?: return "CAMERA NOT READY"
        val stops = irisStops()
        if (stops.isEmpty()) return freshIrisFrame()?.stop?.let { "READ ONLY · f/" + it } ?: "STOPS UNKNOWN"
        if (stops.size == 1) return "FIXED · f/${stops.first()}"
        return if (irisWritable()) "${stops.size} STOPS" else "READ ONLY"
    }

    private fun freshIrisFrame(): IrisFrame? {
        val key = irisLensKey() ?: return null
        return irisFrame?.takeIf {
            it.cameraId == key.substringBefore('/') && (it.physicalId ?: it.cameraId) == key.substringAfter('/') &&
                android.os.SystemClock.elapsedRealtime() - it.received < 2000L
        }
    }

    internal fun irisFrameConfirms(target: Float, measured: Float?, requested: Float?, acknowledged: Boolean,
        receivedMs: Long, submittedMs: Long): Boolean =
        acknowledged && receivedMs > submittedMs && requested == target &&
            measured != null && kotlin.math.abs(measured - target) < 0.01f

    internal fun irisAppliedStop(): Float? {
        val frame = freshIrisFrame() ?: return null
        val target = irisTarget.takeIf { irisOwner === camera && irisRequestLens == irisLensKey() }
        return if (target == null) frame.stop else frame.stop?.takeIf {
            irisFrameConfirms(target, it, frame.requested, irisAcknowledged, frame.received, irisSubmittedAt)
        }
    }

    internal fun irisReading(): String {
        val lens = irisLensKey() ?: return "Camera is starting."
        val frame = freshIrisFrame()
        val selected = irisTarget.takeIf { irisOwner === camera && irisRequestLens == lens }
        val measured = frame?.stop
        val status = when {
            irisOwner === camera && irisError != null -> irisError.orEmpty()
            selected == null && irisTarget != null -> "Active lens readback"
            selected == null -> "Camera auto"
            irisAppliedStop() != null -> "Confirmed f/" + measured
            measured != null && frame.received > irisSubmittedAt && android.os.SystemClock.elapsedRealtime() - irisSubmittedAt >= 1500L ->
                "Requested f/" + selected + " · Still at f/" + measured
            else -> "Requested f/" + selected + " · Waiting for confirmation"
        }
        return "Lens " + lens.substringAfter('/') + " · " + status + " · " +
            (measured?.let { "Lens reports f/" + it } ?: "Awaiting lens readback")
    }

    internal fun irisEvState() = camera?.cameraInfo?.exposureState?.takeIf {
        it.isExposureCompensationSupported && it.exposureCompensationStep.toFloat() > 0f
    }

    internal fun irisEvReading(): String {
        val state = irisEvState() ?: return "Exposure control unavailable"
        val frame = freshIrisFrame()
        if (frame?.aeMode == CaptureRequest.CONTROL_AE_MODE_OFF) return "Enable auto exposure to adjust EV"
        val actual = frame?.evIndex ?: return "Waiting for EV readback"
        return java.lang.String.format(java.util.Locale.US, "Lens reports %+.2f EV", actual * state.exposureCompensationStep.toFloat())
    }

    internal fun adjustIrisEv(delta: Int, reset: Boolean = false): String {
        val state = irisEvState() ?: return "Exposure control unavailable"
        val frame = freshIrisFrame() ?: return "Waiting for camera"
        if (frame.aeMode == CaptureRequest.CONTROL_AE_MODE_OFF) return irisEvReading()
        val target = (if (reset) 0 else exposureControl.ev + delta)
            .coerceIn(state.exposureCompensationRange.lower, state.exposureCompensationRange.upper)
        v249SetExposureEv(target * state.exposureCompensationStep.toFloat())
        return java.lang.String.format(java.util.Locale.US, "Requested %+.2f EV", target * state.exposureCompensationStep.toFloat())
    }

    internal data class IrisSample(val lens: String, val stop: Float?, val bitmap: android.graphics.Bitmap, val label: String, val evIndex: Int? = null)

    internal fun irisSample(exposureComparison: Boolean = false): IrisSample? {
        if (!::previewView.isInitialized || recording != null) return null
        val frame = freshIrisFrame() ?: return null
        val stop = irisAppliedStop()
        if (stop == null && !exposureComparison) return null
        val ev = if (exposureComparison) irisEvState() ?: return null else null
        if (ev != null && (frame.evIndex != exposureControl.ev || frame.aeMode == CaptureRequest.CONTROL_AE_MODE_OFF)) return null
        val lens = irisLensKey() ?: return null
        val image = previewView.bitmap ?: return null
        val scale = minOf(1f, 480f / maxOf(image.width, image.height))
        val thumb = android.graphics.Bitmap.createScaledBitmap(image, maxOf(1, (image.width * scale).toInt()),
            maxOf(1, (image.height * scale).toInt()), true)
        if (image !== thumb) image.recycle()
        val shutter = frame.exposure?.let { java.lang.String.format(java.util.Locale.US, "%.2f ms", it / 1e6) } ?: "unknown"
        val evLabel = if (ev != null) java.lang.String.format(java.util.Locale.US, " · %+.2f EV", exposureControl.ev * ev.exposureCompensationStep.toFloat()) else ""
        return IrisSample(lens, stop, thumb, (stop?.let { "f/" + it } ?: "Aperture unreported") + evLabel + " · Shutter " + shutter + " · ISO " + (frame.iso ?: "unknown"), frame.evIndex)
    }

    internal fun mainApertureState(): MainApertureState {
        val lens = irisLensKey()
        val frame = freshIrisFrame()
        val caps = proCameraData()
        val local = lens != null && irisOwner === camera && irisRequestLens == lens
        val stops = irisStops()
        val target = if (local) irisTarget else proSensor.iris?.takeIf { it in stops }
        val confirmed = when {
            local && target != null -> irisAppliedStop() != null
            local -> irisAcknowledged && frame != null && frame.received >= irisSubmittedAt
            target != null -> frame?.stop == target && frame.requested == target
            else -> true
        }
        val ready = studioRefreshable() && cameraPreviewStreaming && !cameraBindInProgress && !cameraBindRequested
        return MainApertureState(lens, stops, frame?.stop, target,
            !operatorLocked && !proPhotosPending && frame != null &&
                CaptureRequest.LENS_APERTURE in caps?.availableCaptureRequestKeys.orEmpty(),
            ready, confirmed, irisError.takeIf { local })
    }

    internal fun chooseMainAperture(lens: String, stop: Float?) {
        val state = mainApertureState()
        if (!mainControlsEnabled() || state.lens != lens || !state.adjustable || (stop != null && stop !in state.stops)) return
        val cam = camera ?: return
        if (!submitIris(cam, stop)) { toast("Aperture request unavailable"); return }
        // Keep subsequent camera requests in sync. The immediate request edits only LENS_APERTURE
        // so a change during a take preserves the running recorder and its exposure controls.
        proSensor.iris = stop
        if (proSensor.mode == "Aperture priority" && stop == null) proSensor.mode = "Program auto"
        if (stop != null && proSensor.mode in listOf(null, "Program auto")) proSensor.mode = "Aperture priority"
        proSensorTouched = true
    }

    private fun releasePreviousPhysicalIris() {
        val cam = camera ?: return
        if (irisOwner !== cam || irisRequestLens == null || irisRequestLens == irisLensKey()) return
        // A logical camera can switch to its macro lens without creating another CameraX camera.
        if (irisTarget != null) {
            val control = Camera2CameraControl.from(cam.cameraControl)
            runCatching { clearIrisOption(control) }
            proSensor.iris = null
            if (proSensor.mode == "Aperture priority") proSensor.mode = "Program auto"
        }
        irisRevision++
        irisOwner = null
        irisRequestLens = null
        irisTarget = null
        irisError = null
    }

    private fun clearIrisOption(control: Camera2CameraControl): com.google.common.util.concurrent.ListenableFuture<Void?> {
        val config = androidx.camera.core.impl.MutableOptionsBundle.from(control.getCaptureRequestOptions())
        config.listOptions().filter { it.token == CaptureRequest.LENS_APERTURE }.forEach { config.removeOption(it) }
        return control.setCaptureRequestOptions(CaptureRequestOptions.Builder.from(config).build())
    }

    internal fun selectIris(stop: Float?): String {
        val cam = camera ?: return "Camera is starting."
        if (recording != null) return "Finish the take before adjusting the iris."
        val stops = irisStops()
        if (stops.size < 2 || !irisWritable() || (stop != null && stop !in stops)) return "This lens does not offer that adjustment."
        return if (submitIris(cam, stop)) irisReading() else "Aperture request unavailable."
    }

    private fun submitIris(cam: androidx.camera.core.Camera, stop: Float?): Boolean {
        val revision = ++irisRevision
        return runCatching {
            val control = Camera2CameraControl.from(cam.cameraControl)
            val future = if (stop == null) {
                clearIrisOption(control)
            } else {
                control.addCaptureRequestOptions(CaptureRequestOptions.Builder()
                    .setCaptureRequestOption(CaptureRequest.LENS_APERTURE, stop).build())
            }
            irisRequestLens = irisLensKey()
            irisSubmittedAt = android.os.SystemClock.elapsedRealtime()
            irisAcknowledged = false
            irisOwner = cam
            irisTarget = stop
            irisError = null
            future.addListener({
                if (irisRevision == revision && cam === camera) {
                    irisAcknowledged = runCatching { future.get() }.isSuccess
                    if (irisAcknowledged) return@addListener
                    irisTarget = null
                    irisError = "Request failed"
                }
            }, ContextCompat.getMainExecutor(this))
            true
        }.getOrDefault(false)
    }

    @Volatile private var zoomBase: MainZoomReading.Lens? = null
    @Volatile private var zoomObservation: Pair<Float, MainZoomReading.Lens?>? = null
    private val zoomSensorWidths = mutableMapOf<String, Float?>()

    internal fun audioDials54()=if(mainControlsEnabled())proDials(3).filter{
        it.name.startsWith("WAV ") || it.name=="Record microphone" || it.name=="Microphone route and level test"
    }else emptyList()

    // Use the base lens at 1× and real sensor widths. A requested ratio is never a guarantee of a physical handoff.
    internal fun stops54():List<Pair<Float,Float>>{
        val base=zoomBase?:return emptyList()
        val frame=freshIrisFrame()?:return emptyList()
        if(base.logical!=frame.cameraId)return emptyList()
        val inv=CameraDeviceProbe.latest?:return emptyList()
        val ref=inv.lens(base.physical)?.characteristics?.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE)?.width?:return emptyList()
        if(base.focal<=0f || ref<=0f)return emptyList()
        return inv.lenses.filter{it.id==base.physical || base.logical in it.parents}.flatMap{l->
            val c=l.characteristics?:return@flatMap emptyList<Pair<Float,Float>>()
            val width=c[CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE]?.width?:return@flatMap emptyList<Pair<Float,Float>>()
            c[CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS]?.filter{it>0 && width>0}?.map{it to (it*ref/(base.focal*width))}.orEmpty()
        }.distinct().sortedBy{it.second}
    }
    internal fun zoomCaption(): String = camera?.cameraInfo?.zoomState?.value?.let { MainZoomReading.ratio(it.zoomRatio) } ?: "Zoom"
    internal fun zoomDetail(): String {
        val cam = camera ?: return "Waiting for camera"
        val ratio = cam.cameraInfo.zoomState.value?.zoomRatio ?: return "Waiting for zoom"
        val observation = zoomObservation
        val frame = freshIrisFrame()
        val active = observation?.second?.takeIf { frame != null && frame.cameraId == it.logical && frame.physicalId == it.physical &&
            kotlin.math.abs(observation.first-ratio) < maxOf(.04f, ratio*.025f) }
        val base = zoomBase?.takeIf { it.logical == active?.logical }
        fun width(id: String): Float? = zoomSensorWidths.getOrPut(id) {
            runCatching { getSystemService(android.hardware.camera2.CameraManager::class.java)
                .getCameraCharacteristics(id)[CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE]?.width }.getOrNull()?.takeIf { it>0 }
        }
        val native = if (active == null || base == null) null else width(active.physical)?.let { w ->
            width(base.physical)?.let { (active.focal/w)/(base.focal/it) }
        }
        return MainZoomReading.describe(ratio,active,base,native)
    }

    private val captureLensTracker=CaptureLens.Tracker()
    private fun captureLensRequest(): CaptureLens.Ticket? {
        if (!mainControlsEnabled()) return null
        val cam=camera ?: return null
        val requested=cam.cameraInfo.zoomState.value?.zoomRatio ?: return null
        val logical=Camera2CameraInfo.from(cam.cameraInfo).cameraId
        val base=zoomBase?.takeIf { it.logical==logical }
        val optics=runCatching {
            if (Build.VERSION.SDK_INT<28) return@runCatching emptyList<CaptureLens.Optic>()
            val manager=getSystemService(android.hardware.camera2.CameraManager::class.java)
            val ids=manager.getCameraCharacteristics(logical).physicalCameraIds
            if (ids.isEmpty()) return@runCatching emptyList()
            val catalog=ids.associateWith { manager.getCameraCharacteristics(it) }
            val baseWidth=base?.let { catalog[it.physical]?.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE)?.width }
            val entries=mutableListOf<CaptureLens.Optic>()
            for ((id,c) in catalog) {
                val stops=c[CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS]
                // A variable-focal or unreported optic could overlap another lens. Do not guess.
                val mm=stops?.singleOrNull()?.takeIf { it.isFinite() && it>0 } ?: return@runCatching emptyList()
                val width=c[CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE]?.width
                val native=if (base!=null && baseWidth!=null && baseWidth>0 && width!=null && width>0)
                    (mm/width)/(base.focal/baseWidth) else null
                entries.add(CaptureLens.Optic(id,mm,native))
            }
            entries
        }.getOrDefault(emptyList())
        return captureLensTracker.begin(logical,CaptureLens.Shot(requested,optics))
    }

    private var engineBurstNumber=0
    internal fun engineRebind(){
        if(recording==null && !proPhotosPending && captureModes[captureModeIndex]=="PHOTO")bindCamera()
    }
    internal fun engineSequence(number:Int):String?{
        if(!mainControlsEnabled() || captureModes[captureModeIndex]!="PHOTO")return "Open Main Photo to arm a sequence. You can merge saved frames in every camera."
        if(recording!=null || proPhotosPending || operatorLocked || camera==null)return "Camera busy"
        val format=if(number==53)ImageCapture.OUTPUT_FORMAT_RAW else ImageCapture.OUTPUT_FORMAT_JPEG
        val formats=runCatching{ImageCapture.getImageCaptureCapabilities(camera!!.cameraInfo).supportedOutputFormats}.getOrNull()
        if(number==53 && formats?.contains(format)!=true)return "RAW capture unavailable on this lens. You can still select three compatible DNGs."
        if(boundPhoto.enabled && number!=0)return "Turn off the separate Photo Lab capture plan before this sequence."
        proSeries=when(number){54->"Exposure bracket";55->"Focus shift";else->"Standard"}
        proBurst=if(number==0)1 else 3
        engineBurstNumber=number
        proFlash=ImageCapture.FLASH_MODE_OFF
        proPhotoFormat=format
        bindCamera()
        return null
    }
    internal fun zoomBurstActive() = proSeries == ZoomBurst.mode && captureModes[captureModeIndex]=="PHOTO" && proPhotoFormat==ImageCapture.OUTPUT_FORMAT_JPEG
    internal fun toggleZoomBurst() {
        if (recording!=null || proPhotosPending || operatorLocked) { toast("Finish the current take first"); return }
        if (zoomBurstActive()) { proSeries="Standard"; return }
        val changeFormat = proPhotoFormat != ImageCapture.OUTPUT_FORMAT_JPEG
        proPhotoFormat = ImageCapture.OUTPUT_FORMAT_JPEG
        proSeries = ZoomBurst.mode
        if (captureModes[captureModeIndex]!="PHOTO") cycleCaptureMode() else if (changeFormat) bindCamera()
        toast("Zoom burst ready · hold on a stationary subject")
    }

    private val stillLensCallback=object:android.hardware.camera2.CameraCaptureSession.CaptureCallback() {
            override fun onCaptureStarted(session:android.hardware.camera2.CameraCaptureSession, request:CaptureRequest, timestamp:Long, frameNumber:Long) {
                if (request[CaptureRequest.CONTROL_CAPTURE_INTENT]==CaptureRequest.CONTROL_CAPTURE_INTENT_STILL_CAPTURE)
                    captureLensTracker.start(session.device.id,frameNumber,timestamp)
            }
            override fun onCaptureCompleted(session:android.hardware.camera2.CameraCaptureSession, request:CaptureRequest, result:android.hardware.camera2.TotalCaptureResult) {
                if(request[CaptureRequest.CONTROL_CAPTURE_INTENT]!=CaptureRequest.CONTROL_CAPTURE_INTENT_STILL_CAPTURE) return
                val physical=if(Build.VERSION.SDK_INT>=29) result[android.hardware.camera2.CaptureResult.LOGICAL_MULTI_CAMERA_ACTIVE_PHYSICAL_ID] else null
                captureLensTracker.result(session.device.id,result.frameNumber,result[android.hardware.camera2.CaptureResult.SENSOR_TIMESTAMP],physical,NaturalDetail.image(result))
            }
    }

    private var boundPhoto=PhotoSettings()
    private var lastProbeAttempt=false
    internal fun stillId()=camera?.cameraInfo?.let {DevelopUgandaLensIntelligence.cameraIdOf(it)}
    private val photoScan=PhotoFocus()
    private val modeConsole by lazy {ModeConsole(this,currentCameraPage(),{captureModes[captureModeIndex]=="PHOTO"},{camera},
        {recording!=null || proPhotosPending || statusSegmentRestartPending || crashSafeRestartPending || exposureControl.filming || operatorLocked},
        ::releaseCameraForModeSwitch,::bindCamera)}
    private fun stillPage()=if(mainControlsEnabled() && intent.getStringExtra(PhotoLab.EXTRA)==DevelopUgandaCameraPage.LIVE.name)
        DevelopUgandaCameraPage.LIVE else currentCameraPage()
    private fun photoPlan()=PhotoPlan.read(this,stillPage())
    private fun stillBuilder()=ImageCapture.Builder().also { builder ->
        if(mainControlsEnabled()) androidx.camera.camera2.interop.Camera2Interop.Extender(builder).setSessionCaptureCallback(stillLensCallback)
    }

    internal val performance973=Performance973()
    private var automaticRetries973=0
    private fun idle973()=cameraUiReady && cameraActivityResumed && !isFinishing && !isDestroyed &&
        recording==null && !proPhotosPending && !statusSegmentRestartPending && !crashSafeRestartPending &&
        !exposureControl.betweenSegments && !exposureControl.filming && !operatorLocked &&
        !cameraBindInProgress && !cameraProviderRequestInFlight && !zoomBurstCapturing && !releaseAfterRecordingFinalizes &&
        ModeFaces.session()==null
    private val sensorWatch973=object:Runnable{
        override fun run(){
            if(!cameraActivityResumed || isFinishing || isDestroyed)return
            if(cameraPreviewStreaming && hasWindowFocus() && automaticRetries973<1 &&
                !intent101.active && !Routes102.busy() && idle973() &&
                (performance973.cadence.stalled(SystemClock.elapsedRealtime()) ||
                 performance973.cadence.briefStall102(SystemClock.elapsedRealtime()))){
                automaticRetries973++
                vision101?.field?.retried()
                performance973.fault="Sensor updates stopped · retried once"
                bindCamera()
            }
            uiHandler.postDelayed(this,2200)
        }
    }
    internal fun retry973(){
        if(!idle973() || !Performance973.granted(this,Manifest.permission.CAMERA)){
            toast("Retry from an idle camera with permission");return
        }
        cameraPreviewRecoveryAttempts=0
        if(provider==null)startCamera() else bindCamera()
    }
    private fun deviceIssue973()=Performance973.cameraError(camera?.cameraInfo?.cameraState?.value?.error?.code)
    internal fun report973():String=buildString {
        appendLine(Performance973.permissions(this@DevelopUgandaCameraActivity))
        appendLine("Preview  ·  "+if(cameraPreviewStreaming)"streaming" else "waiting")
        val video=videoCapture?.resolutionInfo?.resolution
        appendLine("Video profile  ·  "+(video?.toString()?:"unbound or photo mode"))
        val formats=camera?.cameraInfo?.let { info->runCatching{Recorder.getVideoCapabilities(info)
            .getSupportedQualities(if(wantsVideoHdr()) DynamicRange.HLG_10_BIT else DynamicRange.SDR).size}.getOrNull() }
        appendLine("Advertised encoder profiles  ·  "+(formats?:"unknown"))
        appendLine("Storage  ·  ${space9712()/1048576L} MB free")
        val stats=performance973.cadence
        appendLine("Sensor samples  ·  ${stats.samples}     Gaps  ·  ${stats.gaps}")
        appendLine("Preview analysis  ·  "+if(performance973.busy())"reduced" else "normal")
        appendLine("Automatic stall retries  ·  $automaticRetries973 / 1")
        deviceIssue973()?.let{appendLine(it)}
        performance973.fault?.let{appendLine("Last issue  ·  $it")}
        append("Retry keeps your format. Active takes are protected.")
    }
    override fun onTrimMemory(level:Int){
        super.onTrimMemory(level)
        performance973.trim()
        vision101?.trim102()
    }

    private val f9CaptureCallback =
        object : android.hardware.camera2.CameraCaptureSession.CaptureCallback() {
            override fun onCaptureFailed(session:android.hardware.camera2.CameraCaptureSession,request:android.hardware.camera2.CaptureRequest,failure:android.hardware.camera2.CaptureFailure){
                masterVideo.captureFault33(false)
            }
            override fun onCaptureBufferLost(session:android.hardware.camera2.CameraCaptureSession,request:android.hardware.camera2.CaptureRequest,target:android.view.Surface,frameNumber:Long){
                masterVideo.captureFault33(true)
            }
            override fun onCaptureCompleted(
                session: android.hardware.camera2.CameraCaptureSession,
                request: android.hardware.camera2.CaptureRequest,
                result: android.hardware.camera2.TotalCaptureResult
            ) {
                result[android.hardware.camera2.CaptureResult.SENSOR_TIMESTAMP]?.let {
                    performance973.cadence.frame(it,SystemClock.elapsedRealtime())
                }
                val physical = if (android.os.Build.VERSION.SDK_INT >= 29)
                    result.get(android.hardware.camera2.CaptureResult.LOGICAL_MULTI_CAMERA_ACTIVE_PHYSICAL_ID) else null
                val isStill=request[CaptureRequest.CONTROL_CAPTURE_INTENT]==CaptureRequest.CONTROL_CAPTURE_INTENT_STILL_CAPTURE
                if (!isStill && mainControlsEnabled() && android.os.Build.VERSION.SDK_INT>=30) {
                    val zoom = result.get(android.hardware.camera2.CaptureResult.CONTROL_ZOOM_RATIO)
                    val focal = result.get(android.hardware.camera2.CaptureResult.LENS_FOCAL_LENGTH)
                    val lens = if (physical != null && focal != null && focal > 0) MainZoomReading.Lens(session.device.id,physical,focal) else null
                    flicker12=when(result[android.hardware.camera2.CaptureResult.STATISTICS_SCENE_FLICKER]){
                        android.hardware.camera2.CaptureResult.STATISTICS_SCENE_FLICKER_50HZ->50
                        android.hardware.camera2.CaptureResult.STATISTICS_SCENE_FLICKER_60HZ->60
                        else->0
                    }
                    val width12=result[android.hardware.camera2.CaptureResult.SCALER_CROP_REGION]?.width()
                    crop12=if(width12!=null&&width12>0)proCharacteristics?.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE)?.width()?.toFloat()?.div(width12) else null
                    zoomObservation = zoom?.let { it to lens }
                    if (lens != null && zoom != null && zoom in .995f..1.005f) zoomBase = lens
                }
                if(!isStill)masterVideo.frame(result)
                if(!isStill)photoScan.update(result[android.hardware.camera2.CaptureResult.CONTROL_AF_STATE],
                    result[android.hardware.camera2.CaptureResult.CONTROL_AE_STATE])
                val previousFrame = irisFrame
                irisFrame = IrisFrame(session.device.id, physical, result.get(android.hardware.camera2.CaptureResult.LENS_APERTURE),
                    request.get(CaptureRequest.LENS_APERTURE), result.get(android.hardware.camera2.CaptureResult.SENSOR_SENSITIVITY),
                    result.get(android.hardware.camera2.CaptureResult.SENSOR_EXPOSURE_TIME), android.os.SystemClock.elapsedRealtime(),
                    result.get(android.hardware.camera2.CaptureResult.CONTROL_AE_EXPOSURE_COMPENSATION),
                    result.get(android.hardware.camera2.CaptureResult.CONTROL_AE_MODE),
                    result.get(android.hardware.camera2.CaptureResult.CONTROL_AE_LOCK),
                    result.get(android.hardware.camera2.CaptureResult.CONTROL_AE_STATE),
                    result.get(android.hardware.camera2.CaptureResult.LENS_FOCAL_LENGTH),
                    result.get(android.hardware.camera2.CaptureResult.CONTROL_AWB_MODE),
                    result.get(android.hardware.camera2.CaptureResult.CONTROL_AF_MODE),
                    result.get(android.hardware.camera2.CaptureResult.LENS_FOCUS_DISTANCE),
                    result.get(android.hardware.camera2.CaptureResult.SENSOR_FRAME_DURATION), request.get(CaptureRequest.CONTROL_AE_LOCK))
                if (previousFrame?.physicalId != physical && previousFrame?.cameraId == session.device.id) {
                    runOnUiThread { releasePreviousPhysicalIris() }
                }
                coachAf95=result.get(android.hardware.camera2.CaptureResult.CONTROL_AF_STATE)
                interviewLensDistance = result.get(android.hardware.camera2.CaptureResult.LENS_FOCUS_DISTANCE)
                f9ActualIso =
                    result.get(android.hardware.camera2.CaptureResult.SENSOR_SENSITIVITY)
                f9ActualShutterNs =
                    result.get(android.hardware.camera2.CaptureResult.SENSOR_EXPOSURE_TIME)
                f9AeReadout = f9AeReadout(
                    result.get(android.hardware.camera2.CaptureResult.CONTROL_AE_STATE),
                    result.get(android.hardware.camera2.CaptureResult.CONTROL_AE_LOCK)
                )
                f9AwbReadout = f9AwbReadout(
                    result.get(android.hardware.camera2.CaptureResult.CONTROL_AWB_STATE),
                    result.get(android.hardware.camera2.CaptureResult.CONTROL_AWB_LOCK)
                )
                if (!isStill) irisFrame?.received?.let(::refreshAdaptiveNightPreview)
                f12CameraShell?.onFrame()
            }
        }
    private var interviewMeterAt = 0L
    private var interviewSmooth = false
    private var interviewRack = false
    private var interviewRackToken = 0
    private var interviewLensOwner: androidx.camera.core.Camera? = null
    @Volatile private var interviewLensDistance: Float? = null
    private val interviewDistances = mutableMapOf<Int, Float>()
    private val interviewAeLock get()=exposureControl.wantAe
    private val interviewWbLock get()=exposureControl.wantWb
    private var interviewHudView: DevelopUgandaInterviewHudView? = null
    private lateinit var v255MonitorView: DevelopUgandaV255ProMonitorView
    private lateinit var focusReticleView: TextView
    private lateinit var horizonGuardView: DevelopUgandaArtificialHorizonView
    private lateinit var motionGuardView: TextView
    private lateinit var lightAdvisorView: TextView
    private lateinit var audioGuardView: TextView
    private lateinit var thermalGuardView: TextView
    private lateinit var previewModeToneView: View

    private lateinit var brandView: TextView
    private lateinit var statusView: TextView
    private lateinit var timecodeView: TextView
    private lateinit var formatView: TextView
    private lateinit var locationView: TextView
    private lateinit var weatherView: TextView
    private lateinit var systemView: TextView
    private lateinit var recordButton: ProfessionalRecordButton
    private lateinit var lensButton: Button
    private lateinit var torchButton: Button
    private lateinit var zoomSeek: SeekBar
    private lateinit var exposureSeek: SeekBar
    private lateinit var sceneButton: Button
    private lateinit var lookButton: Button
    private lateinit var qualityButton: Button
    private lateinit var captureModeButton: Button
    private lateinit var colorButton: Button
    private lateinit var identityButton: Button
    private lateinit var viewModeButton: Button
    private lateinit var settingsButton: Button
    private lateinit var guidesButton: Button
    private lateinit var resetButton: Button
    private lateinit var settingsSummaryView: TextView
    private lateinit var reportRecordState: ReportRecordStateView
    private lateinit var brandResultView: DevelopUgandaResultStateView
    private var brandResultGeneration = 0L
    private var capacityLastMeasuredAtMs = 0L
    private var capacityMinutesMeasured: Int? = null

    private lateinit var bottomDeck: LinearLayout
    private lateinit var modeRow: LinearLayout
    private lateinit var identityRow: LinearLayout
    private lateinit var reportToolsRow: LinearLayout
    private lateinit var reportAdvancedRow: LinearLayout
    private lateinit var zoomRow: LinearLayout
    private lateinit var exposureRow: LinearLayout
    private lateinit var actionRow: LinearLayout

    private lateinit var autoUiButton: Button
    private lateinit var lockButton: Button
    private lateinit var integrityButton: Button
    private lateinit var capabilitiesButton: Button
    private lateinit var cleanModeButton: Button
    private lateinit var hudSizeButton: Button
    private lateinit var hudContrastButton: Button
    private lateinit var hudBackingButton: Button
    private lateinit var reportPresetButton: Button
    private lateinit var autoDirectorButton: Button
    private lateinit var assistButton: Button
    private lateinit var directorButton: Button
    private lateinit var continuityButton: Button
    private lateinit var healthButton: Button
    private lateinit var brandMetadataButton: Button
    private lateinit var reportDisplayRow: LinearLayout
    private lateinit var reportOutputRow: LinearLayout
    private lateinit var reportDirectorRow: LinearLayout

    private val reportPresetLabels =
        arrayOf(
            "CUSTOM",
            "FIELD",
            "OUTDOOR",
            "NIGHT",
            "INTERVIEW",
            "CINEMA"
        )

    private var reportPresetIndex = 5

    private var autoDirectorEnabled = false
    private var autoDirectorLastSwitchMs = 0L
    private var autoDirectorReason = "MANUAL"

    private val reportHudLabels =
        arrayOf(
            "COMPACT",
            "STANDARD",
            "LARGE"
        )

    private val reportHudScales =
        floatArrayOf(
            1.04f,
            1.16f,
            1.28f
        )

    private var reportHudSizeIndex = 1

    private val reportHudContrastLabels =
        arrayOf(
            "SOFT",
            "BALANCED",
            "STRONG"
        )

    private var reportHudContrastIndex = 1

    private val reportHudBackingLabels =
        arrayOf(
            "NONE",
            "SOFT",
            "STRONG"
        )

    private var reportHudBackingIndex = 1

    private var halfPreviewMode = false
    private var detailedSettingsVisible = false
    // General Improve 4: pro-camera overlays start clean. Framing guides remain
    // available as an explicit operator choice; they are never forced on by a
    // shooting preset.
    private var previewGuidesEnabled = false
    private var autoHideOperatorUi = true
    private var operatorLocked = false
    private var integrityEnabled = true
    private var operatorControlsHidden = false
    private var cleanModeEnabled = false

    // V251 PRO ASSIST ENGINE
    // Screen aids and saved-media policy are intentionally independent:
    // the operator can keep a full HUD while the saved master stays clean.
    private var v251CleanMasterRecord = true
    private val v271SettingHistory = java.util.ArrayDeque<Pair<String, String>>()
    private var v251FaceExposurePriority = true
    private var v251ProAssistEnabled = false
    private var v251LastFaceMeterMs = 0L

    // V277 LIGHTING + EXPOSURE INTELLIGENCE
    // Normalized primary-face position from the existing screen-only ML Kit overlay.
    // Used only to sample the preview for exposure guidance; never written to media.
    private var v277PrimaryFaceX: Float? = null
    private var v277PrimaryFaceY: Float? = null
    private var movingFace32 = 0L
    private var faceSample32:Triple<Float,Float,Long>? = null
    private var v277PrimaryFaceArea: Float? = null
    private var v277LastFaceSeenMs: Long = 0L


    // V255 PRO MONITOR + TRACKING
    // New features remain opt-in and screen-only unless they control the real
    // CameraX / Camera2 focus, metering or thermal policy explicitly.
    private var v255SubjectTracking = "OFF"
    private var v255TrackingResponseState = "NORMAL"
    private var v255WaveformOn = false
    private var v255FalseColorOn = false
    private var v255FalseColorStrengthState = 40
    private var v255AudioHeadroomOn = true
    private var v255AudioHeadroomTargetState = -12
    private var v255PerformanceMonitorOn = true
    private var v255ThermalPolicyState = "AUTO SAFE"
    private var v255FocusPullOn = false
    private var v255FocusAState = 20
    private var v255FocusBState = 75
    private var v255FocusPullMsState = 1200
    private var v255FocusPullGeneration = 0
    private var v255FocusPullRunning = false
    private var v255LastTrackMeterMs = 0L
    private val trackingWindow=TrackingWindow()
    @Volatile private var v255RecordedDurationNs = 0L
    @Volatile private var v255RecordedBytes = 0L

    // V256 TACTILE CONTROL + CLEAN CAM
    // These preferences only affect operator control feel and timecode behaviour.
    // They never change the V252/V253/V254/V255 camera colour palette.
    private var v256SwitchHapticsOn = true
    private var v256SwitchMotionOn = true
    private var v256TimecodeModeState = "REC RUN"
    private var v256FreeRunAnchorRealtime = SystemClock.elapsedRealtime()

    // V257 RECORD CORE + MOTION UI
    // Recording-core settings are real CameraX-facing controls where the public API supports them.
    // Home motion is operator-only and never changes recorded pixels.
    private var v257BitrateModeState = "STANDARD"
    private var v257RecordingWatchdogOn = true
    private var v257ClipSafeFeedbackOn = true
    private var v257HomeMotionOn = true
    private var v257HomeMotionStyleState = "SUBTLE"
    private var v257ReadyPulseOn = false
    private var v257ReadyPulsePhase = false
    private var v257LastWatchdogNotice = ""

    // V259 SMART SHOOT + MEDIA INTELLIGENCE
    // Decision support remains truthful: scores are derived from device state,
    // existing shot warnings and real ML scene labels. Nothing is burned into media.
    private var v259SmartExposureAssistOn = true
    private var v259SmartRecordCheckOn = true
    private var v259ConfidenceMeterOn = true
    private var v259ConfidenceProfileState = "NORMAL"
    private var v259SceneSuggestionsOn = true
    private var v259HorizonAssistOn = false
    private var v259StabilityAssistOn = true
    private var v259TakeFlagsOn = true

    // A physical record control must not double-trigger while CameraX is
    // moving between READY, STARTING, RECORDING and FINALISING.
    private var lastRecordControlTapMs = 0L

    // V260 PROJECT CONTROL + FAILSAFE
    // Project/slate state is metadata + file organization only. It does not alter recorded pixels.
    // Storage reservation and thermal strategy affect preflight safety thresholds truthfully.
    private var v260ProjectModeOn = true
    private var v260ProjectNameState = "FIELD PROJECT"
    private var v260CameraNameState = "CAM A"
    private var v260SceneNumberState = 1
    private var v260TakeNumberState = 1
    private var v260AutoTakeCounterOn = true
    private var v260StorageReservationOn = true
    private var v260StorageReserveGbState = 2
    private var v260ThermalStrategyState = "BALANCED"
    private var v260ActiveSceneNumber = 1
    private var v260ActiveTakeNumber = 1

    // V261 PRO CAM • DIRECTOR MONITOR
    // Scope and framing tools are screen-only. Shutter angle uses the existing
    // real Camera2 manual exposure path only where the lens exposes manual sensor control.
    private var v261RgbParadeOn = false
    private var v261VectorscopeOn = false
    private var v261SkinToneReferenceOn = true
    private var v261HighlightShadowAssistOn = true
    private var v261FrameGuidesOn = false
    private var v261FrameGuideAspectState = "2.39:1"
    private var v261DirectorHudModeState = "STANDARD"
    private var v261AnamorphicRatioState = "OFF"

    // V262 PRO CAM • REMOTE DIRECTOR + MULTI-CAM FOUNDATION
    // The camera phone hosts a PIN-authenticated local-LAN control/preview service.
    // Remote preview is deliberately low bandwidth and never replaces the local CameraX master.
    private var v262RemoteHostOn = false
    private var v262RemotePreviewOn = true
    private var v262RemoteControlOn = true
    private var v262RecordPriorityOn = true
    private var v262AutoReconnectOn = true
    private var v262DirectorMarkersOn = true
    private var v262PreviewQualityState = "BALANCED"
    private var v262PairingPinState = "2626"
    private var v262RemoteServer: DevelopUgandaV262RemoteServer? = null
    private val v262RemoteMarkers = mutableListOf<String>()

    // V263 PRO CAM • MULTI-CAM DIRECTOR
    // These preferences control only director-side grouping, sync-command behaviour and UI.
    // They never reduce or redirect the local CameraX master recording.
    private var v263SyncRecordOn = true
    private var v263TallyOn = true
    private var v263AutoPreviewQualityOn = true
    private var v263SyncSlateOn = true
    private var v263GridMotionOn = true
    private var v263MaxCamerasState = 4
    private var v263DefaultGroupState = "ALL"

    // V264 PRO CAM • LIVE CUT + AUTO-SYNC
    // Director-side edit decisions, clock maps and diagnostics never replace local masters.
    private var v264CutRecordingOn = true
    private var v264ProgramTallyOn = true
    private var v264AutoClockSyncOn = true
    private var v264PushCameraSettingsOn = true
    private var v264HandoffSuggestionOn = true
    private var v264NetworkDiagnosticsOn = true
    private var v264DirectorMotionOn = true
    private var v264ExportFormatState = "JSON"
    private var v264TransportModeState = "AUTO"

    // V265 PRO CAM • PROXY SYNC + REVIEW
    // Separate low-bitrate review proxies are created only after a successful master finalize.
    // Masters stay untouched on each camera phone.
    private var v265ProxyEnabledState = true
    private var v265AutoTransferState = true
    private var v265ProxyQualityState = "BALANCED"
    private var v265ProxyIntegrityState = true
    private var v265ReviewMotionState = true

    private var gestureDownX = 0f
    private var gestureDownY = 0f
    private var focusPunchIn = false
    private var gestureStartZoom = 1f
    private var gestureStartExposure = 0
    private var gestureMoved = false
    private var lastPreviewTapMs = 0L
    private var focusLongPressTriggered = false
    private var focusLockActive = false
    private var focusAttempted = false
    private var focusSuccessful: Boolean? = null
    private var preflightApprovedOnce = false
    private var shotAssistModeIndex = DevelopUgandaShotAssistView.MODE_OFF
    private val shotAssistModeLabels = arrayOf("OFF", "PEAK", "ZEBRA", "BOTH")
    private val recordingWarningsSeen = linkedSetOf<String>()
    private lateinit var autoViewLabeler: ImageLabeler
    private var autoViewBusy = false
    private var autoViewSummary = "AUTO VIEW • analysing scene"

    private val directorRunnable =
        object : Runnable {
            override fun run() {
                if (
                    ::directorOverlayView.isInitialized
                ) {
                    directorOverlayView.visibility =
                        if (
                            (isInterviewCamera() || directorEnabled || v255SubjectTracking != "OFF") &&
                            !cleanModeEnabled
                        ) {
                            View.VISIBLE
                        } else {
                            View.GONE
                        }

                    directorOverlayView.setDirectorEnabled(
                        isInterviewCamera() || headFocusActive() || directorEnabled || v251FaceExposurePriority || v259SmartExposureAssistOn || v255SubjectTracking != "OFF"
                    )
                }

                if (::v255MonitorView.isInitialized) {
                    v255MonitorView.visibility =
                        if (v261MonitorVisible() && !cleanModeEnabled) View.VISIBLE else View.GONE
                }

                val lightScopeActive = viewfinderControls?.showingLightScope == true
                val stripExposure = mainControlsEnabled() &&
                    (v261HighlightShadowAssistOn || stripHighlightWarnings() || viewfinderControls?.showingNight == true)
                if (
                    (vision101?.due102(pressure101(),recording!=null)==true || lightScopeActive || stripExposure || viewfinderControls?.measuringHighlights == true || proSensor.metersIso || motionEventsEnabled() || isInterviewCamera() || headFocusActive() || directorEnabled || v251FaceExposurePriority || v259SmartExposureAssistOn || v255SubjectTracking != "OFF" || v255MonitorNeedsFrames() || DevelopUgandaV277LightingExposure.bool(this@DevelopUgandaCameraActivity, "lighting_coach", true)) &&
                    (!cleanModeEnabled || proSensor.metersIso || viewfinderControls?.measuringHighlights == true) &&
                    cameraPreviewStreaming &&
                    ::previewView.isInitialized &&
                    ::directorOverlayView.isInitialized &&
                    previewView.width > 0 &&
                    previewView.height > 0 && performance973.sample(0)
                ) {
                    val bitmap =
                        try {
                            previewView.bitmap
                        } catch (_: Exception) {
                            null
                        }

                    if (
                        bitmap != null
                    ) {
                        if (isInterviewCamera() || headFocusActive() || directorEnabled || v251FaceExposurePriority || v259SmartExposureAssistOn || v255SubjectTracking != "OFF") {
                            directorOverlayView.submitFrame(
                                bitmap,
                                isInterviewCamera() || isDirectorPeopleMode()
                            )
                        }

                        if (
                            ::v255MonitorView.isInitialized &&
                            (stripExposure || v255MonitorNeedsFrames())
                        ) {
                            v255MonitorView.submitFrame(bitmap, if (stripExposure) exposureLensKey() else null)
                        }

                        vision101?.takeIf{it.active}?.let { vision ->
                            runCatching{vision.offer(bitmap,frame101(),pressure101(),recording!=null)}
                        }
                        // V277: reuse the already-acquired PreviewView bitmap for a
                        // screen-only exposure/light reading. No CameraX use case is
                        // added and no V277 guide can be burned into the saved master.
                        try {
                            viewfinderControls?.highlightFrame(bitmap, proZebra)
                            if (proSensor.metersIso && viewfinderControlsEnabled()) meterMainShutter(bitmap)
                            motionEventsView?.submitFrame(bitmap)
                            val scopeLens = exposureLensKey()
                            lightScopeSample = DevelopUgandaV277LightingExposure.analysePreview(
                                this@DevelopUgandaCameraActivity,
                                bitmap,
                                v277PrimaryFaceX.takeIf { SystemClock.elapsedRealtime() - v277LastFaceSeenMs < 1800L },
                                v277PrimaryFaceY.takeIf { SystemClock.elapsedRealtime() - v277LastFaceSeenMs < 1800L },
                                v277PrimaryFaceArea.takeIf { SystemClock.elapsedRealtime() - v277LastFaceSeenMs < 1800L },
                                scopeActive = lightScopeActive,
                            )
                            lightScopeLens = scopeLens
                            lightScopeCapturedAt = SystemClock.elapsedRealtime()
                        } catch (_: Exception) {
                        }
                    }
                }

                uiHandler.postDelayed(
                    this,
                    RecordPressure9721.delay(thermalStatus, when {
                        vision101?.watching==true && recording==null && !pressure101()->if(vision101?.speed==4)200L else 330L
                        proSensor.metersIso || objectTrackingActive() || viewfinderControls?.measuringHighlights == true -> 340L
                        lightScopeActive || stripExposure || headFocusActive() || motionEventsEnabled() || v255SubjectTracking != "OFF" || v255MonitorNeedsFrames() ||
                            DevelopUgandaV277LightingExposure.bool(this@DevelopUgandaCameraActivity, "lighting_coach", true) -> 620L
                        else -> 1100L
                    })
                )
            }
        }

    private val hideFocusReticleRunnable =
        Runnable {
            if (
                ::focusReticleView.isInitialized &&
                !focusLockActive
            ) {
                focusReticleView.visibility =
                    View.GONE
            }
        }

    private val focusLockRunnable =
        Runnable {
            if (
                !gestureMoved &&
                !operatorLocked &&
                ::previewView.isInitialized
            ) {
                focusLongPressTriggered =
                    true

                togglePersistentFocusLock(
                    gestureDownX,
                    gestureDownY
                )
            }
        }

    private val v257HomeMotionRunnable =
        object : Runnable {
            override fun run() {
                if (
                    !v257HomeMotionOn ||
                    !v257ReadyPulseOn ||
                    recording != null ||
                    !::recordButton.isInitialized
                ) {
                    if (::recordButton.isInitialized) {
                        recordButton.animate().cancel()
                        recordButton.scaleX = 1f
                        recordButton.scaleY = 1f
                        recordButton.alpha = 1f
                    }
                    return
                }

                val scale =
                    when (v257HomeMotionStyleState) {
                        "NORMAL" -> 1.035f
                        "REDUCED" -> 1.012f
                        else -> 1.022f
                    }
                val duration =
                    when (v257HomeMotionStyleState) {
                        "NORMAL" -> 680L
                        "REDUCED" -> 980L
                        else -> 820L
                    }
                val target = if (v257ReadyPulsePhase) 1f else scale
                val targetAlpha = if (v257ReadyPulsePhase) 1f else 0.94f
                v257ReadyPulsePhase = !v257ReadyPulsePhase

                recordButton.animate()
                    .scaleX(target)
                    .scaleY(target)
                    .alpha(targetAlpha)
                    .setDuration(duration)
                    .start()

                uiHandler.postDelayed(this, duration + 80L)
            }
        }

    private val v257RecordingWatchdogRunnable =
        object : Runnable {
            override fun run() {
                if (recording == null || !v257RecordingWatchdogOn) return

                val free = freeStorageGb()
                val battery = batteryPct()
                val criticalStorage = free != null && free <= 0L
                val criticalBattery = battery != null && battery <= 2

                if (criticalStorage || criticalBattery) {
                    val reason = if (criticalStorage) "STORAGE CRITICAL" else "BATTERY CRITICAL"
                    if (v257LastWatchdogNotice != reason) {
                        v257LastWatchdogNotice = reason
                        toast("$reason • FINALIZING CLIP SAFELY")
                    }
                    try {
                        recording?.stop()
                    } catch (_: Exception) {
                    }
                    return
                }

                val v276Warnings = DevelopUgandaV276RecordingSafety.observeRecordingHealth(this@DevelopUgandaCameraActivity)
                if (v276Warnings.isNotEmpty()) recordingWarningsSeen.addAll(v276Warnings)

                val warning =
                    when {
                        free != null && free <= 2L -> "STORAGE LOW • ${free}GB"
                        battery != null && battery <= 5 -> "BATTERY LOW • ${battery}%"
                        thermalStatus >= PowerManager.THERMAL_STATUS_SEVERE -> "THERMAL ${thermalStateLabel()}"
                        v276Warnings.isNotEmpty() -> v276Warnings.first()
                        else -> ""
                    }

                if (warning.isNotBlank() && warning != v257LastWatchdogNotice) {
                    v257LastWatchdogNotice = warning
                    toast("RECORD WATCHDOG • $warning")
                }

                uiHandler.postDelayed(this, 1500L)
            }
        }

    private val autoHideRunnable =
        Runnable {
            if (
                autoHideOperatorUi &&
                recording != null
            ) {
                setReportOperatorControlsHidden(
                    true
                )
            }
        }

    private var provider: ProcessCameraProvider? = null
    private var camera: Camera? = null
    private var videoCapture: VideoCapture<Recorder>? = null
    private var imageCapture: ImageCapture? = null
    private var recording: Recording? = null
    private fun space9712()=android.os.Environment.getExternalStorageDirectory().usableSpace

    private val checkpoint33=Checkpoint33()
    private val watch9712 by lazy { Guard9712(this,::space9712){reason->
        if(recording!=null){
            cancelCrashSafeContinuation();cancelStatusSegmentation();f12ProtectionStopRequested=true
            Toast.makeText(this,"$reason · saving take",Toast.LENGTH_SHORT).show()
            runCatching{recording?.stop()}
        }
    } }
    private var overlayEffect: OverlayEffect? = null
    private var automaticSocialTransformer: Transformer? = null
    private var automaticSocialExportActive = false
    private var additiveDeliveryTransformer: Transformer? = null
    private var additiveDeliveryExportActive = false
    private val additiveDeliveryQueue = ArrayDeque<AdditiveDeliveryRequest>()
    private var statusSegmentRestartPending = false
    private var crashSafeTake: DevelopUgandaCrashSafeTake? = null
    private var crashSafeTakeRoot = ""
    private var crashSafeRestartPending = false
    private var crashSafeSegmentContinuation = false
    private var crashSafeSegmentStopRequested = false
    private var f12ProtectionStopRequested = false
    internal fun interviewHeat116()=thermalStatus
    internal fun interviewMic116():Double?=audioAmplitude.takeIf{recording!=null && !studioMuted && it.isFinite() && it>=0}
    internal var readings27: InterviewLive27? = null
        private set
    internal fun title27() = interviewSpeakerSettings()
    private var interviewAnalysisEnabled = true
    private var interviewBurnInEnabled = false
    private var interviewTwoShotEnabled = false
    private var selectedCameraDeviceId: String? = null
    private var directorEnabled = false
    private var lastV233ColorMonitorKey = ""
    private var v229ColorOverlayLabel = "AUTO"
    private var useFront = false
    private var torchOn = false

    private data class AdditiveDeliveryRequest(
        val inputUri: Uri,
        val sourceName: String,
        val profile: DevelopUgandaModeProfile,
        val flowerColour: Boolean
    )

    private val sceneModes = listOf(
        "REPORTER",
        "NEWS",
        "CINEMA",
        "MOVIE",
        "OUTDOOR",
        "INDOOR",
        "NIGHT",
        "INTERVIEW",
        "DOCUMENTARY"
    )
    private val lookModes = listOf(
        "CLEAN",
        "NATURAL",
        "WARM",
        "COOL",
        "TEAL",
        "GOLD",
        "SOFT",
        "SUNSET",
        "BLUE HOUR",
        "NIGHT",
        "MONO"
    )
    // V203 capability-driven recording profiles.
    // SOCIAL FHD remains the safest upload master for TikTok/Instagram.
    private val qualityModes = listOf(
        "SOCIAL FHD",
        "SOCIAL 60",
        "MASTER UHD",
        "UHD 60",
        "MASTER HDR",
        "SOCIAL HDR",
        "ACTION STAB",
        "ACTION 60",
        "LOW LIGHT",
        "FAST HD"
    )
    private val captureModes = listOf(
        "VIDEO",
        "PHOTO"
    )
    private var sceneIndex = 2
    private var lookIndex = 0
    private var qualityIndex = 2
    private var captureModeIndex = 0
    private var sceneExposureTarget = 0

    private var v244ShutterAngle = 0
    private var v244Iso = 0
    private var v244WhiteBalanceIndex = 0
    private var v246ImageEngineEnabled = true
    private var v246HighlightProtectEnabled = true
    private var v246LastImageEngineStatus = "AUTO ISP"
    private var v247AdaptiveDetailEnabled = true
    private var v247MotionGuideEnabled = true
    private var v247LastDetailStatus = "ADAPTIVE"
    private val v244WhiteBalanceLabels = arrayOf("AUTO", "DAYLIGHT", "CLOUDY", "TUNGSTEN", "FLUORESCENT")

    private var activeVideoFpsLabel = "AUTO FPS"
    private var activeVideoStabilizationLabel = "STAB AUTO"
    private var activeVideoDynamicRangeLabel = "SDR"
    private var activeVideoAspectLabel = "9:16 SOCIAL SAFE"
    // FIX4 core delivery state. These are the capabilities actually selected
    // for the current CameraX session, not promises made by the UI labels.
    internal fun restoreStabilisation(b:androidx.camera.camera2.interop.CaptureRequestOptions.Builder){
        masterVideo.format?.applyStab(b)
    }
    internal fun mixedSdr()=activeVideoDynamicRangeLabel.startsWith("SDR")
    internal fun hasSdrMaster()=masterVideo.format?.hdr==false
    private val masterVideo by lazy { VideoRecorder(this,currentCameraPage()) }
    private val resolution by lazy { RecordingResolution(this,currentCameraPage(),{ recording!=null },::bindCamera) { previewView } }
    private var coreDeliveredProfileLabel = "DEVICE AUTO"
    private var coreDeliveredBitrateBps = 0
    private var coreFocusGeneration = 0L

    private val weather = WeatherRepository()
    private lateinit var telemetryRecorder: TelemetryRecorder
    private lateinit var fused: FusedLocationProviderClient
    private lateinit var sensorManager: SensorManager
    private var rotationVectorSensor: Sensor? = null
    private var ambientLightSensor: Sensor? = null
    private lateinit var powerManager: PowerManager
    @Volatile private var thermalStatus =
        PowerManager.THERMAL_STATUS_NONE
    private var thermalListenerRegistered = false

    private val thermalStatusListener =
        PowerManager.OnThermalStatusChangedListener {
                status ->
            thermalStatus =
                status

            runOnUiThread {
                updateThermalGuard()
                refreshHud()
            }
        }

    private lateinit var locationManager: LocationManager

    @Volatile private var lat: Double? = null
    @Volatile private var lon: Double? = null
    @Volatile private var alt: Double? = null
    @Volatile private var accuracy: Float? = null
    @Volatile private var speedKmh: Float? = null
    @Volatile private var heading: Float? = null
    @Volatile private var placeName = "Locating…"
    @Volatile private var estimatedUploadKbps: Int? = null
    @Volatile private var lastGpsUpdateMs = 0L
    @Volatile private var distanceTravelledM = 0f
    @Volatile private var previousTrackLat: Double? = null
    @Volatile private var previousTrackLon: Double? = null
    @Volatile private var compassAzimuthDeg: Float? = null
    @Volatile private var phonePitchDeg: Float? = null
    @Volatile private var phoneRollDeg: Float? = null
    @Volatile private var cameraShakeScore = 0f
    @Volatile private var lastMotionSampleMs = 0L
    @Volatile private var ambientLux: Float? = null
    private var lightWarningGeneration = 0L
    private var lastLightWarningRecommendation: String? = null
    private val lightWarningStabilizeMs = 2_000L
    private val lightWarningVisibleMs = 2_200L
    @Volatile private var gnssSatellitesVisible = -1
    @Volatile private var gnssSatellitesUsed = -1
    @Volatile private var audioAmplitude = 0.0
    @Volatile private var audioPeakAmplitude = 0.0
    @Volatile private var audioStateLabel = "MIC READY"
    private var v273ZoomRampGeneration = -1L
    private var v273ExposureRampGeneration = -1L

    private var gnssCallbackHolder: Any? = null
    private var reporterName = "CITIZEN"
    private var storyId = ""
    private var reportId = ""
    private var cameraExperienceId =
        "V210_ALL_PRO"

    protected open fun defaultCameraExperienceId(): String {
        return "V210_ALL_PRO"
    }

    /**
     * The additive pages are intentionally isolated from all legacy experience
     * defaults.  A null profile means the pre-existing camera continues down
     * its original path without any changed values.
     */
    private fun additiveModeProfile(): DevelopUgandaModeProfile? =
        DevelopUgandaModeProfiles.forExperience(cameraExperienceId)

    private fun currentCameraPage(): DevelopUgandaCameraPage =
        additiveModeProfile()?.page ?: DevelopUgandaCameraPage.MAIN

    private fun stripHighlightWarnings() = DevelopUgandaV277LightingExposure.bool(this, "highlight_protection", true)
    private fun exposureLensKey() = irisLensKey()?.let { "$proBindAt/$it" }
    internal val exposureControl:ExposureController by lazy {
        ExposureController(this, {recording!=null}, changeEv={value->
            sceneExposureTarget=value
            if(viewfinderControlsEnabled()) proSensor.ev=value
        },setProgram={setting->
            v244ShutterAngle=0; v244Iso=0
            if(viewfinderControlsEnabled()) {
                proCameraData()
                proSensor.mode=if(setting==null) "Program auto" else "Manual"
                proSensor.angle=null
                if(setting!=null) {proSensor.iso=setting.iso;proSensor.timeNs=setting.shutter}
                proSensorTouched=true
                v244ApplyCamera2Controls()
            }
        })
    }

    internal fun cameraExposureStatus(): ExposureReadout {
        val frame = freshIrisFrame()?.takeIf { cameraPreviewStreaming && it.received >= proBindAt }
        val lock = when {
            frame == null -> "AE —"
            proSensor.metersIso && frame.aeMode == CaptureRequest.CONTROL_AE_MODE_OFF ->
                if ((proSensor.aeLock == true || exposureControl.held && vision101?.desk?.on("iso")!=true) && frame.iso == proSensor.iso) "ISO HELD" else "AUTO ISO"
            frame.aeMode == CaptureRequest.CONTROL_AE_MODE_OFF -> "MANUAL"
            frame.aeLock == true || frame.aeState == android.hardware.camera2.CaptureResult.CONTROL_AE_STATE_LOCKED -> "AE LOCKED"
            exposureControl.held && frame.requestedAeLock==true -> "HOLD SENT"
            exposureControl.wantAe && !exposureControl.held -> "AE WAIT"
            frame.aeMode == null -> "AE —"
            else -> "AE AUTO"
        }
        val sample = if (frame == null || cleanModeEnabled || !::v255MonitorView.isInitialized) null
            else v255MonitorView.exposureSample?.takeIf { it.fresh(exposureLensKey(), SystemClock.elapsedRealtime()) }
        return ExposureReadout(lock, sample, stripHighlightWarnings(), v261HighlightShadowAssistOn &&
            (v261DirectorHudModeState != "MINIMAL" || sample?.warning == true || (sample?.shadow ?: 0f) >= 18f),
            v261DirectorHudModeState == "FULL")
    }

    internal fun exposureVerification(): String {
        val frame=freshIrisFrame()
        return "HUD=${cameraExposureStatus().lock} request=${frame?.requestedAeLock} result=${frame?.aeLock} AE state=${frame?.aeState} ${exposureControl.readings()}"
    }

    private fun changeMainExposureLock(want:Boolean?=null) {
        if(operatorLocked || proPhotosPending) return
        if(recording!=null) {toast("Exposure stays fixed during recording");return}
        if(proSensor.metersIso) {
            proSensor.aeLock=want ?: (proSensor.aeLock!=true)
            return
        }
        if(exposureControl.manual) {toast("Manual exposure · ISO and shutter held");return}
        if(exposureControl.limits?.ae!=true) {toast("AE lock unavailable on this lens");return}
        exposureControl.choose(want ?: !exposureControl.wantAe)
        CameraButtonSetup.feedback(root)
    }

    internal fun part10CameraPage(): DevelopUgandaCameraPage = currentCameraPage()

    private fun isAdditiveCameraPage(): Boolean =
        additiveModeProfile() != null

    internal fun quietInterviewCoach() = recording != null && isInterviewCamera()

    private fun isTikTokCam() = currentCameraPage() == DevelopUgandaCameraPage.TIKTOK
    private val tikTokPrefs by lazy { duSharedPreferences("tiktok_picture", Context.MODE_PRIVATE) }
    private var tikTokSessionFps: android.util.Range<Int>? = null

    private fun showTikTokPicture() {
        val target = requestedVideoFps()
        val flower = tikTokPrefs.getBoolean("flower_colour", false)
        val last = tikTokPrefs.getString("measured", "Record a clip to measure its frame rate.")
        val guide = "Bring the subject close and leave space behind it. Use light from the side to reveal fine grooves and leaf edges. " +
            "Tap the subject to focus and meter. Press and hold until exposure is held. Tap again to release. " +
            "TikTok Ready strengthens fine edges. Flower colour adds vibrance to green leaves and magenta petals in that copy.\n\nLast original: $last"
        val dialog = AlertDialog.Builder(this).setTitle("TikTok picture")
            .setMessage(guide)
            .setPositiveButton("Done", null)
            .setNegativeButton(if (flower) "Flower colour: on" else "Flower colour: off") { _, _ ->
                selectFlowerLook(!flower)
                toast(if (flower) "Natural colour selected" else "Flower colour selected for TikTok Ready")
            }
            .setNeutralButton("Capture rate · $target fps target") { _, _ ->
                if (recording != null) {
                    toast("Finish recording before changing frame rate")
                } else {
                    AlertDialog.Builder(this).setTitle("Capture frame rate")
                        .setItems(arrayOf("Detail · 30 fps", "Motion · up to 60 fps")) { _, index ->
                            tikTokPrefs.edit().putInt("target", if (index == 0) 30 else 60).apply()
                            bindCamera()
                        }.show()
                }
            }.create()
        DevelopUgandaDialogStyler.show(dialog, currentCameraPage())
    }

    private fun measureTikTokTake(uri: Uri) {
        val key = uri.toString()
        tikTokPrefs.edit().putString("take", key).putString("measured", "Measuring saved file…").apply()
        Thread {
            val fps = TikTokPicture.savedFps(applicationContext, uri)
            val label = fps?.let { String.format(Locale.US, "%.2f fps", it) } ?: "Frame rate unavailable"
            runOnUiThread {
                if (tikTokPrefs.getString("take", null) == key) {
                    tikTokPrefs.edit().putString("measured", label).apply()
                    if (!isDestroyed && cameraActivityResumed && recording == null) toast("Saved original · $label")
                }
            }
        }.start()
    }

    private fun isInterviewCamera(): Boolean =
        additiveModeProfile()?.page == DevelopUgandaCameraPage.INTERVIEW

    /**
     * Release this Activity's CameraX ownership while it is idle.  The
     * generation invalidates any ProcessCameraProvider callback that was
     * queued before a Fold transition, app background, or mode hand-off.
     */
    private fun releaseIdleCameraOwnership(clearProvider: Boolean = true) {
        if (recording != null) {
            releaseAfterRecordingFinalizes = true
            return
        }
        cameraOwnershipGeneration += 1L
        cameraProviderRequestInFlight = false
        cameraProviderRequestGeneration = cameraOwnershipGeneration
        cameraBindRequested = false
        cameraPreviewStreaming = false
        uiHandler.removeCallbacks(delayedIdleMessage19)
        uiHandler.removeCallbacks(cameraPreviewWatchdogRunnable)

        hdrSurfaceGeneration++
        previewRange = null
        useHdrWindow(false)
        exposureControl.detach()
        val ownedProvider = provider
        if (clearProvider) provider = null
        try {
            ownedProvider?.unbindAll()
        } catch (_: Exception) {
        }
        try {
            overlayEffect?.close()
        } catch (_: Exception) {
        }
        overlayEffect = null
        irisRevision++
        irisOwner = null
        irisTarget = null
        irisError = null
        irisFrame = null
        irisCacheLens = null
        camera = null
        videoCapture = null
        imageCapture = null
    }

    /** Release only while idle, before the shared navigator opens another mode. */
    private fun releaseCameraForModeSwitch() {
        if (recording != null) return
        // ProcessCameraProvider is process-wide. Clear this Activity's handle
        // so its later onDestroy cannot unbind the destination's new session.
        releaseIdleCameraOwnership(clearProvider = true)
    }

    private var reportDisplayMode = "FIELD REPORT"
    private var clipSequence = 0
    private var recordStartUtc = "--"


    private var recStarted = 0L
    private var lastWeatherAt = 0L
    private var lastPlaceAt = 0L
    private var baseName = ""

    private val uiHandler = Handler(Looper.getMainLooper())
    private val delayedIdleMessage19=Runnable {
        if(cameraUiReady && cameraActivityResumed && !cameraPreviewStreaming &&
            recording==null && !isDestroyed && !isFinishing && cameraRecoveryView?.isClickable!=true &&
            ContextCompat.checkSelfPermission(this,Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED){
            showCameraRecoveryState("Opening camera…",actionable=false)
        }
    }

    private val cameraPreviewWatchdogRunnable =
        Runnable { handleCameraPreviewTimeout() }

    private val shotAssistRunnable =
        object : Runnable {
            override fun run() {
                if (
                    (studioFocusAssist || shotAssistModeIndex !=
                        DevelopUgandaShotAssistView.MODE_OFF) &&
                    ::previewView.isInitialized &&
                    ::shotAssistView.isInitialized &&
                    !(vision101?.on("adaptive")==true && recording!=null && pressure101() && !studioFocusAssist) &&
                    performance973.sample(1)
                ) {
                    val bitmap =
                        try {
                            previewView.bitmap
                        } catch (_: Exception) {
                            null
                        }

                    if (bitmap != null) {
                        shotAssistView.submitFrame(
                            bitmap
                        )
                    }
                }

                uiHandler.postDelayed(
                    this,
                    RecordPressure9721.delay(thermalStatus,700L)
                )
            }
        }


    private val autoViewRunnable =
        object : Runnable {
            override fun run() {
                analyzeAutoViewFrame()

                uiHandler.postDelayed(
                    this,
                    3500L
                )
            }
        }
    private val clock = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)

    private val tick = object : Runnable {
        override fun run() {
            refreshHud()
            if (recording != null) writeTelemetry()
            uiHandler.postDelayed(this, 1000L)
        }
    }

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val l = result.lastLocation ?: return

            lat = l.latitude
            lon = l.longitude
            alt = if (l.hasAltitude()) l.altitude else null
            accuracy = if (l.hasAccuracy()) l.accuracy else null
            speedKmh = if (l.hasSpeed()) l.speed * 3.6f else null
            heading = if (l.hasBearing()) l.bearing else null

            val now = System.currentTimeMillis()
            lastGpsUpdateMs = now

            if (recording != null) {
                val pLat = previousTrackLat
                val pLon = previousTrackLon

                if (pLat != null && pLon != null) {
                    val result = FloatArray(1)
                    android.location.Location.distanceBetween(
                        pLat,
                        pLon,
                        l.latitude,
                        l.longitude,
                        result
                    )

                    val segmentM = result[0]
                    val goodEnough =
                        (accuracy ?: 999f) <= 60f

                    if (
                        goodEnough &&
                        segmentM >= 0.7f &&
                        segmentM <= 250f
                    ) {
                        distanceTravelledM += segmentM
                    }
                }

                previousTrackLat = l.latitude
                previousTrackLon = l.longitude
            }

            if (now - lastPlaceAt > if (f9ActiveTake != null) 7_000L else 15_000L) {
                lastPlaceAt = now
                Thread {
                    try {
                        val a: Address? = Geocoder(
                            this@DevelopUgandaCameraActivity,
                            Locale.getDefault()
                        ).getFromLocation(l.latitude, l.longitude, 1)?.firstOrNull()

                        if (a != null) {
                            val p = listOfNotNull(
                                a.subLocality,
                                a.locality,
                                a.subAdminArea,
                                a.adminArea,
                                a.countryName
                            ).distinct().joinToString(", ")

                            if (p.isNotBlank()) placeName = p
                        }
                    } catch (_: Exception) {
                    }
                }.start()
            }

            if (now - lastWeatherAt > 60_000L) {
                lastWeatherAt = now
                weather.refresh(l.latitude, l.longitude) { }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        participantDesk.save(outState)
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        participantDesk.restore(savedInstanceState)

        // Install an application-owned surface before touching any camera,
        // sensor, location or preference service.  On some Fold firmware the
        // Android starting window otherwise remains as a flat #303030 page
        // while the large camera workspace is being assembled.
        installCameraLaunchShell()

        try {
            initialiseCameraPlatform()
            proWav=proWav.copy(monitorPercent=MonitorLevel.get(this))
        } catch (failure: Throwable) {
            showCameraLaunchFailure("DEVICE INITIALISATION", failure)
            return
        }

        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enforceImmersiveCameraWindow()
        startCameraUiAfterLaunchFrame()
    }

    private fun initialiseCameraPlatform() {

        telemetryRecorder = TelemetryRecorder(this)
        fused = LocationServices.getFusedLocationProviderClient(this)
        sensorManager =
            getSystemService(Context.SENSOR_SERVICE) as SensorManager
        rotationVectorSensor =
            sensorManager.getDefaultSensor(
                Sensor.TYPE_ROTATION_VECTOR
            )

        ambientLightSensor =
            sensorManager.getDefaultSensor(
                Sensor.TYPE_LIGHT
            )

        powerManager =
            getSystemService(
                Context.POWER_SERVICE
            ) as PowerManager

        if (
            Build.VERSION.SDK_INT >=
                Build.VERSION_CODES.Q
        ) {
            thermalStatus =
                powerManager.currentThermalStatus
        }

        locationManager =
            getSystemService(Context.LOCATION_SERVICE) as LocationManager

        cameraExperienceId =
            intent.getStringExtra(
                "develop_uganda_camera_experience"
            )
                ?.trim()
                ?.uppercase(
                    Locale.US
                )
                ?.takeIf {
                    it.isNotBlank()
                }
                ?: defaultCameraExperienceId()
    }

    private fun installCameraLaunchShell() {
        root = FrameLayout(this).apply {
            setBackgroundColor(DevelopUgandaFivemods8Theme.surface)
            tag = "gi5_camera_launch_shell"
        }
        val startupState = TextView(this).apply {
            tag = "gi5_camera_startup_state"
            text = "Opening camera…"
            contentDescription = "Camera is opening"
            gravity = Gravity.CENTER
            textSize = 13f
            typeface = Typeface.MONOSPACE
            setTextColor(DevelopUgandaFivemods8Theme.content)
            setBackgroundColor(Color.TRANSPARENT)
            setPadding(dp(24), dp(12), dp(24), dp(12))
        }
        cameraRecoveryView = startupState
        val startupParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        ).apply {
            gravity = Gravity.CENTER
        }
        root.addView(
            startupState,
            startupParams,
        )
        setContentView(root)
    }

    private fun startCameraUiAfterLaunchFrame() {
        val launchRoot = root
        var started = false
        val listener = object : android.view.ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                if (launchRoot.viewTreeObserver.isAlive) {
                    launchRoot.viewTreeObserver.removeOnPreDrawListener(this)
                }
                if (!started) {
                    started = true
                    launchRoot.post { safelyCompleteCameraStartup() }
                }
                return true
            }
        }
        launchRoot.viewTreeObserver.addOnPreDrawListener(listener)
        // A detached/re-attached Fold window must not strand startup waiting
        // for a pre-draw callback that belonged to the old surface.
        launchRoot.postDelayed({
            if (!started) {
                started = true
                if (launchRoot.viewTreeObserver.isAlive) {
                    launchRoot.viewTreeObserver.removeOnPreDrawListener(listener)
                }
                safelyCompleteCameraStartup()
            }
        }, 900L)
    }

    private fun safelyCompleteCameraStartup() {
        if (cameraUiReady || isFinishing || isDestroyed) return
        try {
            completeCameraStartup()
        } catch (failure: Throwable) {
            showCameraLaunchFailure("CAMERA WORKSPACE", failure)
        }
    }

    private fun showCameraLaunchFailure(area: String, failure: Throwable) {
        runCatching {
            DevelopUgandaV28012RuntimeGuard.recordUiFault(this, area, failure)
        }
        cameraUiReady = false
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(28), dp(28), dp(28), dp(28))
            setBackgroundColor(DevelopUgandaFivemods8Theme.surface)
        }
        panel.addView(TextView(this).apply {
            tag = "gi5_camera_startup_state"
            text = "CAMERA DID NOT OPEN\n$area • ${failure.javaClass.simpleName}"
            contentDescription = text
            gravity = Gravity.CENTER
            textSize = 13f
            typeface = Typeface.MONOSPACE
            setTextColor(DevelopUgandaFivemods8Theme.warning)
        })
        panel.addView(Button(this).apply {
            text = "RETRY CAMERA"
            isAllCaps = false
            setOnClickListener { recreate() }
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)).apply {
            topMargin = dp(18)
        })
        panel.addView(Button(this).apply {
            text = "BACK"
            isAllCaps = false
            setOnClickListener { finish() }
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)).apply {
            topMargin = dp(8)
        })
        setContentView(panel)
    }

    private fun completeCameraStartup() {
        if (cameraUiReady || isFinishing || isDestroyed) return

        loadReporterIdentity()
        loadReportCameraPreferences()
        loadV251ProAssistPreferences()
        loadV255ProMonitorPreferences()
        loadV256ControlPreferences()
        loadV257RecordCorePreferences()
        loadV259SmartShootPreferences()
        applyGeneralImprove4ViewfinderDefaults()
        loadV260ProjectControlPreferences()
        DevelopUgandaV272FieldSoundContinuity.setActiveProject(
            this,
            v260ProjectNameState,
            currentCameraPage(),
        )
        loadV261DirectorMonitorPreferences()
        loadV262RemoteDirectorPreferences()
        loadV263MultiCamPreferences()
        loadV264LiveCutPreferences()
        loadV265ProxyPreferences()
        if (isInterviewCamera()) {
            loadInterviewCameraPreferences()
        }
        applyIndependentCameraDefaultsIfNeeded()
        // The V242 master lock is a legacy Main Camera policy.  Leaving it
        // untouched for every existing experience is important; the three
        // additive profiles must retain their own fixed delivery defaults.
        if (!isAdditiveCameraPage()) {
            applyV242MasterQualityOnce()
        }
        if(intent.hasExtra(PhotoLab.EXTRA))captureModeIndex=captureModes.indexOf("PHOTO")
        else if(intent.getBooleanExtra(Footage.VIDEO,false) || intent.hasExtra(RecordingResolution.OPEN))captureModeIndex=captureModes.indexOf("VIDEO")
        recordingWarningsSeen.clear()

        reportId = newReportId()

        reportDisplayMode =
            intent.getStringExtra("develop_uganda_mode")
                ?.trim()
                ?.uppercase(Locale.US)
                ?.takeIf { it.isNotBlank() }
                ?: cameraExperienceDisplayName()

        if(mainControlsEnabled()){
            vision101=Vision101(this)
            // Warm the same singleton while the initial controls are inflated.
            if(Performance973.granted(this, Manifest.permission.CAMERA))runCatching{ProcessCameraProvider.getInstance(this)}
        }
        buildUi()
        cameraUiReady = true
        if (isInterviewCamera()) {
            InterviewQueue49.restore(this)
            showInterviewConsentIfNeeded()
        }
        if (intent.getBooleanExtra("reviewed107", false)) {
            intent.removeExtra("reviewed107")
            afterCameraPermissions107()
        } else requestPermissionsAndStart()
        v262EnsureRemoteServerState()
        v257UpdateHomeMotionLoop()
        showRecordingRecoveryNoticeIfNeeded()
        uiHandler.postDelayed({startHelpers102()},1800L)
        v267ConsumePendingQuickPreset()
        uiHandler.post(tick)
        if (cameraActivityResumed) {
            resumeCameraRuntime()
        }
        scheduleCameraPreviewRecovery(CAMERA_PREVIEW_START_TIMEOUT_MS)
    }


    private fun applyV242MasterQualityOnce() {
        val migration =
            duSharedPreferences(
                "develop_uganda_v242_quality_policy",
                Context.MODE_PRIVATE
            )

        // V245 MASTER QUALITY LOCK: re-apply master every launch.

        qualityModes.indexOf("MASTER UHD")
            .takeIf { it >= 0 }
            ?.let { qualityIndex = it }

        sceneModes.indexOf("CINEMA")
            .takeIf { it >= 0 }
            ?.let { sceneIndex = it }

        reportPresetLabels.indexOf("CINEMA")
            .takeIf { it >= 0 }
            ?.let { reportPresetIndex = it }

        autoDirectorEnabled = false
        saveReportCameraPreferences()

        migration.edit()
            .putBoolean("master_initialized", true)
            .apply()
    }

    internal fun v242ZoomSnapshot(): FloatArray {
        val state =
            camera?.cameraInfo?.zoomState?.value
                ?: return floatArrayOf(1f, 1f, 1f)

        return floatArrayOf(
            state.minZoomRatio,
            state.maxZoomRatio,
            state.zoomRatio
        )
    }

    internal fun v242SetZoomNormalized(value: Float) {
        val cam = camera ?: return
        val state =
            cam.cameraInfo.zoomState.value
                ?: return

        val n = value.coerceIn(0f, 1f)
        val span =
            (state.maxZoomRatio - state.minZoomRatio)
                .coerceAtLeast(0.001f)

        val ratio =
            (state.minZoomRatio + span * n)
                .coerceIn(
                    state.minZoomRatio,
                    state.maxZoomRatio
                )

        cam.cameraControl.setZoomRatio(ratio)

        if (::zoomSeek.isInitialized) {
            zoomSeek.progress =
                (n * 100f)
                    .roundToInt()
                    .coerceIn(0, 100)
        }
    }

    private fun verifyV242GalleryMaster(uri: Uri) {
        val requested =
            qualityModes.getOrNull(qualityIndex)
                ?: "AUTO"

        Thread {
            val retriever = MediaMetadataRetriever()

            try {
                retriever.setDataSource(
                    this@DevelopUgandaCameraActivity,
                    uri
                )

                val width =
                    retriever.extractMetadata(
                        MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH
                    )?.toIntOrNull() ?: 0

                val height =
                    retriever.extractMetadata(
                        MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT
                    )?.toIntOrNull() ?: 0

                val bitrate =
                    retriever.extractMetadata(
                        MediaMetadataRetriever.METADATA_KEY_BITRATE
                    )?.toLongOrNull() ?: 0L

                val longSide = maxOf(width, height)
                val shortSide = minOf(width, height)

                val resolutionLabel =
                    when {
                        longSide >= 7600 && shortSide >= 4000 -> "8K"
                        longSide >= 3800 && shortSide >= 2000 -> "4K"
                        longSide >= 1900 && shortSide >= 1000 -> "1080"
                        longSide >= 1200 -> "HD"
                        else -> "${width}×${height}"
                    }

                val requested4k =
                    requested in setOf(
                        "MASTER UHD",
                        "UHD 60",
                        "MASTER HDR"
                    )

                val fallback =
                    requested4k &&
                        resolutionLabel != "4K" &&
                        resolutionLabel != "8K"

                val mbps =
                    if (bitrate > 0L) {
                        String.format(
                            Locale.US,
                            "%.1f",
                            bitrate / 1_000_000.0
                        )
                    } else {
                        "--"
                    }

                runOnUiThread {
                    statusView.text =
                        if (fallback) {
                            "MASTER WARNING • $resolutionLabel FALLBACK"
                        } else {
                            "MASTER VERIFIED • $resolutionLabel ✓"
                        }

                    statusView.setTextColor(
                        if (fallback) {
                            DevelopUgandaFivemods8Theme.warning
                        } else {
                            DevelopUgandaFivemods8Theme.accent
                        }
                    )

                    toast(
                        "MASTER FILE • ${width}×${height} • ${mbps} Mbps" +
                            if (fallback) {
                                " • device fell back below requested 4K"
                            } else {
                                " • direct CameraX master"
                            }
                    )
                }
            } catch (_: Exception) {
                runOnUiThread {
                    toast(
                        "Gallery master saved • resolution verification unavailable"
                    )
                }
            } finally {
                try {
                    retriever.release()
                } catch (_: Exception) {
                }
            }
        }.start()
    }

    internal fun v244PreviewBitmap(): android.graphics.Bitmap? =
        try {
            previewView.bitmap
        } catch (_: Exception) {
            null
        }

    internal fun v244CinemaStatusText(): String {
        val fps = requestedVideoFps().takeIf { it > 0 } ?: 30
        val shutter =
            if (v244ShutterAngle > 0) "${v244ShutterAngle}°" else "SH AUTO"
        val iso =
            if (v244Iso > 0) "ISO $v244Iso" else "ISO AUTO"
        val wb =
            v244WhiteBalanceLabels[
                v244WhiteBalanceIndex.coerceIn(
                    0,
                    v244WhiteBalanceLabels.lastIndex
                )
            ]
        val focus =
            if (focusLockActive) "AF LOCK" else "AF"

        return "MASTER LOCK • ${qualityDeckLabel()} • ${fps}FPS • $shutter • $iso • WB $wb • $focus • ${v246ImageEngineLabel()} • ${v247DetailLabel()} • TAGS ${v249TagStateCompact()} • EV ${v249ExposureLabel()}"}

    private fun v244ManualSensorSupported(): Boolean {
        val cam = camera ?: return false
        if(exposureControl.limits?.manual!=true) return false

        return try {
            val info = Camera2CameraInfo.from(cam.cameraInfo)
            val values =
                info.getCameraCharacteristic(
                    CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES
                ) ?: intArrayOf()

            values.contains(
                CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR
            )
        } catch (_: Exception) {
            false
        }
    }

    private fun v244SupportedIsoValues(): List<Int> {
        val cam = camera ?: return emptyList()

        return try {
            val info = Camera2CameraInfo.from(cam.cameraInfo)
            val range =
                info.getCameraCharacteristic(
                    CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE
                ) ?: return emptyList()

            listOf(50, 100, 200, 400, 800, 1600, 3200, 6400)
                .filter { it in range.lower..range.upper }
                .ifEmpty { listOf(range.lower, range.upper).distinct() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private var proLensId: String? = null
    private var proCharacteristics: CameraCharacteristics? = null
    private var proSensor = MainSensorControls()
    internal fun detailOverrides()=proSensor.takeIf {viewfinderControlsEnabled() && proSensorTouched}
    private var hasFocusTap=false
    private fun focusArea():Float {
        val size=if(viewfinderControlsEnabled()) proSensor.meterSize else .15f
        // A selected small target gets a more precise AF region while retaining
        // the operator's explicit meter size and the broad centre default.
        return if(hasFocusTap && size==.15f && !proSensorTouched).085f else size
    }
    internal fun subjectPoint()=if(!::previewView.isInitialized || previewView.width<1 || previewView.height<1)null
        else previewView.meteringPointFactory.createPoint(proMeterX*previewView.width,proMeterY*previewView.height,focusArea())
    private var proSensorTouched = false
    private var proRequestNumber = 0L
    private var proRequestStatus = ""
    private val nightRate = NightVideoRate()
    private var proFps: Int? = null

    private fun nightScope(info: androidx.camera.core.CameraInfo?): NightVideoRate.Scope? {
        if (!mainControlsEnabled() || captureModes[captureModeIndex] == "PHOTO" || info == null) return null
        val id = runCatching { Camera2CameraInfo.from(info).cameraId }.getOrNull() ?: return null
        return NightVideoRate.Scope(id, qualityModes[qualityIndex], profileVideoFps())
    }

    private fun supportsNight30(info: androidx.camera.core.CameraInfo?) =
        info?.supportedFrameRateRanges?.any { it.lower == 30 && it.upper == 30 } == true

    internal data class NightReading(val details: String, val action: String?, val signals: NightViewSignals)

    internal fun nightVideoReading(): NightReading {
        val frame = freshIrisFrame()?.takeIf { it.received >= proBindAt && cameraPreviewStreaming }
        val info = camera?.cameraInfo
        val scope = nightScope(info)
        val lens = frame?.let {
            val focal = it.focal?.let { mm -> String.format(Locale.US, "%.1f mm", mm) }
            val source = it.physicalId?.let { id -> "Lens $id" } ?: "Camera ${it.cameraId}"
            listOfNotNull(source, focal, zoomDetail().takeIf { desc -> desc.contains("telephoto") || desc.contains("digital crop") }
                ?.substringBefore("  ·  Lens")).joinToString(" · ")
        } ?: "Lens —"
        val action = when {
            nightRate.queued != null && !(nightRate.bound && recording != null) -> "Cancel 30 fps for next take"
            nightRate.queued == null && scope != null && frame != null && !operatorLocked &&
                NightVideoRate.offer(scope.target, supportsNight30(info), ambientLux, frame.iso,
                    qualityModes[qualityIndex] == "LOW LIGHT" || sceneModes[sceneIndex] == "NIGHT") -> "Use 30 fps for next take"
            else -> null
        }
        val rate = when {
            scope == null -> if (captureModes[captureModeIndex] == "PHOTO") "Photo mode" else "Waiting for video"
            nightRate.bound -> if (recording == null) "Next take · 30 fps target" else "This take · 30 fps target"
            nightRate.queued != null -> "Next take · 30 fps queued"
            scope.target > 0 -> "${scope.target} fps target"
            else -> "Auto frame rate"
        }
        val signals = NightViewSignals(
            ambientLux.takeIf { cameraActivityResumed },
            frame?.exposure,
            frame?.frameNs,
            cameraExposureStatus().sample,
            frame != null,
            frame?.let { "${it.cameraId}/${it.physicalId ?: it.cameraId}" },
        )
        return NightReading("$lens\nShutter ${NightVideoRate.shutter(frame?.exposure)}   ·   ISO ${frame?.iso ?: "—"}\n$rate", action, signals)
    }

    internal fun toggleNightVideoRate() {
        val reading = nightVideoReading()
        if (reading.action == null || operatorLocked) return
        if (nightRate.queued != null) nightRate.clear()
        else nightRate.queue(nightScope(camera?.cameraInfo) ?: return)
        if (recording == null) bindCamera()
    }

    private var proMbps: Int? = null
    private var proCopyCodec = "H.264"
    private var proCopy: Transformer? = null
    private var proCopyFile: File? = null
    private val import29=registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()){u->
        if(u!=null && !isFinishing && !isDestroyed && !studioRecording()){
            runCatching{contentResolver.takePersistableUriPermission(u,android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)}
            DetailDesk28(this,u).show()
        }
    }
    internal fun openVideo29(){if(!studioRecording())import29.launch(arrayOf("video/*"))}
    private val proCopyPicker = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) startProDeliveryCopy(uri)
    }

    private fun startProDeliveryCopy(uri: Uri) {
        if (proCopy!=null) { toast("A delivery copy is already being saved"); return }
        val codec = if (proCopyCodec=="H.265 / HEVC") MimeTypes.VIDEO_H265 else MimeTypes.VIDEO_H264
        val label = if (codec==MimeTypes.VIDEO_H265) "HEVC" else "AVC"
        val file = File.createTempFile("main-camera-", ".mp4", cacheDir)
        proCopyFile = file
        try {
            val factory = DefaultEncoderFactory.Builder(this).setEnableFallback(false)
                .setRequestedVideoEncoderSettings(VideoEncoderSettings.Builder()
                    .setBitrate((proMbps ?: 24)*1_000_000).build()).build()
            val encoder = Transformer.Builder(this).setEncoderFactory(factory).setVideoMimeType(codec)
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, result: ExportResult) {
                        proCopy=null; proCopyFile=null
                        Thread {
                            val outcome=runCatching {
                                val extractor=android.media.MediaExtractor()
                                val actual=try {
                                    extractor.setDataSource(file.absolutePath)
                                    (0 until extractor.trackCount).mapNotNull { extractor.getTrackFormat(it).getString(android.media.MediaFormat.KEY_MIME) }.firstOrNull { it.startsWith("video/") }
                                } finally { extractor.release() }
                                check(actual==codec) { "Encoder returned $actual" }
                                publishAdditiveDelivery(file,"Movies/develop.uganda/Camera Exports","MAIN_$label")
                            }
                            file.delete()
                            runOnUiThread { if (!isDestroyed) toast(if(outcome.isSuccess) "$label copy saved in Camera Exports" else "Could not save $label copy") }
                        }.start()
                    }
                    override fun onError(composition: Composition, result: ExportResult, exception: ExportException) {
                        proCopy=null; proCopyFile=null; file.delete(); toast("$label export failed: ${exception.errorCodeName}")
                    }
                }).build()
            proCopy=encoder
            // A source already using the requested codec may be remuxed without another quality loss.
            encoder.start(MediaItem.fromUri(uri),file.absolutePath)
            toast("Saving $label delivery copy")
        } catch (error: Exception) {
            proCopy=null; proCopyFile=null; file.delete(); toast("Export unavailable on this device")
        }
    }

    private var proAspect: Int? = null
    private var proWav = DevelopUgandaV272FieldSoundContinuity.WavOptions()
    private var proProxy = false
    private var proMic = true
    private var proTimer = 0
    private var proBurst = 1
    private var proIntervalMs = 0
    private var proSeries = "Standard"
    private var proRestoreSeries: (() -> Unit)? = null
    private var proFlash = ImageCapture.FLASH_MODE_OFF
    private var proPhotoFormat = ImageCapture.OUTPUT_FORMAT_JPEG
    private val proPhotoFormats = mapOf(
        "JPEG" to ImageCapture.OUTPUT_FORMAT_JPEG,
        "Ultra HDR JPEG" to ImageCapture.OUTPUT_FORMAT_JPEG_ULTRA_HDR,
        "RAW / DNG" to ImageCapture.OUTPUT_FORMAT_RAW,
        "RAW + JPEG" to ImageCapture.OUTPUT_FORMAT_RAW_JPEG,
    )
    private var proBindAt = 0L
    private val proSavedPhotos = mutableListOf<Uri>()
    private var proPhotoStatus = "Ready"

    internal fun mainPhotoReady() = mainControlsEnabled() && cameraActivityResumed && !cameraBindInProgress &&
        !cameraBindRequested && captureModes[captureModeIndex]=="PHOTO" && imageCapture!=null &&
        ::previewView.isInitialized && previewView.previewStreamState.value==PreviewView.StreamState.STREAMING &&
        freshIrisFrame()?.let { it.received >= proBindAt }==true
    internal fun lastMainPhotos(): List<Uri> = proSavedPhotos.toList()
    internal fun photoInProgress()=proPhotosPending
    internal fun mainPhotoStatus() = "$proPhotoStatus · ${captureModes[captureModeIndex]} · bound ${imageCapture!=null} · ready ${mainPhotoReady()}"

    private var proPhotoTicket = 0L
    private var proPhotosPending = false
    private var zoomBurstCapturing = false
    private var bindAfterZoomBurst = false
    private var proZebra = 93
    private var proExtraScope = "Off"

    private var catalog12:Pair<String,List<Lens102.Lens>>?=null
    @Volatile private var flicker12=0
    @Volatile private var crop12:Float?=null
    internal fun allowMeter12()=!exposureControl.protected53&&proSensor.aeLock!=true&&!operatorLocked&&!focusLockActive
    internal fun range12():Zoom12?{
        val c=camera?:return null
        val state=c.cameraInfo.zoomState.value?:return null
        val id=Camera2CameraInfo.from(c.cameraInfo).cameraId
        val base=zoomBase?.takeIf{it.logical==id}
        val key=id+"/"+base?.physical
        if(catalog12?.first!=key){
            val lenses=runCatching{
                val manager=getSystemService(android.hardware.camera2.CameraManager::class.java)
                val logical=manager.getCameraCharacteristics(id)
                val ids=if(Build.VERSION.SDK_INT>=28)logical.physicalCameraIds else emptySet()
                fun width(c:CameraCharacteristics)=c[CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE]?.width?.takeIf{it>0}
                val ref=if(base!=null)manager.getCameraCharacteristics(base.physical) else logical
                val focal=base?.focal?:ref[CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS]?.firstOrNull()?:return@runCatching emptyList()
                val unit=focal/(width(ref)?:return@runCatching emptyList())
                ids.ifEmpty{setOf(id)}.mapNotNull{lens->
                    val data=runCatching{manager.getCameraCharacteristics(lens)}.getOrNull()?:return@mapNotNull null
                    val size=width(data)?:return@mapNotNull null
                    val mm=data[CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS]?.singleOrNull()?:return@mapNotNull null
                    val ratio=mm/size/unit
                    if(ratio !in state.minZoomRatio*.96f..state.maxZoomRatio*1.04f)return@mapNotNull null
                    Lens102.Lens(lens,ratio,data[CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE]?:0f,
                        data[CameraCharacteristics.LENS_INFO_AVAILABLE_APERTURES]?.minOrNull()?:0f,size)
                }.sortedBy{it.ratio}
            }.getOrDefault(emptyList())
            catalog12=key to lenses
        }
        val seen=zoomObservation
        val active=seen?.second?.takeIf{lens->lens.logical==id&&freshIrisFrame()?.physicalId==lens.physical&&
            kotlin.math.abs(seen.first-state.zoomRatio)<.035f*state.zoomRatio}
        return Zoom12(state.minZoomRatio,state.maxZoomRatio,state.zoomRatio,catalog12!!.second,active?.physical,crop12,flicker12,id)
    }
    internal fun drive12(value:Float):Boolean{
        if(!visible101()||studioZoomRunning||cameraBindInProgress||proPhotosPending)return false
        val c=camera?:return false
        val z=c.cameraInfo.zoomState.value?:return false
        return runCatching{c.cameraControl.setZoomRatio(value.coerceIn(z.minZoomRatio,z.maxZoomRatio));true}.getOrDefault(false)
    }
    private var teleOwner12:MainSensorControls?=null
    private var previousOptical12:Int?=null
    internal fun steady12(enabled:Boolean):String {
        if(recording!=null||operatorLocked||proPhotosPending)return "Choose stabilisation before a take."
        val c=proCameraData()?:return "Camera connecting"
        if(v254StabilizationPolicy()!="OFF"&&captureModes[captureModeIndex]!="PHOTO")return "Use Video stabilisation in Controls. Optical assist needs video stabilisation off."
        if(CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE !in c.availableCaptureRequestKeys.orEmpty() ||
            c[CameraCharacteristics.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION]?.contains(1)!=true)return "Optical stabilisation unavailable. Use the framing guides."
        val owned=teleOwner12===proSensor
        if(owned&&proSensor.optical!=1)teleOwner12=null
        val z=v273ZoomRatio()
        if(enabled&&z>=2f&&!owned){
            if(proSensor.optical!=null)return "Optical override in Controls has priority"
            previousOptical12=proSensor.optical
            teleOwner12=proSensor
            commitMainSensor{proSensor.optical=1}
            return "Optical stabilisation requested"
        }
        if(teleOwner12===proSensor&&(!enabled||z<1.8f)){
            teleOwner12=null
            commitMainSensor{proSensor.optical=previousOptical12}
        }
        return if(enabled)"Optical assist at 2× before recording" else "Tele assist off"
    }
    internal fun balance12(enable:Boolean):String {
        if(operatorLocked||recording!=null||exposureControl.filming||proPhotosPending)return "Change white balance before filming."
        if(exposureControl.fixedWhite||proSensor.kelvin!=null||proSensor.awb?.let{it!=CaptureRequest.CONTROL_AWB_MODE_AUTO}==true||
            exposureControl.limits?.wb!=true)return "Automatic white balance lock unavailable."
        exposureControl.whiteBalance(enable)
        return if(enable)"White balance hold requested" else "Auto white balance requested"
    }
    internal fun light12(action:String,p:Point101?):String {
        if(operatorLocked||recording!=null||exposureControl.filming||proPhotosPending)return "Change metering before filming."
        val c=proCameraData()?:return "Waiting for sensor"
        if(action=="face"){
            if(p==null)return "Select Face priority and tap a face in the preview."
            return if(exposureControl.meterAt40(p.x*previewView.width,p.y*previewView.height,previewView,false))
                "Face meter requested" else "Regional metering unavailable. Use the suggested EV."
        }
        if(action=="free"){if(exposureControl.manual)return "Select Program auto first."
            exposureControl.choose(false,false);return "Auto metering requested"}
        val freq=action.toIntOrNull()?:return "Choose frequency"
        val option=when(freq){50->1;60->2;else->3}
        if(CaptureRequest.CONTROL_AE_ANTIBANDING_MODE !in c.availableCaptureRequestKeys.orEmpty()||
            c[CameraCharacteristics.CONTROL_AE_AVAILABLE_ANTIBANDING_MODES]?.contains(option)!=true)return "Frequency unavailable"
        commitMainSensor{proSensor.flicker=option}
        return "Anti-banding requested for auto exposure"
    }
    private var vision101:Vision101?=null
    internal fun mainVision101()=vision101
    internal fun add101(v:View,w:Int,h:Int){root.addView(v,FrameLayout.LayoutParams(w,h))}
    internal fun visible101()=cameraActivityResumed && cameraPreviewStreaming && !cleanModeEnabled && !operatorLocked
    internal fun request101(p:Point101):String{
        if(!visible101()||cameraBindInProgress||focusLockActive||exposureControl.pinned||proSensor.focus!=null||
            exposureControl.tools?.manualFocus==true||detailOverrides()?.focus!=null||v255FocusPullOn||
            v255SubjectTracking!="OFF"||headFocusActive())return "AF held"
        val c=camera?:return "Waiting"
        return runCatching{
            val xy=previewView.meteringPointFactory.createPoint(p.x*previewView.width,p.y*previewView.height,.13f)
            val b=FocusMeteringAction.Builder(xy,FocusMeteringAction.FLAG_AF)
            if(vision101?.speed==0||vision101?.mode==9)b.disableAutoCancel()
            else b.setAutoCancelDuration(2500,java.util.concurrent.TimeUnit.MILLISECONDS)
            val request=b.build()
            if(!c.cameraInfo.isFocusMeteringSupported(request))"Fixed or unsupported"
            else {c.cameraControl.startFocusAndMetering(request);auto101=true;"AF requested"}
        }.getOrDefault("AF unavailable")
    }
    private var auto101=false
    internal fun clear101(){
        if(auto101&&!focusLockActive&&!exposureControl.pinned)camera?.cameraControl?.cancelFocusAndMetering()
        auto101=false
    }
    internal fun frame101():Lens101{
        val f=freshIrisFrame()
        val zoom=zoomDetail()
        val role=when{useFront->"Front";"telephoto" in zoom->"Tele";"Ultra wide" in zoom->"Wide";else->"Main"}
        val size=if(captureModes[captureModeIndex]=="PHOTO")imageCapture?.resolutionInfo?.resolution else videoCapture?.resolutionInfo?.resolution
        return Lens101(irisLensKey()?:role,role,f?.iso?:0,f?.distance,f?.af,"digital crop" in zoom,recordingFormat(),size?.toString()?:"Pending")
    }
    private fun pressure101()=thermalStatus>=2||performance973.busy()
    private val intent101=RecordIntent101()
    private var queued101:TextView?=null
    private fun cancel101(){
        if(::recordButton.isInitialized)recordButton.queue103(false)
        intent101.cancel();uiHandler.removeCallbacks(check101)
        queued101?.let{root.removeView(it)};queued101=null
    }
    private fun connected101()=cameraPreviewStreaming&&!cameraBindInProgress&&!cameraBindRequested&&camera!=null&&videoCapture?.resolutionInfo!=null
    private val check101:Runnable=object:Runnable{
        override fun run(){
            if(!intent101.active)return
            val foreground=cameraActivityResumed&&!isFinishing&&!isDestroyed&&hasWindowFocus()&&
                mainControlsEnabled()&&captureModes[captureModeIndex]=="VIDEO"&&recording==null&&recordButton.isEnabled
            val launch=intent101.consume(SystemClock.elapsedRealtime(),foreground,connected101())
            if(intent101.active){uiHandler.postDelayed(this,100);return}
            cancel101()
            if(launch)toggleRecording() else if(foreground)toast("Camera still connecting · press Record to retry")
        }
    }
    private fun await101(){
        intent101.press(SystemClock.elapsedRealtime())
        recordButton.queue103(true)
        queued101=TextView(this).apply{
            tag="main101.cancel";text="●   Record when ready     ×   Cancel";textSize=15f
            setTextColor(0xffffcf96.toInt());setBackgroundColor(0xed101c29.toInt())
            setPadding(dp(18),dp(15),dp(18),dp(15))
            setOnClickListener{cancel101()}
            root.addView(this,FrameLayout.LayoutParams(-2,-2,Gravity.CENTER))
        }
        uiHandler.post(check101)
    }
    private fun mainControlsEnabled() = cameraExperienceId == "V210_ALL_PRO"

    private fun viewfinderControlsEnabled() = mainControlsEnabled() || isTikTokCam()

    private var viewfinderControls: ViewfinderControls? = null

    private val studioPrefs by lazy { duSharedPreferences("studio_" + currentCameraPage().name, Context.MODE_PRIVATE) }
    private var studioMuted = false
    private var recordedFlower = false
    private var flowerPreviewActive = false
    private var studioMoveGeneration = 0
    private var studioZoomRunning = false
    private var studioFocusAssist = false
    internal fun markStudioFocus(enabled: Boolean) {
        studioFocusAssist=enabled
        if (::shotAssistView.isInitialized) shotAssistView.setAssistMode(when {
            !enabled -> shotAssistModeIndex
            shotAssistModeIndex == DevelopUgandaShotAssistView.MODE_ZEBRA ||
                shotAssistModeIndex == DevelopUgandaShotAssistView.MODE_BOTH -> DevelopUgandaShotAssistView.MODE_BOTH
            else -> DevelopUgandaShotAssistView.MODE_PEAK
        })
    }
    private var studioZoomA = 1f
    private var studioZoomB = 2f
    private var studioSeconds = 2
    private var studioCurve = "Smooth"
    private var studioReview: CameraTakeReview? = null

    internal fun reconfigure102()=idle973()&&!intent101.active&&!Routes102.busy()
    internal fun applyDetail28(){ if(recording==null && !proPhotosPending)bindCamera() }
    internal fun studioRecording() = recording != null
    internal fun studioRefreshable() = cameraActivityResumed && !isFinishing && !isDestroyed
    internal fun openStudioAudio() { viewfinderControls?.openAudio() }
    internal fun pressStudioRecord() { if (recordButton.isEnabled) recordButton.performClick() }

    internal data class MainEvDial(val indices: IntRange, val step: Float, val index: Int, val set: (Int) -> Boolean)

    internal fun mainEvDial(): MainEvDial? {
        if (!mainControlsEnabled() || !studioRefreshable() || !cameraPreviewStreaming || cameraBindInProgress || cameraBindRequested || operatorLocked || proPhotosPending) return null
        val cam = camera ?: return null
        val state = irisEvState() ?: return null
        val lens = irisLensKey() ?: return null
        val caps = proCameraData() ?: return null
        val sensor = proSensor
        val frame = freshIrisFrame() ?: return null
        if (!exposureControl.canSetEv || sensor.mode=="Manual" || frame.aeMode==CaptureRequest.CONTROL_AE_MODE_OFF ||
            CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION !in caps.availableCaptureRequestKeys.orEmpty()) return null
        val range=state.exposureCompensationRange
        if(range.lower>=range.upper)return null
        return MainEvDial(range.lower..range.upper,state.exposureCompensationStep.toFloat(),range.clamp(exposureControl.ev)) { next->
            cam===camera && sensor===proSensor && lens==irisLensKey() && cameraPreviewStreaming && studioRefreshable() &&
                !operatorLocked && !proPhotosPending && exposureControl.setEv(next)
        }
    }

    internal fun studioReadings(): Map<String,String> {
        val frame = freshIrisFrame()
        val ev = camera?.cameraInfo?.exposureState
        val wb = when (frame?.wb) {
            1 -> "Auto"; 2 -> "Tungsten"; 3 -> "Fluorescent"; 4 -> "Warm fluor."
            5 -> "Daylight"; 6 -> "Cloudy"; 7 -> "Twilight"; 8 -> "Shade"; else -> "—"
        }
        val focus = if (frame?.af == CaptureRequest.CONTROL_AF_MODE_OFF) {
            frame.distance?.let { if (it == 0f) "Infinity" else String.format(Locale.US,"%.1f D",it) } ?: "Manual"
        } else if (frame == null) "—" else if (v287FocusModeLabel()=="CONTINUOUS") "Auto" else v287FocusModeLabel()
        val measuredEv = if (ev?.isExposureCompensationSupported == true && frame?.evIndex != null)
            String.format(Locale.US,"%+.1f",frame.evIndex * ev.exposureCompensationStep.toFloat()) else "—"
        val fps = requestedVideoFps()
        val flower = tikTokPrefs.getBoolean("flower_colour",false)
        return mapOf(
            "Exposure compensation" to measuredEv,
            "ISO / gain" to (frame?.iso?.toString() ?: "—"),
            "Shutter speed" to (frame?.exposure?.takeIf { it > 0 }?.let { "1/" + (1e9 / it).roundToInt() } ?: "—"),
            "White balance" to (if (proSensor.kelvin != null && proSensorTouched) "${proSensor.kelvin} K set" else wb),
            "Focus and subject" to focus,
            "Lens and focal length" to (frame?.focal?.let { String.format(Locale.US,"%.1f mm",it) } ?: "—"),
            "Frame rate" to (frame?.frameNs?.takeIf { it > 0 }?.let { String.format(Locale.US,"%.1f live",1e9/it) } ?: if (fps > 0) "$fps target" else "Auto"),
            "Zoom" to (camera?.cameraInfo?.zoomState?.value?.zoomRatio?.let { String.format(Locale.US,"%.1f×",it) } ?: "—"),
            "Flower colour" to (if (flower) "Flower" else if (flowerPreviewActive) "Preview" else "Natural"),
            "Movie audio" to when {
                !proMic && mainControlsEnabled() -> "Off"
                studioMuted -> "Muted"
                recording == null -> "Ready"
                audioAmplitude <= .000001 -> "Silent"
                else -> "${(20.0 * log10(audioAmplitude)).roundToInt()} dBFS"
            },
            "Focus peaking and zebras" to v287AssistModeLabel(),
            "Review last take" to (if (studioPrefs.contains("original")) "Last take" else "Empty")
        )
    }

    private fun selectFlowerLook(enabled: Boolean, previewOnly: Boolean = false) {
        if (recording != null) { toast("Change the look before the next take"); return }
        tikTokPrefs.edit().putBoolean("flower_colour", enabled && !previewOnly)
            .putBoolean("flower_preview_only", enabled && previewOnly).apply()
        updateFlowerPreview()
    }

    private fun updateFlowerPreview() {
        if (!isTikTokCam() || !::previewView.isInitialized || Build.VERSION.SDK_INT < 33) return
        val enabled = tikTokPrefs.getBoolean("flower_colour", false) || tikTokPrefs.getBoolean("flower_preview_only",false)
        flowerPreviewActive = runCatching {
            previewView.setRenderEffect(if (enabled) TikTokPicture.flowerPreview() else null)
            enabled
        }.getOrDefault(false)
    }

    internal fun studioLookDescription(): String {
        val enabled = tikTokPrefs.getBoolean("flower_colour", false)
        return when {
            !enabled && tikTokPrefs.getBoolean("flower_preview_only", false) && flowerPreviewActive ->
                "Preview only · flower   /   Original and TikTok Ready · natural"
            !enabled -> "Original · natural   /   TikTok Ready · natural"
            flowerPreviewActive -> "Preview · flower   /   Original · natural   /   TikTok Ready · flower"
            else -> "Original · natural   /   TikTok Ready · flower (export only)"
        }
    }

    private var hdrSurfaceGeneration = 0L
    private var previewRange: DynamicRange? = null
    private var hdrWindowBefore: Int? = null

    private fun hlgDisplay() = Build.VERSION.SDK_INT >= 26 && previewView.display?.hdrCapabilities
        ?.supportedHdrTypes?.contains(android.view.Display.HdrCapabilities.HDR_TYPE_HLG) == true

    private fun useHdrWindow(enabled: Boolean) {
        if (Build.VERSION.SDK_INT < 26) return
        if (enabled) {
            if (hdrWindowBefore == null) hdrWindowBefore = window.colorMode
            window.colorMode = android.content.pm.ActivityInfo.COLOR_MODE_HDR
        } else {
            hdrWindowBefore?.let { window.colorMode = it }
            hdrWindowBefore = null
        }
    }

    internal fun recordingFormat(): String = when {
        camera == null || !cameraPreviewStreaming || cameraBindInProgress -> "Waiting for camera"
        captureModes[captureModeIndex] == "PHOTO" -> "Photo mode"
        activeVideoDynamicRangeLabel == "HLG10 HDR" -> "HLG 10-bit"
        wantsVideoHdr() -> "SDR fallback"
        else -> "SDR"
    }

    internal fun captureRangeDescription(): String {
        val preview = when {
            !cameraPreviewStreaming || previewRange == null -> "Waiting for stream"
            previewRange == DynamicRange.SDR -> "SDR"
            previewRange == DynamicRange.HLG_10_BIT ->
                if (hlgDisplay()) "HLG 10-bit · HLG display supported" else "HLG 10-bit · HLG display unconfirmed"
            else -> "Other camera dynamic range"
        }
        return "Recorder · ${recordingFormat()}\nPreview stream · $preview"
    }

    internal fun lastSavedFormat(): String {
        if (!studioPrefs.getBoolean("video", true) || studioPrefs.getString("original", null) == null)
            return "No video selected"
        return studioPrefs.getString("verified_video_format", null) ?: "Open Review last take to inspect"
    }

    internal fun reviewLastFormat() = showTakeReview(preferAnnotated = false)

    private fun rememberOriginal(uri: Uri, video: Boolean) {
        if (!viewfinderControlsEnabled() || uri == Uri.EMPTY) return
        studioPrefs.edit().putString("original", uri.toString()).putBoolean("video",video)
            .remove("ready").remove("readyLook").remove("recognition_copy").remove("boxes_copy").remove("branded_copy").remove("verified_video_format").apply()
        if (mainControlsEnabled() && video) {
            val prefs = studioPrefs
            val context = applicationContext
            Thread({
                val measured = HdrRecordingFile.inspect(context, uri)
                uiHandler.post {
                    if (prefs.getString("original", null) == uri.toString()) {
                        prefs.edit().putString("verified_video_format", measured).apply()
                    }
                }
            }, "read-saved-video-format").start()
        }
    }

    private fun openTakeReplay(uri: Uri) {
        if (recording != null) { toast("Finish recording to open Take Replay"); return }
        replayDesk?.close()
        replayDesk = TakeReplayDesk(this, uri) { take, result ->
            f9DualOutputExporter.enqueueReplay(uri, take, result)
        }.also { it.show() }
    }

    private fun showTakeReview(preferAnnotated: Boolean = true) {
        val original = studioPrefs.getString("original",null)
        if (original == null) { toast("Capture a photo or video first"); return }
        studioReview?.close()
        studioReview = CameraTakeReview(this, root, previewView, bottomDeck).also { review ->
            review.show(Uri.parse(original), studioPrefs.getBoolean("video",true),
                studioPrefs.getString("ready",null)?.let(Uri::parse), studioPrefs.getString("readyLook","Natural") ?: "Natural", inspectFormat = mainControlsEnabled(), recognition = studioPrefs.getString("boxes_copy", null)?.let(Uri::parse),
                preferAnnotated = preferAnnotated, branded = (studioPrefs.getString("branded_copy", null) ?: studioPrefs.getString("recognition_copy", null))?.let(Uri::parse),
                onReplay = { review.close(); studioReview = null; openTakeReplay(Uri.parse(original)) })
        }
    }

    private fun studioDials(): List<CameraDial> {
        val zoom = camera?.cameraInfo?.zoomState?.value
        val z = if (zoom == null || zoom.maxZoomRatio <= zoom.minZoomRatio) emptyList() else
            (listOf(zoom.minZoomRatio,zoom.maxZoomRatio,zoom.zoomRatio,studioZoomA,studioZoomB) +
                listOf(.5f,1f,1.5f,2f,3f,4f,5f,10f)).filter { it in zoom.minZoomRatio..zoom.maxZoomRatio }.distinct().sorted()
        fun endpoint(name:String, value:Float, apply:(Float)->Unit): CameraDial {
            return CameraDial(name, "Choose a zoom ratio supported by the active lens.",
                z.map { String.format(Locale.US,"%.2f×",it) }, z.indexOf(value).coerceAtLeast(0), if(z.size>1) { i -> apply(z[i]) } else null)
        }
        return listOf(
            CameraDial("Movie audio", "Controls the microphone in the MP4. Companion WAV controls are separate.",
                if (mainControlsEnabled() && !proMic) listOf("Disabled for this take") else listOf("Live","Muted"),
                if (studioMuted && !(mainControlsEnabled() && !proMic)) 1 else 0, { i ->
                    val mute = i == 1
                    runCatching { recording?.mute(mute) }.onSuccess { studioMuted = mute }.onFailure { toast("Audio control unavailable on this take") }
                }),
            CameraDial("Review last take", "", open = { showTakeReview() }),
            CameraDial("Clear viewfinder", "", open = { viewfinderControls?.toggleClean() }),
            endpoint("Zoom point A", studioZoomA) { studioZoomA=it },
            endpoint("Zoom point B", studioZoomB) { studioZoomB=it },
            CameraDial("Zoom move duration","Seconds from one zoom mark to the other.",listOf("1 s","2 s","3 s","4 s","5 s","6 s"),studioSeconds-1,{ studioSeconds=it+1 }),
            CameraDial("Move curve","Interpolation for programmable zoom and A/B focus pulls.",listOf("Linear","Smooth"),if(studioCurve=="Smooth") 1 else 0,{ studioCurve=if(it==0) "Linear" else "Smooth" }),
            CameraDial("Run zoom A → B","",open={ runStudioZoom(false) }),
            CameraDial("Run zoom B → A","",open={ runStudioZoom(true) }),
            CameraDial("Stop move","",open={ stopStudioMoves() })
        )
    }

    private fun stopStudioMoves() {
        studioMoveGeneration++
        studioZoomRunning=false
        v255FocusPullGeneration++
        v255FocusPullRunning=false
    }

    private fun runStudioZoom(reverse: Boolean) {
        val cam = camera ?: return toast("Camera is starting")
        val z = cam.cameraInfo.zoomState.value ?: return
        if (z.maxZoomRatio <= z.minZoomRatio) return toast("This lens has fixed zoom")
        val a = (if(reverse) studioZoomB else studioZoomA).coerceIn(z.minZoomRatio,z.maxZoomRatio)
        val b = (if(reverse) studioZoomA else studioZoomB).coerceIn(z.minZoomRatio,z.maxZoomRatio)
        if (a == b) return toast("Choose two different zoom marks")
        studioZoomRunning=true
        subjectZoomBaseline=null
        val token = ++studioMoveGeneration
        val smooth = studioCurve == "Smooth"
        val start = SystemClock.uptimeMillis()
        val ms = studioSeconds * 1000f
        fun advance() {
            if (token != studioMoveGeneration) return
            if (camera !== cam || !studioRefreshable()) { studioZoomRunning=false; return }
            val t = ((SystemClock.uptimeMillis()-start)/ms).coerceIn(0f,1f)
            val p = if(smooth) t*t*(3f-2f*t) else t
            val future = cam.cameraControl.setZoomRatio((a+(b-a)*p).coerceIn(z.minZoomRatio,z.maxZoomRatio))
            if (t<1f) uiHandler.postDelayed({ advance() },40L) else {
                future.addListener({
                    if (token==studioMoveGeneration) {
                        studioZoomRunning=false
                        toast(if(runCatching { future.get() }.isSuccess) "Zoom move complete" else "Zoom move interrupted")
                    }
                },ContextCompat.getMainExecutor(this))
            }
        }
        advance()
    }

    internal fun studioPreview() = previewView
    internal fun openIris63()= !operatorLocked && viewfinderControls?.iris63()==true
    internal fun lensBusy63()=operatorLocked || viewfinderControls?.busy63==true
    internal fun revealLensKeys60(y:Float){if(mainControlsEnabled() && !operatorLocked)viewfinderControls?.onFocusTap(y)}
    internal fun openImagingLab(mode: ImagingMode? = null) {
        if (proPhotosPending) { toast("Finish the photo sequence before opening Imaging Lab"); return }
        val intent = Intent(this, ImagingLabActivity::class.java)
        mode?.let { intent.putExtra("tool", it.name) }
        if (lastSavedBracket.size == 3) intent.putStringArrayListExtra("bracket", ArrayList(lastSavedBracket.map { it.toString() }))
        startActivity(intent)
    }
    private var lastSavedBracket = emptyList<Uri>()

    private val cameraKeyDown = mutableMapOf<Int, Pair<Long,String>>()
    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
        if(window.decorView.findViewWithTag<LiveIsland>("is17_layer")?.remote19(event)==true)return true
        val code = event.keyCode
        if (code != android.view.KeyEvent.KEYCODE_VOLUME_UP && code != android.view.KeyEvent.KEYCODE_VOLUME_DOWN)
            return super.dispatchKeyEvent(event)
        val held = cameraKeyDown[code]
        val ready = cameraActivityResumed && mainControlsEnabled() && !operatorLocked && hasWindowFocus() &&
            !isFinishing && (currentFocus !is android.widget.EditText || currentFocus?.isShown == false) && viewfinderControls != null
        if (event.action == android.view.KeyEvent.ACTION_UP && held != null) {
            cameraKeyDown.remove(code)
            if (ready && !event.isCanceled && event.downTime == held.first) runAssignedControl(held.second)
            return true
        }
        if (event.action == android.view.KeyEvent.ACTION_DOWN && ready) {
            val action = CameraButtonSetup.volume(this,code)
            if (held != null && held.first == event.downTime) return true
            if (action != "System volume" && event.repeatCount == 0) {
                cameraKeyDown[code] = event.downTime to action
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }
    private fun runAssignedControl(action: String) {
        when (action) {
            "Shutter" -> pressStudioRecord()
            "Tools 1–12" -> viewfinderControls?.openToolList()
            "Clear view" -> viewfinderControls?.toggleClean()
            "Exposure lock" -> changeMainExposureLock()
        }
    }
    internal fun installCameraTools(rows: List<CameraToolRow>) { viewfinderControls?.installCameraTools(rows) }
    internal fun tools103(){viewfinderControls?.openToolList()}
    internal fun refreshCap103(){
        if(::recordButton.isInitialized){
            recordButton.signature103=mainControlsEnabled()&&duSharedPreferences("main.quick14",0).getBoolean("cap103",true)
            recordButton.invalidate()
        }
    }
    internal fun closeCameraTools() { viewfinderControls?.closeCameraTools() }
    internal fun openNightViewDeck() { viewfinderControls?.openNightVideo() }
    internal fun openLightScopeDeck() { viewfinderControls?.openLightScope() }
    internal fun studioRoot() = root

    internal fun viewfinderDials(group: Int): List<CameraDial> {
        if (group == 5) return studioDials()
        if (group == 4) {
            val anchor = findViewById<FrameLayout>(android.R.id.content).findViewWithTag<View>("camera_mode_settings") ?: settingsButton
            fun route(name: String, open: () -> Unit) = CameraDial(name, "", open = open)
            return listOf(
                route("Display layout") { DevelopUgandaResponsiveDeviceLayout.showChooser(this, currentCameraPage()) { root.requestLayout() } },
                route("Screen aids and guides", ::showParts9And10OverlaySettings),
                route("Camera light") { showReportLightDropdown(anchor) },
                route("Scene") { showReportSceneDropdown(anchor) },
                route("Picture look") { showReportLookDropdown(anchor) },
                route("Colour preset") { showV233ColorDropdown(anchor) },
                route("Auto-hide controls") { showReportAutoUiDropdown(anchor) },
                route("Operator lock") { showReportLockDropdown(anchor) },
                route("Clean mode") { showReportCleanDropdown(anchor) },
                route("Shot assist") { cycleShotAssist() },
                route("Advanced display") { toggleAdvancedCameraHud() },
                route("Display text size") { showReportHudSizeDropdown(anchor) },
                route("Display contrast") { showReportHudContrastDropdown(anchor) },
                route("Display backing") { showReportHudBackingDropdown(anchor) },
                route("File integrity verification") { showReportIntegrityDropdown(anchor) },
                route("Report preset") { showReportPresetDropdown(anchor) },
                route("Auto director") { toggleAutoDirector() },
                route("Director guidance") { toggleDirectorGuidance() },
                route("Match last shot") { matchLastShotContinuity() },
                route("Camera profiles and take checks") { Capture53.show(this,currentCameraPage()) },
                route("Camera capabilities and health") { openV227CameraHealth() },
                route("Brand tags and metadata") { openV228BrandMetadataStudio() }
            )
        }
        if (!isTikTokCam()) return proDials(group)
        if (group == 3) {
            val target = requestedVideoFps()
            return listOf(
                CameraDial("Frame rate", "Recording target. The saved frame rate depends on the lens and light.",
                    listOf("30 fps", "Up to 60 fps"), if (target == 60) 1 else 0, { index ->
                        if (recording != null) toast("Finish recording before changing frame rate")
                        else {
                            val next = if (index == 0) 30 else 60
                            if (target != next) { tikTokPrefs.edit().putInt("target", next).apply(); bindCamera() }
                        }
                    }),
                CameraDial("Flower colour", "Adds vibrance to leaves and petals in the TikTok Ready export.",
                    if(Build.VERSION.SDK_INT>=33) listOf("Natural","Save flower","Preview only") else listOf("Natural","Save flower"),
                    if(tikTokPrefs.getBoolean("flower_colour",false)) 1 else if(flowerPreviewActive) 2 else 0, { index ->
                        selectFlowerLook(index!=0, previewOnly=index==2)
                    }),
                CameraDial("Last saved frame rate", tikTokPrefs.getString("measured", null) ?: "Record a clip to measure its frame rate."),
                CameraDial("TikTok picture guide", "", open = ::showTikTokPicture)
            ) + listOf(
                CameraDial("Focus peaking and zebras","Show sharp edges or bright highlights in the preview.",
                    listOf("OFF","PEAK","ZEBRA","PEAK + ZEBRA"),
                    listOf("OFF","PEAK","ZEBRA","PEAK + ZEBRA").indexOf(v287AssistModeLabel()).coerceAtLeast(0),
                    { v287SetAssistMode(listOf("OFF","PEAK","ZEBRA","PEAK + ZEBRA")[it]) }),
                CameraDial("Zebra threshold","Brightness at which stripes appear.",(70..100).map { "$it%" },proZebra-70,
                    { proZebra=it+70; shotAssistView.zebraThreshold=(255*proZebra/100f).roundToInt() })
            )
        }
        val rows = proDials(group)
        return when (group) {
            2 -> rows.filter { it.name !in setOf("Recording profile", "Log and gamut") }
            else -> rows
        }
    }

    private fun proCameraData(): CameraCharacteristics? {
        if (!viewfinderControlsEnabled()) return null
        val id = camera?.let { Camera2CameraInfo.from(it.cameraInfo).cameraId } ?: return null
        if (id != proLensId) {
            proCharacteristics = runCatching {
                getSystemService(android.hardware.camera2.CameraManager::class.java)?.getCameraCharacteristics(id)
            }.getOrNull()
            proLensId = id
            proSensor = MainSensorControls()
            proSensorTouched = false
            proRequestStatus = ""
            proRequestNumber++
        }
        return proCharacteristics
    }

    internal fun proFrameReading(): String {
        val f = freshIrisFrame()
        val shutter = f?.exposure?.takeIf { it > 0 }?.let { "1/" + (1e9 / it).roundToInt() + " s" }
        return listOfNotNull(f?.iso?.let { "ISO $it" }, shutter, f?.stop?.let { "f/$it" },
            proRequestStatus.takeIf { it.isNotBlank() }).joinToString("   ·   ").ifBlank { "Waiting for lens readings" }
    }

    private var proMeterX=.5f
    private var proMeterY=.5f
    private fun meterMainShutter(bitmap: android.graphics.Bitmap) {
        val cam=camera ?: return
        val c=proCameraData() ?: return
        val state=proSensor
        val running=recording!=null||exposureControl.filming
        val live=vision101?.desk?.on("iso")==true
        if (!state.metersIso || state.aeLock==true || operatorLocked || !live&&(running||exposureControl.held)) return
        if(running && (recording==null||exposureControl.betweenSegments))return
        val f=freshIrisFrame() ?: return
        val measured=f.iso ?: return
        if (f.received<=state.lastMeterMs || f.aeMode!=CaptureRequest.CONTROL_AE_MODE_OFF) return
        val range=c[CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE] ?: return
        val maximum=range.clamp(state.ceiling ?: range.upper)
        val step=cam.cameraInfo.exposureState.exposureCompensationStep.toFloat()
        val target=((if (state.pattern=="Highlights") 220.0 else 112.0)*Math.pow(2.0,(state.ev ?: 0)*step/2.2)).roundToInt().coerceIn(12,245)
        val luma=MainExposureMeter.luminance(bitmap,state.pattern,proMeterX,proMeterY)
        val sample=vision101?.desk?.fresh()
        val face=sample?.takeIf{it.face&&vision101?.desk?.on("face")==true}
        val level=if(face!=null && state.pattern=="Camera") (2*face.subject+luma)/3 else luma
        val preserve=face!=null && face.subject in 50..112 && state.pattern=="Camera"
        val protect=sample!=null&&sample.bright>=3&&vision101?.desk?.on("protect")==true
        val raw=MainExposureMeter.nextIso(measured,level,if(preserve)minOf(target,maxOf(level,74)) else target,range.lower,maximum)
        val bounded=if(protect)minOf(raw,if(sample!!.subject>80)(measured*.95f).roundToInt() else measured) else raw
        val next=if(live)Range12.iso(measured,bounded,range.lower,maximum) else raw
        if (next==measured || next==state.iso && state.lastMeterMs>0) return
        state.lastMeterMs=f.received
        state.iso=next
        exposureControl.previewIso(next,live)
        val update=CaptureRequestOptions.Builder().setCaptureRequestOption(CaptureRequest.SENSOR_SENSITIVITY,next).build()
        val future=Camera2CameraControl.from(cam.cameraControl).addCaptureRequestOptions(update)
        future.addListener({
            if (camera===cam && state===proSensor && state.metersIso && state.iso==next && runCatching { future.get() }.isFailure) {
                state.lastMeterMs=0
                proRequestStatus="ISO update declined"
            }
        },ContextCompat.getMainExecutor(this))
    }

    internal fun tune101(restore:Boolean):String{
        if(recording!=null||proPhotosPending||operatorLocked)return "Finish capture before changing sensor processing."
        val lens=proCameraData()?:return "Waiting for camera"
        val v=vision101?:return "Open Main"
        val scene=v.scene?:return "Wait for a fresh preview"
        val photo=captureModes[captureModeIndex]=="PHOTO"
        val writable=lens.availableCaptureRequestKeys.orEmpty()
        val edges=lens.get(CameraCharacteristics.EDGE_AVAILABLE_EDGE_MODES)?:intArrayOf()
        val denoise=lens.get(CameraCharacteristics.NOISE_REDUCTION_AVAILABLE_NOISE_REDUCTION_MODES)?:intArrayOf()
        val sharp=Optics101.strength(scene,v.amount(scene.lens))
        val high=photo&&!pressure101()
        val edge=when{
            restore->null
            sharp<18->CaptureRequest.EDGE_MODE_OFF
            high&&sharp>=65->CaptureRequest.EDGE_MODE_HIGH_QUALITY
            else->CaptureRequest.EDGE_MODE_FAST
        }?.takeIf{it in edges&&CaptureRequest.EDGE_MODE in writable}
        val noise=when{
            restore->null
            v.noise(scene.lens)==0->CaptureRequest.NOISE_REDUCTION_MODE_OFF
            v.noise(scene.lens)<35&&scene.lens.iso<500->CaptureRequest.NOISE_REDUCTION_MODE_MINIMAL
            high&&v.noise(scene.lens)>=65&&scene.lens.iso>=500->CaptureRequest.NOISE_REDUCTION_MODE_HIGH_QUALITY
            else->CaptureRequest.NOISE_REDUCTION_MODE_FAST
        }?.takeIf{it in denoise&&CaptureRequest.NOISE_REDUCTION_MODE in writable}
        if(!restore&&edge==null&&noise==null)return "Sensor settings unavailable. Use a copy instead."
        commitMainSensor{
            if(restore||edge!=null)proSensor.edge=edge
            if(restore||noise!=null)proSensor.noise=noise
        }
        fun name(n:Int?)=when(n){0->"Off";1->"Fast";2->"High quality";3->"Minimal";else->"unchanged"}
        return if(restore)"Camera defaults requested" else "Requested edge ${name(edge)} · noise ${name(noise)}. Driver support varies."
    }
    private fun appendMainRequest(builder: CaptureRequestOptions.Builder) {
        if (!viewfinderControlsEnabled() || !proSensorTouched && (vision101==null||Main13.mode(this)==0)) return
        val c = proCameraData() ?: return
        if (proSensorTouched) {
            proSensor.apply(builder, c, requestedVideoFps().takeIf { it > 0 } ?: 30, captureModes[captureModeIndex]=="PHOTO")
        }
        if(vision101!=null && masterVideo.format==null && captureModes[captureModeIndex]=="VIDEO"){
            val mode=Main13.mode(this)
            if(mode==0)return
            val keys=c.availableCaptureRequestKeys.orEmpty()
            val optical=mode==2||mode==8||mode==9&&!capabilities13().second
            if(CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE in keys&&c[CameraCharacteristics.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION]?.contains(1)==true)
                builder.setCaptureRequestOption(CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE,if(optical)1 else 0)
            if((optical||mode==1)&&CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE in keys)
                builder.setCaptureRequestOption(CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE,0)
        }
    }

    private fun commitMainSensor(action: () -> Unit) {
        if (recording != null || proPhotosPending) { toast("Finish this take before changing sensor settings"); return }
        if (proCameraData() == null) { toast("Waiting for the camera"); return }
        val priorStop = proSensor.iris
        val priorMode = proSensor.mode
        action()
        if (irisOwner === camera && (priorStop != proSensor.iris ||
                (priorMode != proSensor.mode && proSensor.mode == "Program auto"))) {
            irisRevision++
            irisOwner = null
            irisRequestLens = null
            irisTarget = null
            irisError = null
        }
        proSensorTouched = true
        proRequestStatus = "Request pending"
        val message = v244ApplyCamera2Controls(restoreImageProcessing = true)
        if (message.contains("UNAVAILABLE") || message.contains("NOT READY") || message.contains("NOT EXPOSED")) {
            proRequestStatus = message
        }
    }

    internal fun proDials(group: Int): List<CameraDial> {
        val c = proCameraData()
        val cam = camera
        val s = proSensor
        val keys = c?.availableCaptureRequestKeys.orEmpty()
        val rows = mutableListOf<CameraDial>()
        fun note(name: String, why: String) { rows += CameraDial(name, why, listOf("Details")) }
        fun action(name: String, tap: () -> Unit) { rows += CameraDial(name, "", open = tap) }
        fun dial(name: String, help: String, options: List<String>, value: String, apply: (String) -> Unit) {
            if (options.isEmpty()) { note(name, help + " This setting is unavailable on the active lens or in this mode."); return }
            rows += CameraDial(name, help, options, options.indexOf(value).coerceAtLeast(0), { apply(options[it]) })
        }
        fun toggle(name: String, help: String, enabled: Boolean, change: (Boolean) -> Unit) =
            dial(name, help, listOf("Off","On"), if (enabled) "On" else "Off") { change(it == "On") }
        fun modes(name: String, help: String, key: CaptureRequest.Key<Int>, available: IntArray?,
                  labels: Map<Int,String>, selected: Int?, set: (Int?) -> Unit) {
            val values = available.orEmptyList().filter { it in labels }.associateWith { labels.getValue(it) }
            val options = if (key in keys && values.isNotEmpty() && (values.size>1 || values.keys.first()!=0)) listOf("Camera") + values.values else emptyList()
            dial(name, help, options, values[selected] ?: "Camera") { label ->
                commitMainSensor { set(values.entries.firstOrNull { it.value == label }?.key) }
            }
        }
        fun beforeTake(work: () -> Unit) {
            if (recording != null || proPhotosPending) toast("Finish the current take first") else work()
        }
        val manual = exposureControl.limits?.manual==true
        val fps = requestedVideoFps().takeIf { it > 0 } ?: 30
        val basicModes = mapOf(0 to "Off", 1 to "Fast", 2 to "High quality")
        if (group == 0) {
            val presetIsoRange=c?.get(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE)
            val presetTimeRange=c?.get(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE)
            dial("Starting light preset","Applies a supported starting shutter, ISO and white balance on this lens. Check the live meter before capture.",
                if(manual && presetIsoRange!=null && presetTimeRange!=null)listOf("Daylight","Indoor 50 Hz","Night","Movement") else emptyList(),"Daylight") { preset ->
                val target=when(preset){
                    "Indoor 50 Hz"->Triple(1_000_000_000L/50,400,CameraCharacteristics.CONTROL_AWB_MODE_AUTO)
                    "Night"->Triple(1_000_000_000L/30,800,CameraCharacteristics.CONTROL_AWB_MODE_AUTO)
                    "Movement"->Triple(1_000_000_000L/250,400,CameraCharacteristics.CONTROL_AWB_MODE_DAYLIGHT)
                    else->Triple(1_000_000_000L/120,100,CameraCharacteristics.CONTROL_AWB_MODE_DAYLIGHT)
                }
                commitMainSensor {
                    s.mode="Manual"
                    s.timeNs=presetTimeRange!!.clamp(target.first)
                    s.iso=presetIsoRange!!.clamp(target.second)
                    s.awb=target.third
                    s.aeLock=null
                    s.flicker=if(preset=="Indoor 50 Hz")CaptureRequest.CONTROL_AE_ANTIBANDING_MODE_50HZ else null
                }
            }
            val stops = irisStops()
            val priorities = if (android.os.Build.VERSION.SDK_INT >= 36) c?.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_PRIORITY_MODES).orEmptyList() else emptyList()
            val modes = buildList {
                add("Program auto")
                if (stops.size > 1 && irisWritable()) add("Aperture priority")
                if (android.os.Build.VERSION.SDK_INT >= 36 && CaptureRequest.CONTROL_AE_PRIORITY_MODE in keys) {
                    if (CaptureRequest.CONTROL_AE_PRIORITY_MODE_SENSOR_EXPOSURE_TIME_PRIORITY in priorities) add("Shutter priority")
                    if (CaptureRequest.CONTROL_AE_PRIORITY_MODE_SENSOR_SENSITIVITY_PRIORITY in priorities) add("ISO priority")
                }
                if (manual) {
                    if ("Shutter priority" !in this) add("Shutter priority")
                    add("Manual")
                }
            }
            val nativeShutter=android.os.Build.VERSION.SDK_INT>=36 && CaptureRequest.CONTROL_AE_PRIORITY_MODE_SENSOR_EXPOSURE_TIME_PRIORITY in priorities && CaptureRequest.CONTROL_AE_PRIORITY_MODE in keys
            fun updateMeterMode() {
                s.softwareShutter=manual && (!nativeShutter || s.ceiling!=null || s.pattern!="Camera")
                s.lastMeterMs=0
            }
            dial("Exposure mode", "Program uses automatic exposure. In a priority mode the camera meters the other settings. Shutter priority uses preview metering when native priority is unavailable. Manual fixes both shutter and ISO.", modes, s.mode ?: if (v244ShutterAngle > 0 || v244Iso > 0) "Manual" else "Program auto") { mode ->
                commitMainSensor {
                    if (s.mode != "Manual") { freshIrisFrame()?.iso?.let { s.iso = it }; freshIrisFrame()?.exposure?.let { s.timeNs = it } }
                    s.mode = mode; updateMeterMode(); v244ShutterAngle = 0; v244Iso = 0
                    s.iris = if (mode == "Aperture priority" || mode == "Manual") (s.iris ?: stops.firstOrNull()) else null
                    if (mode == "Program auto") { s.aeLock = null; s.angle = null }
                }
            }
            if (stops.size > 1 && irisWritable()) dial("Aperture", "Choosing a stop enters aperture priority unless manual exposure is active.",
                stops.map { "f/$it" }, "f/${s.iris ?: irisAppliedStop() ?: stops.first()}") {
                commitMainSensor { s.iris = it.substringAfter('/').toFloat(); if (s.mode != "Manual") s.mode = "Aperture priority" }
            } else note("Aperture  ·  " + irisSummary(), "The active lens reports " + irisSummary().lowercase() + ".")
            val range = c?.get(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE)
            val times = listOf(15,24,25,30,48,50,60,90,100,120,125,200,240,250,500,1000,2000,4000,8000)
                .filter { it >= fps && range?.contains(1_000_000_000L/it) == true && (manual || "Shutter priority" in modes) }
            fun selectTime(ns: Long, angle: Int?) = commitMainSensor {
                if (s.mode != "Manual" && "Shutter priority" in modes) s.mode = "Shutter priority"
                else if (s.mode != "Manual") { s.iso = freshIrisFrame()?.iso ?: s.iso; s.mode = "Manual" }
                s.timeNs = ns; s.angle = angle; updateMeterMode()
            }
            val shutterLabel = "1/" + (1e9/s.shutter(fps)).roundToInt()
            val shutterOptions = times.map { "1/$it" }
            dial("Shutter speed", "Exposure per frame in seconds. Selecting a speed enters shutter priority where available, otherwise manual with the current ISO.", if (times.isEmpty()) emptyList() else listOf("Auto") + shutterOptions,
                if (s.mode in listOf("Manual","Shutter priority")) shutterLabel else "Auto") {
                if (it == "Auto") commitMainSensor { s.mode = "Program auto"; s.angle = null; v244ShutterAngle=0; v244Iso=0 }
                else selectTime(1_000_000_000L/it.substringAfter('/').toInt(), null)
            }
            val angles = listOf(45,90,144,172,180,216,270,360).filter { range?.contains((1e9*it/(360.0*fps)).toLong()) == true && (manual || "Shutter priority" in modes) }
            dial("Shutter angle", "Calculated at the selected frame rate of $fps fps. 180° exposes for half of each frame.", if (angles.isEmpty()) emptyList() else listOf("Speed / auto") + angles.map { "$it°" }, s.angle?.let { "$it°" } ?: "Speed / auto") {
                if (it == "Speed / auto") commitMainSensor { s.timeNs = s.shutter(fps); s.angle=null }
                else selectTime(s.timeNs, it.removeSuffix("°").toInt())
            }
            if (captureModes[captureModeIndex]=="PHOTO") {
                val longTimes=listOf(125L,250L,500L,1000L,2000L,4000L,8000L,15000L,30000L).filter { manual && range?.contains(it*1_000_000L)==true }
                dial("Long photo exposure","Hold the phone steady or use a tripod. Maximum duration comes from the selected sensor.",if(longTimes.isEmpty()) emptyList() else listOf("Auto")+longTimes.map { "$it ms" },if(s.mode=="Manual" && s.angle==null) "${s.timeNs/1_000_000L} ms" else "Auto") {
                    if (it=="Auto") commitMainSensor { s.mode="Program auto"; s.angle=null }
                    else commitMainSensor { s.mode="Manual"; s.angle=null; s.timeNs=it.substringBefore(' ').toLong()*1_000_000L }
                }
            }
            val isoRange = c?.get(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE)
            val isos = if (isoRange != null && (manual || "ISO priority" in modes)) (supportedManualIsoChoices()+listOf(isoRange.lower,isoRange.upper,s.iso)).distinct().filter { isoRange.contains(it) }.sorted() else emptyList()
            dial("ISO / gain", "Sensor sensitivity. ISO priority uses automatic shutter where supported. Manual uses the measured shutter as its starting point.",
                if (isos.isEmpty()) emptyList() else listOf("Auto")+isos.map { it.toString() }, if (s.mode in listOf("Manual","ISO priority")) s.iso.toString() else "Auto") {
                commitMainSensor {
                    if (it == "Auto") { s.mode="Program auto"; v244Iso=0; v244ShutterAngle=0 }
                    else { if (s.mode != "Manual") { s.mode=if ("ISO priority" in modes) "ISO priority" else "Manual"; s.timeNs=freshIrisFrame()?.exposure ?: s.timeNs }; s.iso=it.toInt() }
                }
            }
            dial("Auto ISO ceiling","Choose the highest sensitivity for shutter priority. The preview meter holds the selected shutter speed and varies ISO up to this limit.",
                if (manual && isos.isNotEmpty()) listOf("Lens maximum")+isos.map { it.toString() } else emptyList(),s.ceiling?.toString() ?: "Lens maximum") {
                commitMainSensor {
                    s.ceiling=it.toIntOrNull()
                    if (s.mode!="Shutter priority") { val f=freshIrisFrame(); s.timeNs=f?.exposure ?: s.timeNs; s.iso=f?.iso ?: s.iso; s.mode="Shutter priority" }
                    updateMeterMode()
                }
            }
            dial("Metering pattern","In shutter priority, average the frame, weight the centre, meter the last tapped spot or protect bright details. Camera uses native priority if available.",
                if (manual) listOf("Camera","Average","Centre","Tap spot","Highlights") else emptyList(),s.pattern) { commitMainSensor {
                    s.pattern=it
                    if (s.mode!="Shutter priority") { val f=freshIrisFrame(); s.timeNs=f?.exposure ?: s.timeNs; s.iso=f?.iso ?: s.iso; s.mode="Shutter priority" }
                    updateMeterMode()
                } }
            val ev = irisEvState()
            val indices = if (ev != null && s.mode!="Manual" && (exposureControl.canSetEv || s.metersIso)) (ev.exposureCompensationRange.lower..ev.exposureCompensationRange.upper).toList() else emptyList()
            val evs = indices.map { String.format(Locale.US,"%+.2f EV", it*(ev?.exposureCompensationStep?.toFloat() ?: 0f)) }
            dial("Exposure compensation","Adjust brightness in EV steps without releasing the hold.",evs,
                evs.getOrNull(indices.indexOf(if(s.metersIso) s.ev ?: 0 else exposureControl.ev)) ?: "") {
                val next=indices[evs.indexOf(it)]
                if(s.metersIso) { if(recording==null) s.ev=next } else exposureControl.setEv(next)
            }
            if ((c?.get(CameraCharacteristics.CONTROL_AE_LOCK_AVAILABLE)==true || s.metersIso) && s.mode!="Manual")
                toggle("Exposure lock","Hold the metered exposure and white balance.",if(s.metersIso) s.aeLock==true else exposureControl.wantAe) {changeMainExposureLock(it)}
            else note("Exposure lock","Requires automatic exposure and an AE-lock capable lens.")
            val densities=c?.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FILTER_DENSITIES)?.distinct()?.sorted().orEmpty()
            dial("Optical ND", "Physical neutral-density filter strength in stops. A fixed phone lens may require a clip-on filter.", if (densities.size > 1 && CaptureRequest.LENS_FILTER_DENSITY in keys) densities.map { "$it stops" } else emptyList(), "${s.nd ?: 0f} stops") { commitMainSensor { s.nd=it.substringBefore(' ').toFloat() } }
            modes("Anti-flicker","Use 50 Hz under mains-powered lighting in Uganda. Applies with automatic exposure.",CaptureRequest.CONTROL_AE_ANTIBANDING_MODE,c?.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_ANTIBANDING_MODES),mapOf(0 to "Off",1 to "50 Hz",2 to "60 Hz",3 to "Auto"),s.flicker) { s.flicker=it }
            action("Reset sensor adjustments") {
                beforeTake {
                    proSensor=MainSensorControls(); proSensorTouched=false; proRequestNumber++; proRequestStatus=""
                    v244ShutterAngle=0; v244Iso=0; v244WhiteBalanceIndex=0
                    exposureControl.choose(true,remeter=true)
                    v244ApplyCamera2Controls(); v246ApplyCinemaImageEngine(); v247ApplyAdaptiveDetail()
                }
            }
            note("Base ISO and EI","This recorder exposes sensor sensitivity and metered readback. The phone does not expose an independent cinema exposure index.")
        }
        if (group == 1) {
            action("Lens and focal length") { beforeTake { showRealCameraDevicePicker() } }
            val zoom=cam?.cameraInfo?.zoomState?.value
            if (zoom != null && zoom.maxZoomRatio > zoom.minZoomRatio) {
                val levels=(listOf(zoom.minZoomRatio,zoom.maxZoomRatio,zoom.zoomRatio)+listOf(.5f,1f,1.5f,2f,3f,5f,10f)).distinct().filter { it in zoom.minZoomRatio..zoom.maxZoomRatio }.sorted()
                val labels=levels.map { String.format(Locale.US,"%.2f×",it) }
                dial("Zoom","Optical and digital range reported by the active camera.",labels,labels[levels.indexOf(zoom.zoomRatio)]) { cam.cameraControl.setZoomRatio(levels[labels.indexOf(it)]) }
            } else note("Zoom","This lens reports a fixed field of view.")
            dial("Focus and subject","Tap a subject on the viewfinder. Choose continuous AF, a subject type or a held focus.",listOf("CONTINUOUS","AF LOCK","TAP OBJECT","AUTO TYPE","PERSON","VEHICLE","ANIMAL","BIRD","AIRCRAFT","CONSTRUCTION",ParticipantRoster.MODE,ObjectReferenceMemory.MODE),v287FocusModeLabel()) {
                beforeTake { commitMainSensor { s.focus=null }; v287SetFocusMode(it) }
            }
            val near=c?.get(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE) ?: 0f
            val distances=if (near > 0f && CaptureRequest.LENS_FOCUS_DISTANCE in keys && c?.get(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES)?.contains(CaptureRequest.CONTROL_AF_MODE_OFF)==true) (0..40).map { near*it/40 } else emptyList()
            val labels=distances.map { if (it == 0f) "Infinity" else String.format(Locale.US,"%.2f D",it) }
            dial("Manual focus distance","Move from infinity to the closest supported focus. Dioptres are the reciprocal of distance in metres.",if (labels.isEmpty()) labels else listOf("Autofocus")+labels, labels.getOrNull(distances.indexOf(s.focus)) ?: "Autofocus") {
                beforeTake { val p=labels.indexOf(it); v287SetFocusMode("CONTINUOUS"); commitMainSensor { s.focus=distances.getOrNull(p) } }
            }
            val areas=mapOf("Spot" to .06f,"Zone" to .15f,"Wide" to .35f)
            dial("Tap focus and metering area","Choose the size of the region, close the panel and tap a subject in the viewfinder.",if ((c?.get(CameraCharacteristics.CONTROL_MAX_REGIONS_AF) ?: 0)+(c?.get(CameraCharacteristics.CONTROL_MAX_REGIONS_AE) ?: 0)>0) areas.keys.toList() else emptyList(),areas.entries.firstOrNull { it.value==s.meterSize }?.key ?: "Zone") { s.meterSize=areas.getValue(it) }
            dial("Tracking response","How often subject tracking updates the meter.",listOf("SMOOTH","NORMAL","FAST"),v255TrackingResponse()) { v255SetTrackingResponse(it) }
            dial("Focus pull duration","Time to travel between the stored A and B focus distances.",listOf("800","1200","1800","2500"),v255FocusPullMs().toString()) { v255SetFocusPullMs(it) }
            for (endpoint in listOf("A","B")) {
                dial("Focus point $endpoint","Lens travel from infinity (0%) to near (100%).",(0..100 step 5).map { "$it%" },""+(if (endpoint=="A") v255FocusA() else v255FocusB())+"%") {
                    if (endpoint=="A") v255SetFocusA(it.removeSuffix("%")) else v255SetFocusB(it.removeSuffix("%"))
                }
            }
            action("Run focus pull A → B") { if (near > 0) { if (!v255FocusPullEnabled()) v255ToggleFocusPull(); v255RunFocusPull("A TO B") } else toast("Fixed-focus lens") }
            val stab=cam?.cameraInfo?.let { runCatching { Recorder.getVideoCapabilities(it).isStabilizationSupported }.getOrDefault(false) } == true
            dial("Video stabilisation","Switch electronic stabilisation for the next take.",if (stab) listOf("DEVICE","ON","OFF") else emptyList(),v254StabilizationPolicy()) { beforeTake { if (it=="ON") s.optical=CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE_OFF; v254SetStabilizationPolicy(it) } }
            modes("Optical stabilisation","Optical stabilisation uses the active lens. Choose one stabilisation system at a time.",CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE,c?.get(CameraCharacteristics.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION),mapOf(0 to "Off",1 to "On"),s.optical) { s.optical=it; if (it==CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE_ON && v254StabilizationPolicy()!="OFF") v254SetStabilizationPolicy("OFF") }
            modes("Colour fringe correction","Lens correction in the captured image.",CaptureRequest.COLOR_CORRECTION_ABERRATION_MODE,c?.get(CameraCharacteristics.COLOR_CORRECTION_AVAILABLE_ABERRATION_MODES),basicModes,s.fringe) { s.fringe=it }
            modes("Lens shading","Correct darker corners.",CaptureRequest.SHADING_MODE,c?.get(CameraCharacteristics.SHADING_AVAILABLE_MODES),basicModes,s.shading) { s.shading=it }
            if (android.os.Build.VERSION.SDK_INT>=28) modes("Lens distortion","Correct lens geometry where the device exposes a choice.",CaptureRequest.DISTORTION_CORRECTION_MODE,c?.get(CameraCharacteristics.DISTORTION_CORRECTION_AVAILABLE_MODES),basicModes,s.distortion) { s.distortion=it }
            note("Breathing and sensor-shift control","The main capture pipeline has no independent switch for focus breathing or sensor-shift hardware.")
        }
        if (group == 2) {
            modes("White balance","Auto or a lighting preset from this lens.",CaptureRequest.CONTROL_AWB_MODE,c?.get(CameraCharacteristics.CONTROL_AWB_AVAILABLE_MODES),
                mapOf(1 to "Auto",2 to "Tungsten",3 to "Fluorescent",4 to "Warm fluorescent",5 to "Daylight",6 to "Cloudy",7 to "Twilight",8 to "Shade"),s.awb) { s.awb=it; s.kelvin=null; s.wbLock=false }
            if (c?.get(CameraCharacteristics.CONTROL_AWB_LOCK_AVAILABLE)==true) toggle("White balance lock","Hold the current automatic white balance.",exposureControl.wantWb && !exposureControl.fixedWhite) { commitMainSensor { s.kelvin=null; s.awb=CaptureRequest.CONTROL_AWB_MODE_AUTO; exposureControl.whiteBalance(it) } }
            val kr=if (android.os.Build.VERSION.SDK_INT>=36 && cam?.let { v246AvailableColorCorrectionModes(Camera2CameraInfo.from(it.cameraInfo)).contains(CaptureRequest.COLOR_CORRECTION_MODE_CCT) }==true && CaptureRequest.COLOR_CORRECTION_COLOR_TEMPERATURE in keys) c?.get(CameraCharacteristics.COLOR_CORRECTION_COLOR_TEMPERATURE_RANGE) else null
            val temps=if (kr!=null) ((kr.lower..kr.upper step 100).toList()+kr.upper).map { "$it K" } else emptyList()
            dial("Colour temperature","Set an absolute Kelvin value using the lens's native colour-temperature mode.",if (temps.isEmpty()) temps else listOf("Auto")+temps,s.kelvin?.let { "$it K" } ?: "Auto") { commitMainSensor { s.kelvin=it.substringBefore(' ').toIntOrNull(); s.awb=CaptureRequest.CONTROL_AWB_MODE_AUTO; s.wbLock=false } }
            dial("White balance tint","Fine-tune the green–magenta axis in native Kelvin mode.",if (kr!=null && android.os.Build.VERSION.SDK_INT>=36 && CaptureRequest.COLOR_CORRECTION_COLOR_TINT in keys) (-50..50 step 2).map { it.toString() } else emptyList(),s.tint.toString()) { commitMainSensor { if (s.kelvin==null) s.kelvin=kr?.clamp(5500); s.tint=it.toInt(); s.wbLock=false } }
            val hdr=cam?.let { runCatching { Recorder.getVideoCapabilities(it.cameraInfo).getSupportedQualities(DynamicRange.HLG_10_BIT).isNotEmpty() }.getOrDefault(false) } == true
            dial("Recording profile","Standard dynamic range or supported 10-bit HLG HDR. The recorder selects the associated colour gamut.",if (hdr) listOf("SDR","HLG 10-bit") else listOf("SDR"),if (wantsVideoHdr()) "HLG 10-bit" else "SDR") { beforeTake {
                resolution.selectHdr(if(it=="SDR") "SDR" else "HLG HDR")
                val hd=qualityModes[qualityIndex].contains("SOCIAL")
                v253SetQuality(if (it=="SDR") (if(hd) "SOCIAL FHD" else "MASTER UHD") else (if(hd) "SOCIAL HDR" else "MASTER HDR"))
            } }
            val curves=c?.get(CameraCharacteristics.TONEMAP_AVAILABLE_TONE_MAP_MODES)?.contains(CaptureRequest.TONEMAP_MODE_CONTRAST_CURVE)==true && CaptureRequest.TONEMAP_CURVE in keys && !wantsVideoHdr()
            fun tone(name: String, help: String, range: IntProgression, value: Int, change:(Int)->Unit) =
                dial(name,help,if(curves) range.map { it.toString() } else emptyList(),value.toString()) { commitMainSensor { change(it.toInt()) } }
            tone("Contrast","Adjust the midtone slope of the recorded SDR tone curve.",-40..40 step 5,s.contrast) { s.contrast=it }
            tone("Black level and shadows","Raise shadows or deepen the black level.",-25..25 step 5,s.shadows) { s.shadows=it }
            tone("Highlights","Lower the upper end of the SDR curve to soften highlights.",-30..30 step 5,s.highs) { s.highs=it }
            tone("Gamma × 100","100 is neutral. Larger values lift midtones.",70..150 step 5,s.gamma) { s.gamma=it }
            modes("Sharpening","Select the camera's edge-enhancement processing.",CaptureRequest.EDGE_MODE,c?.get(CameraCharacteristics.EDGE_AVAILABLE_EDGE_MODES),basicModes,s.edge) { s.edge=it }
            modes("Noise reduction","Choose how aggressively the camera processes noise and fine texture.",CaptureRequest.NOISE_REDUCTION_MODE,c?.get(CameraCharacteristics.NOISE_REDUCTION_AVAILABLE_NOISE_REDUCTION_MODES),basicModes+(3 to "Minimal"),s.noise) { s.noise=it }
            action("LUT, strength and individual colours") { root.findViewWithTag<View>("develop_uganda_v235_live_grade_panel")?.performClick() }
            action("Grade and export a saved clip") { beforeTake { startActivity(Intent(this,DevelopUgandaEditorActivity::class.java)) } }
            note("Log and gamut","Native Log and arbitrary capture gamut are unavailable in this recorder. Use the HDR profile where supported or grade the saved clip in the editor.")
        }
        if (group == 3) {
            dial("Capture mode","Select video or still photo before using the main shutter.", captureModes,captureModes[captureModeIndex]) { beforeTake { if (it!=captureModes[captureModeIndex]) cycleCaptureMode() } }
            val caps=cam?.let { runCatching { Recorder.getVideoCapabilities(it.cameraInfo) }.getOrNull() }
            val available=caps?.getSupportedQualities(if (wantsVideoHdr()) DynamicRange.HLG_10_BIT else DynamicRange.SDR).orEmpty()
            val qualities=RecordingResolution.profiles.filterValues { it in available }.keys.toList()
            dial("Resolution","Requested recording size. Active output: $coreDeliveredProfileLabel.",listOf("Auto")+qualities,resolution.wanted) { beforeTake { resolution.selectSize(it) } }
            action("Video quality") { beforeTake {
                Footage.panel(this,currentCameraPage(),rebind={if(!proPhotosPending && recording==null)bindCamera()})
            } }
            action("Photo quality") { beforeTake {
                PhotoLab.show(this,stillPage(),true) {
                    if(recording==null && !proPhotosPending && captureModes[captureModeIndex]=="PHOTO")bindCamera()
                }
            } }
            action("Spot colour") { SpotColour.camera(this,currentCameraPage(),previewView) }
            action("Video master") { beforeTake { VideoDesk.show(this,currentCameraPage(),::bindCamera) } }
            action("Resolution options") { resolution.show() }
            val rates=cam?.cameraInfo?.supportedFrameRateRanges.orEmpty().filter { it.lower==it.upper }.map { it.upper }.distinct().sorted()
            dial("Frame rate","Request a fixed recording frame rate for the next video. The camera may fall back for a particular format.",listOf("Profile")+rates.map { "$it fps" },(resolution.fps ?: proFps)?.let { "$it fps" } ?: "Profile") { beforeTake { proFps=it.substringBefore(' ').toIntOrNull(); resolution.selectRate(proFps); bindCamera() } }
            dial("Encoder bitrate","Target in megabits per second. Actual file bitrate varies with content and encoder.",listOf("Profile")+listOf(8,12,16,24,32,45,60,80).map { "$it Mbps" },proMbps?.let { "$it Mbps" } ?: "Profile") { beforeTake { proMbps=it.substringBefore(' ').toIntOrNull(); bindCamera() } }
            val aspects=listOf("Profile","16:9","4:3")
            dial("Capture aspect","Request a recording aspect ratio; available stream sizes depend on the lens.",aspects,when(proAspect) { AspectRatio.RATIO_16_9 -> "16:9"; AspectRatio.RATIO_4_3 -> "4:3"; else -> "Profile" }) { beforeTake { proAspect=when(it) { "16:9" -> AspectRatio.RATIO_16_9; "4:3" -> AspectRatio.RATIO_4_3; else -> null }; bindCamera() } }
            val encoders=runCatching { android.media.MediaCodecList(android.media.MediaCodecList.REGULAR_CODECS).codecInfos.filter { it.isEncoder }.flatMap { it.supportedTypes.asList() }.toSet() }.getOrDefault(emptySet())
            val codecs=mapOf("H.264" to MimeTypes.VIDEO_H264,"H.265 / HEVC" to MimeTypes.VIDEO_H265).filterValues { it in encoders }.keys.toList()
            dial("Delivery copy codec","Pick a saved clip to create an MP4 in Movies/develop.uganda/Camera Exports. The original stays in the gallery.",codecs,proCopyCodec) { proCopyCodec=it }
            if (codecs.isNotEmpty()) action("Save clip in selected codec") { beforeTake {
                if (proCopy!=null) toast("An export is already running") else {
                    if(proCopyCodec !in codecs) proCopyCodec=codecs.first()
                    proCopyPicker.launch(arrayOf("video/*"))
                }
            } }
            action("Playback speed and crop in editor") { beforeTake { startActivity(Intent(this,DevelopUgandaEditorActivity::class.java)) } }
            note("Capture codec, sampling and sensor window","CameraX negotiates the capture codec and chroma sampling. HLG requests 10-bit. Open-gate, ProRes and RAW video are unavailable in this recorder.")
            dial("Focus peaking and zebras","Preview only. Peaking marks contrast edges. Zebras mark bright areas.",listOf("OFF","PEAK","ZEBRA","PEAK + ZEBRA"),v287AssistModeLabel()) { v287SetAssistMode(it) }
            action("Camera framing guides") { CameraFraming.settings(this,currentCameraPage()) { shotAssistView.updateFocusStyle() } }
            action("Focus assistant settings") { FieldFocusAssistant.settings(this) { syncFieldFocusAssistant() } }
            dial("Zebra threshold","Percentage of display luma at which zebra stripes start.",(70..100).map { "$it%" },"$proZebra%") { proZebra=it.removeSuffix("%").toInt(); shotAssistView.zebraThreshold=(255*proZebra/100f).roundToInt() }
            toggle("Focus magnifier","Magnify the preview centre by 2× to inspect focus. The recorded frame stays at the selected zoom.",focusPunchIn) {
                focusPunchIn=it; previewView.scaleX=if(it) 2f else 1f; previewView.scaleY=previewView.scaleX
            }
            toggle("Waveform","Display the distribution of luminance across the viewfinder.",v255WaveformEnabled()) { if(it!=v255WaveformEnabled()) v255ToggleWaveform() }
            toggle("False colour","Colour-code preview brightness.",v255FalseColorEnabled()) { if(it!=v255FalseColorEnabled()) v255ToggleFalseColor() }
            toggle("RGB parade","Display red, green and blue levels separately.",v261RgbParadeEnabled()) { if(it!=v261RgbParadeEnabled()) v261ToggleRgbParade() }
            dial("Histogram or vectorscope","Measured from preview pixels. Histogram plots brightness; vectorscope plots chroma.",listOf("Off","Histogram","Vectorscope"),proExtraScope) { proExtraScope=it; v255MonitorView.extraScope=it; v255SyncMonitorViews() }
            toggle("Record microphone","Include the microphone track in the next video.",proMic) { beforeTake { proMic=it } }
            toggle("Audio meter","Monitor captured audio level on screen.",v254AudioMeterEnabled()) { if(it!=v254AudioMeterEnabled()) v254ToggleAudioMeter() }
            val inputs=DevelopUgandaV272FieldSoundContinuity.captureInputs(this)
            val names=inputs.map { "${it.productName} · ${it.id}" }
            dial("WAV microphone input","Preferred input for the separate safety WAV. The MP4 audio follows Android routing.",listOf("Auto")+names,names.getOrNull(inputs.indexOfFirst { it.id==proWav.inputId }) ?: "Auto") { beforeTake { proWav=proWav.copy(inputId=inputs.getOrNull(names.indexOf(it))?.id) } }
            dial("WAV input gain","Digital gain on the primary WAV channel. The safety channel keeps its independent -12 dB path.",(-12..12 step 3).map { "$it dB" },"${proWav.gainDb} dB") { beforeTake { proWav=proWav.copy(gainDb=it.substringBefore(' ').toInt()) } }
            toggle("WAV limiter","Soft-limit the primary channel while recording the companion WAV.",proWav.limiter) { beforeTake { proWav=proWav.copy(limiter=it) } }
            dial("WAV channel routing","Map the normal and safety feeds to the two channels in the companion WAV.",listOf("Primary L / safety R","Safety L / primary R","Primary both"),proWav.channels) { beforeTake { proWav=proWav.copy(channels=it) } }
            dial("WAV headphone level","Playback level for the wired or USB headphone monitor during the next take.",(0..100).map { "$it%" },"${proWav.monitorPercent}%") { beforeTake { proWav=proWav.copy(monitorPercent=it.removeSuffix("%").toInt()); MonitorLevel.set(this@DevelopUgandaCameraActivity,proWav.monitorPercent) } }
            action("Microphone route and level test") { beforeTake { v272RunAudioTest() } }
            toggle("Create proxy","Generate a smaller H.264/AAC companion through the existing proxy workflow.",proProxy && v265ProxyEnabled()) { beforeTake { proProxy=it; if(it!=v265ProxyEnabled()) v265ToggleProxy() } }
            dial("Proxy quality","Choose the smaller review copy quality.",listOf("LOW","BALANCED","HIGH"),v265ProxyQuality()) { v265SetProxyQuality(it) }
            action("Proxy and media review") { beforeTake { v265OpenProxySyncReview() } }
            dial("Timecode display","Choose the camera display clock.",listOf("REC RUN","FREE RUN","TIME OF DAY"),v256TimecodeMode()) { v256SetTimecodeMode(it) }
            val stillFormats=cam?.let { runCatching { ImageCapture.getImageCaptureCapabilities(it.cameraInfo).supportedOutputFormats }.getOrNull() }.orEmpty()
            dial("Photo file format","Choose the format for the main shutter. RAW + JPEG saves both versions of each exposure.",proPhotoFormats.filterValues { it in stillFormats }.keys.toList(),proPhotoFormats.entries.firstOrNull { it.value==proPhotoFormat }?.key ?: "JPEG") { beforeTake {
                proPhotoFormat=proPhotoFormats.getValue(it)
                if (proSeries==ZoomBurst.mode && proPhotoFormat!=ImageCapture.OUTPUT_FORMAT_JPEG) proSeries="Standard"
                if(captureModes[captureModeIndex]!="PHOTO") cycleCaptureMode() else bindCamera()
            } }
            action("Open Photo Pro") { beforeTake { startActivity(Intent(this,DevelopUgandaPhotoProCameraActivity::class.java)) } }
            if (proSavedPhotos.isNotEmpty() || proPhotosPending) note("Last photo sequence · $proPhotoStatus",proPhotoStatus)
            dial("Photo timer","Delay the first exposure after tapping the shutter.",listOf("0","2","5","10").map { "$it s" },"$proTimer s") { beforeTake { proTimer=it.substringBefore(' ').toInt() } }
            dial("Photo burst","Save each JPEG before taking the next frame.",listOf("1","3","5","10"),proBurst.toString()) { beforeTake { proBurst=it.toInt() } }
            dial("Interval between photos","Wait after each saved photo in a burst.",listOf(0,1,2,5,10).map { "$it s" },"${proIntervalMs/1000} s") { beforeTake { proIntervalMs=it.substringBefore(' ').toInt()*1000 } }
            val series=buildList {
                add("Standard")
                if (mainControlsEnabled() && proPhotoFormat == ImageCapture.OUTPUT_FORMAT_JPEG) add(ZoomBurst.mode)
                if (irisEvState()?.exposureCompensationRange?.let { it.lower<0 && it.upper>0 }==true && s.mode!="Manual" && s.aeLock!=true) add("Exposure bracket")
                if ((c?.get(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE) ?: 0f)>0f && CaptureRequest.LENS_FOCUS_DISTANCE in keys && c?.get(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES)?.contains(CaptureRequest.CONTROL_AF_MODE_OFF)==true) add("Focus shift")
            }
            dial("Photo sequence","Zoom burst aligns three JPEGs and keeps the sharpest original. Exposure bracket saves three JPEGs around the current exposure. Focus shift captures three distances between A and B. The timer and interval apply to both.",series,proSeries) { beforeTake { proSeries=it } }
            val flashModes=mapOf("Off" to ImageCapture.FLASH_MODE_OFF,"Auto" to ImageCapture.FLASH_MODE_AUTO,"On" to ImageCapture.FLASH_MODE_ON)
            dial("Still flash","Use the built-in flash during still capture.",if(cam?.cameraInfo?.hasFlashUnit()==true) flashModes.keys.toList() else emptyList(),flashModes.entries.first { it.value==proFlash }.key) { beforeTake { proFlash=flashModes.getValue(it); imageCapture?.flashMode=proFlash } }
            note("Production hardware","The MP4 uses system microphone routing and analogue gain. WAV controls are separate. Dual-card relay, genlock and external flash groups require compatible hardware.")
            note("Special still modes","The photo format dial lists the encoders this capture session supports. Mechanical shutter, hardware pixel shift and wireless flash sync are unavailable. For composited exposures, open the editor and blend two layers.")
        }
        return rows
    }

    private fun IntArray?.orEmptyList(): List<Int> = this?.toList().orEmpty()

    private fun v244ApplyCamera2Controls(restoreImageProcessing: Boolean = false): String {
        val cam = camera ?: return "CAMERA NOT READY"

        if (recording != null) {
            return "STOP RECORDING BEFORE CHANGING MANUAL CAMERA CONTROL"
        }

        return try {
            val info = Camera2CameraInfo.from(cam.cameraInfo)
            val builder = CaptureRequestOptions.Builder()
            irisTarget?.takeIf { irisOwner === cam && irisRequestLens == irisLensKey() }?.let { builder.setCaptureRequestOption(CaptureRequest.LENS_APERTURE, it) }
            val manualRequested = v244ShutterAngle > 0 || v244Iso > 0
            var fixedIso:Int?=null
            var fixedTime:Long?=null
            val requestedFps = if (mainControlsEnabled() && captureModes[captureModeIndex]=="PHOTO") 0 else requestedVideoFps()
            val fpsRanges =
                info.getCameraCharacteristic(
                    CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES
                ) ?: emptyArray()
            val selectedFpsRange =
                if (masterVideo.format!=null && requestedFps>0) fpsRanges.firstOrNull {it.lower==requestedFps && it.upper==requestedFps}
                else if (isInterviewCamera()) {
                    f9InterviewFrameRateRange(cam.cameraInfo)
                } else if (isTikTokCam()) {
                    tikTokSessionFps?.takeIf { it in fpsRanges }
                } else if (requestedFps > 0) {
                    fpsRanges.firstOrNull { (resolution.fps!=null || (mainControlsEnabled() && (proFps != null || nightRate.bound))) && it.lower == requestedFps && it.upper == requestedFps }
                        ?: fpsRanges
                        .filter { it.upper >= requestedFps }
                        .minByOrNull { it.upper - requestedFps }
                        ?: fpsRanges.maxByOrNull { it.upper }
                } else {
                    null
                }
            val deliveredFps =
                selectedFpsRange?.upper
                    ?: requestedFps.takeIf { it > 0 }
                    ?: 30

            if (selectedFpsRange != null) {
                builder.setCaptureRequestOption(
                    CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE,
                    selectedFpsRange
                )
                activeVideoFpsLabel =
                    if (selectedFpsRange.upper == requestedFps) {
                        "${selectedFpsRange.upper} FPS DEVICE"
                    } else {
                        "${selectedFpsRange.upper} FPS DEVICE (${requestedFps} REQUEST)"
                    }
            } else if (requestedFps <= 0) {
                activeVideoFpsLabel = "AUTO LOW-LIGHT FPS"
            } else {
                activeVideoFpsLabel = "AUTO FPS"
            }

            if (manualRequested && v244ManualSensorSupported()) {
                val isoRange =
                    info.getCameraCharacteristic(
                        CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE
                    )
                val exposureRange =
                    info.getCameraCharacteristic(
                        CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE
                    )

                if (isoRange == null || exposureRange == null) {
                    return "MANUAL SENSOR RANGE NOT EXPOSED BY THIS CAMERA"
                }

                val fps = deliveredFps
                val angle = v244ShutterAngle.takeIf { it > 0 } ?: 180
                val frameNs = 1_000_000_000L / fps.coerceAtLeast(1)
                val exposureNs =
                    (frameNs.toDouble() * angle.toDouble() / 360.0)
                        .toLong()
                        .coerceIn(exposureRange.lower, exposureRange.upper)
                val iso =
                    (v244Iso.takeIf { it > 0 } ?: 200)
                        .coerceIn(isoRange.lower, isoRange.upper)

                fixedIso=iso;fixedTime=exposureNs
                builder.setCaptureRequestOption(
                    CaptureRequest.CONTROL_AE_MODE,
                    CaptureRequest.CONTROL_AE_MODE_OFF
                )
                builder.setCaptureRequestOption(
                    CaptureRequest.SENSOR_EXPOSURE_TIME,
                    exposureNs
                )
                builder.setCaptureRequestOption(
                    CaptureRequest.SENSOR_SENSITIVITY,
                    iso
                )
            } else {
                if (manualRequested && !v244ManualSensorSupported()) {
                    v244ShutterAngle = 0
                    v244Iso = 0
                }
                builder.setCaptureRequestOption(
                    CaptureRequest.CONTROL_AE_MODE,
                    CaptureRequest.CONTROL_AE_MODE_ON
                )
            }

            val requestedWb =
                when (v244WhiteBalanceIndex) {
                    1 -> CaptureRequest.CONTROL_AWB_MODE_DAYLIGHT
                    2 -> CaptureRequest.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT
                    3 -> CaptureRequest.CONTROL_AWB_MODE_INCANDESCENT
                    4 -> CaptureRequest.CONTROL_AWB_MODE_FLUORESCENT
                    else -> CaptureRequest.CONTROL_AWB_MODE_AUTO
                }

            val availableWb =
                info.getCameraCharacteristic(
                    CameraCharacteristics.CONTROL_AWB_AVAILABLE_MODES
                ) ?: intArrayOf(CaptureRequest.CONTROL_AWB_MODE_AUTO)

            val finalWb =
                if (availableWb.contains(requestedWb)) {
                    requestedWb
                } else {
                    v244WhiteBalanceIndex = 0
                    CaptureRequest.CONTROL_AWB_MODE_AUTO
                }

            builder.setCaptureRequestOption(
                CaptureRequest.CONTROL_AWB_MODE,
                finalWb
            )

            // Let CameraX select continuous picture/video AF for its active template.
            // A forced continuous request also masks the AF trigger on a subject tap.
            if(v255FocusPullOn) {
                val current=Camera2CameraControl.from(cam.cameraControl).getCaptureRequestOptions()
                current.getCaptureRequestOption(CaptureRequest.LENS_FOCUS_DISTANCE)?.let {distance->
                    builder.setCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE,CaptureRequest.CONTROL_AF_MODE_OFF)
                    builder.setCaptureRequestOption(CaptureRequest.LENS_FOCUS_DISTANCE,distance)
                }
            }

            // Uganda mains power is 50 Hz.  Indoors, use the real 50 Hz
            // anti-banding mode when exposed; elsewhere leave the phone's
            // automatic anti-banding choice intact.
            val antiBandingModes =
                info.getCameraCharacteristic(
                    CameraCharacteristics.CONTROL_AE_AVAILABLE_ANTIBANDING_MODES
                ) ?: intArrayOf()

            val antiBanding =
                when {
                    sceneModes.getOrNull(sceneIndex) == "INDOOR" &&
                        antiBandingModes.contains(
                            CaptureRequest.CONTROL_AE_ANTIBANDING_MODE_50HZ
                        ) ->
                            CaptureRequest.CONTROL_AE_ANTIBANDING_MODE_50HZ

                    antiBandingModes.contains(
                        CaptureRequest.CONTROL_AE_ANTIBANDING_MODE_AUTO
                    ) ->
                        CaptureRequest.CONTROL_AE_ANTIBANDING_MODE_AUTO

                    else ->
                        null
                }

            if (antiBanding != null) {
                builder.setCaptureRequestOption(
                    CaptureRequest.CONTROL_AE_ANTIBANDING_MODE,
                    antiBanding
                )
            }

            appendMainRequest(builder)
            masterVideo.format?.applyStab(builder)
            val sensor=proSensor.takeIf {viewfinderControlsEnabled() && proSensorTouched}
            if(sensor?.mode=="Manual" || sensor?.metersIso==true) {
                fixedIso=sensor.iso.coerceAtMost(sensor.ceiling.takeIf{sensor.metersIso} ?: Int.MAX_VALUE)
                fixedTime=sensor.shutter(deliveredFps)
            } else if(sensor?.mode!=null) {fixedIso=null;fixedTime=null}
            exposureControl.profile(builder,deliveredFps,captureModes[captureModeIndex]=="PHOTO",fixedIso,fixedTime,
                sensor?.kelvin!=null || (sensor?.awb ?: finalWb)!=CaptureRequest.CONTROL_AWB_MODE_AUTO)
            if(proPhotosPending && (proSeries=="Exposure bracket"||bracket14)) proSensor.ev?.let {
                builder.setCaptureRequestOption(CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION,it)
            }
            val applied = Camera2CameraControl.from(cam.cameraControl).setCaptureRequestOptions(builder.build())
            if (viewfinderControlsEnabled() && proSensorTouched) {
                val ticket = ++proRequestNumber
                applied.addListener({
                    if (camera === cam && proRequestNumber == ticket) {
                        val accepted = runCatching { applied.get() }.isSuccess
                        proRequestStatus = if (accepted) "Request accepted" else "Camera declined request"
                        if (accepted && restoreImageProcessing && recording == null) {
                            v246ApplyCinemaImageEngine()
                            v247ApplyAdaptiveDetail(applyHighlightProtection = false)
                        }
                    }
                }, ContextCompat.getMainExecutor(this))
            }

            refreshHud()

            if (manualRequested && !v244ManualSensorSupported()) {
                "MANUAL SENSOR NOT SUPPORTED • AUTO KEPT"
            } else {
                v244CinemaStatusText()
            }
        } catch (_: Exception) {
            "CAMERA2 CONTROL UNAVAILABLE • AUTO KEPT"
        }
    }

    internal fun v244CycleShutterAngle(): String {
        if (recording != null) {
            return "STOP RECORDING BEFORE CHANGING SHUTTER"
        }

        if (!v244ManualSensorSupported()) {
            v244ShutterAngle = 0
            return "MANUAL SHUTTER NOT SUPPORTED • AUTO KEPT"
        }

        val values = intArrayOf(0, 45, 90, 144, 180, 270, 360)
        val current = values.indexOf(v244ShutterAngle).takeIf { it >= 0 } ?: 0
        v244ShutterAngle = values[(current + 1) % values.size]
        return v244ApplyCamera2Controls()
    }

    internal fun v244CycleIso(): String {
        if (recording != null) {
            return "STOP RECORDING BEFORE CHANGING ISO"
        }

        if (!v244ManualSensorSupported()) {
            v244Iso = 0
            return "MANUAL ISO NOT SUPPORTED • AUTO KEPT"
        }

        val supported = v244SupportedIsoValues()
        if (supported.isEmpty()) {
            v244Iso = 0
            return "ISO RANGE NOT EXPOSED • AUTO KEPT"
        }

        val values = listOf(0) + supported
        val current = values.indexOf(v244Iso).takeIf { it >= 0 } ?: 0
        v244Iso = values[(current + 1) % values.size]
        return v244ApplyCamera2Controls()
    }

    internal fun v244CycleWhiteBalance(): String {
        v271RememberSettingChange("WHITE BALANCE ${v254WhiteBalanceLabel()}")
        if (recording != null) {
            return "STOP RECORDING BEFORE CHANGING WHITE BALANCE"
        }

        v244WhiteBalanceIndex =
            (v244WhiteBalanceIndex + 1) % v244WhiteBalanceLabels.size

        return v244ApplyCamera2Controls()
    }

    internal fun v244ResetCinemaControls(): String {
        if (recording != null) {
            return "STOP RECORDING BEFORE RESETTING CAMERA CONTROL"
        }

        v244ShutterAngle = 0
        v244Iso = 0
        v244WhiteBalanceIndex = 0
        return v244ApplyCamera2Controls()
    }

    internal fun v245MasterQualityStatus(): String {
        val name = qualityModes.getOrNull(qualityIndex) ?: "MASTER UHD"

        return if (
            name == "MASTER UHD" ||
            name == "UHD 60" ||
            name == "MASTER HDR"
        ) {
            "MASTER QUALITY LOCK • $name"
        } else {
            "MASTER QUALITY WARNING • $name"
        }
    }

    internal fun v246ImageEngineLabel(): String {
        return if (v246ImageEngineEnabled) {
            if (v246HighlightProtectEnabled) {
                "IMAGE HQ+"
            } else {
                "IMAGE HQ"
            }
        } else {
            "IMAGE AUTO"
        }
    }

    internal fun v246ToggleImageEngine(): String {
        if (recording != null) {
            return "STOP RECORDING BEFORE CHANGING IMAGE ENGINE"
        }

        v246ImageEngineEnabled =
            !v246ImageEngineEnabled

        return if (v246ImageEngineEnabled) {
            v246ApplyCinemaImageEngine()
        } else {
            try {
                camera?.let { cam ->
                    v244ApplyCamera2Controls()
                    irisRevision++
                    irisTarget = null
                    irisError = null
                }

                v246LastImageEngineStatus =
                    "PHONE DEFAULT ISP"

                "CINEMA IMAGE ENGINE OFF • PHONE DEFAULT ISP"
            } catch (_: Exception) {
                "IMAGE ENGINE RESET UNAVAILABLE"
            }
        }
    }

    internal fun v246ToggleHighlightProtect(): String {
        if (recording != null) {
            return "STOP RECORDING BEFORE CHANGING HIGHLIGHT PROTECT"
        }

        v246HighlightProtectEnabled =
            !v246HighlightProtectEnabled

        return v246ApplyCinemaImageEngine()
    }

    internal fun v246TenBitHdrStatus(): String {
        val cam =
            camera
                ?: return "10-BIT / HDR • CAMERA NOT READY"

        return try {
            val capabilities =
                Recorder.getVideoCapabilities(
                    cam.cameraInfo
                )

            val ranges =
                capabilities.supportedDynamicRanges

            when {
                ranges.contains(
                    DynamicRange.HLG_10_BIT
                ) ->
                    "10-BIT HLG • SUPPORTED"

                ranges.any {
                    it.bitDepth == 10
                } ->
                    "10-BIT HDR • SUPPORTED"

                else ->
                    "10-BIT HDR • NOT EXPOSED"
            }
        } catch (_: Exception) {
            "10-BIT HDR • CAPABILITY UNKNOWN"
        }
    }

    internal fun v246ApplyCinemaImageEngine(): String {
        val cam =
            camera
                ?: return "IMAGE ENGINE • CAMERA NOT READY"

        if (recording != null) {
            return "IMAGE ENGINE LOCKED WHILE RECORDING"
        }

        if (!v246ImageEngineEnabled) {
            return "CINEMA IMAGE ENGINE OFF"
        }

        return try {
            val info =
                Camera2CameraInfo.from(
                    cam.cameraInfo
                )

            val builder =
                CaptureRequestOptions.Builder()

            val aberrationModes =
                info.getCameraCharacteristic(
                    CameraCharacteristics
                        .COLOR_CORRECTION_AVAILABLE_ABERRATION_MODES
                )
                    ?: intArrayOf()

            val hotPixelModes =
                info.getCameraCharacteristic(
                    CameraCharacteristics
                        .HOT_PIXEL_AVAILABLE_HOT_PIXEL_MODES
                )
                    ?: intArrayOf()

            val shadingModes =
                info.getCameraCharacteristic(
                    CameraCharacteristics
                        .SHADING_AVAILABLE_MODES
                )
                    ?: intArrayOf()

            val toneMapModes =
                info.getCameraCharacteristic(
                    CameraCharacteristics
                        .TONEMAP_AVAILABLE_TONE_MAP_MODES
                )
                    ?: intArrayOf()

            val colorCorrectionModes =
                v246AvailableColorCorrectionModes(info)

            val detail=exposureControl.detail
            var detailLabel=if(detail==null)"ISP" else detail.noiseLabel+" • "+detail.edgeLabel

            if (
                aberrationModes.contains(
                    CaptureRequest
                        .COLOR_CORRECTION_ABERRATION_MODE_HIGH_QUALITY
                )
            ) {
                builder.setCaptureRequestOption(
                    CaptureRequest
                        .COLOR_CORRECTION_ABERRATION_MODE,
                    CaptureRequest
                        .COLOR_CORRECTION_ABERRATION_MODE_HIGH_QUALITY
                )
            }

            if (
                hotPixelModes.contains(
                    CaptureRequest
                        .HOT_PIXEL_MODE_HIGH_QUALITY
                )
            ) {
                builder.setCaptureRequestOption(
                    CaptureRequest.HOT_PIXEL_MODE,
                    CaptureRequest
                        .HOT_PIXEL_MODE_HIGH_QUALITY
                )
            }

            if (
                shadingModes.contains(
                    CaptureRequest
                        .SHADING_MODE_HIGH_QUALITY
                )
            ) {
                builder.setCaptureRequestOption(
                    CaptureRequest.SHADING_MODE,
                    CaptureRequest
                        .SHADING_MODE_HIGH_QUALITY
                )
            }

            if (
                toneMapModes.contains(
                    CaptureRequest
                        .TONEMAP_MODE_HIGH_QUALITY
                )
            ) {
                builder.setCaptureRequestOption(
                    CaptureRequest.TONEMAP_MODE,
                    CaptureRequest
                        .TONEMAP_MODE_HIGH_QUALITY
                )
                detailLabel +=
                    " • TONE HQ"
            }

            if (
                colorCorrectionModes.contains(
                    CaptureRequest
                        .COLOR_CORRECTION_MODE_HIGH_QUALITY
                )
            ) {
                builder.setCaptureRequestOption(
                    CaptureRequest.COLOR_CORRECTION_MODE,
                    CaptureRequest
                        .COLOR_CORRECTION_MODE_HIGH_QUALITY
                )
                detailLabel +=
                    " • COLOR HQ"
            }

            // Processing and highlight warnings may never move the operator's EV.
            appendMainRequest(builder)
            exposureControl.overlay(builder)
            Camera2CameraControl
                .from(
                    cam.cameraControl
                )
                .addCaptureRequestOptions(
                    builder.build()
                )

            v246LastImageEngineStatus =
                detailLabel

            refreshHud()

            "CINEMA IMAGE ENGINE • $detailLabel • " +
                if (
                    v246HighlightProtectEnabled
                ) {
                    "HIGHLIGHT PROTECT"
                } else {
                    "NORMAL HIGHLIGHTS"
                }
        } catch (_: Exception) {
            v246LastImageEngineStatus =
                "PHONE ISP"

            "IMAGE ENGINE • PHONE ISP FALLBACK"
        }
    }

    private fun v246AvailableColorCorrectionModes(
        info: Camera2CameraInfo,
    ): IntArray {
        // COLOR_CORRECTION_AVAILABLE_MODES was added in API 36. Keep the
        // field reference in a separate guarded method so API 35 and older
        // phones honestly report no exposed mode instead of linking/crashing.
        return if (Build.VERSION.SDK_INT >= 36) {
            v246Api36ColorCorrectionModes(info)
        } else {
            intArrayOf()
        }
    }

    @android.annotation.TargetApi(36)
    private fun v246Api36ColorCorrectionModes(
        info: Camera2CameraInfo,
    ): IntArray =
        info.getCameraCharacteristic(
            CameraCharacteristics.COLOR_CORRECTION_AVAILABLE_MODES,
        ) ?: intArrayOf()

    internal fun v247DetailProfile(): String = v254Text("detail_profile", "AUTO")

    internal fun v247SetDetailProfile(profile: String): String {
        if (recording != null || exposureControl.filming) return "STOP RECORDING BEFORE CHANGING IMAGE DETAIL"
        if (!cameraPreviewStreaming || captureModes[captureModeIndex] == "PHOTO") {
            return "OPEN A LIVE VIDEO PREVIEW TO CHANGE IMAGE DETAIL"
        }
        require(profile in setOf("AUTO", "TEXTURE", "LOW LIGHT", "MOTION"))
        v254PutText("detail_profile", profile)
        exposureControl.detail?.choose(profile!="LOW LIGHT")
        v247AdaptiveDetailEnabled = true
        return v247ApplyAdaptiveDetail(applyHighlightProtection = false)
    }

    internal fun v247ActiveDetailSummary(): String = when {
        captureModes[captureModeIndex] == "PHOTO" -> "IMAGE DETAIL PROFILES APPLY TO VIDEO"
        !cameraPreviewStreaming -> "WAITING FOR PREVIEW"
        !v247AdaptiveDetailEnabled -> "PHONE ISP / BASE PROFILE"
        else -> v247LastDetailStatus
    }

    internal fun v247DetailLabel(): String {
        return if (v247AdaptiveDetailEnabled) {
            when {
                v247IsLowLightScene() ->
                    "DETAIL LOW-LIGHT"

                cameraShakeScore >= 0.35f ->
                    "DETAIL MOTION"

                else ->
                    "DETAIL TEXTURE"
            }
        } else {
            "DETAIL AUTO"
        }
    }

    private fun v247IsLowLightScene(): Boolean {
        val scene =
            sceneModes.getOrNull(sceneIndex)
                ?: ""

        val quality =
            qualityModes.getOrNull(qualityIndex)
                ?: ""

        return (
            scene == "NIGHT" ||
            scene == "INDOOR" ||
            quality == "LOW LIGHT"
        )
    }

    private fun v247MotionClass(): String {
        return when {
            cameraShakeScore < 0.12f ->
                "STEADY"

            cameraShakeScore < 0.35f ->
                "HANDHELD"

            else ->
                "MOTION"
        }
    }

    internal fun v247MotionShutterGuide(): String {
        val fps =
            requestedVideoFps()
                .takeIf { it > 0 }
                ?: 30

        val motion =
            v247MotionClass()

        val angle =
            if (
                motion == "MOTION"
            ) {
                90
            } else {
                180
            }

        val denominator =
            (
                fps.toFloat() *
                    360f /
                    angle.toFloat()
                )
                .roundToInt()
                .coerceAtLeast(1)

        return if (
            v244ManualSensorSupported()
        ) {
            "MOTION GUIDE • $motion • $angle° ≈ 1/$denominator • SET WITH SHUTTER ANGLE"
        } else {
            "MOTION GUIDE • $motion • AUTO SHUTTER • MANUAL SENSOR NOT EXPOSED"
        }
    }

    internal fun v247ToggleAdaptiveDetail(): String {
        if (
            recording != null
        ) {
            return "STOP RECORDING BEFORE CHANGING ADAPTIVE DETAIL"
        }

        v247AdaptiveDetailEnabled =
            !v247AdaptiveDetailEnabled

        return if (
            v247AdaptiveDetailEnabled
        ) {
            v247ApplyAdaptiveDetail()
        } else {
            "ADAPTIVE DETAIL OFF • PHONE ISP / V246 BASE"
        }
    }

    internal fun v247ApplyAdaptiveDetail(applyHighlightProtection: Boolean = true): String {
        val cam =
            camera
                ?: return "ADAPTIVE DETAIL • CAMERA NOT READY"

        if (
            recording != null
        ) {
            return "ADAPTIVE DETAIL LOCKED WHILE RECORDING"
        }

        if (
            !v247AdaptiveDetailEnabled
        ) {
            return "ADAPTIVE DETAIL OFF"
        }

        return try {
            val info =
                Camera2CameraInfo.from(
                    cam.cameraInfo
                )

            val builder =
                CaptureRequestOptions.Builder()

            val profile = v247DetailProfile()
            val lowLight = profile == "LOW LIGHT" || (profile == "AUTO" && v247IsLowLightScene())
            val motion = profile == "MOTION" || (profile == "AUTO" && cameraShakeScore >= 0.35f)

            val noiseLabel=exposureControl.detail?.noiseLabel ?: "NR device"
            val edgeLabel=exposureControl.detail?.edgeLabel ?: "Edge device"

            val aberrationModes =
                info.getCameraCharacteristic(
                    CameraCharacteristics
                        .COLOR_CORRECTION_AVAILABLE_ABERRATION_MODES
                )
                    ?: intArrayOf()

            if (
                aberrationModes.contains(
                    CaptureRequest
                        .COLOR_CORRECTION_ABERRATION_MODE_HIGH_QUALITY
                )
            ) {
                builder.setCaptureRequestOption(
                    CaptureRequest
                        .COLOR_CORRECTION_ABERRATION_MODE,
                    CaptureRequest
                        .COLOR_CORRECTION_ABERRATION_MODE_HIGH_QUALITY
                )
            }

            val shadingModes =
                info.getCameraCharacteristic(
                    CameraCharacteristics
                        .SHADING_AVAILABLE_MODES
                )
                    ?: intArrayOf()

            if (
                shadingModes.contains(
                    CaptureRequest
                        .SHADING_MODE_HIGH_QUALITY
                )
            ) {
                builder.setCaptureRequestOption(
                    CaptureRequest.SHADING_MODE,
                    CaptureRequest
                        .SHADING_MODE_HIGH_QUALITY
                )
            }

            // Processing and highlight warnings may never move the operator's EV.
            appendMainRequest(builder)
            exposureControl.overlay(builder)
            Camera2CameraControl
                .from(
                    cam.cameraControl
                )
                .addCaptureRequestOptions(
                    builder.build()
                )

            val modeLabel =
                when {
                    lowLight ->
                        "LOW-LIGHT TEXTURE"

                    motion ->
                        "MOTION DETAIL"

                    else ->
                        "DAYLIGHT TEXTURE"
                }

            v247LastDetailStatus =
                "$modeLabel • $noiseLabel • $edgeLabel"

            refreshHud()

            "ADAPTIVE DETAIL • $v247LastDetailStatus"
        } catch (_: Exception) {
            v247LastDetailStatus =
                "PHONE ISP FALLBACK"

            "ADAPTIVE DETAIL • PHONE ISP FALLBACK"
        }
    }

    internal fun v248ShutterTag(): String =
        if (v244ShutterAngle > 0) {
            "${v244ShutterAngle}°"
        } else {
            "AUTO"
        }

    internal fun v248IsoTag(): String =
        if (v244Iso > 0) {
            "ISO $v244Iso"
        } else {
            "AUTO"
        }

    internal fun v248WhiteBalanceTag(): String =
        v244WhiteBalanceLabels[
            v244WhiteBalanceIndex.coerceIn(
                0,
                v244WhiteBalanceLabels.lastIndex
            )
        ]

    internal fun v248ImageEngineTag(): String =
        if (v246ImageEngineEnabled) "ON" else "OFF"

    internal fun v248HighlightTag(): String =
        if (v246HighlightProtectEnabled) "ON" else "OFF"

    internal fun v248AdaptiveDetailTag(): String =
        if (v247AdaptiveDetailEnabled) "ON" else "OFF"

    internal fun v248HdrTag(): String {
        val status = v246TenBitHdrStatus().uppercase()
        return when {
            status.contains("SUPPORTED") && status.contains("10-BIT") -> "10-BIT"
            status.contains("NOT EXPOSED") -> "8-BIT"
            else -> "CHECK"
        }
    }

    internal fun v248MasterTag(): String {
        val quality = qualityModes.getOrNull(qualityIndex) ?: ""
        return if (
            quality == "MASTER UHD" ||
            quality == "UHD 60" ||
            quality == "MASTER HDR"
        ) {
            "LOCK"
        } else {
            "WARN"
        }
    }

    internal fun v248ReporterTagsTag(): String {
        return try {
            val snapshot = DevelopUgandaBrandMetadataStore.snapshot(this)
            if (snapshot.enabled.isEmpty()) {
                "OFF"
            } else {
                "ON ${snapshot.enabled.size}"
            }
        } catch (_: Exception) {
            "CHECK"
        }
    }

    internal fun v248OpenReporterTagSettings(): String {
        return try {
            startActivity(
                android.content.Intent(
                    this,
                    DevelopUgandaBrandMetadataActivity::class.java
                )
            )
            "OPENING TAG / METADATA SETTINGS"
        } catch (_: Exception) {
            "TAG SETTINGS UNAVAILABLE"
        }
    }

    internal fun v249TagStateCompact(): String {
        return try {
            val snapshot =
                DevelopUgandaBrandMetadataStore
                    .snapshot(this)

            if (
                snapshot.enabled.isEmpty()
            ) {
                "OFF"
            } else {
                "ON ${snapshot.enabled.size}"
            }
        } catch (_: Exception) {
            "CHECK"
        }
    }

    internal fun v249ToggleReporterTags(): String {
        if (
            recording != null
        ) {
            return "TAGS LOCKED WHILE RECORDING"
        }

        return try {
            val current =
                DevelopUgandaBrandMetadataStore
                    .snapshot(this)

            val prefs =
                duSharedPreferences(
                    "develop_uganda_v249_live_tags",
                    Context.MODE_PRIVATE
                )

            if (
                current.enabled.isNotEmpty()
            ) {
                prefs.edit()
                    .putStringSet(
                        "previous_tags",
                        current.enabled
                            .map {
                                it.key
                            }
                            .toSet()
                    )
                    .apply()

                DevelopUgandaBrandMetadataStore
                    .saveCustom(
                        context = this,
                        displayName =
                            current.displayName,
                        organization =
                            current.organization,
                        appCredit =
                            current.appCredit,
                        outputProfile =
                            current.outputProfile,
                        tags =
                            emptySet()
                    )

                refreshHud()

                "TAGS OFF • CLEAN MASTER • REC/TC MAY REMAIN"
            } else {
                val previous =
                    prefs.getStringSet(
                        "previous_tags",
                        emptySet()
                    )
                        ?: emptySet()

                val restored =
                    DevelopUgandaBrandMetadataStore
                        .Tag
                        .values()
                        .filter {
                            it.key in
                                previous
                        }
                        .toSet()
                        .ifEmpty {
                            setOf(
                                DevelopUgandaBrandMetadataStore.Tag.BRAND,
                                DevelopUgandaBrandMetadataStore.Tag.VERSION,
                                DevelopUgandaBrandMetadataStore.Tag.STORY,
                                DevelopUgandaBrandMetadataStore.Tag.DATE_TIME,
                                DevelopUgandaBrandMetadataStore.Tag.LOCATION,
                                DevelopUgandaBrandMetadataStore.Tag.CAMERA_MODE
                            )
                        }

                DevelopUgandaBrandMetadataStore
                    .saveCustom(
                        context = this,
                        displayName =
                            current.displayName,
                        organization =
                            current.organization,
                        appCredit =
                            current.appCredit,
                        outputProfile =
                            current.outputProfile,
                        tags =
                            restored
                    )

                refreshHud()

                "TAGS ON • ${restored.size}"
            }
        } catch (_: Exception) {
            "TAG CONTROL UNAVAILABLE"
        }
    }

    internal fun v249ExposureSnapshot(): FloatArray {
        val state =
            camera
                ?.cameraInfo
                ?.exposureState
                ?: return floatArrayOf(
                    -1f,
                    1f,
                    0f
                )

        if (
            !state.isExposureCompensationSupported
        ) {
            return floatArrayOf(
                0f,
                0f,
                0f
            )
        }

        val step =
            state.exposureCompensationStep
                .toFloat()
                .coerceAtLeast(
                    0.01f
                )

        return floatArrayOf(
            state.exposureCompensationRange.lower *
                step,
            state.exposureCompensationRange.upper *
                step,
            exposureControl.ev *
                step
        )
    }

    internal fun v249ExposureLabel(): String {
        val state =
            v249ExposureSnapshot()

        return String.format(
            java.util.Locale.US,
            "%+.1f",
            state[2]
        )
    }

    internal fun v249SetExposureEv(
        requestedEv: Float
    ) {
        val cam =
            camera
                ?: return

        val state =
            cam.cameraInfo
                .exposureState

        if (
            !state.isExposureCompensationSupported
        ) {
            return
        }

        val step =
            state.exposureCompensationStep
                .toFloat()
                .coerceAtLeast(
                    0.01f
                )

        val index =
            (
                requestedEv /
                    step
                )
                .roundToInt()
                .coerceIn(
                    state.exposureCompensationRange.lower,
                    state.exposureCompensationRange.upper
                )

        exposureControl.setEv(index)
    }

    private fun enforceImmersiveCameraWindow() {
        WindowCompat.setDecorFitsSystemWindows(
            window,
            false
        )

        WindowInsetsControllerCompat(
            window,
            window.decorView
        ).apply {
            hide(
                WindowInsetsCompat.Type.systemBars()
            )

            systemBarsBehavior =
                WindowInsetsControllerCompat
                    .BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    override fun onWindowFocusChanged(
        hasFocus: Boolean
    ) {
        super.onWindowFocusChanged(
            hasFocus
        )

        if (hasFocus) {
            enforceImmersiveCameraWindow()
        }
    }

    private var lastHeadArea53=0f
    private var lastHeadYaw53=0f
    private var headFocusOn = false
    private var headFocusCandidate: Int? = null
    private var headFocusSamples = 0
    private var headFocusLastSample = 0L
    private var headFocusLastRequest = 0L

    private fun headFocusActive(): Boolean =
        headFocusOn && useFront && v255SubjectTracking == "OFF"

    internal fun alignment54():String {
        val t=android.os.SystemClock.elapsedRealtime()
        return when{
            t-headFocusLastRequest<900L->"Focus requested"
            t-headFocusLastSample>1150L->"Align a visible head"
            headFocusSamples>=2->"Stable target"
            else->"Checking alignment"
        }
    }
    internal fun headFocusStatus(): String = when {
        !headFocusOn -> "OFF"
        !useFront -> "SWITCH TO FRONT CAMERA"
        !headFocusActive() -> "PAUSED BY SUBJECT TRACKING"
        !cameraPreviewStreaming -> "WAITING FOR PREVIEW"
        else -> "LOOK TOWARD CAMERA"
    }

    internal fun setHeadFocusEnabled(enabled: Boolean) {
        headFocusOn = enabled && currentCameraPage() == DevelopUgandaCameraPage.MAIN
        headFocusCandidate = null
        headFocusSamples = 0
    }

    private fun acceptFrontFacePose(id: Int?, x: Float, y: Float, area: Float, yaw: Float, pitch: Float) {
        if (!headFocusActive() || !cameraActivityResumed || !cameraPreviewStreaming ||
            cleanModeEnabled || focusLockActive || operatorLocked
        ) return
        val now = SystemClock.elapsedRealtime()
        val guard53=WorkflowSetup.prefs(this).getBoolean("head53",true)
        if (id == null || !isHeadFocusPose(x, y, area, yaw, pitch)) {
            if(!guard53 || now-headFocusLastSample>1100L || (id!=null && id!=headFocusCandidate))headFocusSamples=0
            return
        }
        val moving=guard53 && lastHeadArea53>0 && (kotlin.math.abs(yaw-lastHeadYaw53)>12f ||
            area/lastHeadArea53 !in .64f..1.56f)
        lastHeadArea53=area;lastHeadYaw53=yaw
        if (moving || headFocusCandidate != id || now - headFocusLastSample > 1900L) {
            headFocusCandidate = id
            headFocusSamples = 0
        }
        headFocusLastSample = now
        headFocusSamples += 1
        if (headFocusSamples >= 2 && now - headFocusLastRequest >= 2700L) {
            headFocusLastRequest = now
            tapToFocus(x * previewView.width, y * previewView.height)
        }
    }

    private var motionEventsView: DevelopUgandaMotionEventsView? = null

    private fun motionEventsEnabled() = motionSensitivity() != "OFF"

    internal fun motionSensitivity(): String = motionEventsView?.sensitivity ?: "OFF"
    internal fun motionPolarity(): String = motionEventsView?.polarity ?: "BOTH"
    internal fun setMotionSensitivity(value: String) { motionEventsView?.configure(nextSensitivity = value) }
    internal fun setMotionPolarity(value: String) { motionEventsView?.configure(nextPolarity = value) }

    internal fun motionEventsReading(): String = when {
        !motionEventsEnabled() -> "MOTION EVENTS OFF"
        cleanModeEnabled -> "MOTION EVENTS PAUSED IN CLEAN VIEW"
        !cameraPreviewStreaming -> "WAITING FOR LIVE PREVIEW"
        else -> motionEventsView?.readout().orEmpty()
    }

    private var lightScopeSample: DevelopUgandaV277LightingExposure.Snapshot? = null
    private var lightScopeLens: String? = null
    private var lightScopeCapturedAt = 0L

    internal fun lightScopeState(): LightScopeState {
        if (!cameraPreviewStreaming) return LightScopeState("Waiting for live preview")
        if (cleanModeEnabled) return LightScopeState("Sampling paused in Clean View")
        val lens = exposureLensKey()
        val sample = lightScopeSample
        val age = SystemClock.elapsedRealtime() - lightScopeCapturedAt
        if (lens == null || lens != lightScopeLens || sample == null ||
            sample.histogram.size != LightScopeHistogram.BIN_COUNT || age !in 0L..2200L
        ) return LightScopeState("Waiting for a fresh preview sample", lens = lens)
        return LightScopeState("Live preview", lens, sample)
    }

    internal fun lightScopeReading(): String {
        if (!cameraPreviewStreaming) return "WAITING FOR LIVE PREVIEW"
        if (!DevelopUgandaV277LightingExposure.bool(this, "lighting_coach", true)) {
            return "ENABLE LIGHTING COACH TO SAMPLE THE PREVIEW"
        }
        if (cleanModeEnabled) return "PREVIEW SAMPLING PAUSED IN CLEAN VIEW"
        val sample = lightScopeSample?.takeIf { it.meanLuma >= 0 && it.isFresh() }
            ?: return "WAITING FOR LIGHT SAMPLE"
        return buildString {
            append("PREVIEW LUMA  ${sample.meanLuma} / 255")
            if (sample.centerLuma >= 0) append("   CENTER  ${sample.centerLuma} / 255")
            append("\nNEAR BLACK  ${sample.shadowPct}%    NEAR WHITE  ${sample.highlightPct}%")
            if (sample.flickerRisk) append("\nPOSSIBLE FLICKER")
        }
    }

    @Volatile private var nightPreviewChoice = "OFF"
    @Volatile private var lastNightAdaptiveCheck = 0L
    private var nightPreviewModeApplied = "OFF"
    private var nightComparingOriginal = false
    private var nightAdaptiveLevel = "OFF"

    internal fun nightPreviewMode(): String =
        if (Build.VERSION.SDK_INT < 33) "UNAVAILABLE" else nightPreviewChoice

    internal fun nightPreviewStrength(): String = nightPreviewModeApplied

    internal fun nightPreviewComparing(): Boolean = nightComparingOriginal

    internal fun compareNightPreview(enabled: Boolean) {
        if (!::previewView.isInitialized || Build.VERSION.SDK_INT < 33 || enabled == nightComparingOriginal) return
        if (enabled && nightPreviewChoice == "OFF") return
        val restore = if (nightPreviewChoice == "ADAPTIVE") nightAdaptiveLevel else nightPreviewChoice
        if (applyNightPreview(if (enabled) "OFF" else restore)) nightComparingOriginal = enabled
    }

    internal fun setNightPreviewMode(mode: String) {
        if (Build.VERSION.SDK_INT < 33 || !::previewView.isInitialized || mode !in NightViewPolicy.modes) return
        val effective = if (mode == "ADAPTIVE") {
            NightViewPolicy.adaptive(nightAdaptiveLevel, ambientLux, freshIrisFrame()?.iso)
        } else mode
        if (applyNightPreview(effective)) {
            nightPreviewChoice = mode
            nightComparingOriginal = false
            if (mode == "ADAPTIVE") nightAdaptiveLevel = effective
            v254PutText("night_preview", mode)
        } else {
            toast("NIGHT VIEW UNAVAILABLE ON THIS DEVICE")
        }
    }

    private fun refreshAdaptiveNightPreview(received: Long) {
        if (nightPreviewChoice != "ADAPTIVE" || received - lastNightAdaptiveCheck < 500) return
        lastNightAdaptiveCheck = received
        runOnUiThread {
            if (nightPreviewChoice != "ADAPTIVE" || !cameraPreviewStreaming || !cameraActivityResumed || isDestroyed) return@runOnUiThread
            val frame = freshIrisFrame()?.takeIf { it.received >= proBindAt } ?: return@runOnUiThread
            val desired = NightViewPolicy.adaptive(nightAdaptiveLevel, ambientLux, frame.iso)
            if (desired == nightAdaptiveLevel) return@runOnUiThread
            if (nightComparingOriginal || applyNightPreview(desired)) nightAdaptiveLevel = desired
        }
    }

    private fun applyNightPreview(mode: String): Boolean {
        if (Build.VERSION.SDK_INT < 33) return false
        return runCatching {
            if (nightPreviewModeApplied != mode) previewView.setRenderEffect(DevelopUgandaNightPreview.create(mode))
            nightPreviewModeApplied = mode
        }.isSuccess
    }

    private fun buildUi() {
        root = FrameLayout(this).apply {
            setBackgroundColor(DevelopUgandaFivemods8Theme.surface)
        }

        previewView = PreviewView(this).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE

            // V217: full-frame operator camera.
            // The camera image fills the phone behind all controls.
            // Gallery output remains the authoritative CameraX recording.
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }

        root.addView(
            previewView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        root.addView(FieldOverlay9732(this,currentCameraPage()),FrameLayout.LayoutParams(-1,-1))

        applyFinderShade19()
        if (isTikTokCam()) updateFlowerPreview()
        if (currentCameraPage() == DevelopUgandaCameraPage.MAIN) {
            nightPreviewModeApplied = "OFF"
            nightComparingOriginal = false
            val savedNightView = v254Text("night_preview", "OFF")
            val previewLevel = if (savedNightView == "ADAPTIVE") "SOFT" else savedNightView
            if (savedNightView in NightViewPolicy.modes && applyNightPreview(previewLevel)) {
                nightPreviewChoice = savedNightView
                nightAdaptiveLevel = if (savedNightView == "ADAPTIVE") previewLevel else "OFF"
            }
            motionEventsView = DevelopUgandaMotionEventsView(this).also {
                root.addView(it, FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                ))
            }
        }
        v261ApplyAnamorphicPreview()

        previewModeToneView =
            View(this).apply {
                isClickable =
                    false

                isFocusable =
                    false

                setBackgroundColor(
                    DevelopUgandaFivemods8Theme.transparent
                )
            }

        root.addView(
            previewModeToneView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        shotAssistView =
            DevelopUgandaShotAssistView(
                this
            ).apply {
                bindFraming(currentCameraPage(),previewView,this@DevelopUgandaCameraActivity)
                setAssistMode(
                    shotAssistModeIndex
                )

                isClickable =
                    false

                isFocusable =
                    false
            }

        root.addView(
            shotAssistView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        v255MonitorView =
            DevelopUgandaV255ProMonitorView(
                this
            ).apply {
                tag = "studio_exposure_monitor"
                exposureInStatusStrip = mainControlsEnabled()
                setWaveformEnabled(v255WaveformOn)
                setFalseColorEnabled(v255FalseColorOn)
                setFalseColorStrength(v255FalseColorStrengthState / 100f)
                setRgbParadeEnabled(v261RgbParadeOn)
                setVectorscopeEnabled(v261VectorscopeOn)
                setSkinToneReferenceEnabled(v261SkinToneReferenceOn)
                setHighlightShadowAssistEnabled(v261HighlightShadowAssistOn)
                setFrameGuidesEnabled(v261FrameGuidesOn)
                setFrameGuideAspect(v261FrameGuideAspectState)
                setDirectorHudMode(v261DirectorHudModeState)
                isClickable = false
                isFocusable = false
            }

        root.addView(
            v255MonitorView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )


        if (isInterviewCamera()) {
            interviewObservationEngine =
                DevelopUgandaInterviewObservationEngine(
                    context = this,
                    onSnapshot = { snapshot ->
                        runOnUiThread {
                            interviewHudView?.setSnapshot(snapshot)
                        }
                    },
                    onSidecarSaved = { destination ->
                        runOnUiThread {
                            toast(destination)
                        }
                    }
                ).also { engine ->
                    engine.setAnalysisEnabled(interviewAnalysisEnabled)
                    engine.setBurnInEnabled(interviewBurnInEnabled)
                    engine.setRequireExplicitSubjectSelection(interviewTwoShotEnabled)
                }
            interviewAnnotatedExporter =
                DevelopUgandaInterviewAnnotatedExporter(this) { message ->
                    runOnUiThread { toast(message) }
                }
        }

        directorOverlayView =
            DevelopUgandaDirectorOverlayView(
                this,
                interviewObservationsEnabled = isInterviewCamera(),
                compactSubjectGuide = currentCameraPage() == DevelopUgandaCameraPage.MAIN,
            ).apply {
                tag = "gi6_optional_camera_director"
                setDirectorEnabled(
                    isInterviewCamera() || headFocusActive() || directorEnabled || v251FaceExposurePriority || v259SmartExposureAssistOn || v255SubjectTracking != "OFF"
                )
                visibility = if (directorEnabled || v255SubjectTracking != "OFF") View.VISIBLE else View.GONE

                setTrackingMode(
                    if (isInterviewCamera()) {
                        if (interviewTwoShotEnabled) "OFF" else "PRIMARY FACE"
                    } else {
                        v255SubjectTracking
                    }
                )

                setDetectionBoxesEnabled(
                    isInterviewCamera() && DevelopUgandaParts9And10Settings.enabled(
                        this@DevelopUgandaCameraActivity,
                        currentCameraPage(),
                        DevelopUgandaParts9And10Settings.DETECTION_BOXES,
                        true,
                    ),
                )
                setDetectionLegendEnabled(
                    isInterviewCamera() && DevelopUgandaParts9And10Settings.enabled(
                        this@DevelopUgandaCameraActivity,
                        currentCameraPage(),
                        DevelopUgandaParts9And10Settings.DETECTION_LEGEND,
                        false,
                    ),
                )

                if (currentCameraPage() == DevelopUgandaCameraPage.MAIN) {
                    setCompactSubjectLostListener { updateSubjectZoom(null, null, null) }
                }
                if (currentCameraPage() == DevelopUgandaCameraPage.MAIN) {
                    onFrontFacePose = this@DevelopUgandaCameraActivity::acceptFrontFacePose
                }
                setPrimaryFaceListener { x, y, area ->
                    if (!cameraActivityResumed || !cameraPreviewStreaming) return@setPrimaryFaceListener
                    val now32=SystemClock.elapsedRealtime()
                    val last32=faceSample32
                    if(last32==null || now32-last32.third>=120){
                        if(last32!=null && now32-last32.third<=700 && kotlin.math.hypot(x-last32.first,y-last32.second)>.07f)
                            movingFace32=now32+2800
                        faceSample32=Triple(x,y,now32)
                    }
                    if (currentCameraPage() == DevelopUgandaCameraPage.MAIN) {
                        updateSubjectZoom(x, y, area)
                    }
                    if (isInterviewCamera()) {
                        interviewMeterFace(x, y)
                        return@setPrimaryFaceListener
                    }
                    if (objectTrackingActive()) {
                        v255ApplyTrackedFaceMetering(x, y, area)
                        return@setPrimaryFaceListener
                    }
                    v277PrimaryFaceX = x
                    v277PrimaryFaceY = y
                    v277PrimaryFaceArea = area
                    v277LastFaceSeenMs = SystemClock.elapsedRealtime()
                    if (v255SubjectTracking != "OFF") {
                        v255ApplyTrackedFaceMetering(x, y, area)
                    } else {
                        v251ApplyPrimaryFaceMetering(x, y, area)
                    }
                }

                if (isInterviewCamera()) {
                    interviewSwitchListener = { interviewMeterAt = 0L; interviewObservationEngine?.armTappedSubjectSelection(); interviewSwitchFocus() }
                    setInterviewObservationListener { observation ->
                        interviewObservationEngine?.observe(observation)
                    }
                    isClickable = true
                    isFocusable = true
                    setOnTouchListener { view, event ->
                        if (event.actionMasked == MotionEvent.ACTION_UP) {
                            if (dismissDetectionLegendIfHit(event.x, event.y)) {
                                DevelopUgandaParts9And10Settings.setEnabled(
                                    this@DevelopUgandaCameraActivity,
                                    currentCameraPage(),
                                    DevelopUgandaParts9And10Settings.DETECTION_LEGEND,
                                    false,
                                )
                                toast("Detection band legend hidden")
                                return@setOnTouchListener true
                            }
                            val normalizedX =
                                (event.x / view.width.toFloat()).coerceIn(0f, 1f)
                            val normalizedY =
                                (event.y / view.height.toFloat()).coerceIn(0f, 1f)
                            val picked = readings27?.pick(normalizedX, normalizedY) == true
                            if (!tapInterviewFace(normalizedX, normalizedY) && !picked) toast("Tap inside a visible face")
                            else if(picked) toast("Guest locked")
                        }
                        true
                    }
                } else {
                    isClickable = false
                    isFocusable = false
                }
            }

        root.addView(
            directorOverlayView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        if (isInterviewCamera()) {
            interviewHudView =
                DevelopUgandaInterviewHudView(this).apply {
                    fit57(directorOverlayView)
                    detailedPreview = interviewCameraPrefs().getBoolean("detailed_preview", false)
                    speaker = interviewCameraPrefs().getString("speaker_name", "").orEmpty()
                    isClickable = false
                    isFocusable = false
                    setAnalysisEnabled(interviewAnalysisEnabled)
                    setBurnInEnabled(interviewBurnInEnabled)
                    setTwoShotEnabled(interviewTwoShotEnabled)
                }
            root.addView(
                interviewHudView,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            )
            readings27 = InterviewLive27(this,previewView,
                {cameraActivityResumed && cameraPreviewStreaming && !cleanModeEnabled},
                {useFront},requireNotNull(interviewHudView),
                {on ->
                    interviewAnalysisEnabled=on
                    interviewObservationEngine?.setAnalysisEnabled(on)
                    interviewHudView?.setAnalysisEnabled(on)
                    saveInterviewCameraPreferences()
                },
                {v255RecordedDurationNs/1_000_000L}, {interviewTwoShotEnabled}).also{live->
                live.tag="interview27_layer"
                root.addView(live, FrameLayout.LayoutParams(-1,-1))
            }
        }


        focusReticleView =
            TextView(this).apply {
                text =
                    "AF"

                textSize =
                    8.5f

                setTextColor(
                    DevelopUgandaFivemods8Theme.content
                )

                gravity =
                    Gravity.CENTER

                typeface =
                    Typeface.DEFAULT_BOLD

                visibility =
                    View.GONE

                background =
                    GradientDrawable().apply {
                        shape =
                            GradientDrawable.RECTANGLE

                        cornerRadius =
                            dp(12).toFloat()

                        setColor(
                            DevelopUgandaFivemods8Theme.surfaceScrim(38)
                        )

                        setStroke(
                            dp(2),
                            DevelopUgandaFivemods8Theme.accent
                        )
                    }
            }

        root.addView(
            focusReticleView,
            FrameLayout.LayoutParams(
                dp(76),
                dp(76)
            )
        )

        horizonGuardView =
            DevelopUgandaArtificialHorizonView(this).apply {
                tag = "gi4_artificial_horizon"
                isClickable = false
                isFocusable = false
                visibility =
                    View.GONE
            }

        root.addView(
            horizonGuardView,
            FrameLayout.LayoutParams(
                dp(300),
                dp(64),
                Gravity.CENTER
            )
        )

        motionGuardView =
            TextView(this).apply {
                tag = "gi3_motion_warning"
                text =
                    "STEADYSHOT • --"

                textSize =
                    8.0f

                gravity =
                    Gravity.CENTER

                typeface =
                    Typeface.MONOSPACE

                setTextColor(
                    DevelopUgandaFivemods8Theme.contentDim
                )

                setPadding(
                    dp(9),
                    dp(4),
                    dp(9),
                    dp(4)
                )

                background =
                    GradientDrawable().apply {
                        shape =
                            GradientDrawable.RECTANGLE

                        cornerRadius =
                            dp(14).toFloat()

                        setColor(
                            DevelopUgandaFivemods8Theme.surfaceScrim(66)
                        )

                        setStroke(
                            dp(1),
                            DevelopUgandaFivemods8Theme.outlineScrim(96)
                        )
                    }
            }

        val motionParams =
            FrameLayout.LayoutParams(
                dp(170),
                dp(30),
                Gravity.CENTER
            ).apply {
                topMargin =
                    dp(54)
            }

        root.addView(
            motionGuardView,
            motionParams
        )

        lightAdvisorView =
            TextView(this).apply {
                tag = "gi3_light_warning"
                text =
                    "LIGHT • SENSOR --"

                textSize =
                    7.8f

                gravity =
                    Gravity.CENTER

                typeface =
                    Typeface.MONOSPACE

                setTextColor(
                    DevelopUgandaFivemods8Theme.contentDim
                )

                setPadding(
                    dp(9),
                    dp(4),
                    dp(9),
                    dp(4)
                )

                background =
                    GradientDrawable().apply {
                        shape =
                            GradientDrawable.RECTANGLE

                        cornerRadius =
                            dp(14).toFloat()

                        setColor(
                            DevelopUgandaFivemods8Theme.surfaceScrim(66)
                        )

                        setStroke(
                            dp(1),
                            DevelopUgandaFivemods8Theme.outlineScrim(96)
                        )
                    }
            }

        val lightParams =
            FrameLayout.LayoutParams(
                dp(220),
                dp(30),
                Gravity.CENTER
            ).apply {
                topMargin =
                    dp(92)
            }

        root.addView(
            lightAdvisorView,
            lightParams
        )

        audioGuardView =
            TextView(this).apply {
                tag = "gi3_audio_warning"
                text =
                    "AUDIO • MIC READY"

                textSize =
                    7.8f

                gravity =
                    Gravity.CENTER

                typeface =
                    Typeface.MONOSPACE

                setTextColor(
                    DevelopUgandaFivemods8Theme.contentDim
                )

                setPadding(
                    dp(9),
                    dp(4),
                    dp(9),
                    dp(4)
                )

                background =
                    GradientDrawable().apply {
                        shape =
                            GradientDrawable.RECTANGLE

                        cornerRadius =
                            dp(14).toFloat()

                        setColor(
                            DevelopUgandaFivemods8Theme.surfaceScrim(66)
                        )

                        setStroke(
                            dp(1),
                            DevelopUgandaFivemods8Theme.outlineScrim(96)
                        )
                    }
            }

        val audioGuardParams =
            FrameLayout.LayoutParams(
                dp(220),
                dp(30),
                Gravity.CENTER
            ).apply {
                topMargin =
                    dp(130)
            }

        root.addView(
            audioGuardView,
            audioGuardParams
        )

        thermalGuardView =
            TextView(this).apply {
                tag = "gi3_thermal_warning"
                text =
                    "THERMAL • NORMAL"

                textSize =
                    7.8f

                gravity =
                    Gravity.CENTER

                typeface =
                    Typeface.MONOSPACE

                setTextColor(
                    DevelopUgandaFivemods8Theme.contentDim
                )

                setPadding(
                    dp(9),
                    dp(4),
                    dp(9),
                    dp(4)
                )

                background =
                    GradientDrawable().apply {
                        shape =
                            GradientDrawable.RECTANGLE

                        cornerRadius =
                            dp(14).toFloat()

                        setColor(
                            DevelopUgandaFivemods8Theme.surfaceScrim(66)
                        )

                        setStroke(
                            dp(1),
                            DevelopUgandaFivemods8Theme.outlineScrim(96)
                        )
                    }
            }

        val thermalGuardParams =
            FrameLayout.LayoutParams(
                dp(220),
                dp(30),
                Gravity.CENTER
            ).apply {
                topMargin =
                    dp(168)
            }

        root.addView(
            thermalGuardView,
            thermalGuardParams
        )

        // V187 PREVIEW HUD:
        // CameraX output graphics are no longer used for the PREVIEW target.
        // This panel is drawn in phone-screen coordinates, so develop.uganda
        // and every narration line remain inside the visible camera screen.
        previewNarrationPanel =
            LinearLayout(this).apply {
                orientation =
                    LinearLayout.VERTICAL

                setPadding(
                    dp(12),
                    dp(7),
                    dp(12),
                    dp(7)
                )

                background =
                    ColorDrawable(
                        DevelopUgandaFivemods8Theme.transparent
                    )
            }

        val previewBrandRow =
            LinearLayout(this).apply {
                orientation =
                    LinearLayout.HORIZONTAL

                gravity =
                    Gravity.CENTER_VERTICAL
            }

        previewBrandView =
            hud(
                DevelopUgandaBrandMetadataStore.previewTitle(
                    this,
                    "V259 PRO CAM"
                ),
                13.8f,
                DevelopUgandaFivemods8Theme.accent,
                bold = true
            )

        previewTagView =
            hud(
                "FIELD REPORT",
                7.1f,
                DevelopUgandaFivemods8Theme.content,
                bold = true
            ).apply {
                setPadding(
                    dp(7),
                    0,
                    0,
                    0
                )
            }

        previewBrandRow.addView(
            previewBrandView
        )

        previewBrandRow.addView(
            previewTagView
        )

        previewNarrationPanel.addView(
            previewBrandRow
        )

        cameraExperienceBannerView =
            hud(
                cameraExperienceDisplayName(),
                7.5f,
                cameraExperienceAccentColor(),
                bold = true
            ).apply {
                maxLines = 2
                setPadding(
                    dp(7),
                    dp(2),
                    dp(7),
                    dp(2)
                )
                background =
                    GradientDrawable().apply {
                        shape =
                            GradientDrawable.RECTANGLE
                        cornerRadius =
                            dp(9).toFloat()
                        setColor(
                            DevelopUgandaFivemods8Theme.surfaceScrim(82)
                        )
                        setStroke(
                            dp(1),
                            cameraExperienceAccentColor()
                        )
                    }
            }

        previewNarrationPanel.addView(
            cameraExperienceBannerView,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(27)
            )
        )

        autoViewDescriptionView =
            hud(
                "AUTO VIEW • analysing scene",
                7.2f,
                DevelopUgandaFivemods8Theme.accent,
                bold = true
            ).apply {
                maxLines = 1
                isSingleLine = true
            }

        previewNarrationPanel.addView(
            autoViewDescriptionView,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(24)
            )
        )

        shotQualityGuardView =
            hud(
                "SHOT GUARD • READY",
                7.0f,
                DevelopUgandaFivemods8Theme.contentDim,
                bold = true
            ).apply {
                maxLines =
                    2
            }

        previewNarrationPanel.addView(
            shotQualityGuardView,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(30)
            )
        )


        previewIdentityView =
            hud(
                "",
                6.1f,
                DevelopUgandaFivemods8Theme.content,
                bold = true
            )

        previewClockView =
            hud(
                "",
                6.0f,
                DevelopUgandaFivemods8Theme.record,
                bold = true
            )

        previewModeView =
            hud(
                "",
                5.8f,
                DevelopUgandaFivemods8Theme.accent,
                bold = true
            )

        previewPlaceView =
            hud(
                "",
                5.8f,
                DevelopUgandaFivemods8Theme.content
           ,
                bold = true
            )

        previewGpsView =
            hud(
                "",
                5.6f,
                DevelopUgandaFivemods8Theme.accent
           ,
                bold = true
            )

        previewNavView =
            hud(
                "",
                5.6f,
                DevelopUgandaFivemods8Theme.accent
           ,
                bold = true
            )

        previewSystemView =
            hud(
                "",
                5.4f,
                DevelopUgandaFivemods8Theme.accent
           ,
                bold = true
            )

        previewHealthView =
            hud(
                "",
                5.7f,
                DevelopUgandaFivemods8Theme.accent,
                bold = true
            )

        listOf(
            previewIdentityView,
            previewClockView,
            previewModeView,
            previewPlaceView,
            previewGpsView,
            previewNavView,
            previewSystemView,
            previewHealthView
        ).forEach {
            it.maxLines = 1
            it.isSingleLine = true

            previewNarrationPanel.addView(
                it,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    dp(16)
                )
            )
        }

        val previewHudParams =
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity =
                    Gravity.TOP

                // Keep the operator HUD below Android status icons/time.
                topMargin =
                    dp(44)

                leftMargin =
                    dp(10)

                rightMargin =
                    dp(10)
            }

        // FIVEMODS 12 owns the screen status inventory. The legacy narration
        // panel duplicated MODE, FORMAT, TC, BAT, FREE and AUDIO over the
        // preview, so it is deliberately not attached. Its backing values stay
        // alive for the established BRAND overlay/metadata path.
        previewNarrationPanel.layoutParams = previewHudParams

        applyAdaptiveReportPreviewTypography()

        guidesView = GuidesView(this).apply {
            tag = "gi4_primary_guides"
            visibility = if (previewGuidesEnabled) View.VISIBLE else View.GONE
            contentDescription = "Optional screen-only framing guides"
        }

        root.addView(
            guidesView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        // Internal state views. The visible HUD is rendered by OverlayEffect so
        // preview and saved video share the same telemetry layout.
        brandView = hud(
            "develop.uganda",
            10f,
            DevelopUgandaFivemods8Theme.accent,
            bold = true
        )
        statusView = hud(
            "STBY",
            8f,
            DevelopUgandaFivemods8Theme.record,
            bold = true
        )
        timecodeView = hud(
            "TC 00:00:00",
            7f,
            DevelopUgandaFivemods8Theme.content
        )
        formatView = hud(
            "SOCIAL FHD • DEVICE FPS",
            7f,
            DevelopUgandaFivemods8Theme.accent
        )
        locationView = hud(
            "GPS acquiring…",
            6f,
            DevelopUgandaFivemods8Theme.accent
        )
        weatherView = hud(
            "WX --",
            6f,
            DevelopUgandaFivemods8Theme.accent
        )
        systemView = hud(
            "MIC READY • NET -- • BAT -- • FREE --",
            6f,
            DevelopUgandaFivemods8Theme.accent
        )

        // CAMERA INSTRUMENT DECK: one aligned edge console. Optional controls
        // live in Settings instead of floating independently over the frame.
        bottomDeck = LinearLayout(this).apply {
            tag = "v237_camera_deck"
            orientation = LinearLayout.VERTICAL
            setPadding(
                dp(8),
                dp(4),
                dp(8),
                dp(6)
            )
            setBackgroundColor(DevelopUgandaFivemods8Theme.transparent)
        }

        modeRow = row().apply {
            tag = "v237_camera_mode_row"
            gravity = Gravity.CENTER
        }

        sceneButton = deckButton(
            "SCENE ▾\n${sceneModes[sceneIndex]}",
            DevelopUgandaFivemods8Theme.accent
        )
        lookButton = deckButton(
            "LOOK ▾\n${lookModes[lookIndex]}",
            DevelopUgandaFivemods8Theme.accent
        )
        qualityButton = deckButton(
            "FORMAT ▾\n${qualityDeckLabel()}",
            DevelopUgandaFivemods8Theme.content
        )
        captureModeButton = deckButton(
            "CAPTURE ▾\n${captureModes[captureModeIndex]}",
            DevelopUgandaFivemods8Theme.accent
        )
        colorButton = deckButton(
            "COLOR ▾\n${v229ColorDeckLabel()}",
            DevelopUgandaFivemods8Theme.accent
        )

        sceneButton.tag = "v237_scene_button"
        lookButton.tag = "v237_look_button"
        qualityButton.tag = "v237_quality_button"
        captureModeButton.tag = "v237_capture_button"
        colorButton.tag = "v237_color_button"

        listOf(
            sceneButton,
            lookButton,
            qualityButton,
            captureModeButton,
            colorButton
        ).forEachIndexed { index, button ->
            modeRow.addView(
                button,
                LinearLayout.LayoutParams(
                    0,
                    dp(40),
                    1f
                ).apply {
                    if (index > 0) {
                        marginStart =
                            dp(5)
                    }
                }
            )
            if (false) {
                modeRow.addView(
                    space(dp(1)),
                    wrap(1, 1)
                )
            }
        }
        modeRow.visibility = View.GONE
        bottomDeck.addView(modeRow)

        identityRow = row().apply {
            tag = "v237_camera_identity_row"
            gravity = Gravity.CENTER
        }
        identityButton = deckButton(
            identityButtonText(),
            DevelopUgandaFivemods8Theme.accent
        )
        identityRow.addView(
            identityButton,
            LinearLayout.LayoutParams(
                0,
                dp(38),
                1f
            )
        )
        // V256 CLEAN CAM: do not attach the legacy full-width REPORT ID / CITIZEN row.
        // Reporter identity still exists in metadata, reporter settings and compact HUD.
        identityRow.visibility = View.GONE
        // V257 PRO CAM: identity remains available to the reporting system,
        // but the large bottom REPORT ID / CITIZEN pill no longer occupies
        // shooting space. The compact HUD report identity remains visible.
        identityRow.visibility = View.GONE

        // V185: FIELD REPORT camera has its own role-specific view and
        // settings controls. These are deliberately separate from LIVE STUDIO.
        reportToolsRow = row().apply {
            tag = "v237_camera_tools_row"
            gravity = Gravity.CENTER
        }

        viewModeButton = deckButton(
            "VIEW\nFULL SCREEN",
            DevelopUgandaFivemods8Theme.accent
        )

        settingsButton = deckButton(
            "SETTINGS • CAMERA",
            DevelopUgandaFivemods8Theme.accent
        ).apply { tag = "gi5_camera_settings" }

        guidesButton = deckButton(
            "GUIDES ▾\nON",
            DevelopUgandaFivemods8Theme.accent
        )

        resetButton = deckButton(
            "RESET\nCAM",
            DevelopUgandaFivemods8Theme.accent
        )

        reportToolsRow.addView(
            settingsButton,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(44),
            ),
        )
        reportToolsRow.visibility = View.GONE

        bottomDeck.addView(reportToolsRow)

        // V188: compact operator controls for the FIELD REPORT role.
        reportAdvancedRow =
            row().apply {
                tag = "v237_camera_advanced_row"
                gravity =
                    Gravity.CENTER
            }

        autoUiButton =
            deckButton(
                "AUTO UI ▾\nON",
                DevelopUgandaFivemods8Theme.accent
            ).apply {
                isSelected = true
            }

        lockButton =
            deckButton(
                "LOCK ▾\nOFF",
                DevelopUgandaFivemods8Theme.accent
            )

        integrityButton =
            deckButton(
                "VERIFY ▾\nSHA-256",
                DevelopUgandaFivemods8Theme.accent
            ).apply {
                isSelected = true
            }

        capabilitiesButton =
            deckButton(
                "CAMERA\nCAPS",
                DevelopUgandaFivemods8Theme.content
            )

        cleanModeButton =
            deckButton(
                "CLEAN ▾\nOFF",
                DevelopUgandaFivemods8Theme.accent
            )

        assistButton =
            deckButton(
                "ASSIST ▾\n${shotAssistModeLabels[shotAssistModeIndex]}",
                DevelopUgandaFivemods8Theme.accent
            )


        listOf(
            autoUiButton,
            lockButton,
            cleanModeButton,
            assistButton
        ).forEachIndexed { index, button ->
            reportAdvancedRow.addView(
                button,
                LinearLayout.LayoutParams(
                    0,
                    dp(34),
                    1f
                ).apply {
                    if (index > 0) {
                        marginStart =
                            dp(7)
                    }
                }
            )
        }

        bottomDeck.addView(
            reportAdvancedRow
        )

        reportDisplayRow =
            row().apply {
                tag = "v237_camera_display_row"
                gravity =
                    Gravity.CENTER

                setPadding(
                    0,
                    dp(4),
                    0,
                    0
                )
            }

        hudSizeButton =
            deckButton(
                "HUD SIZE ▾\n${reportHudLabels[reportHudSizeIndex]}",
                DevelopUgandaFivemods8Theme.accent
            ).apply {
                isSelected =
                    true
            }

        listOf(
            integrityButton,
            capabilitiesButton,
            hudSizeButton
        ).forEachIndexed { index, button ->
            reportDisplayRow.addView(
                button,
                LinearLayout.LayoutParams(
                    0,
                    dp(34),
                    1f
                ).apply {
                    if (index > 0) {
                        marginStart =
                            dp(7)
                    }
                }
            )
        }

        bottomDeck.addView(
            reportDisplayRow
        )

        reportOutputRow =
            row().apply {
                tag = "v237_camera_output_row"
                gravity =
                    Gravity.CENTER

                setPadding(
                    0,
                    dp(4),
                    0,
                    0
                )
            }

        hudContrastButton =
            deckButton(
                "HUD CONTRAST ▾\n${reportHudContrastLabels[reportHudContrastIndex]}",
                DevelopUgandaFivemods8Theme.accent
            ).apply {
                isSelected =
                    true
            }

        hudBackingButton =
            deckButton(
                "HUD BACKING ▾\n${reportHudBackingLabels[reportHudBackingIndex]}",
                DevelopUgandaFivemods8Theme.contentDim
            ).apply {
                isSelected =
                    reportHudBackingIndex !=
                        0
            }

        reportPresetButton =
            deckButton(
                "PRESET ▾\n${reportPresetLabels[reportPresetIndex]}",
                DevelopUgandaFivemods8Theme.contentDim
            ).apply {
                isSelected =
                    reportPresetIndex !=
                        0
            }

        autoDirectorButton =
            deckButton(
                "AUTO DIRECTOR ▾\n" +
                    if (
                        autoDirectorEnabled
                    ) {
                        "ON"
                    } else {
                        "OFF"
                    },
                DevelopUgandaFivemods8Theme.accent
            ).apply {
                isSelected =
                    autoDirectorEnabled
            }

        listOf(
            hudContrastButton,
            hudBackingButton,
            reportPresetButton,
            autoDirectorButton
        ).forEachIndexed { index, button ->
            reportOutputRow.addView(
                button,
                LinearLayout.LayoutParams(
                    0,
                    dp(34),
                    1f
                ).apply {
                    if (index > 0) {
                        marginStart =
                            dp(6)
                    }
                }
            )
        }

        bottomDeck.addView(
            reportOutputRow
        )

        reportDirectorRow =
            row().apply {
                tag = "v237_camera_director_row"
                gravity =
                    Gravity.CENTER

                setPadding(
                    0,
                    dp(4),
                    0,
                    0
                )
            }

        directorButton =
            deckButton(
                "DIRECTOR ▾\n" +
                    if (
                        directorEnabled
                    ) {
                        "ON"
                    } else {
                        "OFF"
                    },
                DevelopUgandaFivemods8Theme.contentDim
            ).apply {
                isSelected =
                    directorEnabled
            }

        continuityButton =
            deckButton(
                "MATCH LAST\nSHOT",
                DevelopUgandaFivemods8Theme.accent
            ).apply {
                isSelected =
                    DevelopUgandaContinuityMemory.load(
                        this@DevelopUgandaCameraActivity,
                        cameraExperienceId
                    ) != null
            }

        healthButton =
            deckButton(
                "CAMERA\nHEALTH",
                DevelopUgandaFivemods8Theme.accent
            )

        brandMetadataButton =
            deckButton(
                "BRAND\nTAGS",
                DevelopUgandaFivemods8Theme.accent
            )

        listOf(
            directorButton,
            continuityButton,
            healthButton,
            brandMetadataButton
        ).forEachIndexed {
                index,
                button ->
            reportDirectorRow.addView(
                button,
                LinearLayout.LayoutParams(
                    0,
                    dp(34),
                    1f
                ).apply {
                    if (
                        index >
                            0
                    ) {
                        marginStart =
                            dp(7)
                    }
                }
            )
        }

        bottomDeck.addView(
            reportDirectorRow
        )

        settingsSummaryView = hud(
            reportSettingsSummary(),
            5.9f,
            DevelopUgandaFivemods8Theme.accent
        ).apply {
            tag = "v237_camera_settings_summary"
            visibility = View.GONE
            setPadding(
                dp(8),
                dp(5),
                dp(8),
                dp(5)
            )
            background =
                GradientDrawable().apply {
                    shape =
                        GradientDrawable.RECTANGLE
                    cornerRadius =
                        dp(10).toFloat()
                    setColor(
                        DevelopUgandaFivemods8Theme.surfaceScrim(196)
                    )
                    setStroke(
                        dp(1),
                        DevelopUgandaFivemods8Theme.contentScrim(128)
                    )
                }
        }

        // V256 CLEAN CAM: keep detailed settings data available, but do not attach
        // the old full-width settings-summary bar over the shooting view.
        settingsSummaryView.visibility = View.GONE

        zoomRow = row().apply { tag = "v237_camera_zoom_row" }
        zoomRow.addView(
            hud(
                "ZOOM",
                6.6f,
                DevelopUgandaFivemods8Theme.content,
                bold = true
            ),
            wrap(48, 28)
        )
        zoomSeek = SeekBar(this).apply {
            tag = "v238_zoom_seek"
            max = 100
        }
        zoomRow.addView(
            zoomSeek,
            LinearLayout.LayoutParams(
                0,
                dp(28),
                1f
            )
        )
        zoomRow.visibility = View.GONE

        exposureRow = row().apply { tag = "v237_camera_exposure_row" }
        exposureRow.addView(
            hud(
                "EXP",
                6.6f,
                DevelopUgandaFivemods8Theme.content,
                bold = true
            ),
            wrap(48, 28)
        )
        exposureSeek = SeekBar(this).apply {
            tag = "v238_exposure_seek"
            max = 12
            progress = 6
        }
        exposureRow.addView(
            exposureSeek,
            LinearLayout.LayoutParams(
                0,
                dp(28),
                1f
            )
        )
        exposureRow.visibility = View.GONE

        // CAMERA CLEAN SURFACE: these controls remain constructed so their
        // existing settings/actions are preserved, but none owns preview
        // space. Responsive reflow is forbidden from making them visible.
        listOf(
            modeRow,
            identityRow,
            reportToolsRow,
            reportAdvancedRow,
            reportDisplayRow,
            reportOutputRow,
            reportDirectorRow,
            zoomRow,
            exposureRow,
        ).forEach { it.visibility = View.GONE }

        actionRow = row().apply {
            tag = "v237_camera_action_row"
            gravity = Gravity.CENTER
        }

        lensButton = deckButton(
            "LENS ▾\n${currentLensDeckLabel()}",
            DevelopUgandaFivemods8Theme.accent
        ).apply { tag = "gi4_detached_lens_control" }
        torchButton = deckButton(
            "LIGHT ▾\nOFF",
            DevelopUgandaFivemods8Theme.content
        ).apply { tag = "gi4_detached_light_control" }
        recordButton = makeRecordButton()
        refreshCap103()

        reportRecordState =
            ReportRecordStateView(this)

        val reportRecordArea =
            FrameLayout(this).apply {
                tag = "gi4_record_control_area"
            }

        reportRecordArea.addView(
            reportRecordState,
            FrameLayout.LayoutParams(
                dp(94),
                dp(94),
                Gravity.TOP or Gravity.CENTER_HORIZONTAL
            )
        )

        reportRecordArea.addView(
            recordButton,
            FrameLayout.LayoutParams(
                dp(72),
                dp(72),
                Gravity.TOP or Gravity.CENTER_HORIZONTAL
            ).apply { topMargin = dp(4) }
        )

        // Lens and light remain implemented and reachable from settings. They
        // are deliberately not attached beside REC: the record tally is the
        // sole primary transport control.
        actionRow.addView(
            reportRecordArea,
            wrap(94, 94)
        )

        if (viewfinderControlsEnabled()) {
            viewfinderControls = ViewfinderControls(this, currentCameraPage(), ::showReportSettingsSections).also {
                bottomDeck.addView(it, LinearLayout.LayoutParams(-1, -2))
            }
        }
        if(mainControlsEnabled() || isAdditiveCameraPage())modeConsole.attach(bottomDeck,root,previewView,resolution.button())
        else bottomDeck.addView(resolution.button(),LinearLayout.LayoutParams(-2,-2).apply { gravity=Gravity.CENTER_HORIZONTAL })
        modeConsole.transport(bottomDeck,actionRow,dp(94))
        if (isInterviewCamera()) {
            val markers47=LinearLayout(this).apply { gravity=Gravity.CENTER;visibility=View.GONE }
            markRow47=markers47
            bottomDeck.addView(markers47,LinearLayout.LayoutParams(-1,dp(48)))
            turnButton47=deckButton("Start question",Color.WHITE).apply{
                tag="q47";isAllCaps=false
                setOnClickListener{WorkflowTouch.action(this);text=readings27?.turn47() ?: "Start question"}
                markers47.addView(this,LinearLayout.LayoutParams(0,dp(48),1f))
            }
            probe119=deckButton("Follow up",Color.WHITE).apply{
                visibility=View.GONE;tag="q119";isAllCaps=false
                setOnClickListener{readings27?.probe119()}
                markers47.addView(this,LinearLayout.LayoutParams(0,dp(48),1f))
            }
            interviewMarkerButton = deckButton("Mark answer", Color.WHITE).apply {
                tag = "interview_mark_answer"
                visibility = View.GONE
                isAllCaps = false
                setOnClickListener { WorkflowTouch.action(this); markInterviewAnswer() }
                markers47.addView(this, LinearLayout.LayoutParams(0, dp(48),1f).apply {
                    gravity = Gravity.CENTER_HORIZONTAL
                })
            }
        }

        brandResultView = DevelopUgandaResultStateView(this).apply {
            visibility = View.GONE
            isClickable = false
            isFocusable = false
        }
        bottomDeck.addView(
            brandResultView,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT),
        )

        // FIVEMODS 9 moves Interview settings out of the bottom deck.

        // Only the established Main Camera and the three new pages receive
        // this additive strip.  The legacy independent cameras keep their
        // original deck exactly as before.
        if (cameraExperienceId == "V210_ALL_PRO" || isAdditiveCameraPage()) {
            bottomDeck.addView(
                DevelopUgandaCameraModeNavigator.create(
                    activity = this,
                    current = currentCameraPage(),
                    dp = ::dp,
                    canNavigate = { recording == null && !statusSegmentRestartPending },
                    releaseCamera = ::releaseCameraForModeSwitch
                )
            )
        }

        // Avoid the 3-argument FrameLayout.LayoutParams overload that
        // Kotlin/Android API 36 is resolving ambiguously in this project.
        val bottomDeckParams =
            FrameLayout.LayoutParams(
                -1, // MATCH_PARENT
                -2  // WRAP_CONTENT
            )
        bottomDeckParams.gravity =
            Gravity.BOTTOM
        root.addView(
            bottomDeck,
            bottomDeckParams
        )
        f9ConstrainInterviewControls()

        root.viewTreeObserver.addOnGlobalLayoutListener { CameraPreviewStyle.labelTree(root) }
        setContentView(root)
        attachCameraPreviewRecovery()
        intent.getStringExtra(LocalDirectorMonitor.EXTRA_TOOL)?.let { tool ->
            intent.removeExtra(LocalDirectorMonitor.EXTRA_TOOL)
            root.post {
                if (isFinishing || isDestroyed) return@post
                when (tool) {
                    "waveform" -> if (!v255WaveformEnabled()) v255ToggleWaveform()
                    "parade" -> if (!v261RgbParadeEnabled()) v261ToggleRgbParade()
                    "guides" -> if (!v261FrameGuidesEnabled()) v261ToggleFrameGuides()
                    "audio" -> if (!v255AudioHeadroomEnabled()) v255ToggleAudioHeadroom()
                    "pairing" -> showDirectorPairing()
                }
            }
        }

        DevelopUgandaV28012SafeActions.run(this, "CAMERA LUT CONTROL") {
            DevelopUgandaLiveGradePanel.attach(
                activity = this,
                root = root,
                previewView = previewView,
                scopeProvider = { v229ColorScope() },
                hintProvider = { v229ColorHint() }
            )
        }
        // V287: MAIN CAM keeps the clean viewfinder, but restores one
        // camera-style Q route beside the LUT control.  The complete panel is
        // built off the preview and reports real Camera2/CameraX support; it
        // never claims that the phone contains Sony or Canon camera hardware.
        if (cameraExperienceId == "V210_ALL_PRO") {
            DevelopUgandaV28012SafeActions.run(this, "MAIN CAMERA Q CONTROL") {
                DevelopUgandaV242QualityMatchPro.attach(this, root)
            }
        }
        DevelopUgandaV28012SafeActions.run(this, "CAMERA FORMAT CONTROL") {
            DevelopUgandaAdaptiveFormatUi.attach(
                activity = this,
                root = root,
                role = DevelopUgandaAdaptiveFormatUi.Role.REPORT
            )
        }
        root.post {
            DevelopUgandaResponsiveDeviceLayout.applyDeckGeometry(
                this,
                root,
                bottomDeck,
                DevelopUgandaResponsiveDeviceLayout.state(this),
            )
        }
        attachAdvancedCameraHudIfEnabled()
        uiHandler.postDelayed({ v246ApplyCinemaImageEngine() }, 850L)
        uiHandler.postDelayed({ v247ApplyAdaptiveDetail() }, 1250L)
        sceneButton.setOnTouchListener(
            DeckTouchListener(ACTION_SCENE)
        )

        lookButton.setOnTouchListener(
            DeckTouchListener(ACTION_LOOK)
        )

        qualityButton.setOnTouchListener(
            DeckTouchListener(ACTION_QUALITY)
        )

        captureModeButton.setOnTouchListener(
            DeckTouchListener(ACTION_CAPTURE_MODE)
        )

        colorButton.setOnTouchListener(
            DeckTouchListener(ACTION_COLOR_ENGINE)
        )

        identityButton.setOnTouchListener(
            DeckTouchListener(ACTION_IDENTITY)
        )

        viewModeButton.setOnTouchListener(
            DeckTouchListener(ACTION_VIEW_MODE)
        )

        settingsButton.setOnTouchListener(
            DeckTouchListener(ACTION_SETTINGS)
        )

        guidesButton.setOnTouchListener(
            DeckTouchListener(ACTION_GUIDES)
        )

        resetButton.setOnTouchListener(
            DeckTouchListener(ACTION_RESET)
        )

        autoUiButton.setOnTouchListener(
            DeckTouchListener(ACTION_AUTO_UI)
        )

        lockButton.setOnTouchListener(
            DeckTouchListener(ACTION_LOCK)
        )

        integrityButton.setOnTouchListener(
            DeckTouchListener(ACTION_INTEGRITY)
        )

        capabilitiesButton.setOnTouchListener(
            DeckTouchListener(ACTION_CAPABILITIES)
        )

        cleanModeButton.setOnTouchListener(
            DeckTouchListener(ACTION_CLEAN)
        )

        hudSizeButton.setOnTouchListener(
            DeckTouchListener(ACTION_HUD_SIZE)
        )

        hudContrastButton.setOnTouchListener(
            DeckTouchListener(ACTION_HUD_CONTRAST)
        )

        hudBackingButton.setOnTouchListener(
            DeckTouchListener(ACTION_HUD_BACKING)
        )

        reportPresetButton.setOnTouchListener(
            DeckTouchListener(ACTION_REPORT_PRESET)
        )

        autoDirectorButton.setOnTouchListener(
            DeckTouchListener(ACTION_AUTO_DIRECTOR)
        )

        assistButton.setOnTouchListener(
            DeckTouchListener(ACTION_SHOT_ASSIST)
        )

        directorButton.setOnTouchListener(
            DeckTouchListener(ACTION_DIRECTOR)
        )

        continuityButton.setOnTouchListener(
            DeckTouchListener(ACTION_CONTINUITY)
        )

        healthButton.setOnTouchListener(
            DeckTouchListener(ACTION_HEALTH)
        )

        brandMetadataButton.setOnTouchListener(
            DeckTouchListener(ACTION_BRAND_METADATA)
        )

        lensButton.setOnTouchListener(
            DeckTouchListener(ACTION_LENS)
        )

        torchButton.setOnTouchListener(
            DeckTouchListener(ACTION_TORCH)
        )

        recordButton.setOnTouchListener(
            DeckTouchListener(ACTION_RECORD)
        )
        recordButton.setOnClickListener {
            handleRecordControlTap()
        }

        zoomSeek.setOnSeekBarChangeListener(
            simpleSeek {
                applyZoom(it)
            }
        )

        exposureSeek.setOnSeekBarChangeListener(
            simpleSeek {
                val state = camera?.cameraInfo?.exposureState
                if (state != null && state.isExposureCompensationSupported) {
                    sceneExposureTarget =
                        state.exposureCompensationRange.lower + it
                    applyExposure(sceneExposureTarget)
                }
            }
        )

        var studioGesture = false
        var gestureAt = 0L
        var secondY = 0f
        previewView.setOnTouchListener { _, event ->
            if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                studioGesture = false
                liveSubjectTap?.let(uiHandler::removeCallbacks)
                liveSubjectTap = null
            }
            if (viewfinderControlsEnabled() && !operatorLocked && event.actionMasked==MotionEvent.ACTION_POINTER_DOWN && event.pointerCount==2) {
                studioGesture=true; gestureAt=event.eventTime; secondY=(event.getY(0)+event.getY(1))/2
                gestureMoved=true; uiHandler.removeCallbacks(focusLockRunnable)
            }
            if (studioGesture) {
                if (event.actionMasked==MotionEvent.ACTION_POINTER_UP && event.pointerCount==2) {
                    val travel=abs((event.getY(0)+event.getY(1))/2-secondY)
                    if (event.eventTime-gestureAt<320 || travel>=dp(60)) viewfinderControls?.toggleClean()
                }
                if (event.actionMasked==MotionEvent.ACTION_UP || event.actionMasked==MotionEvent.ACTION_CANCEL) studioGesture=false
                return@setOnTouchListener true
            }
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    showReportOperatorControlsTemporarily()

                    gestureDownX =
                        event.x

                    gestureDownY =
                        event.y

                    gestureStartZoom =
                        camera
                            ?.cameraInfo
                            ?.zoomState
                            ?.value
                            ?.zoomRatio
                            ?: 1f

                    gestureStartExposure = exposureControl.ev

                    gestureMoved =
                        false

                    focusLongPressTriggered =
                        false

                    showFocusReticle(
                        event.x,
                        event.y,
                        false
                    )

                    uiHandler.removeCallbacks(
                        focusLockRunnable
                    )

                    uiHandler.postDelayed(
                        focusLockRunnable,
                        650L
                    )

                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    if (
                        !operatorLocked
                    ) {
                        val dx =
                            event.x -
                                gestureDownX

                        val dy =
                            event.y -
                                gestureDownY

                        if (
                            maxOf(
                                abs(dx),
                                abs(dy)
                            ) >
                            dp(18)
                        ) {
                            gestureMoved =
                                true

                            uiHandler.removeCallbacks(
                                focusLockRunnable
                            )

                            if (
                                ::focusReticleView.isInitialized &&
                                !focusLockActive
                            ) {
                                focusReticleView.visibility =
                                    View.GONE
                            }
                        }

                        val cam =
                            camera

                        if (
                            cam != null &&
                            gestureMoved
                        ) {
                            if (
                                abs(dy) >
                                abs(dx)
                            ) {
                                val zoomState =
                                    cam.cameraInfo
                                        .zoomState
                                        .value

                                if (
                                    zoomState != null
                                ) {
                                    val span =
                                        (
                                            zoomState.maxZoomRatio -
                                                zoomState.minZoomRatio
                                            )
                                            .coerceAtLeast(
                                                0.1f
                                            )

                                    val ratio =
                                        (
                                            gestureStartZoom -
                                                (
                                                    dy /
                                                        previewView.height
                                                    ) *
                                                    span
                                            )
                                            .coerceIn(
                                                zoomState.minZoomRatio,
                                                zoomState.maxZoomRatio
                                            )

                                    cam.cameraControl
                                        .setZoomRatio(
                                            ratio
                                        )
                                }
                            } else {
                                val state =
                                    cam.cameraInfo
                                        .exposureState

                                val range =
                                    state.exposureCompensationRange

                                val total =
                                    (
                                        range.upper -
                                            range.lower
                                        )
                                        .coerceAtLeast(
                                            1
                                        )

                                val delta =
                                    (
                                        dx /
                                            previewView.width *
                                            total
                                        )
                                        .roundToInt()

                                val target =
                                    (
                                        gestureStartExposure +
                                            delta
                                        )
                                        .coerceIn(
                                            range.lower,
                                            range.upper
                                        )

                                if (mainControlsEnabled() && proSensor.ev != null) {
                                    mainEvDial()?.set?.invoke(target)
                                } else {
                                    exposureControl.setEv(target)
                                }
                            }
                        }
                    }

                    true
                }

                MotionEvent.ACTION_UP -> {
                    uiHandler.removeCallbacks(
                        focusLockRunnable
                    )

                    if (
                        !gestureMoved &&
                        !focusLongPressTriggered
                    ) {
                        val now =
                            SystemClock.elapsedRealtime()

                        val gesture = if (mainControlsEnabled()) CameraButtonSetup.get(this,CameraButtonSetup.Option.DOUBLE) else "Lens / punch-in"
                        if (
                            gesture != "Focus only" && now -
                                lastPreviewTapMs <
                            340L &&
                            !operatorLocked
                        ) {
                            if(gesture=="Focus magnifier"&&mainControlsEnabled()){
                                vision101?.magnify(event.x/previewView.width.coerceAtLeast(1),event.y/previewView.height.coerceAtLeast(1))
                            } else if (gesture != "Lens / punch-in") {
                                runAssignedControl(gesture)
                            } else if (recording == null) {
                                selectedCameraDeviceId =
                                    null

                                useFront =
                                    !useFront

                                lensButton.text =
                                    "LENS\n${currentLensDeckLabel()}"

                                bindCamera()
                                toast(
                                    "Lens switched"
                                )
                            } else {
                                focusPunchIn = !focusPunchIn
                                previewView.pivotX = event.x
                                previewView.pivotY = event.y
                                previewView.scaleX = if (focusPunchIn) 2f else 1f
                                previewView.scaleY = if (focusPunchIn) 2f else 1f
                                statusView.text =
                                    if (focusPunchIn) "FOCUS PUNCH 2X • SCREEN ONLY" else "FOCUS PUNCH OFF"
                                statusView.setTextColor(DevelopUgandaFivemods8Theme.accent)
                                toast(if (focusPunchIn) "FOCUS PUNCH 2X • SCREEN ONLY" else "FOCUS PUNCH OFF")
                            }
                        } else {
                            releaseFocusLockForTap()

                            // V277 spot meter follows an ordinary tap-to-focus point
                            // only when Spot Meter is enabled. Focus behavior is unchanged.
                            if (DevelopUgandaV277LightingExposure.bool(this, "spot_meter", true)) {
                                val w = previewView.width.coerceAtLeast(1).toFloat()
                                val h = previewView.height.coerceAtLeast(1).toFloat()
                                DevelopUgandaV277LightingExposure.setSpot(
                                    this,
                                    event.x / w,
                                    event.y / h
                                )
                            }

                            if(!operatorLocked)vision101?.select(event.x/previewView.width.coerceAtLeast(1),event.y/previewView.height.coerceAtLeast(1))
                            auto101=false
                            v255ArmTapTracking(event.x, event.y)
                            val view54=root.findViewWithTag<Finder54>("finder54")?.takeIf{it.active}
                            if(view54!=null)view54.focused(event.x/previewView.width.coerceAtLeast(1),event.y/previewView.height.coerceAtLeast(1))
                            else if (mainControlsEnabled() && !operatorLocked) revealLensKeys60(event.y)

                            tapToFocus(
                                event.x,
                                event.y
                            )
                            if(view54==null)scheduleSubjectPanel(event.x, event.y, if (gesture == "Focus only") 0L else 350L)
                        }

                        lastPreviewTapMs =
                            now
                    }

                    true
                }

                MotionEvent.ACTION_CANCEL -> {
                    uiHandler.removeCallbacks(
                        focusLockRunnable
                    )
                    true
                }

                else ->
                    true
            }
        }

        if (cameraExperienceId == "V210_ALL_PRO" || isAdditiveCameraPage()) {
            f12CameraShell = DevelopUgandaFivemods12CameraShell.attach(
                activity = this,
                root = root,
                preview = previewView,
                page = currentCameraPage(),
                isRecording = { recording != null },
                recordingDurationMs = { exposureControl.recordedNs / 1_000_000L },
                audioAmplitude = { if (recording != null) audioAmplitude else null },
                restartSession = ::bindCamera,
                openCameraSettings = {
                    when {
                        isInterviewCamera() -> f9ShowInterviewSettingsSheet()
                        viewfinderControls != null -> viewfinderControls?.showAll()
                        else -> showReportSettingsSections()
                    }
                },
            )
            tabletop = TabletopCameraLayout(this, root, previewView, bottomDeck,
                recording = { recording != null },
                micEnabled = { !(mainControlsEnabled() && !proMic || viewfinderControlsEnabled() && studioMuted) },
                entering = { viewfinderControls?.leaveClean(); studioReview?.close(); studioReview = null })
        }
    }

    private fun advancedCameraHudEnabled(): Boolean =
        duSharedPreferences("develop_uganda_camera_hud", Context.MODE_PRIVATE)
            .getBoolean("advanced_hud", false)

    /**
     * The optional analysis overlays are deliberately absent from the default
     * camera start path.  LUT, settings, record and mode navigation remain;
     * the operator can opt into the dense diagnostic HUD after the preview is
     * already alive.  One broken optional panel can never blank the camera.
     */
    private fun attachAdvancedCameraHudIfEnabled() {
        if (!advancedCameraHudEnabled() || advancedCameraHudAttached) return
        advancedCameraHudAttached = true

        DevelopUgandaV28012SafeActions.run(this, "ADVANCED CONTROL DECK") {
            DevelopUgandaUnifiedControlDeck.attach(
                activity = this,
                root = root,
                scopeProvider = { v229ColorScope() },
                hintProvider = { v229ColorHint() },
                mode = DevelopUgandaUnifiedControlDeck.Mode.REPORT
            )
        }
        DevelopUgandaV28012SafeActions.run(this, "FIELD INTELLIGENCE") {
            DevelopUgandaFieldIntelligencePanel.attach(this, root, previewView)
        }
        DevelopUgandaV28012SafeActions.run(this, "OPERATOR EXPERIENCE") {
            DevelopUgandaOperatorExperience.attach(
                activity = this,
                root = root,
                role = DevelopUgandaOperatorExperience.Role.REPORT
            )
        }
        DevelopUgandaV28012SafeActions.run(this, "QUALITY MATCH") {
            DevelopUgandaV242QualityMatchPro.attach(this, root)
        }
        DevelopUgandaV28012SafeActions.run(this, "LIVE COACH") {
            DevelopUgandaV271LiveCoach.attach(this, root)
        }
        DevelopUgandaV28012SafeActions.run(this, "FIELD SOUND") {
            DevelopUgandaV272FieldSoundContinuity.attach(this, root)
        }
        DevelopUgandaV28012SafeActions.run(this, "MOTION CONTROL") {
            DevelopUgandaV273MotionShotControl.attach(this, root)
        }
        DevelopUgandaV28012SafeActions.run(this, "CINEMA CONTROL") {
            DevelopUgandaV244CinemaControl.attach(this, root)
        }
        DevelopUgandaV28012SafeActions.run(this, "BROADCAST CAMERA CHROME") {
            broadcastCameraChrome = DevelopUgandaBroadcastCameraChrome.attach(
                activity = this,
                root = root,
                preview = previewView,
                profile = DevelopUgandaModeProfiles.forPage(currentCameraPage()),
                onMark = ::addCurrentTakeMark,
            )
        }
    }

    private fun toggleAdvancedCameraHud() {
        if (recording != null) {
            toast("STOP RECORDING BEFORE CHANGING HUD")
            return
        }
        val next = !advancedCameraHudEnabled()
        duSharedPreferences("develop_uganda_camera_hud", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("advanced_hud", next)
            .apply()
        if (next) {
            attachAdvancedCameraHudIfEnabled()
            toast("ADVANCED HUD ON")
        } else {
            toast("ADVANCED HUD OFF • REOPENING CAMERA")
            recreate()
        }
    }

    private fun addCurrentTakeMark() {
        val take = crashSafeTake
        if (recording == null || take == null || crashSafeTakeRoot.isBlank()) {
            toast("START RECORDING BEFORE MARK")
            return
        }
        val elapsed = take.elapsedMs()
        val mark = runCatching {
            DevelopUgandaTakeMarks.add(
                this,
                crashSafeTakeRoot,
                currentCameraPage(),
                elapsed,
            )
        }.getOrElse {
            toast("MARK SIDECAR WRITE FAILED")
            return
        }
        CameraButtonSetup.feedback(recordButton,HapticFeedbackConstants.KEYBOARD_TAP)
        toast("MARK ${DevelopUgandaTakeMarks.format(mark.elapsedMs)}")
    }
    internal fun markTool06SpokenNote() = addCurrentTakeMark()

    private fun enforceFullFramePreview() {
        halfPreviewMode =
  false

        previewView.layoutParams =
  FrameLayout.LayoutParams(
      ViewGroup.LayoutParams.MATCH_PARENT,
      ViewGroup.LayoutParams.MATCH_PARENT
  ).apply {
      gravity =
          Gravity.TOP
  }

        previewView.scaleType =
  FinderPlan.read(this,currentCameraPage()).scale()

        guidesView.layoutParams =
  FrameLayout.LayoutParams(
      ViewGroup.LayoutParams.MATCH_PARENT,
      ViewGroup.LayoutParams.MATCH_PARENT
  ).apply {
      gravity =
          Gravity.TOP
  }

        if (::viewModeButton.isInitialized) {
  viewModeButton.text =
      "VIEW\nFULL SCREEN"
        }

        if (::previewNarrationPanel.isInitialized) {
  val hudParams =
      previewNarrationPanel.layoutParams as
          FrameLayout.LayoutParams

  hudParams.topMargin =
      dp(44)

  previewNarrationPanel.layoutParams =
      hudParams

  previewBrandView.textSize =
      13.8f
        }
    }

    private fun togglePreviewMode() {
        enforceFullFramePreview()
        enforceImmersiveCameraWindow()

        toast(
  "Full-screen camera view"
        )
    }

    private fun showReportDetailedSettings() {
        detailedSettingsVisible =
            true

        settingsSummaryView.visibility =
            if (halfPreviewMode) {
                View.VISIBLE
            } else {
                View.GONE
            }

        refreshReportSettingsSummary()

        val message =
            buildString {
                append(reportSettingsSummary())
                append("\n\nRECORD OUTPUT\n")
                append("V271 OUTPUT • ${v271OutputMaster()}")
                append("\n")
                append(
                    when (v271OutputMaster()) {
                        DevelopUgandaV271LiveCoach.MODE_REPORTER -> "REPORTER MASTER • selected metadata/tags recorded"
                        DevelopUgandaV271LiveCoach.MODE_BRANDED -> "BRANDED MASTER • small develop.uganda mark recorded"
                        else -> "CLEAN MASTER • HUD / REC / TC stay screen-only"
                    }
                )
                append("\nV251 PRO ASSIST • ${v251ProAssistStatus()}")
                append("\n\nPREVIEW\n")
                append(
                    if (halfPreviewMode) {
                        "HALF — complete camera frame above operator controls"
                    } else {
                        "FULL — camera image fills the phone behind all controls"
                    }
                )
                append("\n\nROLE\n")
                append("FIELD REPORT settings remain independent from LIVE STUDIO settings.")
                append("\n\nDISPLAY LAYOUT\n")
                append(DevelopUgandaResponsiveDeviceLayout.summary(this@DevelopUgandaCameraActivity))
            }

        val dialog = AlertDialog.Builder(this)
            .setTitle("FIELD REPORT SETTINGS")
            .setMessage(message)
            .setPositiveButton("OK", null)
            .setNegativeButton("MORE SETTINGS") { _, _ ->
                showReportSettingsSections()
            }
            .create()
        DevelopUgandaDialogStyler.show(dialog, currentCameraPage())
    }

    private fun showReportSettingsSections() {
        val choices = mutableListOf(
            "DISPLAY LAYOUT • ${DevelopUgandaResponsiveDeviceLayout.summary(this)}",
            "CAMERA CONTROLS",
            "OPERATING CONTROLS",
            "DISPLAY & OUTPUT",
            "DIRECTOR & METADATA",
            "SCREEN AIDS • MODE-SCOPED",
        )
        val role: Pair<String, () -> Unit> = when (currentCameraPage()) {
            DevelopUgandaCameraPage.MAIN -> "Main · Director scopes and LAN host" to {
                showReportControlMenu("MAIN DIRECTOR TOOLS", listOf(
                    "Waveform" to { v255ToggleWaveform() },
                    "RGB parade" to { v261ToggleRgbParade() },
                    "Frame guides" to { v261ToggleFrameGuides() },
                    "LAN host and pairing" to ::showDirectorPairing
                ))
            }
            DevelopUgandaCameraPage.TIKTOK -> "TikTok · Picture and frame rate" to ::showTikTokPicture
            DevelopUgandaCameraPage.STATUS -> "Status · Segment length and delivery" to {
                showReportControlMenu("STATUS DELIVERY", listOf(
                    "WhatsApp segment length" to { DevelopUgandaStatusPolicy.editLimit(this) {} },
                    "Saved video tags" to ::openV228BrandMetadataStudio
                ))
            }
            DevelopUgandaCameraPage.INTERVIEW -> "Interview · Framing, sound and notes" to ::f9ShowInterviewSettingsSheet
            DevelopUgandaCameraPage.LIVE -> "Live · Display and signals" to ::showParts9And10OverlaySettings
        }
        choices += role.first

        val dialog = AlertDialog.Builder(this)
            .setTitle("${currentCameraPage().name} CAMERA SETTINGS")
            .setItems(choices.toTypedArray()) { _, which ->
                when (which) {
                    0 -> DevelopUgandaResponsiveDeviceLayout.showChooser(
                        this,
                        currentCameraPage(),
                    ) { root.requestLayout() }
                    1 -> showReportControlMenu(
                        "CAMERA CONTROLS",
                        listOf(
                            "SCENE • ${sceneModes[sceneIndex]}" to { showReportSceneDropdown(settingsButton) },
                            "LOOK • ${lookModes[lookIndex]}" to { showReportLookDropdown(settingsButton) },
                            "FORMAT • ${qualityDeckLabel()}" to { showReportQualityDropdown(settingsButton) },
                            "CAPTURE • ${captureModes[captureModeIndex]}" to { showReportCaptureDropdown(settingsButton) },
                            "COLOR • ${v229ColorDeckLabel()}" to { showV233ColorDropdown(settingsButton) },
                            "LENS • ${currentLensDeckLabel()}" to { showReportLensDropdown(settingsButton) },
                            "LIGHT" to { showReportLightDropdown(settingsButton) },
                            "ZOOM / EXPOSURE GESTURES" to {
                                toast("SWIPE UP/DOWN FOR ZOOM • LEFT/RIGHT FOR EXPOSURE")
                            },
                        ),
                    )
                    2 -> showReportControlMenu(
                        "OPERATING CONTROLS",
                        listOf(
                            "AUTO UI" to { showReportAutoUiDropdown(settingsButton) },
                            "OPERATOR LOCK" to { showReportLockDropdown(settingsButton) },
                            "CLEAN MODE" to { showReportCleanDropdown(settingsButton) },
                            "SHOT ASSIST" to { cycleShotAssist() },
                        ),
                    )
                    3 -> showReportControlMenu(
                        "DISPLAY & OUTPUT",
                        listOf(
                            "ADVANCED HUD • ${if (advancedCameraHudEnabled()) "ON" else "OFF"}" to { toggleAdvancedCameraHud() },
                            "SHA-256 VERIFICATION" to { showReportIntegrityDropdown(settingsButton) },
                            "CAMERA CAPABILITIES" to { openV227CameraHealth() },
                            "HUD SIZE" to { showReportHudSizeDropdown(settingsButton) },
                            "HUD CONTRAST" to { showReportHudContrastDropdown(settingsButton) },
                            "HUD BACKING" to { showReportHudBackingDropdown(settingsButton) },
                            "REPORT PRESET" to { showReportPresetDropdown(settingsButton) },
                        ),
                    )
                    4 -> showReportControlMenu(
                        "DIRECTOR & METADATA",
                        listOf(
                            "AUTO DIRECTOR" to { toggleAutoDirector() },
                            "DIRECTOR GUIDANCE" to { toggleDirectorGuidance() },
                            "MATCH LAST SHOT" to { matchLastShotContinuity() },
                            "CAMERA HEALTH" to { openV227CameraHealth() },
                            "BRAND TAGS" to { openV228BrandMetadataStudio() },
                        ),
                    )
                    5 -> showParts9And10OverlaySettings()
                    6 -> role.second()
                }
            }
            .setNeutralButton("Option timing") { _, _ -> CameraOptionTimeout.settings(this) }
            .setNegativeButton("CANCEL", null)
            .create()
        DevelopUgandaDialogStyler.show(dialog, currentCameraPage())
    }

    private fun showReportControlMenu(
        title: String,
        actions: List<Pair<String, () -> Unit>>,
    ) {
        val dialog = AlertDialog.Builder(this)
            .setTitle(title)
            .setItems(actions.map { it.first }.toTypedArray()) { _, which ->
                actions[which].second.invoke()
            }
            .setNegativeButton("BACK") { _, _ -> showReportSettingsSections() }
            .create()
        DevelopUgandaDialogStyler.show(dialog, currentCameraPage())
    }

    private fun showParts9And10OverlaySettings() {
        val page = currentCameraPage()
        val features = listOf(
            Triple("Detection boxes${if (isInterviewCamera()) "" else " • Interview only"}", DevelopUgandaParts9And10Settings.DETECTION_BOXES, true),
            Triple("Detection band legend", DevelopUgandaParts9And10Settings.DETECTION_LEGEND, false),
            Triple("Ghost frame", DevelopUgandaParts9And10Settings.GHOST_FRAME, false),
            Triple("Record capacity ring", DevelopUgandaParts9And10Settings.CAPACITY_RING, false),
            Triple("Artificial horizon", DevelopUgandaParts9And10Settings.ARTIFICIAL_HORIZON, false),
        )
        val checked = features.map { (_, key, default) ->
            DevelopUgandaParts9And10Settings.enabled(this, page, key, default)
        }.toBooleanArray()
        val dialog = AlertDialog.Builder(this)
            .setTitle("${page.name} • SCREEN AIDS")
            .setMessage("Each setting belongs to this camera mode. Every aid is screen-only; CLEAN and BRAND pixels are unchanged.")
            .setMultiChoiceItems(features.map { it.first }.toTypedArray(), checked) { _, which, value ->
                val feature = features[which].second
                DevelopUgandaParts9And10Settings.setEnabled(this, page, feature, value)
                checked[which] = value
                when (feature) {
                    DevelopUgandaParts9And10Settings.DETECTION_BOXES ->
                        if (::directorOverlayView.isInitialized) directorOverlayView.setDetectionBoxesEnabled(isInterviewCamera() && value)
                    DevelopUgandaParts9And10Settings.DETECTION_LEGEND ->
                        if (::directorOverlayView.isInitialized) directorOverlayView.setDetectionLegendEnabled(isInterviewCamera() && value)
                    DevelopUgandaParts9And10Settings.GHOST_FRAME ->
                        if (::root.isInitialized) DevelopUgandaV272FieldSoundContinuity.refreshGhost(this, root)
                    DevelopUgandaParts9And10Settings.CAPACITY_RING -> {
                        capacityLastMeasuredAtMs = 0L
                        updateRecordCapacityRing()
                    }
                    DevelopUgandaParts9And10Settings.ARTIFICIAL_HORIZON -> updateHorizonGuard()
                }
            }
            .setPositiveButton("DONE", null)
            .create()
        DevelopUgandaDialogStyler.show(dialog, page)
    }

    private fun togglePreviewGuides() {
        previewGuidesEnabled =
            !previewGuidesEnabled

        guidesView.visibility =
            if (previewGuidesEnabled) {
                View.VISIBLE
            } else {
                View.GONE
            }

        guidesButton.text =
            "GUIDES ▾\n" +
                if (previewGuidesEnabled) {
                    "ON"
                } else {
                    "OFF"
                }

        saveReportCameraPreferences()

        toast(
            if (previewGuidesEnabled) {
                "Preview guides on"
            } else {
                "Preview guides off"
            }
        )
    }

    private fun resetReportCameraSettings() {
        if (recording != null) {
            toast("Stop recording before reset")
            return
        }

        sceneIndex = 0
        lookIndex = 0
        qualityIndex = 0
        captureModeIndex = 0
        sceneExposureTarget = 0

        sceneButton.text =
            "SCENE ▾\n${sceneModes[sceneIndex]}"

        lookButton.text =
            "LOOK ▾\n${lookModes[lookIndex]}"

        qualityButton.text =
            "FORMAT ▾\n${qualityDeckLabel()}"

        captureModeButton.text =
            "CAPTURE ▾\n${captureModes[captureModeIndex]}"

        exposureSeek.progress = 6

        exposureControl.setEv(0)

        refreshReportSettingsSummary()
        bindCamera()
        toast("Field Report camera reset")
    }

    private fun refreshReportSettingsSummary() {
        if (
            !::settingsSummaryView.isInitialized
        ) {
            return
        }

        settingsSummaryView.text =
            reportSettingsSummary()
    }

    private fun reportSettingsSummary(): String {
        val lens =
            if (useFront) {
                "FRONT"
            } else {
                "BACK"
            }

        val capture =
            captureModes[
                captureModeIndex
            ]

        return buildString {
            append("REPORT SETTINGS • ")
            append("VIEW ")
            append(
                if (halfPreviewMode) {
                    "HALF"
                } else {
                    "FULL"
                }
            )
            append(" • CAPTURE ")
            append(capture)
            append("\n")

            append("SCENE ")
            append(
                sceneModes[
                    sceneIndex
                ]
            )
            append(" • LOOK ")
            append(
                lookModes[
                    lookIndex
                ]
            )
            append(" • FORMAT ")
            append(
                qualityModes[
                    qualityIndex
                ]
            )
            append(" • COLOR ")
            append(
                v229ColorResolved().statusLabel()
            )
            append("\n")

            append("LENS ")
            append(lens)
            append(" • EXP ")
            append(sceneExposureTarget)
            append(" • ZOOM LIVE • TAP AF")
            append("\n")

            append("GUIDES ")
            append(
                if (previewGuidesEnabled) {
                    "ON"
                } else {
                    "OFF"
                }
            )
            append(" • AUTO UI ")
            append(
                if (autoHideOperatorUi) {
                    "ON"
                } else {
                    "OFF"
                }
            )
            append(" • VERIFY ")
            append(
                if (integrityEnabled) {
                    "SHA-256"
                } else {
                    "OFF"
                }
            )
            append(" • CLEAN ")
            append(
                if (cleanModeEnabled) {
                    "ON"
                } else {
                    "OFF"
                }
            )
            append(" • HUD ")
            append(
                reportHudLabels[
                    reportHudSizeIndex
                ]
            )
            append(" / ")
            append(
                reportHudContrastLabels[
                    reportHudContrastIndex
                ]
            )
            append(" / BACKING ")
            append(
                reportHudBackingLabels[
                    reportHudBackingIndex
                ]
            )
            append(" • PRESET ")
            append(
                reportPresetLabels[
                    reportPresetIndex
                ]
            )
            append(" • SETTINGS MEMORY ON")
            append(" • SWIPE ZOOM/EXP • DOUBLE TAP LENS")
            append(" • SOCIAL CAMERA 1080P/HIGH BITRATE • DEVICE AE/AF/AWB • TELEMETRY BURN-IN ON • GPS/GNSS • COMPASS • WEATHER • LEVEL • MIC • NET • BAT • STORAGE")
            append("\n")

            append("REPORT ID ")
            append(
                reportId.ifBlank {
                    "--"
                }
            )
            append(" • REPORTER ")
            append(
                reporterName.ifBlank {
                    "CITIZEN"
                }
            )
        }
    }

    private fun toggleReportAutoUi() {
        autoHideOperatorUi =
            !autoHideOperatorUi

        autoUiButton.text =
            "AUTO UI ▾\n" +
                if (autoHideOperatorUi) {
                    "ON"
                } else {
                    "OFF"
                }

        autoUiButton.isSelected =
            autoHideOperatorUi

        if (!autoHideOperatorUi) {
            uiHandler.removeCallbacks(
                autoHideRunnable
            )
            setReportOperatorControlsHidden(
                false
            )
        } else if (
            recording != null
        ) {
            showReportOperatorControlsTemporarily()
        }

        saveReportCameraPreferences()
        refreshReportSettingsSummary()
    }

    private fun toggleReportOperatorLock() {
        operatorLocked =
            !operatorLocked

        lockButton.text =
            "LOCK ▾\n" +
                if (operatorLocked) {
                    "ON"
                } else {
                    "OFF"
                }

        lockButton.isSelected =
            operatorLocked

        toast(
            if (operatorLocked) {
                "Report controls locked"
            } else {
                "Report controls unlocked"
            }
        )
    }

    private fun toggleReportIntegrity() {
        if (recording != null) {
            toast(
                "Change verification before recording"
            )
            return
        }

        integrityEnabled =
            !integrityEnabled

        integrityButton.text =
            "VERIFY ▾\n" +
                if (integrityEnabled) {
                    "SHA-256"
                } else {
                    "OFF"
                }

        integrityButton.isSelected =
            integrityEnabled

        saveReportCameraPreferences()
        refreshReportSettingsSummary()
    }

    private fun setReportOperatorControlsHidden(
        hidden: Boolean
    ) {
        if (isInterviewCamera()) {
            operatorControlsHidden = false
            listOf(
                modeRow, identityRow, reportToolsRow, reportAdvancedRow,
                reportDisplayRow, reportOutputRow, reportDirectorRow,
                zoomRow, exposureRow
            ).forEach { it.visibility = View.GONE }
            settingsSummaryView.visibility = View.GONE
            actionRow.visibility = View.VISIBLE
            return
        }
        operatorControlsHidden =
            hidden

        listOf(
            modeRow,
            reportToolsRow,
            reportAdvancedRow,
            reportDisplayRow,
            reportOutputRow,
            reportDirectorRow,
            zoomRow,
            exposureRow
        ).forEach {
            it.visibility = View.GONE
        }

        // V256: legacy full-width identity + summary bars stay removed in every
        // camera state, including auto-hide restore and format changes.
        identityRow.visibility = View.GONE
        settingsSummaryView.visibility = View.GONE

        // Lens / record / light remain visible at all times.
        actionRow.visibility =
            View.VISIBLE
    }

    private fun showReportOperatorControlsTemporarily() {
        if (
            !autoHideOperatorUi
        ) {
            setReportOperatorControlsHidden(
                false
            )
            return
        }

        setReportOperatorControlsHidden(
            false
        )

        uiHandler.removeCallbacks(
            autoHideRunnable
        )

        if (
            recording != null
        ) {
            uiHandler.postDelayed(
                autoHideRunnable,
                3000L
            )
        }
    }

    private fun showCameraCapabilities() {
        val info =
            camera?.cameraInfo

        if (info == null) {
            toast(
                "Camera capabilities not ready"
            )
            return
        }

        val zoom =
            info.zoomState.value

        val exposure =
            info.exposureState

        val range =
            exposure.exposureCompensationRange

        val message =
            buildString {
                append("DEVICE CAMERA CAPABILITIES\n\n")
                append("LENS: ")
                append(
                    if (useFront) {
                        "FRONT"
                    } else {
                        "BACK"
                    }
                )
                append("\n")

                append("FLASH/TORCH: ")
                append(
                    if (info.hasFlashUnit()) {
                        "AVAILABLE"
                    } else {
                        "UNAVAILABLE"
                    }
                )
                append("\n")

                append("ZOOM: ")
                append(
                    String.format(
                        Locale.US,
                        "%.1fx – %.1fx",
                        zoom?.minZoomRatio ?: 1f,
                        zoom?.maxZoomRatio ?: 1f
                    )
                )
                append("\n")

                append("EXPOSURE COMP: ")
                append(range.lower)
                append(" to ")
                append(range.upper)
                append("\n")

                append("CURRENT EXP: ")
                append(
                    exposureControl.ev
                )
                append("\n")

                append("REQUESTED FORMAT: ")
                append(
                    qualityModes[
                        qualityIndex
                    ]
                )
                append("\n")

                append("CAPTURE: ")
                append(
                    captureModes[
                        captureModeIndex
                    ]
                )
                append("\n\n")

                append(
                    "FPS, HDR, codec, stabilization and manual sensor controls remain DEVICE unless the CameraX/Camera2 layer confirms direct control."
                )
            }

        AlertDialog.Builder(this)
            .setTitle(
                "FIELD CAMERA CAPABILITIES"
            )
            .setMessage(
                message
            )
            .setPositiveButton(
                "OK",
                null
            )
            .show()
    }


    private fun isSocialMediaCamera(): Boolean {
        return cameraExperienceId ==
            "V222_SOCIAL"
    }

    private fun exportAutomaticSocialMaster(
        inputUri: Uri,
        storyPackageId: String
    ) {
        if (
            !isSocialMediaCamera() ||
            automaticSocialExportActive
        ) {
            return
        }

        automaticSocialExportActive =
            true

        runOnUiThread {
            if (
                ::statusView.isInitialized
            ) {
                statusView.text =
                    "SM OPTIMIZING"

                statusView.setTextColor(
                    DevelopUgandaFivemods8Theme.accent
                )
            }

            toast(
                "SM Camera • creating social-ready copy"
            )
        }

        val exportDir =
            File(
                cacheDir,
                "v222_social_camera_exports"
            ).apply {
                mkdirs()
            }

        val temp =
            File(
                exportDir,
                "sm_${System.currentTimeMillis()}.mp4"
            )

        if (
            temp.exists()
        ) {
            temp.delete()
        }

        val sourceItem =
            MediaItem.Builder()
                .setUri(
                    inputUri
                )
                .build()

        val socialEffects =
            Effects(
                emptyList(),
                listOf(
                    Presentation.createForWidthAndHeight(
                        1080,
                        1920,
                        Presentation.LAYOUT_SCALE_TO_FIT
                    ),

                    // Deliberately non-zero so Media3 cannot transmux the
                    // camera bitstream unchanged. This forces a real encode.
                    Brightness(
                        0.0001f
                    )
                )
            )

        val edited =
            EditedMediaItem.Builder(
                sourceItem
            )
                .setFrameRate(
                    30
                )
                .setEffects(
                    socialEffects
                )
                .build()

        val sequence =
            EditedMediaItemSequence.withAudioAndVideoFrom(
                listOf(
                    edited
                )
            )

        val compositionBuilder =
            Composition.Builder(
                listOf(
                    sequence
                )
            )

        if (
            Build.VERSION.SDK_INT >=
                Build.VERSION_CODES.Q
        ) {
            compositionBuilder.setHdrMode(
                Composition.HDR_MODE_TONE_MAP_HDR_TO_SDR_USING_OPEN_GL
            )
        }

        val composition =
            compositionBuilder
                .build()

        val videoSettings =
            VideoEncoderSettings.Builder()
                .setBitrate(
                    16_000_000
                )
                .setiFrameIntervalSeconds(
                    2f
                )
                .build()

        val audioSettings =
            AudioEncoderSettings.Builder()
                .setBitrate(
                    256_000
                )
                .build()

        val encoderFactory =
            DefaultEncoderFactory.Builder(
                this
            )
                .setRequestedVideoEncoderSettings(
                    videoSettings
                )
                .setRequestedAudioEncoderSettings(
                    audioSettings
                )
                .build()

        val listener =
            object :
                Transformer.Listener {

                override fun onCompleted(
                    composition: Composition,
                    result: ExportResult
                ) {
                    automaticSocialTransformer =
                        null

                    Thread {
                        try {
                            val verification =
                                verifyAutomaticSocialMaster(
                                    temp
                                )

                            val socialUri =
                                publishAutomaticSocialMaster(
                                    temp
                                )

                            DevelopUgandaStoryPackager.attachSocialMaster(
                                this@DevelopUgandaCameraActivity,
                                storyPackageId,
                                socialUri
                            )

                            temp.delete()

                            automaticSocialExportActive =
                                false

                            runOnUiThread {
                                if (
                                    ::statusView.isInitialized
                                ) {
                                    statusView.text =
                                        "SM READY"

                                    statusView.setTextColor(
                                        DevelopUgandaFivemods8Theme.accent
                                    )
                                }

                                toast(
                                    "SM READY • develop.uganda / SM Posts • $verification"
                                )
                            }
                        } catch (
                            e: Exception
                        ) {
                            automaticSocialExportActive =
                                false

                            temp.delete()

                            runOnUiThread {
                                if (
                                    ::statusView.isInitialized
                                ) {
                                    statusView.text =
                                        "SM EXPORT ERROR"

                                    statusView.setTextColor(
                                        DevelopUgandaFivemods8Theme.warning
                                    )
                                }

                                toast(
                                    "SM optimization failed • original video is safe"
                                )
                            }
                        }
                    }.start()
                }

                override fun onError(
                    composition: Composition,
                    result: ExportResult,
                    exception: ExportException
                ) {
                    automaticSocialTransformer =
                        null

                    automaticSocialExportActive =
                        false

                    temp.delete()

                    runOnUiThread {
                        if (
                            ::statusView.isInitialized
                        ) {
                            statusView.text =
                                "SM EXPORT ERROR"

                            statusView.setTextColor(
                                DevelopUgandaFivemods8Theme.warning
                            )
                        }

                        DevelopUgandaStoryPackager.markSocialMasterFailed(
                            this@DevelopUgandaCameraActivity,
                            storyPackageId,
                            "Media3 social export failed"
                        )

                        toast(
                            "SM optimization failed • original video is safe"
                        )
                    }
                }
            }

        automaticSocialTransformer =
            Transformer.Builder(
                this
            )
                .setEncoderFactory(
                    encoderFactory
                )
                .setVideoMimeType(
                    MimeTypes.VIDEO_H264
                )
                .setAudioMimeType(
                    MimeTypes.AUDIO_AAC
                )
                .addListener(
                    listener
                )
                .build()
                .also {
                    it.start(
                        composition,
                        temp.absolutePath
                    )
                }
    }

    /**
     * Delivery exports are deliberately separate from the CameraX master. A
     * failed platform copy can never replace, truncate or modify the original
     * gallery recording.
     */
    private fun exportAdditiveDelivery(
        inputUri: Uri,
        sourceName: String
    ) {
        val profile = additiveModeProfile() ?: return
        if (
            profile.deliveryProfile !in
                setOf(
                    DevelopUgandaDeliveryProfile.TIKTOK_UPLOAD,
                    DevelopUgandaDeliveryProfile.WHATSAPP_STATUS
                )
        ) {
            return
        }

        additiveDeliveryQueue.addLast(
            AdditiveDeliveryRequest(
                inputUri = inputUri,
                sourceName = sourceName,
                profile = profile,
                flowerColour = isTikTokCam() && recordedFlower
            )
        )
        startNextAdditiveDelivery()
    }

    private fun startNextAdditiveDelivery() {
        if (additiveDeliveryExportActive) return

        val request = additiveDeliveryQueue.pollFirst() ?: return
        additiveDeliveryExportActive = true

        val isStatus =
            request.profile.deliveryProfile ==
                DevelopUgandaDeliveryProfile.WHATSAPP_STATUS
        val friendlyName = if (isStatus) "STATUS" else "TIKTOK"
        val outputFolder =
            if (isStatus) "Movies/develop.uganda/Status Ready" else "Movies/develop.uganda/TikTok Ready"
        val outputPrefix =
            if (isStatus) "DEVELOP_UGANDA_STATUS_READY" else "DEVELOP_UGANDA_TIKTOK_READY"
        val audioBitrate = if (isStatus) 128_000 else 192_000

        runOnUiThread {
            if (::statusView.isInitialized) {
                statusView.text = "$friendlyName • PREPARING COPY"
                statusView.setTextColor(request.profile.chromeAccentColor)
            }
            toast("$friendlyName Cam • creating a separate upload copy")
        }

        val exportDir =
            File(cacheDir, "v281_${request.profile.page.name.lowercase(Locale.US)}_exports")
                .apply { mkdirs() }
        val temp =
            File(
                exportDir,
                "${request.profile.page.name.lowercase(Locale.US)}_${System.currentTimeMillis()}.mp4"
            )

        if (temp.exists()) temp.delete()

        val sourceItem =
            MediaItem.Builder()
                .setUri(request.inputUri)
                .build()

        val videoEffects =
            mutableListOf<Effect>(
                Presentation.createForWidthAndHeight(
                    1080,
                    1920,
                    Presentation.LAYOUT_SCALE_TO_FIT
                ),
                // A tiny non-zero grade forces a fresh encode. It is mild
                // enough to protect natural skin tones and avoids adding
                // artificial grain before a platform re-encode.
                Brightness(if (isStatus) 0.0001f else 0.012f)
            )

        if (!isStatus) {
            // TikTok's delivery copy gets a restrained, reversible-looking
            // perceptual lift before its own re-encode.  The CameraX master
            // remains untouched, and this deliberately avoids grain/noise.
            videoEffects += TikTokTextureEffect(request.flowerColour)
            videoEffects += Contrast(0.045f)
            videoEffects +=
                HslAdjustment.Builder()
                    .adjustSaturation(3f)
                    .build()
        }

        // FIVEMODS 12 uses the already-established Media3 delivery effect
        // chain. CLEAN is a different URI and is never opened for writing.
        videoEffects += f12DeliveryIdentityOverlay(request.profile)

        val effects = Effects(emptyList(), videoEffects)

        val deliveryFrameRate =
            requireNotNull(request.profile.frameRate) {
                "${request.profile.page} has no delivery frame-rate profile"
            }
        val deliveryBitrate =
            requireNotNull(request.profile.targetBitrateBps) {
                "${request.profile.page} has no delivery bitrate profile"
            }

        val edited =
            EditedMediaItem.Builder(sourceItem)
                .setFrameRate(deliveryFrameRate)
                .setEffects(effects)
                .build()
        val sequence =
            EditedMediaItemSequence.withAudioAndVideoFrom(listOf(edited))
        val compositionBuilder = Composition.Builder(listOf(sequence))

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            compositionBuilder.setHdrMode(
                Composition.HDR_MODE_TONE_MAP_HDR_TO_SDR_USING_OPEN_GL
            )
        }

        val videoSettings =
            VideoEncoderSettings.Builder()
                .setBitrate(deliveryBitrate)
                // The delivery copies deliberately request fixed-rate output.
                // A device may decline this in its codec path; any export
                // failure leaves the CameraX master untouched.
                .setBitrateMode(MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_CBR)
                .setiFrameIntervalSeconds(2f)
                .build()
        val audioSettings =
            AudioEncoderSettings.Builder()
                .setBitrate(audioBitrate)
                .build()
        val encoderFactory =
            DefaultEncoderFactory.Builder(this)
                .setRequestedVideoEncoderSettings(videoSettings)
                .setRequestedAudioEncoderSettings(audioSettings)
                .build()

        val listener =
            object : Transformer.Listener {
                override fun onCompleted(
                    composition: Composition,
                    result: ExportResult
                ) {
                    additiveDeliveryTransformer = null

                    Thread {
                        try {
                            val formatVerification =
                                verifyAdditiveDelivery(
                                    temp = temp,
                                    expectedBitrateBps = deliveryBitrate
                                )
                            val verification = if (isStatus) formatVerification else {
                                val fps = TikTokPicture.savedFps(applicationContext, Uri.fromFile(temp))
                                val measured = fps?.let { String.format(Locale.US, "%.2f fps", it) } ?: "fps unavailable"
                                "$formatVerification • $measured"
                            }
                            val deliveryUri =
                                publishAdditiveDelivery(
                                    temp = temp,
                                    folder = outputFolder,
                                    filePrefix = if(isStatus) outputPrefix else outputPrefix + if(request.flowerColour) "_FLOWER" else "_NATURAL"
                                )

                            temp.delete()
                            additiveDeliveryExportActive = false

                            runOnUiThread {
                                if (::statusView.isInitialized) {
                                    statusView.text = "$friendlyName READY"
                                    statusView.setTextColor(request.profile.chromeAccentColor)
                                }
                                if (!isStatus && studioPrefs.getString("original",null)==request.inputUri.toString()) {
                                    studioPrefs.edit().putString("ready",deliveryUri.toString())
                                        .putString("readyLook",if(request.flowerColour) "Flower" else "Natural").apply()
                                }
                                toast("$friendlyName READY • $verification")
                                if (isStatus) {
                                    offerWhatsAppStatusShare(deliveryUri)
                                }
                                startNextAdditiveDelivery()
                            }
                        } catch (_: Exception) {
                            additiveDeliveryExportActive = false
                            temp.delete()
                            runOnUiThread {
                                if (::statusView.isInitialized) {
                                    statusView.text = "$friendlyName EXPORT ERROR"
                                    statusView.setTextColor(DevelopUgandaFivemods8Theme.warning)
                                }
                                toast("$friendlyName copy failed • original video is safe")
                                startNextAdditiveDelivery()
                            }
                        }
                    }.start()
                }

                override fun onError(
                    composition: Composition,
                    result: ExportResult,
                    exception: ExportException
                ) {
                    additiveDeliveryTransformer = null
                    additiveDeliveryExportActive = false
                    temp.delete()
                    runOnUiThread {
                        if (::statusView.isInitialized) {
                            statusView.text = "$friendlyName EXPORT ERROR"
                            statusView.setTextColor(DevelopUgandaFivemods8Theme.warning)
                        }
                        toast("$friendlyName copy failed • original video is safe")
                        startNextAdditiveDelivery()
                    }
                }
            }

        additiveDeliveryTransformer =
            Transformer.Builder(this)
                .setEncoderFactory(encoderFactory)
                .setVideoMimeType(MimeTypes.VIDEO_H264)
                .setAudioMimeType(MimeTypes.AUDIO_AAC)
                .addListener(listener)
                .build()
                .also { transformer ->
                    transformer.start(compositionBuilder.build(), temp.absolutePath)
                }
    }

    private fun f12DeliveryIdentityOverlay(profile: DevelopUgandaModeProfile): Media3OverlayEffect {
        val identity = DevelopUgandaFivemods12Identity.forPage(profile.page)
        val label = SpannableString(identity.burnLabel).apply {
            setSpan(ForegroundColorSpan(Color.WHITE), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(BackgroundColorSpan(Color.argb(184, 0, 0, 0)), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(TypefaceSpan("sans-serif-medium"), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(AbsoluteSizeSpan(28, true), 0, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        return Media3OverlayEffect(
            listOf(
                TextOverlay.createStaticTextOverlay(
                    label,
                    StaticOverlaySettings.Builder()
                        .setBackgroundFrameAnchor(-0.92f, -0.88f)
                        .setOverlayFrameAnchor(-1f, -1f)
                        .setScale(0.72f, 0.72f)
                        .build(),
                ),
            ),
        )
    }

    private fun verifyAdditiveDelivery(
        temp: File,
        expectedBitrateBps: Int
    ): String {
        if (!temp.exists() || temp.length() <= 0L) {
            error("Delivery output is empty")
        }

        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(temp.absolutePath)
            val width =
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                    ?.toIntOrNull()
                    ?: 0
            val height =
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                    ?.toIntOrNull()
                    ?: 0
            val bitrate =
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
                    ?.toLongOrNull()
                    ?: 0L

            val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            val portrait = if (isTikTokCam()) TikTokPicture.portraitRaster(width, height, rotation)
                else width == 1080 && height == 1920
            if (!portrait) {
                error("Unexpected portrait dimensions ${width}×${height}")
            }

            val floor = (expectedBitrateBps * 0.45).toLong()
            val ceiling = (expectedBitrateBps * 1.55).toLong() + 1_000_000L
            if (bitrate !in floor..ceiling) {
                error("Unexpected delivery bitrate $bitrate")
            }

            String.format(
                Locale.US,
                "1080×1920 • %.1f Mbps • H.264/AAC",
                bitrate / 1_000_000.0
            )
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun publishAdditiveDelivery(
        temp: File,
        folder: String,
        filePrefix: String
    ): Uri {
        val stamp =
            SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val identityPrefix = DevelopUgandaFivemods12Identity.prefixedStem(
            currentCameraPage(),
            filePrefix,
        )
        val values =
            ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, "${identityPrefix}_${stamp}.mp4")
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, folder)
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
            }

        val uri =
            contentResolver.insert(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                values
            ) ?: error("Could not create delivery video")

        try {
            contentResolver.openOutputStream(uri, "w")?.use { output ->
                FileInputStream(temp).use { input ->
                    input.copyTo(output, 1024 * 1024)
                }
            } ?: error("Could not write delivery video")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                contentResolver.update(
                    uri,
                    ContentValues().apply {
                        put(MediaStore.Video.Media.IS_PENDING, 0)
                    },
                    null,
                    null
                )
            }
            return uri
        } catch (failure: Exception) {
            runCatching { contentResolver.delete(uri, null, null) }
            throw failure
        }
    }

    private fun offerWhatsAppStatusShare(uri: Uri) {
        AlertDialog.Builder(this)
            .setTitle("STATUS COPY READY")
            .setMessage("Share the separate Status-ready copy to WhatsApp. Your clean original remains in the gallery.")
            .setNegativeButton("LATER", null)
            .setPositiveButton("SHARE") { _, _ ->
                val share =
                    Intent(Intent.ACTION_SEND).apply {
                        type = "video/mp4"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        setPackage("com.whatsapp")
                    }

                try {
                    startActivity(share)
                } catch (_: Exception) {
                    startActivity(
                        Intent.createChooser(
                            share.setPackage(null),
                            "Share Status-ready video"
                        )
                    )
                }
            }
            .show()
    }

    private fun verifyAutomaticSocialMaster(
        temp: File
    ): String {
        if (
            !temp.exists() ||
            temp.length() <=
                0L
        ) {
            error(
                "SM output is empty"
            )
        }

        val retriever =
            MediaMetadataRetriever()

        return try {
            retriever.setDataSource(
                temp.absolutePath
            )

            val width =
                retriever.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH
                )
                    ?.toIntOrNull()
                    ?: 0

            val height =
                retriever.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT
                )
                    ?.toIntOrNull()
                    ?: 0

            val totalBitrate =
                retriever.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_BITRATE
                )
                    ?.toLongOrNull()
                    ?: 0L

            if (
                width !=
                    1080 ||
                height !=
                    1920
            ) {
                error(
                    "Unexpected SM dimensions ${width}×${height}"
                )
            }

            if (
                totalBitrate >
                    21_600_000L
            ) {
                error(
                    "SM bitrate remained too close to original"
                )
            }

            if (
                totalBitrate <
                    4_000_000L
            ) {
                error(
                    "SM bitrate unexpectedly low"
                )
            }

            val mbps =
                String.format(
                    Locale.US,
                    "%.1f",
                    totalBitrate /
                        1_000_000.0
                )

            "1080×1920 • $mbps Mbps"
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun publishAutomaticSocialMaster(
        temp: File
    ): Uri {
        val stamp =
            SimpleDateFormat(
                "yyyyMMdd_HHmmss",
                Locale.US
            ).format(
                Date()
            )

        val name =
            DevelopUgandaFivemods12Identity.forPage(currentCameraPage()).code +
                "_DEVELOP_UGANDA_V222_SM_POST_" +
                stamp +
                ".mp4"

        val values =
            ContentValues().apply {
                put(
                    MediaStore.Video.Media.DISPLAY_NAME,
                    name
                )

                put(
                    MediaStore.Video.Media.MIME_TYPE,
                    "video/mp4"
                )

                if (
                    Build.VERSION.SDK_INT >=
                        Build.VERSION_CODES.Q
                ) {
                    put(
                        MediaStore.Video.Media.RELATIVE_PATH,
                        "Movies/develop.uganda/SM Posts"
                    )

                    put(
                        MediaStore.Video.Media.IS_PENDING,
                        1
                    )
                }
            }

        val uri =
            contentResolver.insert(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                values
            ) ?: error(
                "Could not create SM Posts video"
            )

        try {
            contentResolver.openOutputStream(
                uri,
                "w"
            )?.use { output ->
                FileInputStream(
                    temp
                ).use { input ->
                    input.copyTo(
                        output,
                        1024 * 1024
                    )
                }
            } ?: error(
                "Could not write SM Posts video"
            )

            if (
                Build.VERSION.SDK_INT >=
                    Build.VERSION_CODES.Q
            ) {
                contentResolver.update(
                    uri,
                    ContentValues().apply {
                        put(
                            MediaStore.Video.Media.IS_PENDING,
                            0
                        )
                    },
                    null,
                    null
                )
            }

            return uri
        } catch (
            e: Exception
        ) {
            try {
                contentResolver.delete(
                    uri,
                    null,
                    null
                )
            } catch (_: Exception) {
            }

            throw e
        }
    }


    private var helpers102=false
    private fun startHelpers102(){
        if(helpers102||isFinishing||isDestroyed||!cameraActivityResumed)return
        helpers102=true
        startAutoViewDescription()
        startShotAssistLoop()
    }
    private fun startAutoViewDescription() {
        if (
            ::autoViewLabeler.isInitialized
        ) {
            return
        }

        autoViewLabeler =
            ImageLabeling.getClient(
                ImageLabelerOptions.Builder()
                    .setConfidenceThreshold(
                        0.62f
                    )
                    .build()
            )

        uiHandler.removeCallbacks(
            autoViewRunnable
        )

        uiHandler.postDelayed(
            autoViewRunnable,
            1700L
        )
    }

    private fun analyzeAutoViewFrame() {
        if (
            autoViewBusy ||
            !::previewView.isInitialized ||
            previewView.width <= 0 ||
            previewView.height <= 0
        ) {
            return
        }

        val bitmap =
            try {
                previewView.bitmap
            } catch (_: Exception) {
                null
            } ?: return

        autoViewBusy =
            true

        autoViewLabeler.process(
            InputImage.fromBitmap(
                bitmap,
                0
            )
        )
            .addOnSuccessListener {
                    labels ->
                val top =
                    labels
                        .sortedByDescending {
                            it.confidence
                        }
                        .filter {
                            it.confidence >= 0.62f
                        }
                        .take(3)
                        .map {
                            it.text.trim()
                        }
                        .filter {
                            it.isNotBlank()
                        }

                autoViewSummary =
                    if (
                        top.isEmpty()
                    ) {
                        "AUTO VIEW • scene not confidently identified"
                    } else {
                        "AUTO VIEW • likely " +
                            top.joinToString(
                                " • "
                            )
                    }

                if (
                    ::autoViewDescriptionView.isInitialized
                ) {
                    autoViewDescriptionView.text =
                        autoViewSummary
                }
            }
            .addOnFailureListener {
                autoViewSummary =
                    "AUTO VIEW • analysing scene"

                if (
                    ::autoViewDescriptionView.isInitialized
                ) {
                    autoViewDescriptionView.text =
                        autoViewSummary
                }
            }
            .addOnCompleteListener {
                autoViewBusy =
                    false
            }
    }

    private fun createIntegrityRecord(
        videoUri: Uri,
        finishedUtc: String
    ) {
        if (
            !integrityEnabled
        ) {
            return
        }

        val reportIdSnapshot =
            reportId
        val reporterSnapshot =
            reporterDisplayName()
        val storySnapshot =
            storyDisplayId()
        val startSnapshot =
            recordStartUtc
        val baseSnapshot =
            baseName
        val latSnapshot =
            lat
        val lonSnapshot =
            lon
        val altSnapshot =
            alt
        val accSnapshot =
            accuracy
        val qualitySnapshot =
            qualityModes[
                qualityIndex
            ]

        val modePurposeSnapshot =
            reportModePurposeLabel()

        val autoDirectorSnapshot =
            autoDirectorStateText()

        val cameraExperienceIdSnapshot =
            cameraExperienceId

        val cameraExperienceLabelSnapshot =
            cameraExperienceDisplayName()

        val sceneSnapshot =
            sceneModes[
                sceneIndex
            ]
        val lookSnapshot =
            lookModes[
                lookIndex
            ]

        val colorProfileSnapshot =
            v229ColorResolved().statusLabel()

        val thermalSnapshot =
            thermalStateLabel()

        val cameraPageSnapshot =
            currentCameraPage()

        Thread {
            try {
                val digest =
                    MessageDigest.getInstance(
                        "SHA-256"
                    )

                contentResolver
                    .openInputStream(
                        videoUri
                    )
                    ?.use { input ->
                        val buffer =
                            ByteArray(
                                256 * 1024
                            )

                        while (true) {
                            val read =
                                input.read(
                                    buffer
                                )

                            if (read <= 0) {
                                break
                            }

                            digest.update(
                                buffer,
                                0,
                                read
                            )
                        }
                    }
                    ?: error(
                        "Unable to read final video"
                    )

                val sha256 =
                    digest.digest()
                        .joinToString(
                            ""
                        ) {
                            "%02x".format(
                                Locale.US,
                                it
                            )
                        }

                val json =
                    JSONObject().apply {
                        put(
                            "schema",
                            "develop.uganda.report.integrity.v1"
                        )
                        put(
                            "app_version",
                            "V259 PRO CAM"
                        )
                        put(
                            "camera_engine",
                            "V217 FULL FRAME HUD + V221 SHOT FINDER"
                        )
                        put(
                            "camera_modules",
                            "V204,V205,V206,V207,V208,V209,V210,V211,V212,V213,V214,V215,V216,V217"
                        )
                        put(
                            "report_id",
                            reportIdSnapshot
                        )
                        put(
                            "reporter",
                            reporterSnapshot
                        )
                        put(
                            "story_id",
                            storySnapshot
                        )
                        put(
                            "filename",
                            "$baseSnapshot.mp4"
                        )
                        put(
                            "record_start_utc",
                            startSnapshot
                        )
                        put(
                            "record_end_utc",
                            finishedUtc
                        )
                        put(
                            "sha256",
                            sha256
                        )
                        put(
                            "quality_mode",
                            qualitySnapshot
                        )
                        put(
                            "mode_purpose",
                            modePurposeSnapshot
                        )
                        put(
                            "auto_director",
                            autoDirectorSnapshot
                        )
                        put(
                            "camera_experience_id",
                            cameraExperienceIdSnapshot
                        )
                        put(
                            "camera_experience_label",
                            cameraExperienceLabelSnapshot
                        )
                        put(
                            "scene",
                            sceneSnapshot
                        )
                        put(
                            "look",
                            lookSnapshot
                        )
                        put(
                            "color_profile",
                            colorProfileSnapshot
                        )
                        put(
                            "latitude",
                            latSnapshot
                        )
                        put(
                            "longitude",
                            lonSnapshot
                        )
                        put(
                            "altitude_m",
                            altSnapshot
                        )
                        put(
                            "gps_accuracy_m",
                            accSnapshot
                        )
                        put(
                            "thermal_status",
                            thermalSnapshot
                        )
                        put(
                            "note",
                            "SHA-256 identifies this finalized file; it is not a digital signature or proof of authorship."
                        )
                    }

                saveIntegrityJson(
                    "${baseSnapshot}_INTEGRITY.json",
                    json.toString(
                        2
                    )
                )

                DevelopUgandaSealRegistry.register(
                    this,
                    videoUri,
                    baseSnapshot,
                    sha256,
                    finishedUtc,
                    cameraPageSnapshot,
                    "${baseSnapshot}_INTEGRITY.json"
                )

                runOnUiThread {
                    toast(
                        "Integrity SHA-256 saved"
                    )
                }
            } catch (e: Exception) {
                runOnUiThread {
                    toast(
                        "Integrity record failed"
                    )
                }
            }
        }.start()
    }

    private fun saveIntegrityJson(
        fileName: String,
        content: String
    ) {
        if (
            Build.VERSION.SDK_INT >=
            Build.VERSION_CODES.Q
        ) {
            val values =
                ContentValues().apply {
                    put(
                        MediaStore.Downloads.DISPLAY_NAME,
                        fileName
                    )
                    put(
                        MediaStore.Downloads.MIME_TYPE,
                        "application/json"
                    )
                    put(
                        MediaStore.Downloads.RELATIVE_PATH,
                        "Download/develop.uganda/Integrity"
                    )
                }

            val uri =
                contentResolver.insert(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    values
                )
                    ?: error(
                        "Could not create integrity file"
                    )

            contentResolver
                .openOutputStream(
                    uri
                )
                ?.use {
                    it.write(
                        content.toByteArray(
                            Charsets.UTF_8
                        )
                    )
                }
                ?: error(
                    "Could not write integrity file"
                )
        } else {
            val dir =
                File(
                    getExternalFilesDir(
                        Environment.DIRECTORY_DOCUMENTS
                    ),
                    "develop.uganda/Integrity"
                )

            dir.mkdirs()

            FileOutputStream(
                File(
                    dir,
                    fileName
                )
            ).use {
                it.write(
                    content.toByteArray(
                        Charsets.UTF_8
                    )
                )
            }
        }
    }

    private fun applyAdaptiveReportPreviewTypography() {
        val widthDp =
            resources.configuration
                .screenWidthDp

        val scale =
            reportHudScales[
                reportHudSizeIndex
            ]

        val brandSize =
            when {
                widthDp <= 360 ->
                    11.5f

                widthDp <= 420 ->
                    12.8f

                else ->
                    13.8f
            } *
                scale

        val rowSize =
            when {
                widthDp <= 360 ->
                    5.2f

                widthDp <= 420 ->
                    5.7f

                else ->
                    6.1f
            } *
                scale

        previewBrandView.textSize =
            brandSize

        previewTagView.textSize =
            rowSize +
                0.8f

        listOf(
            previewIdentityView,
            previewClockView,
            previewModeView,
            previewPlaceView,
            previewGpsView,
            previewNavView,
            previewSystemView,
            previewHealthView
        ).forEach {
            it.textSize =
                rowSize
        }
    }

    private fun toggleReportCleanMode() {
        cleanModeEnabled =
            !cleanModeEnabled

        cleanModeButton.text =
            "CLEAN ▾\n" +
                if (cleanModeEnabled) {
                    "ON"
                } else {
                    "OFF"
                }

        cleanModeButton.isSelected =
            cleanModeEnabled

        if (
            cleanModeEnabled
        ) {
            listOf(
                modeRow,
                identityRow,
                reportToolsRow,
                reportAdvancedRow,
                reportDisplayRow,
                reportOutputRow,
                reportDirectorRow,
                zoomRow,
                exposureRow
            ).forEach {
                it.visibility = View.GONE
            }

            settingsSummaryView.visibility =
                View.GONE

            previewIdentityView.visibility =
                View.GONE

            previewModeView.visibility =
                View.GONE

            previewPlaceView.visibility =
                View.GONE

            previewGpsView.visibility =
                View.GONE

            previewNavView.visibility =
                View.GONE

            previewSystemView.visibility =
                View.GONE

            previewClockView.visibility =
                View.VISIBLE

            previewHealthView.visibility =
                View.VISIBLE

            actionRow.visibility =
                View.VISIBLE
        } else {
            setReportOperatorControlsHidden(
                false
            )

            listOf(
                previewIdentityView,
                previewClockView,
                previewModeView,
                previewPlaceView,
                previewGpsView,
                previewNavView,
                previewSystemView,
                previewHealthView
            ).forEach {
                it.visibility =
                    View.VISIBLE
            }
        }

        toast(
            if (cleanModeEnabled) {
                "Clean operator mode"
            } else {
                "Full report controls"
            }
        )
    }

    private data class FieldPreflight(
        val critical: List<String>,
        val warnings: List<String>,
        val ready: List<String>
    )

    private fun shotQualityWarnings(): List<String> {
        val warnings =
            mutableListOf<String>()

        ambientLux?.let {
            if (
                it <
                    25f
            ) {
                warnings.add(
                    "TOO DARK"
                )
            }
        }

        if (
            v254AudioClipWarningEnabled() &&
            recording !=
                null &&
            audioPeakAmplitude >=
                0.90
        ) {
            warnings.add(
                "MIC CLIPPING"
            )
        }


        if (
            v255AudioHeadroomEnabled() &&
            recording != null &&
            v255AudioPeakDbfs() > v255AudioHeadroomTargetDb().toDouble() &&
            audioPeakAmplitude < 0.90
        ) {
            warnings.add(
                "AUDIO HEADROOM"
            )
        }

        if (
            cameraShakeScore >
                22f
        ) {
            warnings.add(
                "SHAKE HIGH"
            )
        }

        phoneRollDeg?.let {
            if (
                kotlin.math.abs(
                    it
                ) >
                    3.0f
            ) {
                warnings.add(
                    "HORIZON OFF"
                )
            }
        }

        if (
            isThermalSevereOrWorse()
        ) {
            warnings.add(
                "THERMAL RISK"
            )
        }

        freeStorageGb()?.let {
            if (
                v254StorageGuardEnabled() &&
                it <= v254StorageThresholdGb().toLong()
            ) {
                warnings.add(
                    "STORAGE LOW"
                )
            }
        }

        val gpsAge =
            if (
                lastGpsUpdateMs >
                    0L
            ) {
                System.currentTimeMillis() -
                    lastGpsUpdateMs
            } else {
                Long.MAX_VALUE
            }

        if (
            accuracy ==
                null ||
            (
                accuracy ?: 999f
                ) >
                50f ||
            gpsAge >
                10_000L
        ) {
            warnings.add(
                "GPS WEAK"
            )
        }

        if (
            focusAttempted &&
            focusSuccessful ==
                false
        ) {
            warnings.add(
                "SUBJECT NOT FOCUSED"
            )
        }

        return warnings.distinct()
    }

    private fun updateShotQualityGuard() {
        if (
            !::shotQualityGuardView.isInitialized
        ) {
            return
        }

        val warnings =
            shotQualityWarnings()

        if (recording != null) {
            recordingWarningsSeen.addAll(
                warnings
            )
        }

        shotQualityGuardView.text =
            if (
                warnings.isEmpty()
            ) {
                "SHOT GUARD • READY"
            } else {
                "SHOT GUARD • " +
                    warnings.joinToString(
                        " • "
                    )
            }

        shotQualityGuardView.setTextColor(
            if (
                warnings.isEmpty()
            ) {
                DevelopUgandaFivemods8Theme.contentDim
            } else if (
                warnings.any {
                    it ==
                        "MIC CLIPPING" ||
                    it ==
                        "THERMAL RISK"
                }
            ) {
                DevelopUgandaFivemods8Theme.accent
            } else {
                DevelopUgandaFivemods8Theme.accent
            }
        )
    }

    private fun fieldPreflight(): FieldPreflight {
        val critical =
            mutableListOf<String>()

        val warnings =
            mutableListOf<String>()

        val ready =
            mutableListOf<String>()

        if (
            camera ==
                null
        ) {
            critical.add(
                "CAMERA NOT READY"
            )
        } else {
            ready.add(
                "CAM READY"
            )
        }

        val storage =
            freeStorageGb()

        when {
            storage ==
                null ->
                    warnings.add(
                        "SPACE UNKNOWN"
                    )

            storage <=
                1L ->
                    critical.add(
                        "STORAGE CRITICAL ${storage}GB"
                    )

            v260StorageReservationOn &&
            storage <= v260StorageReserveGbState.toLong() ->
                    critical.add(
                        "PROJECT STORAGE RESERVE ${v260StorageReserveGbState}GB • FREE ${storage}GB"
                    )

            v254StorageGuardEnabled() &&
            storage <= maxOf(v254StorageThresholdGb(), v260StorageReserveGbState + 2).toLong() ->
                    warnings.add(
                        "STORAGE LOW ${storage}GB • RESERVE ${v260StorageReserveGbState}GB"
                    )

            else ->
                ready.add(
                    "SPACE ${storage}GB"
                )
        }

        val battery =
            batteryPct()

        when {
            battery ==
                null ->
                    warnings.add(
                        "BATTERY UNKNOWN"
                    )

            battery <=
                3 ->
                    critical.add(
                        "BATTERY CRITICAL $battery%"
                    )

            battery <=
                10 ->
                    warnings.add(
                        "BATTERY LOW $battery%"
                    )

            else ->
                ready.add(
                    "BATTERY $battery%"
                )
        }

        val v260ThermalWarnAt =
            when (v260ThermalStrategyState) {
                "ENDURANCE" -> PowerManager.THERMAL_STATUS_MODERATE
                "QUALITY FIRST" -> PowerManager.THERMAL_STATUS_CRITICAL
                else -> PowerManager.THERMAL_STATUS_SEVERE
            }

        if (
            Build.VERSION.SDK_INT >=
                Build.VERSION_CODES.Q &&
            thermalStatus >=
                PowerManager.THERMAL_STATUS_CRITICAL
        ) {
            warnings.add(
                "THERMAL ${thermalStateLabel()} • ANDROID MAY LIMIT CAPTURE"
            )
        } else if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            thermalStatus >= v260ThermalWarnAt
        ) {
            warnings.add(
                "THERMAL ${thermalStateLabel()} • ${v260ThermalStrategyState}"
            )
        } else {
            ready.add(
                "THERMAL ${thermalStateLabel()} • ${v260ThermalStrategyState}"
            )
        }

        val micReady =
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO
            ) ==
                PackageManager.PERMISSION_GRANTED

        if (
            micReady
        ) {
            ready.add(
                "MIC OK"
            )
        } else {
            warnings.add(
                "MIC OFF"
            )
        }

        val gpsAge =
            if (
                lastGpsUpdateMs >
                    0L
            ) {
                System.currentTimeMillis() -
                    lastGpsUpdateMs
            } else {
                Long.MAX_VALUE
            }

        if (
            accuracy !=
                null &&
            (
                accuracy ?: 999f
                ) <=
                50f &&
            gpsAge <=
                10_000L
        ) {
            ready.add(
                "GPS FIX"
            )
        } else {
            warnings.add(
                "GPS WEAK"
            )
        }

        if (
            isSocialMediaCamera()
        ) {
            if (
                automaticSocialExportActive
            ) {
                warnings.add(
                    "SOCIAL EXPORT BUSY"
                )
            } else {
                ready.add(
                    "SOCIAL MASTER READY"
                )
            }
        }

        shotQualityWarnings()
            .filterNot {
                it in
                    setOf(
                        "STORAGE LOW",
                        "GPS WEAK",
                        "THERMAL RISK"
                    )
            }
            .forEach {
                if (
                    it !in
                        warnings
                ) {
                    warnings.add(
                        it
                    )
                }
            }

        return FieldPreflight(
            critical =
                critical.distinct(),
            warnings =
                warnings.distinct(),
            ready =
                ready.distinct()
        )
    }

    private fun runFieldPreflightBeforeRecording(): Boolean {
        if (!v254PreflightEnabled() && !v259SmartRecordCheckOn) {
            return true
        }

        if (
            preflightApprovedOnce
        ) {
            preflightApprovedOnce =
                false
            return true
        }

        val result =
            fieldPreflight()

        val readyText =
            result.ready.joinToString(
                " • "
            )

        if (
            result.critical.isEmpty() &&
            !RecordPressure9721.needsPrompt(result.warnings)
        ) {
            if (
                ::shotQualityGuardView.isInitialized
            ) {
                shotQualityGuardView.text =
                    if(result.warnings.isEmpty())"PREFLIGHT GOOD • $readyText" else result.warnings.joinToString(" • ")
                shotQualityGuardView.setTextColor(
                    DevelopUgandaFivemods8Theme.contentDim
                )
            }

            return true
        }

        if (
            result.critical.isNotEmpty()
        ) {
            AlertDialog.Builder(
                this
            )
                .setTitle(
                    "RECORDING PREFLIGHT • BLOCKED"
                )
                .setMessage(
                    buildString {
                        append(
                            "Critical condition:\n"
                        )

                        result.critical.forEach {
                            append(
                                "• $it\n"
                            )
                        }

                        if (
                            result.warnings.isNotEmpty()
                        ) {
                            append(
                                "\nWarnings:\n"
                            )

                            result.warnings.forEach {
                                append(
                                    "• $it\n"
                                )
                            }
                        }

                        append(
                            "\nReady: $readyText"
                        )
                    }
                )
                .setNegativeButton(
                    "CANCEL",
                    null
                )
                .setPositiveButton(
                    "EMERGENCY RECORD"
                ) { _, _ ->
                    preflightApprovedOnce = true
                    toggleRecording()
                }
                .show()

            return false
        }

        AlertDialog.Builder(
            this
        )
            .setTitle(
                "FIELD RECORDING PREFLIGHT"
            )
            .setMessage(
                buildString {
                    append(
                        "Warnings:\n"
                    )

                    result.warnings.forEach {
                        append(
                            "• $it\n"
                        )
                    }

                    append(
                        "\nReady: $readyText"
                    )
                }
            )
            .setNegativeButton(
                "CANCEL",
                null
            )
            .setPositiveButton(
                "RECORD ANYWAY"
            ) { _, _ ->
                preflightApprovedOnce =
                    true
                toggleRecording()
            }
            .show()

        return false
    }

    private fun recordingJournalPrefs() =
        duSharedPreferences(
            "develop_uganda_recording_recovery",
            Context.MODE_PRIVATE
        )

    private fun markRecordingJournalStarted() {
        if (!v254RecoveryJournalEnabled()) return
        recordingJournalPrefs()
            .edit()
            .putBoolean(
                "active",
                true
            )
            .putBoolean(
                "incomplete",
                false
            )
            .putString(
                "base_name",
                baseName
            )
            .putString(
                "report_id",
                reportId
            )
            .putString(
                "camera",
                cameraExperienceShortLabel()
            )
            .putString(
                "started_utc",
                recordStartUtc
            )
            .apply()
    }

    private fun markRecordingJournalFinished(
        hadError: Boolean
    ) {
        if (!v254RecoveryJournalEnabled()) return
        recordingJournalPrefs()
            .edit()
            .putBoolean(
                "active",
                false
            )
            .putBoolean(
                "incomplete",
                hadError
            )
            .putString(
                "last_result",
                if (
                    hadError
                ) {
                    "INCOMPLETE"
                } else {
                    "FINALIZED"
                }
            )
            .apply()
    }

    private fun showRecordingRecoveryNoticeIfNeeded() {
        val recoveredSegments = runCatching {
            DevelopUgandaCrashSafeTake.recoverOnLaunch(this)
        }.getOrElse { failure ->
            DevelopUgandaV276RecordingSafety.addEvent(
                this,
                "SEGMENT RECOVERY READ FAILED • ${failure.javaClass.simpleName}",
            )
            emptyList()
        }
        val recoveredAudio = runCatching {
            DevelopUgandaV272FieldSoundContinuity.recoverSafetyFragments(this)
        }.getOrElse { failure ->
            listOf("SAFETY AUDIO RECOVERY FAILED • ${failure.javaClass.simpleName}")
        }
        if (!v254RecoveryJournalEnabled() && recoveredSegments.isEmpty() && recoveredAudio.isEmpty()) return
        val prefs =
            recordingJournalPrefs()

        val active =
            prefs.getBoolean(
                "active",
                false
            )

        val incomplete =
            prefs.getBoolean(
                "incomplete",
                false
            )

        if (
            !active &&
            !incomplete &&
            recoveredSegments.isEmpty() &&
            recoveredAudio.isEmpty()
        ) {
            return
        }

        val name =
            prefs.getString(
                "base_name",
                "--"
            ) ?: "--"

        val cameraName =
            prefs.getString(
                "camera",
                "--"
            ) ?: "--"

        val started =
            prefs.getString(
                "started_utc",
                "--"
            ) ?: "--"

        val itemFound =
            name != "--" &&
            try {
                contentResolver.query(
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                    arrayOf(
                        MediaStore.Video.Media._ID
                    ),
                    "${MediaStore.Video.Media.DISPLAY_NAME} LIKE ?",
                    arrayOf(
                        "$name%"
                    ),
                    "${MediaStore.Video.Media.DATE_ADDED} DESC"
                )?.use {
                    it.moveToFirst()
                } ?: false
            } catch (_: Exception) {
                false
            }

        AlertDialog.Builder(
            this
        )
            .setTitle(
                "RECOVERED / INCOMPLETE CLIP"
            )
            .setMessage(
                buildString {
                    append(
                        "The previous recording session did not reach a clean completion record.\n\n"
                    )
                    append(
                        "CAMERA • $cameraName\n"
                    )
                    append(
                        "START • $started\n"
                    )
                    append(
                        "FILE • $name.mp4\n\n"
                    )
                    append(
                        if (
                            itemFound
                        ) {
                            "A Gallery item with this name exists. Inspect/play it before relying on it. develop.uganda does not claim a damaged MP4 was repaired."
                        } else {
                            "No matching Gallery item was confirmed. The recovery journal preserves the recording identity so the loss is not silent."
                        }
                    )
                    if (recoveredSegments.isNotEmpty()) {
                        append("\n\nSEGMENT RECOVERY\n")
                        recoveredSegments.forEach { result ->
                            append("• ").append(result.message).append('\n')
                        }
                        append("Raw fragments are preserved. Recovery only creates separate copies.")
                    }
                    if (recoveredAudio.isNotEmpty()) {
                        append("\n\nSAFETY AUDIO RECOVERY\n")
                        recoveredAudio.forEach { result -> append("• ").append(result).append('\n') }
                    }
                }
            )
            .setNegativeButton(
                "KEEP NOTICE",
                null
            )
            .setPositiveButton(
                "ACKNOWLEDGE"
            ) { _, _ ->
                prefs.edit()
                    .putBoolean(
                        "active",
                        false
                    )
                    .putBoolean(
                        "incomplete",
                        false
                    )
                    .apply()
            }
            .show()
    }

    private fun loadV251ProAssistPreferences() {
        val prefs =
            duSharedPreferences(
                "develop_uganda_v251_pro_assist",
                Context.MODE_PRIVATE
            )

        v251CleanMasterRecord =
            DevelopUgandaV271LiveCoach.outputMode(this) ==
                DevelopUgandaV271LiveCoach.MODE_CLEAN

        v251FaceExposurePriority =
            prefs.getBoolean(
                "face_exposure",
                true
            )

        syncFieldFocusAssistant()
    }

    private fun syncFieldFocusAssistant() {
        shotAssistModeIndex = FieldFocusAssistant.mode(this)
        v251ProAssistEnabled = shotAssistModeIndex != DevelopUgandaShotAssistView.MODE_OFF
        if (::shotAssistView.isInitialized) {
            shotAssistView.updateFocusStyle()
            markStudioFocus(studioFocusAssist)
        }
        if (::assistButton.isInitialized) {
            assistButton.text = "ASSIST ▾" + System.lineSeparator() + shotAssistModeLabels[shotAssistModeIndex]
            assistButton.isSelected = v251ProAssistEnabled
        }
    }

    private fun saveV251ProAssistPreferences() {
        duSharedPreferences(
            "develop_uganda_v251_pro_assist",
            Context.MODE_PRIVATE
        )
            .edit()
            .putInt("monitor_mode", shotAssistModeIndex)
            .putBoolean(
                "clean_master",
                v251CleanMasterRecord
            )
            .putBoolean(
                "face_exposure",
                v251FaceExposurePriority
            )
            .putBoolean(
                "pro_assist",
                v251ProAssistEnabled
            )
            .apply()
    }

    internal fun v251ToggleProAssist(): String {
        v251ProAssistEnabled =
            !v251ProAssistEnabled

        shotAssistModeIndex =
            if (v251ProAssistEnabled) {
                DevelopUgandaShotAssistView.MODE_BOTH
            } else {
                DevelopUgandaShotAssistView.MODE_OFF
            }

        if (::shotAssistView.isInitialized) {
            shotAssistView.setAssistMode(
                shotAssistModeIndex
            )
        }

        if (::assistButton.isInitialized) {
            assistButton.text =
                "ASSIST ▾\n${shotAssistModeLabels[shotAssistModeIndex]}"

            assistButton.isSelected =
                v251ProAssistEnabled
        }

        saveV251ProAssistPreferences()

        val message =
            if (v251ProAssistEnabled) {
                "V251 PRO ASSIST ON • PEAK + ZEBRA • SCREEN ONLY"
            } else {
                "V251 PRO ASSIST OFF"
            }

        toast(message)
        return message
    }

    internal fun v251ToggleCleanMaster(): String {
        val next =
            if (DevelopUgandaV271LiveCoach.outputMode(this) == DevelopUgandaV271LiveCoach.MODE_CLEAN) {
                DevelopUgandaV271LiveCoach.MODE_REPORTER
            } else {
                DevelopUgandaV271LiveCoach.MODE_CLEAN
            }
        return v271SetOutputMaster(next)
    }

    internal fun v251ToggleFaceExposurePriority(): String {
        v251FaceExposurePriority =
            !v251FaceExposurePriority

        saveV251ProAssistPreferences()

        val message =
            if (v251FaceExposurePriority) {
                "FACE EXPOSURE PRIORITY ON • AE/AWB FOLLOWS PRIMARY FACE"
            } else {
                "FACE EXPOSURE PRIORITY OFF"
            }

        toast(message)
        return message
    }

    internal fun v251ProAssistStatus(): String {
        return buildString {
            append(
                if (v251FaceExposurePriority) {
                    "FACE AE"
                } else {
                    "FACE OFF"
                }
            )
            append(" • ")
            append(
                if (v251CleanMasterRecord) {
                    "CLEAN MASTER"
                } else {
                    "BURN-IN"
                }
            )
            append(" • ")
            append(
                if (v251ProAssistEnabled) {
                    "PEAK+ZEBRA"
                } else {
                    "ASSIST READY"
                }
            )
        }
    }

    private fun v271RememberSettingChange(label: String) {
        if (recording != null) return
        val snapshot = JSONObject()
            .put("scene", sceneIndex)
            .put("look", lookIndex)
            .put("quality", qualityIndex)
            .put("capture", captureModeIndex)
            .put("shutter", v244ShutterAngle)
            .put("iso", v244Iso)
            .put("wb", v244WhiteBalanceIndex)
            .toString()
        v271SettingHistory.addFirst(label to snapshot)
        while (v271SettingHistory.size > 8) v271SettingHistory.removeLast()
    }

    internal fun v271UndoLastChange(): String {
        if (recording != null) return "STOP RECORDING BEFORE UNDO"
        val item = v271SettingHistory.pollFirst() ?: return "NO CAMERA CHANGE TO UNDO"
        return try {
            val json = JSONObject(item.second)
            sceneIndex = json.optInt("scene", sceneIndex).coerceIn(0, sceneModes.lastIndex)
            lookIndex = json.optInt("look", lookIndex).coerceIn(0, lookModes.lastIndex)
            qualityIndex = json.optInt("quality", qualityIndex).coerceIn(0, qualityModes.lastIndex)
            captureModeIndex = json.optInt("capture", captureModeIndex).coerceIn(0, captureModes.lastIndex)
            v244ShutterAngle = json.optInt("shutter", v244ShutterAngle)
            v244Iso = json.optInt("iso", v244Iso)
            v244WhiteBalanceIndex = json.optInt("wb", v244WhiteBalanceIndex).coerceIn(0, v244WhiteBalanceLabels.lastIndex)
            saveReportCameraPreferences()
            applyScenePreset()
            refreshHud()
            bindCamera()
            val message = "UNDO • ${item.first}"
            toast(message)
            message
        } catch (_: Exception) {
            "UNDO DATA INVALID"
        }
    }

    internal fun v271SettingsHistory(): String =
        if (v271SettingHistory.isEmpty()) "NO CHANGES YET" else v271SettingHistory.joinToString("\n") { "• ${it.first}" }

    internal fun v271SessionSummary(): String {
        val durationSec = (v255RecordedDurationNs / 1_000_000_000L).coerceAtLeast(0L)
        val mb = (v255RecordedBytes / 1_000_000L).coerceAtLeast(0L)
        return "LAST CLIP • ${durationSec}s • ${mb}MB\nSTORY CLIPS • ${DevelopUgandaV269StoryDeskStore.clipCount(this)}\n${v254FieldCapacity()}\nOUTPUT • ${v271OutputMaster()}"
    }

    internal fun v271OutputMaster(): String =
        DevelopUgandaV271LiveCoach.outputMode(this)

    internal fun v271SetOutputMaster(mode: String): String {
        val message = DevelopUgandaV271LiveCoach.setOutputMode(this, mode)
        v251CleanMasterRecord = DevelopUgandaV271LiveCoach.outputMode(this) == DevelopUgandaV271LiveCoach.MODE_CLEAN
        saveV251ProAssistPreferences()
        refreshHud()
        toast(
            when (DevelopUgandaV271LiveCoach.outputMode(this)) {
                DevelopUgandaV271LiveCoach.MODE_REPORTER -> "REPORTER MASTER • SELECTED REPORT / PROJECT / TIMECODE TAGS MAY BE BURNED IN"
                DevelopUgandaV271LiveCoach.MODE_BRANDED -> "BRANDED MASTER • SMALL develop.uganda BRAND BURN-IN"
                else -> "CLEAN MASTER • HUD STAYS SCREEN-ONLY"
            }
        )
        return message
    }

    internal fun v271ToggleCoachSetting(key: String, defaultValue: Boolean, label: String): String {
        val message = DevelopUgandaV271LiveCoach.toggle(this, key, defaultValue, label)
        toast(message)
        return message
    }

    internal fun v271CoachSetting(key: String, defaultValue: Boolean): Boolean =
        DevelopUgandaV271LiveCoach.bool(this, key, defaultValue)

    internal fun v271SetInterfaceLevel(value: String): String {
        val message = DevelopUgandaV271LiveCoach.setInterfaceLevel(this, value)
        toast(message)
        return message
    }

    internal fun v271InterfaceLevel(): String = DevelopUgandaV271LiveCoach.interfaceLevel(this)

    internal fun v271VerificationSummary(): String = DevelopUgandaV271LiveCoach.verificationSummary(this)

    internal fun v271ReadyStrip(): String {
        val battery = batteryPct() ?: -1
        val free = freeStorageGb() ?: -1L
        val thermalBad = thermalStatus >= PowerManager.THERMAL_STATUS_SEVERE
        val audioOk = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        var score = 100
        if (battery in 0..10) score -= 20
        if (free in 0..4) score -= 30
        if (thermalBad) score -= 35
        if (!audioOk) score -= 15
        val wb = v254WhiteBalanceLabel()
        return "READY ${score.coerceIn(0,100)}% • AUDIO ${if (audioOk) "OK" else "CHECK"} • ${v253QualityLabel()} • WB $wb • ${estimatedRecordingTimeText()}"
    }

    @Volatile private var coachAf95:Int?=null
    internal fun coachData95():String=buildString{
        if(freshIrisFrame()!=null){
            append("ISO "+(f9ActualIso?:"—")+"  /  "+(f9ActualShutterNs?.takeIf{it>0}?.let{"1/"+(1e9/it).roundToInt()+" s"}?:"—")+"   "+f9AwbReadout)
            append("\n"+v277LightingStatus())
        }else append("Waiting for a fresh camera reading")
        append("\n"+v273MotionStatus()+"\n"+v272AudioInputStatus())
        if(studioRecording())f9AudioPeakDbfs?.takeIf{it.isFinite()}?.let{append("   Peak "+it.roundToInt()+" dBFS")}
        else append("\n"+v272LastAudioTest())
    }
    internal fun focus952(point:Pair<Float,Float>?){
        if(::directorOverlayView.isInitialized)directorOverlayView.detail952.target=point
    }
    internal fun coachFraming95():Advice95?{
        if(freshIrisFrame()==null)return null
        if(SystemClock.elapsedRealtime()<movingFace32 && (f9ActualShutterNs?:0L)>5000000L && !studioRecording())
            return Advice95("Movement in frame","For a sharp photograph of a moving subject, try 1/250 s and add light if needed.","shutter",2,target="cam62_Monitor")
        if(::directorOverlayView.isInitialized)directorOverlayView.detail952.message(SystemClock.elapsedRealtime())?.let{
            return Advice95("Detail falling",it,"focus",2,target="cam62_AF")
        }
        if(coachAf95==android.hardware.camera2.CaptureResult.CONTROL_AF_STATE_NOT_FOCUSED_LOCKED ||
            coachAf95==android.hardware.camera2.CaptureResult.CONTROL_AF_STATE_PASSIVE_UNFOCUSED)
            return Advice95("Focus uncertain","Aim at an edge with good contrast and tap to refocus. Check the eyes at full size.","focus",2,target="cam62_AF")
        if(::directorOverlayView.isInitialized)directorOverlayView.headTop951?.let{(at,top)->
            if(SystemClock.elapsedRealtime()-at<1500L)Insights952.headroom(top,directorOverlayView.faces952,Guidance95.prefs(this).getBoolean("wide952",false))?.let{return Advice95("Headroom",it,"framing")}
        }
        if(SystemClock.elapsedRealtime()-v277LastFaceSeenMs<1800L){
            val y=v277PrimaryFaceY?:return null
            val x=v277PrimaryFaceX?:return null
            if(y<.16f||y>.72f||x<.14f||x>.86f)
                return Advice95("Check headroom","A face is close to the edge. Check space above the head and in the direction of the gaze.","framing")
        }
        return null
    }

    internal fun v271CoachSnapshot(): DevelopUgandaV271LiveCoach.CoachSnapshot {
        val free = freeStorageGb()
        if (free != null && free <= 4L) {
            return DevelopUgandaV271LiveCoach.CoachSnapshot("STORAGE", "STORAGE LOW • ${free}GB LEFT", "OPEN HEALTH")
        }
        val battery = batteryPct()
        if (battery != null && battery <= 10) {
            return DevelopUgandaV271LiveCoach.CoachSnapshot("BATTERY", "BATTERY LOW • ${battery}%", "OPEN HEALTH")
        }
        if (thermalStatus >= PowerManager.THERMAL_STATUS_SEVERE) {
            return DevelopUgandaV271LiveCoach.CoachSnapshot("THERMAL", "PHONE HOT • ${thermalStateLabel()}", "OPEN HEALTH")
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            return DevelopUgandaV271LiveCoach.CoachSnapshot("MIC_PERMISSION", "MICROPHONE PERMISSION OFF", "ENABLE MIC")
        }
        if (recording != null && DevelopUgandaV272FieldSoundContinuity.audioRouteChanged(this)) {
            return DevelopUgandaV271LiveCoach.CoachSnapshot("AUDIO_ROUTE", "MIC ROUTE CHANGED • CHECK INPUT", "AUDIO HELP")
        }
        if (recording != null && v272Setting("audio_coach", true) && audioAmplitude >= 0.90) {
            return DevelopUgandaV271LiveCoach.CoachSnapshot("AUDIO_CLIP", "MIC CLIPPING RISK • PEAK TOO HIGH", "AUDIO HELP")
        }
        if (recording != null && v272Setting("audio_coach", true) && audioAmplitude < 0.015) {
            return DevelopUgandaV271LiveCoach.CoachSnapshot("AUDIO_LOW", "MIC TOO LOW • CHECK INPUT", "AUDIO HELP")
        }
        if (v273Setting("movement_coach", true) && cameraShakeScore >= 58f) {
            val move = v273ShotMode()
            val label = when (move) {
                "PAN" -> "PAN TOO FAST"
                "TILT" -> "TILT TOO FAST"
                "WALKING", "FOLLOW" -> "MOVEMENT TOO ROUGH"
                else -> "CAMERA MOVE TOO FAST"
            }
            return DevelopUgandaV271LiveCoach.CoachSnapshot("MOTION_FAST", "$label • MOTION ${cameraShakeScore.roundToInt()}")
        }
        if (recording == null && v272Setting("continuity_engine", true) && DevelopUgandaV272FieldSoundContinuity.hasReference(this)) {
            val continuity = v272ContinuityStatus()
            val match = Regex("CONTINUITY (\\d+)%").find(continuity)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 100
            if (match < 75) {
                return DevelopUgandaV271LiveCoach.CoachSnapshot("CONTINUITY", continuity, "MATCH LAST")
            }
        }
        val v277Light = DevelopUgandaV277LightingExposure.coachSnapshot(this)
        if (v277Light.code.isNotBlank()) {
            return v277Light
        }
        if (recording == null && v244WhiteBalanceIndex == 0) {
            return DevelopUgandaV271LiveCoach.CoachSnapshot("WB_AUTO", "WB AUTO • LOCK WHEN LIGHT IS STABLE")
        }
        return DevelopUgandaV271LiveCoach.CoachSnapshot("", "")
    }

    internal fun v271ApplyCoachFix(code: String) {
        when (code.uppercase(Locale.US)) {
            "STORAGE", "BATTERY", "THERMAL" -> openV227CameraHealth()
            "MIC_PERMISSION" -> ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 173)
            "AUDIO_LOW", "AUDIO_CLIP", "AUDIO_ROUTE" -> DevelopUgandaV270Guidance.showFeature(this, "AUDIO / MIC", "V272 is reading the live CameraX audio amplitude and expected input route. Confirm the detected input and microphone distance. If clipping is shown, reduce source level or move the mic farther away; if low, move closer or use a stronger external input. The app does not claim a second safety track unless the pipeline exposes one.")
            "CONTINUITY" -> v272RestoreReference()
            "FACE_DARK", "BACKLIGHT" -> v277MeterPrimaryFace()
            "HIGHLIGHT_CLIP", "SPOT_BRIGHT" -> v277ProtectHighlights()
            "SHADOW_LOW", "SPOT_DARK" -> DevelopUgandaV270Guidance.showFeature(this, "V277 EXPOSURE", "The preview is reading dark. Add light where possible, meter the important subject, or deliberately raise exposure with the existing exposure ruler. V277 does not silently raise ISO or alter shutter during a take.")
            "FLICKER_RISK" -> DevelopUgandaV270Guidance.showFeature(this, "V277 FLICKER ASSIST", DevelopUgandaV277LightingExposure.shutterGuidance(this, requestedVideoFps().takeIf { it > 0 } ?: 30))
            else -> DevelopUgandaV270Guidance.showFeature(this, "LIVE COACH", "This hint needs an operator decision rather than an automatic camera change.")
        }
    }

    private fun v277MeterPrimaryFace() {
        val x = v277PrimaryFaceX
        val y = v277PrimaryFaceY
        val area = v277PrimaryFaceArea
        if (x == null || y == null || area == null) {
            DevelopUgandaV270Guidance.showFeature(this, "V277 FACE METER", "No primary face is currently available. Keep the face visible or tap the subject to meter/focus manually.")
            return
        }
        v251ApplyPrimaryFaceMetering(x, y, area)
        toast("V277 • METERING PRIMARY FACE")
    }

    private fun v277ProtectHighlights() {
        val cam = camera ?: run {
            toast("V277 • CAMERA NOT READY")
            return
        }
        if (operatorLocked) {
            toast("V277 • CONTROLS LOCKED")
            return
        }
        val state = cam.cameraInfo.exposureState
        val range = state.exposureCompensationRange
        val current = exposureControl.ev
        val target = (current - 1).coerceIn(range.lower, range.upper)
        if (target == current) {
            toast("V277 • EXPOSURE ALREADY AT LOWER LIMIT")
            return
        }
        exposureControl.setEv(target)
        toast("V277 • HIGHLIGHT PROTECTION • EV STEP DOWN")
    }

    internal fun v277LightingStatus(): String =
        DevelopUgandaV277LightingExposure.lightStatus(this)

    internal fun v272AudioInputStatus(): String =
        DevelopUgandaV272FieldSoundContinuity.audioInputSummary(this)

    internal fun v272LastAudioTest(): String =
        DevelopUgandaV272FieldSoundContinuity.lastAudioTest(this)

    internal fun v272RunAudioTest(roomCheck:Boolean=false): String {
        if (recording != null) return "STOP RECORDING BEFORE MIC TEST"
        val initial = "MIC TEST • LISTENING 1.4s"
        toast(initial)
        val mic953=if(roomCheck)null else Progress953.capture(this,Progress953.Event.Mic)
        DevelopUgandaV272FieldSoundContinuity.runAudioTest(this,roomCheck) { result ->
            if(result.contains("RMS") && Guidance95.prefs(this).getBoolean("session",false))
                Progress953.complete(this,mic953)
            toast(result)
            DevelopUgandaV270Guidance.showFeature(
                this,
                "V272 REAL MIC TEST",
                "$result\n\nThis test samples the Android microphone input directly for about 1.4 seconds. It does not alter or replace CameraX recording audio."
            )
        }
        return initial
    }

    internal fun v272ToggleSetting(key: String, defaultValue: Boolean, label: String): String {
        val message = DevelopUgandaV272FieldSoundContinuity.toggle(this, key, defaultValue, label)
        if (key == "ghost_overlay") DevelopUgandaV272FieldSoundContinuity.refreshGhost(this, root)
        toast(message)
        return message
    }

    internal fun v272Setting(key: String, defaultValue: Boolean): Boolean =
        DevelopUgandaV272FieldSoundContinuity.bool(this, key, defaultValue)

    internal fun v272GhostStrength(): Int = DevelopUgandaV272FieldSoundContinuity.ghostAlpha(this)

    internal fun v272SetGhostStrength(value: String): String {
        val number = value.filter { it.isDigit() }.toIntOrNull() ?: 16
        val message = DevelopUgandaV272FieldSoundContinuity.setGhostAlpha(this, number)
        DevelopUgandaV272FieldSoundContinuity.refreshGhost(this, root)
        toast(message)
        return message
    }

    internal fun v272PreRollStatus(): String {
        val seconds = DevelopUgandaV272FieldSoundContinuity.preRollSeconds(this)
        return if (seconds == 0) "OFF" else "${seconds}s REQUEST • NOT VERIFIED"
    }

    internal fun v272SetPreRoll(value: String): String {
        val seconds = value.filter { it.isDigit() }.toIntOrNull() ?: 0
        val message = DevelopUgandaV272FieldSoundContinuity.setPreRollSeconds(this, seconds)
        toast(message)
        return message
    }

    private fun v272ContinuityState(): JSONObject {
        val cam = camera
        val zoom = cam?.cameraInfo?.zoomState?.value?.zoomRatio ?: 1f
        val exposure = exposureControl.ev
        return JSONObject()
            .put("scene", sceneIndex)
            .put("look", lookIndex)
            .put("quality", qualityIndex)
            .put("shutter", v244ShutterAngle)
            .put("iso", v244Iso)
            .put("wb", v244WhiteBalanceIndex)
            .put("zoom", zoom.toDouble())
            .put("exposure", exposure)
            .put("camera_id", selectedCameraDeviceId ?: "")
            .put("front", useFront)
            .put("saved_utc", Instant.now().toString())
    }

    private fun v272SaveContinuityReference(captureFrame: Boolean) {
        val json = v272ContinuityState()
            .put("source_take", "LIVE PREVIEW")
            .put("source_date_utc", Instant.now().toString())
            .put("origin", "LIVE PREVIEW")
        DevelopUgandaV272FieldSoundContinuity.saveState(this, json)
        if (captureFrame && ::previewView.isInitialized) {
            DevelopUgandaV272FieldSoundContinuity.saveReferenceBitmap(this, previewView.bitmap)
        }
        DevelopUgandaV272FieldSoundContinuity.refreshGhost(this, root)
    }

    internal fun v272CaptureReference(): String {
        if (recording != null) return "STOP RECORDING BEFORE SAVING REFERENCE"
        v272SaveContinuityReference(captureFrame = true)
        val message = if (DevelopUgandaV272FieldSoundContinuity.hasReference(this)) {
            "V272 REFERENCE SAVED • FRAME + CAMERA SETTINGS"
        } else {
            "V272 SETTINGS SAVED • PREVIEW FRAME NOT AVAILABLE YET"
        }
        toast(message)
        return message
    }

    private fun v272SaveReferenceFromTake(uri: Uri, takeId: String, sourceDateUtc: String) {
        if (!v272Setting("continuity_engine", true) || uri == Uri.EMPTY) return
        DevelopUgandaV272FieldSoundContinuity.saveReferenceFromTakeAsync(
            context = this,
            takeUri = uri,
            takeId = takeId,
            project = v260ProjectName(),
            sourceDateUtc = sourceDateUtc,
            state = v272ContinuityState(),
            activate = false,
        ) { saved ->
            if (saved && ::root.isInitialized) {
                DevelopUgandaV272FieldSoundContinuity.refreshGhost(this, root)
            }
        }
    }

    internal fun v272ContinuityStatus(): String {
        val ref = DevelopUgandaV272FieldSoundContinuity.loadState(this) ?: return "CONTINUITY • NO REFERENCE"
        val diffs = mutableListOf<String>()
        if (ref.optInt("scene", sceneIndex) != sceneIndex) diffs += "SCENE"
        if (ref.optInt("look", lookIndex) != lookIndex) diffs += "LOOK"
        if (ref.optInt("quality", qualityIndex) != qualityIndex) diffs += "QUALITY"
        if (ref.optInt("wb", v244WhiteBalanceIndex) != v244WhiteBalanceIndex) diffs += "WB"
        if (ref.optInt("shutter", v244ShutterAngle) != v244ShutterAngle) diffs += "SHUTTER"
        if (ref.optInt("iso", v244Iso) != v244Iso) diffs += "ISO"
        val currentZoom = camera?.cameraInfo?.zoomState?.value?.zoomRatio ?: 1f
        val refZoom = ref.optDouble("zoom", currentZoom.toDouble()).toFloat()
        if (kotlin.math.abs(currentZoom - refZoom) > 0.08f) diffs += "ZOOM"
        val currentExp = exposureControl.ev
        if (kotlin.math.abs(currentExp - ref.optInt("exposure", currentExp)) > 0) diffs += "EXPOSURE"
        val total = 8
        val score = (((total - diffs.size).coerceAtLeast(0)) * 100 / total)
        return if (diffs.isEmpty()) "CONTINUITY 100% • MATCH" else "CONTINUITY $score% • CHECK ${diffs.joinToString(" / ")}"
    }

    internal fun v272RestoreReference(): String {
        if (recording != null) return "STOP RECORDING BEFORE MATCHING REFERENCE"
        val ref = DevelopUgandaV272FieldSoundContinuity.loadState(this) ?: return "NO V272 REFERENCE SAVED"
        v244WhiteBalanceIndex = ref.optInt("wb", v244WhiteBalanceIndex).coerceIn(0, v244WhiteBalanceLabels.lastIndex)
        v244ShutterAngle = ref.optInt("shutter", v244ShutterAngle)
        v244Iso = ref.optInt("iso", v244Iso)
        saveReportCameraPreferences()
        matchLastShotContinuity()
        val message = "V272 MATCH LAST • WB / SHUTTER / ISO + V227 ZOOM / EXPOSURE RESTORE"
        toast(message)
        return message
    }

    internal fun v272VerificationSummary(): String =
        DevelopUgandaV272FieldSoundContinuity.verificationSummary(this)

    internal fun v272FieldStatus(): String =
        "${v272AudioInputStatus()} • ${v272ContinuityStatus()} • PRE-ROLL ${v272PreRollStatus()}"


    // V273 MOTION + SHOT CONTROL ENGINE ---------------------------------------
    internal fun v273RollDeg(): Float? = phoneRollDeg
    internal fun v273PitchDeg(): Float? = phonePitchDeg
    internal fun v273MotionScore(): Float = cameraShakeScore.coerceIn(0f, 100f)
    internal fun v273ZoomRatio(): Float = camera?.cameraInfo?.zoomState?.value?.zoomRatio ?: 1f
    internal fun v273StabilizationStatus(): String = activeVideoStabilizationLabel

    internal fun v273Setting(key: String, defaultValue: Boolean): Boolean =
        DevelopUgandaV273MotionShotControl.bool(this, key, defaultValue)

    internal fun v273ToggleSetting(key: String, defaultValue: Boolean, label: String): String {
        val message = DevelopUgandaV273MotionShotControl.toggle(this, key, defaultValue, label)
        DevelopUgandaV273MotionShotControl.refresh(this, root)
        toast(message)
        return message
    }

    internal fun v273ShotMode(): String = DevelopUgandaV273MotionShotControl.shotMode(this)

    internal fun v273SetShotMode(value: String): String {
        val message = DevelopUgandaV273MotionShotControl.setShotMode(this, value)
        DevelopUgandaV273MotionShotControl.refresh(this, root)
        toast(message)
        return message
    }

    internal fun v273MotionStatus(): String {
        val roll = phoneRollDeg
        val level = if (roll == null) "LEVEL --" else String.format(Locale.US, "LEVEL %+.1f°", roll)
        val motion = when {
            cameraShakeScore >= 58f -> "FAST"
            cameraShakeScore >= 30f -> "MED"
            else -> "STABLE"
        }
        return "$level • MOTION $motion ${cameraShakeScore.roundToInt()} • ${v273ShotMode()} • ${v273StabilizationStatus()}"
    }

    internal fun v273ZoomRampStatus(): String = String.format(
        Locale.US,
        "ZOOM %.1f× → %.1f× • %.1fs",
        DevelopUgandaV273MotionShotControl.zoomStart(this),
        DevelopUgandaV273MotionShotControl.zoomEnd(this),
        DevelopUgandaV273MotionShotControl.zoomDurationMs(this) / 1000f
    )

    internal fun v273SetZoomStart(value: String): String {
        val v = value.replace("×", "").trim().toFloatOrNull() ?: 1f
        val message = DevelopUgandaV273MotionShotControl.setZoomStart(this, v)
        toast(message); return message
    }

    internal fun v273SetZoomEnd(value: String): String {
        val v = value.replace("×", "").trim().toFloatOrNull() ?: 2f
        val message = DevelopUgandaV273MotionShotControl.setZoomEnd(this, v)
        toast(message); return message
    }

    internal fun v273SetZoomDuration(value: String): String {
        val seconds = value.filter { it.isDigit() }.toIntOrNull() ?: 5
        val message = DevelopUgandaV273MotionShotControl.setZoomDuration(this, seconds * 1000)
        toast(message); return message
    }

    internal fun v273RunZoomRamp(): String {
        val cam = camera ?: return "CAMERA NOT READY"
        val z = cam.cameraInfo.zoomState.value ?: return "ZOOM STATE UNAVAILABLE"
        val requestedStart = DevelopUgandaV273MotionShotControl.zoomStart(this)
        val requestedEnd = DevelopUgandaV273MotionShotControl.zoomEnd(this)
        val start = requestedStart.coerceIn(z.minZoomRatio, z.maxZoomRatio)
        val end = requestedEnd.coerceIn(z.minZoomRatio, z.maxZoomRatio)
        val duration = DevelopUgandaV273MotionShotControl.zoomDurationMs(this)
        val steps = (duration / 50).coerceIn(16, 160)
        val generation = SystemClock.elapsedRealtime()
        v273ZoomRampGeneration = generation
        for (i in 0..steps) {
            val delay = duration.toLong() * i / steps
            uiHandler.postDelayed({
                if (v273ZoomRampGeneration != generation) return@postDelayed
                val t = i.toFloat() / steps.toFloat()
                val eased = t * t * (3f - 2f * t)
                val ratio = start + (end - start) * eased
                try { cam.cameraControl.setZoomRatio(ratio) } catch (_: Exception) {}
                if (i == steps) toast(String.format(Locale.US, "ZOOM RAMP COMPLETE • %.1f×", end))
            }, delay)
        }
        val message = String.format(Locale.US,"ZOOM RAMP • %.1f× → %.1f× • %.1fs",start,end,duration/1000f)
        toast(message); return message
    }

    internal fun v273StopZoomRamp(): String {
        v273ZoomRampGeneration = -1L
        val message = "ZOOM RAMP STOPPED"
        toast(message); return message
    }

    internal fun v273ExposureRampStatus(): String =
        "EXPOSURE ${DevelopUgandaV273MotionShotControl.exposureStart(this)} → ${DevelopUgandaV273MotionShotControl.exposureEnd(this)} • ${DevelopUgandaV273MotionShotControl.exposureDurationMs(this)/1000f}s"

    internal fun v273SetExposureStart(value: String): String {
        val v=value.trim().toIntOrNull() ?: 0
        val m=DevelopUgandaV273MotionShotControl.setExposureStart(this,v); toast(m); return m
    }
    internal fun v273SetExposureEnd(value: String): String {
        val v=value.trim().toIntOrNull() ?: 0
        val m=DevelopUgandaV273MotionShotControl.setExposureEnd(this,v); toast(m); return m
    }
    internal fun v273SetExposureDuration(value: String): String {
        val seconds=value.filter{it.isDigit()}.toIntOrNull() ?: 5
        val m=DevelopUgandaV273MotionShotControl.setExposureDuration(this,seconds*1000); toast(m); return m
    }

    internal fun v273RunExposureRamp(): String {
        val cam=camera ?: return "CAMERA NOT READY"
        val state=cam.cameraInfo.exposureState
        if (!state.isExposureCompensationSupported) return "EXPOSURE RAMP • DEVICE LIMITED"
        val start=DevelopUgandaV273MotionShotControl.exposureStart(this).coerceIn(state.exposureCompensationRange.lower,state.exposureCompensationRange.upper)
        val end=DevelopUgandaV273MotionShotControl.exposureEnd(this).coerceIn(state.exposureCompensationRange.lower,state.exposureCompensationRange.upper)
        val duration=DevelopUgandaV273MotionShotControl.exposureDurationMs(this)
        val steps=(duration/120).coerceIn(8,80)
        if(recording!=null) return "Finish recording before starting an EV ramp"
        val generation=SystemClock.elapsedRealtime(); v273ExposureRampGeneration=generation
        for(i in 0..steps){
            val delay=duration.toLong()*i/steps
            uiHandler.postDelayed({
                if(v273ExposureRampGeneration!=generation || recording!=null || cam!==camera) return@postDelayed
                val t=i.toFloat()/steps.toFloat(); val eased=t*t*(3f-2f*t)
                val index=(start+(end-start)*eased).roundToInt().coerceIn(state.exposureCompensationRange.lower,state.exposureCompensationRange.upper)
                try{exposureControl.setEv(index)}catch(_:Exception){}
                if(i==steps) toast("EXPOSURE RAMP COMPLETE • $end")
            },delay)
        }
        val m="EXPOSURE RAMP • $start → $end • ${duration/1000f}s"; toast(m); return m
    }

    internal fun v273StopExposureRamp(): String { v273ExposureRampGeneration=-1L; val m="EXPOSURE RAMP STOPPED"; toast(m); return m }

    private fun v273RehearsalJson(): JSONObject = JSONObject()
        .put("shot_mode", v273ShotMode())
        .put("roll", phoneRollDeg?.toDouble() ?: JSONObject.NULL)
        .put("pitch", phonePitchDeg?.toDouble() ?: JSONObject.NULL)
        .put("motion", cameraShakeScore.toDouble())
        .put("zoom", v273ZoomRatio().toDouble())
        .put("exposure", exposureControl.ev)
        .put("wb", v244WhiteBalanceIndex)
        .put("shutter", v244ShutterAngle)
        .put("iso", v244Iso)
        .put("tracking", v255SubjectTrackingMode())
        .put("focus_a", v255FocusA())
        .put("focus_b", v255FocusB())
        .put("focus_ms", v255FocusPullMs())
        .put("saved_utc", Instant.now().toString())

    internal fun v273SaveRehearsalStart(): String {
        val m=DevelopUgandaV273MotionShotControl.saveRehearsal(this,"START",v273RehearsalJson()); toast(m); return m
    }
    internal fun v273SaveRehearsalEnd(): String {
        val m=DevelopUgandaV273MotionShotControl.saveRehearsal(this,"END",v273RehearsalJson()); toast(m); return m
    }
    internal fun v273RehearsalStatus(): String = DevelopUgandaV273MotionShotControl.rehearsalStatus(this)

    internal fun v273RestoreRehearsalStart(): String {
        if(recording!=null) return "STOP RECORDING BEFORE RESTORING REHEARSAL"
        val j=DevelopUgandaV273MotionShotControl.rehearsal(this,"START") ?: return "NO REHEARSAL START SAVED"
        v244WhiteBalanceIndex=j.optInt("wb",v244WhiteBalanceIndex).coerceIn(0,v244WhiteBalanceLabels.lastIndex)
        v244ShutterAngle=j.optInt("shutter",v244ShutterAngle)
        v244Iso=j.optInt("iso",v244Iso)
        v255FocusAState=j.optInt("focus_a",v255FocusAState).coerceIn(0,100)
        v255FocusBState=j.optInt("focus_b",v255FocusBState).coerceIn(0,100)
        v255FocusPullMsState=j.optInt("focus_ms",v255FocusPullMsState).coerceIn(500,2500)
        val mode=j.optString("tracking",v255SubjectTrackingMode())
        if(!v255FocusPullOn) v255SetSubjectTrackingMode(mode)
        saveReportCameraPreferences()
        val cam=camera
        if(cam!=null){
            val z=cam.cameraInfo.zoomState.value
            if(z!=null){ val ratio=j.optDouble("zoom",z.zoomRatio.toDouble()).toFloat().coerceIn(z.minZoomRatio,z.maxZoomRatio); try{cam.cameraControl.setZoomRatio(ratio)}catch(_:Exception){} }
            val e=cam.cameraInfo.exposureState
            if(e.isExposureCompensationSupported){ val index=j.optInt("exposure",exposureControl.ev).coerceIn(e.exposureCompensationRange.lower,e.exposureCompensationRange.upper); try{exposureControl.setEv(index)}catch(_:Exception){} }
        }
        val m="REHEARSAL START RESTORED • WB / SHUTTER / ISO / ZOOM / EXPOSURE / TRACK STATE"; toast(m); return m
    }

    internal fun v273VerificationSummary(): String = DevelopUgandaV273MotionShotControl.verificationSummary(this)

    private fun v251ApplyPrimaryFaceMetering(
        normalizedX: Float,
        normalizedY: Float,
        areaRatio: Float
    ) {
        if (
            !exposureControl.autoPreview || !(v251FaceExposurePriority || v259SmartExposureAssistOn) ||
            focusLockActive ||
            operatorLocked ||
            areaRatio < 0.012f ||
            !::previewView.isInitialized
        ) {
            return
        }

        val now =
            SystemClock.elapsedRealtime()

        if (
            now - v251LastFaceMeterMs <
                1800L
        ) {
            return
        }

        val cam =
            camera
                ?: return

        if (
            previewView.width <= 0 ||
            previewView.height <= 0
        ) {
            return
        }

        val x =
            normalizedX
                .coerceIn(
                    0.08f,
                    0.92f
                ) *
                previewView.width.toFloat()

        val y =
            normalizedY
                .coerceIn(
                    0.08f,
                    0.92f
                ) *
                previewView.height.toFloat()

        try {
            val point =
                previewView
                    .meteringPointFactory
                    .createPoint(
                        x,
                        y,
                        0.22f
                    )

            val action =
                FocusMeteringAction.Builder(
                    point,
                    FocusMeteringAction.FLAG_AE or
                        FocusMeteringAction.FLAG_AWB
                )
                    .setAutoCancelDuration(
                        2,
                        TimeUnit.SECONDS
                    )
                    .build()

            cam.cameraControl
                .startFocusAndMetering(
                    action
                )

            v251LastFaceMeterMs =
                now
        } catch (_: Exception) {
        }
    }

    private fun startShotAssistLoop() {
        uiHandler.removeCallbacks(
            shotAssistRunnable
        )

        uiHandler.postDelayed(
            shotAssistRunnable,
            900L
        )
    }

    private fun cycleShotAssist() {
        shotAssistModeIndex =
            (
                shotAssistModeIndex +
                    1
                ) %
                shotAssistModeLabels.size

        if (
            ::shotAssistView.isInitialized
        ) {
            shotAssistView.setAssistMode(
                shotAssistModeIndex
            )
        }

        if (
            ::assistButton.isInitialized
        ) {
            assistButton.text =
                "ASSIST ▾\n${shotAssistModeLabels[shotAssistModeIndex]}"

            assistButton.isSelected =
                shotAssistModeIndex !=
                    DevelopUgandaShotAssistView.MODE_OFF
        }

        v251ProAssistEnabled = shotAssistModeIndex != DevelopUgandaShotAssistView.MODE_OFF
        saveV251ProAssistPreferences()
        toast(
            when (
                shotAssistModeIndex
            ) {
                DevelopUgandaShotAssistView.MODE_PEAK ->
                    "Edge peaking ON • screen only"

                DevelopUgandaShotAssistView.MODE_ZEBRA ->
                    "Exposure zebra ON • screen only"

                DevelopUgandaShotAssistView.MODE_BOTH ->
                    "Peak + zebra ON • screen only"

                else ->
                    "Shot assist OFF"
            }
        )
    }

    private fun isDirectorPeopleMode(): Boolean {
        if (headFocusActive() || v255SubjectTracking != "OFF" || v251FaceExposurePriority || v259SmartExposureAssistOn) {
            return true
        }

        return cameraExperienceId in
            setOf(
                "V205_FOCUS",
                "V211_AUDIO"
            ) ||
            sceneModes[
                sceneIndex
            ] ==
                "INTERVIEW"
    }

    private fun startDirectorLoop() {
        uiHandler.removeCallbacks(
            directorRunnable
        )

        uiHandler.postDelayed(
            directorRunnable,
            1100L
        )
    }

    private fun toggleDirectorGuidance() {
        directorEnabled =
            !directorEnabled

        if (
            ::directorOverlayView.isInitialized
        ) {
            directorOverlayView.setDirectorEnabled(
                isInterviewCamera() || headFocusActive() || directorEnabled || v251FaceExposurePriority || v259SmartExposureAssistOn || v255SubjectTracking != "OFF"
            )

            directorOverlayView.visibility =
                if (
                    directorEnabled
                ) {
                    View.VISIBLE
                } else {
                    View.GONE
                }
        }

        if (
            ::directorButton.isInitialized
        ) {
            directorButton.text =
                "DIRECTOR ▾\n" +
                    if (
                        directorEnabled
                    ) {
                        "ON"
                    } else {
                        "OFF"
                    }

            directorButton.isSelected =
                directorEnabled
        }

        saveReportCameraPreferences()

        toast(
            if (
                directorEnabled
            ) {
                "Director + preview histogram ON"
            } else {
                "Director guidance OFF"
            }
        )
    }

    private fun estimatedRecordingTimeText(): String {
        return try {
            val freeBytes =
                StatFs(
                    Environment.getExternalStorageDirectory().path
                ).availableBytes

            val bitsPerSecond =
                (
                    targetVideoBitrate()
                        .toLong() +
                        320_000L
                    )
                    .coerceAtLeast(
                        1L
                    )

            val seconds =
                (
                    freeBytes *
                        8L
                    ) /
                    bitsPerSecond

            when {
                seconds <=
                    0L ->
                        "EST REC --"

                seconds >=
                    3600L ->
                        String.format(
                            Locale.US,
                            "EST REC %dh %02dm",
                            seconds /
                                3600L,
                            (
                                seconds /
                                    60L
                                ) %
                                60L
                        )

                else ->
                    String.format(
                        Locale.US,
                        "EST REC %dm",
                        seconds /
                            60L
                    )
            }
        } catch (_: Exception) {
            "EST REC --"
        }
    }

    private fun currentLensDeckLabel(): String {
        val selected =
            selectedCameraDeviceId

        return if (
            !selected.isNullOrBlank()
        ) {
            "ID " +
                selected.takeLast(
                    7
                )
        } else if (
            useFront
        ) {
            "FRONT"
        } else {
            "BACK"
        }
    }

    private fun showRealCameraDevicePicker() {
        val p =
            provider

        if (
            p ==
                null
        ) {
            toast(
                "Camera map is still loading"
            )

            return
        }

        val devices =
            DevelopUgandaLensIntelligence.devices(
                p
            )

        if (
            devices.isEmpty()
        ) {
            toast(
                "No additional CameraX device IDs were exposed"
            )

            return
        }

        AlertDialog.Builder(
            this
        )
            .setTitle(
                "REAL CAMERAS EXPOSED BY ANDROID"
            )
            .setMessage(
                "These are actual CameraX / Camera2 devices exposed by this phone. develop.uganda does not invent 0.5× / 1× / 3× lens buttons."
            )
            .setItems(
                devices
                    .map {
                        it.label()
                    }
                    .toTypedArray()
            ) {
                    _,
                    which ->
                val picked =
                    devices[
                        which
                    ]

                selectedCameraDeviceId =
                    picked.cameraId

                useFront =
                    picked.facing ==
                        "FRONT"

                saveReportCameraPreferences()

                bindCamera()

                toast(
                    "Selected ${picked.shortLabel()}"
                )
            }
            .setNegativeButton(
                "CANCEL",
                null
            )
            .show()
    }

    private fun saveV227ContinuitySnapshot() {
        val cam =
            camera

        val zoom =
            cam
                ?.cameraInfo
                ?.zoomState
                ?.value
                ?.zoomRatio
                ?: 1f

        val exposure = exposureControl.ev

        DevelopUgandaContinuityMemory.save(
            this,
            cameraExperienceId,
            DevelopUgandaContinuityMemory.Snapshot(
                sceneIndex =
                    sceneIndex,
                lookIndex =
                    lookIndex,
                qualityIndex =
                    qualityIndex,
                presetIndex =
                    reportPresetIndex,
                useFront =
                    useFront,
                cameraDeviceId =
                    selectedCameraDeviceId,
                zoomRatio =
                    zoom,
                exposureCompensation =
                    exposure,
                savedUtc =
                    Instant.now().toString()
            )
        )

        if (
            ::continuityButton.isInitialized
        ) {
            continuityButton.text =
                "MATCH LAST\nREADY"

            continuityButton.isSelected =
                true
        }

        // V272 extends the existing continuity memory with professional exposure/WB state
        // and a real screen-only preview reference frame after a successful take.
        if (v272Setting("continuity_engine", true)) {
            v272SaveContinuityReference(captureFrame = true)
        }
    }

    private fun matchLastShotContinuity() {
        if (
            recording !=
                null
        ) {
            toast(
                "Stop recording before matching the last shot"
            )

            return
        }

        val snapshot =
            DevelopUgandaContinuityMemory.load(
                this,
                cameraExperienceId
            )

        if (
            snapshot ==
                null
        ) {
            toast(
                "No previous shot is stored for this camera"
            )

            return
        }

        sceneIndex =
            snapshot.sceneIndex
                .coerceIn(
                    0,
                    sceneModes.lastIndex
                )

        lookIndex =
            snapshot.lookIndex
                .coerceIn(
                    0,
                    lookModes.lastIndex
                )

        qualityIndex =
            snapshot.qualityIndex
                .coerceIn(
                    0,
                    qualityModes.lastIndex
                )

        reportPresetIndex =
            snapshot.presetIndex
                .coerceIn(
                    0,
                    reportPresetLabels.lastIndex
                )

        useFront =
            snapshot.useFront

        selectedCameraDeviceId =
            snapshot.cameraDeviceId
                ?.takeIf {
                    DevelopUgandaLensIntelligence.hasCamera(
                        provider,
                        it
                    )
                }

        sceneExposureTarget =
            snapshot.exposureCompensation

        saveReportCameraPreferences()

        bindCamera()

        uiHandler.postDelayed(
            {
                val cam =
                    camera

                val zoomState =
                    cam
                        ?.cameraInfo
                        ?.zoomState
                        ?.value

                if (
                    cam !=
                        null &&
                    zoomState !=
                        null
                ) {
                    val ratio =
                        snapshot.zoomRatio
                            .coerceIn(
                                zoomState.minZoomRatio,
                                zoomState.maxZoomRatio
                            )

                    cam.cameraControl
                        .setZoomRatio(
                            ratio
                        )

                    val span =
                        (
                            zoomState.maxZoomRatio -
                                zoomState.minZoomRatio
                            )
                            .coerceAtLeast(
                                0.01f
                            )

                    zoomSeek.progress =
                        (
                            (
                                ratio -
                                    zoomState.minZoomRatio
                                ) /
                                span *
                                100f
                            )
                            .roundToInt()
                            .coerceIn(
                                0,
                                100
                            )
                }

                val exposure =
                    cam
                        ?.cameraInfo
                        ?.exposureState

                if (
                    cam !=
                        null &&
                    exposure !=
                        null &&
                    exposure.isExposureCompensationSupported
                ) {
                    val value =
                        snapshot.exposureCompensation
                            .coerceIn(
                                exposure.exposureCompensationRange.lower,
                                exposure.exposureCompensationRange.upper
                            )

                    exposureControl.setEv(value)

                    sceneExposureTarget =
                        value

                    exposureSeek.progress =
                        (
                            value +
                                6
                            )
                            .coerceIn(
                                0,
                                12
                            )
                }

                refreshHud()

                toast(
                    "MATCH LAST SHOT • restored controllable settings"
                )
            },
            500L
        )
    }

    private fun v229ColorHint(): String {
        return buildString {
            append(cameraExperienceId)
            append(" • ")
            append(cameraExperienceDisplayName())
            append(" • ")
            append(sceneModes[sceneIndex])
            append(" • ")
            append(lookModes[lookIndex])
            append(" • ")
            append(qualityModes[qualityIndex])
            append(" • ")
            append(reportDisplayMode)
        }
    }

    private fun v229ColorScope(): String =
        cameraExperienceId.ifBlank {
            "REPORT"
        }

    private fun v229ColorResolved(): DevelopUgandaColorEngine.ResolvedSelection =
        DevelopUgandaColorEngine.resolve(
            this,
            v229ColorScope(),
            v229ColorHint()
        )

    private fun v229ColorDeckLabel(): String {
        val value = v229ColorResolved()
        return when {
            !value.enabled ->
                "ORIGINAL"

            value.autoResolved ->
                "AUTO " +
                    value.label
                        .removePrefix("DU ")
                        .take(10)

            else ->
                value.label
                    .removePrefix("DU ")
                    .take(12)
        }
    }

    private fun refreshV233ColorMonitor() {
        if (
            !::previewView.isInitialized ||
            !::colorButton.isInitialized
        ) {
            return
        }

        val value = v229ColorResolved()
        v229ColorOverlayLabel =
            if (value.enabled) {
                value.label
            } else {
                "ORIGINAL"
            }

        val key =
            "${value.requestedId}:${value.label}:${value.strength}:${DevelopUgandaColorEngine.monitorEnabled(this)}"

        colorButton.text =
            "COLOR ▾\n${v229ColorDeckLabel()}"

        colorButton.isSelected =
            value.enabled

        if (
            key !=
                lastV233ColorMonitorKey
        ) {
            lastV233ColorMonitorKey =
                key

            DevelopUgandaColorEngine.applyPreviewMonitor(
                previewView,
                value,
                v229ColorScope()
            )
        }
    }

    private fun showV233ColorDropdown(
        anchor: View
    ) {
        if (
            recording !=
                null
        ) {
            toast(
                "Choose the V233 color profile before recording"
            )
            return
        }

        val base =
            DevelopUgandaColorEngine.menuLabels()
                .toMutableList()

        base.add(
            "COLOR STUDIO • STRENGTH / MONITOR"
        )

        val selected =
            DevelopUgandaColorEngine.selectedMenuIndex(
                this,
                v229ColorScope()
            )

        showReportPillDropdown(
            anchor,
            "V233 PROFESSIONAL COLOR",
            base.toTypedArray(),
            selected
        ) {
                picked ->
            if (
                picked >=
                    base.lastIndex
            ) {
                openV233ColorStudio()
                return@showReportPillDropdown
            }

            DevelopUgandaColorEngine.setSelectedMenuIndex(
                this,
                v229ColorScope(),
                picked
            )

            lastV233ColorMonitorKey =
                ""

            refreshV233ColorMonitor()
            refreshReportSettingsSummary()

            toast(
                "V233 COLOR • ${v229ColorResolved().statusLabel()}"
            )
        }
    }

    private fun openV233ColorStudio() {
        startActivity(
            android.content.Intent(
                this,
                DevelopUgandaColorStudioActivity::class.java
            ).apply {
                putExtra(
                    DevelopUgandaColorStudioActivity.EXTRA_SCOPE,
                    v229ColorScope()
                )
                putExtra(
                    DevelopUgandaColorStudioActivity.EXTRA_HINT,
                    v229ColorHint()
                )
            }
        )
    }

    private fun scheduleV233ColorMaster(
        sourceUri: Uri,
        packageId: String
    ) {
        val selection =
            v229ColorResolved()

        if (
            !selection.enabled
        ) {
            DevelopUgandaStoryPackager.markColorMasterSkipped(
                applicationContext,
                packageId,
                "ORIGINAL selected • no V233 color master requested"
            )
            return
        }

        val scopeSnapshot =
            v229ColorScope()
        val hintSnapshot =
            v229ColorHint()

        fun waitForSafeStart(
            attempt: Int
        ) {
            val packageEntry =
                DevelopUgandaStoryPackager.listRegistry(
                    applicationContext
                )
                    .firstOrNull {
                        it.packageId ==
                            packageId
                    }

            val packageBusy =
                packageEntry
                    ?.state
                    ?.contains(
                        "BUILDING",
                        ignoreCase = true
                    )
                    ?: false

            val socialBusy =
                isSocialMediaCamera() &&
                    automaticSocialExportActive

            if (
                (packageBusy || socialBusy) &&
                attempt <
                    180
            ) {
                uiHandler.postDelayed(
                    {
                        waitForSafeStart(
                            attempt +
                                1
                        )
                    },
                    1000L
                )
                return
            }

            DevelopUgandaStoryPackager.markColorMasterBuilding(
                applicationContext,
                packageId,
                selection.label,
                selection.strength
            )

            DevelopUgandaColorEngine.exportVideoMaster(
                applicationContext,
                sourceUri,
                packageId,
                scopeSnapshot,
                hintSnapshot
            ) {
                    outcome ->
                if (
                    outcome.success &&
                    outcome.uri !=
                        null
                ) {
                    DevelopUgandaStoryPackager.attachColorMaster(
                        applicationContext,
                        packageId,
                        outcome.uri,
                        outcome.profileLabel,
                        outcome.strength,
                        outcome.width,
                        outcome.height,
                        outcome.durationMs,
                        outcome.bitrate
                    )

                    runOnUiThread {
                        toast(
                            "V233 COLOR MASTER READY • ${outcome.profileLabel}"
                        )
                    }
                } else {
                    DevelopUgandaStoryPackager.markColorMasterFailed(
                        applicationContext,
                        packageId,
                        outcome.message
                    )

                    runOnUiThread {
                        toast(
                            "V233 color master not created • original video is safe"
                        )
                    }
                }
            }
        }

        uiHandler.postDelayed(
            {
                waitForSafeStart(
                    0
                )
            },
            if (
                isSocialMediaCamera()
            ) {
                4500L
            } else {
                1000L
            }
        )
    }

    private fun refreshV228BrandUi() {
        if (
            ::previewBrandView.isInitialized
        ) {
            previewBrandView.text =
                DevelopUgandaBrandMetadataStore.previewTitle(
                    this,
                    "V259 PRO CAM"
                )
        }

        if (
            ::brandMetadataButton.isInitialized
        ) {
            val config =
                DevelopUgandaBrandMetadataStore.snapshot(
                    this
                )

            brandMetadataButton.text =
                "BRAND\n" +
                    config.preset
                        .take(
                            9
                        )
        }
    }

    private fun openV228BrandMetadataStudio() {
        startActivity(
            android.content.Intent(
                this,
                DevelopUgandaBrandMetadataActivity::class.java
            )
        )
    }

    private fun openV227CameraHealth() {
        startActivity(
            android.content.Intent(
                this,
                DevelopUgandaCameraHealthActivity::class.java
            )
        )
    }

    private fun recordingHealthText(): String {
        val battery =
            batteryPct()
                ?: -1

        val storage =
            freeStorageGb()
                ?: -1L

        val gps =
            accuracy

        val micReady =
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO
            ) ==
                PackageManager.PERMISSION_GRANTED

        val state =
            when {
                battery in 0..9 ->
                    "CRITICAL"

                storage in 0..1L ->
                    "CRITICAL"

                !micReady ->
                    "CHECK MIC"

                gps != null &&
                    gps >
                    50f ->
                    "GPS WEAK"

                battery in 10..19 ->
                    "BAT LOW"

                storage in 2..4L ->
                    "SPACE LOW"

                else ->
                    "GOOD"
            }

        return buildString {
            append("REC HEALTH ")
            append(state)

            append(" • BAT ")
            append(
                if (battery >= 0) {
                    "$battery%"
                } else {
                    "--"
                }
            )

            append(" • FREE ")
            append(
                if (storage >= 0L) {
                    "${storage}GB"
                } else {
                    "--"
                }
            )

            append(" • GPS ")
            append(
                gps?.let {
                    String.format(
                        Locale.US,
                        "±%.0fm",
                        it
                    )
                } ?: "--"
            )

            append(" • MIC ")
            append(
                if (micReady) {
                    "READY"
                } else {
                    "OFF"
                }
            )
        }
    }

    private fun recordingHealthColor(): Int {
        val text =
            recordingHealthText()

        return when {
            text.contains(
                "CRITICAL"
            ) ->
                DevelopUgandaFivemods8Theme.record

            text.contains(
                "LOW"
            ) ||
                text.contains(
                    "WEAK"
                ) ||
                text.contains(
                    "CHECK"
                ) ->
                DevelopUgandaFivemods8Theme.accent

            else ->
                DevelopUgandaFivemods8Theme.accent
        }
    }

    private fun loadReportCameraPreferences() {
        val prefs =
            duSharedPreferences(
                reportCameraPrefsName(),
                Context.MODE_PRIVATE
            )

        sceneIndex =
            prefs.getInt(
                "scene_index",
                sceneIndex
            )
                .coerceIn(
                    0,
                    sceneModes.lastIndex
                )

        lookIndex =
            prefs.getInt(
                "look_index",
                lookIndex
            )
                .coerceIn(
                    0,
                    lookModes.lastIndex
                )

        qualityIndex =
            prefs.getInt(
                "quality_index",
                qualityIndex
            )
                .coerceIn(
                    0,
                    qualityModes.lastIndex
                )

        captureModeIndex =
            prefs.getInt(
                "capture_index",
                captureModeIndex
            )
                .coerceIn(
                    0,
                    captureModes.lastIndex
                )

        reportHudSizeIndex =
            prefs.getInt(
                "hud_size",
                reportHudSizeIndex
            )
                .coerceIn(
                    0,
                    reportHudLabels.lastIndex
                )

        reportHudContrastIndex =
            prefs.getInt(
                "hud_contrast",
                reportHudContrastIndex
            )
                .coerceIn(
                    0,
                    reportHudContrastLabels.lastIndex
                )

        reportHudBackingIndex =
            prefs.getInt(
                "hud_backing",
                reportHudBackingIndex
            )
                .coerceIn(
                    0,
                    reportHudBackingLabels.lastIndex
                )

        reportPresetIndex =
            prefs.getInt(
                "preset_index",
                reportPresetIndex
            )
                .coerceIn(
                    0,
                    reportPresetLabels.lastIndex
                )

        autoDirectorEnabled =
            prefs.getBoolean(
                "auto_director",
                autoDirectorEnabled
            )

        previewGuidesEnabled =
            prefs.getBoolean(
                "guides",
                previewGuidesEnabled
            )

        autoHideOperatorUi =
            prefs.getBoolean(
                "auto_ui",
                autoHideOperatorUi
            )

        integrityEnabled =
            prefs.getBoolean(
                "integrity",
                integrityEnabled
            )

        selectedCameraDeviceId =
            prefs.getString(
                "real_camera_id",
                selectedCameraDeviceId
            )

        directorEnabled =
            prefs.getBoolean(
                "director_enabled",
                directorEnabled
            )
    }

    /**
     * One-time migration for phones that previously saved every viewfinder aid
     * as ON. It removes stacked grids and the legacy Director histogram while
     * preserving every control: the operator can explicitly re-enable an aid
     * from Settings after this migration.
     */
    private fun applyGeneralImprove4ViewfinderDefaults() {
        val migration =
            duSharedPreferences(
                "develop_uganda_general_improve_4",
                Context.MODE_PRIVATE
            )

        if (migration.getBoolean("minimal_viewfinder_migrated_v3", false)) {
            return
        }

        previewGuidesEnabled = false
        directorEnabled = false
        saveReportCameraPreferences()

        v257ReadyPulseOn = false
        v257Prefs()
            .edit()
            .putBoolean("record_ready_pulse", false)
            .apply()

        v259HorizonAssistOn = false
        v259Prefs()
            .edit()
            .putBoolean("horizon_assist", false)
            .apply()

        v261Prefs()
            .edit()
            .putBoolean("frame_guides", false)
            .apply()

        duSharedPreferences(
            DevelopUgandaV273MotionShotControl.PREFS,
            Context.MODE_PRIVATE
        )
            .edit()
            .putBoolean("horizon_assist", false)
            .putBoolean("movement_coach", false)
            .apply()

        DevelopUgandaCameraPage.values().forEach { page ->
            DevelopUgandaParts9And10Settings.setEnabled(
                this,
                page,
                DevelopUgandaParts9And10Settings.ARTIFICIAL_HORIZON,
                false
            )
            duSharedPreferences(
                "develop_uganda_broadcast_camera_chrome_${page.name.lowercase(Locale.US)}",
                Context.MODE_PRIVATE
            )
                .edit()
                .putBoolean("guides", false)
                .apply()
        }

        migration
            .edit()
            .putBoolean("minimal_viewfinder_migrated", true)
            .putBoolean("minimal_viewfinder_migrated_v2", true)
            .putBoolean("minimal_viewfinder_migrated_v3", true)
            .apply()
    }

    private fun saveReportCameraPreferences() {
        duSharedPreferences(
            reportCameraPrefsName(),
            Context.MODE_PRIVATE
        )
            .edit()
            .putInt(
                "scene_index",
                sceneIndex
            )
            .putInt(
                "look_index",
                lookIndex
            )
            .putInt(
                "quality_index",
                qualityIndex
            )
            .putInt(
                "capture_index",
                captureModeIndex
            )
            .putInt(
                "hud_size",
                reportHudSizeIndex
            )
            .putInt(
                "hud_contrast",
                reportHudContrastIndex
            )
            .putInt(
                "hud_backing",
                reportHudBackingIndex
            )
            .putInt(
                "preset_index",
                reportPresetIndex
            )
            .putBoolean(
                "auto_director",
                autoDirectorEnabled
            )
            .putBoolean(
                "guides",
                previewGuidesEnabled
            )
            .putBoolean(
                "auto_ui",
                autoHideOperatorUi
            )
            .putBoolean(
                "integrity",
                integrityEnabled
            )
            .putString(
                "real_camera_id",
                selectedCameraDeviceId
            )
            .putBoolean(
                "director_enabled",
                directorEnabled
            )
            .apply()
    }

    private fun reportHudBackingAlpha(): Int {
        return when (
            reportHudBackingIndex
        ) {
            0 ->
                0

            2 ->
                58

            else ->
                32
        }
    }

    private fun drawReportTextBackplate(
        canvas: Canvas,
        value: String,
        x: Float,
        y: Float,
        paint: Paint
    ) {
        val alpha =
            reportHudBackingAlpha()

        if (
            alpha <=
            0
        ) {
            return
        }

        val metrics =
            paint.fontMetrics

        val padX =
            paint.textSize *
                0.22f

        val padY =
            paint.textSize *
                0.12f

        val left =
            x -
                padX

        val top =
            y +
                metrics.ascent -
                padY

        val right =
            x +
                paint.measureText(
                    value
                ) +
                padX

        val bottom =
            y +
                metrics.descent +
                padY

        val background =
            Paint(
                Paint.ANTI_ALIAS_FLAG
            ).apply {
                color =
                    Color.argb(
                        alpha,
                        0,
                        0,
                        0
                    )

                style =
                    Paint.Style.FILL
            }

        canvas.drawRoundRect(
            left,
            top,
            right,
            bottom,
            paint.textSize *
                0.22f,
            paint.textSize *
                0.22f,
            background
        )
    }

    private fun reportHudOutlineScale(): Float {
        return when (
            reportHudContrastIndex
        ) {
            0 ->
                0.014f

            2 ->
                0.032f

            else ->
                0.022f
        }
    }

    private fun reportHudOutlineColor(): Int {
        return when (
            reportHudContrastIndex
        ) {
            0 ->
                0x26000000

            2 ->
                0x52000000

            else ->
                0x38000000
        }
    }

    private fun reportHudShadowRadius(
        u: Float
    ): Float {
        return when (
            reportHudContrastIndex
        ) {
            0 ->
                0.39f * u

            2 ->
                1.0f * u

            else ->
                0.65f * u
        }
    }

    private fun requestPermissionsAndStart() {
        val needed = arrayOf(
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.ACCESS_FINE_LOCATION
        )

        val missing = needed.filter {
            ContextCompat.checkSelfPermission(
                this,
                it
            ) != PackageManager.PERMISSION_GRANTED
        }

        if (missing.isNotEmpty()) {
            ActivityCompat.requestPermissions(
                this,
                missing.toTypedArray(),
                173
            )
        } else {
            startEverything()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(
            requestCode,
            permissions,
            grantResults
        )
        if (requestCode == 262) {
            v262EnsureRemoteServerState()
            return
        }
        if(requestCode!=173 || !cameraUiReady || isFinishing || isDestroyed)return
        afterCameraPermissions107()
    }

    private fun afterCameraPermissions107() {
        startEverything()
        if (
            ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) !=
                PackageManager.PERMISSION_GRANTED
        ) {
            showCameraRecoveryState(
                "CAMERA PERMISSION REQUIRED • TAP TO RETRY",
                actionable = true,
            )
        } else {
            scheduleCameraPreviewRecovery(CAMERA_PREVIEW_START_TIMEOUT_MS)
        }
    }

    private fun showFocusReticle(
        x: Float,
        y: Float,
        locked: Boolean
    ) {
        if (
            !::focusReticleView.isInitialized
        ) {
            return
        }

        val size =
            dp(76).toFloat()

        val maxX =
            (
                previewView.width.toFloat() -
                    size
                ).coerceAtLeast(
                    0f
                )

        val maxY =
            (
                previewView.height.toFloat() -
                    size
                ).coerceAtLeast(
                    0f
                )

        focusReticleView.x =
            (
                x -
                    size /
                    2f
                ).coerceIn(
                    0f,
                    maxX
                )

        focusReticleView.y =
            (
                y -
                    size /
                    2f
                ).coerceIn(
                    0f,
                    maxY
                )

        focusReticleView.text =
            if (locked) {
                "AF + METER\nLOCK"
            } else {
                "AF"
            }

        focusReticleView.setTextColor(
            if (locked) {
                DevelopUgandaFivemods8Theme.accent
            } else {
                DevelopUgandaFivemods8Theme.content
            }
        )

        focusReticleView.background =
            GradientDrawable().apply {
                shape =
                    GradientDrawable.RECTANGLE

                cornerRadius =
                    dp(12).toFloat()

                setColor(
                    if (locked) {
                        DevelopUgandaFivemods8Theme.surfaceScrim(58)
                    } else {
                        DevelopUgandaFivemods8Theme.surfaceScrim(38)
                    }
                )

                setStroke(
                    dp(
                        if (locked) {
                            3
                        } else {
                            2
                        }
                    ),
                    if (locked) {
                        DevelopUgandaFivemods8Theme.accent
                    } else {
                        DevelopUgandaFivemods8Theme.accent
                    }
                )
            }

        focusReticleView.visibility =
            View.VISIBLE

        uiHandler.removeCallbacks(
            hideFocusReticleRunnable
        )

        if (!locked) {
            uiHandler.postDelayed(
                hideFocusReticleRunnable,
                950L
            )
        }
    }

    /**
     * Capability-safe focus/metering. It only asks a lens for AF or AE modes
     * that CameraX reports as supported, and discards callbacks from a prior
     * lens, rebind, or tap.
     */
    private fun coreRequestFocus(
        x: Float,
        y: Float,
        hold: Boolean,
        retry: Boolean = false
    ) {
        val cam = camera ?: run {
            toast("Camera is not ready")
            return
        }
        if (previewView.width <= 0 || previewView.height <= 0) {
            toast("Preview is not ready")
            return
        }

        val px = x.coerceIn(0f, previewView.width.toFloat())
        val py = y.coerceIn(0f, previewView.height.toFloat())
        proMeterX=px/previewView.width; proMeterY=py/previewView.height
        hasFocusTap=true
        if(exposureControl.pinned){
            toast("Release focus in Steady capture to select a new target")
            return
        }
        if(exposureControl.tools?.manualFocus==true || detailOverrides()?.focus!=null || v255FocusPullOn){
            toast("Manual focus is active · tap saved for metering")
            return
        }
        val token = coreFocusGeneration + 1L
        coreFocusGeneration = token

        try {
            exposureControl.touched29()
            val area=focusArea()
            val point = previewView.meteringPointFactory.createPoint(px, py, if(retry)maxOf(area,.15f) else area)
            val afProbe = FocusMeteringAction.Builder(
                point,
                FocusMeteringAction.FLAG_AF
            ).build()
            val aeProbe = FocusMeteringAction.Builder(
                point,
                FocusMeteringAction.FLAG_AE
            ).build()
            val fixed=runCatching { Camera2CameraInfo.from(cam.cameraInfo)
                .getCameraCharacteristic(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE)==0f }.getOrDefault(false)
            val supportsAf = !fixed && cam.cameraInfo.isFocusMeteringSupported(afProbe)
            val supportsAe = !retry && exposureControl.autoPreview && cam.cameraInfo.isFocusMeteringSupported(aeProbe)
            val flags =
                (if (supportsAf) FocusMeteringAction.FLAG_AF else 0) or
                    (if (supportsAe) FocusMeteringAction.FLAG_AE else 0)

            if (flags == 0) {
                focusAttempted = false
                focusSuccessful = null
                focusLockActive = false
                toast("Focus and metering are unavailable on this lens")
                return
            }

            val action = FocusMeteringAction.Builder(point, flags)
            if (hold) {
                action.disableAutoCancel()
            } else {
                // Release a temporary video tap sooner so continuous AF can follow distance changes.
                val still=captureModes[captureModeIndex]=="PHOTO"
                val colour=if(still) Colour29.off else Colour29.video(this,currentCameraPage())
                action.setAutoCancelDuration(if(still)3000L else if(colour.enabled && colour.focus)900L else 1600L, TimeUnit.MILLISECONDS)
            }

            focusAttempted = supportsAf
            focusSuccessful = null
            focusLockActive = hold
            showFocusReticle(px, py, hold)
            if (::focusReticleView.isInitialized) {
                focusReticleView.text = if (supportsAf) "FOCUSING…" else "METERING…"
            }

            val future = cam.cameraControl.startFocusAndMetering(action.build())
            future.addListener(focusResult@{
                if (
                    coreFocusGeneration != token ||
                    camera !== cam ||
                    isFinishing
                ) {
                    return@focusResult
                }

                val result = runCatching { future.get() }
                fun present(ok:Boolean) {
                    if(coreFocusGeneration!=token || camera!==cam || isFinishing || isDestroyed)return
                    if(!ok && supportsAf && !supportsAe && !retry && !hold && area<.15f &&
                        !proSensorTouched && !exposureControl.pinned && !exposureControl.otherFocus &&
                        result.isSuccess && cameraActivityResumed){
                        // A small low-contrast subject gets one wider AF-only retry at the same centre.
                        coreRequestFocus(px,py,false,true)
                        return
                    }
                    focusSuccessful=if(supportsAf)ok else null
                    val confirmed=result.isSuccess && (!supportsAf || ok)
                    focusLockActive=hold && confirmed

                    if (::focusReticleView.isInitialized) {
                        focusReticleView.text =
                            when {
                                !confirmed -> "TAP TO RETRY"
                                !supportsAf && hold -> "METER LOCK"
                                !supportsAf -> "METER SET"
                                hold -> "AF LOCK"
                                else -> "FOCUS OK"
                            }
                        focusReticleView.setTextColor(
                            if (confirmed) DevelopUgandaFivemods8Theme.accent else DevelopUgandaFivemods8Theme.warning
                        )
                        if (!focusLockActive) {
                            uiHandler.postDelayed(hideFocusReticleRunnable, 1200L)
                        }
                    }

                    if (hold && isTikTokCam() && supportsAe && confirmed) {
                        focusLockActive = true
                        exposureControl.choose(true,remeter=true)
                    } else if (!confirmed) {
                        runCatching { cam.cameraControl.cancelFocusAndMetering() }
                        toast("Subject focus not confirmed")
                    } else if (hold) {
                        toast(if (supportsAf && supportsAe) "AF + METER LOCK" else if(supportsAf) "AF LOCK" else "METER LOCK")
                    }
                    updateShotQualityGuard()
                    refreshHud()
                }
                if(supportsAf && result.getOrNull()?.isFocusSuccessful==true) {
                    SubjectFocus.settle(exposureControl,{
                        coreFocusGeneration==token && camera===cam && !isFinishing && !isDestroyed
                    },::present)
                } else present(false)
            }, ContextCompat.getMainExecutor(this))
        } catch (_: Exception) {
            focusLockActive = false
            focusAttempted = false
            focusSuccessful = null
            toast("Focus unavailable on this lens")
        }
    }

    private fun togglePersistentFocusLock(
        x: Float,
        y: Float
    ) {
        if (focusLockActive) {
            releaseFocusLockForTap()
            if (::focusReticleView.isInitialized) {
                focusReticleView.text = "AF AUTO"
                focusReticleView.visibility = View.VISIBLE
                uiHandler.removeCallbacks(hideFocusReticleRunnable)
                uiHandler.postDelayed(hideFocusReticleRunnable, 700L)
            }
            toast("AF / METER AUTO")
            refreshHud()
        } else {
            coreRequestFocus(x, y, true)
        }
    }

    private fun releaseFocusLockForTap() {
        coreFocusGeneration += 1L
        if (focusLockActive) {
            runCatching { camera?.cameraControl?.cancelFocusAndMetering() }
        }
        focusLockActive = false
        focusAttempted = false
        focusSuccessful = null
    }

    private fun focusAssistLabel(): String {
        if(exposureControl.pinned)return if(exposureControl.focus.confirmed(exposureControl.fresh))"FOCUS HELD" else "CHECK FOCUS"
        return if (focusLockActive) {
            "AF+METER LOCK"
        } else {
            "AF AUTO"
        }
    }

    private fun audioGuardLabel(): String {
        if (
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO
            ) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return "MIC OFF"
        }

        if (
            audioStateLabel ==
                "MIC ERROR"
        ) {
            return "MIC ERROR"
        }

        if (
            recording ==
                null
        ) {
            return "MIC READY"
        }

        val level =
            audioAmplitude.coerceIn(
                0.0,
                1.0
            )

        return when {
            level <
                0.015 ->
                    "LOW"

            v255AudioHeadroomEnabled() &&
                v255AudioDbfs() > v255AudioHeadroomTargetDb().toDouble() &&
                level < 0.90 ->
                    "HEADROOM"

            level <
                0.70 ->
                    "GOOD"

            level <
                0.90 ->
                    "HOT"

            else ->
                "CLIP RISK"
        }
    }

    private fun updateAudioGuard() {
        if (
            !::audioGuardView.isInitialized
        ) {
            return
        }

        // FIVEMODS 12 is the single visible audio-state owner. Keep this
        // legacy view and tag for compatibility, but it may never float back
        // over the subject after a meter update.
        audioGuardView.visibility = View.GONE
    }

    private fun ambientLightLabel(): String {
        val lux =
            ambientLux
                ?: return "LIGHT --"

        return when {
            lux <
                25f ->
                    "DARK"

            lux <
                100f ->
                    "DIM"

            lux <
                500f ->
                    "NORMAL"

            else ->
                "BRIGHT"
        }
    }

    private fun ambientLightRecommendation(): String {
        val lux =
            ambientLux
                ?: return "SENSOR --"

        val selected =
            qualityModes[
                qualityIndex
            ]

        return when {
            lux <
                25f ->
                    if (
                        selected ==
                            "LOW LIGHT"
                    ) {
                        "LOW LIGHT ACTIVE"
                    } else {
                        "USE LOW LIGHT"
                    }

            lux <
                100f &&
                (
                    selected ==
                        "SOCIAL 60" ||
                    selected ==
                        "UHD 60" ||
                    selected ==
                        "ACTION 60"
                    ) ->
                        "30 FPS ADVISED"

            lux >
                500f &&
                (
                    selected ==
                        "SOCIAL FHD" ||
                    selected ==
                        "ACTION STAB"
                    ) ->
                        "60 FPS AVAILABLE"

            else ->
                "EXPOSURE OK"
        }
    }

    private fun updateLightAdvisor() {
        if (!::lightAdvisorView.isInitialized) return

        if (operatorControlsHidden || cleanModeEnabled) {
            lightWarningGeneration += 1L
            lastLightWarningRecommendation = null
            lightAdvisorView.visibility = View.GONE
            return
        }

        val lux = ambientLux
        if (lux == null) {
            lightWarningGeneration += 1L
            lastLightWarningRecommendation = null
            lightAdvisorView.visibility = View.GONE
            return
        }

        val recommendation = ambientLightRecommendation()
        if (recommendation == "EXPOSURE OK") {
            lightWarningGeneration += 1L
            lastLightWarningRecommendation = recommendation
            lightAdvisorView.visibility = View.GONE
            return
        }
        if (lastLightWarningRecommendation == null) {
            lastLightWarningRecommendation = recommendation
            lightAdvisorView.visibility = View.GONE
            return
        }
        if (recommendation == lastLightWarningRecommendation) return

        lastLightWarningRecommendation = recommendation
        lightAdvisorView.visibility = View.GONE
        val generation = ++lightWarningGeneration
        uiHandler.postDelayed(lightAdvisor@{
            if (
                generation != lightWarningGeneration ||
                isFinishing ||
                isDestroyed ||
                operatorControlsHidden ||
                cleanModeEnabled ||
                ambientLux == null ||
                ambientLightRecommendation() != recommendation
            ) {
                return@lightAdvisor
            }

            val confirmedLux = ambientLux ?: return@lightAdvisor
            val label = ambientLightLabel()
            lightAdvisorView.text = String.format(
                Locale.US,
                "LIGHT • %s • %.0f LUX • %s",
                label,
                confirmedLux,
                recommendation,
            )
            lightAdvisorView.setTextColor(
                if (label == "NORMAL") {
                    DevelopUgandaFivemods8Theme.contentDim
                } else {
                    DevelopUgandaFivemods8Theme.accent
                },
            )
            lightAdvisorView.visibility = View.VISIBLE
            uiHandler.postDelayed({
                if (generation == lightWarningGeneration && ::lightAdvisorView.isInitialized) {
                    lightAdvisorView.visibility = View.GONE
                }
            }, lightWarningVisibleMs)
        }, lightWarningStabilizeMs)
    }

    private fun motionGuardLabel(): String {
        return when {
            cameraShakeScore <=
                8f ->
                    "STEADY"

            cameraShakeScore <=
                22f ->
                    "MOVING"

            else ->
                "SHAKE"
        }
    }

    private fun updateMotionGuard() {
        if (
            !::motionGuardView.isInitialized
        ) {
            return
        }

        if (
            operatorControlsHidden ||
            cleanModeEnabled ||
            !v259StabilityAssistOn
        ) {
            motionGuardView.visibility =
                View.GONE

            return
        }

        val label =
            motionGuardLabel()

        motionGuardView.visibility = if (label == "SHAKE") View.VISIBLE else View.GONE
        if (motionGuardView.visibility != View.VISIBLE) return

        motionGuardView.text =
            String.format(
                Locale.US,
                "STEADYSHOT • %s • %.0f",
                label,
                cameraShakeScore
            )

        motionGuardView.setTextColor(
            when (label) {
                "STEADY" ->
                    DevelopUgandaFivemods8Theme.contentDim

                "MOVING" ->
                    DevelopUgandaFivemods8Theme.accent

                else ->
                    DevelopUgandaFivemods8Theme.accent
            }
        )
    }

    private fun updateHorizonGuard() {
        if (
            !::horizonGuardView.isInitialized
        ) {
            return
        }

        if (
            operatorControlsHidden ||
            cleanModeEnabled ||
            !v259HorizonAssistOn ||
            !DevelopUgandaParts9And10Settings.enabled(
                this,
                currentCameraPage(),
                DevelopUgandaParts9And10Settings.ARTIFICIAL_HORIZON,
                false,
            )
        ) {
            horizonGuardView.visibility =
                View.GONE

            return
        }

        horizonGuardView.visibility =
            View.VISIBLE
        horizonGuardView.setMeasurement(phoneRollDeg, phonePitchDeg)
    }

    private fun startEverything() {
        if (camera==null && !cameraProviderRequestInFlight && !cameraBindInProgress &&
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            startCamera()
        }

        startLocation()
        startGnssMonitor()
    }

    private fun startLocation() {
        if (
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val req = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            1000L
        )
            .setMinUpdateIntervalMillis(1000L)
            .setMaxUpdateDelayMillis(1000L)
            .build()

        fused.requestLocationUpdates(
            req,
            locationCallback,
            Looper.getMainLooper()
        )
    }


    // Honour the existing Interview profile in BOTH CameraX negotiation and
    // Camera2 AE. Never choose a faster range merely because it is listed first.
    private fun f9InterviewFrameRateRange(info: androidx.camera.core.CameraInfo?): android.util.Range<Int>? {
        if (!isInterviewCamera() || info == null) return null
        val target = requestedVideoFps()
        return info.supportedFrameRateRanges
            .filter { it.upper == target }
            .maxByOrNull { it.lower }
    }

    private fun f9AttachCaptureTelemetry(previewBuilder: Preview.Builder) {
        try {
            androidx.camera.camera2.interop.Camera2Interop.Extender(previewBuilder)
                .setSessionCaptureCallback(exposureControl.callback(f9CaptureCallback))
        } catch (_: Exception) {
            // No Camera2 callback means no invented ISO/shutter/WB HUD.
        }
    }

    private fun f9AeReadout(state: Int?, locked: Boolean?): String =
        when {
            locked == true || state == android.hardware.camera2.CaptureResult.CONTROL_AE_STATE_LOCKED -> "LOCKED"
            state == android.hardware.camera2.CaptureResult.CONTROL_AE_STATE_CONVERGED -> "STABLE"
            state == android.hardware.camera2.CaptureResult.CONTROL_AE_STATE_SEARCHING ||
                state == android.hardware.camera2.CaptureResult.CONTROL_AE_STATE_PRECAPTURE -> "DRIFTING"
            else -> ""
        }

    private fun f9AwbReadout(state: Int?, locked: Boolean?): String =
        when {
            locked == true -> "LOCKED"
            state == android.hardware.camera2.CaptureResult.CONTROL_AWB_STATE_CONVERGED -> "STABLE"
            state == android.hardware.camera2.CaptureResult.CONTROL_AWB_STATE_SEARCHING -> "DRIFTING"
            else -> ""
        }

    // Neither ambient light nor recorder startup owns EV. Only the exposure controller writes it.
    private fun f9UpdateAudioTelemetry(amplitude: Double) {
        audioAmplitude = amplitude.coerceIn(0.0, 1.0)
        // Peak hold is the greatest actual CameraX sample seen in this take.
        // It is deliberately not decayed or smoothed.
        audioPeakAmplitude = maxOf(audioPeakAmplitude, audioAmplitude)
        val levelDbfs =
            if (audioAmplitude > 0.000001) 20.0 * log10(audioAmplitude) else -120.0
        f9AudioPeakDbfs =
            if (audioPeakAmplitude > 0.000001) 20.0 * log10(audioPeakAmplitude) else -120.0
        if (levelDbfs <= -45.0) {
            if (f9SilenceStartedAtMs == 0L) f9SilenceStartedAtMs = SystemClock.elapsedRealtime()
        } else {
            f9SilenceStartedAtMs = 0L
        }
        f9ActiveMic = f9ActiveRecordingMic()
    }

    private fun f9ActiveRecordingMic(): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return null
        return try {
            val audio = getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
            audio.activeRecordingConfigurations
                .firstOrNull()
                ?.audioDevice
                ?.productName
                ?.toString()
                ?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    private fun f9ExposureEv(): Float? {
        val state = camera?.cameraInfo?.exposureState ?: return null
        return state.takeIf { it.isExposureCompensationSupported }
            ?.let { (exposureControl.fresh?.ev ?: exposureControl.ev) * it.exposureCompensationStep.toFloat() }
    }

    private fun f9ActualRemainingMinutes(): Long? {
        if (v255RecordedDurationNs < 1_000_000_000L || v255RecordedBytes <= 0L) return null
        return try {
            val bps = (v255RecordedBytes * 8_000_000_000L / v255RecordedDurationNs)
                .coerceAtLeast(1L)
            val free = StatFs(Environment.getExternalStorageDirectory().path).availableBytes
            ((free * 8L / bps) / 60L).coerceAtLeast(0L)
        } catch (_: Exception) {
            null
        }
    }

    private fun f9InterviewTelemetry(): DevelopUgandaInterviewHudView.Telemetry {
        val level = audioAmplitude.coerceIn(0.000001, 1.0)
        val dbfs = if (recording != null && f9AudioPeakDbfs != null && f9ActiveMic != null)
            20.0 * log10(level) else null
        val pause = f9SilenceStartedAtMs.takeIf { it > 0L }?.let {
            (SystemClock.elapsedRealtime() - it).coerceAtLeast(0L)
        }
        return DevelopUgandaInterviewHudView.Telemetry(
            iso = f9ActualIso,
            shutterNs = f9ActualShutterNs,
            // Camera2 has no universal actual Kelvin/CCT key. Do not estimate it.
            whiteBalanceKelvin = null,
            exposureEv = f9ExposureEv(),
            aeState = f9AeReadout.takeIf { it.isNotBlank() },
            awbState = f9AwbReadout.takeIf { it.isNotBlank() },
            audioDbfs = dbfs,
            peakDbfs = f9AudioPeakDbfs,
            headroomDb = dbfs?.let { -it },
            activeMic = f9ActiveMic,
            timecode = if (recording != null) tc() else null,
            takeNumber = if (recording != null) v260ActiveTakeNumber else null,
            remainingMinutes = f9ActualRemainingMinutes(),
            batteryPercent = batteryPct(),
            thermalState = thermalStateLabel(),
            currentSilenceMs = pause
        )
    }

    private val f9InterviewTelemetryRunnable = object : Runnable {
        override fun run() {
            if (isInterviewCamera() && interviewHudView != null) {
                interviewHudView?.setTelemetry(f9InterviewTelemetry())
                uiHandler.postDelayed(this, 150L)
            }
        }
    }

    private fun f9StartInterviewTelemetry() {
        uiHandler.removeCallbacks(f9InterviewTelemetryRunnable)
        if (isInterviewCamera()) uiHandler.post(f9InterviewTelemetryRunnable)
    }

    private fun f9NewTakeId(mode: String): String {
        val page = runCatching { DevelopUgandaCameraPage.valueOf(mode.uppercase(Locale.US)) }
            .getOrDefault(currentCameraPage())
        val raw = "${page.name}_${SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())}"
        return DevelopUgandaFivemods12Identity.prefixedStem(page, raw)
    }

    private fun f9WeatherAtCapture(): String? = weather.latest.label()

    private fun f9CreateTakeMetadata(takeId: String) =
        DevelopUgandaFivemods9DualOutputExporter.TakeMetadata(
            takeId = takeId,
            mode = currentCameraPage().name,
            detail28 = Detail28.regular(this,currentCameraPage())?.takeIf{it.active && it.auto && mixedSdr()}
                ?.finish29(Colour29.read(this,currentCameraPage()),!exposureControl.fixedWhite && !exposureControl.manual)
                ?.let{vision101?.videoRecipe(it)?:it},
            capturedAtMs = System.currentTimeMillis(),
            operator = reporterName,
            locationName = placeName.takeIf { it.isNotBlank() && it != "Locating…" },
            latitude = lat,
            longitude = lon,
            altitudeM = alt,
            weather = f9WeatherAtCapture(),
            shutterNs = f9ActualShutterNs,
            iso = f9ActualIso,
            interviewDisclaimer = isInterviewCamera(),
            interviewSpeaker = if (isInterviewCamera()) interviewCameraPrefs().getString("speaker_name", "").orEmpty() else "",
            interviewTitleBurnIn = isInterviewCamera() && interviewCameraPrefs().getBoolean("speaker_export", false),
            statusSegment = isStatusCamera(),
            brandSelection = DevelopUgandaBrandMetadataStore.snapshot(this),
            brandCapture = mapOf(
                DevelopUgandaBrandMetadataStore.Tag.GPS_ACCURACY to gnssOverlay().takeIf { accuracy != null },
                DevelopUgandaBrandMetadataStore.Tag.STORY to DevelopUgandaV269StoryDeskStore.storyTitle(this),
                DevelopUgandaBrandMetadataStore.Tag.NETWORK to "Network ${networkType()}",
                DevelopUgandaBrandMetadataStore.Tag.SHOT_GUARD to listOf(motionGuardLabel(), audioGuardLabel()).joinToString(" · "),
                DevelopUgandaBrandMetadataStore.Tag.COMPASS to heading?.let { "Heading ${it.roundToInt()}°" },
                DevelopUgandaBrandMetadataStore.Tag.SPEED_MOTION to speedKmh?.let { "Speed ${it.roundToInt()} km/h" },
                DevelopUgandaBrandMetadataStore.Tag.HORIZON to phoneRollDeg?.let { "Roll ${it.roundToInt()}°" },
                DevelopUgandaBrandMetadataStore.Tag.AUDIO to audioStateLabel,
                DevelopUgandaBrandMetadataStore.Tag.THERMAL to thermalStateLabel(),
                DevelopUgandaBrandMetadataStore.Tag.BATTERY_STORAGE to listOfNotNull(
                    batteryPct()?.let { "Battery $it%" },
                    freeStorageGb()?.let { "Free ${it} GB" }
                ).joinToString(" · ")
            ).mapNotNull { (tag, value) -> value?.takeIf(String::isNotBlank)?.let { tag to it } }.toMap()
        )

    private fun captureBrandTelemetry(elapsedMs: Long) {
        val enabled = f9ActiveTake?.brandSelection?.enabled.orEmpty()
        if (enabled.isEmpty()) return
        val priority = DevelopUgandaBrandMetadataStore.Tag.ACTION
        val recognition = DevelopUgandaBrandMetadataStore.Tag.SUBJECTS
        val fast: (() -> Map<DevelopUgandaBrandMetadataStore.Tag, String?>)? =
            if (mainControlsEnabled() && (priority in enabled || recognition in enabled)) {
                { buildMap {
                    if (priority in enabled) put(priority, when {
                        v255SubjectTracking != "ACTION" -> "Action priority · Off"
                        cleanModeEnabled || !cameraPreviewStreaming || !::directorOverlayView.isInitialized -> "Action priority · Analysis paused"
                        else -> directorOverlayView.recordedActionPriority()
                    })
                    if (recognition in enabled) put(recognition, when {
                        v255SubjectTracking == "OFF" -> "Recognition · Off"
                        v255SubjectTracking == "ACTION" -> null
                        DevelopUgandaTypedDetector.isTypedMode(v255SubjectTracking) -> "$v255SubjectTracking · ${subjectRecognitionReading().replace('\n', ' ')}"
                        else -> "Tracking · $v255SubjectTracking"
                    })
                } }
            } else null
        brandTimeline.sample(elapsedMs, fast) {
            val now = System.currentTimeMillis()
            val freshFix = lastGpsUpdateMs in 1L..now && now - lastGpsUpdateMs <= 30_000L
            fun location(): String? = placeName.takeIf { freshFix && it.isNotBlank() && it != "Locating…" }
            fun coordinates(): String? = lat?.takeIf { freshFix }?.let { latitude ->
                lon?.let { longitude -> String.format(Locale.US, "GPS %.5f, %.5f", latitude, longitude) }
            }
            enabled.filter { it in timedBrandFields }.associateWith { tag ->
                when (tag) {
                    DevelopUgandaBrandMetadataStore.Tag.OPTICS -> listOfNotNull(
                        currentLensDeckLabel(), camera?.cameraInfo?.zoomState?.value?.let { String.format(Locale.US, "%.1f×", it.zoomRatio) },
                        v287FocusModeLabel(), f9ActualIso?.let { "ISO $it" },
                        f9ActualShutterNs?.takeIf { it > 0 }?.let { "1/${(1_000_000_000.0 / it).roundToInt()} s" }
                    ).joinToString(" · ")
                    DevelopUgandaBrandMetadataStore.Tag.GRADE -> v229ColorResolved().let { "LUT · ${it.statusLabel()} · ${it.strength}%" }
                    DevelopUgandaBrandMetadataStore.Tag.TOOLS_1 -> viewfinderControls?.recordedTools(0)
                    DevelopUgandaBrandMetadataStore.Tag.TOOLS_2 -> viewfinderControls?.recordedTools(1)
                    DevelopUgandaBrandMetadataStore.Tag.TOOLS_3 -> viewfinderControls?.recordedTools(2)
                    DevelopUgandaBrandMetadataStore.Tag.TOOLS_4 -> viewfinderControls?.recordedTools(3)
                    DevelopUgandaBrandMetadataStore.Tag.LOCATION -> location()
                    DevelopUgandaBrandMetadataStore.Tag.GPS_COORDS -> coordinates()
                    DevelopUgandaBrandMetadataStore.Tag.GPS_ACCURACY -> accuracy?.takeIf { freshFix }?.let { gnssOverlay() }
                    DevelopUgandaBrandMetadataStore.Tag.ALTITUDE -> alt?.takeIf { freshFix }?.let {
                        String.format(Locale.US, "Altitude %.0f m", it)
                    }
                    DevelopUgandaBrandMetadataStore.Tag.WEATHER -> f9WeatherAtCapture()
                    DevelopUgandaBrandMetadataStore.Tag.COMPASS -> compassAzimuthDeg?.let { "Heading ${it.roundToInt()}°" }
                    DevelopUgandaBrandMetadataStore.Tag.SPEED_MOTION -> speedKmh?.takeIf { freshFix }?.let { "Speed ${it.roundToInt()} km/h" }
                    DevelopUgandaBrandMetadataStore.Tag.HORIZON -> listOfNotNull(
                        phoneRollDeg?.let { "Roll ${it.roundToInt()}°" },
                        phonePitchDeg?.let { "Pitch ${it.roundToInt()}°" }
                    ).joinToString(" · ").takeIf(String::isNotBlank)
                    DevelopUgandaBrandMetadataStore.Tag.NETWORK -> "Network ${networkType()}"
                    DevelopUgandaBrandMetadataStore.Tag.SHOT_GUARD -> "${motionGuardLabel()} · ${audioGuardLabel()}"
                    DevelopUgandaBrandMetadataStore.Tag.AUDIO -> audioStateLabel
                    DevelopUgandaBrandMetadataStore.Tag.THERMAL -> thermalStateLabel()
                    DevelopUgandaBrandMetadataStore.Tag.BATTERY_STORAGE -> listOfNotNull(
                        batteryPct()?.let { "Battery $it%" },
                        freeStorageGb()?.let { "Free ${it} GB" }
                    ).joinToString(" · ").takeIf(String::isNotBlank)
                    else -> null
                }
            }
        }
    }

    private fun f9FinishTakeMetadata(
        initial: DevelopUgandaFivemods9DualOutputExporter.TakeMetadata,
        interview: DevelopUgandaInterviewObservationEngine.InterviewRecordingSummary?
    ): DevelopUgandaFivemods9DualOutputExporter.TakeMetadata {
        val trend =
            if (initial.interviewDisclaimer && interviewBurnInEnabled) {
                interview?.samples
                    ?.mapNotNull { it.channels["COMPOSURE INDEX"] }
                    ?.takeLast(24)
                    ?: emptyList()
            } else {
                emptyList()
            }
        return initial.copy(
            shutterNs = f9ActualShutterNs ?: initial.shutterNs,
            iso = f9ActualIso ?: initial.iso,
            interviewReadings = interview,
            interviewPlan = readings27?.finish(if(initial.interviewTitleBurnIn)initial.interviewSpeaker else "",
                interviewTakeMarkers.map{mark->mark.elapsedMs}),
            composureTrend = trend,
            recognition = if (mainControlsEnabled()) recognitionTimeline.finish() else emptyList(),
            brandTelemetry = brandTimeline.finish(),
            interviewMarkers = if (initial.interviewDisclaimer) interviewTakeMarkers.toList() else emptyList()
        )
    }

    private fun f9HandleDualOutput(outcome: DevelopUgandaFivemods9DualOutputExporter.Outcome) {
        studioReview?.onExportReady(outcome.cleanUri, outcome.brandUri, outcome.recognitionUri)
        if (studioPrefs.getString("original", null) == outcome.cleanUri.toString()) {
            studioPrefs.edit().putString("boxes_copy", outcome.recognitionUri?.toString())
                .putString("branded_copy", outcome.brandUri?.toString()).apply()
        }
        statusView.text = outcome.detail
        statusView.setTextColor(
            if (outcome.complete) DevelopUgandaFivemods8Theme.accent
            else DevelopUgandaFivemods8Theme.warning
        )
        val currentGraph = outcome.take.interviewDisclaimer && graphTakeId == outcome.take.takeId
        if(currentGraph && outcome.take.interviewPlan?.on("Burn into video")==true && !outcome.complete){
            val reason=outcome.detail.substringAfterLast(": ").take(100)
            if(::brandResultView.isInitialized){
                brandResultGeneration++
                brandResultView.setFailure("Analysis missing · tap to retry",reason)
                brandResultView.isFocusable=true
                brandResultView.setOnClickListener{rebuildInterview48()}
            }
            toast("Original kept • $reason")
            return
        }
        if (::brandResultView.isInitialized && (!outcome.take.interviewDisclaimer || currentGraph)) {
            val generation = ++brandResultGeneration
            if (outcome.complete) {
                brandResultView.setSuccess(
                    "Camera burn-in ready",
                    "Open Review last take to play the annotated video.",
                )
            } else {
                brandResultView.setFailure(
                    "BRAND FAILED",
                    outcome.detail.lowercase(Locale.US),
                )
            }
            if (outcome.recognitionUri != null) {
                val uri = outcome.recognitionUri
                brandResultView.setSuccess("Play recognition video", "View the saved item boxes and names")
                brandResultView.isFocusable = true
                brandResultView.setOnClickListener { openInterviewVideo(uri) }
                uiHandler.postDelayed({ if (brandResultGeneration == generation) brandResultView.visibility = View.GONE }, 10_000L)
            } else if (currentGraph && outcome.brandUri != null) {
                val uri = outcome.brandUri
                if(outcome.take.interviewPlan?.on("Burn into video")==false)
                    brandResultView.setSuccess("Play interview", "Movement graphics off")
                else brandResultView.setSuccess("Play facial analysis", if(outcome.review47!=null)"Review master also ready in Interview → Review" else "Open Interview → Review for reports")
                brandResultView.isFocusable = true
                brandResultView.setOnClickListener { openInterviewVideo(uri) }
            } else uiHandler.postDelayed({
                if (brandResultGeneration == generation && ::brandResultView.isInitialized) {
                    brandResultView.visibility = View.GONE
                }
            }, 2_400L)
        }
        if (!outcome.complete) {
            toast(if(outcome.cleanUri.scheme=="file")"Export failed • clean master kept in Interview settings"
                else "${outcome.take.takeId}: BRAND MISSING • CLEAN is in Gallery")
            return
        }
        if (outcome.take.interviewDisclaimer && outcome.brandUri != null) {
            if(currentGraph && outcome.take.interviewPlan?.on("Burn into video")==true)
                interviewCameraPrefs().edit().putString("last_graph_video", outcome.brandUri.toString()).apply()
            toast(if(outcome.take.interviewPlan?.on("Burn into video")==false)"Interview saved without movement graphics"
                else "Facial analysis saved • Gallery → DU Facial Analysis")
        } else toast("${outcome.take.takeId}: CLEAN + BRAND saved to Gallery")
        when (outcome.take.mode) {
            "STATUS" -> outcome.brandUri?.let {
                exportAdditiveDelivery(it, "${outcome.take.takeId}_BRAND")
            }
        }
    }

    internal fun openInterviewVideo(uri: Uri) {
        runCatching { startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW)
            .setDataAndType(uri, "video/mp4").addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)) }
            .onFailure { toast("Saved video could not be opened") }
    }

    private fun markInterviewAnswer() {
        if (recording == null || f9ActiveTake == null) return
        val extra = (SystemClock.elapsedRealtimeNanos() - interviewStatusAtNs).coerceIn(0, 1_000_000_000L)
        val mark = (v255RecordedDurationNs + extra) / 1_000_000L
        if (interviewTakeMarkers.lastOrNull()?.let { mark - it.elapsedMs < 400 } == true) return
        interviewTakeMarkers.add(InterviewTakeMarker(mark))
        interviewMarkerButton?.text = "Mark answer · ${interviewTakeMarkers.size}"
        toast("Answer ${interviewTakeMarkers.size} marked")
    }

    private fun interviewSpeakerSettings() {
        if (recording != null) { toast("Finish this take to change the speaker title"); return }
        val prefs = interviewCameraPrefs()
        val field = android.widget.EditText(this).apply {
            hint = "Speaker’s display name"
            setSingleLine()
            filters = arrayOf(android.text.InputFilter.LengthFilter(64))
            setText(prefs.getString("speaker_name", ""))
        }
        val burn = android.widget.CheckBox(this).apply {
            text = "Show the title and answer markers in BRAND"
            isChecked = prefs.getBoolean("speaker_export", false)
        }
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), 0, dp(20), dp(12))
            addView(field)
            addView(burn)
        }
        AlertDialog.Builder(this).setTitle("Interview speaker").setView(body)
            .setPositiveButton("Save") { _, _ ->
                val name = field.text.toString().filterNot(Char::isISOControl).trim()
                prefs.edit().putString("speaker_name", name).putBoolean("speaker_export", burn.isChecked).apply()
                interviewHudView?.speaker = name
            }.setNegativeButton("Cancel", null).show()
    }

    private fun f9ShowInterviewSettingsSheet() {
        val items = arrayOf("Focus and framing", "Readings and graphs", "Preview layout",
            "Play facial analysis", "More settings", "Speaker and answer marks", "Replay last interview", "Interview Intelligence",
            "Burn into saved video", "Rebuild last interview")
        AlertDialog.Builder(this)
            .setTitle("Interview settings")
            .setItems(items) { _, which ->
                when (which) {
                    9 -> if(hasOriginal48())rebuildInterview48() else pickInterview48()
                    8 -> pickInterview48()
                    7 -> readings27?.show()
                    0 -> interviewPictureControls()
                    1 -> f9ShowInterviewReadoutOptions()
                    2 -> {
                        val detailed = interviewCameraPrefs().getBoolean("detailed_preview", false)
                        AlertDialog.Builder(this).setTitle("Preview layout")
                            .setSingleChoiceItems(arrayOf("Essential · guest status", "Detailed · all readings"), if (detailed) 1 else 0) { dialog, choice ->
                                interviewCameraPrefs().edit().putBoolean("detailed_preview", choice == 1).apply()
                                interviewHudView?.detailedPreview = choice == 1
                                dialog.dismiss()
                            }.setNegativeButton("Cancel", null).show()
                    }
                    4 -> AlertDialog.Builder(this).setTitle("More settings")
                        .setItems(arrayOf("Camera setup", "View and guides", "Recording safeguards", "Shot tools and metadata", "Reset camera")) { _, item ->
                            when (item) {
                                0 -> f9ShowInterviewCameraSettings()
                                1 -> f9ShowInterviewViewSettings()
                                2 -> f9ShowInterviewSafetySettings()
                                3 -> f9ShowInterviewDirectorSettings()
                                4 -> AlertDialog.Builder(this).setTitle("Reset camera settings?")
                                    .setNegativeButton("Cancel", null)
                                    .setPositiveButton("Reset") { _, _ -> resetReportCameraSettings() }.show()
                            }
                        }.setNegativeButton("Back") { _, _ -> f9ShowInterviewSettingsSheet() }.show()
                    5 -> interviewSpeakerSettings()
                    6 -> {
                        val uri = interviewCameraPrefs().getString("last_interview_clean", null)
                        if (uri == null) toast("Record an interview to open Take Replay")
                        else openTakeReplay(Uri.parse(uri))
                    }
                    3 -> {
                        val uri = interviewCameraPrefs().getString("last_graph_video", null)
                        if (uri == null) toast("Record an interview and wait for graph export to finish")
                        else openInterviewVideo(Uri.parse(uri))
                    }
                }
            }
            .setPositiveButton("Done", null)
            .show().also { dialog ->
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).apply {
                    isAllCaps = false
                    setTextColor(DevelopUgandaFivemods8Theme.content)
                }
            }
    }

    private fun interviewSwitchFocus() {
        if(exposureControl.pinned)return
        val cam = camera ?: return
        val token = ++interviewRackToken
        val control = Camera2CameraControl.from(cam.cameraControl)
        fun restore() {
            if (camera !== cam || token != interviewRackToken) return
            val config = androidx.camera.core.impl.MutableOptionsBundle.from(control.getCaptureRequestOptions())
            for (key in listOf(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.LENS_FOCUS_DISTANCE)) {
                config.listOptions().firstOrNull { it.token == key }?.let { config.removeOption(it) }
            }
            control.setCaptureRequestOptions(CaptureRequestOptions.Builder.from(config).build())
            interviewRack = false
            interviewMeterAt = 0L
        }
        if (interviewRack) restore()
        if (!interviewSmooth) return
        val from = interviewLensDistance ?: return
        val to = directorOverlayView.interviewTargetId?.let { interviewDistances[it] } ?: return
        val info = Camera2CameraInfo.from(cam.cameraInfo)
        if (info.getCameraCharacteristic(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES)?.contains(CaptureRequest.CONTROL_AF_MODE_OFF) != true) return
        interviewRack = true
        fun step(i: Int) {
            if (camera !== cam || token != interviewRackToken) return
            val t = i / 8f
            val blend = t * t * (3f - 2f * t)
            val future = control.addCaptureRequestOptions(CaptureRequestOptions.Builder()
                .setCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_OFF)
                .setCaptureRequestOption(CaptureRequest.LENS_FOCUS_DISTANCE, from + (to-from) * blend).build())
            future.addListener({
                if (token == interviewRackToken && camera === cam) {
                    if (!runCatching { future.get() }.isSuccess || i == 8) restore()
                    else uiHandler.postDelayed({ step(i + 1) }, 50L)
                }
            }, ContextCompat.getMainExecutor(this))
        }
        step(0)
    }

    private fun interviewMeterFace(x: Float, y: Float) {
        if(exposureControl.tracksManually)return
        val cam = camera ?: return
        val now = SystemClock.elapsedRealtime()
        if (interviewLensOwner !== cam) {
            if (interviewLensOwner != null) directorOverlayView.resetInterviewGuests()
            interviewLensOwner = cam
            interviewDistances.clear()
            interviewRackToken++
            interviewRack = false
        }
        if(interviewRack)return
        val sensor=exposureControl.fresh
        val guest=directorOverlayView.interviewTargetId
        if(interviewMeterAt!=0L && !trackingWindow.due(x,y,.04f,guest,sensor?.lens,cam,
                now-interviewMeterAt,900L,TrackingWindow.focused(sensor?.af),
                SubjectFocus.inTransit(sensor?.afMode,sensor?.af,sensor?.lensState)))return
        trackingWindow.remember(x,y,.04f,guest,sensor?.lens,cam)
        interviewMeterAt = now
        val point = previewView.meteringPointFactory.createPoint(x * previewView.width, y * previewView.height, 0.16f)
        val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF).disableAutoCancel().build()
        if (!cam.cameraInfo.isFocusMeteringSupported(action)) return
        val future = cam.cameraControl.startFocusAndMetering(action)
        directorOverlayView.interviewFocus = "Focusing"
        future.addListener({
            if (cam === camera && interviewMeterAt == now && guest==directorOverlayView.interviewTargetId) {
                val confirmed = runCatching { future.get().isFocusSuccessful }.getOrDefault(false)
                if (confirmed) directorOverlayView.interviewTargetId?.let { id ->
                    interviewLensDistance?.let { distance -> interviewDistances[id] = distance }
                }
                directorOverlayView.interviewFocus = if (confirmed)
                    "Focus confirmed" else "Focus unconfirmed"
                directorOverlayView.invalidate()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun interviewPictureControls() {
        val cam = camera ?: return
        val info = Camera2CameraInfo.from(cam.cameraInfo)
        val controls = mutableListOf("Select / assign A", "Select / assign B", "Framing guide")
        if ((info.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE) ?: 0f) > 0f &&
            info.getCameraCharacteristic(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES)?.contains(CaptureRequest.CONTROL_AF_MODE_OFF) == true)
            controls += if (interviewSmooth) "Focus transition: smooth" else "Focus transition: direct"
        val exposure = cam.cameraInfo.exposureState
        if (exposure.isExposureCompensationSupported) controls += "Face brightness"
        if (info.getCameraCharacteristic(CameraCharacteristics.CONTROL_AE_LOCK_AVAILABLE) == true)
            controls += if (interviewAeLock) "Unlock exposure" else "Lock exposure"
        if (info.getCameraCharacteristic(CameraCharacteristics.CONTROL_AWB_LOCK_AVAILABLE) == true)
            controls += if (interviewWbLock) "Unlock colour" else "Lock colour"
        AlertDialog.Builder(this).setTitle("Interview picture").setItems(controls.toTypedArray()) { _, index ->
            when (val option = controls[index]) {
                "Select / assign A", "Select / assign B" -> directorOverlayView.chooseInterviewSlot(index)
                "Focus transition: smooth", "Focus transition: direct" -> { interviewSmooth = !interviewSmooth; toast(if (interviewSmooth) "Smooth after both faces have confirmed focus" else "Direct focus") }
                "Framing guide" -> AlertDialog.Builder(this).setTitle("Preview framing")
                    .setItems(arrayOf("Hidden", "Guest left", "Guest right", "Two people")) { _, guide ->
                        directorOverlayView.interviewGuide = guide
                        directorOverlayView.invalidate()
                    }.show()
                "Face brightness" -> {
                    val range = exposure.exposureCompensationRange
                    val slider = android.widget.SeekBar(this).apply {
                        max = range.upper - range.lower
                        progress = exposureControl.ev - range.lower
                    }
                    AlertDialog.Builder(this).setTitle("Face exposure compensation").setView(slider)
                        .setPositiveButton("Apply") { _, _ -> exposureControl.setEv(range.lower + slider.progress) }.show()
                }
                else -> {
                    val ae = option.endsWith("exposure")
                    val locked = option.startsWith("Lock")
                    if (recording!=null) toast("Exposure and colour stay fixed during recording")
                    else if(ae) exposureControl.choose(locked,exposureControl.wantWb)
                    else exposureControl.whiteBalance(locked)
                }
            }
        }.show()
    }

    private fun f9ShowInterviewCameraSettings() {
        val items = arrayOf(
            "SCENE • ${sceneModes[sceneIndex]}",
            "LOOK • ${lookModes[lookIndex]}",
            "FORMAT • ${qualityDeckLabel()}",
            "CAPTURE • ${captureModes[captureModeIndex]}",
            "COLOR • ${v229ColorDeckLabel()}"
        )
        AlertDialog.Builder(this)
            .setTitle("INTERVIEW • CAMERA")
            .setItems(items) { _, which ->
                when (which) {
                    0 -> showReportSceneDropdown(settingsButton)
                    1 -> showReportLookDropdown(settingsButton)
                    2 -> showReportQualityDropdown(settingsButton)
                    3 -> showReportCaptureDropdown(settingsButton)
                    4 -> showV233ColorDropdown(settingsButton)
                }
            }
            .setPositiveButton("DONE", null)
            .show()
    }

    private fun f9ShowInterviewViewSettings() {
        AlertDialog.Builder(this)
            .setTitle("INTERVIEW • VIEW")
            .setItems(arrayOf("VIEW", "GUIDES", "AUTO UI")) { _, which ->
                when (which) {
                    0 -> showReportViewDropdown(settingsButton)
                    1 -> showReportGuidesDropdown(settingsButton)
                    2 -> showReportAutoUiDropdown(settingsButton)
                }
            }
            .setPositiveButton("DONE", null)
            .show()
    }

    private fun f9ShowInterviewSafetySettings() {
        AlertDialog.Builder(this)
            .setTitle("INTERVIEW • OPERATOR SAFETY")
            .setItems(arrayOf("OPERATOR LOCK", "RECORDING VERIFY")) { _, which ->
                when (which) {
                    0 -> showReportLockDropdown(settingsButton)
                    1 -> showReportIntegrityDropdown(settingsButton)
                }
            }
            .setPositiveButton("DONE", null)
            .show()
    }

    private fun f9ShowInterviewDirectorSettings() {
        val items = arrayOf(
            "AUTO DIRECTOR",
            "SHOT ASSIST",
            "DIRECTOR GUIDANCE",
            "MATCH LAST SHOT",
            "CAMERA HEALTH",
            "BRAND METADATA"
        )
        AlertDialog.Builder(this)
            .setTitle("INTERVIEW • DIRECTOR / METADATA")
            .setItems(items) { _, which ->
                when (which) {
                    0 -> toggleAutoDirector()
                    1 -> cycleShotAssist()
                    2 -> toggleDirectorGuidance()
                    3 -> matchLastShotContinuity()
                    4 -> openV227CameraHealth()
                    5 -> openV228BrandMetadataStudio()
                }
            }
            .setPositiveButton("DONE", null)
            .show()
    }

    private fun f9ShowInterviewReadoutOptions() {
        var analysis = interviewAnalysisEnabled
        var twoShot = interviewTwoShotEnabled
        var brandTrend = interviewBurnInEnabled
        val labels = arrayOf(
            "Measure visible face movements",
            "Wait for me to select a guest",
            "Include the additional composure trend"
        )
        AlertDialog.Builder(this)
            .setTitle("Readings and graphs")
            .setMultiChoiceItems(labels, booleanArrayOf(analysis, twoShot, brandTrend)) { _, which, checked ->
                when (which) {
                    0 -> analysis = checked
                    1 -> twoShot = checked
                    2 -> brandTrend = checked
                }
            }
            .setPositiveButton("SAVE") { _, _ ->
                if(readings27?.rolling==true){toast("Finish this take before changing readings");return@setPositiveButton}
                if(analysis && readings27?.allowed!=true){readings27?.show();return@setPositiveButton}
                interviewAnalysisEnabled = analysis
                interviewTwoShotEnabled = twoShot
                readings27?.prefs?.edit()?.putBoolean("readings",analysis)?.apply()
                readings27?.reset()
                // BRAND itself is mandatory. This governs only optional trend text.
                interviewBurnInEnabled = brandTrend
                interviewObservationEngine?.setAnalysisEnabled(analysis)
                interviewObservationEngine?.setRequireExplicitSubjectSelection(twoShot)
                interviewObservationEngine?.setBurnInEnabled(brandTrend)
                interviewHudView?.setAnalysisEnabled(analysis)
                directorOverlayView.setTrackingMode(if (twoShot) "OFF" else "PRIMARY FACE")
                saveInterviewCameraPreferences()
            }
            .setNegativeButton("CANCEL", null)
            .show()
    }

    private fun f9ConstrainInterviewControls() {
        if (!isInterviewCamera()) return
        listOf(
            modeRow, identityRow, reportToolsRow, reportAdvancedRow,
            reportDisplayRow, reportOutputRow, reportDirectorRow,
            zoomRow, exposureRow
        ).forEach { it.visibility = View.GONE }
        if (::previewNarrationPanel.isInitialized) previewNarrationPanel.visibility = View.GONE
        if (::audioGuardView.isInitialized) audioGuardView.visibility = View.GONE
        if (::thermalGuardView.isInitialized) thermalGuardView.visibility = View.GONE
        settingsButton.text = "SETTINGS • INTERVIEW"
    }

    private fun attachCameraPreviewRecovery() {
        val stateView = TextView(this).apply {
            tag = "gi5_camera_startup_state"
            text = "Opening camera…"
            contentDescription = "Camera preview is starting"
            gravity = Gravity.CENTER
            textSize = 13f
            typeface = Typeface.MONOSPACE
            setTextColor(DevelopUgandaFivemods8Theme.content)
            setBackgroundColor(Color.TRANSPARENT)
            setPadding(dp(24), dp(12), dp(24), dp(12))
            isClickable = false
            isFocusable = false
        }
        cameraRecoveryView = stateView
        val stateParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        ).apply {
            gravity = Gravity.CENTER
        }
        root.addView(stateView, stateParams)

        previewView.previewStreamState.observe(this) { streamState ->
            when (streamState) {
                PreviewView.StreamState.STREAMING -> {
                    cameraPreviewStreaming = true
                    vision101?.field?.live()
                    startHelpers102()
                    cameraPreviewRecoveryAttempts = 0
                    uiHandler.removeCallbacks(delayedIdleMessage19)
                    uiHandler.removeCallbacks(cameraPreviewWatchdogRunnable)
                    stateView.visibility = View.GONE
                    stateView.isClickable = false
                    stateView.isFocusable = false
                }
                PreviewView.StreamState.IDLE -> {
                    cameraPreviewStreaming = false
                    if (cameraUiReady && cameraActivityResumed) {
                        uiHandler.removeCallbacks(delayedIdleMessage19)
                        if(recording!=null){
                            showCameraRecoveryState("PREVIEW INTERRUPTED • RECORDING REMAINS PROTECTED",false)
                        }else if(stateView.visibility!=View.VISIBLE){
                            uiHandler.postDelayed(delayedIdleMessage19,650L)
                        }
                        scheduleCameraPreviewRecovery(CAMERA_PREVIEW_START_TIMEOUT_MS)
                    }
                }
            }
        }
    }

    private fun scheduleCameraPreviewRecovery(delayMs: Long) {
        uiHandler.removeCallbacks(cameraPreviewWatchdogRunnable)
        uiHandler.postDelayed(cameraPreviewWatchdogRunnable, delayMs)
    }

    private fun showCameraRecoveryState(message: String, actionable: Boolean) {
        cameraRecoveryView?.apply {
            text = message
            contentDescription = message
            visibility = View.VISIBLE
            isClickable = actionable
            isFocusable = actionable
            setOnClickListener(
                if (actionable) {
                    View.OnClickListener {
                        cameraPreviewRecoveryAttempts = 0
                        showCameraRecoveryState("RETRYING CAMERA", actionable = false)
                        requestPermissionsAndStart()
                        scheduleCameraPreviewRecovery(CAMERA_PREVIEW_START_TIMEOUT_MS)
                    }
                } else {
                    null
                },
            )
        }
    }

    private fun handleCameraPreviewTimeout() {
        if (
            !cameraUiReady ||
            !cameraActivityResumed ||
            cameraPreviewStreaming ||
            isFinishing ||
            isDestroyed
        ) {
            return
        }

        if (
            ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) !=
                PackageManager.PERMISSION_GRANTED
        ) {
            showCameraRecoveryState(
                "CAMERA PERMISSION REQUIRED • TAP TO RETRY",
                actionable = true,
            )
            return
        }

        if (recording != null) {
            showCameraRecoveryState(
                "PREVIEW INTERRUPTED • RECORDING REMAINS PROTECTED",
                actionable = false,
            )
            return
        }

        if (cameraPreviewRecoveryAttempts >= CAMERA_PREVIEW_RECOVERY_MAX_ATTEMPTS) {
            val failure = IllegalStateException(
                "Camera preview stayed idle after $CAMERA_PREVIEW_RECOVERY_MAX_ATTEMPTS isolated session restarts",
            )
            DevelopUgandaV28012RuntimeGuard.recordUiFault(
                this,
                "CAMERA PREVIEW",
                failure,
            )
            showCameraRecoveryState(
                deviceIssue973()?:"CAMERA UNAVAILABLE • TAP TO RETRY",
                actionable = true,
            )
            return
        }

        cameraPreviewRecoveryAttempts += 1
        showCameraRecoveryState(
            "RECOVERING CAMERA • $cameraPreviewRecoveryAttempts/$CAMERA_PREVIEW_RECOVERY_MAX_ATTEMPTS",
            actionable = false,
        )
        runCatching {
            if (provider == null) startCamera() else bindCamera()
        }.onFailure { error ->
            DevelopUgandaV28012RuntimeGuard.recordUiFault(
                this,
                "CAMERA PREVIEW RESTART",
                error,
            )
        }
        scheduleCameraPreviewRecovery(CAMERA_PREVIEW_START_TIMEOUT_MS)
    }

    private fun startCamera() {
        if (
            !cameraUiReady ||
            !cameraActivityResumed ||
            isFinishing ||
            isDestroyed
        ) {
            return
        }
        if (provider != null) {
            bindCamera()
            return
        }
        if (cameraProviderRequestInFlight) return

        cameraOwnershipGeneration += 1L
        val requestGeneration = cameraOwnershipGeneration
        cameraProviderRequestGeneration = requestGeneration
        cameraProviderRequestInFlight = true

        val future = try {
            ProcessCameraProvider.getInstance(this)
        } catch (failure: Throwable) {
            cameraProviderRequestInFlight = false
            cameraStartFailure("CAMERA PROVIDER", failure)
            return
        }

        future.addListener({
            if (cameraProviderRequestGeneration == requestGeneration) {
                cameraProviderRequestInFlight = false
            }
            if (
                requestGeneration != cameraOwnershipGeneration ||
                !cameraActivityResumed ||
                isFinishing ||
                isDestroyed
            ) {
                return@addListener
            }
            try {
                provider = future.get()
                bindCamera()
            } catch (failure: Throwable) {
                cameraStartFailure("CAMERA START", failure)
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun cameraStartFailure(area: String, failure: Throwable) {
        releaseIdleCameraOwnership(clearProvider = true)
        performance973.fault=Performance973.opening(failure)
        toast(Performance973.opening(failure))
        DevelopUgandaV28012RuntimeGuard.recordUiFault(
            this,
            area,
            failure,
        )
        showCameraRecoveryState(
            "CAMERA COULD NOT START • TAP TO RETRY",
            actionable = true,
        )
    }

    private fun bindCamera() {
        if (zoomBurstCapturing && cameraActivityResumed) {
            bindAfterZoomBurst=true
            return
        }
        if (
            !cameraUiReady ||
            !cameraActivityResumed ||
            isFinishing ||
            isDestroyed ||
            recording != null
        ) {
            return
        }
        if (cameraBindInProgress) {
            cameraBindRequested = true
            return
        }

        cameraBindInProgress = true
        try {
            bindCameraSession()
        } catch (failure: Throwable) {
            cameraBindRequested = false
            releaseIdleCameraOwnership(clearProvider = false)
            DevelopUgandaV28012RuntimeGuard.recordUiFault(
                this,
                "CAMERA BIND",
                failure,
            )
            showCameraRecoveryState(
                "CAMERA RELEASED • TAP TO RETRY",
                actionable = true,
            )
        } finally {
            cameraBindInProgress = false
            if (
                cameraBindRequested &&
                cameraActivityResumed &&
                !isFinishing &&
                !isDestroyed
            ) {
                cameraBindRequested = false
                uiHandler.post { bindCamera() }
            }
        }
    }

    private fun bindCameraSession() {
        auto101=false;vision101?.resetFrame()
        val p = provider ?: return

        // Never tear down an active CameraX recording because a UI preference,
        // telemetry refresh, or lens event arrives while the user is shooting.
        if (recording != null || exposureControl.betweenSegments) return
        if (viewfinderControls?.measuringHighlights != true && viewfinderControls?.showingAperture != true && viewfinderControls?.showingNight != true)
            viewfinderControls?.hideExposure()
        exposureControl.detach()
        performance973.cadence.clear()
        proBindAt=SystemClock.elapsedRealtime()
        cameraPreviewStreaming = false
        if (::directorOverlayView.isInitialized) directorOverlayView.invalidatePendingFrames()
        subjectZoomBaseline = null
        subjectZoomLastSeen = 0L
        tikTokSessionFps = null
        coreFocusGeneration += 1L

        applyThermalSafeProfileIfNeeded()

        p.unbindAll()

        try {
            overlayEffect?.close()
        } catch (_: Exception) {
        }

        overlayEffect = null

        if (
            selectedCameraDeviceId != null &&
            !DevelopUgandaLensIntelligence.hasCamera(
                p,
                selectedCameraDeviceId
            )
        ) {
            selectedCameraDeviceId =
                null
        }

        val plainSelector =
            DevelopUgandaLensIntelligence.selectorFor(
                p,
                selectedCameraDeviceId,
                useFront
            )

        val selectedCameraInfo =
            try {
                p.getCameraInfo(plainSelector)
            } catch (_: Exception) {
                null
            }

        val stillRequested=captureModes[captureModeIndex]=="PHOTO"
        val chosen=if(stillRequested) PhotoSettings.read(this,stillPage()) else PhotoSettings()
        if(chosen.vendor && CameraDeviceProbe.latest==null && !lastProbeAttempt) {
            lastProbeAttempt=true
            statusView.text="Checking manufacturer modes"
            PhotoControls.probe(this){bindCamera()}
            return
        }
        val vendorSelector=if(chosen.vendor) StillCapabilities.vendorSelector(selectedCameraInfo,chosen.engine) else null
        boundPhoto=when {
            chosen.vendor && vendorSelector==null -> {toast("Vendor mode unavailable here · standard JPEG");PhotoSettings()}
            chosen.raw && !StillCapabilities.raw(selectedCameraInfo) -> {toast("RAW pair unavailable on this lens · JPEG only");chosen.copy(raw=false)}
            else -> chosen
        }
        var selector=vendorSelector ?: plainSelector
        // Resolve the UI's FORMAT / HDR / stabilization choices against the
        // camera's actual CameraX capabilities before opening an encoder.
        resolution.attach(selectedCameraInfo,legacyWantsVideoHdr())
        if(!masterVideo.prepare(selectedCameraInfo,resolution,!stillRequested,if(nightRate.bound)30 else proFps,::bindCamera)){
            statusView.text="Checking camera and encoder"
            return
        }
        val preferredQualities = resolution.order(buildQualityOrder()).let { order ->
            if(vision101?.on("maximum")==true && resolution.wanted=="Auto" && order.firstOrNull()!=Quality.HD)
                (listOf(Quality.UHD,Quality.QHD,Quality.FHD,Quality.HD)+order).distinct() else order
        }
        var selectedQuality = Quality.HIGHEST
        var sdrProfiles: List<Quality> = emptyList()
        var selectedDynamicRange = DynamicRange.SDR
        var enableVideoStabilization = false

        if (selectedCameraInfo != null) {
            try {
                val capabilities =
                    Recorder.getVideoCapabilities(selectedCameraInfo)
                val sdrQualities = capabilities.getSupportedQualities(DynamicRange.SDR)
                sdrProfiles = sdrQualities

                fun selectFrom(available: List<Quality>): Quality {
                    return preferredQualities.firstOrNull { it in available }
                        ?: listOf(Quality.FHD, Quality.HD, Quality.UHD)
                            .firstOrNull { it in available }
                        ?: available.firstOrNull()
                        ?: Quality.HIGHEST
                }

                selectedQuality = selectFrom(sdrQualities)

                if (
                    wantsVideoHdr() &&
                    capabilities.supportedDynamicRanges.contains(DynamicRange.HLG_10_BIT)
                ) {
                    val hdrQualities =
                        capabilities.getSupportedQualities(DynamicRange.HLG_10_BIT)
                    val keepUhd=preferredQualities.firstOrNull()==Quality.UHD &&
                        Quality.UHD in sdrQualities && Quality.UHD !in hdrQualities &&
                        !stillRequested && Colour29.video(this,currentCameraPage()).let{it.enabled && it.match}
                    if(keepUhd)toast("4K HDR unavailable on this lens · keeping 4K SDR")
                    if (hdrQualities.isNotEmpty() && !keepUhd) {
                        selectedQuality = selectFrom(hdrQualities)
                        selectedDynamicRange = DynamicRange.HLG_10_BIT
                    }
                }

                enableVideoStabilization =
                        !(viewfinderControlsEnabled() && (vision101==null||Main13.mode(this)==0) && proSensor.optical == CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE_ON) && wantsVideoStabilization() &&
                        capabilities.isStabilizationSupported
            } catch (_: Exception) {
                // Delegate to CameraX when the vendor omits profile metadata.
                selectedQuality = Quality.HIGHEST
                selectedDynamicRange = DynamicRange.SDR
                enableVideoStabilization = false
            }
        }

        coreDeliveredBitrateBps = resolution.captureRate(coreBitrateFor(selectedQuality),selectedQuality,requestedVideoFps(),
            (mainControlsEnabled() && proMbps!=null) || v257BitrateModeState=="SAFE")
        masterVideo.format?.let {f->
            selectedQuality=f.quality
            selectedDynamicRange=f.range
            enableVideoStabilization=false
            if(proMbps==null && v257BitrateModeState!="SAFE")coreDeliveredBitrateBps=f.bitrate
        }
        vision101?.engine?.let { e->
            if(masterVideo.format==null && proMbps==null && v257BitrateModeState!="SAFE" && !stillRequested){
                coreDeliveredBitrateBps=e.rate(coreDeliveredBitrateBps,selectedDynamicRange==DynamicRange.HLG_10_BIT)
            }
        }
        val deliveredQualityLabel = coreQualityLabel(selectedQuality)
        coreDeliveredProfileLabel = when {
            preferredQualities.firstOrNull() == selectedQuality ->
                "$deliveredQualityLabel DEVICE"
            else -> "${qualityDeckLabel()} → $deliveredQualityLabel"
        }
        activeVideoFpsLabel =
            if (qualityModes[qualityIndex] == "LOW LIGHT") {
                "AUTO LOW-LIGHT FPS"
            } else {
                "AUTO FPS"
            }
        activeVideoStabilizationLabel =
            when {
                enableVideoStabilization -> "STAB ON"
                wantsVideoStabilization() -> "STAB UNSUPPORTED"
                else -> "STAB OFF"
            }
        activeVideoDynamicRangeLabel =
            when {
                selectedDynamicRange == DynamicRange.HLG_10_BIT -> "HLG10 HDR"
                wantsVideoHdr() -> "SDR HDR-FALLBACK"
                else -> "SDR"
            }
        activeVideoAspectLabel =
            DevelopUgandaFieldIntelligencePanel.activeFormatLabel(this)

        val surfaceGeneration = ++hdrSurfaceGeneration
        previewRange = null
        val finder=FinderPlan.read(this,currentCameraPage()).let{
            it.copy(full=it.full||vision101?.on("fit",false)==true,lines=if(vision101?.on("adaptive")==true&&pressure101())720 else it.lines)
        }
        val fourThree=captureModes[captureModeIndex]=="PHOTO" || (mainControlsEnabled() && proAspect==AspectRatio.RATIO_4_3)
        previewView.scaleType=finder.scale(tabletop?.active==true)
        val previewBuilder = finder.configure(Preview.Builder(),fourThree)
        f9AttachCaptureTelemetry(previewBuilder)
        val preview = previewBuilder
            .build()
            .also {
                if (!mainControlsEnabled()) it.setSurfaceProvider(previewView.surfaceProvider)
                else it.setSurfaceProvider { request ->
                    if (surfaceGeneration != hdrSurfaceGeneration) {
                        request.willNotProvideSurface()
                    } else {
                        val hdr = request.dynamicRange == DynamicRange.HLG_10_BIT && hlgDisplay()
                        val mode = if (hdr) PreviewView.ImplementationMode.PERFORMANCE else PreviewView.ImplementationMode.COMPATIBLE
                        if (previewView.implementationMode != mode) previewView.implementationMode = mode
                        useHdrWindow(hdr)
                        previewRange = request.dynamicRange
                        previewView.surfaceProvider.onSurfaceRequested(request)
                    }
                }
            }

        val photoMode =
            captureModes[captureModeIndex] == "PHOTO"

        if (nightRate.queued != null) {
            nightRate.bind(nightScope(selectedCameraInfo), supportsNight30(selectedCameraInfo))
        }
        videoCapture = null
        imageCapture = null

        val photoTuning=if(photoMode)photoPlan() else PhotoPlan()
        fun jpegSelector(high:Boolean)=androidx.camera.core.resolutionselector.ResolutionSelector.Builder()
            .setAllowedResolutionMode(if(high)androidx.camera.core.resolutionselector.ResolutionSelector.PREFER_HIGHER_RESOLUTION_OVER_CAPTURE_RATE
                else androidx.camera.core.resolutionselector.ResolutionSelector.PREFER_CAPTURE_RATE_OVER_HIGHER_RESOLUTION)
            .setResolutionStrategy(androidx.camera.core.resolutionselector.ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY)
            .build()
        if (photoMode) {
            val formats=selectedCameraInfo?.let { runCatching { ImageCapture.getImageCaptureCapabilities(it).supportedOutputFormats }.getOrNull() }.orEmpty()
            if (mainControlsEnabled() && proPhotoFormat !in formats) proPhotoFormat=ImageCapture.OUTPUT_FORMAT_JPEG
            imageCapture = stillBuilder()
                .setOutputFormat(when {
                    boundPhoto.raw -> ImageCapture.OUTPUT_FORMAT_RAW_JPEG
                    boundPhoto.enabled -> ImageCapture.OUTPUT_FORMAT_JPEG
                    mainControlsEnabled() -> proPhotoFormat
                    else -> ImageCapture.OUTPUT_FORMAT_JPEG
                })
                .setResolutionSelector(jpegSelector(boundPhoto.enabled || (vision101?.on("maximum")==true && proPhotoFormat==ImageCapture.OUTPUT_FORMAT_JPEG && proBurst==1 && proSeries=="Standard") || (photoTuning.high && (!mainControlsEnabled() || proPhotoFormat==ImageCapture.OUTPUT_FORMAT_JPEG))))
                .setCaptureMode(
                    if(EngineIndex.on(this,ModeManager.identity(this,currentCameraPage()),56) &&
                        !boundPhoto.enabled && proFlash==ImageCapture.FLASH_MODE_OFF && proPhotoFormat==ImageCapture.OUTPUT_FORMAT_JPEG &&
                        proSeries=="Standard" && proBurst==1 && selectedCameraInfo?.isZslSupported==true)
                        ImageCapture.CAPTURE_MODE_ZERO_SHUTTER_LAG else ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY
                )
                .setJpegQuality(100)
                .build()
        } else {
            fun buildCoreVideoCapture(
                quality: Quality,
                dynamicRange: DynamicRange,
                stabilization: Boolean,
                bitrate: Int
            ): VideoCapture<Recorder> {
                val recorderBuilder =
                    Recorder.Builder()
                        .setQualitySelector(
                            QualitySelector.from(quality)
                        )
                        .setTargetVideoEncodingBitRate(bitrate)

                if (mainControlsEnabled()) proAspect?.let { recorderBuilder.setAspectRatio(it) }
                if (additiveModeProfile()?.portraitOutput == true) {
                    // CameraX uses the same 16:9 sensor crop in portrait,
                    // yielding a 1080×1920 rotated MP4 on a portrait device.
                    recorderBuilder.setAspectRatio(AspectRatio.RATIO_16_9)
                }

                masterVideo.configure(recorderBuilder)
                val recorder = recorderBuilder.build()

                val videoBuilder =
                    VideoCapture.Builder(recorder)

                if(quality==Quality.UHD && requestedVideoFps()==30 && masterVideo.format==null){
                    selectedCameraInfo?.supportedFrameRateRanges?.firstOrNull{it.lower==30 && it.upper==30}
                        ?.let{videoBuilder.setTargetFrameRate(it)}
                }
                if (mainControlsEnabled() && selectedCameraInfo != null) {
                    (if (nightRate.bound) 30 else proFps)?.let { target -> selectedCameraInfo.supportedFrameRateRanges.firstOrNull {
                        it.lower == target && it.upper == target
                    }?.let { videoBuilder.setTargetFrameRate(it) } }
                }
                if (isTikTokCam() && selectedCameraInfo != null) {
                    tikTokSessionFps = TikTokPicture.captureRange(selectedCameraInfo.supportedFrameRateRanges, requestedVideoFps())
                    tikTokSessionFps?.let { videoBuilder.setTargetFrameRate(it) }
                }
                if (isInterviewCamera()) {
                    val frameRange = f9InterviewFrameRateRange(selectedCameraInfo)
                    if (frameRange != null) {
                        videoBuilder.setTargetFrameRate(frameRange)
                    }
                    android.util.Log.i("DU_INTERVIEW_REPAIR", "CameraX FPS request: $frameRange; profile: ${requestedVideoFps()}")
                }

                resolution.matchingRate(quality,dynamicRange)?.let { hz ->
                    videoBuilder.setTargetFrameRate(android.util.Range(hz,hz))
                    activeVideoFpsLabel="$hz fps requested"
                }
                if (dynamicRange != DynamicRange.SDR) {
                    videoBuilder.setDynamicRange(dynamicRange)
                }
                if (stabilization) {
                    videoBuilder.setVideoStabilizationEnabled(true)
                }
                masterVideo.format?.let { f->
                    videoBuilder.setTargetFrameRate(android.util.Range(f.hz,f.hz))
                    activeVideoFpsLabel=""+f.hz+" fps requested"
                    activeVideoStabilizationLabel=MoviePlan.stabs[f.stab]+" requested"
                }
                return videoBuilder.build()
            }

            videoCapture = try {
                buildCoreVideoCapture(
                    selectedQuality,
                    selectedDynamicRange,
                    enableVideoStabilization,
                    coreDeliveredBitrateBps
                )
            } catch (_: Exception) {
                if (nightRate.bound) { nightRate.clear(); toast("30 fps unavailable for this format") }
                tikTokSessionFps = null
                coreDeliveredBitrateBps = 0
                masterVideo.fallBack()
                VideoCapture.withOutput(Recorder.Builder().also{masterVideo.observe33(it)}.build()).also {
                    coreDeliveredProfileLabel = "DEVICE AUTO"
                    activeVideoFpsLabel = "AUTO FPS"
                    activeVideoStabilizationLabel = "STAB OFF"
                    activeVideoDynamicRangeLabel = "SDR"
                }
            }
        }

        // V280/5 VIDEO PIPELINE SAFE MODE:
        // Keep the screen-space camera UI, but do not attach OverlayEffect to VIDEO_CAPTURE.
        // The recorded-frame effect becomes active only when REC starts and can destabilize
        // the encoder/surface pipeline on some devices. Photo overlay remains available.
        var session =
            if (photoMode && (boundPhoto.enabled || photoTuning.clean || (mainControlsEnabled() && (proPhotoFormat!=ImageCapture.OUTPUT_FORMAT_JPEG || v271OutputMaster()==DevelopUgandaV271LiveCoach.MODE_CLEAN)))) {
                SessionConfig.Builder(preview,imageCapture!!).build()
            } else if (photoMode) {
                overlayEffect = OverlayEffect(
                    CameraEffect.IMAGE_CAPTURE,
                    0,
                    Handler(Looper.getMainLooper())
                ) { throwable ->
                    toast(
                        "Overlay warning: ${throwable.message ?: "unknown"}"
                    )
                }.also { effect ->
                    effect.setOnDrawListener { frame ->
                        runCatching { drawReporterOverlay(frame) }
                        true
                    }
                }

                SessionConfig.Builder(
                    preview,
                    imageCapture!!
                )
                    .addEffect(
                        overlayEffect!!
                    )
                    .build()
            } else {
                // Do not burn graphics into VIDEO_CAPTURE in the stability build.
                overlayEffect = null
                SessionConfig.Builder(
                    preview,
                    videoCapture!!
                )
                    .build()
            }

        try {
            camera = if (photoMode) {
                try {
                    p.bindToLifecycle(this, selector, session)
                } catch (unsupported: IllegalArgumentException) {
                    p.unbindAll()
                    if(boundPhoto.vendor) {
                        selector=plainSelector
                        boundPhoto=PhotoSettings()
                        toast("Manufacturer mode declined · standard JPEG")
                    } else if(boundPhoto.raw) {
                        boundPhoto=boundPhoto.copy(raw=false)
                        toast("Camera declined RAW + JPEG · JPEG only")
                    }
                    val jpeg=boundPhoto.enabled || !mainControlsEnabled() || proPhotoFormat==ImageCapture.OUTPUT_FORMAT_JPEG
                    var regular:androidx.camera.core.Camera?=null
                    if((photoTuning.high || boundPhoto.enabled) && jpeg) {
                        imageCapture=stillBuilder().setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                            .setJpegQuality(100).setResolutionSelector(jpegSelector(false)).build()
                        val retry=SessionConfig.Builder(preview,imageCapture!!)
                        overlayEffect?.let { retry.addEffect(it) }
                        try {
                            regular=p.bindToLifecycle(this,selector,retry.build())
                            toast("High resolution unavailable • standard photo size")
                        } catch (_:IllegalArgumentException) {p.unbindAll()}
                    }
                    regular ?: run {
                        overlayEffect?.close()
                        overlayEffect = null
                        if (mainControlsEnabled()) proPhotoFormat=ImageCapture.OUTPUT_FORMAT_JPEG
                        imageCapture = stillBuilder().setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY).setJpegQuality(100).build()
                        p.bindToLifecycle(this, selector, preview, imageCapture!!).also {
                            toast("Device photo mode • image overlay unavailable")
                        }
                    }
                }
            } else {
                try {
                    p.bindToLifecycle(this, selector, preview, videoCapture!!)
                } catch (unsupported: IllegalArgumentException) {
                    masterVideo.fallBack()
                    // Retry this lens with device-managed bitrate, FPS, SDR and stabilization.
                    if (nightRate.bound) { nightRate.clear(); toast("30 fps unavailable for this format") }
                    tikTokSessionFps = null
                    var bound: androidx.camera.core.Camera? = null
                    for (profile in (preferredQualities + sdrProfiles).distinct().filter { it in sdrProfiles } + Quality.HIGHEST) {
                        p.unbindAll()
                        try {
                            val builder = Recorder.Builder().also{masterVideo.observe33(it)}
                            if (profile != Quality.HIGHEST) builder.setQualitySelector(QualitySelector.from(profile))
                            val attempt = VideoCapture.withOutput(builder.build())
                            bound = p.bindToLifecycle(this, selector, preview, attempt)
                            videoCapture = attempt
                            coreDeliveredBitrateBps = 0
                            coreDeliveredProfileLabel = "DEVICE AUTO"
                            activeVideoFpsLabel = "AUTO FPS"
                            activeVideoStabilizationLabel = "STAB OFF"
                            activeVideoDynamicRangeLabel = "SDR"
                            break
                        } catch (_: IllegalArgumentException) {
                            // Try the next advertised profile before switching lenses.
                        }
                    }
                    bound ?: throw unsupported
                }
            }
            proCameraData()
            proMeterX=.5f;proMeterY=.5f;hasFocusTap=false
            if(!boundPhoto.vendor)camera?.let {exposureControl.bind(it,requestedVideoFps(),photoMode,if(photoMode)null else videoCapture?.resolutionInfo?.resolution)}
            if (!boundPhoto.enabled && mainControlsEnabled() && photoMode && camera?.cameraInfo?.hasFlashUnit()==true) imageCapture?.flashMode=proFlash
            val deliveredSize = if (photoMode) imageCapture?.resolutionInfo?.resolution else videoCapture?.resolutionInfo?.resolution
            if (!photoMode && deliveredSize != null) coreDeliveredProfileLabel += " • ${deliveredSize.width}×${deliveredSize.height}"

            torchOn = false
            torchButton.text = "LIGHT\nOFF"

            focusLockActive =
                false

            syncCameraRanges()
            applyScenePreset()
            // Apply the current manual/auto, white-balance and supported FPS
            // request only after CameraX has bound a real camera session.
            if (!photoMode || (!boundPhoto.vendor && viewfinderControlsEnabled() && proSensorTouched)) {
                v244ApplyCamera2Controls()
                v246ApplyCinemaImageEngine()
                v247ApplyAdaptiveDetail()
                if (!viewfinderControlsEnabled() || proSensor.focus == null) v255RestoreAutoFocus()
            }

            if(!photoMode)masterVideo.bound(camera,deliveredSize)
            if(mainControlsEnabled() || isAdditiveCameraPage())modeConsole.ready()
            if(!photoMode)vision101?.engine?.prepare(deliveredSize,coreDeliveredBitrateBps,proMic)
            resolution.signal(preview.resolutionInfo?.resolution,deliveredSize,coreDeliveredBitrateBps,photoMode)
            vision101?.quality?.bound(preview.resolutionInfo?.resolution,deliveredSize,photoMode)
            resolution.bound(if(photoMode) null else deliveredSize,activeVideoDynamicRangeLabel,activeVideoFpsLabel,coreDeliveredBitrateBps)
            SpotColour.openIfRequested(this, currentCameraPage(), previewView)
            statusView.text =
                if (photoMode) (if(boundPhoto.enabled)boundPhoto.title+" · "+PhotoSettings.looks[boundPhoto.look]+(if(boundPhoto.raw)" + DNG" else "") else "PHOTO READY") + (deliveredSize?.let { " • ${it.width}×${it.height}" } ?: "") else "STBY • $coreDeliveredProfileLabel"
            statusView.setTextColor(DevelopUgandaFivemods8Theme.record)
            recordButton.text =
                if (photoMode) "● PHOTO" else "● RECORD"

            if (
                ::reportRecordState.isInitialized
            ) {
                reportRecordState.setRecordingState(
                    false
                )
            }

            refreshHud()
            if (!cameraPreviewStreaming) {
                scheduleCameraPreviewRecovery(CAMERA_PREVIEW_START_TIMEOUT_MS)
            }
        } catch (e: Exception) {
            releaseIdleCameraOwnership(clearProvider = false)
            if (
                selectedCameraDeviceId !=
                    null
            ) {
                val failedId =
                    selectedCameraDeviceId

                selectedCameraDeviceId =
                    null

                saveReportCameraPreferences()

                toast(
                    "Camera ID $failedId cannot use this capture profile • returning to ${if (useFront) "front" else "back"} camera"
                )

                uiHandler.post { bindCamera() }
            } else {
                toast(
                    Performance973.opening(e).also{performance973.fault=it}
                )
                DevelopUgandaV28012RuntimeGuard.recordUiFault(
                    this,
                    "CAMERA BIND",
                    e,
                )
                showCameraRecoveryState(
                    "CAMERA UNAVAILABLE • TAP TO RETRY",
                    actionable = true,
                )
            }
        }
    }

        private fun drawReporterOverlay(
        frame: Frame
    ) {
        val c =
            frame.overlayCanvas

        val crop =
            frame.cropRect

        if (
            crop.width() <=
                0 ||
            crop.height() <=
                0
        ) {
            return
        }

        c.drawColor(
            Color.TRANSPARENT,
            android.graphics.PorterDuff.Mode.CLEAR
        )

        // V271 output policy: CLEAN is screen-only; REPORTER uses the existing
        // selected report/metadata overlay; BRANDED burns only a small brand mark.
        val v271OutputMode = DevelopUgandaV271LiveCoach.outputMode(this)
        if (v271OutputMode == DevelopUgandaV271LiveCoach.MODE_CLEAN) {
            return
        }

        val rotation =
            (
                (
                    frame.rotationDegrees %
                        360
                    ) +
                    360
                ) %
                360

        val finalWidth =
            if (
                rotation ==
                    90 ||
                rotation ==
                    270
            ) {
                crop.height()
                    .toFloat()
            } else {
                crop.width()
                    .toFloat()
            }

        val finalHeight =
            if (
                rotation ==
                    90 ||
                rotation ==
                    270
            ) {
                crop.width()
                    .toFloat()
            } else {
                crop.height()
                    .toFloat()
            }

        val l =
            crop.left.toFloat()

        val t =
            crop.top.toFloat()

        val r =
            crop.right.toFloat()

        val b =
            crop.bottom.toFloat()

        val nonMirrored =
            when (
                rotation
            ) {
                90 ->
                    floatArrayOf(
                        l, b,
                        l, t,
                        r, t,
                        r, b
                    )

                180 ->
                    floatArrayOf(
                        r, b,
                        l, b,
                        l, t,
                        r, t
                    )

                270 ->
                    floatArrayOf(
                        r, t,
                        r, b,
                        l, b,
                        l, t
                    )

                else ->
                    floatArrayOf(
                        l, t,
                        r, t,
                        r, b,
                        l, b
                    )
            }

        val destination =
            if (
                frame.isMirroring
            ) {
                floatArrayOf(
                    nonMirrored[2],
                    nonMirrored[3],
                    nonMirrored[0],
                    nonMirrored[1],
                    nonMirrored[6],
                    nonMirrored[7],
                    nonMirrored[4],
                    nonMirrored[5]
                )
            } else {
                nonMirrored
            }

        val source =
            floatArrayOf(
                0f,
                0f,
                finalWidth,
                0f,
                finalWidth,
                finalHeight,
                0f,
                finalHeight
            )

        val finalToBuffer =
            Matrix()

        if (
            !finalToBuffer.setPolyToPoly(
                source,
                0,
                destination,
                0,
                4
            )
        ) {
            return
        }

        c.save()
        c.concat(
            finalToBuffer
        )

        if (v271OutputMode == DevelopUgandaV271LiveCoach.MODE_BRANDED) {
            val uBrand = minOf(finalWidth, finalHeight) / 1000f
            val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 25f * uBrand
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val x = finalWidth * 0.045f
            val yBrand = finalHeight * 0.955f
            val back = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x66031829 }
            val pad = 10f * uBrand
            val width = brandPaint.measureText("develop.uganda")
            c.drawRoundRect(x - pad, yBrand - brandPaint.textSize - pad, x + width + pad, yBrand + pad, 12f * uBrand, 12f * uBrand, back)
            c.drawText("develop.uganda", x, yBrand, brandPaint)
            c.restore()
            return
        }

        drawCreativeLook(
            c,
            finalWidth,
            finalHeight
        )

        val u =
            minOf(
                finalWidth,
                finalHeight
            ) /
                1000f *
                reportHudScales[
                    reportHudSizeIndex
                ]

        val brandConfig =
            DevelopUgandaBrandMetadataStore
                .snapshot(
                    this
                )

        val safeLeft =
            finalWidth *
                0.050f

        val safeTop =
            finalHeight *
                0.100f

        val maxWidth =
            finalWidth *
                0.56f

        var y =
            safeTop

        val railStartY =
            y -
                (
                    14f *
                        u
                    )

        val telemetryPanel =
            Paint(
                Paint.ANTI_ALIAS_FLAG
            ).apply {
                color =
                    0x30000000

                style =
                    Paint.Style.FILL
            }

        c.drawRoundRect(
            safeLeft -
                (
                    14f *
                        u
                    ),
            safeTop -
                (
                    26f *
                        u
                    ),
            safeLeft +
                maxWidth +
                (
                    14f *
                        u
                    ),
            safeTop +
                (
                    brandConfig
                        .reportPanelHeightUnits() *
                        u
                    ),
            16f *
                u,
            16f *
                u,
            telemetryPanel
        )

        val text =
            Paint(
                Paint.ANTI_ALIAS_FLAG
            ).apply {
                typeface =
                    Typeface.create(
                        Typeface.MONOSPACE,
                        Typeface.BOLD
                    )

            }

        val rail =
            Paint(
                Paint.ANTI_ALIAS_FLAG
            ).apply {
                color =
                    if (
                        recording !=
                            null
                    ) {
                        0xFFFF4138.toInt()
                    } else {
                        0xFFD8B85B.toInt()
                    }

                strokeWidth =
                    2.3f *
                        u
            }

        if (
            brandConfig.show(
                DevelopUgandaBrandMetadataStore
                    .Tag
                    .BRAND
            )
        ) {
            text.color =
                0xFFD8B85B.toInt()

            text.textSize =
                34f *
                    u

            drawStrongRecordedText(
                c,
                brandConfig.displayName,
                safeLeft,
                y,
                text
            )

            if (
                brandConfig.organization
                    .isNotBlank()
            ) {
                y +=
                    18f *
                        u

                text.color =
                    Color.WHITE

                text.textSize =
                    13.0f *
                        u

                drawFitText(
                    c,
                    brandConfig.organization,
                    safeLeft,
                    y,
                    maxWidth,
                    text,
                    10.5f *
                        u
                )
            }

            y +=
                22f *
                    u
        }

        if (
            brandConfig.show(
                DevelopUgandaBrandMetadataStore
                    .Tag
                    .VERSION
            )
        ) {
            text.color =
                if (
                    reportDisplayMode ==
                        "LIVE EFFECT"
                ) {
                    0xFFFF5A52.toInt()
                } else {
                    Color.WHITE
                }

            text.textSize =
                15.8f *
                    u

            drawFitText(
                c,
                "${sceneTag()} • V259 PRO CAM",
                safeLeft,
                y,
                maxWidth,
                text,
                12.4f *
                    u
            )

            y +=
                18f *
                    u
        }

        // The V227 instruments remain, but V228 lets the user decide
        // which of them is permanently burned into new saved media.
        if (
            brandConfig.show(
                DevelopUgandaBrandMetadataStore
                    .Tag
                    .COMPASS
            )
        ) {
            drawCompassInstrument(
                c,
                finalWidth *
                    0.80f,
                finalHeight *
                    0.875f,
                43f *
                    u,
                u
            )
        }

        if (
            brandConfig.show(
                DevelopUgandaBrandMetadataStore
                    .Tag
                    .AUDIO
            )
        ) {
            drawAudioMeterInstrument(
                c,
                finalWidth *
                    0.705f,
                finalHeight *
                    0.815f,
                finalWidth *
                    0.15f,
                10f *
                    u,
                u
            )
        }

        if (
            brandConfig.show(
                DevelopUgandaBrandMetadataStore
                    .Tag
                    .HORIZON
            )
        ) {
            drawLevelInstrument(
                c,
                finalWidth *
                    0.80f,
                finalHeight *
                    0.935f,
                92f *
                    u,
                28f *
                    u,
                u
            )
        }

        text.color =
            if (
                recording !=
                    null
            ) {
                0xFFFF4138.toInt()
            } else {
                Color.WHITE
            }

        text.textSize =
            18.0f *
                u

        val recState =
            when {
                recording !=
                    null ->
                        "● REC"

                captureModes[
                    captureModeIndex
                ] ==
                    "PHOTO" ->
                        "● PHOTO"

                else ->
                    "STBY"
            }

        val stateParts =
            mutableListOf(
                recState,
                "TC ${tc()}"
            )

        if (
            brandConfig.show(
                DevelopUgandaBrandMetadataStore
                    .Tag
                    .VERSION
            )
        ) {
            stateParts.add(
                "V259 PRO CAM"
            )
        }

        if (
            brandConfig.show(
                DevelopUgandaBrandMetadataStore
                    .Tag
                    .THERMAL
            )
        ) {
            stateParts.add(
                "THERM ${thermalStateLabel()}"
            )
        }

        drawFitText(
            c,
            stateParts.joinToString(
                "   •   "
            ),
            safeLeft,
            y,
            maxWidth,
            text,
            14.2f *
                u
        )

        y +=
            19f *
                u

        if (
            brandConfig.show(
                DevelopUgandaBrandMetadataStore
                    .Tag
                    .CAMERA_MODE
            )
        ) {
            text.color =
                cameraExperienceAccentColor()

            text.textSize =
                15.3f *
                    u

            drawFitText(
                c,
                "CAMERA • ${cameraExperienceShortLabel()}",
                safeLeft,
                y,
                maxWidth,
                text,
                13.6f *
                    u
            )

            y +=
                18f *
                    u

            text.color =
                reportModeAccentColor()

            text.textSize =
                15.2f *
                    u

            drawFitText(
                c,
                "MODE • ${qualityModes[qualityIndex]}   •   SCENE ${sceneModes[sceneIndex]}   •   LOOK ${lookModes[lookIndex]}   •   COLOR $v229ColorOverlayLabel",
                safeLeft,
                y,
                maxWidth,
                text,
                12.8f *
                    u
            )

            y +=
                18f *
                    u

            text.color =
                0xFFAEBDEB.toInt()

            text.textSize =
                14.6f *
                    u

            drawFitText(
                c,
                autoDirectorStateText(),
                safeLeft,
                y,
                maxWidth,
                text,
                12.6f *
                    u
            )

            y +=
                20f *
                    u
        }

        if (
            brandConfig.show(
                DevelopUgandaBrandMetadataStore
                    .Tag
                    .REPORTER
            ) ||
            brandConfig.show(
                DevelopUgandaBrandMetadataStore
                    .Tag
                    .STORY
            )
        ) {
            val identityParts =
                mutableListOf<String>()

            if (
                brandConfig.show(
                    DevelopUgandaBrandMetadataStore
                        .Tag
                        .REPORTER
                )
            ) {
                identityParts.add(
                    "REPORTER • $reporterName"
                )
            }

            if (
                brandConfig.show(
                    DevelopUgandaBrandMetadataStore
                        .Tag
                        .STORY
                )
            ) {
                identityParts.add(
                    "STORY • $storyId"
                )
            }

            text.color =
                Color.WHITE

            text.textSize =
                14.4f *
                    u

            drawFitText(
                c,
                identityParts.joinToString(
                    "   |   "
                ),
                safeLeft,
                y,
                maxWidth,
                text,
                11.8f *
                    u
            )

            y +=
                20f *
                    u
        }

        if (
            brandConfig.show(
                DevelopUgandaBrandMetadataStore
                    .Tag
                    .DATE_TIME
            )
        ) {
            text.color =
                Color.WHITE

            text.textSize =
                16.0f *
                    u

            drawFitText(
                c,
                "LOCAL ${clock.format(Date())}   |   UTC ${utcClockText()}",
                safeLeft,
                y,
                maxWidth,
                text,
                13.6f *
                    u
            )

            y +=
                20f *
                    u
        }

        fun section(
            heading: String,
            value: String,
            accent: Int =
                0xFF9FD9FF.toInt(),
            valueColor: Int =
                0xFF83C7D4.toInt()
        ) {
            text.color =
                accent

            text.textSize =
                16.8f *
                    u

            drawFitText(
                c,
                heading,
                safeLeft,
                y,
                maxWidth,
                text,
                15.0f *
                    u
            )

            y +=
                16f *
                    u

            text.color =
                valueColor

            text.textSize =
                15.2f *
                    u

            drawFitText(
                c,
                value,
                safeLeft,
                y,
                maxWidth,
                text,
                12.9f *
                    u
            )

            y +=
                20f *
                    u
        }

        if (
            brandConfig.show(
                DevelopUgandaBrandMetadataStore
                    .Tag
                    .LOCATION
            )
        ) {
            section(
                "LOCATION",
                placeName
            )
        }

        if (
            brandConfig.show(
                DevelopUgandaBrandMetadataStore
                    .Tag
                    .GPS_COORDS
            ) ||
            brandConfig.show(
                DevelopUgandaBrandMetadataStore
                    .Tag
                    .ALTITUDE
            )
        ) {
            val positionParts =
                mutableListOf<String>()

            if (
                brandConfig.show(
                    DevelopUgandaBrandMetadataStore
                        .Tag
                        .GPS_COORDS
                )
            ) {
                positionParts.add(
                    "LAT " +
                        (
                            lat?.let {
                                String.format(
                                    Locale.US,
                                    "%.5f",
                                    it
                                )
                            } ?: "--"
                        )
                )

                positionParts.add(
                    "LON " +
                        (
                            lon?.let {
                                String.format(
                                    Locale.US,
                                    "%.5f",
                                    it
                                )
                            } ?: "--"
                        )
                )
            }

            if (
                brandConfig.show(
                    DevelopUgandaBrandMetadataStore
                        .Tag
                        .ALTITUDE
                )
            ) {
                positionParts.add(
                    "ALT " +
                        (
                            alt?.let {
                                String.format(
                                    Locale.US,
                                    "%.0fm",
                                    it
                                )
                            } ?: "--"
                        )
                )
            }

            section(
                "POSITION",
                positionParts.joinToString(
                    " • "
                )
            )
        }

        if (
            brandConfig.show(
                DevelopUgandaBrandMetadataStore
                    .Tag
                    .GPS_ACCURACY
            )
        ) {
            val fixAge =
                if (
                    lastGpsUpdateMs >
                        0L
                ) {
                    (
                        System.currentTimeMillis() -
                            lastGpsUpdateMs
                        ) /
                        1000f
                } else {
                    null
                }

            section(
                "GPS STATUS",
                buildString {
                    append(
                        accuracy?.let {
                            String.format(
                                Locale.US,
                                "ACC ±%.0fm",
                                it
                            )
                        } ?: "ACC --"
                    )

                    append(
                        " • SAT ${gnssSatellitesUsed}/${gnssSatellitesVisible}"
                    )

                    append(
                        " • FIX " +
                            (
                                fixAge?.let {
                                    String.format(
                                        Locale.US,
                                        "%.1fs",
                                        it
                                    )
                                } ?: "--"
                            )
                    )
                }
            )
        }

        if (
            brandConfig.show(
                DevelopUgandaBrandMetadataStore
                    .Tag
                    .COMPASS
            ) ||
            brandConfig.show(
                DevelopUgandaBrandMetadataStore
                    .Tag
                    .SPEED_MOTION
            )
        ) {
            val navParts =
                mutableListOf<String>()

            if (
                brandConfig.show(
                    DevelopUgandaBrandMetadataStore
                        .Tag
                        .COMPASS
                )
            ) {
                navParts.add(
                    "COMP " +
                        (
                            compassAzimuthDeg?.let {
                                String.format(
                                    Locale.US,
                                    "%.0f°",
                                    it
                                )
                            } ?: "--"
                        )
                )

                navParts.add(
                    "GPS HDG " +
                        (
                            heading?.let {
                                String.format(
                                    Locale.US,
                                    "%.0f°",
                                    it
                                )
                            } ?: "--"
                        )
                )
            }

            if (
                brandConfig.show(
                    DevelopUgandaBrandMetadataStore
                        .Tag
                        .SPEED_MOTION
                )
            ) {
                navParts.add(
                    "SPD " +
                        (
                            speedKmh?.let {
                                String.format(
                                    Locale.US,
                                    "%.1fkm/h",
                                    it
                                )
                            } ?: "--"
                        )
                )

                navParts.add(
                    motionGuardLabel()
                )

                navParts.add(
                    String.format(
                        Locale.US,
                        "DIST %.0fm",
                        distanceTravelledM
                    )
                )
            }

            section(
                "NAVIGATION",
                navParts.joinToString(
                    " • "
                )
            )
        }

        if (
            brandConfig.show(
                DevelopUgandaBrandMetadataStore
                    .Tag
                    .HORIZON
            )
        ) {
            section(
                "LEVEL",
                orientationOverlay(),
                Color.WHITE,
                Color.WHITE
            )
        }

        if (
            brandConfig.show(
                DevelopUgandaBrandMetadataStore
                    .Tag
                    .WEATHER
            )
        ) {
            section(
                "WEATHER",
                weatherOverlay()
                    .removePrefix(
                        "WX "
                    )
            )
        }

        if (
            brandConfig.show(
                DevelopUgandaBrandMetadataStore
                    .Tag
                    .AUDIO
            )
        ) {
            section(
                "AUDIO",
                audioLevelOverlay(),
                0xFF83B995.toInt(),
                0xFF83B995.toInt()
            )
        }

        if (
            brandConfig.show(
                DevelopUgandaBrandMetadataStore
                    .Tag
                    .BATTERY_STORAGE
            )
        ) {
            val battery =
                batteryPct()

            val free =
                freeStorageGb()

            section(
                "DEVICE",
                "BAT " +
                    (
                        battery?.let {
                            "$it%"
                        } ?: "--"
                    ) +
                    " • FREE " +
                    (
                        free?.let {
                            "${it}GB"
                        } ?: "--"
                    ),
                0xFF83B995.toInt(),
                0xFF83B995.toInt()
            )
        }

        if (
            brandConfig.show(
                DevelopUgandaBrandMetadataStore
                    .Tag
                    .NETWORK
            )
        ) {
            section(
                "NETWORK",
                networkType() +
                    " • " +
                    (
                        estimatedUploadKbps?.let {
                            "UP~${it}kbps"
                        } ?: "UP~--"
                    ),
                0xFF83B995.toInt(),
                0xFF83B995.toInt()
            )
        }

        if (
            brandConfig.show(
                DevelopUgandaBrandMetadataStore
                    .Tag
                    .SHOT_GUARD
            )
        ) {
            val warnings =
                shotQualityWarnings()

            section(
                "SHOT GUARD",
                if (
                    warnings.isEmpty()
                ) {
                    "READY"
                } else {
                    warnings.joinToString(
                        " • "
                    )
                },
                if (
                    warnings.isEmpty()
                ) {
                    0xFF83B995.toInt()
                } else {
                    0xFFD8B85B.toInt()
                },
                if (
                    warnings.isEmpty()
                ) {
                    0xFF83B995.toInt()
                } else {
                    0xFFD8B85B.toInt()
                }
            )
        }

        if (
            brandConfig.show(
                DevelopUgandaBrandMetadataStore
                    .Tag
                    .INTEGRITY
            )
        ) {
            text.color =
                0xFFAEBDEB.toInt()

            text.textSize =
                13.0f *
                    u

            drawFitText(
                c,
                "INTEGRITY • " +
                    if (
                        integrityEnabled
                    ) {
                        "SHA-256 STORY PACKAGE"
                    } else {
                        "OFF"
                    },
                safeLeft,
                y,
                maxWidth,
                text,
                10.5f *
                    u
            )

            y +=
                18f *
                    u
        }

        val credit =
            brandConfig.creditLine()

        if (
            credit.isNotBlank()
        ) {
            text.color =
                0xFFAEB7C7.toInt()

            text.textSize =
                10.0f *
                    u

            drawFitText(
                c,
                credit,
                safeLeft,
                y,
                maxWidth,
                text,
                8.4f *
                    u
            )

            y +=
                14f *
                    u
        }

        val railEndY =
            y +
                (
                    6f *
                        u
                    )

        c.drawLine(
            safeLeft -
                (
                    8f *
                        u
                    ),
            railStartY,
            safeLeft -
                (
                    8f *
                        u
                    ),
            railEndY,
            rail
        )

        c.drawLine(
            safeLeft -
                (
                    8f *
                        u
                    ),
            railEndY,
            safeLeft +
                (
                    7f *
                        u
                    ),
            railEndY,
            rail
        )

        c.restore()
    }



    private fun drawStrongRecordedText(
        canvas: Canvas,
        value: String,
        x: Float,
        y: Float,
        paint: Paint
    ) {
        drawReportTextBackplate(
            canvas,
            value,
            x,
            y,
            paint
        )

        val savedStyle =
            paint.style

        val savedColor =
            paint.color

        val savedStroke =
            paint.strokeWidth

        paint.style =
            Paint.Style.STROKE

        paint.strokeWidth =
            paint.textSize *
                reportHudOutlineScale()

        paint.color =
            reportHudOutlineColor()

        canvas.drawText(
            value,
            x,
            y,
            paint
        )

        paint.style =
            Paint.Style.FILL

        paint.strokeWidth =
            savedStroke

        paint.color =
            savedColor

        canvas.drawText(
            value,
            x,
            y,
            paint
        )

        paint.style =
            savedStyle
    }

    private fun instrumentStateColor(): Int {
        val acc = accuracy

        return when {
            acc == null ->
                DevelopUgandaFivemods8Theme.record

            acc <= 8f ->
                DevelopUgandaFivemods8Theme.accent

            acc <= 25f ->
                DevelopUgandaFivemods8Theme.accent

            else ->
                DevelopUgandaFivemods8Theme.record
        }
    }

    private fun drawCompassInstrument(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        radius: Float,
        u: Float
    ) {
        val stateColor =
            instrumentStateColor()

        val ring =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color =
                    DevelopUgandaFivemods8Theme.outline
                style =
                    Paint.Style.STROKE
                strokeWidth =
                    2.0f * u
            }

        val accentPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = stateColor
                style =
                    Paint.Style.STROKE
                strokeWidth =
                    2.0f * u
            }

        val tickPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color =
                    DevelopUgandaFivemods8Theme.content
                strokeWidth =
                    1.4f * u
            }

        val labelPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = DevelopUgandaFivemods8Theme.content
                typeface = Typeface.create(
                    Typeface.MONOSPACE,
                    Typeface.BOLD
                )
                textAlign =
                    Paint.Align.CENTER
                textSize =
                    11.0f * u
            }

        val valuePaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color =
                    DevelopUgandaFivemods8Theme.accent
                typeface = Typeface.create(
                    Typeface.MONOSPACE,
                    Typeface.BOLD
                )
                textAlign =
                    Paint.Align.CENTER
                textSize =
                    9.5f * u
            }

        canvas.drawCircle(
            centerX,
            centerY,
            radius,
            ring
        )
        canvas.drawCircle(
            centerX,
            centerY,
            radius - (4f * u),
            accentPaint
        )

        val headingValue =
            compassAzimuthDeg
        val headingDeg =
            headingValue ?: 0f

        for (index in 0 until 24) {
            val absoluteDeg =
                index * 15f
            val relativeDeg =
                absoluteDeg - headingDeg

            val rad =
                Math.toRadians(
                    (relativeDeg - 90f)
                        .toDouble()
                )

            val outer =
                radius - (3f * u)

            val inner =
                when {
                    index % 6 == 0 ->
                        radius - (12f * u)

                    index % 3 == 0 ->
                        radius - (9f * u)

                    else ->
                        radius - (6f * u)
                }

            val x1 =
                centerX +
                    (cos(rad) * inner)
                        .toFloat()
            val y1 =
                centerY +
                    (sin(rad) * inner)
                        .toFloat()
            val x2 =
                centerX +
                    (cos(rad) * outer)
                        .toFloat()
            val y2 =
                centerY +
                    (sin(rad) * outer)
                        .toFloat()

            canvas.drawLine(
                x1,
                y1,
                x2,
                y2,
                tickPaint
            )
        }

        listOf(
            "N" to 0f,
            "E" to 90f,
            "S" to 180f,
            "W" to 270f
        ).forEach { item ->
            val relativeDeg =
                item.second - headingDeg

            val rad =
                Math.toRadians(
                    (relativeDeg - 90f)
                        .toDouble()
                )

            val labelRadius =
                radius - (20f * u)

            val x =
                centerX +
                    (cos(rad) * labelRadius)
                        .toFloat()
            val y =
                centerY +
                    (sin(rad) * labelRadius)
                        .toFloat() +
                    (3f * u)

            canvas.drawText(
                item.first,
                x,
                y,
                labelPaint
            )
        }

        val pointer =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color =
                    DevelopUgandaFivemods8Theme.accent
                style =
                    Paint.Style.FILL
            }

        val triangle =
            android.graphics.Path().apply {
                moveTo(
                    centerX,
                    centerY - radius -
                        (4f * u)
                )
                lineTo(
                    centerX - (5f * u),
                    centerY - radius +
                        (5f * u)
                )
                lineTo(
                    centerX + (5f * u),
                    centerY - radius +
                        (5f * u)
                )
                close()
            }

        canvas.drawPath(
            triangle,
            pointer
        )

        val headingText =
            headingValue?.let {
                String.format(
                    Locale.US,
                    "%.0f° %s",
                    it,
                    cardinalDirection(it)
                )
            } ?: "--° --"

        canvas.drawText(
            headingText,
            centerX,
            centerY + (3f * u),
            valuePaint
        )

        valuePaint.textSize =
            9.4f * u
        valuePaint.color =
            stateColor

        canvas.drawText(
            "COMPASS",
            centerX,
            centerY + (16f * u),
            valuePaint
        )
    }

    private fun drawAudioMeterInstrument(
        canvas: Canvas,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        u: Float
    ) {
        val bg =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color =
                    DevelopUgandaFivemods8Theme.surfaceScrim(53)
                style =
                    Paint.Style.FILL
            }

        val outline =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color =
                    DevelopUgandaFivemods8Theme.contentScrim(191)
                style =
                    Paint.Style.STROKE
                strokeWidth =
                    1f * u
            }

        canvas.drawRoundRect(
            left,
            top,
            left + width,
            top + height,
            height / 2f,
            height / 2f,
            bg
        )
        canvas.drawRoundRect(
            left,
            top,
            left + width,
            top + height,
            height / 2f,
            height / 2f,
            outline
        )

        val level =
            if (recording != null) {
                audioAmplitude
                    .coerceIn(
                        0.0,
                        1.0
                    )
                    .toFloat()
            } else {
                0f
            }

        val fillColor =
            when {
                level >= 0.92f ->
                    DevelopUgandaFivemods8Theme.record

                level >= 0.72f ->
                    DevelopUgandaFivemods8Theme.accent

                else ->
                    DevelopUgandaFivemods8Theme.accent
            }

        val fill =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = fillColor
                style =
                    Paint.Style.FILL
            }

        val inner =
            2f * u
        val usable =
            (width - (inner * 2f))
                .coerceAtLeast(0f)

        canvas.drawRoundRect(
            left + inner,
            top + inner,
            left + inner +
                (usable * level),
            top + height - inner,
            (height - (inner * 2f)) / 2f,
            (height - (inner * 2f)) / 2f,
            fill
        )

        val label =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = DevelopUgandaFivemods8Theme.content
                typeface = Typeface.create(
                    Typeface.MONOSPACE,
                    Typeface.BOLD
                )
                textSize =
                    7.2f * u
            }

        val pct =
            (level * 100f)
                .roundToInt()

        canvas.drawText(
            "MIC $pct%",
            left,
            top - (4f * u),
            label
        )
    }

    private fun drawLevelInstrument(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        width: Float,
        height: Float,
        u: Float
    ) {
        val roll =
            phoneRollDeg
        val pitch =
            phonePitchDeg

        val stateColor =
            when {
                roll == null ->
                    DevelopUgandaFivemods8Theme.record

                kotlin.math.abs(roll) <= 1f ->
                    DevelopUgandaFivemods8Theme.accent

                kotlin.math.abs(roll) <= 3f ->
                    DevelopUgandaFivemods8Theme.accent

                else ->
                    DevelopUgandaFivemods8Theme.record
            }

        val framePaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color =
                    DevelopUgandaFivemods8Theme.contentScrim(191)
                style =
                    Paint.Style.STROKE
                strokeWidth =
                    1f * u
            }

        val levelPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = stateColor
                strokeWidth =
                    2f * u
            }

        val halfW =
            width / 2f
        val halfH =
            height / 2f

        canvas.drawRoundRect(
            centerX - halfW,
            centerY - halfH,
            centerX + halfW,
            centerY + halfH,
            5f * u,
            5f * u,
            framePaint
        )

        val rollValue =
            (roll ?: 0f)
                .coerceIn(
                    -30f,
                    30f
                )

        val rad =
            Math.toRadians(
                rollValue.toDouble()
            )

        val lineHalf =
            halfW - (10f * u)

        val dx =
            (cos(rad) * lineHalf)
                .toFloat()
        val dy =
            (sin(rad) * lineHalf)
                .toFloat()

        canvas.drawLine(
            centerX - dx,
            centerY - dy,
            centerX + dx,
            centerY + dy,
            levelPaint
        )

        canvas.drawLine(
            centerX - (6f * u),
            centerY,
            centerX + (6f * u),
            centerY,
            framePaint
        )

        val label =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = stateColor
                typeface = Typeface.create(
                    Typeface.MONOSPACE,
                    Typeface.BOLD
                )
                textAlign =
                    Paint.Align.CENTER
                textSize =
                    7.0f * u
            }

        val value =
            String.format(
                Locale.US,
                "ROLL %s • TILT %s",
                roll?.let {
                    String.format(
                        Locale.US,
                        "%.1f°",
                        it
                    )
                } ?: "--",
                pitch?.let {
                    String.format(
                        Locale.US,
                        "%.1f°",
                        it
                    )
                } ?: "--"
            )

        canvas.drawText(
            value,
            centerX,
            centerY + halfH +
                (10f * u),
            label
        )
    }

    private fun nextClipSequence(): Int {
        val prefs =
            duSharedPreferences(
                "develop_uganda_reporter",
                Context.MODE_PRIVATE
            )

        val next =
            prefs.getInt(
                "clip_sequence",
                0
            ) + 1

        prefs.edit()
            .putInt(
                "clip_sequence",
                next
            )
            .apply()

        return next
    }

    private fun clipSequenceText(): String {
        return String.format(
            Locale.US,
            "%04d",
            clipSequence
        )
    }

    private fun utcClockText(): String {
        val iso = Instant.now().toString()
        return if (iso.length >= 19) {
            iso.substring(11, 19) + "Z"
        } else {
            iso
        }
    }

    private fun coordinatePrimaryOverlay(): String {
        return if (lat != null && lon != null) {
            String.format(
                Locale.US,
                "GPS LIVE • LAT %.5f • LON %.5f",
                lat,
                lon
            )
        } else {
            "GPS ACQUIRING • LAT -- • LON --"
        }
    }

    private fun movementOverlay(): String {
        val altText =
            alt?.let {
                String.format(
                    Locale.US,
                    "ALT %.0fm",
                    it
                )
            } ?: "ALT --"

        val accText =
            accuracy?.let {
                String.format(
                    Locale.US,
                    "ACC ±%.0fm",
                    it
                )
            } ?: "ACC --"

        val headingText =
            heading?.let {
                String.format(
                    Locale.US,
                    "HDG %.0f° %s",
                    it,
                    cardinalDirection(it)
                )
            } ?: "HDG --"

        val speedText =
            speedKmh?.let {
                String.format(
                    Locale.US,
                    "SPD %.1fkm/h",
                    it
                )
            } ?: "SPD --"

        val distanceText =
            if (recording != null) {
                if (distanceTravelledM >= 1000f) {
                    String.format(
                        Locale.US,
                        "DIST %.2fkm",
                        distanceTravelledM / 1000f
                    )
                } else {
                    String.format(
                        Locale.US,
                        "DIST %.0fm",
                        distanceTravelledM
                    )
                }
            } else {
                "DIST STBY"
            }

        return "$altText • $accText • $headingText • $speedText • ${motionLabel()} • ${gpsQualityLabel()} • FIX ${gpsFixAgeText()} • $distanceText"
    }

    private fun gpsFixAgeText(): String {
        if (lastGpsUpdateMs <= 0L) {
            return "--"
        }

        val ageMs =
            (
                System.currentTimeMillis() -
                    lastGpsUpdateMs
                ).coerceAtLeast(0L)

        return if (ageMs < 10_000L) {
            String.format(
                Locale.US,
                "%.1fs",
                ageMs / 1000f
            )
        } else {
            "${ageMs / 1000L}s"
        }
    }

    private fun gpsQualityLabel(): String {
        val a = accuracy
            ?: return "FIX WAIT"

        return when {
            a <= 8f -> "FIX EXCELLENT"
            a <= 20f -> "FIX GOOD"
            a <= 50f -> "FIX FAIR"
            else -> "FIX LOW"
        }
    }

    private fun motionLabel(): String {
        val s = speedKmh
            ?: return "MOTION --"

        return when {
            s < 1.2f -> "STILL"
            s < 8f -> "WALK"
            s < 25f -> "MOVE"
            else -> "VEHICLE"
        }
    }

    private fun cardinalDirection(
        degrees: Float
    ): String {
        val dirs = arrayOf(
            "N",
            "NE",
            "E",
            "SE",
            "S",
            "SW",
            "W",
            "NW"
        )

        val normalized =
            (
                (degrees % 360f) +
                    360f
                ) % 360f

        val index =
            (
                (normalized + 22.5f) /
                    45f
                ).toInt() % 8

        return dirs[index]
    }

    override fun onResume() {
        super.onResume()
        syncFieldFocusAssistant()
        cameraActivityResumed = true
        performance973.cadence.clear()
        performance973.light=IconDock973.prefs(this).getBoolean("light",false)
        automaticRetries973=0
        uiHandler.removeCallbacks(sensorWatch973)
        uiHandler.postDelayed(sensorWatch973,2200)
        if (!cameraUiReady) return
        resumeCameraRuntime()
    }

    // Presentation layer only. CameraX frames for recording and metering stay untouched.
    internal fun applyFinderShade19(){
        if(!::previewView.isInitialized || currentCameraPage()!=DevelopUgandaCameraPage.MAIN)return
        val shade=Finder952.active(this).shadeAlpha
        val color=Color.argb(shade,0,0,0)
        if((previewView.foreground as? ColorDrawable)?.color!=color)
            previewView.foreground=ColorDrawable(color)
    }

    private fun resumeCameraRuntime() {
        // Launch can finish after onResume. Attach Main controls only once the final root exists.
        vision101?.engine?.resume()
        vision101?.quick?.resume()
        applyFinderShade19()
        startDirectorLoop()
        DevelopUgandaV272FieldSoundContinuity.setActiveProject(
            this,
            v260ProjectName(),
            currentCameraPage(),
        )
        if (::root.isInitialized) {
            DevelopUgandaV272FieldSoundContinuity.refreshGhost(this, root)
        }
        broadcastCameraChrome?.onResume()
        f12CameraShell?.onResume()
        f9StartInterviewTelemetry()

        refreshV228BrandUi()
        lastV233ColorMonitorKey = ""
        refreshV233ColorMonitor()

        rotationVectorSensor?.let { sensor ->
            sensorManager.registerListener(
                this,
                sensor,
                SensorManager.SENSOR_DELAY_GAME
            )
        }

        ambientLightSensor?.let { sensor ->
            sensorManager.registerListener(
                this,
                sensor,
                SensorManager.SENSOR_DELAY_NORMAL
            )
        }

        if (
            Build.VERSION.SDK_INT >=
                Build.VERSION_CODES.Q &&
            !thermalListenerRegistered
        ) {
            try {
                powerManager.addThermalStatusListener(
                    thermalStatusListener
                )

                thermalStatus =
                    powerManager.currentThermalStatus

                thermalListenerRegistered =
                    true
            } catch (_: Exception) {
                thermalListenerRegistered =
                    false
            }
        }
        if (
            ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED &&
            !cameraPreviewStreaming && camera==null && !cameraProviderRequestInFlight && !cameraBindInProgress
        ) {
            startCamera()
        }
        if (!cameraPreviewStreaming) {
            scheduleCameraPreviewRecovery(CAMERA_PREVIEW_START_TIMEOUT_MS)
        }
    }

    override fun onPause() {
        if(vision101!=null&&masterVideo.session13?.armed==true)resolve13(false)
        vision101?.engine?.pause()
        vision101?.quick?.pause()
        vision101?.desk?.pause()
        cancel101();vision101?.resetFrame()
        uiHandler.removeCallbacks(sensorWatch973)
        LensGlass16.remember(this,useFront)
        cameraKeyDown.clear()
        closeCameraTools()
        stopStudioMoves()
        studioReview?.close(); studioReview=null
        liveSubjectTap?.let(uiHandler::removeCallbacks)
        liveSubjectTap = null
        liveSubjectPanel.close()
        replayDesk?.close()
        replayDesk = null
        viewfinderControls?.hideExposure()
        viewfinderControls?.leaveClean()
        captureLensTracker.reset()
        proPhotoTicket++
        proPhotosPending = false
        zoomBurstCapturing=false; bindAfterZoomBurst=false
        proRestoreSeries?.invoke(); proRestoreSeries=null
        cameraActivityResumed = false
        if(exposureControl.betweenSegments) { cancelCrashSafeContinuation();cancelStatusSegmentation();exposureControl.end() }
        motionEventsView?.reset()
        uiHandler.removeCallbacks(directorRunnable)
        if (::directorOverlayView.isInitialized) directorOverlayView.invalidatePendingFrames()
        uiHandler.removeCallbacks(delayedIdleMessage19)
        uiHandler.removeCallbacks(cameraPreviewWatchdogRunnable)
        if (!cameraUiReady) {
            super.onPause()
            return
        }
        if (recording != null) {
            releaseAfterRecordingFinalizes = true
            cancelCrashSafeContinuation()
            cancelStatusSegmentation()
            runCatching {
                DevelopUgandaV276RecordingSafety.addEvent(this, "INTERRUPTION • APP BACKGROUND/LOCK • FINALISE CLEAN")
                statusView.text = "INTERRUPTED • FINALISING CLEAN"
                recordButton.text = "SAVING…"
                recordButton.requires953("Wait until the current segment is saved before starting another take.").isEnabled = false
                recording?.stop()
            }
        } else {
            releaseIdleCameraOwnership(clearProvider = true)
        }
        f12CameraShell?.onPause()
        broadcastCameraChrome?.onPause()
        uiHandler.removeCallbacks(f9InterviewTelemetryRunnable)
        try {
            sensorManager.unregisterListener(this)
        } catch (_: Exception) {
        }

        if (
            Build.VERSION.SDK_INT >=
                Build.VERSION_CODES.Q &&
            thermalListenerRegistered
        ) {
            try {
                powerManager.removeThermalStatusListener(
                    thermalStatusListener
                )
            } catch (_: Exception) {
            }

            thermalListenerRegistered =
                false
        }

        super.onPause()
    }

    override fun onStop() {
        // onPause normally performs this release before another Activity can
        // acquire the process-wide provider. Keep this second idle guard for
        // device-specific multi-window/Fold lifecycle ordering.
        if (cameraUiReady && recording == null && provider != null) {
            releaseIdleCameraOwnership(clearProvider = true)
        }
        super.onStop()
    }

    override fun onAccuracyChanged(
        sensor: Sensor?,
        accuracy: Int
    ) {
    }

    override fun onSensorChanged(
        event: SensorEvent?
    ) {
        if (
            event ==
                null
        ) {
            return
        }

        if (
            event.sensor.type ==
                Sensor.TYPE_LIGHT
        ) {
            ambientLux =
                event.values
                    .firstOrNull()
                    ?.coerceAtLeast(
                        0f
                    )

            updateLightAdvisor()
            return
        }

        if (
            event.sensor.type !=
                Sensor.TYPE_ROTATION_VECTOR
        ) {
            return
        }

        try {
            val rotationMatrix = FloatArray(9)
            val orientation = FloatArray(3)

            SensorManager.getRotationMatrixFromVector(
                rotationMatrix,
                event.values
            )
            SensorManager.getOrientation(
                rotationMatrix,
                orientation
            )

            val azimuth =
                Math.toDegrees(
                    orientation[0].toDouble()
                ).toFloat()
            val pitch =
                Math.toDegrees(
                    orientation[1].toDouble()
                ).toFloat()
            val roll =
                Math.toDegrees(
                    orientation[2].toDouble()
                ).toFloat()

            val previousAzimuth =
                compassAzimuthDeg
            val previousPitch =
                phonePitchDeg
            val previousRoll =
                phoneRollDeg

            val normalizedAzimuth =
                (
                    (azimuth % 360f) +
                        360f
                    ) % 360f

            compassAzimuthDeg =
                normalizedAzimuth
            phonePitchDeg =
                pitch
            phoneRollDeg =
                roll

            val now =
                SystemClock.elapsedRealtime()

            if (
                previousAzimuth !=
                    null &&
                previousPitch !=
                    null &&
                previousRoll !=
                    null &&
                lastMotionSampleMs >
                    0L
            ) {
                val dt =
                    (
                        now -
                            lastMotionSampleMs
                        ).coerceAtLeast(
                            1L
                        )

                val azRaw =
                    kotlin.math.abs(
                        normalizedAzimuth -
                            previousAzimuth
                    )

                val azDelta =
                    minOf(
                        azRaw,
                        360f -
                            azRaw
                    )

                val rollDelta =
                    kotlin.math.abs(
                        roll -
                            previousRoll
                    )

                val pitchDelta =
                    kotlin.math.abs(
                        pitch -
                            previousPitch
                    )

                val scale =
                    (
                        16.67f /
                            dt.toFloat()
                        ).coerceIn(
                            0.35f,
                            2.5f
                        )

                val rawScore =
                    (
                        (
                            rollDelta +
                                pitchDelta +
                                (
                                    azDelta *
                                        0.35f
                                    )
                            ) *
                            4.2f *
                            scale
                        ).coerceIn(
                            0f,
                            100f
                        )

                cameraShakeScore =
                    (
                        cameraShakeScore *
                            0.72f
                        ) +
                        (
                            rawScore *
                                0.28f
                            )
            }

            lastMotionSampleMs =
                now
        } catch (_: Exception) {
        }
    }

    private fun startGnssMonitor() {
        if (
            Build.VERSION.SDK_INT <
            Build.VERSION_CODES.N
        ) {
            return
        }

        if (
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        if (gnssCallbackHolder != null) {
            return
        }

        try {
            val callback =
                object : GnssStatus.Callback() {
                    override fun onSatelliteStatusChanged(
                        status: GnssStatus
                    ) {
                        gnssSatellitesVisible =
                            status.satelliteCount

                        var used = 0
                        for (
                            i in
                            0 until status.satelliteCount
                        ) {
                            if (status.usedInFix(i)) {
                                used++
                            }
                        }
                        gnssSatellitesUsed = used
                    }

                    override fun onStopped() {
                        gnssSatellitesVisible = -1
                        gnssSatellitesUsed = -1
                    }
                }

            gnssCallbackHolder = callback
            locationManager.registerGnssStatusCallback(
                callback,
                Handler(Looper.getMainLooper())
            )
        } catch (_: Exception) {
            gnssCallbackHolder = null
        }
    }

    private fun stopGnssMonitor() {
        if (
            Build.VERSION.SDK_INT <
            Build.VERSION_CODES.N
        ) {
            return
        }

        val callback =
            gnssCallbackHolder as?
                GnssStatus.Callback
                ?: return

        try {
            locationManager.unregisterGnssStatusCallback(
                callback
            )
        } catch (_: Exception) {
        }

        gnssCallbackHolder = null
    }

    private fun gnssOverlay(): String {
        val altText =
            alt?.let {
                String.format(
                    Locale.US,
                    "ALT %.0fm",
                    it
                )
            } ?: "ALT --"

        val accText =
            accuracy?.let {
                String.format(
                    Locale.US,
                    "ACC ±%.0fm",
                    it
                )
            } ?: "ACC --"

        val satText =
            if (
                gnssSatellitesVisible >= 0 &&
                gnssSatellitesUsed >= 0
            ) {
                "SAT ${gnssSatellitesUsed}/${gnssSatellitesVisible}"
            } else {
                "SAT --/--"
            }

        return "$altText • $accText • $satText • ${gpsQualityLabel()} • FIX ${gpsFixAgeText()}"
    }

    private fun navigationOverlay(): String {
        val compassText =
            compassAzimuthDeg?.let {
                String.format(
                    Locale.US,
                    "COMP %.0f° %s",
                    it,
                    cardinalDirection(it)
                )
            } ?: "COMP --"

        val gpsHeadingText =
            heading?.let {
                String.format(
                    Locale.US,
                    "GPS HDG %.0f° %s",
                    it,
                    cardinalDirection(it)
                )
            } ?: "GPS HDG --"

        val speedText =
            speedKmh?.let {
                String.format(
                    Locale.US,
                    "SPD %.1fkm/h",
                    it
                )
            } ?: "SPD --"

        val distanceText =
            if (recording != null) {
                if (distanceTravelledM >= 1000f) {
                    String.format(
                        Locale.US,
                        "DIST %.2fkm",
                        distanceTravelledM / 1000f
                    )
                } else {
                    String.format(
                        Locale.US,
                        "DIST %.0fm",
                        distanceTravelledM
                    )
                }
            } else {
                "DIST STBY"
            }

        return "$compassText • $gpsHeadingText • $speedText • ${motionLabel()} • $distanceText"
    }

    private fun orientationOverlay(): String {
        val pitch =
            phonePitchDeg?.let {
                String.format(
                    Locale.US,
                    "TILT %.1f°",
                    it
                )
            } ?: "TILT --"

        val roll =
            phoneRollDeg?.let {
                String.format(
                    Locale.US,
                    "HORIZON %.1f°",
                    it
                )
            } ?: "HORIZON --"

        val level =
            phoneRollDeg?.let {
                when {
                    kotlin.math.abs(it) <= 1.0f ->
                        "LEVEL LOCK"
                    kotlin.math.abs(it) <= 3.0f ->
                        "LEVEL NEAR"
                    else ->
                        "LEVEL ADJUST"
                }
            } ?: "LEVEL --"

        return "$pitch • $roll • $level"
    }

    private fun audioLevelOverlay(): String {
        if (
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return "MIC OFF"
        }

        if (recording == null) {
            return "MIC READY"
        }

        val amplitude =
            audioAmplitude.coerceIn(
                0.0,
                1.0
            )

        val percent =
            (amplitude * 100.0)
                .roundToInt()

        val dbfs =
            if (amplitude > 0.0001) {
                (
                    20.0 *
                        log10(amplitude)
                    ).coerceAtLeast(-80.0)
            } else {
                -80.0
            }

        return String.format(
            Locale.US,
            "%s • LVL %d%% • %.1fdBFS",
            audioStateLabel,
            percent,
            dbfs
        )
    }

    private fun interviewCameraPrefs() =
        duSharedPreferences(
            // New Interview-only keys live in the same per-experience store
            // used by the shared camera engine. Existing modes never read
            // this V281 experience id or any of these keys.
            reportCameraPrefsName(),
            Context.MODE_PRIVATE
        )

    private fun loadInterviewCameraPreferences() {
        val prefs = interviewCameraPrefs()
        interviewAnalysisEnabled = false // Ask for this interview session before analysing frames.
        // The legacy setting affects only the optional additional trend.
        interviewBurnInEnabled = prefs.getBoolean("burn_in_enabled", false)
        interviewTwoShotEnabled = prefs.getBoolean("two_shot_enabled", false)
    }

    private fun saveInterviewCameraPreferences() {
        if (!isInterviewCamera()) return
        interviewCameraPrefs()
            .edit()
            .putBoolean("analysis_enabled", interviewAnalysisEnabled)
            .putBoolean("burn_in_enabled", interviewBurnInEnabled)
            .putBoolean("two_shot_enabled", interviewTwoShotEnabled)
            .apply()
    }

    private fun showInterviewConsentIfNeeded() {
        val prefs = interviewCameraPrefs()
        if (prefs.getBoolean("consent_notice_seen", false) && readings27?.allowed==true) return

        val speechChoice=android.widget.CheckBox(this).apply{
            text="I also have permission for a private transcript and suggested question timings on this device."
            setTextColor(android.graphics.Color.WHITE)
            textSize=15f
            buttonTintList=android.content.res.ColorStateList.valueOf(0xff78e5cf.toInt())
            tag="transcript_consent51"
            setBackgroundColor(0xff102337.toInt())
            isChecked=false
            setPadding(paddingLeft+12,12,18,12)
        }
        AlertDialog.Builder(this)
            .setView(speechChoice)
            .setTitle("INTERVIEW CAM • CONSENT")
            .setMessage(
                "Tell the subject that they are being recorded. Get permission from everyone in frame. " +
                    "Interview Cam measures visible movement on this phone and can prepare a short private preview during recording. " +
                    (if(readings27?.plan()?.on("Burn into video")==true)"After Stop, video 2 opens with permanent readings and moving crops. Clean, analysis and review save separately. "
                    else "Permanent graphics are OFF. Enable them in Interview Intelligence → Record. ") +
                    "Close records a clean video only. " +
                    "These readings cannot establish intent or truthfulness. Open the Island → Interview Intelligence to customise or stop readings."
            )
            .setPositiveButton("I have permission") { _, _ ->
                prefs.edit().putBoolean("consent_notice_seen", true).apply()
                readings27?.speech51=speechChoice.isChecked
                readings27?.permit(true)
            }
            .setNeutralButton("Saved video") { _, _ -> pickInterview48() }
            .setNegativeButton("CLOSE") { _, _ -> readings27?.permit(false) }
            .setOnCancelListener { readings27?.permit(false) }
            .show()
    }

    private fun loadReporterIdentity() {
        val prefs =
            duSharedPreferences(
                "develop_uganda_reporter",
                Context.MODE_PRIVATE
            )

        reporterName =
            prefs.getString(
                "reporter_name",
                "CITIZEN"
            )
                ?.trim()
                ?.takeIf { it.isNotBlank() }
                ?: "CITIZEN"

        storyId =
            prefs.getString(
                "story_id",
                ""
            )
                ?.trim()
                ?: ""
    }

    private fun reporterDisplayName(): String {
        return reporterName
            .ifBlank { "CITIZEN" }
            .take(28)
    }

    private fun storyDisplayId(): String {
        return storyId
            .ifBlank { "--" }
            .take(24)
    }

    private fun newReportId(): String {
        clipSequence =
            nextClipSequence()

        return "DU-" +
            SimpleDateFormat(
                "yyMMdd-HHmmss",
                Locale.US
            ).format(Date()) +
            "-" +
            clipSequenceText()
    }

    private fun identityButtonText(): String {
        return "REPORT ID\n$reportId • ${reporterDisplayName()} • ${storyDisplayId()}"
    }

    private fun showIdentityDialog() {
        val container =
            LinearLayout(this).apply {
                orientation =
                    LinearLayout.VERTICAL
                setPadding(
                    dp(18),
                    dp(8),
                    dp(18),
                    dp(4)
                )
            }

        val reporterInput =
            EditText(this).apply {
                hint = "Reporter / citizen name"
                setText(
                    if (
                        reporterName ==
                        "CITIZEN"
                    ) {
                        ""
                    } else {
                        reporterName
                    }
                )
                isSingleLine = true
            }

        val storyInput =
            EditText(this).apply {
                hint = "Story ID / assignment (optional)"
                setText(storyId)
                isSingleLine = true
            }

        container.addView(reporterInput)
        container.addView(storyInput)

        AlertDialog.Builder(this)
            .setTitle(
                "develop.uganda Report Identity"
            )
            .setMessage(
                "These fields are burned into the recorded report."
            )
            .setView(container)
            .setPositiveButton(
                "SAVE"
            ) { _, _ ->
                reporterName =
                    reporterInput.text
                        .toString()
                        .trim()
                        .ifBlank {
                            "CITIZEN"
                        }

                storyId =
                    storyInput.text
                        .toString()
                        .trim()

                duSharedPreferences(
                    "develop_uganda_reporter",
                    Context.MODE_PRIVATE
                )
                    .edit()
                    .putString(
                        "reporter_name",
                        reporterName
                    )
                    .putString(
                        "story_id",
                        storyId
                    )
                    .apply()

                refreshHud()
            }
            .setNegativeButton(
                "CANCEL",
                null
            )
            .show()
    }

    private fun coordinateOverlay(): String {
        val b = StringBuilder("GPS")

        if (lat != null && lon != null) {
            b.append(
                String.format(
                    Locale.US,
                    " • LAT %.5f LON %.5f",
                    lat,
                    lon
                )
            )
        } else {
            b.append(" --")
        }

        if (alt != null) {
            b.append(
                String.format(
                    Locale.US,
                    " • ALT %.0fm",
                    alt
                )
            )
        }

        if (accuracy != null) {
            b.append(
                String.format(
                    Locale.US,
                    " • ±%.0fm",
                    accuracy
                )
            )
        }

        if (heading != null) {
            b.append(
                String.format(
                    Locale.US,
                    " • HDG %.0f°",
                    heading
                )
            )
        }

        if (speedKmh != null) {
            b.append(
                String.format(
                    Locale.US,
                    " • SPD %.1fkm/h",
                    speedKmh
                )
            )
        }

        return b.toString()
    }

    private fun drawFitText(
        canvas: Canvas,
        value: String,
        x: Float,
        y: Float,
        maxWidth: Float,
        paint: Paint,
        minSize: Float
    ) {
        var size = paint.textSize

        while (
            paint.measureText(value) > maxWidth &&
            size > minSize
        ) {
            size *= 0.94f
            paint.textSize = size
        }

        val textToDraw = if (
            paint.measureText(value) <= maxWidth
        ) {
            value
        } else {
            var end = value.length
            val ellipsis = "…"

            while (
                end > 1 &&
                paint.measureText(
                    value.substring(0, end) + ellipsis
                ) > maxWidth
            ) {
                end--
            }

            value.substring(0, end) + ellipsis
        }

        drawReportTextBackplate(
            canvas,
            textToDraw,
            x,
            y,
            paint
        )

        val savedStyle =
            paint.style

        val savedColor =
            paint.color

        val savedStroke =
            paint.strokeWidth

        // V192: high-contrast recorded text. A solid black outline sits
        // behind the chosen text colour so the burn-in stays readable on
        // white walls, sky, sunlight and other bright video backgrounds.
        paint.style =
            Paint.Style.STROKE

        paint.strokeWidth =
            paint.textSize *
                reportHudOutlineScale()

        paint.color =
            reportHudOutlineColor()

        canvas.drawText(
            textToDraw,
            x,
            y,
            paint
        )

        paint.style =
            Paint.Style.FILL

        paint.strokeWidth =
            savedStroke

        paint.color =
            savedColor

        canvas.drawText(
            textToDraw,
            x,
            y,
            paint
        )

        paint.style =
            savedStyle
    }

    /**
     * FIX3 recorder containment retained by FIX4. A codec/camera callback
     * must not bring down the whole application: keep the recording owner
     * until CameraX finalizes, request a controlled stop, and show the actual
     * failure class on the shooting screen.
     */
    private fun recorderCoreFailure(stage: String, failure: Throwable) {
        val kind = failure.javaClass.simpleName.ifBlank { "UNKNOWN" }
        runCatching {
            DevelopUgandaV276RecordingSafety.addEvent(
                this,
                "REC $stage • $kind"
            )
        }
        runCatching {
            statusView.text = "REC PROTECTED • $kind"
            statusView.setTextColor(DevelopUgandaFivemods8Theme.accent)
            recordButton.text = "SAVING…"
            recordButton.requires953("Wait until the current segment is saved before starting another take.").isEnabled = false
            toast("Recorder protected • $kind")
        }
        // Do not clear `recording` here. CameraX needs that owner alive until
        // its Finalize event has either saved or reported the clip.
        runCatching { recording?.stop() }
    }

    private fun isStatusCamera(): Boolean =
        additiveModeProfile()?.deliveryProfile ==
            DevelopUgandaDeliveryProfile.WHATSAPP_STATUS

    private val statusSegmentStopRunnable =
        Runnable {
            if (!isStatusCamera() || recording == null) return@Runnable

            // This is a controlled stop: Finalize retains ownership until the
            // source master is safely written, then starts the next segment.
            statusSegmentRestartPending = true
            crashSafeRestartPending = true
            crashSafeSegmentContinuation = true
            statusView.text = "STATUS SEGMENT • SAVING"
            recordButton.text = "SAVING…"
            recordButton.requires953("Wait until the current segment is saved before starting another take.").isEnabled = false
            toast("Status limit reached • saving next segment")
            runCatching { recording?.stop() }
        }

    private fun scheduleStatusSegmentIfNeeded() {
        uiHandler.removeCallbacks(statusSegmentStopRunnable)
        if (!isStatusCamera()) return

        val durationMs = DevelopUgandaStatusPolicy.segmentDurationMs(this) ?: return
        uiHandler.postDelayed(statusSegmentStopRunnable, durationMs)
    }

    private fun cancelStatusSegmentation() {
        statusSegmentRestartPending = false
        uiHandler.removeCallbacks(statusSegmentStopRunnable)
    }

    private fun cancelCrashSafeContinuation() {
        crashSafeRestartPending = false
        crashSafeSegmentContinuation = false
        crashSafeSegmentStopRequested = false
    }

    private var keep13:(()->Unit)?=null
    internal fun capabilities13():Pair<Boolean,Boolean>{
        val ois=proCameraData()?.get(CameraCharacteristics.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION)?.contains(1)==true
        val eis=runCatching{camera?.cameraInfo?.let{Recorder.getVideoCapabilities(it).isStabilizationSupported}==true}.getOrDefault(false)
        return ois to (eis&&masterVideo.format==null)
    }
    internal fun configure13(){
        if(!mainControlsEnabled()||recording!=null||operatorLocked)return
        bindCamera()
    }
    internal fun previewReady14()=cameraPreviewStreaming&&!cameraBindInProgress&&!cameraBindRequested&&camera!=null
    internal fun isPhoto14()=captureModes[captureModeIndex]=="PHOTO"
    internal fun clean14(){if(mainControlsEnabled()&&!operatorLocked)viewfinderControls?.toggleClean()}
    internal fun cleanLabel14()=when{
        masterVideo.session13?.armed==true->"Keep"
        recording!=null->"● Stop  "+("%02d:%02d".format(Locale.US,v255RecordedDurationNs/60000000000L,v255RecordedDurationNs/1000000000L%60))
        isPhoto14()->"Take photo"
        else->"Record"
    }
    internal fun live14():String{
        val frame=freshIrisFrame()
        val data=studioReadings()
        val stop=frame?.stop?.let{"f/%.1f".format(Locale.US,it)}?:"f/—"
        val size=if(isPhoto14())imageCapture?.resolutionInfo?.resolution else videoCapture?.resolutionInfo?.resolution
        return "ISO "+data["ISO / gain"]+"    "+data["Shutter speed"]+"    "+stop+"    WB "+data["White balance"]+
            "\nEV "+data["Exposure compensation"]+"   "+data["Lens and focal length"]+"   "+(size?:"—")+"   "+data["Frame rate"]
    }
    internal fun armed14()=recording!=null&&masterVideo.session13?.armed==true
    internal fun photoIssue14():String?=when{
        boundPhoto.enabled||photoPlan().triple->"Set Photo Lab to single JPEG first"
        proPhotoFormat!=ImageCapture.OUTPUT_FORMAT_JPEG||proSeries!="Standard"||proBurst!=1||engineBurstNumber!=0->"Use Standard, one JPEG and no other burst"
        else->null
    }
    internal fun arm13(seconds:Int){
        if(!mainControlsEnabled()||recording!=null||!connected101()||!visible101()||
            captureModes[captureModeIndex]!="VIDEO"||intent101.active||seconds !in listOf(3,5,10,15)){
            toast("Choose Main Video and wait for a live view");return
        }
        recordMain13(seconds)
    }
    internal fun resolve13(keep:Boolean){
        val s=masterVideo.session13?:return
        if(!s.armed||recording==null||s.pre.cancelled)return
        if(keep){
            vision101?.quick?.kept(s)
            vision101?.field?.mark()
            s.pre.keep()
            keep13?.invoke()
            keep13=null
            recordButton.text="■ STOP"
            statusView.text="● REC • Pre-roll kept"
            vision101?.engine?.hideHud()
        }else{
            vision101?.quick?.disarmed()
            s.pre.discard()
            keep13=null
            vision101?.engine?.hideHud()
            cancelCrashSafeContinuation()
            masterVideo.stopCopies98()
            recording?.stop()
        }
    }
    private fun toggleRecording(){
        if(vision101!=null&&recording!=null&&masterVideo.session13?.armed==true){resolve13(true);return}
        recordMain13(0)
    }
    private fun recordMain13(armSeconds:Int) {
        if(armSeconds>0&&(!visible101()||!connected101()||recording!=null||captureModes[captureModeIndex]!="VIDEO"))return
        if(intent101.active){cancel101();if(recording==null)return}
        if(vision101?.on("instant")==true&&recording==null&&captureModes[captureModeIndex]=="VIDEO"&&
            cameraActivityResumed&&hasWindowFocus()&&recordButton.isEnabled&&!connected101()&&
            Performance973.granted(this,Manifest.permission.CAMERA)&&!crashSafeSegmentContinuation&&!statusSegmentRestartPending){
            await101();return
        }
        if (mainControlsEnabled() && captureModes[captureModeIndex]=="PHOTO") {
            if (mainPhotoReady() || (cameraActivityResumed && cameraPreviewStreaming && imageCapture!=null)) takePhoto()
            else { proPhotoStatus="Waiting for still capture"; toast(proPhotoStatus) }
            return
        }
        if (recording == null && (!cameraActivityResumed || !cameraPreviewStreaming)) {
            toast("Wait for the camera preview before capturing")
            return
        }
        if (captureModes[captureModeIndex] == "PHOTO") {
            takePhoto()
            return
        }

        if (recording == null && isStatusCamera()) {
            if (DevelopUgandaStatusPolicy.segmentDurationMs(this) == null) {
                DevelopUgandaStatusPolicy.requireConfirmedLimit(this) {
                    toggleRecording()
                }
                return
            }
        }

        val vc = videoCapture ?: run {
            toast("Camera is still starting")
            return
        }

        if (recording != null) {
            cancelCrashSafeContinuation()
            cancelStatusSegmentation()
            statusView.text = "SAVING…"
            recordButton.text = "SAVING…"
            recordButton.requires953("Wait until the current segment is saved before starting another take.").isEnabled = false
            masterVideo.stopCopies98()
            IslandFeed.forHost(this).saving()
            runCatching { recording?.stop() }
            return
        }

        if(currentCameraPage()==DevelopUgandaCameraPage.INTERVIEW && readings27?.enabled==true){
            val free=filesDir.usableSpace
            val oneMin=(coreDeliveredBitrateBps.coerceAtLeast(8000000).toLong()+32000000L)*60/8
            if(free in 1 until oneMin)android.widget.Toast.makeText(this,"Low storage · allow about "+(oneMin/1048576L)+" MB per minute for all copies and processing",android.widget.Toast.LENGTH_LONG).show()
        }
        Safety9712.guard(this,space9712())?.let{android.widget.Toast.makeText(this,it,android.widget.Toast.LENGTH_SHORT).show();return}
        if(!crashSafeSegmentContinuation && !statusSegmentRestartPending){
            val issue=when{
                !Performance973.granted(this,Manifest.permission.CAMERA)->"Allow camera access in Android settings"
                camera==null || vc.resolutionInfo==null->"Video profile binding · wait for preview or hold Workflow for Recovery"
                else->deviceIssue973()
            }
            if(issue!=null){performance973.fault=issue;toast(issue);return}
            if((!mainControlsEnabled() || proMic) && !Performance973.granted(this,Manifest.permission.RECORD_AUDIO)){
                requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO),7107)
                toast("Allow microphone, then press REC again")
                return
            }
        }
        if(!exposureControl.beforeRecord({recordMain13(armSeconds)})) return
        v273ExposureRampGeneration=-1L
        if(!resolution.mayRecord({recordMain13(armSeconds)})) return
        val resolutionRequest=resolution.snapshot()
        val cameraPage = currentCameraPage()
        val continuingProtectedTake = crashSafeSegmentContinuation && crashSafeTake != null
        if (!continuingProtectedTake) {
            val fieldPreflight = DevelopUgandaFivemods12Preflight.snapshot(this, cameraPage)
            if (!fieldPreflight.mayRecord) {
                val fieldDialog = AlertDialog.Builder(this)
                    .setTitle("FIVEMODS 12 PREFLIGHT • UNAVAILABLE")
                    .setMessage(fieldPreflight.items.joinToString("\n") { "${it.label} • ${it.stateLabel} • ${it.reason}" })
                    .setNegativeButton("CLOSE", null)
                    .setPositiveButton("OPEN FIELD CONSOLE") { _, _ ->
                        startActivity(Intent(this, DevelopUgandaFivemods12FieldConsoleActivity::class.java).putExtra(DevelopUgandaFivemods12FieldConsoleActivity.EXTRA_MODE, cameraPage.name))
                    }
                    .create()
                DevelopUgandaDialogStyler.show(fieldDialog, cameraPage)
                return
            }
            val safetyPreflight = DevelopUgandaV276RecordingSafety.recordingPreflight(this, cameraPage)
            if (!safetyPreflight.mayStart) {
                val refusedDialog = AlertDialog.Builder(this)
                    .setTitle("RECORDING PREFLIGHT • REFUSED")
                    .setMessage(
                        safetyPreflight.blocked.joinToString("\n") { "• $it" } +
                            if (safetyPreflight.warnings.isEmpty()) "" else {
                                "\n\nUNKNOWN / WARNING\n" +
                                    safetyPreflight.warnings.joinToString("\n") { "• $it" }
                            }
                    )
                    .setPositiveButton("ACKNOWLEDGE", null)
                    .create()
                DevelopUgandaDialogStyler.show(refusedDialog, cameraPage)
                return
            }

            val proceededWarnings = buildList {
                fieldPreflight.items
                    .filter {
                        it.state == DevelopUgandaFivemods12Availability.LIMITED ||
                            it.state == DevelopUgandaFivemods12Availability.UNKNOWN
                    }
                    .forEach { add("${it.label} • ${it.stateLabel} • ${it.reason}") }
                addAll(safetyPreflight.warnings)
            }.distinct()
            if (proceededWarnings.isNotEmpty()) {
                DevelopUgandaV276RecordingSafety.addEvent(
                    this,
                    "PREFLIGHT WARNING PROCEEDED • ${proceededWarnings.joinToString(" • ")}",
                )
            }

            crashSafeTakeRoot = f9NewTakeId(cameraPage.name)
            crashSafeTake = runCatching {
                DevelopUgandaCrashSafeTake.begin(
                    this,
                    crashSafeTakeRoot,
                    cameraPage,
                    proceededWarnings,
                )
            }.getOrElse { failure ->
                DevelopUgandaV276RecordingSafety.addEvent(
                    this,
                    "REC PREFLIGHT • MANIFEST ${failure.javaClass.simpleName}",
                )
                null
            }
        }
        crashSafeSegmentContinuation = false
        crashSafeSegmentStopRequested = false
        val protectedTake = crashSafeTake ?: run {
            toast("Recording refused • safety manifest unavailable")
            return
        }
        val f9TakeId = protectedTake.nextSegmentName()
        val diagnosticName = "${f9TakeId}_CLEAN"

        try {
            val hasMicPermission =
                ContextCompat.checkSelfPermission(
                    this,
                    android.Manifest.permission.RECORD_AUDIO
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED

            if (!hasMicPermission && (!mainControlsEnabled() || proMic)) {
                requestPermissions(
                    arrayOf(android.Manifest.permission.RECORD_AUDIO),
                    7107
                )
                toast("Allow microphone, then press REC again")
                return
            }

            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, if(isInterviewCamera()) "01_$diagnosticName.mp4" else "$diagnosticName.mp4")
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (android.os.Build.VERSION.SDK_INT >= 29) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, if(isInterviewCamera())"Movies/DU Interview Clean" else "Movies/develop.uganda")
                }
            }
            val outputOptions =
                MediaStoreOutputOptions.Builder(
                    contentResolver,
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                )
                    .setContentValues(values)
                    .build()

            // CameraX keeps ownership of the embedded CLEAN audio. The V272
            // worker may open a separate companion safety WAV; it never
            // replaces or rewrites CameraX's track.
            tabletop?.beforeRecording()
            // Keep a recoverable source for comparison even when Gallery should receive only the annotated take.
            val original27=readings27?.cleanFile48(diagnosticName)
            val prepared = if(original27!=null)vc.output.prepareRecording(this,
                androidx.camera.video.FileOutputOptions.Builder(original27).build())
                else vc.output.prepareRecording(this, outputOptions)
            val pending = if (mainControlsEnabled() && !proMic) prepared else prepared.withAudioEnabled(viewfinderControlsEnabled() && studioMuted)

            var v28019LastRouteCheckMs = 0L
            masterVideo.prepare98(armSeconds)
            val session13=masterVideo.session13
            fun clock13(rawNs:Long):Long=if(armSeconds==0||session13==null)rawNs else session13.writtenUs13*1000L
            val requested13=vc.resolutionInfo?.resolution
            val mic13=proMic
            if(armSeconds>0){
                check(session13?.armed==true)
                keep13={
                    runCatching{
                        protectedTake.onSegmentStarting(diagnosticName,original27?.absolutePath)
                        DevelopUgandaV276RecordingSafety.onRecordingStarted(this,diagnosticName,"Pre-roll • $coreDeliveredProfileLabel",
                            v260ProjectName(),v260CameraName(),v260ActiveSceneNumber,v260ActiveTakeNumber)
                    }
                    Unit
                }
            }
            var v28019AudioRouteWarned = false

            if (isInterviewCamera()) DevelopUgandaV271LiveCoach.silence(this)
            if (isTikTokCam()) recordedFlower = tikTokPrefs.getBoolean("flower_colour",false)
            vision101?.field?.requested()
            recording = pending.start(
                ContextCompat.getMainExecutor(this)
            ) recordingEvents@{ event ->
                try {
                    when (event) {
                        is VideoRecordEvent.Start -> {
                            vision101?.field?.started(mic13&&!studioMuted,armSeconds>0)
                            vision101?.quick?.recording(armSeconds)
                            vision101?.started()
                            performance973.rolling33=true; checkpoint33.reset()
                            if(!isDestroyed)watch9712.start()
                            masterVideo.begin(root)
                            Call76.capture(this,recording,currentCameraPage(),!(mainControlsEnabled() && !proMic) && !(viewfinderControlsEnabled() && studioMuted))
                            exposureControl.begin(diagnosticName,protectedTake.takeId)
                            f12ProtectionStopRequested = false
                            crashSafeSegmentStopRequested = false
                            v255RecordedDurationNs = 0L
                            v255RecordedBytes = 0L
                            audioAmplitude = 0.0
                            audioPeakAmplitude = 0.0
                            f9AudioPeakDbfs = null
                            f9SilenceStartedAtMs = 0L
                            recordStartUtc = Instant.now().toString()
                            recStarted = System.currentTimeMillis()
                            f9ActiveTake = f9CreateTakeMetadata(f9TakeId)
                            brandTimeline.start()
                            captureBrandTelemetry(0L)
                            if (mainControlsEnabled()) {
                                recognitionTimeline.start(recognitionSetting())
                                recognitionStatusAtNs = SystemClock.elapsedRealtimeNanos()
                            }
                            if(armSeconds==0)crashSafeTake?.onSegmentStarting(diagnosticName,original27?.absolutePath)
                            if (isInterviewCamera()) {
                                readings27?.start()
                                readings27?.let{live->
                                    toast(when {
                                        !live.enabled || !live.plan().on("Burn into video")->"Clean recording • permanent facial graphics off"
                                        live.plan().requireTap->"Tap the guest to include facial graphics"
                                        else->"Tracking on  ·  Video 2 opens automatically after processing"
                                    })
                                }
                                interviewTakeMarkers.clear()
                                interviewStatusAtNs = SystemClock.elapsedRealtimeNanos()
                                markRow47?.visibility=View.VISIBLE
                                probe119?.visibility=if(readings27?.strip119?.guide==true)View.VISIBLE else View.GONE
                                turnButton47?.apply{ text="Start question";visibility=if(readings27?.enabled==true)View.VISIBLE else View.GONE }
                                interviewMarkerButton?.apply { text = "Mark answer"; visibility = View.VISIBLE }
                                interviewObservationEngine?.beginRecording(diagnosticName)
                            }

                            val continuityStart =
                                runCatching {
                                    DevelopUgandaV272FieldSoundContinuity.armAudioLock(
                                        this@DevelopUgandaCameraActivity
                                    )
                                }
                            val safetyAudioStart =
                                runCatching {
                                    if (armSeconds>0 || mainControlsEnabled() && !proMic) return@runCatching null
                                    DevelopUgandaV272FieldSoundContinuity.startSafetyTrack(
                                        this@DevelopUgandaCameraActivity,
                                        diagnosticName,
                                        if (mainControlsEnabled()) proWav else DevelopUgandaV272FieldSoundContinuity.WavOptions(),
                                    )
                                }.getOrNull()
                            val safetyStart =
                                runCatching {
                                    if(armSeconds>0)return@runCatching
                                    DevelopUgandaV276RecordingSafety.onRecordingStarted(
                                        this@DevelopUgandaCameraActivity,
                                        diagnosticName,
                                        "CORE+AUDIO • FIX4 $coreDeliveredProfileLabel",
                                        v260ProjectName(),
                                        v260CameraName(),
                                        v260ActiveSceneNumber,
                                        v260ActiveTakeNumber
                                    )
                                }

                            statusView.text =
                                when {
                                    !safetyStart.isSuccess -> "● REC • SAFETY WARN"
                                    !continuityStart.isSuccess -> "● REC • AUDIO LOCK WARN"
                                    safetyAudioStart?.active != true -> "● REC • SAFETY AUDIO UNAVAILABLE"
                                    else ->
                                        "● REC • $coreDeliveredProfileLabel • ${safetyAudioStart.source} • PRIMARY + -12dB"
                                }
                            statusView.setTextColor(DevelopUgandaFivemods8Theme.record)
                            recordButton.text = if(session13?.armed==true)"KEEP" else "■ STOP"
                            vision101?.engine?.progress(session13,true)
                            DevelopUgandaCaptureFeedback.recordingStarted(recordButton)
                            recordButton.requires953("Wait until the current segment is saved before starting another take.").isEnabled = true
                            reportRecordState.setRecordingState(true)
                            if (isStatusCamera()) {
                                scheduleStatusSegmentIfNeeded()
                            }
                        }

                        is VideoRecordEvent.Status -> {
                            watch9712.update(event.recordingStats.numBytesRecorded)
                            masterVideo.progress(event.recordingStats)
                            performance973.pressure98=masterVideo.priority98||session13?.cadence?.slow==true
                            vision101?.engine?.progress(session13,false)
                            exposureControl.progress(clock13(event.recordingStats.recordedDurationNanos))
                            v255RecordedDurationNs =
                                clock13(event.recordingStats.recordedDurationNanos)
                            v255RecordedBytes =
                                (if(armSeconds>0)session13?.bytes13?:0L else event.recordingStats.numBytesRecorded)
                            vision101?.field?.progress(v255RecordedDurationNs,v255RecordedBytes,event.recordingStats.audioStats.audioAmplitude)
                            if (mainControlsEnabled()) {
                                recognitionStatusAtNs = SystemClock.elapsedRealtimeNanos()
                                recognitionTimeline.update(v255RecordedDurationNs / 1000, recognitionSetting())
                            }
                            if (isInterviewCamera()) {
                                interviewStatusAtNs = SystemClock.elapsedRealtimeNanos()
                                readings27?.status119(v255RecordedDurationNs/1000000L,
                                    event.recordingStats.audioStats.audioAmplitude.takeUnless{studioMuted})
                            }
                            tabletop?.levels(event.recordingStats.audioStats)
                            f9UpdateAudioTelemetry(event.recordingStats.audioStats.audioAmplitude)
                            captureBrandTelemetry(v255RecordedDurationNs / 1_000_000L)

                            runCatching {
                                if(session13?.armed!=true&&checkpoint33.due(clock13(event.recordingStats.recordedDurationNanos)))DevelopUgandaV276RecordingSafety.onRecordingStatus(
                                    this@DevelopUgandaCameraActivity,
                                    v255RecordedDurationNs,
                                    v255RecordedBytes,
                                    cameraPage,
                                )
                            }
                            if(session13?.armed!=true)crashSafeTake?.onSegmentProgress(v255RecordedDurationNs, v255RecordedBytes)

                            // The per-event stop condition is storage exhaustion. Avoid recomputing
                            // estimates, battery and thermal labels on every encoder callback.
                            val full33=runCatching{android.os.StatFs(android.os.Environment.getExternalStorageDirectory().path).availableBytes==0L}.getOrDefault(false)
                            if (!f12ProtectionStopRequested && full33) {
                                f12ProtectionStopRequested = true
                                cancelCrashSafeContinuation()
                                cancelStatusSegmentation()
                                statusView.text = "STORAGE FULL • FINALISING CLEAN"
                                statusView.setTextColor(DevelopUgandaFivemods8Theme.warning)
                                DevelopUgandaV276RecordingSafety.addEvent(
                                    this@DevelopUgandaCameraActivity,
                                    "PROTECTION STOP • STORAGE FULL • CLEAN FINALISE REQUESTED",
                                )
                                runCatching { recording?.stop() }
                            }

                            val safetyAudio = DevelopUgandaV272FieldSoundContinuity.safetyAudioState()
                            if (safetyAudio.active) {
                                audioStateLabel = safetyAudio.hudLine()
                                f9ActiveMic = safetyAudio.source
                            }

                            if (
                                !f12ProtectionStopRequested &&
                                !crashSafeSegmentStopRequested && !masterVideo.single && session13?.continuous13!=true &&
                                // All three outputs share a single clock. Splitting a take here
                                // resets the guest baseline and queues extra masters every 15 s.
                                !(isInterviewCamera() && readings27?.continuous50==true) &&
                                v255RecordedDurationNs >= DevelopUgandaCrashSafeTake.SEGMENT_DURATION_MS * 1_000_000L
                            ) {
                                // The Recorder Status callback already drives this check; no
                                // additional timer or capture-thread work is introduced.
                                crashSafeSegmentStopRequested = true
                                crashSafeRestartPending = true
                                crashSafeSegmentContinuation = true
                                statusSegmentRestartPending = isStatusCamera()
                                statusView.text = "SEGMENT SAFEPOINT • FINALISING CLEAN"
                                recordButton.text = "SAVING…"
                                recordButton.requires953("Wait until the current segment is saved before starting another take.").isEnabled = false
                                runCatching { recording?.stop() }
                            }

                            val routeNowMs = System.currentTimeMillis()
                            if (routeNowMs - v28019LastRouteCheckMs >= 1500L) {
                                v28019LastRouteCheckMs = routeNowMs
                                val routeChanged =
                                    runCatching {
                                        DevelopUgandaV272FieldSoundContinuity.audioRouteChanged(
                                            this@DevelopUgandaCameraActivity
                                        )
                                    }.getOrDefault(false)

                                if (routeChanged && !v28019AudioRouteWarned) {
                                    v28019AudioRouteWarned = true
                                    if(Vault98.value(applicationContext,"continue")==1){
                                        toast("Microphone changed · check sound")
                                    }else{
                                    f12ProtectionStopRequested = true
                                    cancelCrashSafeContinuation()
                                    cancelStatusSegmentation()
                                    statusView.text = "MIC DISCONNECTED / ROUTE CHANGED • FINALISING CLEAN"
                                    statusView.setTextColor(DevelopUgandaFivemods8Theme.warning)
                                    DevelopUgandaV276RecordingSafety.addEvent(
                                        this@DevelopUgandaCameraActivity,
                                        "INTERRUPTION • MICROPHONE ROUTE CHANGED • CLEAN FINALISE REQUESTED",
                                    )
                                    toast("Microphone changed • finalising cleanly")
                                    runCatching { recording?.stop() }
                                    }
                                }
                            }
                        }

                        is VideoRecordEvent.Finalize -> {
                            performance973.rolling33=false;performance973.pressure98=false
                            watch9712.cancel()
                            val discarded13=session13?.armed==true
                            keep13=null
                            vision101?.engine?.hideHud()
                            if(!discarded13)runCatching{DevelopUgandaV276RecordingSafety.onRecordingStatus(this@DevelopUgandaCameraActivity,
                                clock13(event.recordingStats.recordedDurationNanos),(if(armSeconds>0)session13?.bytes13?:0L else event.recordingStats.numBytesRecorded),cameraPage)}
                            masterVideo.finish(event,original27?.let { Uri.fromFile(it) })
                            Call76.finalise(this)
                            exposureControl.end(clock13(event.recordingStats.recordedDurationNanos),event.hasError(),
                                crashSafeRestartPending && cameraActivityResumed && !releaseAfterRecordingFinalizes)
                            if (isStatusCamera()) {
                                uiHandler.removeCallbacks(statusSegmentStopRunnable)
                            }
                            val hadError = event.hasError()||discarded13
                            val durationMs =
                                (clock13(event.recordingStats.recordedDurationNanos) / 1_000_000L)
                                    .coerceAtLeast(0L)
                            val bytes =
                                (if(armSeconds>0)session13?.bytes13?:0L else event.recordingStats.numBytesRecorded).coerceAtLeast(0L)
                            v255RecordedDurationNs = clock13(event.recordingStats.recordedDurationNanos)
                            v255RecordedBytes = bytes
                            val cleanUri = original27?.let { Uri.fromFile(it) } ?: event.outputResults.outputUri
                            vision101?.field?.finish(event.error,discarded13,durationMs,bytes)
                            vision101?.quick?.finished(if(!hadError&&cleanUri!=Uri.EMPTY)cleanUri else null)
                            if(isInterviewCamera()){
                                InterviewMaster116.capturing=false
                                if(!hadError && !discarded13){
                                    rememberInterview48(cleanUri)
                                    InterviewMaster116.saved(applicationContext,cleanUri,durationMs,!(mainControlsEnabled() && !mic13),
                                        readings27?.cues119(durationMs).orEmpty())
                                }
                            }
                            if (!hadError) {
                                ResolutionReceipt.save(this,cleanUri,resolutionRequest)
                                vision101?.saved(cleanUri,true)
                                if(vision101!=null)Review13.inspect(applicationContext,cleanUri,requested13,masterVideo.written13,mic13)
                                rememberOriginal(cleanUri,true)
                                TakeCheck28.saved(this,currentCameraPage(),cleanUri)
                            }
                            interviewMarkerButton?.visibility = View.GONE;markRow47?.visibility=View.GONE
                            if(!discarded13)crashSafeTake?.onSegmentFinalized(
                                cleanUri.takeIf { it != Uri.EMPTY },
                                durationMs,
                                bytes,
                                hadError,
                            )
                            val safetyAudioFinal = runCatching {
                                DevelopUgandaV272FieldSoundContinuity.stopSafetyTrack()
                            }.getOrNull()

                            val safetyResult =
                                if(discarded13)null else runCatching {
                                    DevelopUgandaV276RecordingSafety.onRecordingFinalized(
                                        this@DevelopUgandaCameraActivity,
                                        event.outputResults.outputUri.toString(),
                                        durationMs,
                                        bytes,
                                        hadError,
                                        emptyList<String>()
                                    )
                                }.getOrNull()

                            if (!hadError && cleanUri != Uri.EMPTY) {
                                if (!masterVideo.clean && mainControlsEnabled() && proProxy && v265ProxyEnabled()) {
                                    val spec=DevelopUgandaV265ProxyManager.BuildInfo(diagnosticName,cleanUri,recordStartUtc,v260ActiveSceneNumber,v260ActiveTakeNumber,"Main Camera")
                                    runCatching { DevelopUgandaV265ProxyManager.createProxy(applicationContext,spec) }
                                        .onFailure { toast("Could not create the review proxy") }
                                }
                                if (isTikTokCam()) measureTikTokTake(cleanUri)
                                DevelopUgandaFivemods12Identity.writeCleanSidecar(
                                    this@DevelopUgandaCameraActivity,
                                    cameraPage,
                                    "$diagnosticName.mp4",
                                    safetyResult?.ok == true,
                                    durationMs,
                                    bytes,
                                )
                                // Read-only still extraction runs after CameraX Finalize on
                                // its own worker. The CLEAN take is never opened for writing.
                                v272SaveReferenceFromTake(cleanUri, diagnosticName, recordStartUtc)
                            }

                            if (!discarded13&&(hadError || safetyResult != null)) {
                                DevelopUgandaCaptureFeedback.recordingFinished(
                                    recordButton, !hadError && safetyResult?.ok == true,
                                )
                            }
                            recording = null
                            tabletop?.finished(cleanUri.takeUnless { hadError || it == Uri.EMPTY })
                            val releaseCameraNow =
                                releaseAfterRecordingFinalizes ||
                                    !cameraActivityResumed
                            releaseAfterRecordingFinalizes = false
                            if (releaseCameraNow) {
                                releaseIdleCameraOwnership(clearProvider = true)
                            }
                            recordButton.text = "● RECORD"
                            recordButton.requires953("Wait until the current segment is saved before starting another take.").isEnabled = true
                            reportRecordState.setRecordingState(false)

                            val interviewRecordingSummary =
                                if (isInterviewCamera()) {
                                    interviewObservationEngine?.finishRecording()
                                } else {
                                    null
                                }

                            val refreshNightRate = nightRate.finish(!hadError && crashSafeRestartPending)
                            if(discarded13){
                                crashSafeTake?.finish(false)
                                crashSafeTake=null;crashSafeTakeRoot="";f9ActiveTake=null
                                if(cleanUri!=Uri.EMPTY && cleanUri.scheme=="content" && masterVideo.written13==0){
                                    val app=applicationContext
                                    Vault98.io.execute{runCatching{app.contentResolver.delete(cleanUri,null,null)}}
                                }
                                statusView.text=if(session13?.pre?.cancelled==true)"Pre-roll discarded" else "Pre-roll interrupted before Keep"
                                return@recordingEvents
                            }
                            if (refreshNightRate && !releaseCameraNow) bindCamera()
                            if (hadError) {
                                crashSafeTake?.finish(interrupted = true)
                                crashSafeTake = null
                                crashSafeTakeRoot = ""
                                cancelCrashSafeContinuation()
                                f9ActiveTake = null
                                readings27?.abort()
                                brandTimeline.finish()
                                cancelStatusSegmentation()
                                statusView.text = "CLEAN MISSING • REC ERROR ${event.error}"
                                statusView.setTextColor(DevelopUgandaFivemods8Theme.warning)
                                toast(Performance973.recording(event.error).also{performance973.fault=it})
                            } else {
                                statusView.text =
                                    safetyResult?.label
                                        ?: "SAVED • HD + AUDIO + SAFETY"
                                statusView.setTextColor(
                                    if (safetyResult == null || safetyResult.ok) {
                                        DevelopUgandaFivemods8Theme.accent
                                    } else {
                                        DevelopUgandaFivemods8Theme.warning
                                    }
                                )
                                if(!isInterviewCamera())toast(
                                    if (safetyAudioFinal?.outputPath != null) {
                                        "CLEAN + limited primary / -12dB safety audio saved"
                                    } else {
                                        "CLEAN saved • safety audio unavailable"
                                    }
                                )
                                // The original CameraX master is already safe
                                // at this point.  A selected V233 color profile
                                // now renders a separate rich Pro Color Master
                                // in the background; a failure never replaces
                                // or damages the original clip.
                                // Interview Cam owns its complete set of outputs. A default
                                // colour profile must not quietly publish a fourth movie.
                                if(!masterVideo.clean && !isInterviewCamera())runCatching {
                                    scheduleV233ColorMaster(
                                        event.outputResults.outputUri,
                                        diagnosticName
                                    )
                                }
                                if (readings27==null && !masterVideo.clean && interviewRecordingSummary != null) interviewAnnotatedExporter?.enqueue(event.outputResults.outputUri, diagnosticName, interviewRecordingSummary)
                                val f9Take = f9ActiveTake?.let {
                                    f9FinishTakeMetadata(it, interviewRecordingSummary)
                                }
                                f9ActiveTake = null
                                if(masterVideo.clean && f9Take?.interviewPlan?.on("Burn into video")!=true) {
                                    statusView.text="Original video saved · checking file"
                                    if(isInterviewCamera())toast("Clean video only • use Burn into saved video to add readings")
                                } else if (f9Take == null) {
                                    statusView.text = "CLEAN SAVED • BRAND MISSING • metadata hand-off failed"
                                    statusView.setTextColor(DevelopUgandaFivemods8Theme.warning)
                                    toast("CLEAN saved • BRAND MISSING")
                                } else {
                                    statusView.text = "CLEAN SAVED • BRAND SAVING"
                                    if (::brandResultView.isInitialized) {
                                        reviewing48=false
                                        graphTakeId = f9Take.takeId.takeIf { f9Take.interviewDisclaimer }
                                        brandResultView.setOnClickListener(null)
                                        brandResultView.isClickable = false
                                        brandResultView.isFocusable = false
                                        brandResultGeneration += 1L
                                        brandResultView.setWorking(
                                            null,
                                            null,
                                            if (f9Take.interviewPlan?.on("Burn into video")==true) "Burning facial analysis" else "BRAND EXPORT",
                                            "Original recording saved",
                                        )
                                    }
                                    if (f9Take.interviewDisclaimer) {
                                        interviewCameraPrefs().edit().putString("last_interview_clean", cleanUri.toString()).apply()
                                    }
                                    if(isInterviewCamera() && f9Take.interviewPlan?.on("Burn into video")==true){
                                        runCatching{
                                            InterviewQueue49.enqueue(applicationContext,cleanUri,f9Take)
                                            statusView.text="01 saved    /    02 facial intelligence    /    03 review"
                                        }.onFailure{
                                            android.util.Log.e("DU49","Scheduling failed",it)
                                            f9DualOutputExporter.enqueue(cleanUri,f9Take.copy(savedInterview48=true))
                                        }
                                    }else f9DualOutputExporter.enqueue(cleanUri, f9Take)
                                    // Keep TikTok's pre-existing delivery job independent of
                                    // BRAND success. STATUS is intentionally different: it
                                    // encodes only after its marked BRAND master is ready.
                                    if (f9Take.mode == "TIKTOK") {
                                        runCatching {
                                            exportAdditiveDelivery(
                                                event.outputResults.outputUri,
                                                "${f9Take.takeId}_CLEAN"
                                            )
                                        }
                                    }
                                }

                                if (statusSegmentRestartPending && isStatusCamera()) {
                                    uiHandler.postDelayed({
                                        if (recording == null && statusSegmentRestartPending) {
                                            statusSegmentRestartPending = false
                                            crashSafeRestartPending = false
                                            toggleRecording()
                                        }
                                    }, 750L)
                                } else if (crashSafeRestartPending) {
                                    uiHandler.post {
                                        if (recording == null && crashSafeRestartPending) {
                                            crashSafeRestartPending = false
                                            toggleRecording()
                                        }
                                    }
                                } else {
                                    crashSafeTake?.finish(interrupted = false)
                                    crashSafeTake = null
                                    crashSafeTakeRoot = ""
                                    crashSafeSegmentStopRequested = false
                                }
                            }
                        }

                        else -> Unit
                    }
                } catch (failure: Throwable) {
                    recorderCoreFailure("CALLBACK", failure)
                }
            }
        } catch (failure: Throwable) {
            runCatching { DevelopUgandaV272FieldSoundContinuity.stopSafetyTrack() }
            crashSafeTake?.finish(interrupted = true)
            crashSafeTake = null
            crashSafeTakeRoot = ""
            cancelCrashSafeContinuation()
            recording = null
            if (releaseAfterRecordingFinalizes || !cameraActivityResumed) {
                releaseAfterRecordingFinalizes = false
                releaseIdleCameraOwnership(clearProvider = true)
            }
            exposureControl.end()
            performance973.fault=if(failure is SecurityException)"Check microphone and camera permissions" else "Recorder start failed · check storage and video format"
            recorderCoreFailure("START", failure)
            toast(performance973.fault.orEmpty())
            recordButton.text = "● RECORD"
            recordButton.requires953("Wait until the current segment is saved before starting another take.").isEnabled = true
            if (::reportRecordState.isInitialized) reportRecordState.setRecordingState(false)
        }
    }

    private var bracket14=false
    private fun takePhoto() {
        if (proPhotosPending) { toast("Photo sequence in progress"); return }
        val owner = imageCapture ?: return
        val cam = camera ?: return
        val ticket = ++proPhotoTicket
        val main=mainControlsEnabled()
        val plan=photoPlan()
        val setup=boundPhoto
        if(setup.enabled) {
            proSavedPhotos.clear()
            proPhotosPending=true
            zoomBurstCapturing=true
            fun active()=ticket==proPhotoTicket && cameraActivityResumed && imageCapture===owner && camera===cam && !isDestroyed && !isFinishing
            fun finishAcquisition() {
                if(ticket!=proPhotoTicket)return
                zoomBurstCapturing=false
                if(bindAfterZoomBurst){bindAfterZoomBurst=false;uiHandler.post {bindCamera()}}
            }
            fun progress(s:String){proPhotoStatus=s;if(active())statusView.text=s}
            fun start() {
                if(!active()){
                    if(ticket==proPhotoTicket){proPhotosPending=false;finishAcquisition()}
                    return
                }
                val frame=freshIrisFrame()
                val lockOwned=focusLockActive && focusSuccessful==true
                val count=setup.count(frame?.iso,frame?.exposure)
                CaptureController(this,cam,owner,previewView,setup,stillPage(),count,proMeterX,proMeterY,
                    lockOwned || exposureControl.tools?.manualFocus==true || (viewfinderControlsEnabled() && proSensor.focus!=null),
                    ::active,{freshIrisFrame()?.physicalId},::captureLensRequest,captureLensTracker::finish,
                    ::progress,::finishAcquisition) {saved,message->
                    if(ticket==proPhotoTicket && !isDestroyed) {
                        proPhotosPending=false
                        proSavedPhotos.addAll(saved)
                        saved.firstOrNull()?.let {rememberOriginal(it,false)}
                        progress(message)
                        if(cameraActivityResumed)toast(message)
                    }
                }.begin()
            }
            val delay=if(main)proTimer*1000L else 0L
            if(delay>0)progress("Photo in $proTimer seconds")
            uiHandler.postDelayed({
                if(setup.stacked && active()) {
                    val startTime=SystemClock.elapsedRealtime()
                    fun stable() {
                        if(!active()){start();return}
                        val e=exposureControl
                        val sample=e.fresh
                        val held=sample!=null && (e.manual || e.limits?.ae!=true || sample.aeHeld || sample.manual) &&
                            (e.fixedWhite || e.limits?.wb!=true || sample.wbHeld)
                        if(held){start();return}
                        if(SystemClock.elapsedRealtime()-startTime>5000) {
                            proPhotosPending=false;finishAcquisition()
                            progress("Exposure hold unconfirmed · use Re-meter or Standard");toast(proPhotoStatus)
                        } else uiHandler.postDelayed({stable()},70)
                    }
                    progress("Confirming exposure")
                    if(!exposureControl.wantAe || !exposureControl.wantWb)exposureControl.choose(true)
                    stable()
                }else start()
            },delay)
            return
        }
        val recipe14=vision101?.quick?.recipe()?.takeIf{main&&photoIssue14()==null}
        val program14=recipe14?.program
        val standard=recipe14==null&&(!main || (proPhotoFormat==ImageCapture.OUTPUT_FORMAT_JPEG && proSeries=="Standard" &&
            proBurst==1 && proFlash==ImageCapture.FLASH_MODE_OFF))
        if(standard && (plan.triple || plan.waitFocus)) {
            proPhotosPending=true
            proSavedPhotos.clear()
            fun active()=ticket==proPhotoTicket && cameraActivityResumed && imageCapture===owner &&
                camera===cam && !isFinishing && !isDestroyed
            val delay=if(main)proTimer*1000L else 0L
            if(delay>0)toast("Photo in $proTimer seconds")
            fun ready(start:Long) {
                if(!active()) {
                    if(ticket==proPhotoTicket) proPhotosPending=false
                    return
                }
                val now=SystemClock.elapsedRealtime()
                if(plan.waitFocus && !focusLockActive && (!viewfinderControlsEnabled() || proSensor.focus==null) &&
                    photoScan.scanning(proBindAt,now) && now-start<850) {
                    proPhotoStatus="Waiting for focus and exposure"
                    statusView.text=proPhotoStatus
                    uiHandler.postDelayed({ ready(start) },50)
                    return
                }
                if(plan.triple){takeZoomBurst(owner,ticket,plan);return}
                if(!plan.waitFocus || exposureControl.tools?.manualFocus==true || detailOverrides()?.focus!=null ||
                    v255FocusPullOn || (focusLockActive && focusSuccessful==true)){
                    takeSinglePhoto { if(ticket==proPhotoTicket)proPhotosPending=false }
                    return
                }
                proPhotoStatus="Holding focus";statusView.text=proPhotoStatus
                val focusTicket=coreFocusGeneration
                photoScan.hold(cam,subjectPoint(),exposureControl,{active() && focusTicket==coreFocusGeneration}){ok,owned->
                    fun complete(){
                        if(owned && camera===cam && focusTicket==coreFocusGeneration)
                            runCatching{cam.cameraControl.cancelFocusAndMetering()}
                        if(ticket==proPhotoTicket)proPhotosPending=false
                    }
                    if(!active()){complete()}
                    else if(!ok){
                        complete()
                        proPhotoStatus="Focus missed · tap the subject to retry"
                        statusView.text=proPhotoStatus;toast(proPhotoStatus)
                    }else {
                        val evidence=if(owned)"AF scan confirmed" else "No AF target control"
                        takeSinglePhoto(evidence) {complete()}
                    }
                }
            }
            uiHandler.postDelayed({ready(SystemClock.elapsedRealtime())},delay)
            return
        }
        if (!main) { takeSinglePhoto(); return }
        if (proSeries == ZoomBurst.mode && proPhotoFormat == ImageCapture.OUTPUT_FORMAT_JPEG) {
            takeZoomBurst(owner, ticket)
            return
        }
        val s = proSensor
        val ev = irisEvState()
        val startEv = exposureControl.ev
        val step = ev?.exposureCompensationStep?.toFloat()?.takeIf { it > 0 } ?: 1f
        val hdr14=program14==2||proSeries=="Exposure bracket"
        val stack14=program14==6||proSeries=="Focus shift"
        val evSteps = if (hdr14 && ev!=null && s.mode!="Manual" && s.aeLock!=true)
            listOf(-1f,0f,1f).map { (startEv+(it/step).roundToInt()).coerceIn(ev.exposureCompensationRange.lower,ev.exposureCompensationRange.upper) }.distinct() else emptyList()
        val near = proCameraData()?.get(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE) ?: 0f
        val focusSteps = if(program14==6 && near>0)listOf(.02f,.48f,.92f).map{it*near}
            else if (stack14 && near>0) listOf(v255FocusA(),(v255FocusA()+v255FocusB())/2,v255FocusB()).distinct().map { near*it/100 } else emptyList()
        if ((hdr14 && evSteps.size<2) || (stack14 && focusSteps.size<2)) {
            toast("Choose different endpoints or return to Standard photos"); return
        }
        proSavedPhotos.clear(); proPhotoStatus="Starting photo sequence"
        val count = if (evSteps.isNotEmpty()) evSteps.size else if (focusSteps.isNotEmpty()) focusSteps.size else when(program14){1,3,5->3;else->proBurst}
        proPhotosPending = true
        val oldFocus=s.focus
        val oldEv=s.ev
        val oldTouched=proSensorTouched
        val live=freshIrisFrame()
        val scene=vision101?.scene
        val limits=proCameraData()
        val freeze=if(program14==4&&live!=null&&scene!=null&&v244ManualSensorSupported()&&
            s.mode in listOf(null,"Program auto")&&s.aeLock!=true&&!exposureControl.protected53)
            Still14.freeze(live.exposure?:0L,live.iso?:0,scene.light,scene.movement,
                limits?.get(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE)?.upper?:0)?.takeIf{
                limits?.get(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE)?.contains(it.first)==true}
            else null
        val oldMode=s.mode;val oldNs=s.timeNs;val oldAngle=s.angle;val oldIso=s.iso
        bracket14=program14==2
        if (evSteps.isNotEmpty() || focusSteps.isNotEmpty()||freeze!=null) proRestoreSeries = {
            bracket14=false
            if(freeze!=null){s.mode=oldMode;s.timeNs=oldNs;s.angle=oldAngle;s.iso=oldIso}
            s.focus=oldFocus; s.ev=oldEv; proSensorTouched=oldTouched
            if (camera===cam && cameraActivityResumed) {
                v244ApplyCamera2Controls()
                if (evSteps.isNotEmpty()) applyExposure(startEv)
            }
        }
        fun finish() {
            if (ticket!=proPhotoTicket) return
            proPhotosPending=false
            proRestoreSeries?.invoke(); proRestoreSeries=null
        }
        val feed14=if(recipe14!=null)IslandFeed.forHost(this) else null
        val token14=feed14?.photoStart()?:0
        fun active() = ticket==proPhotoTicket && !isFinishing && cameraActivityResumed && imageCapture===owner
        fun next(index: Int) {
            if (!active()) { proPhotoStatus="Photo session changed"; finish(); return }
            val targetEv=evSteps.getOrNull(index-1)
            val targetFocus=focusSteps.getOrNull(index-1)
            val start=SystemClock.elapsedRealtime()
            if(recipe14!=null)feed14?.photoStep(token14,Still14.looks[recipe14.style]+"  ·  $index/$count",index,count)
            if (targetEv!=null || targetFocus!=null||freeze!=null) {
                if(freeze!=null){s.mode="Manual";s.angle=null;s.timeNs=freeze.first;s.iso=freeze.second}
                s.ev=targetEv ?: oldEv; s.focus=targetFocus ?: oldFocus
                proSensorTouched=true
                v244ApplyCamera2Controls()
            }
            fun captureWhenReady() {
                if (!active()) { proPhotoStatus="Photo session changed"; finish(); return }
                val frame=freshIrisFrame()
                val focus=interviewLensDistance
                val received=frame!=null && frame.received>start
                val evReady=targetEv==null || (received && frame?.evIndex==targetEv && frame?.aeState!=android.hardware.camera2.CaptureResult.CONTROL_AE_STATE_SEARCHING)
                val focusReady=targetFocus==null || (received && focus!=null && kotlin.math.abs(focus-targetFocus)<maxOf(.03f,near*.02f))
                val timed=freeze==null||received&&frame?.exposure?.let{it<=freeze.first*1.1}==true
                if(!timed&&SystemClock.elapsedRealtime()-start<450){uiHandler.postDelayed({captureWhenReady()},50);return}
                if (!evReady || !focusReady) {
                    if (SystemClock.elapsedRealtime()-start<2200) uiHandler.postDelayed({ captureWhenReady() },65)
                    else { toast("Camera did not confirm the next step. Saved photos are in Gallery."); finish() }
                    return
                }
                proPhotoStatus="Capturing $index of $count"
                takeSinglePhoto { saved ->
                    if (ticket!=proPhotoTicket) return@takeSinglePhoto
                    if (saved && index == count && evSteps.size == 3) {
                        val jpeg = proSavedPhotos.filter { contentResolver.getType(it) == "image/jpeg" }
                        if (jpeg.size == 3) lastSavedBracket = jpeg
                    }
                    if (saved && index==count && count==3 && engineBurstNumber!=0) {
                        val task=engineBurstNumber
                        engineBurstNumber=0
                        val frames=proSavedPhotos.toList()
                        uiHandler.post {
                            window.decorView.findViewWithTag<LiveIsland>("is17_layer")?.engine?.sequenceDone(task,frames)
                            engineSequence(0)
                        }
                    }
                    if(saved && index==count && recipe14!=null){
                        vision101?.photos?.process(proSavedPhotos.toList(),recipe14)
                    }
                    if (!saved || index==count) finish()
                    else uiHandler.postDelayed({ next(index+1) },proIntervalMs.toLong())
                }
            }
            captureWhenReady()
        }
        if (proTimer > 0) toast("Photo in $proTimer seconds")
        uiHandler.postDelayed({ next(1) }, proTimer*1000L)
    }

    private fun takeZoomBurst(owner: ImageCapture, ticket: Long, plan:PhotoPlan?=null) {
        val mode=stillPage()
        val name=DevelopUgandaFivemods12Identity.forPage(mode).code+"_DEVELOP_UGANDA_"+newReportId()+"_"+System.currentTimeMillis()
        val label=plan?.name ?: "Zoom burst"
        val directory = File(cacheDir,"zoom-burst-" + java.util.UUID.randomUUID())
        if (!directory.mkdirs()) { proPhotosPending=false;toast("Cannot prepare photo storage"); return }
        val frames = mutableListOf<File>()
        val lensRequests = mutableMapOf<File,CaptureLens.Shot>()
        val context = applicationContext
        val startLens = freshIrisFrame()?.physicalId
        val startZoom = camera?.cameraInfo?.zoomState?.value?.zoomRatio
        fun active() = ticket == proPhotoTicket && cameraActivityResumed && imageCapture === owner && !isFinishing
        proPhotosPending = true
        zoomBurstCapturing = true
        proSavedPhotos.clear()
        fun finish(reason: String = "") {
            if (ticket==proPhotoTicket) {
                zoomBurstCapturing=false
                if (bindAfterZoomBurst) { bindAfterZoomBurst=false; uiHandler.post { bindCamera() } }
            }
            if (frames.isEmpty()) {
                directory.deleteRecursively()
                if (ticket==proPhotoTicket) { proPhotosPending=false; proPhotoStatus="No photo captured · $reason"; if (studioRefreshable()) toast(proPhotoStatus) }
                return
            }
            proPhotoStatus = if(plan==null)"Aligning zoom burst" else "Selecting sharpest frame"
            if(active())statusView.text=proPhotoStatus
            Thread({
                var summary=""
                val result = try { runCatching {
                    if(plan==null)ZoomBurst.save(context,frames,lensRequests) else {
                        val pick=ZoomBurst.saveDetail(context,frames,lensRequests,name,plan.stack,plan.recipe)
                        summary="Kept frame "+pick.selected+" of "+frames.size+
                            (if(pick.saved.combined!=null)" · "+pick.saved.used+" frames blended" else if(plan.stack)" · original only" else "")
                        PhotoLab.remember(context,mode,pick.saved.original,pick.saved.combined,summary)
                        pick.saved
                    }
                } } finally { directory.deleteRecursively() }
                runOnUiThread {
                    if (ticket != proPhotoTicket || isDestroyed) return@runOnUiThread
                    proPhotosPending = false
                    result.onSuccess { pair ->
                        proSavedPhotos.add(pair.original); pair.combined?.let(proSavedPhotos::add)
                        rememberOriginal(pair.original,false)
                        proPhotoStatus = if(plan!=null)summary else if (pair.combined==null) "Original saved · no reliable match" else "Original + ${pair.used}-frame combined photo saved"
                    }.onFailure { proPhotoStatus="Could not save $label: ${it.message}"; android.util.Log.e("DU_MAIN_PHOTO",proPhotoStatus,it) }
                    statusView.text = proPhotoStatus; toast(proPhotoStatus)
                }
            }, "Zoom-burst-save").start()
        }
        fun capture() {
            val physical=freshIrisFrame()?.physicalId
            if (!active() || (startLens!=null && physical!=null && physical!=startLens) ||
                camera?.cameraInfo?.zoomState?.value?.zoomRatio != startZoom) { finish("camera changed"); return }
            val file = File(directory,"frame-${frames.size}.jpg")
            val ticketLens=captureLensRequest()
            proPhotoStatus = "$label · ${frames.size+1} of 3"
            statusView.text = proPhotoStatus
            try {
                owner.takePicture(ImageCapture.OutputFileOptions.Builder(file).build(),ContextCompat.getMainExecutor(this),
                    object : ImageCapture.OnImageSavedCallback {
                        override fun onError(exception: ImageCaptureException) { finish(exception.message ?: "capture failed") }
                        override fun onImageSaved(result: ImageCapture.OutputFileResults) {
                            if (ticketLens!=null) lensRequests[file]=captureLensTracker.finish(ticketLens)
                            if (file.length()>0) frames.add(file)
                            if (!active() || frames.size>=3 || file.length()==0L) finish("empty or interrupted capture") else uiHandler.post { capture() }
                        }
                    })
            } catch (error: RuntimeException) { finish(error.message ?: "camera unavailable") }
        }
        if (plan==null && proTimer > 0) uiHandler.postDelayed({ capture() }, proTimer*1000L) else capture()
    }

    private fun takeSinglePhoto(focusCheck:String?=null,complete: (Boolean) -> Unit = {}) {
        val capture = imageCapture ?: run {
            complete(false)
            toast("Photo camera is still starting")
            return
        }

        reportId = newReportId()
        recordStartUtc =
            Instant.now().toString()

        val photoName =
            DevelopUgandaFivemods12Identity.forPage(currentCameraPage()).code +
                "_DEVELOP_UGANDA_${reportId}_${sceneModes[sceneIndex]}_${lookModes[lookIndex]}_" +
                SimpleDateFormat(
                    "yyyyMMdd_HHmmss_SSS",
                    Locale.US
                ).format(Date())

        fun output(raw: Boolean): ImageCapture.OutputFileOptions {
            val values=ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, photoName + if (raw) ".dng" else ".jpg")
                put(MediaStore.MediaColumns.MIME_TYPE, if (raw) "image/x-adobe-dng" else "image/jpeg")
                if (Build.VERSION.SDK_INT>=29) put(MediaStore.MediaColumns.RELATIVE_PATH,"Pictures/develop.uganda")
            }
            val collection=if (raw) MediaStore.Files.getContentUri("external") else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            return ImageCapture.OutputFileOptions.Builder(contentResolver,collection,values).build()
        }
        val shotLens=captureLensRequest()
        val format=if (mainControlsEnabled()) proPhotoFormat else ImageCapture.OUTPUT_FORMAT_JPEG
        var outstanding=if (format==ImageCapture.OUTPUT_FORMAT_RAW_JPEG) 2 else 1
        var failed=false
        statusView.text="CAPTURING"
        val callback=object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(
                    result:
                    ImageCapture.OutputFileResults
                ) {
                    result.savedUri?.let { uri ->
                        if (shotLens!=null) {
                            val name=runCatching { contentResolver.query(uri,arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),null,null,null)?.use {
                                if (it.moveToFirst()) it.getString(0) else null
                            } }.getOrNull()
                            if (name!=null) CaptureLens.save(this@DevelopUgandaCameraActivity,uri,name,captureLensTracker.finish(shotLens))
                        }
                        rememberOriginal(uri,false)
                        if(format==ImageCapture.OUTPUT_FORMAT_JPEG)
                            PhotoLab.remember(applicationContext,stillPage(),uri,null,"Original JPEG"+
                                (focusCheck?.let{"\nBefore shutter  ·  "+it} ?: "")+
                                (shotLens?.let {captureLensTracker.finish(it).detail}?.let {"\nAt shutter  ·  "+it} ?: ""))
                    }
                    if (mainControlsEnabled()) result.savedUri?.let { uri ->
                        proSavedPhotos.add(uri)
                        if(format==ImageCapture.OUTPUT_FORMAT_JPEG)vision101?.saved(uri,false)
                        proPhotoStatus="Saved ${proSavedPhotos.size} photo files"
                    }
                    if (failed || --outstanding>0) return
                    complete(true)
                    val checkFocus=shotLens?.let{captureLensTracker.finish(it).detail}?.startsWith("AF unconfirmed")==true
                    statusView.text = if(checkFocus)"SAVED  ·  CHECK FOCUS" else "PHOTO SAVED"
                    statusView.setTextColor(
                        DevelopUgandaFivemods8Theme.accent
                    )
                    toast(
                        if(checkFocus)"Photo saved · focus unconfirmed. Check the original at 100%." else "Photo saved • develop.uganda"
                    )

                    uiHandler.postDelayed({
                        statusView.text =
                            "PHOTO READY"
                        statusView.setTextColor(
                            DevelopUgandaFivemods8Theme.record
                        )
                    }, 1600L)
                }

                override fun onError(
                    exception:
                    ImageCaptureException
                ) {
                    if (failed) return
                    failed=true
                    proPhotoStatus="Photo error ${exception.imageCaptureError}: ${exception.message}"
                    android.util.Log.e("DU_MAIN_PHOTO",proPhotoStatus,exception)
                    complete(false)
                    statusView.text = "PHOTO ERROR"
                    statusView.setTextColor(
                        DevelopUgandaFivemods8Theme.warning
                    )
                    toast(
                        "Photo capture failed"
                    )
                }
        }
        val executor=ContextCompat.getMainExecutor(this)
        try {
            if (format==ImageCapture.OUTPUT_FORMAT_RAW_JPEG) capture.takePicture(output(true),output(false),executor,callback)
            else capture.takePicture(output(format==ImageCapture.OUTPUT_FORMAT_RAW),executor,callback)
        } catch (failure: RuntimeException) {
            failed=true
            complete(false)
            proPhotoStatus="Photo error: ${failure.message}"
            android.util.Log.e("DU_MAIN_PHOTO",proPhotoStatus,failure)
            toast("Photo format unavailable on this capture session")
        }
    }

    private fun refreshReportPillStates() {
        val values =
            listOf(
                sceneButton to
                    DevelopUgandaFivemods8Theme.accent,
                lookButton to
                    DevelopUgandaFivemods8Theme.accent,
                qualityButton to
                    DevelopUgandaFivemods8Theme.content,
                captureModeButton to
                    DevelopUgandaFivemods8Theme.accent,
                viewModeButton to
                    DevelopUgandaFivemods8Theme.accent,
                settingsButton to
                    DevelopUgandaFivemods8Theme.accent,
                guidesButton to
                    DevelopUgandaFivemods8Theme.accent,
                resetButton to
                    DevelopUgandaFivemods8Theme.accent
            )

        values.forEach {
            pair ->
            pair.first.background =
                ColorDrawable(
                    DevelopUgandaFivemods8Theme.transparent
                )

            pair.first.invalidate()
        }
    }

    private fun refreshHud() {
        resolution.tick()
        refreshV233ColorMonitor()
        applyAutoDirectorIfNeeded()
        updateReportModePreviewTuning()
        applyIndependentCameraExperienceUi()
        updateRecordCapacityRing()
        updateHorizonGuard()
        updateMotionGuard()
        updateLightAdvisor()
        updateAudioGuard()
        updateThermalGuard()
        updateShotQualityGuard()

        timecodeView.text =
            "TC ${tc()}"

        formatView.text =
            "${verifiedCameraStateText()} • SCENE ${sceneModes[sceneIndex]} • LOOK ${lookModes[lookIndex]}"

        locationView.text =
            locationOverlay()
        weatherView.text =
            weatherOverlay()
        systemView.text =
            systemOverlay()

        val chromeProfile = DevelopUgandaModeProfiles.forPage(currentCameraPage())
        val f12Status = DevelopUgandaBroadcastStatus(
                format = chromeProfile.takeIf { it.hasProfileData }?.let { profile ->
                    listOfNotNull(
                        profile.qualityName,
                        if (isTikTokCam()) "${requestedVideoFps()} FPS TARGET" else profile.frameRate?.let { "${it}FPS" },
                    ).joinToString(" • ")
                },
                // CameraX does not expose the negotiated encoder MIME here.
                // Unknown stays visible instead of echoing a requested codec.
                codec = null,
                timecode = tc(),
                battery = batteryPct(),
                freeStorageGb = freeStorageGb(),
                audio = audioLevelOverlay(),
                recording = recording != null,
            )
        broadcastCameraChrome?.update(f12Status)
        f12CameraShell?.updateBroadcastStatus(f12Status)

        if (
            ::previewNarrationPanel.isInitialized
        ) {
            previewTagView.text =
                "${sceneTag()} • ${reportModePurposeLabel()} • ${lookModes[lookIndex]} • ${autoDirectorStateText()} • V259 PRO CAM"

            previewIdentityView.text =
                "REPORT ID $reportId • REPORTER ${reporterDisplayName()} • STORY ${storyDisplayId()}"

            previewClockView.text =
                "${
                    when {
                        recording != null -> "● REC"
                        captureModes[captureModeIndex] == "PHOTO" -> "● PHOTO"
                        else -> "STBY"
                    }
                } • TC ${tc()} • ${clock.format(Date())}"

            previewModeView.text =
                "SCENE ${sceneModes[sceneIndex]} • LOOK ${lookModes[lookIndex]} • ${qualityModes[qualityIndex]} • ${captureModes[captureModeIndex]}"

            previewPlaceView.text =
                placeName

            previewGpsView.text =
                "${coordinatePrimaryOverlay()} • ${gnssOverlay()}"

            previewNavView.text = navigationOverlay()

            previewSystemView.text =
                "${weatherOverlay()} • ${audioLevelOverlay()} • ${systemOverlay()}"

            previewHealthView.text =
                "${recordingHealthText()} • ${motionGuardLabel()} • ${estimatedRecordingTimeText()}"

            previewHealthView.setTextColor(
                recordingHealthColor()
            )
        }

        if (::sceneButton.isInitialized) {
            sceneButton.text =
                "SCENE ▾\n${sceneModes[sceneIndex]}"
        }

        if (::lookButton.isInitialized) {
            lookButton.text =
                "LOOK ▾\n${lookModes[lookIndex]}"
        }

        if (::qualityButton.isInitialized) {
            qualityButton.text =
                "FORMAT ▾\n${qualityDeckLabel()}"
        }

        if (::captureModeButton.isInitialized) {
            captureModeButton.text =
                "CAPTURE ▾\n${captureModes[captureModeIndex]}"
        }

        if (::identityButton.isInitialized) {
            identityButton.text =
                identityButtonText()
        }

        if (
            ::recordButton.isInitialized &&
            recording == null
        ) {
            recordButton.text =
                if (
                    captureModes[
                        captureModeIndex
                    ] == "PHOTO"
                ) {
                    "● PHOTO"
                } else {
                    "● RECORD"
                }
        }

        if (::lensButton.isInitialized) {
            lensButton.text =
                "LENS ▾\n${currentLensDeckLabel()}"
        }
    }

    private fun updateRecordCapacityRing() {
        if (!::reportRecordState.isInitialized) return
        val enabled = captureModes[captureModeIndex] != "PHOTO" && DevelopUgandaParts9And10Settings.enabled(
            this,
            currentCameraPage(),
            DevelopUgandaParts9And10Settings.CAPACITY_RING,
            false,
        )
        if (!enabled) {
            reportRecordState.setCapacity(null, 1, false)
            return
        }
        val now = SystemClock.elapsedRealtime()
        if (now - capacityLastMeasuredAtMs >= 1_000L) {
            capacityLastMeasuredAtMs = now
            capacityMinutesMeasured = DevelopUgandaV276RecordingSafety.estimatedRecordMinutes(
                this,
                currentCameraPage(),
            )
        }
        reportRecordState.setCapacity(
            capacityMinutesMeasured,
            DevelopUgandaV276RecordingSafety.plannedTakeMinutes(this),
            true,
        )
    }

    internal fun v253QualityLabel(): String = qualityDeckLabel()

    internal fun v253SetQuality(label: String): String {
        v271RememberSettingChange("QUALITY ${v253QualityLabel()}")
        if (recording != null) {
            toast("Stop recording before changing format")
            return qualityDeckLabel()
        }
        val index = qualityModes.indexOf(label)
        if (index >= 0) {
            qualityIndex = index
            refreshHud()
            bindCamera()
        }
        return qualityDeckLabel()
    }

    internal fun v253SceneLabel(): String = sceneModes.getOrNull(sceneIndex) ?: "CINEMA"

    internal fun v253SetScene(label: String): String {
        if (recording != null) {
            toast("Stop recording before changing scene")
            return v253SceneLabel()
        }
        val index = sceneModes.indexOf(label)
        if (index >= 0) {
            sceneIndex = index
            applyScenePreset()
            refreshHud()
        }
        return v253SceneLabel()
    }

    internal fun v253LookLabel(): String = lookModes.getOrNull(lookIndex) ?: "CLEAN"

    internal fun v253SetLook(label: String): String {
        val index = lookModes.indexOf(label)
        if (index >= 0) {
            lookIndex = index
            refreshHud()
        }
        return v253LookLabel()
    }

    internal fun v253GuidesEnabled(): Boolean = previewGuidesEnabled

    internal fun v253ToggleGuides(): Boolean {
        togglePreviewGuides()
        return previewGuidesEnabled
    }

    internal fun v253LiveHealth(): String {
        val bat = batteryPct()?.let { "$it%" } ?: "--"
        val free = freeStorageGb()?.let { "${it}GB" } ?: "--"
        return "BAT $bat • FREE $free • THERM ${thermalStateLabel()} • $audioStateLabel • ${estimatedRecordingTimeText()}"
    }

    private fun v256Prefs() =
        duSharedPreferences(
            "develop_uganda_v256_tactile_clean_cam",
            Context.MODE_PRIVATE
        )

    private fun loadV256ControlPreferences() {
        val p = v256Prefs()
        v256SwitchHapticsOn = p.getBoolean("switch_haptics", true)
        v256SwitchMotionOn = p.getBoolean("switch_motion", true)
        v256TimecodeModeState = when (p.getString("timecode_mode", "REC RUN")?.uppercase(Locale.US)) {
            "FREE RUN" -> "FREE RUN"
            "TIME OF DAY" -> "TIME OF DAY"
            else -> "REC RUN"
        }
        v256FreeRunAnchorRealtime = SystemClock.elapsedRealtime()
    }

    internal fun v256SwitchHapticsEnabled(): Boolean = v256SwitchHapticsOn

    internal fun v256ToggleSwitchHaptics(): String {
        v256SwitchHapticsOn = !v256SwitchHapticsOn
        v256Prefs().edit().putBoolean("switch_haptics", v256SwitchHapticsOn).apply()
        val message = if (v256SwitchHapticsOn) "TACTILE SWITCH HAPTICS ON" else "TACTILE SWITCH HAPTICS OFF"
        toast(message)
        return message
    }

    internal fun v256SwitchMotionEnabled(): Boolean = v256SwitchMotionOn

    internal fun v256ToggleSwitchMotion(): String {
        v256SwitchMotionOn = !v256SwitchMotionOn
        v256Prefs().edit().putBoolean("switch_motion", v256SwitchMotionOn).apply()
        val message = if (v256SwitchMotionOn) "TACTILE SWITCH MOTION ON" else "TACTILE SWITCH MOTION OFF"
        toast(message)
        return message
    }

    internal fun v256TimecodeMode(): String = v256TimecodeModeState

    internal fun v256SetTimecodeMode(value: String): String {
        v256TimecodeModeState = when (value.trim().uppercase(Locale.US)) {
            "FREE RUN" -> "FREE RUN"
            "TIME OF DAY" -> "TIME OF DAY"
            else -> "REC RUN"
        }
        if (v256TimecodeModeState == "FREE RUN") {
            v256FreeRunAnchorRealtime = SystemClock.elapsedRealtime()
        }
        v256Prefs().edit().putString("timecode_mode", v256TimecodeModeState).apply()
        val message = "TIMECODE • $v256TimecodeModeState"
        toast(message)
        refreshHud()
        return v256TimecodeModeState
    }

    internal fun v256ResetFreeRun(): String {
        v256FreeRunAnchorRealtime = SystemClock.elapsedRealtime()
        val message = "FREE RUN TIMECODE RESET • 00:00:00"
        toast(message)
        refreshHud()
        return message
    }

    internal fun v256ControlStatus(): String =
        "SWITCH ${if (v256SwitchMotionOn) "MOTION" else "SNAP"} • HAPTIC ${if (v256SwitchHapticsOn) "ON" else "OFF"} • TC $v256TimecodeModeState • CLEAN DECK"

    private fun v257Prefs() =
        duSharedPreferences(
            "develop_uganda_v257_record_core_motion",
            Context.MODE_PRIVATE
        )

    private fun loadV257RecordCorePreferences() {
        val p = v257Prefs()
        v257BitrateModeState = when (p.getString("bitrate_mode", "STANDARD")?.uppercase(Locale.US)) {
            "SAFE" -> "SAFE"
            "HIGH" -> "HIGH"
            "MAX" -> "MAX"
            else -> "STANDARD"
        }
        v257RecordingWatchdogOn = p.getBoolean("record_watchdog", true)
        v257ClipSafeFeedbackOn = p.getBoolean("clip_safe_feedback", true)
        v257HomeMotionOn = p.getBoolean("home_motion", true)
        v257HomeMotionStyleState = when (p.getString("home_motion_style", "SUBTLE")?.uppercase(Locale.US)) {
            "NORMAL" -> "NORMAL"
            "REDUCED" -> "REDUCED"
            else -> "SUBTLE"
        }
        v257ReadyPulseOn = p.getBoolean("record_ready_pulse", false)
    }

    internal fun v257BitrateMode(): String = v257BitrateModeState

    internal fun v257BitrateTargetMbps(): Int = coreDisplayedBitrate() / 1_000_000

    internal fun v257SetBitrateMode(value: String): String {
        if (recording != null) {
            val message = "STOP RECORDING BEFORE CHANGING BITRATE"
            toast(message)
            return v257BitrateModeState
        }
        v257BitrateModeState = when (value.trim().uppercase(Locale.US)) {
            "SAFE" -> "SAFE"
            "HIGH" -> "HIGH"
            "MAX" -> "MAX"
            else -> "STANDARD"
        }
        v257Prefs().edit().putString("bitrate_mode", v257BitrateModeState).apply()
        bindCamera()
        refreshHud()
        val message = "RECORD BITRATE • $v257BitrateModeState • ${coreDisplayedBitrate() / 1_000_000}Mbps DEVICE TARGET"
        toast(message)
        return v257BitrateModeState
    }

    private fun v257ApplyBitrate(base: Int): Int {
        val multiplier = when (v257BitrateModeState) {
            "SAFE" -> 0.75
            "HIGH" -> 1.15
            "MAX" -> 1.30
            else -> 1.0
        }
        return (base * multiplier).roundToInt().coerceAtLeast(8_000_000)
    }

    internal fun v257RecordingWatchdogEnabled(): Boolean = v257RecordingWatchdogOn

    internal fun v257ToggleRecordingWatchdog(): String {
        v257RecordingWatchdogOn = !v257RecordingWatchdogOn
        v257Prefs().edit().putBoolean("record_watchdog", v257RecordingWatchdogOn).apply()
        uiHandler.removeCallbacks(v257RecordingWatchdogRunnable)
        if (v257RecordingWatchdogOn && recording != null) {
            v257LastWatchdogNotice = ""
            uiHandler.post(v257RecordingWatchdogRunnable)
        }
        val message = if (v257RecordingWatchdogOn) "RECORD WATCHDOG ON" else "RECORD WATCHDOG OFF"
        toast(message)
        return message
    }

    internal fun v257ClipSafeFeedbackEnabled(): Boolean = v257ClipSafeFeedbackOn

    internal fun v257ToggleClipSafeFeedback(): String {
        v257ClipSafeFeedbackOn = !v257ClipSafeFeedbackOn
        v257Prefs().edit().putBoolean("clip_safe_feedback", v257ClipSafeFeedbackOn).apply()
        val message = if (v257ClipSafeFeedbackOn) "CLIP SAFE FEEDBACK ON" else "CLIP SAFE FEEDBACK OFF"
        toast(message)
        return message
    }

    internal fun v257HomeMotionEnabled(): Boolean = v257HomeMotionOn

    internal fun v257ToggleHomeMotion(): String {
        v257HomeMotionOn = !v257HomeMotionOn
        v257Prefs().edit().putBoolean("home_motion", v257HomeMotionOn).apply()
        v257UpdateHomeMotionLoop()
        val message = if (v257HomeMotionOn) "HOME MOTION UI ON" else "HOME MOTION UI OFF"
        toast(message)
        return message
    }

    internal fun v257HomeMotionStyle(): String = v257HomeMotionStyleState

    internal fun v257SetHomeMotionStyle(value: String): String {
        v257HomeMotionStyleState = when (value.trim().uppercase(Locale.US)) {
            "NORMAL" -> "NORMAL"
            "REDUCED" -> "REDUCED"
            else -> "SUBTLE"
        }
        v257Prefs().edit().putString("home_motion_style", v257HomeMotionStyleState).apply()
        v257UpdateHomeMotionLoop()
        toast("HOME MOTION • $v257HomeMotionStyleState")
        return v257HomeMotionStyleState
    }

    internal fun v257ReadyPulseEnabled(): Boolean = v257ReadyPulseOn

    internal fun v257ToggleReadyPulse(): String {
        v257ReadyPulseOn = !v257ReadyPulseOn
        v257Prefs().edit().putBoolean("record_ready_pulse", v257ReadyPulseOn).apply()
        v257UpdateHomeMotionLoop()
        val message = if (v257ReadyPulseOn) "RECORD READY PULSE ON" else "RECORD READY PULSE OFF"
        toast(message)
        return message
    }

    private fun v257UpdateHomeMotionLoop() {
        uiHandler.removeCallbacks(v257HomeMotionRunnable)
        if (::recordButton.isInitialized) {
            recordButton.animate().cancel()
            recordButton.scaleX = 1f
            recordButton.scaleY = 1f
            recordButton.alpha = 1f
        }
        if (v257HomeMotionOn && v257ReadyPulseOn && recording == null && ::recordButton.isInitialized) {
            v257ReadyPulsePhase = false
            uiHandler.postDelayed(v257HomeMotionRunnable, 240L)
        }
    }

    private fun v257AnimateDeckPress(view: View?, down: Boolean) {
        val target = view ?: return
        if (!v257HomeMotionOn) return
        val pressedScale = when (v257HomeMotionStyleState) {
            "NORMAL" -> 0.955f
            "REDUCED" -> 0.985f
            else -> 0.972f
        }
        target.animate().cancel()
        target.animate()
            .scaleX(if (down) pressedScale else 1f)
            .scaleY(if (down) pressedScale else 1f)
            .setDuration(if (down) 85L else 135L)
            .start()
    }

    private fun v257AnimateState(view: View?) {
        val target = view ?: return
        if (!v257HomeMotionOn) return
        target.animate().cancel()
        target.scaleX = 0.94f
        target.scaleY = 0.94f
        target.alpha = 0.72f
        target.animate()
            .scaleX(1f)
            .scaleY(1f)
            .alpha(1f)
            .setDuration(180L)
            .start()
    }

    internal fun v257RecordingCoreStatus(): String {
        val rec = if (recording != null) "REC" else "READY"
        val free = freeStorageGb()?.let { "${it}GB" } ?: "--"
        return "$rec • $coreDeliveredProfileLabel • ${coreDisplayedBitrate() / 1_000_000}Mbps $v257BitrateModeState • $activeVideoFpsLabel • $activeVideoDynamicRangeLabel • FREE $free • TC $v256TimecodeModeState${if (v259ConfidenceMeterOn) " • SMART ${v259RecordingConfidenceScore()}%" else ""}"
    }

    internal fun v257DeviceRecordingCaps(): String {
        val cam = camera ?: return "DEVICE CAPS • CAMERA NOT READY"
        return try {
            val caps = Recorder.getVideoCapabilities(cam.cameraInfo)
            val sdr = caps.getSupportedQualities(DynamicRange.SDR)
            val qualities = mutableListOf<String>()
            if (sdr.contains(Quality.UHD)) qualities.add("4K")
            if (sdr.contains(Quality.FHD)) qualities.add("1080")
            if (sdr.contains(Quality.HD)) qualities.add("720")
            val hdr = if (caps.supportedDynamicRanges.contains(DynamicRange.HLG_10_BIT)) "HLG10" else "SDR"
            "VIDEO ${qualities.joinToString("/").ifBlank { "DEVICE" }} • HDR $hdr • ACTIVE $coreDeliveredProfileLabel • CODEC DEVICE AUTO • ${coreDisplayedBitrate() / 1_000_000}Mbps"
        } catch (_: Exception) {
            "DEVICE CAPS • QUERY UNAVAILABLE"
        }
    }

    /**
     * V287 professional operating model.
     *
     * The UI borrows proven operating ideas from current hybrid cameras, but
     * every line below comes from the active Android camera.  Missing Camera2
     * capabilities stay UNKNOWN/UNAVAILABLE instead of inheriting a desktop
     * camera specification.
     */
    internal fun v287CameraCapabilitySummary(): String {
        val cam = camera ?: return "PHONE CAMERA • NOT READY • NO CAPABILITY CLAIM\nPRE-RECORD UNAVAILABLE: CAMERAX EXPOSES NO BUFFER API"
        return try {
            val info = Camera2CameraInfo.from(cam.cameraInfo)
            val level = when (
                info.getCameraCharacteristic(CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL)
            ) {
                CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_3 -> "LEVEL 3"
                CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_FULL -> "FULL"
                CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_LIMITED -> "LIMITED"
                CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_EXTERNAL -> "EXTERNAL"
                CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_LEGACY -> "LEGACY"
                else -> "UNKNOWN"
            }
            val capabilities = info.getCameraCharacteristic(
                CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES
            ) ?: intArrayOf()
            val afModes = info.getCameraCharacteristic(
                CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES
            ) ?: intArrayOf()
            val videoStabilization = info.getCameraCharacteristic(
                CameraCharacteristics.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES
            ) ?: intArrayOf()
            val opticalStabilization = info.getCameraCharacteristic(
                CameraCharacteristics.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION
            ) ?: intArrayOf()
            val manualSensor = capabilities.contains(
                CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR
            )
            val continuousAf = afModes.contains(CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_VIDEO) ||
                afModes.contains(CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
            val minimumFocusDistance = info.getCameraCharacteristic(
                CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE
            ) ?: 0f
            val stabilization =
                videoStabilization.any { it != CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_OFF } ||
                    opticalStabilization.any { it != CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE_OFF }

            "PHONE CAMERA2 $level • MANUAL SENSOR ${yesNo(manualSensor)} • CONT AF ${yesNo(continuousAf)} • " +
                "MANUAL FOCUS ${yesNo(minimumFocusDistance > 0f)} • STABILIZATION ${yesNo(stabilization)}\n" +
                "${v257DeviceRecordingCaps()}\n" +
                "SUBJECT RECOGNITION • HUMAN FACE ONLY • PRE-RECORD UNAVAILABLE: CAMERAX EXPOSES NO BUFFER API"
        } catch (_: Exception) {
            "PHONE CAMERA • CAPABILITY QUERY UNAVAILABLE • NO SONY/CANON HARDWARE CLAIM\n" +
                "PRE-RECORD UNAVAILABLE: CAMERAX EXPOSES NO BUFFER API"
        }
    }

    private fun yesNo(value: Boolean): String = if (value) "SUPPORTED" else "UNAVAILABLE"

    private fun objectTrackingActive() =
        v255SubjectTracking == "TAP OBJECT" || v255SubjectTracking == "AUTO OBJECT" ||
            DevelopUgandaTypedDetector.isTypedMode(v255SubjectTracking)

    internal fun v287FocusModeLabel(): String = when {
        focusLockActive -> "AF LOCK"
        v255SubjectTracking == "PRIMARY FACE" -> "FACE TRACK"
        v255SubjectTracking == "TAP FACE" -> "TOUCH TRACK"
        objectTrackingActive() -> v255SubjectTracking
        else -> "CONTINUOUS"
    }

    internal fun v287SetFocusMode(value: String): String {
        val mode = value.trim().uppercase(Locale.US)
        if (mode != "AF LOCK") releaseFocusLockForTap()
        return when (mode) {
            "PRIMARY FACE", "FACE TRACK" -> v255SetSubjectTrackingMode("PRIMARY FACE")
            "TAP FACE", "TOUCH TRACK" -> v255SetSubjectTrackingMode("TAP FACE")
            "TAP OBJECT", "AUTO OBJECT", "PERSON", "VEHICLE", "ACTION", "ANIMAL", "BIRD", "AIRCRAFT", "AUTO TYPE", "CONSTRUCTION", ParticipantRoster.MODE, ObjectReferenceMemory.MODE -> v255SetSubjectTrackingMode(mode)
            "AF LOCK" -> {
                v255SetSubjectTrackingMode("OFF")
                if (!::previewView.isInitialized || previewView.width <= 0 || previewView.height <= 0) {
                    "AF LOCK UNAVAILABLE • PREVIEW NOT READY"
                } else {
                    togglePersistentFocusLock(previewView.width / 2f, previewView.height / 2f)
                    if (focusLockActive) "AF + METER LOCK" else "AF LOCK REQUESTED • CHECK SUBJECT"
                }
            }
            else -> {
                v255SetSubjectTrackingMode("OFF")
                v255RestoreAutoFocus()
                "CONTINUOUS VIDEO AF • DEVICE SUPPORTED MODE"
            }
        }
    }

    internal fun v287AssistModeLabel(): String = when (shotAssistModeIndex) {
        DevelopUgandaShotAssistView.MODE_PEAK -> "PEAK"
        DevelopUgandaShotAssistView.MODE_ZEBRA -> "ZEBRA"
        DevelopUgandaShotAssistView.MODE_BOTH -> "PEAK + ZEBRA"
        else -> "OFF"
    }

    internal fun v287SetAssistMode(value: String): String {
        shotAssistModeIndex = when (value.trim().uppercase(Locale.US)) {
            "PEAK" -> DevelopUgandaShotAssistView.MODE_PEAK
            "ZEBRA" -> DevelopUgandaShotAssistView.MODE_ZEBRA
            "PEAK + ZEBRA", "BOTH" -> DevelopUgandaShotAssistView.MODE_BOTH
            else -> DevelopUgandaShotAssistView.MODE_OFF
        }
        v251ProAssistEnabled = shotAssistModeIndex != DevelopUgandaShotAssistView.MODE_OFF
        if (::shotAssistView.isInitialized) shotAssistView.setAssistMode(shotAssistModeIndex)
        if (::assistButton.isInitialized) {
            assistButton.text = "ASSIST ▾\n${shotAssistModeLabels[shotAssistModeIndex]}"
            assistButton.isSelected = v251ProAssistEnabled
        }
        saveV251ProAssistPreferences()
        val result = "MONITOR ASSIST • ${v287AssistModeLabel()} • SCREEN ONLY"
        toast(result)
        return result
    }

    internal fun v287MonitorStatus(): String =
        "${v287AssistModeLabel()} • WAVEFORM ${if (v255WaveformOn) "ON" else "OFF"} • " +
            "FALSE COLOR ${if (v255FalseColorOn) "ON" else "OFF"}"

    /**
     * V287.10 keeps the permanent viewfinder sparse and moves the dense
     * mirrorless-camera information page behind the single Q control. Values
     * are read from the active CameraX/Camera2 session; unavailable values are
     * shown as such rather than copied from the reference cameras.
     */
    internal fun v288OperatorConsole(): String {
        val cam = camera
        val zoom = cam?.cameraInfo?.zoomState?.value?.zoomRatio
        val exposure = cam?.cameraInfo?.exposureState
        val ev = exposure
            ?.takeIf { it.isExposureCompensationSupported }
            ?.let { (exposureControl.fresh?.ev ?: exposureControl.ev) * it.exposureCompensationStep.toFloat() }
        val recordState = when {
            recording != null -> "ROLLING"
            ::recordButton.isInitialized && !recordButton.isEnabled -> "FINALISING"
            !cameraPreviewStreaming -> "WAITING FOR PREVIEW"
            else -> "STANDBY"
        }
        val aperture = v288AvailableApertureLabel()
        return buildString {
            append("VIDEO • ")
            append(recordState)
            if (nightPreviewModeApplied != "OFF") append(" • NIGHT VIEW ${nightPreviewModeApplied}")
            append(" • ")
            append(v253QualityLabel())
            append(" • LOOK ")
            append(v253LookLabel())
            append('\n')
            append("TV ")
            append(v254ShutterLabel())
            append(" • ")
            append(aperture)
            append(" • ")
            append(v254IsoLabel())
            append(" • WB ")
            append(v254WhiteBalanceLabel())
            append('\n')
            append("AF ")
            append(v287FocusModeLabel())
            append(" • ZOOM ")
            append(zoom?.let { String.format(Locale.US, "%.2f×", it) } ?: "UNAVAILABLE")
            append(" • EV ")
            append(ev?.let { String.format(Locale.US, "%+.1f", it) } ?: "UNAVAILABLE")
            append(" • STAB ")
            append(v254StabilizationPolicy())
        }
    }

    internal fun v288ActiveLensSummary(): String {
        val cam = camera ?: return "ACTIVE PHONE LENS • CAMERA NOT READY • NO LENS CLAIM"
        return try {
            val info = Camera2CameraInfo.from(cam.cameraInfo)
            val facing = when (
                info.getCameraCharacteristic(CameraCharacteristics.LENS_FACING)
            ) {
                CameraCharacteristics.LENS_FACING_BACK -> "BACK"
                CameraCharacteristics.LENS_FACING_FRONT -> "FRONT"
                CameraCharacteristics.LENS_FACING_EXTERNAL -> "EXTERNAL"
                else -> "UNKNOWN"
            }
            val focalLengths = info.getCameraCharacteristic(
                CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS
            ) ?: floatArrayOf()
            val apertures = info.getCameraCharacteristic(
                CameraCharacteristics.LENS_INFO_AVAILABLE_APERTURES
            ) ?: floatArrayOf()
            val sensor = info.getCameraCharacteristic(
                CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE
            )
            val minimumFocusDiopters = info.getCameraCharacteristic(
                CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE
            ) ?: 0f
            val zoom = cam.cameraInfo.zoomState.value
            val focalText = focalLengths
                .joinToString("/") { String.format(Locale.US, "%.1f", it) }
                .ifBlank { "UNAVAILABLE" }
            val apertureText = apertures
                .joinToString("/") { String.format(Locale.US, "f/%.1f", it) }
                .ifBlank { "UNAVAILABLE" }
            val sensorText = sensor?.let {
                String.format(Locale.US, "%.2f×%.2fmm", it.width, it.height)
            } ?: "UNAVAILABLE"
            val focusText = if (minimumFocusDiopters > 0f) {
                String.format(Locale.US, "%.2fm NEAR LIMIT", 1f / minimumFocusDiopters)
            } else {
                "DEVICE FIXED / UNAVAILABLE"
            }
            val zoomText = zoom?.let {
                String.format(Locale.US, "%.2f–%.2f×", it.minZoomRatio, it.maxZoomRatio)
            } ?: "UNAVAILABLE"
            "ACTIVE PHONE LENS • $facing • CAMERA2 ID ${info.cameraId}\n" +
                "FOCAL $focalText mm • APERTURE $apertureText • SENSOR $sensorText\n" +
                "ZOOM $zoomText • FOCUS $focusText"
        } catch (_: Exception) {
            "ACTIVE PHONE LENS • MEASUREMENT UNAVAILABLE • NO SONY/CANON LENS CLAIM"
        }
    }

    private fun v288AvailableApertureLabel(): String {
        val cam = camera ?: return "F UNAVAILABLE"
        return try {
            val values = Camera2CameraInfo.from(cam.cameraInfo).getCameraCharacteristic(
                CameraCharacteristics.LENS_INFO_AVAILABLE_APERTURES
            ) ?: floatArrayOf()
            when (values.size) {
                0 -> "F UNAVAILABLE"
                1 -> String.format(Locale.US, "F%.1f", values[0])
                else -> String.format(
                    Locale.US,
                    "F%.1f–F%.1f AVAILABLE",
                    values.minOrNull() ?: values[0],
                    values.maxOrNull() ?: values[0]
                )
            }
        } catch (_: Exception) {
            "F UNAVAILABLE"
        }
    }

    internal fun v257OpenMediaManager(): String {
        return try {
            startActivity(Intent(this, DevelopUgandaStoryPackagesActivity::class.java))
            "MEDIA MANAGER OPEN"
        } catch (_: Exception) {
            val message = "MEDIA MANAGER UNAVAILABLE"
            toast(message)
            message
        }
    }

    internal fun v257MotionStatus(): String =
        "HOME ${if (v257HomeMotionOn) v257HomeMotionStyleState else "OFF"} • READY PULSE ${if (v257ReadyPulseOn) "ON" else "OFF"} • SWITCH ${if (v256SwitchMotionOn) "MOTION" else "SNAP"}"

    private fun v261Prefs() =
        duSharedPreferences(
            "develop_uganda_v261_director_monitor",
            Context.MODE_PRIVATE
        )

    private fun loadV261DirectorMonitorPreferences() {
        val p = v261Prefs()
        v261RgbParadeOn = p.getBoolean("rgb_parade", false)
        // Part 10F deliberately excludes a phone vectorscope. Clear any
        // legacy saved request and keep the old drawing path unreachable.
        v261VectorscopeOn = false
        if (p.contains("vectorscope")) p.edit().putBoolean("vectorscope", false).apply()
        v261SkinToneReferenceOn = p.getBoolean("skin_tone_reference", true)
        v261HighlightShadowAssistOn = p.getBoolean("highlight_shadow_assist", true)
        v261FrameGuidesOn = p.getBoolean("frame_guides", false)
        v261FrameGuideAspectState = when (p.getString("frame_guide_aspect", "2.39:1")) {
            "1.85:1" -> "1.85:1"
            "16:9" -> "16:9"
            "9:16" -> "9:16"
            "4:5" -> "4:5"
            else -> "2.39:1"
        }
        v261DirectorHudModeState = when (p.getString("director_hud", "STANDARD")?.uppercase(Locale.US)) {
            "MINIMAL" -> "MINIMAL"
            "FULL" -> "FULL"
            else -> "STANDARD"
        }
        v261AnamorphicRatioState = when (p.getString("anamorphic", "OFF")?.uppercase(Locale.US)) {
            "1.33X" -> "1.33X"
            "1.55X" -> "1.55X"
            "1.8X" -> "1.8X"
            "2.0X" -> "2.0X"
            else -> "OFF"
        }
    }

    private fun v261SyncDirectorMonitor() {
        v255SyncMonitorViews()
        v261ApplyAnamorphicPreview()
    }

    internal fun v261RgbParadeEnabled(): Boolean = v261RgbParadeOn

    internal fun v261ToggleRgbParade(): String {
        v261RgbParadeOn = !v261RgbParadeOn
        v261Prefs().edit().putBoolean("rgb_parade", v261RgbParadeOn).apply()
        v261SyncDirectorMonitor()
        val message = if (v261RgbParadeOn) "RGB PARADE ON • SCREEN ONLY" else "RGB PARADE OFF"
        toast(message)
        return message
    }

    internal fun v261VectorscopeEnabled(): Boolean = mainControlsEnabled() && proExtraScope=="Vectorscope"

    internal fun v261ToggleVectorscope(): String {
        v261VectorscopeOn = false
        v261Prefs().edit().putBoolean("vectorscope", false).apply()
        v261SyncDirectorMonitor()
        val message = if (mainControlsEnabled()) {
            proExtraScope=if (proExtraScope=="Vectorscope") "Off" else "Vectorscope"
            v255MonitorView.extraScope=proExtraScope
            v255SyncMonitorViews()
            "Preview scope · $proExtraScope"
        } else "Vectorscope is available in Main Camera"
        toast(message)
        return message
    }

    internal fun v261SkinToneReferenceEnabled(): Boolean = v261SkinToneReferenceOn

    internal fun v261ToggleSkinToneReference(): String {
        v261SkinToneReferenceOn = !v261SkinToneReferenceOn
        v261Prefs().edit().putBoolean("skin_tone_reference", v261SkinToneReferenceOn).apply()
        v261SyncDirectorMonitor()
        val message = if (v261SkinToneReferenceOn) "SKIN TONE REFERENCE ON" else "SKIN TONE REFERENCE OFF"
        toast(message)
        return message
    }

    internal fun v261HighlightShadowAssistEnabled(): Boolean = v261HighlightShadowAssistOn

    internal fun v261ToggleHighlightShadowAssist(): String {
        v261HighlightShadowAssistOn = !v261HighlightShadowAssistOn
        v261Prefs().edit().putBoolean("highlight_shadow_assist", v261HighlightShadowAssistOn).apply()
        v261SyncDirectorMonitor()
        val message = if (v261HighlightShadowAssistOn) "HIGHLIGHT + SHADOW ASSIST ON" else "HIGHLIGHT + SHADOW ASSIST OFF"
        toast(message)
        return message
    }

    internal fun v261FrameGuidesEnabled(): Boolean = v261FrameGuidesOn

    internal fun v261ToggleFrameGuides(): String {
        v261FrameGuidesOn = !v261FrameGuidesOn
        v261Prefs().edit().putBoolean("frame_guides", v261FrameGuidesOn).apply()
        v261SyncDirectorMonitor()
        val message = if (v261FrameGuidesOn) "DIRECTOR FRAME GUIDES ON • ${v261FrameGuideAspectState}" else "DIRECTOR FRAME GUIDES OFF"
        toast(message)
        return message
    }

    internal fun v261FrameGuideAspect(): String = v261FrameGuideAspectState

    internal fun v261SetFrameGuideAspect(value: String): String {
        v261FrameGuideAspectState = when (value.trim().uppercase(Locale.US)) {
            "1.85:1" -> "1.85:1"
            "16:9" -> "16:9"
            "9:16" -> "9:16"
            "4:5" -> "4:5"
            else -> "2.39:1"
        }
        v261Prefs().edit().putString("frame_guide_aspect", v261FrameGuideAspectState).apply()
        v261FrameGuidesOn = false
        v261Prefs().edit().putBoolean("frame_guides", false).apply()
        v261SyncDirectorMonitor()
        toast("FRAME GUIDE • $v261FrameGuideAspectState")
        return v261FrameGuideAspectState
    }

    internal fun v261DirectorHudMode(): String = v261DirectorHudModeState

    internal fun v261SetDirectorHudMode(value: String): String {
        v261DirectorHudModeState = when (value.trim().uppercase(Locale.US)) {
            "MINIMAL" -> "MINIMAL"
            "FULL" -> "FULL"
            else -> "STANDARD"
        }
        v261Prefs().edit().putString("director_hud", v261DirectorHudModeState).apply()
        v261SyncDirectorMonitor()
        toast("DIRECTOR HUD • $v261DirectorHudModeState")
        return v261DirectorHudModeState
    }

    internal fun v261AnamorphicRatio(): String = v261AnamorphicRatioState

    internal fun v261SetAnamorphicRatio(value: String): String {
        v261AnamorphicRatioState = when (value.trim().uppercase(Locale.US).replace("×", "X")) {
            "1.33X" -> "1.33X"
            "1.55X" -> "1.55X"
            "1.8X" -> "1.8X"
            "2.0X" -> "2.0X"
            else -> "OFF"
        }
        v261Prefs().edit().putString("anamorphic", v261AnamorphicRatioState).apply()
        v261ApplyAnamorphicPreview()
        val message = if (v261AnamorphicRatioState == "OFF") {
            "ANAMORPHIC DESQUEEZE OFF"
        } else {
            "ANAMORPHIC ${v261AnamorphicRatioState} • PREVIEW ONLY"
        }
        toast(message)
        return v261AnamorphicRatioState
    }

    private fun v261ApplyAnamorphicPreview() {
        if (!::previewView.isInitialized) return
        val scale = when (v261AnamorphicRatioState) {
            "1.33X" -> 1.33f
            "1.55X" -> 1.55f
            "1.8X" -> 1.80f
            "2.0X" -> 2.00f
            else -> 1.00f
        }
        val applyTransform = {
            previewView.animate().cancel()
            previewView.pivotX = previewView.width.toFloat() / 2f
            previewView.pivotY = previewView.height.toFloat() / 2f
            previewView.scaleX = scale
            previewView.scaleY = 1f
        }
        if (previewView.width > 0 && previewView.height > 0) {
            applyTransform()
        } else {
            previewView.post { applyTransform() }
        }
    }

    internal fun v261SetShutterAngle(value: String): String =
        v254SetShutter(value)

    internal fun v261DirectorMonitorStatus(): String = buildString {
        append("HUD ").append(v261DirectorHudModeState)
        append(" • RGB ").append(if (v261RgbParadeOn) "ON" else "OFF")
        append(" • VECTOR ").append(if (v261VectorscopeOn) "ON" else "OFF")
        append(" • SKIN ").append(if (v261SkinToneReferenceOn) "LINE" else "OFF")
        append(" • EXP ").append(if (v261HighlightShadowAssistOn) "ASSIST" else "OFF")
        append("\nGUIDE ").append(if (v261FrameGuidesOn) v261FrameGuideAspectState else "OFF")
        append(" • ANAMORPHIC ").append(v261AnamorphicRatioState)
        append(" • SHUTTER ").append(v254ShutterLabel())
        append(" • OUTPUT ").append(v271OutputMaster())
    }

    internal fun v261ResetDirectorMonitor(): String {
        v261Prefs().edit().clear().apply()
        loadV261DirectorMonitorPreferences()
        v261SyncDirectorMonitor()
        val message = "V261 DIRECTOR MONITOR RESET • SAFE DEFAULTS"
        toast(message)
        return message
    }

    private fun v262Prefs() =
        duSharedPreferences(
            "develop_uganda_v262_remote",
            Context.MODE_PRIVATE
        )

    private fun loadV262RemoteDirectorPreferences() {
        val p = v262Prefs()
        v262RemoteHostOn = p.getBoolean("remote_host", false)
        v262RemotePreviewOn = p.getBoolean("remote_preview", true)
        v262RemoteControlOn = p.getBoolean("remote_control", true)
        v262RecordPriorityOn = p.getBoolean("record_priority", true)
        v262AutoReconnectOn = p.getBoolean("auto_reconnect", true)
        v262DirectorMarkersOn = p.getBoolean("director_markers", true)
        v262PreviewQualityState = when (p.getString("preview_quality", "BALANCED")?.uppercase(Locale.US)) {
            "LOW" -> "LOW"
            "HIGH" -> "HIGH"
            else -> "BALANCED"
        }
        val savedPin = p.getString("pairing_pin", "2626")?.filter { it.isDigit() }?.take(4).orEmpty()
        v262PairingPinState = if (savedPin.length == 4) savedPin else "2626"
    }

    private fun v262EnsureRemoteServerState() {
        if (!v262RemoteHostOn) {
            v262RemoteServer?.stop()
            v262RemoteServer = null
            return
        }
        val current = v262RemoteServer
        if (current != null && current.isRunning()) return
        current?.stop()
        v262RemoteServer = DevelopUgandaV262RemoteServer(this).also { it.start() }
    }

    internal fun v262RemoteHostEnabled(): Boolean = v262RemoteHostOn
    internal fun v262RemotePreviewEnabled(): Boolean = v262RemotePreviewOn
    internal fun v262RemoteControlEnabled(): Boolean = v262RemoteControlOn
    internal fun v262RecordPriorityEnabled(): Boolean = v262RecordPriorityOn
    internal fun v262AutoReconnectEnabled(): Boolean = v262AutoReconnectOn
    internal fun v262DirectorMarkersEnabled(): Boolean = v262DirectorMarkersOn
    internal fun v262RemotePreviewQuality(): String = v262PreviewQualityState
    internal fun v262RemotePin(): String = v262PairingPinState

    private fun v262RequestNearbyPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.NEARBY_WIFI_DEVICES) == PackageManager.PERMISSION_GRANTED) return
        ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.NEARBY_WIFI_DEVICES), 262)
    }

    internal fun v262ToggleRemoteHost(): String {
        v262RemoteHostOn = !v262RemoteHostOn
        v262Prefs().edit().putBoolean("remote_host", v262RemoteHostOn).apply()
        if (v262RemoteHostOn) v262RequestNearbyPermissionIfNeeded()
        v262EnsureRemoteServerState()
        val message = if (v262RemoteHostOn) "REMOTE CAMERA HOST ON • ${DevelopUgandaV262Network.localIpv4()}:${DevelopUgandaV262Network.PORT}" else "REMOTE CAMERA HOST OFF"
        toast(message)
        return message
    }

    internal fun v262ToggleRemotePreview(): String {
        v262RemotePreviewOn = !v262RemotePreviewOn
        v262Prefs().edit().putBoolean("remote_preview", v262RemotePreviewOn).apply()
        val message = if (v262RemotePreviewOn) "REMOTE PREVIEW ON" else "REMOTE PREVIEW OFF • CONTROL CAN REMAIN ACTIVE"
        toast(message)
        return message
    }

    internal fun v262ToggleRemoteControl(): String {
        v262RemoteControlOn = !v262RemoteControlOn
        v262Prefs().edit().putBoolean("remote_control", v262RemoteControlOn).apply()
        val message = if (v262RemoteControlOn) "REMOTE CONTROL ON" else "REMOTE CONTROL OFF • VIEW ONLY"
        toast(message)
        return message
    }

    internal fun v262ToggleRecordPriority(): String {
        v262RecordPriorityOn = !v262RecordPriorityOn
        v262Prefs().edit().putBoolean("record_priority", v262RecordPriorityOn).apply()
        val message = if (v262RecordPriorityOn) "RECORDING PRIORITY ON • REMOTE PREVIEW THROTTLES WHILE REC" else "RECORDING PRIORITY OFF"
        toast(message)
        return message
    }

    internal fun v262ToggleAutoReconnect(): String {
        v262AutoReconnectOn = !v262AutoReconnectOn
        v262Prefs().edit().putBoolean("auto_reconnect", v262AutoReconnectOn).apply()
        val message = if (v262AutoReconnectOn) "REMOTE AUTO RECONNECT ON" else "REMOTE AUTO RECONNECT OFF"
        toast(message)
        return message
    }

    internal fun v262ToggleDirectorMarkers(): String {
        v262DirectorMarkersOn = !v262DirectorMarkersOn
        v262Prefs().edit().putBoolean("director_markers", v262DirectorMarkersOn).apply()
        val message = if (v262DirectorMarkersOn) "DIRECTOR MARKERS ON" else "DIRECTOR MARKERS OFF"
        toast(message)
        return message
    }

    internal fun v262SetRemotePreviewQuality(value: String): String {
        v262PreviewQualityState = when (value.trim().uppercase(Locale.US)) {
            "LOW" -> "LOW"
            "HIGH" -> "HIGH"
            else -> "BALANCED"
        }
        v262Prefs().edit().putString("preview_quality", v262PreviewQualityState).apply()
        toast("REMOTE PREVIEW • $v262PreviewQualityState")
        return v262PreviewQualityState
    }

    internal fun v262RegeneratePairingPin(): String {
        val pin = (1000 + java.util.Random().nextInt(9000)).toString()
        v262PairingPinState = pin
        v262Prefs().edit().putString("pairing_pin", pin).apply()
        toast("V262 PAIRING PIN • $pin")
        return pin
    }

    internal fun showDirectorPairing() {
        val ip = DevelopUgandaV262Network.localIpv4()
        val pairing = AlertDialog.Builder(this)
            .setTitle("Main Camera · LAN host")
            .setMessage("Host: ${if (v262RemoteHostEnabled()) "On" else "Off"}\nAddress: $ip\nPIN: ${v262RemotePin()}\nKeep Main Camera open. Connect a separate phone on the same Wi-Fi or hotspot.")
            .setNegativeButton("Close", null)
            .setPositiveButton(if (v262RemoteHostEnabled()) "Stop host" else "Start host") { _, _ ->
                v262ToggleRemoteHost()
                showDirectorPairing()
            }.create()
        DevelopUgandaDialogStyler.show(pairing, DevelopUgandaCameraPage.MAIN)
    }

    internal fun v262OpenRemoteDirector(): String {
        return try {
            startActivity(Intent(this, DevelopUgandaV262RemoteDirectorActivity::class.java))
            "REMOTE DIRECTOR OPEN"
        } catch (_: Exception) {
            "REMOTE DIRECTOR UNAVAILABLE"
        }
    }

    internal fun v262RemoteStatus(): String = buildString {
        append(v262RemoteServer?.statusLine() ?: if (v262RemoteHostOn) "HOST STARTING" else "HOST OFF")
        append("\nPIN ").append(v262PairingPinState)
        append(" • PREVIEW ").append(if (v262RemotePreviewOn) v262PreviewQualityState else "OFF")
        append(" • CONTROL ").append(if (v262RemoteControlOn) "ON" else "VIEW ONLY")
        append(" • REC PRIORITY ").append(if (v262RecordPriorityOn) "ON" else "OFF")
        append("\nPAIR SECOND PHONE TO ").append(DevelopUgandaV262Network.localIpv4()).append(":").append(DevelopUgandaV262Network.PORT)
    }

    internal fun v262RemoteStatusSnapshot(): String = buildString {
        append("CAMERA ").append(currentCameraPage().name)
        append("\nRECORDING • ").append(if (recording != null) "ON" else "STBY")
        append(" • TC ").append(tc())
        append("\n").append(v260ProjectStatus())
        val zoom = v242ZoomSnapshot()
        append("\nZOOM ").append(String.format(Locale.US, "%.2fx", zoom.getOrNull(2) ?: 1f))
        append(" • BAT ").append(batteryPct()?.let { "$it%" } ?: "--")
        append(" • FREE ").append(freeStorageGb()?.let { "${it}GB" } ?: "--")
        append(" • THERMAL ").append(thermalStateLabel())
        append("\nMIC ").append(audioStateLabel)
        append(" • LEVEL ").append((audioAmplitude * 100.0).roundToInt()).append("%")
        append(" • SMART ").append(v259RecordingConfidenceScore()).append("%")
        append(" • REMOTE MARKS ").append(v262RemoteMarkers.size)
        append("\nPROXY ").append(DevelopUgandaV265ProxyManager.state(this@DevelopUgandaCameraActivity))
    }

    internal fun v262RemotePreviewFrame(): ByteArray? {
        if (!v262RemotePreviewOn || !::previewView.isInitialized) return null
        val result = java.util.concurrent.atomic.AtomicReference<ByteArray?>(null)
        val latch = java.util.concurrent.CountDownLatch(1)
        runOnUiThread {
            try {
                val source = previewView.bitmap
                if (source != null && source.width > 0 && source.height > 0) {
                    val requestedSide = when (v262PreviewQualityState) {
                        "LOW" -> 480
                        "HIGH" -> 960
                        else -> 720
                    }
                    val side = if (v262RecordPriorityOn && recording != null) minOf(requestedSide, 480) else requestedSide
                    val scale = minOf(1f, side.toFloat() / maxOf(source.width, source.height).toFloat())
                    val width = (source.width * scale).roundToInt().coerceAtLeast(1)
                    val height = (source.height * scale).roundToInt().coerceAtLeast(1)
                    val scaled = if (width == source.width && height == source.height) source else android.graphics.Bitmap.createScaledBitmap(source, width, height, true)
                    val quality = when {
                        v262RecordPriorityOn && recording != null -> 42
                        v262PreviewQualityState == "LOW" -> 42
                        v262PreviewQualityState == "HIGH" -> 72
                        else -> 58
                    }
                    val stream = java.io.ByteArrayOutputStream()
                    scaled.compress(android.graphics.Bitmap.CompressFormat.JPEG, quality, stream)
                    result.set(stream.toByteArray())
                    if (scaled !== source) scaled.recycle()
                }
            } catch (_: Exception) {
                result.set(null)
            } finally {
                latch.countDown()
            }
        }
        return try {
            latch.await(1800L, TimeUnit.MILLISECONDS)
            result.get()
        } catch (_: Exception) {
            null
        }
    }

    internal fun v262RemoteCommandSync(command: String): String {
        val result = java.util.concurrent.atomic.AtomicReference("REMOTE COMMAND TIMEOUT")
        val latch = java.util.concurrent.CountDownLatch(1)
        val run = {
            try {
                result.set(v262HandleRemoteCommand(command))
            } finally {
                latch.countDown()
            }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) run() else runOnUiThread(run)
        return try {
            latch.await(2200L, TimeUnit.MILLISECONDS)
            result.get()
        } catch (_: Exception) {
            "REMOTE COMMAND ERROR"
        }
    }

    private fun v262HandleRemoteCommand(command: String): String {
        val parts = command.trim().split(Regex("\\s+"))
        if (parts.isEmpty()) return "EMPTY COMMAND"
        return when (parts[0].uppercase(Locale.US)) {
            "REC_START" -> {
                if (captureModes.getOrNull(captureModeIndex) == "PHOTO") {
                    "REMOTE RECORD REQUIRES VIDEO MODE"
                } else if (recording != null) {
                    "ALREADY RECORDING"
                } else {
                    toggleRecording()
                    "RECORD START REQUESTED"
                }
            }
            "REC_STOP" -> {
                if (recording == null) "ALREADY STOPPED" else {
                    recording?.stop()
                    "SAFE STOP REQUESTED"
                }
            }
            "FOCUS" -> {
                val nx = parts.getOrNull(1)?.toFloatOrNull()
                val ny = parts.getOrNull(2)?.toFloatOrNull()
                if (nx == null || ny == null) "FOCUS COMMAND INVALID" else v262RemoteFocus(nx, ny)
            }
            "ZOOM" -> {
                val value = parts.getOrNull(1)?.toFloatOrNull()
                if (value == null) "ZOOM COMMAND INVALID" else {
                    v242SetZoomNormalized(value.coerceIn(0f, 1f))
                    "ZOOM • ${String.format(Locale.US, "%.0f%%", value.coerceIn(0f, 1f) * 100f)}"
                }
            }
            "SET_WB" -> {
                val value = parts.drop(1).joinToString(" ").ifBlank { "AUTO" }
                v254SetWhiteBalance(value)
            }
            "SET_SHUTTER" -> {
                val value = parts.drop(1).joinToString(" ").ifBlank { "AUTO" }
                v254SetShutter(value)
            }
            "SET_ISO" -> {
                val value = parts.drop(1).joinToString(" ").ifBlank { "AUTO" }
                v254SetIso(value)
            }
            "NEXT_TAKE" -> v260NextTake()
            "NEXT_SCENE" -> v260NextScene()
            "SET_TAKE" -> {
                val value = parts.getOrNull(1)?.toIntOrNull()
                if (value == null) "TAKE COMMAND INVALID" else v260SetTakeNumber(value)
            }
            "SET_SCENE" -> {
                val value = parts.getOrNull(1)?.toIntOrNull()
                if (value == null) "SCENE COMMAND INVALID" else v260SetSceneNumber(value)
            }
            "CUE19" -> {
                val cue=parts.drop(1).joinToString(" ").trim().take(80)
                if(cue.isEmpty() || !Studio19.on(this,Cam19.MAIN,11))"DIRECTOR NOTES OFF" else {
                    StudioLive19.cue=cue
                    StudioLive19.expiry=android.os.SystemClock.elapsedRealtime()+30000
                    val feed=IslandFeed.forHost(this)
                    StudioLive19.add(this,Cam19.MAIN,if(feed.recording)feed.elapsed() else 0L,"Director • "+cue)
                    "CUE RECEIVED"
                }
            }
            "PROMPT19" -> {
                val script=window.decorView.findViewWithTag<android.widget.TextView>("studio19_script")
                if(script?.isShown==true && Studio19.on(this,Cam19.MAIN,30)){
                    script.performClick()
                    "SCRIPT TOGGLED"
                }else "OPEN SCRIPT FIRST"
            }
            "MARK" -> v262AddRemoteMarker(parts.drop(1).joinToString(" ").ifBlank { "MARK" })
            "SYNC" -> "CLOCK ${System.currentTimeMillis()} • TC ${tc()} • ${v260CameraName()}"
            else -> "UNKNOWN COMMAND"
        }
    }

    private fun v262RemoteFocus(nx: Float, ny: Float): String {
        if(exposureControl.pinned)return "RELEASE STEADY FOCUS FIRST"
        val cam = camera ?: return "CAMERA NOT READY"
        if (!::previewView.isInitialized || previewView.width <= 0 || previewView.height <= 0) return "PREVIEW NOT READY"
        return try {
            releaseFocusLockForTap()
            val x = nx.coerceIn(0f, 1f) * previewView.width.toFloat()
            val y = ny.coerceIn(0f, 1f) * previewView.height.toFloat()
            val point = previewView.meteringPointFactory.createPoint(x, y, 0.20f)
            val action = FocusMeteringAction.Builder(
                point,
                if(exposureControl.autoPreview) FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE or FocusMeteringAction.FLAG_AWB else FocusMeteringAction.FLAG_AF
            ).setAutoCancelDuration(2L, TimeUnit.SECONDS).build()
            cam.cameraControl.startFocusAndMetering(action)
            showFocusReticle(x, y, false)
            if(exposureControl.autoPreview) "REMOTE AF + AE + AWB" else "REMOTE AF"
        } catch (_: Exception) {
            "REMOTE FOCUS UNAVAILABLE"
        }
    }

    private fun v262AddRemoteMarker(labelValue: String): String {
        if (!v262DirectorMarkersOn) return "DIRECTOR MARKERS OFF"
        val label = labelValue.trim().uppercase(Locale.US).take(24).ifBlank { "MARK" }
        val marker = "$label @ ${tc()}"
        if (v262RemoteMarkers.size >= 80) v262RemoteMarkers.removeAt(0)
        v262RemoteMarkers.add(marker)
        toast("DIRECTOR MARK • $label")
        return marker
    }

    private fun v262WriteRemoteMarkerJournal(name: String) {
        if (v262RemoteMarkers.isEmpty()) return
        try {
            val base = getExternalFilesDir(null) ?: filesDir
            val dir = File(base, "v262-director-markers").apply { mkdirs() }
            File(dir, "${name.take(90)}-markers.txt").writeText(
                buildString {
                    append("develop.uganda V262 DIRECTOR MARKERS\n")
                    append(v260ProjectStatus()).append("\n")
                    v262RemoteMarkers.forEach { append(it).append("\n") }
                },
                Charsets.UTF_8
            )
        } catch (_: Exception) {
        }
    }

    private fun v263Prefs() =
        duSharedPreferences(
            "develop_uganda_v263_multicam",
            Context.MODE_PRIVATE
        )

    private fun loadV263MultiCamPreferences() {
        val p = v263Prefs()
        v263SyncRecordOn = p.getBoolean("sync_record", true)
        v263TallyOn = p.getBoolean("tally", true)
        v263AutoPreviewQualityOn = p.getBoolean("auto_preview_quality", true)
        v263SyncSlateOn = p.getBoolean("sync_slate", true)
        v263GridMotionOn = p.getBoolean("grid_motion", true)
        v263MaxCamerasState = p.getInt("max_cameras", 4).coerceIn(2, 4)
        v263DefaultGroupState = when (p.getString("default_group", "ALL")?.uppercase(Locale.US)) {
            "A+B" -> "A+B"
            "C+D" -> "C+D"
            "SELECTED" -> "SELECTED"
            else -> "ALL"
        }
    }

    internal fun v263SyncRecordEnabled(): Boolean = v263SyncRecordOn
    internal fun v263TallyEnabled(): Boolean = v263TallyOn
    internal fun v263AutoPreviewQualityEnabled(): Boolean = v263AutoPreviewQualityOn
    internal fun v263SyncSlateEnabled(): Boolean = v263SyncSlateOn
    internal fun v263GridMotionEnabled(): Boolean = v263GridMotionOn
    internal fun v263MaxCameras(): Int = v263MaxCamerasState
    internal fun v263DefaultGroup(): String = v263DefaultGroupState

    internal fun v263ToggleSyncRecord(): String {
        v263SyncRecordOn = !v263SyncRecordOn
        v263Prefs().edit().putBoolean("sync_record", v263SyncRecordOn).apply()
        val message = if (v263SyncRecordOn) "MULTI-CAM SYNC RECORD ON" else "MULTI-CAM SYNC RECORD OFF"
        toast(message)
        return message
    }

    internal fun v263ToggleTally(): String {
        v263TallyOn = !v263TallyOn
        v263Prefs().edit().putBoolean("tally", v263TallyOn).apply()
        val message = if (v263TallyOn) "DIRECTOR TALLY ON" else "DIRECTOR TALLY OFF"
        toast(message)
        return message
    }

    internal fun v263ToggleAutoPreviewQuality(): String {
        v263AutoPreviewQualityOn = !v263AutoPreviewQualityOn
        v263Prefs().edit().putBoolean("auto_preview_quality", v263AutoPreviewQualityOn).apply()
        val message = if (v263AutoPreviewQualityOn) "AUTO PREVIEW QUALITY ON" else "AUTO PREVIEW QUALITY OFF"
        toast(message)
        return message
    }

    internal fun v263ToggleSyncSlate(): String {
        v263SyncSlateOn = !v263SyncSlateOn
        v263Prefs().edit().putBoolean("sync_slate", v263SyncSlateOn).apply()
        val message = if (v263SyncSlateOn) "MASTER SLATE SYNC ON" else "MASTER SLATE SYNC OFF"
        toast(message)
        return message
    }

    internal fun v263ToggleGridMotion(): String {
        v263GridMotionOn = !v263GridMotionOn
        v263Prefs().edit().putBoolean("grid_motion", v263GridMotionOn).apply()
        val message = if (v263GridMotionOn) "MULTI-CAM GRID MOTION ON" else "MULTI-CAM GRID MOTION OFF"
        toast(message)
        return message
    }

    internal fun v263SetMaxCameras(value: Int): String {
        v263MaxCamerasState = value.coerceIn(2, 4)
        v263Prefs().edit().putInt("max_cameras", v263MaxCamerasState).apply()
        toast("DIRECTOR GRID • ${v263MaxCamerasState} CAMERAS MAX")
        return v263MaxCamerasState.toString()
    }

    internal fun v263SetDefaultGroup(value: String): String {
        v263DefaultGroupState = when (value.trim().uppercase(Locale.US)) {
            "A+B" -> "A+B"
            "C+D" -> "C+D"
            "SELECTED" -> "SELECTED"
            else -> "ALL"
        }
        v263Prefs().edit().putString("default_group", v263DefaultGroupState).apply()
        toast("MULTI-CAM GROUP • $v263DefaultGroupState")
        return v263DefaultGroupState
    }

    internal fun v263OpenMultiCamDirector(): String {
        return try {
            startActivity(Intent(this, DevelopUgandaV263MultiCamDirectorActivity::class.java))
            "MULTI-CAM DIRECTOR OPEN"
        } catch (_: Exception) {
            "MULTI-CAM DIRECTOR UNAVAILABLE"
        }
    }

    internal fun v263MultiCamStatus(): String = buildString {
        append("V263 MULTI-CAM DIRECTOR")
        append(" • MAX ").append(v263MaxCamerasState)
        append(" • GROUP ").append(v263DefaultGroupState)
        append(" • SYNC REC ").append(if (v263SyncRecordOn) "ON" else "OFF")
        append(" • SLATE ").append(if (v263SyncSlateOn) "SYNC" else "LOCAL")
        append("\nTALLY ").append(if (v263TallyOn) "ON" else "OFF")
        append(" • AUTO PREVIEW ").append(if (v263AutoPreviewQualityOn) "ON" else "OFF")
        append(" • GRID MOTION ").append(if (v263GridMotionOn) "ON" else "OFF")
        append(" • HOST ").append(if (v262RemoteHostOn) "READY" else "OFF")
    }

    private fun v264Prefs() =
        duSharedPreferences("develop_uganda_v264_live_cut", Context.MODE_PRIVATE)

    private fun loadV264LiveCutPreferences() {
        val p = v264Prefs()
        v264CutRecordingOn = p.getBoolean("cut_recording", true)
        v264ProgramTallyOn = p.getBoolean("program_tally", true)
        v264AutoClockSyncOn = p.getBoolean("auto_clock_sync", true)
        v264PushCameraSettingsOn = p.getBoolean("push_camera_settings", true)
        v264HandoffSuggestionOn = p.getBoolean("handoff_suggestion", true)
        v264NetworkDiagnosticsOn = p.getBoolean("network_diagnostics", true)
        v264DirectorMotionOn = p.getBoolean("director_motion", true)
        v264ExportFormatState = when (p.getString("export_format", "JSON")?.uppercase(Locale.US)) { "CSV" -> "CSV"; else -> "JSON" }
        v264TransportModeState = when (p.getString("transport_mode", "AUTO")?.uppercase(Locale.US)) { "WIFI" -> "WIFI"; "HOTSPOT" -> "HOTSPOT"; else -> "AUTO" }
    }

    internal fun v264CutRecordingEnabled(): Boolean = v264CutRecordingOn
    internal fun v264ProgramTallyEnabled(): Boolean = v264ProgramTallyOn
    internal fun v264AutoClockSyncEnabled(): Boolean = v264AutoClockSyncOn
    internal fun v264PushSettingsEnabled(): Boolean = v264PushCameraSettingsOn
    internal fun v264HandoffSuggestionEnabled(): Boolean = v264HandoffSuggestionOn
    internal fun v264NetworkDiagnosticsEnabled(): Boolean = v264NetworkDiagnosticsOn
    internal fun v264DirectorMotionEnabled(): Boolean = v264DirectorMotionOn
    internal fun v264ExportFormat(): String = v264ExportFormatState
    internal fun v264TransportMode(): String = v264TransportModeState

    private fun v264Toggle(key: String, current: Boolean, label: String): Pair<Boolean, String> {
        val next = !current
        v264Prefs().edit().putBoolean(key, next).apply()
        val message = "$label ${if (next) "ON" else "OFF"}"
        toast(message)
        return next to message
    }

    internal fun v264ToggleCutRecording(): String { val r = v264Toggle("cut_recording", v264CutRecordingOn, "DIRECTOR CUT RECORDING"); v264CutRecordingOn = r.first; return r.second }
    internal fun v264ToggleProgramTally(): String { val r = v264Toggle("program_tally", v264ProgramTallyOn, "PROGRAM TALLY"); v264ProgramTallyOn = r.first; return r.second }
    internal fun v264ToggleAutoClockSync(): String { val r = v264Toggle("auto_clock_sync", v264AutoClockSyncOn, "AUTO CLOCK SYNC"); v264AutoClockSyncOn = r.first; return r.second }
    internal fun v264TogglePushSettings(): String { val r = v264Toggle("push_camera_settings", v264PushCameraSettingsOn, "PUSH CAMERA SETTINGS"); v264PushCameraSettingsOn = r.first; return r.second }
    internal fun v264ToggleHandoffSuggestion(): String { val r = v264Toggle("handoff_suggestion", v264HandoffSuggestionOn, "HANDOFF SUGGESTION"); v264HandoffSuggestionOn = r.first; return r.second }
    internal fun v264ToggleNetworkDiagnostics(): String { val r = v264Toggle("network_diagnostics", v264NetworkDiagnosticsOn, "NETWORK DIAGNOSTICS"); v264NetworkDiagnosticsOn = r.first; return r.second }
    internal fun v264ToggleDirectorMotion(): String { val r = v264Toggle("director_motion", v264DirectorMotionOn, "DIRECTOR MOTION"); v264DirectorMotionOn = r.first; return r.second }

    internal fun v264SetExportFormat(value: String): String {
        v264ExportFormatState = if (value.trim().uppercase(Locale.US) == "CSV") "CSV" else "JSON"
        v264Prefs().edit().putString("export_format", v264ExportFormatState).apply()
        toast("CUT LIST EXPORT • $v264ExportFormatState")
        return v264ExportFormatState
    }

    internal fun v264SetTransportMode(value: String): String {
        v264TransportModeState = when (value.trim().uppercase(Locale.US)) { "WIFI" -> "WIFI"; "HOTSPOT" -> "HOTSPOT"; else -> "AUTO" }
        v264Prefs().edit().putString("transport_mode", v264TransportModeState).apply()
        toast("DIRECTOR TRANSPORT • $v264TransportModeState")
        return v264TransportModeState
    }

    internal fun v264OpenLiveCutDirector(): String = try {
        startActivity(Intent(this, DevelopUgandaV264LiveCutDirectorActivity::class.java))
        "V264 LIVE CUT DIRECTOR OPEN"
    } catch (_: Exception) {
        "V264 LIVE CUT DIRECTOR UNAVAILABLE"
    }

    internal fun v264LiveCutStatus(): String = buildString {
        append("V264 LIVE CUT + AUTO-SYNC")
        append(" • CUTS ").append(if (v264CutRecordingOn) "REC" else "OFF")
        append(" • PGM TALLY ").append(if (v264ProgramTallyOn) "ON" else "OFF")
        append(" • CLOCK ").append(if (v264AutoClockSyncOn) "AUTO" else "MANUAL")
        append(" • PUSH ").append(if (v264PushCameraSettingsOn) "ON" else "OFF")
        append("\nHANDOFF ").append(if (v264HandoffSuggestionOn) "SUGGEST" else "OFF")
        append(" • NET DIAG ").append(if (v264NetworkDiagnosticsOn) "ON" else "OFF")
        append(" • EXPORT ").append(v264ExportFormatState)
        append(" • TRANSPORT ").append(v264TransportModeState)
    }


    private fun v265Prefs() =
        duSharedPreferences("develop_uganda_v265_proxy", Context.MODE_PRIVATE)

    private fun loadV265ProxyPreferences() {
        val p = v265Prefs()
        v265ProxyEnabledState = p.getBoolean("proxy_enabled", true)
        v265AutoTransferState = p.getBoolean("auto_transfer", true)
        v265ProxyQualityState = when (p.getString("proxy_quality", "BALANCED")?.uppercase(Locale.US)) {
            "LOW" -> "LOW"
            "HIGH" -> "HIGH"
            else -> "BALANCED"
        }
        v265ProxyIntegrityState = p.getBoolean("proxy_integrity", true)
        v265ReviewMotionState = p.getBoolean("review_motion", true)
    }

    internal fun v265ProxyEnabled(): Boolean = v265ProxyEnabledState
    internal fun v265AutoTransferEnabled(): Boolean = v265AutoTransferState
    internal fun v265ProxyQuality(): String = v265ProxyQualityState
    internal fun v265ProxyIntegrityEnabled(): Boolean = v265ProxyIntegrityState
    internal fun v265ReviewMotionEnabled(): Boolean = v265ReviewMotionState

    private fun v265Toggle(key: String, current: Boolean, label: String): Pair<Boolean, String> {
        val next = !current
        v265Prefs().edit().putBoolean(key, next).apply()
        val text = "$label ${if (next) "ON" else "OFF"}"
        toast(text)
        return next to text
    }

    internal fun v265ToggleProxy(): String {
        val r = v265Toggle("proxy_enabled", v265ProxyEnabledState, "REVIEW PROXY")
        v265ProxyEnabledState = r.first
        return r.second
    }

    internal fun v265ToggleAutoTransfer(): String {
        val r = v265Toggle("auto_transfer", v265AutoTransferState, "AUTO PROXY PULL")
        v265AutoTransferState = r.first
        return r.second
    }

    internal fun v265ToggleProxyIntegrity(): String {
        val r = v265Toggle("proxy_integrity", v265ProxyIntegrityState, "PROXY INTEGRITY CHECK")
        v265ProxyIntegrityState = r.first
        return r.second
    }

    internal fun v265ToggleReviewMotion(): String {
        val r = v265Toggle("review_motion", v265ReviewMotionState, "REVIEW MOTION")
        v265ReviewMotionState = r.first
        return r.second
    }

    internal fun v265SetProxyQuality(value: String): String {
        v265ProxyQualityState = when (value.trim().uppercase(Locale.US)) {
            "LOW" -> "LOW"
            "HIGH" -> "HIGH"
            else -> "BALANCED"
        }
        v265Prefs().edit().putString("proxy_quality", v265ProxyQualityState).apply()
        toast("REVIEW PROXY • $v265ProxyQualityState")
        return v265ProxyQualityState
    }

    internal fun v265OpenProxySyncReview(): String = try {
        startActivity(Intent(this, DevelopUgandaV265ProxySyncReviewActivity::class.java))
        "V265 PROXY SYNC + REVIEW OPEN"
    } catch (_: Exception) {
        "V265 REVIEW UNAVAILABLE"
    }

    internal fun v265ProxyStatus(): String = buildString {
        append("V265 PROXY SYNC + REVIEW")
        append(" • PROXY ").append(if (v265ProxyEnabledState) "ON" else "OFF")
        append(" • QUALITY ").append(v265ProxyQualityState)
        append(" • AUTO PULL ").append(if (v265AutoTransferState) "ON" else "OFF")
        append("\nSTATE ").append(DevelopUgandaV265ProxyManager.state(this@DevelopUgandaCameraActivity))
        append(" • INTEGRITY ").append(if (v265ProxyIntegrityState) "ON" else "OFF")
        append(" • REVIEW MOTION ").append(if (v265ReviewMotionState) "ON" else "OFF")
    }

    private fun v260Prefs() =
        duSharedPreferences(
            "develop_uganda_v260_project_control_failsafe",
            Context.MODE_PRIVATE
        )

    private fun loadV260ProjectControlPreferences() {
        val p = v260Prefs()
        v260ProjectModeOn = p.getBoolean("project_mode", true)
        v260ProjectNameState = p.getString("project_name", "FIELD PROJECT")?.trim()?.take(40)?.ifBlank { "FIELD PROJECT" } ?: "FIELD PROJECT"
        v260CameraNameState = p.getString("camera_name", "CAM A")?.trim()?.take(24)?.ifBlank { "CAM A" } ?: "CAM A"
        v260SceneNumberState = p.getInt("scene_number", 1).coerceIn(1, 999)
        v260TakeNumberState = p.getInt("take_number", 1).coerceIn(1, 999)
        v260AutoTakeCounterOn = p.getBoolean("auto_take_counter", true)
        v260StorageReservationOn = p.getBoolean("storage_reservation", true)
        v260StorageReserveGbState = p.getInt("storage_reserve_gb", 2).let { if (it in setOf(2, 5, 10)) it else 2 }
        v260ThermalStrategyState = when (p.getString("thermal_strategy", "BALANCED")?.uppercase(Locale.US)) {
            "QUALITY FIRST" -> "QUALITY FIRST"
            "ENDURANCE" -> "ENDURANCE"
            else -> "BALANCED"
        }
    }

    internal fun v260ProjectModeEnabled(): Boolean = v260ProjectModeOn

    internal fun v260ToggleProjectMode(): String {
        v260ProjectModeOn = !v260ProjectModeOn
        v260Prefs().edit().putBoolean("project_mode", v260ProjectModeOn).apply()
        val message = if (v260ProjectModeOn) "PROJECT MODE ON" else "PROJECT MODE OFF • NORMAL CLIP NAMING"
        toast(message)
        return message
    }

    internal fun v260ProjectName(): String = v260ProjectNameState

    internal fun v260SetProjectName(value: String): String {
        v260ProjectNameState = value.trim().replace(Regex("\\s+"), " ").take(40).ifBlank { "FIELD PROJECT" }
        v260Prefs().edit().putString("project_name", v260ProjectNameState).apply()
        DevelopUgandaV272FieldSoundContinuity.setActiveProject(
            this,
            v260ProjectNameState,
            currentCameraPage(),
        )
        if (::root.isInitialized) DevelopUgandaV272FieldSoundContinuity.refreshGhost(this, root)
        toast("PROJECT • $v260ProjectNameState")
        return v260ProjectNameState
    }

    internal fun v260CameraName(): String = v260CameraNameState

    internal fun v260SetCameraName(value: String): String {
        v260CameraNameState = value.trim().replace(Regex("\\s+"), " ").take(24).ifBlank { "CAM A" }
        v260Prefs().edit().putString("camera_name", v260CameraNameState).apply()
        toast("CAMERA NAME • $v260CameraNameState")
        return v260CameraNameState
    }

    internal fun v260SceneNumber(): Int = v260SceneNumberState
    internal fun v260TakeNumber(): Int = v260TakeNumberState

    internal fun v260SetSceneNumber(value: Int): String {
        v260SceneNumberState = value.coerceIn(1, 999)
        v260Prefs().edit().putInt("scene_number", v260SceneNumberState).apply()
        toast("SCENE • %03d".format(Locale.US, v260SceneNumberState))
        return v260SlateLabel()
    }

    internal fun v260SetTakeNumber(value: Int): String {
        v260TakeNumberState = value.coerceIn(1, 999)
        v260Prefs().edit().putInt("take_number", v260TakeNumberState).apply()
        toast("TAKE • %03d".format(Locale.US, v260TakeNumberState))
        return v260SlateLabel()
    }

    internal fun v260NextScene(): String {
        v260SceneNumberState = (v260SceneNumberState + 1).coerceAtMost(999)
        v260TakeNumberState = 1
        v260Prefs().edit().putInt("scene_number", v260SceneNumberState).putInt("take_number", 1).apply()
        return v260SlateLabel()
    }

    internal fun v260PreviousScene(): String {
        v260SceneNumberState = (v260SceneNumberState - 1).coerceAtLeast(1)
        v260TakeNumberState = 1
        v260Prefs().edit().putInt("scene_number", v260SceneNumberState).putInt("take_number", 1).apply()
        return v260SlateLabel()
    }

    internal fun v260NextTake(): String = v260SetTakeNumber(v260TakeNumberState + 1)
    internal fun v260PreviousTake(): String = v260SetTakeNumber(v260TakeNumberState - 1)

    internal fun v260AutoTakeEnabled(): Boolean = v260AutoTakeCounterOn

    internal fun v260ToggleAutoTake(): String {
        v260AutoTakeCounterOn = !v260AutoTakeCounterOn
        v260Prefs().edit().putBoolean("auto_take_counter", v260AutoTakeCounterOn).apply()
        val message = if (v260AutoTakeCounterOn) "AUTO TAKE COUNTER ON" else "AUTO TAKE COUNTER OFF"
        toast(message)
        return message
    }

    internal fun v260StorageReservationEnabled(): Boolean = v260StorageReservationOn

    internal fun v260ToggleStorageReservation(): String {
        v260StorageReservationOn = !v260StorageReservationOn
        v260Prefs().edit().putBoolean("storage_reservation", v260StorageReservationOn).apply()
        val message = if (v260StorageReservationOn) "STORAGE RESERVATION ON • ${v260StorageReserveGbState}GB" else "STORAGE RESERVATION OFF • 1GB EMERGENCY BLOCK REMAINS"
        toast(message)
        return message
    }

    internal fun v260StorageReserveGb(): Int = v260StorageReserveGbState

    internal fun v260SetStorageReserveGb(value: Int): String {
        v260StorageReserveGbState = if (value in setOf(2, 5, 10)) value else 2
        v260Prefs().edit().putInt("storage_reserve_gb", v260StorageReserveGbState).apply()
        toast("PROJECT STORAGE RESERVE • ${v260StorageReserveGbState}GB")
        return "${v260StorageReserveGbState}GB"
    }

    internal fun v260ThermalStrategy(): String = v260ThermalStrategyState

    internal fun v260SetThermalStrategy(value: String): String {
        v260ThermalStrategyState = when (value.trim().uppercase(Locale.US)) {
            "QUALITY FIRST" -> "QUALITY FIRST"
            "ENDURANCE" -> "ENDURANCE"
            else -> "BALANCED"
        }
        v260Prefs().edit().putString("thermal_strategy", v260ThermalStrategyState).apply()
        toast("THERMAL STRATEGY • $v260ThermalStrategyState")
        return v260ThermalStrategyState
    }

    internal fun v260SlateLabel(): String =
        if (!v260ProjectModeOn) "PROJECT OFF"
        else "%s • %s • S%03d T%03d".format(
            Locale.US,
            v260ProjectNameState,
            v260CameraNameState,
            v260SceneNumberState,
            v260TakeNumberState
        )

    private fun v260SnapshotSlateForRecording() {
        v260ActiveSceneNumber = v260SceneNumberState
        v260ActiveTakeNumber = v260TakeNumberState
    }

    private fun v260FilePart(value: String, fallback: String): String =
        value.trim().uppercase(Locale.US)
            .replace(Regex("[^A-Z0-9_-]+"), "_")
            .trim('_')
            .take(24)
            .ifBlank { fallback }

    private fun v260ClipBaseName(activeReportId: String, fallback: String): String {
        if (!v260ProjectModeOn) return fallback
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val project = v260FilePart(v260ProjectNameState, "PROJECT")
        val cameraName = v260FilePart(v260CameraNameState, "CAM_A")
        // V280/12 FIX3: keep the formatter pattern constant.
        return String.format(
            Locale.US,
            "DU_%s_%s_S%03d_T%03d_%s_%s",
            project,
            cameraName,
            v260ActiveSceneNumber,
            v260ActiveTakeNumber,
            activeReportId.take(18),
            stamp
        )
    }

    private fun v260CommitSuccessfulTake() {
        if (!v260ProjectModeOn || !v260AutoTakeCounterOn) return
        if (v260SceneNumberState == v260ActiveSceneNumber && v260TakeNumberState == v260ActiveTakeNumber) {
            v260TakeNumberState = (v260TakeNumberState + 1).coerceAtMost(999)
            v260Prefs().edit().putInt("take_number", v260TakeNumberState).apply()
        }
    }

    internal fun discard54(slot:String){if(slot.startsWith("named54."))v260Prefs().edit().remove(slot).apply()}
    internal fun v260SaveCameraPreset(slot: String): String {
        val (key, label) = v287PresetSlot(slot)
        val json = JSONObject()
            .put("scene", sceneIndex)
            .put("look", lookIndex)
            .put("quality", qualityIndex)
            .put("capture", captureModeIndex)
            .put("shutter", v244ShutterAngle)
            .put("iso", v244Iso)
            .put("wb", v244WhiteBalanceIndex)
            .put("bitrate", v257BitrateModeState)
            .put("timecode", v256TimecodeModeState)
            .put("tracking", v255SubjectTracking)
            .put("stabilization", v254StabilizationPolicy())
            .put("saved_utc", Instant.now().toString())
        v260Prefs().edit().putString(key, json.toString()).apply()
        toast("CAMERA PRESET $label SAVED")
        return "PRESET $label SAVED"
    }

    internal fun v260ApplyCameraPreset(slot: String): String {
        if (recording != null) return "STOP RECORDING BEFORE APPLYING CAMERA PRESET"
        val (key, label) = v287PresetSlot(slot)
        val raw = v260Prefs().getString(key, null) ?: return "PRESET $label EMPTY"
        return try {
            val json = JSONObject(raw)
            sceneIndex = json.optInt("scene", sceneIndex).coerceIn(0, sceneModes.lastIndex)
            lookIndex = json.optInt("look", lookIndex).coerceIn(0, lookModes.lastIndex)
            qualityIndex = json.optInt("quality", qualityIndex).coerceIn(0, qualityModes.lastIndex)
            captureModeIndex = json.optInt("capture", captureModeIndex).coerceIn(0, captureModes.lastIndex)
            v244ShutterAngle = json.optInt("shutter", v244ShutterAngle)
            v244Iso = json.optInt("iso", v244Iso)
            v244WhiteBalanceIndex = json.optInt("wb", v244WhiteBalanceIndex).coerceIn(0, v244WhiteBalanceLabels.lastIndex)
            v257BitrateModeState = json.optString("bitrate", v257BitrateModeState)
            v256TimecodeModeState = json.optString("timecode", v256TimecodeModeState)
            v255SubjectTracking = json.optString("tracking", v255SubjectTracking)
            if (objectTrackingActive() && currentCameraPage() != DevelopUgandaCameraPage.MAIN) {
                v255SubjectTracking = "OFF"
            }
            v257Prefs().edit().putString("bitrate_mode", v257BitrateModeState).apply()
            v256Prefs().edit().putString("timecode_mode", v256TimecodeModeState).apply()
            v255Prefs().edit().putString("subject_tracking", v255SubjectTracking).apply()
            v254PutText("stabilization_policy", json.optString("stabilization", v254StabilizationPolicy()))
            refreshReportPillStates()
            bindCamera()
            v244ApplyCamera2Controls()
            toast("CAMERA PRESET $label APPLIED")
            "PRESET $label APPLIED"
        } catch (_: Exception) {
            "PRESET DATA INVALID"
        }
    }

    private fun v287PresetSlot(slot: String): Pair<String, String> =
        if(slot.startsWith("named54.") && slot.length in 9..72)slot to slot.substringAfterLast('.') else
        when (slot.trim().uppercase(Locale.US)) {
            "B", "2", "M2" -> "preset_b" to "M2"
            "C", "3", "M3" -> "preset_c" to "M3"
            else -> "preset_a" to "M1"
        }

    internal fun v260ProjectStatus(): String = buildString {
        append(v260SlateLabel())
        append(" • AUTO TAKE ")
        append(if (v260AutoTakeCounterOn) "ON" else "OFF")
        append(" • RESERVE ")
        append(if (v260StorageReservationOn) "${v260StorageReserveGbState}GB" else "OFF")
        append(" • THERMAL ")
        append(v260ThermalStrategyState)
    }

    private fun v259Prefs() =
        duSharedPreferences(
            "develop_uganda_v259_smart_shoot_media",
            Context.MODE_PRIVATE
        )

    private fun loadV259SmartShootPreferences() {
        val p = v259Prefs()
        v259SmartExposureAssistOn = p.getBoolean("smart_exposure", true)
        v259SmartRecordCheckOn = p.getBoolean("smart_record_check", true)
        v259ConfidenceMeterOn = p.getBoolean("confidence_meter", true)
        v259ConfidenceProfileState = when (p.getString("confidence_profile", "NORMAL")?.uppercase(Locale.US)) {
            "STRICT" -> "STRICT"
            "RELAXED" -> "RELAXED"
            else -> "NORMAL"
        }
        v259SceneSuggestionsOn = p.getBoolean("scene_suggestions", true)
        v259HorizonAssistOn = p.getBoolean("horizon_assist", false)
        v259StabilityAssistOn = p.getBoolean("stability_assist", true)
        v259TakeFlagsOn = p.getBoolean("take_flags", true)
    }

    internal fun v259SmartExposureEnabled(): Boolean = v259SmartExposureAssistOn

    internal fun v259ToggleSmartExposure(): String {
        v259SmartExposureAssistOn = !v259SmartExposureAssistOn
        v259Prefs().edit().putBoolean("smart_exposure", v259SmartExposureAssistOn).apply()
        if (::directorOverlayView.isInitialized) {
            directorOverlayView.setDirectorEnabled(
                isInterviewCamera() || headFocusActive() || directorEnabled || v251FaceExposurePriority || v259SmartExposureAssistOn || v255SubjectTracking != "OFF"
            )
        }
        val message = if (v259SmartExposureAssistOn) {
            "SMART EXPOSURE ASSIST ON • PRIMARY FACE AE/AWB AVAILABLE"
        } else {
            "SMART EXPOSURE ASSIST OFF"
        }
        toast(message)
        return message
    }

    internal fun v259SmartRecordCheckEnabled(): Boolean = v259SmartRecordCheckOn

    internal fun v259ToggleSmartRecordCheck(): String {
        v259SmartRecordCheckOn = !v259SmartRecordCheckOn
        v259Prefs().edit().putBoolean("smart_record_check", v259SmartRecordCheckOn).apply()
        val message = if (v259SmartRecordCheckOn) "SMART RECORD CHECK ON" else "SMART RECORD CHECK OFF"
        toast(message)
        return message
    }

    internal fun v259ConfidenceMeterEnabled(): Boolean = v259ConfidenceMeterOn

    internal fun v259ToggleConfidenceMeter(): String {
        v259ConfidenceMeterOn = !v259ConfidenceMeterOn
        v259Prefs().edit().putBoolean("confidence_meter", v259ConfidenceMeterOn).apply()
        val message = if (v259ConfidenceMeterOn) "RECORDING CONFIDENCE ON" else "RECORDING CONFIDENCE OFF"
        toast(message)
        return message
    }

    internal fun v259ConfidenceProfile(): String = v259ConfidenceProfileState

    internal fun v259SetConfidenceProfile(value: String): String {
        v259ConfidenceProfileState = when (value.trim().uppercase(Locale.US)) {
            "STRICT" -> "STRICT"
            "RELAXED" -> "RELAXED"
            else -> "NORMAL"
        }
        v259Prefs().edit().putString("confidence_profile", v259ConfidenceProfileState).apply()
        toast("CONFIDENCE PROFILE • $v259ConfidenceProfileState")
        return v259ConfidenceProfileState
    }

    internal fun v259SceneSuggestionsEnabled(): Boolean = v259SceneSuggestionsOn

    internal fun v259ToggleSceneSuggestions(): String {
        v259SceneSuggestionsOn = !v259SceneSuggestionsOn
        v259Prefs().edit().putBoolean("scene_suggestions", v259SceneSuggestionsOn).apply()
        val message = if (v259SceneSuggestionsOn) "SCENE SUGGESTIONS ON" else "SCENE SUGGESTIONS OFF"
        toast(message)
        return message
    }

    internal fun v259HorizonAssistEnabled(): Boolean = v259HorizonAssistOn

    internal fun v259ToggleHorizonAssist(): String {
        v259HorizonAssistOn = !v259HorizonAssistOn
        v259Prefs().edit().putBoolean("horizon_assist", v259HorizonAssistOn).apply()
        updateHorizonGuard()
        val message = if (v259HorizonAssistOn) "HORIZON ASSIST ON" else "HORIZON ASSIST OFF"
        toast(message)
        return message
    }

    internal fun v259StabilityAssistEnabled(): Boolean = v259StabilityAssistOn

    internal fun v259ToggleStabilityAssist(): String {
        v259StabilityAssistOn = !v259StabilityAssistOn
        v259Prefs().edit().putBoolean("stability_assist", v259StabilityAssistOn).apply()
        updateMotionGuard()
        val message = if (v259StabilityAssistOn) "SHOT STABILITY ASSIST ON" else "SHOT STABILITY ASSIST OFF"
        toast(message)
        return message
    }

    internal fun v259TakeFlagsEnabled(): Boolean = v259TakeFlagsOn

    internal fun v259ToggleTakeFlags(): String {
        v259TakeFlagsOn = !v259TakeFlagsOn
        v259Prefs().edit().putBoolean("take_flags", v259TakeFlagsOn).apply()
        val message = if (v259TakeFlagsOn) "MEDIA TAKE FLAGS ON" else "MEDIA TAKE FLAGS OFF"
        toast(message)
        return message
    }

    internal fun v259RecordingConfidenceScore(): Int {
        var score = 100
        val battery = batteryPct()
        val free = freeStorageGb()

        if (camera == null) score -= 18
        when {
            battery == null -> score -= 3
            battery <= 5 -> score -= 28
            battery <= 15 -> score -= 14
            battery <= 30 -> score -= 5
        }
        when {
            free == null -> score -= 3
            free <= 1L -> score -= 36
            free <= 4L -> score -= 20
            free <= 8L -> score -= 9
        }
        score -= when {
            thermalStatus >= PowerManager.THERMAL_STATUS_CRITICAL -> 42
            thermalStatus >= PowerManager.THERMAL_STATUS_SEVERE -> 28
            thermalStatus >= PowerManager.THERMAL_STATUS_MODERATE -> 10
            else -> 0
        }
        val warningPenalty = when (v259ConfidenceProfileState) {
            "STRICT" -> 7
            "RELAXED" -> 3
            else -> 5
        }
        score -= shotQualityWarnings().distinct().size.coerceAtMost(5) * warningPenalty
        return score.coerceIn(0, 100)
    }

    internal fun v259RecordingConfidenceLabel(): String {
        if (!v259ConfidenceMeterOn) return "CONFIDENCE OFF"
        val score = v259RecordingConfidenceScore()
        val state = when {
            score >= 90 -> "READY"
            score >= 75 -> "GOOD"
            score >= 55 -> "CHECK"
            else -> "RISK"
        }
        return "$state $score% • $v259ConfidenceProfileState"
    }

    internal fun v259SmartSceneSummary(): String =
        if (v259SceneSuggestionsOn) autoViewSummary else "SCENE SUGGESTIONS OFF"

    internal fun v259SmartShootStatus(): String = buildString {
        append(v259RecordingConfidenceLabel())
        append(" • EXP ")
        append(if (v259SmartExposureAssistOn) "SMART" else "MANUAL")
        append(" • LEVEL ")
        append(if (v259HorizonAssistOn) "ON" else "OFF")
        append(" • STEADY ")
        append(if (v259StabilityAssistOn) motionGuardLabel() else "OFF")
        if (v259SceneSuggestionsOn) {
            append(" • ")
            append(autoViewSummary.removePrefix("AUTO VIEW • "))
        }
    }

    internal fun v259ResetSmartShoot(): String {
        v259SmartExposureAssistOn = true
        v259SmartRecordCheckOn = true
        v259ConfidenceMeterOn = true
        v259ConfidenceProfileState = "NORMAL"
        v259SceneSuggestionsOn = true
        v259HorizonAssistOn = false
        v259StabilityAssistOn = true
        v259TakeFlagsOn = true
        v259Prefs().edit().clear().apply()
        updateHorizonGuard()
        updateMotionGuard()
        val message = "V259 SMART SHOOT RESET • SAFE DEFAULTS"
        toast(message)
        return message
    }

    private fun v255Prefs() =
        duSharedPreferences(
            "develop_uganda_v255_pro_monitor_tracking",
            Context.MODE_PRIVATE
        )

    private fun loadV255ProMonitorPreferences() {
        val p = v255Prefs()
        v255SubjectTracking = DevelopUgandaTypedDetector.restoreAtCameraLaunch(
            runCatching { p.getString("subject_tracking", "OFF") }.getOrNull(),
        )
        if (objectTrackingActive() && currentCameraPage() != DevelopUgandaCameraPage.MAIN) {
            v255SubjectTracking = "OFF"
        }
        v255TrackingResponseState = p.getString("tracking_response", "NORMAL") ?: "NORMAL"
        v255WaveformOn = p.getBoolean("waveform", false)
        v255FalseColorOn = p.getBoolean("false_color", false)
        v255FalseColorStrengthState = p.getInt("false_color_strength", 40).coerceIn(25, 60)
        v255AudioHeadroomOn = p.getBoolean("audio_headroom", true)
        v255AudioHeadroomTargetState = p.getInt("audio_headroom_target", -12).coerceIn(-15, -6)
        v255PerformanceMonitorOn = p.getBoolean("performance_monitor", true)
        v255ThermalPolicyState = p.getString("thermal_policy", "AUTO SAFE") ?: "AUTO SAFE"
        v255FocusPullOn = p.getBoolean("focus_pull", false)
        v255FocusAState = p.getInt("focus_a", 20).coerceIn(0, 100)
        v255FocusBState = p.getInt("focus_b", 75).coerceIn(0, 100)
        v255FocusPullMsState = p.getInt("focus_pull_ms", 1200).coerceIn(500, 2500)
    }

    private fun v255SyncMonitorViews() {
        if (::v255MonitorView.isInitialized) {
            v255MonitorView.setWaveformEnabled(v255WaveformOn)
            v255MonitorView.setFalseColorEnabled(v255FalseColorOn)
            v255MonitorView.setFalseColorStrength(v255FalseColorStrengthState / 100f)
            v255MonitorView.setRgbParadeEnabled(v261RgbParadeOn)
            v255MonitorView.setVectorscopeEnabled(v261VectorscopeOn)
            v255MonitorView.setSkinToneReferenceEnabled(v261SkinToneReferenceOn)
            v255MonitorView.setHighlightShadowAssistEnabled(v261HighlightShadowAssistOn)
            v255MonitorView.setFrameGuidesEnabled(v261FrameGuidesOn)
            v255MonitorView.setFrameGuideAspect(v261FrameGuideAspectState)
            v255MonitorView.setDirectorHudMode(v261DirectorHudModeState)
            v255MonitorView.visibility =
                if (v261MonitorVisible() && !cleanModeEnabled) View.VISIBLE else View.GONE
        }

        if (::directorOverlayView.isInitialized) {
            if (!isInterviewCamera()) directorOverlayView.setTrackingMode(v255SubjectTracking)
            directorOverlayView.setDirectorEnabled(
                isInterviewCamera() || headFocusActive() || directorEnabled || v251FaceExposurePriority || v259SmartExposureAssistOn || v255SubjectTracking != "OFF"
            )
        }
    }

    private fun v255MonitorNeedsFrames(): Boolean =
        proExtraScope != "Off" ||
        v255WaveformOn ||
            v255FalseColorOn ||
            v261RgbParadeOn ||
            v261VectorscopeOn ||
            v261HighlightShadowAssistOn

    private fun v261MonitorVisible(): Boolean =
        v255MonitorNeedsFrames() || v261FrameGuidesOn

    internal fun subjectHold() = ::directorOverlayView.isInitialized && directorOverlayView.recognitionHold()
    internal fun toggleSubjectHold() {
        if (::directorOverlayView.isInitialized) directorOverlayView.setRecognitionHold(!subjectHold())
    }

    internal fun islandFlip(){
        if(!cameraActivityResumed || !cameraPreviewStreaming || recording!=null || proPhotosPending ||
            operatorLocked || cameraBindInProgress || cameraBindRequested)return
        selectedCameraDeviceId=null
        useFront=!useFront
        lensButton.text="LENS\n"+currentLensDeckLabel()
        bindCamera()
    }
    internal fun islandSuppressed()=cleanModeEnabled || operatorLocked
    internal fun islandSubject()=if(!cleanModeEnabled && cameraPreviewStreaming && ::directorOverlayView.isInitialized)
        directorOverlayView.islandSubject() else null

    internal fun subjectRecognitionReading(): String = when {
        !DevelopUgandaTypedDetector.isTypedMode(v255SubjectTracking) || v255SubjectTracking == "ACTION" ->
            "SELECT A RECOGNITION MODE"
        cleanModeEnabled -> "RECOGNITION PAUSED IN CLEAN VIEW"
        !cameraPreviewStreaming || !::directorOverlayView.isInitialized -> "WAITING FOR LIVE PREVIEW"
        else -> directorOverlayView.subjectRecognitionReading()
    }

    internal fun v255SubjectTrackingMode(): String = v255SubjectTracking

    internal fun v255SetSubjectTrackingMode(value: String): String {
        val mode = when (value.trim().uppercase(Locale.US)) {
            "PRIMARY FACE" -> "PRIMARY FACE"
            "TAP FACE" -> "TAP FACE"
            "TAP OBJECT", "AUTO OBJECT", "PERSON", "VEHICLE", "ACTION", "ANIMAL", "BIRD", "AIRCRAFT", "AUTO TYPE", "CONSTRUCTION", ParticipantRoster.MODE, ObjectReferenceMemory.MODE -> if (currentCameraPage() == DevelopUgandaCameraPage.MAIN) value.trim().uppercase(Locale.US) else "OFF"
            else -> "OFF"
        }
        if(mode!="OFF" && exposureControl.pinned){
            return "Release focus in Steady capture before tracking".also {toast(it)}
        }
        if (mode != "OFF" && v255FocusPullOn) {
            val message = "TURN OFF FOCUS PULL BEFORE SUBJECT TRACKING"
            toast(message)
            return message
        }
        v255SubjectTracking = mode
        markRecognitionChange()
        v255Prefs().edit().putString("subject_tracking", mode).apply()
        if (mode == "OFF") {
            v255LastTrackMeterMs = 0L
            resetSubjectZoom()
        }
        v255SyncMonitorViews()
        val message = if (mode == "TAP FACE") {
            "TAP FACE TRACKING ON • TAP A FACE TO ARM AF/AE/AWB FOLLOW"
        } else {
            "SUBJECT TRACKING • $mode"
        }
        toast(message)
        return message
    }

    internal fun v255TrackingResponse(): String = v255TrackingResponseState

    internal fun v255SetTrackingResponse(value: String): String {
        val response = when (value.trim().uppercase(Locale.US)) {
            "SMOOTH" -> "SMOOTH"
            "FAST" -> "FAST"
            else -> "NORMAL"
        }
        v255TrackingResponseState = response
        v255Prefs().edit().putString("tracking_response", response).apply()
        toast("TRACK RESPONSE • $response")
        return response
    }

    private fun v255TrackingIntervalMs(): Long =
        when (v255TrackingResponseState) {
            "FAST" -> 360L
            "SMOOTH" -> 1250L
            else -> 700L
        }

    private fun scheduleSubjectPanel(x: Float, y: Float, delayMs: Long) {
        if (!mainControlsEnabled() || cleanModeEnabled || operatorLocked || focusPunchIn) return
        val nx = x / previewView.width.coerceAtLeast(1)
        val ny = y / previewView.height.coerceAtLeast(1)
        val tapped = directorOverlayView.subjectAt(nx, ny) ?: return
        val task = Runnable {
            liveSubjectTap = null
            if (!cameraActivityResumed || cleanModeEnabled || operatorLocked || focusPunchIn) return@Runnable
            val target = directorOverlayView.subjectAt(nx, ny)
                ?.takeIf { it.category == tapped.category && it.label == tapped.label } ?: return@Runnable
            fun visibleTarget(): LiveRecognitionTarget? =
                directorOverlayView.subjectAt(target.bounds.centerX(), target.bounds.centerY())
                    ?.takeIf { it.category == target.category && it.label == target.label }

            val wasHeld = subjectHold()
            liveSubjectPanel.show(previewView, target, wasHeld, hold = {
                if (wasHeld) directorOverlayView.setRecognitionHold(false)
                else {
                    val subject = visibleTarget()
                    if (subject == null) toast("Tap the subject’s current box")
                    else {
                        directorOverlayView.setRecognitionHold(true)
                        val focusX = subject.bounds.centerX() * previewView.width
                        val focusY = subject.bounds.centerY() * previewView.height
                        v255ArmTapTracking(focusX, focusY)
                        tapToFocus(focusX, focusY)
                    }
                }
            }) { saveView ->
                val subject = visibleTarget()
                if (subject == null) toast("Tap the subject’s current box")
                else recognitionDesk.openLiveReference(subject, saveView)
            }
        }
        liveSubjectTap = task
        uiHandler.postDelayed(task, delayMs)
    }

    private fun v255ArmTapTracking(x: Float, y: Float) {
        if ((v255SubjectTracking != "TAP FACE" && !objectTrackingActive()) ||
            !::previewView.isInitialized
        ) return
        if (previewView.width <= 0 || previewView.height <= 0) return
        val nx = (x / previewView.width.toFloat()).coerceIn(0f, 1f)
        val ny = (y / previewView.height.toFloat()).coerceIn(0f, 1f)
        if (::directorOverlayView.isInitialized) {
            directorOverlayView.setTrackingAnchor(nx, ny)
            if (!isInterviewCamera()) directorOverlayView.setTrackingMode(v255SubjectTracking)
        }
        if (currentCameraPage() != DevelopUgandaCameraPage.MAIN) {
            toast("TRACK TARGET ARMED • LOOKING FOR NEAREST FACE")
        }
    }

    private var subjectZoomBaseline: Float? = null
    private var subjectZoomLastSeen = 0L
    private var subjectZoomLastChange = 0L

    internal fun subjectZoomMode(): String = v254Text("subject_zoom", "OFF")

    internal fun setSubjectZoomMode(mode: String) {
        if (mode !in setOf("OFF", "GENTLE", "CLOSE")) return
        v254PutText("subject_zoom", mode)
        if (mode == "OFF") resetSubjectZoom()
    }

    private fun resetSubjectZoom() {
        val original = subjectZoomBaseline
        subjectZoomBaseline = null
        subjectZoomLastSeen = 0L
        val cam = camera ?: return
        val state = cam.cameraInfo.zoomState.value ?: return
        if (original != null) {
            cam.cameraControl.setZoomRatio(original.coerceIn(state.minZoomRatio, state.maxZoomRatio))
        }
    }

    private fun updateSubjectZoom(x: Float?, y: Float?, area: Float?) {
        if (studioZoomRunning || vision101?.desk?.holding==true) return
        val mode = subjectZoomMode()
        if (mode == "OFF" || !cameraPreviewStreaming || cleanModeEnabled || operatorLocked ||
            focusLockActive || v255SubjectTracking == "OFF"
        ) return
        val now = SystemClock.elapsedRealtime()
        if (x == null || y == null || area == null) {
            if (subjectZoomBaseline != null && now - subjectZoomLastSeen >= maxOf(1400L, TrackerControls.holdMs(this)) &&
                TrackerControls.get(this, TrackerControls.Setting.LOST_ZOOM) == "RETURN"
            ) resetSubjectZoom()
            return
        }
        subjectZoomLastSeen = now
        val pace = TrackerControls.get(this, TrackerControls.Setting.ZOOM_PACE)
        val interval = when (pace) { "SMOOTH" -> 850L; "FAST" -> 380L; else -> 650L }
        val step = when (pace) { "SMOOTH" -> 1.06f; "FAST" -> 1.16f; else -> 1.10f }
        if (now - subjectZoomLastChange < interval) return
        val cam = camera ?: return
        val state = cam.cameraInfo.zoomState.value ?: return
        val baseline = subjectZoomBaseline ?: state.zoomRatio
        val current = state.zoomRatio
        val cap = baseline * if (mode == "CLOSE") 2f else 1.5f
        val centered = x in 0.34f..0.66f && y in 0.32f..0.68f
        val target = when {
            !centered -> maxOf(baseline, current / step)
            area < (if (objectTrackingActive()) 0.085f else 0.034f) -> minOf(cap, current * step)
            area > (if (objectTrackingActive()) 0.18f else 0.067f) -> maxOf(baseline, current / step)
            else -> current
        }.coerceIn(state.minZoomRatio, state.maxZoomRatio)
        if (kotlin.math.abs(target - current) < 0.025f) return
        subjectZoomBaseline = baseline
        subjectZoomLastChange = now
        cam.cameraControl.setZoomRatio(target)
    }

    private fun v255ApplyTrackedFaceMetering(
        normalizedX: Float,
        normalizedY: Float,
        areaRatio: Float
    ) {
        if (
            v255SubjectTracking == "OFF" ||
            v255FocusPullOn ||
            focusLockActive ||
            operatorLocked ||
            areaRatio < 0.010f ||
            !::previewView.isInitialized
        ) return

        val now = SystemClock.elapsedRealtime()
        if(exposureControl.tracksManually)return
        val cam = camera ?: return
        val sensor=exposureControl.fresh
        val identity=if(::directorOverlayView.isInitialized && DevelopUgandaTypedDetector.isTypedMode(v255SubjectTracking))
            directorOverlayView.recognitionTargetKey() else v255SubjectTracking
        if(v255LastTrackMeterMs!=0L && !trackingWindow.due(normalizedX,normalizedY,areaRatio,identity,
                sensor?.lens,cam,now-v255LastTrackMeterMs,v255TrackingIntervalMs(),TrackingWindow.focused(sensor?.af),
                SubjectFocus.inTransit(sensor?.afMode,sensor?.af,sensor?.lensState)))return
        if (previewView.width <= 0 || previewView.height <= 0) return

        val x = normalizedX.coerceIn(0.05f, 0.95f) * previewView.width.toFloat()
        val y = normalizedY.coerceIn(0.05f, 0.95f) * previewView.height.toFloat()

        try {
            val point = previewView.meteringPointFactory.createPoint(x, y, TrackingWindow.radius(areaRatio))
            val flags = if(!exposureControl.autoPreview) FocusMeteringAction.FLAG_AF else when (TrackerControls.get(this, TrackerControls.Setting.METERING)) {
                "AF" -> FocusMeteringAction.FLAG_AF
                "AF + AE" -> FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
                else -> FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE or FocusMeteringAction.FLAG_AWB
            }
            val action = FocusMeteringAction.Builder(point, flags)
                .setAutoCancelDuration(2, TimeUnit.SECONDS)
                .build()
            trackingWindow.remember(normalizedX,normalizedY,areaRatio,identity,sensor?.lens,cam)
            v255LastTrackMeterMs = now
            if (!::directorOverlayView.isInitialized || !DevelopUgandaTypedDetector.isTypedMode(v255SubjectTracking) || v255SubjectTracking == "ACTION") {
                cam.cameraControl.startFocusAndMetering(action)
                return
            }
            val overlay = directorOverlayView
            val key = overlay.recognitionTargetKey()
            val mode = v255SubjectTracking
            val minimum = Camera2CameraInfo.from(cam.cameraInfo)
                .getCameraCharacteristic(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE)
            if (minimum == 0f || !cam.cameraInfo.isFocusMeteringSupported(action)) {
                overlay.recognitionFocus = if (minimum == 0f) "Fixed focus" else "AF unavailable"
                return
            }
            val future = cam.cameraControl.startFocusAndMetering(action)
            overlay.recognitionFocus = "Focusing"
            future.addListener({
                if (camera === cam && v255SubjectTracking == mode && v255LastTrackMeterMs == now && key == overlay.recognitionTargetKey()) {
                    overlay.recognitionFocus = if (runCatching { future.get().isFocusSuccessful }.getOrDefault(false)) "Focus confirmed" else "Focus unconfirmed"
                    overlay.invalidate()
                }
            }, ContextCompat.getMainExecutor(this))
        } catch (_: Exception) {
        }
    }

    internal fun v255WaveformEnabled(): Boolean = v255WaveformOn

    internal fun v255ToggleWaveform(): String {
        v255WaveformOn = !v255WaveformOn
        v255Prefs().edit().putBoolean("waveform", v255WaveformOn).apply()
        v255SyncMonitorViews()
        val message = if (v255WaveformOn) "LUMA WAVEFORM ON • SCREEN ONLY" else "LUMA WAVEFORM OFF"
        toast(message)
        return message
    }

    internal fun v255FalseColorEnabled(): Boolean = v255FalseColorOn

    internal fun v255ToggleFalseColor(): String {
        v255FalseColorOn = !v255FalseColorOn
        v255Prefs().edit().putBoolean("false_color", v255FalseColorOn).apply()
        v255SyncMonitorViews()
        val message = if (v255FalseColorOn) "FALSE COLOR ON • SCREEN ONLY • APP PALETTE" else "FALSE COLOR OFF"
        toast(message)
        return message
    }

    internal fun v255FalseColorStrength(): Int = v255FalseColorStrengthState

    internal fun v255SetFalseColorStrength(value: String): String {
        val strength = value.filter { it.isDigit() }.toIntOrNull()?.coerceIn(25, 60) ?: 40
        v255FalseColorStrengthState = strength
        v255Prefs().edit().putInt("false_color_strength", strength).apply()
        v255SyncMonitorViews()
        toast("FALSE COLOR STRENGTH • $strength%")
        return strength.toString()
    }

    internal fun v255AudioHeadroomEnabled(): Boolean = v255AudioHeadroomOn

    internal fun v255ToggleAudioHeadroom(): String {
        v255AudioHeadroomOn = !v255AudioHeadroomOn
        v255Prefs().edit().putBoolean("audio_headroom", v255AudioHeadroomOn).apply()
        val message = if (v255AudioHeadroomOn) {
            "AUDIO HEADROOM GUARD ON • TARGET ${v255AudioHeadroomTargetState}dB"
        } else {
            "AUDIO HEADROOM GUARD OFF"
        }
        toast(message)
        return message
    }

    internal fun v255AudioHeadroomTargetDb(): Int = v255AudioHeadroomTargetState

    internal fun v255SetAudioHeadroomTarget(value: String): String {
        val target = value.replace("DB", "", true).trim().toIntOrNull()?.coerceIn(-15, -6) ?: -12
        v255AudioHeadroomTargetState = target
        v255Prefs().edit().putInt("audio_headroom_target", target).apply()
        toast("AUDIO HEADROOM TARGET • ${target}dBFS APPROX")
        return target.toString()
    }

    private fun v255AudioDbfs(): Double {
        val level = audioAmplitude.coerceIn(0.000001, 1.0)
        return 20.0 * log10(level)
    }

    private fun v255AudioPeakDbfs(): Double {
        val level = audioPeakAmplitude.coerceIn(0.000001, 1.0)
        return 20.0 * log10(level)
    }

    internal fun v255AudioDbfsText(): String =
        if (recording == null) {
            "dBFS --"
        } else {
            String.format(Locale.US, "%.1fdBFS", v255AudioDbfs())
        }

    internal fun v255PerformanceMonitorEnabled(): Boolean = v255PerformanceMonitorOn

    internal fun v255TogglePerformanceMonitor(): String {
        v255PerformanceMonitorOn = !v255PerformanceMonitorOn
        v255Prefs().edit().putBoolean("performance_monitor", v255PerformanceMonitorOn).apply()
        val message = if (v255PerformanceMonitorOn) "PERFORMANCE MONITOR ON" else "PERFORMANCE MONITOR OFF"
        toast(message)
        return message
    }

    internal fun v255PerformanceStatus(): String {
        if (!v255PerformanceMonitorOn) return "PERFORMANCE MONITOR • OFF"
        val fps = requestedVideoFps().takeIf { it > 0 } ?: 30
        val durationSec = v255RecordedDurationNs / 1_000_000_000.0
        val mbps = if (durationSec > 0.25) {
            (v255RecordedBytes.toDouble() * 8.0 / durationSec / 1_000_000.0)
        } else {
            0.0
        }
        val rec = if (recording != null) "REC" else "READY"
        val rate = if (mbps > 0.1) String.format(Locale.US, "%.1fMbps", mbps) else "--Mbps"
        return "$rec • TARGET ${fps}FPS • ENC $rate • THERM ${thermalStateLabel()} • POLICY ${v255ThermalPolicyState}"
    }

    internal fun v255ThermalPolicy(): String = v255ThermalPolicyState

    internal fun v255SetThermalPolicy(value: String): String {
        val policy = when (value.trim().uppercase(Locale.US)) {
            "OFF" -> "OFF"
            "WARN" -> "WARN"
            else -> "AUTO SAFE"
        }
        v255ThermalPolicyState = policy
        v255Prefs().edit().putString("thermal_policy", policy).apply()
        val message = when (policy) {
            "OFF" -> "THERMAL AUTO-DOWNGRADE OFF • ANDROID SAFETY STILL APPLIES"
            "WARN" -> "THERMAL WARN ONLY • NO APP AUTO-DOWNGRADE"
            else -> "THERMAL AUTO SAFE • HIGH-DEMAND MODE FALLBACK ENABLED"
        }
        toast(message)
        return policy
    }

    internal fun v255FocusPullEnabled(): Boolean = v255FocusPullOn

    internal fun v255ToggleFocusPull(): String {
        if(exposureControl.pinned)return "Release focus in Steady capture before A/B".also {toast(it)}
        if (v255FocusPullOn && recording != null) {
            val message = "STOP RECORDING BEFORE DISABLING MANUAL FOCUS PULL"
            toast(message)
            return message
        }
        if (!v255FocusPullOn && v255SubjectTracking != "OFF") {
            val message = "TURN OFF SUBJECT TRACKING BEFORE MANUAL FOCUS PULL"
            toast(message)
            return message
        }
        v255FocusPullOn = !v255FocusPullOn
        v255Prefs().edit().putBoolean("focus_pull", v255FocusPullOn).apply()
        if (!v255FocusPullOn && recording == null) {
            v255FocusPullGeneration += 1
            v255FocusPullRunning = false
            v255RestoreAutoFocus()
        }
        val message = if (v255FocusPullOn) "FOCUS PULL A/B ARMED" else "FOCUS PULL OFF • CONTINUOUS AF RESTORED"
        toast(message)
        return message
    }

    internal fun v255FocusA(): Int = v255FocusAState
    internal fun v255FocusB(): Int = v255FocusBState
    internal fun v255FocusPullMs(): Int = v255FocusPullMsState

    internal fun v255SetFocusA(value: String): String {
        val p = value.filter { it.isDigit() }.toIntOrNull()?.coerceIn(0, 100) ?: 20
        v255FocusAState = p
        v255Prefs().edit().putInt("focus_a", p).apply()
        return p.toString()
    }

    internal fun v255SetFocusB(value: String): String {
        val p = value.filter { it.isDigit() }.toIntOrNull()?.coerceIn(0, 100) ?: 75
        v255FocusBState = p
        v255Prefs().edit().putInt("focus_b", p).apply()
        return p.toString()
    }

    internal fun v255SetFocusPullMs(value: String): String {
        val ms = value.filter { it.isDigit() }.toIntOrNull()?.coerceIn(500, 2500) ?: 1200
        v255FocusPullMsState = ms
        v255Prefs().edit().putInt("focus_pull_ms", ms).apply()
        return ms.toString()
    }

    private fun v255RestoreAutoFocus() {
        if(exposureControl.pinned || exposureControl.tools?.manualFocus==true)return
        val cam = camera ?: return
        try {
            val control=Camera2CameraControl.from(cam.cameraControl)
            val cfg=androidx.camera.core.impl.MutableOptionsBundle.from(control.getCaptureRequestOptions())
            for(key in listOf(CaptureRequest.CONTROL_AF_MODE,CaptureRequest.LENS_FOCUS_DISTANCE))
                cfg.listOptions().firstOrNull {it.token==key}?.let {cfg.removeOption(it)}
            control.setCaptureRequestOptions(CaptureRequestOptions.Builder.from(cfg).build())
            cam.cameraControl.cancelFocusAndMetering()
        } catch (_: Exception) {
        }
    }

    internal fun v255FocusPullStatus(): String {
        val cam = camera ?: return "FOCUS A/B • CAMERA NOT READY"
        return try {
            val min = Camera2CameraInfo.from(cam.cameraInfo)
                .getCameraCharacteristic(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE)
                ?: 0f
            if (min <= 0f) {
                "FOCUS A/B • FIXED-FOCUS / UNSUPPORTED LENS"
            } else {
                val run = if (v255FocusPullRunning) "PULLING" else if (v255FocusPullOn) "ARMED" else "OFF"
                "$run • A ${v255FocusAState}% • B ${v255FocusBState}% • ${v255FocusPullMsState}ms"
            }
        } catch (_: Exception) {
            "FOCUS A/B • CAPABILITY UNKNOWN"
        }
    }

    internal fun sequence19(){
        val p=Cam19.entries[intent.getIntExtra("sequence19",0).coerceIn(0,4)]
        fun triplet(key:String,def:String)=Studio19.get(this,p,key,def).split(",").mapNotNull{it.trim().toIntOrNull()}
        val pos=triplet("abc","15,60,90");val d=triplet("dur","1800,700,2500")
        if(pos.size!=3 || pos.any{it !in 0..100} || d.size!=3 || d.any{it !in 0..60000}){toast("Check A B C settings");return}
        val token=++v255FocusPullGeneration
        val cam=camera
        val start=android.os.SystemClock.elapsedRealtime()
        val easing=List(2){Studio19.get(this,p,"ease"+it)}
        val tick=object:Runnable{
            override fun run(){
                if(token!=v255FocusPullGeneration || camera!==cam || !cameraActivityResumed)return
                val t=(android.os.SystemClock.elapsedRealtime()-start).toInt()
                val j=if(t<d[0]+d[1])0 else 1
                val f=((t-if(j==0)0 else d[0]+d[1]).toFloat()/d[j*2].coerceAtLeast(1)).coerceIn(0f,1f)
                val v=when(easing[j]){"Linear"->f;"Ease in"->f*f;"Ease out"->f*(2-f);else->f*f*(3-2*f)}
                if(!v255ApplyFocusPercent((pos[j]+v*(pos[j+1]-pos[j])).toInt())){toast("Manual focus unavailable");return}
                if(t<d.sum())window.decorView.postDelayed(this,40L)
            }
        }
        tick.run()
    }

    private fun v255ApplyFocusPercent(percent: Int): Boolean {
        val cam = camera ?: return false
        return try {
            val info = Camera2CameraInfo.from(cam.cameraInfo)
            val minFocus = info.getCameraCharacteristic(
                CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE
            ) ?: return false
            val afModes = info.getCameraCharacteristic(
                CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES
            ) ?: intArrayOf()
            if (minFocus <= 0f || !afModes.contains(CaptureRequest.CONTROL_AF_MODE_OFF)) return false

            val p = percent.coerceIn(0, 100) / 100f
            val distance = minFocus * p
            val builder = CaptureRequestOptions.Builder()
            builder.setCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_OFF)
            builder.setCaptureRequestOption(CaptureRequest.LENS_FOCUS_DISTANCE, distance)
            val options = builder.build()
            Camera2CameraControl.from(cam.cameraControl).addCaptureRequestOptions(options)
            true
        } catch (_: Exception) {
            false
        }
    }

    internal fun v255RunFocusPull(direction: String): String {
        if (!v255FocusPullOn) {
            val message = "ENABLE FOCUS PULL FIRST"
            toast(message)
            return message
        }
        val cam = camera
        if (cam == null) {
            val message = "CAMERA NOT READY"
            toast(message)
            return message
        }
        val supported = try {
            val info = Camera2CameraInfo.from(cam.cameraInfo)
            val minFocus = info.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE) ?: 0f
            val afModes = info.getCameraCharacteristic(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES) ?: intArrayOf()
            minFocus > 0f && afModes.contains(CaptureRequest.CONTROL_AF_MODE_OFF)
        } catch (_: Exception) {
            false
        }
        if (!supported) {
            val message = "MANUAL FOCUS DISTANCE NOT SUPPORTED ON THIS LENS"
            toast(message)
            return message
        }

        val forward = direction.trim().uppercase(Locale.US) != "B>A"
        val start = if (forward) v255FocusAState else v255FocusBState
        val end = if (forward) v255FocusBState else v255FocusAState
        val duration = v255FocusPullMsState.coerceIn(500, 2500)
        val steps = (duration / 50).coerceIn(10, 50)
        val token = ++v255FocusPullGeneration
        val smooth = !viewfinderControlsEnabled() || studioCurve == "Smooth"
        v255FocusPullRunning = true

        for (i in 0..steps) {
            val delay = duration.toLong() * i.toLong() / steps.toLong()
            uiHandler.postDelayed({
                if (token != v255FocusPullGeneration || !v255FocusPullOn) return@postDelayed
                if (camera !== cam || !cameraActivityResumed) { v255FocusPullGeneration++; v255FocusPullRunning=false; return@postDelayed }
                val t = i.toFloat() / steps.toFloat()
                val eased = if (smooth) t * t * (3f - 2f * t) else t
                val p = (start + (end - start) * eased).roundToInt()
                val ok = v255ApplyFocusPercent(p)
                if (!ok) {
                    v255FocusPullGeneration += 1
                    v255FocusPullRunning = false
                    toast("FOCUS PULL INTERRUPTED • LENS CONTROL UNAVAILABLE")
                    return@postDelayed
                }
                if (i == steps) {
                    v255FocusPullRunning = false
                    toast("FOCUS PULL COMPLETE • ${if (forward) "A→B" else "B→A"}")
                }
            }, delay)
        }

        val message = "FOCUS PULL ${if (forward) "A→B" else "B→A"} • ${duration}ms"
        toast(message)
        return message
    }

    internal fun v255LiveStatus(): String =
        buildString {
            append("TRACK ").append(v255SubjectTracking)
            append(" • RESP ").append(v255TrackingResponseState)
            append(" • WAVE ").append(if (v255WaveformOn) "ON" else "OFF")
            append(" • FALSE ").append(if (v255FalseColorOn) "${v255FalseColorStrengthState}%" else "OFF")
            append(" • AUDIO ").append(if (v255AudioHeadroomOn) "${v255AudioHeadroomTargetState}dB" else "GUARD OFF")
            append("\n").append(v255PerformanceStatus())
            append("\n").append(v255FocusPullStatus())
        }

    internal fun v255ResetProMonitor(): String {
        if (recording != null && v255FocusPullOn) {
            val message = "STOP RECORDING BEFORE RESETTING V255 FOCUS CONTROL"
            toast(message)
            return message
        }
        v255FocusPullGeneration += 1
        v255Prefs().edit().clear().apply()
        loadV255ProMonitorPreferences()
        v255SyncMonitorViews()
        if (recording == null) {
            v255RestoreAutoFocus()
        }
        val message = "V255 PRO MONITOR + TRACKING RESET • SAFE DEFAULTS"
        toast(message)
        return message
    }

    private fun v267ConsumePendingQuickPreset() {
        val prefs = duSharedPreferences(
            "develop_uganda_v267_live_spec_command_center",
            Context.MODE_PRIVATE
        )
        val preset = prefs.getString("pending_quick_preset", null)
            ?.trim()
            ?.uppercase(Locale.US)
            ?.takeIf { it in setOf("NEWS", "INTERVIEW", "CINEMA", "NIGHT", "SOCIAL") }
            ?: return
        prefs.edit().remove("pending_quick_preset").putString("last_quick_preset", preset).apply()
        uiHandler.postDelayed({
            if (!isFinishing && !isDestroyed) v254ApplyShootPreset(preset)
        }, 420L)
    }

    private fun v254Prefs() =
        duSharedPreferences(
            "develop_uganda_v254_field_controls",
            Context.MODE_PRIVATE
        )

    private fun v254Bool(key: String, defaultValue: Boolean): Boolean =
        v254Prefs().getBoolean(key, defaultValue)

    private fun v254Text(key: String, defaultValue: String): String =
        v254Prefs().getString(key, defaultValue) ?: defaultValue

    private fun v254PutBool(key: String, value: Boolean) {
        v254Prefs().edit().putBoolean(key, value).apply()
    }

    private fun v254PutText(key: String, value: String) {
        v254Prefs().edit().putString(key, value).apply()
    }

    internal fun v254AudioMeterEnabled(): Boolean =
        v254Bool("audio_meter", true)

    internal fun v254ToggleAudioMeter(): String {
        val enabled = !v254AudioMeterEnabled()
        v254PutBool("audio_meter", enabled)
        updateAudioGuard()
        val message = if (enabled) "LIVE AUDIO METER ON" else "LIVE AUDIO METER OFF"
        toast(message)
        return message
    }

    internal fun v254AudioClipWarningEnabled(): Boolean =
        v254Bool("audio_clip_warning", true)

    internal fun v254ToggleAudioClipWarning(): String {
        val enabled = !v254AudioClipWarningEnabled()
        v254PutBool("audio_clip_warning", enabled)
        val message = if (enabled) "AUDIO CLIP WARNING ON" else "AUDIO CLIP WARNING OFF"
        toast(message)
        return message
    }

    internal fun v254PreflightEnabled(): Boolean =
        v254Bool("record_preflight", true)

    internal fun v254TogglePreflight(): String {
        val enabled = !v254PreflightEnabled()
        v254PutBool("record_preflight", enabled)
        val message = if (enabled) "RECORD PREFLIGHT ON" else "RECORD PREFLIGHT OFF"
        toast(message)
        return message
    }

    internal fun v254StorageGuardEnabled(): Boolean =
        v254Bool("storage_guard", true)

    internal fun v254ToggleStorageGuard(): String {
        val enabled = !v254StorageGuardEnabled()
        v254PutBool("storage_guard", enabled)
        val message = if (enabled) "STORAGE GUARD ON" else "STORAGE EARLY WARNING OFF • 1GB EMERGENCY BLOCK KEPT"
        toast(message)
        return message
    }

    internal fun v254StorageThresholdGb(): Int =
        v254Text("storage_threshold_gb", "4")
            .toIntOrNull()
            ?.coerceIn(2, 16)
            ?: 4

    internal fun v254SetStorageThreshold(value: String): String {
        val gb = value.toIntOrNull()?.coerceIn(2, 16) ?: 4
        v254PutText("storage_threshold_gb", gb.toString())
        val message = "STORAGE WARNING • ${gb}GB"
        toast(message)
        return message
    }

    internal fun v254RecoveryJournalEnabled(): Boolean =
        v254Bool("recovery_journal", true)

    internal fun v254ToggleRecoveryJournal(): String {
        val enabled = !v254RecoveryJournalEnabled()
        v254PutBool("recovery_journal", enabled)
        val message = if (enabled) "CLIP RECOVERY JOURNAL ON" else "CLIP RECOVERY JOURNAL OFF"
        toast(message)
        return message
    }

    internal fun v254QuickReviewEnabled(): Boolean =
        v254Bool("quick_review", true)

    internal fun v254ToggleQuickReview(): String {
        val enabled = !v254QuickReviewEnabled()
        v254PutBool("quick_review", enabled)
        val message = if (enabled) "AUTO QUICK REVIEW ON" else "AUTO QUICK REVIEW OFF"
        toast(message)
        return message
    }

    internal fun v254MetadataSidecarEnabled(): Boolean =
        v254Bool("metadata_sidecar", true)

    internal fun v254ToggleMetadataSidecar(): String {
        val enabled = !v254MetadataSidecarEnabled()
        v254PutBool("metadata_sidecar", enabled)
        val message = if (enabled) "TELEMETRY SIDECAR ON" else "TELEMETRY SIDECAR OFF"
        toast(message)
        return message
    }

    internal fun v254StabilizationPolicy(): String =
        v254Text("stabilization_policy", "DEVICE")
            .uppercase(Locale.US)
            .let { if (it in setOf("DEVICE", "ON", "OFF")) it else "DEVICE" }

    internal fun v254SetStabilizationPolicy(value: String): String {
        if (recording != null) return "STOP RECORDING BEFORE CHANGING STABILIZATION"
        val policy = value.uppercase(Locale.US).let {
            if (it in setOf("DEVICE", "ON", "OFF")) it else "DEVICE"
        }
        v254PutText("stabilization_policy", policy)
        bindCamera()
        val message = "STABILIZATION • $policy"
        toast(message)
        return message
    }

    internal fun v254WhiteBalanceLabel(): String =
        v244WhiteBalanceLabels[
            v244WhiteBalanceIndex.coerceIn(0, v244WhiteBalanceLabels.lastIndex)
        ]

    internal fun v254SetWhiteBalance(label: String): String {
        v271RememberSettingChange("WHITE BALANCE ${v254WhiteBalanceLabel()}")
        if (recording != null) return "STOP RECORDING BEFORE CHANGING WHITE BALANCE"
        val normalized = label.uppercase(Locale.US)
        val index = v244WhiteBalanceLabels.indexOf(normalized)
        v244WhiteBalanceIndex = if (index >= 0) index else 0
        return v244ApplyCamera2Controls()
    }

    internal fun v254ShutterLabel(): String =
        if (v244ShutterAngle > 0) "${v244ShutterAngle}°" else "AUTO"

    internal fun v254SetShutter(label: String): String {
        v271RememberSettingChange("SHUTTER ${v254ShutterLabel()}")
        if (recording != null) return "STOP RECORDING BEFORE CHANGING SHUTTER"
        val requested = label.filter { it.isDigit() }.toIntOrNull() ?: 0
        v244ShutterAngle = when (requested) {
            45, 90, 144, 180, 270, 360 -> requested
            else -> 0
        }
        return v244ApplyCamera2Controls()
    }

    internal fun supportedManualIsoChoices(): List<Int> =
        if (v244ManualSensorSupported()) v244SupportedIsoValues() else emptyList()

    internal fun v254IsoLabel(): String =
        if (v244Iso > 0) "ISO $v244Iso" else "AUTO"

    internal fun v254SetIso(label: String): String {
        v271RememberSettingChange("ISO ${v254IsoLabel()}")
        if (recording != null) return "STOP RECORDING BEFORE CHANGING ISO"
        if (label.equals("AUTO", true)) {
            v244Iso = 0
            return v244ApplyCamera2Controls()
        }
        if (!v244ManualSensorSupported()) {
            v244Iso = 0
            return "MANUAL ISO NOT SUPPORTED • AUTO KEPT"
        }
        val requested = label.filter { it.isDigit() }.toIntOrNull() ?: 0
        val supported = v244SupportedIsoValues()
        if (supported.isEmpty()) {
            v244Iso = 0
            return "ISO RANGE NOT EXPOSED • AUTO KEPT"
        }
        v244Iso = supported.minByOrNull { kotlin.math.abs(it - requested) } ?: 0
        return v244ApplyCamera2Controls()
    }

    internal fun v254ClipNamingMode(): String =
        v254Text("clip_naming", "REPORT")
            .uppercase(Locale.US)
            .let { if (it in setOf("REPORT", "STORY", "SIMPLE")) it else "REPORT" }

    internal fun v254SetClipNamingMode(value: String): String {
        val mode = value.uppercase(Locale.US).let {
            if (it in setOf("REPORT", "STORY", "SIMPLE")) it else "REPORT"
        }
        v254PutText("clip_naming", mode)
        val message = "CLIP NAMING • $mode"
        toast(message)
        return message
    }

    private fun v254FilePart(value: String, fallback: String): String =
        value
            .trim()
            .uppercase(Locale.US)
            .replace(Regex("[^A-Z0-9_-]+"), "_")
            .trim('_')
            .take(28)
            .ifBlank { fallback }

    private fun v254ClipBaseName(activeReportId: String): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        return when (v254ClipNamingMode()) {
            "STORY" -> {
                val storyPart = v254FilePart(storyId, "FIELD")
                "DU_${storyPart}_${activeReportId}_$stamp"
            }
            "SIMPLE" -> "DU_${activeReportId}_$stamp"
            else ->
                "DEVELOP_UGANDA_V254_${cameraExperienceId}_${activeReportId}_${sceneModes[sceneIndex]}_${lookModes[lookIndex]}_$stamp"
        }
    }

    internal fun v254ShootPreset(): String =
        v254Text("shoot_preset", "CUSTOM").uppercase(Locale.US)

    internal fun v254ApplyShootPreset(label: String): String {
        if (recording != null) return "STOP RECORDING BEFORE CHANGING SHOOT PRESET"
        val preset = label.uppercase(Locale.US)
        fun setIndex(list: List<String>, value: String, current: Int): Int {
            val i = list.indexOf(value)
            return if (i >= 0) i else current
        }
        when (preset) {
            "NEWS" -> {
                sceneIndex = setIndex(sceneModes, "NEWS", sceneIndex)
                lookIndex = setIndex(lookModes, "CLEAN", lookIndex)
                qualityIndex = setIndex(qualityModes, "MASTER UHD", qualityIndex)
                v254PutText("stabilization_policy", "ON")
            }
            "INTERVIEW" -> {
                sceneIndex = setIndex(sceneModes, "INTERVIEW", sceneIndex)
                lookIndex = setIndex(lookModes, "NATURAL", lookIndex)
                qualityIndex = setIndex(qualityModes, "MASTER UHD", qualityIndex)
                v254PutText("stabilization_policy", "OFF")
            }
            "CINEMA" -> {
                sceneIndex = setIndex(sceneModes, "CINEMA", sceneIndex)
                lookIndex = setIndex(lookModes, "CLEAN", lookIndex)
                qualityIndex = setIndex(qualityModes, "MASTER UHD", qualityIndex)
                v254PutText("stabilization_policy", "DEVICE")
            }
            "NIGHT" -> {
                sceneIndex = setIndex(sceneModes, "NIGHT", sceneIndex)
                lookIndex = setIndex(lookModes, "NIGHT", lookIndex)
                qualityIndex = setIndex(qualityModes, "LOW LIGHT", qualityIndex)
                v254PutText("stabilization_policy", "DEVICE")
            }
            "SOCIAL" -> {
                sceneIndex = setIndex(sceneModes, "REPORTER", sceneIndex)
                lookIndex = setIndex(lookModes, "NATURAL", lookIndex)
                qualityIndex = setIndex(qualityModes, "SOCIAL FHD", qualityIndex)
                v254PutText("stabilization_policy", "ON")
            }
            else -> {
                v254PutText("shoot_preset", "CUSTOM")
                return "SHOOT PRESET • CUSTOM"
            }
        }
        v244ShutterAngle = 0
        v244Iso = 0
        v244WhiteBalanceIndex = 0
        v254PutText("shoot_preset", preset)
        applyScenePreset()
        refreshHud()
        bindCamera()
        val message = "SHOOT PRESET • $preset"
        toast(message)
        return message
    }

    internal fun v254AudioStatus(): String {
        val level = (audioAmplitude.coerceIn(0.0, 1.0) * 100.0).roundToInt()
        val peak = (audioPeakAmplitude.coerceIn(0.0, 1.0) * 100.0).roundToInt()
        return "AUDIO • ${audioGuardLabel()} • LEVEL ${level}% • PEAK ${peak}%"
    }

    internal fun v254FieldCapacity(): String {
        val bat = batteryPct()?.let { "$it%" } ?: "--"
        val free = freeStorageGb()?.let { "${it}GB" } ?: "--"
        return "BAT $bat • FREE $free • THERM ${thermalStateLabel()} • ${v254AudioStatus()} • ${estimatedRecordingTimeText()}"
    }

    internal fun v254ResetFieldControls(): String {
        if (recording != null) return "STOP RECORDING BEFORE RESETTING V254 SETTINGS"
        v254Prefs().edit().clear().apply()
        v244ShutterAngle = 0
        v244Iso = 0
        v244WhiteBalanceIndex = 0
        updateAudioGuard()
        applyScenePreset()
        refreshHud()
        bindCamera()
        val message = "V254 FIELD SETTINGS RESET • SAFE DEFAULTS"
        toast(message)
        return message
    }

    private fun cycleScene() {
        v271RememberSettingChange("SCENE ${sceneModes[sceneIndex]}")
        if (recording != null) {
            toast(
                "Stop recording before changing scene"
            )
            return
        }

        sceneIndex =
            (sceneIndex + 1) %
                sceneModes.size

        applyScenePreset()
        refreshHud()
    }

    private fun cycleLook() {
        v271RememberSettingChange("LOOK ${lookModes[lookIndex]}")
        lookIndex =
            (lookIndex + 1) %
                lookModes.size

        refreshHud()
    }

    private fun cycleQuality() {
        if (recording != null) {
            toast(
                "Stop recording before changing format"
            )
            return
        }

        val v245MasterModes = listOf("MASTER UHD", "UHD 60", "MASTER HDR")
        val v245CurrentName = qualityModes.getOrNull(qualityIndex) ?: "MASTER UHD"
        val v245Current = v245MasterModes.indexOf(v245CurrentName).takeIf { it >= 0 } ?: 0
        val v245Next = v245MasterModes[(v245Current + 1) % v245MasterModes.size]
        qualityIndex = qualityModes.indexOf(v245Next).takeIf { it >= 0 } ?: qualityIndex

        refreshHud()
        bindCamera()
    }

    private fun cycleCaptureMode() {
        if (recording != null) {
            toast(
                "Stop recording before changing capture mode"
            )
            return
        }

        captureModeIndex =
            (captureModeIndex + 1) %
                captureModes.size

        refreshHud()
        bindCamera()
    }

    private fun qualityDeckLabel(): String {
        return when (
            qualityModes[
                qualityIndex
            ]
        ) {
            "SOCIAL FHD" -> "1080 SOCIAL"
            "SOCIAL 60" -> "1080 60"
            "MASTER UHD" -> "4K MASTER"
            "UHD 60" -> "4K 60"
            "MASTER HDR" -> "4K HDR"
            "SOCIAL HDR" -> "1080 HDR"
            "ACTION STAB" -> "ACTION"
            "ACTION 60" -> "ACTION 60"
            "LOW LIGHT" -> "NIGHT VIDEO"
            "FAST HD" -> "HD FAST"
            else -> "AUTO"
        }
    }

    private fun targetVideoBitrate(): Int {
        additiveModeProfile()?.let { profile ->
            return requireNotNull(profile.targetBitrateBps) {
                "${profile.page} has no capture bitrate profile"
            }
        }

        val base = when (
            qualityModes[
                qualityIndex
            ]
        ) {
            "SOCIAL FHD" -> 24_000_000
            "SOCIAL 60" -> 42_000_000
            "MASTER UHD" -> 64_000_000
            "UHD 60" -> 90_000_000
            "MASTER HDR" -> 72_000_000
            "SOCIAL HDR" -> 34_000_000
            "ACTION STAB" -> 30_000_000
            "ACTION 60" -> 48_000_000
            "LOW LIGHT" -> 28_000_000
            "FAST HD" -> 12_000_000
            else -> 24_000_000
        }
        return v257ApplyBitrate(base)
    }

    private fun requestedVideoFps(): Int = if (nightRate.bound) 30 else masterVideo.format?.hz ?: resolution.fps ?: profileVideoFps()

    private fun profileVideoFps(): Int {
        if (mainControlsEnabled()) proFps?.let { return it }
        if (isTikTokCam()) return tikTokPrefs.getInt("target", 30)
        additiveModeProfile()?.let { profile ->
            return if (
                profile.page == DevelopUgandaCameraPage.INTERVIEW &&
                ambientLux?.let { it < 100f } == true
            ) 30 else requireNotNull(profile.frameRate) {
                "${profile.page} has no capture frame-rate profile"
            }
        }

        return when (
            qualityModes[
                qualityIndex
            ]
        ) {
            "SOCIAL 60",
            "UHD 60",
            "ACTION 60" -> 60
            "LOW LIGHT" -> 0
            else -> 30
        }
    }

    private fun wantsVideoHdr() = resolution.requestedHdr(legacyWantsVideoHdr())
    private fun legacyWantsVideoHdr(): Boolean {
        return qualityModes[
            qualityIndex
        ] in
            setOf(
                "MASTER HDR",
                "SOCIAL HDR"
            )
    }

    private fun wantsVideoStabilization(): Boolean {
        if(vision101!=null)when(Main13.mode(this)){
            1,2,8->return false
            in 3..7,9->return true
        }
        // New portrait pages request the device's stabilization path when it
        // is exposed. Existing experiences keep their exact V254 policy.
        if (isAdditiveCameraPage()) {
            return true
        }

        return when (v254StabilizationPolicy()) {
            "ON" -> true
            "OFF" -> false
            else -> when (
                qualityModes[
                    qualityIndex
                ]
            ) {
                "SOCIAL FHD",
                "ACTION STAB",
                "ACTION 60",
                "LOW LIGHT" -> true
                else -> false
            }
        }
    }

    private fun reportCameraPrefsName(): String {
        return "develop_uganda_report_camera_" +
            cameraExperienceId.lowercase(
                Locale.US
            )
    }

    private fun cameraExperienceDisplayName(): String {
        additiveModeProfile()?.let { profile ->
            return profile.displayName
        }

        return when (cameraExperienceId) {
            "V205_FOCUS" ->
                "V205 • PEOPLE FOCUS"
            "V206_METER" ->
                "V206 • SUBJECT METERING"
            "V207_HORIZON" ->
                "V207 • BUILDINGS & LEVEL"
            "V208_STEADY" ->
                "V208 • WALK & ACTION STEADY"
            "V209_NIGHT" ->
                "V209 • NIGHT & LOW LIGHT"
            "V210_ALL_PRO" ->
                "V210 • EVERYDAY PRO"
            "V211_AUDIO" ->
                "V211 • INTERVIEW AUDIO"
            "V212_VERIFIED" ->
                "V212 • VERIFIED REPORT"
            "V213_THERMAL" ->
                "V213 • LONG RECORD SAFE"
            "V214_SIGNATURE" ->
                "V214 • CINEMATIC LOOKS"
            "V215_AUTO" ->
                "V215 • SMART AUTO"
            "V222_SOCIAL" ->
                "V222 • SOCIAL MEDIA CAM"
            else ->
                "V210 • EVERYDAY PRO"
        }
    }

    private fun cameraExperienceShortLabel(): String {
        return cameraExperienceDisplayName()
            .removeSuffix(
                " CAMERA"
            )
    }

    private fun cameraExperienceInstruction(): String {
        additiveModeProfile()?.let { profile ->
            return profile.instruction
        }

        return when (cameraExperienceId) {
            "V205_FOCUS" ->
                "PEOPLE • PORTRAITS • INTERVIEWS • TAP AF • HOLD AF LOCK"
            "V206_METER" ->
                "BACKLIGHT • WINDOWS • FACES • HOLD AF+AE+AWB METERING"
            "V207_HORIZON" ->
                "BUILDINGS • ROOMS • HORIZONS • KEEP LEVEL GUIDE GREEN"
            "V208_STEADY" ->
                "WALKING • VEHICLES • ACTION • STABILIZATION WHEN SUPPORTED"
            "V209_NIGHT" ->
                "NIGHT • DARK INDOOR • LUX-DRIVEN LOW-LIGHT PROFILE"
            "V210_ALL_PRO" ->
                "EVERYDAY • NEWS • TRAVEL • ALL PRO TOOLS TOGETHER"
            "V211_AUDIO" ->
                "INTERVIEW • SPEECH • EVENTS • WATCH MIC GOOD/HOT/CLIP RISK"
            "V212_VERIFIED" ->
                "EVIDENCE • SITE REPORTS • INCIDENTS • TELEMETRY + INTEGRITY"
            "V213_THERMAL" ->
                "LONG RECORDINGS • HOT CONDITIONS • THERMAL SAFE FALLBACK"
            "V214_SIGNATURE" ->
                "CINEMATIC • PEOPLE • TRAVEL • HDR/WARM WITH DEVICE FALLBACK"
            "V215_AUTO" ->
                "QUICK SHOOTING • AUTO CHOOSES LOW-LIGHT/ACTION/60/BALANCED"
            "V222_SOCIAL" ->
                "RECORD → AUTO OPTIMIZE → SM POSTS • 9:16 • SOCIAL FHD • ORIGINAL + SOCIAL COPY"
            else ->
                "ALL PRO CAMERA TOOLS"
        }
    }


    private fun cameraExperienceBestFor(): String {
        additiveModeProfile()?.let { profile ->
            return profile.bestFor
        }

        return when (cameraExperienceId) {
            "V205_FOCUS" ->
                "PEOPLE / PORTRAITS / INTERVIEWS"
            "V206_METER" ->
                "BACKLIT FACES / WINDOWS / MIXED LIGHT"
            "V207_HORIZON" ->
                "BUILDINGS / ROOMS / LANDSCAPES"
            "V208_STEADY" ->
                "WALKING / VEHICLES / ACTION"
            "V209_NIGHT" ->
                "NIGHT / DARK INDOOR / STREETS"
            "V210_ALL_PRO" ->
                "EVERYDAY / NEWS / TRAVEL"
            "V211_AUDIO" ->
                "INTERVIEWS / SPEECH / EVENTS"
            "V212_VERIFIED" ->
                "SITE REPORTS / INCIDENTS / EVIDENCE"
            "V213_THERMAL" ->
                "LONG RECORDINGS / HOT CONDITIONS"
            "V214_SIGNATURE" ->
                "CINEMATIC / PEOPLE / TRAVEL"
            "V215_AUTO" ->
                "QUICK SHOOTING / WHEN UNSURE"
            "V222_SOCIAL" ->
                "TIKTOK / REELS / SHORTS / SOCIAL POSTS"
            else ->
                "EVERYDAY PROFESSIONAL CAPTURE"
        }
    }

    private fun cameraExperienceAccentColor(): Int {
        additiveModeProfile()?.let { profile ->
            return profile.chromeAccentColor
        }

        return when (cameraExperienceId) {
            "V205_FOCUS" -> DevelopUgandaFivemods8Theme.accent
            "V206_METER" -> DevelopUgandaFivemods8Theme.accent
            "V207_HORIZON" -> DevelopUgandaFivemods8Theme.contentDim
            "V208_STEADY" -> DevelopUgandaFivemods8Theme.accent
            "V209_NIGHT" -> DevelopUgandaFivemods8Theme.accent
            "V210_ALL_PRO" -> DevelopUgandaFivemods8Theme.accent
            "V211_AUDIO" -> DevelopUgandaFivemods8Theme.accent
            "V212_VERIFIED" -> DevelopUgandaFivemods8Theme.accent
            "V213_THERMAL" -> DevelopUgandaFivemods8Theme.accent
            "V214_SIGNATURE" -> DevelopUgandaFivemods8Theme.accent
            "V215_AUTO" -> DevelopUgandaFivemods8Theme.accent
            "V222_SOCIAL" -> DevelopUgandaFivemods8Theme.accent
            else -> DevelopUgandaFivemods8Theme.accent
        }
    }

    private fun applyIndependentCameraDefaultsIfNeeded() {
        val prefs =
            duSharedPreferences(
                reportCameraPrefsName(),
                Context.MODE_PRIVATE
            )

        if (
            prefs.getBoolean(
                "experience_initialized",
                false
            )
        ) {
            return
        }

        fun quality(value: String) {
            val index = qualityModes.indexOf(value)
            if (index >= 0) qualityIndex = index
        }

        fun look(value: String) {
            val index = lookModes.indexOf(value)
            if (index >= 0) lookIndex = index
        }

        fun scene(value: String) {
            val index = sceneModes.indexOf(value)
            if (index >= 0) sceneIndex = index
        }

        val additiveProfile = additiveModeProfile()

        if (additiveProfile != null) {
            quality(additiveProfile.qualityName)
            scene(additiveProfile.sceneName)
            look(additiveProfile.lookName)
            reportHudSizeIndex = 0
            reportHudContrastIndex = 1
            reportHudBackingIndex = 1
            autoDirectorEnabled = false
        } else when (cameraExperienceId) {
            "V205_FOCUS" -> {
                quality("SOCIAL FHD")
                scene("INTERVIEW")
                look("CLEAN")
            }
            "V206_METER" -> {
                quality("SOCIAL FHD")
                scene("REPORTER")
                look("NATURAL")
            }
            "V207_HORIZON" -> {
                quality("SOCIAL FHD")
                scene("OUTDOOR")
                look("NATURAL")
            }
            "V208_STEADY" -> {
                quality("ACTION STAB")
                scene("DOCUMENTARY")
                look("CLEAN")
            }
            "V209_NIGHT" -> {
                quality("LOW LIGHT")
                scene("NIGHT")
                look("NIGHT")
            }
            "V210_ALL_PRO" -> {
                quality("SOCIAL FHD")
                scene("REPORTER")
                look("CLEAN")
            }
            "V211_AUDIO" -> {
                quality("SOCIAL FHD")
                scene("INTERVIEW")
                look("CLEAN")
            }
            "V212_VERIFIED" -> {
                quality("SOCIAL FHD")
                scene("NEWS")
                look("NATURAL")
            }
            "V213_THERMAL" -> {
                quality("SOCIAL FHD")
                scene("REPORTER")
                look("CLEAN")
            }
            "V214_SIGNATURE" -> {
                quality("SOCIAL HDR")
                scene("CINEMA")
                look("WARM")
            }
            "V215_AUTO" -> {
                quality("SOCIAL FHD")
                scene("REPORTER")
                look("CLEAN")
                autoDirectorEnabled = true
            }
            "V222_SOCIAL" -> {
                quality("SOCIAL FHD")
                scene("REPORTER")
                look("CLEAN")
                reportHudSizeIndex = 0
                reportHudContrastIndex = 1
                reportHudBackingIndex = 1
                reportDisplayMode = "SOCIAL POST"
                autoDirectorEnabled = false
            }
        }

        prefs.edit()
            .putBoolean(
                "experience_initialized",
                true
            )
            .apply()

        saveReportCameraPreferences()
    }

    private fun applyIndependentCameraExperienceUi() {
        if (::cameraExperienceBannerView.isInitialized) {
            cameraExperienceBannerView.text =
                "${cameraExperienceDisplayName()}\nBEST FOR • ${cameraExperienceBestFor()}\n${cameraExperienceInstruction()}"
            cameraExperienceBannerView.setTextColor(
                cameraExperienceAccentColor()
            )
        }

        val mutedAlpha = 0.36f

        if (::horizonGuardView.isInitialized) {
            horizonGuardView.alpha =
                if (
                    cameraExperienceId in setOf(
                        "V207_HORIZON",
                        "V210_ALL_PRO",
                        "V212_VERIFIED",
                        "V215_AUTO"
                    )
                ) 1f else mutedAlpha
        }

        if (::motionGuardView.isInitialized) {
            motionGuardView.alpha =
                if (
                    cameraExperienceId in setOf(
                        "V208_STEADY",
                        "V210_ALL_PRO",
                        "V212_VERIFIED",
                        "V215_AUTO"
                    )
                ) 1f else mutedAlpha
        }

        if (::lightAdvisorView.isInitialized) {
            lightAdvisorView.alpha =
                if (
                    cameraExperienceId in setOf(
                        "V209_NIGHT",
                        "V210_ALL_PRO",
                        "V212_VERIFIED",
                        "V215_AUTO"
                    )
                ) 1f else mutedAlpha
        }

        if (::audioGuardView.isInitialized) {
            audioGuardView.alpha =
                if (
                    cameraExperienceId in setOf(
                        "V211_AUDIO",
                        "V210_ALL_PRO",
                        "V212_VERIFIED"
                    )
                ) 1f else mutedAlpha
        }

        if (::thermalGuardView.isInitialized) {
            thermalGuardView.alpha =
                if (
                    cameraExperienceId in setOf(
                        "V213_THERMAL",
                        "V210_ALL_PRO",
                        "V212_VERIFIED",
                        "V215_AUTO"
                    )
                ) 1f else mutedAlpha
        }

        if (::autoDirectorButton.isInitialized) {
            autoDirectorButton.alpha =
                if (
                    cameraExperienceId ==
                        "V215_AUTO"
                ) 1f else 0.64f
        }
    }

    private fun autoDirectorSuggestedMode(): Pair<String, String> {
        if (
            isThermalSevereOrWorse()
        ) {
            return Pair(
                "SOCIAL FHD",
                "THERMAL SAFE"
            )
        }

        val lux =
            ambientLux

        if (
            lux != null &&
            lux < 25f
        ) {
            return Pair(
                "LOW LIGHT",
                "DARK SCENE"
            )
        }

        if (
            cameraShakeScore > 22f &&
            (
                lux == null ||
                lux >= 100f
            )
        ) {
            return Pair(
                "ACTION STAB",
                "HANDHELD MOTION"
            )
        }

        if (
            lux != null &&
            lux >= 500f &&
            cameraShakeScore <= 8f
        ) {
            return Pair(
                "SOCIAL 60",
                "BRIGHT + STEADY"
            )
        }

        return Pair(
            "SOCIAL FHD",
            "BALANCED"
        )
    }

    private fun autoDirectorStateText(): String {
        if (!autoDirectorEnabled) {
            return "AUTO MANUAL"
        }

        val suggestion =
            autoDirectorSuggestedMode()

        return "AUTO ${suggestion.first} • ${suggestion.second}"
    }

    private fun toggleAutoDirector() {
        if (
            recording != null
        ) {
            toast(
                "Stop recording before changing Auto Director"
            )
            return
        }

        autoDirectorEnabled =
            !autoDirectorEnabled

        autoDirectorButton.text =
            "AUTO DIRECTOR ▾\n" +
                if (
                    autoDirectorEnabled
                ) {
                    "ON"
                } else {
                    "OFF"
                }

        autoDirectorButton.isSelected =
            autoDirectorEnabled

        autoDirectorReason =
            if (
                autoDirectorEnabled
            ) {
                autoDirectorSuggestedMode().second
            } else {
                "MANUAL"
            }

        saveReportCameraPreferences()

        toast(
            if (
                autoDirectorEnabled
            ) {
                "AUTO DIRECTOR ON • ${autoDirectorStateText()}"
            } else {
                "AUTO DIRECTOR OFF • manual camera mode"
            }
        )

        if (
            autoDirectorEnabled
        ) {
            applyAutoDirectorIfNeeded(
                force = true
            )
        }
    }

    private fun applyAutoDirectorIfNeeded(
        force: Boolean = false
    ) {
        if (
            !autoDirectorEnabled ||
            recording != null
        ) {
            return
        }

        val (targetMode, reason) =
            autoDirectorSuggestedMode()

        autoDirectorReason =
            reason

        val now =
            SystemClock.elapsedRealtime()

        if (
            !force &&
            now - autoDirectorLastSwitchMs < 3500L
        ) {
            return
        }

        val targetIndex =
            qualityModes.indexOf(
                targetMode
            )

        if (
            targetIndex < 0 ||
            targetIndex == qualityIndex
        ) {
            return
        }

        qualityIndex =
            targetIndex

        autoDirectorLastSwitchMs =
            now

        if (
            ::qualityButton.isInitialized
        ) {
            qualityButton.text =
                "FORMAT ▾\n${qualityDeckLabel()}"
        }

        saveReportCameraPreferences()

        toast(
            "AUTO DIRECTOR • $targetMode • $reason"
        )

        bindCamera()
    }

    private fun previewLookTintColor(): Int {
        // Very low alpha on purpose: this is an operator preview cue.
        // The recorded creative look is still produced by drawCreativeLook().
        return when (
            lookModes[
                lookIndex
            ]
        ) {
            "WARM" ->
                0x10FF8A3D.toInt()

            "COOL" ->
                0x10007AFF.toInt()

            "TEAL" ->
                0x1000A7A0.toInt()

            "GOLD" ->
                0x10D6A83A.toInt()

            "SOFT" ->
                0x0CF0D8D0.toInt()

            "SUNSET" ->
                0x10E06A46.toInt()

            "BLUE HOUR" ->
                0x102F5FA8.toInt()

            "NIGHT" ->
                Color.TRANSPARENT

            "MONO" ->
                0x0D707070.toInt()

            "NATURAL" ->
                0x0600A070.toInt()

            else ->
                Color.TRANSPARENT
        }
    }

    private fun reportModeAccentColor(): Int {
        return when (
            qualityModes[
                qualityIndex
            ]
        ) {
            "SOCIAL FHD" ->
                DevelopUgandaFivemods8Theme.accent

            "SOCIAL 60" ->
                DevelopUgandaFivemods8Theme.accent

            "SOCIAL HDR" ->
                DevelopUgandaFivemods8Theme.accent

            "MASTER UHD" ->
                DevelopUgandaFivemods8Theme.accent

            "UHD 60" ->
                DevelopUgandaFivemods8Theme.accent

            "MASTER HDR" ->
                DevelopUgandaFivemods8Theme.accent

            "ACTION STAB" ->
                DevelopUgandaFivemods8Theme.contentDim

            "ACTION 60" ->
                DevelopUgandaFivemods8Theme.accent

            "LOW LIGHT" ->
                DevelopUgandaFivemods8Theme.record

            "FAST HD" ->
                DevelopUgandaFivemods8Theme.contentDim

            else ->
                DevelopUgandaFivemods8Theme.accent
        }
    }

    private fun reportModePurposeLabel(): String {
        return when (
            qualityModes[
                qualityIndex
            ]
        ) {
            "SOCIAL FHD" ->
                "SOCIAL MASTER"

            "SOCIAL 60" ->
                "SMOOTH SOCIAL"

            "SOCIAL HDR" ->
                "SOCIAL HDR"

            "MASTER UHD" ->
                "4K MASTER"

            "UHD 60" ->
                "4K MOTION"

            "MASTER HDR" ->
                "HDR MASTER"

            "ACTION STAB" ->
                "STABLE ACTION"

            "ACTION 60" ->
                "FAST ACTION"

            "LOW LIGHT" ->
                "LOW LIGHT"

            "FAST HD" ->
                "FAST DELIVERY"

            else ->
                "CAMERA MODE"
        }
    }

    private fun updateReportModePreviewTuning() {
        if (
            ::previewModeToneView.isInitialized
        ) {
            previewModeToneView.setBackgroundColor(
                previewLookTintColor()
            )
        }

        if (
            ::previewTagView.isInitialized
        ) {
            previewTagView.setTextColor(
                reportModeAccentColor()
            )

            previewTagView.text =
                "${sceneTag()} • ${reportModePurposeLabel()} • ${lookModes[lookIndex]} • V221"
        }
    }

    private fun thermalStateLabel(): String {
        if (
            Build.VERSION.SDK_INT <
                Build.VERSION_CODES.Q
        ) {
            return "UNAVAILABLE"
        }

        return when (
            thermalStatus
        ) {
            PowerManager.THERMAL_STATUS_NONE ->
                "NORMAL"

            PowerManager.THERMAL_STATUS_LIGHT ->
                "LIGHT"

            PowerManager.THERMAL_STATUS_MODERATE ->
                "MODERATE"

            PowerManager.THERMAL_STATUS_SEVERE ->
                "SEVERE"

            PowerManager.THERMAL_STATUS_CRITICAL ->
                "CRITICAL"

            PowerManager.THERMAL_STATUS_EMERGENCY ->
                "EMERGENCY"

            PowerManager.THERMAL_STATUS_SHUTDOWN ->
                "SHUTDOWN"

            else ->
                "UNKNOWN"
        }
    }

    private fun isThermalSevereOrWorse(): Boolean {
        return (
            Build.VERSION.SDK_INT >=
                Build.VERSION_CODES.Q &&
            thermalStatus >=
                PowerManager.THERMAL_STATUS_SEVERE
            )
    }

    private fun updateThermalGuard() {
        if (
            !::thermalGuardView.isInitialized
        ) {
            return
        }

        // The FIVEMODS 12 strip already reports the measured thermal state and
        // warning count. A second centre-screen pill is duplicate information.
        thermalGuardView.visibility = View.GONE
    }

    private fun applyThermalSafeProfileIfNeeded() {
        if (v255ThermalPolicy() != "AUTO SAFE") {
            return
        }

        if (
            !isThermalSevereOrWorse() ||
            recording !=
                null
        ) {
            return
        }

        val current =
            qualityModes[
                qualityIndex
            ]

        val highDemand =
            current in
                setOf(
                    "MASTER UHD",
                    "UHD 60",
                    "MASTER HDR",
                    "SOCIAL HDR",
                    "ACTION 60"
                )

        if (!highDemand) {
            return
        }

        val safeIndex =
            qualityModes.indexOf(
                "SOCIAL FHD"
            )

        if (
            safeIndex >=
                0 &&
            safeIndex !=
                qualityIndex
        ) {
            qualityIndex =
                safeIndex

            if (
                ::qualityButton.isInitialized
            ) {
                qualityButton.text =
                    "FORMAT ▾\n${qualityDeckLabel()}"
            }

            toast(
                "THERMAL ${thermalStateLabel()} • switched to SOCIAL FHD"
            )
        }
    }

    private fun verifiedCameraStateText(): String {
        val rollText =
            phoneRollDeg?.let {
                String.format(
                    Locale.US,
                    "%+.1f°",
                    it
                )
            } ?: "--"

        val luxText =
            ambientLux?.let {
                String.format(
                    Locale.US,
                    "%.0fLUX",
                    it
                )
            } ?: "--"

        return buildString {
            append("V216 VERIFIED")
            append(" • ")
            append(qualityDeckLabel())
            append(" • ")
            append(
                reportModePurposeLabel()
            )
            append(" • LOOK ")
            append(
                lookModes[
                    lookIndex
                ]
            )
            append(" • ")
            append(activeVideoFpsLabel)
            append(" • ")
            append(activeVideoStabilizationLabel)
            append(" • ")
            append(activeVideoDynamicRangeLabel)
            append(" • ")
            append(focusAssistLabel())
            append(" • H ")
            append(rollText)
            append(" • ")
            append(motionGuardLabel())
            append(" • ")
            append(ambientLightLabel())
            append(" ")
            append(luxText)
            append(" • AUDIO ")
            append(audioGuardLabel())
            append(" • THERMAL ")
            append(
                thermalStateLabel()
            )
            append(" • ")
            append(
                autoDirectorStateText()
            )
            append(" • CAMERA ")
            append(
                cameraExperienceShortLabel()
            )
        }
    }

    private fun socialCameraStatus(): String {
        return buildString {
            append("CREATOR ENGINE • ")
            append(coreDeliveredProfileLabel)
            append(" • ")
            append(activeVideoFpsLabel)
            append(" • ")
            append(activeVideoStabilizationLabel)
            append(" • ")
            append(activeVideoDynamicRangeLabel)
            append(" • ")
            append(activeVideoAspectLabel)
            append(" • ")
            append(coreDisplayedBitrate() / 1_000_000)
            append("Mbps DEVICE TARGET")
            append(" • TAP AF")
            append(" • HOLD AF+AE+AWB METER")
            append(" • HORIZON GUARD")
            append(" • STEADYSHOT ")
            append(
                motionGuardLabel()
            )
            append(" • ")
            append(
                ambientLightRecommendation()
            )
            append(" • AUDIO ")
            append(
                audioGuardLabel()
            )
        }
    }

    private fun sceneTag(): String {
        if (reportDisplayMode == "LIVE EFFECT") {
            return "LIVE EFFECT"
        }

        return when (
            sceneModes[
                sceneIndex
            ]
        ) {
            "NEWS" -> "NEWS DESK"
            "CINEMA" -> "CINEMA UNIT"
            "MOVIE" -> "MOVIE UNIT"
            "OUTDOOR" -> "OUTDOOR UNIT"
            "INDOOR" -> "INTERIOR UNIT"
            "NIGHT" -> "NIGHT DESK"
            "INTERVIEW" -> "INTERVIEW UNIT"
            "DOCUMENTARY" -> "DOCUMENTARY UNIT"
            else -> "FIELD REPORT"
        }
    }

    private fun buildQualityOrder(): List<Quality> {
        additiveModeProfile()?.let {
            // The three delivery pages request a portrait 1080 master first.
            // Fallback order is kept local to them; no existing experience
            // changes its quality negotiation.
            return listOf(
                Quality.FHD,
                Quality.HD,
                Quality.UHD
            )
        }

        return when (
                qualityModes[
                    qualityIndex
                ]
            ) {
                // UHD master presets prefer a supported UHD stream. An explicit lens resolution still wins.
                "MASTER UHD",
                "UHD 60",
                "MASTER HDR" ->
                    listOf(
                        Quality.UHD,
                        Quality.QHD,
                        Quality.FHD,
                        Quality.HD
                    )

                "SOCIAL HDR" ->
                    listOf(
                        Quality.FHD,
                        Quality.UHD,
                        Quality.HD
                    )

                "FAST HD" ->
                    listOf(
                        Quality.HD,
                        Quality.FHD,
                        Quality.UHD
                    )

                else ->
                    listOf(
                        Quality.FHD,
                        Quality.UHD,
                        Quality.HD
                    )
            }
    }

    private fun buildQualitySelector(): QualitySelector {
        return QualitySelector
            .fromOrderedList(
                buildQualityOrder(),
                FallbackStrategy
                    .lowerQualityOrHigherThan(
                        Quality.HD
                    )
            )
    }

    private fun coreQualityLabel(quality: Quality): String = when {
        quality == Quality.UHD -> "4K"
        quality == Quality.QHD -> "1440p"
        quality == Quality.FHD -> "1080"
        quality == Quality.HD -> "720"
        else -> "DEVICE"
    }

    /**
     * Convert the existing SAFE / STANDARD / HIGH / MAX UI policy into a real
     * CameraX encoder target that remains sensible for the delivered profile.
     * CameraX/codec may still choose a device-specific throughput.
     */
    private fun coreBitrateFor(quality: Quality): Int {
        if (mainControlsEnabled()) proMbps?.let { return it * 1_000_000 }
        val requested = targetVideoBitrate()
        additiveModeProfile()?.let {
            return when {
                quality == Quality.FHD -> requested
                quality == Quality.HD -> requested.coerceIn(5_000_000, 14_000_000)
                quality == Quality.UHD -> requested.coerceIn(18_000_000, 45_000_000)
                else -> requested.coerceIn(4_000_000, 24_000_000)
            }
        }

        return when {
            quality == Quality.UHD -> requested.coerceIn(18_000_000, 45_000_000)
            quality == Quality.FHD -> requested.coerceIn(16_000_000, 24_000_000)
            quality == Quality.HD -> requested.coerceIn(5_000_000, 14_000_000)
            else -> requested.coerceIn(4_000_000, 24_000_000)
        }
    }

    private fun coreDisplayedBitrate(): Int =
        coreDeliveredBitrateBps.takeIf { it > 0 } ?: targetVideoBitrate()

    private fun applyScenePreset() {
        // Scene selection leaves the last deliberately selected exposure compensation intact.
        sceneExposureTarget=exposureControl.ev
        if (
            ::exposureSeek.isInitialized
        ) {
            val range =
                camera?.cameraInfo?.exposureState
                    ?.takeIf { it.isExposureCompensationSupported }
                    ?.exposureCompensationRange
            if (range != null) {
                exposureSeek.max =
                    (range.upper - range.lower).coerceAtLeast(1)
                exposureSeek.progress =
                    (sceneExposureTarget - range.lower)
                        .coerceIn(0, exposureSeek.max)
            }
        }
    }

    private fun drawCreativeLook(
        canvas: Canvas,
        width: Float,
        height: Float
    ) {
        val color: Int =
            when (
                lookModes[
                    lookIndex
                ]
            ) {
                "NATURAL" ->
                    0x06FFF4E8

                "WARM" ->
                    0x0DFF8A45

                "COOL" ->
                    0x0C2F72FF

                "TEAL" ->
                    0x0D00A7A1

                "GOLD" ->
                    0x0EF2B43C

                "SOFT" ->
                    0x08FFFFFF

                "SUNSET" ->
                    0x10FF7040

                "BLUE HOUR" ->
                    0x102D62C7

                "NIGHT" ->
                    0x14092346

                "MONO" ->
                    0x12000000

                else ->
                    Color.TRANSPARENT
            }

        if (
            color ==
            Color.TRANSPARENT
        ) {
            return
        }

        val grade = Paint(
            Paint.ANTI_ALIAS_FLAG
        ).apply {
            this.color = color
        }

        canvas.drawRect(
            0f,
            0f,
            width,
            height,
            grade
        )
    }

    private fun writeTelemetry() {
        val now = System.currentTimeMillis()
        val elapsed = if (recStarted == 0L) {
            0L
        } else {
            now - recStarted
        }

        val wx = weather.latest

        telemetryRecorder.add(
            TelemetrySample(
                elapsedMs = elapsed,
                timestampIso = Instant.ofEpochMilli(now).toString(),
                timezone = ZoneId.systemDefault().id,
                latitude = lat,
                longitude = lon,
                altitudeM = alt,
                accuracyM = accuracy,
                headingDeg = heading,
                speedKmh = speedKmh,
                placeName = placeName,
                temperatureC = wx.temperatureC,
                condition = wx.condition,
                humidityPct = wx.humidityPct,
                windKmh = wx.windKmh,
                windDirectionDeg = wx.windDirectionDeg,
                networkType = networkType(),
                estimatedUploadKbps = estimatedUploadKbps,
                droppedFrames = 0L,
                batteryPct = batteryPct(),
                freeStorageGb = freeStorageGb()
            )
        )
    }

    private fun locationOverlay(): String {
        val b = StringBuilder(placeName)

        if (lat != null && lon != null) {
            b.append(
                String.format(
                    Locale.US,
                    " • LAT %.5f LON %.5f",
                    lat,
                    lon
                )
            )
        }

        if (alt != null) {
            b.append(
                String.format(
                    Locale.US,
                    " • ALT %.0fm",
                    alt
                )
            )
        }

        if (accuracy != null) {
            b.append(
                String.format(
                    Locale.US,
                    " • GPS ±%.0fm",
                    accuracy
                )
            )
        }

        if (heading != null) {
            b.append(
                String.format(
                    Locale.US,
                    " • HDG %.0f°",
                    heading
                )
            )
        }

        if (speedKmh != null) {
            b.append(
                String.format(
                    Locale.US,
                    " • SPD %.1fkm/h",
                    speedKmh
                )
            )
        }

        return b.toString()
    }

    private fun weatherOverlay(): String {
        val wx = weather.latest

        return buildString {
            append("WX ")

            if (wx.temperatureC != null) {
                append(
                    String.format(
                        Locale.US,
                        "%.1f°C",
                        wx.temperatureC
                    )
                )
            } else {
                append("--")
            }

            append(" • ${wx.condition}")

            if (wx.humidityPct != null) {
                append(" • RH ${wx.humidityPct}%")
            }

            if (wx.windKmh != null) {
                append(
                    String.format(
                        Locale.US,
                        " • WIND %.1fkm/h",
                        wx.windKmh
                    )
                )
            }

            if (wx.windDirectionDeg != null) {
                append(
                    String.format(
                        Locale.US,
                        " %.0f°",
                        wx.windDirectionDeg
                    )
                )
            }
        }
    }

    private fun systemOverlay(): String {
        val net = networkType()
        val uplink =
            estimatedUploadKbps?.let {
                "UP~${it}kbps"
            } ?: "UP~--"

        return "NET $net • $uplink" +
            " • BAT ${batteryPct() ?: "--"}%" +
            " • FREE ${freeStorageGb() ?: "--"}GB"
    }

    private fun networkType(): String {
        val cm = getSystemService(
            Context.CONNECTIVITY_SERVICE
        ) as ConnectivityManager

        val n = cm.activeNetwork ?: return "OFFLINE"
        val caps = cm.getNetworkCapabilities(n)
            ?: return "OFFLINE"

        estimatedUploadKbps =
            caps.linkUpstreamBandwidthKbps
                .takeIf { it > 0 }

        return when {
            caps.hasTransport(
                NetworkCapabilities.TRANSPORT_WIFI
            ) -> "WiFi"

            caps.hasTransport(
                NetworkCapabilities.TRANSPORT_CELLULAR
            ) -> "CELL"

            caps.hasTransport(
                NetworkCapabilities.TRANSPORT_ETHERNET
            ) -> "ETH"

            else -> "NET"
        }
    }

    private fun batteryPct(): Int? {
        val bm = getSystemService(
            BATTERY_SERVICE
        ) as BatteryManager

        return bm.getIntProperty(
            BatteryManager.BATTERY_PROPERTY_CAPACITY
        ).takeIf { it >= 0 }
    }

    private fun freeStorageGb(): Long? {
        return try {
            StatFs(
                Environment.getExternalStorageDirectory().path
            ).availableBytes / (
                1024L * 1024L * 1024L
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun tc(): String {
        if (v256TimecodeModeState == "TIME OF DAY") {
            return SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        }

        val ms = when (v256TimecodeModeState) {
            "FREE RUN" -> (SystemClock.elapsedRealtime() - v256FreeRunAnchorRealtime).coerceAtLeast(0L)
            else -> if (recStarted == 0L) 0L else System.currentTimeMillis() - recStarted
        }

        val seconds = ms / 1000L

        return String.format(
            Locale.US,
            "%02d:%02d:%02d",
            seconds / 3600L,
            (seconds % 3600L) / 60L,
            seconds % 60L
        )
    }

    private fun toggleTorch() {
        val cam = camera ?: return

        if (
            !cam.cameraInfo.hasFlashUnit() ||
            useFront
        ) {
            toast("Torch is unavailable on this lens")
            return
        }

        torchOn = !torchOn
        cam.cameraControl.enableTorch(torchOn)
        torchButton.text = if (torchOn) {
            "LIGHT\nON"
        } else {
            "LIGHT\nOFF"
        }
    }

    private fun syncCameraRanges() {
        val cam = camera ?: return

        val z: ZoomState? =
            cam.cameraInfo.zoomState.value

        if (z != null) {
            val progress =
                if (
                    z.maxZoomRatio >
                    z.minZoomRatio
                ) {
                    (
                        (
                            z.zoomRatio -
                                z.minZoomRatio
                            ) /
                            (
                                z.maxZoomRatio -
                                    z.minZoomRatio
                                ) *
                            100f
                        ).roundToInt()
                } else {
                    0
                }

            zoomSeek.progress =
                progress.coerceIn(0, 100)
        }

        val e: ExposureState =
            cam.cameraInfo.exposureState

        exposureSeek.requires953("Exposure compensation requires support from the selected camera.").isEnabled =
            e.isExposureCompensationSupported

        if (
            e.isExposureCompensationSupported
        ) {
            val range = e.exposureCompensationRange
            exposureSeek.max =
                (range.upper - range.lower).coerceAtLeast(1)
            exposureSeek.progress =
                (exposureControl.ev - range.lower)
                    .coerceIn(0, exposureSeek.max)
        }
    }

    private fun applyZoom(progress: Int) {
        val cam = camera ?: return
        val z =
            cam.cameraInfo.zoomState.value
                ?: return

        val ratio =
            z.minZoomRatio +
                (
                    z.maxZoomRatio -
                        z.minZoomRatio
                    ) *
                (progress / 100f)

        cam.cameraControl.setZoomRatio(
            ratio
        )
    }

    private fun applyExposure(value:Int) { exposureControl.setEv(value) }

    private fun tapToFocus(
        x: Float,
        y: Float
    ) {
        if (vision101?.mode==7 && vision101?.active==true)return
        coreRequestFocus(x, y, false)
    }

    private inner class DeckTouchListener(
        private val actionCode: Int
    ) : View.OnTouchListener {

        override fun onTouch(
            v: View?,
            event: MotionEvent
        ): Boolean {
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    if (
                        operatorLocked &&
                        actionCode != ACTION_RECORD &&
                        actionCode != ACTION_LOCK
                    ) {
                        toast(
                            "Operator controls locked"
                        )
                        return true
                    }

                    v?.isPressed = true
                    v?.alpha = 0.94f
                    v257AnimateDeckPress(v, true)
                    return true
                }

                MotionEvent.ACTION_CANCEL -> {
                    v?.isPressed = false
                    v?.alpha = 1f
                    v257AnimateDeckPress(v, false)
                    return true
                }

                MotionEvent.ACTION_UP -> {
                    v?.isPressed = false
                    v?.alpha = 1f
                    v257AnimateDeckPress(v, false)
                    v?.performClick()

                    when (actionCode) {
                        ACTION_SCENE ->
                            showReportSceneDropdown(
                                v ?: sceneButton
                            )

                        ACTION_LOOK ->
                            showReportLookDropdown(
                                v ?: lookButton
                            )

                        ACTION_QUALITY ->
                            showReportQualityDropdown(
                                v ?: qualityButton
                            )

                        ACTION_CAPTURE_MODE ->
                            showReportCaptureDropdown(
                                v ?: captureModeButton
                            )
                        ACTION_IDENTITY -> showIdentityDialog()
                        ACTION_VIEW_MODE ->
                            showReportViewDropdown(
                                v ?: viewModeButton
                            )

                        ACTION_SETTINGS ->
                            showReportDetailedSettings()

                        ACTION_GUIDES ->
                            showReportGuidesDropdown(
                                v ?: guidesButton
                            )

                        ACTION_RESET ->
                            resetReportCameraSettings()

                        ACTION_AUTO_UI ->
                            showReportAutoUiDropdown(
                                v ?: autoUiButton
                            )

                        ACTION_LOCK ->
                            showReportLockDropdown(
                                v ?: lockButton
                            )

                        ACTION_INTEGRITY ->
                            showReportIntegrityDropdown(
                                v ?: integrityButton
                            )

                        ACTION_CAPABILITIES ->
                            openV227CameraHealth()

                        ACTION_CLEAN ->
                            showReportCleanDropdown(
                                v ?: cleanModeButton
                            )

                        ACTION_HUD_SIZE ->
                            showReportHudSizeDropdown(
                                v ?: hudSizeButton
                            )

                        ACTION_HUD_CONTRAST ->
                            showReportHudContrastDropdown(
                                v ?: hudContrastButton
                            )

                        ACTION_HUD_BACKING ->
                            showReportHudBackingDropdown(
                                v ?: hudBackingButton
                            )

                        ACTION_REPORT_PRESET ->
                            showReportPresetDropdown(
                                v ?: reportPresetButton
                            )

                        ACTION_AUTO_DIRECTOR ->
                            toggleAutoDirector()

                        ACTION_SHOT_ASSIST ->
                            cycleShotAssist()

                        ACTION_DIRECTOR ->
                            toggleDirectorGuidance()

                        ACTION_CONTINUITY ->
                            matchLastShotContinuity()

                        ACTION_HEALTH ->
                            openV227CameraHealth()

                        ACTION_BRAND_METADATA ->
                            openV228BrandMetadataStudio()

                        ACTION_COLOR_ENGINE ->
                            showV233ColorDropdown(
                                colorButton
                            )

                        ACTION_LENS ->
                            showReportLensDropdown(
                                v ?: lensButton
                            )

                        ACTION_TORCH ->
                            showReportLightDropdown(
                                v ?: torchButton
                            )
                        // performClick() above owns Record so accessibility,
                        // keyboard and touch all share the same debounced path.
                        ACTION_RECORD -> Unit
                    }

                    return true
                }
            }

            return true
        }
    }

    private fun simpleSeek(
        onChange: (Int) -> Unit
    ) = object :
        SeekBar.OnSeekBarChangeListener {

        override fun onProgressChanged(
            seekBar: SeekBar?,
            progress: Int,
            fromUser: Boolean
        ) {
            if (fromUser) {
                onChange(progress)
            }
        }

        override fun onStartTrackingTouch(
            seekBar: SeekBar?
        ) {
        }

        override fun onStopTrackingTouch(
            seekBar: SeekBar?
        ) {
        }
    }

    private fun row(): LinearLayout {
        return LinearLayout(this).apply {
            orientation =
                LinearLayout.HORIZONTAL
            gravity =
                Gravity.CENTER_VERTICAL
        }
    }

    private fun hud(
        value: String,
        sp: Float,
        color: Int,
        bold: Boolean = false
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = sp
            setTextColor(color)
            gravity =
                Gravity.CENTER_VERTICAL

            typeface = Typeface.create(
                Typeface.MONOSPACE,
                if (bold) {
                    Typeface.BOLD
                } else {
                    Typeface.NORMAL
                }
            )


            setPadding(
                dp(3),
                dp(1),
                dp(3),
                dp(1)
            )
        }
    }

    private fun deckButton(
        value: String,
        accentColor: Int
    ): Button {
        return OutlineSettingButton(
            this,
            accentColor
        ).apply {
            text = value
            textSize = 11f
            isAllCaps = false
            setTextColor(DevelopUgandaFivemods8Theme.content)
            gravity = Gravity.CENTER
            includeFontPadding = false
            minHeight = dp(40)

            setPadding(
                dp(6),
                0,
                dp(6),
                0
            )

            // The custom button draws the same thin, square instrument chrome
            // as the workflow pages. Selection changes state colour, not size.
            background =
                ColorDrawable(
                    DevelopUgandaFivemods8Theme.transparent
                )

            stateListAnimator =
                null
        }
    }

    private fun pillFillColor(
        accent: Int,
        selected: Boolean = false
    ): Int {
        return if (selected) {
            DevelopUgandaFivemods8Theme.surfaceRaised
        } else {
            DevelopUgandaFivemods8Theme.surface
        }
    }

    private fun solidPillBackground(
        accent: Int,
        selected: Boolean = false
    ): GradientDrawable {
        return GradientDrawable().apply {
            shape =
                GradientDrawable.RECTANGLE

            cornerRadius =
                dp(20).toFloat()

            setColor(
                pillFillColor(
                    accent,
                    selected
                )
            )

            setStroke(
                dp(
                    if (selected) {
                        2
                    } else {
                        1
                    }
                ),
                accent
            )
        }
    }

    private fun reportOptionAccent(
        index: Int
    ): Int = DevelopUgandaFivemods8Theme.accent

    private fun showReportPillDropdown(
        anchor: View,
        title: String,
        options: List<String>,
        selectedIndex: Int,
        onPick: (Int) -> Unit
    ) {
        showReportPillDropdown(
            anchor,
            title,
            options.toTypedArray(),
            selectedIndex,
            onPick
        )
    }

    private fun showReportPillDropdown(
        anchor: View,
        title: String,
        options: Array<String>,
        selectedIndex: Int,
        onPick: (Int) -> Unit
    ) {
        val panel =
            LinearLayout(this).apply {
                orientation =
                    LinearLayout.VERTICAL

                setPadding(
                    dp(7),
                    dp(7),
                    dp(7),
                    dp(7)
                )

                background =
                    GradientDrawable().apply {
                        shape =
                            GradientDrawable.RECTANGLE

                        cornerRadius =
                            dp(18).toFloat()

                        setColor(
                            DevelopUgandaFivemods8Theme.surfaceScrim(242)
                        )

                        setStroke(
                            dp(1),
                            DevelopUgandaFivemods8Theme.accentScrim(80)
                        )
                    }
            }

        panel.addView(
            hud(
                title,
                7.4f,
                DevelopUgandaFivemods8Theme.content,
                bold = true
            ),
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(27)
            )
        )

        val popup =
            PopupWindow(
                panel,
                dp(188),
                ViewGroup.LayoutParams.WRAP_CONTENT,
                true
            ).apply {
                isOutsideTouchable =
                    true

                elevation = 0f

                setBackgroundDrawable(
                    ColorDrawable(
                        DevelopUgandaFivemods8Theme.transparent
                    )
                )
            }

        options.forEachIndexed {
                index,
                option ->

            val accent =
                reportOptionAccent(
                    index
                )

            val pill =
                OutlineSettingButton(
                    this,
                    accent
                ).apply {
                    text =
                        if (
                            index ==
                            selectedIndex
                        ) {
                            "✓  $option"
                        } else {
                            option
                        }

                    textSize =
                        7.2f

                    isAllCaps =
                        false

                    setTextColor(
                        DevelopUgandaFivemods8Theme.content
                    )

                    gravity =
                        Gravity.CENTER

                    setPadding(
                        dp(9),
                        0,
                        dp(9),
                        0
                    )

                    isSelected =
                        index ==
                            selectedIndex

                    background =
                        ColorDrawable(
                            DevelopUgandaFivemods8Theme.transparent
                        )

                    setOnClickListener {
                        onPick(
                            index
                        )
                        popup.dismiss()
                    }
                }

            panel.addView(
                pill,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    dp(36)
                ).apply {
                    topMargin =
                        dp(4)
                }
            )
        }

        CameraOptionTimeout.popup(popup)
        popup.showAsDropDown(
            anchor,
            0,
            dp(4)
        )
    }

    private fun showReportSceneDropdown(
        anchor: View
    ) {
        if (recording != null) {
            toast(
                "Stop recording before changing scene"
            )
            return
        }

        showReportPillDropdown(
            anchor,
            "SCENE",
            sceneModes,
            sceneIndex
        ) { picked ->
            sceneIndex =
                picked

            markReportPresetCustom()
            applyScenePreset()
            saveReportCameraPreferences()
            refreshHud()
        }
    }

    private fun showReportLookDropdown(
        anchor: View
    ) {
        showReportPillDropdown(
            anchor,
            "LOOK",
            lookModes,
            lookIndex
        ) { picked ->
            lookIndex =
                picked
            markReportPresetCustom()
            saveReportCameraPreferences()
            refreshHud()
        }
    }

    private fun showReportQualityDropdown(
        anchor: View
    ) {
        if (recording != null) {
            toast(
                "Stop recording before changing format"
            )
            return
        }

        showReportPillDropdown(
            anchor,
            "FORMAT",
            qualityModes,
            qualityIndex
        ) { picked ->
            qualityIndex =
                picked
            markReportPresetCustom()
            saveReportCameraPreferences()
            refreshHud()
            bindCamera()
            if (mainControlsEnabled() && qualityModes[picked] == "LOW LIGHT") viewfinderControls?.openNightVideo()
        }
    }

    private fun showReportCaptureDropdown(
        anchor: View
    ) {
        if (recording != null) {
            toast(
                "Stop recording before changing capture mode"
            )
            return
        }

        showReportPillDropdown(
            anchor,
            "CAPTURE",
            captureModes,
            captureModeIndex
        ) { picked ->
            captureModeIndex =
                picked
            markReportPresetCustom()
            saveReportCameraPreferences()
            refreshHud()
            bindCamera()
        }
    }

    private fun showReportViewDropdown(
        anchor: View
    ) {
        val selected =
            if (halfPreviewMode) {
                1
            } else {
                0
            }

        showReportPillDropdown(
            anchor,
            "VIEW",
            arrayOf(
                "FULL SCREEN",
                "HALF SCREEN"
            ),
            selected
        ) { picked ->
            val wantHalf =
                picked ==
                    1

            if (
                wantHalf !=
                halfPreviewMode
            ) {
                togglePreviewMode()
            }
        }
    }

    private fun showReportGuidesDropdown(
        anchor: View
    ) {
        showReportPillDropdown(
            anchor,
            "GUIDES",
            arrayOf(
                "ON",
                "OFF"
            ),
            if (previewGuidesEnabled) 0 else 1
        ) { picked ->
            val want =
                picked ==
                    0

            if (
                want !=
                previewGuidesEnabled
            ) {
                togglePreviewGuides()
            }
        }
    }

    private fun showReportAutoUiDropdown(
        anchor: View
    ) {
        showReportPillDropdown(
            anchor,
            "AUTO UI",
            arrayOf(
                "ON",
                "OFF"
            ),
            if (autoHideOperatorUi) 0 else 1
        ) { picked ->
            val want =
                picked ==
                    0

            if (
                want !=
                autoHideOperatorUi
            ) {
                toggleReportAutoUi()
            }
        }
    }

    private fun showReportLockDropdown(
        anchor: View
    ) {
        showReportPillDropdown(
            anchor,
            "OPERATOR LOCK",
            arrayOf(
                "OFF",
                "ON"
            ),
            if (operatorLocked) 1 else 0
        ) { picked ->
            val want =
                picked ==
                    1

            if (
                want !=
                operatorLocked
            ) {
                toggleReportOperatorLock()
            }
        }
    }

    private fun showReportIntegrityDropdown(
        anchor: View
    ) {
        if (recording != null) {
            toast(
                "Change verification before recording"
            )
            return
        }

        showReportPillDropdown(
            anchor,
            "VERIFY",
            arrayOf(
                "SHA-256 ON",
                "OFF"
            ),
            if (integrityEnabled) 0 else 1
        ) { picked ->
            val want =
                picked ==
                    0

            if (
                want !=
                integrityEnabled
            ) {
                toggleReportIntegrity()
            }
        }
    }

    private fun showReportCleanDropdown(
        anchor: View
    ) {
        showReportPillDropdown(
            anchor,
            "CLEAN MODE",
            arrayOf(
                "OFF",
                "ON"
            ),
            if (cleanModeEnabled) 1 else 0
        ) { picked ->
            val want =
                picked ==
                    1

            if (
                want !=
                cleanModeEnabled
            ) {
                toggleReportCleanMode()
            }
        }
    }

    private fun showReportHudSizeDropdown(
        anchor: View
    ) {
        showReportPillDropdown(
            anchor,
            "RECORDED HUD SIZE",
            reportHudLabels,
            reportHudSizeIndex
        ) { picked ->
            reportHudSizeIndex =
                picked

            markReportPresetCustom()

            hudSizeButton.text =
                "HUD SIZE ▾\n${reportHudLabels[reportHudSizeIndex]}"

            hudSizeButton.isSelected =
                true

            applyAdaptiveReportPreviewTypography()
            saveReportCameraPreferences()
            refreshHud()

            toast(
                "HUD ${reportHudLabels[reportHudSizeIndex]}"
            )
        }
    }

    private fun showReportHudBackingDropdown(
        anchor: View
    ) {
        showReportPillDropdown(
            anchor,
            "RECORDED HUD BACKING",
            reportHudBackingLabels,
            reportHudBackingIndex
        ) { picked ->
            reportHudBackingIndex =
                picked

            markReportPresetCustom()

            hudBackingButton.text =
                "HUD BACKING ▾\n${reportHudBackingLabels[reportHudBackingIndex]}"

            hudBackingButton.isSelected =
                reportHudBackingIndex !=
                    0

            saveReportCameraPreferences()
            refreshHud()

            toast(
                "HUD backing ${reportHudBackingLabels[reportHudBackingIndex]}"
            )
        }
    }

    private fun markReportPresetCustom() {
        if (
            reportPresetIndex !=
            0
        ) {
            reportPresetIndex =
                0

            if (
                ::reportPresetButton.isInitialized
            ) {
                reportPresetButton.text =
                    "PRESET ▾\nCUSTOM"

                reportPresetButton.isSelected =
                    false
            }
        }
    }

    private fun reportIndexOf(
        values: List<String>,
        wanted: String,
        fallback: Int = 0
    ): Int {
        val index =
            values.indexOf(
                wanted
            )

        return if (
            index >=
            0
        ) {
            index
        } else {
            fallback.coerceIn(
                0,
                values.lastIndex
            )
        }
    }

    private fun applyReportPreset(
        picked: Int
    ) {
        reportPresetIndex =
            picked.coerceIn(
                0,
                reportPresetLabels.lastIndex
            )

        when (
            reportPresetLabels[
                reportPresetIndex
            ]
        ) {
            "FIELD" -> {
                sceneIndex =
                    reportIndexOf(
                        sceneModes,
                        "REPORTER"
                    )

                lookIndex =
                    reportIndexOf(
                        lookModes,
                        "CLEAN"
                    )

                qualityIndex =
                    reportIndexOf(
                        qualityModes,
                        "SOCIAL FHD"
                    )

                captureModeIndex =
                    reportIndexOf(
                        captureModes,
                        "VIDEO"
                    )

                reportHudSizeIndex =
                    1

                reportHudContrastIndex =
                    1

                previewGuidesEnabled =
                    false

                integrityEnabled =
                    true

                reportHudBackingIndex =
                    1
            }

            "OUTDOOR" -> {
                sceneIndex =
                    reportIndexOf(
                        sceneModes,
                        "OUTDOOR"
                    )

                lookIndex =
                    reportIndexOf(
                        lookModes,
                        "NATURAL"
                    )

                qualityIndex =
                    reportIndexOf(
                        qualityModes,
                        "SOCIAL FHD"
                    )

                captureModeIndex =
                    reportIndexOf(
                        captureModes,
                        "VIDEO"
                    )

                reportHudSizeIndex =
                    1

                reportHudContrastIndex =
                    2

                previewGuidesEnabled =
                    false

                integrityEnabled =
                    true

                reportHudBackingIndex =
                    1
            }

            "NIGHT" -> {
                sceneIndex =
                    reportIndexOf(
                        sceneModes,
                        "NIGHT"
                    )

                lookIndex =
                    reportIndexOf(
                        lookModes,
                        "NIGHT"
                    )

                qualityIndex =
                    reportIndexOf(
                        qualityModes,
                        "SOCIAL FHD"
                    )

                captureModeIndex =
                    reportIndexOf(
                        captureModes,
                        "VIDEO"
                    )

                reportHudSizeIndex =
                    1

                reportHudContrastIndex =
                    2

                previewGuidesEnabled =
                    false

                integrityEnabled =
                    true

                reportHudBackingIndex =
                    1
            }

            "INTERVIEW" -> {
                sceneIndex =
                    reportIndexOf(
                        sceneModes,
                        "INTERVIEW"
                    )

                lookIndex =
                    reportIndexOf(
                        lookModes,
                        "NATURAL"
                    )

                qualityIndex =
                    reportIndexOf(
                        qualityModes,
                        "SOCIAL FHD"
                    )

                captureModeIndex =
                    reportIndexOf(
                        captureModes,
                        "VIDEO"
                    )

                reportHudSizeIndex =
                    0

                reportHudContrastIndex =
                    1

                previewGuidesEnabled =
                    false

                integrityEnabled =
                    true

                reportHudBackingIndex =
                    1
            }

            "CINEMA" -> {
                sceneIndex =
                    reportIndexOf(
                        sceneModes,
                        "CINEMA"
                    )

                lookIndex =
                    reportIndexOf(
                        lookModes,
                        "TEAL"
                    )

                qualityIndex =
                    reportIndexOf(
                        qualityModes,
                        "MASTER UHD"
                    )

                captureModeIndex =
                    reportIndexOf(
                        captureModes,
                        "VIDEO"
                    )

                reportHudSizeIndex =
                    0

                reportHudContrastIndex =
                    0

                previewGuidesEnabled =
                    false

                integrityEnabled =
                    false
            }

            else -> {
                // CUSTOM keeps the current manual values.

                reportHudBackingIndex =
                    1
            }
        }

        reportPresetButton.text =
            "PRESET ▾\n${reportPresetLabels[reportPresetIndex]}"

        reportPresetButton.isSelected =
            reportPresetIndex !=
                0

        hudSizeButton.text =
            "HUD SIZE ▾\n${reportHudLabels[reportHudSizeIndex]}"

        hudContrastButton.text =
            "HUD CONTRAST ▾\n${reportHudContrastLabels[reportHudContrastIndex]}"

        hudBackingButton.text =
            "HUD BACKING ▾\n${reportHudBackingLabels[reportHudBackingIndex]}"

        hudBackingButton.isSelected =
            reportHudBackingIndex !=
                0

        guidesButton.text =
            "GUIDES ▾\n" +
                if (
                    previewGuidesEnabled
                ) {
                    "ON"
                } else {
                    "OFF"
                }

        integrityButton.text =
            "VERIFY ▾\n" +
                if (
                    integrityEnabled
                ) {
                    "SHA-256"
                } else {
                    "OFF"
                }

        sceneButton.text =
            "SCENE ▾\n${sceneModes[sceneIndex]}"

        lookButton.text =
            "LOOK ▾\n${lookModes[lookIndex]}"

        qualityButton.text =
            "FORMAT ▾\n${qualityDeckLabel()}"

        captureModeButton.text =
            "CAPTURE ▾\n${captureModes[captureModeIndex]}"

        applyScenePreset()
        applyAdaptiveReportPreviewTypography()
        saveReportCameraPreferences()
        refreshHud()

        if (
            recording ==
            null
        ) {
            bindCamera()
        }

        toast(
            "Preset ${reportPresetLabels[reportPresetIndex]}"
        )
    }

    private fun showReportPresetDropdown(
        anchor: View
    ) {
        if (
            recording !=
            null
        ) {
            toast(
                "Stop recording before changing preset"
            )
            return
        }

        showReportPillDropdown(
            anchor,
            "REPORT PRESET",
            reportPresetLabels,
            reportPresetIndex
        ) { picked ->
            applyReportPreset(
                picked
            )
        }
    }

    private fun showReportHudContrastDropdown(
        anchor: View
    ) {
        showReportPillDropdown(
            anchor,
            "RECORDED HUD CONTRAST",
            reportHudContrastLabels,
            reportHudContrastIndex
        ) { picked ->
            reportHudContrastIndex =
                picked

            markReportPresetCustom()

            hudContrastButton.text =
                "HUD CONTRAST ▾\n${reportHudContrastLabels[reportHudContrastIndex]}"

            hudContrastButton.isSelected =
                true

            saveReportCameraPreferences()
            refreshHud()

            toast(
                "HUD contrast ${reportHudContrastLabels[reportHudContrastIndex]}"
            )
        }
    }

    private fun showReportLensDropdown(
        anchor: View
    ) {
        if (
            recording !=
                null
        ) {
            toast(
                "Stop recording before changing lens"
            )
            return
        }

        val selected =
            when {
                selectedCameraDeviceId !=
                    null ->
                        2

                useFront ->
                    1

                else ->
                    0
            }

        showReportPillDropdown(
            anchor,
            "REAL LENS INTELLIGENCE",
            arrayOf(
                "AUTO BACK",
                "AUTO FRONT",
                "REAL CAMERAS"
            ),
            selected
        ) {
                picked ->
            when (
                picked
            ) {
                0 -> {
                    selectedCameraDeviceId =
                        null

                    useFront =
                        false

                    saveReportCameraPreferences()
                    bindCamera()
                }

                1 -> {
                    selectedCameraDeviceId =
                        null

                    useFront =
                        true

                    saveReportCameraPreferences()
                    bindCamera()
                }

                else ->
                    showRealCameraDevicePicker()
            }
        }
    }

    private fun showReportLightDropdown(
        anchor: View
    ) {
        val current =
            camera
                ?.cameraInfo
                ?.torchState
                ?.value ==
                TorchState.ON

        showReportPillDropdown(
            anchor,
            "LIGHT",
            arrayOf(
                "OFF",
                "ON"
            ),
            if (current) 1 else 0
        ) { picked ->
            val wantOn =
                picked ==
                    1

            camera
                ?.cameraControl
                ?.enableTorch(
                    wantOn
                )

            torchButton.text =
                "LIGHT ▾\n" +
                    if (wantOn) {
                        "ON"
                    } else {
                        "OFF"
                    }
        }
    }

    private fun actionButton(
        value: String
    ): Button {
        return deckButton(
            value,
            DevelopUgandaFivemods8Theme.contentScrim(153)
        )
    }

    private fun handleRecordControlTap() {
        if (!::recordButton.isInitialized) return
        if (!recordButton.isEnabled) {
            CameraButtonSetup.feedback(recordButton,HapticFeedbackConstants.LONG_PRESS)
            return
        }

        val now = SystemClock.elapsedRealtime()
        if (recording==null && now - lastRecordControlTapMs < 700L) {
            CameraButtonSetup.feedback(recordButton)
            return
        }

        lastRecordControlTapMs = now
        recordButton.flash103()
        recordButton.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        toggleRecording()
    }

    private fun makeRecordButton(): ProfessionalRecordButton {
        return ProfessionalRecordButton(this).apply {
            tag = "gi4_professional_record_tally"
            text = "● RECORD"
            contentDescription = "Record control. Waiting for camera preview"
            isAllCaps = false
            minWidth = dp(64)
            minHeight = dp(64)
        }
    }

    private fun space(width: Int): View {
        return View(this).apply {
            minimumWidth = width
        }
    }

    private fun weight():
        LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            0,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            1f
        )
    }

    private fun wrap(
        widthDp: Int,
        heightDp: Int
    ): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            dp(widthDp),
            dp(heightDp)
        )
    }

    private fun dp(value: Int): Int {
        return (
            value *
                resources.displayMetrics.density
            ).roundToInt()
    }

    private fun toast(value: String) {
        Toast.makeText(
            this,
            value,
            Toast.LENGTH_SHORT
        ).show()
    }

    private class ProfessionalRecordButton(
        context: Context
    ) : Button(context) {
        var signature103=false
        private val cap103=Cap1031()
        private var queued103=false
        private var pulse103=0L
        fun queue103(v:Boolean){queued103=v;invalidate()}
        fun flash103(){
            if(!signature103)return
            pulse103=SystemClock.elapsedRealtime()+260
            invalidate();postInvalidateDelayed(275)
        }
        var waitingForPreview = true
            set(value) {
                if (field == value) return
                field = value
                invalidate()
            }

        init { CameraControlInk.register(this) }
        private val releaseCap=ShutterHead(InterfaceSkin.active(context))
        private val readySignal = ContextCompat.getColor(context, R.color.du_signal_ready)
        private val density = resources.displayMetrics.density
        private val scaledDensity = resources.displayMetrics.scaledDensity
        private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.6f * density
        }
        private val centre = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = 8.5f * scaledDensity
            typeface = Typeface.DEFAULT
        }

        init {
            background = ColorDrawable(DevelopUgandaFivemods8Theme.transparent)
            stateListAnimator = null
            setPadding(0, 0, 0, 0)
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        }

        override fun onDraw(canvas: Canvas) {
            val state = text?.toString()?.uppercase(Locale.US).orEmpty()
            val isSaving = state.contains("SAVING")
            val isRecording = state.contains("STOP")
            val isPhoto = state.contains("PHOTO")
            val isWaiting = waitingForPreview && !isRecording && !isSaving
            val mode=when {
                isRecording->ShutterHead.State.STOP
                isSaving->ShutterHead.State.SAVING
                isWaiting->ShutterHead.State.WAIT
                isPhoto->ShutterHead.State.PHOTO
                else->ShutterHead.State.READY
            }
            if(signature103){
                val keep=state.contains("KEEP")
                cap103.draw(this,canvas,mode,queued103,keep,SystemClock.elapsedRealtime()<pulse103)
                val caption=when{
                    keep->"Keep buffered recording"
                    isRecording->"Stop recording"
                    isSaving->"Saving recording"
                    queued103->"Record queued. Tap to cancel"
                    isPhoto->"Take photo"
                    isWaiting->"Camera connecting. Queue recording"
                    else->"Start recording"
                }
                if(contentDescription!=caption)contentDescription=caption
                return
            }
            if(releaseCap.draw(this,canvas,mode)){
                val description=when(mode){
                    ShutterHead.State.STOP->"Stop recording"
                    ShutterHead.State.SAVING->"Finalising recording"
                    ShutterHead.State.WAIT->"Record control. Waiting for camera preview"
                    ShutterHead.State.PHOTO->"Take photo"
                    ShutterHead.State.READY->"Start recording"
                }
                if(contentDescription!=description)contentDescription=description
                return
            }
            val labelBand = 14f * density
            val cx = width / 2f
            val cy = (height - labelBand) / 2f
            val radius =
                (minOf(width.toFloat(), height - labelBand) / 2f - 2.5f * density)
                    .coerceAtLeast(12f * density)

            val edge = CameraControlInk.edge(this)
            ring.color = edge.ink
            ring.strokeWidth = (1.6f + 2 * edge.widthDp) * density
            canvas.drawCircle(cx, cy, radius, ring)
            ring.strokeWidth = 1.6f * density
            ring.color =
                when {
                    isRecording -> DevelopUgandaFivemods8Theme.record
                    isSaving || isWaiting -> DevelopUgandaFivemods8Theme.warning
                    else -> readySignal
                }
            ring.alpha = if (isEnabled) 255 else 120
            canvas.drawCircle(cx, cy, radius, ring)

            centre.color = when {
                isSaving || isWaiting -> DevelopUgandaFivemods8Theme.warning
                isPhoto && !isRecording -> DevelopUgandaFivemods8Theme.content
                else -> DevelopUgandaFivemods8Theme.record
            }
            centre.alpha = ring.alpha
            if (isRecording) {
                val half = radius * 0.48f
                canvas.drawRoundRect(
                    RectF(cx - half, cy - half, cx + half, cy + half),
                    3.5f * density,
                    3.5f * density,
                    centre
                )
            } else {
                val dotRadius = if (isSaving || isWaiting) radius * 0.28f else radius * 0.72f
                canvas.drawCircle(cx, cy, dotRadius, centre)
            }

            val word =
                when {
                    isRecording -> "STOP"
                    isSaving -> "SAVING"
                    isWaiting -> "WAIT"
                    isPhoto -> "PHOTO"
                    else -> "REC"
                }
            label.color = Color.WHITE
            canvas.drawText(word, cx, height - 1.5f * density, label)
            contentDescription =
                when {
                    isRecording -> "Stop recording"
                    isSaving -> "Finalising recording"
                    isWaiting -> "Record control. Waiting for camera preview"
                    isPhoto -> "Take photo"
                    else -> "Start recording"
                }
        }
    }

    private class OutlineSettingButton(
        context: Context,
        private val accent: Int
    ) : Button(context) {

        private val density =
            context.resources
                .displayMetrics
                .density

        private val ringPaint =
            Paint(
                Paint.ANTI_ALIAS_FLAG
            ).apply {
                style =
                    Paint.Style.STROKE

                strokeWidth =
                    1f *
                        density

                color =
                    DevelopUgandaFivemods8Theme.outline
            }

        init {
            gravity =
                Gravity.CENTER

            background =
                ColorDrawable(
                    DevelopUgandaFivemods8Theme.transparent
                )

            stateListAnimator =
                null
        }

        override fun drawableStateChanged() {
            super.drawableStateChanged()
            setTextColor(DevelopUgandaFivemods8Theme.content)
            invalidate()
        }

        override fun onDraw(
            canvas: Canvas
        ) {
            val inset =
                0.5f *
                    density

            val radius =
                DevelopUgandaFivemods8Theme.radiusPx.toFloat()



            // The shared control standard reserves accent for an active state.
            ringPaint.color =
                if (isSelected || isPressed || isFocused) {
                    DevelopUgandaFivemods8Theme.accent
                } else {
                    DevelopUgandaFivemods8Theme.outline
                }

            canvas.drawRoundRect(
                inset,
                inset,
                width -
                    inset,
                height -
                    inset,
                radius,
                radius,
                ringPaint
            )

            super.onDraw(
                canvas
            )
        }
    }

    private class ReportRecordStateView(
        context: Context
    ) : View(context) {
        private val track =
            Paint(
                Paint.ANTI_ALIAS_FLAG
            ).apply {
                style =
                    Paint.Style.STROKE
                strokeWidth =
                    resources.displayMetrics.density * 1.25f
                color =
                    DevelopUgandaFivemods8Theme.outline
            }

        private val capacity = Paint(track)

        private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            textSize = resources.displayMetrics.scaledDensity * 11f
            typeface = Typeface.DEFAULT
        }

        private var recording =
            false
        private var capacityEnabled = false
        private var remainingMinutes: Int? = null
        private var plannedMinutes = 10

        init {
            isClickable = false
            isFocusable = false
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        }

        fun setRecordingState(
            active: Boolean
        ) {
            recording =
                active
            invalidate()
        }

        fun setCapacity(minutes: Int?, planned: Int, enabled: Boolean) {
            remainingMinutes = minutes
            plannedMinutes = planned.coerceAtLeast(1)
            capacityEnabled = enabled
            invalidate()
        }

        override fun onDraw(
            canvas: Canvas
        ) {
            super.onDraw(
                canvas
            )

            if (!capacityEnabled) return

            val density = resources.displayMetrics.density
            val centreX = width / 2f
            val centreY = 39f * density
            val radius =
                minOf(
                    width / 2f - 5f * density,
                    36f * density
                )
            track.alpha = if (recording) 255 else 150
            canvas.drawCircle(centreX, centreY, radius, track)

            val minutes = remainingMinutes
            if (minutes != null) {
                val band = when {
                    minutes >= plannedMinutes -> DevelopUgandaMeasuredBand.NORMAL
                    minutes >= maxOf(1, plannedMinutes / 2) -> DevelopUgandaMeasuredBand.DEGRADED
                    else -> DevelopUgandaMeasuredBand.CRITICAL
                }
                capacity.color = band.color()
                capacity.alpha = if (recording) 255 else 210
                val fraction = (minutes.toFloat() / plannedMinutes.toFloat()).coerceIn(0f, 1f)
                val arc = RectF(
                    centreX - radius,
                    centreY - radius,
                    centreX + radius,
                    centreY + radius
                )
                canvas.drawArc(arc, -90f, 360f * fraction, false, capacity)
                canvas.drawText("$minutes MIN", width / 2f, height - 2f * density, label)
                contentDescription = "$minutes minutes recording capacity measured"
            } else {
                canvas.drawText("TIME —", width / 2f, height - 2f * density, label)
                contentDescription = "Recording capacity unknown because bitrate or free space is not measured"
            }

        }
    }

    private inner class GuidesView(
        context: Context
    ) : View(context) {

        private val gridPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color =
                    DevelopUgandaFivemods8Theme.contentScrim(64)
                strokeWidth = dp(1).toFloat()
            }

        private val levelPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color =
                    DevelopUgandaFivemods8Theme.accentScrim(204)
                strokeWidth = dp(1).toFloat()
            }

        private val focusPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color =
                    DevelopUgandaFivemods8Theme.accentScrim(204)
                style = Paint.Style.STROKE
                strokeWidth = dp(1).toFloat()
            }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)

            val w = width.toFloat()
            val h = height.toFloat()

            if (w <= 0f || h <= 0f) return

            // V181: guides belong to the actual 9:16 capture frame.
            // PreviewView uses FIT_START, so the capture frame begins at the
            // top of the view and any unused screen area sits underneath it.
            val frameH =
                minOf(
                    h,
                    w * (16f / 9f)
                )

            canvas.drawLine(
                w / 3f,
                0f,
                w / 3f,
                frameH,
                gridPaint
            )

            canvas.drawLine(
                w * 2f / 3f,
                0f,
                w * 2f / 3f,
                frameH,
                gridPaint
            )

            canvas.drawLine(
                0f,
                frameH / 3f,
                w,
                frameH / 3f,
                gridPaint
            )

            canvas.drawLine(
                0f,
                frameH * 2f / 3f,
                w,
                frameH * 2f / 3f,
                gridPaint
            )

            // Thin capture boundary: everything above this line is the exact
            // 9:16 frame that will be exported.
            canvas.drawLine(
                0f,
                frameH - dp(1),
                w,
                frameH - dp(1),
                levelPaint
            )

            val cy = frameH / 2f
            val cx = w / 2f

            canvas.drawLine(
                cx - dp(42),
                cy,
                cx - dp(8),
                cy,
                levelPaint
            )

            canvas.drawLine(
                cx + dp(8),
                cy,
                cx + dp(42),
                cy,
                levelPaint
            )

            canvas.drawLine(
                cx,
                cy - dp(5),
                cx,
                cy + dp(5),
                levelPaint
            )

            val r = dp(20).toFloat()

            canvas.drawRect(
                cx - r,
                cy - r,
                cx + r,
                cy + r,
                focusPaint
            )

            // Signature ORBIT marks around the focus zone.
            val orbitPaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color =
                        DevelopUgandaFivemods8Theme.accentScrim(136)
                    style =
                        Paint.Style.STROKE
                    strokeWidth =
                        dp(1).toFloat()
                }

            val orbitRadius =
                dp(42).toFloat()

            canvas.drawArc(
                cx - orbitRadius,
                cy - orbitRadius,
                cx + orbitRadius,
                cy + orbitRadius,
                205f,
                70f,
                false,
                orbitPaint
            )

            canvas.drawArc(
                cx - orbitRadius,
                cy - orbitRadius,
                cx + orbitRadius,
                cy + orbitRadius,
                25f,
                70f,
                false,
                orbitPaint
            )

            // Social title-safe corner marks.
            val insetX =
                w * 0.08f
            val insetY =
                h * 0.08f
            val arm =
                dp(18).toFloat()

            listOf(
                floatArrayOf(
                    insetX,
                    insetY,
                    insetX + arm,
                    insetY,
                    insetX,
                    insetY + arm
                ),
                floatArrayOf(
                    w - insetX,
                    insetY,
                    w - insetX - arm,
                    insetY,
                    w - insetX,
                    insetY + arm
                ),
                floatArrayOf(
                    insetX,
                    h - insetY,
                    insetX + arm,
                    h - insetY,
                    insetX,
                    h - insetY - arm
                ),
                floatArrayOf(
                    w - insetX,
                    h - insetY,
                    w - insetX - arm,
                    h - insetY,
                    w - insetX,
                    h - insetY - arm
                )
            ).forEach { p ->
                canvas.drawLine(
                    p[0], p[1], p[2], p[3],
                    focusPaint
                )
                canvas.drawLine(
                    p[0], p[1], p[4], p[5],
                    focusPaint
                )
            }

            val innerOrbit =
                dp(28).toFloat()
            canvas.drawCircle(
                cx,
                cy,
                innerOrbit,
                focusPaint
            )
        }
    }

    private fun v276SetRecordingControlLock(recordingActive: Boolean) {
        val shouldLock = recordingActive && DevelopUgandaV276RecordingSafety.controlLockEnabled(this)
        fun enable(button: Button, enabled: Boolean) {
            button.isEnabled = enabled
            button.alpha = if (enabled) 1f else 0.48f
        }
        if (::lensButton.isInitialized) enable(lensButton, !shouldLock)
        if (::sceneButton.isInitialized) enable(sceneButton, !shouldLock)
        if (::lookButton.isInitialized) enable(lookButton, !shouldLock)
        if (::qualityButton.isInitialized) enable(qualityButton, !shouldLock)
        if (::captureModeButton.isInitialized) enable(captureModeButton, !shouldLock)
        if (::colorButton.isInitialized) enable(colorButton, !shouldLock)
        if (::identityButton.isInitialized) enable(identityButton, !shouldLock)
        if (::viewModeButton.isInitialized) enable(viewModeButton, !shouldLock)
        if (::settingsButton.isInitialized) enable(settingsButton, !shouldLock)
        if (::guidesButton.isInitialized) enable(guidesButton, !shouldLock)
        if (::resetButton.isInitialized) enable(resetButton, !shouldLock)
        if (::cleanModeButton.isInitialized) enable(cleanModeButton, !shouldLock)
        if (::reportPresetButton.isInitialized) enable(reportPresetButton, !shouldLock)
        // recordButton is intentionally not part of the lock: STOP must remain available.
        if (shouldLock) {
            DevelopUgandaV276RecordingSafety.addEvent(this, "CONTROL LOCK • major capture settings protected while REC")
        }
    }

    override fun onDestroy() {
        vision101?.close();vision101=null
        watch9712.cancel()
        readings27?.release()
        exposureControl.end();exposureControl.detach()
        proCopy?.cancel(); proCopy=null; proCopyFile?.delete(); proCopyFile=null
        if (::directorOverlayView.isInitialized) directorOverlayView.dispose()
        // Invalidate any queued focus callback before views/camera are torn down.
        coreFocusGeneration += 1L
        uiHandler.removeCallbacksAndMessages(
            null
        )

        if (
            ::autoViewLabeler.isInitialized
        ) {
            try {
                autoViewLabeler.close()
            } catch (_: Exception) {
            }
        }

        try {
            fused.removeLocationUpdates(
                locationCallback
            )
        } catch (_: Exception) {
        }

        stopGnssMonitor()

        releaseAfterRecordingFinalizes = recording != null
        try {
            recording?.stop()
        } catch (_: Exception) {
        }
        if (recording == null) {
            releaseIdleCameraOwnership(clearProvider = true)
        }

        try {
            v262RemoteServer?.stop()
        } catch (_: Exception) {
        }
        v262RemoteServer = null

        super.onDestroy()
    }
}

internal fun isHeadFocusPose(x: Float, y: Float, area: Float, yaw: Float, pitch: Float): Boolean =
    x in 0.12f..0.88f && y in 0.12f..0.88f && area in 0.025f..0.45f &&
        yaw in -16f..16f && pitch in -16f..16f
