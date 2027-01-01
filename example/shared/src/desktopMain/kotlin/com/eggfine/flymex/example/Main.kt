package com.eggfine.flymex.example

import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.decodeToImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.application

private object Resources

fun main() = application {
    val state = rememberGalleryState(isDark = false)
    val icon = remember { BitmapPainter(Resources.javaClass.getResourceAsStream("/icon.png")!!.use { it.readAllBytes() }.decodeToImageBitmap()) }
    Window(::exitApplication, WindowState(size = DpSize(400.dp, 760.dp)), title = "FlymeX", icon = icon, onKeyEvent = {
        (it.key == Key.Escape && it.type == KeyEventType.KeyDown && state.page != null).also { leaves -> if (leaves) state.page = null }
    }) {
        Gallery(state, back = ::exitApplication)
    }
}
