package com.prismwave.app

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private const val C_IDLE = 0
private const val C_WALK = 1
private const val C_EAT = 2
private const val C_CLIMB = 3
private const val C_NAP = 4
private const val C_DOWN = 5
private const val C_PLAY = 6
private const val C_DRAG = 7
private const val C_FALL = 8
private const val C_DIZZY = 9
private const val C_SLIDE = 10
private const val C_HANG = 11
private const val C_SCARED = 12

private const val TREE_X = 34f
private const val TREE_H = 34f
private const val GRAVITY = 1500f

// What the cat is doing and where he is, all in dp.
internal object CatFlight {
    var brain by mutableStateOf<CatBrain?>(null)
}

internal class CatBrain {
    // shaken across the whole screen (px)
    var flying by mutableStateOf(false)
    var fx = 0f
    var fy = 0f
    var fvx = 0f
    var fvy = 0f
    var frot = 0f
    var flyT = 0f
    var calmT = 0f
    var shakeT = 0f
    var d = 3f
    var stripX = 0f
    var stripY = 0f
    var stripOk = false
    var gLowX = 0f
    var gLowY = 9.8f
    var linX = 0f
    var linY = 0f

    var wDp = 340f
    var x = 150f
    var yUp = 0f
    var face = 1
    var state = C_IDLE
    var after = C_IDLE
    var target = 150f
    var startX = 150f
    var timer = 0f
    var idleFor = 3f
    var anim = 0f
    var hunger = 0.3f
    var bowl = 1f
    var empty = 0f
    var meow = 0f
    var hop = 0f
    // physics
    var velUp = 0f
    var vx = 0f
    var impact = 0f
    var squash = 0f
    var sway = 0f
    var dizzyFor = 1f
    var tilt = 0f
    var cool = 0f
    var shakeCool = 0f
    var scaredUp = false

    private fun go(tx: Float, aft: Int) {
        target = tx.coerceIn(30f, max(40f, wDp - 20f))
        after = aft
        state = C_WALK
        timer = 0f
    }

    fun poke() {
        meow = 1.6f
        hop = 0.5f
    }

    fun refill() {
        bowl = 1f
        empty = 0f
        if (state == C_IDLE) {
            hunger = max(hunger, 0.9f)
            timer = idleFor
        }
    }

    // picked up with a finger
    fun grab() {
        state = C_DRAG
        velUp = 0f
        vx = 0f
        sway = 0f
        meow = 1.2f
        timer = 0f
    }

    fun dragBy(dx: Float, dy: Float) {
        if (state != C_DRAG) return
        x = (x + dx).coerceIn(18f, max(40f, wDp - 18f))
        yUp = (yUp - dy).coerceIn(0f, 200f)
        sway = (sway * 0.7f + dx * 6f).coerceIn(-60f, 60f)
        if (dx != 0f) face = if (dx > 0f) 1 else -1
    }

    // let go: he falls
    fun release() {
        if (state != C_DRAG) return
        if (yUp < 1f) {
            yUp = 0f
            state = C_IDLE
            timer = 0f
            idleFor = 1.5f
            return
        }
        vx = sway.coerceIn(-70f, 70f)
        velUp = 0f
        impact = 0f
        state = C_FALL
        timer = 0f
    }

    // the phone got shaken
    fun shaken(j: Float) {
        if (flying) {
            shakeT = 0f
            return
        }
        if (state == C_DRAG || state == C_FALL || shakeCool > 0f) return
        if (j > 16f && stripOk && state != C_CLIMB && state != C_DOWN) {
            shakeCool = 1.2f
            flying = true
            fx = stripX + x * d
            fy = stripY + (75f - yUp) * d
            fvx = (if (Random.nextBoolean()) 1f else -1f) * (300f + Random.nextFloat() * 300f) * d
            fvy = -(700f + Random.nextFloat() * 500f) * d
            frot = 0f
            flyT = 0f
            calmT = 0f
            shakeT = 0f
            meow = 1.2f
            return
        }
        shakeCool = 1.2f
        if (j > 24f && state != C_NAP && state != C_CLIMB && state != C_DOWN) {
            state = C_FALL
            velUp = 300f
            vx = if (Random.nextBoolean()) 55f else -55f
            impact = 0f
            if (yUp < 0.5f) yUp = 0.5f
        } else {
            poke()
        }
    }

    private fun startFall(sideSpeed: Float) {
        vx = sideSpeed
        velUp = 0f
        impact = 0f
        state = C_FALL
        timer = 0f
    }

    private fun decide(playing: Boolean, night: Boolean) {
        val bowlX = wDp - 30f
        val r = Random.nextFloat()
        if (hunger > 0.8f && bowl > 0.15f) {
            go(bowlX - 36f, C_EAT)
        } else if ((!playing || night) && r < 0.7f) {
            go(TREE_X + 40f, C_CLIMB)
        } else if (r < 0.4f) {
            go(TREE_X + 34f, C_PLAY)
        } else {
            val lo = TREE_X + 70f
            val hi = bowlX - 80f
            go(if (hi > lo) lo + Random.nextFloat() * (hi - lo) else wDp * 0.5f, C_IDLE)
        }
    }

