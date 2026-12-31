use std::{cell::Cell, rc::Rc};

use gpui_kit::{
    AnyElement, App, Bounds, BoxShadow, ClickEvent, ElementId, Hsla, InteractiveElement,
    IntoElement, ParentElement, Path, Pixels, Point, RenderOnce, Role, SharedString,
    StatefulInteractiveElement, StyleRefinement, Styled, Window,
    base::{Button, StyledExt as _, TestSupportExt as _},
    div, point,
    prelude::FluentBuilder,
    px, size,
};

use crate::{
    anim::{How, Motion, bezier, follow, ms, now, sine_in_out, sub, turning},
    basics::{Change, Click, medium, styled, text, text_button},
    glyph::{FlymeGlyph, drawing, icons, paint_disc},
    menu::cross,
    scaffold::appears,
    seek::{Key, slider_key},
    slide::{Slide, Step},
    theme::{FlymeTheme, argb, mix},
    touch::{Touch, ring, shows_focus},
    window::{Moves, layer},
};

/// MzPAGEmptyLayout: what a page says while it has no content. It fills the room it is given and stands a little above the
/// middle. The words fade in.
#[derive(IntoElement)]
pub struct FlymeEmpty {
    id: ElementId,
    title: SharedString,
    summary: Option<SharedString>,
    action: Option<(SharedString, Click)>,
    icon: Option<Option<AnyElement>>,
    style: StyleRefinement,
}

impl FlymeEmpty {
    pub fn new(id: impl Into<ElementId>, title: impl Into<SharedString>) -> Self {
        Self {
            id: id.into(),
            title: title.into(),
            summary: None,
            action: None,
            icon: None,
            style: StyleRefinement::default(),
        }
    }

    pub fn summary(mut self, summary: impl Into<SharedString>) -> Self {
        self.summary = Some(summary.into()).filter(|s: &SharedString| !s.is_empty());
        self
    }

    pub fn action(
        mut self,
        text: impl Into<SharedString>,
        on: impl Fn(&ClickEvent, &mut Window, &mut App) + 'static,
    ) -> Self {
        self.action = Some((text.into(), Rc::new(on)));
        self
    }

    /// Another picture than the empty tray. It has room for 120 by 120.
    pub fn icon(mut self, icon: impl IntoElement) -> Self {
        self.icon = Some(Some(icon.into_any_element()));
        self
    }

    pub fn no_icon(mut self) -> Self {
        self.icon = Some(None);
        self
    }
}

styled!(FlymeEmpty, FlymePageDots, FlymeNotice, FlymeRating);

impl RenderOnce for FlymeEmpty {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let c = look.colors;
        let fade = appears(
            sub(&self.id, "fade"),
            How::Curve(ms(500), bezier(0.33, 0.0, 0.67, 1.0)),
            window,
            cx,
        );
        let icon = match self.icon {
            Some(icon) => icon,
            None => Some(icons::tray().show(80.0, look.tones.mark).into_any_element()),
        };
        let action = self.action.map(|(words, on)| {
            let id = sub(&self.id, "action");
            let touch = Touch::new(&id, window, cx);
            let hold = touch.hold(window, cx);
            div().pt(px(24.0)).child(
                touch
                    .wire(Button::new(id), true, false, cx)
                    .track_focus(&touch.focus)
                    .accessibility_label(words.clone())
                    .on_click(move |e, window, cx| on(e, window, cx))
                    .relative()
                    .min_w(px(56.0))
                    .min_h(px(26.0))
                    .px(px(15.0))
                    .py(px(3.0))
                    .rounded_full()
                    .bg(look.tones.soft.opacity(1.0 - 0.4 * hold))
                    .child(touch.ring(13.0, 2.0, c.accent))
                    .child(medium(
                        words,
                        c.accent.opacity(1.0 - 0.4 * hold),
                        13.0 * (1.0 - 0.05 * hold),
                        18.0,
                    )),
            )
        });
        let mut above = div().min_h_0();
        above.style().flex_grow = Some(57.0);
        let mut below = div().min_h_0();
        below.style().flex_grow = Some(100.0);
        div()
            .id(self.id)
            .size_full()
            .flex()
            .flex_col()
            .items_center()
            .child(above)
            .children(icon.map(|icon| {
                div()
                    .flex_none()
                    .size(px(120.0))
                    .flex()
                    .items_center()
                    .justify_center()
                    .child(icon)
            }))
            .child(
                div()
                    .flex_none()
                    .opacity(fade)
                    .px(px(64.0))
                    .flex()
                    .flex_col()
                    .items_center()
                    .text_center()
                    .child(medium(self.title, c.secondary_text, 14.0, 20.0))
                    .children(
                        self.summary
                            .map(|s| text(s, c.secondary_text, 14.0, 20.0).pt(px(4.0))),
                    )
                    .children(action),
            )
            .child(below)
            .refine_style(&self.style)
    }
}

