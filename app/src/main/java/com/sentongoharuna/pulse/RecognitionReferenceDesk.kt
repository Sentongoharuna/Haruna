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
        val selected = item.reference
        askName(if (selected == null) "Save item reference" else "Correct item name",
            selected?.name ?: "", item.subject.label) { name ->
            work({
                ObjectReferenceMemory.save(camera, item.subject.label, name, signature, selected?.id)
            }) {
                camera.v287SetFocusMode(ObjectReferenceMemory.MODE)
                message("Reference saved · $name")
            }
        }
    }

    fun memory() {
        work({ ObjectReferenceMemory.all(camera) }) { items ->
            val body = stack()
            lateinit var dialog: AlertDialog
            body.addView(row("Scan a frame", "Tap a box to save a name") { dialog.dismiss(); scan() })
            body.addView(row("People", "Manage participant names and permissions") { dialog.dismiss(); participants.showRoster() })
            body.addView(TextView(camera).apply {
                text = "Saved items · ${items.size}"
                setPadding(0, dp(12), 0, dp(5))
            })
            items.forEach { item -> body.addView(row(item.name, item.category.lowercase()) {
                dialog.dismiss()
                manage(item)
            }) }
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
