package com.eggfine.flymex.example

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import java.io.File
import kotlin.test.Test
import org.jetbrains.skia.EncodedImageFormat

/** Draws the gallery into build/screenshots, so that a change can be looked at without a phone. */
class GalleryScreenshot {
    @Test fun light() = draw("light", dark = false)
    @Test fun dark() = draw("dark", dark = true)

    private fun draw(name: String, dark: Boolean) =
        ImageComposeScene(1080, 1860, Density(3f)) { Gallery(dark, {}, {}) }.use { scene ->
            val png = checkNotNull(scene.render().encodeToData(EncodedImageFormat.PNG)).bytes
            File("build/screenshots").apply { mkdirs() }.resolve("gallery-$name.png").writeBytes(png)
        }
}
