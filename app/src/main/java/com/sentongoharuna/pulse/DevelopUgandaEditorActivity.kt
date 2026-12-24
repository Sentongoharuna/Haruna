package com.sentongoharuna.pulse

import android.content.ContentUris
import android.content.ContentValues
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.effect.Brightness
import androidx.media3.effect.Presentation
import androidx.media3.effect.OverlayEffect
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
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import java.io.File
import java.io.FileInputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(UnstableApi::class)
class DevelopUgandaEditorActivity : AppCompatActivity() {

    private lateinit var playerView: PlayerView
    private lateinit var statusView: TextView
    private lateinit var sourceView: TextView
    private lateinit var startSeek: SeekBar
    private lateinit var endSeek: SeekBar
    private lateinit var startLabel: TextView
    private lateinit var endLabel: TextView
    private lateinit var previewCutButton: Button
    private lateinit var musicLane: Button
    private lateinit var clipStrip: LinearLayout
    private var editorPage = 0
    private var expandedPreview = false
    private var audioSelected = false
    private lateinit var contextTools: LinearLayout
    private lateinit var frameControls: LinearLayout
    private lateinit var frameReadout: TextView
    private val indexes = android.util.LruCache<Uri, ClipFrames>(4)
    private val indexing = java.util.concurrent.Executors.newSingleThreadExecutor()
    private var indexJob: java.util.concurrent.Future<*>? = null
    private var requestedIndex: Uri? = null
    private val trackTools by lazy { ClipTrackTools(this) }

    private lateinit var mediaBin: android.widget.GridLayout
    private lateinit var trackSummary: TextView
    private lateinit var sequenceSeek: SeekBar
    private val thumbnails = java.util.concurrent.Executors.newSingleThreadExecutor()
    private val thumbnailCache = android.util.LruCache<Uri, android.graphics.Bitmap>(36)
    private lateinit var assemblyView: TextView
    private lateinit var filmstripView: DevelopUgandaFilmstripView
    private lateinit var filmstripToggle: TextView
    private lateinit var resultStateView: DevelopUgandaResultStateView

    private var player: ExoPlayer? = null
    private var transformer: Transformer? = null
    private var assemblyExporter: DevelopUgandaFivemods9DualOutputExporter? = null

    private var sourceUri: Uri? = null
    private var exportedUri: Uri? = null
    private var socialMasterUri: Uri? = null
    private var socialMasterLabel: String = ""
    private lateinit var customOutputSummary: TextView

    private enum class OutputFrame(val label: String, val width: Int, val height: Int) {
        PORTRAIT_HD("Portrait HD · 720×1280", 720, 1280),
        PORTRAIT_FULL_HD("Portrait Full HD · 1080×1920", 1080, 1920),
        LANDSCAPE_HD("Landscape HD · 1280×720", 1280, 720),
        LANDSCAPE_FULL_HD("Landscape Full HD · 1920×1080", 1920, 1080),
        CLASSIC("Classic 4:3 · 1440×1080", 1440, 1080),
        FEED("Portrait 4:5 · 864×1080", 864, 1080),
        SQUARE("Square · 1080×1080", 1080, 1080),
    }

    private data class CustomOutput(
        val frame: OutputFrame,
        val videoMbps: Int,
        val audioKbps: Int,
        val includeAudio: Boolean,
        val fillFrame: Boolean,
        val title: String,
        val credit: String,
        val showExportDate: Boolean,
        val fileName: String,
    ) {
        val summary: String
            get() {
                val sound = if (includeAudio) "Audio $audioKbps kbps" else "No audio track"
                val framing = if (fillFrame) "Fill frame" else "Fit whole picture"
                val details = buildList {
                    if (title.isNotBlank()) add("title")
                    if (credit.isNotBlank()) add("credit")
                    if (showExportDate) add("export date")
                }.joinToString().ifBlank { "No added text" }
                val name = fileName.ifBlank { "Automatic filename" }
                return "${frame.label} • MP4 • $framing • Video $videoMbps Mbps • $sound\n$details • $name"
            }
    }

    private val videoRates = listOf(4, 8, 12, 16)
    private val audioRates = listOf(96, 128, 192, 256)

    private fun outputPrefs() = duSharedPreferences("du_editor_custom_output", MODE_PRIVATE)

    private fun customOutput(): CustomOutput {
        val prefs = outputPrefs()
        val frame = prefs.getString("frame", null)
        return CustomOutput(
            OutputFrame.entries.firstOrNull { it.name == frame } ?: OutputFrame.PORTRAIT_FULL_HD,
            prefs.getInt("video_mbps", 8).takeIf { it in videoRates } ?: 8,
            prefs.getInt("audio_kbps", 128).takeIf { it in audioRates } ?: 128,
            includeAudio = prefs.getBoolean("include_audio", true),
            fillFrame = prefs.getBoolean("fill_frame", false),
            title = prefs.getString("overlay_title", "").orEmpty(),
            credit = prefs.getString("overlay_credit", "").orEmpty(),
            showExportDate = prefs.getBoolean("show_export_date", false),
            fileName = prefs.getString("file_name", "").orEmpty(),
        )
    }

    private var durationMs = 0L
    private var previewingCut = false
    private var firstFrameRendered = false
    private val assemblyClips = mutableListOf<AssemblySelection>()
    private var assemblySelectedIndex = -1
    private var filmstripMode = DevelopUgandaCameraPage.MAIN

    private data class AssemblySelection(
        val uri: Uri,
        val displayName: String,
        val mode: String,
        val durationMs: Long,
        val trimStartMs: Long,
        val trimEndMs: Long,
        val markCount: Int,
        val style: TimelineStyle = TimelineStyle(),
        val hasAudio: Boolean? = null,
    )

    private data class Draft(val clips: List<AssemblySelection>, val index: Int, val music: Uri?)
    private var music: Uri? = null
    private val undo = ArrayDeque<Draft>()
    private val redo = ArrayDeque<Draft>()
    private fun snapshot() = Draft(assemblyClips.toList(), assemblySelectedIndex, music)
    private fun checkpoint() {
        if (undo.size >= 32) undo.removeFirst()
        undo.addLast(snapshot())
        redo.clear()
    }
    private fun history(back: Boolean) {
        val from = if (back) undo else redo
        val to = if (back) redo else undo
        val saved = from.removeLastOrNull() ?: return toast(if (back) "Nothing to undo" else "Nothing to redo")
        to.addLast(snapshot())
        restoreDraft(saved)
    }

    private fun restoreDraft(draft: Draft) {
        assemblyClips.clear()
        assemblyClips.addAll(draft.clips)
        assemblySelectedIndex = draft.index.coerceAtMost(assemblyClips.lastIndex)
        music = draft.music
        refreshAssemblyView()
        if (assemblySelectedIndex in assemblyClips.indices) previewAssemblyClip()
    }

