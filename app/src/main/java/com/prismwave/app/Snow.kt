package com.prismwave.app

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.BatteryManager
import android.os.PowerManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

// Layered snow: far = tiny crisp flakes, mid = soft flakes that can land, near = big blurred bokeh + rotating crystals.
// Landing flakes rest a moment on the top edge of the dock, roll to the closest side and spill down past it.
private object SnowSprites {
    private fun radial(px: Int, stops: IntArray, pos: FloatArray): ImageBitmap {
        val b = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(b)
        val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        p.shader = android.graphics.RadialGradient(px / 2f, px / 2f, px / 2f, stops, pos, android.graphics.Shader.TileMode.CLAMP)
        c.drawCircle(px / 2f, px / 2f, px / 2f, p)
        return b.asImageBitmap()
    }

    val crisp: ImageBitmap by lazy {
        radial(32, intArrayOf(0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0x00FFFFFF), floatArrayOf(0f, 0.55f, 1f))
    }
    val soft: ImageBitmap by lazy {
        radial(48, intArrayOf(0xFFFFFFFF.toInt(), 0xB3FFFFFF.toInt(), 0x00FFFFFF), floatArrayOf(0f, 0.3f, 1f))
    }
    val bokeh: ImageBitmap by lazy {
        radial(96, intArrayOf(0x99FFFFFF.toInt(), 0x66FFFFFF.toInt(), 0x00FFFFFF), floatArrayOf(0f, 0.55f, 1f))
    }
    val crystal: ImageBitmap by lazy {
        val px = 128
        val b = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(b)
        val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        p.style = android.graphics.Paint.Style.STROKE
        p.strokeCap = android.graphics.Paint.Cap.ROUND
        p.color = 0xFFFFFFFF.toInt()
        p.strokeWidth = 5f
        c.save()
        c.translate(px / 2f, px / 2f)
        for (i in 0 until 6) {
            c.rotate(60f)
            c.drawLine(0f, 0f, 0f, -56f, p)
            c.drawLine(0f, -28f, -13f, -42f, p)
            c.drawLine(0f, -28f, 13f, -42f, p)
        }
        c.restore()
        b.asImageBitmap()
    }
}

private class SFlake(
    var x: Float, var y: Float, var vx: Float, val layer: Int, val size: Float, val speed: Float,
    val phase: Float, val freq: Float, val sway: Float, val alpha: Float, var rot: Float,
    val rotSpeed: Float, val crystal: Boolean
) {
    var state = 0 // 0 falling, 1 resting on the dock, 2 spilling off it
    var timer = 0f
    var dir = 1f
    val settles: Boolean get() = layer == 1 || (layer == 2 && crystal)
}

private fun snowLowPower(ctx: Context): Boolean {
    try {
        val pm = ctx.getSystemService(Context.POWER_SERVICE) as? PowerManager
        if (pm != null && pm.isPowerSaveMode) return true
        val i = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return false
        val lvl = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val sc = max(1, i.getIntExtra(BatteryManager.EXTRA_SCALE, 100))
        val st = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val charging = st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL
        return lvl >= 0 && lvl * 100 / sc <= 15 && !charging
    } catch (e: Exception) {
        return false
    }
}

private fun snowOwner(ctx: Context): androidx.lifecycle.LifecycleOwner? {
    var c: Context? = ctx
    while (c is ContextWrapper) {
        if (c is androidx.lifecycle.LifecycleOwner) return c
        c = c.baseContext
    }
    return null
}

