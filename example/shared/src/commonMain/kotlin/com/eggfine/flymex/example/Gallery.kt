package com.eggfine.flymex.example

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.eggfine.flymex.FlymeAction
import com.eggfine.flymex.FlymeActionSheet
import com.eggfine.flymex.FlymeChoice
import com.eggfine.flymex.FlymeColorItem
import com.eggfine.flymex.FlymeCommand
import com.eggfine.flymex.FlymeDialogText
import com.eggfine.flymex.FlymeFootButton
import com.eggfine.flymex.FlymeGroup
import com.eggfine.flymex.FlymeLoading
import com.eggfine.flymex.FlymeMenuItem
import com.eggfine.flymex.FlymeOrderSheet
import com.eggfine.flymex.FlymePanelButton
import com.eggfine.flymex.FlymePanelInput
import com.eggfine.flymex.FlymePicker
import com.eggfine.flymex.FlymePickerItem
import com.eggfine.flymex.FlymePickerWindow
import com.eggfine.flymex.FlymeScaffold
import com.eggfine.flymex.FlymeSection
import com.eggfine.flymex.FlymeSeekBar
import com.eggfine.flymex.FlymeSheet
import com.eggfine.flymex.FlymeTabs
import com.eggfine.flymex.FlymeTexts
import com.eggfine.flymex.FlymeTheme
import com.eggfine.flymex.FlymeTimeSheet
import com.eggfine.flymex.FlymeToggle
import com.eggfine.flymex.LocalFlymeColors
import com.eggfine.flymex.rememberFlymeToast
import kotlin.math.roundToInt

private val Texts = FlymeTexts(
    back = "返回", more = "更多选项", ok = "确定", cancel = "取消", reset = "重置", clear = "清除", search = "搜索",
    loading = "正在加载…", nothingFound = "没有找到", selected = { "已选 $it 项" }, moveUp = "上移", moveDown = "下移",
    hour = "时", minute = "分", customColor = "自定义", hue = "色相", saturation = "饱和度", brightness = "亮度",
    colorCode = "颜色代码", invalidColorCode = { "请输入 6 位或 8 位代码，例如 $it" }
)

private val Cities = listOf("北京", "重庆", "成都", "大连", "福州", "广州", "杭州", "合肥", "济南", "昆明", "兰州", "南京", "青岛", "上海",
    "深圳", "天津", "武汉", "西安", "厦门", "银川", "郑州", "珠海", "Berlin", "Paris", "Tokyo").map { FlymePickerItem(it, it) }