/// PageIndicator: a dot for each of the pages that lie side by side. The one of the page, counted from 0, stands out.
#[derive(IntoElement)]
pub struct FlymePageDots {
    id: ElementId,
    count: usize,
    page: usize,
    style: StyleRefinement,
}

impl FlymePageDots {
    pub fn new(id: impl Into<ElementId>, count: usize, page: usize) -> Self {
        Self {
            id: id.into(),
            count,
            page,
            style: StyleRefinement::default(),
        }
    }
}

impl RenderOnce for FlymePageDots {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let (on, off) = if look.is_dark {
            (0xFFEBEBF5, 0xFF88888C)
        } else {
            (0xFF8A8A8E, 0xFFD2D2D2)
        };
        let dots: Vec<_> = (0..self.count)
            .map(|i| {
                let there = follow(
                    crate::anim::sub_n(&self.id, "dot", i),
                    if i == self.page { 1.0 } else { 0.0 },
                    |_| How::Curve(ms(200), sine_in_out()),
                    window,
                    cx,
                );
                div()
                    .flex_none()
                    .size(px(6.0))
                    .rounded_full()
                    .bg(mix(argb(off), argb(on), there))
            })
            .collect();
        div()
            .id(self.id)
            .role(Role::Image)
            .aria_label((look.texts.page_of)(self.page + 1, self.count))
            .flex()
            .gap(px(10.0))
            .children(dots)
            .refine_style(&self.style)
    }
}

/// ContentToastLayout: something the reader should know, above the content of a page. An action has its words at the end.
/// Without words there is an arrow, and the whole bar leads on. With [`FlymeNotice::on_close`] there is a cross to take it away.
#[derive(IntoElement)]
pub struct FlymeNotice {
    id: ElementId,
    text: SharedString,
    warning: bool,
    action: Option<(SharedString, Click)>,
    on_click: Option<Click>,
    on_close: Option<Click>,
    style: StyleRefinement,
}

impl FlymeNotice {
    pub fn new(id: impl Into<ElementId>, text: impl Into<SharedString>) -> Self {
        Self {
            id: id.into(),
            text: text.into(),
            warning: false,
            action: None,
            on_click: None,
            on_close: None,
            style: StyleRefinement::default(),
        }
    }

    pub fn warning(mut self) -> Self {
        self.warning = true;
        self
    }

    pub fn action(
        mut self,
        text: impl Into<SharedString>,
        on: impl Fn(&ClickEvent, &mut Window, &mut App) + 'static,
    ) -> Self {
        self.action = Some((text.into(), Rc::new(on)));
        self
    }

    /// The whole bar leads on.
    pub fn on_click(mut self, on: impl Fn(&ClickEvent, &mut Window, &mut App) + 'static) -> Self {
        self.on_click = Some(Rc::new(on));
        self
    }

    pub fn on_close(mut self, on: impl Fn(&ClickEvent, &mut Window, &mut App) + 'static) -> Self {
        self.on_close = Some(Rc::new(on));
        self
    }
}

/// Keeps the mouse from what lies below, which would take a click on `inner` as its own.
fn apart(inner: impl IntoElement) -> gpui_kit::Div {
    div()
        .flex_none()
        .on_mouse_down(gpui_kit::MouseButton::Left, |_, _, cx| {
            cx.stop_propagation()
        })
        .child(inner)
}

