package com.eggfine.flymex

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Flyme's filled seek bar has a 22 dp track, an inset 14 dp dot and no external thumb. [label] is its value in words,
 * and a touch on it can lead to an exact one: [onLabelClick]. [onFinish] follows when the finger leaves.
 */
@Composable
fun FlymeSeekBar(
    title: String, value: Float, range: ClosedFloatingPointRange<Float>, label: String,
    enabled: Boolean = true, onValueChange: (Float) -> Unit, onFinish: () -> Unit = {},
    onLabelClick: (() -> Unit)? = null, onReset: (() -> Unit)? = null, modifier: Modifier = Modifier
) {
    val c = LocalFlymeColors.current
    val tones = LocalFlymeTones.current
    val haptics = LocalHapticFeedback.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    var width by remember { mutableIntStateOf(0) }
    val radius = with(LocalDensity.current) { 11.dp.toPx() }
    val span = range.endInclusive - range.start
    val position = (value - range.start) / span
    var finger by remember { mutableFloatStateOf(0f) }
    var end by remember { mutableFloatStateOf(position) }
    val touch = remember { MutableInteractionSource() }
    val dragged by touch.collectIsDraggedAsState()
    var pressed by remember { mutableStateOf(false) }
    val swell by animateFloatAsState(if (pressed || dragged) 1.05f else 1f, spring(.89f, 250f), label = "Flyme seek bar")
    fun move(x: Float) {
        finger = x
        val raw = if (rtl) width - x else x
        val at = ((raw - radius) / (width - radius * 2).coerceAtLeast(1f)).coerceIn(0f, 1f)
        // Only the two ends can be felt.
        if (at != end && (at == 0f || at == 1f)) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        end = at
        onValueChange(range.start + span * at)
    }
    val tap by rememberUpdatedState<(Float) -> Unit> { move(it); onFinish() }
    Column(Modifier.fillMaxWidth().then(modifier).padding(horizontal = 16.dp).padding(bottom = 20.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 38.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SeekLabel(title, c.secondaryText, Modifier.weight(1f))
            if (onReset != null) SeekLabel(LocalFlymeTexts.current.reset, c.accent, Modifier.seekButton(true, onReset))
            SeekLabel(label, c.accent, if (onLabelClick != null) Modifier.seekButton(enabled, onLabelClick) else Modifier.padding(vertical = 10.dp))
        }
        Canvas(Modifier.fillMaxWidth().height(30.dp).onSizeChanged { width = it.width }
            .graphicsLayer { scaleX = swell; scaleY = swell }
            .semantics {
                contentDescription = title
                stateDescription = label
                if (enabled) setProgress { target ->
                    onValueChange(target.coerceIn(range))
                    onFinish()
                    true
                } else disabled()
            }.progressSemantics(value, range)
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
                onDragStarted = { move(it.x) }, onDragStopped = { onFinish() }
            )
        ) {
            val h = radius * 2f
            val top = center.y - radius
            val length = h + (size.width - h) * position.coerceIn(0f, 1f)
            val left = if (rtl) size.width - length else 0f
            drawRoundRect(tones.track, Offset(0f, top), Size(size.width, h), CornerRadius(radius))
            drawRoundRect(if (enabled) c.accent else c.accent.copy(.2f), Offset(left, top), Size(length, h), CornerRadius(radius))
            drawCircle(tones.onBrand, 7.dp.toPx(), Offset(if (rtl) left + radius else length - radius, center.y))
        }
    }
}

@Composable
internal fun SeekLabel(text: String, color: Color, modifier: Modifier) = FlymeText(text, color, 13.sp, 18.sp, modifier, FontWeight.Medium)

@Composable
internal fun Modifier.seekButton(enabled: Boolean, onClick: () -> Unit) = flymeIconLayer().clickable(remember { MutableInteractionSource() }, FlymeIconPress,
    enabled = enabled, role = Role.Button, onClick = onClick).padding(vertical = 10.dp)
