package com.eggfine.flymex

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.min
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The LitePopup of Flyme Settings: a control title bar over an indexed list, rounded at the top. A pull at the
 * top of the list or on the title takes the window along.
 */
@Composable
fun FlymePickerWindow(show: Boolean, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val tones = LocalFlymeTones.current
    val scope = rememberCoroutineScope()
    val away = remember { Animatable(1f) }
    val shade = remember { Animatable(0f) }
    var height by remember { mutableIntStateOf(1) }
    val limit = with(LocalDensity.current) { 60.dp.toPx() }
    val flick = with(LocalDensity.current) { 50.dp.toPx() }
    val close by rememberUpdatedState(onDismiss)
    // Only a finger takes the window along. After the wheel of a mouse nothing would bring it back.
    val held = remember { booleanArrayOf(false) }
    val pull = remember(limit) {
        object : NestedScrollConnection {
            fun move(y: Float) { scope.launch { away.snapTo((away.value + y / height).coerceAtLeast(0f)) } }
            // A flick decides by its direction alone, a slow release by the way it has gone
            fun settle(speed: Float) {
                if (if (abs(speed) > flick) speed > 0f else away.value * height > limit) close()
                else scope.launch { away.animateTo(0f, spring(.98f, 300f)) }
            }
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!held[0] || source != NestedScrollSource.UserInput || available.y >= 0f || away.value <= 0f) return Offset.Zero
                val back = available.y.coerceAtLeast(-away.value * height)
                move(back)
                return Offset(0f, back)
            }
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (!held[0] || source != NestedScrollSource.UserInput || available.y <= 0f) return Offset.Zero
                move(available.y)
                return Offset(0f, available.y)
            }
            override suspend fun onPreFling(available: Velocity): Velocity {
                if (away.value <= 0f) return Velocity.Zero
                settle(available.y)
                return available
            }
        }
    }
    FlymeWindow(show, onDismiss,
        enter = {
            coroutineScope {
                launch { shade.animateTo(1f, tween(100, easing = ShadeCurve)) }
                away.animateTo(0f, spring(.88f, 340f))
            }
        },
        leave = {
            coroutineScope {
                launch { shade.animateTo(0f, tween(300, easing = ShadeCurve)) }
                away.animateTo(1f, spring(.93f, 400f, .002f))
            }
        }
    ) {
        FlymeScrim(tones.pickerDim, { shade.value }, onDismiss)
        Box(Modifier.fillMaxSize().statusBarsPadding().padding(top = 16.dp), contentAlignment = Alignment.BottomCenter) {
            Column(
                Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .widthIn(max = 580.dp).fillMaxSize().onSizeChanged { height = it.height.coerceAtLeast(1) }
                    .graphicsLayer { translationY = size.height * away.value }
                    .background(tones.picker, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .nestedScroll(pull)
                    .draggable(rememberDraggableState { pull.move(it) }, Orientation.Vertical, onDragStopped = { pull.settle(it) })
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) held[0] = awaitPointerEvent(PointerEventPass.Initial).changes.any { it.pressed || it.previousPressed }
                        }
                    }.navigationBarsPadding().imePadding(),
                content = content
            )
        }
    }
}

private val ShadeCurve = CubicBezierEasing(.33f, 0f, .67f, 1f)

/** Something to pick, known by its [key], which a search finds as well. It is [showsKey] below the name when needed or asked for. */
@Immutable
data class FlymePickerItem(val key: String, val label: String, val showsKey: Boolean = false)

private data class Group(val name: String, val items: List<FlymePickerItem>)

private fun group(items: List<FlymePickerItem>, current: List<String>): List<Group> {
    val letter = letterIndex()
    val pinned = current.toSet()
    return items.groupBy { if (it.key in pinned) "★" else letter(it.label)?.toString() ?: "#" }
        .map { Group(it.key, it.value) }.sortedBy { when (it.name) { "★" -> 0; "#" -> 99; else -> it.name[0].code } }
}

