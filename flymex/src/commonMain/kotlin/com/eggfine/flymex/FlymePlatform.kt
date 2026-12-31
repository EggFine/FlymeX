package com.eggfine.flymex

import androidx.compose.runtime.Composable

/** A dialog over the whole window, with neither dim nor motion. The icons of the system bars suit what is [onDark]. */
@Composable
internal expect fun FlymeDialog(onDismiss: () -> Unit, onDark: Boolean, content: @Composable () -> Unit)

/** The light touch of a turning wheel, for which Compose has no type of its own. */
@Composable
internal expect fun rememberClockTick(): () -> Unit

/** The short message of the system, where it has one. */
@Composable
internal expect fun rememberSystemToast(): (String) -> Unit

/** Finds the letter from A to Z that a name stands at, for Chinese by its pinyin. Making one takes a while. */
internal expect fun letterIndex(): (String) -> Char?
