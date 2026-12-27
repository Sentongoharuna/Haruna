package com.sentongoharuna.pulse

import android.media.MediaCodec
import android.media.MediaFormat
import androidx.camera.video.internal.muxer.*
import java.nio.ByteBuffer

/** Mirror the pinned CameraX 1.7 backend choice. Observe successful writes only,
 * without retaining payloads or changing their position or presentation time. */
@Suppress("RestrictedApi")
internal class Receipt34: MuxerFactory {
    val flow=Flow35()
    @Volatile var count=0
    @Volatile var session:Session98?=null
    override fun create(outputFormat:Int):Muxer {
        count=0
        val sink:Muxer=when(outputFormat){
            Muxer.MUXER_FORMAT_MPEG_4,Muxer.MUXER_FORMAT_3GPP->Media3MuxerImpl()
            else->MediaMuxerImpl()
        }
        session?.let{if(outputFormat==Muxer.MUXER_FORMAT_MPEG_4)return Buffer98(sink,it,this)}
        return object:Muxer by sink{
            private var video=-1
            private var audio=-1
            override fun addTrack(format:MediaFormat):Int{
                val index=sink.addTrack(format)
                if(format.getString(MediaFormat.KEY_MIME)?.startsWith("video/")==true)video=index
                if(format.getString(MediaFormat.KEY_MIME)?.startsWith("audio/")==true)audio=index
                return index
            }
            override fun writeSampleData(trackIndex:Int,byteBuffer:ByteBuffer,bufferInfo:MediaCodec.BufferInfo){
                val sample=bufferInfo.size>0 &&
                    (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG)==0
                sink.writeSampleData(trackIndex,byteBuffer,bufferInfo)
                if(sample && trackIndex==video){count++;flow.write(true,bufferInfo.presentationTimeUs)}
                if(sample && trackIndex==audio)flow.write(false,bufferInfo.presentationTimeUs)
            }
        }
    }
    companion object {
        fun compare(sent:Int,saved:Int):String=when{
            sent<=0||saved<0->"Encoder comparison unavailable"
            sent==saved->"All $sent video samples accounted for in the file"
            sent>saved->"${sent-saved} fewer video samples in file than written. Keep the original and check playback."
            else->"File has ${saved-sent} additional samples. Check that this is the original take."
        }
    }
}

/** Persistent overload evidence, separate from isolated full-scale peaks.
 * Flat samples below digital full scale may indicate upstream limiting. */
internal class Plateau34 {
    private val prev=IntArray(2)
    private val span=IntArray(2)
    var runs=0;private set
    var longest=0;private set
    var at=-1L;private set
    fun add(channel:Int,v:Int,frame:Long){
        val a=kotlin.math.abs(v)
        val n=when{
            a<23000->0
            kotlin.math.abs(v-prev[channel])<=12->span[channel]+1
            else->1
        }
        prev[channel]=v;span[channel]=n
        if(n==4){
            runs++
            if(at<0)at=frame-3
        }
        if(n>longest)longest=n
    }
    fun summary(rate:Int)=if(runs==0||rate<=0)"No sustained high plateaus detected"
        else "$runs high plateaus   ·   First ${at*1000/rate} ms   ·   Longest $longest samples. Check for limiting or distortion."
}
