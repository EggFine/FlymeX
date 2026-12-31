package com.eggfine.flymex.example

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eggfine.flymex.FlymeAction
import com.eggfine.flymex.FlymeArrow
import com.eggfine.flymex.FlymeBadge
import com.eggfine.flymex.FlymeBadgeBox
import com.eggfine.flymex.FlymeCommand
import com.eggfine.flymex.FlymeEmpty
import com.eggfine.flymex.FlymeGroup
import com.eggfine.flymex.FlymeLoadingSheet
import com.eggfine.flymex.FlymeNotice
import com.eggfine.flymex.FlymePageDots
import com.eggfine.flymex.FlymeProgressBar
import com.eggfine.flymex.FlymeProgressButton
import com.eggfine.flymex.FlymeProgressRing
import com.eggfine.flymex.FlymeProgressState
import com.eggfine.flymex.FlymeSection
import com.eggfine.flymex.FlymeTip
import com.eggfine.flymex.LocalFlymeColors
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

private val Download = ImageVector.Builder("Download", 24.dp, 24.dp, 24f, 24f).path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f) {
    moveTo(12f, 3.5f); lineTo(12f, 15.5f)
    moveTo(6.5f, 10f); lineTo(12f, 15.5f); lineTo(17.5f, 10f)
    moveTo(4.5f, 20f); lineTo(19.5f, 20f)
}.build()

private val Mail = ImageVector.Builder("Mail", 24.dp, 24.dp, 24f, 24f).path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f) {
    moveTo(3f, 5.5f); lineTo(21f, 5.5f); lineTo(21f, 18.5f); lineTo(3f, 18.5f); close()
    moveTo(3f, 6.5f); lineTo(12f, 13f); lineTo(21f, 6.5f)
}.build()

@Composable
private fun Icon(image: ImageVector, size: Int = 24) =
    Image(image, null, Modifier.size(size.dp), colorFilter = ColorFilter.tint(LocalFlymeColors.current.primaryText))

/** Something that takes a while: null until it is started, and then up to 1. */
@Composable
private fun rememberWork(start: Float?): Pair<Float?, (Float?) -> Unit> {
    var done by remember { mutableStateOf(start) }
    var round by remember { mutableIntStateOf(0) }
    LaunchedEffect(round) {
        if (round > 0) while ((done ?: 1f) < 1f) {
            delay(400)
            done = done?.let { (it + .08f).coerceAtMost(1f) }
        }
    }
    return done to { done = it; round++ }
}

private fun percent(part: Float) = "${(part * 100).roundToInt()}%"

@Composable
internal fun ProgressBarPage(component: Component, back: () -> Unit) = Page(component, back) {
    val (done, begin) = rememberWork(.6f)
    val part = done ?: 0f
    val name = say("系统更新", "System update")
    FlymeSection(say("知道进度", "Progress is known"))
    FlymeGroup {
        FlymeAction(name, if (part < 1f) say("已下载 ${percent(part)}", "${percent(part)} downloaded") else say("下载完成", "Downloaded"))
        FlymeProgressBar(part, Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), name)
        FlymeCommand(say("重新下载", "Download again")) { begin(0f) }
    }
    val waiting = say("正在连接", "Connecting")
    FlymeSection(say("不知道进度", "Progress is not known"))
    FlymeGroup {
        FlymeAction(waiting)
        FlymeProgressBar(null, Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), waiting)
    }
}

@Composable
internal fun ProgressRingPage(component: Component, back: () -> Unit) = Page(component, back) {
    val (done, begin) = rememberWork(.6f)
    val part = done ?: 0f
    FlymeSection(say("放在行尾", "At the end of a row"))
    FlymeGroup {
        FlymeAction(say("音乐", "Music"), say("正在下载 ${percent(part)}", "Downloading, ${percent(part)}"), trailingContent = { FlymeProgressRing(part) })
        FlymeAction(say("照片", "Photos"), say("正在等待", "Waiting"), trailingContent = { FlymeProgressRing(null) })
        FlymeCommand(say("重新下载", "Download again")) { begin(0f) }
    }
    FlymeSection(say("中间有内容", "With something in the middle"))
    FlymeGroup {
        Row(Modifier.fillMaxWidth().padding(16.dp), Arrangement.SpaceEvenly, Alignment.CenterVertically) {
            FlymeProgressRing(part, text = percent(part))
            FlymeProgressRing(part, icon = Download)
            FlymeProgressRing(part, Modifier.size(80.dp), text = percent(part), line = 5.dp)
        }
    }
}

