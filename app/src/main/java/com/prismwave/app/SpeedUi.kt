package com.prismwave.app

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** distance between two ruler ticks (one tick = 0.1x) */
val RulerStep = 21.dp

// ------------------------------------------------------------ rolling number wheel

/**
 * One digit wheel. [pos] is the wheel position (3.0 = showing "3"); the digits above and below roll past it.
 * [motion] (0..1) is how fast it is moving: it adds a soft vertical motion blur, and is 0 when the wheel rests, so the
 * chosen digit is always sharp.
 */
@Composable
private fun WheelColumn(pos: Float, motion: Float, color: Color, fontSize: TextUnit, w: Dp, h: Dp) {
    val base = Math.floor(pos.toDouble()).toInt()
    val frac = pos - base
    Box(
        Modifier.size(w, h).clipToBounds().graphicsLayer {
            renderEffect = if (Build.VERSION.SDK_INT >= 31 && motion > 0.05f) {
                BlurEffect(0.1f, motion * 7.dp.toPx(), TileMode.Decal)
            } else null
        },
        contentAlignment = Alignment.Center
    ) {
        for (k in -1..2) {
            val digit = Math.floorMod(base + k, 10)
            Text(
                digit.toString(),
                color = color,
                fontSize = fontSize,
                fontFamily = PrismFont,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.graphicsLayer {
                    translationY = (k - frac) * h.toPx()
                    alpha = (1f - Math.abs(k - frac) * 0.6f).coerceIn(0f, 1f)
                }
            )
        }
    }
}

/** The speed readout (like 3.5x). Digits roll into place like an odometer, with a light motion blur while they move. */
@Composable
fun RollingSpeed(value: Float, color: Color, fontSize: TextUnit = 64.sp) {
    val n = Math.round(value * 10f)
    val anim by animateFloatAsState(n.toFloat(), spring(dampingRatio = 1f, stiffness = 400f), label = "speedRoll")
    val density = LocalDensity.current
    val cellH = with(density) { fontSize.toDp() * 1.22f }
    val cellW = with(density) { fontSize.toDp() * 0.62f }
    val dotW = with(density) { fontSize.toDp() * 0.3f }
    // the ones wheel only turns when the tenths wheel passes 9 -> 0, like an odometer
    val onesBase = Math.floor((anim / 10f).toDouble()).toFloat()
    val ones = onesBase + (anim - onesBase * 10f - 9f).coerceIn(0f, 1f)
    val motionTenths = (Math.abs(n - anim) / 2.5f).coerceIn(0f, 1f)
    val motionOnes = (Math.abs(Math.floor((n / 10f).toDouble()).toFloat() - ones) * 1.4f).coerceIn(0f, 1f)
    Row(verticalAlignment = Alignment.CenterVertically) {
        WheelColumn(ones, motionOnes, color, fontSize, cellW, cellH)
        Box(Modifier.size(dotW, cellH), contentAlignment = Alignment.Center) {
            Text(".", color = color, fontSize = fontSize, fontFamily = PrismFont, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
        }
        WheelColumn(anim, motionTenths, color, fontSize, cellW, cellH)
        Box(Modifier.width(cellW).height(cellH), contentAlignment = Alignment.Center) {
            Text("x", color = color, fontSize = fontSize, fontFamily = PrismFont, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
        }
    }
}

// ------------------------------------------------------------ ruler

/** The small arrow that points at the middle of the ruler. */
@Composable
fun RulerPointer(color: Color) {
    Canvas(Modifier.size(16.dp, 9.dp)) {
        val p = Path().apply {
            moveTo(0f, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width / 2f, size.height)
            close()
        }
        drawPath(p, color)
    }
}

/**
 * A ruler that slides under a fixed middle mark. [value] is read while drawing (so it does not recompose every frame).
 * Dragging calls [onMove] with the change in speed; letting go calls [onRelease] with the finger speed in px/s.
 */
@Composable
fun SpeedRuler(
    value: () -> Float,
    accent: Color,
    onMove: (Float) -> Unit,
    onRelease: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val pxPer = with(density) { RulerStep.toPx() }
    val move by rememberUpdatedState(onMove)
    val release by rememberUpdatedState(onRelease)
    val dragState = rememberDraggableState { dx -> move(-dx / pxPer * 0.1f) }
    val paint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { textAlign = android.graphics.Paint.Align.CENTER }
    }
    Canvas(
        modifier
            .fillMaxWidth()
            .height(84.dp)
            .draggable(dragState, Orientation.Horizontal, onDragStopped = { v -> release(v) })
    ) {
        val cx = size.width / 2f
        val v10 = value() * 10f
        val half = (cx / pxPer).toInt() + 2
        val from = Math.floor(v10.toDouble()).toInt() - half
        val to = from + half * 2 + 2
        paint.textSize = 13.sp.toPx()
        for (t in from..to) {
            if (t < 2 || t > 40) continue
            val x = cx + (t - v10) * pxPer
            val d = Math.abs(x - cx) / cx
            val a = (1f - d * d * 0.9f).coerceIn(0.1f, 1f)
            val major = t % 5 == 0
            val h = if (major) 40.dp.toPx() else 26.dp.toPx()
            drawLine(accent.copy(alpha = 0.75f * a), Offset(x, 0f), Offset(x, h), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
            if (major) {
                paint.color = android.graphics.Color.argb((a * 200).toInt(), 255, 255, 255)
                drawContext.canvas.nativeCanvas.drawText(
                    String.format(java.util.Locale.US, "%.1f", t / 10f), x, h + 20.dp.toPx(), paint
                )
            }
        }
        drawLine(accent, Offset(cx, 0f), Offset(cx, 46.dp.toPx()), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
    }
}
