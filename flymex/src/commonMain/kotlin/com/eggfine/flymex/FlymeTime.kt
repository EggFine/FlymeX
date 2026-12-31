package com.eggfine.flymex

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * TimePicker2 of Flyme in a panel: two wheels that go round, always with 24 hours. [onTick] follows each step of a wheel,
 * for an app that wants a sound there.
 */
@Composable
fun FlymeTimeSheet(
    show: Boolean, title: String, hour: Int, minute: Int, onDismiss: () -> Unit, onTick: () -> Unit = {},
    onConfirm: (hour: Int, minute: Int) -> Unit
) =
    FlymeSheet(show, title, onDismiss, gap = 14.dp, toasts = true) {
        val hours = rememberWheel(0..23, hour)
        val minutes = rememberWheel(0..59, minute)
        val texts = LocalFlymeTexts.current
        // Hours come before minutes in every language.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            // On a low screen the wheels are cut at both ends, so that the buttons stay
            Row(Modifier.weight(1f, fill = false).align(Alignment.CenterHorizontally).clipToBounds()) {
                Wheel(hours, texts.hour, onTick)
                Wheel(minutes, texts.minute, onTick)
            }
        }
        FlymeAnswers(20.dp, onDismiss) { onConfirm(hours.value, minutes.value) }
    }

private const val ROWS = 5
/** Far enough from both ends for any thumb. */
private const val ROUNDS = 400
private val WheelRow = 40.dp

/** The row in the middle. Two lie above it. */
private val LazyListState.middle: Int get() {
    val height = layoutInfo.visibleItemsInfo.firstOrNull()?.size?.coerceAtLeast(1) ?: return firstVisibleItemIndex + ROWS / 2
    return firstVisibleItemIndex + ROWS / 2 + (firstVisibleItemScrollOffset.toFloat() / height).roundToInt()
}

/** Stands at one of [values]. A wheel that goes [round] begins again behind the last one, any other ends there. */
internal class WheelState(val values: IntRange, start: Int, private val round: Boolean) {
    private val count = values.last - values.first + 1
    /** Without an end there are empty rows, so that the first and the last value reach the middle. */
    val rows = if (round) count * ROUNDS else count + ROWS - 1
    val list = LazyListState(first(start))
    val value: Int get() = valueAt(list.middle) ?: values.first

    fun valueAt(row: Int): Int? = if (round) values.first + row.mod(count) else (values.first + row - ROWS / 2).takeIf { it in values }

    /** The row at the top while [value] is in the middle. */
    fun first(value: Int) =
        if (round) rows / 2 + (value - values.first).mod(count) - ROWS / 2 else value.coerceIn(values) - values.first
}

/** Other [values] make another wheel, which stands at [start] again. */
@Composable
internal fun rememberWheel(values: IntRange, start: Int, round: Boolean = true) =
    rememberSaveable(values, round, saver = Saver<WheelState, Int>({ it.value }) { WheelState(values, it, round) }) { WheelState(values, start, round) }

/** WheelPicker, five rows high. Its [unit] stands right of the number, [apart] from the middle, and a screen reader calls the wheel by its [name]. */
@Composable
internal fun Wheel(wheel: WheelState, unit: String, onTick: () -> Unit, width: Dp = 90.dp, apart: Dp = 21.dp, name: String = unit) {
    val state = wheel.list
    val c = LocalFlymeColors.current
    val feel = rememberClockTick()
    val tick by rememberUpdatedState { feel(); onTick() }
    val scope = rememberCoroutineScope()
    val pale = if (c.isDark) Color(0x1AFFFFFF) else Color(0x1A000000)
    val pixels = with(LocalDensity.current) { WheelRow.toPx() }
    val now by remember(wheel) { derivedStateOf { wheel.value } }
    LaunchedEffect(state) {
        var last = state.middle
        snapshotFlow { state.middle }.collect {
            if (it != last && state.isScrollInProgress) tick()
            last = it
        }
    }
    Box(Modifier.width(width).requiredHeight(WheelRow * ROWS).clearAndSetSemantics {
        contentDescription = name
        stateDescription = "$now"
        progressBarRangeInfo = wheel.values.run { ProgressBarRangeInfo(now.toFloat(), first.toFloat()..last.toFloat(), (last - first - 1).coerceAtLeast(0)) }
        setProgress { target -> scope.launch { state.scrollToItem(wheel.first(target.roundToInt().coerceIn(wheel.values))) }; true }
    }) {
        LazyColumn(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
            drawContent()
            // The list fades over one row at both ends. The end lies off the edge for the same reason as in FlymeMenu.
            drawRect(Brush.verticalGradient(0f to Color.Transparent, 1f / ROWS to Color.Black, 1f - 1f / ROWS to Color.Black, 1f to Color.Transparent,
                endY = size.height - 3f), blendMode = BlendMode.DstIn)
        }, state, flingBehavior = rememberSnapFlingBehavior(state), overscrollEffect = null) {
            items(wheel.rows) { i ->
                val value = wheel.valueAt(i)
                // How many rows it is away from the middle.
                val away = { abs((i - state.firstVisibleItemIndex - ROWS / 2) * pixels - state.firstVisibleItemScrollOffset) / pixels }
                Box(Modifier.fillMaxWidth().height(WheelRow).clickable(remember { MutableInteractionSource() }, null, value != null) { scope.launch { state.animateScrollToItem(i - ROWS / 2) } },
                    contentAlignment = Alignment.Center) {
                    val near by remember(wheel, i) { derivedStateOf { away().coerceIn(0f, 1f) } }
                    if (value != null) FlymeText(value.toString().padStart(2, '0'), lerp(c.primaryText, pale, near), 28.dp.asText(), 24.sp,
                        Modifier.graphicsLayer { scaleX = (1f - .15f * away()).coerceAtLeast(0f); scaleY = scaleX }, FontWeight.Medium, maxLines = 1)
                }
            }
        }
        FlymeText(unit, c.primaryText, 12.dp.asText(), 14.dp.asText(), Modifier.align(AbsoluteAlignment.CenterLeft).absolutePadding(left = width / 2 + apart, top = 9.dp), FontWeight.Bold, maxLines = 1)
    }
}
