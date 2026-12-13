package com.prismwave.app

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

private class PFace(val v: IntArray, val nx: Float, val ny: Float, val nz: Float)

// triangle corners (apex up) and the two ends of the prism
private val PX = floatArrayOf(0f, -0.87f, 0.87f)
private val PY = floatArrayOf(-1f, 0.5f, 0.5f)
private const val HALF_LEN = 0.85f

// vertex index: 0..2 = front triangle, 3..5 = back triangle
private val FACES = listOf(
    PFace(intArrayOf(3, 4, 5), 0f, 0f, -1f),
    PFace(intArrayOf(0, 1, 4, 3), -0.866f, -0.5f, 0f),
    PFace(intArrayOf(1, 2, 5, 4), 0f, 1f, 0f),
    PFace(intArrayOf(2, 0, 3, 5), 0.866f, -0.5f, 0f),
    PFace(intArrayOf(0, 1, 2), 0f, 0f, 1f)
)

/**
 * The Home prism: a real 3D glass prism that spins around its own axis. Every frame the 6 corners are turned
 * in 3D and projected with perspective, the 5 faces are sorted back to front, and each face is lit by
 * its own angle to the light: clear glass, a bright edge, and a rainbow that flashes across the sides that
 * catch the light. You see through the glass, so the far faces show behind the near ones.
 * Only the draw scope reads the animation, so nothing recomposes. Still in Lite mode.
 */
@Composable
fun GlassPrism3D(size: Dp, modifier: Modifier = Modifier) {
    val still = Opts.lite || LocalReduceMotion.current
    val t: State<Float>? = if (still) null else rememberInfiniteTransition(label = "prismSpin").animateFloat(
        0f, 1f, infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart), label = "prismT"
    )
    Box(modifier.size(size * 0.8f), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size * 0.8f)) {
            val spin = (t?.value ?: 0.09f) * 6.2831855f
            val tilt = -0.30f
            val cy = cos(spin)
            val sy = sin(spin)
            val cx = cos(tilt)
            val sx = sin(tilt)
            val u = this.size.minDimension * 0.30f
            val mx = this.size.width / 2f
            val my = this.size.height / 2f + u * 0.04f
            val camF = 4.2f

            // soft spectrum glow behind the glass
            drawCircle(
                Brush.radialGradient(
                    listOf(Color(0xFF4DCBFF).copy(alpha = 0.20f), Color(0xFFFF9F43).copy(alpha = 0.08f), Color.Transparent),
                    center = Offset(mx, my), radius = this.size.minDimension * 0.55f
                ),
                radius = this.size.minDimension * 0.55f, center = Offset(mx, my)
            )

            // turn and project the corners
            val sxs = FloatArray(6)
            val sys = FloatArray(6)
            val zs = FloatArray(6)
            for (i in 0 until 6) {
                val x = PX[i % 3]
                val y = PY[i % 3]
                val z = if (i < 3) HALF_LEN else -HALF_LEN
                val x1 = x * cy + z * sy
                val z1 = -x * sy + z * cy
                val y2 = y * cx - z1 * sx
                val z2 = y * sx + z1 * cx
                val k = camF / (camF - z2)
                sxs[i] = mx + x1 * k * u
                sys[i] = my + y2 * k * u
                zs[i] = z2
            }

            // light comes from the upper left, in front
            val lx = -0.45f
            val ly = -0.55f
            val lz = 0.70f
            val ll = sqrt(lx * lx + ly * ly + lz * lz)

            class Drawn(val f: PFace, val depth: Float, val facing: Float, val lit: Float)
            val list = FACES.map { f ->
                // normal turned the same way as the corners
                val x1 = f.nx * cy + f.nz * sy
                val z1 = -f.nx * sy + f.nz * cy
                val y2 = f.ny * cx - z1 * sx
                val z2 = f.ny * sx + z1 * cx
                val lit = max(0f, (x1 * lx + y2 * ly + z2 * lz) / ll)
                var d = 0f
                for (i in f.v) d += zs[i]
                Drawn(f, d / f.v.size, z2, lit)
            }.sortedBy { it.depth }

            val stroke = (u * 0.035f).coerceAtLeast(1f)
            for (d in list) {
                val path = Path()
                d.f.v.forEachIndexed { i, vi ->
                    if (i == 0) path.moveTo(sxs[vi], sys[vi]) else path.lineTo(sxs[vi], sys[vi])
                }
                path.close()
                val front = d.facing > 0f
                val body = if (front) 0.10f + 0.26f * d.lit else 0.05f + 0.07f * d.lit
                val a = d.f.v[0]
                val b = d.f.v[d.f.v.size / 2]
                val glass = Brush.linearGradient(
                    listOf(
                        Color(0xFFEAF8FF).copy(alpha = body + 0.14f * d.lit),
                        Color(0xFF7FC8FF).copy(alpha = body * 0.8f),
                        Color(0xFF2A4C8F).copy(alpha = body * 0.9f)
                    ),
                    start = Offset(sxs[a], sys[a]), end = Offset(sxs[b], sys[b])
                )
                drawPath(path, glass)
                // the rainbow only flashes across a side while it catches the light
                val spec = if (front && d.f.nz == 0f) max(0f, d.lit - 0.45f) * 1.8f else 0f
                if (spec > 0.02f) {
                    val rb = Brush.linearGradient(
                        listOf(
                            Color(0xFFFF4D6D).copy(alpha = 0.40f * spec),
                            Color(0xFFFFC14D).copy(alpha = 0.40f * spec),
                            Color(0xFF6BFF8F).copy(alpha = 0.34f * spec),
                            Color(0xFF4DCBFF).copy(alpha = 0.40f * spec),
                            Color(0xFF9D6BFF).copy(alpha = 0.40f * spec)
                        ),
                        start = Offset(sxs[a], sys[a]), end = Offset(sxs[b], sys[b])
                    )
                    drawPath(path, rb)
                }
                // a bright slim highlight on the lit faces
                if (front && d.lit > 0.35f) {
                    drawPath(path, Color.White.copy(alpha = 0.16f * (d.lit - 0.35f)))
                }
                // the edge of the glass: wide soft line, then a crisp bright one
                val hue = ((spin * 57.29578f) + d.f.v[0] * 55f) % 360f
                val edgeA = if (front) 0.92f else 0.38f
                drawPath(path, Color.hsv(hue, 0.35f, 1f, edgeA * 0.22f), style = Stroke(stroke * 3.4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(path, Color.hsv(hue, 0.22f, 1f, edgeA), style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}