@Composable
fun XmasOverlay(s: AppState) {
    val ctx = LocalContext.current
    remember { XmasPrefs.init(ctx); 0 }
    if (!XmasPrefs.active() || !XmasPrefs.snow || SNOW_PAUSED || Opts.lite) return
    val d = LocalDensity.current.density
    var tick by remember { mutableStateOf(0L) }
    var originX by remember { mutableStateOf(0f) }
    var originY by remember { mutableStateOf(0f) }
    var w by remember { mutableStateOf(0f) }
    var h by remember { mutableStateOf(0f) }
    val flakes = remember { ArrayList<SFlake>() }
    var gx by remember { mutableStateOf(0f) }
    var gy by remember { mutableStateOf(9.8f) }
    var paused by remember { mutableStateOf(false) }
    var resumed by remember { mutableStateOf(true) }
    val calm = s.reduceMotion || s.batterySaver || Opts.lite || paused || !resumed

    DisposableEffect(Unit) {
        val owner = snowOwner(ctx)
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e == androidx.lifecycle.Lifecycle.Event.ON_PAUSE) resumed = false
            if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) resumed = true
        }
        owner?.lifecycle?.addObserver(obs)
        onDispose { owner?.lifecycle?.removeObserver(obs) }
    }
    DisposableEffect(calm) {
        val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val l = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                gx += (-e.values[0] - gx) * 0.08f
                gy += (e.values[1] - gy) * 0.08f
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        if (!calm && sm != null && sensor != null) sm.registerListener(l, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { sm?.unregisterListener(l) }
    }
    LaunchedEffect(XmasPrefs.pauseLow) {
        while (true) {
            paused = XmasPrefs.pauseLow && snowLowPower(ctx)
            kotlinx.coroutines.delay(20000)
        }
    }

    fun make(y0: Float): SFlake {
        val q = Random.nextFloat()
        val layer = if (q < 0.55f) 0 else if (q < 0.87f) 1 else 2
        val crystal = layer == 2 && Random.nextFloat() < 0.45f
        val rnd = Random.nextFloat()
        val size = d * when (layer) {
            0 -> 0.9f + rnd * 0.8f
            1 -> 1.8f + rnd * 1.3f
            else -> if (crystal) 5f + rnd * 3f else 6f + rnd * 6f
        }
        val speed = d * when (layer) {
            0 -> 24f + rnd * 12f
            1 -> 42f + rnd * 20f
            else -> if (crystal) 52f + rnd * 20f else 75f + rnd * 35f
        }
        val alpha = when (layer) {
            0 -> 0.55f + rnd * 0.2f
            1 -> 0.8f + rnd * 0.15f
            else -> if (crystal) 0.85f else 0.28f + rnd * 0.14f
        }
        val rs = if (crystal) (25f + Random.nextFloat() * 60f) * (if (Random.nextBoolean()) 1f else -1f) else 0f
        return SFlake(
            Random.nextFloat() * max(1f, w), y0, 0f, layer, size, speed,
            Random.nextFloat() * 6.28f, 0.8f + Random.nextFloat() * 1.0f, (5f + Random.nextFloat() * 12f) * d * (if (layer == 2) 1.4f else 1f),
            alpha, Random.nextFloat() * 360f, rs, crystal
        )
    }

    LaunchedEffect(calm, XmasPrefs.intensity) {
        if (calm) return@LaunchedEffect
        var last = withFrameNanos { it }
        var t = 0f
        while (true) {
            val now = withFrameNanos { it }
            if (Perf.on && now - last < Perf.frameGap) continue
            val dt = ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
            last = now
            t += dt
            if (w <= 0f || h <= 0f) {
                tick = now
                continue
            }
            val ground = XmasWorld.colTop - originY + (if (LookPrefs.catOn) 75f * d else 0f)
            val left = XmasWorld.left - originX
            val sw = max(1f, XmasWorld.width)
            val dock = XmasWorld.width > 1f && ground > 0f && ground < h
            val want = ((30 + 220 * XmasPrefs.intensity) * (if (Perf.on) 0.6f else 1f)).toInt()
            while (flakes.size < want) flakes.add(make(Random.nextFloat() * h))
            while (flakes.size > want) flakes.removeAt(flakes.size - 1)
            val gl = max(2f, gy).coerceAtMost(12f) / 9.8f
            val wind = (gx / 9.8f).coerceIn(-1.2f, 1.2f)
            val gust = (sin(t * 0.37f) * 0.5f + sin(t * 0.91f + 1.3f) * 0.25f) * 28f * d
            val margin = 14f * d
            for (f in flakes) {
                if (f.state == 1) {
                    if (!dock) {
                        f.state = 0
                    } else {
                        f.timer -= dt
                        f.vx += f.dir * 45f * d * dt
                        f.x += f.vx * dt
                        f.y = ground - f.size * 0.5f
                        f.rot += f.rotSpeed * 0.15f * dt
                        val edge = f.x < left + margin * 0.6f || f.x > left + sw - margin * 0.6f
                        if (f.timer <= 0f || edge) {
                            f.state = 2
                            f.vx = f.dir * (35f + Random.nextFloat() * 40f) * d
                            f.y += 1f
                        }
                        continue
                    }
                }
                val wm = when (f.layer) { 0 -> 0.6f; 1 -> 1f; else -> 1.5f }
                f.y += f.speed * gl * dt
                f.vx += ((wind * 90f * d + gust) * wm - f.vx) * min(1f, dt * 1.5f)
                f.x += (f.vx + sin(t * f.freq + f.phase) * f.sway) * dt
                f.rot += f.rotSpeed * dt
                if (dock && f.settles) {
                    val inside = f.x > left && f.x < left + sw
                    if (f.state == 0 && inside && f.y >= ground - f.size * 0.6f && f.y < ground + 8f * d) {
                        val ex = min(f.x - left, left + sw - f.x)
                        if (ex > margin) {
                            f.state = 1
                            f.timer = 0.4f + Random.nextFloat() * 1.3f
                            f.dir = if (f.x - left < sw / 2f) -1f else 1f
                            f.vx = 0f
                            continue
                        }
                    }
                    // below the top edge, snow slides off the sides instead of passing through the dock
                    if (inside && f.y > ground && f.y < ground + 150f * d) {
                        val dirOut = if (f.x - left < sw / 2f) -1f else 1f
                        f.vx += dirOut * 260f * d * dt
                    }
                }
                if (f.y > h + 24f * d || f.x < -60f * d || f.x > w + 60f * d) {
                    f.y = -f.size * 2f
                    f.x = Random.nextFloat() * w
                    f.vx = 0f
                    f.state = 0
                }
            }
            tick = now
        }
    }

    Canvas(
        Modifier
            .fillMaxSize()
            .onGloballyPositioned {
                originX = it.positionInRoot().x
                originY = it.positionInRoot().y
                w = it.size.width.toFloat()
                h = it.size.height.toFloat()
            }
    ) {
        val ignore = tick
        for (layer in 0..2) {
            for (f in flakes) {
                if (f.layer != layer || f.y < -f.size) continue
                val a = f.alpha * (f.y / (48f * d)).coerceIn(0f, 1f)
                val img = when {
                    f.crystal -> SnowSprites.crystal
                    layer == 0 -> SnowSprites.crisp
                    layer == 1 -> SnowSprites.soft
                    else -> SnowSprites.bokeh
                }
                val sc = f.size * 2f / img.width
                withTransform({
                    translate(f.x, f.y)
                    rotate(f.rot, Offset.Zero)
                    scale(sc, sc, Offset.Zero)
                    translate(-img.width / 2f, -img.height / 2f)
                }) {
                    drawImage(img, alpha = a, filterQuality = FilterQuality.Low)
                }
            }
        }
    }
}
