package com.sentongoharuna.pulse

import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs

/** Match only the physical focal length written in this photo against the capturing camera's optics. */
internal object CaptureLens {
    data class Optic(val id: String, val mm: Float, val relative: Float?)
    data class Shot(val requested: Float, val optics: List<Optic>, val physical: String?=null, val ambiguous:Boolean=false,val detail:String?=null)
    class Ticket(val logical: String,val requested: Shot) {
        internal val started=mutableMapOf<Long,Long>()
        internal val completed=mutableMapOf<Long,String?>()
        internal val details=mutableMapOf<Long,String>()
        internal var closed: Shot?=null
    }
    /** Only single-shot starts and results from this shutter window can supply a physical lens ID. */
    class Tracker {
        private var current: Ticket?=null
        @Synchronized fun begin(logical:String,shot:Shot):Ticket = Ticket(logical,shot).also { current=it }
        @Synchronized fun start(logical:String,frame:Long,stamp:Long) {
            current?.takeIf { it.logical==logical }?.started?.set(frame,stamp)
        }
        @Synchronized fun result(logical:String,frame:Long,stamp:Long?,id:String?,detail:String?=null) {
            val t=current ?: return
            if(t.logical==logical && stamp!=null && t.started[frame]==stamp){
                t.completed[frame]=id
                if(detail!=null)t.details[frame]=detail
            }
        }
        @Synchronized fun finish(t:Ticket):Shot {
            t.closed?.let { return it }
            val id=if(current===t && t.started.isNotEmpty() && t.started.keys==t.completed.keys)
                t.completed.values.distinct().singleOrNull() else null
            val detail=if(current===t && t.started.keys==t.details.keys)t.details.values.distinct().singleOrNull() else null
            if(current===t) current=null
            return t.requested.copy(physical=id,detail=detail,ambiguous=t.completed.values.filterNotNull().distinct().size>1).also { t.closed=it }
        }
        @Synchronized fun reset() { current=null }
    }
    data class Record(val shot: Shot, val frames: Int)

    fun describe(shot: Shot?, focal: Float?, composite: Int = 1): String {
        if (composite > 1) return "Combined from $composite frames · see the original for its capture lens"
        val prefix = shot?.requested?.let { MainZoomReading.ratio(it) + " requested" }
        val measured = focal?.takeIf { it.isFinite() && it > 0 }
        val matches = if (measured == null || shot?.ambiguous==true) emptyList() else shot?.optics.orEmpty().filter { abs(it.mm-measured) <= maxOf(.02f,measured*.006f) }
        val reported=shot?.physical
        val optic=if(reported==null) matches.distinctBy { it.id }.singleOrNull() else
            shot.optics.firstOrNull { it.id==reported && (measured==null || it in matches) }
        val directId=reported?.takeIf { measured==null || (shot.optics.none { o -> o.id==it } && matches.isEmpty()) || optic!=null }
        val role = if (shot != null && optic != null && optic.relative != null)
            MainZoomReading.source(shot.requested,optic.relative) else null
        return listOfNotNull(prefix, if (optic!=null) role ?: "Lens ${optic.id}" else directId?.let { "Lens $it" } ?: "Capture lens unconfirmed",
            measured?.let { "${it} mm in photo" }).joinToString(" · ")
    }

    private fun key(context: Context, uri: Uri): String? {
        val media = if (uri.authority=="media") uri else if (Build.VERSION.SDK_INT>=29)
            runCatching { MediaStore.getMediaUri(context,uri) }.getOrNull() else null
        val segments=media?.pathSegments ?: return null
        val id=segments.lastOrNull()?.toLongOrNull() ?: return null
        if (segments.size<3) return null
        // MediaStore returns external for inserts and external_primary for the same primary-volume item when browsing.
        val volume=segments.first().let { if (it=="external_primary") "external" else it }
        return "$volume/$id"
    }

    private fun generation(context:Context, uri:Uri):Long? {
        if(Build.VERSION.SDK_INT<30) return null
        val media=if(uri.authority=="media") uri else runCatching { MediaStore.getMediaUri(context,uri) }.getOrNull() ?: return null
        return runCatching { context.contentResolver.query(media,arrayOf(MediaStore.MediaColumns.GENERATION_ADDED),null,null,null)?.use {
            if(it.moveToFirst() && !it.isNull(0)) it.getLong(0) else null
        } }.getOrNull()
    }

    fun save(context: Context, uri: Uri, name: String, shot: Shot, frames: Int = 1) {
        val k=key(context,uri) ?: return
        val optics=JSONArray()
        for (o in shot.optics) optics.put(JSONObject().put("id",o.id).put("mm",o.mm.toDouble()).put("rel",o.relative?.toDouble()))
        val json=JSONObject().put("generation",generation(context,uri)).put("name",name).put("zoom",shot.requested.toDouble()).put("physical",shot.physical).put("ambiguous",shot.ambiguous).put("frames",frames).put("optics",optics)
        context.duSharedPreferences("capture_lens",Context.MODE_PRIVATE).edit().putString(k,json.toString()).apply()
    }

    fun read(context: Context, uri: Uri, name: String): String {
        val record=runCatching {
            val k=key(context,uri) ?: return@runCatching null
            val raw=context.duSharedPreferences("capture_lens",Context.MODE_PRIVATE).getString(k,null) ?: return@runCatching null
            val json=JSONObject(raw)
            val added=generation(context,uri)
            if (added!=null && json.has("generation")) {
                if (json.getLong("generation")!=added) return@runCatching null
            } else if (json.getString("name")!=name) return@runCatching null
            val a=json.getJSONArray("optics")
            val optics=(0 until a.length()).map { i -> a.getJSONObject(i).let {
                Optic(it.getString("id"),it.getDouble("mm").toFloat(),it.optDouble("rel").toFloat().takeIf(Float::isFinite))
            } }
            Record(Shot(json.getDouble("zoom").toFloat(),optics,json.optString("physical").takeIf { it.isNotBlank() },json.optBoolean("ambiguous")),json.getInt("frames"))
        }.getOrNull()
        val focal=runCatching { context.contentResolver.openInputStream(uri)?.use {
            ExifInterface(it).getAttributeDouble(ExifInterface.TAG_FOCAL_LENGTH,Double.NaN).toFloat().takeIf(Float::isFinite)
        } }.getOrNull()
        return describe(record?.shot,focal,record?.frames ?: 1)
    }
}
