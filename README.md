# FlymeX

Flyme 风格的 Compose 组件库，定位与 [miuix](https://github.com/compose-miuix-ui/miuix) 相同：给应用一套现成的主题和控件。开发中，接口还会变。

> FlymeX 是个人开发的非官方项目，与魅族没有关联，也未获得魅族的授权或认可。Flyme 是魅族的商标。

<img src="docs/images/controls-light.png" alt="控件，浅色" width="200"> <img src="docs/images/choice-dark.png" alt="选择面板，深色" width="200"> <img src="docs/images/time-light.png" alt="时间拨轮，浅色" width="200"> <img src="docs/images/pick-one-light.png" alt="选择窗口，浅色" width="200">

## 组件

组件原先是 [HyperGO](https://github.com/EggFine/HyperGO) 里的 `flyme-ui` 模块，尺寸、颜色和动画参数取自 Flyme 12.7 的系统设置，用 Kotlin 重新实现。现在已全部搬完。

| 组件 | 名称 |
| --- | --- |
| 主题、颜色、文字 | `FlymeTheme`、`FlymeColors`、`FlymeTones`、`FlymeTexts` |
| 页面、标题栏菜单、提示条 | `FlymeScaffold`、`FlymeMenu`、`rememberFlymeToast` |
| 卡片和分组标题 | `FlymeGroup`、`FlymeSection` |
| 列表行 | `FlymeToggle`、`FlymeAction`、`FlymeChoice`、`FlymeCommand`、`FlymeSeekBar`、`FlymeColorItem` |
| 标签页、底部按钮、勾选标记、加载提示 | `FlymeTabs`、`FlymeFootButton`、`FlymeCheck`、`FlymeLoading` |
| 面板 | `FlymeSheet`、`FlymeChoiceSheet`、`FlymeActionSheet`、`FlymeOrderSheet`、`FlymeTimeSheet` |
| 面板里的内容 | `FlymeDialogText`、`FlymePanelInput`、`FlymePanelButton`、`FlymeFootAction` |
| 选择窗口 | `FlymePickerWindow`、`FlymePicker`、`FlymePickerBar`、`FlymeSearchField` |
| 色轮窗口 | `FlymeColorWindow`、`FlymeColorBar` |
| 自己做窗口时用 | `FlymeWindow`、`FlymeScrim` |
| 只有 Android 有 | `FlymeAppIcon`（应用图标）、`rememberFlymeTick`（拨轮的声音） |

桌面上有三处不同：没有触感，页面外的提示条不显示，选择窗口里的罕用汉字和 Ø、Ł 这类字母归到「#」。

## 接入

支持 Android 8.0（API 26）以上和桌面（JVM 17）。还没有发布到 Maven，用 Gradle 组合构建接入：把本仓库放在应用仓库旁边，然后在应用里写

```kotlin
// settings.gradle.kts
includeBuild("../FlymeX")

// 应用模块的 build.gradle.kts
dependencies {
    implementation("com.eggfine.flymex:flymex:0.1.0")
}
```

组合构建要求两边的 Android Gradle 插件版本相同，Kotlin 版本也应保持一致。这里是 9.5.2 和 2.4.21，见 `gradle/libs.versions.toml`。

## 用法

所有组件都要放在 `FlymeTheme` 里。

```kotlin
FlymeTheme(texts = FlymeTexts(back = "返回", ok = "确定", cancel = "取消")) {
    FlymeScaffold("外观", back = onBack) { padding ->
        Column(Modifier.verticalScroll(rememberScrollState()).padding(padding)) {
            FlymeSection("反馈")
            FlymeGroup {
                FlymeToggle("触感反馈", checked = checked) { checked = it }
                FlymeAction("铃声", "默认") { openRingtones() }
                FlymeChoice("动画速度", listOf("慢", "标准", "快"), speed) { speed = it }
            }
        }
    }
}
```

## 目录

```
flymex/            组件库。组件在 commonMain，只依赖 Compose Foundation；平台不同的部分在 androidMain 和 desktopMain
example/shared/    示例页，列出两个平台都有的组件；也能在桌面运行
example/android/   把示例页装进 Android 应用
```

几条约定：

- 不放 Flyme 固件里的图片、文字和声音。图标自己画，文字由应用通过 `FlymeTexts` 传入。
- 不依赖 Material，也不写某个应用专用的功能。
- 新组件要同时放进示例页。

## 构建

需要 JDK 21 和 Android SDK 37.2。

```bash
./gradlew :example:shared:run              # 在桌面打开示例页
./gradlew :example:android:installDebug    # 装到手机
./gradlew desktopTest                      # 测试，并把示例页画到 example/shared/build/screenshots
```

## 许可证

Copyright 2026 EggFine

以 [Apache License 2.0](LICENSE) 授权，闭源应用也可以使用。许可证不授予使用 Flyme 名称和商标的权利。
