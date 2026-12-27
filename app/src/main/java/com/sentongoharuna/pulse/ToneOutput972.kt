package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.Bitmap
import android.media.*
import android.opengl.GLES20.*
import android.opengl.GLUtils
import android.view.Surface
import androidx.camera.core.processing.OpenGlRenderer
import com.arthenica.ffmpegkit.*
import java.io.File

/** Runs exclusively on the FilmRecorder961 EGL thread. Texture zero belongs to CameraX. */
internal class ToneOutput972(val table:MonitorCube942,val pair:Boolean){
    private var strength=-1
    private var pixel=-1
    fun pixels(size:android.util.Size){
        if(pixel>=0)glUniform2f(pixel,1f/size.width,1f/size.height)
    }
    fun attach(){
        val program=IntArray(1)
        glGetIntegerv(GL_CURRENT_PROGRAM,program,0)
        check(program[0]!=0)
        val slot=glGetUniformLocation(program[0],"duTable")
        pixel=glGetUniformLocation(program[0],"duPixel104")
        strength=glGetUniformLocation(program[0],"duAmount")
        check(slot>=0&&strength>=0)
        val names=IntArray(1)
        glGenTextures(1,names,0)
        glActiveTexture(GL_TEXTURE1)
        try{
            glBindTexture(GL_TEXTURE_2D,names[0])
            for(k in listOf(GL_TEXTURE_MIN_FILTER,GL_TEXTURE_MAG_FILTER))glTexParameteri(GL_TEXTURE_2D,k,GL_LINEAR)
            for(k in listOf(GL_TEXTURE_WRAP_S,GL_TEXTURE_WRAP_T))glTexParameteri(GL_TEXTURE_2D,k,GL_CLAMP_TO_EDGE)
            val bitmap=Bitmap.createBitmap(table.cells,1089,33,Bitmap.Config.ARGB_8888)
            try{GLUtils.texImage2D(GL_TEXTURE_2D,0,bitmap,0)}finally{bitmap.recycle()}
            glUniform1i(slot,1)
            mix(if(pair)0f else 1f)
            check(glGetError()==GL_NO_ERROR)
        }finally{glActiveTexture(GL_TEXTURE0)}
    }
    fun mix(value:Float){glUniform1f(strength,value)}
    fun shader(tex:String,uv:String)="""
        #extension GL_OES_EGL_image_external : require
        precision highp float;
        uniform samplerExternalOES $tex;
        uniform sampler2D duTable;
        uniform float duAmount;
        uniform vec2 duPixel104;
        uniform float uAlphaScale;
        varying vec2 $uv;
        vec3 cell(vec3 p,float z){
            return texture2D(duTable,(vec2(p.r+z*33.0,p.g)+0.5)/vec2(1089.0,33.0)).rgb;
        }
        void main(){
            vec3 raw=texture2D($tex,$uv).rgb;
            vec3 p=clamp(raw,0.0,1.0)*32.0;
            float z=floor(p.b);
            vec3 look=mix(cell(p,z),cell(p,min(32.0,z+1.0)),fract(p.b));
            ${table.signature?.glShader(tex,uv).orEmpty()}
            ${table.finish104?.shader(false,tex,uv).orEmpty()}
            gl_FragColor=vec4(mix(raw,look,duAmount),uAlphaScale);
        }
    """.trimIndent()
}

