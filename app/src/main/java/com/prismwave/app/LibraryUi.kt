package com.prismwave.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private class Crate(val key: String, val name: String, val color: Color, val icon: ImageVector, val empty: String)

private val crates = listOf(
    Crate("Liked songs", "Liked songs", Color(0xFFFF5C8A), Icons.Rounded.Favorite, "Open a song's menu and tap Like."),
    Crate("Offline", "Offline", Color(0xFFFFB03A), Icons.Rounded.Download, "Open a song's menu and tap Download."),
    Crate("Cached", "Cached", Color(0xFF2FCFB5), Icons.Rounded.Sync, "Songs you play are kept here."),
    Crate("Local Files", "Local files", Color(0xFF5B8CFF), Icons.Rounded.Folder, "Tap Scan to find music on this phone."),
    Crate("My top 50", "My top 50", Color(0xFFA978FF), Icons.Rounded.TrendingUp, "Play something first."),
    Crate("History", "Recently played", Color(0xFF8E9BB8), Icons.Rounded.History, "Play something first.")
)

@Composable
private fun crateSongs(s: AppState, key: String): List<Song> = when (key) {
    "Liked songs" -> s.liked.toList()
    "Offline" -> DownloadStore.songs.toList()
    "Cached" -> remember(s.current?.id) { s.cachedSongs() }
    "Local Files" -> LocalFiles.songs.toList()
    "My top 50" -> s.topPlayed()
    "History" -> s.history.toList()
    else -> emptyList()
}

// three covers fanned out like records pulled from a crate (static, so it costs nothing while scrolling)
@Composable
private fun CoverFan(songs: List<Song>, c: Crate, size: Dp) {
    Box(Modifier.width(size * 1.7f).height(size * 1.15f), contentAlignment = Alignment.Center) {
        for (i in listOf(2, 1, 0)) {
            val side = when (i) { 1 -> -1f; 2 -> 1f; else -> 0f }
            val m = Modifier
                .offset(x = size * 0.33f * side)
                .size(if (i == 0) size else size * 0.82f)
                .graphicsLayer { rotationZ = 11f * side }
                .clip(RoundedCornerShape(size * 0.16f))
            val song = songs.getOrNull(i)
            if (song != null) {
                Cover(song, m, size * 0.16f, 14.sp)
            } else {
                Box(m.background(c.color.copy(alpha = if (i == 0) 0.9f else 0.35f)), contentAlignment = Alignment.Center) {
                    if (i == 0) Icon(c.icon, null, tint = Color.White, modifier = Modifier.size(size * 0.45f))
                }
            }
        }
    }
}

@Composable
private fun PlayDot(color: Color, icon: ImageVector, onClick: () -> Unit) {
    Box(Modifier.softClick(onClick).size(52.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = Color.Black, modifier = Modifier.size(28.dp))
    }
}

/** The Library overview: a big Liked card, then four crates. */
@Composable
fun LibraryHub(s: AppState) {
    Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val hero = crates[0]
        val liked = s.liked.toList()
        Box(
            Modifier.fillMaxWidth().height(184.dp).softClick { s.libraryOpen = hero.key }
                .clip(RoundedCornerShape(30.dp))
                .background(Brush.linearGradient(listOf(hero.color.copy(alpha = 0.75f), hero.color.copy(alpha = 0.18f))))
        ) {
            Box(Modifier.align(Alignment.CenterEnd).padding(end = 8.dp)) { CoverFan(liked, hero, 104.dp) }
            Column(Modifier.align(Alignment.BottomStart).padding(20.dp)) {
                Text(liked.size.toString(), color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.Black)
                Text(hero.name, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            }
            if (liked.isNotEmpty()) {
                Box(Modifier.align(Alignment.TopStart).padding(16.dp)) {
                    PlayDot(Color.White, Icons.Rounded.PlayArrow) { s.play(liked[0], liked) }
                }
            }
        }
        crates.subList(1, 5).chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { c ->
                    val songs = crateSongs(s, c.key)
                    Column(
                        Modifier.weight(1f).softClick { s.libraryOpen = c.key }
                            .clip(RoundedCornerShape(26.dp))
                            .background(Brush.verticalGradient(listOf(c.color.copy(alpha = 0.34f), c.color.copy(alpha = 0.08f))))
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CoverFan(songs, c, 70.dp)
                        Spacer(Modifier.height(10.dp))
                        Text(c.name, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.fillMaxWidth())
                        Text(songs.size.toString() + " songs", color = TextDim, fontSize = 13.sp, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

/** The page behind each crate. */
@Composable
fun LibraryPage(s: AppState, key: String) {
    val c = crates.firstOrNull { it.key == key } ?: crates.last()
    val songs = crateSongs(s, c.key)
    LazyColumn(contentPadding = PaddingValues(bottom = 220.dp)) {
        item {
            Column(
                Modifier.fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(c.color.copy(alpha = 0.55f), Color.Transparent)))
                    .padding(top = statusTop() + 12.dp, start = 20.dp, end = 20.dp, bottom = 8.dp)
            ) {
                RoundBtn(Icons.Rounded.ArrowBack, 0.9f, { s.libraryOpen = null })
                Box(Modifier.align(Alignment.CenterHorizontally)) { CoverFan(songs, c, 150.dp) }
                Spacer(Modifier.height(18.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(c.name, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            songs.size.toString() + " songs  •  " + songs.sumOf { it.seconds } / 60 + " min",
                            color = TextDim, fontSize = 14.sp
                        )
                    }
                    if (songs.isNotEmpty()) {
                        PlayDot(Color.White.copy(alpha = 0.85f), Icons.Rounded.Shuffle) {
                            val mix = songs.shuffled()
                            s.play(mix[0], mix)
                        }
                        Spacer(Modifier.width(10.dp))
                        PlayDot(c.color, Icons.Rounded.PlayArrow) { s.play(songs[0], songs) }
                    }
                }
            }
        }
        if (key == "Local Files") item { LocalFilesBar() }
        if (songs.isEmpty()) {
            item { Text("Nothing here yet. " + c.empty, color = TextDim, modifier = Modifier.padding(20.dp)) }
        }
        items(songs) { SongRow(it, s, songs) }
    }
}
