package com.prismwave.app

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset

/**
 * Sliding text fades out at both sides. The area is widened by [width] on each side, so give the text the same
 * horizontal padding after basicMarquee and it rests exactly where it was.
 */
fun Modifier.edgeFade(width: Dp = 14.dp): Modifier = this
    .layout { m, c ->
        val p = width.roundToPx()
        val placed = m.measure(c.offset(horizontal = p * 2))
        layout((placed.width - p * 2).coerceAtLeast(0), placed.height) { placed.place(-p, 0) }
    }
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val f = (width.toPx() * 1.6f / size.width).coerceIn(0f, 0.45f)
        drawRect(
            Brush.horizontalGradient(0f to Color.Transparent, f to Color.Black, 1f - f to Color.Black, 1f to Color.Transparent),
            blendMode = BlendMode.DstIn
        )
    }
