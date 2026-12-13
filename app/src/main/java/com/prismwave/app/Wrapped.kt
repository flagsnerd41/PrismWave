package com.prismwave.app

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.cos

/** PrismWave Wrapped: the pop-up on Home and the story screens. */
object WrappedUi {
    var open by mutableStateOf(false)
    var dismissed by mutableStateOf(false)
    private var loaded = false

    fun init(ctx: Context) {
        if (loaded) return
        loaded = true
        dismissed = ctx.getSharedPreferences("prismwave", Context.MODE_PRIVATE).getBoolean("wrappedPopup26", false)
    }

    fun dismiss(ctx: Context) {
        dismissed = true
        ctx.getSharedPreferences("prismwave", Context.MODE_PRIVATE).edit().putBoolean("wrappedPopup26", true).apply()
    }
}

// ------------------------------------------------------------ expressive morphing shapes (like the Material 3 Expressive loading indicator)

private val SHAPE_N = intArrayOf(3, 5, 6, 8, 9)
private val SHAPES = listOf(
    floatArrayOf(0.20f, 0f, 0f, 0f, 0f),     // soft triangle
    floatArrayOf(0f, 0.11f, 0f, 0f, 0f),     // pentagon
    floatArrayOf(0f, 0f, 0.15f, 0f, 0f),     // flower
    floatArrayOf(0f, 0f, 0f, 0.085f, 0f),    // burst
    floatArrayOf(0f, 0f, 0f, 0f, 0.075f),    // cookie
    floatArrayOf(0f, 0f, 0f, 0f, 0f)         // circle
)

private fun backEase(x: Float): Float {
    val c1 = 1.5f
    val k = x - 1f
    return 1f + (c1 + 1f) * k * k * k + c1 * k * k
}

/** A rounded shape that keeps morphing into the next one with a little spring, and slowly turns. */
@Composable
fun ExpressiveShape(size: Dp, color: Color, modifier: Modifier = Modifier, phase: Float = 0f, alpha: Float = 1f) {
    val still = Opts.lite || LocalReduceMotion.current
    val n = SHAPES.size
    val tr = rememberInfiniteTransition(label = "xshape")
    val ph = tr.animateFloat(
        0f, n.toFloat(), infiniteRepeatable(tween(n * 1500, easing = LinearEasing)), label = "xph"
    )
    Canvas(modifier.size(size)) {
        val raw = (if (still) 1.4f else ph.value) + phase
        val p = ((raw % n) + n) % n
        val idx = p.toInt()
        val frac = p - idx
        val f = backEase(((frac - 0.12f) / 0.6f).coerceIn(0f, 1f))
        val a = SHAPES[idx % n]
        val b = SHAPES[(idx + 1) % n]
        val rot = p / n * 6.2831855f * 2f
        val r0 = this.size.minDimension / 2f * 0.84f
        val c = center
        val path = Path()
        val steps = 140
        for (i in 0..steps) {
            val th = i.toFloat() / steps * 6.2831855f
            var k = 1f
            for (j in SHAPE_N.indices) {
                val amp = a[j] + (b[j] - a[j]) * f
                k += amp * cos(SHAPE_N[j] * (th - rot))
            }
            val r = r0 * k
            val x = c.x + r * cos(th)
            val y = c.y + r * kotlin.math.sin(th)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, color, alpha = alpha)
    }
}

// ------------------------------------------------------------ data

private class WData(
    val minutes: Int,
    val plays: Int,
    val songs: List<Pair<Song, Int>>,
    val artists: List<Pair<String, Int>>,
    val uniqueArtists: Int,
    val busyLabel: String?
)

fun wrappedHasData(s: AppState): Boolean = s.listenSeconds >= 60 || s.statCounts(0).isNotEmpty()

