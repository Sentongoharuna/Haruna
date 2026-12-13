package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.camera.view.PreviewView
import androidx.core.view.doOnPreDraw
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

internal fun checkCameraOutlines(test: Instrumentation, app: Context) {
    val camera = test.startActivitySync(Intent(app, DevelopUgandaAllProCameraActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as DevelopUgandaCameraActivity
    fun ui(body: () -> Unit) {
        var result: Result<Unit>? = null
        test.runOnMainSync { result = runCatching(body) }
        requireNotNull(result).getOrThrow()
    }
    try {
        // The startup shell is intentionally replaced by setContentView after first draw.
        // Attach the controlled light pattern to the final window or its views become detached.
        GuideChecks(test,app).waitFor("Camera deck before testing outlines") {
            camera.window.decorView.findViewWithTag<View>("fivemods_8_icon_strip")?.isShown==true
        }
        lateinit var scene: FrameLayout
        lateinit var preview: PreviewView
        lateinit var left: Button
        lateinit var right: Button
        lateinit var modes: View
        lateinit var sampler: CameraOutlineSampler
        val fixtureReady = CountDownLatch(1)
        var clicks = 0
        ui {
            scene = FrameLayout(camera)
            preview = PreviewView(camera)
            sampler = CameraOutlineSampler(preview)
            left = Button(camera)
            right = Button(camera)
            val content = camera.findViewById<FrameLayout>(android.R.id.content)
            content.addView(scene, FrameLayout.LayoutParams(-1, -1))
            scene.addView(preview, FrameLayout.LayoutParams(-1, -1))
            scene.addView(LinearLayout(camera).apply {
                for (button in listOf(left, right)) {
                    button.text = "Settings"
                    DevelopUgandaBroadcastPresentation.workflowAction(button)
                    button.setOnClickListener { clicks++ }
                    addView(button, LinearLayout.LayoutParams(0, -2, 1f))
                }
            }, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER))
            modes = DevelopUgandaCameraModeNavigator.create(camera, DevelopUgandaCameraPage.MAIN,
                { (it * camera.resources.displayMetrics.density).toInt() }, { false }, {})
            scene.addView(modes, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM))
            scene.doOnPreDraw { fixtureReady.countDown() }
        }
        check(fixtureReady.await(15, TimeUnit.SECONDS)) { "Camera outline fixture did not reach its first draw" }
        ui {
            val frame = Bitmap.createBitmap(48, 48, Bitmap.Config.ARGB_8888)
            val row = (modes as ViewGroup).getChildAt(1) as ViewGroup
            val first = row.getChildAt(0)
            val last = row.getChildAt(4)
            val size = listOf(left.left, left.top, left.width, left.height, first.width, last.left)
            fun feed(a: Int, b: Int) {
                frame.eraseColor(Color.rgb(a, a, a))
                Canvas(frame).drawRect(24f, 0f, 48f, 48f, Paint().apply { color = Color.rgb(b, b, b) })
                sampler.update(frame, preview)
            }
            fun renderedEdge(view: View): Int {
                val image = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
                view.draw(Canvas(image))
                var dark = 0
                for (x in image.width/8 until image.width*7/8) for (y in image.height/4 until image.height*3/4) {
                    val px = image.getPixel(x, y)
                    if (Color.alpha(px) > 170 && Color.red(px) < 60) dark++
                }
                image.recycle()
                return dark
            }
            check(preview.isAttachedToWindow && first.isShown && last.isShown)
            feed(235, 18)
            check(CameraControlInk.edge(first) == ControlOutline.DARK && CameraControlInk.edge(last) == ControlOutline.LIGHT) {
                "Preview ${preview.width}×${preview.height}, first ${first.width}px ${CameraControlInk.edge(first)}, last ${last.width}px ${CameraControlInk.edge(last)}"
            }
            val darkText = renderedEdge(left)
            val darkIcon = renderedEdge(first)
            feed(123, 123)
            feed(18, 235)
            val lightText = renderedEdge(left)
            val lightIcon = renderedEdge(first)
            check(darkText == lightText && darkIcon > lightIcon + 4) {
                "Rendered dark pixels: text $darkText/$lightText, glyph $darkIcon/$lightIcon"
            }
            check(listOf(left, right).all {
                it.currentTextColor == Color.WHITE && !it.typeface.isBold && it.shadowRadius == 0f
            })
            check(size == listOf(left.left, left.top, left.width, left.height, first.width, last.left))
            check(left.performClick() && clicks == 1)
            frame.recycle()
        }
    } finally {
        ui { camera.finish() }
        test.waitForIdleSync()
    }
}
