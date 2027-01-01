<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/images/banner-dark.webp">
  <img src="docs/images/banner-light.webp" alt="FlymeX：Flyme 风格的 Compose 组件库" width="100%">
</picture>

<br>
<br>

<a href="https://github.com/EggFine/FlymeX/releases"><img src="https://img.shields.io/github/v/release/EggFine/FlymeX?include_prereleases&display_name=release&style=flat-square&labelColor=0B1B38&color=206CFF&label=%E6%9C%80%E6%96%B0%E7%89%88%E6%9C%AC" alt="最新版本"></a>
<img src="https://img.shields.io/badge/Android-8.0%2B-206CFF?style=flat-square&labelColor=0B1B38" alt="Android 8.0+">
<img src="https://img.shields.io/badge/iOS%20%7C%20iPadOS%20%7C%20macOS-3D86FF?style=flat-square&labelColor=0B1B38" alt="iOS、iPadOS、macOS">
<img src="https://img.shields.io/badge/Windows%20%7C%20Linux-JVM%2017-3D86FF?style=flat-square&labelColor=0B1B38" alt="Windows、Linux，JVM 17">
<img src="https://img.shields.io/badge/%E7%BD%91%E9%A1%B5-Wasm%20%7C%20JS-3D86FF?style=flat-square&labelColor=0B1B38" alt="网页，Wasm 或 JS">
<img src="https://img.shields.io/badge/Compose%20Multiplatform-1.13-3D86FF?style=flat-square&labelColor=0B1B38" alt="Compose Multiplatform 1.13">
<a href="LICENSE"><img src="https://img.shields.io/badge/%E8%AE%B8%E5%8F%AF%E8%AF%81-Apache--2.0-2BA8D8?style=flat-square&labelColor=0B1B38" alt="Apache-2.0"></a>

<br>
<br>

**简体中文** &emsp; [English](docs/README.en.md)

<br>

