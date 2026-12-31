package com.eggfine.flymex

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class FlymeControlsTest {
    private val changes = mutableListOf<Boolean>()

    private fun ComposeUiTest.toggle(direction: LayoutDirection = LayoutDirection.Ltr, haptics: HapticFeedback? = null) {
        var on by mutableStateOf(false)
        setContent {
            CompositionLocalProvider(
                LocalLayoutDirection provides direction,
                LocalHapticFeedback provides (haptics ?: LocalHapticFeedback.current)
            ) {
                FlymeTheme(isDark = false) { FlymeGroup { FlymeToggle("Switch", checked = on) { on = it; changes += it } } }
            }
        }
    }

    /** Drags the switch, which stands 16 dp from the end of its row, slowly enough not to count as a fling. */
    private fun ComposeUiTest.dragSwitch(rtl: Boolean = false, by: Float) = onNode(isToggleable()).performTouchInput {
        val inset = 36.dp.toPx()
        down(Offset(if (rtl) inset else width - inset, centerY))
        repeat(20) { moveBy(Offset(by.dp.toPx() / 20, 0f), 50) }
        advanceEventTime(500)
        up()
    }

    @Test
    fun wholeRowSwitches() = runComposeUiTest {
        toggle()
        onNodeWithText("Switch").performClick()
        onNode(isToggleable()).assertIsOn().assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
        assertEquals(listOf(true), changes)
    }

    @Test
    fun switchFollowsADrag() = runComposeUiTest {
        toggle()
        dragSwitch(by = 60f)
        assertEquals(listOf(true), changes)
    }

    @Test
    fun dragRunsTheOtherWayFromRightToLeft() = runComposeUiTest {
        toggle(LayoutDirection.Rtl)
        dragSwitch(rtl = true, by = 60f)
        assertEquals(emptyList(), changes)
        dragSwitch(rtl = true, by = -60f)
        assertEquals(listOf(true), changes)
    }

    @Test
    fun flingSwitchesBeforeTheMiddle() = runComposeUiTest {
        toggle()
        onNode(isToggleable()).performTouchInput {
            down(Offset(width - 36.dp.toPx(), centerY))
            // The first part only gets over the touch slop
            repeat(6) { moveBy(Offset(4.dp.toPx(), 0f), 8) }
            up()
        }
        assertEquals(listOf(true), changes)
    }

    @Test
    fun aRefusedDragGoesBack() = runComposeUiTest {
        val asked = mutableListOf<Boolean>()
        setContent { FlymeTheme(isDark = false) { FlymeGroup { FlymeToggle("Switch", checked = false) { asked += it } } } }
        dragSwitch(by = 60f)
        mainClock.advanceTimeBy(2000)
        assertEquals(listOf(true), asked)
        val row = onNode(isToggleable()).captureToImage().toPixelMap()
        // The middle of the thumb, 11 dp from the start of the 40 dp wide track
        fun at(end: Int) = row[row.width - (end * density.density).toInt(), row.height / 2]
        assertEquals(Color.White, at(16 + 40 - 11))
        assertNotEquals(Color.White, at(16 + 11))
    }

    @Test
    fun aChangeIsFelt() = runComposeUiTest {
        val felt = mutableListOf<HapticFeedbackType>()
        val haptics = object : HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) { felt += hapticFeedbackType }
        }
        toggle(haptics = haptics)
        onNodeWithText("Switch").performClick().performClick()
        assertEquals(listOf(HapticFeedbackType.ToggleOn, HapticFeedbackType.ToggleOff), felt)
    }

    /** Looks at the card just above its first row, where the tone reaches to the edge. */
    private fun ComposeUiTest.cardIsToned(): Boolean {
        val card = onNodeWithTag("card").captureToImage().toPixelMap()
        return card[card.width / 2, 2] != Color.White
    }

    private fun ComposeUiTest.row() = setContent {
        FlymeTheme(isDark = false) {
            FlymeGroup(Modifier.testTag("card")) { FlymeAction("Row") {}; FlymeAction("Other") {} }
        }
    }

    @Test
    fun pressTonesTheRowAndPassesAfterAClick() = runComposeUiTest {
        row()
        assertFalse(cardIsToned())
        onNodeWithText("Row").performMouseInput { moveTo(center); press() }
        assertTrue(cardIsToned())
        onNodeWithText("Row").performMouseInput { release(); moveTo(Offset(center.x, 1000f)) }
        assertFalse(cardIsToned())
    }

    @Test
    fun keyboardFocusTonesTheRow() = runComposeUiTest {
        row()
        onRoot().performKeyInput { pressKey(Key.Tab) }
        assertTrue(cardIsToned())
    }

    @Test
    fun pageBelowGetsNoTouches() = runComposeUiTest {
        var below = 0
        setContent {
            FlymeTheme(isDark = false) {
                Box(Modifier.fillMaxSize().clickable { below++ })
                FlymeScaffold("Page", {}, Modifier.testTag("page")) {}
            }
        }
        onNodeWithTag("page").performTouchInput { click(center) }
        onNodeWithText("Page").performClick()
        assertEquals(0, below)
    }

    @Test
    fun rowWithoutActionCannotBeClicked() = runComposeUiTest {
        setContent { FlymeTheme(isDark = false) { FlymeGroup { FlymeAction("Version", "0.1.0") } } }
        onNodeWithText("Version").assertHasNoClickAction()
    }

    @Test
    fun backSpeaksTheLanguageOfTheApp() = runComposeUiTest {
        var left = 0
        setContent { FlymeTheme(isDark = false, texts = FlymeTexts(back = "返回")) { FlymeScaffold("Page", { left++ }) {} } }
        onNodeWithContentDescription("返回").performClick()
        assertEquals(1, left)
    }

    @Test
    fun pageRunsOnBehindTheBottomBar() = runComposeUiTest {
        var tall by mutableStateOf(false)
        var foot = 0.dp
        setContent {
            FlymeTheme(isDark = false) {
                Box(Modifier.size(400.dp, 600.dp).testTag("window")) {
                    FlymeScaffold("Page", {}, bottomBar = { Box(Modifier.fillMaxWidth().height(if (tall) 90.dp else 50.dp)) }) { padding ->
                        foot = padding.calculateBottomPadding()
                        Box(Modifier.fillMaxSize().testTag("content"))
                    }
                }
            }
        }
        val window = onNodeWithTag("window").getUnclippedBoundsInRoot()
        assertEquals(window.bottom, onNodeWithTag("content").getUnclippedBoundsInRoot().bottom)
        assertEquals(50.dp, foot)
        tall = true
        waitForIdle()
        assertEquals(90.dp, foot)
    }

    @Test
    fun messageShowsAboveATallBottomBar() = runComposeUiTest {
        mainClock.autoAdvance = false
        setContent {
            FlymeTheme(isDark = false) {
                Box(Modifier.size(400.dp, 600.dp)) {
                    FlymeScaffold("Page", {}, bottomBar = { Box(Modifier.fillMaxWidth().height(120.dp).testTag("bar")) }) {
                        val toast = rememberFlymeToast()
                        FlymeCommand("Show") { toast("Message", false) }
                    }
                }
            }
        }
        onNodeWithText("Show").performClick()
        mainClock.advanceTimeBy(1000)
        assertTrue(onNodeWithText("Message").getUnclippedBoundsInRoot().bottom < onNodeWithTag("bar").getUnclippedBoundsInRoot().top)
    }
}
