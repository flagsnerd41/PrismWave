package com.prismwave.app

import android.content.Context
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

// Which menu bar the app uses: 0 = Classic (the old pill with the round Search button),
// 1 = Pill (the one tab bar with a typing box), 2 = Apple Music (Home, Library, Settings + round Search).
object NavPrefs {
    var style by mutableStateOf(0)
    private var loaded = false

    fun init(ctx: Context) {
        if (loaded) return
        loaded = true
        val p = ctx.getSharedPreferences("prismwave", 0)
        // Apple Music bar becomes the choice once, you can still change it in Settings
        if (!p.getBoolean("navAppleSet", false)) p.edit().putInt("navStyle", 2).putBoolean("navAppleSet", true).apply()
        style = p.getInt("navStyle", 2)
    }

    fun set(ctx: Context, v: Int) {
        style = v
        ctx.getSharedPreferences("prismwave", 0).edit().putInt("navStyle", v).apply()
    }

    // the space between the mini player and the menu bar: tighter on the Apple Music one so the two read as one dock
    fun gap(): Dp = if (style == 2) 4.dp else 8.dp
}

@Composable
fun DockNav(s: AppState) {
    if (Dec9Prefs.m3()) {
        LiteNavBar(s)
        return
    }
    when (NavPrefs.style) {
        1 -> NavBar2(s)
        2 -> AppleNavBar(s)
        else -> NavBar(s)
    }
}

// The typing box grows out of the round Search button (bottom right) up to the space above the mini player.
@Composable
fun DockSearchSlot(s: AppState) {
    val on = s.screen == Screen.Search
    val t by animateFloatAsState(
        if (on) 1f else 0f,
        if (s.reduceMotion) tween(150) else spring(dampingRatio = 0.84f, stiffness = 230f),
        label = "searchPill"
    )
    if (!on && t < 0.01f) return
    val kb = LocalSoftwareKeyboardController.current
    BoxWithConstraints(Modifier.fillMaxWidth().height(64.dp), contentAlignment = Alignment.CenterEnd) {
        val tt = t.coerceIn(0f, 1.04f)
        // starts as the round Search button (bottom right) and grows to the left into a long pill
        val pillW = 64.dp + (maxWidth - 64.dp) * tt
        val inner = ((t - 0.45f) / 0.45f).coerceIn(0f, 1f)
        LiquidGlass(
            s.glassAlpha(),
            Modifier.width(pillW.coerceAtLeast(64.dp)).height(64.dp).graphicsLayer { alpha = (t * 6f).coerceIn(0f, 1f) },
            32.dp
        ) {
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = inner }) {
                if (inner > 0.01f) DockSearchContent(s, kb)
            }
            if (inner < 0.99f) {
                Box(Modifier.fillMaxSize().graphicsLayer { alpha = 1f - inner }, contentAlignment = Alignment.CenterEnd) {
                    Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                        PrismNavIcon(3, true, s.accent, 28.dp)
                    }
                }
            }
        }
    }
}

private fun goTo(s: AppState, screen: Screen) {
    MoodNav.cat = null
    MoodNav.playlist = null
    s.screen = screen
    s.libraryOpen = null
    s.openPlaylist = null
}

// the content of the long Search pill: back arrow, typing box, clear
@Composable
private fun DockSearchContent(s: AppState, kb: androidx.compose.ui.platform.SoftwareKeyboardController?) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(280)
        try {
            focus.requestFocus()
        } catch (e: Exception) {
        }
        kb?.show()
    }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { kb?.hide() } }
    Row(Modifier.fillMaxSize().padding(start = 6.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(52.dp).clip(RoundedCornerShape(26.dp)).softClick {
                kb?.hide()
                goTo(s, Screen.Home)
            },
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White, modifier = Modifier.size(24.dp)) }
        Spacer(Modifier.width(4.dp))
        Icon(Icons.Rounded.Search, contentDescription = null, tint = s.accent, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        BasicTextField(
            value = s.searchQuery,
            onValueChange = { s.searchQuery = it },
            singleLine = true,
            textStyle = TextStyle(color = Color.White, fontSize = 17.sp),
            cursorBrush = SolidColor(s.accent),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { kb?.hide() }),
            modifier = Modifier.weight(1f).focusRequester(focus),
            decorationBox = { innerField ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (s.searchQuery.isEmpty()) Text("Search songs, artists...", color = TextDim, fontSize = 17.sp, maxLines = 1)
                    innerField()
                }
            }
        )
        if (s.searchQuery.isNotEmpty()) {
            Icon(
                Icons.Rounded.Close, contentDescription = "Clear", tint = Color.White.copy(alpha = 0.8f),
                modifier = Modifier.size(28.dp).clip(RoundedCornerShape(14.dp)).clickable { s.searchQuery = "" }.padding(4.dp)
            )
        }
    }
}

