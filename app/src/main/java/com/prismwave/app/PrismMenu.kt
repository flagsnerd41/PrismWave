package com.prismwave.app

import android.os.Build
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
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
    val owner = remember { Any() }
    DisposableEffect(owner) { onDispose { MenuHost.hide(owner) } }
    if (!shown) {
        SideEffect { MenuHost.hide(owner) }
        return
    }
    val maxH = (LocalConfiguration.current.screenHeightDp * 0.62f).dp
    // 0 = Liquid glass, 1 = Blur, 2 = Material You
    val style = Dec9Prefs.menuStyle
    val corner = if (style == 2) 16f else 34f
    val scheme = ThemeState.scheme ?: remember(tint) { ThemeState.make(tint, 2) }
    val menu: @Composable (GraphicsLayer) -> Unit = { root ->
        val glass = rememberGraphicsLayer()
        val lens = remember { lensOrNull() }
        var pos by remember { mutableStateOf(Offset.Zero) }
        var touchY by remember { mutableFloatStateOf(-1f) }
        var up by remember { mutableStateOf(true) }
        val useGlass = Build.VERSION.SDK_INT >= 31 && !Opts.lite && style != 2
        androidx.activity.compose.BackHandler { onDismiss() }
        Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { onDismiss() } })
        Layout(content = {
            Box(
                Modifier
                    .graphicsLayer {
                        shape = RoundedCornerShape(minOf(corner.dp.toPx(), size.minDimension / 2f))
                        clip = true
                        alpha = (p.value * 8f).coerceIn(0f, 1f)
                        // a soft water wobble while it opens
                        val wob = kotlin.math.sin(p.value.coerceIn(0f, 1f) * 3.14159f)
                        scaleX = 1f + 0.05f * wob
                        scaleY = 1f - 0.035f * wob
                    }
                    .onGloballyPositioned { pos = it.positionInRoot() }
                    .drawBehind {
                        if (useGlass) {
                            val blur = (if (style == 1) 28.dp else 5.dp).toPx()
                            glass.renderEffect = if (lens != null && style == 0 && Build.VERSION.SDK_INT >= 33)
                                (lens as GlassLens).effect(size.width, size.height, corner.dp.toPx(), 26.dp.toPx(), blur)
                            else BlurEffect(blur, blur, TileMode.Clamp)
                            glass.record(IntSize(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1))) {
                                translate(-pos.x, -pos.y) { drawLayer(root) }
                            }
                            drawLayer(glass)
                            drawRect(lerp(Color(0xFF0E0A0B), tint, 0.24f).copy(alpha = if (style == 1) 0.55f else 0.42f))
                        } else {
                            drawRect(if (style == 2) scheme.surfaceContainerHigh else lerp(Color(0xFF0E0A0B), tint, 0.24f).copy(alpha = 0.97f))
                        }
                    }
                    .border(
                        1.dp,
                        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.6f), Color.White.copy(alpha = 0.04f), Color.White.copy(alpha = 0.32f))),
                        RoundedCornerShape(corner.dp)
                    )
                    .pointerInput(Unit) { detectTapGestures { } }
            ) {
            Column(
                Modifier
                    .wrapContentSize(if (up) Alignment.BottomEnd else Alignment.TopEnd, unbounded = true)
                    .width(272.dp)
                    .heightIn(max = maxH)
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
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val c = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial).changes.first()
                                touchY = if (c.pressed) c.position.y else -1f
                            }
                        }
                    }
                    .drawBehind {
                        if (touchY >= 0f) drawRoundRect(
                            Color.White.copy(alpha = 0.13f),
                            Offset(8.dp.toPx(), touchY - 23.dp.toPx()),
                            Size(size.width - 16.dp.toPx(), 46.dp.toPx()),
                            CornerRadius(23.dp.toPx())
                        )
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
        }, modifier = Modifier.fillMaxSize()) { ms, c ->
            val fullW = 272.dp.roundToPx()
            val aw = anchor?.width ?: 44f
            val ah = anchor?.height ?: 44f
            val cap = maxH.roundToPx()
            val fullH = ms[0].maxIntrinsicHeight(fullW).coerceIn(1, cap)
            val w = (aw + (fullW - aw) * p.value).coerceAtLeast(1f).roundToInt()
            val h = (ah + (fullH - ah) * q.value).coerceAtLeast(1f).roundToInt()
            val item = ms[0].measure(Constraints.fixed(w, h))
            layout(c.maxWidth, c.maxHeight) {
                up = anchor == null || anchor.center.y > c.maxHeight / 2
                val right = anchor?.right?.roundToInt() ?: ((c.maxWidth + fullW) / 2)
                val y = if (anchor == null) (c.maxHeight - h) / 2
                else if (up) anchor.bottom.roundToInt() - h else anchor.top.roundToInt()
                item.place((right - w).coerceIn(0, maxOf(0, c.maxWidth - w)), y.coerceIn(0, maxOf(0, c.maxHeight - h)))
            }
        }
    }
    SideEffect { MenuHost.show(owner, menu) }
}

@Composable
private fun MenuLine() {
    Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp).height(0.6.dp).background(Color.White.copy(alpha = 0.12f)))
}
