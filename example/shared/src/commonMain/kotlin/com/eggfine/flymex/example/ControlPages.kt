package com.eggfine.flymex.example

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.eggfine.flymex.FlymeAction
import com.eggfine.flymex.FlymeButton
import com.eggfine.flymex.FlymeButtonLook
import com.eggfine.flymex.FlymeChips
import com.eggfine.flymex.FlymeCodeInput
import com.eggfine.flymex.FlymeGroup
import com.eggfine.flymex.FlymeRadio
import com.eggfine.flymex.FlymeRadioRow
import com.eggfine.flymex.FlymeRating
import com.eggfine.flymex.FlymeSection
import com.eggfine.flymex.FlymeStepBar
import com.eggfine.flymex.FlymeToggle
import com.eggfine.flymex.FlymeWeekdays

@Composable
internal fun ButtonPage(component: Component, back: () -> Unit) = Page(component, back) {
    var taps by remember { mutableIntStateOf(0) }
    val looks = listOf(say("主要", "Filled") to FlymeButtonLook.FILLED, say("次要", "Light") to FlymeButtonLook.LIGHT,
        say("描边", "Outline") to FlymeButtonLook.OUTLINE, say("删除", "Delete") to FlymeButtonLook.DELETE)
    @Composable fun Looks(small: Boolean, enabled: Boolean) = FlowRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        Arrangement.spacedBy(if (small) 12.dp else 20.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(16.dp),
        maxItemsInEachRow = if (small) looks.size else 2) {
        looks.forEach { (name, look) -> FlymeButton(name, look, small, enabled, if (small) Modifier else Modifier.weight(1f)) { taps++ } }
    }
    FlymeSection(say("大按钮", "Large"))
    Looks(small = false, enabled = true)
    FlymeSection(say("小按钮", "Small"))
    Looks(small = true, enabled = true)
    FlymeSection(say("不可用", "Not available"))
    Looks(small = false, enabled = false)
    Looks(small = true, enabled = false)
    FlymeSection(say("结果", "Result"))
    FlymeGroup { FlymeAction(say("点按次数", "Taps"), "$taps") }
}

@Composable
internal fun RadioPage(component: Component, back: () -> Unit) = Page(component, back) {
    var time by remember { mutableIntStateOf(1) }
    var sound by remember { mutableIntStateOf(0) }
    val sounds = listOf(say("清晨", "Morning"), say("水滴", "Drops"), say("静音", "Silent"))
    FlymeSection(say("标记在前面", "The mark in front"))
    FlymeGroup(Modifier.selectableGroup()) {
        FlymeRadioRow(say("从不", "Never"), time == 0) { time = 0 }
        FlymeRadioRow(say("充电时", "While charging"), time == 1, say("拔掉电源后恢复", "Ends when you unplug the phone")) { time = 1 }
        FlymeRadioRow(say("一直", "Always"), time == 2, say("更费电", "Uses more battery")) { time = 2 }
    }
    FlymeSection(say("标记在行尾", "The mark at the end"))
    FlymeGroup {
        sounds.forEachIndexed { i, name -> FlymeAction(name, trailingContent = { FlymeRadio(i == sound) }) { sound = i } }
    }
    FlymeSection(say("不可用", "Not available"))
    FlymeGroup {
        FlymeRadioRow(say("已选中", "Chosen"), true, enabled = false) {}
        FlymeRadioRow(say("未选中", "Not chosen"), false, enabled = false) {}
    }
}

@Composable
internal fun StepBarPage(component: Component, back: () -> Unit) = Page(component, back) {
    var font by remember { mutableIntStateOf(1) }
    var memory by remember { mutableIntStateOf(2) }
    FlymeSection(say("带重置", "With a reset"))
    FlymeGroup { FlymeStepBar(say("字体大小", "Font size"), font, 7, onReset = { font = 1 }) { font = it } }
    FlymeSection(say("带文字", "With labels"))
    FlymeGroup {
        FlymeStepBar(say("内存扩展", "Extra memory"), memory, 4, listOf(say("关闭", "Off"), "4 GB", "8 GB", "16 GB")) { memory = it }
    }
    FlymeSection(say("不可用", "Not available"))
    FlymeGroup { FlymeStepBar(say("显示大小", "Display size"), 1, 3, listOf(say("小", "Small"), say("标准", "Normal"), say("大", "Large")), enabled = false) {} }
}

