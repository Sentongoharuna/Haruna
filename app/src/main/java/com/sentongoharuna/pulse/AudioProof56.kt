package com.sentongoharuna.pulse

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.os.SystemClock
import java.nio.ByteOrder
import java.util.Locale
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.max

/** A read-only check on the audio track. Does not use the microphone or recognise speech. */
internal object AudioProof56 {
    data class Result(val count:Long,val peak:Double,val rms:Double,val thirds:DoubleArray){
        fun label():String {
            if(count==0L)return "No decodable sound samples"
            if(peak==0.0)return "Silent · all decoded samples are zero"
            fun db(x:Double)=when{
                x<0->"—"
                x==0.0->"silent"
                else->"%.1f".format(Locale.UK,20*log10(x))
            }
            return (if(peak<0.001)"Very low level · " else "")+"Peak "+db(peak)+" dBFS   ·   RMS "+db(rms)+" dBFS"+
                (if(thirds.any{it>=0})"\nPeak by third (dBFS)   "+thirds.joinToString("   /   "){db(it)} else "")
        }
    }
    fun decode(c:Context,u:Uri,progress:(Int)->Unit={}):Result? =
        inspect(c,u,progress,null)
    fun inspect(c:Context,u:Uri,progress:(Int)->Unit,
                observer:((java.nio.ByteBuffer,Int,Long,Int,Int)->Unit)?):Result? {
        val source=MediaExtractor()
        var codec:MediaCodec?=null
        try{
            source.setDataSource(c,u,null)
            val index=(0 until source.trackCount).firstOrNull{source.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/")==true}?:return null
            source.selectTrack(index)
            val fmt=source.getTrackFormat(index)
            val span=if(fmt.containsKey(MediaFormat.KEY_DURATION))fmt.getLong(MediaFormat.KEY_DURATION)else 0L
            val dec=MediaCodec.createDecoderByType(requireNotNull(fmt.getString(MediaFormat.KEY_MIME)))
            codec=dec
            dec.configure(fmt,null,null,0);dec.start()
            val buffer=MediaCodec.BufferInfo()
            var encoding=AudioFormat.ENCODING_PCM_16BIT
            var rate=0
            var channels=0
            var eos=false
            var peak=0.0
            var squares=0.0
            var count=0L
            var last=SystemClock.elapsedRealtime()
            var shown=-1
            val thirds=DoubleArray(3){-1.0}
            while(true){
                if(Thread.currentThread().isInterrupted)throw InterruptedException()
                check(SystemClock.elapsedRealtime()-last<20000L){"Decoder stalled"}
                if(!eos){
                    val n=dec.dequeueInputBuffer(5000)
                    if(n>=0){
                        val len=source.readSampleData(requireNotNull(dec.getInputBuffer(n)),0)
                        eos=len<0
                        dec.queueInputBuffer(n,0,max(len,0),max(0L,source.sampleTime),if(eos)MediaCodec.BUFFER_FLAG_END_OF_STREAM else 0)
                        if(!eos)source.advance()
                    }
                }
                val n=dec.dequeueOutputBuffer(buffer,5000)
                if(n==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED){
                    val out=dec.outputFormat
                    if(observer!=null){
                        rate=out.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        channels=out.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                    }
                    if(out.containsKey(MediaFormat.KEY_PCM_ENCODING))encoding=out.getInteger(MediaFormat.KEY_PCM_ENCODING)
                    check(encoding==AudioFormat.ENCODING_PCM_16BIT || encoding==AudioFormat.ENCODING_PCM_FLOAT)
                }
                if(n<0)continue
                last=SystemClock.elapsedRealtime()
                try{
                    if(buffer.size>0 && buffer.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG==0){
                        val data=requireNotNull(dec.getOutputBuffer(n)).order(ByteOrder.nativeOrder())
                        val bytes=if(encoding==AudioFormat.ENCODING_PCM_FLOAT)4 else 2
                        observer?.invoke(data.asReadOnlyBuffer().order(ByteOrder.nativeOrder()),bytes,buffer.presentationTimeUs,rate,channels)
                        var top=0.0
                        while(data.remaining()>=bytes){
                            val x=if(bytes==2)data.short/32768.0 else data.float.toDouble()
                            check(x.isFinite())
                            top=max(top,abs(x));squares+=x*x;count++
                        }
                        peak=max(peak,top)
                        if(span>0L){
                            val part=(buffer.presentationTimeUs*3/span).toInt().coerceIn(0,2)
                            thirds[part]=max(thirds[part],top)
                            val pc=(buffer.presentationTimeUs*100/span).toInt().coerceIn(0,99)
                            if(pc>shown){shown=pc;progress(pc)}
                        }
                    }
                }finally{dec.releaseOutputBuffer(n,false)}
                if(buffer.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM!=0)break
            }
            return Result(count,peak,kotlin.math.sqrt(squares/max(1L,count)),thirds)
        }finally{try{codec?.release()}finally{source.release()}}
    }
}
