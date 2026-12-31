//! The wheels for time and date.

use std::{ops::RangeInclusive, rc::Rc};

use gpui_kit::{
    App, Bounds, ClickEvent, ElementId, Entity, FontWeight, InteractiveElement, IntoElement,
    ParentElement, RenderOnce, Role, ScrollDelta, SharedString, StatefulInteractiveElement, Styled,
    Window,
    accesskit::{Action, ActionData},
    base::TestSupportExt as _,
    div, fill, linear_color_stop, linear_gradient, point, px, size,
};

use crate::{
    FlymeSheet,
    anim::{How, Motion, bezier, ms, now, sub, sub_n},
    basics::{Change, Click, Done, medium, text},
    color::opened,
    glyph::drawing,
    panel::answers,
    seek::{Key, slider_key},
    slide::{Slide, Step},
    theme::{FlymeTheme, argb, mix},
    touch::{ring, shows_focus},
};

const ROWS: i32 = 5;
const ROW: f32 = 40.0;

/// Where a wheel stands. `at` counts rows, and a wheel that goes round counts on beyond its last value.
#[derive(Clone)]
pub(crate) struct Turn {
    at: Motion,
    /// The place and the row when the hand took hold.
    held: Option<(f32, f32)>,
    /// What the hand was seen at last, for the throw.
    seen: Vec<(f32, std::time::Instant)>,
}

impl Turn {
    fn new(row: f32) -> Self {
        Self {
            at: Motion::at(row),
            held: None,
            seen: Vec::new(),
        }
    }
}

type Go = Rc<dyn Fn(f32, &mut Window, &mut App)>;

struct Wheel {
    id: ElementId,
    state: Entity<Turn>,
    values: RangeInclusive<i32>,
    round: bool,
    unit: SharedString,
    name: SharedString,
    width: f32,
    apart: f32,
}

fn settle() -> How {
    How::Curve(ms(250), bezier(0.2, 0.0, 0.2, 1.0))
}

impl Wheel {
    #[allow(clippy::too_many_arguments)]
    fn new(
        id: ElementId,
        values: RangeInclusive<i32>,
        start: i32,
        round: bool,
        unit: SharedString,
        name: SharedString,
        window: &mut Window,
        cx: &mut App,
    ) -> Self {
        let first = *values.start();
        let state =
            window.use_keyed_state(id.clone(), cx, |_, _| Turn::new((start - first) as f32));
        Self {
            id,
            state,
            values,
            round,
            unit,
            name,
            width: 90.0,
            apart: 21.0,
        }
    }

    fn count(&self) -> i32 {
        self.values.end() - self.values.start() + 1
    }

    fn value(&self, cx: &App) -> i32 {
        value_at(self.state.read(cx).at.target(), &self.values, self.round)
    }

