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

/** Home scroll state for the dock: scrolling down folds the dock into [Home] [mini pill] [Search]. */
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
    val c by animateFloatAsState(
        if (folded) 1f else 0f,
        if (s.reduceMotion) tween(150) else spring(dampingRatio = 0.82f, stiffness = 260f),
        label = "fold"
    )
    val cc = c.coerceIn(0f, 1f)
    val mv by animateFloatAsState(if (showMini) 1f else 0f, tween(260, easing = FastOutSlowInEasing), label = "miniVis")
    val nv by animateFloatAsState(if (showNav) 1f else 0f, tween(260, easing = FastOutSlowInEasing), label = "navVis")
    var hMini by remember { mutableStateOf(0) }
    var hNav by remember { mutableStateOf(0) }
    val song = s.current
    val fg = if (Dec9Prefs.m3()) rememberM3(s).onSurface else Color.White
    Layout(
        modifier = Modifier.fillMaxWidth(),
        content = {
            // 0: mini player slot
            Box(Modifier.graphicsLayer { alpha = mv }, contentAlignment = Alignment.Center) {
                if (mv > 0.01f && cc < 0.98f) {
                    Box(
                        Modifier
                            .wrapContentHeight(Alignment.CenterVertically, unbounded = true)
                            .onSizeChanged { if (cc < 0.02f && mv > 0.99f && it.height > hMini) hMini = it.height else if (hMini == 0) hMini = it.height }
                            .graphicsLayer { alpha = (1f - cc * 2.2f).coerceIn(0f, 1f) }
                    ) { Box(Modifier.miniDismissFx()) { MiniPlayerHold(s) } }
                }
                if (mv > 0.01f && cc > 0.02f && song != null) {
                    Box(Modifier.graphicsLayer { alpha = ((cc - 0.25f) / 0.5f).coerceIn(0f, 1f) }) {
                        Box(Modifier.miniDismissFx()) { SlimMini(s, song, fg) }
                    }
                }
            }
            // 1: nav
            Box(
                Modifier
                    .onSizeChanged { if (cc < 0.02f && nv > 0.99f) hNav = it.height }
                    .graphicsLayer {
                        alpha = (1f - cc * 3f).coerceIn(0f, 1f) * nv
                        val k = 1f - 0.04f * cc
                        scaleX = k
                        scaleY = k
                        transformOrigin = TransformOrigin(0.5f, 1f)
                    }
            ) { if (nv > 0.01f && cc < 0.98f) DockNav(s) }
            // 2: round Home button
            Box(
                Modifier.graphicsLayer {
                    val a = ((cc - 0.04f) / 0.3f).coerceIn(0f, 1f)
                    alpha = a
                }
            ) {
                if (cc > 0.02f) {
                    DockSurface(s, Modifier.fillMaxSize(), 40.dp) {
                        Box(
                            Modifier.fillMaxSize().softClick {
                                DockCollapse.collapsed = false
                                DockCollapse.toTop?.invoke()
                            },
                            contentAlignment = Alignment.Center
                        ) { PrismNavIcon(0, true, if (Dec9Prefs.m3()) fg else s.accent, 30.dp) }
                    }
                }
            }
            // 3: round Search button
            Box(
                Modifier.graphicsLayer {
                    val a = ((cc - 0.04f) / 0.3f).coerceIn(0f, 1f)
                    alpha = a
                }
            ) {
                if (cc > 0.02f) {
                    DockSurface(s, Modifier.fillMaxSize(), 40.dp) {
                        Box(
                            Modifier.fillMaxSize().softClick {
                                MoodNav.cat = null
                                MoodNav.playlist = null
                                s.screen = Screen.Search
                                s.libraryOpen = null
                                s.openPlaylist = null
                            },
                            contentAlignment = Alignment.Center
                        ) { PrismNavIcon(3, false, fg, 30.dp) }
                    }
                }
            }
        }
    ) { ms, cons ->
        val w = cons.maxWidth
        val circle = 64.dp.roundToPx()
        val g8 = 8.dp.roundToPx()
        val gap = NavPrefs.gap().roundToPx()
        val hm = if (hMini > 0) hMini else 80.dp.roundToPx()
        val hn = if (hNav > 0) hNav else 68.dp.roundToPx()
        val slotH = ((hm + (circle - hm) * cc) * mv).roundToInt().coerceAtLeast(0)
        val foldW = (w - 2 * (circle + g8)).coerceAtLeast(0)
        val slotW = (w + (foldW - w) * cc).roundToInt().coerceAtLeast(0)
        val navH = (hn * nv * (1f - cc)).roundToInt()
        val gapE = (gap * mv * nv * (1f - cc)).roundToInt()
        val h = slotH + gapE + navH
        val mini = ms[0].measure(Constraints.fixed(slotW, slotH))
        val nav = ms[1].measure(Constraints(minWidth = w, maxWidth = w, minHeight = 0, maxHeight = Constraints.Infinity))
        // the two round buttons are the nav bar splitting in two: they start as its halves and shrink into circles
        val lw = (((w - g8) / 2f) + (circle - (w - g8) / 2f) * cc).roundToInt().coerceAtLeast(circle)
        val lh = (hn + (circle - hn) * cc).roundToInt().coerceAtLeast(circle)
        val left = ms[2].measure(Constraints.fixed(lw, lh))
        val right = ms[3].measure(Constraints.fixed(lw, lh))
        layout(w, h) {
            mini.placeRelative(((circle + g8) * cc).roundToInt(), 0)
            nav.placeRelative(0, slotH + gapE)
            left.placeRelative(0, h - lh)
            right.placeRelative(w - lw, h - lh)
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
        Row(
            Modifier.fillMaxSize().padding(start = 9.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Cover(
                song,
                Modifier
                    .size(46.dp)
                    .onGloballyPositioned { MiniCover.rect = it.boundsInRoot() }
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
