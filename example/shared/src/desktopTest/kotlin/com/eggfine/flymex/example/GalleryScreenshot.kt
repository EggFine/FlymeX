@file:OptIn(ExperimentalTestApi::class)

package com.eggfine.flymex.example

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.hasText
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
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image

private typealias Steps = SkikoComposeUiTest.() -> Unit

/** Draws the gallery into build/screenshots, so that a change can be looked at without a phone. */
class ControlsScreenshot {
    @Test fun controls() = draw("controls") {}
    @Test fun menu() = draw("menu") { onNodeWithContentDescription("更多选项").performClick() }
    @Test fun choice() = draw("choice") { onNodeWithText("动画速度").performClick() }
    @Test fun color() = draw("color") { onNodeWithContentDescription("自定义").performScrollTo().performClick() }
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
    // The last rows would be left behind the button
    if (name.startsWith("toast")) onNodeWithText(row!!).performTouchInput { swipeUp(endY = -800f) }
    waitForIdle()
    // A message goes again by itself
    if (name.startsWith("toast")) mainClock.autoAdvance = false
    if (row != null) onNodeWithText(row).performClick()
    then()
    if (name.startsWith("toast")) onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion)).assertExists()
}

private fun draw(name: String, open: Steps) = listOf("light" to false, "dark" to true).forEach { (mode, dark) ->
    runSkikoComposeUiTest(Size(1080f, 2400f), Density(3f)) {
        setContent { Gallery(dark, {}, {}) }
        open()
        if (mainClock.autoAdvance) waitForIdle()
        val png = checkNotNull(Image.makeFromBitmap(captureToImage().asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)).bytes
        File("build/screenshots").apply { mkdirs() }.resolve("$name-$mode.png").writeBytes(png)
    }
}
