package com.eggfine.flymex

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.paneTitle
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
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * Hangs a panel from its button. [inset] is empty room around the panel, [margin] the distance of the panel
 * itself from the end of the button, [gap] the distance below it. Below the panel the empty room is [foot] high,
 * and may lie outside the window.
 */
internal class FlymePopupPosition(
    private val inset: Int, private val top: Int, private val bottom: Int, private val margin: Int = inset, private val gap: Int = 0,
    private val foot: Int = inset
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize
    ): IntOffset {
        val w = popupContentSize.width
        val h = popupContentSize.height - foot
        val x = if (layoutDirection == LayoutDirection.Ltr) anchorBounds.right - w + inset - margin
            else anchorBounds.left - inset + margin
        val low = top.coerceAtMost((windowSize.height - h).coerceAtLeast(0))
        val high = (windowSize.height - h - bottom).coerceAtLeast(low)
        val below = anchorBounds.bottom + gap - inset
        val y = when {
            below <= high -> below
            anchorBounds.top - gap - h >= low -> anchorBounds.top - gap - h
            else -> anchorBounds.center.y - (h + inset) / 2
        }
        return IntOffset(x.coerceIn(0, (windowSize.width - w).coerceAtLeast(0)), y.coerceIn(low, high))
    }
}

/** A line of a menu or of [FlymeActionSheet]. The sheet warns with the colour of one that is [destructive]. */
@Immutable
class FlymeMenuItem(val text: String, val destructive: Boolean = false, val onClick: () -> Unit)

/** FlymeSpringInterpolator of the firmware: swings a little past the end. */
private val Swing = Easing { t ->
    if (t <= 0f) 0f else if (t >= 1f) 1f
    else (1.0 + 2.0.pow(-10.0 * t) * sin((t - SWING / 4) * 2 * PI / SWING)).toFloat()
}
private const val SWING = 1.04

/** The elevation of the menu and the room for its shadow. On the outer side it ends at the edge of the screen. */
private val Shadow = 60.dp
private val ShadowEnd = 22.dp
private val Fade = CubicBezierEasing(.65f, 0f, .35f, 1f)

/**
 * The overflow menu of the title bar, hung from the layout it is called in. It grows out of its upper outer corner.
 * A screen reader announces it as [title].
 */
@Composable
fun FlymeMenu(show: Boolean, title: String, items: List<FlymeMenuItem>, onDismiss: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    SideEffect { if (show) open = true }
    if (!show && !open) return
    val density = LocalDensity.current
    val safe = WindowInsets.safeDrawing
    val top = safe.getTop(density)
    val bottom = safe.getBottom(density)
    // The button is 48 dp wide here and 36 dp in the firmware.
    val position = remember(density, top, bottom) {
        with(density) { FlymePopupPosition(ShadowEnd.roundToPx(), top, bottom, 14.dp.roundToPx(), 16.dp.roundToPx(), Shadow.roundToPx()) }
    }
    val close by rememberUpdatedState(onDismiss)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val colors = LocalFlymeColors.current
    val shape = RoundedCornerShape(16.dp)
    val fade = remember { Animatable(0f) }
    val grow = remember { Animatable(.8f) }
    LaunchedEffect(show) {
        coroutineScope {
            if (show) {
                launch { fade.animateTo(1f, tween(200, easing = Fade)) }
                launch { grow.animateTo(1f, tween(430, easing = Swing)) }
            } else {
                launch { fade.animateTo(0f, tween(200, easing = SineInOut)) }
                launch { grow.animateTo(.6f, tween(200, easing = SineInOut)) }
            }
        }
        if (!show) open = false
    }
    Popup(popupPositionProvider = position, onDismissRequest = onDismiss, properties = PopupProperties(focusable = true, clippingEnabled = false)) {
        // The shadow needs room in the layer that fades. A touch there still counts as one beside the menu
        Box(Modifier.pointerInput(Unit) { detectTapGestures { close() } }.graphicsLayer {
            alpha = fade.value
            scaleX = grow.value
            scaleY = grow.value
            val side = ShadowEnd.toPx() / size.width
            transformOrigin = TransformOrigin(if (rtl) side else 1f - side, ShadowEnd.toPx() / size.height)
            compositingStrategy = CompositingStrategy.Offscreen
        }.drawWithContent {
            drawContent()
            // The shadow reaches further than its room, so it fades before the window cuts it off
            val near = ShadowEnd.toPx()
            val far = Shadow.toPx() / 2
            fun ends(first: Float, last: Float, length: Float) =
                arrayOf(0f to Color.Transparent, first / length to Color.Black, 1f - last / length to Color.Black, 1f to Color.Transparent)
            // A little larger than the layer, as Android lets the shadow just outside of it shine through as a thin line
            fun keep(brush: Brush) = drawRect(brush, Offset(-4f, -4f), Size(size.width + 8f, size.height + 8f), blendMode = BlendMode.DstIn)
            keep(Brush.verticalGradient(*ends(near, far, size.height), startY = 0f, endY = size.height))
            keep(Brush.horizontalGradient(*if (rtl) ends(near, far, size.width) else ends(far, near, size.width), startX = 0f, endX = size.width))
        }.padding(start = Shadow, top = ShadowEnd, end = ShadowEnd, bottom = Shadow)) { Column(
            Modifier.widthIn(168.dp, 280.dp).width(IntrinsicSize.Max).shadow(Shadow, shape).clip(shape).background(colors.cardSurface)
                .border(.5.dp, colors.divider, shape).pointerInput(Unit) { detectTapGestures {} }
                .verticalScroll(rememberScrollState()).padding(vertical = 8.dp)
                .semantics { paneTitle = title }
        ) {
            items.forEach { item ->
                FlymeText(item.text, LocalFlymeTones.current.menu, 15.sp, 20.sp, Modifier.fillMaxWidth().clickable(show, role = Role.Button) {
                    onDismiss()
                    item.onClick()
                }.padding(horizontal = 18.dp, vertical = 12.dp), FontWeight.Medium)
            }
        } }
    }
}
