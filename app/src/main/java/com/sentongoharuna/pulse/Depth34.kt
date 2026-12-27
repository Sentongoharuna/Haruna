package com.sentongoharuna.pulse

import android.graphics.Bitmap
import android.opengl.GLES20.*
import android.opengl.Matrix
import android.os.SystemClock
import android.util.Size
import androidx.camera.core.processing.OpenGlRenderer
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import java.util.concurrent.*
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.*

/** Ignore isolated high-confidence specks and single-frame false positives. */
internal class Subject34 {
    private var previous=-1L
    private var lastAt=-1L
    private var core=ByteArray(0)
    private var streak=0
    fun accept(values:FloatArray,take:Long,now:Long,age:Long=0):Boolean{
        // Only fresh, spatially consistent measurements can establish a track.
        // One-off false positives must never arm the next take.
        if(age !in 0L..349L || !plausible(values)){
            previous=-1L;streak=0
            return false
        }
        if(core.size!=values.size){core=ByteArray(values.size);streak=0}
        var overlap=0
        var union=0
        for(i in values.indices){
            val was=core[i].toInt()!=0
            val present=values[i]>=.80f
            if(was||present)union++
            if(was&&present)overlap++
            core[i]=if(present)1 else 0
        }
        val same=previous==take && now-lastAt in 1L..400L && overlap*2>=union
        streak=if(same)min(3,streak+1) else 1
        previous=take;lastAt=now
        return streak>=3
    }
    companion object {
        fun plausible(values:FloatArray):Boolean{
            if(values.isEmpty())return false
            var core=0
            var area=0
            for(c in values){
                if(c>=.88f)core++
                if(c>=.65f)area++
            }
            return core>=max(12,values.size/100) && area>=max(24,values.size/50)
        }
    }
}

/** CameraX video-only SDR path. One inference at a time. Never wait for the model on EGL.
 * Snapshot and mask share one inverse texture transform including device rotation. */
