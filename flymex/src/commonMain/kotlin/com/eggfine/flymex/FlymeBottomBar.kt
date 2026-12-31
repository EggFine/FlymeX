package com.eggfine.flymex

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * A section of the app in a [FlymeBottomBar]. While it is open it shows [selectedIcon]. A [badge] lies on the upper outer
 * corner of the icon: a small one, as a dot, within it, a larger one, as a number, around it.
 */
@Immutable
class FlymeBottomItem(
    val text: String, val icon: ImageVector, val selectedIcon: ImageVector = icon, val enabled: Boolean = true,
    val badge: (@Composable () -> Unit)? = null
)

/**
 * BottomNavigationView: the main sections of an app, for the foot of a [FlymeScaffold]. Its ground reaches behind the
 * navigation bar. In a window that is wider than high, the name stands beside the icon.
 */
@Composable
fun FlymeBottomBar(items: List<FlymeBottomItem>, selected: Int, modifier: Modifier = Modifier, onSelect: (Int) -> Unit) =
    FootBar(modifier, Modifier.selectableGroup()) {
        val c = LocalFlymeColors.current
        val off = LocalFlymeTones.current.hint
        items.forEachIndexed { i, item ->
            val on = i == selected
            BarItem(item.text, if (on) item.selectedIcon else item.icon, if (!item.enabled) off else if (on) c.accent else c.primaryText,
                Modifier.selectable(on, remember { MutableInteractionSource() }, FlymeIconPress, item.enabled, Role.Tab) { onSelect(i) }, item.badge)
        }
    }

/** What [FlymeBottomBar] and [FlymeSelectActions] stand on. The items of the latter move in it. */
@Composable
internal fun FootBar(modifier: Modifier, inner: Modifier, items: @Composable RowScope.() -> Unit) {
    val ground = LocalFlymeColors.current.pageBackground
    // Down to the edge of the screen, whatever the navigation bar takes up
    Row(modifier.fillMaxWidth().drawBehind { drawRect(ground, size = Size(size.width, size.height * 3)) }
        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)).padding(horizontal = 20.dp).then(inner),
        verticalAlignment = Alignment.CenterVertically, content = items)
}

@Composable
internal fun RowScope.BarItem(text: String, icon: ImageVector, ink: Color, interaction: Modifier, badge: (@Composable () -> Unit)? = null) {
    val window = LocalWindowInfo.current.containerSize
    val item = Modifier.weight(1f).heightIn(min = 64.dp).flymeIconLayer().then(interaction)
    val image = @Composable { Badged(badge) { FlymeIcon(icon, null, ink, Modifier.size(24.dp)) } }
    val name = @Composable { FlymeText(text, ink, 10.sp, 13.sp, Modifier.padding(horizontal = 5.dp), FontWeight.Medium, maxLines = 1) }
    if (window.width > window.height) Row(item, Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) { image(); name() }
    else Column(item, Arrangement.spacedBy(2.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) { image(); name() }
}

/** The room that a badge takes does not move the icon. */
@Composable
private fun Badged(badge: (@Composable () -> Unit)?, icon: @Composable () -> Unit) =
    Layout({ icon(); if (badge != null) Box { badge() } }) { parts, limits ->
        val image = parts[0].measure(limits)
        val mark = parts.getOrNull(1)?.measure(Constraints())
        layout(image.width, image.height) {
            image.placeRelative(0, 0)
            if (mark != null) {
                if (mark.height <= 12.dp.roundToPx()) mark.placeRelative(image.width - mark.width, 0)
                else mark.placeRelative(image.width - mark.width / 2, -mark.height / 2)
            }
        }
    }
