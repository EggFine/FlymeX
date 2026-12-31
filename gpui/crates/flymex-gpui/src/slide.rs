//! What follows a finger or a mouse that is held down.

use std::rc::Rc;

use gpui_kit::{
    App, Bounds, ClickEvent, ElementId, Entity, HitboxBehavior, IntoElement, MouseButton,
    MouseDownEvent, MouseMoveEvent, MouseUpEvent, Pixels, Point, Styled, Window, canvas, point, px,
};

#[derive(Clone, Copy, Debug, PartialEq)]
pub(crate) enum Step {
    Start,
    Move,
    End,
}

/// Where the hand is, counted from the upper left corner of the area.
#[derive(Clone, Copy, Debug)]
pub(crate) struct Hand {
    pub step: Step,
    pub at: Point<f32>,
    /// Where it is from the top of the window, for areas that move along.
    pub top: f32,
    pub width: f32,
    pub height: f32,
}

#[derive(Default)]
struct Held {
    from: Option<Point<Pixels>>,
    moved: bool,
    /// A drag has just ended, so the click that comes with it does not count.
    ended: bool,
}

#[derive(Clone)]
pub(crate) struct Slide(Entity<Held>);

type OnHand = Rc<dyn Fn(Hand, &mut Window, &mut App)>;

impl Slide {
    pub fn new(id: ElementId, window: &mut Window, cx: &mut App) -> Self {
        Self(window.use_keyed_state(id, cx, |_, _| Held::default()))
    }

    pub fn active(&self, cx: &App) -> bool {
        self.0.read(cx).moved
    }

    /// Forgets the hand while the control is disabled, so that nothing goes on when it is enabled again.
    pub fn only_while(self, enabled: bool, cx: &mut App) -> Self {
        if !enabled && self.0.read(cx).from.is_some() {
            self.0.update(cx, |held, _| *held = Held::default());
        }
        self
    }

    /// Whether the click that is told just now ended a drag. A key never does.
    pub fn took_click(&self, event: &ClickEvent, cx: &mut App) -> bool {
        !event.is_keyboard() && self.0.update(cx, |held, _| std::mem::take(&mut held.ended))
    }

    /// Covers its parent. The hand counts once it has gone `least` pixels, and at once where that is 0.
    /// `starts` decides whether a place in the area can be taken at all.
    pub fn area(
        &self,
        least: f32,
        starts: impl Fn(Point<f32>, f32, f32) -> bool + 'static,
        on: impl Fn(Hand, &mut Window, &mut App) + 'static,
    ) -> gpui_kit::AnyElement {
        let held = self.0.clone();
        let on: OnHand = Rc::new(on);
        canvas(
            |bounds, window, _| window.insert_hitbox(bounds, HitboxBehavior::Normal),
            move |bounds, hitbox, window, _| {
                window.on_mouse_event({
                    let (held, on) = (held.clone(), on.clone());
                    move |event: &MouseDownEvent, phase, window, cx| {
                        if phase.capture() {
                            held.update(cx, |held, _| held.ended = false);
                            return;
                        }
                        if event.button != MouseButton::Left || !hitbox.is_hovered(window) {
                            return;
                        }
                        let hand = hand(Step::Start, event.position, bounds);
                        if !starts(hand.at, hand.width, hand.height) {
                            return;
                        }
                        held.update(cx, |held, cx| {
                            held.from = Some(event.position);
                            held.moved = least == 0.0;
                            cx.notify();
                        });
                        if least == 0.0 {
                            cx.stop_propagation();
                            on(hand, window, cx);
                        }
                    }
                });
                window.on_mouse_event({
                    let (held, on) = (held.clone(), on.clone());
                    move |event: &MouseMoveEvent, phase, window, cx| {
                        if !phase.capture() {
                            return;
                        }
                        let Some(from) = held.read(cx).from else {
                            return;
                        };
                        // The button was let go where nobody could tell, for example in another window
                        if event.pressed_button != Some(MouseButton::Left) {
                            let moved = held.update(cx, |held, _| std::mem::take(held).moved);
                            if moved {
                                on(hand(Step::End, event.position, bounds), window, cx);
                            }
                            window.refresh();
                            return;
                        }
                        if !held.read(cx).moved {
                            if (event.position.x - from.x).abs() < px(least) {
                                return;
                            }
                            held.update(cx, |held, _| held.moved = true);
                            on(hand(Step::Start, from, bounds), window, cx);
                        }
                        on(hand(Step::Move, event.position, bounds), window, cx);
                        window.refresh();
                    }
                });
                window.on_mouse_event(move |event: &MouseUpEvent, phase, window, cx| {
                    if !phase.capture() || event.button != MouseButton::Left {
                        return;
                    }
                    let moved = held.update(cx, |held, _| {
                        let there = held.from.take().is_some();
                        let moved = std::mem::take(&mut held.moved);
                        held.ended = there && moved && least > 0.0;
                        there && moved
                    });
                    if moved {
                        on(hand(Step::End, event.position, bounds), window, cx);
                        window.refresh();
                        // A click that comes with it is told before this
                        let held = held.clone();
                        cx.defer(move |cx| held.update(cx, |held, _| held.ended = false));
                    }
                });
            },
        )
        .absolute()
        .inset_0()
        .into_any_element()
    }
}

fn hand(step: Step, at: Point<Pixels>, bounds: Bounds<Pixels>) -> Hand {
    let off = at - bounds.origin;
    Hand {
        step,
        at: point(off.x.into(), off.y.into()),
        top: at.y.into(),
        width: bounds.size.width.into(),
        height: bounds.size.height.into(),
    }
}
