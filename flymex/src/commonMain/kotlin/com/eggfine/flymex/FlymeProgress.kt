package com.eggfine.flymex

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import kotlin.math.PI
import kotlin.math.cos

/** AccelerateDecelerateInterpolator of Android. */
internal val FlymeEven = Easing { (cos((it + 1) * PI) / 2 + .5).toFloat() }

/** What a line or a ring of progress has not reached yet. */
@Composable
private fun groove() = if (LocalFlymeColors.current.isDark) Color(0x26FFFFFF) else Color(0x26000000)

/** Nothing of nothing is not a number, and counts as nothing here. */
private fun Float.part() = if (isNaN()) 0f else coerceIn(0f, 1f)

private fun Modifier.tellProgress(progress: Float?, description: String?) =
    (if (progress == null) progressSemantics() else progressSemantics(progress.part()))
        .semantics { if (description != null) contentDescription = description }

/**
 * Widget.Flyme.Light.ProgressBar.Horizontal: a thin line. [progress] runs from 0 to 1. While it is not known, which is null,
 * the line fills up again and again. A screen reader announces it as [description].
 */
@Composable
fun FlymeProgressBar(progress: Float?, modifier: Modifier = Modifier, description: String? = null) {
    val accent = LocalFlymeColors.current.accent
    val groove = groove()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val again = if (progress != null) null else rememberInfiniteTransition(label = "progress")
        .animateFloat(0f, 1f, infiniteRepeatable(tween(3500, easing = LinearEasing)), label = "again")
    Canvas(modifier.fillMaxWidth().height(2.4.dp).tellProgress(progress, description)) {
        val length = size.width * (again?.value ?: progress?.part() ?: 0f)
        drawRect(groove)
        drawRect(accent, Offset(if (rtl) size.width - length else 0f, 0f), Size(length, size.height))
    }
}

/**
 * CircleProgressBar: a ring that fills clockwise from the top. [progress] runs from 0 to 1, and null lets it turn.
 * A [text], for example the percentage, or an [icon] fits in the middle. The ring grows with it, or takes the size of [modifier].
 */
@Composable
fun FlymeProgressRing(
    progress: Float?, modifier: Modifier = Modifier, text: String? = null, icon: ImageVector? = null, line: Dp = 3.dp, description: String? = null
) {
    val c = LocalFlymeColors.current
    val groove = groove()
    Box(modifier.tellProgress(progress, description).square(if (text == null && icon == null) 26.dp else 56.dp), contentAlignment = Alignment.Center) {
        if (progress == null) FlymeTurningRing(line, Modifier.matchParentSize(), groove)
        else Canvas(Modifier.matchParentSize()) {
            drawRing(groove, line.toPx(), 1f, StrokeCap.Butt)
            drawRing(c.accent, line.toPx(), progress.part(), StrokeCap.Butt)
        }
        if (text != null) FlymeText(text, c.primaryText, 14.sp, 19.sp, Modifier.padding(line + 6.dp), FontWeight.Medium, maxLines = 1)
        else if (icon != null) FlymeIcon(icon, null, c.accent, Modifier.padding(line + 6.dp).size(24.dp))
    }
}

/** In the middle of the area, as wide as it is high. */
private fun DrawScope.drawRing(color: Color, line: Float, part: Float, cap: StrokeCap) {
    val across = size.minDimension - line
    if (part > 0f && across > 0f) drawArc(color, -90f, 360f * part, false, Offset((size.width - across) / 2, (size.height - across) / 2),
        Size(across, across), style = Stroke(line, cap = cap))
}

/** As high as wide, and at least [least] unless there is less room. */
private fun Modifier.square(least: Dp) = layout { inner, room ->
    val wide = inner.maxIntrinsicWidth(Constraints.Infinity)
    val side = maxOf(least.roundToPx(), wide, inner.maxIntrinsicHeight(wide))
    val part = inner.measure(Constraints.fixed(room.constrainWidth(side), room.constrainHeight(side)))
    layout(part.width, part.height) { part.place(0, 0) }
}

/** What a [FlymeProgressButton] stands at. */
enum class FlymeProgressState { READY, RUNNING, DONE, FAILED }

private val Morph = CubicBezierEasing(.2f, .38f, .1f, 1f)

/**
 * A button that shows how far its work has come. CircularProgressButton is a small capsule that shrinks to a ring while it is
 * [FlymeProgressState.RUNNING]. InstallProgressBar, the [wide] one, spans its place, keeps its [text] and fills from the start.
 * [progress] runs from 0 to 1. While it is null, the ring turns and the wide button stays empty. A touch counts in every state,
 * so that it can stop the work or try again. A screen reader reads the [text] also where only the ring can be seen.
 */
