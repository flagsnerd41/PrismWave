package com.prismwave.app

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

/** true only where the Backdrop is a copy of the player's own background (not the screen behind the player) */
val LocalPlayerFrost = androidx.compose.runtime.compositionLocalOf { false }

/** switch for the frosted player controls (the blur behind the icon pill and the time row) */
object FrostPrefs {
    var controls by mutableStateOf(true)
}

/**
 * Frosted glass: a blurred copy of whatever is behind (from the nearest Backdrop) fills the shape, so the glass
 * follows the colors behind it. [popup] must be true inside a Popup window (its position is shifted to screen space).
 * [needBackdrop]: draw nothing at all when there is no Backdrop. [base] is what shows when blur is not available.
 */
fun Modifier.frosted(
    shape: Shape,
    tint: Color,
    blurMul: Float = 1f,
    popup: Boolean = false,
    needBackdrop: Boolean = false,
    base: Color = Color.Transparent
): Modifier = composed {
    val backdrop = LocalBackdrop.current
    if (needBackdrop && backdrop == null) return@composed this
    val view = LocalView.current
    val layer = rememberGraphicsLayer()
    val recorded = remember { BooleanArray(1) }
    var pos by remember { mutableStateOf(Offset.Zero) }
    val use = backdrop != null && backdrop.enabled && Build.VERSION.SDK_INT >= 31 && !Opts.lite
    this
        .clip(shape)
        .onGloballyPositioned {
            var p = it.positionInRoot()
            if (popup) {
                val loc = IntArray(2)
                view.getLocationOnScreen(loc)
                p = Offset(p.x + loc[0], p.y + loc[1])
            }
            pos = p
        }
        .drawBehind {
            if (use && backdrop != null && backdrop.size.width > 0) {
                val k = 0.25f
                if (!FlightState.busy) {
                    val r = backdrop.radius * 0.4f * k * blurMul
                    layer.renderEffect = BlurEffect(r, r, TileMode.Clamp)
                    layer.clip = true
                    layer.record(
                        this, layoutDirection,
                        IntSize((size.width * k).toInt().coerceAtLeast(1), (size.height * k).toInt().coerceAtLeast(1))
                    ) {
                        scale(k, k, Offset.Zero) { translate(-pos.x, -pos.y) { drawLayer(backdrop.layer) } }
                    }
                    recorded[0] = true
                }
                if (recorded[0]) scale(1f / k, 1f / k, Offset.Zero) { drawLayer(layer) }
            } else if (base != Color.Transparent) {
                drawRect(base)
            }
        }
        .background(tint)
}

/**
 * Bright, colorful liquid glass tinted by the cover color. With a Backdrop the glass blurs what is behind it;
 * without one it is a soft glossy tint. [always] false: draws nothing when there is no Backdrop.
 */
fun Modifier.brightGlass(shape: Shape, art: Color, always: Boolean = false): Modifier = composed {
    val hasBackdrop = LocalBackdrop.current != null && LocalPlayerFrost.current
    if (!hasBackdrop && !always) return@composed this
    val light = lerp(art, Color.White, 0.55f)
    this
        .then(
            if (hasBackdrop) Modifier.frosted(shape, light.copy(alpha = 0.40f), 0.6f)
            else Modifier.clip(shape).background(Brush.verticalGradient(listOf(light.copy(alpha = 0.36f), light.copy(alpha = 0.20f))))
        )
        .border(0.8.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.08f))), shape)
}
