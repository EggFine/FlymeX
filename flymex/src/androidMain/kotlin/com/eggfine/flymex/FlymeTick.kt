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

/** Looks at the phone and the file with each step, as both may change while the page is open. */
private class WheelSound(context: Context, private val file: File?) {
    private val audio = context.getSystemService(AudioManager::class.java)
    private var pool: SoundPool? = null
    private var id = 0

    fun play() {
        if (audio.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        pool?.run { play(id, .8f, .8f, 0, 0, 1f); return }
        if (file?.isFile != true) return
        pool = SoundPool.Builder().setMaxStreams(3).setAudioAttributes(
            AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
        ).build().also {
            // Loading takes a moment. The step that asked for it is heard right after.
            it.setOnLoadCompleteListener { ready, sound, _ -> ready.play(sound, .8f, .8f, 0, 0, 1f) }
            id = it.load(file.path, 1)
        }
    }

    fun release() {
        pool?.release()
        pool = null
    }
}
