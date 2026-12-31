package com.eggfine.flymex

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.onConsumedWindowInsetsChanged
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * A page with its title bar. [actions] are in the menu behind the three dots, [bottomBar] stays above the keyboard.
 * [content] fills all of the page below the title, also behind [bottomBar] and the navigation bar, and gets the padding
 * that keeps it clear of both. The first page of an app that cannot close itself has no way [back]. A [titleBar] stands in place of the title, the way back and the menu for a while, as [FlymeSelectBar] does.
 */
@Composable
fun FlymeScaffold(
    title: String,
    back: (() -> Unit)?,
    modifier: Modifier = Modifier,
    actions: List<FlymeMenuItem> = emptyList(),
    bottomBar: (@Composable () -> Unit)? = null,
    titleBar: (@Composable () -> Unit)? = null,
    content: @Composable (PaddingValues) -> Unit
) {
    val c = LocalFlymeColors.current
    // What the app around this page already keeps clear of the system bars
    var consumed by remember { mutableStateOf(WindowInsets(0)) }
    var barHeight by remember { mutableIntStateOf(0) }
    var menu by remember { mutableStateOf(false) }
    val toasts = remember { FlymeToasts() }
    val foot = remember { FootInsets() }
    val bar: @Composable () -> Unit = {
        if (bottomBar != null) Box(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().onSizeChanged { barHeight = it.height }) { bottomBar() }
    }
    val page: @Composable () -> Unit = {
        val sides = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
        val insets = if (bottomBar == null) sides.union(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)) else sides
        Box(Modifier.fillMaxSize()) { content(insets.exclude(consumed).union(foot).asPaddingValues()) }
    }
    // Without the empty pointerInput a touch would reach a page that lies below this one
    Box(modifier.fillMaxSize().background(c.pageBackground).pointerInput(Unit) {}.onConsumedWindowInsetsChanged { consumed = it }) {
        CompositionLocalProvider(LocalFlymeToasts provides toasts) {
            Column(Modifier.fillMaxSize()) {
                val top = Modifier.fillMaxWidth().statusBarsPadding().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                if (titleBar != null) Box(top) { titleBar() }
                else Row(
                    top.padding(horizontal = 8.dp).heightIn(min = 64.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (back != null) BarIcon(back) { FlymeIcon(FlymeIcons.Back, LocalFlymeTexts.current.back, c.primaryText, Modifier.size(24.dp)) }
                    FlymeText(title, c.primaryText, 20.sp, 26.sp,
                        Modifier.weight(1f).padding(start = if (back != null) 2.dp else 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp).semantics { heading() },
                        FontWeight.Medium, maxLines = 2)
                    if (actions.isNotEmpty()) Box {
                        BarIcon({ menu = true }) {
                            FlymeIcon(FlymeIcons.More, LocalFlymeTexts.current.more, if (menu) c.primaryText.copy(.2f) else c.primaryText,
                                Modifier.size(12.dp, 24.dp))
                        }
                        FlymeMenu(menu, LocalFlymeTexts.current.more, actions) { menu = false }
                    }
                }
                SubcomposeLayout(Modifier.weight(1f).fillMaxWidth()) { room ->
                    val barPart = subcompose(Slot.BAR, bar).firstOrNull()?.measure(room.copy(minHeight = 0))
                    // Has to be known before the content is measured. Only its layout reads this, so a moving bar composes nothing anew.
                    foot.height = barPart?.height ?: 0
                    val pagePart = subcompose(Slot.PAGE, page).first().measure(room)
                    layout(room.maxWidth, room.maxHeight) {
                        pagePart.place(0, 0)
                        barPart?.place(0, room.maxHeight - barPart.height)
                    }
                }
            }
        }
        FlymeToastHost(toasts, if (bottomBar == null) 0.dp else with(LocalDensity.current) { barHeight.toDp() })
    }
}

private enum class Slot { BAR, PAGE }

/** What the bottom bar covers. */
private class FootInsets : WindowInsets {
    var height by mutableIntStateOf(0)

    override fun getLeft(density: Density, layoutDirection: LayoutDirection) = 0
    override fun getTop(density: Density) = 0
    override fun getRight(density: Density, layoutDirection: LayoutDirection) = 0
    override fun getBottom(density: Density) = height
}

/** 48 dp to touch around an icon that starts 20 dp from the edge. */
@Composable
private fun BarIcon(click: () -> Unit, icon: @Composable () -> Unit) {
    Box(Modifier.size(48.dp).flymeIconLayer().clickable(remember { MutableInteractionSource() }, FlymeIconPress,
        role = Role.Button, onClick = click), contentAlignment = Alignment.Center) { icon() }
}