给 Compose 应用一套现成的 Flyme 风格主题和控件，定位与 [miuix](https://github.com/compose-miuix-ui/miuix) 相同

**[下载示例应用](https://github.com/EggFine/FlymeX/releases)** &emsp; [组件](#组件) &emsp; [接入](#接入) &emsp; [用法](#用法) &emsp; [常见问题](#常见问题) &emsp; [反馈](https://github.com/EggFine/FlymeX/issues)

</div>

<br>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/images/app-dark.webp">
  <img src="docs/images/app-light.webp" alt="示例应用的四个页面：组件列表，开关，可以搜索的城市选择窗口，以及色轮" width="100%">
</picture>

> [!NOTE]
> FlymeX 是个人开发的非官方项目，与魅族没有关联，也未获得魅族的授权或认可。项目还在开发，接口会变。

## 组件

尺寸、颜色和动画参数取自 Flyme 12.7 的系统设置，用 Kotlin 重新实现。每个组件都有浅色和深色两套外观。

**页面**

- **页面和标题栏菜单**：带标题栏的整页，内容延伸到底部栏和导航栏后面，右上角的三个点打开菜单
- **标签页、滑动标签、底部导航**：并列的分类，和应用的几个主要页面
- **底部按钮、按钮**：页面的主要操作，和四种样式、两种大小的按钮
- **提示条、加载提示**：一句话出现在底部，表示完成的提示出现在屏幕中间，带一个对勾
- **进度、空状态、通知**：进度条、环形进度和下载按钮，没有内容时的页面，页面顶部的一条说明
- **数字密码**：每输入一位填满一个圆点，自带数字键盘

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/images/pages-dark.webp">
  <img src="docs/images/pages-light.webp" alt="四个页面：打开的标题栏菜单，标签页，底部按钮，以及表示已保存的提示" width="100%">
</picture>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/images/status-dark.webp">
  <img src="docs/images/status-light.webp" alt="另外四个页面：底部导航，滑动标签，下载按钮，以及数字密码" width="100%">
</picture>

**列表**

- **卡片和分组标题**：相关的几行放进一张圆角卡片
- **开关、列表行、滑块、勾选标记**：开关可以点整行，也可以拖动。滑块可以带重置按钮
- **单选**：点一下，从底部升起的面板里选一个，也可以直接在列表里选
- **分档滑块、星期、标签、评分**：只停在固定几档的滑块，闹钟在哪几天重复，会自动换行的标签，和星星
- **批量选择、展开和收起、角标**：标题栏显示已选几项，底部是可以执行的操作

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/images/lists-dark.webp">
  <img src="docs/images/lists-light.webp" alt="四个页面：列表行，单选面板，滑块，以及带勾选标记的星期列表" width="100%">
</picture>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/images/controls-dark.webp">
  <img src="docs/images/controls-light.webp" alt="另外四个页面：分档滑块，星期选择，批量选择，以及角标" width="100%">
</picture>

**面板**

- **对话、输入、操作列表**：从屏幕底部升起，危险的操作显示为红色，输入框下面可以显示错误
- **排序**：拖动手柄调整顺序
- **时间、日期**：可以循环滚动的拨轮，日期可以限定范围
- **加载面板**：应用正在处理时挡住页面

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/images/panels-dark.webp">
  <img src="docs/images/panels-light.webp" alt="四个面板：删除前的确认，输入手机名称，壁纸的操作列表，以及快捷开关的排序" width="100%">
</picture>

**窗口、颜色和图标**

- **选择窗口**：可以搜索的长列表，单选和多选都可以。按首字母分组，中文按拼音
- **选颜色**：常用颜色直接点，其他颜色用色轮或颜色代码
- **应用图标**：把已安装应用的图标裁成 Flyme 桌面的圆角形状，只有 Android 有
- **气泡提示**：带箭头，指着页面上的一个地方作说明
- **自己做的窗口**：遮罩、动画和内容都由你决定

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/images/more-dark.webp">
  <img src="docs/images/more-light.webp" alt="另外四个页面：时间拨轮，多选城市，选颜色，以及一个自己做的窗口" width="100%">
</picture>

<details>
<summary><b>全部组件和名称</b></summary>

<br>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/images/rest-dark.webp">
  <img src="docs/images/rest-light.webp" alt="另外四个页面：卡片和分组标题，加载提示，底部的提示条，以及主题里的颜色" width="100%">
</picture>

| 分类 | 组件 | 名称 |
| :-- | :-- | :-- |
| **主题** | 主题、颜色、文字 | `FlymeTheme`、`FlymeColors`、`FlymeTones`、`FlymeTexts` |
| **页面** | 页面、标题栏菜单 | `FlymeScaffold`、`FlymeMenu` |
| | 标签页、滑动标签 | `FlymeTabs`、`FlymeSlideTabs` |
| | 底部导航 | `FlymeBottomBar` |
| | 按钮、底部按钮 | `FlymeButton`、`FlymeFootButton` |
| | 提示条 | `rememberFlymeToast` |
| | 加载提示 | `FlymeLoading` |
| | 进度条、环形进度、下载按钮 | `FlymeProgressBar`、`FlymeProgressRing`、`FlymeProgressButton` |
| | 空状态、页码圆点、页内通知 | `FlymeEmpty`、`FlymePageDots`、`FlymeNotice` |
| | 数字密码 | `FlymeCodeInput` |
| **列表** | 卡片、分组标题 | `FlymeGroup`、`FlymeSection` |
| | 开关 | `FlymeToggle` |
| | 列表行、行尾箭头 | `FlymeAction`、`FlymeCommand`、`FlymeArrow` |
| | 单选 | `FlymeChoice`、`FlymeChoiceSheet`、`FlymeRadio`、`FlymeRadioRow` |
| | 滑块、分档滑块 | `FlymeSeekBar`、`FlymeStepBar` |
| | 勾选标记 | `FlymeCheck` |
| | 星期选择、标签、评分 | `FlymeWeekdays`、`FlymeChips`、`FlymeRating` |
| | 批量选择 | `FlymeSelectBar`、`FlymeSelectActions` |
| | 展开和收起 | `FlymeFold`、`FlymeFoldText` |
| | 角标 | `FlymeBadge`、`FlymeBadgeBox` |
| **面板** | 面板和其中的文字、按钮 | `FlymeSheet`、`FlymeDialogText`、`FlymePanelButton`、`FlymeFootAction` |
| | 输入框 | `FlymePanelInput` |
| | 操作列表 | `FlymeActionSheet` |
| | 排序 | `FlymeOrderSheet` |
| | 时间、日期 | `FlymeTimeSheet`、`FlymeDateSheet` |
| | 加载面板 | `FlymeLoadingSheet` |
| **窗口** | 选择窗口 | `FlymePickerWindow`、`FlymePicker`、`FlymePickerBar`、`FlymeSearchField` |
| | 气泡提示 | `FlymeTip` |
| | 自己做的窗口 | `FlymeWindow`、`FlymeScrim` |
| **颜色和图标** | 选颜色 | `FlymeColorItem`、`FlymeColorWindow`、`FlymeColorBar` |
| | 图标形状 | `FlymeIconShape` |
| **只有 Android 有** | 应用图标 | `FlymeAppIcon` |
| | 拨轮的声音 | `rememberFlymeTick` |

</details>

组件原先是 [HyperGO](https://github.com/EggFine/HyperGO) 里的 `flyme-ui` 模块。

## 示例应用

示例应用列出上面的组件，每个组件一页，可以直接操作，有浅色和深色、简体中文和 English。除网页版外都不需要联网。

从 [Releases](https://github.com/EggFine/FlymeX/releases) 下载，名称以 `FlymeX-Gallery` 开头，结尾见下表。

| 系统 | 文件名的结尾 | 说明 |
| :-- | :-- | :-- |
| Android 8.0 以上 | `android.apk` | 直接安装，可以覆盖旧版 |
| Windows，64 位 | `windows-x64.msi`<br>`windows-x64.zip` | 安装不需要管理员权限。不想安装就解压 zip，打开里面的 `FlymeX.exe` |
| macOS，Apple 芯片 | `macos-arm64.dmg` | 打开后把 FlymeX 拖进「应用程序」 |
| macOS，Intel 芯片 | `macos-x64.dmg` | 同上 |
| Linux，64 位 | `linux-x64.deb`<br>`linux-x64.tar.gz` | Debian 和 Ubuntu 的桌面版用 deb。其他发行版解压后运行 `FlymeX/bin/FlymeX` |
| iPhone、iPad，iOS 15 以上 | `ios-unsigned.ipa` | **没有签名，不能直接安装**，要先用自己的 Apple 账号重新签名 |
| iPhone 和 iPad 模拟器 | `ios-simulator.zip` | 需要 Apple 芯片的 Mac 和 Xcode。解压后把 `FlymeX.app` 拖进模拟器 |
| 网页 | `web.zip` | 解压后放到任意网站的目录里。直接双击 `index.html` 打不开，需要通过网站访问。第一次显示中文时，会从 `fonts.gstatic.com` 下载字体 |

GPUI Kit 版和 NSH 版也有各自的示例应用：

| 名称开头 | 系统 |
| :-- | :-- |
| `FlymeX-GPUI-Gallery` | Windows、macOS（Apple 芯片）、Linux |
| `FlymeX-NSH-Gallery` | Android、Windows、macOS 14 以上（Apple 芯片）、Linux、iPhone 和 iPad（没有签名）、模拟器、网页 |

- **Windows 提示「已保护你的电脑」**：安装包没有购买代码签名。点「更多信息」，再点「仍要运行」。
- **macOS 提示无法验证**：应用没有经过 Apple 公证。先打开一次，关掉提示，再到「系统设置」的「隐私与安全性」里点「仍要打开」。
- **Linux 上打不开，或者窗口是空的**：GPUI Kit 版需要 Vulkan 驱动，没有显卡、靠软件渲染时需要 Ubuntu 24.04 或更新的系统。NSH 版需要 GTK 4，也需要 Ubuntu 24.04 或更新的系统。
- **NSH 版的 Android 安装包**用临时的密钥签名，更新时要先卸载旧版。

在列表里点一个组件，就会打开它的页面。名称下面的一行是代码里的名字。每个版本都列出全部文件的 SHA-256，可以用来核对下载的文件。

## 接入

| 平台 | Kotlin 目标 | 要求 |
| :-- | :-- | :-- |
| Android | `android` | Android 8.0（API 26）以上 |
| iOS、iPadOS | `iosArm64`、`iosSimulatorArm64` | 编译需要 Mac 和 Xcode |
| macOS | `macosArm64`，或者 `jvm` | `macosArm64` 只支持 Apple 芯片，编译需要 Mac 和 Xcode |
| Windows、Linux | `jvm` | JVM 17 |
| 网页 | `wasmJs`、`js` | `wasmJs` 需要支持 WasmGC 的浏览器，旧浏览器用 `js` |

还没有发布到 Maven，用 Gradle 组合构建接入：把本仓库放在应用仓库旁边，然后在应用里写

```kotlin
// settings.gradle.kts
includeBuild("../FlymeX")

// 应用模块的 build.gradle.kts。多平台的应用写在 commonMain 的 dependencies 里
dependencies {
    implementation("com.eggfine.flymex:flymex:0.3.0")
}
```

> [!IMPORTANT]
> 组合构建要求两边的 Android Gradle 插件版本相同，Kotlin 版本也应保持一致。这里是 9.5.2 和 2.4.21，见 [`gradle/libs.versions.toml`](gradle/libs.versions.toml)。

不用 Compose 的应用可以用另外的版本，组件、尺寸和颜色与 Compose 版相同，接入方法见各自的说明。

| 框架 | 语言 | 目录 |
| :-- | :-- | :-- |
| [GPUI Kit](https://github.com/longbridge/gpui-kit) | Rust | [`gpui/`](gpui/README.md) |
| [NSH](https://github.com/longbridge/nsh) | TSX | [`nsh/`](nsh/README.md) |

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

每个组件的完整写法见[示例应用的代码](example/shared/src/commonMain/kotlin/com/eggfine/flymex/example)。

## 常见问题

<details>
<summary><b>组件自带的文字怎么换成别的语言</b></summary>

<br>

组件自带的文字，例如「确定」「搜索」「正在加载」，默认是英文。把翻译好的文字放进 `FlymeTexts`，传给 `FlymeTheme` 就可以了。

</details>

<details>
<summary><b>怎样固定用浅色或深色</b></summary>

<br>

`FlymeTheme` 默认跟随系统，传入 `isDark` 可以固定。颜色不随壁纸变化。

</details>

<details>
<summary><b>各个平台有什么不同</b></summary>

<br>

- **应用图标和拨轮的声音**只有 Android 有。
- **触感**：手机上都有，桌面没有。网页只在 Android 的部分浏览器里有。
- **页面外的提示条**：只有 Android 显示。请在 `FlymeScaffold` 里使用提示条。
- **选中文字后的菜单**：Android 和桌面（JVM）是 Flyme 的样式。iOS、macOS（`macosArm64`）和网页用 Compose 自带的菜单，iOS 上就是系统菜单。
- **按首字母分组**：在桌面（JVM）和网页，罕用汉字和 Ø、Ł 这类字母归到「#」。
- **网页上的中文字体**：浏览器不把系统字体交给网页程序，Compose 会联网下载需要的 Noto 字体，第一次显示会慢一点。

</details>

<details>
<summary><b>第一个页面没有上一页怎么办</b></summary>

<br>

`FlymeScaffold` 的 `back` 传 `null`，标题栏就没有返回箭头。iOS 和网页的应用不会自己关闭，首页一般这样写。

</details>

<details>
<summary><b>底部栏后面透出了列表</b></summary>

<br>

`FlymeScaffold` 的内容会延伸到底部栏和导航栏后面，这样悬浮的底部栏后面不会空一块。需要实心底部栏时，给它铺上 `LocalFlymeColors.current.pageBackground`，写法见示例应用的「底部按钮」页。

</details>

<details>
<summary><b>能不能和 Material 一起用</b></summary>

<br>

可以，FlymeX 只依赖 Compose Foundation，不会带来 Material。`FlymeTheme` 会换掉里面的点按效果和文字选择颜色，所以请把 Material 组件放在它外面，或者在里面再套一层 `MaterialTheme`。

</details>

## 从源码构建

需要 JDK 21 和 Android SDK 37.2。

```shell
./gradlew :example:shared:run              # 在桌面打开示例应用
./gradlew :example:android:installDebug    # 装到 Android 手机
./gradlew :example:shared:wasmJsBrowserDevelopmentRun             # 在浏览器打开
./gradlew :example:shared:runDebugExecutableMacosArm64            # 在 Mac 上打开，不经过 JVM
./gradlew desktopTest                      # 测试，并把每一页画到 example/shared/build/screenshots
./gradlew :flymex:wasmJsBrowserTest        # 同一批测试在 Chrome 里再跑一遍
./gradlew :flymex:iosSimulatorArm64Test    # 在 iPhone 模拟器里再跑一遍，需要 Mac
./gradlew :example:shared:readmeImages     # 重新画这份说明里的图和示例应用的图标，需要 Roboto 和 Noto Sans CJK SC 字体
```

iPhone 和 iPad 用 Xcode 打开 `example/ios/FlymeX.xcodeproj`，选好自己的开发团队再运行。

自己构建的版本和发布版签名不同，不能互相覆盖安装。

发布用的安装包由 GitHub 上的 Packages 检查生成，只有 Android 版在本地签名。版本号写在 `gradle/libs.versions.toml`，iOS、GPUI Kit 和 NSH 的示例应用各有一份，不一致时检查不通过。

```
flymex/            组件库。组件在 commonMain，除 Android 外共用的部分在 skikoMain，其余在各平台自己的目录
example/shared/    示例应用的页面，也能在桌面、Mac 和浏览器运行
example/android/   把这些页面装进 Android 应用
example/ios/       把这些页面装进 iPhone 和 iPad 应用
gpui/              GPUI Kit 版的组件和示例应用
nsh/               NSH 版的组件和示例应用
website/           官网，在 Cloudflare 上部署的方法见里面的说明
```

几条约定：

- 不放 Flyme 固件里的图片、文字和声音。图标自己画，文字由应用通过 `FlymeTexts` 传入。
- 不依赖 Material，也不写某个应用专用的功能。
- 新组件要同时放进示例应用，漏了测试不会通过。

## 致谢

[Compose Multiplatform](https://github.com/JetBrains/compose-multiplatform) 和 [Jetpack Compose](https://github.com/androidx/androidx)，均以 Apache-2.0 许可证发布。项目的定位参考了 [miuix](https://github.com/compose-miuix-ui/miuix)。

## 许可证与免责声明

Copyright 2026 EggFine

FlymeX 以 [Apache License 2.0](LICENSE) 发布，闭源应用也可以使用。它是第三方开源项目，与魅族公司无关。Flyme 是魅族公司的商标，许可证不授予使用 Flyme 名称和商标的权利。
