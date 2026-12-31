package com.eggfine.flymex.example

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import platform.AppKit.NSApplication
import platform.AppKit.NSApplicationActivationPolicy
import platform.AppKit.NSApplicationDelegateProtocol
import platform.darwin.NSObject

fun main() {
    val app = NSApplication.sharedApplication()
    app.setActivationPolicy(NSApplicationActivationPolicy.NSApplicationActivationPolicyRegular)
    val delegate = object : NSObject(), NSApplicationDelegateProtocol {
        override fun applicationShouldTerminateAfterLastWindowClosed(sender: NSApplication) = true
    }
    app.delegate = delegate
    Window(title = "FlymeX", size = DpSize(400.dp, 760.dp)) {
        val state = rememberGalleryState(isSystemInDarkTheme())
        Gallery(state, back = null)
        SystemBack(state)
    }
    app.run()
}
