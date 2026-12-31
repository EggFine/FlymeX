package com.eggfine.flymex

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The icon of an installed app in the shape of Flyme, or the picture that is [themed] for it. */
@Composable
fun FlymeAppIcon(packageName: String, themed: ByteArray? = null, size: Dp = 42.dp, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val icon by produceState<ImageBitmap?>(null, packageName, themed) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                themed?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
                    ?: draw(context.packageManager.getApplicationIcon(packageName))
            }.getOrNull()?.asImageBitmap()
        }
    }
    Box(modifier.size(size).clip(FlymeIconShape).background(LocalFlymeColors.current.elevatedSurface)) {
        icon?.let { Image(it, null, Modifier.fillMaxSize()) }
    }
}

private const val SIDE = 144

/** An adaptive icon without the mask of the phone. Its layers reach a quarter beyond every edge. */
private fun draw(icon: Drawable): Bitmap {
    val bitmap = Bitmap.createBitmap(SIDE, SIDE, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val adaptive = icon as? AdaptiveIconDrawable
    val over = if (adaptive == null) 0 else SIDE / 4
    (if (adaptive == null) listOf(icon) else listOfNotNull(adaptive.background, adaptive.foreground)).forEach {
        it.setBounds(-over, -over, SIDE + over, SIDE + over)
        it.draw(canvas)
    }
    return bitmap
}
