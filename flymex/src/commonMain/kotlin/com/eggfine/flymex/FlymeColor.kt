package com.eggfine.flymex

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** The colours of ColorPickerPreference. */
private val Swatches = listOf(
    0xFFFFFFFF, 0xFFFF5757, 0xFFFF833E, 0xFFFFF066, 0xFFF051E0, 0xFFABF137, 0xFF59E742, 0xFF50F0F2, 0xFF26CBFF, 0xFFC13DFF
).map { Color(it) }

/** All hues, round to the first one. */
val FlymeHues: List<Color> = List(25) { Color.hsv(it * 15f % 360f, 1f, 1f) }

/** The swatches lie on the card itself and work at a touch. The last one opens the wheel for any other colour. */
@Composable
fun FlymeColorItem(title: String, value: Color?, defaultValue: Color? = null, modifier: Modifier = Modifier, onConfirm: (Color) -> Unit) {
    val c = LocalFlymeColors.current
    var custom by remember { mutableStateOf(false) }
    val swatches = remember(defaultValue) { (listOfNotNull(defaultValue) + Swatches).distinct().take(9) }
    Column(modifier.fillMaxWidth().then(LocalFlymeRowModifier.current(title)).padding(16.dp)) {
        FlymeText(title, c.primaryText, 17.sp, 22.sp, weight = FontWeight.Medium)
        Column(Modifier.padding(top = 16.dp, bottom = 4.dp).selectableGroup(), verticalArrangement = Arrangement.spacedBy(24.dp)) {
            for (row in 0..1) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                for (i in row * 5 until row * 5 + 5) {
                    val color = swatches.getOrNull(i)
                    if (color != null) Swatch(color, color == value, formatColorCode(color)) { onConfirm(color) }
                    else Swatch(null, value != null && value !in swatches, LocalFlymeTexts.current.customColor) { custom = true }
                }
            }
        }
    }
    FlymeColorWindow(custom, title, value ?: Color.White, { custom = false }, onConfirm)
}

/** The wheel with the code of the colour below it. */
@Composable
fun FlymeColorWindow(show: Boolean, title: String, start: Color, onDismiss: () -> Unit, onConfirm: (Color) -> Unit) =
    FlymePickerWindow(show, onDismiss) {
        ColorWheel(title, start, onDismiss) {
            onDismiss()
            onConfirm(it)
        }
    }

@Composable
private fun Swatch(color: Color?, selected: Boolean, name: String, onClick: () -> Unit) {
    val rest = if (LocalFlymeColors.current.isDark) Color(0x0FFFFFFF) else Color(0x08000000)
    Canvas(Modifier.size(44.dp).selectable(selected, null, null, role = Role.RadioButton, onClick = onClick)
        .semantics { contentDescription = name }) {
        if (color != null) drawCircle(color, 18.dp.toPx())
        else drawCircle(Brush.sweepGradient(FlymeHues, center), 18.dp.toPx())
        drawCircle(if (selected) Color(0xFF1368FB) else rest, 21.dp.toPx(), style = Stroke(2.dp.toPx()))
    }
}

/** FlymePalettePopupActivity: a ring of hues, below it saturation and brightness. */
@Composable
private fun ColumnScope.ColorWheel(title: String, start: Color, onCancel: () -> Unit, onConfirm: (Color) -> Unit) {
    val texts = LocalFlymeTexts.current
    val c = LocalFlymeColors.current
    val focus = LocalFocusManager.current
    val first = remember { start.toHsv() }
    var hue by remember { mutableFloatStateOf(first.hue) }
    var saturation by remember { mutableFloatStateOf(first.saturation) }
    var light by remember { mutableFloatStateOf(first.value) }
    fun code() = formatColorCode(Color.hsv(hue, saturation, light))
    var text by remember { mutableStateOf(TextFieldValue(code())) }
    val valid = parseColorCode(text.text) != null
    fun moved() { text = code().let { TextFieldValue(it, TextRange(it.length)) } }
    FlymePickerBar(title, onCancel, valid) { onConfirm(parseColorCode(text.text) ?: return@FlymePickerBar) }
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        val outline = c.divider
        Canvas(Modifier.size(216.dp).pointerInput(Unit) {
            follow({ abs((it - center()).getDistance() - 88.dp.toPx()) <= 20.dp.toPx() }) {
                val d = it - center()
                hue = ((atan2(d.y, d.x) * 180f / PI.toFloat()) + 360f) % 360f
                moved()
            }
        }.semantics {
            contentDescription = texts.hue
            progressBarRangeInfo = ProgressBarRangeInfo(hue, 0f..359f)
            setProgress { hue = it.coerceIn(0f, 359f); moved(); true }
        }) {
            val ring = 88.dp.toPx()
            drawCircle(Brush.sweepGradient(FlymeHues, center), ring, style = Stroke(40.dp.toPx()))
            drawCircle(Color.hsv(hue, saturation, light), 45.dp.toPx())
            drawCircle(outline, 45.dp.toPx(), style = Stroke(1.dp.toPx()))
            val a = hue * PI.toFloat() / 180f
            thumb(center + Offset(cos(a) * ring, sin(a) * ring))
        }
        Spacer(Modifier.height(24.dp))
        FlymeColorBar(texts.saturation, saturation, listOf(Color.White, Color.hsv(hue, 1f, 1f))) { saturation = it; moved() }
        Spacer(Modifier.height(20.dp))
        FlymeColorBar(texts.brightness, 1f - light, listOf(Color.White, Color.Black), fallsOff = true) { light = 1f - it; moved() }
        Spacer(Modifier.height(32.dp))
        FlymePanelInput(text, { next ->
            text = next
            parseColorCode(next.text)?.toHsv()?.let {
                if (it.saturation > 0f && it.value > 0f) hue = it.hue
                saturation = it.saturation
                light = it.value
            }
        }, texts.colorCode, KeyboardOptions(capitalization = KeyboardCapitalization.Characters,
            autoCorrectEnabled = false, imeAction = ImeAction.Done), KeyboardActions(onDone = { focus.clearFocus() }),
            error = if (valid) null else texts.invalidColorCode(formatColorCode(start)))
    }
}

