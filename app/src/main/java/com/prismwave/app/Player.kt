package com.prismwave.app

import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.border

import androidx.compose.foundation.layout.requiredSize

import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import androidx.compose.foundation.gestures.detectVerticalDragGestures

import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.foundation.layout.requiredWidth

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.exponentialDecay

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.ui.graphics.toArgb
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.DirectionsCar

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.animation.core.animateFloat

import androidx.compose.material3.CircularProgressIndicator

import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.material.icons.rounded.ArrowBack

import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.foundation.horizontalScroll
import android.media.audiofx.AudioEffect
import androidx.compose.ui.unit.IntSize
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.platform.LocalConfiguration
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.widget.Toast
import android.os.Build
import kotlinx.coroutines.delay
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.ui.unit.TextUnit
import android.content.Context
import android.media.AudioManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun NavBar(s: AppState) {
    val tabs = listOf(
        Triple(Screen.Home, Icons.Rounded.Home, "Home"),
        Triple(Screen.Library, Icons.Rounded.LibraryMusic, "Library")
    )
    val searchSel = s.screen == Screen.Search
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LiquidGlass(s.glassAlpha(), Modifier.weight(1f).height(72.dp), 36.dp, dim = Dec9Prefs.navDim) {
            BoxWithConstraints(Modifier.fillMaxSize().padding(5.dp)) {
                val tabW = (maxWidth - 4.dp) / 2
                val idx = tabs.indexOfFirst { it.first == s.screen }
                var lastIdx by remember { mutableStateOf(0) }
                val shownIdx = if (idx >= 0) idx else lastIdx
                androidx.compose.runtime.SideEffect { lastIdx = shownIdx }
                val pillX by animateDpAsState((tabW + 4.dp) * shownIdx, tween(420, easing = FastOutSlowInEasing), label = "pillx")
                val pillA by animateFloatAsState(if (idx >= 0) 1f else 0f, tween(260), label = "pilla")
                Box(
                    Modifier
                        .width(tabW)
                        .fillMaxHeight()
                        .graphicsLayer {
                            translationX = pillX.toPx()
                            alpha = pillA
                        }
                        .clip(RoundedCornerShape(31.dp))
                        .background(s.accent.copy(alpha = 0.24f))
                )
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    tabs.forEach { (screen, icon, label) ->
                        val sel = s.screen == screen
                        val fg by animateColorAsState(
                            if (sel) s.accent else Color.White.copy(alpha = 0.85f), tween(300), label = "navfg"
                        )
                        Column(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(31.dp))
                                .softClick {
                                    MoodNav.cat = null
                                    MoodNav.playlist = null
                                    s.screen = screen
                                    s.libraryOpen = null
                                    s.openPlaylist = null
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            PrismNavIcon(if (screen == Screen.Home) 0 else 1, sel, fg, 28.dp)
                            Text(label, color = fg, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }
        LiquidGlass(s.glassAlpha(), Modifier.size(72.dp), 36.dp, dim = Dec9Prefs.navDim) {
            val sbg by animateColorAsState(
                if (searchSel) s.accent.copy(alpha = 0.24f) else Color.Transparent, tween(250), label = "snavbg"
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background(sbg)
                    .softClick {
                        MoodNav.cat = null
                        MoodNav.playlist = null
                        s.screen = Screen.Search
                        s.libraryOpen = null
                        s.openPlaylist = null
                    },
                contentAlignment = Alignment.Center
            ) {
                PrismNavIcon(3, searchSel, if (searchSel) s.accent else Color.White, 30.dp)
            }
        }
    }
}

@Composable
fun MiniPlayer(s: AppState) {
    NoirMini(s); return
    val song = s.current ?: return
    val art = rememberArtColor(song)
    var shown by remember { mutableStateOf(false) }
    val glow = remember { Animatable(1f) }
    val pulseT = androidx.compose.animation.core.rememberInfiniteTransition(label = "mpp")
    val pulseA by pulseT.animateFloat(
        0.10f, 0.28f,
        androidx.compose.animation.core.infiniteRepeatable(tween(1600), androidx.compose.animation.core.RepeatMode.Reverse),
        label = "mppa"
    )
    LaunchedEffect(Unit) {
        shown = true
        delay(350)
        glow.animateTo(0f, tween(1500))
    }
    // when the full player has shrunk into the mini player, the mini player bounces
    val bounce = remember { Animatable(1f) }
    LaunchedEffect(s.showPlayer) {
        if (!s.showPlayer && PlayerMorph.p.value > 0.02f) {
            while (PlayerMorph.p.value > 0.06f) delay(16)
            bounce.snapTo(0.92f)
            bounce.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.35f, stiffness = 380f))
        }
    }
    AnimatedVisibility(
        visible = shown,
        enter = slideInVertically(tween(520, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(350))
    ) {
        if (Dec9Prefs.m3()) LiteMiniBody(s, song, bounce.value) else if (MiniStyle.pill) MiniPillBody(s, song, bounce.value) else MiniShell(
            s.glassAlpha(),
            art,
            Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = bounce.value
                    scaleY = bounce.value
                }
                .drawBehind {
                    val a = 0f
                    if (a > 0.01f) {
                        val padX = 36.dp.toPx()
                        val padY = 26.dp.toPx()
                        drawRoundRect(
                            brush = Brush.radialGradient(
                                listOf(art.copy(alpha = a), Color.Transparent),
                                center = Offset(size.width / 2f, size.height / 2f),
                                radius = size.width * 0.62f
                            ),
                            topLeft = Offset(-padX, -padY),
                            size = Size(size.width + padX * 2, size.height + padY * 2),
                            cornerRadius = CornerRadius(60.dp.toPx())
                        )
                    }
                }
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
            Box(Modifier.fillMaxWidth()) {
                Box(Modifier.matchParentSize().graphicsLayer { alpha = 0.5f }.glowBehind(art, s.playing, s.batterySaver, 0f))
                Row(
                    Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Cover(song, Modifier.size(54.dp).onGloballyPositioned { MiniCover.rect = it.boundsInRoot() }.graphicsLayer { alpha = if (FlightState.busy) 0f else 1f }, 15.dp, 20.sp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        AnimatedContent(
                            targetState = song.title,
                            modifier = Modifier.clip(RoundedCornerShape(2.dp)).onGloballyPositioned { MiniTitle.rect = it.boundsInRoot() },
                            transitionSpec = {
                                (slideInVertically(tween(340, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(300))) togetherWith
                                    (slideOutVertically(tween(260, easing = FastOutSlowInEasing)) { -it } + fadeOut(tween(160)))
                            },
                            label = "minititle"
                        ) { t ->
                            Text(
                                t,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        AnimatedContent(
                            targetState = if (s.status.isNotEmpty()) s.status else song.artist,
                            transitionSpec = { fadeIn(tween(320, delayMillis = 120)) togetherWith fadeOut(tween(140)) },
                            label = "miniartist"
                        ) { t ->
                            Text(t, color = TextDim, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Box(
                        Modifier.bounceClick { s.toggle() }.size(46.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.95f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (s.loading) {
                            CircularProgressIndicator(color = Night, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
                        } else {
                            AnimatedContent(
                                targetState = s.playing,
                                transitionSpec = {
                                    (fadeIn(tween(160)) + scaleIn(initialScale = 0.5f)) togetherWith
                                        (fadeOut(tween(100)) + scaleOut(targetScale = 0.5f))
                                },
                                label = "miniplay"
                            ) { p ->
                                Icon(
                                    if (p) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = Night,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                    Box(Modifier.bounceClick { s.next() }.size(48.dp), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.FastForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
                    }
                }
                val frac = (s.position / song.seconds.coerceAtLeast(1)).coerceIn(0f, 1f)
                Box(
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 22.dp, bottom = 4.dp)
                        .fillMaxWidth(frac)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.35f), Color.White)))
                )
            }
        }
    }
}

@Composable
fun rememberArtColor(song: Song): Color {
    val ctx = LocalContext.current
    var color by remember(song.id) { mutableStateOf(song.color) }
    LaunchedEffect(song.id) {
        val t = song.thumb ?: return@LaunchedEffect
        try {
            val req = ImageRequest.Builder(ctx).data(artUrl(t, 200)).allowHardware(false).size(48).build()
            val res = ctx.imageLoader.execute(req)
            val bmp = (res as? SuccessResult)?.drawable?.toBitmap(1, 1)
            if (bmp != null) color = Color(bmp.getPixel(0, 0))
        } catch (e: Exception) {
        }
    }
    return color
}

@Composable
fun SeekBar(
    positionProvider: () -> Float,
    max: Float,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var dragging by remember { mutableStateOf(false) }
    val h by animateDpAsState(if (dragging) 12.dp else 6.dp, spring(dampingRatio = 0.6f, stiffness = 400f), label = "seekh")
    Box(
        modifier
            .height(30.dp)
            .pointerInput(max) {
                detectTapGestures { off -> onSeek((off.x / size.width).coerceIn(0f, 1f) * max) }
            }
            .pointerInput(max) {
                detectHorizontalDragGestures(
                    onDragStart = { dragging = true },
                    onDragEnd = { dragging = false },
                    onDragCancel = { dragging = false }
                ) { change, _ ->
                    change.consume()
                    onSeek((change.position.x / size.width).coerceIn(0f, 1f) * max)
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        val frostTrack = LocalBackdrop.current != null && LocalPlayerFrost.current
        Box(
            Modifier
                .fillMaxWidth()
                .height(h)
                .then(
                    if (frostTrack) Modifier.frosted(RoundedCornerShape(50), Color.White.copy(alpha = 0.22f), 0.8f)
                    else Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.28f))
                )
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(h)
                .clip(RoundedCornerShape(50))
                .drawBehind {
                    val frac = (positionProvider() / max).coerceIn(0f, 1f)
                    drawRect(Color.White.copy(alpha = 0.92f), size = Size(size.width * frac, size.height))
                }
        )
    }
}

@Composable
private fun TimeLabels(s: AppState, total: Float) {
    if (SeekPrefs.style == 5) {
        AppleTimeLabels(s, total, s.current?.let { rememberArtColor(it) } ?: Color.White)
        return
    }
    val pos = s.position.coerceIn(0f, total)
    val badge = s.current?.let { StreamMeta.byUrl[it.url] }
    val glassArt = s.current?.let { rememberArtColor(it) } ?: Color.White
    Row(
        Modifier
            .fillMaxWidth()
            .softPill(RoundedCornerShape(16.dp), glassArt)
            .padding(horizontal = 12.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(fmt(pos.toInt()), color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp)
        if (badge != null) {
            Text(
                badge,
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
        Text("-" + fmt((total - pos).toInt()), color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp)
    }
}

@Composable
private fun PlayerIcon(icon: ImageVector, tint: Color, size: Dp = 26.dp, box: Dp = 48.dp, onClick: () -> Unit) {
    val c by animateColorAsState(tint, tween(250), label = "pit")
    val pop = remember { Animatable(1f) }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(tint) {
        if (first) {
            first = false
        } else {
            pop.animateTo(1.3f, tween(100))
            pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 350f))
        }
    }
    Box(
        Modifier
            .bounceClick(onClick)
            .size(box)
            .onGloballyPositioned { if (icon == Icons.Rounded.MoreHoriz) MenuAnchor.rect = it.boundsInRoot() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = c,
            modifier = Modifier.size(size).graphicsLayer {
                scaleX = pop.value
                scaleY = pop.value
            }
        )
    }
}

@Composable
private fun VolumeRow() {
    val ctx = LocalContext.current
    VolPrefs.init(ctx.applicationContext)
    if (!VolPrefs.show) return
    val am = remember { ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVol = remember { am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var vol by remember { mutableStateOf(am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.VolumeDown, contentDescription = null, tint = Color.White.copy(alpha = 0.7f))
        SeekBar(
            positionProvider = { vol },
            max = maxVol.toFloat(),
            onSeek = {
                vol = it
                am.setStreamVolume(AudioManager.STREAM_MUSIC, it.toInt(), 0)
            },
            modifier = Modifier.weight(1f).padding(horizontal = 10.dp)
        )
        Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = Color.White.copy(alpha = 0.7f))
    }
}

// how far the full player is open: 1 = full screen, 0 = shrunk into the mini player (follows the finger while dragging)
object PlayerMorph {
    val p = androidx.compose.animation.core.Animatable(0f)
}

@Composable
fun FullPlayer(s: AppState) {
    if (!Noir.classic) { NoirPlayer(s); return }
    val song = s.current ?: return
    var sleepDialog by remember { mutableStateOf(false) }
    var addDialog by remember { mutableStateOf(false) }
    var menuDialog by remember { mutableStateOf(false) }
    var queueDialog by remember { mutableStateOf(false) }
    BackHandler { s.showPlayer = false }
    LaunchedEffect(song.id) {
        delay(700)
        VideoSync.check(song)
    }
    val dragY = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    // steps: the player, the half lyrics view (cover on top, lyrics underneath), the full lyrics page
    val halfP = remember { Animatable(0f) }
    var upExtra by remember { mutableStateOf(0f) }
    val halfVisible by remember { derivedStateOf { halfP.value > 0.001f } }
    LaunchedEffect(PlayerStage.stage) {
        if (PlayerStage.direct && PlayerStage.stage == 2) {
            PlayerStage.direct = false
            // races through the half step so it never shows, then settles on the full lyrics
            halfP.animateTo(2f, tween(620, easing = androidx.compose.animation.core.CubicBezierEasing(0.04f, 0.8f, 0.1f, 1f)))
        } else if (Aod.auto) {
            halfP.animateTo(PlayerStage.stage.toFloat(), tween(1100, easing = FastOutSlowInEasing))
        } else {
            halfP.animateTo(PlayerStage.stage.toFloat(), spring(dampingRatio = 0.9f, stiffness = 150f))
        }
    }
    DisposableEffect(Unit) {
        PlayerStage.open = true
        onDispose {
            PlayerStage.open = false
            PlayerStage.stage = 0
        }
    }
    BackHandler(enabled = PlayerStage.stage > 0) { PlayerStage.back() }
    // the player is not blurred any more when the menu opens; it is recorded so the liquid glass menu can bend it
    val menuLayer = androidx.compose.ui.graphics.rememberGraphicsLayer()
    val menuBackdrop = remember { Backdrop(menuLayer).also { it.radius = 220f } }
    val lyShift by animateFloatAsState(
        if (Pages.open == "lyrics") 1f else 0f,
        tween(520, easing = FastOutSlowInEasing),
        label = "lyshift"
    )
    Box(
        Modifier
            .fillMaxSize()
            .aodTouch()
            .graphicsLayer {
                translationY = if (SharedCover.rect != null) 0f else lyShift * size.height * 0.18f
                alpha = if (SharedCover.rect != null) (1f - LyricsMorph.p * 1.8f).coerceAtLeast(0f) else (1f - lyShift * 0.9f).coerceAtLeast(0f)
            }
            .draggable(
                state = rememberDraggableState { d ->
                    scope.launch {
                        if (halfP.value > 0f || (dragY.value <= 0f && d < 0f)) {
                            // dragging up goes up a step: player, half view, full lyrics. Dragging down goes back.
                            halfP.snapTo((halfP.value - d / 650f).coerceIn(0f, 2f))
                        } else {
                            dragY.snapTo((dragY.value + d).coerceAtLeast(0f))
                            // the player follows the finger and shrinks into the mini player
                            PlayerMorph.p.snapTo((1f - dragY.value / 900f).coerceIn(0f, 1f))
                        }
                    }
                },
                orientation = Orientation.Vertical,
                onDragStopped = { vel ->
                    if (halfP.value > 0f) {
                        val v = halfP.value
                        val target = (
                            if (vel < -700f) kotlin.math.floor(v) + 1f
                            else if (vel > 700f) kotlin.math.ceil(v) - 1f
                            else v.roundToInt().toFloat()
                        ).coerceIn(0f, 2f).toInt()
                        PlayerStage.stage = target
                        halfP.animateTo(target.toFloat(), spring(dampingRatio = 0.9f, stiffness = 150f))
                    } else if (dragY.value > 0f && (PlayerMorph.p.value < 0.8f || vel > 900f)) {
                        dragY.snapTo(0f)
                        s.showPlayer = false
                    } else {
                        dragY.snapTo(0f)
                        PlayerMorph.p.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = 400f))
                    }
                }
            )
            .onSizeChanged { menuBackdrop.size = it }
            .then(
                if (menuDialog) Modifier.drawWithContent {
                    menuLayer.record { this@drawWithContent.drawContent() }
                    drawLayer(menuLayer)
                } else Modifier
            )
            .clip(RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp))
            .background(Night)
            .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {}
    ) {
        AnimatedContent(
            modifier = Modifier.graphicsLayer {
                // going to the half view: the player settles down, softens and fades while the lyrics come up
                val hp = halfP.value.coerceIn(0f, 1f)
                val sc = 1f - 0.07f * hp
                scaleX = sc
                scaleY = sc
                translationY = hp * size.height * 0.05f
                alpha = (1f - halfP.value * 2f).coerceAtLeast(0f)
                val br = hp * 16f
                renderEffect = if (Build.VERSION.SDK_INT >= 31 && !Opts.lite && br > 0.5f) androidx.compose.ui.graphics.BlurEffect(br, br, androidx.compose.ui.graphics.TileMode.Decal) else null
            },
            targetState = s.playerStyle,
            transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(200)) },
            label = "pstyle"
        ) { style ->
            if (false) {
                Unit
            } else if (style == 3) {
                AmbientBody(s, song, { menuDialog = true }, { queueDialog = true })
            } else if (style == 2) {
                VinylBody(
                    s, song,
                    { menuDialog = true }, { addDialog = true }, { sleepDialog = true }, { queueDialog = true }
                )
            } else if (style == 1) {
                ImmersiveBody(
                    s, song,
                    { menuDialog = true }, { addDialog = true }, { sleepDialog = true }, { queueDialog = true }
                )
            } else {
                AlbumBody(s, song, { menuDialog = true }, { addDialog = true }, { sleepDialog = true })
            }
        }
        if (halfVisible) {
            LyricsStage(s, song) { halfP.value }
        }
        AodHost(s, song, menuDialog || addDialog || queueDialog || sleepDialog)
    }
    if (menuDialog) {
        androidx.compose.runtime.CompositionLocalProvider(LocalBackdrop provides menuBackdrop) {
            PlayerMenuSheet(
                s, song,
                { menuDialog = false }, { addDialog = true }, { sleepDialog = true }, { queueDialog = true }
            )
        }
    }
    if (addDialog) AddToPlaylistDialog(song, s) { addDialog = false }
    if (queueDialog) {
        LaunchedEffect(Unit) {
            Pages.show("queue")
            queueDialog = false
        }
    }
    if (sleepDialog) {
        LaunchedEffect(Unit) {
            Pages.show("sleep")
            sleepDialog = false
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TitleRow(
    s: AppState,
    song: Song,
    titleSize: TextUnit,
    artistSize: TextUnit,
    circles: Boolean,
    onMenu: () -> Unit
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                song.title,
                color = Color.White,
                fontSize = titleSize,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .songSwitch(song.id)
                    .graphicsLayer { alpha = if (FlightState.running) 0f else 1f }
                    .onGloballyPositioned {
                        PlayerTitle.rect = it.boundsInRoot()
                        PlayerTitle.sizeSp = titleSize.value
                    }
                    .basicMarquee()
            )
            val artistTint = if (IconStyle.apple) appleSoft(rememberArtColor(song), 0.8f) else null
            Text(
                if (s.status.isNotEmpty()) s.status else song.artist,
                color = artistTint ?: Color.White.copy(alpha = 0.65f),
                fontSize = artistSize,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.songSwitch(song.id, 70).basicMarquee()
            )
        }
        val liked = s.isLiked(song)
        val likePop = remember { Animatable(1f) }
        LaunchedEffect(liked) {
            if (liked) {
                likePop.animateTo(1.4f, tween(110))
                likePop.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 300f))
            }
        }
        val appleArt = if (IconStyle.apple && circles) rememberArtColor(song) else null
        val bgMod = if (appleArt != null) Modifier.appleRound(appleArt) else if (circles) Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.18f)) else Modifier
        Box(
            Modifier.bounceClick { s.toggleLike(song) }.size(40.dp).graphicsLayer {
                scaleX = likePop.value
                scaleY = likePop.value
            }.then(bgMod),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (circles) (if (liked) Icons.Rounded.Star else Icons.Rounded.StarBorder)
                else (if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder),
                contentDescription = null,
                tint = if (liked && !circles) s.accent else Color.White,
                modifier = Modifier.size(if (circles) 22.dp else 30.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Box(
            Modifier
                .bounceClick(onMenu)
                .size(40.dp)
                .onGloballyPositioned { MenuAnchor.rect = it.boundsInRoot() }
                .then(bgMod),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.MoreHoriz, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
private fun NudgeIcon(icon: ImageVector, dir: Float, size: Dp, box: Dp, onClick: () -> Unit) {
    val nudge = remember { Animatable(0f) }
    val sc = rememberCoroutineScope()
    Box(
        Modifier
            .bounceClick {
                sc.launch {
                    nudge.animateTo(dir * 18f, tween(90))
                    nudge.animateTo(0f, spring(dampingRatio = 0.35f, stiffness = 400f))
                }
                onClick()
            }
            .size(box)
            .graphicsLayer { translationX = nudge.value },
        contentAlignment = Alignment.Center
    ) { Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(size)) }
}

@Composable
private fun TransportRow(s: AppState, side: Dp, big: Dp, skipIcons: Boolean = false) {
    if (IconStyle.apple) {
        AppleTransportRow(s, side, big)
        return
    }
    val glowArt = s.current?.let { rememberArtColor(it) } ?: Color.White
    Row(
        Modifier.fillMaxWidth().controlGlow(glowArt),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        NudgeIcon(if (skipIcons) Icons.Rounded.SkipPrevious else Icons.Rounded.FastRewind, -1f, side, side + 28.dp) { s.prev() }
        Box(Modifier.bounceClick { s.toggle() }.size(big + 18.dp), contentAlignment = Alignment.Center) {
            if (s.loading) {
                CircularProgressIndicator(color = Color.White, strokeWidth = 4.dp, modifier = Modifier.size(big))
            } else {
                AnimatedContent(
                    targetState = s.playing,
                    transitionSpec = {
                        (fadeIn(tween(160)) + scaleIn(initialScale = 0.5f)) togetherWith
                            (fadeOut(tween(100)) + scaleOut(targetScale = 0.5f))
                    },
                    label = "bigplay"
                ) { p ->
                    Icon(
                        if (p) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(big)
                    )
                }
            }
        }
        NudgeIcon(if (skipIcons) Icons.Rounded.SkipNext else Icons.Rounded.FastForward, 1f, side, side + 28.dp) { s.next() }
    }
}

@Composable
private fun AlbumBody(s: AppState, song: Song, onMenu: () -> Unit, onAdd: () -> Unit, onSleep: () -> Unit) {
    val art = rememberArtColor(song)
    val c1 by animateColorAsState(lerp(art, Night, 0.15f), tween(700), label = "g1")
    val c2 by animateColorAsState(lerp(art, Night, 0.45f), tween(700), label = "g2")
    val c3 by animateColorAsState(lerp(art, Night, 0.80f), tween(700), label = "g3")
    val coverScale by animateFloatAsState(
        if (s.playing) 1f else 0.88f,
        spring(dampingRatio = 0.6f, stiffness = 260f),
        label = "cover"
    )
    val total = song.seconds.coerceAtLeast(1).toFloat()
    val coverShape = RoundedCornerShape(20.dp)
    Box(Modifier.fillMaxSize()) {
    PlayerBackdrop(s, song)
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .padding(top = 10.dp, bottom = 20.dp)
                .width(44.dp)
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color.White.copy(alpha = 0.45f))
                .clickable { s.showPlayer = false }
        )
        if (VideoSync.has[song.id] == true) {
            ModePills()
            Spacer(Modifier.height(14.dp))
        } else {
            Spacer(Modifier.height(58.dp))
        }
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .shareCover()
                .graphicsLayer {
                    scaleX = coverScale
                    scaleY = coverScale
                    alpha = if (FlightState.busy) 0f else 1f
                }
                .shadow(22.dp, coverShape, ambientColor = art, spotColor = art)
        ) {
            if (VideoSync.showVideo(song)) {
                VideoStage(s, song, Modifier.fillMaxSize().clip(coverShape))
            } else {
                TransitionCover(s, song, Modifier.fillMaxSize(), 20.dp, 96.sp, 1000)
            }
        }
        Spacer(Modifier.height(26.dp))
        TitleRow(s, song, 22.sp, 19.sp, true, onMenu)
        Spacer(Modifier.weight(1f))
        StyledSeekBar(s, total, lerp(art, Color.White, 0.55f))
        TimeLabels(s, total)
        Spacer(Modifier.weight(1f))
        TransportRow(s, 44.dp, 78.dp)
        Spacer(Modifier.weight(1f))
        VolumeRow()
        Spacer(Modifier.weight(1f))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayerIcon(Icons.Rounded.Shuffle, if (s.shuffle) s.accent else Color.White.copy(alpha = 0.7f)) {
                s.shuffle = !s.shuffle
            }
            PlayerIcon(Icons.Rounded.Add, Color.White.copy(alpha = 0.7f)) { onAdd() }
            PlayerIcon(Icons.Rounded.Subtitles, Color.White.copy(alpha = 0.7f)) { Pages.show("lyrics") }
            PlayerIcon(Icons.Rounded.Bedtime, if (s.sleepLeft > 0) s.accent else Color.White.copy(alpha = 0.7f)) {
                onSleep()
            }
            PlayerIcon(Icons.Rounded.Repeat, if (s.repeat) s.accent else Color.White.copy(alpha = 0.7f)) {
                s.repeat = !s.repeat
            }
        }
        Spacer(Modifier.height(10.dp))
    }
    }
}

