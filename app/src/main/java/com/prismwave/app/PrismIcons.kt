package com.prismwave.app

import kotlinx.coroutines.launch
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
    if (kind == 2) {
        LiveNavIcon(2, selected, color, size)
        return
    }
    IconBlur.init(androidx.compose.ui.platform.LocalContext.current.applicationContext)
    val pop = remember { Animatable(1f) }
    val tilt = remember { Animatable(0f) }
    LaunchedEffect(selected) {
        if (selected) {
            pop.snapTo(0.7f)
            tilt.snapTo(if (kind == 3) -30f else -10f)
            kotlinx.coroutines.coroutineScope {
                launch { pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 380f)) }
                launch { tilt.animateTo(0f, spring(dampingRatio = 0.35f, stiffness = 260f)) }
            }
        }
    }
    val d = when (kind) {
        0 -> if (selected) Ph.HOME_ON else Ph.HOME
        1 -> if (selected) Ph.LIB_ON else Ph.LIB
        else -> if (selected) Ph.SEARCH_ON else Ph.SEARCH
    }
    PhIcon(
        d, color, size,
        Modifier
            .graphicsLayer {
                scaleX = pop.value
                scaleY = pop.value
                rotationZ = tilt.value
            }
            .liquidGlyph(if (selected) 0.3.dp else 1.dp, if (selected) color else null)
    )
}
