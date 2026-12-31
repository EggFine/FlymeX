use std::{cell::Cell, rc::Rc, time::Duration};

use gpui_kit::{
    AnyElement, App, ClickEvent, ElementId, Entity, FocusHandle, Global, Hsla, InteractiveElement,
    IntoElement, KeyBinding, MouseButton, NoAction, ParentElement, Pixels, RenderOnce,
    SharedString, Size, Styled, WeakEntity, Window,
    base::{Dialog, Easing},
    canvas, div,
    prelude::FluentBuilder,
    px,
};

use crate::{
    anim::{How, Motion, bezier, now, sub},
    basics::Click,
    touch::on_card,
};

struct Shown {
    show: bool,
    there: bool,
    amount: Motion,
    shade: Motion,
    size: Rc<Cell<Size<Pixels>>>,
    focus: FocusHandle,
    before: Option<FocusHandle>,
}

/// All that lies above a page, so that one can hand on where the focus came from.
#[derive(Default)]
struct Layers(Vec<WeakEntity<Shown>>);

impl Global for Layers {}

fn others(state: &Entity<Shown>, cx: &App) -> Vec<Entity<Shown>> {
    let all = cx.try_global::<Layers>().map(|layers| layers.0.as_slice());
    all.unwrap_or_default()
        .iter()
        .filter_map(WeakEntity::upgrade)
        .filter(|other| other != state)
        .collect()
}

type ByHeight = Box<dyn Fn(f32) -> How>;

/// How something above the page comes and goes.
pub(crate) struct Moves {
    /// Gets the height of the content as a part of the window.
    pub enter: ByHeight,
    pub leave: ByHeight,
    pub shade: (How, How),
    /// Where it goes when it leaves, with 1 as the place where it stands.
    pub gone: f32,
    /// Waits for the first layout, for one that comes from outside of the window.
    pub waits: bool,
}

/// What a content above the page is drawn with.
pub(crate) struct Stage {
    /// 0 is away, 1 is there.
    pub amount: f32,
    pub shade: f32,
    /// The size of what [`Stage::measure`] lies in, as of the last frame.
    pub size: Size<Pixels>,
    pub screen: Size<Pixels>,
    /// Nothing can be drawn yet, as the size is not known.
    pub blind: bool,
    cell: Rc<Cell<Size<Pixels>>>,
    pub close: Click,
}

impl Stage {
    pub fn measure(&self) -> impl IntoElement + use<> {
        let cell = self.cell.clone();
        canvas(
            move |bounds, window, _| {
                if cell.replace(bounds.size) != bounds.size {
                    window.request_animation_frame();
                }
            },
            |_, _, _, _| (),
        )
        .absolute()
        .inset_0()
    }
}

const CONTEXT: &str = "FlymeLayer";

pub(crate) fn init(cx: &mut App) {
    // The dialog of GPUI Kit takes Enter as its answer. Here it belongs to the control that has the focus.
    cx.bind_keys([KeyBinding::new("enter", NoAction, Some(CONTEXT))]);
}

/// Lies above the page in a dialog of GPUI Kit, which keeps the focus and closes on Esc. It stays for as long as it takes to leave.
#[allow(clippy::too_many_arguments)]
pub(crate) fn layer(
    id: &ElementId,
    label: SharedString,
    show: bool,
    on_dismiss: Option<Click>,
    moves: Moves,
    window: &mut Window,
    cx: &mut App,
    build: impl FnOnce(Stage, &mut Window, &mut App) -> AnyElement,
) -> Option<AnyElement> {
    let state = window.use_keyed_state(sub(id, "layer"), cx, |_, cx| Shown {
        show: false,
        there: false,
        amount: Motion::at(0.0),
        shade: Motion::at(0.0),
        size: Rc::default(),
        focus: cx.focus_handle(),
        before: None,
    });
    let time = now(cx);
    let screen = window.viewport_size();
    let (was, there, focus, cell) = {
        let s = state.read(cx);
        (s.show, s.there, s.focus.clone(), s.size.clone())
    };
    if show && !was {
        let layers = &mut cx.default_global::<Layers>().0;
        layers.retain(|layer| layer.upgrade().is_some_and(|other| other != state));
        layers.push(state.downgrade());
        let mut before = window.focused(cx);
        // One that is just leaving is no place to go back to, but the one before it is
        for other in others(&state, cx) {
            let other = other.read(cx);
            if !other.show
                && let Some(held) = &before
                && other.focus.contains(held, window)
            {
                before = other.before.clone();
            }
        }
        state.update(cx, |s, _| {
            s.show = true;
            if !there {
                s.there = true;
                s.amount.snap(0.0);
                s.shade.snap(0.0);
                s.size.set(Size::default());
                s.before = before;
            }
        });
        let focus = focus.clone();
        window.defer(cx, move |window, cx| {
            if !focus.contains_focused(window, cx) {
                focus.focus(window, cx);
            }
        });
    } else if !show && was {
        let part = cell.get().height / screen.height;
        let before = state.update(cx, |s, _| {
            s.show = false;
            s.amount.go(moves.gone, (moves.leave)(part), time);
            s.shade.go(0.0, moves.shade.1.clone(), time);
            s.before.clone()
        });
        for other in others(&state, cx) {
            let inside = |held: &FocusHandle| focus.contains(held, window);
            if other.read(cx).before.as_ref().is_some_and(inside) {
                let before = before.clone();
                other.update(cx, |other, _| other.before = before);
            }
        }
        if focus.contains_focused(window, cx) {
            let held = window.focused(cx);
            let state = state.clone();
            window.defer(cx, move |window, cx| {
                // Another one that has opened at the same time may have taken it
                if window.focused(cx) != held {
                    return;
                }
                match state.read(cx).before.clone() {
                    Some(before) => before.focus(window, cx),
                    None => window.blur(cx),
                }
            });
        }
    } else if !show && !there {
        return None;
    }

    let blind = moves.waits && cell.get().height <= px(0.0);
    let (mut amount, mut shade) = {
        let s = state.read(cx);
        (s.amount.clone(), s.shade.clone())
    };
    if show && !blind && amount.target() != 1.0 {
        amount.go(1.0, (moves.enter)(cell.get().height / screen.height), time);
        shade.go(1.0, moves.shade.0.clone(), time);
    }
    let stage = Stage {
        amount: amount.sample(window, cx),
        shade: shade.sample(window, cx).clamp(0.0, 1.0),
        size: cell.get(),
        screen,
        blind,
        cell,
        close: on_dismiss.clone().unwrap_or_else(|| Rc::new(|_, _, _| ())),
    };
    let over = !show && !amount.moves() && !shade.moves();
    state.update(cx, |s, _| {
        s.amount = amount;
        s.shade = shade;
        s.there = !over;
    });
    if over {
        return None;
    }
    let content = build(stage, window, cx);
    let dialog = Dialog::new(cx)
        .focus_handle(focus)
        .accessibility_label(label)
        .close_on_escape(on_dismiss.is_some())
        // Enter belongs to the control that has the focus
        .on_ok(|_, _, _| false)
        .on_cancel(move |event, window, cx| {
            if show && let Some(on) = &on_dismiss {
                on(event, window, cx);
            }
            false
        })
        .popup(on_card(
            None,
            div()
                .key_context(CONTEXT)
                .absolute()
                .inset_0()
                .occlude()
                .child(content),
        ));
    // A dialog of GPUI Kit names its parts the same each time, so each one gets a place of its own
    Some(
        div()
            .id(sub(id, "above"))
            .absolute()
            .child(dialog)
            .into_any_element(),
    )
}