    fn draw(self, on_turn: Done, window: &mut Window, cx: &mut App) -> impl IntoElement + use<> {
        let look = FlymeTheme::look(window, cx);
        let c = look.colors;
        let pale = argb(if look.is_dark { 0x1AFFFFFF } else { 0x1A000000 });
        let value = self.value(cx);
        let mut motion = self.state.read(cx).at.clone();
        let at = motion.sample(window, cx);
        self.state.update(cx, |turn, _| turn.at = motion);
        let (count, round) = (self.count(), self.round);
        let (low, high) = (*self.values.start(), *self.values.end());
        let slide = Slide::new(sub(&self.id, "slide"), window, cx);
        let focus = window.use_keyed_state(sub(&self.id, "focus"), cx, |_, cx| cx.focus_handle());
        let focus = focus.read(cx).clone();
        let focused = shows_focus(&focus, window);

        let middle = at.round() as i32;
        let rows = (middle - 3..=middle + 3)
            .filter(|row| round || (0..count).contains(row))
            .map(|row| {
                let away = (row as f32 - at).abs();
                let s = (1.0 - 0.15 * away).max(0.0);
                let words = format!("{:02}", low + row.rem_euclid(count));
                div()
                    .absolute()
                    .left_0()
                    .right_0()
                    .h(px(ROW))
                    .top(px((row as f32 - at + (ROWS / 2) as f32) * ROW))
                    .flex()
                    .items_center()
                    .justify_center()
                    .child(
                        medium(
                            words,
                            mix(c.primary_text, pale, away.min(1.0)),
                            28.0 * s,
                            24.0 * s,
                        )
                        .whitespace_nowrap(),
                    )
            });
        let rows: Vec<_> = rows.collect();
        // The rows fade over one row at both ends. The end lies off the edge as in the menu.
        let ground = c.card_surface;
        let fades = drawing(move |bounds, window, _| {
            for top in [true, false] {
                let y = if top {
                    bounds.top()
                } else {
                    bounds.bottom() - px(ROW)
                };
                let area = Bounds::new(point(bounds.left(), y), size(bounds.size.width, px(ROW)));
                let (a, b) = if top { (1.0, 0.0) } else { (0.0, 1.0) };
                window.paint_quad(fill(
                    area,
                    linear_gradient(
                        180.0,
                        linear_color_stop(ground.opacity(a), 0.0),
                        linear_color_stop(ground.opacity(b), 1.0),
                    ),
                ));
            }
            if focused {
                let middle = Bounds::new(
                    point(bounds.left() + px(4.0), bounds.center().y - px(ROW / 2.0)),
                    size(bounds.size.width - px(8.0), px(ROW)),
                );
                window.paint_quad(ring(middle, gpui_kit::Corners::all(px(8.0)), c.accent));
            }
        });
        let fits = move |to: f32| {
            if round {
                to
            } else {
                to.clamp(0.0, (count - 1) as f32)
            }
        };
        let state = self.state.clone();
        // Goes to a row, from wherever the wheel is
        let go: Go = {
            let on_turn = on_turn.clone();
            Rc::new(move |to: f32, window, cx| {
                let time = now(cx);
                state.update(cx, |turn, cx| {
                    turn.at.go(fits(to).round(), settle(), time);
                    cx.notify();
                });
                on_turn(window, cx);
            })
        };
        // Asked anew each time, as several events can come before the next picture
        let here = {
            let state = self.state.clone();
            move |cx: &App| state.read(cx).at.target().round()
        };
        let (key_here, more_here, less_here) = (here.clone(), here.clone(), here.clone());
        let (keys, more, less, set, wheel) =
            (go.clone(), go.clone(), go.clone(), go.clone(), go.clone());
        let (hand_state, hand_focus) = (self.state.clone(), focus.clone());
        let scrolled = window.use_keyed_state(sub(&self.id, "scrolled"), cx, |_, _| 0.0f32);
        div()
            .id(sub(&self.id, "wheel"))
            .role(Role::SpinButton)
            .aria_label(self.name)
            .aria_value(format!("{value}"))
            .aria_numeric_value(value as f64)
            .aria_min_numeric_value(low as f64)
            .aria_max_numeric_value(high as f64)
            .track_focus(&focus.tab_stop(true))
            .on_key_down(move |event, window, cx| {
                let target = key_here(cx);
                let to = match slider_key(&event.keystroke.key) {
                    // Left and right belong to the wheels beside it, and up shows the value above
                    _ if matches!(event.keystroke.key.as_str(), "left" | "right") => return,
                    Some(Key::By(n)) => target - n,
                    Some(Key::Page(n)) => target - n * ROWS as f32,
                    Some(Key::First) => target - (target as i32).rem_euclid(count) as f32,
                    Some(Key::Last) => {
                        target - (target as i32).rem_euclid(count) as f32 + (count - 1) as f32
                    }
                    None => return,
                };
                cx.stop_propagation();
                keys(to, window, cx);
            })
            .on_a11y_action(Action::Increment, move |_, window, cx| {
                more(more_here(cx) + 1.0, window, cx)
            })
            .on_a11y_action(Action::Decrement, move |_, window, cx| {
                less(less_here(cx) - 1.0, window, cx)
            })
            .on_a11y_action(Action::SetValue, move |data, window, cx| {
                if let Some(ActionData::NumericValue(to)) = data {
                    set(
                        (*to as i32).clamp(low, high) as f32 - low as f32,
                        window,
                        cx,
                    );
                }
            })
            .on_scroll(move |event, window, cx| {
                cx.stop_propagation();
                // Small steps of a touchpad add up to rows, and one notch of a mouse is one row however many lines it stands for
                let way = match event.delta {
                    ScrollDelta::Lines(lines) => lines.y.clamp(-1.0, 1.0),
                    other => f32::from(other.pixel_delta(px(ROW)).y) / ROW,
                };
                let sum = *scrolled.read(cx) - way;
                // What is a hair away from a row counts as one
                let rows = (sum + 0.001 * sum.signum()).trunc();
                scrolled.update(cx, |left, _| *left = sum - rows);
                if rows != 0.0 {
                    wheel(here(cx) + rows, window, cx);
                }
            })
            .relative()
            .flex_none()
            .w(px(self.width))
            .h(px(ROW * ROWS as f32))
            .overflow_hidden()
            .children(rows)
            .child(fades.absolute().inset_0())
            .child(
                text(self.unit, c.primary_text, 12.0, 14.0)
                    .font_weight(FontWeight::BOLD)
                    .whitespace_nowrap()
                    .absolute()
                    .left(px(self.width / 2.0 + self.apart))
                    .top(px(ROW * ROWS as f32 / 2.0 - 7.0 + 4.5)),
            )
            .child(slide.area(
                0.0,
                |_, _, _| true,
                move |hand, window, cx| {
                    let time = now(cx);
                    match hand.step {
                        Step::Start => {
                            hand_focus.focus(window, cx);
                            hand_state.update(cx, |turn, cx| {
                                let here = turn.at.read(time).0;
                                turn.at.snap(here);
                                turn.held = Some((hand.at.y, here));
                                turn.seen = vec![(hand.at.y, time)];
                                cx.notify();
                            });
                        }
                        Step::Move => hand_state.update(cx, |turn, cx| {
                            if let Some((from, row)) = turn.held {
                                turn.at.snap(fits(row + (from - hand.at.y) / ROW));
                                turn.seen.retain(|(_, seen)| {
                                    time.saturating_duration_since(*seen) < ms(100)
                                });
                                turn.seen.push((hand.at.y, time));
                                cx.notify();
                            }
                        }),
                        Step::End => {
                            let to = hand_state.update(cx, |turn, _| {
                                let (from, row) = turn.held.take()?;
                                if (hand.at.y - from).abs() < 4.0 {
                                    // A click leads to the row that it hits
                                    return Some(
                                        row.round() + (hand.at.y / ROW).floor() - (ROWS / 2) as f32,
                                    );
                                }
                                let speed = turn.seen.first().map_or(0.0, |(y, seen)| {
                                    let time = time.saturating_duration_since(*seen).as_secs_f32();
                                    if time > 0.01 {
                                        (y - hand.at.y) / time
                                    } else {
                                        0.0
                                    }
                                });
                                // A throw goes on for a while
                                Some(turn.at.target() + (speed * 0.15 / ROW).clamp(-12.0, 12.0))
                            });
                            if let Some(to) = to {
                                go(to, window, cx);
                            }
                        }
                    }
                },
            ))
            .test_support()
    }
}

