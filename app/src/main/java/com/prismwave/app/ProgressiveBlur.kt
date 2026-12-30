package com.prismwave.app

import android.content.Context
import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object PlayerBlurPrefs {
    var progressive by mutableStateOf(true)
        private set
    var top by mutableStateOf(true)
        private set
    private var loaded = false

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("player_blur", Context.MODE_PRIVATE)

    fun init(ctx: Context) {
        if (loaded) return
        loaded = true
        progressive = prefs(ctx).getBoolean("progressive", true)
        top = prefs(ctx).getBoolean("top", true)
    }

    fun changeProgressive(ctx: Context, on: Boolean) {
        progressive = on
        prefs(ctx).edit().putBoolean("progressive", on).apply()
    }

    fun changeTop(ctx: Context, on: Boolean) {
        top = on
        prefs(ctx).edit().putBoolean("top", on).apply()
    }
}

// a soft and a strong copy of each cover, blurred once per song so nothing is blurred while drawing
private val levels = LruCache<String, Pair<Bitmap, Bitmap>>(6)

private fun blurred(src: Bitmap, radius: Int): Bitmap {
    val w = src.width
    val h = src.height
    val a = IntArray(w * h)
    val b = IntArray(w * h)
    src.getPixels(a, 0, w, 0, 0, w, h)
    // sliding window box blur, three rounds looks like a gaussian
    fun pass(from: IntArray, to: IntArray, lines: Int, len: Int, lineStep: Int, step: Int) {
        val d = radius * 2 + 1
        for (n in 0 until lines) {
            val start = n * lineStep
            var r = 0
            var g = 0
            var bl = 0
            fun add(i: Int, sign: Int) {
                val c = from[start + i.coerceIn(0, len - 1) * step]
                r += sign * (c shr 16 and 255)
                g += sign * (c shr 8 and 255)
                bl += sign * (c and 255)
            }
            for (k in -radius..radius) add(k, 1)
            for (i in 0 until len) {
                to[start + i * step] = (255 shl 24) or ((r / d) shl 16) or ((g / d) shl 8) or (bl / d)
                add(i + radius + 1, 1)
                add(i - radius, -1)
            }
        }
    }
    repeat(3) {
        pass(a, b, h, w, w, 1)
        pass(b, a, w, h, 1, w)
    }
    return Bitmap.createBitmap(a, w, h, Bitmap.Config.ARGB_8888)
}

@Composable
private fun rememberLevels(song: Song): Pair<Bitmap, Bitmap>? {
    val ctx = LocalContext.current
    var out by remember(song.id) { mutableStateOf(levels.get(song.id)) }
    LaunchedEffect(song.id) {
        if (out != null) return@LaunchedEffect
        val t = song.thumb ?: return@LaunchedEffect
        try {
            val req = ImageRequest.Builder(ctx).data(artUrl(t, 600)).allowHardware(false).size(600).build()
            val src = (ctx.imageLoader.execute(req) as? SuccessResult)?.drawable?.toBitmap() ?: return@LaunchedEffect
            out = withContext(Dispatchers.Default) {
                val k = 400f / maxOf(src.width, src.height)
                val small = Bitmap.createScaledBitmap(src, (src.width * k).toInt().coerceAtLeast(1), (src.height * k).toInt().coerceAtLeast(1), true)
                Pair(blurred(small, 4), blurred(small, 11)).also { levels.put(song.id, it) }
            }
        } catch (e: Exception) {
        }
    }
    return out
}

@Composable
private fun MaskedBlur(bitmap: Bitmap, stops: List<Pair<Float, Float>>) {
    val brush = remember(stops) {
        Brush.verticalGradient(*stops.map { it.first to Color.Black.copy(alpha = it.second) }.toTypedArray())
    }
    Image(
        bitmap.asImageBitmap(), null,
        Modifier
            .fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(brush = brush, blendMode = BlendMode.DstIn)
            },
        contentScale = ContentScale.Crop
    )
}

/** Sharp in the middle, smoothly more blurred toward the top and/or bottom of the cover. */
@Composable
fun CoverProgressiveBlur(song: Song, top: Boolean, bottom: Boolean, modifier: Modifier) {
    if (!top && !bottom) return
    Crossfade(song, modifier, animationSpec = tween(700), label = "pblur") { sg ->
        val pair = rememberLevels(sg)
        if (pair != null) {
            Box(Modifier.fillMaxSize()) {
                MaskedBlur(
                    pair.first,
                    (if (top) listOf(0f to 1f, 0.12f to 1f, 0.23f to 0f) else listOf(0f to 0f)) +
                        (if (bottom) listOf(0.64f to 0f, 0.80f to 1f, 1f to 1f) else listOf(1f to 0f))
                )
                MaskedBlur(
                    pair.second,
                    (if (top) listOf(0f to 1f, 0.06f to 1f, 0.15f to 0f) else listOf(0f to 0f)) +
                        (if (bottom) listOf(0.78f to 0f, 0.95f to 1f, 1f to 1f) else listOf(1f to 0f))
                )
            }
        }
    }
}