/**
 * What belongs into a [FlymePickerWindow]: a searchable list by letters, in which the [initial] choice comes first.
 * Chinese names stand at the first letter of their pinyin. [foot] follows after the last one and gets what is chosen by then.
 */
@Composable
fun ColumnScope.FlymePicker(
    title: String, items: List<FlymePickerItem>, initial: List<String>, loading: Boolean = false, multiple: Boolean = false,
    onCancel: () -> Unit, onConfirm: (List<String>) -> Unit, icon: @Composable (key: String) -> Unit = {},
    foot: (@Composable (chosen: List<String>) -> Unit)? = null
) {
    val texts = LocalFlymeTexts.current
    val c = LocalFlymeColors.current
    val focus = LocalFocusManager.current
    var selected by remember { mutableStateOf(initial) }
    var query by remember { mutableStateOf("") }
    val list = rememberLazyListState()
    val grouped by produceState<List<Group>?>(null, items, loading) {
        if (!loading) value = withContext(Dispatchers.Default) { group(items, initial) }
    }
    val filtered = remember(grouped, query) {
        val key = query.trim()
        if (key.isEmpty()) grouped.orEmpty() else grouped.orEmpty().mapNotNull { group ->
            val hits = group.items.filter { it.label.contains(key, true) || it.key.contains(key, true) }
            if (hits.isEmpty()) null else Group(group.name, hits)
        }
    }
    val duplicates = remember(items) { items.groupingBy { it.label }.eachCount().filterValues { it > 1 }.keys }
    LaunchedEffect(query) { list.scrollToItem(0) }
    val tones = LocalFlymeTones.current
    FlymePickerBar(if (multiple && selected.isNotEmpty()) texts.selected(selected.size) else title,
        onCancel, multiple || selected.isNotEmpty() || initial.isNotEmpty()) { onConfirm(selected) }
    FlymeSearchField(query, { query = it }, { focus.clearFocus() })
    val rail = query.isBlank() && filtered.size > 1
    // Settled here together with the groups. The list itself would notice a moment earlier, show the foot alone and then stay at it.
    val ready = !loading && grouped != null
    Box(Modifier.fillMaxWidth().weight(1f)) {
        LazyColumn(state = list, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 64.dp)) {
            filtered.forEach { group ->
                item(key = "letter:${group.name}") {
                    Box(Modifier.padding(start = 16.dp, top = 16.dp, bottom = 16.dp)
                        .size(18.dp).background(tones.mark, CircleShape), contentAlignment = Alignment.Center) {
                        FlymeText(group.name, Color.White, 11.sp, 13.sp)
                    }
                }
                items(group.items, key = { "item:${it.key}" }) { item ->
                    val key = item.key
                    val checked = key in selected
                    val choose = {
                        selected = when {
                            checked -> selected - key
                            multiple -> selected + key
                            else -> listOf(key)
                        }
                    }
                    val interaction = if (multiple) Modifier.toggleable(checked, role = Role.Checkbox) { choose() }
                        else Modifier.selectable(checked, role = Role.RadioButton, onClick = choose)
                    Row(Modifier.fillMaxWidth().heightIn(min = 74.dp).then(interaction)
                        .padding(start = 16.dp, end = 28.dp, top = 16.dp, bottom = 16.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        icon(key)
                        Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
                            FlymeText(item.label, c.primaryText, 16.sp, 21.sp, weight = FontWeight.Medium, maxLines = 1)
                            if (item.showsKey || item.label in duplicates || query.isNotBlank()) {
                                FlymeText(key, c.secondaryText, 12.sp, 24.sp, maxLines = 1)
                            }
                        }
                        if (multiple) FlymeCheck(checked)
                        else Box(Modifier.size(24.dp)) { if (checked) FlymeIcon(FlymeIcons.Chosen, null, c.accent) }
                    }
                }
            }
            if (foot != null && ready) item(key = "foot") { foot(selected) }
        }
        if (!ready) FlymeLoading(Modifier.align(Alignment.Center))
        else if (filtered.isEmpty()) BoxWithConstraints(Modifier.matchParentSize()) {
            FlymeText(texts.nothingFound, c.primaryText, 16.sp, 21.sp,
                Modifier.align(Alignment.TopCenter).padding(top = maxHeight * .48f).widthIn(max = 256.dp),
                FontWeight.Medium, align = TextAlign.Center)
        }
        if (rail) AlphabetRail(filtered, list)
    }
}

