use std::{collections::BTreeSet, rc::Rc};

use gpui_kit::{
    App, Bounds, ContentMask, Div, ElementId, IntoElement, ParentElement, RenderOnce, SharedString,
    StatefulInteractiveElement, StyleRefinement, Styled, Window,
    base::{Checkbox, CheckboxState, Easing, Radio, StyledExt as _},
    div, fill,
    prelude::FluentBuilder,
    px, size,
};

use crate::{
    anim::{How, Motion, bezier, ms, now, sub, sub_n},
    basics::{Change, medium, styled},
    controls::row_words,
    glyph::{drawing, icons, paint_disc, paint_ring},
    slide::{Slide, Step},
    theme::FlymeTheme,
    touch::Touch,
};

/// Several may be ticked: a ring that fills with the accent. One that is not enabled keeps a quarter of its strength.
/// It only shows a state. The row around it, or [`FlymeCheck::on_change`], takes the click.
#[derive(IntoElement)]
pub struct FlymeCheck {
    id: ElementId,
    checked: bool,
    enabled: bool,
    label: Option<SharedString>,
    on_change: Option<Change<bool>>,
    style: StyleRefinement,
}

impl FlymeCheck {
    pub fn new(id: impl Into<ElementId>, checked: bool) -> Self {
        Self {
            id: id.into(),
            checked,
            enabled: true,
            label: None,
            on_change: None,
            style: StyleRefinement::default(),
        }
    }

    pub fn enabled(mut self, enabled: bool) -> Self {
        self.enabled = enabled;
        self
    }

    /// Makes it a control of its own, with `label` as its name.
    pub fn on_change(
        mut self,
        label: impl Into<SharedString>,
        on: impl Fn(&bool, &mut Window, &mut App) + 'static,
    ) -> Self {
        self.label = Some(label.into());
        self.on_change = Some(Rc::new(on));
        self
    }
}

styled!(FlymeCheck, FlymeRadio, FlymeWeekdays, FlymeChips);

/// A way in that is animated, while the way out is not.
fn arrives(
    id: ElementId,
    there: bool,
    time: u64,
    easing: Easing,
    window: &mut Window,
    cx: &mut App,
) -> f32 {
    let target = if there { 1.0 } else { 0.0 };
    let state = window.use_keyed_state(id, cx, |_, _| Motion::at(target));
    let mut motion = state.read(cx).clone();
    if there {
        motion.go(1.0, How::Curve(ms(time), easing), now(cx));
    } else {
        motion.snap(0.0);
    }
    let value = motion.sample(window, cx);
    state.update(cx, |state, _| *state = motion);
    value
}

impl RenderOnce for FlymeCheck {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let checked = self.checked;
        let quick = || bezier(0.4, 0.0, 0.2, 1.0);
        let disc = arrives(sub(&self.id, "disc"), checked, 100, quick(), window, cx);
        let stroke = arrives(sub(&self.id, "stroke"), checked, 300, quick(), window, cx);
        let pale = if self.enabled { 1.0 } else { 0.25 };
        let (ring, accent, brand) = (
            look.tones.ring.opacity(pale),
            look.colors.accent.opacity(pale),
            look.tones.on_brand.opacity(pale),
        );
        let mark = drawing(move |bounds, window, _| {
            let side = f32::from(bounds.size.width);
            let at = bounds.center();
            if disc < 1.0 || !checked {
                paint_ring(at, side * 10.0 / 24.0, side / 12.0, ring, window);
            }
            if checked {
                paint_disc(at, side * 11.0 / 24.0, accent.opacity(disc), window);
                // From its short end to the long one
                let part = Bounds::new(
                    bounds.origin,
                    size(px(side * (0.24 + 0.52 * stroke)), bounds.size.height),
                );
                window.with_content_mask(Some(ContentMask { bounds: part }), |window| {
                    icons::tick().paint(bounds.origin, side / 24.0, brand, 0.0, window)
                });
            }
        })
        .flex_none()
        .size(px(24.0))
        .refine_style(&self.style);
        let Some(on) = self.on_change else {
            return mark.into_any_element();
        };
        let touch = Touch::new(&self.id, window, cx);
        Checkbox::new(self.id)
            .track_focus(&touch.focus)
            .checked(checked)
            .disabled(!self.enabled)
            .when_some(self.label, |c, label| c.accessibility_label(label))
            .on_change(move |state, _, window, cx| {
                on(&(state == CheckboxState::Checked), window, cx)
            })
            .relative()
            .flex_none()
            .child(touch.ring(12.0, 2.0, accent))
            .child(mark)
            .into_any_element()
    }
}