@Composable
private fun ImmersiveBody(
    s: AppState,
    song: Song,
    onMenu: () -> Unit,
    onAdd: () -> Unit,
    onSleep: () -> Unit,
    onQueue: () -> Unit
) {
    ImmersivePrefs.init(androidx.compose.ui.platform.LocalContext.current.applicationContext)
    val artRaw = rememberArtColor(song)
    val soft = !Opts.lite && !s.reduceMotion
    // the colors drift slowly from one song to the next
    val art by animateColorAsState(artRaw, tween(if (soft) 1600 else 0), label = "iart")
    val bottom by animateColorAsState(lerp(artRaw, Color.Black, 0.55f), tween(if (soft) 1600 else 0), label = "ibot")
    val backBlur = ImmersivePrefs.blur.dp
    val total = song.seconds.coerceAtLeast(1).toFloat()
    val stageFade = remember {
        Brush.verticalGradient(
            0f to Color.Black,
            0.76f to Color.Black,
            0.84f to Color.Black.copy(alpha = 0.82f),
            0.92f to Color.Black.copy(alpha = 0.38f),
            1f to Color.Transparent
        )
    }
    val frostLayer = androidx.compose.ui.graphics.rememberGraphicsLayer()
    val frostBackdrop = remember { Backdrop(frostLayer).also { it.radius = 160f } }
    val frostOn = FrostPrefs.controls && !Opts.lite && android.os.Build.VERSION.SDK_INT >= 31
    BoxWithConstraints(Modifier.fillMaxSize().background(Night)) {
        val stageHeight = maxHeight * 0.60f
        Box(
            Modifier
                .fillMaxSize()
                .onSizeChanged { frostBackdrop.size = it }
                .then(
                    if (frostOn) Modifier.drawWithContent {
                        frostLayer.record { this@drawWithContent.drawContent() }
                        drawLayer(frostLayer)
                    } else Modifier
                )
        ) {
        // blurred backdrop that fills the whole screen
        if (VideoSync.showVideo(song) && VideoPrefs.liveBackdrop) {
            VideoStage(s, song, Modifier.fillMaxSize().blur(backBlur), low = true)
        } else {
            androidx.compose.animation.Crossfade(song, animationSpec = tween(if (soft) 1100 else 0), label = "iback") { sg ->
                Cover(sg, Modifier.fillMaxSize().blur(backBlur), 0.dp, 160.sp, quality = 600)
            }
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.10f),
                    0.50f to Color.Black.copy(alpha = 0.16f),
                    1f to bottom.copy(alpha = 0.88f)
                )
            )
        )
        Box(Modifier.fillMaxSize().glowBehind(art, s.playing, s.batterySaver, 0.42f))
        // sharp cover stage on top, fading into the backdrop
        Box(
            Modifier
                .fillMaxWidth()
                .height(stageHeight)
                .onGloballyPositioned { StageCover.rect = it.boundsInRoot() }
                .graphicsLayer { alpha = if (FlightState.busy) 0f else 1f }
                .then(
                    if (VideoSync.showVideo(song)) Modifier else Modifier
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            drawRect(brush = stageFade, blendMode = BlendMode.DstIn)
                        }
                )
        ) {
            if (VideoSync.showVideo(song)) {
                VideoStage(s, song, Modifier.fillMaxSize())
                // a plain gradient on top instead of cutting the video with a mask every frame
                // the bottom of the video melts into a blurred copy of the cover: the title area is frosted, no hard edge
                if (!Opts.lite) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                            .drawWithContent {
                                drawContent()
                                drawRect(
                                    brush = Brush.verticalGradient(0.70f to Color.Transparent, 0.92f to Color.Black),
                                    blendMode = BlendMode.DstIn
                                )
                            }
                    ) {
                        Cover(song, Modifier.fillMaxSize().blur(14.dp), 0.dp, 160.sp, quality = 400)
                    }
                }
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(0.76f to Color.Transparent, 1f to bottom.copy(alpha = 0.85f))
                    )
                )
            } else {
                TransitionCover(s, song, Modifier.fillMaxSize(), 0.dp, 160.sp, 1200)
            }
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.45f),
                        0.22f to Color.Transparent
                    )
                )
            )
        }
        }
        androidx.compose.runtime.CompositionLocalProvider(
            LocalBackdrop provides (if (frostOn) frostBackdrop else null),
            LocalPlayerFrost provides frostOn
        ) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (VideoSync.has[song.id] == true) {
                Spacer(Modifier.height(10.dp))
                ModePills()
            } else {
                Text(
                    "Playing from PrismWave",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(top = 18.dp).clickable { s.showPlayer = false }
                )
            }
            Spacer(Modifier.weight(1f))
            TitleRow(s, song, 27.sp, 19.sp, false, onMenu)
            Spacer(Modifier.height(18.dp))
            StyledSeekBar(s, total, lerp(art, Color.White, 0.55f))
            TimeLabels(s, total)
            Spacer(Modifier.height(6.dp))
            TransportRow(s, 50.dp, 72.dp, true)
            Spacer(Modifier.height(6.dp))
            VolumeRow()
            Spacer(Modifier.height(18.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayerIcon(Icons.Rounded.Shuffle, if (s.shuffle) s.accent else Color.White) {
                    s.shuffle = !s.shuffle
                }
                Row(
                    Modifier
                        .frosted(RoundedCornerShape(50), Color.White.copy(alpha = 0.10f), 1.2f, base = Color.White.copy(alpha = 0.16f))
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PlayerIcon(Icons.Rounded.Bedtime, if (s.sleepLeft > 0) s.accent else Color.White) { onSleep() }
                    Box(Modifier.width(1.dp).height(26.dp).background(Color.White.copy(alpha = 0.25f)))
                    PlayerIcon(Icons.Rounded.Add, Color.White) { onAdd() }
                    Box(Modifier.width(1.dp).height(26.dp).background(Color.White.copy(alpha = 0.25f)))
                    PlayerIcon(Icons.Rounded.Subtitles, Color.White) { Pages.show("lyrics") }
                    Box(Modifier.width(1.dp).height(26.dp).background(Color.White.copy(alpha = 0.25f)))
                    PlayerIcon(Icons.Rounded.Repeat, if (s.repeat) s.accent else Color.White) {
                        s.repeat = !s.repeat
                    }
                }
                PlayerIcon(Icons.Rounded.FormatListBulleted, Color.White) { onQueue() }
            }
            Spacer(Modifier.height(8.dp))
        }
        }
    }
}

