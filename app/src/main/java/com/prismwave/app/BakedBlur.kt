package com.prismwave.app

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val baked = LruCache<String, Bitmap>(12)
private const val SIDE = 112

/** Three box blur passes, which looks like a gaussian blur. */
private fun boxBlur(px: IntArray, radius: Int) {
    val line = IntArray(SIDE)
    repeat(3) {
        for (vertical in 0..1) {
            val step = if (vertical == 1) SIDE else 1
            for (n in 0 until SIDE) {
                val start = if (vertical == 1) n else n * SIDE
                for (i in 0 until SIDE) line[i] = px[start + i * step]
                for (i in 0 until SIDE) {
                    var r = 0
                    var g = 0
                    var b = 0
                    for (k in -radius..radius) {
                        val c = line[(i + k).coerceIn(0, SIDE - 1)]
                        r += c shr 16 and 255
                        g += c shr 8 and 255
                        b += c and 255
                    }
                    val d = radius * 2 + 1
                    px[start + i * step] = (255 shl 24) or ((r / d) shl 16) or ((g / d) shl 8) or (b / d)
                }
            }
        }
    }
}

@Composable
fun rememberBakedBlur(song: Song, blurDp: Float): Bitmap? {
    val ctx = LocalContext.current
    val radius = (blurDp / 5f).toInt().coerceIn(2, 12)
    val key = song.id + ":" + radius
    var bmp by remember(key) { mutableStateOf(baked.get(key)) }
    LaunchedEffect(key) {
        if (bmp != null) return@LaunchedEffect
        val t = song.thumb ?: return@LaunchedEffect
        try {
            val req = ImageRequest.Builder(ctx).data(artUrl(t, 400)).allowHardware(false).size(SIDE).build()
            val src = (ctx.imageLoader.execute(req) as? SuccessResult)?.drawable?.toBitmap(SIDE, SIDE) ?: return@LaunchedEffect
            bmp = withContext(Dispatchers.Default) {
                val px = IntArray(SIDE * SIDE)
                src.getPixels(px, 0, SIDE, 0, 0, SIDE, SIDE)
                boxBlur(px, radius)
                Bitmap.createBitmap(px, SIDE, SIDE, Bitmap.Config.ARGB_8888).also { baked.put(key, it) }
            }
        } catch (e: Exception) {
        }
    }
    return bmp
}

@Composable
fun BakedBlurCover(song: Song, blurDp: Float, modifier: Modifier, filter: ColorFilter? = null) {
    val b = rememberBakedBlur(song, blurDp)
    if (b != null) Image(b.asImageBitmap(), null, modifier, contentScale = ContentScale.Crop, filterQuality = FilterQuality.Low, colorFilter = filter)
}
