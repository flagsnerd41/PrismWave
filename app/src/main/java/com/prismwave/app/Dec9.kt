package com.prismwave.app

import android.os.Build
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.blur
import android.content.Context
import android.content.SharedPreferences
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Saved choices added on Dec 9.
// menuStyle: 0 = Liquid glass, 1 = Blur, 2 = Material You (player menu)
// liteM3: in Lite mode the whole app uses Material 3 Expressive
// lyricsBg: 0 = Glow (as before), 1 = Light blur, 2 = Album cover
// navDim: how dark the menu bar glass is (0 = as before)
object Dec9Prefs {
    private var sp: SharedPreferences? = null
    var menuStyle by mutableStateOf(0)
    var liteM3 by mutableStateOf(true)
    var lyricsBg by mutableStateOf(0)
    var navDim by mutableStateOf(0.42f)

    fun init(ctx: Context) {
        if (sp != null) return
        val p = ctx.applicationContext.getSharedPreferences("prismwave_dec9", Context.MODE_PRIVATE)
        sp = p
        menuStyle = p.getInt("menuStyle", 0).coerceIn(0, 2)
        liteM3 = p.getBoolean("liteM3", true)
        lyricsBg = p.getInt("lyricsBg", 0).coerceIn(0, 2)
        navDim = p.getFloat("navDim", 0.42f).coerceIn(0f, 0.8f)
    }

    fun save() {
        sp?.edit()
            ?.putInt("menuStyle", menuStyle)
            ?.putBoolean("liteM3", liteM3)
            ?.putInt("lyricsBg", lyricsBg)
            ?.putFloat("navDim", navDim)
            ?.apply()
    }

    /** true when the Material 3 Expressive look is in use (Lite mode + its switch) */
    fun m3(): Boolean = Opts.lite && liteM3
}

/** The Material 3 colors for the current song (or the app color scheme when Material You is on). */
@Composable
fun rememberM3(s: AppState): ColorScheme {
    val song = s.current
    val art = if (song != null) rememberArtColor(song) else s.accent
    return ThemeState.scheme ?: remember(art) { ThemeState.make(art, 2) }
}

@Composable
fun rememberM3(art: Color): ColorScheme = ThemeState.scheme ?: remember(art) { ThemeState.make(art, 2) }

// ------------------------------------------------------------ Lite mode: Material 3 Expressive menu bar

private class LiteTab(val screen: Screen, val on: ImageVector, val off: ImageVector, val label: String)

private fun liteGo(s: AppState, screen: Screen) {
    MoodNav.cat = null
    MoodNav.playlist = null
    s.screen = screen
    s.libraryOpen = null
    s.openPlaylist = null
}

@Composable
fun LiteNavBar(s: AppState) {
    val cs = rememberM3(s)
    val tabs = listOf(
        LiteTab(Screen.Home, Icons.Rounded.Home, Icons.Outlined.Home, "Home"),
        LiteTab(Screen.Search, Icons.Rounded.Search, Icons.Outlined.Search, "Search"),
        LiteTab(Screen.Library, Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic, "Library"),
        LiteTab(Screen.Settings, Icons.Rounded.Settings, Icons.Outlined.Settings, "Settings")
    )
    Row(
        Modifier
            .fillMaxWidth()
            .height(76.dp)
            .clip(RoundedCornerShape(30.dp))
            .background(cs.surfaceContainer)
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        tabs.forEach { t ->
            val sel = s.screen == t.screen
            // the indicator pill grows from the icon with a soft spring (Material 3 Expressive)
            val pillW by animateDpAsState(if (sel) 64.dp else 32.dp, spring(dampingRatio = 0.7f, stiffness = 500f), label = "litePillW")
            val pillC by animateColorAsState(if (sel) cs.secondaryContainer else Color.Transparent, tween(200), label = "litePillC")
            val fg by animateColorAsState(if (sel) cs.onSecondaryContainer else cs.onSurfaceVariant, tween(200), label = "liteFg")
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .softClick { liteGo(s, t.screen) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    Modifier.width(pillW).height(32.dp).clip(RoundedCornerShape(16.dp)).background(pillC),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(if (sel) t.on else t.off, contentDescription = t.label, tint = fg, modifier = Modifier.size(24.dp))
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    t.label, color = if (sel) cs.onSurface else cs.onSurfaceVariant, fontSize = 12.sp,
                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, maxLines = 1
                )
            }
        }
    }
}

// ------------------------------------------------------------ Lite mode: Material 3 Expressive mini player

