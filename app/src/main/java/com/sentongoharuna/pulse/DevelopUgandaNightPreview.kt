package com.sentongoharuna.pulse

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import androidx.annotation.RequiresApi

@RequiresApi(33)
internal object DevelopUgandaNightPreview {
    fun create(mode: String): RenderEffect? {
        val gamma = when (mode) {
            "SOFT" -> 0.79f
            "STRONG", "MONO" -> 0.56f
            else -> return null
        }
        val shader = RuntimeShader(
            """
            uniform shader source;
            uniform float shadowGamma;
            uniform float monochrome;

            half4 main(float2 position) {
                half4 color = source.eval(position);
                float3 rgb = clamp(float3(color.rgb) / max(float(color.a), 0.001), 0.0, 1.0);
                float luma = dot(rgb, float3(0.2126, 0.7152, 0.0722));
                float lifted = pow(luma, shadowGamma);
                float gain = lifted / max(luma, 0.001);
                float3 enhanced = clamp(rgb * gain, 0.0, 1.0);
                return half4(half3(mix(enhanced, float3(lifted), monochrome) * color.a), color.a);
            }
            """.trimIndent(),
        )
        shader.setFloatUniform("shadowGamma", gamma)
        shader.setFloatUniform("monochrome", if (mode == "MONO") 1f else 0f)
        return RenderEffect.createRuntimeShaderEffect(shader, "source")
    }
}
