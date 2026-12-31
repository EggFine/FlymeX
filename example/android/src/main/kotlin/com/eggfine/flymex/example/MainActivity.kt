package com.eggfine.flymex.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val state = rememberGalleryState(isSystemInDarkTheme())
            LaunchedEffect(state.isDark) {
                val bars = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { state.isDark }
                enableEdgeToEdge(bars, bars)
            }
            BackHandler(state.page != null) { state.page = null }
            Gallery(state, back = ::finish, version = remember { packageManager.getPackageInfo(packageName, 0).versionName }, more = AndroidComponents)
        }
    }
}
