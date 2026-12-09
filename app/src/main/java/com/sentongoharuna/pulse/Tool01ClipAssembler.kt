package com.sentongoharuna.pulse

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import java.io.File
import kotlin.math.abs

@OptIn(UnstableApi::class)
internal class Tool01ClipAssembler(
    private val context: Context,
    private val update: (state: String, message: String, percent: Int?) -> Unit,
) {
    private data class Source(val durationMs: Long, val portrait: Boolean)
    private val main = Handler(Looper.getMainLooper())
    private var generation = 0
    private var transformer: Transformer? = null
    private var inFlight: File? = null
    private var ready: File? = null
    var busy = false
        private set
    val canSave get() = ready != null && !busy

    fun start(uris: List<Uri>) {
        if (busy) return
        if (uris.size !in 2..12) {
            update(if (canSave) "ready" else "idle", "Choose between 2 and 12 clips.", null)
            return
        }
        val token = ++generation
        busy = true
        update("working", "Reading ${uris.size} clips…", null)
        Thread({
            val sources = runCatching { uris.map(::readSource) }
            main.post {
                if (token != generation) return@post
                sources.fold(
                    onSuccess = { render(uris, it, token) },
                    onFailure = { finishWithoutOutput("One of the selected clips could not be read.") },
                )
            }
        }, "tool01-clip-probe").start()
    }

    private fun readSource(uri: Uri): Source {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val duration = requireNotNull(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull())
            val width = requireNotNull(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull())
            val height = requireNotNull(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull())
            val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            require(duration > 0 && width > 0 && height > 0)
            Source(duration, if (rotation == 90 || rotation == 270) width > height else height > width)
        } finally {
            retriever.release()
        }
    }

    private fun render(uris: List<Uri>, sources: List<Source>, token: Int) {
        runCatching {
            val file = File.createTempFile("tool01-assembly-", ".mp4", context.cacheDir)
            file.delete()
            inFlight = file
            val portrait = sources.first().portrait
            fun fit() = Presentation.createForWidthAndHeight(
                if (portrait) 720 else 1280, if (portrait) 1280 else 720, Presentation.LAYOUT_SCALE_TO_FIT,
            )
            val items = uris.map { uri ->
                EditedMediaItem.Builder(MediaItem.fromUri(uri))
                    .setEffects(Effects(emptyList(), listOf(fit())))
                    .build()
            }
            val composition = Composition.Builder(
                listOf(EditedMediaItemSequence.withAudioAndVideoFrom(items)),
            ).build()
            val expectedDuration = sources.sumOf { it.durationMs }
            val clipCount = uris.size
            val worker = Transformer.Builder(context)
                .setVideoMimeType(MimeTypes.VIDEO_H264)
                .setAudioMimeType(MimeTypes.AUDIO_AAC)
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        if (token != generation) return
                        transformer = null
                        update("working", "Checking the assembled video…", null)
                        Thread({
                            val duration = runCatching { readSource(Uri.fromFile(file)).durationMs }.getOrNull()
                            main.post {
                                if (token != generation) return@post
                                if (duration == null || abs(duration - expectedDuration) > maxOf(500L, expectedDuration / 20)) {
                                    finishWithoutOutput("The assembled clip did not pass its duration check.")
                                } else {
                                    inFlight = null
                                    ready?.delete()
                                    ready = file
                                    busy = false
                                    update("ready", "$clipCount clips assembled. Save the MP4.", null)
                                }
                            }
                        }, "tool01-assembly-check").start()
                    }

                    override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                        if (token != generation) return
                        transformer = null
                        finishWithoutOutput("Clip assembly failed. Check that the clips play on your device.")
                    }
                }).build()
            transformer = worker
            worker.start(composition, file.absolutePath)
            update("working", "Assembling $clipCount clips…", null)
            val progress = ProgressHolder()
            main.post(object : Runnable {
                override fun run() {
                    if (transformer !== worker || token != generation) return
                    val percent = if (worker.getProgress(progress) == Transformer.PROGRESS_STATE_AVAILABLE)
                        progress.progress else null
                    update("working", "Assembling $clipCount clips…", percent)
                    main.postDelayed(this, 250)
                }
            })
        }.onFailure {
            transformer?.cancel()
            transformer = null
            finishWithoutOutput("Clip assembly could not start.")
        }
    }

    private fun finishWithoutOutput(message: String) {
        inFlight?.delete()
        inFlight = null
        busy = false
        update(if (canSave) "ready" else "idle", message, null)
    }

    fun cancel() {
        generation++
        transformer?.cancel()
        transformer = null
        finishWithoutOutput("Assembly cancelled.")
    }

    fun save(uri: Uri) {
        val file = ready?.takeUnless { busy } ?: return
        val token = generation
        ready = null
        busy = true
        update("saving", "Saving the assembled MP4…", null)
        Thread({
            val saved = runCatching {
                requireNotNull(context.contentResolver.openOutputStream(uri, "wt")).use { output ->
                    file.inputStream().use { it.copyTo(output) }
                }
            }.isSuccess
            main.post {
                if (token != generation || saved) file.delete()
                if (token != generation) return@post
                busy = false
                if (!saved) ready = file
                update(if (saved) "idle" else "ready", if (saved) "Assembled MP4 saved." else "Save failed. Try again.", null)
            }
        }, "tool01-assembly-save").start()
    }

    fun dispose() {
        generation++
        transformer?.cancel()
        transformer = null
        inFlight?.delete()
        inFlight = null
        ready?.delete()
        ready = null
        busy = false
    }
}