@Composable
internal fun RatingPage(component: Component, back: () -> Unit) = Page(component, back) {
    var stars by remember { mutableFloatStateOf(3f) }
    @Composable fun Middle(content: @Composable () -> Unit) =
        Column(Modifier.fillMaxWidth().padding(vertical = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) { content() }
    FlymeSection(say("打分", "Give stars"))
    FlymeGroup {
        Middle { FlymeRating(stars) { stars = it.toFloat() } }
        FlymeAction(say("你的评分", "Your rating"), "${stars.toInt()} / 5")
    }
    FlymeSection(say("只显示", "For reading only"))
    FlymeGroup {
        FlymeAction(say("天气", "Weather"), trailingContent = { FlymeRating(4.5f, small = true) })
        FlymeAction(say("日历", "Calendar"), trailingContent = { FlymeRating(5f, small = true) })
        FlymeAction(say("录音机", "Recorder"), trailingContent = { FlymeRating(0f, small = true) })
    }
    FlymeSection(say("不可用", "Not available"))
    FlymeGroup { Middle { FlymeRating(4f, enabled = false) {} } }
}

@Composable
internal fun WeekdaysPage(component: Component, back: () -> Unit) = Page(component, back) {
    var days by remember { mutableStateOf(setOf(0, 1, 2, 3, 4)) }
    var sunday by remember { mutableStateOf(false) }
    val inside = Modifier.padding(horizontal = 8.dp, vertical = 16.dp)
    FlymeSection(say("闹钟重复", "Repeat the alarm"))
    FlymeGroup {
        FlymeWeekdays(days, if (sunday) 6 else 0, modifier = inside) { days = it }
        FlymeToggle(say("从星期日开始", "Start with Sunday"), checked = sunday) { sunday = it }
    }
    FlymeSection(say("不可用", "Not available"))
    FlymeGroup { FlymeWeekdays(setOf(5, 6), enabled = false, modifier = inside) {} }
}

@Composable
internal fun ChipsPage(component: Component, back: () -> Unit) = Page(component, back) {
    var sort by remember { mutableIntStateOf(0) }
    var topics by remember { mutableStateOf(setOf(1, 4)) }
    val names = listOf(say("音乐", "Music"), say("旅行", "Travel"), say("摄影", "Photography"), say("美食", "Food"), say("读书", "Books"),
        say("户外运动", "Outdoors"), say("电影", "Films"), say("科技", "Technology"))
    FlymeSection(say("选一个", "Choose one"))
    FlymeChips(listOf(say("全部", "All"), say("图片", "Pictures"), say("视频", "Videos"), say("文档", "Documents")), sort) { sort = it }
    FlymeSection(say("选多个", "Choose several"))
    FlymeChips(names, topics) { topics = it }
    FlymeSection(say("不可用", "Not available"))
    FlymeChips(names.take(3), 1, enabled = false) {}
}

@Composable
internal fun CodePage(component: Component, back: () -> Unit) = Page(component, back) {
    val right = "123456"
    var code by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf(false) }
    FlymeCodeInput(if (done) say("密码正确", "That is the code") else say("输入 $right", "Enter $right"), code,
        error = if (wrong) say("密码错误，请重试", "Wrong code, try again") else null, modifier = Modifier.padding(top = 20.dp),
        onFull = { if (it == right) done = true else { wrong = true; code = "" } }) { code = it; wrong = false; done = false }
    FlymeSection(say("用系统键盘", "With the keyboard of the system"))
    var pin by remember { mutableStateOf("20") }
    FlymeCodeInput(say("四位数字", "Four digits"), pin, 4, pad = false) { pin = it }
    FlymeSection(say("不可用", "Not available"))
    FlymeCodeInput(say("请稍后再试", "Try again later"), "12", 4, pad = false, enabled = false) {}
}
