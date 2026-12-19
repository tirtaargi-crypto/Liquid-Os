package com.danrey.liquidos.engine.shader

/**
 * AGSL (Android 13+) glass material for in-app surfaces.
 *
 * Honest scope: the shader paints the glass itself (tint, lit rim, dispersion fringe on ULTRA,
 * touch glow). It does not sample what is behind the view, so it is a lit-glass material, not a
 * physical backdrop refraction. Real backdrop blur is used only where Android provides it
 * (cross-window blur on the overlay dock).
 */
object GlassAgsl {
    const val SRC = """
uniform float2 size;
uniform float2 touch;
uniform float touchPower;
uniform float time;
uniform float4 tint;
uniform float intensity;
uniform float radius;
uniform float mode;

float sdRound(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + r;
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

half4 main(float2 fc) {
    float2 hs = size * 0.5;
    float2 p = fc - hs;
    float d = sdRound(p, hs, radius);
    float aa = 1.0 - smoothstep(-1.0, 0.5, d);
    if (aa <= 0.0) { return half4(0.0); }

    float e = 1.0;
    float2 n = normalize(float2(
        sdRound(p + float2(e, 0.0), hs, radius) - sdRound(p - float2(e, 0.0), hs, radius),
        sdRound(p + float2(0.0, e), hs, radius) - sdRound(p - float2(0.0, e), hs, radius)) + 1e-5);

    float inner = max(-d, 0.0);
    float rimW = max(2.5, min(size.x, size.y) * 0.05);
    float rim = exp(-inner / rimW);
    float2 L = normalize(float2(-0.55, -0.83));
    float facing = dot(n, L);
    float spec = rim * (0.25 + 0.75 * pow(max(facing, 0.0), 2.0));
    float back = rim * pow(max(-facing, 0.0), 3.0) * 0.35;

    float v = fc.y / size.y;
    float3 col = mix(tint.rgb * 1.12, tint.rgb * 0.82, v);
    float alpha = tint.a * mix(1.05, 0.8, v);
    float sheen = (1.0 - smoothstep(0.0, 0.5, v)) * 0.10 * intensity;

    float3 light = float3(spec + back) * intensity;
    float3 fringe = float3(0.0);
    if (mode > 0.5) {
        float shimmer = 0.5 + 0.5 * sin(atan(p.y, p.x) * 2.0 + time * 1.2);
        light *= 0.8 + 0.4 * shimmer;
        float rr = exp(-abs(inner - 2.0) / 1.2);
        float bb = exp(-abs(inner - 4.0) / 1.2);
        fringe = float3(rr * 0.35, 0.0, bb * 0.45) * pow(max(facing, 0.0), 1.5) * intensity;
    }

    float gr = max(min(size.x, size.y) * 0.7, 40.0);
    float td = length(fc - touch);
    float glow = touchPower * exp(-(td * td) / (2.0 * gr * gr)) * 0.22;

    float3 rgb = clamp(col + light + fringe + float3(sheen + glow), 0.0, 1.0);
    float a = clamp(alpha + (spec + back) * 0.55 * intensity + sheen + glow * 0.8, 0.0, 1.0) * aa;
    return half4(half3(rgb * a), half(a));
}
"""
}
