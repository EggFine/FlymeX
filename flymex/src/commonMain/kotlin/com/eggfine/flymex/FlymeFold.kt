package com.eggfine.flymex

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt

private val Opening = CubicBezierEasing(.2f, 0f, .2f, 1f)
private val Closing = CubicBezierEasing(.4f, 0f, .4f, 1f)

/** Points down until the row is open. */
private val Unfold = FlymeIcons.icon("Unfold") { line(1.6f, 6f, 9.2f, 12f, 14.8f, 18f, 9.2f) }

/** ExpandLayout below a row of a list: a touch lets [content] out from under it and back again, and the arrow turns with it. */
@Composable
fun FlymeFold(
    title: String, summary: String? = null, open: Boolean, onOpenChange: (Boolean) -> Unit, modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    fun <T> time(): FiniteAnimationSpec<T> = if (open) tween(400, easing = Opening) else tween(350, easing = Closing)
    val turn by animateFloatAsState(if (open) 180f else 0f, time(), label = "arrow")
    Column {
        FlymeRow(title, summary, modifier, Modifier.clickable(role = Role.Button) { onOpenChange(!open) }.semantics {
            if (open) collapse { onOpenChange(false); true } else expand { onOpenChange(true); true }
        }) {
            FlymeIcon(Unfold, null, LocalFlymeTones.current.strong, Modifier.size(24.dp).graphicsLayer { rotationZ = turn })
        }
        AnimatedVisibility(open, enter = expandVertically(time(), Alignment.Top), exit = shrinkVertically(time(), Alignment.Top), label = "fold") {
            Column(Modifier.fillMaxWidth(), content = content)
        }
    }
}

/** AccelerateDecelerateInterpolator. */
private val Soft = Easing { (cos((it + 1) * PI) / 2 + .5).toFloat() }

/** FoldableTextView: a text of more than so many [lines] ends early, with a word that says so. A touch opens it, another one closes it. */
@Composable
fun FlymeFoldText(
    text: String, modifier: Modifier = Modifier, lines: Int = 5, color: Color = LocalFlymeColors.current.primaryText,
    size: TextUnit = 17.sp, lineHeight: TextUnit = 26.sp, weight: FontWeight = FontWeight.Medium
) {
    val more = LocalFlymeTexts.current.unfold
    val accent = LocalFlymeColors.current.accent
    val measurer = rememberTextMeasurer()
    val style = Base.copy(color = color, fontSize = size, lineHeight = lineHeight, fontWeight = weight)
    var open by rememberSaveable(text) { mutableStateOf(false) }
    val grown = animateFloatAsState(if (open) 1f else 0f, tween(250, easing = Soft), label = "fold")
    val folded by remember(grown) { derivedStateOf { grown.value == 0f } }
    BoxWithConstraints(modifier) {
        val short = remember(measurer, text, more, accent, style, lines, constraints.maxWidth) {
            measurer.shorten(text, lines, style, constraints.maxWidth, buildAnnotatedString {
                append("… ")
                withStyle(SpanStyle(accent, fontWeight = FontWeight.Medium)) { append(more) }
            })
        }
        if (short == null) BasicText(text, style = style)
        else BasicText(if (folded) short.layoutInput.text else AnnotatedString(text), Modifier.clipToBounds().layout { inner, limits ->
            val whole = inner.measure(limits)
            layout(whole.width, if (folded) whole.height else lerp(short.size.height, whole.height, grown.value)) { whole.place(0, 0) }
        }.clickable(remember { MutableInteractionSource() }, null) { open = !open }.semantics {
            if (open) collapse { open = false; true } else expand { open = true; true }
        }, style)
    }
}

/** As much of [text] as fits into so many [lines] together with [end], or null where all of it does. */
private fun TextMeasurer.shorten(text: String, lines: Int, style: TextStyle, width: Int, end: AnnotatedString): TextLayoutResult? {
    val room = Constraints(maxWidth = width)
    val whole = measure(text, style, constraints = room)
    if (whole.lineCount <= lines) return null
    fun cut(at: Int) = measure(buildAnnotatedString {
        append(text.take(if (at > 0 && text[at - 1].isHighSurrogate()) at - 1 else at).trimEnd())
        append(end)
    }, style, constraints = room)
    var low = 0
    var high = whole.getLineEnd(lines - 1)
    while (low < high) {
        val at = (low + high + 1) / 2
        if (cut(at).lineCount <= lines) low = at else high = at - 1
    }
    return cut(low)
}
