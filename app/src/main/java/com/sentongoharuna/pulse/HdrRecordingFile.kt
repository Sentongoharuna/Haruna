package com.sentongoharuna.pulse

import android.content.Context
import android.net.Uri
import com.arthenica.ffmpegkit.FFmpegKitConfig
import com.arthenica.ffmpegkit.FFprobeKit
import org.json.JSONObject

/** Inspects the encoded video stream. A recording preference is never evidence about a file. */
internal object HdrRecordingFile {
    private val planar = Regex("""(?:yuva?(?:420|422|444|440|411|410)p|gbrap?|gray)(9|10|12|14|16)(?:le|be)""")
    private val packed = Regex("""p[024](10|12|16)(?:le|be)""")
    private val eight = Regex("""(?:yuvj?(?:420|422|444|440|411|410)p|yuva(?:420|422|444)p|nv12|nv21|gray|gbrp|rgb24|bgr24|rgba|bgra|argb|abgr|yuyv422|uyvy422)""")
    const val unavailable = "Video format unavailable"

    fun describe(video: JSONObject): String {
        val pixel = video.optString("pix_fmt")
        val bits = when {
            eight.matches(pixel) -> 8
            else -> (planar.matchEntire(pixel) ?: packed.matchEntire(pixel))?.groupValues?.get(1)?.toInt()
                ?: video.optInt("bits_per_raw_sample").takeIf { it in 8..16 }
        }
        val transfer = when (val t = video.optString("color_transfer")) {
            "arib-std-b67" -> "HLG"
            "smpte2084" -> "PQ"
            "bt709" -> "SDR (BT.709)"
            "smpte170m", "bt470bg", "bt470m", "smpte240m", "iec61966-2-1", "gamma22", "gamma28" -> "SDR ($t)"
            "", "unknown", "unspecified", "reserved" -> "Transfer unspecified"
            else -> "Transfer $t"
        }
        val primaries = when (val p = video.optString("color_primaries")) {
            "bt2020" -> "BT.2020"
            "bt709" -> "BT.709"
            "", "unknown", "unspecified", "reserved" -> "Primaries unspecified"
            else -> p
        }
        val label = if (transfer in listOf("HLG", "PQ") && bits != null && bits >= 10 && primaries == "BT.2020")
            "$transfer HDR" else transfer
        return "$label · " + (bits?.let { "$it-bit" } ?: "Bit depth unknown") + " · $primaries"
    }

    fun inspect(context: Context, uri: Uri): String = runCatching {
        val source = when (uri.scheme) {
            "content" -> FFmpegKitConfig.getSafParameterForRead(context, uri)
            "file" -> requireNotNull(uri.path)
            else -> return unavailable
        }
        val streams = FFprobeKit.getMediaInformation(source).mediaInformation?.streams.orEmpty()
        val video = streams.firstOrNull { it.type == "video" && it.allProperties.optJSONObject("disposition")?.optInt("attached_pic") != 1 }
        video?.let { describe(it.allProperties) } ?: unavailable
    }.getOrDefault(unavailable)
}
