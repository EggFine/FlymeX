package com.eggfine.flymex

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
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
        val hours = rememberWheel(24, hour)
        val minutes = rememberWheel(60, minute)
        val texts = LocalFlymeTexts.current
        // Hours come before minutes in every language.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            // On a low screen the wheels are cut at both ends, so that the buttons stay
            Row(Modifier.weight(1f, fill = false).align(Alignment.CenterHorizontally).clipToBounds()) {
                Wheel(hours, 24, texts.hour, onTick)
                Wheel(minutes, 60, texts.minute, onTick)
            }
        }
        FlymeAnswers(20.dp, onDismiss) { onConfirm(hours.middle.mod(24), minutes.middle.mod(60)) }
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

@Composable
private fun rememberWheel(count: Int, start: Int) = rememberLazyListState(count * ROUNDS / 2 + start.mod(count) - ROWS / 2)

@Composable
private fun Wheel(state: LazyListState, count: Int, unit: String, onTick: () -> Unit) {
    val c = LocalFlymeColors.current
    val feel = rememberClockTick()
    val tick by rememberUpdatedState { feel(); onTick() }
    val scope = rememberCoroutineScope()
    val pale = if (c.isDark) Color(0x1AFFFFFF) else Color(0x1A000000)
    val pixels = with(LocalDensity.current) { WheelRow.toPx() }
    val now by remember(state) { derivedStateOf { state.middle.mod(count) } }
    LaunchedEffect(state) {
        var last = state.middle
        snapshotFlow { state.middle }.collect {
            if (it != last && state.isScrollInProgress) tick()
            last = it
        }
    }
    Box(Modifier.width(90.dp).requiredHeight(WheelRow * ROWS).clearAndSetSemantics {
        contentDescription = unit
        stateDescription = "$now"
        progressBarRangeInfo = ProgressBarRangeInfo(now.toFloat(), 0f..count - 1f, count - 2)
        setProgress { target -> scope.launch { state.scrollToItem(count * ROUNDS / 2 + target.roundToInt().coerceIn(0, count - 1) - ROWS / 2) }; true }
    }) {
        LazyColumn(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
            drawContent()
            // The list fades over one row at both ends.
            drawRect(Brush.verticalGradient(0f to Color.Transparent, 1f / ROWS to Color.Black, 1f - 1f / ROWS to Color.Black, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
        }, state, flingBehavior = rememberSnapFlingBehavior(state), overscrollEffect = null) {
            items(count * ROUNDS) { i ->
                // How many rows it is away from the middle.
                val away = { abs((i - state.firstVisibleItemIndex - ROWS / 2) * pixels - state.firstVisibleItemScrollOffset) / pixels }
                Box(Modifier.fillMaxWidth().height(WheelRow).clickable(remember { MutableInteractionSource() }, null) { scope.launch { state.animateScrollToItem(i - ROWS / 2) } },
                    contentAlignment = Alignment.Center) {
                    val near by remember(i) { derivedStateOf { away().coerceIn(0f, 1f) } }
                    FlymeText((i % count).toString().padStart(2, '0'), lerp(c.primaryText, pale, near), 28.dp.asText(), 24.sp,
                        Modifier.graphicsLayer { scaleX = (1f - .15f * away()).coerceAtLeast(0f); scaleY = scaleX }, FontWeight.Medium, maxLines = 1)
                }
            }
        }
        FlymeText(unit, c.primaryText, 12.dp.asText(), 14.dp.asText(), Modifier.align(Alignment.CenterStart).padding(start = 66.dp, top = 9.dp), FontWeight.Bold, maxLines = 1)
    }
}
