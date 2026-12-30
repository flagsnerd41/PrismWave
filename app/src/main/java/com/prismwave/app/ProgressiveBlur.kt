package com.prismwave.app

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

// one direction of a gaussian blur whose strength changes with height
private const val SHADER = """
uniform shader content;
uniform float2 size;
uniform float2 dir;
uniform float maxR;

half4 main(float2 p) {
    float y = p.y / size.y;
    float top = 1.0 - smoothstep(0.05, 0.30, y);
    float bottom = smoothstep(0.66, 0.98, y);
    float r = maxR * max(top, bottom);
    if (r < 0.6) return content.eval(p);
    float n = fract(sin(dot(p, float2(12.9898, 78.233))) * 43758.5453) - 0.5;
    half4 sum = half4(0.0);
    float total = 0.0;
    for (int i = -12; i <= 12; i++) {
        float f = (float(i) + n) / 12.0;
        float w = exp(-3.0 * f * f);
        sum += content.eval(clamp(p + dir * (f * r), float2(0.5), size - float2(0.5))) * w;
        total += w;
    }
    return sum / total;
}
"""

@RequiresApi(33)
private class BlurPasses {
    private val across = RuntimeShader(SHADER)
    private val down = RuntimeShader(SHADER)
    private var key = ""
    private var effect: androidx.compose.ui.graphics.RenderEffect? = null

    fun get(w: Float, h: Float, r: Float): androidx.compose.ui.graphics.RenderEffect? {
        val k = "$w:$h:$r"
        if (k != key) {
            key = k
            for (sh in listOf(across, down)) {
                sh.setFloatUniform("size", w, h)
                sh.setFloatUniform("maxR", r)
            }
            across.setFloatUniform("dir", 1f, 0f)
            down.setFloatUniform("dir", 0f, 1f)
            effect = RenderEffect.createChainEffect(
                RenderEffect.createRuntimeShaderEffect(down, "content"),
                RenderEffect.createRuntimeShaderEffect(across, "content")
            ).asComposeRenderEffect()
        }
        return effect
    }
}

val hasProgressiveBlur: Boolean get() = Build.VERSION.SDK_INT >= 33

/** Real blur of what is drawn: sharp in the middle, smoothly stronger toward the top and bottom edges. */
fun Modifier.progressiveBlur(): Modifier = composed {
    if (Build.VERSION.SDK_INT < 33) return@composed this
    val radius = with(LocalDensity.current) { 30.dp.toPx() }
    val passes = remember { BlurPasses() }
    this.graphicsLayer {
        if (size.width > 0f && size.height > 0f) {
            clip = true
            renderEffect = passes.get(size.width, size.height, radius)
        }
    }
}
