package com.prismwave.app

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import kotlin.math.roundToInt

// ------------------------------------------------------------ glass morph menu
// A liquid glass blob grows out of the button that opened it: it wobbles while it stretches into a rounded card,
// the rows come in from blurred to sharp one after the other, and a highlight follows the finger across the rows.

class GlassItem(
    val icon: ImageVector?,
    val label: String,
    val checked: Boolean? = null,
    val sub: String? = null,
    val tall: Boolean = false,
    val dividerAfter: Boolean = false,
    val leading: (@Composable () -> Unit)? = null,
    val run: () -> Unit
)

/** One part of the menu appears: fades up and goes from blurred to sharp. [pv] is the open progress (0..1). */
@Composable
private fun Reveal(pv: Float, i: Int, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val ip = ((pv - 0.22f - i * 0.05f) / 0.40f).coerceIn(0f, 1f)
    Box(
        modifier.graphicsLayer {
            alpha = ip
            translationY = (1f - ip) * 10.dp.toPx()
            renderEffect = if (Build.VERSION.SDK_INT >= 31 && ip < 1f) {
                val r = ((1f - ip) * 16.dp.toPx()).coerceAtLeast(0.5f)
                BlurEffect(r, r, TileMode.Decal)
            } else null
        }
    ) { content() }
}

/**
 * The glass shell. It opens from [anchor] (the button, in root coordinates) or from the screen centre when [anchor] is null.
 * [content] is drawn at full size inside the shell and gets the open progress.
 */
@Composable
fun MorphPopup(
    open: Boolean,
    anchor: Rect?,
    width: Dp,
    fullH: Dp,
    onDismiss: () -> Unit,
    content: @Composable (Float) -> Unit
) {
    val p = remember { Animatable(0f) }
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(open) {
        if (open) {
            shown = true
            p.snapTo(0f)
            p.animateTo(1f, spring(dampingRatio = 0.68f, stiffness = 230f))
        } else if (shown) {
            p.animateTo(0f, tween(230, easing = FastOutSlowInEasing))
            shown = false
        }
    }
    if (!shown) return
    val density = LocalDensity.current
    val pad = 10.dp
    val padPx = with(density) { pad.roundToPx() }
    val btnW = if (anchor != null) with(density) { anchor.width.toDp() } else 56.dp
    val btnH = if (anchor != null) with(density) { anchor.height.toDp() } else 56.dp
    val provider = remember(anchor, padPx) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize
            ): IntOffset {
                if (anchor == null) {
                    return IntOffset(
                        (windowSize.width - popupContentSize.width) / 2,
                        (windowSize.height - popupContentSize.height) / 2
                    )
                }
                val x = (anchor.right.roundToInt() + padPx - popupContentSize.width)
                    .coerceIn(0, maxOf(0, windowSize.width - popupContentSize.width))
                val y = anchor.top.roundToInt()
                    .coerceIn(0, maxOf(0, windowSize.height - popupContentSize.height))
                return IntOffset(x, y)
            }
        }
    }
    Popup(
        popupPositionProvider = provider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true, clippingEnabled = false)
    ) {
        val pv = p.value
        val f = pv.coerceIn(0f, 1f)
        val g = pv.coerceIn(0f, 1.06f)
        val w = lerp(btnW, width, g)
        val h = lerp(btnH, fullH, g)
        val shape = RoundedCornerShape(lerp(btnH / 2, 30.dp, f))
        val wob = kotlin.math.sin(f * Math.PI.toFloat())
        val centered = anchor == null
        Box(
            Modifier.size(width + pad * 2, fullH + pad * 2),
            contentAlignment = if (centered) Alignment.Center else Alignment.TopEnd
        ) {
            Box(
                Modifier
                    .padding(end = if (centered) 0.dp else pad)
                    .graphicsLayer {
                        // the blob wobbles: a little wider and flatter in the middle of the opening
                        scaleX = 1f + 0.05f * wob
                        scaleY = 1f - 0.035f * wob
                        transformOrigin = if (centered) TransformOrigin.Center else TransformOrigin(1f, 0f)
                    }
                    .size(w, h)
                    .shadow(18.dp * f, shape)
                    .clip(shape)
                    .background(Brush.verticalGradient(listOf(Color(0xF02C2C30), Color(0xF01C1C20))))
                    .border(
                        0.8.dp,
                        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.34f), Color.White.copy(alpha = 0.07f))),
                        shape
                    )
            ) {
                Box(
                    Modifier
                        .align(if (centered) Alignment.Center else Alignment.TopEnd)
                        .requiredSize(width, fullH)
                ) { content(pv) }
            }
        }
    }
}

