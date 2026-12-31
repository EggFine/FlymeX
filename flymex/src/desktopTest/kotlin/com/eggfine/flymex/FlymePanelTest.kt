package com.eggfine.flymex

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class FlymePanelTest {
    private fun ComposeUiTest.choice(again: Boolean): List<Int> {
        val picked = mutableListOf<Int>()
        var index by mutableIntStateOf(1)
        setContent {
            FlymeTheme(isDark = false) {
                FlymeGroup { FlymeChoice("Speed", listOf("Slow", "Normal", "Fast"), index, again = again) { index = it; picked += it } }
            }
        }
        return picked
    }

    @Test
    fun choiceShowsAndChangesItsValue() = runComposeUiTest {
        val picked = choice(again = false)
        onNodeWithText("Normal").performClick()
        onNodeWithText("Fast").performClick()
        // The panel is gone, and the row has the new value
        onNodeWithText("Slow").assertDoesNotExist()
        onNodeWithText("Fast").performClick()
        onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected) and
            hasText("Fast")).assertIsSelected().performClick()
        assertEquals(listOf(2), picked)
    }

    @Test
    fun choiceCountsTheSameOneAgainWhenAsked() = runComposeUiTest {
        val picked = choice(again = true)
        onNodeWithText("Speed").performClick()
        onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected) and
            hasText("Normal")).performClick()
        assertEquals(listOf(1), picked)
    }

    @Test
    fun cancelAndTheScrimCloseASheet() = runComposeUiTest {
        var open by mutableStateOf(true)
        var closed = 0
        val acted = mutableListOf<String>()
        setContent {
            FlymeTheme(isDark = false) {
                FlymeActionSheet(open, "Wallpaper", listOf(FlymeMenuItem("Share") { acted += "Share" })) { open = false; closed++ }
            }
        }
        onNodeWithText("Cancel").performClick()
        onNodeWithText("Wallpaper").assertDoesNotExist()
        open = true
        onNodeWithText("Wallpaper").performClick()
        onNodeWithText("Wallpaper").assertExists()
        onAllNodes(isRoot())[1].performTouchInput { click(Offset(centerX, 5f)) }
        onNodeWithText("Wallpaper").assertDoesNotExist()
        open = true
        onNodeWithText("Share").performClick()
        onNodeWithText("Wallpaper").assertDoesNotExist()
        assertEquals(3, closed)
        assertEquals(listOf("Share"), acted)
    }

    @Test
    fun orderFollowsAHandleAndTheActionsOfAScreenReader() = runComposeUiTest {
        var result = emptyList<String>()
        setContent {
            FlymeTheme(isDark = false) { FlymeOrderSheet(true, "Order", listOf("a", "b", "c"), {}, { "Item $it" }) { result = it } }
        }
        onNodeWithText("Item a").performTouchInput {
            // The handle ends 9 dp from the edge and is 48 dp wide
            down(Offset(width - 33 * density, centerY))
            repeat(40) { moveBy(Offset(0f, 2 * density)) }
            up()
        }
        onNodeWithText("OK").performClick()
        assertEquals(listOf("b", "a", "c"), result)
        val up = onNodeWithText("Item c").fetchSemanticsNode().config[SemanticsActions.CustomActions].first { it.label == "Move up" }
        runOnIdle { up.action() }
        onNodeWithText("OK").performClick()
        assertEquals(listOf("b", "c", "a"), result)
    }

    @Test
    fun seekBarFollowsTheFingerAndTellsWhenItLeaves() = runComposeUiTest {
        var value by mutableFloatStateOf(100f)
        var finished = 0
        setContent {
            FlymeTheme(isDark = false) { FlymeSeekBar("Size", value, 50f..150f, "${value.toInt()}%", onValueChange = { value = it }, onFinish = { finished++ }) }
        }
        val bar = onNodeWithContentDescription("Size")
        bar.performTouchInput { click(Offset(1f, centerY)) }
        assertEquals(50f, value)
        assertEquals(1, finished)
        bar.performTouchInput { down(center); moveBy(Offset(width.toFloat(), 0f)); up() }
        assertEquals(150f, value)
        assertEquals(2, finished)
        bar.performSemanticsAction(SemanticsActions.SetProgress) { it(75f) }
        assertEquals(75f, value)
        // Without onLabelClick the value is only read
        onNodeWithText("75%").assertHasNoClickAction()
    }

    @Test
    fun menuActsAndCloses() = runComposeUiTest {
        var acted = 0
        setContent { FlymeTheme(isDark = false) { FlymeScaffold("Page", {}, actions = listOf(FlymeMenuItem("Share") { acted++ })) {} } }
        onNodeWithText("Share").assertDoesNotExist()
        onNode(hasContentDescription("More options")).performClick()
        onNodeWithText("Share").performClick()
        onNodeWithText("Share").assertDoesNotExist()
        assertEquals(1, acted)
    }

    /** The edge of the menu belongs to it, the room of its shadow does not. */
    @Test
    fun onlyATouchBesideTheMenuClosesIt() = runComposeUiTest {
        var open by mutableStateOf(true)
        setContent { FlymeTheme(isDark = false) { FlymeMenu(open, "Menu", listOf(FlymeMenuItem("Share") {})) { open = false } } }
        val menu = onNode(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "Menu"))
        menu.performTouchInput { click(Offset(centerX, 3.dp.toPx())) }
        assertTrue(open)
        menu.performTouchInput { click(Offset(centerX, height + 20.dp.toPx())) }
        assertFalse(open)
    }

    @Test
    fun messageShowsOnThePageAndGoes() = runComposeUiTest {
        setContent {
            FlymeTheme(isDark = false) {
                FlymeScaffold("Page", {}) { val toast = rememberFlymeToast(); FlymeAction("Save") { toast("Saved", true) } }
            }
        }
        mainClock.autoAdvance = false
        onNodeWithText("Save").performClick()
        mainClock.advanceTimeBy(1000)
        onNodeWithText("Saved").assertExists()
        mainClock.advanceTimeBy(4000)
        onNodeWithText("Saved").assertDoesNotExist()
    }
}