    // the cat flies around the whole screen with the phone's shakes, bounces off the edges and lands on the floor again
    fun stepFlight(dt: Float, wPx: Float, floorY: Float) {
        flyT += dt
        shakeT += dt
        val k = 95f * d
        val g = 1900f * d
        val gs = 9.8f
        val ax = -linX * k + (-gLowX / gs) * g
        val ay = linY * k + (gLowY / gs) * g
        fvx += ax * dt
        fvy += ay * dt
        fvx *= (1f - 0.35f * dt)
        fvy *= (1f - 0.20f * dt)
        fx += fvx * dt
        fy += fvy * dt
        val r = 26f * d
        val top = 62f * d
        if (fx < r) { fx = r; fvx = -fvx * 0.55f; frot += 25f * (if (fvx > 0) 1 else -1) }
        if (fx > wPx - r) { fx = wPx - r; fvx = -fvx * 0.55f; frot += 25f }
        if (fy < top) { fy = top; fvy = -fvy * 0.5f }
        var onFloor = false
        if (fy >= floorY) {
            fy = floorY
            if (fvy > 120f * d) squash = 0.6f
            fvy = -fvy * 0.42f
            if (kotlin.math.abs(fvy) < 90f * d) { fvy = 0f; onFloor = true }
            fvx *= 0.9f
        }
        // lean and flail with the speed
        val want = (fvx / d * 0.07f).coerceIn(-40f, 40f) + 16f * sin(flyT * 16f) * (min(1f, kotlin.math.abs(fvx / d) / 400f))
        frot += (want - frot) * min(1f, dt * 10f)
        if (onFloor && kotlin.math.abs(fvx) < 40f * d && shakeT > 0.9f) calmT += dt else calmT = 0f
        if (calmT > 0.5f || flyT > 12f) {
            flying = false
            x = ((fx - stripX) / d).coerceIn(18f, max(40f, wDp - 18f))
            yUp = 0f
            velUp = 0f
            vx = 0f
            state = C_DIZZY
            dizzyFor = 2.2f
            timer = 0f
            frot = 0f
        }
    }

    fun update(dt: Float, playing: Boolean, night: Boolean) {
        if (flying) {
            anim += dt
            return
        }
        anim += dt
        timer += dt
        if (meow > 0f) meow -= dt
        if (hop > 0f) hop -= dt
        if (squash > 0f) squash = max(0f, squash - dt * 4f)
        if (cool > 0f) cool -= dt
        if (shakeCool > 0f) shakeCool -= dt
        if (state == C_DRAG) {
            sway *= 0.9f
            return
        }
        hunger = min(1.2f, hunger + dt / 80f)
        if (bowl < 0.15f) {
            empty += dt
            if (empty > 35f) {
                bowl = 1f
                empty = 0f
            }
        }
        // the snowplow truck comes: he runs to his tree and climbs up
        if (XmasWorld.truckOn && (state == C_IDLE || state == C_WALK || state == C_EAT || state == C_PLAY || state == C_SLIDE || state == C_DOWN) &&
            XmasWorld.truckFront > x && XmasWorld.truckFront - x < 190f
        ) {
            state = C_SCARED
            timer = 0f
            meow = 1.5f
            yUp = 0f
        }
        // tilt: gentle slope = he slides, phone on its side = he tries to climb and falls
        val onGround = state == C_IDLE || state == C_WALK || state == C_EAT || state == C_PLAY
        if (onGround) {
            val a = abs(tilt)
            if (a > 7f && cool <= 0f) {
                state = C_HANG
                timer = 0f
                face = if (tilt < 0f) 1 else -1
            } else if (a > 2.5f) {
                state = C_SLIDE
                timer = 0f
            }
        }
        when (state) {
            C_IDLE -> if (timer > idleFor) decide(playing, night)
            C_WALK -> {
                val dx = target - x
                val sp = 40f * dt
                if (abs(dx) <= sp) {
                    x = target
                    state = after
                    timer = 0f
                    idleFor = 3f + Random.nextFloat() * 3f
                    if (after == C_EAT) face = 1
                    if (after == C_PLAY) face = -1
                    if (after == C_CLIMB) startX = x
                } else {
                    x += sp * (if (dx > 0f) 1f else -1f)
                    face = if (dx > 0f) 1 else -1
                }
            }
            C_EAT -> if (timer > 5f) {
                bowl = max(0f, bowl - 0.25f)
                hunger = 0f
                state = C_IDLE
                timer = 0f
                idleFor = 3f + Random.nextFloat() * 3f
            }
            C_CLIMB -> {
                val u = (timer / 0.7f).coerceIn(0f, 1f)
                yUp = TREE_H * sin(u * PI.toFloat() / 2f)
                x = startX + (TREE_X - startX) * u
                if (u >= 1f) {
                    state = C_NAP
                    timer = 0f
                }
            }
            C_NAP -> {
                if (abs(tilt) > 7f && cool <= 0f) {
                    cool = 8f
                    startFall(-tilt * 5f)
                } else if ((playing && !night && timer > 14f) || timer > 60f || (!XmasWorld.truckOn && timer > 6f && XmasWorld.truckFront > 9000f && scaredUp)) {
                    scaredUp = false
                    state = C_DOWN
                    timer = 0f
                }
            }
            C_DOWN -> {
                val u = (timer / 0.6f).coerceIn(0f, 1f)
                yUp = TREE_H * (1f - u)
                x = TREE_X + 46f * u
                if (u >= 1f) {
                    yUp = 0f
                    state = C_IDLE
                    timer = 0f
                    idleFor = 3f + Random.nextFloat() * 3f
                }
            }
            C_SCARED -> {
                val tx = TREE_X + 40f
                val dx = tx - x
                val sp = 135f * dt
                face = if (dx > 0f) 1 else -1
                if (abs(dx) <= sp) {
                    x = tx
                    startX = x
                    state = C_CLIMB
                    scaredUp = true
                    timer = 0f
                } else {
                    x += sp * (if (dx > 0f) 1f else -1f)
                }
            }
            C_PLAY -> if (timer > 4.5f) {
                state = C_IDLE
                timer = 0f
                idleFor = 3f + Random.nextFloat() * 3f
            }
            C_SLIDE -> {
                val a = abs(tilt)
                if (a > 7f && cool <= 0f) {
                    state = C_HANG
                    timer = 0f
                    face = if (tilt < 0f) 1 else -1
                } else if (a < 1.8f) {
                    state = C_IDLE
                    timer = 0f
                    idleFor = 1.5f
                } else {
                    val dir = if (tilt < 0f) 1f else -1f
                    x += dir * min(a, 8f) * 5f * dt
                    face = if (dir > 0f) 1 else -1
                    x = x.coerceIn(24f, max(40f, wDp - 24f))
                }
            }
            C_HANG -> {
                // he climbs up the slope with both paws, then loses his grip
                val u = (timer / 1.5f).coerceIn(0f, 1f)
                yUp = 22f * sin(u * PI.toFloat() / 2f)
                if (timer > 1.7f || abs(tilt) < 2f) {
                    cool = 8f
                    startFall(-tilt * 5f)
                }
            }
            C_FALL -> {
                val prev = yUp
                velUp -= GRAVITY * dt
                yUp += velUp * dt
                x += vx * dt
                val lo = 18f
                val hi = max(40f, wDp - 18f)
                if (x < lo) {
                    x = lo
                    vx = abs(vx) * 0.4f
                } else if (x > hi) {
                    x = hi
                    vx = -abs(vx) * 0.4f
                }
                val onTree = abs(x - TREE_X) < 16f && prev >= TREE_H - 1f
                val floor = if (onTree) TREE_H else 0f
                if (velUp <= 0f && yUp <= floor) {
                    yUp = floor
                    impact = max(impact, -velUp)
                    squash = 1f
                    if (velUp < -260f) {
                        velUp = -velUp * 0.28f
                        vx *= 0.6f
                    } else {
                        velUp = 0f
                        vx = 0f
                        if (onTree) {
                            x = TREE_X
                            state = C_NAP
                            timer = 0f
                        } else {
                            dizzyFor = if (impact > 450f) 2f else 0.9f
                            state = C_DIZZY
                            timer = 0f
                        }
                    }
                }
            }
            C_DIZZY -> if (timer > dizzyFor) {
                state = C_IDLE
                timer = 0f
                idleFor = 1.5f + Random.nextFloat() * 2f
            }
        }
    }
}

