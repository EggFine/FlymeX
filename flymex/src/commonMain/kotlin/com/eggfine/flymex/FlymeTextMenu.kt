package com.eggfine.flymex

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.MutatorMutex
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.contextmenu.data.TextContextMenuComponent
import androidx.compose.foundation.text.contextmenu.data.TextContextMenuSession
import androidx.compose.foundation.text.contextmenu.provider.LocalTextContextMenuDropdownProvider
import androidx.compose.foundation.text.contextmenu.provider.LocalTextContextMenuToolbarProvider
import androidx.compose.foundation.text.contextmenu.provider.TextContextMenuDataProvider
import androidx.compose.foundation.text.contextmenu.provider.TextContextMenuProvider
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.neverEqualPolicy
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.CompletableDeferred
import kotlin.math.roundToInt

/** One entry of a menu for text, such as "Copy". */
internal class FlymeTextAction(val label: String, val enabled: Boolean = true, val onClick: () -> Unit)

/** The menus for text that are open, or fading out. Compose tells them where the text is and what can be done with it. */
private class TextMenus {
    class Open(val data: TextContextMenuDataProvider, val window: Any?, val bar: Boolean) : TextContextMenuSession {
        private val end = CompletableDeferred<Unit>()
        var leaving by mutableStateOf(false)

        override fun close() { end.complete(Unit) }
        suspend fun join() = end.await()
    }

    val open = mutableStateListOf<Open>()
    private val one = MutatorMutex()

    fun provider(window: Any?, bar: Boolean) = object : TextContextMenuProvider {
        override suspend fun showTextContextMenu(dataProvider: TextContextMenuDataProvider) {
            one.mutate {
                val menu = Open(dataProvider, window, bar)
                open += menu
                try { menu.join() } finally { menu.leaving = true }
            }
        }
    }
}

/**
 * Gives every text field and every selectable text below it the menus of Flyme: a bar beside what is selected, and a list at
 * the pointer of a mouse. They open in the window of the text, also where that is a dialog.
 * [read] turns what Compose offers for the text into an entry, and gives null for what it does not let others show.
 */
@Composable
internal fun FlymeTextMenus(read: (TextContextMenuComponent, TextContextMenuSession) -> FlymeTextAction?, content: @Composable () -> Unit) {
    val menus = remember { TextMenus() }
    CompositionLocalProvider(
        LocalTextContextMenuToolbarProvider providesComputed { menus.provider(textWindow(), true) },
        LocalTextContextMenuDropdownProvider providesComputed { menus.provider(textWindow(), false) }
    ) {
        content()
        menus.open.forEach { menu -> key(menu) { TextMenu(menu, read) { menus.open -= menu } } }
    }
}

@Composable
private fun TextMenu(menu: TextMenus.Open, read: (TextContextMenuComponent, TextContextMenuSession) -> FlymeTextAction?, gone: () -> Unit) {
    var here by remember { mutableStateOf<LayoutCoordinates?>(null, neverEqualPolicy()) }
    var aside by remember { mutableStateOf<LayoutCoordinates?>(null, neverEqualPolicy()) }
    // The motion of Flyme's own bar is not in its resources. This is a plain fade.
    val fade = remember { Animatable(0f) }
    LaunchedEffect(menu.leaving) {
        if (!menu.leaving) fade.animateTo(1f, tween(150)) else {
            if (menu.bar) fade.animateTo(0f, tween(100))
            gone()
        }
    }
    Box(Modifier.onGloballyPositioned { here = it }) {
        Box(Modifier.offset { IntOffset(1, 0) }.onGloballyPositioned { aside = it })
        if (here == null) return@Box
        InTextWindow(menu.window) {
            fun at(rect: (LayoutCoordinates) -> Rect): Rect? = here?.takeIf { it.isAttached }?.let { placeInWindow(menu.window, it, rect(it)) }
            val actions by remember(menu) { derivedStateOf { menu.data.data().components.mapNotNull { read(it, menu) } } }
            if (actions.isEmpty()) return@InTextWindow
            // A selection that has scrolled out of sight goes on giving its last place, which then is the same from everywhere
            fun away(): Boolean = aside?.takeIf { it.isAttached }?.let { menu.data.contentBounds(it) } == here?.takeIf { it.isAttached }?.let { menu.data.contentBounds(it) }
            if (menu.bar) TextBar(actions, { fade.value }, !menu.leaving) { if (away()) Rect.Zero else at { menu.data.contentBounds(it) } }
            else {
                // Stays where it was opened
                val point = remember(menu) { at { Rect(menu.data.position(it), Size.Zero) } } ?: return@InTextWindow
                FlymeTextList(actions, point, menu::close)
            }
        }
    }
}

