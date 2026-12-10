package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import android.widget.TextView

internal fun checkHighlightFeedback(test: Instrumentation, app: Context) {
    val prior = ExposureSample.next("lens",100,17f,2f,40f,null)
    val steady = ExposureSample.next("lens",400,2f,2f,45f,prior)
    check(steady.warning && !ExposureSample.next("lens",800,1.4f,0f,0f,steady).warning)
    check(!ExposureSample.next("lens",3000,2f,0f,0f,prior).warning)
    check(!ExposureSample.next("other",500,2f,0f,0f,steady).warning)
    check(ExposureReadout("AE LOCKED",prior,true,true,false).label.contains("HIGH 17%"))
    check(!ExposureReadout("AE AUTO",prior,false,true,false).warning)
    val bitmap = Bitmap.createBitmap(320,180,Bitmap.Config.ARGB_8888)
    bitmap.eraseColor(Color.DKGRAY)
    android.graphics.Canvas(bitmap).drawRect(0f,0f,80f,180f,android.graphics.Paint().apply { color=Color.WHITE })
    val monitor = DevelopUgandaV255ProMonitorView(app)
    monitor.submitFrame(bitmap, "test")
    val until = SystemClock.elapsedRealtime()+4000
    while(monitor.exposureSample == null && SystemClock.elapsedRealtime()<until) SystemClock.sleep(50)
    val sample=requireNotNull(monitor.exposureSample)
    check(sample.warning && sample.bright in 24f..26f)
    bitmap.recycle()
}

internal fun checkExposureShortcut(test: Instrumentation, app: Context) {
    val old = CameraButtonSetup.get(app,CameraButtonSetup.Option.DOWN)
    val a = test.startActivitySync(Intent(app,DevelopUgandaAllProCameraActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as DevelopUgandaCameraActivity
    fun <T> ui(f:()->T):T {
        var r:Result<T>?=null
        test.runOnMainSync { r=runCatching(f) }
        return requireNotNull(r).getOrThrow()
    }
    fun await(label:String, timeoutMs:Long = 8500, check:()->Boolean) {
        val until=SystemClock.elapsedRealtime()+timeoutMs
        while(SystemClock.elapsedRealtime()<until) { if(ui(check)) return; SystemClock.sleep(100) }
        error("Timed out waiting for "+label+" · "+ui { a.exposureVerification() })
    }
    fun press() = ui {
        val t=SystemClock.uptimeMillis()
        for ((action, repeat) in listOf(KeyEvent.ACTION_DOWN to 0,KeyEvent.ACTION_DOWN to 1,KeyEvent.ACTION_UP to 0)) {
            check(a.dispatchKeyEvent(KeyEvent(t,SystemClock.uptimeMillis(),action,KeyEvent.KEYCODE_VOLUME_DOWN,repeat)))
        }
    }
    try {
        CameraButtonSetup.set(app,CameraButtonSetup.Option.DOWN,"Exposure lock")
        await("live metering", timeoutMs = 20000) { a.cameraExposureStatus().sample!=null && a.hasWindowFocus() }
        ui {
            val mode = a.proDials(3).first { it.name == "Capture mode" }
            val video = mode.values.indexOf("VIDEO")
            if (video >= 0 && mode.index != video) requireNotNull(mode.apply).invoke(video)
        }
        await("video ready") { a.recordingFormat() in listOf("SDR","HLG 10-bit","SDR fallback") && a.cameraExposureStatus().sample != null }
        ui { a.pressStudioRecord() }
        await("recording") { a.studioRecording() }
        val started = SystemClock.elapsedRealtime()
        val supported = ui { a.proDials(0).any { it.name == "Exposure lock" && it.values.contains("On") } }
        await("recording exposure telemetry") { a.hasWindowFocus() && a.cameraExposureStatus().sample != null && a.cameraExposureStatus().lock != "AE —" }
        val before=ui { a.cameraExposureStatus().lock }
        val evidence = mutableListOf("Before key: "+ui { a.exposureVerification() })
        press()
        if (supported && before=="AE AUTO") {
            await("camera request and readback") { a.cameraExposureStatus().lock in listOf("AE LOCKED","HOLD SENT","AE DECLINED") }
            val state = ui { a.cameraExposureStatus().lock }
            val reading = ui { a.exposureVerification() }
            if (state == "AE DECLINED") {
                check("writes=2" in reading && "request=false" in reading && "result=true" !in reading) { reading }
            } else check("request=true" in reading) { reading }
            if (state == "AE LOCKED") check("result=true" in reading || "AE state=3" in reading)
            evidence += "During recording: $reading"
            await("visible lock label") { a.window.decorView.findViewWithTag<TextView>("main_exposure_status").text.startsWith(state) }
            saveWorkflowScreenshot(test,app,"Exposure")
            if (state != "AE DECLINED") press()
            await("return to automatic exposure") { a.cameraExposureStatus().lock=="AE AUTO" && "request=false" in a.exposureVerification() }
            evidence += "Released: "+ui { a.exposureVerification() }
        } else {
            check(ui { a.cameraExposureStatus().lock != "AE LOCKED" || before=="AE LOCKED" })
            saveWorkflowScreenshot(test,app,"Exposure")
        }
        // Allow a decodable take and the normal shutter debounce when this lens has no hardware lock.
        SystemClock.sleep((1500 - (SystemClock.elapsedRealtime() - started)).coerceAtLeast(0))
        check(ui { a.studioRecording() })
        android.util.Log.i("DU_EXPOSURE", evidence.joinToString(" / "))
        ui { a.pressStudioRecord() }
        await("recording finalized") { !a.studioRecording() }
    } finally {
        CameraButtonSetup.set(app,CameraButtonSetup.Option.DOWN,old)
        ui { a.finish() }; test.waitForIdleSync()
    }
}
