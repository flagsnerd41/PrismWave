package com.prismwave.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Menu icons: soft rounded shapes, outline when idle and solid when chosen.
 * kind 0 = Home, 1 = Library (stacked albums), 2 = Settings (sliders), 3 = Search.
 * Idle icons pick up the color behind them (Icon blur).
 */
@Composable
fun PrismNavIcon(kind: Int, selected: Boolean, color: Color, size: Dp = 27.dp) {
    IconBlur.init(LocalContext.current.applicationContext)
    val pop = remember { Animatable(1f) }
    LaunchedEffect(selected) {
        if (selected) {
            pop.snapTo(0.75f)
            pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 380f))
        }
    }
    val blur = if (IconBlur.on) Modifier.glassBleed(if (selected) 0f else 0.9f, 0.5f) else Modifier
    Canvas(
        Modifier
            .size(size)
            .graphicsLayer {
                scaleX = pop.value
                scaleY = pop.value
            }
            .then(blur)
    ) {
        val u = this.size.width / 24f
        val line = Stroke(2.2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun bar(x1: Float, x2: Float, y: Float) =
            drawLine(color, Offset(x1 * u, y * u), Offset(x2 * u, y * u), 2.2f * u, StrokeCap.Round)
        when (kind) {
            0 -> {
                // an arched doorway house
                val house = Path().apply {
                    moveTo(4f * u, 10.5f * u)
                    quadraticBezierTo(4f * u, 9.4f * u, 5f * u, 8.6f * u)
                    lineTo(10.5f * u, 4f * u)
                    quadraticBezierTo(12f * u, 2.9f * u, 13.5f * u, 4f * u)
                    lineTo(19f * u, 8.6f * u)
                    quadraticBezierTo(20f * u, 9.4f * u, 20f * u, 10.5f * u)
                    lineTo(20f * u, 18f * u)
                    quadraticBezierTo(20f * u, 21f * u, 17f * u, 21f * u)
                    lineTo(15f * u, 21f * u)
                    lineTo(15f * u, 16f * u)
                    cubicTo(15f * u, 12f * u, 9f * u, 12f * u, 9f * u, 16f * u)
                    lineTo(9f * u, 21f * u)
                    lineTo(7f * u, 21f * u)
                    quadraticBezierTo(4f * u, 21f * u, 4f * u, 18f * u)
                    close()
                }
                if (selected) drawPath(house, color)
                drawPath(house, color, style = line)
            }
            1 -> {
                bar(8f, 16f, 3.5f)
                bar(5.5f, 18.5f, 7f)
                val top = Offset(3.5f * u, 10.5f * u)
                val box = Size(17f * u, 10.5f * u)
                val r = CornerRadius(3.5f * u)
                if (selected) drawRoundRect(color, top, box, r)
                drawRoundRect(color, top, box, r, style = line)
            }
            2 -> {
                for (i in 0..1) {
                    val y = 8f + 8f * i
                    bar(3.5f, 20.5f, y)
                    drawCircle(color, 3.2f * u, Offset((if (i == 0) 15f else 9f) * u, y * u))
                }
            }
            else -> {
                val c = Offset(10.5f * u, 10.5f * u)
                if (selected) drawCircle(color.copy(alpha = 0.35f), 7f * u, c)
                drawCircle(color, 7f * u, c, style = line)
                drawLine(color, Offset(16f * u, 16f * u), Offset(20.5f * u, 20.5f * u), 2.8f * u, StrokeCap.Round)
            }
        }
    }
}
