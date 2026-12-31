@file:OptIn(ExperimentalComposeUiApi::class)

package com.eggfine.flymex

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.toPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.awaitCancellation

/**
 * SystemLockView: a short code of digits, shown as discs that fill up. It brings its own [pad]. Without that a touch opens the keyboard
 * of the system. An [error] takes the place of the [title] and shakes. It should be null again before it can shake once more.
 * The [value] has to follow [onValueChange] at once, as it does with a state.
 */
@Composable
fun FlymeCodeInput(
    title: String, value: String, length: Int = 6, error: String? = null, pad: Boolean = true, enabled: Boolean = true,
    modifier: Modifier = Modifier, onFull: (String) -> Unit = {}, onValueChange: (String) -> Unit
) {
    val c = LocalFlymeColors.current
    val shake = remember { Animatable(0f) }
    LaunchedEffect(error) { if (error != null) shake.animateTo(0f, Shake) else shake.snapTo(0f) }
    // Several keys may come before the next frame. There the app has answered, and what it gives counts, also when it is what it was.
    var typed by remember { mutableStateOf(value) }
    if (typed != value) SideEffect { typed = value }
    fun enter(text: String) {
        val next = text.filter { it in '0'..'9' }.take(length)
        if (next == typed) return
        typed = next
        onValueChange(next)
        if (next.length == length) onFull(next)
    }
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        FlymeText(error ?: title, c.primaryText, 20.sp, 26.sp,
            Modifier.padding(horizontal = 24.dp).graphicsLayer { translationX = shake.value.dp.toPx() }
                .semantics { if (error != null) liveRegion = LiveRegionMode.Polite }, FontWeight.Medium, align = TextAlign.Center)
        // Digits run from left to right in every language
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            if (pad) {
                // A keyboard with keys still writes into it, the one on the screen stays away
                InterceptPlatformTextInput({ _, _ -> awaitCancellation() }) { Discs(title, value, length, error, enabled) { enter(it) } }
                Pad(Modifier.padding(top = 21.dp), enabled, value.isNotEmpty(), { enter(typed + it) }, { enter(typed.dropLast(1)) }, { enter("") })
            } else Discs(title, value, length, error, enabled) { enter(it) }
        }
    }
}

@Composable
private fun Discs(title: String, value: String, length: Int, error: String?, enabled: Boolean, onEnter: (String) -> Unit) {
    val full = LocalFlymeColors.current.secondaryText
    val empty = LocalFlymeTones.current.mark
    BasicTextField(
        TextFieldValue(value, TextRange(value.length)), { onEnter(it.text) },
        Modifier.semantics {
            contentDescription = title
            if (error != null) error(error)
        }, enabled, singleLine = true, visualTransformation = PasswordVisualTransformation(), cursorBrush = SolidColor(Color.Transparent),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        decorationBox = { input ->
            Box(Modifier.padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(1.dp).alpha(0f)) { input() }
                Canvas(Modifier.size(20.dp * length, 20.dp).alpha(if (enabled) 1f else .4f)) {
                    repeat(length) { drawCircle(if (it < value.length) full else empty, 5.dp.toPx(), Offset((it + .5f) * 20.dp.toPx(), center.y)) }
                }
            }
        }
    )
}

/** LockDigitView with the key that takes back a digit. A long touch on that one takes back all of them. */
@Composable
private fun Pad(modifier: Modifier, enabled: Boolean, filled: Boolean, onDigit: (Char) -> Unit, onDelete: () -> Unit, onClear: () -> Unit) {
    val c = LocalFlymeColors.current
    val tones = LocalFlymeTones.current
    val delete = LocalFlymeTexts.current.delete
    val haptics = LocalHapticFeedback.current
    Column(modifier.widthIn(max = 324.dp)) {
        for (row in listOf("123", "456", "789", " 0<")) Row(Modifier.fillMaxWidth().height(115.dp), verticalAlignment = Alignment.CenterVertically) {
            for (key in row) Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                if (key == '<') Canvas(Modifier.flymeIconLayer().combinedClickable(remember { MutableInteractionSource() }, FlymeIconPress, enabled && filled,
                    role = Role.Button, onLongClick = onClear, onClick = onDelete).semantics { contentDescription = delete }
                    .size(74.dp, 56.dp)) {
                    val at = center - Offset(17.dp.toPx(), 12.dp.toPx())
                    scale(density, Offset.Zero) {
                        drawContext.transform.translate(at.x / density, at.y / density)
                        drawPath(KeyGround.toPath(), tones.track)
                        drawPath(KeyCross.toPath(), if (enabled) c.secondaryText else tones.hint)
                    }
                } else if (key != ' ') Box(Modifier.size(72.dp).clip(CircleShape).background(tones.track)
                    .clickable(enabled, role = Role.Button) {
                        haptics.performHapticFeedback(HapticFeedbackType.VirtualKey)
                        onDigit(key)
                    }, contentAlignment = Alignment.Center) {
                    FlymeText("$key", if (enabled) c.primaryText else tones.hint, 26.sp, 34.sp)
                }
            }
        }
    }
}

private val KeyGround = PathBuilder().apply { area(3f, 0f, 12f, 10.5f, 0f, 34f, 0f, 34f, 24f, 10.5f, 24f) }.nodes
private val KeyCross = PathBuilder().apply { line(2f, 16.5f, 7.5f, 25.5f, 16.5f); line(2f, 16.5f, 16.5f, 25.5f, 7.5f) }.nodes

private val Swing = CubicBezierEasing(.37f, 0f, .63f, 1f)

/** To one side and back, less far each time. In dp. */
private val Shake = keyframes {
    durationMillis = 417
    0f at 0 using Swing
    7.6f at 126 using Swing
    -4.4f at 197 using Swing
    2.8f at 265 using Swing
}