@Composable
fun NavCatScene(s: AppState) {
    val ctx = LocalContext.current
    remember { LookPrefs.init(ctx); 0 }
    if (LookPrefs.catOn && !Opts.lite) {
        val d = LocalDensity.current.density
        val brain = remember { CatBrain() }
        brain.d = d
        androidx.compose.runtime.DisposableEffect(brain) {
            CatFlight.brain = brain
            onDispose { if (CatFlight.brain === brain) CatFlight.brain = null }
        }
        var tick by remember { mutableStateOf(0L) }
        val still = s.reduceMotion || s.batterySaver || Opts.lite
        val hour = rememberHour()
        val night = hour >= 22f || hour < 6f
        val playingNow by rememberUpdatedState(s.playing)
        val nightNow by rememberUpdatedState(night)
        val accent = s.accent
        LaunchedEffect(still) {
            if (!still) {
                var last = withFrameNanos { it }
                while (true) {
                    val now = withFrameNanos { it }
                    if (Perf.on && now - last < Perf.frameGap) continue
                    val dt = ((now - last) / 1_000_000_000f).coerceAtMost(0.1f)
                    last = now
                    brain.update(dt, playingNow, nightNow)
                    tick = now
                }
            }
        }
        // the phone's tilt and shakes move the cat (accelerometer, only while the cat is on screen)
        DisposableEffect(still) {
            val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            val sensor = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            val l = object : SensorEventListener {
                override fun onSensorChanged(e: SensorEvent) {
                    val ax = e.values[0]
                    val ay = e.values[1]
                    val az = e.values[2]
                    brain.tilt += (ax - brain.tilt) * 0.12f
                    val mag = sqrt(ax * ax + ay * ay + az * az)
                    brain.gLowX += (ax - brain.gLowX) * 0.08f
                    brain.gLowY += (ay - brain.gLowY) * 0.08f
                    brain.linX = ax - brain.gLowX
                    brain.linY = ay - brain.gLowY
                    val jerk = abs(mag - 9.8f)
                    if (jerk > 14f) brain.shaken(jerk)
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
            }
            if (!still && sm != null && sensor != null) {
                sm.registerListener(l, sensor, Perf.sensorDelay)
            }
            onDispose { sm?.unregisterListener(l) }
        }
        val src2 = remember { MutableInteractionSource() }
        Box(
            Modifier
                .fillMaxWidth()
                .layout { m, c ->
                    val pl = m.measure(c)
                    val pull = 10.dp.roundToPx()
                    layout(pl.width, pl.height - pull) { pl.place(0, 0) }
                }
                .height(76.dp)
                .onSizeChanged { brain.wDp = it.width / d }
                .onGloballyPositioned {
                    val pr = it.positionInRoot()
                    brain.stripX = pr.x
                    brain.stripY = pr.y
                    brain.stripOk = true
                }
                // tap the cat: meow and hop. Hold and drag him: he dangles, and falls when you let go.
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val cxPx = brain.x * d
                        val cyPx = (75f - brain.yUp - 26f) * d
                        val hit = abs(down.position.x - cxPx) < 30f * d && abs(down.position.y - cyPx) < 32f * d
                        if (!hit) return@awaitEachGesture
                        down.consume()
                        var moved = false
                        var last = down.position
                        val slop = viewConfiguration.touchSlop
                        while (true) {
                            val ev = awaitPointerEvent()
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                            if (!ch.pressed) {
                                if (moved) brain.release() else brain.poke()
                                break
                            }
                            if (!moved && (ch.position - down.position).getDistance() > slop) {
                                moved = true
                                brain.grab()
                            }
                            if (moved) {
                                brain.dragBy((ch.position.x - last.x) / d, (ch.position.y - last.y) / d)
                                ch.consume()
                            }
                            last = ch.position
                        }
                    }
                }
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val ignore = tick
                val playing = playingNow
                drawScene(brain, density, playing, accent, still)
            }
            // tap the bowl: refill and call him
            Box(
                Modifier
                    .offset { IntOffset(((brain.wDp - 56f) * d).toInt(), (34f * d).toInt()) }
                    .size(56.dp, 42.dp)
                    .clickable(interactionSource = src2, indication = null) { brain.refill() }
            )
            // the "meow!" bubble
            Box(
                Modifier
                    .offset {
                        val t0 = tick
                        IntOffset(((brain.x - 22f) * d).toInt(), ((75f - brain.yUp - 74f) * d).toInt() + (if (t0 < 0L) 1 else 0))
                    }
                    .graphicsLayer {
                        val t0 = tick
                        alpha = if (brain.meow > 0f && t0 >= 0L) 1f else 0f
                    }
                    .background(Color.White, RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) { Text(if (brain.state == C_SCARED) "eek!!" else "meow!", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
        }
    }
}

private fun DrawScope.drawScene(b: CatBrain, d: Float, playing: Boolean, accent: Color, still: Boolean) {
    val ground = size.height - 1f * d
    val platTop = ground - TREE_H * d
    // ---- cat tree (slim, so it covers less of the screen behind it)
    val wood = Color(0xFF8B6B4A)
    val rope1 = Color(0xFFD9C29A)
    val rope2 = Color(0xFFB89C70)
    val tx = TREE_X * d
    drawRoundRect(wood, Offset(tx - 16f * d, ground - 4f * d), Size(32f * d, 4f * d), androidx.compose.ui.geometry.CornerRadius(2f * d))
    drawRect(rope1, Offset(tx - 3f * d, platTop), Size(6f * d, TREE_H * d - 4f * d))
    var ry = platTop + 2f * d
    while (ry < ground - 6f * d) {
        drawLine(rope2, Offset(tx - 3f * d, ry), Offset(tx + 3f * d, ry + 2f * d), strokeWidth = 1.2f * d)
        ry += 4f * d
    }
    drawRoundRect(wood, Offset(tx - 16f * d, platTop - 1f * d), Size(32f * d, 5f * d), androidx.compose.ui.geometry.CornerRadius(3f * d))
    drawRoundRect(Color(0xFF5C7A89), Offset(tx - 15f * d, platTop - 3f * d), Size(30f * d, 3.5f * d), androidx.compose.ui.geometry.CornerRadius(2f * d))
    // hanging ball
    val sw = if (still) 0f else sin(b.anim * 2.2f) * 0.25f + (if (b.state == C_PLAY) sin(b.anim * 7f) * 0.5f else 0f)
    val hx0 = tx + 14f * d
    val hy0 = platTop + 4f * d
    val len = 20f * d
    val bx = hx0 + sin(sw) * len
    val by = hy0 + cos(sw) * len
    drawLine(Color.White.copy(alpha = 0.6f), Offset(hx0, hy0), Offset(bx, by), strokeWidth = 1f * d)
    drawCircle(Color(0xFFE0652B), 4.5f * d, Offset(bx, by))
    drawCircle(Color.White.copy(alpha = 0.5f), 1.4f * d, Offset(bx - 1.5f * d, by - 1.5f * d))
    // ---- food bowl
    val bwx = size.width - 30f * d
    val bowlP = Path()
    bowlP.moveTo(bwx - 14f * d, ground - 9f * d)
    bowlP.lineTo(bwx + 14f * d, ground - 9f * d)
    bowlP.quadraticBezierTo(bwx + 12f * d, ground, bwx, ground)
    bowlP.quadraticBezierTo(bwx - 12f * d, ground, bwx - 14f * d, ground - 9f * d)
    bowlP.close()
    drawPath(bowlP, Color(0xFF4F7FE0))
    drawOval(Color(0xFF7FA8FF), Offset(bwx - 15f * d, ground - 11f * d), Size(30f * d, 5f * d))
    val food = (b.bowl * 7f).toInt()
    for (i in 0 until food) {
        val fx = bwx + ((i % 4) - 1.5f) * 6f * d
        val fy = ground - 10f * d - (i / 4) * 3.5f * d
        drawCircle(Color(0xFF8B5A2B), 2.4f * d, Offset(fx, fy))
    }
    // ---- soft shadow on the floor (shrinks while he is high up)
    val cx = b.x * d
    if (b.state != C_NAP && b.state != C_CLIMB && b.state != C_DOWN) {
        val h = b.yUp
        val sh = (1f - h / 220f).coerceIn(0f, 1f)
        val sw2 = (30f - h * 0.08f).coerceAtLeast(12f) * d
        drawOval(Color.Black.copy(alpha = 0.28f * sh), Offset(cx - sw2 / 2f, ground - 2f * d), Size(sw2, 4f * d))
    }
    // ---- the cat
    val u = d * 0.62f
    var bodyRot = 0f
    var bob = 0f
    var headDx = 0f
    var headDy = 0f
    var headRot = 0f
    var eyes = 0
    var pawUp = 0f
    var pawBoth = false
    var pawSide = if (b.face >= 0) 1 else -1
    var mouth = if (b.meow > 0f) 1f else 0f
    var dizzy = false
    val t = b.anim
    var tailSw = if (still) 0f else sin(t * (if (playing) 4.5f else 2f))
    var blink = false
    when (b.state) {
        C_WALK -> {
            bodyRot = 6f * sin(t * 12f)
            bob = -2.5f * abs(sin(t * 12f))
        }
        C_SCARED -> {
            eyes = 2
            mouth = 1f
            bodyRot = 9f * sin(t * 22f)
            bob = -3.5f * abs(sin(t * 20f))
            tailSw = sin(t * 18f)
        }
        C_EAT -> {
            headDy = 9f + 2.5f * abs(sin(t * 8f))
            headDx = 8f * b.face
            headRot = 18f * b.face
            eyes = 1
        }
        C_CLIMB -> bob = -8f * sin(min(1f, b.timer / 0.7f) * PI.toFloat())
        C_DOWN -> bob = -8f * sin(min(1f, b.timer / 0.6f) * PI.toFloat())
        C_NAP -> {
            eyes = 1
            headDy = 3f
            headRot = 6f
            bob = 0.6f * sin(t * 1.6f)
        }
        C_PLAY -> {
            eyes = 2
            headRot = -8f
            pawSide = -1
            pawUp = max(0f, sin(t * 7f))
        }
        C_DRAG -> {
            // dangling from the fingertip
            eyes = 2
            mouth = 0.8f
            bodyRot = (b.sway * 0.5f).coerceIn(-26f, 26f)
            headRot = -bodyRot * 0.5f
            pawUp = 0.7f
            pawBoth = true
            tailSw = sin(t * 9f)
            bob = 2f
        }
        C_FALL -> {
            eyes = 2
            mouth = 1f
            bodyRot = 14f * sin(t * 9f) + (b.vx * 0.15f).coerceIn(-12f, 12f)
            pawUp = 1f
            pawBoth = true
            headDy = -2f
            tailSw = sin(t * 14f)
        }
        C_DIZZY -> {
            eyes = 1
            dizzy = true
            headRot = 11f * sin(t * 9f)
            bodyRot = 3f * sin(t * 7f)
            bob = 1.5f
        }
        C_SLIDE -> {
            eyes = 2
            bodyRot = (-b.tilt * 1.6f).coerceIn(-15f, 15f)
            bob = -1f * abs(sin(t * 10f))
            tailSw = sin(t * 8f)
        }
        C_HANG -> {
            eyes = 2
            pawUp = 1f
            pawBoth = true
            bodyRot = -14f * b.face + 3f * sin(t * 20f)
            headDy = -2f
            mouth = 0.5f
            tailSw = sin(t * 12f)
        }
        else -> {
            val ph = (b.timer % 7f) / 7f
            if (ph > 0.5f && ph < 0.8f) {
                pawUp = 1f
                headRot = 10f
                eyes = 1
            }
            blink = ph > 0.2f && ph < 0.23f
        }
    }
    if (playing && (b.state == C_IDLE || b.state == C_WALK)) headDy += 1.3f * sin(t * 2f * PI.toFloat() * 1.7f)
    if (b.hop > 0f) bob -= 14f * sin((1f - b.hop / 0.5f) * PI.toFloat())
    bob += 4f * b.squash
    val gy = ground - b.yUp * d
    if (!b.flying) drawOrangeCat(cx, gy, u, bodyRot, bob, headDx, headDy, headRot, eyes, blink, tailSw, pawUp, pawBoth, pawSide, mouth, dizzy, t, XmasPrefs.active())
    // sleepy z's
    if (b.state == C_NAP) {
        for (i in 0 until 3) {
            val ph = ((t * 0.5f + i / 3f) % 1f)
            val zs = (4f + i * 2f) * d
            val zx = cx + (14f + ph * 12f) * d
            val zy = gy - (36f + ph * 26f) * d
            val za = sin(ph * PI.toFloat()).coerceIn(0f, 1f)
            val z = Path()
            z.moveTo(zx, zy)
            z.lineTo(zx + zs, zy)
            z.lineTo(zx, zy + zs)
            z.lineTo(zx + zs, zy + zs)
            drawPath(z, Color.White.copy(alpha = 0.85f * za), style = Stroke(width = 1.5f * d, cap = StrokeCap.Round))
        }
    }
}

private fun fur(i: Int): Float = (((i * 7919 + 131) % 997) / 997f)

private fun DrawScope.drawOrangeCat(
    cx: Float,
    groundY: Float,
    k: Float,
    bodyRot: Float,
    bob: Float,
    headDx: Float,
    headDy: Float,
    headRot: Float,
    eyes: Int,
    blink: Boolean,
    tailSw: Float,
    pawUp: Float,
    pawBoth: Boolean,
    pawSide: Int,
    mouth: Float,
    dizzy: Boolean,
    t: Float,
    hat: Boolean = false
) {
    val orange = Color(0xFFF2992A)
    val orangeD = Color(0xFFC96F10)
    val orangeDD = Color(0xFF8E4A08)
    val orangeL = Color(0xFFFFC46A)
    val belly = Color(0xFFF6E0B8)
    val paw = Color(0xFFFFE9C8)
    val dark = Color(0xFF2E1A06)
    val stripe = Color(0x77964E06)
    withTransform({
        translate(cx - 50f * k, groundY - 78f * k + bob * k)
        scale(k, k, Offset.Zero)
        rotate(bodyRot, Offset(50f, 76f))
    }) {
        // soft contact shadow under the whole cat
        drawOval(
            Brush.radialGradient(0f to Color.Black.copy(alpha = 0.38f), 1f to Color.Transparent, center = Offset(50f, 77f), radius = 36f),
            Offset(14f, 70f), Size(72f, 14f)
        )
        // tail: shaded tube with tabby rings and a dark tip
        val tx1 = 96f + tailSw * 6f
        val tcy = 74f + tailSw * 4f
        val tail = Path()
        tail.moveTo(76f, 72f)
        tail.quadraticBezierTo(104f, tcy, tx1, 46f)
        drawPath(tail, orangeDD, style = Stroke(width = 9f, cap = StrokeCap.Round))
        drawPath(tail, orangeD, style = Stroke(width = 7.2f, cap = StrokeCap.Round))
        drawPath(tail, orange, style = Stroke(width = 4.6f, cap = StrokeCap.Round))
        drawPath(tail, orangeL.copy(alpha = 0.55f), style = Stroke(width = 1.6f, cap = StrokeCap.Round))
        for (i in 1..4) {
            val u = i / 5f
            val qx = (1 - u) * (1 - u) * 76f + 2 * (1 - u) * u * 104f + u * u * tx1
            val qy = (1 - u) * (1 - u) * 72f + 2 * (1 - u) * u * tcy + u * u * 46f
            drawCircle(stripe, 2.6f, Offset(qx, qy))
        }
        drawCircle(Color(0xFF6B3E12), 3.9f, Offset(tx1, 46.5f))
        // back haunches (they give the body its weight)
        for (side in intArrayOf(-1, 1)) {
            val hx = if (side < 0) 10f else 64f
            drawOval(
                Brush.radialGradient(
                    0f to orangeL, 0.55f to orange, 1f to orangeD,
                    center = Offset(hx + 13f - 4f * side, 54f), radius = 22f
                ),
                Offset(hx, 44f), Size(26f, 34f)
            )
            drawOval(paw, Offset(hx + 1f, 72f), Size(24f, 8f))
            drawLine(stripe, Offset(hx + 5f, 56f), Offset(hx + 12f, 58f), strokeWidth = 2.4f, cap = StrokeCap.Round)
            drawLine(stripe, Offset(hx + 5f, 63f), Offset(hx + 12f, 64f), strokeWidth = 2.4f, cap = StrokeCap.Round)
        }
        // body: round volume, light from the top left
        drawOval(
            Brush.radialGradient(
                0f to orangeL, 0.50f to orange, 0.85f to orangeD, 1f to orangeDD,
                center = Offset(42f, 38f), radius = 50f
            ),
            Offset(17f, 28f), Size(66f, 50f)
        )
        // shade towards the floor
        drawOval(
            Brush.verticalGradient(0f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.28f), startY = 46f, endY = 78f),
            Offset(17f, 28f), Size(66f, 50f)
        )
        // fur edge: lots of short strands around the outline
        for (i in 0 until 44) {
            val a = (2.0 * PI * i / 44.0).toFloat()
            val ex = 50f + 33f * cos(a)
            val ey = 53f + 25f * sin(a)
            if (ey < 42f) continue
            val len = 2.2f + 3.4f * fur(i)
            val ja = a + (fur(i + 50) - 0.5f) * 0.5f
            drawLine(
                if (i % 2 == 0) orangeL.copy(alpha = 0.7f) else orangeD.copy(alpha = 0.7f),
                Offset(ex - 1.2f * cos(a), ey - 1.2f * sin(a)),
                Offset(ex + len * cos(ja), ey + len * sin(ja)),
                strokeWidth = 0.9f, cap = StrokeCap.Round
            )
        }
        // rim light on the upper left, a thin bright edge
        drawArc(orangeL.copy(alpha = 0.75f), 195f, 75f, false, Offset(17.5f, 28.5f), Size(65f, 49f), style = Stroke(width = 1.4f, cap = StrokeCap.Round))
        // tabby stripes on both flanks
        for (i in 0 until 4) {
            drawLine(stripe, Offset(19f, 38f + i * 8f), Offset(31f, 41f + i * 8f), strokeWidth = 3.2f, cap = StrokeCap.Round)
            drawLine(stripe, Offset(81f, 38f + i * 8f), Offset(69f, 41f + i * 8f), strokeWidth = 3.2f, cap = StrokeCap.Round)
        }
        // soft chest and belly fur
        drawOval(
            Brush.radialGradient(0f to belly, 0.7f to belly.copy(alpha = 0.55f), 1f to Color(0x00F3D9A8), center = Offset(50f, 58f), radius = 21f),
            Offset(30f, 42f), Size(40f, 38f)
        )
        for (i in 0 until 12) {
            val fx = 38f + fur(i + 9) * 24f
            val fy = 52f + fur(i + 31) * 20f
            drawLine(belly.copy(alpha = 0.9f), Offset(fx, fy), Offset(fx - 0.8f, fy + 3.2f), strokeWidth = 0.8f, cap = StrokeCap.Round)
        }
        // front legs and paws
        for (side in intArrayOf(-1, 1)) {
            if ((side == pawSide || pawBoth) && pawUp > 0.01f) {
                val px = 50f + (9f + pawUp * 3f) * side
                val py = 74f - 40f * pawUp
                drawLine(orangeD, Offset(50f + 14f * side, 56f), Offset(px, py), strokeWidth = 9f, cap = StrokeCap.Round)
                drawLine(orange, Offset(50f + 14f * side, 56f), Offset(px, py), strokeWidth = 7f, cap = StrokeCap.Round)
                drawCircle(paw, 5f, Offset(px, py))
                for (j in -1..1) drawCircle(Color(0xFFE59A8A), 1.1f, Offset(px + j * 2.1f, py - 1.2f))
                drawCircle(Color(0xFFE59A8A), 1.6f, Offset(px, py + 1.4f))
            } else {
                val lx = 50f + 11f * side
                drawRoundRect(
                    Brush.horizontalGradient(0f to orange, 1f to orangeD, startX = lx - 6f, endX = lx + 6f),
                    Offset(lx - 6f, 52f), Size(12f, 24f), androidx.compose.ui.geometry.CornerRadius(6f)
                )
                drawOval(paw, Offset(lx - 7.5f, 69f), Size(15f, 9f))
                drawLine(orangeD.copy(alpha = 0.6f), Offset(lx - 1.4f, 73f), Offset(lx - 1.4f, 77f), strokeWidth = 0.7f)
                drawLine(orangeD.copy(alpha = 0.6f), Offset(lx + 1.8f, 73f), Offset(lx + 1.8f, 77f), strokeWidth = 0.7f)
            }
        }
        // head
        withTransform({
            translate(headDx, headDy)
            rotate(headRot, Offset(50f, 40f))
        }) {
            // shadow the head casts on the chest
            drawOval(Color.Black.copy(alpha = 0.18f), Offset(31f, 40f), Size(38f, 12f))
            val ear1 = Path()
            ear1.moveTo(29f, 24f)
            ear1.lineTo(32f, 2f)
            ear1.lineTo(47f, 13f)
            ear1.close()
            val ear2 = Path()
            ear2.moveTo(53f, 13f)
            ear2.lineTo(68f, 2f)
            ear2.lineTo(71f, 24f)
            ear2.close()
            drawPath(ear1, orangeD)
            drawPath(ear2, orangeD)
            val in1 = Path()
            in1.moveTo(33f, 20f)
            in1.lineTo(34.5f, 7f)
            in1.lineTo(43f, 14f)
            in1.close()
            val in2 = Path()
            in2.moveTo(57f, 14f)
            in2.lineTo(65.5f, 7f)
            in2.lineTo(67f, 20f)
            in2.close()
            drawPath(in1, Color(0xFFD9857A))
            drawPath(in2, Color(0xFFD9857A))
            for (i in 0 until 5) {
                drawLine(Color(0xFFFFE3D0).copy(alpha = 0.8f), Offset(36f + i * 1.2f, 18f), Offset(36.5f + i * 1.4f, 12f), strokeWidth = 0.7f, cap = StrokeCap.Round)
                drawLine(Color(0xFFFFE3D0).copy(alpha = 0.8f), Offset(60f + i * 1.2f, 18f), Offset(61f + i * 1.0f, 12f), strokeWidth = 0.7f, cap = StrokeCap.Round)
            }
            // face volume: lit from the top left, darker at the jaw
            drawOval(
                Brush.radialGradient(
                    0f to orangeL, 0.55f to orange, 1f to orangeD,
                    center = Offset(44f, 22f), radius = 32f
                ),
                Offset(26f, 10f), Size(48f, 39f)
            )
            // cheek fluff
            val ch1 = Path()
            ch1.moveTo(27f, 31f)
            ch1.lineTo(19f, 37f)
            ch1.lineTo(23f, 39f)
            ch1.lineTo(20f, 43f)
            ch1.lineTo(30f, 42f)
            ch1.close()
            val ch2 = Path()
            ch2.moveTo(73f, 31f)
            ch2.lineTo(81f, 37f)
            ch2.lineTo(77f, 39f)
            ch2.lineTo(80f, 43f)
            ch2.lineTo(70f, 42f)
            ch2.close()
            drawPath(ch1, orange)
            drawPath(ch2, orange)
            for (i in 0 until 14) {
                val a = (PI * (0.15 + 0.7 * fur(i + 3))).toFloat()
                val sx = 50f + 24f * cos(a + PI.toFloat())
                val sy = 28f + 15f * sin(a)
                drawLine(
                    if (i % 2 == 0) orangeL.copy(alpha = 0.7f) else orangeD.copy(alpha = 0.7f),
                    Offset(sx, sy), Offset(sx - 3f * (if (sx < 50f) 1f else -1f) * fur(i + 7) - 1f, sy + 2.5f), strokeWidth = 0.8f, cap = StrokeCap.Round
                )
            }
            drawArc(orangeL.copy(alpha = 0.8f), 200f, 70f, false, Offset(26.5f, 10.5f), Size(47f, 38f), style = Stroke(width = 1.3f, cap = StrokeCap.Round))
            // forehead stripes
            drawLine(orangeD, Offset(50f, 12f), Offset(50f, 20f), strokeWidth = 1.9f, cap = StrokeCap.Round)
            drawLine(orangeD, Offset(44f, 13f), Offset(45f, 19f), strokeWidth = 1.9f, cap = StrokeCap.Round)
            drawLine(orangeD, Offset(56f, 13f), Offset(55f, 19f), strokeWidth = 1.9f, cap = StrokeCap.Round)
            // muzzle
            drawOval(
                Brush.radialGradient(0f to Color(0xFFFFF0D8), 1f to Color(0xFFF6D9A8), center = Offset(50f, 38f), radius = 12f),
                Offset(38f, 31f), Size(24f, 16f)
            )
            // eyes with depth: socket shade, glassy iris, two highlights
            for (ex in floatArrayOf(41f, 59f)) {
                if (eyes == 1) {
                    val arc = Path()
                    arc.moveTo(ex - 4.8f, 29.5f)
                    arc.quadraticBezierTo(ex, 33.4f, ex + 4.8f, 29.5f)
                    drawPath(arc, dark, style = Stroke(width = 1.7f, cap = StrokeCap.Round))
                } else {
                    drawOval(Color(0x44301800), Offset(ex - 6.6f, 23.6f), Size(13.2f, 11.6f))
                    drawOval(Color(0xFFFFF8E6), Offset(ex - 5.6f, 24.4f), Size(11.2f, 9.8f))
                    drawCircle(
                        Brush.radialGradient(
                            0f to Color(0xFFE2F07A), 0.55f to Color(0xFF8DBB2F), 1f to Color(0xFF34600F),
                            center = Offset(ex, 29.4f), radius = 4.2f
                        ),
                        4.1f, Offset(ex, 29.4f)
                    )
                    drawOval(dark, Offset(ex - 1.1f, 26.4f), Size(2.2f, 6.2f))
                    drawCircle(Color.White, 1.25f, Offset(ex - 1.6f, 27.4f))
                    drawCircle(Color.White.copy(alpha = 0.8f), 0.6f, Offset(ex + 1.6f, 31.2f))
                    if (blink) {
                        drawRect(orange, Offset(ex - 6.5f, 23.2f), Size(13f, 11.5f))
                        drawLine(dark, Offset(ex - 5f, 29.5f), Offset(ex + 5f, 29.5f), strokeWidth = 1.2f)
                    } else if (eyes == 0) {
                        drawRect(orange, Offset(ex - 6.5f, 23.2f), Size(13f, 5.4f))
                        drawLine(dark, Offset(ex - 5.8f, 28.7f), Offset(ex + 5.8f, 28.7f), strokeWidth = 1.4f)
                    }
                }
            }
            // nose with a shine, mouth, curved whiskers
            val nose = Path()
            nose.moveTo(47f, 34.6f)
            nose.quadraticBezierTo(50f, 33.6f, 53f, 34.6f)
            nose.lineTo(50f, 38.4f)
            nose.close()
            drawPath(nose, Brush.verticalGradient(0f to Color(0xFFE88E8E), 1f to Color(0xFFC25E62), startY = 34f, endY = 38.5f))
            drawCircle(Color.White.copy(alpha = 0.7f), 0.7f, Offset(49f, 35.2f))
            if (mouth > 0.1f) {
                drawOval(Color(0xFF5A1F1F), Offset(47.5f, 38.8f), Size(5f, 4.8f * mouth))
                drawOval(Color(0xFFE28C8C), Offset(48.6f, 38.8f + 3.2f * mouth), Size(2.8f, 1.6f * mouth))
            } else {
                val m = Path()
                m.moveTo(50f, 38.4f)
                m.lineTo(50f, 40f)
                m.quadraticBezierTo(47.5f, 42.2f, 45.5f, 40.2f)
                m.moveTo(50f, 40f)
                m.quadraticBezierTo(52.5f, 42.2f, 54.5f, 40.2f)
                drawPath(m, dark, style = Stroke(width = 0.9f, cap = StrokeCap.Round))
            }
            for (i in 0 until 3) {
                val y0 = 35.5f + i * 2.1f
                val wl = Path()
                wl.moveTo(40f, y0)
                wl.quadraticBezierTo(30f, y0 - 3f + i * 3f, 19f, y0 - 3f + i * 5.5f)
                val wr = Path()
                wr.moveTo(60f, y0)
                wr.quadraticBezierTo(70f, y0 - 3f + i * 3f, 81f, y0 - 3f + i * 5.5f)
                drawPath(wl, Color.White.copy(alpha = 0.8f), style = Stroke(width = 0.7f, cap = StrokeCap.Round))
                drawPath(wr, Color.White.copy(alpha = 0.8f), style = Stroke(width = 0.7f, cap = StrokeCap.Round))
            }
            // dizzy stars circling his head
            if (dizzy) {
                for (i in 0 until 3) {
                    val a = t * 6f + i * 2.09f
                    drawCircle(Color(0xFFFFE066), 1.9f, Offset(50f + 20f * cos(a), 5f + 4f * sin(a)))
                }
            }
            // Santa hat (shown in the Christmas season), it tilts with the head and the pom-pom swings
            if (hat) {
                val sw = if (tailSw.isNaN()) 0f else tailSw
                val tipX = 77f + sw * 2.5f
                val tipY = 6f + sw * 1.2f
                val cone = Path()
                cone.moveTo(29f, 15f)
                cone.quadraticBezierTo(30f, -9f, 56f, -13f)
                cone.quadraticBezierTo(72f, -14f, tipX, tipY)
                cone.lineTo(71f, 15f)
                cone.close()
                drawPath(
                    cone,
                    Brush.horizontalGradient(0f to Color(0xFFF0423C), 0.55f to Color(0xFFD02424), 1f to Color(0xFF8E1010), startX = 28f, endX = 78f)
                )
                // fold shadow and highlight
                drawLine(Color(0x55FFFFFF), Offset(36f, 10f), Offset(45f, -8f), strokeWidth = 1.6f, cap = StrokeCap.Round)
                drawLine(Color(0x44000000), Offset(62f, 12f), Offset(68f, 0f), strokeWidth = 2f, cap = StrokeCap.Round)
                // fluffy white band
                drawRoundRect(
                    Brush.verticalGradient(0f to Color.White, 1f to Color(0xFFD9DEE8), startY = 9f, endY = 20f),
                    Offset(26f, 9.5f), Size(48f, 10.5f), androidx.compose.ui.geometry.CornerRadius(5.2f)
                )
                for (i in 0 until 9) {
                    drawCircle(Color.White, 3.0f, Offset(29f + i * 5.3f, 9.6f + fur(i + 2) * 1.4f))
                    drawCircle(Color(0xFFE4E8F0), 2.6f, Offset(29f + i * 5.3f, 19.8f - fur(i + 5) * 1.2f))
                }
                // pom-pom
                drawCircle(
                    Brush.radialGradient(0f to Color.White, 0.8f to Color(0xFFF1F3F8), 1f to Color(0xFFCBD2DE), center = Offset(tipX - 1f, tipY - 1f), radius = 6f),
                    5.6f, Offset(tipX, tipY + 1f)
                )
                for (i in 0 until 8) {
                    val a = (2.0 * PI * i / 8.0).toFloat()
                    drawLine(Color.White, Offset(tipX + 4.8f * cos(a), tipY + 1f + 4.8f * sin(a)), Offset(tipX + 7f * cos(a), tipY + 1f + 7f * sin(a)), strokeWidth = 1f, cap = StrokeCap.Round)
                }
            }
        }
    }
}

