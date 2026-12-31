@file:OptIn(ExperimentalTestApi::class)

package com.eggfine.flymex.example

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import kotlin.test.assertTrue

/** What the pictures are drawn in: a phone of 360 by 760 dp. */
internal const val SHOT_WIDTH = 1080
internal const val SHOT_HEIGHT = 2280

/** How a shot opens what lies above its page, and how to tell that it did. */
internal enum class Opens { NOTHING, WINDOW, MESSAGE }

/**
 * One picture of the gallery. [page] is a part of the [Component.api] of its page, null stands for the list. What never
 * stops to move, as on a page that [turns], would otherwise be left out by the test and stay as it starts.
 */
internal class Shot(
    val name: String, val page: String?, val opens: Opens = Opens.NOTHING, val turns: Boolean = false,
    val steps: SkikoComposeUiTest.(say: (String, String) -> String) -> Unit = {}
)

/** With a finger. A mouse would stay there and leave the row marked. */
private fun SemanticsNodeInteraction.touch() = performTouchInput { click() }

private fun SkikoComposeUiTest.touch(text: String) = onNode(hasText(text) and hasClickAction()).performScrollTo().touch()

/** On a pad. Not by touch: on the desktop the last one would keep the focus and with it a darker ground. */
private fun SkikoComposeUiTest.key(digit: String) = onNode(hasText(digit) and hasClickAction() and !hasSetTextAction()).performSemanticsAction(SemanticsActions.OnClick)

private fun SkikoComposeUiTest.await(text: String) = waitUntil(timeoutMillis = 5000) { onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() }

internal val Shots: List<Shot> = listOf(
    Shot("list", null),
    Shot("page", "FlymeScaffold"),
    Shot("menu", "FlymeScaffold", Opens.WINDOW) { say -> onNodeWithContentDescription(say("更多选项", "More options")).touch() },
    Shot("tabs", "FlymeTabs"),
    Shot("foot-button", "FlymeFootButton"),
    Shot("toast", "rememberFlymeToast", Opens.MESSAGE) { say -> touch(say("一句话", "A few words")) },
    Shot("toast-done", "rememberFlymeToast", Opens.MESSAGE) { say -> touch(say("完成", "Done")) },
    Shot("loading", "FlymeLoading", turns = true),
    Shot("group", "FlymeGroup"),
    Shot("toggle", "FlymeToggle"),
    Shot("rows", "FlymeAction,"),
    Shot("choice", "FlymeChoice", Opens.WINDOW) { say -> touch(say("动画速度", "Animation speed")) },
    Shot("seek-bar", "FlymeSeekBar"),
    Shot("check", "FlymeCheck"),
    Shot("dialog", "FlymeSheet", Opens.WINDOW) { say -> touch(say("两个按钮", "Two buttons")) },
    Shot("notice", "FlymeSheet", Opens.WINDOW) { say -> touch(say("一个按钮", "One button")) },
    Shot("input", "FlymePanelInput", Opens.WINDOW) { say -> touch(say("手机名称", "Phone name")) },
    Shot("actions", "FlymeActionSheet", Opens.WINDOW) { say -> touch(say("壁纸", "Wallpaper")) },
    Shot("order", "FlymeOrderSheet", Opens.WINDOW) { say -> touch(say("快捷开关顺序", "Order of the switches")) },
    Shot("time", "FlymeTimeSheet", Opens.WINDOW) { say -> touch(say("时间", "Time")) },
    Shot("pick-one", "FlymePicker", Opens.WINDOW) { say ->
        touch(say("选一个", "Choose one"))
        await(say("北京", "Beijing"))
    },
    Shot("pick-several", "FlymePicker", Opens.WINDOW) { say ->
        touch(say("选多个", "Choose several"))
        await(say("北京", "Beijing"))
        // Not by touch: on the desktop the last one would keep the focus and with it a darker ground
        for (city in listOf(say("北京", "Beijing"), say("成都", "Chengdu"), say("沧州", "Cangzhou"))) onNodeWithText(city).performSemanticsAction(SemanticsActions.OnClick)
    },
    Shot("window", "FlymeWindow", Opens.WINDOW) { say -> touch(say("在中间打开", "Open in the middle")) },
    Shot("color", "FlymeColorItem"),
    Shot("color-wheel", "FlymeColorItem", Opens.WINDOW) { say -> touch(say("直接打开色轮", "Open the wheel")) },
    Shot("theme", "FlymeTheme"),
    Shot("progress-bar", "FlymeProgressBar", turns = true),
    Shot("progress-ring", "FlymeProgressRing", turns = true),
    Shot("progress-button", "FlymeProgressButton", turns = true),
    Shot("empty", "FlymeEmpty"),
    Shot("page-dots", "FlymePageDots"),
    Shot("page-notice", "FlymeNotice"),
    Shot("badge", "FlymeBadge"),
    Shot("loading-sheet", "FlymeLoadingSheet", Opens.WINDOW, turns = true) { say ->
        // Not by touch, as above: the focus would mark the row
        onNodeWithText(say("同步", "Sync")).performSemanticsAction(SemanticsActions.OnClick)
        mainClock.advanceTimeBy(600)
    },
    Shot("tip", "FlymeTip", Opens.WINDOW) { say -> onNodeWithText(say("指着图标", "Point at the icon")).performSemanticsAction(SemanticsActions.OnClick) },
    Shot("button", "FlymeButton"),
    Shot("code", "FlymeCodeInput") { repeat(3) { key("${it + 1}") } },
    Shot("code-wrong", "FlymeCodeInput") { say ->
        repeat(6) { key("9") }
        onNodeWithText(say("密码错误，请重试", "Wrong code, try again")).assertIsDisplayed()
    },
    Shot("code-keyboard", "FlymeCodeInput") { say -> onNodeWithContentDescription(say("请稍后再试", "Try again later")).performScrollTo() },
    Shot("radio", "FlymeRadio"),
    Shot("step-bar", "FlymeStepBar"),
    Shot("rating", "FlymeRating"),
    Shot("weekdays", "FlymeWeekdays"),
    Shot("chips", "FlymeChips"),
    Shot("bottom-bar", "FlymeBottomBar"),
    Shot("slide-tabs", "FlymeSlideTabs"),
    Shot("select", "FlymeSelectBar") { say ->
        touch(say("选择文件", "Select files"))
        for (file in listOf(say("旅行照片", "Travel photos"), say("会议记录", "Meeting notes"))) onNodeWithText(file).performSemanticsAction(SemanticsActions.OnClick)
    },
    Shot("fold", "FlymeFold"),
    Shot("date", "FlymeDateSheet", Opens.WINDOW) { say -> touch(say("生日", "Birthday")) },
    Shot("date-limits", "FlymeDateSheet", Opens.WINDOW) { say -> touch(say("取件日期", "Pickup date")) }
)

