package com.eggfine.flymex

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.collectLatest

/**
 * MzActionBarTabContainer: names side by side, with a short line that slides below the chosen one. Where there are more than
 * fit, they scroll and the chosen one moves to the middle.
 */
@Composable
fun FlymeSlideTabs(names: List<String>, selected: Int, modifier: Modifier = Modifier, onSelect: (Int) -> Unit) {
    val c = LocalFlymeColors.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val scroll = rememberScrollState()
    val strip = remember { TabStrip(selected) }
    val chosen by rememberUpdatedState(selected)
    LaunchedEffect(selected) { strip.slideTo(selected) }
    LaunchedEffect(scroll, rtl) {
        var shown = -1
        snapshotFlow { Triple(chosen, strip.middles, scroll.viewportSize) }.collectLatest { (tab, middles, room) ->
            val middle = middles.getOrNull(tab) ?: return@collectLatest
            val moves = shown >= 0 && shown != tab
            shown = tab
            val place = ((if (rtl) strip.width - middle else middle) - room / 2f).roundToInt().coerceIn(0, scroll.maxValue)
            // At first, and when the room changes, it is simply there
            if (moves) scroll.animateScrollTo(place, tween(250)) else scroll.scrollTo(place)
        }
    }
    // As in the firmware: two names stand further apart, three to five share the room evenly
    val side = if (names.size == 2) 42.dp else 17.dp
    val least = when (names.size) { 3 -> 108.dp; 4 -> 81.dp; 5 -> 63.dp; else -> 46.dp }
    Layout({
        names.forEachIndexed { i, name ->
            val on = i == selected
            Box(Modifier.widthIn(min = least).heightIn(min = 39.dp)
                .selectable(on, remember { MutableInteractionSource() }, null, role = Role.Tab) { onSelect(i) }
                .padding(horizontal = side, vertical = TabFoot), Alignment.Center) {
                FlymeText(name, if (on) c.accent else c.primaryText, 16.sp, 21.sp, Modifier.widthIn(max = 180.dp), FontWeight.Medium, maxLines = 1)
            }
        }
    }, modifier.fillMaxWidth().fadeAtEnds(scroll, rtl).horizontalScroll(scroll, overscrollEffect = null).selectableGroup().drawBehind {
        val line = strip.line(10.dp.toPx(), 14.dp.toPx()) ?: return@drawBehind
        drawRoundRect(c.accent, Offset(line.left, size.height - TabFoot.toPx()), Size(line.right - line.left, 3.dp.toPx()), CornerRadius(1.5.dp.toPx()))
    }) { tabs, limits ->
        val parts = tabs.map { it.measure(Constraints(maxHeight = limits.maxHeight)) }
        val all = parts.sumOf { it.width }
        // The scrolling hands down the visible room as the least width
        val width = maxOf(all, limits.minWidth)
        val height = maxOf(parts.maxOfOrNull { it.height } ?: 0, limits.minHeight)
        var x = (width - all) / 2
        val places = parts.map { part -> x.also { x += part.width } }
        strip.width = width
        strip.middles = parts.mapIndexed { i, part -> (places[i] + part.width / 2f).let { if (rtl) width - it else it } }
        layout(width, height) { parts.forEachIndexed { i, part -> part.placeRelative(places[i], (height - part.height) / 2) } }
    }
}

/** The line begins right below the names. */
private val TabFoot = 9.dp

private val LineMove = CubicBezierEasing(.17f, .17f, .2f, 1f)
private val LineStretch = CubicBezierEasing(.33f, 0f, .83f, .83f)

internal class TabLine(val left: Float, val right: Float)

/** The end that leads takes the way, the other one follows, so that the line grows by up to [stretch] at first. */
internal fun slideTabLine(time: Float, from: TabLine, to: TabLine, wide: Float, stretch: Float): TabLine {
    val more = if (time < .325f) LineStretch.transform(time / .325f) else LineMove.transform((1f - time) / .675f)
    val long = wide + more * stretch
    val way = LineMove.transform(time)
    return if (to.left >= from.left) lerp(from.right, to.right, way).let { TabLine(it - long, it) }
        else lerp(from.left, to.left, way).let { TabLine(it, it + long) }
}

/** Where the tabs lie, counted from the left, and where the line is between them. */
@Stable
private class TabStrip(start: Int) {
    var middles by mutableStateOf(emptyList<Float>())
    var width by mutableIntStateOf(0)
    private var target by mutableIntStateOf(start)
    private var from by mutableStateOf<TabLine?>(null)
    private val time = Animatable(1f)
    private var last: TabLine? = null

    fun line(wide: Float, stretch: Float): TabLine? {
        val to = middles.getOrNull(target)?.let { TabLine(it - wide / 2, it + wide / 2) } ?: return null
        val start = from
        return (if (start == null || time.value >= 1f) to else slideTabLine(time.value, start, to, wide, stretch)).also { last = it }
    }

    suspend fun slideTo(tab: Int) {
        if (tab == target) return
        // Another touch takes the line from where it just was
        from = last
        target = tab
        time.snapTo(0f)
        time.animateTo(1f, tween(400, easing = LinearEasing))
    }
}

/** Names that go on beyond an edge fade there over 25 dp. */
private fun Modifier.fadeAtEnds(scroll: ScrollState, rtl: Boolean) = flymeIconLayer().drawWithContent {
    drawContent()
    val long = 25.dp.toPx()
    val before = (scroll.value / long).coerceAtMost(1f)
    val after = ((scroll.maxValue - scroll.value) / long).coerceIn(0f, 1f)
    fun fade(strength: Float, atLeft: Boolean) {
        if (strength <= 0f) return
        val edge = Color.Black.copy(1f - strength)
        val start = if (atLeft) 0f else size.width - long
        drawRect(Brush.horizontalGradient(if (atLeft) listOf(edge, Color.Black) else listOf(Color.Black, edge), start, start + long),
            Offset(start, 0f), Size(long, size.height), blendMode = BlendMode.DstIn)
    }
    fade(if (rtl) after else before, atLeft = true)
    fade(if (rtl) before else after, atLeft = false)
}
