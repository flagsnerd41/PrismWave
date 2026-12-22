package com.prismwave.app

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

const val SNOW_PAUSED = true

// Christmas theme settings. Mode: 0 = Auto (Dec 1 to Jan 6), 1 = always on, 2 = off.
object XmasPrefs {
    private var p: SharedPreferences? = null
    var mode by mutableStateOf(0)
    var snow by mutableStateOf(true)
    var intensity by mutableStateOf(0.5f)
    var bells by mutableStateOf(false)
    var pauseLow by mutableStateOf(true)

    fun init(ctx: Context) {
        if (p != null) return
        val sp = ctx.applicationContext.getSharedPreferences("prismwave_xmas", Context.MODE_PRIVATE)
        p = sp
        mode = sp.getInt("mode", 0)
        snow = sp.getBoolean("snow", true)
        intensity = sp.getFloat("intensity", 0.5f)
        bells = sp.getBoolean("bells", false)
        pauseLow = sp.getBoolean("pauseLow", true)
    }

    fun save() {
        p?.edit()?.putInt("mode", mode)?.putBoolean("snow", snow)?.putFloat("intensity", intensity)
            ?.putBoolean("bells", bells)?.putBoolean("pauseLow", pauseLow)?.apply()
    }

    private fun inSeason(): Boolean {
        val c = Calendar.getInstance()
        val m = c.get(Calendar.MONTH)
        return m == Calendar.DECEMBER || (m == Calendar.JANUARY && c.get(Calendar.DAY_OF_MONTH) <= 6)
    }

    fun active(): Boolean = when (mode) {
        1 -> true
        2 -> false
        else -> inSeason()
    }
}

// Shared between the snow layer and the cat (all x values in dp, measured from the left edge of the cat strip).
object XmasWorld {
    var colTop = 0f
    var left = 0f
    var width = 0f
    var truckOn = false
    var truckFront = 9999f
    const val TRUCK_W = 78f
}

object JingleBells {
    fun play() {
        Thread {
            try {
                val sr = 22050
                val n = (sr * 1.7).toInt()
                val buf = DoubleArray(n)
                val times = doubleArrayOf(0.0, 0.17, 0.34, 0.6, 0.78, 0.95, 1.2)
                val freqs = doubleArrayOf(2637.0, 3136.0, 2349.0, 3520.0, 2794.0, 3136.0, 2637.0)
                for (k in times.indices) {
                    val start = (times[k] * sr).toInt()
                    val len = (0.6 * sr).toInt()
                    for (i in 0 until len) {
                        if (start + i >= n) break
                        val t = i / sr.toDouble()
                        val env = exp(-t * 7.0) * (1.0 - exp(-t * 900.0))
                        val f = freqs[k]
                        val v = (sin(2 * PI * f * t) + 0.5 * sin(2 * PI * f * 2.76 * t) + 0.25 * sin(2 * PI * f * 5.4 * t)) * env
                        buf[start + i] += v
                    }
                }
                var peak = 0.0001
                for (v in buf) peak = max(peak, abs(v))
                val pcm = ShortArray(n) { (buf[it] / peak * 0.3 * 32767).toInt().toShort() }
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sr)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(n * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, n)
                track.play()
                Thread.sleep(1900)
                track.release()
            } catch (e: Exception) {
            }
        }.start()
    }
}

private class Flake(var x: Float, var y: Float, val r: Float, val speed: Float, val phase: Float, val sway: Float, val alpha: Float)
private class Puff(var x: Float, var y: Float, var vx: Float, var vy: Float, var life: Float)

