package com.prismwave.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// remembers what was found for an artist, so scrolling back and forth never searches again
private object ExtrasCache {
    val videos = HashMap<String, List<Song>>()
    val clips = HashMap<String, List<Song>>()
    val more = HashMap<String, List<Song>>()
}

/**
 * The bottom of a playlist page, like Apple Music: Music Videos, Live and Clips, and More by the artist
 * (the artist who appears most in the playlist). Found with a YouTube Music search.
 */
@Composable
fun ArtistExtras(s: AppState, songs: List<Song>) {
    val artist = remember(songs.size) {
        songs.groupingBy { it.artist }.eachCount().maxByOrNull { it.value }?.key ?: ""
    }
    if (artist.isBlank() || artist == "Unknown" || Opts.offline) return
    var videos by remember(artist) { mutableStateOf(ExtrasCache.videos[artist] ?: emptyList()) }
    var clips by remember(artist) { mutableStateOf(ExtrasCache.clips[artist] ?: emptyList()) }
    var more by remember(artist) { mutableStateOf(ExtrasCache.more[artist] ?: emptyList()) }
    LaunchedEffect(artist) {
        val have = songs.map { it.id }.toSet()
        fun pick(list: List<Hit>, strict: Boolean): List<Song> {
            val all = list.mapNotNull { it.song }.filter { it.id !in have }
            val mine = all.filter { it.artist.contains(artist, true) || artist.contains(it.artist, true) }
            return (if (strict && mine.size >= 3) mine else all).distinctBy { it.id }.take(12)
        }
        if (videos.isEmpty()) {
            try {
                videos = pick(Engine.searchHits(artist, 2), true)
                ExtrasCache.videos[artist] = videos
            } catch (e: Exception) {
            }
        }
        if (clips.isEmpty()) {
            try {
                val v = pick(Engine.searchHits(artist + " live", 2), false).filter { c -> videos.none { it.id == c.id } }
                clips = v
                ExtrasCache.clips[artist] = v
            } catch (e: Exception) {
            }
        }
        if (more.isEmpty()) {
            try {
                more = pick(Engine.searchHits(artist, 1), true)
                ExtrasCache.more[artist] = more
            } catch (e: Exception) {
            }
        }
    }
    Column(Modifier.padding(top = 18.dp)) {
        if (videos.isNotEmpty()) {
            ExtrasTitle("Music Videos")
            VideoRow(s, videos)
        }
        if (clips.isNotEmpty()) {
            ExtrasTitle("Live and clips")
            VideoRow(s, clips)
        }
        if (more.isNotEmpty()) {
            ExtrasTitle("More by $artist")
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(more, key = { it.id }) { sg ->
                    Column(Modifier.width(140.dp).clickable { s.play(sg, more) }) {
                        Cover(sg, Modifier.size(140.dp), 14.dp, 28.sp)
                        Text(
                            sg.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp)
                        )
                        Text(sg.artist, color = TextDim, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun ExtrasTitle(text: String) {
    Text(
        text, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 20.dp, top = 14.dp, bottom = 10.dp)
    )
}

@Composable
private fun VideoRow(s: AppState, list: List<Song>) {
    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(list, key = { it.id }) { sg ->
            Column(
                Modifier.width(250.dp).clickable {
                    VideoSync.wantVideo = true
                    s.play(sg, list)
                }
            ) {
                Box(Modifier.width(250.dp).height(141.dp)) {
                    Cover(sg, Modifier.width(250.dp).height(141.dp), 14.dp, 28.sp)
                    Box(
                        Modifier.align(Alignment.BottomStart).padding(8.dp).size(30.dp)
                            .background(Color.Black.copy(alpha = 0.5f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp)) }
                }
                Text(
                    sg.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp)
                )
                Text(sg.artist, color = TextDim, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
    Spacer(Modifier.height(4.dp))
}