impl RenderOnce for FlymeNotice {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let (c, strong) = (look.colors, look.tones.strong);
        let red = argb(0xFFDB594C);
        let closes = self.on_close.is_some();
        let acts = self.action.is_some();
        let end = if closes { 8.0 } else { 18.0 };
        let ink = if self.warning { red } else { c.primary_text };
        let tail = match (self.action, &self.on_click) {
            (Some((words, on)), _) => {
                let pad = gpui_kit::Edges {
                    top: px(12.0),
                    bottom: px(12.0),
                    left: px(20.0),
                    right: px(end),
                };
                Some(
                    text_button(
                        sub(&self.id, "action"),
                        words,
                        c.accent,
                        (14.0, 19.0),
                        pad,
                        true,
                        &look,
                        Some(on),
                        window,
                        cx,
                    )
                    .into_any_element(),
                )
            }
            (None, Some(_)) => {
                let tint = if self.warning { red } else { strong };
                Some(
                    div()
                        .flex_none()
                        .pl(px(20.0))
                        .pr(px(end))
                        .child(icons::next().show(24.0, tint))
                        .into_any_element(),
                )
            }
            (None, None) if !closes => Some(div().flex_none().w(px(18.0)).into_any_element()),
            _ => None,
        };
        let touch = Touch::new(&self.id, window, cx);
        let tone = self
            .on_click
            .is_some()
            .then(|| touch.tone(&look, 8.0, window, cx));
        let ground = if self.warning && !look.is_dark {
            argb(0xFFF2F2F2)
        } else {
            c.card_surface
        };
        let content = div()
            .relative()
            .w_full()
            .min_h(px(50.0))
            .rounded(px(8.0))
            .bg(ground)
            .shadow(vec![BoxShadow {
                color: argb(0x24000000),
                offset: point(px(0.0), px(8.0)),
                blur_radius: px(30.0),
                spread_radius: px(0.0),
                inset: false,
            }])
            .pl(px(18.0))
            .pr(px(if closes { 8.0 } else { 0.0 }))
            .flex()
            .items_center()
            .children(tone)
            .when(self.warning, |el| {
                el.child(
                    div()
                        .flex_none()
                        .pr(px(8.0))
                        .child(icons::warning().show(16.0, red)),
                )
            })
            .child(
                medium(self.text.clone(), ink, 14.0, 21.0)
                    .flex_1()
                    .min_w_0()
                    .py(px(18.0)),
            )
            .children(if acts {
                tail.map(apart).map(IntoElement::into_any_element)
            } else {
                tail
            })
            .children(
                self.on_close
                    .map(|on| apart(cross(sub(&self.id, "close"), strong, on, window, cx))),
            );
        let bar = match self.on_click {
            Some(on) => touch
                .wire(div().id(self.id.clone()), true, true, cx)
                .role(Role::Button)
                .aria_label(self.text)
                .track_focus(&touch.focus.clone().tab_stop(true))
                .on_click(move |e, window, cx| on(e, window, cx))
                .child(content)
                .child(touch.ring(8.0, 2.0, c.accent))
                .test_support()
                .into_any_element(),
            None => div()
                .id(self.id.clone())
                .role(Role::Status)
                .aria_label(self.text)
                .child(content)
                .into_any_element(),
        };
        div()
            .w_full()
            .p(px(20.0))
            .flex()
            .justify_center()
            .child(div().relative().w_full().max_w(px(320.0)).child(bar))
            .refine_style(&self.style)
    }
}

/// The colours of MzRatingBar, the same on light and dark.
const STARS: [u32; 5] = [0xFFFBC106, 0xFFFCB10F, 0xFFFC9C1B, 0xFFFC8F21, 0xFFFD7D2C];
/// Milliseconds: a star grows, then settles, and the next one follows a little later.
const GROW: f32 = 220.0;
const SETTLE: f32 = 280.0;
const NEXT: f32 = 16.0;

/// The size of a star that began to appear `time` milliseconds ago.
fn popped(time: f32) -> f32 {
    if time < GROW {
        0.1 + 0.93 * bezier(0.2, 0.04, 0.08, 1.0).sample((time / GROW).max(0.0))
    } else {
        1.03 - 0.03 * bezier(0.35, 0.56, 0.0, 1.0).sample(((time - GROW) / SETTLE).min(1.0))
    }
}

