# FlymeX

Flyme 风格的 Compose 组件库，定位与 [miuix](https://github.com/compose-miuix-ui/miuix) 相同：给应用一套现成的主题和控件。开发中，接口还会变。

> FlymeX 是个人开发的非官方项目，与魅族没有关联，也未获得魅族的授权或认可。Flyme 是魅族的商标。

<img src="docs/images/gallery-light.png" alt="示例页，浅色" width="280"> <img src="docs/images/gallery-dark.png" alt="示例页，深色" width="280">

## 现状

组件原先是 [HyperGO](https://github.com/EggFine/HyperGO) 里的 `flyme-ui` 模块，尺寸、颜色和动画参数取自 Flyme 12.7 的系统设置，用 Kotlin 重新实现。这里先搬了主题、页面和列表行，其余按下表逐个搬。

| 组件 | 状态 |
| --- | --- |
| 主题、颜色、按下时的反馈 | 已搬，`FlymeTheme` |
| 页面和标题栏 | 已搬，`FlymeScaffold`；标题栏菜单和提示条还没有 |
| 卡片、分组标题、开关、跳转行 | 已搬，`FlymeGroup`、`FlymeSection`、`FlymeToggle`、`FlymeAction` |
| 标题栏菜单、提示条、选择行 | 待搬 |
| 面板、窗口、输入框、按钮、滑块、单选、操作列表 | 待搬 |
| 标签页、底部按钮、加载提示、排序面板 | 待搬 |
| 带搜索和字母索引的选择窗口、色轮、时间拨轮 | 待搬，这几个用到 Android 接口，要先拆开 |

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
FlymeTheme(texts = FlymeTexts(back = "返回")) {
    FlymeScaffold("外观", back = onBack) { padding ->
        Column(Modifier.verticalScroll(rememberScrollState()).padding(padding)) {
            FlymeSection("反馈")
            FlymeGroup {
                FlymeToggle("触感反馈", checked = checked) { checked = it }
                FlymeAction("铃声", "默认") { openRingtones() }
            }
        }
    }
}
```

## 目录

```
flymex/            组件库。全部代码在 commonMain，只依赖 Compose Foundation
example/shared/    示例页，列出每个组件；也能在桌面运行
example/android/   把示例页装进 Android 应用
```

几条约定：

- 不放 Flyme 固件里的图片、文字和声音。图标自己画，文字由应用通过 `FlymeTexts` 传入。
- 不依赖 Material，也不写某个应用专用的功能。
- 搬一个组件时，同时放进示例页；外观与原模块保持一致。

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
