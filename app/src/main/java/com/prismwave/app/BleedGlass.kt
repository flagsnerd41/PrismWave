package com.prismwave.app

import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.max

/*
 * Glass color bleed: whatever sits behind an icon is sampled (tiny copy of the screen, heavy blur)
 *  - the icon and its label pick up a soft tint of that color (dark area = stays white)
 *  - a faint glow of the same color bleeds into the glass around it (Screen blend)
 * It follows the scrolling content live. Works with any glass bar that has a Backdrop.
 */

private const val K = 0.2f          // the sample is only a fifth of the real size: cheap, and already blurry
private const val BLUR = 10f        // extra blur on the small copy (about 50 px at full size)

// keeps only the HUE of the blurred color: dark or gray areas turn white, colorful areas turn light and tinted
private val CHROMA: ColorFilter = run {
    val g = 3.0f
    val a = 0.299f
    val b = 0.587f
    val c = 0.114f
    ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                g * (1f - a), -g * b, -g * c, 0f, 255f,
                -g * a, g * (1f - b), -g * c, 0f, 255f,
                -g * a, -g * b, g * (1f - c), 0f, 255f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )
}

private val SATURATE: ColorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1.7f) })

private class BleedCache {
    var glowReady = false
    var tintReady = false
    var glowInit = false
    var tintInit = false
}

private fun DrawScope.sampleBackdrop(layer: GraphicsLayer, backdrop: Backdrop, pos: Offset, pad: Float, soft: Boolean) {
    val fw = size.width + 2f * pad
    val fh = size.height + 2f * pad
    layer.record(
        this, layoutDirection,
        IntSize((fw * K).toInt().coerceAtLeast(1), (fh * K).toInt().coerceAtLeast(1))
    ) {
        scale(K, K, Offset.Zero) {
            translate(-(pos.x - pad), -(pos.y - pad)) { drawLayer(backdrop.layer) }
            if (soft) {
                // fade the sample out towards its edges so the glow has no hard border
                drawRect(
                    Brush.radialGradient(
                        listOf(Color.White, Color.Transparent),
                        center = Offset(fw / 2f, fh / 2f),
                        radius = max(fw, fh) * 0.55f
                    ),
                    size = Size(fw, fh),
                    blendMode = BlendMode.DstIn
                )
            }
        }
    }
}

/**
 * @param tint 0..1 how much the icon and label take on the color behind them (0 = none, e.g. for the selected, accent colored tab)
 * @param glow 0..1 strength of the colored light bleeding into the glass around the icon
 */
fun Modifier.glassBleed(tint: Float = 0.9f, glow: Float = 0.55f): Modifier = composed {
    val backdrop = LocalBackdrop.current
    val glowLayer = rememberGraphicsLayer()
    val tintLayer = rememberGraphicsLayer()
    val cache = remember { BleedCache() }
    var pos by remember { mutableStateOf(Offset.Zero) }
    val ok = backdrop != null && backdrop.enabled && Build.VERSION.SDK_INT >= 31 && !Opts.lite
    if (!ok || backdrop == null) return@composed Modifier
    Modifier
        .onGloballyPositioned { pos = it.positionInRoot() }
        .drawBehind {
            if (glow > 0f && backdrop.size.width > 0) {
                val pad = 16.dp.toPx()
                if (!cache.glowInit) {
                    cache.glowInit = true
                    glowLayer.compositingStrategy = androidx.compose.ui.graphics.layer.CompositingStrategy.Offscreen
                    glowLayer.renderEffect = BlurEffect(BLUR, BLUR, TileMode.Clamp)
                    glowLayer.colorFilter = SATURATE
                    glowLayer.blendMode = BlendMode.Screen
                }
                glowLayer.alpha = glow
                // while a cover flight runs keep the last frame instead of sampling again
                if (!FlightState.busy) {
                    sampleBackdrop(glowLayer, backdrop, pos, pad, true)
                    cache.glowReady = true
                }
                if (cache.glowReady) {
                    translate(-pad, -pad) { scale(1f / K, 1f / K, Offset.Zero) { drawLayer(glowLayer) } }
                }
            }
        }
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            if (tint > 0f && backdrop.size.width > 0) {
                val pad = 16.dp.toPx()
                if (!cache.tintInit) {
                    cache.tintInit = true
                    tintLayer.compositingStrategy = androidx.compose.ui.graphics.layer.CompositingStrategy.Offscreen
                    tintLayer.renderEffect = BlurEffect(BLUR, BLUR, TileMode.Clamp)
                    tintLayer.colorFilter = CHROMA
                    // SrcAtop = only paints where the icon / text already has pixels
                    tintLayer.blendMode = BlendMode.SrcAtop
                }
                tintLayer.alpha = tint
                if (!FlightState.busy) {
                    sampleBackdrop(tintLayer, backdrop, pos, pad, false)
                    cache.tintReady = true
                }
                if (cache.tintReady) {
                    translate(-pad, -pad) { scale(1f / K, 1f / K, Offset.Zero) { drawLayer(tintLayer) } }
                }
            }
        }
}
