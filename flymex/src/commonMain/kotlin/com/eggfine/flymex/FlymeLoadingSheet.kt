package com.eggfine.flymex

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Fade = CubicBezierEasing(.33f, 0f, .66f, 1f)

/**
 * LoadingDialog: a small panel in the middle of the screen while the app is busy. A touch beside it does nothing. Only going back
 * leads to [onDismiss], and without one the panel stays until [show] is false. An empty [text] leaves only the dots.
 */
@Composable
fun FlymeLoadingSheet(show: Boolean, text: String = LocalFlymeTexts.current.loading, onDismiss: () -> Unit = {}) {
    val c = LocalFlymeColors.current
    val fade = remember { Animatable(0f) }
    FlymeWindow(show, onDismiss, enter = { fade.animateTo(1f, tween(188, easing = Fade)) }, leave = { fade.animateTo(0f, tween(248, easing = Fade)) }) {
        // The empty pointerInput keeps a touch from the page below
        Box(Modifier.fillMaxSize().drawBehind { drawRect(Color.Black, alpha = .2f * fade.value) }.pointerInput(Unit) {}.safeDrawingPadding(), Alignment.Center) {
            Column(Modifier.graphicsLayer { alpha = fade.value }.background(c.cardSurface, RoundedCornerShape(16.dp)).widthIn(min = 144.dp)
                .padding(horizontal = 16.dp, vertical = 28.dp).semantics { liveRegion = LiveRegionMode.Polite },
                Arrangement.spacedBy(24.dp), Alignment.CenterHorizontally) {
                SwimmingDots()
                if (text.isNotEmpty()) FlymeText(text, c.primaryText, 14.sp, 19.sp, Modifier.widthIn(max = 142.dp), FontWeight.Medium,
                    maxLines = 2, align = TextAlign.Center)
            }
        }
    }
}

private val Down = CubicBezierEasing(.66f, 0f, .67f, 1f)
private val Up = CubicBezierEasing(.33f, 0f, .27f, 1f)

/** SwimmingAnimationView: three dots that go down and up, one a little after the other. */
@Composable
private fun SwimmingDots() {
    val accent = LocalFlymeColors.current.accent
    val time by rememberInfiniteTransition(label = "swim").animateFloat(0f, 970f, infiniteRepeatable(tween(970, easing = LinearEasing)), label = "time")
    Canvas(Modifier.progressSemantics().size(48.dp, 17.dp)) {
        for (i in 0..2) {
            val at = (time - 83f * i).let { if (it < 0f) it + 970f else it }
            val depth = if (at < 450f) Down.transform(at / 450f) else 1f - Up.transform((at - 450f) / 520f)
            drawCircle(accent, 5.dp.toPx(), Offset((5 + 19 * i).dp.toPx(), (5 + 7 * depth).dp.toPx()))
        }
    }
}