fn value_at(at: f32, values: &RangeInclusive<i32>, round: bool) -> i32 {
    let count = values.end() - values.start() + 1;
    let row = at.round() as i32;
    values.start()
        + if round {
            row.rem_euclid(count)
        } else {
            row.clamp(0, count - 1)
        }
}

/// TimePicker2 of Flyme in a panel: two wheels that go round, always with 24 hours.
#[derive(IntoElement)]
pub struct FlymeTimeSheet {
    id: ElementId,
    title: SharedString,
    hour: u32,
    minute: u32,
    show: bool,
    on_dismiss: Option<Click>,
    on_confirm: Option<Change<(u32, u32)>>,
}

impl FlymeTimeSheet {
    pub fn new(
        id: impl Into<ElementId>,
        title: impl Into<SharedString>,
        hour: u32,
        minute: u32,
    ) -> Self {
        Self {
            id: id.into(),
            title: title.into(),
            hour: hour.min(23),
            minute: minute.min(59),
            show: false,
            on_dismiss: None,
            on_confirm: None,
        }
    }

    pub fn show(mut self, show: bool) -> Self {
        self.show = show;
        self
    }

    pub fn on_dismiss(mut self, on: impl Fn(&ClickEvent, &mut Window, &mut App) + 'static) -> Self {
        self.on_dismiss = Some(Rc::new(on));
        self
    }

