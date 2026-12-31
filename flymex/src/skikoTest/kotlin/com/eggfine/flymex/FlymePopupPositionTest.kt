package com.eggfine.flymex

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import kotlin.test.Test
import kotlin.test.assertEquals

class FlymePopupPositionTest {
    private val popup = FlymePopupPosition(inset = 14, top = 32, bottom = 25)
    private fun at(y: Int, dir: LayoutDirection = LayoutDirection.Ltr) = popup.calculatePosition(
        IntRect(16, y, 364, y + 56), IntSize(380, 820), dir, IntSize(260, 377)
    )

    @Test
    fun belowWhenSpaceAllows() {
        assertEquals(IntOffset(104, 142), at(100))
        assertEquals(IntOffset(16, 142), at(100, LayoutDirection.Rtl))
    }

    /** As the menu of the title bar hangs: 14 px in from the end of its button and 16 px below it. */
    @Test
    fun menuStandsOffItsButton() {
        val menu = FlymePopupPosition(0, 24, 48, 14, 16)
        val button = IntRect(324, 32, 372, 80)
        assertEquals(IntOffset(190, 96), menu.calculatePosition(button, IntSize(380, 820), LayoutDirection.Ltr, IntSize(168, 120)))
        assertEquals(IntOffset(22, 96), menu.calculatePosition(IntRect(8, 32, 56, 80), IntSize(380, 820), LayoutDirection.Rtl, IntSize(168, 120)))
    }

    @Test
    fun aboveWhenNearNavigationBar() = assertEquals(IntOffset(104, 317), at(680))

    @Test
    fun constrainedWindowKeepsTheMenuVisible() {
        val result = popup.calculatePosition(IntRect(5, 110, 221, 167), IntSize(226, 280), LayoutDirection.Ltr, IntSize(222, 222))
        assertEquals(IntOffset(0, 32), result)
    }

    /** The room for the shadow does not move the menu, also where it hangs above its button. */
    @Test
    fun roomForTheShadowKeepsTheMenuInPlace() {
        val roomy = FlymePopupPosition(22, 32, 20, 14, 16, 60)
        val panel = IntSize(168, 120)
        val whole = IntSize(168 + 60 + 22, 120 + 22 + 60)
        val top = roomy.calculatePosition(IntRect(324, 32, 372, 80), IntSize(380, 820), LayoutDirection.Ltr, whole)
        assertEquals(IntOffset(190, 96), IntOffset(top.x + 60, top.y + 22))
        val low = roomy.calculatePosition(IntRect(324, 700, 372, 748), IntSize(380, 820), LayoutDirection.Ltr, whole)
        assertEquals(700 - 16, low.y + 22 + panel.height)
    }

    /** A phone on its side: the menu fits below its button, only its shadow does not. */
    @Test
    fun aLowWindowCutsTheShadowNotTheMenu() {
        val roomy = FlymePopupPosition(22, 24, 24, 14, 16, 60)
        val menu = roomy.calculatePosition(IntRect(780, 24, 828, 72), IntSize(852, 393), LayoutDirection.Ltr, IntSize(168 + 82, 192 + 82))
        assertEquals(72 + 16, menu.y + 22)
    }
}