/// A star around its middle, one unit from there to a point.
fn star() -> FlymeGlyph {
    let points: Vec<(f32, f32)> = (0..10)
        .map(|i| {
            let far = if i % 2 == 0 { 1.06 } else { 0.52 };
            let turn = i as f32 * std::f32::consts::PI / 5.0;
            (far * turn.sin(), -far * turn.cos())
        })
        .collect();
    FlymeGlyph::wide(1.0).area(0.13, &points)
}

/// MzRatingBar: stars from yellow to orange. Without [`FlymeRating::on_change`] it only shows the rating, also a part of a star.
/// With it, a click, a drag or the arrow keys give whole stars, and new ones pop up one after the other.
#[derive(IntoElement)]
pub struct FlymeRating {
    id: ElementId,
    rating: f32,
    count: usize,
    small: bool,
    enabled: bool,
    style: StyleRefinement,
    on_change: Option<Change<usize>>,
}

impl FlymeRating {
    pub fn new(id: impl Into<ElementId>, rating: f32) -> Self {
        Self {
            id: id.into(),
            rating,
            count: 5,
            small: false,
            enabled: true,
            style: StyleRefinement::default(),
            on_change: None,
        }
    }

    pub fn count(mut self, count: usize) -> Self {
        self.count = count.max(1);
        self
    }

    pub fn small(mut self) -> Self {
        self.small = true;
        self
    }

    pub fn enabled(mut self, enabled: bool) -> Self {
        self.enabled = enabled;
        self
    }

    pub fn on_change(mut self, on: impl Fn(&usize, &mut Window, &mut App) + 'static) -> Self {
        self.on_change = Some(Rc::new(on));
        self
    }
}

