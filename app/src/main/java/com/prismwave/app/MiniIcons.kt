package com.prismwave.app

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke

/** Simple rounded mini player icons. 0 = play, 1 = pause, 2 = next */
@Composable
fun MiniIcon(kind: Int, color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val u = size.minDimension / 24f
        fun line(x: Float, w: Float) =
            drawLine(color, Offset(x * u, 6.5f * u), Offset(x * u, 17.5f * u), w * u, StrokeCap.Round)
        fun triangle(left: Float, right: Float) {
            val p = Path().apply {
                moveTo(left * u, 6.5f * u)
                lineTo(right * u, 12f * u)
                lineTo(left * u, 17.5f * u)
                close()
            }
            drawPath(p, color)
            drawPath(p, color, style = Stroke(2.4f * u, join = StrokeJoin.Round))
        }
        when (kind) {
            0 -> triangle(8.5f, 18f)
            1 -> { line(8.5f, 3.4f); line(15.5f, 3.4f) }
            else -> { triangle(6f, 14f); line(18.5f, 2.6f) }
        }
    }
}
