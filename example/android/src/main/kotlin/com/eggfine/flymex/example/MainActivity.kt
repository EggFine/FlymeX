package com.eggfine.flymex.example

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.toArgb
import com.eggfine.flymex.FlymeColors

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val state = rememberGalleryState(isSystemInDarkTheme())
            LaunchedEffect(state.isDark) {
                // The reader may choose another look than the phone has. This shows for a moment beside the keyboard and while the screen turns.
                window.setBackgroundDrawable(ColorDrawable((if (state.isDark) FlymeColors.Dark else FlymeColors.Light).pageBackground.toArgb()))
                // Before Android 10 the system does not keep the buttons of the navigation bar readable. These are the scrims of enableEdgeToEdge.
                enableEdgeToEdge(SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { state.isDark },
                    SystemBarStyle.auto(Color.argb(0xE6, 0xFF, 0xFF, 0xFF), Color.argb(0x80, 0x1B, 0x1B, 0x1B)) { state.isDark })
            }
            BackHandler(state.page != null) { state.page = null }
            Gallery(state, back = ::finish, version = remember { packageManager.getPackageInfo(packageName, 0).versionName }, more = AndroidComponents)
        }
    }
}
