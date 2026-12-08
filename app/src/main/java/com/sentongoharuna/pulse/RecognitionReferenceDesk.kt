package com.sentongoharuna.pulse

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.widget.doAfterTextChanged
import java.util.Locale
import kotlin.math.roundToInt

internal class RecognitionReferenceDesk(
    private val camera: DevelopUgandaCameraActivity,
    private val participants: ParticipantDesk
) {
    private data class Candidate(
        val subject: DevelopUgandaTypedDetector.Subject,
        val signature: FloatArray?,
        val reference: NamedObjectReference?
    )

    private fun dp(n: Int) = (n * camera.resources.displayMetrics.density).roundToInt()
    private fun alive() = !camera.isDestroyed && !camera.isFinishing
    private fun message(text: String) = Toast.makeText(camera, text, Toast.LENGTH_LONG).show()
    private fun show(builder: AlertDialog.Builder) =
        builder.create().also { DevelopUgandaDialogStyler.show(it, DevelopUgandaCameraPage.MAIN) }
    private fun stack() = LinearLayout(camera).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(8), dp(16), dp(12))
    }
    private fun row(title: String, status: String = "", action: () -> Unit) = Button(camera).apply {
        isAllCaps = false
        DevelopUgandaBroadcastPresentation.workflowAction(this)
        WorkflowMenuStyle.label(this, title, status)
        setOnClickListener {
            WorkflowTouch.action(this)
            action()
        }
    }

    fun scan() {
        val frame = camera.studioPreview().bitmap ?: return message("Wait for the camera preview.")
        val scale = minOf(1f, 800f / maxOf(frame.width, frame.height))
        val image = Bitmap.createScaledBitmap(frame, (frame.width * scale).roundToInt().coerceAtLeast(1),
            (frame.height * scale).roundToInt().coerceAtLeast(1), true)
        if (image !== frame) frame.recycle()
        val wait = show(AlertDialog.Builder(camera).setTitle("Scan for references")
            .setMessage("Finding objects and people in this frame…").setNegativeButton("Cancel", null))
        Thread({
            val result = runCatching {
                val saved = ObjectReferenceMemory.all(camera)
                val objects = DevelopUgandaTypedDetector(camera).use { it.scanCandidates(image) }
                objects.map { subject ->
                    val signature = if (subject.label == "PERSON") null else runCatching {
                        ObjectReferenceMemory.signature(image, subject.bounds)
                    }.getOrNull()
                    Candidate(subject, signature, signature?.let { ObjectReferenceMemory.match(subject.label, it, saved) })
                }
            }
            camera.runOnUiThread {
                if (!alive() || !wait.isShowing) {
                    image.recycle()
                    return@runOnUiThread
                }
                wait.dismiss()
                val list = result.getOrNull()
                if (list.isNullOrEmpty()) {
                    image.recycle()
                    message(if (list == null) "The recognition scan didn’t finish. Try again."
                        else "No supported subjects found. Move closer or try better lighting.")
                } else pick(image, list)
            }
        }, "reference-scan").start()
    }

    fun openLiveReference(target: LiveRecognitionTarget, saveView: Boolean) {
        val frame = camera.studioPreview().bitmap ?: return message("Wait for the camera preview.")
        val scale = minOf(1f, 800f / maxOf(frame.width, frame.height))
        val image = Bitmap.createScaledBitmap(frame, (frame.width * scale).roundToInt().coerceAtLeast(1),
            (frame.height * scale).roundToInt().coerceAtLeast(1), true)
        if (image !== frame) frame.recycle()
        val bounds = target.bounds.toPixelRect(image.width, image.height)
        if (target.category == "PERSON") {
            participants.nameInFrame(image, bounds)
            return
        }
        val wait = show(AlertDialog.Builder(camera).setTitle("Checking this subject")
            .setMessage("Keep the item visible while the reference is checked.").setNegativeButton("Cancel", null))
        Thread({
            val item = try {
                runCatching {
                    val options = DevelopUgandaTypedDetector(camera.applicationContext).use { detector ->
                        if (target.category in setOf("TIMBER FORMWORK", "REBAR CAGE")) detector.detect(image, "CONSTRUCTION")
                        else detector.scanCandidates(image)
                    }.filter { it.category == target.category }
                    val live = DevelopUgandaTypedDetector.followHeld(
                        DevelopUgandaTypedDetector.Subject(target.category, bounds), options
                    ) ?: return@runCatching null
                    val signature = ObjectReferenceMemory.signature(image, live.bounds)
                    val reference = ObjectReferenceMemory.match(live.category, signature, ObjectReferenceMemory.all(camera))
                    Candidate(live, signature, reference)
                }.getOrNull()
            } finally { image.recycle() }
            camera.runOnUiThread {
                if (!alive() || !wait.isShowing) return@runOnUiThread
                wait.dismiss()
                if (item == null) {
                    message("The selected item moved or is unclear. Tap its current box and try again.")
                } else if (item.reference != null && "≈ ${item.reference.name}" == target.label) {
                    val reference = item.reference
                    if (saveView) {
                        show(AlertDialog.Builder(camera).setTitle("Save another view of ${reference.name}?")
                            .setMessage("Confirm this is the same item.")
                            .setPositiveButton("Save view") { _, _ -> addViewToItem(reference, requireNotNull(item.signature)) }
                            .setNeutralButton("Different item") { _, _ -> edit(item.copy(reference = null)) }
                            .setNegativeButton("Cancel", null))
                    } else {
                        askName("Correct saved name", reference.name, reference.category) { name ->
                            work({ ObjectReferenceMemory.rename(camera, reference.id, name) }) { message("Name corrected · $name") }
                        }
                    }
                } else edit(item)
            }
        }, "live-subject-reference").start()
    }

    private fun pick(image: Bitmap, matches: List<Candidate>) {
        val body = stack()
        lateinit var dialog: AlertDialog
        fun select(index: Int) {
            val item = matches[index]
            if (item.subject.label == "PERSON") {
                val snapshot = image.copy(Bitmap.Config.ARGB_8888, false)
                dialog.dismiss()
                participants.nameInFrame(snapshot, item.subject.bounds)
            } else {
                dialog.dismiss()
                edit(item)
            }
        }
        val view = object : View(camera) {
            private val visible = Matrix()
            private val inverse = Matrix()
            private val ink = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            override fun onDraw(canvas: Canvas) {
                val scale = minOf(width.toFloat() / image.width, height.toFloat() / image.height)
                visible.setScale(scale, scale)
                visible.postTranslate((width - image.width * scale) / 2f, (height - image.height * scale) / 2f)
                visible.invert(inverse)
                canvas.drawBitmap(image, visible, null)
                for ((index, candidate) in matches.withIndex()) {
                    val box = RectF(candidate.subject.bounds)
                    visible.mapRect(box)
                    ink.color = if (candidate.reference != null) Color.rgb(94, 235, 190) else Color.WHITE
                    ink.style = Paint.Style.STROKE
                    ink.strokeWidth = dp(2).toFloat()
                    canvas.drawRoundRect(box, dp(3).toFloat(), dp(3).toFloat(), ink)
                    ink.style = Paint.Style.FILL
                    ink.textSize = dp(16).toFloat()
                    canvas.drawText((index + 1).toString(), box.left + dp(3), box.top + dp(18), ink)
                }
            }
            override fun onTouchEvent(event: MotionEvent): Boolean {
                if (event.actionMasked == MotionEvent.ACTION_UP) {
                    performClick()
                    val point = floatArrayOf(event.x, event.y)
                    inverse.mapPoints(point)
                    matches.indices.filter {
                        matches[it].subject.bounds.contains(point[0].toInt(), point[1].toInt())
                    }.minByOrNull { i ->
                        val rect = matches[i].subject.bounds
                        rect.width().toLong() * rect.height()
                    }?.let(::select)
                }
                return true
            }
            override fun performClick(): Boolean = super.performClick().let { true }
        }.apply { contentDescription = "Frozen frame. Tap a box or choose its name below." }
        body.addView(view, LinearLayout.LayoutParams(-1, minOf(dp(260), camera.resources.displayMetrics.heightPixels / 3)))
        matches.forEachIndexed { index, item ->
            val subject = item.subject
            val title = item.reference?.name ?: subject.label.lowercase().replaceFirstChar(Char::uppercaseChar)
            val confidence = (subject.score * 100).roundToInt()
            val status = if (item.reference != null) "Possible saved match · ${subject.label.lowercase()}"
                else if (subject.label == "OBJECT") "Unknown object · add a reference"
                else "AI suggestion · $confidence%"
            body.addView(row("${index + 1}. $title", status) { select(index) })
        }
        dialog = show(AlertDialog.Builder(camera).setTitle("Tap a box to name it")
            .setView(ScrollView(camera).apply { addView(body) }).setNegativeButton("Cancel", null))
        dialog.setOnDismissListener { body.removeAllViews(); image.recycle() }
    }

    private fun edit(item: Candidate) {
        val signature = item.signature ?: return message("Move closer to get a larger reference.")
        work({ ObjectReferenceMemory.all(camera).filter { it.category == item.subject.label } }) { sameCategory ->
            val suggested = sameCategory.find { it.id == item.reference?.id }
            if (sameCategory.isEmpty()) {
                saveNew(item.subject.label, signature)
                return@work
            }
            val body = stack()
            lateinit var dialog: AlertDialog
            if (suggested != null) {
                body.addView(TextView(camera).apply {
                    text = "Possible match: ${suggested.name}"
                    setPadding(0, dp(6), 0, dp(8))
                })
                body.addView(row("Add a view of ${suggested.name}", "Keep the existing name") {
                    dialog.dismiss()
                    addViewToItem(suggested, signature)
                })
                body.addView(row("Correct ${suggested.name}", "Rename the saved item and keep its views") {
                    dialog.dismiss()
                    askName("Correct saved name", suggested.name, suggested.category) { name ->
                        work({ ObjectReferenceMemory.rename(camera, suggested.id, name) }) {
                            camera.v287SetFocusMode(ObjectReferenceMemory.MODE)
                            message("Name corrected · $name")
                        }
                    }
                })
            }
            val others = sameCategory.filterNot { it.id == suggested?.id }.sortedBy { it.name.lowercase(Locale.ROOT) }
            if (others.isNotEmpty()) {
                body.addView(row("Choose another saved item", "Add this view to the right item") {
                    dialog.dismiss()
                    chooseExisting(others, signature)
                })
            }
            body.addView(row("Save as a different item", "Create a separate name and reference") {
                dialog.dismiss()
                saveNew(item.subject.label, signature)
            })
            dialog = show(AlertDialog.Builder(camera).setTitle("Save this view")
                .setView(ScrollView(camera).apply { addView(body) }).setNegativeButton("Cancel", null))
        }
    }

    private fun saveNew(category: String, signature: FloatArray) {
        askName("Save new item", "", category) { name ->
            work({ ObjectReferenceMemory.save(camera, category, name, signature) }) {
                camera.v287SetFocusMode(ObjectReferenceMemory.MODE)
                message("Reference saved · $name")
            }
        }
    }

    private fun addViewToItem(item: NamedObjectReference, signature: FloatArray) {
        work({ ObjectReferenceMemory.addView(camera, item.id, item.category, signature) }) { added ->
            camera.v287SetFocusMode(ObjectReferenceMemory.MODE)
            message(if (added) "View added · ${item.name}" else "${item.name} already has a similar view")
        }
    }

    private fun chooseExisting(items: List<NamedObjectReference>, signature: FloatArray) {
        val names = items.map { "${it.name} · ${it.views.size} saved" }.toTypedArray()
        show(AlertDialog.Builder(camera).setTitle("Add view to saved item").setItems(names) { _, index ->
            addViewToItem(items[index], signature)
        }.setNegativeButton("Cancel", null))
    }

    fun memory() {
        work({ ObjectReferenceMemory.all(camera) }) { items ->
            val body = stack()
            lateinit var dialog: AlertDialog
            body.addView(row("Scan a frame", "Tap a box to save a name") { dialog.dismiss(); scan() })
            body.addView(row("People", "Manage participant names and permissions") { dialog.dismiss(); participants.showRoster() })
            val filter = EditText(camera).apply {
                hint = "Find by name or AI category"
                isSingleLine = true
                contentDescription = hint
            }
            val summary = TextView(camera).apply { setPadding(0, dp(12), 0, dp(5)) }
            val results = LinearLayout(camera).apply { orientation = LinearLayout.VERTICAL }
            body.addView(filter)
            body.addView(summary)
            body.addView(results)
            val sorted = items.sortedWith(compareBy({ it.name.lowercase(Locale.ROOT) }, { it.category }))
            fun display(query: String) {
                val visible = sorted.filter { it.name.contains(query, ignoreCase = true) ||
                    it.category.contains(query, ignoreCase = true) }
                summary.text = if (visible.isEmpty() && query.isNotBlank()) "No matching saved items"
                    else "Saved items · ${visible.size}"
                results.removeAllViews()
                visible.forEach { item ->
                    val count = item.views.size
                    results.addView(row(item.name, "${item.category.lowercase(Locale.ROOT)} · $count ${if (count == 1) "view" else "views"}") {
                        dialog.dismiss()
                        manage(item)
                    })
                }
            }
            display("")
            filter.doAfterTextChanged { display(it?.toString().orEmpty().trim()) }
            dialog = show(AlertDialog.Builder(camera).setTitle("Recognition memory")
                .setView(ScrollView(camera).apply { addView(body) }).setNegativeButton("Done", null))
        }
    }

    private fun manage(item: NamedObjectReference) {
        show(AlertDialog.Builder(camera).setTitle(item.name)
            .setItems(arrayOf("Correct name", "Remove reference")) { _, index ->
                if (index == 0) askName("Correct item name", item.name, item.category) { name ->
                    work({ ObjectReferenceMemory.rename(camera, item.id, name) }) { memory() }
                } else show(AlertDialog.Builder(camera).setTitle("Remove ${item.name}?")
                    .setPositiveButton("Remove") { _, _ ->
                        work({ ObjectReferenceMemory.remove(camera, item.id) }) { memory() }
                    }.setNegativeButton("Cancel", null))
            }.setNegativeButton("Back") { _, _ -> memory() })
    }

    private fun askName(title: String, current: String, category: String, save: (String) -> Unit) {
        val body = stack()
        val input = EditText(camera).apply {
            hint = "Item name"
            setText(current)
            isSingleLine = true
            filters = arrayOf(android.text.InputFilter.LengthFilter(40))
        }
        body.addView(TextView(camera).apply { text = "AI category · ${category.lowercase()}" })
        body.addView(input)
        val dialog = show(AlertDialog.Builder(camera).setTitle(title).setView(body)
            .setPositiveButton("Save", null).setNegativeButton("Cancel", null))
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val valid = runCatching { ParticipantRoster.displayName(input.text.toString()) }.getOrNull()
            if (valid == null) input.error = "Enter an item name"
            else {
                dialog.dismiss()
                save(valid)
            }
        }
    }

    private fun <T> work(task: () -> T, result: (T) -> Unit) {
        Thread({
            val value = runCatching(task)
            camera.runOnUiThread {
                if (alive()) value.fold(result) { message("Couldn’t update recognition memory. Try again.") }
            }
        }, "reference-memory").start()
    }
}
