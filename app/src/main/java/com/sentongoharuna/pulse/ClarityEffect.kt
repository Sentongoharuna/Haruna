package com.sentongoharuna.pulse

import android.content.Context
import android.opengl.GLES20
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect

/** Full-size luma-only filter. The loupe uses the same edge weight and limiting curve. */
@androidx.annotation.OptIn(UnstableApi::class)
internal class ClarityEffect(val style:ClarityStyle):GlEffect {
    override fun toGlShaderProgram(context:Context,useHdr:Boolean)=object:BaseGlShaderProgram(useHdr,1) {
        private val gl=GlProgram(
            "attribute vec2 position; varying vec2 uv; void main(){uv=(position+1.)*.5;gl_Position=vec4(position,0.,1.);}",
            """precision highp float;
               uniform sampler2D frame;
               uniform float dx,dy,gain,clean,threshold,protect,halos;
               varying vec2 uv;
               const vec3 weights=vec3(.2126,.7152,.0722);
               float light(vec2 p){ return dot(texture2D(frame,clamp(p,0.,1.)).rgb,weights)*255.; }
               void main(){
                   vec4 c=texture2D(frame,uv);
                   float mid=dot(c.rgb,weights)*255.;
                   float l=light(uv-vec2(dx,0.)), r=light(uv+vec2(dx,0.));
                   float t=light(uv-vec2(0.,dy)), b=light(uv+vec2(0.,dy));
                   float span=max(max(l,r),max(t,b))-min(min(l,r),min(t,b));
                   float detail=mid-(l+r+t+b)*.25;
                   float edge=clamp((span+abs(detail)-threshold)/18.,0.,1.);
                   float guard=mix(1.,clamp(min(mid,255.-mid)/32.,0.,1.),protect);
                   float cap=mix(48.,max(1.,12.-span*.085),halos);
                   float offset=clamp(detail*(edge*gain-(1.-edge)*clean)*guard,-cap,cap);
                   gl_FragColor=vec4(clamp(c.rgb+offset/255.,0.,1.),c.a);
               }"""
        )
        private var x=1f
        private var y=1f
        init { gl.setBufferAttribute("position",floatArrayOf(-1f,-1f,1f,-1f,-1f,1f,1f,1f),2) }
        override fun configure(inputWidth:Int,inputHeight:Int):Size {
            x=style.radius.toFloat()/inputWidth
            y=style.radius.toFloat()/inputHeight
            return Size(inputWidth,inputHeight)
        }
        override fun drawFrame(inputTexId:Int,presentationTimeUs:Long) {
            gl.use()
            gl.setSamplerTexIdUniform("frame",inputTexId,0)
            gl.setFloatUniform("dx",x)
            gl.setFloatUniform("dy",y)
            gl.setFloatUniform("gain",if(style.enabled && style.sharpen) style.strength*.01f else 0f)
            gl.setFloatUniform("clean",if(style.enabled && style.smooth) style.smoothing*.01f else 0f)
            gl.setFloatUniform("threshold",style.threshold.toFloat())
            gl.setFloatUniform("protect",if(style.protect) 1f else 0f)
            gl.setFloatUniform("halos",if(style.halo) 1f else 0f)
            gl.bindAttributesAndUniforms()
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP,0,4)
        }
        override fun release(){ try { super.release() } finally { gl.delete() } }
    }
}
