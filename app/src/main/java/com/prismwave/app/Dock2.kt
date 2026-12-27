package com.prismwave.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Constraints
import kotlin.math.roundToInt
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Home scroll state for the dock: scrolling down folds the dock into a long mini player with a small Search circle above it. */
object DockCollapse {
    var collapsed by mutableStateOf(false)
    var toTop: (() -> Unit)? = null
}

/** Swipe down on the mini player: it slides away, music pauses, it comes back when a song starts. */
object MiniDismiss {
    var hidden by mutableStateOf(false)
    var leaving by mutableStateOf(false)
    var dragging by mutableStateOf(false)
    var dragY by mutableStateOf(0f)
    var lastId: String? = null
}

@Composable
fun DockScrollWatcher(state: LazyListState) {
    val scope = rememberCoroutineScope()
    DisposableEffect(state) {
        DockCollapse.toTop = { scope.launch { state.animateScrollToItem(0) } }
        onDispose {
            DockCollapse.collapsed = false
            DockCollapse.toTop = null
        }
    }
    LaunchedEffect(state) {
        var lastIdx = state.firstVisibleItemIndex
        var lastOff = state.firstVisibleItemScrollOffset
        snapshotFlow { state.firstVisibleItemIndex to state.firstVisibleItemScrollOffset }.collect { (i, o) ->
            val delta = if (i != lastIdx) (i - lastIdx) * 1000 else o - lastOff
            val nearTop = i == 0 && o < 120
            if (nearTop) DockCollapse.collapsed = false
            else if (delta > 8) DockCollapse.collapsed = true
            else if (delta < -8) DockCollapse.collapsed = false
            lastIdx = i
            lastOff = o
        }
    }
}

/** Swipe up opens the player, swipe down dismisses the mini player. */
fun Modifier.miniVertical(s: AppState): Modifier = this.pointerInput(Unit) {
    var dy = 0f
    val need = 70.dp.toPx()
    detectVerticalDragGestures(
        onDragStart = {
            dy = 0f
            MiniDismiss.dragY = 0f
            MiniDismiss.dragging = true
        },
        onDragEnd = {
            MiniDismiss.dragging = false
            if (dy > need) MiniDismiss.leaving = true
            else if (dy < -50f) s.showPlayer = true
            MiniDismiss.dragY = 0f
        },
        onDragCancel = {
            dy = 0f
            MiniDismiss.dragging = false
            MiniDismiss.dragY = 0f
        }
    ) { _, d ->
        dy += d
        MiniDismiss.dragY = dy.coerceAtLeast(0f)
    }
}

/** The mini player follows the finger while it is pulled down, and slides out when it is let go. */
@Composable
fun Modifier.miniDismissFx(): Modifier {
    val leaving = MiniDismiss.leaving
    val dragging = MiniDismiss.dragging
    val target = if (leaving) 520f else if (dragging) MiniDismiss.dragY else 0f
    val y by animateFloatAsState(
        target,
        if (leaving) tween(220, easing = FastOutSlowInEasing) else if (dragging) snap() else spring(dampingRatio = 0.7f, stiffness = 400f),
        label = "miniDy"
    )
    return this.graphicsLayer {
        translationY = y
        val k = 1f - (y / 520f).coerceIn(0f, 1f) * 0.18f
        scaleX = k
        scaleY = k
        alpha = (1f - y / 380f).coerceIn(0f, 1f)
    }
}

@Composable
private fun DockSurface(s: AppState, modifier: Modifier, radius: Dp, content: @Composable BoxScope.() -> Unit) {
    if (Dec9Prefs.m3()) {
        val cs = rememberM3(s)
        Box(modifier.clip(RoundedCornerShape(radius)).background(cs.surfaceContainerHigh), content = content)
    } else {
        LiquidGlass(s.glassAlpha(), modifier, radius, dim = Dec9Prefs.navDim, content = content)
    }
}

@Composable
private fun rememberPop(delayMs: Int): Float {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(delayMs.toLong())
        a.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 330f))
    }
    return a.value
}

