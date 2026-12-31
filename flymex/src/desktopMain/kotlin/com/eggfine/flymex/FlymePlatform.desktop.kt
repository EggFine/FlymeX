package com.eggfine.flymex

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.nio.charset.Charset
import java.text.Normalizer

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal actual fun FlymeDialog(onDismiss: () -> Unit, onDark: Boolean, content: @Composable () -> Unit) =
    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false, usePlatformInsets = false, scrimColor = Color.Transparent,
        animateTransition = false)) { content() }

@Composable
internal actual fun rememberClockTick(): () -> Unit = remember { {} }

@Composable
internal actual fun rememberSystemToast(): (String) -> Unit = remember { {} }

/** The first character of each letter among the common ones of GB 2312, which stand in the order of their pinyin. */
private const val FIRSTS = "啊芭擦搭蛾发噶哈击喀垃妈拿哦啪期然撒塌挖昔压匝"
private const val LETTERS = "ABCDEFGHJKLMNOPQRSTWXYZ"

/** Rare characters, which GB 2312 sorts by their radical, find no letter here. */
internal actual fun letterIndex(): (String) -> Char? {
    // A packaged app may come without the module of the first one. The others begin with the same characters at the same place.
    val gb = listOf("GB2312", "GBK", "GB18030").firstOrNull(Charset::isSupported)?.let(Charset::forName)
    fun code(c: Char): Int {
        val bytes = c.toString().toByteArray(gb ?: return 0)
        return if (bytes.size == 2 && bytes.all { it.toInt() and 0xFF >= 0xA1 }) (bytes[0].toInt() and 0xFF shl 8) or (bytes[1].toInt() and 0xFF) else 0
    }
    val firsts = FIRSTS.map(::code)
    val last = code('座')
    return { name ->
        val c = name.trimStart().firstOrNull()
        val plain = c?.let { Normalizer.normalize(it.toString(), Normalizer.Form.NFD)[0].uppercaseChar() }
        if (plain == null || plain in 'A'..'Z') plain
        else code(c).takeIf { it != 0 && it in firsts[0]..last }?.let { LETTERS[firsts.indexOfLast { first -> first <= it }] }
    }
}
