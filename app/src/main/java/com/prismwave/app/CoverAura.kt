package com.prismwave.app

import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import kotlin.math.cos
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlin.math.abs
import kotlin.math.sin

// Moving glow made only from colors that are really on the cover.
private val paletteCache = LruCache<String, List<Color>>(60)

private fun rgbDistance(a: Int, b: Int): Int =
    abs((a shr 16 and 255) - (b shr 16 and 255)) + abs((a shr 8 and 255) - (b shr 8 and 255)) + abs((a and 255) - (b and 255))

/** The 4 main cover colors: similar pixels are grouped and averaged, colorful groups count more. */
private fun coverPalette(px: IntArray): List<Color> {
    val groups = HashMap<Int, FloatArray>() // r, g, b, count, weight
    val hsv = FloatArray(3)
    for (p in px) {
        android.graphics.Color.colorToHSV(p, hsv)
        if (hsv[2] < 0.12f) continue // near black gives no light
        val key = ((p shr 20 and 15) shl 8) or ((p shr 12 and 15) shl 4) or (p shr 4 and 15)
        val g = groups.getOrPut(key) { FloatArray(5) }
        g[0] += (p shr 16 and 255).toFloat()
        g[1] += (p shr 8 and 255).toFloat()
        g[2] += (p and 255).toFloat()
        g[3] += 1f
        g[4] += 0.2f + hsv[1] * hsv[2]
    }
    val picked = ArrayList<Int>()
    for (g in groups.values.sortedByDescending { it[4] }) {
        val c = android.graphics.Color.rgb((g[0] / g[3]).toInt(), (g[1] / g[3]).toInt(), (g[2] / g[3]).toInt())
        if (picked.all { rgbDistance(it, c) > 90 }) picked.add(c)
        if (picked.size == 4) break
    }
    // same hue, only lifted enough to be visible as light
    return picked.map {
        android.graphics.Color.colorToHSV(it, hsv)
        hsv[2] = hsv[2].coerceAtLeast(0.6f)
        Color(android.graphics.Color.HSVToColor(hsv))
    }
}

/**
 * Each color blob is drawn once into its own layer. Every frame only moves, scales or fades those layers,
 * so nothing is redrawn or recomposed and it can run at the full refresh rate.
 */
@Composable
fun CoverAura(s: AppState, song: Song, modifier: Modifier = Modifier, mini: Boolean = false) {
    if (!(if (mini) GlowPrefs.mini else GlowPrefs.on)) return
    val ctx = LocalContext.current
    var pal by remember { mutableStateOf(paletteCache.get(song.id) ?: listOf(song.color)) }
    LaunchedEffect(song.id) {
        paletteCache.get(song.id)?.let { pal = it; return@LaunchedEffect }
        val t = song.thumb
        if (t == null) { pal = listOf(song.color); return@LaunchedEffect }
        try {
            val req = ImageRequest.Builder(ctx).data(artUrl(t, 200)).allowHardware(false).size(64).build()
            val bmp = (ctx.imageLoader.execute(req) as? SuccessResult)?.drawable?.toBitmap(48, 48)
            if (bmp != null) {
                val px = IntArray(48 * 48)
                bmp.getPixels(px, 0, 48, 0, 0, 48, 48)
                val found = coverPalette(px)
                if (found.isNotEmpty()) {
                    paletteCache.put(song.id, found)
                    pal = found
                }
            }
        } catch (e: Exception) {
        }
    }

    // only read inside graphicsLayer blocks
    val time = remember { mutableStateOf(0f) }
    val moving = s.playing && !s.batterySaver && !s.reduceMotion && !Opts.lite
    LaunchedEffect(moving) {
        if (!moving) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val rate = when (GlowPrefs.speed) { 0 -> 0.5f; 2 -> 2.2f; else -> 1.1f }
            time.value += (now - last) / 1_000_000_000f * rate
            last = now
        }
    }
    val style = GlowPrefs.style

    Layout(
        modifier = modifier.clipToBounds(),
        content = {
            for (i in 0..3) {
                val c by animateColorAsState(pal[i % pal.size], tween(900), label = "aura")
                Box(
                    Modifier
                        .graphicsLayer {
                            val t = time.value
                            val p = t * (0.8f + i * 0.17f) + i * 1.7f
                            // box is 2r wide, the parent size is what the layout below reports
                            val pw = GlowSize.w(mini)
                            val ph = GlowSize.h(mini)
                            val x: Float
                            val y: Float
                            var k = 1f
                            when (style) {
                                1 -> { // Breathe: stays in place, swells and fades
                                    x = pw * (0.14f + 0.24f * i)
                                    y = ph * (if (mini) 0.5f else 0.72f + 0.08f * (i % 2))
                                    val b = sin(t * 1.8f + i * 1.6f)
                                    k = 1f + 0.35f * b
                                    alpha = 0.75f + 0.25f * b
                                }
                                2 -> { // Orbit: the colors circle around each other
                                    val a = t * 0.9f + i * 1.5708f
                                    x = pw * (0.5f + 0.36f * cos(a))
                                    y = ph * (if (mini) 0.5f + 0.45f * sin(a) else 0.78f + 0.14f * sin(a))
                                }
                                else -> { // Aurora: free drifting
                                    x = pw * (floatArrayOf(0.2f, 0.8f, 0.35f, 0.7f)[i] + 0.28f * sin(p))
                                    y = ph * (if (mini) 0.5f + 0.4f * sin(p * 1.4f)
                                        else floatArrayOf(0.70f, 0.73f, 0.92f, 0.90f)[i] + 0.09f * sin(p * 1.3f))
                                }
                            }
                            translationX = x - size.width / 2f
                            translationY = y - size.height / 2f
                            scaleX = k
                            scaleY = k
                        }
                        .drawBehind {
                            val r = size.minDimension / 2f
                            val a = if (mini) 0.8f else 0.6f
                            drawCircle(
                                Brush.radialGradient(
                                    0f to c.copy(alpha = a),
                                    0.5f to c.copy(alpha = a * 0.45f),
                                    1f to Color.Transparent,
                                    center = center, radius = r
                                ),
                                r
                            )
                        }
                )
            }
        }
    ) { ms, cons ->
        val w = cons.maxWidth
        val h = cons.maxHeight
        GlowSize.set(mini, w.toFloat(), h.toFloat())
        val d = (w * if (mini) 0.55f else 1.24f).toInt().coerceAtLeast(1)
        val blobs = ms.map { it.measure(Constraints.fixed(d, d)) }
        layout(w, h) { blobs.forEach { it.place(0, 0) } }
    }
}

private object GlowSize {
    private val v = FloatArray(4)
    fun set(mini: Boolean, w: Float, h: Float) {
        val o = if (mini) 2 else 0
        v[o] = w
        v[o + 1] = h
    }
    fun w(mini: Boolean) = v[if (mini) 2 else 0]
    fun h(mini: Boolean) = v[if (mini) 3 else 1]
}
