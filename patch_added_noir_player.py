import os,re
os.chdir(os.path.dirname(os.path.abspath(__file__))+"/app/src/main/java/com/prismwave/app")
UI='''package com.prismwave.app

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*

object Noir {
    var classic by mutableStateOf(false)
    var editList by mutableStateOf(false)
}

@Composable
private fun Haze(song: Song, m: Modifier) {
    Box(m) {
        Cover(song, Modifier.fillMaxSize().graphicsLayer { scaleX = 1.6f; scaleY = 1.6f }.blur(60.dp), 0.dp, quality = 120)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(0.45f), Color.Black.copy(0.92f)))))
    }
}

@Composable
private fun Line(t: String, size: Int, m: Modifier = Modifier, dim: Boolean = false) =
    Text(t, m, color = Color.White.copy(if (dim) 0.65f else 1f), fontSize = size.sp,
        fontWeight = if (dim) FontWeight.Normal else FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)

@Composable
private fun Btn(icon: ImageVectorAlias, size: Int, fill: Color = Color.Transparent, tint: Color = Color.White, tap: () -> Unit) {
    Box(Modifier.size(size.dp).clip(CircleShape).background(fill).clickable { tap() }, Alignment.Center) {
        Icon(icon, null, Modifier.size((size * 0.55f).dp), tint = tint)
    }
}

private fun Modifier.swipeSkip(s: AppState) = pointerInput(Unit) {
    var x = 0f
    detectHorizontalDragGestures(onDragStart = { x = 0f }, onDragEnd = { if (x < -90) s.next() else if (x > 90) s.prev() }) { _, d -> x += d }
}

@Composable
fun NoirMini(s: AppState) {
    LaunchedEffect(s.showPlayer) { if (!s.showPlayer) Noir.classic = false }
    val song = s.current ?: return
    Box(Modifier.fillMaxWidth().height(68.dp).clip(RoundedCornerShape(34.dp))
        .border(1.dp, Color.White.copy(0.12f), RoundedCornerShape(34.dp))
        .swipeSkip(s).clickable { s.showPlayer = true }) {
        Haze(song, Modifier.matchParentSize())
        Row(Modifier.fillMaxSize().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(56.dp), Alignment.Center) {
                CircularProgressIndicator(progress = { if (song.seconds > 0) (s.position / song.seconds).coerceIn(0f, 1f) else 0f },
                    modifier = Modifier.fillMaxSize(), color = s.accent, strokeWidth = 2.dp)
                Cover(song, Modifier.size(46.dp), 23.dp)
            }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Line(song.title, 15); Line(song.artist, 12, dim = true) }
            Btn(if (s.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, 46, Color.White, Color.Black) { s.toggle() }
            Btn(Icons.Rounded.SkipNext, 42) { s.next() }
        }
    }
}

@Composable
fun NoirPlayer(s: AppState) {
    val song = s.current ?: return
    BackHandler(s.showPlayer) { s.showPlayer = false }
    val zoom by animateFloatAsState(if (s.playing) 1f else 0.82f, spring(0.6f, 200f), label = "z")
    var drag by remember { mutableStateOf(0f) }
    Box(Modifier.fillMaxSize().background(Color.Black).pointerInput(Unit) {
        detectVerticalDragGestures(onDragStart = { drag = 0f }, onDragEnd = { if (drag > 160) s.showPlayer = false }) { _, d -> drag += d }
    }) {
        Crossfade(song, animationSpec = tween(600), label = "bg") { Haze(it, Modifier.fillMaxSize()) }
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 28.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                Btn(Icons.Rounded.KeyboardArrowDown, 48) { s.showPlayer = false }
                Btn(Icons.Rounded.MoreHoriz, 48) { Noir.classic = true }
            }
            Spacer(Modifier.weight(1f))
            AnimatedContent(song, transitionSpec = {
                (slideInHorizontally(spring(0.8f, 300f)) { it } + fadeIn()) togetherWith (slideOutHorizontally { -it } + fadeOut())
            }, label = "art") {
                Cover(it, Modifier.fillMaxWidth().aspectRatio(1f).swipeSkip(s).graphicsLayer { scaleX = zoom; scaleY = zoom }, 32.dp, quality = 800)
            }
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Line(song.title, 26); Line(song.artist, 16, dim = true) }
                Btn(if (s.isLiked(song)) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, 48, tint = s.accent) { s.toggleLike(song) }
            }
            Slider(s.position.coerceIn(0f, song.seconds.coerceAtLeast(1).toFloat()), { s.seekTo(it) },
                valueRange = 0f..song.seconds.coerceAtLeast(1).toFloat(),
                colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = Color.White.copy(0.2f)))
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                Line(clock(s.position.toInt()), 12, dim = true); Line(clock(song.seconds), 12, dim = true)
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 20.dp), Arrangement.SpaceEvenly, Alignment.CenterVertically) {
                Btn(Icons.Rounded.SkipPrevious, 64, Color.White.copy(0.1f)) { s.prev() }
                Btn(if (s.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, 88, Color.White, Color.Black) { s.toggle() }
                Btn(Icons.Rounded.SkipNext, 64, Color.White.copy(0.1f)) { s.next() }
            }
            TextButton({ Noir.classic = true }, Modifier.align(Alignment.CenterHorizontally)) { Text("Lyrics, queue & more", color = Color.White) }
        }
    }
}

private fun clock(t: Int) = "%d:%02d".format(t / 60, t % 60)

@Composable
fun NoirPlaylist(s: AppState, id: String) {
    val pl = s.playlists.find { it.id == id } ?: return
    val first = pl.songs.firstOrNull()
    val list = rememberLazyListState()
    LazyColumn(Modifier.fillMaxSize().background(Night), list, contentPadding = PaddingValues(bottom = 180.dp)) {
        item {
            Box(Modifier.fillMaxWidth().height(430.dp)) {
                if (first != null) Haze(first, Modifier.matchParentSize().clipToBounds())
                Column(Modifier.fillMaxSize().statusBarsPadding().padding(20.dp).graphicsLayer {
                    if (list.firstVisibleItemIndex == 0) {
                        translationY = list.firstVisibleItemScrollOffset * 0.4f
                        alpha = 1f - list.firstVisibleItemScrollOffset / 900f
                    }
                }, Arrangement.Bottom, Alignment.CenterHorizontally) {
                    if (first != null) Cover(first, Modifier.size(210.dp), 28.dp, quality = 600)
                    Spacer(Modifier.height(16.dp))
                    Line(pl.name, 30)
                    Line("${pl.songs.size} songs", 13, dim = true)
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Btn(Icons.Rounded.Shuffle, 52, Color.White.copy(0.14f)) { if (pl.songs.isNotEmpty()) { val m = pl.songs.shuffled(); s.play(m.first(), m) } }
                        Btn(Icons.Rounded.PlayArrow, 72, s.accent, Color.Black) { if (first != null) s.play(first, pl.songs) }
                        Btn(Icons.Rounded.Edit, 52, Color.White.copy(0.14f)) { Noir.editList = true }
                    }
                }
            }
        }
        items(pl.songs) { SongRow(it, s, pl.songs, id) }
    }

}
'''
UI=UI.replace("ImageVectorAlias","androidx.compose.ui.graphics.vector.ImageVector")
open("NoirUi.kt","w").write(UI)
def sub(f,a,b):
    t=open(f).read(); t,c=re.subn(a,lambda m:b(m),t,count=1)
    assert c,(f,a); open(f,"w").write(t)
def top(f,name,line):
    sub(f,r"fun "+name+r"\(s: AppState(, id: String)?\) \{\n",lambda m:m[0]+"    "+line+"\n")
top("Player.kt","MiniPlayer","NoirMini(s); return")
top("Player.kt","FullPlayer","if (!Noir.classic) { NoirPlayer(s); return }")
top("Screens.kt","PlaylistScreen","DisposableEffect(id) { onDispose { Noir.editList = false } }; if (!Noir.editList) { NoirPlaylist(s, id); return }")
top("FreshUi.kt","PlaylistScreen2","DisposableEffect(id) { onDispose { Noir.editList = false } }; if (!Noir.editList) { NoirPlaylist(s, id); return }")
sub("MainActivity.kt",r"val flight = remember.*",lambda m:"val flight = false")
sub("MainActivity.kt",r"\n +CoverFlight\(s\)",lambda m:"")
print("done")
