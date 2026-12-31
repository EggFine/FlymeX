use std::{cell::Cell, ops::RangeInclusive, rc::Rc};

use gpui_kit::{
    App, Bounds, ClickEvent, ElementId, InteractiveElement, IntoElement, ParentElement, Pixels,
    RenderOnce, Role, SharedString, StatefulInteractiveElement, StyleRefinement, Styled, Window,
    accesskit::{Action, ActionData},
    base::{A11yDisabledExt as _, StyledExt as _, TestSupportExt as _},
    div, fill, point,
    prelude::FluentBuilder,
    px, size,
};

use crate::{
    anim::{How, Motion, bezier, follow, ms, now, sub},
    basics::{Change, Click, Done, medium, styled, text_button},
    glyph::{drawing, paint_disc},
    slide::{Slide, Step},
    theme::{FlymeLook, FlymeTheme},
    touch::{ring, shows_focus},
};

const RADIUS: f32 = 11.0;

/// What an arrow key asks of a slider, in small steps, large ones or up to an end.
pub(crate) enum Key {
    By(f32),
    Page(f32),
    First,
    Last,
}

pub(crate) fn slider_key(key: &str) -> Option<Key> {
    Some(match key {
        "left" | "down" => Key::By(-1.0),
        "right" | "up" => Key::By(1.0),
        "pagedown" => Key::Page(-1.0),
        "pageup" => Key::Page(1.0),
        "home" => Key::First,
        "end" => Key::Last,
        _ => return None,
    })
}

#[allow(clippy::too_many_arguments)]
fn heading(
    id: &ElementId,
    title: SharedString,
    label: Option<(SharedString, Option<Click>)>,
    on_reset: Option<Click>,
    enabled: bool,
    look: &FlymeLook,
    window: &mut Window,
    cx: &mut App,
) -> gpui_kit::Div {
    let c = look.colors;
    let pad = gpui_kit::Edges {
        top: px(10.0),
        bottom: px(10.0),
        ..Default::default()
    };
    let mut touch = |part, words, enabled, on: Click| {
        text_button(
            sub(id, part),
            words,
            c.accent,
            (13.0, 18.0),
            pad,
            enabled,
            look,
            Some(on),
            window,
            cx,
        )
    };
    let reset = on_reset.map(|on| touch("reset", look.texts.reset.clone(), true, on));
    let label = label.map(|(words, on)| match on {
        Some(on) => touch("label", words, enabled, on).into_any_element(),
        None => medium(words, c.accent, 13.0, 18.0)
            .flex_none()
            .py(px(10.0))
            .into_any_element(),
    });
    div()
        .w_full()
        .min_h(px(38.0))
        .flex()
        .items_center()
        .gap(px(12.0))
        .child(
            medium(title, c.secondary_text, 13.0, 18.0)
                .flex_1()
                .min_w_0(),
        )
        .children(reset)
        .children(label)
}

/// Flyme's filled seek bar has a track 22 high, a dot of 14 within the filled part and no thumb outside of it. The label is its
/// value in words, and a click on it can lead to an exact one. The arrow keys move it by [`FlymeSeekBar::step`].
#[derive(IntoElement)]
pub struct FlymeSeekBar {
    id: ElementId,
    title: SharedString,
    label: SharedString,
    value: f32,
    range: RangeInclusive<f32>,
    step: Option<f32>,
    enabled: bool,
    style: StyleRefinement,
    on_change: Option<Change<f32>>,
    on_finish: Option<Done>,
    on_label_click: Option<Click>,
    on_reset: Option<Click>,
}

impl FlymeSeekBar {
    pub fn new(
        id: impl Into<ElementId>,
        title: impl Into<SharedString>,
        value: f32,
        range: RangeInclusive<f32>,
        label: impl Into<SharedString>,
    ) -> Self {
        Self {
            id: id.into(),
            title: title.into(),
            label: label.into(),
            value,
            range,
            step: None,
            enabled: true,
            style: StyleRefinement::default(),
            on_change: None,
            on_finish: None,
            on_label_click: None,
            on_reset: None,
        }
    }

