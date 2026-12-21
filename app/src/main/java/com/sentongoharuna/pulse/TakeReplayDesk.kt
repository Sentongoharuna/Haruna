package com.sentongoharuna.pulse

import android.app.Dialog
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.content.Intent
import androidx.core.content.FileProvider
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.Window
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import com.sentongoharuna.pulse.DevelopUgandaBrandMetadataStore.Tag
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.roundToInt

internal class TakeReplayDesk(
    private val camera: DevelopUgandaCameraActivity,
    private val uri: Uri,
    private val export: (TakeReplayData, (Uri?, String) -> Unit) -> Unit
) {
    private data class Frame(
        val us: Long,
        val image: Bitmap,
        val subjects: List<DevelopUgandaTypedDetector.Subject>,
        val status: String
    )

    private val worker = Executors.newSingleThreadExecutor()
    private val context = camera.applicationContext
    private val dialog = Dialog(camera)
    private val panel = stack()
    private val panes = stack()
    private val video = stack()
    private val info = stack()
    private val gap = View(camera)
    private val time = label()
    private val readout = label()
    private val subjects = stack()
    private val markers = LinearLayout(camera)
    private val seek = SeekBar(camera).apply { contentDescription = "Replay position" }
    private val picture = ReplayPicture()
    private val send = action("Export corrected copy", ::exportCopy).apply { isEnabled = false }
    private val update = Runnable { loadFrame(seek.progress.toLong() * 1000) }
    private val resize = View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> placePanes() }
    private var observation: DevelopUgandaResponsiveDeviceLayout.Observation? = null
    private var state: DevelopUgandaResponsiveDeviceLayout.WindowState? = null
    private var reader: MediaMetadataRetriever? = null
    private var detector: DevelopUgandaTypedDetector? = null
    @Volatile private var generation = 0
    @Volatile private var closed = false
    private var frame: Frame? = null
    private var data: TakeReplayData? = null
    private var exporting = false
    private var saving = false
    private var geometry = emptyList<Int>()

    fun show() {
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        panel.setPadding(dp(12), dp(8), dp(12), dp(8))
        panel.setBackgroundColor(Color.rgb(13, 20, 30))
        val bar = LinearLayout(camera).apply { gravity = Gravity.CENTER_VERTICAL }
        bar.addView(label("Take Replay", 21f), LinearLayout.LayoutParams(0, -2, 1f))
        bar.addView(action("Done", ::close))
        video.addView(picture, LinearLayout.LayoutParams(-1, 0, 1f))
        video.addView(time)
        video.addView(seek)
        info.addView(readout)
        info.addView(HorizontalScrollView(camera).apply { isFillViewport = true; addView(markers) })
        info.addView(subjects)
        info.addView(send)
        panel.addView(bar)
        panes.addView(video)
        panes.addView(gap)
        panes.addView(ScrollView(camera).apply { addView(info) })
        panel.addView(panes, LinearLayout.LayoutParams(-1, 0, 1f))
        dialog.setContentView(panel)
        dialog.setOnDismissListener { dispose() }
        dialog.show()
        dialog.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        panel.addOnLayoutChangeListener(resize)
        observation = DevelopUgandaResponsiveDeviceLayout.observe(camera) { window ->
            state = window
            val wide = window.widthDp >= 600 && window.heightDp >= 400 &&
                window.foldAxis != DevelopUgandaResponsiveDeviceLayout.FoldAxis.HORIZONTAL
            dialog.window?.apply {
                setGravity(if (wide) Gravity.CENTER else Gravity.BOTTOM)
                setLayout(-1, dialogHeight(window, wide))
            }
            panel.post(::placePanes)
        }
        time.text = "Opening recording…"
        seek.isEnabled = false
        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar, position: Int, fromUser: Boolean) {
                generation++
                clearPicture()
                time.text = "${stamp(position.toLong())} · Finding frame…"
                picture.removeCallbacks(update)
                picture.postDelayed(update, 75L)
            }
            override fun onStartTrackingTouch(bar: SeekBar) = Unit
            override fun onStopTrackingTouch(bar: SeekBar) = Unit
        })
        worker.execute {
            val opened = runCatching {
                val retriever = MediaMetadataRetriever().also { reader = it }
                retriever.setDataSource(context, uri)
                val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                require(duration > 0L)
                duration to TakeReplayArchive.read(context, uri)
            }
            camera.runOnUiThread {
                if (closed) return@runOnUiThread
                val (duration, saved) = opened.getOrNull() ?: run {
                    time.text = "This recording could not be opened."
                    return@runOnUiThread
                }
                data = saved
                seek.max = (duration - 1L).coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
                seek.isEnabled = true
                val decisions = saved?.decisions().orEmpty()
                val observed=RecognitionEventArchive.read(context,uri)
                if(observed.isNotEmpty()){
                    markers.addView(action("Tool 06 speech · separate from visual events"){
                        reviewTranscript()
                    })
                    markers.addView(action("Review stock session / delivery note"){
                        StockSession64.open(camera,uri,observed)
                    })
                    markers.addView(action("Tool 06 events · ${observed.size}"){
                        val rows=observed.map{ "${stamp(it.atMs)}  ${it.description}" }.toTypedArray()
                        AlertDialog.Builder(camera).setTitle("Observed scene events").setItems(rows){_,i->
                            val event=observed[i]
                            seek.progress=event.atMs.coerceIn(0L,seek.max.toLong()).toInt()
                            val prior=Tool06Review64.decision(context,uri,i)
                            val note=EditText(camera).apply{hint="Operator correction or context";setText(prior.second)}
                            AlertDialog.Builder(camera).setTitle("${stamp(event.atMs)} · ${event.kind} · ${prior.first}")
                                .setMessage("${event.description}\nAI observation; review the footage before confirming an action.")
                                .setView(note)
                                .setPositiveButton("Confirm"){_,_->Tool06Review64.decide(context,uri,i,"CONFIRMED",note.text.toString())}
                                .setNeutralButton("Reject"){_,_->Tool06Review64.decide(context,uri,i,"REJECTED",note.text.toString())}
                                .setNegativeButton("Leave unreviewed",null).show()
                        }.setNegativeButton("Close",null).show()
                    })
                    markers.addView(action("Share Tool 06 CSV"){
                        runCatching {
                            val file=RecognitionEventArchive.csv(context,uri)
                            val link=FileProvider.getUriForFile(camera,camera.packageName+".camera.report",file)
                            camera.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND)
                                .setType("text/csv").putExtra(Intent.EXTRA_STREAM,link)
                                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),"Share observed events"))
                        }.onFailure { AlertDialog.Builder(camera).setMessage(it.message ?: "CSV unavailable")
                            .setPositiveButton("OK",null).show() }
                    })
                }
                if (decisions.isNotEmpty()) {
                    markers.addView(action("Camera decisions · ${decisions.size}") {
                        val rows = decisions.map { "${stamp(it.ms)}  ${it.label}" }.toTypedArray()
                        AlertDialog.Builder(camera).setTitle("Camera decisions").setItems(rows) { _,i ->
                            seek.progress = decisions[i].ms.coerceIn(0L,seek.max.toLong()).toInt()
                        }.setNegativeButton("Close",null).show()
                    }.apply { tag = "replay_camera_decisions" })
                }
                saved?.markers.orEmpty().forEachIndexed { i, mark ->
                    markers.addView(action("Answer ${i + 1} · ${stamp(mark.elapsedMs)}") {
                        seek.progress = mark.elapsedMs.coerceIn(0L, seek.max.toLong()).toInt()
                    })
                }
                send.isEnabled = !saved?.edits.isNullOrEmpty()
                loadFrame(0L)
            }
        }
    }

    private fun reviewTranscript(){
        fun edit(text:String){
            val input=EditText(camera).apply{setText(text);minLines=5;gravity=Gravity.TOP}
            AlertDialog.Builder(camera).setTitle("Speech transcript · operator editable")
                .setMessage("Speech is separate from camera observations. Check the words against the recording.")
                .setView(input).setPositiveButton("Save correction"){_,_->
                    Tool06Review64.transcript(context,uri,input.text.toString(),Tool06Review64.words(context,uri))
                }.setNeutralButton("Word times"){_,_->
                    val words=Tool06Review64.words(context,uri)
                    if(words.isEmpty())return@setNeutralButton
                    AlertDialog.Builder(camera).setTitle("Speech time points")
                        .setItems(words.take(300).map{(ms,word)->"${stamp(ms)}  $word"}.toTypedArray()){_,i->
                            seek.progress=words[i].first.coerceIn(0L,seek.max.toLong()).toInt()
                        }.setNegativeButton("Close",null).show()
                }.setNegativeButton("Close",null).show()
        }
        val prior=Tool06Review64.transcript(context,uri)
        if(prior.isNotBlank()){edit(prior);return}
        val pending=AlertDialog.Builder(camera).setMessage("Transcribing saved audio on this device…")
            .setNegativeButton("Cancel",null).show()
        DevelopUgandaTranscriptEngine.transcribe(context,uri){result->camera.runOnUiThread{
            if(closed || !pending.isShowing)return@runOnUiThread
            pending.dismiss()
            if(result.status!="READY" && result.transcript.isBlank()){
                AlertDialog.Builder(camera).setMessage(result.detail).setPositiveButton("OK",null).show()
            }else{
                Tool06Review64.transcript(context,uri,result.transcript,result.wordTimes)
                edit(result.transcript)
            }
        }}
    }

    private fun dialogHeight(window: DevelopUgandaResponsiveDeviceLayout.WindowState, wide: Boolean): Int {
        if (wide) return dp((window.heightDp - 56).coerceAtLeast(180))
        val fold = window.foldBounds
        val available = if (window.foldAxis == DevelopUgandaResponsiveDeviceLayout.FoldAxis.HORIZONTAL && fold != null) {
            (window.bounds.height() - fold.bottom - dp(28)).coerceAtLeast(dp(1))
        } else dp((window.heightDp - 44).coerceAtLeast(180))
        return minOf(available, dp(760))
    }

    private fun placePanes() {
        val window = state ?: return
        if (panes.width <= 0) return
        val wide = window.widthDp >= 600 && window.heightDp >= 400 &&
            window.foldAxis != DevelopUgandaResponsiveDeviceLayout.FoldAxis.HORIZONTAL
        val fold = window.foldBounds?.takeIf { wide && window.foldAxis == DevelopUgandaResponsiveDeviceLayout.FoldAxis.VERTICAL }
        val origin = IntArray(2).also(panes::getLocationOnScreen)
        val gapWidth = (if (fold == null) dp(12) else maxOf(dp(12), fold.width() + dp(12))).coerceAtMost(panes.width)
        val leftWidth = if (fold == null) (panes.width - gapWidth) / 2
            else (window.bounds.left + fold.left - origin[0] - dp(6)).coerceIn(0, panes.width - gapWidth)
        val sizes = listOf(if (wide) 1 else 0, leftWidth, gapWidth)
        if (geometry == sizes) return
        geometry = sizes
        panes.orientation = if (wide) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
        video.layoutParams = if (wide) LinearLayout.LayoutParams(leftWidth, -1) else LinearLayout.LayoutParams(-1, 0, 1.25f)
        gap.layoutParams = if (wide) LinearLayout.LayoutParams(gapWidth, -1) else LinearLayout.LayoutParams(-1, dp(8))
        panes.getChildAt(2).layoutParams = if (wide) LinearLayout.LayoutParams(0, -1, 1f)
            else LinearLayout.LayoutParams(-1, 0, 1f)
    }

    private fun loadFrame(us: Long) {
        val token = ++generation
        val saved = data
        worker.execute {
            if (token != generation || closed) return@execute
            val result = runCatching {
                val image = requireNotNull(reader?.readRecognitionFrame(us, 512))
                val cue = saved?.recognition?.cueAt(us)
                val detects = runCatching {
                    if (cue == null) emptyList() else {
                        val model = detector ?: DevelopUgandaTypedDetector(context).also { detector = it }
                        DevelopUgandaTypedDetector.subjectsFor(cue.mode, model.detect(image, cue.mode, cue.people), cue.minimumScore)
                    }
                }
                Frame(us, image, detects.getOrDefault(emptyList()), when {
                    saved == null -> "Replay details are unavailable for this recording."
                    cue == null -> "Recognition was off at this moment."
                    detects.isFailure -> "Recognition could not read this frame."
                    detects.getOrThrow().isEmpty() -> "No supported subjects in this frame."
                    else -> "Tap a box or pick a subject to correct its label."
                })
            }.getOrNull()
            camera.runOnUiThread {
                if (closed || token != generation) {
                    result?.image?.recycle()
                    return@runOnUiThread
                }
                frame = result
                time.text = "${stamp(us / 1000)} / ${stamp(seek.max.toLong() + 1L)}"
                if (result == null) time.append(" · Frame unavailable")
                renderDetails()
            }
        }
    }

    private fun renderDetails() {
        val current = frame
        val saved = data
        val ms = current?.us?.div(1000) ?: seek.progress.toLong()
        val fields = saved?.telemetry?.lastOrNull { it.elapsedMs <= ms }?.fields.orEmpty()
        val order = listOf(Tag.ACTION, Tag.SUBJECTS, Tag.OPTICS, Tag.GRADE, Tag.TOOLS_1, Tag.TOOLS_2,
            Tag.TOOLS_3, Tag.TOOLS_4, Tag.LOCATION, Tag.GPS_COORDS, Tag.GPS_ACCURACY, Tag.WEATHER,
            Tag.COMPASS, Tag.HORIZON, Tag.ALTITUDE, Tag.SPEED_MOTION, Tag.AUDIO, Tag.BATTERY_STORAGE,
            Tag.THERMAL, Tag.NETWORK, Tag.SHOT_GUARD)
        readout.text = buildList {
            saved?.speaker?.takeIf { it.isNotBlank() }?.let { add(it) }
            current?.status?.let(::add)
            addAll(order.mapNotNull { tag -> fields[tag]?.takeIf { it.isNotBlank() } })
        }.joinToString("\n")
        subjects.removeAllViews()
        picture.invalidate()
        if (current == null) return
        displaySubjects(current).forEachIndexed { index, subject ->
            subjects.addView(action(subject.label) { correct(current, index) })
        }
    }

    private fun displaySubjects(current: Frame) = current.subjects.withReplayEdits(
        data?.edits.orEmpty(), current.us, current.image.width, current.image.height
    )

    private fun correct(current: Frame, index: Int) {
        val saved = data ?: return
        val item = current.subjects.getOrNull(index) ?: return
        if (frame !== current || saving || exporting) return
        val field = EditText(camera).apply {
            hint = "Display name"
            setSingleLine()
            filters = arrayOf(android.text.InputFilter.LengthFilter(64))
            setText(displaySubjects(current)[index].label.removePrefix("≈ "))
            selectAll()
        }
        val checks = stack().apply {
            setPadding(dp(20), 0, dp(20), dp(8))
            addView(label("Applies within ½ second of ${stamp(current.us / 1000)} when the same subject is clearly matched."))
            addView(field)
        }
        val consent = CheckBox(camera).apply { text = "I have permission to show this name in the video." }
        if (item.category == "PERSON") checks.addView(consent)
        val editDialog = AlertDialog.Builder(camera).setTitle("Correct replay label").setView(checks)
            .setPositiveButton("Save correction", null).setNegativeButton("Cancel", null).create()
        editDialog.show()
        editDialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val name = field.text.toString().trim().filterNot(Char::isISOControl).trim()
            if (name.isBlank()) { field.error = "Enter a name"; return@setOnClickListener }
            if (item.category == "PERSON" && !consent.isChecked) {
                consent.error = "Confirm permission"; return@setOnClickListener
            }
            val bounds = android.graphics.RectF(item.bounds).apply {
                val w = current.image.width.toFloat()
                val h = current.image.height.toFloat()
                set(left / w, top / h, right / w, bottom / h)
            }
            val changed = saved.copy(edits = saved.edits.filterNot {
                it.atUs == current.us && it.category == item.category && it.bounds == bounds
            } + ReplayLabelEdit(current.us, item.category, bounds, name))
            editDialog.dismiss()
            persist(changed)
        }
    }

    private fun persist(changed: TakeReplayData) {
        saving = true
        send.isEnabled = false
        worker.execute {
            val result = runCatching { TakeReplayArchive.save(context, uri, changed) }
            camera.runOnUiThread {
                if (closed) return@runOnUiThread
                saving = false
                if (result.isSuccess) {
                    data = changed
                    renderDetails()
                } else time.text = "Could not save this correction."
                send.isEnabled = !data?.edits.isNullOrEmpty()
            }
        }
    }

    private fun exportCopy() {
        val saved = data?.takeIf { it.edits.isNotEmpty() } ?: return
        send.isEnabled = false
        exporting = true
        time.text = "Rendering corrected copy…"
        export(saved) { output, status ->
            if (!closed) {
                exporting = false
                send.isEnabled = true
                time.text = status
                if (output != null) {
                    val open = AlertDialog.Builder(camera).setTitle("Corrected copy saved")
                        .setMessage("Find the video in your gallery or open it here.")
                        .setPositiveButton("Open") { _, _ ->
                            camera.startActivity(android.content.Intent(camera, GalleryActivity::class.java)
                                .setDataAndType(output, "video/*"))
                        }.setNegativeButton("Done", null)
                    open.show()
                }
            }
        }
    }

    private fun clearPicture() {
        frame?.image?.recycle()
        frame = null
        picture.invalidate()
        subjects.removeAllViews()
        readout.text = ""
    }

    fun close() {
        if (dialog.isShowing) dialog.dismiss() else dispose()
    }

    private fun dispose() {
        if (closed) return
        closed = true
        observation?.close()
        panel.removeOnLayoutChangeListener(resize)
        picture.removeCallbacks(update)
        clearPicture()
        worker.execute {
            try { detector?.close() } finally { reader?.release() }
        }
        worker.shutdown()
    }

    private fun stamp(ms: Long): String =
        String.format(Locale.US, "%02d:%02d.%03d", ms / 60_000, (ms / 1000) % 60, ms % 1000)
    private fun dp(n: Int) = (n * camera.resources.displayMetrics.density).roundToInt()
    private fun stack() = LinearLayout(camera).apply { orientation = LinearLayout.VERTICAL }
    private fun label(words: String = "", size: Float = 14f) = TextView(camera).apply {
        text = words
        textSize = size
        setTextColor(Color.WHITE)
        setPadding(dp(6), dp(5), dp(6), dp(5))
    }
    private fun action(name: String, run: () -> Unit) = Button(camera).apply {
        text = name
        isAllCaps = false
        DevelopUgandaBroadcastPresentation.workflowAction(this)
        setTextColor(Color.WHITE)
        setOnClickListener { WorkflowTouch.action(this); run() }
    }

    private inner class ReplayPicture : View(camera) {
        private val boxes = RecognitionFrames()
        private val destination = android.graphics.RectF()
        private val paint = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)

        init { contentDescription = "Saved frame. Subject controls are in the details panel." }

        override fun onDraw(canvas: Canvas) {
            val current = frame ?: return
            val image = current.image
            val scale = minOf(width.toFloat() / image.width, height.toFloat() / image.height)
            if (scale <= 0) return
            val w = image.width * scale
            val h = image.height * scale
            destination.set((width - w) / 2, (height - h) / 2, (width + w) / 2, (height + h) / 2)
            canvas.drawBitmap(image, null, destination, paint)
            canvas.save()
            canvas.translate(destination.left, destination.top)
            boxes.draw(canvas, displaySubjects(current), image.width, image.height, w, h)
            canvas.restore()
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            val current = frame ?: return false
            if (event.actionMasked == MotionEvent.ACTION_UP && destination.contains(event.x, event.y)) {
                val x = ((event.x - destination.left) * current.image.width / destination.width()).toInt()
                val y = ((event.y - destination.top) * current.image.height / destination.height()).toInt()
                val index = current.subjects.indices.filter { current.subjects[it].bounds.contains(x, y) }
                    .minByOrNull { current.subjects[it].bounds.run { width() * height() } } ?: return true
                performClick()
                correct(current, index)
            }
            return true
        }

        override fun performClick(): Boolean = super.performClick().let { true }
    }
}