/** The whole bottom dock: normal, folded (Home scrolled down), or search only (Search screen). */
@Composable
fun DockSwitcher(s: AppState) {
    val id = s.current?.id
    LaunchedEffect(id) {
        if (MiniDismiss.lastId != id) {
            MiniDismiss.lastId = id
            MiniDismiss.hidden = false
            MiniDismiss.leaving = false
        }
    }
    LaunchedEffect(s.playing) {
        if (s.playing) {
            MiniDismiss.hidden = false
            MiniDismiss.leaving = false
        }
    }
    LaunchedEffect(MiniDismiss.leaving) {
        if (MiniDismiss.leaving) {
            delay(230)
            if (s.playing) s.toggle()
            MiniDismiss.hidden = true
        }
    }
    val onSearch = s.screen == Screen.Search
    val miniOn = s.current != null && !MiniDismiss.hidden
    val folded = DockCollapse.collapsed && s.screen == Screen.Home && miniOn && s.openPlaylist == null
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
        MorphDock(
            s,
            folded = folded,
            showMini = miniOn && !onSearch,
            showNav = !(s.screen == Screen.Settings || s.openPlaylist != null || onSearch)
        )
        DockSearchSlot(s)
    }
}

/**
 * One layout drives the fold: the mini player slot shrinks from full width to the middle pill while it
 * moves between the round buttons, the nav fades into the round Home and Search buttons that grow in.
 */
@Composable
private fun MorphDock(s: AppState, folded: Boolean, showMini: Boolean, showNav: Boolean) {
    // the animated values are read in layout and layer blocks only, so frames do not recompose the dock
    val fold = animateFloatAsState(
        if (folded) 1f else 0f,
        if (s.reduceMotion) tween(150) else spring(dampingRatio = 0.78f, stiffness = 220f, visibilityThreshold = 0.001f),
        label = "fold"
    )
    val miniVis = animateFloatAsState(
        if (showMini) 1f else 0f,
        if (s.reduceMotion) tween(150) else spring(dampingRatio = 0.85f, stiffness = 300f, visibilityThreshold = 0.001f),
        label = "miniVis"
    )
    val navVis = animateFloatAsState(if (showNav) 1f else 0f, tween(300, easing = FastOutSlowInEasing), label = "navVis")
    fun cc() = fold.value.coerceIn(0f, 1f)
    fun smooth(a: Float, b: Float, x: Float): Float {
        val k = ((x - a) / (b - a)).coerceIn(0f, 1f)
        return k * k * (3f - 2f * k)
    }
    val fullIn by remember { derivedStateOf { miniVis.value > 0.01f && fold.value < 0.99f } }
    val slimIn by remember { derivedStateOf { miniVis.value > 0.01f && fold.value > 0.01f } }
    val navIn by remember { derivedStateOf { navVis.value > 0.01f && fold.value < 0.98f } }
    val searchIn by remember { derivedStateOf { fold.value > 0.02f } }
    var hMini by remember { mutableStateOf(0) }
    var hNav by remember { mutableStateOf(0) }
    val song = s.current
    val fg = if (Dec9Prefs.m3()) rememberM3(s).onSurface else Color.White
    Layout(
        modifier = Modifier.fillMaxWidth(),
        content = {
            // 0: mini player slot
            Box(
                Modifier.graphicsLayer {
                    val v = miniVis.value
                    alpha = v.coerceIn(0f, 1f)
                    scaleX = 0.9f + 0.1f * v
                    scaleY = 0.9f + 0.1f * v
                    translationY = (1f - v) * 40.dp.toPx()
                },
                contentAlignment = Alignment.Center) {
                if (fullIn) {
                    Box(
                        Modifier
                            .wrapContentHeight(Alignment.CenterVertically, unbounded = true)
                            .onSizeChanged { if (cc() < 0.02f && miniVis.value > 0.99f && it.height > hMini) hMini = it.height else if (hMini == 0) hMini = it.height }
                            .graphicsLayer { alpha = 1f - smooth(0.05f, 0.65f, cc()) }
                    ) { Box(Modifier.miniDismissFx()) { MiniPlayerHold(s) } }
                }
                if (slimIn && song != null) {
                    Box(Modifier.graphicsLayer { alpha = smooth(0.2f, 0.8f, cc()) }) {
                        Box(Modifier.miniDismissFx()) { SlimMini(s, song, fg) }
                    }
                }
            }
            // 1: nav
            Box(
                Modifier
                    .onSizeChanged { if (cc() < 0.02f && navVis.value > 0.99f) hNav = it.height }
                    .graphicsLayer {
                        val c = cc()
                        alpha = (1f - smooth(0f, 0.5f, c)) * navVis.value
                        translationY = c * 24.dp.toPx()
                        val k = 1f - 0.08f * c
                        scaleX = k
                        scaleY = k
                        transformOrigin = TransformOrigin(0.5f, 1f)
                    }
            ) { if (navIn) DockNav(s) }
            // 3: small round Search button above the mini player
            Box(
                Modifier.graphicsLayer {
                    val c = fold.value
                    val a = smooth(0.15f, 0.7f, c)
                    alpha = a
                    // the spring overshoot gives the button a small bounce as it lands
                    val k = 0.4f + 0.6f * a + (c - 1f).coerceAtLeast(0f) * 2f
                    scaleX = k
                    scaleY = k
                    translationY = (1f - a) * 40.dp.toPx()
                }
            ) {
                if (searchIn) {
                    DockSurface(s, Modifier.fillMaxSize(), 32.dp) {
                        Box(
                            Modifier.fillMaxSize().softClick {
                                MoodNav.cat = null
                                MoodNav.playlist = null
                                s.screen = Screen.Search
                                s.libraryOpen = null
                                s.openPlaylist = null
                            },
                            contentAlignment = Alignment.Center
                        ) { PrismNavIcon(3, false, fg, 24.dp) }
                    }
                }
            }
        }
    ) { ms, cons ->
        val w = cons.maxWidth
        val cc = cc()
        val mv = miniVis.value.coerceIn(0f, 1f)
        val nv = navVis.value.coerceIn(0f, 1f)
        val bar = 64.dp.roundToPx()
        val small = 50.dp.roundToPx()
        val g8 = 8.dp.roundToPx()
        val gap = NavPrefs.gap().roundToPx()
        val hm = if (hMini > 0) hMini else 80.dp.roundToPx()
        val hn = if (hNav > 0) hNav else 68.dp.roundToPx()
        val slotH = ((hm + (bar - hm) * cc) * mv).roundToInt().coerceAtLeast(0)
        val navH = (hn * nv * (1f - cc)).roundToInt()
        val gapE = (gap * mv * nv * (1f - cc)).roundToInt()
        val top = ((small + g8) * cc).roundToInt()
        val h = top + slotH + gapE + navH
        val mini = ms[0].measure(Constraints.fixed(w, slotH))
        val nav = ms[1].measure(Constraints(minWidth = w, maxWidth = w, minHeight = 0, maxHeight = Constraints.Infinity))
        val search = ms[2].measure(Constraints.fixed(small, small))
        layout(w, h) {
            mini.placeRelative(0, top)
            nav.placeRelative(0, top + slotH + gapE)
            search.placeRelative(w - small, 0)
        }
    }
}

