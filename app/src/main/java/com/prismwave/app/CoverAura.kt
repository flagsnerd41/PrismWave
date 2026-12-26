package com.prismwave.app

import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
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

/** tiny = the small strip under the mini player, otherwise the big glow behind the player controls. */
@Composable
fun CoverAura(s: AppState, song: Song, modifier: Modifier = Modifier, tiny: Boolean = false) {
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
    val c0 by animateColorAsState(pal[0], tween(900), label = "aura0")
    val c1 by animateColorAsState(pal[1 % pal.size], tween(900), label = "aura1")
    val c2 by animateColorAsState(pal[2 % pal.size], tween(900), label = "aura2")
    val c3 by animateColorAsState(pal[3 % pal.size], tween(900), label = "aura3")

    // moves only while music plays, about 30 times a second
    var time by remember { mutableStateOf(0f) }
    val moving = s.playing && !s.batterySaver && !s.reduceMotion && !Opts.lite
    LaunchedEffect(moving) {
        if (!moving) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            if (now - last >= 32_000_000L) {
                time += (now - last) / 1_000_000_000f
                last = now
            }
        }
    }

    Box(
        modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val r = (w * if (tiny) 0.24f else 0.62f).coerceAtLeast(1f)
            val alpha = if (tiny) 0.85f else 0.60f
            val brushes = listOf(c0, c1, c2, c3).map {
                Brush.radialGradient(
                    0f to it.copy(alpha = alpha),
                    0.5f to it.copy(alpha = alpha * 0.45f),
                    1f to Color.Transparent,
                    center = Offset.Zero,
                    radius = r
                )
            }
            val xs = floatArrayOf(0.18f, 0.80f, 0.35f, 0.70f)
            val ys = floatArrayOf(0.70f, 0.73f, 0.92f, 0.90f)
            onDrawBehind {
                val t = time
                brushes.forEachIndexed { i, b ->
                    val speed = 0.45f + i * 0.11f
                    val x = w * (xs[i] + 0.17f * sin(t * speed + i * 1.7f))
                    val y = if (tiny) h else h * (ys[i] + 0.06f * sin(t * speed * 1.3f + i * 2.9f))
                    translate(x, y) {
                        scale(1f, if (tiny) 0.26f else 1f, Offset.Zero) {
                            drawCircle(b, r, Offset.Zero)
                        }
                    }
                }
            }
        }
    )
}