    /// How far an arrow key goes. A hundredth of the range, unless told otherwise.
    pub fn step(mut self, step: f32) -> Self {
        self.step = Some(step);
        self
    }

    pub fn enabled(mut self, enabled: bool) -> Self {
        self.enabled = enabled;
        self
    }

    pub fn on_change(mut self, on: impl Fn(&f32, &mut Window, &mut App) + 'static) -> Self {
        self.on_change = Some(Rc::new(on));
        self
    }

    /// Follows when the mouse or the key is let go.
    pub fn on_finish(mut self, on: impl Fn(&mut Window, &mut App) + 'static) -> Self {
        self.on_finish = Some(Rc::new(on));
        self
    }

    pub fn on_label_click(
        mut self,
        on: impl Fn(&ClickEvent, &mut Window, &mut App) + 'static,
    ) -> Self {
        self.on_label_click = Some(Rc::new(on));
        self
    }

    pub fn on_reset(mut self, on: impl Fn(&ClickEvent, &mut Window, &mut App) + 'static) -> Self {
        self.on_reset = Some(Rc::new(on));
        self
    }
}

styled!(FlymeSeekBar, FlymeStepBar);

/// While it is held the whole bar is a little larger.
fn swell(id: &ElementId, slide: &Slide, window: &mut Window, cx: &mut App) -> f32 {
    let to = if slide.active(cx) { 1.05 } else { 1.0 };
    follow(
        sub(id, "swell"),
        to,
        |_| How::Spring(0.89, 250.0),
        window,
        cx,
    )
}

/// `bounds`, as large as `s` makes them around their middle.
fn grown(bounds: Bounds<Pixels>, s: f32) -> Bounds<Pixels> {
    let size = size(bounds.size.width * s, bounds.size.height * s);
    Bounds::centered_at(bounds.center(), size)
}

