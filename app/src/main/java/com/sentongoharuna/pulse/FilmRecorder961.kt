package com.sentongoharuna.pulse

import android.graphics.SurfaceTexture
import android.os.Handler
import android.os.HandlerThread
import android.view.Surface
import androidx.camera.core.*
import androidx.camera.core.processing.OpenGlRenderer
import androidx.camera.core.processing.ShaderProvider
import androidx.camera.core.processing.util.GLUtils.InputFormat
import java.util.concurrent.Executor

/** An immutable, video-only SDR effect. The PreviewView uses the same stock separately.
 * CameraX 1.7.0's GL renderer owns EGL, timestamps and the encoder surfaces.
 * All GL and SurfaceTexture operations run on one thread. Do not use for HLG. */
@Suppress("RestrictedApi")
internal class FilmRecorder961(val stock:Int,val strength:Int,private val tone:ToneOutput972?=null,val depth:Depth34?=null,private val failed:()->Unit):SurfaceProcessor {
    private val thread=HandlerThread("DU film output").apply{start()}
    private val gl=Handler(thread.looper)
    private val executor=Executor{task->gl.post(task)}
    private var renderer:OpenGlRenderer?=null
    private var retiring=false
    private var paired:Pair972?=null
    fun startPair(f:java.io.File,w:Int,h:Int,hz:Int){
        gl.post{if(!broken&&!retiring&&tone?.pair==true)paired=Pair972(f,w,h,hz)}
    }
    fun endPair(c:android.content.Context,done:(Boolean)->Unit){
        if(!gl.post{
            val pair=paired;paired=null
            if(pair==null)done(false) else{
                renderer?.let{pair.release(it)}
                CineMedia94.worker.execute{done(pair.finish(c))}
            }
        })done(false)
    }
    private var inputs=0
    private var broken=false
    @Volatile internal var failure:String?=null
        private set
    private val outputs=linkedMapOf<SurfaceOutput,Surface>()
    private val matrix=FloatArray(16)
    private val camera=FloatArray(16)
    val effect=object:CameraEffect(VIDEO_CAPTURE,executor,this@FilmRecorder961,{reject(it)}){}
    private fun init():OpenGlRenderer{
        renderer?.let{return it}
        val source=object:ShaderProvider{
            override fun createFragmentShader(samplerVarName:String,fragCoordsVarName:String)=
                depth?.shader(samplerVarName,fragCoordsVarName)?:tone?.shader(samplerVarName,fragCoordsVarName)?:Film961.shader(stock,strength,samplerVarName,fragCoordsVarName)
        }
        val r=OpenGlRenderer()
        r.init(DynamicRange.SDR,mapOf(InputFormat.DEFAULT to source,InputFormat.UNKNOWN to source))
        renderer=r
        r.setInputFormat(InputFormat.DEFAULT)
        tone?.attach()
        depth?.attach()
        return r
    }
    private fun reject(e:Throwable){
        if(!broken && !retiring){
            broken=true
            failure=e.javaClass.simpleName+": "+e.message?.take(160)
            android.util.Log.e("Film961","Video effect unavailable",e)
            failed()
        }
    }
    override fun onInputSurface(request:SurfaceRequest){
        if(retiring||broken){request.willNotProvideSurface();return}
        try{
            val r=init()
            tone?.pixels(request.resolution)
            val texture=SurfaceTexture(r.textureName)
            texture.setDefaultBufferSize(request.resolution.width,request.resolution.height)
            val input=Surface(texture)
            inputs++
            request.provideSurface(input,executor){
                texture.setOnFrameAvailableListener(null)
                input.release();texture.release()
                inputs--;finish()
            }
            texture.setOnFrameAvailableListener({frame->
                if(retiring||broken||renderer==null)return@setOnFrameAvailableListener
                try{
                    frame.updateTexImage()
                    frame.getTransformMatrix(camera)
                    if(outputs.isNotEmpty())depth?.update(r,camera,request.resolution)
                    for((output,surface) in outputs){
                        output.updateTransformMatrix(matrix,camera)
                        r.render(frame.timestamp,matrix,surface)
                        if(tone!=null&&output===outputs.keys.first())paired?.frame(r,tone,frame.timestamp,matrix)
                    }
                }catch(e:Exception){reject(e)}
            },gl)
        }catch(e:Exception){request.willNotProvideSurface();reject(e)}
    }
    override fun onOutputSurface(output:SurfaceOutput){
        if(retiring||broken){output.close();return}
        try{
            val r=init()
            val surface=output.getSurface(executor){
                outputs.remove(output)?.let{r.unregisterOutputSurface(it)}
                output.close()
            }
            r.registerOutputSurface(surface)
            outputs[output]=surface
        }catch(e:Exception){output.close();reject(e)}
    }
    private fun finish(){
        if(!retiring||inputs!=0)return
        outputs.forEach{(o,s)->renderer?.unregisterOutputSurface(s);o.close()}
        outputs.clear()
        renderer?.let{r->paired?.let{it.release(r)}}
        paired=null
        depth?.close()
        renderer?.release();renderer=null
        thread.quitSafely()
    }
    fun close(){gl.post{retiring=true;finish()}}
}
