package com.eggfine.flymex.example

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.uikit.LocalUIViewController
import androidx.compose.ui.window.ComposeUIViewController
import platform.Foundation.NSBundle
import platform.UIKit.UIUserInterfaceStyle
import platform.UIKit.UIViewController

fun GalleryViewController(): UIViewController = ComposeUIViewController {
    val state = rememberGalleryState(isSystemInDarkTheme())
    val controller = LocalUIViewController.current
    // The reader may choose another look than the system has. The clock in the status bar and the keyboard follow.
    LaunchedEffect(state.isDark) {
        controller.view.window?.overrideUserInterfaceStyle =
            if (state.isDark) UIUserInterfaceStyle.UIUserInterfaceStyleDark else UIUserInterfaceStyle.UIUserInterfaceStyleLight
    }
    Gallery(state, back = null, version = remember { NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String })
    SystemBack(state)
}
