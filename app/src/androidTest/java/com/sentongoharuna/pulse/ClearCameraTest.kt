package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.View
import android.widget.TextView
import androidx.media3.common.util.UnstableApi
import java.io.File
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import kotlin.math.abs

// Check the actual background on the live control, independently of the white caption.
internal fun checkCameraKeyFace(label:View,raised:Boolean) {
    val drawable=requireNotNull(label.background)
    val pixels=Bitmap.createBitmap(label.width,label.height,Bitmap.Config.ARGB_8888)
    val enabled=android.R.attr.state_enabled
    try {
        for (state in listOf(intArrayOf(enabled),intArrayOf(enabled,android.R.attr.state_pressed),
            intArrayOf(enabled,android.R.attr.state_selected))) {
            pixels.eraseColor(Color.TRANSPARENT)
            drawable.state=state
            drawable.draw(Canvas(pixels))
            val alpha=Color.alpha(pixels.getPixel(pixels.width/2,pixels.height/2))
            check(if(raised) alpha==255 else alpha==0) {
                "Camera control ${label.tag} raised=$raised state=${state.toList()} centre alpha=$alpha"
            }
        }
    } finally { drawable.state=label.drawableState;pixels.recycle() }
}

internal fun checkCameraControlSpace(test: Instrumentation, app: Context) {
    fun shell(s: String) = ParcelFileDescriptor.AutoCloseInputStream(test.uiAutomation.executeShellCommand(s))
        .bufferedReader().use { it.readText() }
    fun ui(action: () -> Unit) {
        var result: Result<Unit>? = null
        test.runOnMainSync { result = runCatching(action) }
        requireNotNull(result).getOrThrow()
    }
    val override = Regex("""Override size: (\d+x\d+)""").find(shell("wm size"))?.groupValues?.get(1)
    // Exercise the retained Classic focus launcher and its pinned tool.
    val main103=app.duSharedPreferences("main.quick14",0)
    val old103=main103.all["unified103"] as? Boolean
    main103.edit().putBoolean("unified103",false).commit()
    try {
        for ((name, size) in listOf("Phone" to "360x780", "Fold" to "900x1020")) {
            shell("wm size $size")
            SystemClock.sleep(400)
            val a = test.startActivitySync(Intent(app, DevelopUgandaAllProCameraActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as DevelopUgandaCameraActivity
            try {
                val host = a.window.decorView
                fun find(tag: String) = host.findViewWithTag<View>(tag)
                fun rect(tag: String) = requireNotNull(CameraControlSpace.rect(host, find(tag))) { "Missing $tag on $name" }
                fun separated(first: String, second: String) {
                    val aRect = rect(first); val bRect = rect(second)
                    check(!Rect.intersects(aRect, bRect)) { "$name: $first $aRect overlaps $second $bRect" }
                }
                test.waitForIdleSync(); SystemClock.sleep(850)
                ui { (find("viewfinder_controls") as ViewfinderControls).onFocusTap(host.height * .55f) }
                test.waitForIdleSync(); SystemClock.sleep(200)
                val hud = "f12_status_strip"; val q = "v287_main_q_button"; val lut = "develop_uganda_v235_live_grade_panel"
                ui {
                    val labels = listOf(q, lut).map { find(it) as TextView }
                    for (label in labels) {
                        check(!label.typeface.isBold && label.textSize >= 12.9f * label.resources.displayMetrics.scaledDensity)
                        check(label.lineHeight * 2 <= label.height && label.maxLines == 2)
                    }
                    for (label in labels + (find("camera_mode_settings") as TextView) + (find("f12_identity_badge") as TextView)) {
                        check(label.currentTextColor == Color.WHITE && label.shadowRadius == 0f)
                        val display = label.layout.text as? android.text.Spanned
                        check(display == null || display.getSpans(0, display.length, android.text.style.BackgroundColorSpan::class.java).isEmpty())
                        if (label in labels || label.tag == "camera_mode_settings") {
                            checkCameraKeyFace(label,raised=true)
                        }
                    }
                    val strip = find("fivemods_8_icon_strip") as android.view.ViewGroup
                    val modes = strip.getChildAt(1) as android.view.ViewGroup
                    for (i in 0 until modes.childCount) {
                        val tab = modes.getChildAt(i)
                        val visible = Rect()
                        check(tab.getLocalVisibleRect(visible) && visible.bottom >= tab.height - 1) {
                            "Bottom of mode ${tab.contentDescription} is clipped on $name: $visible"
                        }
                    }
                    separated(hud, "camera_mode_settings"); separated(hud, q); separated(hud, lut); separated(q, lut)
                    separated("numbered_tools_touch", lut); separated("numbered_tools_touch", hud)
                    check(find("numbered_tools_touch")!!.performClick())
                }
                test.waitForIdleSync(); SystemClock.sleep(220)
                ui {
                    val meter = "main_exposure_status"
                    check(rect(hud).contains(rect(meter))) { "Exposure meter escaped the status strip on $name" }
                    separated(meter, "camera_mode_settings")
                    for (tag in listOf(hud, q, lut, meter, "gi4_professional_record_tally")) separated("numbered_tools_panel", tag)
                    check(find("du.live.coach")?.isShown != true)
                    check(find("numbered_tools_coach")!!.isShown)
                    val row = find("numbered_tool_6") as TextView
                    check(row.text.toString().substringAfterLast('\n').isNotBlank() && '\n' in row.text)
                    if (name == "Fold") check(rect("numbered_tools_panel").width() < host.width / 2)
                }
                saveWorkflowScreenshot(test, app, "Clear$name")
                fun customizeScope(show: Boolean) {
                    ui { check(find("numbered_tools_customize")!!.performClick()) }
                    test.waitForIdleSync()
                    ui {
                        val row = android.view.inspector.WindowInspector.getGlobalWindowViews().asReversed()
                            .firstNotNullOf { it.findViewWithTag<View>("tools.show.3") }
                        check(row.performClick())
                        check(row.rootView.findViewById<android.widget.Button>(android.R.id.button2).performClick())
                    }
                    test.waitForIdleSync()
                    ui { check(find("numbered_tool_3")!!.isShown == show) }
                }
                customizeScope(false)
                customizeScope(true)
                ui {
                    check(find("tool_group_TRACKING")!!.performClick())
                    for (i in 1..12) check(find("numbered_tool_$i")!!.isShown == (i in 4..7))
                    check(find("numbered_tool_6")!!.performClick())
                    a.onBackPressedDispatcher.onBackPressed()
                    check(find("tool_group_TRACKING")!!.isSelected)
                    check(find("tool_group_CAPTURE")!!.performClick())
                    for (i in 1..12) check(find("numbered_tool_$i")!!.isShown == (i in listOf(8, 9, 11, 12)))
                }
                saveWorkflowScreenshot(test, app, "CaptureTools$name")
                ui { check(find("tool_group_ALL")!!.performClick()) }
                ui {
                    check(find("numbered_tool_6")!!.performClick())
                    val firstTitle = (find("numbered_tool_back") as TextView).text.toString()
                    check(find("numbered_tool_back")!!.performClick())
                    check(find("numbered_tools_resume")!!.performClick())
                    check((find("numbered_tool_back") as TextView).text.toString() == firstTitle)
                    val pin = requireNotNull(find("numbered_tool_pin"))
                    check(pin.performClick() && pin.isSelected)
                    check(find("numbered_tool_back")!!.performClick())
                    check(find("tool_group_CAPTURE")!!.performClick())
                    check(find("numbered_tools_pinned")!!.isShown)
                }
                saveWorkflowScreenshot(test, app, "PinnedTool$name")
                ui {
                    check(find("numbered_tools_pinned")!!.performClick())
                    check(find("numbered_tool_back")!!.performClick())
                    check(find("numbered_tools_close")!!.performClick())
                    (find("viewfinder_controls") as ViewfinderControls).onFocusTap(host.height * .55f)
                    val launcher = requireNotNull(find("numbered_tools_touch"))
                    check(launcher.isLongClickable && launcher.contentDescription.contains("Subject Recognition", true))
                }
                saveWorkflowScreenshot(test, app, "QuickPin$name")
                ui {
                    check(find("numbered_tools_touch")!!.performLongClick())
                    check((find("numbered_tool_back") as TextView).text.contains("Subject Recognition", true))
                    val unpin = requireNotNull(find("numbered_tool_pin"))
                    check(unpin.isSelected && unpin.performClick() && !unpin.isSelected)
                    check(find("numbered_tool_back")!!.performClick())
                    check(find("numbered_tools_pinned") == null)
                    check(find("numbered_tools_close")!!.performClick())
                    val strip = find("fivemods_8_icon_strip") as android.view.ViewGroup
                    val tabs = strip.getChildAt(1) as android.view.ViewGroup
                    check(tabs.getChildAt(0).performLongClick())
                }
                test.waitForIdleSync()
                ui {
                    val choices = android.view.inspector.WindowInspector.getGlobalWindowViews().asReversed()
                        .firstNotNullOf { it.findViewById<android.widget.ListView>(androidx.appcompat.R.id.select_dialog_listview) }
                    check(choices.count == 5 && choices.checkedItemPosition == 0)
                    check(choices.getItemAtPosition(4).toString().contains("interview", true))
                }
                saveWorkflowScreenshot(test, app, "ModeChooser$name")
                ui {
                    val dialog = android.view.inspector.WindowInspector.getGlobalWindowViews().asReversed()
                        .first { it.findViewById<View>(androidx.appcompat.R.id.select_dialog_listview) != null }
                    check(dialog.findViewById<View>(android.R.id.button2).performClick())
                }
            } finally { ui { a.finish() }; test.waitForIdleSync() }
        }
    } finally {
        main103.edit().apply{if(old103==null)remove("unified103")else putBoolean("unified103",old103)}.commit()
        shell("wm size " + (override ?: "reset")); SystemClock.sleep(450) }
}

/** A pedestrian crosses two others while the background pans, then all subjects leave. */
@androidx.annotation.OptIn(UnstableApi::class)
internal fun checkMovingRecognition(test: Instrumentation, app: Context) {
    val zone=RecognitionSceneLog()
    fun tracked(x:Int)=DevelopUgandaTypedDetector.Subject("BOX",android.graphics.Rect(x,40,x+15,55),.88f,"BOX")
    zone.update(0,listOf(tracked(15)),100,100,"ZONE")
    val stable=zone.ids().single()
    zone.update(200,listOf(tracked(24)),100,100,"ZONE")
    check(zone.ids().single()==stable && zone.events().any{it.kind=="ENTRY"})
    for((time,x) in listOf(400L to 36,600L to 48,800L to 60,1000L to 72))
        zone.update(time,listOf(tracked(x)),100,100,"ZONE")
    check(zone.ids().single()==stable && zone.events().any{it.kind=="EXIT"})
    val source = File(app.cacheDir, "moving-recognition-source.mp4")
    try {
        test.context.assets.open("recognition-crossing.mp4").use { input -> source.outputStream().use(input::copyTo) }
        val clean = Uri.fromFile(source)
        val timeline = listOf(RecognitionCue(0, "AUTO TYPE", .3f))
        val take = DevelopUgandaFivemods9DualOutputExporter.TakeMetadata("MOVING_RECOGNITION_FIXTURE", "MAIN", 0, "",
            null, null, null, null, null, null, null, false, recognition = timeline)
        val saved = CompletableFuture<DevelopUgandaFivemods9DualOutputExporter.Outcome>()
        test.runOnMainSync { DevelopUgandaFivemods9DualOutputExporter(app, { false }, saved::complete).enqueue(clean, take) }
        val outcome = saved.get(100, TimeUnit.SECONDS)
        val boxes = requireNotNull(outcome.recognitionUri) { outcome.detail }
        val brand = requireNotNull(outcome.brandUri) { outcome.detail }
        check(boxes != brand && boxes != clean && brand != clean)
        val original = MediaMetadataRetriever()
        val labeled = MediaMetadataRetriever()
        val branded = MediaMetadataRetriever()
        try {
            original.setDataSource(app, clean); labeled.setDataSource(app, boxes); branded.setDataSource(app, brand)
            DevelopUgandaTypedDetector(app).use { detector ->
                val positions = mutableListOf<List<Int>>()
                for (time in listOf(400000L, 1300000L, 1900000L, 4200000L)) {
                    val frame = requireNotNull(original.getScaledFrameAtTime(time, MediaMetadataRetriever.OPTION_CLOSEST, 512, 512)).copy(Bitmap.Config.ARGB_8888, false)
                    val tagged = requireNotNull(labeled.getFrameAtTime(time, MediaMetadataRetriever.OPTION_CLOSEST))
                    if(time==400000L){
                        saveCommittedFrame57(app,"Camera65Tool06Clean",frame.copy(Bitmap.Config.ARGB_8888, false))
                        saveCommittedFrame57(app,"Camera65Tool06Annotated",tagged.copy(Bitmap.Config.ARGB_8888, false))
                    }
                    // MediaPipe owns and closes its input. Keep the original pixels for the export comparison.
                    val subjects = detector.detect(frame.copy(Bitmap.Config.ARGB_8888, false))
                    val mask = Bitmap.createBitmap(tagged.width, tagged.height, Bitmap.Config.ARGB_8888)
                    RecognitionFrames().draw(Canvas(mask), subjects, frame.width, frame.height)
                    var edge = 0; var ink = 0; var blankError = 0L; var leftoverEdges = 0
                    for (y in 0 until tagged.height) for (x in 0 until tagged.width) {
                        val expected = mask.getPixel(x, y); val actual = tagged.getPixel(x, y)
                        if (Color.alpha(expected) > 225 &&
                            abs(Color.red(expected)-Color.red(actual))+
                            abs(Color.green(expected)-Color.green(actual))+
                            abs(Color.blue(expected)-Color.blue(actual)) < 150) edge++
                        if (Color.alpha(expected) > 225 && Color.red(expected) > 235 && Color.red(actual) > 185 && Color.blue(actual) > 185) ink++
                        // The scene panel may choose any corner. Compare the clear middle band
                        // when checking that a departed person's old box was not retained.
                        if (subjects.isEmpty() && y > tagged.height * .30f && y < tagged.height * .70f) {
                            val baseline = frame.getPixel(x * frame.width / tagged.width, y * frame.height / tagged.height)
                            blankError += abs(Color.red(actual) - Color.red(baseline))
                            if (kotlin.math.abs(x-tagged.width/2)>5 && Color.green(actual) - Color.red(actual) > 60 &&
                                Color.green(baseline) - Color.red(baseline) < 45) leftoverEdges++
                        }
                    }
                    if (time < 4000000) {
                        val people = subjects.filter { it.label == "PERSON" }
                        check(people.isNotEmpty() && edge > 80 && ink > 8) { "Motion at $time: ${people.size} people, $edge edges, $ink letters" }
                        positions.add(people.map { it.bounds.centerX() })
                    } else {
                        check(subjects.isEmpty() && leftoverEdges < 8 && blankError < tagged.width.toLong()*tagged.height*5) { "Stale subject boxes after people left" }
                        val identity = requireNotNull(branded.getFrameAtTime(time, MediaMetadataRetriever.OPTION_CLOSEST))
                        var marked = 0
                        for (y in 0 until tagged.height step 2) for (x in 0 until tagged.width step 2)
                            if (abs(Color.red(identity.getPixel(x,y))-Color.red(tagged.getPixel(x,y))) > 35) marked++
                        check(marked > 80) { "Branded and boxes-only frames look identical" }
                        identity.recycle()
                    }
                    mask.recycle(); tagged.recycle(); frame.recycle()
                }
                check(positions.distinct().size >= 2)
                val events=RecognitionEventArchive.read(app,clean)
                check(events.any{it.kind=="APPEAR" && it.description.contains("PERSON")}){
                    "Missing observed person entry: ${events.take(12)}"
                }
                val csv=RecognitionEventArchive.csv(app,clean).readText()
                check(csv.startsWith("elapsed_ms,video_timestamp,category") && csv.contains("PERSON"))
                check(Tool06Report65.accuracy(app,clean,events).contains("not evaluated"))
                Tool06Review64.sample(app,clean,"road crossing fixture","PERSON=2")
                check(Tool06Report65.accuracy(app,clean,events).contains("PERSON:"))
                val report=Tool06Report65.pdf(app,clean,events)
                check(report.length()>500L)
            }
        } finally { original.release(); labeled.release(); branded.release() }
    } finally { source.delete() }
}