    /// Gets the hour and the minute. The panel closes only when the app stops showing it.
    pub fn on_confirm(mut self, on: impl Fn(&(u32, u32), &mut Window, &mut App) + 'static) -> Self {
        self.on_confirm = Some(Rc::new(on));
        self
    }
}

fn nothing() -> Click {
    Rc::new(|_, _, _| ())
}

impl RenderOnce for FlymeTimeSheet {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let round = opened(&self.id, self.show, window, cx);
        let texts = &look.texts;
        let mut wheel = |part, last, start: u32, unit: &SharedString| {
            let id = sub_n(&self.id, part, round);
            Wheel::new(
                id,
                0..=last,
                start as i32,
                true,
                unit.clone(),
                unit.clone(),
                window,
                cx,
            )
        };
        let hours = wheel("hour", 23, self.hour, &texts.hour);
        let minutes = wheel("minute", 59, self.minute, &texts.minute);
        let (h, m) = (hours.state.clone(), minutes.state.clone());
        let confirm: Click = match self.on_confirm {
            Some(on) => Rc::new(move |_, window, cx| {
                let hour = value_at(h.read(cx).at.target(), &(0..=23), true);
                let minute = value_at(m.read(cx).at.target(), &(0..=59), true);
                on(&(hour as u32, minute as u32), window, cx);
            }),
            None => nothing(),
        };
        let dismiss = self.on_dismiss.unwrap_or_else(nothing);
        let still: Done = Rc::new(|_, _| ());
        let close = dismiss.clone();
        FlymeSheet::new(self.id.clone(), self.title)
            .show(self.show)
            .gap(14.0)
            .on_dismiss(move |e, window, cx| close(e, window, cx))
            .child(
                div()
                    .flex()
                    .justify_center()
                    .min_h_0()
                    .overflow_hidden()
                    .child(hours.draw(still.clone(), window, cx))
                    .child(minutes.draw(still, window, cx)),
            )
            .child(answers(&self.id, 20.0, &look, dismiss, confirm))
    }
}

/// A day of the calendar. The month and the day count from 1.
#[derive(Clone, Copy, Debug, PartialEq, Eq, PartialOrd, Ord, Hash)]
pub struct FlymeDate {
    year: i32,
    month: u32,
    day: u32,
}

impl FlymeDate {
    /// `None` for a day that does not exist.
    pub fn new(year: i32, month: u32, day: u32) -> Option<Self> {
        let there = (1..=12).contains(&month) && (1..=days_in(year, month)).contains(&day);
        there.then_some(Self { year, month, day })
    }

    pub fn year(&self) -> i32 {
        self.year
    }

    pub fn month(&self) -> u32 {
        self.month
    }

    pub fn day(&self) -> u32 {
        self.day
    }
}

fn days_in(year: i32, month: u32) -> u32 {
    match month {
        2 if year % 4 == 0 && (year % 100 != 0 || year % 400 == 0) => 29,
        2 => 28,
        4 | 6 | 9 | 11 => 30,
        _ => 31,
    }
}

/// What can be chosen from the first to the last day.
#[derive(Clone, Copy)]
struct Limits {
    min: FlymeDate,
    max: FlymeDate,
}

impl Limits {
    fn months(&self, year: i32) -> RangeInclusive<i32> {
        let from = if year == self.min.year {
            self.min.month
        } else {
            1
        };
        let to = if year == self.max.year {
            self.max.month
        } else {
            12
        };
        from as i32..=to as i32
    }

    fn days(&self, year: i32, month: u32) -> RangeInclusive<i32> {
        let from = if (year, month) == (self.min.year, self.min.month) {
            self.min.day
        } else {
            1
        };
        let to = if (year, month) == (self.max.year, self.max.month) {
            self.max.day
        } else {
            days_in(year, month)
        };
        from as i32..=to as i32
    }

