//! What the components do with a mouse and a keyboard, in a window that only exists in the test.

use std::{collections::BTreeSet, sync::Arc, time::Duration};

use flymex_gpui::*;
use gpui_kit::{
    AnyElement, AppContext as _, Context, ElementId, Entity, IntoElement, ParentElement, Render,
    Role, SharedString, Styled, TestAppContext, VisualTestContext, Window,
    base::input::InputState,
    div, point, px,
    test::{TestQueryExt as _, TestWindowExt as _},
};

type Draw = fn(&mut Page, &mut Window, &mut Context<Page>) -> AnyElement;

/// A page with a little of everything that a test may want to keep.
struct Page {
    draw: Draw,
    on: bool,
    number: f32,
    at: usize,
    clicks: usize,
    finished: usize,
    open: bool,
    days: BTreeSet<usize>,
    keys: Vec<SharedString>,
    words: SharedString,
    full: Option<SharedString>,
    date: Option<FlymeDate>,
    time: Option<(u32, u32)>,
    input: Option<Entity<InputState>>,
}

impl Render for Page {
    fn render(&mut self, window: &mut Window, cx: &mut Context<Self>) -> impl IntoElement {
        div().size_full().child((self.draw)(self, window, cx))
    }
}

fn open(draw: Draw, cx: &mut TestAppContext) -> (Entity<Page>, &mut VisualTestContext) {
    cx.update(|cx| {
        init(cx);
        FlymeTheme::set_mode(FlymeMode::Light, cx);
    });
    let (page, cx) = cx.add_window_view(|_, _| Page {
        draw,
        on: false,
        number: 50.0,
        at: 1,
        clicks: 0,
        finished: 0,
        open: false,
        days: BTreeSet::new(),
        keys: Vec::new(),
        words: "".into(),
        full: None,
        date: None,
        time: None,
        input: None,
    });
    settle(cx);
    (page, cx)
}

/// Lets everything that moves arrive.
fn settle(cx: &mut VisualTestContext) {
    for _ in 0..24 {
        cx.executor().advance_clock(Duration::from_millis(50));
        cx.update(|window, cx| window.render_frame(cx));
        cx.run_until_parked();
    }
}

fn part(id: &'static str, part: &'static str) -> ElementId {
    ElementId::NamedChild(Arc::new(id.into()), part.into())
}

fn click(id: impl Into<ElementId>, cx: &mut VisualTestContext) {
    let id = id.into();
    cx.update(|window, cx| window.click(id, cx));
    settle(cx);
}

fn press(key: &str, cx: &mut VisualTestContext) {
    cx.update(|window, cx| window.press(key, cx));
    settle(cx);
}

/// What Tab does in a window of GPUI Kit, which this one is not.
fn next(cx: &mut VisualTestContext) {
    cx.update(|window, cx| window.focus_next(cx));
    settle(cx);
}

/// Presses the mouse at one place of an element and lets it go at another, both as parts of its width.
fn drag(id: ElementId, from: f32, to: f32, cx: &mut VisualTestContext) {
    cx.update(|window, cx| {
        let area = window.find(id).bounds();
        let at = |part: f32| point(area.left() + area.size.width * part, area.center().y);
        window.drag(at(from), at(to), cx);
    });
    settle(cx);
}

#[gpui_kit::test]
fn a_toggle_flips_on_click_and_space(cx: &mut TestAppContext) {
    let (page, cx) = open(
        |page, _, cx| {
            FlymeToggle::new("wifi", "Wi-Fi")
                .checked(page.on)
                .on_change(cx.listener(|page, on, _, cx| {
                    page.on = *on;
                    page.clicks += 1;
                    cx.notify();
                }))
                .into_any_element()
        },
        cx,
    );
    cx.update(|window, _| {
        let row = window.find("wifi");
        assert_eq!(row.role(), Some(Role::Switch));
        assert_eq!(row.label(), Some("Wi-Fi"));
    });
    click("wifi", cx);
    assert!(page.read_with(cx, |page, _| page.on));
    press("space", cx);
    assert!(page.read_with(cx, |page, _| !page.on));
    assert_eq!(page.read_with(cx, |page, _| page.clicks), 2);
}

#[gpui_kit::test]
fn a_disabled_toggle_does_nothing(cx: &mut TestAppContext) {
    let (page, cx) = open(
        |page, _, cx| {
            FlymeToggle::new("wifi", "Wi-Fi")
                .checked(page.on)
                .enabled(false)
                .on_change(cx.listener(|page, on, _, _| page.on = *on))
                .into_any_element()
        },
        cx,
    );
    click("wifi", cx);
    press("space", cx);
    assert!(page.read_with(cx, |page, _| !page.on));
}

