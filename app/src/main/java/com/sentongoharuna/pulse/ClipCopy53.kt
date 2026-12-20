package com.sentongoharuna.pulse

import android.app.Activity
import android.graphics.RectF
import android.net.Uri
import android.widget.TextView
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Crop
import androidx.media3.transformer.*
import java.io.File

@OptIn(UnstableApi::class)
internal object ClipCopy53 {
    private val pending=java.util.WeakHashMap<Activity,Transformer>()
    fun make(a:Activity,uri:Uri,box:RectF?,start:Long,end:Long,status:TextView,ready:(File)->Unit){
        if(pending.containsKey(a)){status.text="Wait for the current copy to finish";return}
        val path=File(a.cacheDir,"scene53-"+java.util.UUID.randomUUID()+".mp4")
        val item=MediaItem.Builder().setUri(uri)
        if(end>start)item.setClippingConfiguration(MediaItem.ClippingConfiguration.Builder().setStartPositionMs(start).setEndPositionMs(end).build())
        val edit=EditedMediaItem.Builder(item.build())
        if(box!=null)edit.setEffects(Effects(emptyList(),listOf(Crop(2*box.left-1,2*box.right-1,1-2*box.bottom,1-2*box.top))))
        fun fail(message:String){
            pending.remove(a);path.delete()
            status.text="Copy unavailable · "+message
        }
        runCatching{
            val engine=Transformer.Builder(a).addListener(object:Transformer.Listener{
                override fun onError(composition:Composition,exportResult:ExportResult,exportException:ExportException){
                    fail(exportException.message ?: "Unsupported format")
                }
                override fun onCompleted(composition:Composition,exportResult:ExportResult){
                    Thread{
                        val verified=runCatching{TakeAudit53.checkSaved(a,listOf(Uri.fromFile(path)))}
                        a.runOnUiThread{
                            pending.remove(a)
                            if(a.isFinishing || a.isDestroyed)path.delete()
                            else if(verified.isSuccess){status.text="Copy decoded · choose where to save";ready(path)}
                            else fail("Could not verify video")
                        }
                    }.start()
                }
            }).build()
            pending[a]=engine
            engine.start(edit.build(),path.absolutePath)
            status.text="Preparing a separate copy…"
        }.onFailure{fail(it.message ?: "Video encoder failed")}
    }
}