/** A glass menu that morphs out of [anchor]. Drag a finger over the rows and let go to choose one. */
@Composable
fun GlassMorphMenu(
    open: Boolean,
    anchor: Rect?,
    items: List<GlassItem>,
    onDismiss: () -> Unit
) {
    val width = 252.dp
    val vPad = 6.dp
    val heights = items.map { if (it.tall) 66.dp else 50.dp }
    val fullH = heights.fold(0.dp) { a, b -> a + b } + vPad * 2
    val tops = remember(items.size) {
        var a = vPad
        heights.map { hh ->
            val t = a
            a += hh
            t
        }
    }
    var hover by remember { mutableStateOf(-1) }
    var last by remember { mutableStateOf(0) }
    LaunchedEffect(hover) { if (hover >= 0) last = hover }
    val itemsNow = rememberUpdatedState(items)
    val hasCheck = items.any { it.checked != null }
    MorphPopup(open, anchor, width, fullH, onDismiss) { pv ->
        val target = if (hover >= 0) hover else last
        val hy by animateDpAsState(tops[target.coerceIn(0, tops.lastIndex)], spring(dampingRatio = 0.8f, stiffness = 500f), label = "gmhy")
        val ha by animateFloatAsState(if (hover >= 0) 1f else 0f, tween(120), label = "gmha")
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(items.size) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        fun idxAt(y: Float): Int {
                            var acc = vPad.toPx()
                            for (i in heights.indices) {
                                val hp = heights[i].toPx()
                                if (y >= acc && y < acc + hp) return i
                                acc += hp
                            }
                            return -1
                        }
                        hover = idxAt(down.position.y)
                        while (true) {
                            val ev = awaitPointerEvent()
                            val ch = ev.changes.firstOrNull() ?: break
                            hover = idxAt(ch.position.y)
                            if (ch.changedToUp()) {
                                val i = hover
                                hover = -1
                                ch.consume()
                                if (i >= 0 && i < itemsNow.value.size) {
                                    onDismiss()
                                    itemsNow.value[i].run()
                                }
                                break
                            }
                            if (!ch.pressed) {
                                hover = -1
                                break
                            }
                            ch.consume()
                        }
                    }
                }
        ) {
            // the highlight that follows the finger
            Box(
                Modifier
                    .padding(horizontal = 6.dp)
                    .offset(y = hy)
                    .fillMaxWidth()
                    .height(heights[target.coerceIn(0, heights.lastIndex)])
                    .graphicsLayer { alpha = ha }
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color.White.copy(alpha = 0.14f))
            )
            Column(Modifier.fillMaxWidth().padding(vertical = vPad)) {
                items.forEachIndexed { i, item ->
                    Reveal(
                        pv, i,
                        Modifier
                            .fillMaxWidth()
                            .height(heights[i])
                            .drawBehind {
                                if (item.dividerAfter) {
                                    drawLine(
                                        Color.White.copy(alpha = 0.14f),
                                        Offset(18.dp.toPx(), size.height),
                                        Offset(size.width - 18.dp.toPx(), size.height),
                                        1f
                                    )
                                }
                            }
                    ) {
                        Row(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (hasCheck) {
                                Box(Modifier.width(22.dp)) {
                                    if (item.checked == true) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Spacer(Modifier.width(6.dp))
                            }
                            val lead = item.leading
                            if (lead != null) {
                                lead()
                                Spacer(Modifier.width(14.dp))
                            } else if (item.icon != null) {
                                Icon(item.icon, contentDescription = null, tint = Color.White.copy(alpha = 0.92f), modifier = Modifier.size(21.dp))
                                Spacer(Modifier.width(14.dp))
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    item.label, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis
                                )
                                if (item.sub != null) {
                                    Text(item.sub, color = Color.White.copy(alpha = 0.55f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------ glass speed menu

@Composable
private fun SpeedChip(label: String, on: Boolean, accent: Color, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (on) accent else Color.White.copy(alpha = 0.10f))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (on) Color.Black else Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SpeedStep(icon: ImageVector, onClick: () -> Unit) {
    Box(
        Modifier.size(38.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.10f)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
    }
}

/** Speed and pitch as a glass card that morphs open: big readout, slider, quick presets and a pitch stepper. */
@Composable
fun GlassSpeedMenu(s: AppState, open: Boolean, anchor: Rect?, onDismiss: () -> Unit) {
    fun semis(): Int = Math.round(12.0 * Math.log(s.pitch.toDouble()) / Math.log(2.0)).toInt()
    fun setTempo(v: Float) {
        s.tempo = Math.round(v.coerceIn(0.25f, 3f) * 20) / 20f
        s.applyTempoPitch()
    }
    fun setSemis(n: Int) {
        s.pitch = Math.pow(2.0, n.coerceIn(-12, 12) / 12.0).toFloat()
        s.applyTempoPitch()
    }
    MorphPopup(open, anchor, 304.dp, 336.dp, onDismiss) { pv ->
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 18.dp)) {
            Reveal(pv, 0, Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Speed, contentDescription = null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Speed", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Text(
                        "Reset", color = s.accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                s.tempo = 1f
                                s.pitch = 1f
                                s.applyTempoPitch()
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Reveal(pv, 1, Modifier.fillMaxWidth().padding(top = 6.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.Bottom) {
                    Text("%.2f".format(s.tempo), color = Color.White, fontSize = 54.sp, fontWeight = FontWeight.Bold)
                    Text("x", color = s.accent, fontSize = 26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 3.dp, bottom = 9.dp))
                }
            }
            Reveal(pv, 2, Modifier.fillMaxWidth()) {
                Slider(
                    value = s.tempo,
                    onValueChange = { setTempo(it) },
                    valueRange = 0.25f..3f,
                    colors = SliderDefaults.colors(
                        thumbColor = s.accent,
                        activeTrackColor = s.accent,
                        inactiveTrackColor = Color.White.copy(alpha = 0.18f)
                    )
                )
            }
            Reveal(pv, 3, Modifier.fillMaxWidth().padding(top = 4.dp)) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f, 3f).forEach { v ->
                        SpeedChip(
                            (if (v == v.toInt().toFloat()) v.toInt().toString() else v.toString()) + "x",
                            Math.abs(s.tempo - v) < 0.001f, s.accent
                        ) { setTempo(v) }
                    }
                }
            }
            Reveal(pv, 4, Modifier.fillMaxWidth().padding(top = 20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Pitch", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                    SpeedStep(Icons.Rounded.Remove) { setSemis(semis() - 1) }
                    Text(
                        (if (semis() > 0) "+" else "") + semis() + " st",
                        color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.width(64.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    SpeedStep(Icons.Rounded.Add) { setSemis(semis() + 1) }
                }
            }
        }
    }
}
