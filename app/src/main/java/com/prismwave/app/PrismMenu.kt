package com.prismwave.app

import android.os.Build
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import kotlin.math.roundToInt

/** a drop that grows from one corner into the rounded card; only the draw layer changes, so it stays smooth */
private class DropShape(val f: Float, val up: Boolean) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val start = 36f * density.density
        val w = start + (size.width - start) * f
        val h = start + (size.height - start) * f
        val top = if (up) size.height - h else 0f
        val half = minOf(w, h) / 2f
        val r = half + (22f * density.density - half) * (f * f).coerceIn(0f, 1f)
        return Outline.Rounded(RoundRect(size.width - w, top, size.width, top + h, CornerRadius(r)))
    }
}

@Composable
fun PrismMenu(
    open: Boolean,
    anchor: Rect?,
    quick: List<GlassItem>,
    items: List<GlassItem>,
    tint: Color,
    onDismiss: () -> Unit
) {
    val p = remember { Animatable(0f) }
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(open) {
        if (open) {
            shown = true
            p.animateTo(1f, spring(dampingRatio = 0.76f, stiffness = 320f))
        } else if (shown) {
            p.animateTo(0f, tween(190, easing = FastOutSlowInEasing))
            shown = false
        }
    }
    if (!shown) return
    var up by remember { mutableStateOf(true) }
    val place = remember(anchor) {
        object : PopupPositionProvider {
            override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
                val maxX = maxOf(0, windowSize.width - popupContentSize.width)
                val maxY = maxOf(0, windowSize.height - popupContentSize.height)
                if (anchor == null) return IntOffset(maxX / 2, maxY / 2)
                up = anchor.center.y > windowSize.height / 2
                val y = if (up) anchor.bottom.roundToInt() - popupContentSize.height else anchor.top.roundToInt()
                return IntOffset((anchor.right.roundToInt() - popupContentSize.width).coerceIn(0, maxX), y.coerceIn(0, maxY))
            }
        }
    }
    val maxH = (LocalConfiguration.current.screenHeightDp * 0.62f).dp
    val bg = lerp(Color(0xFF0E0A0B), tint, 0.22f).copy(alpha = 0.97f)
    Popup(popupPositionProvider = place, onDismissRequest = onDismiss, properties = PopupProperties(focusable = true)) {
        Box(
            Modifier
                .width(250.dp)
                .heightIn(max = maxH)
                .graphicsLayer {
                    val f = p.value.coerceIn(0f, 1f)
                    shape = DropShape(f, up)
                    clip = true
                    alpha = (f * 4f).coerceAtMost(1f)
                }
                .background(bg)
                .border(0.6.dp, Color.White.copy(alpha = 0.08f), androidx.compose.foundation.shape.RoundedCornerShape(22.dp))
        ) {
            Column(
                Modifier
                    .graphicsLayer {
                        val f = p.value.coerceIn(0f, 1f)
                        scaleX = 0.72f + 0.28f * p.value
                        scaleY = 0.72f + 0.28f * p.value
                        transformOrigin = TransformOrigin(1f, if (up) 1f else 0f)
                        alpha = ((f - 0.15f) * 1.6f).coerceIn(0f, 1f)
                        renderEffect = if (Build.VERSION.SDK_INT >= 31 && f < 0.95f && !Opts.lite) {
                            val r = (1f - f) * 12.dp.toPx() + 0.5f
                            BlurEffect(r, r, TileMode.Decal)
                        } else null
                    }
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 6.dp)
            ) {
                if (quick.isNotEmpty()) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp)) {
                        quick.forEach { q ->
                            Column(
                                Modifier.weight(1f).clickable { q.run() }.padding(vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                if (q.icon != null) Icon(q.icon, null, tint = Color.White, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.height(4.dp))
                                Text(q.label, color = Color.White, fontSize = 11.sp, maxLines = 1)
                            }
                        }
                    }
                    MenuLine()
                }
                items.forEach { item ->
                    Row(
                        Modifier.fillMaxWidth().clickable { item.run() }.padding(horizontal = 18.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val lead = item.leading
                        if (lead != null) lead()
                        else if (item.icon != null) Icon(item.icon, null, tint = Color.White, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(item.label, color = Color.White, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (item.sub != null) Text(item.sub, color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (item.checked == true) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                    if (item.dividerAfter) MenuLine()
                }
            }
        }
    }
}

@Composable
private fun MenuLine() {
    Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp).height(0.6.dp).background(Color.White.copy(alpha = 0.12f)))
}