/** Shake the phone: the cat flies around the whole screen, bounces off the edges and lands back on his floor. */
@Composable
fun CatShakeOverlay(s: AppState) {
    if (Opts.lite) return
    val brain = CatFlight.brain ?: return
    if (!brain.flying) return
    val cfg = LocalConfiguration.current
    val d = LocalDensity.current.density
    var tick by remember { mutableStateOf(0L) }
    LaunchedEffect(brain) {
        var last = withFrameNanos { it }
        while (brain.flying) {
            val now = withFrameNanos { it }
            if (Perf.on && now - last < Perf.frameGap) continue
            val dt = ((now - last) / 1_000_000_000f).coerceAtMost(0.04f)
            last = now
            brain.anim += dt
            brain.stepFlight(dt, cfg.screenWidthDp * d, brain.stripY + 75f * d)
            tick = now
        }
    }
    Canvas(Modifier.fillMaxSize()) {
        val ignore = tick
        val air = brain.fy < brain.stripY + 70f * d
        drawOrangeCat(
            brain.fx, brain.fy, d * 0.62f, brain.frot, 0f, 0f, if (air) -2f else 0f, -brain.frot * 0.4f,
            if (air) 2 else 1, false, sin(brain.anim * 14f), if (air) 1f else 0f, air, 1, 1f, !air && false, brain.anim,
            XmasPrefs.active()
        )
    }
}
