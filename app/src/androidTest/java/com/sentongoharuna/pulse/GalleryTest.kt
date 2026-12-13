package com.sentongoharuna.pulse

import android.app.Activity
import android.app.Instrumentation
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.provider.MediaStore
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import androidx.media3.common.Player
import androidx.media3.ui.PlayerView

internal fun checkGallery(runner: Instrumentation, app: Context, tests: Context) {
    val resolver = app.contentResolver
    val media = mutableListOf<Uri>()
    val pictures = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
    fun file(name: String, type: String, asset: String? = null): Uri {
        val clip = type.startsWith("video/")
        val collection = if (clip) MediaStore.Video.Media.EXTERNAL_CONTENT_URI else pictures
        val path = if (clip) "Movies" else "Pictures"
        val fields = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, type)
            put(MediaStore.MediaColumns.RELATIVE_PATH, path + "/develop.uganda")
        }
        val uri = requireNotNull(resolver.insert(collection, fields))
        if (name != "Gallery-Actions.png") media.add(uri)
        if (asset != null) tests.assets.open(asset).use { src ->
            requireNotNull(resolver.openOutputStream(uri)).use { src.copyTo(it) }
        }
        return uri
    }
    fun ui(block: () -> Unit) {
        var failure: Throwable? = null
        runner.runOnMainSync { try { block() } catch (problem: Throwable) { failure = problem } }
        failure?.let { throw it }
    }
    fun await(name: String, check: () -> Boolean) {
        val end = SystemClock.elapsedRealtime() + 18_000
        do {
            var ready = false
            ui { ready = check() }
            if (ready) return
            SystemClock.sleep(70)
        } while (SystemClock.elapsedRealtime() < end)
        error("Timed out waiting for " + name)
    }
    var gallery: GalleryActivity? = null
    var chooser: Intent? = null
    var edit: Intent? = null
    var destination: Uri? = null
    var requestedReference: Uri? = null
    val monitor = object : Instrumentation.ActivityMonitor() {
        override fun onStartActivity(intent: Intent): Instrumentation.ActivityResult? {
            when {
                intent.action == Intent.ACTION_CHOOSER -> chooser = intent
                intent.action == Intent.ACTION_CREATE_DOCUMENT ->
                    return Instrumentation.ActivityResult(Activity.RESULT_OK, Intent().setData(destination))
                intent.action == Intent.ACTION_OPEN_DOCUMENT ->
                    return Instrumentation.ActivityResult(if (requestedReference == null) Activity.RESULT_CANCELED else Activity.RESULT_OK, Intent().setData(requestedReference))
                intent.component?.className == DevelopUgandaEditorActivity::class.java.name -> edit = intent
                else -> return null
            }
            return Instrumentation.ActivityResult(Activity.RESULT_CANCELED, null)
        }
    }
    fun open(uri: Uri): ViewGroup {
        gallery = runner.startActivitySync(Intent(app, GalleryActivity::class.java).setDataAndType(uri, resolver.getType(uri))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as GalleryActivity
        return gallery!!.findViewById(android.R.id.content)
    }
    runner.addMonitor(monitor)
    try {
        val original = file("Paving.jpg", "image/jpeg", "pipe-paving.jpg")
        var root = open(original)
        fun tagged(key: String): View = requireNotNull(root.findViewWithTag("gallery_" + key))
        fun byText(group: ViewGroup, value: String): Button? {
            for (i in 0 until group.childCount) {
                val child = group.getChildAt(i)
                if (child is Button && child.text == value) return child
                if (child is ViewGroup) byText(child, value)?.let { return it }
            }
            return null
        }
        fun frame(label: String): Bitmap? =
            (root.findViewWithTag<ImageView>("gallery_image_" + label)?.drawable as? BitmapDrawable)?.bitmap
        fun selected(key: String) {
            val strip = tagged("actions") as LinearLayout
            check(strip.childCount == 3)
            for (i in 0 until strip.childCount) {
                val cell = strip.getChildAt(i) as Button
                check(cell.isSelected == (cell.tag == "gallery_" + key))
                check(cell.text.startsWith("✓") == cell.isSelected)
            }
        }
        await("selected photo") { frame("Selected photo") != null && root.height > 0 }
        ui {
            check(tagged("media").height > root.height * .65)
            check(tagged("media").bottom <= tagged("dock").top) { "Actions overlap the gallery preview" }
            tagged("edit").performClick()
            selected("edit")
            requireNotNull(byText(root, "Rotate 90°")).performClick()
        }
        val source = app.decodePhoto(original, 2048)
        await("rotated preview") { frame("Selected photo")?.let { it.width == source.height && it.height == source.width } == true }
        val copy = file("Paving-edit.png", "image/png")
        destination = copy
        ui { requireNotNull(byText(root, "Save copy")).performClick() }
        await("saved copy") {
            val state = Bundle()
            runner.callActivityOnSaveInstanceState(gallery!!, state)
            state.getString("item") == copy.toString() && frame("Selected photo") != null
        }
        ui { tagged("compare").performClick(); selected("compare") }
        await("both photo previews") { frame("Selected") != null && frame("Reference") != null }
        fun shell(command: String) = android.os.ParcelFileDescriptor.AutoCloseInputStream(
            runner.uiAutomation.executeShellCommand(command)).bufferedReader().use { it.readText() }
        var initialWidth = 0
        ui { initialWidth = root.width }
        val initialSize = Regex("""Override size: (\d+x\d+)""").find(shell("wm size"))?.groupValues?.get(1)
        try {
            for ((layout, size) in listOf("Phone" to "360x780", "Fold" to "900x1020")) {
                shell("wm size $size")
                // A size override is asynchronous. A previous portrait layout can satisfy
                // the orientation predicate before onConfigurationChanged replaces its bitmaps.
                // Verify the new layout and swap in the same UI transaction.
                val targetWidth=size.substringBefore('x').toInt()
                await("comparison panes on $layout") {
                    if(root.width!=targetWidth || root.isLayoutRequested)return@await false
                    val panes = root.findViewWithTag<LinearLayout>("gallery_compare_panes") ?: return@await false
                    if(panes.childCount!=2 || !panes.isShown || panes.isLayoutRequested)return@await false
                    val first = panes.getChildAt(0)
                    val last = panes.getChildAt(1)
                    val across = panes.orientation == LinearLayout.HORIZONTAL
                    val filled = if (across) first.right <= last.left && last.right == panes.width
                                 else first.bottom <= last.top && last.bottom == panes.height
                    val help = root.findViewWithTag<View>("du.live.coach")
                    if(panes.width!=root.findViewWithTag<View>("gallery_media").width ||
                        across!=(layout=="Fold") || !filled || help?.parent !is LinearLayout)return@await false
                    val referenceImage=frame("Reference") ?:return@await false
                    val selectedImage=frame("Selected") ?:return@await false
                    check(tagged("compare_swap").performClick() && panes.getChildAt(1) === first)
                    check(frame("Reference") === referenceImage && frame("Selected") === selectedImage){
                        "Swap replaced a comparison bitmap on $layout"
                    }
                    true
                }
                saveWorkflowScreenshot(runner, app, "GalleryCompare$layout")
                ui { check(tagged("wipe").performClick()) }
                await("full size photo overlay on $layout") {
                    val panes = tagged("compare_panes") as LinearLayout
                    (0..1).all { panes.getChildAt(it).width == panes.width && panes.getChildAt(it).height == panes.height }
                }
                ui {
                    val bar = tagged("wipe_position") as SeekBar
                    check(bar.performAccessibilityAction(android.R.id.accessibilityActionSetProgress, Bundle().apply {
                        putFloat(android.view.accessibility.AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE, 25f)
                    }))
                    val panes = tagged("compare_panes") as LinearLayout
                    val width = panes.width
                    check(kotlin.math.abs(panes.getChildAt(0).clipBounds!!.right - width * .25f) <= 1)
                    val start = SystemClock.uptimeMillis()
                    for ((action, fraction) in listOf(android.view.MotionEvent.ACTION_DOWN to .25f,
                        android.view.MotionEvent.ACTION_MOVE to .65f, android.view.MotionEvent.ACTION_UP to .65f)) {
                        val event = android.view.MotionEvent.obtain(start, SystemClock.uptimeMillis(), action,
                            width * fraction, panes.height * .5f, 0)
                        try { check(panes.dispatchTouchEvent(event)) } finally { event.recycle() }
                    }
                    check(bar.progress == 65)
                    check(panes.getChildAt(1).clipBounds!!.left == panes.getChildAt(0).clipBounds!!.right)
                }
                saveWorkflowScreenshot(runner, app, "GalleryWipe$layout")
                ui {
                    check(tagged("wipe").performClick())
                    check(tagged("compare_swap").performClick())
                }
            }
        } finally {
            shell("wm size " + (initialSize ?: "reset"))
            runner.waitForIdleSync()
        }
        await("restored comparison") { root.width == initialWidth && frame("Selected") != null && frame("Reference") != null }
        ui {
            val edited = requireNotNull(frame("Selected"))
            val ref = requireNotNull(frame("Reference"))
            check(edited.width == ref.height && edited.height == ref.width)
            for (x in 0 until ref.width step 23) for (y in 0 until ref.height step 19) {
                check(edited.getPixel(ref.height - 1 - y, x) == ref.getPixel(x, y)) { "Saved copy did not rotate the source pixels" }
            }
            tagged("share").performClick()
            selected("share")
            val send = requireNotNull(chooser?.getParcelableExtra<Intent>(Intent.EXTRA_INTENT))
            check(send.action == Intent.ACTION_SEND && send.type == "image/png")
            check(send.getParcelableExtra<Uri>(Intent.EXTRA_STREAM) == copy && send.clipData!!.getItemAt(0).uri == copy)
            check(send.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        }
        source.recycle()
        await("single preview after sharing") { frame("Selected photo") != null }
        runner.waitForIdleSync()
        // The edit test just displayed the platform’s short save confirmation over the action labels.
        android.os.SystemClock.sleep(2500)
        val screenshot = requireNotNull(runner.uiAutomation.takeScreenshot())
        try { requireNotNull(resolver.openOutputStream(file("Gallery-Actions.png", "image/png"))).use {
            check(screenshot.compress(Bitmap.CompressFormat.PNG, 100, it))
        } } finally { screenshot.recycle() }
        ui { gallery!!.finish() }
        runner.waitForIdleSync()
        val clip = file("Take-A.mp4", "video/mp4", "transition-test.mp4")
        val reference = file("Take-B.mp4", "video/mp4", "transition-test.mp4")
        root = open(clip)
        await("video playback ready") { (tagged("player") as PlayerView).player?.playbackState == Player.STATE_READY }
        ui {
            tagged("edit").performClick()
            check(edit?.getStringExtra("develop_uganda_edit_uri") == clip.toString())
            selected("edit")
            requestedReference = reference
            tagged("compare").performClick()
        }
        fun colorAt(label: String, blue: Boolean): Boolean {
            val image = frame(label) ?: return false
            val pixel = image.getPixel(image.width / 2, image.height / 2)
            return if (blue) Color.blue(pixel) > Color.red(pixel) + 80 else Color.red(pixel) > Color.blue(pixel) + 80
        }
        await("first video frames") { colorAt("Selected", false) && colorAt("Reference", false) }
        ui {
            selected("compare")
            val bar = tagged("time") as SeekBar
            check(bar.performAccessibilityAction(android.R.id.accessibilityActionSetProgress, Bundle().apply {
                putFloat(android.view.accessibility.AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE, 1700f)
            }))
        }
        await("matching later frames") { colorAt("Selected", true) && colorAt("Reference", true) }
    } finally {
        runner.removeMonitor(monitor)
        ui { gallery?.finish() }
        media.forEach { resolver.delete(it, null, null) }
    }
}