/** The control title bar of a LitePopup. */
@Composable
fun FlymePickerBar(
    title: String, onCancel: () -> Unit, enabled: Boolean = true, ok: String = LocalFlymeTexts.current.ok, onConfirm: () -> Unit
) {
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        PickerBarText(LocalFlymeTexts.current.cancel, true, onCancel)
        FlymeText(title, LocalFlymeColors.current.primaryText, 20.sp, 26.sp, Modifier.weight(1f).padding(horizontal = 6.dp).semantics { heading() },
            FontWeight.Medium, maxLines = 2, align = TextAlign.Center)
        PickerBarText(ok, enabled, onConfirm)
    }
}

@Composable
private fun PickerBarText(text: String, enabled: Boolean, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val hold by rememberFlymeHold(source)
    FlymeText(text, if (enabled) LocalFlymeColors.current.accent else LocalFlymeTones.current.hint, 17.sp, 22.sp,
        Modifier.graphicsLayer { alpha = 1f - .4f * hold; scaleX = 1f - .05f * hold; scaleY = scaleX }
            .clickable(source, null, enabled, role = Role.Button, onClick = onClick).padding(horizontal = 12.dp, vertical = 14.dp),
        FontWeight.Medium)
}

/** mc_search_layout: a 38 dp field in a 64 dp strip. */
@Composable
fun FlymeSearchField(query: String, onQueryChange: (String) -> Unit, onSearch: () -> Unit) {
    val c = LocalFlymeColors.current
    val tones = LocalFlymeTones.current
    Box(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 20.dp), contentAlignment = Alignment.Center) {
        Row(Modifier.fillMaxWidth().heightIn(min = 38.dp).background(tones.track, RoundedCornerShape(8.dp))
            .padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            FlymeIcon(FlymeIcons.Search, null, tones.strong, Modifier.size(16.dp))
            Spacer(Modifier.width(7.dp))
            BasicTextField(query, onQueryChange, Modifier.weight(1f).padding(vertical = 8.dp),
                textStyle = TextStyle(color = c.primaryText, fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Medium),
                singleLine = true, cursorBrush = SolidColor(c.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search, autoCorrectEnabled = false),
                keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                decorationBox = { field ->
                    Box {
                        if (query.isEmpty()) FlymeText(LocalFlymeTexts.current.search, tones.strong, 15.sp, 21.sp, weight = FontWeight.Medium, maxLines = 1)
                        field()
                    }
                })
            if (query.isEmpty()) Spacer(Modifier.width(31.dp))
            else Box(Modifier.size(34.dp, 38.dp).flymeIconLayer().clickable(remember { MutableInteractionSource() }, FlymeHalfPress, role = Role.Button) { onQueryChange("") },
                contentAlignment = Alignment.Center) {
                FlymeIcon(FlymeIcons.Clear, LocalFlymeTexts.current.clear, Color.White,
                    Modifier.size(14.7.dp).background(Color(0x594D4D4D), CircleShape).padding(2.2.dp))
            }
        }
    }
}