fn seek_bar(page: &mut Page, _: &mut Window, cx: &mut Context<Page>) -> AnyElement {
    div()
        .w(px(300.0))
        .child(
            FlymeSeekBar::new(
                "volume",
                "Volume",
                page.number,
                0.0..=100.0,
                format!("{}%", page.number),
            )
            .enabled(!page.on)
            .on_change(cx.listener(|page, to, _, cx| {
                page.number = *to;
                cx.notify();
            }))
            .on_finish({
                let page = cx.weak_entity();
                move |_, cx| {
                    page.update(cx, |page, _| page.finished += 1).ok();
                }
            }),
        )
        .into_any_element()
}

#[gpui_kit::test]
fn a_slider_moves_by_drag_and_arrow_keys(cx: &mut TestAppContext) {
    let (page, cx) = open(seek_bar, cx);
    drag(part("volume", "bar"), 0.5, 0.75, cx);
    // 268 wide: from 11 to 257 lie all values
    let number = page.read_with(cx, |page, _| page.number);
    assert!(
        (number - (201.0 - 11.0) / 246.0 * 100.0).abs() < 1.0,
        "{number}"
    );
    assert_eq!(page.read_with(cx, |page, _| page.finished), 1);
    press("right", cx);
    assert!((page.read_with(cx, |page, _| page.number) - number - 1.0).abs() < 0.01);
    press("home", cx);
    assert_eq!(page.read_with(cx, |page, _| page.number), 0.0);
    press("left", cx);
    assert_eq!(page.read_with(cx, |page, _| page.number), 0.0);
    drag(part("volume", "bar"), 0.5, 1.5, cx);
    assert_eq!(page.read_with(cx, |page, _| page.number), 100.0);
}

#[gpui_kit::test]
fn a_disabled_slider_stays(cx: &mut TestAppContext) {
    let (page, cx) = open(seek_bar, cx);
    page.update(cx, |page, cx| {
        page.on = true;
        cx.notify();
    });
    settle(cx);
    drag(part("volume", "bar"), 0.5, 0.9, cx);
    assert_eq!(page.read_with(cx, |page, _| page.number), 50.0);
}

#[gpui_kit::test]
fn a_step_bar_rests_only_at_its_stops(cx: &mut TestAppContext) {
    let (page, cx) = open(
        |page, _, cx| {
            FlymeStepBar::new("font", "Font size", page.at, 5)
                .on_select(cx.listener(|page, at, _, cx| {
                    page.at = *at;
                    page.clicks += 1;
                    cx.notify();
                }))
                .into_any_element()
        },
        cx,
    );
    drag(part("font", "bar"), 0.25, 0.7, cx);
    assert_eq!(page.read_with(cx, |page, _| page.at), 3);
    press("left", cx);
    assert_eq!(page.read_with(cx, |page, _| page.at), 2);
    press("end", cx);
    press("right", cx);
    assert_eq!(page.read_with(cx, |page, _| page.at), 4);
}

fn sheet(page: &mut Page, _: &mut Window, cx: &mut Context<Page>) -> AnyElement {
    div()
        .child(
            FlymeAction::new("open", "Open").on_click(cx.listener(|page, _, _, cx| {
                page.open = true;
                cx.notify();
            })),
        )
        .child(
            FlymeSheet::new("sheet", "Delete it?")
                .show(page.open)
                .on_dismiss(cx.listener(|page, _, _, cx| {
                    page.open = false;
                    page.clicks += 1;
                    cx.notify();
                }))
                .child(FlymeDialogText::new("It can be downloaded again."))
                .child(
                    FlymePanelButton::new("fine", "Fine")
                        .on_click(cx.listener(|page, _, _, _| page.finished += 1)),
                ),
        )
        .into_any_element()
}

#[gpui_kit::test]
fn a_sheet_closes_on_esc_and_gives_the_focus_back(cx: &mut TestAppContext) {
    let (page, cx) = open(sheet, cx);
    click("open", cx);
    cx.update(|window, _| assert!(window.try_find("fine").is_some()));
    press("escape", cx);
    assert!(page.read_with(cx, |page, _| !page.open));
    cx.update(|window, _| {
        assert!(
            window.try_find("fine").is_none(),
            "it is gone once it has left"
        );
        assert_eq!(window.find("open").focused(), Some(true));
    });
}

#[gpui_kit::test]
fn a_sheet_closes_on_the_scrim_and_not_on_itself(cx: &mut TestAppContext) {
    let (page, cx) = open(sheet, cx);
    click("open", cx);
    click("fine", cx);
    assert!(page.read_with(cx, |page, _| page.open && page.finished == 1));
    cx.simulate_click(point(px(20.0), px(20.0)), Default::default());
    settle(cx);
    assert!(page.read_with(cx, |page, _| !page.open && page.clicks == 1));
}

