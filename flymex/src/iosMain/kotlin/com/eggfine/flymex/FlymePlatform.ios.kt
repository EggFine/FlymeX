package com.eggfine.flymex

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.UIKit.UISelectionFeedbackGenerator

@Composable
internal actual fun rememberClockTick(): () -> Unit = remember {
    val feedback = UISelectionFeedbackGenerator();
    { feedback.selectionChanged() }
}