/** Room for the shadow around the bar, text_edit_floating_toolbar_margin. Towards the text it is only the gap to it, as touches end here. */
private val BarRoom = 20.dp
private val BarGap = 8.dp
private val BarRow = 44.dp

/**
 * Above the text, below it where that has no room, and over it where nothing has. The size of the window that a popup is told
 * leaves out the system bars and the keyboard, but its places count from the edge of the screen: [top] lies between the two.
 */
internal class BesideText(private val top: Int, private val slack: Int, private val text: () -> Rect?) : PopupPositionProvider {
    var below by mutableStateOf(false)
        private set
    /** Nothing of the text can be seen. */
    var outside by mutableStateOf(false)
        private set
    private var last = Rect.Zero

    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
        val at = (text() ?: last).also { last = it }
        val end = top + windowSize.height
        outside = at.bottom <= top || at.top >= end
        if (outside) return IntOffset(0, top)
        val h = popupContentSize.height
        val above = at.top.roundToInt() - h
        val under = at.bottom.roundToInt()
        // One part of the popup is only shadow. That may reach over the edge.
        below = above + slack < top && under + h - slack <= end
        val x = at.center.x.roundToInt() - popupContentSize.width / 2
        return IntOffset(x.coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0)), if (below) under else above.coerceAtLeast(top - slack))
    }
}

/**
 * floating_popup_container: what does not fit into one line waits behind the three dots.
 * The first and the last entry lie a little further from the edge, as in every bar of this kind.
 */
@Composable
private fun TextBar(actions: List<FlymeTextAction>, alpha: () -> Float, active: Boolean, text: () -> Rect?) {
    val c = LocalFlymeColors.current
    val texts = LocalFlymeTexts.current
    val density = LocalDensity.current
    val safe by rememberUpdatedState(WindowInsets.safeDrawing)
    val top = safe.getTop(density)
    // Not every text tells when it has moved, for example with the page around it
    var seen by remember { mutableStateOf<Rect?>(null) }
    val where by rememberUpdatedState(text)
    LaunchedEffect(Unit) { while (true) withInfiniteAnimationFrameNanos { seen = where() } }
    val stays by rememberUpdatedState(active)
    val place = remember(density, top) {
        BesideText(top, with(density) { BarRoom.roundToPx() }) {
            // Looks again when the text has moved or the keyboard comes. While the bar fades out it stays where it was.
            seen
            safe.getBottom(density)
            if (stays) where() else null
        }
    }
    var fit by remember { mutableIntStateOf(Int.MAX_VALUE) }
    var more by remember(actions.size) { mutableStateOf(false) }
    // Neither takes the focus from the field nor closes at a touch beside it. The field decides about both.
    Popup(place, null, PopupProperties(focusable = false, dismissOnBackPress = false, dismissOnClickOutside = false)) {
        val shape = RoundedCornerShape(10.dp)
        if (!place.outside) Box(Modifier.graphicsLayer { this.alpha = alpha() }
            .padding(start = BarRoom, end = BarRoom, top = if (place.below) BarGap else BarRoom, bottom = if (place.below) BarRoom else BarGap)
            .shadow(15.dp, shape, ambientColor = Color.Black.copy(.35f), spotColor = Color.Black.copy(.35f))
            .clip(shape).background(c.cardSurface).border(.5.dp, c.divider, shape)) {
            if (!more) Layout({
                actions.forEachIndexed { i, action ->
                    TextEntry(action, if (i == 0) 16.5.dp else 11.dp, if (i == actions.lastIndex) 16.5.dp else 11.dp, active)
                }
                BarButton(FlymeIcons.More, texts.more, active) { more = true }
            }, Modifier.widthIn(max = 400.dp)) { parts, room ->
                val loose = room.copy(minWidth = 0, minHeight = 0)
                val dots = parts.last().measure(loose)
                val entries = parts.dropLast(1).map { it.measure(loose) }
                fun fits(room: Int): Int { var w = 0; return entries.takeWhile { w += it.width; w <= room }.size }
                val all = fits(room.maxWidth) == entries.size
                fit = if (all) entries.size else fits(room.maxWidth - dots.width)
                val line = entries.take(fit) + if (all) emptyList() else listOf(dots)
                val height = line.maxOf { it.height }
                layout(room.constrainWidth(line.sumOf { it.width }), height) {
                    var x = 0
                    for (one in line) { one.placeRelative(x, (height - one.height) / 2); x += one.width }
                }
            } else Column(Modifier.width(IntrinsicSize.Max).widthIn(min = 112.dp, max = 280.dp)) {
                // The way back stays beside the text, where the dots were
                val back: @Composable () -> Unit = { BarButton(FlymeIcons.Back, texts.back, active) { more = false } }
                if (place.below) back()
                Column(Modifier.weight(1f, fill = false).heightIn(max = 192.dp).verticalScroll(rememberScrollState())) {
                    actions.drop(fit).forEach { TextEntry(it, 18.dp, 18.dp, active, Modifier.fillMaxWidth(), Alignment.CenterStart) }
                }
                if (!place.below) back()
            }
        }
    }
}

