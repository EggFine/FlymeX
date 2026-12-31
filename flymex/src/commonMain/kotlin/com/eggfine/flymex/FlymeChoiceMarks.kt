package com.eggfine.flymex

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.toPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val TickCurve = CubicBezierEasing(.2f, .3f, .21f, .97f)
private val TickWay = listOf(Offset(5.4f, 11.4f), Offset(9.7f, 15.7f), Offset(18.9f, 6.5f))

/** [FlymeIcons.Chosen], drawn up to the part [to] of its length. */
private fun tick(to: Float): Path {
    val (start, bend, end) = TickWay
    val first = (bend - start).getDistance()
    val second = (end - bend).getDistance()
    val way = to * (first + second)
    val points = if (way <= first) listOf(start, lerp(start, bend, way / first)) else listOf(start, bend, lerp(bend, end, (way - first) / second))
    return PathBuilder().apply { line(2.3f, *points.flatMap { listOf(it.x, it.y) }.toFloatArray()) }.nodes.toPath()
}

/** Only one can be chosen: Flyme has no ring for it, but a tick in the accent that draws itself. The others stay empty. */
@Composable
fun FlymeRadio(selected: Boolean, enabled: Boolean = true, modifier: Modifier = Modifier) {
    val accent = LocalFlymeColors.current.accent
    val length = remember { Animatable(1f) }
    val ink = remember { Animatable(if (selected) 1f else 0f) }
    LaunchedEffect(selected) {
        if (!selected) ink.animateTo(0f, tween(160, easing = TickCurve))
        else if (ink.value < 1f) {
            length.snapTo(0f)
            ink.snapTo(1f)
            length.animateTo(1f, tween(200, easing = TickCurve))
        }
    }
    Canvas(modifier.size(24.dp)) {
        if (ink.value > 0f && length.value > .02f) scale(size.minDimension / 24f, Offset.Zero) {
            drawPath(tick(length.value), if (enabled) accent else accent.copy(.2f), ink.value)
        }
    }
}

/** SelectorWithWidgetPreference: one choice of several as a row, its mark in front. All of them together are a [selectableGroup]. */
@Composable
fun FlymeRadioRow(
    title: String, selected: Boolean, summary: String? = null, enabled: Boolean = true, modifier: Modifier = Modifier, onSelect: () -> Unit
) {
    val c = LocalFlymeColors.current
    Row(modifier.fillMaxWidth().then(LocalFlymeRowModifier.current(title))
        .selectable(selected, enabled, Role.RadioButton, onClick = onSelect).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        FlymeRadio(selected, enabled)
        Column(Modifier.weight(1f).alpha(if (enabled) 1f else .2f)) {
            FlymeText(title, c.primaryText, 17.sp, 22.sp, weight = FontWeight.Medium)
            if (!summary.isNullOrBlank()) FlymeText(summary, c.secondaryText, 14.sp, 20.sp)
        }
    }
}

/**
 * WeekdayPicker of an alarm. The days count from 0 for Monday to 6 for Sunday, whichever the week starts with, which is [first].
 * A finger that moves along switches every day it comes to.
 */
@Composable
fun FlymeWeekdays(chosen: Set<Int>, first: Int = 0, enabled: Boolean = true, modifier: Modifier = Modifier, onChange: (Set<Int>) -> Unit) {
    val c = LocalFlymeColors.current
    val tones = LocalFlymeTones.current
    val texts = LocalFlymeTexts.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val days by rememberUpdatedState(chosen)
    val change by rememberUpdatedState(onChange)
    fun Set<Int>.switched(day: Int) = if (day in this) this - day else this + day
    Row(modifier.fillMaxWidth().pointerInput(enabled, first, rtl) {
        if (enabled) awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val moved = awaitHorizontalTouchSlopOrCancellation(down.id) { it, _ -> it.consume() } ?: return@awaitEachGesture
            var now = days
            var last = -1
            var before = -1
            fun day(place: Int) = ((if (rtl) 6 - place else place) + first) % 7
            fun enter(x: Float) {
                val place = (x * 7 / size.width).toInt().coerceIn(0, 6)
                if (place == last) return
                // A fast finger is not seen on every day it passes
                while (last != place) {
                    val next = if (last < 0) place else if (place > last) last + 1 else last - 1
                    // Turning back also takes back the day that is left
                    if (next == before) now = now.switched(day(last))
                    before = last
                    last = next
                    now = now.switched(day(next))
                }
                change(now)
            }
            enter(down.position.x)
            enter(moved.position.x)
            horizontalDrag(down.id) { enter(it.position.x); it.consume() }
        }
    }) {
        repeat(7) { place ->
            val day = (place + first) % 7
            val on = day in chosen
            val source = remember { MutableInteractionSource() }
            Box(Modifier.weight(1f).toggleable(on, source, null, enabled, Role.Checkbox) { onChange(chosen.switched(day)) }
                .semantics { contentDescription = texts.weekdayNames[day] }, contentAlignment = Alignment.Center) {
                Box(Modifier.widthIn(min = 31.dp).heightIn(min = 34.dp).clip(RoundedCornerShape(6.dp))
                    .background(if (!on) tones.track else if (enabled) c.accent else tones.soft)
                    .indication(source, LocalIndication.current).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
                    val ink = if (enabled) if (on) tones.onBrand else c.primaryText else if (on) c.accent.copy(.3f) else tones.hint
                    FlymeText(texts.weekdays[day], ink, 13.sp, 18.sp, maxLines = 1)
                }
            }
        }
    }
}

/** LabelLayout: short names that wrap, one of them chosen, or none with -1. They lie on the page itself instead of a card. */
@Composable
fun FlymeChips(names: List<String>, selected: Int, enabled: Boolean = true, modifier: Modifier = Modifier, onSelect: (Int) -> Unit) =
    Chips(names, { it == selected }, enabled, modifier.selectableGroup()) { i, on ->
        Modifier.selectable(on, enabled, Role.RadioButton) { onSelect(i) }
    }

/** The same where several can be [chosen]. */
@Composable
fun FlymeChips(names: List<String>, chosen: Set<Int>, enabled: Boolean = true, modifier: Modifier = Modifier, onChange: (Set<Int>) -> Unit) =
    Chips(names, { it in chosen }, enabled, modifier) { i, on ->
        Modifier.toggleable(on, enabled, Role.Checkbox) { onChange(if (it) chosen + i else chosen - i) }
    }

@Composable
private fun Chips(names: List<String>, isOn: (Int) -> Boolean, enabled: Boolean, modifier: Modifier, touch: @Composable (Int, Boolean) -> Modifier) {
    val c = LocalFlymeColors.current
    val soft = LocalFlymeTones.current.soft
    FlowRow(modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        names.forEachIndexed { i, name ->
            val on = isOn(i)
            val ink = if (on) c.accent else c.primaryText
            FlymeText(name, if (enabled) ink else ink.copy(.3f), 15.sp, 20.sp,
                Modifier.clip(RoundedCornerShape(8.dp)).background(if (on) soft else c.cardSurface).then(touch(i, on))
                    .padding(horizontal = 14.dp, vertical = 10.dp), FontWeight.Medium, maxLines = 1)
        }
    }
}
