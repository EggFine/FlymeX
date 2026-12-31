package com.eggfine.flymex.example

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import com.eggfine.flymex.FlymeAction
import com.eggfine.flymex.FlymeCommand
import com.eggfine.flymex.FlymeFootButton
import com.eggfine.flymex.FlymeGroup
import com.eggfine.flymex.FlymeLoading
import com.eggfine.flymex.FlymeMenuItem
import com.eggfine.flymex.FlymeSection
import com.eggfine.flymex.FlymeTabs
import com.eggfine.flymex.FlymeToggle
import com.eggfine.flymex.LocalFlymeColors
import com.eggfine.flymex.rememberFlymeToast
import kotlinx.coroutines.delay

@Composable
internal fun ScaffoldPage(component: Component, back: () -> Unit) {
    var last by remember { mutableStateOf<String?>(null) }
    val share = say("分享", "Share")
    val copy = say("复制", "Duplicate")
    val delete = say("删除", "Delete")
    val save = say("保存", "Save")
    Page(component, back,
        actions = listOf(FlymeMenuItem(share) { last = share }, FlymeMenuItem(copy) { last = copy },
            FlymeMenuItem(delete) { last = delete }),
        bottomBar = { BottomBar { FlymeFootButton(save) { last = save } } }
    ) {
        FlymeSection(say("最近一次操作", "Last action"))
        FlymeGroup { FlymeAction(last ?: say("还没有", "None yet")) }
        FlymeSection(say("页面内容", "Content of the page"))
        FlymeGroup { for (i in 1..12) FlymeAction(say("第 $i 行", "Row $i")) }
    }
}

/** The page runs on behind the bar. Its ground reaches below the navigation bar, to the edge of the screen. */
@Composable
internal fun BottomBar(content: @Composable () -> Unit) {
    val ground = LocalFlymeColors.current.pageBackground
    Box(Modifier.fillMaxWidth().drawBehind { drawRect(ground, size = Size(size.width, size.height * 3)) }
        .padding(horizontal = 52.dp, vertical = 12.dp), Alignment.Center) { content() }
}

@Composable
internal fun TabsPage(component: Component, back: () -> Unit) = Page(component, back) {
    var two by remember { mutableIntStateOf(0) }
    var three by remember { mutableIntStateOf(1) }
    var calls by remember { mutableStateOf(true) }
    var keys by remember { mutableStateOf(false) }
    FlymeTabs(listOf(say("铃声", "Sound"), say("振动", "Vibration")), two) { two = it }
    if (two == 0) {
        FlymeSection(say("铃声", "Sound"))
        FlymeGroup {
            FlymeAction(say("来电", "Calls"), say("默认", "Default"))
            FlymeAction(say("通知", "Notifications"), say("水滴", "Drop"))
        }
    } else {
        FlymeSection(say("振动", "Vibration"))
        FlymeGroup {
            FlymeToggle(say("来电时振动", "Vibrate for calls"), checked = calls) { calls = it }
            FlymeToggle(say("触摸时振动", "Vibrate on touch"), checked = keys) { keys = it }
        }
    }
    FlymeSection(say("三个标签", "Three tabs"))
    FlymeTabs(listOf(say("日", "Day"), say("周", "Week"), say("月", "Month")), three) { three = it }
}

@Composable
internal fun FootButtonPage(component: Component, back: () -> Unit) {
    var taps by remember { mutableIntStateOf(0) }
    var enabled by remember { mutableStateOf(true) }
    Page(component, back, bottomBar = { BottomBar { FlymeFootButton(say("开始", "Start"), enabled) { taps++ } } }) {
        FlymeSection(say("状态", "State"))
        FlymeGroup {
            FlymeToggle(say("可以点按", "Enabled"), checked = enabled) { enabled = it }
            FlymeAction(say("点按次数", "Taps"), "$taps")
        }
        FlymeSection(say("放在页面里", "Within the page"))
        Column(Modifier.padding(horizontal = 24.dp), Arrangement.spacedBy(12.dp)) {
            FlymeFootButton(say("继续", "Continue")) { taps++ }
            FlymeFootButton(say("不可用", "Not available"), enabled = false) {}
        }
    }
}

@Composable
internal fun ToastPage(component: Component, back: () -> Unit) {
    // Above the scaffold, so the system shows this one
    val outside = rememberFlymeToast()
    Page(component, back) { ToastRows(outside) }
}

/** Below the scaffold, which shows the messages. */
@Composable
private fun ToastRows(outside: (String, Boolean) -> Unit) {
    val toast = rememberFlymeToast()
    val copied = say("已复制到剪贴板", "Copied")
    val saved = say("已保存", "Saved")
    val long = say("没有连接网络，稍后会自动重试。你也可以在设置里手动刷新。", "No network connection. It will retry automatically, or you can refresh in Settings.")
    FlymeSection(say("在底部", "At the bottom"))
    FlymeGroup {
        FlymeAction(say("一句话", "A few words")) { toast(copied, false) }
        FlymeAction(say("较长的说明", "A longer text")) { toast(long, false) }
    }
    FlymeSection(say("在中间", "In the middle"))
    FlymeGroup { FlymeAction(say("完成", "Done")) { toast(saved, true) } }
    FlymeSection(say("页面关闭后仍然显示，只在 Android 上有", "Stays when the page closes, only on Android"))
    FlymeGroup {
        FlymeAction(say("不属于页面", "Outside of a page")) { outside(copied, false) }
        FlymeAction(say("不属于页面，完成", "Outside, done")) { outside(saved, true) }
    }
}

@Composable
internal fun LoadingPage(component: Component, back: () -> Unit) = Page(component, back) {
    var round by remember { mutableIntStateOf(0) }
    var ready by remember(round) { mutableStateOf(round == 0) }
    LaunchedEffect(round) {
        if (round > 0) delay(2500)
        ready = true
    }
    FlymeLoading(Modifier.fillMaxWidth().padding(vertical = 48.dp))
    FlymeSection(say("用在列表里", "In a list"))
    FlymeGroup {
        if (ready) {
            FlymeAction(say("客厅", "Living room"), say("已连接", "Connected"))
            FlymeAction(say("卧室", "Bedroom"), say("未连接", "Not connected"))
            FlymeCommand(say("重新搜索", "Search again")) { round++ }
        } else FlymeLoading(Modifier.fillMaxWidth().padding(vertical = 48.dp))
    }
}
