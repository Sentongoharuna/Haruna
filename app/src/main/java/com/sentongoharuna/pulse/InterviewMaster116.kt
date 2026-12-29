package com.sentongoharuna.pulse

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.work.*
import java.io.File
import java.util.UUID
import kotlin.math.abs

/** Read-only audit, including when the graphics export was disabled. Source is never a destination. */
internal object InterviewMaster116 {
    @Volatile var capturing=false
    fun state(c:Context)=c.duSharedPreferences("interview116.masters",0)
    fun saved(c:Context,uri:Uri,ms:Long,audio:Boolean,cues:List<Cue47> = emptyList()){
        if(uri==Uri.EMPTY)return
        val prefs=c.duSharedPreferences("interview27",0)
        val verify=prefs.getBoolean("d116verify",true)
        val backup=prefs.getBoolean("d116protect",false)
        val id=UUID.randomUUID().toString()
        state(c).edit().putString("latest",id).putString("source",uri.toString())
            .putString("check",if(verify || backup)"Checking original…" else "Original saved · checks off").apply()
        Review119.remember(c.applicationContext,id,cues)
        if(!verify && !backup)return
        val request=OneTimeWorkRequestBuilder<MasterWorker116>().setInputData(workDataOf(
            "source" to uri.toString(),"expected" to ms,"mic" to audio,"backup" to backup,"id" to id)).build()
        runCatching{WorkManager.getInstance(c).enqueue(request)}.onFailure{report(c,id,"Check unavailable · review original")}
    }
    fun report(c:Context,id:String,msg:String){
        val state=state(c)
        if(state.getString("latest",null)==id)state.edit().putString("check",msg).apply()
    }
    fun audit(c:Context,uri:Uri,expected:Long,mic:Boolean):String{
        val reader=MediaMetadataRetriever()
        val duration=try{
            reader.setDataSource(c,uri)
            val length=reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?:0L
            require(length>0){"Duration unavailable"}
            if(expected>0)require(abs(length-expected)<=maxOf(1000L,expected/20)){"Duration mismatch"}
            if(android.os.Build.VERSION.SDK_INT>=27){
                val frame=reader.getScaledFrameAtTime(length*500,MediaMetadataRetriever.OPTION_CLOSEST_SYNC,240,240)
                requireNotNull(frame){"Frame decode failed"}.recycle()
            }
            length
        }finally{reader.release()}
        val input=MediaExtractor()
        try{
            input.setDataSource(c,uri,null)
            fun track(kind:String):Boolean{
                val i=(0 until input.trackCount).firstOrNull{
                    input.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith(kind)==true
                }?:return false
                input.selectTrack(i)
                try{
                    input.seekTo(0,MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                    if(input.sampleTime<0 || (android.os.Build.VERSION.SDK_INT>=28 && input.sampleSize<=0))return false
                    input.seekTo((duration-200).coerceAtLeast(0)*1000,MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
                    return input.sampleTime>=0 && (android.os.Build.VERSION.SDK_INT<28 || input.sampleSize>0)
                }finally{input.unselectTrack(i)}
            }
            require(track("video/")){"Video missing or unreadable"}
            val audio=track("audio/")
            require(!mic || audio){"Expected audio missing"}
            return "Video checked · "+(if(audio)"audio track" else "no audio")+" · "+clock27(duration)
        }finally{input.release()}
    }
}
internal class MasterWorker116(c:Context,params:WorkerParameters):Worker(c,params){
    override fun doWork():Result{
        if(InterviewMaster116.capturing)return Result.retry()
        val c=applicationContext
        val id=inputData.getString("id")?:return Result.failure()
        val source=Uri.parse(inputData.getString("source")?:return Result.failure())
        fun report(text:String)=InterviewMaster116.report(c,id,text)
        fun audit(uri:Uri)=InterviewMaster116.audit(c,uri,inputData.getLong("expected",0),inputData.getBoolean("mic",true))
        val msg=runCatching{audit(source)}.getOrElse{
            report("Review original · "+(if(it is IllegalArgumentException)it.message?.take(55) else null).orEmpty().ifBlank{"file check failed"})
            return Result.failure()
        }
        report(msg)
        if(!inputData.getBoolean("backup",false))return Result.success()
        val dir=File(c.filesDir,"interview-safety")
        val tmp=File(dir,"$id.part")
        val out=File(dir,"$id.mp4")
        try{
            check(dir.isDirectory || dir.mkdirs())
            val resolver=c.contentResolver
            val length=resolver.openAssetFileDescriptor(source,"r")?.use{it.length}?:0L
            check(length>0 && dir.usableSpace>length+1024L*1024*1024)
            if(!out.exists()){
                requireNotNull(resolver.openInputStream(source)).use{input->
                    tmp.outputStream().use{stream->
                        val buffer=ByteArray(256*1024)
                        while(true){
                            if(isStopped || InterviewMaster116.capturing)return Result.retry()
                            val n=input.read(buffer)
                            if(n<0)break
                            stream.write(buffer,0,n)
                        }
                        stream.fd.sync()
                    }
                }
                check(tmp.length()==length)
                audit(Uri.fromFile(tmp))
                check(tmp.renameTo(out))
            }
            report("$msg · safety copy saved")
        }catch(_:Exception){
            report("$msg · safety copy unavailable, check free space")
            return Result.failure()
        }finally{tmp.delete()}
        return Result.success()
    }
}
