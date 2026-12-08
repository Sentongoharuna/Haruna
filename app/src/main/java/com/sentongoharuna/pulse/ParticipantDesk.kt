package com.sentongoharuna.pulse

import android.content.ClipData
import android.content.ClipboardManager
import android.graphics.*
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.widget.doAfterTextChanged
import java.io.ByteArrayOutputStream
import java.util.UUID
import kotlin.math.min
import kotlin.math.roundToInt

internal class ParticipantDesk(private val camera: DevelopUgandaCameraActivity) {
    private var sharing: String? = null
    private val create = camera.registerForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val id = sharing
        sharing = null
        if (uri != null && id != null) work({
            val record = ParticipantRoster.all(camera).first { it.id == id }
            val card = ParticipantRoster.card(record)
            requireNotNull(camera.contentResolver.openOutputStream(uri, "wt")).use { it.write(card.bytes) }
            card.code
        }) { code ->
            val value = TextView(camera).apply { text = code; textSize = 20f; setTextIsSelectable(true); setPadding(dp(20),dp(12),dp(20),dp(12)) }
            show(AlertDialog.Builder(camera).setTitle("Card unlock code").setView(value)
                .setMessage("Give the participant this code separately from the card. Their card expires in seven days.")
                .setPositiveButton("Copy code") { _,_ ->
                    val clip = ClipData.newPlainText("Participant card code", code)
                    if (android.os.Build.VERSION.SDK_INT >= 33) clip.description.extras = android.os.PersistableBundle().apply {
                        putBoolean("android.content.extra.IS_SENSITIVE", true)
                    }
                    camera.getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
                }.setNegativeButton("Done", null))
        }
    }
    private val open = camera.registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val field = EditText(camera).apply { hint = "Paste the card unlock code"; isSingleLine = true }
            val dialog = show(AlertDialog.Builder(camera).setTitle("Open participant card").setView(field)
                .setPositiveButton("Open", null).setNegativeButton("Cancel", null))
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val code = field.text.toString(); dialog.dismiss()
                work({
                    val bytes = requireNotNull(camera.contentResolver.openInputStream(uri)).use { input ->
                        val output = ByteArrayOutputStream(); val buffer = ByteArray(2048)
                        while (true) { val n = input.read(buffer); if (n < 0) break
                            require(output.size()+n <= 16384) { "This is not a participant card" }; output.write(buffer,0,n) }
                        output.toByteArray()
                    }
                    ParticipantRoster.readCard(bytes,code)
                }) { p ->
                    show(AlertDialog.Builder(camera).setTitle("Add " + p.name + "?")
                        .setMessage("This is a self-reported name. The profile stays on this camera until " +
                            java.text.DateFormat.getDateTimeInstance().format(java.util.Date(p.expires)) + ". Saved-video labels start off.")
                        .setPositiveButton("Add to roster") { _,_ -> add(p) }.setNegativeButton("Cancel",null))
                }
            }
        }
    }
    fun save(out: Bundle) { out.putString("participant.card.pending", sharing) }
    fun restore(state: Bundle?) { sharing = state?.getString("participant.card.pending") }
    private fun dp(n: Int) = (n * camera.resources.displayMetrics.density).roundToInt()
    private fun alive() = !camera.isDestroyed && !camera.isFinishing
    private fun message(s: String) = Toast.makeText(camera,s,Toast.LENGTH_LONG).show()
    private fun show(builder: AlertDialog.Builder): AlertDialog = builder.create().also {
        DevelopUgandaDialogStyler.show(it, DevelopUgandaCameraPage.MAIN)
    }
    private fun <T> work(task: () -> T, done: (T) -> Unit) {
        Thread({
            val result = runCatching(task)
            camera.runOnUiThread {
                if (alive()) result.fold(done) { error -> message(when (error) {
                    is IllegalArgumentException -> error.message?.takeUnless { it.startsWith("Failed requirement") } ?: "Invalid or expired card"
                    is javax.crypto.AEADBadTagException -> "The code does not open this card"
                    else -> "Unable to complete the participant action. Check the file or try again."
                }) }
            }
        }, "participant-card").start()
    }
    private fun add(p: Participant, mode: String = ParticipantRoster.MODE) {
        work({ ParticipantRoster.add(camera,p) }) {
            camera.v287SetFocusMode(mode)
            camera.markRecognitionChange()
            message(p.name + " added to this camera")
        }
    }
    private fun action(title: String, run: () -> Unit) = Button(camera).apply {
        text = title
        DevelopUgandaBroadcastPresentation.workflowAction(this)
        setOnClickListener { run() }
    }
    fun showRoster() {
        work({ ParticipantRoster.all(camera) }) { people ->
            val rows = LinearLayout(camera).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14),dp(6),dp(14),dp(8)) }
            lateinit var d: AlertDialog
            rows.addView(action("Name someone in view") { d.dismiss(); enroll() }.apply { tag = "participant_capture" })
            rows.addView(action("Open a shared card") { d.dismiss(); open.launch(arrayOf("application/octet-stream","*/*")) })
            val search = EditText(camera).apply {
                hint = "Find a participant"
                contentDescription = hint
                isSingleLine = true
            }
            val results = LinearLayout(camera).apply { orientation = LinearLayout.VERTICAL }
            rows.addView(search)
            rows.addView(results)
            val ordered = people.sortedBy { it.name.lowercase(java.util.Locale.ROOT) }
            fun display(query: String) {
                results.removeAllViews()
                val matching = ordered.filter { it.name.contains(query, ignoreCase = true) }
                if (matching.isEmpty()) results.addView(TextView(camera).apply {
                    text = if (people.isEmpty()) "No participant names saved" else "No matching participant"
                    setPadding(0, dp(8), 0, dp(8))
                })
                matching.forEach { p ->
                    results.addView(action(p.name + if (p.export) "   ·   Preview + export" else "   ·   Preview only") {
                        d.dismiss()
                        manage(p)
                    })
                }
            }
            display("")
            search.doAfterTextChanged { display(it?.toString().orEmpty().trim()) }
            d = show(AlertDialog.Builder(camera).setTitle("Participant names")
                .setMessage("Add a person who agrees to be recognized. A ≈ mark indicates a likely match with this camera’s roster.")
                .setView(ScrollView(camera).apply { addView(rows) }).setNegativeButton("Done",null))
        }
    }
    fun nameInFrame(photo: Bitmap, region: Rect) {
        Thread({
            val result = runCatching {
                ParticipantFaces(camera.applicationContext).use { faces ->
                    val found = faces.samples(photo, region)
                    require(found.size == 1)
                    val sample = found.single()
                    sample to ParticipantRoster.match(sample.vector, ParticipantRoster.all(camera))?.first
                }
            }
            photo.recycle()
            camera.runOnUiThread {
                if (alive()) {
                    val selected = result.getOrNull()
                    if (selected == null) message("Frame one face clearly, then scan again.")
                    else {
                        val (sample, saved) = selected
                        if (saved == null) askName(sample, referenceMode = true)
                        else show(AlertDialog.Builder(camera).setTitle("Possible match")
                            .setMessage("Is this ${saved.name}?")
                            .setPositiveButton("Yes, correct name") { _, _ -> askName(sample, saved, referenceMode = true) }
                            .setNeutralButton("Different person") { _, _ -> askName(sample, referenceMode = true) }
                            .setNegativeButton("Cancel", null))
                    }
                }
            }
        }, "participant-reference-tap").start()
    }

    private fun rename(p: Participant) {
        val field = EditText(camera).apply { setText(p.name); isSingleLine = true; hint = "Participant’s chosen name" }
        val body = LinearLayout(camera).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), 0, dp(16), 0)
            addView(field)
        }
        val agree = CheckBox(camera).apply { text = "The participant agrees to this name." }
        body.addView(agree)
        val d = show(AlertDialog.Builder(camera).setTitle("Correct participant name").setView(body)
            .setPositiveButton("Save", null).setNegativeButton("Cancel", null))
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val name = runCatching { ParticipantRoster.displayName(field.text.toString()) }.getOrNull()
            if (name == null) field.error = "Enter a display name"
            else if (!agree.isChecked) agree.error = "Confirm with the participant"
            else {
                d.dismiss()
                work({ ParticipantRoster.rename(camera, p.id, name, false) }) {
                    camera.markRecognitionChange()
                    showRoster()
                }
            }
        }
    }

    private fun manage(p: Participant) {
        val options = buildList {
            add("Correct name")
            add(if (p.export) "Stop saving name in video" else "Allow name in saved video")
            if (p.expires == 0L) add("Create a seven-day card")
            add("Remove from this camera")
        }
        show(AlertDialog.Builder(camera).setTitle(p.name).setItems(options.toTypedArray()) { _, i ->
            when (options[i]) {
                "Correct name" -> rename(p)
                "Create a seven-day card" -> show(AlertDialog.Builder(camera).setTitle("Share this face profile?")
                    .setMessage("With the participant’s permission, give another camera their name and encrypted face template. An imported card expires after seven days. Removing your local copy does not revoke a card already shared.")
                    .setPositiveButton("Participant agrees") { _,_ -> sharing = p.id; create.launch("Participant.ducard") }.setNegativeButton("Cancel",null))
                "Remove from this camera" -> show(AlertDialog.Builder(camera).setTitle("Remove " + p.name + "?")
                    .setMessage("Their name and face template will be removed from this camera. Previously saved videos keep their labels.")
                    .setPositiveButton("Remove") { _,_ -> work({ ParticipantRoster.remove(camera,p.id) }) { camera.markRecognitionChange(); showRoster() } }
                    .setNegativeButton("Cancel",null))
                else -> {
                    fun update() { work({ ParticipantRoster.setExport(camera,p.id,!p.export) }) { camera.markRecognitionChange(); showRoster() } }
                    if (p.export) update() else show(AlertDialog.Builder(camera).setTitle("Include this name in exports?")
                        .setMessage("Confirm that " + p.name + " agrees to a visible name in saved videos.")
                        .setPositiveButton("Participant agrees") { _,_ -> update() }.setNegativeButton("Cancel",null))
                }
            }
        }.setNegativeButton("Back") { _,_ -> showRoster() })
    }
    private fun enroll() {
        val frame = camera.studioPreview().bitmap ?: return message("Wait for the camera preview and try again")
        val ratio = min(1f, 800f / maxOf(frame.width,frame.height))
        val small = Bitmap.createScaledBitmap(frame,maxOf(1,(frame.width*ratio).roundToInt()),maxOf(1,(frame.height*ratio).roundToInt()),true)
        if (small !== frame) frame.recycle()
        val waiting = show(AlertDialog.Builder(camera).setTitle("Find a participant").setMessage("Checking this frame…").setNegativeButton("Cancel",null))
        Thread({
            val result = runCatching { ParticipantFaces(camera.applicationContext).use { it.samples(small).sortedBy { s -> s.rect.left } } }
            camera.runOnUiThread {
                if (!alive() || !waiting.isShowing) { small.recycle(); return@runOnUiThread }
                waiting.dismiss()
                val seen = result.getOrNull()
                if (seen.isNullOrEmpty()) {
                    small.recycle()
                    message(if (result.isFailure) "Face matching is unavailable on this device" else "Move closer and ask the participant to look toward the camera")
                } else choose(small,seen)
            }
        }, "participant-enrollment").start()
    }
    private fun choose(photo: Bitmap, people: List<ParticipantFaces.Sample>) {
        val rows = LinearLayout(camera).apply { orientation = LinearLayout.VERTICAL }
        lateinit var dialog: AlertDialog
        fun select(i: Int) { dialog.dismiss(); askName(people[i]) }
        val picker = object: View(camera) {
            val matrixToView = Matrix(); val toImage = Matrix()
            val brush = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            override fun onDraw(canvas: Canvas) {
                val scale = min(width.toFloat()/photo.width,height.toFloat()/photo.height)
                matrixToView.setScale(scale,scale); matrixToView.postTranslate((width-photo.width*scale)/2,(height-photo.height*scale)/2)
                matrixToView.invert(toImage)
                canvas.drawBitmap(photo,matrixToView,null)
                people.forEachIndexed { index,p ->
                    val b = RectF(p.rect); matrixToView.mapRect(b)
                    brush.style=Paint.Style.STROKE; brush.strokeWidth=dp(2).toFloat(); brush.color=Color.CYAN; canvas.drawRect(b,brush)
                    brush.style=Paint.Style.FILL; brush.textSize=dp(19).toFloat(); canvas.drawText((index+1).toString(),b.left+dp(3),b.top+dp(20),brush)
                }
            }
            override fun onTouchEvent(e: MotionEvent): Boolean {
                if (e.action == MotionEvent.ACTION_UP) {
                    performClick()
                    val pt=floatArrayOf(e.x,e.y);toImage.mapPoints(pt)
                    people.indices.filter { people[it].rect.contains(pt[0].toInt(),pt[1].toInt()) }
                        .minByOrNull { people[it].rect.width()*people[it].rect.height() }?.let(::select)
                }
                return true
            }
            override fun performClick(): Boolean { super.performClick(); return true }
        }
        rows.addView(picker,LinearLayout.LayoutParams(-1,min(dp(250),camera.resources.displayMetrics.heightPixels/3)))
        people.indices.forEach { i -> rows.addView(action("Select face " + (i+1)) { select(i) }) }
        dialog=show(AlertDialog.Builder(camera).setTitle("Choose the participant").setView(ScrollView(camera).apply { addView(rows) })
            .setNegativeButton("Cancel",null))
        dialog.setOnDismissListener { rows.removeAllViews(); photo.recycle() }
    }
    private fun askName(sample: ParticipantFaces.Sample, previous: Participant? = null, referenceMode: Boolean = false) {
        val rows = LinearLayout(camera).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16),0,dp(16),0) }
        val field = EditText(camera).apply { hint="Participant’s chosen name"; setText(previous?.name.orEmpty()); isSingleLine=true; filters=arrayOf(android.text.InputFilter.LengthFilter(40)) }
        val agree = CheckBox(camera).apply { text="They agree to store their face profile on this camera." }
        val export = CheckBox(camera).apply { text="They also agree to show this name in saved videos." }
        rows.addView(field);rows.addView(agree);rows.addView(export)
        val d=show(AlertDialog.Builder(camera).setTitle("Name participant").setView(rows).setNegativeButton("Cancel",null).setPositiveButton("Save",null))
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val name=runCatching { ParticipantRoster.displayName(field.text.toString()) }.getOrNull()
            if (name == null) field.error="Enter a display name"
            else if (!agree.isChecked) agree.error="Confirm with the participant first"
            else {
                d.dismiss()
                if (previous != null) {
                    work({ ParticipantRoster.rename(camera, previous.id, name, export.isChecked) }) {
                        camera.v287SetFocusMode(ObjectReferenceMemory.MODE)
                        camera.markRecognitionChange()
                        message(name + " saved")
                    }
                } else {
                    add(Participant(UUID.randomUUID().toString(), name, sample.vector, export.isChecked),
                        if (referenceMode) ObjectReferenceMemory.MODE else ParticipantRoster.MODE)
                }
            }
        }
    }
}
