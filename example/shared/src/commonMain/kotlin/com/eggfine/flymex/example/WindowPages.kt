package com.eggfine.flymex.example

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.eggfine.flymex.FlymeAction
import com.eggfine.flymex.FlymeColorBar
import com.eggfine.flymex.FlymeColorItem
import com.eggfine.flymex.FlymeColorWindow
import com.eggfine.flymex.FlymeDialogText
import com.eggfine.flymex.FlymeGroup
import com.eggfine.flymex.FlymeHues
import com.eggfine.flymex.FlymePanelButton
import com.eggfine.flymex.FlymePicker
import com.eggfine.flymex.FlymePickerItem
import com.eggfine.flymex.FlymePickerWindow
import com.eggfine.flymex.FlymeScrim
import com.eggfine.flymex.FlymeSection
import com.eggfine.flymex.FlymeWindow
import com.eggfine.flymex.LocalFlymeColors
import com.eggfine.flymex.LocalFlymeTones

/** Known by the English name, which is also the order of the pinyin. */
private val Cities = listOf("北京" to "Beijing", "Berlin" to "Berlin", "沧州" to "Cangzhou", "成都" to "Chengdu", "大连" to "Dalian",
    "福州" to "Fuzhou", "广州" to "Guangzhou", "杭州" to "Hangzhou", "合肥" to "Hefei", "济南" to "Jinan", "昆明" to "Kunming",
    "兰州" to "Lanzhou", "南京" to "Nanjing", "Paris" to "Paris", "青岛" to "Qingdao", "上海" to "Shanghai", "深圳" to "Shenzhen",
    "天津" to "Tianjin", "Tokyo" to "Tokyo", "武汉" to "Wuhan", "西安" to "Xi'an", "厦门" to "Xiamen", "银川" to "Yinchuan",
    "郑州" to "Zhengzhou", "珠海" to "Zhuhai")

@Composable
internal fun PickerPage(component: Component, back: () -> Unit) = Page(component, back) {
    val chinese = LocalChinese.current
    val items = remember(chinese) { Cities.map { (zh, en) -> FlymePickerItem(en, if (chinese) zh else en) } }
    val names = items.associate { it.key to it.label }
    var one by remember { mutableStateOf(false) }
    var several by remember { mutableStateOf(false) }
    var home by remember { mutableStateOf(listOf("Zhuhai")) }
    var visited by remember { mutableStateOf(emptyList<String>()) }
    FlymeSection(say("选择窗口", "Pickers"))
    FlymeGroup {
        FlymeAction(say("选一个", "Choose one"), home.joinToString { names.getValue(it) }) { one = true }
        FlymeAction(say("选多个", "Choose several"), visited.joinToString(say("、", ", ")) { names.getValue(it) }.ifEmpty { say("还没有选", "None yet") }) { several = true }
    }
    FlymePickerWindow(one, { one = false }) {
        FlymePicker(say("所在城市", "Your city"), items, home, onCancel = { one = false }, onConfirm = { home = it; one = false })
    }
    FlymePickerWindow(several, { several = false }) {
        FlymePicker(say("去过的城市", "Cities visited"), items, visited, multiple = true, onCancel = { several = false }, onConfirm = { visited = it; several = false })
    }
}

@Composable
internal fun WindowPage(component: Component, back: () -> Unit) = Page(component, back) {
    var open by remember { mutableStateOf(false) }
    val shown = remember { Animatable(0f) }
    FlymeSection(say("窗口", "Windows"))
    FlymeGroup { FlymeAction(say("在中间打开", "Open in the middle")) { open = true } }
    FlymeWindow(open, { open = false }, enter = { shown.animateTo(1f, tween(250)) }, leave = { shown.animateTo(0f, tween(180)) }) {
        FlymeScrim(LocalFlymeTones.current.dim, { shown.value }) { open = false }
        Box(Modifier.fillMaxSize().padding(horizontal = 48.dp), Alignment.Center) {
            // Without the empty pointerInput a touch on the card would reach the shade and close the window
            Column(Modifier.widthIn(max = 320.dp).graphicsLayer {
                alpha = shown.value
                scaleX = .9f + .1f * shown.value
                scaleY = scaleX
            }.background(LocalFlymeTones.current.picker, RoundedCornerShape(20.dp)).pointerInput(Unit) {}.padding(24.dp), Arrangement.spacedBy(20.dp)) {
                FlymeDialogText(say("圆角、动画和内容写在示例里，组件库只提供窗口和遮罩。", "The corners, the motion and the content come from this example. The library brings the window and the shade."))
                FlymePanelButton(say("关闭", "Close"), { open = false }, Modifier.fillMaxWidth(), primary = true)
            }
        }
    }
}

@Composable
internal fun ColorPage(component: Component, back: () -> Unit) = Page(component, back) {
    var color by remember { mutableStateOf(Color(0xFF26CBFF)) }
    var open by remember { mutableStateOf(false) }
    var hue by remember { mutableFloatStateOf(.55f) }
    FlymeSection(say("常用颜色", "Common colors"))
    FlymeGroup { FlymeColorItem(say("强调色", "Accent color"), color) { color = it } }
    FlymeSection(say("色轮", "Color wheel"))
    FlymeGroup {
        FlymeAction(say("直接打开色轮", "Open the wheel"), code(color), {
            Box(Modifier.size(24.dp).background(color, CircleShape))
        }) { open = true }
    }
    FlymeSection(say("颜色条", "Color bar"))
    FlymeGroup { Box(Modifier.padding(16.dp)) { FlymeColorBar(say("色相", "Hue"), hue, FlymeHues) { hue = it } } }
    FlymeColorWindow(open, say("强调色", "Accent color"), color, { open = false }) { color = it }
}

@Composable
internal fun ThemePage(component: Component, back: () -> Unit) = Page(component, back) {
    val c = LocalFlymeColors.current
    val tones = LocalFlymeTones.current
    FlymeSection("FlymeColors")
    FlymeGroup {
        Tone("accent", c.accent)
        Tone("pageBackground", c.pageBackground)
        Tone("cardSurface", c.cardSurface)
        Tone("elevatedSurface", c.elevatedSurface)
        Tone("primaryText", c.primaryText)
        Tone("secondaryText", c.secondaryText)
        Tone("divider", c.divider)
    }
    FlymeSection("FlymeTones")
    FlymeGroup {
        Tone("track", tones.track)
        Tone("strong", tones.strong)
        Tone("soft", tones.soft)
        Tone("hint", tones.hint)
        Tone("error", tones.error)
    }
}

/** As the color window writes it: with the alpha only where there is one. */
private fun code(color: Color): String {
    val argb = color.toArgb().toUInt().toString(16).padStart(8, '0').uppercase()
    return "#" + argb.removePrefix("FF").takeIf { it.length == 6 }.let { it ?: argb }
}

@Composable
private fun Tone(name: String, color: Color) = FlymeAction(name, code(color), {
    Box(Modifier.size(32.dp).background(color, CircleShape).border(1.dp, LocalFlymeColors.current.divider, CircleShape))
})