@Composable
fun FlymeProgressButton(
    text: String, state: FlymeProgressState, progress: Float? = null, modifier: Modifier = Modifier, wide: Boolean = false,
    enabled: Boolean = true, onClick: () -> Unit
) {
    val running = state == FlymeProgressState.RUNNING
    val part = progress?.part()
    val fill = remember { Animatable(part ?: 0f) }
    LaunchedEffect(running, part) {
        if (!running) fill.snapTo(0f)
        else {
            // One that starts over does not run backwards
            if ((part ?: 0f) < fill.value) fill.snapTo(0f)
            fill.animateTo(part ?: 0f, tween(if (wide) 500 else 800, easing = FlymeEven))
        }
    }
    val color by animateColorAsState(if (state == FlymeProgressState.FAILED) LocalFlymeTones.current.error else LocalFlymeColors.current.accent,
        tween(240, easing = Morph), label = "fill")
    val source = remember { MutableInteractionSource() }
    val told = if (running) modifier.tellProgress(progress, null) else modifier
    if (wide) WideProgress(text, running, { fill.value }, color, enabled, source, told, onClick)
    else SmallProgress(text, running, progress == null, { fill.value }, color, enabled, source, told, onClick)
}

@Composable
private fun WideProgress(
    text: String, running: Boolean, filled: () -> Float, color: Color, enabled: Boolean, source: MutableInteractionSource, modifier: Modifier, onClick: () -> Unit
) {
    val tones = LocalFlymeTones.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val hold by rememberFlymeHold(source)
    // Everything up to where the button is filled, or what is left of it
    fun Modifier.only(full: Boolean) = drawWithContent {
        val length = size.width * if (running) filled() else 1f
        // Where the two meet, and which side of it is wanted
        val edge = if (rtl) size.width - length else length
        if (rtl == full) clipRect(left = edge) { this@drawWithContent.drawContent() }
        else clipRect(right = edge) { this@drawWithContent.drawContent() }
    }
    Box(modifier.fillMaxWidth().heightIn(min = 38.dp).graphicsLayer { scaleX = 1f - .05f * hold; scaleY = scaleX }
        .clip(RoundedCornerShape(12.dp)).background(tones.track)
        .clickable(source, FlymePress(tones.pressed), enabled, role = Role.Button, onClick = onClick), propagateMinConstraints = true) {
        if (!enabled) WideLabel(text, tones.offText, Modifier)
        else {
            WideLabel(text, color, Modifier.only(full = false))
            WideLabel(text, tones.onBrand, Modifier.matchParentSize().only(full = true).background(color).clearAndSetSemantics {})
        }
    }
}

@Composable
private fun WideLabel(text: String, color: Color, modifier: Modifier) = Box(modifier.padding(horizontal = 16.dp, vertical = 8.dp), Alignment.Center) {
    FlymeText(text, color, 16.sp, 22.sp, weight = FontWeight.Medium, maxLines = 1, align = TextAlign.Center)
}

@Composable
private fun SmallProgress(
    text: String, running: Boolean, turns: Boolean, filled: () -> Float, color: Color, enabled: Boolean, source: MutableInteractionSource,
    modifier: Modifier, onClick: () -> Unit
) {
    val c = LocalFlymeColors.current
    val tones = LocalFlymeTones.current
    val morph by animateFloatAsState(if (running) 1f else 0f, tween(240, easing = Morph), label = "morph")
    // The button keeps its width and its last words while it is a ring
    val words = remember { arrayOf(text) }
    if (!running) words[0] = text
    Box(modifier.widthIn(min = 56.dp).heightIn(min = 26.dp).flymeIconLayer()
        .clickable(source, FlymeIconPress, enabled, role = Role.Button, onClick = onClick)
        .drawBehind {
            val width = lerp(size.width, minOf(size.height, size.width), morph)
            val line = 3.dp.toPx() * morph
            val at = Offset((size.width - width) / 2, 0f)
            if (morph < 1f) drawRoundRect(color, at, Size(width, size.height), CornerRadius(size.height / 2), alpha = (1f - morph) * if (enabled) 1f else .2f)
            if (line > 0f) drawRoundRect(tones.mark, at + Offset(line / 2, line / 2), Size(width - line, size.height - line),
                CornerRadius((size.height - line) / 2), Stroke(line))
            if (running && morph == 1f && !turns) drawRing(c.accent, line, filled(), StrokeCap.Round)
        }, Alignment.Center) {
        if (running && morph == 1f && turns) Box(Modifier.matchParentSize(), Alignment.Center) {
            FlymeTurningRing(3.dp, Modifier.fillMaxHeight().aspectRatio(1f, matchHeightConstraintsFirst = true), Color.Transparent)
        }
        FlymeText(words[0], if (enabled) tones.onBrand else tones.offText, 12.sp, 16.sp, Modifier.padding(horizontal = 12.dp, vertical = 4.dp).graphicsLayer { alpha = 1f - morph }
            .clearAndSetSemantics { this.text = AnnotatedString(text) }, FontWeight.Medium, maxLines = 1)
    }
}
