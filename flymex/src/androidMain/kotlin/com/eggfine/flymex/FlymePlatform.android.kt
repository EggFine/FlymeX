package com.eggfine.flymex

import android.icu.text.AlphabeticIndex
import android.os.Build
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusTarget
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import java.util.Locale

@Composable
internal actual fun FlymeDialog(onDismiss: () -> Unit, onDark: Boolean, content: @Composable () -> Unit) =
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val view = LocalView.current
        val window = (view.parent as? DialogWindowProvider)?.window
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
        // Before Android 9 a new window gives something the focus even in touch mode. A text field would open the keyboard with it.
        val decoy = remember { Build.VERSION.SDK_INT < Build.VERSION_CODES.P && view.isInTouchMode }
        if (decoy) Spacer(Modifier.focusTarget())
        content()
    }

@Composable
internal actual fun rememberClockTick(): () -> Unit {
    val view = LocalView.current
    return remember(view) { { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) } }
}

@Composable
internal actual fun rememberSystemToast(): (String) -> Unit {
    val context = LocalContext.current
    return remember(context) { { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() } }
}

internal actual fun letterIndex(): (String) -> Char? {
    val alphabet = AlphabeticIndex<Any>(Locale.SIMPLIFIED_CHINESE).addLabels(Locale.ENGLISH).buildImmutableIndex()
    return { name -> alphabet.getBucket(alphabet.getBucketIndex(name))?.label?.singleOrNull()?.takeIf { it in 'A'..'Z' } }
}