// ------------------------------------------------------------ Vinyl style: a spinning record on a swirling background

private fun hueShift(c: Color, deg: Float): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(c.toArgb(), hsv)
    hsv[0] = (hsv[0] + deg + 360f) % 360f
    if (hsv[1] < 0.35f) hsv[1] = 0.35f
    if (hsv[2] < 0.55f) hsv[2] = 0.55f
    return Color(android.graphics.Color.HSVToColor(hsv))
}

// soft blobs of the cover colors that slowly swirl around, like the background of the vinyl player
@Composable
fun SwirlBackground(art: Color, still: Boolean) {
    val c2 = remember(art) { hueShift(art, 55f) }
    val c3 = remember(art) { hueShift(art, -45f) }
    val base by animateColorAsState(lerp(art, Color.Black, 0.30f), tween(700), label = "swirlBase")
    val tr = rememberInfiniteTransition(label = "swirl")
    val t by tr.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(28000, easing = LinearEasing), RepeatMode.Restart),
        label = "swirlT"
    )
    Canvas(Modifier.fillMaxSize().background(base)) {
        val w = size.width
        val h = size.height
        val a = if (still) 0f else t * 2f * PI.toFloat()
        fun blob(cx: Float, cy: Float, r: Float, c: Color, al: Float) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(c.copy(alpha = al), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = r
                ),
                radius = r,
                center = Offset(cx, cy)
            )
        }
        blob(w * (0.20f + 0.25f * sin(a)), h * (0.18f + 0.10f * cos(a * 1.3f)), w * 1.05f, art, 0.70f)
        blob(w * (0.85f + 0.15f * cos(a + 1f)), h * (0.45f + 0.20f * sin(a + 2f)), w * 1.10f, c2, 0.60f)
        blob(w * (0.30f + 0.30f * sin(a + 3f)), h * (0.85f + 0.10f * cos(a)), w * 1.20f, c3, 0.55f)
        blob(w * (0.70f + 0.20f * cos(a * 1.7f + 4f)), h * (0.12f + 0.10f * sin(a)), w * 0.80f, lerp(art, Color.White, 0.35f), 0.35f)
    }
}

