package com.eggfine.flymex

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import java.io.File

/**
 * The sound of a turning wheel for [FlymeTimeSheet], from a short [file] of the app. It is silent without one, and when the phone is.
 */
@Composable
fun rememberFlymeTick(file: File?): () -> Unit {
    val context = LocalContext.current
    val sound = remember(context, file) { WheelSound(context, file) }
    DisposableEffect(sound) { onDispose(sound::release) }
    return remember(sound) { sound::play }
}

private class WheelSound(context: Context, file: File?) {
    private val pool = if (file?.isFile != true || context.getSystemService(AudioManager::class.java).ringerMode != AudioManager.RINGER_MODE_NORMAL) null
        else SoundPool.Builder().setMaxStreams(3).setAudioAttributes(
            AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
        ).build()
    private val id = if (file == null) 0 else pool?.load(file.path, 1) ?: 0

    fun play() { pool?.play(id, .8f, .8f, 0, 0, 1f) }
    fun release() { pool?.release() }
}
