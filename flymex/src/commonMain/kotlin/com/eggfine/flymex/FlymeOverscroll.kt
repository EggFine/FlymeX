package com.eggfine.flymex

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.OverscrollFactory
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

/** SpringAnimationHelper: at its end a list follows the finger ever more slowly, never further than its own length, and springs back. */
internal data class FlymeOverscrollFactory(private val density: Density) : OverscrollFactory {
    override fun createOverscrollEffect(): OverscrollEffect = FlymeOverscroll(with(density) { 50.dp.toPx() })
}

/** One direction in which the content can be pulled. */
private class Pull {
    var room = 0f
    var shift by mutableFloatStateOf(0f)

    /** How far the finger went for it. */
    private val way get() = if (room <= abs(shift)) 0f else shift * room / (room - abs(shift))

    private fun go(way: Float) { shift = if (room <= 0f) 0f else way * room / (room + abs(way)) }

    fun pull(by: Float) = go(way + by)

    /** Takes back what is pulled, before the list itself moves. */
    fun relax(by: Float): Float {
        if (shift == 0f || by == 0f || by.sign == shift.sign) return 0f
        val from = way
        if (abs(by) >= abs(from)) { shift = 0f; return -from }
        go(from + by)
        return by
    }

    suspend fun home(speed: Float) {
        if (shift == 0f && speed == 0f) return
        animate(shift, 0f, speed, spring(.99f, 228f, .5f)) { value, _ -> shift = value }
        shift = 0f
    }
}

/** A speed below [slowest] does not carry the content past its end. */
internal class FlymeOverscroll(private val slowest: Float) : OverscrollEffect {
    private val x = Pull()
    private val y = Pull()
    /** A finger is or was just there. */
    private var held = false
    private var down = false
    private var way: Job? = null
    val shift get() = Offset(x.shift, y.shift)

    override val isInProgress get() = x.shift != 0f || y.shift != 0f

    override fun applyToScroll(delta: Offset, source: NestedScrollSource, performScroll: (Offset) -> Offset): Offset {
        val finger = source == NestedScrollSource.UserInput
        if (finger) way?.cancel()
        val taken = Offset(x.relax(delta.x), y.relax(delta.y))
        val rest = delta - taken
        val used = performScroll(rest)
        // After the wheel of a mouse nothing would bring it back. Less than half a pixel is left over from rounding.
        if (finger && held) {
            val left = rest - used
            if (abs(left.x) > .5f) x.pull(left.x)
            if (abs(left.y) > .5f) y.pull(left.y)
        }
        return taken + used
    }

    override suspend fun applyToFling(velocity: Velocity, performFling: suspend (Velocity) -> Velocity) {
        val pulled = isInProgress
        fun speed(of: Float) = if (pulled || abs(of) < slowest) 0f else of * .5f
        var left = Velocity.Zero
        var whole = false
        try {
            // The fling itself takes back what is pulled the other way, and what surrounds the list has to hear of every one
            left = velocity - performFling(velocity)
            whole = true
        } finally {
            // Also when the app moves the list meanwhile. A finger that stopped it lets go later, with a fling of its own
            if (whole || !down) home(Velocity(speed(left.x), speed(left.y)))
        }
    }

    /** Runs on its own, as whoever moves the list next would end the fling and with it the way back. */
    private fun home(speed: Velocity) {
        way?.cancel()
        if (place.isAttached) way = place.coroutineScope.launch {
            launch { x.home(speed.x) }
            y.home(speed.y)
        }
    }

    private val place = object : Modifier.Node(), LayoutModifierNode, PointerInputModifierNode {
        override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
            val content = measurable.measure(constraints)
            x.room = content.width.toFloat()
            y.room = content.height.toFloat()
            return layout(content.width, content.height) {
                content.placeWithLayer(0, 0) { translationX = x.shift; translationY = y.shift }
            }
        }

        override fun onPointerEvent(pointerEvent: PointerEvent, pass: PointerEventPass, bounds: IntSize) {
            if (pass == PointerEventPass.Initial) {
                down = pointerEvent.changes.any { it.pressed }
                held = down || pointerEvent.changes.any { it.previousPressed }
            }
        }

        override fun onCancelPointerInput() { held = false; down = false }

        override fun onDetach() {
            held = false
            down = false
            x.shift = 0f
            y.shift = 0f
        }
    }

    override val node: DelegatableNode get() = place
}
