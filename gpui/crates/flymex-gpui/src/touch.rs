//! What a press, a resting mouse and the keyboard focus look like.

use std::{cell::Cell, rc::Rc};

use gpui_kit::{
    AnyElement, App, Bounds, Corners, Element, ElementId, Entity, FocusHandle, GlobalElementId,
    Hsla, InspectorElementId, IntoElement, LayoutId, MouseButton, Pixels,
    StatefulInteractiveElement, Styled, Window, fill, px,
};
use std::time::Instant;

use crate::{
    anim::{How, Motion, bezier, ms, now, sub},
    glyph::drawing,
    theme::FlymeLook,
};

/// Space of a card above its first and below its last row.
pub(crate) const CARD_EDGE: f32 = 8.0;

/// The card a row lies on. The first and the last row reach to its edge when pressed.
#[derive(Clone)]
pub(crate) struct Card {
    pub place: Rc<Cell<Bounds<Pixels>>>,
    pub round: f32,
}

thread_local! {
    static CARDS: std::cell::RefCell<Vec<Option<Card>>> = const { std::cell::RefCell::new(Vec::new()) };
}

/// Tells everything in `inner` which card it lies on, or that it lies on none.
pub(crate) struct OnCard {
    pub card: Option<Card>,
    pub inner: AnyElement,
}

pub(crate) fn on_card(card: Option<Card>, inner: impl IntoElement) -> OnCard {
    OnCard {
        card,
        inner: inner.into_any_element(),
    }
}

impl Element for OnCard {
    type RequestLayoutState = ();
    type PrepaintState = ();

    fn id(&self) -> Option<ElementId> {
        None
    }
    fn source_location(&self) -> Option<&'static std::panic::Location<'static>> {
        None
    }
    fn request_layout(
        &mut self,
        _: Option<&GlobalElementId>,
        _: Option<&InspectorElementId>,
        window: &mut Window,
        cx: &mut App,
    ) -> (LayoutId, ()) {
        CARDS.with_borrow_mut(|cards| cards.push(self.card.clone()));
        let id = self.inner.request_layout(window, cx);
        CARDS.with_borrow_mut(|cards| cards.pop());
        (id, ())
    }
    fn prepaint(
        &mut self,
        _: Option<&GlobalElementId>,
        _: Option<&InspectorElementId>,
        bounds: Bounds<Pixels>,
        _: &mut (),
        window: &mut Window,
        cx: &mut App,
    ) {
        if let Some(card) = &self.card {
            card.place.set(bounds);
        }
        self.inner.prepaint(window, cx);
    }
    fn paint(
        &mut self,
        _: Option<&GlobalElementId>,
        _: Option<&InspectorElementId>,
        _: Bounds<Pixels>,
        _: &mut (),
        _: &mut (),
        window: &mut Window,
        cx: &mut App,
    ) {
        self.inner.paint(window, cx);
    }
}

struct Pressed {
    down: bool,
    over: bool,
    enabled: bool,
    since: Option<Instant>,
    let_go: Option<Instant>,
    hold: Motion,
}

/// The press of one control, kept between frames together with its focus.
#[derive(Clone)]
pub(crate) struct Touch {
    state: Entity<Pressed>,
    pub focus: FocusHandle,
}

const GLOW: u64 = 200;

impl Touch {
    pub fn new(id: &ElementId, window: &mut Window, cx: &mut App) -> Self {
        let state = window.use_keyed_state(sub(id, "press"), cx, |_, _| Pressed {
            down: false,
            over: false,
            enabled: true,
            since: None,
            let_go: None,
            hold: Motion::at(0.0),
        });
        let focus = window
            .use_keyed_state(sub(id, "focus"), cx, |_, cx| cx.focus_handle())
            .read(cx)
            .clone();
        Self { state, focus }
    }

    /// Follows the button of the mouse. `hover` also lets it answer to a mouse that rests here.
    /// What is disabled under the hand lets go at once.
    pub fn wire<E: StatefulInteractiveElement>(
        &self,
        el: E,
        enabled: bool,
        hover: bool,
        cx: &mut App,
    ) -> E {
        let time = now(cx);
        self.state.update(cx, |s, cx| {
            if s.enabled != enabled {
                s.enabled = enabled;
                cx.notify();
            }
            if !enabled && s.down {
                s.down = false;
                s.let_go = Some(time);
                s.hold.go(0.0, How::Spring(0.9, 250.0), time);
            }
        });
        // The mouse is followed all the time, so that it counts at once when the control is enabled again
        let el = if hover {
            let state = self.state.clone();
            el.on_hover(move |over, _, cx| {
                state.update(cx, |s, cx| {
                    s.over = *over;
                    cx.notify();
                })
            })
        } else {
            el
        };
        if !enabled {
            return el;
        }
        let set = |down: bool| {
            let state = self.state.clone();
            move |_: &mut Window, cx: &mut App| {
                let time = now(cx);
                state.update(cx, |s, cx| {
                    if s.down == down {
                        return;
                    }
                    s.down = down;
                    if down {
                        s.since = Some(time);
                        s.let_go = None;
                    } else {
                        s.let_go = Some(time);
                    }
                    s.hold
                        .go(if down { 1.0 } else { 0.0 }, How::Spring(0.9, 250.0), time);
                    cx.notify();
                });
            }
        };
        let (down, up, out) = (set(true), set(false), set(false));
        el.on_mouse_down(MouseButton::Left, move |_, window, cx| down(window, cx))
            .on_mouse_up(MouseButton::Left, move |_, window, cx| up(window, cx))
            .on_mouse_up_out(MouseButton::Left, move |_, window, cx| out(window, cx))
    }

