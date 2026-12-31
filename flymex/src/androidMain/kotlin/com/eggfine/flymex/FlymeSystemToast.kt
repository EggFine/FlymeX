package com.eggfine.flymex

import android.content.Context
import android.graphics.Canvas
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.toPath
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.findViewTreeLifecycleOwner
import kotlin.math.roundToInt

/**
 * The message of a page without its page: a toast with a look of its own, so that it stays when the page closes and lies above
 * dialogs. Android 11 and later show such a toast only for an app that is in front, any other gets the plain one.
 */
@Composable
internal actual fun rememberSystemToast(): (String, Boolean) -> Unit {
    val view = LocalView.current
    val colors = LocalFlymeColors.current
    val tones = LocalFlymeTones.current
    return remember(view, colors, tones) {
        { text, done ->
            val context = view.context.applicationContext
            val length = if (text.length > 24) Toast.LENGTH_LONG else Toast.LENGTH_SHORT
            // Below a question for a permission the page can still be seen, but is not in front
            if (view.findViewTreeLifecycleOwner()?.lifecycle?.currentState == Lifecycle.State.RESUMED) Toast(context).run {
                // The colours are those of the page, but the size of the text follows the phone
                @Suppress("DEPRECATION")
                this.view = toastView(view.context, text, done, colors, tones)
                duration = length
                // The room for the shadow counts as well
                if (done) setGravity(Gravity.CENTER, 0, 0) else setGravity(Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL, 0, context.dp(70f - ROOM))
                show()
            } else Toast.makeText(context, text, length).show()
        }
    }
}

/** For the shadow, as nothing shows outside of the window of a toast. At the sides only what a long text leaves of the screen. */
private const val ROOM = 60f

private fun Context.dp(value: Float) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, resources.displayMetrics).roundToInt()

/** In the measures of FlymeToastHost. */
private fun toastView(context: Context, text: String, done: Boolean, colors: FlymeColors, tones: FlymeTones): View {
    fun dp(value: Float) = context.dp(value)
    val label = TextView(context).apply {
        this.text = text
        setTextColor((if (done || !colors.isDark) colors.primaryText else androidx.compose.ui.graphics.Color.White).toArgb())
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        maxLines = 2
        maxWidth = dp(if (done) 142f else 284f)
        textAlignment = View.TEXT_ALIGNMENT_CENTER
        // More than one line starts at the edge
        if (!done) addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            val align = if (lineCount > 1) View.TEXT_ALIGNMENT_VIEW_START else View.TEXT_ALIGNMENT_CENTER
            if (textAlignment != align) post { textAlignment = align }
        }
    }
    val panel = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        val round = dp(if (done) 16f else 8f).toFloat()
        background = GradientDrawable().apply {
            cornerRadius = round
            setColor(colors.cardSurface.toArgb())
            if (!done) setStroke(dp(.5f).coerceAtLeast(1), colors.divider.toArgb())
        }
        // The background itself asks for no shadow, as its border lets something through
        outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) = outline.setRoundRect(0, 0, view.width, view.height, round)
        }
        // The wide shadow of FlymeToastHost would be cut off where the window of a toast ends
        elevation = dp(12f).toFloat()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) outlineSpotShadowColor = 0xC8000000.toInt()
        minimumWidth = dp(if (done) 144f else 128f)
        if (done) {
            setPadding(dp(16f), dp(24f), dp(16f), dp(24f))
            addView(TickView(context, colors.accent.toArgb(), tones.onBrand.toArgb()), LinearLayout.LayoutParams(dp(30f), dp(30f)).apply { bottomMargin = dp(12f) })
        } else setPadding(dp(18f), dp(12f), dp(18f), dp(12f))
        addView(label, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))
    }
    return FrameLayout(context).apply {
        clipToPadding = false
        clipChildren = false
        panel.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED)
        val side = ((resources.displayMetrics.widthPixels - panel.measuredWidth) / 2).coerceIn(0, dp(ROOM))
        setPadding(side, dp(ROOM), side, dp(ROOM))
        addView(panel, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
    }
}

/** The tick of [FlymeIcons] on its round ground. */
private class TickView(context: Context, private val ground: Int, private val ink: Int) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tick = FlymeIcons.Tick.toPath().asAndroidPath()

    override fun onDraw(canvas: Canvas) {
        val scale = minOf(width, height) / 24f
        canvas.scale(scale, scale)
        paint.color = ground
        canvas.drawCircle(12f, 12f, 12f, paint)
        paint.color = ink
        canvas.drawPath(tick, paint)
    }
}
