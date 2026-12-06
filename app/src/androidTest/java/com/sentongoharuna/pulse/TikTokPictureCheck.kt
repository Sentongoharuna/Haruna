package com.sentongoharuna.pulse

import android.app.Instrumentation
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Range
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Brightness
import androidx.media3.transformer.*
import java.io.File
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import kotlin.math.*

@androidx.annotation.OptIn(UnstableApi::class)
internal fun checkTikTokPicture(test: Instrumentation, context: Context) {
    require(TikTokPicture.portraitRaster(1920, 1080, 90))
    require(TikTokPicture.portraitRaster(1080, 1920, 0))
    require(!TikTokPicture.portraitRaster(1920, 1080, 0))
    val ranges = listOf(Range(15, 30), Range(30, 30), Range(30, 60))
    require(TikTokPicture.captureRange(ranges, 30) == Range(30, 30))
    require(TikTokPicture.captureRange(ranges.take(2), 60) == Range(30, 30))
    require(TikTokPicture.captureRange(ranges, 60) == Range(30, 60))
    require(TikTokPicture.captureRange(emptyList(), 60) == null)
    val dir = File(context.cacheDir, "tiktok-picture-test").apply { mkdirs() }
    val w = 320
    val h = 480
    fun encode(input: File, output: File, detail: Boolean, bitrate: Int) {
        val media = MediaItem.Builder().setUri(Uri.fromFile(input))
        if (input.extension == "png") media.setImageDurationMs(1000L)
        // A nonzero common adjustment forces decoding and encoding on both sides of the comparison.
        val effects = mutableListOf<androidx.media3.common.Effect>(Brightness(0.0001f))
        if (detail) effects += TikTokTextureEffect(flowerColour = true)
        val item = EditedMediaItem.Builder(media.build()).setFrameRate(30)
            .setEffects(Effects(emptyList(), effects)).build()
        val done = CompletableFuture<Unit>()
        test.runOnMainSync {
            val encoder = DefaultEncoderFactory.Builder(context).setRequestedVideoEncoderSettings(
                VideoEncoderSettings.Builder().setBitrate(bitrate).build()).build()
            Transformer.Builder(context).setVideoMimeType(MimeTypes.VIDEO_H264).setEncoderFactory(encoder)
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(c: Composition, r: ExportResult) { done.complete(Unit) }
                    override fun onError(c: Composition, r: ExportResult, e: ExportException) { done.completeExceptionally(e) }
                }).build().start(item, output.path)
        }
        done.get(23, TimeUnit.SECONDS)
    }
    fun decodedDetail(file: File): Pair<Double, Int> {
        val reader = MediaMetadataRetriever()
        try {
            reader.setDataSource(file.path)
            val frame = requireNotNull(reader.getFrameAtTime(500_000, MediaMetadataRetriever.OPTION_CLOSEST))
            try {
                val values = (32 until 288).map { x -> Color.green(frame.getPixel(x, 230)).toDouble() }
                val mean = values.average()
                val flat = (32 until 288).map { x -> Color.green(frame.getPixel(x, 36)) }
                require(flat.max() - flat.min() <= 5) { "Flat patch acquired texture" }
                val leaf = frame.getPixel(80, 420)
                return sqrt(values.sumOf { (it - mean).pow(2) } / values.size) to
                    (Color.green(leaf) - Color.red(leaf))
            } finally { frame.recycle() }
        } finally { reader.release() }
    }
    try {
        val source = File(dir, "ridges.png")
        val photo = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(w * h) { i ->
            val x = i % w
            val value = if (i / w < 96) 128 else (128 + 19 * sin(x * 2.0 * PI / 6)).roundToInt()
            if (i / w > 360) Color.rgb(80, 155, 74) else Color.rgb(value, value, value)
        }
        photo.setPixels(pixels, 0, w, 0, 0, w, h)
        source.outputStream().use { photo.compress(Bitmap.CompressFormat.PNG, 100, it) }
        photo.recycle()
        val scores = listOf(false, true).map { detail ->
            val master = File(dir, "master-$detail.mp4")
            val posted = File(dir, "second-$detail.mp4")
            encode(source, master, detail, 2_000_000)
            encode(master, posted, false, 500_000)
            val measured = requireNotNull(TikTokPicture.savedFps(context, Uri.fromFile(posted)))
            require(measured in 29.0..31.0) { "Saved video measured $measured fps" }
            decodedDetail(posted)
        }
        android.util.Log.i("DU_TIKTOK_TEST", "Twice-encoded texture contrast: $scores")
        require(scores[1].second > scores[0].second + 2) { "Leaf chroma baseline / flower: $scores" }
        require(scores[1].first > scores[0].first + 0.3) { "Twice-encoded groove contrast baseline / detail: $scores" }
    } finally { dir.deleteRecursively() }
}
