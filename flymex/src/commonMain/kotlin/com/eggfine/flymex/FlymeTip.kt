package com.eggfine.flymex

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * Puts a bubble above its anchor, or below where there is no room above, in the middle of it as far as the window allows.
 * [arrow] is then where the bubble has to point, from its left edge, and stays [corner] away from both ends.
 */
internal class FlymeTipPosition(private val top: Int, private val bottom: Int, private val corner: Int) : PopupPositionProvider {
    var arrow by mutableFloatStateOf(0f)
        private set
    var below by mutableStateOf(false)
        private set

    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
        val w = popupContentSize.width
        val h = popupContentSize.height
        val x = (anchorBounds.center.x - w / 2).coerceIn(0, (windowSize.width - w).coerceAtLeast(0))
        below = anchorBounds.top - h < top
        arrow = (anchorBounds.center.x - x).coerceIn(minOf(corner, w / 2), maxOf(w - corner, w / 2)).toFloat()
        val y = if (below) anchorBounds.bottom.coerceAtMost((windowSize.height - bottom - h).coerceAtLeast(0)) else anchorBounds.top - h
        return IntOffset(x, y)
    }
}

private val Fade = CubicBezierEasing(.33f, 0f, .67f, 1f)
private val In = CubicBezierEasing(.24f, 0f, .26f, 1f)
private val Out = CubicBezierEasing(.34f, 0f, .45f, 1f)

/**
 * GuidePopupWindow: a bubble that points at the layout it is called in and explains it. Its cross and a touch anywhere else close it.
 * [onClick] answers a touch on the words.
 */
@Composable
fun FlymeTip(show: Boolean, text: String, onDismiss: () -> Unit, onClick: (() -> Unit)? = null) {
    var open by remember { mutableStateOf(false) }
    SideEffect { if (show) open = true }
    if (!show && !open) return
    val density = LocalDensity.current
    val safe = WindowInsets.safeDrawing
    val top = safe.getTop(density)
    val bottom = safe.getBottom(density)
    val place = remember(density, top, bottom) { FlymeTipPosition(top, bottom, with(density) { (SIDE + ROUND + ARROW).dp.roundToPx() }) }
    val fade = remember { Animatable(0f) }
    val grow = remember { Animatable(.965f) }
    LaunchedEffect(show) {
        coroutineScope {
            launch { fade.animateTo(if (show) 1f else 0f, tween(if (show) 100 else 120, easing = Fade)) }
            launch { if (show) grow.animateTo(1f, tween(150, easing = In)) else grow.animateTo(.98f, tween(120, easing = Out)) }
        }
        if (!show) open = false
    }
    val accent = LocalFlymeColors.current.accent
    Popup(place, onDismiss, PopupProperties(focusable = false)) {
        Row(Modifier.graphicsLayer {
            alpha = fade.value
            scaleX = grow.value
            scaleY = grow.value
            transformOrigin = TransformOrigin(place.arrow / size.width, if (place.below) 0f else 1f)
        }.drawBehind {
            val side = SIDE.dp.toPx()
            val tip = ARROW.dp.toPx()
            drawRoundRect(accent, Offset(side, tip), Size(size.width - 2 * side, size.height - 2 * tip), CornerRadius(ROUND.dp.toPx()))
            val foot = if (place.below) tip + 1f else size.height - tip - 1f
            drawPath(Path().apply {
                moveTo(place.arrow - tip, foot)
                lineTo(place.arrow, if (place.below) 0f else size.height)
                lineTo(place.arrow + tip, foot)
                close()
            }, accent)
        }.padding(horizontal = SIDE.dp, vertical = ARROW.dp).heightIn(min = 33.dp).semantics { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically) {
            FlymeText(text, Color.White, 14.sp, 20.sp, Modifier.weight(1f, fill = false).widthIn(max = 276.dp)
                .then(if (onClick != null) Modifier.flymeIconLayer()
                    .clickable(remember { MutableInteractionSource() }, FlymeIconPress, role = Role.Button, onClick = onClick) else Modifier)
                .padding(10.dp), FontWeight.Medium)
            Spacer(Modifier.size(.7.dp, 17.dp).background(Color(0x30FFFFFF)))
            FlymeCross(Color.White, onDismiss)
        }
    }
}

/** The bubble keeps this away from the edge of the window, in dp as the next two. */
private const val SIDE = 11 / 3f
private const val ROUND = 8f
private const val ARROW = 16 / 3f

/** A small cross with 10 dp to touch around it. */
@Composable
internal fun FlymeCross(tint: Color, onClick: () -> Unit) = Box(Modifier.flymeIconLayer()
    .clickable(remember { MutableInteractionSource() }, FlymeIconPress, role = Role.Button, onClick = onClick).padding(10.dp)) {
    FlymeIcon(FlymeIcons.Clear, LocalFlymeTexts.current.close, tint, Modifier.size(16.dp))
}
