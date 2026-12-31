package com.eggfine.flymex.example

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eggfine.flymex.FlymeAction
import com.eggfine.flymex.FlymeBottomBar
import com.eggfine.flymex.FlymeBottomItem
import com.eggfine.flymex.FlymeCheck
import com.eggfine.flymex.FlymeCommand
import com.eggfine.flymex.FlymeDate
import com.eggfine.flymex.FlymeDateSheet
import com.eggfine.flymex.FlymeFold
import com.eggfine.flymex.FlymeFoldText
import com.eggfine.flymex.FlymeGroup
import com.eggfine.flymex.FlymeSection
import com.eggfine.flymex.FlymeSelectAction
import com.eggfine.flymex.FlymeSelectActions
import com.eggfine.flymex.FlymeSelectBar
import com.eggfine.flymex.FlymeSlideTabs
import com.eggfine.flymex.FlymeToggle
import com.eggfine.flymex.LocalFlymeTones

/** Icons of the examples, in lines of 2 dp like those of the library. */
private fun icon(name: String, draw: PathBuilder.() -> Unit) = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
    .path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f, pathBuilder = draw).build()

private fun PathBuilder.box(left: Float, top: Float, right: Float, bottom: Float) {
    moveTo(left, top); lineTo(right, top); lineTo(right, bottom); lineTo(left, bottom); close()
}

private fun PathBuilder.circle(x: Float, y: Float, r: Float) {
    moveTo(x - r, y)
    arcToRelative(r, r, 0f, true, true, 2 * r, 0f)
    arcToRelative(r, r, 0f, true, true, -2 * r, 0f)
    close()
}

private val Folder = icon("Folder") {
    moveTo(3f, 5f); lineTo(9.5f, 5f); lineTo(12f, 8f); lineTo(21f, 8f); lineTo(21f, 19f); lineTo(3f, 19f); close()
}
private val Photo = icon("Photo") { box(3f, 4f, 21f, 20f); circle(8.5f, 9.5f, 1.5f); moveTo(4f, 18f); lineTo(14.5f, 11.5f); lineTo(21f, 16.5f) }
private val Saved = icon("Saved") { moveTo(6f, 3.5f); lineTo(18f, 3.5f); lineTo(18f, 20f); lineTo(12f, 15.5f); lineTo(6f, 20f); close() }
private val Person = icon("Person") { circle(12f, 8f, 4f); moveTo(4f, 20.5f); curveTo(5f, 12.5f, 19f, 12.5f, 20f, 20.5f) }
private val Share = icon("Share") {
    moveTo(12f, 15f); lineTo(12f, 4f); moveTo(7.5f, 8f); lineTo(12f, 3.7f); lineTo(16.5f, 8f)
    moveTo(4f, 13f); lineTo(4f, 20f); lineTo(20f, 20f); lineTo(20f, 13f)
}
private val Rename = icon("Rename") { moveTo(4f, 20f); lineTo(4f, 15.5f); lineTo(15.5f, 4f); lineTo(20f, 8.5f); lineTo(8.5f, 20f); close() }
private val Bin = icon("Bin") { moveTo(3f, 6f); lineTo(21f, 6f); moveTo(9f, 5f); lineTo(9f, 3f); lineTo(15f, 3f); lineTo(15f, 5f); box(5.5f, 6f, 18.5f, 20.5f) }

/** Something new, or how much of it. */
@Composable
private fun Mark(count: Int? = null) {
    val red = LocalFlymeTones.current.error
    if (count == null) Box(Modifier.background(Color.White, CircleShape).padding(1.dp).size(8.dp).background(red, CircleShape))
    else Box(Modifier.background(Color.White, CircleShape).padding(1.dp).widthIn(min = 18.dp).background(red, CircleShape).padding(horizontal = 5.dp, vertical = 2.5.dp),
        Alignment.Center) { BasicText("$count", style = TextStyle(Color.White, 10.sp, FontWeight.Bold, lineHeight = 13.sp)) }
}

@Composable
internal fun BottomBarPage(component: Component, back: () -> Unit) {
    var section by remember { mutableIntStateOf(0) }
    val sections = listOf(
        FlymeBottomItem(say("文件", "Files"), Folder),
        FlymeBottomItem(say("相册", "Photos"), Photo, badge = { Mark(3) }),
        FlymeBottomItem(say("收藏", "Saved"), Saved),
        FlymeBottomItem(say("我的", "Me"), Person, badge = { Mark() })
    )
    Page(component, back, bottomBar = { FlymeBottomBar(sections, section) { section = it } }) {
        FlymeSection(sections[section].text)
        FlymeGroup { for (i in 1..12) FlymeAction("${sections[section].text} $i") }
    }
}

@Composable
internal fun SlideTabsPage(component: Component, back: () -> Unit) = Page(component, back) {
    var few by remember { mutableIntStateOf(0) }
    var many by remember { mutableIntStateOf(5) }
    val kinds = listOf(say("闹钟", "Alarm"), say("时钟", "Clock"), say("计时", "Timer"))
    val topics = listOf(say("推荐", "For you"), say("热点", "Top stories"), say("科技", "Technology"), say("数码", "Gadgets"), say("体育", "Sports"),
        say("财经", "Finance"), say("汽车", "Cars"), say("旅行", "Travel"), say("美食", "Food"), say("音乐", "Music"))
    FlymeSection(say("放得下", "All of them fit"))
    FlymeSlideTabs(kinds, few) { few = it }
    FlymeGroup(Modifier.padding(top = 8.dp)) { FlymeAction(kinds[few]) }
    FlymeSection(say("可以滚动", "They scroll"))
    FlymeSlideTabs(topics, many) { many = it }
    FlymeGroup(Modifier.padding(top = 8.dp)) { for (i in 1..3) FlymeAction("${topics[many]} $i") }
}

