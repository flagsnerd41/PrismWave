package com.prismwave.app

import androidx.compose.foundation.shape.CornerSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlinx.coroutines.flow.first
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

// where the cover of the mini player is on screen
object MiniCover {
    var radius = 15f
    var rect: Rect? = null
}

// the title of the mini player and of the full player, so the title can fly between them
object MiniTitle {
    var rect: Rect? = null
}

object PlayerTitle {
    var rect: Rect? = null
    var sizeSp: Float = 22f
}

// where the cover stage of the Immersive player is (it fills the top of the screen)
object StageCover {
    var rect: Rect? = null
}

// the cover that was tapped on a list or card, so the player can grow out of it
object TapCover {
    var rect: Rect? = null
    var radius: Float = 20f
}

// Where the flying cover starts and lands. The flight has no clock of its own: it is a pure function of
// PlayerMorph.p (how open the player is), so cover, player and finger always agree, opening, closing and dragging.
object FlightGeo {
    private val last = HashMap<Int, Rect>()
    var style = 0
    var startRect: Rect? = null
    var startRadius = -1f

    fun wide(): Boolean = style == 1 || style == 4

    fun source(): Rect? = startRect ?: MiniCover.rect

    fun target(): Rect? {
        if (style == 2) return null
        if (wide()) return StageCover.rect
        val r = SharedCover.rect
        if (r != null) {
            last[style] = r
            return r
        }
        return last[style]
    }

    fun circle(): Boolean = !wide() && SharedCover.circle
}

object FlightState {
    var allowed by mutableStateOf(false)
    var titleOn by mutableStateOf(false)

    /** true while the cover is in the air: the real covers hide and the flying one is shown (read at draw time, same frame) */
    var busy: Boolean
        get() {
            if (!allowed) return false
            val p = PlayerMorph.p.value
            if (p <= 0.003f || p >= 0.997f) return false
            return FlightGeo.source() != null && FlightGeo.target() != null
        }
        set(v) {}

    var running: Boolean
        get() = titleOn && busy && MiniTitle.rect != null && PlayerTitle.rect != null
        set(v) {}
}

class CoverRef {
    var c: LayoutCoordinates? = null
}

fun Modifier.trackCover(ref: CoverRef): Modifier = this.onGloballyPositioned { ref.c = it }

// play a song and open the full player, growing it out of the cover that was tapped
fun openFrom(s: AppState, song: Song, from: List<Song>, ref: CoverRef, radius: Float) {
    val c = ref.c
    if (c != null && c.isAttached) {
        TapCover.rect = c.boundsInRoot()
        TapCover.radius = radius
    } else {
        TapCover.rect = null
    }
    s.play(song, from)
    s.showPlayer = true
}

private fun Modifier.flightBox(rect: () -> FloatArray): Modifier = this.layout { measurable, constraints ->
    val r = rect()
    val w = r[2].roundToInt().coerceAtLeast(1)
    val h = r[3].roundToInt().coerceAtLeast(1)
    val p = measurable.measure(Constraints.fixed(w, h))
    layout(constraints.maxWidth, constraints.maxHeight) { p.place(r[0].roundToInt(), r[1].roundToInt()) }
}

// one straight line from the mini cover to the player cover, on the same progress as the sheet, so they stay joined
private fun flightRect(): FloatArray {
    val f = FlightGeo.source()
    val t = FlightGeo.target()
    if (f == null || t == null || !FlightState.busy) return floatArrayOf(0f, 0f, 1f, 1f)
    val v = PlayerMorph.p.value.coerceIn(0f, 1f)
    val w = f.width + (t.width - f.width) * v
    val h = f.height + (t.height - f.height) * v
    val cx = f.center.x + (t.center.x - f.center.x) * v
    val cy = f.center.y + (t.center.y - f.center.y) * v
    return floatArrayOf(cx - w / 2f, cy - h / 2f, w, h)
}

