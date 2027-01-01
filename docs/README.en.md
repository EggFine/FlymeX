<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="images/banner-en-dark.webp">
  <img src="images/banner-en-light.webp" alt="FlymeX: Compose components in the style of Flyme" width="100%">
</picture>

<br>
<br>

<a href="https://github.com/EggFine/FlymeX/releases"><img src="https://img.shields.io/github/v/release/EggFine/FlymeX?include_prereleases&display_name=release&style=flat-square&labelColor=0B1B38&color=206CFF&label=latest" alt="latest"></a>
<img src="https://img.shields.io/badge/Android-8.0%2B-206CFF?style=flat-square&labelColor=0B1B38" alt="Android 8.0+">
<img src="https://img.shields.io/badge/iOS%20%7C%20iPadOS%20%7C%20macOS-3D86FF?style=flat-square&labelColor=0B1B38" alt="iOS, iPadOS, macOS">
<img src="https://img.shields.io/badge/Windows%20%7C%20Linux-JVM%2017-3D86FF?style=flat-square&labelColor=0B1B38" alt="Windows, Linux, JVM 17">
<img src="https://img.shields.io/badge/web-Wasm%20%7C%20JS-3D86FF?style=flat-square&labelColor=0B1B38" alt="Web, Wasm or JS">
<img src="https://img.shields.io/badge/Compose%20Multiplatform-1.13-3D86FF?style=flat-square&labelColor=0B1B38" alt="Compose Multiplatform 1.13">
<a href="../LICENSE"><img src="https://img.shields.io/badge/license-Apache--2.0-2BA8D8?style=flat-square&labelColor=0B1B38" alt="Apache-2.0"></a>

<br>
<br>

[简体中文](../README.md) &emsp; **English**

<br>

