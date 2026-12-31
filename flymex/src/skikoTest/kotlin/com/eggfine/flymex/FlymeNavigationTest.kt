@file:OptIn(ExperimentalTestApi::class)

package com.eggfine.flymex

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class FlymeNavigationTest {
    private val dates = mutableListOf<FlymeDate>()

    private fun ComposeUiTest.show(rtl: Boolean = false, content: @Composable () -> Unit) = setContent {
        CompositionLocalProvider(LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) { FlymeTheme(isDark = false) { content() } }
    }

    private fun ComposeUiTest.dateSheet(
        date: FlymeDate, min: FlymeDate = FlymeDate(1900, 1, 1), max: FlymeDate = FlymeDate(2099, 12, 31), rtl: Boolean = false
    ) = show(rtl) { FlymeDateSheet(true, "Date", date, {}, min, max, shown = { "${it.year}/${it.month}/${it.day}" }) { dates += it } }

    private fun ComposeUiTest.turn(wheel: String, to: Int) {
        onNodeWithContentDescription(wheel).performSemanticsAction(SemanticsActions.SetProgress) { it(to.toFloat()) }
        waitForIdle()
    }

    private fun ComposeUiTest.range(wheel: String): ProgressBarRangeInfo =
        onNodeWithContentDescription(wheel).fetchSemanticsNode().config[SemanticsProperties.ProgressBarRangeInfo]

    private fun ComposeUiTest.assertWheel(wheel: String, value: Int, values: IntRange) {
        val range = range(wheel)
        assertEquals(value.toFloat(), range.current, wheel)
        assertEquals(values.first.toFloat()..values.last.toFloat(), range.range, wheel)
    }

    @Test
    fun aLeapDayMovesWithTheYear() = runComposeUiTest {
        dateSheet(FlymeDate(2024, 2, 29))
        assertWheel("Day", 29, 1..29)
        turn("Year", 2025)
        assertWheel("Day", 28, 1..28)
        onNodeWithText("2025/2/28").assertIsDisplayed()
        // As in the firmware it stays there
        turn("Year", 2028)
        assertWheel("Day", 28, 1..29)
        onNodeWithText("OK").performClick()
        assertEquals(listOf(FlymeDate(2028, 2, 28)), dates)
    }

    @Test
    fun theDaysFollowTheMonth() = runComposeUiTest {
        dateSheet(FlymeDate(2026, 1, 31))
        turn("Month", 4)
        assertWheel("Day", 30, 1..30)
        turn("Month", 5)
        assertWheel("Day", 30, 1..31)
        turn("Day", 31)
        onNodeWithText("OK").performClick()
        assertEquals(listOf(FlymeDate(2026, 5, 31)), dates)
    }

    @Test
    fun aDragTurnsAWheelThatWasMadeAnew() = runComposeUiTest {
        dateSheet(FlymeDate(2024, 2, 29))
        turn("Year", 2025)
        onNodeWithContentDescription("Day").performTouchInput { swipeUp(centerY + 40.dp.toPx(), centerY - 40.dp.toPx(), 2000) }
        waitForIdle()
        val day = range("Day").current.toInt()
        assertTrue(day in 1..5, "it stands at $day")
        onNodeWithText("2025/2/$day").assertIsDisplayed()
    }

    @OptIn(ExperimentalMultiplatform::class)
    @IgnoreOnWeb
    @Test
    fun aWheelThatStillTurnsIsNotTakenBack() {
        // The same turn, with and without a month that ends earlier meanwhile
        val days = listOf(false, true).map { other ->
            var day = 0
            runComposeUiTest {
                dateSheet(FlymeDate(2026, 5, 10))
                waitForIdle()
                mainClock.autoAdvance = false
                onNodeWithContentDescription("Day").performTouchInput { swipeUp(centerY + 60.dp.toPx(), centerY - 60.dp.toPx(), 60) }
                mainClock.advanceTimeBy(64)
                if (other) onNodeWithContentDescription("Month").performSemanticsAction(SemanticsActions.SetProgress) { it(4f) }
                mainClock.advanceTimeBy(64)
                mainClock.autoAdvance = true
                waitForIdle()
                assertEquals(if (other) 1f..30f else 1f..31f, range("Day").range)
                day = range("Day").current.toInt()
                onNodeWithText("2026/${if (other) 4 else 5}/$day").assertIsDisplayed()
            }
            day
        }
        assertTrue(days[0] != 10 && days[0] == days[1], "$days")
    }

    @Test
    fun otherLimitsTakeTheNearestDate() = runComposeUiTest {
        var max by mutableStateOf(FlymeDate(2099, 12, 31))
        show { FlymeDateSheet(true, "Date", FlymeDate(2030, 6, 15), {}, FlymeDate(2000, 1, 1), max) { dates += it } }
        waitForIdle()
        max = FlymeDate(2010, 3, 31)
        waitForIdle()
        assertWheel("Year", 2010, 2000..2010)
        onNodeWithText("OK").performClick()
        assertEquals(listOf(FlymeDate(2010, 3, 15)), dates)
    }

    @Test
    fun nothingBeyondTheLimits() = runComposeUiTest {
        dateSheet(FlymeDate(2020, 6, 15), FlymeDate(2026, 3, 10), FlymeDate(2027, 2, 20))
        assertWheel("Year", 2026, 2026..2027)
        assertWheel("Month", 6, 3..12)
        turn("Month", 3)
        assertWheel("Day", 15, 10..31)
        turn("Year", 2027)
        assertWheel("Month", 2, 1..2)
        assertWheel("Day", 15, 1..20)
        // The end of a limited wheel is an end
        onNodeWithContentDescription("Day").performTouchInput { swipeUp(durationMillis = 60) }
        waitForIdle()
        assertWheel("Day", 20, 1..20)
        onNodeWithText("OK").performClick()
        assertEquals(listOf(FlymeDate(2027, 2, 20)), dates)
    }

    @Test
    fun limitsWithinOneMonth() {
        val limits = DateLimits(FlymeDate(2026, 2, 5), FlymeDate(2026, 2, 9))
        assertEquals(2..2, limits.months(2026))
        assertEquals(5..9, limits.days(2026, 2))
        assertEquals(FlymeDate(2026, 2, 5), limits.fit(2020, 12, 1))
        assertEquals(FlymeDate(2026, 2, 9), limits.fit(2030, 1, 31))
        assertFailsWith<IllegalArgumentException> { DateLimits(FlymeDate(2026, 2, 9), FlymeDate(2026, 2, 5)) }
        assertFailsWith<IllegalArgumentException> { FlymeDate(2025, 2, 29) }
        assertEquals(listOf(28, 29, 28, 29), listOf(1900, 2000, 2025, 2028).map { daysIn(it, 2) })
    }

    private suspend fun ComposeUiTest.theYearComesFirstInBothDirections(rtl: Boolean) {
        dateSheet(FlymeDate(2026, 12, 31), rtl = rtl)
        val lefts = listOf("Year", "Month", "Day").map { onNodeWithContentDescription(it).getUnclippedBoundsInRoot().left }
        assertEquals(if (rtl) lefts.sortedDescending() else lefts.sorted(), lefts)
    }

    @Test
    fun theYearComesFirstInBothDirectionsLeftToRight() = runComposeUiTest { theYearComesFirstInBothDirections(false) }

    @Test
    fun theYearComesFirstInBothDirectionsRightToLeft() = runComposeUiTest { theYearComesFirstInBothDirections(true) }

    private suspend fun ComposeUiTest.theChosenTabMovesIntoTheMiddle(rtl: Boolean) {
        var tab by mutableIntStateOf(0)
        show(rtl) { FlymeSlideTabs(List(14) { "Section $it" }, tab, Modifier.width(360.dp).testTag("tabs")) { tab = it } }
        val room = onNodeWithTag("tabs").getUnclippedBoundsInRoot()
        fun middle(name: String) = onNodeWithText(name).getUnclippedBoundsInRoot().let { (it.left + it.right) / 2 }
        fun assertCentred(name: String) = assertTrue(abs((middle(name) - (room.left + room.right) / 2).value) < 1f, "$name at ${middle(name)}, rtl $rtl")
        onNodeWithText("Section 0").assertIsDisplayed().assertIsSelected().assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
        tab = 8
        waitForIdle()
        assertCentred("Section 8")
        // The next one looks out at the edge, a touch brings it in
        onNodeWithText("Section 9").performClick()
        waitForIdle()
        assertEquals(9, tab)
        assertCentred("Section 9")
        tab = 13
        waitForIdle()
        onNodeWithText("Section 13").assertIsDisplayed()
    }

    @Test
    fun theChosenTabMovesIntoTheMiddleLeftToRight() = runComposeUiTest { theChosenTabMovesIntoTheMiddle(false) }

    @Test
    fun theChosenTabMovesIntoTheMiddleRightToLeft() = runComposeUiTest { theChosenTabMovesIntoTheMiddle(true) }

    @Test
    fun aTabFarBehindIsThereFromTheStart() = runComposeUiTest {
        show { FlymeSlideTabs(List(14) { "Section $it" }, 12, Modifier.width(360.dp)) {} }
        onNodeWithText("Section 12").assertIsDisplayed()
    }

    @Test
    fun theLineGrowsOnItsWay() {
        val from = TabLine(20f, 30f)
        val to = TabLine(120f, 130f)
        for ((a, b) in listOf(from to to, to to from)) {
            val lines = (0..100).map { slideTabLine(it / 100f, a, b, 10f, 14f) }
            assertEquals(a.left, lines.first().left, .01f)
            assertEquals(b.left, lines.last().left, .01f)
            assertEquals(b.right, lines.last().right, .01f)
            assertTrue(lines.maxOf { it.right - it.left } in 23f..24.01f)
            assertTrue(lines.all { it.right - it.left > 9.99f })
        }
    }

    @Test
    fun selectsAllAndNone() = runComposeUiTest {
        var count by mutableIntStateOf(0)
        var cancelled = 0
        show { FlymeSelectBar("Files", count, 3, { cancelled++ }) { count = if (it) 3 else 0 } }
        onNodeWithText("Files").assertIsDisplayed()
        onNodeWithText("All").performClick()
        onNodeWithText("3 selected").assertIsDisplayed()
        onNodeWithText("None").performClick()
        onNodeWithText("Files").assertIsDisplayed()
        count = 2
        onNodeWithText("2 selected").assertIsDisplayed()
        onNodeWithText("All").assertExists()
        onNodeWithText("Cancel").performClick()
        assertEquals(1, cancelled)
    }

    @Test
    fun nothingToSelectInAnEmptyList() = runComposeUiTest {
        show { FlymeSelectBar("Files", 0, 0, {}) {} }
        onNodeWithText("All").assertIsNotEnabled()
    }

    private suspend fun ComposeUiTest.theSelectBarTurnsAround(rtl: Boolean) {
        show(rtl) { FlymeSelectBar("Files", 0, 3, {}, Modifier.width(360.dp).testTag("bar")) {} }
        val bar = onNodeWithTag("bar").getUnclippedBoundsInRoot()
        val cancel = onNodeWithText("Cancel").getUnclippedBoundsInRoot()
        val all = onNodeWithText("All").getUnclippedBoundsInRoot()
        val title = onNodeWithText("Files").getUnclippedBoundsInRoot()
        assertTrue(if (rtl) cancel.left > title.right && all.right < title.left else cancel.right < title.left && all.left > title.right)
        assertTrue(abs(((title.left + title.right) / 2 - (bar.left + bar.right) / 2).value) < 1f)
    }

    @Test
    fun theSelectBarTurnsAroundLeftToRight() = runComposeUiTest { theSelectBarTurnsAround(false) }

    @Test
    fun theSelectBarTurnsAroundRightToLeft() = runComposeUiTest { theSelectBarTurnsAround(true) }

    @Test
    fun actionsCanBeOff() = runComposeUiTest {
        var shared = 0
        show {
            FlymeSelectActions(listOf(
                FlymeSelectAction("Share", FlymeIcons.Search) { shared++ }, FlymeSelectAction("Rename", FlymeIcons.Clear, enabled = false) { shared += 10 }))
        }
        onNodeWithText("Share").performClick()
        onNodeWithText("Rename").assertIsNotEnabled().performClick()
        assertEquals(1, shared)
    }

    private suspend fun SkikoComposeUiTest.theFootBarSwitchesAndHasRoomForABadge(rtl: Boolean) {
        var section by mutableIntStateOf(0)
        show(rtl) {
            FlymeBottomBar(listOf(
                FlymeBottomItem("Files", FlymeIcons.Search),
                FlymeBottomItem("Photos", FlymeIcons.Search, badge = { FlymeText("7", LocalFlymeColors.current.accent, 10.sp, 13.sp) }),
                FlymeBottomItem("Me", FlymeIcons.Search, enabled = false, badge = { Box(Modifier.size(8.dp).testTag("dot")) })
            ), section, Modifier.width(360.dp)) { section = it }
        }
        // Read together with the name
        onNodeWithText("Photos").assert(SemanticsMatcher("has the badge") { node -> node.config[SemanticsProperties.Text].any { it.text == "7" } }).performClick()
        assertEquals(1, section)
        onNodeWithText("Photos").assertIsSelected()
        onNodeWithText("Me").assertIsNotEnabled().performClick()
        assertEquals(1, section)
        val item = onNodeWithText("Me").getUnclippedBoundsInRoot()
        val dot = onNodeWithTag("dot", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val middle = (item.left + item.right) / 2
        // At the outer corner of the icon, which is 24 dp wide
        if (rtl) assertEquals(-12f, (dot.left - middle).value, .5f) else assertEquals(12f, (dot.right - middle).value, .5f)
    }

    @Test
    fun theFootBarSwitchesAndHasRoomForABadgeLeftToRight() = runSkikoComposeUiTest(Size(360f, 760f)) { theFootBarSwitchesAndHasRoomForABadge(false) }

    @Test
    fun theFootBarSwitchesAndHasRoomForABadgeRightToLeft() = runSkikoComposeUiTest(Size(360f, 760f)) { theFootBarSwitchesAndHasRoomForABadge(true) }

    @Test
    fun aWideWindowHasTheNamesBesideTheIcons() = runSkikoComposeUiTest(Size(760f, 360f)) {
        show { FlymeBottomBar(listOf(FlymeBottomItem("Files", FlymeIcons.Search, badge = { Box(Modifier.size(8.dp).testTag("dot")) })), 0) {} }
        val dot = onNodeWithTag("dot", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val name = onNodeWithText("Files", useUnmergedTree = true).getUnclippedBoundsInRoot()
        // 8 dp, and 5 dp of the name itself
        assertEquals(13f, (name.left - dot.right).value, 1f)
    }

    @Test
    fun aRowOpensAndCloses() = runComposeUiTest {
        var open by mutableStateOf(false)
        show { FlymeGroup { FlymeFold("Work", open = open, onOpenChange = { open = it }) { FlymeAction("Meetings") } } }
        onNodeWithText("Meetings").assertDoesNotExist()
        onNodeWithText("Work").assert(SemanticsMatcher.keyIsDefined(SemanticsActions.Expand)).performClick()
        onNodeWithText("Meetings").assertIsDisplayed()
        onNodeWithText("Work").performSemanticsAction(SemanticsActions.Collapse)
        waitForIdle()
        onNodeWithText("Meetings").assertDoesNotExist()
    }

    @Test
    fun aLongTextEndsWithAWord() = runComposeUiTest {
        val long = List(80) { "word$it" }.joinToString(" ")
        show {
            Column(Modifier.width(300.dp)) {
                FlymeFoldText(long, Modifier.testTag("long"), lines = 3)
                FlymeFoldText("Short")
            }
        }
        onNodeWithText("Short").assertHasNoClickAction()
        val folded = onNodeWithText("… More", substring = true)
        assertTrue(abs(folded.getUnclippedBoundsInRoot().let { it.bottom - it.top }.value - 3 * 26f) < 2f)
        folded.performClick()
        waitForIdle()
        val whole = onNodeWithText(long)
        assertTrue(whole.getUnclippedBoundsInRoot().let { it.bottom - it.top } > 200.dp)
        whole.performClick()
        waitForIdle()
        onNodeWithText("… More", substring = true).assertIsDisplayed()
    }
}