#[gpui_kit::test]
fn a_loading_sheet_closes_only_on_esc(cx: &mut TestAppContext) {
    let (page, cx) = open(
        |page, _, cx| {
            FlymeLoadingSheet::new("busy")
                .show(page.open)
                .on_dismiss(cx.listener(|page, _, _, cx| {
                    page.open = false;
                    cx.notify();
                }))
                .into_any_element()
        },
        cx,
    );
    page.update(cx, |page, cx| {
        page.open = true;
        cx.notify();
    });
    settle(cx);
    cx.simulate_click(point(px(20.0), px(20.0)), Default::default());
    settle(cx);
    assert!(page.read_with(cx, |page, _| page.open));
    press("escape", cx);
    assert!(page.read_with(cx, |page, _| !page.open));
}

#[gpui_kit::test]
fn a_menu_opens_closes_on_esc_and_does_what_it_says(cx: &mut TestAppContext) {
    let (page, cx) = open(
        |_, _, cx| {
            FlymeScaffold::new("page", "Page")
                .actions([
                    FlymeMenuItem::new("Share", cx.listener(|page, _, _, _| page.at = 7)),
                    FlymeMenuItem::new("Delete", cx.listener(|page, _, _, _| page.at = 8))
                        .destructive(),
                ])
                .into_any_element()
        },
        cx,
    );
    click(part("page", "more"), cx);
    cx.update(|window, _| assert!(window.try_find_by_label("Share").is_some()));
    press("escape", cx);
    cx.update(|window, _| assert!(window.try_find_by_label("Share").is_none()));
    click(part("page", "more"), cx);
    let at = cx.update(|window, _| window.find_by_label("Delete").bounds().center());
    cx.simulate_click(at, Default::default());
    settle(cx);
    assert_eq!(page.read_with(cx, |page, _| page.at), 8);
    cx.update(|window, _| assert!(window.try_find_by_label("Share").is_none()));
}

fn picker(page: &mut Page, _: &mut Window, cx: &mut Context<Page>) -> AnyElement {
    let items: Vec<_> = [
        ("bj", "北京"),
        ("berlin", "Berlin"),
        ("cd", "成都"),
        ("zh", "珠海"),
    ]
    .map(|(key, label)| FlymePickerItem::new(key, label))
    .into();
    let picker = FlymePicker::new("picker", "City", items, page.keys.clone())
        .on_cancel(cx.listener(|page, _, _, cx| {
            page.open = false;
            cx.notify();
        }))
        .on_confirm(cx.listener(|page, keys: &Vec<SharedString>, _, cx| {
            page.keys = keys.clone();
            page.open = false;
            cx.notify();
        }));
    FlymePickerWindow::new("window", "City")
        .show(page.open)
        .on_dismiss(cx.listener(|page, _, _, cx| {
            page.open = false;
            cx.notify();
        }))
        .content(|_, _| picker)
        .into_any_element()
}

#[gpui_kit::test]
fn a_picker_filters_and_confirms(cx: &mut TestAppContext) {
    let (page, cx) = open(picker, cx);
    page.update(cx, |page, cx| {
        page.open = true;
        cx.notify();
    });
    settle(cx);
    let there = |name: &'static str, cx: &mut VisualTestContext| {
        cx.update(|window, _| window.try_find_by_label(name).is_some())
    };
    assert!(there("北京", cx) && there("Berlin", cx) && there("珠海", cx));
    // The field is above the list, in the middle of the window
    let middle = cx.update(|window, _| window.viewport_size().width / 2.0);
    cx.simulate_click(point(middle, px(16.0 + 64.0 + 32.0)), Default::default());
    cx.update(|window, cx| window.input("ber", cx));
    settle(cx);
    assert!(there("Berlin", cx) && !there("北京", cx) && !there("珠海", cx));
    let at = cx.update(|window, _| window.find_by_label("Berlin").bounds().center());
    cx.simulate_click(at, Default::default());
    settle(cx);
    click(
        ElementId::NamedChild(Arc::new(part("picker", "bar")), "ok".into()),
        cx,
    );
    page.read_with(cx, |page, _| {
        assert_eq!(page.keys, ["berlin"]);
        assert!(!page.open);
    });
}

#[gpui_kit::test]
fn a_code_is_typed_on_the_pad_and_on_the_keyboard(cx: &mut TestAppContext) {
    let (page, cx) = open(
        |page, _, cx| {
            FlymeCodeInput::new("code", "Code", page.words.clone())
                .length(4)
                .on_change(cx.listener(|page, words: &SharedString, _, cx| {
                    page.words = words.clone();
                    cx.notify();
                }))
                .on_full(
                    cx.listener(|page, words: &SharedString, _, _| page.full = Some(words.clone())),
                )
                .into_any_element()
        },
        cx,
    );
    click(part("code", "key-1"), cx);
    click(part("code", "key-2"), cx);
    assert_eq!(page.read_with(cx, |page, _| page.words.clone()), "12");
    click(part("code", "delete"), cx);
    assert_eq!(page.read_with(cx, |page, _| page.words.clone()), "1");
    click(part("code", "code"), cx);
    for key in ["9", "a", "8", "7"] {
        press(key, cx);
    }
    page.read_with(cx, |page, _| {
        assert_eq!(page.words, "1987");
        assert_eq!(page.full.as_deref(), Some("1987"));
    });
}

