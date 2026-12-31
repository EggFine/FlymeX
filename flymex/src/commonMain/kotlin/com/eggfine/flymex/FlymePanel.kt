package com.eggfine.flymex

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.first

/** Dialog buttons carry their weight in the text. The fill stays a faint tone, also for the main one, which is [primary]. */
@Composable
fun FlymePanelButton(
    text: String, onClick: () -> Unit, modifier: Modifier = Modifier,
    primary: Boolean = false, destructive: Boolean = false, enabled: Boolean = true
) {
    val accent = LocalFlymeColors.current.accent
    // Stays as bright in the dark, unlike the error tone
    val ink = if (destructive) Color.Red else accent
    val background = if (destructive) Color(0x08FF0000) else if (primary) accent.copy(.05f) else LocalFlymeTones.current.button
    val source = remember { MutableInteractionSource() }
    val hold by rememberFlymeHold(source)
    Box(modifier.heightIn(min = 48.dp).graphicsLayer { scaleX = 1f - .05f * hold; scaleY = scaleX }
        .clip(RoundedCornerShape(8.dp)).background(background)
        .clickable(source, LocalIndication.current, enabled, role = Role.Button, onClick = onClick)
        .padding(horizontal = 18.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
        FlymeText(text, if (enabled) ink else ink.copy(.25f), 17.sp, 22.sp, weight = FontWeight.Medium, align = TextAlign.Center)
    }
}

/** The two answers at the foot of a panel. */
@Composable
internal fun FlymeAnswers(top: Dp, onCancel: () -> Unit, onConfirm: () -> Unit) {
    val texts = LocalFlymeTexts.current
    Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(top = top), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        FlymePanelButton(texts.cancel, onCancel, Modifier.weight(1f))
        FlymePanelButton(texts.ok, onConfirm, Modifier.weight(1f), primary = true)
    }
}

/** MzEditInputView: a filled field that looks the same with and without the cursor. An [error] shows below it. */
@Composable
fun FlymePanelInput(
    value: TextFieldValue, onValueChange: (TextFieldValue) -> Unit, placeholder: String = "",
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default, keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = true, modifier: Modifier = Modifier, error: String? = null
) {
    val c = LocalFlymeColors.current
    val tones = LocalFlymeTones.current
    val shape = RoundedCornerShape(8.dp)
    Column {
        BasicTextField(
            value, onValueChange, modifier.fillMaxWidth().heightIn(min = 52.dp).background(tones.track, shape)
                .border(1.dp, if (error == null) Color.Transparent else tones.error, shape).padding(horizontal = 12.dp, vertical = 15.dp),
            singleLine = singleLine, textStyle = TextStyle(fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Medium, color = c.primaryText),
            cursorBrush = SolidColor(c.accent), keyboardOptions = keyboardOptions, keyboardActions = keyboardActions,
            decorationBox = { input ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.text.isEmpty()) FlymeText(placeholder, tones.hint, 15.sp, 21.sp, weight = FontWeight.Medium)
                    input()
                }
            }
        )
        AnimatedVisibility(error != null, enter = fadeIn(tween(300)), exit = fadeOut(tween(300))) {
            FlymeText(error.orEmpty(), Color.Red, 12.sp, 17.sp, Modifier.padding(start = 12.dp, top = 3.dp))
        }
    }
}

private val SheetIn = CubicBezierEasing(.25f, .24f, .19f, .99f)
private val SheetOut = CubicBezierEasing(.33f, 0f, .67f, 1f)

/** Dialog text stands in the middle while it fits on one line and starts at the edge otherwise. */
@Composable
fun FlymeDialogText(
    text: String, modifier: Modifier = Modifier, color: Color = LocalFlymeColors.current.secondaryText,
    size: TextUnit = 15.sp, lineHeight: TextUnit = 23.sp, weight: FontWeight = FontWeight.Normal
) {
    var single by remember(text) { mutableStateOf(true) }
    FlymeText(text, color, size, lineHeight, modifier.fillMaxWidth(), weight,
        align = if (single) TextAlign.Center else TextAlign.Start) { single = it.lineCount <= 1 }
}

/**
 * The alert of Flyme: a floating panel at the foot of the screen. Tall panels take a little longer to arrive.
 * [gap] lies between the title and the content, [foot] below the content. With [toasts], messages of the page show above it.
 * What may outgrow a low screen should scroll and take `Modifier.weight(1f, fill = false)`, so that the buttons below it stay.
 */
@Composable
fun FlymeSheet(
    show: Boolean, title: String, onDismiss: () -> Unit, gap: Dp = 24.dp, foot: Dp = 24.dp, toasts: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) = FlymePanel(show, onDismiss, foot, toasts) {
    FlymeDialogText(title, Modifier.padding(start = 24.dp, end = 24.dp, top = 38.dp, bottom = gap).semantics { heading() },
        LocalFlymeColors.current.primaryText, 19.sp, 25.sp, FontWeight.Medium)
    content()
}

