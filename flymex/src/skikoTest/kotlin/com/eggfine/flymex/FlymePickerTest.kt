package com.eggfine.flymex

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@OptIn(ExperimentalTestApi::class)
class FlymePickerTest {
    @Test
    fun namesStandAtTheirLetter() {
        val letter = letterIndex()
        val names = mapOf("Alipay" to 'A', "zoom" to 'Z', "Édition" to 'E', "阿里云盘" to 'A', "百度" to 'B', "支付宝" to 'Z', "微信" to 'W',
            "淘宝" to 'T', "日历" to 'R', "设置" to 'S', "音乐" to 'Y', "座" to 'Z', "欧拉" to 'O', "计算器" to 'J')
        assertEquals(names, names.mapValues { letter(it.key) })
        listOf("", "360", "★").forEach { assertNull(letter(it), it) }
    }

    /** Names are put in order beside the test. A browser has only one thread, so the test has to let go of it meanwhile. */
    private suspend fun ComposeUiTest.awaitUntil(condition: () -> Boolean) {
        repeat(500) {
            if (condition()) return
            withContext(Dispatchers.Default) { delay(10) }
        }
        fail("nothing appeared")
    }

    private suspend fun ComposeUiTest.picker(multiple: Boolean, initial: List<String> = emptyList()): () -> List<String>? {
        var result: List<String>? = null
        val items = listOf("com.tencent.mm" to "微信", "com.b" to "Browser", "com.a" to "Calendar", "com.c" to "Calendar").map { FlymePickerItem(it.first, it.second) }
        setContent {
            FlymeTheme(isDark = false) {
                FlymePickerWindow(true, {}) { FlymePicker("Apps", items, initial, multiple = multiple, onCancel = {}, onConfirm = { result = it }) }
            }
        }
        awaitUntil { onAllNodes(hasText("微信")).fetchSemanticsNodes().isNotEmpty() }
        return { result }
    }

    @Test
    fun oneReplacesTheOther() = runComposeUiTest {
        val result = picker(multiple = false)
        onNodeWithText("OK").performClick()
        assertNull(result())
        onNodeWithText("Browser").performClick()
        onNodeWithText("微信").performClick()
        onNodeWithText("OK").performClick()
        assertEquals(listOf("com.tencent.mm"), result())
    }

    @Test
    fun severalAreCountedInTheTitle() = runComposeUiTest {
        val result = picker(multiple = true, initial = listOf("com.b"))
        // Above the first choice, and among the letters at the edge
        onAllNodes(hasText("★")).assertCountEquals(2)
        // Two of the same name are told apart by their key
        onNodeWithText("com.a").performClick()
        onNodeWithText("2 selected").assertExists()
        onNodeWithText("OK").performClick()
        assertEquals(listOf("com.b", "com.a"), result())
    }

    private suspend fun ComposeUiTest.listWithAFoot() {
        val items = List(60) { FlymePickerItem("key$it", "${'A' + it % 26}$it") }
        mainClock.autoAdvance = false
        setContent {
            FlymeTheme(isDark = false) {
                FlymePickerWindow(true, {}) {
                    FlymePicker("Apps", items, emptyList(), onCancel = {}, onConfirm = {}, foot = { FlymeCommand("Other") {} })
                }
            }
        }
        // Looked at after every frame, as a phone draws every one
        awaitUntil { mainClock.advanceTimeByFrame(); onAllNodes(hasText("A0")).fetchSemanticsNodes().isNotEmpty() || onAllNodes(hasText("Other")).fetchSemanticsNodes().isNotEmpty() }
        mainClock.advanceTimeBy(1000)
        onNodeWithText("A0").assertIsDisplayed()
        onNodeWithText("Other").assertDoesNotExist()
    }

    /** The foot was once there a moment before the rest, and the list then stayed at its end. */
    @Test
    fun listStartsAtItsTopWithAFoot() = runComposeUiTest { listWithAFoot() }

    /** Only happened now and then. */
    @Test
    fun listStartsAtItsTopWithAFootAgain() = runComposeUiTest { listWithAFoot() }

    @Test
    fun listStartsAtItsTopWithAFootOnceMore() = runComposeUiTest { listWithAFoot() }

    @Test
    fun searchFindsNamesAndKeys() = runComposeUiTest {
        picker(multiple = false)
        val field = onNode(hasSetTextAction())
        field.performTextInput("TENCENT")
        onNodeWithText("微信").assertExists()
        onNodeWithText("Browser").assertDoesNotExist()
        field.performTextInput("?")
        onNodeWithText("Nothing found").assertExists()
        onNodeWithContentDescription("Clear").performClick()
        onNodeWithText("Browser").assertExists()
    }

