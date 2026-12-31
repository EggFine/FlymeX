package com.eggfine.flymex.example

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.eggfine.flymex.FlymeAction
import com.eggfine.flymex.FlymeActionSheet
import com.eggfine.flymex.FlymeDialogText
import com.eggfine.flymex.FlymeGroup
import com.eggfine.flymex.FlymeMenuItem
import com.eggfine.flymex.FlymeOrderSheet
import com.eggfine.flymex.FlymePanelButton
import com.eggfine.flymex.FlymePanelInput
import com.eggfine.flymex.FlymeSection
import com.eggfine.flymex.FlymeSheet
import com.eggfine.flymex.FlymeTimeSheet

@Composable
internal fun SheetPage(component: Component, back: () -> Unit) = Page(component, back) {
    var confirm by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf(false) }
    var answer by remember { mutableStateOf<Boolean?>(null) }
    FlymeSection(say("面板", "Panels"))
    FlymeGroup {
        FlymeAction(say("两个按钮", "Two buttons"), when (answer) {
            null -> say("删除前再问一次", "Asks before deleting")
            true -> say("选了删除", "Deleted")
            false -> say("选了取消", "Cancelled")
        }) { confirm = true }
        FlymeAction(say("一个按钮", "One button"), say("只需要知道的事", "Something to know")) { notice = true }
    }
    FlymeSheet(confirm, say("删除这个主题？", "Delete this theme?"), { confirm = false }) {
        FlymeDialogText(say("删除后可以重新下载，已应用的设置不受影响。", "You can download it again later. Settings in use stay as they are."), Modifier.padding(horizontal = 24.dp))
        Answers({ answer = false; confirm = false }, say("删除", "Delete"), destructive = true) { answer = true; confirm = false }
    }
    FlymeSheet(notice, say("更新完成", "Update finished"), { notice = false }, gap = 22.dp) {
        FlymeDialogText(say("重启手机后生效。", "It takes effect after a restart."), Modifier.padding(horizontal = 24.dp))
        FlymePanelButton(say("知道了", "Got it"), { notice = false }, Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 38.dp), primary = true)
    }
}

@Composable
internal fun InputPage(component: Component, back: () -> Unit) = Page(component, back) {
    val first = say("我的手机", "My phone")
    var name by remember { mutableStateOf<String?>(null) }
    var open by remember { mutableStateOf(false) }
    val shown = name ?: first
    FlymeSection(say("输入", "Input"))
    FlymeGroup { FlymeAction(say("手机名称", "Phone name"), shown) { open = true } }
    FlymeSheet(open, say("手机名称", "Phone name"), { open = false }, gap = 38.dp) {
        var text by remember { mutableStateOf(TextFieldValue(shown, TextRange(shown.length))) }
        Column(Modifier.padding(horizontal = 24.dp)) {
            FlymePanelInput(text, { text = it }, say("名称", "Name"),
                error = if (text.text.isBlank()) say("名称不能为空", "Enter a name") else null)
        }
        Answers({ open = false }, say("确定", "OK"), enabled = text.text.isNotBlank()) { name = text.text; open = false }
    }
}

@Composable
internal fun ActionsPage(component: Component, back: () -> Unit) = Page(component, back) {
    var open by remember { mutableStateOf(false) }
    var last by remember { mutableStateOf<String?>(null) }
    val names = listOf(say("设为桌面", "Use on the home screen"), say("设为锁屏", "Use on the lock screen"), say("分享", "Share"), say("删除", "Delete"))
    FlymeSection(say("操作", "Actions"))
    FlymeGroup { FlymeAction(say("壁纸", "Wallpaper"), last ?: say("还没有选过", "Nothing chosen yet")) { open = true } }
    FlymeActionSheet(open, say("壁纸", "Wallpaper"),
        names.mapIndexed { i, name -> FlymeMenuItem(name, destructive = i == names.lastIndex) { last = name } }) { open = false }
}

@Composable
internal fun OrderPage(component: Component, back: () -> Unit) = Page(component, back) {
    var open by remember { mutableStateOf(false) }
    var order by remember { mutableStateOf(listOf("wifi", "bluetooth", "torch", "flight")) }
    val names = mapOf("wifi" to "Wi-Fi", "bluetooth" to say("蓝牙", "Bluetooth"), "torch" to say("手电筒", "Flashlight"), "flight" to say("飞行模式", "Airplane mode"))
    val title = say("快捷开关顺序", "Order of the switches")
    FlymeSection(say("顺序", "Order"))
    FlymeGroup { FlymeAction(title, order.joinToString(say("、", ", ")) { names.getValue(it) }) { open = true } }
    FlymeOrderSheet(open, title, order, { open = false }, { names.getValue(it) }) { order = it; open = false }
}

@Composable
internal fun TimePage(component: Component, back: () -> Unit) = Page(component, back) {
    var open by remember { mutableStateOf(false) }
    var time by remember { mutableStateOf(7 to 30) }
    FlymeSection(say("闹钟", "Alarm"))
    FlymeGroup { FlymeAction(say("时间", "Time"), time.toList().joinToString(":") { "$it".padStart(2, '0') }) { open = true } }
    FlymeTimeSheet(open, say("闹钟", "Alarm"), time.first, time.second, { open = false }) { hour, minute -> time = hour to minute; open = false }
}

@Composable
private fun Answers(cancel: () -> Unit, text: String, destructive: Boolean = false, enabled: Boolean = true, confirm: () -> Unit) =
    Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 38.dp), Arrangement.spacedBy(12.dp)) {
        FlymePanelButton(say("取消", "Cancel"), cancel, Modifier.weight(1f))
        FlymePanelButton(text, confirm, Modifier.weight(1f), primary = true, destructive = destructive, enabled = enabled)
    }