#[gpui_kit::test]
fn a_time_is_set_with_the_arrow_keys(cx: &mut TestAppContext) {
    let (page, cx) = open(
        |page, _, cx| {
            FlymeTimeSheet::new("time", "Alarm", 23, 30)
                .show(page.open)
                .on_dismiss(cx.listener(|page, _, _, cx| {
                    page.open = false;
                    cx.notify();
                }))
                .on_confirm(cx.listener(|page, time, _, cx| {
                    page.time = Some(*time);
                    page.open = false;
                    cx.notify();
                }))
                .into_any_element()
        },
        cx,
    );
    page.update(cx, |page, cx| {
        page.open = true;
        cx.notify();
    });
    settle(cx);
    let hours = cx.update(|window, _| {
        window.find_all_by_role(Role::SpinButton)[0]
            .bounds()
            .center()
    });
    // The row in the middle: a click leaves it where it is and takes the focus
    cx.simulate_click(hours, Default::default());
    settle(cx);
    press("down", cx);
    click(part("time", "ok"), cx);
    assert_eq!(page.read_with(cx, |page, _| page.time), Some((0, 30)));
}

#[gpui_kit::test]
fn a_date_keeps_to_the_days_of_its_month(cx: &mut TestAppContext) {
    let (page, cx) = open(
        |page, _, cx| {
            FlymeDateSheet::new("date", "Day", FlymeDate::new(2023, 1, 31).expect("a day"))
                .show(page.open)
                .on_confirm(cx.listener(|page, date, _, _| page.date = Some(*date)))
                .into_any_element()
        },
        cx,
    );
    page.update(cx, |page, cx| {
        page.open = true;
        cx.notify();
    });
    settle(cx);
    let month = cx.update(|window, _| {
        window.find_all_by_role(Role::SpinButton)[1]
            .bounds()
            .center()
    });
    cx.simulate_click(month + point(px(0.0), px(40.0)), Default::default());
    settle(cx);
    click(part("date", "ok"), cx);
    assert_eq!(
        page.read_with(cx, |page, _| page.date),
        FlymeDate::new(2023, 2, 28)
    );
}

#[gpui_kit::test]
fn stars_are_given_by_click_and_key(cx: &mut TestAppContext) {
    let (page, cx) = open(
        |page, _, cx| {
            FlymeRating::new("stars", page.at as f32)
                .on_change(cx.listener(|page, at, _, cx| {
                    page.at = *at;
                    cx.notify();
                }))
                .into_any_element()
        },
        cx,
    );
    drag(ElementId::from("stars"), 0.1, 0.7, cx);
    assert_eq!(page.read_with(cx, |page, _| page.at), 4);
    press("left", cx);
    assert_eq!(page.read_with(cx, |page, _| page.at), 3);
}

#[gpui_kit::test]
fn tabs_follow_clicks_and_arrow_keys(cx: &mut TestAppContext) {
    let (page, cx) = open(
        |page, _, cx| {
            FlymeTabs::new("tabs", ["Day", "Week", "Month"], page.at)
                .on_select(cx.listener(|page, at, _, cx| {
                    page.at = *at;
                    cx.notify();
                }))
                .into_any_element()
        },
        cx,
    );
    click(part("tabs", "tab-2"), cx);
    assert_eq!(page.read_with(cx, |page, _| page.at), 2);
    press("left", cx);
    assert_eq!(page.read_with(cx, |page, _| page.at), 1);
    cx.update(|window, _| {
        assert_eq!(window.find(part("tabs", "tab-1")).selected(), Some(true));
        assert_eq!(window.find(part("tabs", "tab-1")).focused(), Some(true));
    });
}

#[gpui_kit::test]
fn weekdays_switch_by_click_and_by_drag(cx: &mut TestAppContext) {
    let (page, cx) = open(
        |page, _, cx| {
            div()
                .w(px(350.0))
                .child(
                    FlymeWeekdays::new("week", page.days.clone()).on_change(cx.listener(
                        |page, days: &BTreeSet<usize>, _, cx| {
                            page.days = days.clone();
                            cx.notify();
                        },
                    )),
                )
                .into_any_element()
        },
        cx,
    );
    click(part("week", "day-0"), cx);
    click(part("week", "day-1"), cx);
    assert_eq!(
        page.read_with(cx, |page, _| page.days.clone()),
        BTreeSet::from([0, 1])
    );
    // The same as in the test of the Kotlin version: 50 for each day, from the second to the fifth
    cx.update(|window, cx| window.drag(point(px(75.0), px(17.0)), point(px(225.0), px(17.0)), cx));
    settle(cx);
    assert_eq!(
        page.read_with(cx, |page, _| page.days.clone()),
        BTreeSet::from([0, 2, 3, 4])
    );
}

