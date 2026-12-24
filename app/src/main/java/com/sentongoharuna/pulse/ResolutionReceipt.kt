package com.sentongoharuna.pulse

import android.app.Activity
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Size
import org.json.JSONObject
import java.util.concurrent.Executors

internal object ResolutionReceipt {
    data class Request(val wanted:String,val target:Size?,val active:Size?,val page:String,val lens:String,val range:String,val rate:String,val composition:String?=null,val frameCheck:String?=null,val match:String?=null,val clarity:String?=null,val encoderTarget:Int=0)
    data class FileSize(val encoded:Size,val rotation:Int) {
        val display get()=if(rotation==90 || rotation==270) Size(encoded.height,encoded.width) else encoded
    }
    private val reader=Executors.newSingleThreadExecutor()
    private fun prefs(c:Context)=c.duSharedPreferences("du_take_resolution",Context.MODE_PRIVATE)
    fun save(c:Context,uri:Uri,r:Request) {
        if(uri==Uri.EMPTY) return
        val json=JSONObject().put("wanted",r.wanted).put("page",r.page).put("lens",r.lens).put("range",r.range).put("rate",r.rate)
        r.composition?.let { json.put("composition",it) }
        r.frameCheck?.let { json.put("frameCheck",it) }
        r.match?.let { json.put("match",it) }
        r.clarity?.let { json.put("clarity",it) }
        if(r.encoderTarget>0) json.put("encoderTarget",r.encoderTarget)
        r.target?.let { json.put("target",it.toString()) }; r.active?.let { json.put("active",it.toString()) }
        prefs(c).edit().putString(uri.toString(),json.toString()).apply()
    }
    fun read(c:Context,uri:Uri):Request? {
        val raw=prefs(c).getString(uri.toString(),null) ?: return null
        return runCatching {
            val j=JSONObject(raw)
            fun size(key:String)=j.optString(key).takeIf { it.isNotEmpty() }?.let(Size::parseSize)
            Request(j.getString("wanted"),size("target"),size("active"),j.getString("page"),j.getString("lens"),j.getString("range"),j.getString("rate"),j.optString("composition").takeIf { it.isNotEmpty() },
                j.optString("frameCheck").takeIf { it.isNotEmpty() },j.optString("match").takeIf { it.isNotEmpty() },
                j.optString("clarity").takeIf { it.isNotEmpty() },j.optInt("encoderTarget",0))
        }.getOrNull()
    }
    fun inspect(c:Context,uri:Uri):FileSize? = runCatching {
        val m=MediaMetadataRetriever()
        try {
            m.setDataSource(c,uri)
            val w=m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: return@runCatching null
            val h=m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: return@runCatching null
            val rotation=m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            if(w>0 && h>0) FileSize(Size(w,h),rotation) else null
        } finally { m.release() }
    }.getOrNull()

    fun show(a:Activity,uri:Uri) {
        val box=WorkflowSetup.column(a)
        val request=read(a,uri)
        val primary=WorkflowSetup.title(a,"Reading the video file…").apply { tag="resolution_file_saved" }
        box.addView(primary)
        val detail=WorkflowSetup.title(a,request?.let {
            "${it.page} · Lens ${it.lens}\nRequested ${it.wanted}\nActive at record · ${RecordingResolution.dimensions(it.active)}\n${it.range} · ${it.rate}"
        } ?: "Capture settings were not recorded for this file.").apply { tag="resolution_file_request" }
        box.addView(detail)
        val sourcePage=request?.let { runCatching { DevelopUgandaCameraPage.valueOf(it.page) }.getOrNull() }
        sourcePage?.let { page ->
            box.addView(WorkflowSetup.button(a,"Open ${DevelopUgandaModeProfiles.forPage(page).shortName} resolution","resolution_return_camera") { RecordingResolution.launch(a,page) })
        }
        val share=WorkflowSetup.button(a,"Share file details","resolution_share_details") {
            a.startActivity(android.content.Intent.createChooser(android.content.Intent(android.content.Intent.ACTION_SEND)
                .setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT,primary.text.toString()+"\n"+detail.text),"Share file details"))
        }.apply { isEnabled=false }; box.addView(share)
        val dialog=WorkflowSetup.sheet(a,"File resolution",box)
        reader.execute {
            val file=inspect(a.applicationContext,uri)
            val metrics=if(file!=null) Footage.measure(a.applicationContext,uri) else ""
            a.runOnUiThread {
                if(dialog.isShowing && !a.isDestroyed) {
                    share.requires953("Select a saved file before sharing its report.").isEnabled=file!=null
                    primary.text=if(file==null) "File dimensions unavailable" else buildString {
                        append("Saved · "+RecordingResolution.dimensions(file.display))
                        append("\nEncoded · "+RecordingResolution.dimensions(file.encoded)+"  ·  ${file.rotation}°")
                        if(metrics.isNotBlank())append("\n"+metrics)
                        if(request!=null && request.encoderTarget>0)append("\nEncoder target  ·  "+Footage.rate(request.encoderTarget))
                        if(request?.target!=null) {
                            append(if(RecordingResolution.sameSize(request.target,file.encoded)) "\nMatches requested resolution" else "\nSaved size differs from request")
                        }
                    }
                }
            }
        }
    }
}
