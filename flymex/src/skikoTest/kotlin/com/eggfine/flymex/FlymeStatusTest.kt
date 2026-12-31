package com.eggfine.flymex

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertRangeInfoEquals
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class FlymeStatusTest {
    @Test
    fun barAndRingTellHowFarTheyAre() = runComposeUiTest {
        var part by mutableStateOf<Float?>(.4f)
        setContent {
            FlymeTheme(isDark = false) {
                FlymeProgressBar(part, description = "Update")
                FlymeProgressRing(part, text = "40%", description = "Music")
            }
        }
        fun both(range: ProgressBarRangeInfo) = listOf("Update", "Music").forEach { onNodeWithContentDescription(it).assertRangeInfoEquals(range) }
        both(ProgressBarRangeInfo(.4f, 0f..1f))
        part = 3f
        both(ProgressBarRangeInfo(1f, 0f..1f))
        // Nothing of nothing
        part = Float.NaN
        both(ProgressBarRangeInfo(0f, 0f..1f))
        part = null
        both(ProgressBarRangeInfo.Indeterminate)
    }

    @Test
    fun ringTakesTheSizeItIsGivenAndGrowsWithLargeText() = runComposeUiTest {
        setContent {
            FlymeTheme(isDark = false) {
                Box { FlymeProgressRing(.5f, Modifier.testTag("plain")) }
                Box { FlymeProgressRing(.5f, Modifier.testTag("small").size(15.dp)) }
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 3f)) {
                    Box { FlymeProgressRing(1f, Modifier.testTag("large"), text = "100%") }
                }
            }
        }
        onNodeWithTag("plain", true).assertWidthIsEqualTo(26.dp).assertHeightIsEqualTo(26.dp)
        onNodeWithTag("small", true).assertWidthIsEqualTo(15.dp).assertHeightIsEqualTo(15.dp)
        val large = onNodeWithTag("large", true).assertWidthIsAtLeast(80.dp).getUnclippedBoundsInRoot()
        assertEquals(large.right - large.left, large.bottom - large.top)
    }

    @Test
    fun buttonSaysWhatItDoesInEveryState() = runComposeUiTest {
        var state by mutableStateOf(FlymeProgressState.READY)
        var text by mutableStateOf("Get")
        var enabled by mutableStateOf(true)
        var taps = 0
        setContent {
            FlymeTheme(isDark = false) { FlymeProgressButton(text, state, .25f, enabled = enabled, modifier = Modifier.testTag("button")) { taps++ } }
        }
        val width = onNodeWithText("Get").getUnclippedBoundsInRoot().let { it.right - it.left }
        onNodeWithText("Get").performClick()
        state = FlymeProgressState.RUNNING
        text = "Stop the download"
        // Only the ring can be seen, but it has a name, and the row around it does not move
        onNodeWithText("Stop the download").assertRangeInfoEquals(ProgressBarRangeInfo(.25f, 0f..1f)).assertWidthIsEqualTo(width).performClick()
        state = FlymeProgressState.FAILED
        text = "Retry"
        onNodeWithText("Retry").performClick()
        assertEquals(3, taps)
        enabled = false
        onNodeWithText("Retry").performClick()
        assertEquals(3, taps)
    }

    @Test
    fun wideButtonHasItsTextOnce() = runComposeUiTest {
        setContent { FlymeTheme(isDark = false) { FlymeProgressButton("48%", FlymeProgressState.RUNNING, .48f, wide = true) {} } }
        onNodeWithText("48%").assertHasClickAction().assertRangeInfoEquals(ProgressBarRangeInfo(.48f, 0f..1f)).assertHeightIsEqualTo(38.dp)
    }

    private suspend fun ComposeUiTest.barAndWideButtonFillFromTheStart(rtl: Boolean) {
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                FlymeTheme(isDark = false) {
                    Column(Modifier.width(200.dp)) {
                        FlymeProgressBar(.3f, Modifier.testTag("bar"))
                        FlymeProgressButton("", FlymeProgressState.RUNNING, .3f, wide = true, modifier = Modifier.testTag("button")) {}
                    }
                }
            }
        }
        for (tag in listOf("bar", "button")) {
            val picture = onNodeWithTag(tag).captureToImage().toPixelMap()
            fun filled(at: Float) = picture[(picture.width * at).toInt(), picture.height / 2] == FlymeColors.Light.accent
            val expected = if (rtl) listOf(false, false, true, true) else listOf(true, true, false, false)
            assertEquals(expected, listOf(.05f, .27f, .73f, .95f).map(::filled), "$tag, rtl $rtl")
        }
    }

    @Test
    fun barAndWideButtonFillFromTheStartLeftToRight() = runComposeUiTest { barAndWideButtonFillFromTheStart(false) }

    @Test
    fun barAndWideButtonFillFromTheStartRightToLeft() = runComposeUiTest { barAndWideButtonFillFromTheStart(true) }

    @Test
    fun wideButtonKeepsUpWithNewsThatComesFast() = runComposeUiTest {
        var part by mutableStateOf(0f)
        setContent {
            FlymeTheme(isDark = false) { FlymeProgressButton("", FlymeProgressState.RUNNING, part, wide = true, modifier = Modifier.width(200.dp).testTag("button")) {} }
        }
        fun filled() = onNodeWithTag("button").captureToImage().toPixelMap().let { map ->
            (0 until map.width).count { map[it, map.height / 2] == FlymeColors.Light.accent } / map.width.toFloat()
        }
        waitForIdle()
        mainClock.autoAdvance = false
        var before = 0f
        repeat(40) {
            part += .02f
            mainClock.advanceTimeBy(100)
            assertTrue(filled() >= before)
            before = filled()
        }
        assertTrue(before > .68f, "stands at $before of $part")
        // A step back is no new start
        part -= .01f
        mainClock.advanceTimeBy(32)
        assertTrue(filled() > .68f)
        mainClock.advanceTimeBy(1000)
        assertEquals(part, filled(), .01f)
        // Starting over does not run backwards
        part = .1f
        mainClock.advanceTimeBy(48)
        assertEquals(part, filled(), .01f)
    }

    @Test
    fun badgeCountsUpToItsLimitAndHidesZero() = runComposeUiTest {
        var count by mutableIntStateOf(99)
        setContent {
            FlymeTheme(isDark = false) {
                FlymeBadge(count, Modifier.testTag("count"))
                FlymeBadge(5000, max = 999)
                FlymeBadge()
            }
        }
        onNodeWithText("99").assertExists()
        count = 100
        onNodeWithText("99+").assertExists()
        onNodeWithText("999+").assertExists()
        onNodeWithContentDescription("New").assertWidthIsEqualTo(8.dp)
        count = 0
        onNodeWithTag("count").assertDoesNotExist()
        count = -1
        onNodeWithTag("count").assertDoesNotExist()
    }

    private suspend fun ComposeUiTest.badgeLiesOnTheOuterCornerWithoutTakingRoom(rtl: Boolean) {
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                FlymeTheme(isDark = false) {
                    Box(Modifier.size(200.dp), Alignment.Center) {
                        FlymeBadgeBox({ FlymeBadge(7, Modifier.testTag("badge")) }, Modifier.testTag("box")) { Box(Modifier.size(32.dp)) }
                    }
                }
            }
        }
        val box = onNodeWithTag("box", true).assertWidthIsEqualTo(32.dp).getUnclippedBoundsInRoot()
        val badge = onNodeWithTag("badge", true).getUnclippedBoundsInRoot()
        val middle = (badge.left + badge.right) / 2
        assertEquals(if (rtl) 2f else 30f, (middle - box.left).value, 1f)
        assertEquals(3f, ((badge.top + badge.bottom) / 2 - box.top).value, 1f)
    }

    @Test
    fun badgeLiesOnTheOuterCornerWithoutTakingRoomLeftToRight() = runComposeUiTest { badgeLiesOnTheOuterCornerWithoutTakingRoom(false) }

    @Test
    fun badgeLiesOnTheOuterCornerWithoutTakingRoomRightToLeft() = runComposeUiTest { badgeLiesOnTheOuterCornerWithoutTakingRoom(true) }

    @Test
    fun emptyPageOffersItsAction() = runComposeUiTest {
        var added = 0
        setContent { FlymeTheme(isDark = false) { FlymeEmpty("No recordings", "They show up here", Modifier.fillMaxSize(), "Record", { added++ }) } }
        onNodeWithText("No recordings").assertExists()
        onNodeWithText("They show up here").assertExists()
        onNodeWithText("Record").performClick()
        assertEquals(1, added)
    }

    @Test
    fun dotsTellThePage() = runComposeUiTest {
        var page by mutableIntStateOf(0)
        setContent { FlymeTheme(isDark = false) { FlymePageDots(4, page) } }
        onNodeWithContentDescription("Page 1 of 4").assertWidthIsEqualTo(54.dp)
        page = 3
        onNodeWithContentDescription("Page 4 of 4").assertExists()
    }

    @Test
    fun loadingPanelStaysWhenTouchedBeside() = runComposeUiTest {
        var show by mutableStateOf(true)
        var left = 0
        var below = 0
        setContent {
            FlymeTheme(isDark = false) {
                FlymeCommand("Below", modifier = Modifier.width(300.dp)) { below++ }
                FlymeLoadingSheet(show, "Syncing") { left++ }
            }
        }
        onAllNodes(isRoot())[1].performTouchInput { click(Offset(20f, 20f)); click(Offset(width - 5f, height - 5f)); click(center) }
        onNodeWithText("Syncing").assertExists()
        assertEquals(0, left)
        assertEquals(0, below)
        show = false
        onNodeWithText("Syncing").assertDoesNotExist()
        assertEquals(0, left)
    }

    private fun tip(anchor: IntRect, size: IntSize, direction: LayoutDirection): Pair<IntOffset, FlymeTipPosition> {
        val place = FlymeTipPosition(top = 24, bottom = 48, corner = 17)
        return place.calculatePosition(anchor, IntSize(360, 760), direction, size) to place
    }

    @Test
    fun tipStaysInTheWindowAndPointsAtItsAnchor() {
        for (direction in LayoutDirection.entries) for (x in 0..336 step 8) for (y in listOf(30, 200, 700)) {
            val anchor = IntRect(x, y, x + 24, y + 24)
            val (at, place) = tip(anchor, IntSize(200, 50), direction)
            assertTrue(at.x >= 0 && at.x + 200 <= 360 && at.y >= 24 && at.y + 50 <= 760, "$at for $anchor")
            // The arrow keeps off the round corners, so at the very edge it still meets the anchor, only not its middle
            assertTrue(at.x + place.arrow in anchor.left.toFloat()..anchor.right.toFloat(), "${at.x + place.arrow} for $anchor")
            if (x in 8..328) assertEquals(anchor.center.x.toFloat(), at.x + place.arrow, "$anchor")
            assertEquals(y == 30, place.below)
            assertEquals(if (place.below) anchor.bottom else anchor.top - 50, at.y)
        }
    }

    private fun ComposeUiTest.showTip(rtl: Boolean, clicked: () -> Unit = {}, closed: () -> Unit) {
        var show by mutableStateOf(true)
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                FlymeTheme(isDark = false) {
                    Box(Modifier.fillMaxSize(), Alignment.CenterEnd) {
                        Box(Modifier.size(24.dp)) { FlymeTip(show, "Download it here. You will be told when it is done.", { show = false; closed() }, clicked) }
                    }
                }
            }
        }
    }

    private suspend fun ComposeUiTest.tipClosesByItsCrossAndByATouchElsewhere(rtl: Boolean, cross: Boolean) {
        var clicked = 0
        var closed = 0
        showTip(rtl, { clicked++ }) { closed++ }
        onNodeWithText("Download it here", substring = true).performClick()
        assertEquals(1, clicked)
        assertEquals(0, closed)
        if (cross) onNodeWithContentDescription("Close").performClick()
        else onAllNodes(isRoot())[0].performTouchInput { click(Offset(centerX, height - 5f)) }
        waitForIdle()
        assertEquals(1, closed)
        onNodeWithText("Download it here", substring = true).assertDoesNotExist()
    }

    @Test
    fun tipClosesByItsCrossAndByATouchElsewhereLeftToRightByATouchElsewhere() = runComposeUiTest { tipClosesByItsCrossAndByATouchElsewhere(false, false) }

    @Test
    fun tipClosesByItsCrossAndByATouchElsewhereLeftToRightByItsCross() = runComposeUiTest { tipClosesByItsCrossAndByATouchElsewhere(false, true) }

    @Test
    fun tipClosesByItsCrossAndByATouchElsewhereRightToLeftByATouchElsewhere() = runComposeUiTest { tipClosesByItsCrossAndByATouchElsewhere(true, false) }

    @Test
    fun tipClosesByItsCrossAndByATouchElsewhereRightToLeftByItsCross() = runComposeUiTest { tipClosesByItsCrossAndByATouchElsewhere(true, true) }

    @Test
    fun noticeActsAtItsEndAndCloses() = runComposeUiTest {
        var acted = 0
        var closed = 0
        setContent {
            FlymeTheme(isDark = false) {
                Column {
                    FlymeNotice("Notifications are off", action = "Turn on", onAction = { acted++ }, onClose = { closed++ })
                    FlymeNotice("Update ready", onAction = { acted += 10 })
                }
            }
        }
        onNodeWithText("Notifications are off").assertHasNoClickAction()
        onNodeWithText("Turn on").performClick()
        onNodeWithContentDescription("Close").performClick()
        assertEquals(1 to 1, acted to closed)
        onNodeWithText("Update ready").performClick()
        assertEquals(11, acted)
    }
}
