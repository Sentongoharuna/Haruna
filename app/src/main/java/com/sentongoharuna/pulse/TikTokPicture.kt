package com.sentongoharuna.pulse

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.opengl.GLES20
import android.util.Range
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect

internal object TikTokPicture {
    @androidx.annotation.RequiresApi(33)
    fun flowerPreview(): android.graphics.RenderEffect {
        val shader=android.graphics.RuntimeShader("""
            uniform shader inputFrame;
            half4 main(float2 xy) {
                half4 src=inputFrame.eval(xy);
                float3 c=float3(src.rgb)/max(float(src.a),.001);
                float y=dot(c,float3(.2126,.7152,.0722));
                float mask=smoothstep(.015,.12,max(c.g-max(c.r,c.b),min(c.r,c.b)-c.g));
                float room=1.-smoothstep(.78,.99,max(max(c.r,c.g),c.b));
                return half4(half3(clamp(c+.18*mask*room*(c-float3(y)),0.,1.))*src.a,src.a);
            }
        """.trimIndent())
        return android.graphics.RenderEffect.createRuntimeShaderEffect(shader,"inputFrame")
    }

    fun portraitRaster(width: Int, height: Int, rotation: Int): Boolean =
        if (rotation % 180 != 0) height == 1080 && width == 1920 else width == 1080 && height == 1920

    fun captureRange(ranges: Collection<Range<Int>>, target: Int): Range<Int>? =
        ranges.filter { it.upper <= target }
            .maxWithOrNull(compareBy<Range<Int>> { it.upper }.thenBy { it.lower })

    /** MP4 frame-rate tags may just echo an encoder hint. Measure the actual video samples. */
    fun savedFps(context: Context, uri: Uri): Double? {
        val extractor = MediaExtractor()
        return try {
            extractor.setDataSource(context, uri, null)
            val track = (0 until extractor.trackCount).firstOrNull {
                extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("video/") == true
            } ?: return null
            extractor.selectTrack(track)
            var first = Long.MAX_VALUE
            var last = Long.MIN_VALUE
            var count = 0L
            while (true) {
                val time = extractor.sampleTime
                if (time < 0) break
                first = minOf(first, time)
                last = maxOf(last, time)
                count++
                if (!extractor.advance()) break
            }
            if (count < 2 || last <= first) null else (count - 1) * 1_000_000.0 / (last - first)
        } catch (_: Exception) {
            null
        } finally {
            extractor.release()
        }
    }
}

/** Restore local luminance contrast before social encoding. Flat areas and colour stay quiet. */
@androidx.annotation.OptIn(UnstableApi::class)
internal class TikTokTextureEffect(private val flowerColour: Boolean = false) : GlEffect {
    override fun toGlShaderProgram(context: Context, useHdr: Boolean) = object : BaseGlShaderProgram(useHdr, 1) {
        private val program = GlProgram(
            "attribute vec2 position; varying vec2 uv; void main(){uv=(position+1.)*.5;gl_Position=vec4(position,0.,1.);}",
            """precision highp float;
                varying vec2 uv;
                uniform sampler2D frame;
                uniform float stepX, stepY, flower;
                const vec3 weights = vec3(.2126,.7152,.0722);
                float luma(vec2 at) { return dot(texture2D(frame, clamp(at,0.,1.)).rgb, weights); }
                void main() {
                    vec4 c = texture2D(frame, uv);
                    float y = dot(c.rgb, weights);
                    vec2 dx=vec2(stepX,0.), dy=vec2(0.,stepY);
                    float left=luma(uv-dx), right=luma(uv+dx);
                    float up=luma(uv-dy), down=luma(uv+dy);
                    float detail=y-.25*(left+right+up+down);
                    float span=max(max(left,right),max(up,down))-min(min(left,right),min(up,down));
                    float gain=.46*smoothstep(.005,.035,span)*(1.-smoothstep(.25,.6,span));
                    gain*=smoothstep(.008,.07,y)*(1.-smoothstep(.78,.98,y));
                    float change=clamp(detail*gain,-.018,.018);
                    float green = c.g-max(c.r,c.b);
                    float petal = min(c.r,c.b)-c.g;
                    float colourMask = smoothstep(.015,.12,max(green,petal));
                    float headroom = 1.-smoothstep(.78,.99,max(max(c.r,c.g),c.b));
                    vec3 colour = c.rgb + flower*.18*colourMask*headroom*(c.rgb-vec3(y));
                    gl_FragColor=vec4(clamp(colour+change,0.,1.),c.a);
                }"""
        )
        private var stepX = 1f
        private var stepY = 1f

        init {
            program.setBufferAttribute("position", floatArrayOf(-1f,-1f,1f,-1f,-1f,1f,1f,1f), 2)
        }
        override fun configure(inputWidth: Int, inputHeight: Int): Size {
            stepX = 1.5f / inputWidth
            stepY = 1.5f / inputHeight
            return Size(inputWidth, inputHeight)
        }
        override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
            program.use()
            program.setSamplerTexIdUniform("frame", inputTexId, 0)
            program.setFloatUniform("stepX", stepX)
            program.setFloatUniform("stepY", stepY)
            program.setFloatUniform("flower", if (flowerColour) 1f else 0f)
            program.bindAttributesAndUniforms()
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        }
        override fun release() {
            try { super.release() } finally { program.delete() }
        }
    }
}
