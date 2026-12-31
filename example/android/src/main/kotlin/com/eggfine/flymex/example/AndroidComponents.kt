package com.eggfine.flymex.example

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.eggfine.flymex.FlymeAction
import com.eggfine.flymex.FlymeAppIcon
import com.eggfine.flymex.FlymeGroup
import com.eggfine.flymex.FlymePicker
import com.eggfine.flymex.FlymePickerItem
import com.eggfine.flymex.FlymePickerWindow
import com.eggfine.flymex.FlymeSection
import com.eggfine.flymex.FlymeTimeSheet
import com.eggfine.flymex.rememberFlymeTick
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** What only Android has. ComponentsTest looks for the names in this file. */
val AndroidComponents: List<Component> = listOf(
    Component(Kind.PANEL, "拨轮的声音", "Sound of the wheels", "rememberFlymeTick",
        "转动时间拨轮时播放应用自己的声音。手机静音时不响。", "Plays a sound of the app while the wheels of the time panel turn. Silent when the phone is.", ::TickPage),
    Component(Kind.COLOR, "应用图标", "App icons", "FlymeAppIcon, FlymeIconShape",
        "把已安装应用的图标裁成 Flyme 桌面的圆角形状。", "The icons of installed apps in the shape of the Flyme home screen.", ::AppIconPage)
)

@Composable
private fun AppIconPage(component: Component, back: () -> Unit) = Page(component, back) {
    val context = LocalContext.current
    val apps by produceState<List<FlymePickerItem>?>(null) { value = withContext(Dispatchers.IO) { launchable(context) } }
    var open by remember { mutableStateOf(false) }
    var chosen by remember { mutableStateOf(listOf(context.packageName)) }
    FlymeSection(say("本应用", "This app"))
    FlymeGroup { FlymeAction("FlymeX", trailingContent = { FlymeAppIcon(context.packageName) }) }
    FlymeSection(say("和选择窗口一起用", "Together with a picker"))
    FlymeGroup {
        FlymeAction(say("选择应用", "Choose an app"), apps?.find { it.key in chosen }?.label,
            trailingContent = { chosen.forEach { FlymeAppIcon(it) } }) { open = true }
    }
    FlymePickerWindow(open, { open = false }) {
        FlymePicker(say("选择应用", "Choose an app"), apps.orEmpty(), chosen, loading = apps == null,
            onCancel = { open = false }, onConfirm = { chosen = it; open = false }, icon = { FlymeAppIcon(it, modifier = Modifier.padding(start = 8.dp)) })
    }
}

@Composable
private fun TickPage(component: Component, back: () -> Unit) = Page(component, back) {
    val context = LocalContext.current
    // Without room for the file the page stays silent
    val file by produceState<File?>(null) {
        value = withContext(Dispatchers.IO) { runCatching { File(context.cacheDir, "tick.wav").apply { writeBytes(click()) } }.getOrNull() }
    }
    val tick = rememberFlymeTick(file)
    var open by remember { mutableStateOf(false) }
    var time by remember { mutableStateOf(22 to 0) }
    FlymeSection(say("声音", "Sound"))
    FlymeGroup {
        FlymeAction(say("听一下", "Listen")) { tick() }
        FlymeAction(say("就寝时间", "Bedtime"), "%02d:%02d".format(time.first, time.second)) { open = true }
    }
    FlymeTimeSheet(open, say("就寝时间", "Bedtime"), time.first, time.second, { open = false }, onTick = tick) { hour, minute -> time = hour to minute; open = false }
}

/** A short click as a WAV file, made here: 12 ms of a fading tone, mono, 16 bits. */
private fun click(): ByteArray {
    val rate = 44100
    val count = rate * 12 / 1000
    return ByteBuffer.allocate(44 + count * 2).order(ByteOrder.LITTLE_ENDIAN).apply {
        put("RIFF".toByteArray()).putInt(36 + count * 2).put("WAVEfmt ".toByteArray()).putInt(16)
        putShort(1).putShort(1).putInt(rate).putInt(rate * 2).putShort(2).putShort(16)
        put("data".toByteArray()).putInt(count * 2)
        for (i in 0 until count) putShort((sin(2 * PI * 2200 * i / rate) * exp(-i / (rate * .002)) * 20000).toInt().toShort())
    }.array()
}

private fun launchable(context: Context): List<FlymePickerItem> {
    val packages = context.packageManager
    return packages.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
        .map { FlymePickerItem(it.activityInfo.packageName, it.loadLabel(packages).toString()) }.distinctBy { it.key }
}
