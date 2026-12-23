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
    private var job93:Long?=null
    private fun stop93(){job93?.let{IslandActivityCentre.dismiss(it)};job93=null}
    private var output:File?=null
    private var dialog:AlertDialog?=null
    private fun active()=!a.isFinishing&&!a.isDestroyed&&destination.isNotEmpty()&&destination==target()
    fun clear(){
        stop93();task?.cancel();task=null;output?.delete();output=null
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
    private fun compare(uri:Uri,f:File):android.view.View?{
        if(!Glass93.on(a)||android.os.Build.VERSION.SDK_INT<27||a.resources.configuration.screenHeightDp<540)return null
        val row=a.row76()
        // Decode a small matching sample on a worker. Keep Send and Discard independent of the decoder.
        for(i in 0..1){
            val column=a.row76(true)
            val still=android.widget.ImageView(a).apply{scaleType=android.widget.ImageView.ScaleType.FIT_CENTER}
            val title=if(i==0)"Original" else "MP4 copy"
            val text=a.type76(title,13,ice76,true).apply{gravity=android.view.Gravity.CENTER;maxLines=2}
            column.add76(still,h=92);column.add76(text)
            row.add76(column,0,-2,1f,4)
            Thread({
                val sample=runCatching{
                    val reader=android.media.MediaMetadataRetriever()
                    try{
                        if(i==0)reader.setDataSource(a,uri) else reader.setDataSource(f.absolutePath)
                        reader.getScaledFrameAtTime(250000L,android.media.MediaMetadataRetriever.OPTION_CLOSEST,384,384)
                    }finally{reader.release()}
                }.getOrNull()
                a.runOnUiThread{
                    if(active()&&output==f&&dialog?.isShowing==true){
                        if(sample!=null)still.setImageBitmap(sample) else text.text=title+" · No preview"
                    }
                }
            },"DU-video-sample").start()
        }
        return row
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
                            stop93();task=null;dialog?.dismiss()
                            if(!active()){clear();return}
                            if(f.length() !in 1L..268435456L){fail();return}
                            val source=runCatching{a.contentResolver.openAssetFileDescriptor(uri,"r")?.use{it.length}}.getOrNull()
                            val summary=if(source!=null && source>0){
                                val delta=(100.0*(source-f.length())/source).toInt()
                                "Original  ·  "+Formatter.formatFileSize(a,source)+"\nCopy  ·  "+Formatter.formatFileSize(a,f.length())+
                                    (if(delta>0)"  ·  $delta% smaller" else if(delta<0)"  ·  ${-delta}% larger" else "")
                            }else "MP4  ·  "+Formatter.formatFileSize(a,f.length())
                            dialog=AlertDialog.Builder(a).setTitle("Send video copy?")
                                .apply{compare(uri,f)?.let{setView(it)}}
                                .setMessage(summary+"\nH.264 · "+height+"p target  ·  AAC audio if present")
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
                job93=IslandActivityCentre.begin("Preparing MP4",engine=engine)
                dialog=AlertDialog.Builder(a).setTitle("Preparing video copy").setMessage("Keep this conversation open.")
                    .setNegativeButton("Cancel"){_,_->clear()}.setOnCancelListener{clear()}.show()
                engine.start(item,f.absolutePath)
                val view=dialog?.window?.decorView
                view?.post(object:Runnable{
                    override fun run(){
                        if(task!==engine||dialog?.isShowing!=true)return
                        val h=ProgressHolder()
                        if(runCatching{engine.getProgress(h)}.getOrNull()==Transformer.PROGRESS_STATE_AVAILABLE)
                            dialog?.setMessage("MP4   ·   "+h.progress+"%   ·   "+Formatter.formatFileSize(a,f.length())+"\nKeep this conversation open.")
                        view.postDelayed(this,500)
                    }
                })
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
