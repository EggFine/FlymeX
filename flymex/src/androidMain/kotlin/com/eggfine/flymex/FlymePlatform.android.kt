package com.eggfine.flymex

import android.icu.text.AlphabeticIndex
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.WindowManager
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.contextmenu.data.TextContextMenuItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalAccessorScope
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusTarget
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.window.PopupProperties
import androidx.core.view.WindowCompat
import java.util.Locale

@Composable
internal actual fun FlymeDialog(onDismiss: () -> Unit, onDark: Boolean, content: @Composable () -> Unit) =
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        DisposableEffect(window) {
            window?.setWindowAnimations(0)
            window?.setDimAmount(0f)
            onDispose { }
        }
        LaunchedEffect(window, onDark) {
            if (window != null) WindowCompat.getInsetsController(window, window.decorView).run {
                isAppearanceLightStatusBars = !onDark
                isAppearanceLightNavigationBars = !onDark
            }
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) FocusDecoy()
        content()
    }

/**
 * Before Android 9 a window gives something the focus even in touch mode, and a text field opens the keyboard with it.
 * This takes the focus instead. The search for it starts at the top left corner and passes over what has no size.
 */
@Composable
private fun FocusDecoy() {
    val mode = LocalInputModeManager.current
    Spacer(Modifier.size(1.dp).focusProperties { canFocus = mode.inputMode == InputMode.Touch }.focusTarget())
}

@Composable
internal actual fun rememberClockTick(): () -> Unit {
    val view = LocalView.current
    return remember(view) { { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) } }
}

/** The actions for a phone number or an address are none of these entries. Compose keeps them to itself. */
@Composable
internal actual fun FlymePlatformLook(content: @Composable () -> Unit) =
    FlymeTextMenus({ item, session -> (item as? TextContextMenuItem)?.let { FlymeTextAction(it.label) { it.onClick(session) } } }, content)

internal actual fun CompositionLocalAccessorScope.textWindow(): Any? = LocalView.currentValue

@Composable
internal actual fun InTextWindow(window: Any?, content: @Composable () -> Unit) {
    // A popup for a window that has gone would crash
    val view = (window as? View)?.takeIf { it.isAttachedToWindow } ?: return
    CompositionLocalProvider(LocalView provides view, content = content)
}

internal actual fun placeInWindow(window: Any?, from: LayoutCoordinates, rect: Rect): Rect {
    val root = (window as View).rootView
    val origin = IntArray(2)
    // Popups of a popup are placed on the screen, all others in their window
    val type = (root.layoutParams as? WindowManager.LayoutParams)?.type
    if (type == null || type !in WindowManager.LayoutParams.FIRST_SUB_WINDOW..WindowManager.LayoutParams.LAST_SUB_WINDOW) root.getLocationOnScreen(origin)
    return Rect(from.localToScreen(rect.topLeft) - Offset(origin[0].toFloat(), origin[1].toFloat()), rect.size)
}

internal actual fun letterIndex(): (String) -> Char? {
    val alphabet = AlphabeticIndex<Any>(Locale.SIMPLIFIED_CHINESE).addLabels(Locale.ENGLISH).buildImmutableIndex()
    return { name -> alphabet.getBucket(alphabet.getBucketIndex(name))?.label?.singleOrNull()?.takeIf { it in 'A'..'Z' } }
}

internal actual val shadowsHaveColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P

internal actual fun wholeWindowPopup(focusable: Boolean, clippingEnabled: Boolean) = PopupProperties(focusable = focusable, clippingEnabled = clippingEnabled)
