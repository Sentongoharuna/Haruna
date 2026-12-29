package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.media.MediaMetadataRetriever.*
import android.net.Uri
import android.os.Build
import android.util.AtomicFile
import java.io.File
import java.io.InterruptedIOException
import java.util.UUID
import org.json.JSONObject

internal object InterviewSafety122{
    fun checkpoint(){
        if(InterviewMaster116.capturing || Thread.currentThread().isInterrupted)throw InterruptedIOException()
    }
    fun compare(c:Context,source:Uri,id:String):String{
        val sha=requireNotNull(c.contentResolver.openInputStream(source)).use{Delivery122.digest(it,::checkpoint)}
        val copy=File(c.filesDir,"interview-safety/"+UUID.fromString(id)+".mp4")
        val verdict=if(!copy.isFile)"No matching safety file on device"
            else if(copy.inputStream().use{Delivery122.digest(it,::checkpoint)}==sha)"Original and safety copy match"
            else "MISMATCH   /   Preserve both files and inspect"
        return verdict+"\n\nSHA-256   /   Original\n"+sha
    }
    data class Inspection(val info:String,val frames:List<Pair<Long,Bitmap>>)
    fun inspect(c:Context,source:Uri):Inspection{
        val m=MediaMetadataRetriever()
        try{
            m.setDataSource(c,source)
            fun get(k:Int)=m.extractMetadata(k)?:"—"
            val duration=get(METADATA_KEY_DURATION).toLong()
            val rate=get(METADATA_KEY_BITRATE).toLongOrNull()?.let{"%.2f Mb/s".format(java.util.Locale.US,it/1e6)}?:"—"
            val size=c.contentResolver.openAssetFileDescriptor(source,"r")?.use{it.length}?.takeIf{it>0}?.let{"%.1f MB".format(java.util.Locale.US,it/1e6)}?:"—"
            val info=get(METADATA_KEY_VIDEO_WIDTH)+" × "+get(METADATA_KEY_VIDEO_HEIGHT)+"     /     "+get(METADATA_KEY_VIDEO_ROTATION)+"°     /     "+clock27(duration)+
                "\n"+get(METADATA_KEY_MIMETYPE)+"     ·     "+size+"     ·     "+rate+
                "\nAudio track   "+(if(get(METADATA_KEY_HAS_AUDIO)=="yes")"Present" else "Not reported")
            val frames=if(Build.VERSION.SDK_INT>=27)listOf(10L,50L,90L).mapNotNull{p->
                checkpoint()
                val at=duration*p/100
                runCatching{m.getScaledFrameAtTime(at*1000,OPTION_CLOSEST,320,240)}.getOrNull()?.let{at to it}
            }else emptyList()
            return Inspection(info,frames)
        }finally{m.release()}
    }
}

/** Each slate has its own file. It references, but does not own, the recordings. */
internal class Slates122(c:Context){
    private val dir=File(c.noBackupFilesDir,"interview-slates")
    private fun file(id:String)=AtomicFile(File(dir,UUID.fromString(id).toString()+".json"))
    fun save(doc:JSONObject){
        val f=file(doc.getString("id"))
        val stream=f.startWrite()
        try{
            stream.write(doc.toString().toByteArray())
            f.finishWrite(stream)
        }catch(e:Exception){f.failWrite(stream);throw e}
    }
    fun delete(id:String)=file(id).delete()
    fun list():List<JSONObject> = dir.listFiles().orEmpty().filter{it.extension=="json"}.sortedByDescending{it.lastModified()}
        .mapNotNull{runCatching{JSONObject(file(it.nameWithoutExtension).readFully().toString(Charsets.UTF_8))}.getOrNull()}
}
