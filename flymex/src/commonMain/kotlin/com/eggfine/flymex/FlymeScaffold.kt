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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * A page with its title bar. [bottomBar] stays above the keyboard.
 * [content] fills the space between them and gets the padding that keeps it clear of the system bars.
 */
@Composable
fun FlymeScaffold(
    title: String,
    back: () -> Unit,
    modifier: Modifier = Modifier,
    bottomBar: (@Composable () -> Unit)? = null,
    content: @Composable (PaddingValues) -> Unit
) {
    val c = LocalFlymeColors.current
    // What the app around this page already keeps clear of the system bars
    var consumed by remember { mutableStateOf(WindowInsets(0)) }
    // Without the empty pointerInput a touch would reach a page that lies below this one
    Column(modifier.fillMaxSize().background(c.pageBackground).pointerInput(Unit) {}.onConsumedWindowInsetsChanged { consumed = it }) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(horizontal = 8.dp).heightIn(min = 64.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BarIcon(back) { FlymeIcon(FlymeIcons.Back, LocalFlymeTexts.current.back, c.primaryText, Modifier.size(24.dp)) }
            FlymeText(title, c.primaryText, 20.sp, 26.sp,
                Modifier.weight(1f).padding(start = 2.dp, end = 12.dp, top = 8.dp, bottom = 8.dp).semantics { heading() },
                FontWeight.Medium, maxLines = 2)
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            val sides = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
            val insets = if (bottomBar == null) sides.union(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)) else sides
            content(insets.exclude(consumed).asPaddingValues())
        }
        if (bottomBar != null) Box(Modifier.fillMaxWidth().navigationBarsPadding().imePadding()) { bottomBar() }
    }
}

/** 48 dp to touch around an icon that starts 20 dp from the edge. */
@Composable
private fun BarIcon(click: () -> Unit, icon: @Composable () -> Unit) {
    Box(Modifier.size(48.dp).flymeIconLayer().clickable(remember { MutableInteractionSource() }, FlymeIconPress,
        role = Role.Button, onClick = click), contentAlignment = Alignment.Center) { icon() }
}