@Composable
private fun TextEntry(action: FlymeTextAction, start: Dp, end: Dp, active: Boolean, modifier: Modifier = Modifier, align: Alignment = Alignment.Center) {
    val ink = if (action.enabled) LocalFlymeColors.current.primaryText else LocalFlymeTones.current.hint
    Box(modifier.widthIn(min = 48.dp).heightIn(min = BarRow).clickable(action.enabled && active, role = Role.Button, onClick = action.onClick)
        .padding(start = start, end = end), contentAlignment = align) {
        FlymeText(action.label, ink, 14.sp, 19.sp, weight = FontWeight.Medium, maxLines = 1, align = TextAlign.Center)
    }
}

@Composable
private fun BarButton(icon: ImageVector, name: String, active: Boolean, onClick: () -> Unit) {
    Box(Modifier.size(48.dp, BarRow).flymeIconLayer().clickable(remember { MutableInteractionSource() }, FlymeIconPress, active, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center) {
        FlymeIcon(icon, name, LocalFlymeColors.current.primaryText, Modifier.height(20.dp).width(if (icon === FlymeIcons.More) 10.dp else 20.dp))
    }
}

/** The list at the pointer of a mouse, in the measures of [FlymeMenu]. [at] is a place in the window. */
@Composable
internal fun FlymeTextList(actions: List<FlymeTextAction>, at: Rect, onDismiss: () -> Unit) {
    val c = LocalFlymeColors.current
    val tones = LocalFlymeTones.current
    val shape = RoundedCornerShape(16.dp)
    val place = remember(at) {
        object : PopupPositionProvider {
            override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
                fun fit(start: Float, end: Float, size: Int, room: Int): Int {
                    val after = end.roundToInt()
                    return (if (after + size <= room) after else start.roundToInt() - size).coerceIn(0, (room - size).coerceAtLeast(0))
                }
                return IntOffset(fit(at.left, at.right, popupContentSize.width, windowSize.width), fit(at.top, at.bottom, popupContentSize.height, windowSize.height))
            }
        }
    }
    val fade = remember { Animatable(0f) }
    LaunchedEffect(Unit) { fade.animateTo(1f, tween(150)) }
    Popup(place, onDismiss, wholeWindowPopup(focusable = true)) {
        Column(Modifier.graphicsLayer { alpha = fade.value }.widthIn(168.dp, 280.dp).width(IntrinsicSize.Max).clip(shape).background(c.cardSurface)
            .border(.5.dp, c.divider, shape).verticalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
            actions.forEach { action ->
                FlymeText(action.label, if (action.enabled) tones.menu else tones.hint, 15.sp, 20.sp,
                    Modifier.fillMaxWidth().clickable(action.enabled, role = Role.Button, onClick = action.onClick)
                        .padding(horizontal = 18.dp, vertical = 12.dp), FontWeight.Medium)
            }
        }
    }
}