@Suppress("RestrictedApi")
internal class Depth34(private val strength:Int, private val rotation:Int) {
    private val io=Executors.newSingleThreadExecutor()
    private val detector=lazy{Segmentation.getClient(SelfieSegmenterOptions.Builder()
        .setDetectorMode(SelfieSegmenterOptions.STREAM_MODE).build())}
    private data class Matte(val pixels:Bitmap?,val inverse:FloatArray,val time:Long,val take:Long)
    private val subject=Subject34()
    private val pending=AtomicReference<Matte?>()
    @Volatile private var busy=false
    @Volatile private var closed=false
    @Volatile private var unavailable=false
    @Volatile var samples=0;private set
    @Volatile var applied=0;private set
    private class Stats{
        @Volatile var frames=0
        @Volatile var ready=0
        @Volatile var slow=0
        @Volatile var worst=0L
    }
    @Volatile private var stats=Stats()
    fun summary():String{
        val s=stats
        return "Depth input frames   ${s.frames}   ·   masks ready ${s.ready}\nAnalyses at least 350 ms   ${s.slow}   ·   longest analysis ${s.worst} ms"+
            if(unavailable)"\nDetector unavailable · sharp fallback" else ""
    }
    @Volatile private var session=0L
    var enabled:Boolean
        get()=session!=0L
        set(on){if(on)stats=Stats();session=if(on)SystemClock.elapsedRealtimeNanos() else 0L}
    private var loaded=0L
    private var next=0L
    private var freshUntil=0L
    private var amount=-1
    private var transform=-1
    private var texture=0
    private val viewport=IntArray(4)
    private val scissor=IntArray(4)
    fun attach(){
        val id=IntArray(1)
        glGetIntegerv(GL_CURRENT_PROGRAM,id,0)
        val program=id[0]
        amount=glGetUniformLocation(program,"duStep")
        transform=glGetUniformLocation(program,"duInverse")
        val slot=glGetUniformLocation(program,"duMask")
        require(minOf(slot,amount,transform)>=0)
        glGenTextures(1,id,0);texture=id[0]
        glActiveTexture(GL_TEXTURE1)
        try{
            glBindTexture(GL_TEXTURE_2D,texture)
            for(k in intArrayOf(GL_TEXTURE_MIN_FILTER,GL_TEXTURE_MAG_FILTER))glTexParameteri(GL_TEXTURE_2D,k,GL_LINEAR)
            for(k in intArrayOf(GL_TEXTURE_WRAP_S,GL_TEXTURE_WRAP_T))glTexParameteri(GL_TEXTURE_2D,k,GL_CLAMP_TO_EDGE)
            glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA,1,1,0,GL_RGBA,GL_UNSIGNED_BYTE,null)
            glUniform1i(slot,1);glUniform2f(amount,0f,0f)
            check(glGetError()==GL_NO_ERROR)
        }finally{glActiveTexture(GL_TEXTURE0)}
    }
    fun update(r:OpenGlRenderer,camera:FloatArray,size:Size){
        glUniform2f(amount,0f,0f)
        val take=session
        if(take==0L||closed||unavailable)return
        val stats35=stats
        stats35.frames++
        if(loaded!=take){
            loaded=take
            freshUntil=0L
            next=0L
            pending.getAndSet(null)?.pixels?.recycle()
        }
        val now=SystemClock.elapsedRealtime()
        pending.getAndSet(null)?.let{m->
            freshUntil=0
            m.pixels?.let{b->
                if(m.take!=take){b.recycle();return}
                glActiveTexture(GL_TEXTURE1)
                try{
                    glBindTexture(GL_TEXTURE_2D,texture)
                    android.opengl.GLUtils.texImage2D(GL_TEXTURE_2D,0,b,0)
                    glUniformMatrix4fv(transform,1,false,m.inverse,0)
                    freshUntil=m.time+350
                }finally{glActiveTexture(GL_TEXTURE0);b.recycle()}
            }
        }
        if(!busy && now>=next){
            val matrix=camera.clone()
            Matrix.translateM(matrix,0,.5f,.5f,0f)
            Matrix.rotateM(matrix,0,-rotation.toFloat(),0f,0f,1f)
            Matrix.translateM(matrix,0,-.5f,-.5f,0f)
            val inverse=FloatArray(16)
            if(!Matrix.invertM(inverse,0,matrix,0))return
            val short=max(1,256*min(size.width,size.height)/max(size.width,size.height))
            val small=if((size.width>=size.height)==(rotation%180==0))Size(256,short) else Size(short,256)
            glGetIntegerv(GL_VIEWPORT,viewport,0);glGetIntegerv(GL_SCISSOR_BOX,scissor,0)
            val image=try{r.snapshot(small,matrix)}catch(_:Exception){unavailable=true;return}
            finally{
                glViewport(viewport[0],viewport[1],viewport[2],viewport[3])
                glScissor(scissor[0],scissor[1],scissor[2],scissor[3])
            }
            val cost=SystemClock.elapsedRealtime()-now
            next=now+if(cost>24)350 else 120
            busy=true
            io.execute{
                try{
                    val w=image.width;val h=image.height
                    val mask=Tasks.await(detector.value.process(InputImage.fromBitmap(image,0)),6,TimeUnit.SECONDS)
                    require(mask.width==w&&mask.height==h)
                    val values=FloatArray(w*h)
                    mask.buffer.apply{rewind()}.asFloatBuffer().get(values)
                    val result=if(subject.accept(values,take,now,SystemClock.elapsedRealtime()-now)){
                        val p=IntArray(w*h)
                        image.getPixels(p,0,w,0,0,w,h)
                        Portrait33.refine(values,p,w)
                        for(i in p.indices)p[i]=0xff000000.toInt() or ((values[i]*255).toInt().coerceIn(0,255) shl 16)
                        Bitmap.createBitmap(p,w,h,Bitmap.Config.ARGB_8888)
                    }else null
                    if(!closed && session==take){
                        samples++
                        val wait=SystemClock.elapsedRealtime()-now
                        stats35.worst=max(stats35.worst,wait)
                        if(wait>=350L)stats35.slow++
                        if(result!=null && wait<350L)stats35.ready++
                        pending.getAndSet(Matte(result,inverse,now,take))?.pixels?.recycle()
                    }else result?.recycle()
                }catch(_:Exception){unavailable=true}
                finally{image.recycle();busy=false}
            }
        }
        if(SystemClock.elapsedRealtime()<freshUntil && session==take){
            val radius=strength*min(size.width,size.height)/175f
            glUniform2f(amount,radius/size.width,radius/size.height)
            applied++
        }
    }
    fun status()=when{unavailable->"Depth unavailable · sharp";applied>0->"Depth · $applied frames";else->"Depth · scanning"}
    fun close(){
        closed=true
        io.execute{if(detector.isInitialized())detector.value.close();pending.getAndSet(null)?.pixels?.recycle()}
        io.shutdown()
    }
    fun shader(tex:String,uv:String)="""
        #extension GL_OES_EGL_image_external : require
        precision highp float;
        varying vec2 $uv;
        uniform samplerExternalOES $tex;
        uniform sampler2D duMask;
        uniform float uAlphaScale;
        uniform vec2 duStep;
        uniform mat4 duInverse;
        float person(vec2 p){
            return smoothstep(.13,.83,texture2D(duMask,(duInverse*vec4(p,0.,1.)).xy).r);
        }
        void main(){
            vec4 src=texture2D($tex,$uv);
            if(duStep.x>0.){
                float k=person($uv);
                if(k<.995){
                    vec3 sum=src.rgb;
                    float n=1.;
                    for(int i=1;i<=12;i++){
                        float a=2.39996*float(i);
                        vec2 p=$uv+duStep*vec2(cos(a),sin(a))*sqrt(float(i)/12.);
                        vec3 sample104=texture2D($tex,p).rgb;
                        float neighbor104=person(p);
                        // Avoid pulling a bright background across uncertain strands or eyeglass edges.
                        float boundary104=smoothstep(.025,.31,k);
                        float cross104=smoothstep(.05,.29,length(src.rgb-sample104));
                        float w=(1.-neighbor104)*(1.-.94*boundary104*cross104);
                        sum+=sample104*w;
                        n+=w;
                    }
                    src.rgb=mix(sum/n,src.rgb,k+.63*k*(1.-k));
                }
            }
            gl_FragColor=vec4(src.rgb,src.a*uAlphaScale);
        }""".trimIndent()
}
