package com.sentongoharuna.pulse

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.opengl.GLES20
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import kotlin.math.*

internal data class LabOffset(val us:Long,val x:Float,val y:Float)

internal object LabMotion {
    private fun gray(b:Bitmap):IntArray {
        val data=IntArray(b.width*b.height)
        b.getPixels(data,0,b.width,0,0,b.width,b.height)
        for(i in data.indices) {
            val c=data[i]
            data[i]=(54*((c ushr 16) and 255)+183*((c ushr 8) and 255)+19*(c and 255))/256
        }
        return data
    }
    // Alignment against the same reference avoids integrating a noisy velocity estimate.
    fun measure(base:IntArray, frame:IntArray,w:Int,h:Int,x:Float,y:Float):Pair<Float,Float> {
        val cx=(x*w).roundToInt();val cy=(y*h).roundToInt()
        val radius=max(4,min(w,h)/8)
        fun solve(subject:Boolean):Pair<Int,Int>? {
            val step=if(subject) 1 else 3
            val points=ArrayList<Int>()
            for(j in 6 until h-6 step step) for(i in 6 until w-6 step step) {
                val near=abs(i-cx)<=radius && abs(j-cy)<=radius
                val index=j*w+i
                if(near==subject && abs(base[index+1]-base[index-1])+abs(base[index+w]-base[index-w])>12) points.add(index)
            }
            if(points.size<8) return null
            var best=Double.POSITIVE_INFINITY;var bestX=0;var bestY=0
            for(dy in -5..5) for(dx in -5..5) {
                var cost=0.0
                for(p in points) cost+=abs(base[p]-frame[p+dy*w+dx]).coerceAtMost(36)
                cost=cost/points.size+(abs(dx)+abs(dy))*.08
                if(cost<best) {best=cost;bestX=dx;bestY=dy}
            }
            return if(best>23) null else bestX to bestY
        }
        val bg=solve(false) ?: return 0f to 0f
        val target=solve(true) ?: return 0f to 0f
        return (target.first-bg.first)/w.toFloat() to (target.second-bg.second)/h.toFloat()
    }
    fun analyse(context:Context, uri:Uri, x:Float, y:Float, progress:(Int)->Unit):List<LabOffset> {
        val reader=MediaMetadataRetriever()
        try {
            reader.setDataSource(context,uri)
            val ms=requireNotNull(reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)).toLong()
            val w=112;val h=112
            val times=ArrayList<LabOffset>()
            var base:IntArray?=null;var t=0L
            while(t < ms*1000) {
                if(Thread.currentThread().isInterrupted) throw InterruptedException()
                val native=if(android.os.Build.VERSION.SDK_INT>=27) reader.getScaledFrameAtTime(t,MediaMetadataRetriever.OPTION_CLOSEST,w,h)
                    else reader.getFrameAtTime(t,MediaMetadataRetriever.OPTION_CLOSEST)
                if(native!=null) {
                    val image=Bitmap.createScaledBitmap(native,w,h,true)
                    val luma=gray(image)
                    if(image!==native) image.recycle()
                    native.recycle()
                    val first=base
                    val d=if(first==null) {base=luma;0f to 0f} else measure(first,luma,w,h,x,y)
                    times.add(LabOffset(t,d.first,-d.second))
                }
                if(t%1_000_000L==0L) progress((t/10/ms.coerceAtLeast(1)).toInt().coerceAtMost(99))
                t+=125_000L
            }
            require(times.size>=2) { "Choose a readable clip longer than one eighth of a second" }
            return times
        } finally { reader.release() }
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
internal class LabVideoEffect(private val mode:ImagingMode, private val amount:Int,private val cx:Float,private val cy:Float,
                              private val offsets:List<LabOffset> = emptyList()): GlEffect {
    override fun toGlShaderProgram(context: Context,useHdr:Boolean) = object:BaseGlShaderProgram(useHdr,1) {
        private val program=GlProgram(
            "attribute vec2 position; varying vec2 uv; void main(){uv=(position+1.)*.5; gl_Position=vec4(position,0.,1.);}",
            """precision highp float;
            varying vec2 uv; uniform sampler2D frame;
            uniform float pixelX,pixelY,amount,centreX,centreY,shiftX,shiftY,operation;
            const vec3 weights=vec3(.2126,.7152,.0722);
            vec3 at(vec2 p){return texture2D(frame,clamp(p,0.,1.)).rgb;}
            void main(){
                vec3 c=at(uv); float y=dot(c,weights);
                vec2 px=vec2(pixelX,0.);vec2 py=vec2(0.,pixelY);
                if(operation<.5){
                    vec2 d=uv-vec2(centreX,centreY);
                    float mask=1.-smoothstep(.06,.21,length(d));
                    c=at(uv-vec2(shiftX,shiftY)*amount*4.*mask);
                } else if(operation<1.5){
                    float gx=dot(at(uv+px)-at(uv-px),weights);
                    float gy=dot(at(uv+py)-at(uv-py),weights);
                    float angle=(amount-.5)*3.14159;
                    vec3 normal=normalize(vec3(-gx*6.,-gy*6.,1.));
                    vec3 light=vec3(sin(angle),.28,cos(angle));
                    float relief=dot(normal,normalize(light))-dot(vec3(0.,0.,1.),normalize(light));
                    float headroom=1.-smoothstep(.7,1.,y);
                    c*=exp2(clamp(relief*1.7,-1.,1.)*headroom);
                } else {
                    float total=0.;vec3 sum=vec3(0.);
                    for(int j=-2;j<=2;j++) for(int i=-2;i<=2;i++){
                        vec3 s=at(uv+float(i)*px+float(j)*py);
                        vec3 diff=s-c;
                        float weight=exp(-dot(diff,diff)*125.-float(i*i+j*j)*.25);
                        sum+=weight*s;total+=weight;
                    }
                    c=mix(c,sum/total,amount*(1.-smoothstep(.12,.65,y)));
                }
                gl_FragColor=vec4(clamp(c,0.,1.),1.);
            }"""
        )
        var width=1;var height=1
        init { program.setBufferAttribute("position",floatArrayOf(-1f,-1f,1f,-1f,-1f,1f,1f,1f),2) }
        override fun configure(inputWidth:Int,inputHeight:Int):Size { width=inputWidth;height=inputHeight;return Size(width,height) }
        override fun drawFrame(inputTexId:Int,presentationTimeUs:Long) {
            var dx=0f;var dy=0f
            if(offsets.isNotEmpty()) {
                val found=offsets.binarySearchBy(presentationTimeUs){it.us}
                val idx=(if(found>=0) found else -found-2).coerceIn(0,offsets.lastIndex)
                val a=offsets[idx];val b=offsets[min(idx+1,offsets.lastIndex)]
                val t=((presentationTimeUs-a.us).toFloat()/max(1L,b.us-a.us)).coerceIn(0f,1f)
                dx=a.x+(b.x-a.x)*t;dy=a.y+(b.y-a.y)*t
            }
            program.use();program.setSamplerTexIdUniform("frame",inputTexId,0)
            program.setFloatUniform("pixelX",1f/width);program.setFloatUniform("pixelY",1f/height)
            program.setFloatUniform("centreX",cx);program.setFloatUniform("centreY",1f-cy)
            program.setFloatUniform("shiftX",dx);program.setFloatUniform("shiftY",dy)
            program.setFloatUniform("amount",amount/100f);program.setFloatUniform("operation",mode.ordinal.toFloat())
            program.bindAttributesAndUniforms();GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP,0,4)
        }
        override fun release(){try { super.release() } finally { program.delete() }}
    }
}

