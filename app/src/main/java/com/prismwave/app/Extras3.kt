package com.prismwave.app

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

// ------------------------------------------------------------ 1) full lyrics: the controls fade away after 10 seconds

class LyricsControlFade {
    var shown by mutableStateOf(true)
    var last = SystemClock.elapsedRealtime()
    fun touch() {
        last = SystemClock.elapsedRealtime()
        if (!shown) shown = true
    }
}

@Composable
fun rememberLyricsControlFade(active: Boolean): LyricsControlFade {
    val f = remember { LyricsControlFade() }
    LaunchedEffect(active) {
        f.touch()
        if (active) {
            while (true) {
                delay(500)
                if (f.shown && SystemClock.elapsedRealtime() - f.last > 10_000L) f.shown = false
            }
        }
    }
    return f
}

// any touch on the lyrics screen brings the controls back and restarts the 10 seconds
fun Modifier.lyricsIdleWatch(f: LyricsControlFade): Modifier = this.pointerInput(f) {
    awaitEachGesture {
        while (true) {
            val ev = awaitPointerEventScopeEvent()
            f.touch()
            if (ev) break
        }
    }
}

// small helper: waits for the next event on the Initial pass (so nobody can hide it from us), true when all fingers are up
private suspend fun androidx.compose.ui.input.pointer.AwaitPointerEventScope.awaitPointerEventScopeEvent(): Boolean {
    val e = awaitPointerEvent(PointerEventPass.Initial)
    return e.changes.none { it.pressed }
}

@Composable
fun Modifier.lyricsControlsFade(f: LyricsControlFade): Modifier {
    val a by animateFloatAsState(if (f.shown) 1f else 0f, tween(450), label = "lyCtl")
    return this
        .graphicsLayer {
            alpha = a
            translationY = (1f - a) * 36f * density
        }
        .then(
            if (!f.shown) {
                // while hidden, the first touch only brings the controls back, it never presses a hidden button
                Modifier.pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial).consume()
                        while (true) {
                            val e = awaitPointerEvent(PointerEventPass.Initial)
                            e.changes.forEach { it.consume() }
                            if (e.changes.none { it.pressed }) break
                        }
                    }
                }
            } else {
                Modifier
            }
        )
}

// ------------------------------------------------------------ 3) Home: Pick up where you left off