/// Only one can be chosen: Flyme has no ring for it, but a tick in the accent that draws itself. The others stay empty.
#[derive(IntoElement)]
pub struct FlymeRadio {
    id: ElementId,
    selected: bool,
    enabled: bool,
    style: StyleRefinement,
}

impl FlymeRadio {
    pub fn new(id: impl Into<ElementId>, selected: bool) -> Self {
        Self {
            id: id.into(),
            selected,
            enabled: true,
            style: StyleRefinement::default(),
        }
    }

    pub fn enabled(mut self, enabled: bool) -> Self {
        self.enabled = enabled;
        self
    }
}

impl RenderOnce for FlymeRadio {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let accent = FlymeTheme::look(window, cx).colors.accent;
        let curve = || bezier(0.2, 0.3, 0.21, 0.97);
        let on = if self.selected { 1.0 } else { 0.0 };
        let length = window.use_keyed_state(sub(&self.id, "length"), cx, |_, _| Motion::at(1.0));
        let ink = window.use_keyed_state(sub(&self.id, "ink"), cx, |_, _| Motion::at(on));
        let time = now(cx);
        let (mut long, mut strong) = (length.read(cx).clone(), ink.read(cx).clone());
        if self.selected && strong.target() < 1.0 {
            long.snap(0.0);
            long.go(1.0, How::Curve(ms(200), curve()), time);
            strong.snap(1.0);
        } else if !self.selected {
            strong.go(0.0, How::Curve(ms(160), curve()), time);
        }
        let (to, much) = (long.sample(window, cx), strong.sample(window, cx));
        length.update(cx, |s, _| *s = long);
        ink.update(cx, |s, _| *s = strong);
        let accent = accent.opacity(much * if self.enabled { 1.0 } else { 0.2 });
        drawing(move |bounds, window, _| {
            if much > 0.0 && to > 0.02 {
                let unit = f32::from(bounds.size.width) / 24.0;
                icons::chosen_to(to).paint(bounds.origin, unit, accent, 0.0, window);
            }
        })
        .flex_none()
        .size(px(24.0))
        .refine_style(&self.style)
    }
}

/// SelectorWithWidgetPreference: one choice of several as a row, its mark in front. Put them into a
/// [`crate::FlymeGroup::choice`], so that the arrow keys go from one to the next.
#[derive(IntoElement)]
pub struct FlymeRadioRow {
    id: ElementId,
    title: SharedString,
    summary: Option<SharedString>,
    selected: bool,
    enabled: bool,
    on_select: Option<Change<bool>>,
}

impl FlymeRadioRow {
    pub fn new(id: impl Into<ElementId>, title: impl Into<SharedString>) -> Self {
        Self {
            id: id.into(),
            title: title.into(),
            summary: None,
            selected: false,
            enabled: true,
            on_select: None,
        }
    }

    pub fn summary(mut self, summary: impl Into<SharedString>) -> Self {
        self.summary = Some(summary.into());
        self
    }

    pub fn selected(mut self, selected: bool) -> Self {
        self.selected = selected;
        self
    }

    pub fn enabled(mut self, enabled: bool) -> Self {
        self.enabled = enabled;
        self
    }

