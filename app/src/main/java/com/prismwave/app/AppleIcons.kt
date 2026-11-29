package com.prismwave.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Menu icons in the Apple Music look (rounded, even stroke, filled when chosen).
 * kind 0 = Home, 1 = Library, 2 = Settings, 3 = Search.
 * They keep the liquid glass look because they use the same liquidGlyph() as the old icons.
 */
@Composable
fun AppleIcon(kind: Int, selected: Boolean, color: Color, size: Dp = 27.dp) {
    val fill by animateFloatAsState(if (selected) 1f else 0f, tween(300), label = "aiFill")
    val pop = remember { Animatable(1f) }
    LaunchedEffect(selected) {
        if (selected) {
            pop.snapTo(0.78f)
            pop.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 380f))
        }
    }
    Canvas(
        Modifier.size(size).graphicsLayer {
            scaleX = pop.value
            scaleY = pop.value
        }.liquidGlyph()
    ) {
        val w = this.size.width
        val sw = w * 0.085f
        val line = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val tint = color.copy(alpha = 0.92f * fill)
        when (kind) {
            0 -> {
                val house = Path().apply {
                    fillType = PathFillType.EvenOdd
                    moveTo(0.50f * w, 0.11f * w)
                    lineTo(0.93f * w, 0.47f * w)
                    lineTo(0.83f * w, 0.47f * w)
                    lineTo(0.83f * w, 0.80f * w)
                    quadraticBezierTo(0.83f * w, 0.89f * w, 0.74f * w, 0.89f * w)
                    lineTo(0.26f * w, 0.89f * w)
                    quadraticBezierTo(0.17f * w, 0.89f * w, 0.17f * w, 0.80f * w)
                    lineTo(0.17f * w, 0.47f * w)
                    lineTo(0.07f * w, 0.47f * w)
                    close()
                    // the door is a hole when the icon is filled
                    addRect(Rect(0.41f * w, 0.60f * w, 0.59f * w, 0.89f * w))
                }
                drawPath(house, tint, style = Fill)
                drawPath(house, color, style = line)
            }
            1 -> {
                // two thin cards behind, a front card with a music note
                drawLine(color.copy(alpha = 0.55f), Offset(0.26f * w, 0.13f * w), Offset(0.74f * w, 0.13f * w), strokeWidth = sw * 0.9f, cap = StrokeCap.Round)
                drawLine(color.copy(alpha = 0.75f), Offset(0.18f * w, 0.22f * w), Offset(0.82f * w, 0.22f * w), strokeWidth = sw * 0.9f, cap = StrokeCap.Round)
                val tl = Offset(0.10f * w, 0.31f * w)
                val sz = Size(0.80f * w, 0.59f * w)
                drawRoundRect(tint, tl, sz, CornerRadius(0.14f * w))
                drawRoundRect(color, tl, sz, CornerRadius(0.14f * w), style = line)
                val note = lerp(color, Color(0xFF14111A), fill)
                drawCircle(note, 0.075f * w, Offset(0.42f * w, 0.74f * w))
                drawLine(note, Offset(0.485f * w, 0.72f * w), Offset(0.485f * w, 0.48f * w), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(note, Offset(0.485f * w, 0.48f * w), Offset(0.63f * w, 0.54f * w), strokeWidth = sw, cap = StrokeCap.Round)
            }
            2 -> {
                val c = Offset(0.5f * w, 0.5f * w)
                val gear = Path().apply {
                    fillType = PathFillType.EvenOdd
                    val rOut = 0.44f * w
                    val rIn = 0.33f * w
                    var first = true
                    for (i in 0 until 8) {
                        val a0 = i * 45f
                        val pts = floatArrayOf(a0 - 17f, rIn, a0 - 9f, rOut, a0 + 9f, rOut, a0 + 17f, rIn)
                        var j = 0
                        while (j < pts.size) {
                            val a = pts[j] * PI.toFloat() / 180f
                            val r = pts[j + 1]
                            val x = c.x + cos(a) * r
                            val y = c.y + sin(a) * r
                            if (first) {
                                moveTo(x, y)
                                first = false
                            } else {
                                lineTo(x, y)
                            }
                            j += 2
                        }
                    }
                    close()
                    addOval(Rect(c, 0.13f * w))
                }
                drawPath(gear, tint, style = Fill)
                drawPath(gear, color, style = line)
            }
            else -> {
                val c = Offset(0.44f * w, 0.44f * w)
                drawCircle(tint.copy(alpha = 0.40f * fill), 0.27f * w, c)
                drawCircle(color, 0.27f * w, c, style = line)
                drawLine(color, Offset(0.64f * w, 0.64f * w), Offset(0.87f * w, 0.87f * w), strokeWidth = sw * 1.25f, cap = StrokeCap.Round)
            }
        }
    }
}
