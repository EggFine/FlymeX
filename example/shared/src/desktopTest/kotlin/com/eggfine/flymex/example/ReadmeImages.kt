@file:OptIn(ExperimentalComposeUiApi::class)

package com.eggfine.flymex.example

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import kotlin.test.Test
import org.jetbrains.skia.EncodedImageFormat

/** Draws the pictures of the README from the [Shots] of the gallery: `./gradlew :example:shared:readmeImages` */
abstract class ReadmeImages(private val isDark: Boolean, private val isChinese: Boolean) {
    private val look = if (isDark) Look.Dark else Look.Light

    @Test fun draw() {
        picture("banner", 420) { Banner(look, if (isChinese) "Flyme 风格的 Compose 组件库" else "Compose components in the style of Flyme") }
        for ((name, shots) in Pictures) {
            val phones = shots.map { wanted ->
                val shot = Shots.single { it.name == wanted }
                var screen: ImageBitmap? = null
                shot.take(isDark, isChinese) { screen = it }
                val component = shot.page?.let { page -> Components.first { page in it.api } }
                Phone(checkNotNull(screen), when {
                    component == null -> if (isChinese) "组件列表" else "Component list"
                    isChinese -> component.zh
                    else -> component.en
                }, component?.api?.split(", ")?.take(2)?.joinToString() ?: if (isChinese) "示例应用" else "Example app")
            }
            picture(name, 700) { Phones(look, phones) }
        }
    }

    private fun picture(name: String, height: Int, content: @Composable () -> Unit) {
        val scene = ImageComposeScene(2560, height * 2, Density(2f), content = content)
        val file = File("../../docs/images/$name${if (isChinese) "" else "-en"}-${if (isDark) "dark" else "light"}.webp")
        try { scene.render().toComposeImageBitmap().store(file, EncodedImageFormat.WEBP, 90) } finally { scene.close() }
    }
}

class ChineseLightReadmeImages : ReadmeImages(isDark = false, isChinese = true)
class ChineseDarkReadmeImages : ReadmeImages(isDark = true, isChinese = true)
class EnglishLightReadmeImages : ReadmeImages(isDark = false, isChinese = false)
class EnglishDarkReadmeImages : ReadmeImages(isDark = true, isChinese = false)

private val Pictures = mapOf(
    "app" to listOf("list", "toggle", "pick-one", "color-wheel"),
    "pages" to listOf("menu", "tabs", "foot-button", "toast-done"),
    "lists" to listOf("rows", "choice", "seek-bar", "check"),
    "panels" to listOf("dialog", "input", "actions", "order"),
    "more" to listOf("time", "pick-several", "color", "window"),
    "rest" to listOf("group", "loading", "toast", "theme")
)

private class Phone(val screen: ImageBitmap, val name: String, val api: String)

private class Look(
    val ink: Color, val soft: Color, val ground: List<Color>, val lights: List<Color>, val frame: Color, val shadow: Color,
    val back: List<Color>, val front: List<Color>, val edge: Color
) {
    companion object {
        val Light = Look(
            ink = Color(0xFF0B1B38), soft = Color(0xFF51627F), ground = listOf(Color(0xFFF3F7FF), Color(0xFFDCE8FF)),
            lights = listOf(Color(0xFFA9C8FF), Color(0xFFB9ECFF), Color(0xFFFFFFFF)), frame = Color(0x1A0B1B38), shadow = Color(0x400D2F73),
            back = listOf(Color(0xFF0F55E0), Color(0xFF3D86FF)), front = listOf(Color(0xE6A6D3FF), Color(0xF2206CFF)), edge = Color(0xB3FFFFFF)
        )
        val Dark = Look(
            ink = Color(0xFFF1F6FF), soft = Color(0xFFA3B2CC), ground = listOf(Color(0xFF04070F), Color(0xFF081433)),
            lights = listOf(Color(0xFF0E3EA8), Color(0xFF0B5C86), Color(0xFF04070F)), frame = Color(0x29FFFFFF), shadow = Color(0x99000000),
            back = listOf(Color(0xFF0A3FB0), Color(0xFF206CFF)), front = listOf(Color(0xE68CC6FF), Color(0xF21564ED)), edge = Color(0x80CFE4FF)
        )
    }
}

/** The ground of every picture, 1280 units wide, with soft light in it. */
@Composable
private fun Board(look: Look, content: @Composable BoxScope.() -> Unit) =
    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(28.dp)).background(Brush.linearGradient(look.ground))) {
        Canvas(Modifier.fillMaxSize().blur(110.dp, BlurredEdgeTreatment.Unbounded)) {
            drawCircle(look.lights[0], size.height * .62f, Offset(size.width * .82f, size.height * .1f))
            drawCircle(look.lights[1], size.height * .5f, Offset(size.width * .98f, size.height * .95f))
            drawCircle(look.lights[2], size.height * .45f, Offset(size.width * .5f, size.height * 1.05f))
        }
        content()
    }

