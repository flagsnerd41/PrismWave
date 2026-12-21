package com.prismwave.app

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * REFRACTION design tokens: deep charcoal, spectral violet, electric cyan, a little magenta.
 * Theme index 6 (Opts.theme == 6) is the Refraction look; every helper falls back to the old look on other themes.
 */
object Rf {
    val Charcoal = Color(0xFF0B0B10)
    val S1 = Color(0xFF14141B)
    val S2 = Color(0xFF1D1D27)
    val Dim = Color(0xFFA9A7BC)

    val Violet = Color(0xFFA78BFA)
    val Cyan = Color(0xFF22D3EE)
    val Magenta = Color(0xFFE879F9)
    val Indigo = Color(0xFF6D7CFF)
    val Orchid = Color(0xFFD08BFF)

    val on: Boolean get() = Opts.theme == 6

    /** violet to cyan, for selected states and play buttons */
    fun spectral(): Brush = Brush.horizontalGradient(listOf(Violet, Cyan))

    /** a glass edge that catches light at the top left and cools off toward the bottom right */
    fun edge(): Brush = Brush.linearGradient(
        listOf(Color.White.copy(alpha = 0.38f), Violet.copy(alpha = 0.20f), Cyan.copy(alpha = 0.10f), Color.White.copy(alpha = 0.03f))
    )

    fun hair(): Brush = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.03f)))
}

object Refraction {
    /** runs once: switches existing installs to the Refraction theme and its violet accent */
    fun migrate(ctx: Context) {
        val sp = ctx.applicationContext.getSharedPreferences("prismwave_extras", Context.MODE_PRIVATE)
        if (sp.getBoolean("refraction1", false)) return
        sp.edit().putBoolean("refraction1", true).putInt("paletteAccent", Rf.Violet.toArgb()).apply()
        Opts.theme = 6
        Opts.save()
        AppColors.palette = Rf.Violet
    }
}

/** the room behind everything: three soft light sources, no blur needed, just three gradients */
fun DrawScope.refractionAtmosphere() {
    val w = size.width
    val h = size.height
    drawRect(
        Brush.radialGradient(
            listOf(Rf.Violet.copy(alpha = 0.20f), Color.Transparent),
            center = Offset(w * 0.08f, h * 0.02f),
            radius = w * 1.05f
        )
    )
    drawRect(
        Brush.radialGradient(
            listOf(Rf.Cyan.copy(alpha = 0.10f), Color.Transparent),
            center = Offset(w, h * 0.55f),
            radius = w * 0.95f
        )
    )
    drawRect(
        Brush.radialGradient(
            listOf(Rf.Magenta.copy(alpha = 0.08f), Color.Transparent),
            center = Offset(w * 0.1f, h),
            radius = w * 0.9f
        )
    )
}

fun Modifier.rfChipBg(selected: Boolean, accent: Color): Modifier =
    if (Rf.on) {
        if (selected) {
            this.background(Brush.horizontalGradient(listOf(accent, Rf.Cyan)))
        } else {
            this.background(Color.White.copy(alpha = 0.07f)).border(0.75.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(50))
        }
    } else {
        this.background(if (selected) accent else Color.White.copy(alpha = 0.10f))
    }

fun Modifier.rfFill(accent: Color): Modifier =
    if (Rf.on) this.background(Brush.linearGradient(listOf(accent, Rf.Cyan))) else this.background(accent)

fun Modifier.rfTile(cur: Boolean, accent: Color): Modifier =
    if (Rf.on) {
        val shape = RoundedCornerShape(16.dp)
        this
            .background(if (cur) accent.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.05f), shape)
            .border(
                0.75.dp,
                if (cur) Brush.linearGradient(listOf(accent.copy(alpha = 0.7f), Rf.Cyan.copy(alpha = 0.35f))) else Rf.hair(),
                shape
            )
    } else {
        this.background(if (cur) accent.copy(alpha = 0.18f) else Color.Transparent)
    }

/** a hairline rim on artwork; the song that is playing gets the spectral rim */
fun Modifier.rfHair(radius: Dp, cur: Boolean = false): Modifier =
    if (Rf.on) {
        this.border(if (cur) 1.5.dp else 0.75.dp, if (cur) Rf.spectral() else Rf.hair(), RoundedCornerShape(radius))
    } else {
        this
    }

/** Recently played: the last song is a wide hero tile, the rest are square covers */
@Composable
fun RfRecentShelf(songs: List<Song>, s: AppState) {
    val list = songs.distinctBy { it.id }.take(15)
    if (list.isEmpty()) return
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        itemsIndexed(list, key = { _, sg -> sg.id }) { i, sg ->
            if (i == 0) RfHeroTile(sg, list, s) else RfSquare(sg, list, s)
        }
    }
}

@Composable
private fun RfHeroTile(song: Song, from: List<Song>, s: AppState) {
    val cur = s.current?.id == song.id
    val cref = remember { CoverRef() }
    val shape = RoundedCornerShape(26.dp)
    Box(
        Modifier
            .width(232.dp)
            .height(196.dp)
            .softClick { openFrom(s, song, from, cref, 26f) }
            .clip(shape)
    ) {
        Cover(song, Modifier.fillMaxSize().trackCover(cref), 0.dp, 60.sp, quality = 600)
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(0.35f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.82f))
            )
        )
        Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
            Text(
                if (cur) "NOW PLAYING" else "JUMP BACK IN",
                color = Rf.Cyan,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp
            )
            Spacer(Modifier.height(4.dp))
            Text(
                song.title,
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(song.artist, color = Color.White.copy(alpha = 0.72f), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (!cur) PlayBadge(s.accent, Modifier.align(Alignment.TopEnd).padding(12.dp))
        Box(Modifier.fillMaxSize().rfHair(26.dp, cur))
    }
}

@Composable
private fun RfSquare(song: Song, from: List<Song>, s: AppState) {
    val cur = s.current?.id == song.id
    val cref = remember { CoverRef() }
    Column(Modifier.softClick { openFrom(s, song, from, cref, 22f) }.width(148.dp)) {
        Cover(song, Modifier.size(148.dp).trackCover(cref).rfHair(22.dp, cur), 22.dp, 44.sp)
        Spacer(Modifier.height(8.dp))
        Text(
            song.title,
            color = if (cur) s.accent else Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(song.artist, color = TextDim, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** the light capsule under the chosen tab in the menu bar: violet to cyan glass with a bright rim */
fun Modifier.rfCapsule(): Modifier =
    if (Rf.on) {
        this
            .background(Brush.linearGradient(listOf(Rf.Violet.copy(alpha = 0.34f), Rf.Cyan.copy(alpha = 0.20f))))
            .border(
                0.75.dp,
                Brush.linearGradient(listOf(Color.White.copy(alpha = 0.35f), Color.White.copy(alpha = 0.06f))),
                RoundedCornerShape(29.dp)
            )
    } else {
        this.background(Color.White.copy(alpha = 0.20f))
    }
