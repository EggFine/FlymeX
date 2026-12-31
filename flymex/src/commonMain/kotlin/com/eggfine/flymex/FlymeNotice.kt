package com.eggfine.flymex

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** An exclamation mark in a ring, drawn for this library. */
private val Warning = FlymeIcons.icon("Warning") {
    ring(12f, 12f, 10.5f, 8.3f)
    line(2.4f, 12f, 6.8f, 12f, 13.6f)
    ring(12f, 16.6f, 1.4f)
}

/**
 * ContentToastLayout: something the reader should know, above the content of a page. [onAction] belongs to the [action] at its
 * end. Without a name for it there is an arrow, and the whole bar leads on. With [onClose] there is a cross to take it away.
 */
@Composable
fun FlymeNotice(
    text: String, modifier: Modifier = Modifier, action: String? = null, onAction: (() -> Unit)? = null, warning: Boolean = false,
    onClose: (() -> Unit)? = null
) {
    val c = LocalFlymeColors.current
    val strong = LocalFlymeTones.current.strong
    val red = Color(0xFFDB594C)
    val shape = RoundedCornerShape(8.dp)
    // In full black the wide shadow of the firmware would be a dark cloud
    val high = if (shadowsHaveColor) 30.dp else 6.dp
    Row(modifier.fillMaxWidth().padding(20.dp).wrapContentWidth().widthIn(max = 320.dp).fillMaxWidth()
        .shadow(high, shape, ambientColor = Color.Black.copy(.2f), spotColor = Color.Black.copy(.2f))
        .background(if (warning && !c.isDark) Color(0xFFF2F2F2) else c.cardSurface, shape).heightIn(min = 50.dp)
        .then(if (onAction != null && action == null) Modifier.clickable(role = Role.Button, onClick = onAction) else Modifier)
        .semantics { liveRegion = LiveRegionMode.Polite }.padding(start = 18.dp, end = if (onClose != null) 8.dp else 0.dp),
        verticalAlignment = Alignment.CenterVertically) {
        if (warning) FlymeIcon(Warning, null, red, Modifier.padding(end = 8.dp).size(16.dp))
        FlymeText(text, if (warning) red else c.primaryText, 14.sp, 21.sp, Modifier.weight(1f).padding(vertical = 18.dp), FontWeight.Medium)
        val end = if (onClose != null) 8.dp else 18.dp
        if (onAction != null && action != null) FlymeText(action, c.accent, 14.sp, 19.sp, Modifier.flymeIconLayer()
            .clickable(remember { MutableInteractionSource() }, FlymeIconPress, role = Role.Button, onClick = onAction)
            .padding(start = 20.dp, end = end, top = 12.dp, bottom = 12.dp), FontWeight.Medium, maxLines = 1)
        else if (onAction != null) FlymeIcon(FlymeIcons.Next, null, if (warning) red else strong, Modifier.padding(start = 20.dp, end = end).size(24.dp))
        else if (onClose == null) Spacer(Modifier.width(18.dp))
        if (onClose != null) FlymeCross(strong, onClose)
    }
}
