package com.eggfine.flymex

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** PageIndicator: a dot for each of [count] pages that lie side by side. The one of [page], counted from 0, stands out. */
@Composable
fun FlymePageDots(count: Int, page: Int, modifier: Modifier = Modifier) {
    val dark = LocalFlymeColors.current.isDark
    val name = LocalFlymeTexts.current.pageOf(page + 1, count)
    Row(modifier.semantics { contentDescription = name }, Arrangement.spacedBy(10.dp)) {
        for (i in 0 until count) {
            val on = i == page
            val color by animateColorAsState(if (dark) Color(if (on) 0xFFEBEBF5 else 0xFF88888C) else Color(if (on) 0xFF8A8A8E else 0xFFD2D2D2),
                tween(200, easing = SineInOut), label = "dot")
            Canvas(Modifier.size(6.dp)) { drawCircle(color) }
        }
    }
}
