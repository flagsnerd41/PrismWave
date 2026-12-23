package com.prismwave.app

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.layer.GraphicsLayer

/** Menus are drawn here, in the app's own window, so the glass can see (and bend) what is behind it. */
object MenuHost {
    var owner: Any? = null
    var content by mutableStateOf<(@Composable (GraphicsLayer) -> Unit)?>(null)
    fun show(o: Any, c: @Composable (GraphicsLayer) -> Unit) { owner = o; content = c }
    fun hide(o: Any) { if (owner === o) { owner = null; content = null } }
}

@Composable
fun MenuOverlay(root: GraphicsLayer) {
    MenuHost.content?.invoke(root)
}

private const val GLASS = """
uniform shader content;
uniform float2 size;
uniform float radius;
uniform float depth;

float sdf(float2 p) {
    float2 q = abs(p - size * 0.5) - (size * 0.5 - float2(radius));
    return length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - radius;
}

half4 main(float2 p) {
    float d = sdf(p);
    float2 g = float2(sdf(p + float2(1.0, 0.0)) - sdf(p - float2(1.0, 0.0)),
                      sdf(p + float2(0.0, 1.0)) - sdf(p - float2(0.0, 1.0)));
    float2 n = g / max(length(g), 0.0001);
    float u = clamp(-d / depth, 0.0, 1.0);
    float bend = 1.0 - sqrt(u * (2.0 - u));
    float2 off = -n * bend * depth * 1.5;
    float2 hi = size - float2(0.5);
    half r = content.eval(clamp(p + off * 0.88, float2(0.5), hi)).r;
    half green = content.eval(clamp(p + off, float2(0.5), hi)).g;
    half b = content.eval(clamp(p + off * 1.12, float2(0.5), hi)).b;
    half3 col = half3(r, green, b);
    half lum = dot(col, half3(0.299, 0.587, 0.114));
    col = mix(half3(lum), col, 1.5);
    float light = abs(dot(n, normalize(float2(-0.6, -0.8))));
    col += half3(pow(1.0 - u, 4.0) * (0.06 + 0.34 * light * light));
    return half4(col, 1.0);
}
"""

@RequiresApi(33)
class GlassLens {
    private val shader = RuntimeShader(GLASS)
    fun effect(w: Float, h: Float, radius: Float, depth: Float, blur: Float): androidx.compose.ui.graphics.RenderEffect {
        shader.setFloatUniform("size", w, h)
        shader.setFloatUniform("radius", minOf(radius, w / 2f, h / 2f))
        shader.setFloatUniform("depth", depth)
        return RenderEffect.createChainEffect(
            RenderEffect.createRuntimeShaderEffect(shader, "content"),
            RenderEffect.createBlurEffect(blur, blur, Shader.TileMode.CLAMP)
        ).asComposeRenderEffect()
    }
}

fun lensOrNull(): Any? = if (Build.VERSION.SDK_INT >= 33) GlassLens() else null
