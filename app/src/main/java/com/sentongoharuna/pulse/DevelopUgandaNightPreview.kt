package com.sentongoharuna.pulse

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import androidx.annotation.RequiresApi

@RequiresApi(33)
internal object DevelopUgandaNightPreview {
    fun create(mode: String): RenderEffect? {
        val gamma = when (mode) {
            "SOFT" -> 0.79f
            "STRONG", "MONO", "SHADOW MAP" -> 0.56f
            else -> return null
        }
        val shader = RuntimeShader(
            """
            uniform shader source;
            uniform float shadowGamma;
            uniform float displayMode;

            half4 main(float2 position) {
                half4 color = source.eval(position);
                float3 rgb = clamp(float3(color.rgb) / max(float(color.a), 0.001), 0.0, 1.0);
                float luma = dot(rgb, float3(0.2126, 0.7152, 0.0722));
                float lifted = pow(luma, shadowGamma);
                float gain = lifted / max(luma, 0.001);
                float3 enhanced = clamp(rgb * gain, 0.0, 1.0);
                float3 result = enhanced;
                if (displayMode == 1.0) {
                    result = float3(lifted);
                } else if (displayMode == 2.0) {
                    float3 shadow = float3(0.61, 0.48, 0.95);
                    float3 low = float3(0.52, 0.94, 0.73);
                    float3 neutral = float3(luma);
                    float3 bright = float3(1.0, 0.72, 0.30);
                    result = mix(shadow, low, smoothstep(0.05, 0.12, luma));
                    result = mix(result, neutral, smoothstep(0.24, 0.34, luma));
                    result = mix(result, bright, smoothstep(0.76, 0.86, luma));
                }
                return half4(half3(result * color.a), color.a);
            }
            """.trimIndent(),
        )
        shader.setFloatUniform("shadowGamma", gamma)
        shader.setFloatUniform("displayMode", when (mode) {
            "MONO" -> 1f
            "SHADOW MAP" -> 2f
            else -> 0f
        })
        return RenderEffect.createRuntimeShaderEffect(shader, "source")
    }
}