impl RenderOnce for FlymeRating {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let (count, small, enabled) = (self.count, self.small, self.enabled);
        // No stars out of no votes is not a number, and shows none
        let stars = if self.rating.is_nan() {
            0.0
        } else {
            self.rating.clamp(0.0, count as f32)
        };
        let active = enabled && self.on_change.is_some();
        // From how many stars on, and since when, new ones appear
        let pop = window.use_keyed_state(sub(&self.id, "pop"), cx, |_, _| {
            (count, Motion::at(0.0), stars)
        });
        let (mut kept, mut motion, before) = pop.read(cx).clone();
        let end = GROW + SETTLE + NEXT * count as f32;
        if stars != before {
            if active && stars > before {
                kept = before.ceil() as usize;
                motion.snap(0.0);
                motion.go(
                    end,
                    How::Curve(ms(end as u64), gpui_kit::base::Easing::Linear),
                    now(cx),
                );
            } else {
                kept = count;
            }
        }
        let time = motion.sample(window, cx);
        pop.update(cx, |pop, _| *pop = (kept, motion, stars));
        let (cell, high, far) = if small {
            (12.0, 15.0, 5.25)
        } else {
            (29.0, 29.33, 10.0)
        };
        let empty = look.tones.mark;
        let focus = window.use_keyed_state(sub(&self.id, "focus"), cx, |_, cx| cx.focus_handle());
        let focus = focus.read(cx).clone();
        let focused = active && shows_focus(&focus, window);
        let accent = look.colors.accent;
        let picture = drawing(move |bounds, window, _| {
            let star = star();
            let draw = |i: usize, ink: Hsla, much: f32, window: &mut Window| {
                let at = bounds.origin + point(px(cell * (i as f32 + 0.5)), px(high * 0.53));
                star.paint(at, far * much, ink, 0.0, window);
            };
            let full = px(cell * stars);
            let cut = |left: Pixels, right: Pixels| {
                Some(gpui_kit::ContentMask {
                    bounds: Bounds::new(
                        point(bounds.left() + left, bounds.top()),
                        size((right - left).max(px(0.0)), bounds.size.height),
                    ),
                })
            };
            window.with_content_mask(cut(full, bounds.size.width), |window| {
                for i in 0..count {
                    draw(i, empty, 1.0, window);
                }
            });
            let whole = stars.ceil() as usize;
            // Behind a star that is still growing the grey one shows
            for i in kept..whole {
                draw(i, empty, 1.0, window);
            }
            window.with_content_mask(cut(px(0.0), full), |window| {
                for i in 0..whole {
                    let ink = argb(STARS[i.min(STARS.len() - 1)]);
                    let much = if i < kept {
                        1.0
                    } else {
                        popped(time - NEXT * i as f32)
                    };
                    draw(
                        i,
                        if enabled { ink } else { ink.opacity(0.2) },
                        much,
                        window,
                    );
                }
            });
            if focused {
                window.paint_quad(ring(
                    bounds.dilate(px(3.0)),
                    gpui_kit::Corners::all(px(8.0)),
                    accent,
                ));
            }
        });
        let tenths = (stars * 10.0).round() as u32;
        let value = if tenths.is_multiple_of(10) {
            format!("{}", tenths / 10)
        } else {
            format!("{}.{}", tenths / 10, tenths % 10)
        };
        let slide = Slide::new(sub(&self.id, "slide"), window, cx);
        let told = window
            .use_keyed_state(sub(&self.id, "told"), cx, |_, _| Rc::new(Cell::new(stars)))
            .read(cx)
            .clone();
        let el = div()
            .id(self.id)
            .role(if active { Role::Slider } else { Role::Meter })
            .aria_label(look.texts.rating.clone())
            .aria_value((look.texts.stars)(&value, count))
            .aria_numeric_value(stars as f64)
            .aria_min_numeric_value(0.0)
            .aria_max_numeric_value(count as f64)
            .relative()
            .flex_none()
            .w(px(cell * count as f32))
            .h(px(high))
            .child(picture.absolute().inset_0());
        match self.on_change.filter(|_| enabled) {
            Some(on) => {
                let (key_on, hand_focus) = (on.clone(), focus.clone());
                el.track_focus(&focus.tab_stop(true))
                    .on_key_down(move |event, window, cx| {
                        let to = match slider_key(&event.keystroke.key) {
                            Some(Key::By(n) | Key::Page(n)) => {
                                if n > 0.0 {
                                    stars.floor() + 1.0
                                } else {
                                    stars.ceil() - 1.0
                                }
                            }
                            Some(Key::First) => 0.0,
                            Some(Key::Last) => count as f32,
                            None => return,
                        };
                        cx.stop_propagation();
                        let to = to.clamp(0.0, count as f32);
                        if to != stars {
                            key_on(&(to as usize), window, cx);
                        }
                    })
                    .child(slide.area(
                        0.0,
                        |_, _, _| true,
                        move |hand, window, cx| {
                            match hand.step {
                                Step::Start => {
                                    hand_focus.focus(window, cx);
                                    // What was refused before can be tried again
                                    told.set(stars);
                                }
                                Step::Move => {}
                                Step::End => return,
                            }
                            let to = (hand.at.x * count as f32 / hand.width)
                                .ceil()
                                .clamp(0.0, count as f32);
                            if told.replace(to) != to {
                                on(&(to as usize), window, cx);
                            }
                        },
                    ))
                    .test_support()
                    .refine_style(&self.style)
                    .into_any_element()
            }
            None => el
                .test_support()
                .refine_style(&self.style)
                .into_any_element(),
        }
    }
}

/// LoadingDialog: a small panel in the middle of the window while the app is busy. A click beside it does nothing. Only Esc
/// leads to [`FlymeLoadingSheet::on_dismiss`], and without one the panel stays until it is not shown any more.
#[derive(IntoElement)]
pub struct FlymeLoadingSheet {
    id: ElementId,
    show: bool,
    text: Option<SharedString>,
    on_dismiss: Option<Click>,
}

impl FlymeLoadingSheet {
    pub fn new(id: impl Into<ElementId>) -> Self {
        Self {
            id: id.into(),
            show: false,
            text: None,
            on_dismiss: None,
        }
    }

    pub fn show(mut self, show: bool) -> Self {
        self.show = show;
        self
    }

    /// Other words than those of [`crate::FlymeTexts::loading`]. Empty ones leave only the dots.
    pub fn text(mut self, text: impl Into<SharedString>) -> Self {
        self.text = Some(text.into());
        self
    }

    pub fn on_dismiss(mut self, on: impl Fn(&ClickEvent, &mut Window, &mut App) + 'static) -> Self {
        self.on_dismiss = Some(Rc::new(on));
        self
    }
}

