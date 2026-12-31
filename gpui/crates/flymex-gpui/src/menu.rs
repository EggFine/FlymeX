use std::{cell::Cell, f32::consts::PI, rc::Rc};

use gpui_kit::{
    AnyElement, App, Bounds, BoxShadow, ClickEvent, ElementId, InteractiveElement, IntoElement,
    MouseButton, ParentElement, Pixels, RenderOnce, SharedString, StatefulInteractiveElement,
    Styled, Window,
    base::{Button, Easing},
    black, canvas, div,
    prelude::FluentBuilder,
    px,
};

use crate::{
    anim::{How, bezier, ms, sub, sub_n},
    basics::{Click, medium},
    glyph::icons,
    theme::{FlymeTheme, argb},
    touch::Touch,
    window::{Moves, layer},
};

/// A line of a [`FlymeMenu`] or of a [`crate::FlymeActionSheet`]. The sheet warns with the colour of one that is destructive.
#[derive(Clone)]
pub struct FlymeMenuItem {
    pub(crate) text: SharedString,
    pub(crate) destructive: bool,
    pub(crate) on_click: Click,
}

impl FlymeMenuItem {
    pub fn new(
        text: impl Into<SharedString>,
        on_click: impl Fn(&ClickEvent, &mut Window, &mut App) + 'static,
    ) -> Self {
        Self {
            text: text.into(),
            destructive: false,
            on_click: Rc::new(on_click),
        }
    }

    pub fn destructive(mut self) -> Self {
        self.destructive = true;
        self
    }
}

/// FlymeSpringInterpolator of the firmware: swings a little past the end.
fn swing() -> Easing {
    const LONG: f32 = 1.04;
    Easing::Custom(Rc::new(|t| {
        if t <= 0.0 {
            0.0
        } else if t >= 1.0 {
            1.0
        } else {
            1.0 + 2f32.powf(-10.0 * t) * ((t - LONG / 4.0) * 2.0 * PI / LONG).sin()
        }
    }))
}

/// Where the element this is put into lies in the window, as of the last frame.
pub(crate) fn anchor(place: Rc<Cell<Bounds<Pixels>>>) -> impl IntoElement {
    canvas(move |bounds, _, _| place.set(bounds), |_, _, _, _| ())
        .absolute()
        .inset_0()
}

pub(crate) fn shadow(high: f32, much: f32) -> Vec<BoxShadow> {
    vec![
        BoxShadow::new(px(0.0), px(high * 0.2), black().opacity(0.19 * much))
            .blur_radius(px(high * 0.9)),
        BoxShadow::new(px(0.0), px(0.0), black().opacity(0.04 * much)).blur_radius(px(high * 0.3)),
    ]
}

/// The overflow menu of a title bar. Put it into a `relative()` box around its button: it hangs from the end of that box, and
/// grows out of its upper outer corner. Esc and a click beside it lead to [`FlymeMenu::on_dismiss`].
#[derive(IntoElement)]
pub struct FlymeMenu {
    id: ElementId,
    title: SharedString,
    items: Vec<FlymeMenuItem>,
    show: bool,
    on_dismiss: Option<Click>,
}

