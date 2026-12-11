package com.prismwave.app

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.runtime.State
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

private val SPECTRUM = listOf(0xFFFF4D5EL, 0xFFFF9F43L, 0xFFFFE66DL, 0xFF5CE28AL, 0xFF4DCBFFL, 0xFF6C7BFFL, 0xFFB56CFFL).map { Color(it) }

private class PV(val x: Float, val y: Float, val z: Float)
private class PFace(val pts: List<PV>, val n: PV, val side: Boolean) {
    val depth: Float = pts.map { it.z }.average().toFloat()
}

/**
 * A real 3D triangular glass prism: 5 faces rotated in 3D, depth sorted, lit with a fixed light,
 * Fresnel edges, a moving specular sliver and spectrum dispersion. One cheap Canvas, no bitmaps.
 * It only redraws (never recomposes) while it turns; it stops with the app and stays still in Lite mode.
 */
@Composable
fun GlassPrism3D(size: Dp, modifier: Modifier = Modifier) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val still = Opts.lite || LocalReduceMotion.current
    val spin: State<Float>? = if (still) null else rememberInfiniteTransition(label = "prism3d").animateFloat(
        0f, 360f, infiniteRepeatable(tween(16000, easing = LinearEasing), RepeatMode.Restart), label = "prismSpin"
    )
    val paths = remember { List(5) { Path() } }
    Canvas(modifier.size(size)) {
        val deg = spin?.value ?: 28f
        drawPrism(Math.toRadians(deg.toDouble()).toFloat(), dark, paths)
    }
}

