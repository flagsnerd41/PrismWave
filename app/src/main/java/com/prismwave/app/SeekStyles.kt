package com.prismwave.app

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// The five progress bars of the player. Inspired by Android's squiggly media progress (Material 3 Expressive),
// the Material 3 Expressive pill handle with a scrub label, SoundCloud-style waveforms and Apple Music's thick bar.
// While you slide, the bar follows your finger and the song jumps when you let go (one smooth seek, not hundreds).

/**
 * The touch part shared by all bars. [draw] gets the progress (0..1), how much the finger is down (0..1, springy)
 * and whether a drag is going on.
 */
@Composable
private fun SeekTouch(
    position: () -> Float,
    max: Float,
    onSeek: (Float) -> Unit,
    height: Dp,
    draw: DrawScope.(frac: Float, press: Float, dragging: Boolean) -> Unit
) {
    var dragFrac by remember { mutableStateOf<Float?>(null) }
    val press by animateFloatAsState(if (dragFrac != null) 1f else 0f, spring(dampingRatio = 0.62f, stiffness = 520f), label = "seekPress")
    Box(
        Modifier
            .fillMaxWidth()
            .height(height)
            .pointerInput(max) {
                detectTapGestures { off -> onSeek((off.x / size.width).coerceIn(0f, 1f) * max) }
            }
            .pointerInput(max) {
                detectHorizontalDragGestures(
                    onDragStart = { o -> dragFrac = (o.x / size.width).coerceIn(0f, 1f) },
                    onDragEnd = {
                        dragFrac?.let { onSeek(it * max) }
                        dragFrac = null
                    },
                    onDragCancel = { dragFrac = null }
                ) { change, _ ->
                    change.consume()
                    dragFrac = (change.position.x / size.width).coerceIn(0f, 1f)
                }
            }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            draw(dragFrac ?: (position() / max.coerceAtLeast(1f)).coerceIn(0f, 1f), press, dragFrac != null)
        }
    }
}

private fun clock(sec: Float): String {
    val t = sec.toInt().coerceAtLeast(0)
    return (t / 60).toString() + ":" + (t % 60).toString().padStart(2, '0')
}

// ------------------------------------------------------------ 1. squiggle (waves while the music plays)

@Composable
fun SquiggleSeek(position: () -> Float, max: Float, onSeek: (Float) -> Unit, color: Color, playing: Boolean) {
    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(playing) {
        if (playing) {
            var last = 0L
            while (true) {
                androidx.compose.runtime.withFrameNanos { t ->
                    if (last != 0L) phase += (t - last) / 1_000_000_000f * 4.2f
                    last = t
                }
            }
        }
    }
    // the wave grows when the music plays and goes flat when it stops or while you slide
    val grow by animateFloatAsState(if (playing) 1f else 0f, androidx.compose.animation.core.tween(700), label = "squiggleGrow")
    SeekTouch(position, max, onSeek, 44.dp) { frac, press, _ ->
        val amp = 3.4.dp.toPx() * grow * (1f - press)
        val cy = size.height / 2f
        val gap = 7.dp.toPx()
        val tx = (size.width * frac).coerceIn(0f, size.width)
        val st = 4.dp.toPx()
        val waveLen = 30.dp.toPx()
        // quiet part after the handle
        if (tx + gap < size.width) {
            drawLine(color.copy(alpha = 0.26f), Offset(tx + gap, cy), Offset(size.width, cy), st, StrokeCap.Round)
        }
        // the wave before the handle, calming down toward it
        val end = (tx - gap).coerceAtLeast(0f)
        if (end > 0f) {
            val path = Path()
            var x = 0f
            val step = 3.dp.toPx()
            while (x <= end) {
                val calm = ((end - x) / (24.dp.toPx())).coerceIn(0f, 1f)
                val y = cy + amp * calm * Math.sin((x / waveLen * 2f * Math.PI + phase).toDouble()).toFloat()
                if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
                x += step
            }
            drawPath(path, color, style = Stroke(width = st, cap = StrokeCap.Round))
        }
        val hw = (4.dp.toPx()) * (1f - 0.35f * press)
        val hh = (24.dp.toPx()) + 8.dp.toPx() * press
        drawRoundRect(color, Offset(tx - hw / 2f, cy - hh / 2f), Size(hw, hh), CornerRadius(hw / 2f))
    }
}

// ------------------------------------------------------------ 2. pill handle with a time label

@Composable
fun PillSeek(position: () -> Float, max: Float, onSeek: (Float) -> Unit, color: Color, light: Color) {
    val paint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = android.graphics.Paint.Align.CENTER
            isFakeBoldText = true
        }
    }
    SeekTouch(position, max, onSeek, 56.dp) { frac, press, _ ->
        val cy = size.height * 0.68f
        val th = (8.dp.toPx()) + 2.dp.toPx() * press
        val gap = 6.dp.toPx() + 2.dp.toPx() * press
        val tx = (size.width * frac).coerceIn(0f, size.width)
        val inactive = color.copy(alpha = 0.24f)
        if (tx + gap < size.width) {
            drawRoundRect(inactive, Offset(tx + gap, cy - th / 2f), Size(size.width - tx - gap, th), CornerRadius(th / 2f))
        }
        val aw = tx - gap
        if (aw > 0f) {
            drawRoundRect(
                Brush.horizontalGradient(listOf(color, light), 0f, aw.coerceAtLeast(1f)),
                Offset(0f, cy - th / 2f), Size(aw, th), CornerRadius(th / 2f)
            )
        }
        val hw = 6.dp.toPx() * (1f - 0.2f * press)
        val hh = 30.dp.toPx() + 8.dp.toPx() * press
        drawRoundRect(light, Offset(tx - hw / 2f, cy - hh / 2f), Size(hw, hh), CornerRadius(hw / 2f))
        // the time pops up above the handle while you slide
        if (press > 0.02f) {
            val label = clock(frac * max)
            paint.textSize = 14.sp.toPx()
            paint.color = android.graphics.Color.argb((press * 255).toInt().coerceIn(0, 255), 20, 20, 24)
            val bw = 50.dp.toPx()
            val bh = 26.dp.toPx()
            val bx = (tx - bw / 2f).coerceIn(0f, size.width - bw)
            val by = cy - hh / 2f - bh - 6.dp.toPx() * press
            drawRoundRect(light.copy(alpha = press), Offset(bx, by), Size(bw, bh), CornerRadius(bh / 2f))
            drawContext.canvas.nativeCanvas.drawText(label, bx + bw / 2f, by + bh * 0.70f, paint)
        }
    }
}

