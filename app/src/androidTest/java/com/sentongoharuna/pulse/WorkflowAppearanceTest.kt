package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.RippleDrawable
import android.os.SystemClock
import android.provider.MediaStore
import android.view.View
import android.view.ViewGroup
import android.view.inspector.WindowInspector
import android.widget.Button

internal fun saveWorkflowScreenshot(test: Instrumentation, context: Context, name: String,
                                    acceptFrame: (Bitmap) -> Boolean = { true }) {
    test.waitForIdleSync()
    val deadline = android.os.SystemClock.uptimeMillis() + 5000
    var bitmap = requireNotNull(test.uiAutomation.takeScreenshot())
    while (!acceptFrame(bitmap)) {
        bitmap.recycle()
        check(android.os.SystemClock.uptimeMillis() < deadline) { "Screen did not present $name" }
        android.os.SystemClock.sleep(100)
        bitmap = requireNotNull(test.uiAutomation.takeScreenshot())
    }
    val fields = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, "Workflow-$name.png")
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/develop.uganda")
        put(MediaStore.Images.Media.IS_PENDING, 1)
    }
    val resolver = context.contentResolver
    val target = requireNotNull(resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, fields))
    try {
        requireNotNull(resolver.openOutputStream(target)).use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        fields.clear()
        fields.put(MediaStore.Images.Media.IS_PENDING, 0)
        check(resolver.update(target, fields, null, null) == 1)
    } catch (e: Exception) {
        resolver.delete(target, null, null)
        throw e
    } finally { bitmap.recycle() }
}

internal fun checkWorkflowCoach(test: Instrumentation, app: Context) {
    val hub = test.startActivitySync(Intent(app, DevelopUgandaGeneralHubActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    fun buttons(view: View): List<Button> = when (view) {
        is Button -> listOf(view)
        is ViewGroup -> (0 until view.childCount).flatMap { buttons(view.getChildAt(it)) }
        else -> emptyList()
    }
    try {
        saveWorkflowScreenshot(test, app, "Reference")
        test.runOnMainSync { check(hub.window.decorView.findViewWithTag<View>("du.live.coach").performClick()) }
        test.waitForIdleSync()
        var guide: View? = null
        test.runOnMainSync {
            guide = WindowInspector.getGlobalWindowViews().firstNotNullOfOrNull { it.findViewWithTag<View>("du.coach.guide") }
            val actions = buttons(requireNotNull(guide))
            check(actions.any { it.text == "Guide" })
            check(actions.all { it.background is RippleDrawable })
            check(actions.first { it.text == "Tour" }.performClick())
        }
        SystemClock.sleep(220)
        saveWorkflowScreenshot(test, app, "Coach")
        test.runOnMainSync { check(buttons(requireNotNull(guide)).first { it.text == "Done" }.performClick()) }
    } finally { test.runOnMainSync { hub.finish() }; test.waitForIdleSync() }
}
