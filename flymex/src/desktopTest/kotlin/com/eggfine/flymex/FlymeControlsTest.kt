package com.eggfine.flymex

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class FlymeControlsTest {
    private val changes = mutableListOf<Boolean>()

    private fun ComposeUiTest.toggle(direction: LayoutDirection = LayoutDirection.Ltr) {
        var on by mutableStateOf(false)
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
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
}
