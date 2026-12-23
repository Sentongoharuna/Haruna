package com.sentongoharuna.pulse

import android.app.*
import android.content.Intent
import android.net.Uri
import android.text.format.Formatter
import android.widget.Toast
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.*
import java.io.File
import org.json.JSONObject

@OptIn(UnstableApi::class)
internal class VideoCopy92(private val a:Activity,private val target:()->String,private val deliver:(JSONObject,File)->Unit){
    private var destination=""
    private var task:Transformer?=null
    private var output:File?=null
    private var dialog:AlertDialog?=null
    private fun active()=!a.isFinishing&&!a.isDestroyed&&destination.isNotEmpty()&&destination==target()
    fun clear(){
        task?.cancel();task=null;output?.delete();output=null
        dialog?.dismiss();dialog=null
    }
    fun pick4k(){
        clear();destination=target()
        runCatching{a.startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).setType("video/*")
            .addCategory(Intent.CATEGORY_OPENABLE),9304)}.onFailure{Toast.makeText(a,"Cannot open videos",Toast.LENGTH_SHORT).show()}
    }
    fun pick(){
        clear();destination=target()
        runCatching{a.startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).setType("video/*")
            .addCategory(Intent.CATEGORY_OPENABLE),9204)}.onFailure{Toast.makeText(a,"Cannot open videos",Toast.LENGTH_SHORT).show()}
    }
    fun received(uri:Uri?,automatic:Boolean=false){
        if(uri==null||uri.scheme!="content"||!active())return
        fun convert(which:Int){
            if(!active())return
            val height=if(which==0)720 else 1080
            val f=File(a.cacheDir,"send86-"+java.util.UUID.randomUUID()+".mp4")
            output=f
            fun fail(){
                if(output!=f)return
                clear()
                if(active())a.info76("Unable to make a copy","Check free space and video support. The original is unchanged.")
            }
            runCatching{
                val item=EditedMediaItem.Builder(MediaItem.fromUri(uri)).setEffects(Effects(emptyList(),
                    listOf(if(which==2)Presentation.createForWidthAndHeight(1920,1080,Presentation.LAYOUT_SCALE_TO_FIT) else if(which==3)Presentation.createForWidthAndHeight(1080,1920,Presentation.LAYOUT_SCALE_TO_FIT) else Presentation.createForHeight(height)))).build()
                val engine=Transformer.Builder(a).setVideoMimeType(MimeTypes.VIDEO_H264).setAudioMimeType(MimeTypes.AUDIO_AAC)
                    .addListener(object:Transformer.Listener{
                        override fun onError(composition:Composition,exportResult:ExportResult,exportException:ExportException){fail()}
                        override fun onCompleted(composition:Composition,exportResult:ExportResult){
                            if(output!=f)return
                            task=null;dialog?.dismiss()
                            if(!active()){clear();return}
                            if(f.length() !in 1L..268435456L){fail();return}
                            dialog=AlertDialog.Builder(a).setTitle("Send video copy?")
                                .setMessage("MP4 · "+Formatter.formatFileSize(a,f.length()))
                                .setNegativeButton("Discard"){_,_->clear()}
                                .setOnCancelListener{clear()}
                                .setPositiveButton("Send"){_,_->
                                    if(active()){
                                        output=null;deliver(JSONObject().put("text","Video.mp4").put("mime","video/mp4"),f)
                                    }
                                    clear()
                                }.show()
                        }
                    }).build()
                task=engine
                dialog=AlertDialog.Builder(a).setTitle("Preparing video copy").setMessage("Keep this conversation open.")
                    .setNegativeButton("Cancel"){_,_->clear()}.setOnCancelListener{clear()}.show()
                engine.start(item,f.absolutePath)
            }.onFailure{fail()}
        }
        fun choose()=a.pick76("Make an MP4 copy",listOf("720p · smaller","1080p · detail"),::convert)
        if(!automatic&&!a.duSharedPreferences("mail86",0).getBoolean("auto93",false)){choose();return}
        val dest=destination
        Mail86.async{
            val size=runCatching{
                val meta=android.media.MediaMetadataRetriever()
                try{
                    meta.setDataSource(a,uri)
                    val w=meta.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)!!.toInt()
                    val h=meta.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)!!.toInt()
                    val angle=meta.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull()?:0
                    if(angle%180==0)w to h else h to w
                }finally{meta.release()}
            }.getOrNull()
            Mail86.ui{
                if(dest==destination&&active()){
                    if(size!=null&&maxOf(size.first,size.second)>=3840)convert(if(size.first>=size.second)2 else 3)
                    else if(!automatic)choose() else a.info76("Choose another option","Select a 4K video or choose the original or smaller MP4 option.")
                }
            }
        }
    }
}
