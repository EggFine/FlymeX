package com.eggfine.flymex

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** An empty tray, drawn for this library. */
private val Tray = FlymeIcons.icon("Tray") {
    line(1.2f, 7.2f, 5f, 3f, 13.6f)
    line(1.2f, 16.8f, 5f, 21f, 13.6f)
    line(1.2f, 6.8f, 5.4f, 17.2f, 5.4f)
    line(1.2f, 3f, 13f, 3f, 19.4f)
    line(1.2f, 21f, 13f, 21f, 19.4f)
    line(1.2f, 2.4f, 18.8f, 21.6f, 18.8f)
    line(1.2f, 2.4f, 13.4f, 8.6f, 13.4f)
    line(1.2f, 15.4f, 13.4f, 21.6f, 13.4f)
    line(1.2f, 8.2f, 13.2f, 9.6f, 15.8f)
    line(1.2f, 15.8f, 13.2f, 14.4f, 15.8f)
    line(1.2f, 9.2f, 15.6f, 14.8f, 15.6f)
}

/** Where MzPAGEmptyLayout stands on a page: 57 parts of the free room above it and 100 below. */
private val Place = BiasAlignment(0f, 57 * 2 / 157f - 1f)

/**
 * MzPAGEmptyLayout: what a page says while it has no content. Given the size of the page, it stands a little above the middle.
 * [icon] has room for 120 by 120 dp, and null leaves it out. The words fade in.
 */
@Composable
fun FlymeEmpty(
    title: String, summary: String? = null, modifier: Modifier = Modifier, action: String? = null, onAction: () -> Unit = {},
    icon: (@Composable () -> Unit)? = { FlymeIcon(Tray, null, LocalFlymeTones.current.mark, Modifier.size(80.dp)) }
) {
    val c = LocalFlymeColors.current
    val fade = remember { Animatable(0f) }
    LaunchedEffect(Unit) { fade.animateTo(1f, tween(500, easing = CubicBezierEasing(.33f, 0f, .67f, 1f))) }
    Box(modifier, Place) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (icon != null) Box(Modifier.size(120.dp), Alignment.Center) { icon() }
            Column(Modifier.graphicsLayer { alpha = fade.value }.padding(horizontal = 64.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                FlymeText(title, c.secondaryText, 14.sp, 20.sp, weight = FontWeight.Medium, align = TextAlign.Center)
                if (!summary.isNullOrBlank()) FlymeText(summary, c.secondaryText, 14.sp, 20.sp, Modifier.padding(top = 4.dp), align = TextAlign.Center)
                if (action != null) Box(Modifier.padding(top = 24.dp).flymeIconLayer()
                    .clickable(remember { MutableInteractionSource() }, FlymeIconPress, role = Role.Button, onClick = onAction)
                    .background(LocalFlymeTones.current.soft, CircleShape).widthIn(min = 56.dp).heightIn(min = 26.dp).padding(horizontal = 15.dp, vertical = 3.dp),
                    Alignment.Center) { FlymeText(action, c.accent, 13.sp, 18.sp, weight = FontWeight.Medium, align = TextAlign.Center) }
            }
        }
    }
}
