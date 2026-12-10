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
import androidx.compose.ui.layout.boundsInRoot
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
    val origin = TransformOrigin(0.5f, 1f)
    AnimatedContent(
        targetState = folded,
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter,
        transitionSpec = {
            if (s.reduceMotion) {
                fadeIn(tween(120)) togetherWith fadeOut(tween(100))
            } else {
                (fadeIn(tween(240, delayMillis = 50)) +
                    scaleIn(spring(dampingRatio = 0.8f, stiffness = 380f), initialScale = 0.9f, transformOrigin = origin)) togetherWith
                    (fadeOut(tween(130)) + scaleOut(tween(200), targetScale = 0.9f, transformOrigin = origin)) using
                    SizeTransform(clip = false) { _, _ -> spring<IntSize>(dampingRatio = 0.85f, stiffness = 380f) }
            }
        },
        label = "dockFold"
    ) { isFolded ->
        if (isFolded) {
            FoldedDock(s)
        } else {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(NavPrefs.gap())) {
                DockSearchSlot(s)
                AnimatedVisibility(
                    visible = miniOn && !onSearch,
                    enter = expandVertically(tween(300, easing = FastOutSlowInEasing)) + fadeIn(tween(240)),
                    exit = shrinkVertically(tween(260, easing = FastOutSlowInEasing)) + fadeOut(tween(160))
                ) { Box(Modifier.miniDismissFx()) { MiniPlayerHold(s) } }
                AnimatedVisibility(
                    visible = !(s.screen == Screen.Settings || s.openPlaylist != null || onSearch),
                    enter = fadeIn(tween(200)),
                    exit = fadeOut(tween(200))
                ) { DockNav(s) }
            }
        }
    }
}

/** Folded dock: a round Home button, the mini player as one long pill, and a round Search button. */
@Composable
private fun FoldedDock(s: AppState) {
    val song = s.current ?: return
    val popL = rememberPop(0)
    val popM = rememberPop(40)
    val popR = rememberPop(80)
    val m3 = Dec9Prefs.m3()
    val fg = if (m3) rememberM3(s).onSurface else Color.White
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DockSurface(
            s,
            Modifier.size(64.dp).graphicsLayer {
                scaleX = 0.4f + 0.6f * popL
                scaleY = 0.4f + 0.6f * popL
                alpha = popL.coerceIn(0f, 1f)
            },
            32.dp
        ) {
            Box(
                Modifier.fillMaxSize().softClick {
                    DockCollapse.collapsed = false
                    DockCollapse.toTop?.invoke()
                },
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Rounded.Home, contentDescription = "Home", tint = fg, modifier = Modifier.size(30.dp)) }
        }
        Box(
            Modifier
                .weight(1f)
                .miniDismissFx()
                .graphicsLayer {
                    scaleX = 0.55f + 0.45f * popM
                    scaleY = 0.85f + 0.15f * popM
                    alpha = popM.coerceIn(0f, 1f)
                }
        ) { SlimMini(s, song, fg) }
        DockSurface(
            s,
            Modifier.size(64.dp).graphicsLayer {
                scaleX = 0.4f + 0.6f * popR
                scaleY = 0.4f + 0.6f * popR
                alpha = popR.coerceIn(0f, 1f)
            },
            32.dp
        ) {
            Box(
                Modifier.fillMaxSize().softClick {
                    MoodNav.cat = null
                    MoodNav.playlist = null
                    s.screen = Screen.Search
                    s.libraryOpen = null
                    s.openPlaylist = null
                },
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Rounded.Search, contentDescription = "Search", tint = fg, modifier = Modifier.size(30.dp)) }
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