impl RenderOnce for FlymeSeekBar {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let (c, tones, enabled) = (look.colors, look.tones, self.enabled);
        let (low, high) = (*self.range.start(), *self.range.end());
        let span = high - low;
        let position = if span > 0.0 {
            ((self.value - low) / span).clamp(0.0, 1.0)
        } else {
            0.0
        };
        let bar = sub(&self.id, "bar");
        let slide = Slide::new(sub(&self.id, "slide"), window, cx).only_while(enabled, cx);
        let swell = swell(&self.id, &slide, window, cx);
        let focus = window.use_keyed_state(sub(&self.id, "focus"), cx, |_, cx| cx.focus_handle());
        let focus = focus.read(cx).clone();
        let focused = shows_focus(&focus, window);
        let head = heading(
            &self.id,
            self.title.clone(),
            Some((self.label.clone(), self.on_label_click)),
            self.on_reset,
            enabled,
            &look,
            window,
            cx,
        );
        let step = self.step.unwrap_or(span / 100.0);
        let (change, finish, value) = (self.on_change, self.on_finish, self.value);
        let area = enabled.then(|| {
            let (change, finish, focus) = (change.clone(), finish.clone(), focus.clone());
            slide.area(
                0.0,
                |_, _, _| true,
                move |hand, window, cx| {
                    if hand.step == Step::Start {
                        focus.focus(window, cx);
                    }
                    if hand.step == Step::End {
                        if let Some(finish) = &finish {
                            finish(window, cx);
                        }
                        return;
                    }
                    let at = (hand.at.x - RADIUS) / (hand.width - 2.0 * RADIUS).max(1.0);
                    if let Some(change) = &change {
                        change(&(low + span * at.clamp(0.0, 1.0)), window, cx);
                    }
                },
            )
        });
        let tell = move |to: f32, window: &mut Window, cx: &mut App| {
            if let Some(change) = &change {
                change(&to.clamp(low, high), window, cx);
            }
            if let Some(finish) = &finish {
                finish(window, cx);
            }
        };
        let tell = Rc::new(tell);
        let by = {
            let tell = tell.clone();
            move |steps: f32, window: &mut Window, cx: &mut App| {
                tell(value + step * steps, window, cx)
            }
        };
        let by = Rc::new(by);
        let picture = drawing(move |bounds, window, _| {
            let area = grown(bounds, swell);
            let radius = px(RADIUS * swell);
            let track = Bounds::new(
                point(area.left(), area.center().y - radius),
                size(area.size.width, radius * 2.0),
            );
            window.paint_quad(fill(track, tones.track).corner_radii(radius));
            let long = radius * 2.0 + (track.size.width - radius * 2.0) * position;
            let filled = Bounds::new(track.origin, size(long, track.size.height));
            let ink = if enabled {
                c.accent
            } else {
                c.accent.opacity(0.2)
            };
            window.paint_quad(fill(filled, ink).corner_radii(radius));
            let dot = point(track.left() + long - radius, area.center().y);
            paint_disc(dot, 7.0 * swell, tones.on_brand, window);
            if focused {
                let out = track.dilate(px(3.0));
                window.paint_quad(ring(
                    out,
                    gpui_kit::Corners::all(radius + px(3.0)),
                    c.accent,
                ));
            }
        });
        div()
            .w_full()
            .px(px(16.0))
            .pb(px(20.0))
            .child(head)
            .child(
                div()
                    .id(bar)
                    .role(Role::Slider)
                    .aria_label(self.title)
                    .aria_value(self.label)
                    .aria_numeric_value(value as f64)
                    .aria_min_numeric_value(low as f64)
                    .aria_max_numeric_value(high as f64)
                    .aria_numeric_value_step(step as f64)
                    .relative()
                    .w_full()
                    .h(px(30.0))
                    .child(picture.absolute().inset_0())
                    .children(area)
                    .when(enabled, |el| {
                        let (more, less) = (by.clone(), by.clone());
                        let set = tell.clone();
                        el.track_focus(&focus.tab_stop(true))
                            .on_key_down(move |event, window, cx| {
                                let Some(key) = slider_key(&event.keystroke.key) else {
                                    return;
                                };
                                cx.stop_propagation();
                                match key {
                                    Key::By(n) => by(n, window, cx),
                                    Key::Page(n) => by(n * 10.0, window, cx),
                                    Key::First => tell(low, window, cx),
                                    Key::Last => tell(high, window, cx),
                                }
                            })
                            .on_a11y_action(Action::Increment, move |_, window, cx| {
                                more(1.0, window, cx)
                            })
                            .on_a11y_action(Action::Decrement, move |_, window, cx| {
                                less(-1.0, window, cx)
                            })
                            .on_a11y_action(Action::SetValue, move |data, window, cx| {
                                if let Some(ActionData::NumericValue(to)) = data {
                                    set(*to as f32, window, cx);
                                }
                            })
                    })
                    .test_support()
                    .a11y_disabled(!enabled),
            )
            .refine_style(&self.style)
    }
}

/// StepSeekBar: a slider with a number of stops that cannot rest between them. The labels stand above the stops, one for each.
#[derive(IntoElement)]
pub struct FlymeStepBar {
    id: ElementId,
    title: SharedString,
    selected: usize,
    stops: usize,
    labels: Vec<SharedString>,
    enabled: bool,
    style: StyleRefinement,
    on_select: Option<Change<usize>>,
    on_finish: Option<Done>,
    on_reset: Option<Click>,
}

impl FlymeStepBar {
    pub fn new(
        id: impl Into<ElementId>,
        title: impl Into<SharedString>,
        selected: usize,
        stops: usize,
    ) -> Self {
        Self {
            id: id.into(),
            title: title.into(),
            selected,
            stops,
            labels: Vec::new(),
            enabled: true,
            style: StyleRefinement::default(),
            on_select: None,
            on_finish: None,
            on_reset: None,
        }
    }