    /// The nearest one: first the year has to fit, then the month and then the day.
    fn fit(&self, year: i32, month: i32, day: i32) -> FlymeDate {
        let year = year.clamp(self.min.year, self.max.year);
        let months = self.months(year);
        let month = month.clamp(*months.start(), *months.end()) as u32;
        let days = self.days(year, month);
        FlymeDate {
            year,
            month,
            day: day.clamp(*days.start(), *days.end()) as u32,
        }
    }
}

type Shown = Rc<dyn Fn(&FlymeDate) -> SharedString>;

/// Where the wheels stand, and the day that was chosen last. A short month on the way does not take it away.
#[derive(Clone, Copy)]
struct Chosen {
    date: FlymeDate,
    day: i32,
}

/// DatePicker2 of Flyme in a panel: wheels for year, month and day, in this order in every language. The days follow the month
/// and the year.
#[derive(IntoElement)]
pub struct FlymeDateSheet {
    id: ElementId,
    title: SharedString,
    date: FlymeDate,
    limits: Limits,
    show: bool,
    shown: Option<Shown>,
    on_dismiss: Option<Click>,
    on_confirm: Option<Change<FlymeDate>>,
}

impl FlymeDateSheet {
    pub fn new(id: impl Into<ElementId>, title: impl Into<SharedString>, date: FlymeDate) -> Self {
        Self {
            id: id.into(),
            title: title.into(),
            date,
            limits: Limits {
                min: FlymeDate {
                    year: 1900,
                    month: 1,
                    day: 1,
                },
                max: FlymeDate {
                    year: 2099,
                    month: 12,
                    day: 31,
                },
            },
            show: false,
            shown: None,
            on_dismiss: None,
            on_confirm: None,
        }
    }

    pub fn show(mut self, show: bool) -> Self {
        self.show = show;
        self
    }

    /// Only what lies between these days can be chosen. Without them it is 1900 to 2099.
    pub fn between(mut self, first: FlymeDate, last: FlymeDate) -> Self {
        self.limits = Limits {
            min: first.min(last),
            max: first.max(last),
        };
        self
    }

    /// Writes the date into the title as the wheels turn, instead of the title given.
    pub fn shown(mut self, shown: impl Fn(&FlymeDate) -> SharedString + 'static) -> Self {
        self.shown = Some(Rc::new(shown));
        self
    }

    pub fn on_dismiss(mut self, on: impl Fn(&ClickEvent, &mut Window, &mut App) + 'static) -> Self {
        self.on_dismiss = Some(Rc::new(on));
        self
    }

    pub fn on_confirm(mut self, on: impl Fn(&FlymeDate, &mut Window, &mut App) + 'static) -> Self {
        self.on_confirm = Some(Rc::new(on));
        self
    }
}

