package com.sentongoharuna.pulse

import org.webrtc.*
import kotlin.math.roundToInt

internal class CallFrame93 {
    private var light=Light93()
    private var shape=""
    private var last=0L
    fun reset(){light=Light93();last=0}
    fun adjust(frame:VideoFrame,walking:Boolean,portrait:Boolean):VideoFrame?{
        if(!walking&&!portrait){if(last!=0L)reset();return null}
        val src=frame.buffer.toI420()?:return null
        try{
            val w=src.width;val h=src.height
            if(w<160||h<90||w%2!=0||h%2!=0)return null
            val key="$w,$h,${frame.rotation},$walking,$portrait"
            if(key!=shape || frame.timestampNs-last !in 1L..180000000L)reset()
            last=frame.timestampNs;shape=key
            val plane=src.dataY
            val luma=IntArray(64*36){p->plane.get(((p/64)*h/36)*src.strideY+(p%64)*w/64).toInt() and 255}
            val state=light.step(luma,walking,portrait)
            if(!walking && state.lift==0)return null
            val borderX=if(walking)(w/20) and -2 else 0
            val borderY=if(walking)(h/20) and -2 else 0
            val left=(borderX+(w*state.x).roundToInt()).coerceIn(0,2*borderX) and -2
            val top=(borderY+(h*state.y).roundToInt()).coerceIn(0,2*borderY) and -2
            // Copy before changing luma. Never modify the capturer's buffer or chroma planes.
            val output=JavaI420Buffer.allocate(w,h)
            try{
                val cropped=if(walking)src.cropAndScale(left,top,w-2*borderX,h-2*borderY,w,h) else null
                try{
                    val view=(cropped as? VideoFrame.I420Buffer)?:src
                    YuvHelper.I420Copy(view.dataY,view.strideY,view.dataU,view.strideU,view.dataV,view.strideV,
                        output.dataY,output.strideY,output.dataU,output.strideU,output.dataV,output.strideV,w,h)
                }finally{cropped?.release()}
                if(state.lift>0){
                    val lut=ByteArray(256){Light93.tone(it,state.lift).toByte()}
                    val buffer=output.dataY
                    val row=ByteArray(w)
                    for(y in 0 until h){
                        buffer.position(y*output.strideY);buffer.get(row)
                        for(i in row.indices)row[i]=lut[row[i].toInt() and 255]
                        buffer.position(y*output.strideY);buffer.put(row)
                    }
                }
                return VideoFrame(output,frame.rotation,frame.timestampNs)
            }catch(e:Exception){output.release();throw e}
        }finally{src.release()}
    }
}