private fun lowPower(ctx: Context): Boolean {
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

private fun findLifecycleOwner(ctx: Context): androidx.lifecycle.LifecycleOwner? {
    var c: Context? = ctx
    while (c is ContextWrapper) {
        if (c is androidx.lifecycle.LifecycleOwner) return c
        c = c.baseContext
    }
    return null
}

private const val BINS = 48
private const val MAX_PILE = 7f

// the pile fades to nothing near both ends, so no snow hangs over the rounded corners of the mini player
private fun pileTaper(i: Int): Float {
    val e = min(i, BINS - 1 - i)
    val t = ((e - 1) / 7f).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

// Snow that falls with the phone's tilt, piles up on the dock, and gets plowed away by a truck.
@Composable
fun XmasOverlayOld(s: AppState) {
    val ctx = LocalContext.current
    remember { XmasPrefs.init(ctx); 0 }
    if (!XmasPrefs.active() || !XmasPrefs.snow || SNOW_PAUSED) return
    val d = LocalDensity.current.density
    var tick by remember { mutableStateOf(0L) }
    var originX by remember { mutableStateOf(0f) }
    var originY by remember { mutableStateOf(0f) }
    var w by remember { mutableStateOf(0f) }
    var h by remember { mutableStateOf(0f) }
    val flakes = remember { ArrayList<Flake>() }
    val puffs = remember { ArrayList<Puff>() }
    val pile = remember { FloatArray(BINS) }
    var gx by remember { mutableStateOf(0f) }
    var gy by remember { mutableStateOf(9.8f) }
    var paused by remember { mutableStateOf(false) }
    var resumed by remember { mutableStateOf(true) }
    val calm = s.reduceMotion || s.batterySaver || Opts.lite || paused || !resumed

    // pause when the app is in the background
    DisposableEffect(Unit) {
        val owner = findLifecycleOwner(ctx)
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e == androidx.lifecycle.Lifecycle.Event.ON_PAUSE) resumed = false
            if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) resumed = true
        }
        owner?.lifecycle?.addObserver(obs)
        onDispose { owner?.lifecycle?.removeObserver(obs) }
    }
    // the phone's tilt decides where the snow falls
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
    // low battery check
    LaunchedEffect(XmasPrefs.pauseLow) {
        while (true) {
            paused = XmasPrefs.pauseLow && lowPower(ctx)
            kotlinx.coroutines.delay(20000)
        }
    }
    LaunchedEffect(calm, XmasPrefs.intensity) {
        if (calm) return@LaunchedEffect
        var last = withFrameNanos { it }
        var sinceTruck = 0f
        var nextTruck = 30f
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
            val want = ((40 + 260 * XmasPrefs.intensity) * (if (Perf.on) 0.6f else 1f)).toInt()
            while (flakes.size < want) {
                val layer = Random.nextFloat()
                val r = (if (layer < 0.5f) 1.2f + Random.nextFloat() * 0.6f else if (layer < 0.85f) 1.9f + Random.nextFloat() * 0.8f else 2.9f + Random.nextFloat() * 1.3f) * d
                val sp = (20f + r / d * 20f + Random.nextFloat() * 20f) * d
                flakes.add(Flake(Random.nextFloat() * w, Random.nextFloat() * max(1f, ground), r, sp, Random.nextFloat() * 6.28f, (6f + Random.nextFloat() * 14f) * d, 0.45f + min(0.5f, r / d / 5f)))
            }
            while (flakes.size > want) flakes.removeAt(flakes.size - 1)
            val gl = max(2f, gy).coerceAtMost(12f) / 9.8f
            val wind = (gx / 9.8f).coerceIn(-1.2f, 1.2f)
            for (f in flakes) {
                f.y += f.speed * gl * dt
                f.x += (sin(t * 1.3f + f.phase) * f.sway + wind * 90f * d) * dt
                if (f.y >= ground) {
                    val bx = f.x - left
                    if (bx >= 0f && bx < sw) {
                        val i = (bx / sw * BINS).toInt().coerceIn(0, BINS - 1)
                        val add = 0.22f * (f.r / d / 2.4f)
                        pile[i] = min(MAX_PILE, pile[i] + add)
                        if (i > 0 && pile[i - 1] < pile[i] - 0.8f) pile[i - 1] = min(MAX_PILE, pile[i - 1] + add * 0.5f)
                        if (i < BINS - 1 && pile[i + 1] < pile[i] - 0.8f) pile[i + 1] = min(MAX_PILE, pile[i + 1] + add * 0.5f)
                    }
                    f.y = -f.r
                    f.x = Random.nextFloat() * w
                } else if (f.x < -30f * d || f.x > w + 30f * d) {
                    f.y = -f.r
                    f.x = Random.nextFloat() * w
                }
            }
            // the truck
            sinceTruck += dt
            if (!XmasWorld.truckOn) {
                val avg = pile.sum() / BINS
                if (sinceTruck > nextTruck && avg > 2.2f) {
                    XmasWorld.truckOn = true
                    XmasWorld.truckFront = sw / d + 4f
                    if (XmasPrefs.bells) JingleBells.play()
                }
            } else {
                XmasWorld.truckFront -= 85f * dt
                val front = XmasWorld.truckFront
                for (i in 0 until BINS) {
                    val cx = (i + 0.5f) / BINS * sw / d
                    if (cx >= front + 6f && cx <= front + XmasWorld.TRUCK_W) {
                        if (pile[i] > 0.8f && puffs.size < 70 && Random.nextFloat() < 0.5f) {
                            puffs.add(Puff(left + front * d, ground - pile[i] * d, -(50f + Random.nextFloat() * 110f) * d, -(40f + Random.nextFloat() * 110f) * d, 0.8f))
                        }
                        pile[i] = 0f
                    }
                }
                if (front < -XmasWorld.TRUCK_W - 10f) {
                    XmasWorld.truckOn = false
                    XmasWorld.truckFront = 9999f
                    sinceTruck = 0f
                    nextTruck = 40f + Random.nextFloat() * 30f
                }
            }
            val pit = puffs.iterator()
            while (pit.hasNext()) {
                val p = pit.next()
                p.vy += 420f * d * dt
                p.x += p.vx * dt
                p.y += p.vy * dt
                p.life -= dt
                if (p.life <= 0f || p.y > ground) pit.remove()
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
        val ground = XmasWorld.colTop - originY + (if (LookPrefs.catOn) 75f * d else 0f)
        val left = XmasWorld.left - originX
        val sw = max(1f, XmasWorld.width)
        // flakes: a soft halo and a bright core, bigger ones are closer
        for (f in flakes) {
            if (f.y > ground) continue
            drawCircle(Color.White.copy(alpha = f.alpha * 0.25f), f.r * 1.9f, Offset(f.x, f.y))
            drawCircle(Color.White.copy(alpha = f.alpha), f.r, Offset(f.x, f.y))
        }
        // the pile on the mini player / menu bar
        var any = false
        for (v in pile) if (v > 0.2f) any = true
        if (any) {
            val tp = FloatArray(BINS) { pile[it] * pileTaper(it) }
            val path = Path()
            path.moveTo(left, ground)
            for (i in 0 until BINS) {
                val x0 = left + i.toFloat() / BINS * sw
                val x1 = left + (i + 1).toFloat() / BINS * sw
                val prev = if (i > 0) tp[i - 1] else tp[i]
                val cur = tp[i]
                val ya = ground - ((prev + cur) / 2f) * d
                val yb = ground - cur * d
                path.lineTo(x0, ya)
                path.quadraticBezierTo((x0 + x1) / 2f, yb - 0.8f * d, x1, ground - ((cur + (if (i < BINS - 1) tp[i + 1] else cur)) / 2f) * d)
            }
            path.lineTo(left + sw, ground)
            path.close()
            drawPath(path, Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFD6E6F7)), startY = ground - MAX_PILE * d, endY = ground))
        }
        // snow thrown by the plow
        for (p in puffs) drawCircle(Color.White.copy(alpha = (p.life / 0.8f).coerceIn(0f, 1f)), 2.2f * d, Offset(p.x, p.y))
        if (XmasWorld.truckOn) drawTruck(left + XmasWorld.truckFront * d, ground, d, tick)
    }
}