    private var overlayTarget: Pair<Int,AssemblySelection>? = null
    private val overlayPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val target=overlayTarget
        overlayTarget=null
        if(uri!=null && target!=null) {
            val (index,clip)=target
            if(assemblyClips.getOrNull(index)!=clip) return@registerForActivityResult
            runCatching {
                contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION)
                val photo=contentResolver.getType(uri)?.startsWith("image/")==true
                val duration=if(photo) clip.trimEndMs-clip.trimStartMs else withEditorRetriever {reader->
                    reader.setDataSource(this,uri)
                    requireNotNull(reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)).toLong()
                }
                require(duration>0)
                val layer=TimelineLayer(uri.toString(),displayName(uri),photo,clip.trimStartMs,minOf(duration,clip.trimEndMs-clip.trimStartMs))
                val layers=clip.style.layers+layer
                checkpoint()
                val added=clip.copy(style=clip.style.copy(layers=layers))
                assemblyClips[index]=added
                refreshAssemblyView();previewAssemblyClip()
                overlayControls(index,added).edit(layers.lastIndex)
            }.onFailure { toast("Could not open overlay · ${it.message.orEmpty()}") }
        }
    }
    private fun overlayControls(index:Int,clip:AssemblySelection)=CompositeControls(this,clip.style.layers){ layers->
        if(assemblyClips.getOrNull(index)==clip){
            checkpoint();assemblyClips[index]=clip.copy(style=clip.style.copy(layers=layers))
            refreshAssemblyView();previewAssemblyClip()
        }
    }

    private lateinit var clipGradeButton: Button
    private var studioClipIndex = -1
    private var studioClipKey: String? = null
    private fun clipKey(c: AssemblySelection) = org.json.JSONArray(listOf(c.uri.toString(),c.trimStartMs,c.trimEndMs,c.style.grade.json().toString())).toString()
    private fun openClipStudio() {
        val clip = assemblyClips.getOrNull(assemblySelectedIndex) ?: return
        studioClipIndex = assemblySelectedIndex
        studioClipKey = clipKey(clip)
        val at = (player?.currentPosition ?: clip.trimStartMs).coerceIn(clip.trimStartMs,maxOf(clip.trimStartMs,clip.trimEndMs-1))
        player?.pause()
        clipStudio.launch(android.content.Intent(this,DevelopUgandaColorStudioActivity::class.java)
            .putExtra(DevelopUgandaColorStudioActivity.EXTRA_SCOPE,"TIMELINE_STUDIO")
            .putExtra(DevelopUgandaColorStudioActivity.CLIP_URI,clip.uri.toString())
            .putExtra(DevelopUgandaColorStudioActivity.CLIP_PHOTO,clip.style.photo)
            .putExtra(DevelopUgandaColorStudioActivity.CLIP_TIME,at)
            .putExtra(DevelopUgandaColorStudioActivity.CLIP_START,clip.trimStartMs)
            .putExtra(DevelopUgandaColorStudioActivity.CLIP_END,clip.trimEndMs)
            .putExtra(DevelopUgandaColorStudioActivity.IMPORTED_LABEL,clip.style.grade.lutName.takeIf {
                clip.style.grade.lut.isNotBlank() && clip.style.grade.studioRecipe.isBlank()
            })
            .putExtra(DevelopUgandaColorStudioActivity.RECIPE,clip.style.grade.studioRecipe))
    }
    private val clipStudio = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val index = studioClipIndex
        val expected = studioClipKey
        studioClipIndex = -1; studioClipKey = null
        val data = result.data
        if (result.resultCode != RESULT_OK || data == null) return@registerForActivityResult
        val clip = assemblyClips.getOrNull(index)
        if (clip == null || expected != clipKey(clip)) {
            toast("The clip changed before the look was applied"); return@registerForActivityResult
        }
        val fileName = data.getStringExtra(DevelopUgandaColorStudioActivity.RESULT_FILE)
        val file = fileName?.takeIf { it.matches(Regex("grade-studio-[0-9a-f]{64}\\.bin")) }?.let { File(filesDir,it) }
        if (fileName != null && (file == null || !file.isFile)) {
            toast("The grade file could not be opened"); return@registerForActivityResult
        }
        val label = data.getStringExtra(DevelopUgandaColorStudioActivity.RESULT_LABEL).orEmpty()
        val mix = if (file != null && clip.style.grade.lut.isNotBlank()) clip.style.grade.lutAmount else 100
        val grade = clip.style.grade.copy(lut=file?.absolutePath.orEmpty(),lutName=if (file == null) "" else label,lutAmount=mix,
            studioRecipe=data.getStringExtra(DevelopUgandaColorStudioActivity.RECIPE).orEmpty())
        if (grade != clip.style.grade) {
            checkpoint()
            assemblyClips[index]=clip.copy(style=clip.style.copy(grade=grade))
            refreshAssemblyView()
            if (assemblySelectedIndex == index) previewAssemblyClip()
        }
        toast(if (file == null) "Clip LUT cleared" else "Applied $label to this clip")
    }

    private var lutTarget: Pair<Int,AssemblySelection>? = null
    private val lutPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val target=lutTarget
        lutTarget=null
        if(uri!=null && target!=null) {
            val (index,clip)=target
            val name=displayName(uri)
            Thread {
                val file=File(filesDir,"grade-${java.util.UUID.randomUUID()}.bin")
                val result=runCatching {
                    requireNotNull(contentResolver.openInputStream(uri)).use { importGradeCube(it,file) }
                }
                runOnUiThread {
                    if(isDestroyed || isFinishing || result.isFailure || assemblyClips.getOrNull(index)!=clip) {
                        file.delete()
                        if(!isDestroyed && !isFinishing) toast(result.exceptionOrNull()?.message ?: "Clip changed during import")
                    } else {
                        checkpoint()
                        assemblyClips[index]=clip.copy(style=clip.style.copy(grade=clip.style.grade.copy(lut=file.absolutePath,lutName=name,lutAmount=100,studioRecipe="")))
                        refreshAssemblyView()
                        if(assemblySelectedIndex==index) previewAssemblyClip()
                        toast("LUT applied · $name")
                    }
                }
            }.start()
        }
    }

    private val voicePicker = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val uri=result.data?.data
        if (result.resultCode==RESULT_OK && uri!=null) {
            val copy=File.createTempFile("voiceover-",".audio",filesDir)
            Thread {
                val saved=runCatching { requireNotNull(contentResolver.openInputStream(uri)).use { input ->
                    copy.outputStream().use { input.copyTo(it) }
                }; require(copy.length()>0) }
                runOnUiThread {
                    if(isDestroyed || isFinishing || saved.isFailure) { copy.delete(); if(!isDestroyed)toast("Could not save voiceover") }
                    else { checkpoint();music=Uri.fromFile(copy);refreshAssemblyView();toast("Voiceover added as the timeline soundtrack") }
                }
            }.start()
        }
    }
    private var narrationEngine: android.speech.tts.TextToSpeech?=null
    private fun narration() {
        val input=android.widget.EditText(this).apply { hint="Narration text";maxLines=6 }
        DevelopUgandaDialogStyler.PageBuilder(this).setTitle("Generate narration for the soundtrack").setView(input)
            .setNegativeButton("Cancel",null).setPositiveButton("Generate"){_,_->
                val words=input.text.toString().trim()
                if(words.isEmpty() || words.length>android.speech.tts.TextToSpeech.getMaxSpeechInputLength()) return@setPositiveButton toast("Enter a shorter narration")
                if(narrationEngine!=null) return@setPositiveButton toast("Narration is already processing")
                val file=File.createTempFile("narration-",".wav",filesDir)
                fun finish(ok:Boolean) = runOnUiThread {
                    narrationEngine?.shutdown();narrationEngine=null
                    if(!ok || isDestroyed || isFinishing || file.length()==0L) { file.delete();if(!isDestroyed)toast("Narration unavailable with this speech engine") }
                    else { checkpoint();music=Uri.fromFile(file);refreshAssemblyView();toast("Narration added as the timeline soundtrack") }
                }
                narrationEngine=android.speech.tts.TextToSpeech(applicationContext){ ready->
                    val engine=narrationEngine
                    if(ready!=android.speech.tts.TextToSpeech.SUCCESS || engine==null) finish(false)
                    else {
                        engine.setOnUtteranceProgressListener(object:android.speech.tts.UtteranceProgressListener(){
                            override fun onStart(id:String?) {}
                            override fun onDone(id:String?) { finish(true) }
                            @Deprecated("Legacy engine callback") override fun onError(id:String?) { finish(false) }
                        })
                        if(engine.synthesizeToFile(words,android.os.Bundle(),file,"narration")==android.speech.tts.TextToSpeech.ERROR) finish(false)
                    }
                }
            }.show()
    }

    private val musicPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            checkpoint()
            music = uri
            refreshAssemblyView()
        }
    }

    private val galleryPicker =
        registerForActivityResult(
            ActivityResultContracts.GetContent()
        ) { uri ->
            if (uri != null) {
                loadVideo(uri, "GALLERY")
            }
        }

    private val filePicker =
        registerForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                try {
                    contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Exception) {
                }
                loadVideo(uri, "FILES")
            }
        }

    private val assemblyPicker =
        registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
            (if (waitingForGuideClip) uris.take(1) else uris).forEach { uri ->
                runCatching {
                    contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                addAssemblyClip(uri)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = DevelopUgandaFivemods8Theme.surface
        window.navigationBarColor = DevelopUgandaFivemods8Theme.surface

        studioClipIndex = savedInstanceState?.getInt("studio_clip_index",-1) ?: -1
        studioClipKey = savedInstanceState?.getString("studio_clip_key")
        editorPage = savedInstanceState?.getInt("studio_editor_page", 0)?.coerceIn(0, 2) ?: 0
        expandedPreview = savedInstanceState?.getBoolean("studio_expanded_preview") ?: false
        buildUi()
        buildPlayer()
        readTimelineDraft()?.let(::restoreDraft)

        val directUri =
            intent.getStringExtra("develop_uganda_edit_uri")
                ?.takeIf { it.isNotBlank() }
                ?.let { Uri.parse(it) }

        if (directUri != null) {
            val existing = if (savedInstanceState != null && assemblyClips.getOrNull(assemblySelectedIndex)?.uri == directUri)
                assemblySelectedIndex else assemblyClips.indexOfFirst { it.uri == directUri }
            if (existing >= 0) {
                assemblySelectedIndex = existing
                refreshAssemblyView()
                previewAssemblyClip()
            } else addAssemblyClip(directUri)
        } else {
            if (assemblyClips.isEmpty()) statusView.text = "Add clips to start a timeline, or open a video for a quick cut."
        }
        if (savedInstanceState?.getBoolean("audio_track_selected") == true && assemblySelectedIndex in assemblyClips.indices) {
            audioSelected = true
            refreshAssemblyView()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("studio_clip_index",studioClipIndex); outState.putString("studio_clip_key",studioClipKey)
        outState.putBoolean("audio_track_selected", audioSelected)
        outState.putInt("studio_editor_page", editorPage)
        outState.putBoolean("studio_expanded_preview", expandedPreview)
    }

    override fun onDestroy() {
        narrationEngine?.shutdown();narrationEngine=null
        playbackMask?.close();playbackMask=null
        indexJob?.cancel(true)
        indexing.shutdownNow()
        thumbnails.shutdownNow()
        timeRenderer?.cancel()
        IslandActivityCentre.cancel(transformer)
        transformer?.cancel()
        transformer = null
        assemblyExporter?.cancel()
        assemblyExporter = null

        playerView.player = null
        player?.release()
        player = null

        super.onDestroy()
    }

    private fun buildUi() {
        val root =
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(DevelopUgandaFivemods8Theme.surface)
            }

        val tabs = LinearLayout(this).apply {
            tag = "editor_workspace_tabs"
            isBaselineAligned = false
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(DevelopUgandaFivemods8Theme.surfaceRaised)
            setPadding(dp(4), dp(4), dp(4), dp(4))
        }
        root.addView(tabs)
        val pickerRow =
            LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }

        pickerRow.addView(
            action("GALLERY", DevelopUgandaFivemods8Theme.accent) {
                galleryPicker.launch("video/*")
            },
            weight()
        )

        pickerRow.addView(
            action("FILES", DevelopUgandaFivemods8Theme.accent) {
                filePicker.launch(arrayOf("video/*"))
            },
            weight()
        )

        pickerRow.addView(
            action("RECENT", DevelopUgandaFivemods8Theme.contentDim) {
                showRecentDevelopUgandaClips()
            },
            weight()
        )

        root.addView(
            pickerRow,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(48)
            )
        )

        val secondPickerRow =
            LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }

        secondPickerRow.addView(
            action("LAST CLIP", DevelopUgandaFivemods8Theme.contentDim) {
                loadLatestDevelopUgandaClip()
            },
            weight()
        )

        secondPickerRow.addView(
            action("PLAY / PAUSE", DevelopUgandaFivemods8Theme.accent) {
                toggleSourcePlayback()
            },
            weight()
        )

        secondPickerRow.addView(
            action("RELOAD", DevelopUgandaFivemods8Theme.contentDim) {
                sourceUri?.let {
                    loadVideo(it, "RELOAD")
                } ?: toast("Choose a video first")
            },
            weight()
        )

        root.addView(
            secondPickerRow,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(46)
            )
        )

        root.addView(action("IMAGING LAB", DevelopUgandaFivemods8Theme.accent) {
            startActivity(android.content.Intent(this, ImagingLabActivity::class.java).apply { data = sourceUri })
        })

        val assemblyControlRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        assemblyControlRow.addView(
            action("ADD CLIPS", DevelopUgandaFivemods8Theme.accent) {
                assemblyPicker.launch(arrayOf("video/*", "image/*"))
            },
            weight(),
        )
        assemblyControlRow.addView(
            action("MOVE UP", DevelopUgandaFivemods8Theme.contentDim) { moveAssemblyClip(-1) },
            weight(),
        )
        assemblyControlRow.addView(
            action("MOVE DOWN", DevelopUgandaFivemods8Theme.contentDim) { moveAssemblyClip(1) },
            weight(),
        )
        assemblyControlRow.addView(
            action("REMOVE", DevelopUgandaFivemods8Theme.contentDim) { removeAssemblyClip() },
            weight(),
        )
        root.addView(
            assemblyControlRow,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(40)),
        )

        val assemblyActionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        assemblyActionRow.addView(
            action("SELECT NEXT", DevelopUgandaFivemods8Theme.contentDim) { selectNextAssemblyClip() },
            weight(),
        )
        assemblyActionRow.addView(
            action("PREVIEW CLIP", DevelopUgandaFivemods8Theme.contentDim) { previewAssemblyClip() },
            weight(),
        )
        assemblyActionRow.addView(
            action("ASSEMBLE BRAND", DevelopUgandaFivemods8Theme.accent) { assembleBrand() },
            weight(),
        )
        root.addView(
            assemblyActionRow,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(40)),
        )

        assemblyView = label(
            "ASSEMBLY • ADD TWO OR MORE CLEAN CLIPS",
            11f,
            DevelopUgandaFivemods8Theme.contentDim,
            false,
        ).apply {
            typeface = Typeface.MONOSPACE
            maxLines = 4
            setPadding(0, dp(2), 0, dp(3))
        }
        val stripScroll = android.widget.HorizontalScrollView(this)
        if(Glass93.on(this)){
            stripScroll.background=Glass93.panel(this,18)
            assemblyView.fontFeatureSettings="tnum"
            Finish09.header(assemblyView,this,"Timeline")
        }
        clipStrip = LinearLayout(this)
        musicLane = action("Music", DevelopUgandaFivemods8Theme.accent) {
            DevelopUgandaDialogStyler.PageBuilder(this).setTitle("Soundtrack").setItems(arrayOf("Replace soundtrack", "Remove soundtrack")) { _, item ->
                if (item == 0) musicPicker.launch(arrayOf("audio/*"))
                else { checkpoint(); music = null; refreshAssemblyView() }
            }.show()
        }.apply { visibility = View.GONE; tag = "timeline_music"; gravity = Gravity.START or Gravity.CENTER_VERTICAL }
        stripScroll.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(clipStrip)
            addView(musicLane, LinearLayout.LayoutParams(-1, dp(48)))
        })
        root.addView(stripScroll)
        root.addView(assemblyView)

        sourceView =
            label(
                "NO CLIP LOADED",
                9.5f,
                DevelopUgandaFivemods8Theme.contentDim,
                true
            ).apply {
                maxLines = 2
                setPadding(0, dp(5), 0, dp(5))
            }

        root.addView(sourceView)

        playerView =
            PlayerView(this).apply {
                setBackgroundColor(DevelopUgandaFivemods8Theme.surface)
                useController = true
                controllerAutoShow = true
                controllerShowTimeoutMs = 2200
                resizeMode =
                    AspectRatioFrameLayout.RESIZE_MODE_FIT
            }

        root.addView(
            playerView,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            ).apply {
                topMargin = dp(4)
                bottomMargin = dp(4)
            }
        )

        statusView =
            label(
                "Editor ready",
                9.5f,
                DevelopUgandaFivemods8Theme.accent,
                false
            ).apply {
                maxLines = 3
                setPadding(0, dp(5), 0, dp(5))
            }

        root.addView(statusView)

        resultStateView = DevelopUgandaResultStateView(this).apply {
            visibility = View.GONE
        }
        root.addView(resultStateView)

        filmstripToggle =
            label(
                "FILMSTRIP • ON • TAP TO DISABLE",
                11f,
                DevelopUgandaFivemods8Theme.contentDim,
                true,
            ).apply {
                gravity = Gravity.CENTER_VERTICAL
                minimumHeight = DevelopUgandaFivemods8Theme.touchMinimumPx
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    DevelopUgandaParts9And10Settings.toggle(
                        this@DevelopUgandaEditorActivity,
                        filmstripMode,
                        DevelopUgandaParts9And10Settings.FILMSTRIP,
                        true,
                    )
                    updateFilmstripVisibility()
                }
            }
        root.addView(filmstripToggle)

        filmstripView = DevelopUgandaFilmstripView(this).apply {
            setOnSeekListener { position -> seekPreview(position) }
        }
        root.addView(
            filmstripView,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(72)).apply {
                topMargin = dp(2)
                bottomMargin = dp(4)
            },
        )

        startLabel =
            label(
                "IN 00:00",
                10f,
                DevelopUgandaFivemods8Theme.accent,
                true
            )
        root.addView(startLabel)

        startSeek =
            SeekBar(this).apply {
                max = 1000
                progress = 0
            }
        root.addView(startSeek)

        endLabel =
            label(
                "OUT 00:00",
                10f,
                DevelopUgandaFivemods8Theme.contentDim,
                true
            )
        root.addView(endLabel)

        endSeek =
            SeekBar(this).apply {
                max = 1000
                progress = 1000
            }
        root.addView(endSeek)

        startSeek.setOnSeekBarChangeListener(
            seekListener { progress ->
                if (progress >= endSeek.progress) {
                    startSeek.progress =
                        (endSeek.progress - 1).coerceAtLeast(0)
                }
                updateTrimLabels()
                seekPreview(currentStartMs())
            }
        )

        endSeek.setOnSeekBarChangeListener(
            seekListener { progress ->
                if (progress <= startSeek.progress) {
                    endSeek.progress =
                        (startSeek.progress + 1).coerceAtMost(1000)
                }
                updateTrimLabels()
                seekPreview(currentEndMs())
            }
        )

        updateFilmstripVisibility()

        val markRow =
            LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
            }

        markRow.addView(
            action("SET IN", DevelopUgandaFivemods8Theme.accent) {
                markIn()
            },
            weight()
        )

        markRow.addView(
            action("SET OUT", DevelopUgandaFivemods8Theme.contentDim) {
                markOut()
            },
            weight()
        )

        markRow.addView(
            action("RESET CUT", DevelopUgandaFivemods8Theme.contentDim) {
                resetCut()
            },
            weight()
        )

        root.addView(
            markRow,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(46)
            )
        )

        val editRow =
            LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
            }

        previewCutButton =
            action(
                "PREVIEW CUT",
                DevelopUgandaFivemods8Theme.accent
            ) {
                previewCut()
            }

        editRow.addView(previewCutButton, weight())

        editRow.addView(
            action("SAVE CUT", DevelopUgandaFivemods8Theme.contentDim) {
                exportWithMedia3(includeAudio = true)
            },
            weight()
        )

        editRow.addView(
            action("MUTE + SAVE", DevelopUgandaFivemods8Theme.accent) {
                exportWithMedia3(includeAudio = false)
            },
            weight()
        )

        root.addView(
            editRow,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(50)
            )
        )

        val outputRow =
            LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
            }

        outputRow.addView(
            action("PLAY SAVED", DevelopUgandaFivemods8Theme.accent) {
                playSaved()
            },
            weight()
        )

        outputRow.addView(
            action("SHARE", DevelopUgandaFivemods8Theme.accent) {
                shareBestAvailable()
            },
            weight()
        )

        outputRow.addView(
            action("LOAD SAVED", DevelopUgandaFivemods8Theme.accent) {
                val uri = exportedUri
                if (uri == null) {
                    toast("Save a cut first")
                } else {
                    loadVideo(
                        uri,
                        "SAVED EDIT",
                        keepExport = true
                    )
                }
            },
            weight()
        )

        root.addView(
            outputRow,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(46)
            )
        )

        root.addView(
            label(
                "SOCIAL MASTER • FORCED RE-ENCODE • 1080×1920 • H.264 • AAC • 30 FPS MAX • 2s KEYFRAMES",
                8.5f,
                DevelopUgandaFivemods8Theme.contentDim,
                true
            ).apply {
                setPadding(
                    0,
                    dp(7),
                    0,
                    dp(3)
                )
            }
        )

        val socialRow =
            LinearLayout(this).apply {
                orientation =
                    LinearLayout.HORIZONTAL
            }

        socialRow.addView(
            action(
                "TIKTOK MASTER",
                DevelopUgandaFivemods8Theme.accent
            ) {
                exportSocialMaster(
                    platform =
                        "TIKTOK",
                    bitrate =
                        16_000_000
                )
            },
            weight()
        )

        socialRow.addView(
            action(
                "REELS MASTER",
                DevelopUgandaFivemods8Theme.accent
            ) {
                exportSocialMaster(
                    platform =
                        "REELS",
                    bitrate =
                        14_000_000
                )
            },
            weight()
        )

        socialRow.addView(
            action(
                "SHARE EXPORT",
                DevelopUgandaFivemods8Theme.accent
            ) {
                shareSocialMaster()
            },
            weight()
        )

        root.addView(
            socialRow,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(48)
            )
        )

        customOutputSummary = label(customOutput().summary, 12f, DevelopUgandaFivemods8Theme.content, false).apply {
            setPadding(0, dp(12), 0, dp(6))
        }
        root.addView(customOutputSummary)
        root.addView(action("CUSTOM VIDEO OUTPUT", DevelopUgandaFivemods8Theme.accent) {
            showCustomOutput()
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)))
        root.addView(action("EXPORT CUSTOM VIDEO", DevelopUgandaFivemods8Theme.accent) {
            val options = customOutput()
            exportSocialMaster("CUSTOM", options.videoMbps * 1_000_000, options)
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)))

        // Viewer and assembly tools are separate workspaces. On an ordinary
        // phone they stack; on a wide/book window they occupy separate panes;
        // in tabletop posture the physical fold separates viewer and tools.
        listOf(sourceView, playerView, statusView, resultStateView).forEach(root::removeView)
        playerView.tag = "editor_preview"
        val previewToggle = Button(this).apply {
            tag = "editor_expand_preview"
            DevelopUgandaBroadcastPresentation.workflowAction(this)
        }
        val viewerPane = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(DevelopUgandaFivemods8Theme.surface)
            val titleRow = LinearLayout(this@DevelopUgandaEditorActivity).apply { gravity = Gravity.CENTER_VERTICAL }
            titleRow.addView(label("Editor", 20f, DevelopUgandaFivemods8Theme.content, true).apply {
                tag = "du_page_title"
            }, LinearLayout.LayoutParams(0, -2, 1f))
            titleRow.addView(previewToggle)
            LiveCoach.addHelp(this@DevelopUgandaEditorActivity, titleRow)
            addView(titleRow)
            addView(sourceView)
            addView(
                playerView,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply {
                    topMargin = dp(4)
                    bottomMargin = dp(4)
                },
            )
            addView(statusView)
            addView(resultStateView)
        }
        val timelineTools = StudioTileGrid(this, 118, 4).apply {
            tag = "editor_tool_grid"
            setPadding(0, dp(6), 0, dp(8))
        }
        root.addView(timelineTools)
        fun toolRow(vararg items: Pair<String, () -> Unit>) {
            items.forEach { (name, run) ->
                timelineTools.addView(action(name, DevelopUgandaFivemods8Theme.content, run).apply {
                    minHeight = dp(48)
                    isSingleLine = false
                    StudioCardStyle.bind(this, StudioCardStyle.Role.ROUTE)
                })
            }
        }
        fun menu(title: String, labels: Array<String>, run: (String) -> Unit) {
            DevelopUgandaDialogStyler.PageBuilder(this).setTitle(title).setItems(labels) { _, n -> run(labels[n]) }.show()
        }
        toolRow("Find and Follow" to { editTimeline("Find and Follow") })
        toolRow("Clip tools" to { menu("Edit selected clip", arrayOf("Split at playhead", "Apply trim", "Remove marked middle", "Detect scene cuts", "Duplicate", "Mute / unmute"), ::editTimeline) },
            "Picture & text" to { menu("Picture and text", arrayOf("Filters and colour grading", "Keyframes and animation", "Rotate", "Mirror", "Brightness", "Contrast", "Clip title"), ::editTimeline) },
            "Music" to { menu("Soundtrack", arrayOf("Choose audio file", "Remove soundtrack")) {
                if (it == "Choose audio file") musicPicker.launch(arrayOf("audio/*")) else { checkpoint(); music = null; refreshAssemblyView() }
            } })
        toolRow("Layers" to { menu("Layers and compositing", arrayOf("Add photo or video overlay","Manage overlays","Add video cutaway", "Remove cutaway", "Group with next", "Ungroup", "Make compound clip", "Expand compound clip"), ::editTimeline) },
            "Canvas" to { showTimelineCanvas() },
            "Speed and time" to { menu("Speed and time", arrayOf("Speed", "Reverse clip", "Freeze frame", "Speed ramp", "Optical flow slow motion"), ::editTimeline) })
        toolRow("Portrait retouching" to { menu("Portrait retouching",arrayOf("Soften skin tones"),::editTimeline) },
            "Multi-camera" to { menu("Match a shared event",arrayOf("Mark event on camera A","Switch to camera B at matching event"),::editTimeline) })
        toolRow("Titles and captions" to { menu("Titles and captions", arrayOf("Clip title","Import SRT","Edit timed captions","Caption style","Generate captions from speech"),::editTimeline) },
            "Audio mixing" to { menu("Audio mixing",arrayOf("Add soundtrack","Record voiceover","Lower clip volume","Raise clip volume","Fade audio in and out"),::editTimeline) },
            "Dialogue cleanup" to { menu("Dialogue cleanup",arrayOf("Reduce background noise","Enhance dialogue","Normalise clip loudness"),::editTimeline) })
        toolRow("Transcript edit" to { menu("Transcript edit",arrayOf("Generate captions from speech","Edit timed captions","Find filler words and gaps","Keep a spoken passage"),::editTimeline) },
            "Automatic edits" to { menu("Automatic edits",arrayOf("Detect scene cuts","Assemble captioned passages","Generate narration"),::editTimeline) })
        toolRow("Transitions" to { editTimeline("Transition to next") }, "Effects" to { editTimeline("Shot effect") }, "Stickers" to { editTimeline("Stickers") })
        toolRow("Tracking and picture repair" to { menu("Tracking and picture repair", arrayOf("Track a person","Track a selected object","Stabilise","Relight","Reduce flicker"),::editTimeline) })
        toolRow("Undo" to { history(true) }, "Redo" to { history(false) }, "Export timeline" to { exportTimeline() })
        trackSummary = label("Video track · empty", 12f, android.graphics.Color.WHITE, false)
        root.addView(trackSummary)
        sequenceSeek = SeekBar(this).apply {
            max = 1000
            contentDescription = "Scrub the selected clip"
            setOnSeekBarChangeListener(seekListener { fraction ->
                assemblyClips.getOrNull(assemblySelectedIndex)?.let { clip ->
                    val frames = indexes.get(clip.uri)
                    if (frames == null) seekPreview(clip.trimStartMs + (clip.trimEndMs - clip.trimStartMs) * fraction / 1000)
                    else seekPreview(frames.times[(frames.firstAt(clip.trimStartMs) + fraction).coerceIn(0, frames.times.lastIndex)])
                }
            })
        }
        root.addView(sequenceSeek)
        contextTools = LinearLayout(this).apply { tag = "editor_context_tools" }
        frameControls = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        frameReadout = label("", 12f, DevelopUgandaFivemods8Theme.content, true).apply { gravity = Gravity.CENTER; tag = "editor_frame" }
        if(Glass93.on(this)){
            frameReadout.background=Glass93.panel(this)
            frameReadout.contentDescription="Frame navigation. Tap for precise movement"
            frameReadout.tap76{
                if(assemblyClips.getOrNull(assemblySelectedIndex)?.let{indexes.get(it.uri)}==null){
                    info76("Frame navigation","Select an indexed video clip first.")
                }else{
                    val steps=listOf(-30,-10,-1,1,10,30)
                    pick76("Move by frames",steps.map{if(it>0)"+$it" else it.toString()}){stepFrame(steps[it])}
                }
            }
        }
        fun frameButton(delta: Int) = action(if (delta < 0) "‹" else "›", DevelopUgandaFivemods8Theme.content) {
            stepFrame(delta)
        }.apply { contentDescription = if (delta < 0) "Previous frame" else "Next frame"; textSize = 20f }
        frameControls.addView(frameButton(-1), LinearLayout.LayoutParams(dp(48), dp(48)))
        frameControls.addView(frameReadout, weight())
        frameControls.addView(frameButton(1), LinearLayout.LayoutParams(dp(48), dp(48)))
        val timelineHeader = LinearLayout(this)
        if(Glass93.on(this))timelineHeader.background=Island89.header(this)
        var more = false
        val extraTools = listOf(timelineTools, assemblyControlRow, assemblyActionRow, assemblyView)
        fun moreVisibility() {
            extraTools.forEach { it.visibility = if (editorPage == 0 && more) View.VISIBLE else View.GONE }
        }
        timelineHeader.addView(action("Add clips", DevelopUgandaFivemods8Theme.accent) {
            assemblyPicker.launch(arrayOf("video/*", "image/*"))
        }, weight())
        clipGradeButton = action("Grade clip", DevelopUgandaFivemods8Theme.accent, ::openClipStudio).apply {
            tag = "timeline_grade_clip"; isEnabled = false
        }
        timelineHeader.addView(clipGradeButton,weight())
        timelineHeader.addView(action("More tools", DevelopUgandaFivemods8Theme.content) { more = !more; moreVisibility() }.apply { tag = "editor_more_tools" }, weight())
        timelineHeader.addView(action("Export", DevelopUgandaFivemods8Theme.accent) { exportTimeline() }.apply { tag = "timeline_export_video" }, weight())
        listOf(contextTools, frameControls, timelineHeader).forEach { root.addView(it) }
        // Keep the sequence and its filmstrip above the editing commands.
        listOf(stripScroll, contextTools, frameControls, sequenceSeek, timelineHeader, trackSummary, filmstripView, timelineTools, assemblyView).forEachIndexed { index, view ->
            val params = view.layoutParams
            root.removeView(view)
            root.addView(view, index + 1, params)
        }
        val timelineViews = listOf(contextTools, frameControls, timelineHeader, sequenceSeek, trackSummary, assemblyControlRow, assemblyActionRow, stripScroll, assemblyView, timelineTools)
        val importViews = listOf(pickerRow, secondPickerRow, editRow)
        val trimViews = listOf(startLabel, startSeek, endLabel, endSeek, markRow)
        val sharedViews = listOf(tabs, filmstripToggle, filmstripView)
        val outputs = (0 until root.childCount).map(root::getChildAt).filterNot { it in timelineViews + importViews + trimViews + sharedViews }
        val pages = listOf("Timeline", "Quick cut", "Output")
        fun showPage(index: Int) {
            if (editorPage != index) (root.parent as? android.widget.ScrollView)?.scrollTo(0, 0)
            editorPage = index
            timelineViews.forEach { it.visibility = if (index == 0) View.VISIBLE else View.GONE }
            importViews.forEach { it.visibility = if (index == 1) View.VISIBLE else View.GONE }
            trimViews.forEach { it.visibility = if (index == 1) View.VISIBLE else View.GONE }
            outputs.forEach { it.visibility = if (index == 2) View.VISIBLE else View.GONE }
            moreVisibility()
            refreshContextTools()
            updateFilmstripVisibility()
            for (n in pages.indices) tabs.getChildAt(n)?.isSelected = n == index
        }
        pages.forEachIndexed { n, title -> tabs.addView(action(title, DevelopUgandaFivemods8Theme.accent) { showPage(n) },
            weight().apply { height = dp(48); if (n > 0) marginStart = dp(4) }) }
        tabs.addView(action("Home", DevelopUgandaFivemods8Theme.content) {
            startActivity(android.content.Intent(this, DevelopUgandaGeneralHubActivity::class.java)
                .addFlags(android.content.Intent.FLAG_ACTIVITY_REORDER_TO_FRONT))
        }.apply { tag = "editor_home" }, weight().apply { height = dp(48); marginStart = dp(4) })
        showPage(editorPage)
        root.removeView(tabs)
        val controlsScroll = android.widget.ScrollView(this).apply {
            tag = "editor_workspace_scroll"
            isFillViewport = true
            clipToPadding = false
            addView(
                root,
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ),
            )
        }
        mediaBin = android.widget.GridLayout(this).apply { columnCount = 2 }
        val library = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(5), dp(3), dp(5), dp(3))
            addView(action("Project media  +", DevelopUgandaFivemods8Theme.accent) {
                assemblyPicker.launch(arrayOf("video/*", "image/*"))
            }, LinearLayout.LayoutParams(-1, dp(42)))
            addView(android.widget.ScrollView(this@DevelopUgandaEditorActivity).apply { addView(mediaBin) })
        }
        library.visibility = if (resources.configuration.screenWidthDp >= 840) View.VISIBLE else View.GONE
        val monitor = LinearLayout(this).apply {
            addView(library, LinearLayout.LayoutParams(0, -1, 0.36f))
            addView(viewerPane, LinearLayout.LayoutParams(0, -1, 0.64f))
        }
        coachPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            setPadding(dp(6),dp(3),dp(6),dp(3))
            background = LiveCoach.surface()
        }
        fun placeCoach(wide: Boolean) {
            val parent = if (wide) library else viewerPane
            if (coachPanel.parent !== parent) {
                (coachPanel.parent as? ViewGroup)?.removeView(coachPanel)
                parent.addView(coachPanel, if (wide) 1 else parent.childCount)
            }
        }
        placeCoach(library.visibility == View.VISIBLE)
        var libraryAvailable = library.visibility == View.VISIBLE
        fun showLibrary() {
            library.visibility = if (libraryAvailable && !expandedPreview) View.VISIBLE else View.GONE
            placeCoach(library.visibility == View.VISIBLE)
        }
        val posture = DevelopUgandaResponsiveDeviceLayout.observe(this) { state ->
            monitor.post {
                if (!isDestroyed) {
                    val hinge = state.foldBounds
                    val split = hinge != null && state.foldAxis == DevelopUgandaResponsiveDeviceLayout.FoldAxis.VERTICAL
                    val xy = IntArray(2).also(monitor::getLocationInWindow)
                    val left = if (split) hinge!!.left - xy[0] else 0
                    val params = library.layoutParams as LinearLayout.LayoutParams
                    if (split && left in dp(120)..(monitor.width-dp(120))) {
                        params.width = left
                        params.weight = 0f
                        params.rightMargin = hinge!!.width()
                    } else {
                        params.width = 0
                        params.weight = 0.36f
                        params.rightMargin = 0
                    }
                    libraryAvailable = split || state.widthDp >= 840
                    showLibrary()
                    library.layoutParams = params
                }
            }
        }
        monitor.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) = Unit
            override fun onViewDetachedFromWindow(v: View) = posture.close()
        })
        val console = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(tabs, LinearLayout.LayoutParams(-1, -2))
            addView(controlsScroll, LinearLayout.LayoutParams(-1, 0, 1f))
        }
        val workspace = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(DevelopUgandaFivemods8Theme.surface)
            addView(monitor)
            addView(console)
        }
        ViewCompat.setOnApplyWindowInsetsListener(workspace) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left + dp(12), bars.top + dp(8), bars.right + dp(12), bars.bottom + dp(8))
            insets
        }
        val previewBack = object : androidx.activity.OnBackPressedCallback(expandedPreview) {
            override fun handleOnBackPressed() { previewToggle.performClick() }
        }
        onBackPressedDispatcher.addCallback(this, previewBack)
        fun showPreviewState() {
            console.visibility = if (expandedPreview) View.GONE else View.VISIBLE
            previewToggle.text = if (expandedPreview) "Restore" else "Expand"
            previewToggle.contentDescription = if (expandedPreview) "Restore editing controls" else "Expand video preview"
            previewToggle.isSelected = expandedPreview
            previewBack.isEnabled = expandedPreview
            showLibrary()
        }
        previewToggle.setOnClickListener {
            WorkflowTouch.action(previewToggle)
            expandedPreview = !expandedPreview
            showPreviewState()
        }
        showPreviewState()
        DevelopUgandaBroadcastPresentation.decorate(workspace)
        setContentView(workspace)
        DevelopUgandaAdaptivePageLayout.attachEditor(this, workspace, monitor, console)
    }

    private fun addAssemblyClip(uri: Uri) {
        if (assemblyClips.any { it.uri == uri }) {
            if (waitingForGuideClip) {
                assemblySelectedIndex = assemblyClips.indexOfFirst { it.uri == uri }
                refreshAssemblyView()
                previewAssemblyClip()
                startTrackingGuide()
                return
            }
            toast("Clip is already in the assembly")
            return
        }
        val name = displayName(uri)
        val photo = contentResolver.getType(uri)?.startsWith("image/") == true
        var hasAudio = false
        val duration = if (photo) 5000L else runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(this, uri)
                hasAudio = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) == "yes"
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull()
                    ?: 0L
            } finally {
                retriever.release()
            }
        }.getOrDefault(0L)
        if (duration <= 0L) {
            toast("Clip duration could not be measured")
            return
        }
        val mode = DevelopUgandaV274MediaVaultStore.modeForMedia(this, uri.toString(), name)
            ?: DevelopUgandaFivemods12Identity.forModeText(name)?.page
        val marks = DevelopUgandaTakeMarks.forClip(this, name.substringBeforeLast('.'))
            .map { it.elapsedMs.coerceIn(0L, duration) }
            .distinct()
            .sorted()
        val start = marks.firstOrNull()?.coerceAtMost((duration - 1L).coerceAtLeast(0L)) ?: 0L
        val markedEnd = marks.drop(1).lastOrNull()
        val end = (markedEnd ?: duration).coerceIn(start + 1L, duration)
        checkpoint()
        assemblyClips += AssemblySelection(
            uri = uri,
            displayName = name,
            mode = mode?.name ?: "UNKNOWN",
            durationMs = duration,
            trimStartMs = start,
            trimEndMs = end,
            markCount = marks.size,
            style = if (intent.getStringExtra("develop_uganda_edit_uri")==uri.toString() && intent.hasExtra("du942look"))
                TimelineStyle(photo=photo,speed=intent.getFloatExtra("du942speed",1f).coerceIn(.25f,4f),
                    grade=Grade(duLook=intent.getIntExtra("du942look",0).coerceIn(Prism942.names.indices),
                        duMix=intent.getIntExtra("du942mix",100).coerceIn(0,100),shoulder=intent.getIntExtra("du942roll",0).coerceIn(0,100),
                        squeeze=intent.getFloatExtra("du942squeeze",1f).coerceIn(1f,2f)))
                else TimelineStyle(photo = photo),
            hasAudio = hasAudio,
        )
        assemblySelectedIndex = assemblyClips.lastIndex
        audioSelected = false
        refreshAssemblyView()
        previewAssemblyClip()
        if (waitingForGuideClip) startTrackingGuide()
    }

    private fun moveAssemblyClip(delta: Int) {
        if (assemblyClips.isEmpty()) {
            toast("Add clips first")
            return
        }
        if (assemblySelectedIndex !in assemblyClips.indices) assemblySelectedIndex = 0
        val selectedRange = groupRange(assemblySelectedIndex)
        val adjacent = if (delta < 0) selectedRange.first - 1 else selectedRange.last + 1
        if (adjacent !in assemblyClips.indices) return
        val neighbor = groupRange(adjacent)
        if (selectedRange.count() > 1 || neighbor.count() > 1) {
            checkpoint()
            val indexInGroup = assemblySelectedIndex - selectedRange.first
            val block = assemblyClips.slice(selectedRange)
            assemblyClips.subList(selectedRange.first, selectedRange.last + 1).clear()
            val dest = if (delta < 0) neighbor.first else neighbor.last + 1 - block.size
            assemblyClips.addAll(dest, block)
            assemblySelectedIndex = dest + indexInGroup
            refreshAssemblyView()
            previewAssemblyClip()
            return
        }
        val target = (assemblySelectedIndex + delta).coerceIn(0, assemblyClips.lastIndex)
        if (target == assemblySelectedIndex) return
        checkpoint()
        val selected = assemblyClips.removeAt(assemblySelectedIndex)
        assemblyClips.add(target, selected)
        assemblySelectedIndex = target
        refreshAssemblyView()
        previewAssemblyClip()
    }

    private fun removeAssemblyClip() {
        if (assemblySelectedIndex !in assemblyClips.indices) {
            toast("Select a clip first")
            return
        }
        checkpoint()
        assemblyClips.removeAt(assemblySelectedIndex)
        assemblySelectedIndex = assemblySelectedIndex.coerceAtMost(assemblyClips.lastIndex)
        refreshAssemblyView()
        if (assemblyClips.isEmpty()) player?.clearMediaItems() else previewAssemblyClip()
    }

    private fun selectNextAssemblyClip() {
        if (assemblyClips.isEmpty()) {
            toast("Add clips first")
            return
        }
        assemblySelectedIndex = (assemblySelectedIndex + 1).mod(assemblyClips.size)
        refreshAssemblyView()
        previewAssemblyClip()
    }

    private fun previewAssemblyClip(atMs: Long? = null) {
        val clip = assemblyClips.getOrNull(assemblySelectedIndex) ?: run {
            toast("Select an assembly clip")
            return
        }
        loadVideo(clip.uri, "ASSEMBLY ${assemblySelectedIndex + 1}", style = clip.style)
        playerView.post {
            if (assemblyClips.getOrNull(assemblySelectedIndex) != clip || sourceUri != clip.uri) return@post
            durationMs = clip.durationMs
            startSeek.progress = positionToProgress(clip.trimStartMs)
            endSeek.progress = positionToProgress(clip.trimEndMs)
            updateTrimLabels()
            val position = atMs?.coerceIn(clip.trimStartMs, clip.trimEndMs) ?: clip.trimStartMs
            seekPreview(position)
            updateFramePosition(clip, position)
        }
    }

    private fun selectTrack(index: Int, audio: Boolean) {
        val changed = assemblySelectedIndex != index || sourceUri != assemblyClips[index].uri
        audioSelected = audio
        assemblySelectedIndex = index
        refreshAssemblyView()
        if (changed) previewAssemblyClip()
    }

    private fun indexSelectedClip(clip: AssemblySelection?) {
        if (clip?.uri == requestedIndex) return
        indexJob?.cancel(true)
        requestedIndex = clip?.uri
        if (clip == null || indexes.get(clip.uri) != null) return
        indexJob = indexing.submit {
            val frames = runCatching { ClipFrames.read(this, clip.uri, clip.durationMs, clip.style.photo) }.getOrNull()
            runOnUiThread {
                if (isDestroyed || requestedIndex != clip.uri) return@runOnUiThread
                if (frames != null) {
                    indexes.put(clip.uri, frames)
                    if (!frames.audio) audioSelected = false
                    refreshAssemblyView()
                } else {
                    frameReadout.text = "Frame timing unavailable"
                }
            }
        }
    }

    private fun updateFramePosition(clip: AssemblySelection, position: Long) {
        val frames = indexes.get(clip.uri)
        if (frames == null) {
            sequenceSeek.max = 1000
            sequenceSeek.progress = ((position - clip.trimStartMs) * 1000 /
                (clip.trimEndMs - clip.trimStartMs).coerceAtLeast(1)).coerceIn(0, 1000).toInt()
            return
        }
        val first = frames.firstAt(clip.trimStartMs)
        val last = frames.lastBefore(clip.trimEndMs).coerceAtLeast(first)
        val frame = frames.nearest(position).coerceIn(first, last)
        sequenceSeek.max = last - first
        sequenceSeek.progress = frame - first
        frameReadout.text = "Frame ${frame + 1} / ${frames.times.size}"
    }

    private fun stepFrame(delta: Int) {
        val clip = assemblyClips.getOrNull(assemblySelectedIndex) ?: return
        val frames = indexes.get(clip.uri) ?: return
        val exo = player ?: return
        exo.pause()
        val first = frames.firstAt(clip.trimStartMs)
        val next = (frames.nearest(exo.currentPosition) + delta).coerceIn(first, frames.lastBefore(clip.trimEndMs).coerceAtLeast(first))
        seekPreview(frames.times[next])
        updateFramePosition(clip, frames.times[next])
    }

    private fun refreshContextTools() {
        if (!::contextTools.isInitialized) return
        contextTools.removeAllViews()
        val index = assemblySelectedIndex
        val clip = assemblyClips.getOrNull(index)
        if (::clipGradeButton.isInitialized) clipGradeButton.requires953("Select a video clip to open the grade controls.").isEnabled = clip != null && !audioSelected
        val visible = clip != null && editorPage == 0
        contextTools.visibility = if (visible) View.VISIBLE else View.GONE
        frameControls.visibility = if (visible) View.VISIBLE else View.GONE
        sequenceSeek.visibility = if (visible) View.VISIBLE else View.GONE
        if (!visible || clip == null) return
        val frames = indexes.get(clip.uri)
        fun tool(name: String, enabled: Boolean = true, run: () -> Unit) {
            contextTools.addView(action(name, DevelopUgandaFivemods8Theme.accent, run).apply {
                tag = "track_tool_" + name.lowercase(Locale.ROOT); isEnabled = enabled; textSize = 14f
            }, LinearLayout.LayoutParams(0, dp(48), 1f))
        }
        fun soundChange(sound: ClipSound) {
            if (assemblyClips.getOrNull(index) != clip || sound == clip.style.sound) return
            val position = player?.currentPosition
            checkpoint()
            assemblyClips[index] = clip.copy(style = clip.style.copy(sound = sound))
            refreshAssemblyView()
            previewAssemblyClip(position)
        }
        if (audioSelected) {
            tool("Volume") { trackTools.volume(clip.style.sound, ::soundChange) }
            tool("Fade") { trackTools.fade(clip.style.sound, clip.trimStartMs, clip.trimEndMs, ::soundChange) }
            tool(if (clip.style.muted) "Unmute" else "Mute") {
                val position = player?.currentPosition
                checkpoint()
                assemblyClips[index] = clip.copy(style = clip.style.copy(muted = !clip.style.muted))
                refreshAssemblyView()
                previewAssemblyClip(position)
            }
        } else {
            tool("Trim", frames != null) {
                if (frames != null) {
                    val oldPosition = player?.currentPosition ?: clip.trimStartMs
                    player?.pause()
                    trackTools.trim(frames, clip.durationMs, clip.trimStartMs, clip.trimEndMs, ::seekPreview,
                        { seekPreview(oldPosition) }) { start, end ->
                        if (assemblyClips.getOrNull(index) == clip) {
                            if (clip.style.cutaway.isNotEmpty() && (start < clip.trimStartMs || end > clip.trimEndMs)) {
                                toast("Remove the cutaway before extending this clip")
                            } else {
                                checkpoint()
                                assemblyClips[index] = clip.copy(trimStartMs = start, trimEndMs = end)
                                refreshAssemblyView()
                                previewAssemblyClip()
                            }
                        }
                    }
                }
            }
            tool("Split", frames != null) { editTimeline("Split at playhead") }
            tool("Colour") { editTimeline("Filters and colour grading") }
        }
        if (frames == null) frameReadout.text = "Reading frames…"
        else updateFramePosition(clip, player?.currentPosition ?: clip.trimStartMs)
        for (i in 0 until frameControls.childCount) frameControls.getChildAt(i).requires953("Load a clip with decoded frames before adjusting the frame.").isEnabled = frames != null
    }

    private fun refreshProjectMedia() {
        mediaBin.removeAllViews()
        assemblyClips.distinctBy { it.uri }.forEach { clip ->
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                contentDescription = "Preview ${clip.displayName}"
                setOnClickListener {
                    audioSelected = false
                    assemblySelectedIndex = assemblyClips.indexOfFirst { it.uri == clip.uri }
                    refreshAssemblyView()
                    previewAssemblyClip()
                }
            }
            val image = android.widget.ImageView(this).apply {
                scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
                setBackgroundColor(0xff253854.toInt())
            }
            tile.addView(image, LinearLayout.LayoutParams(-1, dp(48)))
            tile.addView(label(clip.displayName, 10f, android.graphics.Color.WHITE, false).apply {
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
            })
            mediaBin.addView(tile, android.widget.GridLayout.LayoutParams().apply {
                columnSpec = android.widget.GridLayout.spec(android.widget.GridLayout.UNDEFINED, 1f)
                width = 0
                setMargins(dp(2), dp(2), dp(2), dp(2))
            })
            val cached = thumbnailCache.get(clip.uri)
            if (cached != null) image.setImageBitmap(cached)
            else if (android.os.Build.VERSION.SDK_INT >= 29) thumbnails.execute {
                val bitmap = thumbnailCache.get(clip.uri) ?: runCatching {
                    if (clip.uri.scheme == "file" && !clip.style.photo) withEditorRetriever { reader ->
                        reader.setDataSource(this, clip.uri)
                        reader.getScaledFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 160, 100)
                    } else contentResolver.loadThumbnail(clip.uri, android.util.Size(160, 100), null)
                }.getOrNull()
                if (bitmap != null) {
                    thumbnailCache.put(clip.uri, bitmap)
                    runOnUiThread { if (image.isAttachedToWindow) image.setImageBitmap(bitmap) }
                }
            }
        }
    }

    private fun refreshAssemblyView() {
        refreshProjectMedia()
        musicLane.visibility = if (music == null) View.GONE else View.VISIBLE
        music?.let { musicLane.text = "Music · " + displayName(it) }
        val layers = assemblyClips.sumOf { it.style.layers.size }
        trackSummary.text = buildString {
            append("Video  ·  ${assemblyClips.size} clips")
            if (layers > 0) append("     Overlays  ·  $layers")
            music?.let { append("     Audio  ·  ${displayName(it)}") }
        }
        persistTimeline()
        sequenceSeek.requires953("Select a clip in the assembly timeline first.").isEnabled = assemblySelectedIndex in assemblyClips.indices
        clipStrip.removeAllViews()
        assemblyClips.forEachIndexed { index, item ->
            val selected = index == assemblySelectedIndex
            val name = "${index + 1}  ${formatTime(item.style.editedDuration(item.trimStartMs,item.trimEndMs).toLong())}"
            val button = action((if (item.style.photo) "Photo " else "Video ") + name, DevelopUgandaFivemods8Theme.content) {
                selectTrack(index, false)
            }.apply { tag = "track_video_$index"; textSize = 12f; maxLines = 1 }
            button.contentDescription = "Clip ${index + 1}, ${item.displayName}"
            button.isSelected = selected && !audioSelected
            if (button.isSelected) button.setTextColor(DevelopUgandaFivemods8Theme.accent)
            val column = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            val width = dp((item.style.editedDuration(item.trimStartMs,item.trimEndMs)/150).toInt().coerceIn(128, 320))
            column.addView(button, LinearLayout.LayoutParams(-1, dp(48)))
            val audio = !item.style.photo && (indexes.get(item.uri)?.audio ?: item.hasAudio ?: true)
            val soundLane = action(if (audio) (if (item.style.muted) "Audio · muted" else "Clip audio") else "No clip audio",
                if (selected && audioSelected) DevelopUgandaFivemods8Theme.accent else 0xff426d68.toInt()) {
                selectTrack(index, true)
            }.apply {
                tag = "track_audio_$index"
                isEnabled = audio; isSelected = selected && audioSelected && audio
                contentDescription = "Audio for clip ${index + 1}, ${item.displayName}"
                textSize = 12f
                if (isSelected) setTextColor(DevelopUgandaFivemods8Theme.accent)
            }
            column.addView(soundLane, LinearLayout.LayoutParams(-1, dp(48)))
            fun lane(name: String, color: Int, open: () -> Unit) {
                val lane = label(name, 10f, android.graphics.Color.WHITE, false).apply {
                    setBackgroundColor(color)
                    setPadding(dp(6), 0, dp(4), 0)
                    gravity = Gravity.CENTER_VERTICAL
                    maxLines = 1
                    setOnClickListener {
                        assemblySelectedIndex = index
                        refreshAssemblyView()
                        previewAssemblyClip()
                        open()
                    }
                }
                column.addView(lane, LinearLayout.LayoutParams(-1, dp(32)))
            }
            if (item.style.subtitles.isNotBlank()) lane("Captions", 0xff54416a.toInt()) { editTimeline("Edit timed captions") }
            if (item.style.title.isNotEmpty()) lane("Text · " + item.style.title, 0xff54416a.toInt()) { editTimeline("Clip title") }
            if (item.style.shotEffect != 0) lane("Effect", 0xff35516c.toInt()) { editTimeline("Shot effect") }
            if (item.style.layers.isNotEmpty()) lane("Overlay · ${item.style.layers.size}", 0xff615080.toInt()) { editTimeline("Manage overlays") }
            if (item.style.cutaway.isNotEmpty()) lane("Cutaway", 0xff266275.toInt()) { editTimeline("Add video cutaway") }
            clipStrip.addView(column, LinearLayout.LayoutParams(width, -2))

        }
        val clip = assemblyClips.getOrNull(assemblySelectedIndex)
        if (clip?.style?.photo == true || clip?.let { indexes.get(it.uri)?.audio ?: it.hasAudio } == false) audioSelected = false
        indexSelectedClip(clip)
        refreshContextTools()
        assemblyView.text = if (clip == null) "Your timeline is empty" else buildString {
            if (clip.style.group.isNotBlank()) append("Group · ")
            append("Clip ${assemblySelectedIndex + 1} of ${assemblyClips.size}   ·   ${clip.displayName}")
            append("\n${formatTime(clip.trimStartMs)} – ${formatTime(clip.trimEndMs)}   ·   ${if (clip.style.curve.isEmpty()) "${clip.style.speed}×" else "Speed curve"}")
            if (clip.style.muted) append("   ·   Muted")
            if (clip.style.cutaway.isNotEmpty()) append("\nCutaway · ${displayName(Uri.parse(clip.style.cutaway))}")
            if (music != null) append("\nMusic: ${displayName(music!!)}")
        }
    }

    private fun persistTimeline(items: List<AssemblySelection> = assemblyClips, key: String = "timeline_draft") {
        val clips = org.json.JSONArray()
        items.forEach { c ->
            clips.put(org.json.JSONArray(listOf(c.uri.toString(), c.displayName, c.mode, c.durationMs,
                c.trimStartMs, c.trimEndMs, c.markCount, c.style.speed, c.style.rotation, c.style.mirror,
                c.style.brightness, c.style.contrast, c.style.muted, c.style.title, c.style.filter, c.style.strength,
                org.json.JSONArray(c.style.keys.map { listOf(it.ms, it.zoom, it.x, it.y, it.angle,it.titleX,it.titleY,it.gain,it.easeStart,it.easeEnd) }), c.style.photo, c.style.cutaway, c.style.cutawayOrigin, c.style.group, c.style.canvas.json(), org.json.JSONArray(c.style.curve.map { listOf(it.first,it.second) }), c.style.grade.json(), org.json.JSONArray(c.style.layers.map { it.json() }),c.style.shotEffect,c.style.effectAmount,c.style.subtitles,c.style.captionPreset,c.style.followFile,c.style.followMode,c.style.sound.json(),c.hasAudio)))
        }
        outputPrefs().edit().putString(key, org.json.JSONObject()
            .put("clips", clips).put("selected", assemblySelectedIndex).put("music", music?.toString()).toString()).apply()
    }

    private fun readTimelineDraft(key: String = "timeline_draft"): Draft? = runCatching {
        val draft = org.json.JSONObject(outputPrefs().getString(key, null) ?: return null)
        val rows = draft.getJSONArray("clips")
        val clips = (0 until rows.length()).map { i ->
            val a = rows.getJSONArray(i)
            AssemblySelection(Uri.parse(a.getString(0)), a.getString(1), a.getString(2), a.getLong(3),
                a.getLong(4), a.getLong(5), a.getInt(6), TimelineStyle(a.getDouble(7).toFloat(), a.getInt(8),
                    a.getBoolean(9), a.getDouble(10).toFloat(), a.getDouble(11).toFloat(), a.getBoolean(12), a.getString(13),
                    a.optString(14, "Original"), a.optInt(15, 100), a.optJSONArray(16)?.let { keys ->
                        (0 until keys.length()).map { keys.getJSONArray(it) }.map {
                            MotionKey(it.getLong(0), it.getDouble(1).toFloat(), it.getDouble(2).toFloat(), it.getDouble(3).toFloat(),
                                it.optDouble(4,0.0).toFloat(),it.optDouble(5,0.0).toFloat(),it.optDouble(6,-.8).toFloat(),
                                it.optDouble(7,1.0).toFloat(),it.optDouble(8,1.0/3).toFloat(),it.optDouble(9,2.0/3).toFloat())
                        }.sortedBy { it.ms }
                    }.orEmpty(), a.optBoolean(17), a.optString(18), a.optLong(19), a.optString(20), CanvasEdit.read(a.optJSONArray(21)), a.optJSONArray(22)?.let { points -> (0 until points.length()).map { points.getJSONArray(it) }.map { it.getLong(0) to it.getDouble(1).toFloat() } }.orEmpty(), Grade.read(a.optJSONObject(23)), a.optJSONArray(24)?.let { layers -> (0 until layers.length()).map { TimelineLayer.read(layers.getJSONObject(it)) } }.orEmpty(),a.optInt(25),a.optInt(26,70),a.optString(27),a.optString(28,"Standard"),a.optString(29),a.optInt(30,1),ClipSound.read(a.optJSONArray(31))), if (a.isNull(32)) null else a.getBoolean(32))
        }
        Draft(clips, draft.optInt("selected", 0), draft.optString("music").takeIf { it.isNotBlank() }?.let(Uri::parse))
    }.getOrNull()

    private var cameraAMark: Pair<AssemblySelection,Long>? = null
    private val dialogueTools = setOf("Reduce background noise","Enhance dialogue","Normalise clip loudness",
        "Lower clip volume","Raise clip volume","Fade audio in and out")
    private var captionTarget: Pair<Int,AssemblySelection>? = null
    private val captionPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val target = captionTarget
        captionTarget = null
        if (uri != null && target != null) {
            Thread {
                val text = runCatching { contentResolver.openInputStream(uri)!!.bufferedReader().use {
                    val chars = CharArray(262145)
                    var count = 0
                    while (count < chars.size) {
                        val n = it.read(chars,count,chars.size-count)
                        if (n < 0) break
                        count += n
                    }
                    require(count < chars.size) { "Choose an SRT under 256K characters" }
                    String(chars,0,count).removePrefix("\uFEFF")
                } }
                runOnUiThread {
                    if (!isDestroyed && !isFinishing && assemblyClips.getOrNull(target.first) == target.second)
                        text.fold({ reviewSubtitles(target.first,target.second,it) },{ toast(it.message ?: "Could not read SRT") })
                }
            }.start()
        }
    }
    private fun reviewSubtitles(i:Int, clip:AssemblySelection, initial:String) {
        val input = android.widget.EditText(this).apply { setText(initial);hint="1\n00:00:00,000 --> 00:00:02,000\nCaption text";minLines=4;maxLines=12 }
        val dialog=DevelopUgandaDialogStyler.PageBuilder(this).setTitle("Review subtitle words and timing").setView(input)
            .setNegativeButton("Cancel",null).setPositiveButton("Save",null).create()
        dialog.setOnShowListener { dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val raw=input.text.toString().trim()
            val cues=DevelopUgandaCaptionReview.parseSrt(raw)
            val blocks=raw.split(Regex("\\r?\\n\\s*\\r?\\n"))
            if (raw.isNotEmpty() && (raw.length>262144 || blocks.size!=cues.size || !DevelopUgandaCaptionReview.burnAllowed("CONFIRMED",cues) ||
                cues.any { it.startMs<0 || it.endMs>clip.durationMs } || cues.zipWithNext().any { it.first.endMs>it.second.startMs })) {
                input.error="Check numbering, timing, overlaps and caption length.";return@setOnClickListener
            }
            if (assemblyClips.getOrNull(i)==clip) {
                checkpoint();assemblyClips[i]=clip.copy(style=clip.style.copy(subtitles=raw))
                refreshAssemblyView();previewAssemblyClip()
            }
            dialog.dismiss()
        } }
        dialog.show()
    }

    private fun editTimeline(operation: String) {
        val i = assemblySelectedIndex
        val clip = assemblyClips.getOrNull(i) ?: run {
            coachStep("Choose a clip before using $operation.", "Add clips" to { assemblyPicker.launch(arrayOf("video/*","image/*")) })
            return
        }
        fun change(style: TimelineStyle, atMs: Long? = null) {
            checkpoint()
            assemblyClips[i] = clip.copy(style = style)
            refreshAssemblyView()
            previewAssemblyClip(atMs)
        }
        when (operation) {
            "Soften skin tones" -> DevelopUgandaDialogStyler.PageBuilder(this).setTitle("Soften skin tones").setMessage("Smooth areas in the skin-tone colour range throughout the shot. Review similarly coloured objects after rendering.")
                .setNegativeButton("Cancel",null).setPositiveButton("Apply"){_,_->exportTimeline(i..i,operation)}.show()
            "Mark event on camera A","Switch to camera B at matching event" -> {
                if(sourceUri!=clip.uri || clip.style.photo || !firstFrameRendered) return toast("Preview the camera clip first")
                val mark=player?.currentPosition ?: return
                if(mark<=clip.trimStartMs || mark>=clip.trimEndMs) return toast("Move the playhead to a shared event inside the clip")
                if(operation.startsWith("Mark")) {
                    cameraAMark=clip to mark
                    toast("Camera A marked. Select the next clip and find the same event.")
                } else {
                    val (first,point)=cameraAMark ?: return toast("Mark the event on camera A first")
                    if(i==0 || assemblyClips[i-1]!==first || first.uri==clip.uri || first.style.cutaway.isNotEmpty() || clip.style.cutaway.isNotEmpty())
                        return toast("Place camera B immediately after the marked camera A")
                    val length=minOf(first.trimEndMs-point,clip.trimEndMs-mark)
                    val second=first.copy(trimStartMs=point,trimEndMs=point+length,style=first.style.copy(cutaway=clip.uri.toString(),cutawayOrigin=point-mark))
                    DevelopUgandaDialogStyler.PageBuilder(this).setTitle("Switch angles at this event?").setMessage("Keep camera A’s sound. Use A before the marker and B for the overlapping footage after it. Export the timeline to review the matched cut.")
                        .setNegativeButton("Cancel",null).setPositiveButton("Switch angles"){_,_->
                            checkpoint();assemblyClips[i-1]=first.copy(trimEndMs=point);assemblyClips[i]=second
                            cameraAMark=null;refreshAssemblyView();previewAssemblyClip()
                        }.show()
                }
            }
            "Generate narration" -> narration()
            "Record voiceover" -> runCatching { voicePicker.launch(Intent(MediaStore.Audio.Media.RECORD_SOUND_ACTION)) }
                .onFailure { toast("Install or enable a sound recorder to record a voiceover") }.let { Unit }
            "Add soundtrack" -> musicPicker.launch(arrayOf("audio/*"))
            in dialogueTools -> if(clip.style.muted || clip.style.photo) toast("Choose a video clip with audible sound")
                else exportTimeline(i..i,operation)
            "Caption style" -> {
                val names=arrayOf("Standard","Editorial","Timecode","Fade in")
                DevelopUgandaDialogStyler.PageBuilder(this).setTitle("Caption style").setItems(names){_,n->change(clip.style.copy(captionPreset=names[n]))}.show()
            }
            "Find filler words and gaps" -> {
                val cues=DevelopUgandaCaptionReview.parseSrt(clip.style.subtitles).filter { it.endMs>clip.trimStartMs && it.startMs<clip.trimEndMs }
                if(cues.isEmpty())return toast("Add reviewed timed captions first")
                val matches=mutableListOf<Pair<Long,String>>()
                val filler=Regex("\\b(um+|uh+|erm+|hmm+)\\b",RegexOption.IGNORE_CASE)
                cues.filter {filler.containsMatchIn(it.text)}.forEach { matches+=it.startMs to "Possible filler · ${it.text}" }
                cues.zipWithNext().filter{it.second.startMs-it.first.endMs>=500}.forEach{matches+=it.first.endMs to "Caption gap · ${it.second.startMs-it.first.endMs} ms"}
                if(matches.isEmpty()) return toast("No matching fillers or caption gaps of 0.5 seconds or longer")
                val sorted=matches.sortedBy{it.first}
                DevelopUgandaDialogStyler.PageBuilder(this).setTitle("Tap a match to review the footage").setItems(sorted.map{it.second}.toTypedArray()){_,n->previewAssemblyClip(sorted[n].first)}.show()
            }
            "Import SRT" -> { captionTarget=i to clip;captionPicker.launch(arrayOf("*/*")) }
            "Edit timed captions" -> reviewSubtitles(i,clip,clip.style.subtitles)
            "Generate captions from speech" -> {
                statusView.text="Transcribing the source audio…"
                DevelopUgandaTranscriptEngine.transcribe(this,clip.uri) { result -> runOnUiThread {
                    if(!isDestroyed && !isFinishing && assemblyClips.getOrNull(i)==clip) {
                        statusView.text=result.detail
                        if(!result.srtDraft.isNullOrBlank()) reviewSubtitles(i,clip,result.srtDraft)
                        else DevelopUgandaDialogStyler.PageBuilder(this).setTitle("Transcription").setMessage(result.transcript.ifBlank { result.detail }).setPositiveButton("Done",null).show()
                    }
                } }
            }
            "Keep a spoken passage","Assemble captioned passages" -> {
                val cues=DevelopUgandaCaptionReview.parseSrt(clip.style.subtitles).filter { it.endMs>clip.trimStartMs && it.startMs<clip.trimEndMs }
                if(cues.isEmpty()) return toast("Import or generate timed captions and review them first")
                fun keep(parts:List<DevelopUgandaCaptionCue>) {
                    checkpoint();assemblyClips.removeAt(i)
                    assemblyClips.addAll(i,parts.map { clip.copy(trimStartMs=maxOf(it.startMs,clip.trimStartMs),trimEndMs=minOf(it.endMs,clip.trimEndMs)) })
                    refreshAssemblyView();previewAssemblyClip()
                }
                if(operation=="Keep a spoken passage") DevelopUgandaDialogStyler.PageBuilder(this).setTitle("Keep a spoken passage")
                    .setItems(cues.map{it.text}.toTypedArray()){_,n->keep(listOf(cues[n]))}.show()
                else DevelopUgandaDialogStyler.PageBuilder(this).setTitle("Keep ${cues.size} captioned passages?").setMessage("Gaps between reviewed captions will be cut from the selected clip.")
                    .setNegativeButton("Cancel",null).setPositiveButton("Assemble"){_,_->keep(cues)}.show()
            }
            "Add photo or video overlay" -> {
                overlayTarget=i to clip
                overlayPicker.launch(arrayOf("image/*","video/*"))
            }
            "Manage overlays" -> if(clip.style.layers.isEmpty()) toast("Add a photo or video overlay first") else overlayControls(i,clip).open()
            "Track a person" -> analyzeFraming(clip,i,personOnly=true)
            "Find and Follow" -> {
                if(clip.style.cutaway.isNotEmpty())return toast("Make a compound clip before tracking a cutaway")
                if(clip.style.photo)return toast("Choose a video clip")
                val existing=File(clip.style.followFile).isFile
                val names=if(existing)arrayOf("Outline","Brighten subject","Soften background","Pick a new subject","Remove mask") else arrayOf("Tap or describe a subject")
                DevelopUgandaDialogStyler.PageBuilder(this).setTitle(operation).setItems(names){_,n->
                    when {
                        !existing || n==3 -> selectTrackingPoint(clip,i,find=true)
                        n==4 -> change(clip.style.copy(followFile=""))
                        else -> change(clip.style.copy(followMode=n+1))
                    }
                }.show()
            }
            "Track a selected object" -> selectTrackingPoint(clip,i)
            "Stabilise","Relight","Reduce flicker" -> {
                if(clip.style.photo && operation!="Relight")return toast("Choose a video clip")
                val choices=when(operation){
                    "Stabilise"->arrayOf("Light · small shakes","Balanced","Strong · larger shakes")
                    "Relight"->arrayOf("Lift shadows","Soften highlights","Centre fill light")
                    else->arrayOf("Short · 3 frames","Balanced · 7 frames","Long · 15 frames")
                }
                DevelopUgandaDialogStyler.PageBuilder(this).setTitle(operation).setItems(choices){_,n-> exportTimeline(i..i,operation,repairLevel=n) }.show()
            }
            "Transition to next" -> {
                val next=assemblyClips.getOrNull(i+1) ?: return toast("Select a clip with another shot after it")
                val available=minOf(clip.style.editedDuration(clip.trimStartMs,clip.trimEndMs),next.style.editedDuration(next.trimStartMs,next.trimEndMs)).toLong()
                val timings=listOf(250L,500L,1000L,1500L).filter {it<available-34}
                if(timings.isEmpty())return toast("Both shots need more than a quarter second")
                val names=shotTransitions.keys.toList()
                DevelopUgandaDialogStyler.PageBuilder(this).setTitle("Transition into next shot").setItems(names.toTypedArray()){_,n->
                    DevelopUgandaDialogStyler.PageBuilder(this).setTitle(names[n]).setItems(timings.map{"${it/1000.0} seconds"}.toTypedArray()){_,j->
                        exportTimeline(i..i+1,names[n],transitionMs=timings[j])
                    }.show()
                }.show()
            }
            "Shot effect" -> DevelopUgandaDialogStyler.PageBuilder(this).setTitle("Visual effect").setItems(shotEffects.toTypedArray()){_,n->
                if(n==0)change(clip.style.copy(shotEffect=0)) else {
                    val amount=SeekBar(this).apply{max=100;progress=clip.style.effectAmount}
                    DevelopUgandaDialogStyler.PageBuilder(this).setTitle("${shotEffects[n]} strength").setView(amount).setNegativeButton("Cancel",null)
                        .setPositiveButton("Apply"){_,_->change(clip.style.copy(shotEffect=n,effectAmount=amount.progress))}.show()
                }
            }.show()
            "Stickers" -> {
                fun addSticker(description:String) {
                    if(description.isBlank())return toast("Enter a sticker description")
                    val bitmap=GraphicSticker.draw(description)
                    val preview=android.widget.ImageView(this).apply {setImageBitmap(bitmap);adjustViewBounds=true;maxHeight=dp(220)}
                    DevelopUgandaDialogStyler.PageBuilder(this).setTitle("Sticker preview").setView(preview).setNegativeButton("Cancel",null)
                        .setPositiveButton("Add to clip"){_,_->
                            val f=File.createTempFile("sticker-",".png",filesDir)
                            val saved=runCatching { f.outputStream().use { check(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)) } }
                            if(saved.isFailure){f.delete();toast("Could not save sticker")} else {
                                val layer=TimelineLayer(Uri.fromFile(f).toString(),description,true,clip.trimStartMs,clip.trimEndMs-clip.trimStartMs,scale=28)
                                val edited=clip.copy(style=clip.style.copy(layers=clip.style.layers+layer))
                                change(edited.style)
                                overlayControls(i,edited).edit(edited.style.layers.lastIndex)
                            }
                        }.setOnDismissListener{bitmap.recycle()}.show()
                }
                DevelopUgandaDialogStyler.PageBuilder(this).setTitle("Stickers").setItems(arrayOf("Choose a sticker","Create from description","Import sticker image")){_,n->
                    when(n){
                        0->DevelopUgandaDialogStyler.PageBuilder(this).setTitle("Choose a sticker").setItems(GraphicSticker.presets.toTypedArray()){_,j->addSticker(GraphicSticker.presets[j])}.show()
                        1->{val input=android.widget.EditText(this).apply{hint="Gold crown badge with text \"Guest\"" }
                            DevelopUgandaDialogStyler.PageBuilder(this).setTitle("Describe a graphic sticker").setView(input).setNegativeButton("Cancel",null)
                                .setPositiveButton("Generate"){_,_->addSticker(input.text.toString().trim().take(160))}.show()}
                        else->{overlayTarget=i to clip;overlayPicker.launch(arrayOf("image/*"))}
                    }
                }.show()
            }
            "Detect scene cuts" -> detectSceneCuts(clip, i)
            "Freeze frame" -> freezeFrame(clip, i)
            "Remove marked middle" -> {
                val start = currentStartMs()
                val end = currentEndMs()
                if (sourceUri != clip.uri || start <= clip.trimStartMs || end >= clip.trimEndMs || start >= end)
                    return toast("Set the two trim handles inside the clip around the section to remove")
                checkpoint()
                assemblyClips[i] = clip.copy(trimEndMs = start)
                assemblyClips.add(i + 1, clip.copy(trimStartMs = end))
                refreshAssemblyView()
                previewAssemblyClip()
            }
            "Add video cutaway" -> {
                cutawayTarget = i to clip
                cutawayPicker.launch(arrayOf("video/*"))
            }
            "Remove cutaway" -> change(clip.style.copy(cutaway = ""))
            "Make compound clip" -> {
                val range = groupRange(i)
                if (range.count() < 2 && clip.style.cutaway.isEmpty()) return toast("Group neighbouring clips or add a cutaway first")
                exportTimeline(range)
            }
            "Expand compound clip" -> {
                val original = readTimelineDraft("compound:${clip.uri}") ?: return toast("Select a compound clip")
                DevelopUgandaDialogStyler.PageBuilder(this).setTitle("Restore compound sources?")
                    .setMessage("Restores the source clips and their edits from the moment this compound was created.")
                    .setNegativeButton("Cancel", null).setPositiveButton("Restore") { _, _ ->
                        checkpoint()
                        assemblyClips.removeAt(i)
                        assemblyClips.addAll(i, original.clips)
                        refreshAssemblyView()
                        previewAssemblyClip()
                    }.show()
            }
            "Reverse clip", "Optical flow slow motion" -> {
                if (clip.style.photo) return toast("Choose a video clip")
                if (timeRenderer != null) return toast("A time edit is already rendering")
                if (operation == "Reverse clip") exportTimeline(i..i, "Reverse", 1f)
                else DevelopUgandaDialogStyler.PageBuilder(this).setTitle("Motion-interpolated slow motion").setItems(arrayOf("Half speed · 0.5×", "Quarter speed · 0.25×")) { _, n ->
                    exportTimeline(i..i,"Optical flow",if (n == 0) .5f else .25f)
                }.show()
            }
            "Speed ramp" -> {
                val range = clip.trimEndMs - clip.trimStartMs
                if (range < 5) return toast("Select a longer section")
                val names = arrayOf("Accelerate","Decelerate","Slow middle","Custom curve")
                val presets = listOf(listOf(.5f,.75f,1f,1.5f,2f),listOf(2f,1.5f,1f,.75f,.5f),listOf(1f,.5f,.25f,.5f,1f))
                fun apply(values: List<Float>) = change(clip.style.copy(speed=1f,curve=values.mapIndexed { index, value ->
                    clip.trimStartMs + range*index/(values.size-1) to value }))
                DevelopUgandaDialogStyler.PageBuilder(this).setTitle("Speed ramp").setItems(names) { _, n ->
                    if (n < presets.size) apply(presets[n])
                    else {
                        val panel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16),0,dp(16),0) }
                        val bars = (0..4).map { point ->
                            val label = TextView(this)
                            panel.addView(label)
                            SeekBar(this).apply {
                                max=15
                                progress=(clip.style.rateAt(clip.trimStartMs+range*point/4)*4).roundToInt().coerceIn(1,16)-1
                                fun update() { label.text = "${point*25}% of clip    ${(progress+1)/4f}×" }
                                update()
                                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                                    override fun onProgressChanged(bar: SeekBar?,value: Int,user: Boolean) = update()
                                    override fun onStartTrackingTouch(bar: SeekBar?) {}
                                    override fun onStopTrackingTouch(bar: SeekBar?) {}
                                })
                                panel.addView(this)
                            }
                        }
                        DevelopUgandaDialogStyler.PageBuilder(this).setTitle("Custom speed curve").setView(android.widget.ScrollView(this).apply { addView(panel) })
                            .setNegativeButton("Cancel",null).setPositiveButton("Apply") { _, _ -> apply(bars.map { (it.progress+1)/4f }) }.show()
                    }
                }.show()
            }
            "Group with next" -> {
                val left = groupRange(i)
                if (left.last == assemblyClips.lastIndex) return toast("Place another clip after this group")
                val right = groupRange(left.last + 1)
                checkpoint()
                val id = java.util.UUID.randomUUID().toString()
                for (j in left.first..right.last) assemblyClips[j] = assemblyClips[j].let { it.copy(style = it.style.copy(group = id)) }
                refreshAssemblyView()
            }
            "Ungroup" -> {
                checkpoint()
                for (j in groupRange(i)) assemblyClips[j] = assemblyClips[j].let { it.copy(style = it.style.copy(group = "")) }
                refreshAssemblyView()
            }
            "Split at playhead", "Apply trim" -> {
                if (sourceUri != clip.uri || !firstFrameRendered) {
                    previewAssemblyClip()
                    return toast("Preview the selected clip, then choose the cut point")
                }
                if (operation == "Split at playhead") {
                    val now = player?.currentPosition ?: return
                    val frames = indexes.get(clip.uri) ?: return toast("Reading source frames. Try Split again when the frame number appears.")
                    val cut = frames.times[frames.nearest(now)]
                    if (cut <= clip.trimStartMs || cut >= clip.trimEndMs) {
                        coachStep("Split paused · Move the playhead inside the clip.", "Split here" to {
                            coachPanel.visibility = View.GONE
                            editTimeline("Split at playhead")
                        })
                        return
                    }
                    checkpoint()
                    assemblyClips[i] = clip.copy(trimEndMs = cut)
                    assemblyClips.add(i + 1, clip.copy(trimStartMs = cut))
                    assemblySelectedIndex = i + 1
                } else {
                    val start = currentStartMs()
                    val end = currentEndMs()
                    if (clip.style.cutaway.isNotEmpty() && (start < clip.trimStartMs || end > clip.trimEndMs)) return toast("Remove the cutaway before extending this clip")
                    if (end <= start || end > clip.durationMs) return toast("Choose a valid trim range")
                    checkpoint()
                    assemblyClips[i] = clip.copy(trimStartMs = start, trimEndMs = end)
                }
                refreshAssemblyView()
                previewAssemblyClip()
            }
            "Duplicate" -> {
                checkpoint()
                assemblyClips.add(i + 1, clip)
                assemblySelectedIndex = i + 1
                refreshAssemblyView()
                previewAssemblyClip()
            }
            "Filters and colour grading" -> GradeControls(this,clip.style,{ change(it) },{
                lutTarget=i to clip
                lutPicker.launch(arrayOf("*/*"))
            },{ editTimeline("Filters") },{ if(clip.style.photo) toast("Choose a video clip") else Studio943.open(this,clip.uri) }).open()
            "Filters" -> {
                val names = arrayOf("Original", "Warm", "Cool", "Monochrome", "Vivid")
                DevelopUgandaDialogStyler.PageBuilder(this).setTitle("Clip filter").setSingleChoiceItems(names, names.indexOf(clip.style.filter)) { dialog, n ->
                    dialog.dismiss()
                    if (n == 0) change(clip.style.copy(filter = names[n]))
                    else {
                        val strength = SeekBar(this).apply { max = 100; progress = clip.style.strength }
                        DevelopUgandaDialogStyler.PageBuilder(this).setTitle("${names[n]} intensity").setView(strength)
                            .setNegativeButton("Cancel", null).setPositiveButton("Apply") { _, _ ->
                                change(clip.style.copy(filter = names[n], strength = strength.progress))
                            }.show()
                    }
                }.show()
            }
            "Keyframes and animation" -> {
                if (sourceUri != clip.uri || !firstFrameRendered) return toast("Preview the clip first")
                player?.pause()
                val ms = (player?.currentPosition ?: return).coerceIn(clip.trimStartMs, clip.trimEndMs)
                val keys = clip.style.keys
                val visible = keys.filter { it.ms in clip.trimStartMs..clip.trimEndMs }
                val entries = listOf("Set keyframe at playhead") + visible.map { "Edit keyframe · ${it.ms / 1000.0} s" }
                DevelopUgandaDialogStyler.PageBuilder(this).setTitle("Keyframes and animation").setItems(entries.toTypedArray()) { _, n ->
                    val key = if (n > 0) visible[n - 1] else if (keys.isEmpty()) MotionKey(ms, 1f, 0f, 0f) else motionAt(keys, ms).copy(ms = ms)
                    val panel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16),0,dp(16),0) }
                    fun slider(name: String, low: Int, high: Int, value: Float, unit: String = "%"): SeekBar {
                        val caption = TextView(this)
                        panel.addView(caption)
                        return SeekBar(this).apply {
                            max = high-low; progress = value.roundToInt()-low
                            fun update() { caption.text = "$name   ${progress+low}$unit" }
                            update()
                            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                                override fun onProgressChanged(bar: SeekBar?, position: Int, fromUser: Boolean) = update()
                                override fun onStartTrackingTouch(bar: SeekBar?) {}
                                override fun onStopTrackingTouch(bar: SeekBar?) {}
                            })
                            panel.addView(this)
                        }
                    }
                    val zoom = slider("Scale",25,300,key.zoom*100)
                    val pan = slider("Horizontal position",-100,100,key.x*100)
                    val tilt = slider("Vertical position",-100,100,key.y*100)
                    val angle = slider("Rotation",-360,360,key.angle,"°")
                    val titleX = slider("Title horizontal",-100,100,key.titleX*100)
                    val titleY = slider("Title vertical",-100,100,key.titleY*100)
                    val gain = slider("Clip audio",0,100,key.gain*100)
                    panel.addView(TextView(this).apply { text="Motion to next keyframe" })
                    val graph = KeyframeGraph(this,key.easeStart,key.easeEnd)
                    panel.addView(graph, LinearLayout.LayoutParams(-1,dp(132)))
                    val presets = LinearLayout(this)
                    listOf("Linear" to (1f/3 to 2f/3),"Ease in" to (0f to .35f),"Ease out" to (.65f to 1f),"Ease both" to (0f to 1f)).forEach { (name,handles) ->
                        presets.addView(action(name,DevelopUgandaFivemods8Theme.content) { graph.setHandles(handles.first,handles.second) },weight())
                    }
                    panel.addView(presets)
                    val others = keys.filter { it.ms != key.ms }
                    val editor = DevelopUgandaDialogStyler.PageBuilder(this).setTitle("Keyframe · ${key.ms / 1000.0} s")
                        .setView(android.widget.ScrollView(this).apply { addView(panel) })
                        .setNegativeButton("Cancel", null).setPositiveButton("Save") { _, _ ->
                            val point = MotionKey(key.ms,(25+zoom.progress)/100f,(pan.progress-100)/100f,(tilt.progress-100)/100f,
                                (angle.progress-360).toFloat(),(titleX.progress-100)/100f,(titleY.progress-100)/100f,
                                gain.progress/100f,graph.first,graph.second)
                            change(clip.style.copy(keys = (others + point).sortedBy { it.ms }), key.ms)
                        }
                    if (keys.any { it.ms == key.ms }) editor.setNeutralButton("Delete") { _, _ -> change(clip.style.copy(keys = others), key.ms) }
                    editor.show()
                }.show()
            }
            "Speed" -> {
                val rates = listOf(.25f, 0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f, 3f, 4f)
                DevelopUgandaDialogStyler.PageBuilder(this).setTitle("Clip speed").setItems(rates.map { "${it}×" }.toTypedArray()) { _, n ->
                    change(clip.style.copy(speed = rates[n], curve = emptyList()))
                }.show()
            }
            "Rotate" -> change(clip.style.copy(rotation = (clip.style.rotation + 90) % 360))
            "Mirror" -> change(clip.style.copy(mirror = !clip.style.mirror))
            "Mute / unmute" -> change(clip.style.copy(muted = !clip.style.muted))
            "Brightness", "Contrast" -> {
                val values = listOf(-0.25f, -0.1f, 0f, 0.1f, 0.25f)
                DevelopUgandaDialogStyler.PageBuilder(this).setTitle(operation).setItems(values.map { "${(it*100).roundToInt()}%" }.toTypedArray()) { _, n ->
                    change(if (operation == "Brightness") clip.style.copy(brightness = values[n]) else clip.style.copy(contrast = values[n]))
                }.show()
            }
            "Clip title" -> {
                val field = android.widget.EditText(this).apply { setText(clip.style.title); hint = "Text shown during this clip" }
                DevelopUgandaDialogStyler.PageBuilder(this).setTitle("Clip title").setView(field).setNegativeButton("Cancel", null)
                    .setPositiveButton("Apply") { _, _ -> change(clip.style.copy(title = field.text.toString().trim().take(100))) }.show()
            }
        }
    }

    private inline fun <T> withEditorRetriever(read: (MediaMetadataRetriever) -> T): T {
        val reader = MediaMetadataRetriever()
        return try { read(reader) } finally { reader.release() }
    }

    private fun groupRange(i: Int): IntRange {
        val id = assemblyClips[i].style.group
        var first = i
        var last = i
        if (id.isNotEmpty()) {
            while (first > 0 && assemblyClips[first-1].style.group == id) first--
            while (last < assemblyClips.lastIndex && assemblyClips[last+1].style.group == id) last++
        }
        return first..last
    }

    private var cutawayTarget: Pair<Int, AssemblySelection>? = null
    private val cutawayPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val (i, clip) = cutawayTarget ?: return@registerForActivityResult
        cutawayTarget = null
        if (uri == null || assemblyClips.getOrNull(i) != clip) return@registerForActivityResult
        val duration = runCatching {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            withEditorRetriever { it.setDataSource(this, uri); it.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLong() ?: 0L }
        }.getOrDefault(0L)
        if (duration < clip.trimEndMs - clip.trimStartMs) return@registerForActivityResult toast("Choose a cutaway at least as long as the selected section, or split the section first")
        checkpoint()
        assemblyClips[i] = clip.copy(style = clip.style.copy(cutaway = uri.toString(), cutawayOrigin = clip.trimStartMs))
        refreshAssemblyView()
        toast("Cutaway covers this section in the export. Source audio stays in place.")
    }

    private fun showTimelineCanvas() {
        val i = assemblySelectedIndex
        val clip = assemblyClips.getOrNull(i) ?: return chooseCanvasRatio()
        val names = arrayOf("Aspect ratio and fit", "Crop edges", "Position and scale", "Rotate 90°", "Mirror horizontally",
            if (clip.style.canvas.blur) "Turn off blurred background" else "Use blurred background",
            "Auto reframe subject", "Reset clip framing")
        fun apply(style: TimelineStyle) {
            if (assemblyClips.getOrNull(i) != clip) return
            checkpoint()
            assemblyClips[i] = clip.copy(style = style)
            refreshAssemblyView()
            previewAssemblyClip()
        }
        DevelopUgandaDialogStyler.PageBuilder(this).setTitle("Framing and canvas").setItems(names) { _, choice ->
            val c = clip.style.canvas
            when(choice) {
                0 -> chooseCanvasRatio()
                1, 2 -> {
                    val crop = choice == 1
                    val panel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16),0,dp(16),0) }
                    fun control(name: String, value: Int, low: Int, high: Int): SeekBar {
                        val title = TextView(this)
                        panel.addView(title)
                        return SeekBar(this).apply {
                            max = high-low; progress = value-low
                            fun label() { title.text = "$name  ${progress+low}%" }
                            label()
                            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                                override fun onProgressChanged(bar: SeekBar?, p: Int, user: Boolean) = label()
                                override fun onStartTrackingTouch(bar: SeekBar?) {}
                                override fun onStopTrackingTouch(bar: SeekBar?) {}
                            })
                            panel.addView(this)
                        }
                    }
                    val bars = if (crop) listOf(control("Left",c.left,0,49),control("Right",c.right,0,49),
                        control("Top",c.top,0,49),control("Bottom",c.bottom,0,49))
                    else listOf(control("Scale",c.scale,25,300),control("Horizontal",c.x,-100,100),control("Vertical",c.y,-100,100))
                    DevelopUgandaDialogStyler.PageBuilder(this).setTitle(names[choice]).setView(android.widget.ScrollView(this).apply { addView(panel) })
                        .setNegativeButton("Cancel",null).setPositiveButton("Apply") { _, _ ->
                            val v = bars.map { it.progress }
                            apply(clip.style.copy(canvas = if(crop) c.copy(left=v[0],right=v[1],top=v[2],bottom=v[3])
                                else c.copy(scale=v[0]+25,x=v[1]-100,y=v[2]-100)))
                        }.show()
                }
                3 -> apply(clip.style.copy(rotation=(clip.style.rotation+90)%360))
                4 -> apply(clip.style.copy(mirror=!clip.style.mirror))
                5 -> apply(clip.style.copy(canvas=c.copy(blur=!c.blur)))
                6 -> analyzeFraming(clip,i)
                7 -> apply(clip.style.copy(rotation=0,mirror=false,canvas=CanvasEdit()))
            }
        }.show()
    }

    private lateinit var coachPanel: LinearLayout
    private var coachSession = 0
    private var waitingForGuideClip = false
    private val coachPrefs get() = duSharedPreferences("editor_coach", MODE_PRIVATE)

    internal fun trackingGuideLabel() = if (coachPrefs.getBoolean("tracked", false))
        "Replay guide · Track an object" else "Guide me · Track an object"

    private fun coachStep(message: String, vararg actions: Pair<String, () -> Unit>) {
        coachPanel.visibility = View.VISIBLE
        coachPanel.removeAllViews()
        coachPanel.addView(label(message, 13f, Color.WHITE, true).apply {
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        })
        val row = LinearLayout(this)
        coachPanel.addView(row)
        for ((name, click) in actions.toList() + ("Dismiss" to {
            coachSession++
            waitingForGuideClip = false
            coachPanel.visibility = View.GONE
        })) row.addView(action(name, Color.WHITE, click), LinearLayout.LayoutParams(0,dp(48),1f))
    }

    internal fun startTrackingGuide() {
        coachSession++
        val index = assemblySelectedIndex
        val clip = assemblyClips.getOrNull(index)
        if (clip == null || clip.style.photo && clip.style.cutaway.isEmpty()) {
            waitingForGuideClip = true
            coachStep("Step 1 · Choose a video with a moving object.", "Add video" to {
                assemblyPicker.launch(arrayOf("video/*"))
            })
        } else {
            waitingForGuideClip = false
            selectTrackingPoint(clip, index, coachSession)
        }
    }

    private var playbackMask:java.io.RandomAccessFile?=null
    @Volatile private var followSerial=0

    private fun selectTrackingPoint(clip:AssemblySelection,index:Int,session:Int?=null,find:Boolean=false) {
        fun guiding() = session != null && session == coachSession
        if(clip.style.photo && clip.style.cutaway.isEmpty())return toast("Choose a moving clip")
        val uri=clip.style.cutaway.takeIf { it.isNotEmpty() }?.let(Uri::parse) ?: clip.uri
        val offset=if(clip.style.cutaway.isEmpty())0L else clip.style.cutawayOrigin
        fun frame(reader:MediaMetadataRetriever,ms:Long,limit:Int):android.graphics.Bitmap? {
            val us=(ms-offset)*1000
            return if(Build.VERSION.SDK_INT>=27) reader.getScaledFrameAtTime(us,MediaMetadataRetriever.OPTION_CLOSEST,limit,limit)
            else reader.getFrameAtTime(us,MediaMetadataRetriever.OPTION_CLOSEST)?.let { full ->
                val scale=minOf(1f,limit.toFloat()/maxOf(full.width,full.height))
                android.graphics.Bitmap.createScaledBitmap(full,maxOf(1,(full.width*scale).roundToInt()),maxOf(1,(full.height*scale).roundToInt()),true).also { if(it!==full)full.recycle() }
            }
        }
        val image=runCatching{withEditorRetriever {it.setDataSource(this,uri);requireNotNull(frame(it,clip.trimStartMs,540))}}.getOrNull() ?: run {
            if (guiding()) coachStep("Could not read the first frame. Choose another video.", "Add video" to {
                waitingForGuideClip = true
                assemblyPicker.launch(arrayOf("video/*"))
            })
            return toast("Could not read the first frame")
        }
        val tip = label("Step 1 of 3 · Tap a distinctive detail on the object.", 14f, Color.WHITE, true)
        var selected:Pair<Float,Float>?=null
        val pixels=if(find)FollowMask.pixels(image) else IntArray(0)
        var useFace=false
        var subject:FollowMask.Region?=null
        var overlay:android.graphics.Bitmap?=null
        fun select(region:FollowMask.Region?) {
            subject=region
            overlay?.recycle();overlay=null
            if(region!=null){
                val n=FollowMask.N
                val colors=IntArray(n*n){i->
                    if(!FollowMask.inside(region.bits,i))0 else if(i%n==0 || i%n==n-1 || i<n || i>=n*(n-1) ||
                        listOf(i-1,i+1,i-n,i+n).any{!FollowMask.inside(region.bits,it)}) 0xff49ffbd.toInt() else 0x3349ffbd
                }
                overlay=android.graphics.Bitmap.createBitmap(colors,n,n,android.graphics.Bitmap.Config.ARGB_8888)
            }
            tip.text=if(region==null)"No clear match. Tap another detail." else "Check the outline. Tap Follow or pick another point."
        }
        val view=object:View(this){
            init { tag="du.tracking.point"; contentDescription="Select an object detail on the first frame" }
            val area=android.graphics.RectF()
            val paint=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG)
            override fun onDraw(c:android.graphics.Canvas){
                val k=minOf(width.toFloat()/image.width,height.toFloat()/image.height)
                val w=image.width*k;val h=image.height*k
                area.set((width-w)/2,(height-h)/2,(width+w)/2,(height+h)/2)
                paint.style=android.graphics.Paint.Style.FILL;c.drawBitmap(image,null,area,paint)
                overlay?.let { c.drawBitmap(it,null,area,paint) }
                if(!find)selected?.let { (x,y)->paint.color=Color.WHITE;paint.strokeWidth=dp(2).toFloat();paint.style=android.graphics.Paint.Style.STROKE
                    c.drawCircle(area.left+x*w,area.top+y*h,dp(12).toFloat(),paint) }
            }
            override fun onTouchEvent(e:android.view.MotionEvent):Boolean{
                if(area.contains(e.x,e.y) && e.actionMasked==android.view.MotionEvent.ACTION_UP){
                    selected=(e.x-area.left)/area.width() to (e.y-area.top)/area.height();if(find){
                        useFace=false
                        val (x,y)=selected!!;val n=FollowMask.N
                        select(FollowMask.region(pixels,(y*(n-1)).roundToInt()*n+(x*(n-1)).roundToInt()))
                    }else tip.text="Step 2 of 3 · Point selected. Tap Track."
                    invalidate();performClick()
                };return true
            }
            override fun performClick():Boolean {super.performClick();return true}
        }
        val holder=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; if(guiding() || find)addView(tip); addView(view,LinearLayout.LayoutParams(-1,dp(240))) }
        if(find){
            tip.text="Tap the subject, or find it by colour and shape."
            val prompt=android.widget.EditText(this).apply{isSingleLine=true;hint="e.g. white pipe on the paving"}
            holder.addView(action("Use face outline",Color.WHITE){
                val copy=image.copy(android.graphics.Bitmap.Config.ARGB_8888,false)
                val seed=selected ?: (.5f to .5f)
                tip.text="Finding the face outline…"
                Thread{
                    val detector=FollowMask.faceDetector()
                    val match=try{runCatching{FollowMask.face(detector,copy,seed)}.getOrNull()}finally{detector.close();copy.recycle()}
                    runOnUiThread{if(view.isAttachedToWindow){select(match);useFace=match!=null;view.invalidate()}}
                }.start()
            })
            holder.addView(prompt)
            holder.addView(action("Find match",Color.WHITE){
                useFace=false
                val words=prompt.text.toString().trim()
                val local=FollowMask.describe(pixels,words)
                if(local!=null){select(local);view.invalidate()}
                else if(words.isNotBlank()){
                    val copy=image.copy(android.graphics.Bitmap.Config.ARGB_8888,false)
                    tip.text="Searching the first frame…"
                    Thread {
                        val match=try {runCatching {FollowMask.named(copy,pixels,words)}.getOrNull()} finally {copy.recycle()}
                        runOnUiThread {if(view.isAttachedToWindow && prompt.text.toString().trim()==words){select(match);view.invalidate()}}
                    }.start()
                }
            })
        }
        val dialog=DevelopUgandaDialogStyler.PageBuilder(this).setTitle(if(find)"Find and Follow" else "Tap a distinct detail on the subject").setView(holder).setNegativeButton("Cancel",null).setPositiveButton(if(find)"Follow" else "Track",null).create()
        var started = false
        dialog.setOnDismissListener{
            image.recycle();overlay?.recycle()
            if (!started && guiding()) coachStep("Guide paused · No tracking changes made.", "Resume" to { startTrackingGuide() })
        }
        dialog.setOnShowListener{dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener{
            if(find){
                val first=subject
                if(first==null)toast("Select an outline first") else {
                    started=true;dialog.dismiss()
                    val serial=++followSerial
                    statusView.text="Following subject…"
                    Thread{
                        val dest=File.createTempFile("follow-",".mask",filesDir)
                        var misses=0;var hits=0
                        val result=runCatching{
                            java.io.DataOutputStream(dest.outputStream().buffered()).use { output ->
                                output.writeLong(clip.trimStartMs);output.writeLong(clip.trimEndMs)
                                val detector=if(useFace)FollowMask.faceDetector() else null
                                try { withEditorRetriever { reader ->
                                    reader.setDataSource(this,uri)
                                    var last=first!!
                                    var at=clip.trimStartMs
                                    val empty=ByteArray(FollowMask.BYTES)
                                    while(at<clip.trimEndMs){
                                        check(serial==followSerial && !isDestroyed && !isFinishing)
                                        val found=if(at==clip.trimStartMs)first else frame(reader,at,384)?.let{b->
                                            try {if(detector==null)FollowMask.next(FollowMask.pixels(b),last,first) else FollowMask.face(detector,b,last.x.toFloat()/FollowMask.N to last.y.toFloat()/FollowMask.N)} finally {b.recycle()}
                                        }
                                        if(found==null)misses++ else {last=found;hits++}
                                        output.write(found?.bits ?: empty)
                                        if((hits+misses)%8==1){
                                            val state=if(found==null)"Searching" else "Following"
                                            val percent=100*(at-clip.trimStartMs)/(clip.trimEndMs-clip.trimStartMs)
                                            runOnUiThread{if(serial==followSerial && !isDestroyed)statusView.text="$state · $percent%"}
                                        }
                                        at+=FollowMask.STEP
                                    }
                                } } finally {detector?.close()}
                            }
                        }
                        runOnUiThread {
                            if(result.isFailure || isDestroyed || isFinishing || serial!=followSerial || assemblyClips.getOrNull(index)!=clip){
                                dest.delete()
                                if(!isDestroyed && serial==followSerial)toast("Tracking stopped · select the clip again")
                            }else{
                                checkpoint();assemblyClips[index]=clip.copy(style=clip.style.copy(followFile=dest.path,followMode=1))
                                refreshAssemblyView();if(assemblySelectedIndex==index)previewAssemblyClip()
                                toast("Mask saved · $hits matched, $misses searching. Open Find and Follow for effects.")
                            }
                        }
                    }.start()
                }
                return@setOnClickListener
            }
            val seed=selected
            if(seed==null)toast("Tap the detail to follow") else {
                started = true
                dialog.dismiss()
                if (guiding()) coachStep("Step 3 of 3 · Tracking the selected detail…")
                statusView.text="Tracking selected detail…"
                Thread{
                    val result=runCatching{withEditorRetriever{reader->
                        reader.setDataSource(this,uri)
                        val first=requireNotNull(frame(reader,clip.trimStartMs,192))
                        val tracker=try{ClipPointTracker(first,seed.first,seed.second)}finally{first.recycle()}
                        val points=mutableListOf(MotionKey(clip.trimStartMs,1f,seed.first,seed.second))
                        var found=0
                        var at=clip.trimStartMs+150
                        while(at<clip.trimEndMs && !isDestroyed && !isFinishing){
                            frame(reader,at,192)?.let{b->try{
                                val point=tracker.next(b)
                                if(point!=null){found++;points.add(MotionKey(at,1f,point.first,point.second))}
                                else points.add(points.last().copy(ms=at))
                            }finally{b.recycle()}}
                            if ((at-clip.trimStartMs) % 1500L == 0L) {
                                val percent = (at-clip.trimStartMs)*100/(clip.trimEndMs-clip.trimStartMs)
                                runOnUiThread { if (!isDestroyed && guiding() && coachPanel.visibility == View.VISIBLE)
                                    (coachPanel.getChildAt(0) as? TextView)?.text = "Tracking · $percent% analysed" }
                            }
                            at+=150
                        }
                        require(found>0){"No reliable match · try a more textured detail"}
                        points
                    }}
                    runOnUiThread{
                        if(isDestroyed || isFinishing)return@runOnUiThread
                        if (assemblyClips.getOrNull(index)!=clip || assemblySelectedIndex!=index || session != null && !guiding()) {
                            if (guiding()) coachStep("Selection changed · Choose the object again.", "Restart" to { startTrackingGuide() })
                            return@runOnUiThread
                        }
                        val points=result.getOrNull()
                        if(points==null){statusView.text=result.exceptionOrNull()?.message ?: "Could not track subject";if(guiding()) coachStep("Could not follow that detail.", "Pick another point" to { startTrackingGuide() });return@runOnUiThread}
                        checkpoint()
                        assemblyClips[index]=clip.copy(style=clip.style.copy(canvas=clip.style.canvas.copy(subject=points,x=0,y=0,scale=maxOf(140,clip.style.canvas.scale))))
                        refreshAssemblyView();previewAssemblyClip();toast("Object tracking applied")
                        if (guiding()) {
                            coachPrefs.edit().putBoolean("tracked",true).apply()
                            val tracked = assemblyClips[index]
                            val undoEntry = undo.lastOrNull()
                            coachStep("Complete · Object tracking applied.", "Preview result" to {
                                if (assemblyClips.getOrNull(index) === tracked && assemblySelectedIndex == index) previewCut()
                                else coachStep("Selection changed · Select the tracked clip to preview.")
                            }, "Undo tracking" to {
                                if (undo.lastOrNull() === undoEntry && assemblyClips.getOrNull(index) === tracked) {
                                    history(true)
                                    coachStep("Tracking undone · Original framing restored.", "Replay guide" to { startTrackingGuide() })
                                } else coachStep("The timeline changed. Use timeline Undo to review recent edits.")
                            })
                        }
                    }
                }.start()
            }
        }};dialog.show()
    }

    private fun analyzeFraming(clip: AssemblySelection, index: Int,personOnly:Boolean=false) {
        val picture = clip.style.cutaway.takeIf { it.isNotEmpty() }?.let(Uri::parse) ?: clip.uri
        val isPhoto = clip.style.photo && clip.style.cutaway.isEmpty()
        statusView.text = "Finding the subject…"
        Thread {
            val result = runCatching {
                val faces = com.google.mlkit.vision.face.FaceDetection.getClient(com.google.mlkit.vision.face.FaceDetectorOptions.Builder().build())
                val options = com.google.mlkit.vision.objects.defaults.ObjectDetectorOptions.Builder()
                    .setDetectorMode(com.google.mlkit.vision.objects.defaults.ObjectDetectorOptions.SINGLE_IMAGE_MODE).enableMultipleObjects().build()
                val objects = com.google.mlkit.vision.objects.ObjectDetection.getClient(options)
                val keys = mutableListOf<MotionKey>()
                var followFace: Boolean? = if(personOnly) true else null
                fun inspect(img: com.google.mlkit.vision.common.InputImage, at: Long) {
                    val face = if (followFace == false) emptyList() else com.google.android.gms.tasks.Tasks.await(faces.process(img)).map { it.boundingBox }
                    val boxes = if (face.isNotEmpty() || followFace == true) face else com.google.android.gms.tasks.Tasks.await(objects.process(img)).map { it.boundingBox }
                    val prev = keys.lastOrNull()
                    val box = if (prev == null) boxes.maxByOrNull { it.width().toLong()*it.height() } else boxes.minByOrNull {
                        val dx = it.exactCenterX()/img.width - prev.x
                        val dy = it.exactCenterY()/img.height - prev.y
                        dx*dx+dy*dy
                    }
                    if (box != null) {
                        if (followFace == null) followFace = face.isNotEmpty()
                        keys.add(MotionKey(at,1f,box.exactCenterX()/img.width,box.exactCenterY()/img.height))
                    }
                }
                try {
                    if (isPhoto) inspect(com.google.mlkit.vision.common.InputImage.fromFilePath(this,picture),clip.trimStartMs)
                    else withEditorRetriever { reader ->
                        reader.setDataSource(this,picture)
                        val step = maxOf(750L,(clip.trimEndMs-clip.trimStartMs)/60)
                        var at = clip.trimStartMs
                        while (at < clip.trimEndMs && !isDestroyed && !isFinishing) {
                            val pts = (at - if (clip.style.cutaway.isEmpty()) 0 else clip.style.cutawayOrigin)*1000
                            val bitmap = if (android.os.Build.VERSION.SDK_INT >= 27) reader.getScaledFrameAtTime(pts, MediaMetadataRetriever.OPTION_CLOSEST,480,480)
                                else reader.getFrameAtTime(pts, MediaMetadataRetriever.OPTION_CLOSEST)
                            if (bitmap != null) try { inspect(com.google.mlkit.vision.common.InputImage.fromBitmap(bitmap,0),at) } finally { bitmap.recycle() }
                            at += step
                        }
                    }
                } finally { faces.close(); objects.close() }
                keys
            }
            runOnUiThread {
                if (isDestroyed || isFinishing || assemblyClips.getOrNull(index) != clip || assemblySelectedIndex != index) return@runOnUiThread
                val points = result.getOrNull()
                if (points.isNullOrEmpty()) { statusView.text = if (result.isFailure) "Subject analysis unavailable · use Position and scale" else "No subject found · use Position and scale"; return@runOnUiThread }
                checkpoint()
                assemblyClips[index] = clip.copy(style=clip.style.copy(canvas=clip.style.canvas.copy(subject=points,x=0,y=0,scale=if(personOnly) maxOf(130,clip.style.canvas.scale) else clip.style.canvas.scale)))
                refreshAssemblyView()
                previewAssemblyClip()
                toast("Subject reframed · ${points.size} sampled positions")
            }
        }.start()
    }

    private fun chooseCanvasRatio() {
        val names = OutputFrame.entries.map { it.label }.toTypedArray()
        DevelopUgandaDialogStyler.PageBuilder(this).setTitle("Timeline canvas").setSingleChoiceItems(names, customOutput().frame.ordinal) { dialog, n ->
            dialog.dismiss()
            DevelopUgandaDialogStyler.PageBuilder(this).setTitle("Picture fit").setItems(arrayOf("Fit whole picture", "Fill and crop edges")) { _, fit ->
                outputPrefs().edit().putString("frame", OutputFrame.entries[n].name).putBoolean("fill_frame", fit == 1).apply()
                customOutputSummary.text = customOutput().summary
                if (assemblySelectedIndex in assemblyClips.indices) previewAssemblyClip()
                toast("Canvas saved · ${names[n]}")
            }.show()
        }.show()
    }

    private fun detectSceneCuts(clip: AssemblySelection, i: Int) {
        if (clip.style.photo) return toast("Choose a video for scene detection")
        statusView.text = "Looking for scene changes…"
        Thread {
            val result = runCatching {
                withEditorRetriever { reader ->
                    reader.setDataSource(this, clip.uri)
                    val cuts = mutableListOf<Long>()
                    var previous: IntArray? = null
                    var at = clip.trimStartMs
                    while (at < clip.trimEndMs && !isDestroyed && !isFinishing) {
                        val frame = if (android.os.Build.VERSION.SDK_INT >= 27)
                            reader.getScaledFrameAtTime(at*1000, MediaMetadataRetriever.OPTION_CLOSEST, 32, 18)
                        else reader.getFrameAtTime(at*1000, MediaMetadataRetriever.OPTION_CLOSEST)?.let { full ->
                            android.graphics.Bitmap.createScaledBitmap(full, 32, 18, true).also { if (it !== full) full.recycle() }
                        }
                        if (frame != null) {
                            val pixels = IntArray(frame.width * frame.height)
                            frame.getPixels(pixels, 0, frame.width, 0, 0, frame.width, frame.height)
                            frame.recycle()
                            val hist = IntArray(64)
                            for (rgb in pixels) hist[((rgb ushr 18) and 48) or ((rgb ushr 12) and 12) or ((rgb ushr 6) and 3)]++
                            val prev = previous
                            if (prev != null && at - (cuts.lastOrNull() ?: clip.trimStartMs) >= 500 &&
                                clip.trimEndMs - at >= 250 && hist.indices.sumOf { kotlin.math.abs(hist[it]-prev[it]) } > pixels.size * 1.15) cuts.add(at)
                            previous = hist
                        }
                        at += 250
                    }
                    cuts
                }
            }
            runOnUiThread {
                if (isDestroyed || isFinishing || assemblyClips.getOrNull(i) != clip) return@runOnUiThread
                val cuts = result.getOrNull()
                statusView.text = when { cuts == null -> "Could not read scene frames"; cuts.isEmpty() -> "No distinct scene cuts found"; else -> "${cuts.size} suggested cuts" }
                if (!cuts.isNullOrEmpty()) DevelopUgandaDialogStyler.PageBuilder(this).setTitle("Split at ${cuts.size} scene changes?")
                    .setMessage("Review the clips after splitting. Undo restores the original section.")
                    .setNegativeButton("Cancel", null).setPositiveButton("Split") { _, _ ->
                        checkpoint()
                        val edges = listOf(clip.trimStartMs) + cuts + clip.trimEndMs
                        assemblyClips.removeAt(i)
                        assemblyClips.addAll(i, edges.zipWithNext { a, b -> clip.copy(trimStartMs = a, trimEndMs = b) })
                        assemblySelectedIndex = i
                        refreshAssemblyView()
                        previewAssemblyClip()
                    }.show()
            }
        }.start()
    }

    private fun freezeFrame(clip: AssemblySelection, i: Int) {
        if (clip.style.photo || sourceUri != clip.uri || clip.style.cutaway.isNotEmpty()) return toast("Preview a source video frame first")
        val at = (player?.currentPosition ?: return).coerceIn(clip.trimStartMs, clip.trimEndMs-1)
        val file = File.createTempFile("freeze-", ".jpg", filesDir)
        val ok = runCatching {
            withEditorRetriever { reader ->
                reader.setDataSource(this, clip.uri)
                val frame = requireNotNull(reader.getFrameAtTime(at*1000, MediaMetadataRetriever.OPTION_CLOSEST))
                try { file.outputStream().use { frame.compress(android.graphics.Bitmap.CompressFormat.JPEG, 95, it) } } finally { frame.recycle() }
            }
        }.getOrDefault(false)
        if (!ok) { file.delete(); return toast("Could not extract this frame") }
        checkpoint()
        val items = buildList {
            if (at > clip.trimStartMs) add(clip.copy(trimEndMs = at))
            add(clip.copy(uri = Uri.fromFile(file), displayName = "Freeze frame", durationMs = 2000, trimStartMs = 0, trimEndMs = 2000,
                style = clip.style.copy(photo = true, speed = 1f, keys = if (clip.style.keys.isEmpty()) emptyList() else listOf(motionAt(clip.style.keys, at).copy(ms = 0)))))
            add(clip.copy(trimStartMs = at))
        }
        assemblyClips.removeAt(i)
        assemblyClips.addAll(i, items)
        assemblySelectedIndex = i + if (at > clip.trimStartMs) 1 else 0
        refreshAssemblyView()
        previewAssemblyClip()
    }

    private var timeRenderer: TimelineTimeRender? = null
    private var previewSerial = 0
    private fun exportTimeline(group: IntRange? = null, timeMode: String? = null, rate: Float = 1f, transitionMs:Long=0L,repairLevel:Int?=null) {
        if (timeRenderer != null) return toast("A time edit is already rendering")
        if (assemblyClips.isEmpty()) return toast("Add timeline clips first")
        val project = assemblyClips.toList()
        val clips = group?.let { project.slice(it) } ?: project
        val sound = if (group == null) music else null
        val temp = File.createTempFile("timeline-", ".mp4", if (group == null) cacheDir else filesDir)
        val frame = customOutput().frame
        try {
            val composition = timelineComposition(clips.map { TimelinePart(it.uri, it.trimStartMs, it.trimEndMs, it.style) },
                frame.width, frame.height, sound, customOutput().fillFrame)
            IslandActivityCentre.cancel(transformer)
            transformer?.cancel()
            var taskId=0L
            val engine = Transformer.Builder(this).setVideoMimeType(MimeTypes.VIDEO_H264).addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, result: ExportResult) {
                    transformer = null
                    IslandActivityCentre.update(taskId,"Finishing timeline")
                    if (timeMode != null && group != null) {
                        val renderer = TimelineTimeRender()
                        timeRenderer = renderer
                        val destination = File.createTempFile("retimed-", ".mp4", filesDir)
                        resultStateView.setWorking(null,null,timeMode,"Processing frames and audio")
                        Thread {
                            val processed = runCatching {
                                if(timeMode=="Soften skin tones") renderer.portrait(temp,destination)
                                else if(timeMode in dialogueTools) renderer.dialogue(temp,destination,timeMode,result.durationMs)
                                else if(repairLevel!=null) renderer.repair(temp,destination,timeMode,repairLevel)
                                else if(transitionMs>0) {
                                    val first=clips.first()
                                    val boundary=first.style.editedDuration(first.trimStartMs,first.trimEndMs).toLong()
                                    val hasAudio=withEditorRetriever { it.setDataSource(temp.path); it.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO)=="yes" }
                                    renderer.transition(temp,destination,boundary,result.durationMs,transitionMs,shotTransitions.getValue(timeMode),hasAudio)
                                } else renderer.render(temp,destination,result.durationMs,timeMode == "Reverse",rate) { percent ->
                                    IslandActivityCentre.update(taskId,"Processing timeline  $percent%")
                                    runOnUiThread { if (!isDestroyed) resultStateView.setWorking(percent.toLong(),100L,timeMode,"Processing frames and audio") }
                                }
                                withEditorRetriever { reader ->
                                    reader.setDataSource(destination.path)
                                    requireNotNull(reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)).toLong().also { require(it > 0) }
                                }
                            }
                            temp.delete()
                            runOnUiThread {
                                timeRenderer = null
                                if (isDestroyed || isFinishing || processed.isFailure || assemblyClips != project) {
                                    IslandActivityCentre.end(taskId,"Time edit unavailable")
                                    destination.delete()
                                    if (!isDestroyed && !isFinishing) resultStateView.setFailure("Time edit unavailable", processed.exceptionOrNull()?.message ?: "Timeline changed")
                                } else {
                                    val uri = Uri.fromFile(destination)
                                    val length = processed.getOrThrow()
                                    checkpoint()
                                    persistTimeline(clips,"compound:$uri")
                                    assemblyClips.subList(group.first,group.last+1).clear()
                                    assemblyClips.add(group.first,AssemblySelection(uri,"$timeMode · ${clips.first().displayName}","UNKNOWN",length,0,length,0))
                                    assemblySelectedIndex = group.first
                                    refreshAssemblyView()
                                    previewAssemblyClip()
                                    IslandActivityCentre.end(taskId,"Time edit ready")
                                    resultStateView.setSuccess(if(repairLevel!=null)"Repair ready" else if(transitionMs>0)"Transition ready" else "Time edit ready","Undo restores the source clips")
                                }
                            }
                        }.start()
                        return
                    }
                    if (group != null) {
                        if (assemblyClips != project) {
                            temp.delete()
                            IslandActivityCentre.end(taskId,"Timeline changed")
                            resultStateView.setFailure("Timeline changed", "Select the group again")
                            return
                        }
                        val uri = Uri.fromFile(temp)
                        val length = result.durationMs
                        if (length <= 0) {
                            temp.delete()
                            IslandActivityCentre.end(taskId,"Compound failed")
                            resultStateView.setFailure("Compound failed", "No duration reported")
                            return
                        }
                        checkpoint()
                        persistTimeline(clips, "compound:$uri")
                        assemblyClips.subList(group.first, group.last+1).clear()
                        assemblyClips.add(group.first, AssemblySelection(uri, "Compound · ${clips.size} clips", "UNKNOWN", length, 0, length, 0))
                        assemblySelectedIndex = group.first
                        refreshAssemblyView()
                        previewAssemblyClip()
                        IslandActivityCentre.end(taskId,"Compound ready")
                        resultStateView.setSuccess("Compound ready", "Use Layers to restore its sources")
                        return
                    }
                    try {
                        exportedUri = publishTempVideo(temp, sound == null && clips.all { it.style.muted })
                        IslandActivityCentre.end(taskId,"Timeline saved")
                        resultStateView.setSuccess("Timeline saved", "Open Play saved to review the complete edit")
                    } catch (e: Exception) { IslandActivityCentre.end(taskId,"Save failed"); resultStateView.setFailure("Save failed", e.message ?: "Could not publish video") }
                    finally { temp.delete() }
                }
                override fun onError(composition: Composition, result: ExportResult, exception: ExportException) {
                    transformer = null
                    temp.delete()
                    IslandActivityCentre.end(taskId,"Timeline failed")
                    resultStateView.setFailure("Timeline export failed", exception.message ?: "Check source clips")
                }
            }).build()
            transformer = engine
            resultStateView.setWorking(null, null, "Exporting timeline", "${clips.size} clips · ${frame.width} × ${frame.height}")
            engine.start(composition, temp.absolutePath)
            taskId=IslandActivityCentre.begin("Timeline export",engine=engine)
        } catch (e: Exception) {
            temp.delete()
            resultStateView.setFailure("Timeline export failed", e.message ?: "Source unavailable")
        }
    }

    private fun assembleBrand() {
        if (assemblyClips.size < 2) {
            toast("Add at least two clean clips")
            return
        }
        val firstIdentity = DevelopUgandaFivemods12Identity.forModeText(assemblyClips.first().mode)
        if (firstIdentity == null || assemblyClips.any {
                DevelopUgandaFivemods12Identity.forModeText(it.mode) == null
            }) {
            statusView.text = "ASSEMBLY REFUSED • ONE OR MORE CLIP IDENTITIES ARE UNKNOWN"
            return
        }
        val assemblyId = DevelopUgandaFivemods12Identity.prefixedStem(
            firstIdentity.page,
            "ASSEMBLY_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}",
        )
        val exporter = DevelopUgandaFivemods9DualOutputExporter(
            context = this,
            recordingActive = { false },
            onFinished = {},
        )
        assemblyExporter?.cancel()
        assemblyExporter = exporter
        statusView.text = "ASSEMBLY • VERIFYING CLEAN SOURCES AND REVIEWED CAPTIONS"
        resultStateView.setWorking(
            null,
            null,
            "BRAND EXPORT",
            "frame progress unavailable • CLEAN sources remain untouched",
        )
        exporter.assembleBrand(
            assemblyClips.map { clip ->
                DevelopUgandaFivemods9DualOutputExporter.AssemblyClip(
                    cleanUri = clip.uri,
                    displayName = clip.displayName,
                    mode = clip.mode,
                    trimStartMs = clip.trimStartMs,
                    trimEndMs = clip.trimEndMs,
                )
            },
            assemblyId,
        ) { outcome ->
            assemblyExporter = null
            exportedUri = outcome.brandUri
            statusView.text = outcome.detail
            if (outcome.complete) {
                resultStateView.setSuccess(
                    "BRAND COMPLETE",
                    "the assembled BRAND copy was rendered and verified",
                )
            } else {
                resultStateView.setFailure(
                    "BRAND FAILED",
                    outcome.detail.lowercase(Locale.US),
                )
            }
            toast(if (outcome.complete) "Assembly BRAND saved" else "Assembly failed; clean clips preserved")
        }
    }

    private fun buildPlayer() {
        player =
            ExoPlayer.Builder(this)
                .build()
                .also { exo ->
                    exo.setSeekParameters(androidx.media3.exoplayer.SeekParameters.EXACT)
                    playerView.player = exo

                    exo.addListener(
                        object : Player.Listener {
                            override fun onPlaybackStateChanged(
                                playbackState: Int
                            ) {
                                if (
                                    playbackState ==
                                    Player.STATE_READY
                                ) {
                                    val d = exo.duration

                                    durationMs =
                                        if (
                                            d != C.TIME_UNSET &&
                                            d > 0L
                                        ) {
                                            d
                                        } else {
                                            0L
                                        }

                                    updateTrimLabels()
                                    sourceUri?.let(::refreshFilmstrip)

                                    statusView.text =
                                        "READY • ${formatTime(durationMs)} • tap PLAY or set IN/OUT"
                                }
                            }

                            override fun onRenderedFirstFrame() {
                                firstFrameRendered = true

                                statusView.text =
                                    "VIDEO VISIBLE • READY • ${formatTime(durationMs)} • set IN/OUT"
                            }

                            override fun onPlayerError(
                                error: PlaybackException
                            ) {
                                statusView.text =
                                    "PLAYER ERROR • ${error.errorCodeName} • try FILES or another clip"

                                toast("Could not play this video")
                            }
                        }
                    )
                }
    }

    private fun loadVideo(
        uri: Uri,
        source: String,
        keepExport: Boolean = false,
        style: TimelineStyle = TimelineStyle()
    ) {
        stopCutPreview()

        sourceUri = uri

        if (!keepExport) {
            exportedUri = null
        }

        durationMs = 0L
        firstFrameRendered = false
        startSeek.progress = 0
        endSeek.progress = 1000
        if (::filmstripView.isInitialized) filmstripView.visibility = View.INVISIBLE

        sourceView.text =
            "LOADING • $source • ${displayName(uri)}"

        statusView.text =
            "Opening with Media3…"

        val exo = player ?: return

        exo.stop()
        exo.clearMediaItems()
        val serial = ++previewSerial
        playbackMask?.close()
        playbackMask=if(style.followFile.isBlank())null else runCatching{java.io.RandomAccessFile(style.followFile,"r")}.getOrNull()
        val maskOrigin=playbackMask?.readLong() ?:0L
        val maskEnd=playbackMask?.readLong() ?:0L
        val sample=ByteArray(FollowMask.BYTES)
        var shownSample=Long.MIN_VALUE
        exo.setPlaybackSpeed(style.rateAt(0))
        if (source.startsWith("ASSEMBLY ")) playerView.post(object : Runnable {
            override fun run() {
                if (serial != previewSerial || player !== exo || isDestroyed) return
                val clip = assemblyClips.getOrNull(assemblySelectedIndex) ?: return
                playbackMask?.let { mask ->
                    val ms=exo.currentPosition
                    val index=if(ms in maskOrigin until maskEnd)(ms-maskOrigin)/FollowMask.STEP else -1
                    if(index!=shownSample){
                        shownSample=index
                        val matched=index>=0 && runCatching{mask.seek(16+index*sample.size);mask.readFully(sample);sample.any{it.toInt()!=0}}.getOrDefault(false)
                        statusView.text=if(index<0)"Outside analysed range" else if(matched)"Following · subject mask" else "Searching · effect paused"
                    }
                }
                if (!sequenceSeek.isPressed && clip.uri == uri) {
                    updateFramePosition(clip, exo.currentPosition)
                }
                playerView.postDelayed(this, 150)
            }
        })
        if (style.sound.fadeIn > 0 || style.sound.fadeOut > 0 || style.curve.isNotEmpty() || style.keys.any { it.gain != 1f }) playerView.post(object : Runnable {
            override fun run() {
                if (serial != previewSerial || player !== exo || isDestroyed) return
                exo.volume = if (style.muted) 0f else style.gainAt(exo.currentPosition)
                val speed = style.rateAt(exo.currentPosition)
                if (kotlin.math.abs(exo.playbackParameters.speed-speed) > .01f) exo.setPlaybackSpeed(speed)
                playerView.postDelayed(this,40)
            }
        })
        exo.volume = if (style.muted) 0f else style.gainAt(0)
        val format = customOutput()
        exo.setVideoEffects(if (source.startsWith("ASSEMBLY ")) style.framedEffects(format.frame.width, format.frame.height, format.fillFrame) else style.effects())
        exo.setMediaItem(
            if (style.photo) MediaItem.Builder().setUri(uri).setMimeType(contentResolver.getType(uri) ?: "image/jpeg").setImageDurationMs(assemblyClips.getOrNull(assemblySelectedIndex)?.durationMs ?: 5000).build() else MediaItem.fromUri(uri)
        )
        exo.prepare()
        exo.playWhenReady = false

        sourceView.text =
            "READY • $source • ${displayName(uri)}"

        playerView.showController()

        playerView.postDelayed(
            {
                if (
                    !firstFrameRendered &&
                    sourceUri == uri
                ) {
                    statusView.text =
                        "READY • tap PLAY • if picture stays black use FILES or RECENT"
                }
            },
            1200L
        )
    }

    private fun toggleSourcePlayback() {
        val exo = player

        if (
            sourceUri == null ||
            exo == null
        ) {
            toast("Choose a video first")
            return
        }

        if (exo.isPlaying) {
            exo.pause()
        } else {
            exo.play()
        }

        playerView.showController()
    }

    private fun showRecentDevelopUgandaClips() {
        val collection =
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI

        val names =
            mutableListOf<String>()

        val uris =
            mutableListOf<Uri>()

        try {
            contentResolver.query(
                collection,
                arrayOf(
                    MediaStore.Video.Media._ID,
                    MediaStore.Video.Media.DISPLAY_NAME,
                    MediaStore.Video.Media.DATE_ADDED
                ),
                DevelopUgandaFivemods12Identity.mediaStoreNameWhere(MediaStore.Video.Media.DISPLAY_NAME),
                DevelopUgandaFivemods12Identity.mediaStoreNameArgs(),
                "${MediaStore.Video.Media.DATE_ADDED} DESC"
            )?.use { cursor ->
                val idIndex =
                    cursor.getColumnIndexOrThrow(
                        MediaStore.Video.Media._ID
                    )

                val nameIndex =
                    cursor.getColumnIndexOrThrow(
                        MediaStore.Video.Media.DISPLAY_NAME
                    )

                while (
                    cursor.moveToNext() &&
                    names.size < 12
                ) {
                    names.add(
                        cursor.getString(nameIndex)
                    )

                    uris.add(
                        ContentUris.withAppendedId(
                            collection,
                            cursor.getLong(idIndex)
                        )
                    )
                }
            }
        } catch (_: Exception) {
        }

        if (names.isEmpty()) {
            toast(
                "No accessible develop.uganda clips • use GALLERY"
            )
            return
        }

        DevelopUgandaDialogStyler.PageBuilder(this)
            .setTitle(
                "RECENT develop.uganda VIDEOS"
            )
            .setItems(
                names.toTypedArray()
            ) { _, which ->
                loadVideo(
                    uris[which],
                    "RECENT"
                )
            }
            .setNegativeButton(
                "CANCEL",
                null
            )
            .show()
    }

    private fun loadLatestDevelopUgandaClip() {
        val collection =
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI

        try {
            contentResolver.query(
                collection,
                arrayOf(
                    MediaStore.Video.Media._ID
                ),
                DevelopUgandaFivemods12Identity.mediaStoreNameWhere(MediaStore.Video.Media.DISPLAY_NAME),
                DevelopUgandaFivemods12Identity.mediaStoreNameArgs(),
                "${MediaStore.Video.Media.DATE_ADDED} DESC"
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    loadVideo(
                        ContentUris.withAppendedId(
                            collection,
                            cursor.getLong(0)
                        ),
                        "LAST CLIP"
                    )
                    return
                }
            }

            toast(
                "No accessible develop.uganda clip • use GALLERY"
            )
        } catch (_: Exception) {
            toast(
                "Use GALLERY or FILES to choose the video"
            )
        }
    }

    private fun markIn() {
        val exo = player ?: return

        if (!readyForEdit()) {
            return
        }

        startSeek.progress =
            positionToProgress(
                exo.currentPosition
            )
                .coerceAtMost(
                    endSeek.progress - 1
                )
                .coerceAtLeast(0)

        updateTrimLabels()
    }

    private fun markOut() {
        val exo = player ?: return

        if (!readyForEdit()) {
            return
        }

        endSeek.progress =
            positionToProgress(
                exo.currentPosition
            )
                .coerceAtLeast(
                    startSeek.progress + 1
                )
                .coerceAtMost(1000)

        updateTrimLabels()
    }

    private fun resetCut() {
        stopCutPreview()
        startSeek.progress = 0
        endSeek.progress = 1000
        updateTrimLabels()
        seekPreview(0L)
        statusView.text =
            "CUT RESET • full clip selected"
    }

    private fun previewCut() {
        val exo = player ?: return

        if (!readyForEdit()) {
            return
        }

        if (previewingCut) {
            stopCutPreview()
            exo.pause()
            statusView.text =
                "Cut preview stopped"
            return
        }

        val startMs = currentStartMs()
        val endMs = currentEndMs()

        if (endMs <= startMs) {
            toast("Choose a valid cut")
            return
        }

        previewingCut = true
        previewCutButton.text =
            "STOP PREVIEW"

        exo.seekTo(startMs)
        exo.play()

        statusView.text =
            "PREVIEW CUT • ${formatTime(startMs)} → ${formatTime(endMs)}"

        val guard =
            object : Runnable {
                override fun run() {
                    if (!previewingCut) {
                        return
                    }

                    if (
                        !exo.isPlaying ||
                        exo.currentPosition >= endMs
                    ) {
                        exo.pause()
                        exo.seekTo(startMs)
                        stopCutPreview()

                        statusView.text =
                            "CUT PREVIEW FINISHED • ready to save"
                        return
                    }

                    playerView.postDelayed(
                        this,
                        60L
                    )
                }
            }

        playerView.postDelayed(
            guard,
            60L
        )
    }

    private fun stopCutPreview() {
        previewingCut = false

        if (::previewCutButton.isInitialized) {
            previewCutButton.text =
                "PREVIEW CUT"
        }
    }

    private fun seekPreview(
        positionMs: Long
    ) {
        val exo = player ?: return

        if (durationMs <= 0L) {
            return
        }

        exo.seekTo(
            positionMs.coerceIn(
                0L,
                durationMs
            )
        )
    }

    private fun exportWithMedia3(
        includeAudio: Boolean
    ) {
        val input =
            sourceUri ?: run {
                toast("Choose a video first")
                return
            }

        if (!readyForEdit()) {
            return
        }

        val startMs = currentStartMs()
        val endMs = currentEndMs()

        if (endMs <= startMs) {
            toast("Choose a longer cut")
            return
        }

        IslandActivityCentre.cancel(transformer)
        transformer?.cancel()

        val exportDir =
            File(
                cacheDir,
                "v220_media3_exports"
            ).apply {
                mkdirs()
            }

        val temp =
            File(
                exportDir,
                "export_${System.currentTimeMillis()}.mp4"
            )

        if (temp.exists()) {
            temp.delete()
        }

        val clipped =
            MediaItem.Builder()
                .setUri(input)
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(startMs)
                        .setEndPositionMs(endMs)
                        .build()
                )
                .build()

        val edited =
            EditedMediaItem.Builder(clipped)
                .setRemoveAudio(!includeAudio)
                .build()

        statusView.text =
            if (includeAudio) {
                "MEDIA3 EXPORT • cutting video…"
            } else {
                "MEDIA3 EXPORT • cutting + removing audio…"
            }

        var job=0L
        val listener =
            object : Transformer.Listener {
                override fun onCompleted(
                    composition: Composition,
                    result: ExportResult
                ) {
                    transformer = null
                    IslandActivityCentre.update(job,"Saving edit")

                    Thread {
                        try {
                            val uri =
                                publishTempVideo(
                                    temp,
                                    muted = !includeAudio
                                )

                            temp.delete()
                            exportedUri = uri
                            IslandActivityCentre.end(job,"Edit saved")

                            runOnUiThread {
                                statusView.text =
                                    "SAVED • Media3 MP4 • PLAY SAVED / LOAD SAVED / SHARE"

                                toast(
                                    "Edited video saved"
                                )
                            }
                        } catch (e: Exception) {
                            IslandActivityCentre.end(job,"Save failed")
                            runOnUiThread {
                                statusView.text =
                                    "PUBLISH FAILED • ${e.message ?: "unknown error"}"

                                toast(
                                    "Could not publish edited video"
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
                    transformer = null
                    IslandActivityCentre.end(job,"Edit failed")
                    temp.delete()

                    statusView.text =
                        "MEDIA3 EXPORT FAILED • ${exception.errorCodeName}"

                    toast("Edit failed")
                }
            }

        transformer =
            Transformer.Builder(this)
                .addListener(listener)
                .build()
                .also {
                    it.start(
                        edited,
                        temp.absolutePath
                    )
                    job=IslandActivityCentre.begin("Exporting edit",engine=it)
                }
    }


    private fun showCustomOutput() {
        val selected = customOutput()
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(10), dp(16), dp(10))
        }
        fun picker(title: String, options: List<String>, selection: Int): android.widget.Spinner {
            form.addView(label(title, 12f, DevelopUgandaFivemods8Theme.content, true).apply {
                setPadding(0, dp(8), 0, dp(4))
            })
            return android.widget.Spinner(this).apply {
                contentDescription = title
                minimumHeight = dp(48)
                adapter = android.widget.ArrayAdapter(
                    this@DevelopUgandaEditorActivity, android.R.layout.simple_spinner_dropdown_item, options,
                )
                setSelection(selection.coerceAtLeast(0))
                form.addView(this, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)))
            }
        }
        fun field(title: String, current: String): android.widget.EditText =
            android.widget.EditText(this).apply {
                hint = title
                contentDescription = title
                setSingleLine()
                setTextColor(DevelopUgandaFivemods8Theme.content)
                setHintTextColor(DevelopUgandaFivemods8Theme.contentDim)
                filters = arrayOf(android.text.InputFilter.LengthFilter(48))
                setText(current)
                form.addView(this, LinearLayout.LayoutParams(-1, -2))
            }
        fun option(title: String, active: Boolean): android.widget.CheckBox =
            android.widget.CheckBox(this).apply {
                text = title
                setTextColor(DevelopUgandaFivemods8Theme.content)
                isChecked = active
                minimumHeight = dp(48)
                form.addView(this, LinearLayout.LayoutParams(-1, -2))
            }
        val frame = picker("Frame size", OutputFrame.entries.map { it.label }, selected.frame.ordinal)
        val video = picker("Video bitrate target", videoRates.map { "$it Mbps" }, videoRates.indexOf(selected.videoMbps))
        val audio = picker("Audio bitrate target", audioRates.map { "$it kbps" }, audioRates.indexOf(selected.audioKbps))
        val framing = picker("Picture fit", listOf("Fit whole picture", "Fill frame (crop edges)"), if (selected.fillFrame) 1 else 0)
        val includeAudio = option("Keep original audio", selected.includeAudio)
        audio.requires953("Enable Include audio to change this option.").isEnabled = includeAudio.isChecked
        includeAudio.setOnCheckedChangeListener { _, checked -> audio.requires953("Enable Include audio to change this option.").isEnabled = checked }
        val title = field("On-screen title (optional)", selected.title)
        val credit = field("On-screen credit (optional)", selected.credit)
        val date = option("Show export date on video", selected.showExportDate)
        val fileName = field("Filename prefix (optional)", selected.fileName)
        form.addView(label("Leave title and credit blank to omit them. Export saves a separate MP4 in Gallery.", 12f,
            DevelopUgandaFivemods8Theme.contentDim, false).apply { setPadding(0, dp(12), 0, 0) })
        val scroll = android.widget.ScrollView(this).apply { addView(form) }
        val dialog = DevelopUgandaDialogStyler.PageBuilder(this)
            .setTitle("Custom video output")
            .setView(scroll)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save options") { _, _ ->
                outputPrefs().edit()
                    .putString("frame", OutputFrame.entries[frame.selectedItemPosition].name)
                    .putInt("video_mbps", videoRates[video.selectedItemPosition])
                    .putInt("audio_kbps", audioRates[audio.selectedItemPosition])
                    .putBoolean("include_audio", includeAudio.isChecked)
                    .putBoolean("fill_frame", framing.selectedItemPosition == 1)
                    .putString("overlay_title", title.text.toString().trim())
                    .putString("overlay_credit", credit.text.toString().trim())
                    .putBoolean("show_export_date", date.isChecked)
                    .putString("file_name", fileName.text.toString().trim()
                        .replace(Regex("[^\\p{L}\\p{N}_-]+"), "_").trim('_', '-'))
                    .apply()
                customOutputSummary.text = customOutput().summary
            }
            .create()
        DevelopUgandaDialogStyler.show(dialog)
    }

    private fun exportSocialMaster(
        platform: String,
        bitrate: Int,
        custom: CustomOutput? = null,
    ) {
        if (custom != null && transformer != null) {
            toast("Wait for the current export to finish")
            return
        }
        val input =
            sourceUri ?: run {
                toast(
                    "Choose a video first"
                )
                return
            }

        if (
            !readyForEdit()
        ) {
            return
        }

        val startMs =
            currentStartMs()

        val endMs =
            currentEndMs()

        if (
            endMs <=
                startMs
        ) {
            toast(
                "Choose a longer cut"
            )
            return
        }

        IslandActivityCentre.cancel(transformer)
        transformer?.cancel()

        val exportDir =
            File(
                cacheDir,
                "v221_social_exports"
            ).apply {
                mkdirs()
            }

        val temp =
            File(
                exportDir,
                "social_${platform.lowercase(Locale.US)}_${System.currentTimeMillis()}.mp4"
            )

        if (
            temp.exists()
        ) {
            temp.delete()
        }

        val clipped =
            MediaItem.Builder()
                .setUri(
                    input
                )
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(
                            startMs
                        )
                        .setEndPositionMs(
                            endMs
                        )
                        .build()
                )
                .build()

        val overlayLines = if (custom == null) emptyList() else buildList {
            custom.title.takeIf { it.isNotBlank() }?.let(::add)
            custom.credit.takeIf { it.isNotBlank() }?.let(::add)
            if (custom.showExportDate) {
                add("Exported ${SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())}")
            }
        }
        val textOverlay = overlayLines.takeIf { it.isNotEmpty() }?.let { lines ->
            val paint = android.graphics.Paint().apply { textSize = 26f }
            val width = lines.maxOf { paint.measureText(it) }.coerceAtLeast(1f)
            val fontSize = (26f * ((custom?.frame?.width ?: 1080) * 0.86f / width).coerceAtMost(1f)).toInt().coerceAtLeast(1)
            val text = android.text.SpannableString(lines.joinToString("\n")).apply {
                setSpan(android.text.style.ForegroundColorSpan(Color.WHITE), 0, length, 0)
                setSpan(android.text.style.BackgroundColorSpan(Color.BLACK), 0, length, 0)
                setSpan(android.text.style.AbsoluteSizeSpan(fontSize), 0, length, 0)
            }
            OverlayEffect(listOf(TextOverlay.createStaticTextOverlay(
                text,
                StaticOverlaySettings.Builder()
                    .setBackgroundFrameAnchor(-0.90f, -0.83f)
                    .setOverlayFrameAnchor(-1f, -1f)
                    .build(),
            )))
        }
        val socialEffects =
            Effects(
                emptyList(),
                buildList {
                    add(Presentation.createForWidthAndHeight(
                        custom?.frame?.width ?: 1080,
                        custom?.frame?.height ?: 1920,
                        if (custom?.fillFrame == true) Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
                        else Presentation.LAYOUT_SCALE_TO_FIT
                    ))
                    // Force encoding even when the input dimensions and codec already match.
                    add(Brightness(0.0001f))
                    if (textOverlay != null) add(textOverlay)
                },
            )

        val edited =
            EditedMediaItem.Builder(
                clipped
            )
                .apply { if (custom == null) setFrameRate(30) }
                .setRemoveAudio(custom?.includeAudio == false)
                .setEffects(
                    socialEffects
                )
                .build()

        val sequence = if (custom?.includeAudio == false) {
            EditedMediaItemSequence.withVideoFrom(listOf(edited))
        } else {
            EditedMediaItemSequence.withAudioAndVideoFrom(listOf(edited))
        }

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
                    bitrate
                )
                .setiFrameIntervalSeconds(
                    2f
                )
                .build()

        val audioSettings =
            AudioEncoderSettings.Builder()
                .setBitrate(
                    custom?.audioKbps?.times(1_000) ?: 256_000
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

        statusView.text = if (custom != null) {
            "EXPORTING • ${custom.summary}"
        } else {
            "$platform MASTER • FORCED RE-ENCODE • 1080×1920 H.264/AAC • ${bitrate / 1_000_000} Mbps target"
        }

        var taskId=0L
        val listener =
            object :
                Transformer.Listener {

                override fun onCompleted(
                    completedComposition: Composition,
                    result: ExportResult
                ) {
                    transformer =
                        null

                    IslandActivityCentre.update(taskId,"Checking social master")
                    Thread {
                        try {
                            val verification =
                                verifySocialEncode(
                                    temp =
                                        temp,
                                    requestedBitrate =
                                        bitrate,
                                    custom = custom,
                                )

                            val uri =
                                publishSocialMaster(
                                    temp =
                                        temp,
                                    platform =
                                        platform,
                                    fileName = custom?.fileName.orEmpty(),
                                )

                            temp.delete()

                            IslandActivityCentre.end(taskId,"Social master saved")
                            socialMasterUri =
                                uri

                            socialMasterLabel =
                                platform

                            runOnUiThread {
                                statusView.text =
                                    "$platform MASTER SAVED • FORCED RE-ENCODE VERIFIED • $verification • original preserved"

                                toast(
                                    "$platform social master saved"
                                )
                            }
                        } catch (
                            e: Exception
                        ) {
                            temp.delete()
                            IslandActivityCentre.end(taskId,"Social save failed")
                            runOnUiThread {
                                statusView.text =
                                    "$platform PUBLISH FAILED • ${e.message ?: "unknown error"}"

                                toast(
                                    "Could not publish social master"
                                )
                            }
                        }
                    }.start()
                }

                override fun onError(
                    failedComposition: Composition,
                    result: ExportResult,
                    exception: ExportException
                ) {
                    transformer =
                        null

                    temp.delete()
                    IslandActivityCentre.end(taskId,"Social export failed")

                    statusView.text =
                        "$platform MASTER FAILED • ${exception.errorCodeName}"

                    toast(
                        "Social master export failed"
                    )
                }
            }

        transformer =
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
                    taskId=IslandActivityCentre.begin("Social export",engine=it)
                }
    }


    private fun verifySocialEncode(
        temp: File,
        requestedBitrate: Int,
        custom: CustomOutput? = null,
    ): String {
        if (
            !temp.exists() ||
            temp.length() <=
                0L
        ) {
            error(
                "Social master output is empty"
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

            val expectedWidth = custom?.frame?.width ?: 1080
            val expectedHeight = custom?.frame?.height ?: 1920
            // The encoder may store a rotated track. Verify its displayed dimensions.
            val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            val displayWidth = if (rotation % 180 == 0) width else height
            val displayHeight = if (rotation % 180 == 0) height else width
            require(displayWidth == expectedWidth && displayHeight == expectedHeight) {
                "Output is ${displayWidth}×${displayHeight}, expected ${expectedWidth}×${expectedHeight}"
            }
            if (custom != null) {
                val hasAudio = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) == "yes"
                require(custom.includeAudio || !hasAudio) { "Export unexpectedly contains an audio track." }
                val rate = if (totalBitrate > 0) {
                    String.format(Locale.US, "%.1f Mbps measured", totalBitrate / 1_000_000.0)
                } else {
                    "bitrate unavailable"
                }
                return "${displayWidth}×${displayHeight} • $rate"
            }

            val maxAllowed =
                (
                    requestedBitrate.toLong() *
                        135L
                    ) /
                    100L

            if (
                totalBitrate >
                    maxAllowed
            ) {
                error(
                    "Social master remained too close to original bitrate (${totalBitrate / 1_000_000L} Mbps). Forced re-encode verification failed."
                )
            }

            if (
                totalBitrate <
                    4_000_000L
            ) {
                error(
                    "Social master bitrate is unexpectedly low (${totalBitrate / 1_000_000L} Mbps)"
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

    private fun publishSocialMaster(
        temp: File,
        platform: String,
        fileName: String = "",
    ): Uri {
        if (
            !temp.exists() ||
            temp.length() <=
                0L
        ) {
            error(
                "Social master output is empty"
            )
        }

        val stamp =
            SimpleDateFormat(
                "yyyyMMdd_HHmmss",
                Locale.US
            ).format(
                Date()
            )

        val prefix = fileName.ifBlank { "DEVELOP_UGANDA_V221_FIX1_${platform}_MASTER" }
        val name = "${prefix}_$stamp.mp4"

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
                        "Movies/develop.uganda/Social"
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
                "Could not create social master in Gallery"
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
                "Could not open social master output stream"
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

    private fun shareSocialMaster() {
        val uri =
            socialMasterUri ?: run {
                toast(
                    "Create a TikTok or Reels master first"
                )
                return
            }

        startActivity(
            Intent.createChooser(
                Intent(
                    Intent.ACTION_SEND
                ).apply {
                    type =
                        "video/mp4"

                    putExtra(
                        Intent.EXTRA_STREAM,
                        uri
                    )

                    putExtra(
                        Intent.EXTRA_TEXT,
                        "develop.uganda ${socialMasterLabel} master"
                    )

                    addFlags(
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                },
                "Share ${socialMasterLabel} master"
            )
        )
    }

    private fun publishTempVideo(
        temp: File,
        muted: Boolean
    ): Uri {
        if (
            !temp.exists() ||
            temp.length() <= 0L
        ) {
            error(
                "Transformer output is empty"
            )
        }

        val stamp =
            SimpleDateFormat(
                "yyyyMMdd_HHmmss",
                Locale.US
            ).format(Date())

        val name =
            "DEVELOP_UGANDA_EDIT_V220_" +
                (if (muted) "MUTED_" else "") +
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
                        "Movies/develop.uganda/Edited"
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
                "Could not create Gallery output"
            )

        try {
            contentResolver.openOutputStream(
                uri,
                "w"
            )?.use { output ->
                FileInputStream(temp).use { input ->
                    input.copyTo(
                        output,
                        1024 * 1024
                    )
                }
            } ?: error(
                "Could not open Gallery output stream"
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
        } catch (e: Exception) {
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

    private fun playSaved() {
        val uri =
            exportedUri ?: run {
                toast("Save a cut first")
                return
            }

        loadVideo(
            uri,
            "SAVED EDIT",
            keepExport = true
        )

        player?.play()
    }

    private fun shareBestAvailable() {
        val uri =
            exportedUri ?: sourceUri ?: run {
                toast(
                    "Choose or save a video first"
                )
                return
            }

        startActivity(
            Intent.createChooser(
                Intent(Intent.ACTION_SEND).apply {
                    type = "video/mp4"

                    putExtra(
                        Intent.EXTRA_STREAM,
                        uri
                    )

                    addFlags(
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                },
                "Share develop.uganda video"
            )
        )
    }

    private fun readyForEdit(): Boolean {
        if (sourceUri == null) {
            toast("Choose a video first")
            return false
        }

        if (durationMs <= 0L) {
            toast(
                "Wait for video to finish loading"
            )
            return false
        }

        return true
    }

    private fun currentStartMs(): Long =
        durationMs *
            startSeek.progress /
            1000L

    private fun currentEndMs(): Long =
        durationMs *
            endSeek.progress /
            1000L

    private fun positionToProgress(
        positionMs: Long
    ): Int {
        if (durationMs <= 0L) {
            return 0
        }

        return (
            positionMs *
                1000L /
                durationMs
            )
            .toInt()
            .coerceIn(0, 1000)
    }

    private fun updateTrimLabels() {
        startLabel.text =
            "IN ${formatTime(currentStartMs())}"

        endLabel.text =
            "OUT ${formatTime(currentEndMs())}"

        if (::filmstripView.isInitialized) {
            filmstripView.setCut(currentStartMs(), currentEndMs())
        }
    }

    private fun updateFilmstripVisibility() {
        if (!::filmstripView.isInitialized || !::startSeek.isInitialized || !::endSeek.isInitialized) return
        val enabled = DevelopUgandaParts9And10Settings.enabled(
            this,
            filmstripMode,
            DevelopUgandaParts9And10Settings.FILMSTRIP,
            true,
        )
        filmstripToggle.visibility = if (editorPage == 1) View.VISIBLE else View.GONE
        filmstripView.visibility = if (enabled && editorPage == 1) View.VISIBLE else View.GONE
        startSeek.visibility = if (enabled || editorPage != 1) View.GONE else View.VISIBLE
        endSeek.visibility = if (enabled || editorPage != 1) View.GONE else View.VISIBLE
        if (::filmstripToggle.isInitialized) {
            filmstripToggle.text = if (enabled) {
                "FILMSTRIP • ON • TAP TO DISABLE"
            } else {
                "FILMSTRIP • OFF • TAP TO ENABLE"
            }
            filmstripToggle.setTextColor(
                if (enabled) DevelopUgandaFivemods8Theme.content
                else DevelopUgandaFivemods8Theme.contentDim,
            )
        }
    }

    private fun refreshFilmstrip(uri: Uri) {
        if (!::filmstripView.isInitialized || durationMs <= 0L) return
        val name = displayName(uri)
        filmstripMode = DevelopUgandaV274MediaVaultStore.modeForMedia(this, uri.toString(), name)
            ?: DevelopUgandaFivemods12Identity.forModeText(name)?.page
            ?: DevelopUgandaCameraPage.MAIN
        updateFilmstripVisibility()
        val marks = DevelopUgandaTakeMarks.forClip(this, name.substringBeforeLast('.'))
            .map { it.elapsedMs }
        val confirmed = DevelopUgandaTranscriptArchive.confirmedForMedia(this, uri, name)
        filmstripView.bind(
            uri = uri,
            displayName = name,
            durationMs = durationMs,
            inMs = currentStartMs(),
            outMs = currentEndMs(),
            marks = marks,
            cues = confirmed?.cues.orEmpty(),
        )
    }

    private fun displayName(
        uri: Uri
    ): String =
        try {
            contentResolver.query(
                uri,
                arrayOf(
                    MediaStore.MediaColumns.DISPLAY_NAME
                ),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    cursor.getString(0)
                } else {
                    null
                }
            } ?: (
                uri.lastPathSegment
                    ?: "video"
                )
        } catch (_: Exception) {
            uri.lastPathSegment
                ?: "video"
        }

    private fun seekListener(
        change: (Int) -> Unit
    ): SeekBar.OnSeekBarChangeListener =
        object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(
                seekBar: SeekBar?,
                progress: Int,
                fromUser: Boolean
            ) {
                if (fromUser) {
                    stopCutPreview()
                    change(progress)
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

    private fun action(
        value: String,
        accent: Int,
        click: () -> Unit
    ): Button =
        Button(this).apply {
            text = value
            textSize = 9f
            isAllCaps = false
            setTextColor(DevelopUgandaFivemods8Theme.content)

            background =
                GradientDrawable().apply {
                    shape =
                        GradientDrawable.RECTANGLE

                    cornerRadius =
                        dp(15).toFloat()

                    setColor(
                        DevelopUgandaFivemods8Theme.surfaceRaised
                    )

                    setStroke(
                        dp(1),
                        accent
                    )
                }

            Finish09.action(this)
            setOnClickListener { view ->
                if(Glass93.on(context))Glass93.feedback(view)
                DevelopUgandaV28012SafeActions.run(view.context, "EDITOR BUTTON") { click.invoke() }
            }
        }

    private fun label(
        value: String,
        sp: Float,
        color: Int,
        bold: Boolean
    ): TextView =
        TextView(this).apply {
            text = value
            textSize = sp
            Finish09.type(this)
            setTextColor(color)

            typeface =
                Typeface.create(
                    Typeface.DEFAULT,
                    if (bold) {
                        Typeface.BOLD
                    } else {
                        Typeface.NORMAL
                    }
                )
        }

    private fun weight():
        LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(
            0,
            ViewGroup.LayoutParams.MATCH_PARENT,
            1f
        ).apply {
            marginStart = dp(3)
            marginEnd = dp(3)
        }

    private fun formatTime(
        ms: Long
    ): String {
        val total =
            (ms / 1000L)
                .coerceAtLeast(0L)

        val hours =
            total / 3600L

        val minutes =
            (total % 3600L) / 60L

        val seconds =
            total % 60L

        return if (hours > 0L) {
            String.format(
                Locale.US,
                "%02d:%02d:%02d",
                hours,
                minutes,
                seconds
            )
        } else {
            String.format(
                Locale.US,
                "%02d:%02d",
                minutes,
                seconds
            )
        }
    }

    private fun dp(
        value: Int
    ): Int =
        (
            value *
                resources.displayMetrics.density
            )
            .roundToInt()

    private fun toast(
        value: String
    ) {
        Toast.makeText(
            this,
            value,
            Toast.LENGTH_SHORT
        ).show()
    }
}
