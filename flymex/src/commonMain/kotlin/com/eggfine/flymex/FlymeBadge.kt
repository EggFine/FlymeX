package com.eggfine.flymex

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The line around a badge that lies on something. */
private val LocalBadgeEdge = staticCompositionLocalOf { 0.dp }

private object Dot

/** NewMessageView: a short word on red, or only a dot where there is no [text]. */
@Composable
fun FlymeBadge(text: String? = null, modifier: Modifier = Modifier) {
    val ground = LocalFlymeTones.current.error
    val ink = if (LocalFlymeColors.current.isDark) Color(0xFFFFEDEA) else Color.White
    val edge = LocalBadgeEdge.current
    val rim = if (edge > 0.dp) Modifier.background(ink, CircleShape).padding(edge) else Modifier
    if (text.isNullOrEmpty()) {
        val name = LocalFlymeTexts.current.unread
        Spacer(modifier.layoutId(Dot).semantics { contentDescription = name }.then(rim).size(8.dp).background(ground, CircleShape))
    } else Box(modifier.then(rim).background(ground, CircleShape).widthIn(min = 18.dp).heightIn(min = 18.dp)
        .padding(horizontal = if (edge > 0.dp) 3.dp else 5.dp, vertical = 2.dp), Alignment.Center) {
        FlymeText(text, ink, 10.sp, 14.sp, weight = FontWeight.Bold, maxLines = 1)
    }
}

/** How many there are. None at all shows nothing, and more than [max] show as `99+`. */
@Composable
fun FlymeBadge(count: Int, modifier: Modifier = Modifier, max: Int = 99) {
    if (count > 0) FlymeBadge(if (count > max) "$max+" else "$count", modifier)
}

/**
 * NewBadgeView: lays a [FlymeBadge] on the upper outer corner of an icon, set off by a fine line. A dot stays inside the corner,
 * and a number reaches beyond it without taking up room.
 */
@Composable
fun FlymeBadgeBox(badge: @Composable () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) = Layout(listOf(
    { Box(propagateMinConstraints = true) { content() } },
    { CompositionLocalProvider(LocalBadgeEdge provides 1.dp, content = badge) }
), modifier) { (icons, badges), room ->
    val icon = icons.first().measure(room)
    val mark = badges.firstOrNull()
    val part = mark?.measure(room.copy(minWidth = 0, minHeight = 0, maxWidth = Constraints.Infinity))
    layout(icon.width, icon.height) {
        icon.placeRelative(0, 0)
        if (part != null) {
            if (mark.layoutId == Dot) part.placeRelative(icon.width - part.width, 0)
            else part.placeRelative(icon.width - part.width / 2 - 2.dp.roundToPx(), 3.dp.roundToPx() - part.height / 2)
        }
    }
}