    @OptIn(ExperimentalMultiplatform::class)
    @IgnoreOnWeb
    @IgnoreOnMac
    @Test
    fun mouseWheelLeavesTheWindowInPlace() = runComposeUiTest {
        val items = List(60) { FlymePickerItem("key$it", "${'A' + it % 26}$it") }
        setContent { FlymeTheme(isDark = false) { FlymePickerWindow(true, {}) { FlymePicker("Apps", items, emptyList(), onCancel = {}, onConfirm = {}) } } }
        awaitUntil { onAllNodes(hasText("A0")).fetchSemanticsNodes().isNotEmpty() }
        val title = onNodeWithText("Apps").fetchSemanticsNode().positionInRoot
        val list = onNode(hasScrollToIndexAction())
        fun scrolled() = list.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()
        list.performMouseInput { moveTo(center); scroll(3f) }
        assertTrue(scrolled() > 0f)
        list.performMouseInput { scroll(-9f) }
        assertEquals(0f, scrolled())
        assertEquals(title, onNodeWithText("Apps").fetchSemanticsNode().positionInRoot)
    }

    @Test
    fun fingerPullsTheWindowAway() = runComposeUiTest {
        var closed = 0
        val items = List(60) { FlymePickerItem("key$it", "${'A' + it % 26}$it") }
        setContent { FlymeTheme(isDark = false) { FlymePickerWindow(true, { closed++ }) { FlymePicker("Apps", items, emptyList(), onCancel = {}, onConfirm = {}) } } }
        awaitUntil { onAllNodes(hasText("A0")).fetchSemanticsNodes().isNotEmpty() }
        val title = onNodeWithText("Apps").fetchSemanticsNode().positionInRoot
        fun pull(by: Int) = onNode(hasScrollToIndexAction()).performTouchInput {
            down(center)
            repeat(10) { moveBy(Offset(0f, by * density / 10), 50) }
            advanceEventTime(500)
            up()
        }
        pull(50)
        assertEquals(0, closed)
        assertEquals(title, onNodeWithText("Apps").fetchSemanticsNode().positionInRoot)
        pull(150)
        assertEquals(1, closed)
    }

    @OptIn(ExperimentalMultiplatform::class)
    @IgnoreOnWeb
    @IgnoreOnMac
    @Test
    fun timeWheelRestsOnARowAfterAMouse() = runComposeUiTest {
        setContent { FlymeTheme(isDark = false) { FlymeTimeSheet(true, "Alarm", 12, 30, {}) { _, _ -> } } }
        val wheel = onNodeWithContentDescription("h")
        fun look() = wheel.captureToImage().toPixelMap().buffer
        val start = look()
        wheel.performMouseInput { moveTo(center); scroll(3.3f) }
        mainClock.advanceTimeBy(2000)
        val rested = look()
        assertFalse(start.contentEquals(rested))
        // Set to the same hour it stands exactly on its row, and nothing may move by that
        val hour = wheel.fetchSemanticsNode().config[SemanticsProperties.StateDescription].toFloat()
        wheel.performSemanticsAction(SemanticsActions.SetProgress) { it(hour) }
        waitForIdle()
        assertTrue(rested.contentEquals(look()))
    }

    @Test
    fun buttonsStayOnALowScreen() = runSkikoComposeUiTest(Size(800f, 360f)) {
        var time: Pair<Int, Int>? = null
        setContent { FlymeTheme(isDark = false) { FlymeTimeSheet(true, "Alarm", 7, 30, {}) { hour, minute -> time = hour to minute } } }
        onNodeWithText("OK").assertIsDisplayed().assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(7 to 30, time)
    }

    @Test
    fun wheelsTellTheTimeInTheirMiddle() = runComposeUiTest {
        var time: Pair<Int, Int>? = null
        setContent { FlymeTheme(isDark = false) { FlymeTimeSheet(true, "Alarm", 23, 0, {}) { hour, minute -> time = hour to minute } } }
        onNodeWithText("OK").performClick()
        assertEquals(23 to 0, time)
        onNodeWithContentDescription("min").performSemanticsAction(SemanticsActions.SetProgress) { it(45f) }
        onNodeWithText("OK").performClick()
        assertEquals(23 to 45, time)
        // One row up is one hour on, past midnight
        onNodeWithContentDescription("h").performTouchInput { down(center); repeat(30) { moveBy(Offset(0f, -2 * density), 30) }; advanceEventTime(500); up() }
        onNodeWithText("OK").performClick()
        assertEquals(0 to 45, time)
    }
}
