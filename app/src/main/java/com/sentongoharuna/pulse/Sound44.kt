package com.sentongoharuna.pulse

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.*

/** Per-channel rumble filter and digital gain for the listening copy. No second microphone session. */
@androidx.annotation.OptIn(UnstableApi::class)
internal class Sound44(private val gainDb:Int,private val cut:Int,private val speech:Int=0,private val reduction:Int=0):BaseAudioProcessor(){
    private var state=FloatArray(0)
    private var previous=FloatArray(0)
    private val gain=10.0.pow(gainDb/20.0).toFloat()
    private var low=FloatArray(0)
    private var envelope=0f
    private var roll=0f
    private var release=0f
    private var coeff=1f
    override fun onConfigure(inputAudioFormat:AudioProcessor.AudioFormat):AudioProcessor.AudioFormat{
        if(inputAudioFormat.encoding!=C.ENCODING_PCM_16BIT || inputAudioFormat.channelCount<1 || inputAudioFormat.sampleRate<=0)
            return AudioProcessor.AudioFormat.NOT_SET
        return inputAudioFormat
    }
    override fun onFlush(){
        val n=inputAudioFormat.channelCount.coerceIn(1,32)
        low=FloatArray(n);envelope=0f
        roll=exp(-2*PI*1700/inputAudioFormat.sampleRate).toFloat()
        release=exp(-1.0/(.09*inputAudioFormat.sampleRate*n)).toFloat()
        state=FloatArray(n);previous=FloatArray(n)
        coeff=exp(-2.0*PI*cut/inputAudioFormat.sampleRate.coerceAtLeast(1)).toFloat()
    }
    override fun queueInput(inputBuffer:ByteBuffer){
        val out=replaceOutputBuffer(inputBuffer.remaining())
        var index=0
        while(inputBuffer.remaining()>=2){
            val sample=inputBuffer.short.toFloat()
            val c=index++%state.size
            val v=if(cut>0)coeff*(state[c]+sample-previous[c]) else sample
            state[c]=v;previous[c]=sample
            low[c]=roll*low[c]+(1-roll)*v
            envelope=max(abs(v),envelope*release)
            val gate=1f-reduction*.01f*(1f-envelope/580f).coerceIn(0f,1f)
            val y=(v+(v-low[c])*speech*.007f)*gain*gate
            val safe=if(abs(y)>28500f)sign(y)*(28500f+4266f*tanh((abs(y)-28500f)/4266f)) else y
            out.putShort(safe.roundToInt().coerceIn(-32768,32767).toShort())
        }
        out.flip()
    }
    companion object{
        fun list(p:Detail28?):List<AudioProcessor>{
            if(p==null || p.gain44==0 && p.wind44==0)return emptyList()
            return listOf(Sound44(p.gain44,p.wind44))
        }
    }
}
