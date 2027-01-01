package com.eggfine.flymex.example

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import java.io.File
import kotlin.test.Test
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image

/**
 * Draws the gallery into build/screenshots, so that a change can be looked at without a phone: in Chinese on light and
 * in English on dark. Every class takes some of the [Shots], so that they can run side by side.
 */
abstract class GalleryScreenshot(private val part: Int) {
    @Test fun chinese() = draw(isDark = false, isChinese = true)
    @Test fun english() = draw(isDark = true, isChinese = false)

    private fun draw(isDark: Boolean, isChinese: Boolean) = Shots.filterIndexed { i, _ -> i % PARTS == part }.forEach { shot ->
        val name = shot.name + (if (isChinese) "-zh" else "-en") + if (isDark) "-dark" else "-light"
        shot.take(isDark, isChinese) { it.store(File("build/screenshots/$name.png"), EncodedImageFormat.PNG) }
    }
}

class FirstScreenshots : GalleryScreenshot(0)
class SecondScreenshots : GalleryScreenshot(1)
class ThirdScreenshots : GalleryScreenshot(2)
class FourthScreenshots : GalleryScreenshot(3)
class FifthScreenshots : GalleryScreenshot(4)
class SixthScreenshots : GalleryScreenshot(5)
class SeventhScreenshots : GalleryScreenshot(6)
class EighthScreenshots : GalleryScreenshot(7)
class NinthScreenshots : GalleryScreenshot(8)
class TenthScreenshots : GalleryScreenshot(9)

private const val PARTS = 10

internal fun ImageBitmap.store(file: File, format: EncodedImageFormat, quality: Int = 100) {
    file.absoluteFile.parentFile.mkdirs()
    file.writeBytes(encoded(format, quality))
}

internal fun ImageBitmap.encoded(format: EncodedImageFormat, quality: Int = 100): ByteArray =
    checkNotNull(Image.makeFromBitmap(asSkiaBitmap()).encodeToData(format, quality)).bytes