/** Every component that both platforms have, on one page. A new one gets its place here together with its code. */
@Composable
fun Gallery(isDark: Boolean, onDarkChange: (Boolean) -> Unit, back: () -> Unit) {
    var taps by remember { mutableIntStateOf(0) }
    FlymeTheme(isDark, Texts) {
        FlymeScaffold("FlymeX", back,
            actions = listOf(FlymeMenuItem("切换深色模式") { onDarkChange(!isDark) }, FlymeMenuItem("次数清零") { taps = 0 }),
            bottomBar = {
                // The page runs on behind the bar. Its ground reaches below the navigation bar, to the edge of the screen.
                val ground = LocalFlymeColors.current.pageBackground
                Box(Modifier.fillMaxWidth().drawBehind { drawRect(ground, size = Size(size.width, size.height * 3)) }
                    .padding(horizontal = 24.dp, vertical = 12.dp), Alignment.Center) {
                    FlymeFootButton("底部按钮") { taps++ }
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(padding)) {
                var tab by remember { mutableIntStateOf(0) }
                FlymeTabs(listOf("控件", "弹出"), tab) { tab = it }
                if (tab == 0) Controls(isDark, onDarkChange, taps) { taps++ } else Overlays()
            }
        }
    }
}

@Composable
private fun Controls(isDark: Boolean, onDarkChange: (Boolean) -> Unit, taps: Int, tap: () -> Unit) {
    var haptics by remember { mutableStateOf(true) }
    var speed by remember { mutableIntStateOf(1) }
    var size by remember { mutableFloatStateOf(100f) }
    var color by remember { mutableStateOf(Color(0xFF26CBFF)) }
    FlymeSection("开关")
    FlymeGroup {
        FlymeToggle("深色模式", checked = isDark, onCheckedChange = onDarkChange)
        FlymeToggle("触感反馈", "点整行或拖动开关都可以切换", haptics) { haptics = it }
    }
    FlymeSection("列表行")
    FlymeGroup {
        FlymeAction("点按次数", "$taps", onClick = tap)
        FlymeChoice("动画速度", listOf("慢", "标准", "快"), speed) { speed = it }
        FlymeAction("版本", "0.1.0")
        FlymeCommand("检查更新") {}
    }
    FlymeSection("滑块")
    FlymeGroup {
        FlymeSeekBar("图标大小", size, 50f..150f, "${size.roundToInt()}%", onValueChange = { size = it }, onReset = { size = 100f })
    }
    FlymeSection("颜色")
    FlymeGroup { FlymeColorItem("强调色", color) { color = it } }
    FlymeLoading(Modifier.fillMaxWidth().padding(vertical = 24.dp))
}

private enum class Panel { ALERT, INPUT, ACTIONS, ORDER, TIME, ONE, SEVERAL }

@Composable
private fun Overlays() {
    var open by remember { mutableStateOf<Panel?>(null) }
    val toast = rememberFlymeToast()
    val close = { open = null }

    var name by remember { mutableStateOf("我的手机") }
    var order by remember { mutableStateOf(listOf("Wi-Fi", "蓝牙", "手电筒", "飞行模式")) }
    var time by remember { mutableStateOf(7 to 30) }
    var home by remember { mutableStateOf(listOf("珠海")) }
    var visited by remember { mutableStateOf(emptyList<String>()) }

    FlymeSection("面板")
    FlymeGroup {
        FlymeAction("提示") { open = Panel.ALERT }
        FlymeAction("输入", name) { open = Panel.INPUT }
        FlymeAction("操作列表") { open = Panel.ACTIONS }
        FlymeAction("排序", order.joinToString("、")) { open = Panel.ORDER }
        FlymeAction("时间", time.toList().joinToString(":") { "$it".padStart(2, '0') }) { open = Panel.TIME }
    }
    FlymeSection("选择窗口")
    FlymeGroup {
        FlymeAction("选一个", home.joinToString()) { open = Panel.ONE }
        FlymeAction("选多个", visited.joinToString("、")) { open = Panel.SEVERAL }
    }
    FlymeSection("提示条")
    FlymeGroup {
        FlymeAction("一句话") { toast("已复制到剪贴板", false) }
        FlymeAction("完成") { toast("已保存", true) }
    }

    FlymeSheet(open == Panel.ALERT, "删除这个主题？", close) {
        FlymeDialogText("删除后可以重新下载，已应用的设置不受影响。", Modifier.padding(horizontal = 24.dp))
        Answers(close, "删除", destructive = true) { close(); toast("已删除", true) }
    }
    FlymeSheet(open == Panel.INPUT, "手机名称", close) {
        var text by remember { mutableStateOf(TextFieldValue(name, TextRange(name.length))) }
        Column(Modifier.padding(horizontal = 24.dp)) {
            FlymePanelInput(text, { text = it }, "名称", error = if (text.text.isBlank()) "名称不能为空" else null)
        }
        Answers(close, "确定", enabled = text.text.isNotBlank()) { name = text.text; close() }
    }
    FlymeActionSheet(open == Panel.ACTIONS, "壁纸", listOf(
        FlymeMenuItem("设为桌面") { toast("已设为桌面", true) },
        FlymeMenuItem("分享") { toast("没有可以分享的应用", false) },
        FlymeMenuItem("删除", destructive = true) { toast("已删除", true) }
    ), close)
    FlymeOrderSheet(open == Panel.ORDER, "快捷开关顺序", order, close, { it }) { order = it; close() }
    FlymeTimeSheet(open == Panel.TIME, "闹钟", time.first, time.second, close) { hour, minute -> time = hour to minute; close() }
    FlymePickerWindow(open == Panel.ONE, close) {
        FlymePicker("所在城市", Cities, home, onCancel = close, onConfirm = { home = it; close() })
    }
    FlymePickerWindow(open == Panel.SEVERAL, close) {
        FlymePicker("去过的城市", Cities, visited, multiple = true, onCancel = close, onConfirm = { visited = it; close() })
    }
}

@Composable
private fun Answers(cancel: () -> Unit, text: String, destructive: Boolean = false, enabled: Boolean = true, confirm: () -> Unit) =
    Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 24.dp), Arrangement.spacedBy(12.dp)) {
        FlymePanelButton("取消", cancel, Modifier.weight(1f))
        FlymePanelButton(text, confirm, Modifier.weight(1f), primary = true, destructive = destructive, enabled = enabled)
    }