private fun buildWrapped(s: AppState): WData {
    var counts = s.statCounts(365)
    var secs = s.statSeconds(365)
    if (counts.isEmpty()) {
        counts = s.statCounts(0)
        secs = s.statSeconds(0)
    } else if (secs == 0) secs = s.statSeconds(0)
    val songs = counts.entries.sortedByDescending { it.value }
        .mapNotNull { e -> s.songOf(e.key)?.let { it to e.value } }.take(5)
    val artistsAll = counts.entries.mapNotNull { e -> s.songOf(e.key)?.let { it.artist to e.value } }
        .groupBy({ it.first }, { it.second }).map { it.key to it.value.sum() }
        .sortedByDescending { it.second }
    val months = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    val busy = s.dayLog.entries.maxByOrNull { it.value }?.key?.let { k ->
        try {
            months[k.substring(4, 6).toInt() - 1] + " " + k.substring(6, 8).toInt()
        } catch (e: Exception) {
            null
        }
    }
    return WData(secs / 60, counts.values.sum(), songs, artistsAll.take(5), artistsAll.size, busy)
}

// ------------------------------------------------------------ the pop-up above Home

@Composable
fun WrappedPopup(s: AppState) {
    val ctx = LocalContext.current
    WrappedUi.init(ctx)
    val has = remember(s.listenSeconds, s.history.size) { wrappedHasData(s) }
    var armed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(1500)
        armed = true
    }
    val show = armed && has && !WrappedUi.dismissed && !WrappedUi.open &&
        s.screen == Screen.Home && !s.showPlayer && s.openPlaylist == null
    val cs = rememberM3(s)
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 86.dp
    Box(Modifier.fillMaxWidth().padding(top = top, start = 16.dp, end = 16.dp)) {
        AnimatedVisibility(
            visible = show,
            enter = slideInVertically(spring<IntOffset>(dampingRatio = 0.68f, stiffness = 360f)) { -it } +
                fadeIn(tween(250)) + scaleIn(spring(dampingRatio = 0.7f, stiffness = 380f), initialScale = 0.8f),
            exit = slideOutVertically(tween(260)) { -it } + fadeOut(tween(200)) + scaleOut(tween(240), targetScale = 0.9f)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(30.dp))
                    .background(cs.primaryContainer)
                    .softClick {
                        WrappedUi.dismiss(ctx)
                        WrappedUi.open = true
                    }
                    .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(60.dp), contentAlignment = Alignment.Center) {
                    ExpressiveShape(60.dp, cs.primary)
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "See your PrismWave wrapped!",
                        color = cs.onPrimaryContainer, fontSize = 17.sp, fontWeight = FontWeight.Bold,
                        fontFamily = PrismFont, maxLines = 2, overflow = TextOverflow.Ellipsis
                    )
                    Text("Your year in music is ready", color = cs.onPrimaryContainer.copy(alpha = 0.75f), fontSize = 13.sp)
                }
                Box(
                    Modifier.size(44.dp).clip(CircleShape).clickable { WrappedUi.dismiss(ctx) },
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = cs.onPrimaryContainer, modifier = Modifier.size(22.dp)) }
            }
        }
    }
}

// ------------------------------------------------------------ the story screens

@Composable
fun WrappedHost(s: AppState) {
    AnimatedVisibility(
        visible = WrappedUi.open,
        enter = fadeIn(tween(320)) + scaleIn(spring(dampingRatio = 0.8f, stiffness = 300f), initialScale = 0.9f),
        exit = fadeOut(tween(260)) + scaleOut(tween(260), targetScale = 0.94f),
        modifier = Modifier.fillMaxSize()
    ) { WrappedScreen(s) }
}

private fun pal(cs: ColorScheme, i: Int): Pair<Color, Color> = when (i % 4) {
    0 -> cs.primaryContainer to cs.onPrimaryContainer
    1 -> cs.tertiaryContainer to cs.onTertiaryContainer
    2 -> cs.secondaryContainer to cs.onSecondaryContainer
    else -> cs.primary to cs.onPrimary
}

@Composable
private fun Modifier.wPop(delayMs: Int = 0): Modifier {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(delayMs.toLong())
        a.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 280f))
    }
    return this.graphicsLayer {
        alpha = a.value.coerceIn(0f, 1f)
        val sc = 0.7f + 0.3f * a.value
        scaleX = sc
        scaleY = sc
        translationY = (1f - a.value) * 60f
    }
}

