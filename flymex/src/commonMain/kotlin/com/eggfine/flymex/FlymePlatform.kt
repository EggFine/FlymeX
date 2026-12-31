package com.eggfine.flymex

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalAccessorScope
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.window.PopupProperties

/** A dialog over the whole window, with neither dim nor motion. The icons of the system bars suit what is [onDark]. */
@Composable
internal expect fun FlymeDialog(onDismiss: () -> Unit, onDark: Boolean, content: @Composable () -> Unit)

/** The light touch of a turning wheel, for which Compose has no type of its own. */
@Composable
internal expect fun rememberClockTick(): () -> Unit

/** A short message above everything, where the system has such a thing. One that is `done` comes with a tick. */
@Composable
internal expect fun rememberSystemToast(): (text: String, done: Boolean) -> Unit

/** Replaces what the platform would show in a look of its own. */
@Composable
internal expect fun FlymePlatformLook(content: @Composable () -> Unit)

/** The window of what reads this. A menu for it has to open there, otherwise a dialog would cover it. */
internal expect fun CompositionLocalAccessorScope.textWindow(): Any?

/** Popups in [content] open in this window, for as long as it is there. */
@Composable
internal expect fun InTextWindow(window: Any?, content: @Composable () -> Unit)

/** Where a popup in [window] has to go for the place of [rect] in [from]. */
internal expect fun placeInWindow(window: Any?, from: LayoutCoordinates, rect: Rect): Rect

/** Finds the letter from A to Z that a name stands at, for Chinese by its pinyin. Making one takes a while. */
internal expect fun letterIndex(): (String) -> Char?

/** Android 8 draws every shadow in black and leaves out how faint it was asked to be. */
internal expect val shadowsHaveColor: Boolean

/** For a popup whose place counts from the edge of the window and keeps clear of the system bars by itself. */
internal expect fun wholeWindowPopup(focusable: Boolean, clippingEnabled: Boolean = true): PopupProperties
