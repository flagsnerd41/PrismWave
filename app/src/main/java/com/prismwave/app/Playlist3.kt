package com.prismwave.app

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity

object PlaylistEdit {
    var on by mutableStateOf(false)
}

@Composable
private fun RoundIcon(icon: ImageVector, size: Int, fill: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(modifier.bounceClick(onClick).size(size.dp).clip(CircleShape).background(fill), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size((size * 0.48f).dp))
    }
}

@Composable
fun PlaylistScreen3(s: AppState, id: String) {
    val pl = s.playlists.find { it.id == id }
    if (pl == null) {
        LaunchedEffect(Unit) { s.openPlaylist = null }
        return
    }
    val ctx = LocalContext.current
    DisposableEffect(id) { onDispose { PlaylistEdit.on = false } }
    // the header follows the song that is playing from this playlist
    val first = pl.songs.firstOrNull { it.id == s.current?.id } ?: pl.songs.firstOrNull()
    var dragKey by remember { mutableStateOf<String?>(null) }
    var dragY by remember { mutableStateOf(0f) }
    val rowPx = with(LocalDensity.current) { 56.6.dp.toPx() }
    val seen = HashMap<String, Int>()
    val keys = pl.songs.map { val n = seen.getOrDefault(it.id, 0); seen[it.id] = n + 1; "${it.id}#$n" }
    val liveKeys by rememberUpdatedState(keys)
    val art = if (first != null) rememberArtColor(first) else s.accent
    // a bright but readable version of the cover colour
    val target = remember(art) {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(art.toArgb(), hsv)
        hsv[1] = hsv[1].coerceIn(0.4f, 0.7f)
        hsv[2] = hsv[2].coerceIn(0.35f, 0.62f)
        Color(android.graphics.Color.HSVToColor(hsv))
    }
    val bg by androidx.compose.animation.animateColorAsState(target, androidx.compose.animation.core.tween(500), label = "bg")
    var menu by remember { mutableStateOf(false) }
    var menuAt by remember { mutableStateOf<Rect?>(null) }
    val soft = Color.White.copy(alpha = 0.14f)
    val coverH = (LocalConfiguration.current.screenWidthDp * 1.28f).dp
    Box(Modifier.fillMaxSize().background(bg)) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 190.dp)) {
            item {
                Box(Modifier.fillMaxWidth().height(coverH)) {
                    if (first != null) androidx.compose.animation.Crossfade(first, animationSpec = androidx.compose.animation.core.tween(500), label = "cover") {
                        Cover(it, Modifier.fillMaxSize(), 0.dp, 120.sp, quality = 1000)
                    }
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.5f to bg.copy(alpha = 0f), 0.92f to bg)))
                    Column(
                        Modifier.align(Alignment.BottomCenter).padding(horizontal = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(pl.name, color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 2)
                        Text("${pl.songs.size} songs", color = Color.White.copy(alpha = 0.75f), fontSize = 15.sp)
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth().padding(vertical = 18.dp), Arrangement.Center, Alignment.CenterVertically) {
                    RoundIcon(Icons.Rounded.Shuffle, 52, soft) {
                        if (pl.songs.isNotEmpty()) {
                            val m = pl.songs.shuffled()
                            s.play(m.first(), m)
                        }
                    }
                    Spacer(Modifier.width(18.dp))
                    Row(
                        Modifier.bounceClick { pl.songs.firstOrNull()?.let { s.play(it, pl.songs) } }
                            .width(180.dp).height(52.dp).clip(CircleShape).background(Color.White),
                        Arrangement.Center, Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, tint = bg)
                        Spacer(Modifier.width(6.dp))
                        Text("Play", color = bg, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(18.dp))
                    val allDown = pl.songs.isNotEmpty() && pl.songs.all { DownloadStore.isDownloaded(it) }
                    RoundIcon(if (allDown) Icons.Rounded.DownloadDone else Icons.Rounded.ArrowDownward, 52, soft) {
                        pl.songs.filter { !DownloadStore.isDownloaded(it) }.forEach { DownloadStore.start(ctx, it) }
                    }
                }
            }
            if (PlaylistEdit.on) item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Drag the handles to reorder", Modifier.weight(1f), color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp)
                    Text("Done", Modifier.clip(CircleShape).background(Color.White).clickable { PlaylistEdit.on = false }.padding(horizontal = 18.dp, vertical = 8.dp), color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }
            itemsIndexed(pl.songs, key = { i, _ -> keys[i] }) { i, song ->
                val key = keys[i]
                var songMenu by remember { mutableStateOf(false) }
                var at by remember { mutableStateOf<Rect?>(null) }
                Box(Modifier.fillMaxWidth().padding(start = 56.dp, end = 20.dp).height(0.6.dp).background(soft))
                Row(
                    Modifier.fillMaxWidth().graphicsLayer { translationY = if (dragKey == key) dragY else 0f }
                        .background(if (dragKey == key) soft else Color.Transparent).clickable(enabled = !PlaylistEdit.on) { s.play(song, pl.songs) }.padding(start = 20.dp, end = 10.dp).height(56.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.width(36.dp)) {
                        if (s.current?.id == song.id) Icon(Icons.Rounded.GraphicEq, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        else Text("${i + 1}", color = Color.White.copy(alpha = 0.6f), fontSize = 16.sp)
                    }
                    Text(song.title, Modifier.weight(1f), color = Color.White, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (PlaylistEdit.on) Box(
                        Modifier.size(48.dp).pointerInput(key) {
                            detectVerticalDragGestures(
                                onDragStart = { dragKey = key; dragY = 0f },
                                onDragEnd = { dragKey = null },
                                onDragCancel = { dragKey = null }
                            ) { change, amount ->
                                change.consume()
                                dragY += amount
                                val at0 = liveKeys.indexOf(key)
                                val step = if (dragY > rowPx / 2) 1 else if (dragY < -rowPx / 2) -1 else 0
                                if (step != 0 && at0 >= 0 && at0 + step in liveKeys.indices) {
                                    s.moveInPlaylist(id, at0, step)
                                    dragY -= step * rowPx
                                }
                            }
                        },
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Rounded.DragHandle, "Move", tint = Color.White) }
                    else Box(
                        Modifier.size(40.dp).onGloballyPositioned { at = it.boundsInRoot() }.clickable { songMenu = true },
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Rounded.MoreHoriz, null, tint = Color.White) }
                    SongMenuPopup(song, s, id, songMenu, at) { songMenu = false }
                }
            }
        }
        RoundIcon(Icons.Rounded.ArrowBack, 46, Color.Black.copy(alpha = 0.35f), Modifier.statusBarsPadding().padding(12.dp)) {
            s.openPlaylist = null
        }
        Row(
            Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(12.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.35f))
        ) {
            RoundIcon(Icons.Rounded.Share, 46, Color.Transparent) {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, pl.name + "\n" + pl.songs.joinToString("\n") { it.title + " - " + it.artist })
                }
                ctx.startActivity(Intent.createChooser(send, null))
            }
            RoundIcon(Icons.Rounded.MoreHoriz, 46, Color.Transparent, Modifier.onGloballyPositioned { menuAt = it.boundsInRoot() }) { menu = true }
        }
        PlaylistMenuPopup(s, id, menu, menuAt) { menu = false }
    }
}
