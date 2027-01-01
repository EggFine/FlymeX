package com.eggfine.flymex.example

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport

@OptIn(ExperimentalComposeUiApi::class)
fun main() = ComposeViewport("gallery") {
    val state = rememberGalleryState(isSystemInDarkTheme())
    // A page that shows the gallery in a frame says what to open: index.html#page=FlymeToggle&dark=1&lang=zh. All parts may be left out.
    DisposableEffect(Unit) {
        val stop = onAddress {
            addressPart("page")?.let { name -> state.page = Components.find { name in it.api.split(", ") }?.api }
            addressPart("dark")?.let { state.isDark = it == "1" }
            addressPart("lang")?.let { state.isChinese = it == "zh" }
        }
        onDispose { stop() }
    }
    Gallery(state, back = null)
    SystemBack(state)
}

/** Calls [act] now and whenever the part of the address behind the # changes, until the result is called. */
private fun onAddress(act: () -> Unit): () -> Unit {
    act()
    return listenToAddress(act)
}

private fun listenToAddress(act: () -> Unit): () -> Unit =
    js("{ const heard = () => act(); addEventListener('hashchange', heard); return () => removeEventListener('hashchange', heard); }")

private fun addressPart(name: String): String? = js("new URLSearchParams(location.hash.slice(1)).get(name)")
