package com.prismwave.app

import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clipToBounds
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.toArgb
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.zIndex
import kotlinx.coroutines.launch
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ------------------------------------------------------------ pinned header with a fading blur

// height of the Home / Search / Library header row (12 dp padding, 58 dp badge, 12 dp padding)
val PinnedHeaderHeight = 82.dp

// the header stays on top while Home, Search and the Library main page scroll under it
fun headerShown(s: AppState): Boolean =
    s.screen == Screen.Home ||
        s.screen == Screen.Search ||
        (s.screen == Screen.Library && s.openPlaylist == null && s.libraryOpen == null)

// scrolling down hides the header, scrolling back up shows it again
object HeaderScroll {
    var hidden by androidx.compose.runtime.mutableStateOf(false)
    val connection = object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
        override fun onPreScroll(
            available: Offset,
            source: androidx.compose.ui.input.nestedscroll.NestedScrollSource
        ): Offset {
            if (available.y < -6f) hidden = true else if (available.y > 6f) hidden = false
            return Offset.Zero
        }
    }
}

@Composable
fun PinnedHeader(s: AppState) {
    val top = statusTop()
    LaunchedEffect(s.screen) { HeaderScroll.hidden = false }
    val p by androidx.compose.animation.core.animateFloatAsState(
        if (HeaderScroll.hidden) 1f else 0f,
        androidx.compose.animation.core.tween(280, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        label = "hdrHide"
    )
    val total = top + PinnedHeaderHeight + 28.dp
    Box(
        Modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationY = -total.toPx() * p
                alpha = 1f - p
            }
    ) {
        FadeBlurBar(total)
        Column(Modifier.padding(top = top)) { Header(s) }
    }
}

// a blurred copy of the screen that is strong at the top and fades to nothing at the bottom
@Composable
fun FadeBlurBar(height: Dp, modifier: Modifier = Modifier) {
    val backdrop = LocalBackdrop.current
    val useBlur = backdrop != null && backdrop.enabled && Build.VERSION.SDK_INT >= 31 && Opts.statusBlur
    val blurLayer = rememberGraphicsLayer()
    var pos by remember { mutableStateOf(Offset.Zero) }
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .onGloballyPositioned { pos = it.positionInRoot() }
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                if (useBlur && backdrop != null && backdrop.size.width > 0) {
                    // same trick as the glass bars: blur a quarter-size copy and scale it back up
                    val k = 0.25f
                    val r = (backdrop.radius * 0.5f * k).coerceAtLeast(1f)
                    blurLayer.renderEffect = BlurEffect(r, r, TileMode.Clamp)
                    blurLayer.clip = true
                    blurLayer.record(
                        this, layoutDirection,
                        IntSize((size.width * k).toInt().coerceAtLeast(1), (size.height * k).toInt().coerceAtLeast(1))
                    ) {
                        scale(k, k, Offset.Zero) { translate(-pos.x, -pos.y) { drawLayer(backdrop.layer) } }
                    }
                    scale(1f / k, 1f / k, Offset.Zero) { drawLayer(blurLayer) }
                    drawRect(Night.copy(alpha = 0.40f))
                } else {
                    drawRect(Night.copy(alpha = 0.80f))
                }
                // fade the whole thing out towards the bottom
                drawRect(
                    Brush.verticalGradient(0f to Color.Black, 0.6f to Color.Black, 1f to Color.Transparent),
                    blendMode = BlendMode.DstIn
                )
            }
    )
}

// ------------------------------------------------------------ playlist page, ArchiveTune style

@Composable
private fun PlainCircle(icon: ImageVector, onClick: () -> Unit) {
    Box(
        Modifier
            .bounceClick(onClick)
            .size(46.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.30f)),
        contentAlignment = Alignment.Center
    ) { Icon(icon, contentDescription = null, tint = Color.White) }
}

@Composable
private fun RoundAction(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier
            .bounceClick(onClick)
            .size(54.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center
    ) { content() }
}

// slides (and fades / scales) its content in once, with a delay, used by the playlist page
@Composable
private fun PlEnter(
    delayMs: Int,
    dx: Float,
    dy: Float,
    scaleFrom: Float = 1f,
    content: @Composable () -> Unit
) {
    val p = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(delayMs.toLong())
        p.animateTo(1f, androidx.compose.animation.core.tween(560, easing = androidx.compose.animation.core.FastOutSlowInEasing))
    }
    Box(
        Modifier.graphicsLayer {
            val k = 1f - p.value
            translationX = dx * k * density
            translationY = dy * k * density
            alpha = p.value
            val sc = scaleFrom + (1f - scaleFrom) * p.value
            scaleX = sc
            scaleY = sc
        }
    ) { content() }
}