/// How deep a dot of the loading panel has gone after `time` of 970 ms.
fn swims(time: f32) -> f32 {
    let time = time.rem_euclid(970.0);
    if time < 450.0 {
        bezier(0.66, 0.0, 0.67, 1.0).sample(time / 450.0)
    } else {
        1.0 - bezier(0.33, 0.0, 0.27, 1.0).sample((time - 450.0) / 520.0)
    }
}

impl RenderOnce for FlymeLoadingSheet {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let words = self.text.unwrap_or_else(|| look.texts.loading.clone());
        let label = if words.is_empty() {
            look.texts.loading.clone()
        } else {
            words.clone()
        };
        let fade = |time| How::Curve(ms(time), bezier(0.33, 0.0, 0.66, 1.0));
        let moves = Moves {
            enter: Box::new(move |_| fade(188)),
            leave: Box::new(move |_| fade(248)),
            shade: (fade(188), fade(248)),
            gone: 0.0,
            waits: false,
        };
        let id = self.id;
        layer(
            &id,
            label,
            self.show,
            self.on_dismiss,
            moves,
            window,
            cx,
            |stage, window, cx| {
                let time = turning(sub(&id, "swim"), 970, window, cx);
                let accent = look.colors.accent;
                let dots = drawing(move |bounds, window, _| {
                    for i in 0..3 {
                        let i = i as f32;
                        let at = point(px(5.0 + 19.0 * i), px(5.0 + 7.0 * swims(time - 83.0 * i)));
                        paint_disc(bounds.origin + at, 5.0, accent, window);
                    }
                });
                div()
                    .size_full()
                    .occlude()
                    .bg(gpui_kit::black().opacity(0.2 * stage.amount))
                    .flex()
                    .items_center()
                    .justify_center()
                    .child(
                        div()
                            .opacity(stage.amount)
                            .min_w(px(144.0))
                            .rounded(px(16.0))
                            .bg(look.colors.card_surface)
                            .px(px(16.0))
                            .py(px(28.0))
                            .flex()
                            .flex_col()
                            .items_center()
                            .gap(px(24.0))
                            .child(dots.w(px(48.0)).h(px(17.0)))
                            .when(!words.is_empty(), |el| {
                                el.child(
                                    medium(words, look.colors.primary_text, 14.0, 19.0)
                                        .max_w(px(142.0))
                                        .text_center()
                                        .line_clamp(2),
                                )
                            }),
                    )
                    .into_any_element()
            },
        )
        .unwrap_or_else(|| div().into_any_element())
    }
}

/// The shape of icons on the Flyme desktop: a radius of 20 percent that goes over into the edges without a break.
/// It comes as the path of an area, for [`Window::paint_path`].
pub struct FlymeIconShape;

impl FlymeIconShape {
    pub fn path(bounds: Bounds<Pixels>) -> Option<Path> {
        let r = f32::from(bounds.size.width.min(bounds.size.height)) * 0.2;
        let mut path = gpui_kit::PathBuilder::fill();
        let corners = [
            (bounds.origin, 1.0, 0.0),
            (bounds.top_right(), 0.0, 1.0),
            (bounds.bottom_right(), -1.0, 0.0),
            (bounds.bottom_left(), 0.0, -1.0),
        ];
        for (i, (at, dx, dy)) in corners.into_iter().enumerate() {
            let place = |u: f32, v: f32| -> Point<Pixels> {
                at + point(px(r * (u * dx - v * dy)), px(r * (v * dx + u * dy)))
            };
            if i == 0 {
                path.move_to(place(0.0, 1.2));
            } else {
                path.line_to(place(0.0, 1.2));
            }
            path.cubic_bezier_to(
                place(0.29289, 0.29289),
                place(0.0, 0.73205),
                place(0.1166, 0.4692),
            );
            path.cubic_bezier_to(place(1.2, 0.0), place(0.4692, 0.1166), place(0.73205, 0.0));
        }
        path.close();
        path.build().ok()
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn a_star_grows_beyond_its_size_and_settles() {
        assert!(popped(-10.0) < 0.11);
        assert!(popped(GROW) > 1.02);
        assert!((popped(GROW + SETTLE) - 1.0).abs() < 0.001);
    }

    #[test]
    fn the_icon_shape_is_a_closed_path() {
        let bounds = Bounds::new(Point::default(), size(px(100.0), px(100.0)));
        assert!(FlymeIconShape::path(bounds).is_some());
    }
}