// the record: colored wedges, grooves, a shine that stays still, and the cover as the label
@Composable
private fun VinylDisc(s: AppState, song: Song, art: Color, modifier: Modifier) {
    val c2 = remember(art) { hueShift(art, 55f) }
    val rot = remember { Animatable(0f) }
    LaunchedEffect(s.playing, s.reduceMotion) {
        if (!s.reduceMotion) {
            if (s.playing) {
                // speeds up gently until it reaches the normal speed of 40 degrees a second
                rot.animateTo(rot.value + 30f, tween(1500, easing = Easing { f -> f * f }))
                while (true) {
                    rot.animateTo(rot.value + 360f, tween(9000, easing = LinearEasing))
                    rot.snapTo(rot.value % 360f)
                }
            } else {
                // keeps turning for a moment and slows down like a real record
                rot.animateDecay(40f, exponentialDecay(frictionMultiplier = 0.3f))
                rot.snapTo(rot.value % 360f)
            }
        }
    }
    val sc by animateFloatAsState(
        if (s.playing) 1f else 0.93f,
        spring(dampingRatio = 0.6f, stiffness = 220f),
        label = "vinylScale"
    )
    Box(
        modifier
            .aspectRatio(1f)
            .graphicsLayer {
                scaleX = sc
                scaleY = sc
            }
            .shadow(26.dp, CircleShape, ambientColor = art, spotColor = art)
    ) {
        Canvas(Modifier.fillMaxSize().graphicsLayer { rotationZ = rot.value }) {
            val r = size.minDimension / 2f
            val ctr = center
            drawCircle(color = Color.Black.copy(alpha = 0.55f), radius = r, center = ctr)
            drawCircle(
                brush = Brush.sweepGradient(
                    0f to art, 0.10f to art, 0.25f to c2, 0.35f to c2,
                    0.50f to art, 0.60f to art, 0.75f to c2, 0.85f to c2, 1f to art,
                    center = ctr
                ),
                radius = r,
                center = ctr,
                alpha = 0.78f
            )
            for (i in 0..22) {
                drawCircle(
                    color = Color.Black.copy(alpha = 0.16f),
                    radius = r * (0.44f + i * 0.0245f),
                    center = ctr,
                    style = Stroke(1.2f)
                )
            }
            drawCircle(color = Color.Black.copy(alpha = 0.7f), radius = r * 0.40f, center = ctr)
            drawCircle(color = Color.White.copy(alpha = 0.35f), radius = r - 1.5f, center = ctr, style = Stroke(3f))
        }
        // the shine does not turn with the record
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            drawCircle(
                brush = Brush.sweepGradient(
                    0f to Color.Transparent, 0.07f to Color.White.copy(alpha = 0.22f), 0.15f to Color.Transparent,
                    0.50f to Color.Transparent, 0.57f to Color.White.copy(alpha = 0.22f), 0.65f to Color.Transparent,
                    1f to Color.Transparent,
                    center = center
                ),
                radius = r,
                center = center
            )
        }
        Box(
            Modifier
                .fillMaxSize(0.34f)
                .align(Alignment.Center)
                .shareCover(0, true)
                .graphicsLayer { rotationZ = rot.value }
                .clip(CircleShape)
        ) {
            Crossfade(targetState = song, animationSpec = tween(450), label = "vinylLabel") { sg ->
                Cover(sg, Modifier.fillMaxSize(), 0.dp, 40.sp, quality = 600)
            }
        }
        Box(
            Modifier
                .size(12.dp)
                .align(Alignment.Center)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.85f))
        )
    }
}