#[gpui_kit::test]
fn a_button_works_with_enter_and_not_while_disabled(cx: &mut TestAppContext) {
    let (page, cx) = open(
        |page, _, cx| {
            FlymeButton::new("go", "Go")
                .enabled(!page.on)
                .on_click(cx.listener(|page, _, _, _| page.clicks += 1))
                .into_any_element()
        },
        cx,
    );
    click("go", cx);
    press("enter", cx);
    assert_eq!(page.read_with(cx, |page, _| page.clicks), 2);
    page.update(cx, |page, cx| {
        page.on = true;
        cx.notify();
    });
    settle(cx);
    click("go", cx);
    assert_eq!(page.read_with(cx, |page, _| page.clicks), 2);
}

#[gpui_kit::test]
fn a_fold_lets_its_rows_out(cx: &mut TestAppContext) {
    let (page, cx) = open(
        |page, _, cx| {
            FlymeFold::new("fold", "More", page.on)
                .on_change(cx.listener(|page, on, _, cx| {
                    page.on = *on;
                    cx.notify();
                }))
                .child(FlymeToggle::new("inside", "Inside"))
                .into_any_element()
        },
        cx,
    );
    cx.update(|window, _| assert!(window.try_find("inside").is_none()));
    click(part("fold", "row"), cx);
    cx.update(|window, _| assert!(window.find("inside").bounds().size.height > px(40.0)));
    click(part("fold", "row"), cx);
    cx.update(|window, _| assert!(window.try_find("inside").is_none()));
    assert!(page.read_with(cx, |page, _| !page.on));
}

#[gpui_kit::test]
fn a_toast_shows_and_goes(cx: &mut TestAppContext) {
    let (_, cx) = open(
        |_, _, _| FlymeScaffold::new("page", "Page").into_any_element(),
        cx,
    );
    cx.update(|window, cx| {
        FlymeToast::show("Copied", window, cx);
        assert_eq!(FlymeToast::current(window, cx).as_deref(), Some("Copied"));
    });
    for _ in 0..8 {
        settle(cx);
    }
    cx.update(|window, cx| assert_eq!(FlymeToast::current(window, cx), None));
}

#[gpui_kit::test]
fn an_input_shows_what_it_is_given(cx: &mut TestAppContext) {
    let (page, cx) = open(
        |page, window, cx| {
            let input = page
                .input
                .get_or_insert_with(|| {
                    cx.new(|cx| InputState::new(window, cx).default_value("Phone"))
                })
                .clone();
            FlymePanelInput::new(&input)
                .label("Name")
                .into_any_element()
        },
        cx,
    );
    let input = page.read_with(cx, |page, _| page.input.clone().expect("the input"));
    cx.update(|window, cx| input.update(cx, |input, cx| input.focus(window, cx)));
    cx.update(|window, cx| window.input("!", cx));
    let value = cx.update(|_, cx| input.read(cx).value());
    assert!(value.contains("Phone") && value.contains('!'), "{value}");
}

#[gpui_kit::test]
fn arrow_keys_look_at_a_choice_and_enter_takes_it(cx: &mut TestAppContext) {
    let (page, cx) = open(
        |page, _, cx| {
            FlymeChoiceSheet::new("speed", "Speed", ["Slow", "Normal", "Fast"])
                .selected(page.at)
                .show(page.open)
                .on_select(cx.listener(|page, at, _, _| {
                    page.at = *at;
                    page.clicks += 1;
                }))
                .on_dismiss(cx.listener(|page, _, _, cx| {
                    page.open = false;
                    cx.notify();
                }))
                .into_any_element()
        },
        cx,
    );
    page.update(cx, |page, cx| {
        page.open = true;
        page.at = 0;
        cx.notify();
    });
    settle(cx);
    next(cx);
    press("down", cx);
    press("down", cx);
    page.read_with(cx, |page, _| {
        assert!(page.open, "looking does not close it");
        assert_eq!((page.at, page.clicks), (0, 0));
    });
    press("enter", cx);
    page.read_with(cx, |page, _| {
        assert!(!page.open);
        assert_eq!((page.at, page.clicks), (2, 1));
    });
}