/** The name of one may begin like that of another. */
internal val Shot.component: Component? get() =
    page?.let { Components.find { one -> it in one.api.split(", ") } ?: Components.single { one -> it in one.api } }

/** Finds the page in the list, goes there as a reader would, and hands over what is on the screen then. */
internal fun Shot.take(isDark: Boolean, isChinese: Boolean, use: (ImageBitmap) -> Unit) =
    runSkikoComposeUiTest(Size(SHOT_WIDTH.toFloat(), SHOT_HEIGHT.toFloat()), Density(3f)) {
        val state = GalleryState(isDark, isChinese)
        setContent { Gallery(state, back = {}) }
        component?.let { component ->
            onNodeWithText(component.api).performScrollTo()
            if (turns) mainClock.autoAdvance = false
            onNodeWithText(component.api).touch()
            if (turns) mainClock.advanceTimeBy(1000) else waitForIdle()
            onNodeWithText(if (isChinese) component.aboutZh else component.aboutEn).assertIsDisplayed()
        }
        // A message goes again by itself
        if (opens == Opens.MESSAGE) mainClock.autoAdvance = false
        steps { zh, en -> if (isChinese) zh else en }
        // A touch that missed its row would still give a picture
        when (opens) {
            Opens.NOTHING -> if (!turns) waitForIdle()
            Opens.WINDOW -> {
                waitForIdle()
                assertTrue(onAllNodes(isRoot()).fetchSemanticsNodes().size > 1, "$name did not open")
            }
            Opens.MESSAGE -> {
                mainClock.advanceTimeBy(800)
                onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion)).assertExists()
            }
        }
        use(captureToImage())
    }
