package com.eggfine.flymex

import androidx.compose.runtime.Composable
import platform.Foundation.NSString
import platform.Foundation.NSStringTransformMandarinToLatin
import platform.Foundation.NSStringTransformStripDiacritics
import platform.Foundation.stringByApplyingTransform

/** The system has a menu for text of its own. On iOS it is also the only one that may paste without asking each time. */
@Composable
internal actual fun FlymePlatformLook(content: @Composable () -> Unit) = content()

/** The system knows the pinyin of rare characters as well. */
internal actual fun letterIndex(): (String) -> Char? = { name ->
    val text = name.trimStart()
    val first = text.take(if (text.firstOrNull()?.isHighSurrogate() == true) 2 else 1)
    @Suppress("CAST_NEVER_SUCCEEDS")
    val latin = (first as NSString).stringByApplyingTransform(NSStringTransformMandarinToLatin, false)
        ?.let { (it as NSString).stringByApplyingTransform(NSStringTransformStripDiacritics, false) }
    latin?.firstOrNull()?.uppercaseChar()?.takeIf { it in 'A'..'Z' }
}