    /// Follows when this one is chosen, always with `true`.
    pub fn on_select(mut self, on: impl Fn(&bool, &mut Window, &mut App) + 'static) -> Self {
        self.on_select = Some(Rc::new(on));
        self
    }
}

impl RenderOnce for FlymeRadioRow {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let touch = Touch::new(&self.id, window, cx);
        let mark = FlymeRadio::new(sub(&self.id, "mark"), self.selected).enabled(self.enabled);
        touch
            .wire(Radio::new(self.id), self.enabled, true, cx)
            .track_focus(&touch.focus)
            .checked(self.selected)
            .disabled(!self.enabled)
            .accessibility_label(self.title.clone())
            .when_some(self.on_select.filter(|_| self.enabled), |r, on| {
                // A radio of GPUI Kit does not tell of a click while it is chosen
                if self.selected {
                    r.on_click(move |_, window, cx| on(&true, window, cx))
                } else {
                    r.on_change(move |next, _, window, cx| on(&next, window, cx))
                }
            })
            .relative()
            .w_full()
            .flex()
            .items_center()
            .gap(px(20.0))
            .px(px(20.0))
            .py(px(16.0))
            .child(touch.tone(&look, 0.0, window, cx))
            .child(mark)
            .child(
                row_words(self.title, self.summary, true, &look).opacity(if self.enabled {
                    1.0
                } else {
                    0.2
                }),
            )
    }
}

/// WeekdayPicker of an alarm. The days count from 0 for Monday to 6 for Sunday, whichever the week starts with.
/// A drag along them switches every day it comes to.
#[derive(IntoElement)]
pub struct FlymeWeekdays {
    id: ElementId,
    chosen: BTreeSet<usize>,
    first: usize,
    enabled: bool,
    style: StyleRefinement,
    on_change: Option<Change<BTreeSet<usize>>>,
}

impl FlymeWeekdays {
    pub fn new(id: impl Into<ElementId>, chosen: impl IntoIterator<Item = usize>) -> Self {
        Self {
            id: id.into(),
            chosen: chosen.into_iter().collect(),
            first: 0,
            enabled: true,
            style: StyleRefinement::default(),
            on_change: None,
        }
    }

    /// The day the week starts with.
    pub fn first(mut self, first: usize) -> Self {
        self.first = first % 7;
        self
    }

    pub fn enabled(mut self, enabled: bool) -> Self {
        self.enabled = enabled;
        self
    }

    pub fn on_change(
        mut self,
        on: impl Fn(&BTreeSet<usize>, &mut Window, &mut App) + 'static,
    ) -> Self {
        self.on_change = Some(Rc::new(on));
        self
    }
}

fn switched(mut days: BTreeSet<usize>, day: usize) -> BTreeSet<usize> {
    if !days.remove(&day) {
        days.insert(day);
    }
    days
}

/// The days while a drag goes along them.
#[derive(Clone, Default)]
struct Along {
    now: BTreeSet<usize>,
    last: Option<usize>,
    before: Option<usize>,
}

impl Along {
    /// A fast hand is not seen on every day it passes. Turning back also takes back the day that is left.
    fn enter(&mut self, place: usize, first: usize) -> bool {
        let mut changed = false;
        while self.last != Some(place) {
            let next = match self.last {
                None => place,
                Some(last) if place > last => last + 1,
                Some(last) => last - 1,
            };
            if Some(next) == self.before
                && let Some(last) = self.last
            {
                self.now = switched(std::mem::take(&mut self.now), (last + first) % 7);
            }
            self.before = self.last;
            self.last = Some(next);
            self.now = switched(std::mem::take(&mut self.now), (next + first) % 7);
            changed = true;
        }
        changed
    }
}

