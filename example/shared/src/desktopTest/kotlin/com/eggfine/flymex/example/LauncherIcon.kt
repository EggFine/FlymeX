package com.eggfine.flymex.example

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.asSkiaPath
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import java.io.File
import kotlin.test.Test
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.FilterBlurMode
import org.jetbrains.skia.MaskFilter
import org.jetbrains.skia.Paint
import org.jetbrains.skia.PaintMode
import org.jetbrains.skia.PaintStrokeCap
import org.jetbrains.skia.PaintStrokeJoin
import org.jetbrains.skia.PathUtils

/** Draws the launcher icon into the resources of the apps: `./gradlew :example:shared:readmeImages` */
@OptIn(ExperimentalComposeUiApi::class)
class LauncherReadmeImages {
    /** Compose can only draw once something has started it. */
    init { ImageComposeScene(1, 1).close() }

    @Test fun android() = icon(432) { drawMark(4f) }
        .store(File("../android/src/main/res/mipmap-xxxhdpi/ic_launcher_foreground.webp"), EncodedImageFormat.WEBP)

    @Test fun ios() = whole(1024).store(File("../ios/FlymeX/Assets.xcassets/AppIcon.appiconset/icon.png"), EncodedImageFormat.PNG)

    @Test fun web() = whole(192).store(File("src/webMain/resources/icon.png"), EncodedImageFormat.PNG)

    private fun icon(size: Int, draw: DrawScope.() -> Unit) = ImageBitmap(size, size).also {
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(it), Size(size.toFloat(), size.toFloat()), draw)
    }

    /** With its ground and without the margin that an Android launcher cuts off. The system rounds the corners. */
    private fun whole(size: Int) = icon(size) {
        drawRect(Brush.verticalGradient(IconGround))
        val unit = size / IconShown
        translate(-(IconUnits - IconShown) / 2 * unit, -(IconUnits - IconShown) / 2 * unit) { drawMark(unit) }
    }
}

private const val IconShown = 72f

/** An icon is 108 units wide, of which a launcher shows the middle 72. */
internal const val IconUnits = 108f

/** The same as the drawable launcher_ground. */
internal val IconGround = listOf(Color.White, Color(0xFFF6F9FD))

/** Two chevrons that hook into each other and make up an X, in the middle of an area of [IconUnits] by [IconUnits] times [unit]. */
internal fun DrawScope.drawMark(unit: Float) = scale(unit, unit, Offset.Zero) {
    val back = chevron(1)
    val front = chevron(-1)
    val top = IconUnits / 2 - Reach - Thick / 2
    fun fall(upper: Color, middle: Color, lower: Color) = Brush.verticalGradient(listOf(upper, middle, lower), top, IconUnits - top)
    drawShade(back, Color(0x3D0096C8), 3f, 2.8f)
    drawPath(back, fall(Color(0xFF14BEFF), Color(0xFF00D2F6), Color(0xFF00ECE2)))
    clipPath(back) { drawShade(front, Color(0x80064FC0), 2.6f, 1.4f) }
    drawShade(front, Color(0x331368FB), 3f, 2.8f)
    drawPath(front, fall(Color(0xFF5AB2FF), Color(0xFF2E86FF), Color(0xFF0F62FA)))
}

private const val Reach = 15.7f
private const val Thick = 14.4f

/** How far each chevron reaches over the middle. The tip of one ends where the bend of the other starts. */
private const val Over = 1.45f

/** The [side] is -1 for the one whose arms lie on the left. */
private fun chevron(side: Int): Path {
    val middle = IconUnits / 2
    val arms = middle + side * (Reach - Over)
    val line = Path().apply { moveTo(arms, middle - Reach); lineTo(middle - side * Over, middle); lineTo(arms, middle + Reach) }
    return PathUtils.fillPathWithPaint(line.asSkiaPath(), Paint().apply {
        mode = PaintMode.STROKE
        strokeWidth = Thick
        strokeCap = PaintStrokeCap.ROUND
        strokeJoin = PaintStrokeJoin.ROUND
    }).asComposePath()
}

private fun DrawScope.drawShade(path: Path, color: Color, blur: Float, down: Float) = drawIntoCanvas {
    it.save()
    it.translate(0f, down)
    it.nativeCanvas.drawPath(path.asSkiaPath(), Paint().apply {
        this.color = color.toArgb()
        maskFilter = MaskFilter.makeBlur(FilterBlurMode.NORMAL, blur, true)
    })
    it.restore()
}
