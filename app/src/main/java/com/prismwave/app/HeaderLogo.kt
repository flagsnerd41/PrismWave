package com.prismwave.app

import android.app.ActivityManager
import android.content.Context
import android.hardware.SensorManager
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import kotlin.math.sin

/** Header logo choice: the app icon or the glass prism (cut out of its background). Saved on the phone. */
object HeaderPrefs {
    private var sp: android.content.SharedPreferences? = null
    var prism by mutableStateOf(true)

    fun init(c: Context) {
        val p = c.getSharedPreferences("prismwave_header", Context.MODE_PRIVATE)
        sp = p
        prism = p.getBoolean("prism", true)
    }

    fun set(v: Boolean) {
        prism = v
        sp?.edit()?.putBoolean("prism", v)?.apply()
    }
}

/**
 * Low-end optimization. Decorative loops (snow, cat, flight) run at about 30 fps instead of 60, there are
 * fewer snowflakes, the cat reads its sensor less often, blurred backgrounds use smaller covers and the
 * swirl background stands still. Nothing is removed. On by default for phones with little RAM or few cores.
 */
object Perf {
    private var sp: android.content.SharedPreferences? = null
    var on by mutableStateOf(false)

    /** a decorative loop skips frames until this much time has passed (0 = every frame) */
    val frameGap: Long get() = if (on) 30_000_000L else 0L
    val sensorDelay: Int get() = if (on) SensorManager.SENSOR_DELAY_UI else SensorManager.SENSOR_DELAY_GAME

    fun init(c: Context) {
        val p = c.getSharedPreferences("prismwave_perf", Context.MODE_PRIVATE)
        sp = p
        on = if (p.contains("on")) p.getBoolean("on", false) else detect(c)
    }

    fun set(v: Boolean) {
        on = v
        sp?.edit()?.putBoolean("on", v)?.apply()
    }

    private fun detect(c: Context): Boolean = try {
        val am = c.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        am.isLowRamDevice || mi.totalMem <= 4_400_000_000L || Runtime.getRuntime().availableProcessors() <= 4
    } catch (e: Exception) {
        false
    }
}

@Composable
fun HeaderLogo(size: Dp, modifier: Modifier = Modifier) {
    val box = size * 0.8f
    if (!HeaderPrefs.prism) {
        Box(modifier.size(box), contentAlignment = Alignment.Center) { AppLogo(box) }
        return
    }
    val still = Opts.lite || Perf.on || LocalReduceMotion.current
    val t = if (still) null else rememberInfiniteTransition(label = "hdrPrism").animateFloat(
        0f, 1f, infiniteRepeatable(tween(7000, easing = LinearEasing), RepeatMode.Restart), label = "hdrPrismT"
    )
    Box(modifier.size(box), contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(R.drawable.prism_cube),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(box).graphicsLayer {
                val p = (t?.value ?: 0f) * 6.2831855f
                translationY = sin(p) * 1.6f
                rotationZ = sin(p + 1.1f) * 3f
            }
        )
    }
}
