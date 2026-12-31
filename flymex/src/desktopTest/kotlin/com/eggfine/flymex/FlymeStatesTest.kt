@file:OptIn(ExperimentalTestApi::class, ExperimentalFoundationApi::class)

package com.eggfine.flymex

import androidx.compose.foundation.ComposeFoundationFlags
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.indication
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.text.contextmenu.data.TextContextMenuComponent
import androidx.compose.foundation.text.contextmenu.data.TextContextMenuSession
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.rightClick
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.runBlocking
import java.awt.Toolkit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** What a component shows while it is selected, pressed, pulled or not available. */
class FlymeStatesTest {
    @AfterTest
    fun restore() { ComposeFoundationFlags.isNewContextMenuEnabled = false }

    /** The entries of the desktop are closed to Kotlin, those of Android are not. */
    private fun read(item: TextContextMenuComponent, session: TextContextMenuSession): FlymeTextAction? {
        val type = item.javaClass
        if (type.methods.none { it.name == "getLabel" }) return null
        @Suppress("UNCHECKED_CAST")
        val click = type.getMethod("getOnClick").invoke(item) as (TextContextMenuSession) -> Unit
        return FlymeTextAction(type.getMethod("getLabel").invoke(item) as String) { click(session) }
    }

    private var text by mutableStateOf(TextFieldValue("My phone", TextRange(8)))

    /** A field inside a panel, which is a window of its own. */
    private fun SkikoComposeUiTest.field() {
        setContent {
            FlymeTheme(isDark = false) {
                FlymeTextMenus(::read) {
                    Box(Modifier.fillMaxSize()) { FlymeSheet(true, "Name", {}) { FlymePanelInput(text, { text = it }) } }
                }
            }
        }
        waitForIdle()
    }

    @Test
    fun theBarForSelectedTextOpensAboveItInsideAPanel() {
        ComposeFoundationFlags.isNewContextMenuEnabled = true
        runSkikoComposeUiTest {
            field()
            onNode(hasSetTextAction()).performTouchInput { longClick(Offset(52f, height / 2f)) }
            waitForIdle()
            assertEquals("phone", text.text.substring(text.selection.min, text.selection.max))
            val bar = onNodeWithText("Copy").fetchSemanticsNode().boundsInWindow
            val field = onNode(hasSetTextAction()).fetchSemanticsNode().boundsInWindow
            assertTrue(bar.bottom < field.center.y && bar.bottom > field.top - 100, "$bar at $field")
            onNodeWithText("Cut").performTouchInput { click() }
            waitForIdle()
            assertEquals("My ", text.text)
            assertEquals(0, onAllNodes(androidx.compose.ui.test.hasText("Copy")).fetchSemanticsNodes().size)
        }
    }

    @Test
    fun whatDoesNotFitIntoTheBarWaitsBehindTheDots() {
        ComposeFoundationFlags.isNewContextMenuEnabled = true
        runSkikoComposeUiTest(Size(210f, 700f)) {
            field()
            onNode(hasSetTextAction()).performTouchInput { longClick(Offset(52f, height / 2f)) }
            waitForIdle()
            onNodeWithText("Cut").assertExists()
            onNodeWithText("Select all").assertIsNotDisplayed()
            onNodeWithContentDescription(FlymeTexts().more).performTouchInput { click() }
            waitForIdle()
            onNodeWithText("Cut").assertDoesNotExist()
            onNodeWithContentDescription(FlymeTexts().back).performTouchInput { click() }
            waitForIdle()
            onNodeWithText("Cut").assertExists()
            onNodeWithContentDescription(FlymeTexts().more).performTouchInput { click() }
            waitForIdle()
            System.getenv("SHOTS")?.let { java.io.File(it, "bar-more.png").writeBytes(org.jetbrains.skia.Image.makeFromBitmap(captureToImage().asSkiaBitmap()).encodeToData()!!.bytes) }
            onNodeWithText("Select all").performTouchInput { click() }
            waitForIdle()
            assertEquals(TextRange(0, 8), text.selection)
        }
    }

    @Test
    fun theRightButtonOpensAListInTheLookOfFlyme() = runSkikoComposeUiTest {
        text = TextFieldValue("My phone", TextRange(3, 8))
        setContent {
            FlymeTheme(isDark = false) {
                Box(Modifier.fillMaxSize()) { FlymeSheet(true, "Name", {}) { FlymePanelInput(text, { text = it }) } }
            }
        }
        waitForIdle()
        onNode(hasSetTextAction()).performMouseInput { rightClick(Offset(52f, height / 2f)) }
        waitForIdle()
        // A row of the firmware is 44 dp high and at least 168 dp wide, one of Compose 32 and 112
        val row = onNodeWithText("Cut").fetchSemanticsNode().boundsInWindow
        assertTrue(row.height >= 44f && row.width >= 168f, "$row")
        onNodeWithText("Cut").performTouchInput { click() }
        waitForIdle()
        assertEquals("My ", text.text)
    }