// ------------------------------------------------------------ 3. waveform bars

@Composable
fun WaveformSeek(position: () -> Float, max: Float, onSeek: (Float) -> Unit, color: Color, seed: Int) {
    // the same song always gets the same wave: smooth random peaks made from the song id
    val heights = remember(seed) {
        val r = java.util.Random(seed.toLong())
        val raw = FloatArray(160) { 0.18f + r.nextFloat() * 0.82f }
        FloatArray(160) { i ->
            val a = raw[(i - 1).coerceAtLeast(0)]
            val b = raw[i]
            val c = raw[(i + 1).coerceAtMost(159)]
            (a * 0.25f + b * 0.5f + c * 0.25f).coerceIn(0.15f, 1f)
        }
    }
    SeekTouch(position, max, onSeek, 52.dp) { frac, press, _ ->
        val barW = 3.dp.toPx()
        val gap = 2.6.dp.toPx()
        val n = ((size.width + gap) / (barW + gap)).toInt().coerceIn(8, 160)
        val used = n * barW + (n - 1) * gap
        val x0 = (size.width - used) / 2f
        val maxH = size.height * 0.92f
        val cy = size.height / 2f
        val tx = size.width * frac
        for (i in 0 until n) {
            val x = x0 + i * (barW + gap)
            val played = x + barW / 2f <= tx
            // the bars near the finger swell while you slide
            val near = Math.exp((-Math.pow(((x - tx) / 36.dp.toPx()).toDouble(), 2.0))).toFloat()
            val h = (heights[(i * 160 / n).coerceIn(0, 159)] * maxH * (1f + 0.22f * near * press)).coerceAtMost(size.height)
            drawRoundRect(
                if (played) color else color.copy(alpha = 0.28f),
                Offset(x, cy - h / 2f), Size(barW, h), CornerRadius(barW / 2f)
            )
        }
    }
}

// ------------------------------------------------------------ 4. glow line

@Composable
fun GlowSeek(position: () -> Float, max: Float, onSeek: (Float) -> Unit, color: Color, light: Color) {
    SeekTouch(position, max, onSeek, 40.dp) { frac, press, _ ->
        val cy = size.height / 2f
        val tx = size.width * frac
        val st = 4.dp.toPx() + 1.dp.toPx() * press
        drawLine(color.copy(alpha = 0.20f), Offset(0f, cy), Offset(size.width, cy), st, StrokeCap.Round)
        if (tx > 0f) {
            // soft glow under the lit part
            drawLine(color.copy(alpha = 0.10f + 0.06f * press), Offset(0f, cy), Offset(tx, cy), st + 14.dp.toPx(), StrokeCap.Round)
            drawLine(color.copy(alpha = 0.18f + 0.08f * press), Offset(0f, cy), Offset(tx, cy), st + 8.dp.toPx(), StrokeCap.Round)
            drawLine(
                Brush.horizontalGradient(listOf(color.copy(alpha = 0.55f), light), 0f, tx.coerceAtLeast(1f)),
                Offset(0f, cy), Offset(tx, cy), st, StrokeCap.Round
            )
        }
        drawCircle(light.copy(alpha = 0.22f + 0.12f * press), 13.dp.toPx() + 5.dp.toPx() * press, Offset(tx, cy))
        drawCircle(Color.White, 5.5.dp.toPx() + 2.5.dp.toPx() * press, Offset(tx, cy))
    }
}

// ------------------------------------------------------------ 5. thick pill (Apple Music style)

@Composable
fun ThickPillSeek(position: () -> Float, max: Float, onSeek: (Float) -> Unit, color: Color, light: Color) {
    SeekTouch(position, max, onSeek, 36.dp) { frac, press, _ ->
        val h = 10.dp.toPx() + 6.dp.toPx() * press
        val top = (size.height - h) / 2f
        val tx = size.width * frac
        drawRoundRect(color.copy(alpha = 0.26f), Offset(0f, top), Size(size.width, h), CornerRadius(h / 2f))
        val w = tx.coerceAtLeast(h)
        drawRoundRect(
            Brush.horizontalGradient(listOf(color.copy(alpha = 0.78f), light), 0f, w.coerceAtLeast(1f)),
            Offset(0f, top), Size(w.coerceAtMost(size.width), h), CornerRadius(h / 2f)
        )
        // the tiny dot at the end of the lit part
        drawCircle(Color.White.copy(alpha = 0.95f), 2.4.dp.toPx() + 0.8.dp.toPx() * press, Offset((w - h / 2f).coerceAtLeast(h / 2f), size.height / 2f))
    }
}
