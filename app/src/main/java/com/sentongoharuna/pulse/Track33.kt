package com.sentongoharuna.pulse

import android.graphics.Bitmap
import android.opengl.GLES20.*
import android.opengl.GLUtils
import androidx.media3.common.GlTextureInfo
import androidx.media3.common.util.*
import androidx.media3.effect.ByteBufferGlEffect
import com.google.common.util.concurrent.MoreExecutors
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import com.google.android.gms.tasks.Tasks
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.math.*

/** Delivery-only SDR effect. Each result belongs to its exact source frame. */
@androidx.annotation.OptIn(UnstableApi::class)
internal class Track33(private val amount:Int):ByteBufferGlEffect.Processor<Track33.Mask> {
    class Mask(val image:Bitmap?)
    private val serial=MoreExecutors.listeningDecorator(Executors.newSingleThreadExecutor())
    private val detector=lazy{Segmentation.getClient(SelfieSegmenterOptions.Builder()
        .setDetectorMode(SelfieSegmenterOptions.STREAM_MODE).build())}
    private var source=GlRect(1,1)
    private var program:GlProgram?=null
    private var frame=0
    private var matte=0
    @Volatile var processed=0;private set
    @Volatile var subjects=0;private set
    override fun configure(inputWidth:Int,inputHeight:Int):Size{
        source=GlRect(inputWidth,inputHeight)
        val scale=min(1f,320f/max(inputWidth,inputHeight))
        if(frame!=0)GlUtil.deleteTexture(frame)
        frame=GlUtil.createTexture(inputWidth,inputHeight,false)
        return Size(max(1,(inputWidth*scale).roundToInt()),max(1,(inputHeight*scale).roundToInt()))
    }
    override fun getScaledRegion(presentationTimeUs:Long)=source
    override fun processImage(image:ByteBufferGlEffect.Image,presentationTimeUs:Long):com.google.common.util.concurrent.ListenableFuture<Mask>{
        val b=image.copyToBitmap()
        return serial.submit(java.util.concurrent.Callable{
            try{
                val w=b.width;val h=b.height
                val result=Tasks.await(detector.value.process(InputImage.fromBitmap(b,0)),10,TimeUnit.SECONDS)
                check(result.width==w&&result.height==h)
                val m=FloatArray(w*h)
                result.buffer.apply{rewind()}.asFloatBuffer().get(m)
                processed++
                if(!Subject34.plausible(m))return@Callable Mask(null)
                val pixels=IntArray(w*h)
                b.getPixels(pixels,0,w,0,0,w,h)
                Portrait33.refine(m,pixels,w)
                for(i in pixels.indices)pixels[i]=0xff000000.toInt() or ((255*m[i]).toInt().coerceIn(0,255) shl 16)
                Mask(Bitmap.createBitmap(pixels,w,h,Bitmap.Config.ARGB_8888))
            }finally{b.recycle()}
        })
    }
    override fun finishProcessingAndBlend(inputFrame:GlTextureInfo,presentationTimeUs:Long,result:Mask){
        val b=result.image?:return
        try{
            val gl=program?:GlProgram(
                "attribute vec2 pos; varying vec2 uv; void main(){uv=(pos+1.)*.5;gl_Position=vec4(pos,0.,1.);}",
                """precision highp float;
                varying vec2 uv;
                uniform sampler2D src,matte;
                uniform float dx,dy;
                float subject(vec2 p){return smoothstep(.15,.88,texture2D(matte,vec2(p.x,1.-p.y)).r);}
                void main(){
                    vec4 original=texture2D(src,uv);
                    float keep=subject(uv);
                    if(keep>.99){gl_FragColor=original;return;}
                    vec4 sum=original;
                    float n=1.;
                    for(int i=1;i<=20;i++){
                        float a=2.39996*float(i);
                        vec2 p=uv+vec2(dx*cos(a),dy*sin(a))*sqrt(float(i)/20.);
                        float weight=1.-subject(p);
                        sum+=texture2D(src,p)*weight;
                        n+=weight;
                    }
                    gl_FragColor=mix(sum/n,original,keep);
                }""").also{
                it.setBufferAttribute("pos",floatArrayOf(-1f,-1f,1f,-1f,-1f,1f,1f,1f),2)
                program=it
            }
            val w=inputFrame.width;val h=inputFrame.height
            GlUtil.focusFramebufferUsingCurrentContext(inputFrame.fboId,w,h)
            glActiveTexture(GL_TEXTURE0)
            glBindTexture(GL_TEXTURE_2D,frame)
            glCopyTexSubImage2D(GL_TEXTURE_2D,0,0,0,0,0,w,h)
            if(matte==0)matte=GlUtil.createTexture(b.width,b.height,false)
            glBindTexture(GL_TEXTURE_2D,matte)
            GLUtils.texImage2D(GL_TEXTURE_2D,0,b,0)
            gl.use()
            val radius=amount*min(w,h)/180f
            gl.setFloatUniform("dx",radius/w);gl.setFloatUniform("dy",radius/h)
            gl.setSamplerTexIdUniform("src",frame,0)
            gl.setSamplerTexIdUniform("matte",matte,1)
            gl.bindAttributesAndUniforms()
            glDrawArrays(GL_TRIANGLE_STRIP,0,4)
            GlUtil.checkGlError()
            subjects++
        }finally{b.recycle()}
    }
    override fun release(){
        serial.shutdownNow()
        if(detector.isInitialized())detector.value.close()
        program?.delete()
        if(frame!=0)GlUtil.deleteTexture(frame)
        if(matte!=0)GlUtil.deleteTexture(matte)
    }
}
