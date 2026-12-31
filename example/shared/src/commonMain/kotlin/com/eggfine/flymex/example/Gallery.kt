package com.eggfine.flymex.example

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.eggfine.flymex.FlymeAction
import com.eggfine.flymex.FlymeGroup
import com.eggfine.flymex.FlymeScaffold
import com.eggfine.flymex.FlymeSection
import com.eggfine.flymex.FlymeTexts
import com.eggfine.flymex.FlymeTheme
import com.eggfine.flymex.FlymeToggle

/** Every component of the library on one page. A new one gets its place here together with its code. */
@Composable
fun Gallery(isDark: Boolean, onDarkChange: (Boolean) -> Unit, back: () -> Unit) {
    var haptics by remember { mutableStateOf(true) }
    var updates by remember { mutableStateOf(false) }
    var taps by remember { mutableIntStateOf(0) }
    FlymeTheme(isDark, FlymeTexts(back = "返回")) {
        FlymeScaffold("FlymeX", back) { padding ->
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(padding)) {
                FlymeSection("主题")
                FlymeGroup {
                    FlymeToggle("深色模式", checked = isDark, onCheckedChange = onDarkChange)
                }
                FlymeSection("开关")
                FlymeGroup {
                    FlymeToggle("触感反馈", "点整行或拖动开关都可以切换", haptics) { haptics = it }
                    FlymeToggle("自动更新", checked = updates) { updates = it }
                }
                FlymeSection("跳转行")
                FlymeGroup {
                    FlymeAction("点按次数", "$taps") { taps++ }
                    FlymeAction("版本", "0.1.0")
                }
            }
        }
    }
}