@Composable
private fun VinylBody(
    s: AppState,
    song: Song,
    onMenu: () -> Unit,
    onAdd: () -> Unit,
    onSleep: () -> Unit,
    onQueue: () -> Unit
) {
    val ctx = LocalContext.current
    Lyrics.init(ctx)
    val artRaw = rememberArtColor(song)
    val art by animateColorAsState(artRaw, tween(700), label = "vinylArt")
    val total = song.seconds.coerceAtLeast(1).toFloat()
    var lines by remember(song.id) { mutableStateOf<List<LyricLine>>(emptyList()) }
    LaunchedEffect(song.id) { lines = Lyrics.fetch(song) }
    val synced = lines.isNotEmpty() && lines[0].ms >= 0
    val posMs = (s.position * 1000).toLong()
    val idx = if (synced) lines.indexOfLast { it.ms <= posMs + 250 } else -1
    val line1 = if (idx >= 0) lines[idx].text.ifEmpty { "..." } else song.title
    val line2 = if (idx >= 0) (lines.getOrNull(idx + 1)?.text ?: song.artist) else song.artist
    Box(Modifier.fillMaxSize()) {
        PlayerBackdrop(s, song)
        // a huge record, pushed to the right so the screen edge cuts it off
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val d = maxWidth * 1.22f
            Box(
                Modifier
                    .requiredSize(d)
                    .offset(x = maxWidth * 0.80f - d / 2, y = maxHeight * 0.42f - d / 2)
            ) {
                VinylDisc(s, song, art, Modifier.fillMaxSize())
            }
            // tap opens the lyrics, swipe left or right changes the song
            Box(
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.68f)
                    .pointerInput(song.id) {
                        var acc = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { acc = 0f },
                            onDragEnd = {
                                if (acc < -120f) s.next() else if (acc > 120f) s.prev()
                            },
                            onHorizontalDrag = { _, dx -> acc += dx }
                        )
                    }
                    .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {
                        Pages.show("lyrics")
                    }
            )
        }
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier
                    .padding(top = 10.dp)
                    .width(44.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.White.copy(alpha = 0.45f))
                    .clickable { s.showPlayer = false }
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                PlayerIcon(Icons.Rounded.Layers, Color.White) { Pages.show("stack") }
                PlayerIcon(Icons.Rounded.Subtitles, Color.White) { Pages.show("lyrics") }
                Spacer(Modifier.weight(1f))
                PlayerIcon(Icons.Rounded.FormatListBulleted, Color.White) { onQueue() }
                PlayerIcon(Icons.Rounded.MoreHoriz, Color.White) { onMenu() }
            }
            Spacer(Modifier.weight(1f))
            // the lines of the song at the bottom left, like in the reference
            Column(Modifier.fillMaxWidth(0.80f).align(Alignment.Start)) {
                AnimatedContent(
                    targetState = line1,
                    transitionSpec = {
                        (slideInVertically(tween(320)) { it / 2 } + fadeIn(tween(320))) togetherWith
                            (slideOutVertically(tween(220)) { -it / 2 } + fadeOut(tween(160)))
                    },
                    label = "vinylLine1"
                ) { t ->
                    Text(t, color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                AnimatedContent(
                    targetState = line2,
                    transitionSpec = { fadeIn(tween(320)) togetherWith fadeOut(tween(160)) },
                    label = "vinylLine2"
                ) { t ->
                    Text(
                        t,
                        color = Color.White.copy(alpha = 0.62f),
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            // a thin line for the progress, drag or tap on it to seek
            val prog = (s.position / total).coerceIn(0f, 1f)
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(26.dp)
                    .pointerInput(song.id) { detectTapGestures { o -> s.seekTo(o.x / size.width * total) } }
                    .pointerInput(song.id) {
                        detectHorizontalDragGestures { change, _ ->
                            s.seekTo((change.position.x / size.width).coerceIn(0f, 1f) * total)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.28f)))
                Box(
                    Modifier
                        .fillMaxWidth(prog)
                        .height(3.dp)
                        .align(Alignment.CenterStart)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White)
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayerIcon(Icons.Rounded.Shuffle, if (s.shuffle) s.accent else Color.White.copy(alpha = 0.75f)) {
                    s.shuffle = !s.shuffle
                }
                PlayerIcon(Icons.Rounded.SkipPrevious, Color.White, 34.dp) { s.prev() }
                PlayerIcon(if (s.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, Color.White, 46.dp, 64.dp) {
                    s.toggle()
                }
                PlayerIcon(Icons.Rounded.SkipNext, Color.White, 34.dp) { s.next() }
                PlayerIcon(Icons.Rounded.Repeat, if (s.repeat) s.accent else Color.White.copy(alpha = 0.75f)) {
                    s.repeat = !s.repeat
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
fun PlayButton(s: AppState, size: Dp, iconSize: Dp) {
    val corner by animateDpAsState(
        if (s.playing) size / 3 else size / 2,
        spring(dampingRatio = 0.5f, stiffness = 300f),
        label = "morph"
    )
    Box(
        Modifier
            .bounceClick { s.toggle() }
            .size(size)
            .clip(RoundedCornerShape(corner))
            .background(s.accent),
        contentAlignment = Alignment.Center
    ) {
        if (s.loading) {
            CircularProgressIndicator(color = Color.Black, strokeWidth = 3.dp, modifier = Modifier.size(iconSize))
        } else {
            AnimatedContent(
                targetState = s.playing,
                transitionSpec = {
                    (fadeIn(tween(160)) + scaleIn(initialScale = 0.5f)) togetherWith
                        (fadeOut(tween(100)) + scaleOut(targetScale = 0.5f))
                },
                label = "playicon"
            ) { playing ->
                Icon(
                    if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color.Black,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
    }
}


// ------------------------------------------------------------ blurred strip under the status bar

@Composable
fun TopBlur(height: Dp) {
    if (!Opts.statusBlur || Opts.lite) return
    val backdrop = LocalBackdrop.current
    val useBlur = backdrop != null && backdrop.enabled && Build.VERSION.SDK_INT >= 31
    val blurLayer = rememberGraphicsLayer()
    Box(
        Modifier
            .fillMaxWidth()
            .height(height)
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(
                    brush = Brush.verticalGradient(0f to Color.Black, 0.6f to Color.Black, 1f to Color.Transparent),
                    blendMode = BlendMode.DstIn
                )
            }
            .drawBehind {
                if (useBlur && backdrop != null && backdrop.size.width > 0) {
                    blurLayer.renderEffect = BlurEffect(backdrop.radius * Opts.blurAmount, backdrop.radius * Opts.blurAmount, TileMode.Clamp)
                    blurLayer.clip = true
                    blurLayer.record(this, layoutDirection, IntSize(size.width.toInt(), size.height.toInt())) {
                        drawLayer(backdrop.layer)
                    }
                    drawLayer(blurLayer)
                }
                drawRect(Night.copy(alpha = if (useBlur) Opts.blurDark else 0.85f))
            }
    )
}

// ------------------------------------------------------------ player options sheet

private class MenuAction(val icon: ImageVector, val label: String, val on: Boolean, val run: () -> Unit)

@Composable
private fun MenuTile(a: MenuAction, accent: Color, modifier: Modifier) {
    Column(
        modifier
            .height(96.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(CardBg2)
            .softClick(a.run)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(a.icon, contentDescription = null, tint = if (a.on) accent else Color.White.copy(alpha = 0.85f), modifier = Modifier.size(28.dp))
        Spacer(Modifier.height(8.dp))
        Text(a.label, color = Color.White, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

@Composable
private fun MenuRow(icon: ImageVector, label: String, sub: String? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(26.dp))
        Spacer(Modifier.width(18.dp))
        Column {
            Text(label, color = Color.White, fontSize = 18.sp)
            if (sub != null) Text(sub, color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp)
        }
    }
}

@Composable
private fun VolumeCard(accent: Color) {
    val ctx = LocalContext.current
    val am = remember { ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVol = remember { am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var vol by remember { mutableStateOf(am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Volume", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Text((vol / maxVol * 100).toInt().toString() + "%", color = accent, fontSize = 14.sp)
        }
        Spacer(Modifier.height(6.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.10f)).padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.VolumeDown, contentDescription = null, tint = Color.White.copy(alpha = 0.8f))
            SeekBar(
                positionProvider = { vol },
                max = maxVol.toFloat(),
                onSeek = {
                    vol = it
                    am.setStreamVolume(AudioManager.STREAM_MUSIC, it.toInt(), 0)
                },
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp)
            )
            Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = Color.White.copy(alpha = 0.8f))
        }
    }
}

// ------------------------------------------------------------ popup menu (opens from the three dots)

// each part of the popup shows up a little after the one before: it rises, fades in and sharpens
@Composable
private fun PopItem(i: Int, open: Float, content: @Composable () -> Unit) {
    val p = ((open - 0.10f - i * 0.08f) / 0.45f).coerceIn(0f, 1f)
    Box(
        Modifier
            .graphicsLayer {
                alpha = p
                translationY = (1f - p) * 26f
            }
            .then(if (p < 0.97f && !Opts.lite) Modifier.blur(((1f - p) * 8f).dp) else Modifier)
    ) { content() }
}

@Composable
private fun PopRow(icon: ImageVector, label: String, sub: String? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Column {
            Text(label, color = Color.White, fontSize = 16.sp)
            if (sub != null) Text(sub, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun PlayerMenuSheet(
    s: AppState,
    song: Song,
    onDismiss: () -> Unit,
    onAdd: () -> Unit,
    onSleep: () -> Unit,
    onQueue: () -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val appScope = remember {
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Main)
    }
    var visible by remember { mutableStateOf(false) }
    var details by remember { mutableStateOf(false) }
    var tempoOpen by remember { mutableStateOf(false) }
    VolPrefs.init(ctx.applicationContext)
    LaunchedEffect(Unit) { visible = true }
    val close: () -> Unit = {
        scope.launch {
            visible = false
            delay(230)
            onDismiss()
        }
    }
    BackHandler { close() }
    fun toast(t: String) = Toast.makeText(ctx, t, Toast.LENGTH_SHORT).show()
    val liked = s.isLiked(song)
    val actions = listOf(
        MenuAction(Icons.Rounded.Bedtime, "Sleep timer", s.sleepLeft > 0) { close(); onSleep() },
        MenuAction(Icons.Rounded.Radio, "Start radio", false) {
            close()
            toast("Starting radio")
            appScope.launch {
                try {
                    val rel = try {
                        Engine.related(song.url)
                    } catch (e: Exception) {
                        emptyList()
                    }
                    val r = if (rel.size >= 5) rel else Engine.search(song.artist + " " + song.title)
                    s.replaceQueue(listOf(song) + r.filter { it.id != song.id })
                    s.radio = true
                    toast("Radio ready")
                } catch (e: Exception) {
                    toast("Radio failed, check your connection")
                }
            }
        },
        MenuAction(if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, if (liked) "Unlike" else "Like", liked) {
            s.toggleLike(song)
        },
        MenuAction(Icons.Rounded.PlaylistAdd, "Add to playlist", false) { close(); onAdd() },
        MenuAction(Icons.Rounded.ContentCopy, "Copy link", false) {
            val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("link", song.url))
            toast("Link copied")
        },
        MenuAction(Icons.Rounded.QueueMusic, "Queue", false) { close(); onQueue() },
        MenuAction(Icons.Rounded.Share, "Share", false) {
            val i = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, song.title + " - " + song.artist + "\n" + song.url)
            }
            ctx.startActivity(Intent.createChooser(i, null))
        },
        MenuAction(Icons.Rounded.Subtitles, "Lyrics", false) { close(); Pages.show("lyrics") },
        MenuAction(Icons.Rounded.DirectionsCar, "Car mode", false) { close(); Pages.show("car") }
    )
    val cfg = LocalConfiguration.current
    val maxH = (cfg.screenHeightDp * 0.80f).dp
    val popW = minOf(cfg.screenWidthDp - 24, 290).dp
    val open = remember { Animatable(0f) }
    LaunchedEffect(visible) {
        if (visible) {
            open.animateTo(1f, spring(dampingRatio = 0.70f, stiffness = 250f))
        } else {
            open.animateTo(0f, tween(200, easing = FastOutSlowInEasing))
        }
    }
    val o = open.value
    val openHalf: () -> Unit = {
        PlayerStage.half = true
        close()
    }
    val latestOpenHalf by rememberUpdatedState(openHalf)
    val swipeConn = remember {
        object : NestedScrollConnection {
            var acc = 0f
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y < 0f) {
                    acc += -available.y
                    if (acc > 100f) {
                        acc = 0f
                        latestOpenHalf()
                    }
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                acc = 0f
                return Velocity.Zero
            }
        }
    }
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = o.coerceIn(0f, 1f) }
                .background(Color.Black.copy(alpha = 0.16f))
                .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { close() }
        )
        // a card that grows out of the three dots button: it opens down from it, or up when the button is low on the screen
        val anchor = MenuAnchor.rect
        val dens = LocalDensity.current
        val screenW = with(dens) { cfg.screenWidthDp.dp.toPx() }
        val screenH = with(dens) { cfg.screenHeightDp.dp.toPx() }
        val popWpx = with(dens) { popW.toPx() }
        val gap = with(dens) { 8.dp.toPx() }
        val edge = with(dens) { 12.dp.toPx() }
        val down = anchor == null || anchor.center.y < screenH * 0.5f
        var cardH by remember { mutableStateOf(0) }
        val cardLeft = if (anchor != null) {
            (anchor.right + gap).coerceAtMost(screenW - edge) - popWpx
        } else {
            screenW - edge - popWpx
        }
        val cardTop = if (anchor == null) {
            with(dens) { 62.dp.toPx() }
        } else if (down) {
            anchor.bottom + gap
        } else {
            (anchor.top - gap - cardH).coerceAtLeast(edge)
        }
        val originX = (((anchor?.center?.x ?: screenW) - cardLeft) / popWpx).coerceIn(0f, 1f)
        val originY = if (down) 0f else 1f
        val roomDp = if (anchor == null || down) maxH else minOf(maxH, with(dens) { ((anchor.top - gap - edge) / density).dp })
        val bd = LocalBackdrop.current
        // menu style: 0 = Liquid glass, 1 = Blur, 2 = Material You (Lite mode with the M3 look always uses Material You)
        val ms = if (Dec9Prefs.m3()) 2 else Dec9Prefs.menuStyle
        val menuCs = rememberM3(rememberArtColor(song))
        val glassOk = ms == 0 && Build.VERSION.SDK_INT >= 33 && !Opts.lite && bd != null && bd.enabled && bd.size.width > 0
        val scroll = rememberScrollState()
        val cardShape = RoundedCornerShape(32.dp)
        val cardContent: @Composable () -> Unit = {
            Column(Modifier.fillMaxWidth().background(if (ms == 2) Color.Transparent else Color.Black.copy(alpha = 0.22f))) {
                // swipe up on this handle, or on the menu, to open the half lyrics view
                Box(
                    Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            var acc = 0f
                            detectVerticalDragGestures(
                                onDragStart = { acc = 0f },
                                onDragEnd = { if (acc < -50f) latestOpenHalf() },
                                onVerticalDrag = { _, dy -> acc += dy }
                            )
                        }
                        .padding(top = 10.dp, bottom = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(Modifier.width(40.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.35f)))
                }
                Column(
                    Modifier
                        .fillMaxWidth()
                        .graphicsLayer(alpha = 0.99f)
                        .drawWithContent {
                            drawContent()
                            // a soft fade (never a hard cut) when the menu is taller than the room it has
                            if (scroll.canScrollForward) {
                                val f = 28.dp.toPx()
                                drawRect(
                                    brush = Brush.verticalGradient(0f to Color.Black, 1f to Color.Transparent, startY = size.height - f, endY = size.height),
                                    blendMode = BlendMode.DstIn
                                )
                            }
                        }
                        .nestedScroll(swipeConn)
                        .verticalScroll(scroll)
                        .padding(start = 14.dp, end = 14.dp, bottom = 12.dp)
                ) {
            val isDown = DownloadStore.isDownloaded(song)
            val dlProg = DownloadStore.progress[song.id]
            fun act(label: String) = actions.first { it.label == label }.run
            IosMenuBody(
                s, song, o, VolPrefs.showMenu, { VolumeCard(s.accent) }, liked, isDown, dlProg,
                onDownload = {
                    if (isDown) {
                        DownloadStore.remove(ctx, song)
                        toast("Download removed")
                    } else if (dlProg == null) {
                        DownloadStore.start(ctx, song)
                        toast("Downloading")
                    }
                },
                onLike = actions.first { it.label == "Like" || it.label == "Unlike" }.run,
                onShare = act("Share"),
                library = listOf(
                    IosItem(Icons.Rounded.PlaylistAdd, "Add to playlist", null, act("Add to playlist")),
                    IosItem(Icons.Rounded.QueueMusic, "Queue", null, act("Queue")),
                    IosItem(Icons.Rounded.Radio, "Start radio", null, act("Start radio")),
                    IosItem(Icons.Rounded.Bedtime, "Sleep timer", null, act("Sleep timer"))
                ),
                more = listOf(
                    IosItem(Icons.Rounded.Subtitles, "Lyrics", null, act("Lyrics")),
                    IosItem(Icons.Rounded.DirectionsCar, "Car mode", null, act("Car mode")),
                    IosItem(Icons.Rounded.Person, "View artist", song.artist) { Pages.openCollection(song.artist, "", 3) },
                    IosItem(Icons.Rounded.ContentCopy, "Copy link", null, act("Copy link"))
                ),
                tools = listOf(
                    IosItem(Icons.Rounded.Info, "Details", null) { details = true },
                    IosItem(Icons.Rounded.Equalizer, "Equalizer", null) { Pages.show("eq") },
                    IosItem(Icons.Rounded.Speed, "Tempo and Pitch", "x" + "%.2f".format(s.tempo) + "  •  x" + "%.2f".format(s.pitch)) { tempoOpen = true }
                )
            )
                }
            }
        }
        Box(
            Modifier
                .offset { IntOffset(cardLeft.roundToInt().coerceAtLeast(0), cardTop.roundToInt().coerceAtLeast(0)) }
                .width(popW)
                .heightIn(max = roomDp)
                .onSizeChanged { cardH = it.height }
                .graphicsLayer {
                    // the card grows out of the three dots: small and round at first, then it opens to its full size
                    // a liquid blob: it wobbles a little wider and flatter while it stretches open
                    val wob = kotlin.math.sin(o.coerceIn(0f, 1f) * Math.PI.toFloat())
                    scaleX = (0.12f + 0.88f * o) * (1f + 0.05f * wob)
                    scaleY = (0.06f + 0.94f * (o * 1.04f)) * (1f - 0.03f * wob)
                    alpha = (o * 2.4f).coerceIn(0f, 1f)
                    transformOrigin = TransformOrigin(originX, originY)
                    shadowElevation = 24.dp.toPx() * o.coerceIn(0f, 1f)
                    shape = cardShape
                    clip = false
                }
                .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { }
        ) {
            if (glassOk && bd != null && Build.VERSION.SDK_INT >= 33) {
                // real liquid glass: the player behind the card is bent at the edges and blurred inside
                LiquidGlassImpl(bd, Modifier.fillMaxWidth(), 32.dp) { cardContent() }
            } else if (ms == 2) {
                // Material You: a solid tonal card in the colors of the song, nothing heavy to draw
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(menuCs.surfaceContainerHigh)
                        .border(0.8.dp, menuCs.outlineVariant.copy(alpha = 0.6f), cardShape)
                ) { cardContent() }
            } else if (ms == 1) {
                // Blur: a light frosted card (one small blur, no shader)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .frosted(cardShape, Color(0xFF1C1C20).copy(alpha = 0.55f), 1.2f, base = Color(0xFF1C1C20).copy(alpha = 0.96f))
                        .border(0.8.dp, Color.White.copy(alpha = 0.16f), cardShape)
                ) { cardContent() }
            } else {
                // weak phones: a plain dark card, no blur, no shader
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(Night.copy(alpha = if (Opts.lite) 1f else 0.88f))
                        .border(0.8.dp, Color.White.copy(alpha = 0.14f), cardShape)
                ) { cardContent() }
            }
        }
    }
    GlassSpeedMenu(s, tempoOpen, null) { tempoOpen = false }
    if (details) {
        LaunchedEffect(Unit) {
            Pages.show("details", song)
            details = false
        }
    }
}