#[gpui_kit::test]
fn arrow_keys_look_at_a_colour_and_space_takes_it(cx: &mut TestAppContext) {
    let (page, cx) = open(
        |_, _, cx| {
            FlymeColorItem::new("colour", "Colour", None)
                .on_confirm(cx.listener(|page, _, _, _| page.clicks += 1))
                .into_any_element()
        },
        cx,
    );
    next(cx);
    press("right", cx);
    assert_eq!(page.read_with(cx, |page, _| page.clicks), 0);
    press("space", cx);
    assert_eq!(page.read_with(cx, |page, _| page.clicks), 1);
}

fn spin(at: usize, cx: &mut VisualTestContext) -> gpui_kit::Point<gpui_kit::Pixels> {
    cx.update(|window, _| {
        window.find_all_by_role(Role::SpinButton)[at]
            .bounds()
            .center()
    })
}

#[gpui_kit::test]
fn a_short_month_on_the_way_does_not_take_the_day(cx: &mut TestAppContext) {
    let (page, cx) = open(
        |page, _, cx| {
            FlymeDateSheet::new("date", "Day", FlymeDate::new(2023, 1, 31).expect("a day"))
                .show(page.open)
                .on_confirm(cx.listener(|page, date, _, _| page.date = Some(*date)))
                .into_any_element()
        },
        cx,
    );
    page.update(cx, |page, cx| {
        page.open = true;
        cx.notify();
    });
    settle(cx);
    let month = spin(1, cx);
    cx.simulate_click(month, Default::default());
    settle(cx);
    press("down", cx);
    click(part("date", "ok"), cx);
    assert_eq!(
        page.read_with(cx, |page, _| page.date),
        FlymeDate::new(2023, 2, 28)
    );
    cx.simulate_click(month, Default::default());
    settle(cx);
    press("down", cx);
    click(part("date", "ok"), cx);
    assert_eq!(
        page.read_with(cx, |page, _| page.date),
        FlymeDate::new(2023, 3, 31)
    );
    // The day wheel itself does change it: from the 31st up to the 30th, which April has as well
    let day = spin(2, cx);
    cx.simulate_click(day, Default::default());
    settle(cx);
    press("up", cx);
    cx.simulate_click(month, Default::default());
    settle(cx);
    press("down", cx);
    press("down", cx);
    click(part("date", "ok"), cx);
    assert_eq!(
        page.read_with(cx, |page, _| page.date),
        FlymeDate::new(2023, 5, 30)
    );
}

#[gpui_kit::test]
fn a_wheel_adds_up_small_steps_and_counts_each_notch(cx: &mut TestAppContext) {
    let (page, cx) = open(
        |page, _, cx| {
            FlymeTimeSheet::new("time", "Alarm", 7, 30)
                .show(page.open)
                .on_confirm(cx.listener(|page, time, _, _| page.time = Some(*time)))
                .into_any_element()
        },
        cx,
    );
    page.update(cx, |page, cx| {
        page.open = true;
        cx.notify();
    });
    settle(cx);
    let position = spin(0, cx);
    let turn = |lines: f32, times: usize, cx: &mut VisualTestContext| {
        // All of them before the next picture
        cx.update(|window, cx| {
            for _ in 0..times {
                let event = gpui_kit::ScrollEvent {
                    position,
                    delta: gpui_kit::ScrollDelta::Lines(point(0.0, lines)),
                    ..Default::default()
                };
                window.dispatch_event(gpui_kit::PlatformInput::Scroll(event), cx);
            }
        });
        settle(cx);
        click(part("time", "ok"), cx);
        page.read_with(cx, |page, _| page.time.expect("a time").0)
    };
    assert_eq!(turn(-0.25, 3, cx), 7);
    assert_eq!(turn(-0.25, 1, cx), 8);
    // A notch is three lines on Linux and Windows
    assert_eq!(turn(-3.0, 3, cx), 11);
    assert_eq!(turn(1.0, 2, cx), 9);
}

#[gpui_kit::test]
fn the_cross_of_a_notice_does_not_open_it(cx: &mut TestAppContext) {
    let (page, cx) = open(
        |_, _, cx| {
            FlymeNotice::new("news", "Something is new")
                .on_click(cx.listener(|page, _, _, _| page.clicks += 1))
                .on_close(cx.listener(|page, _, _, _| page.finished += 1))
                .into_any_element()
        },
        cx,
    );
    let told =
        |cx: &mut VisualTestContext| page.read_with(cx, |page, _| (page.clicks, page.finished));
    click(part("news", "close"), cx);
    assert_eq!(told(cx), (0, 1));
    click("news", cx);
    assert_eq!(told(cx), (1, 1));
}

