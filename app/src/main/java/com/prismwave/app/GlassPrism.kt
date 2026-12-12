package com.prismwave.app

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.Dp
import kotlin.math.max
import kotlin.math.sin

/**
 * The Home prism: a real 3D glass render (prism_render.png) with live shading.
 * It sways in 3D (rotationX/Y with perspective), a light sweep glides over the glass,
 * the far side darkens like real depth, and a soft spectrum glow sits behind it.
 * Only graphicsLayer / draw scopes read the animation, so nothing recomposes. Still in Lite mode.
 */
@Composable
fun GlassPrism3D(size: Dp, modifier: Modifier = Modifier) {
    val still = Opts.lite || LocalReduceMotion.current
    val bmp: ImageBitmap = ImageBitmap.imageResource(R.drawable.prism_render)
    val t: State<Float>? = if (still) null else rememberInfiniteTransition(label = "prismImg").animateFloat(
        0f, 1f, infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart), label = "prismT"
    )
    Box(modifier.size(size * 0.8f), contentAlignment = Alignment.Center) {
        Image(
            bitmap = bmp,
            contentDescription = null,
            modifier = Modifier
                .size(size * 0.72f)
                .drawBehind {
                    // soft spectrum glow behind the glass
                    drawCircle(
                        Brush.radialGradient(
                            listOf(Color(0xFF4DCBFF).copy(alpha = 0.22f), Color(0xFFFF9F43).copy(alpha = 0.10f), Color.Transparent),
                            center = center, radius = this.size.minDimension * 0.75f
                        ),
                        radius = this.size.minDimension * 0.75f
                    )
                }
                .graphicsLayer {
                    val p = (t?.value ?: 0.12f) * 6.2831855f
                    rotationY = 22f * sin(p)
                    rotationX = 7f * sin(2f * p + 1f)
                    cameraDistance = 14f * density
                    compositingStrategy = CompositingStrategy.Offscreen
                }
                .drawWithContent {
                    drawContent()
                    val p = (t?.value ?: 0.12f) * 6.2831855f
                    val ry = sin(p)
                    val w = this.size.width
                    val h = this.size.height
                    // depth shading: the side turning away gets darker
                    val dark = 0.38f
                    drawRect(
                        Brush.horizontalGradient(
                            0f to Color.Black.copy(alpha = max(0f, ry) * dark),
                            0.5f to Color.Transparent,
                            1f to Color.Black.copy(alpha = max(0f, -ry) * dark)
                        ),
                        blendMode = BlendMode.SrcAtop
                    )
                    // gliding specular light, only on the glass pixels
                    val c = (0.5f + 0.55f * sin(p - 0.8f)) * w
                    drawRect(
                        Brush.linearGradient(
                            colorStops = arrayOf(
                                0f to Color.Transparent,
                                0.5f to Color.White.copy(alpha = 0.55f),
                                1f to Color.Transparent
                            ),
                            start = Offset(c - 0.22f * w, 0f),
                            end = Offset(c + 0.22f * w, h * 0.45f)
                        ),
                        blendMode = BlendMode.SrcAtop
                    )
                }
        )
    }
}
