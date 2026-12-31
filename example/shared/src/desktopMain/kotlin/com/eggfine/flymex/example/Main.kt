package com.eggfine.flymex.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.singleWindowApplication
import kotlin.system.exitProcess

fun main() = singleWindowApplication(WindowState(size = DpSize(400.dp, 760.dp)), title = "FlymeX") {
    var dark by remember { mutableStateOf(false) }
    Gallery(dark, { dark = it }, back = { exitProcess(0) })
}
