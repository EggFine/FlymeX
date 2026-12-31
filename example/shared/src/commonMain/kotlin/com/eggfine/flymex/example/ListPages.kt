package com.eggfine.flymex.example

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eggfine.flymex.FlymeAction
import com.eggfine.flymex.FlymeArrow
import com.eggfine.flymex.FlymeCheck
import com.eggfine.flymex.FlymeChoice
import com.eggfine.flymex.FlymeChoiceSheet
import com.eggfine.flymex.FlymeCommand
import com.eggfine.flymex.FlymeGroup
import com.eggfine.flymex.FlymeSection
import com.eggfine.flymex.FlymeSeekBar
import com.eggfine.flymex.FlymeToggle
import com.eggfine.flymex.LocalFlymeColors
import kotlin.math.roundToInt

@Composable
internal fun GroupPage(component: Component, back: () -> Unit) = Page(component, back) {
    FlymeSection(say("显示", "Display"))
    FlymeGroup {
        FlymeAction(say("亮度", "Brightness"), say("自动", "Automatic"))
        FlymeAction(say("字体大小", "Font size"), say("标准", "Normal"))
    }
    FlymeSection(say("声音", "Sound"))
    FlymeGroup {
        FlymeAction(say("铃声", "Ringtone"), say("默认", "Default"))
        FlymeAction(say("音量", "Volume"), "70%")
    }
    FlymeSection(say("只有一行", "A single row"))
    FlymeGroup { FlymeAction(say("关于手机", "About phone")) }
}

@Composable
internal fun TogglePage(component: Component, back: () -> Unit) = Page(component, back) {
    var wifi by remember { mutableStateOf(true) }
    var bluetooth by remember { mutableStateOf(false) }
    var haptics by remember { mutableStateOf(true) }
    var sleep by remember { mutableStateOf(false) }
    FlymeSection(say("只有标题", "Title only"))
    FlymeGroup {
        FlymeToggle("Wi-Fi", checked = wifi) { wifi = it }
        FlymeToggle(say("蓝牙", "Bluetooth"), checked = bluetooth) { bluetooth = it }
    }
    FlymeSection(say("带说明", "With a summary"))
    FlymeGroup {
        FlymeToggle(say("触感反馈", "Haptic feedback"), say("打字和切换开关时振动", "Vibrate when typing and switching"), haptics) { haptics = it }
        FlymeToggle(say("睡眠模式", "Sleep mode"), say("晚上 11 点到早上 7 点不响铃", "No ringing from 11 pm to 7 am"), sleep) { sleep = it }
    }
    FlymeSection(say("不可用", "Not available"))
    FlymeGroup {
        FlymeToggle(say("省电模式", "Power saving"), say("充电时不能打开", "Not while charging"), checked = false, enabled = false) {}
        FlymeToggle(say("移动数据", "Mobile data"), checked = true, enabled = false) {}
    }
}

@Composable
internal fun RowsPage(component: Component, back: () -> Unit) = Page(component, back) {
    var taps by remember { mutableIntStateOf(0) }
    FlymeSection(say("可以点按", "Can be touched"))
    FlymeGroup {
        FlymeAction(say("点按次数", "Taps"), "$taps") { taps++ }
        FlymeAction(say("右边放自己的内容", "Content of your own"), trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText(say("已登录", "Signed in"), style = TextStyle(LocalFlymeColors.current.accent, 14.sp))
                FlymeArrow()
            }
        }) { taps++ }
    }
    FlymeSection(say("只显示", "For reading only"))
    FlymeGroup { FlymeAction(say("型号", "Model"), "FlymeX") }
    FlymeSection(say("直接执行", "Does it right away"))
    FlymeGroup {
        FlymeCommand(say("次数清零", "Reset the counter"), enabled = taps > 0) { taps = 0 }
        FlymeCommand(say("增加十次", "Add ten"), say("可以带一行说明", "It can have a summary")) { taps += 10 }
    }
    FlymeSection(say("不可用", "Not available"))
    FlymeGroup { FlymeAction(say("系统更新", "System update"), say("没有连接网络", "No network"), enabled = false) {} }
}

@Composable
internal fun ChoicePage(component: Component, back: () -> Unit) = Page(component, back) {
    var speed by remember { mutableIntStateOf(1) }
    var rest by remember { mutableIntStateOf(2) }
    var open by remember { mutableStateOf(false) }
    val speeds = listOf(say("慢", "Slow"), say("标准", "Normal"), say("快", "Fast"))
    val times = listOf(15, 30, 60, 120, 300, 600).map { if (it < 60) say("$it 秒", "$it seconds") else say("${it / 60} 分钟", if (it == 60) "1 minute" else "${it / 60} minutes") }
    FlymeSection(say("列表行自带面板", "A row with its panel"))
    FlymeGroup {
        FlymeChoice(say("动画速度", "Animation speed"), speeds, speed) { speed = it }
        FlymeChoice(say("自动息屏", "Screen timeout"), times, rest) { rest = it }
        FlymeChoice(say("屏幕刷新率", "Refresh rate"), listOf("60 Hz", "120 Hz"), 0, enabled = false) {}
    }
    FlymeSection(say("单独打开面板", "The panel alone"))
    FlymeGroup { FlymeAction(say("选择息屏时间", "Choose a timeout"), times[rest]) { open = true } }
    FlymeChoiceSheet(open, say("自动息屏", "Screen timeout"), times, rest, { open = false }) { rest = it }
}

@Composable
internal fun SeekBarPage(component: Component, back: () -> Unit) = Page(component, back) {
    var size by remember { mutableFloatStateOf(100f) }
    var volume by remember { mutableFloatStateOf(70f) }
    FlymeSection(say("带重置", "With a reset"))
    FlymeGroup {
        FlymeSeekBar(say("图标大小", "Icon size"), size, 50f..150f, "${size.roundToInt()}%", onValueChange = { size = it }, onReset = { size = 100f })
    }
    FlymeSection(say("媒体音量", "Media volume"))
    FlymeGroup {
        FlymeSeekBar(say("音量", "Volume"), volume, 0f..100f, "${volume.roundToInt()}%", onValueChange = { volume = it })
        FlymeSeekBar(say("不可用", "Not available"), 40f, 0f..100f, "40%", enabled = false, onValueChange = {})
    }
}

@Composable
internal fun CheckPage(component: Component, back: () -> Unit) = Page(component, back) {
    val days = listOf(say("星期一", "Monday"), say("星期二", "Tuesday"), say("星期三", "Wednesday"), say("星期四", "Thursday"),
        say("星期五", "Friday"), say("星期六", "Saturday"), say("星期日", "Sunday"))
    var chosen by remember { mutableStateOf(setOf(0, 1, 2, 3, 4)) }
    FlymeSection(say("重复", "Repeat"))
    FlymeGroup {
        days.forEachIndexed { i, day ->
            FlymeAction(day, trailingContent = { FlymeCheck(i in chosen, Modifier.padding(end = 4.dp)) }) {
                chosen = if (i in chosen) chosen - i else chosen + i
            }
        }
    }
}
