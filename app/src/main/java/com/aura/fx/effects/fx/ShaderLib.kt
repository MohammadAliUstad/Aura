package com.aura.fx.effects.fx

/**
 * Shared AGSL helpers, prepended to every effect shader (now only the sparkle ripple; everything
 * else is drawn with MaterialShapes and official components). Kept small: AGSL compiles on the
 * device the first time a shader is shown, so unused code costs a visible hitch.
 *
 *  - Colours arrive as `layout(color)` uniforms and are converted to linear light with [lin], so
 *    overlapping light adds up the way real light does.
 *  - [outColor] converts back and adds a tiny dither to stop banding in dark areas.
 */
object ShaderLib {
    const val COMMON = """
float hash21(float2 p) {
    p = fract(p * float2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float3 lin(half4 c) {
    return float3(toLinearSrgb(c.rgb));
}

half3 outColor(float3 lc, float2 fc) {
    half3 c = fromLinearSrgb(half3(clamp(lc, 0.0, 1.0)));
    return c + half3((hash21(fc) - 0.5) / 255.0);
}
"""
}