@Composable
private fun Banner(look: Look, line: String) = Board(look) {
    val reach = 102.dp
    val center = Offset(1010f, 210f)
    fun DrawScope.arm(up: Boolean, brush: Brush, width: Float, shift: Offset = Offset.Zero) {
        val at = Offset(center.x.dp.toPx(), center.y.dp.toPx()) + shift
        val r = reach.toPx()
        drawLine(brush, at + Offset(-r, if (up) r else -r), at + Offset(r, if (up) -r else r), width, StrokeCap.Round)
    }
    fun DrawScope.colors(list: List<Color>, up: Boolean): Brush {
        val at = Offset(center.x.dp.toPx(), center.y.dp.toPx())
        val r = reach.toPx() * 1.3f
        return Brush.linearGradient(list, at + Offset(r, if (up) -r else -r), at + Offset(-r, r))
    }
    val shade = Brush.linearGradient(listOf(look.shadow, look.shadow))
    val fall = Modifier.fillMaxSize()
    Canvas(fall.blur(26.dp, BlurredEdgeTreatment.Unbounded)) { arm(false, shade, 78.dp.toPx(), Offset(0f, 26.dp.toPx())) }
    Canvas(Modifier.fillMaxSize()) { arm(false, colors(look.back, false), 78.dp.toPx()) }
    Canvas(fall.blur(18.dp, BlurredEdgeTreatment.Unbounded)) { arm(true, shade, 78.dp.toPx(), Offset(0f, 18.dp.toPx())) }
    Canvas(Modifier.fillMaxSize()) {
        arm(true, Brush.linearGradient(listOf(look.edge, look.edge)), 81.dp.toPx())
        arm(true, colors(look.front, true), 78.dp.toPx())
    }
    Column(Modifier.padding(start = 84.dp, top = 88.dp)) {
        Canvas(Modifier.size(104.dp).clip(RoundedCornerShape(23.dp)).background(Color(0xFF206CFF))) {
            // The launcher icon shows the middle 72 of 108 units
            val unit = size.width / 72
            for (up in listOf(false, true)) drawLine(Color.White, Offset(22 * unit, (if (up) 50 else 22) * unit), Offset(50 * unit, (if (up) 22 else 50) * unit), 8 * unit, StrokeCap.Round)
        }
        BasicText("FlymeX", Modifier.padding(top = 22.dp), TextStyle(look.ink, 76.sp, FontWeight.Black, lineHeight = 84.sp))
        BasicText(line, Modifier.padding(start = 3.dp, top = 8.dp), TextStyle(look.soft, 27.sp, FontWeight.Medium))
    }
}

@Composable
private fun Phones(look: Look, phones: List<Phone>) = Board(look) {
    Row(Modifier.fillMaxWidth().padding(top = 40.dp), Arrangement.SpaceEvenly) {
        phones.forEach { phone ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val shape = RoundedCornerShape(30.dp)
                val tall = Width * SHOT_HEIGHT / SHOT_WIDTH
                Box {
                    Box(Modifier.offset(y = 16.dp).size(Width, tall + Bar).blur(24.dp, BlurredEdgeTreatment.Unbounded).background(look.shadow, shape))
                    // The desktop has no status bar. This one takes over the color at the top of the screen.
                    val ground = phone.screen.toPixelMap(0, 0, 1, 1)[0, 0]
                    val ink = if (ground.luminance() > .4f) Color.Black else Color.White
                    Column(Modifier.width(Width).clip(shape).background(ground).border(1.dp, look.frame, shape)) {
                        Box(Modifier.fillMaxWidth().height(Bar).padding(horizontal = 18.dp)) {
                            BasicText("10:24", Modifier.align(Alignment.CenterStart), TextStyle(ink.copy(.75f), 10.sp, FontWeight.Medium))
                            Canvas(Modifier.align(Alignment.CenterEnd).size(16.dp, 8.dp)) { battery(ink.copy(.75f)) }
                        }
                        Image(phone.screen, null, Modifier.size(Width, tall), filterQuality = FilterQuality.High)
                    }
                }
                BasicText(phone.name, Modifier.padding(top = 22.dp), TextStyle(look.ink, 20.sp, FontWeight.Bold, textAlign = TextAlign.Center))
                BasicText(phone.api, Modifier.padding(top = 4.dp), TextStyle(look.soft, 13.sp, FontWeight.Medium, textAlign = TextAlign.Center))
            }
        }
    }
}

private val Width = 252.dp
private val Bar = 26.dp

private fun DrawScope.battery(ink: Color) {
    val corner = CornerRadius(size.height * .3f)
    drawRoundRect(ink.copy(ink.alpha * .4f), Offset.Zero, Size(size.width * .92f, size.height), corner)
    drawRoundRect(ink, Offset.Zero, Size(size.width * .7f, size.height), corner)
    drawRect(ink.copy(ink.alpha * .4f), Offset(size.width * .95f, size.height * .3f), Size(size.width * .05f, size.height * .4f))
}