/** The panel alone, for a title of another kind. */
@Composable
private fun FlymePanel(show: Boolean, onDismiss: () -> Unit, foot: Dp, toasts: Boolean, content: @Composable ColumnScope.() -> Unit) {
    val c = LocalFlymeColors.current
    val dim = LocalFlymeTones.current.dim
    val away = remember { Animatable(1f) }
    var height by remember { mutableIntStateOf(0) }
    val screen = LocalWindowInfo.current.containerSize.height
    fun time(shortest: Int) = shortest + if (height < screen * .33f) 0 else if (height < screen * .65f) 50 else 100
    FlymeWindow(show, onDismiss,
        enter = {
            snapshotFlow { height }.first { it > 0 }
            away.animateTo(0f, tween(time(250), easing = SheetIn))
        },
        leave = { away.animateTo(1.5f, tween(time(200), easing = SheetOut)) }, toasts = toasts
    ) {
        FlymeScrim(dim, { 1f - away.value }, onDismiss)
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding().imePadding(), contentAlignment = Alignment.BottomCenter) {
            val rest = WindowInsets.safeDrawing.getBottom(LocalDensity.current)
            Column(
                Modifier.widthIn(max = 520.dp).fillMaxWidth().heightIn(max = maxHeight * .92f)
                    .graphicsLayer { translationY = (size.height + rest) * away.value }
                    .padding(horizontal = 18.dp).padding(bottom = 18.dp)
                    .onSizeChanged { height = it.height }
                    .clip(RoundedCornerShape(16.dp)).background(c.cardSurface).pointerInput(Unit) {}.padding(bottom = foot), content = content
            )
        }
    }
}

/**
 * MzListPreferenceDialogFragmentCompat: a touch on a line settles the choice, the foot of the panel leaves it as it was.
 * With [again], a touch on the line that is chosen already counts as well.
 */
@Composable
fun FlymeChoiceSheet(
    show: Boolean, title: String, options: List<String>, selected: Int, onDismiss: () -> Unit, again: Boolean = false, onSelect: (Int) -> Unit
) = FlymeSheet(show, title, onDismiss, gap = 22.dp, foot = 0.dp) {
    val c = LocalFlymeColors.current
    LazyColumn(Modifier.weight(1f, fill = false).selectableGroup(), rememberLazyListState((selected - 3).coerceAtLeast(0)),
        PaddingValues(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        items(options.size) { i ->
            val checked = i == selected
            val ink = if (checked) c.accent else c.primaryText
            Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).clip(RoundedCornerShape(6.dp))
                .background(if (checked) Color(0x0D1368FB) else Color.Transparent)
                .selectable(checked, role = Role.RadioButton) {
                    if (!checked || again) onSelect(i)
                    onDismiss()
                }.padding(horizontal = 21.dp),
                verticalAlignment = Alignment.CenterVertically) {
                FlymeText(options[i], ink, 17.sp, 23.sp, Modifier.weight(1f))
                Box(Modifier.size(24.dp)) { if (checked) FlymeIcon(FlymeIcons.Chosen, null, ink) }
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    FootLine()
    FlymeFootAction(LocalFlymeTexts.current.cancel, onDismiss)
}

/** ShowAtBottomAlertDialog: lines that act at a touch, all in the middle below a small title, with the same foot as a choice. */
@Composable
fun FlymeActionSheet(show: Boolean, title: String, actions: List<FlymeMenuItem>, onDismiss: () -> Unit) =
    FlymePanel(show, onDismiss, foot = 0.dp, toasts = false) {
        FlymeDialogText(title, Modifier.padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 12.dp).semantics { heading() })
        LazyColumn(Modifier.weight(1f, fill = false)) {
            items(actions.size) { i ->
                val action = actions[i]
                Box(Modifier.fillMaxWidth().heightIn(min = 60.dp).clickable(role = Role.Button) { onDismiss(); action.onClick() }
                    .padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
                    FlymeText(action.text, if (action.destructive) LocalFlymeTones.current.error else LocalFlymeColors.current.accent,
                        17.sp, 23.sp, weight = FontWeight.Medium, align = TextAlign.Center)
                }
            }
        }
        if (actions.size > 1) Spacer(Modifier.height(12.dp))
        FootLine()
        FlymeFootAction(LocalFlymeTexts.current.cancel, onDismiss)
    }

@Composable
private fun FootLine() = Spacer(Modifier.fillMaxWidth().padding(horizontal = 24.dp).height(1.dp).background(LocalFlymeColors.current.divider))

/** Below a list the button spans the whole foot of the panel. */
@Composable
fun FlymeFootAction(text: String, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().heightIn(min = 60.dp).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center) {
        FlymeText(text, LocalFlymeColors.current.accent, 17.sp, 22.sp, weight = FontWeight.Medium, align = TextAlign.Center)
    }
}