    /// From 0 to 1 while it is held, with the spring of Flyme's icons and buttons.
    pub fn hold(&self, window: &mut Window, cx: &mut App) -> f32 {
        let mut hold = self.state.read(cx).hold.clone();
        let value = hold.sample(window, cx);
        self.state.update(cx, |s, _| s.hold = hold);
        value.clamp(0.0, 1.1)
    }

    /// MzPressAnimationDrawable: one flat tone that fades in and out. A short tap still shows the whole tone.
    pub fn glow(&self, window: &mut Window, cx: &mut App) -> f32 {
        let time = now(cx);
        let state = self.state.read(cx);
        let Some(since) = state.since else {
            return 0.0;
        };
        let curve = bezier(0.4, 0.0, 0.58, 1.0);
        let part = |from: Instant| {
            (time.saturating_duration_since(from).as_secs_f32() * 1000.0 / GLOW as f32).min(1.0)
        };
        let (value, moves) = match state.let_go {
            None => (curve.sample(part(since)), part(since) < 1.0),
            Some(end) => {
                let falls = end.max(since + ms(GLOW));
                if time < falls {
                    (curve.sample(part(since)), true)
                } else {
                    (1.0 - curve.sample(part(falls)), part(falls) < 1.0)
                }
            }
        };
        if moves {
            window.request_animation_frame();
        }
        value
    }

    pub fn over(&self, cx: &App) -> bool {
        let state = self.state.read(cx);
        state.over && state.enabled
    }

    /// The tone of a pressed row, up to the edges of its card, and the ring of the keyboard focus. It lies below the content.
    pub fn tone(
        &self,
        look: &FlymeLook,
        round: f32,
        window: &mut Window,
        cx: &mut App,
    ) -> impl IntoElement + use<> {
        let glow = self
            .glow(window, cx)
            .max(if self.over(cx) { 0.4 } else { 0.0 });
        let card = CARDS.with_borrow(|cards| cards.last().cloned().flatten());
        let ink = look.tones.pressed;
        let accent = look.colors.accent;
        let focus = self.focus.clone();
        drawing(move |bounds, window, _| {
            let mut area = bounds;
            let mut corners = Corners::all(px(round));
            if let Some(card) = &card {
                let place = card.place.get();
                let near = |d: Pixels| d >= px(-0.5) && d <= px(CARD_EDGE + 1.0);
                if near(bounds.top() - place.top()) {
                    area.origin.y = place.top();
                    area.size.height += bounds.top() - place.top();
                    corners.top_left = px(card.round);
                    corners.top_right = px(card.round);
                }
                if near(place.bottom() - bounds.bottom()) {
                    area.size.height = place.bottom() - area.top();
                    corners.bottom_left = px(card.round);
                    corners.bottom_right = px(card.round);
                }
            }
            if glow > 0.0 {
                window.paint_quad(fill(area, ink.opacity(glow)).corner_radii(corners));
            }
            if shows_focus(&focus, window) {
                window.paint_quad(ring(
                    area.dilate(px(-2.0)),
                    corners.map(|r| (*r - px(2.0)).max(px(4.0))),
                    accent,
                ));
            }
        })
        .absolute()
        .inset_0()
    }

    /// Only the ring of the keyboard focus, `out` pixels around a control with corners of `round`.
    pub fn ring(&self, round: f32, out: f32, accent: Hsla) -> impl IntoElement + use<> {
        let focus = self.focus.clone();
        drawing(move |bounds, window, _| {
            if shows_focus(&focus, window) {
                let round = round.min(f32::from(bounds.size.height) / 2.0) + out;
                window.paint_quad(ring(
                    bounds.dilate(px(out)),
                    Corners::all(px(round)),
                    accent,
                ));
            }
        })
        .absolute()
        .inset_0()
    }
}

/// Flyme shows the focus only where the keys have led, as nothing else would tell.
pub(crate) fn shows_focus(focus: &FocusHandle, window: &Window) -> bool {
    focus.is_focused(window) && window.last_input_was_keyboard()
}

pub(crate) fn ring(
    bounds: Bounds<Pixels>,
    corners: Corners<Pixels>,
    ink: Hsla,
) -> gpui_kit::PaintQuad {
    gpui_kit::quad(
        bounds,
        corners,
        gpui_kit::transparent_black(),
        px(2.0),
        ink,
        gpui_kit::BorderStyle::Solid,
    )
}
