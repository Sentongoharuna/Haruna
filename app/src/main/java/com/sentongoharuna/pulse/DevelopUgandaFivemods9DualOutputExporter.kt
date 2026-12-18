package com.sentongoharuna.pulse

import android.content.ContentValues
import android.content.Context
import android.graphics.Color
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.text.SpannableString
import android.text.Spanned
import android.text.style.AbsoluteSizeSpan
import android.text.style.ForegroundColorSpan
import android.text.style.TypefaceSpan
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.StaticOverlaySettings
import androidx.media3.effect.TextOverlay
import androidx.media3.effect.TextureOverlay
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
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest
import com.sentongoharuna.pulse.DevelopUgandaBrandMetadataStore.Tag
import java.text.SimpleDateFormat
import java.util.ArrayDeque
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

/**
 * The FIVEMODS 9 delivery contract:
 *
 * - CameraX owns and writes the untouched CLEAN file directly to MediaStore.
 * - This worker reads that finalized file once and composites every BRAND mark
 *   in a single Media3 pass.
 * - A BRAND result is only published after duration, timeline-start and video
 *   sample-count checks agree with CLEAN.  Otherwise the callback says BRAND
 *   is missing; it never reports a dual export that did not complete.
 */
@OptIn(UnstableApi::class)
class DevelopUgandaFivemods9DualOutputExporter(
    private val context: Context,
    private val recordingActive: () -> Boolean,
    private val onFinished: (Outcome) -> Unit
) {

    data class TakeMetadata(
        val takeId: String,
        val mode: String,
        val capturedAtMs: Long,
        val operator: String,
        val locationName: String?,
        val latitude: Double?,
        val longitude: Double?,
        val altitudeM: Double?,
        val weather: String?,
        val shutterNs: Long?,
        val iso: Int?,
        val interviewDisclaimer: Boolean,
        val composureTrend: List<Int> = emptyList(),
        val statusSegment: Boolean = false,
        val interviewReadings: DevelopUgandaInterviewObservationEngine.InterviewRecordingSummary? = null,
        val recognition: List<RecognitionCue> = emptyList(),
        val brandSelection: DevelopUgandaBrandMetadataStore.Snapshot? = null,
        val brandCapture: Map<Tag, String> = emptyMap(),
        val brandTelemetry: List<BrandTelemetryCue> = emptyList(),
        val interviewSpeaker: String = "",
        val interviewTitleBurnIn: Boolean = false,
        val interviewMarkers: List<InterviewTakeMarker> = emptyList(),
        val interviewPlan: Plan27? = null,
        val detail28: Detail28? = null,
        val savedInterview48:Boolean=false
    )

    data class Outcome(
        val take: TakeMetadata,
        val cleanUri: Uri,
        val brandUri: Uri?,
        val detail: String,
        val recognitionUri: Uri? = null,
        val review47: Uri? = null
    ) {
        val complete: Boolean
            get() = brandUri != null
    }

    data class AssemblyClip(
        val cleanUri: Uri,
        val displayName: String,
        val mode: String,
        val trimStartMs: Long,
        val trimEndMs: Long,
    )

    data class AssemblyOutcome(
        val brandUri: Uri?,
        val detail: String,
        val clipCount: Int,
        val durationMs: Long,
    ) {
        val complete: Boolean get() = brandUri != null
    }

    private data class Request(
        val cleanUri: Uri,
        val take: TakeMetadata,
        val sourceHash: String? = null,
        val room29:Float=0f,
        val replayEdits: List<ReplayLabelEdit> = emptyList(),
        val replayResult: ((Uri?, String) -> Unit)? = null
    )

    private data class Probe(
        val width: Int,
        val height: Int,
        val durationMs: Long,
        val bitrate: Long,
        val mime: String?,
        val frameRate: Int?,
        val firstVideoTimeUs: Long,
        val lastVideoTimeUs: Long,
        val videoSamples: Long,
        val timelineFingerprint: Long,
        val hdr28: Boolean = false,
        val timestamps48:LongArray=longArrayOf(),
        val audio48:Boolean=false,
        val portrait48:Boolean=false,
        val audioMime49:String?=null
    )

    private data class PreparedAssemblyClip(
        val clip: AssemblyClip,
        val source: Probe,
        val startMs: Long,
        val endMs: Long,
        val localCues: List<DevelopUgandaCaptionCue>,
    )

    private data class AssemblyExpectation(
        val durationMs: Long,
        val firstVideoTimeUs: Long,
        val lastVideoTimeUs: Long,
        val videoSamples: Long,
        val timelineFingerprint: Long,
        val frameRate: Int,
    )

    internal val working48 get()=active || queue.isNotEmpty()
    internal var job51=""
    internal var speech51:Speech51?=null
    internal var onAnalysis48:((String,Uri,Uri)->Unit)?=null
    var onGraphProgress: ((String, Int?) -> Unit)? = null

    private val main = Handler(Looper.getMainLooper())
    private val queue = ArrayDeque<Request>()
    private var active = false
    @Volatile private var currentRequest: Request? = null
    private var transformer: Transformer? = null

    fun enqueue(cleanUri: Uri, take: TakeMetadata) {
        val permitted = take.brandSelection?.enabled
        val telemetry = take.brandTelemetry.map { cue ->
            cue.copy(fields = cue.fields.filterKeys { tag -> permitted == null || tag in permitted })
        }
        TakeReplayArchive.capture(context, cleanUri, TakeReplayData(take.takeId, take.mode,
            take.recognition, telemetry, take.interviewSpeaker, take.interviewMarkers))
        val plan31=if(take.savedInterview48)null else (context as? android.app.Activity)?.let{IslandFeed.forHost(it).picture31}
        queue.addLast(Request(cleanUri, if(plan31==null)take else take.copy(detail28=plan31)))
        main.post { startNext() }
    }

    internal fun enqueueReplay(cleanUri: Uri, data: TakeReplayData, result: (Uri?, String) -> Unit) {
        if (recordingActive()) { result(null, "Finish recording before exporting"); return }
        val take = TakeMetadata(data.takeId, data.mode, 0L, "", null, null, null, null,
            null, null, null, false, recognition = data.recognition)
        queue.addLast(Request(cleanUri, take, replayEdits = data.edits, replayResult = result))
        main.post { startNext() }
    }

    fun cancel() {
        currentRequest = null
        transformer?.cancel()
        transformer = null
        queue.clear()
        active = false
    }

    /**
     * Multi-clip BRAND assembly uses this same Media3 Transformer and overlay
     * chain. Every source URI is read-only; no CLEAN master is opened for
     * writing, renamed, deleted or replaced.
     */
    fun assembleBrand(
        clips: List<AssemblyClip>,
        assemblyId: String,
        onComplete: (AssemblyOutcome) -> Unit,
    ) {
        if (active || transformer != null) {
            onComplete(AssemblyOutcome(null, "ASSEMBLY BUSY", clips.size, 0L))
            return
        }
        if (recordingActive()) {
            onComplete(AssemblyOutcome(null, "ASSEMBLY REFUSED • RECORDING ACTIVE", clips.size, 0L))
            return
        }
        if (clips.size < 2) {
            onComplete(AssemblyOutcome(null, "ASSEMBLY NEEDS AT LEAST TWO CLEAN CLIPS", clips.size, 0L))
            return
        }
        if (clips.any { DevelopUgandaFivemods12Identity.forModeText(it.mode) == null }) {
            onComplete(AssemblyOutcome(null, "ASSEMBLY REFUSED • MODE IDENTITY UNKNOWN", clips.size, 0L))
            return
        }
        active = true
        Thread {
            val prepared = runCatching {
                val verified = clips.map { clip ->
                    val source = probeUri(clip.cleanUri)
                    require(source.durationMs > 0L) { "Source duration unavailable" }
                    val latestValidStart = (source.durationMs - 1L).coerceAtLeast(0L)
                    val start = clip.trimStartMs.coerceIn(0L, latestValidStart)
                    val end = clip.trimEndMs.coerceIn(start + 1L, source.durationMs)
                    val confirmed = DevelopUgandaTranscriptArchive.confirmedForMedia(
                        context,
                        clip.cleanUri,
                        clip.displayName,
                    )
                    val localCues = confirmed?.let { entry ->
                        DevelopUgandaTranscriptArchive.retimeForAssembly(entry.cues, start, end, 0L)
                    }.orEmpty()
                    PreparedAssemblyClip(clip, source, start, end, localCues)
                }
                verified to buildAssemblyExpectation(verified)
            }
            main.post {
                prepared.fold(
                    onSuccess = { (verified, expectation) ->
                        startAssemblyTransform(verified, expectation, assemblyId, onComplete)
                    },
                    onFailure = {
                        active = false
                        onComplete(AssemblyOutcome(null, "ASSEMBLY SOURCE VERIFICATION FAILED", clips.size, 0L))
                        startNext()
                    },
                )
            }
        }.start()
    }

    private fun startNext() {
        if (active) return
        val request = queue.pollFirst() ?: return
        currentRequest = request
        active = true

        Thread {
            val cleanProbe = runCatching { probeUri(request.cleanUri) }
            val strength=runCatching{request.take.detail28?.takeIf{it.active && it.auto && it.recover29 &&
                cleanProbe.getOrNull()?.hdr28==false}?.let {Room29.amount(context,request.cleanUri,it)} ?:0f}.getOrDefault(0f)
            val grade=runCatching{if(cleanProbe.getOrNull()?.hdr28==false)request.take.detail28?.let{
                Scene31.resolveFile(context,request.cleanUri,it)
            } else request.take.detail28}.getOrNull()
            val verified29=request.copy(room29=strength,take=request.take.copy(detail28=grade))
            val prepared = if (request.take.brandSelection?.show(Tag.INTEGRITY) == true) {
                verified29.copy(sourceHash = runCatching { cleanHash(request.cleanUri) }.getOrNull())
            } else verified29
            main.post {
                if (currentRequest !== request) return@post
                cleanProbe.fold(
                    onSuccess = { probe ->
                        currentRequest = prepared
                        val plan=prepared.take.interviewPlan
                        if(prepared.take.savedInterview48 && !probe.hdr28 && plan!=null && plan.on("Direct encoder")
                            && plan.on("Burn into video") && plan.on("Full interview board") && !plan.on("Include brand panel")
                            && prepared.take.recognition.isEmpty() && prepared.take.detail28==null){
                            quick50(prepared,probe,plan)
                        }else if(prepared.take.savedInterview48)startTransform(prepared,probe,null)
                        else if (prepared.replayResult == null) prepareReviewedCaptions(prepared, probe)
                        else startTransform(prepared, probe, null, Outcome(prepared.take, prepared.cleanUri, null, ""))
                    },
                    onFailure = {
                        complete(
                            Outcome(
                                request.take,
                                request.cleanUri,
                                null,
                                "CLEAN SAVED • BRAND MISSING • source verification failed"
                            )
                        )
                    }
                )
            }
        }.start()
    }

    private fun prepareReviewedCaptions(request: Request, cleanProbe: Probe) {
        DevelopUgandaCaptionReview.prepare(
            context = context,
            cleanUri = request.cleanUri,
            takeId = request.take.takeId,
            mode = request.take.mode,
            recordingActive = recordingActive,
        ) { confirmedCues ->
            // A null list means captions are off, unavailable, untimed or
            // explicitly declined. It can never mean an unreviewed draft.
            if (currentRequest === request) startTransform(request, cleanProbe, confirmedCues)
        }
    }

    internal fun review47(clean:Uri,analysis:Uri,doc:org.json.JSONObject,recovery:TakeMetadata?=null){
        val take=recovery ?: TakeMetadata("DU47_"+System.currentTimeMillis(),"INTERVIEW",System.currentTimeMillis(),"",null,null,null,null,null,null,null,true)
        val req=Request(clean,take)
        val prior=Outcome(take,clean,analysis,"Originals preserved")
        if(recordingActive() || active){onFinished(prior.copy(detail="Finish recording or export first"));return}
        active=true;currentRequest=req
        Thread{
            val probe=runCatching{probeUri(clean)}
            main.post{
                if(currentRequest===req)runCatching{startTransform(req,probe.getOrThrow(),null,prior,doc)}
                    .onFailure{complete(prior.copy(detail="Review unavailable · "+it.message))}
            }
        }.start()
    }

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    private fun quick50(request:Request,probe:Probe,plan:Plan27) {
        val app=context.applicationContext
        Thread(render50@{
            val scratch=File.createTempFile("interview50-", ".mp4",app.cacheDir)
            val layer=InterviewExport27(app,request.cleanUri,plan,probe.durationMs)
            val progress=onGraphProgress
            var released=false
            var partner:ReviewPartner52?=null
            try{
                val engine=Stream50.render(app,request.cleanUri,scratch,probe.timestamps48,probe.durationMs,
                    {pc->main.post{if(currentRequest===request)progress?.invoke(request.take.takeId,pc)}},
                    {currentRequest!==request}){bit,surface,time->layer.compose50(surface,time,bit)}
                layer.release();released=true
                // The event timeline depends on the final sample. Once it is immutable,
                // overlap the review encode with the analysis audio mux, validation and save.
                if(plan.on("Review master") && ReviewPartner52.safe(app,engine,probe.width,probe.height,scratch.length())){
                    val doc=org.json.JSONObject(layer.timeline52(speech51).toString())
                    partner=ReviewPartner52(app,request.cleanUri,doc,probe.timestamps48,probe.durationMs,
                        {currentRequest!==request}){pc->main.post{
                        if(currentRequest===request && partner?.report==true)progress?.invoke(request.take.takeId,pc)
                    }}
                }
                if(probe.audio48)originalSound49(request.cleanUri,probe,scratch)
                val output=probeFile(scratch)
                check(!probe.audio48 || output.audio48){"Missing audio"}
                verifyFrameAlignment(probe,output,true)
                layer.verify48(scratch)
                if(currentRequest!==request)return@render50
                val uri=publish(scratch,request.take.takeId,"FACIAL_ANALYSIS")
                layer.doc47.put("codec50",engine)
                try{layer.publish(uri,speech51,job51)}catch(e:Exception){
                    runCatching{app.contentResolver.delete(uri,null,null)}
                    throw e
                }
                android.util.Log.i("DU50","Verified "+probe.videoSamples+" frames · "+engine)
                val outcome=Outcome(request.take,request.cleanUri,uri,"Analysis ready · 1080")
                val parallel=partner
                main.post{
                    if(currentRequest!==request)return@post
                    onAnalysis48?.invoke(request.take.takeId,request.cleanUri,uri)
                    if(!plan.on("Review master"))complete(outcome)
                    else if(parallel==null)startTransform(request,probe,null,outcome,layer.doc47)
                    else parallel.report=true
                }
                if(parallel!=null){
                    val review=runCatching{
                        val file=parallel.await()
                        if(probe.audio48)originalSound49(request.cleanUri,probe,file)
                        val checked=probeFile(file)
                        check(!probe.audio48 || checked.audio48)
                        verifyFrameAlignment(probe,checked,true)
                        check(currentRequest===request)
                        val saved=publish(file,request.take.takeId,"INTERVIEW_REVIEW")
                        try{Store47.link(app,uri,saved)}catch(ex:Exception){app.contentResolver.delete(saved,null,null);throw ex}
                        saved
                    }.onFailure{android.util.Log.w("DU52","Retry review using Media3",it)}.getOrNull()
                    parallel.dispose()
                    main.post{
                        if(currentRequest!==request)return@post
                        if(review!=null)complete(outcome.copy(review47=review,detail="Analysis and review saved · FHD"))
                        else startTransform(request,probe,null,outcome,layer.doc47)
                    }
                }
            }catch(e:Throwable){
                partner?.dispose()
                android.util.Log.w("DU50","Switching to compatible renderer",e)
                if(!released)runCatching{layer.release()}
                layer.discard48()
                main.post{if(currentRequest===request)startTransform(request,probe,null)}
            } finally {scratch.delete()}
        },"interview-frames-50").start()
    }

    private fun startTransform(
        request:Request, cleanProbe:Probe, confirmedCues:List<DevelopUgandaCaptionCue>?,
        previous:Outcome?=null, reviewDoc47:org.json.JSONObject?=null, smaller48:Boolean=false
    ){
        if(currentRequest!==request)return
        try{
            encode48(request,cleanProbe,confirmedCues,previous,reviewDoc47,smaller48)
        }catch(ex:Exception){
            android.util.Log.e("DU27","Cannot start video export",ex)
            transformer=null
            if(!retry48(request,cleanProbe,confirmedCues,previous,reviewDoc47,smaller48)){
                complete(previous?.copy(detail=previous.detail+" • secondary export failed") ?:
                    Outcome(request.take,request.cleanUri,null,"Could not start export: "+ex.message))
            }
        }
    }
    private fun retry48(request:Request,probe:Probe,cues:List<DevelopUgandaCaptionCue>?,previous:Outcome?,doc:org.json.JSONObject?,already:Boolean):Boolean{
        if(already || request.take.interviewPlan?.on("Burn into video")!=true ||
            (previous!=null && doc==null) || minOf(probe.width,probe.height)<=1080)return false
        main.postDelayed({startTransform(request,probe,cues,previous,doc,true)},450L)
        return true
    }

    private fun encode48(
        request: Request,
        cleanProbe: Probe,
        confirmedCues: List<DevelopUgandaCaptionCue>?,
        previous: Outcome? = null,
        reviewDoc47:org.json.JSONObject?=null,
        smaller48:Boolean
    ) {
        val exportDirectory = File(context.cacheDir, "fivemods9_dual_output").apply { mkdirs() }
        val temp = File(exportDirectory, "${request.take.takeId}_${System.currentTimeMillis()}.mp4")
        if (temp.exists()) temp.delete()

        val overlays: MutableList<TextureOverlay> = mutableListOf()
        if(reviewDoc47!=null)overlays+=ReviewBurn47(context.applicationContext,request.cleanUri,reviewDoc47)
        else if (previous == null) overlays.addAll(brandOverlays(request, cleanProbe, confirmedCues))
        if (reviewDoc47==null && request.take.recognition.isNotEmpty()) {
            overlays += RecognitionVideoOverlay(context.applicationContext, request.cleanUri, request.take.recognition, request.replayEdits)
        }

        val effects=mutableListOf<androidx.media3.common.Effect>()
        val detail=request.take.detail28?.takeIf{it.active && it.auto && previous==null && !cleanProbe.hdr28}
        if(smaller48){
            val height=if(cleanProbe.portrait48) (1080L*maxOf(cleanProbe.width,cleanProbe.height)/minOf(cleanProbe.width,cleanProbe.height)).toInt()/2*2 else 1080
            effects+=androidx.media3.effect.Presentation.createForHeight(height)
        }
        if(detail!=null && !smaller48)effects+=DetailEffect28(detail,request.room29)
        if(overlays.isNotEmpty())effects+=OverlayEffect(overlays)
        val edited = EditedMediaItem.Builder(MediaItem.Builder().setUri(request.cleanUri).build())
            // One full-size render. Captions, graphics and face readings stay above the grade.
            .setEffects(Effects(Sound44.list(detail),effects))
            .build()
        val composition = Composition.Builder(
            listOf(EditedMediaItemSequence.withAudioAndVideoFrom(listOf(edited)))
        ).build()

        val videoBitrate = cleanProbe.bitrate
            .takeIf { it > 0L }
            ?.coerceIn(2_000_000L, if(detail!=null)150_000_000L else 80_000_000L)
            ?.toInt()
            ?: 18_000_000
        val videoMime = if(smaller48)MimeTypes.VIDEO_H264 else cleanProbe.mime?.takeIf { it.startsWith("video/") } ?: MimeTypes.VIDEO_H264
        val encoderFactory = DefaultEncoderFactory.Builder(context)
            .setRequestedVideoEncoderSettings(
                VideoEncoderSettings.Builder()
                    .setBitrate(if(smaller48)minOf(videoBitrate,20_000_000) else videoBitrate)
                    .setiFrameIntervalSeconds(2f)
                    .build()
            )
            .setRequestedAudioEncoderSettings(
                AudioEncoderSettings.Builder().setBitrate(128_000).build()
            )
            .build()

        transformer = Transformer.Builder(context)
            .setEncoderFactory(encoderFactory)
            .setVideoMimeType(videoMime)
            .setAudioMimeType(MimeTypes.AUDIO_AAC)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, result: ExportResult) {
                    transformer = null
                    Thread {
                        val outcome = runCatching {
                            val faceLayer=overlays.filterIsInstance<InterviewExport27>().firstOrNull()
                            val interview48=faceLayer!=null || reviewDoc47!=null
                            if(interview48 && cleanProbe.audio48) originalSound49(request.cleanUri,cleanProbe,temp)
                            val brandProbe = probeFile(temp)
                            if(previous==null && request.take.interviewPlan?.on("Burn into video")==true)requireNotNull(faceLayer){"Missing facial graphics layer"}
                            faceLayer?.verify48(temp)
                            verifyFrameAlignment(cleanProbe,brandProbe,interview48)
                            if(interview48 && cleanProbe.audio48 && !brandProbe.audio48)error("Audio track missing")
                            if(reviewDoc47!=null && previous!=null){
                                val uri=publish(temp, request.take.takeId,"INTERVIEW_REVIEW")
                                previous.brandUri?.let{Store47.link(context,it,uri)}
                                previous.copy(review47=uri,detail="Clean + facial analysis + review saved"+(if(smaller48 || "FHD" in previous.detail)" · FHD fallback" else ""))
                            } else if (previous != null) {
                                val variant = if (request.replayResult == null) "RECOGNITION" else "REPLAY_CORRECTED"
                                val uri = publish(temp, request.take.takeId, variant)
                                previous.copy(recognitionUri = uri, detail = previous.detail + " • BOXES AND NAMES SAVED")
                            } else {
                                val brandUri = publish(temp, request.take.takeId,if(faceLayer!=null) (if(smaller48)"FACIAL_ANALYSIS_FHD" else "FACIAL_ANALYSIS") else "BRAND")
                                if(detail!=null)main.post {
                                    for(page in Cam19.values()){
                                        val pref=Detail28.prefs(context,page)
                                        if(pref.getString("last31",null)==request.cleanUri.toString()){
                                            pref.edit().putString("copy31",brandUri.toString()).apply()
                                        }
                                    }
                                }
                                overlays.filterIsInstance<InterviewExport27>().forEach { report ->
                                    try { report.publish(brandUri,speech51,job51) }catch(err:Exception){
                                        runCatching{context.contentResolver.delete(brandUri,null,null)}
                                        throw err
                                    }
                                }
                                Outcome(
                                    request.take,
                                    request.cleanUri,
                                    brandUri,
                                    if(faceLayer!=null) (if(smaller48)"Analysis FHD" else "Analysis ready")
                                    else if (confirmedCues.isNullOrEmpty()) {
                                        "DUAL SAVED • CLEAN + BRAND • CAPTIONS NOT BURNED"
                                    } else {
                                        "DUAL SAVED • CLEAN + BRAND • REVIEWED CAPTIONS"
                                    }
                                )
                            }
                        }.getOrElse {
                            android.util.Log.e("DU27","Render validation failed",it)
                            overlays.filterIsInstance<InterviewExport27>().forEach{layer->layer.discard48()}
                            previous?.copy(detail = previous.detail + if(reviewDoc47!=null)" • REVIEW FAILED " + it.message else " • BOXES AND NAMES SAVE FAILED: " + it.message) ?: Outcome(
                                request.take,
                                request.cleanUri,
                                null,
                                "CLEAN SAVED • BRAND MISSING • render verification failed: " + it.message
                            )
                        }
                        temp.delete()
                        main.post {
                            if (currentRequest !== request) return@post
                            val layer=overlays.filterIsInstance<InterviewExport27>().firstOrNull()
                            if((outcome.brandUri==null || (reviewDoc47!=null && outcome.review47==null)) &&
                                retry48(request,cleanProbe,confirmedCues,previous,reviewDoc47,smaller48))return@post
                            if(previous==null && outcome.brandUri!=null && layer!=null){
                                onAnalysis48?.invoke(request.take.takeId,request.cleanUri,outcome.brandUri)
                            }
                            if(previous==null && outcome.brandUri!=null && layer!=null && request.take.interviewPlan?.on("Review master")==true){
                                startTransform(request,cleanProbe,null,outcome,layer.doc47)
                            }else if ((previous==null || reviewDoc47!=null) && request.take.recognition.isNotEmpty()) {
                                startTransform(request, cleanProbe, null, outcome)
                            } else complete(outcome)
                        }
                    }.start()
                }

                override fun onError(
                    composition: Composition,
                    result: ExportResult,
                    exception: ExportException
                ) {
                    transformer = null
                    temp.delete()
                    if (currentRequest !== request) return
                    android.util.Log.e("DU27","Render failed",exception)
                    overlays.filterIsInstance<InterviewExport27>().forEach{it.discard48()}
                    if(retry48(request,cleanProbe,confirmedCues,previous,reviewDoc47,smaller48))return
                    if (previous != null) {
                        val failed=previous.copy(detail = previous.detail + if(reviewDoc47!=null)" • REVIEW RENDER FAILED" else " • BOXES AND NAMES RENDER FAILED")
                        if(reviewDoc47!=null && request.take.recognition.isNotEmpty())startTransform(request,cleanProbe,null,failed) else complete(failed)
                    } else {
                        val failed = Outcome(request.take, request.cleanUri, null, "CLEAN SAVED • BRAND MISSING • render failed: " + exception.message)
                        if (request.take.recognition.isEmpty()) complete(failed)
                        else startTransform(request, cleanProbe, null, failed)
                    }
                }
            })
            .build()
            .also { encoder ->
                encoder.start(composition, temp.absolutePath)
                if (request.take.interviewDisclaimer && onGraphProgress != null) main.post(object : Runnable {
                    private val progress = androidx.media3.transformer.ProgressHolder()
                    override fun run() {
                        if (transformer !== encoder) return
                        val percent = if (encoder.getProgress(progress) == Transformer.PROGRESS_STATE_AVAILABLE) progress.progress else null
                        onGraphProgress?.invoke(request.take.takeId, percent)
                        main.postDelayed(this, 500L)
                    }
                })
            }
    }

    private fun startAssemblyTransform(
        clips: List<PreparedAssemblyClip>,
        expectation: AssemblyExpectation,
        assemblyId: String,
        onComplete: (AssemblyOutcome) -> Unit,
    ) {
        val exportDirectory = File(context.cacheDir, "fivemods9_dual_output").apply { mkdirs() }
        val temp = File(exportDirectory, "${assemblyId}_${System.currentTimeMillis()}_assembly.mp4")
        if (temp.exists()) temp.delete()

        val editedItems = clips.mapIndexed { index, prepared ->
            val duration = prepared.endMs - prepared.startMs
            val identity = DevelopUgandaFivemods12Identity.forModeText(prepared.clip.mode)
            val overlays = DevelopUgandaBrandIdentity.overlays(
                context = context,
                identity = identity,
                takeId = prepared.clip.displayName.substringBeforeLast('.'),
                durationMs = duration,
                includeEndCard = index == clips.lastIndex,
            ).toMutableList()
            if (prepared.localCues.isNotEmpty()) {
                // These cues came only from a CONFIRMED timed sidecar. Their
                // trim origin is now zero for this item; sequence concatenation
                // places them at the corresponding joined-timeline offset.
                overlays += DevelopUgandaReviewedCaptionOverlay(prepared.localCues)
            }
            val clipped = MediaItem.Builder()
                .setUri(prepared.clip.cleanUri)
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(prepared.startMs)
                        .setEndPositionMs(prepared.endMs)
                        .build(),
                )
                .build()
            EditedMediaItem.Builder(clipped)
                .setEffects(Effects(emptyList(), listOf(OverlayEffect(overlays))))
                .build()
        }
        val composition = Composition.Builder(
            listOf(EditedMediaItemSequence.withAudioAndVideoFrom(editedItems)),
        ).build()

        val firstProbe = clips.first().source
        val videoBitrate = clips.maxOf { it.source.bitrate }
            .takeIf { it > 0L }
            ?.coerceIn(2_000_000L, 80_000_000L)
            ?.toInt()
            ?: 18_000_000
        val videoMime = firstProbe.mime?.takeIf { it.startsWith("video/") } ?: MimeTypes.VIDEO_H264
        val encoderFactory = DefaultEncoderFactory.Builder(context)
            .setRequestedVideoEncoderSettings(
                VideoEncoderSettings.Builder()
                    .setBitrate(videoBitrate)
                    .setiFrameIntervalSeconds(2f)
                    .build(),
            )
            .setRequestedAudioEncoderSettings(
                AudioEncoderSettings.Builder().setBitrate(128_000).build(),
            )
            .build()

        transformer = Transformer.Builder(context)
            .setEncoderFactory(encoderFactory)
            .setVideoMimeType(videoMime)
            .setAudioMimeType(MimeTypes.AUDIO_AAC)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, result: ExportResult) {
                    transformer = null
                    Thread {
                        val outcome = runCatching {
                            val brandProbe = probeFile(temp)
                            verifyAssemblyAlignment(expectation, brandProbe)
                            val brandUri = publish(temp, assemblyId)
                            val joinedCues = mutableListOf<DevelopUgandaCaptionCue>()
                            var offset = 0L
                            clips.forEach { prepared ->
                                prepared.localCues.forEach { cue ->
                                    joinedCues += cue.copy(
                                        index = joinedCues.size + 1,
                                        startMs = cue.startMs + offset,
                                        endMs = cue.endMs + offset,
                                    )
                                }
                                offset += prepared.endMs - prepared.startMs
                            }
                            if (joinedCues.isNotEmpty()) {
                                DevelopUgandaTranscriptArchive.saveConfirmed(
                                    context,
                                    assemblyId,
                                    clips.first().clip.mode,
                                    brandUri,
                                    joinedCues,
                                )
                            }
                            AssemblyOutcome(
                                brandUri,
                                if (joinedCues.isEmpty()) {
                                    "ASSEMBLY BRAND SAVED • ${clips.size} CLIPS • NO REVIEWED CAPTIONS AVAILABLE"
                                } else {
                                    "ASSEMBLY BRAND SAVED • ${clips.size} CLIPS • REVIEWED CAPTIONS RETIMED"
                                },
                                clips.size,
                                expectation.durationMs,
                            )
                        }.getOrElse {
                            AssemblyOutcome(
                                null,
                                "CLEAN SOURCES PRESERVED • ASSEMBLY BRAND MISSING • VERIFICATION FAILED",
                                clips.size,
                                expectation.durationMs,
                            )
                        }
                        temp.delete()
                        main.post {
                            active = false
                            onComplete(outcome)
                            startNext()
                        }
                    }.start()
                }

                override fun onError(
                    composition: Composition,
                    result: ExportResult,
                    exception: ExportException,
                ) {
                    transformer = null
                    temp.delete()
                    active = false
                    onComplete(
                        AssemblyOutcome(
                            null,
                            "CLEAN SOURCES PRESERVED • ASSEMBLY BRAND MISSING • RENDER FAILED",
                            clips.size,
                            expectation.durationMs,
                        ),
                    )
                    startNext()
                }
            })
            .build()
            .also { it.start(composition, temp.absolutePath) }
    }

    private fun brandOverlays(request: Request, cleanProbe: Probe, confirmedCues: List<DevelopUgandaCaptionCue>?): List<TextureOverlay> {
        val overlays = mutableListOf<TextureOverlay>()
        val selection = request.take.brandSelection
        val plan27=request.take.interviewPlan
        if(plan27!=null && plan27.on("Burn into video") && !plan27.on("Include brand panel")) {
            // Reserve the full frame for the face anchors, calibrated chart and speaker title.
        } else if (selection != null) {
            if (selection.enabled.isNotEmpty() || selection.creditLine().isNotBlank()) {
                overlays += TimedBrandPanel(
                    selectedBrandFields(request, cleanProbe), selection.enabled,
                    request.take.brandTelemetry, selection.creditLine(), cleanProbe.durationMs,
                    request.take.capturedAtMs
                )
            }
        } else {
        overlays += DevelopUgandaBrandIdentity.overlays(
            context = context,
            identity = DevelopUgandaFivemods12Identity.forModeText(request.take.mode),
            takeId = request.take.takeId,
            durationMs = cleanProbe.durationMs,
            includeEndCard = true,
        )
        overlays += TextOverlay.createStaticTextOverlay(
            styled(brandTechnicalLine(request.take, cleanProbe)),
            StaticOverlaySettings.Builder()
                .setBackgroundFrameAnchor(-0.97f, 0.89f)
                .setOverlayFrameAnchor(-1f, 1f)
                .setScale(0.54f, 0.54f)
                .build()
        )
        }
        confirmedCues?.takeIf { it.isNotEmpty() }?.let { cues ->
            // The existing one-pass BRAND overlay chain gains a timed text
            // overlay. CLEAN remains the finalized CameraX MediaStore file and
            // is never opened for writing.
            overlays += DevelopUgandaReviewedCaptionOverlay(cues)
        }

        if (request.take.interviewDisclaimer) {
            val take = request.take
            val plan = take.interviewPlan
            if (plan != null) {
                if(plan.on("Burn into video")) {
                    overlays.add(0,InterviewExport27(context.applicationContext, request.cleanUri, plan,cleanProbe.durationMs,confirmedCues.orEmpty()))
                } else if(take.interviewTitleBurnIn) {
                    overlays += InterviewTitleOverlay(take.interviewSpeaker,take.interviewMarkers)
                }
                return overlays
            }
            if (take.interviewTitleBurnIn && (take.interviewSpeaker.isNotBlank() || take.interviewMarkers.isNotEmpty())) {
                overlays += InterviewTitleOverlay(take.interviewSpeaker, take.interviewMarkers)
            }
            val readings = request.take.interviewReadings ?:
                DevelopUgandaInterviewObservationEngine.InterviewRecordingSummary(emptyList(), false, false)
            val shortEdge = minOf(cleanProbe.width, cleanProbe.height).takeIf { it > 0 } ?: 1080
            val scale = shortEdge * 0.95f / 1024f
            overlays += InterviewReadingPanel(readings, StaticOverlaySettings.Builder()
                .setBackgroundFrameAnchor(0f, -0.95f)
                .setOverlayFrameAnchor(0f, -1f)
                .setScale(scale, scale)
                .build())
        }
        return overlays
    }

    private fun complete(outcome: Outcome) {
        val result = currentRequest?.replayResult
        currentRequest = null
        active = false
        if (result == null) onFinished(outcome)
        else result(outcome.recognitionUri, if (outcome.recognitionUri == null)
            "Corrected copy could not be saved." else "Corrected copy saved to Gallery")
        startNext()
    }

    private fun cleanHash(uri: Uri): String? {
        val digest = MessageDigest.getInstance("SHA-256")
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val buffer = ByteArray(128 * 1024)
            while (true) {
                val count = stream.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        } ?: return null
        return digest.digest().joinToString("") { String.format(Locale.US, "%02x", it.toInt() and 0xff) }
    }

    private fun selectedBrandFields(request: Request, probe: Probe): Map<Tag, String?> {
        val take = request.take
        val selection = requireNotNull(take.brandSelection)
        val identity = DevelopUgandaFivemods12Identity.forModeText(take.mode)
        val camera = listOfNotNull(identity?.burnLabel ?: take.mode, "${probe.width}×${probe.height}", probe.frameRate?.let { "$it fps" },
            take.shutterNs?.takeIf { it > 0 }?.let { "1/${max(1L, 1_000_000_000L / it)} s" },
            take.iso?.let { "ISO $it" }).joinToString(" · ")
        return take.brandCapture + mapOf(
            Tag.BRAND to listOf(selection.displayName, selection.organization).filter { it.isNotBlank() }.joinToString("\n"),
            Tag.REPORTER to take.operator,
            Tag.VERSION to "Develop Uganda ${context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()}",
            Tag.STORY to listOfNotNull(take.brandCapture[Tag.STORY], "Take ${take.takeId}").joinToString(" · "),
            Tag.DATE_TIME to SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.US).format(Date(take.capturedAtMs)),
            Tag.LOCATION to take.locationName,
            Tag.GPS_COORDS to take.latitude?.let { lat ->
                take.longitude?.let { lon -> String.format(Locale.US, "GPS %.5f, %.5f", lat, lon) }
            },
            Tag.ALTITUDE to take.altitudeM?.let { String.format(Locale.US, "Altitude %.0f m", it) },
            Tag.WEATHER to take.weather,
            Tag.CAMERA_MODE to camera,
            Tag.INTEGRITY to request.sourceHash?.let { "Clean SHA-256\n$it" }
        )
    }

    private fun brandTechnicalLine(take: TakeMetadata, probe: Probe): String = buildString {
        append("TECH ")
        if (probe.width > 0 && probe.height > 0) append("${probe.width}x${probe.height}")
        probe.frameRate?.takeIf { it > 0 }?.let { append(" | ${it}FPS") }
        take.shutterNs?.takeIf { it > 0L }?.let { ns ->
            val denominator = max(1L, (1_000_000_000L + ns / 2L) / ns)
            append(" | 1/").append(denominator)
        }
        take.iso?.takeIf { it > 0 }?.let { append(" | ISO ").append(it) }
        probe.mime?.removePrefix("video/")?.uppercase(Locale.US)?.let { append(" | ").append(it) }
        probe.bitrate.takeIf { it > 0L }?.let {
            append(String.format(Locale.US, " | %.1f Mbps", it / 1_000_000.0))
        }
        take.operator
            .takeIf { it.isNotBlank() && !it.equals("CITIZEN", ignoreCase = true) }
            ?.let { append('\n').append("OP ").append(it) }
    }

    // The composition encoder can pad a short microphone track to the end of the
    // picture. Use the actual take instead. Preserve AAC packets and original A/V
    // offsets. Legacy AMR capture needs AAC encoding for a standard MP4 container.
    private fun originalSound49(source:Uri, clean:Probe, picture:File) {
        val result=File(picture.parentFile,picture.nameWithoutExtension+"_sound.mp4")
        val audio=if(clean.audioMime49=="audio/mp4a-latm")listOf("-c:a","copy")
            else listOf("-c:a","aac","-ar","48000","-b:a","128000")
        fun merge(path:String):Boolean {
            val args=listOf("-nostdin","-v","error","-y","-copyts","-i",picture.absolutePath,"-i",path,
                "-map","0:v:0","-map","1:a:0","-map_metadata","0","-c:v","copy")+
                audio+listOf("-avoid_negative_ts","disabled","-movflags","+faststart",result.absolutePath)
            val session=com.arthenica.ffmpegkit.FFmpegKit.executeWithArguments(args.toTypedArray())
            return com.arthenica.ffmpegkit.ReturnCode.isSuccess(session.returnCode) && result.length()>0L
        }
        try {
            val done=context.contentResolver.openFileDescriptor(source,"r")?.use{pfd->
                merge("/proc/self/fd/"+pfd.fd)
            }==true
            if(!done) {
                // Some document providers do not allow a second open of the fd.
                val copy=File.createTempFile("take49-",".mp4",picture.parentFile)
                try {
                    requireNotNull(context.contentResolver.openInputStream(source)).use{input->
                        copy.outputStream().use{output->input.copyTo(output)}
                    }
                    check(merge(copy.absolutePath)){"Could not attach original interview sound"}
                } finally {copy.delete()}
            }
            check(result.renameTo(picture)){"Could not finalise interview sound"}
        } finally {result.delete()}
    }

    private fun verifyFrameAlignment(clean: Probe, brand: Probe, interview48:Boolean=false) {
        if (clean.videoSamples <= 0L || brand.videoSamples <= 0L) error("No video samples")
        if (clean.videoSamples != brand.videoSamples) error("Video sample count differs")
        val fps = clean.frameRate?.takeIf { it > 0 } ?: 30
        val durationToleranceMs = max(40L, 1_000L / fps.toLong())
        if (abs(clean.durationMs - brand.durationMs) > durationToleranceMs) {
            error("Duration differs")
        }
        if (abs(clean.firstVideoTimeUs - brand.firstVideoTimeUs) > 1_000L) {
            error("Timeline origin differs")
        }
        val frameToleranceUs = durationToleranceMs * 1_000L
        if (abs(clean.lastVideoTimeUs - brand.lastVideoTimeUs) > frameToleranceUs) {
            error("Timeline end differs")
        }
        if (clean.timelineFingerprint != brand.timelineFingerprint &&
            !(interview48 && InterviewBurn48.aligned(clean.timestamps48,brand.timestamps48))) {
            error("Frame timestamp sequence differs")
        }
    }

    private fun buildAssemblyExpectation(clips: List<PreparedAssemblyClip>): AssemblyExpectation {
        var samples = 0L
        var firstUs = -1L
        var lastUs = -1L
        var fingerprint = 1_125_899_906_842_597L
        var outputOffsetUs = 0L
        var frameRate = clips.firstNotNullOfOrNull { it.source.frameRate?.takeIf { rate -> rate > 0 } } ?: 30

        clips.forEach { prepared ->
            val extractor = MediaExtractor()
            try {
                extractor.setDataSource(context, prepared.clip.cleanUri, null)
                var videoTrack = -1
                for (index in 0 until extractor.trackCount) {
                    val format = extractor.getTrackFormat(index)
                    if (format.getString(MediaFormat.KEY_MIME)?.startsWith("video/") == true) {
                        videoTrack = index
                        break
                    }
                }
                require(videoTrack >= 0) { "Assembly source has no video track" }
                extractor.selectTrack(videoTrack)
                val startUs = prepared.startMs * 1_000L
                val endUs = prepared.endMs * 1_000L
                val times = presentationTimes(extractor, startUs, endUs)
                require(times.isNotEmpty()) { "Assembly trim contains no video samples" }
                for (sourceTimeUs in times) {
                    val globalUs = outputOffsetUs + sourceTimeUs - times.first()
                    if (firstUs < 0L) firstUs = globalUs
                    lastUs = globalUs
                    samples += 1L
                    fingerprint = fingerprint * 31L + globalUs
                }
            } finally {
                runCatching { extractor.release() }
            }
            outputOffsetUs += (prepared.endMs - prepared.startMs) * 1_000L
        }
        require(samples > 0L) { "Assembly has no measured video samples" }
        return AssemblyExpectation(
            durationMs = clips.sumOf { it.endMs - it.startMs },
            firstVideoTimeUs = firstUs,
            lastVideoTimeUs = lastUs,
            videoSamples = samples,
            timelineFingerprint = fingerprint,
            frameRate = frameRate,
        )
    }

    private fun verifyAssemblyAlignment(expected: AssemblyExpectation, brand: Probe) {
        if (expected.videoSamples <= 0L || brand.videoSamples <= 0L) error("No video samples")
        if (expected.videoSamples != brand.videoSamples) error("Video sample count differs")
        val durationToleranceMs = max(40L, 1_000L / expected.frameRate.toLong())
        if (abs(expected.durationMs - brand.durationMs) > durationToleranceMs) {
            error("Duration differs")
        }
        if (abs(expected.firstVideoTimeUs - brand.firstVideoTimeUs) > 1_000L) {
            error("Timeline origin differs")
        }
        val frameToleranceUs = durationToleranceMs * 1_000L
        if (abs(expected.lastVideoTimeUs - brand.lastVideoTimeUs) > frameToleranceUs) {
            error("Timeline end differs")
        }
        if (expected.timelineFingerprint != brand.timelineFingerprint) {
            error("Frame timestamp sequence differs")
        }
    }

    private fun probeUri(uri: Uri): Probe {
        val retriever = MediaMetadataRetriever()
        val extractor = MediaExtractor()
        return try {
            retriever.setDataSource(context, uri)
            extractor.setDataSource(context, uri, null)
            buildProbe(
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0,
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0,
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L,
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toLongOrNull() ?: 0L,
                extractor
            )
        } finally {
            runCatching { retriever.release() }
            runCatching { extractor.release() }
        }
    }

    private fun probeFile(file: File): Probe {
        val retriever = MediaMetadataRetriever()
        val extractor = MediaExtractor()
        return try {
            retriever.setDataSource(file.absolutePath)
            extractor.setDataSource(file.absolutePath)
            buildProbe(
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0,
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0,
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L,
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toLongOrNull() ?: 0L,
                extractor
            )
        } finally {
            runCatching { retriever.release() }
            runCatching { extractor.release() }
        }
    }

    /** Extractor packets may be in decode order (B-frames). Compare the exact PTS multiset in display order. */
    private fun presentationTimes(extractor: MediaExtractor, startUs: Long = 0L, endUs: Long = Long.MAX_VALUE): LongArray {
        var times = LongArray(1024)
        var count = 0
        while (true) {
            val time = extractor.sampleTime
            if (time < 0L) break
            if (time >= startUs && time < endUs) {
                if (count == times.size) times = times.copyOf(times.size * 2)
                times[count++] = time
            }
            if (!extractor.advance()) break
        }
        return times.copyOf(count).apply { sort() }
    }

    private fun buildProbe(
        width: Int,
        height: Int,
        durationMs: Long,
        bitrate: Long,
        extractor: MediaExtractor
    ): Probe {
        var track = -1
        var mime: String? = null
        var frameRate: Int? = null
        var hdr28=false
        val audioMime49=(0 until extractor.trackCount).firstNotNullOfOrNull{index->
            extractor.getTrackFormat(index).getString(MediaFormat.KEY_MIME)?.takeIf{it.startsWith("audio/")}
        }
        val audio48=audioMime49!=null
        for (index in 0 until extractor.trackCount) {
            val format = extractor.getTrackFormat(index)
            val candidate = format.getString(MediaFormat.KEY_MIME)
            if (candidate?.startsWith("video/") == true) {
                track = index
                hdr28=Detail28.hdr(format)
                mime = candidate
                frameRate = if (format.containsKey(MediaFormat.KEY_FRAME_RATE)) {
                    format.getInteger(MediaFormat.KEY_FRAME_RATE)
                } else {
                    null
                }
                break
            }
        }
        if (track < 0) error("Video track unavailable")
        extractor.selectTrack(track)
        val times = presentationTimes(extractor)
        val fingerprint = times.fold(1_125_899_906_842_597L) { hash, time -> hash * 31L + time }
        return Probe(
            width,
            height,
            durationMs,
            bitrate,
            mime,
            frameRate,
            times.firstOrNull() ?: -1L,
            times.lastOrNull() ?: -1L,
            times.size.toLong(),
            fingerprint, hdr28,times,audio48,
            extractor.getTrackFormat(track).let{fmt->
                val swap=fmt.containsKey(MediaFormat.KEY_ROTATION) && fmt.getInteger(MediaFormat.KEY_ROTATION)%180!=0
                if(swap)width>height else height>width
            }, audioMime49
        )
    }

    private fun publish(temp: File, takeId: String, variant: String = "BRAND"): Uri {
        if (!temp.exists() || temp.length() <= 0L) error("Brand render is empty")
        val safeId = takeId.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val values = ContentValues().apply {
            val name48=when{
                variant.startsWith("FACIAL_ANALYSIS")->"02_${variant}_${safeId}.mp4"
                variant=="INTERVIEW_REVIEW"->"03_REVIEW_${safeId}.mp4"
                else->"${safeId}_${variant}.mp4"
            }
            put(MediaStore.Video.Media.DISPLAY_NAME,name48)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.RELATIVE_PATH,when {
                    variant.startsWith("FACIAL_ANALYSIS")->"Movies/DU Facial Analysis"
                    variant=="INTERVIEW_REVIEW"->"Movies/DU Interview Review"
                    else->"Movies/develop.uganda"
                })
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
        }
        val uri = context.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
            ?: error("Could not create BRAND output")
        try {
            context.contentResolver.openOutputStream(uri, "w")?.use { output ->
                FileInputStream(temp).use { input -> input.copyTo(output, 1024 * 1024) }
            } ?: error("Could not write BRAND output")
            if(variant.startsWith("FACIAL_ANALYSIS") || variant=="INTERVIEW_REVIEW"){
                val size=context.contentResolver.openFileDescriptor(uri,"r")?.use{it.statSize}
                check(size==temp.length()){"Published interview movie size changed"}
                val r=MediaMetadataRetriever()
                try{
                    r.setDataSource(context,uri)
                    check(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO)=="yes")
                    check((r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?:0L)>0L)
                }finally{r.release()}
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                context.contentResolver.update(
                    uri,
                    ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) },
                    null,
                    null
                )
            }
            return uri
        } catch (failure: Exception) {
            runCatching { context.contentResolver.delete(uri, null, null) }
            throw failure
        }
    }

    private companion object {
        fun styled(value: String): SpannableString = SpannableString(value).apply {
            setSpan(ForegroundColorSpan(Color.WHITE), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(AbsoluteSizeSpan(34), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(TypefaceSpan("monospace"), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        fun sparkline(values: List<Int>): String {
            val glyphs = "▁▂▃▄▅▆▇█"
            return values.takeLast(24).joinToString("") { value ->
                glyphs[((value.coerceIn(0, 100) * (glyphs.length - 1)) / 100)].toString()
            }
        }
    }
}
