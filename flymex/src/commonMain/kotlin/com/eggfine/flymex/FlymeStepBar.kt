package com.eggfine.flymex

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.progressSemantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.roundToInt

private val StepCurve = CubicBezierEasing(.2f, .31f, .34f, 1f)

/**
 * StepSeekBar: a slider with [stops] that cannot rest between them, each of which can be felt. [labels] stand above the stops,
 * one for each. [onFinish] follows when the finger leaves.
 */
@Composable
fun FlymeStepBar(
    title: String, selected: Int, stops: Int, labels: List<String> = emptyList(), enabled: Boolean = true,
    onFinish: () -> Unit = {}, onReset: (() -> Unit)? = null, modifier: Modifier = Modifier, onSelect: (Int) -> Unit
) {
    val c = LocalFlymeColors.current
    val tones = LocalFlymeTones.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val last = (stops - 1).coerceAtLeast(0)
    val now = selected.coerceIn(0, last)
    var width by remember { mutableIntStateOf(0) }
    val radius = with(density) { 11.dp.toPx() }
    val gap = (width - 2 * radius).coerceAtLeast(1f) / last.coerceAtLeast(1)
    // What was told last, since several moves may come before the next frame
    var told by remember(selected) { mutableIntStateOf(selected) }
    var finger by remember { mutableFloatStateOf(0f) }
    val touch = remember { MutableInteractionSource() }
    val dragged by touch.collectIsDraggedAsState()
    var pressed by remember { mutableStateOf(false) }
    val swell by animateFloatAsState(if (pressed || dragged) 1.05f else 1f, spring(.89f, 250f), label = "Flyme step bar")
    val thumb = remember { Animatable(now.toFloat()) }
    LaunchedEffect(now) {
        // Under the finger it jumps from stop to stop, otherwise it glides there
        if (dragged) thumb.snapTo(now.toFloat())
        else thumb.animateTo(now.toFloat(), tween((abs(now - thumb.value) * gap / density.density * 4 / 3).roundToInt(), easing = StepCurve))
    }
    fun move(x: Float) {
        finger = x
        val to = (((if (rtl) width - x else x) - radius) / gap).roundToInt().coerceIn(0, last)
        if (to == told) return
        told = to
        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        onSelect(to)
    }
    // What was refused before can be tried again
    fun begin(x: Float) {
        told = selected
        move(x)
    }
    val tap by rememberUpdatedState<(Float) -> Unit> { begin(it); onFinish() }
    Column(modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 8.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 38.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SeekLabel(title, c.secondaryText, Modifier.weight(1f))
            if (onReset != null) SeekLabel(LocalFlymeTexts.current.reset, c.accent, Modifier.seekButton(enabled, onReset))
        }
        if (labels.isNotEmpty()) StepLabels(labels)
        Canvas(Modifier.fillMaxWidth().height(46.dp).onSizeChanged { width = it.width }
            .graphicsLayer { scaleX = swell; scaleY = swell }
            .semantics {
                contentDescription = title
                stateDescription = labels.getOrNull(now) ?: "${now + 1} / ${last + 1}"
                if (enabled) setProgress { target ->
                    onSelect(target.roundToInt().coerceIn(0, last))
                    onFinish()
                    true
                } else disabled()
            }.progressSemantics(now.toFloat(), 0f..last.toFloat(), (last - 1).coerceAtLeast(0))
            .pointerInput(enabled) {
                if (enabled) detectTapGestures(onPress = {
                    pressed = true
                    tryAwaitRelease()
                    pressed = false
                }) { tap(it.x) }
            }
            .draggable(
                state = rememberDraggableState { delta -> move(finger + delta) },
                orientation = Orientation.Horizontal, enabled = enabled, interactionSource = touch,
                onDragStarted = { begin(it.x) }, onDragStopped = { onFinish() }
            )
        ) {
            fun at(stop: Float) = (radius + (size.width - 2 * radius) * stop / last.coerceAtLeast(1)).let { Offset(if (rtl) size.width - it else it, center.y) }
            drawRoundRect(tones.track, Offset(0f, center.y - radius), Size(size.width, 2 * radius), CornerRadius(radius))
            for (i in 0..last) drawCircle(tones.spot, 3.dp.toPx(), at(i.toFloat()))
            drawCircle(if (enabled) c.accent else c.accent.copy(.2f), 9.dp.toPx(), at(thumb.value))
            drawCircle(tones.onBrand, 4.dp.toPx(), at(thumb.value))
        }
    }
}

/** The first one starts and the last one ends with the bar, the others keep the same distance. The bar itself speaks for them. */
@Composable
private fun StepLabels(labels: List<String>) {
    val ink = LocalFlymeColors.current.secondaryText
    Layout({ labels.forEach { SeekLabel(it, ink, Modifier) } }, Modifier.fillMaxWidth().padding(vertical = 6.dp).clearAndSetSemantics {}) { those, room ->
        val placed = those.map { it.measure(room.copy(minWidth = 0, minHeight = 0, maxWidth = room.maxWidth / labels.size)) }
        layout(room.maxWidth, placed.maxOf { it.height }) {
            placed.forEachIndexed { i, it -> it.placeRelative((room.maxWidth - it.width) * i / (labels.size - 1).coerceAtLeast(1), 0) }
        }
    }
}
