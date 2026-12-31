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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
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
    weight: FontWeight = FontWeight.Normal, maxLines: Int = Int.MAX_VALUE
) = BasicText(text, modifier, Base.copy(color = color, fontSize = size, lineHeight = lineHeight, fontWeight = weight),
    maxLines = maxLines, overflow = TextOverflow.Ellipsis)

@Composable
internal fun FlymeIcon(icon: ImageVector, description: String?, tint: Color, modifier: Modifier = Modifier) =
    Image(icon, description, modifier, colorFilter = ColorFilter.tint(tint))

/** Drawn for this library, none of them comes from the firmware. They turn around where text runs from right to left. */
internal object FlymeIcons {
    val Back = stroked("Back", 1.8f) { moveTo(15f, 4.2f); lineTo(7.2f, 12f); lineTo(15f, 19.8f) }
    val Next = stroked("Next", 1.6f) { moveTo(12.7f, 6.5f); lineTo(17.8f, 12f); lineTo(12.7f, 17.5f) }

    private fun stroked(name: String, width: Float, draw: PathBuilder.() -> Unit) =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f, autoMirror = true).path(
            stroke = SolidColor(Color.Black), strokeLineWidth = width, strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round, pathBuilder = draw
        ).build()
}
