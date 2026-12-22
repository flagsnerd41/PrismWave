package com.prismwave.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Share
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalContext

// Normal popup menus (the iOS-style glass morph from GlassMenu.kt) instead of full menu pages.
// They only compose after the first open, so rows in long lists stay cheap.

@Composable
fun SongMenuPopup(song: Song, s: AppState, playlistId: String?, open: Boolean, anchor: Rect?, onDismiss: () -> Unit) {
    var ever by remember { mutableStateOf(false) }
    LaunchedEffect(open) { if (open) ever = true }
    if (!ever) return
    val ctx = LocalContext.current
    val liked = s.isLiked(song)
    val down = DownloadStore.isDownloaded(song)
    val items = ArrayList<GlassItem>()
    items.add(GlassItem(if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, if (liked) "Remove from liked" else "Like") {
        s.toggleLike(song)
    })
    items.add(GlassItem(Icons.Rounded.QueueMusic, "Play next") {
        s.playNext(song)
        Toast.makeText(ctx, "Plays next", Toast.LENGTH_SHORT).show()
    })
    items.add(GlassItem(Icons.Rounded.QueueMusic, "Add to queue") {
        s.addToQueue(song)
        Toast.makeText(ctx, "Added to queue", Toast.LENGTH_SHORT).show()
    })
    items.add(GlassItem(Icons.Rounded.PlaylistAdd, "Add to playlist", dividerAfter = true) { Pages.show("add", song) })
    items.add(GlassItem(Icons.Rounded.Download, if (down) "Remove download" else "Download") {
        if (down) DownloadStore.remove(ctx, song) else DownloadStore.start(ctx, song)
    })
    items.add(GlassItem(Icons.Rounded.ContentCopy, "Copy link") {
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("link", song.url))
        Toast.makeText(ctx, "Link copied", Toast.LENGTH_SHORT).show()
    })
    items.add(GlassItem(Icons.Rounded.Share, "Share", dividerAfter = playlistId != null) {
        val i = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, song.title + " - " + song.artist + "\n" + song.url)
        }
        ctx.startActivity(Intent.createChooser(i, null))
    })
    if (playlistId != null) {
        items.add(GlassItem(Icons.Rounded.Delete, "Remove from playlist") { s.removeFromPlaylist(playlistId, song.id) })
    }
    GlassMorphMenu(open, anchor, items, onDismiss)
}

@Composable
fun PlaylistMenuPopup(s: AppState, id: String, open: Boolean, anchor: Rect?, onDismiss: () -> Unit) {
    var ever by remember { mutableStateOf(false) }
    LaunchedEffect(open) { if (open) ever = true }
    if (!ever) return
    val pl = s.playlists.find { it.id == id } ?: return
    val items = listOf(
        GlassItem(Icons.Rounded.QueueMusic, "Reorder songs") { PlaylistEdit.on = true },
        GlassItem(Icons.Rounded.Edit, "Rename") {
            Pages.askName("Rename playlist", pl.name, { n -> s.renamePlaylist(pl.id, n) })
        },
        GlassItem(Icons.Rounded.Delete, "Delete playlist") {
            s.openPlaylist = null
            s.deletePlaylist(pl.id)
        }
    )
    GlassMorphMenu(open, anchor, items, onDismiss)
}
