package com.eggfine.flymex

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.js

@Composable
internal actual fun rememberClockTick(): () -> Unit = remember { {} }

/** Compose keeps the entries of its menu for text to itself here, so the menu stays as it is. */
@Composable
internal actual fun FlymePlatformLook(content: @Composable () -> Unit) = content()

/** The common characters of GB 2312 in their order, 94 to a row. Every browser can read this encoding, but none can write it. */
@OptIn(ExperimentalWasmJsInterop::class)
private fun commonCharacters(): String = js("""{
    var bytes = [];
    for (var row = 0xB0; row <= 0xD7; row++) for (var cell = 0xA1; cell <= 0xFE; cell++) if (row < 0xD7 || cell <= 0xF9) bytes.push(row, cell);
    return new TextDecoder("gbk").decode(new Uint8Array(bytes));
}""")

@OptIn(ExperimentalWasmJsInterop::class)
private fun decomposed(text: String): String = js("text.normalize('NFD')")

internal actual fun letterIndex(): (String) -> Char? {
    val places = HashMap<Char, Int>()
    commonCharacters().forEachIndexed { i, c -> places[c] = i + 1 }
    return gbLetterIndex({ places[it] ?: 0 }) { decomposed(it.toString())[0] }
}
