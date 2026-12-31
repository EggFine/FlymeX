package com.eggfine.flymex

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * MultiChoiceView: stands in place of the title while several things of a list are being chosen, as `titleBar` of a
 * [FlymeScaffold]. [title] shows until something is chosen, then the [count]. Once all of [total] are chosen, the text at
 * the end takes them back: [onSelectAll] gets false.
 */
@Composable
fun FlymeSelectBar(
    title: String, count: Int, total: Int, onCancel: () -> Unit, modifier: Modifier = Modifier, onSelectAll: (Boolean) -> Unit
) {
    val texts = LocalFlymeTexts.current
    val all = total > 0 && count >= total
    val there = remember { Animatable(0f) }
    LaunchedEffect(Unit) { there.animateTo(1f, tween(200)) }
    Layout({
        SelectText(texts.cancel, 12, 7, true, onCancel)
        SelectText(if (all) texts.selectNone else texts.selectAll, 7, 12, total > 0) { onSelectAll(!all) }
        FlymeText(if (count > 0) texts.selected(count) else title, LocalFlymeColors.current.primaryText, 20.sp, 26.sp,
            Modifier.semantics { heading(); liveRegion = LiveRegionMode.Polite }, FontWeight.Medium, maxLines = 2, align = TextAlign.Center)
    }, modifier.fillMaxWidth().graphicsLayer { alpha = there.value }) { parts, limits ->
        val width = limits.maxWidth
        val loose = limits.copy(minWidth = 0, minHeight = 0)
        val (start, end) = parts.take(2).map { it.measure(loose.copy(maxWidth = width * 2 / 5)) }
        val middle = parts[2].measure(loose.copy(maxWidth = width - start.width - end.width))
        val height = maxOf(64.dp.roundToPx(), start.height, end.height, middle.height)
        // In the middle of the bar, unless it would touch one of the two texts
        val centred = (width - middle.width) / 2
        val x = if (centred >= start.width && centred + middle.width <= width - end.width) centred else start.width
        layout(width, height) {
            start.placeRelative(0, (height - start.height) / 2)
            end.placeRelative(width - end.width, (height - end.height) / 2)
            middle.placeRelative(x, (height - middle.height) / 2)
        }
    }
}

@Composable
private fun SelectText(text: String, before: Int, after: Int, enabled: Boolean, onClick: () -> Unit) =
    FlymeText(text, if (enabled) LocalFlymeColors.current.primaryText else LocalFlymeTones.current.hint, 17.sp, 22.sp,
        Modifier.padding(start = before.dp, end = after.dp).flymeIconLayer()
            .clickable(remember { MutableInteractionSource() }, FlymeIconPress, enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 13.dp),
        FontWeight.Medium, maxLines = 1)

/** Something that [FlymeSelectActions] can do with everything that is chosen. */
@Immutable
class FlymeSelectAction(val text: String, val icon: ImageVector, val enabled: Boolean = true, val onClick: () -> Unit)

/** The split action bar: what can be done with the chosen things, for the foot of a [FlymeScaffold]. It rises as it appears. */
@Composable
fun FlymeSelectActions(actions: List<FlymeSelectAction>, modifier: Modifier = Modifier) {
    val ink = LocalFlymeColors.current.primaryText
    val off = LocalFlymeTones.current.hint
    val away = remember { Animatable(1f) }
    LaunchedEffect(Unit) { away.animateTo(0f, tween(260, easing = BarRise)) }
    FootBar(modifier, Modifier.graphicsLayer { translationY = size.height * away.value }) {
        actions.forEach { action ->
            BarItem(action.text, action.icon, if (action.enabled) ink else off,
                Modifier.clickable(remember { MutableInteractionSource() }, FlymeIconPress, action.enabled, role = Role.Button, onClick = action.onClick))
        }
    }
}

private val BarRise = CubicBezierEasing(.2f, .028f, .1f, 1f)
