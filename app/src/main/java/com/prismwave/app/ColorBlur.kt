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

private val TextColors: ColorFilter = ColorFilter.colorMatrix(ColorMatrix().apply {
    setToSaturation(2.1f)
    this[0, 4] = 115f
    this[1, 4] = 115f
    this[2, 4] = 115f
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

/** A colorful blur across the whole top edge, both corners, fading out downwards. */
@Composable
fun CoverBlurTop(song: Song, height: Dp) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(height)
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to Color.Black,
                        0.10f to Color.Black.copy(alpha = 0.92f),
                        0.18f to Color.Black.copy(alpha = 0.50f),
                        0.28f to Color.Transparent
                    ),
                    blendMode = BlendMode.DstIn
                )
            }
    ) {
        BakedBlurCover(song, 40f, Modifier.fillMaxSize(), RichColors)
    }
}

/** A soft colorful band that fades in over the bottom of the cover and fades out again. */
@Composable
fun CoverBlurBand(song: Song, height: Dp) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(height)
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(
                    brush = Brush.verticalGradient(
                        0.52f to Color.Transparent,
                        0.68f to Color.Black.copy(alpha = 0.65f),
                        0.78f to Color.Black.copy(alpha = 0.90f),
                        1f to Color.Transparent
                    ),
                    blendMode = BlendMode.DstIn
                )
            }
    ) {
        BakedBlurCover(song, 40f, Modifier.fillMaxSize(), RichColors)
    }
}