@Composable
internal fun ProgressButtonPage(component: Component, back: () -> Unit) = Page(component, back) {
    val get = say("下载", "Get")
    val stop = say("停止", "Stop")
    val open = say("打开", "Open")
    val retry = say("重试", "Retry")
    @Composable
    fun Try(name: String, summary: String, start: Float?, wide: Boolean = false) {
        val (done, begin) = rememberWork(start)
        val state = if (done == null) FlymeProgressState.READY else if (done < 1f) FlymeProgressState.RUNNING else FlymeProgressState.DONE
        val text = if (done == null) get else if (done < 1f) (if (wide) percent(done) else stop) else open
        val button = @Composable { at: Modifier ->
            FlymeProgressButton(text, state, done, wide, modifier = at) { begin(if (state == FlymeProgressState.READY) 0f else null) }
        }
        if (wide) button(Modifier.padding(16.dp)) else FlymeAction(name, summary, trailingContent = { button(Modifier) })
    }
    FlymeSection(say("宽按钮", "Wide"))
    FlymeGroup {
        Try("", "", null, wide = true)
        Try("", "", .48f, wide = true)
    }
    FlymeSection(say("小按钮", "Small"))
    FlymeGroup {
        Try(say("时钟", "Clock"), say("还没有下载", "Not downloaded"), null)
        Try(say("日历", "Calendar"), say("正在下载", "Downloading"), .6f)
        Try(say("天气", "Weather"), say("已经安装", "Installed"), 1f)
        FlymeAction(say("地图", "Maps"), say("不知道进度", "Progress not known"), trailingContent = { FlymeProgressButton(stop, FlymeProgressState.RUNNING) {} })
        FlymeAction(say("音乐", "Music"), say("下载失败", "Download failed"), trailingContent = { FlymeProgressButton(retry, FlymeProgressState.FAILED) {} })
        FlymeAction(say("相机", "Camera"), say("不可用", "Not available"), trailingContent = { FlymeProgressButton(get, FlymeProgressState.READY, enabled = false) {} })
    }
}

@Composable
internal fun BadgePage(component: Component, back: () -> Unit) = Page(component, back) {
    var count by remember { mutableIntStateOf(5) }
    @Composable
    fun Line(title: String, badge: @Composable () -> Unit) = FlymeAction(title, trailingContent = {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { badge(); FlymeArrow() }
    }) {}
    FlymeSection(say("放在行尾", "At the end of a row"))
    FlymeGroup {
        Line(say("系统更新", "System update")) { FlymeBadge() }
        Line(say("短信", "Messages")) { FlymeBadge(count) }
        Line(say("邮件", "Mail")) { FlymeBadge(128) }
        Line(say("主题", "Themes")) { FlymeBadge(say("新", "New")) }
    }
    FlymeSection(say("放在图标上", "On an icon"))
    FlymeGroup {
        Row(Modifier.fillMaxWidth().padding(16.dp), Arrangement.SpaceEvenly) {
            FlymeBadgeBox({ FlymeBadge() }) { Icon(Mail, 32) }
            FlymeBadgeBox({ FlymeBadge(count) }) { Icon(Mail, 32) }
            FlymeBadgeBox({ FlymeBadge(128) }) { Icon(Mail, 32) }
            FlymeBadgeBox({ FlymeBadge(0) }) { Icon(Mail, 32) }
        }
        FlymeCommand(say("再来一条", "One more")) { count++ }
        FlymeCommand(say("全部看过", "All read"), say("数字为 0 时不显示", "Zero shows no badge"), enabled = count > 0) { count = 0 }
    }
}