@Composable
private fun SlimMini(s: AppState, song: Song, fg: Color) {
    val dim = fg.copy(alpha = 0.65f)
    DockSurface(
        s,
        Modifier
            .fillMaxWidth()
            .height(64.dp)
            .trackMini()
            .softClick { s.showPlayer = true }
            .pointerInput(Unit) {
                var dx = 0f
                detectHorizontalDragGestures(
                    onDragStart = { dx = 0f },
                    onDragEnd = { if (dx > 120f) s.prev() else if (dx < -120f) s.next() }
                ) { _, d -> dx += d }
            }
            .miniVertical(s),
        32.dp
    ) {
        CoverAura(s, song, Modifier.fillMaxSize().clip(RoundedCornerShape(32.dp)), mini = true)
        Row(
            Modifier.fillMaxSize().padding(start = 9.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Cover(
                song,
                Modifier
                    .size(46.dp)
                    .onGloballyPositioned { MiniCover.rect = it.boundsInRoot(); MiniCover.radius = 23f }
                    .graphicsLayer { alpha = if (FlightState.busy) 0f else 1f },
                23.dp,
                16.sp
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(song.title, color = fg, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (s.status.isNotEmpty()) s.status else song.artist,
                    color = dim, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                Modifier.bounceClick { s.toggle() }.size(46.dp).clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (s.loading) {
                    CircularProgressIndicator(color = fg, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
                } else {
                    Icon(
                        if (s.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null, tint = fg, modifier = Modifier.size(32.dp)
                    )
                }
            }
        }
    }
}
