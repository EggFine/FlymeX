package com.eggfine.flymex.example

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.eggfine.flymex.FlymeAction
import com.eggfine.flymex.FlymeChoice
import com.eggfine.flymex.FlymeGroup
import com.eggfine.flymex.FlymeMenuItem
import com.eggfine.flymex.FlymeScaffold
import com.eggfine.flymex.FlymeSection
import com.eggfine.flymex.FlymeTexts
import com.eggfine.flymex.FlymeTheme
import com.eggfine.flymex.FlymeToggle
import com.eggfine.flymex.LocalFlymeColors

/** What the reader has chosen. [page] is the [Component.api] of the page that is open, or null at the list. */
@Stable
class GalleryState(isDark: Boolean, isChinese: Boolean, page: String? = null) {
    var isDark by mutableStateOf(isDark)
    var isChinese by mutableStateOf(isChinese)
    var page by mutableStateOf(page)
}

private val Saver = listSaver<GalleryState, Any?>({ listOf(it.isDark, it.isChinese, it.page) }) {
    GalleryState(it[0] as Boolean, it[1] as Boolean, it[2] as String?)
}

/** Starts in the language of the system: Chinese, or English for every other one. */
@Composable
fun rememberGalleryState(isDark: Boolean): GalleryState =
    rememberSaveable(saver = Saver) { GalleryState(isDark, Locale.current.language == "zh") }

internal val LocalChinese = staticCompositionLocalOf { false }

/** The gallery speaks two languages. Both stand side by side where they are used. */
@Composable
@ReadOnlyComposable
fun say(zh: String, en: String): String = if (LocalChinese.current) zh else en

/**
 * A list of all components. Each leads to a page on which it can be tried. [more] are those of the platform.
 * Without [back] the list has no arrow, for a system on which apps do not close themselves.
 */
@Composable
fun Gallery(state: GalleryState, back: (() -> Unit)?, version: String? = null, more: List<Component> = emptyList()) {
    val components = Components + more
    val scroll = rememberScrollState()
    CompositionLocalProvider(LocalChinese provides state.isChinese) {
        FlymeTheme(state.isDark, if (state.isChinese) Chinese else English) {
            AnimatedContent(components.find { it.api == state.page }, Modifier.fillMaxSize(), {
                val leaves = targetState == null
                val move = tween<IntOffset>(350, easing = CubicBezierEasing(.2f, .5f, .05f, 1f))
                (slideInHorizontally(move) { if (leaves) -it / 4 else it } togetherWith slideOutHorizontally(move) { if (leaves) it else -it / 4 })
                    .apply { targetContentZIndex = if (leaves) 0f else 1f }
            }, label = "page") { open ->
                if (open != null) open.page(open) { state.page = null }
                // A second touch on the arrow of a page may land here while the list still moves in. It should not leave the app.
                else FlymeScaffold("FlymeX", back?.let { leave -> { if (!transition.isRunning) leave() } }, actions = listOf(
                    FlymeMenuItem(say("切换深色模式", "Switch dark mode")) { state.isDark = !state.isDark },
                    FlymeMenuItem(say("English", "简体中文")) { state.isChinese = !state.isChinese }
                )) { padding ->
                    Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(padding)) { Catalog(state, components, version) }
                }
            }
        }
    }
}

/** The gesture or the key of the system that leads from a page back to the list. */
@Composable
internal fun SystemBack(state: GalleryState) = NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None),
    isBackEnabled = state.page != null) { state.page = null }

@Composable
private fun Catalog(state: GalleryState, components: List<Component>, version: String?) {
    FlymeSection(say("外观", "Appearance"))
    FlymeGroup {
        FlymeToggle(say("深色模式", "Dark mode"), checked = state.isDark) { state.isDark = it }
        FlymeChoice(say("语言", "Language"), listOf("简体中文", "English"), if (state.isChinese) 0 else 1) { state.isChinese = it == 0 }
    }
    components.groupBy { it.kind }.forEach { (kind, those) ->
        FlymeSection(say(kind.zh, kind.en))
        FlymeGroup { those.forEach { one -> FlymeAction(say(one.zh, one.en), one.api) { state.page = one.api } } }
    }
    val links = LocalUriHandler.current
    FlymeSection(say("关于", "About"))
    FlymeGroup {
        if (version != null) FlymeAction(say("版本", "Version"), version)
        FlymeAction(say("源代码", "Source code"), "github.com/EggFine/FlymeX") { runCatching { links.openUri("https://github.com/EggFine/FlymeX") } }
    }
    Note(say("FlymeX 是非官方项目，与魅族没有关联。Flyme 是魅族的商标。", "FlymeX is unofficial and not affiliated with Meizu. Flyme is a trademark of Meizu."))
}

/** The page of one component: what it is for, and then the thing itself. */
@Composable
fun Page(
    component: Component, back: () -> Unit, actions: List<FlymeMenuItem> = emptyList(), bottomBar: (@Composable () -> Unit)? = null,
    titleBar: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit
) = FlymeScaffold(say(component.zh, component.en), back, actions = actions, bottomBar = bottomBar, titleBar = titleBar) { padding ->
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(padding)) {
        Note(say(component.aboutZh, component.aboutEn))
        content()
    }
}

@Composable
internal fun Note(text: String) = BasicText(text, Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 8.dp),
    TextStyle(LocalFlymeColors.current.secondaryText, 14.sp, lineHeight = 20.sp))

private val English = FlymeTexts()
private val Chinese = FlymeTexts(
    back = "返回", more = "更多选项", ok = "确定", cancel = "取消", reset = "重置", clear = "清除", search = "搜索",
    loading = "正在加载…", nothingFound = "没有找到", selected = { "已选 $it 项" }, moveUp = "上移", moveDown = "下移",
    hour = "时", minute = "分", customColor = "自定义", hue = "色相", saturation = "饱和度", brightness = "亮度",
    colorCode = "颜色代码", invalidColorCode = { "请输入 6 位或 8 位代码，例如 $it" },
    close = "关闭", unread = "有新内容", pageOf = { page, count -> "第 $page 页，共 $count 页" },
    weekdays = listOf("一", "二", "三", "四", "五", "六", "日"),
    weekdayNames = listOf("星期一", "星期二", "星期三", "星期四", "星期五", "星期六", "星期日"),
    rating = "评分", stars = { some, all -> "$some 颗星，共 $all 颗" }, delete = "删除",
    selectAll = "全选", selectNone = "全不选", unfold = "更多", year = "年", month = "月", day = "日", dateNames = listOf("年", "月", "日")
)