@Composable
internal fun EmptyPage(component: Component, back: () -> Unit) = Page(component, back) {
    var found by remember { mutableStateOf(false) }
    if (!found) FlymeEmpty(say("还没有录音", "No recordings yet"), say("录好的声音会显示在这里。", "What you record will show up here."),
        Modifier.fillMaxWidth().height(560.dp), say("添加示例", "Add a sample"), { found = true })
    else {
        FlymeSection(say("录音", "Recordings"))
        FlymeGroup {
            FlymeAction(say("录音 1", "Recording 1"), "00:42")
            FlymeCommand(say("全部删除", "Delete all")) { found = false }
        }
    }
}

@Composable
internal fun PageDotsPage(component: Component, back: () -> Unit) = Page(component, back) {
    val pager = rememberPagerState(1) { 4 }
    val c = LocalFlymeColors.current
    FlymeSection(say("左右滑动", "Swipe sideways"))
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        HorizontalPager(pager) { i ->
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(200.dp).background(c.cardSurface, RoundedCornerShape(10.dp)), Alignment.Center) {
                BasicText(say("第 ${i + 1} 页", "Page ${i + 1}"), style = TextStyle(c.secondaryText, 17.sp))
            }
        }
        FlymePageDots(pager.pageCount, pager.currentPage, Modifier.padding(16.dp))
    }
}

@Composable
internal fun NoticePage(component: Component, back: () -> Unit) = Page(component, back) {
    var on by remember { mutableStateOf(false) }
    var opened by remember { mutableIntStateOf(0) }
    var closed by remember { mutableStateOf(false) }
    if (!on) FlymeNotice(say("通知权限已关闭", "Notifications are off"), action = say("开启", "Turn on"), onAction = { on = true })
    FlymeNotice(say("有新版本可以下载", "A new version is ready to download"), onAction = { opened++ })
    if (!closed) FlymeNotice(say("存储空间不足，部分功能可能无法使用。", "Storage is almost full. Some features may stop working."), warning = true,
        onClose = { closed = true })
    FlymeSection(say("状态", "State"))
    FlymeGroup {
        FlymeAction(say("打开次数", "Opened"), "$opened")
        FlymeCommand(say("全部显示", "Show all"), enabled = on || closed) { on = false; closed = false }
    }
}

@Composable
internal fun LoadingSheetPage(component: Component, back: () -> Unit) = Page(component, back) {
    var busy by remember { mutableStateOf<String?>(null) }
    // Keeps its words while it goes
    var words by remember { mutableStateOf("") }
    LaunchedEffect(busy) {
        words = busy ?: return@LaunchedEffect
        delay(3000)
        busy = null
    }
    val sync = say("正在同步…", "Syncing…")
    FlymeSection(say("三秒后自动关闭", "Closes after three seconds"))
    FlymeGroup {
        FlymeAction(say("同步", "Sync")) { busy = sync }
        FlymeAction(say("不带文字", "Without words")) { busy = "" }
    }
    FlymeLoadingSheet(busy != null, busy ?: words) { busy = null }
}

@Composable
internal fun TipPage(component: Component, back: () -> Unit) = Page(component, back) {
    var open by remember { mutableIntStateOf(-1) }
    val texts = listOf(say("从这里下载，完成后会通知你。", "Download it here. You will be told when it is done."), say("这里", "Here"),
        say("气泡会留在屏幕里", "The bubble stays on the screen"))
    @Composable
    fun Spot(i: Int) = Box {
        Icon(if (i == 0) Download else Mail)
        FlymeTip(open == i, texts[i], { if (open == i) open = -1 })
    }
    FlymeSection(say("提示", "Tips"))
    FlymeGroup {
        FlymeAction(say("指着图标", "Point at the icon"), trailingContent = { Spot(0) }) { open = 0 }
        FlymeAction(say("较短的文字", "A short one"), trailingContent = { Spot(1) }) { open = 1 }
        FlymeAction(say("指着左边", "Point to the other side"), trailingContent = {}) { open = 2 }
        Row(Modifier.padding(start = 16.dp, bottom = 16.dp)) { Spot(2) }
    }
}