/** [onFinish] follows when the finger leaves. A bar that [fallsOff] starts with the most of what its [name] says. */
@Composable
fun FlymeColorBar(
    name: String, value: Float, colors: List<Color>, height: Dp = 40.dp, onFinish: () -> Unit = {}, fallsOff: Boolean = false,
    onValueChange: (Float) -> Unit
) {
    val amount = if (fallsOff) 1f - value else value
    val outline = LocalFlymeColors.current.divider
    val move by rememberUpdatedState(onValueChange)
    val done by rememberUpdatedState(onFinish)
    Canvas(Modifier.fillMaxWidth().height(height).pointerInput(Unit) {
        slide({ done() }) { move(((it.x / size.width - CAP) / (1f - 2 * CAP)).coerceIn(0f, 1f)) }
    }.semantics {
        contentDescription = name
        stateDescription = "${(amount * 100).roundToInt()}%"
        progressBarRangeInfo = ProgressBarRangeInfo(amount, 0f..1f)
        setProgress { target -> target.coerceIn(0f, 1f).let { onValueChange(if (fallsOff) 1f - it else it) }; onFinish(); true }
    }) {
        val round = CornerRadius(size.height / 2)
        drawRoundRect(Brush.horizontalGradient(colors, size.width * CAP, size.width * (1f - CAP)), cornerRadius = round)
        thumb(Offset(size.width * (CAP + (1f - 2 * CAP) * value.coerceIn(0f, 1f)), center.y), outline)
        val inset = 1.dp.toPx()
        drawRoundRect(outline, Offset(inset, inset), Size(size.width - 2 * inset, size.height - 2 * inset), CornerRadius(size.height / 2 - inset),
            style = Stroke(1.dp.toPx()))
    }
}

/** The solid ends of a bar. */
private const val CAP = .06f

/** Only on a bar it has an [outline]. */
private fun DrawScope.thumb(at: Offset, outline: Color? = null) {
    drawCircle(Color.White, 14.dp.toPx(), at, style = Stroke(4.dp.toPx()))
    if (outline == null) return
    drawCircle(outline, 16.dp.toPx(), at, style = Stroke(1.dp.toPx()))
    drawCircle(outline, 12.dp.toPx(), at, style = Stroke(1.dp.toPx()))
}

private fun PointerInputScope.center() = Offset(size.width / 2f, size.height / 2f)

private suspend fun PointerInputScope.follow(starts: (Offset) -> Boolean, move: (Offset) -> Unit) = awaitEachGesture {
    val down = awaitFirstDown()
    if (!starts(down.position)) return@awaitEachGesture
    down.consume()
    move(down.position)
    while (true) {
        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
        change.consume()
        if (!change.pressed) break
        move(change.position)
    }
}

/** Follows a finger that goes sideways, or goes to where it taps. One that goes up or down scrolls the page. */
private suspend fun PointerInputScope.slide(done: () -> Unit, move: (Offset) -> Unit) = awaitEachGesture {
    val down = awaitFirstDown()
    val start = awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ ->
        change.consume()
        move(change.position)
    }
    if (start != null) {
        horizontalDrag(start.id) {
            it.consume()
            move(it.position)
        }
        done()
    } else currentEvent.changes.firstOrNull { it.id == down.id }?.let {
        if (it.changedToUp() && (it.position - down.position).getDistance() < viewConfiguration.touchSlop) {
            it.consume()
            move(it.position)
            done()
        }
    }
}

internal class Hsv(val hue: Float, val saturation: Float, val value: Float)

/** What `Color.hsv` was given. Grey has no hue and counts as red. */
internal fun Color.toHsv(): Hsv {
    val argb = toArgb()
    val r = argb shr 16 and 0xFF
    val g = argb shr 8 and 0xFF
    val b = argb and 0xFF
    val most = maxOf(r, g, b)
    val span = (most - minOf(r, g, b)).toFloat()
    if (span == 0f) return Hsv(0f, 0f, most / 255f)
    val sixth = when (most) {
        r -> (g - b) / span
        g -> 2f + (b - r) / span
        else -> 4f + (r - g) / span
    }
    return Hsv((sixth * 60f).let { if (it < 0f) it + 360f else it }, span / most, most / 255f)
}

/** `#RRGGBB` or `#AARRGGBB`, also without the `#`. */
internal fun parseColorCode(text: String): Color? {
    val digits = text.trim().removePrefix("#")
    if (digits.length != 6 && digits.length != 8) return null
    val argb = digits.toLongOrNull(16)?.takeIf { digits.all { c -> c.isLetterOrDigit() } } ?: return null
    return Color(if (digits.length == 6) argb or 0xFF000000 else argb)
}

internal fun formatColorCode(color: Color): String {
    val argb = color.toArgb().toUInt().toString(16).padStart(8, '0').uppercase()
    return "#" + if (color.alpha >= 1f) argb.drop(2) else argb
}
