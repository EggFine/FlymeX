package com.eggfine.flymex

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.progressSemantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.toPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** The colours of MzRatingBar, the same on light and dark. */
private val Stars = listOf(0xFFFBC106, 0xFFFCB10F, 0xFFFC9C1B, 0xFFFC8F21, 0xFFFD7D2C).map { Color(it) }
private val StarUp = CubicBezierEasing(.2f, .04f, .08f, 1f)
private val StarDown = CubicBezierEasing(.35f, .56f, 0f, 1f)

/** Milliseconds: a star grows, then settles, and the next one follows a little later. */
private const val GROW = 220f
private const val SETTLE = 280f
private const val NEXT = 16f

/** Around the middle of its own area, one unit from there to a point. */
private val Star = PathBuilder().apply {
    area(.13f, *List(10) { i ->
        val far = if (i % 2 == 0) 1.06f else .52f
        listOf(far * sin(i * PI / 5).toFloat(), -far * cos(i * PI / 5).toFloat())
    }.flatten().toFloatArray())
}.nodes

/**
 * MzRatingBar: stars from yellow to orange. Without [onChange] it only shows the [rating], also a part of a star. With it, a touch
 * or a finger that moves along gives whole stars, and new ones pop up one after the other.
 */
@Composable
fun FlymeRating(
    rating: Float, count: Int = 5, small: Boolean = false, enabled: Boolean = true, modifier: Modifier = Modifier, onChange: ((Int) -> Unit)? = null
) {
    val empty = LocalFlymeTones.current.mark
    val texts = LocalFlymeTexts.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val star = remember { Star.toPath() }
    val scope = rememberCoroutineScope()
    // No stars out of no votes is not a number, and shows none
    val stars = if (rating.isNaN()) 0f else rating.coerceIn(0f, count.toFloat())
    val tenths = (stars * 10).roundToInt()
    var kept by remember(count) { mutableIntStateOf(count) }
    var time by remember { mutableFloatStateOf(0f) }
    var pop by remember { mutableStateOf<Job?>(null) }
    var finger by remember { mutableFloatStateOf(0f) }
    var width by remember { mutableIntStateOf(1) }
    // What was told last, since several moves may come before the next frame
    var told by remember(stars) { mutableFloatStateOf(stars) }
    fun choose(to: Int) {
        if (to.toFloat() == told) return
        val before = ceil(told).toInt()
        told = to.toFloat()
        if (to > before) {
            pop?.cancel()
            kept = before
            time = 0f
            val end = GROW + SETTLE + NEXT * count
            pop = scope.launch { animate(0f, end, animationSpec = tween(end.roundToInt(), easing = LinearEasing)) { now, _ -> time = now } }
        }
        onChange?.invoke(to)
    }
    fun move(x: Float) {
        finger = x
        choose(ceil((if (rtl) width - x else x) * count / width).toInt().coerceIn(0, count))
    }
    val touch by rememberUpdatedState<(Float) -> Unit> { move(it) }
    // What was refused before can be tried again
    val begin by rememberUpdatedState<(Float) -> Unit> { told = stars; move(it) }
    val active = enabled && onChange != null
    Canvas(modifier.size((if (small) 12.dp else 29.dp) * count, if (small) 15.dp else 29.33.dp)
        .semantics {
            contentDescription = texts.rating
            stateDescription = texts.stars("${tenths / 10}" + if (tenths % 10 == 0) "" else ".${tenths % 10}", count)
            if (active) setProgress { target ->
                told = stars
                choose(target.roundToInt().coerceIn(0, count))
                true
            } else if (onChange != null) disabled()
        }.progressSemantics(stars, 0f..count.toFloat(), if (onChange != null) (count - 1).coerceAtLeast(0) else 0)
        .pointerInput(active) {
            width = size.width
            if (active) detectTapGestures { begin(it.x) }
        }
        .draggable(rememberDraggableState { touch(finger + it) }, Orientation.Horizontal, active, onDragStarted = { begin(it.x) })
    ) {
        width = size.width.roundToInt()
        val cell = size.width / count
        fun DrawScope.star(i: Int, color: Color, much: Float) = translate(cell * ((if (rtl) count - 1 - i else i) + .5f), size.height * .53f) {
            scale((if (small) 5.25f else 10f).dp.toPx() * much, Offset.Zero) { drawPath(star, color) }
        }
        val full = cell * stars
        // Behind the pale colours of a disabled one the grey stars would show through
        val rest = if (enabled) 0f else full
        clipRect(if (rtl) 0f else rest, right = if (rtl) size.width - rest else size.width) { repeat(count) { star(it, empty, 1f) } }
        clipRect(if (rtl) size.width - full else 0f, right = if (rtl) size.width else full) {
            for (i in 0 until ceil(stars).toInt()) {
                val color = Stars[i.coerceAtMost(Stars.lastIndex)]
                star(i, if (enabled) color else color.copy(.2f), if (i < kept) 1f else popped(time - NEXT * i))
            }
        }
    }
}

/** The size of a star that began to appear [time] milliseconds ago. */
private fun popped(time: Float) =
    if (time < GROW) .1f + .93f * StarUp.transform((time / GROW).coerceAtLeast(0f))
    else 1.03f - .03f * StarDown.transform(((time - GROW) / SETTLE).coerceAtMost(1f))
