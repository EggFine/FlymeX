package com.eggfine.flymex

import androidx.compose.animation.core.Easing
import androidx.compose.foundation.Image
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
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
import kotlin.math.PI
import kotlin.math.cos

/** AccelerateDecelerateInterpolator, which Android takes where Flyme names no curve. */
internal val SineInOut = Easing { .5f - cos(it * PI.toFloat()) / 2 }

/** The type scale of Flyme has no letter spacing at all. */
private val Base = TextStyle(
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

/**
 * Drawn for this library in the manner of Flyme, none of them comes from the firmware: even lines of about 2 dp, cut off flat,
 * with corners that are only slightly round. The arrows turn around where text runs from right to left.
 */
internal object FlymeIcons {
    val Back = icon("Back", mirror = true) { line(2f, 15.2f, 3.7f, 7f, 12f, 15.2f, 20.3f) }
    /** Behind a row that leads on. */
    val Next = icon("Next", mirror = true) { line(1.6f, 12.4f, 6f, 18f, 12f, 12.4f, 18f) }
    /** Behind a row that opens a choice. */
    val Choice = icon("Choice") { area(.6f, 10.2f, 9.3f, 18.8f, 9.3f, 14.5f, 14.5f) }
    /** Behind the chosen line. */
    val Chosen = icon("Chosen") { line(2.3f, 5.4f, 11.4f, 9.7f, 15.7f, 18.9f, 6.5f) }
    val Search = icon("Search") {
        ring(10.4f, 10.4f, 7.9f, 5.9f)
        line(2.2f, 15.2f, 15.2f, 20.6f, 20.6f)
    }
    val Clear = icon("Clear") { line(2.2f, 5f, 5f, 19f, 19f); line(2.2f, 19f, 5f, 5f, 19f) }
    /** Three dots above each other, half as wide as the others. */
    val More = icon("More", 12f) { for (y in listOf(5f, 12f, 19f)) ring(6f, y, 2f) }
    /** Inside a round mark that takes up the whole area. */
    val Tick = PathBuilder().apply { line(2.1f, 6.9f, 11.9f, 10.3f, 15.3f, 17.1f, 8.5f) }.nodes

    private fun icon(name: String, width: Float = 24f, mirror: Boolean = false, draw: PathBuilder.() -> Unit) =
        ImageVector.Builder(name, width.dp, 24.dp, width, 24f, autoMirror = mirror).path(fill = SolidColor(Color.Black), pathBuilder = draw).build()
}

/** A line [width] wide through two or three points, given as x and y in turn. Lines may cross, all of them run the same way around. */
private fun PathBuilder.line(width: Float, vararg xy: Float) {
    val points = xy.toList().chunked(2) { (x, y) -> Offset(x, y) }
    val ways = points.zipWithNext { a, b -> (b - a) / (b - a).getDistance() }
    val sides = ways.map { Offset(it.y, -it.x) * (width / 2) }
    // Where the line bends, its edges meet in a point
    val edge = points.indices.map { i ->
        val before = sides[maxOf(i - 1, 0)]
        val after = sides[minOf(i, sides.lastIndex)]
        val both = before + after
        both * (width * width / 2 / both.getDistanceSquared())
    }
    val outline = points.indices.map { points[it] + edge[it] } + points.indices.reversed().map { points[it] - edge[it] }
    area(width * .28f, *outline.flatMap { listOf(it.x, it.y) }.toFloatArray())
}

/** The area between the points, given as x and y in turn, with every corner rounded over the length [round]. */
private fun PathBuilder.area(round: Float, vararg xy: Float) {
    val points = xy.toList().chunked(2) { (x, y) -> Offset(x, y) }
    points.forEachIndexed { i, at ->
        fun towards(other: Offset) = at + (other - at) * (round / (other - at).getDistance())
        val start = towards(points[(i + points.lastIndex) % points.size])
        val end = towards(points[(i + 1) % points.size])
        if (i == 0) moveTo(start.x, start.y) else lineTo(start.x, start.y)
        quadTo(at.x, at.y, end.x, end.y)
    }
    close()
}

/** A disc, or a ring where there is an [inner] radius. */
private fun PathBuilder.ring(x: Float, y: Float, outer: Float, inner: Float = 0f) {
    fun circle(radius: Float, clockwise: Boolean) {
        moveTo(x + radius, y)
        arcToRelative(radius, radius, 0f, true, clockwise, -2 * radius, 0f)
        arcToRelative(radius, radius, 0f, true, clockwise, 2 * radius, 0f)
        close()
    }
    circle(outer, true)
    if (inner > 0f) circle(inner, false)
}