/** Optional second, silent AVC stream. A failed secondary encoder never stops the clean take. */
internal class Pair972(val master:File,val width:Int,val height:Int,val fps:Int){
    private val video=File(master.parentFile,master.nameWithoutExtension+".pair")
    private var codec:MediaCodec?=null
    private var surface:Surface?=null
    private var mux:MediaMuxer?=null
    private var track=-1
    private val info=MediaCodec.BufferInfo()
    private var first=-1L
    private var count=0
    private var broken=false
    private var ended=false
    private fun start(renderer:OpenGlRenderer){
        val format=MediaFormat.createVideoFormat("video/avc",width,height).apply{
            setInteger(MediaFormat.KEY_COLOR_FORMAT,MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE,(width.toLong()*height*fps/5).coerceIn(3000000,50000000).toInt())
            setInteger(MediaFormat.KEY_FRAME_RATE,fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL,1)
        }
        val encoder=MediaCodec.createEncoderByType("video/avc")
        codec=encoder
        encoder.configure(format,null,null,MediaCodec.CONFIGURE_FLAG_ENCODE)
        val input=encoder.createInputSurface()
        surface=input
        encoder.start()
        mux=MediaMuxer(video.path,MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        renderer.registerOutputSurface(input)
    }
    private fun drain(end:Boolean){
        val enc=codec?:return
        val writer=mux?:return
        val deadline=android.os.SystemClock.elapsedRealtime()+1500
        while(android.os.SystemClock.elapsedRealtime()<deadline){
            when(val i=enc.dequeueOutputBuffer(info,if(end)10000L else 0L)){
                MediaCodec.INFO_TRY_AGAIN_LATER->if(!end)return
                MediaCodec.INFO_OUTPUT_FORMAT_CHANGED->{track=writer.addTrack(enc.outputFormat);writer.start()}
                else->if(i>=0){
                    try{
                        if(info.size>0&&info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG==0){
                            if(first<0)first=info.presentationTimeUs
                            info.presentationTimeUs-=first
                            writer.writeSampleData(track,enc.getOutputBuffer(i)!!,info);count++
                        }
                        if(info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM!=0){ended=true;return}
                    }finally{enc.releaseOutputBuffer(i,false)}
                }
            }
        }
        error("Encoder stalled")
    }
    fun frame(renderer:OpenGlRenderer,tone:ToneOutput972,ns:Long,matrix:FloatArray){
        if(broken)return
        try{
            if(codec==null)start(renderer)
            if(count%30==0)check(video.parentFile!!.usableSpace>600000000L)
            drain(false)
            tone.mix(1f)
            renderer.render(ns,matrix,surface!!)
        }catch(e:Exception){broken=true;release(renderer)}
        finally{tone.mix(0f)}
    }
    fun release(renderer:OpenGlRenderer){
        surface?.let{runCatching{renderer.unregisterOutputSurface(it)};it.release()};surface=null
        if(!broken)runCatching{codec?.signalEndOfInputStream();drain(true)}.onFailure{broken=true}
        runCatching{codec?.stop()};runCatching{codec?.release()};codec=null
        runCatching{mux?.stop()};runCatching{mux?.release()};mux=null
        if(broken||!ended||count<2)video.delete()
    }
    fun finish(c:Context):Boolean{
        if(!video.exists())return false
        val dest=File(master.parentFile,master.nameWithoutExtension+"_Grade.mp4")
        val temp=File(master.parentFile,master.nameWithoutExtension+".mux")
        return try{
            require(!dest.exists()&&master.length()>0&&temp.parentFile!!.usableSpace>video.length()+200000000L)
            val rotation=MediaMetadataRetriever().let{r->
                try{r.setDataSource(master.path);r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull()?:0}
                finally{r.release()}
            }
            val job=FFmpegKit.executeWithArguments(arrayOf("-nostdin","-y","-v","error","-i",video.path,"-i",master.path,
                "-map","0:v:0","-map","1:a:0?","-c","copy","-metadata:s:v:0","rotate=$rotation","-f","mp4",temp.path))
            check(ReturnCode.isSuccess(job.returnCode))
            fun seconds(f:File)=FFprobeKit.getMediaInformation(f.path).mediaInformation!!.streams.first{it.type=="video"}.allProperties.getDouble("duration")
            val source=seconds(master)
            check(kotlin.math.abs(source-seconds(temp))<.35)
            check(temp.renameTo(dest))
            CineMedia94.write(dest,org.json.JSONObject().put("state","saved").put("created",System.currentTimeMillis())
                .put("masterTransform","DU Film 1.0").put("grade","DU Tone · printed copy").put("profile","SDR").put("codec","AVC").put("pairedWith",master.name))
            CineMedia94.review(c,dest)
            true
        }catch(e:Exception){false}
        finally{temp.delete();video.delete()}
    }
}
