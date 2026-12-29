package com.prismwave.app

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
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

/** A pill that shows the blurred cover colors behind it, like a little window of colored glass. */
fun Modifier.blurChip(shape: Shape): Modifier = composed {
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
        .clip(shape)
        .drawBehind {
            drawImage(
                art,
                dstOffset = IntOffset(-x.toInt(), -y.toInt()),
                dstSize = IntSize(root.width, root.height),
                colorFilter = RichColors,
                filterQuality = FilterQuality.Low
            )
            drawRect(Color.Black.copy(alpha = 0.22f))
        }
        .border(1.dp, Color.White.copy(alpha = 0.16f), shape)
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