private class AppleTab(val screen: Screen, val filled: ImageVector, val outlined: ImageVector, val label: String)

// Apple Music look: one glass pill with three tabs (icon over name), the chosen one in a light capsule, and a round Search button next to it
@Composable
fun AppleNavBar(s: AppState) {
    val tabs = listOf(
        AppleTab(Screen.Home, Icons.Rounded.Home, Icons.Outlined.Home, "Home"),
        AppleTab(Screen.Library, Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic, "Library"),
        AppleTab(Screen.Settings, Icons.Rounded.Settings, Icons.Outlined.Settings, "Settings")
    )
    val searchSel = s.screen == Screen.Search
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LiquidGlass(s.glassAlpha(), Modifier.weight(1f).height(68.dp), 34.dp, dim = Dec9Prefs.navDim) {
            BoxWithConstraints(Modifier.fillMaxSize().padding(5.dp)) {
                val gap = 4.dp
                val tabW = (maxWidth - gap * (tabs.size - 1)) / tabs.size
                val idx = tabs.indexOfFirst { it.screen == s.screen }
                var lastIdx by remember { mutableStateOf(0) }
                val shownIdx = if (idx >= 0) idx else lastIdx
                androidx.compose.runtime.SideEffect { lastIdx = shownIdx }
                // the capsule slides to the chosen tab with a soft bounce, and stretches a little while it travels
                val pillX by animateDpAsState(
                    (tabW + gap) * shownIdx,
                    if (s.reduceMotion) tween(120) else spring(dampingRatio = 0.72f, stiffness = 420f),
                    label = "appillx"
                )
                val pillA by animateFloatAsState(if (idx >= 0) 1f else 0f, tween(240), label = "appilla")
                val stretch = remember { androidx.compose.animation.core.Animatable(0f) }
                LaunchedEffect(shownIdx) {
                    if (!s.reduceMotion) {
                        stretch.snapTo(1f)
                        stretch.animateTo(0f, tween(480, easing = FastOutSlowInEasing))
                    }
                }
                Box(
                    Modifier
                        .width(tabW)
                        .fillMaxHeight()
                        .graphicsLayer {
                            translationX = pillX.toPx()
                            scaleX = 1f + 0.16f * stretch.value
                            alpha = pillA
                        }
                        .clip(RoundedCornerShape(29.dp))
                        .background(Color.White.copy(alpha = 0.20f))
                )
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    tabs.forEach { t ->
                        val sel = s.screen == t.screen
                        val fg by animateColorAsState(if (sel) s.accent else Color.White.copy(alpha = 0.96f), tween(260), label = "apfg")
                        Column(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(29.dp))
                                .softClick { goTo(s, t.screen) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            PrismNavIcon(tabs.indexOf(t), sel, fg)
                            Text(t.label, color = fg, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
        LiquidGlass(s.glassAlpha(), Modifier.size(68.dp), 34.dp, dim = Dec9Prefs.navDim) {
            val sbg by animateColorAsState(if (searchSel) s.accent.copy(alpha = 0.24f) else Color.Transparent, tween(250), label = "apsbg")
            Box(
                Modifier.fillMaxSize().background(sbg).softClick { goTo(s, Screen.Search) },
                contentAlignment = Alignment.Center
            ) {
                PrismNavIcon(3, searchSel, if (searchSel) s.accent else Color.White, 28.dp)
            }
        }
    }
}

// a small line under the artist: what the stream really is (codec and bitrate)
@Composable
fun StreamLine(song: Song, color: Color) {
    val t = StreamMeta.byUrl[song.url] ?: return
    Text(t, color = color, fontSize = 11.sp, maxLines = 1, fontWeight = FontWeight.Medium)
}