@Composable
fun PickUpSection(s: AppState, history: List<Song>) {
    val list = history.distinctBy { it.id }.take(10)
    if (list.isEmpty()) return
    Column {
        Text(
            "Pick up where you left off",
            color = Color.White,
            fontFamily = PrismFont,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 12.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(list) { i, sg ->
                val cur = s.current?.id == sg.id
                Row(
                    Modifier
                        .appear(i)
                        .width(276.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(if (cur) s.accent.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.09f))
                        .softClick { s.play(sg, list) }
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Cover(sg, Modifier.size(66.dp), 18.dp, 20.sp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        if (i == 0) {
                            Text("Last played", color = s.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Text(
                            sg.title,
                            color = if (cur) s.accent else Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(sg.artist, color = TextDim, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        Modifier.size(40.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------ 5) hold the mini player: it opens into a big media card

object HoldCard {
    var open by mutableStateOf(false)
}

// press and hold (about half a second) without moving; the rest of that touch is swallowed so the mini player does not also tap
private fun Modifier.holdDetector(onLong: () -> Unit): Modifier = this.pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val slop = viewConfiguration.touchSlop
        val r = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
            while (true) {
                val ev = awaitPointerEvent(PointerEventPass.Initial)
                val ch = ev.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull false
                if (!ch.pressed) return@withTimeoutOrNull false
                if ((ch.position - down.position).getDistance() > slop) return@withTimeoutOrNull false
            }
            @Suppress("UNREACHABLE_CODE")
            false
        }
        if (r == null) {
            onLong()
            while (true) {
                val ev = awaitPointerEvent(PointerEventPass.Initial)
                ev.changes.forEach { it.consume() }
                if (ev.changes.none { it.pressed }) break
            }
        }
    }
}

@Composable
fun MiniPlayerHold(s: AppState) {
    val haptic = LocalHapticFeedback.current
    Box(
        Modifier.holdDetector {
            if (s.current != null) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                HoldCard.open = true
            }
        }
    ) { MiniPlayer(s) }
}

@Composable
fun HoldCardHost(s: AppState) {
    val p = remember { Animatable(0f) }
    LaunchedEffect(HoldCard.open) {
        p.animateTo(if (HoldCard.open) 1f else 0f, spring(dampingRatio = 0.82f, stiffness = 300f))
    }
    BackHandler(enabled = HoldCard.open) { HoldCard.open = false }
    val song = s.current
    if (song == null || (p.value <= 0.001f && !HoldCard.open)) return
    val ctx = LocalContext.current
    val cfg = LocalConfiguration.current
    val d = LocalDensity.current.density
    val wPx = cfg.screenWidthDp * d
    val hPx = cfg.screenHeightDp * d
    val cardW = (cfg.screenWidthDp - 56).coerceAtLeast(240)
    val cardH = minOf(cfg.screenHeightDp * 0.74f, 640f).toInt()
    val tx = (wPx - cardW * d) / 2f
    val ty = (hPx - cardH * d) / 2f
    val mr = MiniBounds.rect
    val l0 = mr?.left ?: 14f * d
    val t0 = mr?.top ?: (hPx - 190f * d)
    val w0 = mr?.width ?: (wPx - 28f * d)
    val h0 = mr?.height ?: (72f * d)
    val am = remember { ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxV = remember { am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var vol by remember { mutableStateOf(am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxV) }
    val total = song.seconds.coerceAtLeast(1).toFloat()
    val frac = (s.position / total).coerceIn(0f, 1f)
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = p.value }
                .background(Color.Black.copy(alpha = 0.62f))
                .pointerInput(Unit) { detectTapGestures { HoldCard.open = false } }
        )
        Box(
            Modifier
                .layout { m, c ->
                    val v = p.value
                    val x = l0 + (tx - l0) * v
                    val y = t0 + (ty - t0) * v
                    val w = (w0 + (cardW * d - w0) * v).roundToInt().coerceAtLeast(1)
                    val h = (h0 + (cardH * d - h0) * v).roundToInt().coerceAtLeast(1)
                    val pl = m.measure(Constraints.fixed(w, h))
                    layout(c.maxWidth, c.maxHeight) { pl.place(x.roundToInt(), y.roundToInt()) }
                }
                .graphicsLayer {
                    shape = RoundedCornerShape((34f + 14f * p.value).dp)
                    clip = true
                }
                .background(Color(0xFF17131C))
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(48.dp))
        ) {
            Box(
                Modifier
                    .requiredSize(cardW.dp, cardH.dp)
                    .align(Alignment.Center)
                    .graphicsLayer { alpha = ((p.value - 0.35f) / 0.55f).coerceIn(0f, 1f) }
            ) {
                // soft blurred cover behind everything
                Cover(song, Modifier.fillMaxSize().blur(40.dp), 0.dp, 90.sp, quality = 300)
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.38f)))
                // the big cover on top, melting into the background at the bottom
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height((cardH * 0.60f).dp)
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                Brush.verticalGradient(0f to Color.Black, 0.62f to Color.Black, 1f to Color.Transparent),
                                blendMode = BlendMode.DstIn
                            )
                        }
                ) { Cover(song, Modifier.fillMaxSize(), 0.dp, 90.sp, quality = 800) }
                Box(
                    Modifier.align(Alignment.TopEnd).padding(18.dp).size(34.dp).clip(RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) { AppLogo(34.dp) }
                Column(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        song.title,
                        color = Color.White,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        song.artist,
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 19.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(18.dp))
                    // progress
                    Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.25f))) {
                        Box(
                            Modifier.fillMaxWidth(frac).height(5.dp).clip(RoundedCornerShape(3.dp))
                                .background(Brush.horizontalGradient(listOf(s.accent, Color.White)))
                        )
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(fmt(s.position.toInt()), color = Color.White.copy(alpha = 0.55f), fontSize = 13.sp)
                        Text(fmt(song.seconds), color = Color.White.copy(alpha = 0.55f), fontSize = 13.sp)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.bounceClick { s.prev() }.size(64.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = null, tint = Color.White, modifier = Modifier.size(40.dp))
                        }
                        Box(
                            Modifier.bounceClick { s.toggle() }.size(76.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (s.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                        Box(Modifier.bounceClick { s.next() }.size(64.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = null, tint = Color.White, modifier = Modifier.size(40.dp))
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.VolumeDown, contentDescription = null, tint = Color.White.copy(alpha = 0.65f), modifier = Modifier.size(22.dp))
                        Slider(
                            value = vol,
                            onValueChange = {
                                vol = it
                                am.setStreamVolume(AudioManager.STREAM_MUSIC, (it * maxV).roundToInt(), 0)
                            },
                            modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = Color.White,
                                inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                            )
                        )
                        Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = Color.White.copy(alpha = 0.65f), modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.14f))
                            .clickable {
                                try {
                                    ctx.startActivity(Intent(android.provider.Settings.Panel.ACTION_VOLUME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                } catch (e: Exception) {
                                }
                            }
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Cast, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("Media output", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}