type Content = Box<dyn FnOnce(f32, &mut Window, &mut App) -> AnyElement>;

/// Lies above the page and brings no dim or look of its own. Its content is drawn with a number that goes from 0 to 1 as it
/// comes, and back as it leaves.
#[derive(IntoElement)]
pub struct FlymeWindow {
    id: ElementId,
    label: SharedString,
    show: bool,
    enter: How,
    leave: How,
    content: Option<Content>,
    on_dismiss: Option<Click>,
}

impl FlymeWindow {
    /// A screen reader announces it as `label`.
    pub fn new(id: impl Into<ElementId>, label: impl Into<SharedString>) -> Self {
        let curve = || bezier(0.33, 0.0, 0.67, 1.0);
        Self {
            id: id.into(),
            label: label.into(),
            show: false,
            enter: How::Curve(Duration::from_millis(250), curve()),
            leave: How::Curve(Duration::from_millis(180), curve()),
            content: None,
            on_dismiss: None,
        }
    }

    pub fn show(mut self, show: bool) -> Self {
        self.show = show;
        self
    }

    pub fn enter(mut self, time: Duration, easing: Easing) -> Self {
        self.enter = How::Curve(time, easing);
        self
    }

    pub fn leave(mut self, time: Duration, easing: Easing) -> Self {
        self.leave = How::Curve(time, easing);
        self
    }

    pub fn content<E: IntoElement>(
        mut self,
        content: impl FnOnce(f32, &mut Window, &mut App) -> E + 'static,
    ) -> Self {
        self.content = Some(Box::new(|amount, window, cx| {
            content(amount, window, cx).into_any_element()
        }));
        self
    }

    /// Follows on Esc. Without it nothing but the app closes the window.
    pub fn on_dismiss(mut self, on: impl Fn(&ClickEvent, &mut Window, &mut App) + 'static) -> Self {
        self.on_dismiss = Some(Rc::new(on));
        self
    }
}

impl RenderOnce for FlymeWindow {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let (enter, leave) = (self.enter, self.leave);
        let moves = Moves {
            shade: (enter.clone(), leave.clone()),
            enter: Box::new(move |_| enter.clone()),
            leave: Box::new(move |_| leave.clone()),
            gone: 0.0,
            waits: false,
        };
        let content = self.content;
        layer(
            &self.id,
            self.label,
            self.show,
            self.on_dismiss,
            moves,
            window,
            cx,
            |stage, window, cx| {
                div()
                    .size_full()
                    .children(content.map(|content| content(stage.amount, window, cx)))
                    .into_any_element()
            },
        )
        .unwrap_or_else(|| div().into_any_element())
    }
}

/// Shades the page behind a [`FlymeWindow`] and closes it on a click.
#[derive(IntoElement)]
pub struct FlymeScrim {
    color: Hsla,
    amount: f32,
    on_dismiss: Option<Click>,
}

impl FlymeScrim {
    pub fn new(color: Hsla, amount: f32) -> Self {
        Self {
            color,
            amount,
            on_dismiss: None,
        }
    }

    pub fn on_dismiss(mut self, on: impl Fn(&ClickEvent, &mut Window, &mut App) + 'static) -> Self {
        self.on_dismiss = Some(Rc::new(on));
        self
    }
}

impl RenderOnce for FlymeScrim {
    fn render(self, _: &mut Window, _: &mut App) -> impl IntoElement {
        div()
            .absolute()
            .inset_0()
            .bg(self.color.opacity(self.amount.clamp(0.0, 1.0)))
            .when_some(self.on_dismiss, |el, on| {
                el.on_mouse_down(MouseButton::Left, move |_, window, cx| {
                    cx.stop_propagation();
                    on(&ClickEvent::default(), window, cx)
                })
            })
    }
}