@Composable
private fun CountText(target: Int, fg: Color, size: Int) {
    val a = remember { Animatable(0f) }
    LaunchedEffect(target) {
        delay(300)
        a.animateTo(target.toFloat(), tween(1800, easing = FastOutSlowInEasing))
    }
    Text(a.value.toInt().toString(), color = fg, fontSize = size.sp, fontFamily = PrismFont, fontWeight = FontWeight.Bold)
}

private const val PAGES = 7
private const val PAGE_MS = 6500

@Composable
private fun WrappedScreen(s: AppState) {
    val ctx = LocalContext.current
    val cs = rememberM3(s)
    val data = remember { buildWrapped(s) }
    var page by remember { mutableStateOf(0) }
    var dir by remember { mutableStateOf(1) }
    val prog = remember { Animatable(0f) }
    LaunchedEffect(Unit) { WrappedUi.dismiss(ctx) }
    BackHandler { WrappedUi.open = false }
    fun go(n: Int) {
        if (n < 0) return
        if (n >= PAGES) {
            WrappedUi.open = false
            return
        }
        dir = if (n > page) 1 else -1
        page = n
    }
    LaunchedEffect(page) {
        prog.snapTo(0f)
        prog.animateTo(1f, tween(PAGE_MS, easing = LinearEasing))
        if (page < PAGES - 1) {
            dir = 1
            page += 1
        }
    }
    val (bgT, fgT) = pal(cs, page)
    val bg by animateColorAsState(bgT, tween(700), label = "wbg")
    val fg by animateColorAsState(fgT, tween(700), label = "wfg")
    Box(
        Modifier
            .fillMaxSize()
            .background(bg)
            .pointerInput(page) {
                detectTapGestures { o -> if (o.x < size.width * 0.33f) go(page - 1) else go(page + 1) }
            }
    ) {
        ExpressiveShape(460.dp, fg, Modifier.align(Alignment.TopEnd).offset(x = 150.dp, y = (-110).dp), phase = 1.5f, alpha = 0.10f)
        ExpressiveShape(380.dp, fg, Modifier.align(Alignment.BottomStart).offset(x = (-130).dp, y = 120.dp), phase = 3.5f, alpha = 0.09f)
        AnimatedContent(
            targetState = page,
            modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(top = 56.dp),
            transitionSpec = {
                if (dir > 0) {
                    (slideInHorizontally(spring<IntOffset>(dampingRatio = 0.85f, stiffness = 300f)) { it / 2 } +
                        fadeIn(tween(320)) + scaleIn(tween(420), initialScale = 0.9f)) togetherWith
                        (slideOutHorizontally(tween(300)) { -it / 3 } + fadeOut(tween(220)))
                } else {
                    (slideInHorizontally(spring<IntOffset>(dampingRatio = 0.85f, stiffness = 300f)) { -it / 2 } +
                        fadeIn(tween(320))) togetherWith
                        (slideOutHorizontally(tween(300)) { it / 3 } + fadeOut(tween(220)))
                }
            },
            label = "wpage"
        ) { p ->
            when (p) {
                0 -> WIntro(fg)
                1 -> WMinutes(data, fg)
                2 -> WTopSong(data, fg)
                3 -> WArtists(data, fg)
                4 -> WSongs(data, fg)
                5 -> WNumbers(data, fg)
                else -> WOutro(data, fg) { WrappedUi.open = false }
            }
        }
        // story progress bars
        Row(
            Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(start = 14.dp, end = 14.dp, top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            for (i in 0 until PAGES) {
                Box(Modifier.weight(1f).height(4.dp).clip(CircleShape).background(fg.copy(alpha = 0.25f))) {
                    Box(
                        Modifier.fillMaxSize().graphicsLayer {
                            scaleX = if (i < page) 1f else if (i == page) prog.value else 0f
                            transformOrigin = TransformOrigin(0f, 0.5f)
                        }.background(fg)
                    )
                }
            }
        }
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 22.dp, end = 14.dp)
                .size(42.dp)
                .clip(CircleShape)
                .background(fg.copy(alpha = 0.14f))
                .clickable { WrappedUi.open = false },
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Rounded.Close, contentDescription = "Close", tint = fg, modifier = Modifier.size(22.dp)) }
    }
}