impl RenderOnce for FlymeWeekdays {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let (c, tones) = (look.colors, look.tones);
        let (first, enabled) = (self.first, self.enabled);
        let slide = Slide::new(sub(&self.id, "slide"), window, cx).only_while(enabled, cx);
        let along = window.use_keyed_state(sub(&self.id, "along"), cx, |_, _| Along::default());
        let on = self.on_change;
        let days = (0..7).map(|place| {
            let day = (place + first) % 7;
            let checked = self.chosen.contains(&day);
            let id = sub_n(&self.id, "day", day);
            let touch = Touch::new(&id, window, cx);
            let glow = touch.glow(window, cx);
            let ground = match (checked, enabled) {
                (false, _) => tones.track,
                (true, true) => c.accent,
                (true, false) => tones.soft,
            };
            let ink = match (enabled, checked) {
                (true, true) => tones.on_brand,
                (true, false) => c.primary_text,
                (false, true) => c.accent.opacity(0.3),
                (false, false) => tones.hint,
            };
            let next = switched(self.chosen.clone(), day);
            let (on, slide) = (on.clone(), slide.clone());
            touch
                .wire(Checkbox::new(id), enabled, false, cx)
                .track_focus(&touch.focus)
                .checked(checked)
                .disabled(!enabled)
                .accessibility_label(look.texts.weekday_names[day].clone())
                .on_change(move |_, event, window, cx| {
                    if !slide.took_click(event, cx)
                        && let Some(on) = &on
                    {
                        on(&next, window, cx);
                    }
                })
                .flex_1()
                .flex()
                .justify_center()
                .child(
                    medium(look.texts.weekdays[day].clone(), ink, 13.0, 18.0)
                        .relative()
                        .flex()
                        .items_center()
                        .justify_center()
                        .min_w(px(31.0))
                        .min_h(px(34.0))
                        .rounded(px(6.0))
                        .bg(ground)
                        .whitespace_nowrap()
                        .child(
                            drawing(move |bounds, window, _| {
                                if glow > 0.0 {
                                    let tone = tones.pressed.opacity(glow);
                                    window.paint_quad(fill(bounds, tone).corner_radii(px(6.0)));
                                }
                            })
                            .absolute()
                            .inset_0(),
                        )
                        .child(touch.ring(6.0, 2.0, c.accent)),
                )
        });
        let days: Vec<_> = days.collect();
        let chosen = self.chosen.clone();
        let drag = (enabled && on.is_some()).then(|| {
            slide.area(
                4.0,
                |_, _, _| true,
                move |hand, window, cx| {
                    let place = ((hand.at.x * 7.0 / hand.width).max(0.0) as usize).min(6);
                    let changed = along.update(cx, |along, _| {
                        if hand.step == Step::Start {
                            *along = Along {
                                now: chosen.clone(),
                                ..Default::default()
                            };
                        }
                        (hand.step != Step::End && along.enter(place, first))
                            .then(|| along.now.clone())
                    });
                    if let (Some(now), Some(on)) = (changed, &on) {
                        on(&now, window, cx);
                    }
                },
            )
        });
        div()
            .relative()
            .w_full()
            .flex()
            .children(days)
            .children(drag)
            .refine_style(&self.style)
    }
}

/// LabelLayout: short names that wrap, one of them chosen, or several. They lie on the page itself instead of a card.
#[derive(IntoElement)]
pub struct FlymeChips {
    id: ElementId,
    names: Vec<SharedString>,
    chosen: BTreeSet<usize>,
    several: bool,
    enabled: bool,
    style: StyleRefinement,
    on_select: Option<Change<usize>>,
    on_change: Option<Change<BTreeSet<usize>>>,
}

impl FlymeChips {
    /// Only one of them is chosen, or none.
    pub fn one(
        id: impl Into<ElementId>,
        names: impl IntoIterator<Item = impl Into<SharedString>>,
        selected: impl Into<Option<usize>>,
    ) -> Self {
        Self {
            several: false,
            ..Self::several(id, names, selected.into())
        }
    }

