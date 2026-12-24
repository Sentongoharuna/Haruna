package com.sentongoharuna.pulse

import android.media.*
import android.os.SystemClock
import java.io.File
import java.nio.ByteOrder
import kotlin.math.abs

/** Decode locally into 20 ms peak buckets. Retain no PCM or file contents. */
internal object Note11 {
    fun peaks(source:File):List<Int>{
        require(source.length() in 1..8_000_000L)
        val ex=MediaExtractor()
        try{
            ex.setDataSource(source.path)
            val fmt=ex.getTrackFormat(0)
            require(ex.trackCount==1 && fmt.getString(MediaFormat.KEY_MIME)==MediaFormat.MIMETYPE_AUDIO_AAC)
            val duration=fmt.getLong(MediaFormat.KEY_DURATION)
            require(duration in 350000L..310000000L)
            val levels=IntArray(((duration+19999)/20000).toInt())
            val hz=fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            val channels=fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            require(hz in 8000..96000 && channels in 1..2)
            ex.selectTrack(0)
            val decoder=MediaCodec.createDecoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
            try{
                decoder.configure(fmt,null,null,0)
                decoder.start()
                val info=MediaCodec.BufferInfo()
                var eos=false
                val deadline=SystemClock.elapsedRealtime()+25000
                while(true){
                    check(!Thread.currentThread().isInterrupted && SystemClock.elapsedRealtime()<deadline)
                    if(!eos){
                        val slot=decoder.dequeueInputBuffer(2000)
                        if(slot>=0){
                            val input=checkNotNull(decoder.getInputBuffer(slot))
                            input.clear()
                            val n=ex.readSampleData(input,0)
                            if(n<0){
                                eos=true
                                decoder.queueInputBuffer(slot,0,0,0,MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            }else{
                                decoder.queueInputBuffer(slot,0,n,ex.sampleTime,0)
                                ex.advance()
                            }
                        }
                    }
                    val out=decoder.dequeueOutputBuffer(info,2000)
                    if(out<0)continue
                    if(info.size>0){
                        val b=checkNotNull(decoder.getOutputBuffer(out)).order(ByteOrder.nativeOrder())
                        b.position(info.offset);b.limit(info.offset+info.size)
                        val pcm=b.asShortBuffer()
                        for(i in 0 until pcm.limit()){
                            val pts=info.presentationTimeUs+(i/channels)*1000000L/hz
                            if(pts in 0 until duration){
                                val bin=(pts/20000).toInt()
                                levels[bin]=maxOf(levels[bin],abs(pcm[i].toInt()))
                            }
                        }
                    }
                    decoder.releaseOutputBuffer(out,false)
                    if(info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM!=0)break
                }
                return levels.toList()
            }finally{decoder.release()}
        }finally{ex.release()}
    }
    fun selection(length:Int,start:Int,end:Int,moveStart:Boolean,ms:Int):Pair<Int,Int>{
        val gap=minOf(350,length)
        return if(moveStart)ms.coerceIn(0,end-gap) to end else start to ms.coerceIn(start+gap,length)
    }
}