@Composable
private fun WIntro(fg: Color) {
    val year = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
    Column(
        Modifier.fillMaxSize().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(Modifier.wPop(0)) { ExpressiveShape(240.dp, fg) }
        Spacer(Modifier.height(34.dp))
        Text("Your", color = fg.copy(alpha = 0.8f), fontSize = 26.sp, modifier = Modifier.wPop(200))
        Text(
            "PrismWave\nWrapped", color = fg, fontSize = 52.sp, lineHeight = 56.sp, textAlign = TextAlign.Center,
            fontFamily = PrismFont, fontWeight = FontWeight.Bold, modifier = Modifier.wPop(320)
        )
        Spacer(Modifier.height(10.dp))
        Text(year.toString(), color = fg.copy(alpha = 0.8f), fontSize = 24.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.wPop(480))
    }
}

@Composable
private fun WMinutes(d: WData, fg: Color) {
    val hours = d.minutes / 60
    Column(
        Modifier.fillMaxSize().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("You listened for", color = fg.copy(alpha = 0.85f), fontSize = 24.sp, modifier = Modifier.wPop(0))
        Spacer(Modifier.height(8.dp))
        CountText(d.minutes, fg, 96)
        Text("minutes", color = fg, fontSize = 36.sp, fontFamily = PrismFont, fontWeight = FontWeight.Bold, modifier = Modifier.wPop(500))
        Spacer(Modifier.height(26.dp))
        Text(
            if (hours >= 24) "That's about ${hours / 24} days of music" else if (hours >= 1) "That's about $hours hours of music" else "Just getting started",
            color = fg.copy(alpha = 0.85f), fontSize = 20.sp, textAlign = TextAlign.Center, modifier = Modifier.wPop(800)
        )
    }
}

@Composable
private fun WTopSong(d: WData, fg: Color) {
    val top = d.songs.firstOrNull()
    Column(
        Modifier.fillMaxSize().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Your number one song", color = fg.copy(alpha = 0.85f), fontSize = 22.sp, modifier = Modifier.wPop(0))
        Spacer(Modifier.height(22.dp))
        if (top != null) {
            Box(Modifier.wPop(250)) { Cover(top.first, Modifier.size(250.dp), 44.dp, 60.sp, quality = 800) }
            Spacer(Modifier.height(24.dp))
            Text(
                top.first.title, color = fg, fontSize = 28.sp, fontFamily = PrismFont, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.wPop(500)
            )
            Text(top.first.artist, color = fg.copy(alpha = 0.8f), fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.wPop(600))
            Spacer(Modifier.height(14.dp))
            Text("played ${top.second} times", color = fg, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.wPop(750))
        } else {
            Text("Play some songs and come back!", color = fg, fontSize = 22.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun WArtists(d: WData, fg: Color) {
    val max = (d.artists.firstOrNull()?.second ?: 1).coerceAtLeast(1)
    Column(Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 20.dp), verticalArrangement = Arrangement.Center) {
        Text("Your top artists", color = fg, fontSize = 34.sp, fontFamily = PrismFont, fontWeight = FontWeight.Bold, modifier = Modifier.wPop(0))
        Spacer(Modifier.height(24.dp))
        d.artists.forEachIndexed { i, (name, plays) ->
            val a = remember { Animatable(0f) }
            LaunchedEffect(Unit) {
                delay(250L + i * 140L)
                a.animateTo(plays.toFloat() / max, spring(dampingRatio = 0.75f, stiffness = 120f))
            }
            Column(Modifier.padding(vertical = 8.dp).wPop(150 + i * 120)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${i + 1}  $name", color = fg, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text("$plays plays", color = fg.copy(alpha = 0.75f), fontSize = 14.sp)
                }
                Spacer(Modifier.height(6.dp))
                Box(Modifier.fillMaxWidth().height(14.dp).clip(CircleShape).background(fg.copy(alpha = 0.18f))) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(a.value.coerceIn(0.02f, 1f)).clip(CircleShape).background(fg))
                }
            }
        }
        if (d.artists.isEmpty()) Text("No artists yet", color = fg.copy(alpha = 0.8f), fontSize = 20.sp)
    }
}

