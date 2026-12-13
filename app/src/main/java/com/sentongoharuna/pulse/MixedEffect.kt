package com.sentongoharuna.pulse

import android.content.Context
import android.opengl.GLES20
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect

/** The Review path operates on an SDR picture after the edge-aware chroma pass. */
@androidx.annotation.OptIn(UnstableApi::class)
internal class MixedEffect(private val look:MixedLook):GlEffect {
    override fun toGlShaderProgram(context:Context,useHdr:Boolean)=object:BaseGlShaderProgram(useHdr,1){
        private val gl=GlProgram(
            "attribute vec2 position; varying vec2 uv; void main(){uv=(position+1.)*.5;gl_Position=vec4(position,0.,1.);}",
            """precision highp float;
                varying vec2 uv;
                uniform sampler2D frame;
                uniform float lift,roll,red,green,blue;
                void main(){
                    vec4 s=texture2D(frame,uv);
                    vec3 c=clamp(s.rgb,0.,1.);
                    vec3 lo=max(1.-2.*c,vec3(0.));
                    vec3 hi=max(2.*c-1.,vec3(0.));
                    vec3 outColor=c+lift*4.*lo*(1.-lo)-roll*hi*hi+vec3(red,green,blue)*4.*c*(1.-c);
                    gl_FragColor=vec4(clamp(outColor,0.,1.),s.a);
                }"""
        )
        init {gl.setBufferAttribute("position",floatArrayOf(-1f,-1f,1f,-1f,-1f,1f,1f,1f),2)}
        override fun configure(inputWidth:Int,inputHeight:Int)=Size(inputWidth,inputHeight)
        override fun drawFrame(inputTexId:Int,presentationTimeUs:Long){
            gl.use()
            gl.setSamplerTexIdUniform("frame",inputTexId,0)
            gl.setFloatUniform("lift",look.lift*.014f)
            gl.setFloatUniform("roll",look.shoulder*.016f)
            gl.setFloatUniform("red",look.trim(0).toFloat())
            gl.setFloatUniform("green",look.trim(1).toFloat())
            gl.setFloatUniform("blue",look.trim(2).toFloat())
            gl.bindAttributesAndUniforms()
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP,0,4)
        }
        override fun release(){try{super.release()}finally{gl.delete()}}
    }
}
