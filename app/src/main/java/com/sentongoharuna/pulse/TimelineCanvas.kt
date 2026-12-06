package com.sentongoharuna.pulse

import android.content.Context
import android.opengl.GLES20
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import org.json.JSONArray

internal data class CanvasEdit(
    val left: Int = 0, val right: Int = 0, val top: Int = 0, val bottom: Int = 0,
    val scale: Int = 100, val x: Int = 0, val y: Int = 0, val blur: Boolean = false,
    val subject: List<MotionKey> = emptyList()
) {
    fun json() = JSONArray(listOf(left, right, top, bottom, scale, x, y, blur,
        JSONArray(subject.map { listOf(it.ms, it.x, it.y) })))
    companion object {
        fun read(a: JSONArray?): CanvasEdit {
            if (a == null) return CanvasEdit()
            val points = a.optJSONArray(8)
            return CanvasEdit(a.optInt(0), a.optInt(1), a.optInt(2), a.optInt(3), a.optInt(4,100),
                a.optInt(5), a.optInt(6), a.optBoolean(7), (0 until (points?.length() ?: 0)).map {
                    val point = points!!.getJSONArray(it)
                    MotionKey(point.getLong(0), 1f, point.getDouble(1).toFloat(), point.getDouble(2).toFloat())
                })
        }
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
internal class TimelineCanvas(
    private val width: Int, private val height: Int, private val fill: Boolean,
    private val style: TimelineStyle, private val startMs: Long
) : GlEffect {
    override fun toGlShaderProgram(context: Context, useHdr: Boolean) = object : BaseGlShaderProgram(useHdr, 1) {
        private val program = GlProgram(
            "attribute vec2 p; varying vec2 uv; void main(){uv=(p+1.0)*0.5; gl_Position=vec4(p,0.,1.);}",
            """precision highp float;
            varying vec2 uv;
            uniform sampler2D frame;
            uniform vec4 bounds;
            uniform vec2 size;
            uniform vec2 offset;
            uniform vec2 bgSize;
            uniform vec2 blurStep;
            uniform float blurred;
            void main(){
                vec2 loc=(uv-0.5-offset)/size+0.5;
                if(all(greaterThanEqual(loc,vec2(0.))) && all(lessThanEqual(loc,vec2(1.)))){
                    gl_FragColor=texture2D(frame,mix(bounds.xy,bounds.zw,loc));
                }else if(blurred>0.5){
                    vec2 base=mix(bounds.xy,bounds.zw,(uv-0.5)/bgSize+0.5);
                    vec4 sum=vec4(0.); float weight=0.;
                    for(int j=-3;j<=3;j++){for(int i=-3;i<=3;i++){
                        vec2 tap=vec2(float(i),float(j));
                        float w=exp(-dot(tap,tap)/6.);
                        sum+=texture2D(frame,clamp(base+tap*blurStep,bounds.xy,bounds.zw))*w;
                        weight+=w;
                    }}
                    gl_FragColor=sum/weight;
                }else{gl_FragColor=vec4(0.,0.,0.,1.);}
            }"""
        )
        private var inputRatio = 1f
        override fun configure(inputWidth: Int, inputHeight: Int): Size {
            inputRatio = inputWidth.toFloat()/inputHeight
            return Size(width,height)
        }
        override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
            val c = style.canvas
            val l = c.left/100f; val r = 1f-c.right/100f
            val b = c.bottom/100f; val t = 1f-c.top/100f
            val ratio = inputRatio*(r-l)/(t-b)/(width.toFloat()/height)
            val coverX = maxOf(1f,ratio); val coverY = maxOf(1f,1f/ratio)
            val cover = c.subject.isNotEmpty() || (fill && !c.blur)
            val sx = (if (cover) coverX else minOf(1f,ratio))*c.scale/100f
            val sy = (if (cover) coverY else minOf(1f,1f/ratio))*c.scale/100f
            var dx = c.x/100f; var dy = c.y/100f
            if (c.subject.isNotEmpty()) {
                val key = motionAt(c.subject, startMs + presentationTimeUs/1000)
                var x = if (style.mirror) 1f-key.x else key.x
                var y = 1f-key.y
                repeat(((style.rotation%360+360)%360)/90) { val next = 1f-y; y=x; x=next }
                val limitX = maxOf(0f,(sx-1f)/2); val limitY=maxOf(0f,(sy-1f)/2)
                dx += ((.5f-(x-l)/(r-l))*sx).coerceIn(-limitX,limitX)
                dy += ((.5f-(y-b)/(t-b))*sy).coerceIn(-limitY,limitY)
            }
            program.use()
            program.setBufferAttribute("p", floatArrayOf(-1f,-1f,1f,-1f,-1f,1f,1f,1f),2)
            program.setSamplerTexIdUniform("frame",inputTexId,0)
            program.setFloatsUniform("bounds",floatArrayOf(l,b,r,t))
            program.setFloatsUniform("size",floatArrayOf(sx,sy))
            program.setFloatsUniform("offset",floatArrayOf(dx,dy))
            program.setFloatsUniform("bgSize",floatArrayOf(coverX,coverY))
            program.setFloatsUniform("blurStep",floatArrayOf(.012f/inputRatio,.012f))
            program.setFloatUniform("blurred",if(c.blur) 1f else 0f)
            program.bindAttributesAndUniforms()
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP,0,4)
        }
        override fun release() { try { super.release() } finally { program.delete() } }
    }
}