@Composable
internal fun SelectPage(component: Component, back: () -> Unit) {
    val names = listOf(say("旅行照片", "Travel photos"), say("会议记录", "Meeting notes"), say("合同", "Contract"), say("录音", "Recording"), say("歌单", "Playlist"))
    var files by remember { mutableStateOf(names.indices.toSet()) }
    var chosen by remember { mutableStateOf<Set<Int>?>(null) }
    var last by remember { mutableStateOf<String?>(null) }
    val now = chosen.orEmpty()
    val share = say("分享", "Share")
    val rename = say("重命名", "Rename")
    val delete = say("删除", "Delete")
    fun done(what: String) { last = "$what: ${now.size}"; chosen = null }
    val actions = listOf(
        FlymeSelectAction(share, Share, now.isNotEmpty()) { done(share) },
        FlymeSelectAction(rename, Rename, now.size == 1) { done(rename) },
        FlymeSelectAction(delete, Bin, now.isNotEmpty()) { files -= now; done(delete) }
    )
    Page(component, back,
        titleBar = if (chosen == null) null else { { FlymeSelectBar(say("选择文件", "Select files"), now.size, files.size, { chosen = null }) { chosen = if (it) files else emptySet() } } },
        bottomBar = if (chosen == null) null else { { FlymeSelectActions(actions) } }
    ) {
        FlymeSection(say("文件", "Files"))
        FlymeGroup {
            for (i in files) FlymeAction(names[i], trailingContent = { if (chosen != null) FlymeCheck(i in now, Modifier.padding(end = 4.dp)) },
                onClick = if (chosen == null) null else { { chosen = if (i in now) now - i else now + i } })
        }
        if (chosen == null) FlymeGroup {
            if (files.isNotEmpty()) FlymeCommand(say("选择文件", "Select files"), last) { chosen = emptySet() }
            else FlymeCommand(say("恢复文件", "Bring the files back"), last) { files = names.indices.toSet() }
        }
    }
}

@Composable
internal fun FoldPage(component: Component, back: () -> Unit) = Page(component, back) {
    var phone by remember { mutableStateOf(true) }
    var work by remember { mutableStateOf(false) }
    var birthdays by remember { mutableStateOf(true) }
    var holidays by remember { mutableStateOf(false) }
    var meetings by remember { mutableStateOf(true) }
    FlymeSection(say("列表行", "Rows"))
    FlymeGroup {
        FlymeFold(say("本机日历", "Calendars on this phone"), say("生日、节假日", "Birthdays, holidays"), phone, { phone = it }) {
            FlymeToggle(say("生日", "Birthdays"), checked = birthdays) { birthdays = it }
            FlymeToggle(say("节假日", "Holidays"), checked = holidays) { holidays = it }
        }
        FlymeFold(say("工作日历", "Work calendars"), open = work, onOpenChange = { work = it }) {
            FlymeToggle(say("会议", "Meetings"), checked = meetings) { meetings = it }
        }
    }
    FlymeSection(say("长文字", "A long text"))
    FlymeGroup {
        FlymeFoldText(say(
            "周六上午九点在公园南门集合，沿着湖边走到观景台，大约三公里，路面平整，带小朋友也没有问题。中午在草地上野餐，请自己准备食物和水。如果下雨，活动改到下周六，前一天晚上会在群里通知。下午两点左右结束，之后可以自由活动。",
            "We meet at the south gate of the park at nine on Saturday morning and walk along the lake to the lookout. That is about three kilometers on even ground, so children can come along. At noon there is a picnic on the grass. Please bring your own food and water. If it rains, we move to the next Saturday."
        ), Modifier.padding(horizontal = 16.dp, vertical = 8.dp), lines = 3)
    }
}

private val Months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

@Composable
internal fun DatePage(component: Component, back: () -> Unit) = Page(component, back) {
    var birthday by remember { mutableStateOf(FlymeDate(1996, 2, 29)) }
    var pickup by remember { mutableStateOf(FlymeDate(2026, 3, 11)) }
    var asks by remember { mutableIntStateOf(0) }
    val chinese = LocalChinese.current
    fun write(date: FlymeDate) = if (chinese) "${date.year}年${date.month}月${date.day}日" else "${Months[date.month - 1]} ${date.day}, ${date.year}"
    FlymeSection(say("日期在标题里", "With the date in the title"))
    FlymeGroup { FlymeAction(say("生日", "Birthday"), write(birthday)) { asks = 1 } }
    FlymeSection(say("限定范围", "Within limits"))
    FlymeGroup { FlymeAction(say("取件日期", "Pickup date"), write(pickup)) { asks = 2 } }
    Note(say("可选 2026年3月10日 到 2027年2月20日。", "From Mar 10, 2026 to Feb 20, 2027."))
    FlymeDateSheet(asks == 1, say("生日", "Birthday"), birthday, { asks = 0 }, shown = ::write) { birthday = it; asks = 0 }
    FlymeDateSheet(asks == 2, say("取件日期", "Pickup date"), pickup, { asks = 0 }, FlymeDate(2026, 3, 10), FlymeDate(2027, 2, 20)) { pickup = it; asks = 0 }
}