impl FlymeMenu {
    /// A screen reader announces it as `title`.
    pub fn new(
        id: impl Into<ElementId>,
        title: impl Into<SharedString>,
        items: impl IntoIterator<Item = FlymeMenuItem>,
    ) -> Self {
        Self {
            id: id.into(),
            title: title.into(),
            items: items.into_iter().collect(),
            show: false,
            on_dismiss: None,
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
}

impl RenderOnce for FlymeMenu {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let place = window
            .use_keyed_state(sub(&self.id, "anchor"), cx, |_, _| {
                Rc::new(Cell::new(Bounds::default()))
            })
            .read(cx)
            .clone();
        let still = || crate::anim::sine_in_out();
        let moves = Moves {
            enter: Box::new(|_| How::Curve(ms(430), swing())),
            leave: Box::new(move |_| How::Curve(ms(200), still())),
            shade: (
                How::Curve(ms(200), bezier(0.65, 0.0, 0.35, 1.0)),
                How::Curve(ms(200), crate::anim::sine_in_out()),
            ),
            // It comes from .8 of its size and goes to .6
            gone: -1.0,
            waits: false,
        };
        let dismiss: Click = self.on_dismiss.unwrap_or_else(|| Rc::new(|_, _, _| ()));
        let (id, items, show) = (self.id.clone(), self.items, self.show);
        let from = place.clone();
        let menu = layer(
            &self.id,
            self.title,
            self.show,
            Some(dismiss.clone()),
            moves,
            window,
            cx,
            |stage, window, cx| {
                let s = 0.8 + 0.2 * stage.amount;
                let last = items.len().saturating_sub(1);
                let lines: Vec<AnyElement> = items
                    .into_iter()
                    .enumerate()
                    .map(|(i, item)| {
                        let id = sub_n(&id, "item", i);
                        let touch = Touch::new(&id, window, cx);
                        let round = if i == 0 || i == last { 8.0 } else { 0.0 };
                        let (on, close) = (item.on_click, stage.close.clone());
                        touch
                            .wire(Button::new(id), show, true, cx)
                            .track_focus(&touch.focus)
                            .accessibility_label(item.text.clone())
                            .on_click(move |e, window, cx| {
                                if show {
                                    close(e, window, cx);
                                    on(e, window, cx);
                                }
                            })
                            .relative()
                            .w_full()
                            .justify_start()
                            .px(px(18.0 * s))
                            .py(px(12.0 * s))
                            .child(touch.tone(&look, round, window, cx))
                            .child(medium(item.text, look.tones.menu, 15.0 * s, 20.0 * s))
                            .into_any_element()
                    })
                    .collect();
                let at = from.get();
                let high = stage.size.height;
                let room = stage.screen;
                let below = at.bottom() + px(16.0);
                let top = if below + high <= room.height {
                    below
                } else if at.top() - px(16.0) - high >= px(0.0) {
                    at.top() - px(16.0) - high
                } else {
                    (room.height - high).max(px(0.0))
                };
                let close = stage.close.clone();
                div()
                    .size_full()
                    .opacity(stage.shade)
                    .on_mouse_down(MouseButton::Left, move |_, window, cx| {
                        close(&ClickEvent::default(), window, cx)
                    })
                    .child(
                        div()
                            .id(sub(&id, "menu"))
                            .absolute()
                            .occlude()
                            .on_mouse_down(MouseButton::Left, |_, _, cx| cx.stop_propagation())
                            .top(top)
                            .right((room.width - at.right() + px(14.0)).max(px(0.0)))
                            .min_w(px(168.0 * s))
                            .max_w(px(280.0 * s))
                            .max_h(room.height)
                            .overflow_y_scroll()
                            .flex()
                            .flex_col()
                            .py(px(8.0 * s))
                            .rounded(px(16.0 * s))
                            .bg(look.colors.card_surface)
                            .border_color(look.colors.divider)
                            .border(px(0.5))
                            .shadow(shadow(60.0, 1.0))
                            .child(stage.measure())
                            .children(lines),
                    )
                    .into_any_element()
            },
        );
        // Takes no room of its own, but learns where the box around it lies
        div()
            .absolute()
            .inset_0()
            .child(anchor(place))
            .children(menu)
    }
}

/// GuidePopupWindow: a bubble that points at the box it is put into, which has to be `relative()`, and explains it.
/// Its cross, Esc and a click anywhere else close it.
#[derive(IntoElement)]
pub struct FlymeTip {
    id: ElementId,
    text: SharedString,
    show: bool,
    on_dismiss: Option<Click>,
    on_click: Option<Click>,
}

impl FlymeTip {
    pub fn new(id: impl Into<ElementId>, text: impl Into<SharedString>) -> Self {
        Self {
            id: id.into(),
            text: text.into(),
            show: false,
            on_dismiss: None,
            on_click: None,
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

    /// Answers a click on the words.
    pub fn on_click(mut self, on: impl Fn(&ClickEvent, &mut Window, &mut App) + 'static) -> Self {
        self.on_click = Some(Rc::new(on));
        self
    }
}

/// The bubble keeps this away from the edge of the window.
const SIDE: f32 = 11.0 / 3.0;
const ROUND: f32 = 8.0;
const ARROW: f32 = 16.0 / 3.0;

/// Left edge, top edge, where the arrow points from the left edge, and whether the bubble lies below.
fn tip_place(at: Bounds<Pixels>, wide: f32, high: f32, screen: f32) -> (f32, f32, f32, bool) {
    let corner = SIDE + ROUND + ARROW;
    let middle = f32::from(at.center().x);
    let x = (middle - wide / 2.0).clamp(0.0, (screen - wide).max(0.0));
    let below = f32::from(at.top()) - high < 0.0;
    let arrow = (middle - x).clamp(corner.min(wide / 2.0), (wide - corner).max(wide / 2.0));
    let y = if below {
        f32::from(at.bottom())
    } else {
        f32::from(at.top()) - high
    };
    (x, y, arrow, below)
}

impl RenderOnce for FlymeTip {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let accent = look.colors.accent;
        let white = argb(0xFFFFFFFF);
        let place = window
            .use_keyed_state(sub(&self.id, "anchor"), cx, |_, _| {
                Rc::new(Cell::new(Bounds::default()))
            })
            .read(cx)
            .clone();
        let fade = || bezier(0.33, 0.0, 0.67, 1.0);
        let moves = Moves {
            enter: Box::new(|_| How::Curve(ms(150), bezier(0.24, 0.0, 0.26, 1.0))),
            leave: Box::new(|_| How::Curve(ms(120), bezier(0.34, 0.0, 0.45, 1.0))),
            shade: (How::Curve(ms(100), fade()), How::Curve(ms(120), fade())),
            // .965 as it comes, .98 as it goes
            gone: 0.43,
            waits: true,
        };
        let dismiss: Click = self.on_dismiss.unwrap_or_else(|| Rc::new(|_, _, _| ()));
        let (id, words, on_click, from) = (
            self.id.clone(),
            self.text.clone(),
            self.on_click,
            place.clone(),
        );
        let tip = layer(
            &self.id,
            self.text,
            self.show,
            Some(dismiss),
            moves,
            window,
            cx,
            |stage, window, cx| {
                let s = 0.965 + 0.035 * stage.amount;
                let (wide, high) = (f32::from(stage.size.width), f32::from(stage.size.height));
                let (x, y, arrow, below) =
                    tip_place(from.get(), wide, high, stage.screen.width.into());
                // It grows out of the point of its arrow
                let (x, y) = (
                    x + arrow * (1.0 - s),
                    if below { y } else { y + high * (1.0 - s) },
                );
                let ground = crate::glyph::drawing(move |bounds, window, _| {
                    let body = bounds.inset(px(0.0));
                    let inner = Bounds::from_corners(
                        body.origin + gpui_kit::point(px(SIDE), px(ARROW)),
                        body.bottom_right() - gpui_kit::point(px(SIDE), px(ARROW)),
                    );
                    window.paint_quad(gpui_kit::fill(inner, accent).corner_radii(px(ROUND)));
                    let foot = if below {
                        inner.top() + px(1.0)
                    } else {
                        inner.bottom() - px(1.0)
                    };
                    let point_y = if below { bounds.top() } else { bounds.bottom() };
                    let at = bounds.left() + px(arrow);
                    let mut path = gpui_kit::PathBuilder::fill();
                    path.move_to(gpui_kit::point(at - px(ARROW), foot));
                    path.line_to(gpui_kit::point(at, point_y));
                    path.line_to(gpui_kit::point(at + px(ARROW), foot));
                    path.close();
                    if let Ok(path) = path.build() {
                        window.paint_path(path, accent);
                    }
                })
                .absolute()
                .inset_0();
                let label = words.clone();
                let words = medium(words, white, 14.0 * s, 20.0 * s)
                    .max_w(px(276.0))
                    .p(px(10.0 * s));
                let words = match on_click {
                    Some(on) => Button::new(sub(&id, "words"))
                        .accessibility_label(label)
                        .on_click(move |e, window, cx| on(e, window, cx))
                        .child(words)
                        .into_any_element(),
                    None => words.into_any_element(),
                };
                let (beside, close) = (stage.close.clone(), stage.close.clone());
                div()
                    .size_full()
                    .opacity(stage.shade)
                    .on_mouse_down(MouseButton::Left, move |_, window, cx| {
                        beside(&ClickEvent::default(), window, cx)
                    })
                    .child(
                        div()
                            .absolute()
                            .occlude()
                            .on_mouse_down(MouseButton::Left, |_, _, cx| cx.stop_propagation())
                            .when(stage.blind, |el| el.invisible())
                            .left(px(x))
                            .top(px(y))
                            .px(px(SIDE))
                            .py(px(ARROW))
                            .min_h(px(33.0))
                            .flex()
                            .items_center()
                            .child(stage.measure())
                            .child(ground)
                            .child(div().min_w_0().child(words))
                            .child(
                                div()
                                    .flex_none()
                                    .w(px(0.7))
                                    .h(px(17.0))
                                    .bg(argb(0x30FFFFFF)),
                            )
                            .child(cross(sub(&id, "close"), white, close, window, cx)),
                    )
                    .into_any_element()
            },
        );
        div()
            .absolute()
            .inset_0()
            .child(anchor(place))
            .children(tip)
    }
}

/// A small cross with 10 to touch around it.
pub(crate) fn cross(
    id: ElementId,
    ink: gpui_kit::Hsla,
    on: Click,
    window: &mut Window,
    cx: &mut App,
) -> impl IntoElement + use<> {
    let look = FlymeTheme::look(window, cx);
    let touch = Touch::new(&id, window, cx);
    let button = Button::new(id)
        .accessibility_label(look.texts.close.clone())
        .on_click(move |e, window, cx| on(e, window, cx))
        .flex_none()
        .size(px(36.0));
    crate::basics::icon_button(
        &touch,
        button,
        &icons::clear(),
        16.0,
        ink,
        &look,
        window,
        cx,
    )
}

#[cfg(test)]
mod tests {
    use super::*;
    use gpui_kit::{point, size};

    #[test]
    fn a_tip_stays_in_the_window_and_points_at_its_anchor() {
        let at = Bounds::new(point(px(350.0), px(200.0)), size(px(24.0), px(24.0)));
        let (x, y, arrow, below) = tip_place(at, 200.0, 50.0, 400.0);
        assert_eq!((x, y, below), (200.0, 150.0, false));
        assert_eq!(x + arrow, 362.0);
        let high = Bounds::new(point(px(10.0), px(20.0)), size(px(24.0), px(24.0)));
        let (x, y, _, below) = tip_place(high, 200.0, 50.0, 400.0);
        assert_eq!((x, y, below), (0.0, 44.0, true));
    }
}
