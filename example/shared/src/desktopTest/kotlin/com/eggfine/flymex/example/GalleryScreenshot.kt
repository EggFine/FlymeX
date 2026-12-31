@file:OptIn(ExperimentalTestApi::class)

package com.eggfine.flymex.example

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image

private typealias Steps = SkikoComposeUiTest.() -> Unit

/** Everything else opens a window of its own. */
private val Pages = setOf("controls", "overlays", "toast", "toast-done")

/** Draws the gallery into build/screenshots, so that a change can be looked at without a phone. */
class ControlsScreenshot {
    @Test fun controls() = draw("controls") {}
    @Test fun menu() = draw("menu") { onNodeWithContentDescription("更多选项").performClick() }
    @Test fun choice() = draw("choice") { onNodeWithText("动画速度").performClick() }
    @Test fun color() = draw("color") {
        onNodeWithContentDescription("自定义").performScrollTo().aboveTheButton().performClick()
    }
}

class PanelScreenshot {
    @Test fun overlays() = popup("overlays", null)
    @Test fun alert() = popup("alert", "提示")
    @Test fun input() = popup("input", "输入")
    @Test fun actions() = popup("actions", "操作列表")
    @Test fun order() = popup("order", "排序")
}

class WindowScreenshot {
    @Test fun time() = popup("time", "时间")
    @Test fun pickOne() = popup("pick-one", "选一个") { waitUntil { onAllNodes(hasText("北京")).fetchSemanticsNodes().isNotEmpty() } }
    @Test fun pickSeveral() = popup("pick-several", "选多个") {
        waitUntil { onAllNodes(hasText("北京")).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText("Berlin").performClick()
    }
    @Test fun toast() = popup("toast", "一句话") { mainClock.advanceTimeBy(600) }
    @Test fun toastDone() = popup("toast-done", "完成") { mainClock.advanceTimeBy(600) }
}

private fun popup(name: String, row: String?, then: Steps = {}) = draw(name) {
    onNodeWithText("弹出").performClick()
    if (row != null) onNodeWithText(row).performScrollTo()
    if (name.startsWith("toast")) onNodeWithText(row!!).aboveTheButton()
    waitForIdle()
    // A message goes again by itself
    if (name.startsWith("toast")) mainClock.autoAdvance = false
    if (row != null) onNodeWithText(row).performClick()
    then()
    if (name.startsWith("toast")) onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion)).assertExists()
}

/** Scrolling to one of the last rows leaves it behind the button. */
private fun SemanticsNodeInteraction.aboveTheButton() = performTouchInput { swipeUp(endY = -800f) }

private fun draw(name: String, open: Steps) = listOf("light" to false, "dark" to true).forEach { (mode, dark) ->
    runSkikoComposeUiTest(Size(1080f, 2400f), Density(3f)) {
        setContent { Gallery(dark, {}, {}) }
        open()
        if (mainClock.autoAdvance) waitForIdle()
        // A touch that missed its row would still give a picture
        if (name !in Pages) assertTrue(onAllNodes(isRoot()).fetchSemanticsNodes().size > 1, "$name did not open")
        val png = checkNotNull(Image.makeFromBitmap(captureToImage().asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)).bytes
        File("build/screenshots").apply { mkdirs() }.resolve("$name-$mode.png").writeBytes(png)
    }
}
