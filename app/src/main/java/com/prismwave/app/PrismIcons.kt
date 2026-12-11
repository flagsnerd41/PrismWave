package com.prismwave.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * PrismWave's own menu icons: thin even lines built from facets.
 * kind 0 = Home (a house split into two glass facets), 1 = Library (shelf, the leaning one stands up),
 * 2 = Settings (three sliders that glide), 3 = Search (lens with a prism that turns inside).
 */
@Composable
fun PrismNavIcon(kind: Int, selected: Boolean, color: Color, size: Dp = 27.dp) {
    val p by animateFloatAsState(if (selected) 1f else 0f, spring(dampingRatio = 0.6f, stiffness = 260f), label = "pniP")
    val pop = remember { Animatable(1f) }
    LaunchedEffect(selected) {
        if (selected) {
            pop.snapTo(0.82f)
            pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 380f))
        }
    }
    Canvas(Modifier.size(size).graphicsLayer { scaleX = pop.value; scaleY = pop.value }) {
        val u = this.size.width / 24f
        val fa = p.coerceIn(0f, 1f)
        val sw = 1.9f * u
        val line = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (kind) {
            0 -> {
                fun house(from: Float, to: Float) = Path().apply {
                    // from/to: 0 = whole left half, 1 = whole right half (x clipped at the centre line)
                    moveTo(12f * u, 3.2f * u)
                    if (to > 0.5f) {
                        lineTo(21.2f * u, 10.9f * u); lineTo(19.2f * u, 10.9f * u); lineTo(19.2f * u, 18.4f * u)
                        quadraticBezierTo(19.2f * u, 20.4f * u, 17.2f * u, 20.4f * u); lineTo(12f * u, 20.4f * u)
                    } else {
                        lineTo(12f * u, 20.4f * u); lineTo(6.8f * u, 20.4f * u)
                        quadraticBezierTo(4.8f * u, 20.4f * u, 4.8f * u, 18.4f * u); lineTo(4.8f * u, 10.9f * u)
                        lineTo(2.8f * u, 10.9f * u)
                    }
                    close()
                }
                val outline = Path().apply {
                    moveTo(12f * u, 3.2f * u); lineTo(21.2f * u, 10.9f * u); lineTo(19.2f * u, 10.9f * u); lineTo(19.2f * u, 18.4f * u)
                    quadraticBezierTo(19.2f * u, 20.4f * u, 17.2f * u, 20.4f * u); lineTo(6.8f * u, 20.4f * u)
                    quadraticBezierTo(4.8f * u, 20.4f * u, 4.8f * u, 18.4f * u); lineTo(4.8f * u, 10.9f * u)
                    lineTo(2.8f * u, 10.9f * u); close()
                }
                drawPath(house(0f, 0f), color.copy(alpha = 0.14f * fa))
                drawPath(house(0f, 1f), color.copy(alpha = 0.34f * fa))
                drawPath(outline, color, style = line)
                drawLine(color.copy(alpha = 0.30f + 0.5f * fa), Offset(12f * u, 3.2f * u), Offset(12f * u, 20.4f * u), strokeWidth = sw * 0.75f, cap = StrokeCap.Round)
            }
            1 -> {
                val base = 20.4f
                fun bar(x: Float, topY: Float, deg: Float, fillA: Float) {
                    val wB = 4.4f
                    rotate(deg, Offset((x + wB / 2f) * u, base * u)) {
                        val tl = Offset(x * u, topY * u)
                        val sz = Size(wB * u, (base - topY) * u)
                        drawRoundRect(color.copy(alpha = fillA * fa), tl, sz, CornerRadius(1.7f * u))
                        drawRoundRect(color, tl, sz, CornerRadius(1.7f * u), style = line)
                    }
                }
                bar(3.6f, 6.5f - 2f * p, 0f, 0.20f)
                bar(9.8f, 4.5f + 3f * p, 0f, 0.32f)
                bar(14.4f, 6f, 13f * (1f - p), 0.20f)
            }
            2 -> {
                val ys = floatArrayOf(6f, 12f, 18f)
                val a = floatArrayOf(8f, 16f, 10f)
                val b = floatArrayOf(16.5f, 8f, 15f)
                for (i in 0..2) {
                    val kx = a[i] + (b[i] - a[i]) * p
                    val gap = 3.3f
                    drawLine(color, Offset(3.5f * u, ys[i] * u), Offset((kx - gap).coerceAtLeast(3.5f) * u, ys[i] * u), strokeWidth = sw, cap = StrokeCap.Round)
                    drawLine(color, Offset((kx + gap).coerceAtMost(20.5f) * u, ys[i] * u), Offset(20.5f * u, ys[i] * u), strokeWidth = sw, cap = StrokeCap.Round)
                    drawCircle(color.copy(alpha = 0.30f + 0.70f * fa), 2.3f * u, Offset(kx * u, ys[i] * u))
                    drawCircle(color, 2.3f * u, Offset(kx * u, ys[i] * u), style = line)
                }
            }
            else -> {
                val c = Offset(10.5f * u, 10.5f * u)
                val r = 6.6f * u * (1f + 0.04f * fa)
                drawCircle(color.copy(alpha = 0.16f * fa), r, c)
                drawCircle(color, r, c, style = line)
                drawLine(color, Offset(15.4f * u, 15.4f * u), Offset(20.6f * u, 20.6f * u), strokeWidth = sw * 1.15f, cap = StrokeCap.Round)
                rotate(120f * p, c) {
                    val tri = Path().apply {
                        moveTo(c.x, c.y - 3.1f * u); lineTo(c.x + 2.8f * u, c.y + 1.7f * u); lineTo(c.x - 2.8f * u, c.y + 1.7f * u); close()
                    }
                    drawPath(tri, color.copy(alpha = 0.95f * fa), style = Stroke(sw * 0.7f, join = StrokeJoin.Round))
                }
            }
        }
    }
}
