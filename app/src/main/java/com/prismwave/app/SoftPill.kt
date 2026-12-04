package com.prismwave.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp

/** The time and stream-info pill without any blur: a faint cover-colored tint and the same soft outline. */
fun Modifier.softPill(shape: Shape, art: Color): Modifier {
    val light = lerp(art, Color.White, 0.55f)
    return this
        .clip(shape)
        .background(light.copy(alpha = 0.10f))
        .border(0.8.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.08f))), shape)
}
