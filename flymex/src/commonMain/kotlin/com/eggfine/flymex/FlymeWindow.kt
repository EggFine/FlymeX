package com.eggfine.flymex

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics

/**
 * Lies above the page and brings no dim or motion of its own. It stays for as long as [leave] takes after [show] turned false.
 * [onDark] says what lies behind the system bars. One that covers the page has to show the messages of the page itself: [toasts].
 */
@Composable
fun FlymeWindow(
    show: Boolean, onDismiss: () -> Unit, enter: suspend () -> Unit, leave: suspend () -> Unit,
    onDark: Boolean = LocalFlymeColors.current.isDark, toasts: Boolean = false, content: @Composable () -> Unit
) {
    var open by remember { mutableStateOf(false) }
    SideEffect { if (show) open = true }
    if (!show && !open) return
    FlymeDialog(onDismiss, onDark) {
        LaunchedEffect(show) {
            if (show) enter() else {
                leave()
                open = false
            }
        }
        val messages = LocalFlymeToasts.current
        if (toasts && messages != null) Box(Modifier.fillMaxSize()) {
            content()
            FlymeToastHost(messages)
        } else content()
    }
}

/** Shades the page behind a [FlymeWindow] and closes it on a touch. */
@Composable
fun FlymeScrim(color: Color, amount: () -> Float, onDismiss: () -> Unit) {
    Spacer(Modifier.fillMaxSize().drawBehind { drawRect(color, alpha = amount().coerceIn(0f, 1f)) }
        .clickable(remember { MutableInteractionSource() }, null, onClick = onDismiss).clearAndSetSemantics {})
}