@Composable
fun LiteMiniBody(s: AppState, song: Song, bounce: Float) {
    val cs = rememberM3(s)
    // the play button is a rounded square when paused and a circle while playing (it morphs)
    val corner by animateDpAsState(if (s.playing) 26.dp else 16.dp, spring(dampingRatio = 0.65f, stiffness = 420f), label = "litePlayCorner")
    val frac = (s.position / song.seconds.coerceAtLeast(1)).coerceIn(0f, 1f)
    Box(
        Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = bounce
                scaleY = bounce
            }
            .trackMini()
            .clip(RoundedCornerShape(30.dp))
            .background(cs.surfaceContainerHigh)
            .softClick { s.showPlayer = true }
            .pointerInput(Unit) {
                var dx = 0f
                detectHorizontalDragGestures(
                    onDragStart = { dx = 0f },
                    onDragEnd = { if (dx > 120f) s.prev() else if (dx < -120f) s.next() }
                ) { _, d -> dx += d }
            }
            .pointerInput(Unit) {
                var dy = 0f
                detectVerticalDragGestures(
                    onDragStart = { dy = 0f },
                    onDragEnd = { if (dy < -50f) s.showPlayer = true },
                    onDragCancel = { dy = 0f }
                ) { _, d -> dy += d }
            }
    ) {
        Row(
            Modifier.padding(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Cover(
                song,
                Modifier.size(54.dp).onGloballyPositioned { MiniCover.rect = it.boundsInRoot() }
                    .graphicsLayer { alpha = if (FlightState.busy) 0f else 1f },
                16.dp, 20.sp
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    song.title, color = cs.onSurface, fontWeight = FontWeight.Bold, fontSize = 17.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.onGloballyPositioned { MiniTitle.rect = it.boundsInRoot() }
                )
                Text(
                    if (s.status.isNotEmpty()) s.status else song.artist,
                    color = cs.onSurfaceVariant, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                Modifier.bounceClick { s.toggle() }.size(52.dp).clip(RoundedCornerShape(corner)).background(cs.primary),
                contentAlignment = Alignment.Center
            ) {
                if (s.loading) {
                    CircularProgressIndicator(color = cs.onPrimary, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
                } else {
                    Icon(
                        if (s.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null, tint = cs.onPrimary, modifier = Modifier.size(28.dp)
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier.bounceClick { s.next() }.size(46.dp).clip(CircleShape).background(cs.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.FastForward, contentDescription = null, tint = cs.onSecondaryContainer, modifier = Modifier.size(26.dp))
            }
        }
        // thin rounded progress line along the bottom
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .padding(start = 18.dp, end = 18.dp, bottom = 5.dp)
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(cs.surfaceVariant)
        ) {
            Box(Modifier.fillMaxWidth(frac).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(cs.primary))
        }
    }
}

// ------------------------------------------------------------ lyrics backgrounds (settings: Lyrics background)

/**
 * The picture behind the lyrics when the choice is not the glow, and the Material 3 tonal background in Lite mode.
 * Light blur: a tiny copy of the cover stretched over the screen (smooth, no blur work for the phone).
 * Album cover: the cover itself, darkened, so the words stay readable.
 */
@Composable
fun LyricsBgHost(s: AppState, song: Song, art: Color) {
    if (Dec9Prefs.m3()) {
        val cs = rememberM3(art)
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    listOf(
                        lerp(cs.surface, cs.primaryContainer, 0.55f),
                        cs.surface,
                        lerp(cs.surface, cs.secondaryContainer, 0.25f)
                    )
                )
            )
        )
        return
    }
    when (Dec9Prefs.lyricsBg) {
        1 -> Box(Modifier.fillMaxSize()) {
            // a real blurred copy of the cover (smooth, not a stretched tiny picture); old phones get a soft stretched copy
            val realBlur = Build.VERSION.SDK_INT >= 31 && !Opts.lite
            Crossfade(targetState = song, animationSpec = tween(700), label = "lyBgBlur") { sg ->
                Box(Modifier.fillMaxSize().clipToBounds()) {
                    Cover(
                        sg,
                        Modifier.fillMaxSize().graphicsLayer { scaleX = 1.3f; scaleY = 1.3f }.then(if (realBlur) Modifier.blur(64.dp) else Modifier),
                        0.dp, 120.sp, quality = if (realBlur) 320 else 160
                    )
                }
            }
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.42f)))
        }
        else -> Box(Modifier.fillMaxSize()) {
            Crossfade(targetState = song, animationSpec = tween(700), label = "lyBgCover") { sg ->
                Cover(sg, Modifier.fillMaxSize(), 0.dp, 120.sp, quality = 1200)
            }
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.40f), Color.Black.copy(alpha = 0.62f), Color.Black.copy(alpha = 0.80f)))
                )
            )
        }
    }
}
