package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.media3.common.util.UnstableApi
import java.io.File
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

/** Generated timber and cage patterns followed by an identical cage with recognition switched off. */
@androidx.annotation.OptIn(UnstableApi::class)
internal fun checkConstructionExport(test: Instrumentation, app: Context) {
    val file = File(app.cacheDir, "construction-patterns.mp4")
    val source = MediaMetadataRetriever()
    val exported = MediaMetadataRetriever()
    try {
        test.context.assets.open(file.name).use { input -> file.outputStream().use(input::copyTo) }
        val clean = Uri.fromFile(file)
        val timeline = RecognitionTimeline().apply {
            start(RecognitionSetting("CONSTRUCTION", .3f))
            update(2_000_000, RecognitionSetting("OFF", .3f))
        }.finish()
        val take = DevelopUgandaFivemods9DualOutputExporter.TakeMetadata("CONSTRUCTION_FIXTURE", "MAIN", 0, "",
            null, null, null, null, null, null, null, false, recognition = timeline)
        val result = CompletableFuture<DevelopUgandaFivemods9DualOutputExporter.Outcome>()
        test.runOnMainSync { DevelopUgandaFivemods9DualOutputExporter(app, { false }, result::complete).enqueue(clean, take) }
        val saved = result.get(100, TimeUnit.SECONDS)
        source.setDataSource(app, clean)
        exported.setDataSource(app, requireNotNull(saved.recognitionUri) { saved.detail })
        DevelopUgandaTypedDetector(app).use { detector ->
            for ((index, expected) in listOf("TIMBER FORMWORK", "REBAR CAGE", "REBAR CAGE").withIndex()) {
                val timestamp = 500_000L + index * 1_000_000L
                val src = requireNotNull(source.getScaledFrameAtTime(timestamp, MediaMetadataRetriever.OPTION_CLOSEST, 512, 512))
                val dst = requireNotNull(exported.getFrameAtTime(timestamp, MediaMetadataRetriever.OPTION_CLOSEST))
                val mask = Bitmap.createBitmap(dst.width, dst.height, Bitmap.Config.ARGB_8888)
                try {
                    val seen = detector.detect(src, "CONSTRUCTION")
                    check(seen.isNotEmpty() && seen.all { it.label == expected }) { "Expected $expected at $timestamp, got $seen" }
                    RecognitionFrames().draw(Canvas(mask), seen, src.width, src.height)
                    var edges = 0
                    var letters = 0
                    for (y in 0 until dst.height) for (x in 0 until dst.width) {
                        val ref = mask.getPixel(x, y)
                        if (Color.alpha(ref) < 225) continue
                        val actual = dst.getPixel(x, y)
                        if (Color.green(ref) - Color.red(ref) > 90 && Color.green(actual) - Color.red(actual) > 65) edges++
                        if (Color.red(ref) > 235 && Color.red(actual) > 200 && Color.blue(actual) > 200) letters++
                    }
                    if (index < 2) check(edges > 70 && letters > 8) { "$expected has $edges edge pixels and $letters letter pixels" }
                    else check(edges < 10 && letters < 10) { "Construction marks persisted after Off: $edges, $letters" }
                } finally { src.recycle(); dst.recycle(); mask.recycle() }
            }
        }
    } finally { source.release(); exported.release(); file.delete() }
}
