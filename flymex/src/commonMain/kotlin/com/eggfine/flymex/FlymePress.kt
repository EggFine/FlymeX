package com.eggfine.flymex

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.requireLayoutCoordinates
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/** The card a row lies on. The first and the last row reach to its edge when pressed. */
internal class FlymeCard { var place: LayoutCoordinates? = null }

internal val LocalFlymeCard = staticCompositionLocalOf<FlymeCard?> { null }

/** Space of a card above its first and below its last row. */
internal val FlymeCardEdge = 8.dp

private val PressCurve = CubicBezierEasing(.4f, 0f, .58f, 1f)

/** MzPressAnimationDrawable: one flat tone that fades in and out. */
internal data class FlymePress(val color: Color) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = FlatPress(interactionSource, color)
}

private class FlatPress(private val source: InteractionSource, private val color: Color) :
    Modifier.Node(), DrawModifierNode, CompositionLocalConsumerModifierNode {
    private val glow = Animatable(0f)

    override fun onAttach() {
        coroutineScope.launch {
            var arrival: Job? = null
            source.whileHeld { held ->
                val previous = arrival
                arrival = launch {
                    // A short tap still shows the whole tone.
                    if (!held) previous?.join()
                    glow.animateTo(if (held) 1f else 0f, tween(200, easing = PressCurve))
                }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        if (glow.value > 0f) {
            var top = 0f
            var bottom = size.height
            val own = requireLayoutCoordinates()
            val card = currentValueOf(LocalFlymeCard)?.place?.takeIf { it.isAttached }
            if (card != null && card.findRootCoordinates() == own.findRootCoordinates()) {
                val y = card.localPositionOf(own, Offset.Zero).y
                val edge = FlymeCardEdge.toPx() + 1f
                if (y in 0f..edge) top = -y
                if (card.size.height - y - size.height in 0f..edge) bottom = card.size.height - y
            }
            drawRect(color, Offset(0f, top), Size(size.width, bottom - top), alpha = glow.value)
        }
        drawContent()
    }
}

/** MzPressAnimationHelper for icons: a little smaller and paler while held. */
data object FlymeIconPress : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = IconPress(interactionSource, .05f, .4f)
}

/** The small round button that clears a field: half as strong while held. */
internal data object FlymeHalfPress : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = IconPress(interactionSource, 0f, .5f)
}

private class IconPress(private val source: InteractionSource, private val smaller: Float, private val paler: Float) : Modifier.Node(), DrawModifierNode {
    private val hold = Animatable(0f)

    override fun onAttach() {
        coroutineScope.launch {
            source.whileHeld { held -> launch { hold.animateTo(if (held) 1f else 0f, spring(.9f, 250f)) } }
        }
    }

    override fun ContentDrawScope.draw() {
        val h = hold.value
        scale(1f - smaller * h) { this@draw.drawContent() }
        if (h > 0f) drawRect(Color.Black, alpha = (1f - paler * h).coerceIn(0f, 1f), blendMode = BlendMode.DstIn)
    }
}

/** The same spring for parts that also change their own shape. */
@Composable
fun rememberFlymeHold(source: InteractionSource): State<Float> {
    val held by source.collectIsPressedAsState()
    return animateFloatAsState(if (held) 1f else 0f, spring(.9f, 250f), label = "hold")
}

/** An icon needs its own layer, otherwise its paler state would reach what lies below. */
internal fun Modifier.flymeIconLayer() = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }

/**
 * As in Flyme only a press counts, neither what is chosen nor a mouse that rests here. The focus shows where the arrow keys
 * have led, as nothing else would tell. One that comes with a touch or a click does not, on a desktop that may be a little
 * before or after the press.
 */
private suspend fun InteractionSource.whileHeld(change: (Boolean) -> Unit) {
    val presses = HashSet<Interaction>()
    var mice = 0
    var focus: Interaction? = null
    var focused: TimeMark? = null
    var pressed: TimeMark? = null
    var before = false
    fun TimeMark?.justNow() = this != null && elapsedNow() < 300.milliseconds
    interactions.collect { event ->
        when (event) {
            is PressInteraction.Press -> {
                presses += event
                if (mice > 0 || focused.justNow()) focus = null
            }
            is PressInteraction.Release -> { presses -= event.press; pressed = TimeSource.Monotonic.markNow() }
            is PressInteraction.Cancel -> { presses -= event.press; pressed = TimeSource.Monotonic.markNow() }
            is FocusInteraction.Focus -> if (mice == 0 && presses.isEmpty() && !pressed.justNow()) {
                focus = event
                focused = TimeSource.Monotonic.markNow()
            }
            is FocusInteraction.Unfocus -> focus = null
            is HoverInteraction.Enter -> mice++
            is HoverInteraction.Exit -> mice--
        }
        val held = presses.isNotEmpty() || focus != null
        if (held != before) change(held)
        before = held
    }
}
