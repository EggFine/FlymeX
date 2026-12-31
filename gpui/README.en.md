# FlymeX for GPUI Kit

[简体中文](README.md) &emsp; **English**

FlymeX for apps made with [GPUI Kit](https://github.com/longbridge/gpui-kit). It is the theme and the components of the Compose version, written again in Rust with the same sizes, colors and motion. Behavior, focus and accessibility come from the base layer of GPUI Kit, and FlymeX draws its own look.

> [!NOTE]
> FlymeX is an unofficial personal project. It is not affiliated with, authorized or endorsed by Meizu. It is still in development, and its API will change.

## Setup

It needs Rust 1.95 or newer. The library is not on crates.io yet, so use a git dependency:

```toml
[dependencies]
flymex-gpui = { git = "https://github.com/EggFine/FlymeX" }
gpui-kit = { version = "1.2.0", default-features = false, features = ["gpui-pre"] }
```

GPUI Kit has two engines, and an app picks one of them. The default is `gpui-pre`. For `gpui-fast`, change both lines:

```toml
[dependencies]
flymex-gpui = { git = "https://github.com/EggFine/FlymeX", default-features = false, features = ["gpui-fast"] }
gpui-kit = { version = "1.2.0", default-features = false, features = ["gpui-fast"] }
```

On Linux, `gpui-kit` also needs the feature `x11` to open a window in X11.

## Usage

Call `flymex_gpui::init` once before the first window, and open windows with `gpui_kit::open_window`.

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

This is [`examples/settings.rs`](crates/flymex-gpui/examples/settings.rs). Run it with `cargo run -p flymex-gpui --example settings --features gpui-kit/x11`. The [code of the gallery](crates/gallery/src) shows how each component is used.

Components do not keep the chosen value. The app passes it in and hears of a change in a callback. Every component that can be operated needs an id of its own.

**Colors and texts**

Light and dark follow the system. `FlymeTheme::set_mode(FlymeMode::Dark, cx)` fixes one of them. The texts inside the components are English by default. Put your translations into `FlymeTexts` and pass them to `FlymeTheme::set_texts`.

**Keyboard**

Tab moves the focus, Enter and Space press a button, the arrow keys move sliders, wheels and tabs, and Esc closes panels and menus. The focus ring only shows while the keyboard is in use.

## Differences from the Compose version

The components have the same names. `FlymeAppIcon` and `rememberFlymeTick`, which only exist on Android, are not ported.

- There are no haptics and no sound of the wheels. `FlymeToast::show` and `FlymeToast::done` take the place of `rememberFlymeToast`, and a message only shows in a window with a `FlymeScaffold`.
- Rows in lists, menus and the picker have a very light tone while the mouse rests on them.
- Lists do not bounce at their ends, and there is no right-to-left layout.
- The context menu of text fields is the one of GPUI Kit and does not look like Flyme.
- Lists fade at their edges under a layer in the color of the ground, which shows on top of a picture.
- The picker window is dragged shut by its title bar only, not by its list.
- The date wheels remember the chosen day while they pass a shorter month.
- `FlymeIconShape` gives a path and cannot clip a picture by itself.

## Gallery

One page for each component, in light and dark, in Simplified Chinese and English.

```shell
cd gpui
cargo run -p flymex-gallery
```

It can also draw every page to a PNG without a display, once in light and once in dark. This needs a Vulkan driver, and the software renderer lavapipe will do:

```shell
cargo run -p flymex-gallery --features screenshots -- --shots shots                      # all of them
cargo run -p flymex-gallery --features screenshots -- --shots shots FlymeSheet --english  # names with FlymeSheet, in English
```

## Tests

```shell
cargo fmt --all --check
cargo clippy --workspace --all-targets --features flymex-gallery/screenshots -- -D warnings
cargo test --workspace
```

A test reads `FlymeTheme.kt` of the Compose version and fails when the colors differ. A new component also goes into the gallery. A test fails without it.

```
crates/flymex-gpui/    the library
crates/gallery/        the gallery
```

## License

Copyright 2026 EggFine

Released under the [Apache License 2.0](LICENSE). It is a third-party open-source project and has nothing to do with Meizu. Flyme is a trademark of Meizu, and the license grants no right to use the name or the trademark. Nothing here comes from the Flyme firmware: the icons are drawn for this project.
