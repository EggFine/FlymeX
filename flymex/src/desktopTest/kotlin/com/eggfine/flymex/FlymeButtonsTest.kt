package com.eggfine.flymex

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performKeyPress
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class FlymeButtonsTest {
    private val felt = mutableListOf<HapticFeedbackType>()

    private fun ComposeUiTest.show(direction: LayoutDirection = LayoutDirection.Ltr, content: @Composable () -> Unit) = setContent {
        val haptics = object : HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) { felt += hapticFeedbackType }
        }
        CompositionLocalProvider(LocalLayoutDirection provides direction, LocalHapticFeedback provides haptics) {
            FlymeTheme(isDark = false) { content() }
        }
    }

    private fun role(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)

    @Test
    fun buttonsActUnlessTheyAreDisabled() = runComposeUiTest {
        val taps = mutableListOf<String>()
        show {
            Column {
                for (look in FlymeButtonLook.entries) FlymeButton(look.name, look) { taps += look.name }
                FlymeButton("Off", enabled = false) { taps += "Off" }
            }
        }
        for (look in FlymeButtonLook.entries) onNodeWithText(look.name).assert(role(Role.Button)).performClick()
        onNodeWithText("Off").assertIsNotEnabled().performTouchInput { click() }
        assertEquals(FlymeButtonLook.entries.map { it.name }, taps)
    }

    @Test
    fun buttonsHaveTheSizesOfFlyme() = runComposeUiTest {
        show { Column { FlymeButton("A") {}; FlymeButton("B", small = true) {}; FlymeFootButton("C", modifier = Modifier.width(200.dp)) {} } }
        val large = onNodeWithText("A").getUnclippedBoundsInRoot()
        val small = onNodeWithText("B").getUnclippedBoundsInRoot()
        val foot = onNodeWithText("C").getUnclippedBoundsInRoot()
        assertEquals(listOf(56.dp to 48.dp, 56.dp to 26.dp, 200.dp to 48.dp), listOf(large, small, foot).map { it.right - it.left to it.bottom - it.top })
    }

    @Test
    fun radioRowsSayWhichOneIsChosen() = runComposeUiTest {
        var chosen by mutableIntStateOf(0)
        show {
            Column {
                for (i in 0..1) FlymeRadioRow("Row $i", chosen == i) { chosen = i }
                FlymeRadioRow("Off", false, enabled = false) { chosen = 2 }
            }
        }
        onNodeWithText("Row 0").assertIsSelected().assert(role(Role.RadioButton))
        onNodeWithText("Row 1").assertIsNotSelected().performClick().assertIsSelected()
        onNodeWithText("Row 0").assertIsNotSelected()
        onNodeWithText("Off").assertIsNotEnabled().performTouchInput { click() }
        assertEquals(1, chosen)
    }

    @Test
    fun theTickOfTheRadioComesAndGoes() = runComposeUiTest {
        var on by mutableStateOf(false)
        show { FlymeRadio(on, modifier = Modifier.testTag("mark")) }
        fun inked() = onNodeWithTag("mark").captureToImage().toPixelMap().let { map ->
            (0 until map.width).sumOf { x -> (0 until map.height).count { y -> map[x, y] == FlymeColors.Light.accent } }
        }
        assertEquals(0, inked())
        mainClock.autoAdvance = false
        on = true
        mainClock.advanceTimeBy(48)
        val part = inked()
        mainClock.advanceTimeBy(300)
        val whole = inked()
        assertTrue(part in 1 until whole, "$part of $whole")
        on = false
        mainClock.advanceTimeBy(300)
        assertEquals(0, inked())
    }

    private var step by mutableIntStateOf(2)
    private val steps = mutableListOf<Int>()
    private fun ComposeUiTest.stepBar(direction: LayoutDirection = LayoutDirection.Ltr, enabled: Boolean = true) =
        show(direction) { FlymeStepBar("Size", step, 5, listOf("a", "b", "c", "d", "e"), enabled, modifier = Modifier.width(332.dp)) { step = it; steps += it } }

    @Test
    fun stepBarRestsOnlyAtItsStops() = runComposeUiTest {
        stepBar()
        // The bar is 300 dp wide, its stops are 69.5 dp apart
        onNodeWithContentDescription("Size").performTouchInput { click(Offset(90.dp.toPx(), centerY)) }
        assertEquals(1, step)
        onNodeWithContentDescription("Size").performTouchInput {
            down(Offset(80.dp.toPx(), centerY))
            repeat(20) { moveBy(Offset(11.dp.toPx(), 0f), 16) }
            up()
        }
        assertEquals(listOf(1, 2, 3, 4), steps)
        assertEquals(List(4) { HapticFeedbackType.SegmentTick }, felt)
    }

    @Test
    fun stepBarRunsTheOtherWayFromRightToLeft() = runComposeUiTest {
        stepBar(LayoutDirection.Rtl)
        onNodeWithContentDescription("Size").performTouchInput { click(Offset(15.dp.toPx(), centerY)) }
        assertEquals(4, step)
        onNodeWithContentDescription("Size").performTouchInput {
            down(Offset(20.dp.toPx(), centerY))
            repeat(10) { moveBy(Offset(14.dp.toPx(), 0f), 16) }
            up()
        }
        assertEquals(2, step)
    }

    @Test
    fun stepBarSpeaks() = runComposeUiTest {
        stepBar()
        val bar = onNodeWithContentDescription("Size")
        bar.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "c"))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, ProgressBarRangeInfo(2f, 0f..4f, 3)))
        bar.performSemanticsAction(SemanticsActions.SetProgress) { it(3.2f) }
        assertEquals(3, step)
    }

    @Test
    fun disabledStepBarStays() = runComposeUiTest {
        stepBar(enabled = false)
        onNodeWithContentDescription("Size").assertIsNotEnabled().assert(SemanticsMatcher.keyNotDefined(SemanticsActions.SetProgress))
            .performTouchInput { click(Offset(15.dp.toPx(), centerY)) }
        assertEquals(emptyList(), steps)
    }

    @Test
    fun stepBarWithOneStopOrNoneStays() {
        for (stops in 0..1) runComposeUiTest {
            show { FlymeStepBar("Size", 0, stops) { steps += it } }
            onNodeWithContentDescription("Size").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "1 / 1")).performTouchInput { click() }
            assertEquals(emptyList(), steps)
        }
    }

    @Test
    fun whatWasRefusedCanBeTriedAgain() = runComposeUiTest {
        val stars = mutableListOf<Int>()
        show {
            Column {
                FlymeStepBar("Size", 2, 5, modifier = Modifier.width(332.dp)) { steps += it }
                FlymeRating(1f) { stars += it }
            }
        }
        repeat(2) {
            onNodeWithContentDescription("Size").performTouchInput { click(Offset(15.dp.toPx(), centerY)) }
            onNodeWithContentDescription("Rating").performTouchInput { click(Offset(70.dp.toPx(), centerY)) }
        }
        assertEquals(listOf(0, 0), steps)
        assertEquals(listOf(3, 3), stars)
    }

    @Test
    fun starsAreReadWithOneDecimalAtMost() = runComposeUiTest {
        var rating by mutableFloatStateOf(4.3f)
        show { FlymeRating(rating) }
        for ((value, words) in listOf(4.26f to "4.3", 4.96f to "5", 9f to "5", Float.NaN to "0")) {
            rating = value
            onNodeWithContentDescription("Rating").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "$words of 5 stars"))
        }
    }

    @Test
    fun starsAreGivenByTouchAndBySliding() = runComposeUiTest {
        var stars by mutableFloatStateOf(0f)
        var direction by mutableStateOf(LayoutDirection.Ltr)
        show { CompositionLocalProvider(LocalLayoutDirection provides direction) { FlymeRating(stars) { stars = it.toFloat() } } }
        val bar = onNodeWithContentDescription("Rating")
        bar.performTouchInput { click(Offset(70.dp.toPx(), centerY)) }
        assertEquals(3f, stars)
        bar.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "3 of 5 stars"))
        bar.performTouchInput {
            down(Offset(70.dp.toPx(), centerY))
            repeat(10) { moveBy(Offset(-10.dp.toPx(), 0f), 16) }
            up()
        }
        assertEquals(0f, stars)
        bar.performSemanticsAction(SemanticsActions.SetProgress) { it(4f) }
        assertEquals(4f, stars)
        direction = LayoutDirection.Rtl
        bar.performTouchInput { click(Offset(10.dp.toPx(), centerY)) }
        assertEquals(5f, stars)
    }

    @Test
    fun newStarsPopUp() = runComposeUiTest {
        var stars by mutableFloatStateOf(1f)
        show { FlymeRating(stars) { stars = it.toFloat() } }
        val bar = onNodeWithContentDescription("Rating")
        fun coloured() = bar.captureToImage().toPixelMap().let { map ->
            (0 until map.width).sumOf { x -> (0 until map.height).count { y -> map[x, y].let { it.alpha == 1f && it.red - it.blue > .5f } } }
        }
        val one = coloured()
        mainClock.autoAdvance = false
        bar.performTouchInput { click(Offset(130.dp.toPx(), centerY)) }
        mainClock.advanceTimeBy(48)
        val part = coloured()
        mainClock.advanceTimeBy(1000)
        val five = coloured()
        assertTrue(part in one until five && five > 4 * one, "$one, $part, $five")
    }

    @Test
    fun shownOrDisabledStarsStay() = runComposeUiTest {
        var changes = 0
        show { Column { FlymeRating(3f, modifier = Modifier.testTag("off"), enabled = false) { changes++ }; FlymeRating(3f, modifier = Modifier.testTag("shown")) } }
        onNodeWithTag("off").assertIsNotEnabled().performTouchInput { click() }.assert(SemanticsMatcher.keyNotDefined(SemanticsActions.SetProgress))
        onNodeWithTag("shown").performTouchInput { click() }.assert(SemanticsMatcher.keyNotDefined(SemanticsActions.SetProgress))
        assertEquals(0, changes)
    }

    private var days by mutableStateOf(setOf(0, 1))
    private fun ComposeUiTest.week(direction: LayoutDirection = LayoutDirection.Ltr, first: Int = 0, enabled: Boolean = true) =
        show(direction) { FlymeWeekdays(days, first, enabled, Modifier.width(350.dp).testTag("week")) { days = it } }

    /** Slides over the days, 50 dp each, from one place to the other. */
    private fun ComposeUiTest.slide(from: Int, to: Int) = onNodeWithTag("week").performTouchInput {
        down(Offset((from * 50 + 25).dp.toPx(), centerY))
        repeat(20) { moveBy(Offset(((to - from) * 50 / 20f).dp.toPx(), 0f), 16) }
        up()
    }

    @Test
    fun daysAreSwitchedOneByOne() = runComposeUiTest {
        week(first = 6)
        assertTrue(onNodeWithContentDescription("Sunday").getUnclippedBoundsInRoot().left < onNodeWithContentDescription("Monday").getUnclippedBoundsInRoot().left)
        onNodeWithContentDescription("Monday").assertIsOn().assert(role(Role.Checkbox)).performClick().assertIsOff()
        onNodeWithContentDescription("Sunday").performClick().assertIsOn()
        assertEquals(setOf(1, 6), days)
    }

    @Test
    fun aFingerSwitchesTheDaysItPasses() = runComposeUiTest {
        week()
        slide(1, 4)
        assertEquals(setOf(0, 2, 3, 4), days)
    }

    @Test
    fun aFastFingerLeavesNoDayOut() = runComposeUiTest {
        week()
        onNodeWithTag("week").performTouchInput {
            down(Offset(75.dp.toPx(), centerY))
            moveBy(Offset(100.dp.toPx(), 0f), 16)
            moveBy(Offset(150.dp.toPx(), 0f), 16)
            up()
        }
        assertEquals(setOf(0, 2, 3, 4, 5, 6), days)
    }

    @Test
    fun daysRunTheOtherWayFromRightToLeft() = runComposeUiTest {
        week(LayoutDirection.Rtl)
        slide(0, 1)
        assertEquals(setOf(0, 1, 5, 6), days)
    }

    @Test
    fun disabledDaysStay() = runComposeUiTest {
        week(enabled = false)
        onNodeWithContentDescription("Monday").assertIsNotEnabled().performTouchInput { click() }
        slide(1, 4)
        assertEquals(setOf(0, 1), days)
    }

    @Test
    fun chipsTakeOneOrSeveral() = runComposeUiTest {
        var one by mutableIntStateOf(-1)
        var some by mutableStateOf(setOf(0))
        show {
            Column {
                FlymeChips(listOf("A", "B"), one) { one = it }
                FlymeChips(listOf("C", "D"), some) { some = it }
                FlymeChips(listOf("E", "F"), 0, enabled = false) { one = 9 }
            }
        }
        onNodeWithText("B").assertIsNotSelected().assert(role(Role.RadioButton)).performClick().assertIsSelected()
        onNodeWithText("D").assertIsOff().assert(role(Role.Checkbox)).performClick().assertIsOn()
        onNodeWithText("C").performClick().assertIsOff()
        onNodeWithText("F").assertIsNotEnabled().performTouchInput { click() }
        assertEquals(1, one)
        assertEquals(setOf(1), some)
    }

    @Test
    fun chipsWrap() = runComposeUiTest {
        show { FlymeChips(List(6) { "Long name $it" }, 0, modifier = Modifier.width(300.dp)) {} }
        val first = onNodeWithText("Long name 0").getUnclippedBoundsInRoot()
        val last = onNodeWithText("Long name 5").getUnclippedBoundsInRoot()
        assertTrue(last.top > first.bottom && last.right <= 300.dp)
    }

    private var code by mutableStateOf("")
    private val full = mutableListOf<String>()

    @Test
    fun padWritesACode() = runComposeUiTest {
        show { FlymeCodeInput("Code", code, 3, onFull = { full += it }) { code = it } }
        for (key in listOf("1", "0")) onNode(hasTextOnly(key)).performClick()
        assertEquals("10", code)
        onNodeWithContentDescription("Delete").performClick()
        assertEquals("1", code)
        for (key in listOf("2", "3", "4")) onNode(hasTextOnly(key)).performClick()
        assertEquals("123", code)
        assertEquals(listOf("123"), full)
        onNodeWithContentDescription("Delete").performTouchInput { longClick() }
        assertEquals("", code)
        assertEquals(HapticFeedbackType.VirtualKey, felt.first())
    }

    @Test
    fun keysCountBeforeTheNextFrame() = runComposeUiTest {
        show { FlymeCodeInput("Code", code, 3, onFull = { full += it }) { code = it } }
        val keys = listOf("1", "2", "3").map { onNode(hasTextOnly(it)).fetchSemanticsNode().config[SemanticsActions.OnClick].action!! }
        runOnUiThread { keys.forEach { it() } }
        assertEquals("123", code)
        assertEquals(listOf("123"), full)
    }

    @Test
    fun aCodeThatIsTakenAwayAtOnceCanComeAgain() = runComposeUiTest {
        show { FlymeCodeInput("Code", code, 1, onFull = { full += it; code = "" }) { code = it } }
        repeat(2) { onNode(hasTextOnly("7")).performClick() }
        assertEquals(listOf("7", "7"), full)
    }

    /** A key of the pad, not the field that may hold the same digit. */
    private fun hasTextOnly(key: String) = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button) and
        SemanticsMatcher("shows $key") { node -> node.config.getOrElse(SemanticsProperties.Text) { emptyList() }.any { it.text == key } }

    @Test
    fun keyboardWritesOnlyDigits() = runComposeUiTest {
        show { FlymeCodeInput("Code", code, 4, pad = false, onFull = { full += it }) { code = it } }
        onNode(hasSetTextAction()).assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Password)).performTextInput("1a2 345")
        assertEquals("1234", code)
        assertEquals(listOf("1234"), full)
    }

    @OptIn(InternalComposeUiApi::class)
    @Test
    fun aKeyboardWithKeysWritesBesideThePad() = runComposeUiTest {
        show { FlymeCodeInput("Code", code, 4) { code = it } }
        val field = onNode(hasSetTextAction()).requestFocus()
        // What pressKey sends has no letter in it
        for (digit in "73") field.performKeyPress(KeyEvent(Key.Unknown, KeyEventType.Unknown, digit.code, nativeEvent =
            java.awt.event.KeyEvent(java.awt.Container(), java.awt.event.KeyEvent.KEY_TYPED, 0, 0, java.awt.event.KeyEvent.VK_UNDEFINED, digit)))
        assertEquals("73", code)
        field.performKeyInput { pressKey(Key.Backspace) }
        assertEquals("7", code)
    }

    @Test
    fun aWrongCodeSaysSo() = runComposeUiTest {
        var error by mutableStateOf<String?>(null)
        show { FlymeCodeInput("Code", "", error = error) {} }
        error = "Wrong"
        waitForIdle()
        onNodeWithText("Code").assertDoesNotExist()
        onNodeWithText("Wrong").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion))
        onNode(hasSetTextAction()).assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, "Wrong"))
    }

    @Test
    fun disabledCodeStays() = runComposeUiTest {
        show { FlymeCodeInput("Code", "1", enabled = false) { code = it } }
        onNode(hasTextOnly("5")).assertIsNotEnabled().performTouchInput { click() }
        onNodeWithContentDescription("Delete").assertIsNotEnabled().performTouchInput { click() }
        assertEquals("", code)
    }
}