    @Test
    fun aListComesBackAfterAPull() = runSkikoComposeUiTest {
        lateinit var pull: OverscrollEffect
        setContent {
            FlymeTheme(isDark = false) {
                pull = rememberOverscrollEffect()!!
                LazyColumn(Modifier.size(200.dp, 300.dp).testTag("list"), overscrollEffect = pull) {
                    items(30) { Box(Modifier.size(200.dp, 50.dp)) { FlymeText("Row $it", Color.Black, androidx.compose.ui.unit.TextUnit(14f, androidx.compose.ui.unit.TextUnitType.Sp), androidx.compose.ui.unit.TextUnit(20f, androidx.compose.ui.unit.TextUnitType.Sp)) } }
                }
            }
        }
        val list = onNodeWithTag("list")
        val rest = onNodeWithText("Row 0").fetchSemanticsNode().boundsInRoot.top
        list.performTouchInput { down(Offset(100f, 20f)); repeat(10) { moveBy(Offset(0f, 20f)) } }
        waitForIdle()
        val far = (pull as FlymeOverscroll).shift.y
        // 200 px less the slop on 300 px of list: ever less than the finger went
        assertTrue(far in 80f..120f, "$far")
        list.performTouchInput { up() }
        waitForIdle()
        assertEquals(0f, (pull as FlymeOverscroll).shift.y)
        assertEquals(rest, onNodeWithText("Row 0").fetchSemanticsNode().boundsInRoot.top)
        // A fling still carries the list on, and what goes past the end comes back as well
        list.performTouchInput { down(Offset(100f, 250f)); repeat(5) { moveBy(Offset(0f, -40f), 8) }; up() }
        waitForIdle()
        assertEquals(0, onAllNodes(androidx.compose.ui.test.hasText("Row 0")).fetchSemanticsNodes().size)
        // The wheel of a mouse does not pull, as nothing would let go
        repeat(3) { list.performMouseInput { scroll(-400f) } }
        waitForIdle()
        assertEquals(0f, (pull as FlymeOverscroll).shift.y)
    }

    @Test
    fun aPickerWindowStillFollowsAPull() = runSkikoComposeUiTest {
        var closed = 0
        setContent {
            FlymeTheme(isDark = false) {
                FlymePickerWindow(true, { closed++ }) {
                    LazyColumn(Modifier.fillMaxSize().testTag("list")) { items(60) { Box(Modifier.size(200.dp, 50.dp)) } }
                }
            }
        }
        waitForIdle()
        onNodeWithTag("list").performTouchInput { down(Offset(100f, 20f)); repeat(10) { moveBy(Offset(0f, 20f)) }; up() }
        waitForIdle()
        assertEquals(1, closed)
    }

    @Test
    fun rowsThatAreNotAvailableDoNotReact() = runSkikoComposeUiTest {
        var changes by mutableIntStateOf(0)
        setContent {
            FlymeTheme(isDark = false) {
                Column {
                    FlymeToggle("Switch", checked = true, enabled = false) { changes++ }
                    FlymeAction("Action", enabled = false) { changes++ }
                    FlymeChoice("Choice", listOf("One", "Two"), 0, enabled = false) { changes++ }
                }
            }
        }
        for (title in listOf("Switch", "Action", "Choice")) {
            onNodeWithText(title).assertIsNotEnabled().performTouchInput { click() }
            waitForIdle()
        }
        // The switch at the end of its row can also be dragged
        onNodeWithText("Switch").performTouchInput { down(Offset(width - 20f, height / 2f)); repeat(5) { moveBy(Offset(-20f, 0f)) }; up() }
        waitForIdle()
        assertEquals(0, changes)
        assertEquals(0, onAllNodes(androidx.compose.ui.test.hasText("Two")).fetchSemanticsNodes().size)
    }

    @Test
    fun onlyAPressOrTheArrowKeysMarkARow() = runSkikoComposeUiTest {
        val source = MutableInteractionSource()
        setContent { Box(Modifier.testTag("row").size(40.dp).background(Color.White).indication(source, FlymePress(Color.Black))) }
        fun shown(): Color { waitForIdle(); return onNodeWithTag("row").captureToImage().toPixelMap()[20, 20] }
        fun send(what: androidx.compose.foundation.interaction.Interaction): Color { runOnIdle { runBlocking { source.emit(what) } }; return shown() }
        val mouse = HoverInteraction.Enter()
        assertEquals(Color.White, send(mouse), "hover")
        val press = PressInteraction.Press(Offset.Zero)
        assertEquals(Color.Black, send(press), "press")
        val click = FocusInteraction.Focus()
        send(click)
        assertEquals(Color.White, send(PressInteraction.Release(press)), "after a click")
        send(FocusInteraction.Unfocus(click))
        assertEquals(Color.White, send(HoverInteraction.Exit(mouse)), "mouse gone")
        // A touch on a desktop: the focus follows once the finger has left
        val late = FocusInteraction.Focus()
        assertEquals(Color.White, send(late), "after a touch")
        send(FocusInteraction.Unfocus(late))
        Thread.sleep(320)
        val keys = FocusInteraction.Focus()
        assertEquals(Color.Black, send(keys), "arrow keys")
        assertEquals(Color.White, send(FocusInteraction.Unfocus(keys)), "arrow keys gone")
    }

    @Test
    fun aHeldLabelLeavesTheCardBelowItAlone() = runSkikoComposeUiTest {
        setContent {
            FlymeTheme(false) {
                Box(Modifier.size(300.dp, 120.dp).testTag("card").background(Color.White)) {
                    FlymeSeekBar("Size", .5f, 0f..1f, "50", onValueChange = {}, onReset = {})
                }
            }
        }
        val label = onNodeWithText(FlymeTexts().reset)
        val at = label.fetchSemanticsNode().boundsInRoot
        label.performTouchInput { down(center) }
        mainClock.advanceTimeBy(1000)
        assertEquals(Color.White, onNodeWithTag("card").captureToImage().toPixelMap()[at.center.x.toInt(), at.top.toInt() + 3])
    }
}
