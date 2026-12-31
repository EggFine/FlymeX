package com.eggfine.flymex

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** How much a [FlymeButton] stands out. */
enum class FlymeButtonLook {
    /** Filled with the accent, for the main action. */
    FILLED,
    /** On a pale ground of the accent, for a second one beside it. */
    LIGHT,
    /** Only a line around it. */
    OUTLINE,
    /** Red on grey, for what removes something. */
    DELETE
}

/** MzButton: as wide as its text, and a little smaller while it is held. A [small] one fits into a row. */
@Composable
fun FlymeButton(
    text: String, look: FlymeButtonLook = FlymeButtonLook.FILLED, small: Boolean = false, enabled: Boolean = true,
    modifier: Modifier = Modifier, onClick: () -> Unit
) {
    val accent = LocalFlymeColors.current.accent
    val tones = LocalFlymeTones.current
    val source = remember { MutableInteractionSource() }
    val hold by rememberFlymeHold(source)
    val shape = RoundedCornerShape(if (small) 20.dp else 12.dp)
    val ground = when {
        look == FlymeButtonLook.OUTLINE -> Color.Transparent
        !enabled || look == FlymeButtonLook.DELETE -> tones.track
        look == FlymeButtonLook.LIGHT -> tones.soft
        else -> accent
    }
    val ink = when {
        look == FlymeButtonLook.DELETE -> if (enabled) tones.error else tones.error.copy(.2f)
        !enabled -> tones.offText
        look == FlymeButtonLook.FILLED -> tones.onBrand
        else -> accent
    }
    Box(modifier.widthIn(min = 56.dp).heightIn(min = if (small) 26.dp else 48.dp)
        .graphicsLayer { scaleX = 1f - .05f * hold; scaleY = scaleX }
        .clip(shape).background(ground)
        .then(if (look == FlymeButtonLook.OUTLINE) Modifier.border(1.33.dp, if (enabled) accent else tones.track, shape) else Modifier)
        .clickable(source, FlymePress(tones.pressed), enabled, role = Role.Button, onClick = onClick)
        .padding(horizontal = if (small) 15.dp else 10.dp, vertical = if (small) 4.dp else 12.dp), contentAlignment = Alignment.Center) {
        FlymeText(text, ink, if (small) 13.sp else 17.sp, if (small) 18.sp else 23.sp, weight = FontWeight.Medium,
            maxLines = if (small) 1 else Int.MAX_VALUE, align = TextAlign.Center)
    }
}
