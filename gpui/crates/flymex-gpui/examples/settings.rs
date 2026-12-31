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