impl RenderOnce for FlymeDateSheet {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let times = opened(&self.id, self.show, window, cx);
        let limits = self.limits;
        let first = limits.fit(self.date.year, self.date.month as i32, self.date.day as i32);
        let chosen = window.use_keyed_state(sub_n(&self.id, "date", times), cx, |_, _| Chosen {
            date: first,
            day: self.date.day as i32,
        });
        let Chosen { date: now_at, day } = *chosen.read(cx);
        let at = limits.fit(now_at.year, now_at.month as i32, day);
        let years = limits.min.year..=limits.max.year;
        let months = limits.months(at.year);
        let days = limits.days(at.year, at.month);
        let texts = look.texts.clone();
        let name = |i: usize, unit: &SharedString| {
            texts
                .date_names
                .get(i)
                .cloned()
                .unwrap_or_else(|| unit.clone())
        };
        let all_days = *days.end() - *days.start() + 1 == days_in(at.year, at.month) as i32;
        let base = sub_n(&self.id, "wheels", times);
        // Other values make another wheel, which stands at the same day again
        let part = |part: &'static str, values: &RangeInclusive<i32>| {
            ElementId::NamedChild(
                std::sync::Arc::new(sub(&base, part)),
                format!("{}-{}", values.start(), values.end()).into(),
            )
        };
        let mut year = Wheel::new(
            part("year", &years),
            years.clone(),
            at.year,
            years.end() - years.start() >= 4,
            texts.year.clone(),
            name(0, &texts.year),
            window,
            cx,
        );
        year.width = 120.0;
        year.apart = 36.0;
        let month = Wheel::new(
            part("month", &months),
            months.clone(),
            at.month as i32,
            months.end() - months.start() == 11,
            texts.month.clone(),
            name(1, &texts.month),
            window,
            cx,
        );
        let day = Wheel::new(
            part("day", &days),
            days.clone(),
            at.day as i32,
            all_days,
            texts.day.clone(),
            name(2, &texts.day),
            window,
            cx,
        );
        let read = {
            let wheels =
                [&year, &month, &day].map(|w| (w.state.clone(), w.values.clone(), w.round));
            Rc::new(move |cx: &App| {
                let [y, m, d] = [0, 1, 2].map(|i| {
                    let (state, values, round) = &wheels[i];
                    value_at(state.read(cx).at.target(), values, *round)
                });
                limits.fit(y, m, d)
            })
        };
        let turned = |by_day: bool| -> Done {
            let (read, chosen) = (read.clone(), chosen.clone());
            Rc::new(move |_, cx| {
                let date = read(cx);
                chosen.update(cx, |chosen, cx| {
                    chosen.date = date;
                    if by_day {
                        chosen.day = date.day as i32;
                    }
                    cx.notify();
                });
            })
        };
        let (year_turned, month_turned, day_turned) = (turned(false), turned(false), turned(true));
        let confirm: Click = match self.on_confirm {
            Some(on) => Rc::new(move |_, window, cx| {
                let date = read(cx);
                on(&date, window, cx);
            }),
            None => nothing(),
        };
        let title = self.shown.map_or(self.title, |shown| shown(&at));
        let dismiss = self.on_dismiss.unwrap_or_else(nothing);
        let close = dismiss.clone();
        FlymeSheet::new(self.id.clone(), title)
            .show(self.show)
            .gap(24.0)
            .on_dismiss(move |e, window, cx| close(e, window, cx))
            .child(
                div()
                    .flex()
                    .justify_center()
                    .min_h_0()
                    .overflow_hidden()
                    .child(year.draw(year_turned, window, cx))
                    .child(month.draw(month_turned, window, cx))
                    .child(day.draw(day_turned, window, cx)),
            )
            .child(answers(&self.id, 20.0, &look, dismiss, confirm))
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    fn date(year: i32, month: u32, day: u32) -> FlymeDate {
        FlymeDate::new(year, month, day).unwrap()
    }

    #[test]
    fn only_days_that_exist_can_be_made() {
        assert!(FlymeDate::new(2024, 2, 29).is_some());
        assert!(FlymeDate::new(2023, 2, 29).is_none());
        assert!(FlymeDate::new(1900, 2, 29).is_none());
        assert!(FlymeDate::new(2000, 2, 29).is_some());
        assert!(FlymeDate::new(2024, 13, 1).is_none());
    }

    #[test]
    fn the_nearest_day_within_the_limits_is_found() {
        let limits = Limits {
            min: date(2024, 3, 10),
            max: date(2025, 2, 20),
        };
        assert_eq!(limits.fit(2020, 1, 1), date(2024, 3, 10));
        assert_eq!(limits.fit(2025, 12, 31), date(2025, 2, 20));
        assert_eq!(limits.fit(2024, 4, 31), date(2024, 4, 30));
        assert_eq!(limits.months(2024), 3..=12);
        assert_eq!(limits.days(2025, 2), 1..=20);
    }

    #[test]
    fn a_wheel_goes_round_or_ends() {
        assert_eq!(value_at(24.0, &(0..=23), true), 0);
        assert_eq!(value_at(-1.0, &(0..=59), true), 59);
        assert_eq!(value_at(-1.0, &(3..=12), false), 3);
        assert_eq!(value_at(40.0, &(3..=12), false), 12);
    }
}
