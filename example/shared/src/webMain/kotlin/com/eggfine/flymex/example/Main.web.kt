package com.eggfine.flymex.example

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport

@OptIn(ExperimentalComposeUiApi::class)
fun main() = ComposeViewport("gallery") {
    val state = rememberGalleryState(isSystemInDarkTheme())
    Gallery(state, back = null)
    SystemBack(state)
}