A theme and a set of controls in the style of Flyme, ready to use in Compose apps, much like [miuix](https://github.com/compose-miuix-ui/miuix) for HyperOS

**[Download the example app](https://github.com/EggFine/FlymeX/releases)** &emsp; [Components](#components) &emsp; [Setup](#setup) &emsp; [Usage](#usage) &emsp; [Questions](#questions) &emsp; [Feedback](https://github.com/EggFine/FlymeX/issues)

</div>

<br>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="images/app-en-dark.webp">
  <img src="images/app-en-light.webp" alt="Four pages of the example app: the list of components, switches, a searchable picker for cities, and a color wheel" width="100%">
</picture>

> [!NOTE]
> FlymeX is an unofficial personal project. It is not affiliated with, authorized or endorsed by Meizu. It is still in development, and its API will change.

## Components

Sizes, colors and motion follow the system settings of Flyme 12.7, reimplemented in Kotlin. Every component has a light and a dark look.

**Pages**

- **Page and title menu**: a whole page with a title bar. The content runs on behind the bottom bar and the navigation bar, and the three dots open a menu
- **Tabs, sliding tabs, bottom navigation**: sections side by side, and the main pages of an app
- **Bottom button and buttons**: the main action of a page, and buttons in four looks and two sizes
- **Messages and loading**: a few words at the bottom, or in the middle with a tick when something is done
- **Progress, empty state, notice**: a bar, a ring and a download button, a page without content, and a message at the top of a page
- **Number codes**: each digit fills a disc, with a number pad of their own

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="images/pages-en-dark.webp">
  <img src="images/pages-en-light.webp" alt="Four pages: the open title menu, tabs, the bottom button, and a message that says saved" width="100%">
</picture>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="images/status-en-dark.webp">
  <img src="images/status-en-light.webp" alt="Four more pages: bottom navigation, sliding tabs, the download button, and a number code" width="100%">
</picture>

**Lists**

- **Cards and headers**: rows that belong together share a rounded card
- **Switches, rows, sliders, check marks**: a switch works by touching its row or by dragging. A slider can have a button to reset it
- **Single choice**: a touch opens a panel with the options. They can also stand in the list itself
- **Sliders with stops, weekdays, chips, ratings**: a slider that rests at fixed stops, the days on which an alarm repeats, short names that wrap, and stars
- **Selecting several, opening rows, badges**: the title counts what is chosen, and the foot shows what can be done with it

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="images/lists-en-dark.webp">
  <img src="images/lists-en-light.webp" alt="Four pages: rows, the panel of a single choice, sliders, and the days of the week with check marks" width="100%">
</picture>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="images/controls-en-dark.webp">
  <img src="images/controls-en-light.webp" alt="Four more pages: a slider with stops, weekdays, selecting several files, and badges" width="100%">
</picture>

**Panels**

- **Dialogs, text input, actions**: they rise from the bottom of the screen. Dangerous actions are red, and a text field can show an error below
- **Reordering**: drag the handles to change the order
- **Time and date**: endlessly scrolling wheels. A date can have limits
- **Busy panel**: keeps the page out of reach while the app works

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="images/panels-en-dark.webp">
  <img src="images/panels-en-light.webp" alt="Four panels: a question before deleting, the name of the phone, what can be done with a wallpaper, and the order of the switches" width="100%">
</picture>

**Windows, colors and icons**

- **Pickers**: a long list with a search field, for one choice or several. It is grouped by letters, Chinese names by their pinyin
- **Color picker**: common colors are one touch away, any other comes from the wheel or a color code
- **App icons**: the icons of installed apps in the shape of the Flyme home screen, only on Android
- **Tips**: a bubble with an arrow that explains a place on the page
- **Windows of your own**: you decide on the shade, the motion and the content

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="images/more-en-dark.webp">
  <img src="images/more-en-light.webp" alt="Four more pages: the wheels for the time, a picker with several cities chosen, the color picker, and a window made by the example" width="100%">
</picture>

<details>
<summary><b>All components and their names</b></summary>

<br>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="images/rest-en-dark.webp">
  <img src="images/rest-en-light.webp" alt="Four more pages: cards with headers, loading, a message at the bottom, and the colors of the theme" width="100%">
</picture>

| Group | Component | Name |
| :-- | :-- | :-- |
| **Theme** | Theme, colors, texts | `FlymeTheme`, `FlymeColors`, `FlymeTones`, `FlymeTexts` |
| **Pages** | Page, title menu | `FlymeScaffold`, `FlymeMenu` |
| | Tabs, sliding tabs | `FlymeTabs`, `FlymeSlideTabs` |
| | Bottom navigation | `FlymeBottomBar` |
| | Buttons, bottom button | `FlymeButton`, `FlymeFootButton` |
| | Messages | `rememberFlymeToast` |
| | Loading | `FlymeLoading` |
| | Progress bar, ring and button | `FlymeProgressBar`, `FlymeProgressRing`, `FlymeProgressButton` |
| | Empty state, page dots, notice | `FlymeEmpty`, `FlymePageDots`, `FlymeNotice` |
| | Number code | `FlymeCodeInput` |
| **Lists** | Card, header | `FlymeGroup`, `FlymeSection` |
| | Switch | `FlymeToggle` |
| | Rows, arrow at their end | `FlymeAction`, `FlymeCommand`, `FlymeArrow` |
| | Single choice | `FlymeChoice`, `FlymeChoiceSheet`, `FlymeRadio`, `FlymeRadioRow` |
| | Slider, slider with stops | `FlymeSeekBar`, `FlymeStepBar` |
| | Check mark | `FlymeCheck` |
| | Weekdays, chips, rating | `FlymeWeekdays`, `FlymeChips`, `FlymeRating` |
| | Selecting several | `FlymeSelectBar`, `FlymeSelectActions` |
| | Opening rows | `FlymeFold`, `FlymeFoldText` |
| | Badge | `FlymeBadge`, `FlymeBadgeBox` |
| **Panels** | Panel with its text and buttons | `FlymeSheet`, `FlymeDialogText`, `FlymePanelButton`, `FlymeFootAction` |
| | Text field | `FlymePanelInput` |
| | Actions | `FlymeActionSheet` |
| | Reordering | `FlymeOrderSheet` |
| | Time, date | `FlymeTimeSheet`, `FlymeDateSheet` |
| | Busy panel | `FlymeLoadingSheet` |
| **Windows** | Picker | `FlymePickerWindow`, `FlymePicker`, `FlymePickerBar`, `FlymeSearchField` |
| | Tip | `FlymeTip` |
| | Windows of your own | `FlymeWindow`, `FlymeScrim` |
| **Colors and icons** | Color picker | `FlymeColorItem`, `FlymeColorWindow`, `FlymeColorBar` |
| | Shape of icons | `FlymeIconShape` |
| **Only on Android** | App icon | `FlymeAppIcon` |
| | Sound of the wheels | `rememberFlymeTick` |

</details>

The components began as the `flyme-ui` module of [HyperGO](https://github.com/EggFine/HyperGO).

## Example app

The example app lists the components above. Each has a page on which it can be tried, in light and dark, in 简体中文 and English. Except on the web it does not need the network.

Download it from [Releases](https://github.com/EggFine/FlymeX/releases). The names begin with `FlymeX-Gallery` and end as below.

| System | End of the name | Notes |
| :-- | :-- | :-- |
| Android 8.0 or later | `android.apk` | Installs as it is, also over an older version |
| Windows, 64-bit | `windows-x64.msi`<br>`windows-x64.zip` | Installs without an administrator. Or unpack the zip and open `FlymeX.exe` in it |
| macOS, Apple silicon | `macos-arm64.dmg` | Open it and drag FlymeX into Applications |
| macOS, Intel | `macos-x64.dmg` | The same |
| Linux, 64-bit | `linux-x64.deb`<br>`linux-x64.tar.gz` | The deb is for Debian and Ubuntu with a desktop. Elsewhere unpack the other one and run `FlymeX/bin/FlymeX` |
| iPhone and iPad, iOS 15 or later | `ios-unsigned.ipa` | **Not signed, so it does not install as it is.** Sign it with your own Apple account first |
| Simulator of iPhone and iPad | `ios-simulator.zip` | Needs a Mac with Apple silicon and Xcode. Unpack it and drag `FlymeX.app` into the simulator |
| Web | `web.zip` | Unpack it into a folder of any website. Opening `index.html` from the disk does not work. The first time it shows Chinese, it downloads fonts from `fonts.gstatic.com` |

The versions for GPUI Kit and NSH have example apps of their own:

| Beginning of the name | Systems |
| :-- | :-- |
| `FlymeX-GPUI-Gallery` | Windows, macOS (Apple silicon), Linux |
| `FlymeX-NSH-Gallery` | Android, Windows, macOS 14 or later (Apple silicon), Linux, iPhone and iPad (not signed), simulator, web |

- **Windows says it protected your PC**: the app has no code signature that was paid for. Choose "More info" and then "Run anyway".
- **macOS cannot verify the app**: it is not notarized by Apple. Open it once, close the message, and choose "Open Anyway" in System Settings under Privacy & Security.
- **It does not open on Linux, or the window is empty**: the version for GPUI Kit needs a Vulkan driver, and without a graphics card also Ubuntu 24.04 or something newer. The one for NSH needs GTK 4, and Ubuntu 24.04 or something newer as well.
- **The Android app of the NSH version** is signed with a temporary key. Uninstall the old version before an update.

Choose a component from the list to open its page. The line below its title is its name in the code. Every release lists the SHA-256 of all files, so that you can check them.

## Setup

| Platform | Kotlin target | Needs |
| :-- | :-- | :-- |
| Android | `android` | Android 8.0 (API 26) or later |
| iOS, iPadOS | `iosArm64`, `iosSimulatorArm64` | A Mac with Xcode to build |
| macOS | `macosArm64`, or `jvm` | Apple silicon and a Mac with Xcode to build for `macosArm64` |
| Windows, Linux | `jvm` | JVM 17 |
| Web | `wasmJs`, `js` | A browser with WasmGC for `wasmJs`, `js` for older ones |

FlymeX is not on Maven yet. Use it as a composite build: put this repository beside the one of your app and add

```kotlin
// settings.gradle.kts
includeBuild("../FlymeX")

// build.gradle.kts of the app module. For several platforms this goes into the dependencies of commonMain
dependencies {
    implementation("com.eggfine.flymex:flymex:0.3.0")
}
```

> [!IMPORTANT]
> In a composite build both sides need the same version of the Android Gradle plugin, and should use the same version of Kotlin. Here these are 9.5.2 and 2.4.21, see [`gradle/libs.versions.toml`](../gradle/libs.versions.toml).

Apps without Compose can use another version. The components, sizes and colors are those of the Compose version, and each one describes how to add it.

| Framework | Language | Directory |
| :-- | :-- | :-- |
| [GPUI Kit](https://github.com/longbridge/gpui-kit) | Rust | [`gpui/`](../gpui/README.en.md) |
| [NSH](https://github.com/longbridge/nsh) | TSX | [`nsh/`](../nsh/README.en.md) |

## Usage

All components belong inside a `FlymeTheme`.

```kotlin
FlymeTheme {
    FlymeScaffold("Appearance", back = onBack) { padding ->
        Column(Modifier.verticalScroll(rememberScrollState()).padding(padding)) {
            FlymeSection("Feedback")
            FlymeGroup {
                FlymeToggle("Haptic feedback", checked = checked) { checked = it }
                FlymeAction("Ringtone", "Default") { openRingtones() }
                FlymeChoice("Animation speed", listOf("Slow", "Normal", "Fast"), speed) { speed = it }
            }
        }
    }
}
```

The [code of the example app](../example/shared/src/commonMain/kotlin/com/eggfine/flymex/example) shows every component in full.

## Questions

<details>
<summary><b>How do I translate the texts of the components</b></summary>

<br>

What the components say by themselves, such as OK, Search and Loading, is in English by default. Put your translations into `FlymeTexts` and pass it to `FlymeTheme`.

</details>

<details>
<summary><b>How do I keep it light or dark</b></summary>

<br>

`FlymeTheme` follows the system unless you pass `isDark`. The colors do not follow the wallpaper.

</details>

<details>
<summary><b>What differs between the platforms</b></summary>

<br>

- **App icons and the sound of the wheels** are there on Android only.
- **Haptic feedback** is there on phones, but not on the desktop. On the web, only some browsers on Android have it.
- **Messages outside of a page** are shown on Android only. Show them from within a `FlymeScaffold`.
- **The menu for selected text** has the look of Flyme on Android and on the desktop (JVM). iOS, macOS (`macosArm64`) and the web keep the menu of Compose, which on iOS is that of the system.
- **Initial letters in pickers**: on the desktop (JVM) and the web, rare Chinese characters and letters like Ø and Ł are listed under #.
- **Chinese on the web**: a browser does not give its fonts to a web app. Compose downloads the Noto fonts it needs, so such text takes a moment to appear for the first time.

</details>

<details>
<summary><b>My first page has nothing to go back to</b></summary>

<br>

Pass `null` as `back` of the `FlymeScaffold`, and the title bar has no arrow. This is what the first page of an app on iOS or the web needs, since such apps do not close themselves.

</details>

<details>
<summary><b>The list shows through behind my bottom bar</b></summary>

<br>

The content of a `FlymeScaffold` runs on behind the bottom bar and the navigation bar, so that a floating bar has no empty strip behind it. For a solid bar, give it `LocalFlymeColors.current.pageBackground` as its ground, as the page Bottom button of the example app does.

</details>

<details>
<summary><b>Can I use it together with Material</b></summary>

<br>

Yes. FlymeX depends on Compose Foundation only and does not bring Material along. `FlymeTheme` replaces the look of touches and the colors of selected text for everything inside it, so keep Material components outside of it or put another `MaterialTheme` around them.

</details>

## Building from source

You need JDK 21 and Android SDK 37.2.

```shell
./gradlew :example:shared:run              # open the example app on the desktop
./gradlew :example:android:installDebug    # install it on an Android phone
./gradlew :example:shared:wasmJsBrowserDevelopmentRun             # open it in a browser
./gradlew :example:shared:runDebugExecutableMacosArm64            # open it on a Mac without a JVM
./gradlew desktopTest                      # run the tests and draw every page into example/shared/build/screenshots
./gradlew :flymex:wasmJsBrowserTest        # run the same tests again in Chrome
./gradlew :flymex:iosSimulatorArm64Test    # and in the simulator of an iPhone, needs a Mac
./gradlew :example:shared:readmeImages     # draw the pictures of this page and the launcher icon again, needs the fonts Roboto and Noto Sans CJK SC
```

For an iPhone or iPad, open `example/ios/FlymeX.xcodeproj` in Xcode, choose your team and run it.

An app that you build yourself has another signature than the released one. Neither can be installed over the other.

The files of a release come from the Packages check on GitHub, except for the Android app, which is signed elsewhere. The version stands in `gradle/libs.versions.toml`. The apps for iOS, GPUI Kit and NSH carry it too, and the check fails when they differ.

```
flymex/            The library. Components are in commonMain, what all platforms but Android share is in skikoMain, the rest in a directory per platform
example/shared/    The pages of the example app, which also run on the desktop, on a Mac and in a browser
example/android/   Puts these pages into an Android app
example/ios/       Puts these pages into an app for iPhone and iPad
gpui/              The components and an example app for GPUI Kit
nsh/               The components and an example app for NSH
website/           The website. Its README tells how to deploy it on Cloudflare
```

A few rules:

- No pictures, texts or sounds from the Flyme firmware. Icons are drawn for this library, and texts come from the app by way of `FlymeTexts`.
- No Material, and nothing that only one app can use.
- A new component also goes into the example app. A test fails without it.

## Thanks

[Compose Multiplatform](https://github.com/JetBrains/compose-multiplatform) and [Jetpack Compose](https://github.com/androidx/androidx), both released under Apache-2.0. The idea of such a library follows [miuix](https://github.com/compose-miuix-ui/miuix).

## License and disclaimer

Copyright 2026 EggFine

FlymeX is released under the [Apache License 2.0](../LICENSE) and may be used in closed-source apps as well. It is a third-party open-source project and has nothing to do with Meizu. Flyme is a trademark of Meizu, and the license grants no right to use the name or the trademark.