object MiniStyle {
    var gradient by mutableStateOf(true)
    var pill by mutableStateOf(false)
    private var loaded = false
    fun init(ctx: android.content.Context) {
        if (loaded) return
        loaded = true
        gradient = ctx.getSharedPreferences("prismwave", 0).getBoolean("miniGradient", true)
        pill = ctx.getSharedPreferences("prismwave", 0).getBoolean("miniPill", false)
    }
    fun setPill(ctx: android.content.Context, v: Boolean) {
        pill = v
        ctx.getSharedPreferences("prismwave", 0).edit().putBoolean("miniPill", v).apply()
    }
    fun set(ctx: android.content.Context, v: Boolean) {
        gradient = v
        ctx.getSharedPreferences("prismwave", 0).edit().putBoolean("miniGradient", v).apply()
    }
}

// the mini player: a gradient of the cover colors, or the blur glass
@Composable
private fun MiniShell(
    alpha: Float,
    art: Color,
    modifier: Modifier,
    radius: androidx.compose.ui.unit.Dp,
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit
) {
    if (MiniStyle.gradient) {
        val c by animateColorAsState(art, tween(700), label = "miniArt")
        Box(
            modifier
                .glowRing(c, radius)
                .clip(RoundedCornerShape(radius))
                .background(Brush.horizontalGradient(listOf(lerp(Night, c, 0.62f), lerp(Night, c, 0.30f)))),
            content = content
        )
    } else {
        Glass(alpha, modifier, RoundedCornerShape(radius), content = content)
    }
}