// A little red snowplow truck, driving to the left. x is the tip of the plow, y the road.
private fun DrawScope.drawTruck(x: Float, y: Float, d: Float, tick: Long) {
    val sec = tick / 1_000_000_000f
    withTransform({
        translate(x, y)
        scale(d, d, Offset.Zero)
    }) {
        // headlight beam
        val beam = Path()
        beam.moveTo(2f, -14f)
        beam.lineTo(-48f, -24f)
        beam.lineTo(-48f, -2f)
        beam.close()
        drawPath(beam, Brush.horizontalGradient(listOf(Color(0x00FFF2B0), Color(0x55FFF2B0)), startX = -48f, endX = 2f))
        // body
        drawRoundRect(Color(0xFFD32F2F), Offset(10f, -26f), Size(26f, 18f), CornerRadius(4f))
        drawRoundRect(Color(0xFFD32F2F), Offset(36f, -22f), Size(40f, 14f), CornerRadius(3f))
        drawRect(Color(0xFFB71C1C), Offset(10f, -10f), Size(66f, 4f))
        // window
        drawRoundRect(Color(0xFFBFE3FF), Offset(13f, -24f), Size(12f, 9f), CornerRadius(2f))
        // little christmas tree in the back
        val tree = Path()
        tree.moveTo(56f, -22f)
        tree.lineTo(48f, -22f)
        tree.lineTo(52f, -29f)
        tree.lineTo(49f, -29f)
        tree.lineTo(55f, -38f)
        tree.lineTo(61f, -29f)
        tree.lineTo(58f, -29f)
        tree.lineTo(62f, -22f)
        tree.close()
        drawPath(tree, Color(0xFF2E7D32))
        val on = (sec * 3f).toInt() % 2 == 0
        drawCircle(if (on) Color(0xFFFFD54F) else Color(0xFFFF8A80), 1.3f, Offset(53f, -26f))
        drawCircle(if (on) Color(0xFFFF8A80) else Color(0xFFFFD54F), 1.3f, Offset(57f, -31f))
        drawCircle(Color(0xFFFFEE58), 1.8f, Offset(55f, -38f))
        // plow blade
        val blade = Path()
        blade.moveTo(10f, -4f)
        blade.lineTo(0f, 1f)
        blade.lineTo(0f, -22f)
        blade.lineTo(10f, -20f)
        blade.close()
        drawPath(blade, Color(0xFFFFB300))
        drawLine(Color(0xFF8D6E00), Offset(10f, -12f), Offset(14f, -12f), strokeWidth = 2f)
        // beacon on the cab roof
        val blink = (sec * 4f).toInt() % 2 == 0
        drawCircle(if (blink) Color(0xFFFFC107) else Color(0xFF8D6E00), 2.4f, Offset(20f, -28f))
        if (blink) drawCircle(Color(0x44FFC107), 6f, Offset(20f, -28f))
        // wheels
        val spin = sec * 360f * 3f
        for (cx in floatArrayOf(24f, 62f)) {
            drawCircle(Color(0xFF212121), 6.5f, Offset(cx, -6.5f))
            drawCircle(Color(0xFFB0BEC5), 3f, Offset(cx, -6.5f))
            val a = spin * (PI.toFloat() / 180f)
            drawLine(Color(0xFF546E7A), Offset(cx, -6.5f), Offset(cx + 2.8f * kotlin.math.cos(a), -6.5f + 2.8f * sin(a)), strokeWidth = 1f, cap = StrokeCap.Round)
        }
    }
}