    pub fn labels(mut self, labels: impl IntoIterator<Item = impl Into<SharedString>>) -> Self {
        self.labels = labels.into_iter().map(Into::into).collect();
        self
    }

    pub fn enabled(mut self, enabled: bool) -> Self {
        self.enabled = enabled;
        self
    }

    pub fn on_select(mut self, on: impl Fn(&usize, &mut Window, &mut App) + 'static) -> Self {
        self.on_select = Some(Rc::new(on));
        self
    }

    /// Follows when the mouse or the key is let go.
    pub fn on_finish(mut self, on: impl Fn(&mut Window, &mut App) + 'static) -> Self {
        self.on_finish = Some(Rc::new(on));
        self
    }

    pub fn on_reset(mut self, on: impl Fn(&ClickEvent, &mut Window, &mut App) + 'static) -> Self {
        self.on_reset = Some(Rc::new(on));
        self
    }
}

impl RenderOnce for FlymeStepBar {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let (c, tones, enabled) = (look.colors, look.tones, self.enabled);
        let last = self.stops.saturating_sub(1);
        let selected = self.selected.min(last);
        let slide = Slide::new(sub(&self.id, "slide"), window, cx).only_while(enabled, cx);
        let swell = swell(&self.id, &slide, window, cx);
        let focus = window.use_keyed_state(sub(&self.id, "focus"), cx, |_, cx| cx.focus_handle());
        let focus = focus.read(cx).clone();
        let focused = shows_focus(&focus, window);
        let wide = window
            .use_keyed_state(sub(&self.id, "wide"), cx, |_, _| Rc::new(Cell::new(0.0f32)))
            .read(cx)
            .clone();
        // Under the hand it jumps from stop to stop, otherwise it glides there
        let thumb = window.use_keyed_state(sub(&self.id, "thumb"), cx, |_, _| {
            Motion::at(selected as f32)
        });
        let mut motion = thumb.read(cx).clone();
        let time = now(cx);
        if slide.active(cx) {
            motion.snap(selected as f32);
        } else {
            let gap = (wide.get() - 2.0 * RADIUS).max(1.0) / last.max(1) as f32;
            let way = (selected as f32 - motion.read(time).0).abs() * gap * 4.0 / 3.0;
            motion.go(
                selected as f32,
                How::Curve(
                    ms(way.round().max(1.0) as u64),
                    bezier(0.2, 0.31, 0.34, 1.0),
                ),
                time,
            );
        }
        let at = motion.sample(window, cx);
        thumb.update(cx, |thumb, _| *thumb = motion);
        let head = heading(
            &self.id,
            self.title.clone(),
            None,
            self.on_reset.filter(|_| enabled),
            enabled,
            &look,
            window,
            cx,
        );
        let words = match self.labels.get(selected) {
            Some(label) => label.clone(),
            None => format!("{} / {}", selected + 1, last + 1).into(),
        };
        // The first one starts and the last one ends with the bar, the others keep the same distance
        let count = self.labels.len();
        let labels = (count > 0).then(|| {
            div()
                .w_full()
                .h(px(30.0))
                .py(px(6.0))
                .flex()
                .justify_between()
                .children(self.labels.into_iter().map(|label| {
                    medium(label, c.secondary_text, 13.0, 18.0)
                        .max_w(gpui_kit::relative(1.0 / count as f32))
                        .truncate()
                }))
        });
        let told = window
            .use_keyed_state(sub(&self.id, "told"), cx, |_, _| {
                Rc::new(Cell::new(selected))
            })
            .read(cx)
            .clone();
        let (select, finish) = (self.on_select, self.on_finish);
        let area = enabled.then(|| {
            let (select, finish, focus) = (select.clone(), finish.clone(), focus.clone());
            slide.area(
                0.0,
                |_, _, _| true,
                move |hand, window, cx| {
                    match hand.step {
                        Step::Start => {
                            focus.focus(window, cx);
                            // What was refused before can be tried again
                            told.set(selected);
                        }
                        Step::Move => {}
                        Step::End => {
                            if let Some(finish) = &finish {
                                finish(window, cx);
                            }
                            return;
                        }
                    }
                    let gap = (hand.width - 2.0 * RADIUS).max(1.0) / last.max(1) as f32;
                    let to = (((hand.at.x - RADIUS) / gap).round().max(0.0) as usize).min(last);
                    if told.replace(to) != to
                        && let Some(select) = &select
                    {
                        select(&to, window, cx);
                    }
                },
            )
        });
        let tell = Rc::new(move |to: f32, window: &mut Window, cx: &mut App| {
            let to = to.clamp(0.0, last as f32) as usize;
            if to != selected
                && let Some(select) = &select
            {
                select(&to, window, cx);
            }
            if let Some(finish) = &finish {
                finish(window, cx);
            }
        });
        let picture = drawing(move |bounds, window, _| {
            if wide.replace(bounds.size.width.into()) == 0.0 {
                window.request_animation_frame();
            }
            let area = grown(bounds, swell);
            let radius = px(RADIUS * swell);
            let middle = area.center().y;
            let track = Bounds::new(
                point(area.left(), middle - radius),
                size(area.size.width, radius * 2.0),
            );
            window.paint_quad(fill(track, tones.track).corner_radii(radius));
            let place = |stop: f32| {
                let way = (track.size.width - radius * 2.0) * (stop / last.max(1) as f32);
                point(track.left() + radius + way, middle)
            };
            for i in 0..=last {
                paint_disc(place(i as f32), 3.0 * swell, tones.spot, window);
            }
            let ink = if enabled {
                c.accent
            } else {
                c.accent.opacity(0.2)
            };
            paint_disc(place(at), 9.0 * swell, ink, window);
            paint_disc(place(at), 4.0 * swell, tones.on_brand, window);
            if focused {
                window.paint_quad(ring(
                    track.dilate(px(3.0)),
                    gpui_kit::Corners::all(radius + px(3.0)),
                    c.accent,
                ));
            }
        });
        div()
            .w_full()
            .px(px(16.0))
            .pb(px(8.0))
            .child(head)
            .children(labels)
            .child(
                div()
                    .id(sub(&self.id, "bar"))
                    .role(Role::Slider)
                    .aria_label(self.title)
                    .aria_value(words)
                    .aria_numeric_value(selected as f64)
                    .aria_min_numeric_value(0.0)
                    .aria_max_numeric_value(last as f64)
                    .aria_numeric_value_step(1.0)
                    .relative()
                    .w_full()
                    .h(px(46.0))
                    .child(picture.absolute().inset_0())
                    .children(area)
                    .when(enabled, |el| {
                        let (more, less, set) = (tell.clone(), tell.clone(), tell.clone());
                        let here = selected as f32;
                        el.track_focus(&focus.tab_stop(true))
                            .on_key_down(move |event, window, cx| {
                                let Some(key) = slider_key(&event.keystroke.key) else {
                                    return;
                                };
                                cx.stop_propagation();
                                let to = match key {
                                    Key::By(n) | Key::Page(n) => here + n,
                                    Key::First => 0.0,
                                    Key::Last => last as f32,
                                };
                                tell(to, window, cx);
                            })
                            .on_a11y_action(Action::Increment, move |_, window, cx| {
                                more(here + 1.0, window, cx)
                            })
                            .on_a11y_action(Action::Decrement, move |_, window, cx| {
                                less(here - 1.0, window, cx)
                            })
                            .on_a11y_action(Action::SetValue, move |data, window, cx| {
                                if let Some(ActionData::NumericValue(to)) = data {
                                    set((*to as f32).round(), window, cx);
                                }
                            })
                    })
                    .test_support()
                    .a11y_disabled(!enabled),
            )
            .refine_style(&self.style)
    }
}