#[gpui_kit::test]
fn a_disabled_code_stays_while_delete_is_held(cx: &mut TestAppContext) {
    let (page, cx) = open(
        |page, _, cx| {
            FlymeCodeInput::new("code", "Code", page.words.clone())
                .length(4)
                .enabled(!page.on)
                .on_change(cx.listener(|page, words: &SharedString, _, cx| {
                    page.words = words.clone();
                    cx.notify();
                }))
                .into_any_element()
        },
        cx,
    );
    let mut hold = |disabled: bool| {
        page.update(cx, |page, cx| {
            page.words = "12".into();
            page.on = disabled;
            cx.notify();
        });
        settle(cx);
        let key = cx.update(|window, _| window.find(part("code", "delete")).bounds().center());
        cx.simulate_mouse_down(key, gpui_kit::MouseButton::Left, Default::default());
        settle(cx);
        let words = page.read_with(cx, |page, _| page.words.clone());
        cx.simulate_mouse_up(key, gpui_kit::MouseButton::Left, Default::default());
        settle(cx);
        words
    };
    assert_eq!(hold(true), "12");
    assert_eq!(hold(false), "");
}

#[gpui_kit::test]
fn a_panel_hands_the_focus_on_to_the_next_one(cx: &mut TestAppContext) {
    // `at` is 1 for the first panel and 2 for the second. The one drawn first is once the old and once the new one.
    for (first, second) in [(1, 2), (2, 1)] {
        let (page, cx) = open(
            |page, _, cx| {
                let panel =
                    |id: &'static str, number: usize, page: &Page, cx: &mut Context<Page>| {
                        FlymeSheet::new(id, id)
                            .show(page.at == number)
                            .on_dismiss(cx.listener(|page, _, _, cx| {
                                page.at = 0;
                                cx.notify();
                            }))
                            .child(FlymePanelButton::new(part(id, "in"), "Fine"))
                    };
                div()
                    .child(FlymeAction::new("open", "Open").on_click(cx.listener(
                        |page, _, _, cx| {
                            page.at = page.clicks;
                            cx.notify();
                        },
                    )))
                    .child(panel("one", 1, page, cx))
                    .child(panel("two", 2, page, cx))
                    .into_any_element()
            },
            cx,
        );
        page.update(cx, |page, cx| {
            page.at = 0;
            page.clicks = first;
            cx.notify();
        });
        settle(cx);
        click("open", cx);
        page.update(cx, |page, cx| {
            page.at = second;
            cx.notify();
        });
        settle(cx);
        cx.update(|window, _| {
            assert_eq!(window.find("open").focused(), Some(false));
        });
        // Only the panel that has the focus hears this
        press("escape", cx);
        assert_eq!(page.read_with(cx, |page, _| page.at), 0);
        cx.update(|window, _| {
            assert_eq!(window.find("open").focused(), Some(true));
        });
    }
}

#[gpui_kit::test]
fn space_counts_after_a_drag(cx: &mut TestAppContext) {
    let (page, cx) = open(
        |page, _, cx| {
            div()
                .w(px(300.0))
                .child(
                    FlymeToggle::new("wifi", "Wi-Fi")
                        .checked(page.on)
                        .on_change(cx.listener(|page, on, _, cx| {
                            page.on = *on;
                            page.clicks += 1;
                            cx.notify();
                        })),
                )
                .into_any_element()
        },
        cx,
    );
    next(cx);
    // From the switch to a place below the row, so that no click comes with it
    cx.update(|window, cx| {
        window.drag(point(px(255.0), px(27.0)), point(px(290.0), px(200.0)), cx)
    });
    settle(cx);
    assert!(page.read_with(cx, |page, _| page.on && page.clicks == 1));
    press("space", cx);
    assert!(page.read_with(cx, |page, _| !page.on && page.clicks == 2));
}

#[gpui_kit::test]
fn a_drag_ends_with_the_button_and_when_it_is_disabled(cx: &mut TestAppContext) {
    let (page, cx) = open(seek_bar, cx);
    let left = Some(gpui_kit::MouseButton::Left);
    let bar = cx.update(|window, _| window.find(part("volume", "bar")).bounds());
    let at = |part: f32| point(bar.left() + bar.size.width * part, bar.center().y);
    let number = |cx: &mut VisualTestContext| page.read_with(cx, |page, _| page.number);
    let disable = |on: bool, cx: &mut VisualTestContext| {
        page.update(cx, |page, cx| {
            page.on = on;
            cx.notify();
        });
        settle(cx);
    };
    cx.simulate_mouse_down(at(0.25), gpui_kit::MouseButton::Left, Default::default());
    cx.simulate_mouse_move(at(0.3), left, Default::default());
    settle(cx);
    let before = number(cx);
    disable(true, cx);
    disable(false, cx);
    cx.simulate_mouse_move(at(0.8), left, Default::default());
    settle(cx);
    assert_eq!(number(cx), before, "it was disabled under the hand");
    cx.simulate_mouse_up(at(0.8), gpui_kit::MouseButton::Left, Default::default());

    cx.simulate_mouse_down(at(0.25), gpui_kit::MouseButton::Left, Default::default());
    settle(cx);
    let (before, finished) = (number(cx), page.read_with(cx, |page, _| page.finished));
    cx.simulate_mouse_move(at(0.8), None, Default::default());
    cx.simulate_mouse_move(at(0.9), None, Default::default());
    settle(cx);
    assert_eq!(number(cx), before, "the button is not held any more");
    assert_eq!(page.read_with(cx, |page, _| page.finished), finished + 1);
}

