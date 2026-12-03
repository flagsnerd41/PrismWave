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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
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

/** distance between two ruler ticks (one tick = 0.05x) */
val RulerStep = 22.dp

// ------------------------------------------------------------ rolling number wheel

/**
 * One digit wheel. [pos] is the wheel position (3.0 = showing "3"); the digits above and below roll past it.
 * [motion] (0..1) is how fast it is moving: it adds a strong vertical motion blur, and is 0 when the wheel rests,
 * so the chosen digit is always sharp.
 */
@Composable
private fun WheelColumn(pos: Float, motion: Float, color: Color, fontSize: TextUnit, w: Dp, h: Dp) {
    val base = Math.floor(pos.toDouble()).toInt()
    val frac = pos - base
    Box(
        Modifier.size(w, h).clipToBounds().graphicsLayer {
            renderEffect = if (Build.VERSION.SDK_INT >= 31 && motion > 0.04f) {
                BlurEffect(0.1f, motion * 24.dp.toPx(), TileMode.Decal)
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

/** the next wheel up only turns while the wheel below it passes 9 -> 0, like an odometer */
private fun up(p: Float): Float {
    val b = Math.floor((p / 10f).toDouble()).toFloat()
    return b + (p - b * 10f - 9f).coerceIn(0f, 1f)
}

/** The speed readout (like 3.55x). Digits roll into place like an odometer, with a motion blur while they move. */
@Composable
fun RollingSpeed(value: Float, color: Color, fontSize: TextUnit = 60.sp) {
    val n = Math.round(value * 100f)
    val anim by animateFloatAsState(n.toFloat(), spring(dampingRatio = 1f, stiffness = 380f), label = "speedRoll")
    val density = LocalDensity.current
    val cellH = with(density) { fontSize.toDp() * 1.22f }
    // wide enough for the font, so no digit is ever cut at the sides
    val cellW = with(density) { fontSize.toDp() * 0.80f }
    val dotW = with(density) { fontSize.toDp() * 0.36f }
    val hund = anim
    val tenths = up(hund)
    val ones = up(tenths)
    val tT = up(n.toFloat())
    val tO = up(tT)
    val mH = (Math.abs(n - hund) / 4f).coerceIn(0f, 1f)
    val mT = (Math.abs(tT - tenths) * 0.9f).coerceIn(0f, 1f)
    val mO = (Math.abs(tO - ones) * 1.2f).coerceIn(0f, 1f)
    Row(verticalAlignment = Alignment.CenterVertically) {
        WheelColumn(ones, mO, color, fontSize, cellW, cellH)
        Box(Modifier.size(dotW, cellH), contentAlignment = Alignment.Center) {
            Text(".", color = color, fontSize = fontSize, fontFamily = PrismFont, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
        }
        WheelColumn(tenths, mT, color, fontSize, cellW, cellH)
        WheelColumn(hund, mH, color, fontSize, cellW, cellH)
        Box(Modifier.size(cellW, cellH), contentAlignment = Alignment.Center) {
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
 * A ruler that slides under a fixed middle mark. One tick is 0.05x. [value] is read while drawing (so it does not
 * recompose every frame). Dragging calls [onMove] with the change in speed; letting go calls [onRelease] with the
 * finger speed in px/s.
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
    val dragState = rememberDraggableState { dx -> move(-dx / pxPer * 0.05f) }
    val paint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { textAlign = android.graphics.Paint.Align.CENTER }
    }
    val cardShape = RoundedCornerShape(26.dp)
    Box(
        modifier
            .fillMaxWidth()
            .height(96.dp)
            .frosted(cardShape, Color.White.copy(alpha = 0.07f), 0.8f, popup = true, base = Color.White.copy(alpha = 0.06f))
            .border(
                0.8.dp,
                Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.05f))),
                cardShape
            )
    ) {
        Canvas(
            Modifier
                .fillMaxSize()
                .draggable(dragState, Orientation.Horizontal, onDragStopped = { v -> release(v) })
        ) {
            val cx = size.width / 2f
            val v20 = value() * 20f
            val half = (cx / pxPer).toInt() + 2
            val from = Math.floor(v20.toDouble()).toInt() - half
            val to = from + half * 2 + 2
            val top = 16.dp.toPx()
            paint.textSize = 13.sp.toPx()
            for (t in from..to) {
                if (t < 4 || t > 80) continue
                val x = cx + (t - v20) * pxPer
                val d = Math.abs(x - cx) / cx
                val a = (1f - d * d).coerceIn(0.06f, 1f)
                val major = t % 10 == 0
                val mid = t % 2 == 0
                val h = if (major) 34.dp.toPx() else if (mid) 24.dp.toPx() else 15.dp.toPx()
                drawLine(
                    Color.White.copy(alpha = (if (major) 0.8f else 0.5f) * a),
                    Offset(x, top), Offset(x, top + h),
                    strokeWidth = (if (major) 3.2.dp else 2.4.dp).toPx(), cap = StrokeCap.Round
                )
                if (major) {
                    paint.color = android.graphics.Color.argb((a * 210).toInt(), 255, 255, 255)
                    drawContext.canvas.nativeCanvas.drawText(
                        String.format(java.util.Locale.US, "%.1f", t / 20f), x, top + h + 20.dp.toPx(), paint
                    )
                }
            }
            // the middle mark: a rounded bar with a soft glow
            val y0 = 8.dp.toPx()
            val y1 = 58.dp.toPx()
            drawLine(accent.copy(alpha = 0.22f), Offset(cx, y0), Offset(cx, y1), strokeWidth = 11.dp.toPx(), cap = StrokeCap.Round)
            drawLine(accent, Offset(cx, y0), Offset(cx, y1), strokeWidth = 4.5.dp.toPx(), cap = StrokeCap.Round)
        }
    }
}
