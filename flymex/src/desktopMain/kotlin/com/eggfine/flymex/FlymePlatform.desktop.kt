package com.eggfine.flymex

import androidx.compose.foundation.ContextMenuItem
import androidx.compose.foundation.ContextMenuRepresentation
import androidx.compose.foundation.ContextMenuState
import androidx.compose.foundation.LocalContextMenuRepresentation
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInWindow
import java.nio.charset.Charset
import java.text.Normalizer

@Composable
internal actual fun rememberClockTick(): () -> Unit = remember { {} }

/** Compose for the desktop still has a menu of its own at the right button of the mouse. */
@Composable
internal actual fun FlymePlatformLook(content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalContextMenuRepresentation provides PointerMenu, content = content)

private object PointerMenu : ContextMenuRepresentation {
    @Composable
    override fun Representation(state: ContextMenuState, items: () -> List<ContextMenuItem>) {
        val open = state.status as? ContextMenuState.Status.Open ?: return
        val close = { state.status = ContextMenuState.Status.Closed }
        var here by remember { mutableStateOf<LayoutCoordinates?>(null) }
        Box(Modifier.onPlaced { here = it }) {
            val origin = here?.takeIf { it.isAttached }?.positionInWindow() ?: return@Box
            FlymeTextList(items().map { FlymeTextAction(it.label) { close(); it.onClick() } }, open.rect.translate(origin), close)
        }
    }
}

internal actual fun letterIndex(): (String) -> Char? {
    // A packaged app may come without the module of the first one. The others begin with the same characters at the same place.
    val gb = listOf("GB2312", "GBK", "GB18030").firstOrNull(Charset::isSupported)?.let(Charset::forName)
    return gbLetterIndex({ c ->
        val bytes = if (gb == null) byteArrayOf() else c.toString().toByteArray(gb)
        if (bytes.size == 2 && bytes.all { it.toInt() and 0xFF >= 0xA1 }) (bytes[0].toInt() and 0xFF shl 8) or (bytes[1].toInt() and 0xFF) else 0
    }) { Normalizer.normalize(it.toString(), Normalizer.Form.NFD)[0] }
}