#[gpui_kit::test]
fn a_click_on_what_is_chosen_is_told_as_well(cx: &mut TestAppContext) {
    let (page, cx) = open(
        |page, _, cx| {
            div()
                .child(
                    FlymeChips::one("size", ["Small", "Large"], Some(page.at)).on_select(
                        cx.listener(|page, at, _, cx| {
                            page.at = *at;
                            page.clicks += 1;
                            cx.notify();
                        }),
                    ),
                )
                .child(
                    FlymeRadioRow::new("row", "Row")
                        .selected(true)
                        .on_select(cx.listener(|page, _, _, _| page.finished += 1)),
                )
                .into_any_element()
        },
        cx,
    );
    click(part("size", "chip-1"), cx);
    assert_eq!(page.read_with(cx, |page, _| (page.at, page.clicks)), (1, 1));
    click(part("size", "chip-0"), cx);
    assert_eq!(page.read_with(cx, |page, _| (page.at, page.clicks)), (0, 2));
    click("row", cx);
    assert_eq!(page.read_with(cx, |page, _| page.finished), 1);
}

#[gpui_kit::test]
fn a_text_folds_again_when_it_changes(cx: &mut TestAppContext) {
    let (page, cx) = open(
        |page, _, _| {
            div()
                .w(px(200.0))
                .child(FlymeFoldText::new("words", page.words.clone()).lines(2))
                .into_any_element()
        },
        cx,
    );
    let high = |words: &str, cx: &mut VisualTestContext| {
        page.update(cx, |page, cx| {
            page.words = words.repeat(30).into();
            cx.notify();
        });
        settle(cx);
        cx.update(|window, _| window.find(part("words", "text")).bounds().size.height)
    };
    let folded = high("one and ", cx);
    click(part("words", "text"), cx);
    assert!(high("one and ", cx) > folded);
    assert_eq!(high("two and ", cx), folded);
}

#[gpui_kit::test]
fn other_names_bring_the_chosen_tab_back_to_the_middle(cx: &mut TestAppContext) {
    let (page, cx) = open(
        |page, _, _| {
            let names = (0..12).map(|i| format!("{}{i}", page.words));
            div()
                .w(px(page.number))
                .child(FlymeSlideTabs::new("tabs", names, 6))
                .into_any_element()
        },
        cx,
    );
    let off = |words: &str, wide: f32, cx: &mut VisualTestContext| {
        page.update(cx, |page, cx| {
            page.words = words.to_string().into();
            page.number = wide;
            cx.notify();
        });
        settle(cx);
        let tab = cx.update(|window, _| window.find(part("tabs", "tab-6")).bounds());
        (f32::from(tab.center().x) - wide / 2.0).abs()
    };
    assert!(off("Tab ", 300.0, cx) < 1.0);
    assert!(off("A long name ", 300.0, cx) < 1.0);
    assert!(off("A long name ", 420.0, cx) < 1.0);
}

#[gpui_kit::test]
fn enter_presses_the_button_of_a_sheet(cx: &mut TestAppContext) {
    let (page, cx) = open(sheet, cx);
    click("open", cx);
    next(cx);
    press("enter", cx);
    assert!(page.read_with(cx, |page, _| page.open && page.finished == 1));
}

#[test]
fn both_readmes_show_the_example_that_is_compiled() {
    let example = include_str!("../examples/settings.rs");
    for readme in [
        include_str!("../../../README.md"),
        include_str!("../../../README.en.md"),
    ] {
        assert!(readme.contains(example));
    }
}

#[gpui_kit::test]
fn two_panels_and_two_dots_do_not_share_a_name(cx: &mut TestAppContext) {
    let (_, cx) = open(
        |_, _, _| {
            div()
                .child(FlymeBadge::dot())
                .child(FlymeBadge::dot())
                .child(FlymeSheet::new("one", "One").show(true))
                .child(FlymeSheet::new("two", "Two").show(true))
                .into_any_element()
        },
        cx,
    );
    cx.update(|window, _| {
        assert_eq!(window.find_all_by_role(Role::Dialog).len(), 2);
        assert_eq!(
            window
                .within(part("one", "above"))
                .find_all("dialog-0")
                .len(),
            1
        );
        assert_eq!(
            window
                .within(part("two", "above"))
                .find_all("dialog-0")
                .len(),
            1
        );
    });
}
