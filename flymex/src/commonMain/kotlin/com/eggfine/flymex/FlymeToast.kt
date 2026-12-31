package com.eggfine.flymex

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The one message that a [FlymeScaffold] shows at a time. */
@Stable
internal class FlymeToasts {
    class Note(val text: String, val done: Boolean)

    var note by mutableStateOf<Note?>(null)
}

internal val LocalFlymeToasts = staticCompositionLocalOf<FlymeToasts?> { null }

/**
 * Shows short messages on the page. One that is `done` appears with a tick in the middle of the screen.
 * Outside of a [FlymeScaffold] the system shows them in the same look, and a desktop, which has no such messages, none at all.
 */
@Composable
fun rememberFlymeToast(): (text: String, done: Boolean) -> Unit {
    val toasts = LocalFlymeToasts.current
    val system = rememberSystemToast()
    return remember(toasts, system) {
        { text, done -> if (toasts != null) toasts.note = FlymeToasts.Note(text, done) else system(text, done) }
    }
}

private val Fade = CubicBezierEasing(.65f, 0f, .35f, 1f)
/** The two halves of the motion of CompleteToast, toast_enter and toast_exit. */
private val Rise = Easing { 1f - (1f - it) * (1f - it) }
private val Fall = Easing { it * it }
private val Grow = CubicBezierEasing(.3f, 1.15f, .3f, 1f)
private val Shadow = 60.dp
/** As far as the shadow can be seen. */
private val ShadowRoom = 160.dp

/** [bar] is the height of what stays at the bottom of the page. A message shows above it. */
@Composable
internal fun BoxScope.FlymeToastHost(toasts: FlymeToasts, bar: Dp = 0.dp) {
    val note = toasts.note ?: return
    val c = LocalFlymeColors.current
    val fade = remember(note) { Animatable(0f) }
    val grow = remember(note) { Animatable(.8f) }
    LaunchedEffect(note) {
        val fading = if (note.done) 500 else 150
        coroutineScope {
            launch { fade.animateTo(1f, tween(fading, easing = if (note.done) Rise else Fade)) }
            launch { grow.animateTo(1f, tween(if (note.done) 0 else 200, easing = Grow)) }
        }
        delay(if (note.text.length > 24) 3500 else 2000)
        fade.animateTo(0f, tween(fading, easing = if (note.done) Fall else Fade))
        if (toasts.note === note) toasts.note = null
    }
    val shape = RoundedCornerShape(if (note.done) 16.dp else 8.dp)
    // Both have 60 dp in the firmware. That close to the foot of the screen such a shadow would lie far below the message.
    val high = if (note.done) Shadow else 24.dp
    val shade = Color.Black.copy(if (note.done) .78f else .35f)
    val panel = Modifier.layout { inner, room ->
        // The shadow fades with the panel, so it needs room in the same layer, but none on the page
        val edge = ShadowRoom.roundToPx()
        val whole = inner.measure(room.offset(2 * edge, 2 * edge))
        layout(whole.width - 2 * edge, whole.height - 2 * edge) { whole.place(-edge, -edge) }
    }.graphicsLayer {
        alpha = fade.value
        scaleX = grow.value
        scaleY = grow.value
        clip = false
    }.padding(ShadowRoom).shadow(high, shape, ambientColor = if (note.done) Color.Black else shade, spotColor = shade)
        .background(c.cardSurface, shape).then(if (note.done) Modifier else Modifier.border(.5.dp, c.divider, shape)).semantics { liveRegion = LiveRegionMode.Polite }
    if (note.done) {
        val brand = LocalFlymeTones.current.onBrand
        Column(Modifier.align(Alignment.Center).then(panel).widthIn(min = 144.dp).padding(horizontal = 16.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Canvas(Modifier.size(30.dp)) {
                drawCircle(c.accent)
                drawTick(brand)
            }
            FlymeText(note.text, c.primaryText, 14.sp, 19.sp, Modifier.widthIn(max = 142.dp), FontWeight.Medium, maxLines = 2, align = TextAlign.Center)
        }
    } else {
        var single by remember(note) { mutableStateOf(true) }
        Box(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().imePadding().padding(bottom = max(70.dp, bar + 12.dp)).then(panel)
            .widthIn(min = 128.dp).padding(horizontal = 18.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
            FlymeText(note.text, if (c.isDark) Color.White else Color.Black, 14.sp, 20.sp, Modifier.widthIn(max = 284.dp),
                FontWeight.Medium, maxLines = 2, align = if (single) TextAlign.Center else TextAlign.Start) { single = it.lineCount <= 1 }
        }
    }
}
