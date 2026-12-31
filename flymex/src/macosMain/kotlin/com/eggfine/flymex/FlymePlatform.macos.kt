package com.eggfine.flymex

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
internal actual fun rememberClockTick(): () -> Unit = remember { {} }
