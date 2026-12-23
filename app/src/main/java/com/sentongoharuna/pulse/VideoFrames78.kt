package com.sentongoharuna.pulse

import android.graphics.Bitmap
import android.graphics.ImageFormat
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import org.webrtc.*

internal object Pixels78{
    init{System.loadLibrary("du_photo")}
    external fun rgba(out:Bitmap,y:ByteBuffer,ys:Int,u:ByteBuffer,us:Int,v:ByteBuffer,vs:Int,w:Int,h:Int,r:Int):Boolean
    external fun mix(src:ByteBuffer,stride:Int,out:ByteBuffer,row:Int,w:Int,h:Int,r:Int,c:Int,mode:Int,mask:FloatArray,mw:Int,mh:Int):Boolean
}

/** A bounded renderer for the stage and compact Island. Never queues a second waiting frame. */
internal class Preview78(private val paint:(Bitmap)->Unit):VideoSink{
    private val main=Handler(Looper.getMainLooper())
    private val waiting=AtomicBoolean()
    @Volatile private var epoch=0
    @Volatile private var last=0L
    @Volatile var visible=false
        private set
    var frames=0
        private set
    fun display(on:Boolean){visible=on;epoch++;last=0L}
    override fun onFrame(frame:VideoFrame){
        val now=SystemClock.elapsedRealtime()
        if(!visible || now-last<40 || !waiting.compareAndSet(false,true))return
        val token=epoch;last=now
        try{
            val src=frame.buffer.toI420() ?:return
            try{
                if(src.width>1920 || src.height>1920 || src.width*src.height>2100000)return
                val b=Bitmap.createBitmap(frame.rotatedWidth,frame.rotatedHeight,Bitmap.Config.ARGB_8888)
                if(Pixels78.rgba(b,src.dataY,src.strideY,src.dataU,src.strideU,src.dataV,src.strideV,src.width,src.height,frame.rotation)){
                    main.post{if(visible && token==epoch){frames++;paint(b)}}
                }
            }finally{src.release()}
        }finally{waiting.set(false)}
    }
}

/** Run masking before both local preview and encoder. Drop frames while busy or on mask failure. */
internal class Mask78(private val failed:()->Unit){
    private val io=Executors.newSingleThreadExecutor()
    private val busy=AtomicBoolean()
    private val main=Handler(Looper.getMainLooper())
    private var model:com.google.mlkit.vision.segmentation.Segmenter?=null
    @Volatile private var done=false
    private fun nv21(src:VideoFrame.I420Buffer):ByteArray{
        val w=src.width;val h=src.height
        check(w%2==0 && h%2==0)
        val bytes=ByteArray(w*h*3/2)
        val y=src.dataY;val u=src.dataU;val v=src.dataV
        for(j in 0 until h){y.position(j*src.strideY);y.get(bytes,j*w,w)}
        var off=w*h
        for(j in 0 until h/2)for(i in 0 until w/2){
            bytes[off++]=v.get(j*src.strideV+i);bytes[off++]=u.get(j*src.strideU+i)
        }
        return bytes
    }
    fun submit(f:VideoFrame,mode:Int,consume:(VideoFrame)->Unit){
        if(done || !busy.compareAndSet(false,true))return
        val src=f.buffer.toI420()
        if(src==null){busy.set(false);return}
        val rot=f.rotation;val timestamp=f.timestampNs
        synchronized(this){
            if(done){src.release();busy.set(false);return}
            io.execute{
                try{
                    val w=src.width;val h=src.height
                    val detector=model ?:Segmentation.getClient(SelfieSegmenterOptions.Builder()
                        .setDetectorMode(SelfieSegmenterOptions.STREAM_MODE).build()).also{model=it}
                    // Compute the mask on a small copy. The native compositor maps its
                    // coordinates back onto each plane of the original frame.
                    val image=if(w>640 && w*9==h*16){
                        val small=src.cropAndScale(0,0,w,h,640,360)
                        try{
                            val reduced=requireNotNull(small.toI420())
                            try{InputImage.fromByteArray(nv21(reduced),640,360,rot,ImageFormat.NV21)}
                            finally{reduced.release()}
                        }finally{small.release()}
                    }else InputImage.fromByteArray(nv21(src),w,h,rot,ImageFormat.NV21)
                    val mask=Tasks.await(detector.process(image),4,TimeUnit.SECONDS)
                    val floats=FloatArray(mask.width*mask.height)
                    val buf=mask.buffer.order(ByteOrder.nativeOrder());buf.rewind();buf.asFloatBuffer().get(floats)
                    val out=JavaI420Buffer.allocate(w,h)
                    try{
                        fun plane(input:ByteBuffer,stride:Int,output:ByteBuffer,row:Int,c:Int){
                            val scale=if(c==0)1 else 2
                            check(Pixels78.mix(input,stride,output,row,w/scale,h/scale,rot,c,mode,floats,mask.width,mask.height))
                        }
                        plane(src.dataY,src.strideY,out.dataY,out.strideY,0)
                        plane(src.dataU,src.strideU,out.dataU,out.strideU,1)
                        plane(src.dataV,src.strideV,out.dataV,out.strideV,2)
                        if(!done)consume(VideoFrame(out,rot,timestamp))
                    }finally{out.release()}
                }catch(error:Exception){main.post{if(!done)failed()}}
                finally{src.release();busy.set(false)}
            }
        }
    }
    @Synchronized fun close(){if(!done){done=true;io.execute{model?.close()};io.shutdown()}}
}
