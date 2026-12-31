package com.eggfine.flymex

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlinx.coroutines.launch

/** Rows on one card. The next card or header follows after 16 dp. */
@Composable
fun FlymeGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val card = remember { FlymeCard() }
    CompositionLocalProvider(LocalFlymeCard provides card) {
        Column(modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 16.dp)
            .clip(RoundedCornerShape(10.dp)).background(LocalFlymeColors.current.cardSurface)
            .onPlaced { card.place = it }.padding(vertical = FlymeCardEdge), content = content)
    }
}

/** The header above a [FlymeGroup]. */
@Composable
fun FlymeSection(label: String, modifier: Modifier = Modifier) = FlymeText(label, LocalFlymeColors.current.secondaryText, 13.sp, 18.sp,
    modifier.padding(start = 32.dp, end = 20.dp, top = 18.dp, bottom = 8.dp).then(LocalFlymeRowModifier.current(label)),
    FontWeight.Medium)

@Composable
internal fun FlymeRow(
    title: String, summary: String?, modifier: Modifier, interaction: Modifier, enabled: Boolean = true, trailing: @Composable () -> Unit
) {
    val c = LocalFlymeColors.current
    // colorStateDisabled, for the title as well as for what stands below it
    val off = LocalFlymeTones.current.hint
    Row(modifier.fillMaxWidth()
        .then(LocalFlymeRowModifier.current(title))
        .then(interaction).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(Modifier.weight(1f)) {
            FlymeText(title, if (enabled) c.primaryText else off, 17.sp, 22.sp, weight = FontWeight.Medium)
            if (!summary.isNullOrBlank()) FlymeText(summary, if (enabled) c.secondaryText else off, 14.sp, 20.sp)
        }
        trailing()
    }
}

/** A row with a switch. The whole row can be tapped, the switch itself can also be dragged. One that is not [enabled] is pale. */
@Composable
fun FlymeToggle(
    title: String,
    summary: String? = null,
    checked: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    val c = LocalFlymeColors.current
    val tones = LocalFlymeTones.current
    val haptics = LocalHapticFeedback.current
    val travel = with(LocalDensity.current) { 18.dp.toPx() }
    val fling = with(LocalDensity.current) { 50.dp.toPx() }
    val scope = rememberCoroutineScope()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val slide = remember { Animatable(if (checked) 1f else 0f) }
    // Counts the drags, so that a switch whose change is refused goes back
    var drags by remember { mutableIntStateOf(0) }
    // Where the finger has it, the thumb may be a frame behind
    var pulled by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(checked, drags) {
        slide.animateTo(if (checked) 1f else 0f, spring(dampingRatio = if (checked) .81f else .69f, stiffness = 570f))
    }
    val change: (Boolean) -> Unit = { next ->
        if (next != checked) {
            haptics.performHapticFeedback(if (next) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
            onCheckedChange(next)
        }
    }
    FlymeRow(title, summary, modifier, Modifier.toggleable(checked, enabled, Role.Switch, onValueChange = change), enabled) {
        val position = slide.value
        // mz_switch_track_on_color_state and its other half: a quarter of the colour that is there, for the thumb only in the dark
        val track = lerp(tones.mark, c.accent, position.coerceIn(0f, 1f)).let { if (enabled) it else it.copy(it.alpha * .25f) }
        val thumb = if (enabled || !c.isDark) tones.onBrand else tones.onBrand.copy(.25f)
        Box(
            Modifier.size(40.dp, 22.dp).background(track, CircleShape)
                .draggable(
                    state = rememberDraggableState { delta ->
                        pulled = (pulled + delta / travel).coerceIn(0f, 1f)
                        scope.launch { slide.snapTo(pulled) }
                    },
                    orientation = Orientation.Horizontal, enabled = enabled, reverseDirection = rtl,
                    onDragStarted = { pulled = slide.value.coerceIn(0f, 1f) },
                    onDragStopped = { speed ->
                        val next = if (abs(speed) > fling) speed > 0 else pulled > .5f
                        change(next)
                        drags++
                        // Under a finger it stands at its end at once, only a tap lets it swing
                        slide.snapTo(if (next) 1f else 0f)
                    }
                ).padding(4.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Spacer(Modifier.offset(x = 18.dp * position).size(14.dp).background(thumb, CircleShape))
        }
    }
}

/** Leads on to something. The current value, where there is one, stands below the title. */
@Composable
fun FlymeAction(
    title: String,
    summary: String? = null,
    trailingContent: (@Composable RowScope.() -> Unit)? = null,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null
) = FlymeRow(title, summary, modifier, if (onClick != null) Modifier.clickable(enabled, onClick = onClick) else Modifier, enabled) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (trailingContent != null) trailingContent() else if (onClick != null) FlymeArrow()
    }
}

/**
 * One of several. The current value stands below the title, as on every list preference, or what is [shown] instead.
 * With [again], a touch on the option that is chosen already counts as well.
 */
@Composable
fun FlymeChoice(
    title: String,
    options: List<String>,
    selectedIndex: Int,
    shown: String? = options.getOrNull(selectedIndex),
    again: Boolean = false,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onSelectedIndexChange: (Int) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    FlymeRow(title, shown, modifier, Modifier.clickable(enabled) { open = true }, enabled) {
        FlymeIcon(FlymeIcons.Choice, null, LocalFlymeTones.current.strong, Modifier.size(24.dp))
    }
    FlymeChoiceSheet(open, title, options, selectedIndex, { open = false }, again, onSelectedIndexChange)
}

/** What a [FlymeAction] shows by itself, for one with other content of its own. */
@Composable
fun FlymeArrow() = FlymeIcon(FlymeIcons.Next, null, LocalFlymeTones.current.strong, Modifier.size(24.dp))
