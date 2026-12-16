package com.sentongoharuna.pulse

import android.content.Context
import android.opengl.GLES20
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect

/** SDR only. Source-size texture, local contrast and a fixed midtone curve, ahead of all typography. */
@androidx.annotation.OptIn(UnstableApi::class)
internal class DetailEffect28(private val p:Detail28):GlEffect {
    override fun toGlShaderProgram(context:Context,useHdr:Boolean)=object:BaseGlShaderProgram(useHdr,1) {
        private val gl=GlProgram(
            "attribute vec2 position; varying vec2 uv; void main(){uv=(position+1.)*.5;gl_Position=vec4(position,0.,1.);}",
            """precision highp float;
            uniform sampler2D frame;
            varying vec2 uv;
            uniform float dx,dy,spacing,fine,body,colour,lift,guard;
            const vec3 weights=vec3(.2126,.7152,.0722);
            float lum(vec2 v){return dot(texture2D(frame,clamp(v,0.,1.)).rgb,weights);}
            float ring(float r){
                vec2 h=vec2(dx*r,0.),v=vec2(0.,dy*r);
                return (lum(uv-h)+lum(uv+h)+lum(uv-v)+lum(uv+v))*.25;
            }
            void main(){
                vec4 s=texture2D(frame,uv);
                float y=dot(s.rgb,weights);
                float a=ring(1.);
                float b=ring(max(1.5,2.5*spacing));
                float d=ring(5.5*spacing);
                float e=ring(14.*spacing);
                float span=abs(b-d)+.45*abs(d-e)+abs(a-b)+.6*abs(y-b);
                float mask=mix(1.,smoothstep(.006,.029,span),guard);
                float weight=smoothstep(.03,.17,y)*(1.-smoothstep(.72,.975,y));
                float cap=.026-.019*smoothstep(.05,.18,abs(y-b));
                float high=((y-a)*.78+(y-b)*.84+(b-d)*.35)*mask;
                float focus=clamp(high,-cap,cap)*fine-(y-a)*(1.-mask)*.3*guard*fine;
                float texture=clamp((d-e)*.38,-.024,.024)*(1.-smoothstep(.10,.28,abs(d-e)));
                float diff=(focus+body*texture)*weight;
                float x=max(0.,y-.018*body*(1.-y)*smoothstep(0.,.09,y));
                float tone=x+x*(1.-x)*(.62*lift+.60*body*(x-.5));
                vec3 chroma=s.rgb-vec3(y);
                float colourSafe=1.-smoothstep(.09,.34,max(abs(chroma.r),max(abs(chroma.g),abs(chroma.b))));
                vec3 outputRGB=vec3(tone+diff)+chroma*(1.+.32*colour*weight*colourSafe);
                gl_FragColor=vec4(clamp(outputRGB,0.,1.),s.a);
            }"""
        )
        private var x=1f;private var y=1f;private var step=1f
        init {gl.setBufferAttribute("position",floatArrayOf(-1f,-1f,1f,-1f,-1f,1f,1f,1f),2)}
        override fun configure(inputWidth:Int,inputHeight:Int):Size{
            x=1f/inputWidth;y=1f/inputHeight;step=(minOf(inputWidth,inputHeight)/2160f).coerceIn(.48f,1.6f)
            return Size(inputWidth,inputHeight)
        }
        override fun drawFrame(inputTexId:Int,presentationTimeUs:Long){
            gl.use();gl.setSamplerTexIdUniform("frame",inputTexId,0)
            gl.setFloatUniform("dx",x);gl.setFloatUniform("dy",y);gl.setFloatUniform("spacing",step)
            gl.setFloatUniform("fine",p.fine*.01f);gl.setFloatUniform("body",p.structure*.01f)
            gl.setFloatUniform("colour",p.colour*.01f);gl.setFloatUniform("lift",p.light*.01f)
            gl.setFloatUniform("guard",if(p.guard)1f else 0f)
            gl.bindAttributesAndUniforms()
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP,0,4)
        }
        override fun release(){try{super.release()}finally{gl.delete()}}
    }
}