    /// Any of them can be chosen.
    pub fn several(
        id: impl Into<ElementId>,
        names: impl IntoIterator<Item = impl Into<SharedString>>,
        chosen: impl IntoIterator<Item = usize>,
    ) -> Self {
        Self {
            id: id.into(),
            names: names.into_iter().map(Into::into).collect(),
            chosen: chosen.into_iter().collect(),
            several: true,
            enabled: true,
            style: StyleRefinement::default(),
            on_select: None,
            on_change: None,
        }
    }

    pub fn enabled(mut self, enabled: bool) -> Self {
        self.enabled = enabled;
        self
    }

    /// For those of [`FlymeChips::one`].
    pub fn on_select(mut self, on: impl Fn(&usize, &mut Window, &mut App) + 'static) -> Self {
        self.on_select = Some(Rc::new(on));
        self
    }

    /// For those of [`FlymeChips::several`].
    pub fn on_change(
        mut self,
        on: impl Fn(&BTreeSet<usize>, &mut Window, &mut App) + 'static,
    ) -> Self {
        self.on_change = Some(Rc::new(on));
        self
    }
}

impl RenderOnce for FlymeChips {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let enabled = self.enabled;
        let wrap = |el: Div| el.w_full().flex().flex_wrap().px(px(16.0)).gap(px(12.0));
        let chips: Vec<_> = self
            .names
            .iter()
            .enumerate()
            .map(|(i, name)| {
                let on = self.chosen.contains(&i);
                let ink = if on {
                    look.colors.accent
                } else {
                    look.colors.primary_text
                };
                let ink = ink.opacity(if enabled { 1.0 } else { 0.3 });
                let ground = if on {
                    look.tones.soft
                } else {
                    look.colors.card_surface
                };
                let id = sub_n(&self.id, "chip", i);
                let touch = Touch::new(&id, window, cx);
                let tone = touch.tone(&look, 8.0, window, cx);
                let words = medium(name.clone(), ink, 15.0, 20.0)
                    .relative()
                    .px(px(14.0))
                    .py(px(10.0))
                    .rounded(px(8.0))
                    .bg(ground)
                    .whitespace_nowrap()
                    .child(tone);
                if self.several {
                    let next = switched(self.chosen.clone(), i);
                    touch
                        .wire(Checkbox::new(id), enabled, true, cx)
                        .track_focus(&touch.focus)
                        .checked(on)
                        .disabled(!enabled)
                        .accessibility_label(name.clone())
                        .when_some(self.on_change.clone(), |c, on| {
                            c.on_change(move |_, _, window, cx| on(&next, window, cx))
                        })
                        .child(words)
                        .into_any_element()
                } else {
                    touch
                        .wire(Radio::new(id), enabled, true, cx)
                        .track_focus(&touch.focus)
                        .checked(on)
                        .disabled(!enabled)
                        .accessibility_label(name.clone())
                        .when_some(self.on_select.clone().filter(|_| enabled), |r, chosen| {
                            if on {
                                r.on_click(move |_, window, cx| chosen(&i, window, cx))
                            } else {
                                r.on_change(move |_, _, window, cx| chosen(&i, window, cx))
                            }
                        })
                        .child(words)
                        .into_any_element()
                }
            })
            .collect();
        if self.several {
            wrap(div())
                .children(chips)
                .refine_style(&self.style)
                .into_any_element()
        } else {
            wrap(div())
                .child(
                    gpui_kit::base::RadioGroup::new(self.id)
                        .axis(gpui_kit::Axis::Horizontal)
                        .flex()
                        .flex_wrap()
                        .gap(px(12.0))
                        .children(chips),
                )
                .refine_style(&self.style)
                .into_any_element()
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn a_drag_along_the_days_switches_each_and_takes_back_on_the_way_home() {
        let mut along = Along::default();
        along.enter(1, 0);
        along.enter(4, 0);
        assert_eq!(along.now, BTreeSet::from([1, 2, 3, 4]));
        along.enter(2, 0);
        // The day that is left and each one on the way are switched back
        assert_eq!(along.now, BTreeSet::from([1]));
    }
}
