package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inspector.WindowInspector
import android.widget.TextView
import androidx.media3.common.util.UnstableApi
import java.io.File
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

internal fun checkButtonAssignments(test: Instrumentation, app: Context) {
    val prior = CameraButtonSetup.Option.entries.associateWith { CameraButtonSetup.get(app,it) }
    val activity = test.startActivitySync(Intent(app,DevelopUgandaAllProCameraActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as DevelopUgandaCameraActivity
    fun ui(run: () -> Unit) {
        var result: Result<Unit>? = null
        test.runOnMainSync { result=runCatching(run) }; requireNotNull(result).getOrThrow()
    }
    fun tagged(tag: String) = WindowInspector.getGlobalWindowViews().firstNotNullOfOrNull { it.findViewWithTag<View>(tag) }
    fun all(v: View): Sequence<View> = sequence { yield(v); if(v is ViewGroup) for(i in 0 until v.childCount) yieldAll(all(v.getChildAt(i))) }
    fun text(name: String): TextView = WindowInspector.getGlobalWindowViews().asReversed().asSequence().flatMap(::all)
        .filterIsInstance<TextView>().first { it.isShown && it.text.toString()==name }
    fun keys(code: Int) {
        val t=SystemClock.uptimeMillis()
        check(activity.dispatchKeyEvent(KeyEvent(t,t,KeyEvent.ACTION_DOWN,code,0)))
        check(activity.dispatchKeyEvent(KeyEvent(t,t+5,KeyEvent.ACTION_DOWN,code,1)))
        check(activity.dispatchKeyEvent(KeyEvent(t,t+20,KeyEvent.ACTION_UP,code,0)))
    }
    try {
        test.waitForIdleSync(); SystemClock.sleep(700)
        ui { tagged("camera_mode_settings")!!.performClick() }
        test.waitForIdleSync()
        ui { tagged("settings_camera_buttons")!!.performClick() }
        test.waitForIdleSync()
        ui { check(tagged("button_setup_UP")!!.performClick()) }
        test.waitForIdleSync()
        ui {
            val choice=text("Tools 1–12")
            val list=choice.parent as android.widget.AbsListView
            check(list.performItemClick(choice,list.getPositionForView(choice),list.getPositionForView(choice).toLong()))
        }
        test.waitForIdleSync()
        check(CameraButtonSetup.volume(app,KeyEvent.KEYCODE_VOLUME_UP)=="Tools 1–12")
        ui { tagged("button_setup_LOOK")!!.performClick() }
        test.waitForIdleSync()
        ui {
            val choice=text("Outdoor"); val list=choice.parent as android.widget.AbsListView
            list.performItemClick(choice,list.getPositionForView(choice),list.getPositionForView(choice).toLong())
        }
        test.waitForIdleSync()
        check(CameraButtonSetup.get(app,CameraButtonSetup.Option.LOOK)=="Outdoor")
        // Wait for the coach to attach to the foreground dialog, then check its real touch rectangle.
        val until = SystemClock.uptimeMillis() + 4000
        var positioned = false
        while (SystemClock.uptimeMillis() < until && !positioned) {
            ui {
                val panel = requireNotNull(tagged("button_setup_UP")).rootView
                val help = panel.findViewWithTag<View>("du.live.coach") ?: return@ui
                val helpBounds = Rect()
                if (!help.getGlobalVisibleRect(helpBounds)) return@ui
                val controls = all(panel).filterIsInstance<TextView>().filter {
                    it !== help && it.isShown && (it.isClickable || it.id == androidx.appcompat.R.id.alertTitle)
                }
                for (control in controls) {
                    val bounds = Rect()
                    if (control.getGlobalVisibleRect(bounds)) check(!Rect.intersects(bounds,helpBounds)) {
                        "Coach overlaps ${control.text}: $bounds, $helpBounds"
                    }
                }
                positioned = true
            }
            if (!positioned) SystemClock.sleep(100)
        }
        check(positioned) { "Live Coach did not find the dialog title" }
        saveWorkflowScreenshot(test,app,"CameraButtons")
        ui { text("Done").performClick() }
        test.waitForIdleSync(); SystemClock.sleep(300)
        ui {
            CameraButtonSetup.set(app,CameraButtonSetup.Option.EDGE,"Right")
            keys(KeyEvent.KEYCODE_VOLUME_UP)
            check(tagged("numbered_tool_1")?.isShown==true)
            activity.closeCameraTools()
            CameraButtonSetup.set(app,CameraButtonSetup.Option.DOWN,"Clear view")
            keys(KeyEvent.KEYCODE_VOLUME_DOWN)
            check(tagged("studio_clear_controls")?.isShown==true)
            keys(KeyEvent.KEYCODE_VOLUME_DOWN)
            check(tagged("studio_clear_controls")?.isShown!=true)
        }
    } finally { prior.forEach { (k,v)->CameraButtonSetup.set(app,k,v) }; ui { activity.finish() };test.waitForIdleSync() }
}

@androidx.annotation.OptIn(UnstableApi::class)
internal fun checkParticipantExport(test: Instrumentation, app: Context) {
    val clip=File(app.cacheDir,"participants-test.mp4")
    val source=MediaMetadataRetriever(); val output=MediaMetadataRetriever()
    val id=UUID.randomUUID().toString()
    try {
        test.context.assets.open("participant-check.mp4").use { input -> clip.outputStream().use(input::copyTo) }
        source.setDataSource(clip.path)
        fun original(t: Long)=requireNotNull(source.getScaledFrameAtTime(t,MediaMetadataRetriever.OPTION_CLOSEST,512,512))
        val training=original(333333)
        val sample=try { ParticipantFaces(app).use { it.samples(training).single() } } finally { training.recycle() }
        val participant=Participant(id,"Studio guest",sample.vector)
        ParticipantRoster.add(app,participant)
        check(id !in ParticipantRoster.exportIds(app))
        val card=ParticipantRoster.card(participant)
        val invited=ParticipantRoster.readCard(card.bytes,card.code)
        check(invited.name==participant.name && !invited.export && invited.expires>System.currentTimeMillis())
        check(runCatching { ParticipantRoster.readCard(card.bytes,"AAAAAAAAAAAAAAAAAAAAAA") }.isFailure)
        check(runCatching { ParticipantRoster.readCard(card.bytes,card.code,invited.expires+1) }.isFailure)
        check(ParticipantRoster.match(sample.vector,listOf(participant,participant.copy(id="duplicate")))==null)
        val timeline=RecognitionTimeline()
        timeline.start(RecognitionSetting(ParticipantRoster.MODE,.30f,ParticipantRoster.exportIds(app)))
        check(timeline.finish().isEmpty())
        ParticipantRoster.setExport(app,id,true)
        timeline.update(0,RecognitionSetting(ParticipantRoster.MODE,.30f,ParticipantRoster.exportIds(app)))
        timeline.update(3_000_000,RecognitionSetting("OFF",.30f))
        val take=DevelopUgandaFivemods9DualOutputExporter.TakeMetadata("PARTICIPANT_CHECK","MAIN",0,"",null,null,null,null,null,null,null,false,recognition=timeline.finish())
        val outcome=CompletableFuture<DevelopUgandaFivemods9DualOutputExporter.Outcome>()
        test.runOnMainSync { DevelopUgandaFivemods9DualOutputExporter(app,{false},outcome::complete).enqueue(Uri.fromFile(clip),take) }
        val saved=outcome.get(140,TimeUnit.SECONDS)
        output.setDataSource(app,requireNotNull(saved.recognitionUri) { saved.detail })
        DevelopUgandaTypedDetector(app).use { detector ->
            for(index in 0..3) {
                val t=500000L+index*1000000L;val src=original(t)
                val dst=requireNotNull(output.getFrameAtTime(t,MediaMetadataRetriever.OPTION_CLOSEST))
                val subjects=detector.detect(src,ParticipantRoster.MODE,listOf(id))
                check(if(index==1) subjects.isEmpty() else subjects.singleOrNull()?.label=="≈ Studio guest") { "Match at $t: $subjects" }
                val mask=Bitmap.createBitmap(dst.width,dst.height,Bitmap.Config.ARGB_8888)
                RecognitionFrames().draw(Canvas(mask),subjects,src.width,src.height)
                var edge=0;var letters=0;var unexpected=0
                for(y in 0 until dst.height) for(x in 0 until dst.width) {
                    val m=mask.getPixel(x,y);val seen=dst.getPixel(x,y)
                    val baseline=src.getPixel(x*src.width/dst.width,y*src.height/dst.height)
                    val green=Color.green(seen)-Color.red(seen)>65 && Color.green(seen)>175
                    if(Color.alpha(m)>230 && Color.green(m)-Color.red(m)>90 && green) edge++
                    if(Color.alpha(m)>230 && Color.red(m)>235 && Color.red(seen)>205 && Color.blue(seen)>205) letters++
                    if(green && Color.green(baseline)-Color.red(baseline)<30) unexpected++
                }
                if(index==0 || index==2) check(edge>70 && letters>5) { "Missing name or box at $t: $edge $letters" }
                else check(unexpected<28) { "Stale marks at $t: $unexpected" }
                src.recycle();dst.recycle();mask.recycle()
            }
        }
        ParticipantRoster.remove(app,id)
        check(ParticipantRoster.all(app).none { it.id==id })
    } finally { if (ParticipantRoster.all(app).any { it.id==id }) ParticipantRoster.remove(app,id);source.release();output.release();clip.delete() }
}