@Composable
private fun WSongs(d: WData, fg: Color) {
    Column(Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 20.dp), verticalArrangement = Arrangement.Center) {
        Text("Your top songs", color = fg, fontSize = 34.sp, fontFamily = PrismFont, fontWeight = FontWeight.Bold, modifier = Modifier.wPop(0))
        Spacer(Modifier.height(20.dp))
        d.songs.forEachIndexed { i, (song, plays) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 7.dp).wPop(150 + i * 130), verticalAlignment = Alignment.CenterVertically) {
                Text("${i + 1}", color = fg, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(30.dp))
                Cover(song, Modifier.size(54.dp), 16.dp, 18.sp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(song.title, color = fg, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(song.artist, color = fg.copy(alpha = 0.75f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text("$plays", color = fg, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
        if (d.songs.isEmpty()) Text("No songs yet", color = fg.copy(alpha = 0.8f), fontSize = 20.sp)
    }
}

@Composable
private fun WTile(value: String, label: String, fg: Color, delayMs: Int, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(32.dp))
            .background(fg.copy(alpha = 0.12f))
            .padding(horizontal = 22.dp, vertical = 18.dp)
            .wPop(delayMs)
    ) {
        Text(value, color = fg, fontSize = 38.sp, fontFamily = PrismFont, fontWeight = FontWeight.Bold)
        Text(label, color = fg.copy(alpha = 0.8f), fontSize = 16.sp)
    }
}

@Composable
private fun WNumbers(d: WData, fg: Color) {
    Column(
        Modifier.fillMaxSize().padding(28.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("By the numbers", color = fg, fontSize = 34.sp, fontFamily = PrismFont, fontWeight = FontWeight.Bold, modifier = Modifier.wPop(0))
        Spacer(Modifier.height(22.dp))
        WTile(d.plays.toString(), "songs played", fg, 150, Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        WTile(d.uniqueArtists.toString(), "different artists", fg, 300, Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        WTile(d.busyLabel ?: "-", "your busiest listening day", fg, 450, Modifier.fillMaxWidth())
    }
}

@Composable
private fun WOutro(d: WData, fg: Color, onClose: () -> Unit) {
    val share = if (d.plays > 0 && d.artists.isNotEmpty()) d.artists[0].second * 100 / d.plays else 0
    val persona = when {
        d.minutes >= 3000 -> "Marathon Listener"
        share >= 40 -> "Loyal Fan"
        d.uniqueArtists >= 25 -> "Genre Explorer"
        else -> "Wave Rider"
    }
    Column(
        Modifier.fillMaxSize().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(Modifier.wPop(0)) { ExpressiveShape(190.dp, fg, phase = 2f) }
        Spacer(Modifier.height(26.dp))
        Text("You are a", color = fg.copy(alpha = 0.85f), fontSize = 22.sp, modifier = Modifier.wPop(250))
        Text(
            persona, color = fg, fontSize = 44.sp, lineHeight = 48.sp, textAlign = TextAlign.Center,
            fontFamily = PrismFont, fontWeight = FontWeight.Bold, modifier = Modifier.wPop(400)
        )
        Spacer(Modifier.height(34.dp))
        Box(
            Modifier
                .wPop(700)
                .clip(CircleShape)
                .background(fg)
                .clickable { onClose() }
                .padding(horizontal = 34.dp, vertical = 14.dp)
        ) { Text("Back to PrismWave", color = Color.Black.copy(alpha = 0.85f), fontSize = 17.sp, fontWeight = FontWeight.Bold) }
    }
}
