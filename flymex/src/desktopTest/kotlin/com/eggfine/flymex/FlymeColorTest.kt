package com.eggfine.flymex

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class FlymeColorTest {
    @Test
    fun hsvLeadsBackToTheSameColour() {
        val steps = 0..255 step 15
        for (r in steps) for (g in steps) for (b in steps) {
            val color = Color(r, g, b)
            val back = color.toHsv().let { Color.hsv(it.hue, it.saturation, it.value) }.toArgb()
            val off = listOf(16, 8, 0).maxOf { abs((back shr it and 0xFF) - (color.toArgb() shr it and 0xFF)) }
            assertTrue(off <= 1, "$color came back as ${Integer.toHexString(back)}")
        }
    }

    @Test
    fun hsvOfKnownColours() {
        fun check(color: Color, hue: Float, saturation: Float, value: Float) =
            color.toHsv().let { assertEquals(listOf(hue, saturation, value), listOf(it.hue, it.saturation, it.value)) }
        check(Color.Black, 0f, 0f, 0f)
        check(Color.White, 0f, 0f, 1f)
        check(Color.Green, 120f, 1f, 1f)
        check(Color.Magenta, 300f, 1f, 1f)
    }

    @Test
    fun codes() {
        assertEquals("#26CBFF", formatColorCode(Color(0xFF26CBFF)))
        assertEquals("#00000F", formatColorCode(Color(0xFF00000F)))
        assertEquals("#0826CBFF", formatColorCode(Color(0x0826CBFF)))
        assertEquals(Color(0xFF26CBFF), parseColorCode(" 26cbff "))
        assertEquals(Color(0x8026CBFF), parseColorCode("#8026CBFF"))
        listOf("", "#26CBF", "#26CBFG", "+26CBF", "-26CBF").forEach { assertNull(parseColorCode(it), it) }
    }

    @Test
    fun wheelTakesACodeAndRefusesAWrongOne() = runComposeUiTest {
        val picked = mutableListOf<Color>()
        setContent { FlymeTheme(isDark = false) { FlymeColorItem("Accent", Color.White) { picked += it } } }
        onNodeWithContentDescription("#FF5757").performClick()
        onNodeWithContentDescription("Custom").performClick()
        val field = onNode(hasSetTextAction())
        field.performTextReplacement("#12345")
        onNodeWithText("Enter 6 or 8 digits, for example #FFFFFF").assertExists()
        onNodeWithText("OK").performClick()
        assertEquals(1, picked.size)
        field.performTextReplacement("#123456")
        onNodeWithText("OK").performClick()
        assertEquals(listOf(Color(0xFFFF5757), Color(0xFF123456)), picked)
        field.assertDoesNotExist()
    }
}