private fun DrawScope.drawPrism(theta: Float, dark: Boolean, paths: List<Path>) {
    val w = size.width
    val h = size.height
    val u = h * 0.5f
    val cT = cos(theta)
    val sT = sin(theta)
    val phi = 0.30f
    val cP = cos(phi)
    val sP = sin(phi)
    val focal = 5f
    fun rot(x: Float, y: Float, z: Float): PV {
        val x1 = x * cT + z * sT
        val z1 = -x * sT + z * cT
        return PV(x1, y * cP - z1 * sP, y * sP + z1 * cP)
    }
    fun scr(v: PV): Offset {
        val k = focal / (focal - v.z)
        return Offset(w / 2f + v.x * u * k, h / 2f - v.y * u * k)
    }
    val hy = 0.75f
    val ang = FloatArray(3) { Math.toRadians(90.0 + 120.0 * it).toFloat() }
    val top = List(3) { rot(cos(ang[it]), hy, sin(ang[it])) }
    val bot = List(3) { rot(cos(ang[it]), -hy, sin(ang[it])) }
    val faces = ArrayList<PFace>()
    for (k in 0 until 3) {
        val j = (k + 1) % 3
        val mid = ang[k] + Math.toRadians(60.0).toFloat()
        faces.add(PFace(listOf(top[k], top[j], bot[j], bot[k]), rot(cos(mid), 0f, sin(mid)), true))
    }
    faces.add(PFace(top, rot(0f, 1f, 0f), false))
    faces.add(PFace(bot, rot(0f, -1f, 0f), false))
    faces.sortBy { it.depth }

    // light from the upper left front
    val ll = sqrt(0.45f * 0.45f + 0.75f * 0.75f + 0.5f * 0.5f)
    val lx = -0.45f / ll
    val ly = 0.75f / ll
    val lz = 0.5f / ll
    val hx = lx
    val hyv = ly
    val hz = lz + 1f
    val hl = sqrt(hx * hx + hyv * hyv + hz * hz)

    val hi = if (dark) Color(0xFFEAF4FF) else Color(0xFFB9CCEA)
    val lo = if (dark) Color(0xFF7FA8FF) else Color(0xFF5E7FB5)
    val rim = if (dark) Color.White else Color(0xFF1E2A44)
    val m = if (dark) 1f else 1.7f
    val sw = 1.1f * density

    faces.forEachIndexed { idx, f ->
        val sp = f.pts.map { scr(it) }
        val path = paths[idx]
        path.reset()
        sp.forEachIndexed { i, o -> if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y) }
        path.close()
        val front = f.n.z > 0f
        val nz = f.n.z.coerceIn(-1f, 1f)
        val b = path.getBounds()
        val diff = max(0f, f.n.x * lx + f.n.y * ly + f.n.z * lz)
        val fres = (1f - nz) * (1f - nz)

        // glass body
        if (front) {
            val a1 = ((0.10f + 0.24f * diff + 0.30f * fres) * m).coerceAtMost(0.85f)
            val a2 = ((0.04f + 0.10f * diff + 0.22f * fres) * m).coerceAtMost(0.85f)
            drawPath(path, Brush.linearGradient(listOf(hi.copy(alpha = a1), lo.copy(alpha = a2)), start = b.topLeft, end = b.bottomRight))
        } else {
            drawPath(path, Brush.linearGradient(listOf(hi.copy(alpha = 0.07f * m), lo.copy(alpha = 0.03f * m)), start = b.topLeft, end = b.bottomRight))
        }

        if (f.side) {
            val left = Offset((sp[0].x + sp[3].x) / 2f, (sp[0].y + sp[3].y) / 2f)
            val right = Offset((sp[1].x + sp[2].x) / 2f, (sp[1].y + sp[2].y) / 2f)
            val hgt = sp[3].y - sp[0].y
            // spectrum dispersion: strongest when the face is turned about 60 degrees from the viewer
            val dv = if (front) 1f - abs(nz - 0.5f) / 0.5f else 0.7f * (1f - abs(-nz - 0.5f) / 0.5f)
            val disp = 0.10f + 0.90f * dv.coerceIn(0f, 1f)
            val aBand = (if (front) 0.55f else 0.30f) * disp * (if (dark) 1f else 0.8f)
            val st = ArrayList<Pair<Float, Color>>()
            st.add(0f to SPECTRUM[0].copy(alpha = 0f))
            SPECTRUM.forEachIndexed { i, c -> st.add((0.16f + 0.68f * i / 6f) to c.copy(alpha = aBand)) }
            st.add(1f to SPECTRUM[6].copy(alpha = 0f))
            drawPath(
                path,
                Brush.linearGradient(
                    colorStops = st.toTypedArray(),
                    start = Offset(left.x, left.y - 0.25f * hgt),
                    end = Offset(right.x, right.y + 0.25f * hgt)
                ),
                blendMode = if (dark) BlendMode.Plus else BlendMode.SrcOver
            )
            if (front) {
                // a narrow bright sliver that slides across the face as it turns
                val d = (f.n.x * hx + f.n.y * hyv + f.n.z * hz) / hl
                val spec = max(0f, d).pow(24f)
                if (spec > 0.02f) {
                    val tc = (0.5f + 0.35f * f.n.x).coerceIn(0.15f, 0.85f)
                    drawPath(
                        path,
                        Brush.linearGradient(
                            colorStops = arrayOf(
                                0f to Color.White.copy(alpha = 0f),
                                (tc - 0.09f) to Color.White.copy(alpha = 0f),
                                tc to Color.White.copy(alpha = 0.85f * spec),
                                (tc + 0.09f) to Color.White.copy(alpha = 0f),
                                1f to Color.White.copy(alpha = 0f)
                            ),
                            start = left, end = right
                        )
                    )
                }
            }
        }

        // edges, with a hair of colour fringe on the front faces
        if (front) {
            translate(left = 0.7f * density) { drawPath(path, Color(0xFFFF5A6E).copy(alpha = 0.22f), style = Stroke(sw)) }
            translate(left = -0.7f * density) { drawPath(path, Color(0xFF5A8CFF).copy(alpha = 0.22f), style = Stroke(sw)) }
            drawPath(path, rim.copy(alpha = (0.40f + 0.35f * fres).coerceAtMost(0.8f)), style = Stroke(sw, join = StrokeJoin.Round))
            if (!f.side) {
                // the top lid: a smaller triangle inside gives the glass its thickness
                val cx = sp.map { it.x }.average().toFloat()
                val cy = sp.map { it.y }.average().toFloat()
                val inner = Path()
                sp.forEachIndexed { i, o ->
                    val x = cx + (o.x - cx) * 0.68f
                    val y = cy + (o.y - cy) * 0.68f
                    if (i == 0) inner.moveTo(x, y) else inner.lineTo(x, y)
                }
                inner.close()
                drawPath(inner, rim.copy(alpha = 0.22f), style = Stroke(sw * 0.8f, join = StrokeJoin.Round))
            }
        } else {
            drawPath(path, rim.copy(alpha = 0.16f), style = Stroke(sw * 0.8f, join = StrokeJoin.Round))
        }
    }
}