// ------------------------------------------------------------ new player styles: Aurora and Poster

@Composable
private fun PlayerBottomIcons(s: AppState, onAdd: () -> Unit, onSleep: () -> Unit) {
    if (IconStyle.apple) {
        AppleBottomIcons(s, onAdd, onSleep)
        return
    }
    val glowArt = s.current?.let { rememberArtColor(it) } ?: Color.White
    Row(
        Modifier.fillMaxWidth().controlGlow(glowArt),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        PlayerIcon(Icons.Rounded.Shuffle, if (s.shuffle) s.accent else Color.White.copy(alpha = 0.7f)) { s.shuffle = !s.shuffle }
        PlayerIcon(Icons.Rounded.Add, Color.White.copy(alpha = 0.7f)) { onAdd() }
        PlayerIcon(Icons.Rounded.Subtitles, Color.White.copy(alpha = 0.7f)) { Pages.show("lyrics") }
        PlayerIcon(Icons.Rounded.Bedtime, if (s.sleepLeft > 0) s.accent else Color.White.copy(alpha = 0.7f)) { onSleep() }
        PlayerIcon(Icons.Rounded.Repeat, if (s.repeat) s.accent else Color.White.copy(alpha = 0.7f)) { s.repeat = !s.repeat }
    }
}

/** Aurora: two slowly turning blurred copies of the cover as the background, a breathing glow behind a big cover */
@Composable
private fun AuroraBody(s: AppState, song: Song, onMenu: () -> Unit, onAdd: () -> Unit, onSleep: () -> Unit) {
    val art = rememberArtColor(song)
    val total = song.seconds.coerceAtLeast(1).toFloat()
    val still = s.batterySaver || s.reduceMotion
    val inf = androidx.compose.animation.core.rememberInfiniteTransition(label = "aurora")
    val rot by inf.animateFloat(
        0f, 360f,
        androidx.compose.animation.core.infiniteRepeatable(tween(70000, easing = androidx.compose.animation.core.LinearEasing)),
        label = "aRot"
    )
    val breathe by inf.animateFloat(
        0.96f, 1.08f,
        androidx.compose.animation.core.infiniteRepeatable(tween(3800, easing = FastOutSlowInEasing), androidx.compose.animation.core.RepeatMode.Reverse),
        label = "aBreathe"
    )
    val coverScale by animateFloatAsState(
        if (s.playing) 1f else 0.9f,
        spring(dampingRatio = 0.6f, stiffness = 260f),
        label = "aCover"
    )
    Box(Modifier.fillMaxSize().background(Night)) {
        if (!s.batterySaver) {
            Cover(
                song,
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        rotationZ = if (still) 0f else rot
                        scaleX = 2.3f
                        scaleY = 2.3f
                        alpha = 0.9f
                    }
                    .blur(70.dp),
                0.dp, 90.sp, quality = 300
            )
            Cover(
                song,
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        rotationZ = if (still) 0f else -rot * 0.7f
                        scaleX = 1.7f
                        scaleY = 1.7f
                        translationX = 160f
                        alpha = 0.45f
                    }
                    .blur(90.dp),
                0.dp, 90.sp, quality = 300
            )
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.25f), Color.Black.copy(alpha = 0.40f), Color.Black.copy(alpha = 0.72f)))
            )
        )
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier
                    .padding(top = 10.dp, bottom = 20.dp)
                    .width(44.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.White.copy(alpha = 0.45f))
                    .clickable { s.showPlayer = false }
            )
            Box(Modifier.fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .fillMaxSize(0.86f)
                        .graphicsLayer {
                            val b = if (s.playing && !still) breathe else 1f
                            scaleX = b * 1.12f
                            scaleY = b * 1.12f
                            alpha = 0.55f
                        }
                        .clip(RoundedCornerShape(40.dp))
                        .background(lerp(art, Color.White, 0.15f))
                        .blur(36.dp)
                )
                Box(
                    Modifier
                        .fillMaxSize(0.88f)
                        .shareCover()
                        .graphicsLayer {
                            scaleX = coverScale
                            scaleY = coverScale
                            alpha = if (FlightState.busy) 0f else 1f
                        }
                        .shadow(24.dp, RoundedCornerShape(32.dp), ambientColor = art, spotColor = art)
                        .clip(RoundedCornerShape(32.dp))
                ) {
                    TransitionCover(s, song, Modifier.fillMaxSize(), 32.dp, 96.sp, 1000)
                }
            }
            Spacer(Modifier.height(24.dp))
            TitleRow(s, song, 24.sp, 19.sp, true, onMenu)
            Spacer(Modifier.weight(1f))
            StyledSeekBar(s, total, lerp(art, Color.White, 0.6f))
            TimeLabels(s, total)
            Spacer(Modifier.weight(1f))
            TransportRow(s, 44.dp, 78.dp, true)
            Spacer(Modifier.weight(1f))
            PlayerBottomIcons(s, onAdd, onSleep)
            Spacer(Modifier.height(10.dp))
        }
    }
}