// The cover flies between the mini player and the full player. Its place is worked out from PlayerMorph.p on every frame,
// so it opens, closes and follows a dragging finger in one smooth move (no timers, no fade, no pop at the end).
@Composable
fun CoverFlight(s: AppState) {
    var tSize by remember { mutableStateOf(22f) }
    SideEffect { FlightGeo.style = s.playerStyle }
    LaunchedEffect(s.showPlayer) {
        val on = !s.reduceMotion
        if (s.showPlayer) {
            val tap = TapCover.rect
            TapCover.rect = null
            FlightGeo.startRect = tap
            FlightGeo.startRadius = if (tap != null) TapCover.radius else -1f
            FlightState.titleOn = on && tap == null && !MiniStyle.pill
            FlightState.allowed = on
            if (FlightState.titleOn) {
                var tries = 0
                while (PlayerTitle.rect == null && tries < 10) {
                    delay(16)
                    tries++
                }
                tSize = PlayerTitle.sizeSp
            }
        } else {
            FlightGeo.startRect = null
            FlightGeo.startRadius = -1f
            FlightState.titleOn = false
            PlayerTitle.rect = null
            // only when the player itself is showing, not the lyrics
            FlightState.allowed = on && PlayerStage.stage == 0 && Pages.open != "lyrics"
        }
    }
    val song = s.current
    if (!FlightState.allowed || song == null) return
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .flightBox { flightRect() }
                .graphicsLayer {
                    val busy = FlightState.busy
                    alpha = if (busy) 1f else 0f
                    val v = PlayerMorph.p.value.coerceIn(0f, 1f)
                    val f = FlightGeo.source()
                    val t = FlightGeo.target()
                    if (busy && f != null && t != null) {
                        val d = this.density
                        val r0 = if (FlightGeo.startRadius >= 0f) FlightGeo.startRadius
                        else if (MiniStyle.pill) f.width / d / 2f else MiniCover.radius
                        val r1 = if (FlightGeo.circle()) t.width / d / 2f else if (FlightGeo.wide()) 0f else 20f
                        shape = RoundedCornerShape(CornerSize((r0 + (r1 - r0) * v).coerceAtLeast(0f) * d))
                        clip = true
                    }
                    compositingStrategy = if (FlightGeo.wide()) CompositingStrategy.Offscreen else CompositingStrategy.Auto
                }
                .drawWithContent {
                    drawContent()
                    if (FlightGeo.wide()) {
                        // the same soft fade the Immersive cover stage has, blended in while the cover lands
                        val k = PlayerMorph.p.value.coerceIn(0f, 1f)
                        drawRect(
                            brush = Brush.verticalGradient(
                                0f to Color.Black,
                                (1f - 0.24f * k) to Color.Black,
                                (1f - 0.16f * k) to Color.Black.copy(alpha = 1f - 0.18f * k),
                                (1f - 0.08f * k) to Color.Black.copy(alpha = 1f - 0.62f * k),
                                1f to Color.Black.copy(alpha = 1f - k)
                            ),
                            blendMode = BlendMode.DstIn
                        )
                    }
                }
        ) {
            Cover(song, Modifier.fillMaxSize(), 0.dp, 20.sp, quality = 400, fixedSize = true)
        }
        if (FlightState.titleOn) {
            Text(
                song.title,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = tSize.sp,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.graphicsLayer {
                    val ta = MiniTitle.rect
                    val tb = PlayerTitle.rect
                    if (ta == null || tb == null || !FlightState.running) {
                        alpha = 0f
                    } else {
                        // laid out once at the final size, then only scaled + moved on the GPU
                        val v = PlayerMorph.p.value.coerceIn(0f, 1f)
                        alpha = 1f
                        transformOrigin = TransformOrigin(0f, 0f)
                        val sc = (17f + (tSize - 17f) * v) / tSize
                        scaleX = sc
                        scaleY = sc
                        translationX = ta.left + (tb.left - ta.left) * v
                        translationY = ta.top + (tb.top - ta.top) * v
                    }
                }
            )
        }
    }
}
