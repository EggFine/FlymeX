//! Draws the pages into PNG files, without a window on any screen.

use std::{path::Path, sync::Arc, time::Duration};

use flymex_gpui::{FlymeMode, FlymeTheme, FlymeToast};
use gpui_kit::{
    AppContext as _, Bounds, Entity, HeadlessAppContext, Point, WindowBounds, WindowOptions, px,
    size, test::TestWindowExt as _,
};

use crate::{Gallery, Open, components::COMPONENTS};

/// What a page shows above itself, for a second picture with that name.
fn above(key: &str) -> &'static [(&'static str, Open)] {
    match key {
        "FlymeChoice" => &[("sheet", Open::Choice)],
        "FlymeSheet" => &[("two", Open::Confirm), ("one", Open::Notice)],
        "FlymePanelInput" => &[("open", Open::Input)],
        "FlymeActionSheet" => &[("open", Open::Actions)],
        "FlymeOrderSheet" => &[("open", Open::Order)],
        "FlymeTimeSheet" => &[("open", Open::Time)],
        "FlymeDateSheet" => &[("title", Open::Birthday), ("limits", Open::Pickup)],
        "FlymeLoadingSheet" => &[("words", Open::Busy)],
        "FlymePicker" => &[("one", Open::One), ("several", Open::Several)],
        "FlymeWindow" => &[("open", Open::Window)],
        "FlymeColorItem" => &[("wheel", Open::Color)],
        "FlymeTip" => &[
            ("icon", Open::Tip(0)),
            ("short", Open::Tip(1)),
            ("left", Open::Tip(2)),
        ],
        _ => &[],
    }
}

/// `<folder> [part of a name]`: every page in light and dark, or only those with the name.
pub fn draw(arguments: &[String]) {
    let folder = Path::new(arguments.first().map_or("shots", String::as_str));
    let only = arguments.get(1).cloned().unwrap_or_default();
    let chinese = !arguments.iter().any(|word| word == "--english");
    let only = if only == "--english" {
        String::new()
    } else {
        only
    };
    std::fs::create_dir_all(folder).expect("the folder for the pictures");
    let mut cx = HeadlessAppContext::with_platform(
        gpui_kit::platform::current_platform(true).text_system(),
        Arc::new(()),
        gpui_kit::platform::current_headless_renderer,
    );
    cx.update(flymex_gpui::init);
    let options = WindowOptions {
        window_bounds: Some(WindowBounds::Windowed(Bounds::new(
            Point::default(),
            size(px(400.0), px(860.0)),
        ))),
        focus: false,
        show: false,
        ..Default::default()
    };
    let slot = std::rc::Rc::new(std::cell::RefCell::new(None::<Entity<Gallery>>));
    let made = slot.clone();
    let task = cx.update(|cx| {
        gpui_kit::open_window(options, cx, move |window, cx| {
            let gallery = cx.new(|cx| Gallery::new(chinese, window, cx));
            *made.borrow_mut() = Some(gallery.clone());
            gallery
        })
    });
    cx.run_until_parked();
    drop(task);
    let gallery = slot.borrow().clone().expect("the gallery");
    let handle = cx.update(|cx| cx.windows()[0]);
    cx.simulate_window_scale_factor_change(handle, 2.0);

    let settle = |cx: &mut HeadlessAppContext, frames: usize| {
        for _ in 0..frames {
            cx.advance_clock(Duration::from_millis(50));
            cx.update_window(handle, |_, window, cx| window.render_frame(cx))
                .expect("the window");
            cx.run_until_parked();
        }
    };
    let mut count = 0;
    let mut save = |cx: &mut HeadlessAppContext, name: String| {
        let picture = cx.capture_screenshot(handle).expect("a picture");
        let path = folder.join(format!("{name}.png"));
        picture.save(&path).expect("the file");
        count += 1;
    };
    for (mode, look) in [(FlymeMode::Light, "light"), (FlymeMode::Dark, "dark")] {
        cx.update(|cx| FlymeTheme::set_mode(mode, cx));
        if "home".contains(&only) {
            cx.update(|cx| gallery.update(cx, |g, cx| g.go(None, cx)));
            settle(&mut cx, 4);
            save(&mut cx, format!("home-{look}"));
        }
        for component in COMPONENTS.iter().filter(|c| c.key().contains(&only)) {
            let key = component.key();
            cx.update(|cx| gallery.update(cx, |g, cx| g.go(Some(component), cx)));
            settle(&mut cx, 14);
            save(&mut cx, format!("{key}-{look}"));
            for (name, open) in above(key) {
                cx.update(|cx| {
                    gallery.update(cx, |g, cx| {
                        g.open = Some(*open);
                        cx.notify();
                    })
                });
                if *open == Open::Input {
                    let name = if chinese { "我的手机" } else { "My phone" };
                    cx.update_window(handle, |_, window, cx| {
                        let state = gallery.read(cx).name.clone();
                        state.update(cx, |state, cx| state.set_value(name, window, cx));
                    })
                    .ok();
                }
                settle(&mut cx, 16);
                save(&mut cx, format!("{key}-{name}-{look}"));
                cx.update(|cx| {
                    gallery.update(cx, |g, cx| {
                        g.open = None;
                        cx.notify();
                    })
                });
                settle(&mut cx, 16);
            }
            if key == "FlymeScaffold" {
                cx.update_window(handle, |_, window, cx| {
                    let more = gpui_kit::ElementId::NamedChild(Arc::new(key.into()), "more".into());
                    window.click(more, cx);
                })
                .ok();
                settle(&mut cx, 14);
                save(&mut cx, format!("{key}-menu-{look}"));
                cx.update_window(handle, |_, window, cx| window.press("escape", cx))
                    .ok();
                settle(&mut cx, 14);
                save(&mut cx, format!("{key}-focus-{look}"));
            }
            if key == "FlymeToast" {
                for (name, done) in [("bottom", false), ("done", true)] {
                    cx.update_window(handle, |_, window, cx| {
                        let words = if chinese { "已保存" } else { "Saved" };
                        if done {
                            FlymeToast::done(words, window, cx)
                        } else {
                            FlymeToast::show(words, window, cx)
                        }
                    })
                    .ok();
                    settle(&mut cx, 12);
                    save(&mut cx, format!("{key}-{name}-{look}"));
                    settle(&mut cx, 80);
                }
            }
            if key == "FlymeSelectBar" {
                cx.update(|cx| {
                    gallery.update(cx, |g, cx| {
                        g.chosen = Some([0, 2].into());
                        cx.notify();
                    })
                });
                settle(&mut cx, 10);
                save(&mut cx, format!("{key}-choosing-{look}"));
                cx.update(|cx| gallery.update(cx, |g, _| g.chosen = None));
            }
        }
    }
    println!("{count} pictures in {}", folder.display());
}
