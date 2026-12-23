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
import kotlinx.coroutines.launch

/** the button itself stretches into the card: width leads, height follows */
private class MorphShape(val w0: Float, val h0: Float, val fw: Float, val fh: Float, val up: Boolean, val corner: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val w = (w0 + (size.width - w0) * fw).coerceIn(1f, size.width)
        val h = (h0 + (size.height - h0) * fh).coerceIn(1f, size.height)
        val top = if (up) size.height - h else 0f
        val half = minOf(w, h) / 2f
        val r = half + (corner * density.density - half) * fh.coerceIn(0f, 1f)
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
    val q = remember { Animatable(0f) }
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(open) {
        if (open) {
            shown = true
            kotlinx.coroutines.coroutineScope {
                launch { p.animateTo(1f, spring(dampingRatio = 0.74f, stiffness = 420f)) }
                launch { q.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 260f)) }
            }
        } else if (shown) {
            kotlinx.coroutines.coroutineScope {
                launch { p.animateTo(0f, tween(240, easing = FastOutSlowInEasing)) }
                launch { q.animateTo(0f, tween(200, easing = FastOutSlowInEasing)) }
            }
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
    // 0 = Liquid glass, 1 = Blur, 2 = Material You
    val style = Dec9Prefs.menuStyle
    val corner = if (style == 2) 16f else 34f
    val scheme = ThemeState.scheme ?: remember(tint) { ThemeState.make(tint, 2) }
    Popup(popupPositionProvider = place, onDismissRequest = onDismiss, properties = PopupProperties(focusable = true)) {
        // real blur of what is behind the menu (Android 12+, only if the phone allows it)
        val view = androidx.compose.ui.platform.LocalView.current
        var blurred by remember { mutableStateOf(false) }
        DisposableEffect(style) {
            val root = view.rootView
            val lp = root.layoutParams as? android.view.WindowManager.LayoutParams
            val wm = root.context.getSystemService(android.content.Context.WINDOW_SERVICE) as android.view.WindowManager
            if (Build.VERSION.SDK_INT >= 31 && lp != null && !Opts.lite && style != 2 && wm.isCrossWindowBlurEnabled) {
                lp.flags = lp.flags or android.view.WindowManager.LayoutParams.FLAG_BLUR_BEHIND
                lp.blurBehindRadius = if (style == 1) 70 else 18
                wm.updateViewLayout(root, lp)
                blurred = true
            }
            onDispose { }
        }
        val dark = lerp(Color(0xFF0E0A0B), tint, 0.24f)
        val bg = when {
            style == 2 -> scheme.surfaceContainerHigh
            !blurred -> dark.copy(alpha = 0.97f)
            style == 1 -> dark.copy(alpha = 0.6f)
            else -> dark.copy(alpha = 0.82f)
        }
        val rim = when (style) {
            0 -> Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.38f), Color.White.copy(alpha = 0.04f), Color.White.copy(alpha = 0.18f)))
            1 -> SolidColor(Color.White.copy(alpha = 0.08f))
            else -> SolidColor(Color.Transparent)
        }
        Box(
            Modifier
                .width(272.dp)
                .heightIn(max = maxH)
                .graphicsLayer {
                    val f = p.value.coerceIn(0f, 1f)
                    shape = MorphShape(anchor?.width ?: 44f, anchor?.height ?: 44f, p.value.coerceAtLeast(0f), q.value.coerceAtLeast(0f), up, corner)
                    clip = true
                    alpha = (f * 8f).coerceAtMost(1f)
                }
                .background(bg)
                .border(1.dp, rim, androidx.compose.foundation.shape.RoundedCornerShape(corner.dp))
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
                                if (q.icon != null) Icon(q.icon, null, tint = Color.White, modifier = Modifier.size(26.dp))
                                Spacer(Modifier.height(4.dp))
                                Text(q.label, color = Color.White, fontSize = 13.sp, maxLines = 1)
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
                        else if (item.icon != null) Icon(item.icon, null, tint = Color.White, modifier = Modifier.size(23.dp))
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(item.label, color = Color.White, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (item.sub != null) Text(item.sub, color = Color.White.copy(alpha = 0.5f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