/** Letters at the edge. While they are touched the letter under the finger shows large beside them. */
@Composable
private fun BoxScope.AlphabetRail(groups: List<Group>, list: LazyListState) {
    val c = LocalFlymeColors.current
    val tones = LocalFlymeTones.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val starts = remember(groups) { groups.runningFold(0) { n, group -> n + group.items.size + 1 }.dropLast(1) }
    val first by remember(starts) { derivedStateOf { starts.indexOfLast { it <= list.firstVisibleItemIndex } } }
    var chosen by remember(starts) { mutableIntStateOf(-1) }
    var held by remember { mutableStateOf(false) }
    var bubble by remember { mutableStateOf(false) }
    var finger by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(held) {
        if (!held) delay(50)
        bubble = held
    }
    val ink by animateColorAsState(if (held) c.primaryText else tones.strong, tween(if (held) 150 else 250, easing = ShadeCurve), label = "letters")
    // A group near the end of the list may never reach the top, so the touched letter counts until the list moves again.
    LaunchedEffect(list, starts) { snapshotFlow { list.isScrollInProgress }.collect { if (it && !held) chosen = -1 } }
    val active = if (chosen in starts.indices) chosen else first
    Column(Modifier.align(Alignment.CenterEnd).width(25.dp).heightIn(max = (16 * groups.size).dp).pointerInput(starts) {
        awaitEachGesture {
            val down = awaitFirstDown()
            down.consume()
            var last = -1
            fun jump(y: Float) {
                finger = y.coerceIn(0f, size.height.toFloat())
                val index = (y * starts.size / size.height.coerceAtLeast(1)).toInt().coerceIn(starts.indices)
                if (index != last) {
                    last = index
                    chosen = index
                    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    scope.launch { list.scrollToItem(starts[index]) }
                }
            }
            held = true
            jump(down.position.y)
            while (true) {
                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                change.consume()
                if (!change.pressed) break
                jump(change.position.y)
            }
            held = false
        }
    }, horizontalAlignment = Alignment.CenterHorizontally) {
        groups.forEachIndexed { i, group ->
            Box(Modifier.weight(1f).fillMaxWidth()
                .drawBehind { if (i == active) drawCircle(tones.strong, min(7.dp.toPx(), size.height / 2)) },
                contentAlignment = Alignment.Center) {
                FlymeText(group.name, if (i == active) Color.White else ink, 12.dp.asText(), 14.dp.asText())
            }
        }
    }
    if (bubble && active in groups.indices) BoxWithConstraints(Modifier.matchParentSize()) {
        val rail = min((16 * groups.size).toFloat(), maxHeight.value).dp
        Box(Modifier.align(Alignment.TopEnd).padding(end = 69.dp)
            .graphicsLayer { translationY = ((maxHeight - rail) / 2).toPx() + (finger - 29.5.dp.toPx()).coerceIn(0f, (rail - 59.dp).toPx().coerceAtLeast(0f)) }
            .size(59.dp).background(Color(0xFFCCCCCC), CircleShape), contentAlignment = Alignment.Center) {
            FlymeText(groups[active].name, Color.White, 32.5.dp.asText(), 38.dp.asText())
        }
    }
}

/** Letters inside fixed shapes do not follow the font size of the phone. */
@Composable
internal fun Dp.asText() = with(LocalDensity.current) { toSp() }

/** The shape of icons on the Flyme desktop: a radius of 20 percent, with continuous tangent transitions at each corner. */
val FlymeIconShape: Shape = object : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = size.minDimension * .2f
        val path = Path()
        fun corner(x: Float, y: Float, dx: Float, dy: Float) {
            fun point(u: Float, v: Float) = Offset(x + r * (u * dx - v * dy), y + r * (v * dx + u * dy))
            val a = point(0f, 1.2f)
            val b = point(0f, .73205f)
            val d = point(.1166f, .4692f)
            val mid = point(.29289f, .29289f)
            val e = point(.4692f, .1166f)
            val f = point(.73205f, 0f)
            val g = point(1.2f, 0f)
            if (path.isEmpty) path.moveTo(a.x, a.y) else path.lineTo(a.x, a.y)
            path.cubicTo(b.x, b.y, d.x, d.y, mid.x, mid.y)
            path.cubicTo(e.x, e.y, f.x, f.y, g.x, g.y)
        }
        corner(0f, 0f, 1f, 0f)
        corner(size.width, 0f, 0f, 1f)
        corner(size.width, size.height, -1f, 0f)
        corner(0f, size.height, 0f, -1f)
        path.close()
        return Outline.Generic(path)
    }
}
