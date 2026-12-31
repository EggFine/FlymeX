package com.eggfine.flymex

import androidx.compose.foundation.Image
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Base = TextStyle(
    letterSpacing = .5.sp,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)
)

@Composable
internal fun FlymeText(
    text: String, color: Color, size: TextUnit, lineHeight: TextUnit, modifier: Modifier = Modifier,
    weight: FontWeight = FontWeight.Normal, maxLines: Int = Int.MAX_VALUE, align: TextAlign = TextAlign.Unspecified,
    onLayout: ((TextLayoutResult) -> Unit)? = null
) = BasicText(text, modifier, Base.copy(color = color, fontSize = size, lineHeight = lineHeight, fontWeight = weight, textAlign = align),
    onLayout, maxLines = maxLines, overflow = TextOverflow.Ellipsis)

@Composable
internal fun FlymeIcon(icon: ImageVector, description: String?, tint: Color, modifier: Modifier = Modifier) =
    Image(icon, description, modifier, colorFilter = ColorFilter.tint(tint))

/** Drawn for this library, none of them comes from the firmware. The arrows turn around where text runs from right to left. */
internal object FlymeIcons {
    val Back = stroked("Back", 1.8f, mirror = true) { moveTo(15f, 4.2f); lineTo(7.2f, 12f); lineTo(15f, 19.8f) }
    /** Behind a row that leads on. */
    val Next = stroked("Next", 1.6f, mirror = true) { moveTo(12.7f, 6.5f); lineTo(17.8f, 12f); lineTo(12.7f, 17.5f) }
    /** Behind a row that opens a choice. */
    val Choice = ImageVector.Builder("Choice", 24.dp, 24.dp, 24f, 24f).path(
        fill = SolidColor(Color.Black), stroke = SolidColor(Color.Black), strokeLineWidth = .7f, strokeLineJoin = StrokeJoin.Round
    ) { moveTo(10.95f, 9.7f); horizontalLineTo(18.35f); lineTo(14.65f, 13.95f); close() }.build()
    /** Behind the chosen line. */
    val Chosen = stroked("Chosen", 2.2f) { moveTo(5.7f, 12.1f); lineTo(9.8f, 16.2f); lineTo(18.8f, 7.2f) }
    val Search = stroked("Search", 2f) {
        moveTo(17.4f, 10f); arcToRelative(7f, 7f, 0f, true, true, -14f, 0f); arcToRelative(7f, 7f, 0f, true, true, 14f, 0f)
        moveTo(15.4f, 15f); lineTo(20.4f, 20.2f)
    }
    val Clear = stroked("Clear", 2f) { moveTo(5.6f, 5.6f); lineTo(18.4f, 18.4f); moveTo(18.4f, 5.6f); lineTo(5.6f, 18.4f) }
    /** Three dots above each other, half as wide as the others. */
    val More = ImageVector.Builder("More", 12.dp, 24.dp, 12f, 24f).path(fill = SolidColor(Color.Black)) {
        for (y in listOf(5f, 12f, 19f)) {
            moveTo(8f, y); arcToRelative(2f, 2f, 0f, true, true, -4f, 0f); arcToRelative(2f, 2f, 0f, true, true, 4f, 0f); close()
        }
    }.build()

    private fun stroked(name: String, width: Float, mirror: Boolean = false, draw: PathBuilder.() -> Unit) =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f, autoMirror = mirror).path(
            stroke = SolidColor(Color.Black), strokeLineWidth = width, strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round, pathBuilder = draw
        ).build()
}