/** one layer of the progressive blur: a blurred copy of the cover that fades in between [from] and [to] (0..1 of the height) */
@Composable
private fun BlurBand(song: Song, radius: androidx.compose.ui.unit.Dp, from: Float, to: Float) {
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(
                    Brush.verticalGradient(0f to Color.Transparent, from to Color.Transparent, to to Color.Black, 1f to Color.Black),
                    blendMode = BlendMode.DstIn
                )
            }
    ) {
        Cover(song, Modifier.fillMaxSize().blur(radius), 0.dp, 120.sp, quality = 500)
    }
}

@Composable
fun PlaylistScreen2(s: AppState, id: String) {
    DisposableEffect(id) { onDispose { PlaylistEdit.on = false } }; if (!PlaylistEdit.on) { PlaylistScreen3(s, id); return }
    val pl = s.playlists.find { it.id == id }
    if (pl == null) {
        LaunchedEffect(Unit) { s.openPlaylist = null }
        return
    }
    val ctx = LocalContext.current
    var unlocked by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    val first = pl.songs.firstOrNull()
    val art = if (first != null) rememberArtColor(first) else s.accent
    // the page takes the vibrant color of the first song's cover (a dark rich brown for a brown cover)
    val vib = remember(art) {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(art.toArgb(), hsv)
        hsv[1] = (hsv[1] * 1.25f + 0.15f).coerceIn(0.45f, 0.9f)
        hsv[2] = 0.36f
        Color(android.graphics.Color.HSVToColor(hsv))
    }
    val bg by animateColorAsState(vib, tween(600), label = "plbg")
    val allDown = pl.songs.isNotEmpty() && pl.songs.all { DownloadStore.isDownloaded(it) }
    val busy = pl.songs.any { DownloadStore.progress.containsKey(it.id) }
    val statusPad = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val coverH = LocalConfiguration.current.screenWidthDp.dp * 1.12f + statusPad
    val listState = rememberLazyListState()
    val dragScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val songsNow by rememberUpdatedState(pl.songs)
    var dragKey by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(0f) }
    var movedFrom by remember { mutableStateOf<List<Song>?>(null) }
    // press and hold a song, then move your finger up or down: the song follows and the others make room
    fun dragStep() {
        val key = dragKey ?: return
        if (movedFrom === songsNow) return
        val info = listState.layoutInfo
        val me = info.visibleItemsInfo.firstOrNull { it.key == key } ?: return
        val center = me.offset + me.size / 2f + dragOffset
        val other = info.visibleItemsInfo.firstOrNull { v ->
            v.key != key && v.key is String && songsNow.any { sg -> sg.id == v.key } &&
                center > v.offset && center < v.offset + v.size
        }
        if (other != null) {
            val from = songsNow.indexOfFirst { it.id == key }
            val to = songsNow.indexOfFirst { it.id == other.key }
            if (from >= 0 && to >= 0 && from != to) {
                movedFrom = songsNow
                s.moveInPlaylist(pl.id, from, to - from)
                dragOffset += if (to > from) -other.size.toFloat() else (me.offset - other.offset).toFloat()
                return
            }
        }
        val d = when {
            center < info.viewportStartOffset + 170f -> -24f
            center > info.viewportEndOffset - 330f -> 24f
            else -> 0f
        }
        if (d != 0f) {
            dragScope.launch { listState.scrollBy(d) }
            dragOffset += d
        }
    }
    val coverHpx = with(androidx.compose.ui.platform.LocalDensity.current) { coverH.toPx() }
    // how far the page is scrolled: 0 = top, 1 = the cover is gone
    val scrollP: () -> Float = {
        if (listState.firstVisibleItemIndex > 0) 1f
        else (listState.firstVisibleItemScrollOffset / (coverHpx * 0.6f)).coerceIn(0f, 1f)
    }
    val scrollPx: () -> Float = {
        if (listState.firstVisibleItemIndex > 0) coverHpx else listState.firstVisibleItemScrollOffset.toFloat()
    }
    val showBar by remember { androidx.compose.runtime.derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > coverHpx * 0.7f } }
    val barA by androidx.compose.animation.core.animateFloatAsState(if (showBar) 1f else 0f, tween(200), label = "plbar")
    val listLayer = rememberGraphicsLayer()
    val barLayer = rememberGraphicsLayer()
    val blurBar = Build.VERSION.SDK_INT >= 31 && !Opts.lite
    var hdrAnchor by remember { mutableStateOf<Rect?>(null) }
    var barAnchor by remember { mutableStateOf<Rect?>(null) }
    Box(Modifier.fillMaxSize().background(bg)) {
        LazyColumn(
            state = listState,
            modifier = Modifier.drawWithContent {
                if (blurBar && barA > 0.01f) {
                    // keep a copy of the page so the top bar can blur what scrolls under it
                    listLayer.record(this, layoutDirection, IntSize(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1))) {
                        this@drawWithContent.drawContent()
                    }
                    drawLayer(listLayer)
                } else {
                    drawContent()
                }
            },
            contentPadding = PaddingValues(bottom = 220.dp)
        ) {
            // full screen cover, the lower part blurs smoothly into the page behind the title and buttons
            item {
                Box(Modifier.fillMaxWidth().height(coverH).clipToBounds()) {
                    if (first != null) {
                      // the cover moves up slower than the page, and blurs and takes the page color as you scroll (like Apple Music)
                      Box(Modifier.fillMaxSize().graphicsLayer { translationY = scrollPx() * 0.4f }) {
                        Cover(first, Modifier.fillMaxSize(), 0.dp, 120.sp, quality = 1000)
                        // progressive blur: the lower the cover, the blurrier, melting softly into the page
                        BlurBand(first, 10.dp, 0.50f, 0.76f)
                        BlurBand(first, 26.dp, 0.66f, 0.90f)
                        BlurBand(first, 46.dp, 0.82f, 1f)
                        if (!Opts.lite && !s.batterySaver) {
                            Box(Modifier.fillMaxSize().graphicsLayer { alpha = scrollP() }) {
                                Cover(first, Modifier.fillMaxSize().blur(38.dp), 0.dp, 120.sp, quality = 500)
                            }
                        }
                        Box(Modifier.fillMaxSize().graphicsLayer { alpha = scrollP() * 0.85f }.background(bg))
                      }
                    } else {
                        Box(Modifier.fillMaxSize().background(CardBg2))
                    }
                    // dark top for the round buttons, soft fade into the page at the bottom
                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.45f),
                                0.22f to Color.Transparent,
                                0.50f to Color.Transparent,
                                0.72f to bg.copy(alpha = 0.22f),
                                0.88f to bg.copy(alpha = 0.66f),
                                1f to bg
                            )
                        )
                    )
                    Row(
                        Modifier.fillMaxWidth().padding(top = statusPad).padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlainCircle(Icons.Rounded.ArrowBack) { s.openPlaylist = null }
                        Spacer(Modifier.weight(1f))
                        Box(Modifier.onGloballyPositioned { hdrAnchor = it.boundsInRoot() }) { PlainCircle(Icons.Rounded.MoreVert) { menu = true } }
                    }
                    Column(
                        Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        PlEnter(90, 0f, 24f) {
                            Text(
                                pl.name,
                                color = Color.White,
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 28.dp)
                            )
                        }
                        PlEnter(150, 0f, 24f) {
                            Text(
                                pl.songs.size.toString() + " songs  \u2022  " + fmt(pl.songs.sumOf { it.seconds }),
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 14.sp,
                                modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
                            )
                        }
                        // small lock on the left, big round play in the middle, small shuffle on the right (like the Apple Music page)
                        PlEnter(210, 0f, 30f) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(Modifier.size(44.dp).bounceClick { unlocked = !unlocked }, contentAlignment = Alignment.Center) {
                                    Icon(
                                        if (unlocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = if (unlocked) s.accent else Color.White.copy(alpha = 0.85f),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(Modifier.width(22.dp))
                                Box(
                                    Modifier
                                        .size(68.dp)
                                        .bounceClick { if (pl.songs.isNotEmpty()) s.play(pl.songs[0], pl.songs) }
                                        .clip(CircleShape)
                                        .background(Color.White),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.Black, modifier = Modifier.size(40.dp))
                                }
                                Spacer(Modifier.width(22.dp))
                                Box(
                                    Modifier.size(44.dp).bounceClick {
                                        if (pl.songs.isNotEmpty()) {
                                            s.shuffle = true
                                            s.play(pl.songs.random(), pl.songs)
                                        }
                                    },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(22.dp))
                                }
                            }
                        }
                    }
                }
            }
            // a rounded featured card with the first song and a download button
            if (first != null) {
                item {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White.copy(alpha = 0.10f))
                            .clickable { s.play(first, pl.songs) }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Cover(first, Modifier.size(78.dp), 12.dp, 22.sp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Start with", color = Color.White.copy(alpha = 0.55f), fontSize = 12.sp)
                            Text(first.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(pl.songs.size.toString() + " songs", color = Color.White.copy(alpha = 0.55f), fontSize = 13.sp)
                        }
                        Box(
                            Modifier
                                .size(40.dp)
                                .bounceClick {
                                    if (allDown) Toast.makeText(ctx, "All songs are downloaded", Toast.LENGTH_SHORT).show()
                                    else DownloadStore.startAll(ctx, pl.songs)
                                }
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                busy -> CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                                allDown -> Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = s.accent, modifier = Modifier.size(22.dp))
                                else -> Icon(Icons.Rounded.Download, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                            }
                        }
                    }
                }
            }
            item {
                Row(Modifier.padding(start = 20.dp, top = 14.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Songs", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(22.dp))
                }
            }
            item { Spacer(Modifier.height(14.dp)) }
            if (pl.songs.isEmpty()) {
                item {
                    Text(
                        "Empty. Open any song's menu and tap Add to playlist.",
                        color = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }
            }
            itemsIndexed(pl.songs, key = { _, sg -> sg.id }) { i, song ->
                val cur = s.current?.id == song.id
                val down = DownloadStore.isDownloaded(song)
                var rowMenu by remember { mutableStateOf(false) }
                var rowAnchor by remember { mutableStateOf<Rect?>(null) }
                val dragging = dragKey == song.id
                Column(
                    (if (dragging) {
                        Modifier.zIndex(1f).graphicsLayer {
                            translationY = dragOffset
                            scaleX = 1.03f
                            scaleY = 1.03f
                            shadowElevation = 24f
                        }
                    } else {
                        Modifier.animateItem()
                    }).padding(horizontal = 14.dp, vertical = 3.dp)
                ) {
                  PlEnter(300 + minOf(i, 8) * 45, -50f, 0f) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (cur) s.accent.copy(alpha = 0.16f) else Color.Transparent)
                            .clickable { s.play(song, pl.songs) }
                            .pointerInput(unlocked, song.id) {
                                if (unlocked) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            dragKey = song.id
                                            dragOffset = 0f
                                            movedFrom = null
                                        },
                                        onDragEnd = { dragKey = null; dragOffset = 0f; movedFrom = null },
                                        onDragCancel = { dragKey = null; dragOffset = 0f; movedFrom = null },
                                        onDrag = { change, amount ->
                                            change.consume()
                                            dragOffset += amount.y
                                            dragStep()
                                        }
                                    )
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Cover(song, Modifier.size(62.dp), 9.dp, 18.sp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                song.title,
                                color = if (cur) s.accent else Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (down) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = s.accent, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(5.dp))
                                }
                                Text(
                                    song.artist + "  \u2022  " + fmt(song.seconds),
                                    color = TextDim,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (unlocked) {
                            Icon(
                                Icons.Rounded.DragHandle,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.size(30.dp)
                            )
                        } else {
                            Icon(
                                Icons.Rounded.MoreVert,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.size(28.dp).onGloballyPositioned { rowAnchor = it.boundsInRoot() }.clickable { rowMenu = true }
                            )
                        }
                    }
                  }
                }
                SongMenuPopup(song, s, pl.id, rowMenu, rowAnchor) { rowMenu = false }
            }
            if (pl.songs.isNotEmpty()) item { ArtistExtras(s, pl.songs) }
        }
        // small title bar that fades in once the cover has scrolled away
        if (barA > 0.01f) {
            Row(
                Modifier.fillMaxWidth().graphicsLayer { alpha = barA }
                    .drawBehind {
                        if (blurBar) {
                            val r = 34.dp.toPx()
                            barLayer.renderEffect = BlurEffect(r, r, TileMode.Clamp)
                            barLayer.clip = true
                            barLayer.record(this, layoutDirection, IntSize(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1))) {
                                drawLayer(listLayer)
                            }
                            drawLayer(barLayer)
                            drawRect(bg.copy(alpha = 0.38f))
                            drawRect(Color.White.copy(alpha = 0.07f), topLeft = Offset(0f, size.height - 1.dp.toPx()), size = androidx.compose.ui.geometry.Size(size.width, 1.dp.toPx()))
                        } else {
                            drawRect(bg)
                        }
                    }
                    .padding(top = statusPad).padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlainCircle(Icons.Rounded.ArrowBack) { s.openPlaylist = null }
                Text(pl.name, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.weight(1f).padding(horizontal = 12.dp))
                Box(Modifier.onGloballyPositioned { barAnchor = it.boundsInRoot() }) { PlainCircle(Icons.Rounded.MoreVert) { menu = true } }
            }
        }
    }
    PlaylistMenuPopup(s, pl.id, menu, if (barA > 0.5f) barAnchor else hdrAnchor) { menu = false }
}
