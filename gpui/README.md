# FlymeX for GPUI Kit

**简体中文** &emsp; [English](README.en.md)

给 [GPUI Kit](https://github.com/longbridge/gpui-kit) 应用用的 FlymeX。它用 Rust 把 Compose 版的主题和组件重新写了一遍，尺寸、颜色和动画参数相同。组件的行为、焦点和无障碍信息来自 GPUI Kit 的基础层，外观由 FlymeX 自己画。

> [!NOTE]
> FlymeX 是个人开发的非官方项目，与魅族没有关联，也未获得魅族的授权或认可。项目还在开发，接口会变。

## 接入

需要 Rust 1.95 或更新的版本。这个库还没有发布到 crates.io，请用 git 依赖：

```toml
[dependencies]
flymex-gpui = { git = "https://github.com/EggFine/FlymeX" }
gpui-kit = { version = "1.2.0", default-features = false, features = ["gpui-pre"] }
```

GPUI Kit 有两个引擎，应用只能选一个。默认是 `gpui-pre`。要用 `gpui-fast`，把两行都改掉：

```toml
[dependencies]
flymex-gpui = { git = "https://github.com/EggFine/FlymeX", default-features = false, features = ["gpui-fast"] }
gpui-kit = { version = "1.2.0", default-features = false, features = ["gpui-fast"] }
```

在 Linux 上，还要给 `gpui-kit` 加上 `x11` 才能在 X11 里打开窗口。

## 用法

打开窗口之前调用一次 `flymex_gpui::init`，窗口用 `gpui_kit::open_window` 打开。

```rust
use flymex_gpui::*;
use gpui_kit::*;

struct Settings {
    vibrate: bool,
    volume: f32,
    asks: bool,
}

impl Render for Settings {
    fn render(&mut self, _: &mut Window, cx: &mut Context<Self>) -> impl IntoElement {
        FlymeScaffold::new("settings", "Sound")
            .child(FlymeSection::new("Feedback"))
            .child(
                FlymeGroup::new()
                    .child(
                        FlymeToggle::new("vibrate", "Vibrate")
                            .checked(self.vibrate)
                            .on_change(cx.listener(|this, on: &bool, _, cx| {
                                this.vibrate = *on;
                                cx.notify();
                            })),
                    )
                    .child(
                        FlymeSeekBar::new(
                            "volume",
                            "Volume",
                            self.volume,
                            0.0..=100.0,
                            format!("{:.0}%", self.volume),
                        )
                        .on_change(cx.listener(|this, to: &f32, _, cx| {
                            this.volume = *to;
                            cx.notify();
                        })),
                    )
                    .child(FlymeAction::new("reset", "Reset").on_click(cx.listener(
                        |this, _, _, cx| {
                            this.asks = true;
                            cx.notify();
                        },
                    ))),
            )
            .child(
                FlymeSheet::new("ask", "Reset all sounds?")
                    .show(self.asks)
                    .on_dismiss(cx.listener(|this, _, _, cx| {
                        this.asks = false;
                        cx.notify();
                    }))
                    .child(FlymeDialogText::new("Your ringtones stay on the device.")),
            )
    }
}

fn main() {
    gpui_kit::platform::application().run(|cx: &mut App| {
        flymex_gpui::init(cx);
        gpui_kit::open_window(WindowOptions::default(), cx, |_, cx| {
            cx.new(|_| Settings {
                vibrate: true,
                volume: 60.0,
                asks: false,
            })
        })
        .detach();
        cx.activate(true);
    });
}
```

这段代码就是 [`examples/settings.rs`](crates/flymex-gpui/examples/settings.rs)，用 `cargo run -p flymex-gpui --example settings --features gpui-kit/x11` 可以运行。每个组件的写法见[组件展示的代码](crates/gallery/src)。

组件不保存选中的值。值由应用传入，变化时在回调里告诉应用。每个能操作的组件都要一个不重复的 id。

**颜色和文字**

默认跟随系统的浅色和深色。`FlymeTheme::set_mode(FlymeMode::Dark, cx)` 可以固定。组件自带的文字默认是英文，把翻译好的文字放进 `FlymeTexts`，传给 `FlymeTheme::set_texts`。

**键盘**

Tab 移动焦点，回车和空格按下按钮，方向键调整滑块、拨轮和标签，Esc 关闭面板和菜单。只有用键盘操作时才显示焦点框。

## 和 Compose 版的不同

组件的名称和 Compose 版一致。没有移植只有 Android 才有的 `FlymeAppIcon` 和 `rememberFlymeTick`。

- 没有触感和拨轮的声音，`rememberFlymeToast` 换成了 `FlymeToast::show` 和 `FlymeToast::done`。提示条要放在有 `FlymeScaffold` 的窗口里才会显示。
- 列表、菜单和选择窗口里的行在鼠标停留时有一层很淡的底色。
- 列表滚到头时没有回弹，也不支持从右到左的排版。
- 输入框的右键菜单是 GPUI Kit 自己的，不是 Flyme 的样子。
- 列表边缘的淡出是盖上一层底色，背景是图片时会看出来。
- 选择窗口只能按住标题栏拖下去关闭，不能拖列表关闭。
- 日期拨轮经过天数少的月份时，记得原来选的那一天。
- `FlymeIconShape` 给出一条路径，不能直接用来裁剪图片。

## 组件展示

每个组件一页，可以切换浅色和深色、简体中文和英文。

```shell
cd gpui
cargo run -p flymex-gallery
```

没有显示器也能把每一页画成 PNG，浅色和深色各一张，需要 Vulkan 驱动，用软件渲染的 lavapipe 也可以：

```shell
cargo run -p flymex-gallery --features screenshots -- --shots shots                      # 全部
cargo run -p flymex-gallery --features screenshots -- --shots shots FlymeSheet --english  # 名称里有 FlymeSheet 的，英文
```

## 测试

```shell
cargo fmt --all --check
cargo clippy --workspace --all-targets --features flymex-gallery/screenshots -- -D warnings
cargo test --workspace
```

测试会读取 Compose 版的 `FlymeTheme.kt`，两边的颜色不一致时不通过。新组件要同时放进组件展示，漏了测试也不会通过。

```
crates/flymex-gpui/    组件库
crates/gallery/        组件展示
```

## 许可证

Copyright 2026 EggFine

以 [Apache License 2.0](LICENSE) 发布。它是第三方开源项目，与魅族公司无关。Flyme 是魅族公司的商标，许可证不授予使用 Flyme 名称和商标的权利。这里没有 Flyme 固件里的图片、文字和声音，图标都是自己画的。