/** Poster: a full-bleed cover that melts into the background, with a huge title like a record poster */
@Composable
private fun PosterBody(s: AppState, song: Song, onMenu: () -> Unit, onAdd: () -> Unit, onSleep: () -> Unit) {
    val art = rememberArtColor(song)
    val total = song.seconds.coerceAtLeast(1).toFloat()
    val bg = lerp(art, Night, 0.80f)
    Box(Modifier.fillMaxSize().background(bg)) {
        TransitionCover(
            s, song,
            Modifier.fillMaxWidth().fillMaxHeight(0.74f).graphicsLayer { alpha = if (FlightState.busy) 0f else 1f },
            0.dp, 96.sp, 1000
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.Transparent,
                    0.34f to Color.Transparent,
                    0.62f to bg.copy(alpha = 0.80f),
                    0.78f to bg
                )
            )
        )
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 26.dp)
        ) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .padding(top = 10.dp)
                        .width(44.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.White.copy(alpha = 0.55f))
                        .clickable { s.showPlayer = false }
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                song.title,
                color = Color.White,
                fontFamily = PrismFont,
                fontSize = 38.sp,
                lineHeight = 42.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            Text(
                song.artist,
                color = lerp(art, Color.White, 0.65f),
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(16.dp))
            StyledSeekBar(s, total, lerp(art, Color.White, 0.6f))
            TimeLabels(s, total)
            Spacer(Modifier.height(8.dp))
            TransportRow(s, 40.dp, 70.dp, true)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                PlayerIcon(Icons.Rounded.Shuffle, if (s.shuffle) s.accent else Color.White.copy(alpha = 0.7f)) { s.shuffle = !s.shuffle }
                PlayerIcon(Icons.Rounded.Subtitles, Color.White.copy(alpha = 0.7f)) { Pages.show("lyrics") }
                PlayerIcon(Icons.Rounded.MoreHoriz, Color.White.copy(alpha = 0.7f)) { onMenu() }
                PlayerIcon(Icons.Rounded.Repeat, if (s.repeat) s.accent else Color.White.copy(alpha = 0.7f)) { s.repeat = !s.repeat }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}


/** The album cover, blurred, filling the screen (no glow): used behind the Album and Vinyl players. */
/** The blurred backdrop of the player and the lyrics: the blurred video in video mode, the blurred cover otherwise. */
@Composable
fun PlayerBackdrop(s: AppState, song: Song) {
    if (VideoSync.showVideo(song) && !Opts.lite) {
        Box(Modifier.fillMaxSize().background(Night)) {
            VideoStage(s, song, Modifier.fillMaxSize().blur(44.dp), low = true)
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.28f),
                        0.55f to Color.Black.copy(alpha = 0.38f),
                        1f to Color.Black.copy(alpha = 0.62f)
                    )
                )
            )
        }
    } else {
        CoverBlurBackdrop(song)
    }
}

@Composable
fun CoverBlurBackdrop(song: Song) {
    Box(Modifier.fillMaxSize().background(Night)) {
        androidx.compose.animation.Crossfade(song, animationSpec = tween(if (Opts.lite) 0 else 900), label = "coverBlurBack") { sg ->
            Cover(
                sg,
                if (Opts.lite) Modifier.fillMaxSize() else Modifier.fillMaxSize().blur(60.dp),
                0.dp, 120.sp, quality = if (Opts.lite) 200 else 500
            )
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.28f),
                    0.55f to Color.Black.copy(alpha = 0.38f),
                    1f to Color.Black.copy(alpha = 0.62f)
                )
            )
        )
    }
}

/** Ambient: the cover colours the whole screen, controls float on one soft glass sheet */
@Composable
private fun AmbientBody(s: AppState, song: Song, onMenu: () -> Unit, onQueue: () -> Unit) {
    val art = rememberArtColor(song)
    val tint by animateColorAsState(art, tween(if (Opts.lite) 0 else 900), label = "amb")
    val scale by animateFloatAsState(if (s.playing) 1f else 0.92f, spring(dampingRatio = 0.7f, stiffness = 220f), label = "ambCover")
    val total = song.seconds.coerceAtLeast(1).toFloat()
    val cover = RoundedCornerShape(28.dp)
    val sheet = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp)
    Box(Modifier.fillMaxSize()) {
        PlayerBackdrop(s, song)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(tint.copy(alpha = 0.35f), Color.Transparent, lerp(tint, Color.Black, 0.6f).copy(alpha = 0.6f)))))
        Column(Modifier.fillMaxSize().statusBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.padding(top = 10.dp).width(44.dp).height(5.dp).clip(RoundedCornerShape(3.dp))
                .background(Color.White.copy(alpha = 0.45f)).clickable { s.showPlayer = false })
            Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 34.dp, vertical = 16.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.aspectRatio(1f).shareCover().graphicsLayer {
                    scaleX = scale; scaleY = scale
                    alpha = if (FlightState.busy) 0f else 1f
                }.shadow(30.dp, cover, ambientColor = tint, spotColor = tint)) {
                    if (VideoSync.showVideo(song)) VideoStage(s, song, Modifier.fillMaxSize().clip(cover))
                    else TransitionCover(s, song, Modifier.fillMaxSize(), 28.dp, 96.sp, 1000)
                }
            }
            Column(Modifier.fillMaxWidth().clip(sheet)
                .background(Color.White.copy(alpha = 0.08f))
                .border(1.dp, Color.White.copy(alpha = 0.14f), sheet)
                .navigationBarsPadding().padding(horizontal = 28.dp, vertical = 18.dp)) {
                TitleRow(s, song, 24.sp, 17.sp, true, onMenu)
                Spacer(Modifier.height(14.dp))
                StyledSeekBar(s, total, lerp(tint, Color.White, 0.6f))
                TimeLabels(s, total)
                Spacer(Modifier.height(8.dp))
                TransportRow(s, 44.dp, 76.dp)
                Spacer(Modifier.height(10.dp))
                VolumeRow()
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    PlayerIcon(Icons.Rounded.Subtitles, Color.White.copy(alpha = 0.8f)) { Pages.show("lyrics") }
                    PlayerIcon(Icons.AutoMirrored.Rounded.QueueMusic, Color.White.copy(alpha = 0.8f)) { onQueue() }
                }
            }
        }
    }
}
