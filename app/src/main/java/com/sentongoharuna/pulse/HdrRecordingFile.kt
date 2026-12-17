package com.sentongoharuna.pulse

import android.content.Context
import android.net.Uri
import android.media.MediaExtractor
import android.media.MediaFormat
import androidx.media3.common.C
import androidx.media3.container.NalUnitUtil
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
            "sdr" -> "SDR"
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

    private data class StreamColor(val bits: Int, val transfer: Int, val primaries: Int)

    // An MP4 sample entry may omit colr while the encoded pictures carry their own VUI.
    private fun readStreamColor(context: Context, uri: Uri, index: Int, codec: String): StreamColor? {
        val extractor = MediaExtractor()
        return try {
            extractor.setDataSource(context, uri, null)
            if (index !in 0 until extractor.trackCount) return null
            val format = extractor.getTrackFormat(index)
            val hevc = when (format.getString(MediaFormat.KEY_MIME)) {
                "video/hevc" -> if (codec == "hevc") true else return null
                "video/avc" -> if (codec == "h264") false else return null
                else -> return null
            }
            val buffer = format.getByteBuffer("csd-0")?.duplicate() ?: return null
            if (buffer.remaining() !in 4..1048576) return null
            val data = ByteArray(buffer.remaining()).also { buffer.get(it) }
            val prefixFlags = BooleanArray(3)
            var from = 0
            while (from < data.size - 3) {
                val prefix = NalUnitUtil.findNalUnit(data, from, data.size, prefixFlags)
                val header = prefix + 3
                if (header >= data.size) break
                val end = NalUnitUtil.findNalUnit(data, header + 1, data.size, prefixFlags)
                if (hevc && ((data[header].toInt() and 126) shr 1) == 33) {
                    val sps = NalUnitUtil.parseH265SpsNalUnit(data, header, end, null)
                    return StreamColor(sps.bitDepthLumaMinus8 + 8, sps.colorTransfer, sps.colorSpace)
                }
                if (!hevc && (data[header].toInt() and 31) == 7) {
                    val sps = NalUnitUtil.parseSpsNalUnit(data, header, end)
                    return StreamColor(sps.bitDepthLumaMinus8 + 8, sps.colorTransfer, sps.colorSpace)
                }
                from = end
            }
            null
        } catch (_: Exception) { null } finally { extractor.release() }
    }

    fun inspect(context: Context, uri: Uri, strict46:Boolean=false): String = runCatching {
        val source = when (uri.scheme) {
            "content" -> FFmpegKitConfig.getSafParameterForRead(context, uri)
            "file" -> requireNotNull(uri.path)
            else -> return unavailable
        }
        val streams = FFprobeKit.getMediaInformation(source).mediaInformation?.streams.orEmpty()
        val video = streams.firstOrNull { it.type == "video" && it.allProperties.optJSONObject("disposition")?.optInt("attached_pic") != 1 }
        val tags = video?.allProperties ?: return unavailable
        fun missing(key: String) = tags.optString(key) in listOf("", "unknown", "unspecified", "reserved")
        val sps46=if(strict46)readStreamColor(context, uri, tags.optInt("index",-1), tags.optString("codec_name")) else null
        if (missing("color_transfer") || missing("color_primaries") || missing("pix_fmt")) {
            val sps = sps46 ?: readStreamColor(context, uri, tags.optInt("index", -1), tags.optString("codec_name"))
            if (sps != null) {
                if (missing("pix_fmt") && tags.optInt("bits_per_raw_sample") <= 0) tags.put("bits_per_raw_sample", sps.bits)
                if (missing("color_transfer")) when (sps.transfer) {
                    C.COLOR_TRANSFER_HLG -> tags.put("color_transfer", "arib-std-b67")
                    C.COLOR_TRANSFER_ST2084 -> tags.put("color_transfer", "smpte2084")
                    C.COLOR_TRANSFER_SDR -> tags.put("color_transfer", "sdr")
                }
                if (missing("color_primaries")) when (sps.primaries) {
                    C.COLOR_SPACE_BT2020 -> tags.put("color_primaries", "bt2020")
                    C.COLOR_SPACE_BT709 -> tags.put("color_primaries", "bt709")
                }
            }
        }
        val label=describe(tags)
        if(!strict46 || !label.startsWith("HLG HDR"))label
        else when{
            sps46==null->"HLG tags only · stream header unavailable"
            sps46.bits!=10 || sps46.transfer!=C.COLOR_TRANSFER_HLG || sps46.primaries!=C.COLOR_SPACE_BT2020->
                "HLG not confirmed · header depth or colour mismatch"
            else->"$label · header checked"
        }
    }.getOrDefault(unavailable)
}
