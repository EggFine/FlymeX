package com.eggfine.flymex

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalAccessorScope
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.PopupProperties

/** The panels keep clear of the keyboard and the edges of the screen themselves. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal actual fun FlymeDialog(onDismiss: () -> Unit, onDark: Boolean, content: @Composable () -> Unit) =
    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false, usePlatformInsets = false, useSoftwareKeyboardInset = false,
        scrimColor = Color.Transparent, animateTransition = false)) { content() }

@Composable
internal actual fun rememberSystemToast(): (text: String, done: Boolean) -> Unit = remember { { _, _ -> } }

internal actual fun CompositionLocalAccessorScope.textWindow(): Any? = null

@Composable
internal actual fun InTextWindow(window: Any?, content: @Composable () -> Unit) = content()

internal actual fun placeInWindow(window: Any?, from: LayoutCoordinates, rect: Rect): Rect = Rect(from.localToWindow(rect.topLeft), rect.size)

internal actual val shadowsHaveColor = true

/** Otherwise Compose takes the bars of an iPhone off the window before it asks for the place, and they would count twice. */
internal actual fun wholeWindowPopup(focusable: Boolean, clippingEnabled: Boolean) =
    PopupProperties(focusable = focusable, clippingEnabled = clippingEnabled, usePlatformInsets = false)

/** The first character of each letter among the common ones of GB 2312, which stand in the order of their pinyin. */
private const val FIRSTS = "啊芭擦搭蛾发噶哈击喀垃妈拿哦啪期然撒塌挖昔压匝"
private const val LETTERS = "ABCDEFGHJKLMNOPQRSTWXYZ"

/**
 * Finds letters by the place that characters have in GB 2312: [code] gives it, or 0 for one that is not in there. [plain] takes
 * the accents from a letter. Rare characters, which GB 2312 sorts by their radical, find no letter here.
 */
internal fun gbLetterIndex(code: (Char) -> Int, plain: (Char) -> Char): (String) -> Char? {
    val firsts = FIRSTS.map(code)
    val last = code('座')
    return { name ->
        val c = name.trimStart().firstOrNull()
        val letter = c?.let { plain(it).uppercaseChar() }
        if (letter == null || letter in 'A'..'Z') letter
        else code(c).takeIf { it != 0 && it in firsts[0]..last }?.let { LETTERS[firsts.indexOfLast { first -> first <= it }] }
    }
}
