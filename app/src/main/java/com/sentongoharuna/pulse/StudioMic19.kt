package com.sentongoharuna.pulse

import android.media.*
import java.nio.ByteBuffer
import java.util.ArrayDeque

/** The camera handler owns this optional mono input, encoder and short AAC queue. */
internal class StudioMic19(private val seconds:Int) {
    private var input:AudioRecord?=null
    private var encoder:MediaCodec?=null
    var format:MediaFormat?=null;private set
    private val sampleRate=48000
    private var tick=0L
    private var samples=0L
    private data class Audio(val time:Long,val flags:Int,val bytes:ByteArray)
    private val ring=ArrayDeque<Audio>()
    fun open(){
        val size=AudioRecord.getMinBufferSize(sampleRate,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT)
        require(size>0){"Microphone cannot provide 48 kHz mono"}
        val audio=AudioRecord(MediaRecorder.AudioSource.CAMCORDER,sampleRate,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT,maxOf(32768,size*3))
        input=audio;check(audio.state==AudioRecord.STATE_INITIALIZED){"Microphone unavailable"}
        val codec=MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        encoder=codec
        codec.configure(MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC,sampleRate,1).apply{
            setInteger(MediaFormat.KEY_AAC_PROFILE,MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE,128000)
        },null,null,MediaCodec.CONFIGURE_FLAG_ENCODE)
        codec.start();audio.startRecording();tick=System.nanoTime()/1000
        check(audio.recordingState==AudioRecord.RECORDSTATE_RECORDING){"Cannot start microphone"}
    }
    private var slot=-1
    fun pump(){
        val audio=input ?:return
        val codec=encoder ?:return
        for(n in 0..5){
            if(slot<0)slot=codec.dequeueInputBuffer(0)
            if(slot<0)break
            val buf=requireNotNull(codec.getInputBuffer(slot));buf.clear()
            val bytes=audio.read(buf,minOf(4096,buf.capacity()),AudioRecord.READ_NON_BLOCKING)
            check(bytes>=0){"Microphone disconnected"}
            if(bytes==0)break
            codec.queueInputBuffer(slot,0,bytes,tick+samples*1000000L/sampleRate,0);samples+=bytes/2;slot=-1
        }
        val meta=MediaCodec.BufferInfo()
        for(n in 0..8){
            val i=codec.dequeueOutputBuffer(meta,0)
            if(i==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED){format=codec.outputFormat;continue}
            if(i<0)break
            try{
                if(meta.size==0 || meta.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG!=0)continue
                val data=ByteArray(meta.size)
                requireNotNull(codec.getOutputBuffer(i)).apply{position(meta.offset);limit(meta.offset+meta.size);get(data)}
                ring.add(Audio(meta.presentationTimeUs,meta.flags,data))
                while(ring.isNotEmpty() && ring.first.time<meta.presentationTimeUs-(seconds+1)*1000000L)ring.removeFirst()
            }finally{codec.releaseOutputBuffer(i,false)}
        }
    }
    fun write(start:Long,until:Long,send:(ByteBuffer,MediaCodec.BufferInfo)->Unit){
        while(ring.isNotEmpty() && ring.first.time<=until){
            val pkt=ring.removeFirst()
            if(pkt.time<start)continue
            send(ByteBuffer.wrap(pkt.bytes),MediaCodec.BufferInfo().apply{set(0,pkt.bytes.size,pkt.time-start,pkt.flags)})
        }
    }
    fun close(){
        runCatching{input?.stop()};runCatching{input?.release()};input=null
        runCatching{encoder?.stop()};runCatching{encoder?.release()};encoder=null
        ring.clear()
    }
}
