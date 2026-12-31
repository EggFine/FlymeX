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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** What only Android has. */
val AndroidComponents: List<Component> = listOf(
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

private fun launchable(context: Context): List<FlymePickerItem> {
    val packages = context.packageManager
    return packages.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
        .map { FlymePickerItem(it.activityInfo.packageName, it.loadLabel(packages).toString()) }.distinctBy { it.key }
}
