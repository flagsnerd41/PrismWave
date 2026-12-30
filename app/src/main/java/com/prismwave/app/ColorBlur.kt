package com.prismwave.app

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

/** Blurred cover used behind the small text pills. Null means no pills. */
val LocalChipArt = compositionLocalOf<ImageBitmap?> { null }

/** Makes the blurred cover richer, so the blur never looks grey. */
val RichColors: ColorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1.9f) })

// rich color, squeezed into a light range so bright covers do not turn the letters plain white
private val TextColors: ColorFilter = ColorFilter.colorMatrix(ColorMatrix().apply {
    setToSaturation(2.4f)
    for (row in 0..2) {
        for (col in 0..2) this[row, col] = this[row, col] * 0.6f
        this[row, 4] = 100f
    }
})

/** Fills the letters themselves with the blurred cover colors behind them (lifted a bit so they stay readable). */
fun Modifier.blurText(): Modifier = composed {
    val art = LocalChipArt.current ?: return@composed this
    val root = LocalView.current
    var x by remember { mutableStateOf(0f) }
    var y by remember { mutableStateOf(0f) }
    this
        .onGloballyPositioned {
            val p = it.positionInRoot()
            x = p.x
            y = p.y
        }
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            // same crop as the full screen blurred backdrop, so the colors line up
            val side = maxOf(root.width, root.height)
            drawImage(
                art,
                dstOffset = IntOffset(((root.width - side) / 2 - x).toInt(), -y.toInt()),
                dstSize = IntSize(side, side),
                colorFilter = TextColors,
                blendMode = BlendMode.SrcIn,
                filterQuality = FilterQuality.Low
            )
        }
}
